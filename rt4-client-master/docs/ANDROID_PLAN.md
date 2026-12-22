# 9Lite Android plan

Status: **Android Phase 3 partial** (2026-12-21, emulator only). Phase 1 is done (SD client in a
SurfaceView, 60.0 fps measured on an API 34 x86_64 emulator; screenshots
`android_phase1_login.png`, `android_phase1_creation.png`, `android_phase1_tutorial.png`).
Phase 2 has the touch gesture state machine (tap, long-press menu with slide-select, camera drag,
interface drag blocking, pinch code), the soft keyboard for login and chat (IME insets resize the
view), and opt-in tap-to-drop; these are verified on the emulator (`android_phase2_login_keyboard.png`,
`android_phase2_chat_keyboard.png`, `android_phase2_longpress_menu.png`,
`android_phase2_tap_to_drop_before/after.png`). A first-launch form asks for the server address
and port before the client starts and saves them to `config.json`
(`android_first_launch_server.png`, `android_first_launch_server_keyboard.png`); the form does not
show again after it is saved. Phase 2b adds the permanent right-side 9Lite sidebar with its
minimize rail, resizable full-screen SD by default, red tap-to-drop highlight and single-tap mode
(`android_lite_sidebar.png`, `android_lite_sidebar_minimized.png`, `android_resizable_sd_full.png`,
`android_phase2_drop_highlight.png`, `android_phase2_single_tap_menu.png`). Phase 3 has started: original 9Lite launcher icon and
splash, stock-style status icons (time, network, battery) and FPS limits 15/20/30/60
(`android_launcher_icon.png`, `android_phase3_status_icons.png`, `android_battery_toast.png`),
the top-left keyboard button, tap-minimap world map, compass tap north, five sidebar hotkeys, a
chatbox collapse button, a camera zoom slider, a hotkey action picker, an optional FPS readout,
a Back button that closes open menus, tabs and dialogs first and a drag deadzone slider.
HD/GPU is not available (SD only); see `docs/ANDROID_HD_PLAN.md`. Pinch zoom runtime, two-finger drag and JVM
unit tests are not done yet. Nothing in this file is verified on a real phone.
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

* **HUD:** no left-side buttons. The five hotkey buttons and the later left settings gear
  were removed on the user's request; the 9Lite sidebar on the right replaces them. The
  `touchHotkey1..5` config keys now drive the five sidebar hotkey buttons (Phase 3, below).
* **Permanent 9Lite sidebar on the right** (`LiteSidebar`, desktop-style): docked at the right
  edge with a narrow rail and one gear icon. The panel is open by default; tapping the rail
  gear (or the header chevron) minimizes it, and tapping the gear again reopens it. While the
  panel is open the gear is orange; minimized, it is gray. The game view shrinks beside the
  dock so the whole canvas stays visible (`android_lite_sidebar.png`,
  `android_lite_sidebar_minimized.png`). Hidden on the login screen and while the server
  prompt is open. Dark panel with the orange 9Lite title; sections DISPLAY, CAMERA and MOBILE
  CONTROLS; orange switches and sliders like the desktop theme. DISPLAY: Resizable SD toggle,
  FPS limit button (Monitor / 30 / 60 / Uncapped). CAMERA: camera sensitivity, invert yaw/pitch,
  pinch to zoom, drag to turn camera. MOBILE CONTROLS: tap to drop, single-tap mode, long tap
  delay. Changes apply at once and are written to `files/config.json` (`resizableSd`,
  `fpsLimit`, `cameraSpeed`, `invertYaw`, `invertPitch`, `touchPinchZoom`, `touchCameraDrag`,
  `touchTapToDrop`, `touchSingleTap`, `touchLongPressMs`). Controls are refreshed from the
  loaded config when the dock first shows, because the sidebar is built before the client
  thread reads `config.json`.
* **Resizable SD is on by default on Android** (`resizableSd: true` in the bundled
  `config.json`): after login the software renderer fills the screen at device resolution with
  the resizable game frame instead of the fixed 765x503 frame
  (`android_resizable_sd_full.png`). It is still SD (software), not GPU/HD.
* **Red drop highlight:** with tap-to-drop on, item slots in the backpack get a red wash that
  keeps the icon visible (`android_phase2_drop_highlight.png`).
* **Single-tap mode:** with `touchSingleTap` on, a tap over the 3D view opens the right-click menu
  and the next tap picks a row (or closes the menu outside it)
  (`android_phase2_single_tap_menu.png`). Interface taps stay normal clicks.

**HD / GPU is not available on Android yet.** The app is SD only (software raster). HD needs an
OpenGL ES renderer because Android has no desktop GL2/JOGL; see `docs/ANDROID_HD_PLAN.md` for the
feasibility note (26 shared HD files, 98 GL2 calls, GLES 3 shader port or GL2 shim options).

**Pinch zoom and two-finger midpoint drag verified (2026-12-21, emulator, `adb root` +
`sendevent /dev/input/event2` type-B multi-touch at raw 0..32767 coordinates):** a two-finger
spread (fingers 200 px apart, spread to 400 px in 25 px steps) moved the camera closer
(`android_pinch_zoom_before.png`, `android_pinch_zoom_after.png`); a two-finger drag to the
right (midpoint moved 120 px, finger distance unchanged) turned the camera yaw with the zoom
kept (`android_two_finger_drag.png`). No crash. Still open: JVM unit tests for the gesture
state machine, real-phone pinch feel, and sidebar plugin list pages (Android Phase 4).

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

### Android Phase 3 - Stock OSRS-mobile-style shell — partial (2026-12-21)

**First slice, added and emulator-verified (2026-12-21):**

* **Branding:** original 9Lite adaptive launcher icon (orange `9` vector on `#1E1E1E`,
  monochrome layer; app drawer shows `9Lite` under it, `android_launcher_icon.png`), dark
  `Theme.NineLite` and a splash window background with the icon. No RuneLite or Jagex art.
* **Status icons:** top-left pill with time, network type and battery percent; tap the
  battery for a Toast with the exact percent (`android_phase3_status_icons.png`,
  `android_battery_toast.png`). Hidden outside the game. Adds `ACCESS_NETWORK_STATE`.
* **FPS limit:** Monitor / 15 / 20 / 30 / 60 / Uncapped in the sidebar.

**Keyboard button, added and emulator-verified (2026-12-21):** a small keyboard icon sits at the
top-left of the game view under the status pill while logged in (`ChatKeyButton`, original
`ic_keyboard` vector, `android_phase3_keyboard_button.png`). Tapping it opens the soft keyboard;
typing `hello` and Done sent the chat line (`Min: hello` in the chatbox and over the player,
`android_phase3_keyboard_open.png`, `android_phase3_keyboard_chat.png`).

**Minimap tap opens the world map, added and emulator-verified (2026-12-21):** a single tap
inside the minimap circle now clicks the game's own world map globe icon, so the stock mobile
world map opens (`android_phase3_minimap_before.png`, `android_phase3_minimap_map_open.png`).
New option `touchMinimapMap` (sidebar MOBILE CONTROLS, `Tap minimap opens map`, default on).
The map's X button closes it. The option off, fixed SD mode and other canvas sizes were not
checked.

**Compass tap points north, added and emulator-verified (2026-12-21):** a tap on the minimap
compass (`MiniMap.isOverCompass`) goes through the game's compass click path before the minimap
world-map check, and `GameActions` answers `LiteHooks.compassClicked()` by posting
`Camera.yawTarget = 0` on the game thread. Verified: after a camera drag a compass tap returned
the view north without opening the world map (`android_phase3_compass_before.png`,
`android_phase3_compass_north.png`); a tap on the minimap away from the compass still opened the
world map (`android_phase3_compass_map_still_opens.png`, `android_phase3_compass_map_closed.png`).
Fixed SD, 2340x1080 and single-tap mode were not checked.

**Sidebar hotkeys, added and emulator-verified (2026-12-21):** a HOTKEYS section in the right
9Lite sidebar has five rows (`Hotkey 1`..`Hotkey 5`) that show and run the action named in
`touchHotkey1..5` (`inventory`, `prayer`, `magic`, `stats`, `combat`, `worn`, `quests`, `friends`,
`ignore`, `clan`, `settings`, `emotes`, `music`, `follower`, `tapToDrop`, `singleTap`, `north`,
`keyboard`, `none`). New `Hotkeys.java` and `GameActions.java` (runs sidebar actions on the game
thread via `LiteHooks.Listener.frame()`). Verified: Prayer List and spellbook tabs opened
(`android_phase3_hotkeys_prayer.png`, `android_phase3_hotkeys_magic.png`); after setting
`touchHotkey3=keyboard`, `touchHotkey4=north`, `touchHotkey5=tapToDrop` and restarting, the
tap-to-drop toggle showed its Toast, tinted the inventory, wrote `touchTapToDrop: true` and set
the sidebar switch (`android_phase3_hotkeys_sidebar.png`,
`android_phase3_hotkeys_tap_to_drop.png`, `android_phase3_hotkeys_tap_to_drop_switch.png`); the
keyboard action opened the soft keyboard (`android_phase3_hotkeys_keyboard.png`); Camera north
returned the view and compass after a drag (`android_phase3_hotkeys_camera_before.png`,
`android_phase3_hotkeys_camera_north.png`). Hotkeys are tap-only (one action per slot in
`config.json`); the 2340x1080 layout, fixed SD and a real phone were not checked.

**Chatbox toggle, added and emulator-verified (2026-12-22):** a speech bubble button next to the
keyboard button (`ChatToggleButton`, original `ic_chat_toggle` vector) collapses or restores the
chatbox and its filter tabs by toggling the frame's own `hidden` flags (746/70 + 746/23 resizable,
548/75 + 548/14 fixed) through `InterfaceList.toggleChatBox()`, so input picking skips the hidden
chat and the world behind it takes taps. The button is orange while chat is hidden;
`InterfaceList.keepChatBoxCollapsed()` runs each frame so a chatbox reopened by the server stays
hidden. Chat starts expanded (stock layout); no config key. Verified: chatbox and filter tabs
hidden with the world drawn behind (`android_phase3_chat_collapsed.png`) and restored on the
second tap (`android_phase3_chat_restored.png`); no crash. Fixed SD, 2340x1080, server-driven
dialogues while collapsed and a real phone were not checked.

**Chatbox hidden state saved across launches, added and emulator-verified (2026-12-22):** the speech
bubble button now calls `GameActions.toggleChatBox()`, which saves `chatHidden` only when the
collapsed state really changed. In `GameActions.frame()` a new `restoreChatHidden()` runs once per
process: on the first in-game frame with `chatHidden: true`, it calls `InterfaceList.toggleChatBox()`
when the login chat is open (retrying each frame until the chat slot exists), and
then `keepChatBoxCollapsed()` keeps it hidden. Verified: chat was visible at login
(`android_phase3_chat_hidden_before.png`); one tap hid chat and the filter tabs and wrote
`chatHidden: true` (`android_phase3_chat_hidden.png`); after force-stop and relogin chat started
hidden with the orange button (`android_phase3_chat_hidden_restart.png`, `chatHidden: true`);
tapping the button showed chat again and wrote `chatHidden: false`
(`android_phase3_chat_shown.png`); a second force-stop and relogin showed chat expanded
(`android_phase3_chat_shown_restart.png`, `chatHidden: false`). No crash or fatal log line. Not
checked: logout and relogin in the same process, server-driven dialogs while collapsed, fixed SD,
2340x1080, a real phone.

