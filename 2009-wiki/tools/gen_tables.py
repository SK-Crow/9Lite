#!/usr/bin/env python3
"""Generate the shop, drop and spawn data tables for the 9Lite Wiki.

Inputs are read-only files from the local 2009Scape server tree:
  * Server/data/configs/shops.json
  * Server/data/configs/npc_spawns.json
  * Server/data/configs/npc_configs.json
  * Server/data/configs/item_configs.json
  * Server/data/configs/drop_tables.json
  * dumps/530/config/dump.npc (server cache NPC definitions used by the
    Bestiary for names, combat levels and the fightable set)
The Bestiary page's editorial Category column is reused for the spawn table.

Generated blocks live between markers in three content files:
  content/shops.html        -> shop-directory
  content/spawns.html       -> spawn-top, spawn-respawn
  content/drop-tables.html  -> drop-special-slots, drop-lookup

Run from anywhere:
  python3 tools/gen_tables.py          write the generated blocks
  python3 tools/gen_tables.py --check  exit 0 only when every block is current
"""

from __future__ import annotations

import ast
import html
import json
import re
import sys
from collections import defaultdict
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
WIKI_ROOT = TOOLS_DIR.parent
REPO_ROOT = WIKI_ROOT.parent
CONFIG_DIR = REPO_ROOT / "2009scape-master" / "Server" / "data" / "configs"
NPC_DUMP = REPO_ROOT / "2009scape-master" / "dumps" / "530" / "config" / "dump.npc"
ICON_DIR = WIKI_ROOT / "assets" / "item-icons"
CONTENT_DIR = WIKI_ROOT / "content"
BESTIARY_PAGE = CONTENT_DIR / "bestiary.html"

DATE = "2026-12-18"
DATE_LABEL = "18 December 2026"

SECTIONS = [
    ("default", "Guaranteed"),
    ("main", "Main"),
    ("charm", "Charm"),
    ("tertiary", "Tertiary"),
]

# Special drop slot IDs.  label, icon id (or None), table effect, row note.
SPECIAL_SLOTS = [
    ("0", "Nothing", None,
     "The roll produces no item.",
     "Nothing: the roll produces no item."),
    ("1", "Clue scroll (easy)", "2677",
     "Gives a random easy clue scroll.",
     "Clue scroll slot: gives a random easy clue scroll."),
    ("31", "Rare drop table", None,
     "Rolls the shared rare drop table.",
     "Rare drop table slot: rolls the shared rare drop table."),
    ("799", "CELE minor drop table", None,
     "Rolls the CELE minor drop table.",
     "CELE minor drop table slot."),
    ("5733", "Clue scroll (medium)", "2677",
     "Gives a random medium clue scroll.",
     "Clue scroll slot: gives a random medium clue scroll."),
    ("12070", "Clue scroll (hard)", "2677",
     "Gives a random hard clue scroll.",
     "Clue scroll slot: gives a random hard clue scroll."),
    ("14422", "Uncommon seed drop table", None,
     "Rolls the uncommon seed drop table.",
     "Uncommon seed drop table slot."),
    ("14424", "Herb drop table", None,
     "Rolls the herb drop table.",
     "Herb drop table slot."),
    ("14426", "Gem drop table", None,
     "Rolls the gem drop table.",
     "Gem drop table slot."),
    ("14428", "Rare seed drop table", None,
     "Rolls the rare seed drop table.",
     "Rare seed drop table slot."),
    ("14430", "Allotment seed drop table", None,
     "Rolls the allotment seed drop table.",
     "Allotment seed drop table slot."),
]
SPECIAL_BY_ID = {row[0]: row for row in SPECIAL_SLOTS}

CURRENCY_LABELS = {
    "995": "Coins",
    "6529": "Tokkul",
    "6306": "Trading sticks",
    "1464": "Archery ticket",
    "4067": "Castle Wars ticket",
}


class TableError(Exception):
    """A content page is missing a marker or has invalid input."""


def read_json(name):
    path = CONFIG_DIR / name
    with path.open("r", encoding="utf-8") as handle:
        return json.load(handle)


