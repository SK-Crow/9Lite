#!/usr/bin/env python3
"""Writes the farming tables in FarmingData.java from 2009scape's server data.

The farming tracker (PROGRESS step 73-78) reads each patch's varbit out of the
client, but the list of patches - which varbit belongs to which patch, what kind
it is, which crops it can grow and how long a stage takes - is the server's data,
not the client's. It used to be copied into `FarmingData.java` by hand, which is
how it drifts: the server gains a patch and the panel silently stops knowing
about it.

This reads three of the server's own files (read-only, from `2009scape-master`):

  * `FarmingPatch.kt` - the enum of patches: `S_FALADOR_ALLOTMENT_NW(708,
    PatchType.ALLOTMENT)`. The patch's display name is derived from the enum
    name, the same way the hand-written table was: each token capitalised, with
    compass tokens (`N`, `NW`, `CE`, ...) left upper case.
  * `PatchType.kt` - `stageGrowthTime`, the minutes one growth stage takes.
  * `Plantable.kt` - every crop: display name, first state value, stages and the
    patch type it grows in. Entries with a negative stage count (the scarecrow
    is one) are not crops and are skipped.

The RuneLite region each patch is listed under is *not* server data, so it lives
here, in REGIONS: it is the label RuneLite's farming tab would show for that
place (step 99 grouped the panel by it).

Run from the repo root:  python3 tools/gen_farming.py

`--check` regenerates into memory and exits non-zero when the Java file differs,
so a stale table fails the docs checks instead of being noticed in game.
"""

import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SERVER = os.path.join(
    os.path.dirname(ROOT), "2009scape-master", "Server", "src", "main", "content", "global", "skill", "farming")
TARGET = os.path.join(
    ROOT, "shell", "src", "main", "java", "net", "runelite", "client", "plugins", "farming", "FarmingData.java")

PATCH_RE = re.compile(r"^\s*([A-Z0-9_]+)\((\d+),\s*PatchType\.([A-Z_]+)\)")
TYPE_RE = re.compile(r"^\s*([A-Z_]+)\((\d+)\)")
CROP_RE = re.compile(
    r'^\s*[A-Z0-9_]+\(Items\.[A-Z0-9_]+,\s*"([^"]+)",\s*(-?\d+),\s*(-?\d+),.*?PatchType\.([A-Z_]+),')

# The RuneLite farming region for each patch (RuneLite's FarmingWorld names).
# Places RuneLite folds into a bigger region are folded the same way: the Port
# Phasmatys patches and the Canifis mushroom are "Morytania", the McGrubor's
# Wood hops are "Seers' Village".
REGIONS = {
    "S Falador Allotment NW": "Falador",
    "S Falador Allotment SE": "Falador",
    "Catherby Allotment N": "Catherby",
    "Catherby Allotment S": "Catherby",
    "Ardougne Allotment S": "Ardougne",
    "Ardougne Allotment N": "Ardougne",
    "Port Phas Allotment NW": "Morytania",
    "Port Phas Allotment SE": "Morytania",
    "Harmony Island Allotment": "Harmony",
    "Catherby Herb CE": "Catherby",
    "S Falador Herb NE": "Falador",
    "Ardougne Herb CE": "Ardougne",
    "Port Phas Herb NE": "Morytania",
    "Troll Stronghold Herb": "Troll Stronghold",
    "S Falador Flower C": "Falador",
    "Catherby Flower C": "Catherby",
    "Ardougne Flower C": "Ardougne",
    "Port Phas Flower C": "Morytania",
    "Wilderness Flower": "Wilderness",
    "N Falador Tree": "Falador",
    "Taverly Tree": "Taverley",
    "Gnome Stronghold Tree": "Gnome Stronghold",
    "Lumbridge Tree": "Lumbridge",
    "Varrock Tree": "Varrock",
    "Gnome Stronghold Fruit Tree": "Gnome Stronghold",
    "Catherby Fruit Tree": "Catherby",
    "Tree Gnome Village Fruit Tree": "Tree Gnome Village",
    "Brimhaven Fruit Tree": "Brimhaven",
    "Lletya Fruit Tree": "Lletya",
    "Entrana Hops": "Entrana",
    "Lumbridge Hops": "Lumbridge",
    "Mcgrubor Hops": "Seers' Village",
    "Yanille Hops": "Yanille",
    "Champions Guild Bush": "Champions' Guild",
    "Rimmington Bush": "Rimmington",
    "Ardougne Bush": "Ardougne",
    "Etceteria Bush": "Etceteria",
    "Etceteria Spirit Tree": "Etceteria",
    "Port Sarim Spirit Tree": "Port Sarim",
    "Karamja Spirit Tree": "Karamja",
    "Draynor Belladonna": "Draynor Manor",
    "Canifis Mushroom": "Morytania",
    "Alkharid Cactus": "Al Kharid",
    "Evil Turnip": "Draynor Manor",
    "Calquat Tree": "Tai Bwo Wannai",
}

