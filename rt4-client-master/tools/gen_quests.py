#!/usr/bin/env python3
"""Generate the quest table the 9Lite shell compiles in.

The client cache has the quest journal interface but not the quests' progress
ids: on this server those are handed out by the quest classes themselves. A Java
quest passes them to `super(Quests.X, index, buttonId, questPoints, varp,
notStarted, inProgress, complete)`; a Kotlin quest passes the same arguments to
its base class in the class header, `class X : Quest(Quests.X, ...)`. The names
live in one enum. Both are in 2009scape's tree, which this script reads only -
nothing is written there.

The config arguments may be named constants instead of numbers: a Kotlin
`const val` in the server's own sources, or a `Vars` constant from the ConstLib
jar (read from the class file, never from a hand-kept copy).

Output: shell/src/main/java/net/runelite/client/plugins/questlist/QuestData.java

Usage: python3 tools/gen_quests.py [--server ../2009scape-master/Server]
"""
import argparse
import os
import re
import struct
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)

DEFAULT_SERVER = os.path.join(os.path.dirname(PROJECT), "2009scape-master", "Server")
OUTPUT = os.path.join(PROJECT, "shell", "src", "main", "java", "net", "runelite",
                      "client", "plugins", "questlist", "QuestData.java")

# A few quest classes write a different value after the base class syncs the
# constructor varp. The client must read what the server really sends:
#   THE_GOLEM: updateVarps writes clientStage 0/1/5/10 to varbit 346 in varp
#     437 and other varbits (348-352, 354, 355) into the same varp.
#   ZOGRE_FLESH_EATERS: updateVarps writes varbits 488, 495 and 496 into varp
#     455; the quest stage stays in varbit 487 (varp 455 bits 0-4).
#   CREATURE_OF_FENKENSTRAIN: updateVarps writes varp 399 = 8 for stage >= 8;
#     the only such stage in the server tree is 100, so 8 means complete.
STATUS_OVERRIDES = {
    "THE_GOLEM": {"varbit": 346},
    "ZOGRE_FLESH_EATERS": {"varbit": 487},
    "CREATURE_OF_FENKENSTRAIN": {"complete": 8},
}

SUPER = re.compile(r"\bsuper\s*\(\s*Quests\.([A-Z0-9_]+)\s*,", re.S)
KOTLIN_QUEST = re.compile(
    r"\bclass\s+[A-Za-z_]\w*[^{}]*?:\s*Quest\s*\(", re.S)
ENUM_ENTRY = re.compile(r"^\s*([A-Z][A-Z0-9_]*)\s*\(\s*\"([^\"]+)\"\s*\)\s*,?\s*$", re.M)
KOTLIN_CONST = re.compile(
    r"\bconst\s+val\s+([A-Za-z_]\w*)\s*(?::\s*Int\s*)?=\s*(-?\d+)\b")
JAVA_CONST = re.compile(
    r"\bstatic\s+final\s+int\s+([A-Za-z_]\w*)\s*=\s*(-?\d+)\s*;")
COMMENT = re.compile(r"//[^\n]*|/\*.*?\*/", re.S)
VARS_CLASS = "org/rs09/consts/Vars.class"


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def java_escape(text):
    return text.replace("\\", "\\\\").replace('"', '\\"')


def strip_comments(text):
    """Replace comments with spaces, keeping newlines so tokens stay apart."""
    return COMMENT.sub(lambda m: re.sub(r"[^\n]", " ", m.group(0)), text)


def call_arguments(text, open_paren):
    """The top-level comma-separated arguments of the call at open_paren."""
    depth = 0
    start = open_paren + 1
    out = []
    index = open_paren
    while index < len(text):
        char = text[index]
        if text.startswith("//", index):
            end = text.find("\n", index)
            index = len(text) if end < 0 else end
            continue
        if text.startswith("/*", index):
            end = text.find("*/", index + 2)
            index = len(text) if end < 0 else end + 2
            continue
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
            if depth == 0:
                out.append(text[start:index].strip())
                return out
        elif char == "," and depth == 1:
            out.append(text[start:index].strip())
            start = index + 1
        index += 1
    sys.exit("unclosed Quest(...) call near: "
             + text[open_paren:open_paren + 60].replace("\n", " "))


