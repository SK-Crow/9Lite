#!/usr/bin/env python3
"""Generate the quest table the 9Lite shell compiles in.

The client cache has the quest journal interface but not the quests' progress
ids: on this server those are handed out by the quest classes themselves, one
`super(Quests.X, index, buttonId, questPoints, varp, notStarted, inProgress,
complete)` call per implemented quest, and the names live in one enum. Both are
in 2009scape's tree, which this script reads only - nothing is written there.

Output: shell/src/main/java/net/runelite/client/plugins/questlist/QuestData.java

Usage: python3 tools/gen_quests.py [--server ../2009scape-master/Server]
"""
import argparse
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)

DEFAULT_SERVER = os.path.join(os.path.dirname(PROJECT), "2009scape-master", "Server")
OUTPUT = os.path.join(PROJECT, "shell", "src", "main", "java", "net", "runelite",
                      "client", "plugins", "questlist", "QuestData.java")

SUPER = re.compile(r"super\s*\(\s*Quests\.([A-Z0-9_]+)\s*,(.*?)\)\s*;", re.S)
ENUM_ENTRY = re.compile(r"^\s*([A-Z][A-Z0-9_]*)\s*\(\s*\"([^\"]+)\"\s*\)\s*,?\s*$", re.M)


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def java_escape(text):
    return text.replace("\\", "\\\\").replace('"', '\\"')


def quest_names(server):
    """The enum of every quest the server knows, in its own order."""
    path = os.path.join(server, "src", "main", "content", "data", "Quests.kt")
    names = []
    for const, name in ENUM_ENTRY.findall(read(path)):
        names.append((const, name))
    if not names:
        sys.exit("no quest names found in " + path)
    return names


def quest_definitions(server):
    """Every quest class's super(...) call, keyed by the enum constant."""
    defs = {}
    source = os.path.join(server, "src", "main")
    for root, _dirs, files in os.walk(source):
        for file in files:
            if not file.endswith((".java", ".kt")):
                continue
            path = os.path.join(root, file)
            text = read(path)
            if "Quests." not in text:
                continue
            for const, args in SUPER.findall(text):
                numbers = [int(n) for n in re.findall(r"-?\d+", args)]
                if len(numbers) < 4:
                    # Not a quest definition (a dialogue or a helper calling some
                    # other super with a Quests argument).
                    continue
                index, button, points = numbers[0], numbers[1], numbers[2]
                config = numbers[3:]
                if len(config) == 4:
                    varp, varbit = config[0], -1
                    not_started, in_progress, complete = config[1], config[2], config[3]
                elif len(config) == 5:
                    varp, varbit = config[0], config[1]
                    not_started, in_progress, complete = config[2], config[3], config[4]
                else:
                    sys.exit("%s: %s has %d config numbers" % (path, const, len(config)))
                if index in defs:
                    sys.exit("quest index %d defined twice (%s and %s)"
                             % (index, defs[index]["const"], const))
                defs[index] = {
                    "const": const,
                    "index": index,
                    "button": button,
                    "points": points,
                    "varp": varp,
                    "varbit": varbit,
                    "notStarted": not_started,
                    "inProgress": in_progress,
                    "complete": complete,
                    "file": os.path.relpath(path, server),
                }
    if not defs:
        sys.exit("no quest definitions found under " + source)
    return defs


