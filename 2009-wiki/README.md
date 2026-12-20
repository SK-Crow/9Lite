# 9Lite Wiki editor guide

This folder is the static 9Lite Wiki. The source for each page is
`content/<slug>.html`. `tools/build.py` wraps that fragment in the page head and
writes the root `<slug>.html` page. The shared shell (sidebar, recent list, top
bar, mobile bar, footer and dialogs) is built once into `assets/shell.js` and
loaded by every page. Do not edit the generated root HTML or `assets/shell.js`.

## Commands

Run these from `2009-wiki/`:

- `python3 tools/build.py all` builds every page, runs the index and runs the
  checker. Run it before you finish any change.
- `python3 tools/build.py` builds the pages and writes `assets/shell.js`,
  `special-pages.html`, `404.html`, `sitemap.xml` and `robots.txt`. The shell
  covers the sidebar, recent list, top bar, mobile bar, footer and dialogs, so a
  shell change touches one asset file and not every page.
- `python3 tools/index.py` writes `assets/search-index.js` (manifest),
  `assets/search-*.js` (category shards) and `assets/page-meta.js`.
  `python3 tools/index.py --check` fails if these files are stale or missing.
- `python3 tools/gen_tables.py` regenerates the server-data tables in
  `content/shops.html`, `content/spawns.html` and `content/drop-tables.html`
  between the `BEGIN GENERATED` and `END GENERATED` markers.
  `python3 tools/gen_tables.py --check` fails if the tables are stale.
- `python3 tools/check.py` checks links, anchors, orphans, duplicate IDs, titles,
  page structure, local assets, image dimensions, item-icon paths, prose counts,
  dates, wording, page weights, canonical links, sitemap, robots and generated
  tables.
- `node --check script.js` (and any changed `assets/*.js`) checks JavaScript
  syntax.

## Page source format

Each file in `content/` starts with a metadata comment:

```html
<!--meta
title: Page title - 9Lite Wiki
description: One or two sentences for search results and previews.
category: Quest
tab: quests
modified: 2026-12-18
verified: 2026-12-18
-->
```

- `title` and `description` are required. Keep the title unique across the wiki.
- `category` must be one of: `Browse`, `Equipment`, `Guide`, `Location`,
  `Minigame`, `Monster`, `Quest`, `Skill`, `Wiki page`.
- `tab` selects the top tab (`main`, `quests`, `skills`, `equipment`,
  `bestiary`, `locations`) or leave it empty.
- `modified` is the date you changed the page (`YYYY-MM-DD`).
- `verified` is optional. If you omit it, the build uses `modified`. Use it when
  you check an old page without changing its text.
- `home: true` marks the main page. `noindex: true` is only for special pages
  such as 404.

Do not put a full `<html>`, sidebar, top bar or footer in a content file. Put one
`<h1>` in the article header. Use unique `id` values on headings and sections.
The build adds the SEO meta tags, canonical link and pager. The shared shell and
footer dates are injected from `assets/shell.js` at page load.

## Sources and wording

- Use only the local 2009Scape server source and data
  (`2009scape-master/Server/`) and the 9Lite client source
  (`rt4-client-master/`). Do not copy numbers or rules from another wiki.
- 9Lite is the game client. 2009Scape is the server project. Do not call 9Lite a
  server, do not write “this server”, and do not write “our server”.
- Name the source files or data files that support the facts on the page.
- Use simple English (ASD-STE100 style): short sentences, active voice, one idea
  per sentence.
- For a quest that the server does not build yet, write “Not complete” and say
  that the quest is not built yet in the 2009Scape server source. Do not use
  “Playable”, “Not playable”, “Not implemented” or “Disabled” as status labels.
  The banner on each such page must keep the wording “not built yet”.

## Facts that must stay in step

If you change one of these, update all the linked places and run the checker:

- Quest counts on `content/quests.html`: quick facts, filter labels and table
  rows. Each unavailable quest page needs the not-complete banner.
- Town page count on `content/locations.html` (quick facts and town table) and
  the “all N town pages” line on `content/regions.html`.
- Category counts and the page total on `special-pages.html` are generated.
- The 8 newest pages in the sidebar and the 20 newest on Special pages are
  generated from `modified` dates.
- The latest 8 recent changes need dates from real `modified` values. Do not put
  a future date on a page.

## Images and screenshots

- Screenshots live in `assets/screenshots/` as WebP, normally 1200x900 with no
  HUD. Use `cwebp -q 82 -m 6` to convert. Delete the old PNG.
- Each screenshot must be 300 KB or less. All screenshots together must be 3 MB
  or less. The current set is about 1.0 MB.
- Give every `<img>` a useful `alt`, plus `width` and `height` that match the
  real file size. The checker fails if the numbers do not match.
- Item icons must be `assets/item-icons/<item id>.png` (38x34) and use
  `class="item-icon"`. Do not invent icon IDs. If an icon is missing, render it
  from the 2009Scape cache or leave the cell as text.
- `assets/skills-tab.webp` is the tall Skills tab image. Its size is also part of
  the screenshot budget.

## Page weight budget

- One HTML page: 3 MB or less. `drop-tables.html` is the largest page (about
  2.39 MB) because it holds the full drop lookup table.
- Search manifest `assets/search-index.js`: 300 KB or less (about 137 KB now).
  Search text lives in the category shards and loads on demand.
- Screenshots: 300 KB each, 3 MB total.

## Generated files (do not edit)

- Everything in the wiki root except tracked source files (`script.js`,
  `styles.css`, `index.html` is generated too).
- `special-pages.html`, `404.html`, `sitemap.xml`, `robots.txt`.
- `assets/shell.js`, `assets/search-index.js`, `assets/search-*.js`,
  `assets/page-meta.js`.
- The generated blocks inside `content/shops.html`, `content/spawns.html` and
  `content/drop-tables.html`. Change `tools/gen_tables.py` or the server data
  files instead, then run `python3 tools/gen_tables.py`.

## Writing checklist

Before you mark a page done:

- [ ] Facts come from the local 2009Scape server source or 9Lite client source,
      and the page names the files.
- [ ] 9Lite is called a client, the 2009Scape server is called the server, and
      the page does not say “this server”.
- [ ] Quests use `Complete` or `Not complete`; unavailable quests say they are
      not built yet.
- [ ] `title`, `description`, `category` and `modified` are correct.
- [ ] One `<h1>`; heading and section IDs are unique; every internal link and
      `#anchor` points to something real.
- [ ] Every image has `alt`, matching `width`/`height`, and a local file.
- [ ] New assets are recorded in `ASSETS.md` with origin and licence.
- [ ] `python3 tools/build.py all` passes with 0 errors and 0 warnings.
- [ ] If `script.js` or `styles.css` changed, `ASSETS`/`TODO` notes and the
      asset version are updated as needed.

## Where to find more

- `TODO.md`: project state, plan and Done log.
- `ASSETS.md`: origin and licence of every asset.
- `tools/build.py`: shared shell, page wrapper, special pages, 404, sitemap and
  robots output.
- `tools/check.py`: every automatic rule listed above.
