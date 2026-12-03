# Progress log

## Phase 0: baseline (2026-11-29) — partially verified, runtime blocked

### Done

* Initialised git in `rt4-client-master/`, committed the untouched tree as
  `Baseline: untouched client before 9lite work`, branched `2009lite-phase0`.
* Chose Temurin JDK 11, installed project-local at `.tools/jdk-11` (git-excluded).
  JDK 25/27 cannot run Gradle 7.4.2; JDK 17 was not installed.
* Built the client: `:client:build -x test` → `BUILD SUCCESSFUL`.
* Launched `rt4.client`; window `2009Scape [Test]` opens.
* Static recon of camera, MSAA, FPS pacing, anisotropy, draw distance and fog.
* Wrote `docs/RUNNING.md` and `docs/RECON.md`.

### Tested and how

* Build: Gradle 7.4.2 with JAVA_HOME set to JDK 11, exit 0.
* Launch: `./gradlew run`; window enumerated by `xdotool getwindowname`.
* Network: TCP connect probes to game/JS5 ports on `test.2009scape.org` and
  `play.2009scape.org`; client log captured to `logs/phase0-run2.log`.
* GPU/driver/extensions: `glxinfo -B`, `glxinfo`, `lspci`, `kscreen-doctor`.
* Display refresh: small Java program printing `GraphicsDevice` modes (144 Hz).
* Camera/MSAA/FPS/anisotropy/draw distance: source reading (exact files and line
  numbers in `docs/RECON.md`).

### Broken / unverified

* **The configured test server is offline.** `test.2009scape.org` refuses ports
  43594 and 43595. The client retries JS5 and ends on `error_game_js5connect`.
  No cache load, no login, no HD or SD gameplay.
* Therefore: no baseline FPS numbers, no in-game camera test, no HD visual
  check, no MSAA run. All of these are marked unverified in `docs/RECON.md`.
* No client code was changed in Phase 0.

### Next step

Resolve the test-server access question in `docs/QUESTIONS.md`, then repeat the
Phase 0 runtime checks (login, HD/SD FPS, MSAA reachability, camera feel) before
starting Phase 1.

## Phase 0b: local server baseline (2026-11-29) — verified

### Done

* Built the server from `2009scape-master/` with JDK 11 and the Maven wrapper
  (`./build -qg`): `BUILD SUCCESS`, `builddir/server.jar` (~43 MB). Server
  source was not modified.
* Started it with JDK 11; world 1 listens on 43595 for game and JS5, no
  database, `use_auth=false`.
* Pointed `client/config.json` at `127.0.0.1` (local-testing change).
* Logged in as `Testertest12` and `Aatest`, spawned in the tutorial house.
* Captured SD and HD baselines with screenshots; HD selected from the
  login-screen Graphics Options panel.
* Exercised the HD anti-aliasing dropdown and measured the GL context.

### Tested and how

* Server build/run: commands recorded in `docs/RUNNING.md`; startup log
  `logs/server2.log` shows the cache/config load and no errors; login produced
  `[Player] ... initialising...` and `[LoginConfiguration]` lines.
* FPS/GPU: client overlay (`::fpson`) in SD and HD. Both 144 FPS (HD 137-143
  while moving), GPU `4090`, RAM ~396 MB in SD.
* Screenshots: `docs/screenshots/sd_gameplay.png`, `hd_gameplay.png`,
  `hd_with_chat.png`, `hd_aa_4x_setting.png`, `hd_aa_gameplay.png`; described in
  `docs/RECON.md` §12.
* MSAA: launched with JOGL debug flags, selected `4x` in HD Graphics Options.
  JOGL log shows requested `dp/st/ms 16/0/16` and chosen `dp/st/ms 24/0/2`, i.e.
  16 samples requested, **2 granted**. Details in `docs/RECON.md` §12.

### Broken / unverified

* Effective MSAA is 2x on this XWayland/NVIDIA setup even when the UI says 4x;
  the labels and the granted sample count disagree. Phase 2 must clamp to the
  chosen config.
* The AA/mode confirmation is a 15-second modal; letting it expire reverts the
  change and shows a "change cancelled" scroll.
* `::fpson` did not execute on the second login because chat opened in Quick
  Chat mode; the FPS numbers above are from the first session's overlay.
* No camera behaviour was tested (Phase 1). No visual AA comparison beyond the
  GL config evidence.
* 25 `plugin.class is absent` launch warnings remain (expected; plugins are not
  built).

### Next step

Phase 1 (camera): middle-drag, wheel zoom, wider pitch, per AGENTS.md. Not
started.

## Phase 1: OSRS-style camera (2026-11-29) — HD verified, SD blocked

### Done

* **Middle-mouse drag in core** (`Mouse.java`). Press starts a drag only when the
  pointer is over the last rendered 3D viewport; motion while button 2 is held
  queues yaw/pitch deltas that `GameShell.mainInputLoop` applies on the render
  thread before `Camera.clampCameraAngle()`. Horizontal movement changes yaw,
  vertical changes pitch. Sensitivity (`MIDDLE_MOUSE_SENSITIVITY`, default 2.0
  camera units per pixel) and both inversion flags are in `GlobalConfig` and
  `config.json`. A drag event with `BUTTON2_DOWN_MASK` is used because AWT drag
  events often report `NOBUTTON`.
* **Scroll-wheel zoom**. `mouseWheelZoom` from `config.json` is now copied into
  `GlobalConfig.MOUSEWHEEL_ZOOM` (it was parsed but never read). Interfaces mark
  `MouseWheel.wheelConsumed` when they scroll (both `onScroll` hooks and
  scrollbars); `Camera.handleWheelZoom()` runs at the end of `mainRedraw`, after
  interfaces have drawn, and only zooms a notch that no interface took and that
  is over the 3D viewport. Zoom is a smoothed distance multiplier
  (`CAMERA_ZOOM_MIN` 0.5, `CAMERA_ZOOM_MAX` 1.75, `CAMERA_ZOOM_STEP` 1.15,
  `CAMERA_ZOOM_SMOOTHING` 0.35) applied in `Camera.calculateRenderPosition`, so
  it affects both HD and SD; distance is floored at 128. Wheel over chat or the
  inventory still goes to the interface.
* **Pitch range** widened from 128..383 to `CAMERA_MIN_PITCH` 128 ..
  `CAMERA_MAX_PITCH` 512. The constants are used in all four places that
  repeated the numbers: `clampCameraAngle`, `updateLockedCamera`,
  `setLockedLookAt`, and the camera-shake clamp in `ScriptRunner`.
* **Arrow keys**: `SMOOTH_KEYBOARD_CAMERA` (default true) makes the frame-time
  path in `GameShell.mainInputLoop` the only arrow rotation; the queued
  per-event path in `Camera.updatePlayerCamera` (behind
  `keyboardCameraEnabled`) can no longer double-apply. The smooth path itself is
  unchanged.
* `config.json` gains `middleMouseCamera`, `middleMouseSensitivity`,
  `middleMouseInvertYaw`, `middleMouseInvertPitch`, `cameraMaxPitch`,
  `cameraZoomMin`, `cameraZoomMax`.

### Tested and how

Local server on 43595, client built with `:client:compileJava` (BUILD
SUCCESSFUL) and run with `./gradlew run`. Logged in as `Camtest2`; HD at
1024x740. Synthetic X input (xdotool) was used for the clicks, drags and wheel,
window-relative to the AWT canvas child.

| Check | Result | Evidence |
|---|---|---|
| Middle-drag | 144 px right / 72 px up drag rotated the room roughly 40 degrees and raised the pitch; view stayed coherent | `phase1_hd_baseline.png` vs `phase1_hd_drag.png` |
| Pitch max (Up 3 s) | Camera reached the top-down limit over the house: roof hidden, ground, path, water and trees rendered, no black bands or stretched geometry | `phase1_hd_pitch_max.png` |
| Pitch min (Down 4 s) | Camera returned to the ground-level clamp, room viewed from just above the floor, no clipping through walls | `phase1_hd_pitch_min.png` |
| Zoom in (6 wheel-up notches) | Rug and player roughly twice the size; camera visibly closer to the player | `phase1_hd_zoom_in.png` |
| Zoom out (12 wheel-down notches) | Camera moved outside/above the house, whole building and surrounding path in view; no holes or fog artefacts | `phase1_hd_zoom_out.png` |
| Right-click | Context menu with `Walk here` / `Cancel` opened on the clicked tile | `phase1_hd_rightclick.png` |
| Wheel over chat | Camera did not move: whole-image diff was 1700 px (0.2%, hover highlight only), so the chat interface consumed the notch instead of zooming | before/after captures in `logs/` session, diff 1700 px |
| Click-walk | Left clicks on floor tiles at three yaw/pitch combinations were accepted (the right-click menu and dialog clicks prove click delivery), but I could not confirm tile-to-tile movement because the camera follows the player and the tutorial keeps a modal open | `phase1_hd_prewalk.png`, `phase1_hd_walk1..3.png` |
| Arrow keys | Holding Left for 1.2 s rotated the view smoothly; no jump or double speed observed | `phase1_hd_prewalk/walk2` sequence |

### Broken / unverified

* **SD gameplay is blocked by a pre-existing login crash.** Selecting SD on the
  login screen and logging in terminates the client. The first run produced
  `java.lang.RuntimeException` in `rt4.Js5Compression.uncompress` via
  `LoginManager.rebuildMap` (`logs/phase1-client-sd.log`); later attempts exited
  with no Java trace. The same click on the untouched Phase 0b baseline also
  exits (`logs/phase1-baseline-sd.log`), so this is not caused by Phase 1. It
  means **SD camera behaviour (drag, zoom, pitch) is unverified**.
* Camera **feel** cannot be judged from screenshots: drag direction/sensitivity,
  zoom range and speed, and pitch extremes need a user check. See the list
  below.
* Wheel-over-interface was proven not to zoom, but visible interface scrolling
  was not demonstrated: the tutorial chat had no scrollback and the tutorial
  disables most tabs.
* Camera collision was only exercised inside/around the tutorial house and its
  outside; not in caves, cities or the wilderness.
* SD rendering code was not touched, and the zoom multiply is shared, but that
  is reasoning, not a runtime result.

### Needs user check

1. Middle-drag: drag right and up; does the view follow the mouse (current
   default), or should either axis be inverted (`middleMouseInvertYaw` /
   `middleMouseInvertPitch`)?
2. Sensitivity 2.0 units/px: too fast/slow?
3. Wheel: six notches from default should reach the closest zoom (0.5x). Is the
   1.15 step and the 0.5–1.75 range right?
4. Pitch 512: is the top-down view usable, and is 512 far enough/too far?
5. Arrow-key speed (unchanged core path) with the second path disabled.

### Next step

Phase 2 item 1 (configurable MSAA). SD camera testing remains blocked by the
pre-existing SD-login crash; log it as a separate bug if SD login matters.

## Phase 1b: SD login, tutorial exit, config knobs (2026-11-29)

### Done

* **SD login is not broken by itself.** `/tmp/jagex_runescape_preferences.dat`
  was backed up (`/tmp/jagex_runescape_preferences.dat.bak`) and deleted, then
  the client was launched with no saved preferences. It booted in SD
  (765x503 canvas, SD button selected) and `Sdtester1x` logged in, made a
  character and spawned in the tutorial house with no exception.
  `grep -iE 'exception|Js5|RuntimeException' logs/phase1b-sd-fresh.log` is
  empty.
* **HD→SD switch at login is the crash.** Selecting SD on a login screen that
  booted in HD, confirming the display change and then logging in terminates
  the client in `rt4.Js5Compression.uncompress` via
  `LoginManager.rebuildMap` (`logs/phase1-client-sd.log`). Reproduced on the
  untouched Phase 0b baseline (`logs/phase1-baseline-sd.log`), so it is
  pre-existing. Exact trigger and workaround are in `RECON.md` §14. Not fixed
  (no small/obvious cause was found).
* **SD camera verified** with synthetic X input against the SD canvas:
  middle-drag, wheel zoom in/out, pitch max/min and arrow keys all behave like
  the HD results.
* **Out of the tutorial.** The server's `::tele`/`::to` commands are ADMIN
  (`TeleportCommandSet.kt`), and `Skippy` (NPC 2796, spawn 3096,3108) sets
  tutorial stage 71 and teleports to 3141,3089. The NPC could not be clicked
  through the tutorial UI, so the client's built-in admin shortcut was used
  instead: Ctrl+Shift+click on the world map calls `Cheat.teleport`
  (`InterfaceList.java`), which is only active for staff (`noauth_default_admin`
  makes the account admin). Searching "Lumbridge" and Ctrl+Shift-clicking sent
  `::tele 0,50,50,21,9` (tile 3221,3209); the map's "You are here" moved.
  The world map has no reachable close control in the SD viewport, so the
  client was restarted; the character persisted at Lumbridge (church graveyard)
  and the tutorial progress overlay stayed at stage 1.
* **Click-walk** was confirmed at several camera settings in Lumbridge: spawn to
  a north-west tile, then after a yaw change, then at minimum pitch, then at
  zoom 1.15^4. Each click moved the player; the last one walked through the
  church doorway.
* **Collision** was exercised in the town and inside the church at both pitch
  limits: max pitch lifts the camera above the church roof (roof visible from
  above), min pitch pulls the camera in at the church wall/stairs instead of
  clipping through them.
* **`cameraZoomStep` and `cameraZoomSmoothing` are now config keys**
  (`GlobalJsonConfig` fields, copied to `GlobalConfig.CAMERA_ZOOM_STEP` /
  `CAMERA_ZOOM_SMOOTHING` in `client.mainLoad`, present in `client/config.json`
  at 1.15 / 0.35). `:client:compileJava` is BUILD SUCCESSFUL.

### Tested and how

Local server on 43595 (`server.jar`, PID 390603). Client run with
`./gradlew --no-daemon run`; SD canvas 765x503 at window offset +129,+28, clicks
computed from `xwininfo` absolute geometry because the window is on DP-3 at
2688,350 under Xwayland.

| Check | Result | Evidence |
|---|---|---|
| Fresh SD login | SD login screen, character design, tutorial house; no exception | `phase1b_sd_tutorial.png` |
| SD middle-drag | 144x72 px middle-drag rotated yaw and raised pitch; view coherent | `phase1b_sd_drag.png` |
| SD zoom in | 6 wheel-up notches drove the camera into the house wall (closest zoom) | `phase1b_sd_zoom_in.png` |
| SD zoom out | 12 wheel-down notches pulled back to an exterior view of the house | `phase1b_sd_zoom_out.png` |
| SD pitch max | Up 4 s reached the top-down clamp; 3 s more changed only NPC/chat animation (AE 8630 px of 385k) | `phase1b_sd_pitch_max.png`, `phase1b_sd_pitch_max_held.png` |
| SD pitch min | Down 6 s reached the ground-level clamp | `phase1b_sd_pitch_min.png` |
| SD arrow yaw | Left 2 s rotated the view | `phase1b_sd_arrows.png` |
| Admin teleport | World-map Ctrl+Shift-click logged `::tele 0,50,50,21,9`; map marker moved to Lumbridge | `phase1b_sd_lumbridge.png` |
| Click-walk, yaw 0 | Click north-west of the player moved him to the church wall | `phase1b_sd_walk_1.png` |
| Click-walk, yaw changed | Left 1.5 s then click moved him again | `phase1b_sd_walk_yaw.png` |
| Click-walk, min pitch | Down 4 s then click moved him | `phase1b_sd_walk_pitchmin.png` |
| Click-walk, zoomed | 4 wheel-up notches then click walked him through the church door | `phase1b_sd_walk_zoomin.png` |
| Town collision | Max pitch over the graveyard; min pitch against the church wall | `phase1b_sd_town_pitchmax.png`, `phase1b_sd_town_pitchmin.png` |
| Inside-building collision | Max pitch above the church roof; min pitch stopped at the staircase/wall | `phase1b_sd_inside_pitchmax.png`, `phase1b_sd_inside_pitchmin.png` |

### Unverified

* **Cave collision**: no cave was reached. The world map could not be closed in
  SD (no close control in the 765-wide viewport; Escape does nothing while it is
  open), and chat commands could not be typed because the tutorial overlay keeps
  Quick Chat on. Needs a character past the tutorial or a working close path.
* **Interface scrolling**: the tutorial progress overlay covers the chat box, so
  there was no scrollable list to wheel over. Wheel notches over that overlay
  reached the 3D view and nudged the camera, which is the documented design
  (only scrollable interfaces consume a notch), so it is not evidence of a bug.
* **Tutorial completion via Skippy**: the skip dialogue was read in the server
  source but never reached in the client.
* **Config values**: the two new keys compile and load, but only the defaults
  were exercised; changed values were not tested at runtime.

### Next step

Phase 2 is not started. Phase 1b leftovers are the cave and interface-scroll
tests; both need a character outside the tutorial (Skippy skip or a finished
tutorial).

## Phase 1c: headless testing, cave collision, interface scroll (2026-11-29)

### Done

* **Headless rig.** `tools/vx` (committed) runs every client launch, `xdotool`
  call and screenshot inside the `xvfb` distrobox Fedora container, on
  `DISPLAY=:99` (`Xvfb 1280x800x24 +extension GLX`), with `WAYLAND_DISPLAY`
  unset and `LIBGL_ALWAYS_SOFTWARE=1` / `GALLIUM_DRIVER=llvmpipe`. It starts the
  container and Xvfb on first use. Setup commands are in `docs/RUNNING.md`.
* **Isolation proved before any client work.** Real display pointer was
  `(2778,1088)` before and after a headless `mousemove 640 400` + click; the
  headless pointer reported `(640,400)` on `:99`; `xdotool search --name
  2009Scape` on `DISPLAY=:0` returned 0 windows before the headless launch.
  `Xvfb :99` was running as a container process, not on the desktop, and every
  later capture came from that root window.
* **Old client and server stopped** (client PID 433117, server PID 390603) before
  the headless work started. The server was restarted only for the tests below.
* **Out of the tutorial without touching server source.** `persist_accounts`
  is false, so a save-file edit is impossible; Quick Chat could not be switched
  off from the tutorial chat. The in-game skip was used instead (Skippy ->
  "Yes, I'd like to skip the tutorial.", then the Magic instructor dialogue ->
  "Yes, I'm ready" -> "I'm ready to go now"). Result: 100%, teleported to
  Lumbridge, normal chat, `::tele` accepted. Steps are in `docs/RUNNING.md`.
* **Cave collision verified** in the Varrock Sewers (`::tele 3237 9858 0`, the
  server's `SEWER_LOCATION`). At max pitch the camera rises to a top-down floor
  plan with the sewer walls intact and no ceiling clipping; at min pitch it
  stops against the sewer wall instead of passing through it.
* **Wheel scrolling over a real list verified.** The Quest List tab was opened
  and 5 wheel-down notches over the list scrolled it from the top of the Free
  Quests list down to Romeo & Juliet and the Members' Quests heading. The 3D
  view was unchanged apart from 212 px of hover/animation noise (0.13% of the
  compared 520x320 region), so the wheel scrolled the interface and did not zoom.

### Tested and how

All input and captures through `tools/vx`. Screenshots are root captures at
1280x800; SD canvas 765x503 at +257+44 on screen.

| Check | Result | Evidence |
|---|---|---|
| Isolation | Real pointer unchanged at (2778,1088); no client window on `:0`; headless pointer moved on `:99` | terminal output recorded above, and in `docs/RUNNING.md` |
| Tutorial skip | Skippy skip + Magic instructor hand-off -> 100%, Lumbridge, normal chat | client title `2009Scape [Local] - Cavetest1xca`; `::tele` worked after |
| Cave: spawn | Varrock Sewers rendered with water channel, pipes and cave minimap; player alive | `phase1c_cave_sewer.png` |
| Cave: max pitch | Top-down floor plan, walls and corridors intact, no ceiling/void clipping | `phase1c_cave_pitchmax.png` |
| Cave: min pitch | Camera stops at the sewer wall, no clipping through it | `phase1c_cave_pitchmin.png` |
| Scroll list | Quest List scrolled from Free Quests to Members' Quests with 5 wheel-down notches | `phase1c_scroll_list_before.png`, `phase1c_scroll_list_after.png` |
| Scroll does not zoom | 3D region diff 212 px of 166,400 (0.13%), no zoom change | `phase1c_scroll_before.png`, `phase1c_scroll_after.png` |

### Broken / unverified

* **HD under Xvfb crashes.** Selecting HD on the login screen gives a native
  `SIGSEGV (0xb) at pc=0x0` in
  `jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0`, called from
  `X11GLXContext.setSwapIntervalImpl2` during `X11GLXContext.createImpl`
  (hs_err summary at the end of `logs/phase1c-hd.log`). The client then exits. No HD behaviour was tested headless; it remains verified only from the
  earlier real-GPU sessions (Phase 1/1b).
* No FPS, MSAA sample count or driver-limit number from this phase is a real-GPU
  result: Xvfb would be llvmpipe. None are reported.
* The Lumbridge Swamp Caves were tried first but killed the unlit character
  ("tiny biting insects swarm all over you"), so the sewer was used for the cave
  test instead. That is game behaviour, not a camera bug.
* Click-walk in the cave was not re-tested headless; Phase 1b already covered
  click-walk in Lumbridge.

### Next step

Phase 2 is not started. Every future runtime test uses `tools/vx`; the real
display is not used for client launches or input.

## Phase 2, item 1: configurable MSAA (2026-11-29)

### Done

* `GlRenderer.init` now takes a sample count, not a multiplier. The old path was
  `Preferences.antiAliasingMode * 2` passed into `init`, which then did
  `setNumSamples(numSamples * 4)` — the in-game "2x"/"4x" options asked for 16x
  and 32x. The request is now passed straight to `GLCapabilities.setNumSamples`.
* New `GlobalConfig.MSAA_SAMPLES` (default 4) is read from `config.json` key
  `msaaSamples` in `client.java`. Accepted values are `0` (off), `2`, `4`, `8`
  and `16`; anything else is clamped to the nearest step below it by
  `GlRenderer.clampSamples` (0 and negatives -> off, 3 -> 2, 32 -> 16).
* The granted count is read back after the context is current:
  `GL_MAX_SAMPLES` (0x8D57) and `GL_SAMPLES` (0x80A9). If the driver granted
  fewer samples than requested, the client prints
  `MSAA: driver max Nx, requested Nx, using Nx`; after a successful start it
  prints `MSAA: requested Nx, granted Nx`. This is the driver-side clamp: the
  request is always the config value, the context carries whatever the driver
  actually gives.
* Safe fallback: if a multisampled context cannot be created, `init` retries
  once with no multisampling and logs
  `MSAA: Nx context failed (code), retrying without multisampling`. SD mode is
  untouched.
* `Preferences.decode` no longer does `antiAliasingMode = windowMode`. The
  in-game display options now set `GlobalConfig.MSAA_SAMPLES` to 0/2/4 alongside
  `Preferences.antiAliasingMode` (0/1/2), so the existing 2x/4x buttons still
  work without the double multiplication. Safe mode also forces samples to 0.
  Because the preferences file has no AA byte, the in-game option is seeded from
  the config at startup (8x/16x display as the 4x button).

### Tested

| Check | Result |
|---|---|
| `./gradlew --no-daemon compileJava` | BUILD SUCCESSFUL |
| `msaaSamples` read from `config.json` | client log line `Config: MSAA samples = 4` on start |
| Clamp mapping (offline harness calling `GlRenderer.clampSamples`) | -8,0,1 -> 0; 2,3 -> 2; 4,7 -> 4; 8,12 -> 8; 16,32 -> 16 |
| SD startup unchanged, headless | login screen rendered on Xvfb `:99`, no new errors (only the known `SourceDataLine`/audio NPEs) — `phase2_msaa_login.png` |

### Real-GPU check (RTX 4090, NVIDIA 620.73.04, run 2026-11-29)

Run once on the real display at the user's explicit request, login screen only;
everything else in this project stays on Xvfb. HD was selected from the login
screen and the client log gave:

| `msaaSamples` | log |
|---|---|
| 4 | `MSAA: requested 4x, granted 4x` |
| 8 | `MSAA: requested 8x, granted 8x` |
| 16 | `MSAA: driver max 32x, requested 16x, using 2x` / `MSAA: requested 16x, granted 2x` |

So 4x and 8x are honoured. The same run exposed the 16x problem: requesting 16x
produced `GL_SAMPLES = 2`, which is worse than 8x, because JOGL answers an
unavailable 16x request with a 2-sample fbconfig instead of failing.

`GlRenderer.clampToAvailableSamples` now asks `GLDrawableFactory.getAvailableCapabilities`
which multisample configs the driver actually offers and moves an oversized
request down to the highest offered step (0 if it offers none), before any
context is created. This driver offers 2, 4 and 8 samples, so `msaaSamples: 16`
now logs:

```
MSAA: driver offers 2,4,8 samples
MSAA: 16x is not offered by this driver, using 8x instead
MSAA: requested 8x, granted 8x
```

No config value can therefore land below the next lower step. `msaaSamples: 16`
stays in the accepted values and means "request 16x, take the highest offered".
`phase2_msaa_hd_4x.png` is the HD login screen from the earlier 4x run.

Two problems found and fixed during this check:

* The safe-mode block in `client.mainLoad` forced `MSAA_SAMPLES = 0`, and safe
  mode is sticky, so every start after the first session logged
  `MSAA: requested 0x` even with `msaaSamples: 4`. The line was removed; safe
  mode still forces the window to SD, which is its actual purpose.
* A "re-create the context at the granted count" attempt made HD fail to
  re-initialise on the same canvas and dropped the client to SD, so it was
  reverted. The granted count is logged and used as-is.

Still unverified: the no-multisampling fallback (no such failure on this
driver) and the in-game 2x/4x buttons, which were not clicked during this run.
The 16x clamp was re-checked on the real GPU after the fix and logged the three
lines above; 4x was not re-run afterwards because the clamp only narrows
requests above the offered maximum (the driver's list contains 4).

## Phase 2, item 2: anisotropic filtering (2026-11-29)

### Done

* New `GlobalConfig.ANISOTROPIC_FILTERING`, default `0` (off), read from
  `config.json` key `anisotropicFiltering` in `client.java`. Accepted values are
  `0` (off), `2`, `4`, `8` and `16`; the startup log prints
  `Config: MSAA samples = Nx, anisotropic filtering = Nx`.
* `GlRenderer` queries `GL_EXT_texture_filter_anisotropic` when the HD context
  is created, reads `GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT` (0x84FF) and resolves
  the request with `resolveAnisotropy`: off when the extension is missing or the
  driver maximum is below 2, otherwise the requested step clamped to the
  driver's maximum (16x on an 8x driver becomes 8x; 12x maximum yields 8x).
  It logs either
  `Anisotropy: requested 16x, using 16x (driver max 16x)` or
  `Anisotropy: GL_EXT_texture_filter_anisotropic unavailable, using off`.
* `GlTexture.bind` now sets `GL_TEXTURE_MAX_ANISOTROPY_EXT` (0x84FE) on terrain
  and model textures, but only in the mipmapped branches (`mipmapMode` 1 and 2).
  The `mipmapMode == 0` branch keeps `GL_LINEAR` without mipmaps, where
  anisotropic filtering has no effect, so it is left alone. This covers the
  ground, wall and object textures that come through `Js5GlTextureProvider`.
* Off is the default, so nothing changes unless the config asks for it; SD mode
  never reaches this code.

### Tested

| Check | Result |
|---|---|
| `./gradlew --no-daemon --offline compileJava` | BUILD SUCCESSFUL |
| `resolveAnisotropy` mapping (throwaway harness, no display) | 0→0, 1→0, 2→2, 3→2, 4→4, 8 (max 32)→8, 16 (max 16)→16, 16 (max 8)→8, 16 (max 12)→8, 16 unsupported→0, -4→0 |
| SD startup under Xvfb with `anisotropicFiltering: 0` | login screen renders, log line `Config: MSAA samples = 4, anisotropic filtering = 0x`, no exceptions — `phase2_aniso_sd_login.png` |

### Unverified — needs a check on the 4090

* HD cannot start on Xvfb (Phase 1c `glXQueryDrawable` SIGSEGV), so the
  extension query, the parameter application and any visual difference were not
  observed here.
* To check: set `"anisotropicFiltering": 16`, start HD, and read
  `Anisotropy: requested 16x, using 16x (driver max 16x)` (or the lower maximum
  the driver reports). Then look at ground and walls stretching away at a
  grazing angle and compare with `0`; textures here are 64 or 128 px with four
  mip levels, so the gain may be subtle rather than dramatic.
* In-game switching is not wired: the value is read at startup only, like the
  other `config.json` tunables.

## Phase 2, item 3: frame rate cap and vsync (2026-11-29)

### Done

* New `GlobalConfig.FPS_LIMIT`: `0` follows the monitor refresh rate, `-1` is
  uncapped, any other value is an explicit frame cap. New
  `GlobalConfig.VSYNC` (default false) sets swap interval 1 instead of 0.
  Both are read from `config.json` keys `fpsLimit` and `vsync`.
* `GameShell.applyFpsConfig()` is the single place that applies them. It is
  called when the frame is created and again from `client` right after
  `config.json` is read, so the config wins over the monitor default. The
  `-DclientFps` system property still takes precedence over both.
  It logs `FPS: 30 fps target, monitor 60 Hz, vsync off`.
* `setFpsTarget` now treats any value `<= 0` as uncapped (render interval 0)
  instead of dividing by zero, and the render loop only sleeps when the
  computed interval is positive — `Thread.sleep` rejects negatives, which is
  what uncapped mode produces.
* `GlRenderer.setSwapInterval` is the only swap-interval writer; `initGlState`
  uses it with `GlobalConfig.VSYNC`, so HD contexts get interval 1 when vsync is
  on, and switching HD mode re-applies it. SD never had a swap interval.
* The decoupled loop itself is untouched: game logic still runs on the fixed
  20 ms update rate; only the render interval and the swap interval change.

### Tested

| Check | Result |
|---|---|
| `./gradlew --no-daemon --offline compileJava` | BUILD SUCCESSFUL |
| `setFpsTarget` interval math (reflection harness, no display) | 30→33,333,333 ns, 60→16,666,666, 144→6,944,444, 240→4,166,666, 0→0, -1→0 |
| SD + `fpsLimit: 30`, Xvfb | log `FPS: 30 fps target, monitor 60 Hz, vsync off` after the initial 60 default; login screen renders — `phase2_fps30_sd_login.png` |
| SD + `fpsLimit: -1` (uncapped), Xvfb | log `FPS: uncapped, monitor 60 Hz, vsync off`; client runs, no `IllegalArgumentException` from the sleep path — `phase2_fps_uncapped_sd_login.png` |
| Default (`0`) | falls back to the monitor rate (logged 60 on the 60 Hz Xvfb screen) |

### Unverified — needs a check on the 4090

* Actual measured frame rate. Headless SD has no reliable FPS number (the
  `::fpson` overlay needs a logged-in character and a tutorial-free account),
  so only the applied target was verified, not the achieved rate.
* Vsync: HD-only, cannot start on Xvfb. To check: `"vsync": true`, HD, and
  confirm the frame rate sits at the monitor refresh with no tearing.
* Uncapped in HD: check `"fpsLimit": -1` gives more frames than the monitor rate
  (and that it does not peg a CPU core needlessly). `::fpson` shows the rate.

## Phase 2, item 4: draw distance — documented skip (2026-11-29)

No code change. The loaded world is a fixed 104x104 tile region, so raising the
draw distance cannot reveal more geometry:

* `client.java` creates `new CollisionMap(104, 104)` for all four planes.
* `LightingManager.initLightGrid` allocates `[4][104][104]`.
* `ScriptRunner.tileEntityCounts` is `new int[104][104]`.
* `MiniMap` and `SceneGraph` iterate 104x104 tile arrays.
* `LoginManager` calls `SceneGraph.init(GlRenderer.enabled ? GlobalConfig.TILE_DISTANCE : 25, ...)`.

`GlobalConfig.TILE_DISTANCE` is 56 (the original was 28), so `VIEW_DISTANCE` is
7168 units = 56 tiles, which is already past the 52-tile half-width of the
loaded region. Raising it only moves the far clip and fog beyond geometry that
does not exist. Lowering it would bring fog in sooner, which is a taste
setting, not a quality one, and it also feeds `SceneGraph.init`, so it is not
a free knob.

Decision: not exposed in `config.json`. The constant stays at 56 and this note
records why. Phase 2, item 4 is closed as "no action needed/counterproductive".

## Phase 2, item 5: visual parity audit (2026-11-29) — comparison pending

This item asks for a visual comparison of fog, lighting, shadows and water
between HD and SD. HD cannot start on Xvfb (Phase 1c SIGSEGV), so no comparison
was run and no visual claim is made. What follows is a source-level audit of the
parts that decide those effects, plus the exact things to look at in one real
HD session.

Reviewed and found consistent:

* **Fog** (`FogManager.setFogParams`): linear fog from
  `VIEW_DISTANCE - 2 * VIEW_FADE_DISTANCE` (6144 units, 48 tiles) to
  `VIEW_DISTANCE - VIEW_FADE_DISTANCE` (6656 units, 52 tiles). The far clip is
  7168 (56 tiles), so everything past the scene edge is fully fogged before it
  can pop; nothing is drawn un-fogged out to the clip plane.
* **Underwater fog** (`UnderwaterMaterialRenderer`): pushes the fog start to
  6144 and disables depth writes for the water pass, matching the surface
  approach rather than hardcoding an old 28-tile distance.
* **Lighting** (`FogManager.setLightParams`, `LightingManager`): GL lighting uses
  the same ambient/diffuse values that `FogManager.init` sets from the
  brightness preference; `LightingManager.updateLightsForWallPiece` is gated on
  `Preferences.highDetailLighting`, so turning that option off removes dynamic
  lights in both paths instead of leaving HD lit.
* **Water fade** (`WaterMaterialRenderer`): near/far are derived from
  `VIEW_DISTANCE`/`VIEW_FADE_DISTANCE` and clamped below the fog end, so it
  cannot outlive the fog band.

Recorded as "look at this in HD" rather than bugs:

* Water's fade start is `2662.4 + (pitch - 128) * 0.5` units, roughly 21 tiles
  at a mid pitch. It is not scaled by wheel zoom, so when zoomed far out the
  water detail boundary may look closer than expected. Aesthetic, not proven
  wrong.
* `GlRenderer.checkContext` deliberately returns failure for Mesa software
  renderers (`vendor.contains("mesa") -> result |= 1`), which is why HD stays
  SD on llvmpipe even before the GLX crash. Intentional, not a bug.

To close this item, one HD session on the 4090 needs to check: the fog band at
the scene edge (no visible pop or sharp line), lighting continuity when walking
across chunk boundaries at night, shadow edges on ground tiles and character
shadows, water surface seams and the fade boundary at default and maximum zoom,
and underwater fog compared with SD.

## Phase 3, step 1: shell plan (2026-11-29)

Wrote `docs/SHELL_PLAN.md` from the RuneLite source (no code copied yet):

* measured the packages (`ui` 96 files/16.5k lines, `ui/components` 23/3.5k,
  `ui/laf` 8/813, `ui/overlay` 46/8.4k, `plugins/config` 15/4.8k, `config`
  34/5.4k, all plugins 921/171.5k, `runelite-api` 299 files, 679 binary assets);
* walked the dependencies of `ClientUI`, `ClientToolbar`, `ClientPanel`,
  `ConfigPlugin`, `PluginManager` and `ConfigManager`, grouped as copy as-is /
  copy and modify / stub / drop, with the specific edits needed for RT4
  hosting, canvas sizing and branding;
* listed the libraries actually needed (Guice 4.1, Guava 23.2, Gson, Lombok,
  FlatLaf — stock, not the `net.runelite` fork — slf4j/logback, commons-text,
  javax.inject) and those to drop (LWJGL, protobuf, HTTP/rlawt/discord/jagexauth);
* audited the assets: RuneLite logo/splash must be replaced, `runescape*.ttf`
  must not ship (Jagex-derived), `notification.wav` origin unclear;
* inventoried every phone-home component (Updater, RuntimeConfigLoader,
  SessionClient/account sync, PluginHub, Discord/party/telemetry, three files
  with hardcoded `runelite.net`/`runelite.com`) and the `~/.runelite` directory;
* recorded the risks (ClientUI size, FlatLaf fork, ConfigManager profiles,
  PluginManager scanning 921 plugins, applet hosting) and the go/no-go
  criterion for step 3 unchanged.

No files were copied into the project, so `docs/THIRD_PARTY.md` is untouched
until step 2.

## Phase 3, step 2: shell module skeleton (2026-11-29)

Added a `shell` subproject on Java 11 (`settings.gradle`, `shell/build.gradle`)
containing the vendored RuneLite packages and a compiling stub layer. No
behaviour yet: nothing launches, nothing is wired to the client.

Copied, headers untouched (318 files total):

* `runelite-api` wholesale, including `com/jagex/oldscape/pub/OAuthApi.java`
  which lives in that tree (299 files).
* `net/runelite/client/ui/laf/*` (8), `ColorScheme`, `NavigationButton`,
  `PluginPanel`, `Activatable`, `DynamicGridLayout`.
* `net/runelite/client/util/`: `ImageUtil`, `SwingUtil`, `ColorUtil`, `Text`,
  `JagexPrintableCharMatcher`.

Replaced, not copied: `net/runelite/client/ui/FontManager` now returns platform
sans-serif fonts instead of loading `runescape*.ttf` (Jagex-derived). Recorded in
`docs/THIRD_PARTY.md`, which lists every copied file and includes the RuneLite
BSD-2-Clause text. No images, fonts or sounds were copied.

Libraries added to `shell/build.gradle`: Guice 4.1 (`no_aop`), Guava 23.2,
Gson 2.8.5, javax.inject 1, slf4j-api 1.7.25, commons-text 1.2, FlatLaf 3.4
(stock, not the RuneLite fork), Lombok 1.18.30, jsr305, JetBrains annotations.

Tested:

| Check | Result |
|---|---|
| `./gradlew :shell:compileJava` | BUILD SUCCESSFUL |
| `./gradlew :client:compileJava` after the settings change | BUILD SUCCESSFUL |
| License headers | 301 of 318 files carry the original BSD header; the 17 others are the generated ID tables (no header upstream) plus the replacement FontManager |

Still not present (deliberately): `ClientUI`, `ClientToolbar`, `ClientPanel`,
components, `config`, `plugins/config`, `PluginManager`, the RT4 adapter. Those
arrive in steps 2b-3, each added to `THIRD_PARTY.md` as it lands.

## Phase 3, step 2b: ClientUI and shell support packages (2026-11-29)

Vendored the real shell window and the packages it needs, then filled the gaps
with small replacements so the module compiles as a unit. Still no launch: the
shell has no entry point and the RT4 adapter does not exist yet.

Copied (headers untouched):

* `ui/ClientUI`, `ClientToolbar`, `ClientToolbarPanel`, `ClientPanel`,
  `ContainableFrame`, `MultiplexingPluginPanel`, `UnitFormatterFactory`.
* `events/*` (20 of 26; see omissions), `eventbus/*`, `input/*`.
* `config/*` except the account/sync files; `util/HotkeyListener`,
  `LinkBrowser`, `OSType`, `WinUtil`, `ReflectUtil`, `RunnableExceptionLogger`.
* `ui/overlay/components/ComponentConstants` (needed by `RuneLiteConfig`).

Written for 9Lite (not RuneLite code):

* `ConfigManager` - in-memory `getConfiguration`/`setConfiguration`/
  `unsetConfiguration` with typed getters, replacing the file/profile/HTTP
  implementation.
* `ClientThread` - interface with `invokeLater(BooleanSupplier)`/`invoke`/
  `isClientThread`, ready for the adapter to implement on the RT4 thread.
* `OSXFullScreenAdapter` - no-op; RuneLite's needs Apple's JDK-only
  `com.apple.eawt`.
* `FlatNativeWindowsLibrary` - shim reporting itself unloaded so the vendored
  `ContainableFrame` skips RuneLite's FlatLaf-fork native call.

Modified RuneLite file: `ClientUI` low-memory dialog no longer links RuneLite's
Discord; it tells the user to raise `-Xmx`. `RuneLiteProperties` is gone with it.

Not copied: `config/ConfigClient`, `ProfileManager`, `Profiles`,
`ConfigInvocationHandler` (account sync/profiles - no account service), and the
six events that depend on the overlay/game packages. All recorded in
`docs/THIRD_PARTY.md`.

Dependencies added: JNA 5.9.0 and jna-platform 5.9.0 (`WinUtil`).

Tested:

| Check | Result |
|---|---|
| `./gradlew :shell:compileJava` | BUILD SUCCESSFUL (389 source files) |
| RuneLite URLs/phone-home strings in `shell/src/main/java` | 0 matches for `runelite.net`, `runelite.com` or `http(s)://*runelite` |
| `:client:compileJava` | unaffected, settings unchanged since `e781a39` |

Next: step 3, the go/no-go adapter spike - a `LiteUI` that constructs the frame,
a `Client` stub or RT4 adapter, and one headless Xvfb launch to prove the shell
window appears before wiring plugins.

## Phase 3, step 3a: shell window smoke test (2026-11-29)

First launch of the vendored shell. Status: **partial** - the window is proven,
the RT4 game is not attached yet.

Added:

* `LiteUI` (shell entry point). Builds a Guice injector with the placeholder
  `Rt4ClientAdapter`, `ConfigManager`, `RuneLiteConfig` defaults, `ClientThread`
  and the `safeMode`/`runelite.title` constants, registers `ClientUI` on the
  event bus, then calls `ClientUI.init()` and `show()`. `--smoke-test <ms>` exits
  after that many milliseconds.
* `Rt4ClientAdapter` - generated implementation of all 314 `Client`/`GameEngine`
  methods; real bodies only for `getCanvas`, `getRealDimensions`,
  `getMouseCanvasPosition`, viewport offsets, `getGameState` (LOGIN_SCREEN) and
  thread queries. Everything else returns a default, as the plan allows.
* `LiteIcons` - generated window icons and sidebar chevrons. `ClientUI` no longer
  loads `runelite_*.png` or `open*.png`.
* RuneLite's `RuneLiteLAF.properties`, which was the missing piece for the dark
  look and the custom tabbed pane. Without it the sidebar style threw
  `UnknownStyleException: variableSize` and the stock FlatLaf UI was used.
* `:shell:runShell` Gradle task (`JavaExec`, 20-second smoke test).

Tested (headless, `tools/vx` -> Xvfb `:99`, Mesa llvmpipe, no real display):

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL, 393 source files |
| `tools/vx ... :shell:runShell` | BUILD SUCCESSFUL in 38s; no exception or FlatLaf SEVERE in the log |
| window exists | `xdotool search --name 9Lite` returned window id 2097156 |
| screenshot | `docs/screenshots/phase3_shell_smoke.png` (root) and `phase3_shell_window.png` (window) |

What the screenshots show: a 765x503-class dark frame on black, a faint
vertical divider at about three quarters width (the sidebar boundary) and a thin
toolbar line at the top. No navigation buttons, no title text, no game image -
correct for this stage, because no plugins/navigation are registered and the
adapter is a blank canvas. This is **not** the RuneLite sidebar with icons yet,
and it is not visual evidence of parity.

What this proves: the vendored `ClientUI`, `ClientPanel`, toolbar panel and
RuneLite LAF construct and display inside this project on Java 11, and the
`Client` interface can be satisfied by a generated adapter.

What it does **not** prove: RT4 rendering or input inside the frame, HD or SD,
sidebar navigation, config or plugins, tray icon behaviour, or real-GPU output.
Those are step 3b.

Step 3b plan (the rest of the spike):

1. Host the RT4 applet/canvas in `ClientPanel` instead of the blank adapter.
   `GameShell.addCanvas()` adds the game canvas to `GameShell.frame` (or
   `signLink.applet` when `frame == null`), so either point `signLink.applet` at
   an applet mounted in `ClientPanel`, or reparent `GameShell.canvas` after
   `startApplication` and neutralise RT4's later `replaceCanvas` re-adds.
2. Map `getGameState` to RT4's login state and fire `GameStateChanged`; fill
   `getRealDimensions`, `getMouseCanvasPosition` and the viewport offsets from
   `GameShell.canvas`.
3. Launch twice headless (SD and HD) against the local server, screenshot each,
   and record the go/no-go verdict with the specific blockers if any.

## Phase 3, step 3b: RT4 attached to the shell (2026-11-29)

**Verdict: go.** The vendored `ClientUI` hosts the running RT4 client, renders
its login screen, and forwards mouse input to it. The remaining shell features
(config, plugins, navigation) are step 4 work, not blockers.

How the game was attached:

* `Rt4ClientAdapter` is now a `JPanel` container instead of a bare `Canvas`.
  `startGame()` runs `rt4.client.main` on a helper thread, waits for
  `GameShell.canvas` (60 s cap), then on the EDT disposes RT4's own frame,
  clears `GameShell.frame`, points `GameShell.signLink.applet` at an `Applet`
  hosted in the panel, and moves the canvas into it.
* `getGameState()` returns LOGGED_IN when `PlayerList.self` exists, otherwise
  LOGIN_SCREEN; `getRealDimensions()` returns the canvas size;
  `getMouseCanvasPosition()` reads RT4's `Mouse.currentMouseX/Y`;
  `getCanvas()` returns `GameShell.canvas`.
* `LiteNavigation` adds one placeholder sidebar entry (9Lite icon, dark
  `PluginPanel`) so the sidebar and its toolbar strip have content. It is
  package-local to `net.runelite.client.ui` so `ClientUI.addNavigation` stays
  untouched.
* One core-client change: `GameShell.getCurrentDevice()` falls back to `canvas`
  when `frame` is null. Without it RT4 crashed with an NPE in
  `mainRedrawWrapper` after the frame was detached (the shell always detaches
  it). No `@OriginalMember` annotations were on the method; the change is two
  lines plus a comment.
* `shell` now depends on `:client`; `:shell:runShell` runs with `client/` as the
  working directory so `config.json` and the cache resolve, and takes
  `-PsmokeMs=` for the auto-exit. `slf4j-simple` added at runtime so ClientUI's
  log lines are visible.

Tested (headless, `tools/vx` -> Xvfb `:99`, Mesa llvmpipe, local server on
43595, no real display):

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| launch against local server | RT4 loaded cache/plugins, connected to `127.0.0.1:43595`, login screen rendered |
| window | `9Lite` frame, 766x503 without sidebar, 796x503 with the sidebar strip, canvas at 765x503 |
| input | `xdotool` click on "Log In" switched the RT4 login screen to the username/password form |
| sidebar | clicking the tab strip expanded the 242 px dark RuneLite sidebar showing the placeholder panel |
| screenshots | `docs/screenshots/phase3_shell_rt4.png` (login in shell), `phase3_shell_rt4_loginclick.png` (after click), `phase3_shell_rt4_sidebar3.png` (sidebar open) |

Known issues / unverified:

* Audio: headless has no sound device, so RT4 logs
  `IllegalArgumentException: No line matching interface SourceDataLine` twice and
  a following NPE from the music path. It does not stop the client; real-display
  audio is unaffected as far as this run can tell.
* HD inside the shell is **unverified**. This run used RT4's default (SD).
  HD under Xvfb previously crashed in `setSwapIntervalImpl2`, and the reparented
  canvas has not been tried in HD yet.
* No login into the world was attempted through the shell; only the login
  screen and the click that opens the credential form were verified.
* The canvas is reparented after RT4 creates it. It survives normal redraws
  (screenshots are stable over ~2 minutes), but `replaceCanvas`/display-mode
  changes and window resize have not been exercised beyond the panel resize
  path.
* ClientUI's tray icon, custom chrome, config persistence and `GameStateChanged`
  title updates are not exercised.
* Everything here is llvmpipe; no GPU claim is made.

Next: step 4 - configuration button, plugin list and config panels backed by a
local-file `ConfigManager`, and a real `PluginManager` that turns this
placeholder navigation into plugin-driven entries.

## Phase 3, step 4a: file-backed config and Configuration panel (2026-11-29)

Status: **partial**. The configuration foundation and a working settings panel
are in; RuneLite's own `ConfigPlugin`/`PluginListPanel`/`PluginManager` are not
vendored yet.

Done:

* `ConfigManager` replaced the in-memory placeholder. It now:
  * stores values in `9lite-config.json` (override with
    `-D9lite.config=<path>`), reloaded at startup and saved on every change;
  * implements config interfaces with `java.lang.reflect.Proxy`, taking defaults
    from the interface's `default` methods (`MethodHandles.privateLookupIn`), so
    `RuneLiteConfig` and future plugin configs need no hand-written defaults;
  * converts booleans, ints, longs, floats, doubles, strings, enums,
    `Dimension` (`WxH`) and `Color` (ARGB hex);
  * posts `ConfigChanged` on the event bus when a value actually changes.
* `LiteConfigPanel` (9Lite code) renders every non-hidden `@ConfigItem` of
  `RuneLiteConfig` with the vendored `PluginPanel`/`ColorScheme`:
  checkboxes, combo boxes, spinners, text fields and dimension fields, sorted by
  `position`, with descriptions as tooltips.
* `LiteNavigation` now adds a **Configuration** sidebar button (generated gear
  icon) instead of the placeholder panel.

Tested:

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| `:shell:runShell --args=--config-self-test` | file written; `lockWindowSize=true`, `uiWindowOpacity=90` after reloading a fresh manager; `rememberScreenBounds` default `true` resolved from the interface |
| `:shell:runShell --args=--config-panel-test` | finds the "Lock window size" checkbox, clicks it, file exists, fresh manager reads `true` |
| live headless run + `xdotool` click on the gear | sidebar opens with the Configuration panel (screenshot `docs/screenshots/phase4_config_panel.png`) |
| `xdotool` clicks on individual controls | **did not register** under Xvfb; persistence was therefore verified through `--config-panel-test`, not through a real click |

What the screenshot shows: 242 px dark sidebar titled "Configuration", rows
"Game size 765x503", "Resize type Keep game size", "Lock window size",
"Contain in screen RESIZING", "Remember client position", "Enable custom window
chrome", "Window opacity 100", "Always on top", "Exit warning Logged in",
"Show display name in title", tray options, request focus, notification sound
and volume. Several labels are ellipsised because the label column is narrow.

Known gaps, deliberately deferred to 4b:

* No plugin list, no `PluginManager`, no per-plugin config panels, no
  `@ConfigGroup` sections/`@Range`/`@Units` rendering.
* RuneLite's real `ConfigPlugin`, `PluginListPanel`, `PluginListItem`,
  `ConfigPanel`, `TopLevelConfigPanel` and `ProfilePanel` are not vendored: they
  depend on `ExternalPluginManager`, `SessionManager`, profiles, the plugin hub
  and `ScreenMarkerPlugin`. Vendoring them means cutting those dependencies,
  which is a separate change.
* `Keybind`, `FontType` and icon-based controls are not rendered.
* Config group names are still `runelite` (RuneLite's constant); the branding
  step changes user-visible strings, not the file keys.

Next: 4b - vendor `PluginManager` and the config UI with profiles/hub removed,
then register the shell's own plugins so the Configuration entry becomes a real
plugin list.

## Phase 3, step 5: Camera and Graphics settings (2026-11-29)

Status: **implemented as 9Lite plugins**. RuneLite's `PluginManager` is still
not vendored, so the settings live in a small registry of our own.

Done:

* `LitePluginManager`: two plugin entries (Camera, Graphics), enable state
  persisted under the `liteplugins` config group, `ConfigChanged` subscription
  that re-applies the plugin's settings, and `applyEnabled()` at startup.
* `LitePluginListPanel`: a second sidebar page listing each plugin with a toggle,
  name and description; clicking a row opens its settings with a `< Back` link.
* `LiteConfigPanel` generalized to any `Config` interface, so the same renderer
  draws client settings, Camera settings and Graphics settings.
* `CameraConfig` (`@ConfigGroup("camera")`): middle-mouse camera, drag
  sensitivity, invert yaw/pitch, wheel zoom, closest/furthest zoom %, zoom step
  %, zoom smoothing %, min/max pitch.
* `GraphicsConfig` (`@ConfigGroup("graphics")`): MSAA sample count, anisotropic
  filtering, FPS limit, VSync.
* Application to the game: `LitePluginManager.applyCamera()` writes
  `GlobalConfig.MIDDLE_MOUSE_*`, `MOUSEWHEEL_ZOOM`, `CAMERA_ZOOM_*` and
  `CAMERA_MIN/MAX_PITCH`, all of which `Camera` reads per event, so changes take
  effect immediately. `applyGraphics()` writes `GlobalConfig.MSAA_SAMPLES`,
  `ANISOTROPIC_FILTERING`, `FPS_LIMIT`, `VSYNC`, then calls
  `GameShell.applyFpsConfig()` for the frame-rate change.

Tested with `:shell:runShell --args=--plugin-test` (no window needed):

| Check | Result |
|---|---|
| defaults applied | drag sensitivity 2.0 |
| camera config change | setting `dragSensitivity=5` -> `GlobalConfig.MIDDLE_MOUSE_SENSITIVITY=5.0` |
| graphics config change | `fpsLimit=30` -> `FPS_LIMIT=30`; `vsync=true` -> `VSYNC=true` |
| disable plugin | with Camera disabled, `dragSensitivity=7` leaves the value at 5.0 |
| re-enable plugin | enabling Camera re-applies and sets 7.0; enabled state persisted |
| `:shell:compileJava` | BUILD SUCCESSFUL |

Headless UI run against the local server:

* `docs/screenshots/phase4b_plugin_list.png` - Plugins page: Camera and Graphics
  rows, both toggled on, with descriptions and `>` links.
* `docs/screenshots/phase4b_camera_settings.png` - Camera settings: Middle mouse
  camera, Drag sensitivity 2, Invert drag yaw/pitch, Mouse wheel zoom, zoom
  50/175/15/35 and pitch 128/512.

Known issues / unverified:

* MSAA is **not live**: `DisplayMode` creates the GL context once with
  `GlobalConfig.MSAA_SAMPLES`, so a change needs a graphics restart. The option
  description says so.
* Anisotropic filtering and FPS/VSync were applied to `GlobalConfig` in the test,
  but no live GL run was made, so the visual/frame-rate effect is unverified
  (and would be llvmpipe-only headless anyway).
* The plugin toggles were not clicked through `xdotool` (clicks on individual
  controls did not register under Xvfb in step 4a); enable/disable was verified
  through `--plugin-test`.
* Settings labels are ellipsised in the 242 px sidebar ("Drag...", "Clos...").
* Disabling a plugin does not revert settings it already applied; it only stops
  future changes until re-enabled.
* Camera and Graphics are 9Lite plugin entries, not RuneLite plugin classes;
  the list does not use `@PluginDescriptor`/`PluginManager` yet.
* Config groups `camera` and `graphics` are new keys; the `runelite` group still
  holds the client settings.

Next: vendor `PluginManager`, `Plugin`, `PluginDescriptor` and the config UI
(profiles/hub removed) so these two settings panels and their toggles run through
RuneLite's real plugin machinery.

## Phase 3, step 4b: RuneLite Plugin base (2026-11-29)

Status: **partial**. The plugin base class and descriptor are vendored and the
two 9Lite settings plugins now run through them; RuneLite's `PluginManager`
and config UI are still not vendored.

Done:

* Copied `plugins/PluginDescriptor.java` unchanged and `plugins/Plugin.java`
  with two changes: plugin data lives in `.9lite/plugin-data` (via new
  `LitePaths`), and `getPluginDirectory()` returns a `Path` instead of RuneLite's
  `Filepath`, dropping legacy directory migration.
* `CameraPlugin` and `GraphicsPlugin` are now `Plugin` subclasses annotated with
  `@PluginDescriptor(name, description, configName)`. Their previous apply logic
  moved into `startUp()`; `shutDown()` is a no-op for now.
* `LitePluginManager` entries wrap a `Plugin` instance, take the name,
  description, config name and default-enabled flag from `@PluginDescriptor`,
  and call `startUp`/`shutDown` on toggle. Config changes still re-run `startUp`
  for enabled plugins, which is idempotent.

Tested:

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| `:shell:runShell --args=--plugin-test` | all seven checks pass unchanged: defaults 2.0, camera 5.0, fps 30, vsync true, disabled stays 5.0, re-enabled 7.0, enabled persisted |

Not done (4c):

* RuneLite's `PluginManager` (672 lines) itself: it depends on `Scheduler`,
  `SplashScreen`, `GameEventManager`, `ProfileChanged` and the `RuneLite` class,
  so vendoring it means cutting those hooks and wiring plugin discovery.
* RuneLite's `ConfigPlugin`/`PluginListPanel`/`ConfigPanel`: still blocked on
  `ExternalPluginManager`, `SessionManager`, profiles and `ScreenMarkerPlugin`.
* `Plugin.startUp/shutDown` are protected upstream; the 9Lite plugins widen
  them to public so the manager in another package can call them. A vendored
  `PluginManager` would not need that.

Next: vendor `PluginManager` with the scheduler/splash/profile hooks removed and
drive the plugin list from it, or move to Phase 4 hardening if the
plugin-manager vendoring is judged low value.

## Phase 4, step 1: login through the shell (2026-11-29)

Status: **partial**. Login and world rendering through the shell work; resize is
improved but not finished; HD/SD switching and settings-across-restart are not
tested.

Tested headless (Xvfb, llvmpipe, local server on 43595):

| Check | Result |
|---|---|
| log in through the shell | clicked "Log In", typed username, Tab to password, Enter; character-creation screen ("Mouse", 2 Button / 1 Button) rendered inside the shell |
| input | keyboard reached RT4 once the canvas had focus; `xdotool type --window` (XSendEvent) did **not** work, plain `xdotool type` after focusing did |
| sidebar over live game | Configuration panel opened over the running game; `docs/screenshots/phase4_config_over_game.png` |
| screenshots | `phase4_login_screen.png`, `phase4_login_creds.png`, `phase4_world.png` (tutorial), `phase4_config_over_game.png` |

Resize: the first attempt exposed a real bug. After `xdotool windowsize` to
1150x640 the game stayed 765x503 with dead black space, because RT4 resets the
canvas to its static `canvasWidth`/`canvasHeight` every redraw. Fixed in
`Rt4ClientAdapter.sizeGame()` by writing the panel size into
`GameShell.canvasWidth/canvasHeight/frameWidth/frameHeight` before resizing the
canvas. After the fix the game fills the window width
(`docs/screenshots/phase4_resized_fixed.png`), but:

* a black band remains at the bottom (height not fully propagated);
* with the sidebar open, resizing still clips the sidebar at the window edge;
* no re-test of the sidebar-open resize was made after the fix.

Not tested:

* HD or SD switching inside the shell (the tutorial blocks the settings tab;
  HD under Xvfb previously crashed in `setSwapIntervalImpl2`).
* Walking around: the character-creation modal blocks movement.
* Settings surviving a restart through the UI (file persistence is already
  covered by `--config-self-test`/`--config-panel-test`).
* Tray icon, custom chrome, fullscreen.

Next: finish the resize layout (height propagation and sidebar recalculation),
complete tutorial-creation clicks to reach walking, then try the in-game HD
button and record whether it works or crashes.

## Phase 4, step 2: resize height and HD attempt (2026-11-29)

No code change in this step; both checks were inconclusive and are recorded so
the next attempt starts from facts.

Resize height: after the step 1 fix the game fills the window width, but a black
band remains at the bottom. Reading `ClientUI.Layout` shows it sets the client
component to `innerHeight` (window height minus insets), and `ClientPanel` lays
the adapter out with `BorderLayout.CENTER`, so the adapter *should* receive the
full height. The band therefore comes from somewhere else - most likely
`frame.revalidateMinimumSize()`/`containedSetSize()` shrinking the frame back to
the client's preferred 765x503 height during the resize, or the canvas being
re-sized by RT4 between listener calls. Not diagnosed further; a focused debug
should print frame/content/clientPanel/adapter/canvas sizes in
`Rt4ClientAdapter.sizeGame()` and `ClientUI.Layout.layout()`.

HD in the shell: attempted on a clean run against the local server. Clicking at
(330,247) on the login screen opened the **world select** screen instead of HD,
so HD was never engaged. No SIGSEGV or GL exception appeared; the earlier
standalone-client HD crash in `setSwapIntervalImpl2` is neither confirmed nor
refuted for the shell. HD in the shell remains **unverified** and needs either
correct HD-button coordinates (the button sits next to SD, around x=345,y=247 in
the 765x503 login screen) or a real-display session.

Also observed: a second client instance left running from a failed run caused a
blank window and made screenshots misleading; always kill the previous
`net.runelite.client.LiteUI` process before a new run.

## Phase 4, step 3: fixed-mode resize explained, HD crash confirmed (2026-11-29)

Instrumentation added behind `-PdebugLayout=true` (`9lite.debugLayout`) prints
adapter/parent/canvas/window sizes from `Rt4ClientAdapter.sizeGame()`. One
resize run gave the answer:

```
layout adapter=1169x680 parent=1169x680 canvas=765x503 window=1200x680
```

The adapter receives the full window; RT4's `DisplayMode.setWindowMode` pins the
canvas to **765x503** whenever `newMode < 2` and `resizableSD` is false. So the
black surround after resizing is RT4's classic SD fixed mode, not a layout bug -
it is what RuneLite shows in fixed mode too. The step 1 canvas stretch was
therefore wrong: it fought `DisplayMode` and produced the inconsistent
"width fills, height does not" screenshot. It has been reverted; the canvas now
stays 765x503 centred in a larger window
(`docs/screenshots/phase4_fixed_mode_resize.png`).

HD in the shell: clicked the HD button on the login screen at the correct
canvas-offset position (640,295 in the resized window). The client switched and
the JVM crashed:

```
SIGSEGV at pc=0
jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0
jogamp.opengl.x11.glx.X11GLXContext.setSwapIntervalImpl2
jogamp.opengl.GLContextImpl.setDefaultSwapInterval
```

This is the same failure seen earlier from the standalone client: Mesa/llvmpipe
under Xvfb returns a null `glXQueryDrawable` entry point. So **HD in the shell is
not a shell regression** - it is the headless GL driver. HD needs a real display;
in the shell it is still **unverified** on real hardware. `hs_err`/core files
from the crash were removed after reading the frames.

Sidebar clipping was a **capture artifact**, not a layout bug. The first
screenshot was taken with the window at x=242; a 1200px window then extends past
the 1280px Xvfb screen and `import -window` only captured the on-screen part, so
the sidebar looked cut. With the window moved to 0,0 and resized to 1200x680 the
sidebar is fully visible at its preferred width next to the 765x503 canvas
(`docs/screenshots/phase4_sidebar_resized2.png`), and the debug line confirms
`adapter=927x680`. Rule for future screenshots: move the window to 0,0 before
capturing anything wider than ~1038px.

## Phase 4, step 4: Resizable SD graphics option (2026-11-29)

Added a fourth Graphics option, **Resizable SD**, which makes standard detail use
a window-filling canvas instead of the classic fixed 765x503 frame. This is
RT4's own `DisplayMode.resizableSD` mechanism (its `ToggleResizableSD`
playground plugin uses the same calls), wired the RuneLite way:

* `GlobalConfig.RESIZABLE_SD` holds the request; the `Graphics` plugin sets it
  from config (default **off**).
* `DisplayMode.applyResizableSd()` applies it, called from
  `GameShell.mainInputLoop` so the canvas swap happens on the client thread and
  never on Swing's. It is gated on being logged in with the game viewport
  present - applying earlier crashed with a `NullPointerException` in
  `setWindowMode` because the texture provider does not exist yet. That guard now
  matches RT4's own plugin.
* `GraphicsConfig` gains `resizableSd` (position 4); the frame-rate and other
  options are untouched.

Tested headless: with the option **off** (the default) the client still starts
and renders the login screen with no errors. With the option **on**, RT4
re-initialises GL during the mode switch and the JVM dies in the same
llvmpipe/llvmpipe `glXQueryDrawable` path as HD (`setSwapIntervalImpl2`), so the
filled-SD behaviour is **unverified** and needs a real-GPU check:

1. Set Graphics → Resizable SD on, log in.
2. Resize the window and confirm the SD canvas fills it and stays centred
   without letterboxing.
3. Turn it off and confirm the canvas returns to 765x503.

Note: pressing Tab on the login screen also raised a `TabReply` plugin NPE
(`Packet.p1isaac` before login) in the log; it is an existing playground-plugin
bug unrelated to this change, and logging in with mouse clicks avoids it.

## Phase 4, step 5: into the world, camera verified in the shell (2026-11-29)

Full path exercised headless: login form -> character creation (2-button mouse,
Male, default head, Confirm, Yes) -> Tutorial Island room, all rendering inside
the 9Lite shell. Smoke run ended by its own timeout with no `error_game` and
no SIGSEGV.

Camera, tested live in the shell on the rendered world:

| Input | Result | Screenshot |
|---|---|---|
| wheel up x6 | zooms in, characters fill the view | `phase4_zoom_in.png` |
| wheel down x8 | zooms back out past the original distance | `phase4_zoom_out.png` |
| middle-drag right ~180 px | yaw rotates smoothly with the drag | `phase4_middle_drag.png` |
| Left arrow held 1.5 s | view rotates a long way, frame-paced, no stutter | `phase4_arrow_rotate.png` |
| game start | tutorial room, sidebar and minimap correct | `phase4_tutorial_start.png` |

So the Phase 1 camera work is confirmed working through the vendored shell, not
just in the standalone client.

Tutorial skip: the guide shows "You can skip the tutorial by talking to me!".
Clicking his body only offered "Walk here", so the skip needs a right-click on
the guide *model* (not the floor in front of him) to pick "Talk-to", or the chat
option when the dialog opens. That is the quickest way to a free-walking
character for the extended walking/HD-soak tests.

## Phase 4, step 6: tutorial skip and the walking soak (2026-11-29)

Headless again (`tools/vx`, Xvfb :99), local server on 43595, shell window at 0,0 with
the **Configuration sidebar open** for the whole run.

### Skipping the tutorial

Skippy (NPC 2796) stands at the fountain north of the start room. Right-click him ->
**Talk-to Skippy** -> "Click here to continue" -> **"Yes, I'd like to skip the
tutorial."** The server sets `/save:tutorial:stage` to 71 and reloads the stage, and the
progress jumps from 1% to **100%** ("You have almost completed the tutorial!"). The
Magic Instructor (Terrova) then offers the exit: Talk-to -> continue -> "Yes, I'm
ready." -> teleported to **Lumbridge 3141,3089** with the starting inventory, tutorial
finished. Screenshots `soak_21` to `soak_23`, `soak_27`, `soak_28`.

Picking note for future automation: NPC picking is correct, but a right-click 10-20 px
off the model yields "Walk here" only, and the camera zoom moves every screen position.
The reliable method is to hover a coarse grid and read the top-left tooltip, which shows
"Talk-to Skippy" when it hits; a 5x5 grid at 6 px spacing found him in one pass
(`soak_19`). Do this after any zoom change rather than reusing old coordinates.

### Soak: ~18 minutes in the world with the sidebar open

| Area | What was done | Result | Shots |
|---|---|---|---|
| interior | walked across the Lumbridge castle dining hall, camera rotated 90 deg inside | no missing geometry or z-fighting, furniture and NPCs correct | 32, 33 |
| water | walked to the river, over the bridge, along the bank | water surface, bridge and reflections render correctly | 34, 35 |
| open ground | fields, fences, cow pen, ~40 separate walk clicks | no holes, no texture loss, no pop-in stalls | 31, 37, 42 |
| camera | middle-drag and held Left-arrow rotation while walking, wheel zoom in and out | smooth, frame-paced, no stutter | 42 |
| sidebar | collapse and re-open with the Configuration button | collapses to the 31 px toolbar, canvas re-centres, re-opens correctly | 39, 41 |
| logout | in-game Log Out tab ("Click here to logout") | returns to the login screen inside the shell, no exception | 47, 48 |

No SIGSEGV, no `error_game`, no GL warnings and no stack traces for the whole soak. The
log holds only the four audio-init errors at startup (no `SourceDataLine` in the
container: `IllegalArgumentException` plus two NPEs in `SignLinkAudioChannel.init`), which
is the headless environment, not the client.

### Findings

1. **The Configuration sidebar opens off-window after a resize (real bug).** Resize the
   window programmatically (`xdotool windowsize`) and then open Configuration: the panel
   is laid out past the right edge of the frame and is clipped (`soak_29`). A second
   resize re-runs the layout and it becomes correct (`soak_30`). ClientUI is not
   re-laid-out when the panel opens after a size change.
2. **KondoKit paints "KondoKit Loading Sprites..." over the game permanently**
   (`plugin-playground/.../KondoKit/plugin.kt:456`). It sits across "Login / Create
   Account" on the login screen and in the middle of the world view (`soak_01`, `soak_41`,
   `soak_48`); the loading flag never clears, so the text never goes away.
3. **GroundItems price labels stack over the hover tooltip** at the top-left of the game
   view ("Bones (GE: 250 gp) (HA: 1gp)" drawn over "Walk here"), `soak_37`, `soak_42`.
4. **Interface packet debug dumps land in the chatbox**: `[DF ACTION]`, `RCMindex`,
   `Slot: -1, ItemID: -1` after most clicks. Those strings appear in no source file in
   this tree, so they come from a compiled plugin under `client/plugins/`.
5. **Bare Xvfb has no window manager**, so Alt+F4 does nothing and fullscreen cannot be
   tested headless; the client's own X button (top-right of the game view) opens the Log
   Out tab rather than closing the frame.

### Next

* Fix finding 1 in `ClientUI` layout - it is the one genuine shell bug here.
* Still open from step 5: HD, MSAA/anisotropy values, FPS/vsync and Resizable SD need a
  real-GPU check on the user's display.

## Phase 4, step 7: real-GPU run on the user's display (2026-11-29)

The user authorised one non-headless session so the GPU items that llvmpipe
could not answer could be checked on the real hardware. No code was changed for
this step; the test config was removed afterwards and no processes were left
running.

Hardware: **NVIDIA GeForce RTX 4090**, driver 620.73.04, `glxinfo` reports direct
rendering on `:0` (XWayland, 6400x1440 desktop, primary output 1920x1080 at
143.88 Hz).

### Results from the client's own log

| Item | Result |
|---|---|
| HD (small) on the login screen | renders with lighting, shadows, fog and water, **no crash** - the llvmpipe `setSwapIntervalImpl2` crash did not reproduce on the real driver |
| MSAA, default 4x | `MSAA: driver offers 2,4,8 samples` then `MSAA: requested 4x, granted 4x` |
| MSAA, 8x | `MSAA: requested 8x, granted 8x` - 16x is not offered by this driver, so the clamp path is the one that runs |
| Anisotropic filtering 8x | `Anisotropy: requested 8x, using 8x (driver max 16x)` - extension present, value accepted |
| VSync on | `FPS: 60 fps target, monitor 60 Hz, vsync on` - `glXSwapInterval` path reached |
| FPS limit 0 (monitor rate) | resolves to **60**, not 144 (see below) |

### Bugs found

1. **Frame-rate default is 60 fps on a 144 Hz panel.** `GameShell.applyFpsConfig`
   reads `getCurrentDevice().getDisplayMode().getRefreshRate()`; AWT reports the
   XWayland screen mode as 60 Hz even though `xrandr` says 143.88 Hz for the
   primary output, so `FPS_LIMIT=0` (monitor rate) becomes 60. Fix options: read
   the rate from XRandR, or default to uncapped on Wayland, or document that the
   FPS limit must be set explicitly.
2. **Misleading startup log.** `Config: MSAA samples = 4, anisotropic filtering =
   0x` is printed before the config file is read, so it shows the defaults even
   when 8x/8x are applied. It should print after `GraphicsPlugin.startUp`.
3. **Config file format is JSON, and a properties file breaks it.** Writing
   `graphics.msaaSamples=8` produced `Could not read 9lite-config.json:
   JsonSyntaxException ... Expected BEGIN_OBJECT but was STRING`. The correct
   form is `{"graphics":{"msaaSamples":"8"}}`. `config/ConfigData.java` (a
   Java-Properties loader, vendored from RuneLite) is dead code and should be
   deleted to avoid this trap.

### Could not be verified, and why

Driving the login UI on this machine is not possible from automation:

* `xdotool mousemove` has **no effect** under KWin/Wayland - `getmouselocation`
  keeps returning the same point, so every click lands wherever the real cursor
  happens to be. (This is what made the first clicks look "off by 166 px": the
  title bar and a stationary pointer, not a client bug.)
* Synthetic `ButtonPress`/`ButtonRelease` sent straight to the window with
  XSendEvent are ignored by AWT.
* `ydotool` is installed but `ydotoold` is not running and needs root/uinput,
  which was not requested.

So **in-world HD, the visual AA/anisotropy comparison, and Resizable SD remain
unverified** and are handed to the user with the steps in
`docs/README_9LITE.md`.

### Next

Plugin work (the user's next milestone). See the report: `LitePluginManager` is
still a hardcoded two-entry registry, so a plugin API, discovery and an overlay
path are the real work items.

## Phase 4, step 8: runShell no longer exits by itself (2026-11-29)

`runShell` always passed `--smoke-test`, defaulting to 20000 ms, so a plain
`./gradlew :shell:runShell` opened the window and closed it again after 20
seconds - indistinguishable from a crash for anyone who had just built the
client. The auto-exit argument is now only added when `-PsmokeMs=<millis>` is
given; unattended runs are unchanged.

Verified headless against the local server:

* plain `:shell:runShell` - window still open 55 s after launch, no
  `smoke-test` argument in the process, plugins loaded normally.
* `:shell:runShell -PsmokeMs=8000` - `BUILD SUCCESSFUL` after 13 s and the window
  is gone, so the smoke path still exits by itself.

`docs/README_9LITE.md` now says the window stays up until closed, that
`-PsmokeMs` is only for unattended runs, and that `./gradlew :client:run` starts
the plain RT4 client without the shell.

## Phase 4, step 9: build outputs left owned by the container (2026-11-29)

A plain host-side build failed with:

```
Execution failed for task ':shell:processResources'.
> Failed to clean up stale outputs
Caused by: java.io.IOException: Couldn't delete .../shell/build/resources/main/net/runelite/client/ui/laf/RuneLiteLAF.properties
```

Cause: `tools/vx` ran its command as container root. Rootless podman maps
container root to host uid 524288, so files written by headless runs (build
outputs, screenshots - 2913 files here) are owned by that subid and the host user
cannot delete or overwrite them.

Fixes:

* `tools/vx` now execs with `--user "$(id -u):$(id -g)"`; a headless smoke run
  afterwards wrote 0 files that are not owned by the host user. Xvfb still starts
  as root (the display socket needs it).
* Repaired the existing tree with `podman exec xvfb chown -R 1000:1000` on the
  build directories, `docs/screenshots` and `.gradle`. `podman unshare chown` is
  the wrong tool here: inside that namespace container 1000 maps to host 525287.

Verified as the host user afterwards: `:shell:processResources`,
`:shell:compileJava` and `:client:compileJava` are `BUILD SUCCESSFUL`, and a
headless `:shell:runShell -PsmokeMs=15000` starts the client (46 plugins loaded)
and exits cleanly. Recorded in `docs/RUNNING.md`.

## Phase 5, step 10: rename to 9Lite, real logo, first plugin (2026-11-29)

The project is now **9Lite**. Every string, path and property that named the old
brand was renamed: window title, tray tooltip, config file
`client/9lite-config.json`, `-D9lite.config` / `-D9lite.debugLayout`, the plugin
data directory `~/.9lite/plugin-data`, and `docs/README_2009LITE.md` is now
`docs/README_9LITE.md`. The git branch `2009lite-phase0` keeps its name because
the logs reference it as history; nothing was rewritten.

There is no migration code: the client reads `9lite-config.json` and `~/.9lite`
only. The one local test config in this checkout was renamed by hand so its few
UI settings carry over; anything left under the old names is ignored.

The logo (`9lite.png` in the repo root, 128x128) is committed at 16, 24, 32, 48,
64 and 128 px in
`shell/src/main/resources/net/runelite/client/ui/icons/`, scaled with Lanczos
from the single source. `LiteIcons` loads them from the classpath, hands the whole
list to `frame.setIconImages`, and keeps drawn placeholder art for the small
sidebar glyphs (config, plugins, skills, chevrons) that have no artwork yet. A
missing resource logs `9Lite icon missing: <path>` instead of failing.

### Plugin host

`LitePluginManager` now
* registers every enabled plugin with the `EventBus` and unregisters it on
  disable, so plugins get events through `@Subscribe` like they do in RuneLite;
* carries an optional `PluginPanel` per entry, and notifies listeners when a
  plugin is toggled so the sidebar can add or remove that plugin's entry;
* exposes a `reset()`/config per plugin as before.

`Rt4EventBridge` publishes `GameTick`, `GameStateChanged` and `StatChanged`
from the client's own game loop (`rt4.LiteHooks`), so plugins see the game's
tick and its state rather than a wall clock. See step 14.

### XP Tracker (first plugin from the requested set)

`net.runelite.client.plugins.xptracker` is written from scratch, not ported:
`XpSource` abstracts the stat table (`Rt4XpSource` reads
`PlayerSkillXpTable.experience/baseLevels`), `XpTrackerPlugin` keeps session
gains, xp/hr and level ups, and `XpTrackerPanel` renders one row per skill in the
sidebar. Settings: `showRates`, `hideUntouched`, `levelUpLog`. RT4 keeps 25 stat
slots but only attack..construction are named skills here, so the source stops at
23 rather than mislabelling the extra slots with RuneLite's `Sailing` name.

Verified headless:

```
$ .tools/jdk-11/bin/java -Djava.awt.headless=true -cp <shell runtime cp> \
    net.runelite.client.LiteUI --xp-tracker-test
XP Tracker: Woodcutting is now level 11
xp-tracker-test tracking=true
xp-tracker-test gained=500        # 1000 -> 1150 -> 1400 -> 1500
xp-tracker-test levelUps=1
xp-tracker-test level=11
xp-tracker-test untouched=0
xp-tracker-test rate=0            # session shorter than one second
```

And a headless shell run (`tools/vx`, `-PsmokeMs=15000`): `BUILD SUCCESSFUL`,
`xdotool search --name 9Lite` returned window 2097200, no `9Lite icon missing`
line, plugins loaded. The pre-existing `NullPointerException` at
`rt4.client.main:314` (`GameShell.frame.setLocationRelativeTo` after the adapter
disposes the frame) is unchanged and appears in the phase 3 and 4 logs too.

`docs/PLUGINS.md` records the full requested set, which RuneLite plugin directory
each one can be read from locally, which need source from elsewhere (WASD, Quest
helper, a full farming tracker), and the build order.

## Step 11: XP tracker panel matched to RuneLite's visuals (2026-11-29)

The first XP tracker panel was a flat list of `Skill level +xp` rows. RuneLite's
XpPanel is different: an overall box with the total-level icon and
`Gained / Per hour`, one info box per trained skill (35x35 skill icon, 2x2 stats
grid, skill-coloured progress bar), and a "You have not gained experience yet."
error panel while nothing has been gained. The panel now follows that layout.

### Copied from RuneLite (BSD-2, headers kept, listed in `docs/THIRD_PARTY.md`)

`ui/SkillColor`, `ui/components/DimmableJPanel`, `ui/components/ProgressBar`,
`ui/components/PluginErrorPanel`, `ui/components/shadowlabel/JShadowedLabel(+UI)`,
`util/QuantityFormatter`. Written from scratch instead: `XpInfoBox`,
`SkillIcons`, and the rewritten `XpTrackerPanel`; the plugin gained start-level,
xp-left and per-level progress tracking so the bars have real values.

RuneLite's `skill_icons/*.png` are Jagex artwork, so they were **not** copied.
`SkillIcons` reads the same icons out of the running client's sprite cache
(`SpriteLoader.loadSoftwareSprite` + `InterfaceList.spriteProvider`) using the
sprite ids RuneLite's `SpriteID` uses for skills (197-221, total 222). They
appear once the client has loaded the cache, so the icon is attached lazily from
`update()` rather than in the constructor. The cache's `SoftwareSprite` pixel
buffer is `width x height` (22x23 for these icons); `innerWidth/innerHeight` are
the trimmed extents and using them yields a blank icon, which cost one debugging
round.

Config: `showRates` and `hideUntouched` were removed. The RuneLite panel always
shows xp/hr and only lists skills that gained experience, so both switches had
nothing left to control; `levelUpLog` remains.

### Verified headless (`tools/vx`, Xvfb :99, SD, local server)

Logged in, chopped oak trees, and captured the panel:
`docs/screenshots/xp_tracker_in_use.png` (whole window) and
`docs/screenshots/xp_tracker_panel.png` (panel crop). Empty state shows
"Exp trackers / You have not gained experience yet."; after the first log the
overall box reads `Gained: 37 / Per hour: 1720` and the woodcutting box reads
`XP Gained: 37  XP Left: 3560`, `XP/hr: 1720  Actions: N/A`, with the progress bar
at `Lvl. 40 9.80% Lvl. 41` and the skill icon drawn from the cache.

Not verified: the panel has not been seen on the user's real display or at other
window heights. Fonts are still the platform sans-serif (`FontManager` stands in
for the Jagex RuneScape fonts, which are not redistributable), so text metrics
will not match RuneLite pixel-for-pixel. Actions are not counted by 9Lite, so
RuneLite's actions label renders `N/A`. Right-click menus, pause and
drag-to-reorder from RuneLite's info box are not implemented.

## Step 12: XP tracker finished against RuneLite's own session state (2026-11-29)

Step 11 matched the panel's shape but not its numbers: 9Lite had no action
counter, no time-to-level, no pause or reset menus, and the overall box used a
sprite from the cache that turned out to be an unrelated icon. This step reads
RuneLite's `xptracker` package again and uses its session state directly.

### Copied from RuneLite (BSD-2, headers kept, listed in `docs/THIRD_PARTY.md`)

`XpStateSingle`, `XpSnapshotSingle`, `XpPanelLabel`, `XpProgressBarLabel`,
`XpGoalTimeType`, and `XpSaveSingle` (extracted unchanged from `XpSave.java`).
`XpStateSingle` now owns the per-skill counters: actions in session, the last ten
xp deltas for actions remaining, skill time, xp/hr, time to level in days/hours/
short form, and progress through the current level. `XpPanelLabel` and
`XpProgressBarLabel` are the label enums RuneLite's config exposes, so the strings
and formatting are its own.

### Panel changes

* The four info-box labels, the progress-bar label and the tooltip label are now
  config options (`xpPanelLabel1..4`, `progressBarLabel`,
  `progressBarTooltipLabel`), defaulting to RuneLite's XP Gained / XP Left /
  XP per hour / Actions, percentage in the bar and time-to-level in the tooltip.
* The bar tooltip reports actions done, actions/hr and the goal label; combat
  skills drop the action lines, as RuneLite does.
* Intermediate level markers (`intermediateLevelMarkers`) and most-recent-skill
  ordering (`prioritizeRecentXpSkills`) are wired to the plugin's skill order.
* Right-click menus: Reset, Reset others, Reset/hr, Pause/Unpause per info box;
  Reset All, Reset All/hr, Pause All, Unpause All on the overall box. Pausing dims
  the bar and its centre label reads "Paused".
* Left-clicking an info box collapses it to a compact bar (25x16 icon + bar).
* The overall icon is no longer sprite 222 (a bird from an unrelated interface).
  RuneLite ships its own 23x22 red/green/blue bar chart as `overall.png`; no
  RuneLite art is copied, so `SkillIcons.getOverall()` draws the same three bars.
* The small font is 12px instead of 14px (11 px since step 31) and the stats grid has a 6px column gap.
  RuneLite's pixel font is narrower than the platform sans-serif stand-in, so
  without the gap the two columns ran into each other ("XP Gained: 400XP Left: ...").

### Verified headless (`tools/vx`, Xvfb :99, SD, local server)

Logged in, cleared the starter inventory with `::empty`, spawned a bronze axe
(`::item 1351`) and chopped an oak. Captured `docs/screenshots/xp_tracker_in_use.png`
(whole window) and `docs/screenshots/xp_tracker_panel.png` (panel crop). The
panel reads: overall `Gained: 150 / Per hour: 9000` with the bar-chart icon;
woodcutting box `XP Gained: 150  XP Left: 3010`, `XP/hr: 9000  Actions: 80`, bar
`Lvl. 40 23.73% Lvl. 41` in the woodcutting colour. Labels render light grey with
white values, matching RuneLite's HTML label template.

Actions count every experience change, which is RuneLite's rule; 2009scape grants
woodcutting experience in small per-tick increments, so four oak logs produce
eighty counted actions while the last-ten-delta average (37.5 per log) drives
"actions remaining".

Not verified: tooltip popups (moving the pointer over the bar did not show one in
the headless capture), the menus and compact view were compiled but not clicked,
and the panel has not been seen on the real display. Fonts remain the platform
sans-serif, there is no drag-to-reorder or Wise Old Man menu entry, and there are
no canvas overlays yet.

## Step 13: XP tracker review - simpler tick, trimmed vendored state (2026-11-29)

Fresh-eyes pass over `42742ba`. The behaviour was right but the plumbing carried
leftovers from RuneLite's full plugin: a second `XpStateSingle` for the overall
box, two level-up maps, a save/restore half nothing called, and a tick loop that
treated logout and login as just another xp delta.

### Plugin

* **One baseline per login.** The tick now first reads whether any tracked skill
  has experience. Nothing -> logged out: freeze the session and set
  `loggedIn = false`. Then `!loggedIn` -> clear everything and record every
  skill's current experience as its baseline. That replaces the per-skill
  "first sighting" and "xp went backwards" checks as the normal path, and fixes
  relogging onto a character with *more* experience, which used to be counted as
  one huge gain. The "went backwards" check stays as a guard for a stat restore
  or negative lamp.
* **The overall box is the sum of the skills.** `overallGained()` adds the
  states; the overall rate uses its own window (`rateBaseGained`,
  `rateStartMillis`, 60s floor) so "Reset All/hr" can restart it without
  resetting session totals. No second `XpStateSingle`, and resetting one skill
  can no longer leave the overall total disagreeing with the boxes.
* **Level ups are derived, not stored.** The old `levelUps`/`lastLevel` maps and
  `checkLevelUp` are gone; the tick compares the level before the update with
  `baseLevel` after it, clamped to 99 for the log line. The maps only existed to
  feed a test-hook getter that is also gone.
* **Paused skills stop their clock.** They are skipped in the update loop (as
  before) and now also skipped by `tick`, so time spent paused is not counted as
  training time and the dimmed bar's xp/hr does not decay. RuneLite keeps
  ticking paused skills; this is a deliberate small difference.
* **`pauseAll` is one refresh** instead of one per skill.
* **`resetSkill`/`resetOtherSkills` clamp the overall rate window** so a stale
  baseline cannot make the overall rate climb after its skills were reset.
* `isTracking()` and `getLevelUps()` removed (the `--xp-tracker-test` hook prints
  gained/level/untouched/rate only).

### Vendored code

* `XpStateSingle` trimmed: save/restore, `XpSaveSingle`, `lastChangeMillis`, the
  logger and the accessors the tracker never calls are gone. `startXp` is final.
  `updateGoals` is now a plain setter for the start and goal experience; the
  plugin decides the goal (next level, or the 200M cap at 99).
* `XpSaveSingle.java` deleted. `docs/THIRD_PARTY.md` records the modification.
* `XpInfoBox.getSkill()` removed (unused once the panel tracks its own order).

### Level 99

`setGoals` caps the level at `MAX_REAL_LEVEL` (99) and uses the 2009 threshold as
the bar's start, with `MAX_SKILL_XP` as the goal. A maxed skill therefore reads
`Lvl. 99 ... 200M` growing toward the 200M cap, the same terminal state RuneLite
shows for a 126 skill, instead of inventing a virtual `Lvl. 100` from the
vendored 126-level table.

### Verified

* `:shell:compileJava` - BUILD SUCCESSFUL.
* `tools/vx ./gradlew :shell:runShell --args="--xp-tracker-test"` (synthetic):
  `gained=500`, `level=11`, `untouched=0`, `rate=30000`.
* In-world (Xvfb :99, SD, local server): cleared the inventory, spawned an axe,
  chopped oaks. Panel read `Gained: 113 / Per hour: 6780` overall and
  `XP Gained: 113  XP Left: 2897`, `XP/hr: 6780  Actions: 77`, bar
  `Lvl. 40 26.60% Lvl. 41`.
* Relog: killed the server to force a disconnect (panel froze at the session
  values, as intended), restarted it and logged in as a fresh character. The
  panel showed "Exp trackers / You have not gained experience yet." - no phantom
  gain from the previous character's 113 xp.

Not verified: the Reset/Reset others/Reset/hr/Pause menu items and compact view
were not clicked in this pass, and a same-character relog is impossible against
this server (`persist_accounts = false`).

## Step 14: the game's own tick, and live stat events (2026-11-29)

The shell used to invent its own events: `LiteTicker` posted `GameTick` from a
600 ms `ScheduledExecutorService`. It ran on the login screen, kept running
after a disconnect, and nothing else was published at all. Plugins now see the
client's own loop instead.

### Client side

`rt4.LiteHooks` is the new seam: a listener interface with `gameTick()`,
`gameStateChanged(int)` and `statChanged(skill, xp, baseLevel, boostedLevel)`,
plus the static slot the shell installs into. Three call sites:

* `client.mainLoop()` fires `gameTick()` when `gameState == 30` and
  `loop % 30 == 1`. `mainLoop` is the 20 ms logic cycle, so 30 of them are one
  600 ms tick. Counting logic cycles rather than wall time means a stalled or
  caught-up loop still produces the number of ticks the server elapsed.
* `client.setGameState(int)` fires `gameStateChanged()` after assigning the new
  state, so login, logout, disconnect and hopping all come from one place.
* `Protocol`'s `UPDATE_STAT` handler fires `statChanged()` with the values it
  just wrote - the same point where RT4's `PluginRepository.OnXPUpdate` runs.

### Shell side

`Rt4EventBridge` implements the listener and posts `GameTick`,
`GameStateChanged` (mapped from the raw state id, repeats skipped) and
`StatChanged` (skill ids 0-22 map to `Skill` ordinals) on the RuneLite bus.
`LiteTicker` and its daemon thread are deleted.

The vendored `EventBus` already catches an exception per subscriber, so a
throwing plugin cannot take the tick down; only plugin discovery is left of the
planned "subscriber isolation" item.

### XP tracker

The polling loop is gone. `onGameStateChanged` starts a session on `LOGGED_IN`
and freezes it on any other state; `onStatChanged` applies one packet per
update; `onGameTick` only advances the skills' clocks. A skill whose baseline
was still empty at login (the stat packets arrive after the state change)
baselines itself on its first packet rather than counting it as a gain, and the
level-up log now reads the packet's own level instead of re-reading the table.

### Verified

* `:shell:compileJava` - BUILD SUCCESSFUL.
* `--xp-tracker-test` (synthetic events): `gained=500 level=11 untouched=0
  rate=30000`.
* In-world (Xvfb :99, SD, local server): the panel showed "You have not gained
  experience yet." straight after login, then chopping oaks gave
  `Gained: 225 / Per hour: 13.5K`, `XP Gained: 225  XP Left: 2672`,
  `XP/hr: 13.5K  Actions: 72`, bar `Lvl. 40 32.30% Lvl. 41`.
* Killed the server and took two screenshots 25 s apart on the login screen:
  the numbers were identical, so the tick and the session clock now stop with
  the game instead of decaying for as long as the shell stays open.

`Actions` counts stat packets, and 2009scape sends experience in many small
updates, so it reads well above one per log (72 for 6 logs here). RuneLite
counts whole actions because its server sends one update per action.

Not verified: the level-up log through a real level (the account is level 40
and needs ~3k more xp), and hopping.

## Step 15: menu, chat and world events (2026-11-29)

Step 14 gave plugins the tick, the game state and stat packets. This adds the
other three the requested plugin set needs: right-click menus, chat and what
appears or disappears in the world.

### Where the client calls out

RT4 already had hooks for some of this, but they are shaped for its own plugin
format (a `Plugin` subclass with void methods, no menu entry objects), so
`rt4.LiteHooks` grew four callbacks and the client calls them where the things
actually happen:

* `menuChanged()` at the end of `LoginManager.processInterface`, after
  `MiniMenu.sort()`. The mini menu is rebuilt every 20 ms cycle, so the bridge
  deduplicates by comparing a signature of option/target/action/id/params.
* `menuOptionClicked(index)` at the top of `MiniMenu.doAction`, the single place
  both a left-click default action and a chosen right-click entry funnel into.
* `chatMessage(type, name, message, sender)` at the end of `Chat.add`, the one
  method every chat line goes through (it also stores the history arrays).
* `npcSpawned(index)` after `npc.teleport(...)` in `Protocol.loadAreaNPCs` - the
  first point where a new NPC has a position, not just a type - and
  `npcDespawned(index)` before `readNpcPacket` clears the slot.
* `itemSpawned` / `itemDespawned` in `SceneGraph.setObjStack`/`removeObjStack`,
  reading the `ObjStack` (item id and amount) the tile is showing.

### What the shell publishes

`Rt4EventBridge` turns those into `MenuEntryAdded`, `MenuOpened`,
`MenuOptionClicked`, `ChatMessage`, `NpcSpawned`, `NpcDespawned`, `ItemSpawned`
and `ItemDespawned`, with small adapters:

* `Rt4MenuEntry` - RT4 has parallel arrays, not entries; the bridge copies one
  row. NPC actions carry the targeted `NPC` (`Rt4Npc`) in `getNpc()`.
* `Rt4MessageNode` - the message, type, name, sender and a timestamp.
* `Rt4Npc` - a snapshot: id, name, combat level, index, world/local location,
  animation and orientation. Everything else (health, composition, hulls) is
  empty for now.
* `Rt4Tile` / `Rt4TileItem` - plane, scene and world location and the visible
  ground item. `Rt4World` does scene to world (`Camera.origin` + scene tile).

`MenuOpened` waits for the first frame that has real entries: RT4 flips the
"menu is open" flag one cycle before it appends the options, so firing on the
edge alone reported a menu containing only "Cancel". A menu action table maps
RT4's named action constants onto RuneLite's `MenuAction` (walk, NPC 1-5,
object 1-5, ground item 1-2, item in component, CC_OP, widget close, the three
examine kinds and cancel); player actions and the remaining legacy codes are
`UNKNOWN` until something needs them.

`--event-log` registers a subscriber that prints every bridged event with its
data, which is how this step was checked.

### Verified

* `:shell:compileJava` - BUILD SUCCESSFUL.
* In-world (Xvfb :99, local server, `--args="--event-log"`):
  * `event game-state LOGIN_SCREEN` / `LOADING` / `LOGGED_IN`, then
    `event chat GAMEMESSAGE message=Welcome to 2009Scape.`
  * Right-clicking an oak produced `Walk here` (`type=23`, WALK), `Chop down
    Oak` (`type=3`, GAME_OBJECT_FIRST_OPTION), and the two `Examine` entries
    (`type=1002`, EXAMINE_OBJECT); `MenuOpened entries=2..5` fired once the menu
    had options.
  * Right-clicking a goblin produced `Attack Goblin (level: 2)` (`type=10`,
    NPC_FIRST_OPTION) and `Examine` (`type=1003`, EXAMINE_NPC), with the NPC's
    index as the identifier.
  * Left-clicking the tree produced `menu-click option=Chop down target=<col=
    00ffff>Dead tree action=GAME_OBJECT_FIRST_OPTION`, and the client's own
    scenery debug line agreed (`Loc: [3261, 3246, 0]`).
  * 133 `npc-spawn` and 114 `npc-despawn` lines in one session as goblins, cows
    and spiders entered and left the update radius, each spawn with a distinct
    world location (for example `Goblin index=6237 at=WorldPoint(x=3247,
    y=3234, plane=0)`); before the hook moved after `teleport` every new NPC
    read `(0, 0)`.
  * `::loc` reported the player at `Absolute: [3260, 3249, 0]`, next to those
    NPCs and the tree, so the scene-to-world conversion agrees with the client's
    own.
  * `item-spawn` lines fired for every visible ground item at login, for example
    `id=1923 qty=1 at=WorldPoint(x=3208, y=3214, plane=0)`.

### Not verified / known gaps

* `ItemDespawned` was never seen: reaching a ground item to "Take" it needs the
  one menu path that did not cooperate (right-clicking the inventory produced
  "Cancel" or a tab option, never "Drop"/"Take"), so both the despawn edge and
  item ops on the inventory are unexercised. The hook itself runs in
  `removeObjStack`, which is also how OBJ_DEL clears a tile.
* Player menu entries report `UNKNOWN` type and no `Player` (there is no player
  adapter yet).
* NPC size for multi-tile NPCs and NPC composition data are not bridged.
* `Rt4Npc` is a snapshot: it never updates while the NPC lives.

## Step 16: black screen at startup - the canvas has no device yet (2026-11-29)

### Problem

Launching the shell left the window up but the game never drew: no login screen,
no error, just black. The client log showed

    Error: rt4.GameShell.getCurrentDevice:515 ... | java.lang.NullPointerException
    error_game_crash
    Shutdown complete - clean:true

so the game thread was already dead and only the shell window remained.

### Cause

`Rt4ClientAdapter.startGame` takes RT4's canvas out of its own frame and reparents
it into the shell panel, and the shell window is shown only after that. Between
leaving the frame and the window becoming displayable the canvas has no peer, so
`getGraphicsConfiguration()` returns null. `getCurrentDevice()` - 9Lite's version,
which falls back from the disposed frame to the canvas - dereferenced that null.
`mainRedrawWrapper` calls it every 51st frame to refresh `canvasScale`, so the
first second of rendering crashed the loop and `error("crash")` shut the game
down. It is a startup race: how far the window gets before the 51st redraw decides
whether it fires, which is why earlier runs survived it.

### Fix

`getCurrentDevice()` returns null when neither the frame nor the canvas has a
graphics configuration, and `mainRedrawWrapper` only updates `canvasScale` when a
device is available (the canvas size and position work still runs). Nothing else
changed.

### Verified

* `:client:compileJava :shell:compileJava` - BUILD SUCCESSFUL.
* Headless (Xvfb :99, local server, `--event-log`): the login screen renders with
  no `Error:` lines and no `error_game_crash`; logging in reached
  `event game-state LOADING` / `LOGGED_IN`, the world rendered, and the bridged
  events still fired (6 chat, 4 menu entries, 1 menu click, 30 npc-spawn,
  14 npc-despawn, 56 item-spawn, 10 item-despawn).
* Not checked: HD mode and HiDPI (the same call supplies `canvasScale` there);
  the guard only skips that refresh while no device exists.

## Step 17: XP tracker border and icon size matched to RuneLite (2026-11-29)

### Problem

The XP tracker panel (and every other plugin panel) was outlined by a 1px light
line, and the skill icons were stretched to fill the 35x35 header label instead
of being drawn at their own size.

### Cause

`LiteUI` built the `Rt4ClientAdapter` and the plugin manager - which creates
`XpTrackerPanel` and, through `PluginPanel`, its `JScrollPane` - before
`ClientUI.init()` called `RuneLiteLAF.setup()`. A component keeps the UI delegate
it was given when it was constructed, so those panels kept the platform (Metal)
scroll-pane border and were never updated to the FlatLaf/RuneLite one. RuneLite
installs its look and feel before it creates the client and any plugin panel.

The icons were ours: `SkillIcons.icon()` called
`getScaledInstance(width, height, SCALE_SMOOTH)` with the label size (35x35), so
an 18x23 cache sprite was stretched and blurred. RuneLite's `XpInfoBox` gives the
label a 35x35 preferred size and puts the skill PNG in it unchanged; its PNGs are
18-25 px.

### Fix

* `LiteUI.main` calls `RuneLiteLAF.setup()` before the adapter and plugin
  manager, the order RuneLite uses.
* `SkillIcons.icon()` keeps the sprite's own size and only scales down when it
  would not fit the label (aspect ratio preserved), so the header icon is 18x23
  in its 35x35 label and the compact icon 13x16 in its 25x16 one.

### Verified

* `:shell:compileJava` - BUILD SUCCESSFUL.
* In-world (Xvfb :99, local server): the panel's light outline is gone; with
  woodcutting XP the skill box shows the cache sprite at 18x23 (its own size)
  inside the 35x35 header area, next to the 2x2 stat grid and the progress bar,
  and the overall box shows its 23x22 chart icon.
* Not checked: HiDPI or Windows display scaling.

## Step 18: 2009scape's plugin folder off, 9Lite's own plugins are the set (2026-11-29)

### What was enabled

* 25 plugins from `client/plugins/`, the stock 2009scape set: BasicInputQOL,
  BetterShiftDrop, ChatboxHelmets, Craftify, EscClose, GroundItems,
  HolidayLoginMusic, IdentifyClueScrolls, InterfaceDebugPlugin, KondoKit,
  LoginTimer, MiniMenuQOL, OverheadDebugPlugin, RememberMyLogin, SDChatForHD,
  SlayerTrackerPlugin, SmartRoofs, TabReply, TakeScreenshot, ToggleResizableSD,
  ValUAdd, VarpLogPlugin, XPDropPlugin and XPGlobesPlugin. `PluginRepository.Init`
  loaded every folder in `GlobalJsonConfig.pluginsFolder` unconditionally, so all
  of them ran alongside 9Lite's own plugins.
* 9Lite's shell plugins, all on: Camera, Graphics and XP Tracker. Their
  `@PluginDescriptor` defaults say enabled, and `client/9lite-config.json` holds
  no `liteplugins` overrides.

### Change

`GlobalJsonConfig.loadPlugins` (default true, so the plain RT4 client is
unaffected) gates `PluginRepository.Init`, and `client/config.json` sets it to
false. 9Lite's plugins do not use that folder - `LitePluginManager` registers
them - so nothing of 9Lite's is lost.

### Verified

* `:shell:runShell` (Xvfb, client cache): "Skipping plugin initialization -
  loadPlugins is false in config.json.", zero "Successfully loaded plugin"
  lines, and the login screen renders.
* Not checked: an in-world session, because the LAN server at
  `192.168.0.16:43595` is not reachable from this machine yet, so the absence of
  GroundItems, KondoKit and the XP drop overlays in game is unverified.

## Step 19: camera mouse controls ported from RuneLite's Camera plugin (2026-11-29)

### What RuneLite actually does

`runelite-master/.../plugins/camera/CameraPlugin.java` does not rotate the camera
itself. The rotation is the game client's own; the plugin registers a
`MouseListener` that rewrites a press from one button to another and pushes
settings into the client (`setCameraMouseButtonMask`, `setCameraSpeed`,
`setCameraPitchRelaxerEnabled`, `setInvertYaw`, `setInvertPitch`,
`setCameraShakeDisabled`). Its `mousePressed`/`mouseReleased` rules are:

* a middle press is rewritten to a right press when `middleClickMenu` is on, so
  the menu opens instead of the camera moving;
* a right press is rewritten to a middle press (camera moves, no menu) when
  `rightClickMovesCamera` is on and the menu has no entries, or in one-button
  mode; `hasMenuEntries` decides that using `rightClickObjects` and
  `rightClickExamine`, and `copyConfigs` adds the right button to the camera
  mask when `rightClickMenuBlocksCamera` is off, so the drag then moves the
  camera *and* the menu opens.

### Port

* `rt4.GlobalConfig` holds RuneLite's settings in place of the old
  `MIDDLE_MOUSE_*` pair: `CAMERA_SPEED`, `CAMERA_INVERT_YAW/PITCH`,
  `CAMERA_RIGHT_CLICK_MOVES/OBJECTS/EXAMINE/MENU_BLOCKS` and
  `CAMERA_MIDDLE_CLICK_MENU`, mirrored in `client/config.json` and
  `GlobalJsonConfig`.
* `rt4.Mouse` applies those rules on press and tracks `dragButton`, so a right
  press can drag the camera when the rules allow it and a middle press can open
  the menu.
* `rt4.Camera.addMouseDrag` turns two camera units per pixel times
  `CAMERA_SPEED` (the amount BasicInputQOL's middle drag feeds the camera) and
  then applies the invert flags; `rt4.Camera.menuHasEntries` is RuneLite's
  `hasMenuEntries` switch with its MenuAction arms translated to RT4's action
  codes.
* The shell `CameraConfig` carries RuneLite's item names, descriptions and
  defaults (`cameraSpeed`, `rightClickMovesCamera`, `rightClickObjects`,
  `rightClickExamine`, `rightClickMenuBlocksCamera`, `middleClickMenu`,
  `invertYaw`, `invertPitch`), and `CameraPlugin.startUp` applies them in
  `copyConfigs` order. `LiteConfigPanel` gained double spinners so Camera speed
  can be edited.

### Verified

* `:client:compileJava :shell:compileJava` - BUILD SUCCESSFUL.
* `--camera-test` (new: drives real AWT events through `rt4.Mouse` and prints
  the resulting camera delta): `middle dx10 dyaw=20`,
  `middle dy10 dpitch=-20`, `speed2 dx10 dyaw=40`, `invertYaw dx10 dyaw=-40`,
  `offView dx10 dyaw=0`, `rmbDefault dyaw=0 click=2`,
  `rmbEmptyMenu dyaw=20 click=0`, `rmbObject dyaw=0 click=2`,
  `mbMenu dyaw=0 click=2`.
* `--plugin-test`: `cameraSpeed` 1.0 -> 2.5 through the config, `rightClickMoves`
  false -> true, and disabling the plugin stops applying the values.
* Not checked: a real in-world drag on the GPU. The Xvfb login form could not be
  driven reliably this session and the LAN server is unreachable, so the mouse
  path is proven by `--camera-test` rather than by hand in game.
* Not ported: RuneLite's zoom-limit varcs, pitch relaxer, control-to-zoom, zoom
  slider tooltip and camera shake, which live in its injected client. 9Lite's
  own wheel zoom and pitch limits are unchanged.

## Step 20: AppImage packaging (2026-11-29)

### What was built

* `shell/build.gradle`: `stageAppImageRuntime`, which copies the shell jar and
  the whole runtime classpath into `shell/build/appimage/lib`.
* `tools/build-appimage.sh`: runs that task, jlinks a Java 11 runtime
  (`java.se,jdk.unsupported`, stripped and compressed), assembles the AppDir
  (launcher, icons 16-128, desktop entry, AppStream metadata, default config,
  LICENSE and THIRD_PARTY.md), downloads appimagetool into `.tools` on the
  first run and packages the AppImage. No FUSE is needed to build: appimagetool
  runs from `--appimage-extract`.
* `tools/appimage/{AppRun,9lite,9lite.desktop,org.ninelite.NineLite.appdata.xml}`:
  AppRun delegates to `usr/bin/9lite`, which runs the bundled JRE from
  `~/.9lite` (or `NINE_LITE_DATA_DIR`), copying the bundled `config.json` there
  on first start. The client's `9lite-config.json` and plugin data therefore
  share a writable directory, and nothing is written inside the read-only
  AppImage mount.

Output: `/var/home/nicholas/Documents/GitHub/9Lite/9Lite-1.0.0-x86_64.AppImage`
(60 MB).

### Verified

* `tools/build-appimage.sh` - BUILD SUCCESSFUL, appimagetool reports `Success`,
  and AppStream validation passes after matching the metadata filename to the
  component id and adding the homepage/developer fields.
* Headless launch on a private Xvfb `:98` with
  `APPIMAGE_EXTRACT_AND_RUN=1 --smoke-test 30000` exits 0. The 9Lite window
  renders the login screen at 796x503 with the 31 px sidebar toolbar
  (`docs/screenshots/appimage-smoke.png`), and the first run creates the data
  directory and copies `config.json`.
* The launcher was also run straight from the staged AppDir (same JRE, same
  jars) with the same result.

### Not verified / known issues

* HD under Xvfb software GL: switching to HD crashes in Mesa's `libGLX_mesa`
  (`SIGSEGV` in `glXQueryDrawable`, called by JOGL `setDefaultSwapInterval`
  during context creation). It reproduced 3/3 with the plain AppDir payload as
  well, so it is the headless software-GL environment, not the AppImage. HD
  needs a check on the real GPU.
* A mounted (FUSE) AppImage launch was not tested: the build container has no
  `fusermount`. The payload was tested with extract-and-run, the documented
  fallback.
* In-world login was not tested with this artifact; the bundled config still
  points at `192.168.0.16`, which this machine cannot reach.

### Next

Rebuild with the same script whenever the client changes; the AppImage always
packages the working tree it is run from.

## Step 20: camera drag direction matches the game client (2026-11-29)

### Bug

The middle-button drag had both axes backwards and the wrong vertical rate. It
rotated the camera away from the cursor (drag right turned the view left) and
moved pitch two units per pixel.

### Source

Jagex's mouse-motion script for middle-button camera movement (script 4731,
still what the OSRS client and therefore RuneLite run; RuneLite only feeds it
`setCameraSpeed`, `setInvertYaw` and `setInvertPitch`):

```
hrot = cameraGetHrot() + (VARC[1653] - arg0) * 2;   // arg0 = mouse x
vrot = cameraGetVrot() - (VARC[1654] - arg1);        // arg1 = mouse y
```

which is two yaw units per pixel and one pitch unit per pixel, with the world
following the cursor. 2009scape's own `BasicInputQOL` plugin
(`plugin-playground/src/main/kotlin/BasicInputQOL/plugin.kt`, `mouseDragged`)
uses the same signs.

### Change

`rt4.Camera.addMouseDrag` now uses `yaw -= dx * 2 * speed` and
`pitch += dy * 1 * speed`, then the same invert flags. Nothing else changed:
the clamp, the tween, the wheel zoom and the button routing are untouched.

### Verified

* `:client:compileJava :shell:compileJava` - BUILD SUCCESSFUL.
* `--camera-test`: `middle dx10 dyaw=-20`, `middle dy10 dpitch=10`,
  `speed2 dx10 dyaw=-40`, `invertYaw dx10 dyaw=40`, `offView dx10 dyaw=0`,
  `rmbDefault dyaw=0 click=2`, `rmbEmptyMenu dyaw=-20 click=0`,
  `rmbObject dyaw=0 click=2`, `mbMenu dyaw=0 click=2`.
* Not checked: a hand drag in world - the LAN server is unreachable from this
  machine, so the direction is verified against the client script and by the
  AWT-level test, not by feel in game. Needs user check.

### Next

User check of the feel in game (drag right should turn the camera right, drag
down should lift toward the top-down view).

## Step 21: camera drag checked in a real world (2026-11-29)

The LAN server was up this session, so the step 20 direction change was checked
in game instead of only through the AWT harness.

### Setup

* Client left at `192.168.0.16` (the shipped config), headless on Xvfb `:99`.
* Created a throwaway account `camtester` (password `camera123`) through the
  in-game Create Account flow, logged in and spawned on Tutorial Island.
* Raw TCP to the world port 43594 is refused from this machine, but the client
  logs in fine: it opens `192.168.0.16:43595` (the management/JS5 port) and the
  world connection follows from it.
* SD renderer, window at 245,150 765x503.

### Tested and how

| Test | Result | Screenshots |
|---|---|---|
| Middle-drag 100 px right | Camera turns right by ~200 yaw units (2/px, the script's amount), scene features (bookcase, plant, sconce) slide left, motion smooth | `phase5_camera_drag_1_before.png`, `phase5_camera_drag_2_after.png` |
| Middle-drag 60 px down | Pitch rises by 60 (1/px): the view lifts toward the top-down angle | `phase5_camera_pitch_1_before.png`, `phase5_camera_pitch_2_after.png` |
| Right-click on bare floor with `rightClickMovesCamera` off | Right-click menu ("Walk here") opens and the camera does not move | `phase5_camera_right_click_menu.png` |

### Broken / unverified

* Arrow keys were not usable as a direction reference: one short press moves the
  camera far more than 200 units and the tutorial NPCs wander, so the before and
  after frames were not comparable. The drag signs are matched to Jagex's script
  4731 and to `BasicInputQOL`, not to the arrow keys.
* The rotation direction is judged from the screenshots; it has not been put
  side by side with a live RuneLite client. Needs a user check of the feel.
  `Invert yaw` and `Invert pitch` flip each axis if it is still wrong.
* Wheel zoom, the pitch clamp and HD were not re-tested this session.

### Next

User check of the drag feel; then back to the remaining Phase 3 items.

## Step 22: RuneLite Key Remapping plugin (2026-11-29)

RuneLite's `keyremapping` plugin is ported as RuneLite's own files, not a
lookalike: `KeyRemappingConfig`, `KeyRemappingPlugin` and `KeyRemappingListener`
are copied from `runelite-master/runelite-client`, and only their client
internals were swapped for RT4's (see `docs/THIRD_PARTY.md`).

### What was built

* Registering plugins can listen to keys: `LitePluginManager` owns a
  `KeyManager`, `rt4/Rt4KeyBridge` installs it as `rt4.Keyboard`'s interceptor,
  and `LiteUI` wires it before plugins start. This is RuneLite's
  `ClientMixin.keyPressed` hook.
* The "Press Enter to Chat" lock is `rt4/ChatInput`: while locked, the chat
  script's `onKey` hook on the chatbox line (interface 137, component 51) is not
  fed keys, and the line is painted with `Press Enter to Chat...`. Only that
  component is cut off, so dialogs and the options interface still get Escape
  and the number keys (an earlier version blocked every key hook and the
  options interface could not be closed with Escape).
* The plugin is `enabledByDefault = true`; RuneLite ships it off. Its config
  defaults are RuneLite's: camera remap on, W/S/A/D, all other remaps off.
* Keybinds are stored in RuneLite's `keyCode:modifiers` format by 9Lite's
  `ConfigManager`, and `LiteConfigPanel` draws a RuneLite-style capture button
  for `Keybind`/`ModifierlessKeybind` settings.

### Tested and how

`--keyremap-test` (new, alongside `--camera-test`) drives the plugin through a
stand-in chatbox and synthetic AWT key events:

| Check | Result |
|---|---|
| Defaults | up W, down S, left A, right D, cameraRemap on, plugin enabled by default |
| Locked line | `camtester<img=3>: Press Enter to Chat...` |
| W while locked | remapped to Up, key char cleared, the `w` key-typed event is consumed |
| Enter while locked | chatbox unlocked, line restored for typing |
| W while typing | left as W (typed, not a camera key) |
| Escape while typing | locked again, prompt painted |
| Backspace on an empty line | locked again |
| cameraRemap off | W stays W |
| fkeyRemap on | `1` becomes F1; with a dialog open it stays `1` |
| Keybind config | an `I` binding survives a save and reload of the config file |

In game (headless Xvfb, LAN server, account `camtester`, Tutorial Island):

| Check | Result | Screenshots |
|---|---|---|
| W / S / A / D while locked | pitch up, pitch down, yaw left, yaw right; no WASD characters appear in chat | `phase6_keyremap_w_pitch_up.png`, `phase6_keyremap_a_turn.png`, `phase6_keyremap_s_pitch_down.png` |
| Enter, then W | Enter switches to typing, so W no longer moves the camera (frame identical) | `phase6_keyremap_typing_blocks_wasd.png` |
| Escape, then W | locked again and WASD moves the camera | `phase6_keyremap_escape_relocks.png` |
| Options interface, Escape | closes normally while the chatbox is locked | (not captured) |

### Broken / unverified

* The prompt itself was not seen in game: the tutorial hint (interface 744)
  covers the chatbox line on Tutorial Island, so only the harness shows the
  painted text and the in-game tests use the WASD-behaviour proof above.
* The keybind capture button in the settings panel was not clicked through.
* `KeyRemappingPlugin.isOptionsDialogOpen()` is always false and the chatbox is
  not refocused on click (RT4 focuses it on any key press), so `Refocus chatbox`
  is a no-op. Both only matter for user-remapped keys.
* Not tested: F-key remap in a real dialog, Ctrl remap, Space remap.

### Next

User check with a character past Tutorial Island: the prompt, typing, and the
settings panel's keybind buttons.

## Step 23: XP tracker survives the session; the "Press Enter to Chat" prompt is real (2026-11-29)

### XP tracker: the session was being thrown away

Reported: switching sidebar tabs and coming back lost the earlier gains, and
experience from before the panel was first opened was never tracked.

Three separate causes, all in 9Lite's own code:

1. `XpTrackerPlugin` cleared the session on every `GameStateChanged(LOGGED_IN)`.
   In RT4 that event is not a login: `LoginManager.loadRegion` sets state 25 for
   every region load and then 30 again, so walking into a new map region wiped
   the tracker. RuneLite guards this exact case ("LOGGED_IN is triggered between
   region changes too") by comparing the account hash; 9Lite now compares the
   account instead (`Player.name37`, base37 of the login name, via
   `XpSource.accountId()`), so only a different character starts a new session.
2. `reset()` (the panel's "Reset All", and plugin start-up) set `loggedIn = false`
   and waited for the next login, so after a Reset the tracker recorded nothing.
   It now begins a new session immediately, baselined on the current experience.
3. A config change restarted the plugin (`LitePluginManager.onConfigChanged`
   ran the plugin's start-up as its "apply"), which for the XP tracker means a
   new session. The manager now carries a separate `refresh` action per plugin:
   the XP tracker redraws its panel, camera and graphics still re-apply their
   settings.

The panel also refreshes in `onActivate()` now, so coming back to the tab
re-reads the state rather than showing whatever it was last painted with.

Verified with `--xp-tracker-test` (synthetic experience; `region-load` posts
`LOADING` then `LOGGED_IN` like a region change, `relogin` posts
`LOGIN_SCREEN` then `LOGGED_IN`, `other-account` changes `accountId`):

```
xp-tracker-test gained=500
xp-tracker-test level=11
xp-tracker-test untouched=0
xp-tracker-test rate=30000
xp-tracker-test region-load=500
xp-tracker-test relogin=500
xp-tracker-test after-reset=50
xp-tracker-test shown-before-tab-switch=[WOODCUTTING]
xp-tracker-test shown-after-tab-switch=[WOODCUTTING]
xp-tracker-test other-account=100
```

`region-load` and `relogin` keep their 500, `after-reset` counts from the reset
(0 -> 50), the panel's skill list is unchanged by an activation (tab switch), and
a different account starts over (100).

### Key Remapping: the prompt never ran in game

Two bugs, both now fixed:

* `ChatInput.apply()` was called from `client.mainUpdate()`, which the client
  only runs while `gameState == 10` (the login screen); in game only
  `Protocol.loop()` runs. The prompt was painted on the login screen and never
  in the world. It is now called from the main 20 ms loop next to the game tick,
  so it runs in both.
* `ChatInput.blocks()` compared `component.id` (the child index, e.g. 51) with
  the full `137 << 16 | 51` id, so it never matched and no key was ever withheld:
  the earlier in-game "typing blocks WASD" results came from the plugin's typing
  flag alone. It now compares the component itself, and keys are evaluated when
  they are delivered, after the key listener has had its say, so the Enter that
  starts typing still reaches the game exactly as in RuneLite.

The lock is also re-established when the chatbox line appears or goes away
(login, logout, a dialog, quick chat), instead of keeping whatever state the old
screen left behind. `KeyRemappingPlugin.isTyping()` now reads the client lock
rather than its own flag, so an automatic relock is always seen by the listener.

### Quick chat (where 9Lite cannot simply copy RuneLite)

2009scape's quick chat keeps the chatbox input line on screen but moves its key
hook to the phrase browser (component `137:18`), so the line itself stops
listening. That state is what 9Lite keys off: the prompt is hidden, keys are
neither blocked nor remapped, and the browser's own keys (G/T/S/E/C/M, Enter for
search) work. When the browser closes the line takes its hook back, the
transition relocks, and the prompt returns. RuneLite has no equivalent: its
script callback keeps painting the prompt regardless, which is why this needed
handling rather than a straight port.

`ChatInput.isFocused()` documents this, and `-PdebugChat=true` (or
`-D9lite.debugChat=true`) prints the chatbox state and every key-taking
component once a second, which is how the quick chat hook was found.

### Verified in game (headless Xvfb, LAN server 192.168.0.16, account `wasdtest1`)

| Check | Result | Screenshot |
|---|---|---|
| After login | `wasdtest1<img=3>: Press Enter to Chat...` in the chat line | `phase7_chat_prompt_locked.png` |
| W while locked | camera pitch moves, no character is typed, prompt stays | `phase7_chat_camera_wasd_locked.png` |
| Enter | quick chat opens; the prompt disappears and the browser takes the keys | `phase7_chat_quickchat_open.png` |
| Escape | quick chat closes, the prompt comes back | `phase7_chat_prompt_after_escape.png` |
| Debug dump | `locked=true focused=true dialog=false top=548 input=shown ... onKey=true` with the prompt text, `focused=false dialog=true` (hook `137:18`) while quick chat is open | |

### Broken / unverified

* **Free-text typing was not exercised in game**: the test account is limited to
  quick chat by the server (the account-creation terms say so), so Enter opens
  the phrase browser instead of a text line. The typing, Escape, backspace and
  remap paths are covered by `--keyremap-test`, not by hand in the world.
* **No in-game experience was gained** for the XP tracker: no reachable training
  target was found from Lumbridge (the nearby trees are willow/level 30, the rats
  and men could not be clicked). The session fix is covered by the harness and by
  the `LOADING`/`LOGGED_IN` pairs in the event log, but the panel has only been
  seen in its empty state in this session.
* `isOptionsDialogOpen()` still returns false (only affects a user-remapped
  Space); the options dialog itself was seen and Escape still closes it.

### Next

User check on an account with normal chat: the prompt while closed, typing after
Enter, Escape to relock, and the XP tracker accumulating across sidebar tab
switches and region changes.

## Step 24: Enter types instead of opening quick chat; the XP session starts at login (2026-11-29)

### Enter, quick chat, and where the 2009 chatbox actually decides

The cache's scripts are dumped in `2009scape-master/dumps/530/script/`, so the
behaviour is readable rather than guessed:

* `[clientscript,script73]` is interface 137's key handler (component 137:51,
  the input line). Its structure:

  ```
  if (staffmodlevel > 0) { page up/down }
  else if (underage | map_quickchat) {
      if (key = return) { script1050(0, ""); return; }   // quick chat, always
      ... print a warning, return
  }
  if (key = return) {
      if (string_length(%varclientstring_1) <= 0) { script1050(0, ""); return; }
      chat_sendpublic(%varclientstring_1); ... %varclientstring_1 = "";
  } else { %varclientstring_1 = script74(%varclientstring_1, 0, key, char); }
  ```

  `script1050(0, "")` is the quick chat browser (it hides 137:50/51, shows
  137:1/17, loads the phrase categories), and **both** branches call it for an
  Enter with an empty line. That is why "Press Enter to Chat" opened quick chat
  here and not in RuneLite: OSRS's chatbox has no quick chat, so RuneLite just
  lets the key through.
* `[clientscript,script1362]` sets the line up at login and, in the quick-chat
  case, paints "Left-click here to enter Public Quick Chat or right-click for
  Clan Quick Chat." itself, which 9Lite's prompt used to paint over.

9Lite now keeps the Enter for itself while the prompt is showing, opens the text
line, and paints it: typing reaches `script74` as usual. While typing, Enter
with text is left to the script (it sends and clears the line, and `apply()`
brings the prompt back once the line is empty); Enter on an empty line is taken
and closes the line. Quick chat is therefore unreachable from the keyboard, and
the prompt comes back after a send, after Escape, after Backspace on an empty
line, and after a dialog or the quick chat browser closes.

`GlobalConfig.TEXT_CHAT` (`config.json` `"textChat": true`) also removes the
game's own quick-chat-only rule for accounts and worlds that have it: the two
script opcodes that report it (`3328` and `map_quickchat`) return 0, and the
send checks in the same script are bypassed. Without that, an account the game
limits to quick chat would have every typed character swallowed by script 73's
first branch.

| Check (headless Xvfb, LAN server, `wasdtest1`) | Result | Screenshot |
|---|---|---|
| After login | `Press Enter to Chat...`, `locked=true focused=true dialog=false` | `phase7_chat_prompt_locked.png` |
| Enter | text line open, prompt gone, no quick chat (`focused=true dialog=false`) | `phase7_chat_typing_after_enter.png` |
| Type `hello`, Enter | message sent (`Wasdtest1: Hellosleep1` in the history), prompt back | `phase7_chat_sent_prompt_back.png` |
| Enter, Enter (nothing typed) | line closed, prompt back, `dialog=false`: quick chat never opened | (dump) |
| W while the prompt shows | camera pitch moves, no character typed, prompt stays | `phase7_chat_camera_wasd_locked.png` |

`--keyremap-test` gained the two new transitions:
`emptyEnter consumed=true locked=true`, `sendEnter consumed=false locked=false`,
`afterSend locked=true text=...Press Enter to Chat...`.

### XP tracker: the first gain was being used as the baseline

`9lite.debugXp` (`-PdebugXp=true`) showed the sequence at login:

```
xp-debug startUp loggedIn=false account=0
xp-debug state=LOADING session=false loggedIn=false
xp-debug state=LOGGED_IN session=false loggedIn=false
xp-debug beginSession account=80931023258179
xp-debug stat ATTACK=0 loggedIn=true session=true state=none
...
xp-debug stat WOODCUTTING=0 loggedIn=true session=true state=none
```

`LOGGED_IN` arrives before the login's stat block, so `baselineSkills()` reads
every skill as 0 and finds nothing to baseline. The stat packets that follow are
the real baseline, but `onStatChanged` dropped every one with 0 experience and
then treated the *first real gain* of such a skill as its baseline:

```
xp-debug stat FISHING=0 loggedIn=true session=true state=none
xp-debug stat FISHING=500 loggedIn=true session=true state=none   <- gain lost
```

So a skill that had never been trained lost its first level's experience, and
nothing gained before the panel was first shown was ever counted. Fixed by
baselining the zero-experience packets too (they are the login value) and by
leaving the whole baseline to those packets when the login has not applied its
stats yet (`baselineSkills()` only runs when some skill is non-zero, which is
the reset and account-change case, where the tables are loaded).

In game, with the tracker tab never opened this session and Fishing at 0:

| Check | Result | Screenshot |
|---|---|---|
| `::addxp fishing 500` | `xp-debug stat FISHING=500 ... state=0`, then the tab shows Gained 500, XP Left 12, Lvl 5 90.32% | `phase7_xp_tracks_before_first_open.png` |
| Switch to Configuration and back | still Gained 500 and the Fishing box | `phase7_xp_survives_tab_switch.png` |

`--xp-tracker-test` now also covers it: `xp-tracker-test from-zero=300` (a 0 ->
300 gain is 300, not 0), alongside `region-load=500 relogin=500 after-reset=50
shown-before-tab-switch=[WOODCUTTING] shown-after-tab-switch=[WOODCUTTING]
other-account=100`.

### Broken / unverified

* Clicking the chat line still runs the cache's own handler; whether that opens
  quick chat on this account was not checked. Enter cannot reach it.
* Private messages: the `TEXT_CHAT` override also loosens the client-side send
  check for private chat, but receiving underage-filtered private messages is
  untouched.
* The first XpInfoBox layout after a tab switch can show only its progress bar
  for one repaint (the next activation draws it fully); the numbers are correct
  throughout.
* Nothing was gained by playing: experience was added with the server's
  `::addxp` admin command, which sends the same `UPDATE_STAT` packet as any
  training action.

### Next

User check on their own account: Enter to type, Enter to send or to close, and
the XP tracker counting everything since login without the tab having to be
open.

## Step 25: the last backspace no longer leaves a character behind (2026-11-30)

Backspacing the chat line to nothing ends typing, as it should, but typing again
brought back the character that had just been backspaced, in front of the new
one. The chatbox script keeps the typed text in two places: the line it paints
(`interface_137:com_51`) and its own client string var, `%varclientstring_1`,
read and written by `~script74`. The key that empties the line is the backspace
on the last character, and 9Lite blocks that key from the script (the chatbox is
locked before it is delivered), so the script never removed the character from
its copy. The painted prompt hid it until the next Enter, which repainted the
line as empty, and then the next key was appended to the character still in the
var:

```
%varclientstring_1 = "h"      after the blocked backspace
paint                             "*"          (looks empty)
type e                            "he*"        (h is back)
```

`ChatInput.clearTyped()` empties the var, and it is called wherever 9Lite takes
the line over from the script: on the backspace that ends typing (in the Key
Remapping listener, right after locking) and in `startTyping()`, so a fresh line
painted as `*` always matches the script's empty text. The var id is known from
the decompiled cache script, not guessed:

```cs2
// [clientscript,script73]
} else {
    %varclientstring_1 = ~script74(%varclientstring_1, 0, $key0, $char1);
}
```

`--keyremap-test` puts a character in `%varclientstring_1` before the backspace
and prints it afterwards: `backspaceOnEmpty locked=true scriptText=[]` (and `enter`,
`emptyEnter`, `sendEnter`, `afterSend` are unchanged). Both modules compile.

Checked in game on the LAN world (`192.168.0.16:43595`, `wasdtest1`, HD, headless
on `:99`) with `-PdebugChat=true`, whose dump prints the raw input-line string:

| Step | Line afterwards | Screenshot |
|---|---|---|
| Enter, type `ab` | `Wasdtest1<img=3>: <col=0000ff>ab*`, typing works | `phase7_typing_ab.png` |
| Backspace twice | `Wasdtest1<img=3>: Press Enter to Chat...` | `phase7_prompt_after_backspace.png` |
| Enter, type `c` | `Wasdtest1<img=3>: <col=0000ff>c*` — no `b` came back | `phase7_typing_after_backspace.png` |
| Enter, send `c` | `→ Wasdtest1: C` in the chat, prompt returns | — |
| Type `abc`, Escape, Enter, type `d` | `<col=0000ff>d*` — the discarded text stays gone | `phase7_typing_after_escape.png` |

Typing while the prompt is showing still does nothing (the keys are remapped or
ignored, as with RuneLite's `blockChatInput`): after the send, the `hi` typed
behind the prompt never reached the chatbox.

## Step 26: Enter submits the chatbox input modes (fletching X, Withdraw-X) (2026-11-30)

With Key Remapping on, an "Enter the amount:" box (fletching X logs, bank
Withdraw-X) accepted digits but not Enter, so it could not be submitted and the
chat line opened behind it. The box also stayed on screen afterwards.

The box is not a dialog the chatbox replaces: it is one of the chatbox input
*modes*, interface 752, laid over the chatbox (clientscript 103/104/105/108/109/
110/1157). Its text field is `interface_752:com_5` and its key handler is
`script112`:

```cs2
// [clientscript,script108]
if_sethide(false, interface_752:com_3);
if_settext("*", interface_752:com_5);
if_setonkey("script112(event_keycode, event_keychar)", interface_752:com_5);
if_setondialogabort("script138", interface_752:com_5);
```

The chat line underneath keeps its own hook (it is only hidden when a script
hands the input over with `if_setonkey(null, interface_137:com_51)`, which this
path does not do), so `ChatInput.isFocused()` still called the chat line the
input and the Key Remapping listener swallowed Enter.

There was a second trap behind it. The box closes by hiding its parent layer
(`if_sethide(true, interface_752:com_3)` in clientscript 112), so the text field
`752:5` stays visible on its own flag, keeps its hook and keeps the number it was
given:

```
chat-dump c 49283077 ... onKey=true text=[5*]     752:5 after submitting 5
```

Any "some component has a key hook" test is therefore true forever after the box
has been used once. Visibility in RT4 is pruned by parents when the client draws
and processes components, so `ChatInput.isVisible()` now walks the parent chain
(`InterfaceList.getParent`), and `isFocused()`, `apply()` and `isDialogOpen()`
all use it. The listener also leaves Enter to the game whenever another visible
component has a key hook, so the amount box, a dialogue's continue and the quick
chat phrase browser all keep their keys.

Checked in game (LAN world, `wasdtest1`, headless on `:99`, `-PdebugChat=true`),
bank open, Withdraw-X on 25 coins:

| Step | Result | Screenshot |
|---|---|---|
| "Enter the amount:" showing | `focused=false dialog=true`; digits reach the box | `phase7_amount_box_open.png` |
| `5`, Enter | box closes, 5 coins withdrawn (bank 25 -> 20 -> 15, 10 in the pack), `focused=true dialog=false`, prompt back | `phase7_amount_submitted.png` |
| Enter with the bank still open | chat line opens, `ok` sends as `Wasdtest1: Ok` | `phase7_chat_with_bank_open.png` |

`--keyremap-test` gained `enterInDialog consumed=false locked=true` (a dialog
component with a key hook keeps Enter; the chat stays locked), and the earlier
cases are unchanged: `emptyEnter consumed=true locked=true`,
`sendEnter consumed=false locked=false`, `afterSend locked=true`.

Escape does not close the box, before or after this change: the engine has no
Escape handler at all, the abort scripts run from the server's `GAME_FRAME_UNK`
packet, and the server does not send it for a key press. That is the stock
client's behaviour; the box is submitted with Enter.

## Step 27: a click on the chat line focuses it; quick chat keeps its menu (2026-11-30)

Clicking the chatbox input line ran 2009scape's own click handler and opened
quick chat. RuneLite's chatbox focuses the text line instead, and leaves quick
chat to its right-click entries, so that is what 9Lite does now.

The click lands on interface 137 component 52, the layer over the chat line:

```
// [clientscript,script1049](int $int0)
if ($int0 = 1) { ~script1050(0, ""); }      // Public Quick Chat
else if ($int0 = 2) { ~script1050(2, ""); } // Clan Quick Chat
```

That layer is only as wide as the player-name prefix: clientscript 1362 sizes it
with `parawidth("<chat_playername><img=3>:", ...)`, which is why a click worked
over "wasdtest1" and did nothing over the rest of the line. `ChatInput.apply()`
now widens it to the line's own width, so the whole input line is clickable, and
`ChatInput.clickFocusesChat()` takes op 1 of that layer (`startTyping()`, the
same path Enter uses). A click while already typing is taken and does nothing,
so it cannot wipe the line. With `textChat` off, clicks are left alone and behave
as the game intends.

The menu still has to open quick chat, and a left click and a menu choice both
run `MiniMenu.doAction`. The left click comes from `MiniMenu.processClick`, the
menu choice from `Protocol`, so `doAction` gained a `fromMenu` flag: the original
`doAction(int)` keeps its `@OriginalMember` and delegates with true, while
`processClick` passes false and the chatbox click is taken there and then.

Checked in game (LAN world, `wasdtest1`, headless on `:99`, `-PdebugChat=true`):

| Step | Result | Screenshot |
|---|---|---|
| Left click at x=450 on the input line | focuses it: `locked=false`, line `wasdtest1<...>: <col=0000ff>*` (before this, that spot only offered "Cancel") | `phase8_click_focuses_chat.png` |
| Type `gg`, Enter | sends `Wasdtest1: Gg`, prompt returns | `phase8_click_then_send.png` |
| Click the line while `z` is typed | line keeps `z*`, no quick chat | `phase8_click_keeps_typed_text.png` |
| Right click the line | menu: Public Quick Chat / Clan Quick Chat / Cancel | `phase8_quick_chat_menu.png` |
| Choose Public Quick Chat | quick chat opens as before (`focused=false dialog=true`) | `phase8_quick_chat_from_menu.png` |
| Enter after closing quick chat | text line opens, `z` types, Escape closes it | - |

`--keyremap-test` reports `clickLine op1=true locked=false op2=false
elsewhere=false`, and the rest of the suite is unchanged.

## Step 28: the XP tracker bar's text sits in the middle of it (2026-11-30)

The labels in the XP tracker progress bar hung out of the bottom of the bar
instead of sitting in the middle. RuneLite's `ProgressBar` is vendored here
byte-for-byte unchanged, so the bar itself is not the problem: its height of
16 px was chosen for RuneLite's own small font, and the shell substitutes a
system font (the RuneScape TTFs are Jagex artwork and are not shipped).

Measured with the new `--progress-bar-test` harness, which builds the bar the
way `XpInfoBox` does and prints the geometry:

```
font=SansSerif.plain size=12.0 ascent=13 descent=4 height=17
wrapper=182x23 bar=168x16 barPref=100x16
label=[Lvl. 9] bounds=Rectangle[x=0,y=0,width=56,height=16] pref=33x19 textHeight=17
```

So: a 16 px bar, a 17 px line box and a label whose preferred height is 19 px
(17 + the label's `EmptyBorder(2, 5, 0, 0)`). The bar clipped the last pixel of
the text, and because the label's ascent includes the space above the capitals
the visible text ended up sitting on the bottom edge.

RuneLite's own numbers are the same shape with a 13 px line box: 2 px of inset
above, 13 px of text, 1 px of bar below. `ProgressBar` now keeps that spacing
rule and takes the text height instead of a hardcoded 16:

```java
final int textHeight = getFontMetrics(FontManager.getRunescapeSmallFont()).getHeight();
setPreferredSize(new Dimension(100, Math.max(16, textHeight + 3)));
```

and `paint()` fills the bar over `getHeight()` instead of a literal 16, so the
foreground covers the whole bar (it was 16 of 20 px otherwise). With the
substitute font the bar is 20 px tall; with a font that has RuneLite's metrics
it comes out at 16 again, so nothing else changes if one is ever added.

Checked with `--progress-bar-test` (bar 168x20, labels 56x20, 2 px above and 1 px
below the 17 px text; PNG in `/tmp/xp-progress-bar.png`) and in game (LAN world,
`wasdtest1`, headless on `:99`, `::addxp fishing 500`, XP tab):

| Check | Result | Screenshot |
|---|---|---|
| Before | text on the bottom edge of the bar, `16,75%` clipped | `phase8_xp_bar_before.png` |
| After | `62,83%` / `Lvl. 12` centred, fill covers the whole bar | `phase8_xp_bar_after.png` |
| Whole box | stats and bar line up, no gap under the bar | `phase8_xp_bar_panel.png` |

*Superseded by step 31: the 2 px above / 1 px below rule still left the text a
pixel low, and made the bar 20 px. It now measures the cap height and is 16 px.*

## Step 29: overlay layer, world to screen projection, ground items and tile indicators (2026-11-30)

The next item in `docs/PLUGINS.md` was the overlay layer, its projection, and
the two plugins that prove it.

**Why not a Swing panel.** RT4 renders into a heavyweight OpenGL canvas
(`GameShell.canvas`), and AWT paints a heavyweight sibling in its own X window:
a lightweight panel stacked over it is never shown. So overlays are drawn inside
the client's frame instead. `LiteHooks` gained `drawOverlays()`, which
`client.draw()` calls after the interfaces and before `GlRenderer.swapBuffers()`
(or the software blit), and the shell's `OverlayLayer` paints the enabled
plugins there through `rt4.LiteOverlay`, which wraps the client's own 2D
rasterisers (`GlRaster`/`SoftwareRaster`) and its pixel font (the one the game
writes overhead text with). Drawing is clipped to `Camera.viewport*`, so an
overlay never paints over the chatbox.

**Projection.** `rt4.LiteProjection.project(xFine, yFine, height)` calls
`ScriptRunner.projectToScreen(width / 2, viewportZoom, yFine, height,
height / 2, xFine, viewportZoom)` and adds the viewport origin, flipping its
y-up screen offset into canvas pixels. That is the client's own projection -
the one overhead text, head icons and hint arrows use - so it matches the scene
by construction rather than re-deriving the camera maths, and it follows the
zoom, pitch, window size and FOV padding of the frame. It returns null behind
the camera and outside the loaded scene.

**Plugins.**
`grounditems` labels the top item of every stack within `maxDistance` (16)
tiles of the player, using `ObjTypeList.get(...).name`, and appends the amount
when the stack holds more than one. `tileindicators` outlines the tile the
player is on (cyan) and the end of the player's path (grey), projecting each
corner at its own terrain height so the marker follows slopes. Both register
with the overlay layer in `startUp()` and read their settings as they draw.

The walk destination needs care: `MiniMenu.walkDestTileX/Y` is only valid while
`SceneGraph` renders the walk flag, which clears `walkPending` at the end of
every scene pass, so overlays (drawn later in the frame) never see it. The
plugin uses the end of the player's movement queue instead
(`PlayerList.self.movementQueueX/Y[movementQueueSize - 1]`), which is the same
tile and outlives the frame.

**Checked** in game (LAN world, `wasdtest1`, headless on `:99`, fixed
765x503), with the client's own frame hook:

| Check | Result | Screenshot |
|---|---|---|
| Current tile | cyan outline on the player's tile, following him as he walks | `phase9_tile_current.png` |
| Destination tile | grey outline on the clicked tile 0.3 s after the click, while walking | `phase9_tile_destination.png` |
| Ground items | dropped item labelled `Wooden shield` on its tile, correct under perspective | `phase9_ground_items.png` |

Not done: the tile fill (the overlay primitives have no polygon fill) and
RuneLite's value colours (no bundled price file yet), both noted in
`docs/PLUGINS.md`.

**Next (requested 2026-11-30):** RuneLite's colourful plugin icons in the
sidebar. The sidebar is grey line art drawn by `LiteIcons` today; RuneLite gives
each navigation button the 16 px PNG its plugin ships (Configuration
`config_icon.png`, XP Tracker `/skill_icons/overall.png`, friend notes, Grand
Exchange, loot tracker), which is where its colour comes from. The task, the
icon files with their sizes and colour counts, and the asset rule (RuneLite's
own drawings only, never Jagex sprites; record each copy in `THIRD_PARTY.md`)
are written up in `docs/PLUGINS.md` under "Sidebar icons".

## Step 30: RuneLite's colourful sidebar icons (2026-11-30)

The sidebar was grey line art drawn in one tone by `LiteIcons`. RuneLite's colour
comes from the image each plugin hands to its navigation button, so the shell now
does the same.

**What changed.**

* `@PluginDescriptor` gained `icon()` — a classpath resource path, empty for the
  drawn icon. RuneLite has no such field (its plugins pass the image to the
  `NavigationButton` they build), so this is a documented 9Lite addition.
* `LiteIcons.forPlugin(configName, path)` loads the resource once with `ImageIO`
  (cached by path) and falls back to an icon drawn for that `configName`, so a
  plugin with no artwork, or a stripped classpath, still gets a button instead
  of an exception. Six drawn icons: camera (blue lens), graphics (lit monitor),
  ground items (gold coin), tile indicators (cyan diamond), key remapping (gold
  key), plugins (red plug). The Configuration gear and the XP tracker chart fall
  back to drawn equivalents of RuneLite's own images.
* `LitePluginManager.PluginEntry.getIcon()`, used both by `LiteNavigation` for
  the toolbar buttons and by `LitePluginListPanel` for each row, so every plugin
  shows its own colour in the sidebar and in the list.
* Two RuneLite PNGs copied byte-for-byte, recorded in `docs/THIRD_PARTY.md`:
  `skill_icons/overall.png` (23x22, the XP tracker's bar chart, named by the
  plugin descriptor) and `net/runelite/client/plugins/config/config_icon.png`
  (16x15, the Configuration gear). No Jagex art: the skill sprites still come
  out of the game cache via `plugins/xptracker/SkillIcons`.

**Checked.** New `--icons-test` harness prints every icon's size and colour
count, which tells a copied PNG from a drawn fallback, and exercises the missing
resource path:

```
icons-test plugin camera=16x16 colours=16 ... keyremapping=16x16 colours=26
icons-test configuration=16x15 colours=115          <- RuneLite's PNG
icons-test xptracker (RuneLite PNG)=23x22 colours=20 <- RuneLite's PNG
9Lite icon missing, drawing it instead: /icons/does-not-exist.png
icons-test xptracker (missing path)=16x16 colours=4  <- fallback, no exception
```

Then in game (LAN world, `wasdtest1`, headless on `:99`, fixed 765x503): the
toolbar shows RuneLite's tan Configuration gear, the red plug for Plugins and
RuneLite's red/green/blue XP chart, and the plugin list shows a coloured icon
per row (camera, monitor, gold key, coin, tile diamond, XP chart). No "9Lite
icon missing" line appeared in the run log, so both copied PNGs were found on
the classpath. Screenshots: `phase10_sidebar_icons.png`,
`phase10_plugin_list_icons.png`, `phase10_sidebar_window.png`.

## Step 31: tile markers on the ground, a centred bar, and text that matches RuneLite's size (2026-11-30)

Three complaints from the same session, all of them visible in game.

### Tile indicators floated at the player's chest

Step 29 added `rt4/LiteProjection`, which wraps the client's own
`ScriptRunner.projectToScreen` and added `Camera.viewportY + viewportHeight -
screenY` to the result, on the assumption that `projectToScreen` measured y
upwards from the bottom of the viewport. It does not: `drawOverheads` draws the
head icons at `top + screenY`, so `screenY` is a y-down offset from the top of
the viewport, the same convention as the shell's canvas. Subtracting it from the
viewport height mirrored every marker about the centre of the view, which is
exactly what the screenshots showed: the current-tile outline sat across the
player's chest and the ground-item label hovered in mid-air, and a tile further
from the centre was wrong by twice its distance.

`project()` now returns `{viewportX + screenX, viewportY + screenY}`. Because
`OverlayGraphics` shares that projection, the tile outlines, the destination
outline and the ground-item labels all moved together.

### The bar's text was still low

The step 28 rule (2 px above, 1 px below, bar = text height + 3) aligned the
font's *line box*, not the glyphs: `JLabel` centres the line box, and the ascent
carries the empty space above the capitals, so the visible text sat low by
`ascent - capHeight - descent`. RuneLite does not notice because its own font
has a cap height equal to ascent minus descent; the substitute font does not.

`ProgressBar` now measures the cap height itself (a `GlyphVector` of `"H"`) and
splits that difference between the insets, so the capitals are centred whatever
font the shell supplies:

```java
final int capHeight = capHeight(font);
final int topInset = Math.max(0, metrics.getDescent() + capHeight - metrics.getAscent());
final int bottomInset = Math.max(0, metrics.getAscent() - capHeight - metrics.getDescent());
setPreferredSize(new Dimension(100, Math.max(16, metrics.getHeight() + topInset + bottomInset)));
```

With the 11 px small font that is ascent 12, descent 4, cap 8, height 16 and no
insets at all, so the bar is RuneLite's 16 px again and the eight cap rows sit
in rows 4-11, i.e. 4 px of bar above and 4 px below. `--progress-bar-test`
prints `font=SansSerif.plain size=11.0 ascent=12 descent=4 height=16`,
`bar=168x16`; the render has white ink on rows 4-11 of a 0-15 bar, and in game
the bar spans rows 269-284 with its text on rows 273-280, symmetric to the pixel.

### The text was a size too large

`FontManager` used the platform sans-serif at RuneLite's nominal sizes (16, 16
bold, 12 small). RuneLite's sizes are for its RuneScape pixel fonts, which draw
much smaller capitals at the same nominal size, so every panel's text came out
larger than RuneLite's. The sizes are now one step down: default and bold 15
(11 px capitals), small 11 (8 px capitals), which matches the game's own 12 px
chat font in the same screenshot instead of standing out above it.

### Checked

* `--progress-bar-test`: bar 16 px, labels 16 px, no insets, ink centred (see
  numbers above); PNG rows measured with ImageMagick.
* In game (LAN world, `wasdtest1`, headless on `:99`, 765x503): the current-tile
  outline lies on the ground tile under the player's feet and follows the tile's
  perspective; a dropped coin stack shows `Coins (101)` directly above the tile
  it is on, not in mid-air; the XP tracker bar reads `Lvl. 13 60,94% Lvl. 14`
  centred in a 16 px bar with text the size of the game's own chat font.
  Screenshots: `phase11_tile_fixed.png`, `phase11_xp_bar_centred.png`.

Not verified: the destination marker was not re-photographed on its own (it uses
the same `OverlayGraphics` projection as the current tile, which was), and other
panels were not re-checked against RuneLite at the new font size — the change is
a uniform scale-down, so nothing gained width or height, but no side-by-side
comparison of the Configuration or plugin list panels was made.

## Step 32: tile indicators behave like RuneLite's (2026-11-30)

The destination marker followed the path instead of marking the end of it. The
old code read `movementQueueX[movementQueueSize - 1]`, which is only the end of
the ten-slot queue the client uses to slide one step at a time: click ten tiles
away and it showed a tile a few steps ahead, moving along with the player.

**What RuneLite draws.** `TileIndicatorsOverlay.render` draws three tiles in
order: the hovered scene tile (`WorldView.getSelectedSceneTile`), the destination
tile (`Client.getLocalDestinationLocation`) and the player's true tile
(`Player.getWorldLocation`), each with its own toggle, highlight colour, fill
colour and border width from `TileIndicatorsConfig`. The destination is the tile
the walk was sent to, so it stays there until the player arrives.

**The destination.** RT4 has the same value: `LoginManager.mapFlagX/mapFlagY` is
the client's own walk flag, set from the end of the path (`PathFinder.queueX[0]`)
when the walk packet is sent, cleared by `ScriptRunner` when the player reaches
it and moved with the scene. `plugin.api.API.GetMapFlagTile()` already exposed it,
so the plugin reads that instead of the queue.

**The true tile.** `movementQueueX[0]` is only meaningful while a step is queued;
standing still the queue is empty and holds a stale value, which is why the
current-tile marker was projected at scene (0,0) and never appeared. The plugin
now uses the front of the queue while walking and the model's own tile
(`xFine >> 7`) otherwise, which is the tile the game has the player on.

**Options.** `TileIndicatorsConfig` is RuneLite's file, copied as-is (see
`docs/THIRD_PARTY.md`), so the settings panel has RuneLite's sections and items:
Destination tile, Hovered tile and Current tile, each with "Highlight …",
"Highlight color", "Fill color" and "Border width". RuneLite's defaults come with
it, so a fresh configuration shows only the destination tile until the other two
are switched on.

**Config panel.** `LiteConfigPanel` gained what those items need: `@ConfigSection`
fields become collapsible orange headings with their items underneath (ordered by
section position, then item position and name, as RuneLite orders them), `Color`
items show a swatch over a checkerboard and open a colour chooser whose preview
panel carries a transparency slider when the item is `@Alpha`, and `double` items
use `@Range` for their spinner bounds. Colours are stored alpha-inclusive in the
existing `AARRGGBB` form.

**Drawing.** `LiteOverlay.fillPolygon` fills the tile with one horizontal span per
row through the client's own alpha rasterisers, so the translucent fill RuneLite
draws is now there too; the outline uses the configured border width through the
existing thick-line primitive.

### Checked

* `--tile-test` (new harness): resolves the saved configuration and prints
  `current=true destination=true hovered=false`, destination colour grey at alpha
  255, fill black at alpha 50, border 2.0, cyan current highlight - RuneLite's
  defaults plus the saved toggle.
* In game (LAN world, `wasdtest1`, headless `:99`, tutorial island after the local
  server reset the account): the plugin's settings page shows the three sections
  with their swatches, spinners and checkboxes; the true-tile marker draws as a
  cyan outline on the tile under the player; a click two tiles away draws the
  destination marker (grey outline, translucent fill) on the clicked tile, not on
  the next step, and the marker disappears when the player arrives
  (`flag=null`). Screenshots: `phase12_tile_options.png`,
  `phase12_tile_current.png`, `phase12_tile_destination.png`.

Not verified: a ten-tile walk in open terrain was not photographed - the local
server had reset the test account into the tutorial, whose rooms only allow a
couple of tiles of movement - and the hovered-tile option was not switched on in
game, so its projected-tile search has been compiled but not seen drawing. Both
are the same code paths the destination and true-tile markers exercise.

## Step 33: all four sides of the tile outline (2026-11-30)

The tile markers drew only two of their four edges. The lines themselves were
fine; the HD renderer was throwing half of them away. `GlRenderer` turns on
`GL_CULL_FACE` with `GL_BACK` when it starts the scene (`GlRenderer` line 293)
and `begin2DNoTexture`, the 2D state the overlays draw in, never turns it off.
`GlRaster.drawThickLine` is a one-sided quad emitted as a triangle fan whose
vertex order is chosen from the line's diagonal, not from the direction it is
travelled in - so a quad drawn NE-to-SW faces the camera and the same quad drawn
SW-to-NE faces away, and the four edges of a tile alternate between the two.
The result was a tile with its top and right edges drawn and its bottom and left
edges culled.

The fix is in `rt4.LiteOverlay.drawLine`, our own wrapper: on the HD path it
disables `GL_CULL_FACE` around the thick line and re-enables it in a `finally`,
so the overlay's own 2D geometry is never culled and the scene's culling state is
back before the next frame. The SD path (`SoftwareRaster`, filled triangles, no
culling) was correct already. Nothing in the client primitive was changed.

### Checked

In game (LAN world, `wasdtest1`, headless `:99`, Lumbridge courtyard), a click a
few tiles away draws the destination tile as a closed rectangle - grey outline on
all four edges over the translucent fill, with the player walking away from it.
`phase16_tile_outline.png` (context) and `phase16_tile_outline_zoom.png` (the tile
at 3x, which shows each edge joined at its corners). The true tile and hovered
tile use the same `drawLine`, so they gain the missing edges with it; only the
destination tile was photographed.

## Step 34: one marker per tile when the walk ends where you stand (2026-11-30)

Clicking the tile the player is already on sets the walk flag to that same tile
for the moment before `ScriptRunner` clears it, so the destination marker and the
current marker were drawn on one tile: two translucent fills over each other, and
a doubled border. The two markers now never stack. When the destination tile is
the current tile and the current-tile marker is on, the destination is skipped
and only the current tile is drawn; a walk to any other tile keeps its grey
marker, and a cleared flag draws nothing. Hovering is untouched and still stacks
on top of either marker, which is the darker fill the user wants for
hover + current.

`TileIndicatorsPlugin.sameTile(int[], int[])` holds the comparison (null matches
nothing), `paint` uses it before drawing the destination, and `--tile-test` now
prints the three decisions.

### Checked

* `--tile-test` prints `destination on the current tile hidden=true neighbour
  drawn=true cleared flag drawn=true` with the saved config (current and
  destination both on).
* In game (headless, Lumbridge courtyard, current and destination markers on): a
  click two tiles away draws cyan on the player's tile and grey on the clicked
  one, both complete, fills single (`phase17_destination_and_current.png`).

Not verified: the overlap itself was never photographed - the state lasts less
than a tick, and the captures of a click on the player's own tile showed only the
cyan marker (which is the fix working, but it does not prove the flag was set).
The rule itself is exercised by the harness above, which calls the same
predicate the overlay uses.

## Step 35: overlays under the interface, over the scene (2026-11-30)

Tile markers were drawn at the end of the frame, after the whole interface, so
with a shop open the marker for the tile you stood on was painted across the
shop's item grid instead of being covered by it. RuneLite's overlays sit on the
ABOVE_SCENE layer: above the world and below every widget, which is why an open
interface hides them there.

RT4 draws the world from the game-viewport component in the middle of the widget
pass (`Cs1ScriptRunner`, where `ScriptRunner.renderGameScene` is called), so the
overlay call moved from the end of `client.mainRedraw` to immediately after that
call. That is the same place in the frame RuneLite uses: the scene is on screen,
the rest of the interface has not been drawn yet, so widgets paint over the
markers. `OverlayLayer` already clipped painting to `Camera.viewport*`, so nothing
outside the 3D view was ever touched.

### Checked

In game (headless, Lumbridge courtyard, current and destination markers on):

* markers still draw over the world - cyan tile under the player, 395 cyan pixels
  in the view region (`phase18_overlays_over_scene.png`);
* with the Report Abuse interface open over the same tile, the count in that
  region is 0: the interface covers the marker instead of it punching through
  (`phase18_overlays_under_interface.png`).

Not verified: the same check with a real shop interface, which needs a shopkeeper
next to the test character (the Report Abuse form covers the viewport the same
way, so it exercises the same ordering), and no SD-mode run since the change.

## Step 36: ground items rebuilt from RuneLite's plugin (2026-11-30)

The old ground items plugin drew the top item's name on its tile and nothing
else. It has been replaced by a port of RuneLite's own plugin, settings
included: every option in RuneLite's `GroundItemsConfig` exists here with the
same name, type, default, section and description, so the panel shows the same
Highlighted items / Hidden items / Lootbeam / Notifications / Highlight / Menu /
Misc sections RuneLite does.

Copied from RuneLite as-is (BSD-2-Clause headers kept, listed in
`THIRD_PARTY.md`): `GroundItemsConfig`, the seven `config` enums
(`DespawnTimerMode`, `HighlightTier`, `ItemHighlightMode`, `MenuHighlightMode`,
`OwnershipFilterMode`, `PriceDisplayMode`, `ValueCalculationMode`),
`ItemThreshold`, `ItemList`, `MenuEntryWithCount` and `util/WildcardMatcher`.
Ported onto RT4's API: `GroundItemsPlugin`, `GroundItemsOverlay`, `GroundItem`
and `Lootbeam`, keeping RuneLite's structure (the plugin owns the collected
items, the tier/hidden/highlight state and the menu edits; the overlay does the
drawing and the ALT-key boxes; `Lootbeam` owns the beam's life).

What RT4 cannot supply, and how the port fills the gap:

* no price feed - `gePrice` is 0 for every item, so the GE column never draws
  and value colours are high-alchemy based; HA is the cache's own `ObjType.cost`
  (the shop value), notes are priced by their `certlink`, coins (995) count as
  1 gp;
* `tradeable` comes from `ObjType.stockMarket`, `stackable` from
  `ObjType.stackable`;
* the 2009 protocol has no item ownership - every item is `OWNERSHIP_SELF`, so
  the ownership filter never hides a visible item, and RuneLite's drop
  notifications cannot tell your drops from anyone else's;
* no despawn timer - `OBJ_REVEAL` carries only id, amount and tile, and
  `ObjStack` keeps no timer, so the three timer modes stay configurable but draw
  nothing;
* no notification surface - the notification toggles only print to the console
  with `-D9lite.debugGroundItems=true` (`:shell:runShell -PdebugGroundItems=true`);
* no scene objects - the lootbeam is the same column drawn in 2D by the overlay,
  billboarded at the item's tile (`MODERN` wide, `LIGHT` narrow);
* session stats, `textSize` and `hideUnderValue`/`highlightTier` behave as in
  RuneLite, since they only need the item table.

Menu support needed two small additions outside the plugin: `Rt4MenuEntry` now
writes `setOption`/`setTarget` back into the live `MiniMenu` arrays (the menu is
drawn after `LiteHooks.menuChanged()`), and the bridge posts RuneLite's
`PostMenuSort` each cycle so the collapse/deprioritise work runs after the game
has built the menu. The ALT hotkey is polled per frame through `API.IsKeyPressed`
because the client keeps its keyboard to itself, and the press edge drives the
double-tap hide-all.

Also fixed: a full `:shell:compileJava` failed on the non-ASCII characters in
the vendored RuneLite sources when javac fell back to the platform charset
(US-ASCII under a C locale), and Lombok then silently produced no members for
the new files. `shell/build.gradle` now compiles with `options.encoding = 'UTF-8'`.

### Checked

In game (headless, local 2009scape world, Lumbridge):

* a dropped stack is labelled on its tile with amount and high-alchemy value -
  `Earth rune (4) (HA: 68 gp)` - and the tile box from `highlightTiles` is drawn
  around it (`phase19_ground_items.png`);
* the label follows the tile, not the camera: a debug print of the item's
  projected point and of the player's own fine coordinates put the player's
  point at canvas (268,196), which is where the game drew the player's feet,
  and the item's label sat on its own tile with the same projection;
* labels disappear when the stack despawns (`ItemDespawned` -> removal), and a
  stack that spawns while logged in (another player's or a rebuild's) is picked
  up without a relog.

Not verified: the ALT hidden-item boxes, the menu quantity/recolour/collapse and
the lootbeam were not photographed with an item in reach - they need a second
item next to the test character and a click through the mini-menu, which the
run did not get to. The GE price column is present but always empty, as above.

## Step 37: ground item labels anchored on the tile (2026-11-30)

The label was drawn from the projected tile centre outwards, so it ran off to
the right of the item: for a name like `Bronze dagger (HA: 10 gp)` the text
started on the tile and its middle sat 63 px to the right, and the ALT boxes
were laid out from the same wrong left edge.

RuneLite centres the label: `Perspective.getCanvasTextLocation` returns the
projected point with half the string's width taken off, and
`GroundItemsOverlay` draws from that point and builds its hit boxes from the
same edge (`textX - 2`, width `stringWidth + 4`). The overlay now does that, so
the text and its boxes are centred on the item's tile.

### Checked

In game (headless, local 2009scape world, Lumbridge, one bronze dagger dropped
and `highlightTiles` on): the label is centred over the tile quad, 3.5 px
between the text's centre and the quad's centre (`phase20_ground_item_label.png`),
against 63 px before the change. The label is still world-anchored: it moves
with the camera and stays on the tile.

Not verified: the ALT hidden/highlight boxes with a live item, and how the label
compares with the item's own 3D model - in this headless run dropped items drew
no visible model (the tile quad and the label were the only ground-item
graphics), so there was nothing to line the text up against except the tile.
Menus in the headless capture also leave a stale image of the last menu opened,
so clicking a ground item to confirm its tile could not be used as evidence.

## Step 38: ground item labels at the right height (2026-11-30)

The label was drawn several tiles under the item on any tile whose scene height
was not ~0. The height passed to the shell's projection is measured **up from
the tile surface** - 0 is the ground, which is how the client projects its own
overhead text (`setOverheadScreenCoordinateOffsets(..., entity.getModelHeight() + 15, ...)`)
and how `TileIndicatorsPlugin` draws its quads - and `ScriptRunner.projectToScreen`
turns it into a scene height itself (`heightAboveTile = getTileHeight(...) - projHeight`).
Ground items were passing `item.getTileHeight() + OFFSET_Z`, the **absolute**
terrain height, so the projection placed the text at `-OFFSET_Z` in scene terms
instead of on the tile: at the Lumbridge test tile (terrain `-238`) the label sat
218 units, about 80 px, below the ground.

Fixed, all inside the plugin:

* the label is drawn at the stack's own model height plus RuneLite's
  `OFFSET_Z`: `itemLayerHeight(plane, sceneX, sceneY) + OFFSET_Z`.
  `itemLayerHeight` reads the tile's `ObjStack` models (`-minY`, the value RT4
  itself uses for `getModelHeight()`), which is RuneLite's
  `ItemLayer.getHeight()`, and returns 0 until the client has drawn the stack;
* the tile highlight quad projects its corners at height 0 (the tile surface)
  instead of the terrain height;
* the lootbeam starts at height 0 and rises `height` units, instead of starting
  at the terrain height;
* the menu hit test in `findGroundItem` uses the same label height;
* `GroundItem.tileHeight` and `Lootbeam.tileHeight` are gone. They held the scene
  height that caused the bug, so nothing can pass it in again. `-PdebugGroundItems=true`
  now also prints each label's tile, terrain height, stack height, the tile
  surface's y and the label's y.

### Checked

Headless SD run against the local 2009scape world, `-PdebugGroundItems=true`,
label projection printed every frame:

* a dropped `Earth rune` at scene (49,54): terrain `-238`, stack model height 17,
  tile surface at canvas y 141, label at canvas y 127 - 14 px above the ground;
* a pre-existing `Iron dagger` at scene (64,69): terrain `-192`, stack height 11,
  surface y 40, label y 35 - 5 px above;
* both labels now sit just above their tile in the capture
  (`docs/screenshots/phase21_ground_item_label.png`).

The old expression at the rune's tile was `projHeight = -238 + 20`, which by the
same projection is 218 units below the surface (about 80 px at that distance):
the sink the user reported.

### Not verified

* Against the item's own 3D model. Dropped ground items do not draw their model
  in this headless SD run either (the same as the HD runs in step 37), so the
  text could only be measured against the tile surface. Needs the real GPU: drop
  an item and check the label clears it.
* The lootbeam's new base height was not photographed with a beam on screen
  (it needs an item on the highlighted list next to the player).

## Step 39: lootbeams as real scene models (2026-11-30)

RuneLite's lootbeam is not a drawn column: it spawns a `RuneLiteObject` with a
model (5809 for `LIGHT`, 43330 for `MODERN`) and an animation. This step gives
9Lite the same runtime hook, taken from RuneLite's
`runelite-client/.../grounditems/Lootbeam.java`.

### Added

* `LiteHooks.Listener.addSceneObjects()` (client), called from
  `ScriptRunner.renderGameScene` after `updateSceneSpotAnims()` and before the
  camera and draw, outside `minimapOnly`;
* `net.runelite.client.plugins.overlay.SceneObjectPainter` (shell), an interface
  a plugin implements to add models; `OverlayLayer.addSceneObjects()` calls it
  for every registered painter and drops a painter that throws;
* `Rt4EventBridge.addSceneObjects()` forwards the frame to the overlay layer;
* `GroundItemsPlugin` implements `SceneObjectPainter`;
* `GroundItemsOverlay.addSceneObjects()` reads model **5809** from
  `rt4.client.js5Archive7` once per style and colour, recolours 6371 to the
  beam colour (`JagexColor.rgbToHSL`), then each frame copies the model, turns
  it slowly, widens it for `MODERN`, and adds it with `SceneGraph.add` at the
  item stack's height. `SceneGraph.add` returns false when the tile is full;
  that is logged once.
* The old drawn 2D column is kept only as a fallback for a cache without the
  model (`beamModelMissing`). It is `drawFallbackLootbeams` now.

### Fixed on the way

* `Lootbeam` and `Lootbeam.Style` are now `public`. `GroundItemsConfig` returns
  `Lootbeam.Style`, and the config proxy is generated in `com.sun.proxy`, so a
  package-private enum threw `IllegalAccessError` on the game thread the moment
  a highlighted item spawned. That killed the client's game loop: the window
  froze on the last frame with no player, and nothing in the shell log said
  why. It is in the client's stderr, not stdout.

### Measured

`-PdebugGroundItems=true` against the local 2009scape world:

```
ground-items: lootbeam model 5809 loaded: 418 vertices, 392 triangles,
392 textured, max alpha 240, x -57..47, y 0, z -64..63
ground-items: beams 11: (8,96) (22,32) ... (64,69) ...
```

* Model 5809 **is** in the 2009scape cache.
* Every triangle is textured, and its alpha is almost fully transparent
  (240 of 255). Its colour recolor therefore has no visible effect, so the
  model's textures are dropped and its faces are painted with the beam colour,
  solid (alpha 0), before `createModel`.
* The model hangs below its origin (`minY` -457). Translating the geometry up
  (`model.translate(0, -getMinY(), 0)`) instead of lifting the placement matters:
  the scene's visibility test reads `entity.getMinY()`, so a beam placed with a
  negative `minY` was treated as buried.
* `SceneGraph.add` returns true for both the player's tile and distant spawns.

### Not verified

* **The beam was never seen on screen headless.** Neither HD nor SD (Mesa
  llvmpipe) draws the inserted models; ground item models have the same problem
  in this environment (step 38 and 37 already recorded that). The insertion is
  proven, the drawing is not, so the 2D column remains the fallback and the
  model path needs a check on the real GPU: drop an item on the highlighted
  list (or stand next to the `Iron dagger` spawn south-west of the Lumbridge
  crossroads) and check for a coloured column over the item.
* MODERN is not RuneLite's modern beam; it is the same stream wider and taller
  until a newer-format model reader exists. The stream's animation is applied
  (sequence 3101 through `SeqType.animateLocSoftware`), but whether it reads as
  RuneLite's flowing stream on a real GPU is part of the check above.

### What 2009scape's cache actually has (2026-11-30)

* Model **5809**, the id RuneLite uses, is a **hand torch** in the 2009 cache, not
  the light stream. Rendering it gives a grey pole with a golden cup and a
  flame, which is what the first model builds drew.
* 9Lite now asks the cache for what the game itself uses: loc **11079** (the
  Enakhra light-stream object) carries model **10941** — 547 vertices, 500
  triangles, untextured, bounds 204 x 451 x 190, i.e. a column about 1.6 tiles
  wide and 3.5 tall. That is the model the beam draws.
* The stream's look comes from its animation, not from spinning it (RuneLite
  sets `ENAKH_LIGHT_STREAMING` and nothing else). `SeqType.animateLocSoftware`
  poses the model per frame with sequence 3101, so the beam is animated the same
  way instead of being rotated by hand.

### Insertion: the draw only picks up single-tile scenery

* `SceneGraph.add` with a radius of 64 spans **four** tiles. In `drawTile` a
  scenery whose covered tiles include one that is still marked visible is
  skipped for that pass, and with a 2x2 footprint every pass saw another covered
  tile still visible, so the model was never buffered. Players pass a radius of
  60, which stays on one tile. The beams now use 60 as well, and from then on
  `selected.entity.render` is reached for them every frame (verified with a
  temporary print in `SceneGraph`, since removed).
* Model space has Y growing downwards: the stream's `minY` of -457 is already
  457 units *above* its origin. An earlier `translate(0, -getMinY(), 0)` pushed
  the beam into the ground, which is why nothing showed.

### Verified in game (2026-11-30)

A logged-in session on Lumbridge with `highlightedItems` set to a wildcard (only
for the test) and `-PdebugGroundItems=true` exercised the whole ground item path:
13 items were collected, a nearby item's label was projected and drawn, tile
highlight quads appeared under items, and the 2D lootbeam fallback drew
(`ground-items: lootbeam MODERN tile=(73,94) ... top=120`). The wildcard was
restored to `Iron dagger` afterwards. The model beam was not judged in that run.

### Probes run (2026-11-30)

* The beam model, an opaque box built in code and a copy of the player were
  inserted beside the player and tracked through `SceneGraph.drawTile` with
  temporary prints. The box and the player copy disappear when the probes are
  switched off, so inserted models do reach the scene and are drawn; the beams
  appear as a column at the tile they are placed on. Exact positioning, colour
  and scale could not be judged reliably on llvmpipe (the same column renders
  edge-on and washes out over bright terrain), so the model path stays behind
  `-D9lite.lootbeamModel=true` and the drawn 2D column stays the default until
  it has been looked at on a real GPU.
* The OSRS cache does hold model 5809 (4378 bytes) and 43330 (8836 bytes), read
  with `tools/rip_model.py`. Both are type 2 containers (23 bytes of extra face
  data, `ff fe` trailer); `RawModel(byte[])` here decodes type 1 and the old
  18-byte format only, so those bytes cannot be loaded without a type-2 decoder.
  2009scape's own 5809 is a hand torch, not this asset, so nothing needs to be
  ripped: the cache's own light-stream model (10941) is the one drawn.

## Step 40: the window title carries the player's name (2026-11-30)

Requested: the window should read `9Lite - Nicholas` once logged in instead of
just `9Lite`.

### What was already there

The vendored `ClientUI` is RuneLite's own code and does the work itself: its
`GameStateChanged` handler appends `" - " + name` when
`RuneLiteConfig.usernameInTitle()` is on (default true), taking the name from
`Client.getLocalPlayer().getName()` and falling back to
`Client.getLauncherDisplayName()`. Both adapter methods returned null, so the
title stayed plain.

### What changed

* `rt4/Rt4ClientAdapter`:
  * `getLocalPlayer()` returns a `java.lang.reflect.Proxy` for
    `net.runelite.api.Player` whose `getName()` is the player's name; every other
    method answers its return type's default. The title only asks for the name,
    and a full entity adapter belongs with the entity data, not here.
  * `getLauncherDisplayName()` returns the same name, so the title set at
    startup carries it too.
  * `localPlayerName()` reads `Player.usernameInput` (title-cased), falling back
    to `PlayerList.self.username`. Reading `self.username` first was wrong: it
    arrives with the appearance packet, so after logging out and back in as a
    different account the title kept the old name.
* `rt4/Rt4ClientThread` (new) implements `ClientThread` the way RuneLite's does:
  `invokeLater` queues the supplier, the game tick runs it, and a supplier that
  returns `false` is run again on the next tick. The old inline anonymous class
  ran it once and dropped it, which is the other half of the stale-name bug.
  `Rt4EventBridge.gameTick()` drains the queue before posting `GameTick`, and
  `LiteUI` binds the instance. Nothing else in the shell uses `invokeLater` or
  `invoke`.

### Checked

Built (`:client:compileJava`, `:shell:compileJava`), then a headless run against
the local server, reading the window name from the X server with
`xdotool getwindowname` (Xvfb has no window manager, so the title bar is not
painted into screenshots):

* before login: `9Lite`
* after logging in as `Beamtest1`: `9Lite - Beamtest1`
* after logging out: `9Lite - Beamtest1` (upstream `ClientUI` only re-titles on
  `LOGGED_IN`, so the last name stays on the login screen; that is RuneLite's
  behaviour, not a 9Lite change)
* after logging in as `titlecheck1`: `9Lite - Titlecheck1` — the case that kept
  the previous name before this step

The client logged no exceptions and stayed playable (tutorial, clicks, menus)
throughout.

### Found on the way

The client dials `192.168.0.16:43595` from `client/config.json`, but this machine
is now `192.168.0.199`, and a failed connection surfaces in game as
"Login limit exceeded, too many connections from your address". That message is
the client's, not the server's, so it is worth checking the address before
hunting for a server-side limit. A troubleshooting note is in `RUNNING.md`.

### Not verified

* The `usernameInTitle` toggle in the config panel was not clicked; only the
  default (on) path was run.
* The title as a real desktop window manager paints it — headless has no title
  bar, so the check was the X window name property.

### Next

The lootbeam model path still needs a look on a real GPU (step 39); after that it
can become the default and the 2D fallback's duplicated colour logic can go.

## Step 41: NPC indicators (2026-11-30)

Next on `PLUGINS.md`'s order after ground items and tile indicators: "player
indicators and NPC tagging — same layer, more entity data". NPC tagging is the
half that the bridged data already supports (`NpcList`, `NpcType`), so it went
first.

### What it does

RuneLite's `npchighlight` behaviour, for what this client can draw:

* a name list from the config, comma separated, each entry matched without case
  and with `*` as a wildcard (RuneLite's list matching; only the first star is
  honoured, like the reference),
* a tinted tile under every match: fill from `fillColor`, border from
  `npcColor` at `borderWidth`,
* the NPC's name above it in `npcColor` when `drawNames` is on.

The tile is the four corners of the NPC's own tile projected with the client's
projection, so it follows terrain and perspective; the name is projected from
the NPC's fine position at `NAME_HEIGHT` above the ground.

Not offered, because nothing here draws them yet: RuneLite's model hull and
outline (they come from the GPU plugin's model hooks), minimap names, the
right-click menu highlight, respawn timers and the pet filter.

### Two things that had to be found by looking

* **Height sign.** `ScriptRunner.projectToScreen` subtracts the height it is
  given from the tile's own height (`heightAboveTile = getTileHeight - projHeight`),
  so a *positive* value is what lifts a point above the ground. Passing the
  tile's height plus an offset (the shape the ground item labels use) put the
  names a long way off screen; passing `-90` put them at the NPCs' feet; `140`
  puts them just above the head, which is where RuneLite draws them.
* **Wildcards.** The first test used `*`, which highlighted every NPC in the
  room — three tiles and three names in the guide's house. A second run with
  `Skippy` highlighted only Skippy, which is the normal path.

### Checked

Built (`:client:compileJava`, `:shell:compileJava`) and ran headless against the
local server on Tutorial Island (a character in the guide's house, where three
NPCs stand on open floor):

* `npcToHighlight = *`: cyan tile under all three NPCs, names ("RuneScape guide",
  "Skippy", "Quest guide") in cyan just above each head —
  `docs/screenshots/phase41_npc_indicators_all.png`.
* `npcToHighlight = Skippy`: only Skippy highlighted, the other two untouched
  (`docs/screenshots/phase41_npc_indicators_one.png`).
* No exception in the client log; the game stayed interactive throughout.

### Not verified

* NPCs on other planes and at the edge of the scene: the loop reads every slot of
  `NpcList.npcs` and relies on the projection rejecting points outside the loaded
  scene, which was not exercised.
* Names on tall NPCs (dragons, giants): the name height is one constant, so it is
  a head-height guess, not the model's top.
* The settings panel for the new group was not clicked; values were written to
  `9lite-config.json` for the test and removed afterwards.

### Next

Player indicators are the other half of that order item and need player spawn
and despawn events, which `PLUGINS.md` still lists as missing. The lootbeam
model path still wants a look on a real GPU (step 39).

## Step 42: the Ground Items options open, and every setting sticks (2026-11-30)

Reported: "Ground Items plugin doesn't have any options that I can open", with
the request that highlighting be settable by value as well as by a manual list
of item names.

### Why the panel was empty

`LiteConfigPanel` built an int option's spinner with bounds of +/\-100000 unless
the item carries `@Range`. `GroundItemsConfig` has `highValuePrice()` at
1,000,000 and `insaneValuePrice()` at 10,000,000, so:

    new SpinnerNumberModel(1000000, -100000, 100000, 1)
    -> IllegalArgumentException: (minimum <= value <= maximum) is false

threw while the panel was being constructed. The exception escaped
`openSettings` on the event thread, leaving the settings card with only its
"< Back" link: the plugin looked like it had no options at all. Any plugin whose
int default sat outside that window failed the same way.

### Fixed

* **Spinner bounds.** RuneLite's own defaults (0 to `Integer.MAX_VALUE`, with
  `@Range` still winning), and a stored value outside the range is pulled into
  it before the model is built, which is what RuneLite's `createIntSpinner`
  does. `GraphicsConfig.fpsLimit` gained `@Range(min = -1, max = 1000)` because
  -1 means "uncapped" there and must stay selectable.
* **Enums were written under the wrong name.** `toStored` used
  `String.valueOf(value)` (the enum's `toString()`, its display text) while
  `convert` read values with `Enum.valueOf`, which needs the constant name. So
  `PriceDisplayMode.BOTH` was saved as `"Both"` and read back as the default:
  picking "High Alchemy" silently reverted, and the Configuration panel dropped
  rows whose stored value would not parse. Enums now save `name()`; `convert`
  still accepts the old display text, so existing config files keep their
  settings instead of being reset.
* **Setters were ignored.** `GroundItemsConfig` declares `setHighlightedItem`
  and `setHiddenItems` beside the getters, which is how RuneLite lets the plugin
  rewrite its own lists; the proxy dropped the argument. It now stores it, so
  ALT-right-click "Hide" on a ground item edits the hidden list.
* **Bad stored values** (an enum constant that has gone) log once and fall back
  to the interface default rather than failing the caller.

### Panel layout

* Sections and loose items are ordered together by position, as RuneLite's
  `ConfigPanel` does with its `topLevelPanels` tree map, so `Item lists`
  (position 0) comes first. Sections used to be appended after every loose item,
  which buried the two lists at the bottom of their own panel.
* The settings card inside the plugin list is an unwrapped panel: a second
  scroll pane clipped the options at the sidebar width.
* Integer spinners get an editor width (RuneLite sets 6 columns for the same
  reason); a spinner sized by `Integer.MAX_VALUE` otherwise took the whole row
  and squeezed the option's name to nothing. Spinners and dropdowns sit under
  their label, text items in a wrapping text area below theirs.
* Text items now save as you type (400 ms debounce), on focus loss and when the
  card is hidden. The old single-line field saved only on Enter, and "< Back" is
  a label that takes no focus, so a typed list could be lost.
* The whole plugin row opens its settings, not only the name and the arrow; the
  section arrow uses a font that has the glyph (`\u25be` was drawing as `?`);
  combo boxes have a dark renderer (they were white text on a light box) and a
  tooltip with the full value; keybind buttons are readable.

### Checked

* A probe of `LiteConfigPanel` at the real 230 px sidebar width (run through
  `tools/vx`, not committed): all 35 `@ConfigItem` rows in the right order with
  `Item lists` first, no name squeezed to nothing and none truncated, a bad stored
  enum falls back to OFF, `priceDisplayMode` survives a reload as `HA`, a legacy
  `"Keep window size"` still loads, and `setHighlightedItem` round-trips through
  `getHighlightItems`.
* A probe of `LitePluginListPanel`: a click on the Ground Items row opens the
  settings card with both lists and every option.
* In the live client (headless Xvfb, login screen): Plugins -> Ground Items
  shows the full option set (`docs/screenshots/phase42_ground_items_lists.png`,
  `..._options.png`); typing `, Rune scimitar` into Highlighted items, choosing
  "High Alchemy" and setting Low value price to 2500 all landed in
  `9lite-config.json` (`"priceDisplayMode": "HA"`, `"lowValuePrice": "2500"`),
  and the dropdown still read "High Alchemy" after a restart.
* `client/9lite-config.json` was restored to its previous contents afterwards
  (highlightedItems `Iron dagger`, no test keys).

### Not verified

* The highlight itself was not re-run in game this session (the run stopped at
  the login screen): value tiers are the same code path verified in step 36, and
  this step only changes what the panel reads and writes.
* A real-GPU look at the panel's fonts and spacing; the headless screenshots are
  the reference for now.
* Two of nine client launches this session died in JOGL's
  `glXQueryDrawable` (see `RUNNING.md`); relaunching worked each time.

### Next

Player indicators still need player spawn/despawn events. The lootbeam model
path still wants a real GPU (step 39).

## Step 43: ground items move with the map, and stale ones are culled (2026-11-30)

### What was wrong

A beer dropped in Lumbridge kept its label in Varrock. The label was not the item:
the model was gone, only the plugin's floating name stayed, over whatever now
occupied the same square.

The cause is in the client's own region loader. Every ground item is stored at a
position relative to the loaded map region, and `LoginManager.loadRegion` moves
all of them by the new region's origin delta (`SceneGraph.objStacks[x][y] =
old[x + delta][y + delta]`) and drops the ones that fall outside the scene. It
does that without posting a spawn or despawn event for any of them, so the
plugin's copies stayed where they were: the same scene square, a different place
in the world. The 20-tile filter and the projection still accepted them, because
the coordinate itself was in range - it just meant somewhere else.

### Fix

* `GroundItemsPlugin.syncScene()` compares `Camera.originX`/`originY` with the
  origin the collected items were keyed against. When it moves, every collected
  item moves by minus that delta, items that leave the 104x104 scene are dropped,
  and the lootbeams are rebuilt for the new tiles. It runs at the start of
  `onItemSpawned`, `onItemDespawned`, `paint` and `addSceneObjects`, so a packet
  that arrives after the load is placed on the new origin.
* `GroundItemsPlugin.cullMissingGroundItems()` then drops any entry whose tile no
  longer carries that item id in `SceneGraph.objStacks` - the client's own view of
  what is on the ground. This is what culls an item the player cannot see or pick
  up: a chunk that unloads is cleared without a despawn, and its labels go with
  it, as do the lootbeams on those tiles.

### Checked

* A headless probe of the plugin's private methods (not committed, run against
  the staged appimage runtime): two items with matching client stacks survive a
  cull; moving the scene origin east by 8 shifts the item from (10,10) to
  (2,10), drops the one that leaves the scene, keeps the shifted item while its
  stack is there, and removes it once the client's stack is cleared along with
  its lootbeam. All six checks pass.
* `:client:compileJava` and `:shell:compileJava` build.

### Not verified

* Not re-run in game this session: the run needs an account standing next to a
  ground item and a walk across a region border, which the probe stands in for.
  The one thing a live run would add is the on-screen look of a label over a
  shifted item; the coordinates it draws from are the ones the probe checks.

### Next

Player indicators still need player spawn/despawn events. The lootbeam model path
still wants a real GPU (step 39).
## Step 44: the lootbeam is RuneLite's real model, not a lookalike (2026-11-30)

### What RuneLite actually does

`Lootbeam.java` does not draw a beam and it has no particle system of its own.
It spawns a `RuneLiteObject`, sets its model, recolours it, and starts an
animation:

* LIGHT: model **5809**, `setRecolor(6371, JagexColor.rgbToHSL(colour))`,
  animation **`ENAKH_LIGHT_STREAMING` = 3101**.
* MODERN: model **43330**, `setRecolor(26432, …)`, `setRecolor(26584, blob)`,
  animation **`FX_BEAM_IDLE` = 9260**.

So the answer to the question that started this step is: it is **one model that
colours itself**, not four models. The colours are pixel colours the plugin
maps onto one source face colour; the diamonds and wisps in a RuneLite
screenshot are the model's own translucent faces, opened up by the animation.

### What was wrong before

Step 39 had established (from the cache alone) that "5809 in this cache is a
hand torch" and built the beam out of model 10941 - a bigger, different light
model - with every face forced opaque (`triangleAlpha[i] = 0`). That is why the
beam was a plain column with no stream and no sparkles, and why the model path
had to be hidden behind `-D9lite.lootbeamModel=true`.

### Ripped and compared

Both caches were parsed with a Python port of RuneLite's `ModelLoader`
(`decodeType1`/`decodeType2`), reading the JS5 sectors directly:

* `2009scape-master/Server/data/cache` - model 5809 is type 2, **418 vertices,
  392 triangles**, all faces colour **6371**, alpha faces present, and every
  face mapped to texture **111**.
* `~/.runelite/jagexcache/oldschool/LIVE` (the cache RuneLite itself loads) -
  model 5809 is **the same asset**: identical vertex coordinates, identical
  bone and vertex-group bytes, identical alpha values, same 418/392 counts. Its
  faces carry no texture.

Nothing needs bundling: the 2009 cache's copy can be loaded as-is; the single
difference is the texture override, which is dropped.

* Model 43330 exists only in the OSRS cache. It is a type-3 model with animaya
  data, which this client has no way to animate, so MODERN keeps the LIGHT
  stream scaled with `copy.resize(128, 168, 128)` instead of shipping a static
  OSRS asset that would not move.

### Changed

* `GroundItemsOverlay.LIGHT_MODEL_ID` is **5809** again.
* `beamModel()` recolours 6371 to the beam colour exactly as RuneLite does,
  clears `triangleTextures`/`triangleTextureIndex`, and **leaves
  `triangleAlpha` untouched**: those translucent faces are the stream and the
  sparkles, and the animation is what moves them.
* The scene-model path is the default. The 2D column is only reached when the
  cache has no model 5809 (`beamModelMissing`); the two `9lite.lootbeamModel`
  property gates are gone.
* `animate()` poses the model with sequence 3101 every frame
  (`SeqType.animateLocSoftware`), so the beam is animated, not a still.
* Debug instrumentation behind `-D9lite.debugGroundItems` now prints each spawn
  and each beam's tile, height and colour.

### Checked

* `:client:compileJava`, `:shell:compileJava`: BUILD SUCCESSFUL.
* Live headless session against the local server (Lumbridge, `beambot1`):
  `ground-items: lootbeam model 5809 loaded: 418 vertices, 392 triangles,
  0 textured, max alpha 240` and per-tile lines such as
  `ground-items: beam at tile (64,69) plane 0 z -160 colour ffaa00ff added
  true` - the model is recoloured, carries its alpha, and is accepted by the
  scene at the item's tile.

### Not verified

* How the beam **looks on screen**. Xvfb runs on llvmpipe software GL, and no
  beam or ground-item label was visible in any captured frame this session,
  including a beam logged at the player's own tile. That is the same limitation
  step 39 recorded; the model is definitely in the scene graph, but its pixels
  cannot be judged here. **Needs a check on the real GPU**: drop a bronze
  dagger, pick it up, and look at the column - it should be a tall translucent
  stream with sparkles drifting through it, in the item's tier colour.
* Whether the 2009 animation's alpha keyframes (if any) suit this model; the
  sequence is the one RuneLite uses, but only the moving render would show it.

### Next

A real-GPU look at the beam, then the remaining Ground Items gaps (price feed
for real tiers, despawn timers).
## Step 45: player and loc spawn/despawn events on the bridge (2026-11-30)

### What was added

Stage 1's first two items: the event bridge now announces players and game
objects, the last two entity events `PLUGINS.md` listed as missing.

* `LiteHooks.Listener` gained `playerSpawned(int)`, `playerDespawned(int)` and
  `locChanged(level, x, y, layer, locId, shape, orientation)`.
* **Players.** `Protocol.readPlayerInfoPacket` records every slot it creates and
  posts the spawn events at the end of the pass, after the extended-info read has
  decoded names and appearance, so a plugin never sees a nameless player.
  Despawns fire just before the client clears the slot. `Rt4Players` wraps a
  player in RuneLite's `Player` with a dynamic proxy - name, world/local
  position, animation and orientation are real, everything else defaults, the
  same approach the local-player proxy in `Rt4ClientAdapter` already used.
* **Locs.** `SceneGraph.addLocModel` is the single choke point for server-driven
  loc changes (a removal arrives as the same call with a negative id), so the
  hook sits at its top, before the change is applied. `Rt4GameObjects` wraps the
  loc in `GameObject` (id, tile, scene min/max, orientation, hash; model and
  hull are null).

`Rt4EventBridge` keeps the loc it last reported per (plane, tile, layer) so the
client's repeated re-adds while a model streams in, and the revert of a
temporary change, do not reach plugins twice. When the bridge has not seen a
tile before it reads the loc the scene still holds there - the hook runs before
the change - so a door that nobody has watched yet still gets its despawn.

The loc map is cleared when the scene origin moves or the game state changes,
because scene coordinates then mean different world tiles.

### Checked (live, headless, local server)

* Client launched with `-PdebugEvents=true` (a new `9lite.debugEvents` Gradle
  property, wired like the other debug flags so it survives the `tools/vx`
  environment).
* **Players:** seven spawns with real names on login
  (`events: player spawned Cavaleiro888 #143`, ... `Krb 16149 #149`) and
  matching despawns as players left the scene (`events: player despawned
  Nyc Ramme147 #147`), plus another pair on a second run.
* **Objects:** a tree turning into a stump at one tile
  (`events: object despawned 1356 at 76,47 layer 2` then
  `events: object spawned 1281 at 76,47 layer 2 shape 10`), and a door opening
  (`events: object despawned 36846 at 54,51 layer 0` then
  `events: object spawned 36848 at 54,52 layer 0 shape 0` - the second tile of
  the door was empty before, so it has no despawn).
* `:client:compileJava` and `:shell:compileJava` build.

### Not covered on purpose

* **Map-load locs.** Everything a region's map data places when the scene loads
  is still silent: it would mean thousands of events on every region crossing
  with no consumer yet. A plugin that needs them can walk `SceneGraph.tiles`;
  adding the announcements later is a loop in `readLocs`.
* **Loc animation.** `LOC_ANIM` only changes a loc's sequence, not its id, so it
  is not a spawn or despawn.
* The crash at startup under Xvfb (`SIGSEGV` in native code, from the audio line
  failing in the container) happened twice before a launch that ran; it is the
  known intermittent failure, not a regression - the same build ran after it.

### Next

Stage 1 item 3: the bundled item price table, then Stage 2 (player indicators,
loot logger, tile indicator fill).
## Step 46: real prices in the jar, and a correct alchemy value (2026-11-30)

### What was wrong

Ground items wrote the item's *shop* value into the high-alchemy slot and 0 into
the GE slot. 2009scape derives high alchemy from the shop value (60%, rounded)
and never shows the shop value itself, so every tier and every "hide under
value" was about 1.67x too generous, and labels showed a price no player would
recognize.

### Where a price can come from without phoning home

The local 2009scape server keeps a real market: `Server/data/eco/grandexchange.db`
is a SQLite database whose `price_index` table holds what its Grand Exchange
trades each item for - 7323 items on this machine. That is the only local source
of market prices (RuneLite's prices live on RuneLite's servers, which this client
must not contact).

### Added

* `tools/gen_prices.py` - reads that database read-only and writes
  `shell/src/main/resources/net/runelite/client/item/prices.json`
  (`{"source", "generated", "prices": {"id": price}}`, 78 KB). It takes `--db`
  and `--out`, so a different economy snapshot can be baked in. The output path
  is **git ignored**: the table is generated on demand, never shipped in the
  tree. One command bakes it in, from `rt4-client-master/`:

  ```sh
  python3 tools/gen_prices.py && ./gradlew :shell:processResources
  ```
* `net.runelite.client.item.ItemPrices` - loads the table from the jar once,
  answers `price(id)` and 0 for anything unknown. No table in the jar means an
  empty map, no error, and the client keeps working.
* `GroundItemsPlugin.highAlchemyValue()` - 60% of the shop value, rounded half
  up, the same rule as 2009scape's `ItemDefinition.getAlchemyValue(true)`. The
  GE slot now carries the table's market price, and the label, tiers and
  "hide under value" all read real numbers with RuneLite's own default
  thresholds (20k / 100k / 1M / 10M), which make sense again.

### Checked

* `python3 tools/gen_prices.py` - "wrote 7323 prices", 77,843 bytes; the
  generated path then reports as ignored by `.gitignore` and
  `git status` stays clean.
* Loader probe (classpath: shell classes + `shell/build/resources/main`): table
  size 7323, source `grandexchange.db`, and six spot checks match the database
  exactly - item 995 (coins) 1, 1205 (bronze dagger) 6, 2 3, 1356 312, 1511 2,
  2572 10575.
* Fallback probe with the resource off the classpath: table size 0, every price
  0, no exception.
* Alchemy probe (reflection on `highAlchemyValue`): shop 1000 -> 600, 7 -> 4,
  5 -> 3, 0 -> 0, 1 -> 1, null -> 0 - the server's rounding, not truncation.
* `:shell:compileJava` and `:shell:processResources` build.

### Not verified

* The in-game label text: ground-item labels have not been visible in any
  headless frame this session (step 44 recorded the same), so the "(6 gp)"
  suffix and the tier colours are unconfirmed on screen. The numbers feeding
  them are the ones the probes check.

### Licensing note

The table is numbers from the AGPL-3.0 2009scape tree. It is generated data, not
copied source, and it is **not in the repository**: the path is in `.gitignore`,
the generator and the loader are 9Lite code, and a build with no table prices by
high alchemy alone. What is committed is the ability to make the table, not the
table. See `docs/THIRD_PARTY.md` and the optional step in `docs/RUNNING.md`.

### Next

Stage 2: player indicators (the events are in place since step 45), then the
loot logger (which now has real prices), then the tile indicator fill.
## Step 47: one place for alchemy values and prices (2026-11-30)

### Why

Step 46 left the 60% alchemy rule as a private method inside the ground items
plugin and the certificate (noted item) lookup inline in `buildGroundItem`. The
loot logger needs both, and two copies of a rule that is about money is how
labels and prices drift apart.

### Changed

`net.runelite.client.item.ItemPrices` now owns all of it:

* `canonicalItemId(id)` - a noted item counts as the item it notes
  (`certtemplate`/`certlink`), and everything else resolves through it.
* `highAlchemy(id)` - 60% of the shop value, rounded half up, on the canonical
  id: 2009scape's own rule.
* `price(id)` - the bundled table's market price for the canonical id, or 0.
* `itemType(id)` - private: reads the client's own cache table first (the table
  `ObjTypeList.get` fills), and only falls back to loading from the archive when
  the entry is not cached. That keeps the helper usable without touching the
  archive during startup.

`GroundItemsPlugin` lost `highAlchemyValue(ObjType)` and its inline certificate
lookup; it now calls `ItemPrices.canonicalItemId/highAlchemy/price`.

### Checked (probe against the built classes, types injected into `ObjTypeList.types`)

* Shop 1000 -> 600, 7 -> 4, 1 -> 1, coins (shop 1) -> 1.
* A noted item (1004 -> 1003, shop 5000) resolves to 1003 and alchemises for
  3000; `canonicalItemId(1004)` answers 1003.
* An id with no definition: canonical unchanged, alchemy 0, price 0 - no
  exception.
* No table: market 995 -> 0 and `value(1000)` -> 600 (alchemy fallback).
* With the table baked in: market 1205 -> 6 and `value(1205)` -> 6.
* `:client:compileJava` and `:shell:compileJava` build.

The generated table was deleted after the probe, so the tree is clean again.

### Next

Stage 2: player indicators, then the loot logger (which now has the shared
price helper to call), then the tile indicator fill.
## Step 48: the price helper, read back with fresh eyes (2026-11-30)

A review of step 46/47's code, not new behaviour.

### Removed (dead API)

`ItemPrices.size()`, `source()` and `value(id)` had no caller in the client -
only the throwaway probes used them - so they are gone, along with the parsed
`source` field and the `generated` table field. The generator still writes both
keys; Gson ignores what the loader does not declare.

### Simplified

* The lazy load is a static holder (`Table.MARKET = load()`) instead of a
  `volatile` field with double-checked locking, the same one-load-on-first-use
  behaviour in a third of the lines.
* `canonicalItemId` and `highAlchemy` both go through one private `itemType`
  helper; the ratio is a named constant, not a literal in an expression.
* `GroundItemsPlugin.buildGroundItem` lost a now-unused `ObjType real` local and
  a stale five-line comment; the coins override block is gone too - coins are
  shop value 1, so the helper already answers 1 for both slots (and the table
  carries 995 -> 1 when it is baked in).

### Failure paths, tested one run each

* **No table**: every price 0, alchemy works, no error.
* **Mixed table** (`{"1205":7,"1000":null,"1001":-5,"bad":3}`): 1205 -> 7;
  the null and the negative are treated as unknown (0) instead of unboxing a
  null or reporting a negative price; the non-numeric id is skipped; the rest
  loads. This was a real crash before - `price()` unboxed a `null` value.
* **Truncated JSON**: caught, one line on stderr
  (`9lite: bundled item prices ignored: ... EOFException`), prices 0.
* **No `prices` key** (`{"source":"x"}`): empty table, silently.
* **JSON array** (`[]`): caught with the same message, prices 0.
* **Negative item id**: canonical unchanged, alchemy 0, price 0.
* With the real generated table: 1205 -> 6, noted 1004 -> canonical 1000 ->
  alchemy 600.
* `:client:compileJava` and `:shell:compileJava` build; the generated table was
  deleted again afterwards.

### Left alone

* Coins are not special-cased any more, but `GroundItemsPlugin.COINS` stays
  (the overlay uses it to print coin quantities). That was checked, not
  assumed: a temporary print next to `ObjTypeList.init` printed
  `name=Coins cost=1 stackable=1` from the live cache, so `highAlchemy(995)` is
  `round(1 * 0.6)` = 1 and the bundled table has 995 -> 1; the old override was
  redundant. The temporary line was removed again.
* `canonicalItemId` still trusts `certlink` for a noted item, the same field the
  plugin used before the helper existed - unchanged behaviour, not re-derived.

### Ground items: default hidden list

The hidden-items default (the value a fresh config starts with, and the
placeholder RuneLite's config panel shows) is now just `Vial`; it used to hide
`Ashes, Coins, Bones, Bucket, Jug, Seaweed` as well. Saved configs keep their
own value, so `client/9lite-config.json` was updated to match. Only the default
changed - users can still add any items they want.
## Step 49: player indicators (Stage 2, item 4) (2026-11-30)

`plugins/playerindicators` is the requested set's item 11, built on Stage 1's
player events, the overlay layer and `LiteProjection`, and shaped like the NPC
indicators:

* **Name list with wildcards** (`playersToHighlight`, default empty). A `*`
  matches any run of characters, the same rule as RuneLite's tag lists.
* **Tinted tile** (`highlightTile`, default off): filled and outlined at
  `borderWidth`, in the configured highlight and fill colours.
* **Name above the head** (`drawNames`, default on): the player's name, centred
  on their tile at 160 units up, in the highlight colour.

### Where the players come from

The plugin subscribes to `PlayerSpawned`/`PlayerDespawned` and keeps a set of
the names the client has announced as present; `PlayerDespawned` removes one.
`startUp` seeds the set from `PlayerList.players`, so enabling the plugin (or
changing its settings, which re-runs `startUp`) picks up everybody already
standing there instead of waiting for them to walk into the scene. The paint
loop then walks the live array every frame for positions, which is what keeps
the marker glued to a moving player, and uses the set to skip slots the client
never announced.

### Shared pieces, not copies

The wildcard matching that the NPC plugin owned privately is now
`plugins/lite/NameList` (`parse`, `matchesAny`, `matches`), used by both; and
the tile quad plus its fill and border moved to
`OverlayGraphics.drawTile`/`projectTileQuad`, also used by both. The NPC
indicator draws exactly what it drew before, with the same fill-then-border
order.

The plugin's row in the plugin list gets its own drawn icon
(`LiteIcons.playerIndicators`, a silhouette on a red marker tile) instead of
falling back to the generic one.

### Tested

* `./gradlew :shell:compileJava` builds.
* **Not verified at build time.** (Seen drawing in step 50.) Four launch/login attempts against the local server
  today failed before gameplay: three died with the known `SIGSEGV at pc=0` on
  the title screen, and the fourth reached the login form but the server kept
  answering `Login limit exceeded - too many connections from your address`,
  which survived a server restart because the earlier crashed clients left
  sockets behind. So the plugin has been compiled, not seen drawing.
* Part of the same failure: the settings that were set up for the test
  (`playersToHighlight: *`, `highlightTile: true`, plugin enabled) were removed
  from `client/9lite-config.json` again, so that file is back to its saved
  state with only the ground items plugin on.

### What to check on the next run

1. Enable **Player Indicators** in the plugin list and put a name in *Players to
   highlight* (`*` matches everyone).
2. A highlighted player should get a red fill on the tile they stand on and
   their name above their head; walking around should keep both attached.
3. If nothing draws, check the console for `Overlay PlayerIndicatorsPlugin
   stopped drawing: ...` - the overlay layer drops a painter that throws.

### Next

Stage 2, item 5: the loot logger, which now has everything it needs (item
spawns since Stage 0, and `ItemPrices` from step 47).

## Step 50: player indicators seen drawing (2026-11-30)

Step 49 built the plugin but never saw it paint. This step logged in twice and
looked at what it draws. Nothing in the plugin changed.

### Setup

* The shipped server (`192.168.0.16`) answered every attempt with
  `Login limit exceeded - too many connections from your address`: that server
  counts new accounts per source address per day
  (`Server/src/main/core/net/packet/in/Login.kt`, `checkAccountLimit`), the
  count lives in its `daily-accounts` store, and it is saved with the rest of
  the store on shutdown, so a retry does not clear it. The local 2009scape
  server was started instead and `client/config.json` was pointed at
  `127.0.0.1` for the duration; it is back at `192.168.0.16`, byte for byte.
* Two clients were logged in: one on Xvfb `:99` through `tools/vx`, one on a
  second Xvfb `:100` on the same container, so the walking player could be
  driven while the watching client stayed visible. Accounts `Indicators`,
  `Secondtest` and `Thirdtest` (any password, `use_auth = false`), all spawned
  on Tutorial Island's first room.
* `client/9lite-config.json` had the plugin enabled with
  `playersToHighlight: "*"`, `highlightTile: true`, `drawNames: true`, and the
  default colours (red border, `#FF0000` at alpha 20 fill). The file has been
  put back to its saved state (ground items only, `Vial` hidden, iron dagger
  highlighted).

### Seen

| Check | Result | Screenshot |
|---|---|---|
| Tile and name on another player | Red 2 px tile outline and a red `Secondtest` centred above the head, on a player standing on the carpet | `playerindicators_name_tile.png` |
| Same from the other client | Each client marked the other: `Thirdtest`'s client drew `Indicators` red, and its console logged `events: player spawned Indicators #69` | `playerindicators_other_client.png` |
| Follows a walking player | The player walked left; in successive frames the outline and the name moved with them, from the carpet edge to the wood floor | `playerindicators_follow_1.png`, `playerindicators_follow_2.png` |
| Only players | One client alone in the room with the list set to `*`: the RuneScape guide and Skippy, identified by their hover menus, had no name and no tile - zero red pixels in the whole 3D view. With a second player logged in, only that player was marked and both NPCs stayed unmarked | `playerindicators_npcs_unmarked.png`, `playerindicators_player_vs_npcs.png` |
| Gone when they leave | After the other player walked out of the room the marker disappeared, and came back when they returned | - |
| Fill is really drawn | Sampled the same carpet tile inside and outside the outline: `(41,53,78)` outside, `(56,48,71)` inside. Red at 20/255 over `(41,53,78)` is `(58,49,72)`; the lighter carpet diamond went `(67,88,129)` to `(80,81,118)`, predicted `(82,81,119)` | `playerindicators_tile_closeup.png` |

### NPCs are not players

The list matches players only, by construction and by test:

* `PlayerSpawned` is posted from `PlayerList.players[playerIndex]`
  (`Rt4EventBridge.playerSpawned`), and NPCs are a separate array
  (`NpcList.npcs`) that posts `NpcSpawned`. The plugin walks
  `PlayerList.players` and nothing else, so an NPC has no path into it.
* One client, alone in Tutorial Island's first room, `playersToHighlight: *`,
  tile and names on. Hovering (620,300) answered `Talk-To Skippy` and
  (440,290) answered `Talk-To RuneScape guide`, so both NPCs were on screen and
  under the cursor. Three frames captured in that state had **zero** red pixels
  in the 3D view (`playerindicators_npcs_unmarked.png`): no name, no outline,
  no fill on either NPC, and none on the player's own character.
* `Playertwo` then logged in on the second display. In the same scene the only
  red pixels were the name above that player and the tile under them
  (`playerindicators_player_vs_npcs.png`); the guide's red shirt is the NPC's
  own model, and the zoomed crops show it gets no marker while the player one
  step away does (`playerindicators_guide_crop.png`,
  `playerindicators_skippy_crop.png`).

### One gap found

`OverlayGraphics.drawTile` skips a tile outright when any of its four projected
corners falls outside the game viewport, so a marked player standing at the
very edge of the view loses the tile outline and fill while the name (projected
from the centre point) still draws. That is the NPC indicators' existing rule,
not something this plugin added, and it is why the outline is missing in the
third frame of the walk across the room. Fixing it means clipping the quad to
the viewport instead of dropping it, which touches the shared tile drawing for
both indicators, so it is left as a known limitation here.

### Next

Stage 2, item 5: the loot logger.

## Step 51: the loot logger (Stage 2, item 5) (2026-11-30)

### Done

* `plugins/loottracker`, written from RuneLite's `loottracker` as a behavioural
  reference (no code copied): `LootTrackerPlugin` (events and matching),
  `Backpack` (one inventory read per tick), `LootRecord`, `LootTrackerConfig`
  and `LootTrackerPanel`. Registered in `LitePluginManager` before the tile
  indicators, refreshed with `startUp`.
* Panel button: `LiteIcons` case `loottracker` draws a coin pouch.
* Panel: total value and loot count at the top, then one box per pickup with
  its time, its value and a row per item. Newest first, 250 records kept, and
  anything older is counted in an "and N older" line.
* `loottracker` config group: `ignoredItems` (comma-separated, `*` wildcards)
  and `logToConsole` (on by default), which prints one line per pickup.

### What counts as loot

RuneLite learns loot from the drop events the engine sends for an NPC kill; RT4
sends no such event, so this records what the player actually picks up:

* `ItemDespawned` (a ground stack left the scene) is remembered per item id for
  `MATCH_TICKS` (2) ticks, with its quantity.
* Every `GameTick` the backpack is read straight from
  `rt4.Inv.objectContainerCache.get(93)` (`InventoryID.INVENTORY`) and compared
  with the previous tick. A quantity that went **up** while that item id is
  pending is the loot, up to the pending quantity.
* A gain with nothing pending is not loot and is not recorded: bank, shop and
  trade withdrawals all show as gains, and so does `::item`, and none of them
  come with a ground stack disappearing. That was the check for the negative
  case, below.
* The first in-game tick after login only takes a baseline, so the tutorial's
  starter items are not counted as loot.
* Values are `ItemPrices.highAlchemy`, the same rule the ground items use - this
  client has no market feed.
* `-D9lite.debugLoot=true` prints each ground removal and each backpack gain
  with what it matched, for the case where nothing gets recorded.

### Seen

| Check | Result | Screenshot |
|---|---|---|
| 25 air runes dropped and picked up | Console: `Loot Tracker: 25 x Air rune (250 gp)` (10 gp each at high alchemy), and a box in the panel: `Loot 15:46:02`, `250 gp`, `25 x Air rune` | `loottracker_ingame.png` |
| 25 bronze arrows, second client | Console: `Loot Tracker: 25 x Bronze arrow (100 gp)`; the panel showed `Value: 100`, `Loots: 1` and the row under it | `loottracker_panel.png` |
| Nothing picked up | Fresh client on the login screen: `Loot Tracker` and `You have not picked anything up yet.`, no record boxes | `loottracker_empty.png` |
| Backpack gain with no ground stack | `::item 995 100` put 100 coins in the backpack; no record and no console line, and the panel stayed on its empty message | - |

### Two panel bugs the in-game run found

* The empty message stayed under the first record: the message was added and
  removed only when `empty != overallPanel.isVisible()`, which is false on the
  very first rebuild that has loot if the panel has not been shown yet. Both
  directions are now unconditional, guarded on the message's parent.
* The row could clip its value: it was an HTML label, whose preferred width is
  measured before the panel has a width, so `(250 gp)` was cut to `(250`. It is
  plain text now.

### Limits

* Picking up your own dropped item counts as loot. There is no way to tell it
  apart from someone else's drop without NPC ownership, which this client does
  not send; it is also how the test above was run.
* No NPC kill tracking, no price types other than high alchemy, no lootbeams and
  no notifications (RuneLite's config options for those have nothing to feed
  them here).
* Records live in memory only: they reset when the client restarts, and there is
  no history file.
* The panel was checked at 1280x800 and a widened window; it scrolls, but very
  long sessions with wide item names were not looked at.

### Next

Stage 2, item 6: the tile indicator fill.

## Step 52: the tile fill was already there; fishing (Stage 3, item 1) (2026-11-30)

### Stage 2, item 6 is closed without a code change

`PLUGINS.md` still said the tile indicators drew "outline" only and that "the
translucent fill is not drawn yet". That was stale: `LiteOverlay.fillPolygon`
was written in step 32 and `drawTile` has filled every marker since then, with
the fill colour and alpha from `TileIndicatorsConfig`. Steps 32 to 34 photographed
it drawing (`phase12_tile_destination.png`, `phase16_tile_outline_zoom.png`,
`phase17_destination_and_current.png`), and the player indicators in step 50 use
the same fill. So item 6 needed a correction to the backlog, not work.

The one RuneLite behaviour still missing from the tile indicators is its cutscene
check: RuneLite draws no marker while `VarbitID.CUTSCENE_STATUS` is 1, and this
client has no cutscene varbit to read (`grep -i cutscene` over
`client/src/main/java/rt4` finds nothing). It is recorded here as a known
difference rather than guessed at from the camera lock, which is also used
outside cutscenes.

### Fishing plugin (Stage 3, item 1)

`plugins/fishing`, written from RuneLite's `fishing` plugin as a behavioural
reference (no code copied):

* `FishingPlugin` draws, for every NPC that is a fishing spot, the tile outline
  in the overlay colour and, optionally, the spot's name above it. It walks
  `NpcList.npcs` every frame, like the NPC indicators, so nothing has to be kept
  in sync with spawns.
* `FishingSpots` is the id table. RuneLite's `FishingSpot` ids are OSRS ids and
  do not match this cache, so the rows come from the 2009scape server's own data:
  `Server/src/main/content/global/skill/fishing/FishingSpot.kt` (ids) and
  `FishingOption.kt` (which fish each action can produce). A spot's name is the
  fish its actions offer, as RuneLite names them ("Shrimp, Anchovies, Sardine,
  Herring").
* `FishingConfig` keeps RuneLite's option names and defaults for what exists
  here: "Display spot tiles" (on), "Display spot names" (off), "Overlay color"
  (cyan). RuneLite's other options are not shown because nothing here can drive
  them: spot icons need item-sprite drawing the overlay layer does not have,
  session statistics need fishing-action tracking, and the minnow, aerial and
  trawler options are OSRS content.
* `LiteIcons` gained a `fishing` case (a cyan fish) and `LitePluginManager`
  registers the plugin after the player indicators.
* `shell/build.gradle` now forwards `-PdebugFishing` and `-PdebugLoot` as
  `9lite.debugFishing` / `9lite.debugLoot`, the way the other debug flags are
  forwarded. Without that the `-D` on the Gradle command line never reached the
  client JVM (the loot tracker's flag from step 51 had the same problem).

### Seen

In game on the local server (headless `:99`, account `fishspot1`, tutorial
skipped, `::tele 3241 3243 0` to the Lumbridge river):

| Check | Result | Screenshot |
|---|---|---|
| Spot marker | The river spot draws a cyan tile outline over the water | `fishing_spot_names.png` |
| Spot name | With "Display spot names" turned on in the sidebar, `Trout, Salmon, Rainbow fish, Pike` draws above the spot in the same cyan | `fishing_spot_names.png` |
| Table match | The spot resolved to the LURE_BAIT row of the server's data, which is what a Lumbridge river spot offers | - |
| Plugin list and settings | "Fishing / Highlight fishing spots" with its fish icon, and a panel with the three options; clicking the names checkbox wrote `"showNames": "true"` to `9lite-config.json` | `fishing_plugin_list.png`, `fishing_settings.png` |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### Limits

* The spot table is a copy of the server's fishing data. If that data changes the
  table has to change with it; nothing checks it at runtime, which is why
  `-PdebugFishing=true` prints every NPC whose name mentions fishing and whether
  the table knows it.
* No spot icons, no fishing session statistics, no "display only currently fished
  spot", no minnow/aerial/trawler support (see above).
* The name is drawn at one fixed height above the tile like the NPC indicators,
  not at RuneLite's `getLogicalHeight() + 40`, because this client exposes no
  per-NPC model height to the overlay layer.
* Only one river spot was looked at: the other ten rows of the table, the
  Overlay color picker and the spot tiles toggle were not exercised beyond their
  defaults.

### Next

Stage 3, item 2: woodcutting.

## Step 53: woodcutting (Stage 3, item 2) (2026-11-30)

### Done

* `plugins/woodcutting`, written from RuneLite's `woodcutting` plugin as a
  behavioural reference (no code copied): `WoodcuttingPlugin` (chat counting,
  session and overlay) and `WoodcuttingConfig`.
* Logs are counted from the game's own chat line with RuneLite's pattern
  (`You get (?:some|an)[\w ]+(?:logs?|mushrooms)\.`), read off the `ChatMessage`
  event on the spam, game-message and message-box types RuneLite listens to.
  Three logs is the point where the rate is trusted, as in RuneLite's
  `WoodcuttingSession`.
* The session goes inactive when no log has arrived for `statTimeout` minutes
  (default 5), and the overlay draws only while it is active - RuneLite's
  behaviour, minus its red "NOT woodcutting" state.
* The overlay is RuneLite's `OverlayPanel` at `TOP_LEFT`: a dark box with a grey
  border in the top left of the game view, a green "Woodcutting" title and a
  label/value line for "Logs cut" and, once known, "Logs/hr".
* Config keeps RuneLite's keys and names for the two options that can work
  here: "Reset stats" (`statTimeout`, 5 minutes) and "Show session stats"
  (`showWoodcuttingStats`, on).
* `LiteIcons` gained a `woodcutting` case (an axe) and `LitePluginManager`
  registers the plugin after fishing.

### Not ported, and why

* The red "NOT woodcutting" title: RuneLite reads the player's chopping
  animation. This client has no animation event or hook to read, so there is no
  honest way to tell "chopping and unlucky" from "not chopping".
* Bird-nest and clue-nest notifications: `NotificationFired` exists in the
  vendored events but nothing in the shell consumes it (no `Notifier`), so a
  notification option would fire into nothing.
* Redwood highlighting and the whole Forestry section: OSRS 2023 content that
  does not exist in this revision.
* Tree respawn timers: RuneLite gets the exact tick count from the
  `ADD_OVERLAY_TIMER_LOC` script the server fires. 2009scape's own respawn is a
  range (`respawnRate = min | max << 16`, e.g. 50 to 100 ticks) picked at chop
  time, and the client receives no timer, so any countdown here would be a
  guess. Left out rather than faked.

### Seen

In game on the local server (headless `:99`, account `woodchop1`, tutorial
skipped, `::tele 3185 3212 0` into the woods west of Lumbridge, normal trees
with the tutorial's bronze axe):

| Check | Result | Screenshot |
|---|---|---|
| First log | `You get some logs.` in the chat, and the panel appears with `Logs cut: 1` | - |
| Second log | `Logs cut: 2`, the panel updating in place | - |
| Third log | `Logs cut: 3` and `Logs/hr: 60` (three logs over about three minutes) | `woodcutting_overlay.png` |
| Panel look | Dark box, grey border, green `Woodcutting` title, values right aligned - RuneLite's `OverlayPanel` shape | `woodcutting_overlay.png` |
| Plugin list | "Woodcutting / Show woodcutting session statistics" with its axe icon, enabled | `woodcutting_plugin_list.png` |
| Settings page | "Reset stats" spinner and "Show session stats" checkbox, the checkbox on | `woodcutting_settings.png` |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### A layout problem found in the shared config panel

The settings page for a short config (two or three options) puts its rows
hundreds of pixels apart and can push the first label out of view. The cause is
`LiteConfigPanel`'s `DynamicGridLayout` on the panel itself: a grid stretches
its rows over whatever height the panel is given, and the sidebar gives a short
panel the full viewport height. A long panel (the 20-option Configuration page,
the tile indicators with their sections) overflows and so looks compact, which
is why this was not noticed before.

An attempt to fix it - the rows in their own column, added to a `BorderLayout`
`NORTH` slot - rendered an empty card, because the vendored `DynamicGridLayout`
reports no usable preferred height when it is asked for one instead of being
stretched. It was reverted; `LiteConfigPanel.java` is back to its previous
content (empty `git diff`) and the build is BUILD SUCCESSFUL. Fixing it properly
means changing how the grid reports its height, which is a separate task.

### Limits

* `Logs/hr` needs three logs, as in RuneLite.
* The five-minute timeout was not waited out; the "hide after the timeout" path
  is the same predicate RuneLite uses but was not observed.
* Only normal trees were chopped (a level-1 account); the counting is
  tree-independent, but no oak, willow or yew was tried.
* The overlay cannot be moved or collapsed: it is fixed at `TOP_LEFT` of the
  game view, as RuneLite's default position.

### Next

Stage 3, item 3: mining.

## Step 54: mining (Stage 3, item 3) (2026-11-30)

### Done

* `plugins/mining`, written from RuneLite's `mining` plugin as a behavioural
  reference (no code copied): `MiningPlugin` (chat counting, session, timeout
  and overlay) and `MiningConfig`. RuneLite splits these over `MiningPlugin`,
  `MiningSession` and `MiningOverlay`; one class holds them here, as in
  woodcutting.
* Ores are counted off the server's own lines, the patterns taken from
  `2009scape-master/.../mining/MiningListener.kt`: `You manage to mine some
  <ore>.` for the ore, and `You just mined <article> <gem>!` / `You just found
  <...>!` for a gem, so a gem find counts like any other ore. Read off the
  `ChatMessage` event on the spam, game-message and message-box types.
* The session goes inactive when no ore has arrived for `statTimeout` minutes
  (default 5), and the overlay draws only while it is active.
* The overlay is RuneLite's `OverlayPanel` at `TOP_LEFT`: a dark box with a grey
  border in the top left of the game view, a green "Mining" title, "Total
  mined" and, once there are more than two ores, "Mined/hr" - the same
  threshold RuneLite uses.
* Config keeps RuneLite's own `mining` keys and names for the two options that
  can work here: "Reset stats" (`statTimeout`, 5 minutes) and "Show session
  stats" (`showMiningStats`, on).
* `LiteIcons` gained a `mining` case (a pickaxe over a rock) and
  `LitePluginManager` registers the plugin after woodcutting.

### Not ported, and why

* **The count's source.** RuneLite counts actions through `XpTrackerService`
  (experience gained divided by experience per ore) and its overlay reads that
  service, so its panel is dead when the XP tracker is off. This counts the mine
  messages directly: the panel works with the XP tracker off, and it needs no
  per-ore experience table. The numbers agree, because 2009scape prints one line
  per ore and one per gem find.
* The red "NOT mining" title: RuneLite reads the player's mining animation, and
  this client exposes no animation event - the same reason woodcutting has no
  "NOT woodcutting" state.
* `MiningRocksOverlay` (depleted rocks, respawn countdown): RuneLite derives it
  from the `MINING` varbit and per-rock respawn info. This client exposes no
  varbits, and 2009scape's respawn is a random range picked at mine time, so the
  countdown would be a guess.
* The wall/essence special cases in RuneLite's overlay (Arceuus chisel, wall
  support animation): OSRS content, no animation to read.

### Seen

In game on the local server (headless `:99`, account `minetest1`, tutorial
skipped, `::item 1265 1` for a bronze pickaxe, `::tele 3227 3146 0` into the
Lumbridge Swamp mine, copper and tin rocks):

| Check | Result | Screenshot |
|---|---|---|
| First ore | `You manage to mine some copper.` in the chat and the panel appears with `Total mined: 1` | - |
| Second ore | `Total mined: 2`, cross-checked against the backpack (one copper, one tin) | - |
| Third ore | `Total mined: 3` and `Mined/hr: 29` | `mining_overlay.png` |
| Panel look | Dark box, grey border, green `Mining` title, values right aligned - RuneLite's `OverlayPanel` shape | `mining_overlay.png` |
| Plugin list | "Mining / Show mining session statistics" with its pickaxe icon, enabled | `mining_plugin_list.png` |
| Settings page | "Reset stats" spinner at 5 and the "Show session stats" checkbox, on | `mining_settings.png` |
| Turning the checkbox off | The panel disappears at once, and `client/9lite-config.json` gains `"mining": {"showMiningStats": "false"}` | - |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### Limits

* Only copper and tin were mined, on a level-1 account with a bronze pickaxe;
  the counting is ore-independent (the pattern is the server's message, not a
  name list), but no gem find, no iron/coal and no depleted-rock line was seen.
* `Mined/hr` needs three ores, as in RuneLite.
* The five-minute timeout was not waited out.
* The short-settings layout problem from step 53 shows here too: two options
  spread over the whole sidebar height.

### Next

Stage 3 is complete (fishing, woodcutting, mining). What is left in the backlog
is Stage 4, all of which needs source or data that is not in this checkout
(WASD from the plugin hub, the farming patch varbits, a quest database), plus
these standalone pieces that are not blocked: fishing session statistics, the
woodcutting nest notifications and the mining rock respawn overlay - each for the
reason recorded above. (The config panel's row layout, listed here when this was
written, is fixed in step 55.)

## Step 55: the config panel's row layout (2026-11-30)

### The cause

`LiteConfigPanel` put its `DynamicGridLayout` on the panel itself. That layout
scales every row by the height it is given (`sh` in `layoutContainer`), which is
harmless in RuneLite because a `PluginPanel` is only ever handed its preferred
height by the scroll pane. Here the sidebar hands a page the whole viewport, so
a two-option page such as Mining spread its rows over about 700 px and the
plugin list spread its rows over the same space.

A second cause showed up once the rows were held at their natural height. The
plugin list's settings card is a `CardLayout` holding the list and the settings
page, so its preferred height is the taller card's. Opening a short settings page
while the list was scrolled to the bottom left the sidebar scrolled, and the
short page sat above the viewport - an apparently empty card. That is what the
attempt in step 53 (rows in a `BorderLayout` `NORTH` slot) ran into: the rows
were positioned correctly, and then scrolled out of sight.

### The fix

* `ui/NaturalHeightPanel` (new, 9Lite code): a grid-bag container that holds one
  column at its preferred height, full width, pinned to the top, with an empty
  filler row of weight 1 absorbing the spare height. Grid-bag on its own centres
  a grid with no vertical weight, which is why the filler is there.
* `LiteConfigPanel` builds its title and rows in a `DynamicGridLayout` column and
  puts that column in a `NaturalHeightPanel`, instead of laying the rows out on
  itself.
* `LitePluginListPanel` wraps its list the same way, and both card switches go
  through a new `showCard`, which scrolls the sidebar back to its first line.

No appearance was redesigned: the rows, colours, fonts, spacing and controls are
exactly as before, at their own heights.

### Seen

Headless `:99`, client at the login screen (the sidebar needs no login), window
1270x780, sidebar on screen:

| Check | Result | Screenshot |
|---|---|---|
| Short page (Mining, two options) | `< Back`, `Mining`, `Reset stats 5`, `Show session stats` checkbox, all together at the top over empty space below | `config_panel_short_page.png` |
| Long page (Ground Items, sections and many options) | Compact, reads top to bottom, still scrolls to the bottom of the page | `config_panel_long_page.png` |
| Section collapse | Clicking `Item lists` hides its two items and the rows below move up, no gap left behind | - |
| Plugin list | Rows at their own heights with no stretched gaps, scrolls | `config_panel_plugin_list.png` |
| Opening settings with the list scrolled to the bottom | Lands on the settings page's first line instead of its empty tail | - |
| Back | Returns to the list at its first line | - |
| Saving a setting | `Show session stats` still writes `"mining": {"showMiningStats": "false"}` | - |
| Long page in the Configuration button | Unchanged: compact, scrolls | - |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### Limits

* Checked at one window size (1270x780) and with the panel on screen; not at the
  default smaller window, and not under a different look and feel.
* No high-DPI or font-scaling check.
* The colour picker, keybind capture and text areas were not re-exercised here;
  only the checkbox save was, as the layout change does not touch the controls.

### Next

Still open, all for reasons recorded in their own steps: fishing session
statistics (added in step 56), the woodcutting nest notifications, and the
mining rock respawn overlay. Stage 4 (WASD, farming tracker, quest helper) needs
source or data that is not in this checkout.

## Step 56: fishing session statistics (2026-11-30)

### Done

* `FishingPlugin` now carries RuneLite's `FishingSession` and its
  `FishingOverlay` panel: a dark box with a grey border in the top left of the
  game view, a green `Fishing` title, `Caught fish:` and, once there are more
  than two, `Fish/hr:` - RuneLite's labels, threshold and panel shape.
* A catch is counted from the game's own lines, with RuneLite's pattern
  (`You catch (?:a|an|some) `, `find` rather than `matches`). 2009scape prints
  "You catch a <fish>.", "You catch an <fish>.", "You catch some <fish>." and
  "You catch an enormous <fish>!" from `FishingListener.kt`/`FishingPulse.kt`, so
  the same pattern covers every catch. Read off the spam, game-message and
  message-box types RuneLite listens to.
* The session goes inactive when no fish has been caught for `statTimeout`
  minutes (default 5) and the panel draws only while it is active.
* `FishingConfig` gained RuneLite's two options, same keys, names and positions:
  `statTimeout` ("Reset stats", 5 minutes) and `showFishingStats` ("Show fishing
  session stats", on).
* The spot drawing moved into its own method; both the spots and the panel are
  drawn from the one painter, as RuneLite's plugin draws both overlays.

### Not ported, and why

* **The count's source**: RuneLite reads actions from `XpTrackerService`, so its
  panel is dead with the XP tracker off. This counts the catch lines, so the
  panel works regardless, and the numbers agree (one line per fish).
* The red "NOT fishing" title: RuneLite checks that the player is interacting
  with a fishing spot and playing a fishing animation. This client exposes
  neither as an event or hook, so the state cannot be told apart from "fishing
  and unlucky"; the panel is simply drawn while the session is live.
* The panel's right-click "Reset" menu entry: the overlay layer here has no
  per-panel menu entries (`OverlayGraphics` draws only), so a session is reset by
  the timeout, as in RuneLite's default state. Called out rather than faked.
* Fish icons on spots, `Display only currently fished fish`, the minnow
  overlay, the flying-fish notification and the trawler options: still out for
  the reasons in step 52 (no item sprites in the overlay layer, no spot
  identity from the game, OSRS content, no notifier).

### Seen

In game on the local server (headless `:99`, account `fishtest1`, tutorial
skipped, `::item 303 1`, `::tele 3243 3155 0` into the Lumbridge swamp, the
`Net` spot at 3245,3152 which the spot table lists as id 326):

| Check | Result | Screenshot |
|---|---|---|
| Starting the session | `You cast out your net...`, then `You catch some shrimps.` and the panel appears with `Caught fish: 1` | - |
| Two fish | `Caught fish: 2`, matching the two catch lines | - |
| Four fish | `Caught fish: 4` and `Fish/hr: 180` (four shrimps over about 80 s) | `fishing_stats.png` |
| Panel look | Dark box, grey border, green `Fishing` title, values right aligned - RuneLite's `OverlayPanel` shape | `fishing_stats.png` |
| Settings page | `Display spot tiles`, `Display spot names`, `Overlay color`, `Reset stats` at 5, `Show fishing session stats` on | `fishing_stats_settings.png` |
| Turning `Show fishing session stats` off | The panel disappears at once and `client/9lite-config.json` gains `"fishing": {"showFishingStats": "false"}` | - |
| Spot overlay still drawn | The spot tiles stay after the stats are switched off, unchanged | - |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### Limits

* One spot type was fished (small net, shrimp/anchovy) on a level-1 account.
  The counting is fish-independent - the pattern is the server's message, not a
  fish list - but no `You catch an enormous ...` line and no bait or lure catch
  was seen.
* `Fish/hr` needs three fish, as in RuneLite.
* The five-minute timeout was not waited out; it is the same predicate RuneLite
  uses.
* Only shrimps were caught, so no per-fish split is shown (RuneLite does not
  split its panel by fish either).

### Next

Still open: the woodcutting nest notifications (no notifier in the shell) and
the mining rock respawn overlay (no varbits, and the server's respawn is a random
range). Stage 4 (WASD, farming tracker, quest helper) needs source or data that
is not in this checkout.

## Step 57: interact highlight (backlog item 2, "action tooltips") (2026-11-30)

### Done

* `plugins/interacthighlight`, written from RuneLite's `interacthighlight`
  plugin as a behavioural reference (no code copied):
  `InteractHighlightPlugin` and `InteractHighlightConfig`.
* The thing under the cursor, and the thing last clicked, get their tile
  outlined: NPCs in `0x90FFFF00` on hover and `0x90FF0000` on interact, objects
  and items in `0x9000FFFF` on hover and `0x90FF0000` on interact - RuneLite's
  default colours, keys, option names, section order and border width. The
  toggles are `npcShowHover`, `npcShowInteract`, `objectShowHover`,
  `objectShowInteract`, `itemShowHover`, `itemShowInteract`.
* Hover: the client's own menu says what is under the cursor. Its top entry (the
  default action, the last entry in the client's order) is an NPC, object or
  ground-item action - `MiniMenu` is read directly, as Ground Items reads it.
  The tile is the tile under the cursor, found the way the tile indicators find
  theirs: the tiles within 14 of the player are projected and the quad that
  contains the cursor wins, lowest on screen when they overlap on a slope.
* Interact: a click on an NPC, object or ground-item entry (`MenuOptionClicked`)
  records that tile and kind and colours it until a newer click or the timeout.
* `LiteIcons` gained an `interacthighlight` case (a target with crosshairs) and
  `LitePluginManager` registers the plugin after mining.

### Not ported, and why

* **Model outlines.** RuneLite outlines the entity's model through
  `ModelOutlineRenderer`. This client exposes no model or hull for an NPC,
  object or item, so the tile is outlined instead - the same shape the NPC and
  player indicators use.
* **The Players section.** RuneLite outlines hovered and clicked players. The
  client's player action codes are not mapped in the shell's bridge, and no
  event reports which player a click meant, so two players could not be told
  apart. Left out rather than showing an option that cannot work.
* **"Outline feather"** (RuneLite's model-outline fade): a drawn tile outline
  has nothing to feather.
* **Attack-specific colours** (`npcAttackHoverHighlightColor`,
  `npcAttackHighlightColor`): they need to know the click was an attack. The
  client's menu does not distinguish an attack option from any other NPC option.
* **RuneLite's cleared-on-interaction-end behaviour.** The client reports the
  click but not when the interaction finishes, so a clicked highlight is kept for
  10 seconds (and replaced by the next click) rather than exactly as long as the
  interaction.

### Seen

In game on the local server (headless `:99`, account `hovertest1`, in the
tutorial island guide's room):

| Check | Result | Screenshot |
|---|---|---|
| Hovering an NPC (`Talk-to RuneScape guide` in the hover text) | The NPC's tile outlined in the NPC hover colour, yellow | `interact_hover_npc.png` |
| Hovering an object (`Open Door` in the hover text) | The door's tile outlined in the object hover colour, cyan | `interact_hover_object.png` |
| Clicking an NPC (`Talk-to` from the menu) | The NPC's tile outlined in the NPC interact colour, red, and the dialogue opened | `interact_click_npc.png` |
| Hovering a tile with nothing on it (`Walk here`) | Nothing drawn | - |
| Plugin list | "Interact Highlight / Outlines entities you interact with or hover over" with its target icon, enabled | `interact_highlight_plugin_list.png` |
| Settings page | NPCs, Objects and Items sections, each with Show on hover, Show on interact and both colour swatches, the colours RuneLite's | `interact_highlight_settings.png` |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

### Limits

* Item hover and item interact were **not observed**: the test account was in
  the tutorial and no ground item was at hand. They run the same drawing code as
  the NPC and object cases with their own colours, but that is not the same as
  having seen them.
* Object interact was not observed either: clicking the door walked the player
  toward it instead of opening it, so no red object tile was captured.
* Only one hover colour per kind was checked (the defaults); the colour items
  were not changed and re-checked.
* Hovering with the menu open uses the top entry, which is RuneLite's behaviour
  when the menu is closed; RuneLite instead follows the row under the cursor
  while its menu is open. Our menu is drawn by the client and rows are not
  hover-tracked here, so the default entry is what is highlighted.
* No frame-rate measurement with the hover scan running (it projects 29x29 tiles
  per frame, the same reach the tile indicators already use).

### Next

Still open: the woodcutting nest notifications (no notifier in the shell) and the
mining rock respawn overlay (no varbits, and the server's respawn is a random
range). Stage 4 (WASD, farming tracker, quest helper) needs source or data that
is not in this checkout.

## Step 58: ground markers (backlog item 5, "ground tiles + tile indicator") (2026-11-30)

### Done

* `plugins/groundmarkers`, written from RuneLite's `groundmarkers` plugin as a
  behavioural reference (no code copied): `GroundMarkerPlugin` and
  `GroundMarkerConfig`.
* Hold Shift while the cursor is over a tile and the menu's "Walk here" entry
  becomes **Mark tile** (or **Unmark tile** when that tile is already marked).
  Clicking it marks or unmarks the tile instead of walking there; releasing
  Shift puts the walk entry back.
* Marks are kept per map region, one config key per region named
  `region_<id>` in RuneLite's `groundMarker` group, holding the region-local
  coordinates and plane of each mark. A region whose last mark is removed has
  its key unset, as in RuneLite.
* Every mark in the scene is drawn as an outlined tile with a translucent black
  fill: RuneLite's tile colour (`@Alpha`, yellow by default), border width
  (default 2) and fill opacity (default 50), and RuneLite's 32 tile drawing
  range.
* The menu entry is rewritten in place rather than appended. RuneLite adds a
  menu entry per frame; this client's menu is a sorted array it owns, so
  appending would need its own bookkeeping and could grow the array. The walk
  entry is the one that already names the tile under the cursor, so it is
  claimed for the frame (action `MiniMenu.LITE_TILE_MARK`, which the client
  does not dispatch) and restored when Shift is released.
* The tile under the cursor comes from a hover scan that was already duplicated
  in the tile indicators and the interact highlight. It is now
  `OverlayGraphics.hoveredTile(centreX, centreY, radius)`, used by all three, so
  there is one implementation instead of three.
* `LiteIcons` gained a `groundmarkers` case (a highlighted tile in perspective)
  and `LitePluginManager` registers the plugin after interact highlight. Its
  settings are read as it draws and its marks are stored as they are made, so a
  settings change does not restart it.

### Not ported, and why

* **A colour and a label per mark.** RuneLite opens a colour picker and a text
  input per mark. The shell has neither a chatbox text input nor a colour
  picker in the game, so every mark is drawn in the configured tile colour -
  which is RuneLite's own behaviour for a marker with no colour of its own.
* **Draw tiles on minimap.** The minimap is the client's own raster, drawn by
  the client; a plugin cannot paint on it from here.
* **Import, export and clear on the world map orb.** Those need RuneLite's
  world map orb menu, which this client does not have. Clearing a region is
  done by unmarking its tiles, or by deleting its `region_<id>` key.
* **RuneLite's separate "Mark tile" menu entry next to "Walk here".** The walk
  entry is claimed instead, so a Shift-click on a tile cannot walk. Both are
  recorded in the plugin's header comment.

### Seen

In game on the local server (headless `:99`, account `marktest1`, the tutorial
island guide's room):

| Check | Result | Screenshot |
|---|---|---|
| Shift over a tile | Hover text reads "Mark tile"; the menu shows it between the object options | `ground_markers_menu.png` |
| Clicking Mark tile | The tile is outlined in yellow with a translucent fill, and `groundMarker.region_12336` = `[[18,37,0]]` is written to `9lite-config.json` | `ground_markers_marked.png` |
| Shift over a marked tile | The hover text reads "Unmark tile" | - |
| Clicking Unmark tile | The mark disappears and the region key is removed from the config (the whole `groundMarker` group was empty afterwards) | - |
| Marks are in world coordinates | A mark made in the room was stored as region 12336 (`x 3090, y 3104`), matching the player's own position (3097, 3107) | - |
| Plugin list | "Ground Markers / Enable marking of tiles using the Shift key" with its tile icon, enabled | `ground_markers_plugin_list.png` |
| Settings page | Tile color (yellow), Border width (2), Fill opacity (50) | `ground_markers_settings.png` |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

Tile indicators and interact highlight were re-checked after the hover scan
moved into `OverlayGraphics`: hovering the guide still outlined his tile in the
interact highlight's red on a click and yellow on a hover.

### Limits

* A mark lands on the tile the hover scan finds, not on the tile the client
  itself picked: where two tiles overlap on screen (a room floor above the
  ground outside, a slope), the lower quad wins. This is the same rule the tile
  indicators and the interact highlight already use, and the same one recorded
  in their steps. Marks near a wall can land one tile nearer the camera.
* The colour, border width and fill opacity were not changed from their
  defaults in game; the settings page was only checked for rendering.
* No frame-rate measurement with marks drawn (each frame projects the tiles
  within 14 of the player only while Shift is held, and draws at most the marks
  within 32 tiles).
* Marks are only found for the two-by-two block of regions around the player,
  which is what the 32 tile drawing range can reach.

### Next

Still open: the woodcutting nest notifications (no notifier in the shell) and the
mining rock respawn overlay (no varbits, and the server's respawn is a random
range). Stage 4 (WASD, farming tracker, quest helper) needs source or data that
is not in this checkout.

## Step 59: an on-screen notification, and the bird-nest notice (2026-11-30)

### Done

* `net.runelite.client.ui.LiteNotifier`: the client's one notification channel.
  It draws a small box in the top right of the game view - the client's name in
  RuneLite's brand orange, the message under it, three boxes at most, five
  seconds each, newest last - and it is fed by RuneLite's own
  `NotificationFired` event, so a plugin posts the event exactly as it does
  there. It is created and registered next to the overlay layer in
  `LitePluginManager`, always on: RuneLite's notifier is always there too.
* Woodcutting's bird nest notice, which step 53 left open for want of a
  notifier: `showNestNotification` in the `woodcutting` group (on by default),
  and RuneLite's own test - `contains("A bird's nest falls out of the tree")`,
  in any chat message, not only the game's - posting RuneLite's own text,
  "A bird nest has spawned!".

### Where this departs from RuneLite, and why

* **RuneLite's `Notification` object is not modelled.** There an option can be
  off, a tray icon, a tray icon with a sound, or a native notification, each with
  its own timeout, flash and chat-message settings (`Notification`, and the
  `NotificationFired` event carries one). 9Lite's window has no tray icon and
  draws its own frame, so there is one channel and the option is a switch. The
  event is still posted with `Notification.ON`, which is what the notifier reads.
* **The notice is inside the game view, not in a tray.** It cannot be clicked
  and it does not survive the window losing focus; both go with the same
  decision.
* **No clue-nest tier option** (`clueNestNotifyTier`): the clue nests it
  selects between do not exist in 2009scape.
* **A player typing the line also gets the notice**, because the check is
  RuneLite's check and it does not look at the message type either. This is what
  made the feature testable without a bird nest actually dropping.

### Seen

| Check | Result | Screenshot |
|---|---|---|
| A chat message carrying the nest line, notification on | "9Lite / A bird nest has spawned!" in the top right of the game view | `woodcutting_nest_notification.png` |
| The same line with "Bird nest notification" turned off | No box (the line is still in the chat) | `woodcutting_nest_off.png` |
| The switch writes the config | Turning it off wrote `woodcutting.showNestNotification = "false"` to `9lite-config.json` | - |
| The settings page | Woodcutting: Reset stats, Show session stats, Bird nest notification | `woodcutting_nest_setting.png` |
| `:shell:compileJava` | BUILD SUCCESSFUL | - |

The test account had to leave Tutorial Island first: the tutorial replaces the
chat box, so nothing can be typed there (skipping it is Skippy's "Yes, I'd like
to skip the tutorial", then the magic instructor's teleport). The line was then
typed into public chat in Lumbridge.

### Limits

* A real nest was not seen: the drop needs a random roll while chopping, and the
  check itself is RuneLite's. What was exercised is the whole path from the chat
  message through the event to the box.
* The five second lifetime, the three box stack and the top right position were
  seen but not tuned; there is no option for any of them (RuneLite has a timeout
  in its notification settings).
* Only the woodcutting plugin posts the event so far. Anything else that notifies
  later - level ups, valuable drops - has the same one line to post.

## Step 60: mining rock respawn timers (2026-11-30)

### Done

* `plugins/mining/MiningNodes.java`: which scene objects are mining rocks (390
  ids) and which are their depleted versions (62 ids, no id in both lists).
  Generated from 2009scape's own `MiningNode` enum - every constant is
  `MiningNode(full, empty, ...)` and `MiningListener.handleMining` replaces the
  rock with `empty` for its respawn time - so the table matches the server the
  client talks to rather than OSRS ids.
* `MiningPlugin` now tracks a depleted rock from the loc change to its return:
  a spawn of an empty id starts a timer on that tile, a spawn of a rock id
  clears it. RuneLite's `MiningRocksOverlay` draws a pie and the seconds left;
  this draws the number above the tile, counting down with the last cycle seen
  on that tile and counting up (as "12s") the first time, because 2009scape's
  respawn time is a per-ore range scaled by how many players are online and the
  client is never told it.

### What it looks like in RuneLite

RuneLite reads the timer from the server's `ADD_OVERLAYTIMER_LOC` script event,
which carries the remaining ticks. 2009scape has no such packet, so the timer is
observed instead: the rock's own loc change is the only signal available. That
is also why the first depletion of a tile counts up rather than down.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Rock ids against the server | 390 full, 62 empty, disjoint; `TIN_ORE_10(11935, 11554)` and `SILVER_ORE_38(2311, 11552)` both resolve |
| The event the timer hangs off reaches plugins | With `-PdebugEvents=true` the client logged `events: object despawned 2311 at 44,51 layer 2` / `events: object spawned 37304 at 44,51 layer 2` while standing at a silver rock |
| A full depletion, and the countdown | Confirmed later in the session; see "Seen, on the second and later cycles" |

### Why the first capture missed, and what it took

The feature only fires when a rock actually depletes, and the test account kept
failing to deplete one:

* A fresh account starts on Tutorial Island, where the chat box is replaced and
  nothing can be typed, so no `::item`/`::tele` is possible from inside it.
* Skippy, who skips the tutorial, wanders out of the captures; the account was
  moved out by editing its save instead (see `docs/RUNNING.md`, "Leaving
  Tutorial Island for tests").
* Then every click was a swing at the wrong thing: the first mine was copper/tin
  at level 1, where tin often refuses, and the later session's clicks landed on
  scenery. The rock that finally gave a clean cycle was a tin rock in the
  Lumbridge Swamp mine, clicked so that the cursor was still over the tile it
  occupies; the empty rock's lifetime is only a few seconds, so the screenshots
  have to start within about two seconds of the ore message.

### Seen, on the second and later cycles of the same rock

| Check | Result | Screenshot |
|---|---|---|
| The ore goes and the depleted rock arrives | Client log (`-PdebugEvents=true`): `events: object despawned 11933 at 49,52 layer 2` then `events: object spawned 11552 at 49,52 layer 2 shape 11` - tin's full and empty ids from `MiningNode` | - |
| The rock coming back clears the timer | Same log: `events: object despawned 11552` then `events: object spawned 11933`, and the number disappears with it | - |
| The countdown | A number above the low depleted rock, `3` then `2` on consecutive frames a few hundred milliseconds apart, while the mining panel reads "Total mined: 3 / Mined/hr: 57" | `mining_respawn_timer.png`, `mining_respawn_timer_zoom.png` |
| The first cycle of a tile counts up | The same spot read `1s` on the cycle before a duration had been learned | - |

### Limits

* The countdown is only as good as the last cycle seen on that tile, and the
  server's respawn time is a range scaled by how many players are online, so a
  busy world makes the countdown short. RuneLite's is exact because the server
  tells it.
* Timers are per tile and in memory only: leaving the area or logging out drops
  them, and the first depletion after that counts up again.
* Nothing is drawn for a rock that is further than 32 tiles away, and a rock
  whose id is not in the generated table is ignored rather than guessed at.
* The number is plain text, where RuneLite draws a pie that fills as the timer
  runs down.

### Next

The woodcutting tree respawn was the obvious next step and is step 61, on the
same tracking moved out into `plugins/overlay/RespawnTimers.java`. The open items
are otherwise unchanged: Stage 4 (WASD, farming tracker, quest helper) still
needs source or data that is not in this checkout.

## Step 61: tree stump respawn timers, and one tracker for both skills (2026-12-01)

### Done

* `plugins/overlay/RespawnTimers.java`: the tracking step 60 wrote inside
  `MiningPlugin` - empty loc spawns, full loc returns, last cycle remembered per
  tile - moved out so mining and woodcutting share one implementation instead of
  two copies. `MiningPlugin` now only constructs it and hands it the loc changes.
* `plugins/woodcutting/WoodcuttingNodes.java`: 86 tree ids and 40 stump ids,
  generated from 2009scape's own `WoodcuttingNode` enum (server source, read
  only), where every constant is `WoodcuttingNode(full, empty, ...)` and
  `WoodcuttingListener` replaces the tree with its empty id for the respawn
  duration - the same mechanism as mining.
* `WoodcuttingPlugin` subscribes to `GameObjectSpawned` and draws the countdown
  above the stump, before its session check, so a stump anywhere in the scene is
  timed whether or not a woodcutting session is running.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Tree ids against the server | 86 trees, 40 stumps, no id in both; the oak that was chopped, `1281`, maps to stump `1356` and both are in the table |
| The cycle, in the client log | `events: object despawned 1281 at 93,51 layer 2` / `events: object spawned 1356 ... shape 10` then `despawned 1356` / `spawned 1281` when the oak came back; the same for the oak at `48,45` |
| The countdown | `8` then `7` about 0.4 s apart above the oak's stump, with the woodcutting panel at "Logs cut: 20 / Logs/hr: 388": `woodcutting_stump_timer.png`, `woodcutting_stump_timer_zoom.png` |
| Mining still runs through the shared tracker | The mining overlay painted this session ("Total mined: 1") and rock events still arrived, so the tracker's tracking and paint ran; the number itself was not re-captured after the move (it was seen in step 60, on the same code) |

The first cycle on a tile counts up ("8s") and later ones count down, exactly as
in step 60: the durations come from the last cycle observed on that tile, because
2009scape's respawn is a range and no packet carries it. Everything in step 60's
"Limits" applies here too - per tile, in memory, 32 tiles of range, unknown ids
ignored rather than guessed at.

### Next

Stage 4 (WASD, farming tracker, quest helper) is what is left, and each still
needs source or data that this checkout does not have.

## Step 62: the red "NOT <skill>" panel titles, and panels that stack (2026-12-01)

### Done

* `plugins/overlay/SkillingAnimations.java`: the animation ids a player is in
  while chopping, mining and fishing, taken from the server this client talks
  to rather than from RuneLite's OSRS `AnimationID` - `SkillingTool.java` gives
  every hatchet and pickaxe its animation (`BRONZE_AXE(1351, 1, 0.05D, new
  Animation(879))`), and `FishingOption.kt` gives every fishing option its own.
* `FishingPlugin`, `WoodcuttingPlugin` and `MiningPlugin` now read the local
  player's animation (`PlayerList.self.seqId`) while painting and draw RuneLite's
  red title with "NOT fishing" / "NOT woodcutting" / "NOT mining" when the player
  is not in one of the skill's animations, green and plain when they are.
* `plugins/overlay/PanelLayout.java`: the skill panels used to draw over each
  other in the top left corner. RuneLite's `OverlayManager` stacks them, so the
  overlay layer now starts a column each frame (`PanelLayout.beginFrame()`) and
  each panel reserves its box before drawing (`PanelLayout.place(height)`).

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Chopping | Green "Woodcutting" with "Logs cut: 5 / Logs/hr: 294" while the axe swung; red "NOT woodcutting" once the swing stopped (`woodcutting_title_chopping.png`, `woodcutting_title_idle.png`) |
| Mining | Green "Mining" over "Total mined: 18" while the pickaxe swung (the swing is visible in the frame); red "NOT mining" between swings (`mining_title_chopping.png`, `mining_title_idle.png`) |
| Two panels at once | Woodcutting above mining in the corner, each whole, no overlap (`skill_panels_stacked.png`) |
| Fishing | **Not seen in game** - the client's fishing panel only appears once a fish is caught, and the test inventory was full of oak logs when I tried; the id set comes from the server's `FishingOption` and the code path is the one the other two use |

### Notes and limits

* The animation is the tool's: a swing is only "active" while the sequence
  plays, so the title flickers red between swings exactly as RuneLite's does
  when its animation check misses. RuneLite smooths that by remembering the last
  chopping tick for a few ticks; this does not, so the red shows between swings.
* Panels stack in the order the plugins are painted, which is registration
  order, not RuneLite's per-panel position setting.
* `PanelLayout` is per frame: a panel that returns early (its config off, no
  session) does not reserve space, so the column closes up.

### Next

Stage 4 (WASD, farming tracker, quest helper) still needs source or data that
is not in this checkout. The remaining small gaps are the ones listed per plugin
in `docs/PLUGINS.md`: spot icons, "only current spot", minimap drawing for
markers and indicators, and model outlines.

## Step 63: fishing's "Only show current spot" (2026-12-01)

### Done

* `FishingConfig.onlyCurrentSpot()`, RuneLite's option at the position and
  wording its own `FishingConfig` uses ("Only show current spot", off by
  default).
* `FishingPlugin` remembers the spot the player last clicked: RuneLite does it
  from `InteractingChanged`, which this client never fires (the shell has the
  event class but nothing posts it, and `PathingEntity` has no interacting
  field), so it reads the click instead - `MenuOptionClicked`, whose menu entry
  carries the NPC it was built from. With the option on, every spot of a
  different kind is skipped while drawing, which is the same rule RuneLite's
  `FishingSpotOverlay` applies (`getCurrentSpot() != spot`). The remembered spot
  is cleared when the plugin stops.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Karamja dock, before a click | Both kinds drawn: "Shrimp, Anchovies, Sardine, Herring" and three "Lobster, Tuna, Swordfish" spots with their tiles (`fishing_only_current_spot_before.png`) |
| After clicking one spot | The clicked kind's label and tile are the only ones of that kind left; the other kind ("Lobster, Tuna, Swordfish") still draws - i.e. the kinds are filtered (`fishing_only_current_spot_after.png`) |

Note on that second row: the click landed on a "Cage" entry of the shared
spot NPC, so what disappeared was the net/bait label and what stayed was the
lobster kind. The behaviour is the filter working; the exact entry that was
clicked is the cage one.

### Limits

* RuneLite compares spot *kinds*, not individual NPCs, so several spots of the
  clicked kind stay drawn - that is RuneLite's behaviour too.
* The kind is remembered per plugin run. RuneLite also clears it on a login;
  this clears it when the plugin stops, and there is no logout hook wired to it.
* The click trigger is the menu entry, so a spot clicked through a means that
  does not go through the menu would not become the current spot.

### Next

The remaining small gaps are the ones listed per plugin in `docs/PLUGINS.md`:
spot icons, minimap drawing for markers and indicators, and model outlines.
Stage 4 (WASD, farming tracker, quest helper) still needs source or data that
is not in this checkout.

## Step 64: ground markers on the minimap (2026-12-01)

### Done

* `MiniMap` now records where and how it drew itself each frame (component
  rectangle, compass angle, zoom) - `liteX`, `liteY`, `liteWidth`,
  `liteHeight`, `liteAngle`, `liteZoom`, `liteDrawnAt` - so the shell can place
  things on the map.
* `plugins/overlay/MinimapProjection.java` repeats the client's own projection
  (`MiniMap.renderMapIcon`: quarter tiles from the player, `256 / (zoom + 256)`,
  rotated by the compass, placed at the component's centre) and drops points
  outside the circle the client shows.
* `plugins/overlay/MinimapPainter.java` plus `OverlayLayer.paintMinimap()`: a
  second overlay pass for anything drawn on the map. It was needed because the
  client calls `LiteHooks.drawOverlays()` *before* `MiniMap.render`, so a mark
  drawn in the ordinary pass is painted over by the map; `LiteHooks` gained
  `drawMinimapOverlays()` and the client calls it straight after the map.
* `GroundMarkerConfig.minimap()` ("Show on minimap", on by default, RuneLite's
  option) and the minimap half of `GroundMarkerPlugin`: a 4x4 square per mark in
  the tile colour, within the same 32 tile range as the tile markers.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| A mark on the map | Marked a tile on the Karamja dock with Shift and the menu's "Mark tile": the yellow tile drew in the scene and a yellow square appeared on the minimap south-west of the player dot (`groundmarkers_minimap.png`) |
| The square follows the map | Rotating the camera with the arrow keys turned the map and the square moved with the mark, staying on the same side of the player dot (`groundmarkers_minimap_rotated.png`) |
| No minimap overlay errors | Nothing in the client log from the minimap pass |

### Notes and limits

* The square is drawn at the tile's centre on the map, so at the minimap's fixed
  scale a mark can sit under the player dot; RuneLite has the same behaviour.
* The pass is a new hook in the client (`Cs1ScriptRunner`, right after
  `MiniMap.render`). It only runs when the minimap component is drawn, which is
  every frame the HUD is up - the same condition the map itself has.
* Only ground markers use it so far; the indicators' minimap names and dots
  could take the same path later.

### Next

The same minimap path is what the NPC and player indicators are missing (their
name lists on the map), and model outlines remain the other visible gap. Stage 4
(WASD, farming tracker, quest helper) still needs source or data that is not in
this checkout.

## Step 65: indicator names on the minimap (2026-12-01)

### Done

* `NpcIndicatorsConfig.drawMinimapNames()` and
  `PlayerIndicatorsConfig.drawMinimapNames()`: RuneLite's own key name, label
  ("Draw names on minimap"), position and default (off).
* `NpcIndicatorsPlugin` and `PlayerIndicatorsPlugin` now implement
  `MinimapPainter`, register with `OverlayLayer.addMinimapPainter` in `startUp`
  and remove in `shutDown`, and draw each highlighted NPC's or player's name
  just above its dot with `MinimapProjection.project(tile)`, in the plugin's
  highlight colour. This is the same minimap pass ground markers use, so the map
  cannot paint over the text.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| NPC names on the map | With `npcindicators` enabled for "Fishing spot" at the Karamja dock, three "Fishing spot" names drew above their spot dots on the minimap, matching the names drawn over the NPCs in the scene (`npc_minimap_names.png`) |
| The option gates them | Setting "Draw names on minimap" to false and restarting removed the names and left the plain map (`npc_minimap_names_off.png`) |
| No errors | Nothing from the minimap pass in the client log |

### Notes and limits

* Player names use the same call and the same option, but were **not seen in
  game**: the headless test has a single account, and the client's player array
  only holds other players, so there was nobody to label. What is shared with
  the NPC path is the projection and the pass, both of which are shown working.
* Getting there cost a false start: this client's config group for the NPC
  plugin is its config name, `npcindicators`, not RuneLite's sidebar key
  `npchighlight`; with the old group in the config the plugin stayed off and
  drew nothing at all.
* Names of several NPCs in one place overlap, exactly as they do in RuneLite;
  there is no collision handling.
* Colours in this config are stored as plain integers, so `"#00ff00"` is
  rejected and the default is used.

### Next

Model hull/outline is the last visible gap in the indicators, and it needs the
client's model projection rather than a screen point. Stage 4 (WASD, farming
tracker, quest helper) still needs source or data that is not in this checkout.

## Step 66: right-click menu highlighting (2026-12-01)

### Done

* `NpcIndicatorsConfig.MenuHighlightStyle` (`NONE`, `LEVEL`, `NAME`, `BOTH`) and
  `highlightMenuStyle()`, with RuneLite's key name, label, description,
  position and default (`NONE`), and `NpcIndicatorsPlugin`'s `onMenuEntryAdded`
  doing RuneLite's `recolorMenuTarget`: the target is wrapped in a colour tag,
  or only its name, or only its `  (level-N)` tail. Existing tags are stripped
  first, so RT4's 20 ms menu rebuild cannot stack them.
* `PlayerIndicatorsConfig.colorPlayerMenu()` (RuneLite's key, label, default
  `true`) and the player half: a matching player's menu target is colour-tagged
  after the tags are stripped, matched through `inScene` and the same name list.
* This needs no client change: RT4's menu font already parses `<col=...>` tags
  (`Font.TAG_COL1`), and `MiniMenu` builds its own entries with them.
* **Bug fixed** in `ConfigManager`: colours were written as eight hex digits
  with alpha (`String.format("%08x", color.getRGB())`) but read back with
  `Integer.parseInt(raw, 16)`, which throws for any alpha of `0x80` or more. In
  practice every colour set in a settings panel failed to load and silently fell
  back to its default, with only an "Ignoring stored ... NumberFormatException"
  line in the log to show it. The read is now `Long.parseLong` and a cast.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| NPC menu highlight | With `npcindicators` on for "Fishing spot", style `BOTH` and the highlight colour magenta, all four `... Fishing spot` entries in the right-click menu drew magenta (`npc_menu_highlight.png`) |
| The style gates it | Setting the style to `NONE` and restarting brought the same menu back in the client's own yellow, with the same options in the same order (`npc_menu_highlight_off.png`) |
| Colour round-trip | With the `ConfigManager` fix, the magenta value survived the restart and no "Ignoring stored" line was logged |

### Notes and limits

* `LEVEL` and `NAME` cannot be told apart on these NPCs: a fishing spot's target
  has no `  (level-N)` tail, so `LEVEL` leaves the target alone and `NAME` looks
  exactly like `BOTH` there. The split logic is RuneLite's, unchanged.
* The player half was **not seen in game**: one account in the headless test, and
  the local player does not appear in its own menu.
* RuneLite's per-NPC tag colours, its separate dead-NPC menu colour and the
  friends-chat/clan rank images in player targets are not offered here.

### Next

Model hull/outline is the last part of the indicators with no counterpart, and
it needs vertex-level projection of the client's models rather than a screen
point. Stage 4 (WASD, farming tracker, quest helper) still needs source or data
that is not in this checkout.

## Step 67: ground item despawn timers (2026-12-01)

### Done

* `GroundItem` now carries the server's own lifetime: 200 ticks (120 s) of
  decay with the first 100 ticks private, read from
  `2009scape-master/Server/.../node/item/GroundItem.java` (the `200` in its
  constructors and the `> 100` privacy test) instead of RuneLite's OSRS values.
* `GroundItem.timers` are drawn by `GroundItemsOverlay` for RuneLite's
  `Despawn timer` option, which the copied config already had but nothing read:
  `TICKS` (` - 159`), `SECONDS` (` - 95.2`) and `PIE` (a 10 px sector that
  drains). The colour is RuneLite's: green while the stack is still private,
  yellow after it goes public.
* Spawn times are only recorded for stacks the client sees appear: a stack that
  was already on the ground when the region loaded has no known age, so
  `buildGroundItem` leaves `spawnTime` null for it and no timer is drawn -
  RuneLite nulls the same field for the same reason. The region-load window is
  2 s after the scene origin changes.
* `PIE` needed a small addition: the overlay layer has no arc call, so the sector
  is filled as a polygon built from its own outline points
  (`drawTimerPie`).
* A debug flag, `-D9lite.debugGroundItemTimersAll=true`, treats every spawn as a
  live one. Without it the countdown cannot be checked without first dropping an
  item by hand, and the drop menu could not be driven in the headless setup.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Stacks that were already there get no timer | With `Despawn timer` set to seconds and the flag off, the mine's items drew plain `Water rune (HA: 30 gp)`-style labels with no ` - ` suffix at all, because they were on the ground when the region loaded (`ground_item_despawn_timer_off.png`) |
| Ticks countdown | With the flag on at the Al Kharid mine, `Water rune (HA: 10 gp) - 159` drew in green (`ground_item_despawn_timer.png`) |
| It counts and changes colour | Sixty seconds later the same label read `- 58` in yellow - both the count and RuneLite's private->public colour switch (`ground_item_despawn_timer_public.png`) |
| It stops at zero | A minute after that the labels were back to plain name and price, with no negative or stale numbers (`ground_item_despawn_timer_expired.png`) |
| Seconds and pie modes | `SECONDS` drew `- 97.2` then `- 36.2`; `PIE` drew a small green sector to the left of each label (`ground_item_despawn_pie.png`) |

### Notes and limits

* A real player drop was **not observed**: driving the inventory's right-click
  menu in the headless client kept landing on the sidebar's own menu, so the
  countdown was shown with the debug flag, which only changes whether a spawn
  time is recorded. What the flag skips is the "was this stack already here"
  test, not the timer itself.
* The mine's auto-spawned water runes outlived their countdown, so the 200 tick
  figure is the server's decay for dropped and looted stacks, not for map
  spawns. That is exactly why map-load stacks are excluded by default.
* The timer is drawn next to the label rather than as RuneLite's separate text
  component; at these font sizes it reads the same but it shares the label's
  shadow instead of having its own outline option.
* Nothing is shown for items whose spawn was missed (picked up mid-stack, or
  already present), and RuneLite's `Tick`-based ownership rules do not exist
  here because 2009scape's item protocol sends no ownership.

### Next

Model hull/outline stays the last indicator feature with no counterpart, since
it needs vertex-level projection. Stage 4 (WASD, farming tracker, quest helper)
still needs source or data that is not in this checkout.

## Step 68: model hull outlines (2026-12-01)

### Done

* `client/rt4/LiteModelHull.java`: the client's own vertex projection, repeated
  over every vertex of an actor's model, reduced to a convex hull. It follows
  `SoftwareModel.render`'s transform exactly (orientation rotate, the three
  scene offsets, camera yaw, camera pitch, then `(v << 9) / depth` around
  `Rasteriser.centerX/Y`), and works off `SoftwareModel`'s and `GlModel`'s public
  vertex arrays. 9Lite code; nothing copied.
* `LiteHooks.modelDrawn(entity, model, orientation, sceneX, sceneZ, sceneY,
  sinPitch, cosPitch, sinYaw, cosYaw)` - one new hook, called from
  `Npc.render` after the body has been leaned and aligned, and from
  `Player.render` with the same arguments `Model.render` is called with.
* `OverlayLayer` collects one hull per entity per frame (`clearModelHulls` runs
  from the existing pre-scene hook, `hullFor(entity)` reads it back) and only
  computes them while a plugin has registered with `addHullConsumer`, so the
  per-frame cost is zero when the indicators are off.
* `OverlayGraphics.drawPolygon(int[] points, Color)` outlines the hull; the NPC
  and player indicators draw it in their highlight colour, which is RuneLite's
  behaviour for both plugins (neither has a hull toggle).

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| NPC outlines | With `npcindicators` matching "Cow", every cow near the Lumbridge cow field was outlined in red and the outline traced its body, not a box; cows at different distances were each outlined on their own (`npc_indicator_model_outline.png`, `npc_indicator_model_outline_far.png`) |
| Close models | The first run drew one screen-spanning polygon for a cow standing next to the player. Vertices just past the near plane project thousands of pixels away; skipping anything nearer than the client's own near plane (50) fixed it, and the close cows now outline tightly (`npc_indicator_model_outline.png`) |
| Nothing else moved | Ground item labels, the scene and the mouse menu behaved as before in the same session |

### Notes and limits

* The player indicators use the same call, but **no second player** was available
  in the headless setup, so a player's own outline was not seen.
* The client ran in software mode (no JOGL lines in the log), so the
  `SoftwareModel` path is the verified one. `LiteModelHull` also reads
  `GlModel`'s vertices, but HD was **not** run: the hull there is unverified.
* Vertices closer than the near plane are dropped, so a model filling the camera
  can lose its outline instead of drawing a stretched one.
* The hull is the convex hull of the model's vertices, as RuneLite's is, so
  concave details (an arm against the body) are bridged. It also ignores the
  per-face culling RuneLite's injected client applies, so it can enclose a few
  pixels the model does not cover.
* Still open in the indicators: the NPC respawn timer and the pet filter, and
  the interact highlight's own model outlines, which could now reuse this hook.

### Next

The interact highlight's outlines and the NPC respawn timer are the two remaining
indicator pieces; both are small now that hulls exist. Stage 4 (WASD, farming
tracker, quest helper) still needs source or data that is not in this checkout.

## Step 69: interact highlight model outlines (2026-12-01)

### Done

* The interact highlight now outlines an NPC's model as well as its tile, using
  the hulls added in step 68 (`overlayLayer.hullFor`), in the same per-state
  colours: yellow while the cursor is on it, red for the interaction that just
  started.
* The hull also answers the question the client's menu cannot: which NPC. The
  menu only carries an action type, so a point-in-polygon test over the hulls of
  the NPCs drawn this frame picks the entity. That is `hoveredNpcs()`, and it is
  what the click path records too.
* The plugin registers as a hull consumer only while it runs, so the projection
  cost stays zero with it off.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| Hover | With the cursor over a cow ("Attack Cow (level: 2)" as the top menu entry) the cow's hull was outlined in yellow along with its tile (`interact_highlight_npc_hover_hull.png`) |
| Interact | Choosing "Talk-to Gillie Groats" from the right-click menu outlined her model in red for the 10 s window, and the hook logged `kind=NPC type=NPC_FIRST_OPTION` with an NPC resolved from the hull (`interact_highlight_npc_interact_hull.png`) |
| Nothing else moved | The tile highlights, the object/item hover tiles and the menu behaved as before in the same session |

### Notes and limits

* Objects and items still get tiles only: they have no model hull, so an object
  or item outline would need the scene's own object geometry.
* The click is matched by re-testing the hull under the cursor at click time, so
  a target that has already moved off the cursor is not highlighted. That is why
  the moving cows were hard to click in this test and the stationary milkmaid
  was used for the interact shot.
* Players are not covered: the client's player menu actions are not mapped to the
  interact kinds, so two players could not be told apart.
* The hull is the model's convex hull, as in step 68, so it can bridge a gap
  between a held prop and the body.

### Next

The NPC respawn timer is the last unbuilt piece of the NPC indicators. Stage 4
(WASD, farming tracker, quest helper) still needs source or data that is not in
this checkout.

## Step 70: NPC respawn timers (2026-12-01)

### Done

* RuneLite's **Show respawn timer** is in the NPC indicators with its own key,
  name, description and default (`showRespawnTimer`, off).
* `plugins/npchighlight/NpcRespawns.java` turns the client's NPC events into a
  countdown on the tile a tagged NPC died on. RuneLite knows the respawn time
  from the client and ties a respawn to a death by the NPC's index; this client
  has neither, so the tracker uses what it can see:
  * A despawn inside 15 tiles of the player is a **candidate**. 2009scape only
    renders NPCs within 15 tiles (`MapDistance.RENDERING`), so anything further
    out is leaving the scene.
  * The candidate waits one game tick. If the NPC is back by then it was a map
    or region rebuild, not a death.
  * A confirmed death draws its tile in the highlight colour and its remaining
    time in white: RuneLite's `#0.0` countdown once the NPC's own respawn time
    has been seen, and an `Ns` count-up until then.
  * The respawn ends the countdown and stores how long it took **per NPC id**, so
    every later death of that NPC counts down straight away.
* Guards against false deaths: the tracker wipes itself when the scene origin
  moves, when the player jumps more than 8 tiles between ticks (a teleport drops
  every NPC around them), and for three ticks after login or a game-state change
  (the login scene pushes a batch of NPCs out and a fresh batch in).
* `OverlayPainter` gained `paintOrder()` (0 before 1) and the NPC indicators
  paint last, so a countdown on a tile with drops on it is not hidden behind the
  ground item labels - RuneLite draws NPC highlights above them too.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| Death starts a timer | Kill (`::1hit`) a tagged cow at three tiles: its tile is outlined and a white `2.2` counts down from the learned respawn time (`docs/screenshots/npc_respawn_timer.png`) |
| First death counts up | A tagged cow whose id had no measured cycle drew `3s`, `16s`, `22s` as the seconds passed |
| Countdown after a cycle | Once the cow had respawned and died again the same tile counted down (`4.4`, `2.2`) instead of up |
| Respawn clears it | The tile and its number disappear when the cow comes back |
| Untagged NPCs | Killing a dairy cow (id 1767) - not on the name list - drew nothing |
| Login | No timers after logging in (an earlier build drew two from the login scene) |
| Teleport | After the jump guard, `::tele` no longer leaves count-ups behind (an earlier build drew `18s` and `32` where NPCs had been dropped by the teleport) |
| Paint order | With ground item labels on the same tile the countdown is still readable (`npc_respawn_timer.png`) |

### Notes and limits

* The pet filter is the one NPC indicator option still not offered: RuneLite asks
  the NPC definition whether it is a follower, and the 2009 cache this client
  reads carries no such flag (`NpcType` has no equivalent of `isFollower`), so a
  pet cannot be told from any other NPC.
* The first death of an NPC id can only count up, because 2009scape sends no
  respawn time; from the second death on it is a countdown.
* A tagged NPC that despawns without dying (walking out of the render distance
  just as it is killed, or an NPC the server removes) can look like a death. The
  15-tile rule and the one-tick confirmation make that rare, and an unconfirmed
  count-up expires after five minutes.
* Hulls for NPCs standing right next to the camera still project very wide, as
  convex hulls of near-camera vertices do; that is step 68's behaviour, not new.

### Next

Players in the interact highlight (the client's player menu actions are not
mapped to its kinds) and Stage 4 (WASD, farming tracker, quest helper), which
still needs source or data that is not in this checkout.
## Step 71: players in the interact highlight (2026-12-01)

### Done

* The interact highlight's **Players** section, with RuneLite's keys, names,
  descriptions, section order and default colours (`playerShowHover`,
  `playerShowInteract`, `playerHoverHighlightColor` cyan,
  `playerInteractHighlightColor` red). Objects and Items moved down one section
  to match RuneLite's order.
* `Rt4EventBridge.menuAction` now maps the client's player action codes, which
  had stayed `UNKNOWN`: attack (30), follow (31), trade (29), request assist (37)
  and the fifth option (57) to RuneLite's `PLAYER_FIRST_OPTION` through
  `PLAYER_FIFTH_OPTION`. Without that a player clicked in the menu was not a
  player to the shell at all.
* `InteractHighlightPlugin` treats players like NPCs: the client's menu says the
  cursor is over a player, and the hull under the cursor says *which* player, as
  it already did for NPCs. The player's own body is skipped, as RuneLite skips
  it, and a clicked player is outlined for the same 10 s window as an NPC.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| Hover | With the cursor over another player the menu's default action was a player action and the hover outline drew in the Players section's cyan - a tile outline at the cursor (`docs/screenshots/interact_highlight_player_hover.png`) |
| Menu | Right-clicking a player lists "Walk here / Lookup / Follow / Trade with / Req Assist / Cancel", all player actions |
| Interact | Choosing "Follow" from that menu drew the red interact outline on the clicked tile (`docs/screenshots/interact_highlight_player_interact.png`) |

### Notes and limits

* The red **model** outline did not appear on that click: the hull under the
  cursor did not resolve to the player at that spot, so only the tile was drawn.
  The click path needs the hull to contain the cursor (that is how this client
  names the entity), and the hull is the coarse convex hull of step 68 - for a
  player standing behind the scenery at the edge of the viewport it lands off the
  body. Same behaviour the NPC side shows close to the camera; not new.
* Two clients were started to get a controlled second player, but the login
  screen's username field ignores xdotool's synthesised keys under the bare Xvfb
  display (no window manager, so no focus follows the second window), so the
  second account never logged in. The test used the players the local server
  already had in the world instead.
* Player hover still has no colour of its own for attack - RuneLite's
  "NPC attack hover"/"attack" colours are not offered here (the client's menu
  gives no attack state for NPCs either).

### Next

The hull projection is the thing to look at next: it is what the interact
highlight uses to name an entity, and at close range or at the edge of the
viewport it lands beside the model instead of on it.
## Step 72: WASD movement (2026-12-01)

### Done

* **W, A, S and D walk**, in the direction they point on the screen, so the keys
  follow the camera as it turns. RuneLite has no core plugin for this - the
  plugin-hub "WASD Movement" plugin is the behavioural reference, and its source
  is not in this checkout, so this is 9Lite code written against the client's own
  walk.
* `rt4/WalkKeys` (core): the screen direction is turned into a world direction
  with the renderer's own yaw rotation (the inverse of what `SoftwareModel`
  applies with the sine and cosine of `Camera.cameraYaw`), the dominant axis is
  kept unless diagonals are on, and the neighbouring tile is handed to
  `MiniMenu.setWalkDestination` - the same entry a left-click on a tile uses, so
  the normal path search and the normal walk packets do the rest. Nothing of its
  own is sent.
* `plugins/movement/MovementPlugin` and `MovementConfig` (RuneLite's plugin shell,
  9Lite config): the listener tracks which movement keys are held, so two keys
  walk diagonally when **Diagonal movement** is on, and auto-repeat walks on
  while a key is held. It swallows a key only when a walk actually started, so
  the login screen, the chat line and dialogs keep theirs.
* It registers before Key Remapping (both want W/A/S/D). While it is enabled the
  camera is turned with the arrow keys, the wheel and the middle button, which is
  what RuneLite's hub plugin does to Key Remapping as well.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| W walks | Three presses of W walked the player away from the camera: the scene scrolled and the compass did not turn, so the camera was not rotating (`docs/screenshots/wasd_walk_before.png`, `..._after.png`) |
| Camera-relative | With the camera turned about 50 degrees, D still scrolled the view horizontally rather than at the camera's angle, and the compass stayed put - the movement follows the camera, not the world axes |
| Chat keeps its keys | Enter then "wasd" put `testster12: wasd` in the chat line and the player did not move (`docs/screenshots/wasd_chat_typing.png`); Escape restored the "Press Enter to Chat..." prompt and D walked again |
| No camera rotation on WASD | Before the guard below was fixed, W turned the camera (Key Remapping's WASD remap); after it, W walks and the camera stays still |

### Notes and limits

* **Bug found while testing:** the first version refused to walk whenever
  `ChatInput.isFocused()` was true, and that is true while the chat line shows
  "Press Enter to Chat..." as well as while typing. Every key fell through to
  Key Remapping, which turned the camera - which looks like walking in a
  screenshot, and was mistaken for it once here. The guard is now Key
  Remapping's own test, `isFocused() && !isLocked()`.
* One step per key event: a held key walks at the operating system's key-repeat
  rate, not at a steady speed. Holding W on a slow-repeat desktop will feel
  stuttery compared with clicking.
* A blocked destination is not special-cased: the path search simply finds no
  route and the player stands still.
* Not exercised: **Diagonal movement** (needs two keys held at once, which
  `xdotool key` does not do), the login screen, and Ctrl/Alt being held.
* The plugin is off until it is enabled in `liteplugins`; with it on, Key
  Remapping's WASD-to-camera alias no longer fires.

### Next

What is left of the requested set is the rest of Stage 4: the farming tracker
(2009scape patch varbits have to be re-derived) and the quest helper (needs a
quest database that is not in this repo).
## Step 73: farming tracker, first slice (2026-12-01)

### Done

* A **Farming** overlay: every patch whose varbit says something is planted, with
  the crop and the time to full growth, drawn as the same top-left panel the
  woodcutting, mining and fishing sessions use. Ready crops are green, diseased
  ones red, and with **Show weedy patches** on the weedy and empty patches are
  listed after the planted ones (capped at 14 lines, so a farm of weeds cannot
  push a real crop off the panel).
* The varbit read was the missing piece: `Rt4ClientAdapter.getVarbitValue` was a
  stub returning 0. It now returns `VarpDomain.getVarbit(id)`, the decode the
  client already does for its own scripts and for multi-loc/multi-NPC varps.
* `plugins/farming/FarmingData` is a generated data table, not copied code: 45
  patches (name, varbit, kind), 69 crops (first state, stages, kind) and the
  minutes one stage takes per kind, read out of 2009scape's farming source in the
  read-only server tree (`FarmingPatch.kt`, `Plantable.kt`, `PatchType.kt`). A
  patch holds `firstState + stage`, so the time left is
  `(stages - stage) x stageMinutes(kind)`.
* Flags: 2009scape sets bit `0x80` for diseased and `0x40` for watered **and**
  dead. Crop state numbers can themselves have those bits set (kwuarm is 68), so
  the plain reading is tried first and the flags only after it.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` and `:client:compileJava` | BUILD SUCCESSFUL |
| Reading varbits | Standing at the Falador farm, the panel listed the weedy patches by name: Al Kharid cactus, the Ardougne allotments, bush, flower and herb patches, Brimhaven fruit tree, Catherby's allotments and flower patch (`docs/screenshots/farming_tracker.png`) |
| A crop with a countdown | `::setvarbit 708 6` (a potato at its first state in the south Falador allotment) put "S Falador Allotment NW - Potato seed (40m)" at the top: 4 stages x 10 minutes |
| Later stage | `::setvarbit 708 9` showed "(10m)", one stage left |
| Ready | `::setvarbit 708 10` showed "(ready)" in green (`docs/screenshots/farming_tracker_ready.png`) |
| Diseased | `::setvarbit 708 138` (the ready state with the disease bit) showed "(diseased)" in red |

### Notes and limits

* The patch states in this test were set with the server's `::setvarbit`, not by
  planting: the mapping and the panel are verified, but a real planting season
  was not watched, so the countdown is not compared against a natural growth.
* 2009scape syncs growth to five-minute boundaries, so a stage can arrive up to
  about four minutes early; the countdown is approximate to that.
* Watered and dead share a bit, so neither is shown - a dead patch reads as
  watered, or as its plain state when the crop's numbers have that bit.
* A watered crop whose own state number has the watered bit set reads as unwatered
  (kwuarm at 68, for example): the plain reading wins, which keeps the crop
  right at the cost of the flag.
* Not ported yet: RuneLite's attunement (it only tracks patches you clicked),
  compost and protection payments, the check-health state of trees, fruit-tree
  stumps and chopped states (these show as "State N" when weedy patches are on),
  and RuneLite's sidebar panel form - the information is drawn in the game view
  for now.

### Next

The last item in the requested set is the quest helper, which needs a quest
database that is not in this checkout; the remaining farming pieces above are
the smaller work.
## Step 74: farming trees, bushes and their states after growth (2026-12-01)

### Done

* **Trees are checked, not picked.** At its last growing stage a tree, bush, fruit
  tree, spirit tree, cactus or calquat now reads "(check health)" in green
  instead of "(ready)" - 2009scape's `checkablePatches` list decides which, and
  the check is the secateurs stage RuneLite also labels that way.
* **The states past the last growth stage** are labelled rather than dropped:
  2009scape puts a tree's choppable state one past its check-health state and the
  stump one past that, and a chopped fruit tree sits at `firstState + 25`. So a
  tree reads "(grown)" in green when it can be chopped and "(stump, regrows)"
  after, and a fruit tree reads "(chopped, regrows)".
* `FarmingData` grew the two lookups this needs (`checkable(kind)`,
  `parseGrown(kind, raw)`); the plugin decides the wording. Before this a grown
  tree showed "ready" and a chopped one vanished from the panel.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Check health | `::setvarbit 701 12` (an oak at its last growing stage in the north Falador tree patch) read "N Falador Tree - Oak sapling (check health)" in green |
| Grown | `::setvarbit 701 13` read "(grown)" in green |
| Stump | `::setvarbit 701 14` read "(stump, regrows)" |
| Chopped fruit tree | `::setvarbit 704 97` (an orange tree at `firstState + 25`) read "Gnome Stronghold Fruit Tree - Orange tree sapling (chopped, regrows)"; both lines fit the panel (`docs/screenshots/farming_tracker_trees.png`) |

### Notes and limits

* Set with the server's `::setvarbit` again: the states and wording are verified,
  but no tree was grown or chopped in the test.
* Stumps and chopped fruit trees have no countdown: the regrow time is not in the
  data read from the server, and 2009scape regrows them on its own five-minute
  cycle.
* Bushes, cacti and calquats keep harvesting past the check-health state on a
  cycle 2009scape models with its own counters; those states are not labelled (a
  weedy-patches-on build shows them as "state N").
* Attunement, compost and protection payments are still not ported, and the panel
  is still in the game view rather than the sidebar.

### Next

The remaining farming pieces above, or the quest helper (which needs a quest
database this checkout does not have).
## Step 75: farming moves into a sidebar panel (2026-12-01)

### Done

* **RuneLite's placement.** Farming lives in the sidebar (RuneLite's Time Tracking
  tab), not in the game view, and 2009scape has no farming overlay to port. The
  in-game panel is gone; `FarmingPanel` is a `PluginPanel` in the sidebar, and the
  plugin is now just its owner - it has a navigation button like Loot Tracker and
  the XP tracker, and appears in the plugin list with them.
* **Rows read as two lines**, the patch name above and the state below in its
  colour (green for ready/check health/grown, red for diseased, grey for weeds
  and empty). At 225 pixels a single line ellipsised the part that matters
  ("Potato seed (40..."), which is how the first build of the panel looked.
* **Rebuilt on a timer** (every two seconds): growth is the server's five-minute
  cycle and nothing in the client fires an event when a stage passes, so the
  panel redraws itself rather than waiting for one. A settings change is just
  another rebuild, so the config row now refreshes the panel directly.
* `refresh()` does nothing until the varbit table is loaded (`VarbitTypeList.archive`).
  Building the panel at startup read varbits before the cache was in and threw a
  NullPointerException on the event thread - seen in the first build's log.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Sidebar entry | Opening the sidebar showed a third plugin button next to Plugins, Loot Tracker and the XP tracker; clicking it opened the farming list |
| Rows | `::setvarbit 704 97`, `701 12`, `708 6`, `709 9` gave "Gnome Stronghold Fruit Tree / Orange tree sapling (chopped, regrows)", "N Falador Tree / Oak sapling (check health)" in green, "S Falador Allotment NW / Potato seed (40m)" and "S Falador Allotment SE / Potato seed (10m)"; all text fits (`docs/screenshots/farming_panel.png`) |
| Client log | No farming exception after the guard (the only exceptions in the log are the headless box's missing audio lines) |

### Notes and limits

* The list is not sorted into RuneLite's region pages: it still shows every patch
  with something in it, anywhere in the world, growing first and then idle.
* Not tried in the panel: the `showWeedyPatches` toggle end to end, a patch
  actually growing through a stage while the panel is open (the states were set
  with `::setvarbit` again), and clock behaviour across a logout.
* Compost, protection payments and RuneLite's "next growth tick" header are still
  not ported.

### Next

Farming attunement/compost, or the quest helper (still blocked on a quest
database this checkout does not have).
## Step 76: Boosts Information (2026-12-01)

### Done

* **A new plugin from RuneLite's set: `boosts`.** RuneLite's `BoostsPlugin` and
  `BoostsOverlay` are the reference; nothing is copied. The client already sends
  each skill's base and boosted level (`LiteHooks.statChanged` ->
  `StatChanged(skill, xp, level, boostedLevel)`), which is everything the plugin
  needs, so it is written from scratch the way the other 9Lite plugins are.
* **RuneLite's decay rule.** A boosted skill loses one point every 100 game ticks
  (60 s at this server's 600 ms tick), and the countdown restarts when
  `StatChanged` reports a level one lower - one higher starts the restoration
  countdown for a drained skill. RuneLite's Preserve-prayer branch (150 ticks) is
  left out: 2009scape has no Preserve prayer.
* **The panel is RuneLite's layout**, in the top left with the other overlay
  panels: "Next + restore in 41s" and "Next - restore in 60s" for the two
  countdowns, then one line per boosted skill with the level coloured green,
  yellow at or under the boost threshold (default 30) and red for a drain, read as
  "76/70" or, with Show relative boosts, "+6". Display boosts narrows the list to
  combat, non-combat or both.
* **All five settings exist** (`boosts` group): Display boosts (None/Combat/
  Non-combat/Both), Show relative boosts, Next buff change and Next debuff change
  (Never/Boosted/Always), and Boost threshold. RuneLite's infoboxes, compact
  display and threshold notification are not ported.
* `9lite.debugBoosts` prints every stat update, the same debug switch the fishing
  plugin carries.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Boost shown | `::item 2428` (an attack potion) and drinking it on an account at base 70 read "Boosts: ATTACK 79/70" and drew "Attack 79/70" in green in the top left (`docs/screenshots/boosts_panel.png`) |
| Decay | The server restored a point a minute later: the log showed "ATTACK 78/70", then "77/70", then "76/70", and the panel followed while turning yellow (boost 6 is under the threshold of 30) |
| Countdowns | "Next + restore in 41s" appeared after the first decay and wound down; "Next - restore in 60s" after the level went back up by one |

### Notes and limits

* The pixels were read from screenshots, so a clean shot needed the mouse off the
  3D view: the client draws its "Walk here" hover text over the first panel line
  while the cursor is over the scene.
* "Next - restore in" keeps rolling at 60s rather than disappearing, which is what
  RuneLite's ALWAYS mode does - the "Boosted" and "Never" modes were not exercised.
* The drain case (a skill below its base, red) was not produced: no drain was
  applied to the test account. The colour rule is in the code, not seen.
* The settings panel lists the five options but was not clicked through.

### Next

Farming's remaining pieces (attunement, region pages, compost), or the quest
helper (still blocked on a quest database this checkout does not have).
## Step 77: Idle Notifier (2026-12-01)

### Done

* **Another plugin from RuneLite's set: `idlenotifier`.** Written from scratch
  against RuneLite's `IdleNotifierPlugin` behaviour, like the other 9Lite
  plugins. It notifies once - in the same top-right box the woodcutting
  bird-nest notice uses - with RuneLite's own words, "You are now idle!", after
  the player has been idle for the configured delay, and re-arms as soon as the
  player does something.
* **What counts as doing something** is what this client can see: the local
  player's animation id changing (skilling, fighting), the player's fine position
  changing (walking, teleporting) and a stat update (an action that gained
  experience). Movement had to be added: a standing player's animation is -1 and
  walking does not always give it an id this client reports, so an animation-only
  check left the notifier armed for the rest of the session after its first
  notice - seen in the log ("idleFor" kept climbing after a walk click).
* **Two settings** (`idlenotifier` group), named after RuneLite's: **Idle
  animation notifications** (on) and **Idle notification delay** (5000 ms, range
  1-600 s). RuneLite types the switch as a `Notification` (tray/sound/flash);
  9Lite has one channel, so it is a boolean.
* `9lite.debugIdle` prints the idle clock every twenty ticks.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Idle notice | After logging in and standing still with the delay set to 3000 ms, the box read "9Lite / You are now idle!" at the top right of the game view (`docs/screenshots/idle_notifier.png`); the log showed `idleFor=12591 notified=true` |
| Re-arming | After a click that moved the player the log dropped to `idleFor=7809 notified=true` - the clock restarted and a second notice was posted instead of the notifier staying silent for the session |

### Notes and limits

* RuneLite's other branches are not ported: idle logout warning, six-hour logout,
  low hitpoints, low prayer, energy, oxygen, special attack, and the
  interaction-idle branch (which needs to know when a combat interaction ends).
  None of those states is exposed by this client, and they are left out rather
  than faked.
* Not tried: the notice with the plugin switched off mid-idle, and a delay
  longer than the 3 s the test used (the setting was exercised through
  `client/9lite-config.json`, not the settings panel).
* The delayed notice can be missed on screen: it lives five seconds, and the
  client draws its own hover text over that corner while the cursor is over the
  scene.

### Next

Farming's remaining pieces (attunement, region pages, compost), or the quest
helper (still blocked on a quest database this checkout does not have).
## Step 78: compost bins in the farming panel (2026-12-01)

### Done

* **The four compost bins are in the farming panel**, after the patches, which is
  where RuneLite keeps them. The varbits and their encoding are 2009scape's own:
  `CompostBins.kt` gives Falador 740, Catherby 741, Port Phasmatys 742 and
  Ardougne 743, and `CompostBin.updateBit` is the encoding read here - 0 empty,
  0x40 closed and rotting, 0x80 tomatoes, 0x20 supercompost, and the low five
  bits the number of items in the bin.
* **Rows read "Filling 7/15", "Rotting", "Ready (supercompost)" and
  "Ready (tomatoes)"**, the ready ones in green. An empty bin is not listed, and
  a panel with nothing in it still shows the "Nothing planted." box - the empty
  check now asks the bins too.
* There is **no countdown** on a rotting bin: the server picks a rot time between
  35 and 50 minutes and never sends it, so the row says "Rotting" rather than
  inventing a time the way a fixed guess would.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| States | `::setvarbit 740 7`, `741 47`, `742 64`, `743 143` showed "Falador compost bin / Filling 7/15", "Catherby compost bin / Ready (supercompost)" in green, "Port Phasmatys compost bin / Rotting", "Ardougne compost bin / Ready (tomatoes)" in green, under "S Falador Allotment NW / Potato seed (40m)" (`docs/screenshots/farming_compost_bins.png`) |
| Empty | `::setvarbit 740 0` dropped the Falador row on the next refresh |

### Notes and limits

* Set with `::setvarbit`, as the other farming steps were: the encoding and wording
  are verified, but no bin was actually filled, closed or emptied in the test.
* "Filling 15/15" and "Ready" are the same varbit value in 2009scape: a bin that
  is full but still open and a bin whose compost is done both read 15, and the
  server's own `isFinished` flag is not sent. The row therefore says "Ready" for
  14 and 15, which is right for a finished bin and premature for a full open one.
* Compost and protection payments on the *patches* are still not shown: those live
  in the server's patch objects, not in a varbit.

### Next

Farming's region pages (only the patches around you), or the quest helper (still
blocked on a quest database this checkout does not have).
## Step 79: Notes panel (2026-12-01)

### Done

* **RuneLite's Notes plugin**, which is a sidebar panel and nothing else: one text
  area filling the panel, line wrapping on, the text loaded from the `notes`
  config group when the panel is built and written back to it when the editor
  loses focus, exactly as RuneLite's `NotesPanel` saves. The key is RuneLite's own
  (`notesData`), so the text sits in the config file the same way.
* **ctrl+Z / ctrl+Y undo and redo**, with RuneLite's 500-edit limit (its reason:
  the default 100 only undoes about a sentence).
* **Its own sidebar icon**: RuneLite's `notes_icon.png` (20x17), copied and
  recorded in `docs/THIRD_PARTY.md`, so the button is RuneLite's note-and-pen
  rather than another generic plug. It is the fifth button, after Configuration,
  Plugins, Farming and Loot Tracker.
* Built unwrapped with its own scroll pane, so a long note scrolls inside the
  panel instead of pushing the sidebar down; RuneLite reparents its panel into
  the sidebar to get a full-height editor instead.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava` | BUILD SUCCESSFUL |
| Panel | Sidebar showed the notes button (a pen over paper) and clicking it opened an empty text box |
| Typing and saving | Typing "Farming notes", a second line "plant ranarr at Falador" and "Next: herb run in 40m" and then clicking the game (focus loss) wrote `{'notesData': 'Farming notes\n\n  plant ranarr at Falador\n\nNext: herb run in 40m'}` to `client/9lite-config.json` |
| Persistence | The client was restarted and logged in again; opening the panel showed the same three lines (`docs/screenshots/notes_panel.png`) |

### Notes and limits

* Typing was done with `xdotool type` against the panel, so the check covers a
  simple note only - long notes that need the inner scroll pane, ctrl+Z/ctrl+Y and
  the tab-indent behaviour were not exercised.
* The panel was reached by clicking the fifth sidebar button, not by the plugin
  list; the plugin's row there was not opened.
* RuneLite saves on focus loss as well; the plugin additionally saves when it is
  switched off, so a note typed and then disabled is not lost.

### Next

Farming's region pages (only the patches around you), or the quest helper (still
blocked on a quest database this checkout does not have).
## Step 80: Market prices in game (2026-12-01)

### Done

* **The price table baked in**: `python3 tools/gen_prices.py` wrote 7,323 prices
  from the local 2009scape Grand Exchange database to
  `shell/src/main/resources/net/runelite/client/item/prices.json` (git ignored,
  as `THIRD_PARTY.md` records). Nothing is fetched at runtime.
* **One value rule**: `ItemPrices.value` is the market price, with the
  high-alchemy value as the fallback for an item the table does not know. The
  loot record's total and each row's value in the loot panel use it, so a pickup
  is now worth its GE price instead of its alchemy value. The ground items
  plugin already carried both numbers (`gePrice` and `haPrice` from the same
  `ItemPrices` calls), so it needed no change: with no table its GE price was 0.
* **RuneLite's Loot Tracker icon**: `plugins/loottracker/panel_icon.png` (20x20,
  41 colours, RuneLite's money bag) is copied into the shell resources and named
  by the 9Lite loot tracker's `@PluginDescriptor(icon = ...)`, so the sidebar
  button is RuneLite's own artwork. Recorded in `docs/THIRD_PARTY.md`, which now
  lists four icons.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava :client:compileJava` | BUILD SUCCESSFUL |
| No price-loading complaint | `client9.log` had no "bundled item prices ignored" line, i.e. the table parsed |
| Ground label | `::item 4151` was dropped; its label read "Abyssal whip (GE: 72.0k gp) (HA: 72.0k gp)", the 72,001 gp the table holds, where GE was 0 gp before the table existed |
| Loot value | Picking that stack up (`Take Rune full helm` after `::item 1163`) put "1 x Rune full helm (21,120 gp)" under "Loot 02:37:55 / 21,120 gp", the table's 21,120 gp rather than the 21.1k gp high-alchemy value (`docs/screenshots/loot_ge_prices.png`) |
| Sidebar icon | The Loot Tracker button drew RuneLite's money bag instead of the drawn plug |

### Notes and limits

* The prices are the local server's snapshot taken on 2026-12-01, so they are
  right for this checkout's Grand Exchange and go stale as it trades. Re-running
  `tools/gen_prices.py` refreshes them; the file stays out of git, so a stock
  clone still prices by high alchemy (with market prices only after running the
  tool).
* An item with no market price, or one priced 0, still values by high alchemy;
  that is the generator's and `ItemPrices`' rule, not a per-plugin choice.
* RuneLite has no `timetracking` panel icon in this checkout, so the Farming
  button keeps the drawn plug.
* The two overrides used while testing (`ip_address` 127.0.0.1 and the test
  character) were reverted; `client/config.json` is back to `192.168.0.16` and
  `client/9lite-config.json` holds only `liteplugins.grounditems`.

### Next

Farming's region pages (only the patches around you), or the quest helper (still
blocked on a quest database this checkout does not have).

## Step 81 - GPU plugin: draw distance, extended scene, fog off (2026-12-01)

RuneLite's GPU plugin owns the draw distance and the fog; 9Lite's Graphics
plugin did not offer either. It is now named **GPU** and has three new settings
on the `graphics` group:

| Setting | Default | What it does |
|---|---|---|
| Draw distance | 75 tiles | `GlobalConfig.setDrawDistance` sets the far plane the HD renderer projects with and the range the fog fades over. Read every frame, so a change is live. |
| Extended draw distance | on | `GlobalConfig.EXTENDED_SCENE` makes the scene load cull at 75 tiles instead of at the draw distance, so the whole 104 x 104 scene is considered. Read when the scene loads (`SceneGraph.init`), because the visibility grid is sized then. |
| Remove fog | on | `GlobalConfig.FOG_DISABLED` forces the fog off in `GlRenderer.setFogEnabled`, which every caller (the scene, the in-game fog option and a region's atmosphere) goes through. It also sets `Preferences.fogEnabled` false so the graphics menu and the scripts agree. |

The scene the server sends is always 104 x 104 tiles, so 52 tiles is the
straight-ahead limit from the middle of it and 73 tiles clears the corners.
That is the hard ceiling without terrain loaded from the cache beyond the scene;
raising the number further only widens the far plane. `FogManager.invalidateFog`
drops the cached fog parameters so a distance change is not left behind by the
driver's old range.

### Seen

| Check | Result |
|---|---|
| `:shell:compileJava :client:compileJava` | BUILD SUCCESSFUL |
| Real GPU | The client started in HD on the NVIDIA adapter (`glxinfo`: direct rendering, NVIDIA), `MSAA: driver offers 2,4,8 samples` and `MSAA: requested 4x, granted 4x`, and the login screen rendered at 2560 x 1366 with no fog haze (`docs/screenshots/gpu_hd_login.png`) |
| Settings applied | `client9.log` printed `GPU: draw distance 75 tiles, extended scene true, fog off`, and the in-game Graphics Options menu showed **Fog: Off** |
| `docs/PROGRESS.md` build check | The software (Xvfb) client started with the plugin on and no new exception in `client9.log` |

### Notes and limits

* Extended draw distance is applied at the next scene load, like RuneLite's own
  option; the draw distance and fog take effect immediately.
* Terrain past the 104 x 104 scene would need the client to read extra map
  squares from the cache and build them itself. That is a separate, much larger
  piece of work; nothing in this step pretends to do it.

## Step 82 - Seven more plugins (2026-12-01)

Added, each with its own `@ConfigGroup` and descriptor:

| Plugin | Id | What it does |
|---|---|---|
| Menu Entry Swapper | `menuentryswapper` | The options listed in **Left-click options** (default `Bank,Trade`) become the left-click action when they are on the menu. The bridge's `PostMenuSort` hook swaps the chosen row with the top row, moving every one of RT4's menu arrays together, so the entry keeps its action, target, key and arguments. |
| Chat Filter | `chatfilter` | **Filtered words** (comma separated, whole word, case-insensitive) drop a chat line before it reaches the chat box. The client asks `LiteHooks.suppressChat` from `Chat.add`; `LiteChatFilters` carries the answer to the plugin. Player chat only unless **Filter game messages** is on. |
| Chat Notifications | `chatnotifications` | A notice when another player says your name, and when a private message arrives. Your own lines and your own name are ignored. |
| Status Bars | `statusbars` | Hitpoints and prayer as current/base and run energy as a percentage, in a panel in the game view, green/yellow/red by how full each is. |
| Logout Timer | `logouttimer` | Counts idle time from mouse movement and held keys and draws "Logout in m:ss", for the last minute or always (**Always show**). |
| Screenshot | `screenshot` | `API.Screenshot` writes `~/screenshots/<folder>/<name>_<date>.png`: on a level up (into `Level ups`), and on **Screenshot hotkey**. The first stat update of a skill only seeds the table. |
| Combat Level | `combatlevel` | Your combat level, and the combat level of the NPC in the top menu entry (an NPC action only, so items and objects are not misread as a target). |

The GPU plugin now comes first in the plugin list, the way RuneLite's own list
puts the renderer near the top; the rest of the order is unchanged.

Not done from the same suggestion list: the infobox chassis (and with it the
boost/item-charge timers), agility, entity hider, the small quality-of-life
pack (custom cursor, anti-drag, metronome, regen meter, minimap zoom), clue
scrolls, and the generator scripts for farming patch wrappers, quests, drop
tables and shop facts. They are listed, in this order, in `PLUGINS.md`.

## Step 83 - Extended scene (terrain past the server's 104 x 104) (2026-12-01)

The scene is no longer a fixed 104 x 104. `GlobalConfig.SCENE_CHUNKS` (odd, 13 or
more; default 13) sets how many 8-tile chunks a side the scene spans, exposed as
**Scene size (chunks)** in the GPU plugin, and `SceneGraph.SIZE` / `CHUNKS` /
`TILE_OFFSET` / `CHUNK_OFFSET` carry it through the client.

**What the server actually sends.** For a static region the rebuild packet carries
only the base chunk, the local tile and the XTEA keys; the client builds the
region list itself (`Protocol.readRebuildPacket`) and reads each region's map and
location files out of its own cache. The 13 x 13 chunk grid was a client constant,
not a server limit, so opening it needs no server change.

**Changes.**

* `SceneGraph`: variable `SIZE`/`CHUNKS`, backing arrays sized to `MAX` (512 tiles),
  every hard-coded 104 replaced with `SIZE`; `init()` derives the size from
  `GlobalConfig` (a dynamic/instanced map always stays 13 chunks, since only the
  server's 13 x 13 build area exists there).
* `GlobalConfig`: `setSceneChunks`, `sceneTiles`, `sceneTileOffset`;
  `sceneRadius()` now always covers the whole loaded scene; `setDrawDistance` no
  longer has an upper clamp (a far plane past the scene edge has nothing to clip).
* `Protocol`: the region list spans the extended area, chunk coordinates from the
  zone packets are shifted by `CHUNK_OFFSET`, `TELEPORT_LOCAL_PLAYER` and the
  login tile by `TILE_OFFSET`, and all 104 bounds checks use `SIZE`.
* `LoginManager`: camera origin, the local player's tile, the terrain offsets, the
  scene clearing loops and the map prefetch range follow the new size; the shadow
  chunk grid stays 13 x 13 over the middle of the scene.
* `RegionKeys` (new) + `client/xteas.json`: the server only sends keys for its own
  regions, and the 2009scape cache encrypts region location files, so the extra
  regions take their keys from the server's `data/configs/xteas.json` (1125
  regions, copied verbatim). A missing key just leaves that region's scenery out.
* `PathFinder`, `ScriptRunner`, `Loc`, `WalkKeys`, `LightingManager`, the collision
  maps and `client.java`'s scene loops are sized from `SceneGraph.SIZE`.
* `MiniMap`: keeps its vanilla 104-tile window, now drawn from the middle of a
  larger scene; map sprites and icons are translated by `TILE_OFFSET`.
* `FogManager`: the atmosphere grid stays 13 x 13 and clamps scene chunk indices.
* `plugin.api.API`: roof visibility groups stay in the server's 104 x 104 space, so
  the legacy `SmartRoofs` plugin keeps a valid grid (it crashed the client with
  `Index 167 out of bounds for length 104` before this).

**NPCs and players** still only exist inside the server's 104 x 104, so an extended
scene shows terrain and scenery past it and nothing else - which is what was asked
for.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, 21 chunks | `Scene: 168 x 168 tiles (21 chunks), server area inset by 32 tiles` then `Scene: 168 x 168 tiles, 6 of 6 map regions loaded, terrain 84 tiles ahead`; `RegionKeys: loaded 1125 region keys`; no exception, in-game at the desert teleport (3175, 3020) with the world laid out normally (`/tmp/scene21b.png`) |
| Headless SD, 13 chunks, same spot | `Scene: 104 x 104 tiles (13 chunks), server area inset by 0 tiles`; the same view, same tent, trees and player position, so the coordinate shift is right (`/tmp/scene13.png`) |
| Legacy plugins | 46 plugins load; SmartRoofs no longer crashes after the API translation |

### Notes and limits

* **HD was not checked headless.** Under Xvfb with Mesa 26, JOGL 2.4.0 dies with
  `SIGSEGV at pc=0` in `glXQueryDrawable` while creating the shared GL context, in
  every run (with and without `MESA_GL_VERSION_OVERRIDE`). This is the headless
  JOGL/Mesa combination, not the scene change: SD runs fine. **Needs a check on the
  real GPU**: set Scene size to 21 (or higher), then 13, and compare the horizon.
* The scene size applies at the next region load, like Extended draw distance; a
  restart is the simplest way to see a change everywhere.
* Terrain/scenery memory grows with the square of the chunk count: 21 chunks is
  168 x 168 tiles, 63 chunks (the config maximum, 504 tiles) is the point where the
  backing arrays are full.
* Fog, shadows and the minimap deliberately stay 104-sized; the minimap keeps its
  vanilla coverage.

## Step 84 - Infobox chassis, and Boosts on it (2026-12-01)

RuneLite's infoboxes: the column of icon and countdown boxes at the top left of
the game view. The chassis and the first plugin on it are done; the timers and
item charges that come next need only their own data now.

### Done

* `net.runelite.client.plugins.infobox` (new): `InfoBox` (icon sprite, text, text
  colour, tooltip, priority, `render()`), `InfoBoxPriority` (HIGH/MED/LOW,
  RuneLite's three), `InfoBoxManager` (`addInfoBox`, `removeInfoBox`,
  `removeInfoBoxes(filter)`, boxes drawn in priority order) and `InfoBoxOverlay`.
* The overlay is RuneLite's layout: 35 pixel boxes (RuneLiteConfig#infoBoxSize's
  default), one pixel apart, four per row then wrapping, on RuneLite's
  `STANDARD_BACKGROUND_COLOR`, image centred, text along the bottom in the game's
  own font. It is registered before every panel, so it paints first and asks
  `PanelLayout` for the top of its block: the panels that follow (status bars,
  boosts, ...) start below the boxes instead of over them.
* Drawing a sprite in the game view is new: `LiteOverlay.drawSprite` calls the
  sprite's own `drawPixels`, so a `SoftwareSprite` blits into the software raster
  and a `GlSprite` draws its texture; `OverlayGraphics.drawSprite` is the
  plugin-side call. `Sprite.getXOffset`/`getYOffset` were added so the overlay can
  centre the trimmed sprite (`innerWidth` x `innerHeight`) rather than its buffer.
* `net.runelite.client.ui.SkillSprites` (new) keeps the skill sprite ids and the
  loaded sprites once. The XP tracker's `SkillIcons` now converts its images from
  there instead of holding its own copy of the id table, and the boost boxes take
  the same sprites (as GL textures in HD).
* Boosts: RuneLite's two options are in - **Display infoboxes** (default on) and
  **Display panel** (default off, RuneLite's own defaults, so the panel that used
  to always draw is now opt-in). `BoostIndicator` is one box per boostable skill
  (skill icon, boosted level or the relative boost, coloured by the same
  green/yellow/red rules as the panel) and `StatChangeIndicator` is the two
  countdowns (`%02d` ticks, red under ten). Boxes live as long as the plugin and
  hide themselves with `render()`, as RuneLite's indicators do.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, login | `Boosts: 23 infoboxes registered` (2 countdowns + 21 skills), then `Infoboxes: drawing 1 box(es)` on the first frame that had a box |
| Headless SD, attack boosted (drank an Attack potion from the inventory) | the attack box at the top left: skill icon centred, boosted level along the bottom in yellow (boost at or under the threshold) |
| Headless SD, after a decay | a second box beside it: the buff countdown in two digits, red under ten, counting down and starting again at the next decay (`docs/screenshots/boosts_infoboxes_sd.png`) |
| Layout | the status bars panel, which also draws top left, starts below the box row instead of over it |
| Plugin off | `shutDown` removes exactly the 23 boxes the plugin added |

### Notes and limits

* The client's own hover menu is drawn in the same corner and covers the boxes
  while the cursor is over something that has a menu; that is the client's draw
  order after the overlays, not the overlay's own position.
* A box's tooltip is stored but nothing draws it yet.
* The countdown boxes are text only: RuneLite's `buffed.png`/`debuffed.png` are
  its own images and were not copied, and no cache sprite stands in for them.
* A countdown can sit at 00 for a few seconds before the server's decay message
  arrives. The 100 tick cycle (60 s) is the rule the panel already used, and the
  tick clock is the client's own 30-cycle tick, so the two are not perfectly in
  step; the box restarts on the same `StatChanged` the panel does.
* HD was not checked headless (the JOGL/Mesa crash in step 83). The icon path
  builds a GL texture on the first draw, so that is the one part to look at on a
  real GPU.

## Step 85 - Item Charges on the infobox chassis (2026-12-01)

The first plugin written for the chassis: RuneLite's `itemcharges`, showing how
many teleports are left in the charged jewellery you carry.

**Where the number comes from.** RuneLite keeps a table of item ids per charge
and reads the rest from varbits. This client has neither, but 2009scape puts the
charge in the item's own name - "Games necklace(8)", "Ring of duelling(3)",
"Amulet of glory(2)" - so the plugin reads the backpack's item names every game
tick, strips the count out of the brackets and keeps one box per charged item,
holding the stack with the most charges left. A stack that changes charge
updates its box, a stack that leaves the backpack takes its box with it, and the
plugin taking its own boxes away on disable is the same path.

### Done

* `net.runelite.client.plugins.itemcharges` (new): `ItemChargesPlugin` (polls
  inventory id 93, RuneLite's `InventoryID.INVENTORY`), `ItemChargesConfig`
  (group `itemcharges`: Infoboxes, Very low warning count and colour, Low warning
  count and colour - RuneLite's own defaults, red at one charge and yellow at
  two), `ItemChargeInfobox` and `ItemChargeIcons`.
* The icon is the item itself: `Inv.getObjectSprite` builds the same software
  sprite the backpack draws, wrapped in a GL texture once when the HD renderer
  is the one drawing.
* `InfoBoxOverlay` no longer skips an icon larger than a box: an inventory item
  is 36 x 32 in a 35 pixel box, so it is centred and overhangs by a pixel, the
  way RuneLite draws it.
* Tracked names are RuneLite's charged items as the 2009 cache spells them:
  games necklace, ring of duelling (both spellings), amulet of glory, skills
  necklace, combat bracelet, digsite pendant, necklace of passage, and the rest
  of RuneLite's set. A name the cache does not have simply never matches.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, `::item 3853` (Games necklace(8)) | a box appears beside the boost boxes with the necklace's own icon and "8" (`docs/screenshots/item_charges_sd.png`) |
| Headless SD, a second stack spawned (Games necklace(2)) | the box keeps the best stack, still "8" |
| Headless SD, the 8-charge necklace dropped | the box switches to the remaining stack: the necklace icon and "2" in the low warning colour |
| Other boxes | the boost and countdown boxes from step 84 keep working next to it; the column wraps left to right |

### Notes and limits

* **Backpack only.** 2009scape's client has no equipment container - worn items
  are drawn from the player's appearance, which carries no item ids - so a
  charged item that is *worn* is not counted. RuneLite's plugin reads the worn
  container; this one cannot.
* **Only charges that are in the name.** RuneLite's ring of forging, bracelet of
  slaughter, expeditious bracelet, dodgy necklace and the rest keep their count in
  a varbit, and 2009scape exposes no such varbit, so those never show a box.
* The "no charged items left, the box goes away" path was not observed in game -
  the drop that would have proven it kept missing the menu entry. The creation,
  update and low-warning colour paths were seen; the removal path is the same
  reconcile loop.
* RuneLite's per-item toggles and its notifications are not ported (there is no
  notifier wired into this plugin yet).

## Step 86 - Entity Hider (2026-12-01)

RuneLite's `entityhider` on this client: other players and/or NPCs are left out of
the scene, so they are not drawn and the tiles they stand on are walkable and
clickable as empty ground.

**Where the client answers.** RuneLite's mixin adds a `shouldDraw` callback the
client asks before drawing an actor. RT4 puts its actors into the scene from
`ScriptRunner.addPlayersToScene` and `addNpcsToScene`, which run every frame, so
the same question is asked there: a new `LiteHooks.hideEntity(actor)` reaches a
gate in the shell (`LiteEntityHider`, the same shape as `LiteChatFilters`), and
the plugin registered in it answers. A hidden actor is never added to the scene
list at all - not drawn, no overhead icons, nothing under the cursor - rather than
being drawn transparent.

### Done

* `client`: `LiteHooks.hideEntity(Object)` (default false) and its static
  dispatcher; `ScriptRunner` asks it in all four actor loops (both player loops and
  both NPC loops, so the tile-count pass and the insertion pass agree).
* `shell`: `plugins/lite/LiteEntityHider` gate; `Rt4EventBridge.hideEntity`
  forwards it; `plugins/entityhider` with `EntityHiderPlugin` (startUp/shutDown
  register the hider, `hide()` answers from the config) and `EntityHiderConfig`
  (group `entityhider`: **Hide others**, **Hide local player**, **Hide NPCs** -
  RuneLite's own key names and labels, all off by default).
* The local player is `PlayerList.self`, which is what keeps "Hide local player"
  apart from "Hide others".

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, Lumbridge centre, defaults | guard, the man by the fountain and every other NPC drawn, other players drawn (`docs/screenshots/entity_hider_before_sd.png`) |
| Headless SD, same spot with **Hide NPCs** on | every NPC gone, the local player still there, other players still drawn, no exception in the log (`docs/screenshots/entity_hider_after_sd.png`) |
| Scene picking | with the NPCs hidden the ground where they stood is plain walkable ground |

### Notes and limits

* **Set in the config file for the test.** The option was written to
  `client/9lite-config.json` as `entityhider.hideNPCs` between two client runs,
  because the sidebar toggle is not something headless clicking reaches reliably;
  the in-game sidebar switch uses the same `ConfigManager` keys.
* **Minimap dots stay.** The minimap draws its own dots from the player and NPC
  lists rather than from the scene, so a hidden NPC keeps its dot - the same as
  RuneLite's defaults, where "Hide NPCs 2D" is a separate option. That option is
  not offered here.
* Not offered, because this client cannot answer them: **Hide dead NPCs** (RuneLite
  reads a health ratio that 2009scape never sends), the friends/clan/team options
  (no friends-chat vs clan-chat membership here), projectiles, thralls, pets,
  random events and world entities.
* **Hide others** was not seen in game: there was no second player at the test
  spot while it was on. It is the same call with a different branch, and the local
  player was correctly *not* hidden by it.

## Step 87 - Small quality-of-life pack: Anti Drag and the regeneration meter (2026-12-01)

Two of the five items in the quality-of-life pack. Both are small, self-contained
and verified in game; the other three are recorded under "What is left" below.

### Anti Drag

RuneLite's `antidrag` raises the client's own drag delay so a quick click on an
inventory item cannot turn into a drag; the delay only applies while shift is held
by default. This client has no drag delay setting of its own, so the delay is
asked for where the drag actually starts: `Protocol` sets
`InterfaceList.draggingClickedInventoryObject` once the button has been held and
moved, and that now also waits for `LiteHooks.dragDelay()` client cycles (20 ms
each) counted from the click. `LiteDragDelay` is the shell's gate, and the plugin
writes it from the config and from shift/control key events. With no plugin, or
with shift not held under the default setting, the delay is 0 and the client
behaves exactly as before; 0 also keeps the vanilla 5-cycle floor.

* `shell/plugins/antidrag` - `AntiDragPlugin` (KeyListener, recomputes the gate on
  every modifier change, start-up and shut-down) and `AntiDragConfig` (group
  `antiDrag`, RuneLite's keys and defaults: **Drag delay** 30 client ticks = one
  game tick, **On shift only** on, **Disable on control pressed** off).
* `shell/plugins/lite/LiteDragDelay` - the gate; `Rt4EventBridge.dragDelay`
  forwards it; `client/LiteHooks.dragDelay` is the client's question.

### Regeneration meter

RuneLite's `regenmeter` fills a ring around the hitpoints orb over the 100 ticks
between hitpoints regenerating. This client has no orb, so the same countdown is
a small panel in the overlay column beside the status bars: "HP regen" with the
seconds left and a bar that fills the way the ring would. The count is RuneLite's
free-running 100-tick cycle - it does not restart when damage is taken, it resets
when the game state leaves the world, and at full hitpoints nothing is drawn
unless **Show at full hitpoints** is on.

* `shell/plugins/regenmeter` - `RegenMeterPlugin` (`GameTick`/`GameStateChanged`,
  `OverlayPainter`) and `RegenMeterConfig` (group `regenmeter`, **Show hitpoints
  regen** on, **Show at full hitpoints** off - RuneLite's own keys and defaults).

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, regen bar | panel at the top left reading "HP regen 35s" with the bar filling, above the status bars (`docs/screenshots/regen_meter_sd.png`) |
| Headless SD, drag held 2.5 s with a 2 s delay | the necklace leaves its slot and follows the cursor (`antidrag_hold_sd.png`), then lands in the slot below on release (`antidrag_after_sd.png`) |
| Headless SD, same necklace, press-move-release in ~160 ms | inventory pixel-identical afterwards: no drag at all - it registered as a plain click (`antidrag_quick_sd.png`) |
| Full hitpoints | the bar is only there because **Show at full hitpoints** was written on for the test; with the default it stays hidden, which is RuneLite's behaviour |

### Notes and limits

* The test config was `antiDrag.dragDelay = 100` (2 s) with **On shift only** off
  and `regenmeter.showWhenNoChange` on, written to `client/9lite-config.json`
  between runs; the shipped defaults are the ones above.
* Prayer state is not readable here (the prayer list is, but not which prayer is
  active), so Rapid Heal does not halve the regen count - the bar runs slow while
  it is up. RuneLite's "Hitpoint notification" and the special attack ring are
  not offered (no notification system, and no special energy value).
* **What is left of the pack:** the custom cursor (draws an icon over the cursor
  and hides the system one), the metronome (RuneLite's plays a sound and nothing
  else, and audio is the one thing this headless setup cannot verify - every
  client run logs `SourceDataLine` "no line matching" because Xvfb has no sound
  device) and minimap zoom (it needs the minimap's own drawing scale, not an
  overlay).

## Step 88 - Custom Cursor (2026-12-01)

RuneLite's `customcursor`: the mouse pointer is replaced by a picture, set on the
client window as an AWT cursor and reset when the plugin stops.

**Where the picture comes from.** RuneLite ships PNGs for its cursors; those are
not ours to copy (two of them are Jagex artwork), so each choice is an item in the
game cache instead - the icon the backpack already draws - built with the same
`Inv.getObjectSprite` call the item-charge infobox uses, turned into an ARGB image
(cache pixel 0 is transparent), and handed to
`Toolkit.createCustomCursor(image, hotspot, name)` with RuneLite's `(0, 0)`
hotspot. It is set on the client window, so it applies over the whole window the
way `ClientUI.setCursor` does, and `shutDown` puts the default cursor back on both
the window and the canvas.

* `shell/plugins/customcursor` - `CustomCursorPlugin` and `CustomCursorConfig`
  (group `customcursor`, one option: **Cursor**, key `cursorStyle`, default
  **None** - RuneLite's key, name and single-option shape) with a `CustomCursor`
  enum: None, Dragon dagger, Dragon dagger (p), Trout, Dragon scimitar
  (RuneLite's names and order, minus the two RS3 ones).
* The cursor is applied on the first game tick after start-up rather than in
  `startUp`, because it needs the window and the object definitions; a settings
  change re-runs start-up and applies the new choice.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, **Cursor: Dragon scimitar** | log line `Custom cursor: Dragon scimitar (36x32)`, and the X11 pointer really is the scimitar icon at the mouse position (`docs/screenshots/custom_cursor_sd.png`) |
| Headless SD, **Cursor: None** | nothing logged, the normal arrow pointer is back (`docs/screenshots/custom_cursor_none_sd.png`) |

### Notes and limits

* A window screenshot does not contain the pointer (the X server draws it
  separately), so the two pictures above were taken with `ffmpeg -f x11grab
  -draw_mouse 1`, which does. The recipe is in `docs/RUNNING.md`.
* The hotspot is the top-left of the icon, RuneLite's choice, so the icon hangs
  down and to the right of the point being clicked.
* Not offered: RuneLite's RS3 Gold/Silver pictures (Jagex art), **Equipped
  weapon** (the 2009 client keeps no worn-items container this build can read)
  and **Custom Image** (no image picker here).
* Only the SD canvas was tried; the cursor is a window property, so HD is
  expected to behave the same, but it was not run - HD still cannot start under
  Xvfb.

## Step 89 - Minimap zoom (2026-12-01)

The last pieces of RuneLite's Minimap plugin that this client can answer: the
**Zoom** switch and the wheel.

**What the client already had.** `MiniMap.zoomOffset` is a real minimap zoom -
`zoomOffset + 256` is the scale the map is drawn at inside the circle, it is the
value the client's own camera-shake code jitters between -20 and +10, and a
minimap walk sends it to the server (`MiniMenu`) so the click can be turned into
the right tile. Nothing in the game changes it, and the wheel over the minimap did
nothing at all: the minimap sits over the 3D view, so a notch there went to the
camera.

**What was added.** `Camera.handleWheelZoom` now offers the notch to the minimap
first: if the pointer is inside the round minimap as drawn this frame
(`MiniMap.isOverMinimap`, the circle rather than the component's rectangle),
`LiteHooks.zoomMinimap` is asked, `LiteMinimapZoom` carries the question to the
plugin, and only when the plugin declines (off, or no plugin) does the camera get
the notch. The plugin moves `MiniMap.zoomOffset` by 2 a notch inside the client's
own -20..+10 range, applies it, and writes the level back to the config the way
RuneLite stores its `zoomLevel`, so the zoom survives a restart (start-up puts it
back).

* `shell/plugins/minimap` - `MinimapPlugin` (the `LiteMinimapZoom.Zoomer`) and
  `MinimapConfig` (group `minimap`: **Zoom** on, key `zoom`, RuneLite's own; and
  `zoomLevel`, RuneLite's stored level).
* The range is deliberately not widened: the server scales a minimap click with
  the offset the client sends, so values outside -20..+10 would put clicks on the
  wrong tile.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava :client:compileJava` BUILD SUCCESSFUL |
| Headless SD, five notches up over the minimap | the map inside the circle is visibly larger - buildings and trees move outward and grow (`docs/screenshots/minimap_zoom_before_sd.png` then `minimap_zoom_in_sd.png`) |
| Headless SD, notches back down | the map returns to its starting size |
| Config | `minimap.zoomLevel` in `client/9lite-config.json` followed the wheel (it read -2 after the test's ten notches, so one more notch reached the client than the test asked for; clicks are not perfectly 1:1) |
| No regression, wheel over the 3D view | the camera still zooms in as before (three notches closer, compared before/after) |

### Notes and limits

* Zoom in is a scroll up, matching the camera's wheel direction.
* While the pointer is over the minimap the camera never zooms, and while it is
  over the world the minimap never zooms: one notch, one owner.
* The rest of RuneLite's Minimap plugin (dot colours, **Hide minimap**) is not
  offered: it works by having RuneLite draw the minimap, which this build does
  not.
* Only fixed mode was run. The test above is SD; the minimap scale is part of the
  same software raster path in HD, but HD cannot start under Xvfb, so HD is
  unverified.

## Step 90 - Agility lap counting (2026-12-01)

RuneLite's `agility`: the lap count, the last lap time and the laps-per-hour rate
for the course being run.

**What the client can see.** 2009scape keeps "obstacles passed" in the player's
server-side extension, so there is no varp to read and no course state at all on
this side. What the client does see is every scenery click: `MenuOptionClicked`
with the object that was used. That is RuneLite's own signal for a lap - it counts
a lap when the last obstacle of the course is used - so the same rule is used
here, with the obstacle ids and their order taken from the server's course
handler (`GnomeStrongholdCourse.kt`: log 2295, netting 2285, tree 35970, tightrope
2312, tree 2314/2315, netting 2286, and the 4058/154 pipe last, which is the
interaction that pays the course's completion experience).

**A bridge fix that came out of it.** A scenery entry's identifier in the mini
menu is not the object id: the key is the 64-bit pick result (scene x in the low
7 bits, scene y in the next 7, the entity kind above those, the location id in the
top half), and `Rt4EventBridge` was taking the low 32 bits, so a pipe click arrived
as `1079154615` instead of `4058`. Object actions now unpack the id the way the
client does (`keys[index] >>> 32`); NPC and item entries are unchanged.

* `shell/plugins/agility` - `AgilityPlugin` (subscribes to `MenuOptionClicked`,
  counts, and paints the panel) and `AgilityConfig` (group `agility`: **Show lap
  count** on, **Show laps per hour** on, **Hide lap count** after 5 idle minutes -
  RuneLite's keys and defaults), plus `AgilityCourse`, which holds the obstacle
  ids and which of them ends a lap.
* The panel is the same stacked panel as the other plugins: course name in the
  accent colour, `Laps: n`, the rate on the right and `Last lap: 12.3s`.
* Only the Gnome Stronghold course is in the table. The Barbarian Outpost,
  Wilderness and Brimhaven courses drive their obstacles through shared helpers
  with a course index of -1, so their last obstacle cannot be read out of their
  code the way the Gnome course's can; they are left out rather than guessed.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, pipe clicked once | `Agility: lap 1 of Gnome Stronghold in 0.0s`, panel shows the course, `Laps: 1` (`docs/screenshots/agility_laps_sd.png` shows the two-lap state) |
| Headless SD, pipe clicked again | `Agility: lap 2 ... in 56.7s`; the panel read `Laps: 2`, `33/hr`, `Last lap: 56.7s` |
| Object id through the bridge | the click arrived as id `4058`, the pipe, after the fix (before it: `1079154615`) |

### Notes and limits

* A lap is the last obstacle, not proof that the other six were used - the same
  as RuneLite. Squeezing the pipe counts a lap even when the rest of the course
  was skipped, which is what the test above did.
* The first lap of a session reads `0.0s` when the first obstacle used is also the
  last one, because the lap timer starts at the first obstacle of the session.
* Not ported: **laps until level** (needs the agility level and RuneLite's XP
  maths), the clickboxes and the marks of grace, and the session timer.
* Only SD was run; the panel is an overlay like the others, so HD would draw it
  through the same path, but HD cannot start under Xvfb.

## Step 91 - Clue scrolls (2026-12-01)

RuneLite's `cluescrolls`, in the parts this client can answer: the text on the
scroll in the backpack, the items an emote clue asks for, where a map or
coordinate clue digs, and a hint arrow pointing that way.

**Where the clues come from.** None of this is in the client cache - the cache has
the scroll item and nothing else. It is in 2009scape's treasure trail handlers, one
`register(...)` call per clue, so `tools/gen_clues.py` reads those three files
read-only and writes a Java table for the shell to compile in:

| Source | Clues | What it carries |
|---|---|---|
| `EmoteCluePlugin.kt` | 49 | the emote, the commence emote, the items per slot |
| `MapCluePlugin.kt` | 25 | the dig or search location |
| `CoordinateCluePlugin.java` | 57 | the degrees text and the dig location |

Item ids are resolved through `org.rs09.consts.Items` in the built server jar
(`javap -constants`), not by guessing from the constant's name, and the generator
refuses to write if two clues share an id. 131 clues in total, written to
`shell/.../plugins/cluescroll/ClueData.java`; re-run it after a server update.

* `shell/plugins/cluescroll` - `ClueScrollPlugin` (scans the backpack each game
  tick the way RuneLite reads its item container, paints the panel and the arrow)
  and `ClueScrollConfig` (group `cluescrolls`: **Display hint arrows** on -
  RuneLite's key, name and default).
* The panel is this client's stacked panel: "Medium clue" in the accent colour,
  the scroll text wrapped to the panel, then the answers in green - `Emote: BECKON
  then BOW` and one `Equip:` line per slot (names from `ObjTypeList`), or
  `Dig at 2478, 3158`.
* The hint arrow is a triangle at the edge of the view in the direction of the
  answer with the distance in tiles above it, and "You are standing on it" when the
  player is on the tile. It is only drawn for map and coordinate clues, which are
  the kinds with a location.

### Seen

| Check | Result |
|---|---|
| Generator | `wrote 131 clues ...: 57 coordinate, 49 emote, 25 map` |
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, `::item 2677` (emote, Digsite) | panel: "Medium clue", the wrapped scroll text, `Emote: BECKON then BOW`, `Equip: Snakeskin boots`, `Equip: Iron pickaxe`, `Equip: Hat` (`docs/screenshots/clue_emote_sd.png`) |
| Headless SD, `::item 2807` (coordinate, tree near the Gnome Stronghold) | panel: the degrees line and `Dig at 2478, 3158`, with the hint arrow at the top edge and `3044 tiles` (`docs/screenshots/clue_coordinate_sd.png`) |

### Notes and limits

* The emote clue's item names are the 2009 cache's own ("Hat" for 658, not
  "Green gnome hat"), so a slot can read less specifically than the clue text.
* Not ported: the map picture for a map clue, the world map marker, the music
  overlay, RuneLite's "Identify" menu entry (this client rebuilds its menus from
  its own entries every cycle, so the shell cannot add one), and the item-icon row
  in the panel.
* Only SD was run. The panel and the arrow are overlays like the other plugins,
  so HD would draw them through the same path, but HD cannot start under Xvfb.

## Step 92 - Timers (2026-12-01)

RuneLite's `timers` (its `TimersAndBuffs` plugin), consumables section: a
countdown box for antifire and for antipoison, on the infobox chassis from step 84.

**Where the signal comes from.** These effects live on the server; there is no varp
to read (`fire:immune` / `poison:immunity` are player attributes). What the client
does see is everything the server says about them, so those three lines are the
whole input:

| Line | Read as |
|---|---|
| `You drink some of your antifire.` | start the box at the potion's own duration |
| `You have 30 seconds remaining on your antifire potion.` | correct the countdown to 0:30 |
| `Your antifire potion has expired.` | remove the box |

Same for antipoison. Durations are 2009scape's, from `content/data/consumables/
Consumables.java` and its potion tick in `Player.java` - antifire 6:00, antipoison
1:30, antipoison+ 9:00, antipoison++ 12:00, super antipoison 6:00, sanfew serum
1:30, antidote+ mix 9:00, antip supermix 6:00 - and one game tick is 600 ms, so a
minute is 100 ticks.

* `shell/plugins/timers` - `TimersPlugin` (chat lines, tick countdown), `TimerBox`
  (the box: the potion's own inventory sprite with m:ss, red in its last five
  seconds, RuneLite's `TimerTimer` in words), `TimerIcons` (the item sprite,
  wrapped for GL the same way the item charge boxes do it) and `TimersConfig`
  (group `timers`: RuneLite's **Antifire timer** and **Antipoison/venom timers**
  keys, names and defaults).
* Drinking a stronger dose of the same potion replaces the box's icon and restarts
  its time; the 30-second line only ever shortens a countdown, in case a warning
  arrives late.

### Seen

| Check | Result |
|---|---|
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, `::item 2452` then Drink | chat `You drink some of your antifire potion.`, box at the top left with the antifire sprite reading 5:56, then 5:42 fourteen seconds later (`docs/screenshots/timers_antifire_sd.png`) |
| Headless SD, `::item 2446` then Drink | a second box next to it, in its own green sprite, at 0:54 for the 90-tick effect: 4:03 and 0:17, ten seconds later 3:53 and 0:06 (`docs/screenshots/timers_both_sd.png`) |
| Expiry | the antipoison box removed itself when its countdown ran out, the antifire box carrying on at 3:30 |

### Notes and limits

* The countdown starts when the drink line reaches the client, not on the server's
  own tick, so it can lead the real effect by up to a tick.
* A timer already running when the player logs in is not shown until the next
  drink or the 30-second warning, because nothing tells the client it is there.
* Not ported: stamina, teleblock, home/minigame teleport, vengeance, god wars and
  nightmare zone timers (stamina is not a 2009 potion and the rest have no signal
  this client can read), and the overload/restore-potion boxes.
* Only SD was run; the boxes are the same infobox overlay the boosts use, so HD
  would draw them through the same path.

## Step 93 - Quest table and quest list (2026-12-01)

The first half of requested item 7 (the generator scripts), and the first consumer
of what it generates.

**Where the quests come from.** The client cache has the quest journal interface but
not the ids behind its colours; on this server those are handed out by the quest
classes themselves, one `super(Quests.X, index, buttonId, questPoints, varp, not
started, in progress, complete)` call each, with the names in one enum. Neither is
in this repo, so `tools/gen_quests.py` reads 2009scape's tree (read-only) and writes
the table the shell compiles in:

| Source | What it carries |
|---|---|
| `content/data/Quests.kt` | all 149 quest names, in the server's order |
| each quest class's `super(...)` | index, journal button, quest points, the varp and the three stage values |

* 21 of the 149 quests carry a progress config; the other five quest classes in the
  build pass only a name, index, button and points, and the remaining 123 are
  dialogue only. The generated header says so, and the panel counts them instead of
  listing rows that can never change.
* The generator refuses to write on a duplicate quest index or a config array it
  cannot read (4 numbers = `{varp, not started, in progress, complete}`, 5 =
  `{varp, varbit, ...}`), so a server change fails loudly instead of producing a
  plausible-looking wrong table.
* Output: `shell/.../plugins/questlist/QuestData.java` - `QUESTS` (21 tracked),
  `ALL_NAMES` (all 149), `TOTAL_QUESTS`, and `statusOf(raw)`.

**The panel.** `plugins/questlist` is 9Lite's own plugin, not a RuneLite port:
RuneLite core has no quest list (its quest helper is a plugin-hub project and needs
step guidance this repo does not have). It lists the tracked quests in the sidebar
in the journal's own colours - green complete, yellow in progress, red not started -
under a header with the count and the quest points, two lines per quest so long
names are not ellipsised, rebuilt every two seconds from `VarpDomain` because no
event tells the shell a quest stage moved. Config group `questlist`: **Show
completed quests** (on). It has its own drawn parchment glyph, so the sidebar
button is not the generic plug.

### Seen

| Check | Result |
|---|---|
| Generator | `wrote 21 quests (149 in the server's enum, 49 quest points)`; every row checked against its `super(...)` line by the generator's own assertions |
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, panel opens | clicking the parchment button opened the sidebar: header `0 of 21 done, 0 quest points / 128 more quests have no progress in this server build`, then the tracked quests in red, alphabetically (`docs/screenshots/quest_list_in_progress.png`) |
| In progress | `::setvarp 122 0 1` put "The Knight's Sword / In progress, 1 quest point" at the top in yellow |
| Complete | `::setvarp 122 0 7` moved it to the end in green as "Complete, 1 quest point" and the header read `1 of 21 done, 1 quest point` (`docs/screenshots/quest_list_complete.png`) |
| Grammar | the first build said "1 quest points"; the header now picks the singular |

### Notes and limits

* The panel reads the varps the server's own quest classes write. In the test the
  in-game quest journal did **not** recolour The Knight's Sword for
  `::setvarp 122 0 7` (it stayed red with "Quest Points: 0"): the journal's colours
  come from config ids inside the cache interface, which may not be the same ids.
  Which of the two is right for a real playthrough cannot be settled without
  completing a quest, so this is written up in `docs/QUESTIONS.md` rather than
  guessed at. The table is correct about what the server writes either way.
* Only the 21 quests with a progress config appear as rows; a quest helper would
  want the 149 names plus per-stage guidance, which this repo still does not have.
* Only SD was run; the panel is Swing, so HD draws it identically.

## Step 94 - NPC drop tables (2026-12-01)

The second half of requested item 7: the drop table, generated from the server and
usable in the client.

**Where the drops come from.** Nothing in the cache knows what an NPC drops. On
this server it is `Server/data/configs/drop_tables.json` - 448 tables keyed by
groups of NPC ids, each with a main list (item, quantity range, weight), an
always-dropped list and a charm list - plus the names in `npc_configs.json`.
`tools/gen_drops.py` reads both (read-only) and writes a resource the shell ships:

| Number | Value |
|---|---|
| drop lines | 10696 |
| NPC names with a table | 494 |
| NPC ids covered | 2153 of 2156 (3 have no name in the configs) |

* Each drop becomes `name|itemId|min|max|oneIn|kind`, where `oneIn` is the chance
  as one in N (the table's total weight divided by the drop's weight, so 1 for an
  always drop and 0 when the weights give no answer) and `kind` is a / m / c.
* Entries are grouped by **name**, because a hundred goblins share one and the
  panel searches by name; where several tables share a name and drop the same item
  at different rates, the best rate wins. That is why "Goblin" shows a hammer at
  1/9: some goblin's table gives it that often.
* Output: `shell/src/main/resources/net/runelite/client/plugins/drops/drops.txt`
  (282 KB), loaded once by `DropsData`.

**The panel.** `plugins/drops` is 9Lite's own plugin (RuneLite core has no drop
lookup; "Drops" is a hub project), so the layout is ours: a search field, then
either the matching NPC names with their drop counts, or - once one name matches
exactly - that NPC's drops as `amount x item` with the rate under it, always drops
first in green, the main table from common to rare, charm drops marked, and any
rate of 1/1000 or rarer in gold. Item names come from the cache (`ObjTypeList`), so
they read the same as in game; item id 0 shows as "Nothing". 80 rows are shown per
NPC, the rest are counted. Config group `drops`: **Show always drops** (on). Its
sidebar button is a drawn bone and coin.

### Seen

| Check | Result |
|---|---|
| Generator | `wrote 10696 drop lines for 494 NPC names (3 ids had no name)` |
| Build | `:shell:compileJava` BUILD SUCCESSFUL |
| Headless SD, `Goblin` | `Goblin - 42 drops`: `1 x Bones / Always` in green, `5 x Coins 1/4`, `1 x Hammer 1/9`, `1 x Nothing 1/26`, `1 x Goblin mail 1/26`, `6 x Water rune 1/26`, `7 x Body rune 1/26`, `1 x Bronze spear 1/32`, `4 x Earth rune 1/43`, `8 x Bronze bolts 1/43` (`docs/screenshots/drops_lookup.png`) |
| Rates against the source | the coins line is `{994, min 5, max 5, weight 5}` in a table of total weight 20, so 1/4; bones is in the always list, so "Always" |
| Name search | `Gob` gave `9 NPCs match.` with Cave goblin 31, Cave goblin guard 9, Cave goblin miner 7, Goblin 42, Goblin Champion 1, Hobgoblin 68, Hobgoblin Champion 1, Revenant goblin 48, Revenant hobgoblin 48 (`docs/screenshots/drops_names.png`) |
| Grammar | the first build said "1 drops" for a single-drop NPC; the name rows now pick the singular |

### Notes and limits

* The lookup is by name, not by the NPC in front of you: the panel does not know
  which spawn you are fighting, and same-named NPCs are merged (best rate). A
  click-to-look-up version would need the menu's NPC id, which this client's menu
  does not expose to the shell.
* Charm entries are listed as the server has them; 2009scape's own tables only fill
  them for some NPCs.
* Drop tables the server builds in code rather than in the JSON (if any) are not in
  the file and so not in the panel.
* Only SD was run; the panel is Swing, so HD draws it identically.

## Step 95 - Resizable SD crash fixed, window checks (2026-12-01)

A hardening pass from the Phase 4 list, on the shell's window and the graphics
option it exposes. It found a real bug in the resizable-SD path.

**The bug.** Turning on **Resizable SD** (`graphics` group, key `resizableSd`)
crashed the client in JOGL's shared GL context - the same SIGSEGV as HD under
Xvfb (`glXQueryDrawable` from `SharedResourceRunner`). Two places started the GL
renderer for a plain SD switch, both because `DisplayMode.getWindowMode()` reports
**2** while resizable SD is on and the code reads "mode > 0" as "HD":

* `DisplayMode.applyResizableSd()` set `resizableSD` *before* calling the
  three-argument `setWindowMode(true, 0, ...)`, whose `useHD` is
  `currentMode > 0 != newMode > 0` - so the transition looked like HD -> SD and it
  initialised the renderer. It now calls the five-argument switch with
  `useHD = false` and `currentMode = 0`.
* The five-argument switch runs
  `if (newMode == 0 && currentMode > 0) GlRenderer.createAndDestroyContext(...)`
  as a "reset canvas and renderer" step, which built a GL context for a plain SD
  canvas reset (triggered by the `setWindowMode(false, 0, ...)` calls in
  `client.java` on login/region arrival). It is now gated on `GlRenderer.enabled`,
  so only a running renderer has a context to tear down.

Neither change touches HD: `GlRenderer.init` is still reached exactly when
`useHD && newMode > 0`, which is the HD and fullscreen path.

**Window checks** (headless SD, resizable SD on, local server):

| Check | Result |
|---|---|
| Login, then window to 1240x700 | game fills the window - 3D view, chat box and tab bar laid out for the larger canvas, no black surround (`docs/screenshots/resizable_sd_window.png` is the next step down) |
| Open the sidebar (1482x700) | RuneLite's Plugins panel over a live, resized game; canvas shrank to the remaining width |
| Shrink to 1120x620 | game and sidebar both re-laid out; clue box, status bars, combat level label and the hover tile all follow the viewport; no crash |
| Minimise, restore | identical render after restore, no GL or layout damage |
| Client log | no SIGSEGV, no exceptions from the resize path |

### Notes and limits

* Fixed SD (the default) still letterboxes the 765x503 canvas in a larger window
  with a black surround, as recorded in Phase 4 step 3; that is RT4's fixed mode,
  and Resizable SD is the option that fills the window.
* HD -> SD switching, fullscreen and the real-GPU behaviour of Resizable SD are
  **not** verified: HD cannot create a GL context under Xvfb, which is exactly the
  crash that hid this bug.
* The resize checks were done with the mouse over the game view; the interface
  widgets (inventory, tabs) keep their own fixed anchors, which is RT4's layout and
  not something this pass changed.

## Step 96 - Drops: look up the NPC you are on (2026-12-01)

The drops panel only answered typed searches, which made it a reference book rather
than something you use while playing. It now follows the cursor: the NPC named by
the top of the client's menu is the one whose table is shown.

**How it is wired.** RuneLite posts one `MenuEntryAdded` per menu entry whenever the
menu changes and one `PostMenuSort` at the end of every cycle. `DropsPlugin` collects
the entries, and on `PostMenuSort` reads the first one - the entry the player would
act on - and asks `DropsData.nameForId(id)` for its table. A non-NPC top entry (the
ground, an object) clears the follow, so the panel returns to searching. The menu
entry's NPC was already resolved by the bridge (`Rt4EventBridge.menuEntry` builds an
`Rt4Npc` for NPC actions), so no client change was needed this time.

**The id map.** `tools/gen_drops.py` now also writes `npc_ids.txt` beside `drops.txt`:
`id|name` for the 2,153 NPC ids whose tables were collected, read from 2009scape's
`npc_configs.json`. Same-named NPCs still share one table (that is how the tables
are keyed), but an id now finds the right name without the player typing it.

**Checked:**
* `:shell:compileJava` passes.
* Data path (`jshell` against the built classes and resources): `nameForId(100)` is
  `Goblin`, `nameForId(1)` is `Man`, an unknown id is null, `forName("Goblin")` is 42
  drops and `search("Gob")` is 9 names - the same numbers the panel showed in step 94.
* The generator reproduces `drops.txt` unchanged (10,696 lines, 494 names).

### Not verified

The in-game half - hovering an NPC and watching the panel switch - could **not** be
run: the local test character came back from the server standing on Tutorial Island
at stage 71 ("You have almost completed the tutorial"), where the tutorial owns the
chatbox and no NPC with a drop table was in reach. The menu tracking compiles and
the data it feeds the panel is checked, but the click-through needs one logged-in
character in the world. See `QUESTIONS.md` item 5.

**Attempt to unblock it (same session).** A copy of the server's worldprops now
lives in `tools/testworld.conf` with `new_player_location = "3222,3218,0"`, passed
as the server's config-file argument, so `2009scape-master/` is untouched; the
server accepts a path relative to `Server/` only, because the parser prefixes the
argument with the working directory. The existing character still came back at
tutorial stage 71: editing its save (`core_data.location`, `tutorial:stage`,
`tutorial:complete`, varp 281), with the server stopped and the file confirmed not
to be rewritten, does not help, because `TutorialLoginCheck` reads
`tutorial:complete` from the live attribute map and otherwise runs
`TutorialStage.load(stage)`, which is what teleports. A new account was not
possible either - the login screen's username field does not take typed keys under
Xvfb in this session, so the account name could not be changed (recorded as
`QUESTIONS.md` item 6, `RUNNING.md` "What did not work"). The route that does work
is the in-game skip: Skippy in the first room, then Terrova in the last.

### Step 96 follow-up - the input problem was two problems (2026-12-01)

The unblocking session had started the client with **no window manager** on `:99`
(an earlier `podman exec -d ... openbox` had exited), which is why keypresses did
nothing: X11 hands Java keyboard focus only through a window manager, and
`RUNNING.md` already records that. After openbox was started the window took its
title bar, the client's title showed `9Lite - Testertest12`, and middle-drag camera
rotation and clicks worked - but typing into the login screen's username field
still changed nothing and no caret ever appeared, so that field is most likely
display-only in this fork (a different account would come from `Main Menu`).
Question 6 was rewritten to say exactly that.

A canvas focus tap (`Rt4ClientAdapter`) was written while the cause was still
unclear; it made no difference in the run after openbox started and was reverted,
so no unverified client change is in the tree from this attempt. What is left to
try for the test account is finishing the tutorial in game, which needs a person:
Skippy in the first room, Terrova (the magic instructor) in the last, or the
`I'm ready to go now` line at 100%.

## Step 97 - Settings reference generated from the code (2026-12-01)

Documentation had drifted far enough to be wrong: `README_9LITE.md` still
described three config groups (Chat, Graphics, Camera) and claimed the plugin
registry held "Camera, Graphics, XP Tracker" with "no overlay layer yet", while
the tree has 36 groups, about 199 options and an overlay layer that plugins draw
through. Rather than retype the tables again, they are now generated.

**`tools/gen_settings.py`** walks `shell/.../plugins/**/*Config.java`, reads each
`@ConfigGroup` (literal or the `GROUP` constant), and for every `@ConfigItem`
that has a `default ... () { return ...; }` it records the panel name, the config
key and the default, ordered by the item's `position`. It writes
`docs/SETTINGS.md` - one table per group, 199 settings in 36 groups - and
`--check` re-generates in memory and fails if the file on disk differs.

Two details the first drafts got wrong and the code now handles: annotations are
closed by parenthesis counting, because RuneLite's configs contain `set...` items
whose annotation is followed by a method declaration (a lazy regex ran through
them and attributed the next item's key to the previous row), and an item with an
empty `name` falls back to its method name in words, which is how RuneLite's list
options are declared.

**`README_9LITE.md`**: the three hand-written tables are replaced by the pointer
to `docs/SETTINGS.md` plus a "what the option means in this client" list; the
plugin table now points at `docs/PLUGINS.md` and names the set; the stale
"hardcoded registry (Camera, Graphics, XP Tracker)" and "no overlay layer" claims
are corrected; the status line no longer says XP Tracker is the only plugin.
`docs/PLUGINS.md` links the reference from its opening paragraph.

**Checked:** the generator runs clean and is idempotent (`--check` passes after a
write); spot-checked tables match their source (Ground Items' highlighted/hidden
lists and `showHighlightedOnly`, Agility's three options, Timers' two, Camera's
fifteen in `position` order); every `*Config.java` in the tree (37 files, one with
no options) appears or is accounted for. No Java changed, and
`:client:compileJava :shell:compileJava` still builds.

## Step 98 - Metronome (2026-12-01)

The last piece of the quality-of-life pack. RuneLite's metronome plays a short
tick at the start of every game tick and has no visual output, which is why it sat
"blocked" for so long: headless Xvfb has no audio device, so nothing about it can
be heard here.

**What it does.** `MetronomePlugin` subscribes to `GameTick` (600 ms, forwarded by
`Rt4EventBridge`), reads RuneLite's one setting - `metronomeVolume`, 0-100,
default 50 - and plays a click. One tick at a time: if a tick is still being
written when the next arrives it is dropped, so a slow device cannot accumulate a
queue of late clicks.

**No audio asset.** The click is synthesised in `tickPcm`: a 40 ms, 1 kHz sine at
22.05 kHz mono 16-bit with a 3 ms fade-in and a 12 ms exponential decay, scaled by
the volume and capped at 0.9 of full scale so it does not clip. That keeps
RuneLite's own tick sound out of the tree entirely, so the asset audit stays
clean. Playback goes through a lazily opened `SourceDataLine` on a daemon thread;
a machine with no device logs one line ("Metronome: no audio device (…), ticks are
silent") and then stops trying instead of logging 1.6 times a second.

**Checked:**
* `:shell:compileJava` builds, and the plugin registers (the client log prints
  `Metronome: a tick every game tick, volume 50` on start-up in a headless run).
* The PCM itself, with a throwaway `main` in the plugin's package against the
  built classes and the AppImage's guice jar: 1,764 bytes = 882 samples = 40.0 ms;
  peak 22,361 at volume 100, exactly half that at 50, and all zeros at 0.
* The login screen still renders with the plugin enabled and the sidebar intact.

### Not verified

The sound. Nothing in this container can play or capture it, and no game tick
fires without a logged-in character anyway, so the playback path (line open,
`write`, the no-device branch) has not been executed. It needs one minute on the
real machine: enable Metronome, log in, and listen for a click every 0.6 s; set
the volume to 0 and confirm silence.

### Step 98 addendum - what the live session showed (2026-12-01)

Headless login works again, which let the metronome run against a real game
clock. Two things were confirmed and one environment trap was found and fixed.

The trap: `client/config.json` is not where the display mode is stored. It is
byte `0x17` of `${TMPDIR:-/tmp}/jagex_runescape_preferences.dat` (`2` = HD,
`0` = fixed SD), and it had been left on HD. On login the display script applies
that mode, `client.mainLoad` calls `setWindowMode(false, 2, …)`, the HD branch
reaches `GlRenderer.init` and JOGL dies on GLX under llvmpipe. That is the
documented "HD does not start under Xvfb" crash, not a regression - and it also
explains why clicking `Graphics Options` at the login screen is fatal. With the
byte at `0` the log shows `setWindowMode replace=false new=0 useHD=false` and the
login completes. This is written up in `RUNNING.md` together with the maximized
window's real click coordinates.

The metronome, verified: in the logged-in session the plugin received game ticks
and logged exactly one
`Metronome: no audio device (line with format PCM_SIGNED 22050.0 Hz, 16 bit,
mono, 2 bytes/frame, little-endian not supported.), ticks are silent`.
That exercises the whole path up to the sound card - the tick subscription, the
volume read, `tickPcm`, the line open and the one-shot fallback - and shows the
format asked for is the mono 22.05 kHz one and that the failure does not repeat.
What is left is only whether the click is audible on a machine with audio.

## Step 99 - Drops hover: the menu order was not what it looked like (2026-12-01)

Step 96 assumed RT4 posts the menu entries top row first, so `pending.get(0)` was
"the row the player would act on". With a working headless login it could finally
be watched: a temporary print in `onPostMenuSort` showed `top=Cancel target=
npc=null` **every single time**, including while the cursor sat on a chicken - the
first entry RT4 posts is the `Cancel` row, which carries no NPC. The panel
therefore never followed the cursor, and no amount of hovering could have fixed
it: the lookup was reading the wrong row by construction.

The fix drops the positional assumption. Every NPC row of a menu points at the
same NPC, so the plugin now scans the collected entries and takes the first one
that has an NPC at all; `Cancel`, `Walk here` and the object entries have none and
are skipped, which leaves the panel empty over bare ground, as it should be.

**Checked in a live session (SD, Xvfb, local server):**
* hovering a chicken logged `DROPSHOVER npc=41/Chicken`, and moving back to grass
  logged `npc=null` straight away;
* `DropsData.nameForId(41)` returns `Chicken` and `DropsData.forName("Chicken")`
  returns 5 rows, so the hovered id reaches a real table;
* the temporary print was removed again and `:shell:compileJava` builds.

Not captured: a screenshot of the panel itself showing that table. The sidebar in
the headless window moves as panels open and close, and every attempt to line the
camera and cursor up for a picture cost more than the check was worth - the log
line plus the data check above cover the same path. Worth one glance on the real
machine when you next hover an NPC.

## Step 100 - Farming: region grouping and a generated table (2026-12-01)

The farming panel listed 45 patches as one flat list. RuneLite's farming tab
groups them under the region each patch belongs to, and the hand-written table
that fed 9Lite's panel was copied out of the server by hand, which is exactly the
kind of thing that drifts.

**Region grouping.** `FarmingData.Patch` and `Bin` gained a `region`, and the
panel now builds a `TreeMap` of region to rows, sorts each bucket growing-first
and then by patch name, and puts a bold heading above each group. The region
names are RuneLite's `FarmingWorld` names for the same places, and the places
RuneLite folds into a bigger region are folded the same way here (the Port
Phasmatys allotments, herb and flower patches and the Canifis mushroom all live
under "Morytania"; the McGrubor's Wood hops are under "Seers' Village").
25 regions cover the 45 patches. No RuneLite code was copied for this - the
region names are place names, and the grouping is our own code - so there is no
new entry in `docs/THIRD_PARTY.md`.

**The generated table.** `tools/gen_farming.py` reads three of 2009scape's files
(read-only) and rewrites the marked blocks in `FarmingData.java`:

* `FarmingPatch.kt` -> the 45 patches, with the display name derived from the
  enum name (`S_FALADOR_ALLOTMENT_NW` -> `S Falador Allotment NW`: every token
  capitalised, compass tokens left upper case) and the region from the script's
  own table;
* `PatchType.kt` -> the 22 patch types and their `stageGrowthTime`, which
  replaces the hand-written `stageMinutes` switch;
* `Plantable.kt` -> the 69 crops (name, first state, stages, patch type),
  skipping the entries with a negative stage count such as the scarecrow.

`--check` regenerates in memory and fails when the Java file differs, so a stale
table is caught by a command instead of in game. A second run is a no-op.

**Checked:**
* `python3 tools/gen_farming.py` writes 45 patches, 69 crops and 22 patch types;
  running it twice leaves the file unchanged and `--check` reports it current.
* `:shell:compileJava :client:compileJava` builds.
* A throwaway `main` in the farming package printed: 25 regions, 45 patches,
  69 crops; `stageMinutes` unchanged for every kind (allotment 10, hops 10, bush
  20, tree 40, spirit tree 295, cactus 60, calquat 160, evil turnip 5, unknown
  0); `checkable("TREE_PATCH")` true and `("ALLOTMENT")` false; `parse("ALLOTMENT",
  6)` -> potato seed, stage 0; `parseGrown("TREE_PATCH", 13)` -> oak sapling.
* The panel itself, headless and before login (every varbit reads 0, so every
  patch shows "Weeds"): `docs/screenshots/farming_regions_headless.png` shows the
  headings "Ardougne", "Brimhaven", "Catherby", "Champions' Guild" in alphabetical
  order with their patches beneath, each patch's name above its state - the same
  shape as RuneLite's farming tab.

### Still not ported

RuneLite's "next growth tick" header (the client is not told when the server's
five-minute tick lands), compost and protection payments on the patches, and the
"current region only" filter, which needs each patch's map square - that is not
in `FarmingPatch.kt`, and the farmer NPC spawns only place 25 of the 45 patches.

## Step 101 - Shop stock panel (2026-12-01)

RuneLite core has no shop plugin: shop handling lives in the hub ("Shop Prices"
annotates the shop interface, which this client draws itself and which the shell
cannot paint into). So this is a 9Lite panel in the shape the Drops and Quest
List panels already use - a search field, then rows - over the server's own shop
data.

**How it is built:**
* `tools/gen_shops.py` reads `2009scape-master/.../shops.json` and writes
  `shell/.../plugins/shop/shops.txt`, one line per shop:
  `id|title|currency|general|item:amount,item:amount,...`. `--check` regenerates
  in memory and fails when the resource differs, so the table cannot drift from
  the server.
* `ShopData.java` parses the resource once (`all()`, `search(query)`); it knows
  nothing about the client.
* `ShopPanel.java` is the Drops panel's shape: type a shop's name and either the
  matching shops (title and how many items each stocks) or, once one shop is
  identified - an exact title, or the only match - that shop's stock: item, how
  many it starts with, what it is worth, and the currency when it is not coins.
* `ShopConfig.java` has one option, `Show prices`, and `ShopPlugin.java` wraps
  the panel; `LitePluginManager` registers it after the Quest List, and
  `LiteIcons` gained a coin-purse icon for `shop` so it is findable in the strip.

**Checked:**
* `python3 tools/gen_shops.py` writes 245 shops and 2481 stock rows, and
  `--check` reports the resource current; `python3 tools/gen_farming.py --check`
  and `python3 tools/gen_settings.py --check` are current too (`SETTINGS.md`
  gained its `## Shop (shop)` section from the new config).
* A throwaway `main` in the shop package printed: `shops=245 stockRows=2481`;
  `search("edgeville")` -> "Edgeville General Store", 11 items, currency 995,
  general store; `search("ava")` first row `314:1000`; `search("zzzz")` empty -
  the search returns nothing rather than everything.
* The panel, rendered on the headless display against a real `ConfigManager`
  (no game, no cache): `docs/screenshots/shop_panel_headless.png` shows the
  search box, "22 shops match." and rows such as "Edgeville General Store / 11
  items". The stock view renders too and says "Edgeville General Store - general
  store" with rows like "item 1931 / 30 in stock".
* That render is also how a real bug was found: `ObjTypeList.get` dereferences
  the cache archive and threw a `NullPointerException` inside the search box's
  document listener when the panel was filled before login. `ShopPanel` now
  checks `ObjTypeList.archive` before naming or pricing an item, so a pre-login
  panel shows "item 1931" and the plain count instead of dying.
* The sidebar icon: a throwaway `main` asked `LiteIcons.forPlugin("shop", "")`
  for the icon and printed `shop 16x16 sameAsGeneric=false` against an unknown
  plugin's fallback, so the strip gets the drawn coin purse rather than the
  generic panel glyph (`docs/screenshots/shop_icon.png`, purse left, generic
  right). The icon is visible in the client's sidebar on the login screen.
* `:shell:compileJava` builds.

**Not verified:**
* Opening the panel in the running client: the sidebar icon is there by the same
  registration the other panels use and the panel class is the one rendered
  above, but a full login was not available this session (the test account is
  still on Tutorial Island), so the in-game item names and prices are unconfirmed
  - those cells come from `ObjTypeList` and `ItemPrices`, which the Drops and
  Loot Tracker panels already use in game.
* Live shelf quantities: the client is only told a shop's contents while the shop
  interface is open, and the panel is a static table, so it shows the starting
  stock rather than what is on the shelf right now.

## Step 102 - Plugin list: RuneLite's rows and a search box (2026-12-01)

The plugin list was 9Lite's own shape: a checkbox, the plugin icon, a two-line
name-and-description row and a ">" arrow. RuneLite's list is a search box over
20-pixel rows of name, settings gear and switch, and that is what this now is.

**What changed (all in `LitePluginListPanel`, plus icons in `LiteIcons`):**
* A search box at the top with RuneLite's magnifier, filtering as you type on
  the plugin's name, description, config name and the descriptor's `tags` -
  `LitePluginManager.PluginEntry` now keeps `tags` so the box can match them,
  which is what RuneLite's `SearchablePlugin` keywords do. No match says "No
  plugins match." rather than showing an empty box.
* Rows are RuneLite's: the name in white with the description as a tooltip
  ("Name:<br>description"), the configuration gear (the vendored
  `config_icon.png`, only when the plugin has settings) and an on/off switch
  drawn here as `LiteIcons.TOGGLE_ON`/`TOGGLE_OFF` - green with the knob right
  when on, grey with it left when off - with RuneLite's "Enable plugin" /
  "Disable plugin" tooltips. The plugin icon left the row because RuneLite's
  list has none, and five plugins share the generic drawn icon, which made a
  column of identical red pennants.
* Clicking a row still opens that plugin's settings card with its "< Back" line;
  the gear does the same. The `JCheckBox` is gone.

**Checked** (headless display, a harness that builds a real `ConfigManager`,
`EventBus`, `OverlayLayer` and `LitePluginManager` and shows the panel in a
frame - no game needed):
* `entries=39`; `docs/screenshots/plugin_list_headless.png` shows "Plugins", the
  magnifier, and 39 rows (GPU, Camera, ... Shop Stock, Fishing, Woodcutting,
  Mining, Interact Highlight) each with a gear and a green switch; the list
  scrolls past the panel's height as before.
* Searching `zoom` left exactly two rows, Camera and Minimap - their
  descriptions mention zoom - with the query shown in the box.
* Clicking a switch with `xdotool` on the headless display turned Entity Hider
  off: the row's switch went grey with the knob left
  (`docs/screenshots/plugin_list_switches_headless.png`), and
  `/tmp/plugui.json` gained `"liteplugins": {"entityhider": "false"}`, so the
  switch runs `LitePluginManager.setEnabled` and persists like the checkbox did.
* Clicking a row opened that plugin's settings: "< Back", the plugin's name and
  its config items (Idle Notifier's two options) - the settings card and
  `LiteConfigPanel` still work after the rewrite.
* `:shell:compileJava` builds.

**Bug found and fixed on the way:** the first version gave each row a preferred
size of `(0, 20)` for RuneLite's row height. `DynamicGridLayout` sizes its
columns from the rows' preferred widths, so the column got 0 width and the whole
list drew blank under the search box. The row now overrides `getPreferredSize`
to keep its natural width and force the 20-pixel height.

**Not verified:** the list inside the running client. It is the same panel class
and the same registration the client uses, and the switch and settings paths are
exercised above, but the sidebar was not opened in a live session this time.

## Step 103 - Commands panel: `::` without the chat line (2026-12-01)

The blocker behind every "not verified in game" note since step 95 was the test
account sitting on Tutorial Island: the tutorial replaces the chat box with its
own panel, so there is no line to type `::` on, and the last stage ("speak with
Terrova") could not be finished because the NPC was not where the boat dropped
the player.

**What the client already did.** Nothing was missing in the protocol. Reading
`ScriptRunner` (cs2 opcode 5008) and `rt4/Cheat.java`: text that starts with `::`
is not sent as public chat - it goes to `Cheat.execute`, which ends in
`sendCheatPacket`, writing `ClientProt.CLIENT_CHEAT` (opcode 44) with everything
after the `::`. The server decodes opcode 44 as `COMMAND` and runs it through its
`CommandSystem` (`TeleportCommandSet` defines `::to <name>` and `::tele`). So the
commands work; what was missing was a way to *enter* one while the chat line is
gone.

**What was built (all 9Lite's own, no RuneLite code copied):**
* `plugins/commands/CommandPlugin.java` - queues a command from the Swing thread
  and runs `Cheat.execute(JagString.parse("::" + command))` on the client's own
  thread from `GameTick`, so the packet is written and flushed with the game's
  cycle. A leading `::` in the input is accepted and dropped.
* `plugins/commands/CommandPanel.java` - the field and a Send button (Enter in
  the field sends too), a status line that says `Queued ::<command>` (not
  "Sent": the server's answer appears in the game's own chat), and one button per
  destination in the server's `::to` list.
* `plugins/commands/TeleportData.java` + `tools/gen_teleports.py` - 58
  destinations generated from `ServerConstants.TELEPORT_DESTINATIONS` into
  `teleports.txt`, with `--check`, like the other generators.
* `LitePluginManager` registers it after the Shop panel; `LiteIcons` gained a
  drawn terminal icon (`case "commands"`), so the sidebar shows a dark box with a
  green prompt rather than the generic pennant.

**Checked in game** (Xvfb `:99`, SD, local 2009scape server from
`tools/testworld.conf`, account `Testertest12`, which was on Tutorial Island):
* `docs/screenshots/commands_panel_headless.png` - the panel in the sidebar:
  "Commands", the hint, the field and Send, "Teleports (58)" and its buttons.
* Clicking `Lumbridge` set the status to `Queued ::to lumbridge` and the
  character left Tutorial Island: the scene changed from the tutorial's fence and
  river to the mainland.
* Typing `to varrock` into the field and pressing Enter set `Queued ::to
  varrock` and the character arrived in Varrock -
  `docs/screenshots/commands_varrock_headless.png` shows the Varrock bank area
  with the panel open. That exercises the field, Enter, the queue, the game-tick
  send and the server's `::to` in one go.
* `:shell:compileJava` builds; `gen_teleports.py --check`, `gen_shops.py
  --check`, `gen_farming.py --check` and `gen_settings.py --check` are current.

**Also fixed:** `LitePluginManager.groupOf` dereferenced its argument, so a
plugin registered without a config class would have thrown from the
config-changed handler on the first settings change anywhere. It now returns the
empty group for null, which is what lets Commands have no config of its own.

**Not verified:**
* A server that does not make the player an admin: the panel would queue the
  command and the server would refuse it, with the refusal in the game chat. Only
  the local test world was tried.
* HD: the session was SD, since HD under Xvfb crashes in JOGL on this machine.
* The tutorial's own completion: teleporting does not mark the tutorial done, so
  its interface keeps showing; the character is simply on the mainland.

## Step 104 - GPU plugin: no GL calls from Swing (2026-12-01)

**Symptom.** Enabling the GPU plugin from the plugin list, or changing any of its
settings, killed the client while it was in HD. The two crash dumps the desktop
recorded for the packaged build (`coredumpctl`, `LiteUI` under
`/tmp/.mount_9Lite-*`) both died on the **AWT-EventQueue** thread in JOGL:

```
#7  __restore_rt (libc.so.6)
#8  glEnable (libGLdispatch.so.0 + 0x1d029)      <- fatal
```

**Cause.** `GraphicsPlugin.startUp()` called `GlRenderer.setFogEnabled(...)`
(`glEnable`/`glDisable`), and `GameShell.applyFpsConfig()` called
`GlRenderer.setSwapInterval(...)` (`gl.setSwapInterval`). Both were fine at
startup, when there is no context yet, and fine from the game thread, but
`startUp` also runs on Swing: `LitePluginManager.setEnabled` from the plugin
list's switch and `onConfigChanged` from every settings change. A GL call
dispatched from a thread that has no context current aborts the whole JVM - not
a Java exception, a SIGABRT from libGLdispatch - so the client vanished the
moment the GPU plugin was touched after HD was up.

**Fix.** Three changes, all about keeping GL on the thread that owns it:

* `GraphicsPlugin.startUp` no longer calls the renderer at all. It sets the
  flags and invalidates the fog parameters (plain Java); the fog override is
  already applied inside `GlRenderer.setFogEnabled`, which the scene calls every
  frame, so the next frame on the game thread is what makes "Remove fog" visible.
* `GlRenderer.setSwapInterval` only records the request
  (`pendingSwapInterval`); `GlRenderer.swapBuffers`, which runs on the game
  thread each frame with the context current, applies it before the swap. The
  initial `applyFpsConfig` therefore still takes effect on the first frame.
* `GlRenderer.ownsGlContext()` (the game thread, or nobody yet) and a guard in
  `setFogEnabled`: an off-thread call is dropped instead of aborting the JVM.
  The state is left alone, so the next frame from the game thread applies it.

**Checked**

* `:shell:compileJava :client:compileJava` builds.
* A harness against the built client jar ran the paths from a non-game thread:
  `swing thread owns the context: false`, `client thread owns the context: true`,
  `setSwapInterval from swing queued: 7 (expect 7, applied on the next swap)`,
  `setFogEnabled from swing with no context: no crash` - the guard and the
  deferred swap interval both behave, and no GL call leaves the game thread.
* Headless SD run with the plugin enabled: `GPU: draw distance 80 tiles, scene
  104 tiles (13 chunks), extended scene true, fog on`, client stayed up. (The
  first attempt hit the known JOGL/llvmpipe startup crash in
  `SharedResourceRunner` -> `glXQueryDrawable`, which is the headless-Mesa flake,
  not this path: the retry ran.)

**Not verified:** the actual reproduction needs HD with a live context and a
switch click, which Xvfb cannot provide - that is the user's check on the real
GPU, and it is the case the dumps describe. `GlSprite` creation in the infobox
icons (`ItemChargeIcons`, `TimerIcons`, `SkillSprites`) is only reached from the
overlay draw on the game thread, so it was left as it is.

## Step 105 - Real-GPU check of the GPU plugin (2026-12-01)

The user asked for this test on his own display ("use my real GPU and do the
test"), which is the one exception to the headless rule. The client ran in HD on
`DISPLAY=:0` (XWayland), NVIDIA RTX 4090, 2560x1366 window on the secondary
144 Hz panel, against the local test server; the mouse was moved only inside the
client window, and the display, config and saves were restored afterwards.

**What the log showed**

| Line | Meaning |
|---|---|
| `MSAA: driver offers 2,4,8 samples` / `MSAA: requested 4x, granted 4x` | HD context up on the real driver with 4x multisampling |
| `GPU: draw distance 74 tiles, scene 104 tiles (13 chunks), extended scene true, fog off` | the GPU plugin's `startUp` ran from the settings panel |
| `FPS: 144 fps target, monitor 144 Hz, vsync on` | frame pacing applied from the panel, no abort |

**The crash path, exercised on the real GPU (all of it survived)**

1. Plugin list -> GPU row -> gear -> changed **Draw distance** (75 -> 74):
   `GPU: ...` re-applied from Swing, client kept rendering. This is the call that
   used to reach `glEnable` on `AWT-EventQueue` and abort the JVM.
2. Switch **off** (`liteplugins.graphics = false`), then **on** again: `startUp`
   ran from Swing a second time, `FPS: 144 ... vsync on` followed it, client
   alive.
3. **Vsync** toggled on from the panel: `GlRenderer.setSwapInterval` recorded the
   request and `swapBuffers` applied it on the game thread, as designed.

**Bug found and fixed on the way.** The plugin's `startUp` runs before the shell
has given the canvas a peer, so `GameShell.applyFpsConfig` could not read the
display device and fell back to **60 Hz**, capping a 144 Hz panel at 60 fps until
the next settings change (`FPS: 60 fps target, monitor 60 Hz` appeared right
after `GPU: ...` at startup). `applyFpsConfig` now keeps the last rate it could
actually read (`lastMonitorRate`) and only replaces it with a fresh one; the
restart shows `FPS: 144 fps target, monitor 144 Hz` from the plugin's own call.

**Seen.** `docs/screenshots/gpu_real_hd_login.png` - HD login screen on the 4090
with fog off over the castle courtyard, water with its specular highlights,
anti-aliased edges, and the plugin list open beside it (GPU at the top, switch
on).

**Left as is:** anti-aliasing in the GPU panel is an integer spinner, so it takes
5 as happily as 4; RuneLite's is a dropdown of 0/2/4/8/16. Worth matching when
the config panel gets enums. Restored afterwards: `client/config.json` back to
`192.168.0.16`, `9lite-config.json` back to `{"grounditems": "true"}`, HD
preference unchanged, local server stopped, no `hs_err` files left.

## Step 106 - HD on the real GPU with the session locked (2026-12-01)

The user asked whether the real-GPU test can run while the screen is locked.
Rendering: yes. Clicking: no.

**Run.** `loginctl lock-session 2` (`LockedHint=yes`, `kscreenlocker_greet`
running), then the client on `DISPLAY=:0` in HD, GPU plugin enabled through
`9lite-config.json` (no input available):

* `MSAA: driver offers 2,4,8 samples` -> `MSAA: requested 4x, granted 4x`: the
  context came up on the NVIDIA driver with the lock screen covering the output.
* `GPU: draw distance 75 tiles, scene 104 tiles (13 chunks), ...` and
  `FPS: 144 fps target, monitor 144 Hz` - the step-105 fixes hold here too.
* Alive after about 3.5 minutes, ~103 MB RSS, no `hs_err`, no SIGSEGV.
* Still drawing: two `import` captures 6 s apart differ in 2.1 M of 3.5 M pixels
  (60.6%), so frames kept being produced behind the lock screen.
  `docs/screenshots/gpu_locked_hd_login.png` is one of those captures - the HD
  login scene read straight out of the X window while the session was locked.

**Limit.** X input does not reach the app while locked (it belongs to the lock
screen), so plugin switches and settings panels cannot be clicked in this state.
Enabling the plugin from the config file exercises `startUp` at launch but not
the "toggle while HD is live" sequence; that one is step 105, unlocked.

**Not tested:** output blanking (DPMS off) during the lock - the client survived
the locked-but-lit case, but the screen was not forced off.

## Step 107 - Packaged build on the real GPU while locked, and live panels headless (2026-12-01)

The user left the session locked and asked for whatever could be tested in that
state. Two tracks ran.

### A. AppImage on the 4090, session locked, screens going off by themselves

`NINE_LITE_DATA_DIR` was pointed at a scratch copy, so the user's `~/.9lite`
settings were never modified. His real configuration is **scene 21 chunks
(draw distance 93)** - bigger than the defaults, and the combination step 83
could not check.

| Run | Result |
|---|---|
| his config: 93 tiles, 21 chunks, HD | `GPU: draw distance 93 tiles, scene 168 tiles (21 chunks)`, `MSAA: requested 4x, granted 4x`, `FPS: 144 fps target, monitor 144 Hz`; alive ~6 min, 864-890 MB RSS, no crash |
| MSAA 8x | `MSAA: requested 8x, granted 8x` - the driver's maximum; no crash |
| Anisotropic 16x, 13 chunks | `Anisotropy: requested 16x, using 16x (driver max 16x)`, `MSAA: 4x granted`; 746 MB RSS |
| 63 chunks (config maximum) | `Scene: 504 x 504 tiles (63 chunks), server area inset by 200 tiles, culling radius 253`; no crash, ~797 MB RSS at the login screen (only 2 of 18 regions loaded there, so this is not the in-game figure) |

**Display blanking.** KDE blanked all three outputs during the lock on its own
(`/sys/class/drm/card1-DP-*/dpms` went to `Off`); the client kept rendering and
never lost its GL context across those runs. Screenshots stopped being possible
after the blank (`import` began failing on every window), which is what the
blanked outputs explain.

**Not attributable:** `nvidia-smi` read 100% GPU and ~19 GB VRAM even with no
client running, so those numbers belong to other programs on this machine, not
to 9Lite. Per-process VRAM for JOGL is not exposed, so the client's own VRAM
figure is unknown.

### B. Live client, headless (`:99`, SD) - panels

* **Plugin list verified in a running client** (`docs/screenshots/plugin_list_live_client.png`):
  search box, 39 rows, gear and green switch per row, GPU first. This closes the
  "not verified in game" note on step 102.
* **Shop Stock opened from the sidebar** and shows "Type a shop's name." - the
  panel and its empty state work live (step 101's note said the panel had only
  ever been rendered offscreen).
* Farming ("Nothing planted.") and Loot Tracker ("You have not picked anything
  up yet.") panels render live too.
* **Not verified:** typing into the Shop panel's field. Neither clicks nor keys
  reached it in this session (the sidebar buttons took clicks, the panel field
  and the login canvas did not), so shop search results and their item names are
  still unconfirmed in a live client. Doing that needs a working input path -
  the next session should log in first and retry, or the user can type one shop
  name in-game.

Restored afterwards: `client/config.json` back to the LAN address, HD preference
back to 2, local server stopped, JOGL `hs_err` from the known headless startup
crash deleted, scratch data directory removed. The user's session is still
locked (that came from step 106) and `~/.9lite` was not touched.

## Step 108 - Anti-aliasing is a dropdown, not a spinner (2026-12-01)

Step 105 left this open: "anti-aliasing in the GPU panel is an integer spinner,
so it takes 5 as happily as 4; RuneLite's is a dropdown of 0/2/4/8/16."

The config panel already knew how to draw a dropdown - `LiteConfigPanel.control`
turns any enum-typed config item into a `JComboBox` of its constants, and
`ConfigManager` already stores and reads enum values (by name, falling back to the
display text for older files). Nothing was using it for the GPU settings, so the
fix is to make the setting an enum:

* `plugins/lite/AntiAliasingMode.java` (new): `DISABLED`, `MSAA_2`, `MSAA_4`,
  `MSAA_8`, `MSAA_16` with RuneLite's labels and sample counts, and a
  `samples()` accessor for the number `GlRenderer` wants.
* `GraphicsConfig.msaaSamples()` returns `AntiAliasingMode` (default `MSAA_4`)
  instead of `int`; `GraphicsPlugin.startUp` passes `config.msaaSamples().samples()`
  to `GlobalConfig.MSAA_SAMPLES`. Nothing below the config changed: the renderer
  still takes an int, still clamps it to what the driver offers, and still logs
  `MSAA: requested Nx, granted Mx`.

**Checked, in a live headless client (SD, Xvfb :99, no server needed - the GPU
card is reachable from the plugin list without logging in):**

* The GPU settings card now shows **Anti-aliasing** as a dropdown reading
  "MSAA x4", and opening it lists Disabled, MSAA x2, MSAA x4 (checked), MSAA x8,
  MSAA x16 - RuneLite's list and wording.
  `docs/screenshots/gpu_panel_aa_dropdown.png`,
  `docs/screenshots/gpu_panel_aa_dropdown_open.png`.
* Choosing **MSAA x8** wrote `"msaaSamples": "MSAA_8"` into
  `client/9lite-config.json`, and the plugin re-ran on the change (`GPU: draw
  distance 75 tiles ...` appears again in the log).
* Restarting the client reads it back: the panel opens showing **MSAA x8**, so the
  enum survives the config round trip.
* The last hop - enum to context - is step 107's 8x run, which logged
  `MSAA: requested 8x, granted 8x` from a stored value in the same config group.
* `:shell:compileJava :client:compileJava` builds; `python3 tools/gen_settings.py`
  regenerates `docs/SETTINGS.md` (now "MSAA_4" rather than "4") and `--check`
  reports it current.

**Not tested here:** the dropdown against a live HD context on the real GPU -
that needs the display, and the value it feeds is the one step 107 already ran at
8x by hand. Worth one click on the panel when the machine is unlocked.

**One trap for later:** the client's own `config.json` still carries its own
`msaaSamples` (printed at startup as `Config: MSAA samples = N`), and it is loaded
*before* the plugins. The shell's plugin `startUp` overwrites `GlobalConfig` after
that, so the 9Lite setting wins - but a future reader looking only at the client
config would be misled by that line.

Restored afterwards: `client/9lite-config.json` back to its previous contents,
`client/config.json` still on the LAN address, HD preference unchanged, no client
or Java processes left running.

## Step 109 - Clicking past the server's walk limit and still getting there (2026-12-01)

Requested: "let a player click somewhere outside of what the server allows, and
walk to that position on its own."

**What was actually in the way.** Not the click handler - the protocol. The
2009scape server clamps every walk to `ServerConstants.MAX_PATHFIND_DISTANCE`
(25) tiles and pathfinds from there (`PacketProcessor.processWalkPacket`), so a
click into the extra terrain the scene-size setting loaded walks you 24 tiles and
stops. The client side is worse than that: the ground click only sends a packet
when its own `PathFinder.findPath` found a route, and it sends the packet itself,
so a click past the loaded collision data sends nothing at all. That is why the
slider's extra terrain appeared to be scenery you could not reach.

**What was added.** `client/src/main/java/rt4/FarWalk.java` (9Lite code, no
RuneLite source involved):

* a ground click farther than 24 tiles (Chebyshev) is remembered as a **world**
  tile, not a scene tile, so it survives the scene recentring as the player walks;
* the first leg is sent from the click itself, and every time the player comes to
  a stop (2 idle ticks) the next leg is walked - 16 tiles at a time, inside the
  server's 25-tile clamp, so the server accepts every leg whole;
* the destination is recomputed into scene coordinates each time, so the target
  only has to be in range of the *current* scene, never loaded ahead of time;
* three failed legs in a row, a plane change, leaving the game, turning the
  setting off, or any other menu click cancels the walk. Arrival prints
  `FarWalk: arrived at <x>,<y>`;
* the switch is the GPU plugin's **Walk to far tiles** (`walkToFarTiles`, on by
  default, `GlobalConfig.WALK_TO_FAR_TILES`), because the feature exists for
  "Scene size (chunks)".

Hooked in two places, since both are live click paths: `Protocol`'s
`viewportWalkState` / `clickTileX` walk (the one the SD click test actually
reaches) and `MiniMenu`'s `WALK_HERE`/`keyInt == 1` branch. A click inside 24
tiles takes neither hook: it returns immediately and the ordinary path is used
unchanged.

**Checked, live, headless (SD, Xvfb :99, local 2009scape server, `127.0.0.1`,
throwaway account):**

* Clicking nearby ground logs nothing from FarWalk and walks exactly as before
  (`grep -c FarWalk` = 0), so the normal path is untouched.
* To exercise it in SD - where the view only reaches about 25 tiles - the reach
  and leg constants were temporarily set to 6 and 4 and the client rebuilt. A
  click 9 tiles out logged `FarWalk: target 3231,3244 (17 tiles)`, then
  `leg 4 of 17 -> ...`, `leg 4 of 13`, `leg 1 of 1`, and finally
  `FarWalk: arrived at 3231,3244`: the player walked the whole way to a tile the
  server would never have accepted in one click. Constants were then restored to
  24/16 and the client rebuilt.
* A first version had a real bug the test caught: `remainingTiles()` returned the
  target's scene coordinate instead of the distance to it, so the walk never
  saw itself arrive and kept re-sending the last leg. Fixed before the run above.

**Not verified / limits:**

* The 24-tile reach and 16-tile legs at full size were never clicked in HD (the
  view has to reach past the server's area, which only HD on the real GPU does
  here); the logic is the same code that ran with 6/4.
* Exactly one leg is *sent* per stop, but the SD log shows the same leg sent two
  or three times before the player moves: movement here is the server's echo of
  the walk, which lags the client by a few ticks, and the idle timer fires before
  it arrives. Harmless (same destination, re-path), but a longer idle timer would
  cut the duplicates. Not changed, because the longer timer was not verified.
* Ground clicks in the 3D view only: a minimap click still goes through the
  server's own clamp and is not driven by this. No destination marker is drawn at
  the far tile.
* `MAX_PATHFIND_DISTANCE` is the local server's value; a server that changes it
  would need the reach constant changed with it.

Restored afterwards: `client/config.json` back to the LAN address, HD preference
back to 2, local server stopped, no `hs_err` files left, `docs/SETTINGS.md`
regenerated (202 settings, now including `walkToFarTiles`).

## Step 110 - Draw distance stops where the world does, one tile at a time (2026-12-01)

Step 109's explanation of the dead zone ("anything past 75 on a 13-chunk scene
draws the same picture") was correct and useless as a setting: the spinner let
the value go to 4096, and every number past the scene's corner was a no-op. Now
the stored number is still tiles - one tile per step - but the range stops at the
last tile that exists.

**What changed:**

* `GlobalConfig.maxDrawDistance()`: the far corner of the loaded square,
  `sceneTiles / 2 * sqrt(2)` rounded up - **74** tiles at 13 chunks (the vanilla
  scene), **119** at 21, **357** at 63. `setDrawDistance` clamps into
  `MIN_DRAW_DISTANCE` (25) .. that, so the number always means something.
* The default draw distance is 74 instead of 75: the same picture as before, one
  tile lower, because 75 was already past the corner.
* `net.runelite.client.config.DynamicRange` (9Lite addition, not RuneLite code):
  a config interface can give a number item its own bounds when they depend on
  another setting. `LiteConfigPanel` uses it for int spinners before falling back
  to `@Range`, and `GraphicsConfig` answers with the draw distance bounds, so the
  spinner's own maximum follows "Scene size (chunks)".
* Typing a number the range refuses used to leave that number sitting in the box
  (Swing's spinner keeps the text until the value is accepted), so the panel could
  show 100 for a draw distance that was really 74. The int spinner now uses a
  `NumberEditor` with an explicit commit: Enter or leaving the field clamps into
  the range and redraws from the model, and Enter is bound over the spinner's own
  action so it takes effect immediately.
* `GPU:` now reports the pair: `GPU: draw distance 74 of 74 tiles (the scene's far
  corner), scene 104 tiles (13 chunks) ...`.

**Checked, live, headless** (SD, Xvfb :99, no server needed - the settings panel
works from the login screen):

| Step | Result |
|---|---|
| startup, 13 chunks | `GPU: draw distance 74 of 74 tiles` - the stored 75 pulls down to the corner |
| typed **40**, Enter | `GPU: draw distance 40 of 74` - applied on Enter, field shows 40 |
| typed **100**, Enter (max 74) | field snaps back to **74**, no config write, no `GPU:` line |
| Scene size typed **21**, Enter | `GPU: draw distance 40 of 119 tiles, scene 168 tiles (21 chunks)` - the max moved with the scene |
| **Up** key twice on the field | `41 of 119`, then `42 of 119` - exactly one tile per step |

**Not verified / limits:**

* The one-tile change was never *looked at* in HD on the real GPU (only HD shows
  the far plane here); the numbers and the applied value were, and the far plane
  is `tiles * 128` as before.
* The panel takes its bounds when it is built, so changing Scene size and going
  straight back to the spinner keeps the old maximum until the card is reopened.
  Noticed in the docs rather than coded around: rebuilding the spinner live would
  fight the user's typing.
* The same "keep the rejected number" behaviour still exists for the double
  spinners; only the int path was changed, because that is where draw distance
  lives.

Restored afterwards: `client/9lite-config.json` lost the `graphics` group the
test created, `client/config.json` still on the LAN address, HD preference 2, no
client or Java processes, `docs/SETTINGS.md` regenerated (202 settings, draw
distance now 74).

## Step 111 - A new AppImage with steps 108-110 in it (2026-12-01)

The AppImage in the repo's parent folder was built at 17:28, before the
anti-aliasing dropdown, the far-walk driver and the draw-distance rework, so
everything from steps 109-110 could only be tried from `./gradlew runShell`.
Rebuilt it from the current tree.

**Build:** `tools/build-appimage.sh /tmp/9Lite-new.AppImage` -> 60 MB, no
changes to the script needed. Built to a temporary path first and only moved
into place once it was verified, so a bad build could not take the working
AppImage with it. The previous binary is at
`/tmp/9Lite-1.0.0-x86_64.prev.AppImage` (outside the repo; /tmp does not survive
a reboot).

**What is in it** (all from the same tree and the same compile as the headless
tests in steps 108-110):

* anti-aliasing as a dropdown (`AntiAliasingMode`, stored as `MSAA_8` etc.);
* draw distance in tiles, one per step, capped at the loaded scene's far corner
  and reported as `N of M tiles` - the packaged `shell.jar` in the payload was
  checked for `net/runelite/client/config/DynamicRange.class`, so the new panel
  bounds are in there;
* far-walk (`walkToFarTiles`, default on).

**Checked:** launched the packaged AppImage headless with an empty data
directory (`tools/vx sh -c 'APPIMAGE_EXTRACT_AND_RUN=1
NINE_LITE_DATA_DIR=/tmp/appdata /tmp/9Lite-new.AppImage'`) from a clean
first-run state. It comes up on the login screen in SD and logs

```
GPU: draw distance 74 of 74 tiles (the scene's far corner), scene 104 tiles (13 chunks), extended scene true, fog off
```

which is the step-110 clamp doing its job on a default install. The window now
opens at its default size, centered (~800x486 at 237,128) instead of the
242-pixel sidebar layout the earlier screenshots were taken at, so the
toolbar's plugin-list icon is not at the old coordinates; the settings panel
was not re-clicked in the packaged build. The same panel was exercised
interactively in step 110 and the classes in the payload are identical, but
that is inference, not a click.

**Housekeeping:** `tools/vx` runs `podman exec ... env -u WAYLAND_DISPLAY
DISPLAY=:99 ... "$@"`, so exported environment variables do not reach the
container. Pass them inside the command (`tools/vx sh -c 'FOO=1 app'`), not as
`FOO=1 tools/vx app`. The first attempt did the latter, so it ignored
`NINE_LITE_DATA_DIR` and started from `~/.9lite` (the real data directory: it
read the user's saved 21-chunk scene and `loadPlugins = false`); nothing was
written to it, and the crash dump that run left behind was removed. A crash
dump is also written if the AppImage runtime process is killed while the JVM is
still mapping the mount: stop the JVM, not the wrapper.

**Next:** the user tests on the 4090 - draw distance should now move one tile
per click and refuse to go past the scene's corner, and the far-walk should
cross the 24-tile server limit without a "nothing happens" click outside it.

## Step 112 - Extended scene: the map and the player were 32 tiles out of place (2026-12-02)

The user reported, in game on a 21-chunk scene: "I can't walk anywhere. The
minimap says I'm in a river, but the world says I'm at a house. As time passes it
gets more and more broken, and I can't click anything anymore." Three separate
bugs, all from the extended scene (step 83) shifting the server's 104 x 104 area
into the middle of a larger scene. All three are exact no-ops at 13 chunks and on
instanced maps, where the offset is zero.

**1. The minimap was anchored in the wrong coordinate space** (`MiniMap.render`).
`renderMap` builds the map sprite from scene tiles `TILE_OFFSET .. TILE_OFFSET +
104`, four pixels a tile, so image pixel 0 is scene tile `TILE_OFFSET`. The blit
anchor was `self.xFine / 32 + 48`, which is in *scene* pixels, so on a 21-chunk
scene (32-tile inset) the map was drawn 32 tiles away from where the player
actually was. The anchor now subtracts `TILE_OFFSET * 4` (and adds it back on the
flipped y axis). Icons, labels, NPC dots and the flag were already drawn relative
to the player, so they belong with the marker, not with the terrain.

**2. One self-position packet did not shift into the scene** (`Protocol.readSelfPlayerInfo`).
`TELEPORT_LOCAL_PLAYER` and `LoginManager.loadRegion` add `TILE_OFFSET` to the
server's local tile; the type-3 branch of the self player update did not. One
server position correction therefore left the player 32 tiles from where the
server had him. A walk is sent as `Camera.origin + clicked tile`, so from then on
every click named the wrong world tile: pathfinding found nothing there, or the
server moved him somewhere else, and the next correction moved him again - the
"gets more and more broken" part. Both coordinates of that teleport now add
`TILE_OFFSET`.

**3. The GPU plugin clamped the draw distance against the previous scene size** (`GraphicsPlugin.startUp`).
`setDrawDistance(config.drawDistance())` ran before `setSceneChunks(...)`, so the
clamp in `GlobalConfig.maxDrawDistance()` used the 13-chunk corner: a 93-tile
draw distance on a 21-chunk scene was silently cut to 74 and logged as
`draw distance 74 of 119`. The scene size is applied first now; the same run logs
`draw distance 93 of 119` and the scene builds with culling radius 93.

### Tested (real display, real GPU)

The user unlocked the screen and offered the 4090 for this, so these runs are on
DP-3 (2560 x 1440, XWayland) with a throwaway data directory
(`NINE_LITE_DATA_DIR=/tmp/9lite-desync`, `sceneChunks = 20` -> 21 chunks,
`drawDistance = 93`, `removeFog = false`) against the local test world. The
client's own audio streams were muted per stream; the sound device was not
touched.

| Check | Result |
|---|---|
| HD on the 4090 | `MSAA: driver offers 2,4,8`, `MSAA: requested 4x, granted 4x`, `driver max 16x` anisotropy, `FPS: 144 fps target, monitor 144 Hz`, no crash and no `hs_err` |
| Scene | `Scene: 168 x 168 tiles (21 chunks), server area inset by 32 tiles, culling radius 93`, `9 of 9 map regions loaded` |
| Draw distance | `GPU: draw distance 93 of 119 tiles (the scene's far corner)`, previously `74 of 119` |
| Minimap, fixed build | on Tutorial Island, standing in the house: the minimap shows the house's cross-shaped rooms with the player dot inside them, matching the world (`/tmp/g5.jpg`, `/tmp/mm_after.png`) |
| Minimap, previous AppImage | same account, same place: the world shows the island's shore and water while the minimap shows the house with the player dot inside it - the report reproduced exactly (`/tmp/o1.jpg`, `/tmp/mm_old.png`) |
| Walking | a ground click in the room walked the character to the clicked tile and started the guide's dialogue; no 32-tile jump, no dead click |

**Not tested:** the second half of the report ("I can't click anything after a
while") was not reproduced in these few minutes of play. It is what a wrong self
position does to clicks, so it should be gone with fix 2, but it was not measured.
Far-walk past 24 tiles, an in-game 13-chunk A/B and long HD sessions are still
the user's to check.

**Artifacts:** the A/B used the AppImage built at step 111, kept at
`/tmp/9Lite-1.0.0-x86_64.pre-desync.AppImage`. The AppImage in the repo root was
rebuilt with all three fixes and its start-up log checked
(`draw distance 93 of 119`, culling radius 93, 4x MSAA granted).

**Next:** the user plays on the 21-chunk scene - the minimap should sit under the
player, clicks should walk normally, and the console should read 93 of 119. If
the world still drifts after a region change, the next suspect is the region
rebuild path rather than the packets fixed here.

## Step 113 - Shadows, the first scene, and the combat level panel (2026-12-02)

Three reports: "most shadows (dirt shadows for example) are all floating over the
river", "I cannot leave the chunk that I'm in right now, and when I get near the
sides it starts teleporting me around", and the combat level panel's text "isn't
centered and is off the box".

**1. The shadow layer was a 13 x 13 chunk grid in a 21 chunk scene**
(`ShadowManager`, `LoginManager`). The scene build was already in scene space -
`buildScene` calls `addFloorShadow` / `addObjectShadow` with scene tiles, and
`LoginManager` built the meshes from `chunk * 8` - but the grid itself was fixed
at 13 x 13 cells and `renderShadowMapGL` blitted cell `(col, row)` at
`col * 1024, row * 1024`. With the server's area inset by four chunks, every
shadow was therefore drawn 32 tiles from the tile it belonged to, and the cells
past 13 chunks were dropped off the 13 x 128 pixel map image entirely. That is
the "shadows floating over the river": the river was receiving the shadows of
the ground four chunks away.

The grid now has one cell per scene chunk (`GlobalConfig.sceneTiles() / 8`) and
the scene build fills every cell, so grid coordinates and scene coordinates are
the same thing and no offset arithmetic is needed. `renderShadowMapGL` skips
cells past `SceneGraph.SIZE`, which is what an instanced map (13 chunks) inside
a grid sized for the ordinary scene needs. With 21 chunks the map image is
2690 x 2690 and the 441 cells cost about 7 MB.

**2. The first scene of a session was placed with the previous scene's inset**
(`LoginManager.loadRegion`, `SceneGraph`). `loadRegion` derives the region origin
from `CHUNK_OFFSET` and teleports the player to `localTile + TILE_OFFSET`, but
`SceneGraph.init` - which computes those fields - runs later in the same method.
On the first login of a session they still held 0, so the origin and the player
were placed as if the scene were vanilla, and the 168 x 168 scene was then built
inset by 32 around them. Every later region rebuild (which is frequent near the
edge of the server's area, and is what "getting near the sides" does) moved
everything by a delta the player was not part of - the "teleporting me around".
`SceneGraph.computeGeometry()` now sets `SIZE` / `CHUNKS` / `TILE_OFFSET` /
`CHUNK_OFFSET` and is called before the origin is derived; `init` calls it too.

Also `SceneGraph.checkPlaneChange()` passed the player's *scene* tile to
`loadRegion`, which expects the server's local tile, so any level change (stairs,
ladders) moved the player one inset - 32 tiles - away.

**3. The combat level panel was drawn behind the tab strip, with its text above
its box** (`CombatLevelPlugin`). Three separate faults:
- The scene viewport runs to the bottom of the canvas and the game's tab strip is
  drawn over it. Anchoring to `viewportY + viewportHeight` put the panel at
  y = 910 in a 940 pixel canvas, under the tabs, so the box was invisible and the
  text looked unrelated to it. It is now lifted by the 60 pixel strip.
- The game font's `render()` draws a line with the given y as its *bottom*
  (`baseY = y - lineHeight`), so `y + padding` placed the text mostly above the
  box. It is now padded by the line height and drawn centred in the box.
- Bottom right panels were also calling `PanelLayout.place()`, which reserves a
  slot in the top left column: it shifted this panel up by whatever the boosts /
  status bar panels had taken and left a gap in their column. Removed.
A painter that runs before the first scene was also drawing at negative
coordinates (`viewport 0,0`); it now returns while the viewport is empty.

### Tested (real display, real GPU, local test world)

Runs on DP-3 (2560 x 1440, XWayland), 21 chunk scene, 93 tile draw distance,
throwaway data directory, this client's own audio streams muted per stream.

| Check | Result |
|---|---|
| Shadow cells aligned | instrumented run: floor shadows 184, object shadows 1881 authored; cells drawn at `tile=72,72` for a camera at `81,84`, i.e. the cell around the player, not four chunks away (before, the 13 cell grid drew cells 0..12 = tiles 0..103 of a scene whose content started at 32) |
| Region rebuilds | 13 region loads in one session, each teleport logged with the position before and after: identical every time, no snap. Before the fix the first load of a session used `off=0` in a 168 tile scene |
| Walking | walked 18 tiles west across two chunk boundaries with no rebuild and no jump, then a minimap walk of 11 tiles that rebuilt the region mid-walk and kept the player in place |
| Combat panel | screenshot: box at the bottom right above the tab strip, `Combat level: 3` centred inside it (before: text on the box's top edge, box hidden behind the tabs) |
| Startup | `draw distance 93 of 119`, 168 x 168 scene, 4x MSAA granted, no new exception in the log |

**Not verified:** no shadow-caster in the test spots (tutorial island fences and
trees) showed an unambiguous blob, so the *look* of the fixed shadows is only
confirmed by the aligned cells and by the wall bases keeping their band - the
user should check the river where the floating shadows were. The local test world
also logs `RegionKeys: xteas.json not readable, extended scene scenery will be
missing`, so the outer ring has no scenery here; that is the test world, not the
client.

**Next:** the user plays on the 21 chunk scene: shadows should sit under their
objects, walking across the area edges should no longer jump, and the combat
panel should read as a boxed label in the corner.

## Step 114 - The settings panel could resize a live scene (2026-12-02)

Reported after 113: "I still teleport when getting closer to the edges. The
character jumps 2 tiles at a time instead of running between them. I disabled all
my plugins, relaunched, and it started working again. When I turn GPU on I notice
it initially works, but if I open my settings it breaks again. Seems to only
apply when I open it, and my settings are perhaps very wrong." Settings in the
screenshot: MSAA 4x, anisotropy 0, FPS 0, vsync off, draw distance 93, **scene
size 20 chunks**, extended draw distance on, fog on, walk to far tiles on.

**What the GPU plugin does when its panel opens.** `Plugin.startUp` runs again
on every settings change, and `GraphicsPlugin.startUp` is the only code in the
client that can change the scene's geometry (`setSceneChunks`). Every value it
re-applies is otherwise identical to the live one, so the one way that panel can
change the world is by moving the scene to a different chunk count - and until
now that took effect on the *next region load*, i.e. under the player while he
was logged in. The terrain, the collision maps, the shadow grid and the tile
offset are all built from `GlobalConfig.SCENE_CHUNKS`, and the entities in the
scene are placed with the offset that was in force when they moved: changing the
size under a live scene means the ground shifts by `(newOffset - oldOffset)` tiles
relative to everything standing on it. That is a teleport.

`GlobalConfig.setSceneChunks` now holds a changed size until the next login
(`useSceneChunks` when a scene is built, `releaseSceneChunks` when the client
returns to the login screen) and says so in the log. The panel's description says
the same. Re-applying the *same* size is still a no-op, so opening the panel no
longer touches anything.

**Measured: a scene build stalls the client.** `rebuildMap` is synchronous and
runs inside the game loop, and the client does not tick while it runs. Timed at
the region loads of a session: 21 chunks 378 / 192 / 194 ms, 13 chunks 259 / 93 /
149 ms. Everything the server sent during that stall is processed in one go when
the loop resumes: several movement updates applied in a single frame look exactly
like the character jumping two tiles at a time, and the rebuilds cluster where
the build area changes - the edges. The vanilla build is already 100-250 ms here,
so this is not the extended scene alone, but the extended scene roughly doubles
it. Not yet addressed; a fix has to keep `rebuildMap` from blocking the tick loop
(or at least not to run mid-walk), which is a change to the login/scene code, not
a config value.

**Ruled out while chasing the "2 tiles" report:**
- `FarWalk`'s leg packet: an experiment that sent `moveType 2` instead of `1` was
  reverted. `1` is the game-click type the ordinary click path uses too
  (`MiniMenu` 650), and `findPath`'s failure return is `moveType != 1`, so a
  blocked leg only reports failure - and so FarWalk only gives up after
  `MAX_FAILURES` - with `1`. Changing it would have made a blocked far walk retry
  forever.
- The shadow grid, the region origin and the plane-change offset (step 113): a
  fresh run at 21 chunks logs `scene=40,40 ... off=32` on the first load and the
  same position before and after 13 region loads.

**Not verified:** the report could not be reproduced on this machine: with the
GPU plugin started at launch (21 chunks, draw distance 93, MSAA 4x) walking is
smooth and region loads do not move the player. What is in this step is therefore
the mechanism the report points at (a live scene must not be resized) plus the
measured stall, not a reproduction of the jump itself.

## Step 115 - The walkable void at the edge of the map (2026-12-02)

Reported with a screenshot: "I keep walking to the edge, my guy jumps two tiles at
a time instead of run animation, and I never load past this." The screenshot is
decisive: the terrain stops along a straight line and beyond it is the flat sky
colour - with tree shadows still drawn onto it - and walking further pushes the
character around in two-tile steps.

**Root cause: the client's cache has no map for part of the scene.** The region
list a build area asks for is derived from the scene size, and the cache does not
ship a map group for every region - open water, and areas it never streams. With
`mapFileIds[d] == -1` for such a region, nothing is read for it: its 64 x 64 tiles
are left empty. The terrain is simply absent (that is the straight edge in the
screenshot, and the shadow map is still blitted over it, which is why shadows
appear on the sky), and - the part that matters - its `CollisionMap` flags stay
at zero, which the pathfinder reads as *open ground*. So a click into the void
pathfinds fine, the walk is sent, the server (which does have the map) refuses
and corrects the player's position, and the correction is what reads as the
character jumping two tiles at a time and never getting any further. With the GPU
plugin off there is no extended scene, so the ring is never asked for, which is
why disabling the plugins "fixed" it.

Measured with a temporary dump of the region table around tutorial island
(168 tile scene):

```
DIAG region 47,47 mapId=92  locId=93  terrain=true  locs=true
DIAG region 47,49 mapId=-1  locId=-1  terrain=false locs=false
DIAG region 48,49 mapId=-1  locId=-1  terrain=false locs=false
DIAG region 49,47 mapId=-1  locId=-1  terrain=false locs=false
DIAG region 49,49 mapId=-1  locId=-1  terrain=false locs=false
Scene: 168 x 168 tiles, 5 of 9 map regions loaded
```

Four of nine regions have no map group at all, so the scene was three quarters
hole around the player.

**Fix 1: the scene is only as big as the cache can fill.** `LoginManager` now
works out, from the region list and before the geometry is derived, the largest
odd chunk count (13 up to what the GPU plugin asks for) whose square is covered
by regions with map data, and stores it in `SceneGraph.availableChunks`.
`SceneGraph.computeGeometry` clamps the scene to it, so the origin, the player's
tile and the scene are all built for the same size - no holes to walk into. Where
the data does exist the configured size is kept.

**Fix 2: ground with no map is impassable.** `blockRegionsWithoutTerrain` fills
the collision flags of any region inside the scene that had no file with
`0xFFFFFF`, so nothing can path into it even if a hole remains (a region the list
did not cover, or a scene that could not be shrunk all the way). The region the
player is standing in is never blocked, so he cannot be walled in.

**Fix 3 (found on the way): the client started in the wrong graphics mode.**
`client.mainLoad` called `DisplayMode.setWindowMode(false, Preferences.favoriteWorlds, ...)`
- the favourite-world bitmask - instead of `Preferences.windowMode`, exactly the
suspected bug in the notes. A profile with any favourite world therefore started
in HD (mode 1 or 2) and one without started in SD, whatever had been saved. Both
call sites now pass the saved mode (the fullscreen fallback uses it too, falling
back to mode 2 rather than 3 again).

### Tested, headless (Xvfb in the `xvfb` distrobox, per the project rules)

The client's HD path cannot run there: JOGL crashes in `X11GLXContext.setSwapIntervalImpl2`
-> `GLX.glXQueryDrawable` with `SIGSEGV at pc=0` (null native function pointer)
under Xvfb's GLX with llvmpipe, during GL context creation, before any client
code touches the frame. Recorded in `hs_err_pid*.log`; the fallback to SD is what
the run below uses. **HD behaviour of this step is unverified and needs a real-GPU
check.**

- SD client, local server, graphics plugin on at 20 chunks / 93 draw distance,
  logged in and rendering. Before: `Scene: 168 x 168 tiles, 5 of 9 map regions
  loaded`. After: `Scene: 104 x 104 tiles (13 chunks), server area inset by 0
  tiles` plus `Scene: 4 region(s) in this scene have no map data; their ground is
  impassable` - the void is gone because the scene no longer extends past the
  data, and what is left of the missing area is walled off.
- The startup mode fix is what makes the headless run possible at all: the client
  used to start in HD regardless of the saved mode.

**Not verified:** a walk test across a region boundary on the mainland (where the
ring does exist, so the extended scene should still build at 21 chunks), and HD
with the fix. Both need a real-GPU run by the user.

## Step 116 - The GPU plugin reports what it got, and recovers in steps (2026-12-02)

The GPU plugin is turned on by default and is the first thing anyone meets, so
both halves of it - getting a context at all, and telling the player what the
context is doing - got hardened. Nothing here changes what the client draws when
everything works.

**Multisampling now walks down the steps.** `GlRenderer.init` asked the driver
for a sample count, and if the context would not create it retried once at 0
samples: a driver that can make a 4x context but not the 8x one that was asked
for ended up with aliased edges. It now steps 16 -> 8 -> 4 -> 2 -> 0, one attempt
per step, whichever the request was, so the worst acceptable answer is found
instead of the worst possible one. The granted count is logged once:
`MSAA: requested 8x, using 4x`.

**The driver is identified in the log.** The first context prints one line -
`GPU: <renderer> (<vendor>), GL <version>, driver max MSAA <n>x` - and the same
facts are kept in `GlRenderer.glRendererName`/`glVendor`/`glVersion`/
`maxSupportedSamples` for the overlay. Asking anonymously was how a bug report
about "the GPU plugin is slow" could not be told from a software rasteriser.

**Draw distance follows the scene that is actually built, not the one asked
for.** Step 115 clamps the scene to the map data the cache has, but the draw
distance was still clamped against `SCENE_CHUNKS`: with 21 chunks configured and
13 buildable, `drawDistance 93` stayed at 93 against a 104-tile scene, so the far
plane looked nearly twice as far as the terrain went, the fog faded over the last
9 tiles of a distance nothing could be seen at, and the software renderer culled
against a grid sized for a scene that did not exist. `GlobalConfig` now keeps the
requested distance (`REQUESTED_DRAW_DISTANCE`) separately from the applied one
and re-clamps whenever `SceneGraph.computeGeometry` fixes the built size
(`sceneChunksBuilt`, `refreshDrawDistance()`), so the same config comes back to
93 the moment a 21-chunk scene builds again instead of ratcheting down to 74.
The scene log line says so: `Scene: 104 x 104 tiles (13 chunks), ..., clamped
from 21 (the cache has no map data further out)`.

**A stats readout, because the numbers only exist after the context is made.**
The settings panel cannot change its own labels at runtime, so what a driver
actually granted - the sample count, the anisotropy limit, the scene size after
the clamp - had no way of being seen. `Show GPU stats` (off by default) draws it
in the top right of the game view, four lines, the same box style as the combat
level panel:

```
FPS 60  16.7 ms
SD (software raster)                     |  HD  MSAA 4x of 4x  aniso 0x of 16x
Scene 104  (13 of 21 chunks)  draw 74 of 74
Fog on  vsync off  cap monitor
```

It reports the granted values, not the requested ones, which is the whole point:
"MSAA 4x of 16x" is a driver that refused 16x, and "13 of 21 chunks" is a scene
the cache could not fill. It is a painter on `OverlayLayer`, so it is clipped to
the 3D viewport, removed again when the plugin is switched off, and dropped by the
layer if it ever throws.

**One bad value cannot take the rest of the settings with it.** Every setting in
`GraphicsPlugin.startUp` is now applied inside its own guard, and out-of-range
numbers are clamped to the steps the renderer understands (samples 0/2/4/8/16,
anisotropy 0/2/4/8/16, frame limit -1..1000). This is the second line of defence:
`ConfigManager` already refuses a value it cannot parse - a test config holding
`"sceneChunks": "abc"` and `"msaaSamples": "NONSENSE"` prints `Ignoring stored
graphics.sceneChunks: NumberFormatException` and falls back to the default - but a
value that parses and is out of range reached the renderer raw before.

Verified headless in SD (the HD path cannot be run under Xvfb, see step 95): the
plugin line `GPU: scene 21 chunks (168 tiles), draw distance 93 of 119, extended
scene true, fog on, MSAA 4x, anisotropy 0x, vsync off, fps 0`, the scene clamp
line, and the readout on screen showing the draw distance re-clamped to 74 for
the 13-chunk scene that was built. The MSAA step-down and the driver line are
HD-only and were not run.

## Step 117 - Where the readout goes, and a startup race that reported an error (2026-12-02)

**The stats box needed a corner, and no corner is free everywhere.** Step 116 put
it in the top right, which the screenshots show is clear in the fixed gameframe.
Trying the top left to sit under the infoboxes was wrong for a reason worth
writing down: the fixed gameframe keeps its own hitpoints/prayer/run-energy block
there, so the readout landed on top of it. `PanelLayout` does not help either - it
stacks 9Lite's own panels, not the gameframe's widgets. There is no single free
corner: the fixed frame has the stat block top left and stops the 3D view above
the chatbox, and the resizable modes put the minimap inside the view at the top
right. RuneLite lets overlays be dragged; this overlay layer does not, so the
corner is now a setting (`Stats corner`: top right, top left, bottom left).
Bottom left is anchored above the tab strip the way the combat level panel is,
because the client draws that strip over the viewport. Top right stays the default,
and all three were checked on screen in the fixed frame.

**A NullPointerException at startup, found because the new build logged one.** One
run printed:

```
Error: rt4.client.main:314 net.runelite.client.rt4.Rt4ClientAdapter.lambda$startGame$0:58 java.base/java.lang.Thread.run | java.lang.NullPointerException
```

It is a race, not a regression: `Rt4ClientAdapter.startGame` waits for
`GameShell.canvas`, then `mountGameCanvas` moves the canvas into the shell, disposes
RT4's own frame and sets `GameShell.frame = null`; `client.main` on the "rt4-start"
thread carries on to `GameShell.frame.setLocationRelativeTo(null)` and
`setSize(1024, 768)`. When the shell wins, those two lines throw, and `main`'s
catch-all reports it as a startup error - which is why some runs showed it and
others did not, and why it is worth removing even though the client ran: that catch
is the only place a real startup failure is reported, and a known-benign NPE in it
is noise that hides the real thing. The frame is now read once into a local and
both calls are skipped when it is gone. `DisplayMode` and the canvas sizing code
already guarded the same way (`GameShell.frame == container`).

Verified headless in SD with the installed AppImage: startup log clean (no
`NullPointerException`), login, and the readout drawn in the top right corner with
`Scene 104  (13 of 21 chunks)  draw 74 of 74`.

## Step 118 - The GPU panel itself, checked on screen (2026-12-02)

Steps 116 and 117 were verified by their log lines and the readout, but nobody had
looked at the panel those options live in. Driving it headless (toolbar ->
Plugins -> the GPU row's wrench) found two things.

**Anisotropic filtering is a dropdown now.** It was an integer spinner, which took
3, 5 and 7 as happily as 4 - values `GlRenderer`'s clamp then turned into 2, 4 and
4, so the panel showed a level the renderer never used. It is an enum
(`AnisotropyMode`: Disabled, x2, x4, x8, x16), the same treatment anti-aliasing
already had and for the same reason, and the log confirms the value reaching the
renderer (`GPU: ..., anisotropy 4x, ...`). An old stored integer is refused by
`ConfigManager` and falls back to Disabled, which is where those configs already
were.

**The draw distance spinner was showing the clamped value, not the request.** Its
range came from `GlobalConfig.maxDrawDistance()`, which follows the scene that is
actually built - so in a 13-chunk scene it displayed 74 while the config held 93,
and touching the spinner would have written 74 back, quietly lowering a setting the
player never changed. The range now follows the *configured* scene size
(`GlobalConfig.configuredMaxDrawDistance()`), while the applied clamp stays visible
where it belongs: in "Show GPU stats" and in the log line. The panel reads
`Draw distance 93` with a 21-chunk request even while the scene is clamped to 13.

**Everything else in the panel was confirmed by clicking through it**: the
anti-aliasing dropdown, the frame limit, the vsync and resizable-SD checkboxes, the
scene size spinner, extended draw distance, remove fog, walk to far tiles, and the
new "Show GPU stats" toggle and "Stats corner" dropdown. Editing the draw distance
spinner from 93 to 40 applied on the spot:

```
GPU: scene 21 chunks (168 tiles), draw distance 93 of 119, ...
GPU: scene 21 chunks (168 tiles), draw distance 40 of 74, ...
```

and the readout followed it to `Scene 104  (13 of 21 chunks)  draw 40 of 74`. That
is the whole chain - panel, `ConfigManager`, `GlobalConfig`, renderer, overlay -
checked in one run. Switching the GPU plugin off and on again from the plugin list
also behaved: the readout disappeared with the plugin off and came back with the
settings re-applied, with no error in the log.

Unverified as always under Xvfb: anything that needs a real GL context - the
granted anisotropy level the driver actually applies, the MSAA step-down, and the
HD frame rate - is still code-reviewed only, and marked for a real-GPU check.

## Step 119 - Live options proven, and a fog override that fought the player (2026-12-02)

**Frame cap and Resizable SD were checked by using them.** Typing 20 into the FPS
limit in the panel produced `FPS: 20 fps target, monitor 60 Hz` on the spot and the
readout fell from `FPS 60 16.7 ms` to `FPS 20 50.0 ms`, with `cap 20` beside it;
setting it back to 0 restored 60. Ticking Resizable SD enlarged the SD view to the
window and its HUD with it, and the frame rate held. Both are live, no restart.

**"Remove fog" was writing the player's in-game fog option both ways.** The scene
and a region's atmosphere both read `Preferences.fogEnabled`, so the override has to
write it - but `startUp` wrote `fogEnabled = !removeFog`, which *forces fog on* for
a player who had turned the in-game option off themselves, and left the off state
behind when the plugin was switched off. `Preferences.overrideFog(boolean)` now
remembers the player's own value the first time it overrides, restores it when the
override is lifted, and `GraphicsPlugin.shutDown` lifts it, so disabling the plugin
in the plugin list hands the setting back. Toggling the plugin off and on from the
plugin list was exercised twice: the readout goes with the plugin, comes back with
the settings re-applied, no exception in the log.

**Tried and reverted: auto-moving the readout away from the minimap.** The obvious
idea is to test the box against `MiniMap.isOverMinimap` and mirror to the other
corner. It made things worse: `MiniMap.liteX/liteY` are only refreshed while the
minimap interface component draws, so in the resizable frame the test read a stale
position and moved the readout *into* the minimap. Reverted to the corner setting;
the description now says which corners share what.

**Found on the way, and worth a step of its own: overlays are clipped to an
unscaled rectangle in resizable SD.** `ScriptRunner.render` hands the interface's
scene rect to `Camera.viewportX/Y/Width/Height` every frame, and only rescales it
when `GlRenderer.enabled` (`calculateViewportBounds`, the HD perspective/zoom
branch). Measured in resizable SD with a temporary probe: `canvas=1249x779 scale=1.0
surface=1249x779` but `viewport=4,4 512x334` - the fixed gameframe's scene rect,
unscaled - so the readout, the combat level panel, ground item labels and every
other overlay painter are confined to a 512 x 334 corner of a window nearly twice
that. In the fixed gameframe (canvas 765 x 503) the rect is correct, and in HD the
GL branch produces the right one, which is why this had not shown up. This is not a
GPU plugin bug and it is not fixed here: the fix belongs in `ScriptRunner.render`
(scaling the rect it hands out when the SD canvas is larger than the gameframe), and
it wants its own verification pass over every overlay plugin. Marked as the next
overlay step.

**Log line now names the request.** `draw distance 74 of 74` in a clamped scene read
as "nothing was clamped"; it prints `(asked 93)` when the applied distance is below
what was asked for.

## Step 120 - The overlay/scaling question, half answered (2026-12-02)

Step 119 recorded that in resizable SD "overlays are clipped to an unscaled
rectangle". That claim was too strong, and this step retracts the part of it that
was wrong. The measurements came from a temporary probe in `ScriptRunner.render`
that printed only when the rectangle changed:

```
VIEWCHANGE 4,4 512x334    canvas=1249x779 gl=false minimapOnly=false   (login screen)
VIEWCHANGE 0,0 1249x779   canvas=1249x779 gl=false minimapOnly=false   (after login)
VIEWCHANGE 0,0 1007x779   canvas=1249x779 gl=false minimapOnly=false   (sidebar open)
```

So `Camera.viewportX/Y/Width/Height` **is** correct once a gameframe has been laid
out; the earlier probe had simply sampled the first frames after login, which still
carried the login screen's 512 x 334 fixed rect. Overlays are not clipped to a small
corner, and nothing in `ScriptRunner` needs to change. (The rect is also correctly
smaller with the sidebar out, which is a good sign: it follows the game area.)

What is still unexplained, and is not fixed here: with the viewport correct
(1007 x 779) the stats readout still drew near x = 277 instead of the viewport's
right edge at about x = 900. The box's *drawn* width measured from the screenshot is
about 92 px, while the placement arithmetic implies `graphics.textWidth` returned
several hundred for the same line - so the suspect is now the text measurement path
(`OverlayGraphics.textWidth`) or `LiteOverlay`'s coordinate handling when the SD
canvas is larger than the 765-wide gameframe, not the viewport rectangle. That is a
one-probe question (print `textWidth(line)`, `graphics.getWidth()`, the computed x/y
and `Camera.viewport*` together in one frame), and it is the next diagnostic.

No speculative change was kept: both probes are removed, `ScriptRunner` is back to
its previous state, the AppImage was rebuilt and reinstalled, and a fresh fixed-frame
run confirms the readout where it belongs - top right of the 3D view, clear of the
minimap, `FPS 60 16.7 ms / SD (software raster) / Scene 104 (13 of 21 chunks) draw
74 of 74 / Fog on vsync off cap monitor` - with no exceptions in the log.

The lesson worth keeping: in this client `Camera.viewport*` is only meaningful once
a gameframe has been laid out, so anything that reads it before login (including
plugins that sample it at startUp) sees the login screen's fixed rectangle.

## Step 121 - The readout's placement, settled with numbers (2026-12-02)

Step 120 left one question open: with the viewport correct (1007 x 779) the readout
seemed to draw at x ~ 277 instead of the right edge. A probe in
`GraphicsPlugin.paint`, printing once per viewport change, answers it - and the
placement was right all along:

```
PAINTDEBUG viewport=4,4 512x334   surface=1249x779 textHeight=10 textWidths=78/208 boxWidth=218 x=290  y=12 corner=Top right
PAINTDEBUG viewport=0,0 1249x779  surface=1249x779 textHeight=10 textWidths=78/208 boxWidth=218 x=1023 y=8  corner=Top right
PAINTDEBUG viewport=0,0 1007x779  surface=1007x779 textHeight=10 textWidths=78/208 boxWidth=218 x=781  y=8  corner=Top right
```

`textWidth` returns sensible values (78 px for the FPS line, 208 for the longest),
the box is 218 wide, and x lands exactly on `viewportWidth - margin - boxWidth`:
1023 for the full canvas and 781 with the sidebar out. The step-119/120 reading of
x ~ 277 came from the screenshot: what sits at the top left of that layout is the
gameframe's own hitpoints/prayer/run-energy block, not the readout. Two turns were
spent chasing a measurement error; the numbers close it.

What *is* real in the resizable layouts is z-order. The readout is in the right
place (781..999 in a 1007-wide view) but the client's minimap and orbs are drawn
over the top right of the game view there, so they cover it. The overlay layer
paints before the gameframe's own HUD, and every corner of a resizable layout is
taken by something - stat block top left, minimap and orbs top right, chatbox bottom
left, tab strip bottom right - so there is no free square to move to. That is why
the corner is a setting rather than automatic placement, and why the auto-dodge tried
in step 119 was the wrong idea: it cannot find a free spot that does not exist. In
the fixed gameframe, the layout this client starts in and the one the screenshots
above use, the readout sits immediately left of the minimap and is fully readable.

Both probes are removed, the AppImage was rebuilt and reinstalled, and a fresh
fixed-frame run confirms `FPS 60 16.7 ms / SD (software raster) / Scene 104 (13 of
21 chunks) draw 74 of 74 / Fog on vsync off cap monitor` with no probe lines and no
exceptions. The open item from step 120 is closed.

## Step 122 - The GPU plugin, written down (2026-12-02)

Steps 116-121 made the GPU plugin the largest settings surface in the client and
left its documentation behind: `docs/SETTINGS.md` still listed anisotropic filtering
as the number `0`, and the two new options - `showStats` and `statsCorner` - were
missing entirely. The project's own definition of done asks for accurate docs, and a
settings reference that lies about a dropdown is worse than none.

**`docs/SETTINGS.md` is generated, so the prose went elsewhere.** It is written by
`tools/gen_settings.py` from the `@ConfigItem` interfaces, and `--check` fails when
the file on disk differs - a hand-edited version is therefore a red test waiting to
happen. Rather than fight that, the explanations live in a new `docs/GPU.md`: what
each option does, when it takes effect (next graphics start, next login, next scene
load, or immediately), what the stats readout reports and why it reports granted
values, the startup log lines, and the limits. The generator's header now points at
that page, so the pointer is regenerated rather than drifting, and re-running it
picked up both new options by itself:

```
| Anti-aliasing | `msaaSamples` | MSAA_4 | ... |
| Anisotropic filtering | `anisotropicFiltering` | AnisotropyMode.DISABLED | ... |
| Show GPU stats | `showStats` | false | ... |
| Stats corner | `statsCorner` | StatsCorner.TOP_RIGHT | ... |
```

**The README's sample config was wrong in a way that would bite.** It showed
`"msaaSamples": "8"` and `"anisotropicFiltering": "8"`, which are numbers the renderer
no longer accepts - both are enum names now (`MSAA_8`, `X8`), and an unrecognised
value is ignored with a log line while the option keeps its default. The sample is
fixed, says why the values are names, and points at `docs/GPU.md`.

Verified: `python3 tools/gen_settings.py --check` reports the file current (exit 0),
a key-by-key comparison of the new GPU page against `GraphicsConfig` matches 12 of 12
options, and a grep across `docs/` finds no remaining pre-enum values outside the
history in this file. No Java changed this step, so nothing was rebuilt; the installed
`9Lite-1.0.0-x86_64.AppImage` is still the one from step 121.

### Step 123 - the visible half of the RuneLite branding leftovers

The known-issues list said `RuneLiteLAF.getID()`/`getName()` return "RuneLite", the
config group key is `runelite` and a shutdown thread is named "RuneLite Shutdown".
Of those, the ones a person can actually see were fixed:

* `RuneLiteLAF.getName()` and `getDescription()` now return "9Lite". Those are what a
  look-and-feel chooser, a dialog or a stack trace shows. `getID()` is inherited and
  returns the class name, which is attribution, not branding.
* `ClientUI`'s shutdown thread is `"9Lite Shutdown"`.
* `ConfigData` writes `"9Lite configuration"` as the header comment when it dumps the
  config as properties.

The config *group key* is still `runelite`, deliberately: every saved setting lives
under it, and renaming it would orphan the lot. It is a key in a JSON file, not a
string in a menu, so it is not branding in the sense the rule cares about; the
remaining decision is recorded in `README_9LITE.md`.

Verified: `:client:compileJava :shell:compileJava` clean, AppImage rebuilt and
installed, and a headless login on the local world came up with the dark look
unchanged, the window titled `9Lite - Xzfarm1pass1`, and no exception in the log
(`grep -c Exception` = 0). `grep -rn '"RuneLite' shell/src/main/java` now matches
nothing outside third-party attribution.

While checking the Configuration panel for the "opens off-window after a resize"
known issue, two things were measured instead of guessed:

* The window cannot be resized at all under `Resize type: Keep game size` - every
  `xdotool windowsize` is put back to the requested or the preferred size by
  `ClientUI.Layout` - so the reported precondition did not happen, and the panel
  opened flush to the right edge. The known-issue entry now says so, with what was
  observed, instead of claiming a reproduction that did not happen.
* In a resizable gameframe the world can be narrower than the canvas for a while
  after login: the frame is still the login screen's width, leaving a black strip
  down the right. Overlays are drawn into the game frame, so the GPU stats readout
  is cropped rather than misplaced in that strip, until a sidebar toggle rebuilds
  the frame. Measured on a screenshot (world ends at x≈1030 of a 1280 window; after
  a sidebar toggle, content reaches x≈1248), recorded in `README_9LITE.md` and
  `docs/GPU.md`. Not fixed: it is `client`/`GameShell` resizing, not the overlay
  layer, and it wants its own step.

### Step 124 - overlays anchor to what the raster will actually keep

Step 123 measured that in a resizable gameframe the GPU stats readout went missing
after a login, and guessed it was being cropped. This step proved it and fixed it.

Instrumented first: `GraphicsPlugin.paint` now reports its anchor when it changes,
and it does not guess. Straight after a login in resizable SD the client says

```
GPU: stats box at 798,8 in 1024x768 of viewport 0,0 1249x779 (clipped to the drawable area)
```

so the viewport is 1249 wide while the raster accepts pixels only to 1024 - the
gameframe is still the width it was built at (the login screen's), exactly as
suspected. The box had been placed at `1249 - 8 - 218 = 1023`, i.e. 1 px inside the
viewport and 1 px inside the clip, which is why only a sliver of it ever appeared.
Pixels past 1024 are dropped by the raster, not moved, so nothing drawn there shows.

The fix is in the overlay layer, not in the client: `OverlayGraphics.getClip()`
returns `{x, y, width, height}` of the raster's live clip - `SoftwareRaster`'s in SD,
`GlRaster`'s in HD - and `GraphicsPlugin.paint` anchors inside the intersection of
that and `Camera.viewport*`. If the intersection has no room for the box it draws
nothing rather than a half-box. `GlRaster.clipRight` is private in the deobfuscated
class, so a read-only `clipRightEdge()` accessor was added beside it; no behaviour
changed. Because every painter goes through `OverlayGraphics`, any future overlay can
ask the same question instead of trusting the viewport.

Verified headless against the local world, in both gameframes:

* resizable SD (canvas 1249): log line above, box drawn at 798,8 - screenshot shows
  it at the top right of the world that is drawn, where before the login it was not
  visible at all;
* fixed SD (765x503 view): the box is where it always was, top right of the game
  view, over the minimap - unchanged, which is what the corner setting is for.

No exceptions in either run (`grep -c Exception` = 0). The black strip itself is not
fixed: that is `GameShell.updateCanvasSize`/`client`'s resize detection, which only
notices the container size after the layout has already run, and it wants its own
step. Recorded as a known issue, with the overlay half solved.

### Step 125 - the resizable SD raster follows the canvas

Step 124 fixed the symptom of the black strip (overlays cropped in it). This step
found the cause and fixed it, using the `Canvas:` log line added to
`GameShell.updateCanvasSize` and to `DisplayMode.setWindowMode`.

The numbers, from one login in resizable SD:

```
Canvas: container Applet 1249x779, frame 1249x779, canvas 765x503, mode 0, raster 1024x768, SD
Canvas: mode 0 -> 0 (resizable SD), canvas 1249x779, raster 1249x779, SD
```

Three things were wrong at once, and only the last is a bug in the usual sense:

* before the switch the container is 1249x779 while the canvas is the fixed
  765x503 - that is correct, the switch has not happened yet;
* `1024x768` is RT4's own startup window, and that is the size the software raster
  kept all the way into resizable SD;
* the reason: `FrameBuffer` is only allocated inside `setWindowMode`, in the
  `useHD && newMode > 0` block and in the `newMode == 0 && currentMode > 0` block.
  The resizable SD switch is `0 -> 0` - no HD - so *neither* block runs, the canvas
  grows to 1249x779 and the raster stays 1024x768. Everything right of 1024 is
  dropped: the strip. Nothing re-created it later either, because the client only
  calls `updateCanvasSize` when the container size differs from `frameWidth`, and
  `setWindowMode` had already updated `frameWidth`.

Two changes, both keyed on the canvas size actually changing:

* `DisplayMode.setWindowMode` allocates the raster for `canvasWidth x canvasHeight`
  when `resizableSD` is on and the raster does not already match;
* `GameShell.updateCanvasSize` does the same for a later window resize (the shell
  resizes the applet it hosts, so the client does see the new size), so a resizable
  SD window that changes size after login is not left with a stale raster either.

Both are guarded to SD only - HD goes through `GlRenderer.setCanvasSize` - and the
fixed frame is never affected because its canvas never changes size.

Verified headless against the local world:

* resizable SD: `Canvas: mode 0 -> 0 (resizable SD), canvas 1249x779, raster
  1249x779, SD`, and the screenshot shows the world filling the window, minimap and
  tab strip on the right edge, combat-level panel bottom right, no strip. Before
  this step the same run stopped the world at x≈981 of 1280;
* fixed SD: `canvas 765x503, raster 1024x768` unchanged, world and readout exactly
  where they were (screenshot of the top strip checked against the earlier one);
* no exceptions in either run.

The `Canvas:` lines stay: they are one line per resize or mode switch, and they are
the fastest way to tell a mistaken viewport from a stale framebuffer in a future
report. They go to the client's stdout with the other RT4 lines, so the AppImage
redirect picks them up.

Still unverified: HD (blocked headless as always - the JOGL/GLX crash under Xvfb),
and a resizable SD window that is actually resized by the user after login, because
the shell puts the frame back to its preferred size on any resize request (see step
123); the code path is the same one the login uses, but it has not been observed.

### Step 126 - the sidebar, and the resize path it exercises

Step 125 fixed the raster size at the mode switch. This step tested the other half:
a canvas that changes size *after* login, which the sidebar does on every toggle
(241 px of client panel appears and disappears), and then checked what that means
for HD.

Headless run, resizable SD, local world, with the Plugins panel opened and closed
twice:

```
Canvas: mode 2 -> 2 (resizable SD), canvas 1007x779, raster 1007x779, SD
Canvas: mode 2 -> 0 (resizable SD), canvas 1007x779, raster 1007x779, SD
Canvas: container Applet 1249x779, frame 1249x779, canvas 1249x779, mode 2, raster 1249x779, SD
Canvas: mode 2 -> 2 (resizable SD), canvas 1249x779, raster 1249x779, SD
```

So the canvas, the raster and the viewport all follow the sidebar, in both
directions, and `updateCanvasSize` now shows `canvas 1249x779, mode 2` where before
this step it reported the fixed `765x503, mode 0` for ever. Screenshots at 1007 and
at 1249 both show the world filled to the panel edge, the minimap and tab strip on
the right, and the readout beside the minimap; nothing stretched, no strip, no
exception. Four toggles in one session did not leak or break the layout.

Two findings came out of the log:

* **Every resize runs the window-mode switch twice** (`mode 2 -> 2` then
  `mode 2 -> 0`), from two different callers - RT4's own resize path and
  `applyResizableSd`. Both are harmless because `resizableSD` decides the canvas
  size, but the second one used to reallocate the whole software framebuffer
  unconditionally (1249x779 is nearly 4 MB, thrown away per toggle).
  The allocation in the `newMode == 0 && currentMode > 0` block now checks the size
  first, so a toggle allocates nothing when the buffer is already right.
* **Canvas replacement stays in the shell.** HD and fullscreen rebuild the canvas
  with `GameShell.addCanvas()`, which adds it to `signLink.applet` - the shell's
  host panel - with a null layout and positions it at `leftMargin/topMargin`. That
  is exactly what the adapter mounts, so an HD switch does not need the shell to
  know anything; the one requirement is that the host panel is the size of the
  client area, which `Rt4ClientAdapter.sizeGame` guarantees.

HD itself is still unverifiable here: JOGL segfaults in
`X11GLXContext.setSwapIntervalImpl2` under Xvfb before the first frame. A
"what only a real GPU can confirm" checklist was added to `docs/GPU.md`: log in in
HD and toggle the sidebar, switch HD -> SD -> HD with the sidebar open, resize the
window in HD, and report the startup `GPU:` line and any `hs_err_pid*.log`. Those
three cases are the ones this step's code touches, and none of them has been seen
running.

Verified: `:client:compileJava :shell:compileJava` clean, AppImage rebuilt and
installed, `grep -c Exception` = 0, screenshots at both canvas widths. Unverified:
everything HD, and a user-dragged window resize (the shell puts the frame back to
its preferred size, so the shell-driven resizes above are the observable proxy).

### Step 127 - settings and plugin toggles survive a restart

The first end-to-end test of the config layer since Phase 3 step 4, done through the
real UI rather than by editing the file. No code was changed: nothing was broken.

Round trip, resizable SD, local world, one process, then a restart:

1. GPU plugin panel, `FPS limit` set from `0` (monitor) to `33`:
   log `FPS: 33 fps target, monitor 60 Hz, vsync off`, `9lite-config.json` gains
   `"fpsLimit": "33"`. The change is live - the frame pacing follows it without a
   restart, which is the behaviour documented in `docs/GPU.md`.
2. Plugin list, `Loot Tracker` switched off:
   `"liteplugins": { "graphics": "true", "loottracker": "false" }`. The plugin stops
   rather than just hiding its settings, so a disabled plugin draws nothing.
3. Restart, no config edits in between:
   startup prints `GPU: scene 21 chunks ..., fps 33` and
   `FPS: 33 fps target, monitor 60 Hz, vsync off` *before* login, and the plugin
   list comes up with `Loot Tracker` grey and every other plugin still on - the
   stored `false` is honoured on load, not only on a click.
4. GPU panel reopened after the restart shows `FPS limit 33` in the spinner, so the
   panel reads the stored value rather than a default.
5. Round trip back: `Loot Tracker` on (`"loottracker": "true"`), `FPS limit` set to
   `0` again (log `FPS: 60 fps target`, config `"fpsLimit": "0"`). Everything the
   test changed is back to how it started.

Also confirmed in the same runs: `Resizable SD` reads its stored `true` after a
restart (the log line says `(resizable SD)`), and the plugin toggles are independent
- disabling one left the other sixteen alone.

One thing to know when testing by hand: the plugin rows are about 28 px apart and
the row body opens that plugin's config, while only the switch at the right edge
toggles it, so a click near a row boundary lands on the neighbour. That cost a
couple of attempts here; it is not a bug in the shell, it is RuneLite's own list
behaviour.

Verified: both restarts clean, `grep -c Exception` = 0, the harness config changed
exactly as described and was restored at the end.

### Step 128 - resizing the window, and the panel that went off-window (fixed)

Step 123 could not resize the window at all and put that down to `ClientUI`'s
layout. That was wrong, and this step found out why: **the window was maximized**
(`_NET_WM_STATE_MAXIMIZED_VERT, _NET_WM_STATE_MAXIMIZED_HORZ`) by the window
manager, which is the size of the 1280x800 screen, so every `windowsize` request
was refused by the WM before the client saw it. AWT's `frame.getExtendedState()`
still said 0, so the client believed it had a normal window - which matters below.

Once un-maximized with `xdotool windowstate --remove MAXIMIZED_VERT --remove
MAXIMIZED_HORZ`, resizing works and the layout follows it exactly, with
`Resize type: Keep window size`:

```
finishing layout - content=1000 client=969 sidebar=31 frame=1002
finishing layout - content=1200 client=1169 sidebar=31 frame=1202
finishing layout - content=1100 client=1069 sidebar=31 frame=1102
```

and `Canvas: container Applet 1069x750, ... canvas 1069x750, mode 2, raster
1069x750, SD` each time, with the readout re-anchoring to the new width
(`stats box at 843,8 in 1069x750`). Screenshots at 1000x700 and 1200x779 show the
world filling the window, minimap and tab strip at the right edge, chatbox and tab
strip at the bottom - no letterboxing, no stale frame. (Two earlier screenshots
here were torn: `import -window root` can catch the frame before the client has
repainted after a resize. The pixel-by-pixel check and a 3 s wait settle it.)

**The bug this exposed.** With the window at the screen's full width, opening a
panel made the frame `1344` wide on a 1280 screen - RuneLite grows the window so
the game can keep its size - and `ContainableFrame.applyChange` only *shifts* such
a window left, it does not shrink it. On a maximized window, where the WM refuses
the growth outright, the content is laid out at `client + sidebar` inside a window
that never got wider, so the sidebar is placed past the right edge: that is the
"Configuration opens off-window" report, and the reason it could not be reproduced
before is that AWT reports no MAXIMIZED state, so `keepGameSize` stayed on.

The fix is in `ClientUI.Layout`: before the content is sized, the total width is
clamped to the screen's width, shrinking the *game* to make room for the panel
rather than pushing the panel out of the window. On a screen with space to spare
nothing changes. Verified at 1280x779 with Configuration open:

```
finishing layout - content=1280 client=1007 sidebar=273 frame=1282
```

i.e. client 1249 -> 1007, window unchanged, panel 273 px inside the window, and
the screenshot shows the whole panel with the toolbar strip beside it and the game
filling the rest. `:shell:compileJava` clean, AppImage rebuilt and installed,
`grep -c Exception` = 0.

Also confirmed while here: `Resize type` is a live setting (`KEEP_WINDOW_SIZE`
written to `runelite.automaticResizeType`), and the `Contain in screen` setting's
behaviour is what the clamp above now covers for the width case.

Not fixed, and worth a step: with the game at 765 px and the panel open, the
window is 1038 wide; on a screen narrower than that, the clamp in this step is the
only thing keeping the panel visible, and the game can hit its minimum width.

### Step 129 - window state memory, and a config bug that made a whole panel decorative

**Window state survives a restart.** With the client un-maximized, moved to 41,82
and resized to 1000x700, then closed with the window manager's close (`alt+F4`),
so `ClientUI.shutdownClient` ran:

```
"clientBounds": "1:22:969:700:g"
```

(`x:y:width:height:mode`, stored on exit only - a `kill` does not save it). Relaunch
put the window back at position 1,22, size 1000x700. Maximizing and closing stored
`"clientMaximized": "true"` and kept the previous `clientBounds`; the next start came
up maximized (`_NET_WM_STATE_MAXIMIZED_VERT, _NET_WM_STATE_MAXIMIZED_HORZ`,
1280x779) and un-maximizing restored exactly 1,22 / 1000x700. `clientSidebarClosed`
was correctly *absent* while the sidebar was open; the closed case was not exercised.

**The bug: the whole `runelite` config group was never read.** `LiteUI` bound
`RuneLiteConfig` with `bind(RuneLiteConfig.class).toInstance(new RuneLiteConfig() {})`
- the interface's own defaults - so `ClientUI` used defaults for every option in the
Configuration panel's RuneLite group while the panel happily stored and displayed
the real values. It showed up as `Resize type: Keep window size` in the panel while
the layout still behaved as `Keep game size`: at a 1000x700 window, opening a panel
kept the client at 969 and grew the window to 1242, exactly the KEEP_GAME_SIZE
branch, and `setLastNormalBounds` stored mode `'g'`. Both are now driven by
`configManager.getConfig(RuneLiteConfig.class)`, the same proxy the panel uses.

Verified after the change, same steps: opening the panel at 1000x700 now gives

```
finishing layout - content=1038 client=765 sidebar=273 frame=1040
```

i.e. the client shrinks to its 765 px minimum and the window grows only to 1038
(minimum client + panel) instead of 1242, and the screenshot shows the panel fully
inside the window with the game squeezed to 765. `:shell:compileJava` clean,
AppImage rebuilt and installed, no exception in the run.

This also means the rest of that group - `Lock window size`, `Contain in screen`,
`Remember client position`, `Sidebar toggle key`, `Plugin panel toggle key` - had
never been in effect. They are now wired to the same store; the resize and clamp
work in steps 128 and 129 is what made the difference visible.

Still open: `clientSidebarClosed` for the closed case, and the narrow-screen squeeze
noted at the end of step 128.

### Step 130 - end-to-end pass with the real config bound

A single session that uses everything the last three steps touched, then a restart.

1. With no saved `clientBounds`, the window came up at its minimum, 796x503 centred
   at 242,157 (game 765 + toolbar 31) - a sane default.
2. The toolbar's collapse arrow opened the sidebar: 796 -> 1038 wide, the game
   staying at 765 because that is the client's minimum and `Resize type` is
   `Keep window size` (step 129's fix, working).
3. Logged in against the local world with the Plugins panel open; the plugin list,
   its toggles and the GPU readout all came up normally, window title
   `9Lite - Xzfarm1pass1`.
4. Toggling a plugin in that list wrote `"liteplugins": {..., "loottracker":
   "false"}`; the row under the cursor at that window width was Loot Tracker rather
   than Ground Items (28 px rows again, no bug).
5. Closing the window while logged in showed RuneLite's `Are you sure you want to
   exit?` dialog - `Exit warning: Logged in` does what it says. Confirming it saved
   state and exited cleanly.
6. What was saved: `"clientBounds": "241:157:1038:503:c"` - note the mode letter is
   now `c` (client/window size) where before step 129 the same session saved `g`
   (game size). That is the config proxy fix visible in the file: `Keep window
   size` reached `setLastNormalBounds`. `clientMaximized` was unset and
   `clientSidebarClosed` was absent, both correct for "not maximized, sidebar open".
7. Restart: window back at 241,157, 1038x503, sidebar open, no exception
   (`grep -c Exception` = 0). The sidebar comes back open but with no panel
   selected - RuneLite does not persist which panel was open, so the 273 px column
   is empty until a tab is picked. That is upstream behaviour, recorded here so it
   is not mistaken for a bug.

**One thing is broken: the sidebar hotkey does not fire.** `Ctrl+F11` (the
`Sidebar toggle key` default) does nothing, with the game canvas focused and again
with focus inside the plugin panel, while the toolbar arrow opens and closes the
sidebar correctly. The handler is `ClientUI.dispatchWindowKeyEvent`, registered as
an AWT `KeyboardFocusManager` key dispatcher, and it requires `frame.isFocused()`
before it runs the `HotkeyListener`s; the listener matches via
`Keybind.matches(event)`. Which of those two fails is not yet known - both are the
next thing to instrument. Everything else in the pass behaved.

Verified: no exception in either process, `:shell:compileJava` clean before the
build, AppImage rebuilt and installed for step 129 and unchanged since (this step
changed no code), client and server stopped afterwards.

### Step 131 - the sidebar hotkey works; step 130's note was wrong

Step 130 recorded "the sidebar hotkey does not fire". That was a false negative, and
this step corrects it.

Diagnostics added for this (both behind `-D9lite.debugKeys=true`, so they cost
nothing in normal runs and stay in for the next time a hotkey is suspected):

* `ClientUI.dispatchWindowKeyEvent` prints every KEY_PRESSED with its key code,
  extended key code, modifiers, `frame.isFocused()` and the event's source.
* `HotkeyListener.keyPressed` prints the binding and whether it matched.

What the log showed for `Ctrl+F11`:

```
KEY code=17 ext=17 mods=128 focused=true source=GameCanvas
KEY code=18 ext=18 mods=640 focused=true source=GameCanvas
```

So the dispatcher runs, the frame is focused and the source is the game canvas -
the plumbing is fine. But there is no `code=122` (VK_F11) event at all: under Xvfb
this X server never delivers F11 to the toolkit, so the binding cannot match. That
is the virtual display, not the client, and it means the default `Ctrl+F11` cannot
be exercised headlessly at all.

To prove the path with a key that does arrive, `sidebarToggleKey` was overridden to
`66:128` (Ctrl+B) and the session repeated:

```
HOTKEY 'Ctrl+B' match=true
```

`clientSidebarClosed` flipped to `true`, and the sidebar closed. The *window* stayed
1038 wide, which is correct and is why the first run looked like a failure: with
`Keep window size` the closed sidebar hands its 273 px to the game (765 -> 1007)
instead of shrinking the window. Step 130 only checked the window width, so a
working toggle read as a dead hotkey. Reopening with the toolbar arrow restored the
game to 765.

One more detail worth writing down: a `Keybind` config value is stored in the
format `keyCode:modifiers` (`122:128` for Ctrl+F11), not as text. Writing
`"sidebarToggleKey": "Ctrl+B"` by hand is silently ignored and the default is used -
that cost one test cycle here. The Configuration panel's keybind editor writes the
right format; hand-editing a config file is the only way to get it wrong.

Verified: `:shell:compileJava` clean, AppImage rebuilt and installed, no exception
in any of the three runs, `clientSidebarClosed` written correctly, config restored
to `122:128` afterwards.

### Step 132 - the stock plugin set was fighting the shell

`client/plugins/` still held 26 compiled RT4 plugins from before the shell. Two
known issues traced to them, and a third to their duplicate of a shell feature:

* `KondoKit` painted "KondoKit Loading Sprites..." over the login menu, replacing
  the "New User" label, and over the game view.
* `InterfaceDebugPlugin` is what writes `[DF ACTION]` / `RCMindex` into the chatbox
  after most clicks.
* A second `GroundItems` overlay drew its own labels alongside `GroundItemsPlugin`,
  which is the likely cause of labels stacking over the hover tooltip.

The loader reads `GlobalJsonConfig.pluginsFolder`, default `plugins`, **relative to
the working directory**. All the headless sessions since Phase 0 ran with the temp
directory as their cwd, so they logged "Skipping plugin initialization - /tmp/.../
plugins does not exist" and never loaded any of this - which is why the shell looked
cleaner headless than it does for the user. The harness was seeded with the plugin
folder for this step, and the difference reproduced immediately
(`docs/screenshots/plugins-before.png`: "KondoKit Loading Sprites..." across the
login menu).

Nine folders moved to `client/plugins-disabled/`, nothing deleted, with a README
naming the replacement for each:

| Disabled | Replaced by |
|---|---|
| `BasicInputQOL` | Camera plugin (wheel zoom, middle-drag) |
| `GroundItems` | `GroundItemsPlugin` |
| `ToggleResizableSD` | Graphics plugin's `Resizable SD` |
| `TakeScreenshot` | `ScreenshotPlugin` |
| `KondoKit` | the RuneLite sidebar itself |
| `ChatboxHelmets` | nothing - it calls the live server API |
| `InterfaceDebugPlugin`, `OverheadDebugPlugin`, `VarpLogPlugin` | developer tools, off for a normal session |

Kept: `BetterShiftDrop`, `Craftify`, `EscClose`, `HolidayLoginMusic`,
`IdentifyClueScrolls`, `LoginTimer`, `MiniMenuQOL`, `RememberMyLogin`, `SDChatForHD`,
`SlayerTrackerPlugin`, `SmartRoofs`, `TabReply`, `ValUAdd`, `XPDropPlugin`,
`XPGlobesPlugin`, none of which the shell duplicates.

Verified with the same launch twice, full set then trimmed, against the local
server: before - `KondoKit 2.3` and `InterfaceDebugPlugin 1.3` load and the banner
covers the login menu; after - neither loads, "New User" is back, 16 plugins load,
no exception in either run (`docs/screenshots/plugins-after.png`). Not verified in
game: the ground-item label/tooltip overlap, and any in-game behaviour of the
`ChatboxHelmets` removal (it only adds chat icons).

### Step 133 - what inventory tags / item stats would need (no code change)

Step 132's next item was to port RuneLite's `inventorytags` or the `itemstats`
hover. Neither could be built as it stands, and this step records why, so the next
attempt starts from the right place instead of rediscovering it.

RuneLite draws both by asking its injected client for a widget's bounds:
`client.getWidget(id).getBounds()` gives the inventory slot rectangle, and the
canvas position of that widget is added to it. In this tree there is no equivalent
path from the shell to a component's on-screen rectangle:

* `rt4.InterfaceList.components` is reachable (the shell already pokes it for the
  chatbox line, `LiteUI:412`), and `rt4.Component` carries `x`, `y`, `width` and
  `height`. What it does not expose is how an *item index* maps to a slot: the
  slot size and spacing are constants inside the client's interface drawing code,
  and the loop that draws items is not where `ObjTypeList.get` appears at
  `Component.java:926` (that is model lookup, not the inventory grid).
* There is no widget-hover API: the ground-item hover exists because
  `GroundItemsPlugin` gets the hovered *scene object*, not the hovered component.
  So "which item is the mouse over" has no answer yet either, which is exactly what
  an item-stats tooltip needs.
* `Backpack.snapshot()` gives item id to quantity, so the data side is ready: the
  missing half is index -> rectangle, and hover -> index.

So the prerequisite for both plugins is one small addition to the client: a public
helper that, for the fixed inventory component, returns each slot's rectangle
(and, ideally, the slot under a given mouse position). With that, `inventorytags`
is a fill-and-outline painter over tagged items and `itemstats` is a tooltip on the
hovered slot, both using RuneLite's own config shapes.

Not attempted, deliberately: guessing the slot geometry from a screenshot would
have produced labels a few pixels off, and the empty-Enter/Escape handling in
`KeyRemappingListener` shows how much care this codebase needs around anything the
keyboard can reach.

Registry note from the same audit: `InterfaceList.components` is a plain array the
shell can read, so the helper belongs in the client (where the drawing constants
live) with a thin accessor in the shell, rather than duplicating the numbers.

### Step 134 - inventory slot geometry, first half (grid verified, origin not)

Step 133 said the missing piece for inventory tags / item stats was slot geometry.
This step added `client/src/main/java/rt4/InventoryBounds.java` and measured it
against a running client with `-D9lite.debugInv=true` (a one-shot probe in
`Rt4EventBridge.gameTick`, kept in, off by default).

What the client itself told us (probe log, logged in):

```
Inv: 149:0 4x7 at 16,8 slot 32 margin 10,4 firstItem -1
Inv: 149:0 at 16,8 slots 28 slot0 Rectangle[x=16,y=8,w=32,h=32] slot27 Rectangle[x=142,y=224,w=32,h=32]
```

So the fixed backpack really is interface 149, component 0, and it is 4 columns by
7 rows of 32x32 slots with 10 and 4 pixel margins - the numbers came from the
client, not from a guess. The grid arithmetic checks out: slot 27 is three columns
and six rows along, x = 16 + 3*(10+32) = 142, y = 8 + 6*(4+32) = 224, and the probe
printed exactly that. The formula is the one in `Cs1ScriptRunner:604`, which is
also where the 32 and the per-slot `invOffsetX/Y` come from.

`InventoryBounds` exposes `slotBounds(component, slot)`, `slotAt(component, x, y)`,
`itemAt(component, slot)`, `slotCount`, `fixedInventory()` and the absolute variants.

**Still open: the origin.** `Component.x/y` are relative to the interface that hosts
the component, and the shell's first attempt at adding the host's position resolved
to nothing (`InterfaceList.openInterfaces` has no pointer for 149, so the host is a
child of another interface rather than an open root). Absolute slots therefore
currently equal the relative ones, `(16,8)`, which is not where the backpack panel
sits on screen. Until that is solved, a plugin drawing at these rectangles would
paint in the top-left corner of the game view.

Two more things the probe showed that the next attempt should know:

* `149:0`'s `objTypes` were still `-1` on the tick the probe ran, so the items are
  read from `Inv` (id 93, what `Backpack` uses) rather than from the component when
  the panel is not being drawn.
* `449:0` is a second 4x7 type-2 component - the bank - so anything that keys off
  "the 4x7 inventory" must key off the interface id, not the shape.

Verified: `:client:compileJava` and `:shell:compileJava` clean, AppImage rebuilt and
installed, probe output as above with no exception, and the client logged in
normally with the probe enabled.

### Step 135 - the backpack's host chain resolves to zero

Trying to finish step 134's origin: the new probe prints every `openInterfaces`
entry with the component that hosts it, and `InventoryBounds.origin(interfaceId)`
now walks the whole chain instead of one level (`host.x + host.y` per level, the
same subtraction of `scrollX/Y` the client does). The host table is real:

```
Inv: open host 746:96 -> interface 149 host 0,0 190x261
Inv: open host 548:88 -> interface 271 host 0,0 190x261
Inv: open host 548:75 -> interface 752 host 0,338 519x142
```

So the backpack is interface 149 inside component 96 of the side panel 746, which
is a component of the top-level 548 - three levels, as expected.

**The offsets are all zero.** Every 190x261 side-panel host reports `0,0`, and
`pointerFor(746)` finds no entry at all: 746's own components are drawn as children
of 548 rather than through a sub-interface pointer. The chain therefore stops before
the panel's real screen position, `origin(149)` returns `(0,0)` and the absolute
slot still comes out `(16,8)` - the top-left of the game view, not the backpack
panel on the right.

The position is not in `Component.x/y` for this layout: the fixed HUD's panels are
placed by the client for the *canvas size* (the side panel sits against the right
edge), so no static walk finds it. The next attempt should get it from the client's
own hit-testing instead: `InterfaceList.mouseOverInventoryInterface` and
`mouseOverInventoryObjectIndex` record which inventory slot the mouse is over
(`Protocol:3621`). Hovering a known slot and reading `Mouse.x/y` then gives that
slot's on-screen rectangle by subtraction, which can be validated against the
backpack panel's drawn position and cached per canvas size.

Verified: compiles, AppImage installed, probe output above, client logged in and
played normally with no exception. Unchanged and still true from step 134: the slot
grid itself (4x7 of 32 px at margins 10/4) is correct and comes from the client.

### Step 136 - hover calibration has nothing to measure

Step 135's plan was to get the backpack panel's screen origin from the client's own
hit-testing: hover a known slot, read `Mouse.lastMouseX/Y`, subtract the slot's
relative position. `Rt4EventBridge` now logs every change of the hovered inventory
slot with the pointer position (`-D9lite.debugInv=true`), reading
`InterfaceList.mouseOverInventoryInterface`, `mouseOverInventoryObjectIndex` and
`Mouse.lastMouseX/Y`.

Two things stopped it, and the second is the real one:

1. `mouseOverInventoryInterface` is only set from one branch of `MiniMenu:261`, the
   inventory item's own menu entry, so it needs a filled slot under the cursor.
2. **The test account's backpack is empty.** The slot dump the same probe prints
   (`Inv: slot N item ...`) produced no lines at all, and a 16-pixel sweep across
   the whole backpack panel produced no hover records either. The character is still
   on tutorial stage 71 with nothing in its inventory, so there is no slot to hover.

So the calibration is not wrong, it is unmeasurable on this character. Giving it
items means `::item` from the Commands panel, which first needs the tutorial
dialog closed - a chain of in-game steps that is not a reasonable way to obtain one
coordinate.

**Where this leaves the backpack origin:** two static routes and one dynamic route
have all failed for different reasons (host chain resolves to zero, panel positions
are layout-time, hover needs a filled slot on a character that has none). It is one
number, and every attempt costs a build and a login. Recommendation for the next
step: stop here and pick a RuneLite feature that does not need widget geometry -
there are several left (the `itemstats` tooltip is the only one this number blocks).
If the backpack position is still wanted later, the short route is a screenshot of
the inventory panel with its top-left pixel measured, used as a fixed offset for the
fixed layout and re-measured per canvas size.

Verified: compiles, AppImage installed, client logged in, sweep ran (0 hover
records), no exception anywhere in the session.

### Step 137 - the loot tracker remembers between sessions

Loot Tracker kept its records in a `List` only, so every restart started from an
empty panel; RuneLite keeps its loot history and shows it again. Records now live
in the plugin's own config group.

* Format: one record per line, `timeMillis|itemId:quantity,itemId:quantity`. Small
  enough for a config value, readable if someone opens `9lite-config.json`, and
  the value is recomputed from the items on load rather than stored, so the price
  table stays the single source of truth for gp values.
* `loadRecords()` on `startUp()` (which the plugin manager also re-runs on a
  settings change), `saveRecords()` whenever a record is added and on `Reset` -
  without that last one, Reset would only last until the next restart.
* Bounded by the existing `MAX_RECORDS` of 250, so the value cannot grow without
  limit. A line that does not parse is skipped and counted rather than losing the
  rest of the history; a damaged item pair inside an otherwise good line only
  loses that pair.
* It logs what it restored, once, e.g. `Loot Tracker: restored 2 records worth 1005
  gp`, which is how this step was verified.

Verified: seeded `loottracker.records` with two hand-written records
(`995:1000,526:3` and `526:2`), restarted the client against the local server, and
the log restored exactly 2 records totalling 1005 gp with no exception. Note the
plugin has to be enabled - `liteplugins.loottracker` was `false` in the harness
config from an earlier test, and with it off `startUp()` never runs, which is worth
knowing before blaming the loader.

Not verified: the save path firing from a real pickup, and `Reset` clearing the
config through the panel. Both use the same serialiser the seeded value was written
in, and the reader accepted it, but neither was exercised in game - the test
character has an empty backpack and no NPC with drops in reach.

### Step 138 - test-account setup: where it gets stuck (no code change)

The plan was to give the test character an inventory: teleport off Tutorial Island,
spawn items, and that one bit of setup unblocks the loot tracker's save path and the
backpack-origin calibration. What was learned, in order:

* **`::to lumbridge` cannot be typed yet.** The tutorial dialogue owns the chatbox:
  clicking the input line lands on the dialogue's text area, and nothing typed
  reaches the chat (no `GAME MSG` in the server log, no `Inv: slot` in the client
  log). Escape does not dismiss it either - `EscClose` closes interfaces, and this
  is a script dialogue, not one.
* **The Commands panel is the way round that**, because it sends through
  `rt4.Cheat.execute` without a chat line (that is how step 103 moved this same
  account). Reaching it needs the sidebar, and the sidebar's toolbar strip was
  **unreachable with the saved window position**: `clientBounds` was `241:157`, and
  241 + 1038 = 1279 puts the 31 px strip against the right edge of a 1280-wide
  screen, where clicks at both 1260,168 and 1263,190 did nothing. Moving the window
  to `100:100` in the harness config put the strip at ~1090-1140 and it is plainly
  visible in the screenshot now, so the panel route is viable - the click sequence
  itself is the remaining work.
* The server is no help for a shortcut: `::item <id> [amount]` exists
  (`SpawnCommandSet.kt:67`) and `::to` is driven by `TeleportData`, but there is no
  skip-tutorial command in any of the command sets.

Nothing was changed in the client this step. The harness config now keeps
`clientBounds = 100:100:1038:503:c` and `liteplugins.loottracker = true`, both of
which are better defaults for headless work than what was there (a window pinned to
the screen edge, and a plugin switched off by an earlier test).

Next: click the Commands icon in the toolbar strip, press its `Lumbridge` button,
then send `item 995 1000` from its field. With items in the backpack, three
outstanding items become testable at once: the loot tracker save path (step 137),
the backpack origin (steps 134-136), and any inventory overlay.

### Step 139 - a startup command flag, and the crash it found

Step 138 ended on "the Commands panel is the way round the tutorial dialogue". It
turned out the click targets were the hard part, so this step added the smaller
thing instead: a `--command` startup argument.

* `LiteUI` now reads `--command "<text>"` (with a small `argValue` helper beside the
  existing `hasArg`) and hands it to `Rt4EventBridge.requestCommand`. The bridge runs
  it on the first game tick where `PlayerList.self` exists, through
  `rt4.Cheat.execute("::" + text)` - the same path the Commands panel uses, so no
  chatbox is involved and a dialogue cannot swallow it. It logs
  `Client: running command <text>` so a headless run can prove it fired.

That immediately exposed a **client crash**, which is the important part of this
step. `--command "to lumbridge"` ran, the client went to "Loading - please wait..."
and then died:

```
Error: rt4.ScriptRunner.fillRoofVisibility:1040 rt4.ScriptRunner.updateRoofRemovalMode:992
 rt4.LoginManager.rebuildMap:1220 rt4.client.mainLoop:1776 ...
 java.lang.ArrayIndexOutOfBoundsException: Index 104 out of bounds for length 104
error_game_crash
```

Cause: 9Lite made the scene size dynamic (`SceneGraph.SIZE = chunks * 8`), but
`roofVisibility` is allocated once, on first use, at whatever `SIZE` was then, and
never reallocated. Tutorial Island built a 104 scene; the mainland is 21 chunks =
168, so the refill loop walked past the end of the old array. **Any teleport between
areas of different scene size would crash the client**, which is exactly the kind of
thing a single `::to` in a real session would hit.

Fix (`ScriptRunner`): track the size the array was allocated for
(`roofVisibilitySize`) and rebuild it when `SceneGraph.SIZE` differs. It is a
per-tile flag grid that is refilled immediately after, so rebuilding is the smallest
correct change; it is the only array in the client sized by `SceneGraph.SIZE`.

Verified in two runs against the local server:

* `--command "to lumbridge"` - logged, teleported, **no exception, no
  `error_game_crash`**, and the client rendered the Lumbridge courtyard with other
  players. Before the fix the same run crashed every time.
* `--command "item 995 1000"` - logged, and the inventory probe reported
  `Inv: slot 0 item 995`, so the backpack is populated for the first time this
  session.

Still blocked, and now understood: the HUD stays in **tutorial mode** (the chatbox
still shows "speak with Terrova" and no inventory panel is drawn) because the server
still has tutorial stage 71 - teleporting does not complete it. Until that stage is
finished the inventory panel is not on screen, so step 136's hover calibration and
any inventory overlay still have nothing to draw on. Finishing it needs Terrova's
dialogue on the island, not a teleport.

### Step 140 - roof-crash regression run over six teleports

Step 139 fixed the roof-visibility crash on a scene-size change but only proved it
with one teleport. This step made that testable in a single session: `--command` now
takes a semicolon-separated list and runs them 16 ticks apart (roughly three
seconds, one map load), logging each one.

Run: `--command "to varrock; to lumbridge; to fally; to draynor; to karamja; to
lumbridge"`, logged in, one session.

* All six commands ran, in order, as the log shows.
* **`error_game_crash`: 0. `ArrayIndexOutOfBoundsException`: 0.** Before the fix the
  first cross-scene teleport crashed every time, so the roof grid now survives
  repeated scene-size changes.
* The client was still rendering Lumbridge at the end (screenshot), with the other
  players and their overhead text.
* The scene reported `168 x 168 tiles (21 chunks)` and `9 of 9 map regions loaded`
  after each move.

**One new symptom, and what it is not.** The six-teleport run logged five
`java.lang.RuntimeException: Invalid GZIP header!` (plus follow-ups) that none of the
earlier single-teleport runs had. A second run with only `--command "to karamja"`
produced **zero** of them, so it is not the destination: it is the *rate*. Teleporting
every 16 ticks interrupts a map load that has not finished streaming, and the
interrupted cache fetch then fails to decompress. Nothing crashed and the client
kept rendering, but it is worth knowing two things before anyone reads those lines
as a cache bug:

* single or normally spaced teleports do not log them;
* if a regression run wants a clean log, space the commands further apart than 16
  ticks.

Recorded, not chased further: whether an interrupted map load can leave a region
half-loaded is a separate question from the roof crash, and this step did not test
it in game.

### Step 141 - the tutorial is done, and the normal HUD is on screen

The test account sat on tutorial stage 71 ("speak with Terrova"), which kept the HUD
in tutorial mode and hid the inventory panel from every earlier step. Reading the
server (read-only) showed what completing it actually does - in
`tutorialisland/dialogue/TutorialMagicTutorDialogue.kt`, at the end of the magic
instructor's dialogue:

```kotlin
setAttribute(player, "/save:tutorial:complete", true)
setVarp(player, 281, 1000, true)
teleport(player, Location.create(3233, 3230), TeleportManager.TeleportType.NORMAL)
```

Those are the three things this step did with the new `--command` flag, which is
exactly the shape it was built for:

```
--command "setvarp 281 0 1000; setattribute /save:tutorial:complete true; tele 3233 3230 0"
```

(`setvarp` takes `<varp> <bit offset> <value>`, `setattribute` takes
`<attribute> <value>`, and `tele` takes `<x> <y> <z>`, per the server's command sets.)

Verified: all three commands logged and ran, no crash. In that same session the
tutorial overlay was still open (the server had already sent it at login, and nothing
re-sends it), but **the next login came up with the normal HUD** - real chat lines
("Press Enter to Chat...", a shooting-star broadcast), the Trade and Assist chat
tabs, the full bottom-right tab row, and no tutorial text anywhere. Screenshot in
`docs/screenshots/tutorial-complete.png`.

Two notes for the next headless session:

* The client sometimes lands on 2009scape's **welcome page** ("CLICK HERE TO PLAY")
  instead of the login form after a restart. A click on that button leads to the
  username and password fields; the automated login has to expect it.
* In resizable SD the backpack is a **tab**, not an always-visible panel, so an
  inventory overlay has to draw on the tab's component only while that tab is open.
  That is the same geometry question as steps 134-136, now with a visible target.

This unblocks the inventory work that steps 134-137 and the loot tracker were waiting
on: there is now a normal HUD, a populated state, and a way to put items in the
backpack from a startup command.

### Step 142 - inventory slot rectangles, measured against the client itself

Steps 134-136 built the slot maths and then stalled: `InventoryBounds.origin()`
walked the open-interface host chain and got `(0,0)`, because in resizable SD the
backpack's host components really are at 0,0 - the panel is placed by the layout pass,
not by the host's own x/y. Two findings close that.

**The client hit-tests slots from the component-local pointer only.** In
`MiniMenu.addComponentEntries` the grid is built as
`slotX = (invMarginX + 32) * col`, `slotY = (invMarginY + 32) * row`, plus the
per-slot `invOffsetX/Y` for slots below 20 - all relative to the component, so nothing
in the client recorded where the grid sits on the canvas. The one place the absolute
origin exists is `Cs1ScriptRunner`, which subtracts it to build that local position
(`MiniMenu.addComponentEntries(interfaceMouseY - componentY, interfaceMouseX - componentX, ...)`).

**So the origin is now recorded as it is computed.** `Component` gained
`liteDrawX`, `liteDrawY` and `liteDrawValid`, written for every type-2 (inventory)
component on each layout pass, before the drag override can move it. `InventoryBounds`
gained `drawOrigin()` (that origin, or null before the first pass),
`absoluteSlotBounds()` now prefers it over the host chain, and `slotAtScreen()` was
added for canvas-space lookups.

**Measured, not assumed.** With the backpack open and the pointer swept over the
panel, the `-D9lite.debugInv` probe now logs the client's own hover slot next to the
rectangle this code computes for it:

```
Inv: hover 149:0 slot 16 origin 828,209 drawn 828,209 rect 828,353 32x32 MATCH at 850,357
Inv: hover 149:0 slot 17 origin 828,209 drawn 828,209 rect 870,353 32x32 MATCH at 877,357
```

82 of 84 samples MATCH (the logged pointer is inside the computed rectangle). The
two misses are the probe's own one-frame race - it pairs the slot from the frame's
hit test with the pointer position read afterwards, and both misses are one sample
after crossing a column boundary, with the pointer exactly one slot off. No sample
shows the rectangle itself being wrong.

The numbers agree with step 134's independently verified margins: origin
`(828, 209)`, slot 0 `32x32` at the origin, x pitch 42 (`invMarginX` 10), y pitch 36
(`invMarginY` 4), so slot 4 is at 828,245 and slot 17 at 870,353. Screenshot of the
open backpack: `docs/screenshots/inventory-open.png`.

This is the blocker from `docs/QUESTIONS.md` #7 removed: an overlay can now draw over
a specific slot, which is what inventory tags and item stats need.

### Step 143 - inventory tags, drawn in the verified slot rectangles

Step 142 measured the inventory slot rectangles; this step is the first thing built
on top of them: RuneLite's Inventory Tags plugin behaviour, as a 9Lite plugin.

* `InventoryTagsConfig` is RuneLite's own config interface (2018, kulers,
  BSD-2-Clause), copied with its header and its four display options - outline,
  underline, fill and fill opacity - recorded in `docs/THIRD_PARTY.md`. RuneLite's
  one addition is `taggedItems`, a comma separated id list marked in the file, because
  RuneLite tags from the item's right-click menu and 9Lite does not own that menu yet.
  Tags are read from RuneLite's own keys (`tag_<item id>` in the `inventorytags`
  group, JSON `{"color":"rrggbb"}`), so a tag written by RuneLite or by 9Lite is the
  same tag.
* `InventoryTagsPlugin` paints over the backpack with `OverlayGraphics`, using
  `InventoryBounds.absoluteSlotBounds`. It only paints while the backpack is drawn:
  the component's `rectangleLoop` has to be the current client loop, otherwise the
  panel's last origin would put tags over the game view after the tab is closed. The
  painter drops the game-view clip (`beginCanvasDrawing`) because the backpack is an
  interface rather than the 3D view.

**Verified in game** (local server, resizable SD, coins spawned with `::item 995
1000`, `taggedItems` = `995`):

* With outline on: a green rectangle around the coins slot and nothing over the four
  bones beside it - `docs/screenshots/inventory-tag-outline.png`, and at 4x zoom the
  border sits exactly on the slot edges.
* With fill on at opacity 255 and the outline off: the coins slot is filled green,
  the untagged bones are untouched - `docs/screenshots/inventory-tag-fill.png`. So
  both display options are real, not just the outline.

**Not verified:** the underline option (off by default, not exercised this step), and
the config's stored-colour lookup (`tag_<id>`) - the list was used, the JSON parse was
not exercised against a real stored tag. Tagging from the right-click menu is not
implemented; that is the next step for this plugin.

### Step 144 - tagging items from the right-click menu

Step 143 could only tag items from a config list. This adds RuneLite's way: a "Tag
item" entry on a backpack item's right-click menu, and "Remove tag" once it is
tagged.

* `MiniMenu.LITE_INVENTORY_TAG` (1601) is the new custom action, mapped to
  `MenuAction.RUNELITE` in the bridge next to the tile-mark action, so the plugin
  receives the click and the client dispatches nothing itself.
* The entry is written straight into the client's menu arrays at `size` - the top of
  the drawn menu - because `MiniMenu.add` refuses new entries while the menu is open,
  the same constraint the ground markers plugin works around.
* **Finding the item was the interesting part.** The obvious source,
  `InterfaceList.mouseOverInventoryInterface`, is empty by the time the menu hook
  runs: `addComponentEntries` is skipped entirely once the menu is open, and the
  interface cycle clears the field. The entries themselves carry what is needed - a
  menu entry's two int args are the slot and the component it acts on, the very
  fields the client reads back at `Protocol.processDefaultAction` - so the plugin
  walks the menu for the first entry whose component is a type-2 inventory and whose
  slot holds an item.
* Tagging cycles the colour through red, green, blue, yellow, cyan, magenta (RuneLite
  offers one menu entry per colour; one entry that cycles fits the client's menu) and
  writes it exactly where RuneLite does: `tag_<item id>` in the `inventorytags`
  group, JSON `{"color":"rrggbb"}`.

**Verified in game** (local server, resizable SD, coins in slot 0):

* Right-click a backpack item: the menu reads Use / Drop / **Tag item** / Examine /
  Cancel - `docs/screenshots/inventory-tag-menu.png`.
* Choosing Tag item: a red rectangle appears around the coins slot immediately -
  `docs/screenshots/inventory-tag-rightclick.png`.
* The config file gains `"tag_995": "{\"color\":\"ff0000\"}"` verbatim, so the
  storage format matches RuneLite's. This also exercises the stored-colour lookup
  that step 143 left untested: the tag that was drawn came from that key, with the id
  list empty.
* Re-opening the menu on the tagged item shows **Remove tag** as well; choosing it
  clears the rectangle and the `tag_995` key disappears from the file.

**Not verified: the colour cycle.** Clicking a specific row of the client's menu
headlessly means calibrating its pixel positions, and the row layout shifts by one row
when a tag exists (the menu grows by the Remove tag entry). Two attempts at a second
"Tag item" click landed on a neighbouring row - one removed the tag rather than
cycling it. The cycling code path (`nextColor` + the hex write) is therefore untested,
and the only colour seen in game is the first, red.

**Also still open:** the tag menu entry is offered on any type-2 component slot with an
item, not only the backpack - shops and other inventories with item slots would get it
too. RuneLite shows it on the inventory and equipment; matching that is a filter on
the interface id.

### Step 145 - item stats: value, high alch and GE price on hover

RuneLite's Item Stats plugin, the half of it this client can actually support: the
price information. Its consumable and equipment halves need the food, potion and
equipment tables RuneLite derives from the OSRS cache, which 9Lite does not have, so
they are deliberately not attempted.

* `ItemStatsConfig` (`itemstats`) copies RuneLite's labels: "Show item name", "Show
  value", "Show high alch", "Show GE price", all on by default.
* `ItemStatsPlugin` finds the item under the pointer, reads its definition and the
  price table (`rt4.ItemPrices`: shop value from the cache, high alchemy as 60% of it,
  the bundled Grand Exchange table when it knows the item) and draws a small panel
  with `OverlayGraphics`. Money format is the game's own: 1000000 reads as 1,000,000.
* The hovered item needed a new client field. `InterfaceList.mouseOverInventoryInterface`
  is cleared earlier in the same cycle than a painter runs, so `MiniMenu` now also
  keeps `inventoryHoverComponentId`, beside `inventoryHoverSlot`. The plugin treats it
  as "where the pointer last was": the slot rectangle is computed from
  `InventoryBounds.absoluteSlotBounds` and the pointer has to be inside it before
  anything is drawn, which is also what keeps the panel from showing over a closed
  backpack.

**Where the panel goes, and why.** The overlay pass runs while the scene is drawn -
before the interfaces - so a panel drawn at the pointer inside the backpack was
covered by that panel's own item sprites (the first attempt showed exactly that:
readable but ghosted text with bones drawn over it). The panel is drawn just left of
the backpack panel instead, over game view that is already painted.

**Above-widgets pass: tried, reverted.** The right fix is a RuneLite-style
ABOVE_WIDGETS layer. Hooking it at the end of `InterfaceList.update`, after
`renderTopLevelInterface`, neither drew the panel nor even a solid red test rectangle,
while a debug counter proved the hook ran - drawing there does not reach the raster
that is presented. Reverted in full (`LiteHooks.drawWidgetOverlays`,
`OverlayLayer.paintWidgets` and both plugins' registration were all removed). A future
attempt needs a hook on the presented frame itself, not inside the interface update.

**Verified in game** (local server, resizable SD, backpack open):

* Hovering the coins: a panel reading `Coins / Value: 1 / High alch: 1 / GE: 1` -
  `docs/screenshots/item-stats.png`.
* Hovering a bone: `Bones / Value: 1 / High alch: 1 / GE: 1`. The name follows the
  hovered slot, which is what proves the slot mapping rather than the numbers.

**Not verified:** an item worth more than 1. Both hovered items happen to have a shop
value of 1 in this cache, so the thousands separator and the "GE price when the table
knows it" branch were not seen with real numbers; and the config toggles were not
exercised (all four are on by default, and only the all-on case was seen).

### Step 146 - item stats with real prices

Step 145 left one thing untested: an item worth more than 1, so neither the number
formatting nor the GE price line had been seen with real numbers.

* Emptied the backpack (`::empty`), then `::item 1373 1` for a rune battleaxe, and
  hovered it in slot 0. The panel reads:

  ```
  Rune battleaxe
  Value: 41,600
  High alch: 24,960
  GE: 24,960
  ```

  `docs/screenshots/item-stats-valuable.png`. The thousands separators are there, the
  GE line comes from the bundled table, and high alchemy is exactly 60% of the shop
  value, which is the rule `ItemPrices` implements.
* `format` was also checked on its own against the compiled class (0, 1, 999, 1000,
  52469, 131499, 1234567): `1,000` / `52,469` / `131,499` / `1,234,567`, so the
  separator logic is right at the boundaries too.

**A data note, not a code bug:** the GE price and the high-alch value are equal for
this item, which is a coincidence of the shipped table rather than a lookup mix-up -
the panel reads `ItemPrices.price` and `ItemPrices.highAlchemy` through different
paths, and the ground items overlay in the same session showed a different item with
GE and alch apart.

**Still unverified:** the config toggles (all four are on in every run so far).

### Step 147 - item stats config toggles

Step 146 left the four config keys untested. Two runs covered each key in both
states, hovering the same rune battleaxe in slot 0:

| showItemName | showValue | showHighAlchemy | showPrice | panel |
|---|---|---|---|---|
| false | false | true | true | `High alch: 24,960` / `GE: 24,960` |
| true | true | false | false | `Rune battleaxe` / `Value: 41,600` |

Screenshots `docs/screenshots/item-stats-toggle-alch-ge-only.png` and
`item-stats-toggle-name-value-only.png`. All four keys are read from `config.json`,
each one removes exactly its own line, and the panel still sizes itself from the
remaining lines. Item stats is now finished - drawing, prices, formatting and config.

**Tip for the next person testing this headlessly:** the panel is drawn *left* of the
backpack, at `BackpackInterface.drawOrigin().x - 6 - boxWidth`, so a crop that starts at
x 790 catches it; hovering the wrong slot silently shows nothing rather than an empty
frame, which reads like a broken plugin until you notice the cursor missed.

### Step 148 - inventory tags: the backpack only, and the colour cycle

Step 144 left two things open: the "Tag item" entry appeared on every inventory
component, and the colour cycle had never been seen.

* **The fix.** The menu hook accepted any type-2 component that held an item, so a
  shop's stock or a bank's slots would offer to tag something this overlay can never
  draw - the tag is painted in the backpack's slot rectangles. `InventoryBounds` now
  exposes `INVENTORY_COMPONENT_ID` (interface 149, child 0, packed the way
  `Component.id` and the menu's `intArgs2` are), and `InventoryTagsPlugin` refuses
  every other component. An optional `-D9lite.debugTags=true` prints each refused
  component once, so the gate can be watched.
* **Verified headless**, SD against the local server, rune battleaxe in slot 0 of an
  otherwise empty backpack (`::empty` then `::item 1373 1`):
  * right-click the slot: the menu shows Wield / Use / Drop / **Tag item** / Examine /
    Cancel;
  * click Tag item: `tag_1373` = `{"color":"ff0000"}` in `inventorytags`, and both
    battleaxe slots draw a red outline (`docs/screenshots/inventory-tag-cycle-red.png`);
  * right-click again and click Tag item: the colour advances to
    `{"color":"00ff00"}` and the outline turns green
    (`inventory-tag-cycle-green.png`). **This is the colour cycle that was unverified
    at step 144** - the rows shift once "Remove tag" exists, so the entry is at
    y ~411 px while the cursor's menu has "Remove tag" above it at ~396 px, on the
    window at 100,100 with the backpack open.
* **Not verified: the refusal itself, in game.** Opening a shop or a bank headlessly
  needs a shopkeeper or booth click, and neither `::bank` nor `::shop` is a server
  command (`bank` printed the debug-mode line and opened nothing). Two teleports
  (3208,3221,2 Lumbridge, 3094,3245,0 Draynor) landed near the buildings but with no
  booth on screen to click. The gate is one component-id comparison, and a plain
  session loads exactly one type-2 component (the fixed inventory, 149:0), so what is
  untested is the refusal of a component this build does not otherwise load.

### Step 149 - the extended scene builds the whole square, and the far scenery

Reported in game: the GPU client only worked walking south or west, and going
north or east the map never loaded; and at the extended draw distance Falador's
walls and buildings were missing while the floor was drawn.

Both come from the same thing. When the scene size became dynamic (`SIZE`,
`TILE_OFFSET`, `SCENE_CHUNKS`) the code that turns terrain into tiles, lights it
and builds the GPU geometry kept the vanilla 104-tile window, and so did the loc
reader.

* **North/east void.** `SceneGraph.buildScene` - the plain tiles, the per-tile
  light map and the GPU normals - and `buildGlPlainTiles`, `buildGlShapedTiles`
  and `buildGlLighting` all looped `1 .. 102/103`, with `float[105][105]` and
  `int[105][105]` normals and texture-key scratch arrays to match. On a 21-chunk
  scene the server's area is inset by 32 tiles, so that window is the scene's
  south-west corner plus roughly the south-west 70 of the server's 104: anything
  past scene tile 102 was never tiled, never lit and never given GL geometry.
  Walking north or east of that line (about 18 tiles east of Falador's centre,
  for a Falador scene) left the world empty, which is what "the map refuses to
  load" looked like. Every one of those loops and scratch arrays now spans
  `SIZE`; at the vanilla 104 those expressions give exactly the old numbers.
* **Far scenery.** `SceneGraph.readLocs` dropped every loc outside the same
  window (`tileX > 0 && tileX < 103`), so on the extended scene the terrain was
  built from the cache but the walls, buildings and trees that stand on it were
  never added. Its bounds now use the scene size, and so do the matching checks
  in `LoginManager.areLocModelsReady` and `readDynamicLocs`, `SceneGraph.addLoc`
  and `addLocModel`, `getTileHeight`, the collision clears in `readTerrain` and
  `readDynamicTerrain`, and `::noclip`.

**Verified headless**, SD against the local test world, packaged AppImage, with
`HOME` pointed at a scratch directory so the saved HD display preference could
not push the run into JOGL (see the caveat below). The scene log is the fix:

```
Scene: 168 x 168 tiles (21 chunks), server area inset by 32 tiles, culling radius 25
Scene: 168 x 168 tiles, 12 of 12 map regions loaded, terrain 84 tiles ahead
```

`--command "to falador"`, then `::tele 2964 3440 0` - 60 tiles north of the old
scene-tile-102 edge, where the build area used to end. Both screenshots show
terrain, walls, fences, trees and buildings:
`docs/screenshots/scene-north-falador.png` (standing at the north gate looking
north) and `scene-north-tele.png`. The log also prints caught
`Invalid GZIP header` exceptions from `LoginManager.rebuildMap` (the world-map
image groups, not terrain); they are caught and all 12 regions still loaded.

**Not verified: the HD draw path.** HD cannot be started on the headless display
- JOGL faults in `X11GLXContext.setSwapIntervalImpl2` under Xvfb, the blocker at
the end of `docs/GPU.md` - so this was checked in SD, which shares the scene
build but culls at 25 tiles. The GlTile builders were changed in the same pass,
so an HD session on the real GPU is what confirms the extended-distance half.

## Step 150: the freeze when "Click here to play" is pressed (fixed; verified on the real GPU)

**Symptom.** Pressing **Click here to play** on the welcome screen left the picture
frozen: the window kept showing the welcome screen while the server already had the
player in the world. Reproduced on the real display (`DISPLAY=:0`, RTX 4090, GL
4.6.0, MSAA 4x, HD) with the same config the user runs - `graphics.sceneChunks 20`
(21 chunks) and `graphics.resizableSd true`.

**Two separate bugs, both in the first frame after world entry.**

1. **Resizable SD replaced the HD canvas and never gave the GL renderer a new
   surface.** `DisplayMode.applyResizableSd()` runs from `GameShell.mainInputLoop`
   and is gated on `gameState == 30`, so it fires exactly at "Click here to play".
   It called `setWindowMode(true, 0, false, 0, ...)`: `replaceCanvas` with
   `useHD = false` and mode `0`, which stops the mouse/keyboard listeners, calls
   `client.instance.addCanvas()` - **destroying the canvas the live GL context
   draws into** - and then skips the `GlRenderer.init` that only an HD start does.
   GL kept rendering into a destroyed drawable, nothing was presented, and the
   window kept its last frame for ever. The log line was
   `Canvas: mode 0 -> 0 (resizable SD), canvas 1007x503, raster 512x512, HD`.
   HD draws on a canvas that already fills the window, so the switch has nothing
   to do there: `applyResizableSd()` now returns early while `GlRenderer.enabled`
   (leaving its applied flag alone, so the switch still happens if the renderer is
   turned off later). The five-argument `setWindowMode` also refuses to swap the
   canvas under a live context unless the swap is part of an HD start (`useHD`),
   where the renderer is re-initialised on the new canvas; otherwise it resizes in
   place through `GlRenderer.setCanvasSize`.

2. **The lighting grid was still 104 tiles wide.** `LightingManager.initLightGrid()`
   is only called from `client.mainLoadState == 10` on the loading screen, when the
   scene is still the vanilla 104. With a 21-chunk scene, `buildLightGrid()` and
   `SceneGraph.renderTile` then indexed tile 160 of a 104-wide grid:
   `ArrayIndexOutOfBoundsException: Index 160 out of bounds for length 104`, thrown
   inside `client.mainRedraw`, which aborted every frame - the same frozen picture,
   this time with the extension enabled. `buildLightGrid()` now re-runs
   `initLightGrid()` whenever `SceneGraph.SIZE` no longer matches the grid, so the
   grid follows the scene size. This was the missed half of step 149.

Both are visible in the same session: the canvas swap fires at world entry whether
or not the scene is extended, and the grid crash only with `sceneChunks > 12`.

**Verified on the real GPU** with `/tmp/9lite-freeze2.AppImage`, scratch data and
`HOME`, `graphics.sceneChunks 20` (168 x 168) and `resizableSd true`: welcome
screen → **Click here to play** → the world, HD at 38 FPS
(`docs/screenshots/freeze-after-fix-hd.png`). No `Error:` lines in the
log over the whole session, and `Scene: 168 x 168 tiles, 6 of 6 map regions
loaded` as before. Then `::wm0` back to SD: `mode 2 -> 0` followed by
`mode 0 -> 0 (resizable SD), canvas 1007x503, raster 1007x503, SD` - the
resizable-SD switch still applies in SD, and SD renders the world at 18 FPS
(`docs/screenshots/freeze-after-fix-sd.png`). So
the guard is HD-only and the SD path is unchanged.

Checks: `:client:compileJava :shell:compileJava` and
`tools/gen_settings.py --check` pass (no settings touched); no thread dumps in
`client/`; nothing committed.

## Step 151: walking north or east left the loaded terrain behind (fixed; verified on the real GPU)

**Symptom.** With the extended scene on, walking north or east broke: the ground
ran out and the world stopped, while south and west were fine. Reported after
step 149, which had been checked in SD only.

**Cause.** The region list for a scene is assembled in
`Protocol.readRebuildPacket`, and the radius it requested was
`6 + SceneGraph.CHUNK_OFFSET` - the **current** scene's inset. On the first world
scene that field still described the login screen, which the cache clamps to the
vanilla 13 chunks (inset 0), so the client asked for the server's own 13 x 13
chunks only and got 6 region files. `buildScene` then built the configured 21
chunks (168 x 168) anyway, because `availableChunks()` only looks for *listed*
regions that are missing, not for regions that were never asked for. So 168 tiles
of scene were built over 6 regions of terrain: the scene rendered, the rest of it
had no ground at all - and the player, anchored inside the small block, could walk
straight off its north-east edge into the void. South and west stayed inside the
server's area, which is why those directions worked.

**Fix.** `SceneGraph.chunkInset(chunks)` now derives the inset from a chunk count
instead of the live fields, and `readRebuildPacket` uses
`6 + chunkInset(GlobalConfig.SCENE_CHUNKS)` - the size the scene is about to be
built at. `computeGeometry()` uses the same helper, so there is one definition.
Asking for more than the cache holds stays safe: a region with no map group comes
back as `-1`, is skipped by `rebuildMap`, and `availableChunks()` then clamps the
scene back down, which is how the login screen still builds at 13 chunks.

**Verified on the real GPU** (`/tmp/9lite-ne.AppImage`, scratch data and `HOME`,
`sceneChunks 20` = 168 x 168, HD, RTX 4090). The world scene now logs
`16 of 16 map regions loaded` instead of `6 of 6`; "region(s) ... have no map data"
now appears only for the 13-chunk login screen. Teleporting north to (2915, 3500)
and east to (2995, 3500) rebuilt at `9 of 9` and `12 of 12` regions - the count
follows where the player sits in the 64-tile region grid, and every requested
region exists. Then walked, with real clicks, north to (3001, 3518) and east to
(3013, 3525): terrain, trees, walls and buildings in both directions, minimap
populated, no errors - `docs/screenshots/extended-scene-walk-north.png` and
`extended-scene-walk-east.png`.

Checks: `:client:compileJava :shell:compileJava` and `tools/gen_settings.py
--check` pass; no dumps; nothing committed.

## Step 152: silent headless runs, and the window-mode field that was read from a world preference

**Test audio reached the user's speakers.** Two headless client runs played the
login music and sound effects on the user's real output device. `tools/vx` set
`PULSE_SERVER` to a dead socket, which is not enough: the client opens a
`SourceDataLine` through `JavaAudioChannel`, and javax.sound's "Direct Audio
Device" goes to **ALSA directly**, bypassing PulseAudio/PipeWire. Nothing touched
the user's default sink, device volumes or headset profile - the game just used
the default output like any other application - but it must not happen at all.

`tools/vx` now also exports `ALSA_CONFIG_PATH=tools/headless-alsa.conf`, whose only
default device is `type null` (no `ctl.!default` block either, so no sound-card
control interface is opened), plus the dummy/null drivers for OpenAL and SDL.
The user's rule is recorded in `AGENTS.md` (headless section, item 5): audio is only
ever turned on with a dummy device, never their monitor speakers.
Verified with a javax.sound probe (`/tmp/AudioProbe.java`, 15 s of samples written
to a `SourceDataLine`) run through the wrapper: the mixer list shows only
`default [default]`, the line plays, and `pactl list short sink-inputs` shows **no
new stream** - the only entry was the user's own Webex call. Test audio can no
longer reach the host at all.

**`Preferences.favoriteWorlds` used where `Preferences.windowMode` belongs.** The
suspected bug in `AGENTS.md` is real: CS2 opcode 5308 ("get window mode") returned
`favoriteWorlds`, and the "leave fullscreen" paths in `ScriptRunner` (5301, 5411,
5421) and `client.mainRedraw` set the mode from it too. A world preference is not a
display mode, so a client set to SD could ask for HD on the first frame - which is
also why HD kept starting under Xvfb and faulting in JOGL. All five now read
`Preferences.windowMode`; a fresh profile starts in SD as its default says
(`Canvas: ... canvas 765x503, mode 0, raster 1024x768, SD` in the headless log).

Checks: `:client:compileJava` passes. Not verified on a real GPU after this change:
the SD/HD switch and the fullscreen path.

## Step 153: what walking north actually does; the far-walk packet

Instrumented the rebuild path (`readRebuildPacket`, the "already at this zone"
early return in `LoginManager.loadRegion`) and walked the character headless
(SD, Xvfb, silent) on the local 2009scape world.

**Walking does reach the server.** Minimap-walked 29 tiles north to
(3266, 3367), killed the client, logged back in: the server put the character
back at exactly (3266, 3367), and the same NPC stood on the same world tile
before and after (id 342 at 3281, 3382). Movement and entity positions agree
across the session boundary, so the walk itself is not desynced.

**Far clicks are.** Clicking the minimap far north made the player bounce
between 3298, 3302 and 3293 inside one un-rebuilt scene. The server clamps every
walk destination to `MAX_PATHFIND_DISTANCE` (24 tiles,
`PacketProcessor.processWalkPacket`) while the client walks the whole clicked
path locally, so the client runs ahead and each position correction pulls it
back. Clicks inside the clamp walk cleanly and monotonically (38 tiles north in
one run, 3281 -> 3319).

**The far-walk legs were sent as the wrong walk packet.** `FarWalk` sent every
16-tile leg through `PathFinder.findPath(..., moveType 1)`, i.e.
`MOVE_MINIMAPCLICK` (39). `ClientProt.sendMovePacket` declares that packet 14
bytes longer than it writes, and the server's `MINIMAP_WALK` decoder does read
those 14 bytes (clicked tile, rotation, padding); the client wrote none of them.
Legs now go out as `MOVE_GAMECLICK` (215), the packet for an ordinary world
walk. Filling in the 14 bytes instead is worse: the server disconnects for
"a high rate of invalid packets".

**The scene is only re-sent every 32 tiles.** The server flags a scene update
when the player's chunk (`x >> 3`) is 4 chunks from the last scene graph it sent
(`WalkingQueue.updateRegion`), not on every chunk crossing, and the client can
walk about 52 tiles from the scene centre before the loaded terrain ends
(inset 32 of 168). That is the hard "how far north I can walk" limit, and it is
server-side.

Checks: `:client:compileJava :shell:compileJava` and `tools/gen_settings.py
--check` pass; no dumps; nothing committed. Not observed live: a FarWalk leg
(viewport clicks kept landing on trees and cottages, so the far walk never
engaged) and a mid-walk scene re-centre (the longest clean walk stopped at a
river at (3281, 3319), short of the 32-tile threshold).

## Step 154: north/east walking on the real GPU - reproduced, and the limit is scene tile 103

Ran the client on the user's display with the real GPU (permission given for this
test; audio still forced to the null ALSA device). HD came up on the RTX 4090,
GL 4.6.0 (driver 620.73.04), MSAA 4x of 32x offered, anisotropic 4x of 16x,
41-56 FPS in the scenes I watched.

**Reproduced.** Logged in at (3336, 3303), scene 168 tiles, inset 32. Twenty
ground clicks north in the 3D view walked him to (3334, 3319) and then every
further click bounced him between (3334, 3319) and (3335, 3330) - 11 tiles back
and forth - while the log printed `NoPath: from scene 78,103 to 79,114
destFlag 131328 size 168` ten times. Walking east from (3289, 3283) stopped dead
at (3319, 3286) and stayed there for the remaining clicks.

**The wall is at scene tile 103, in every direction and every scene.** The stalls
above are scene y=103 and scene x=103 in a 168-tile scene; earlier headless runs
stopped at scene 103 too (PR: "player world 3266,3367 scene 82,103"). 103 is the
last index of a 104-tile scene, which is the vanilla size: from the scene centre
at 84 that gives 19 tiles north/east and 84 tiles south/west - exactly the
asymmetry the user reports. `TILE_OFFSET` is 32, so this is not the inset.

The tile the pathfinder is refused at is world (3335, 3330), whose collision
flags read `131328` = 0x20100 (0x100 = blocked, 0x20000 = no floor). It is inside
region 52_52, whose terrain data did load (`12 of 12 map regions loaded`), so the
client has the terrain but has marked it impassable.

**Not fixed.** Next step: find what writes 0x20100 into tiles past scene 103.
`CollisionMap.clear()` leaves interior tiles at 0x1000000 (walkable) and only
walls the outer five, so the flags come from `SceneGraph.buildScene` /
`readLocs` / `readTile`, which are the places to look for a bound still written
against the vanilla 104. The scene never re-centres during a walk either (no
`Rebuild:` line in either walk; it only fires on login and teleport), which is
why the player is pinned to the login scene's terrain.

Checks: `:client:compileJava :shell:compileJava` and `gen_settings.py --check`
pass; client and server stopped; no dumps; nothing committed; the temporary
diagnostics were removed again.

## Step 155: minimap / "Walk here" / WASD never walked; the 104-bound theory ruled out

**The scene tile 103 wall is not a bound.** Step 154 guessed a vanilla 104 bound
was still written somewhere. It is not: `SceneGraph.SIZE` is 21 chunks x 8 = 168
at runtime (Step 154's own log line says `size 168`), every pathfinder loop and
bounds check in `PathFinder` uses `SIZE`, not a constant, and a fresh scene
build loads all twelve location files (`Scene location files 12/12`), so the
client is not missing the rocks either. A collision probe added for this
(the tiles of clear ground in each direction from the player) read
`N=23 E=23 S=43 W=21` in the Lumbridge cow field, `N=29 E=20 S=39 W=4` in the
Grand Exchange and `N=21 E=5 S=1 W=12` at the rock pocket from Step 154 - varied
and plausible for each place, so the asymmetry is scenery, not an off-by-one.
Checked for a one-sided wall as well: at world 3174,3486 the east tile is blocked,
and at 3176,3486 the west tile is blocked, i.e. a real object at 3175, not a
misplaced flag.

**North and east walking does work in open ground, on the real GPU.** At the cow
field (3253,3292), in HD on the RTX 4090, two clicks on the far ground north of
the player walked him six tiles north (scene y 84 -> 90); clicks west, east and
south walked too, with no snap back. What makes it feel stuck is the zoom: the
pick ray is about 65-90 px per tile, so a click 100-200 px from the player is a
one-to-three tile target, and if that one tile is scenery the click does nothing
at all. `findPath` is called with `approx = true`, so a click behind a rock walks
as close as it can - that part was already right.

**Fixed: nothing walked to a stored walk destination.** `MiniMenu.setWalkDestination`
(minimap clicks, the "Walk here" menu action on a tile and `WalkKeys`' WASD steps
all go through it) stored `walkPending` / `walkDestTileX` / `walkDestTileY`, and
nothing ever read them back: `SceneGraph` only draws the destination flag and
then sets `walkPending = false` at the end of the frame. So a minimap click drew
the flag and the player stayed where he was - the minimap was a no-op in every
direction. `setWalkDestination` now walks the tile itself, the way a ground click
does (moveType 0 through `FarWalk` / `PathFinder`, `approx = true`), and only asks
again once the player has moved, so a held key or a click on a blocked tile
cannot flood the server.

**Verified on the real GPU (HD, RTX 4090).** Minimap clicks that previously did
nothing now walk: three clicks moved the player 3 west / 1 south, and further
clicks walked on with no snap back, no exception and no disconnect in the log.
The last four clicks at the top edge of the minimap did nothing, which is the
map border, not the fix.

**Still open.** The `scene tile 103` stalls from Step 154 were not reproduced at
a named spot this time; every stall I could measure was a real object (collision
flags 0x20100 from `CollisionMap.flagScenery`) or the click target being one
tile away. A fresh report naming the spot (`::tele x y 0` while standing there)
would pin the remaining case.

Checks: `:client:compileJava :shell:compileJava` and `gen_settings.py --check`
pass; the temporary diagnostics (collision dump, direction probe, pick/snap
traces, per-tick probe) are removed again; client and server stopped; no crash
logs; nothing committed.

## Step 156: scene tile 103 is not a wall (walked through it); minimap and WASD verified

**The Step 154 "wall at scene 103" does not exist.** Step 155 ruled out a 104
bound in the pathfinder and the collision map from the code and the flags; this
run walks through the tile. Headless, at world (3253,3330) = scene (85,106),
eight viewport clicks north took the player to scene (95,107) and eight more to
(98,108) - straight past 103, with the world tiles advancing one for one
(3330 -> 3332) and no snap back. A `::tele` to world y 3290 and 3330 also put
him at scene 106 and he stayed there. Expecting 103 was a coincidence of where
the test account had been left standing: world (3334,3319) sits at scene 103 in
that scene, and the two stalls reported there were the rock pocket around it
(0x20100 scenery flags, Step 154).

**Minimap clicks walk now (Step 155's fix), verified headless and on the real
GPU.** Headless: one minimap click moved the player up to eight tiles, and a
rebuild fired mid-walk (`zone 406,413 origin 3168,3224 delta 0,40`) with the
world position carrying on correctly - no teleport artifact at the re-centre.
Real GPU (HD): minimap clicks that previously did nothing moved him three tiles
west and one south, and further clicks kept walking.

**WASD walks now.** Nine key presses (w w w a a s s d d) walked the player from
scene (98,108) to (98,98); before Step 155 they stored a destination and did
nothing. A held key does not flood the server: the dedupe in
`setWalkDestination` only re-asks once the player has moved a tile.

**Log noise, unrelated and pre-existing.** `java.lang.RuntimeException: Invalid
GZIP header!` twice at startup (lines 59 and 70 of the run) - the client's
uncompressed-file fallback in the JS5 loader, before login. Not from this work;
left alone.

Checks: `:client:compileJava :shell:compileJava` pass, `gen_settings.py --check`
passes, no crash logs, client and server stopped, nothing committed.

## Step 157: HD checks on the real GPU - walls, item stats, and what is still open

Verification round on the RTX 4090 (HD, scene 21 chunks, draw distance 93 of
119, MSAA 4x, anisotropy 4x), aimed at the one item step 149 left unverified:
whether the **HD** draw path shows the scenery the extended scene now builds.

**Confirmed.** Standing against Falador's south wall (`::tele 2965 3330 0`) the
wall is fully drawn in HD - stone courses, buttresses, the door, holes above -
and from the field south of it (`::tele 2965 3272 0`, then a compass click) a
grey stone wall runs along the upper left with trees, rocks and grass in front
of it, terrain, fences and the road drawn to the horizon. So the loc reader's
scene-size bounds from step 149 are producing wall geometry that HD renders.
Item stats also works in HD: hovering a spade in the backpack printed the
`Spade (2) (GE 4 gp) (HA 4 gp)` tooltip over the game view, which is the
plugin's absolute-origin path running in the GL mode rather than SD.

**Not settled: the wall beyond about 60 tiles.** The far screenshot (58 tiles
south of the wall) shows terrain, trees, a fence and the grey road at the
horizon but no white wall, and I could not rule out that the camera was looking
the wrong way: `::tele` keeps the camera's yaw and the compass click did not
change the view, so the two far shots may both be pointing away from Falador.
The nearer shots prove the geometry is built and drawn; they do not prove it is
drawn 60 tiles out. Settling it needs a controlled camera (yaw set, screenshot,
yaw + 180, screenshot at the same tile), not another teleport.

FPS in these HD scenes was 12-28 in the 1038x503 window, measured while the
extended scene was streaming in; the earlier sessions' 41-56 FPS were at a
closer draw distance, so the two are not comparable.

Checks: no code change this round; `gen_settings.py --check` passes, client and
server stopped after the run, no crash logs, nothing committed.

## Step 158: why the walk stopped going north and east - the pathfinder's 104-tile bounds

The report was "cannot walk to the next chunk north, and the character jumps
about". Three earlier attempts blamed scenery and never reproduced it, because
the failures were terrain-specific: the walk only stalls where the destination
is more than about 100 tiles into the scene.

**Root cause.** `PathFinder`'s search was written for the original 104-tile
scene and expands with hardcoded limits:

    findPathN:  x < 103, y < 103        (four places)
    findPath2:  x < 102, y < 102        (ten places)
    findPath1:  x < 102, y < 102        (six places)

`SceneGraph.SIZE` is 168 now (21 chunks, inset 32), so tiles 103-167 exist and
are drawn, but the search refuses to expand into them. Walking north or east
puts the destination past scene 102/103 and `findPath` returns false, so no
walk is sent at all: the character stands still while the click does nothing.
West and south are unaffected because those moves only need `x > 0`/`y > 0`.
The scene-recentre also moves the player's scene tile by 8 per chunk, which is
why he reached "scene 103" from several different world tiles and always
stopped on the same line, and why the earlier passes read that line as scenery.

The search queue was a second, smaller problem: 4096 entries masked with
`& 0xFFF`, while an extended scene can hold 168 x 168 = 28224 tiles in a search
that fails, so a long walk could wrap the ring and lose the search.

**Fix.** The bounds now follow the scene (`x < SceneGraph.SIZE - 2`,
`y < SceneGraph.SIZE - 1` as appropriate for the +1/+2 lookahead each branch
reads), the queue is 32768 entries with `QUEUE_MASK = 32767`, and every ring
mask uses it. A `WalkDbg` line, gated on `-D9lite.debugWalk=true`, prints the
source, destination, scene size, origin and the first nine collision flags
north of the player when a path is not found; it is what identified this and is
kept for the next walking report.

**Tested** (headless SD, Xvfb, local server, `::tele 3104 3402 0`, minimap
clicks so the camera yaw cannot skew the direction):

- north: 3104,3402 -> 3090,3451, scene y 76 -> 108, four scene rebuilds
  (`delta -8,32`, `delta -16,32`), no stall;
- east: 3098,3473 -> 3106,3487, scene x 98 -> 106, no stall;
- `WalkDbg` count across both runs: 0 (every path the client asked for was
  found, where before the 16-tile north walk from scene 98 printed
  `src 78,98 -> dest 77,114 ... found=false` over all-zero collision flags);
- ground clicks still walk, minimap clicks still walk, SD unaffected.

A separate defect found on the way: `ClientProt.ping(true)` is called at every
step of a scene rebuild, and each call flushed the shared outbound buffer where
it stood. The server logs that as `Skipping packet 93 because already received
more than 10!` for a second or two after every rebuild, and a flush in the
middle of a packet being built (a walk, for instance) sends those half-written
bytes out behind the ping's id. Forced pings are now at most one per ten calls
and only flush when the ping is the only thing in the buffer. Packet 93 is
`PING` server-side (`Decoders530`), so this never dropped a walk itself, but it
is the kind of corruption that would.

Checks: `:client:compileJava` clean, both walks above re-run on the rebuilt
AppImage, no crash logs, client and server stopped, `client/config.json` left at
192.168.0.16, `gen_settings.py --check` passes, nothing committed.

## Step 159: the rest of the 104-tile scene assumptions, and a packager that cannot eat the release file

Step 158 found the pathfinder's hardcoded 104-tile bounds. This sweeps the whole
client for the same mistake.

**Checked and left alone.** `MiniMap` loops over tiles 1..102 and stops loc
placement at 103, and that is correct: the minimap keeps its vanilla 104-tile
window and reaches into the big scene through `SceneGraph.TILE_OFFSET`, so those
numbers are window coordinates, not scene ones. The remaining `104`s in the tree
are `@Pc` line annotations, character tables and the `SCENE_CHUNKS` maths in
`GlobalConfig`, all unrelated.

**Two real ones, both fixed.**

- `ChangeLocRequest.loop()` accepted scenery changes only for `x,y <= 102`. Past
  that, a door opening, a tree being chopped or a fire being lit was silently
  dropped, so the outer 32 tiles of the extended scene kept showing scenery that
  had already changed on the server. It now accepts `x,y <= SceneGraph.SIZE - 2`.
- `Camera`'s 4-tile occlusion sweep was gated on `tileX/tileY < 100`. North or
  east of tile 99 the sweep never ran, so the camera stopped pulling in when it
  clipped a wall in the outer scene. Now `< SceneGraph.SIZE - 4`, which is the
  same bound for a 104-tile scene and correct for the extended one.

**Build script.** `tools/build-appimage.sh` ran `rm -f "$OUT"` and then had
appimagetool write the file in place. Run from the distrobox container it cannot
create files in the project root, so a failed build deleted the working release
AppImage and left nothing - which is exactly what happened while chasing the
walk bug. It now packages into `build/appimage/` and moves the finished image
into place only on success, so a failure leaves the old binary untouched and
says where the staged one is.

**Tested** (headless SD, local server, release AppImage built by the new script):

- north from `::tele 3104 3402`, eight minimap clicks: 3100,3427, scene y 88 ->
  107, two rebuilds, no stall;
- east: 3112,3516 -> 3120,3520, scene x 80 -> 88, no stall;
- north into a river next to that spot correctly does nothing (terrain, checked
  on screen); the campaign does not push the player through water;
- the two JS5 `Invalid GZIP header` exceptions in the log are the pre-existing
  "region outside the server's area, no XTEA key" case that `rebuildMap` already
  documents and skips; nothing new is thrown;
- the script now writes `9Lite-1.0.0-x86_64.AppImage` directly (14:02, 60M).

Checks: `:client:compileJava` clean, client and server stopped, `client/config.json`
at 192.168.0.16, `gen_settings.py --check` passes, nothing committed.

## Step 160: the camera did not move with the scene - the other half of "teleporting"

The walk fix (step 158) stopped the player getting stuck. The report also said
walking north or east "teleports", and that part was still there: at every chunk
boundary the *camera* jumped.

**Cause.** A scene rebuild moves every entity by the origin delta - players,
NPCs, their movement queues, fine positions - and `loadRegion` shifted
`Camera.renderX/renderY` and the locked-camera targets **only on the login
path**. Mid-session it just set `Camera.cameraType = 1`. So after a rebuild
`Camera.cameraX/cameraY` still pointed at where the old origin put the player,
and the next `updatePlayerCamera` found a gap of `delta * 128` units. The gap is
at least 8 tiles (1024) and can be 32 (4096), well past that method's 500-unit
sanity limit, so it hard-snapped the camera onto the player instead of gliding.

**Measured, before the fix** (opt-in `CamShift:` line, SD, walking north):

    Rebuild: delta 0,32 player 83,80
    CamShift: delta 0,32 offset before 25,4096 after 25,0

4096 units is 32 tiles: the camera was a whole chunk behind the character at the
moment the scene recentred.

**Fix.** On a mid-session rebuild the camera's smoothed position and render
position are now shifted by the same delta as everything else, so its offset
from the player is unchanged across the boundary. Guarded by a new
`Camera.placed` flag set in `updatePlayerCamera`: the region load that follows
login comes through the same non-login path with `cameraX/cameraY` still zero,
and shifting those produced a nonsense position (measured: `before -10432,-11072
after -396480,-446272`), so the shift only applies once the camera has been put
on the player. The login path keeps its original render/locked-target shift.

**Tested** (headless SD, local server):

- login: no `CamShift` at all (camera untouched, as vanilla);
- walk north from 3097,3486 to 3099,3520, two rebuilds, no stall, and the
  measured offset after each rebuild is `25,0` - the normal smoothing lag, where
  it used to be `25,4096`;
- release AppImage (14:23) boots, logs in and walks: 3099,3520 -> 3115,3520 east
  (+16 tiles) and further north with no regression.

The `CamShift:` line is gated on the same `-D9lite.debugWalk` switch as the
`WalkDbg:` line.

Checks: `:client:compileJava` clean, release AppImage rebuilt by the staged
build script, client and server stopped, `client/config.json` at 192.168.0.16,
`gen_settings.py --check` passes, nothing committed.

## Step 161: the PING flood finished - no more skipped packet 93 in play

Step 158 cut the forced ping storm in half but the server still logged
`Skipping packet 93 because already received more than 10!` about once a second.
Packet 93 is `PING` server-side (`Decoders530`), which the server drops without
processing, so nothing broke - but the cause was the leftover from that fix:
when the outbound buffer already held a half-written packet, `ping` appended the
idle packet before noticing and returned, leaving the byte in the buffer. Those
bytes then flushed together on the next real write, arriving as a burst of pings
in one tick.

It now checks the buffer *before* queueing anything and returns without touching
the counters, so the ping goes out on a later call when the buffer is empty.
Forced pings are also gated in time (`PING_MIN_MS`, 250 ms) because the login and
scene loads call `ping(true)` from a tight loop where a call count alone still
lets several through in one tick.

**Measured** (headless SD, local server, per-login count of the server line):

- before: about one skipped ping per second of play (16 -> 28 over 12 s idle);
- after: 0 while idle for 40 s, 0 while walking, 0 across a scene rebuild;
- login still produces a burst of about 9 - those are the connection and world
  load, they are PINGs the server discards, and they are cosmetic;
- the keepalive still works: after 40 s idle the client walked east from
  3111,3520 to 3123,3520, so the session was alive throughout.

Checks: `:client:compileJava` clean, release AppImage rebuilt (14:36), client and
server stopped, `client/config.json` at 192.168.0.16, `gen_settings.py --check`
passes, nothing committed.

## Step 162: where the PING actually comes from, and where the count goes

Step 161 left about nine `Skipping packet 93` lines per login. Instrumenting
every send in `ClientProt.ping` (`Ping:` lines under `-D9lite.debugWalk`) showed
**zero** from there while the server still logged eleven, so the sends were
coming from somewhere else:

    Protocol.java:3049   if (ticksSinceWrite > 50) outboundBuffer.p1isaac(93);

That is the vanilla inline idle packet in the main loop's interface-priority
flush: it appends PING and writes the buffer in the same step, and it never goes
through `ClientProt.ping`, so the gates added in steps 158/161 do not see it.
`ticksSinceWrite` is only cleared when that write succeeds, so a frame where the
flush is skipped leaves the counter above 50 and the next loop iteration queues
another ping - the mechanism behind the bursts.

The client now sends roughly one idle packet per second while playing, which is
the intended behaviour, and the server logs one line per second for it. The
remaining lines are the server's accounting, not client flooding: `opCounts` is
filled with zero in `Player.reset()`, `opCounts[opcode]++ >= 10` logs and then
`return`s out of `GameReadEvent.read`, and packet 93 is `PING` in `Decoders530`,
which the server discards without processing. Nothing gameplay-related is lost
while the rate is one per second, and the rate is what the client controls.

**Left as is on purpose.** Gating the `Protocol` line would mean touching the
main flush loop, and the only thing it would buy is tidier logs: the ping is a
no-op the server ignores, the measured steady state is already clean (0 skips
over 40 s idle and through a walk in step 161), and the keepalive is the one
thing a mistake there would break. The `Ping:` line stays as an opt-in
diagnostic next to `WalkDbg:`/`CamShift:`.

Measured: client sends 0 from `ClientProt.ping` during a login (so the earlier
gates are working), server logs 11; both counted over the same 22-second login
window on the headless client.

Checks: `:client:compileJava` clean, release AppImage rebuilt, client and server
stopped, `client/config.json` at 192.168.0.16, `gen_settings.py --check` passes,
nothing committed.

## Step 163: outbound packet audit against the server's size table

The walking work kept raising the suspicion that the client was sending
malformed walk packets, so every raw `p1isaac(<opcode>)` in the client was
checked against `PACKET_SIZES` in the server's `GameReadEvent` and the decoders
in `Decoders530`. Sizes of -1/-2 in that table mean a length byte/short follows,
-3 means the server treats the opcode as invalid, and 0 means no payload.

**Correction to an earlier note in this log.** It said `MOVE_MINIMAPCLICK` (39)
"declares 14 bytes it never wrote". That was wrong: `sendMovePacket` declares
`2 * length + 3 + 14`, writes `2 * length + 3`, and the caller
(`MiniMenu`, minimap click) immediately appends the remaining fourteen -
`clickOffsetX`, `clickOffsetY`, `yawTarget`, three minimap jitter values,
`xFine`, `yFine`, `approximateDestination` and a trailing byte. Fourteen bytes,
matching the decoder's `clickedX, clickedY, rotation, 4 bytes, 2 shorts, 2
bytes`. The packet is well formed and must not be "fixed".

That count matters more than it looks: `decodeWalkInformation` computes
`steps = (remaining - 14) / 2` for minimap walks, so if those bytes really were
missing the server would over-read and derive a garbage destination. They are
not missing.

**Result: no mismatch.** Every variable-length packet the client writes
(117, 167, 178, 201, 215, 237, 39, 77) either writes its length byte directly
(117, 215, 39, 77) or writes a zero placeholder and patches it with `psize1`
once the payload is built (167, 178, 201, 237). Fixed-size writes checked out
too, including the two easy ones to get wrong: 245 (idle/logout request, server
size 0) writes the opcode and nothing else, and 93 (PING, size 0) likewise.
Opcode 163 appears in `ReflectionCheck` but that buffer is the JVM reflection
service's own stream, not the game connection.

So the thing that broke north/east walking was the pathfinder's 104-tile bounds
(step 158) and the camera shift (step 160); no walk packet was ever malformed.

Checks: no code change; `gen_settings.py --check` passes, client and server
stopped, `client/config.json` at 192.168.0.16, nothing committed.

## Step 164: headless soak across six regions, and why the minimap cannot be used as a compass in tests

Ran the Phase 4 kind of walk-around headless: teleport to Falador, Lumbridge,
Varrock, the cow field, Al Kharid and the open desert, then walk four times from
each (`33` clicks in all), recording the world tile before and after every one.

**Result: no crash, no new error.** The client survived all six teleports and
**20 scene rebuilds**, stayed connected, and the only exceptions in the log are
the twelve `Invalid GZIP header` / bare `RuntimeException` JS5 traces that
`rebuildMap` documents as "region outside the server's area, no XTEA key" and
skips. Movement happened in every region.

**What the run also showed, and this is the useful part: the minimap rotates
with the camera.** Clicks to the east and west of the minimap centre walked
*north* - y rose every time - while clicks above and below it moved along the
other axis. That is vanilla: `MiniMap` draws and hit-tests at
`compassAngleOffset + Camera.yawTarget` (lines 269, 278, 468, 498), so the map
turns with the view until the compass is clicked to snap it back to north-up.
An earlier probe that read "east is dead in every region" was reading the
camera's axes, not the world's; clicking east of centre simply walks along
whichever axis the camera is facing.

**Consequence for testing, recorded so the next session does not lose the time I
did:** any scripted walk that needs *world* directions must click the compass
widget first (the small rose at the top left of the minimap, around 962,112 in
a 1038x503 window at 100,100), or drive the camera to a known yaw, before
clicking the minimap. `tools/vx` plus absolute world positions from the `Pos:`
line remain the reliable way to check that a walk landed where it should.

**Not proven by this run:** per-direction correctness in absolute terms. The
soak proves the client walks in every region, survives rebuilds and does not
throw; it does not prove that a given minimap offset maps to a given compass
direction, because the camera yaw was not pinned in this harness.

Checks: no code change; client and server stopped, `client/config.json` at
192.168.0.16, `gen_settings.py --check` passes, nothing committed.

## Step 165: camera yaw in the position line, and the measured minimap geometry

Step 164 said a scripted walk needs the camera yaw pinned first. This adds the
instrument for it and records the geometry I kept guessing wrong.

**`Pos:` now carries the angles.** `GameShell.logPositions` appends
`yaw <Camera.yawTarget>` and `compass <MiniMap.compassAngleOffset>`, both masked
to 2048. The minimap draws and hit-tests at `compass + yaw`, so north-up is that
sum being 0 (mod 2048). At login on the test world it reads `yaw 0 compass 2047`
- north-up.

**Measured minimap, for the next session.** With the client window at 100,100
and 1038x503 (as `runelite.clientBounds 100:100:1038:503` in the config sets
it), the minimap circle is centred at **1032,182** with a radius of about 80 px;
the player dot sits at the centre. Its compass rose is at about 960,116. My
earlier guesses - 1004,154 and 1017,148 - were 30 to 40 px up and to the left of
the centre, which is why clicks I called "east" and "north" walked north and
north-west.

**What this round did not achieve, stated plainly.** Four-direction probes with
the corrected centre and `yaw 0, compass 2047` (so north-up) still did not give
clean world directions: of four clicks, one walked north-east, one
south-south-west and two did nothing, at a spot with trees and a river. The
click-to-tile mapping itself is fine - `Walk:` lines show the requested
destinations - but minimap clicks land on whatever the map shows at that pixel,
so obstacles, the player dot and the map's own scale all change the answer.
Scripted *directional* proof through the minimap is a dead end in this harness;
that is three attempts now, and it should not be tried a fourth time.

If it is needed later, the reliable instrument is a ground click at a known
screen offset with the camera yaw pinned (ground clicks resolve through the
camera, and `Walk:` prints the tile the client asked for), not a minimap click.

Checks: `:client:compileJava` clean, release AppImage rebuilt so the shipped
binary carries the new `Pos:` fields, client and server stopped,
`client/config.json` at 192.168.0.16, `gen_settings.py --check` passes, nothing
committed.

## Step 166: ground-click direction probe, and closing the "can I walk north/east?" question headless

Step 165's note said ground clicks are the honest instrument. Ran that: camera at
`yaw 2047 compass 2040` on open grass near Prifddinas, player at root 619,320,
then eight clicks on a 50 px ring around him, reading the destination the client
computed from its own `Walk: player world x,y -> target world x,y` line.

**Raw result** (delta = target minus player, world tiles):

```
N  (up)      no walk line
NE (up-right) +1,+12
E  (right)    +1, +3
SE (down-right) +1, 0
S  (down)      0, +1
SW (down-left) -1, +1
W  (left)      -1, +5
NW (up-left)   -1, +5
```

**What that does and does not show.** Every click that resolved produced a
sensible nearby tile - one to twelve tiles, in the direction the map showed -
so the screen-to-tile mapping works, there is no swapped axis and no dead
direction. The mapping is rotated relative to the compass: at this camera,
clicks to the right of the player walk north (+y) and clicks to the left walk
north-west, which is what a camera whose view is turned a quarter turn does.
Minimap clicks agree with ground clicks once the minimap centre is right, which
is the cross-check I wanted.

**It does not pin the yaw convention.** I could not establish headless which
world direction `yaw 0` faces, because the two probes that would settle it
(map-top twice, 7 s apart) landed on obstructed ground the first time and moved
+7 north the second. `compassAngleOffset` and `zoomOffset` are *not* a north
correction either: `client.java:679` seeds them from `Math.random()`
(`+-60` and `-20..10`) and `Protocol.java:3012` animates them, so they are map
jitter, not a compass reset. Whether clicking the compass widget zeroes
`Camera.yawTarget` is still unverified.

**Decision: close this thread.** Four rounds have gone into scripted directional
walking. What it has proven is worth keeping - the client walks in every region,
survives 20 scene rebuilds, keeps a valid click-to-tile mapping in all
directions, and throws nothing - and the "north and east are broken" reading
that started it traced to wrong minimap coordinates, not to the client. Anything
further needs a human at the screen watching where the character goes, not more
synthetic clicks.

Checks: no code change this step (the `Pos:` yaw/compass fields went in at 165
and are in the release AppImage); client and server stopped,
`client/config.json` at 192.168.0.16, `gen_settings.py --check` passes, nothing
committed.

## Step 167: the inventory origin, a fourth route - and why it stays open

Step 136 recommended measuring the backpack's on-screen origin from a screenshot
or stopping. Tried the code route first, because `Component.liteDrawX/Y` and
`MiniMenu.inventoryComponentX/Y` both look like the answer:

* `MiniMenu.inventoryComponentX/Y` is assigned in `Cs1ScriptRunner:571` from the
  absolute `componentX/componentY` that `renderComponent` accumulates, so it is
  the inventory component's real draw position whenever the pointer is inside
  its box - and unlike the hover API it does not need a filled slot.
* The probe now prints it (`Inv: origin x,y at mouse m,n`, `-D9lite.debugInv`).

Ran it on a character whose backpack **is** full (eleven hammers, unlike step
136's empty one), opened the inventory panel, and moved the pointer over slots
0, 1, 4 and the panel's blank area. The origin never changed from the `0,0` it
reported at login.

**Inconclusive, not a refutation.** The probe logs `Mouse.lastMouseX/Y`, and in
the same session that read 424,386 while the pointer sat at window 603,446, so
the client's pointer space is not window space (the shell's canvas is 765x503
inside a 1038x503 window). My window-space coordinates for the slots therefore
may never have been inside the component box in the space the hit-test uses, and
that is the likeliest reason the value stayed zero. Recording it as inconclusive
matters: the number is *not* known to be zero-based, and a future attempt should
first convert pointer coordinates with the client's own transform and print them,
rather than trusting window pixels.

**Recommendation, unchanged from step 136 and now backed by a fourth attempt:**
this is one number that has cost four rounds and still needs the pointer-space
conversion to measure. `itemstats` already shows its tooltip (step 157), so the
only feature actually blocked is `inventorytags`. The shortest route left is the
screenshot measurement step 136 named - the panel's inner top-left at a known
canvas size, with the canvas-to-window factor taken from `Canvas:` in the log -
and that belongs in a session with the client on a real display, where a
mismeasured pixel is immediately obvious.

Checks: `:shell:compileJava` clean and the release AppImage rebuilt, so the tree
and the binary agree; the probe is behind `-D9lite.debugInv` and prints nothing
without it. Client and server stopped, `client/config.json` at 192.168.0.16,
`gen_settings.py --check` passes, nothing committed.

## Step 168: the client's pointer space is the window minus 100, 1:1 - and the fourth route is refuted

Step 167 left the inventory origin "inconclusive" because the probe's mouse
numbers did not match the window pixels I had aimed at. This step measured the
mapping instead of guessing it, and that changes the verdict.

**The transform, measured.** The probe now prints `Mouse: x,y` (the client's own
`Mouse.lastMouseX/Y`, on change, behind `-D9lite.debugInv`). Five window points
and their reported pointer positions:

```
window 150,150 -> pointer  50,50      window 150,450 -> pointer  50,350
window 400,150 -> pointer 300,50      window 700,450 -> pointer 600,350
window 700,150 -> pointer 600,50      window 1000,400 -> pointer 900,300
```

That is `canvas = window - 100` with **scale 1:1**, and the last point proves the
canvas is at least 1038 px wide. So the `Canvas: ... canvas 765x503` line in the
log is a startup value that the shell later replaces; the live canvas matches the
window content area. Step 167's 424,386 reading was simply a stale tick.

**The fourth route is refuted.** With that transform, aiming at window 840,220
puts the pointer at canvas 740,120, which is inside slot 0 of the open backpack
(panel interior measured at canvas 708,92, slot 0 = panel + 16,8). Over that
slot, and over slots 1 and 4, `MiniMenu.inventoryComponentX/Y` stayed at the
`0,0` it reports at login. The pointer really was inside the component in the
client's space, so this is not a measurement miss any more: the accumulated
`componentX/componentY` for the fixed HUD panel is genuinely zero-based and does
not carry the panel's screen position.

**Where the position must come from.** With the transform known, the measured
value is already usable: the backpack panel's interior top-left is canvas
**708,92**, so slot 0's absolute rectangle is **724,100** and slots step by 42
and 36 px. Those are the numbers `inventorytags` needs. They have not been
verified by drawing - that is the next step, and it needs a screenshot with the
rectangles painted - but the values now come from a measured panel position
rather than from a guess, which is what steps 133-167 could not say.

**What is left to explain:** `mouseOverInventoryInterface` never becomes
non-null, so the probe's `MATCH`/`MISS` branch never runs and the hover API -
which `itemstats` uses - could not cross-check the rectangles. The likely reason
is that the interface hit-test uses `ScriptRunner.interfaceMouseX/Y`, a third
space again, and that is the one number a follow-up should print before drawing
anything.

Checks: `:shell:compileJava` clean, release AppImage rebuilt; both probe prints
are behind `-D9lite.debugInv` and silent without it. Client and server stopped,
`client/config.json` at 192.168.0.16, `gen_settings.py --check` passes, nothing
committed.

## Step 169: the slot grid painter, and the overlay space is not the pointer space

Step 168 ended with the panel measured at canvas 708,92 and the plan to paint the
28 slot rectangles and look. Both happened, and the looking found a coordinate
space I had wrong.

**Added:** `shell/.../plugins/overlay/InventorySlotDebug.java`, an
`OverlayPainter` that outlines the backpack's 4x7 grid of 32 px slots stepping 42
and 36 px, registered by `OverlayLayer.paint` when `-D9lite.debugInvGrid` is set.
It draws nothing in a normal run.

**The first run put the rectangles 100 px left of the panel.** With the constants
at 708,92 the outlines appeared at window 710,90 - which is `Camera.viewportX` plus
the constants, with `viewportX` zero. So the overlay layer paints in **window
space**: the same space the screenshots are measured in, 100 px right of the
pointer space `Mouse.lastMouseX/Y` reports (`canvas = window - 100`, step 168).
Three spaces, not two:

```
screenshot / overlay :  window pixels            panel interior at 808,192
pointer (Mouse.*)    :  window - 100             same point at 708,92
interface hit-test   :  ScriptRunner.interfaceMouseX/Y, still unmeasured
```

Constants corrected to 808,192 and rebuilt: the grid now sits exactly over the
panel's rectangle, columns on the item columns.

**Not verified: that the squares contain the items.** The backpack would not
reopen in that run - the bag tab is in the bottom strip and repeated clicks at
714,490 and 803,497 did not switch the panel back on, while the same clicks worked
in the earlier session - so the screenshot shows the grid over terrain with the
panel closed, not over items. The row phase also looks 4 px high against the panel
screenshots from steps 165-167, which would put `PANEL_Y` at 196 rather than 192.
Both need one more run with the panel open; neither can be settled from the frames
I have.

**What is now certain:** the painter mechanism works and is cheap to reuse - a
rect at a given window coordinate lands there, with no overlay exception in the
log - and the overlay/pointer split above is measured, not inferred. That split is
the reason steps 133-168 kept missing: every earlier attempt converted between two
of the three spaces and never all three.

Checks: `:shell:compileJava` clean, debug AppImage built and run, 0 overlay
failures (`stopped drawing`) in the log, grid drawn as described. Release AppImage
rebuilt so the tree and the binary agree; client and server stopped,
`client/config.json` at 192.168.0.16, `gen_settings.py --check` passes, nothing
committed.

## Step 170: the slot grid verified against the items - origin 829,206

Step 169 built the grid painter but could not get the backpack open in the same
frame, so the rectangles were never checked against items. This step closed that
without another session: an earlier frame from this session (`win3.png`, backpack
open, eleven items) still had the panel in it, so the grid was drawn onto that
image and the item positions measured from its pixels.

**Measurement.** Crop the panel, threshold the item sprites' bright pixels, and
take the column and row profiles:

```
column centres: 845, 887, 927.5, 969.5   -> step 41.5 - 42
row centres:    222, 259, 295            -> step 36 - 37
```

So the client's own spacing (32 px slots with 10 and 4 px gaps) was right all
along, and only the origin was wrong: slot 0's rectangle is **829,206** in window
pixels, not 808,192. The painter's constants are now those values, and redrawing
the grid onto the same frame puts every sprite inside its rectangle - two hammers
and two knives in the first row, four knives in each of the next two, the rest
empty.

Two of my own errors are worth recording because both cost a run: the overlay
space is window space, 100 px right of the pointer space (step 169), and I had
then subtracted half a slot twice when converting a centre to a rectangle, which
put the first attempt 21 px left and 14 px up.

**What this means for `inventorytags`:** the geometry it needs now exists and is
measured - slot 0 at 829,206, 42 x 36 steps, 32 px squares, in the same space the
overlay layer paints in. What is still missing is only the code: `InventoryBounds`
still computes absolute slots from the component tree (which reports 0,0), so it
returns rectangles at 16,8. Wiring the measured origin into it - and re-checking
at a second window size, since the HUD is laid out against the canvas - is the
next step, and it is small.

Checks: `:shell:compileJava` clean, release AppImage rebuilt; the grid was checked
by compositing it onto a real frame, not by a live run this time. Client and
server stopped, `client/config.json` at 192.168.0.16, `gen_settings.py --check`
passes, nothing committed.

## Step 171: `absoluteSlotBounds` already works - the origin comes from `liteDrawX/Y`

Steps 133-170 treated the inventory origin as unsolved and assumed
`InventoryBounds` still answered (16,8). It does not: it prefers
`Component.liteDrawX/Y`, which `Cs1ScriptRunner:325` records on every layout pass,
and this step measured that path directly.

**The probe now prints it** (`-D9lite.debugInv`), once per distinct value:

```
Inv: drawOrigin 563,213 valid true component at 16,8 slot0 java.awt.Rectangle[x=563,y=213,width=32,height=32]
```

So `absoluteSlotBounds` returned a real absolute rectangle, 32x32, at 563,213 -
not 16,8. `liteDrawValid` was true, meaning the component had been drawn.

**It agrees with the fixed layout.** That reading was taken while the canvas was
still the startup 765x503 (`Canvas: ... canvas 765x503`), and 765 - 190 (panel) -
12 (right margin) = **563** exactly. The y, 213, is the panel's top plus the
15 px above the first slot row. Independently, the sprite measurement from step
170 put slot 0 at 829,206 in a 1038-wide window whose canvas reported 1007 wide,
and 1007 - 190 - 12 + 16 = **821** against the measured 829 - eight pixels apart,
which is the remaining discrepancy to chase (the margin is probably 4, not 12, or
the panel is a little wider than 190).

**The caveat a consumer must know:** the value is stale until the component is
drawn at the current size. The probe kept reporting 563,213 after the window
resized to a 1007-wide canvas, because the panel had not been redrawn since.
`drawOrigin` already returns null while `liteDrawValid` is false, which is the
right guard, but a plugin should also be ready for a value that belongs to the
previous canvas size for a frame or two after a resize.

**Not verified live:** a frame with the backpack open *and* the probe reporting
the current-size origin. The tab could not be opened reliably in this run - the
same click coordinates worked in earlier sessions and did not here - so the
convergence above rests on the startup reading plus the sprite measurement from
step 170, which are two independent sources and agree to within the layout
arithmetic. One screenshot with the bag open on the real display settles it.

**Consequence for `inventorytags`:** nothing is blocked in the geometry code.
`InventoryBounds.absoluteSlotBounds` returns usable rectangles today; what is
missing is the plugin itself and the 8 px reconciliation above.

Checks: `:shell:compileJava` clean, debug AppImage run, probe output as quoted,
release AppImage rebuilt. Client and server stopped, `client/config.json` at
192.168.0.16, `gen_settings.py --check` passes, nothing committed.

## Step 172: `--plugin-test` was broken; the inventory plugins were never blocked

Two things came out of starting the next item, and the bigger one was not the one
I set out to do.

**`--plugin-test`, documented in `README_9LITE.md`, crashed.** Run against the
release AppImage it died before printing anything:

```
Exception in thread "main" java.lang.NullPointerException
    at plugin.api.API.AddMouseListener(API.java:147)
    at ...GroundItemsPlugin.startUp(GroundItemsPlugin.java:197)
    at ...LitePluginManager.applyEnabled(LitePluginManager.java:379)
    at ...LiteUI.pluginTest(LiteUI.java:182)
```

The offline path starts every enabled plugin with no applet, so
`GameShell.canvas` is null and the first plugin that wants a mouse listener
throws. `AddMouseListener`, `AddMouseWheelListener` and `AddKeyboardListener` now
record the listener and print one line when there is no canvas, instead of
dereferencing it:

```
API: no game canvas, mouse listeners are recorded but detached (offline run)
```

Re-run on a rebuilt AppImage: **exit 0**, and the whole self-check runs -
`cameraSpeed` 1.0 -> 2.5, `rightClickMoves` false -> true, `fpsLimit` 30, vsync on,
disable/re-enable, `persisted enabled=true`. A normal run still has a canvas, so
it takes the old path and prints nothing new.

**Inventory Tags and Item Stats were never blocked.** Steps 133-136 said the
missing slot geometry blocked both, and `QUESTIONS.md` still said so. Both plugins
are implemented and registered (`LitePluginManager`), and Inventory Tags paints
through `InventoryBounds.absoluteSlotBounds` - the API that step 171 showed
returns a real rectangle from a valid `liteDraw`. The question is marked resolved
with the answer rather than deleted, and no code was needed for it.

**One thing to check with eyes:** in this session the side-panel tab strip
stopped responding - clicks on the bag and the combat tab, at coordinates read
from the live frame, opened nothing, while the same clicks worked in the earlier
session. It is most likely the strip's y moving with the chat box between my
screenshot and my click, but if clicking a side-panel tab does nothing for you,
that is a real bug and this note is the starting point.

Checks: `:client:compileJava` and `:shell:compileJava` clean; `--plugin-test`
exit 0 with the output above on a freshly built AppImage; release AppImage
rebuilt. Client and server stopped, `client/config.json` at 192.168.0.16,
`gen_settings.py --check` passes, nothing committed.

## Step 173: every offline self-check run against the release binary

Step 172 fixed `--plugin-test`'s null-canvas crash. This runs all seven checks
`README_9LITE.md` documents, against the release AppImage, capturing exit status,
line count and any exception text:

| check | exit | what it printed |
|---|---|---|
| `--xp-tracker-test` | 0 | 13 lines, no exception |
| `--keyremap-test` | 0 | 21 lines, no exception |
| `--progress-bar-test` | 0 | 6 lines: font `SansSerif 11` ascent 12 height 16, wrapper 182x23, bar 168x16, three label bounds, wrote `/tmp/xp-progress-bar.png` |
| `--camera-test` | 0 | 9 lines: middle drag dx10 -> yaw -20 and dy10 -> pitch +10, speed 2 -> -40, invert -> +40, off-viewport no-op, right-click default/empty/object/menu cases |
| `--config-panel-test` | 0 | 2 lines: config file created and `persisted=true` |
| `--tile-test` | 0 | 7 lines: stored highlight, tile flags, the destination colour with alpha, and the hidden/cleared cases |
| `--plugin-test` | 0 | 13 lines: camera speed default and set, right-click, fps limit, vsync, disable/re-enable, `persisted enabled=true` |

**All seven exit 0 with no exception text.** That is a useful milestone in itself:
the self-checks are the only way this project can assert behaviour without a
person at the screen, and one of them had been silently dead.

`--camera-test`'s numbers are worth keeping: they are the middle-drag contract
written down - 10 px of horizontal drag is -20 units of yaw, 10 px vertical is
+10 of pitch, doubling the speed doubles the yaw change, and inverting flips the
sign - all without a display.

**Honest scope.** These checks prove the plumbing (config round-trips, option
resolution, geometry arithmetic, listener wiring) and that nothing throws on the
path. They do not prove anything renders correctly, and they say nothing about
GPU behaviour. `--plugin-test` failed before step 172; the other six were run
after that fix, and I did not rebuild the pre-fix binary to learn whether the
same guard is what they needed - only `--plugin-test` was demonstrated broken.

Checks: all seven commands above run against `9Lite-1.0.0-x86_64.AppImage`, exit
0, no exceptions. Client and server stopped, `client/config.json` at
192.168.0.16, `gen_settings.py --check` passes, nothing committed.

## Step 174: there is no separate interface pointer space - the dead tab strip stays open

Step 172 left one unexplained symptom: clicks on the side-panel tab strip opened
nothing, and the obvious suspect was a third coordinate space. `ScriptRunner`
keeps its own pointer (`interfaceMouseX/Y`) for interface hit-testing, and the
docs had noted it twice as the unmeasured one. The probe now prints both:

```
Mouse: 424,386 interface 424,386     Mouse: 400,200 interface 400,200
Mouse: 503,346 interface 503,346     Mouse: 600,346 interface 600,346
Mouse: 100,100 interface 100,100     Mouse: 800,150 interface 800,150
```

**They are the same value in every sample, so the theory is wrong.** There are two
spaces, not three: the overlay and screenshots in window pixels, and the client's
pointer at window minus 100, which both `Mouse.lastMouse*` and
`interfaceMouse*` use. A click at a given window point therefore reaches the
interface hit-test at exactly the place the interface was drawn, which is the
premise a tab click needs and it holds.

That means the dead tab strip was not a coordinate bug. The likeliest remaining
explanations are the ones I cannot test headless - the strip's y moving with the
chat box between my screenshot and my click, or a hit-test condition on that
particular interface (a click-through or hidden flag) that my synthetic clicks do
not satisfy. It stays on the list for a session with eyes on the screen; nothing
in this round changed how tabs behave.

**Also this round:** all seven offline checks now run and pass (step 173), so
`README_9LITE.md`'s self-check paragraph became a table saying what each one
asserts, with the two inventory debug flags documented, and a line stating plainly
that these checks prove plumbing rather than rendering.

Checks: `:shell:compileJava` clean, debug AppImage run, probe output above,
release AppImage unchanged and already current. Client and server stopped,
`client/config.json` at 192.168.0.16, `gen_settings.py --check` passes, nothing
committed.

## Step 175: a plugin smoke test that starts and stops all 42 of them

Step 172's `--plugin-test` crash was a plugin start-up path that throws when
there is no game. Nothing checked that, so a defect of that class could only be
found by a player. This adds the check.

**`--plugin-toggle-test`** (`LiteUI.pluginToggleTest`): builds a plugin manager
over a throwaway config file, then for every registered entry calls
`setEnabled(entry, true)` followed by `setEnabled(entry, false)`. `setEnabled`
already catches a thrown start or stop and prints `Could not start <name>: ...`,
so the check redirects `System.err` for the duration and counts those lines,
reporting the total and up to twenty of them:

```
plugin-toggle-test plugins=42 started=42 stopped=42 failures=0
```

**42 plugins, every one starts and stops cleanly with no game attached.** That is
both a result and a guard: any future plugin that assumes a canvas, a scene or a
logged-in player will fail this check instead of failing for a user.

The run also corrected a figure in the docs: `README_9LITE.md` said "about thirty
plugins"; the manager registers 42, so the README now says 42 and names this check
as where the number comes from. The check is listed in the self-check table
alongside the other seven.

**Scope, as usual:** this proves start-up and shut-down are exception-free
offline. It says nothing about whether a plugin draws or behaves correctly, and a
plugin can pass this and still be wrong on screen.

Checks: `:shell:compileJava` clean, AppImage built and the check run with the
output above, `--plugin-test` still exit 0. Release AppImage rebuilt. Client and
server stopped, `client/config.json` at 192.168.0.16, `gen_settings.py --check`
passes, nothing committed.

## Step 176: docs audit - four plugins were missing from PLUGINS.md

`docs/PLUGINS.md` is meant to list every plugin with its state. It did not, and
nothing said so. This step compared the two mechanically instead of by eye: parse
the `new <Name>Plugin(` calls out of `LitePluginManager`, read each class's
`@PluginDescriptor` name, and check each name appears in the document.

```
registered plugin classes: 42
plugin display names: 42
UNDOCUMENTED in PLUGINS.md: ['Boosts Information', 'Inventory Tags', 'Item Stats', 'Shop Stock']
```

Four of 42 were undocumented, and they are the four newest. Their rows are now in
the table, written from the code rather than from memory:

* **Boosts Information** - the boost panel, the 100-tick drain (60 s on this
  server's 600 ms tick), the next-decay line, and the settings that narrow it;
  2009scape has no Preserve prayer so RuneLite's branch for it is absent.
* **Inventory Tags** - `Tag item` / `Remove tag` on the backpack menu, drawn from
  `rt4.InventoryBounds`, backpack only.
* **Item Stats** - the hover tooltip: name, value, high alch, GE price, each
  switchable, prices from the bundled table with alchemy as the fallback.
* **Shop Stock** - name search with prices, stock table generated by
  `tools/gen_shops.py`, no live quantities.

Their states are marked honestly: Item Stats' tooltip has been seen on screen
(step 157), while Boosts, Inventory Tags and Shop Stock are implemented but their
panels and drawings have **not** been seen, and the rows say so.

Re-running the same comparison now reports `still undocumented= []`. The check
itself lives in this step's shell transcript rather than in the repo - if it
should run on demand, it belongs in `tools/` as a script, which is the obvious
next tidy-up.

Checks: the comparison above before and after (4 missing -> 0), the table's row
count and the four new rows inspected in context. No code changed, so no rebuild.
Client and server stopped, `client/config.json` at 192.168.0.16,
`gen_settings.py --check` passes, nothing committed.

Correction to the above, same step: the four rows were first inserted after the
last table row in the file rather than after the last row of the **What already
exists** table, which put three-column rows inside the five-column "Order" table
and would have rendered as a broken table. Moved into the right table, and checked
mechanically: all 31 rows of that table now have three cells, and the four names
appear nowhere else in the document.

## Step 177: the plugin/docs drift check is a tool now

Step 176's comparison lived in a shell transcript, which is the same problem it
was fixing: a check nobody can re-run is not a check. `tools/check_plugins.py`
now does it, in the style of `tools/gen_settings.py`:

* reads the `new <Name>Plugin(` calls out of `LitePluginManager`, so the manager
  stays the single source of truth for what exists;
* reads each plugin class's `@PluginDescriptor(name = "...")` for the name the
  panel shows;
* exits non-zero, naming them, when any of those names is missing from
  `docs/PLUGINS.md`.

Verified both ways, because a check that only ever passes proves nothing:

```
$ python3 tools/check_plugins.py
check_plugins: 42 registered plugins, 42 with a descriptor, documenting .../docs/PLUGINS.md
check_plugins: every registered plugin is documented          -> exit 0

$ grep -v "^| Shop Stock |" docs/PLUGINS.md > /tmp/plugins-missing.md
$ python3 tools/check_plugins.py --plugins-md /tmp/plugins-missing.md
check_plugins: MISSING from the docs: Shop Stock               -> exit 1
```

`--plugins-md PATH` exists for exactly that test. The tool also lists plugins that
are in the tree but not registered, as information rather than an error - a plugin
being written is not drift - and warns when a registered class has no
`@PluginDescriptor`.

`README_9LITE.md` now says, next to the `gen_settings.py` note, that the plugin
list is checked the same way and why the check exists.

Checks: the two runs above (exit 0 on the real document, exit 1 on a copy with one
row removed), `gen_settings.py --check` still passing. No Java changed, so no
rebuild. Client and server stopped, `client/config.json` at 192.168.0.16, nothing
committed.

## Step 178: one command for every check - tools/selfcheck.sh

Ten checks existed and each was run by hand. `tools/selfcheck.sh` runs them all:
the two documentation checks (`gen_settings.py --check`, `check_plugins.py`) and
the eight offline shell checks, one line each, non-zero if anything fails.

```
$ tools/selfcheck.sh
PASS  docs/SETTINGS.md current
PASS  docs/PLUGINS.md covers every plugin
PASS  --xp-tracker-test        (from-zero=300)
PASS  --keyremap-test          (persistedUp=I)
PASS  --progress-bar-test      (wrote /tmp/xp-progress-bar.png 182x23)
PASS  --camera-test            (mbMenu dyaw=0 click=2)
PASS  --config-panel-test      (persisted=true)
PASS  --tile-test              (destination on the current tile hidden=false ...)
PASS  --plugin-test            (persisted enabled=true)
PASS  --plugin-toggle-test     (plugins=42 started=42 stopped=42 failures=0)
selfcheck: all checks passed
```

It takes an AppImage path, or finds the release one beside the repo folder, and
skips the shell half with a clear line when there is no binary. Runs go through
`tools/vx` with the data and home directories in a temporary folder, which is
cleaned up on exit along with any `9lite-*.json` the checks leave behind, so a
self-check never touches the player's own settings.

**A trap worth remembering, now in `RUNNING.md`:** the first version exported
`HOME` before calling `tools/vx`, and every shell check failed with
`distrobox container 'xvfb' is missing`. Rootless podman keeps its store under the
caller's `HOME`, so a temporary home hides the container. The override has to go
inside the container command:

```
tools/vx env HOME=/tmp/test-home NINE_LITE_DATA_DIR=/tmp/test-data ./9Lite.AppImage --camera-test
```

The failure output is worth keeping in mind for its shape: ten checks "failing" in
a row, all of them for one reason outside the code.

Checks: `tools/selfcheck.sh` run twice (once after the path fix, once after the
HOME fix), exit 0 with all ten PASS lines above. No Java changed. Client and
server stopped, `client/config.json` at 192.168.0.16, `gen_settings.py --check`
passes, nothing committed.

## Step 179: two more offline checks existed and were not being run

`tools/selfcheck.sh` says it runs every check that needs no screen; it ran eight.
`LiteUI` has ten check flags (`--event-log` is a logger, not a check):

```
--camera-test --config-panel-test --config-self-test --event-log --icons-test
--keyremap-test --plugin-test --plugin-toggle-test --progress-bar-test --tile-test
--xp-tracker-test
```

The two that were never run or documented:

* **`--config-self-test`** - the shell's own settings, not a plugin's:
  `lockWindowSize=true`, `uiWindowOpacity=90`, `rememberScreenBounds(default)=true`.
* **`--icons-test`** - every plugin's sidebar icon with its pixel size and colour
  count, RuneLite's XP icon PNG (23x22, 20 colours), the configuration icon
  (16x15, 115 colours), and then the **missing-path fallback**: it asks for
  `/icons/does-not-exist.png`, the client answers `9Lite icon missing, drawing it
  instead`, and a 16x16 placeholder comes back. That `(missing path)` line looks
  like a failure in the self-check summary and is not one - it is the test doing
  its job, which is worth knowing before someone "fixes" it.

Both are in `selfcheck.sh` now, and the README table lists all ten, with the count
corrected from "seven" to "ten" and a line saying `selfcheck.sh` runs the lot.

```
PASS  docs/SETTINGS.md current
PASS  docs/PLUGINS.md covers every plugin
PASS  --xp-tracker-test / --keyremap-test / --progress-bar-test / --camera-test
PASS  --config-panel-test / --config-self-test / --icons-test / --tile-test
PASS  --plugin-test / --plugin-toggle-test
selfcheck: all checks passed
```

Checks: `tools/selfcheck.sh` exit 0 with twelve PASS lines (two documentation plus
ten shell), and `--icons-test` read in full to confirm the missing-path line is
the fallback test. No Java changed. Client and server stopped, `client/config.json`
at 192.168.0.16, nothing committed.

## Step 180: the event bridge was checked live, and `--event-log` was missing two events

No offline check covers the plugin event bridge - every panel, overlay and
counter above it assumes events arrive. `--event-log` exists for exactly that,
so this step ran it against a real login (server + client under Xvfb, the usual
account), then read the log.

**Before:** the log showed `game-state`, `chat`, `menu-entry`, `menu-click`,
`menu-opened`, `npc-spawn`, `npc-despawn` and `item-spawn`. Two bridged events
never appeared:

* **`GameTick`** - the heartbeat for XP Tracker, Metronome, Timers and Boosts.
  It was firing (the inventory probes print from inside `gameTick()`), but
  `EventLogger` in `LiteUI` has one hand-written `@Subscribe` per event and had
  no handler for it, while the class's own javadoc says it prints every bridged
  event. The README repeated that.
* **`StatChanged`** - what XP Tracker and Boosts read. Same gap.

`ItemDespawned` and `MenuOpened` turned out to be handled already, and
`PostMenuSort` is deliberately absent (it fires on every menu build).

**After** adding the two handlers and rebuilding:

```
54 event game-tick
23 event stat
12 event item-spawn
 6 event menu-entry
 4 event chat
 3 event game-state
 2 event npc-spawn
 1 event menu-opened   1 event menu-click
```

`event stat skill=HITPOINTS xp=1154 level=10 boosted=10` and 22 skills at
level 1 - which looks wrong at a glance and is not: that account really is
level 1 everywhere except hitpoints. The bridge is passing real values.

Checks: `:shell:compileJava` exit 0; debug AppImage built and run; the tally
above read from `/tmp/ev3.log` after a full login, a right-click and a
walk-everywhere click. `--event-log` now matches its description, and the README
lists the eleven event names it prints with a note to filter `game-tick`.
Nothing here was checked on screen.

## Step 181: login printed six stack traces, and window resize does work

Two things came out of a resize probe against a real login. One was a bug, one
was me being wrong.

**Window resize (SD).** `xdotool windowsize` through 1200x760, 800x600, 900x700,
1200x760 and back to 1038x503, two seconds apart, logged in the whole time. The
canvas followed every one:

```
container Applet 769x600  canvas 769x600
container Applet 869x700  canvas 869x700
container Applet 1169x760 canvas 1169x760
container Applet 1007x503 canvas 1007x503
```

10 `mode 2 -> ...` transitions, no exceptions, no GL errors, and the client kept
playing across all of them. So resizable SD does fill the window, which is what
`README_9LITE.md` claims at Graphics -> Resizable SD. HD resize is still
unverified (llvmpipe here, none of it meaningful on a real GPU).

I first reported that the canvas "stayed 1007x503" - that was me reading `tail -3`
of the canvas log and seeing only the last entry. The full sequence is above.

**Six stack traces per login.** The console printed
`java.lang.RuntimeException: Invalid GZIP header!` with a full trace from
`Js5Compression.uncompress`, three times, plus a `T3 - ...` checksum line each,
plus a bare `RuntimeException`.

Root cause: `Js5.unpackGroup` wraps the uncompress in `catch (RuntimeException ex)
{ ex.printStackTrace(); ... }`, substitutes a one-byte file and continues. It is a
**recoverable** condition - a cache group in a region the server has no usable data
for - being reported as if it were a crash. The `T3 - key,group,len,crc,crc,expected,checksum`
line is a cache-debugging aid.

Fixed in `Js5`:

* one line instead of a stack trace - `Js5: group 113 would not unpack (Invalid
  GZIP header!), using an empty file`;
* the `T3 - ...` checksum line now sits behind `-D9lite.debugJs5`, alongside the
  other debug flags in the README.

Measured, same login, before and after:

| | before | after |
| --- | --- | --- |
| `at rt4.*` stack frames | 6 traces | 0 |
| lines containing "exception" | 6 | 0 |
| `T3 - ` lines | 3 | 0 |
| `Js5: group N would not unpack` | 0 | 4 (groups 113, 619, 625, ...) |

Behaviour is unchanged: the scene still rebuilt (`Rebuild: zone 386,424 ...`) and
the player walked afterwards (`Pos: ... scene 82,86`).

**A wrong turn worth recording.** I first assumed the exception escaped
`LoginManager.rebuildMap` and added `try/catch` around its three unguarded
`fetchFile` calls. They changed nothing (6 traces -> 3 was coincidence, the run
order differs), so I checked the compiled bytecode: `javap` shows the reported
line inside `Exception table 99 121 124 Class java/lang/RuntimeException`, i.e.
already covered. The throw never reaches `rebuildMap` because `Js5` swallows and
prints it. All three guards are reverted; `LoginManager` is back to upstream.

Checks: `:client:compileJava` and `:shell:compileJava` exit 0; debug AppImage
built and run to a full login with movement; counts above read from the run's log.
Nothing here was checked on screen, and none of it is a GPU result.

## Step 182: the tab strip was never broken - the clicks were landing in the gaps

For several sessions a note in step 172 said clicking the side-panel tab strip
"opened nothing". Every attempt so far guessed at coordinates from screenshots and
looked for the result on screen, which cannot tell "the click missed" from "there
is no handler". This time the click path reports itself.

**New flag `-D9lite.debugClick=true`.** Two prints: `Protocol.processDefaultAction`
reports what the click resolved to (pointer, menu size, chosen entry's action,
`arg1`, `arg2`, op text) and `MiniMenu.sendComponentClickPacket` reports any
component click sent to the server as proto 132. The first version printed every
frame - 1,385 lines in ninety seconds - so it is gated on `Mouse.clickButton != 0`
and now logs real clicks only: three clicks produced three lines.

**Result.** With the window at 100,100 (so client pointer = screen - 100), three
clicks on the bottom-right icon strip:

```
Click: mouse 656,483 button 1 menuOpen false menuSize 2 last action=9 arg1=-1 arg2=48889899 op=Quest List
Click: mouse 702,483 button 1 menuOpen false menuSize 2 last action=9 arg1=-1 arg2=48889900 op=Inventory
Click: mouse 702,483 ... op=Clan Chat (screen 979, earlier run, arg2=48889907)
```

- The strip is **interface 746**: quest list is child 43, inventory child 44, clan
  chat child 51. Action 9, `arg1` -1.
- All three panels opened. Screenshots show the Clan Chat panel ("Talking in: Not
  in chat / Owner: None / Join Chat / Clan Setup"), the Quest panel ("Quest
  Points: 0", the free-quest list) and the Inventory panel with the account's
  eleven items. Each icon highlights when its panel is open.
- A click **between** two icons returns `menuSize 1 ... op=Cancel` - nothing
  hit-tested. That is what earlier sessions were doing: the icons are about 46 px
  apart in screen space and the earlier coordinates sat in the gaps, which is why
  "clicking a tab did nothing" looked like a client bug.

No client code changed to make this work - nothing was broken. The step-172 note is
superseded; it is left in place because it is the log, and this entry is the
correction.

**What this does not cover.** The strip was exercised in SD at 1038x503 only; the
tab icons in HD and at other window sizes are untested. The inventory tab's own
slot coordinates (where the pointer must be for item hover) are a separate thing
and unaffected.

Checks: `:client:compileJava` exit 0; debug AppImage built and run to a full
login; the three click lines above and three screenshots read from that run;
release AppImage rebuilt; `tools/selfcheck.sh` passes. README now documents the
flag, the interface id and the coordinate rule.

## Step 183: the "ground item labels over the tooltip" issue, looked at for real

The known issue said ground item price labels stack over the hover tooltip at the
top left. Reading the code could not confirm it, so this step drove it in game:
logged in, opened the backpack, right-clicked a Rune battleaxe, dropped it, and
hovered a slot that still held one. Four screenshots.

**What actually happens.**

1. Hovering an occupied slot draws the item tooltip **left of the backpack**, not
   in a corner: `Rune battleaxe / Value: 41,600 / High alch: 24,960 / GE: 24,960`
   at roughly x 828 (backpack origin 828,209), `liteDrawX - 6`.
2. A slot that is **empty** draws nothing - the plugin finds no item and returns.
   Hovering such a slot is what made this look dead in an earlier attempt.
3. The overlap at the top left is real but it is **not** ground items and not the
   tooltip: it is the client's own option text, drawn at the top left of the view
   (`Walk here / Rune battleaxe / 3 more options`, later `Fishing spot / Player /
   2 more options`), landing on the status bars (Hitpoints, Prayer, Run energy)
   that are drawn in the same corner. RuneLite has the same collision in the same
   corner, so nothing was changed. Moving the status bars is the fix if it ever
   matters.

**Ground item labels themselves: not reproduced.** `GroundItems` is not in the
default profile's enabled set. Setting `liteplugins.grounditems` to `true` by hand
in the test profile and dropping a battleaxe produced no label while standing on
the drop and none after walking away - two screenshots, no `ground` output in the
console either. The plugin is registered in `LitePluginManager`, so this is either
a startup that did not happen from a hand-edited config or a label that is not
painted. Unverified either way, and now written down as such instead of as a
corner-drawing bug.

**Also confirmed working while in there.** `-D9lite.debugInv` no longer reports a
dead probe: `Inv: hover 149:0 slot 0 origin 828,209 drawn 828,209 rect 828,209
32x32 MATCH at 847,213`, and `slot 1 ... rect 870,209 32x32 MATCH at 891,213`
show `mouseOverInventoryInterface` and `MiniMenu.inventoryHoverSlot` populated with
the slot rectangle containing the pointer - the two things step 172 said never
happened.

README known issues rewritten to match: the old ground-item entry is replaced by
the hover-text-over-status-bars entry, with the ground-label question marked
unverified.

Checks: no source changed this step. Client run to a full login in SD, four
screenshots read (`gi4`-`gi7`), inventory probe lines quoted above from that run's
console. Nothing on screen was checked on the real display.

## Step 184: ground item labels are collected but never drawn - narrowed to projection

Continuing the previous step's open question ("does GroundItems paint at all").
A `-D9lite.debugGround` probe on the plugin's lifecycle and collection answers it:

```
GroundItems: started
GroundItems: painter added
GroundItems: items=0 tiles=0
GroundItems: items=12 tiles=12
```

So the plugin starts, registers with `OverlayLayer`, `paint()` is called every
frame, and its collection fills - twelve ground items at the spawn point. Nothing
is drawn anyway: with that run live, dropping bones from the backpack
(`ITEM_INTERACT: id=526, Slot: 2, Opt: drop` in the chat) produced no label on the
tile in a screenshot taken two seconds later.

**Where it stops.** `GroundItemsOverlay.render` projects each item and `continue`s
when the projection returns null:

```java
final int[] textPoint = graphics.projectTile(item.getSceneX(), item.getSceneY(), height + OFFSET_Z);
if (textPoint == null) { continue; }
```

`OverlayGraphics.projectTile` -> `project` -> `rt4.LiteProjection.project`, which
begins:

```java
final int width = Camera.viewportWidth;
final int viewHeight = Camera.viewportHeight;
if (width <= 0 || viewHeight <= 0) { return null; }
```

and `OverlayGraphics.project` then rejects anything outside
`Camera.viewportX/Y/Width/Height`. So if the viewport fields are 0 for the frame
being painted, **every** tile-projected overlay is discarded: ground item labels,
tile highlights, tile indicators' world markers and respawn timers - while the
fixed-position overlays (status bars, FPS text, item tooltip) keep drawing, which
is exactly the pattern seen. `ScriptRunner` sets the four fields when the game
view is laid out (`ScriptRunner.java:233-236`), so the question is whether that
path runs before the shell paints in this window mode.

**Not verified.** Whether `Camera.viewportWidth` is actually 0 at paint time needs
one runtime number and the terminal tool dropped out of this session before it
could be taken. The next step is one run with a print of
`Camera.viewportX/Y/Width/Height` in the `-D9lite.debugGround` line: if the width
is 0, the fix is either to set the viewport for SD frames or to let `project()`
fall back to the canvas bounds when the viewport has not been set; if it is not 0,
the null comes from `ScriptRunner.projectToScreen` and the search moves there.

No behaviour changed this step. The probe lines are behind `-D9lite.debugGround`
and documented in the README. Client and server from this run were still up when
the session ended - they need stopping.

### Step 184, follow-up: viewport is fine, the twelve items are simply off-screen

The projection hypothesis above was wrong, and the probe now says so. With the
viewport printed alongside the item count and a projection of every collected
item:

```
GroundItems: items=12 tiles=12 viewport 0,0 1007x503 first 0 of 12 project, e.g. none
```

- `Camera.viewport*` is **0,0 1007x503** at paint time - the whole canvas, not
  zero. So `LiteProjection.project` is not bailing on an unset viewport.
- **0 of the 12** collected items project. The sampled one is `Beer`, plane 0,
  scene **49,91**, while the player stands at scene **84,83** - about 35 tiles
  away, outside the view. Rejecting it is correct. So "0 of 12" is consistent
  with all twelve being at the Grand Exchange behind the fence, and does **not**
  prove the projection is broken. That needs one item under the player.

**Could not get that item.** Three attempts to drop bones this session: one
registered (`ITEM_INTERACT ... Opt: drop`) but ran on a build without the probe;
the later attempts produced no `ITEM_INTERACT` line at all, i.e. the menu click
missed (the "Drop" row is at a different y for bones than for weapons). So
"do ground item labels draw?" is still open - narrowed, not answered.

**A real defect found on the way: intermittent crash at login.**

```
Error: rt4.SecondaryLinkedList.removeHead:63 rt4.SoftLruHashTable.put:37
  rt4.ObjTypeList.get:67 rt4.Equipment.init:16 rt4.client.mainLoad:1611 ...
  java.lang.NullPointerException
error_game_crash
```

Two runs in this session died this way at login, one logged in fine on the
immediately following run - so it is intermittent, not a fixture. A null inside
the LRU cache's linked list while the equipment interface initialises. That is
worth a step of its own; it is recorded here because it is what stopped the last
attempt.

No behaviour changed. `-D9lite.debugGround` is documented in the README and gates
every line above.

## Step 185: the login crash in the position logger, and a real walk stall to chase

The user reported that walking north or east still hits an invisible wall, and that
near it the character stops animating and appears on the next tile at walking
speed. That second detail is the useful one: it is not a refused path (which
moves nobody) but a correction, so this step went looking for it on the virtual
display with the extended scene.

**Fixed: `error_game_crash` about five seconds after the window opens.**
`GameShell.logPositions` is called from `mainInputLoop` unconditionally and read
`PlayerList.self.xFine` before any login, so the `Pos:` diagnostic added for the
north-walk report killed the client on the login screen:

```
Error: rt4.GameShell.logPositions:651 rt4.GameShell.mainInputLoop:672
  rt4.GameShell.run:786 java.base/java.lang.Thread.run | java.lang.NullPointerException
error_game_crash
```

It now returns early while there is no local player. Verified: the same build
reaches the login screen, logs in, and prints `Pos:` lines. This is the first
`Pos:` crash on record; it is not the intermittent `Equipment.init` NPE from
step 184, which is still open.

**What the extended scene actually does at login** (SD, 21 chunks, headless):

```
Rebuild: zone 385,425 origin 3000,3320 delta 3000,3320 scene 168 inset 32 player 85,83
Scene: 168 x 168 tiles (21 chunks), server area inset by 32 tiles, culling radius 25
Scene: 168 x 168 tiles, 16 of 16 map regions loaded, terrain 84 tiles ahead
Pos: player world 3085,3403 scene 85,83 origin 3000,3320 size 168 inset 32 ...
```

So the player is seated at scene 85 of 168, i.e. **centred**, with 84 tiles of
terrain ahead in every direction. The step-154 theory that the player sits 19
tiles from the north-east edge, with a wall at scene 103, does not hold at login
on this build: 103 is mid-scene here.

**Walking tests.** From the cow field (3253,3292) thirty `w` presses moved the
player to scene 97,61 through a scene rebuild (`zone 406,411 ... delta 168,-112`)
and on to 3265,3269; from the desert (3300,3150) a far ground click engaged
`FarWalk: target 3091,3033 (209 tiles)`. Stalls that did happen were real
collision, not a fake boundary:

* north of 3105,3405 the next eight tiles read `200000`, which `CollisionMap.flagTile`
  sets on tiles with no floor - that is the river, not a scene edge ("terrain 84
  tiles ahead" in the same log);
* near the cow field the flags were `18 8 8 c 100 80 80 80 80`, i.e. fence and wall
  bits, and the player routed around them on the next click.

**The stall worth chasing.** After the far click the player stopped on 3295,3155
and stayed there for six `Pos:` samples (about thirty seconds) while `FarWalk`
went on issuing legs:

```
FarWalk: target 3091,3013 (207 tiles)
FarWalk: leg 16 of 207 tiles -> 66,76
Walk: player world 3298,3150 -> target world 3295,3155 scene 79,91
Pos: player world 3295,3155 scene 79,91 ... (unchanged for six samples)
```

`FarWalk.onTick` only issues a new leg when `movementQueueX/Y[0]` has stopped
changing, so during that window the queue was advancing while `xFine` was not -
the player was "walking" without moving, which is the shape of the user's report.
A fresh key press moved him immediately (`3295,3155` -> `3296,3151`), so it is not
a dead connection or a disabled input path.

**Not yet done:** a per-tick probe of `movementQueue[0]`, the queue length,
`xFine` and any inbound position update, to see whether the client is consuming
its own queue without moving the model or the server is overwriting it. That is
the next instrument, and it is the only way to tell those two apart.

No walk logic was changed this step. Checks: `:client:compileJava` and
`:shell:compileJava` clean, release AppImage rebuilt (19:35), client and server
stopped, `client/config.json` at 192.168.0.16, no `hs_err_pid*` in `client/`,
nothing committed.

## Step 186: the invisible wall north and east was the client's own 104-tile clamp

The user's report finally had a location-independent shape to it: "moving north
or moving east lets you run into an invisible wall ... when the GPU plugin is
enabled there is literally no way to get to the next chunk". The extended scene
is the only thing the GPU plugin changes about walking, so this step put a
per-tick trace on the walk and walked into it.

**The wall is `NpcList.processEntity`.** It clamped the local player to
`xFine/yFine >= 11776` (92 tiles), and every other entity to `13184` (103
tiles). Those numbers are the original 104-tile scene written out by hand. On a
21-chunk scene the login tile is scene 85, so the player hits the 92-tile bound
**seven tiles north or east** of where he logs in, and the clamp clears the walk
queue and sets `seqId = -1` on every tick - no movement, no animation, and every
new key press is cancelled again. Reproduced on the virtual display at
3296,3151 (scene 80,87 of 168, inset 32), walking east:

```
WalkClamp: self fine 11968,7744 queue 93,60 size 168 inset 32   (735 times)
```

Walking west or south had 70+ tiles of room, which is why only north and east
were reported. The same bound froze other entities in the outer ring:

```
WalkClamp: edge entity other fine 13248,9920 queue 103,77      (every tick)
```

**Fixed: both bounds now follow the scene.** The generic check is
`(SceneGraph.SIZE - 1) * 128`, the last tile of whatever scene is built; the self
check keeps its original 40 tiles of room around the centre of the server's
13 x 13 chunk area, `(TILE_OFFSET + 12) * 128 .. (TILE_OFFSET + 92) * 128`, which
is what the numbers meant before an inset existed. A vanilla 104-tile scene gives
exactly 128..13184 and 1536..11776, so nothing changes for it.

**Verified on the virtual display, same build settings (21 chunks, inset 32).**
After the fix the same character, from the same area, walked east from scene 83
through the old wall without a single clamp - `WalkClamp` count 0 - and the walk
animation stayed on (`seq 819`) the whole way:

```
WalkTick: body 3307,3155 fine 11712,11730 queue 92,92 len 2 seq 819
WalkTick: body 3309,3156 fine 11940,11840 queue 93,92 len 1 seq 819
Pos: player world 3327,3160 scene 111,96 ...
Rebuild: zone 416,395 origin 3248,3080 delta 32,16 scene 168 inset 32 player 80,80
```

The server rebuilt the scene at scene 111 of 168, well inside the new 124-tile
limit, and the player carried on from the new origin. Two `WalkServer` position
updates in the session: the login placement and the rebuild.

**New diagnostics, all behind `-D9lite.debugWalk`:**
`WalkProbe` prints `WalkTick:` once a tick while anything changes (body tile,
`xFine/yFine`, `movementQueue[0]`, queue length, animation, correction count) and
every tenth tick when nothing does, and `WalkServer:` for each inbound self
teleport - the pair that separates "client walked its own queue" from "server put
him back". `WalkClamp:` reports both clamps with the bounds that fired.

Checks: `:client:compileJava` and `:shell:compileJava` clean, release AppImage
rebuilt, client and server stopped, `client/config.json` still points at
192.168.0.16, nothing committed.

## Step 187: the GPU panel's "Reset to defaults", with mid-range defaults

The GPU panel could be changed one option at a time but never put back. It now
has a full-width **Reset to defaults** button under its title, and its defaults
are the ones a mid-range PC wants rather than the old per-option minimums.

**The button is opt-in.** `net.runelite.client.config.ResettableConfig` is a
marker interface; `LiteConfigPanel` shows the button only when the config being
rendered implements it, so the Configuration panel and every other plugin panel
are unchanged. `GraphicsConfig` implements it. Pressing it unsets every key of
the `graphics` group - which leaves the interface's own default methods in charge
and leaves the file clean, the same state as a fresh install - and then rebuilds
the panel's rows so the controls show the defaults immediately. Each unset posts
`ConfigChanged`, so the plugin re-applies the settings as it does for any other
change.

**Mid-range defaults.** Chosen for a modern discrete card or a recent integrated
GPU (roughly GTX 1650 / RX 6400 class and up):

| Option | Was | Now |
|---|---|---|
| Anti-aliasing | MSAA x4 | MSAA x4 |
| Anisotropic filtering | Disabled | **x4** |
| FPS limit | 0 (monitor) | 0 (monitor) |
| VSync | off | off |
| Resizable SD | off | off |
| Draw distance | 74 | **96** (the 17-chunk corner) |
| Scene size (chunks) | 13 | **17** (136 x 136 tiles) |
| Extended draw distance | on | on |
| Remove fog | on | on |
| Walk to far tiles | on | on |
| Show GPU stats | off | off |
| Stats corner | Top right | Top right |

**Verified headlessly, panel only.** The full client was also started against the
local server, but on this virtual display it died in native JOGL code (`SIGSEGV
at pc=0`) while switching the canvas to HD - the same llvmpipe fault that took
`resizableSd=true` out of the test profile before, unrelated to this change - so
the panel was exercised directly instead: a throwaway harness built
`LiteConfigPanel(configManager, GraphicsConfig.class, "GPU", false)` on the
virtual display with six non-default values stored, and clicked the button.

```
gpu panel reset button: present
configuration panel reset button: absent (correct)
before: msaa=MSAA x8 aniso=Disabled draw=120 scene=21 fps=144 stats=true
Config: graphics reset to its defaults
stored keys after reset: msaaSamples=null anisotropicFiltering=null drawDistance=null
  sceneChunks=null fpsLimit=null showStats=null
after: msaa=MSAA x4 aniso=x4 draw=96 scene=17 fps=0 stats=false ...
button still there after rebuild: true
```

The before/after renders at 225 px wide were inspected: "GPU" title, the dark
full-width button under it, and after the click the panel comes back as MSAA x4,
x4, FPS 0, scene 17, stats off. One display detail: in the harness the draw
distance spinner read 74 after the reset because `GlobalConfig.SCENE_CHUNKS` is
still the vanilla 13 there (nothing ran the plugin), and the spinner range follows
the scene in use; the stored default is 96 and shows once a 17-chunk scene is up.

**A generator trap, recorded so it is not repeated:** `tools/gen_settings.py`
matches `default X y() { return VALUE; }` with one regex, so a comment inside a
default method's body hides that option from `docs/SETTINGS.md`. Two rows
(anisotropic filtering, scene size) vanished from the regenerated file that way
and came back once the comments moved to the class javadoc. `--check` cannot
catch it on its own, since it compares against the same broken parse; the count
line at the bottom (213 settings in 40 groups) is what showed it.

Checks: `:client:compileJava` and `:shell:compileJava` clean,
`python3 tools/gen_settings.py --check` current (213 settings), release AppImage
rebuilt, `tools/selfcheck.sh` all checks pass, client and server stopped, nothing
committed.

## Step 188: the login crash, the monitor rate, and the ground item labels answered

Three of the four items left open after step 187 were headless work; this is all of
them. The fourth, the HD visual pass, needs the real display and is untouched.

**The intermittent login crash is guarded, not explained.** Step 184 caught
`NullPointerException` at `rt4.SecondaryLinkedList.removeHead:63` ->
`SoftLruHashTable.put:37` -> `ObjTypeList.get:67` -> `Equipment.init:16` ->
`client.mainLoad:1611`, twice in one session and not in the next run. Line 63 is
`node.unlinkSecondary()`, so the sentinel's `secondaryNext` was null: the queue had
lost its own links. Five plain client starts did **not** reproduce it, because they
only reach the login screen - `mainLoad` runs after a login, so each start ends
before `Equipment.init` is reached. What is in the tree now:

* `SecondaryLinkedList.reset()` makes the sentinel point at itself again, and
  `removeHead`, `head`, `next` and `clear` treat a null link as "damaged, rebuild
  empty" instead of calling a method on null. `removeHead` says so once:
  `Cache: LRU queue lost its links, rebuilding it`.
* `SoftLruHashTable.put` drops the cache when `available == 0` but the queue has
  nothing to evict (`Cache: LRU queue empty with no free slot, rebuilding
  (capacity N)`), and `LruHashTable.put` does the same, including its vestigial
  sentinel re-eviction branch, which now cannot dereference null either. A cache
  may always be thrown away, so this costs a reload and not correctness.
* `SoftLruHashTable`'s entry points are `synchronized`. The shell's Swing panels
  (`ShopPanel`, `DropsPanel`, `ItemStatsPlugin`, `GroundItemsPlugin`, `ItemPrices`)
  read object types from the event thread while the game thread fills the same
  cache during login; two unsynchronised `put`/`remove` pairs walking one linked
  queue is the only mechanism that produces exactly this null link, and the trace
  was intermittent, which fits a race. This is a hypothesis: it is not proven by a
  reproduction, only made impossible to crash on and logged if it happens.

Proven in a harness (`SoftLruHashTable(2)` filled, sentinel's next link nulled by
reflection - the crash's state exactly): `put` does not throw, the new entry is
readable, the old ones are gone, the cache refills and keeps working, and
`reset`/`clear` on a damaged list leave a usable list. Then three real logins on the
rebuilt AppImage (world 3329,3160, scene 168) with no crash and nothing unusual in
the log - the cache is exercised end to end at every login.

**Monitor refresh on Wayland.** `new rt4.MonitorRate()`: AWT's display mode answers
60 Hz for every XWayland screen, so the default `FPS limit 0` capped a 144 Hz panel
at 60. On Wayland the rate now comes from `xrandr --current` (the mode marked `*` on
a connected output, rounded), cached after the first successful read, with AWT
everywhere else and 60 Hz only when neither answers. The start-up line names the
source: `FPS: 144 fps target, monitor 144 Hz (xrandr), vsync off`. The parser was
checked against this machine's real output (`1920x1080 143.88*+` -> 144) and five
fixtures (Xvfb with no mode, preferred vs current, interlaced, a disconnected
output, empty output). Under Xvfb the source is `awt`/60 as before, so the live
`xrandr` path has not been exercised by a client run yet - that needs HD on the real
display.

**Ground item labels: yes, they draw.** Step 184 could not answer this because it
could not get an item under the player. The probe now prints the first item's tile
as well, so the player can be put on it: `::tele 3274 3162` onto the `Leather boots`
at scene 58,74 gave `2 of 3 project` and two screenshots 3 s apart showing
`Leather boots (GE: 4 gp) (HA: 4 gp)` and, for a stack further out,
`Bucket (GE: 1 gp) (HA: 1 gp)` in white with the game font's shadow. The earlier
`0 of 12 project` was correct: all twelve were the Grand Exchange pile, out of view.
A label debug line (at most once a second, behind `-D9lite.debugGround`) now reports
each drawn label with its projected point, colour and width.

**Cleanup.** `shell/src/main/java/net/runelite/client/config/ConfigData.java`, the
vendored Java-Properties loader with no callers, is deleted; the config is JSON and
nothing referenced the class.

Checks: `:client:compileJava` and `:shell:compileJava` clean, the release AppImage
rebuilt, `python3 tools/gen_settings.py --check` current (no config items changed),
`tools/selfcheck.sh` passing, client and server stopped, nothing committed.

## Step 189: first HD run on the real GPU with today's build - the monitor rate is fixed, HD start is not

The user explicitly authorised one run on the real display (the headless rule in
AGENTS.md otherwise forbids it), so this step is the first since 2026-11-29 that
touches the RTX 4090. Sound still went to the null device. The client ran from
`/tmp` with its own copy of `client/config.json` pointing at the local test world,
so neither `client/config.json` nor the user's profile was touched; both were
removed afterwards.

**What the run proves (2026-12-03, RTX 4090, NVIDIA 620.73.04):**

* `FPS: 144 fps target, monitor 144 Hz (xrandr), vsync off` - the `MonitorRate`
  fix works on the real panel. AWT's 60 Hz is gone; the default `FPS limit 0`
  now means 144.
* `GPU: scene 17 chunks (136 tiles), draw distance 96 of 97, extended scene true,
  fog off, MSAA 4x, anisotropy 4x, vsync off, fps 0` - the new mid-range defaults
  are what start up, and the scene request is clamped to the 104-tile scene the
  server sends, as documented.
* HD first context: `MSAA: driver offers 2,4,8 samples`, `GPU: NVIDIA GeForce RTX
  4090/PCIe/SSE2 ..., GL 4.6.0 NVIDIA 620.73.04, driver max MSAA 32x`,
  `Anisotropy: requested 4x, using 4x (driver max 16x)`,
  `MSAA: requested 4x, using 4x`. So the plugin's request-then-clamp path grants
  what it asks for on this driver.

**New defect: HD does not stay on.** One click on the login screen's HD button
gives `Canvas: mode 0 -> 2` and the 4x context above, then immediately a *second*
run of the HD start: `Canvas: mode 2 -> 2, ... SD` with
`MSAA: requested 0x, using 0x`, and the client shows "The change of detail mode
has been cancelled. Perhaps different settings on the Graphics Options menu would
work better for you?" - it ends in SD. Neither step reproduces under Xvfb (there
HD dies earlier, in the JOGL/GLX crash), so this is a real-GPU-only path.

Two leads, both read from the source, neither fixed yet:

* `ScriptRunner.java:5228` writes `GlobalConfig.MSAA_SAMPLES = int1 == 0 ? 0 :
  int1 == 1 ? 2 : 4` from the client's own Graphics Options **Anti-aliasing**
  dropdown, which on this machine reads `None`. The interface scripts re-run on a
  mode change, so they overwrite the plugin's 4x with 0 - which is exactly the
  `requested 0x` on the second context. The plugin and the client are two owners
  of one setting with no precedence, which is the same class of trap as the
  `Preferences.decode` overwrite in step 149.
* The second `mode 2 -> 2` start is `DisplayMode.java:141`, the fullscreen-failure
  path (`setWindowMode(true, Preferences.windowMode == 3 ? 2 : ..., true, ...)`).
  Following the log, the HD start reports success and something in the
  login-screen script then asks for the mode again and the script's check fails.

Also answered, from the client's own Graphics Options screen (a screenshot of it
is the evidence): **HD "small" is not a bug**. It is a display mode the game
offers - `SD | HD (small) | HD | HD (fullscreen)` - with its own size dropdown
reading `800 x 600`, next to the 9Lite-logo HD buttons. The old report entry
treated it as a defect because only the login screen's two buttons had been seen.

Checks: nothing in the source changed this step, so no rebuild and no new checks;
client and server stopped, `/tmp/9lite-gpu*` run directories removed, no
`hs_err_pid*` or core anywhere, `client/config.json` still `192.168.0.16`,
nothing committed. Next: fix the MSAA ownership clash and the double HD start,
then re-run this same HD start on the GPU to confirm.

## Step 190: HD start applied twice - the settings screen was overwriting the plugin's MSAA

Step 189 left one defect: clicking HD on the login screen gave the 4x context and
then a second HD start with `MSAA: requested 0x`, after which the game reported
that the detail mode change had been cancelled and sat in SD. Both halves are now
explained from the code and fixed; the GPU run that would confirm the fix has not
been made yet.

**Why the mode was applied twice.** `DisplayMode.setWindowMode` treats *any* canvas
replace made while a mode is already running as an HD restart, not a resize:

```
useHD = currentMode > 0 != newMode > 0;                 // false for 2 -> 2
if (replaceCanvas && newMode > 0 && !resizableSD) useHD = true;   // ... true again
if (useHD) GlRenderer.quit();
...
GlRenderer.init(GameShell.canvas, GlobalConfig.MSAA_SAMPLES);
```

So the second `Canvas: mode 2 -> 2` means something set `GameShell.replaceCanvas`
while HD was live, and the context was rebuilt from whatever `MSAA_SAMPLES` held at
that instant. Only three places ever set that flag: `GameShell.componentShown`
(guarded by `!GlRenderer.enabled`), the `::replacecanvas` cheat, and CS2 opcode
6016 - the graphics screen's anti-aliasing setter. And only four places ever write
`MSAA_SAMPLES`: the `GlobalConfig` default (4), `client.mainInit` from
`config.json`, `GraphicsPlugin.startUp` from its own config, and opcode 6016. A
value of 0 out of a 4x session can only have come from 6016, so the settings screen
both zeroed the samples and asked for the replace: one opcode, both symptoms,
`quit()` and a fresh context at 0x.

**Where its 0 came from.** `Preferences.antiAliasingMode`, which the screen shows.
`client.mainInit` seeds it from the config (4x -> mode 2), but `client.mainLoad`
state 150 then does `if (Preferences.safeMode) { Preferences.windowMode = 0;
Preferences.antiAliasingMode = 0; ... }` and re-arms `Preferences.safeMode = true`
on **every** start - safe mode is only cleared once the login screen has drawn. So
the seed was wiped on every run after the first and the screen always read
`None`, while the plugin had 4x. The anti-aliasing row is HD-only (a screenshot of
the SD panel shows it reading `High Detail only` and disabled), so the stale value
was only pushed when the panel rebuilt after the switch to HD - immediately after
the first, correct context.

**The fix - one owner.** `GlobalConfig.MSAA_PLUGIN_OWNED` is set by
`GraphicsPlugin.startUp` when it applies the anti-aliasing setting and cleared in
its `shutDown`. While it is set, opcode 6016 mirrors the plugin's value into
`Preferences.antiAliasingMode` (so the screen shows what is in use instead of
`None`) and never writes `MSAA_SAMPLES` or `replaceCanvas`; a request that differs
is logged once with the two counts. With the plugin off, 6016 still sets the count
but now only restarts the context when the count actually changes - it used to
restart for a repeated value, which is a re-creation of the HD context for nothing.
The safe-mode block no longer zeroes the anti-aliasing preference, and the plugin
seeds that preference from the value that wins rather than from `config.json`.

**Checks.** `:client:compileJava :shell:compileJava` clean; AppImage rebuilt;
headless run to the login screen logs `Config: MSAA samples = 4`,
`GPU: scene 17 chunks ... MSAA 4x ...` and one `Canvas: mode 0 -> 0` - no second
start. Opening the Graphics Options screen headless (screenshot) shows the
anti-aliasing row present but disabled in SD (`High Detail only`), and no 6016 push
appears in the log, which is why the stale value could only ever reach the client
after the switch to HD. Entering HD headless still dies in JOGL/GLX on llvmpipe
(`Canvas: mode 0 -> 2` and then a native crash in the JVM log), the documented
limitation, so that rebuild is not reproducible without a GPU; no `hs_err_pid*` or
core was left in the tree.

**Unverified:** whether HD now stays on. That needs the same one-click HD start on
the 4090 and the log should show a single `Canvas: mode 0 -> 2` with
`MSAA: requested 4x, using 4x`, no second `mode 2 -> 2`, and no cancel scroll.
Nothing was committed.

## Step 191: Extended scene - missing far scenery, a vanishing band of walls, far clicks, chunk lag

**What the user reported.** In HD, buildings and scenery are missing - "far in the
distance is where I only see the floor"; walls of Falador vanish and come back in a
one-tile-wide north-to-south band, worse while birds fly over; a click beyond the
server's reach walks somewhere other than the clicked tile; and entering a new chunk
costs a lot of lag.

**The XTEA keys were never shipped.** `client/xteas.json` existed but
`tools/build-appimage.sh` installed only `config.json`, `tools/appimage/9lite` copied
only `config.json` into the data directory, and `RegionKeys.load()` opened a bare
`"xteas.json"` relative to a working directory that never had one. A release build
therefore read every loc group of a region outside the server's block with a zero
key, which the cache treats as "not encrypted": unpack fails, `readLocs` gets a
one-byte buffer, and the region draws its terrain (unencrypted) with nothing on it.
Fixed in three places: the file is installed next to `config.json`; the launcher
copies it into the data directory when missing and exports
`NINE_LITE_HOME=$APPDIR/usr/share/9lite`; `RegionKeys` now searches the working
directory, `$NINE_LITE_HOME`, `client/` and `../client/`, logs the path it used, and
says plainly when it finds none.

**What the cache actually needed (measured, not assumed).** Two new log lines
(`-D9lite.debugRebuild` for the timings) show the whole picture per scene build:

```
Scene: keys for 9 regions - 9 from the server, 0 from xteas.json, 0 missing
Scene: 9 loc files read, 0 failed to unpack
Scene: 136 x 136 tiles (17 chunks), server area inset by 16 tiles, culling radius 25
Scene: 13,849 locs placed in a 136 x 136 scene
```

An A/B run with `xteas.json` deleted from both the payload and the data directory
produced the **same 13,849 locs**: at that location the 3 x 3 region block the scene
asks for is entirely inside what the server streams, so the server's own keys cover
it and the file is not consulted. Two consequences, both recorded here rather than
assumed away: the packaging gap was real and is now fixed, and it is **not**
established as the cause of the far-floor-only report - in SD the extended scene
places its scenery, so that report needs one HD run to reproduce. What is ruled out
is the silent path: a region whose loc file does not unpack now says so
(`failed to unpack`) instead of looking like an empty region.

**A per-frame overflow in the occluder arrays.** `SceneGraph.occluders` and
`activeOccluders` were fixed at 500 entries, sized for the vanilla 104 x 104 scene.
`Occluder.add` appends to the first with no bounds check (scene build) and
`buildActiveOccluders` appends to the second with no bounds check **once per frame,
inside the visibility pass**. An extended scene has more walls, and every level adds
to the same count, so both can overflow; an exception thrown from
`buildActiveOccluders` leaves that frame half-culled, which is what a one-tile band
of walls disappearing and coming back looks like. Both arrays now grow instead of
running off the end, and the occluder height sampling is left as it was (the slab is
one tile's height by design, as in the vanilla client). `SceneGraph.clear()` also
zeroed `occluderCount` *above* the loop that nulls the entries, so the loop never ran
and the previous scene's occluders stayed reachable; the order is fixed.

**Far clicks.** `FarWalk.onTick` cancelled at `remainingTiles() <= 1`, so a far click
always finished one tile short of the tile that was clicked. It now walks that last
tile. The coordinate maths (scene to world through `Camera.originX/Y`, exact final
leg) is unchanged and was verified line by line.

**Rebuild cost, measured.** `Rebuild: terrain and locs +216..288 ms`,
`geometry +60..90 ms`, `shadows +1 ms`, `ground items +3 ms`: about 280-380 ms per
chunk crossing in SD, with the fetch and decrypt before the first mark. Nothing was
optimised this step - the numbers had to exist first. The two `System.gc()` calls are
inside that measured window and are not the dominant cost, and the
`spawnGroundObject` sweep over the whole scene is 3 ms (18,496 no-op calls).

**Checks.** `:client:compileJava :shell:compileJava` clean; AppImage rebuilt twice;
headless SD run from an extracted AppImage to the world (login screen at 631,337,
form `Log In` at 630,534, against the local server) logging the four `Scene:` lines
and the `Rebuild:` timings above; a second run with the key file removed from both
places for the A/B. HD still dies in JOGL/GLX under llvmpipe (`Canvas: mode 0 -> 2`
then a native SIGSEGV), so **nothing about the HD picture is verified**: not the far
scenery, not the band, not whether the chunk stall is larger than the 380 ms measured
here (the tile upload is GPU work and cannot be timed headless).

**Unverified, and what to look at on the card.** Start HD and walk a chunk: does the
far scene carry houses and trees, does the wall band still sweep every ~15 s, do far
clicks land exactly, and is the crossing still slow (compare against `Rebuild:`
lines with `-D9lite.debugRebuild=true`, which print only when that flag is set).
Session end: client and server stopped, no `hs_err_pid*` or `core.*`,
`client/config.json` untouched, `gen_settings.py --check` current, nothing committed.

## Step 192: Real-GPU run - HD starts and renders; the "cancelled" scroll is the display confirmation

The owner authorised a run on their own display, GPU and audio device (the first run
in this project with the real renderer and not llvmpipe). Client launched from a
throwaway data directory with the owner's settings copied and `ip_address`
`127.0.0.1`; `~/.9lite`, `client/config.json` and the user's profile were not touched.

**HD works.** One click on the login screen's HD button gives

```
Canvas: mode 0 -> 2, canvas 2529x1366, raster 1024x768, SD
MSAA: driver offers 2,4,8 samples
GPU: NVIDIA GeForce RTX 4090/PCIe/SSE2 (NVIDIA Corporation), GL 4.6.0 NVIDIA 620.73.04, driver max MSAA 32x
Anisotropy: requested 4x, using 4x (driver max 16x)
MSAA: requested 4x, using 4x
FPS: 144 fps target, monitor 144 Hz (xrandr), vsync off
```

and the login backdrop renders with its models, shadows and water. So "the GPU plugin
fails to load buildings" is not a rendering failure in the plugin path itself: the
scene draws.

**What the "change of detail mode has been cancelled" scroll really is.** Magnifying
it shows the client's own display-change confirmation:

```
Your display has been changed. Do you want to keep this setting?
        Yes                 No
        Reverting in 15 seconds...
```

If `Yes` is not clicked inside 15 seconds the client reverts to SD and then shows the
"cancelled" scroll, which is re-shown by the login screen's script - a modal that
covers the login buttons. Two things follow. It is **not** the anti-aliasing
ownership mismatch step 190 suspected: with the plugin's AA set to 0 the revert still
happened, and with it at 4x the modal appeared with no revert at all. And a test that
switches to HD by synthetic click cannot get past it: the `Yes` hitbox did not take
the click in five attempts at the coordinates the scroll occupies, so no HD gameplay
was reached this run and **the far-scenery, wall-band and far-click reports are still
unobserved in HD**.

Tried and reverted in this step: mirroring the settings screen's pushed value into
`Preferences.antiAliasingMode` (so its read-back matches). It made no difference to
the scroll, which is the confirmation above, so opcode 6016 keeps step 190's
behaviour - the screen shows the count the plugin is using.

Kept, unverified: `DisplayMode.setWindowMode` now stores `Preferences.windowMode`
alongside the mode it applies, in both directions. The confirmation compares the
saved mode with the one in effect, and an HD start that did not come from that
screen's own setter left the saved value at 0 (SD) - a plausible reason for the
scroll being re-shown. One launch will say whether it stops.

Also added, behind `-D9lite.debugGraphics`: a stack trace when a switch asks for mode
0 while HD is live, which is what named the revert caller if one appears.

**Checks.** `:client:compileJava :shell:compileJava` clean; AppImage rebuilt after the
revert; client and server stopped; no `hs_err_pid*` or `core.*` in the tree;
`gen_settings.py --check` current; the run's `9lite-config.json` was a copy, so the
owner's settings and `~/.9lite` are unchanged. Nothing committed.