**Camera zoom slider, added and emulator-verified (2026-12-22):** the sidebar CAMERA section has a
`Camera zoom` slider (0.50 to 1.75 in steps of 0.05, labelled as a multiplier like Camera
sensitivity) as the mobile display setting's camera zoom distance. It sets `Camera.zoomTarget`
through `Camera.setZoomDistance` (clamped by `Camera.clampZoom` to `CAMERA_ZOOM_MIN..MAX`), saved
as `cameraZoom` in `config.json` (default 1.0); `client` reads it at start and calls
`Camera.applyStartZoom`, so the saved zoom comes back after a restart. Pinch and wheel zoom stay
unchanged and can still move the zoom afterwards. Verified: slider showed `1.00`
(`android_phase3_camera_zoom_slider.png`); dragging right to `1.70` zoomed the view out
(`android_phase3_camera_zoomed_out.png`, `config.json` `cameraZoom: 1.7`); dragging left to `0.50`
zoomed in (`android_phase3_camera_zoomed_in.png`, `cameraZoom: 0.5`); after a force-stop and
relogin the view started at `0.50` and the slider read `Camera zoom: 0.50`
(`android_phase3_camera_zoom_restart.png`). No crash or fatal log line. Fixed SD, 2340x1080,
zooming while a dialogue is open and a real phone were not checked.

**Hotkey action picker, added and emulator-verified (2026-12-22):** tapping a hotkey row's
`Hotkey N` label, or long-pressing its action button, opens an `AlertDialog` single-choice list of
the hotkey actions (`Hotkeys.ACTIONS`, labels from `Hotkeys.label`). Picking one saves it through
`Hotkeys.setAction` to the live `GlobalConfig.TOUCH_HOTKEY_N` field and `touchHotkeyN` in
`files/config.json`, and updates the row label at once; no `config.json` edit is needed anymore.
Verified: the picker opened from the Hotkey 5 label with `Combat` checked
(`android_phase3_hotkey_picker.png`); picking `Keyboard` changed the row to `Keyboard` and wrote
`touchHotkey5: keyboard` (`android_phase3_hotkey_picked.png`); tapping Hotkey 5 opened the soft
keyboard (`android_phase3_hotkey_picked_keyboard.png`); after a force-stop and relogin the row
still read `Keyboard` (`android_phase3_hotkey_picker_restart.png`); long-pressing the Hotkey 5
button opened the picker with `Keyboard` checked
(`android_phase3_hotkey_picker_longpress.png`). No crash or fatal log line. Fixed SD,
2340x1080 and a real phone were not checked. (Superseded on 2026-12-22: long-pressing a hotkey
button now runs its long-press action, and the picker opens from the `Hotkey N` label as a
two-step dialog; see **Hotkey long-press actions** below.)

**Popout panel, first slice (Status page), added and emulator-verified (2026-12-22):** new
`PopoutPanel` adds a bottom-left `≡` button above the chatbox with three modes — hidden (small
button only), compact and expanded, cycled by a tap and saved as `popoutMode` (0/1/2) in
`files/config.json`. The first page is a live **Status** card built from the game fields on the UI
thread every 500 ms: Name (`PlayerList.self.username`), Combat (`combatLevel`), Hitpoints and
Prayer (`boostedLevels` / `baseLevels` indexes 3 and 5), Run (`Player.runEnergy`), then in expanded
mode Position (`Camera.originX/Y` plus `xFine/yFine >> 7`, plane) and Total XP (sum of
`experience[0..23]`). A mode-change Toast names the mode and the button's content description
says the mode. Verified: after relogin the panel opened expanded as saved (`popoutMode: 2`,
`android_phase3_popout_expanded.png`, card `Status` at y 241 below the keyboard/chat buttons,
showing `Min`, `3`, `10 / 10`, `1 / 1`, `100%`, `3235, 3235  plane 0`, `1,154`); one tap went
hidden and wrote `0` (`android_phase3_popout_hidden.png`); the next tap showed the compact card
without Position and Total XP and wrote `1` (`android_phase3_popout_compact.png`). No crash or
fatal log line. Plugin panel pages, fixed SD, 2340x1080 and a real phone were not checked.

**Popout panel Notes page, added and emulator-verified (2026-12-22):** the popout card now has two page
tabs in its header, `Status` and `Notes` (`popoutPage` 0/1 in `files/config.json`). The Notes page is a
multi-line `EditText` (10sp, 135dp wide, 48dp tall in compact and 80dp in expanded) that saves every
change to `popoutNotes`; `AppConfig.getString` reads it back at startup. The header tabs are orange
for the selected page, switching to Status or hiding the panel clears focus and hides the keyboard,
and Back hides the keyboard without leaving the app. MainActivity's `dispatchKeyEvent` now lets the
focused Notes field take keys (the first build sent hardware key events to the game chat instead).
Verified: the Notes page opened with an empty card, tapping the box showed the keyboard
(`mInputShown=true`) and typing `buy runes` put the text in Notes and wrote `popoutNotes: "buy runes"`
(`android_phase3_popout_notes_keyboard.png`); Back hid the keyboard (`mInputShown=false`) and the
card stayed at `[37,278][391,488]` right of the side-stone column (`android_phase3_popout_notes.png`);
switching Status -> Notes kept the text; after force-stop and relogin the panel reopened expanded on
Notes with `buy runes` and `popoutPage: 1` (`android_phase3_popout_notes_restart.png`); compact mode
showed the shorter field (`[37,362][391,488]`, `android_phase3_popout_notes_compact.png`) and wrote
`popoutMode: 1`. No crash or fatal log line. Not checked: on-screen keyboard key taps (text was
entered with `adb input text`, the hardware-key path), very long notes, and fixed SD.

