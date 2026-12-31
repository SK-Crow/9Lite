#!/usr/bin/env bash
# Builds a self-contained 9Lite AppImage: the shell, the RT4 client, every
# runtime dependency and a jlink'd Java 11 runtime.
#
# Usage:
#   tools/build-appimage.sh [output.AppImage]
#
# Default output: ../9Lite-<version>-x86_64.AppImage (the repo's parent folder).
#
# Requires a JDK 11 at $JAVA_HOME or .tools/jdk-11. appimagetool is downloaded
# into .tools/appimagetool (not committed) and run extracted, so no FUSE
# support is needed on the build host.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${NINE_LITE_VERSION:-1.5.0}"
OUT="${1:-$(dirname "$ROOT")/9Lite-${VERSION}-x86_64.AppImage}"
# Prefer the project-local JDK 11: Gradle 7.4.2 and Kotlin 1.4.10 cannot run
# on the system JDK 25 that may be in JAVA_HOME.
if [ -n "${NINE_LITE_JDK:-}" ]; then
	JDK="$NINE_LITE_JDK"
elif [ -x "$ROOT/.tools/jdk-11/bin/jlink" ]; then
	JDK="$ROOT/.tools/jdk-11"
else
	JDK="${JAVA_HOME:-}"
fi

if [ "$(uname -m)" != "x86_64" ]; then
	echo "build-appimage: only x86_64 is supported (got $(uname -m))." >&2
	exit 1
fi

if [ ! -x "$JDK/bin/jlink" ] || [ ! -x "$JDK/bin/java" ]; then
	echo "build-appimage: no JDK at $JDK" >&2
	echo "Put a JDK 11 in .tools/jdk-11 or point NINE_LITE_JDK at one." >&2
	exit 1
fi

JAVA_MAJOR="$("$JDK/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)"
if [ "$JAVA_MAJOR" != "11" ]; then
	echo "build-appimage: JDK 11 is required, $JDK reports Java $JAVA_MAJOR." >&2
	exit 1
fi

cd "$ROOT"

echo "==> staging the shell runtime"
JAVA_HOME="$JDK" ./gradlew --no-daemon :shell:stageAppImageRuntime

BUILD="$ROOT/build/appimage"
APPDIR="$BUILD/9Lite.AppDir"
rm -rf "$APPDIR"
install -d \
	"$APPDIR/usr/bin" \
	"$APPDIR/usr/lib/9lite/lib" \
	"$APPDIR/usr/share/applications" \
	"$APPDIR/usr/share/metainfo" \
	"$APPDIR/usr/share/9lite" \
	"$APPDIR/usr/share/doc/9lite"

