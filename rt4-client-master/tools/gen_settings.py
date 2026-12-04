#!/usr/bin/env python3
"""Writes docs/SETTINGS.md from the plugin config interfaces.

Every settable option in 9Lite is a `@ConfigItem` in a `@ConfigGroup` interface
under shell/src/main/java/net/runelite/client/plugins. This reads those files so
the settings reference cannot drift from the code, the way the docs did before
step 97: README listed three groups while the tree had thirty.

Run from the repo root:  python3 tools/gen_settings.py

The output is deliberately plain: one table per config group, in group order,
with the option name as the panel shows it, its key in the config file, and its
default. `--check` re-generates into memory and exits non-zero when the file on
disk differs, which is how the docs test proves it is current.
"""

import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PLUGINS = os.path.join(ROOT, "shell", "src", "main", "java", "net", "runelite", "client", "plugins")
OUTPUT = os.path.join(ROOT, "docs", "SETTINGS.md")

# Groups whose name in the panel is not simply the capitalised key.
TITLES = {
    "antiDrag": "Anti Drag",
    "chatfilter": "Chat Filter",
    "chatnotifications": "Chat Notifications",
    "cluescrolls": "Clue Scrolls",
    "combatlevel": "Combat Level",
    "customcursor": "Custom Cursor",
    "entityhider": "Entity Hider",
    "groundMarker": "Ground Markers",
    "grounditems": "Ground Items",
    "idlenotifier": "Idle Notifier",
    "interacthighlight": "Interact Highlight",
    "itemcharges": "Item Charges",
    "keyremapping": "Key Remapping",
    "logouttimer": "Logout Timer",
    "loottracker": "Loot Tracker",
    "menuentryswapper": "Menu Entry Swapper",
    "npcindicators": "NPC Indicators",
    "playerindicators": "Player Indicators",
    "questlist": "Quest List",
    "regenmeter": "Regeneration Meter",
    "statusbars": "Status Bars",
    "tileindicators": "Tile Indicators",
    "xptracker": "XP Tracker",
}

CONFIG_DIR = os.path.join(ROOT, "shell", "src", "main", "java", "net", "runelite", "client", "config")

# Interfaces the panel draws that are not plugin configs, so the walk below misses
# them: (path, group key, panel title).
EXTRA = [
    (os.path.join(CONFIG_DIR, "RuneLiteConfig.java"), "runelite", "Configuration"),
]

# A paragraph after a group's heading, for what a table of keys cannot say.
GROUP_NOTES = {
    "runelite": """The shell's own settings, shown under **Configuration** in the sidebar: the vendored
RuneLite window and UI options (window size, containment, font, tooltips, notifications). This build
reads 14 of these 34; the other 20 carry `hidden = true` because nothing consumes them, so the panel
does not draw them and they are marked below - `docs/PROGRESS.md` steps 283 and 284 have the audit.""",
    "graphics": """**Scene size** is charged against the heap: the option holds the value to 13-63 and the
client estimates the size's cost (1.4 GB plus about 23 KB a tile) and refuses a size that would want
more than 60% of the JVM's maximum heap, printing e.g. `GPU: scene 63 chunks needs about 7.4 GB, this
heap allows about 1.9 GB -> 17 chunks`. The default 17 is exempt; the stored setting is left alone, so
the gate is re-evaluated on each launch (`docs/PROGRESS.md` step 280).""",
}

CONFIG_ITEM_HEAD = "@ConfigItem("
# Anything may sit between the annotation and the method: RuneLite's configs put
# @Range/@Units there, and they are written across several lines, which the older
# one-line-per-annotation skip could not get past - it dropped Border width and Fill
# opacity from Ground Markers until step 285. `annotations()` hands over only the text
# up to the next @ConfigItem, so this cannot borrow the following option's default.
CONFIG_ITEM_DEFAULT = re.compile(
    r"[\s\S]*?\bdefault\s+[\w.<>\[\]]+\s+(\w+)\(\)\s*\{\s*return\s+([^;]+);",
    re.S)