def esc(value):
    return html.escape(str(value), quote=False)


def strip_tags(value):
    return html.unescape(re.sub(r"<[^>]+>", "", value)).strip()


def parse_npc_cache(path):
    """Parse dumps/530/config/dump.npc into {id: {name, level, options}}."""
    if not path.exists():
        raise TableError("Missing NPC cache dump: %s" % path)
    text = path.read_text(encoding="utf-8", errors="replace")
    blocks = re.split(r"^// (\d+)\s*$", text, flags=re.M)
    npc = {}
    for index in range(1, len(blocks), 2):
        npc_id = blocks[index]
        rec = {}
        for line in blocks[index + 1].splitlines():
            if "=" in line:
                key, value = line.split("=", 1)
                rec[key.strip()] = value.strip()
        try:
            level = int(rec.get("vislevel", "0") or 0)
        except ValueError:
            level = 0
        options = [rec.get("op%d" % n, "") for n in range(1, 6)]
        npc[npc_id] = {
            "name": rec.get("name", "").strip(),
            "level": level,
            "options": options,
        }
    return npc


def is_fightable(rec):
    return (
        bool(rec["name"])
        and rec["level"] > 0
        and any(option == "Attack" for option in rec["options"])
    )


def load_bestiary_categories():
    """Read the editorial monster categories from the Bestiary table rows."""
    if not BESTIARY_PAGE.exists():
        return {}
    text = BESTIARY_PAGE.read_text(encoding="utf-8", errors="replace")
    match = re.search(
        r'<table[^>]*id="bestiary-table-monsters".*?</table>', text, re.S)
    if not match:
        return {}
    categories = {}
    for row in re.finditer(
        r'<th scope="row" class="equip-item-col">(.*?)</th>\s*<td>(.*?)</td>',
        match.group(0),
        re.S,
    ):
        categories[strip_tags(row.group(1))] = strip_tags(row.group(2))
    return categories


def drop_entries(raw):
    """drop_tables.json stores most section lists as Python-literal strings."""
    if raw is None:
        return []
    if isinstance(raw, str):
        raw = raw.strip()
        if not raw:
            return []
        try:
            raw = ast.literal_eval(raw)
        except (SyntaxError, ValueError) as exc:
            raise TableError("Bad drop list: %r" % raw[:120]) from exc
    return raw or []


def fmt_pct(value):
    if value <= 0:
        return "0%"
    if value < 0.01:
        return "<0.01%"
    if value >= 10:
        return f"{value:.1f}%"
    if value >= 1:
        return f"{value:.2f}%"
    return f"{value:.3f}%"


def fmt_inv(value):
    if value >= 100:
        return f"{round(value):,}"
    if value >= 10:
        return f"{value:.1f}"
    text = f"{value:.2f}"
    if text.endswith("0"):
        text = text[:-1]
    return text


# ---------------------------------------------------------------------------
# Shops
# ---------------------------------------------------------------------------

def parse_stock(raw):
    entries = []
    for chunk in str(raw or "").split("-"):
        chunk = chunk.strip()
        if not chunk:
            continue
        if chunk.startswith("{") and chunk.endswith("}"):
            chunk = chunk[1:-1]
        parts = [part.strip() for part in chunk.split(",")]
        if len(parts) != 3:
            raise TableError("Bad shop stock entry: %r" % chunk)
        entries.append((parts[0], parts[1], parts[2]))
    return entries


def npc_names_cell(raw_ids, npc_configs, npc_cache):
    ids = [part.strip() for part in str(raw_ids or "").split(",") if part.strip()]
    if not ids:
        return "None in file"
    parts = []
    for npc_id in ids:
        rec = npc_configs.get(npc_id) or {}
        name = rec.get("name") or npc_cache.get(npc_id, {}).get("name")
        if name:
            parts.append("%s (%s)" % (esc(name), esc(npc_id)))
        else:
            parts.append("NPC %s" % esc(npc_id))
    return ", ".join(parts)


