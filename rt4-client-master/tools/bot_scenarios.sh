#!/usr/bin/env bash
# Scenario runner for phase F of docs/BOT_PLAN.md (the humanity scorecard).
#
# Each run uses one local test server (2009scape-master, read only), throwaway
# saves, a headless SD bot client through tools/vx (Xvfb) and, where the scene
# needs a person or a monster, a second headless client. Output is appended with
# a HH:MM:SS.mmm timestamp so tools/bot_scorecard.py can measure replies, pauses
# and the time a walk takes.
#
#   tools/bot_scenarios.sh social      5 min: a second player speaks, asks, PMs, leaves
#   tools/bot_scenarios.sh interrupt  10 min: a monster attacks mid-fishing
#   tools/bot_scenarios.sh repair      5 min: a goal across the Al Kharid toll gate
#   tools/bot_scenarios.sh long       20 min: the scorecard, restarted at 10 min
#                                     (BENCH_MINUTES=<n> changes the length)
#   tools/bot_scenarios.sh stop       stop anything tagged fsc and clean leftovers
#
# Nothing here touches the owner's display, client or saves: clients go through
# tools/vx on Xvfb and carry -D9lite.testRun=fsc..., tools/killtest stops only
# tagged processes, and the throwaway saves have names no other run uses.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
RT="$(cd "$ROOT/.." && pwd)"
SERVER_DIR="$RT/2009scape-master/Server"
SAVES="$SERVER_DIR/data/players"
JDK="$ROOT/.tools/jdk-11/bin/java"
TAG="fsc"
SCOREDIR="$ROOT/docs/screenshots"
WORK=""
SCENARIO=""
USERS=""
LAST_PID=""

stamp() { # logfile command...
	local log="$1"
	shift
	"$@" 2>&1 | python3 -u -c '
import sys, time
out = open(sys.argv[1], "a", buffering=1)
for line in sys.stdin:
    now = time.time()
    stamp = time.strftime("%H:%M:%S", time.localtime(now)) + ".%03d" % int((now % 1) * 1000)
    out.write(stamp + " " + line.rstrip("\n") + "\n")
' "$log"
}

