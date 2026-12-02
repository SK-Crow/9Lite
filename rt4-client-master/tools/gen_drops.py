#!/usr/bin/env python3
"""Generate the NPC drop table the 9Lite shell ships as a resource.

The client cache has no drop information: on this server it lives in
Server/data/configs/drop_tables.json, one table per group of NPC ids, with each
drop's item, quantity range and weight, plus the always-dropped and charm lists.
The NPC names come from npc_configs.json. Both are read only.

The output is one line per drop, grouped by NPC name so the panel can search by
name (many ids share one, e.g. every "Goblin" in the game):

    name|itemId|min|max|oneIn|kind

`oneIn` is the chance as "one in N" (0 when the weight is unknown, 1 for an
always drop), and `kind` is m (main table), a (always) or c (charm).

Output: shell/src/main/resources/net/runelite/client/plugins/drops/drops.txt

Usage: python3 tools/gen_drops.py [--server ../2009scape-master/Server]
"""
import argparse
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)

DEFAULT_SERVER = os.path.join(os.path.dirname(PROJECT), "2009scape-master", "Server")
OUTPUT = os.path.join(PROJECT, "shell", "src", "main", "resources", "net", "runelite",
                      "client", "plugins", "drops", "drops.txt")
IDS_OUTPUT = os.path.join(PROJECT, "shell", "src", "main", "resources", "net", "runelite",
                       "client", "plugins", "drops", "npc_ids.txt")


def load(path):
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def number(value, default=0):
    try:
        return int(float(value))
    except (TypeError, ValueError):
        return default


def rate(weight, total):
    """The chance as one-in-N, or 0 when it cannot be told."""
    if weight <= 0 or total <= 0:
        return 0
    return max(1, int(round(total / weight)))


def collect(server):
    configs = os.path.join(server, "data", "configs")
    tables = load(os.path.join(configs, "drop_tables.json"))
    npcs = load(os.path.join(configs, "npc_configs.json"))
    names = {}
    for npc in npcs:
        name = npc.get("name")
        if name:
            names[str(npc.get("id"))] = name.strip()

    # name -> (itemId, min, max, kind) -> one-in-N, keeping the best chance seen
    drops = {}
    used_ids = {}
    unknown_ids = 0
    for table in tables:
        ids = [part.strip() for part in str(table.get("ids", "")).split(",") if part.strip()]
        table_names = set()
        for npc_id in ids:
            name = names.get(npc_id)
            if name:
                table_names.add(name)
                used_ids[int(npc_id)] = name
            else:
                unknown_ids += 1
        if not table_names:
            continue
        for kind, key in (("m", "main"), ("c", "charm")):
            entries = table.get(key) or []
            total = sum(float(e.get("weight") or 0) for e in entries)
            for entry in entries:
                item_id = number(entry.get("id"), -1)
                if item_id < 0:
                    continue
                low = number(entry.get("minAmount"), 1)
                high = number(entry.get("maxAmount"), low)
                one_in = rate(float(entry.get("weight") or 0), total)
                for name in table_names:
                    store(drops, name, item_id, low, high, one_in, kind)
        for entry in table.get("default") or []:
            item_id = number(entry.get("id"), -1)
            if item_id < 0:
                continue
            low = number(entry.get("minAmount"), 1)
            high = number(entry.get("maxAmount"), low)
            for name in table_names:
                store(drops, name, item_id, low, high, 1, "a")
    return drops, len(names), unknown_ids, used_ids


def store(drops, name, item_id, low, high, one_in, kind):
    key = (item_id, low, high, kind)
    table = drops.setdefault(name, {})
    if key not in table or (one_in and (table[key] == 0 or one_in < table[key])):
        table[key] = one_in


def write_ids(ids):
    """id -> name for the NPCs that have a table, so a right-click can find one."""
    lines = ["%d|%s" % (npc_id, name) for npc_id, name in sorted(ids.items())]
    with open(IDS_OUTPUT, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")
    return len(lines)


def write(drops, npc_names, unknown_ids):
    lines = []
    for name in sorted(drops):
        entries = drops[name]
        # Always drops first, then the main table by chance, then charms.
        order = {"a": 0, "m": 1, "c": 2}
        for (item_id, low, high, kind), one_in in sorted(
                entries.items(), key=lambda kv: (order[kv[0][3]], kv[1] or 10 ** 9, kv[0][0])):
            lines.append("%s|%d|%d|%d|%d|%s" % (name, item_id, low, high, one_in, kind))
    text = "\n".join(lines) + "\n"

    os.makedirs(os.path.dirname(OUTPUT), exist_ok=True)
    with open(OUTPUT, "w", encoding="utf-8") as handle:
        handle.write(text)
    return len(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server", default=DEFAULT_SERVER)
    args = parser.parse_args()
    server = os.path.abspath(args.server)
    if not os.path.isdir(server):
        sys.exit("server tree not found: " + server)
    drops, npc_names, unknown_ids, used_ids = collect(server)
    count = write(drops, npc_names, unknown_ids)
    ids = write_ids(used_ids)
    print("wrote %d drop lines for %d NPC names (%d ids had no name) to %s"
          % (count, len(drops), unknown_ids, os.path.relpath(OUTPUT, PROJECT)))
    print("wrote %d NPC id -> name rows to %s" % (ids, os.path.relpath(IDS_OUTPUT, PROJECT)))


if __name__ == "__main__":
    main()
