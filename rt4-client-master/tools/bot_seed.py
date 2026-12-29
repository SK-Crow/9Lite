#!/usr/bin/env python3
"""Write a throwaway test-player save for the phase F scenario runs (docs/BOT_PLAN.md).

Reads a template save from the local 2009scape server (read only) and writes a
new save file with the location, skills, inventory, worn items and bank the
scenario asks for. The account name is a throwaway; tools/bot_scenarios.sh
deletes the file when the run is over.

Run from the repo root:

  python3 tools/bot_seed.py --out ../2009scape-master/Server/data/players/fsoc1bot.json \
      --location 3248,3161,0 --skill fishing=12 --item 303:1 --item 590:1

Args:
  --location x,y,z       world tile the character logs in on
  --skill name=level     starting level for that skill (repeatable)
  --item id:amount       item in the backpack (repeatable, slot 0, 1, ...)
  --worn slot:id         item worn in that equipment slot (repeatable)
  --bank id:amount       item in the bank (repeatable)
"""
import argparse
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_BASE = os.path.normpath(os.path.join(
    ROOT, "..", "2009scape-master", "Server", "data", "players", "aatest.json"))

SKILLS = ["attack", "defence", "strength", "hitpoints", "ranged", "prayer", "magic",
          "cooking", "woodcutting", "fletching", "fishing", "firemaking", "crafting",
          "smithing", "mining", "herblore", "agility", "thieving", "slayer", "farming",
          "runecrafting", "hunter", "construction", "summoning"]


def xp_for(level):
    """The experience needed to reach a level (the game's own table)."""
    total = 0
    for n in range(1, max(1, level)):
        total += int(n + 300 * (2 ** (n / 7.0)))
    return float(total // 4)


def pairs(values):
    out = []
    for text in values or []:
        left, _, right = text.partition(":")
        out.append((left.strip(), right.strip()))
    return out


def main(argv):
    parser = argparse.ArgumentParser(description="write a throwaway test-player save")
    parser.add_argument("--base", default=DEFAULT_BASE)
    parser.add_argument("--out", required=True)
    parser.add_argument("--location", default=None)
    parser.add_argument("--skill", action="append", default=[])
    parser.add_argument("--item", action="append", default=[])
    parser.add_argument("--worn", action="append", default=[])
    parser.add_argument("--bank", action="append", default=[])
    args = parser.parse_args(argv)

    if not os.path.isfile(args.base):
        sys.stderr.write("bot_seed: no template save at %s\n" % args.base)
        return 1
    with open(args.base, encoding="utf-8") as handle:
        save = json.load(handle)

    levels = {}
    for name, level in (text.partition("=")[::2] for text in args.skill):
        if name not in SKILLS:
            sys.stderr.write("bot_seed: unknown skill %s\n" % name)
            return 1
        levels[SKILLS.index(name)] = int(level)

    for skill in save.get("skills", []):
        index = int(skill.get("id", -1))
        if index in levels:
            level = levels[index]
            skill["static"] = str(level)
            skill["dynamic"] = str(level)
            skill["experience"] = str(xp_for(level))
            if index == 3:
                skill["lifepoints"] = str(level)
            if index == 5:
                skill["prayerPoints"] = str(level)
    save["totalEXP"] = sum(float(skill.get("experience", 0) or 0)
                           for skill in save.get("skills", []))

    core = save.setdefault("core_data", {})
    if args.location:
        core["location"] = args.location
    core["inventory"] = [
        {"amount": amount or "1", "charge": "1000", "slot": str(slot), "id": item}
        for slot, (item, amount) in enumerate(pairs(args.item))
    ]
    core["equipment"] = [
        {"amount": "1", "charge": "1000", "slot": slot, "id": item}
        for slot, item in pairs(args.worn)
    ]
    core["bank"] = [
        {"amount": amount or "1", "charge": "1000", "slot": str(slot), "id": item}
        for slot, (item, amount) in enumerate(pairs(args.bank))
    ]
    settings = save.setdefault("settings", {})
    settings["publicChatSetting"] = "0"
    settings["privateChatSetting"] = "0"
    settings["runToggled"] = True

    with open(args.out, "w", encoding="utf-8") as handle:
        json.dump(save, handle)
    print("bot_seed: wrote %s at %s, %d items, %d worn, %d bank, %d skills"
          % (os.path.basename(args.out), core.get("location"),
             		     len(core["inventory"]), len(core["equipment"]), len(core["bank"]), len(levels)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