**Hotkey actions Popout panel and Notes, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS`
gains `panel` (`Popout panel`, alias `popout`) and `notes` (`Notes`, alias `notepad`).
`MainActivity` gives the panel to `Hotkeys.setPopout`; `panel` runs `PopoutPanel.cycleModeFromHotkey`
(same as tapping the panel button, with the `Panel: <mode>` Toast), and `notes` runs
`PopoutPanel.openNotesFromHotkey`, which picks the Notes page, sets expanded mode, saves
`popoutPage` / `popoutMode` and shows `Panel: Notes`. Verified: the Hotkey 3 action list showed
`Popout panel` and `Notes` (`android_phase3_hotkey_picker_panel.png`); picking `Popout panel` wrote
`touchHotkey3: "panel"`; with the panel compact, tapping Hotkey 3 opened it expanded and wrote
`popoutMode: 2`; a second tap hid it and wrote `popoutMode: 0`; picking `Notes` for Hotkey 4 wrote
`touchHotkey4: "notes"`; with the panel hidden, tapping Hotkey 4 opened it expanded on Notes with
the saved text `buy runes` (`android_phase3_hotkey_notes.png`, `Panel: Notes` Toast, editor bounds
`[37,278][391,488]`), and wrote `popoutMode: 2`, `popoutPage: 1`. No crash or fatal log line. Not
checked: long-press slots with these actions, fixed SD, 2340x1080, a real phone.

**Popout panel Session page, added and emulator-verified (2026-12-22):** a third page tab, `Session`
(`popoutPage` 2 in `files/config.json`), shows a session XP tracker built from
`PlayerSkillXpTable.experience` and `SystemClock.elapsedRealtime`: `Time` (mm:ss or h:mm:ss), `XP gained`,
`XP / hour` (from 5 s of play and only when XP was gained) and, in expanded mode, `Top 1` to `Top 3`
skills by XP gained (skill order from `SKILL_NAMES`, 24 skills; top three found without sorting).
The baseline is taken when `client.gameState == 30`, `PlayerList.self != null` and Hitpoints XP is
above 0, then reset on each login; the first build took the baseline before XP arrived and showed
`XP gained 1,154` at login, fixed by that ready check. Verified: at login `Session` showed `Time
00:15`, `XP gained 0`, `XP / hour -`, top rows `-` (`android_phase3_popout_session.png`); after the
local admin chat command `::addxp woodcutting 100` (typed through the keyboard button) the page
showed `XP gained 100`, `XP / hour 2,071` and `Top 1 Woodcutting +100`
(`android_phase3_popout_session_xp.png`); compact mode showed only the first three rows
(`android_phase3_popout_session_compact.png`, `popoutMode: 1`); after force-stop and relogin the
page reopened expanded on Session with `Time 00:15`, `XP gained 0` and all top rows `-`
(`android_phase3_popout_session_restart.png`, `popoutPage: 2`). No crash or fatal log line. Not
checked: the top 2 and top 3 ordering with several skills, XP per hour after an hour, fixed SD,
2340x1080 and a real phone.

**Popout panel Session Reset button, added and emulator-verified (2026-12-22):** the Session page has
an extra `Reset` button (133x20 dp, content description `Reset session`) below the rows. It calls
`startSession()` and `updateSession()` on the UI thread, so the timer restarts now and the baseline
copies the current XP table. Verified: before reset the page showed `Time 00:23`, `XP gained 100`,
`XP / hour 15,643` and `Top 1 Woodcutting +100` after `::addxp woodcutting 100`
(`android_phase3_popout_session_reset_before.png`); tapping Reset showed `Time 00:01`, `XP gained
0`, `XP / hour -` and all top rows `-` (`android_phase3_popout_session_reset_after.png`); sending
`addxp mining 50` from the `Cmd` page after reset showed `Time 02:16`, `XP gained 50`, `XP / hour
1,319` and `Top 1 Mining +50` (`android_phase3_popout_session_reset_gain.png`). No crash or fatal
log line. Not checked: Reset with no XP yet at login, compact mode Reset, fixed SD, 2340x1080 and a
real phone.

**Popout panel Commands page, added and emulator-verified (2026-12-22):** a fourth page tab `Cmd`
(`popoutPage` 3, content description `Panel page: Commands`) has a single-line command field and a
`Send` button. Sending strips leading `::`, posts the command on the game thread and calls
`Cheat.execute(JagString.parse("::" + command))`, the same path as the chat line (as the desktop
`CommandPlugin` does). The page shows `Queued ::<command>`, keeps the field text and hides the
keyboard; errors are logged as `Command failed`. Tab text size went from 12sp to 11sp and padding
to 6dp so four tabs fit (row ends at x 396, left of the side stones). `MainActivity.dispatchKeyEvent`
now treats any focused popout text field (Notes or Cmd) as owning the keyboard and Back only hides
the keyboard. Verified: the `Cmd` page showed the field hint `Command, e.g. to lumbridge`, `Send` and
`Same as typing :: in chat` (`android_phase3_popout_commands.png`); tapping the field opened the
keyboard and typing `addxp mining 250` put the text in the field; tapping `Send` showed
`Queued ::addxp mining 250`, hid the keyboard (`mInputShown=false`) and wrote `popoutPage: 3`
(`android_phase3_popout_commands_sent.png`); the game showed the Mining level 8 advance dialog and
Session then showed `XP gained 250`, `Top 1 Mining +250` (`android_phase3_popout_commands_result.png`).
No crash, fatal log line or `Command failed` log. Not checked: the IME Send/Enter action on the field
(Send button was tapped), command errors from the server, teleport shortcut buttons, page 3 across a
restart, fixed SD, 2340x1080 and a real phone.

**Popout panel teleport buttons, added and emulator-verified (2026-12-22):** the `Cmd` page now ends with
a horizontally scrolling row of small buttons for every `::to` destination. `android/app/src/main/
assets/teleports.txt` is a copy of the desktop resource generated by `tools/gen_teleports.py`
(59 destinations, original 9Lite data, no RuneLite code); `PopoutPanel.loadTeleports` reads names
from the asset and `addTeleportButton` makes one 9sp button per place (label capitalised like the
desktop panel, content description `Teleport <label>`). Tapping one calls the same `runCommand`
as Send with `to <name>`, so the status line shows `Queued ::to <name>`, the keyboard hides and the
field text is left alone. Verified: the row showed `Corp`, `Pc`, `Al Kharid`, `Lumbridge` inside the
card (`android_phase3_popout_teleports.png`); tapping `Lumbridge` showed `Queued ::to lumbridge`
and the game moved to Lumbridge (`android_phase3_popout_teleports_sent.png`); the Status page then
showed `Position 3222, 3217  plane 0` (`android_phase3_popout_teleports_result.png`); a horizontal
swipe on the row brought `Wizard Tower`, `Draynor` and `Port Sarim` into view
(`android_phase3_popout_teleports_scrolled.png`). No crash, fatal log line, `Command failed` or
`Could not read teleports.txt` log. Not checked: the other 55 destinations, fixed SD, 2340x1080, a
real phone.

**Welcome screen no longer covered by HUD overlays (2026-12-22):** testing showed that the expanded
popout card (left) plus the side stones (middle) covered the 2009scape welcome screen's
`CLICK HERE TO PLAY` button, so the game could not be entered without hiding the panel first.
`MainActivity.welcomeScreenOpen()` returns true when `client.gameState == 30` and
`InterfaceList.topLevelInterface == 549`; the `sideStones` and `popoutPanel` host checks now include
`!welcomeScreenOpen()`. Verified: at login the welcome screen showed with no popout button, card or
side stones (`android_phase3_welcome_overlays_hidden.png`, no `9Lite panel` node in the view dump);
tapping `CLICK HERE TO PLAY` at `(408, 463)` entered the world, and the expanded panel returned on
the saved `Cmd` page (`9Lite panel (expanded) [21,510][126,615]`, tabs at y 299, Commands selected)
with the side stones (`android_phase3_welcome_overlays_back.png`). No crash or fatal log line. Not
checked: other modal interfaces (dialogs, tutorial), fixed SD, 2340x1080 and a real phone.

**Hotkey action Run/walk, added and emulator-verified (2026-12-22):** the hotkey action list gains
`run` (`Run/walk`, aliases `runwalk` and `togglerun`), the run/walk toggle the plan lists for
hotkeys. On the game thread it clicks the run orb component `750/1` (`ClientProt.sendButtonClick`
with `JagString.EMPTY`, child -1, op 1) and falls back to the Options tab Run button `261/3` when the
orb is missing; after 450 ms it shows a Toast with the run state from `VarpDomain.varp[173]`
(`Run: on` / `Run: off`; server `Settings.setRunToggled` writes varp 173). Verified: the Hotkey 3
action list showed `Run/walk` (`android_phase3_hotkey_run_picker.png`); picking it wrote
`touchHotkey3: "run"` and the sidebar button showed `Run/walk`; the first tap showed the Toast
`Run: off` (`android_phase3_hotkey_run_off.png`) and the second tap showed `Run: on`
(`android_phase3_hotkey_run_on.png`), so the server toggled the state both times. No crash, fatal
log line or `Hotkey: could not click` warning. Not checked: whether `750/1` or the `261/3` fallback
answered (no log says which), long-press slots, fixed SD, 2340x1080, a real phone.

**Minimap orbs (Hitpoints, Prayer, Run energy), added and emulator-verified (2026-12-22):** `RunOrb`
was widened into `MinimapOrbs`: three 36 dp round orbs in a row just left of the minimap, anchored to
`MiniMap.liteX/liteY` with the same canvas-to-view scale as touch input. Orb 0 shows
`PlayerSkillXpTable.boostedLevels[3]` with an `HP` label and a red ring and opens the Stats tab on
tap; orb 1 shows `boostedLevels[5]` with a `PRAY` label and a blue ring and opens the Prayer tab on
tap (both through new `Hotkeys.openTab`); orb 2 is the Run energy orb. The row hides while the world
map is open, the welcome screen is up or the server prompt is open. A first build crashed on
`String.contentEquals(null)` in `setOrb` when the content description was still null; it now checks
for null. Verified (1280x720, resizable SD): at login the orbs showed `10 HP`, `1 PRAY` and
`100 WALK` (`android_phase3_minimap_orbs.png`); tapping HP opened the Stats tab, which showed
Hitpoints 10/10 and Prayer 1/1 (`android_phase3_minimap_orbs_stats.png`); tapping Prayer opened the
Prayer tab (`android_phase3_minimap_orbs_prayer.png`); tapping Run showed the `Run: on` Toast and
`RUN` (`android_phase3_minimap_orbs_run_on.png`). No crash, fatal log line or `Tab ... is not open`
warning. Not checked: values changing after damage or prayer use, fixed SD, 2340x1080, a real phone.

**Run energy orb, added and emulator-verified (2026-12-22):** new `RunOrb` adds a 36 dp round view beside the
minimap (left of it, top aligned) showing `Player.runEnergy` and `RUN` or `WALK` from
`VarpDomain.varp[173]`, with an orange ring when run is on and a gray ring when off. It is anchored
to `MiniMap.liteX/liteY` through the same canvas-to-view scale as touch input, hides when the
minimap is stale (world map open), the welcome screen is up or the server prompt is open, and taps
call `Hotkeys.toggleRun` (now package-visible), which shows the `Run: on`/`Run: off` Toast. The
2009scape cache has no minimap orbs, so this is an app view. Verified (1280x720, resizable SD): at
login the orb sat just left of the minimap showing `100 WALK` with a gray ring
(`android_phase3_run_orb.png`); a tap showed the `Run: on` Toast, `RUN` and an orange ring
(`android_phase3_run_orb_run_on.png`); a second tap showed the `Run: off` Toast and `100 WALK`
(`android_phase3_run_orb_run_off.png`); opening the world map from the minimap hid the orb
(`android_phase3_run_orb_world_map.png`) and Back brought it back (`android_phase3_run_orb_back.png`).
No crash, fatal log line or globe warning. Not checked: run energy draining to a value below 100 on
screen, fixed SD, 2340x1080, a real phone.

**Account plugin (remember login), added and emulator-verified (2026-12-22):**
new `Account.java` ports the desktop Account plugin to Android. The sidebar has an
`ACCOUNT` section with a `Remember account` switch (`rememberAccount`, default on
like desktop) and a `Saved account` row showing the saved login name or `None`;
tapping the row opens a **Saved account** dialog with `Username` and `Password`
boxes and `Save` / `Forget` buttons. With `Remember account` on,
`GameActions` answers `LiteHooks.loginAttempted` (called from
`LoginManager.startLogin`) and saves the name and password in `files/config.json`
(`accountUsername`, `accountPassword`, plain text in the app's private folder),
and answers `LiteHooks.rememberedAccount` with the saved pair; the shared
`rt4.AutoLogin` already sends it when the "Please Log In" screen shows, so after
tapping **Log In** on the title screen the player lands on the welcome screen
with no typing. A refused login is not retried until the world is entered and
left, as on desktop. With `Remember account` off nothing is saved and no saved
login is sent. Verified on the 1280x720 emulator (density override 420, local
server): first login `min` / `pass` saved `accountUsername: min` and
`accountPassword: pass`; after a force-stop and relaunch a single tap on the
title **Log In** went to the welcome screen (`android_phase4_account_auto_login.png`);
the ACCOUNT sidebar section showed `Remember account` on and `Saved account: min`
(`android_phase4_account_sidebar.png`); the dialog showed the hint, `min` and
four password dots (`android_phase4_account_dialog.png`); `Forget` cleared both
keys and the row read `None` (`android_phase4_account_forgot.png`). With the
switch off and the keys empty, a relaunch stayed on the login form, a typed
login worked and the keys stayed empty; after turning the switch on and saving
`min` / `pass` in the dialog, a relaunch auto-logged in again. The dialog's
first build squashed the password box (a 19 px field inside the AlertDialog);
fixed heights and a shorter hint were added and the dialog was rechecked. No
crash or fatal log line. Not checked: a wrong saved password server reply,
fixed SD, 2340x1080 and a real phone. The saved password is plain text in the
app's private `files/config.json` (no Android keystore encryption).

**Idle Notifier threshold branches, added and emulator-verified (2026-12-22):**
`IdleAlerts.java` now also follows the desktop Idle Notifier threshold rules:
low hitpoints, low prayer, low run energy and high run energy, using the
client's base and boosted levels (`PlayerSkillXpTable`) and `Player.runEnergy`,
with the desktop wording and one-shot hysteresis. The sidebar MOBILE CONTROLS
section adds `Low hitpoints alert` and `Hitpoints threshold` (1 to 99, default
1), `Low prayer alert` and `Prayer threshold` (1 to 99, default 1), `Low energy
alert` and `Low energy threshold` (0 to 99%, default 0), and `High energy
alert` and `High energy threshold` (1 to 100%, default 100); all four switches
start off like desktop and need `Idle alert` on. The energy flags wait for the
first server energy value so the client default 0 does not fire the high energy
alert at login. Verified on the 1280x720 emulator: the sidebar showed the new
rows (`android_phase4_idle_thresholds_sidebar.png`); running dropped energy to
99 and logged `Idle low energy alert shown: You have low run energy!`, then
regen to 100 logged `Idle high energy alert shown: You have restored run
energy!` with the Toast (`android_phase4_idle_energy_toast.png`); drinking a
Zamorak brew dropped Hitpoints from 11 to 8 with threshold 9 and showed the
Toast `You have low hitpoints!` (`android_phase4_idle_hitpoints_toast.png`);
with base Prayer 70 and threshold 67, Protect from Magic drain from 68 to 67
showed the Toast `You have low prayer!` (`android_phase4_idle_prayer_toast.png`);
a final rebuild without the temporary debug log was reinstalled and rechecked:
no high energy alert at login and both energy alerts again. No crash or fatal
log line. Not checked: the logout and interaction-idle branches, the desktop
notice panel, background notifications, fixed SD, 2340x1080 and a real phone.

**Idle Notifier movement-idle branch, added and emulator-verified (2026-12-22):**
`IdleAlerts.java` now also follows the desktop movement-idle rule: it tracks
the local player's tile (`xFine >> 7`, `yFine >> 7`) and the time of the last
tile change; when the tile stays the same for the `Idle alert delay` and the
player is not animating, it shows the Toast `You have stopped moving!`, once
per stop. Tile tracking always runs, so switching the alert on mid-stop works.
The sidebar MOBILE CONTROLS section has a new `Idle movement alert` switch
(`idleAlertMovement`, default off like desktop). Verified on the 1280x720
emulator with `idleAlert: true`, `idleAlertSeconds: 5`,
`idleAlertMovement: true`: after a `Walk here` menu click the log showed
`Idle movement alert shown: You have stopped moving!` and the Toast
(`android_phase4_idle_movement_toast.png`); the sidebar showed `Idle movement
alert` on (`android_phase4_idle_movement_sidebar.png`); tapping it off saved
`idleAlertMovement: false` and a second walk logged only `Idle alert shown:
You are now idle!`; tapping it on saved `true`. No crash or fatal log line. Not
checked: low hitpoints/prayer/run energy branches, the desktop notice panel,
background notifications, fixed SD, 2340x1080 and a real phone. Not moving the
player before the first login seed, or stopping mid-tile without a tile change
(no alert by design, as on desktop).

**Logout Timer partial port, added and emulator-verified (2026-12-22):** new
`LogoutTimer.java` tracks the app's idle touch/key time. The sidebar MOBILE
CONTROLS section has the `Logout timer` switch (`logoutTimer`, default off like
desktop), the `Idle timeout` slider 1 to 30 minutes (`logoutTimerMinutes`,
default 5) and the `Always show logout timer` switch (`logoutTimerAlwaysShow`,
default off). `MainActivity` restarts the clock from `dispatchTouchEvent`
(down and move) and `dispatchKeyEvent` (key down); touch takes the place of
the desktop mouse. `StatusHud` calls `LogoutTimer.update` once a second and
shows `Logout in m:ss` on its own line inside the top-left status pill, under
the time, network and battery row, for the last minute of the idle time or all
the time with always-show on; the text turns red in the last 15 seconds and the
line hides at zero. Verified on the 1280x720 emulator: with a 5 minute timeout
and always-show off, the pill showed no countdown at login
(`android_phase4_logout_timer_sidebar.png`); turning `Always show logout
timer` on saved `logoutTimerAlwaysShow: true` and the pill showed
`Logout in 4:56` (`android_phase4_logout_timer_always_show.png`); a tap on the
world after 6 s idle restarted the countdown to `Logout in 5:00`
(`android_phase4_logout_timer_touch_reset.png`); turning always-show off and
dragging `Idle timeout` to `1 min` saved `logoutTimerMinutes: 1` and showed
`Logout in 0:59` (`android_phase4_logout_timer_last_minute.png`); the log said
`Logout timer: warning colour, 15s left` (`android_phase4_logout_timer_warning.png`,
red `Logout in 0:08`) and `Logout timer: hidden` at zero
(`android_phase4_logout_timer_expired.png`); after a force-stop and a new login
the countdown came back as `Logout in 0:56` with idle timeout 60s
(`android_phase4_logout_timer_persisted.png`); tapping the switch off saved
`logoutTimer: false` and removed the countdown line
(`android_phase4_logout_timer_off.png`), and tapping it on again saved `true`
and logged `Logout timer: showing "Logout in 1:00"`. No crash or fatal log
line. Not checked: the client's own idle logout actually firing, keyboard-only
reset, 30 minute end, long idle runs, fixed SD, 2340x1080 and a real phone.
`docs/ANDROID_PLUGINS.md` now lists Logout Timer as Adapted (1 ported, 19
adapted, 44 not ported yet, 6 dropped).

**Minimap zoom partial port, added and emulator-verified (2026-12-22):** the
desktop Minimap plugin's wheel zoom has a touch form: a `Minimap zoom` slider in
the sidebar DISPLAY section changes `MiniMap.zoomOffset` from -20 (zoom in) to
+10 (zoom out) in steps of 2, saved as `minimapZoom` (default 0).
`GameActions.setMinimapZoom` applies it on the game thread, and
`GameActions.frame()` puts it back when the client resets `MiniMap.zoomOffset`
at login. Verified on the 1280x720 emulator: the default minimap
(`android_phase4_minimap_zoom_default.png`); dragging the slider to `-20`
showed `Minimap zoom: in 20`, saved `minimapZoom: -20` and visibly zoomed the
minimap in (`android_phase4_minimap_zoom_in.png`); after a force-stop and a new
login the sidebar still showed `Minimap zoom: in 20` and the minimap stayed
zoomed (`android_phase4_minimap_zoom_persisted.png`); a tap on the zoomed
minimap still opened the world map
(`android_phase4_minimap_zoom_map_still_opens.png`). No crash or fatal log line.
Not checked: the `+10` zoom-out end, exact tap-to-walk accuracy at each zoom
level, the other RuneLite minimap options, fixed SD, 2340x1080 and a real phone.
`docs/ANDROID_PLUGINS.md` now lists Minimap as Adapted (1 ported, 18 adapted,
45 not ported yet, 6 dropped).

**Metronome partial port, added and emulator-verified (2026-12-22):** new
`Metronome.java` counts game ticks from `LiteHooks.Listener.gameTick()` and plays
a generated 40 ms tick sound (16-bit mono PCM, 22.05 kHz) every
`metronomeTickCount` ticks through Android `AudioTrack`, at the desktop default
tick volume (medium high); the tock is muted. The sidebar AUDIO section has the
`Metronome` switch (`metronome`, default off) and the `Metronome tick count`
slider 1 to 10 (default 1). Verified on the 1280x720 emulator: with
`metronome: true` the log said `Metronome: tick sound played, every 1 tick(s)`
after login and `dumpsys media.audio_flinger` showed the app's AudioTrack 73
active at 22.05 kHz; the sidebar showed the switch on and `Metronome tick
count: 1 tick` (`android_phase4_metronome_sidebar.png`); tapping the switch off
saved `metronome: false` and no tick log followed for 2 s, tapping it on saved
`true` and logged a tick within 1.5 s; dragging the slider to 6 saved
`metronomeTickCount: 6` and logged `every 6 tick(s)` about 3.6 s later
(`android_phase4_metronome_slider.png`); no crash or fatal log line. The
emulator ran with `-no-audio`, so the sound was not heard: audible output and
real-phone behaviour are unverified. Not checked: tock volume, `Mute sound`
interaction, tick count 10, fixed SD, 2340x1080. `docs/ANDROID_PLUGINS.md` now
lists Metronome as Adapted (1 ported, 17 adapted, 46 not ported yet, 6
dropped).

**Chat History partial port, added and emulator-verified (2026-12-22):** new
`ChatHistory.java` saves the last 100 player chat lines (public, private, clan,
trade and assist; not game or news) in `files/chat_history.tsv` and, after the
login welcome line, calls `Chat.restore` oldest to newest so they come back with
their original times. The sidebar MOBILE CONTROLS switch `Retain chat history`
(`retainChatHistory`, default on like desktop) turns it on or off; turning it off
or the `clearChat` hotkey clears the saved file. Verified on the 1280x720
emulator: sent `hello` through the chat keyboard button and saw `Min: Hello`
(`android_phase4_chat_history_sent.png`); the saved file held one encoded line;
after force-stop and a new login the log said `ChatHistory: replayed 1 line(s)`
and the chatbox showed `Min: Hello` again above the login lines
(`android_phase4_chat_history_replayed.png`); the sidebar showed `Retain chat
history` on (`android_phase4_chat_history_sidebar.png`); tapping it off saved
`retainChatHistory: false` and deleted the file, and tapping it on saved `true`.
No crash or fatal log line. Not checked: the `clearChat` hotkey with a saved
file, private/clan/trade lines, the 100-line limit, 100-line overflow, lines
with tabs or newlines, fixed SD, 2340x1080 and a real phone.
`docs/ANDROID_PLUGINS.md` now lists Chat History as Adapted (1 ported, 16
adapted, 47 not ported yet, 6 dropped).

**Idle Notifier partial port, added and emulator-verified (2026-12-22):** new
`IdleAlerts.java` checks the local player's animation id, fine position and total
XP on the game thread. With the `Idle alert` switch on, after no activity for the
`Idle alert delay` (5 to 60 seconds, default 5) it shows the Toast `You are now
idle!`; the next activity re-arms it. Sidebar MOBILE CONTROLS has the new switch
(`idleAlert`, default off like desktop) and slider (`idleAlertSeconds`). Verified
on the 1280x720 emulator: with `idleAlert: true` and the 5 s delay the first alert
fired while standing still; after walking via the `Walk here` menu row it fired
again about 5 s after the player stopped (`android_phase4_idle_alert_toast.png`);
the sidebar showed `Idle alert` on and `Idle alert delay: 5 s`
(`android_phase4_idle_alert_sidebar.png`); the switch saved `idleAlert: false`
then `true`, and dragging the slider to `25 s` saved `idleAlertSeconds: 25`
(`android_phase4_idle_alert_slider.png`), then back to 5. No crash or fatal log
line. Not checked: the low hitpoints/prayer/energy and movement-idle branches, the
desktop notice panel, background notifications, XP-gain detection, fixed SD,
2340x1080 and a real phone. `docs/ANDROID_PLUGINS.md` now lists Idle Notifier as
Adapted (counts: 1 ported, 15 adapted, 48 not ported yet, 6 dropped).

**Plugin coverage doc, written and source-checked (2026-12-22):** added
`docs/ANDROID_PLUGINS.md`, which lists all 70 plugins registered in
`LitePluginManager` plus the 11 child trackers bundled inside Bossing and
Minigames, each with one status: Ported, Adapted, Not ported yet or Dropped
(per plan section 5.4). The list was checked against the `new ...Plugin(` lines
in `LitePluginManager.java` and the `@PluginDescriptor` names; the counts are
15 ported/adapted (1 ported + 14 adapted), 49 not ported yet and 6 dropped. The doc names the Android
form and limits of each adapted plugin, the desktop-only shell features, and
what was not proven. `docs/README_ANDROID.md` now links the doc and replaces
the old "plugins are stubs" note. No code changed; no emulator run was needed.

**Hidden-chat unread dot for game/news mentions, extended and emulator-verified
(2026-12-22):** `ChatToggleButton.onChatMessage` now receives the message text as well as the
type, and `ChatAlerts.mentionsSelf` (which strips markup tags and checks whole-word, any-case
name matches) marks the orange dot for type 0 game/news lines that mention the player, as it
already did for player and private chat types. Verified on the 1280x720 emulator against the
local server, using a temporary copy of `tools/testworld.conf` with `enable_global_chat = true`
(repository test config and server code unchanged) and the chat hidden: sending `announce hello
world` through the popout Cmd page queued the command but showed no dot
(`android_phase3_unread_news_no_mention.png`); sending `announce ping min` showed the orange dot
on the speech bubble (`android_phase3_unread_news_mention.png`); tapping the bubble showed the
chatbox with both `News: ping min` and `News: hello world` lines, saved `chatHidden: false` and
cleared the dot (`android_phase3_unread_news_shown.png`). No crash or fatal log line. Not checked:
fixed SD, 2340x1080, a real phone, and game lines from other types.

**Collapse duplicate chat switches, added and emulator-verified (2026-12-22):** the sidebar
MOBILE CONTROLS section has `Collapse game chat` (`collapseGameChat`, default off) and
`Collapse player chat` (`collapsePlayerChat`, default off). `GameActions` implements the shared
`LiteHooks` collapse hook with the same rules as RuneLite's Chat Filter: only equal message types,
same sender for player chat, and the game types 0, 4, 27, 28, 29, 105 and 116; the older line is
replaced by `text (2)`, `text (3)` and so on. `MainActivity` loads both keys at start. Verified on
the 1280x720 emulator against the local server (a temporary copy of `tools/testworld.conf` with
`enable_global_chat = true` for server news): with both switches off, two `::announce dup`
commands showed two `News: dup` lines (`android_phase3_collapse_chat_off.png`); with Collapse game
chat on, two more commands collapsed the top line to `News: dup (3)` with the older line still
below and the switch shown on (`android_phase3_collapse_chat_game.png`); with Collapse player chat
on, two sequential headless `AlertBot` sessions saying `same` collapsed the line to `Alertbot:
Same (2)` with both switches shown on (`android_phase3_collapse_chat_player.png`), and the config
saved `collapseGameChat: true`, `collapsePlayerChat: true`. No crash or fatal log line. Not
checked: fixed SD, 2340x1080, a real phone, other collapsible game types, and messages with
brackets or counts in their own text.

**Chat alerts for game and news mentions, extended and emulator-verified (2026-12-22):**
`ChatAlerts` now also accepts type 0 game messages (which includes `News:` lines) when they
mention the player's name as a whole word, and it strips markup tags from the alert body as well
as the sender name, so icon and colour tags do not show in the notification. Verified on the
1280x720 emulator against the local server, using a temporary copy of `tools/testworld.conf`
with `enable_global_chat = true` (the repository's testworld config and server code were not
changed): `::announce hey min` showed `News: hey min` in chat; with the app in the background,
`::announce ping min` posted notification id 2 on channel `9lite_alerts` with title `Name mention`
and text `News: ping min`; returning to the game cleared the notification; `::announce hello
world` while in the background posted no alert. Screenshot after returning
(`android_phase3_chat_alert_news.png`). No crash or fatal log line. Not checked: public chat
mentions again (covered by the earlier slice), trade/duel request lines, fixed SD, 2340x1080, a
real phone.

**Hotkey action Clear chat, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains
`clearChat` (`Clear chat`, aliases `clearchat`, `clearchatlog`). It calls the new shared
`Chat.clear()`, which empties the 100-line history arrays, sets `Chat.size` to 0 and bumps
`Chat.transmitAt` so the chatbox redraws, and shows the Android toast `Chat cleared`. The desktop
`:client:compileJava :shell:compileJava` build passes. Verified on the 1280x720 emulator: with
`touchHotkey5` set to `clearChat` and a chat line `Min: hello` visible, the HOTKEYS row showed
`Hotkey 5` = `Clear chat` (`android_phase3_hotkey_clearchat_button.png`); tapping it removed all
chat history lines at once and showed the `Chat cleared` toast
(`android_phase3_hotkey_clearchat_cleared.png`), while the input line stayed `Min:`. No crash or
fatal log line. Not checked: the chat filter tabs, picking the action from the picker list, fixed
SD, 2340x1080, a real phone.

**Virtual levels and Virtual total level switches, added and emulator-verified (2026-12-22):**
the sidebar has a new
STATS section with `Virtual levels` (`virtualLevels`, default off) and `Virtual total level`
(`virtualTotalLevel`, default on). `GameActions` implements the shared `LiteHooks` skill-tab
listener methods with RuneLite's XP-to-level formula (1 to 126) for enabled skills, and calls
`LiteHooks.skillTabChanged()` on each toggle; `MainActivity` loads both keys at start. The shared
client had a real bug here: `InterfaceList.refreshSkillTab()` was called only from `mainUpdate()`
(the login screen), so an in-game toggle never redrew the open Stats tab. The call now sits in the
main client loop, and the desktop `:client:compileJava :shell:compileJava` build still passes.
Verified on the 1280x720 emulator after `::addxp attack 16000000` (base Attack 99, base total 136):
both switches on showed Attack 99/101 and Total level 138 with the switches visible
(`android_phase4_virtual_levels_on.png`); switching Virtual levels off at once showed Attack 99
and Total 136 (`android_phase4_virtual_levels_off.png`); switching Virtual levels back on and
Virtual total level off showed Attack 99/101 and Total 136
(`android_phase4_virtual_total_off.png`), and the config saved `virtualLevels: true`,
`virtualTotalLevel: false`. A fresh launch read saved `virtualLevels: true`, `virtualTotalLevel:
false` and showed Attack 99/101 with Total 136. No crash or fatal log line. Not checked: the desktop
UI toggle at runtime (only desktop compile), fixed SD, 2340x1080, a real phone, the 0 XP and 200M
XP boundaries.

**Boosts Information port, added and emulator-verified (2026-12-22):** new `Boosts.java` follows the
desktop Boosts plugin's rule for the 21 boostable skills (RuneLite's combat and non-combat list):
`GameActions` forwards `LiteHooks.Listener.gameStateChanged` (seeds from `PlayerSkillXpTable` at
state 30, clears on exit) and `statChanged` to it. The top-left status pill shows one line per
boosted or drained skill with the desktop colours: green when the boost is above the threshold,
yellow at or below it, red for a drain. `STATS` gains `Show boosts` (`showBoosts`, default on like
the desktop plugin), `Show relative boosts` (`boostRelative`, default off: `+16` / `-9` instead of
`86/70`) and a `Boost threshold` slider 0 to 99 (`boostThreshold`, default 30). Verified on the
1280x720 emulator: drinking a Saradomin brew (`::item 6685`) showed `Attack 93/99` in red and
`Defence 2/1` in yellow under the status pill (`android_phase4_boosts_lines.png`); Show relative
boosts on showed `-6` and `+1` and saved `boostRelative: true`
(`android_phase4_boosts_relative.png`); Boost threshold at 0 saved `boostThreshold: 0`, and a
second brew dose showed a green `Defence +2` with the red drained Attack
(`android_phase4_boosts_threshold.png`); Show boosts off saved `showBoosts: false` and hid the
lines (`android_phase4_boosts_off.png`). After force-stop and relaunch the pill came back with the
relative `Attack -9` (red) and `Defence +1` (green), showing the relative mode and threshold 0 were
loaded from config (`android_phase4_boosts_restart.png`). No crash or fatal log line. Not checked:
the desktop infoboxes, compact panel, countdown lines and boost threshold notification, fixed SD,
2340x1080, a real phone.

**Hotkey action Copy chat, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains
`copyChat` (`Copy chat`, aliases `copychat`, `copylastchat`, `copylast`). On the game thread it reads
the newest line (`Chat.messages[0]` and `Chat.names[0]`), strips markup tags, joins `name: message`
(or the message alone), and on the UI thread puts it on the Android clipboard
(`ClipData.newPlainText("9Lite chat", text)`) with the toast `Chat line copied`; an empty line shows
`No chat line to copy` and a missing clipboard service shows `Clipboard not available`. Verified on
the 1280x720 emulator: with `touchHotkey5` set to `copyChat`, the HOTKEYS row showed `Hotkey 5` =
`Copy chat` (`android_phase3_hotkey_copychat_button.png`); after sending `hello` in chat, tapping
`Copy chat` showed the Android 13 clipboard preview `Min: Hello` and the toast `Chat line copied`
(`android_phase3_hotkey_copychat_copied.png`). No crash or fatal log line. Not checked: the empty
chat toast, picking the action from the picker list, pasting into another app, fixed SD, 2340x1080, a
real phone.

**Chat unread dot, added and emulator-verified (2026-12-22):** while the chatbox is collapsed, a new
player or private chat line (types 1, 2, 3, 7, 9) sets a static unread flag from
`ChatToggleButton.onChatMessage` (called by the `GameActions` chat listener). The speech bubble
wraps with a small orange dot (`0xFFFFA000`, 11 dp) at its top-right corner when collapsed and
unread; showing the chat clears the flag and the dot, and the content description changes to `Show
chat (new message)` while shown. Verified on the 1280x720 emulator: with the chat hidden, a headless
`AlertBot` run sent `min|unread test`; the hidden chat showed the orange dot on the speech bubble
(`android_phase3_chat_unread_badge.png`); tapping the bubble set `chatHidden: false`, showed
`From Alertbot: unread test`, and removed the dot
(`android_phase3_chat_unread_cleared.png`). No crash or fatal log line. Not checked: game
messages and other chat types, long-press Report Abuse while unread, fixed SD, 2340x1080, a real
phone.

**Chat timestamps switch, added and emulator-verified (2026-12-22):** the sidebar MOBILE CONTROLS
section has a `Chat timestamps` switch (saved as `chatTimestamps`, default off). `GameActions`
implements `LiteHooks.Listener.chatTimestamp` with `SimpleDateFormat("[HH:mm] ", Locale.US)` on the
line's stored epoch time when the switch is on (null otherwise), so the stored chat text stays
clean; `setChatTimestamps` sets `Chat.transmitAt = InterfaceList.transmitTimer` on the game thread
so the chatbox redraws at once when toggled. `MainActivity` reads the key at start. Verified on the
1280x720 emulator: after toggling on, `chatTimestamps: true` was saved and the chat lines showed
`[04:40]` to `[04:42]` prefixes, including a new line `[04:42] min: hello`
(`android_phase3_chat_timestamps_on.png` showed the on switch with `[04:43]` lines after a
relaunch; the relaunch came back with timestamps without any new chat); toggling off saved
`chatTimestamps: false` and removed all prefixes at once
(`android_phase3_chat_timestamps_off.png`). No crash or fatal log line. Not checked: desktop
format/colour options, a custom format, fixed SD, 2340x1080, a real phone.

**Keep screen on switch, added and emulator-verified (2026-12-22):** the sidebar DISPLAY section
has a `Keep screen on` switch (saved as `keepScreenOn`, default on). `MainActivity.setKeepScreenOn`
adds or clears `FLAG_KEEP_SCREEN_ON`; the switch saves the key and calls it, and the start path reads
the key after `AppConfig.init`. Verified on the 1280x720 emulator: the switch was on
(`android_phase3_keep_screen_on.png`) and `dumpsys window` showed `fl=KEEP_SCREEN_ON ...`; tapping
it saved `keepScreenOn: false`, cleared the flag (`android_phase3_keep_screen_off.png`), and after a
force-stop and start the flag stayed cleared. Desktop code was not touched. No crash or fatal log
line. Not checked: the screen timing out with the switch off on a phone, fixed SD, 2340x1080, a
real phone.

**Side stone active tab highlight, added and emulator-verified (2026-12-22):** the side stone of the
open tab now has an orange tint (`0x66FFA000`) and a 1 dp orange border (`0xFFFFA000`).
`GameActions` keeps a volatile `activeTab` (default inventory, 3): `tabSelected` updates it and
`MainActivity` seeds it from `lastTab` at start; `SideStones.tick` re-tints the column icons when it
changes. `EscapeClose.closeTab` now calls `LiteHooks.tabSelected(InterfaceList.DEFAULT_TAB)` when
Back returns to the inventory, so the highlight and saved `lastTab` match. Desktop
`:client:compileJava :shell:compileJava` passed after the shared change. Verified on the 1280x720
emulator: with `lastTab` 3 the Inventory stone was highlighted
(`android_phase3_side_stones_active_inventory.png`); tapping the Prayer stone wrote `lastTab: 5`
and highlighted the Prayer stone (`android_phase3_side_stones_active_prayer.png`); pressing Back
returned to the inventory, wrote `lastTab: 3` and moved the highlight to Inventory
(`android_phase3_side_stones_active_back.png`). No crash or fatal log line. Not checked: the game's
own tab buttons, restart with the highlight, fixed SD, 2340x1080, a real phone.

**Hotkey action Sidebar, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains
`sidebar` (`Sidebar`, aliases `togglesidebar` and `minimizesidebar`). `MainActivity` gives the sidebar
to `Hotkeys.setSidebar`; the action calls `LiteSidebar.toggle()` on the UI thread, the same call as
the gear icon and close chevron, so it checks that the dock can show and the game is in, then saves
`sidebarMinimized` and moves the game view edge. Verified on the 1280x720 emulator: with
`touchHotkey5` set to `sidebar`, the HOTKEYS row showed `Hotkey 5` = `Sidebar`
(`android_phase3_hotkey_sidebar_button.png`); tapping it hid the sidebar and rail (full-width game
with the gear at the top right) and wrote `sidebarMinimized: true`
(`android_phase3_hotkey_sidebar_minimized.png`); tapping the gear reopened the sidebar and wrote
`sidebarMinimized: false`. No crash or fatal log line. Not checked: the picker choosing the new
action from its list, fixed SD, 2340x1080, a real phone.

**Chat alerts lifecycle and switch-off checks, added and emulator-verified (2026-12-22):**
`ChatAlerts.clear()` cancels notification ids 2 and 3; `MainActivity.onResume` calls it so stale alerts
leave when the app returns to the game, and the sidebar `Chat alerts` switch calls it when turned
off. Verified on the 1280x720 emulator with the local server and the headless `AlertBot`: with
the app backgrounded, one bot run (`hey min` and `min|hello from bot`) produced id 2
`Mention from Alertbot` / `Hey min` and id 3 `Private message from Alertbot` / `Hello from bot`;
`am start com.lite2009.android/.MainActivity` brought the app forward and both alert ids were gone
(only ongoing id 1 remained). A second bot run sent `hey min` and `min|foreground hello` while the
app was in the foreground: the chat lines `Alertbot: Hey min` and `From Alertbot: foreground hello`
showed in the game (`android_phase3_chat_alerts_foreground.png`) and no id 2/3 notification
posted. Turning the sidebar switch off saved `chatAlerts: false`
(`android_phase3_chat_alerts_switch_off.png`); a third bot run sent `hey min` with the app
backgrounded and posted no id 2/3 notification. No Android crash or fatal log line. Not checked:
tapping a notification to open the app (emulator shade rows drawn blank), fixed SD, 2340x1080, a
real phone.

**Notes Copy button, added and emulator-verified (2026-12-22):** the popout Notes page's action row
now has `Copy` and `Share` side by side (64 px and 66 px wide). `Copy` puts the notes text on the
Android clipboard with `ClipboardManager.setPrimaryClip(ClipData.newPlainText("9Lite notes",
text))` and shows the toast `Notes copied`; empty or blank notes show `Notes are empty` and do not
touch the clipboard; a missing clipboard service shows `Clipboard not available`. Verified on the
1280x720 emulator: the Notes page showed `Copy` and `Share`
(`android_phase4_notes_copy_buttons.png`); with `buy runes` in the notes, tapping `Copy` showed
the Android 13 clipboard preview with `buy runes` and the toast `Notes copied`
(`android_phase4_notes_copy_toast.png`); clearing the note and tapping `Copy` showed `Notes are
empty` and left `popoutNotes` `""` (`android_phase4_notes_copy_empty.png`); tapping the empty
notes field and sending KEYCODE_PASTE restored `popoutNotes` to `buy runes`
(`android_phase4_notes_copy_buttons.png`), which shows the clipboard held the copied text. No
crash or fatal log line. Not checked: pasting in another app, fixed SD, 2340x1080, a real phone.

**Screenshot share notification, added and emulator-verified (2026-12-22):** after `Screenshots`
saves a PNG to MediaStore (Android 10+), it posts a silent notification on channel
`9lite_screenshots` (importance default, no sound or vibration, app icon `ic_notification`,
notification id 4) with title `Screenshot saved`, text `Tap to share <file>`, a 256 px preview
as the large icon, and a `Share` action. Both the notification tap and the action use one
`PendingIntent` that opens `Intent.createChooser` for an `ACTION_SEND` `image/png` with
`EXTRA_STREAM` = the MediaStore URI, `ClipData` and `FLAG_GRANT_READ_URI_PERMISSION`; auto-cancel
is on. Android 9 and lower keep the Toast only (no MediaStore URI). The notification is skipped
when POST_NOTIFICATIONS is missing. Verified on the 1280x720 emulator: the HOTKEYS sidebar row
showed `Hotkey 5` = `Screenshot` (`android_phase4_screenshot_notification_action.png`); tapping it
saved `/sdcard/Pictures/9Lite/9Lite_20261222_041047.png` (pulled file was PNG 1280x720, 401,978
bytes) and showed the `Screenshot saved` toast
(`android_phase4_screenshot_notification_hotkey.png`); `dumpsys notification --noredact` listed
id 4 on channel `9lite_screenshots`, importance 3, title `Screenshot saved`, text `Tap to share
9Lite_20261222_041047.png`, `actions=1`. The emulator notification shade again drew the 9Lite
group rows blank (`android_phase4_screenshot_notification_shade.png`), and a tap on the blank
row did not open the chooser, so opening the share sheet from the notification is not checked.
No Android crash or fatal log line. Not checked: the share sheet from the notification, sending
to a real target app, Android 9 and lower, switch/permission off, fixed SD, 2340x1080, a real
phone.

**Notes share button, added and emulator-verified (2026-12-22):** the popout Notes page gains a
`Share` button under the notes box. It calls `Intent.ACTION_SEND` (`text/plain`, extra text = the
notes, chooser title `Share notes`), hiding the soft keyboard first; empty or blank notes show the
toast `Notes are empty` and open nothing. Verified on the 1280x720 emulator: the Notes page showed
`Share` (`android_phase4_notes_share_page.png`); tapping it opened
`com.android.intentresolver/.ChooserActivity` with `Sharing text` and the note preview `buy
runes` (`android_phase4_notes_share_sheet.png`; UI dump had `text="buy runes"`, `content-desc=
"Copy"`, `text="Sharing text"`); clearing the note and tapping `Share` showed the toast `Notes are
empty` and opened no chooser (`android_phase4_notes_share_empty.png`), and `popoutNotes` was `""`.
No crash or fatal log line. Not checked: sending to a real target app, fixed SD, 2340x1080, a real
phone.

**Background chat alerts, added and emulator-verified (2026-12-22):** new `ChatAlerts` posts a silent
system notification (channel `9lite_alerts`, importance high, no sound or vibration, app icon
`ic_notification`, tap opens `MainActivity`) while the app is in the background. `MainActivity`
tracks `foreground` in `onResume`/`onPause`, and `GameActions` forwards `LiteHooks.chatMessage`
to it. Private messages from another player (types 3 and 7, notification id 3) notify with
`Private message from <name>`; public, moderator and friends chat (types 1, 2, 9) notify with
`Mention from <name>` when the message has the player's name as a whole word, ignoring case, and
ignoring lines sent by the player (notification id 2). Player-name markup such as `<img=1>` is
stripped from the sender. The sidebar MOBILE CONTROLS switch `Chat alerts` saves `chatAlerts`
(default on); the check is skipped while the permission is missing. Verified with the local server
and a headless desktop bot (`AlertBot`, `-D9lite.botSay` and `-D9lite.botTell`) while the Android
app was on the launcher: chat lines showed `Alertbot: Hey min` and `From Alertbot: Hello from bot`
(`android_phase3_chat_alerts_chat_lines.png`), the sidebar switch was on
(`android_phase3_chat_alerts_switch.png`), the notification shade showed `9Lite` with count 3
(`android_phase3_chat_alerts_shade.png`; the emulator shade drew the expanded rows blank), and
`dumpsys notification --noredact` listed id 2 `Mention from Alertbot` / `Hey min` and id 3
`Private message from Alertbot` / `Hello from bot`. The first headless bot launch hit the known
Xvfb JOGL SIGSEGV and a retry worked. No Android crash or fatal log line. Not checked: the alert
while the app is in the foreground (no notification should post), switch off, tapping the
notification to return, fixed SD, 2340x1080, a real phone.

**Hotkey action Toggle chat, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains `chat`
(`Toggle chat`, alias `togglechat`), which calls `GameActions.toggleChatBox()`, so it uses the same
path as the speech bubble button and saves `chatHidden`. Verified: the Hotkey 5 tap action list
showed `Toggle chat` between `World map` and `None` (`android_phase3_hotkey_chat_picker.png`); picking
it wrote `touchHotkey5: "chat"` and the sidebar button showed `Toggle chat`; tapping the button hid
the chatbox and filter tabs, turned the speech bubble orange and wrote `chatHidden: true`
(`android_phase3_hotkey_chat_hidden.png`); a second tap brought chat back and wrote
`chatHidden: false` (`android_phase3_hotkey_chat_shown.png`). No crash or fatal log line. Not
checked: long-press slots, fixed SD, 2340x1080, a real phone.

**Hotkey action World map, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains `map`
(`World map`, alias `worldmap`). On the game thread it calls `InterfaceList.openWorldMap()`, the
same globe click the minimap tap uses, and logs `Hotkey: world map globe is not open` if no globe is
on screen. Verified: the Hotkey 5 tap action list showed `World map`
(`android_phase3_hotkey_map_picker.png`); picking it wrote `touchHotkey5: "map"` and the sidebar
button showed `World map` (`android_phase3_hotkey_map_open.png` is after the tap: the world map was
open over the game view and panel); Back closed the map and the game returned
(`android_phase3_hotkey_map_closed.png`). No crash, fatal log line or globe warning. Not checked:
long-press slots, hotkey `map` while the world map is already open, fixed SD, 2340x1080, a real
phone.

**Screenshot hotkey action, added and emulator-verified (2026-12-22):** `Hotkeys.ACTIONS` gains
`screenshot` (`Screenshot`), which calls the new `Screenshots.capture(activity, gameView)`. It takes
a copy of the latest game frame through `GameView.snapshot()`, draws it into a window-size bitmap
with the same scale and centring as `presentFrame`, draws every HUD child of the root view on top
(skipping `GameView` and non-visible children), and saves a PNG to `Pictures/9Lite/9Lite_<date>_<time>.png`
through MediaStore on Android 10+ (app Pictures folder on Android 9) with a `Screenshot saved`
Toast. A plain window PixelCopy left the SurfaceView blank, hence the frame copy and view draw.
Verified: the action list showed `Screenshot`
(`android_phase3_screenshot_picker.png`); picking it set `touchHotkey1: screenshot`; tapping Hotkey
1 showed the `Screenshot saved` Toast (`android_phase3_screenshot_toast.png`); the file
`/sdcard/Pictures/9Lite/9Lite_20261222_020501.png` (1280x720) held the full game view with HUD
(`android_phase3_screenshot_saved.png`); no crash or fatal log line. Not checked: Android 9
fallback path, screenshots with a game dialog/menu open, fixed SD, 2340x1080 and a real phone.

**Side stones, added and emulator-verified (2026-12-22):** new `SideStones` adds two compact columns
of the cache's own tab icons (`side_icons` through `InterfaceList.tabIconPixels`, which reads the
resizable SD frame's icon children `746/56..746/69`) on the right of the 3D view, left of the
game's own side panel and right of the dock. Inner column: Inventory, Worn, Prayer, Magic, Combat,
Quests, Follower (`3,4,5,6,0,2,7`); outer column: Stats, Emotes, Music, Friends, Ignore, Clan,
Settings (`1,12,13,8,9,10,11`) — the `TAB_PANES` indices. Each stone runs the same
`InterfaceList.tabButton` + `selectTab` path as a game tab click. A small handle above the columns
collapses them to one button (`sideStonesHidden` in `files/config.json`). Shown only while logged
in in resizable SD; `LiteSidebar.gameRightMargin()` keeps the stones beside the dock when the
sidebar minimizes. Verified: two columns of cache icons beside the inventory panel
(`android_phase3_sidestones_open.png`); tapping Stats opened the skills panel
(`android_phase3_sidestones_stats.png`); tapping Prayer opened the prayer panel
(`android_phase3_sidestones_prayer.png`); the handle collapsed the columns to the `‹` button and
wrote `sideStonesHidden: true` (`android_phase3_sidestones_collapsed.png`); after a force-stop and
relogin only the handle was shown (`android_phase3_sidestones_restart_collapsed.png`); tapping the
handle expanded the columns again; with the sidebar minimized the stones moved right with the
game view edge (`android_phase3_sidestones_rail.png`). No crash or fatal log line. Fixed SD
(stones hidden), the 2340x1080 layout, a real phone, and the size and placement against stock
mobile (needs user check) were not verified.

**Hotkey long-press actions, added and emulator-verified (2026-12-22):** each sidebar hotkey
button now has a long-press action in `touchHotkeyLong1..5` (`GlobalConfig.TOUCH_HOTKEY_LONG_1..5`,
default `none`). Long-pressing the button vibrates and runs that action; tapping the `Hotkey N`
label opens a first dialog with `Tap action: X` and `Long-press action: Y`, then the single-choice
action list for that choice. `Hotkeys.setLongAction` saves to `files/config.json`, and
`client.mainLoad` copies `touchHotkeyLong1..5` into the live fields. Verified: tapping the Hotkey
1 label showed the actions dialog (`android_phase3_hotkey_long_dialog.png`); picking Long-press
> Camera north wrote `touchHotkeyLong1: north`; after turning the camera with a drag
(`android_phase3_hotkey_long_before.png`), long-pressing the Hotkey 1 button returned the view
north and kept the inventory tab (`android_phase3_hotkey_long_north.png`); tapping Hotkey 5 still
opened the Combat tab (`android_phase3_hotkey_long_tap_combat.png`); long-pressing Hotkey 2 (long
action `none`) did nothing. No crash or fatal log line. Fixed SD, 2340x1080, a real phone, and the
long-press action across a restart were not checked.

**Show FPS readout, added and emulator-verified (2026-12-22):** the DISPLAY section has a
`Show FPS` switch (off by default, saved as `showFps` in `files/config.json`). When on, the
top-left status pill shows a fourth item, `N FPS`, read from `GameShell.framesPerSecond` and
refreshed every second by `StatusHud`; `MainActivity` loads `showFps` from `AppConfig` at start.
Verified: switch off and pill `23:50 Wi-Fi 100%` (`android_phase3_fps_off.png`); switch on and pill
`23:50 Wi-Fi 100% 60 FPS` (`android_phase3_fps_on.png`, `showFps: true`); FPS limit set to 15 and
the pill showed `15 FPS` (`android_phase3_fps_limit_15.png`); after a force-stop and relogin the
pill still showed `15 FPS` with the switch on (`android_phase3_fps_restart.png`); switch off hid
the FPS text again (`android_phase3_fps_hidden.png`) and the config was set back to `showFps:
false`, `fpsLimit: 0`. Fixed SD, 2340x1080 and a real phone were not checked.

**Back closes open menus and tabs, added and emulator-verified (2026-12-22):** while logged in,
Android Back now follows the desktop Escape close path before it opens the exit dialog.
`MainActivity.handleBackInGame` posts a game-thread action: it closes an open right-click menu
(`closeOpenMenu`, like a tap outside it) or calls the new `EscapeClose.handleBack()` (closes an
input box, a modal interface, or returns to the inventory tab from another side tab). Only when
nothing was closed does it show the **Exit 9Lite?** dialog. `handleBack()` is `EscapeClose.handleKey`
without the chat-line typing check, because on Android the chat line is never locked and Back
hides the soft keyboard first. Verified: Hotkey 5 opened the Combat tab
(`android_phase3_back_tab_before.png`) and Back returned to the inventory tab with no dialog
(`android_phase3_back_tab_inventory.png`); Back with the inventory tab open showed the exit
dialog (`android_phase3_back_exit_dialog.png`); a long-press opened the `Choose Option` menu
(`android_phase3_back_menu_open.png`) and Back closed it without an exit dialog
(`android_phase3_back_menu_closed.png`). No crash or fatal log line. Fixed SD, 2340x1080, a real
phone, input boxes (amount/name prompts) and the world map were not checked.

**Back closes the world map; minimap tap runs the globe option, added and emulator-verified
(2026-12-22):** the world map is the top-level interface `755`, not a modal pointer, so
`EscapeClose.closeModal()` now checks `InterfaceList.topLevelInterface == 755` and runs the map's
own X button (`755/3`, option `Close`) through `MiniMenu.clickComponentFirstOption`, the same
click a tap on X sends. `ClientProt.closeWidget()` alone did not close the map. New
`InterfaceList.openWorldMap()` and `worldMapGlobe()` run the minimap globe component (`746/110`
in resizable SD, `548/66` in SD) through its own `World Map` option; `GameView.openWorldMap()`
uses it before the raw canvas click, because a raw left click at the globe point opened the
globe's `Choose Option` menu instead of the map. Verified: a single tap on the minimap opened the
world map directly (`android_phase3_worldmap_open.png`), Back closed the map and returned to the
game with no exit dialog (`android_phase3_worldmap_back_closed.png`), and the next Back moved from
the Combat tab to the inventory tab as before. No crash or fatal log line. Fixed SD, 2340x1080, a
real phone, and Back inside other top-level interfaces were not checked.

**Drag deadzone setting, added and emulator-verified (2026-12-22):** MOBILE CONTROLS has a
`Drag deadzone` slider (0 to 60 dp in steps of 2, default 0), the mobile controls deadzone
adjuster. New `GlobalConfig.TOUCH_DRAG_DEADZONE_DP` (saved as `touchDragDeadzone` in
`config.json`, clamped 0..80 at load); `TouchController` takes the screen density from `GameView`
and uses system touch slop plus the deadzone in dp before a press becomes a camera drag (below it
the release is a tap); `LiteSidebar.addSlider` now takes a label format constant (`FORMAT_DECIMAL`,
`FORMAT_MS`, `FORMAT_DP`). Verified: with deadzone 0 a 50 px drag turned the camera
(`android_phase3_deadzone_before.png`, `android_phase3_deadzone_drag_default.png`); the slider read
`Drag deadzone: 0 dp` (`android_phase3_deadzone_slider_zero.png`) and was dragged to `56 dp`
(`android_phase3_deadzone_slider_56.png`, `touchDragDeadzone: 56`); at 56 dp a 50 px drag over the
world did not turn the camera (`android_phase3_deadzone_small_drag.png`) while a 300 px drag did
(`android_phase3_deadzone_large_drag.png`); after a force-stop and relogin the slider still read
`56 dp` (`android_phase3_deadzone_restart.png`) and the config was set back to 0. Fixed SD,
2340x1080 and a real phone were not checked. Found during the test: `KeyboardInput.shouldShowForTap`
uses the fixed-SD chatbox rectangle (`0..520, 330..478`) in resizable SD too, so a tap at the
release point of a small drag at (350,400) opened the soft keyboard; not fixed here.

**Chatbox keyboard rectangle fix, added and emulator-verified (2026-12-22):** `KeyboardInput.shouldShowForTap`
no longer uses the fixed-SD chatbox rectangle (`0..520, 330..478`) in resizable SD. New
`InterfaceList.isOverChatBox(x, y)` reads the current frame's chat container bounds (`746/70`
resizable, `548/75` fixed) and returns false when the chatbox is hidden (the chat toggle or a
collapsed chat). Verified: a tap on the world at (350,400) in resizable SD walked there with no
soft keyboard (`android_phase3_chattap_world.png`); a tap on the chatbox at (200,640) opened the
soft keyboard (`android_phase3_chattap_chatbox_keyboard.png`); with chat collapsed by the toggle,
a tap at (200,640) walked there with no keyboard (`android_phase3_chattap_collapsed.png`). The
fixed-SD rectangle was not re-checked on the emulator.

**Last tab memory, added and emulator-verified (2026-12-22):** the app now remembers the side tab
last opened (desktop shell parity). `GameActions` overrides `LiteHooks.Listener.tabSelected(int)`
and saves the index as `lastTab` in `files/config.json` (`AppConfig.getInt/putInt`); `MainActivity`
calls `InterfaceList.setPreferredTab(AppConfig.getInt("lastTab", -1))` at start, so the next login
opens that tab (`assets/config.json` lists `lastTab: -1`, the inventory default). Verified: first
launch opened the inventory tab (`android_phase3_lasttab_before.png`); Hotkey 5 opened the Combat
tab (`android_phase3_lasttab_combat.png`) and wrote `lastTab: 0`; after a force-stop and relogin
the Combat tab was already open (`android_phase3_lasttab_reopen.png`). No crash or fatal log line.
Fixed SD, 2340x1080, a real phone, server-driven tab switches and a tab-button click (only the
hotkey path was tested) were not checked.

**Tap through chatbox setting, added and emulator-verified (2026-12-22):** MOBILE CONTROLS has a
`Tap through chat` switch (off by default, saved as `touchChatThrough`; `GlobalConfig.TOUCH_CHAT_THROUGH`,
`GlobalJsonConfig`, `client` copy, `assets/config.json` and `client/config.json`). With it on,
new `InterfaceList.isTapThroughChat(component)` marks the chatbox background and chat text
(interfaces 752 and 137, including the quick-chat layer `137/52`; hidden chat or setting off
returns false). `Cs1ScriptRunner.renderComponent` skips those components' menu rows and the
`Cancel` menu override, and `InterfaceList.processComponents` ignores their hover/press/click.
Text fields (type 16), buttons and components with options (dialogue choices) stay usable.
`KeyboardInput.shouldShowForTap` no longer opens the soft keyboard for a chatbox tap when the
setting is on; the HUD keyboard button still opens it. Verified: setting off, a chatbox tap at
(200,640) opened the soft keyboard (`android_phase3_chatthrough_off_keyboard.png`); the switch
showed off then on and wrote `touchChatThrough: true` (`android_phase3_chatthrough_switch_off.png`,
`android_phase3_chatthrough_switch_on.png`); with it on, the chatbox showed `Walk here` under the
pointer, a tap at (200,640) walked without a keyboard and the chatbox stayed visible
(`android_phase3_chatthrough_tap_walk.png`); the keyboard button still opened the soft keyboard
(`android_phase3_chatthrough_keyboard_button.png`); the switch was set back off
(`touchChatThrough: false`). No crash or fatal log line. Dialogue choices, buttons and text
fields inside the chatbox, the right-click menu over the chatbox, fixed SD, 2340x1080 and a real
phone were not checked.

**Sidebar minimized state memory, added and emulator-verified (2026-12-22):** the app remembers
whether the right sidebar was minimized. `LiteSidebar` starts with `open = !AppConfig.getBoolean("sidebarMinimized", false)`
and saves `!open` as `sidebarMinimized` in `files/config.json` whenever the gear or header chevron
changes it (`assets/config.json` lists `sidebarMinimized: false`, the open default). Verified:
first launch with no key opened the sidebar (`android_phase3_sidebar_open.png`); a tap on the gear
minimized it to the rail (`android_phase3_sidebar_minimized.png`, `sidebarMinimized: true`); after
a force-stop and relogin the game started with the sidebar minimized and the gear gray
(`android_phase3_sidebar_restart_minimized.png`); a tap on the gear reopened the panel and wrote
`sidebarMinimized: false` (`android_phase3_sidebar_reopened.png`). No crash or fatal log line. The
header chevron close, fixed SD, 2340x1080 and a real phone were not checked.

**Chat toggle long-press opens Report Abuse, added and emulator-verified (2026-12-22):** long
pressing the speech bubble button clicks the game's own Report Abuse chat filter button (the
`751/27` click layer, whose option is `Report Abuse`; `751/29` is only its text label). New
`InterfaceList.chatReportButton()` returns that visible component, and new
`MiniMenu.clickComponentFirstOption(component)` builds the component's own option row with
`addComponentEntries`, runs it through `doAction` (the same dispatcher a menu row uses), and
removes the temporary rows; `GameActions.reportAbuse()` calls it on the game thread from
`ChatToggleButton`'s long-click listener, which also vibrates. Verified: before the press the
chatbox was expanded (`android_phase3_chat_report_before.png`); a long press on the speech bubble
opened the game's **Report abuse** form (`android_phase3_chat_report_open.png`); Back closed the
form (`android_phase3_chat_report_closed.png`); a short tap on the bubble still collapsed the
chatbox with the orange icon (`android_phase3_chat_report_toggle_still_works.png`). No crash or
fatal log line. Fixed SD, 2340x1080, a real phone, a collapsed chatbox (the action does nothing)
and the in-form report steps were not checked.

**Chat filter picker on long-press, added and emulator-verified (2026-12-22):** a long press on a
chat filter button now opens an Android single-choice **Chat filter** list (All, Game, Public,
Private, Clan, Trade, Assist) instead of the game's `Choose Option` menu. New
`InterfaceList.chatFilterAt(x, y)` maps the canvas point to a filter index (0..6) from the `751`
layout (`CHAT_FILTER_BOXES` / `CHAT_FILTER_LAYERS` inside the frame's filter child), and
`InterfaceList.applyChatFilter(index)` runs that filter's click layer through
`MiniMenu.clickComponentFirstOption`. `TouchController.Host.onLongPressPick` lets the host take
the gesture (state `IGNORE`, no menu at the finger); `GameView.onLongPressPick` shows the dialog
and `GameActions.applyChatFilter` runs the pick on the game thread. Verified: long-press on the
Public tab at (147,709) opened the dialog with Public checked
(`android_phase3_chatfilter_before.png`, `android_phase3_chatfilter_dialog.png`); picking Clan
closed the dialog and hid the game messages (`android_phase3_chatfilter_clan_picked.png`);
long-press on the Game tab and picking All brought the game messages back
(`android_phase3_chatfilter_all_picked.png`); a long press on the world at (350,400) still opened
the game's `Choose Option` menu (`android_phase3_chatfilter_world_menu.png`). No app crash or
fatal log line. The dialog checks the pressed tab, not the active filter; Public/Private/Clan/
Trade/Assist on-off toggles, the Report button, fixed SD, 2340x1080 and a real phone were not
checked.

**Still to do in Phase 3:** the shell HUD items below (rest of the minimap controls, the remaining
popout panel pages), settings generator and plugin list page.

* Native HUD: side stones done (two columns, collapsible, 2026-12-22), hotkeys done, popout panel
  with three modes started (Status page done 2026-12-22), chat toggle + keyboard button done,
  minimap controls, status icons done, immersive landscape with insets.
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

* Foreground service done (2026-12-21, emulator verified, `android_foreground_service.png`:
  `LiteService` keeps the session alive after Home for 15 s); notification permission prompt done
  (2026-12-21, `android_notification_prompt.png`, `android_notification_shade.png`); notification icon and render suspend done
  (2026-12-21, `android_notification_icon.png`, `android_render_pause_resume.png`:
  `GameShell.run` skips `mainRedrawWrapper` while paused via `FrameHost.isRenderPaused`,
  foreground 96% -> background 7.5% emulator CPU); network proof done (2026-12-21,
  `android_network_proof.png`: app UID 10142 had one TCP socket to 10.0.2.2:43595 and no UDP);
  process-death recovery via saved account added later (2026-12-22, Account plugin with
  `Remember account`, plain text in the app's private `files/config.json`); task switcher
  swipe/clear closes the app done (2026-12-22: `LiteService.onTaskRemoved` stops the service,
  removes the notification and ends the process, `START_NOT_STICKY`; verified in game on the
  emulator, server logged `Queueing min for disconnection`);
  back button and exit confirmation done (2026-12-21, `android_exit_confirm.png`;
  keyboard-visible Back not reproduced on the emulator).
* `AudioTrack` backend done (2026-12-21, emulator verified as far as the headless emulator allows: `android_audio_game.png`, `Audio: PCM flowing` log, `dumpsys audio` shows `USAGE_GAME` 22050 Hz stereo tracks unmuted; audible output and real-device behaviour still need a phone check). Audio pauses in the background via `AudioChannel.setPaused`; sidebar AUDIO switch "Mute sound" added (`audioMuted`, default off, emulator-verified saved across restart, `android_audio_mute.png`); pitch/sound-effect playback still needs a phone check.
* Performance pass: render scaling done (2026-12-21, emulator verified, `android_render_scale_75.png`,
  `android_render_scale_50.png`): sidebar DISPLAY `Render scale` cycles 100% / 75% / 50%
  (`renderScale` in `config.json`, default 100). While Resizable SD is on, the canvas and raster
  shrink to that percent of the game view and the view scales the frame up; persisted across a
  restart. FPS caps already exist. CPU use and battery still need a real-device measurement (user
  check). Cache check/download progress UI done (2026-12-21, emulator verified with the server
  off so the first-run loading state stayed on screen, `android_cache_progress.png`): the black
  gameState 0 loading screen now shows the status sentence (e.g. `CANNOT REACH SERVER. RETRYING...`)
  and the percentage (`12%`) in small bitmap glyphs above the red bar, since the game fonts are not
  loaded yet at that point (the title loading screen
  already shows its own text, e.g. `Loading interfaces - 80%`).
* Tall phone aspect check done (2026-12-21, emulator at 2340x1080, density 420, `-skin 2340x1080`,
  `android_tall_phone_sidebar.png`, `android_tall_phone_render_scale_75.png`,
  `android_tall_phone_sidebar_minimized.png`): login works, the game fills the area beside the
  sidebar (canvas 1620x1080), the sidebar has correct width and readable rows, Render scale
  cycles 100% -> 75% -> 50% -> 100% by touch, and the rail gear minimizes to a 44dp rail with
  the game at 2224x1080. No layout fix was needed. A real screen cutout/notch and 6-7" phones
  still need a phone check (emulator has no cutout). A runtime `wm size 2400x1080` override did
  not accept touches on the title screen, so the check uses the emulator `-skin` option instead.
* Network proof: capture traffic (emulator `tcpdump` or a proxy/logcat) showing only the game
  server's 43594/43595 connections. Record in `docs/PROGRESS.md`.
* Exit doc written: `docs/README_ANDROID.md` (2026-12-21; install, server address, controls,
  settings, background service, known issues); `docs/THIRD_PARTY.md` updated for anything newly
  copied. Remaining before exit: real-phone check and performance pass.

### Android Phase 6 - HD on GLES (separate approval and go/no-go)

* Feasibility note written: `docs/ANDROID_HD_PLAN.md` (2026-12-21). It records the 26 shared
  HD files, the 98 GL2 calls and the three options (GLES 3 shader port, GL2 shim, SD only).
  No renderer code is written yet; GPU/HD stay off.
* Map each GL2 feature used by `GlRenderer`,
  `GlModel`, `GlTile`, material renderers and `SceneGraph` to a GLES 3 equivalent; list what
  breaks (display lists, `glBegin`, fixed state, ARB liquid program).
* Spike done (2026-12-21, go on the emulator): `GlesProbeActivity` gets a GLES 3.1
  context (ANGLE/SwiftShader), compiles GLSL ES 3.00 shaders, draws one lit textured
  cube with fog, no GL errors (`android_gles_spike.png`). Step 2 done (2026-12-21, go):
  `GlesMeshProbeActivity` draws a real 1707-triangle scenery `SoftwareModel` from the live
  scene through GLES 3 shaders, no GL errors (`android_gles_mesh_spike.png`). Step 3 done
  (2026-12-21, go): real cache texture (id 8, 128 px) loaded through the texture provider
  and drawn on a textured tree mesh with planar UVs (`android_gles_textured_spike.png`); no
  terrain or multi-texture materials yet. Next: terrain tiles and material combine in GLES.
* Spike 17 done (2026-12-21): the live camera probe recomputes the view from `Camera` every frame
  (`liveCamera followFrames=60` logged, no crash); the exported window is still fixed at start.
* Spike 16 done (2026-12-21): probe follows the live player camera once (`--ez liveCamera true`):
  window centred on the player's tile/plane, view from `Camera.render*` to `Camera.cameraX/Y`,
  up (0,-1,0); right-side-up terrain view with fog at the horizon (`android_gles_live_camera_spike.png`).
* Spike 15 done (2026-12-21): probe camera pulled back (`--ez fogView true`) so the real fog
  range is crossed; far terrain fades to the fog colour (`android_gles_scene_fog_view_spike.png`).
* Spike 14 done (2026-12-21): HD dynamic point lights in the GLES probe via `LightsExport`
  (4 nearest map lights, additive lighting with quadratic attenuation, no GL errors,
  `android_gles_dynamic_lights_spike.png`); SD unchanged. Then full SD-parity HD, then
  MSAA / anisotropy / vsync settings in Graphics.
* Exit: HD playable on a device; SD fallback unchanged.

### Android Phase 7 - Release packaging

* Release APK build done (2026-12-21, emulator verified, `android_release_apk_title.png`):
  `android/app/build.gradle` now has an optional `android/keystore.properties` signing config
  (storeFile/storePassword/keyAlias/keyPassword), falls back to the debug key when that file is
  absent, and `assembleRelease` copies `9Lite-1.2.0-android-release.apk` to the repository root
  (same 1.2.0 version as the desktop build). `apksigner verify` passes; the APK is not debuggable
  (`pkgFlags` has no DEBUGGABLE), installs over the debug build and reaches the title screen.
  ABI split is not needed: the app contains no native `.so` libraries, so one universal APK
  covers arm64 and x86_64.
* Sideload instructions, no store listing; licence/credits screen done (2026-12-21, emulator verified,
  `android_about_sidebar.png`, `android_about_dialog.png`): sidebar ABOUT section shows
  `9Lite 1.2.0 (Android)` (from the package version) and a `Licences and credits` button that opens a
  scrollable `About 9Lite` dialog (AGPL v3 source licence, no game cache/Jagex artwork shipped,
  Jagex trademark note, pointer to `docs/THIRD_PARTY.md` for RuneLite BSD 2-Clause notices).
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
