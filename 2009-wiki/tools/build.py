#!/usr/bin/env python3
"""9Lite Wiki page builder.

What it does
------------
* `extract` reads the old standalone HTML pages and writes one content file per
  page to `2009-wiki/content/<slug>.html`.  A content file starts with a small
  meta comment and then holds only the HTML that goes inside <main>.
* `build` wraps every content file in the shared page shell (head, sprite,
  mobile bar, sidebar, top bar, footer, dialogs and scripts) and writes
  `<slug>.html` in the wiki root.  It also writes the generated tool page
  `special-pages.html`.
* `all` runs build, then tools/index.py and tools/check.py when they exist.

Run from anywhere:

    python3 tools/build.py
    python3 tools/build.py extract
    python3 tools/build.py all
"""

from __future__ import annotations

import json
import re
import subprocess
import sys
from pathlib import Path
from xml.sax.saxutils import escape as xml_escape

WIKI_ROOT = Path(__file__).resolve().parent.parent
CONTENT_DIR = WIKI_ROOT / "content"
ASSETS_DIR = WIKI_ROOT / "assets"
TOOLS_DIR = Path(__file__).resolve().parent
ASSET_VERSION = "20261220a"
SITE_URL = "https://sk-crow.github.io/9Lite/"
SPECIAL_SLUG = "special-pages"
NOT_FOUND_SLUG = "404"
RECENT_CHANGES_LIMIT = 8
RECENT_CHANGES_VISIBLE = 5
SEARCH_FILTERS = [
    ("", "All categories"),
    ("Quest", "Quests"),
    ("Location", "Locations"),
    ("Skill", "Skills"),
    ("Equipment", "Equipment"),
    ("Monster", "Bestiary"),
    ("Minigame", "Minigames"),
    ("Guide", "Guides"),
    ("Browse", "Browse"),
    ("Wiki page", "Wiki pages"),
]

MONTHS = [
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
]

# ---------------------------------------------------------------------------
# Shared shell pieces
# ---------------------------------------------------------------------------

SPRITE = """  <svg xmlns="http://www.w3.org/2000/svg" class="svg-sprite" aria-hidden="true" focusable="false">
    <symbol id="i-menu" viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></symbol>
    <symbol id="i-close" viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></symbol>
    <symbol id="i-search" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="M16.5 16.5 21 21"/></symbol>
    <symbol id="i-chevron-right" viewBox="0 0 24 24"><path d="m9 5 7 7-7 7"/></symbol>
    <symbol id="i-arrow-right" viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></symbol>
    <symbol id="i-external" viewBox="0 0 24 24"><path d="M14 4h6v6M20 4l-9 9"/><path d="M10 6H5a1 1 0 0 0-1 1v12a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-5"/></symbol>
    <symbol id="i-discord" viewBox="0 0 24 24"><path d="M7 6h10a4 4 0 0 1 4 4v2a4 4 0 0 1-7 2.6L13 14h-2l-1 .6A4 4 0 0 1 3 12v-2a4 4 0 0 1 4-4Z"/><circle cx="8.5" cy="11" r="1.3" fill="currentColor" stroke="none"/><circle cx="15.5" cy="11" r="1.3" fill="currentColor" stroke="none"/></symbol>
    <symbol id="i-git" viewBox="0 0 24 24"><circle cx="6" cy="5" r="2"/><circle cx="6" cy="19" r="2"/><circle cx="18" cy="9" r="2"/><path d="M6 7v10M18 11v1a4 4 0 0 1-4 4H6"/></symbol>
    <symbol id="i-sword" viewBox="0 0 24 24"><path d="M14 4h6v6L10 20H4v-6L14 4Z"/><path d="m7.5 13.5 3 3M5 19l-2 2"/></symbol>
    <symbol id="i-magic" viewBox="0 0 24 24"><path d="M4 18c3-5 6-9 8-14 2 5 5 9 8 14H4Z"/><path d="M2 18h20M12 8.5l.8 1.7 1.9.3-1.4 1.3.3 1.9-1.6-.9-1.6.9.3-1.9-1.4-1.3 1.9-.3.8-1.7Z"/></symbol>
    <symbol id="i-bow" viewBox="0 0 24 24"><path d="M6 4c8 3 8 13 0 16"/><path d="M6 4l4 8-4 8"/><path d="M4 12h16M16 8l4 4-4 4"/></symbol>
    <symbol id="i-fish" viewBox="0 0 24 24"><path d="M4 12c4-6 10-6 14 0-4 6-10 6-14 0Z"/><path d="M18 12l4-4v8l-4-4Z"/><circle cx="8" cy="11" r=".9" fill="currentColor" stroke="none"/></symbol>
    <symbol id="i-pot" viewBox="0 0 24 24"><path d="M5 9h14l-2 11H7L5 9Z"/><path d="M8 9c0-4 8-4 8 0M4 13h3M17 13h3M10 20v-4M14 20v-4"/></symbol>
    <symbol id="i-pickaxe" viewBox="0 0 24 24"><path d="M5 21 15 9"/><path d="M7 8c4-5 10-5 14-1-3 0-5 1-6 3M7 8c0 3 1 5 3 6"/></symbol>
    <symbol id="i-anvil" viewBox="0 0 24 24"><path d="M3 8h15l3-2v4l-4 3h-4v4h4v3H7v-3h4v-4H6L3 8Z"/></symbol>
    <symbol id="i-tree" viewBox="0 0 24 24"><path d="M12 21v-9"/><path d="M8 12C4 10 5 5 9 5c1-3 6-3 7 0 4 0 5 5 1 7 0 3-4 4-5 2-3 2-4 0-4-2Z"/></symbol>
    <symbol id="i-pouch" viewBox="0 0 24 24"><path d="M6 9h12l1 12H5L6 9Z"/><path d="M9 9c0-4 6-4 6 0"/><circle cx="12" cy="15" r="2.2"/></symbol>
    <symbol id="i-boot" viewBox="0 0 24 24"><path d="M8 4v8l-4 5c-1 2 1 3 3 3h9c2 0 3-2 2-4l-5-4V4H8Z"/><path d="M8 12h5"/></symbol>
    <symbol id="i-fletch" viewBox="0 0 24 24"><path d="M5 19 19 5M13 5h6v6"/><path d="m5 19 1-5 4 4-5 1Z" fill="currentColor" stroke="none"/></symbol>
    <symbol id="i-sprout" viewBox="0 0 24 24"><path d="M12 21v-9"/><path d="M12 12C8 12 5 9 5 5c4 0 7 3 7 7ZM12 14c4 0 7-3 7-7-4 0-7 3-7 7ZM7 21h10"/></symbol>
  </svg>"""

