#!/bin/bash
# Runs 2009Lite on your own screen with the click log on.
#
# Use this when you want the client to write down every click you make, so the
# bot code can be taught the same rows a player uses. It is your own account,
# your own config and your own screen. Nothing here is headless: use
# tools/vx for test runs instead.
#
#   ./tools/run-logged.sh              log to logs/player-<date>.log
#   ./tools/run-logged.sh /tmp/me.log  log to the file you name
#
# Each click prints one line:
#   Click: action 47 id 12345 key 530... arg1 0 arg2 0 player 3108,9522 menu
# action is the row's code, id the thing (object, item or npc), arg1/arg2 its
# numbers, player the world tile you stood on, and menu for a right-click row or
# left for a plain click. With -D9lite.debugFollow the page text and your
# position are printed too.
set -u

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOG="${1:-$ROOT/logs/player-$(date +%Y%m%d-%H%M%S).log}"
mkdir -p "$(dirname "$LOG")"
cd "$ROOT"

echo "log: $LOG"
"$ROOT/.tools/jdk-11/bin/java" \
	-D9lite.debugClicks=true \
	-D9lite.debugFollow=true \
	-cp "$ROOT/shell/build/libs/shell.jar:$ROOT/client/build/libs/client-1.2.0.jar:$ROOT/shell/build/appimage/lib/*" \
	net.runelite.client.LiteUI 2>&1 | tee "$LOG"
