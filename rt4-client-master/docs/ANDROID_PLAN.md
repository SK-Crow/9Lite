# 9Lite Android plan

Status: **Android Phase 2 partial** (2026-12-21, emulator only). Phase 1 is done (SD client in a
SurfaceView, 60.0 fps measured on an API 34 x86_64 emulator; screenshots
`android_phase1_login.png`, `android_phase1_creation.png`, `android_phase1_tutorial.png`).
Phase 2 has the touch gesture state machine (tap, long-press menu with slide-select, camera drag,
interface drag blocking, pinch code), the soft keyboard for login and chat (IME insets resize the
view), and opt-in tap-to-drop; these are verified on the emulator (`android_phase2_login_keyboard.png`,
`android_phase2_chat_keyboard.png`, `android_phase2_longpress_menu.png`,
`android_phase2_tap_to_drop_before/after.png`). A first-launch form asks for the server address
and port before the client starts and saves them to `config.json`
(`android_first_launch_server.png`, `android_first_launch_server_keyboard.png`); the form does not
show again after it is saved. Phase 2b adds the in-game hotkeys HUD, the Mobile settings panel,
red tap-to-drop highlight and single-tap mode (`android_phase2_hud_hotkeys.png`,
`android_phase2_mobile_settings.png`, `android_phase2_drop_highlight.png`,
`android_phase2_single_tap_menu.png`). Pinch zoom runtime, two-finger drag, JVM unit tests and a
hotkey-assignment UI are not done yet. Nothing in this file is verified on a real phone.
The server (`2009scape-master/`) is never modified. The desktop client, its Gradle build and its
tests stay as they are.

## 1. Goal

Ship a 9Lite Android app that:

* runs the RT4 client against a 2009scape server (same protocol, same cache, no server changes);
* feels like the **stock Old School RuneScape mobile client**: full-screen landscape view,
  touch camera, long-press menus, side stones, hotkeys, popout panel, collapsible chat,
  on-screen keyboard, tap-to-drop, single-tap mode, and the mobile display and controls settings;
* carries the 9Lite plugin set wherever a touch screen can use it;
* is called **2009Lite**, uses original icons and artwork, and makes no contact with RuneLite
  servers or any other third party.

Non-goals for v1: iOS, the Play Store (the 2009scape cache and game art are Jagex-derived, so the
app is sideloaded), the desktop Java plugin loader (`plugin-playground`, KondoKit), and the
desktop bot code (`BotBrain`, `BotStatus`, external `llama-server`).

## 2. What the code looks like today (read from source)

| Fact | Number / detail |
|---|---|
| Desktop client | 427 Java files, about 129,600 lines (`client/src/main/java`) |
| Client files using AWT | 31 files (`FrameBuffer`, `GameCanvas`, `GameShell`, `Mouse`, `Keyboard`, `Fonts`, `JagString`, `InterfaceList`, `DisplayMode`, `OffscreenCanvas`, audio, `API`, ...) |
| Client files using JOGL / OpenGL | 27 files (`GlRenderer` 1,136 lines, `GlModel` 3,607, `SceneGraph` 6,037, `GlTile`, `GlFont`, material renderers, ...) |
| SD renderer | software rasteriser writes ARGB pixels into `FrameBuffer.pixels` (`int[]`); `BufferedImageFrameBuffer` wraps that array in a `BufferedImage` |
| HD renderer | JOGL 2.4.0, legacy GL2: `glBegin/glEnd` (only in `GlFont`, `GlIndexedSprite`, `GlRaster`, `GlSprite`), display lists, `glTexEnv`, `glMatrixMode` stack, `glLight*`, VBOs (`GlVertexBufferObject`); ARB assembly only in `LiquidMaterialRenderer` |
| Audio | `javax.sound.sampled.SourceDataLine` (`JavaAudioChannel`, `SignLinkAudioChannel`, `AudioThread`) |
| Network | plain `java.net.Socket` (`SignLink.openSocket` -> `BufferedSocket`): game port 43594, JS5/world-list 43595 |
| Cache | 2009scape cache is about 89 MB, read through `SignLink.getFile()` from local cache dirs (`cache`, `.runite_rs`, `.jagex_cache_32`, ...); `client/xteas.json` (112 KB) holds region keys; JS5 serves cache data from the server |
| Shell | 710 files. `LiteUI` 5,855 lines; Swing UI (`ClientUI`, `LiteConfigPanel` 824, `LitePluginListPanel`, FlatLaf, JNA); config/eventbus are plain Java (`ConfigManager` 320, `EventBus` 231) |
| Plugins | 82 plugin folders, 70 registered in `LitePluginManager` (the 11 boss/minigame trackers are children of Bossing/Minigames), about 56,300 lines; plugin base classes are free of Swing |
| Plugin settings | generated from `@ConfigItem` / `@ConfigGroup` annotations by `LiteConfigPanel`; 449 settings in `docs/SETTINGS.md` |
| Plugin drawing | `OverlayLayer` (342 lines) + `OverlayGraphics` (422 lines) -> `rt4.LiteOverlay` -> SD raster or GL raster. `LiteNotifier` (144 lines) draws in-game notices through the same overlay layer |
| Swing in plugins | 23 plugin folders contain a Swing `PluginPanel` subclass; `java.awt.Color` is imported 100 times across plugins |
| Android toolchain on this machine | `ANDROID_HOME=/home/nicholas/Android/Sdk`: platforms `android-34` and `android-37.0`, build-tools `34.0.0` and `36.0.0`, platform-tools (`adb`). No emulator package, no NDK, no device attached |