def parse_class_int_constants(data):
    """Static final int constants with a ConstantValue attribute in a class file."""
    pos = 8  # magic, minor, major
    cp_count = struct.unpack_from(">H", data, pos)[0]
    pos += 2
    cp = [None] * cp_count
    index = 1
    while index < cp_count:
        tag = data[pos]
        pos += 1
        if tag == 1:
            length = struct.unpack_from(">H", data, pos)[0]
            pos += 2
            cp[index] = ("Utf8", data[pos:pos + length].decode("utf-8", "replace"))
            pos += length
        elif tag == 3:
            cp[index] = ("Int", struct.unpack_from(">i", data, pos)[0])
            pos += 4
        elif tag == 4:
            cp[index] = ("Float", None)
            pos += 4
        elif tag == 5:
            cp[index] = ("Long", None)
            pos += 8
            index += 1
        elif tag == 6:
            cp[index] = ("Double", None)
            pos += 8
            index += 1
        elif tag in (7, 8, 16, 19, 20):
            cp[index] = ("Ref", None)
            pos += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            cp[index] = ("Ref", None)
            pos += 4
        elif tag == 15:
            cp[index] = ("MethodHandle", None)
            pos += 3
        else:
            raise ValueError("unknown constant pool tag %d" % tag)
        index += 1
    pos += 6  # access_flags, this_class, super_class
    interfaces = struct.unpack_from(">H", data, pos)[0]
    pos += 2 + 2 * interfaces
    field_count = struct.unpack_from(">H", data, pos)[0]
    pos += 2
    out = {}
    for _ in range(field_count):
        _access, name_index, desc_index, attr_count = struct.unpack_from(">HHHH", data, pos)
        pos += 8
        name = cp[name_index][1]
        desc = cp[desc_index][1]
        value = None
        for _attr in range(attr_count):
            attr_name_index, attr_len = struct.unpack_from(">HI", data, pos)
            pos += 6
            attr_name = cp[attr_name_index][1]
            attr_start = pos
            if attr_name == "ConstantValue" and attr_len == 2:
                value_index = struct.unpack_from(">H", data, attr_start)[0]
                entry = cp[value_index]
                if entry is not None and entry[0] == "Int":
                    value = entry[1]
            pos = attr_start + attr_len
        if desc == "I" and value is not None:
            out[name] = value
    return out


def vars_constants(server):
    """The org.rs09.consts.Vars int constants, from a ConstLib or server jar."""
    candidates = []
    for sub in ("libs", "target"):
        root = os.path.join(server, sub)
        if os.path.isdir(root):
            for dirpath, _dirs, files in os.walk(root):
                for name in files:
                    if name.endswith(".jar"):
                        candidates.append(os.path.join(dirpath, name))
    m2 = os.path.expanduser(os.path.join("~", ".m2", "repository", "org", "rs09"))
    if os.path.isdir(m2):
        for dirpath, _dirs, files in os.walk(m2):
            for name in files:
                if name.endswith(".jar"):
                    candidates.append(os.path.join(dirpath, name))
    candidates.sort(reverse=True)
    for path in candidates:
        try:
            with zipfile.ZipFile(path) as jar:
                try:
                    data = jar.read(VARS_CLASS)
                except KeyError:
                    continue
                return parse_class_int_constants(data), path
        except (OSError, zipfile.BadZipFile, ValueError):
            continue
    return {}, None


def quest_names(server):
    """The enum of every quest the server knows, in its own order."""
    path = os.path.join(server, "src", "main", "content", "data", "Quests.kt")
    names = []
    for const, name in ENUM_ENTRY.findall(read(path)):
        names.append((const, name))
    if not names:
        sys.exit("no quest names found in " + path)
    return names


def collect_constants(source):
    """Named int constants from the server sources, per file and in total."""
    by_file = {}
    global_values = {}
    for root, _dirs, files in os.walk(source):
        for file in files:
            if not file.endswith((".java", ".kt")):
                continue
            path = os.path.join(root, file)
            text = strip_comments(read(path))
            pairs = KOTLIN_CONST.findall(text) + JAVA_CONST.findall(text)
            if not pairs:
                continue
            file_values = {}
            for name, raw in pairs:
                value = int(raw)
                previous = file_values.get(name)
                if previous is not None and previous != value:
                    sys.exit("%s: constant %s has two values (%d and %d)"
                             % (path, name, previous, value))
                file_values[name] = value
                global_values.setdefault(name, set()).add(value)
            if file_values:
                by_file[path] = file_values
    return by_file, global_values


