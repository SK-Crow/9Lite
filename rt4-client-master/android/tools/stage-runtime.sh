#!/usr/bin/env bash
# Stage the embedded runtime and 9Lite jars as Android assets for the APK.
#
# Usage: ./stage-runtime.sh [all|x86_64|arm64-v8a]   (default: all)
# Env:   JRE_TAR   path to the bionic OpenJDK 17 tar.xz (only with a single ABI;
#                 default /tmp/9lite-jre/jre17-android-<abi>.tar.xz)
#        ANDROID_HOME / ANDROID_SDK_ROOT
#
# Output (generated, gitignored): android/app/src/main/assets/jvm/
#   jre-<abi>.zip     bionic JRE + fake libawt_xawt.so per ABI, unpacked on first app launch
#                     (plain ZIP so Android's fast native inflater does the unpacking)
#   lib/*.jar         desktop 9Lite runtime jars, Cacio jars, 9Lite Android shim
#   run/              config.json, xteas.json, 9lite-config.json
#   version           install marker
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID="$(cd "$HERE/.." && pwd)"
ROOT="$(cd "$ANDROID/.." && pwd)"
ABI_ARG="${1:-all}"
case "$ABI_ARG" in
  all)
    ABIS=(x86_64 arm64-v8a)
    ;;
  x86_64|arm64-v8a)
    ABIS=("$ABI_ARG")
    ;;
  *)
    echo "unknown ABI: $ABI_ARG (use all, x86_64 or arm64-v8a)" >&2
    exit 1
    ;;
esac

STAGED="$ROOT/build/appimage/9Lite.AppDir/usr/lib/9lite/lib"
CACIO="$ANDROID/cacio"
SHIM="$ANDROID/shim/build/9lite-android-shim.jar"
ASSETS="$ANDROID/app/src/main/assets/jvm"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
NDK="$(ls -d "$SDK"/ndk/* 2>/dev/null | sort -V | tail -1)"
TOOL="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"

[ -f "$STAGED/shell.jar" ] || { echo "missing staged desktop jars in $STAGED" >&2; exit 1; }
[ -f "$CACIO/cacio-tta-9lite.jar" ] || { echo "run android/cacio/build-cacio-jar.sh first" >&2; exit 1; }
[ -f "$SHIM" ] || { echo "run android/tools/build-shim.sh first" >&2; exit 1; }

for ABI in "${ABIS[@]}"; do
  case "$ABI" in
    x86_64)
      JRE_TAR_DEFAULT="/tmp/9lite-jre/jre17-android-x86_64.tar.xz"
      CLANG_PREFIX="x86_64-linux-android28"
      ;;
    arm64-v8a)
      JRE_TAR_DEFAULT="/tmp/9lite-jre/jre17-android-arm64.tar.xz"
      CLANG_PREFIX="aarch64-linux-android28"
      ;;
  esac
  TAR="${JRE_TAR:-$JRE_TAR_DEFAULT}"
  [ -f "$TAR" ] || { echo "missing JRE archive $TAR" >&2; exit 1; }
  [ -x "$TOOL/$CLANG_PREFIX-clang" ] || { echo "clang not found: $TOOL/$CLANG_PREFIX-clang" >&2; exit 1; }
done

rm -rf "$ASSETS"
mkdir -p "$ASSETS/lib" "$ASSETS/run"

echo "copying 9Lite runtime jars"
cp "$STAGED"/*.jar "$ASSETS/lib/"
cp "$CACIO/cacio-tta-9lite.jar" "$CACIO/cacio-shared-SNAPSHOT.jar" "$ASSETS/lib/"
cp "$SHIM" "$ASSETS/lib/9lite-android-shim.jar"
cp "$ANDROID/shim/build/9lite-jdk-patch.jar" "$ASSETS/lib/9lite-jdk-patch.jar"

echo "copying client config"
cp "$ANDROID/dev/run/config.json" "$ASSETS/run/config.json"
cp "$ANDROID/dev/run/xteas.json" "$ASSETS/run/xteas.json"
cat > "$ASSETS/run/9lite-config.json" <<'JSON'
{
  "runelite": {
    "automaticResizeType": "Keep window size",
    "containInScreen2": "RESIZING",
    "uiEnableCustomChrome": "false",
    "clientBounds": "0:0:1280:720:g",
    "clientMaximized": "true",
    "enableTrayIcon": "false"
  },
  "graphics": {
    "resizableSd": "true"
  }
}
JSON

for ABI in "${ABIS[@]}"; do
  case "$ABI" in
    x86_64)
      JRE_TAR_DEFAULT="/tmp/9lite-jre/jre17-android-x86_64.tar.xz"
      CLANG_PREFIX="x86_64-linux-android28"
      ;;
    arm64-v8a)
      JRE_TAR_DEFAULT="/tmp/9lite-jre/jre17-android-arm64.tar.xz"
      CLANG_PREFIX="aarch64-linux-android28"
      ;;
  esac
  TAR="${JRE_TAR:-$JRE_TAR_DEFAULT}"
  CLANG="$TOOL/$CLANG_PREFIX-clang"
  WORK="$(mktemp -d)"
  trap 'rm -rf "$WORK"' EXIT

  echo "staging ABI $ABI"
  echo "unpacking JRE from $TAR"
  tar -xJf "$TAR" -C "$WORK"

  echo "building fake libawt_xawt.so"
  "$CLANG" --target="$CLANG_PREFIX" -shared -fPIC -O2 \
    -o "$WORK/lib/libawt_xawt.so" "$HERE/fake-xawt/xawt_fake.c" \
    -Wl,-soname,libawt_xawt.so \
    -Wl,-z,max-page-size=16384 \
    -L"$WORK/lib" -L"$WORK/lib/server" \
    -Wl,--no-as-needed -lawt_headless \
    -Wl,--allow-shlib-undefined

  echo "building JRE zip"
  (cd "$WORK" && zip -q -r -6 "$ASSETS/jre-$ABI.zip" .)

  rm -rf "$WORK"
  trap - EXIT
done

echo "spike-$(date +%s)" > "$ASSETS/version"

echo "staged:"
du -sh "$ASSETS" "$ASSETS"/jre-*.zip "$ASSETS/lib"
ls "$ASSETS/lib" | wc -l
