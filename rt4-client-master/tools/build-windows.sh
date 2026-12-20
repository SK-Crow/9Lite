#!/usr/bin/env bash
# Builds a self-contained 9Lite Windows x64 release zip: the shell, the RT4
# client, every runtime dependency (including the Windows JOGL natives) and a
# Windows JRE 11 from Adoptium (Temurin).
#
# Usage:
#   tools/build-windows.sh [output.zip]
#
# Default output: ../9Lite-<version>-windows-x64.zip (the repo's parent folder).
#
# Requires a JDK 11 at $JAVA_HOME or .tools/jdk-11 to run Gradle. The Windows
# JRE is downloaded once into .tools/windows-jre (not committed).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${NINE_LITE_VERSION:-1.1.1}"
OUT="${1:-$(dirname "$ROOT")/9Lite-${VERSION}-windows-x64.zip}"

if [ -n "${NINE_LITE_JDK:-}" ]; then
	JDK="$NINE_LITE_JDK"
elif [ -x "$ROOT/.tools/jdk-11/bin/java" ]; then
	JDK="$ROOT/.tools/jdk-11"
else
	JDK="${JAVA_HOME:-}"
fi

if [ ! -x "$JDK/bin/java" ]; then
	echo "build-windows: no JDK at $JDK" >&2
	echo "Put a JDK 11 in .tools/jdk-11 or point NINE_LITE_JDK at one." >&2
	exit 1
fi

JAVA_MAJOR="$("$JDK/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)"
if [ "$JAVA_MAJOR" != "11" ]; then
	echo "build-windows: JDK 11 is required, $JDK reports Java $JAVA_MAJOR." >&2
	exit 1
fi

cd "$ROOT"

echo "==> staging the shell runtime"
JAVA_HOME="$JDK" ./gradlew --no-daemon :shell:stageAppImageRuntime

JRE_CACHE="$ROOT/.tools/windows-jre"
JRE_ZIP="$JRE_CACHE/OpenJDK11U-jre_x64_windows_hotspot.zip"
JRE_URL="https://api.adoptium.net/v3/binary/latest/11/ga/windows/x64/jre/hotspot/normal/eclipse"
if [ ! -f "$JRE_ZIP" ]; then
	echo "==> fetching the Windows JRE 11"
	mkdir -p "$JRE_CACHE"
	curl -fL --retry 3 -o "$JRE_ZIP" "$JRE_URL"
fi

echo "==> staging the Windows package"
BUILD="$ROOT/build/windows"
NAME="9Lite-${VERSION}-windows-x64"
STAGE="$BUILD/$NAME"
rm -rf "$STAGE"
install -d "$STAGE/lib" "$STAGE/jre" "$STAGE/resources" "$STAGE/doc"

cp "$ROOT"/shell/build/appimage/lib/*.jar "$STAGE/lib/"

JRE_EXTRACT="$JRE_CACHE/extract"
rm -rf "$JRE_EXTRACT"
mkdir -p "$JRE_EXTRACT"
unzip -q -o "$JRE_ZIP" -d "$JRE_EXTRACT"
JRE_DIR="$(find "$JRE_EXTRACT" -maxdepth 1 -mindepth 1 -type d | head -n 1)"
if [ ! -f "$JRE_DIR/bin/java.exe" ]; then
	echo "build-windows: the downloaded JRE has no bin/java.exe" >&2
	exit 1
fi
cp -a "$JRE_DIR/." "$STAGE/jre/"

install -m644 "$ROOT/tools/windows/9Lite.bat" "$STAGE/9Lite.bat"
install -m644 "$ROOT/tools/windows/README-WINDOWS.txt" "$STAGE/README-WINDOWS.txt"
install -m644 "$ROOT/client/config.json" "$STAGE/resources/config.json"
install -m644 "$ROOT/client/xteas.json" "$STAGE/resources/xteas.json"
install -m644 "$ROOT/LICENSE" "$STAGE/doc/LICENSE"
install -m644 "$ROOT/docs/THIRD_PARTY.md" "$STAGE/doc/THIRD_PARTY.md"

echo "==> packaging $OUT"
mkdir -p "$(dirname "$OUT")"
STAGE_ZIP="$BUILD/$(basename "$OUT")"
rm -f "$STAGE_ZIP"
(cd "$BUILD" && zip -q -r -9 "$STAGE_ZIP" "$NAME")
mv -f "$STAGE_ZIP" "$OUT"

echo "==> built $OUT ($(du -h "$OUT" | cut -f1))"
