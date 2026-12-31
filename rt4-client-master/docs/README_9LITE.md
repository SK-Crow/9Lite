# 9Lite

The 2009scape RT4 client hosted inside RuneLite's real client window (`ClientUI`),
sidebar, config system and plugin base, rebranded **9Lite**. Camera and
graphics quality are exposed as RuneLite-style plugin settings.

Status: playable. SD and HD render, login and logout work, the camera works
inside the shell, and the GPU options are wired through to RT4's renderer. 54
plugins are in, with their panels, settings and overlays; `docs/PLUGINS.md` has
each one's state and `docs/SETTINGS.md` every option. Known gaps are listed at the
end, and unanswered questions in `docs/QUESTIONS.md`.

## Branding

The logo is `9lite.png` in the repo root. Scaled copies (16, 24, 32, 48, 64 and
128 px) are committed in `shell/src/main/resources/net/runelite/client/ui/icons/`
and loaded by `LiteIcons`; every size is handed to the window manager, so the
title bar and tray pick a native resolution instead of scaling one bitmap.

## Requirements

* Linux (X11, or Wayland with XWayland). Windows works for SD; HD on Windows
  needs Java 15 or lower.
* JDK 11. The repo expects a project-local JDK at `rt4-client-master/.tools/jdk-11`
  (not committed). Any JDK 11 will do - set `JAVA_HOME` to it.
* For a local test world: the 2009scape server in `../2009scape-master`
  (Java 11, no database needed).
* Optional, for the headless test route: a distrobox container named `xvfb` with
  `Xvfb`, `xdotool`, ImageMagick and Mesa (`tools/vx` drives it).

## Build

```bash
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :shell:compileJava :client:compileJava
```

That is the quick check used throughout the phase logs (about 30 s warm). The
full `:shell:build` also runs the shell's self tests.

## Run against the server

> **Third-party client, not approved for live play.** 9Lite is an independent client for the
> 2009scape protocol, not the official 2009scape launcher. Nothing in the login packet names this
> client - the server sees the same protocol it sees from the official one - but 2009scape does not
> approve third-party clients for its live worlds, and using one there may get the account banned.
> Point it at a server you run yourself (`ip_address` = `127.0.0.1`) unless you accept that risk.

The bundled config (`client/config.json`, copied into the data directory on first
run) points at the **live 2009scape server**: `play.2009scape.org`, world 1, ports
43594 (game) and 43595 (update/world list). On that first run from a launcher
(AppImage or `tools/windows/9Lite.bat`) the shell asks `Which server do you want
to play on?`; type `127.0.0.1` there to play on a local server, or keep the live
address (step 853, `docs/QUESTIONS.md` #12). That is the address 2009scape's own
launcher ships as its "Live server" profile. Nothing else has to be started here;
an account is created from the client's login screen.

To use a server on this machine instead, set `ip_management` and `ip_address` to
`127.0.0.1` in the data directory's `config.json` and start it first:

```bash
cd 2009scape-master/Server
../../rt4-client-master/.tools/jdk-11/bin/java \
  -Dnashorn.args=--no-deprecation-warning \
  -jar ../builddir/server.jar
```

`builddir/server.jar` comes from `cd 2009scape-master && ./build -qg`. A cold
start takes about 3 minutes, a warm one about 6 seconds. Wait for port 43595.

Then, in a second terminal:

```bash
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :shell:runShell
```

`runShell` runs until you close the window. Two optional flags:

* `-PsmokeMs=600000` - add an auto-exit after N ms (only unattended runs want this).
* `-PdebugLayout=true` - print `adapter/parent/canvas/window` sizes on resize.
* `-PdebugXp=true` - print every game state the XP tracker sees, and why a stat
  update is or is not counted.
* `-PdebugChat=true` - once a second, print the chatbox lock, whether the input
  line is listening, the prompt text and every component taking keys.

There is no auto-exit unless you pass `-PsmokeMs`, so the window stays up while
you log in and play. Run this in its own terminal; Ctrl+C stops it.

The plain RT4 client, without the 9Lite shell, is `./gradlew :client:run`
(Ctrl+C to stop). Both need the server below running first, or the client shows a
connection error on the login screen.

Any username works (`use_auth=false`); the password is not checked. The
character starts in Tutorial Island. To skip it: right-click **Skippy** in the
start room -> **Talk-to Skippy** -> the skip option. Then talk to the Magic
Instructor and leave the island, which teleports you to Lumbridge.

The window opens at 796x503, which collapses the sidebar to its 31 px toolbar.
Resize the window once after launch to get the full 242 px sidebar.

## AppImage

`tools/build-appimage.sh` builds a self-contained AppImage: the shell, the RT4
client, every runtime jar, a jlink'd Java 11 runtime and a bundled Xvfb (for
machines with no display, used when `DISPLAY` is unset), with the 9Lite icon,
desktop entry and AppStream metadata.

```bash
cd rt4-client-master
./tools/build-appimage.sh                       # ../9Lite-1.5.0-x86_64.AppImage
./tools/build-appimage.sh /tmp/9Lite.AppImage   # or a chosen path
```

It needs a JDK 11 at `.tools/jdk-11` (or `NINE_LITE_JDK`). The first build
downloads appimagetool into `.tools/appimagetool` and runs it extracted, so FUSE
is not required to build.

`tools/selfcheck.sh <image>` runs the shell's offline checks against the image you hand
it - it does **not** rebuild it. Rebuild after any client or shell change, or the checks
pass on a binary that predates it: measured in step 317, the 10:55 image carried none of
the 13:34 tab work and `selfcheck` passed anyway.

The AppImage runs from `~/.9lite`: on first start it creates that directory and
copies the bundled `config.json` and `xteas.json` into it, and the client keeps
`9lite-config.json` and plugin data beside them. Verified from an empty `$HOME`:
the process runs the bundled JRE (`.../usr/lib/9lite/jre/bin/java`, no system Java
needed) and reaches the world with keys taken from the seeded `xteas.json`
(`docs/PROGRESS.md` step 260). Set `NINE_LITE_DATA_DIR` to use another directory, as
the headless runs do. On the first start from a fresh folder the copied
`config.json` comes with a `9lite-first-run` flag, and the shell opens a dialog
asking which server to play on before the game starts; Save writes the answer
into `ip_management` and `ip_address` and removes the flag, Skip keeps the
bundled live address (step 853). Create an empty `9lite-first-run` file in the
data folder to see the dialog again.