def build_shops(shops, items, npc_configs, npc_cache):
    rows = []
    for shop in sorted(shops, key=lambda s: int(str(s.get("id", 0)))):
        shop_id = str(shop.get("id", "")).strip()
        title = esc(shop.get("title", ""))
        npcs = npc_names_cell(shop.get("npcs", ""), npc_configs, npc_cache)
        currency_id = str(shop.get("currency", "")).strip()
        currency_name = (
            CURRENCY_LABELS.get(currency_id)
            or (items.get(currency_id) or {}).get("name")
            or ("Item %s" % currency_id if currency_id else "Unknown")
        )
        icon_path = ICON_DIR / (currency_id + ".png") if currency_id else None
        if icon_path and icon_path.exists():
            currency = (
                '<img class="item-icon" src="assets/item-icons/%s.png" '
                'alt="" width="38" height="34" loading="lazy">%s'
                % (esc(currency_id), esc(currency_name))
            )
        else:
            currency = esc(currency_name)
        general = "Yes" if str(shop.get("general_store", "")).lower() == "true" else "No"
        stock_entries = parse_stock(shop.get("stock", ""))
        if stock_entries:
            stock_lines = []
            for item_id, amount, rate in stock_entries:
                name = (items.get(item_id) or {}).get("name") or ("Item %s" % item_id)
                if amount.lower() == "inf":
                    amount_text = "infinite"
                else:
                    amount_text = amount
                if rate == "0":
                    rate_text = "never restocks"
                else:
                    rate_text = "%s ticks" % rate
                stock_lines.append(
                    "%s &times; %s (%s)"
                    % (esc(name), esc(amount_text), esc(rate_text))
                )
            count_word = "item" if len(stock_entries) == 1 else "items"
            stock = (
                '<details><summary>%d %s</summary>'
                '<div class="shop-stock-list">%s</div></details>'
                % (len(stock_entries), count_word, "<br>".join(stock_lines))
            )
        else:
            stock = "No stock entries"
        rows.append(
            "<tr><td class=\"num\">%s</td><td>%s</td><td>%s</td>"
            "<td>%s</td><td>%s</td><td>%s</td></tr>"
            % (esc(shop_id), title, npcs, currency, general, stock)
        )
    row_html = "\n".join(rows)
    return (
        '<div class="equip-table-tools" data-equipment-tools="shop-directory">\n'
        '  <label for="shop-filter-directory">Filter shops</label>\n'
        '  <input type="search" id="shop-filter-directory" '
        'data-equipment-filter="shop-directory" '
        'placeholder="Search by shop, NPC, currency or stock item" '
        'autocomplete="off">\n'
        '  <span class="equip-table-count" data-equipment-count="shop-directory" '
        'aria-live="polite">Showing all %d shops.</span>\n'
        '</div>\n'
        '<div class="table-scroll equip-table-scroll" tabindex="0" role="region" '
        'aria-label="All %d shops in shops.json, with NPCs, currency, general store flag and stock.">\n'
        '<table class="wiki-table equipment-table" id="shop-table-directory" '
        'data-equipment-table="shop-directory" data-equipment-noun="shops">\n'
        '<caption>All %d shops in <code>shops.json</code>, with their NPCs, '
        'currency, general store flag and stock.</caption>\n'
        '<thead><tr>\n'
        '<th scope="col" class="num">ID</th>\n'
        '<th scope="col">Shop</th>\n'
        '<th scope="col">NPCs</th>\n'
        '<th scope="col">Currency</th>\n'
        '<th scope="col">General store</th>\n'
        '<th scope="col">Stock</th>\n'
        '</tr></thead><tbody>\n'
        '%s\n'
        '</tbody></table>\n'
        '</div>\n'
        '<p class="table-note">Generated from '
        '<code>2009scape-master/Server/data/configs/shops.json</code>, '
        '<code>item_configs.json</code>, <code>npc_configs.json</code> and the '
        'server cache NPC definitions on %s. The filter searches shop titles, '
        'NPC names and IDs, currencies, general store flags and stock items. '
        'Stock shows the normal amount and restock rate in game ticks.</p>'
        % (len(shops), len(shops), len(shops), row_html, DATE_LABEL)
    )