def write(names, defs):
    by_const = {const: name for const, name in names}
    ordered = [defs[index] for index in sorted(defs)]
    missing = [d["const"] for d in ordered if d["const"] not in by_const]
    if missing:
        sys.exit("quest definitions with no name in Quests.kt: " + ", ".join(missing))

    lines = []
    lines.append("/*")
    lines.append(" * 9Lite quest table (generated - do not edit).")
    lines.append(" *")
    lines.append(" * Written by tools/gen_quests.py from 2009scape's own tree: the names come")
    lines.append(" * from content/data/Quests.kt and the progress configs from each quest")
    lines.append(" * class's super(...) call. Every entry is {varp, varbit or -1, "
                 "not started, in progress, complete},")
    lines.append(" * which is exactly what the server writes when it syncs a quest to the")
    lines.append(" * client, so the panel reads the same numbers the quest journal does.")
    lines.append(" *")
    lines.append(" * %d of the %d quests in this server build have a progress config; the"
                 % (len(ordered), len(names)))
    lines.append(" * rest are dialogue only and are listed by name with no state.")
    lines.append(" */")
    lines.append("package net.runelite.client.plugins.questlist;")
    lines.append("")
    lines.append("public final class QuestData")
    lines.append("{")
    lines.append("\t/** How many quests the server's enum lists, tracked or not. */")
    lines.append("\tpublic static final int TOTAL_QUESTS = %d;" % len(names))
    lines.append("")
    lines.append("\t/** Every quest name the server knows, in its own order. */")
    lines.append("\tpublic static final String[] ALL_NAMES =")
    lines.append("\t{")
    for _const, name in names:
        lines.append('\t\t"%s",' % java_escape(name))
    lines.append("\t};")
    lines.append("")
    lines.append("")
    lines.append("\tpublic enum Status")
    lines.append("\t{")
    lines.append("\t\tNOT_STARTED, IN_PROGRESS, COMPLETE, UNKNOWN")
    lines.append("\t}")
    lines.append("")
    lines.append("\tpublic static final class Quest")
    lines.append("\t{")
    lines.append("\t\tpublic final String name;")
    lines.append("\t\t/** The quest's index in the server's repository. */")
    lines.append("\t\tpublic final int index;")
    lines.append("\t\t/** The journal's button id, from the quest class. */")
    lines.append("\t\tpublic final int buttonId;")
    lines.append("\t\tpublic final int questPoints;")
    lines.append("\t\tpublic final int varp;")
    lines.append("\t\t/** The varbit inside {@link #varp}, or -1 when the value is the varp itself. */")
    lines.append("\t\tpublic final int varbit;")
    lines.append("\t\tpublic final int notStarted;")
    lines.append("\t\tpublic final int inProgress;")
    lines.append("\t\tpublic final int complete;")
    lines.append("")
    lines.append("\t\tQuest(String name, int index, int buttonId, int questPoints, int varp, int varbit,")
    lines.append("\t\t\tint notStarted, int inProgress, int complete)")
    lines.append("\t\t{")
    lines.append("\t\t\tthis.name = name;")
    lines.append("\t\t\tthis.index = index;")
    lines.append("\t\t\tthis.buttonId = buttonId;")
    lines.append("\t\t\tthis.questPoints = questPoints;")
    lines.append("\t\t\tthis.varp = varp;")
    lines.append("\t\t\tthis.varbit = varbit;")
    lines.append("\t\t\tthis.notStarted = notStarted;")
    lines.append("\t\t\tthis.inProgress = inProgress;")
    lines.append("\t\t\tthis.complete = complete;")
    lines.append("\t\t}")
    lines.append("")
    lines.append("\t\t/** What a raw varp (or varbit) value means. */")
    lines.append("\t\tpublic Status statusOf(int raw)")
    lines.append("\t\t{")
    lines.append("\t\t\tif (raw == complete)")
    lines.append("\t\t\t{")
    lines.append("\t\t\t\treturn Status.COMPLETE;")
    lines.append("\t\t\t}")
    lines.append("\t\t\tif (raw == notStarted)")
    lines.append("\t\t\t{")
    lines.append("\t\t\t\treturn Status.NOT_STARTED;")
    lines.append("\t\t\t}")
    lines.append("\t\t\t// Everything else is a stage between the two, as the server's")
    lines.append("\t\t\t// own stage numbers are: 1 to 99 while the quest is under way.")
    lines.append("\t\t\treturn raw == inProgress || (raw > notStarted && raw < complete && raw > 0)")
    lines.append("\t\t\t\t? Status.IN_PROGRESS : Status.UNKNOWN;")
    lines.append("\t\t}")
    lines.append("\t}")
    lines.append("")
    lines.append("\tpublic static final Quest[] QUESTS =")
    lines.append("\t{")
    for d in ordered:
        lines.append('\t\tnew Quest("%s", %d, %d, %d, %d, %d, %d, %d, %d), // %s'
                     % (java_escape(by_const[d["const"]]), d["index"], d["button"],
                        d["points"], d["varp"], d["varbit"], d["notStarted"],
                        d["inProgress"], d["complete"], d["const"]))
    lines.append("\t};")
    lines.append("")
    lines.append("\tprivate QuestData()")
    lines.append("\t{")
    lines.append("\t}")
    lines.append("")
    lines.append("\tpublic static Quest forIndex(int index)")
    lines.append("\t{")
    lines.append("\t\tfor (Quest quest : QUESTS)")
    lines.append("\t\t{")
    lines.append("\t\t\tif (quest.index == index)")
    lines.append("\t\t\t{")
    lines.append("\t\t\t\treturn quest;")
    lines.append("\t\t\t}")
    lines.append("\t\t}")
    lines.append("\t\treturn null;")
    lines.append("\t}")
    lines.append("}")
    lines.append("")

    os.makedirs(os.path.dirname(OUTPUT), exist_ok=True)
    with open(OUTPUT, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines))
    return ordered, names


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server", default=DEFAULT_SERVER)
    args = parser.parse_args()
    server = os.path.abspath(args.server)
    if not os.path.isdir(server):
        sys.exit("server tree not found: " + server)
    names = quest_names(server)
    defs = quest_definitions(server)
    ordered, names = write(names, defs)
    points = sum(d["points"] for d in ordered)
    print("wrote %d quests (%d in the server's enum, %d quest points) to %s"
          % (len(ordered), len(names), points, os.path.relpath(OUTPUT, PROJECT)))


if __name__ == "__main__":
    main()
