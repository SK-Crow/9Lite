# Phase 0 recon: RT4 client baseline

Date: 2026-11-29. All source references are to `rt4-client-master/client/src/main/java/rt4/`.

**Status (Phase 0): build and launch verified; the configured test server was
offline, so login and HD/SD gameplay were unverified at the time. Phase 0b (§12)
ran a local server and measured them.** Everything below marked "read from
source" was verified by reading the code, not by running the feature.

## 1. Build and run commands

```
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :client:build -x test   # BUILD SUCCESSFUL
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon run                    # window opens
```

JDK: Temurin 11.0.33.1, project-local (`.tools/jdk-11`). Details in `docs/RUNNING.md`.

## 2. Machine, GPU and display

* OS: Bazzite/Fedora 45 kernel `7.3.5-ogc3.1.fc45.x86_64`, Wayland session
  (`XDG_SESSION_TYPE=wayland`, `DISPLAY=:0`).
* GPU: NVIDIA GeForce RTX 4090, driver 620.73.04, OpenGL 4.6 core
  (`glxinfo -B`). `GLX_ARB_multisample` and `GL_EXT_texture_filter_anisotropic`
  are advertised.
* Java sees three logical screens: `:0.0` 1920x1080@144, `:0.1` 1920x1080@144,
  `:0.2` 2560x1440@144.
* Client window opens at 1024x768 `2009Scape [Test]`.

## 3. What actually happens on launch

`./gradlew run` starts `rt4.client`, loads `client/config.json`, opens the
window, and then:

```
Loading config path config.json
Unable to load plugin InterfaceDebugPlugin because plugin.class is absent!
... (24 more plugins, same message) ...
openSocket(test.2009scape.org:43595)     x4
error_game_js5connect
```

TCP probes from this machine:

| Host | 43594 (game) | 43595 (JS5) |
|---|---|---|
| `test.2009scape.org` (configured) | refused | refused |
| `play.2009scape.org` (not configured) | refused | accepts |

So the configured test server is down, and the live server's JS5 is up but its
game port is not reachable. No cache load, no login, no gameplay, no HD, no FPS
measurement. This is an external blocker, not a client bug.

No JOGL/GL warnings appear because HD was never entered.

## 4. Camera: current behaviour (from source)

### Middle-mouse drag: NOT in the core client

* `Mouse.mousePressed` (line ~176) returns immediately for the middle button;
  `Mouse.mouseDragged` (line ~132) does the same. No core code reads middle-button
  motion for the camera.
* The only implementation is the Kotlin plugin
  `plugin-playground/src/main/kotlin/BasicInputQOL/plugin.kt`: on middle-drag it
  calls `API.UpdateCameraYaw(dx * 2.0)` and `API.UpdateCameraPitch(-dy * 2.0)`
  (`API` clamps via `Camera.clampCameraAngle()`).
* That plugin is **not loaded in a stock run**: `client/plugins/<name>/`
  contains only `plugin.properties`; no `plugin.class` exists anywhere under
  `client/plugins/`, and `plugin-playground/build/` has never been built. The
  `buildPlugins` task in `plugin-playground/build.gradle` is what copies the
  compiled classes there. Hence the 25 `plugin.class is absent` failures.
* Consequence: the README's "mouse wheel camera movement (click middle button and
  move mouse)" is a plugin feature and is dead in this checkout.

### Scroll-wheel zoom: not implemented outside that plugin

* `GlobalConfig.MOUSEWHEEL_ZOOM = true` has no readers anywhere.
  `GlobalJsonConfig.mouseWheelZoom` is parsed by Gson but never copied into
  `GlobalConfig`, so even the config flag is inert.
* Wheel input is read in `client.mainLoop` (~1716) into `MouseWheel.wheelRotation`.
  It is consumed by interface scrolling (`InterfaceList` ~723, ~1220) and by a
  staff-only plane shortcut (`Protocol` ~2818).
* The plugin's wheel handler zooms only with Shift or Ctrl held, by changing
  `Camera.ZOOM` in steps of 50, clamped 1..2000 (`API.UpdateCameraZoom`).
* So: no plain wheel zoom today.

### Arrow keys: smooth rotation already exists in core

* `GameShell.mainInputLoop` (lines 545-562) runs before every rendered frame and
  uses `calcRenderDelta(...)`: Up/Down change `Camera.pitchTarget` at 18 units,
  Left/Right change `Camera.yawTarget` at 24 units per frame-delta. This is
  already frame-time based, not per-event.