### Why the desktop build cannot be re-used as-is

1. **No AWT or Swing on Android.** `java.awt` classes do not exist in the Android runtime, and an
   app cannot ship its own `java.*` classes. `java.applet.Applet`, `javax.sound`, `javax.imageio`
   and `javax.swing` are also absent.
2. **No JOGL.** Android has no desktop OpenGL: no fixed-function pipeline, no display lists, no ARB
   assembly programs, only OpenGL ES 2/3 with shaders and VBOs. JOGL's Android natives in `lib/` do
   not give the client a GL2 context, so HD needs a new GLES backend.
3. **Different UI stack.** The RuneLite shell is Swing + FlatLaf + JNA. The Android UI must be
   native views anyway, and the target look is OSRS mobile, not desktop RuneLite.
4. **Different lifecycle.** Activities can be paused, backgrounded or killed; the client expects a
   permanent process with a top-level window.

## 3. Architecture

```
android/                        new, independent Gradle build (AGP 8.7.3, Gradle 8.9, JDK 17)
  app/                          Android application module (Java now; Kotlin may be added for the UI)
    src/main/java/...           Native UI: mobile shell, touch input, settings screens, panels
    src/main/assets/xteas.json  copied from client/xteas.json (Phase 1)
  core/                         Java library: compiles the shared client tree copied minus the
                                desktop-only files, plus Android replacements in src/platform/java
                                (same package and class names; the old :core-platform module was
                                merged into :core in Phase 1 because Gradle excludes apply to all
                                source dirs of a source set)
```

The Android build is a **separate Gradle project** under `android/`. The desktop build stays on
Gradle 7.4.2 + JDK 11 (client Java 8 target, shell Java 11, Kotlin 1.4.10); AGP 8 needs Gradle 8 and
JDK 17. Keeping them apart avoids breaking the desktop toolchain.

`android/core` does **not** fork client code. Its `build.gradle` runs a Gradle `Sync` task that
copies `client/src/main/java/rt4/**` into `build/generated/shared-client` minus the files that have
an Android replacement, then compiles that copy together with `src/platform/java` (the Android
replacements) and the deob annotations:

* `client/src/main/java` minus the 31 AWT/GL/sound files (and minus the `Gl*.java` files for the
  SD-first phases), plus the `rt4` replacements from `android/app`.
* the platform-neutral shell code, extracted first into a desktop module (see Phase 4):
  `ConfigManager`, config annotations/interfaces, `EventBus`, events, `OverlayLayer`,
  `OverlayGraphics`, `Plugin` base, plugin classes. No Swing, no `java.awt.Color`, no JNA.

Rule: one source file exists once. Shared logic changes in `client/` or the new plugin-core module,
and both desktop and Android get it.

### 3.1 Rendering

**Phase A - SD first (software renderer).** This is the safe path and it reuses everything that
already works.

* Add `android/.../rt4/FrameBuffer` replacement that owns `int[] pixels` and draws it to a
  `Bitmap` (`Bitmap.setPixels`), which a `SurfaceView` render thread blits to the screen with
  `SurfaceHolder.lockCanvas()` + `Canvas.drawBitmap` (optional bilinear filter for scaling).
* Keep the existing render loop (`GameShell.mainRedraw` / `client.mainRedraw`, fixed 20 ms game
  tick, decoupled render pacing with `GlobalConfig.FPS_LIMIT`).
* Fixed SD canvas 765x503 scaled to fit landscape, then the existing **Resizable SD** option to
  render at the device aspect ratio (needed for phones and tablets).
* Overlays (`LiteOverlay`, `OverlayGraphics`) already write into the SD raster. Only the AWT types
  in them change (`java.awt.Color` -> `LiteColor`; GL branches go behind the renderer interface).
* Target: 30 FPS cap default with 15/20/30/60 options (matching the stock mobile "Limit framerate"
  values), measured on a real device.

**Phase B - GLES HD (later, separate go/no-go).** Not part of v1. When SD is solid:

* Write `GlesRenderer` with OpenGL ES 3.0 (`EGL14` + `GLES30`) behind the same static surface that
  `GlRenderer` exposes (init/draw/enabled/resize/fog/swap interval). The scene builder in
  `SceneGraph`/`GlModel`/`GlTile` already builds vertex data; it emits VBOs instead of display
  lists and fixed-function calls.
