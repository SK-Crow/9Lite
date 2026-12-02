#!/usr/bin/env python3
"""Generate the clue scroll dataset from 2009scape's treasure trail handlers.

9Lite's clue scroll plugin shows what a clue asks for - the text on the scroll,
the items an emote clue wants, and where a map or coordinate clue digs - and none
of that is in the client cache: it is in the server's own clue handlers, one
`register(...)` call per clue. This reads those three files read-only and writes
a Java table the shell compiles in:

    ../2009scape-master/Server/src/main/content/global/activity/ttrail/
        EmoteCluePlugin.kt        (49 emote clues: emote, commence emote, items)
        MapCluePlugin.kt          (25 map clues: dig or search location)
        CoordinateCluePlugin.java (~60 coordinate clues: dig location)

Item ids come from the constants the handlers name (`Items.CLUE_SCROLL_2677`),
resolved through `org.rs09.consts.Items` in the built server jar so a name like
`ITEMS_CLUE_SCROLL_2677` cannot silently become the wrong number.

    python3 tools/gen_clues.py           # rewrite ClueData.java
"""

import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SERVER = os.path.normpath(os.path.join(ROOT, '..', '2009scape-master'))
TRAIL = os.path.join(SERVER, 'Server', 'src', 'main', 'content', 'global', 'activity', 'ttrail')
JAR = os.path.join(SERVER, 'builddir', 'server.jar')
JAVAP = os.path.join(ROOT, '.tools', 'jdk-11', 'bin', 'javap')
OUT = os.path.join(ROOT, 'shell', 'src', 'main', 'java', 'net', 'runelite', 'client',
                   'plugins', 'cluescroll', 'ClueData.java')


def item_constants():
    """name -> id for every constant in org.rs09.consts.Items."""
    if not (os.path.exists(JAVAP) and os.path.exists(JAR)):
        print('warn: javap or the server jar is missing; item ids come from the '
              'name suffix instead', file=sys.stderr)
        return {}
    out = subprocess.run([JAVAP, '-p', '-constants', '-cp', JAR, 'org.rs09.consts.Items'],
                         capture_output=True, text=True, check=True).stdout
    table = {}
    for m in re.finditer(r'public static final int (\w+) = (-?\d+);', out):
        table[m.group(1)] = int(m.group(2))
    return table


CONSTANTS = item_constants()


def item_id(token):
    """`Items.SNAKESKIN_BOOTS_6328` -> 6328."""
    name = token.strip().split('.')[-1]
    if name in CONSTANTS:
        return CONSTANTS[name]
    m = re.search(r'_(\d+)$', name)
    if not m:
        raise SystemExit('cannot resolve item constant ' + token)
    return int(m.group(1))


def split_args(text):
    """Split a Kotlin/Java argument list at top-level commas, keeping strings."""
    args, depth, current, in_string = [], 0, [], False
    escaped = False
    for ch in text:
        if in_string:
            current.append(ch)
            if escaped:
                escaped = False
            elif ch == '\\':
                escaped = True
            elif ch == '"':
                in_string = False
            continue
        if ch == '"':
            in_string = True
            current.append(ch)
        elif ch in '([':
            depth += 1
            current.append(ch)
        elif ch in ')]':
            depth -= 1
            current.append(ch)
        elif ch == ',' and depth == 0:
            args.append(''.join(current).strip())
            current = []
        else:
            current.append(ch)
    tail = ''.join(current).strip()
    if tail:
        args.append(tail)
    return args


def call_args(line, name):
    """The argument list of `name(...)` in `line`, or None."""
    at = line.find(name + '(')
    if at < 0:
        return None
    body = line[at + len(name) + 1:]
    if not body.endswith('))') and not body.endswith(');'):
        return None
    # Trim the call's own closing bracket and the register(...) wrapper.
    body = body.rstrip()
    while body.endswith(')') or body.endswith(';'):
        body = body[:-1].rstrip()
    return split_args(body)


def clue_text(token):
    return token.strip().strip('"').replace('\\"', '"')


def emit(clue_id, kind, name, level, text, items, emote, commence, x, y, plane, source):
    return dict(id=clue_id, kind=kind, name=name, level=level, text=text, items=items,
                emote=emote, commence=commence, x=x, y=y, plane=plane, source=source)