# ---------------------------------------------------------------------------
# Spawns
# ---------------------------------------------------------------------------

def parse_spawn_points(loc_data):
    points = []
    for segment in str(loc_data or "").split("-"):
        segment = segment.strip()
        if not segment:
            continue
        if segment.startswith("{") and segment.endswith("}"):
            segment = segment[1:-1]
        points.append([part.strip() for part in segment.split(",")])
    return points


def build_spawn_top(spawns, npc_cache, categories):
    points_by_id = defaultdict(int)
    for row in spawns:
        points = len(parse_spawn_points(row.get("loc_data", "")))
        if points:
            points_by_id[str(row.get("npc_id", "")).strip()] += points

    fightable = [
        npc_id for npc_id, rec in npc_cache.items() if is_fightable(rec)
    ]
    by_name = defaultdict(lambda: {"ids": [], "levels": [], "points": 0})
    for npc_id in sorted(fightable, key=lambda x: int(x)):
        rec = npc_cache[npc_id]
        entry = by_name[rec["name"]]
        entry["ids"].append(int(npc_id))
        entry["levels"].append(rec["level"])
        entry["points"] += points_by_id.get(npc_id, 0)

    ranked = sorted(
        ((name, info) for name, info in by_name.items() if info["points"] > 0),
        key=lambda pair: (-pair[1]["points"], pair[0].lower()),
    )
    rows = []
    for name, info in ranked[:25]:
        levels = info["levels"]
        if min(levels) == max(levels):
            level_text = str(min(levels))
        else:
            level_text = "%d\u2013%d" % (min(levels), max(levels))
        category = categories.get(name, "Other")
        rows.append(
            '<tr><th scope="row" class="equip-item-col">%s</th>'
            '<td>%s</td><td class="num">%s</td>'
            '<td class="num">%s</td><td class="num">%d</td></tr>'
            % (esc(name), esc(category), level_text,
               f"{info['points']:,}", len(info["ids"]))
        )
    row_html = "\n".join(rows)
    return (
        '<div class="table-scroll">\n'
        '<table class="wiki-table equipment-table bestiary-table monster-table" '
        'id="bestiary-table-spawn-top" data-equipment-table="spawn-top" '
        'data-equipment-noun="monsters">\n'
        '<caption>The 25 fightable monster names with the most static spawn points '
        'in <code>npc_spawns.json</code>.</caption>\n'
        '<thead><tr>\n'
        '<th scope="col">Monster</th>\n'
        '<th scope="col">Category</th>\n'
        '<th scope="col" class="num">Combat level</th>\n'
        '<th scope="col" class="num">Spawn points</th>\n'
        '<th scope="col" class="num">Variants</th>\n'
        '</tr></thead><tbody>\n'
        '%s\n'
        '</tbody></table></div>\n'
        '<p class="table-note">Spawn points are counted from each dash-separated '
        'location segment in <code>loc_data</code> for every variant ID. Variants '
        'and combat level cover every fightable variant with that name in the '
        'server cache; categories follow the Bestiary browse groups. Static spawn '
        'rows do not include scripted or instanced encounters. Generated from '
        '<code>npc_spawns.json</code> and the server cache NPC definitions on %s.</p>'
        % (row_html, DATE_LABEL)
    )