**The bundled config points at `play.2009scape.org`** (game 43594, JS5/WorldList
43595) - the live 2009scape server, changed in step 279; before that it pointed at
this machine, so a fresh install connected to nothing. A fresh install now loads the
cache and reaches the login screen (measured from an empty data directory). Point
`ip_management` and `ip_address` at `127.0.0.1` in the data directory's
`config.json` for local testing. If the address is wrong, the window title names the
host it could not reach (step 276); the background is `docs/QUESTIONS.md` #11.

Run the AppImage directly (mark it executable first; it mounts itself with
FUSE), or set `APPIMAGE_EXTRACT_AND_RUN=1` on systems without libfuse2.

## Run headless (unattended testing)

`tools/vx` runs one command inside the `xvfb` distrobox container on `:99`, with
software GL:

```bash
tools/vx env JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :shell:runShell -PsmokeMs=600000
tools/vx xdotool mousemove 100 100        # any test input
tools/vx import -window root shot.png     # screenshots
```

Never run `xdotool` or `import` outside `tools/vx`: that would drive the real
desktop. Software GL cannot answer GPU questions (see "Known issues"); for those,
`tools/vx-gpu` runs the same kind of command against a headless compositor that
renders on the host GPU, with nothing shown on the desktop:

```bash
tools/vx-gpu glxinfo -B        # OpenGL renderer: NVIDIA GeForce RTX 4090
tools/vx-gpu shot /tmp/hd.png  # whole X screen, already rotated upright
```

The shell also runs offline checks with no window, which print what they measure
and exit 0 when they pass:

| flag | what it asserts |
|---|---|
| `--xp-tracker-test` | XP tracker config and state round-trip |
| `--keyremap-test` | chat lock, WASD remap, Enter and backspace |
| `--progress-bar-test` | the XP bar's font metrics and bounds, writes a PNG of the bar |
| `--camera-test` | middle-drag yaw/pitch, speed and invert scaling, off-viewport no-op, right-click cases |
| `--input-cancel-test` | Escape cancels an open chatbox input box and ignores a hidden one |
| `--config-panel-test` | the config file is written and read back |
| `--config-self-test` | the shell's own settings round-trip (`lockWindowSize`, `uiWindowOpacity`, `rememberScreenBounds`) |
| `--config-items-test` | how many of the Configuration tab's options this build reads: prints `total`, `shown` and `hidden` with both lists (19 shown, 15 hidden since step 291) |
| `--infobox-test` | the infobox overlay's settings resolved through `ConfigManager`: box size, its clamp, the text outline flag, the vertical layout, the background colour and the tooltip position (steps 286-291) |
| `--overlay-mouse-test` | the press plumbing behind click-to-dismiss: registration order, first claim wins, an unclaimed press falls through, and an empty layer never claims (step 293) |
| `--infobox-click-test` | the column geometry behind click-to-dismiss: which box a canvas point falls in, both layouts, a larger size, the 1 px gap and an empty column (step 294) |
| `--error-popup-test` | the dead-server popup: it builds with the headline it was given, names the host in its detail, and packs to a usable size (step 302) |
| `--host-dialog-test` | the first-run server dialog: it builds and packs, Save refuses a blank or bad host, a good host is written to `ip_management` and `ip_address` with the other keys kept, Skip keeps the config, and the `9lite-first-run` flag is removed by both (step 853) |
| `--infobox-preview [n]` | not a test: puts `n` (default 3) synthetic boxes in the infobox column and keeps running, so the column's geometry and colours can be measured on a screenshot (step 288) |
| `--icons-test` | each plugin's sidebar icon and its pixel size and colour count |
| `--tile-test` | the tile indicators' resolved settings, and that a fight drops the destination flag |
| `--ground-items-test` | the ground item amounts the shell is told: two chickens on one tile, one taken, an amount rewritten in place, a second item type, an emptied tile, a region shift and a new session (step 410) |
| `--bank-value-test` | the Bank Value totals, formatting and title settings |
| `--shiftdrop-test` | the row a shift click runs is the menu's own Drop (food lists Eat, Use, Drop), the tooltip and cursor follow it, and a menu with no Drop keeps the old second row |
| `--itemstats-test` | where the item tooltip goes: beside the pointer both ways, flipped and clamped at the canvas edges |
| `--plugin-test` | plugin defaults, config-to-`GlobalConfig` propagation, disable/enable persistence |
| `--plugin-toggle-test` | every registered plugin starts and stops without throwing (0 failures) |
| `--boss-timer-test` | the 13-boss timer table, shared boss ids, respawn ticks and icons |
| `--fight-caves-test` | the Fight Caves wave table, next-wave text and finished transitions |
| `--god-wars-test` | God Wars factions, boss ids, overlay counts, protection, altar timer and chambers |
| `--corporeal-test` | Corporeal Beast ids, lair bounds, stomp detection, 0:48 respawn timer, spirit shield pieces and state resets |
| `--torment-test` | Tormented Demons ids, protection and attack styles, arena bounds, spawn tiles, shield and prayer state, dragon gear and resets |
| `--dagannoth-test` | Dagannoth Kings ids, styles and immunities, lair bounds, spawn tiles, kill messages, timers, positions, gear and resets |
| `--kalphite-queen-test` | Kalphite Queen ids, protection, lair bounds, spawn tile, kill message parser, gear counts, phase, timer and reset state |
| `--fullscreen-test` | F11 fullscreen fills the screen and restores the window bounds |
| `--doorkicker-test` | the door kicker's held state after a kick |
| `--swapper-test` | the menu entry swapper's chosen left-click row |
| `--server-debug-chat-test` | the server's debug dumps are dropped from chat and real lines are kept |
| `--quest-sheet-test` | the quest sheet's title and step text |
| `--quest-place-test` | quest place names and the floors they are on |
| `--quest-filter-test` | the quest list's filters and status words |
| `--quest-sort-test` | the quest list's sort orders |
| `--quest-mark-test` | the quest helper's marked steps |
| `--quest-helper-test` | the quest helper's guides, steps and auto-steps |
| `--quest-arrow-test` | the quest helper arrow's screen angles and edge placement |
| `--press-text-test` | word splitting and folding for dialog and interface labels |
| `--search-escape-test` | Escape closes the search panels |
| `--tab-reply-test` | Tab opens a private reply to the last private sender |
| `--wheel-zoom-test` | the wheel zoom's notches and the camera target they move |