def read_lines(filename):
    with open(os.path.join(TRAIL, filename), encoding='utf-8') as handle:
        return [line.rstrip('\n') for line in handle]


def parse_emote():
    clues = []
    emote = None
    for line in read_lines('EmoteCluePlugin.kt'):
        if 'register(' not in line or 'EmoteCluePlugin("' not in line:
            m = re.search(r'\bvar emote = Emotes\.(\w+)', line) or re.search(r'\bemote = Emotes\.(\w+)', line)
            if m:
                emote = m.group(1)
            continue
        args = call_args(line, 'EmoteCluePlugin')
        if not args:
            continue
        name = clue_text(args[0])
        clue_id = item_id(args[1])
        level = args[2].split('.')[-1]
        emotes, items, empty, text, areas = [], [], [], '', []
        for arg in args[3:]:
            if arg.startswith('arrayOf('):
                for group in re.finditer(r'intArrayOf\(([^)]*)\)', arg):
                    items.append([item_id(t) for t in group.group(1).split(',') if t.strip()])
            elif arg.startswith('intArrayOf('):
                # Empty-slot lists can name slots instead of numbering them; the
                # plugin does not use them, so anything that is not a number is
                # dropped.
                empty = [int(v) for v in arg[len('intArrayOf('):-1].split(',') if v.strip().isdigit()]
            elif arg.startswith('ZoneBorders('):
                # The area a clue answers in; the plugin only needs the text and
                # the items, so it is read but not kept.
                areas.append([int(v.strip()) for v in arg[len('ZoneBorders('):-1].split(',') if v.strip().lstrip('-').isdigit()])
            elif arg.startswith('Emotes.'):
                emotes.append(arg.split('.')[-1])
            elif arg == 'emote':
                if emote:
                    emotes.insert(0, emote)
            elif arg.startswith('"'):
                text = clue_text(arg)
        primary = emotes[0] if emotes else ''
        commence = emotes[1] if len(emotes) > 1 else ''
        clues.append(emit(clue_id, 'EMOTE', name, level, text, items, primary, commence,
                          0, 0, 0, 'EmoteCluePlugin'))
    return clues


def parse_map():
    clues = []
    for line in read_lines('MapCluePlugin.kt'):
        if 'register(' not in line or 'MapCluePlugin("' not in line:
            continue
        args = call_args(line, 'MapCluePlugin')
        if not args:
            continue
        name = clue_text(args[0])
        clue_id = item_id(args[1])
        level = args[2].split('.')[-1]
        x = y = plane = 0
        for arg in args:
            m = re.match(r'Location\.create\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)', arg)
            if m:
                x, y, plane = (int(m.group(1)), int(m.group(2)), int(m.group(3)))
        clues.append(emit(clue_id, 'MAP', name, level, '', [], '', '', x, y, plane,
                          'MapCluePlugin'))
    return clues


def parse_coordinate():
    clues = []
    for line in read_lines('CoordinateCluePlugin.java'):
        if 'register(new CoordinateCluePlugin(' not in line or line.strip().startswith('//'):
            continue
        m = re.match(r'\s*register\(new CoordinateCluePlugin\("([^"]+)",\s*(\d+),\s*ClueLevel\.(\w+),\s*'
                     r'new Location\((-?\d+),\s*(-?\d+),\s*(-?\d+)\),\s*"([^"]*)"\)\);', line)
        if not m:
            print('warn: unparsed coordinate clue: ' + line.strip()[:80], file=sys.stderr)
            continue
        clues.append(emit(int(m.group(2)), 'COORDINATE', m.group(1), m.group(3),
                          m.group(7).replace('<br>', '\n'), [], '', '',
                          int(m.group(4)), int(m.group(5)), int(m.group(6)), 'CoordinateCluePlugin'))
    return clues


