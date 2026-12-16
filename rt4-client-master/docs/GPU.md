# The GPU plugin

The Graphics settings group (`graphics`) is RuneLite's GPU plugin applied to this
client's own HD renderer. `docs/SETTINGS.md` lists the keys and defaults from the
config interfaces; this page says what each one means, when it takes effect, and
what it cannot do. Turn the plugin off in the Plugins panel to run standard detail
exactly as the client would without it.

## When a setting applies

The switches that have to exist before the scene draws are read when the graphics
context is created; the rest are read every frame or when the scene next loads.

| Setting | Key | Default | Applies |
|---|---|---|---|
| Anti-aliasing | `msaaSamples` | `MSAA_4` | Next graphics start |
| Anisotropic filtering | `anisotropicFiltering` | `X4` | Next graphics start |
| FPS limit | `fpsLimit` | `0` | Immediately |
| VSync | `vsync` | `false` | Immediately |
| Resizable SD | `resizableSd` | `false` | Immediately, logged in |
| Draw distance | `drawDistance` | `97` | Immediately (HD) |
| Scene size (chunks) | `sceneChunks` | `17` | Next login |
| Extended draw distance | `extendedScene` | `true` | Next scene load |
| Remove fog | `removeFog` | `true` | Immediately |
| Walk to far tiles | `walkToFarTiles` | `true` | Immediately |
| Show GPU stats | `showStats` | `false` | Immediately |
| Stats corner | `statsCorner` | `TOP_RIGHT` | Immediately |

## Defaults and "Reset to defaults"

The defaults are chosen for a **mid-range PC** - a modern discrete card or a
recent integrated GPU, roughly a GTX 1650 / RX 6400 class and up: MSAA x4, x4
anisotropic filtering, the monitor's refresh rate with vsync off, a 17-chunk
(136 x 136 tile) scene with the 96-tile draw distance that covers it, fog removed
and far-tile walking on. They are the interface defaults, so a fresh install and
a reset give the same values.

The GPU panel has a **Reset to defaults** button under its title (the
`ResettableConfig` marker in the config package is what adds it; no other panel
has one). It forgets every stored `graphics` key, so the defaults above are back
in charge, re-runs the plugin's settings with each change, and rebuilds the rows
so the panel shows the values immediately. Two things to expect:

* **Scene size waits for the next login**, as any change to it does; until then
the live scene keeps its size, and the draw distance in effect is the one that
fits that scene.
* The two context settings (anti-aliasing, anisotropic filtering) are read when
the graphics context starts, so the reset applies them at the next graphics
start; the panel shows the new choice straight away.

## The options

**Anti-aliasing** is a dropdown - Disabled, MSAA x2, x4, x8, x16 - because the
renderer only understands powers of two. The driver clamps the request to what it
offers; a context that will not create at the asked size steps down 16 -> 8 -> 4 ->
2 -> none rather than dropping straight to no multisampling, and the granted count
is logged once: `MSAA: requested 8x, using 4x`.

The plugin owns this setting while it is on. The game's own Graphics Options screen
(HD only) shows it instead of choosing it: that row mirrors what the plugin applied,
and picking another value in it logs
`Graphics: the game's Anti-aliasing option asked for 8x, but the GPU plugin owns MSAA
(4x) - change it in the GPU settings` and changes nothing. The precedence is not
cosmetic. The game's screen pushes its own copy of the value back through a client
script every time it is built, so with two owners it could overwrite the plugin's
choice at exactly the moment a new HD context was created - which is what stopped HD
from staying on; the log is in `docs/PROGRESS.md` step 190. Turn the plugin off and
the game's own option sets the sample count again.

**Anisotropic filtering** is a dropdown for the same reason (Disabled, x2, x4, x8,
x16); an old integer value in the config file is refused and falls back to Disabled.
It is clamped to the driver's maximum, which is logged at startup.

**FPS limit**: `0` follows the monitor's refresh rate, `-1` is uncapped, anything
else is a target frame rate. On Wayland the rate is read from `xrandr` rather than
from AWT, which answers 60 Hz for every XWayland screen whatever the panel is doing
(`rt4.MonitorRate`); the start-up line names the source it used, `monitor 144 Hz
(xrandr)` or `monitor 60 Hz (awt)`, and falls back to 60 only when neither can
answer, as on Xvfb. **VSync** is the display's own sync, applied from the
next frame on the client thread rather than from the settings panel.

**Draw distance** is the renderer's far plane in tiles, one tile per step, from 25 up
to the far corner of the scene size below (74 at 13 chunks, 119 at 21). It is a
request: where the cache has no map data that far out the scene is built smaller and
the draw distance is lowered with it, so the far plane never sits past the terrain.
The readout and the log say when that happened - `draw distance 74 of 74 (asked 93)` -
while the panel keeps showing what you asked for.

**Scene size (chunks)** is how much world the client builds, in 8-tile chunks a side,
odd: 13 is the vanilla 104 x 104 that a 2009scape server sends entities for. Larger
scenes load extra terrain and scenery from the client's own cache - no NPCs or players
exist out there - and are clamped to what the cache can fill. A live scene cannot be
resized, so a change waits for the next login.

**Extended draw distance** culls at the scene's own edge instead of at 52 tiles, so
all of the loaded scene is drawn. Read when the scene loads.

**Remove fog** forces the fog off at the renderer, including a region's atmosphere.
It writes the in-game fog option, because the scene and the atmosphere both read it,
and remembers your own value: turning the option off hands your setting back rather
than leaving fog removed. Without fog the loaded scene's far edge is visible as sky.

**Walk to far tiles** keeps walking towards a click that is farther than the server
walks in one go, by re-issuing the walk as you get there, so a click into the extra
scene takes you all the way.

## The stats readout