# Top-bar tabs, in display order.
TABS = [
    ("index.html", "Main Page"),
    ("equipment.html", "Equipment"),
    ("skills.html", "Skills"),
    ("quests.html", "Quests"),
    ("bestiary.html", "Bestiary"),
]

# Guides group in the sidebar.  (href-or-slug, label, optional)  Optional links
# fall back to a preview button until the page file exists.
GUIDES = [
    ("index.html#featured", "Recent updates", False),
    ("equipment.html", "Equipment", False),
    ("bestiary.html", "Bestiary", False),
    ("quests.html", "List of quests", False),
    ("skills.html", "Skills", False),
    ("skill-training", "Skill training", True),
    ("regions", "Regions", True),
    ("activities", "Activities", True),
    ("shooting-stars", "Shooting Stars", True),
    ("quest-rewards", "Quest experience rewards", True),
    ("minigames", "Minigames", True),
    ("money-making", "Money making", True),
    ("calculators", "Calculators", True),
    ("new-player-guide", "New player guide", True),
]

# Equipment pages in the order used by the pager.
EQUIPMENT_ORDER = [
    "equipment-stats", "head-slot", "cape-slot", "neck-slot", "weapon-slot",
    "body-slot", "shield-slot", "legs-slot", "hands-slot", "feet-slot",
    "ring-slot", "ammo-slot", "equipment-requirements", "melee-equipment",
    "ranged-equipment", "magic-equipment", "equipment-repair",
    "equipment-sets", "special-attacks",
]

# Skills pages in the order used by the pager.
SKILL_ORDER = [
    "melee", "hitpoints", "ranged", "prayer", "magic", "cooking",
    "woodcutting", "fletching", "fishing", "firemaking", "crafting",
    "smithing", "mining", "herblore", "agility", "thieving", "slayer",
    "farming", "runecraft", "hunter", "construction", "summoning",
]

BROWSE_SLUGS = {"index", "quests", "skills", "equipment", "bestiary"}

CATEGORY_ORDER = [
    "Browse", "Quest", "Skill", "Equipment", "Monster", "Minigame",
    "Location", "Guide", "Wiki page", "Tool",
]


# ---------------------------------------------------------------------------
# Small helpers
# ---------------------------------------------------------------------------

def long_date(iso_date: str) -> str:
    """'2026-12-16' -> '16 December 2026'."""
    parts = iso_date.split("-")
    if len(parts) != 3:
        return iso_date
    try:
        year, month, day = int(parts[0]), int(parts[1]), int(parts[2])
    except ValueError:
        return iso_date
    if not 1 <= month <= 12:
        return iso_date
    return f"{day} {MONTHS[month - 1]} {year}"


def display_title(meta: dict, fragment: str) -> str:
    """Human title for lists: the page <h1>, else the <title> without suffix."""
    m = re.search(r"<h1[^>]*>(.*?)</h1>", fragment, re.S)
    if m:
        text = re.sub(r"<[^>]+>", "", m.group(1)).strip()
        if text:
            return text
    title = meta.get("title", "")
    for suffix in (" - 9Lite Wiki", " | The 2009Scape Encyclopaedia"):
        if title.endswith(suffix):
            title = title[: -len(suffix)]
    return title or "Untitled"


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def write(path: Path, text: str) -> None:
    path.write_text(text, encoding="utf-8", newline="\n")


def page_url(slug: str) -> str:
    """Public URL for a page (index uses the site root)."""
    return SITE_URL + ("" if slug == "index" else slug + ".html")


def recent_changes(fragments, limit: int = RECENT_CHANGES_LIMIT):
    """Return (slug, title, category, long_date, iso_date) sorted newest first."""
    items = []
    for slug, (meta, body) in fragments.items():
        if slug in ("index", SPECIAL_SLUG, NOT_FOUND_SLUG):
            continue
        items.append((
            slug,
            display_title(meta, body),
            meta["category"],
            long_date(meta["modified"]),
            meta["modified"],
        ))
    items.sort(key=lambda item: (-int(item[4].replace("-", "") or 0), item[1].lower()))
    return items[:limit]


# ---------------------------------------------------------------------------
# Content fragments
# ---------------------------------------------------------------------------

def parse_fragment(path: Path):
    """Return (meta, body) for a content/<slug>.html file."""
    raw = read(path)
    meta = {}
    body = raw
    m = re.match(r"\s*<!--meta\s*\n(.*?)\n-->\s*\n?", raw, re.S)
    if m:
        for line in m.group(1).splitlines():
            if ":" not in line:
                continue
            key, value = line.split(":", 1)
            meta[key.strip().lower()] = value.strip()
        body = raw[m.end():]
    body = body.strip("\n")
    if not body.endswith("\n"):
        body += "\n"
    return meta, body


