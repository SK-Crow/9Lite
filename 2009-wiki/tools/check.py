#!/usr/bin/env python3
"""Check links, orphans, page structure and the generated search index.

Scans every *.html file in the wiki root dynamically and prints a grouped
report. Exits 1 when there is an ERROR, 0 when clean. Warnings do not fail.

Usage:
  python3 tools/check.py
"""

import glob
import os
import re
import subprocess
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
SHELL_SIDEBAR_RE = re.compile(r'\bdata-shell\s*=\s*["\']sidebar["\']', re.I)
SHELL_FOOTER_RE = re.compile(r'\bdata-shell\s*=\s*["\']footer["\']', re.I)
MAIN_RE = re.compile(r"<main\b", re.I)

ANCHOR_SKIP = {"", "top", "main-content", "search-wrap"}
PLACEHOLDER_TEXT = "coming with the full wiki"
MAX_EXAMPLES = 8
SITE_URL = "https://sk-crow.github.io/9Lite/"
MAX_SCREENSHOT_BYTES = 300 * 1024
MAX_SCREENSHOT_TOTAL = 3 * 1024 * 1024
MAX_PAGE_BYTES = 3 * 1024 * 1024
MAX_SEARCH_BYTES = 300 * 1024
META_RE = re.compile(r'<meta\s+name="(wiki-[^"]+)"\s+content="([^"]*)"', re.I)
CANONICAL_RE = re.compile(r'<link\s+rel="canonical"\s+href="([^"]*)"', re.I)
DATE_RE = re.compile(r"^\d{4}-\d{2}-\d{2}$")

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
        if name in ("index.html", "404.html"):
            continue
        if not inbound.get(name):
            error("orphan", name)


def check_duplicate_ids(docs):
    for name in sorted(docs):
        counts = {}
        for double, single in ID_RE.findall(docs[name]):
            value = double if double != "" or single == "" else single
            counts[value] = counts.get(value, 0) + 1
        for value, count in sorted(counts.items()):
            if count > 1:
                error(
                    "duplicate-id",
                    '%s: id="%s" appears %d times' % (name, value, count),
                )


def local_path(value):
    """Return a local path from a URL, or None for external and anchor URLs."""
    text = (value or "").strip()
    if not text:
        return None
    low = text.lower()
    if low.startswith(
        ("http://", "https://", "//", "mailto:", "javascript:", "data:", "tel:", "#")
    ):
        return None
    path = text.split("#", 1)[0].split("?", 1)[0].strip()
    return path or None


def check_local_assets(names, docs):
    for name in names:
        for value in content_hrefs(docs[name]):
            path = local_path(value)
            if not path or path.lower().endswith(".html"):
                continue
            full = os.path.normpath(os.path.join(ROOT, path.lstrip("/")))
            if not os.path.isfile(full):
                error("missing-asset", "%s -> %s" % (name, path))


