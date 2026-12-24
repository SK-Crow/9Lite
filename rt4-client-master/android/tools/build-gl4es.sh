#!/usr/bin/env bash
# Builds libgl4es.so (GL4ES, MIT) and libninegl.so for the Android ABIs.
#
# Usage: android/tools/build-gl4es.sh [abi ...]   (default: arm64-v8a x86_64)
set -euo pipefail

ANDROID_DIR="$(cd "$(dirname "$0")/.." && pwd)"
NATIVE_DIR="$ANDROID_DIR/native"
GL4ES_SRC="$NATIVE_DIR/gl4es"
OUT_DIR="$ANDROID_DIR/app/src/main/jniLibs"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
NDK="${ANDROID_NDK_HOME:-$SDK/ndk/28.2.13676358}"
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
CMAKE="${CMAKE:-$(command -v cmake || echo /home/linuxbrew/.linuxbrew/bin/cmake)}"
NINJA="${NINJA:-$(command -v ninja || echo /home/linuxbrew/.linuxbrew/bin/ninja)}"
PLATFORM=28

if [ $# -eq 0 ]; then
    set -- arm64-v8a x86_64
fi

for abi in "$@"; do
    echo "== $abi =="
    build="$NATIVE_DIR/build-$abi"
    rm -rf "$build"
    mkdir -p "$build"
    "$CMAKE" -S "$GL4ES_SRC" -B "$build/gl4es" -G Ninja \
        -DCMAKE_MAKE_PROGRAM="$NINJA" \
        -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
        -DANDROID_ABI="$abi" -DANDROID_PLATFORM="$PLATFORM" \
        -DANDROID=ON -DNOX11=ON -DNO_GBM=ON -DNO_INIT_CONSTRUCTOR=ON \
        -DUSE_ANDROID_LOG=ON -DEGL_WRAPPER=OFF -DSTATICLIB=OFF -DGL4ES_AS_LIB=ON \
        -DCMAKE_BUILD_TYPE=Release
    "$CMAKE" --build "$build/gl4es" -j"$(nproc)" --target GL

    case "$abi" in
        arm64-v8a) target=aarch64-linux-android$PLATFORM ;;
        armeabi-v7a) target=armv7a-linux-androideabi$PLATFORM ;;
        x86_64) target=x86_64-linux-android$PLATFORM ;;
        x86) target=i686-linux-android$PLATFORM ;;
        *) echo "unknown ABI $abi"; exit 1 ;;
    esac
    mkdir -p "$OUT_DIR/$abi"
    cp "$build/gl4es/src/libgl4es.so" "$OUT_DIR/$abi/libgl4es.so"

    "$TOOLCHAIN/bin/${target}-clang" -shared -fPIC -O2 \
        -DANDROID \
        -I"$GL4ES_SRC/include" -I"$TOOLCHAIN/sysroot/usr/include" \
        -o "$OUT_DIR/$abi/libninegl.so" \
        "$NATIVE_DIR/ninegl.c" "$NATIVE_DIR/AndroidGLNative.c" \
        -L"$OUT_DIR/$abi" -lgl4es -lEGL -llog -lm \
        -Wl,-rpath,'$ORIGIN' -Wl,--no-undefined \
        -Wl,-z,max-page-size=16384
    echo "built $OUT_DIR/$abi/libgl4es.so and libninegl.so"
done