def build_spawn_respawn(npc_cache, npc_configs):
    configured = []
    for npc_id, rec in npc_cache.items():
        if not is_fightable(rec):
            continue
        cfg = npc_configs.get(npc_id) or {}
        delay = cfg.get("respawn_delay")
        if delay in (None, ""):
            continue
        try:
            delay = int(str(delay))
        except ValueError:
            continue
        configured.append((delay, rec["name"], int(npc_id), rec["level"]))

    shortest = sorted(
        configured, key=lambda row: (row[0], row[1].lower(), row[2])
    )[:10]
    longest = sorted(
        configured, key=lambda row: (-row[0], row[1].lower(), row[2])
    )[:10]
    rows = []
    for label, group in (("Shortest", shortest), ("Longest", longest)):
        for delay, name, npc_id, level in group:
            rows.append(
                '<tr><th scope="row" class="equip-item-col">%s</th>'
                '<td class="equip-item-col">%s</td>'
                '<td class="num">%d</td><td class="num">%d</td>'
                '<td class="num">%d</td></tr>'
                % (label, esc(name), npc_id, level, delay)
            )
    row_html = "\n".join(rows)
    total = len(shortest) + len(longest)
    return (
        '<div class="equip-table-tools" data-equipment-tools="respawn-extremes">\n'
        '  <label for="bestiary-filter-respawn-extremes">Filter respawn delays</label>\n'
        '  <input type="search" id="bestiary-filter-respawn-extremes" '
        'data-equipment-filter="respawn-extremes" '
        'placeholder="Search by monster or delay" autocomplete="off">\n'
        '  <span class="equip-table-count" data-equipment-count="respawn-extremes" '
        'aria-live="polite">Showing all %d definitions.</span>\n'
        '</div>\n'
        '<div class="table-scroll equip-table-scroll" tabindex="0" role="region" '
        'aria-label="Fightable variants with configured &lt;code&gt;respawn_delay&lt;/code&gt; '
        'values: the ten shortest and ten longest delays in game ticks.">\n'
        '<table class="wiki-table equipment-table bestiary-table compact-table" '
        'id="bestiary-table-respawn-extremes" data-equipment-table="respawn-extremes" '
        'data-equipment-noun="definitions">\n'
        '<caption>Fightable variants with configured <code>respawn_delay</code> '
        'values: the ten shortest and ten longest delays in game ticks.</caption>\n'
        '<thead><tr>\n'
        '<th scope="col">Group</th>\n'
        '<th scope="col">Monster</th>\n'
        '<th scope="col" class="num">NPC ID</th>\n'
        '<th scope="col" class="num">Level</th>\n'
        '<th scope="col" class="num">Respawn delay (ticks)</th>\n'
        '</tr></thead><tbody>\n'
        '%s\n'
        '</tbody></table></div>\n'
        '<p class="table-note">A definition without <code>respawn_delay</code> '
        'uses 17 ticks from <code>NPC.java</code>. The table only shows '
        'definitions that configure a value. Generated from '
        '<code>npc_configs.json</code> and the server cache NPC definitions on %s.</p>'
        % (total, row_html, DATE_LABEL)
    )


# ---------------------------------------------------------------------------
# Drop tables
# ---------------------------------------------------------------------------

def monster_names_for_table(table, npc_cache):
    ids = [part.strip() for part in str(table.get("ids", "")).split(",") if part.strip()]
    names = []
    known = set()
    for npc_id in ids:
        rec = npc_cache.get(npc_id)
        if rec and rec.get("name"):
            name = rec["name"]
            if name not in known:
                known.add(name)
                names.append(name)
        else:
            name = "NPC %s" % npc_id
            if name not in known:
                known.add(name)
                names.append(name)
    return sorted(names)


def monster_label(names):
    if not names:
        return "Unknown"
    shown = ", ".join(esc(name) for name in names[:4])
    if len(names) > 4:
        return shown + " <small>and %d more</small>" % (len(names) - 4)
    return shown


def build_icon_fallbacks(items):
    """Find an existing icon for a duplicate item name (e.g. noted IDs)."""
    fallbacks = {}
    for item_id in sorted(items, key=lambda value: int(value)):
        name = (items.get(item_id) or {}).get("name")
        if not name or name in fallbacks:
            continue
        if (ICON_DIR / (item_id + ".png")).exists():
            fallbacks[name] = item_id
    return fallbacks


