#!/usr/bin/env python3
"""Checks that every registered plugin is written down in docs/PLUGINS.md.

`LitePluginManager` is the list of what exists; `docs/PLUGINS.md` is the list of
what the docs claim exists. Step 176 found four plugins registered and missing
from the document, which nothing would have caught, so this compares the two.

Run from the repo root:  python3 tools/check_plugins.py

It parses the `new <Name>Plugin(` calls out of the manager, reads each plugin
class's `@PluginDescriptor(name = "...")`, and requires each name to appear in the
document. `--plugins-md PATH` points it at another copy, which is how the check
itself is tested: point it at a file with a row removed and it must exit non-zero.

Exit status: 0 when the document covers every plugin, 1 when one is missing.
"""

import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MANAGER = os.path.join(ROOT, "shell", "src", "main", "java", "net", "runelite", "client",
                       "plugins", "lite", "LitePluginManager.java")
PLUGIN_DIRS = os.path.join(ROOT, "shell", "src", "main", "java", "net", "runelite", "client",
                           "plugins", "*", "*Plugin.java")
DOC = os.path.join(ROOT, "docs", "PLUGINS.md")


def registered_classes():
    """Every plugin the manager constructs."""
    source = open(MANAGER, encoding="utf-8").read()
    classes = set()
    for match in re.finditer(r"new\s+([A-Za-z0-9_.]*Plugin)\s*\(", source):
        classes.add(match.group(1).split(".")[-1])
    return classes


def display_names():
    """Class name -> the name its @PluginDescriptor shows in the panel."""
    names = {}
    for path in glob.glob(PLUGIN_DIRS):
        source = open(path, encoding="utf-8").read()
        descriptor = re.search(r"@PluginDescriptor\((.{0,600}?)\)\s*public", source, re.S)
        if not descriptor:
            continue
        name = re.search(r'name\s*=\s*"([^"]+)"', descriptor.group(1))
        cls = re.search(r"class\s+([A-Za-z0-9_]+)", source)
        if name and cls:
            names[cls.group(1)] = name.group(1)
    return names


def main(argv):
    doc_path = DOC
    if "--plugins-md" in argv:
        doc_path = argv[argv.index("--plugins-md") + 1]

    classes = registered_classes()
    names = display_names()
    document = open(doc_path, encoding="utf-8").read().lower()

    unregistered = sorted(cls for cls in names if cls not in classes)
    missing = sorted(names[cls] for cls in classes if cls in names and names[cls].lower() not in document)
    unknown = sorted(cls for cls in classes if cls not in names)

    print("check_plugins: " + str(len(classes)) + " registered plugins, "
          + str(len(names)) + " with a descriptor, documenting " + doc_path)
    if unknown:
        print("check_plugins: registered but no @PluginDescriptor found: " + ", ".join(unknown))
    if unregistered:
        # Not an error: a plugin file that exists and is not registered is normal
        # while it is being written, and the manager is the source of truth.
        print("check_plugins: present in the tree but not registered: " + ", ".join(unregistered))
    if missing:
        print("check_plugins: MISSING from the docs: " + ", ".join(missing))
        return 1
    print("check_plugins: every registered plugin is documented")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