`tools/selfcheck.sh` runs the shell checks in one command, plus the six documentation
checks, and exits non-zero if any fails. Those six are
gen_settings.py --check (`SETTINGS.md` is generated), check_plugins.py (every registered plugin
appears in `PLUGINS.md`), check_screenshots.py (every `screenshots/*.png` the docs name is on
disk - one historical reference is allowed for, see step 298), check_guide_lines.py (every guide
phrase is in the server's text), gen_screenshot_index.py --check (keeps
`docs/SCREENSHOT_INDEX.md` in step order) and `tools/killtest --list`. The script also runs five
bot-specific shell checks that are not listed here. **Pass the AppImage** - `tools/selfcheck.sh
../9Lite-1.5.0-x86_64.AppImage` - or the shell checks are skipped with
`shell checks skipped: no AppImage given and none at the repo root`, because the
script looks at its own repo root and the release AppImage sits one level above
it. The last recorded full run against that artifact was in
`docs/PROGRESS.md` step 410; rebuild the AppImage and rerun the script after later
changes. Write it that way: run the script from the repo root
and *do not* wrap it in `tools/vx` - it wraps each check itself, and a nested
`tools/vx` makes every one of them fail. They assert plumbing, not rendering: a
passing check says a setting reaches the client or that a rectangle was computed,
never that it looks right on screen.
Pass `-D9lite.debugInv=true` (through `JAVA_TOOL_OPTIONS`) for the inventory
probe, which prints the pointer position, the inventory's measured absolute
origin and its slot rectangles, and `-D9lite.debugInvGrid=true` to outline the
backpack's slot grid over the game view. `-D9lite.debugJs5=true` adds the
checksum line for a cache group the client could not unpack - a failed group is
recoverable, so it normally prints one `Js5: group N would not unpack` line and
carries on with an empty file for that region. `-D9lite.debugClick=true` prints
what each click resolves to - pointer position, the menu it built, and the chosen
entry's action and component id - and any component click the client sends to the
server. A click that lands on nothing shows as `menuSize 1 ... op=Cancel`. It also prints, per
component op, `Button: <interface>/<child> child <slot> op <n> opBase <word>` for what is sent
to the server, and `Open: interface <id> into <interface>/<child> type <n>` whenever an interface
is opened into a slot - so a click that ends up opening nothing shows as a `Button:` line with
no `Open:` after it. The same
flag prints `Hover: <interface>/<child> type <t> at <x>,<y> <w>x<h> clipped ... active`,
once per component, for whatever the pointer is over: that is how a component can be
named and located without guessing coordinates (a working button is `type 5`, while a
container is `type 0`).
The side panel opens on the tab you last had open: the tab is saved in `9lite-config.json` under `runelite/clientTab` (a tab index in the game's own tab order) and read back at startup, so it survives a relaunch. A saved tab the server does not open - summoning on 2009scape - falls back to the inventory.
`-D9lite.debugHover=true` prints only the frames where the item stats panel appears or disappears, with the reason it was left out (`Hover: item stats off (backpack age 2) at cycle 5647`) - how the second cause of its flicker was found in step 355. `-D9lite.debugMenu=true` prints the menu entries the hover text is built from, once per change (`menu entries: size=9`, then one line per entry with its action, key and int arguments) - how the bank's slots were found to be component options in step 392. `-D9lite.debugWheel=true` prints every wheel notch the client receives, every read of it and every frame the camera acts on it (`Wheel: event 1 pending=1`, `Wheel: read 1 pending=1`, `Wheel: handle 1 consumed=false mouse=158,151 over=true zoom=1.0 target=1.0` - the handle line shows the state *before* the notch is applied), which is how the lost notches in step 353 were measured.
`-D9lite.debugInterface=<id>` (or `=all`) dumps every child the cache defines for one interface
when it loads (`Interface: 744/129 type 3 at 0,0 0x0 overlayer ... hidden ... if3 ... clientCode ...
handlers ...`), and `-D9lite.debugInterfaceLive=<id>` prints the children that actually have a
size - once a second - while that interface is being processed. The cache stores no geometry
for a frame's children (all 434 of interface 744 load at `0,0 0x0`), so the live dump is the one that shows where a component ends up after the CS2 scripts have laid it out.
`-D9lite.debugInterfaceText=true` adds each child's own text and each child's own options
(`text ... [0] Options [1] Close ...`) to those lines, which is how an interface is recognised
without a screenshot. `-D9lite.debugShowTabs=true` clears the `hidden` flag on the game's tab
buttons (interface 548 in fixed mode, 746 in resizable), which is what made the strip clickable
while the tab slots were still unmapped - measured: the Options tab at canvas `676,480` resolves
to `op=Options`, `arg2=35913752` (`548:24`). It is no longer needed: showing a tab slot draws the
strip. `-D9lite.debugShowSlot=<child>` shows one of the frame's fifteen tab slots and hides the
rest, and only touches the frame's own children (fixed `548/83..97`, resizable `746/93..107`).
`-D9lite.debugFrame=true` prints those slots once a second,
`Frame: 548/94 at 0,0 190x261 hidden false if3 true open 261 [0] Options`, which names every slot
from the client's own state instead of from a picture; the server opens tab *n* into child
`83 + n` (`InterfaceType.TAB`). `-D9lite.debugRunScript=<id>[:<int>]` runs one cache client script
once after login (`115:11`, for example), which is the script 2009scape uses to switch tabs
server-side (`InterfaceManager.setViewedTab`). `-D9lite.debugLoadInterface=<id>` loads one
interface after login and dumps it, so an interface the server only opens in another window mode
can still be inspected - `746` is the resizable frame. `-D9lite.debugTab=<option>` selects tabs
the way a click on their buttons does (`Options,Friends`, one every three seconds) and prints the
slot each resolves to; resizable mode is reachable headless with `{"graphics":{"resizableSd":
"true"}}` in the config file given to `-D9lite.config` (`docs/PROGRESS.md` step 320).

Tab clicks are handled by the client, not the server: a click on a tab button shows that tab's
frame slot (`Tab: Options -> 548/94` under `-D9lite.debugClick`), and the client opens on the
inventory, the tab the server itself starts on. A tab click produces no `Open:` line because
2009scape never answers one - all of the tab interfaces are opened into their slots at login. `-D9lite.debugOpenInterface=A-B` walks candidate
interfaces into a tab slot one every two seconds, logging `DebugOpen: <id>`, and
`-D9lite.debugOpenParent` sets that slot (a packed interface/child id, default `48889985`); the
scanner is how `Options` was found to be interface 261.
`-D9lite.debugGround=true` reports the ground-items plugin's lifecycle (start, painter
registered, shut down), its collected item count whenever that count changes, the
first item's tile in the same line, and - at most once a second - every label it
draws, with the projected point, the colour and the text width.
`-D9lite.debugWalk=true` traces walking: `WalkTick:` once a tick while the body,
`xFine/yFine`, `movementQueue[0]`, the queue length or the animation changes (and
every tenth tick while nothing does), `WalkServer:` for each inbound position
correction, `WalkClamp:` when an entity or the local player is reset for being
outside the scene, and `WalkDbg:`, `CamShift:` and `Ping:` on their own events.