def load_content():
    """Read every content/*.html file.  Returns {slug: (meta, body)}."""
    fragments = {}
    if not CONTENT_DIR.exists():
        return fragments
    for path in sorted(CONTENT_DIR.glob("*.html")):
        meta, body = parse_fragment(path)
        slug = path.stem
        # Small defaults so a new fragment with a missing field still builds.
        if not meta.get("title"):
            title = display_title(meta, body)
            meta["title"] = f"{title} - 9Lite Wiki"
        if "description" not in meta:
            meta["description"] = ""
        if not meta.get("category"):
            meta["category"] = "Browse"
        meta.setdefault("tab", "")
        meta.setdefault("modified", "2026-12-16")
        if not meta.get("verified"):
            meta["verified"] = meta["modified"]
        meta["home"] = meta.get("home", "").lower() in ("true", "yes", "1")
        fragments[slug] = (meta, body)
    return fragments


def category_hubs(fragments):
    """Work out page order per category for the pager."""
    orders = {}

    # Quests: row order of the quest table on quests.html.
    quests = []
    if "quests" in fragments:
        hub = fragments["quests"][1]
        table = re.search(
            r'<table[^>]*id="quest-table".*?</table>', hub, re.S)
        if table:
            for row in re.findall(r"<tr\b.*?</tr>", table.group(0), re.S):
                link = re.search(r'href="([a-z0-9-]+)\.html"', row)
                if link and link.group(1) not in quests:
                    quests.append(link.group(1))
    orders["Quest"] = quests

    # Skills and equipment: link order on their hub page.
    def hub_links(hub_slug, category):
        found = []
        if hub_slug in fragments:
            hub = fragments[hub_slug][1]
            for link in re.findall(r'href="([a-z0-9-]+)\.html"', hub):
                if link in fragments and fragments[link][0]["category"] == category:
                    if link not in found:
                        found.append(link)
        return found

    orders["Skill"] = hub_links("skills", "Skill") or [
        s for s in SKILL_ORDER if s in fragments and fragments[s][0]["category"] == "Skill"
    ]
    orders["Equipment"] = hub_links("equipment", "Equipment") or [
        s for s in EQUIPMENT_ORDER if s in fragments and fragments[s][0]["category"] == "Equipment"
    ]

    # Add any stray pages alphabetically so nothing is missing from a pager.
    for category, slugs in orders.items():
        listed = set(slugs)
        extras = sorted(
            slug for slug, (meta, _) in fragments.items()
            if meta["category"] == category and slug not in listed
        )
        slugs.extend(extras)
    return orders


# ---------------------------------------------------------------------------
# Fragment transforms
# ---------------------------------------------------------------------------

BUTTON_RE = re.compile(r"<button\b([^>]*)>(.*?)</button>", re.S)
DATA_ARTICLE_RE = re.compile(r'data-article="([^"]+)"')


def transform_fragment(body: str, page_exists) -> str:
    """Turn data-article preview buttons into real links when a page exists."""
    def replace(match):
        attrs, inner = match.group(1), match.group(2)
        found = DATA_ARTICLE_RE.search(attrs)
        if not found:
            return match.group(0)
        article_id = found.group(1)
        if article_id == "page-information":
            new_attrs = attrs.replace(
                'data-article="page-information"', 'data-tool="page-info"')
            return f"<button{new_attrs}>{inner}</button>"
        if not page_exists(article_id):
            return match.group(0)
        new_attrs = re.sub(r'\s+type="button"', "", attrs)
        new_attrs = DATA_ARTICLE_RE.sub(
            lambda _: f'href="{article_id}.html"', new_attrs)
        return f"<a{new_attrs}>{inner}</a>"

    return BUTTON_RE.sub(replace, body)


def article_link(pid: str, label: str, cls: str, page_exists) -> str:
    """Link to a page if it exists, else a preview button."""
    if page_exists(pid):
        return f'<a class="{cls}" href="{pid}.html">{label}</a>'
    return f'<button type="button" class="{cls}" data-article="{pid}">{label}</button>'


# ---------------------------------------------------------------------------
# Shell
# ---------------------------------------------------------------------------