* GLSL ES shaders replace the fixed state: matrix uniforms replace `glMatrixMode`/`glRotatef`,
  sampler uniforms replace `glTexEnv`/`glMultiTexCoord`, a fog uniform replaces fog state, a simple
  unlit/coloured shader replaces the `glBegin/glEnd` 2D sprite/font quads, and a GLSL ES port of
  the one ARB program (`LiquidMaterialRenderer`) handles liquid.
* HD-only options (MSAA, anisotropic filtering, vsync) appear in the Graphics settings only once
  the GLES backend exists, the same rule the desktop Graphics plugin follows: show only options
  that work. EGL MSAA config selection and `GL_EXT_texture_filter_anisotropic` both exist in GLES 3.
* The `SceneGraph` unload/reload, chunk scene size and draw-distance options carry over unchanged.
* Gate: spike first (render one lit textured scene in GLES), report go/no-go before bulk work.

**Overlay surface abstraction.** Add a tiny `OverlaySurface` interface (fill rect, line, polygon,
text, sprite, clip) with an SD implementation (today's `SoftwareRaster`/`API` path) and, later, a
GLES batch implementation. Every plugin paints only through it, so plugins need no change in
Phase B.

### 3.2 Input and touch

Add `android/.../rt4/TouchController` that receives `MotionEvent`s from the game view and drives
existing client state. Nothing in the game logic reads AWT events directly; AWT listeners only fill
the `Mouse`/`Keyboard` fields, so a replacement driver is enough.

| Gesture | Mapping |
|---|---|
| Tap (down, up, < touch slop, < long-press delay) | left click at the release point (queues the same fields as `Mouse.mousePressed`/`mouseReleased`); tapping a side stone is handled by the Android UI layer first |
| Long press (default 400 ms, setting "Long tap delay", stock-style) | opens the right-click menu at the finger; sliding the finger down the menu highlights rows and lifting selects, cancel by lifting off the menu (verify against stock) |
| Drag in the 3D view | rotates the camera: `Camera.addMouseDrag(dx, dy)`; a drag never becomes a click |
| Pinch (two fingers) | zoom. New `Camera.addPinchZoom(factor)` feeds the same smoothed zoom multiplier as the desktop wheel (`GlobalConfig.CAMERA_ZOOM_MIN/MAX/STEP/SMOOTHING`); can be switched off in Display settings like stock "two fingers to zoom" |
| Two-finger drag | camera rotate (stock accepts one- or two-finger swipe); same path as one-finger drag |
| Tap on minimap | minimap left click (walk, compass north); minimap expand button uses stock behaviour |
| Tap with tap-to-drop on | inventory background tinted red; tapping an inventory item sends the drop action directly (stock behaviour, also empties pouches) |
| Single-tap mode on | every tap opens the context menu (stock: "acts as the desktop's right-click") |
| Physical mouse (tablet/trackpad) | optional fallback: left click, right click = menu, wheel = zoom, reusing the existing `Mouse` path |

Additional details:

* **Touch slop / dead zones:** side buttons and chatbox consume their own touches so a near-miss
  never walks the player (stock fixed this in 2025); deadzone width is a setting.
* **Function key alternatives:** stock replaced the old Function button with 5 hotkeys; tap and
  long-press actions are configurable per hotkey (see 4.2).
* **On-screen keyboard:** a hidden `EditText` (or `InputConnection`) collects text and pushes typed
  characters/backspace/enter into `Keyboard`'s queue (`Keyboard.eventQueue` / `keyCode`/`keyChar`),
  which feeds `client`'s key loop and `ChatInput`. Send `EditorInfo` flags that disable autocorrect
  and suggestions for in-game input (stock change Dec 2026). Used for chat, login fields, notes,
  commands, X quantities, bank search. Show a "Keyboard" button in the chat bar.
* **Back gesture/button:** closes the open interface, otherwise opens the app menu (exit
  confirmation while logged in, like the desktop's `Exit warning`).
* **Camera gestures vs interface:** drags only rotate the camera when they start in the 3D viewport
  and no interface/menu/panel consumed the touch; matches the desktop "wheel over chat scrolls the
  interface" rule from Phase 1.

### 3.3 Stock OSRS mobile feel (the target UI)

Landscape, full screen, immersive (status and navigation bars hidden), cutout handled by insets.
The 3D world and the game's own interfaces stay drawn by RT4 from the 2009scape cache. The Android
layer adds a thin, touch-sized HUD around and over it.

```
+----------------------------------------------------------------------+
|  [XP]                                           (minimap)  [HP][Pray][Run][XP drops] |
|  [status bars /                   3D world      (round, expanded?)  [store orb][map] |
|   timers overlay]               + interfaces                       |   column 1  column 2 |
|  [hotkey 1]                                                       |   [Inv]     [Skills] |
|  [hotkey 2]                     + chat box (collapsible)           |   [Equip]   [Emotes] |
|  [hotkey 3]                     [chat toggle][keyboard]            |   [Prayer]  [Music]  |
|  [hotkey 4]                                                       |   [Spell]   [Friends]|
|  [hotkey 5]                                                       |   [Combat]  [Account]|
|  [popout]                                                         |   [Quests]  [Settings]|
+----------------------------------------------------------------------+
```

1. **Side stones.** Two columns on the right, collapsible. Inner column (high intensity):
   Inventory, Equipment, Prayer, Spellbook, Combat style, Quests. Outer column (laid back): Skills,
   Emotes, Music, Friends/clan chat, Ignore, Account, Settings. Each button calls the same
   interface-open action the game's own tab row uses (reuse the client's tab action path so the
   interface state, varbits and redraw stay correct). Buttons use the cache's own tab sprites where
   they exist (the same artwork the desktop tab row draws) or original 2009Lite icons.
2. **Hotkeys.** Up to 5 buttons on the left edge. Each has a tap action and a long-press action
   (actions: open any side stone, toggle tap-to-drop, single-tap mode, camera north, screenshot,
   run/walk toggle, open popout page, keyboard). Setting "Hotkeys open side panels on the left"
   (off by default, stock behaviour).
3. **Popout panel.** Bottom-left button with three modes: hidden (small button), compact, expanded.
   It hosts the 9Lite plugin panels and mobile extras: XP Tracker, Ground Item indicators, Bossing,
   Timers, Loot Tracker, Quest Helper, Notes, Commands, plugin list and plugin settings. Scroll
   position kept when switching pages (stock). This is where the desktop sidebar goes.
4. **Chat.** Existing RT4 chatbox; Android adds a collapse toggle and keyboard button, long-press on
   the chat filter button to pick the active filter, long-press on the chat toggle for Report
   (stock), "Allow tapping through the chatbox" setting, and chat filter tabs as today. Private
   chat split toggle is part of the existing game interface.
5. **Minimap.** Existing round minimap with HP/Prayer/Run/XP-drop orbs; "Store orb" toggle; tap to
   expand/collapse retained across logouts (stock remembers the state; the desktop client and
   cache already track the setting); compass tap points north (Phase 1 desktop step 339).
6. **Mobile display settings.** Camera zoom distance slider + pinch toggle, Limit framerate
   (15/20/30/60), Allow tapping through chatbox, Store orb, plus 9Lite graphics options (resizable
   SD, draw distance, scene size, fog, FPS cap, stats readout). HD-only options are shown only on
   the GLES build.
7. **Mobile controls settings.** Single-tap mode, Tap-to-drop, Hotkeys (5 slots, tap and
   long-press), Long tap delay, Deadzone adjuster, camera invert/sensitivity, pinch zoom.
8. **Stock status icons (optional):** battery block indicator and network (Wi-Fi/mobile) icon in
   the top area like stock; tapping the battery shows the exact percent.
9. **Menu Entry Swapper is stock mobile too.** OSRS mobile has "Minimenu reordering" (RuneLite
   MES). 9Lite's `Menu Entry Swapper` plugin is therefore a first-class mobile setting, not an
   extra; "Left-click options" apply to taps.
10. **Notifications.** Keep the in-game notice box (`LiteNotifier`). When the app is in the
    background, send an Android notification for the existing notification triggers (private
    message, name mention, level-up screenshot, idle) with a notification channel and permission
    (Android 13+). No sound unless the user enables it.
11. **Login.** 9Lite `Account` plugin (remember account) with the Android keyboard for first
    entry; plain-text storage stays in the app's private `9lite-config.json` (note the same
    security caveat as desktop). No Jagex account, no OAuth.