* A second, per-event path exists in `Camera.updatePlayerCamera` (376-389) and is
  active only when `Preferences.keyboardCameraEnabled` is true. It applies
  `+47` (up), `-17` (down), `-65` (left), `+191` (right) per queued key event.
  With that option enabled both paths can run, so speeds differ by preference.
* `Protocol.loop` (~2533-2548) reports camera movement to the server every 20 ticks.

### Pitch limits

* `Camera.clampCameraAngle()` clamps `pitchTarget` to **128..383** (lines 107-112).
* The same 128..383 clamp is repeated in `Camera.setLockedLookAt` and in the
  camera-shake handling (`ScriptRunner` ~255).
* Default `pitchTarget = 128`.

### Camera distance (where zoom would plug in)

* `ScriptRunner.renderGameScene` (~238) calls
  `Camera.calculateRenderPosition(..., Camera.ZOOM - -(pitch * 3), ...)`,
  i.e. distance `= 600 + 3 * pitch` (984 at pitch 128, 1749 at 383).
* In HD, `Camera.calculateRenderPosition` (397-405) then scales it by
  `viewDist = minViewDistance + (clamp(pitch-334, 0, 100) / 100) * (max-min)`,
  with `ScriptRunner.minViewDistance = 256`, `maxViewDistance = 320`.
  Below pitch 334 the multiplier is 1.0; at pitch 383 it is 1.25.
* So HD already "zooms out" slightly with steep pitch; a wheel zoom belongs here.

### Script/cutscene cameras

* `cameraType == 2` uses spline/locked camera state (`updateLockedCamera`,
  `setLockedLookAt`, `setLockedPosition`) and `Protocol` ~1502 sets
  `Camera.yawTarget`/`pitchTarget` directly. Phase 1 must leave these alone.

## 5. MSAA: reachable, but coupled and clamped

* `GlRenderer.init(canvas, numSamples)` (line 695) enables sample buffers when
  `numSamples > 0` and calls `capabilities.setNumSamples(numSamples * 4)`.
* The only caller is `DisplayMode.setWindowMode` (line 219):
  `GlRenderer.init(GameShell.canvas, Preferences.antiAliasingMode * 2)`.
* Net effective request: `antiAliasingMode * 8` samples — mode 0 = off,
  mode 1 = 8x, mode 2 = 16x.
* `antiAliasingMode` is written by the graphics-settings CS2 opcode 6016
  (`ScriptRunner` ~5188, clamped 0..2, forces a canvas replace) and is also sent
  to the server.
* **Quirk:** `Preferences.decode` (line 241) does `antiAliasingMode = windowMode`,
  so the AA setting is overwritten with the window mode on every preference load.
  Default is 0.
* Reachability: only when HD is entered (`newMode > 0`). The path was not
  exercised in Phase 0 (no HD); it was exercised in Phase 0b (§12).

## 6. What limits FPS

* `GlRenderer.initGlState` calls `gl.setSwapInterval(0)` (line 284): vsync off.
* `GameShell.configureTargetFPS` (~738-752) picks the target at startup:
  `-DclientFps=N` if set, otherwise the current display refresh rate
  (Java reports **144** here), otherwise 60. `setFpsTarget` sets
  `VARIABLE_RENDER_RATE = 1000 / fps`.
* The render loop (`GameShell.run`, ~615-650) sleeps until the nearer of the next
  20 Hz update deadline and the next render deadline, then calls
  `mainInputLoop`, `mainRedrawWrapper` and `Thread.yield()` when
  `renderDelta >= VARIABLE_RENDER_RATE_NS`.
* Therefore FPS is paced by that sleep loop at the target rate; it is not capped
  by the driver, because swap interval is 0. `::fps N` changes the target at
  runtime (`Cheat` ~204).
* `GameShell.framesPerSecond` is a 5-sample moving average computed every ~1 s
  (`mainRedrawWrapper`, ~487-505).
* **Baseline FPS in HD and SD: not measured.** Blocked by the server being down.

## 7. Anisotropic filtering

* No occurrence of `anisotrop` in the client source.
* Textures do have mipmaps: `GlTexture.bind` (~176-205) uses
  `GL_LINEAR_MIPMAP_LINEAR` minification and `GL_LINEAR` magnification, with
  64 or 128 px textures.