def render_sidebar(home: bool, page_exists, recent_items) -> str:
    home_href = "#top" if home else "index.html"
    portal_href = "#help-us-improve" if home else "index.html#help-us-improve"

    recent_rows = []
    for idx, (slug, title, category, date_label, _iso_date) in enumerate(recent_items):
        inner = (
            f'<span class="recent-title">{title}</span>'
            f'<span class="recent-meta">{date_label} &bull; {category}</span>'
        )
        if page_exists(slug):
            item = f'<a class="recent-link" href="{slug}.html">{inner}</a>'
        else:
            item = f'<button type="button" class="recent-link" data-article="{slug}">{inner}</button>'
        hidden = idx >= RECENT_CHANGES_VISIBLE
        cls = ' class="recent-extra" hidden' if hidden else ""
        recent_rows.append(f"          <li{cls}>{item}</li>")
    recent_html = "\n".join(recent_rows)

    guide_items = []
    for target, label, optional in GUIDES:
        if target == "index.html#featured":
            href = "#featured" if home else "index.html#featured"
            guide_items.append(f'          <li><a href="{href}">{label}</a></li>')
        elif optional:
            guide_items.append(
                f"          <li>{article_link(target, label, 'side-link', page_exists)}</li>")
        else:
            guide_items.append(f'          <li><a href="{target}">{label}</a></li>')
    guides_html = "\n".join(guide_items)

    about_link = article_link("about", "About the wiki", "side-link", page_exists)
    client_link = article_link("9lite-client", "9Lite Game Client", "side-link", page_exists)
    policies_link = article_link("policies", "Policies", "side-link", page_exists)

    return f"""    <aside class="sidebar" id="sidebar" aria-label="Wiki navigation">
      <a class="logo" href="{home_href}" aria-label="9Lite Wiki home">
        <img src="assets/logo.svg" alt="9Lite Wiki logo">
      </a>

      <a class="discord-button" href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener">
        <svg class="icon" aria-hidden="true"><use href="#i-discord"/></svg>
        Chat on Discord
      </a>

      <nav class="side-group" aria-labelledby="side-nav-heading">
        <h3 id="side-nav-heading">Navigation</h3>
        <ul>
          <li><a href="{home_href}">Main page</a></li>
          <li>{client_link}</li>
          <li>{about_link}</li>
          <li><button type="button" class="side-link" data-random>Random page</button></li>
          <li><a href="{portal_href}">Community portal</a></li>
          <li><a href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener">Contact us</a></li>
        </ul>
      </nav>

      <section class="side-group recent-changes" aria-labelledby="recent-heading">
        <h3 id="recent-heading">Recent changes <span class="live-dot" aria-hidden="true"></span></h3>
        <ul class="recent-list">
{recent_html}
        </ul>
        <button type="button" class="show-more" id="recent-more" aria-expanded="false">Show more...</button>
      </section>

      <nav class="side-group" aria-labelledby="guides-heading">
        <h3 id="guides-heading">Guides</h3>
        <ul>
{guides_html}
        </ul>
      </nav>

      <nav class="side-group" aria-labelledby="community-heading">
        <h3 id="community-heading">Community</h3>
        <ul>
          <li><a href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener">User help</a></li>
          <li><a href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener">Active discussions</a></li>
          <li>{policies_link}</li>
        </ul>
      </nav>

      <nav class="side-group" aria-labelledby="more-heading">
        <h3 id="more-heading">More 2009Scape</h3>
        <ul>
          <li><a href="https://2009scape.org/" target="_blank" rel="noopener">Play 2009Scape</a></li>
          <li><a href="https://github.com/SK-Crow/9Lite" target="_blank" rel="noopener">Source code</a></li>
          <li><a href="https://github.com/SK-Crow/9Lite/issues" target="_blank" rel="noopener">Report a bug</a></li>
        </ul>
      </nav>

      <nav class="side-group side-tools" aria-labelledby="tools-heading">
        <h3 id="tools-heading">Tools</h3>
        <ul>
          <li><button type="button" class="side-link" data-tool="links-here">What links here</button></li>
          <li><button type="button" class="side-link" data-tool="related-changes">Related changes</button></li>
          <li><button type="button" class="side-link" data-tool="page-info">Page information</button></li>
          <li><a class="side-link" href="special-pages.html">Special pages</a></li>
          <li><button type="button" class="side-link" data-print>Printable version</button></li>
          <li><button type="button" class="side-link" data-permalink>Permanent link</button></li>
        </ul>
      </nav>
    </aside>"""


def render_tabs(active_tab: str, home: bool) -> str:
    lines = []
    for href, label in TABS:
        if active_tab == href:
            link_href = "#top" if home and href == "index.html" else href
            lines.append(
                f'            <a class="tab active" href="{link_href}" aria-current="page">{label}</a>')
        else:
            lines.append(f'            <a class="tab" href="{href}">{label}</a>')
    return "\n".join(lines)


def render_search_filters() -> str:
    options = "\n".join(
        f'              <option value="{value}">{label}</option>'
        for value, label in SEARCH_FILTERS
    )
    return (f'            <select class="search-category" id="search-category" '
            f'aria-label="Filter search by category">\n{options}\n            </select>')


def render_topbar(active_tab: str, home: bool) -> str:
    return f"""      <header class="top-bar">
        <div class="top-left">
          <div class="tab-row" role="navigation" aria-label="Page tabs">
{render_tabs(active_tab, home)}
          </div>
          <div class="tab-badges" aria-label="Related links">
            <a class="badge badge-9lite" href="index.html" title="9Lite Wiki" aria-label="9Lite Wiki home">9L</a>
            <a class="badge badge-git" href="https://github.com/SK-Crow/9Lite" target="_blank" rel="noopener" title="9Lite on GitHub" aria-label="9Lite source code on GitHub">
              <svg class="icon" aria-hidden="true"><use href="#i-git"/></svg>
            </a>
            <a class="badge badge-discord" href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener" title="9Lite Community Discord" aria-label="9Lite Community Discord">
              <svg class="icon" aria-hidden="true"><use href="#i-discord"/></svg>
            </a>
          </div>
        </div>
        <div class="top-actions">
          <div class="search-wrap" id="search-wrap">
            <div class="search-row">
              <span class="search-field">
                <svg class="icon search-icon" aria-hidden="true"><use href="#i-search"/></svg>
                <input class="search-input" id="wiki-search" type="search" placeholder="Search the 9Lite Wiki" aria-label="Search the 9Lite Wiki" autocomplete="off" spellcheck="false" aria-controls="search-results" aria-expanded="false">
                <kbd class="search-kbd" title="Press / to search">/</kbd>
              </span>
{render_search_filters()}
            </div>
            <div class="search-results" id="search-results" role="listbox" aria-label="Search results" hidden></div>
          </div>
        </div>
      </header>"""


def render_mobile_bar(home: bool) -> str:
    home_href = "#top" if home else "index.html"
    return f"""  <header class="mobile-bar">
    <a class="mobile-brand" href="{home_href}" aria-label="9Lite Wiki home">
      <img src="assets/logo.svg" alt="">
      <span>9Lite Wiki</span>
    </a>
    <div class="mobile-actions">
      <button type="button" class="mobile-search-btn" id="mobile-search-btn" aria-label="Search the wiki">
        <svg class="icon" aria-hidden="true"><use href="#i-search"/></svg>
      </button>
      <button type="button" class="mobile-menu-btn" id="mobile-menu-btn" aria-label="Open wiki navigation" aria-controls="sidebar" aria-expanded="false">
        <svg class="icon" aria-hidden="true"><use href="#i-menu"/></svg>
      </button>
    </div>
  </header>"""


