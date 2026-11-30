# 9Lite

The 2009scape RT4 client hosted inside RuneLite's real client window (`ClientUI`),
sidebar, config system and plugin base, rebranded **9Lite**. Camera and
graphics quality are exposed as RuneLite-style plugin settings.

Status: playable. SD and HD render, login and logout work, the camera works
inside the shell, and the GPU options are wired through to RT4's renderer. The
XP Tracker plugin is the first of the 9Lite plugin set; the rest are tracked in
`docs/PLUGINS.md`. Known gaps are listed at the end.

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
Each plugin with a panel adds its own sidebar entry while it is enabled, and its
settings open from the plugin list. Enabled plugins receive `GameTick`,
`GameStateChanged`, `StatChanged`, `ChatMessage`, the menu events
(`MenuEntryAdded`, `MenuOpened`, `MenuOptionClicked`), `NpcSpawned/Despawned` and
`ItemSpawned/Despawned` from `Rt4EventBridge`, which forwards the client's own
game tick, menu, chat and world packets.

`--event-log` on the shell's command line prints every bridged event, for
checking the bridge against a real game.

| Plugin | Panel | Settings |
|---|---|---|
| Camera | - | Drag sensitivity, zoom limits, pitch range |
| Graphics | - | MSAA, anisotropy, FPS cap, vsync, resizable SD |
| Ground Items | - | RuneLite's whole ground items config: highlighted/hidden item lists, value thresholds and tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight |
| Tile Indicators | - | Current tile, destination tile |
| XP Tracker | Skill gains | xp/hr, hide untouched skills, level-up log |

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
    "msaaSamples": "8",
    "anisotropicFiltering": "8",
    "fpsLimit": "0",
    "vsync": "true",
    "resizableSd": "false"
  }
}
```

Delete the file to return to defaults.

### Chat

With `textChat` on (the default), Enter and a left click on the chatbox input
line both focus the text line, the way RuneLite's chatbox does, and Enter sends
the message or closes an empty line. Quick chat is only reachable from the
menu on that line ("Public Quick Chat" / "Clan Quick Chat"). With `textChat`
off, the game's own behaviour is back: Enter opens quick chat, and the line's
click is left to the game.

### Graphics

| Option | Key | Default | Notes |
|---|---|---|---|
| Anti-aliasing | `msaaSamples` | 4 | 0, 2, 4, 8 or 16. Clamped to what the driver offers; falls back to none. Applies at the next graphics start. |
| Anisotropic filtering | `anisotropicFiltering` | 0 (off) | 0, 2, 4, 8, 16. Clamped to `GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT`; skipped when the extension is missing. |
| FPS limit | `fpsLimit` | 0 | 0 = monitor refresh rate, -1 = uncapped, otherwise a target. |
| VSync | `vsync` | false | `glXSwapInterval`. |
| Resizable SD | `resizableSd` | false | Standard detail fills the window instead of the fixed 765x503 frame. Applied after login. |

### Camera

The mouse options carry RuneLite Camera plugin's names, defaults and behaviour
(`net.runelite.client.plugins.camera`): a middle-button drag uses the game
client's own deltas (Jagex's mouse-motion script 4731, which RuneLite drives
through `setCameraSpeed`, `setInvertYaw` and `setInvertPitch`), two yaw units and
one pitch unit per pixel times Camera speed, with the world following the
cursor, so dragging right turns the camera right and dragging down lifts it
toward the top-down view. The right-button options decide when a right press
turns into a camera drag instead of opening the menu.

| Option | Key | Default |
|---|---|---|
| Camera speed | `cameraSpeed` | 1.0 |
| Right-click moves camera | `rightClickMovesCamera` | false |
| Right-click objects | `rightClickObjects` | true |
| Right-click examine | `rightClickExamine` | false |
| Right-click menu blocks camera | `rightClickMenuBlocksCamera` | true |
| Middle-button opens menu | `middleClickMenu` | false |
| Invert yaw | `invertYaw` | false |
| Invert pitch | `invertPitch` | false |
| Mouse wheel zoom | `mouseWheelZoom` | true |
| Closest zoom % | `zoomMinPercent` | 50 |
| Furthest zoom % | `zoomMaxPercent` | 175 |
| Zoom step % | `zoomStepPercent` | 15 |
| Zoom smoothing % | `zoomSmoothingPercent` | 35 |
| Minimum pitch | `minPitch` | 128 |
| Maximum pitch | `maxPitch` | 512 |
| Text chat (Enter types instead of opening quick chat) | `textChat` | true |

Draw distance is intentionally not exposed: the loaded scene is fixed at 104x104
tiles, and `TILE_DISTANCE` (56) already exceeds it.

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

* **The Configuration panel opens off-window after a resize.** If the window is
  resized and the panel is then opened, it is laid out past the right edge until
  another resize re-runs the layout.
* **Monitor refresh is reported as 60 Hz.** AWT reports 60 Hz for the XWayland
  screen, so the default FPS target is 60 even on a 144 Hz panel. Set FPS limit
  explicitly until this is fixed.
* **HD "small" is 800x600** inside a 765x503 canvas; the game scales it to fit.
  HD (full) and window sizes are otherwise unverified.
* **KondoKit paints "KondoKit Loading Sprites..." permanently** over the game
  view and the login menu (a plugin-playground bug, not the shell).
* **Ground item price labels** stack over the hover tooltip at the top left.
* **Interface debug dumps** (`[DF ACTION]`, `RCMindex`) appear in the chatbox
  after most clicks; the strings are not in this tree, so a compiled plugin in
  `client/plugins/` produces them.
* **No plugin discovery.** `LitePluginManager` is still a hardcoded registry
  (Camera, Graphics, XP Tracker); dropping a jar into `~/.9lite` does not load
  it. There is also no overlay layer yet, so nothing can draw on the game view.
  See `docs/PLUGINS.md` for the order that fixes this.
* **Branding leftovers**: `RuneLiteLAF.getID()`/`getName()` still return
  "RuneLite", the config group key is `runelite`, and one shutdown thread is
  named "RuneLite Shutdown".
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
