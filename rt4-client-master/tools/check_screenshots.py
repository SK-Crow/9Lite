#!/usr/bin/env python3
"""Every screenshot the documentation points at must be a file in docs/screenshots.

PROGRESS.md is included: each numbered step names the pictures that back its claims, and a
step that names a picture it never saved is exactly the mistake worth catching. The one
entry in EXCEPTIONS is a reference that is known to dangle and that history must not be
rewritten to remove (it is explained in the step that added this check).

Usage: python3 tools/check_screenshots.py   (exit 0 when every reference resolves)
"""
import os
import re
import sys

DOCS = "docs"
SHOTS = os.path.join(DOCS, "screenshots")
# Either "docs/screenshots/name.png" or a bare "screenshots/name.png". A longer path - the
# client writes its own screenshots into the user's data dir - is not a docs asset.
PATTERN = re.compile(r"screenshots/([A-Za-z0-9_.\-]+\.png)")

# Step 298: PROGRESS.md line 13566 names this file, which never existed in the repository
# (it was meant to show a missing right-click entry); git shows no deletion of it.
EXCEPTIONS = {
    "inventory-tags-menu-missing.png",
}

referenced = {}
for name in sorted(os.listdir(DOCS)):
    if not name.endswith(".md"):
        continue
    with open(os.path.join(DOCS, name), encoding="utf-8", errors="replace") as handle:
        for line_no, line in enumerate(handle, 1):
            for match in PATTERN.finditer(line):
                before = line[:match.start()]
                # "docs/screenshots/..." is a docs reference; anything else with a longer
                # path in front of it (~/.local/share/2009scape/screenshots/...) is not.
                if before.endswith("docs/") or (not before or before[-1] in " \t(`'[\"*"):
                    referenced.setdefault(match.group(1), []).append("%s:%d" % (name, line_no))

missing = {shot: where for shot, where in referenced.items()
           if shot not in EXCEPTIONS and not os.path.isfile(os.path.join(SHOTS, shot))}

if missing:
    for shot, where in sorted(missing.items()):
        print("check_screenshots: missing docs/screenshots/%s (named in %s)"
              % (shot, ", ".join(where[:3])))
    print("check_screenshots: %d referenced, %d missing" % (len(referenced), len(missing)))
    sys.exit(1)

print("check_screenshots: %d referenced, all present (%d known exception)"
      % (len(referenced), len(EXCEPTIONS)))