def annotations(source):
    """Yields (annotation body, text after the annotation) for each @ConfigItem.

    The body is closed by parenthesis counting rather than a lazy regex: RuneLite's
    configs contain `set...` items whose annotation is followed by a method
    declaration and a semicolon, and a lazy match runs straight through them.
    """
    start = 0
    while True:
        at = source.find(CONFIG_ITEM_HEAD, start)
        if at < 0:
            return
        depth = 0
        index = at + len(CONFIG_ITEM_HEAD) - 1
        while index < len(source):
            if source[index] == "(":
                depth += 1
            elif source[index] == ")":
                depth -= 1
                if depth == 0:
                    break
            index += 1
        nxt = source.find(CONFIG_ITEM_HEAD, index + 1)
        yield (source[at + len(CONFIG_ITEM_HEAD):index],
               source[index + 1:nxt if nxt >= 0 else len(source)])
        start = index + 1
# The group name is a literal, a field, or a qualified field: RuneLite's own configs
# use all three (`@ConfigGroup(GroundMarkerConfig.GROUND_MARKER_CONFIG_GROUP)`), and
# requiring the field to be called GROUP dropped a whole group from this file until
# step 285.
CONFIG_GROUP = re.compile(r'@ConfigGroup\(\s*(?:"([^"]+)"|(?:\w+\.)?(\w+))\s*\)')
STRING_CONSTANT = re.compile(r'String\s+(\w+)\s*=\s*"([^"]+)"')


def group_of(source):
    """The @ConfigGroup name, resolving a constant reference inside the same file."""
    match = CONFIG_GROUP.search(source)
    if not match:
        return None
    if match.group(1):
        return match.group(1)
    wanted = match.group(2)
    for name, value in STRING_CONSTANT.findall(source):
        if name == wanted:
            return value
    return None


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def default_text(expression):
    """Makes a Java default readable without pretending to be Java."""
    text = " ".join(expression.split())
    named = re.match(r"Color\.([A-Z_]+)$", text)
    if named:
        return named.group(1).replace("_", " ").lower()
    if text.startswith("Color.decode("):
        return text[len('Color.decode("'):-2].strip('"')
    if text.startswith("new Color("):
        return "rgba" + text[len("new Color"):].rstrip(")")
    match = re.match(r"new ModifierlessKeybind\(KeyEvent\.VK_(\w+), (InputEvent\.\w+|0)\)$", text)
    if match:
        key, mask = match.group(1), match.group(2)
        if mask == "0":
            return key
        return key + " with " + mask.split("_")[0].title()
    # Enum constants whose names are the stored keys are left as written
    # (MSAA_4, not "Msaa 4"): the value in 9lite-config.json is the constant.
    for prefix in ("AntiAliasingMode.",):
        if text.startswith(prefix):
            return text[len(prefix):]
    if re.match(r"OSType\.getOSType\(\) == OSType\.\w+$", text):
        return text.rsplit(".", 1)[1] + " only"
    if text.startswith("Constants.GAME_"):
        return text[len("Constants.GAME_"):].replace("_", " ").title()
    for prefix in ("Keybind.", "Lootbeam.Style.", "HighlightTier.", "OwnershipFilterMode.",
                   "PriceDisplayMode.", "ItemHighlightMode.", "MenuHighlightMode.",
                   "DespawnTimerMode.", "ValueCalculationMode.", "DisplayBoosts.",
                   "DisplayChangeMode.", "XpPanelLabel.", "XpProgressBarLabel.",
                   "CustomCursor.", "MenuHighlightStyle.", "RequestFocusType.",
                   "NotificationSound.", "FlashNotification.", "FontType.", "WarningOnExit.",
                   "ExpandResizeType.", "ContainableFrame.Mode."):
        if text.startswith(prefix):
            return text[len(prefix):].replace("_", " ").title()
    if text in ("true", "false"):
        return text
    return text.rstrip("dDlLfF") if re.match(r"^-?[\d.]+[dDlLfF]$", text) else text