def get_image_size(path):
    """Read (width, height) for PNG, GIF, WebP, JPEG and SVG without extra modules."""
    try:
        with open(path, "rb") as handle:
            data = handle.read(512 * 1024)
    except OSError:
        return None
    if data.startswith(b"\x89PNG\r\n\x1a\n") and len(data) >= 24:
        return (
            int.from_bytes(data[16:20], "big"),
            int.from_bytes(data[20:24], "big"),
        )
    if data[:6] in (b"GIF87a", b"GIF89a") and len(data) >= 10:
        return (
            int.from_bytes(data[6:8], "little"),
            int.from_bytes(data[8:10], "little"),
        )
    if data[:4] == b"RIFF" and data[8:12] == b"WEBP" and len(data) >= 30:
        chunk = data[12:16]
        if chunk == b"VP8X":
            return (
                1 + int.from_bytes(data[24:27], "little"),
                1 + int.from_bytes(data[27:30], "little"),
            )
        if chunk == b"VP8L" and len(data) >= 25:
            bits = int.from_bytes(data[21:25], "little")
            return ((bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1)
        if chunk == b"VP8 " and data[23:26] == b"\x9d\x01\x2a":
            return (
                int.from_bytes(data[26:28], "little") & 0x3FFF,
                int.from_bytes(data[28:30], "little") & 0x3FFF,
            )
    if data[:2] == b"\xff\xd8":
        i = 2
        while i + 7 < len(data):
            if data[i] != 0xFF:
                i += 1
                continue
            while i < len(data) and data[i] == 0xFF:
                i += 1
            if i >= len(data):
                break
            marker = data[i]
            i += 1
            if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
                continue
            if i + 2 > len(data):
                break
            seglen = int.from_bytes(data[i:i + 2], "big")
            if marker in (0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7,
                          0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF) and i + 6 < len(data):
                height = int.from_bytes(data[i + 3:i + 5], "big")
                width = int.from_bytes(data[i + 5:i + 7], "big")
                return (width, height)
            if seglen < 2:
                break
            i += seglen
    head = data[:500].decode("utf-8", "replace")
    if "<svg" in head:
        match = re.search(r"<svg\b[^>]*>", head, re.S)
        if match:
            tag = match.group(0)
            wm = re.search(r'\bwidth="([\d.]+)(?:px)?"', tag)
            hm = re.search(r'\bheight="([\d.]+)(?:px)?"', tag)
            if wm and hm:
                return (int(round(float(wm.group(1)))), int(round(float(hm.group(1)))))
            vb = re.search(
                r'viewBox="[\d.\-]+\s+[\d.\-]+\s+([\d.]+)\s+([\d.]+)"', tag
            )
            if vb:
                return (int(round(float(vb.group(1)))), int(round(float(vb.group(2)))))
    return None


def check_images(names, docs):
    dims = {}
    for name in names:
        for tag in IMG_RE.findall(docs[name]):
            attrs = wiki_index.attr_map(tag)
            src = (attrs.get("src") or "").strip()
            if not src:
                continue
            path = local_path(src)
            if not path:
                continue
            full = os.path.normpath(os.path.join(ROOT, path.lstrip("/")))
            if not os.path.isfile(full):
                continue
            classes = (attrs.get("class") or "").split()
            if "item-icon" in classes and not re.fullmatch(
                r"assets/item-icons/\d+\.png", path.lstrip("/")
            ):
                error("item-icon-path", "%s -> %s" % (name, path))
            width_attr = attrs.get("width")
            height_attr = attrs.get("height")
            if width_attr is None and height_attr is None:
                continue
            if full not in dims:
                dims[full] = get_image_size(full)
            size = dims[full]
            if not size:
                error("image-size", "%s: cannot read dimensions of %s" % (name, path))
                continue
            try:
                shown_w = int(str(width_attr).strip().rstrip("px")) if width_attr else None
                shown_h = int(str(height_attr).strip().rstrip("px")) if height_attr else None
            except ValueError:
                shown_w = shown_h = None
            if shown_w != size[0] or shown_h != size[1]:
                error(
                    "image-size",
                    "%s: %s is %dx%d but HTML says %sx%s"
                    % (name, path, size[0], size[1], width_attr or "?", height_attr or "?"),
                )


def read_content(name):
    path = os.path.join(ROOT, "content", name)
    with open(path, "r", encoding="utf-8", errors="replace") as handle:
        return handle.read()


def check_quests_data(docs):
    hub = read_content("quests.html")
    rows = re.findall(
        r'<tr\s+data-quest-status="(playable|unavailable)">(.*?)</tr>',
        hub,
        re.S,
    )
    counts = {"playable": 0, "unavailable": 0}
    for status, row in rows:
        counts[status] += 1
        if status == "unavailable":
            if ">Not complete<" not in row:
                error("quest-status-text", "unavailable row lacks Not complete label: %s" % row[:100])
            link = re.search(r'<a href="([^"]+\.html)">', row)
            if link and 'class="quest-status-banner"' not in docs.get(link.group(1), ""):
                error("quest-banner", "%s has no not-complete banner" % link.group(1))
            elif link:
                page_doc = docs.get(link.group(1), "")
                if "not built yet" not in page_doc:
                    error("quest-banner-wording", "%s banner lacks 'not built yet'" % link.group(1))
        elif ">Complete<" not in row:
            error("quest-status-text", "complete row lacks Complete label: %s" % row[:100])
        if re.search(r'class="quest-status[^"]*"\s*>\s*(?:Playable|Not playable)', row):
            error("quest-old-label", "old quest status label in quests.html")
    for label, key in (("Complete", "playable"), ("Not complete", "unavailable")):
        match = re.search(
            r'<div><dt>%s</dt><dd>(\d+)</dd></div>' % re.escape(label), hub
        )
        if not match:
            error("quest-facts", "quests.html lacks quick fact %s" % label)
        elif int(match.group(1)) != counts[key]:
            error(
                "quest-facts-count",
                "quests.html says %s = %s but table has %d"
                % (label, match.group(1), counts[key]),
            )
        button = re.search(
            r'data-quest-filter="%s"[^>]*>%s \((\d+)\)<' % (key, re.escape(label)), hub
        )
        if not button:
            error("quest-filter-label", "quest filter label missing: %s" % label)
        elif int(button.group(1)) != counts[key]:
            error(
                "quest-filter-count",
                "quest filter says %s (%s) but table has %d"
                % (label, button.group(1), counts[key]),
            )
    banner_count = sum(
        1 for name in docs if 'class="quest-status-banner"' in docs[name]
    )
    if banner_count != counts["unavailable"]:
        error(
            "quest-banner-count",
            "%d pages have the not-complete banner but the hub lists %d"
            % (banner_count, counts["unavailable"]),
        )


def check_locations_data(docs):
    hub = read_content("locations.html")
    match = re.search(r"id=\"town-table\".*?<tbody>(.*?)</tbody>", hub, re.S)
    if not match:
        error("locations-table", "locations.html lacks the town table")
        return
    hrefs = re.findall(r'<tr><td><a href="([^"]+\.html)">', match.group(1))
    fact = re.search(r"<div><dt>Town pages on this wiki</dt><dd>(\d+)</dd></div>", hub)
    if not fact:
        error("locations-count", "locations.html lacks the town page count")
    elif int(fact.group(1)) != len(hrefs):
        error(
            "locations-count",
            "locations.html says %s town pages but the table has %d"
            % (fact.group(1), len(hrefs)),
        )
    if len(hrefs) != len(set(hrefs)):
        error("locations-duplicate", "locations.html lists a town page more than once")
    for href in hrefs:
        if href not in docs:
            error("locations-target", "locations.html -> %s (missing)" % href)
            continue
        category = re.search(r'<meta name="wiki-category" content="([^"]+)">', docs[href])
        if not category or category.group(1) != "Location":
            error("locations-category", "%s is not a Location page" % href)
    regions = read_content("regions.html")
    count_match = re.search(r"all (\d+) town pages", regions)
    if not count_match:
        error("regions-count", "regions.html lacks the town page count")
    elif int(count_match.group(1)) != len(hrefs):
        error(
            "regions-count",
            "regions.html says all %s town pages but Locations lists %d"
            % (count_match.group(1), len(hrefs)),
        )


def check_special_pages(names, docs):
    document = docs.get("special-pages.html", "")
    match = re.search(r"There are (\d+) pages in the wiki", document)
    expected = len(names) - 2
    if not match:
        error("special-pages-count", "special-pages.html lacks the page count")
    elif int(match.group(1)) != expected:
        error(
            "special-pages-count",
            "special-pages.html says %s pages, expected %d"
            % (match.group(1), expected),
        )
    section = re.search(
        r'<section[^>]*id="all-pages".*?</section>', document, re.S
    )
    if not section:
        error("special-pages-list", "special-pages.html lacks the all-pages list")
        return
    listed = set(re.findall(r'<li><a href="([^"]+\.html)">', section.group(0)))
    wanted = {name for name in names if name not in ("special-pages.html", "404.html")}
    for name in sorted(wanted - listed):
        error("special-pages-list", "special-pages.html misses %s" % name)
    for name in sorted(listed - wanted):
        error("special-pages-list", "special-pages.html lists unknown %s" % name)


def check_dates_and_wording(names, docs):
    for name in names:
        document = docs[name]
        metas = dict(META_RE.findall(document))
        modified = metas.get("wiki-modified", "")
        verified = metas.get("wiki-verified", "")
        if not DATE_RE.match(modified):
            error("bad-date", "%s has bad wiki-modified %r" % (name, modified))
        if not DATE_RE.match(verified):
            error("missing-meta-verified", "%s has bad wiki-verified %r" % (name, verified))
        if modified and verified and verified < modified:
            error(
                "verified-before-modified",
                "%s is verified %s before modified %s" % (name, verified, modified),
            )
        if re.search(r"\bthis server\b", document, re.I):
            error("wording-this-server", name)


def check_shell_asset(names):
    """Check the shared shell asset and return its page targets."""
    path = os.path.join(ROOT, "assets", "shell.js")
    if not os.path.isfile(path):
        error("missing-shell", "assets/shell.js")
        return set(), set()
    with open(path, "r", encoding="utf-8", errors="replace") as handle:
        shell = handle.read()
    if "window.WIKI_SHELL" not in shell:
        error("shell-format", "assets/shell.js lacks window.WIKI_SHELL")
    targets = set()
    shell_ids = set(re.findall(r'\bid="([^"]+)"', shell))
    for href in content_hrefs(shell):
        value = href.strip()
        if not value:
            continue
        low = value.lower()
        if low.startswith(
            ("http://", "https://", "//", "mailto:", "javascript:", "data:", "tel:", "#")
        ):
            continue
        path_part = value.split("#", 1)[0].split("?", 1)[0].strip()
        if not path_part:
            continue
        if path_part.lower().endswith(".html"):
            if path_part not in names:
                error("broken-shell-link", "assets/shell.js -> %s" % path_part)
            else:
                targets.add(path_part)
        else:
            full = os.path.normpath(os.path.join(ROOT, path_part.lstrip("/")))
            if not os.path.isfile(full):
                error("missing-shell-asset", "assets/shell.js -> %s" % path_part)
    return targets, shell_ids


def check_budgets(names):
    shots = [
        path for path in glob.glob(os.path.join(ASSETS, "screenshots", "*"))
        if os.path.isfile(path)
    ]
    skills_tab = os.path.join(ASSETS, "skills-tab.webp")
    if os.path.isfile(skills_tab):
        shots.append(skills_tab)
    total = 0
    for path in sorted(shots):
        size = os.path.getsize(path)
        total += size
        if size > MAX_SCREENSHOT_BYTES:
            error(
                "screenshot-weight",
                "%s is %.1f KB (limit %d KB)"
                % (os.path.relpath(path, ROOT), size / 1024.0, MAX_SCREENSHOT_BYTES // 1024),
            )
    if total > MAX_SCREENSHOT_TOTAL:
        error(
            "screenshot-total",
            "screenshots total %.1f MB (limit %.0f MB)"
            % (total / 1024.0 / 1024.0, MAX_SCREENSHOT_TOTAL / 1024.0 / 1024.0),
        )
    for name in names:
        size = os.path.getsize(os.path.join(ROOT, name))
        if size > MAX_PAGE_BYTES:
            error(
                "page-weight",
                "%s is %.2f MB (limit %.0f MB)"
                % (name, size / 1024.0 / 1024.0, MAX_PAGE_BYTES / 1024.0 / 1024.0),
            )
    manifest = os.path.join(ASSETS, "search-index.js")
    if os.path.isfile(manifest) and os.path.getsize(manifest) > MAX_SEARCH_BYTES:
        error(
            "search-weight",
            "assets/search-index.js is %.1f KB (limit %d KB)"
            % (os.path.getsize(manifest) / 1024.0, MAX_SEARCH_BYTES // 1024),
        )


def check_site_files(names, docs):
    sitemap_path = os.path.join(ROOT, "sitemap.xml")
    robots_path = os.path.join(ROOT, "robots.txt")
    if not os.path.isfile(sitemap_path):
        error("missing-sitemap", "sitemap.xml")
    else:
        with open(sitemap_path, "r", encoding="utf-8", errors="replace") as handle:
            sitemap = handle.read()
        locs = set(wiki_index.html.unescape(x) for x in re.findall(r"<loc>(.*?)</loc>", sitemap))
        expected = {
            SITE_URL + ("" if name == "index.html" else name)
            for name in names
            if name != "404.html"
        }
        for url in sorted(expected - locs):
            error("sitemap-missing", url)
        for url in sorted(locs - expected):
            error("sitemap-extra", url)
    if not os.path.isfile(robots_path):
        error("missing-robots", "robots.txt")
    else:
        with open(robots_path, "r", encoding="utf-8", errors="replace") as handle:
            robots = handle.read()
        if "Sitemap: " + SITE_URL + "sitemap.xml" not in robots:
            error("robots-sitemap", "robots.txt lacks the sitemap line")
    for name in names:
        document = docs[name]
        canonical = CANONICAL_RE.search(document)
        expected_url = SITE_URL + ("" if name == "index.html" else name)
        if name == "404.html":
            if canonical:
                error("canonical-404", "404.html must not have a canonical link")
            if '<meta name="robots" content="noindex">' not in document:
                error("404-noindex", "404.html lacks a noindex robots meta tag")
        elif not canonical:
            error("missing-canonical", name)
        elif canonical.group(1) != expected_url:
            error("canonical-mismatch", "%s -> %s" % (name, canonical.group(1)))


def check_generated_tables():
    script = os.path.join(ROOT, "tools", "gen_tables.py")
    if not os.path.isfile(script):
        error("missing-gen-tables", "tools/gen_tables.py")
        return
    result = subprocess.run(
        [sys.executable, script, "--check"],
        cwd=ROOT,
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        message = (result.stdout.strip() + " " + result.stderr.strip()).strip()
        error("stale-data-tables", message.replace("\n", "; ")[:500])


def check_structure(names, docs):
    for name in names:
        document = docs[name]
        if not SHELL_SIDEBAR_RE.search(document):
            error("missing-sidebar", name)
        if not SHELL_FOOTER_RE.search(document):
            error("missing-footer", name)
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
        for needed in ("assets/shell.js", "assets/search-index.js", "assets/page-meta.js"):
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

    shell_targets, shell_ids = check_shell_asset(names)
    for target in shell_targets:
        if target in inbound:
            inbound[target].add("(shared shell)")
    for name in names:
        ids_by_page[name].update(shell_ids)

    internal_count = check_links(names, docs, ids_by_page)
    check_duplicate_ids(docs)
    check_local_assets(names, docs)
    check_images(names, docs)
    check_titles(names, docs)
    check_orphans(names, docs, inbound)
    check_structure(names, docs)
    check_index_outputs(names)
    check_quests_data(docs)
    check_locations_data(docs)
    check_special_pages(names, docs)
    check_dates_and_wording(names, docs)
    check_budgets(names)
    check_site_files(names, docs)
    check_generated_tables()

    orphans = sum(
        1 for name in names
        if name not in ("index.html", "404.html") and not inbound[name]
    )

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
