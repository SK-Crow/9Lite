# 9Lite

A modern 2009scape client.

9Lite hosts the **2009scape RT4 client** inside **RuneLite's real client shell** - the
same window frame, dark side panel, navigation toolbar, configuration panel, plugin
list and overlay layer - with RuneLite's Camera and GPU plugin options brought over as
ordinary plugin settings. The name, logo and artwork are 9Lite's own.

* Camera that behaves like OSRS: middle-mouse drag, wheel zoom, wider pitch range.
* Graphics options on top of RT4's existing HD renderer: MSAA, anisotropic filtering,
  draw distance, scene size, FPS cap and VSync, all with safe fallbacks.
* 46 plugins with RuneLite-style `@ConfigGroup` / `@ConfigItem` settings that persist;
  35 are on out of the box and 11 ship off, the way RuneLite ships its hub plugins. The
tables below describe 45 of them: the 46th is still being built and is listed, with what
is done so far, in [`rt4-client-master/docs/PLUGINS.md`](rt4-client-master/docs/PLUGINS.md).
* Overlays drawn inside the client's own frame (ground items, tile indicators, XP
  tracker, skilling panels).
* No phone-home: no update checks, telemetry, account sync, plugin hub or world list
  fetching. The only connection the client makes is to the game server.

## Plugins

Written against the RT4 client, with the RuneLite plugin sources as a behavioural
reference. Every option and its default is listed in
[`rt4-client-master/docs/SETTINGS.md`](rt4-client-master/docs/SETTINGS.md); per-plugin
detail, including what each one still lacks, is in
[`rt4-client-master/docs/PLUGINS.md`](rt4-client-master/docs/PLUGINS.md). A plugin
marked "(off)" is switched off by default.

### Camera and graphics

| Plugin | What it does |
|---|---|
| Camera | Mouse camera drag, zoom limits (25% to 350%) and smoothing, pitch limits, invert and right-click options |
| GPU | MSAA, anisotropic filtering, draw distance, scene size, remove fog, FPS cap, VSync, resizable SD |

### Menus and input

| Plugin | What it does |
|---|---|
| Menu Entry Swapper | RuneLite's default swaps (Bank, Trade, Use-quickly), any option named in Left-click options, and on by default Deposit-All, Make All in production menus and Withdraw-All in the bank - the menu itself keeps the game's order |
| Key Remapping | WASD for camera movement with "Press Enter to Chat", and number keys remapped to F-keys |
| Movement (off) | Walk with W, A, S and D, in the direction they point on screen |
| Minimap | Zoom the minimap with the mouse wheel |
| Anti Drag (off) | Prevents dragging an item for a configured delay |
| Custom Cursor (off) | Replaces the mouse cursor image |

### Overlays and highlights

| Plugin | What it does |
|---|---|
| Ground Items | Highlighted/hidden lists with wildcards and tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight, item labels with amounts and high-alchemy values |
| Tile Indicators | Outlines the tile the player stands on, the hovered tile and the destination tile |
| NPC Indicators | Name list, tinted tile, name above the head and on the minimap, model hull, respawn timer |
| Player Indicators | Name list, tinted tile, name above the head and on the minimap, colourised player menu |
| Interact Highlight (off) | Outlines what is under the cursor and what was last clicked, per kind and per state |
| Ground Markers | Shift-click a tile to mark it, drawn on the ground and on the minimap |
| Status Bars | Hitpoints, prayer and run energy in the game view, coloured by how full each is |
| Boosts Information | Boost decay and restore countdowns, per skill, as infoboxes and as a panel |
| Timers | Antifire and antipoison timers |
| Item Charges | Charges left in the charged items carried |
| Regeneration Meter | Hitpoints regeneration timer |
| Combat Level | Own combat level, and the level of the NPC under the cursor |
| Item Stats | Value, high-alchemy value and GE price of the hovered item, how it compares with the one you wear, and what food heals or a potion boosts - worked out for your level |
| Inventory Tags (off) | Tag item / Remove tag on the backpack menu, drawn as an outline, underline or fill |
| XP Tracker | Session XP: overall and per-skill gains per hour, progress bars, pause/reset/compact |
| XP Drops | Each gain floats up the game view with the skill's icon and the amount, in RuneLite's XP Drop look |
| Loot Tracker | Loot picked up, valued, one panel entry per pickup |

### Skilling

