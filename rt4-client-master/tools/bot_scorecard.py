#!/usr/bin/env python3
"""Phase F scorecard for BigBeefDick (docs/BOT_PLAN.md, section 11 and phase F).

Reads the logs the bot already writes (timestamped by tools/bot_scenarios.sh as
`HH:MM:SS.mmm <line>`) and, for the long run, the test save before and after.
It never changes the game or the bot: it only counts.

  --scenario social      replies, reply times, work resumed after each reply
  --scenario interrupt   fight mid-fishing, drop picked up, fishing resumed
  --scenario repair      walk across the Al Kharid toll gate: found the gate in < 30 s
  --scenario long        the 12 traits from BOT_PLAN.md section 2 and the benchmark pass
                         rule (pass: 8 of 12 traits; 20 min by default, restarted at
                         halfway). --social/--interrupt/--repair add the
                         scenario logs, --save-before/--save-after give the skill gains.

The pass rules are printed with each result so a reader can check the counts by hand.
"""
import argparse
import json
import os
import re
import statistics
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GOALS_FILE = os.path.join(ROOT, "client", "src", "main", "resources", "rt4", "botgoals.json")
SKILLS = ["attack", "defence", "strength", "hitpoints", "ranged", "prayer", "magic",
          "cooking", "woodcutting", "fletching", "fishing", "firemaking", "crafting",
          "smithing", "mining", "herblore", "agility", "thieving", "slayer", "farming",
          "runecrafting", "hunter", "construction", "summoning"]

STAMP_RE = re.compile(r"^(\d\d):(\d\d):(\d\d)\.(\d\d\d) (.*)$")

# Goal lines (BotPlan.java).
FEEL_RE = re.compile(r"Bot: I feel like (.+?) for (\d+) s$")
TASK_RE = re.compile(r"Bot: (.+?) after the (\w+)$")
ENOUGH_RE = re.compile(r"Bot: that is enough (\w+) for now \((.+?)\)$")
RESUME_PLAN_RE = re.compile(r"Bot: today: .*\(picked up from the last run\)")
TEST_GOAL_RE = re.compile(r"Bot: the test asks for the (\w+) goal")
TEST_TRIP_RE = re.compile(r"Bot: the test asks for a trip to (-?\d+),(-?\d+)")
TRIP_START_RE = re.compile(r"Bot: a trip to (.+?) \((\w+)\) at")
TRIP_OVER_RE = re.compile(r"Bot: the trip to (.*?) is over \((.+?)\) at (-?\d+),(-?\d+)")
WALK_TO_RE = re.compile(r"Bot: walking to (.+?) at (-?\d+),(-?\d+)")
FISH_WALK_RE = re.compile(r"Bot: fish walking to (.+?) at (-?\d+),(-?\d+)")
FOOD_TRIP_RE = re.compile(r"Bot: a food trip to (.+?) at")
SUPPLY_TRIP_RE = re.compile(r"Bot: a supply trip to (.+?) for")
PAUSE_RE = re.compile(r"Bot: (.+?) holds me up, so (\w+) ")
BACK_RE = re.compile(r"Bot: back to (\w+)(?:,|$)")

# Social lines (BotChat.java, BotEvents.java).
HEARD_RE = re.compile(r"Bot: heard (.+?)( privately)?, (?:it names me|not for me yet): (.*)$")
ANSWER_RE = re.compile(r"Bot: answering (.+?)( privately)? now \((\d+) earlier turns\)")
SAY_RE = re.compile(r"Bot: say (.*)$")
TELL_RE = re.compile(r"Bot: tell (\S+?): (.*)$")
GREET_RE = re.compile(r"Bot: (.+?) is \d+ tiles away, saying hello$")