class Constants:
    def __init__(self, server, source):
        self.by_file, self.global_values = collect_constants(source)
        self.vars = None
        self.vars_jar = None

    def resolve(self, token, path, server):
        raw = strip_comments(token).strip()
        if re.fullmatch(r"-?\d+", raw):
            return int(raw)
        if re.fullmatch(r"Vars\.[A-Za-z_]\w*", raw):
            name = raw.split(".", 1)[1]
            if self.vars is None:
                self.vars, self.vars_jar = vars_constants(server)
            if name not in self.vars:
                sys.exit("%s: cannot resolve %s (no Vars constant%s)"
                         % (path, raw, "" if self.vars_jar is None
                            else " in " + self.vars_jar))
            return self.vars[name]
        name = raw.split(".")[-1]
        local = self.by_file.get(path, {})
        if name in local:
            return local[name]
        values = self.global_values.get(name, set())
        if len(values) == 1:
            return next(iter(values))
        if len(values) > 1:
            sys.exit("%s: constant %s is ambiguous: %s"
                     % (path, raw, ", ".join(str(v) for v in sorted(values))))
        sys.exit("%s: cannot resolve quest argument %r" % (path, raw))


def quest_definitions(server):
    """Every quest class's config arguments, keyed by the quest index."""
    defs = {}
    source = os.path.join(server, "src", "main")
    constants = Constants(server, source)
    for root, _dirs, files in os.walk(source):
        for file in files:
            if not file.endswith((".java", ".kt")):
                continue
            path = os.path.join(root, file)
            text = read(path)
            if "Quests." not in text:
                continue
            clean = strip_comments(text)
            calls = []
            if file.endswith(".java"):
                for match in SUPER.finditer(text):
                    open_paren = text.find("(", match.start())
                    calls.append((match.group(1),
                                  call_arguments(text, open_paren)[1:]))
            else:
                for match in KOTLIN_QUEST.finditer(clean):
                    open_paren = clean.find("(", match.start())
                    tokens = call_arguments(clean, open_paren)
                    if not tokens or not tokens[0].startswith("Quests."):
                        continue
                    calls.append((tokens[0].split(".", 1)[1].strip(), tokens[1:]))
            for const, raw_args in calls:
                numbers = [constants.resolve(arg, path, server) for arg in raw_args]
                if len(numbers) < 3:
                    sys.exit("%s: %s has only %d arguments" % (path, const, len(numbers)))
                index, button, points = numbers[0], numbers[1], numbers[2]
                config = numbers[3:]
                if len(config) == 0:
                    # A quest class with no progress config (dialogue only).
                    continue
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
                defs[index].update(STATUS_OVERRIDES.get(const, {}))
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
    lines.append(" * class's constructor (Java super(...) or Kotlin class ... : Quest(...)).")
    lines.append(" * Every entry is {varp, varbit or -1, not started, in progress, complete},")
    lines.append(" * which is exactly what the server writes when it syncs a quest to the")
    lines.append(" * client, so the panel reads the same numbers the quest journal does.")
    lines.append(" * Three rows are corrected for values the server overwrites after the")
    lines.append(" * sync: THE_GOLEM uses varbit 346, ZOGRE_FLESH_EATERS varbit 487 and")
    lines.append(" * CREATURE_OF_FENKENSTRAIN complete value 8 (STATUS_OVERRIDES in the script).")
    lines.append(" *")
    lines.append(" * %d of the %d quests in this server build have a progress config; the"
                 % (len(ordered), len(names)))
    lines.append(" * other %d have none and are listed by name with no state."
                 % (len(names) - len(ordered)))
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
    lines.append("\t\t\t// Everything else is under way. Some quests write a bit mask to")
    lines.append("\t\t\t// their varp, which can be larger than the complete value, so only")
    lines.append("\t\t\t// the two exact values decide the ends.")
    lines.append("\t\t\treturn raw > notStarted ? Status.IN_PROGRESS : Status.UNKNOWN;")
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