wait_port() { # port
	local port="$1"
	for _ in $(seq 1 160); do
		if (exec 3<>"/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
			exec 3<&- 3>&-
			return 0
		fi
		sleep 0.5
	done
	return 1
}

prepare() { # scenario name
	SCENARIO="$1"
	WORK="$HOME/9lite-f-$SCENARIO"
	rm -rf "$WORK"
	mkdir -p "$WORK/client" "$WORK/bot" "$WORK/talkclient" "$WORK/talkbot" "$WORK/lib"
	cp "$ROOT/shell/build/appimage/lib/"*.jar "$WORK/lib/"
	cp "$ROOT/shell/build/libs/shell.jar" "$WORK/lib/shell.jar"
	cp "$ROOT/client/build/libs/client-1.5.0.jar" "$WORK/lib/client-1.5.0.jar"
	if [ -f "$ROOT/config.json" ]; then
		cp "$ROOT/config.json" "$WORK/config.json.owner"
	fi
	sed 's/play\.2009scape\.org/127.0.0.1/g' "$ROOT/client/config.json" > "$ROOT/config.json"
	# The server prefixes the config path with its working directory (Server/), so
	# the path is relative to Server/ and the data folder stays in 2009scape-master.
	( cd "$SERVER_DIR" && setsid "$JDK" "-D9lite.testRun=${TAG}srv" -jar ../builddir/server.jar \
		"../../rt4-client-master/tools/testworld.conf" >> "$WORK/server.log" 2>&1 & )
	if ! wait_port 43595; then
		echo "bot_scenarios: server did not open 43595; tail of $WORK/server.log:"
		tail -n 20 "$WORK/server.log" || true
		exit 1
	fi
	echo "bot_scenarios: $SCENARIO run, work dir $WORK"
}

seed() { # username, arguments...
	local user="$1"
	shift
	USERS="$USERS $user"
	python3 "$ROOT/tools/bot_seed.py" --out "$SAVES/$user.json" "$@"
}

# The model is switched off for the scenario runs: a missing model file makes
# BotBrain fall back to its own rules, and port 8199 keeps it away from the
# owner's llama-server on 8099.
launch_bot() { # logfile bot_home client_home extra flags...
	local log="$1" home="$2" client="$3"
	shift 3
	stamp "$log" "$ROOT/tools/vx" "$JDK" -Xmx768m \
		"-D9lite.botHeadless=true" "-D9lite.botAuto=true" "-D9lite.botPass=x" \
		"-D9lite.botThinkMs=3000" "-D9lite.forceSD=true" "-D9lite.mute=true" \
		"-DclientFps=10" "-D9lite.debugBot=true" "-D9lite.botTalk=true" \
		"-D9lite.botChatLog=true" "-D9lite.llmPort=8199" "-D9lite.llmDir=/nonexistent" \
		"-D9lite.llmModel=/nonexistent.gguf" \
		"-D9lite.testRun=${TAG}bot" "-D9lite.botHome=$home" "-DclientHomeOverride=$client" \
		"$@" \
		-cp "$WORK/lib/shell.jar:$WORK/lib/client-1.5.0.jar:$WORK/lib/*" \
		net.runelite.client.LiteUI &
	LAST_PID=$!
}

launch_talker() { # logfile talker_home talker_client extra flags...
	local log="$1" home="$2" client="$3"
	shift 3
	stamp "$log" "$ROOT/tools/vx" "$JDK" -Xmx512m \
		"-D9lite.botHeadless=true" "-D9lite.botPass=x" "-D9lite.botTalk=false" \
		"-D9lite.forceSD=true" "-D9lite.mute=true" "-DclientFps=10" \
		"-D9lite.botChatLog=true" "-D9lite.llmPort=8199" "-D9lite.llmDir=/nonexistent" \
		"-D9lite.llmModel=/nonexistent.gguf" \
		"-D9lite.testRun=${TAG}talk" "-D9lite.botHome=$home" "-DclientHomeOverride=$client" \
		"$@" \
		-cp "$WORK/lib/shell.jar:$WORK/lib/client-1.5.0.jar:$WORK/lib/*" \
		net.runelite.client.LiteUI &
	LAST_PID=$!
}

stop_bot() { # bot_home pid user
	local home="$1" pid="$2" user="${3:-}"
	mkdir -p "$home"
	touch "$home/botstop.txt"
	local n=0
	while kill -0 "$pid" 2>/dev/null && [ "$n" -lt 40 ]; do
		sleep 0.5
		n=$((n + 1))
	done
	# tools/killtest stops only tagged Java processes; this also ends a client that
	# ignored the stop file, and only the one for this account.
	if [ -n "$user" ]; then
		for proc in $(pgrep -f "9lite.botUser=$user" 2>/dev/null || true); do
			kill "$proc" 2>/dev/null || true
		done
	fi
	wait "$pid" 2>/dev/null || true
}

cleanup() {
	"$ROOT/tools/killtest" >/dev/null 2>&1 || true
	for user in $USERS; do
		rm -f "$SAVES/$user.json"
	done
	if [ -n "$WORK" ]; then
		if [ -f "$WORK/config.json.owner" ]; then
			mv "$WORK/config.json.owner" "$ROOT/config.json"
		else
			rm -f "$ROOT/config.json"
		fi
	fi
}

finish() { # keep work dir? ("keep" to leave logs)
	local keep="$HOME/9lite-f-logs"
	mkdir -p "$keep"
	for file in "$WORK"/*.log; do
		[ -f "$file" ] && cp "$file" "$keep/$SCENARIO-$(basename "$file")"
	done
	if [ "${1:-}" = "keep" ]; then
		echo "bot_scenarios: logs kept in $WORK and $keep"
	else
		rm -rf "$WORK"
		echo "bot_scenarios: cleaned $WORK, throwaway saves and config.json; logs in $keep"
	fi
}

# Scenario 1: social. The bot fishes at the swamp net spot while a second player
# says hi, asks a question, sends a private message and teleports away.
run_social() {
	prepare social
	local bot=fsoc1bot man=fsoc2man
	# A log in the bag lets the fish goal start fishing at once; without one the
	# bot walks to a nearby swamp tree for a fire log and stalls on that tree.
	seed $bot --location 3248,3161,0 --skill fishing=12 \
		--item 303:1 --item 590:1 --item 1351:1 --item 1511:2 --item 315:5 --item 995:25
	# Three tiles from the river spot: inside the bot's 4-tile greet range, not on its tile.
	seed $man --location 3245,3161,0 --item 995:25
	launch_bot "$WORK/bot.log" "$WORK/bot" "$WORK/client" \
		"-D9lite.botUser=$bot" "-D9lite.botMilestones=off" \
		"-D9lite.botGoalOnly=fish" "-D9lite.botGoalNow=fish"
	local bot_pid=$LAST_PID
	sleep 15
	launch_talker "$WORK/talker.log" "$WORK/talkbot" "$WORK/talkclient" \
		"-D9lite.botUser=$man" \
		"-D9lite.botScript=8000:say hi BigBeefDick;20000:say what are you doing BigBeefDick;34000:tell fsoc1bot|hello there;52000:cmd ::tele 3218 3225"
	local man_pid=$LAST_PID
	sleep 300
	stop_bot "$WORK/talkbot" "$man_pid" "$man"
	stop_bot "$WORK/bot" "$bot_pid" "$bot"
	sleep 2
	python3 "$ROOT/tools/bot_scorecard.py" --scenario social \
		--bot "$WORK/bot.log" --talker "$WORK/talker.log" \
		--out "$SCOREDIR/bot_scorecard_social_step890.txt" || true
	finish
}

# Scenario 2: interruption. The bot fishes at 3247,3161; at 75 s a cow
# (id 81, 8 hitpoints) spawns on the tile beside it. The admin client teleports to
# 3246,3161, spawns the cow there and leaves at once (the three commands are 1.5 s
# apart: three cheat commands in one frame are not all run). The server keeps a
# player from being attacked by monsters for the first 10 minutes in a region
# (the aggro tolerance, Region.isTolerated) and the bot is an admin besides
# (::allowaggro true clears the admin part), so a fishing bot was never attacked
# on its own. -D9lite.botAttackNearest=2 is the test switch that makes the bot
# attack the monster beside it; BotFish then stops for the fight.
# The first runs used a giant rat: its drop is bones and raw rat meat, and the
# loot rule leaves both on the ground on purpose ("not worth a slot" / raw), so
# nothing was ever picked up. A cow drops a cowhide (100%) under its bones, and
# the bot now looks through the whole pile for a drop it wants. Ten logs in the
# bag keep the fish row from walking to the swamp tree for a fire log (that tree
# answers every chop with "Nothing interesting happens"). The run is 5 minutes
# (the plan says 10): the fight, the drop and the return to the river all happen
# in the first 2 minutes, and the rest only repeats the fishing.
run_interrupt() {
	prepare interrupt
	local bot=fint1bot man=fint2man
	seed $bot --location 3248,3161,0 --skill fishing=12 \
		--item 303:1 --item 590:1 --item 1351:1 --item 1511:10 --item 315:5 --item 1291:1
	seed $man --location 3250,3161,0 --item 995:25
	launch_bot "$WORK/bot.log" "$WORK/bot" "$WORK/client" \
		"-D9lite.botUser=$bot" "-D9lite.botMilestones=off" \
		"-D9lite.botGoalOnly=fish" "-D9lite.botGoalNow=fish" \
		"-D9lite.botAttackNearest=2" "-D9lite.botCommand=::allowaggro true"
	local bot_pid=$LAST_PID
	sleep 15
	launch_talker "$WORK/talker.log" "$WORK/talkbot" "$WORK/talkclient" \
		"-D9lite.botUser=$man" \
		"-D9lite.botScript=60000:cmd ::tele 3246 3161;61500:cmd ::npc 81 1;63000:cmd ::tele 3218 3225"
	local man_pid=$LAST_PID
	sleep 300
	stop_bot "$WORK/talkbot" "$man_pid" "$man"
	stop_bot "$WORK/bot" "$bot_pid" "$bot"
	sleep 2
	python3 "$ROOT/tools/bot_scorecard.py" --scenario interrupt --bot "$WORK/bot.log" \
		--out "$SCOREDIR/bot_scorecard_interrupt_step890.txt" || true
	finish
}

# Scenario 3: repair. The bot starts on the Lumbridge side of the Al Kharid toll
# gate with 10 gp and is asked to walk across to the Al Kharid shore. The gate is
# a fence with one gate; the bot must find it and pay the toll in under 30 s.
run_repair() {
	prepare repair
	local bot=fsrep1bot
	seed $bot --location 3266,3228,0 --skill fishing=12 \
		--item 303:1 --item 1511:2 --item 995:10 --item 315:5
	launch_bot "$WORK/bot.log" "$WORK/bot" "$WORK/client" \
		"-D9lite.botUser=$bot" "-D9lite.botMilestones=off" \
		"-D9lite.botGoalOnly=fish" "-D9lite.botTripTo=3276,3140"
	local bot_pid=$LAST_PID
	sleep 300
	stop_bot "$WORK/bot" "$bot_pid" "$bot"
	sleep 2
	python3 "$ROOT/tools/bot_scorecard.py" --scenario repair --bot "$WORK/bot.log" \
		--out "$SCOREDIR/bot_scorecard_repair_step890.txt" || true
	finish
}

# Scenario 4: the benchmark. A starter-plus character works the milestone list
# from Lumbridge, with its own temperament file. Step 894: the run is 20 min by
# default (BENCH_MINUTES=<n> changes it). The bot is stopped cleanly at halfway
# and started again from the same bot home, so the session plan and the milestone
# state are picked up from disk (continuity).
run_long() {
	prepare long
	local bot=flong1bot
	local total="${BENCH_MINUTES:-20}"
	local half=$((total / 2))
	cat > "$WORK/character.json" <<'JSON'
{
  "name": "FScore",
  "temperament": { "curiosity": 7, "caution": 4, "patience": 8, "chattiness": 6 },
  "tastes": ["likes fishing over fighting", "enjoys a walk by the river"],
  "ambition": "fishing 15"
}
JSON
	seed $bot --location 3222,3220,0 \
		--skill attack=12 --skill strength=12 --skill defence=12 --skill hitpoints=12 \
		--skill woodcutting=12 --skill mining=12 --skill fishing=12 --skill cooking=12 \
		--skill prayer=12 \
		--worn 0:1137 --worn 3:1291 --worn 4:1117 --worn 5:1171 --worn 7:1075 \
		--item 303:1 --item 590:1 --item 1351:1 --item 1265:1 --item 1511:3 --item 315:5 --item 995:25
	cp "$SAVES/$bot.json" "$WORK/before.json"
	launch_bot "$WORK/bot.log" "$WORK/bot" "$WORK/client" \
		"-D9lite.botUser=$bot" "-D9lite.botCharacter=$WORK/character.json"
	local bot_pid=$LAST_PID
	sleep $((half * 60))
	stop_bot "$WORK/bot" "$bot_pid" "$bot"
	sleep 5
	cp "$SAVES/$bot.json" "$WORK/mid.json" 2>/dev/null || true
	rm -f "$WORK/bot/botstop.txt"
	launch_bot "$WORK/bot.log" "$WORK/bot" "$WORK/client" \
		"-D9lite.botUser=$bot" "-D9lite.botCharacter=$WORK/character.json"
	bot_pid=$LAST_PID
	sleep $((half * 60))
	stop_bot "$WORK/bot" "$bot_pid" "$bot"
	sleep 5
	cp "$SAVES/$bot.json" "$WORK/after.json" 2>/dev/null || true
	local extra=()
	[ -f "$HOME/9lite-f-logs/social-bot.log" ] && extra+=(--social "$HOME/9lite-f-logs/social-bot.log")
	[ -f "$HOME/9lite-f-logs/interrupt-bot.log" ] && extra+=(--interrupt "$HOME/9lite-f-logs/interrupt-bot.log")
	[ -f "$HOME/9lite-f-logs/repair-bot.log" ] && extra+=(--repair "$HOME/9lite-f-logs/repair-bot.log")
	python3 "$ROOT/tools/bot_scorecard.py" --scenario long --minutes "$total" \
		--bot "$WORK/bot.log" --save-before "$WORK/before.json" --save-after "$WORK/after.json" \
		"${extra[@]}" --out "$SCOREDIR/bot_scorecard_long_step890.txt" || true
	finish
}

stop_all() {
	"$ROOT/tools/killtest" || true
	rm -f "$ROOT/config.json"
	for dir in "$HOME"/9lite-f-*; do
		[ -d "$dir" ] && rm -rf "$dir"
	done
}

case "${1:-}" in
	social) trap cleanup EXIT; run_social ;;
	interrupt) trap cleanup EXIT; run_interrupt ;;
	repair) trap cleanup EXIT; run_repair ;;
	long) trap cleanup EXIT; run_long ;;
	stop) stop_all ;;
	*)
		echo "usage: tools/bot_scenarios.sh social|interrupt|repair|long|stop" >&2
		exit 2
		;;
esac