def drop_cell_for_id(item_id, items, icon_fallbacks):
    if item_id in SPECIAL_BY_ID:
        _sid, label, icon_id, _effect, _note = SPECIAL_BY_ID[item_id]
    else:
        label = (items.get(item_id) or {}).get("name") or ("Item %s" % item_id)
        icon_id = item_id
        if not (ICON_DIR / (icon_id + ".png")).exists():
            icon_id = icon_fallbacks.get(label)
    if icon_id and (ICON_DIR / (icon_id + ".png")).exists():
        return (
            '<img class="item-icon" src="assets/item-icons/%s.png" alt="" '
            'width="38" height="34" loading="lazy">%s'
            % (esc(icon_id), esc(label))
        )
    return esc(label)


def quantity_text(entry):
    minimum = str(entry.get("minAmount", 1))
    maximum = str(entry.get("maxAmount", minimum))
    if minimum == maximum:
        return minimum
    return "%s\u2013%s" % (minimum, maximum)


def drop_chance_text(section, weight, total):
    if section == "default":
        return "Always"
    if weight <= 0 or total <= 0:
        return "0%"
    pct = weight / total * 100
    return "%s (1 in %s)" % (fmt_pct(pct), fmt_inv(100 / pct))


def build_drop_tables(drop_tables, items, npc_cache):
    rows = []
    special_entries = defaultdict(int)
    special_tables = defaultdict(int)
    icon_fallbacks = build_icon_fallbacks(items)

    for table_index, table in enumerate(drop_tables):
        names = monster_names_for_table(table, npc_cache)
        primary = names[0].lower() if names else "unknown"
        label = monster_label(names)
        used_specials = set()
        for section_index, (section, section_name) in enumerate(SECTIONS):
            entries = drop_entries(table.get(section))
            weights = [float(entry.get("weight", 0) or 0) for entry in entries]
            total = sum(weights)
            for entry_index, entry in enumerate(entries):
                item_id = str(entry.get("id", "")).strip()
                weight = weights[entry_index]
                drop_cell = drop_cell_for_id(item_id, items, icon_fallbacks)
                drop_plain = strip_tags(drop_cell)
                if item_id in SPECIAL_BY_ID:
                    special_entries[item_id] += 1
                    used_specials.add(item_id)
                    note = SPECIAL_BY_ID[item_id][4]
                elif section == "default":
                    note = "Always dropped"
                else:
                    note = ""
                chance = drop_chance_text(section, weight, total)
                sort_key = (
                    primary,
                    section_index,
                    -weight,
                    table_index,
                    drop_plain.lower(),
                    entry_index,
                )
                row = (
                    '<tr><th scope="row" class="equip-item-col">%s</th>'
                    '<td>%s</td><td class="num">%s</td>'
                    '<td>%s</td><td>%s</td><td>%s</td></tr>'
                    % (label, drop_cell, esc(quantity_text(entry)),
                       chance, section_name, esc(note))
                )
                rows.append((sort_key, row))
        for item_id in used_specials:
            special_tables[item_id] += 1

    rows.sort(key=lambda pair: pair[0])
    row_html = "\n".join(row for _key, row in rows)
    stats = {
        "rows": len(rows),
        "tables": len(drop_tables),
        "special_entries": special_entries,
        "special_tables": special_tables,
    }
    return stats, row_html


def build_drop_special_slots(stats):
    rows = []
    for item_id, label, _icon, effect, _note in SPECIAL_SLOTS:
        rows.append(
            '<tr><th scope="row">%s</th><td class="num">%s</td>'
            '<td class="num">%s</td><td class="num">%s</td><td>%s</td></tr>'
            % (esc(label), item_id,
               f"{stats['special_entries'][item_id]:,}",
               f"{stats['special_tables'][item_id]:,}",
               esc(effect))
        )
    return (
        '<div class="table-scroll">\n'
        '    <table class="wiki-table compact-table">\n'
        '      <caption>Special item IDs used in <code>drop_tables.json</code>, '
        'with entry counts and the number of tables that use each slot.</caption>\n'
        '      <thead>\n'
        '        <tr>\n'
        '          <th scope="col">Special slot</th>\n'
        '          <th scope="col" class="num">Item ID</th>\n'
        '          <th scope="col" class="num">Entries</th>\n'
        '          <th scope="col" class="num">Tables</th>\n'
        '          <th scope="col">Effect</th>\n'
        '        </tr>\n'
        '      </thead>\n'
        '      <tbody>\n'
        '%s\n'
        '      </tbody>\n'
        '    </table>\n'
        '  </div>\n'
        '  <p class="table-note">Special slots are resolved in '
        '<code>WeightBasedTable.convertWeightedItems</code> and its subclasses. '
        'Item ID 0 is skipped during conversion. The shared sub-tables are not '
        'expanded in this lookup; the chance shown is the chance to hit the slot, '
        'not the chance of any particular item inside the sub-table. Generated '
        'from <code>drop_tables.json</code> on %s.</p>'
        % ("\n".join("        " + row for row in rows), DATE_LABEL)
    )


