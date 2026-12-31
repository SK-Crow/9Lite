#!/bin/bash
# Runs every check this project has that does not need a person at the screen.
#
#   tools/selfcheck.sh [path/to/9Lite.AppImage]
#
# The documentation checks always run. The shell's offline checks run when an
# AppImage is given (or the release one at the repo root is found), because they
# need the built binary rather than the source tree.
#
# Everything runs headless through tools/vx, and the game data and HOME point at
# temporary directories, so a run never touches the player's own 9lite config or
# their desktop. Prints one line per check and exits non-zero if any failed.
set -u
cd "$(dirname "$0")/.." || exit 1

failed=0
declare -a results

report() { # name, status, detail
	if [ "$2" -eq 0 ]; then
		results+=("PASS  $1${3:+  ($3)}")
	else
		results+=("FAIL  $1${3:+  ($3)}")
		failed=1
	fi
}

echo "== documentation =="
out=$(python3 tools/gen_settings.py --check 2>&1)
report "docs/SETTINGS.md current" $? "$(echo "$out" | tail -1)"

out=$(python3 tools/check_plugins.py 2>&1)
report "docs/PLUGINS.md covers every plugin" $? "$(echo "$out" | tail -1)"

out=$(python3 tools/check_screenshots.py 2>&1)
report "every screenshot the docs name exists" $? "$(echo "$out" | tail -1)"

out=$(python3 tools/check_guide_lines.py 2>&1)
report "every guide journal phrase is in the server's text" $? "$(echo "$out" | tail -1)"

out=$(python3 tools/gen_screenshot_index.py --check 2>&1)
report "docs/SCREENSHOT_INDEX.md current" $? "$(echo "$out" | tail -1)"

# The only killer a test session may use: it finds a test run by its own tag and
# skips the AppImage the owner plays in. --list must always work and kill nothing.
out=$(tools/killtest --list 2>&1)
report "tools/killtest works and kills nothing with --list" $? "$(echo "$out" | tail -1)"

# The offline checks need a binary; skip them with a clear line when there is none.
appimage="${1:-}"
if [ -z "$appimage" ]; then
	# The release build lands beside this folder, not inside it.
	for candidate in ./9Lite-1.5.0-x86_64.AppImage ../9Lite-1.5.0-x86_64.AppImage; do
		if [ -x "$candidate" ]; then
			appimage="$candidate"
			break
		fi
	done
fi
if [ -z "$appimage" ] || [ ! -x "$appimage" ]; then
	echo "== shell checks skipped: no AppImage given and none at the repo root =="
else
	echo "== shell checks ($appimage) =="
	work=$(mktemp -d)
	trap 'rm -rf "$work"; rm -f 9lite-*.json' EXIT
	mkdir -p "$work/home"
	# HOME must be overridden *inside* the container, not out here: tools/vx runs
	# through distrobox, and a rootless podman store lives under the caller's HOME,
	# so exporting a temporary HOME first makes the container look missing.
	for flag in --xp-tracker-test --keyremap-test --input-cancel-test --progress-bar-test --camera-test --fight-caves-test --god-wars-test --bossing-minigames-test --panel-refresh-test --corporeal-test --torment-test --dagannoth-test --kalphite-queen-test --pest-control-test --mage-training-test --warriors-guild-test --kbd-mithril-test --attack-styles-test --fps-control-test --inventory-grid-test --mouse-tooltips-test --timestamp-test --examine-test --inventory-viewer-test --chat-history-test --smelting-test --report-button-test --cooking-test --ammo-test --implings-test --random-events-test --item-prices-test --virtual-levels-test \
		--config-panel-test --config-self-test --config-items-test --infobox-test --overlay-mouse-test --infobox-click-test --icons-test \
		--tile-test --ground-items-test --bank-value-test --bank-organizer-test --agility-test --error-popup-test --host-dialog-test --fullscreen-test --plugin-test --plugin-toggle-test --boss-timer-test --doorkicker-test \
		--swapper-test --shiftdrop-test --itemstats-test --server-debug-chat-test --quest-sheet-test --quest-place-test --quest-filter-test --quest-sort-test --quest-mark-test --search-escape-test --quest-helper-test --quest-arrow-test --press-text-test --wheel-zoom-test --tab-reply-test --bot-guard-test --bot-reach-test --bot-chat-test --bot-random-event-test --bot-gear-test --bot-director-test --bot-milestones-test --bot-memory-test; do
		out=$(timeout 180 tools/vx env NINE_LITE_DATA_DIR="$work/data" HOME="$work/home" \
			APPIMAGE_EXTRACT_AND_RUN=1 "$appimage" "$flag" 2>&1)
		status=$?
		errors=$(echo "$out" | grep -cE "Exception|Error:")
		[ "$status" -eq 0 ] && [ "$errors" -eq 0 ] || status=1
		report "$flag" $status "$(echo "$out" | grep -E "^${flag#--}|^plugin-toggle-test|^check_" | tail -1 | cut -c1-90)"
	done
fi

echo
printf '%s\n' "${results[@]}"
if [ "$failed" -ne 0 ]; then
	echo "selfcheck: FAILED"
	exit 1
fi
echo "selfcheck: all checks passed"
