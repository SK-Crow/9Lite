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

The shell also runs offline checks with no window, which print what they measure:
`--xp-tracker-test`, `--keyremap-test` (chat lock, WASD remap, Enter and
backspace), `--progress-bar-test` (the XP bar's font metrics and bounds, and a
PNG of the bar), `--camera-test`, `--config-panel-test`, `--tile-test` (the tile
indicators' resolved settings) and `--plugin-test`.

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
checking the bridge against a real game.

About thirty plugins are registered by `LitePluginManager` and listed with their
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

* **Monitor refresh is reported as 60 Hz.** AWT reports 60 Hz for the XWayland
  screen, so the default FPS target is 60 even on a 144 Hz panel. Set FPS limit
  explicitly until this is fixed.
* **HD "small" is 800x600** inside a 765x503 canvas; the game scales it to fit.
  HD (full) and window sizes are otherwise unverified.
* **Ground item price labels** stack over the hover tooltip at the top left. The
  duplicate stock `GroundItems` plugin is now disabled (below), which should have
  removed one of the two label sets; this has not been re-checked in game.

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