def build_drop_lookup(stats, row_html):
    total_rows = f"{stats['rows']:,}"
    return (
        '<div class="equip-table-tools" data-equipment-tools="drop-lookup">\n'
        '  <label for="bestiary-filter-drop-lookup">Filter drop entries</label>\n'
        '  <input type="search" id="bestiary-filter-drop-lookup" '
        'data-equipment-filter="drop-lookup" '
        'placeholder="Search by monster, item, section or note" autocomplete="off">\n'
        '  <span class="equip-table-count" data-equipment-count="drop-lookup" '
        'aria-live="polite">Showing all %s drop entries.</span>\n'
        '</div>\n'
        '<div class="table-scroll equip-table-scroll" tabindex="0" role="region" '
        'aria-label="All %s drop table entries in &lt;code&gt;drop_tables.json&lt;/code&gt;, '
        'with computed chances from raw section weights.">\n'
        '<table class="wiki-table equipment-table bestiary-table drop-table" '
        'id="bestiary-table-drop-lookup" data-equipment-table="drop-lookup" '
        'data-equipment-noun="drop entries">\n'
        '<caption>All %s drop table entries in <code>drop_tables.json</code>, '
        'with computed chances from raw section weights.</caption>\n'
        '<thead><tr>\n'
        '<th scope="col">Monster(s)</th>\n'
        '<th scope="col">Drop</th>\n'
        '<th scope="col" class="num">Quantity</th>\n'
        '<th scope="col">Chance</th>\n'
        '<th scope="col">Section</th>\n'
        '<th scope="col">Notes</th>\n'
        '</tr></thead><tbody>\n'
        '%s\n'
        '</tbody></table>\n'
        '</div>\n'
        '<p class="table-note">Chance is weight divided by the total weight of the '
        'same section. Guaranteed entries always drop. Main, charm and tertiary '
        'sections each roll once per kill. A table can cover several NPC IDs; the '
        'Monster(s) cell lists up to four unique names. Special slots such as clue '
        'scrolls and shared drop tables are labelled by their effect. Generated '
        'from <code>2009scape-master/Server/data/configs/drop_tables.json</code>, '
        '<code>item_configs.json</code> and the server cache NPC definitions on %s.</p>'
        % (total_rows, total_rows, total_rows, row_html, DATE_LABEL)
    )


# ---------------------------------------------------------------------------
# Page updates
# ---------------------------------------------------------------------------

def set_page_dates(text):
    text = re.sub(
        r"(?m)^(modified:\s*)\d{4}-\d{2}-\d{2}\s*$",
        lambda match: match.group(1) + DATE,
        text,
        count=1,
    )
    text = re.sub(
        r'Last modified <time datetime="\d{4}-\d{2}-\d{2}">[^<]+</time>',
        'Last modified <time datetime="%s">%s</time>' % (DATE, DATE_LABEL),
        text,
        count=1,
    )
    return text


def marker_block(name, content):
    return (
        "<!-- BEGIN GENERATED %s -->\n%s\n<!-- END GENERATED %s -->"
        % (name, content.rstrip("\n"), name)
    )


def marker_pattern(name):
    return re.compile(
        r"<!-- BEGIN GENERATED %s -->.*?<!-- END GENERATED %s -->" % (re.escape(name), re.escape(name)),
        re.S,
    )


