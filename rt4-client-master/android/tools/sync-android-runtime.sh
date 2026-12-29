#!/usr/bin/env bash
# Builds the desktop runtime jars, stages them into the Android assets, strips
# the desktop-only BigBeefDick plugin from the Android shell.jar, rebuilds the
# Android shim, copies the shim jars into the assets, and refreshes the asset
# version marker from the staged content.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID="$(cd "$HERE/.." && pwd)"
ROOT="$(cd "$ANDROID/.." && pwd)"
STAGED="$ROOT/shell/build/appimage/lib"
JVM="$ANDROID/app/src/main/assets/jvm"
ASSETS="$JVM/lib"

# The root build uses Gradle 7.4.2 and Kotlin 1.4.10, so prefer the project
# JDK 11 like tools/build-appimage.sh does.
JDK="${NINE_LITE_JDK:-}"
if [ -z "$JDK" ] && [ -x "$ROOT/.tools/jdk-11/bin/java" ]; then
  JDK="$ROOT/.tools/jdk-11"
fi
if [ -z "$JDK" ] && [ -n "${JAVA_HOME:-}" ]; then
  JDK="$JAVA_HOME"
fi
if [ -z "$JDK" ] || [ ! -x "$JDK/bin/java" ]; then
  echo "No JDK found. Put one in .tools/jdk-11, set NINE_LITE_JDK, or set JAVA_HOME." >&2
  exit 1
fi

echo "Building desktop runtime jars with $JDK"
(cd "$ROOT" && JAVA_HOME="$JDK" ./gradlew --no-daemon :shell:stageAppImageRuntime)

[ -f "$STAGED/shell.jar" ] || { echo "missing $STAGED/shell.jar after desktop build" >&2; exit 1; }
mkdir -p "$ASSETS"

# Replace old versioned client/signlink jars, then copy the current runtime jars.
rm -f "$ASSETS"/client-*.jar "$ASSETS"/signlink-*.jar
cp "$STAGED"/*.jar "$ASSETS"/

# BigBeefDick is desktop-only. Remove its plugin classes/resources and bot
# self-tests from the Android copy of shell.jar. The desktop staged shell.jar
# is not touched.
python3 - "$ASSETS/shell.jar" <<'EOF'
import os
import sys
import zipfile

path = sys.argv[1]
tmp = path + ".tmp"
skipped = []
with zipfile.ZipFile(path) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        name = item.filename
        if (name == "net/runelite/client/plugins/bigbeefdick"
                or name.startswith("net/runelite/client/plugins/bigbeefdick/")
                or name.startswith("net/runelite/client/LiteBotSelfTests")):
            skipped.append(name)
            continue
        zout.writestr(item, zin.read(name))
os.replace(tmp, path)
print("stripped %d BigBeefDick/bot entries from Android shell.jar" % len(skipped))
EOF

bash "$HERE/build-shim.sh"
cp "$ANDROID/shim/build/9lite-android-shim.jar" "$ASSETS/9lite-android-shim.jar"
cp "$ANDROID/shim/build/9lite-jdk-patch.jar" "$ASSETS/9lite-jdk-patch.jar"

# Refresh the install marker from the asset content, ignoring zip timestamps so
# an unchanged rebuild keeps the same marker. The app unpacks the runtime again
# only when this marker changes.
VERSION="$(python3 - "$JVM" <<'EOF'
import hashlib
import os
import sys
import zipfile

root = sys.argv[1]
h = hashlib.sha256()

def add_file(path, name):
    h.update(b"F" + name.encode() + b"\0")
    if path.endswith((".jar", ".zip")):
        with zipfile.ZipFile(path) as z:
            for info in sorted(z.infolist(), key=lambda i: i.filename):
                if info.is_dir():
                    continue
                h.update(info.filename.encode() + b"\0")
                h.update(z.read(info))
    else:
        with open(path, "rb") as f:
            h.update(f.read())

for sub in ("lib", "run"):
    base = os.path.join(root, sub)
    if not os.path.isdir(base):
        continue
    for name in sorted(os.listdir(base)):
        path = os.path.join(base, name)
        if os.path.isfile(path):
            add_file(path, sub + "/" + name)

for name in sorted(os.listdir(root)):
    path = os.path.join(root, name)
    if name != "version" and os.path.isfile(path):
        add_file(path, name)

print("spike-" + h.hexdigest()[:16])
EOF
)"
printf '%s\n' "$VERSION" > "$JVM/version"
echo "asset version: $VERSION"
echo "Android runtime jars staged in $ASSETS"
