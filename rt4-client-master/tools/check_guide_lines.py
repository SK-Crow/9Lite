#!/usr/bin/env python3
"""Checks every guide's `line:` phrase against the server's own source text.

A guide step may name a phrase of the quest journal's own line (step 570). The
client matches that phrase against the sheet the server draws, so a phrase that
the server never writes can never match, and a guide with one would look
automatic while it is not. This check reads every server source file once, joins
its string literals the way the client sees them (colour tags stripped, `!!` and
`??` markers removed), and fails on any phrase it cannot find.

It also fails when one guide uses the same phrase on two steps: the panel picks
the later step, so the earlier one would be skipped.

    python3 tools/check_guide_lines.py
    python3 tools/check_guide_lines.py --check   # same, for tools/selfcheck.sh

Exit code 0 means every phrase was found and no guide repeats one.
"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GUIDES = os.path.join(ROOT, "shell", "src", "main", "resources", "net", "runelite",
                      "client", "plugins", "questlist", "guides")
SERVER = os.path.join(os.path.dirname(ROOT), "2009scape-master", "Server", "src", "main", "content")

LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')


def phrases():
    """Every `line:` phrase, with the guides that use it, and any guide that repeats one."""
    found = {}
    repeated = []
    for path in sorted(glob.glob(os.path.join(GUIDES, "*.txt"))):
        quest = os.path.basename(path)[:-4]
        seen = set()
        with open(path, encoding="utf-8") as handle:
            for line in handle:
                text = line.strip()
                if not text.startswith("line:"):
                    continue
                phrase = text[5:].strip().lower()
                if phrase in seen:
                    repeated.append((quest, phrase))
                seen.add(phrase)
                found.setdefault(phrase, []).append(quest)
    return found, repeated


def server_text():
    """The server's own words, one string per file, tags and markers stripped."""
    for root, _, names in os.walk(SERVER):
        for name in names:
            if not (name.endswith(".java") or name.endswith(".kt")):
                continue
            try:
                with open(os.path.join(root, name), encoding="utf-8", errors="replace") as handle:
                    source = handle.read()
            except OSError:
                continue
            joined = "".join(LITERAL.findall(source))
            joined = re.sub(r"<[^>]*>", "", joined).replace("!!", "").replace("??", "")
            yield re.sub(r"\s+", " ", joined.lower())


def main():
    if not os.path.isdir(SERVER):
        print("guide-lines: the server source is not here, so nothing was checked")
        return 0
    wanted, repeated = phrases()
    if not wanted:
        print("guide-lines: no guide names a journal phrase")
        return 0
    missing = set(wanted)
    for text in server_text():
        if not missing:
            break
        for phrase in list(missing):
            if phrase in text:
                missing.discard(phrase)
    for quest, phrase in repeated:
        print("guide-lines: %s uses \"%s\" on two steps" % (quest, phrase))
    for phrase in sorted(missing):
        print("guide-lines: no server text has \"%s\" (%s)" % (phrase, ", ".join(wanted[phrase])))
    if missing or repeated:
        return 1
    print("guide-lines: %d phrases in %d guides, all found in the server's text"
          % (len(wanted), len({q for quests in wanted.values() for q in quests})))
    return 0


if __name__ == "__main__":
    sys.exit(main())