Clicking the game's tab row (the horizontal icon strip along the bottom right):
the client's pointer coordinates are the window's minus its position, so with the
window at 100,100 a click at screen 745,583 is client 645,483. The strip is
interface 746; the quest list is child 43 (`arg2=48889899`), clan chat child 51
(`arg2=48889907`). Between two icons the click hits nothing and the menu is
`Cancel` - that is what a "tab click does nothing" most often was.

## Plugins

Plugins are toggled in the Plugins panel (the top-right icon next to the gear).
The panel is RuneLite's: a search box at the top that filters by name, description
or tag as you type, then one row per plugin with its settings gear and an on/off
switch. Each plugin with a panel adds its own sidebar entry while it is enabled,
and its settings open by clicking its row. Enabled plugins receive `GameTick`,
`GameStateChanged`, `StatChanged`, `ChatMessage`, the menu events
(`MenuEntryAdded`, `MenuOpened`, `MenuOptionClicked`), `NpcSpawned/Despawned` and
`ItemSpawned/Despawned` from `Rt4EventBridge`, which forwards the client's own
game tick, menu, chat and world packets.

`--event-log` on the shell's command line prints every bridged event, for
checking the bridge against a real game: `game-tick`, `stat`, `game-state`,
`chat`, `menu-entry`, `menu-opened`, `menu-click`, `npc-spawn`, `npc-despawn`,
`item-spawn` and `item-despawn`. A logged-in minute prints about a hundred
`game-tick` lines, so filter the output rather than reading it.

The plugin set has 59 plugins, listed with their panels, settings and status in
`docs/PLUGINS.md`: Account, Agility, Anti Drag, Bank Organizer, Bank Placeholders,
Bank Value,
Barrows, Boosts Information, Boss Timers, Camera, Chat Filter, Chat Notifications,
Clue Scroll, Combat Level, Commands, Corporeal Beast, Custom Cursor, Dagannoth Kings, Door Kicker, Drops, Entity
Hider, Farming, Fight Caves, Fishing, God Wars, GPU, Ground Items, Ground Markers,
Hunter, Idle Notifier, Interact Highlight, Inventory Tags, Item Charges, Item
Stats, Kalphite Queen, Key Remapping, Logout Timer, Loot Tracker, Menu Entry Swapper, Metronome,
Minimap, Mining, Movement, Notes, NPC Indicators, Player Indicators, Quest Helper,
Regeneration Meter, Screenshot, Shop Stock, Slayer, Status Bars, Tile Indicators,
Timers, Tormented Demons, Woodcutting, XP Drops and XP Tracker.

Recent plugin work: Bank Organizer adds **Sort** and **Unsort** buttons to the bank and an on-by-default **Auto Sort** setting: after one Sort click, new bank items go to their sorted tab and position without clicking Sort again (step 825);
Sort puts every item into its category tab, keeping only misc, quest and random-event
items in the main tab (with currencies always first there, ordered by use: Coins,
Tokkul, Castle wars ticket, Archery ticket, Agility arena ticket, then other
tickets/tokens). Weapons come before armour, weapons order by type then material
tier, and armour by piece (full helm, med helm, platebody, chainbody, platelegs,
plateskirt, gloves, boots) then material tier. Every other tab groups by skill item
kind, puts the skill's tools first and orders each group by level to obtain, for
example pickaxes, rune essence, pure essence, ores, then bars in Mining &
Smithing. Summoning items are
grouped in tab 8 (charms, pouches, scrolls, spirit shards, potions) by Summoning
level. A live sort of the full cache item list (step 789) moved 410 more skill,
food, herblore and gear items out of the main tab, leaving 1694 misc, quest,
POH and random-event items there. Unsort returns every item to the main tab. Slayer, Barrows, Hunter, God Wars, Corporeal Beast, Tormented Demons and Fight
Caves have panels
and overlays (see `docs/PLUGINS.md` for live-check status). Bank Placeholders
keeps a refilled item in its tab and visual slot, and a cross-tab drag updates on
the first drag. Ground Items puts hidden items at the bottom of the menu, and
taking one of two ground piles of the same item leaves the other pile. XP Tracker
keeps kill XP samples per target NPC, and every panel plugin has its own sidebar
icon.

The **Commands** panel sends the server's own `::` commands from the sidebar. It
matters because the chat line is not always there: the tutorial and dialogs
replace it, which is exactly when a test character needs a teleport. The panel's
field takes anything the chat would (`to varrock`, `tele 3222 3217 0`, `item 995
1000`), and below it is the server's `::to` list, one button per destination,
generated from `ServerConstants.TELEPORT_DESTINATIONS` by
`tools/gen_teleports.py`. Commands go through the same `rt4.Cheat.execute` path
the chatbox uses, on the client's own thread, so the server decides what is
allowed: on the local test world, where new players are admins, they work.

### Overlays

