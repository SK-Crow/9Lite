# 9Lite

The 2009scape RT4 client hosted inside RuneLite's real client window (`ClientUI`),
sidebar, config system and plugin base, rebranded **9Lite**. Camera and
graphics quality are exposed as RuneLite-style plugin settings.

Status: playable. SD and HD render, login and logout work, the camera works
inside the shell, and the GPU options are wired through to RT4's renderer. About
thirty plugins are in, with their panels, settings and overlays; `docs/PLUGINS.md`
has each one's state and `docs/SETTINGS.md` every option. Known gaps are listed at
the end, and unanswered questions in `docs/QUESTIONS.md`.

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

The client config (`client/config.json`) points at `192.168.0.16`, world 1, ports
43594/43595: the 2009scape server running on another machine on the LAN. Nothing
else has to be started here.

To use a server on this machine instead, set `ip_management` and `ip_address`
back to `127.0.0.1` and start it first:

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
client, every runtime jar and a jlink'd Java 11 runtime, with the 9Lite icon,
desktop entry and AppStream metadata.

```bash
cd rt4-client-master
./tools/build-appimage.sh                       # ../9Lite-1.0.0-x86_64.AppImage
./tools/build-appimage.sh /tmp/9Lite.AppImage   # or a chosen path
```

It needs a JDK 11 at `.tools/jdk-11` (or `NINE_LITE_JDK`). The first build
downloads appimagetool into `.tools/appimagetool` and runs it extracted, so FUSE
is not required to build.

The AppImage runs from `~/.9lite`: on first start it copies the bundled
`client/config.json` there, and the client keeps `9lite-config.json` and plugin
data in the same directory. Set `NINE_LITE_DATA_DIR` to use another directory.
The bundled config still points at `192.168.0.16`, so edit
`~/.9lite/config.json` to change the server.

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
desktop. Software GL cannot answer GPU questions (see "Known issues").

The shell also runs offline checks with no window, which print what they measure
and exit 0 when they pass. All ten were run against the release AppImage and
passed:

| flag | what it asserts |
|---|---|
| `--xp-tracker-test` | XP tracker config and state round-trip |
| `--keyremap-test` | chat lock, WASD remap, Enter and backspace |
| `--progress-bar-test` | the XP bar's font metrics and bounds, writes a PNG of the bar |
| `--camera-test` | middle-drag yaw/pitch, speed and invert scaling, off-viewport no-op, right-click cases |
| `--config-panel-test` | the config file is written and read back |
| `--config-self-test` | the shell's own settings round-trip (`lockWindowSize`, `uiWindowOpacity`, `rememberScreenBounds`) |
| `--icons-test` | each plugin's sidebar icon and its pixel size and colour count |
| `--tile-test` | the tile indicators' resolved settings |
| `--plugin-test` | plugin defaults, config-to-`GlobalConfig` propagation, disable/enable persistence |
| `--plugin-toggle-test` | every registered plugin starts and stops without throwing (42 plugins, 0 failures) |

`tools/selfcheck.sh` runs all ten in one command, plus the two documentation
checks, and exits non-zero if any fails. They assert plumbing, not rendering: a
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
server. A click that lands on nothing shows as `menuSize 1 ... op=Cancel`.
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

42 plugins are registered by `LitePluginManager` (counted by
`--plugin-toggle-test`) and listed with their
panels, settings and status in `docs/PLUGINS.md`: the camera and graphics options,
Ground Items, Tile Indicators, Interact Highlight, Status Bars, XP Tracker, Item
Charges, Boosts, Timers, Agility, Clue Scrolls, Entity Hider, Anti Drag,
Regeneration Meter, Custom Cursor, Minimap zoom, Combat Level, NPC and Player
Indicators, Chat Filter, Chat Notifications, Loot Tracker, Mining, Fishing,
Woodcutting, Farming, Quest List, Drops, Shop Stock, Commands, Notes, Screenshot,
Idle Notifier, Logout Timer, Key Remapping, Menu Entry Swapper, WASD movement,
Ground Markers and the Metronome.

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
those settings exist but cannot change what is drawn. Tile Indicators still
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
  while scene size decides how much exists to draw.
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
   scene should render with lighting, shadows, fog and water, and no crash.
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

* **A chatbox input box has no cancel key.** "Enter the amount:" (fletching X,
  bank Withdraw-X) is submitted with Enter; Escape does nothing, because the
  client has no Escape handler and the abort scripts only run when the server
  asks (stock 2009scape behaviour).

* **Monitor refresh on Wayland** comes from `xrandr` rather than AWT, which
  reports 60 Hz for every XWayland screen whatever the panel is doing; the `FPS:`
  line says which answered (`monitor 144 Hz (xrandr)`). 60 Hz is assumed only when
  neither can answer, as on Xvfb. Verified by parsing this machine's `xrandr`
  output, not yet by an HD session on the real display.
* **HD "small" is 800x600** inside a 765x503 canvas; the game scales it to fit.
  HD (full) and window sizes are otherwise unverified.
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
  over the item, not into a corner. Ground labels themselves were *not* observed:
  `GroundItems` is off in the default profile, and turning it on by hand in
  `9lite-config.json` then dropping a Rune battleaxe drew no label in two
  screenshots - so whether that plugin paints at all is unverified.

* **The stock RT4 plugins are mostly disabled.** `client/plugins-disabled/` holds
  the nine folders the shell replaces, or that spammed the game view: `KondoKit`
  (its "Loading Sprites" banner was painted over the login menu and game view),
  `InterfaceDebugPlugin` (the `[DF ACTION]` / `RCMindex` chatbox dumps),
  `GroundItems`, `BasicInputQOL`, `ToggleResizableSD`, `TakeScreenshot`,
  `OverheadDebugPlugin`, `VarpLogPlugin` and `ChatboxHelmets` (a live server API
  call). Its README says which shell feature replaces each one and how to move one
  back. Note that plugins load from `pluginsFolder` (default `plugins`) relative to
  the working directory, so a run started elsewhere loads none at all.

* **Hotkeys are unverified on a real display.** Under the virtual display the
  toolkit never delivers F11, so the default `Sidebar toggle key` (`Ctrl+F11`) could
  not be pressed at all; the path was proven with `Ctrl+B` instead
  (`docs/PROGRESS.md` step 131). A `Keybind` is stored as `keyCode:modifiers`
  (`122:128` for `Ctrl+F11`), so hand-editing `9lite-config.json` needs that format
  or the default silently wins.

* **No plugin discovery.** `LitePluginManager` is still a hardcoded registry of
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
see `docs/THIRD_PARTY.md`); the rest are drawn for 2009Lite. A plugin names its
icon with `@PluginDescriptor(icon = "/path.png")`; when that is empty, or the
resource is missing, `LiteIcons` draws one for the plugin instead, so a stripped
classpath still shows a button. `--icons-test` prints every icon's size and
colour count, which is how a copied PNG is told apart from a drawn fallback.