def replace_marker(text, name, content, filename):
    pattern = marker_pattern(name)
    if not pattern.search(text):
        raise TableError(
            "%s is missing markers for generated block %r" % (filename, name)
        )
    return pattern.sub(lambda _match: marker_block(name, content), text, count=1)


def build_blocks():
    shops = read_json("shops.json")
    npc_spawns = read_json("npc_spawns.json")
    npc_configs_list = read_json("npc_configs.json")
    items_list = read_json("item_configs.json")
    drop_tables = read_json("drop_tables.json")

    npc_configs = {
        str(row.get("id", "")).strip(): row for row in npc_configs_list
    }
    items = {str(row.get("id", "")).strip(): row for row in items_list}
    npc_cache = parse_npc_cache(NPC_DUMP)
    categories = load_bestiary_categories()

    drop_stats, drop_rows = build_drop_tables(drop_tables, items, npc_cache)
    blocks = {
        "shops.html": {
            "shop-directory": build_shops(
                shops, items, npc_configs, npc_cache),
        },
        "spawns.html": {
            "spawn-top": build_spawn_top(npc_spawns, npc_cache, categories),
            "spawn-respawn": build_spawn_respawn(npc_cache, npc_configs),
        },
        "drop-tables.html": {
            "drop-special-slots": build_drop_special_slots(drop_stats),
            "drop-lookup": build_drop_lookup(drop_stats, drop_rows),
        },
    }
    summary = {
        "shops": len(shops),
        "drop_tables": drop_stats["tables"],
        "drop_rows": drop_stats["rows"],
        "spawn_rows": len(npc_spawns),
        "spawn_top": 25,
        "spawn_respawn": 20,
    }
    return blocks, summary


def main(argv):
    check_only = "--check" in argv
    unknown = [arg for arg in argv if arg != "--check"]
    if unknown:
        print("Usage: python3 tools/gen_tables.py [--check]")
        return 2

    try:
        blocks_by_page, summary = build_blocks()
    except (OSError, ValueError, TableError) as exc:
        print("gen_tables: FAILED: %s" % exc)
        return 1

    missing = []
    stale = []
    changed = []
    for filename, blocks in blocks_by_page.items():
        path = CONTENT_DIR / filename
        if not path.exists():
            print("gen_tables: missing content page: %s" % path)
            return 1
        original = path.read_text(encoding="utf-8")
        try:
            updated = set_page_dates(original)
            for name, content in blocks.items():
                updated = replace_marker(updated, name, content, filename)
        except TableError as exc:
            missing.append(str(exc))
            continue

        if check_only:
            date_changed = set_page_dates(original) != original
            block_changes = []
            for name, content in blocks.items():
                match = marker_pattern(name).search(original)
                if not match or match.group(0) != marker_block(name, content):
                    block_changes.append(name)
            if date_changed or block_changes:
                details = []
                if date_changed:
                    details.append("modified date")
                if block_changes:
                    details.append("blocks: " + ", ".join(block_changes))
                stale.append("%s (%s)" % (filename, "; ".join(details)))
        else:
            if updated != original:
                path.write_text(updated, encoding="utf-8", newline="\n")
                changed.append(filename)

    if check_only:
        problems = missing + stale
        if problems:
            print("gen_tables: content pages are stale:")
            for problem in problems:
                print("  - " + problem)
            print("Run: python3 tools/gen_tables.py")
            return 1
        print(
            "gen_tables: current (shops: %(shops)d, drop tables: %(drop_tables)d, "
            "drop rows: %(drop_rows)d, spawn rows: %(spawn_rows)d)." % summary
        )
        return 0

    if missing:
        for problem in missing:
            print("gen_tables: ERROR: " + problem)
        return 1
    print(
        "gen_tables: updated %d page(s); shops: %d, drop tables: %d, "
        "drop rows: %d, spawn rows: %d."
        % (len(changed), summary["shops"], summary["drop_tables"],
           summary["drop_rows"], summary["spawn_rows"])
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