Plugins that draw on the game view (Ground Items, Tile Indicators) paint through
`net.runelite.client.plugins.overlay.OverlayLayer`. RT4 renders into a
heavyweight OpenGL canvas, so a Swing panel stacked over it would be hidden:
the client calls `LiteHooks.drawOverlays()` from inside its frame instead, after
the interfaces are drawn and before the buffer is presented, and the layer draws
there with the client's own rasterisers and pixel font, clipped to the 3D
viewport.

`OverlayGraphics.project(xFine, yFine, height)` is the world to screen step. It
uses the client's own projection (`ScriptRunner.projectToScreen`, the method its
overhead text and hint arrows use), so a marker lands on the pixel the game drew
that tile at, at any camera angle, zoom or window size; it returns null for a
point behind the camera or outside the game view.

Two limits of what the client can supply, not of the primitives: there is no
price table, so Ground Items has high-alchemy values (`ObjType.cost`) and no GE
prices, and the 2009 protocol carries no item ownership or despawn timer, so
those settings exist but cannot change what is drawn. The amounts it counts are
the client's own per-tile deltas, so taking one item from a stack of two leaves
one (step 410). Tile Indicators still
draws an outline without RuneLite's translucent fill (no polygon fill yet).

## Settings

Settings live in `client/9lite-config.json` (JSON; the working directory when
run through Gradle is `client/`). They can also be changed in the shell's
Configuration panel (the gear at the top right), and changes persist.

```json
{
  "graphics": {
    "msaaSamples": "MSAA_8",
    "anisotropicFiltering": "X8",
    "fpsLimit": "0",
    "vsync": "true",
    "resizableSd": "false",
    "showStats": "true"
  }
}
```

Anti-aliasing and anisotropic filtering are enum names, not numbers: the renderer
only understands powers of two, and a number the dropdown cannot produce used to be
silently rounded by the renderer anyway. A value it does not recognise is ignored and
the option keeps its default. `docs/GPU.md` covers the graphics group in full.

Delete the file to return to defaults, or delete one group to reset just that
plugin.

**The full list is `docs/SETTINGS.md`**: every option, its key in the config file
and its default, one table per group, generated from the `@ConfigItem`
interfaces by `tools/gen_settings.py` (`--check` fails when it is stale). It
replaced the hand-written tables that used to be here, which had drifted to
three groups while the tree had thirty-six.

**The plugin list is checked the same way.** `python3 tools/check_plugins.py`
reads the plugins `LitePluginManager` registers, takes each one's
`@PluginDescriptor` name, and exits non-zero if any of them is missing from
`docs/PLUGINS.md`. It exists because step 176 found four plugins registered and
undocumented, which nothing had caught. `--plugins-md PATH` points it at another
copy, which is how the check is tested.

### Chat

With `textChat` on (the default), Enter and a left click on the chatbox input
line both focus the text line, the way RuneLite's chatbox does, and Enter sends
the message or closes an empty line. Quick chat is only reachable from the
menu on that line ("Public Quick Chat" / "Clan Quick Chat"). With `textChat`
off, the game's own behaviour is back: Enter opens quick chat, and the line's
click is left to the game.

The server's own debug dumps never reach the chat box. An account with the
test world's `debug` attribute (`::debug`) is answered with the server's packet
dumps - `[IF ACTION]`/`[SCENERY INTERACT]`/`[NPC INTERACT]`/`[ITEM INTERACT]`
header, a few body lines, a dashed close - and `rt4.ServerDebugChat` drops those
blocks in `Chat.add` before any chat filter or plugin sees them (step 352). A
one-line dump loses only its line, and any other line ends a block, so a dump
that never closes cannot hide real chat (step 352). Not every debug line comes in
a block, though: the interaction handlers also print bare lines with no header -
`Handler=SmithingPlugin, used item=...`, `Received interaction request Smelt`,
`Option handler being used=...`, `Using item handler ...` - and the three-line
`Unhandled use with interaction:` / `Used:` / `With:` family. Those are dropped by
their own prefixes as well (step 361), along with the rest of the vocabulary the
server's debug calls use around the map - a scenery lookup that failed, a handler
that fell through, a pulse or bot line, `[MIME_DEBUG]`, `[AntiMacro]` - and the
block rule now also closes on a `====` divider, which a couple of dumps use.
Messages such as `You have 3 targets left.` are kept, and so is the command
system's own feedback: a line your `::` command produced arrives with a `-->`
marker, which no debug call uses, so it still reaches the chat box (step 362).
For our own sessions, `-D9lite.serverDebugChat=true` shows everything again.

### Graphics and camera notes

The options themselves are in `docs/SETTINGS.md`; what they mean in this client:

* **Anti-aliasing** is a clean sample count (0, 2, 4, 8, 16), clamped to what the
  driver grants, and applies at the next graphics start.
* **Anisotropic filtering** is clamped to `GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT` and
  skipped when the extension is missing.
* **FPS limit**: 0 follows the monitor refresh, -1 is uncapped, anything else is
  a target; **VSync** sets `glXSwapInterval`.
* **Draw distance** and **Scene size** go together: nothing is clipped beyond the
  loaded scene, so a large draw distance simply stops the corners being clipped
  while scene size decides how much exists to draw. Scene size is also charged
  against the heap: a size whose estimated cost (1.4 GB plus about 23 KB a tile)
  would need more than 60% of the JVM's maximum heap is refused with a log line
  naming both numbers - measured at 63 chunks on a 3 GB heap,
  `GPU: scene 63 chunks needs about 7.4 GB, this heap allows about 1.9 GB -> 17
  chunks`, with the 17-chunk scene then built. The default 17 is never gated
  (`docs/PROGRESS.md` step 280).
* **Resizable SD** makes standard detail fill the window instead of the fixed
  765x503 frame; HD always resizes.
* The camera's mouse options carry RuneLite Camera plugin's names, defaults and
  behaviour (`net.runelite.client.plugins.camera`): a middle-button drag uses the
  game client's own deltas (Jagex's mouse-motion script 4731, which RuneLite
  drives through `setCameraSpeed`, `setInvertYaw` and `setInvertPitch`), two yaw
  units and one pitch unit per pixel times Camera speed, with the world following
  the cursor.

## What to check on a real GPU

Software GL under Xvfb cannot answer any of this; it must be run on the real
display:

1. **HD** - Graphics Options on the login screen -> "High detail". The login
   scene should render with lighting, shadows, fog and water, and no crash. The
   same screen is in game, behind the Options tab's monitor button, and switching
   there needs no confirmation (measured, `docs/PROGRESS.md` step 330). All four
   buttons - SD, HD (High detail (small)), HD (High detail) and HD (High detail
   (fullscreen)) - were clicked in game on the 4090 rig (step 331) and each stored
   its mode in preferences byte 14 as `00`, `01`, `02`, `03`; fullscreen took the
   panel's 800x600 default. In the tutorial the side-panel button strip is empty
   except the step's own tab, because the server removes the tabs on login
   (`hideTabs`, step 331), so open Graphics Options from a finished character.
2. **Anti-aliasing** - set 0/4/8/16 and look for stair-stepping on roof edges and
   fences. The log prints `MSAA: driver offers ...` and `MSAA: requested Nx,
   granted Mx`.
3. **Anisotropic filtering** - walk along a long path or the river bank and
   compare off vs 8x/16x. The log prints `Anisotropy: requested Nx, using Mx
   (driver max ...)`.
4. **FPS limit / VSync** - the log prints `FPS: <target>, monitor <n> Hz, vsync
   on|off` for the value in use. Compare 0, 60, 144 and -1.
5. **Resizable SD** - Graphics -> Resizable SD on, log in, resize the window; the
   SD canvas should fill it. Turn it off and it returns to 765x503.

## Known issues

* **The Loot Tracker guesses the source of a drop.** The server never says which NPC dropped what, so a
  kill is inferred from the NPC list and a record takes that NPC's name only when the loot is picked up
  within about fifteen seconds of the kill (step 390, measured end to end in step 391: one `Man` kill, its
  coins and its bones, both records named `Man`). A pickup with no kill behind it is titled `Loot`, and two
  kills close together credit the later one. Loot taken from a tile that still holds another item is
  reported since step 390 (`SceneGraph.setObjStack`); before that such a pickup was not recorded at all.
* **A dead server shows why and keeps retrying.** Since step 736 the line under the loading bar
  reads `Cannot reach server, retrying...` when the update server is unreachable, while the client
  keeps retrying `openSocket` instead of stopping on `js5connect`/`js5io`. The popup and window title
  from steps 276 and 302 still name the host, and the log carries `ip_management` and `server_port`
  from `config.json` plus `error_game_<name>`. Changing the host on the loading screen is
  `docs/QUESTIONS.md` #12. Terminal update errors (out of date, crc, full) still stop the client.

* **Monitor refresh on Wayland** comes from `xrandr` rather than AWT, which
  reports 60 Hz for every XWayland screen whatever the panel is doing; the `FPS:`
  line says which answered (`monitor 144 Hz (xrandr)`). 60 Hz is assumed only when
  neither can answer, as on Xvfb. Verified at runtime on the real panel: a GPU
  session printed `FPS: 144 fps target, monitor 144 Hz (xrandr)`
  (`docs/PROGRESS.md` step 189).
* **HD "small" is 800x600** inside a 765x503 canvas; the game scales it to fit.
  HD (full) was seen at a 2529x1366 canvas on the 4090 (step 189); other window
  sizes are unverified.
* **Black patches in the Varrock sewers.** At (3237,9858) the 3D view is mostly black while the
  minimap still draws the corridors. The log names the cause: `Scene: 7 loc files read, 2 empty, 0
  missing (regions 49,155; 50,155)` beside `Js5: group N would not unpack`. All nine regions had
  keys (`0 missing`) and 11,934 locs were placed, so this is landscape data the client cannot decode,
  not the renderer: the Dwarven mine at (3019,9844) renders walls, floor and props correctly in the
  same run. Missing tiles are drawn as the black background. Same family as the bare-floor regions in
  `docs/PROGRESS.md` steps 198-199. Client-side there is nothing to fix; whether the server's cache
  holds those groups under a different revision is a server-side question, and `2009scape-master/` is
  read-only here.

