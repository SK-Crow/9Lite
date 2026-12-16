#!/usr/bin/env python3
"""Check links, orphans, page structure and the generated search index.

Scans every *.html file in the wiki root dynamically and prints a grouped
report. Exits 1 when there is an ERROR, 0 when clean. Warnings do not fail.

Usage:
  python3 tools/check.py
"""

import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import index as wiki_index  # noqa: E402

ROOT = wiki_index.ROOT
ASSETS = wiki_index.ASSETS

ATTR_VALUE_RE = re.compile(
    r'(?:href|src)\s*=\s*(?:"([^"]*)"|\'([^\']*)\')', re.I
)
IMG_RE = re.compile(r"<img\b[^>]*>", re.I)
ALT_RE = re.compile(r"\balt\s*=", re.I)
ID_RE = re.compile(r'(?<![-\w])id\s*=\s*(?:"([^"]*)"|\'([^\']*)\')', re.I)
H1_RE = re.compile(r"<h1\b", re.I)
TITLE_RE = re.compile(r"<title\b[^>]*>(.*?)</title>", re.DOTALL | re.I)
SCRIPT_TAG_RE = re.compile(r"<script\b[^>]*>", re.I)
SIDEBAR_RE = re.compile(r'\bid\s*=\s*["\']sidebar["\']', re.I)
MAIN_RE = re.compile(r"<main\b", re.I)

ANCHOR_SKIP = {"", "top", "main-content", "search-wrap"}
PLACEHOLDER_TEXT = "coming with the full wiki"
MAX_EXAMPLES = 8

ERRORS = []
WARNINGS = []


def error(kind, message):
    ERRORS.append((kind, message))


def warning(kind, message):
    WARNINGS.append((kind, message))


def read_html_files():
    names = wiki_index.list_html_files()
    docs = {}
    for name in names:
        path = os.path.join(ROOT, name)
        with open(path, "r", encoding="utf-8", errors="replace") as handle:
            docs[name] = handle.read()
    return names, docs


def content_hrefs(document):
    """Yield (href_value) from href/src attributes across the whole page."""
    for double, single in ATTR_VALUE_RE.findall(document):
        yield double if double != "" or single == "" else single


def check_links(names, docs, ids_by_page):
    files = set(names)
    internal_count = 0
    for name in names:
        document = docs[name]
        for href in content_hrefs(document):
            value = href.strip()
            if not value:
                continue
            low = value.lower()
            if low.startswith(
                ("http://", "https://", "//", "mailto:", "javascript:", "data:", "tel:")
            ):
                continue
            if value.startswith("#"):
                anchor = value[1:]
                if anchor and anchor not in ANCHOR_SKIP and anchor not in ids_by_page[name]:
                    warning("anchor", "%s -> #%s (no such id)" % (name, anchor))
                continue
            path_part, _, anchor = value.partition("#")
            path_part = path_part.split("?", 1)[0]
            if not path_part.lower().endswith(".html"):
                continue
            internal_count += 1
            if path_part not in files:
                error("broken-link", "%s -> %s" % (name, path_part))
                continue
            if anchor and anchor not in ANCHOR_SKIP and anchor not in ids_by_page[path_part]:
                warning(
                    "anchor",
                    "%s -> %s#%s (no such id)" % (name, path_part, anchor),
                )
    return internal_count


def check_titles(names, docs):
    titles = {}
    for name in names:
        match = TITLE_RE.search(docs[name])
        title = wiki_index.clean_ws(
            wiki_index.html.unescape(wiki_index.TAG_RE.sub("", match.group(1)))
        ) if match else ""
        if not title:
            error("missing-title", name)
            continue
        titles.setdefault(title, []).append(name)
    for title, pages in sorted(titles.items()):
        if len(pages) > 1:
            error(
                "duplicate-title",
                '"%s" used by %s' % (title, ", ".join(sorted(pages))),
            )


def check_orphans(names, docs, inbound):
    for name in names:
        if name == "index.html":
            continue
        if not inbound.get(name):
            error("orphan", name)