| Plugin | What it does |
|---|---|
| Fishing | Fishing-spot tiles and names, session panel, red "NOT fishing" title, only the current spot |
| Woodcutting | Logs and logs/hr, stump timers, red "NOT woodcutting" title, bird-nest notice |
| Mining | Ore counts and mined/hr, rock timers, red "NOT mining" title |
| Farming | Every patch's crop and growth countdown by region, compost bins, weedy patches |
| Agility | Lap counter for the agility course |

### Tools and panels

| Plugin | What it does |
|---|---|
| Notes | Free-form sidebar notes, saved as you type and kept across restarts |
| Quest List | The quests this server tracks with how far along each is, filtered by a search box that takes names, states or starting places, clears on Escape (as every 9Lite search box does) and remembers its text across restarts, sorted by name or quest points, the open quest journal's own to-do lines, its crossed-out count and struck-through done lines in the sidebar, and the opened quest's start marked on the minimap (by opening its journal, by clicking its row or its journal block, and only when the Quest marker option says so) |
| Quest Helper | The written guide under the Quest List rows: one step at a time with the items it needs and Back/Done saved per quest. The step is always marked on the minimap and on the ground, and the guide moves on by itself when the game says so: step by step on the three quests whose own value changes per step, and at quest start and quest end on the rest, because the server sends only those three values. Both can be switched off |
| Shop Stock | Search a shop to see what it stocks, with prices behind a toggle |
| Drops | An NPC's drop table and drop rates |
| Clue Scroll | The answer to the clue scroll being carried |
| Screenshot | Screenshots on level up and on a hotkey |
| Logout Timer | Countdown until the client logs out for being idle |
| Idle Notifier (off) | A notice once the player has been idle for a configured delay |
| Chat Notifications | A notice on a private message and when someone says your name |
| Chat Filter (off) | Drops chat lines containing configured words, player chat only unless game messages are included |
| Commands (off) | Run server commands and teleport from a panel, without the chatbox |
| Entity Hider (off) | Hides other players and/or NPCs |
| Metronome (off) | A tick sound every game tick |
| Door Kicker (off) | An Open click on a door plays the unarmed kick and the door gives way three quarters of the way into it |

## Layout

| Path | What it is |
|---|---|
| `rt4-client-master/` | The client and shell. All work happens here (`client/` is RT4, `shell/` is the vendored RuneLite UI, adapter and 9Lite plugins) |
| `2009scape-master/` | 2009scape server, read-only, used for a local test world |
| `runelite-master/` | RuneLite source, read-only reference for the vendored shell |

## Build and run

Requires **JDK 11** (the repo expects a project-local JDK at
`rt4-client-master/.tools/jdk-11`; any JDK 11 works via `JAVA_HOME`), and a game
server - the 2009scape server in `2009scape-master/`, or a 2009scape world.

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
Java 11 runtime. Build, run, setting and packaging detail - including every option and
default - is in
[`rt4-client-master/docs/README_9LITE.md`](rt4-client-master/docs/README_9LITE.md).

## Docs

| File | What it covers |
|---|---|
| `docs/README_9LITE.md` | How to build, run and package, every setting, known issues |
| `docs/PLUGINS.md` | Every plugin, what it does, what it does not do yet |
| `docs/SETTINGS.md` | Every option with its config key and default, generated from the code |
| `docs/PROGRESS.md` | The step-by-step log: what changed, what was measured, what is unverified |
| `docs/RUNNING.md` | Headless testing setup, the local test world, the test account |
| `docs/GPU.md`, `docs/SHELL_PLAN.md` | The renderer and shell notes |
| `docs/THIRD_PARTY.md` | Every copied RuneLite file and asset, with its license |

## Credits

* **[RuneLite](https://runelite.net)** - BSD 2-Clause. The client window, sidebar,
  toolbar, look-and-feel, configuration system, plugin framework, overlay layer and
  several plugin behaviours are RuneLite's code, vendored under `shell/`. Every copied
  file keeps its original copyright header; the license text and the full list of
  copies are in [`rt4-client-master/docs/THIRD_PARTY.md`](rt4-client-master/docs/THIRD_PARTY.md).
* **Door Kicker** is Enriath's plugin-hub plugin, BSD 2-Clause, ported to this client's
  hooks with its header kept.
* **[2009scape](https://2009scape.org)** - the server and the RT4 client this is built on.
* **RT4-Client** (Pazaz) - the upstream client that the 2009scape client forks.
* 9Lite itself is not affiliated with Jagex, RuneLite or the 2009scape project. The
  RuneLite name and logo are not used anywhere in the product; the 9Lite logo and the
  remaining artwork are original.

## Community

Discord invite:
`https://discord.gg/8MVGYHxPkK`