# Action lines.
CLICK_RE = re.compile(r"Bot: click row (\d+)")
HANDS_RE = re.compile(r"Bot: hands (\d+) clicks, (\d+) hesitations, (\d+) misses in (\d+) min")
BREAK_RE = re.compile(r"Bot: I have been at this a while, so I stand about for (\d+) s")
BREAK_OVER_RE = re.compile(r"Bot: break over, back to it")
# Step 892: named places the bot fishes at or walks to the bank at.
FISH_AT_RE = re.compile(r"Bot: fishing at (.+?) at (-?\d+),(-?\d+)")
BANK_PLACE_RE = re.compile(r"Bot: bank walking to (?:the )?(.+?) at (-?\d+),(-?\d+)")
DROP_RE = re.compile(r"Bot: something is on the ground here")
TAKE_RE = re.compile(r"Bot: (?:take|pickup) (\d+) at ")
STUCK_RE = re.compile(r"Bot: no step for (\d+) s at (-?\d+),(-?\d+)")
FIGHT_OVER_RE = re.compile(r"Bot: fight over, taking the drops")
KILL_RE = re.compile(r"Bot: the monster is gone, kill (\d+)")
FLEE_RE = re.compile(r"Bot: flee from npc #")
BREAK_OFF_RE = re.compile(r"breaking off")
FISH_ACTION_RE = re.compile(r"Bot: fish (Net|Bait|Cage|Lure|Harpoon) on ")
FISH_CAUGHT_RE = re.compile(r"Bot: fish .* caught something")
LEVEL_UP_RE = re.compile(r"Bot: level up, (.+?) \(")
MILESTONE_DONE_RE = re.compile(r"Bot: milestone done: (.+?) \((\d+) of (\d+)(?:, [^)]*)?\)")
MILESTONE_START_RE = re.compile(r"Bot: milestone (.+?) \((\d+) of (\d+)\):")
BANK_OPEN_RE = re.compile(r"Bot: bank window open")
BANK_DEPOSIT_RE = re.compile(r"Bot: bank deposit all of ")
BANK_TRIP_RE = re.compile(r"Bot: bank walking to ")
BOUGHT_RE = re.compile(r"Bot: bought (.+?) for milestone")
TOLL_PAY_RE = re.compile(r"Bot: paying the (\d+) gp Al Kharid toll")
TOLL_CROSSED_RE = re.compile(r"pay the .*toll and go through the gates")
TOLL_NEED_RE = re.compile(r"Bot: (?:now have the|.* is past the Al Kharid toll gate)")
DEATH_RE = re.compile(r"(?i)(you are dead|oh dear, you are dead)")
STOP_RE = re.compile(r"Bot: stop asked for from the panel")
MEMORY_RE = re.compile(r"Bot: memory loaded: (.*)$")
ASK_TALK_RE = re.compile(r"Bot: ask talked to (.+?)(?: at |$)")
OPEN_RE = re.compile(r"Bot: open (.+?) at (-?\d+),(-?\d+)")
# Step 890: the walker reports a door or gate it opened, and the object loop reports the
# option it clicked. Both are curiosity actions the first parser did not read.
OPENED_RE = re.compile(r"Bot: opened (door|gate) at (-?\d+),(-?\d+)")
CLICKED_OBJ_RE = re.compile(r"Bot: the (.+?) at (-?\d+),(-?\d+) is clicked, menu row \d+, options \[([^\]]*)\]")
# Options that are a new thing tried; chopping a tree or mining a rock is routine work.
EXPLORE_OPTIONS = {"open", "search", "climb-down", "climb-up", "climb", "pull", "push", "enter", "talk-to", "read"}
QUEST_RE = re.compile(r"Bot: the quest is (.+?) with ")
QUEST_STEP_RE = re.compile(r"Bot: the (.+?) guide goes on at step ")
NO_MODEL_RE = re.compile(r"Bot: no model at ")
QUESTS_DONE_RE = re.compile(r"Bot: quest complete panel closed")


def read_log(path):
    """Returns [(seconds, text)], seconds from the HH:MM:SS.mmm prefix."""
    events = []
    offset = 0.0
    prev = None
    with open(path, encoding="utf-8", errors="replace") as handle:
        for raw in handle:
            line = raw.rstrip("\n")
            match = STAMP_RE.match(line)
            if match:
                t = (int(match.group(1)) * 3600 + int(match.group(2)) * 60
                     + int(match.group(3)) + int(match.group(4)) / 1000.0)
                if prev is not None and t < prev - 43200:
                    offset += 86400
                prev = t
                events.append((t + offset, match.group(5)))
            else:
                events.append((events[-1][0] if events else 0.0, line))
    return events


def goal_phrases():
    try:
        with open(GOALS_FILE, encoding="utf-8") as handle:
            table = json.load(handle)
    except (OSError, ValueError):
        return {}
    phrases = {}
    for row in table.get("goals", []):
        for say in row.get("says", []):
            phrases[say] = row["id"]
    return phrases


def parse_goals(events, phrases):
    """Goal spans: [{id, say, start, end, why, tasks}] merged from start/end lines."""
    spans = []
    open_spans = []
    for t, text in events:
        match = FEEL_RE.search(text)
        if match:
            say = match.group(1)
            span = {"id": phrases.get(say, "?" + say), "say": say, "start": t,
                    "end": None, "why": None, "tasks": []}
            spans.append(span)
            open_spans.append(span)
            continue
        match = TASK_RE.search(text)
        if match and open_spans:
            open_spans[-1]["tasks"].append(match.group(1))
            continue
        match = ENOUGH_RE.search(text)
        if match:
            gid, why = match.group(1), match.group(2)
            target = next((s for s in open_spans if s["id"] == gid), None)
            if target is None and open_spans:
                target = open_spans[-1]
            if target is not None:
                target["end"] = t
                target["why"] = why
                open_spans.remove(target)
    last = events[-1][0] if events else 0.0
    for span in open_spans:
        span["end"] = last
        span["why"] = "no end line"
    return spans


def goal_spans(events):
    return parse_goals(events, goal_phrases())


def goal_at(spans, t):
    for span in spans:
        if span["start"] <= t <= (span["end"] if span["end"] is not None else span["start"]):
            return span
    return None


def activity_runs(spans):
    runs = []
    for span in spans:
        dur = max(0.0, (span["end"] if span["end"] is not None else span["start"]) - span["start"])
        if runs and runs[-1]["id"] == span["id"]:
            runs[-1]["end"] = span["end"]
            runs[-1]["dur"] += dur
        else:
            runs.append({"id": span["id"], "start": span["start"], "end": span["end"], "dur": dur})
    return runs


def unrelated_streak(spans):
    """Longest run of consecutive goals that are all a different activity.

    Step 892: the first parser only added one for every change and never reset, so a
    whole hour that alternated a little between two activities counted as one long
    "unrelated" run. A repeated goal shows intent and starts a fresh run.
    """
    best = 0
    cur = 0
    prev = None
    for span in spans:
        if span["id"] == prev:
            cur = 1
        else:
            cur = cur + 1 if prev is not None else 1
            prev = span["id"]
        best = max(best, cur)
    return best


def load_skills(path):
    with open(path, encoding="utf-8") as handle:
        save = json.load(handle)
    out = {}
    for skill in save.get("skills", []):
        index = int(skill.get("id", -1))
        name = SKILLS[index] if 0 <= index < len(SKILLS) else "skill%d" % index
        out[name] = (int(skill.get("static", 0)), float(skill.get("experience", 0) or 0))
    return out


