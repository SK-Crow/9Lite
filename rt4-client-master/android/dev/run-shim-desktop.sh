#!/usr/bin/env bash
# Desktop dry run of the actual Android shim (net.ninelite.android.AndroidLite) under
# Caciocavallo on a host JDK 17 with an off-screen virtual screen, via tools/vx.
# The virtual screen is the same 1067x600 used on the 16:9 emulator. Frames go to
# shimrun/frames.bin and input is accepted on 127.0.0.1:39311 (android/dev/input.py).
set -euo pipefail

DEV="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$DEV/../.." && pwd)"
ANDROID="$ROOT/android"
JAVA="$ROOT/.tools/jdk-17/bin/java"
STAGED="$ROOT/build/appimage/9Lite.AppDir/usr/lib/9lite/lib"
CACIO="$ROOT/android/cacio"
SHIM="$ROOT/android/shim/build/9lite-android-shim.jar"
RUN="${SHIM_RUN_DIR:-$DEV/shimrun}"
WIDTH="${VIRTUAL_WIDTH:-1067}"
HEIGHT="${VIRTUAL_HEIGHT:-600}"
PORT="${SHIM_PORT:-39311}"

mkdir -p "$RUN" "$DEV/home" "$DEV/tmp"
if [ ! -f "$RUN/config.json" ]; then
  cp "$DEV/run/config.json" "$RUN/config.json"
  cp "$DEV/run/xteas.json" "$RUN/xteas.json"
fi

cd "$RUN"
exec "$ROOT/tools/vx" env LD_LIBRARY_PATH=/nonexistent timeout "${SHIM_TIMEOUT:-180}" "$JAVA" \
  -javaagent:"$SHIM" \
  -Xbootclasspath/a:"$CACIO/cacio-tta-9lite.jar:$CACIO/cacio-shared-SNAPSHOT.jar" \
  --patch-module=java.desktop="$ANDROID/shim/build/9lite-jdk-patch.jar" \
  -Djava.awt.headless=false \
  -Djava.awt.graphicsenv=com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment \
  -Dcacio.managed.screensize=${WIDTH}x${HEIGHT} \
  -Dcacio.font.fontmanager=sun.awt.X11FontManager \
  --add-exports=java.desktop/java.awt=ALL-UNNAMED \
  --add-exports=java.desktop/java.awt.peer=ALL-UNNAMED \
  --add-exports=java.desktop/sun.awt.image=ALL-UNNAMED \
  --add-exports=java.desktop/sun.java2d=ALL-UNNAMED \
  --add-exports=java.desktop/java.awt.dnd.peer=ALL-UNNAMED \
  --add-exports=java.desktop/sun.awt=ALL-UNNAMED \
  --add-exports=java.desktop/sun.awt.event=ALL-UNNAMED \
  --add-exports=java.desktop/sun.awt.datatransfer=ALL-UNNAMED \
  --add-exports=java.desktop/sun.font=ALL-UNNAMED \
  --add-exports=java.base/sun.security.action=ALL-UNNAMED \
  --add-opens=java.base/java.util=ALL-UNNAMED \
  --add-opens=java.desktop/java.awt=ALL-UNNAMED \
  --add-opens=java.desktop/sun.font=ALL-UNNAMED \
  --add-opens=java.desktop/sun.java2d=ALL-UNNAMED \
  --add-opens=java.base/java.lang.reflect=ALL-UNNAMED \
  --add-opens=java.base/java.net=ALL-UNNAMED \
  -Duser.home="$DEV/home" \
  -Djava.io.tmpdir="$DEV/tmp" \
  -D9lite.android.width="$WIDTH" \
  -D9lite.android.height="$HEIGHT" \
  -D9lite.android.frames="$RUN/frames.bin" \
  -D9lite.android.port="$PORT" \
  -D9lite.android.debugTabs=true \
  -D9lite.debugKeys=true \
  -D9lite.debugMouse=true \
  -cp "$SHIM:$STAGED/*" \
  net.ninelite.android.AndroidLite
