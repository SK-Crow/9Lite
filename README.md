# 9Lite

A modern 2009scape client.

9Lite hosts the **2009scape RT4 client** inside **RuneLite's real client shell** — the
same window frame, dark side panel, navigation toolbar, configuration panel, plugin
list and overlay layer — with RuneLite's Camera and GPU plugin options brought over as
ordinary plugin settings. The name, logo and artwork are 9Lite's own.

* Camera that behaves like OSRS: middle-mouse drag, wheel zoom, wider pitch range.
* Graphics options on top of RT4's existing HD renderer: MSAA, anisotropic filtering,
  FPS cap and VSync, all with safe fallbacks.
* Plugins with RuneLite-style `@ConfigGroup` / `@ConfigItem` settings that persist.
* Overlays drawn inside the client's own frame (ground items, tile indicators, XP tracker).
* No phone-home: no update checks, telemetry, account sync, plugin hub or world list
  fetching. The only connection the client makes is to the game server.

## Plugins

Written against the RT4 client, with the RuneLite plugin sources as a behavioural
reference. Full detail, including what each plugin still lacks, is in
[`rt4-client-master/docs/PLUGINS.md`](rt4-client-master/docs/PLUGINS.md).

### Completed

| Plugin | What it does |
|---|---|
| Camera | Mouse camera drag, zoom limits and smoothing, pitch limits, invert and right-click options |
| Graphics | MSAA, anisotropic filtering, FPS cap, VSync, resizable SD |
| Ground Items | RuneLite's ground items: highlighted/hidden lists with wildcards and tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight, item labels with amounts and high-alchemy values |
| Tile Indicators | Outlines the tile the player stands on and the destination tile |
| XP Tracker | Session XP panel: overall and per-skill gains per hour, skill-coloured progress bars, pause/reset/compact |

### Planned

| Plugin | Notes |
|---|---|
| Action Tooltips | Needs entity-under-cursor and menu data (RuneLite `mousehighlight`, `interacthighlight`) |
| Loot Tracker | Needs `Inv` snapshots and a bundled item price table |
| Ground Markers | Marked tiles (RuneLite `groundmarkers`) |
| Player Indicators | Needs the player list with name, combat and skull state |
| NPC Tagging | Needs `NpcList` / `NpcType` |
| Fishing / Woodcutting / Mining | Needs spot and rock ids plus XP drops |
| Farming Tracker | Needs 2009scape patch varbits, which have to be re-derived |
| WASD | Needs keyboard capture in the canvas; plugin-hub only upstream |
| Quest Helper | Largest item: needs a quest database and the on-screen hint overlay |

## Layout

| Path | What it is |
|---|---|
| `rt4-client-master/` | The client and shell. All work happens here (`client/` is RT4, `shell/` is the vendored RuneLite UI, adapter and 9Lite plugins) |
| `2009scape-master/` | 2009scape server, read-only, used for a local test world |
| `runelite-master/` | RuneLite source, read-only reference for the vendored shell |

## Build and run

Requires **JDK 11** (the repo expects a project-local JDK at
`rt4-client-master/.tools/jdk-11`; any JDK 11 works via `JAVA_HOME`), and a game
server — the 2009scape server in `2009scape-master/`, or a 2009scape world.

```bash
# 1. local test world (skip if using a remote server)
cd 2009scape-master && ./build -qg                       # produces builddir/server.jar
cd Server && ../../rt4-client-master/.tools/jdk-11/bin/java \
  -Dnashorn.args=--no-deprecation-warning -jar ../builddir/server.jar

# 2. the client
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :shell:runShell
```

Point `rt4-client-master/client/config.json` at the server (`ip_management` and
`ip_address`, ports 43594/43595). With the local server any username works and the
password is not checked; the tutorial can be skipped by talking to **Skippy** in the
start room.

`tools/build-appimage.sh` packages everything into a single AppImage with a bundled
Java 11 runtime. Build, run, setting and packaging detail —
including every option and default — is in
[`rt4-client-master/docs/README_9LITE.md`](rt4-client-master/docs/README_9LITE.md).

## Credits

* **[RuneLite](https://runelite.net)** — BSD 2-Clause. The client window, sidebar,
  toolbar, look-and-feel, configuration system, plugin framework, overlay layer and
  several plugin behaviours are RuneLite's code, vendored under `shell/`. Every copied
  file keeps its original copyright header; the license text and the full list of
  copies are in [`rt4-client-master/docs/THIRD_PARTY.md`](rt4-client-master/docs/THIRD_PARTY.md).
* **[2009scape](https://2009scape.org)** — the server and the RT4 client this is built on.
* **RT4-Client** (Pazaz) — the upstream client that the 2009scape client forks.
* 9Lite itself is not affiliated with Jagex, RuneLite or the 2009scape project. The
  RuneLite name and logo are not used anywhere in the product; the 9Lite logo and the
  remaining artwork are original.

## Community

Discord invite:
`https://discord.gg/8MVGYHxPkK`