HEADER = '''/*
 * 9Lite clue scroll data (generated - do not edit by hand).
 *
 * Written by tools/gen_clues.py from 2009scape's treasure trail handlers, which
 * are the only place these clues exist: the client cache has the scroll item and
 * nothing else. Each entry is one `register(...)` call in
 *
 *   EmoteCluePlugin.kt        the emote and the items the scroll asks for
 *   MapCluePlugin.kt          where the map leads
 *   CoordinateCluePlugin.java where the coordinate reading digs
 *
 * Re-run the generator after a server update:
 *
 *   python3 tools/gen_clues.py
 */
package net.runelite.client.plugins.cluescroll;

import java.util.HashMap;
import java.util.Map;

public final class ClueData {

\tpublic enum Kind {
\t\tEMOTE, MAP, COORDINATE
\t}

\tpublic static final class Clue {
\t\tprivate final int id;
\t\tprivate final Kind kind;
\t\tprivate final String name;
\t\tprivate final String level;
\t\tprivate final String text;
\t\tprivate final int[][] items;
\t\tprivate final String emote;
\t\tprivate final String commenceEmote;
\t\tprivate final int x;
\t\tprivate final int y;
\t\tprivate final int plane;

\t\tClue(int id, Kind kind, String name, String level, String text, int[][] items,
\t\t\tString emote, String commenceEmote, int x, int y, int plane) {
\t\t\tthis.id = id;
\t\t\tthis.kind = kind;
\t\t\tthis.name = name;
\t\t\tthis.level = level;
\t\t\tthis.text = text;
\t\t\tthis.items = items;
\t\t\tthis.emote = emote;
\t\t\tthis.commenceEmote = commenceEmote;
\t\t\tthis.x = x;
\t\t\tthis.y = y;
\t\t\tthis.plane = plane;
\t\t}

\t\tpublic int getId() { return id; }
\t\tpublic Kind getKind() { return kind; }
\t\tpublic String getName() { return name; }
\t\tpublic String getLevel() { return level; }
\t\tpublic String getText() { return text; }
\t\t/** Emote clues: each element lists the item ids that satisfy one slot. */
\t\tpublic int[][] getItems() { return items; }
\t\tpublic String getEmote() { return emote; }
\t\tpublic String getCommenceEmote() { return commenceEmote; }
\t\tpublic int getX() { return x; }
\t\tpublic int getY() { return y; }
\t\tpublic int getPlane() { return plane; }
\t}

\tprivate static final Map<Integer, Clue> CLUES = new HashMap<>();

\tprivate ClueData() {
\t}

\t/** The clue with this item id, or null. */
\tpublic static Clue forId(int itemId) {
\t\treturn CLUES.get(itemId);
\t}

\tpublic static int size() {
\t\treturn CLUES.size();
\t}

\tprivate static void add(Clue clue) {
\t\tCLUES.put(clue.getId(), clue);
\t}

\tstatic {
'''

FOOTER = '''\t}
}
'''


def java_string(value):
    return '"' + value.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n') + '"'


def java_items(items):
    if not items:
        return 'new int[0][]'
    groups = ', '.join('{' + ', '.join(str(i) for i in group) + '}' for group in items)
    return 'new int[][]{' + groups + '}'


def write(clues):
    lines = [HEADER]
    for clue in clues:
        lines.append('\t\tadd(new Clue({}, Kind.{}, {}, {}, {}, {}, {}, {}, {}, {}, {}));\n'.format(
            clue['id'], clue['kind'], java_string(clue['name']), java_string(clue['level']),
            java_string(clue['text']), java_items(clue['items']),
            java_string(clue['emote']), java_string(clue['commence']),
            clue['x'], clue['y'], clue['plane']))
    lines.append(FOOTER)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, 'w', encoding='utf-8') as handle:
        handle.write(''.join(lines))
    kinds = {}
    for clue in clues:
        kinds[clue['kind']] = kinds.get(clue['kind'], 0) + 1
    print('wrote {} clues to {}: {}'.format(
        len(clues), os.path.relpath(OUT, ROOT),
        ', '.join('{} {}'.format(v, k.lower()) for k, v in sorted(kinds.items()))))


def main():
    clues = parse_emote() + parse_map() + parse_coordinate()
    ids = [c['id'] for c in clues]
    duplicates = {i for i in ids if ids.count(i) > 1}
    if duplicates:
        raise SystemExit('duplicate clue ids: ' + ', '.join(str(i) for i in sorted(duplicates)))
    write(clues)


if __name__ == '__main__':
    main()