12. **Suspend / resume.** On `onPause`, stop rendering but keep the socket open in a foreground
    service (with ongoing notification) as long as the server's logout timer allows, as stock
    mobile does. On `onResume`, resume the render loop. If the OS kills the process, log back in
    through the saved account.
13. **Branding.** App name "2009Lite"; launcher icon original; no RuneLite name, logo or splash;
    no OSRS mobile screenshots or Jagex art copied into the APK. The in-game tabs and sprites come
    from the cache at runtime, as they already do on desktop.

### 3.4 Settings and plugin screens on Android

* `ConfigManager` and the `@ConfigGroup`/`@ConfigItem` interfaces are plain Java and stay. Android
  builds a settings screen generator from the annotations (same metadata `LiteConfigPanel` reads:
  name, description, section, position, enum values, min/max, secret flag, `keyName`).
* Android widgets: switches, sliders with value label (ranges), dropdowns, text fields, colour
  pickers, multi-line lists (filtered words, highlighted items). Secret fields use a password
  field. All settings persist to the same `9lite-config.json` group/key layout, so a desktop
  config file can be imported/exported unchanged.
* Plugin list screen from `LitePluginManager.PluginEntry` (name, description, tags, enabled state,
  icon): a searchable list with switches, like the desktop Plugins panel, inside the popout panel.
* The 23 Swing `PluginPanel` classes are desktop UI. For Android, split each panel into a
  platform-neutral **panel model** (state + rows/text/bars) and thin renderers (Swing on desktop,
  Compose/Views on Android). Panels that are only an overlay do not need this.

### 3.5 Storage, network, cache

* App files dir holds `config.json`, `9lite-config.json`, `xteas.json` (asset copied once) and the
  JS5 cache. Cache paths in `SignLink.getFile` get an Android root (app files dir).