cp "$ROOT"/shell/build/appimage/lib/*.jar "$APPDIR/usr/lib/9lite/lib/"
# A copy can land with zero-filled holes (25 December 2026: the AppDir shell.jar
# lost 3.7 MB of entries and the launched AppImage died immediately with
# NoClassDefFoundError: net/runelite/api/events/FocusChanged). Check every jar
# against its staged source before packaging, and copy it again once if needed.
for jar in "$ROOT"/shell/build/appimage/lib/*.jar; do
	name="$(basename "$jar")"
	if ! cmp -s "$jar" "$APPDIR/usr/lib/9lite/lib/$name"; then
		echo "build-appimage: copied $name differs from the staged jar; copying it again" >&2
		cp "$jar" "$APPDIR/usr/lib/9lite/lib/$name"
		if ! cmp -s "$jar" "$APPDIR/usr/lib/9lite/lib/$name"; then
			echo "build-appimage: $name is still corrupt after a second copy; check the disk" >&2
			exit 1
		fi
	fi
done

echo "==> bundling the Java 11 runtime"
"$JDK/bin/jlink" \
	--add-modules java.se,jdk.unsupported \
	--strip-debug --no-header-files --no-man-pages --compress=2 \
	--output "$APPDIR/usr/lib/9lite/jre"

echo "==> bundling Xvfb"
# The headless bot still needs an X server because AWT's Applet throws without a
# display (docs/QUESTIONS.md, step 421). The launcher starts this private Xvfb
# when DISPLAY is unset, so a bot can run on a machine with no desktop at all.
# The binary and its non-glibc libraries come from a local copy, the host, or the
# xvfb build container; the target's own glibc and X11 socket directory are used.
XVFB_OUT="$APPDIR/usr/lib/9lite/xvfb"
install -d "$XVFB_OUT/bin" "$XVFB_OUT/lib"
XVFB_FROM_CONTAINER=""
if [ -n "${NINE_LITE_XVFB:-}" ] && [ -x "${NINE_LITE_XVFB}" ]; then
	cp "$NINE_LITE_XVFB" "$XVFB_OUT/bin/Xvfb"
elif [ -x "$ROOT/tools/xvfb/Xvfb" ]; then
	cp "$ROOT/tools/xvfb/Xvfb" "$XVFB_OUT/bin/Xvfb"
elif [ -x /usr/bin/Xvfb ]; then
	cp /usr/bin/Xvfb "$XVFB_OUT/bin/Xvfb"
elif command -v podman >/dev/null 2>&1 && podman container exists xvfb 2>/dev/null \
	&& podman exec xvfb test -x /usr/bin/Xvfb 2>/dev/null; then
	podman exec xvfb cat /usr/bin/Xvfb > "$XVFB_OUT/bin/Xvfb"
	XVFB_FROM_CONTAINER=1
else
	echo "build-appimage: no Xvfb found; install xorg-x11-server-Xvfb or set NINE_LITE_XVFB" >&2
	exit 1
fi
chmod 755 "$XVFB_OUT/bin/Xvfb"
if [ -n "$XVFB_FROM_CONTAINER" ]; then
	podman exec xvfb ldd /usr/bin/Xvfb > "$XVFB_OUT/ldd.txt"
else
	ldd "$XVFB_OUT/bin/Xvfb" > "$XVFB_OUT/ldd.txt"
fi
while read -r lib; do
	base="$(basename "$lib")"
	case "$base" in
		libc.so.*|libm.so.*|libdl.so.*|libpthread.so.*|librt.so.*|ld-linux*.so.*) continue ;;
	esac
	if [ -n "$XVFB_FROM_CONTAINER" ]; then
		podman exec xvfb cat "$lib" > "$XVFB_OUT/lib/$base"
	else
		cp -L "$lib" "$XVFB_OUT/lib/$base"
	fi
done < <(awk '/=>/ { for (i = 1; i <= NF; i++) if ($i == "=>") { print $(i + 1); break } }' "$XVFB_OUT/ldd.txt")
rm -f "$XVFB_OUT/ldd.txt"
echo "    Xvfb $(du -sh "$XVFB_OUT" | cut -f1)"

echo "==> bundling the bot's model server"
# llama.cpp's llama-server only (MIT, see docs/THIRD_PARTY.md), about 30 MB. The
# model weights stay out of the image: they are a 490 MB one-time download into
# ~/.local/share/9lite/llm by tools/fetch-llm-model.sh, so a rebuild stays quick.
SERVER_SRC="$(find "$ROOT/tools/llm" -maxdepth 2 -type d -name 'llama-b*' 2>/dev/null | head -n 1)"
if [ -n "$SERVER_SRC" ] && [ -x "$SERVER_SRC/llama-server" ]; then
	install -d "$APPDIR/usr/lib/9lite/llm/bin"
	install -m755 "$SERVER_SRC/llama-server" "$APPDIR/usr/lib/9lite/llm/bin/"
	cp -P "$SERVER_SRC"/lib*.so* "$APPDIR/usr/lib/9lite/llm/bin/"
	echo "    llama-server from $(basename "$SERVER_SRC") ($(du -sh "$APPDIR/usr/lib/9lite/llm" | cut -f1))"
else
	echo "    WARNING: no llama.cpp build in tools/llm; the bot will not talk" >&2
fi

install -m755 "$ROOT/tools/appimage/9lite" "$APPDIR/usr/bin/9lite"
install -m755 "$ROOT/tools/appimage/AppRun" "$APPDIR/AppRun"

for size in 16 24 32 48 64 128; do
	install -Dm644 \
		"$ROOT/shell/src/main/resources/net/runelite/client/ui/icons/9lite_${size}.png" \
		"$APPDIR/usr/share/icons/hicolor/${size}x${size}/apps/9lite.png"
done
install -m644 "$ROOT/shell/src/main/resources/net/runelite/client/ui/icons/9lite_128.png" \
	"$APPDIR/9lite.png"
ln -sfn 9lite.png "$APPDIR/.DirIcon"

install -m644 "$ROOT/tools/appimage/9lite.desktop" "$APPDIR/9lite.desktop"
install -m644 "$ROOT/tools/appimage/9lite.desktop" \
	"$APPDIR/usr/share/applications/9lite.desktop"
install -m644 "$ROOT/tools/appimage/org.ninelite.NineLite.appdata.xml" \
	"$APPDIR/usr/share/metainfo/org.ninelite.NineLite.appdata.xml"

# Default client config for the first run, plus the license material a
# redistributed binary has to carry.
install -m644 "$ROOT/client/config.json" "$APPDIR/usr/share/9lite/config.json"
# The region keys the extended scene needs; the launcher copies this into the data
# directory. Shipping config.json without it drew far terrain with no scenery.
install -m644 "$ROOT/client/xteas.json" "$APPDIR/usr/share/9lite/xteas.json"
install -m644 "$ROOT/LICENSE" "$APPDIR/usr/share/doc/9lite/LICENSE"
install -m644 "$ROOT/docs/THIRD_PARTY.md" "$APPDIR/usr/share/doc/9lite/THIRD_PARTY.md"
install -m644 "$ROOT/tools/appimage/Xvfb-NOTICE" "$APPDIR/usr/share/doc/9lite/Xvfb-NOTICE"
install -m644 "$ROOT/tools/appimage/Xvfb-GPL-2.0-only.txt" "$APPDIR/usr/share/doc/9lite/Xvfb-GPL-2.0-only.txt"

TOOL_CACHE="$ROOT/.tools/appimagetool"
TOOL="$TOOL_CACHE/squashfs-root/AppRun"
if [ ! -x "$TOOL" ]; then
	echo "==> fetching appimagetool"
	mkdir -p "$TOOL_CACHE"
	curl -fL --retry 3 \
		-o "$TOOL_CACHE/appimagetool-x86_64.AppImage" \
		"https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage"
	chmod +x "$TOOL_CACHE/appimagetool-x86_64.AppImage"
	(cd "$TOOL_CACHE" && ./appimagetool-x86_64.AppImage --appimage-extract >/dev/null)
fi

echo "==> packaging $OUT"
# Package into the build tree first and only move the finished image into place.
# appimagetool cannot always create the destination directly - run from inside a
# distrobox container it cannot write the project root, and it deletes whatever
# was there before it starts - so a failed build used to take the working
# release AppImage with it.
STAGE="$(dirname "$APPDIR")/$(basename "$OUT")"
mkdir -p "$(dirname "$OUT")"
rm -f "$STAGE"
if ! env ARCH=x86_64 "$TOOL" "$APPDIR" "$STAGE"; then
	echo "ERROR: packaging failed; $OUT was left as it was" >&2
	rm -f "$STAGE"
	exit 1
fi
chmod +x "$STAGE"
if [ "$STAGE" != "$OUT" ]; then
	if ! mv -f "$STAGE" "$OUT"; then
		echo "ERROR: built $STAGE but could not move it to $OUT; the built file is kept" >&2
		exit 1
	fi
fi

echo "==> built $OUT ($(du -h "$OUT" | cut -f1))"