def check_structure(names, docs):
    for name in names:
        document = docs[name]
        if not SIDEBAR_RE.search(document):
            error("missing-sidebar", name)
        if not MAIN_RE.search(document):
            error("missing-main", name)
        h1_count = len(H1_RE.findall(document))
        if h1_count != 1:
            error("h1-count", "%s (%d h1 elements)" % (name, h1_count))
        page = wiki_index.Page(os.path.join(ROOT, name), set(names))
        if not page.meta("wiki-category"):
            error("missing-meta-category", name)
        if not page.meta("wiki-modified"):
            error("missing-meta-modified", name)
        script_srcs = [
            wiki_index.attr_map(tag).get("src", "")
            for tag in SCRIPT_TAG_RE.findall(document)
        ]
        for needed in ("assets/search-index.js", "assets/page-meta.js"):
            if not any(src.split("?", 1)[0] == needed for src in script_srcs):
                error("missing-script", "%s (needs %s)" % (name, needed))
        for img in IMG_RE.findall(document):
            if not ALT_RE.search(img):
                error("img-without-alt", "%s: %s" % (name, img[:120]))
        if PLACEHOLDER_TEXT in document:
            error("placeholder-toast", name)
        if "data-article=" in document:
            error("leftover-data-article", name)


def check_index_outputs(names):
    files = set(names)
    differences, summary = wiki_index.stale_differences()
    for difference in differences:
        error("stale-index", difference)
    meta = summary["page_meta"]
    entries = summary["search_entries"]
    indexed = set()
    for entry in entries:
        indexed.add(entry["href"])
        if entry["href"] not in files:
            error("search-index-target", "%s -> missing page" % entry["href"])
    for name in names:
        if name in wiki_index.SEARCH_EXCLUDE:
            continue
        if name not in indexed:
            error("search-index-coverage", "%s is not in the search index" % name)
    for name, info in meta.items():
        if name not in files:
            continue
        for target in info["linksOut"] + info["linksIn"]:
            if target not in files:
                error("page-meta-target", "%s -> %s (missing)" % (name, target))


def report_group(kind, items, lines, show_examples=True):
    if not items:
        return
    lines.append("%s (%d):" % (kind, len(items)))
    if show_examples:
        for item in items[:MAX_EXAMPLES]:
            lines.append("  - " + item)
        if len(items) > MAX_EXAMPLES:
            lines.append("  ... and %d more" % (len(items) - MAX_EXAMPLES))


def main():
    names, docs = read_html_files()
    if not names:
        print("No HTML pages found in %s" % ROOT)
        return 1

    ids_by_page = {}
    for name in names:
        found = set()
        for double, single in ID_RE.findall(docs[name]):
            found.add(double if double != "" or single == "" else single)
        ids_by_page[name] = found

    inbound = {name: set() for name in names}
    files = set(names)
    for name in names:
        for href in content_hrefs(docs[name]):
            target = wiki_index.local_html_target(href)
            if target and target in files and target != name:
                inbound[target].add(name)

    internal_count = check_links(names, docs, ids_by_page)
    check_titles(names, docs)
    check_orphans(names, docs, inbound)
    check_structure(names, docs)
    check_index_outputs(names)

    orphans = sum(1 for name in names if name != "index.html" and not inbound[name])

    error_kinds = {}
    for kind, message in ERRORS:
        error_kinds.setdefault(kind, []).append(message)
    warning_kinds = {}
    for kind, message in WARNINGS:
        warning_kinds.setdefault(kind, []).append(message)

    lines = []
    lines.append("9Lite Wiki check")
    lines.append(
        "Pages: %d | Internal .html links: %d | Orphans: %d"
        % (len(names), internal_count, orphans)
    )
    lines.append("")
    for kind in sorted(error_kinds):
        report_group("ERROR [%s]" % kind, error_kinds[kind], lines)
    for kind in sorted(warning_kinds):
        report_group("WARNING [%s]" % kind, warning_kinds[kind], lines)
    if not ERRORS and not WARNINGS:
        lines.append("No problems found.")
    lines.append("")
    lines.append(
        "Summary: %d pages, %d internal links, %d orphans, %d errors, %d warnings"
        % (len(names), internal_count, orphans, len(ERRORS), len(WARNINGS))
    )
    print("\n".join(lines))
    return 1 if ERRORS else 0


if __name__ == "__main__":
    sys.exit(main())