def render_footer(page_exists) -> str:
    about_link = article_link(
        "about", "About the 9Lite Wiki", "link-btn", page_exists)
    policies_link = article_link(
        "policies", "Disclaimers", "link-btn", page_exists)
    return f"""        <footer class="page-footer">
          <p>This page was last modified on <time data-footer-modified></time>. Last verified on <time data-footer-verified></time>.</p>
          <p>Text on this wiki is available under the Creative Commons Attribution-ShareAlike 4.0 License; additional terms may apply. Illustrations are original artwork made for the 9Lite Wiki. In-game screenshots are captured from the 9Lite client.</p>
          <p class="disclaimer">2009Scape is an open-source project. RuneScape is a trademark of Jagex Limited. This community wiki is not affiliated with or endorsed by Jagex.</p>
          <div class="footer-row">
            <ul class="footer-links">
              <li><a href="index.html">Main Page</a></li>
              <li>{about_link}</li>
              <li>{policies_link}</li>
              <li><a href="https://discord.gg/8MVGYHxPkK" target="_blank" rel="noopener">Contact</a></li>
              <li><button type="button" class="link-btn" data-print>Printable version</button></li>
              <li><button type="button" class="link-btn" data-permalink>Permanent link</button></li>
            </ul>
            <div class="license-badge" aria-label="Creative Commons Attribution-ShareAlike 4.0">
              <span class="cc-mark">CC</span>
              <span class="cc-text">BY-SA 4.0<br>International</span>
            </div>
          </div>
        </footer>"""


def render_pager(slug: str, meta: dict, fragments, orders) -> str:
    category = meta["category"]
    if category not in ("Quest", "Skill", "Equipment"):
        return ""
    group = orders.get(category, [])
    if slug not in group:
        return ""
    index = group.index(slug)
    prev_slug = group[index - 1] if index > 0 else None
    next_slug = group[index + 1] if index + 1 < len(group) else None

    def link(target, cls, label):
        if target not in fragments:
            return ""
        title = display_title(fragments[target][0], fragments[target][1])
        return (f'<a class="pager-link pager-{cls}" href="{target}.html">'
                f'<span class="pager-label">{label}</span>'
                f'<span class="pager-title">{title}</span></a>')

    parts = []
    if prev_slug:
        parts.append(link(prev_slug, "prev", "Previous"))
    if next_slug:
        parts.append(link(next_slug, "next", "Next"))
    if not parts:
        return ""
    links = "\n".join(f"          {part}" for part in parts)
    return (f'        <nav class="pager" aria-label="Pages in this category">\n'
            f'{links}\n'
            f'        </nav>')


def render_dialogs() -> str:
    return f"""  <dialog class="article-dialog" id="article-dialog" aria-labelledby="dialog-title">
    <div class="dialog-head">
      <span class="dialog-kicker" id="dialog-category">Article preview</span>
      <button type="button" class="dialog-close" id="dialog-close" aria-label="Close article preview">
        <svg class="icon" aria-hidden="true"><use href="#i-close"/></svg>
      </button>
    </div>
    <div class="dialog-body">
      <div class="dialog-art" id="dialog-art">
        <img id="dialog-image" src="" alt="">
      </div>
      <div class="dialog-copy">
        <h2 id="dialog-title">Article title</h2>
        <p id="dialog-summary"></p>
        <div class="dialog-notice">Main page preview &mdash; this is a short introduction. The full article is part of the 9Lite Wiki's planned coverage.</div>
      </div>
    </div>
    <div class="dialog-actions">
      <button type="button" class="btn-primary" id="dialog-done">Back to the main page</button>
    </div>
  </dialog>

  <dialog class="article-dialog" id="tool-dialog" aria-labelledby="tool-title">
    <div class="dialog-head">
      <span class="dialog-kicker" id="tool-kicker">Wiki tool</span>
      <button type="button" class="dialog-close" id="tool-close" aria-label="Close tool">
        <svg class="icon" aria-hidden="true"><use href="#i-close"/></svg>
      </button>
    </div>
    <div class="dialog-body">
      <div class="dialog-copy">
        <h2 id="tool-title">Wiki tool</h2>
        <div id="tool-content"></div>
      </div>
    </div>
    <div class="dialog-actions">
      <button type="button" class="btn-primary" id="tool-done">Close</button>
    </div>
  </dialog>

  <div class="toast" id="toast" role="status" aria-live="polite"></div>"""


def js_template(text: str) -> str:
    """Return a JS template literal with the HTML text kept readable."""
    escaped = text.replace("\\", "\\\\").replace("`", "\\`").replace("${", "\\${")
    return "`" + escaped + "`"


SHELL_RUNTIME = """(function () {
  'use strict';
  var shell = window.WIKI_SHELL;
  if (!shell) return;
  var body = document.body;
  var home = body.getAttribute('data-home') === 'true';
  var tab = body.getAttribute('data-tab') || '';
  var variant = home ? 'home' : 'page';
  var MONTHS = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  function formatDate(iso) {
    var parts = String(iso || '').split('-');
    if (parts.length !== 3) return iso || '';
    var month = MONTHS[Number(parts[1]) - 1];
    if (!month) return iso || '';
    return Number(parts[2]) + ' ' + month + ' ' + parts[0];
  }

  function meta(name) {
    var tag = document.querySelector('meta[name="' + name + '"]');
    return tag ? tag.getAttribute('content') || '' : '';
  }

  function replaceMount(name, html) {
    if (!html) return;
    var nodes = document.querySelectorAll('[data-shell="' + name + '"]');
    for (var i = 0; i < nodes.length; i += 1) {
      nodes[i].outerHTML = html;
    }
  }

  replaceMount('sprite', shell.sprite);
  replaceMount('mobile-bar', shell.mobileBar[variant]);
  replaceMount('sidebar', shell.sidebar[variant]);
  var topbar = shell.topbar[variant] || {};
  replaceMount('topbar', topbar[tab] || topbar['']);
  replaceMount('dialogs', shell.dialogs);

  var footerMount = document.querySelector('[data-shell="footer"]');
  if (footerMount && shell.footer) {
    footerMount.outerHTML = shell.footer;
    var modified = meta('wiki-modified');
    var verified = meta('wiki-verified') || modified;
    var modEl = document.querySelector('[data-footer-modified]');
    var verEl = document.querySelector('[data-footer-verified]');
    if (modEl && modified) {
      modEl.setAttribute('datetime', modified + 'T12:00:00');
      modEl.textContent = formatDate(modified) + ', at 12:00';
    }
    if (verEl && verified) {
      verEl.setAttribute('datetime', verified);
      verEl.textContent = formatDate(verified);
    }
  }
})();
"""