* **The client's own hover text covers the top-left overlays.** Hovering anything
  draws the client's option text at the top left of the view (`Walk here / Rune
  battleaxe / 3 more options`, `Fishing spot / Player / 2 more options`) and it
  lands on the status bars (Hitpoints, Prayer, Run energy) drawn there. RuneLite
  has the same collision at the same corner, so this is left as it is; moving the
  status bars is the fix if it bothers you.

* **The old "ground item price labels" entry was wrong** and is replaced above.
  Checked in game: the item tooltip is not at the top left at all - hovering an
  occupied slot draws it left of the backpack (`Rune battleaxe / Value: 41,600 /
  High alch: 24,960 / GE: 24,960`), and ground-item labels are projected per tile
  over the item, not into a corner. Ground labels themselves do paint: a fresh
  profile at Lumbridge drew `Bones (GE: 1 gp) (HA: 1 gp)`, `Raw beef (GE: 5 gp)
  (HA: 2 gp)` and `Bronze bolts (GE: 2 gp) (HA: 2 gp)` over the items, in the
  default profile (`docs/PROGRESS.md` step 249;
  `docs/screenshots/phase4-live-gpu-stats.png`). The earlier "no label" attempt
  dropped a Rune battleaxe by hand and drew nothing; the labels seen here are for
  items the client itself saw spawn.

* **Item stats over the bank covers its storage slots since step 392** (steps 277, 388).
  Hovering an item in the inventory while the bank is open draws the same four lines as the
  backpack (`docs/screenshots/bank_item_stats_hover_388.png`): with a window open the client stops
  drawing the backpack's interface 149 and lays out the window's own copy instead, so the overlay
  looks up whichever type 2 component the pointer is actually over. Two other things were in the
  way and are fixed: the layout stamp is not a freshness signal (a whole interface is a cached
  raster - with the bank open the backpack's stamp was 463 cycles old while it was plainly on
  screen), and the client keeps no hover slot there because its own hit-test runs inside the
  covered backpack. **The bank's own slots** are not a type 2 grid at all: they are listed as a
  component's own options ("Withdraw-1 Coins"), whose entry carries the row's text and no item id.
  Since step 392 the panel takes the subject of the option the hover text is showing
  (`MiniMenu.hoveredInterfaceSubject`) and resolves it to an item by name, so a bank slot shows its
  four lines (`docs/screenshots/bank_item_stats_coins_392.png`,
  `docs/screenshots/bank_item_stats_bones_392.png`). A shop's stock uses the same path and was
  verified live at the Lumbridge General Store in step 744 (`Empty pot / Value: 1 / High alch: 1 /
  GE: 1` on hover).

* **Fifteen of the Configuration tab's 34 options are hidden because nothing reads them.** Step 283
  audited every option against the code; the ones with no consumer carry `hidden = true` instead of
  appearing as switches that do nothing (steps 284, 286, 287), and `--config-items-test` prints the split:
  `total=34 shown=19 hidden=15`. What is hidden: all nine notification options, all four font choices,
  the item-price toggle and the drag hotkey. Each one comes back the day something consumes it.
  Tooltip position is no longer one of them: step 291 wired it into the infobox tooltip, and step 295
  measured both placements on screen.
* **The four Overlay settings were measured on screen** (steps 288): three preview boxes at the defaults are 35 px squares on a 36 px pitch in one row, brown (`70,61,50,156`); with size 45, vertical and an opaque red the pixels are three 45x45 rectangles in a single column with 1 px gaps, pure `(255,0,0)`, and the text outline turns black pixels in the text band from 14 to 102. See
  `docs/screenshots/phase5-infoboxes-default.png` and `...-vertical-45-red.png`.
* **The four Overlay settings only change the infobox column (and its hover tooltip).** Infobox size (an
  int held to 20-64 px; RuneLite passes it through unchecked), outline infobox text (a one pixel black halo
  instead of the font's shadow), display infoboxes vertically (one per row instead of four across) and
  overlay colour (the box background **and the hover tooltip's**, default `70,61,50,156`) are read by
  `InfoBoxOverlay` from `RuneLiteConfig`. The in-game interfaces draw with the game's own font renderer and
  ignore all four, and this build's own panels (item stats, XP tracker) keep their own backgrounds.
* **Escape closes the window you have open** (step 388) and **cancels a chatbox input box**
  ("Enter the amount:", name or string prompts, the Grand Exchange search; live-checked in step
  755): it runs the component's own `onDialogAbort` script, sends a zero count reply for
  interface 752:5, closes the current window with the same close the X button sends, or on a
  side tab returns to the inventory. It does not fire while you are typing in the chat line.
  When the window is fullscreen, Escape leaves fullscreen first and the game does not receive
  that key press (step 756: the key is consumed before the game sees it).
  Modelled on RuneLite, which closes the current interface on Escape; this client had no
  Escape handling at all before.
* **Clicking an infobox dismisses it** (step 290), as in RuneLite: the column claims the left press, the
  box is removed and the rest of the row shifts along. A press anywhere else is not claimed - the client
  handles it as if the hook did not exist - a ground click still walks the character (measured in step 296). `-D9lite.debugMouse=true` prints each press with its canvas
  coordinates and whether an overlay claimed it.
* **Infoboxes show a tooltip on hover** (step 289), placed under the pointer or above it according to
  RuneLite's *Tooltip position* setting (step 291), the text a plugin set with `InfoBox.setTooltip`, in a
  small panel under the right of the pointer on the box background colour - the same thing RuneLite's
  `TooltipOverlay` does. Three plugins set one today: *Boosts* ("Attack boost"), the stat-change timer
  ("Next buff change") and *Item charges* (the item name).

* **Infobox columns move and have their menu** (step 347). RuneLite's box menu is ported as far as this
  build allows: a right click on a box opens **Detach** and **Flip**, and a detached group also gets
  **Delete** - the same three entries RuneLite's `InfoBoxManager` puts in the client's menu. Detach moves
  the box, plus every box with the same name, into a column of its own; Flip switches that column between
  four across and one per row; Delete merges it back. Dragging a box moves its whole column, and the drop
  snaps to the nearest corner of the game view - top left, top right, bottom left, bottom right - clear of
  the minimap's column at the top right and of the tab strip at the bottom. Each column's corner and
  orientation are kept in the config (`infoboxoverlay` group, `corner_<layer>` and `orient_<layer>`, and
  `infoboxlayer` for which column a box belongs to) and restored on the next launch, which RuneLite does
  not do - it keeps no infobox position at all.

* **The box menu is in the client's own right-click menu** (step 348), which is where RuneLite puts its
  `OverlayMenuEntry` rows: right-clicking a box shows **Detach InfoBox**, **Flip InfoBox Group** and, on a
  detached group, **Delete InfoBox Group** above the game's own options, and clicking one runs it without
  anything being sent to the server (`rt4.MiniMenu.LITE_OVERLAY_MENU`, an action code the game does not
  handle; the row's number comes back through `LiteHooks.overlayMenuClicked`). The rows are added by
  `OverlayLayer.MenuEntryProvider` from `LiteHooks.menuChanged`, after the client has sorted the game's
  entries and before it draws the menu, so a player who moves the pointer off a box takes the rows with
  them. The client draws its menu from the last array entry down, so the rows are added back to front to
  read Detach, Flip, Delete; they sit under the game's own first row rather than above it, because the
  client's own sort has already run (`docs/screenshots/infobox_client_menu_348.png`,
  `...infobox_client_group_menu_348.png`, and the columns after a Detach from that menu,
  `...infobox_client_detach_348.png`). Step 347's overlay-drawn menu is gone.

* **The stock RT4 plugins are off everywhere, including a `:client:run`** (step 302). `loadPlugins`
  now defaults to `false`, in `GlobalJsonConfig` and in the shipped `client/config.json`, so
  `PluginRepository.Init` returns before it looks at `pluginsFolder`; nothing under `client/plugins/`
  is scanned, loaded or initialised. Before this the product loaded none of them, because the AppImage
  ships no `plugin.properties` and a normal data directory has no plugin folder, but a run from the
  repo loaded all nine - `KondoKit` (its "Loading Sprites" banner covered the login menu),
  `InterfaceDebugPlugin` (the `[DF ACTION]` / `RCMindex` chatbox dumps), `GroundItems`, `BasicInputQOL`,
  `ToggleResizableSD`, `TakeScreenshot`, `OverheadDebugPlugin`, `VarpLogPlugin` and `ChatboxHelmets` -
  together with upstream's xp-tracker panel and a startup HTTPS fetch of
  `https://cdn.2009scape.org/gedata/latest.json` (`docs/PROGRESS.md` step 253 caught the TLS sessions).
  The nine folders are still on disk; deleting 286 tracked files is a git call, and with the switch off
  nothing reads them. To load them again, set `"loadPlugins": true` in `client/config.json`.