* First run: fetch the cache from the game server's JS5 port, exactly as the desktop client does
  (no server change). Show progress on the login/loading screen. Never bundle the Jagex cache in
  the APK.
* Network uses the existing `SignLink.openSocket`/`BufferedSocket` code. Replace `SignLink`'s
  thread/event model with plain worker threads (it currently relies on AWT event queues and
  `Applet`). Needs the `INTERNET` permission; cleartext TCP is fine for raw sockets. Emulator
  reaches a host-run local server at `10.0.2.2`; a real device uses the PC's LAN address (server
  unchanged).
* Server address defaults: keep the desktop `config.json` model, with an on-screen settings page
  (server host, world, ports) and an import of a desktop `config.json`/`9lite-config.json`.
* No other network traffic. No crash reporting, no analytics, no update check.

### 3.6 Audio

`javax.sound` does not exist on Android. Phase 1 ships muted (all audio calls become no-ops). A
later item replaces `AudioChannel`/`AudioThread` with an `AudioTrack` backend (PCM mixing already
lives in `AudioChannel`; only the output line changes). MIDI music in RT4 is rendered to PCM by
the client's own synthesizer, so the same buffer can go to `AudioTrack`. Respect ringer volume and
the in-game music/sound settings.

## 4. Android compatibility work on existing code

| Desktop-only thing | Android replacement | Scope |
|---|---|---|
| `FrameBuffer`, `BufferedImageFrameBuffer`, `ImageProducerFrameBuffer` | `BitmapFrameBuffer` (int[] -> Bitmap -> SurfaceView) | 3 files |
| `GameCanvas`, `GameShell` (Applet, Frame, Canvas, AWT listeners, GraphicsDevice) | `AndroidGameShell`: same loop and fields (`canvasWidth`, `mainInputLoop`, `mainRedrawWrapper`, FPS targeting) without AWT; view size from the SurfaceView | 2 files |
| `Mouse`, `MouseWheel`, `JavaMouseWheel`, `Keyboard` | `TouchController` + `AndroidKeyboard` feed the same `Mouse`/`Keyboard` static fields and `Camera` calls | 4 files |
| `GlRenderer`, `Gl*` (27 files) | SD phases: compile-time stub (`enabled=false`, no-op entry points). GLES phase: real GLES3 backend | 27 files |
| `Fonts`, `JagString`, `InterfaceList`, `DisplayMode`, `client`, `OffscreenCanvas`, `LoadingBarAwt` | remove AWT image/font/Color usage: `LiteColor` (ARGB int), bitmap-only text rendering; no `java.awt` | ~10 files |
| `JavaAudioChannel`, `SignLinkAudioChannel`, `AudioChannel` | no-op, then `AudioTrack` | 3 files |
| `plugin/api/API`, `FontColor`, `SpritePixels`, `SpritePNGLoader` | replace AWT `Color`/`BufferedImage` with `LiteColor`/`int[]` | 4 files |
| `SignLink` (Applet, AWT event queue) | thread-based Android implementation of `openSocket`, `getFile`, preferences | 1 file |
| Shell Swing UI (`ClientUI`, `LiteUI`, `LiteConfigPanel`, panels) | not compiled on Android; native mobile UI + settings generator | desktop only |
| `java.awt.Color` in plugins and overlay code (100 imports) | shared `LiteColor` (same methods: `getRed/Green/Blue/Alpha`, `darker`, `getRGB`) | mechanical |

Rules:

* Keep every `@OriginalMember`/`@OriginalClass` annotation on touched client files (same as the
  desktop work).
* New Android tunables go into `GlobalConfig`/`GlobalJsonConfig` (or a mobile config group) with
  defaults; no magic numbers.
* SD must always work. Any HD feature is optional with fallback.
* Every change that also affects desktop gets the normal desktop build + headless check.

## 5. Plugin port plan

The 70 registered plugins fall into these groups. "Port" means the logic runs unchanged on
Android; the work is the overlay colour type, the panel model split, or an Android integration.

### 5.1 Port directly (logic + overlay only)

Agility, Ammo, Attack Styles, Bank Organizer, Bank Placeholders, Bank Value, Boss Timers, Chat
Filter, Chat History, Clue Scroll, Combat Level, Cooking, Door Kicker, Drops, Entity Hider,
Examine, Farming, Fishing, Ground Items, Ground Markers, Hunter, Implings, Inventory Grid,
Inventory Tags, Inventory Viewer, Item Charges, Item Prices, Item Stats, Logout Timer, Metronome,
Minimap, Mining, NPC Indicators, Player Indicators, Random Events, Regeneration Meter, Report
Button, Shop Stock, Slayer, Smelting, Status Bars, Timers, Virtual Levels, Woodcutting, XP Drop.

Notes: Examine and Item Stats are hover-driven on desktop; on mobile they trigger from the
long-press menu (Examine is already a menu row; Item Stats shows in the held-item/long-press info
card). Tile Indicators' "current tile" highlight uses the last tap target instead of hover.

### 5.2 Port with a panel model split (Swing panel -> popout page)