* The GPU/driver exposes `GL_EXT_texture_filter_anisotropic`, so adding it is
  feasible. Not implemented today.

## 8. Draw distance

* `GlobalConfig`: `TILE_DISTANCE = 56`, `VIEW_DISTANCE = 7168`,
  `VIEW_FADE_DISTANCE = 512` (56/28 * 256).
* `VIEW_DISTANCE` drives the far clip (`GlRenderer` 570, 811), model culling
  (`GlModel` 949), scene culling (`SceneGraph` 2943), and fog
  (`FogManager` 145-151, underwater fog, water fade).
* `SceneGraph.init` receives `TILE_DISTANCE` as a visibility value
  (`LoginManager` 997) but the scene arrays are fixed at **104x104 tiles**
  (`SceneGraph` 650-651). With the player near the middle, the loaded ground
  radius is about 52 tiles.
* Therefore 56 tiles of draw distance already exceeds the loaded region; raising
  `TILE_DISTANCE` alone pushes fog/far clip further without adding geometry.
  (Runtime confirmation blocked.)
* `TILE_DISTANCE` is a compile-time constant in `GlobalConfig`, not exposed in
  `config.json` yet.

## 9. Console output / warnings

* 25x `Unable to load plugin <name> because plugin.class is absent!`
* `openSocket(test.2009scape.org:43595)` retried, then `error_game_js5connect`.
* Build: only javac deprecation/unchecked notes.
* No GL errors observed (HD not entered).

## 10. Differences from the "Verified facts" in AGENTS.md

1. **Middle-drag camera is not in `Mouse.java`.** It is a plugin
   (`BasicInputQOL`) and the plugin is not loaded in a stock `./gradlew run`.
   AGENTS implies it exists in core.
2. **Wheel zoom is confirmed dead**, including the JSON flag: `mouseWheelZoom` is
   parsed but never copied to `GlobalConfig`, and `MOUSEWHEEL_ZOOM` has no readers.
3. **Arrow keys are already smooth** in core (`GameShell.mainInputLoop`,
   frame-time based). AGENTS lists this as work to add. There is also a second
   per-event path, so the two can overlap when the keyboard-camera option is on.
4. **MSAA sample count is not a clean setting.** Effective request is
   `antiAliasingMode * 8` (8x/16x), and `Preferences.decode` overwrites AA with
   `windowMode`, so entering HD in mode 1/2 turns AA on implicitly.
5. **TILE_DISTANCE=56 already exceeds the loaded 104x104 scene** (~52-tile
   radius), so more distance will not add geometry by itself.
6. **Startup window mode uses `Preferences.favoriteWorlds`**, not
   `Preferences.windowMode` (`client.java` 1682, 850). This looks like a
   substitution bug and may explain odd HD start-up behaviour. Out of Phase 0
   scope; logged here.
7. Linux + JDK 11 builds and launches. HD runtime was unverified in Phase 0 and
   is covered in §12.

## 11. Unverified / blocked (Phase 0; runtime items resolved in §12)

* Login, character load, HD gameplay, SD gameplay.
* HD/SD FPS baseline.
* Whether the MSAA path works on this driver (code path exists; not exercised).
* Actual visual draw-distance limit and fog behaviour at the extremes.
* Camera feel (middle-drag sensitivity, arrow-key speed, pitch extremes).

## 12. Phase 0b: local server runtime baseline (2026-11-29)

Phase 0b removed the external blocker by building and running the server from
`2009scape-master/` (source untouched). All figures below were measured on this
machine (RTX 4090, driver 620.73.04, XWayland, 1024x768 client window).

### Server and client setup

* Server build: `cd 2009scape-master && JAVA_HOME=../rt4-client-master/.tools/jdk-11 ./build -qg`
  → `BUILD SUCCESS`, about 3:53, `builddir/server.jar` 43 MB.
* Server run: JDK 11, `-jar builddir/server.jar`, config
  `Server/worldprops/default.conf` (`use_auth=false`, `persist_accounts=false`,
  `noauth_default_admin=true`, `preload_map=false`), no database.
* Listener: `0.0.0.0:43595` for both game and JS5, because world 1 uses
  `43594 + worldId`. Startup 5.8 s warm (163 s on the first cold run; the server
  preloads its cache).