def collect():
    groups = {}
    for folder, _, files in os.walk(PLUGINS):
        for name in sorted(files):
            if not name.endswith("Config.java"):
                continue
            path = os.path.join(folder, name)
            source = read(path)
            key = group_of(source)
            if not key:
                continue
            options = groups.setdefault(key, {})
            for body, rest in annotations(source):
                item = CONFIG_ITEM_DEFAULT.match(rest)
                if not item:
                    continue
                method, value = item.group(1), item.group(2)
                key_name = re.search(r'keyName\s*=\s*"([^"]*)"', body)
                label = re.search(r'name\s*=\s*"([^"]*)"', body)
                position = re.search(r"position\s*=\s*(-?\d+)", body)
                name = label.group(1).strip() if label else ""
                if not name:
                    # A few list options in RuneLite's own configs carry an empty
                    # name because the panel renders its own heading; spell the
                    # method out so the row still says what it is.
                    name = re.sub(r"(?<!^)(?=[A-Z])", " ", method).capitalize()
                # A few interfaces declare two optionals of the same name for
                # different types; the key is what tells them apart.
                option_key = key_name.group(1) if key_name else method
                order = int(position.group(1)) if position else 10_000
                hidden = bool(re.search(r"hidden\s*=\s*true", body))
                options[(order, option_key)] = (name, option_key, default_text(value), hidden)
    for path, forced, _ in EXTRA:
        if not os.path.exists(path):
            continue
        options = groups.setdefault(forced, {})
        source = read(path)
        for body, rest in annotations(source):
            item = CONFIG_ITEM_DEFAULT.match(rest)
            if not item:
                continue
            method, value = item.group(1), item.group(2)
            key_name = re.search(r'keyName\s*=\s*"([^"]*)"', body)
            label = re.search(r'name\s*=\s*"([^"]*)"', body)
            position = re.search(r"position\s*=\s*(-?\d+)", body)
            name = label.group(1).strip() if label else ""
            if not name:
                name = re.sub(r"(?<!^)(?=[A-Z])", " ", method).capitalize()
            option_key = key_name.group(1) if key_name else method
            order = int(position.group(1)) if position else 10_000
            hidden = bool(re.search(r"hidden\s*=\s*true", body))
            options[(order, option_key)] = (name, option_key, default_text(value), hidden)
    return groups


def render(groups):
    lines = [
        "# 9Lite settings",
        "",
        "Every option below is a `@ConfigItem` in a plugin's `@ConfigGroup` interface, so",
        "this file is the same list the Configuration panel shows, grouped the same way.",
        "It is generated by `tools/gen_settings.py`; run that rather than editing it, and",
        "`python3 tools/gen_settings.py --check` fails when the file is out of date.",
        "",
        "The Graphics group is the GPU plugin: `docs/GPU.md` says what each option does,",
        "when it takes effect, and what the stats readout and the log lines report.",
        "",
        "Settings live in the config file the client keeps next to `config.json`",
        "(`9lite-config.json`, group by group). Deleting a group resets it to the",
        "defaults printed here.",
        "",
    ]
    total = 0
    for group in sorted(groups):
        rows = [groups[group][k] for k in sorted(groups[group])]
        if not rows:
            continue
        total += len(rows)
        title = TITLES.get(group, group.replace("_", " ").title())
        for _, forced, extra_title in EXTRA:
            if forced == group:
                title = extra_title
        lines.append(f"## {title} (`{group}`)")
        lines.append("")
        if group in GROUP_NOTES:
            lines.append(GROUP_NOTES[group])
            lines.append("")
        lines.append("| Setting | Key | Default |")
        lines.append("|---|---|---|")
        for name, option_key, value, hidden in rows:
            marker = " (hidden: not implemented)" if hidden else ""
            lines.append(f"| {name} | `{option_key}` | {value or '(empty)'}{marker} |")
        lines.append("")
    lines.append(f"_{total} settings in {len([g for g in groups if groups[g]])} groups._")
    lines.append("")
    return "\n".join(lines)


def main(argv):
    groups = collect()
    text = render(groups)
    if "--check" in argv:
        current = read(OUTPUT) if os.path.exists(OUTPUT) else ""
        if current != text:
            print("docs/SETTINGS.md is out of date; run python3 tools/gen_settings.py")
            return 1
        print("docs/SETTINGS.md is current")
        return 0
    with open(OUTPUT, "w", encoding="utf-8") as handle:
        handle.write(text)
    settings = sum(len(v) for v in groups.values())
    print("wrote %d settings in %d groups to %s"
          % (settings, len([g for g in groups if groups[g]]), os.path.relpath(OUTPUT, ROOT)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