def build_shell_js(fragments, page_exists) -> str:
    """Build the shared chrome asset (sidebar, recent list, bars, footer, dialogs)."""
    recent_items = recent_changes(fragments)
    sidebar = {
        "page": render_sidebar(False, page_exists, recent_items),
        "home": render_sidebar(True, page_exists, recent_items),
    }
    mobile = {
        "page": render_mobile_bar(False),
        "home": render_mobile_bar(True),
    }
    tab_keys = [""] + [href for href, _label in TABS]
    topbar = {
        variant: {tab: render_topbar(tab, variant == "home") for tab in tab_keys}
        for variant in ("page", "home")
    }

    def variant_block(values: dict) -> str:
        rows = [f"    {json.dumps(key)}: {js_template(value)}" for key, value in values.items()]
        return "{\n" + ",\n".join(rows) + "\n  }"

    top_rows = [
        f"  topbar: {{\n    page: {variant_block(topbar['page'])},\n    home: {variant_block(topbar['home'])}\n  }},"
    ]
    return (
        "/* Generated by tools/build.py. Do not edit by hand. */\n"
        "window.WIKI_SHELL = {\n"
        f"  sprite: {js_template(SPRITE)},\n"
        f"  mobileBar: {variant_block(mobile)},\n"
        f"  sidebar: {variant_block(sidebar)},\n"
        + "\n".join(top_rows) + "\n"
        f"  footer: {js_template(render_footer(page_exists))},\n"
        f"  dialogs: {js_template(render_dialogs())}\n"
        "};\n"
        + SHELL_RUNTIME
    )


def render_page(slug: str, meta: dict, body: str, fragments, orders, page_exists) -> str:
    home = bool(meta.get("home"))
    description = meta.get("description", "").replace('"', "&quot;")
    modified = meta.get("modified", "2026-12-16")
    verified = meta.get("verified", modified) or modified
    noindex = slug == NOT_FOUND_SLUG or bool(meta.get("noindex"))
    canonical = "" if noindex else f'  <link rel="canonical" href="{page_url(slug)}">\n'
    robots_meta = '  <meta name="robots" content="noindex">\n' if noindex else ""
    fragment = transform_fragment(body, page_exists)
    pager = "" if home or slug == SPECIAL_SLUG else render_pager(slug, meta, fragments, orders)
    main_class = "page-card" if home else "page-card article-page"
    body_attrs = ' data-home="true"' if home else ""
    tab = meta.get("tab", "") or ""
    if tab:
        tab_attr = tab.replace('"', "&quot;")
        body_attrs += f' data-tab="{tab_attr}"'

    main_html = f'      <main class="{main_class}" id="main-content">\n{fragment}'
    if pager:
        main_html += pager + "\n"
    main_html += '        <div data-shell="footer"></div>\n      </main>'

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{meta.get("title", "")}</title>
  <meta name="description" content="{description}">
  <meta name="wiki-category" content="{meta.get("category", "Browse")}">
  <meta name="wiki-modified" content="{modified}">
  <meta name="wiki-verified" content="{verified}">
{robots_meta}{canonical}  <meta name="theme-color" content="#c0a886">
  <link rel="icon" type="image/svg+xml" href="assets/favicon.svg">
  <link rel="stylesheet" href="styles.css?v={ASSET_VERSION}">
</head>
<body{body_attrs}>
  <a class="skip-link" href="#main-content">Skip to content</a>

  <div data-shell="sprite"></div>
  <div data-shell="mobile-bar"></div>
  <div class="sidebar-scrim" id="sidebar-scrim" data-close-sidebar></div>

  <div class="site-frame">
    <div data-shell="sidebar"></div>
    <div class="wiki-column">
      <div data-shell="topbar"></div>

{main_html}
    </div>
  </div>

  <div data-shell="dialogs"></div>

  <script src="assets/shell.js?v={ASSET_VERSION}"></script>
  <script src="assets/articles.js?v={ASSET_VERSION}"></script>
  <script src="assets/search-index.js?v={ASSET_VERSION}"></script>
  <script src="assets/page-meta.js?v={ASSET_VERSION}"></script>
  <script src="script.js?v={ASSET_VERSION}"></script>