`Show GPU stats` draws what the renderer actually got, not what it was asked for,
in the corner chosen by `Stats corner`:

```
FPS 60  16.7 ms
HD  MSAA 4x of 16x  aniso 8x of 16x        (SD (software raster) when HD is off)
Scene 104  (13 of 21 chunks)  draw 74 of 74
Fog on  vsync off  cap monitor
```

Granted values are the point: the panel cannot know what the driver accepted, or
that the cache clamped the scene. Top right keeps clear of the minimap's whole
column: a resizable gameframe draws the client's own minimap inside the top right
of the game view, with its health bar under it and the hitpoints, prayer and run
icons - numbers and all - in a column to its left, and the box sits left of all of
it instead of beside or under it. The map's rectangle is the one the client recorded
when it last drew it (`MiniMap.lite*`), trusted only while it is fresh (250 ms), so
a frame with no map yet - the login screen - keeps the plain corner. The step
happens whenever the box's right edge would reach the map's column, whatever the
two are level with; the readout also stops 56 pixels left of the map's rectangle,
because the icons and their numbers are drawn outside it. The fixed gameframe draws
the map outside the 3D view and the box keeps its place there. The step is bounded
by the layout: in a window too narrow for the box and the map side by side it stays
in the corner. Top left and bottom left are settings because the fixed frame's
hitpoints block and the resizable frame's chatbox occupy them - the box does not
dodge those. Measured in resizable SD at 765x503: `stats box at 354,8`
`(left of the minimap at 606,5 152x152)`, the readout ending at 790 with the map's
first icon at 800 (`docs/screenshots/stats_left_of_minimap_346.png`); the same
frame with the old 8-pixel rule had the box running under the icon numbers
(`docs/screenshots/stats_before_minimap_346.png`).

The readout anchors to the smaller of the reported viewport and the raster's live
clip (`OverlayGraphics.getClip()`), so it is never drawn into pixels the raster
throws away. That mattered while resizable SD had a frame narrower than the
canvas - a black strip down the right of the world after a login, which the
readout used to disappear into; the strip itself is fixed now (the software
raster is allocated at the canvas size when the mode is switched and when the
canvas resizes, see `docs/PROGRESS.md` step 125). The anchor is still logged when
it changes, which is how the mismatch was found:
`GPU: stats box at 798,8 in 1024x768 of viewport 0,0 1249x779 (clipped to the
drawable area)`, against `stats box at 1023,8 in 1249x779` once the raster and
the canvas agree. `Canvas: ...` lines in the same log print the container, frame,
canvas, mode and raster sizes on every resize and every mode switch.

## Real-GPU checks

HD cannot be started on the software display (`tools/vx`): JOGL segfaults inside
`X11GLXContext.setSwapIntervalImpl2` on Xvfb with Mesa software GL, before any
frame is drawn. `tools/vx-gpu` is the headless display whose GL is the real GPU;
these checks were run there on 2026-12-16 (Step 750, RTX 4090, classpath build):

1. Log in **in HD**, open the sidebar (the wrench), and close it. The world stays
   filled to the side panel, with no black strip and no stretch. With the window
   at 1280x800 the canvas was `1249x800` in `HD`; opening the sidebar widened the
   window to 1522 while the canvas stayed `1249x800`, and closing it returned the
   window to 1280 with the canvas unchanged.
2. With the sidebar open, switch to **Standard detail** and back (`::wm0` then
   `::wm2`, the same display-mode calls the menu uses). The readout changed from
   `HD MSAA 4x of 4x aniso 4x of 32x` to `SD (software raster)`, then back to
   `HD MSAA 4x of 4x aniso 4x of 32x`; the Configuration sidebar stayed drawn
   with no black or flicker. SD keeps the fixed `765x503` frame inside the wider
   window, as it does without the sidebar.
3. Resize the window in HD (`xdotool windowsize 1600x1000` with the sidebar open).
   The canvas became `1327x1000` (mode 2, HD), the readout kept `Scene 136
   (17 chunks) draw 97 of 97` and MSAA 4x / aniso 4x, and no `hs_err_pid*.log`
   appeared in `client/`.
4. Startup GPU line:
   `GPU: NVIDIA GeForce RTX 4090/PCIe/SSE2 (NVIDIA Corporation), GL 4.6.0 NVIDIA 620.85.02, driver max MSAA 32x`,
   with `MSAA: driver offers 2,4,8 samples`, `MSAA: requested 4x, using 4x` and
   `Anisotropy: requested 4x, using 4x (driver max 16x)`.

Still needing the desktop's own input or compositor: switching through the in-game
Options menu, the HD tooltip smear, F11 fullscreen, and the owner's KWin window.

## What the log says

One line per graphics context, and one per settings change:

```
GPU: <renderer> (<vendor>), GL <version>, driver max MSAA <n>x
GPU: scene 21 chunks (168 tiles), draw distance 93 of 119, extended scene true, fog on, MSAA 4x, anisotropy 4x, vsync off, fps 0
Scene: 104 x 104 tiles (13 chunks), server area inset by 0 tiles, culling radius 25, clamped from 21 (the cache has no map data further out)
```

## Limits

- The project's headless test display runs Mesa's software rasteriser, so the
  sample counts, anisotropy limits and frame rates measured there are not your
  GPU's. Anti-aliasing, anisotropic filtering and HD frame pacing are code-reviewed
  but unverified on real hardware; `docs/PROGRESS.md` steps 95 and 116-121 say which.
- A driver that cannot create a GL context at all leaves the client in standard
  detail rather than failing to start.
- MSAA and anisotropy need a new context: the client has to be restarted for them.
- Fog removal is global: a region with an atmosphere (underwater, caves) loses that
  tint too, which is what the option says on the tin.