Bossing (with its 8 boss children: Barrows, Corporeal Beast, Dagannoth Kings, Fight Caves, God
Wars, Kalphite Queen, KBD / Mithril Dragons, Tormented Demons), Minigames (with its 3 children:
Mage Training Arena, Pest Control, Warriors' Guild), Commands, Loot Tracker, Notes, Quest Helper,
Slayer, Farming, Shop Stock, Drops, Hunter, XP Tracker, Ground Items.

Commands becomes a text field + destination buttons in the popout (soft keyboard). Notes gets a
text editor. XP Tracker mirrors the existing desktop panel in the popout.

### 5.3 Port as mobile/Android features

| Plugin | Android form |
|---|---|
| Camera | touch gestures + Mobile controls settings (pinch, sensitivity, invert, zoom limits, pitch) |
| GPU / Graphics | Mobile display settings: resizable SD, FPS cap, scene size, draw distance, remove fog, stats readout. MSAA, anisotropy and vsync wait for the GLES HD backend |
| FPS Control | Limit framerate (15/20/30/60), merged with the stock display slider |
| Menu Entry Swapper | stock "Minimenu reordering"; tap = left-click action, long-press menu keeps the game's order |
| Account | login screen remember-account, with soft keyboard |
| Screenshot | capture the frame buffer to `Pictures/2009Lite` via MediaStore; notification; share sheet instead of opening a folder |
| Chat Notifications, Idle Notifier, Boosts alerts, Random Events alerts, Impling alerts | in-game `LiteNotifier` + Android notification while backgrounded |
| Chat Timestamps | unchanged chat rendering; on-device time format |
| Chat History, Chat Filter | port unchanged; chat UI buttons handled by the mobile chat bar |
| Config (RuneLite settings) | reduced to mobile-relevant options (notifications, confirm on exit, etc.) |

### 5.4 Cannot port (desktop mouse/window only) — dropped on Android

| Plugin | Why |
|---|---|
| Custom Cursor | there is no cursor |
| Mouse Tooltips | hover only |
| Mouse Highlight | hover only |
| Anti Drag | mouse drag-delay tuning; no mouse |
| Key Remapping | desktop function keys / shift hotkeys; physical-keyboard support is optional and later |
| Movement | keyboard movement remap; touch moves by tap-to-walk only |
| BigBeefDick | desktop Swing panel novelty plugin; out of scope |
| Window title (shell config) | Android has no window title |
| Tray icon, exit warning dialog, opacity, always-on-top, window chrome settings | window-manager features |
| Legacy `plugin-playground` plugins and KondoKit | desktop-only plugin loader and panel; replaced by the plugin-core model |

Side-panel / tray / clipboard / file-opener calls inside kept plugins are replaced with Android
equivalents (MediaStore, ClipboardManager, share intent, notification channel).

### 5.5 Dependencies that stay vs go

* Stay on Android: Gson (config JSON), slf4j (or drop logging to `android.util.Log`), Guava (check
  call sites; trim if only used by Swing code), Guice only if plugin core needs it (currently the
  plugins are constructed by hand in `LitePluginManager`, so it may be droppable).
* Go: Swing, FlatLaf, JNA, `javax.imageio`, `javax.sound`, JOGL, the `newt`/AWT glue, Kotlin 1.4
  plugin loader (the Android module can use Kotlin 1.9/2.x for the UI; shared code stays Java 8
  compatible).
* Java 8 language/API features compile with AGP desugaring. Avoid `java.nio.file` in shared code
  unless minSdk allows it (it does from API 26).

## 6. Phases and exit criteria

Ordered so the client boots on Android as early as possible. Stop and report after each phase.

### Android Phase 0 - Build skeleton and toolchain (small)

* Create `android/` Gradle project (AGP 8.x, Gradle 8.x, JDK 17 for this build only; document the
  JDK split in `docs/RUNNING.md`). Modules: `app` (Android) and `core` (java-library).
* Add the source-set wiring (shared `client/src/main/java` + replacement folder with excludes).
* Get a minimal Activity that shows a placeholder view and logs the client's `main` starting.
* Exit: `./gradlew assembleDebug` succeeds; APK installs on an emulator (no device is connected
  now; install the emulator package or use a real device when the user connects one).

### Android Phase 1 - SD client in a SurfaceView (go/no-go spike) — done, go (2026-12-21)

**Result: go on the emulator.** `docs/PROGRESS.md` (Android Phase 1) has the test table, fixes and
limits. SD is fixed 765x503 scaled/letterboxed by `GameView`; Resizable SD code is present but was
not tested yet. HD requests fall back to SD. Audio is muted and plugins are stubs.

* Replace the AWT/GL/sound files listed in section 4 with Android versions; stub the GL classes;
  replace `SignLink` with worker threads and app-files paths; `xteas.json` asset.
* `SurfaceView` + `BitmapFrameBuffer` shows the RT4 login screen and world.
* `adb shell input` taps reach `TouchController` (basic left click + drag) to prove input.
* Headless emulator check: boot emulator with `-no-window`, `adb exec-out screencap -p` for
  screenshots, logcat for errors, local server reachable at `10.0.2.2:43594/43595`.
* Exit: login with any user on the local server, walk around in SD, 30+ FPS measured on the
  emulator/device. If the client cannot compile or boot within the spike, report the blockers and
  stop (no silent fallback).

### Android Phase 2 - Touch input and mobile controls — partial (2026-12-21)

**Done and emulator-verified:** single tap (left click), long press opening the right-click menu
with haptic, slide-to-select inside the menu, cancel when lifting outside it, 3D-view drag for the
camera, drag over the interface ignored, soft keyboard for login and chat (IME bottom inset shown
as root padding so the game view shrinks above the keyboard; no keyboard on the Log In button),
and opt-in tap-to-drop (`TOUCH_TAP_TO_DROP`, off by default). The shared config fields are
`touchPinchZoom`, `touchCameraDrag`, `touchLongPressMs`, `touchTapToDrop`, `touchSingleTap` and
`touchHotkey1..5`. Details in `docs/PROGRESS.md` (Android Phase 2).

**Phase 2b, added and emulator-verified (2026-12-21):**

* **HUD:** five hotkeys on the left edge and a settings gear, shown only while logged in
  (`android_phase2_hud_hotkeys.png`). Hotkey actions: open any side tab, toggle tap-to-drop,
  toggle single-tap mode, camera north, show the keyboard, or none. Defaults: inventory, prayer,
  magic, stats, combat. Actions are set by name in `config.json` (`touchHotkey1..5` = `inventory`,
  `prayer`, `magic`, `stats`, `combat`, `quests`, `worn`, `follower`, `friends`, `ignore`, `clan`,
  `options`, `emotes`, `music`, `tapToDrop`, `singleTap`, `cameraNorth`, `keyboard`, `none`).
* **Red drop highlight:** with tap-to-drop on, item slots in the backpack get a red wash that
  keeps the icon visible (`android_phase2_drop_highlight.png`).
* **Single-tap mode:** with `touchSingleTap` on, a tap over the 3D view opens the right-click menu
  and the next tap picks a row (or closes the menu outside it)
  (`android_phase2_single_tap_menu.png`). Interface taps stay normal clicks.
* **Mobile settings panel** (gear button): switches for tap-to-drop, single-tap mode, pinch zoom,
  drag to turn camera, invert yaw, invert pitch; sliders for long tap delay (150-1500 ms) and
  camera sensitivity (0.25-3.00). Changes apply at once and are written to `files/config.json`
  (`android_phase2_mobile_settings.png`).

**Not done or unverified:** pinch zoom code exists (`Camera.addPinchZoom` + two-finger state) but
could not be injected with `adb shell input`; two-finger midpoint drag, JVM unit tests for the
gesture state machine and hotkey map, a hotkey-assignment UI (hotkeys are edited in
`config.json`), and real-phone feel.

* Full gesture state machine: tap, long press (with slide-to-select), drag camera, pinch zoom,
  two-finger drag, touch slop, dead zones, interface/menu/chat consumption.
* Single-tap mode, tap-to-drop (red inventory highlight), hotkeys (5 slots, tap/long press,
  left-side panels option), long-press delay setting.
* Soft keyboard for chat, login, numbers, notes; no autocorrect for in-game fields.
* Camera gesture config (sensitivity, invert, zoom limits, pitch) wired to `GlobalConfig`.
* Unit tests (JVM) for the gesture state machine and the hotkey map.
* Exit: on emulator, tap-walk, long-press menu, slide-select, camera drag, pinch zoom, tap-to-drop,
  chat via soft keyboard, and no click fires at the end of a drag. Needs user check on a phone for
  feel.

### Android Phase 3 - Stock OSRS-mobile-style shell

* Native HUD: side stones (two columns, collapsible), hotkeys, popout panel with three modes,
  chat toggle + keyboard button, minimap controls, status icons, immersive landscape with insets.
* Mobile display and controls settings pages; settings generator from `@ConfigGroup`/`@ConfigItem`;
  plugin list page with switches; persistence to `9lite-config.json`.
* Branding: app name, launcher icon, splash, theme, all original 2009Lite artwork.
* Exit: HUD screenshots on emulator; all settings round-trip through restart; user check that the
  layout reads like stock mobile (side stone order, button sizes, placement).

### Android Phase 4 - Plugin core and plugin ports

* Extract platform-neutral `plugin-core` from `shell` (config, eventbus, events, overlay layer,
  `LiteColor`, plugin classes without Swing panels); desktop `:shell` depends on it and stays
  green.
* Panel model split for the 23 panel plugins; Android renders panel models in the popout.
* Android integrations: screenshot to MediaStore, clipboard, notifications when backgrounded,
  share sheet, notes text input, commands input.
* Port tiers 5.1-5.3; drop tier 5.4.
* Enable plugin set by default only where it makes sense on touch (document each).
* Exit: `check_plugins.py`-style coverage doc `docs/ANDROID_PLUGINS.md` listing every plugin as
  ported / adapted / dropped; smoke test on emulator with the plugin manager on; desktop
  selfchecks still pass.

### Android Phase 5 - Lifecycle, audio, performance, network proof

* Foreground service + suspend/resume; back button; exit confirmation; process-death recovery via
  saved account; orientation lock.
* `AudioTrack` backend; music and sound settings verified; mute default until then.
* Performance pass: render scaling, FPS caps, CPU use, battery; measure on a real device (user
  check). Cache download progress UI on first run.
* Fix SD-mode issues found on a phone (DPI scaling, notches, 6-7" aspect ratios).
* Network proof: capture traffic (emulator `tcpdump` or a proxy/logcat) showing only the game
  server's 43594/43595 connections. Record in `docs/PROGRESS.md`.
* Exit: build `docs/README_ANDROID.md` (install, server address, settings, known issues);
  `docs/THIRD_PARTY.md` updated for anything newly copied.

### Android Phase 6 - HD on GLES (separate approval and go/no-go)

* Feasibility note first (like `docs/GPU_PLAN.md`): map each GL2 feature used by `GlRenderer`,
  `GlModel`, `GlTile`, material renderers and `SceneGraph` to a GLES 3 equivalent; list what
  breaks (display lists, `glBegin`, fixed state, ARB liquid program).
* Spike: one textured, lit chunk on GLES 3.
* Then full SD-parity HD, then MSAA / anisotropy / vsync settings in Graphics.
* Exit: HD playable on a device; SD fallback unchanged.

### Android Phase 7 - Release packaging

* Signed release APK, ABI split (arm64-v8a primary, x86_64 for emulator), version scheme tied to
  the desktop 9Lite version.
* Sideload instructions, no store listing; licence/credits screen (RuneLite BSD notices, 2009Lite
  branding).
* Final docs and `docs/ANDROID_PLUGINS.md`.

## 7. Risks and open questions

1. **HD on GLES is the largest unknown.** Fixed-function GL2 does not exist on Android, so HD is a
   rewrite of the renderer's submission layer, not a port. SD covers gameplay meanwhile. Do not
   promise HD in v1.
2. **Software SD performance on phones** is unmeasured. 765x503 ARGB at 30-60 FPS on ARM should be
   fine, but the scene rebuild and map loading in Java are CPU-heavy; measure before optimising.
3. **Source-set sharing vs drift.** Sharing files with desktop through one module keeps one copy,
   but AWT removal (`LiteColor`, `OverlaySurface`, `FrameBuffer` interface) touches desktop code
   too. Keep those changes mechanical and run desktop checks.
4. **`SignLink` rework** touches every network and cache path. The protocol code stays untouched;
   only thread/queue/file plumbing changes.
5. **Cache/legal.** Never ship the 2009scape/Jagex cache in the APK; download via JS5 from the
   game server. Sideload only. Original artwork only.
6. **Stock mobile look.** Side stone order, hotkey defaults, long-press slide-to-select, two-finger
   tap for the world map and double-tap run need checking against a current stock mobile build;
   mark each as "verify" and keep them settings where cheap.
7. **Background lifetime.** Android battery optimisation can kill the foreground service; document
   the manufacturer exceptions the same way stock mobile has suspend caveats.
8. **No device or emulator package is installed now** (`adb devices` is empty, no `emulator`
   folder in `$ANDROID_HOME`). Emulator setup (or a connected phone) is needed before Phase 1.
9. **Plugin parity is not 100%.** Plugins that need hover or desktop window APIs are dropped, not
   emulated. Document the list in `docs/ANDROID_PLUGINS.md`.
10. **Open question for the user:** minimum Android version and target devices (phone only, or
    tablets with keyboard/mouse too)? Plan assumes Android 9+ (API 28+, matching stock mobile),
    arm64, landscape phone and tablet.

## 8. Testing plan

* **JVM unit tests** for pure logic: gesture state machine, hotkeys, settings metadata generation,
  panel models, plugin core (reuse the existing `LiteUI --*-test` style checks where the code is
  shared).
* **Emulator (headless):** `emulator -no-window` + `adb shell input` + `adb exec-out screencap -p`
  for screenshots, `adb logcat` for logs. Local server on the host, client config pointed at
  `10.0.2.2`.
* **Real device (user check):** touch feel, FPS, thermals, battery, suspend/resume, soft keyboard,
  audio, notch/cutout layout, HD if reached.
* **Network check:** only game server sockets in a capture.
* **Regression:** desktop `:client`/`:shell` builds and selfchecks after every shared-code change.

## 9. Ordered work list (first steps)

1. Finish this plan (done) and confirm the two open choices (min Android version, phone/tablet).
2. Android Phase 0 skeleton + emulator/device available.
3. Android Phase 1 SD spike (go/no-go).
4. Android Phase 2 touch controls.
5. Android Phase 3 mobile shell and settings.
6. Android Phase 4 plugin core + ported plugins.
7. Android Phase 5 lifecycle, audio, performance, network proof.
8. Android Phase 6 GLES HD (only with approval).
9. Android Phase 7 release.