</body>
</html>
"""


# ---------------------------------------------------------------------------
# Generated special page
# ---------------------------------------------------------------------------

def build_special_pages_body(fragments) -> str:
    pages = []
    for slug, (meta, body) in fragments.items():
        title = "Main Page" if slug == "index" else display_title(meta, body)
        pages.append({
            "slug": slug,
            "title": title,
            "category": meta["category"],
            "modified": meta["modified"],
        })

    order_index = {name: i for i, name in enumerate(CATEGORY_ORDER)}
    categories = sorted(
        {p["category"] for p in pages},
        key=lambda c: (order_index.get(c, len(CATEGORY_ORDER)), c),
    )

    all_pages_html = []
    for category in categories:
        group = sorted(
            (p for p in pages if p["category"] == category),
            key=lambda p: p["title"].lower(),
        )
        all_pages_html.append(f"            <h3>{category} ({len(group)})</h3>")
        all_pages_html.append("            <ul>")
        for p in group:
            all_pages_html.append(
                f'              <li><a href="{p["slug"]}.html">{p["title"]}</a></li>')
        all_pages_html.append("            </ul>")
    all_pages_block = "\n".join(all_pages_html)

    category_rows = "\n".join(
        f'                <tr><td>{c}</td><td class="num">{sum(1 for p in pages if p["category"] == c)}</td></tr>'
        for c in categories
    )

    recent = sorted(
        pages,
        key=lambda p: (-int(p["modified"].replace("-", "")), p["title"].lower()),
    )[:20]
    recent_rows = "\n".join(
        f'                <tr><td><a href="{p["slug"]}.html">{p["title"]}</a></td>'
        f'<td>{p["category"]}</td><td>{long_date(p["modified"])}</td></tr>'
        for p in recent
    )

    return f"""        <nav class="breadcrumb" aria-label="Breadcrumb">
          <a href="index.html">Main Page</a>
          <span class="sep" aria-hidden="true">/</span>
          <span aria-current="page">Special pages</span>
        </nav>

        <article class="wiki-article">
          <header class="article-header">
            <p class="article-kicker">9Lite Wiki special page</p>
            <h1>Special pages</h1>
            <p class="article-meta">Last modified <time datetime="2026-12-18">18 December 2026</time> &bull; Generated by tools/build.py from the wiki pages</p>
          </header>

          <div class="article-intro">
            <p class="article-lead">Special pages collect wiki-wide lists: every page, every category and the most recent changes. All lists come from the wiki's own page files.</p>
            <p class="article-note">This page is generated by <code>tools/build.py</code> each time the wiki is built. Do not edit <code>special-pages.html</code> by hand.</p>
          </div>

          <nav class="toc" aria-labelledby="toc-heading">
            <h2 id="toc-heading">Contents</h2>
            <ul>
              <li><a href="#all-pages">All pages</a></li>
              <li><a href="#categories">Categories</a></li>
              <li><a href="#recent-changes">Recent changes</a></li>
              <li><a href="#source-notes">Source notes</a></li>
            </ul>
          </nav>

          <section class="article-section" id="all-pages" aria-labelledby="all-pages-heading">
            <h2 id="all-pages-heading">All pages</h2>
            <p>There are {len(pages)} pages in the wiki. The list is grouped by category and sorted by title.</p>
{all_pages_block}
          </section>

          <section class="article-section" id="categories" aria-labelledby="categories-heading">
            <h2 id="categories-heading">Categories</h2>
            <table class="wiki-table">
              <thead><tr><th scope="col">Category</th><th scope="col">Pages</th></tr></thead>
              <tbody>
{category_rows}
              </tbody>
            </table>
          </section>

          <section class="article-section" id="recent-changes" aria-labelledby="recent-changes-heading">
            <h2 id="recent-changes-heading">Recent changes</h2>
            <p>The 20 pages with the most recent last-modified date.</p>
            <table class="wiki-table">
              <thead><tr><th scope="col">Page</th><th scope="col">Category</th><th scope="col">Last modified</th></tr></thead>
              <tbody>
{recent_rows}
              </tbody>
            </table>
          </section>

          <section class="article-section" id="source-notes" aria-labelledby="source-notes-heading">
            <h2 id="source-notes-heading">Source notes</h2>
            <p>This page is generated from the page files by <code>tools/build.py</code>. Page names, categories and dates come from <code>content/*.html</code> and the page headers.</p>
          </section>
        </article>
"""


def build_not_found_body() -> str:
    return """        <nav class="breadcrumb" aria-label="Breadcrumb">
          <a href="index.html">Main Page</a>
          <span class="sep" aria-hidden="true">/</span>
          <span aria-current="page">Page not found</span>
        </nav>

        <article class="wiki-article">
          <header class="article-header">
            <p class="article-kicker">9Lite Wiki</p>
            <h1>Page not found</h1>
            <p class="article-meta">The page you asked for does not exist on this wiki.</p>
          </header>

          <div class="article-intro">
            <p class="article-lead">The address may be old, or it may have a typing error. Use the search box at the top, or return to the <a href="index.html">Main Page</a>.</p>
          </div>

          <section class="article-section" id="popular-pages" aria-labelledby="popular-pages-heading">
            <h2 id="popular-pages-heading">Popular pages</h2>
            <ul>
              <li><a href="quests.html">Quests</a>: all 149 quests in the 2009Scape quest list.</li>
              <li><a href="skills.html">Skills</a>: all 24 skills and training methods.</li>
              <li><a href="equipment.html">Equipment</a>: worn slots, sets, stats and special attacks.</li>
              <li><a href="bestiary.html">Bestiary</a>: monsters, bosses, drops and spawns.</li>
              <li><a href="locations.html">Locations</a>: town pages and region links.</li>
              <li><a href="special-pages.html">Special pages</a>: every wiki page by category.</li>
            </ul>
          </section>
        </article>
"""


def write_site_files(fragments) -> None:
    """Write sitemap.xml and robots.txt for the GitHub Pages URL."""
    entries = []
    for slug, (meta, _body) in sorted(fragments.items()):
        entries.append((page_url(slug), meta.get("modified", "")))
    entries.append((SITE_URL + SPECIAL_SLUG + ".html", "2026-12-18"))
    lines = [
        '<?xml version="1.0" encoding="UTF-8"?>',
        '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">',
    ]
    for url, lastmod in entries:
        lines.append("  <url>")
        lines.append(f"    <loc>{xml_escape(url)}</loc>")
        if lastmod:
            lines.append(f"    <lastmod>{xml_escape(lastmod)}</lastmod>")
        lines.append("  </url>")
    lines.append("</urlset>")
    write(WIKI_ROOT / "sitemap.xml", "\n".join(lines) + "\n")
    robots = (
        "User-agent: *\n"
        "Allow: /\n"
        f"Sitemap: {SITE_URL}sitemap.xml\n"
    )
    write(WIKI_ROOT / "robots.txt", robots)


# ---------------------------------------------------------------------------
# Commands
# ---------------------------------------------------------------------------

def extract(force: bool = False) -> int:
    """Write content/<slug>.html for every old standalone page."""
    CONTENT_DIR.mkdir(exist_ok=True)
    created = skipped = 0
    categories = {}
    for path in sorted(WIKI_ROOT.glob("*.html")):
        slug = path.stem
        if slug == SPECIAL_SLUG:
            continue
        target = CONTENT_DIR / f"{slug}.html"
        if target.exists() and not force:
            skipped += 1
            continue
        s = read(path)

        title_m = re.search(r"<title>(.*?)</title>", s, re.S)
        desc_m = re.search(r'<meta name="description" content="([^"]*)"', s)
        tab_m = re.search(r'<a class="tab active" href="([^"]+)"', s)
        tab = tab_m.group(1) if tab_m else ""
        if tab == "#top":
            tab = "index.html"
        modified_m = re.search(r'<time datetime="(\d{4}-\d{2}-\d{2})', s)
        modified = modified_m.group(1) if modified_m else "2026-12-15"

        if slug in BROWSE_SLUGS:
            category = "Browse"
        elif tab == "quests.html":
            category = "Quest"
        elif tab == "skills.html":
            category = "Skill"
        elif tab == "equipment.html":
            category = "Equipment"
        elif tab == "bestiary.html":
            category = "Monster"
        else:
            category = "Browse"

        main_m = re.search(r"<main[^>]*>", s)
        end = s.rfind("</main>")
        if not main_m or end < 0:
            print(f"ERROR: cannot find <main> in {path.name}")
            return 1
        inner = s[main_m.end():end]
        footer_m = re.search(
            r'\s*<footer class="page-footer">.*?</footer>\s*', inner, re.S)
        if footer_m:
            inner = inner[:footer_m.start()] + "\n" + inner[footer_m.end():]
        fragment = inner.strip() + "\n"

        lines = [
            "<!--meta",
            f"title: {title_m.group(1).strip() if title_m else slug + ' - 9Lite Wiki'}",
            f"description: {desc_m.group(1).strip() if desc_m else ''}",
            f"category: {category}",
            f"tab: {tab if tab != 'index.html' else 'index.html'}",
            f"modified: {modified}",
        ]
        if slug == "index":
            lines.append("home: true")
        lines.append("-->")
        write(target, "\n".join(lines) + "\n" + fragment)
        created += 1
        categories[category] = categories.get(category, 0) + 1

    print(f"extract: created {created}, skipped (already exist) {skipped}")
    if created:
        print("extract: categories " + ", ".join(
            f"{k}={v}" for k, v in sorted(categories.items())))
    return 0


def build() -> int:
    """Generate every page from content/*.html plus special-pages.html."""
    fragments = load_content()
    if not fragments:
        print("build: no content fragments found. Run 'python3 tools/build.py extract' first.")
        return 1

    orders = category_hubs(fragments)
    all_pages = set(fragments.keys()) | {SPECIAL_SLUG}

    def page_exists(pid: str) -> bool:
        return pid in all_pages

    ASSETS_DIR.mkdir(exist_ok=True)
    write(ASSETS_DIR / "shell.js", build_shell_js(fragments, page_exists))

    categories = {}
    for meta, _ in fragments.values():
        categories[meta["category"]] = categories.get(meta["category"], 0) + 1

    for slug in sorted(fragments.keys()):
        meta, body = fragments[slug]
        html = render_page(slug, meta, body, fragments, orders, page_exists)
        write(WIKI_ROOT / f"{slug}.html", html)

    # Generated special page is not stored in content/.
    special_meta = {
        "title": "Special pages - 9Lite Wiki",
        "description": "All pages, categories and recent changes on the 9Lite Wiki.",
        "category": "Tool",
        "tab": "",
        "modified": "2026-12-18",
        "verified": "2026-12-18",
        "home": False,
    }
    special_body = build_special_pages_body(fragments)
    write(WIKI_ROOT / f"{SPECIAL_SLUG}.html",
          render_page(SPECIAL_SLUG, special_meta, special_body, fragments,
                      orders, page_exists))

    not_found_meta = {
        "title": "Page not found - 9Lite Wiki",
        "description": "The page you asked for does not exist on the 9Lite Wiki.",
        "category": "Tool",
        "tab": "",
        "modified": "2026-12-18",
        "verified": "2026-12-18",
        "home": False,
        "noindex": True,
    }
    write(WIKI_ROOT / f"{NOT_FOUND_SLUG}.html",
          render_page(NOT_FOUND_SLUG, not_found_meta, build_not_found_body(),
                      fragments, orders, page_exists))

    write_site_files(fragments)
    print(f"build: wrote {len(fragments)} content pages + {SPECIAL_SLUG}.html + {NOT_FOUND_SLUG}.html, sitemap.xml and robots.txt")
    print("build: categories " + ", ".join(
        f"{k}={v}" for k, v in sorted(categories.items())))
    return 0


def run_all() -> int:
    status = build()
    if status != 0:
        return status
    for name in ("index.py", "check.py"):
        script = TOOLS_DIR / name
        if not script.exists():
            print(f"all: {name} not found, skipped")
            continue
        print(f"all: running {name}")
        result = subprocess.run([sys.executable, str(script)], cwd=str(WIKI_ROOT))
        if result.returncode != 0:
            print(f"all: {name} failed with exit code {result.returncode}")
            return result.returncode
    return 0


def main(argv) -> int:
    command = argv[1] if len(argv) > 1 else "build"
    if command == "extract":
        return extract(force="--force" in argv[2:])
    if command == "build":
        return build()
    if command == "all":
        return run_all()
    print(__doc__)
    return 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