* `client/config.json`: `ip_management` and `ip_address` = `127.0.0.1`; world 1;
  `server_port` 43594; `wl_port`/`js5_port` 43595.
* Logged in as `Testertest12`, then `Aatest` (no password check with
  `use_auth=false`). Both spawned in the tutorial house; server log shows
  `[Player] <name> initialising...` and `[LoginConfiguration]` lines.

### HD and SD baseline

| Mode | Canvas | FPS (overlay) | Notes |
|---|---|---|---|
| SD | 765x503 centred in the 1024x768 window | 144 | RAM ~396 MB; flat lighting, no shadows |
| HD | 1024x740, resizable window | 144 (137-143 while moving) | shadows, textured floors/walls, water and lighting visible |

* GPU string in the client overlay: `4090`. FPS is paced at the 144 Hz display
  rate (see §6), not GPU-bound in either mode.
* HD is selected from the **login-screen** Graphics Options panel (`HD` button,
  middle of `SD` / `HD Small` / `HD` / `HD Fullscreen`). The saved mode is used
  after login.
* Changing mode opens a 15-second "Your display has been changed" confirmation.
  Click **Yes** or the change is reverted (the client then shows a "change of
  detail mode has been cancelled" scroll until Continue).
* During the first session the sidebar/tab icons were blank while the cache
  overlay read `98.40%`. On the second login they rendered normally, so this was
  cache load state, not a rendering bug.

Screenshots in `docs/screenshots/`:

| File | What it shows |
|---|---|
| `sd_gameplay.png` | SD tutorial house: 765x503 canvas, flat lighting, no shadows |
| `hd_gameplay.png` | Same house in HD: shadows, textured floor, lighting |
| `hd_with_chat.png` | HD with the chat box and sidebar visible |
| `hd_aa_4x_setting.png` | HD Graphics Options with Anti-aliasing set to `4x` |
| `hd_aa_gameplay.png` | HD gameplay (tutorial house, minimap and interface) with AA 4x active |

### MSAA at runtime

The Graphics Options anti-aliasing dropdown is **HD-only**; in SD it reads
"High Detail only" and is disabled. In HD it offers **None / 2x / 4x**
(`antiAliasingMode` 0/1/2), matching §5.

Measured with JOGL debug flags
(`-Djogl.verbose=true -Djogl.debug.GLDrawable=true -Djogl.debug.GLContext=true`).
Selecting **4x** replaces the canvas and produces:

```
requested GLCaps[rgba 8/8/8/1, opaque, ..., dp/st/ms 16/0/16, ... GLProfile[GL3bc/GL4bc.hw], on-scr[.]]
chosen    GLCaps[glx vid 0x31a, fbc 0x169: rgba 8/8/8/0, opaque, ..., dp/st/ms 24/0/2, sample-ext default, ...]
```

* The code path is live: `4x` → `antiAliasingMode=2` → `GlRenderer.init(..., 4)`
  → `setNumSamples(16)`, so **16 samples are requested**.
* The GLX framebuffer config actually chosen has **2 samples** (`ms 2`), so the
  effective AA on this XWayland/NVIDIA setup is **2x**, not 16x. The chosen
  config also drops the requested alpha channel (`rgba 8/8/8/0`).
* Selecting AA triggers the same 15-second display confirmation; accepting it
  keeps `4x` in the panel. Declining or letting it expire reverts the AA change
  and shows the cancel scroll.
* Conclusion for Phase 2: the MSAA path works, but the effective sample count is
  driver-limited and the UI's 2x/4x labels do not match the granted samples.
  Phase 2 must query the chosen config and clamp the UI to what is granted.

### Warnings

* 25x `Unable to load plugin <name> because plugin.class is absent!` on every
  launch (expected, see §3/§4).
* No GL errors in either mode. JOGL debug output (EGL/GLX extension dumps) is
  noise from the debug flags, not client warnings.
* Server log: no errors; only the expected `[ClassScanner] Configured zone: ...`
  lines and a Java 11 notice.

### Still unverified

* Actual camera feel (Phase 1 work).
* MSAA visual comparison at 4x vs off beyond the GL config evidence; the
  effective 2-sample count makes the label misleading.
* The `::fpson` chat command did not execute on the second login because chat
  opened in Quick Chat mode; FPS figures above come from the overlay enabled in
  the first session.

## 13. Phase 1: implemented camera behaviour

All four Phase 1 items are in the core client (no plugin). Tunables live in
`GlobalConfig` and `client/config.json`.

* **Viewport rect.** `ScriptRunner.renderGameScene` stores the final 3D area
  (`left/top/width/height` after the HD letterbox adjustment) in
  `Camera.viewportX/Y/Width/Height` whenever the render is not minimap-only.
  Mouse code uses `Camera.isOverGameView` against that rect. In HD this rect can
  cover most of the window (the side panel and chat are overlays), which is why
  the wheel test also goes through the interface-consumption flag below.
* **Middle-drag.** `Mouse.mousePressed` starts a drag only over the viewport and
  only for button 2; `Mouse.mouseDragged` queues deltas with
  `Camera.addMiddleMouseDrag`; `GameShell.mainInputLoop` consumes them with
  `Camera.applyMiddleMouseDrag` and clamps. Default mapping: +dx increases yaw,
  -dy increases pitch (drag up raises the camera).
* **Zoom.** Interfaces set `MouseWheel.wheelConsumed` when an `onScroll` hook or
  a scrollbar takes the wheel. `Camera.handleWheelZoom`, called at the end of
  `client.mainRedraw`, zooms only an unconsumed notch over the viewport and then
  clears `MouseWheel.wheelRotation`. `Camera.zoom` is interpolated toward
  `zoomTarget` and multiplies the camera distance in
  `Camera.calculateRenderPosition` (after the HD view-distance scaling), with a
  128-unit floor. Range 0.5..1.75, 1.15 per notch.
* **Pitch.** `CAMERA_MIN_PITCH=128`, `CAMERA_MAX_PITCH=512`, used by
  `clampCameraAngle`, `updateLockedCamera`, `setLockedLookAt` and the
  `ScriptRunner` shake clamp. At 512 the perspective pitch is exactly 90
  degrees; the HD top-down view rendered correctly on this machine.
* **Arrow keys.** `SMOOTH_KEYBOARD_CAMERA=true` disables the queued per-event
  arrow path in `updatePlayerCamera`, leaving only the frame-time path in
  `GameShell.mainInputLoop`.
* **SD status.** The camera code is shared, but SD runtime testing is blocked:
  logging in from an SD-selected login screen exits the client (also on the
  Phase 0b baseline). No SD camera result is claimed.

## 14. Phase 1b: the SD login crash

### What was tried

* Deleted `/tmp/jagex_runescape_preferences.dat` (34 bytes, backup kept at
  `/tmp/jagex_runescape_preferences.dat.bak`) and launched with no saved
  preferences.
* First boot: SD selected, canvas 765x503, title `2009Scape [Local] - At Login`.
  Logging in as `Sdtester1x` reached character design, then the tutorial house,
  with no Java exception in `logs/phase1b-sd-fresh.log`.
* SD camera (drag, wheel, pitch, arrows) then worked in that session.
* The previous failing run had booted with saved preferences in HD (canvas
  1024x740), clicked `SD` on the login screen, accepted the display change and
  logged in. That run died in `rt4.Js5Compression.uncompress` via
  `LoginManager.rebuildMap` (`logs/phase1-client-sd.log`).

### Exact trigger

1. The client boots from the saved preference mode; preferences with HD stored
   start HD. (Startup reads `DisplayMode.setWindowMode(false,
   Preferences.favoriteWorlds, ...)`; the mode byte is the one `Preferences.decode`
   also copies into `antiAliasingMode`.)
2. On the login screen, switching to `SD` replaces the canvas
   (`DisplayMode.setWindowMode` → `GlRenderer.quit()` + new `GameShell` canvas).
3. Logging in from that replaced canvas reaches `LoginManager.rebuildMap`, which
   fetches the map JS5 group and throws `RuntimeException` in
   `Js5Compression.uncompress`. The client exits; later attempts exit with no
   Java trace at all.

The same switch-then-login on the untouched Phase 0b baseline exits the same
way (`logs/phase1-baseline-sd.log`), so Phase 1 did not cause it. Launching with
fresh/SD preferences avoids it. This is a separate pre-existing bug and was not
fixed (no small, obvious cause: the canvas-replacement path and the JS5 cache
state are both involved).

Workaround for SD testing: remove the preferences file before launch, or keep
the client in SD across logins.