def skill_gains(before_path, after_path):
    gains = []
    if not before_path or not after_path:
        return gains
    if not (os.path.isfile(before_path) and os.path.isfile(after_path)):
        return gains
    before = load_skills(before_path)
    after = load_skills(after_path)
    for name in SKILLS:
        if name not in after:
            continue
        lvl0, xp0 = before.get(name, (0, 0.0))
        lvl1, xp1 = after[name]
        if lvl1 != lvl0 or abs(xp1 - xp0) > 0.01:
            gains.append({"name": name, "lvl0": lvl0, "lvl1": lvl1,
                          "xp0": xp0, "xp1": xp1, "dlvl": lvl1 - lvl0, "dxp": xp1 - xp0})
    return gains


def rel_time(events, t):
    base = events[0][0] if events else 0.0
    sec = max(0, int(round(t - base)))
    return "%d:%02d" % (sec // 60, sec % 60)


def parse_social(events):
    heard = []
    answers = []
    utterances = []
    greetings = []
    for t, text in events:
        match = HEARD_RE.search(text)
        if match:
            heard.append({"t": t, "speaker": match.group(1), "priv": bool(match.group(2)),
                          "text": match.group(3)})
            continue
        match = ANSWER_RE.search(text)
        if match:
            answers.append({"t": t, "who": match.group(1), "priv": bool(match.group(2)),
                            "turns": int(match.group(3))})
            continue
        match = SAY_RE.search(text)
        if match:
            said = re.sub(r" offset=\d+$", "", match.group(1))
            utterances.append({"t": t, "kind": "say", "to": None, "text": said})
            continue
        match = TELL_RE.search(text)
        if match:
            utterances.append({"t": t, "kind": "tell", "to": match.group(1), "text": match.group(2)})
            continue
        match = GREET_RE.search(text)
        if match:
            greetings.append({"t": t, "name": match.group(1)})
    return heard, answers, utterances, greetings


def match_social(bot_events):
    """Pairs each heard line with the bot's answer time and spoken reply."""
    spans = goal_spans(bot_events)
    heard, answers, utterances, greetings = parse_social(bot_events)
    used = set()
    pairs = []
    for answer in answers:
        picked = None
        for index, item in enumerate(heard):
            if index in used:
                continue
            if item["speaker"].lower() != answer["who"].lower():
                continue
            if item["t"] > answer["t"] or answer["t"] - item["t"] > 120.0:
                continue
            if item["priv"] != answer["priv"] and answer["priv"]:
                continue
            picked = index
            break
        if picked is None:
            continue
        used.add(picked)
        item = heard[picked]
        utter = None
        for candidate in utterances:
            if candidate["t"] < answer["t"] or candidate["t"] - answer["t"] > 20.0:
                continue
            if answer["priv"]:
                if candidate["kind"] != "tell":
                    continue
            elif candidate["kind"] not in ("say", "tell"):
                continue
            utter = candidate
            break
        pre = goal_at(spans, item["t"])
        resumed = None
        if utter is not None and pre is not None:
            later = goal_at(spans, utter["t"] + 10.0)
            again = later is not None and later["id"] == pre["id"]
            restart = any(utter["t"] <= span["start"] <= utter["t"] + 20.0 for span in spans)
            resumed = bool(again or restart)
        pairs.append({"heard": item, "answer": answer, "utter": utter,
                      "latency": (utter["t"] - item["t"]) if utter else None,
                      "pre": pre, "resumed": resumed})
    return pairs, greetings, utterances, spans


def happened(events, pattern):
    return [(t, text) for t, text in events if pattern.search(text)]


# ---------------------------------------------------------------- social report

def report_social(bot_path, talker_path, out_path):
    bot = read_log(bot_path)
    talker = read_log(talker_path) if talker_path else []
    pairs, greetings, utterances, spans = match_social(bot)
    replies = [p for p in pairs if p["utter"] is not None]
    first_latency = pairs[0]["latency"] if pairs and pairs[0]["latency"] is not None else None
    private_ok = any(p["heard"]["priv"] and p["utter"] and p["utter"]["kind"] == "tell" for p in replies)
    resumed_ok = sum(1 for p in replies if p["resumed"] is True)
    resumed_no = sum(1 for p in replies if p["resumed"] is False)
    pass_ok = (len(replies) >= 3 and first_latency is not None and first_latency < 4.0
               and resumed_no == 0 and resumed_ok >= 1)
    lines = []
    lines.append("phase F scenario: social (5 min)")
    lines.append("bot log: %s (%d lines, %s)" % (os.path.basename(bot_path), len(bot), rel_time(bot, bot[-1][0]) if bot else "0:00"))
    if talker:
        said_lines = happened(talker, re.compile(r"Bot: say |Bot: tell |Bot: command "))
        lines.append("talker log: %s (%d lines, %d said/command lines)" % (os.path.basename(talker_path), len(talker), len(said_lines)))
        for t, text in said_lines:
            lines.append("  %s  talker  %s" % (rel_time(talker, t), text))
    lines.append("")
    lines.append("greetings heard by the bot: %d%s" % (
        len(greetings), (" (" + ", ".join(g["name"] + " at " + rel_time(bot, g["t"]) for g in greetings) + ")") if greetings else ""))
    lines.append("")
    lines.append("heard -> answered -> said:")
    if not pairs:
        lines.append("  (no answered line)")
    for pair in pairs:
        heard = pair["heard"]
        utter = pair["utter"]
        lat = "%.1f s" % pair["latency"] if pair["latency"] is not None else "none"
        res = {True: "yes", False: "NO", None: "n/a"}[pair["resumed"]]
        goal = pair["pre"]["id"] if pair["pre"] else "none"
        reply = ("%s: %s" % (utter["kind"], utter["text"])) if utter else "(no reply line)"
        lines.append("  %s  %s%s heard \"%s\" (goal: %s)" % (
            rel_time(bot, heard["t"]), heard["speaker"],
            " (private)" if heard["priv"] else "", heard["text"], goal))
        lines.append("      answered in %s at %s, reply %s" % (lat, rel_time(bot, utter["t"]) if utter else "-", reply))
        lines.append("      work resumed after reply: %s" % res)
    lines.append("")
    lines.append("counts: %d heard, %d answered, %d replies, %d private replies; first reply %s" % (
        sum(1 for _, text in bot if HEARD_RE.search(text)), len(pairs), len(replies),
        sum(1 for p in replies if p["heard"]["priv"]), ("%.1f s" % first_latency) if first_latency is not None else "none"))
    lines.append("pass rule: 3 replies, first reply < 4 s, work resumes after each reply")
    lines.append("result: %s" % ("PASS" if pass_ok else "FAIL"))
    write_report(out_path, lines)
    return 0 if pass_ok else 1


# ------------------------------------------------------------- interrupt report

FISH_FIGHT_RE = re.compile(r"Bot: fish done, .*fight")


def interrupt_facts(events):
    pauses = happened(events, PAUSE_RE)
    fish_fights = happened(events, FISH_FIGHT_RE)
    fight_overs = [item for item in happened(events, FIGHT_OVER_RE)]
    kills = []
    for _, text in events:
        match = KILL_RE.search(text)
        if match:
            kills.append(int(match.group(1)))
    t_fight = None
    interrupted = False
    for t, text in pauses:
        if "fish" in text:
            t_fight = t
            interrupted = True
            break
    if not interrupted and fish_fights:
        # BotFish stops its own trip when a monster attacks: "fish done, a fight started".
        t_fight = fish_fights[0][0]
        interrupted = True
    t_end = None
    for t, _ in fight_overs:
        if t_fight is None or t >= t_fight:
            t_end = t
            break
    if t_end is None:
        gone = happened(events, KILL_RE)
        if gone:
            t_end = gone[0][0]
    if t_end is None and t_fight is not None:
        t_end = t_fight
    drop = None
    if t_end is not None:
        for t, text in events:
            if t < t_end - 2.0 or t > t_end + 120.0:
                continue
            match = TAKE_RE.search(text)
            if match and " skipped" not in text and "no path" not in text and "nothing on the ground" not in text:
                drop = (t, text)
                break
    t_back = None
    if t_end is not None:
        for t, text in events:
            if t < t_end:
                continue
            if FISH_ACTION_RE.search(text) or FISH_CAUGHT_RE.search(text):
                t_back = t
                break
    lines = [text for t, text in pauses if "fish" in text] + [text for _, text in fish_fights]
    first_line = lines[0] if lines else None
    return {"interrupted": interrupted, "t_fight": t_fight, "t_end": t_end, "drop": drop,
            "t_back": t_back, "kills": max(kills) if kills else 0, "pauses": pauses,
            "fight_overs": fight_overs, "first_line": first_line}


def report_interrupt(bot_path, out_path):
    bot = read_log(bot_path)
    facts = interrupt_facts(bot)
    pass_ok = bool(facts["interrupted"] and facts["t_end"] is not None
                   and facts["drop"] is not None and facts["t_back"] is not None)
    lines = ["phase F scenario: interrupt (fight, drop, back to the river; 5 min run, plan says 10)"]
    lines.append("bot log: %s (%d lines, %s)" % (os.path.basename(bot_path), len(bot),
                                                 rel_time(bot, bot[-1][0]) if bot else "0:00"))
    lines.append("")
    lines.append("fishing interrupted by a fight: %s" % ("yes" if facts["interrupted"] else "NO"))
    if facts["first_line"] is not None:
        lines.append("  at %s: %s" % (rel_time(bot, facts["t_fight"]), facts["first_line"]))
    lines.append("fight over line: %s" % ("at " + rel_time(bot, facts["t_end"]) if facts["t_end"] is not None else "none"))
    if facts["drop"] is not None:
        lines.append("drop picked up: at %s %s" % (rel_time(bot, facts["drop"][0]), facts["drop"][1]))
    else:
        lines.append("drop picked up: NO take/pickup line after the fight")
    if facts["t_back"] is not None:
        after = next(text for t, text in bot if t == facts["t_back"] and (FISH_ACTION_RE.search(text) or FISH_CAUGHT_RE.search(text)))
        lines.append("fishing again: at %s %s" % (rel_time(bot, facts["t_back"]), after[:110]))
    else:
        lines.append("fishing again: NO fish line after the fight")
    lines.append("kills: %d, pauses seen: %d, fight-over lines: %d" % (
        facts["kills"], len(facts["pauses"]), len(facts["fight_overs"])))
    lines.append("")
    lines.append("pass rule: a fight interrupts the fishing goal, the drop is taken, fishing starts again")
    lines.append("result: %s" % ("PASS" if pass_ok else "FAIL"))
    write_report(out_path, lines)
    return 0 if pass_ok else 1


# ---------------------------------------------------------------- repair report

def repair_facts(events):
    t_ask = None
    for t, text in events:
        if TEST_TRIP_RE.search(text):
            t_ask = t
            break
    t_arr = None
    if t_ask is not None:
        for t, text in events:
            if t < t_ask:
                continue
            match = TRIP_OVER_RE.search(text)
            if match and match.group(2) == "arrived":
                t_arr = t
                break
    pays = [(t, text) for t, text in happened(events, TOLL_PAY_RE) if t_ask is None or t >= t_ask]
    t_cross = None
    for t, text in events:
        if (t_ask is None or t >= t_ask) and TOLL_CROSSED_RE.search(text):
            t_cross = t
            break
    if t_cross is None and pays:
        t_cross = pays[0][0]
    failed = []
    if t_ask is not None:
        for t, text in events:
            if t < t_ask or t > t_ask + 120.0:
                continue
            match = ENOUGH_RE.search(text)
            if match:
                why = match.group(2).lower()
                if any(word in why for word in ("fail", "no way", "stuck", "could not", "cannot",
                                                "gave up", "lost", "no path", "never", "did not", "break")):
                    failed.append((t, text))
    return {"t_ask": t_ask, "t_arr": t_arr, "pays": pays, "t_cross": t_cross, "failed": failed}


def report_repair(bot_path, out_path):
    bot = read_log(bot_path)
    facts = repair_facts(bot)
    seconds = (facts["t_arr"] - facts["t_ask"]) if (facts["t_arr"] is not None and facts["t_ask"] is not None) else None
    cross_seconds = (facts["t_cross"] - facts["t_ask"]) if (facts["t_cross"] is not None and facts["t_ask"] is not None) else None
    # BOT_PLAN section 11: the bot must find the gate or another route in under 30 s
    # and have no more than one failed goal. The gate is found and crossed in the
    # first seconds; the rest of the trip is ordinary walking to the far shore.
    pass_ok = bool(cross_seconds is not None and cross_seconds < 30.0
                   and facts["t_arr"] is not None and len(facts["failed"]) <= 1)
    lines = ["phase F scenario: repair (5 min, walk across the Al Kharid toll gate)"]
    lines.append("bot log: %s (%d lines, %s)" % (os.path.basename(bot_path), len(bot),
                                                 rel_time(bot, bot[-1][0]) if bot else "0:00"))
    lines.append("")
    if facts["t_ask"] is not None:
        lines.append("trip asked for at %s" % rel_time(bot, facts["t_ask"]))
    else:
        lines.append("trip asked for: NO test trip line found")
    for t, text in facts["pays"]:
        lines.append("  toll paid at %s: %s" % (rel_time(bot, t), text))
    if facts["t_cross"] is not None:
        lines.append("gate crossed at %s, %.1f s after the ask" % (rel_time(bot, facts["t_cross"]),
                                                              cross_seconds if cross_seconds is not None else -1))
    else:
        lines.append("gate crossed: NO")
    if facts["t_arr"] is not None:
        lines.append("arrived at %s after %s" % (rel_time(bot, facts["t_arr"]), "%.1f s" % seconds if seconds is not None else "?"))
    else:
        lines.append("arrived: NO")
    lines.append("failed goal lines in the first 120 s: %d" % len(facts["failed"]))
    for t, text in facts["failed"]:
        lines.append("  %s  %s" % (rel_time(bot, t), text))
    stuck = happened(bot, STUCK_RE)
    lines.append("stuck lines: %d" % len(stuck))
    for t, text in stuck[:5]:
        lines.append("  %s  %s" % (rel_time(bot, t), text[:110]))
    lines.append("")
    lines.append("pass rule: finds the gate and crosses it in < 30 s, arrives, no more than one failed goal")
    lines.append("result: %s" % ("PASS" if pass_ok else "FAIL"))
    write_report(out_path, lines)
    return 0 if pass_ok else 1


# ------------------------------------------------------------------ long traits

def long_facts(events):
    clicks = [t for t, text in events if CLICK_RE.search(text)]
    gaps = [b - a for a, b in zip(clicks, clicks[1:]) if b - a > 0.001]
    hes = len(happened(events, re.compile(r"let me look at that again")))
    miss = len(happened(events, re.compile(r"my hand slipped")))
    hand_reports = []
    for _, text in events:
        match = HANDS_RE.search(text)
        if match:
            hand_reports.append((int(match.group(1)), int(match.group(2)), int(match.group(3)), int(match.group(4))))
    breaks = []
    break_starts = [(t, int(m.group(1))) for t, text in events for m in [BREAK_RE.search(text)] if m]
    for index, (t, stated) in enumerate(break_starts):
        end = None
        for t2, text in events:
            if t2 > t and BREAK_OVER_RE.search(text):
                end = t2
                break
        duration = (end - t) if end is not None else float(stated)
        breaks.append({"t": t, "dur": duration, "stated": stated, "over": end is not None})
    drops = []
    for t, text in events:
        if not DROP_RE.search(text):
            continue
        end = None
        for t2, text2 in events:
            if t2 > t and (text2.startswith("Bot: back to ") or text2.startswith("Bot: nothing left to pick up")):
                end = t2
                break
        drops.append({"t": t, "dur": min((end - t) if end is not None else 6.0, 30.0)})
    stuck = [(t, int(m.group(2)), int(m.group(3))) for t, text in events for m in [STUCK_RE.search(text)] if m]
    long_stuck = 0
    for index, (t, x, y) in enumerate(stuck):
        for t2, x2, y2 in stuck[index + 1:]:
            if t2 - t <= 25.0 and (x2, y2) == (x, y):
                long_stuck += 1
                break
    spans = goal_spans(events)
    runs = activity_runs(spans)
    streak = unrelated_streak(spans)
    return {"clicks": clicks, "gaps": gaps, "hes": hes, "miss": miss, "hand_reports": hand_reports,
            "breaks": breaks, "drops": drops, "stuck": stuck, "long_stuck": long_stuck,
            "spans": spans, "runs": runs, "streak": streak}


def count_clusters(times, gap):
    count = 0
    last = None
    for t in times:
        if last is None or t - last > gap:
            count += 1
        last = t
    return count


def report_long(bot_path, out_path, minutes, save_before, save_after, social_path,
                interrupt_path, repair_path):
    bot = read_log(bot_path)
    facts = long_facts(bot)
    span = (bot[-1][0] - bot[0][0]) if bot else 0.0
    gains = skill_gains(save_before, save_after)

    social_events = read_log(social_path) if social_path and os.path.isfile(social_path) else []
    social_pairs, social_greetings, _, _ = match_social(social_events) if social_events else ([], [], [], [])
    social_replies = [p for p in social_pairs if p["utter"] is not None]
    social_first = (social_pairs[0]["latency"] if social_pairs and social_pairs[0]["latency"] is not None else None)
    interrupt_events = read_log(interrupt_path) if interrupt_path and os.path.isfile(interrupt_path) else []
    interrupt = interrupt_facts(interrupt_events) if interrupt_events else None
    repair_events = read_log(repair_path) if repair_path and os.path.isfile(repair_path) else []
    repair = repair_facts(repair_events) if repair_events else None

    traits = []

    # 1. intent
    longest = max(facts["runs"], key=lambda r: r["dur"]) if facts["runs"] else None
    best_gain = max(gains, key=lambda g: (g["dlvl"], g["dxp"])) if gains else None
    gain20 = bool(best_gain is not None and best_gain["dlvl"] >= 2 and (
        best_gain["lvl0"] <= 1 or best_gain["dlvl"] >= 0.2 * best_gain["lvl0"]
        or (best_gain["xp0"] > 0 and best_gain["dxp"] >= 0.2 * best_gain["xp0"])))
    intent_ok = bool(facts["streak"] < 3 and gain20)
    traits.append(("intent", intent_ok, "longest run %s (%s); at most %d goals in a row; best skill %s" % (
        ("%.1f min" % (longest["dur"] / 60.0)) if longest else "none",
        longest["id"] if longest else "-", facts["streak"],
        ("%s %d -> %d (+%d, %+d xp)" % (best_gain["name"], best_gain["lvl0"], best_gain["lvl1"],
                                         best_gain["dlvl"], int(best_gain["dxp"]))) if best_gain else "no gain"),
        "streak < 3 and one skill +20% (at least +2 levels)"))

    # 2. place
    places = set()
    for _, text in bot:
        for pattern in (TRIP_START_RE, WALK_TO_RE, FISH_WALK_RE, FOOD_TRIP_RE, SUPPLY_TRIP_RE,
                        FISH_AT_RE, BANK_PLACE_RE):
            match = pattern.search(text)
            if match:
                name = match.group(1)
                if not re.match(r"^(a |an |the )", name):
                    places.add(name)
                break
    # Step 894: the benchmark is 20 min, so the place count scales with the window
    # (2 per 20 min, 4 per hour: the same rate).
    place_need = max(2, minutes // 15)
    place_ok = len(places) >= place_need
    traits.append(("place", place_ok, "%d places: %s" % (len(places), ", ".join(sorted(places)[:8])),
                   ">= %d named places in a %d-min run" % (place_need, minutes)))

    # 3. reaction (from the social scenario)
    if social_events:
        resumed_no = sum(1 for p in social_replies if p["resumed"] is False)
        resumed_yes = sum(1 for p in social_replies if p["resumed"] is True)
        reaction_ok = bool(len(social_replies) >= 3 and social_first is not None and social_first < 4.0
                           and resumed_no == 0 and resumed_yes >= 1)
        traits.append(("reaction", reaction_ok,
                       "%d replies, first %.1f s, work resumed after %d of %d" % (
                           len(social_replies), social_first or 0.0, resumed_yes, len(social_replies)),
                       "3 replies, first < 4 s, work resumes (from social log)"))
    else:
        traits.append(("reaction", None, "not measured: no --social log given", "3 replies, first < 4 s, work resumes"))

    # 4. pacing
    gaps = facts["gaps"]
    med = statistics.median(gaps) if gaps else 0.0
    spread = (statistics.pstdev(gaps) / med) if (len(gaps) > 2 and med > 0) else 0.0
    p90 = sorted(gaps)[int(len(gaps) * 0.9)] if len(gaps) > 3 else (max(gaps) if gaps else 0.0)
    pacing_ok = bool(len(facts["clicks"]) >= 20 and spread >= 0.05 and (facts["hes"] + facts["miss"]) >= 1)
    traits.append(("pacing", pacing_ok,
                   "%d clicks, median gap %.2f s, p90 %.2f s, spread %.0f%%, %d hesitations, %d misses" % (
                       len(facts["clicks"]), med, p90, spread * 100.0, facts["hes"], facts["miss"]),
                   ">= 20 clicks, gaps not constant (spread >= 5%), a pause and a lost click"))

    # 5. repair
    repair_seconds = None
    repair_cross = None
    repair_arrived = None
    if repair is not None and repair["t_ask"] is not None:
        repair_arrived = repair["t_arr"] is not None
        if repair["t_arr"] is not None:
            repair_seconds = repair["t_arr"] - repair["t_ask"]
        if repair.get("t_cross") is not None:
            repair_cross = repair["t_cross"] - repair["t_ask"]
    # Same rule as the repair scenario: the gate is found and crossed in under 30 s
    # (BOT_PLAN section 11); the walk to the far shore is ordinary walking.
    repair_ok = bool(facts["long_stuck"] == 0 and (repair is None or (
        repair_arrived and repair_cross is not None and repair_cross < 30.0)))
    repair_note = "stuck %d times, %d over 20 s so far" % (len(facts["stuck"]), facts["long_stuck"])
    if repair is not None:
        repair_note += "; toll-gate walk: %s" % (
            ("gate crossed in %.1f s, arrived in %.1f s" % (repair_cross, repair_seconds))
            if (repair_cross is not None and repair_seconds is not None)
            else (("arrived in %.1f s, crossing time unknown" % repair_seconds)
                  if repair_seconds is not None else "did not arrive"))
    traits.append(("repair", repair_ok, repair_note, "no repair over 20 s; gate found in < 30 s"))

    # 6. idle: step 893, the bot takes no breaks and keeps playing. Only brief
    # natural pauses (pick-ups) count as idle; the rule is a ceiling.
    break_s = sum(b["dur"] for b in facts["breaks"])
    drop_s = sum(d["dur"] for d in facts["drops"])
    idle_pct = (100.0 * (break_s + drop_s) / span) if span > 0 else 0.0
    idle_ok = bool(span > 0 and idle_pct <= 12.0 and len(facts["breaks"]) == 0)
    traits.append(("idle", idle_ok,
                   "%.1f%% of %s: %d breaks (%s), %d pick-ups (%s)" % (
                       idle_pct, rel_time(bot, bot[-1][0]) if bot else "0:00",
                       len(facts["breaks"]), ", ".join("%.0f s" % b["dur"] for b in facts["breaks"]) or "-",
                       len(facts["drops"]), ", ".join("%.0f s" % d["dur"] for d in facts["drops"]) or "-"),
                   "at most 12% of the run idle; no breaks or stand-about pauses"))

    # 7. curiosity
    learned = set()
    talk = set()
    for _, text in bot:
        match = ASK_TALK_RE.search(text)
        if match:
            talk.add(match.group(1).strip())
        match = OPEN_RE.search(text)
        if match:
            learned.add("open:" + match.group(1).strip())
        match = OPENED_RE.search(text)
        if match:
            learned.add("open:%s@%s,%s" % (match.group(1), match.group(2), match.group(3)))
        match = CLICKED_OBJ_RE.search(text)
        if match:
            opts = [o.strip().lower() for o in match.group(4).split(",")]
            interesting = [o for o in opts if o in EXPLORE_OPTIONS]
            if interesting:
                learned.add("%s:%s" % (interesting[0], match.group(1).strip()))
        match = QUEST_RE.search(text)
        if match:
            learned.add("quest:" + match.group(1).strip())
        match = QUEST_STEP_RE.search(text)
        if match:
            learned.add("quest:" + match.group(1).strip())
    for name in talk:
        learned.add("talk:" + name)
    explore = sum(1 for s in facts["spans"] if s["id"] == "explore")
    if explore:
        learned.add("explore")
    if happened(bot, QUESTS_DONE_RE):
        learned.add("quest-complete")
    curiosity_ok = len(learned) >= 3
    traits.append(("curiosity", curiosity_ok,
                   "%d new things: %s" % (len(learned), ", ".join(sorted(learned)[:8]) or "-"),
                   ">= 3 new things tried"))

    # 8. social
    long_greetings = happened(bot, GREET_RE)
    greet_total = len(long_greetings) + len(social_greetings)
    if social_events:
        social_ok = bool(greet_total >= 1 and len(social_replies) >= 3)
        note = "%d greetings (%d in the long run, %d in the social run), %d replies in the social run" % (
            greet_total, len(long_greetings), len(social_greetings), len(social_replies))
    else:
        social_ok = bool(greet_total >= 1)
        note = "%d greetings" % greet_total
    traits.append(("social", social_ok, note, "greets once near someone, answers 3 lines"))

    # 9. no breaks (step 893): the bot keeps playing through the run.
    clean_stop = bool(happened(bot, STOP_RE))
    breaks_ok = bool(len(facts["breaks"]) == 0 and clean_stop)
    traits.append(("no-breaks", breaks_ok,
                   "%d breaks in the run (%s); %s" % (
                       len(facts["breaks"]), ("totalling %.0f s" % break_s) if facts["breaks"] else "none",
                       "clean stop from the panel" if clean_stop else "NO clean stop line"),
                   "no break pauses in the run; clean stop from the panel"))

    # 10. progress
    bank_open = [t for t, _ in happened(bot, BANK_OPEN_RE)]
    bank_trips = count_clusters(bank_open, 60.0)
    bank_walks = len(happened(bot, BANK_TRIP_RE))
    bank_trips = max(bank_trips, bank_walks)
    deposits = len(happened(bot, BANK_DEPOSIT_RE))
    food_trips = len(happened(bot, FOOD_TRIP_RE)) + len(happened(bot, SUPPLY_TRIP_RE))
    bought = [re.search(BOUGHT_RE, text).group(1) for _, text in happened(bot, BOUGHT_RE)]
    milestones = [re.search(MILESTONE_DONE_RE, text).group(1) for _, text in happened(bot, MILESTONE_DONE_RE)]
    kills = [int(re.search(KILL_RE, text).group(1)) for _, text in happened(bot, KILL_RE)]
    progress_ok = bool(bank_trips >= 1 and (gains or milestones))
    traits.append(("progress", progress_ok,
                   "bank trips %d (%d deposits), food/supply trips %d, bought %s, milestones done %d, kills %d" % (
                       bank_trips, deposits, food_trips, ", ".join(bought[:3]) or "-",
                       len(milestones), max(kills) if kills else 0),
                   "at least one bank trip in the run, with a gain or milestone"))

    # 11. danger: one death prints in chat and again as the game line, so count
    # death lines 60 s apart as one event.
    deaths = count_clusters([t for t, _ in happened(bot, DEATH_RE)], 60.0)
    broke_off = len(happened(bot, BREAK_OFF_RE))
    fled = len(happened(bot, FLEE_RE))
    danger_ok = deaths == 0
    traits.append(("danger", danger_ok,
                   "deaths %d, left fights %d (%d low food, %d flee), food trips %d, kills %d" % (
                       deaths, broke_off + fled, broke_off, fled, food_trips, max(kills) if kills else 0),
                   "no death in the run (the plan allows 1 per 4 h)"))

    # 12. continuity
    resumed = len(happened(bot, RESUME_PLAN_RE))
    memory = [re.search(MEMORY_RE, text).group(1) for _, text in happened(bot, MEMORY_RE)]
    stop_times = [t for t, _ in happened(bot, STOP_RE)]
    stops = len(stop_times)
    m_before = []
    m_after = []
    if stop_times:
        # The first clean stop ends run 1; the next milestone start shows whether the
        # milestone state came back (the number counts the milestones already done).
        split = stop_times[0] + 1.0
        for t, text in bot:
            match = MILESTONE_START_RE.search(text)
            if match:
                (m_after if t > split else m_before).append((t, match))
    milestone_resumed = bool(m_before and m_after
                             and int(m_after[0][1].group(2)) > int(m_before[0][1].group(2)))
    continuity_ok = bool(stops >= 2 and (resumed >= 1 or milestone_resumed))
    continuity_note = "%d clean stops; plan resumed: %d time(s)" % (stops, resumed)
    if m_before or m_after:
        continuity_note += "; milestone before restart %s, after restart %s" % (
            m_before[0][1].group(2) + " of " + m_before[0][1].group(3) if m_before else "none",
            m_after[0][1].group(2) + " of " + m_after[0][1].group(3) if m_after else "none")
    if memory:
        continuity_note += "; memory: " + memory[0]
    traits.append(("continuity", continuity_ok, continuity_note,
                   "2 clean stops and progress picked up after restart (plan line or later milestone number)"))

    # idle/start lines for context
    lines = []
    lines.append("phase F scorecard: long run (%d min, restarted at halfway)" % minutes)
    lines.append("bot log: %s (%d lines, %s)" % (os.path.basename(bot_path), len(bot),
                                                  rel_time(bot, bot[-1][0]) if bot else "0:00"))
    if happened(bot, NO_MODEL_RE):
        lines.append("model: off for the test (rule-only replies and planning)")
    lines.append("")
    lines.append("goals: %d started, %d ended; activities: %s" % (
        len(facts["spans"]), sum(1 for s in facts["spans"] if s["why"] != "no end line"),
        ", ".join("%s %.1f min" % (r["id"], r["dur"] / 60.0) for r in sorted(
            facts["runs"], key=lambda r: -r["dur"])[:5]) or "-"))
    lines.append("hand reports: %s" % (", ".join("%d clicks, %d hesitations, %d misses at %d min" % r for r in facts["hand_reports"]) or "-"))
    if gains:
        lines.append("skills (save before -> after):")
        for g in sorted(gains, key=lambda g: (-g["dlvl"], -g["dxp"])):
            lines.append("  %-12s %2d -> %2d (%+d, %+d xp)" % (g["name"], g["lvl0"], g["lvl1"], g["dlvl"], int(g["dxp"])))
    else:
        lines.append("skills: no change (or saves missing)")
    if milestones:
        lines.append("milestones done: %s" % ", ".join(milestones))
    if interrupt is not None:
        lines.append("interrupt scenario: fight=%s, drop=%s, fishing again=%s" % (
            "yes" if interrupt["interrupted"] else "no",
            "yes" if interrupt["drop"] else "no",
            "yes" if interrupt["t_back"] else "no"))
    lines.append("")
    lines.append("traits (pass needs 8 of 12):")
    passed = 0
    for name, ok, evidence, rule in traits:
        label = "PASS" if ok else ("--  " if ok is None else "FAIL")
        if ok:
            passed += 1
        lines.append("  %s  %-10s %s" % (label, name, evidence))
        lines.append("        rule: %s" % rule)
    lines.append("")
    overall = passed >= 8
    lines.append("Score: %d of 12 traits pass -> %s" % (passed, "PASS" if overall else "FAIL"))
    write_report(out_path, lines)
    return 0 if overall else 1


def write_report(out_path, lines):
    text = "\n".join(lines) + "\n"
    if out_path:
        directory = os.path.dirname(out_path)
        if directory and not os.path.isdir(directory):
            os.makedirs(directory)
        with open(out_path, "w", encoding="utf-8") as handle:
            handle.write(text)
    sys.stdout.write(text)


def main(argv):
    parser = argparse.ArgumentParser(description="phase F scorecard")
    parser.add_argument("--scenario", required=True, choices=["social", "interrupt", "repair", "long"])
    parser.add_argument("--bot", required=True)
    parser.add_argument("--talker")
    parser.add_argument("--social")
    parser.add_argument("--interrupt")
    parser.add_argument("--repair")
    parser.add_argument("--save-before")
    parser.add_argument("--save-after")
    parser.add_argument("--minutes", type=int, default=10)
    parser.add_argument("--out")
    args = parser.parse_args(argv)
    if not os.path.isfile(args.bot):
        sys.stderr.write("bot_scorecard: no log at %s\n" % args.bot)
        return 2
    if args.scenario == "social":
        return report_social(args.bot, args.talker, args.out)
    if args.scenario == "interrupt":
        return report_interrupt(args.bot, args.out)
    if args.scenario == "repair":
        return report_repair(args.bot, args.out)
    return report_long(args.bot, args.out, args.minutes, args.save_before, args.save_after,
                       args.social, args.interrupt, args.repair)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
