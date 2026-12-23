#!/usr/bin/env bash
# Phase 0 desktop dry run: run the unmodified 9Lite shell (LiteUI) under
# Caciocavallo on a host JDK 17 with an off-screen 1280x720 virtual screen,
# then save the virtual screen to a PNG.
#
# Everything runs through tools/vx (Xvfb inside the xvfb distrobox container),
# so nothing appears on the real display. Caciocavallo still does all drawing
# into its own BufferedImage; Xvfb only gives libawt_xawt a display for the
# host JDK's volatile-buffer code path.
set -euo pipefail

DEV="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$DEV/../.." && pwd)"
JAVA="$ROOT/.tools/jdk-17/bin/java"
JAVAC="$ROOT/.tools/jdk-17/bin/javac"
CACIO="$DEV/cacio"
STAGED="$ROOT/build/appimage/9Lite.AppDir/usr/lib/9lite/lib"

mkdir -p "$DEV/classes" "$DEV/home" "$DEV/tmp" "$DEV/run"
if [ ! -f "$STAGED/shell.jar" ] || [ ! -f "$STAGED/client-1.2.0.jar" ]; then
	echo "missing staged desktop jars in $STAGED; run ./gradlew :shell:stageAppImageRuntime first" >&2
	exit 1
fi

"$JAVAC" -cp "$STAGED/*" -d "$DEV/classes" "$DEV/CacioRepaintFix.java" "$DEV/DesktopCacioProbe.java"

cd "$DEV/run"
"$ROOT/tools/vx" env LD_LIBRARY_PATH=/nonexistent timeout 65 "$JAVA" \
	-javaagent:"$CACIO/cacio-desktop-agent.jar" \
	-Xbootclasspath/a:"$CACIO/cacio-tta-desktop.jar:$CACIO/cacio-shared-1.18.jar" \
	-Djava.awt.headless=false \
	-Dcacio.managed.screensize=1280x720 \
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
	-D9lite.testRun=cacio-desktop-probe \
	-Dprobe.waitMs="${PROBE_WAIT_MS:-20000}" \
	-Dprobe.out="${PROBE_OUT:-$DEV/shot.png}" \
	-Dprobe.clickPlugins="${PROBE_CLICK_PLUGINS:-false}" \
	-Dprobe.clickX="${PROBE_CLICK_X:-1000}" \
	-Dprobe.clickY="${PROBE_CLICK_Y:-30}" \
	-Dprobe.click2="${PROBE_CLICK2:-false}" \
	-Dprobe.click2X="${PROBE_CLICK2_X:-1000}" \
	-Dprobe.click2Y="${PROBE_CLICK2_Y:-30}" \
	-Dprobe.clickTabTip="${PROBE_CLICK_TAB_TIP:-}" \
	-cp "$DEV/classes:$STAGED/*" \
	DesktopCacioProbe