# RuneLite's map square (WorldPoint.getRegionID) for each patch, from its
# FarmingWorld. 0 means no map square is known (the Wilderness flower patch is
# not in RuneLite's world).
REGION_IDS = {
    "S Falador Allotment NW": 12083,
    "S Falador Allotment SE": 12083,
    "Catherby Allotment N": 11062,
    "Catherby Allotment S": 11062,
    "Ardougne Allotment S": 10548,
    "Ardougne Allotment N": 10548,
    "Port Phas Allotment NW": 14391,
    "Port Phas Allotment SE": 14391,
    "Harmony Island Allotment": 15148,
    "Catherby Herb CE": 11062,
    "S Falador Herb NE": 12083,
    "Ardougne Herb CE": 10548,
    "Port Phas Herb NE": 14391,
    "Troll Stronghold Herb": 11321,
    "S Falador Flower C": 12083,
    "Catherby Flower C": 11062,
    "Ardougne Flower C": 10548,
    "Port Phas Flower C": 14391,
    "Wilderness Flower": 0,
    "N Falador Tree": 11828,
    "Taverly Tree": 11573,
    "Gnome Stronghold Tree": 9781,
    "Lumbridge Tree": 12594,
    "Varrock Tree": 12854,
    "Gnome Stronghold Fruit Tree": 9781,
    "Catherby Fruit Tree": 11317,
    "Tree Gnome Village Fruit Tree": 9777,
    "Brimhaven Fruit Tree": 11058,
    "Lletya Fruit Tree": 9265,
    "Entrana Hops": 11060,
    "Lumbridge Hops": 12851,
    "Mcgrubor Hops": 10551,
    "Yanille Hops": 10288,
    "Champions Guild Bush": 12596,
    "Rimmington Bush": 11570,
    "Ardougne Bush": 10290,
    "Etceteria Bush": 10300,
    "Etceteria Spirit Tree": 10300,
    "Port Sarim Spirit Tree": 12082,
    "Karamja Spirit Tree": 11058,
    "Draynor Belladonna": 12340,
    "Canifis Mushroom": 13622,
    "Alkharid Cactus": 13106,
    "Evil Turnip": 12340,
    "Calquat Tree": 11056,
}


def display_name(enum_name):
    """`S_FALADOR_ALLOTMENT_NW` -> `S Falador Allotment NW`."""
    words = []
    for token in enum_name.split("_"):
        words.append(token if len(token) <= 2 else token.capitalize())
    return " ".join(words)


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read().splitlines()


def parse_patches():
    patches = []
    for line in read(os.path.join(SERVER, "FarmingPatch.kt")):
        match = PATCH_RE.match(line)
        if match:
            name = display_name(match.group(1))
            patches.append((name, int(match.group(2)), match.group(3)))
    return patches


def parse_minutes():
    minutes = {}
    for line in read(os.path.join(SERVER, "PatchType.kt")):
        match = TYPE_RE.match(line)
        if match:
            minutes[match.group(1)] = int(match.group(2))
    return minutes


def parse_crops():
    crops = []
    for line in read(os.path.join(SERVER, "Plantable.kt")):
        match = CROP_RE.match(line)
        if not match:
            continue
        name, first, stages, kind = match.group(1), int(match.group(2)), int(match.group(3)), match.group(4)
        if stages < 0:
            # The scarecrow sits in the plantable list with -3 stages; it is not
            # something a patch grows.
            continue
        crops.append((name, first, stages, kind))
    return crops


def patches_block(patches):
    lines = []
    for name, varbit, kind in patches:
        region = REGIONS.get(name)
        if region is None:
            raise SystemExit("gen_farming: no region for patch '%s' - add it to REGIONS" % name)
        region_id = REGION_IDS.get(name)
        if region_id is None:
            raise SystemExit("gen_farming: no region id for patch '%s' - add it to REGION_IDS" % name)
        lines.append('\t\tnew Patch("%s", "%s", %d, %d, "%s"),' % (name, region, region_id, varbit, kind))
    return lines


def crops_block(crops):
    return ['\t\tnew Crop("%s", %d, %d, "%s"),' % crop for crop in crops]


def minutes_block(minutes):
    by_value = {}
    for kind, value in minutes.items():
        by_value.setdefault(value, []).append(kind)
    lines = ["\t\tswitch (kind) {"]
    for value in sorted(by_value):
        for kind in sorted(by_value[value]):
            lines.append('\t\t\tcase "%s":' % kind)
        lines.append("\t\t\t\treturn %d;" % value)
    lines.append("\t\t\tdefault:")
    lines.append("\t\t\t\treturn 0;")
    lines.append("\t\t}")
    return lines


def replace_between(text, begin, end, body):
    marker_begin = "\t\t// BEGIN GENERATED %s" % begin
    marker_end = "\t\t// END GENERATED %s" % end
    start = text.index(marker_begin) + len(marker_begin)
    stop = text.index(marker_end)
    return text[:start] + "\n" + "\n".join(body) + "\n" + text[stop:]


def main():
    patches = parse_patches()
    minutes = parse_minutes()
    crops = parse_crops()
    for name, varbit, kind in patches:
        if kind not in minutes:
            raise SystemExit("gen_farming: patch '%s' has unknown type %s" % (name, kind))
    for crop in crops:
        if crop[3] not in minutes:
            raise SystemExit("gen_farming: crop '%s' has unknown type %s" % (crop[0], crop[3]))
    with open(TARGET, encoding="utf-8") as handle:
        text = handle.read()
    text = replace_between(text, "PATCHES", "PATCHES", patches_block(patches))
    text = replace_between(text, "CROPS", "CROPS", crops_block(crops))
    text = replace_between(text, "MINUTES", "MINUTES", minutes_block(minutes))

    if "--check" in sys.argv[1:]:
        with open(TARGET, encoding="utf-8") as handle:
            if handle.read() != text:
                print("gen_farming: %s is stale - run python3 tools/gen_farming.py" % os.path.basename(TARGET))
                return 1
        print("gen_farming: FarmingData.java is current")
        return 0

    with open(TARGET, "w", encoding="utf-8") as handle:
        handle.write(text)
    print("wrote %d patches, %d crops and %d patch types to %s"
          % (len(patches), len(crops), len(minutes), os.path.basename(TARGET)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
