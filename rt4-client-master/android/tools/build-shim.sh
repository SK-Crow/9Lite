#!/usr/bin/env bash
# Compile the 9Lite Android shim jar (JVM main, Cacio fixes, frame/input servers).
# The same jar is the premain agent (Premain-Class: net.ninelite.android.CacioAgent).
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID="$(cd "$HERE/.." && pwd)"
ROOT="$(cd "$ANDROID/.." && pwd)"
JAVAC="$ROOT/.tools/jdk-17/bin/javac"
JAR="$ROOT/.tools/jdk-17/bin/jar"
STAGED="$ROOT/build/appimage/9Lite.AppDir/usr/lib/9lite/lib"
CACIO="$ANDROID/cacio"
OUT="$ANDROID/shim/build"

[ -f "$CACIO/cacio-tta-9lite.jar" ] || { echo "run android/cacio/build-cacio-jar.sh first" >&2; exit 1; }
[ -f "$STAGED/shell.jar" ] || { echo "missing staged desktop jars in $STAGED" >&2; exit 1; }

rm -rf "$OUT/classes"
mkdir -p "$OUT/classes"
"$JAVAC" -source 17 -target 17 -nowarn \
  -cp "$STAGED/*:$CACIO/cacio-tta-9lite.jar:$CACIO/cacio-shared-SNAPSHOT.jar" \
  -d "$OUT/classes" $(find "$ANDROID/shim/src" -name '*.java')

printf 'Premain-Class: net.ninelite.android.CacioAgent\n' > "$OUT/MANIFEST.MF"
"$JAR" cfm "$OUT/9lite-android-shim.jar" "$OUT/MANIFEST.MF" -C "$OUT/classes" .
echo "built $OUT/9lite-android-shim.jar"
unzip -p "$OUT/9lite-android-shim.jar" META-INF/MANIFEST.MF

# Patched sun.awt.PlatformGraphicsInfo for android (no X11): applied via --patch-module.
rm -rf "$OUT/patch-classes" "$OUT/patch-src"
mkdir -p "$OUT/patch-classes" "$OUT/patch-src"
"$JAVAC" -source 17 -target 17 -nowarn \
  --patch-module java.desktop="$OUT/patch-src" \
  -d "$OUT/patch-classes" $(find "$ANDROID/shim/src-jdkpatch" -name '*.java')
"$JAR" cf "$OUT/9lite-jdk-patch.jar" -C "$OUT/patch-classes" .
echo "built $OUT/9lite-jdk-patch.jar"
unzip -l "$OUT/9lite-jdk-patch.jar" | grep PlatformGraphicsInfo