* **A server that is not there now says so in a popup** (step 302). `Rt4EventBridge.fatalError` used to
  only put the reason in the window title (step 276); it now also opens `LiteErrorDialog`, which names
  the host it dialled, the `ip_management` / `server_port` keys to edit, and closes with a button. The
  title keeps the one-line reason, and the log keeps the host, the port and `error_game_<name>`.
  `--error-popup-test` builds the popup offline and prints its headline and size.

* **`F11` fullscreen works since step 393.** It was genuinely unimplemented before that: nothing in
  the shell asked the window to go fullscreen. `F11` now fills the screen, and while it is on the
  game's own resizable standard detail is switched on so the game fills the screen too (a bigger
  window alone left the canvas at 765x503 in the middle of black); your setting comes back with the
  window. The key is the new `Fullscreen toggle key` in the Window settings, plain `F11` by default,
  and `Ctrl+F11` stays the sidebar's. Measured headless: `--fullscreen-test` fills the screen and
  restores the bounds, and the live client went `fullscreen: on, display full-screen window,
  1280x800` then `fullscreen: off, back to 798x530` with the game drawn full-screen in between
  (`docs/screenshots/fullscreen_on_393.png`, `docs/screenshots/fullscreen_off_393.png`). A `Keybind`
  is stored as `keyCode:modifiers` (`122:0` for `F11`, `122:128` for `Ctrl+F11`), so hand-editing
  `9lite-config.json` needs that format or the default silently wins. **Not proved headless: a real
  `F11` press.** The virtual display reports a Ctrl bit on every function key (measured: `KEY
  code=122 mods=512`), so the live run used the same binding with that bit written into the
  config; your desktop is the check for the plain key. **Escape leaves fullscreen too since step
  756** (live-checked with the same `122:512` test binding: Escape logged
  `fullscreen: off, back to 806x533 at 237,134`).

* **HD on a real GPU was measured on 2026-12-04** (step 303, RTX 4090, driver 620.73.04):
  HD starts from a seeded profile (`Canvas: mode 0 -> 2`), the context reports
  `NVIDIA GeForce RTX 4090/PCIe/SSE2, GL 4.6.0`, and 4x MSAA is granted exactly as asked
  (`MSAA: requested 4x, using 4x`; the fbconfigs offer 2, 4 and 8, while `GL_MAX_SAMPLES`
  reports 32x). Anisotropy is `requested 4x, using 4x (driver max 16x)`. Resizing HD to
  1569x900 and back to 993x700 rebuilds the canvas with no exception and the overlays stay
  anchored, unscaled (`docs/screenshots/phase5-hd-start-rtx4090.png`,
  `...-hd-resize-1569x900.png`). In-world FPS is measured now (step 327): **105 fps median,
  9.5 ms mean frame, p99 11.7 ms** uncapped in the tutorial hut, unchanged when the canvas is
  resized from 765x503 to 1169x760, and **60.0 fps / 16.7 ms every frame** with the cap at 60.
  Still unverified on real hardware: the HD tooltip smear, F11 fullscreen and switching HD/SD
  from the in-game menu - all need input at the desktop, which headless runs avoid.
* **In world on the real GPU (step 304).** Logged in by hand-driven input on the desktop
  (`lite1litel` against the local server) and read the graphics readout: **96-102 fps** at
  1169x760 and 1200x760, HD, MSAA 4x of 4x, anisotropy 4x of 16x, 144 Hz cap, vsync off, in
  the tutorial hut; the status bars draw over the 3D view. Two findings: **F11 changes
  nothing** (no mode change, no log line, even with the canvas focused) and **Ctrl+F11 does
  not visibly toggle the sidebar**, so hotkeys do not act on the real display either; and the
  GPU stats readout had **no legible corner in resizable HD** - top right was under the
  minimap, top left under the hitpoints block, bottom left over the chatbox
  (`docs/screenshots/phase5-stats-corner-overlap.png`). Fixed in step 328: `TOP_LEFT` now asks
  `PanelLayout` for a slot like every other top-left panel, so the readout and the status bars
  stack instead of covering each other (`docs/screenshots/stats_corner_stacked_step328.png`).
  `TOP_RIGHT` was still crowded by the minimap's health bar and its icon column; step 346 moved the
  readout left of all of it (`docs/screenshots/stats_left_of_minimap_346.png`).
  Switching HD/SD from the in-game menu was not tested.
* **No plugin discovery, by design.** The owner's call (2026-12-08) is to keep it this way: no
  plugin directories and no jars dropped into the data folder. `LitePluginManager` is a hardcoded
  registry of
  the plugins this tree ships; dropping a jar into `~/.9lite` does not load it.
  The overlay layer exists (`plugins/overlay/OverlayLayer`, drawn from
  `LiteHooks.drawOverlays`), so plugins can draw on the game view.
* **Branding leftovers (partly fixed).** `RuneLiteLAF.getName()` and
  `getDescription()` now return "9Lite", the shutdown thread is "9Lite Shutdown"
  and the config dump header says "9Lite configuration"; those were the strings a
  dialog, a look-and-feel chooser or an opened config file would have shown. Still
  RuneLite's: the config *group key* `runelite` (renaming it would orphan every
  saved setting, so it stays) and the copied class names, which are attribution
  and not user-visible (`docs/THIRD_PARTY.md`).
* **Audio** fails on machines with no sound device (headless containers); the
  errors are harmless.

### Sidebar icons

Each plugin's toolbar button and its row in the plugin list carry that plugin's
own icon. Configuration and the XP tracker use RuneLite's own images (copied,
see `docs/THIRD_PARTY.md`); the rest are drawn for 9Lite. A plugin names its
icon with `@PluginDescriptor(icon = "/path.png")`; when that is empty, or the
resource is missing, `LiteIcons` draws one for the plugin instead, so a stripped
classpath still shows a button. `--icons-test` prints every icon's size and
colour count, which is how a copied PNG is told apart from a drawn fallback.
