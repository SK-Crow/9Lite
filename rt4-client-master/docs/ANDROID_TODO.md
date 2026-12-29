# Android todo list

This file is the Android-only work list. Last updated 2026-12-24.

The Android app is the real desktop 9Lite client (real shell and plugins) on an
embedded bionic OpenJDK JVM with Caciocavallo. It lives in `android/`.

All Android-only panel bridge code lives in `android/shim/src/` and is
compiled only into `9lite-android-shim.jar`, which is packaged only in the
APK. The shared `shell/` sources are at HEAD and the desktop `shell.jar` has
no Android panel classes.

Native plugin panel screens (NotesActivity, CommandsActivity, DropsActivity,
SlayerActivity, XpTrackerActivity, ShopActivity, HunterActivity, TrackerActivity,
LootActivity, QuestActivity and the MobilePanels/MobileLoot/MobileQuest/
XpTrackerMobile shim helpers) were removed at the owner's request. They were
fabricated screens that copied plugin panels. The native plugin list/settings
screen (`PluginsActivity`), its `ControlClient` settings requests and the
`LiteMobileBridge` control commands were also removed. The "Plugins & settings"
menu item now calls `SidebarTabOpener` in the shim and opens the real Swing
Plugins panel in the client sidebar. No native replacement screens exist. The
Route B sections below are kept as history only.

Other plugin screenshots: `docs/screenshots/android-real-plugins-panel.png`
(real Swing Plugins list) and `android-real-camera-settings.png` (real Camera
settings card).

`android/tools/sync-android-runtime.sh` builds the desktop runtime
(`:shell:stageAppImageRuntime`), stages the desktop runtime jars into the APK
assets, strips the desktop-only BigBeefDick plugin classes/resources and bot
self-tests from the Android copy of `shell.jar` (the desktop staged shell jar is
unchanged), rebuilds the shim, copies the shim jars, and refreshes the asset
version marker from the staged content. The Android Gradle build runs this
script automatically before every APK build (`syncDesktopRuntime`, a dependency
of `preBuild`), so an Android build now picks up the current desktop code with
no separate sync step. The Android Plugins list shows 69 plugins and no
BigBeefDick.

Item 1 (real-phone testing) was removed at the owner's request: the owner tests
on their own phone. Everything below was checked on the x86_64 API 34 emulator
(`lite_api34`, 1280x720, density 420) unless it says otherwise.

The remaining phone checks are listed in `docs/ANDROID_PHONE_CHECK.md`.

## Already done (verified on the emulator unless noted)

* Embedded JVM, Caciocavallo off-screen AWT, frame bridge and frame view.
* Both ABIs (`arm64-v8a`, `x86_64`), JRE ZIPs, icon, fast first-launch unpack.
* First-run server address dialog; address written to `run/config.json`.
* SD mode in fixed and resizable sizes; HD mode with GL4ES (login and world).
* Game audio through `AudioTrack` (streams opened, no underruns).
* Login, character design, tutorial world, tap-to-walk, camera drag,
  long-press right-click menu, pinch zoom.
* Interaction highlights and filled red/yellow tap circles (OSRS Mobile style), now drawn only by the APK shim (`MobileTouchFeedback`); the desktop client no longer has them.
* Soft keyboard on the login form and on Swing text fields; game view shrinks.
* Plugin list search and plugin settings on Android.
* APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0.apk` (versionCode 5,
  versionName 1.4.0; signed with the local release key, not the debug key;
  75,437,530 bytes, md5 `2b2688c691020edd4f34682028450d60`). Emulator APK:
  `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0-x86_64.apk`
  (76,052,258 bytes, md5 `a6aba280deb55ea1384968ac06b15f08`).

## Done in this round (2-11)

### 2. Scroll interface lists on touch

* [x] `FrameView` has a two-finger drag scroll gesture: the first movement
  after the second finger decides between pinch zoom (finger distance changes)
  and scroll (midpoint moves). Scroll sends wheel notches through the existing
  1007 message; drag up scrolls the list down (about 24 dp per notch). Pinch
  zoom is unchanged.
* [x] 9Lite sidebar panels (plugin list and plugin settings) now scroll: Cacio
  delivered wheel events to the game canvas even over the Swing sidebar, so
  `SidebarScroll` scrolls the sidebar `JScrollPane` under the point and the
  input server swallows that notch. Checked on the Configuration panel:
  scrolled from "Window size" down to "Outline infobox text" (screenshots
  `android-config-scroll-before/after.png`).
* [x] Game canvas wheel path: the same gesture produced wheel events read by
  the client (`Wheel: read 1`), and over the world it zoomed the camera
  (1.32 -> 1.52 in the log, `mouseWheelZoom` is true). Interfaces that use the
  client's list/scroll scripts (bank, shop, quest list, settings) take the same
  wheel path; they were not all opened by hand on the emulator this round.
* [x] Chat back-log: the two-finger drag over the chatbox scrolls the chat
  history. `InterfaceList.scrollChatBox` finds the scrollable chatbox component
  (interface 137 component 56) and moves `scrollY`; the input server routes a
  wheel notch over the chatbox there instead of Cacio, because the chatbox
  script otherwise swallowed the notch without moving the history. Drag down
  shows older lines, drag up returns to the newest; checked with ten messages
  (scrollbar `y=85 -> 40 -> 0 -> 45 -> 85`, screenshots
  `android-chat-scroll-older.png` / `android-chat-scroll-latest.png`).
* [x] Chat scrollbar touch: the chat scrollbar is drawn by the chat script
  (interface 137 child 57), so the client's native scrollbar code never sees
  it and single-finger taps did nothing. `InterfaceList.chatScrollbarBounds()`,
  `chatScrollbarTap()` and `chatScrollbarDrag()` now map the bar (16 px wide,
  at the right edge of the chatbox) to the chat history `scrollY`, and
  `InputServer` routes left taps and the middle-button drag that `FrameView`
  sends for a drag when they start on the bar. Verified on the 1280x720
  emulator in fixed SD with 12 chat lines (scrollY 113, 8 lines visible):
  top arrow tap -> 68 -> history moved from `z5..z12` to `z2..z9`; bottom
  arrow tap -> back to 113 and `z5..z12`; track tap jumped to older lines;
  a drag on the bar swept scrollY (99 -> 80 -> ...) and showed the oldest
  lines. No exception. Resizable SD also checked (`resizableSd: true`): the bar moved
  to the right edge of the wider chatbox; taps at screen (604,540) and
  (604,655) moved scrollY 113 -> 68 -> 113 and the history went `r5..r12` ->
  `r2..r9` -> `r5..r12`.

### 3. Open the soft keyboard in game (chat and text fields)

* [x] On-screen menu button ("☰ Menu", now placed inside the Configuration tab
  by the Android-only shim and absent from the desktop build) with
  "Chat / keyboard". It
  sends Enter (the Key Remapping unlock) and opens the soft keyboard; typed
  text appears in the chat line and Enter sends it. Verified with `tutbot1`:
  typed `hello` appeared as `Tutbot1: hello` in the chat history, and the
  keyboard closed by itself after the message was sent.
* [x] The shim's `KeyboardBridge` now follows the canvas text state about five
  times a second: the keyboard opens while the chat line is unlocked or a game
  dialog text field is showing (amount box, GE search, quick chat), and closes
  when that state ends. Login form and Swing text fields keep working.
* [x] "Paste from clipboard" menu item sends the clipboard text to the chat
  line (or the open field). Not exercised on the emulator (no clipboard text
  was set).
* [x] Enter, Backspace, Escape and Space keys are forwarded; the hidden
  EditText now drops focus when the keyboard closes, so hardware keys go to
  the game path again.
* [x] Fixed the fresh-install "Please Log In" form keyboard problem:
  `KeyboardBridge` now opens the soft keyboard on a canvas tap only when the
  tap is inside the username or password row (rows found from the visible
  "Username:", "Password:" and "Log In" components and their parent chain).
  Tapping the Log In or Main Menu button no longer reopens the keyboard, and
  Back hides it. Verified on the emulator from cleared app data: tap Log In on
  the title -> keyboard opens by itself -> Back hides it (`mInputShown=false`)
  -> tap Log In at screen (610,461) stays on the full form with the keyboard
  closed -> tap the username box (610,326) and password box (610,410) each
  open the keyboard -> typed `tutbot1` / `pass123` -> Back -> tap Log In
  (610,461) sent the login with no keyboard reopen -> "Click Here To Play"
  -> world 3086,3226. Needs a real-phone check.

### 4. Background and lifecycle

* [x] `GameService` foreground service with an ongoing "9Lite - The game is
  running" notification (specialUse type, `FOREGROUND_SERVICE` and
  `FOREGROUND_SERVICE_SPECIAL_USE`). `dumpsys activity services` shows
  `isForeground=true`.
* [x] `MainActivity.onPause`/`onResume` pause and resume the frame reader, so
  the view is not redrawn in the background while the JVM keeps running.
* [x] Back key: hides the soft keyboard when it is open; when the keyboard is
  closed it does nothing, so the game stays in front (the old
  `moveTaskToBack` was removed). Home still backgrounds the task.
* [x] Home/background return: Home key put the launcher in front while
  `GameService` stayed `isForeground=true`; starting `MainActivity` brought the
  same task back with the character still in the world, chat history kept and
  frames updating.
* [x] Screen lock: power key (`mWakefulness=Asleep`), wake, swipe unlock ->
  `MainActivity` resumed, frames updating, still in the world, no exception.
* [x] Process death: `am kill` could not kill the app while the foreground
  service was active (process stayed alive); `su 0 kill -9 <pid>` killed it
  (process and service gone), then starting the app created a new process,
  booted to the title screen with no stale-state error, `GameService` became
  foreground again, and Log In -> Click Here To Play reached world 3086,3226
  again. A force-stopped/killed app always returns to the title (the world
  session is not restored).

### 5. Server address and settings on the phone

* [x] "Change server address" in the menu: dialog prefilled with the current
  host (screenshot `android-server-dialog.png`), normalizes and saves it to
  SharedPreferences and `run/config.json`, then offers "Restart now".
  `RestartActivity` (own process, `:restart`) relaunches the game after the old
  process exits; an alarm PendingIntent was blocked by Android 14 background
  start rules (`BAL_BLOCK`). Verified end to end: saved `127.0.0.1`, tapped
  "Restart now", old PID ended, new PID started, fresh title connected to
  `127.0.0.1:43595` and logged in.
* [x] Server-address dialogs and the landscape keyboard: the EditTexts in both
  dialogs now set `IME_FLAG_NO_EXTRACT_UI`, so the keyboard no longer replaces
  the dialog with its fullscreen extract view (the field and dialog stayed
  visible). The Save/Cancel row is still behind the keyboard while it is open,
  so the fields use `IME_ACTION_DONE` and the keyboard's Done / Enter now runs
  Connect (first run) or Save (change server); the labels say so. Verified on
  the emulator from cleared data: first-run dialog, type `127.0.0.1`, Done ->
  dialog closed, `run/config.json` saved `127.0.0.1`, fresh title loaded with
  no exception. Change server: tap field, keyboard up, dialog stays, Enter ->
  saved and "Server address saved" (Restart now / Later) shown. The dialog
  labels were shortened to one line ("Server address (host name or IP):")
  with less padding: on a small 960x540 screen the old long label pushed the
  address field out of the dialog; after the change title, one-line label,
  address field and Connect are all visible at 960x540, and the keyboard still
  leaves the field visible.
* [x] `AssetInstaller` now keeps `run/9lite-config.json` across runtime updates
  (the run folder is re-unpacked on version changes). The saved account and
  graphics/plugin settings survived every asset update this round, and
  `litetest01`/`tutbot1` logged in with the saved account after each update.

### 6. Screen layout and scaling

* [x] Layout checked on the 1280x720 emulator in resizable SD: login, world,
  keyboard shrink (game view scales to the area above the keyboard), sidebar
  open/closed, dialogs.
* [x] Cutout test on the emulator with the `tall` cutout overlay (top-centre
  notch, 96 px deep) and the `1600x720` (20:9) size override. Found and fixed:
  the legacy `systemUiVisibility` flags left the window below the cutout
  (`frame=[0,96][1280,720]`, black top strip) because in landscape a top cutout
  is on a long edge and `shortEdges` does not cover it. `applyFullscreen()` in
  `MainActivity` now uses `setDecorFitsSystemWindows(false)`, cutout mode
  `ALWAYS` (API 30+) and `WindowInsetsController.hide(systemBars())`; the
  window is full `[0,0][1280,720]`. `virtualScreenSize()` now uses
  `getMaximumWindowMetrics()` so the virtual frame is the full `1067x600`
  instead of a stretched `1231x600`. The "☰" button moves below a top cutout
  (and stays at its old spot when the cutout is not on the top edge).
  Verified at 1280x720 with the cutout: title, Log In, welcome screen, world
  3086,3226, and side-by-side 9Lite sidebar all render; the menu opens at
  (640,150).
* [x] Aspect ratio check: `wm size 1600x720` with the cutout -> full window
  `[0,0][1600,720]`, virtual `1333x600`, SD title, welcome screen and world
  3086,3226 render and accept input; sidebar and chat sit correctly.
* [x] Reset (`wm size reset`, cutout overlay off) and re-checked 1280x720:
  window full, virtual `1067x600`, login reached world 3086,3226.
* Not checked: a real notch position/size, multi-window, the 242 px sidebar
  share on a small portrait-width screen, rotation (landscape is locked).

### 7. Touch feel

* [x] Tap delay 80 ms, drag slop 12 px, long-press 500 ms re-checked on the
  emulator (tap-to-walk, long-press context menu, two-finger scroll/pinch).
* [x] Double-tap on the game view toggles Run (OSRS Mobile parity). The first
  tap walks as usual; a second tap within 350 ms and 48 virtual px does not
  click the game and sends the run orb button click instead (the run orb is
  child 1 of interface 750; 2009scape's listener for interface 750 calls
  `player.settings.toggleRun()`). Double taps on the minimap, chatbox, or any
  clickable interface part (inventory, settings, bank) stay two normal clicks.
  Verified on the emulator in a fixed SD world (screen 500,320) and resizable
  SD (screen 350,250): `jvm.log` showed `Double-tap run: orb 750/1 op Turn run
  mode off` then `Turn run mode on` on the next double tap, so the server varp
  changed both ways; double-tap on the resizable inventory (screen 1050,450)
  and fixed inventory (900,300) did not toggle. Code: `DoubleTapRun.java`,
  `InterfaceList.liteClickableUnderPointer`, `InputServer.java`.
* `touchChatThrough` stays a `run/config.json` option (currently false).

### 8. HD on real hardware

* Not re-run on real hardware (owner tests on the phone).
* Emulator check (default fixed SD title, `resizableSd: false`): tap HD at the
  SD title (screen 684,360) -> the game shows "Your display has been changed.
  Do you want to keep this setting? Yes / No" with a 10-second countdown ->
  tap Yes at screen (565,476) -> HD stays on (`GPU: Android GL ready,
  1036x600`, GL4ES/ANGLE SwiftShader, MSAA 4x) -> Log In (630,275) -> Click
  Here To Play (620,474) -> logged in at world 3086,3226 in HD. Frames kept
  advancing (frames file changing, no pump stall or exception), the native
  menu opens at (640,78), the HD world renders and walking works. Screenshot:
  `docs/screenshots/android-hd-world.png`.
* Earlier failed taps on Yes were a few pixels off the text (the clickable
  "Yes" span is about 30x20 px at screen 550-580 x 468-484). The confirmation
  dialog itself works. With the 9Lite setting `resizableSd` on, the SD title
  uses the larger resizable layout (HD located at 680,408) and switching to
  HD starts the renderer directly without that prompt.
* Display mode switch back (emulator, release x86_64 APK): fixed SD title ->
  tap HD (684,358) -> the change dialog has a 10-second countdown (`Reverting
  in 9 seconds...`); tapping Yes at (569,476) in time kept HD on, and the
  title then showed the HD button ticked. Tapping SD at (555,421) on the HD
  title switched straight back to SD with no prompt (SD ticked). Tapping Log In
  then auto-logged the saved account back into the resizable SD world
  (tutbot1, world 3086,3226). If the countdown runs out the change is
  cancelled and a "Continue" button (640,544) returns to the title.
* Still not run on a real phone (owner tests there).
* The native menu button is now the Android-only "☰ Menu" row at the top of
  the Configuration tab (no floating button over the game); tapping the
  Configuration panel's "Game size" field focuses it and opens the soft
  keyboard, which shrinks the Android view as designed.
* The canvas-replacement deadlock fix also covers display-mode switches (the
  sidebar resize triggered the same canvas replace path).

### 9. Performance, heat and size

* [x] Emulator measurements (x86_64 API 34, guest software GL; these numbers
  are not phone numbers):
  * SD world: 62 fps (frames.bin sequence 5081 -> 5708 in 10.1 s), 90% of one
    CPU core (911 ticks at 100 Hz), 369 MB PSS / 488 MB RSS, 70 threads.
  * HD world: 11 fps (sequence 3201 -> 3315 in 10.1 s), 1.2 CPU cores (1247
    ticks), 446 MB PSS / 566 MB RSS, 69 threads. HD runs on ANGLE SwiftShader
    (software GL) in the emulator, so fps and CPU will be much better on a
    real GPU phone.
  * JVM settings: `-Xms128m -Xmx512m` (MainActivity). Memory use is close to
    the heap cap in HD, but no out-of-memory error was seen.
  * Heat cannot be measured on the emulator: needs a real-phone check.
* [x] APK split per ABI: `android/app/build.gradle` now has two product
  flavors, `arm64` (arm64-v8a) and `x86` (x86_64); each APK carries only its
  own native libraries and its own JRE zip (the JRE zips moved to
  `app/src/arm64/assets/jvm/` and `app/src/x86/assets/jvm/`).
  * Phone APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0.apk`
    (arm64), 73.7 MB, md5 `27f34e7f98aeaed76c111b2f0ec1b1a9`.
  * Emulator APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0-x86_64.apk`,
    74.3 MB, md5 `e3683b263cc139bb865d7bcbf55559f8`.
  * Size went from 121.2 MB (both ABIs) to about 74 MB per APK.
  * Build commands: `:app:assembleArm64Release` and `:app:assembleX86Release`
    (debug builds: `:app:assembleArm64Debug` / `:app:assembleX86Debug`).
  * Removed the unused non-Android JOGL/GlueGen native jars (linux-i586,
    macosx, windows) from the Android assets (about 1.1 MB saved).
  * Verified the x86 APK on the emulator from a clean uninstall: first start
    asked for the server address, extracted the single JRE zip, title loaded,
    and login into world 3086,3226 worked. The arm64 APK was built but not
    installed on a phone (owner tests there).
* [x] Release signing: a local RSA 3072 release key was generated with
  `keytool` (`CN=9Lite`, alias `9lite`, valid 10000 days) and stored outside
  git: `android/keystore/9lite-release.jks` plus `android/keystore.properties`
  (both ignored by `android/.gitignore`; keep a backup of both files).
  `android/app/build.gradle` loads the properties when present and signs the
  `release` build type with them (`minifyEnabled false`). Both release APKs
  build and verify with `apksigner` (v2 signature; certificate SHA-256
  `76d53c4eacd45f722d79342e2c911ad8bf0b1312df918c214f58c8e8cf45497a`).
  The x86_64 release APK was installed fresh on the emulator: first-run
  dialog -> `127.0.0.1` -> Done -> Change server -> Save -> Restart now ->
  title -> Log In -> new account `reltest1` -> tutorial world (resizable SD);
  `dumpsys package` shows no DEBUGGABLE flag. The arm64 APK was built and
  `apksigner`-verified but not installed on a phone.
  Note: the old debug-signed APK has a different key, so the phone must
  uninstall the old app before installing this one (app data, including the
  saved account and `run/config.json`, is erased). Later release builds with
  this key install over each other normally.

### 10. Diagnostics and polish

* [x] "View log" shows the tail of `jvm.log` in a scrollable, selectable
  dialog (screenshot `android-log-dialog.png`); "Share log" sends the tail
  through Android's text share chooser.
* [x] Copy/paste: "Paste from clipboard" exists in the menu; copying from the
  game (hidden EditText has no visible selection) is not offered yet. Paste
  from clipboard verified on the emulator: copied `tempclip` in the Change
  server address field (Ctrl+A, Ctrl+C), cancelled the dialog, opened the menu
  with chat closed and tapped "Paste from clipboard" -> the menu sent Enter
  (chat unlocked, keyboard opened), typed the clipboard text into the chat
  line (`Tutbot1: tempclip` visible after Back), and Enter sent it
  (`Tutbot1: Tempclip` in the chat history). An earlier attempt with the
  in-chat `copytest` copy showed the clipboard was empty then (nothing
  inserted); copying from the hidden chat EditText is not part of this
  feature.
* [x] First-run dialog checked from cleared app data on the 1280x720 emulator
  and at `wm size 960x540`: at 1280x720 Connect is visible before the keyboard;
  tapping the field opens the keyboard and the dialog stays above it (no
  extract view); typing the address and pressing Done saved `127.0.0.1` and
  booted to the title screen. At 960x540 the shortened dialog shows the label,
  field and Connect; with the keyboard up the dialog stays and the field stays
  visible.
* [x] No-network behaviour: airplane mode on, cleared app data, default
  `play.2009scape.org` -> Done starts the boot, the title screen shows the
  "Cannot reach the update server at play.2009scape.org - is it running?"
  dialog (with a Close button and a note that the client keeps retrying), and
  `jvm.log` prints the same message with `error_game_js5connect`. Recovery while
  still offline: menu -> Change server address -> field, keyboard, delete,
  type `127.0.0.1`, Done -> saved -> "Restart now" -> new process reached the
  local title screen (`Pos: player world 23,23`) with no error.
* [x] Screenshots added to `docs/screenshots/`: `android-title.png`,
  `android-menu.png`, `android-chat-keyboard.png`, `android-chat-sent.png`,
  `android-config-scroll-before.png`, `android-config-scroll-after.png`,
  `android-server-dialog.png`, `android-log-dialog.png`.

### 11. Known small gaps

* Scroll wheel zoom in `FrameView`: two-finger drag now sends the wheel
  notches; over the world with `mouseWheelZoom` true it zooms the camera, over
  an interface/sidebar it scrolls. Pinch zoom is unchanged.
* In one-button mouse mode, a tap with more than two options opens the context
  menu. This is the client's normal one-button behaviour, not an Android bug.
* [x] Removed the unused `tar.xz` helpers from `AssetInstaller`.
* [x] Desktop dry run (`android/dev/run-shim-desktop.sh`) fixed a missing
  `ANDROID` variable and re-run: the shim starts, loads config, publishes
  frames, then the host JDK 17 crashes in `sun.awt.X11FontManager` font-path
  lookup (`libawt_xawt.so` segfault) under `tools/vx` while the loading bar
  renders; not an Android/shim error (host font environment).
* [x] Fixed a canvas-replace deadlock seen when opening the Configuration
  panel: `GameShell.addCanvas` removed the old canvas from the game thread and
  its Cacio peer dispose waited for the EDT while the EDT was blocked in
  `Container.dispatchEventImpl`; the old canvas is now removed on the EDT.
  A stall watchdog in `CacioFix` printed the thread dump that found it.

### 12. Later (optional)

- [x] Route B first step: native plugin list and settings screens over the real
  JVM (see `docs/ANDROID_PLAN.md`). The Configuration tab's "☰ Menu" now ends
  with "Plugins & settings" and opens `PluginsActivity`: a searchable native list of all real
  plugins with ON/OFF toggles, and a settings page per plugin generated from
  the real `@ConfigItem` / `@ConfigSection` metadata (bool, int, double,
  string, enum, colour, dimension; keybinds shown read-only; "Reset to
  defaults" for `ResettableConfig` plugins). The shell exposes the live
  `LitePluginManager` and `ConfigManager` through
  `net.runelite.client.ui.LiteMobileBridge`, and the shim's `ControlServer`
  serves it on loopback port 39313 (`-D9lite.android.control=`, next to input
  39311 and audio 39312). Verified on the 1280x720 emulator (debug and release
  x86_64 APKs): 70 plugins listed, Camera speed saved as `2.5` / `1.5`,
  Mouse wheel zoom off, GPU Anti-aliasing `MSAA_8`, Reset to defaults cleared
  the graphics values, Camera plugin disabled and re-enabled, Anti Drag
  enabled (`liteplugins.antiDrag`). Menu rows moved up with the extra item:
  Chat 640,258 / Paste 640,322 / Change server 640,386 / View log 640,450 /
  Share log 640,514 / Plugins & settings 640,578. Screenshots:
  the old native plugin screens (removed; now use the real Swing panel). Not checked: colour/dimension/string edits
  by hand, and a real phone.
- [x] Route B panels step 1: native Notes panel. The Notes plugin's detail
  page now has an "Open Notes" button (shown when the real NotesPanel exists)
  that opens `NotesActivity`: a full-screen native editor with Back and Save.
  The bridge gained `getNativePanel("notes")` (`panel` control command) and
  `saveNotes` (`saveNotes` control command). Saving writes through the real
  `NotesPlugin.getPanel()` editor and calls `panel.save()`, so the Swing panel
  and the `notes.notesData` config value stay equal and disabling the Notes
  plugin cannot write an old copy back over the phone's text. Verified on the
  release x86_64 APK on the 1280x720 emulator: typed `Buy runes today`, Save ->
  bridge returned the text; disabled and re-enabled Notes through the bridge
  -> text stayed; added ` + second line` and tapped Back -> saved; reinstalled
  the final clean APK and restarted -> bridge returned
  `Buy runes today + second line`. Screenshots:
  `docs/screenshots/android-notes-detail.png`, `android-notes-panel.png`.
  Not checked: real phone; newline keys and very long notes.
- [x] Route B panels step 2: native Commands panel. The Commands plugin detail
  page has an "Open Commands" button when the plugin is on; it opens
  `CommandsActivity` with a command field and Send button plus the 58 `::to`
  teleport buttons from the real `TeleportData` list (two columns). The bridge
  gained `getNativePanel("commands")` (options list) and `sendCommand`, which
  calls the real `CommandPlugin.send` on the client's next game tick and
  refuses while the Commands plugin is off. Verified on the release x86_64 APK
  on the 1280x720 emulator, logged in as `tutbot1`: bridge returned
  `panelType commands` with 58 options and `sendCommand` was refused while the
  plugin was off; turned Commands on in the Plugins list, opened Commands,
  typed `to lumbridge` and pressed Send -> status `Queued ::to lumbridge` ->
  closed the screen and the world moved from the tutorial shore to the
  Lumbridge courtyard; tapped the Al Kharid teleport button -> status
  `Queued ::to al kharid` -> world showed the Al Kharid desert palace.
  Screenshot: `docs/screenshots/android-commands-panel.png`. Not checked: real
  phone.
- [x] Route B panels step 3: native Drops panel. The Drops plugin detail page
  has an "Open Drops" button; it opens `DropsActivity` with a search box, the
  NPC match list (up to 12 names with drop counts, tap one to open its table)
  and the drop rows (amount x item, Always / 1/N rate, green always drops, gold
  rare drops, charm prefix). The bridge gained `getNativePanel("drops")` and
  `searchDrops(query)` (`drops` control command), which uses the real
  `DropsData.search` / `forName` tables, `ObjTypeList` item names and the real
  `DropsConfig.showAlwaysDrops` setting. Verified on the release x86_64 APK on
  the 1280x720 emulator: bridge returned `panelType drops`; `Goblin` gave
  `Goblin - 42 drops` starting `1 x Bones` / `Always`; `drag` gave
  `15 NPCs match.` with `Baby black dragon` etc.; tapping `Baby blue dragon`
  showed `Baby blue dragon - 1 drop` (`1 x Babydragon bones`); `zzzz` gave
  `No NPC with that name.`; setting `showAlwaysDrops` false through the bridge
  changed Goblin to `41 drops` starting `5 x Coins`, and true restored 42 with
  Bones first. Screenshot: `docs/screenshots/android-drops-panel.png`. Not
  checked: real phone.
- [x] Route B panels step 4: native Slayer panel. The Slayer plugin detail
  page has an "Open Slayer" button; it opens `SlayerActivity` with the task
  name and remaining count, the account-points note, and the Points, Task
  streak and Tasks completed boxes. The screen refreshes every 2 seconds while
  open. The bridge gained `getNativePanel("slayer")` and `getSlayer()`
  (`slayer` control command), which reads the real `SlayerData` varp 2502 and
  the real `SlayerPlugin` counters. Verified on the release x86_64 APK on the
  emulator with `tutbot1` logged in and a task set through the server command
  `::setslayertask 100 7`: bridge returned `hasTask true`, `task Goblins`,
  `remaining 7`; the screen showed `Slayer task`, `Goblins`,
  `Remaining: 7`, `Points are not yet enabled for this account.`, `Progress`,
  `Points`, `Task streak`; after `::setslayertask 100 3` the open screen
  changed to `Remaining: 3` by itself. With no task the screen showed
  `No Slayer task.` Screenshot: `docs/screenshots/android-slayer-panel.png`.
  Not checked: real phone, completion chat lines filling the counters.
- [x] Route B panels step 5: native XP Tracker panel. The XP Tracker plugin
  detail page has an "Open XP Tracker" button; it opens `XpTrackerActivity`
  with the overall `Gained` / `Per hour` box (shown once XP is seen), one card
  per trained skill with the skill name, paused marker, progress bar (level
  labels and the configured bar label, 200M at the cap), and the four
  configured stat labels and values in a 2x2 grid. The screen refreshes every
  2 seconds while open. The bridge gained `getNativePanel("xptracker")` and
  `getXpTracker()` (`xptracker` control command). A new
  `XpTrackerMobile.export` method formats the real `XpTrackerPlugin`
  snapshots with the real `XpPanelLabel`, `XpProgressBarLabel` and
  `XpTrackerConfig` settings. Verified on the release x86_64 APK on the
  emulator with `tutbot1` logged in: at the title the bridge returned
  `any false` and no rows; after `::addxp attack 5000` the bridge returned
  `gained 5000`, `perHour 300K`, and an Attack row (`Lvl. 23` to `Lvl. 24`,
  `89.68%`, `XP Gained 5000`, `XP Left 76`, `XP/hr 300K`, `Kills N/A`), and
  the screen showed those values; after `::addxp strength 1200` and
  `::addxp attack 200` the open screen showed `Gained: 6400` and both the
  Attack and Strength cards by itself. Setting `xpPanelLabel1` to
  `TIME_TO_LEVEL` through the bridge changed the screen label to `TTL` with
  times (`00:08`, `00:07`); setting it back restored `XP Gained`.
  Screenshot: `docs/screenshots/android-xptracker-panel.png`. Not checked:
  real phone, the empty-screen text on the emulator, goals and pause/reset
  actions (the desktop panel has them; the native screen does not).
- [x] Route B panels step 6: native Shop Stock panel. The Shop Stock plugin
  detail page has an "Open Shop Stock" button; it opens `ShopActivity` with a
  shop name search box, an item name filter box, the hint line, shop match
  rows (tap one to open its stock), and stock rows (item name and
  `N in stock - price`; `Currency` in gold for non-coin shops). The bridge
  gained `getNativePanel("shop")` and `searchShop(query, filter)` (`shop`
  control command), which uses the real `ShopData`, `ItemPrices`, client cache
  item names and `ShopConfig.showPrices`, with the same matching, caps (12
  shops, 60 stock rows) and coin formatting as `ShopPanel`. Verified on the
  release x86_64 APK on the emulator: bridge returned `panelType shop`;
  `Sword` gave `2 shops match.` with `Varrock Sword Shop` (18 items) and
  `Jukat's Dragon Sword Shop` (2 items); tapping `Varrock Sword Shop` opened
  its stock (`Bronze sword` / `10 in stock - 16`, `Iron sword` / `55`,
  `Steel sword` / `195`); filtering by `steel` left three rows (`Steel sword`,
  `Steel longsword`, `Steel dagger`); filtering by `rune` showed
  `Varrock Sword Shop - no item name matches "rune"`; clearing the filter
  restored the full stock; turning `showPrices` off through the bridge removed
  the prices (`30 in stock`), and on restored them; `Tzhaar-mej-roh's Rune
  Store` ended with `Currency` / `Tokkul` in gold; `zzzz` gave
  `No shop with that name.` Screenshot: `docs/screenshots/android-shop-panel.png`.
  Not checked: real phone; the native item filter is separate from the desktop
  panel's saved filter.
- [x] Route B panels step 7: native Hunter panel. The Hunter plugin detail
  page has an "Open Hunter" button; it opens `HunterActivity` with the
  "Hunter traps" header and one card per nearby trap (trap name, then
  `State  time` in the same colours as the desktop panel: green for Set,
  orange for Catching, dark green for Caught, red for Failed), or
  "No traps nearby." when none are tracked. The screen refreshes every second
  while open. The bridge gained `getNativePanel("hunter")` and `getHunter()`
  (`hunter` control command), which reads the real `HunterPlugin.snapshot`.
  Verified on the release x86_64 APK on the emulator: at the title the bridge
  returned no rows and the screen showed `No traps nearby.`; logged in as
  `tutbot1`, `::object 19187` made the bridge return `Box trap` / `Set  0:58`
  (green) and the open screen showed `Hunter traps` / `Box trap` / `Set
  0:39`; spawning objects `19175`, `19192`, `19188`, `19189` in turn gave
  `Bird snare` / `Set` (green), `Box trap` / `Failed` (red), `Box trap` /
  `Catching` (gold) and `Box trap` / `Caught` (dark green, timer reset to
  `0:58`), and the open screen changed to `Caught  0:59` by itself.
  Screenshot: `docs/screenshots/android-hunter-panel.png`. Not checked: real
  phone; F2P/P2P trap types other than Box trap and Bird snare were not
  spawned.
- [x] Route B panels step 8: native Bossing and Minigames panels. Both plugin
  detail pages have an "Open Bossing" or "Open Minigames" button; each
  opens `TrackerActivity` with a row of tracker chips (gold for the selected
  tracker) and the selected tracker's rows: orange section headers, cards with
  a muted title and a value in the desktop colour, and muted notes. The screen
  reads the real selected Swing panel and refreshes every 2 seconds. The
  bridge gained `getTracker(id)`, `selectTracker(id, optionId)` (`tracker` and
  `trackerSelect` control commands), `TrackerResult`/`TrackerChoice`/
  `TrackerItem` DTOs, and `TrackerGroupPanel.getChoiceIds()`. Verified on the
  release x86_64 APK on the emulator: both plugins reported `panelType
  bossing` / `minigames`; Bossing had 8 choices (default Barrows, 13 rows:
  6 brothers `Alive - Protect from ...`, `Chest` / `Closed`, `Kill count` /
  `0`, `Barrows item` / `0.0%`, `Kill a brother to roll for a Barrows item.`);
  tapping the `Corporeal Beast` chip switched to it and back to Barrows;
  Minigames had 3 choices (Mage Training Arena, Pest Control, Warriors' Guild)
  and the Mage Training Arena screen showed `Activity` / `Away`, `Room` /
  `Not in a room` and the Pizazz points cards. Every tracker in both groups
  was selected through the bridge and returned rows (Bossing 8 choices, 1 to
  15 rows each; Minigames 3 choices, 19 to 32 rows each). Logged in as
  `tutbot1`, `::setvarp 453 0 589887` changed Barrows to all 6 brothers
  `Killed - Protect ...` (green), `Chest` / `Opened` (green), `Kill count` /
  `4`, `Barrows item` / `6.7%` (green) and `7 rolls at 1/102 for at least one
  item.`; `::setvarp 453 0 720959` while the screen was open changed `Kill
  count` to `5` by itself. Screenshot:
  `docs/screenshots/android-bossing-panel.png`. Not checked: real phone;
  native only shows non-empty areas and does not test in-arena transitions;
  selected tracker is shared with the desktop config.
- [x] Route B panels step 9: native Farming, Loot Tracker and Quest List
  panels. The remaining BigBeefDick panel was skipped at the owner's request.
  * Farming: the plugin detail page has an "Open Farming" button; it opens
    `TrackerActivity` with the 9 desktop tab chips (All, Herb, Tree, Fruit,
    Special, Flower, Allotment, Bush, Hops) and the patch rows grouped by
    region, read from the real `FarmingPanel` through `getTracker("farming")`;
    a chip click runs `selectTracker("farming", tab)` and clicks the real
    Swing toggle. Verified: with defaults the screen showed `Nothing planted.`;
    with `showWeedyPatches` true the bridge returned 70 rows (region headers
    and `Weeds` cards); tapping `Herb` on the phone selected that chip and
    changed the rows to the 10 herb patches (`Ardougne Herb CE`, `Catherby
    Herb CE`, ...).
  * Loot Tracker: the detail page has an "Open Loot Tracker" button; it opens
    `LootActivity` with Grouped / Single kill / Refresh chips, total count and
    total value, and one card per source with its items, backed by the Android-only `MobileLoot` helper (`loottracker` and
    `lootGrouped` commands), which reads the real `LootTrackerPlugin`
    history, `LootGroup` and price type without changing desktop classes. Verified: the empty state showed `You have not
    received any loot yet.`; with three history records seeded in the
    emulator's config (2 Goblin kills, 1 Cow kill) the bridge and screen showed
    `Total count: 3`, `Total value: 33 gp`, `Goblin` / `(lvl-2)` / `x 2` /
    `23 gp` with `22 x Coins` and `1 x Bones`, and `Cow` / `10 gp` with
    `1 x Raw beef` and `1 x Raw chicken`; tapping `Single kill` set grouped
    false and showed three separate boxes.
  * Quest List: the detail page has an "Open Quest List" button; it opens
    `QuestActivity` with a search field, header text, one card per quest
    (coloured name, state, progress/map lines) and a guide card with
    Back step / Done / Mark map / Hide buttons, backed by the Android-only `MobileQuest` helper (`quests`,
    `questFilter`, `questGuide`, `questGuideAction`), which reads the real
    `QuestListPanel` by reflection without changing desktop classes. Verified: 65 rows (`Dragon Slayer`, `A Soul's Bane`, ...);
    typing `dragon` filtered to 1 row and the header said `1 of 65 match
    "dragon"`; tapping the row opened `Guide: Dragon Slayer`, `Needs: 32 Quest
    Points`, `Step 1 of 8`; tapping `Done` moved it to `Step 2 of 8`
    (`Talk to Oziach ...`); Hide closed the guide; bridge filter reset restored
    65 rows.
  Screenshots added: `docs/screenshots/android-farming-panel.png`,
  `docs/screenshots/android-loottracker-panel.png`,
  `docs/screenshots/android-questlist-panel.png`. Not checked: real phone;
  live NPC kills in the Loot Tracker (history was seeded through the emulator
  config, not earned in game); grown/diseased crops in Farming (only weedy
  empty patches were shown); BigBeefDick has no native panel (skipped).
- [x] BigBeefDick removed from the Android build at the owner's request: it is
  desktop only. Its plugin classes, panel resources and bot self-tests are
  stripped from the Android `shell.jar` by
  `android/tools/sync-android-runtime.sh`; the desktop staged runtime keeps
  them. Verified on the emulator: Plugins search `bigbeef` shows `No plugins
  match.` and the sidebar has no BigBeefDick tab.

## Emulator round before 1.4.0: panel scroll, Notes restart, menu chat and sidebar click fixes

* Two-finger scrolling checked in the real sidebar panels on the emulator
  (1280x720 API 34, fixed/resizable SD, `SidebarScroll` debug logs and
  before/after crops): Plugins list (viewH 1594), Commands (859), Minigames
  (960), Quest Helper (3070), Loot Tracker after Single kill (706), Drops with
  `goblin` search (1668), Shop Stock with `Varrock Sword Shop` (780), Farming
  with `showWeedyPatches` on (2525), Bossing KBD/Mithril (568, 25 px range),
  Notes long text (1171), XP Tracker after 1 XP in 10 skills (807), Hunter
  after `::objectgrid 19174 19192 10 0` (649). Slayer has no scroll pane (its
  content always fits); a two-finger drag triggered no error and changed no
  pixels. GPU and XP Tracker settings cards also fit fully in 600 px; Ground
  Items settings card (37 config items, viewH 1320) scrolled: pos moved
  0 -> 96 -> 144, AE 11234.
* Notes save across restart: typed `phoneokphoneok` and several lines into the
  real Notes editor, switched panel (focus loss saved `notes.notesData` in
  `run/9lite-config.json`), force-stopped and relaunched, logged in, opened
  Notes; the text was still there. It also stayed after the APK reinstall.
* Fixed ☰ Menu -> Chat / keyboard while the ☰ Menu Swing button has focus:
  `ControlServer` has a new `focusGame` command that clears Swing focus and
  focuses the game canvas; `MainActivity.openChat`/`pasteClipboard` call it
  before sending Enter. Verified: `KEY code=10 ... source=GameCanvas` (not
  `JButton`), keyboard opened, typed `hi`/`ok2`, Enter sent, keyboard closed.
* Fixed game-view clicks while the sidebar is open: when a panel (for example
  Configuration) is open, Cacio delivers mouse events to the
  `java.applet.Applet` game host instead of `rt4.GameCanvas`. `InputFocus` now
  forwards press/release/click/move/drag events from that Applet to the canvas.
  Verified: tapping the world with Configuration open logged
  `MOUSE_PRESSED src=java.applet.Applet` then forwarded
  `MOUSE_PRESSED src=rt4.GameCanvas`; the player walked 3218,3219 ->
  3218,3221 -> 3217,3221.
* Desktop 1.3.0 AppImage title screen viewed under headless `tools/vx` (not the
  real display): title screen rendered (Log In, Create Account, SD/HD, sidebar
  icons), log had `openSocket(127.0.0.1:43595)` and `Pos: player world 23,23`,
  no exception. Only the title screen was viewed; no desktop/AppImage code was
  changed for Android.
* Other emulator findings from that round: Commands kept its old text after
  Send; Drops search lost to a hovered NPC; Shop Stock rows were not clickable;
  level-up screenshots with the keyboard open failed; Back with the keyboard
  closed backgrounded the app. All five were fixed in the next round below.
  Still open: `am start -n .MainActivity` while backgrounded starts a second
  activity and fails boot (use `monkey -p net.ninelite.android 1`); `adb root`
  drops `adb reverse` forwards.

## Version 1.4.0 APK rebuild (2026-12-24)

* Desktop was already at 1.4.0 (`client/signlink/playground` 1.4.0, AppImage and
  Windows zip built at 14:16). Bumped `android/app/build.gradle`: `versionCode`
  4 -> 5, `versionName` 1.3.0 -> 1.4.0.
* Ran `android/tools/sync-android-runtime.sh`: Android assets now contain
  `client-1.4.0.jar` and `signlink-1.4.0.jar` (old 1.3.0 jars removed), the
  stripped Android `shell.jar` (no BigBeefDick/bot self-tests), and the shim
  jars rebuilt from the current shim. Asset version bumped to
  `spike-1798068760-hdgl1-plugins1-run39`.
* Clean rebuild of both release APKs (desktop artifacts were not rebuilt):
  * Phone APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0.apk`,
    75,248,390 bytes (75.2 MB), md5 `b15eb6a04cc9860d615dac5e2d739869`.
  * Emulator APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0-x86_64.apk`,
    75,863,122 bytes (75.8 MB), md5 `7f3c79d39427dfe18ee2eb5d2f164d70`.
* `aapt dump badging` shows `versionCode='5' versionName='1.4.0'` for both;
  `apksigner verify` passes with the same release certificate (SHA-256
  `76d53c4e...`); APK assets contain `client-1.4.0.jar`, `signlink-1.4.0.jar`
  and version `run39`, and no BigBeefDick entries. The x86 APK was installed on
  the emulator: `dumpsys package` shows versionCode 5 / versionName 1.4.0,
  asset runtime lib has `client-1.4.0.jar` and `signlink-1.4.0.jar`, and the
  title screen rendered after relaunch. The arm64 APK was not installed on a
  phone.

## Emulator round after 1.4.0: five small bug fixes (2026-12-24)

All five follow-ups are Android-only (shim jar, shadow `rt4.Platform`, or
`MainActivity`); shared `shell/` and desktop artifacts are unchanged. Asset
version is `spike-1798068760-hdgl1-plugins1-run41`. Clean rebuild of both
release APKs:

* Phone APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0.apk`,
  75,437,530 bytes, md5 `2b2688c691020edd4f34682028450d60`.
* Emulator APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0-x86_64.apk`,
  76,052,258 bytes, md5 `a6aba280deb55ea1384968ac06b15f08`.

* Commands field clears after Send/Enter: new
  `net.ninelite.android.PanelFixes` (called from `CacioFix.pump()` every 6
  ticks) adds listeners after the panel's own to the command `JTextField` and
  Send button, then clears the field with `SwingUtilities.invokeLater`.
  Verified: typed `addxp strength 100000`, pressed Enter; field was empty and
  status read `Queued ::addxp strength 100000`.
* Drops search wins over a hovered NPC: `PanelFixes` clears the panel's
  reflected `hovered` NPC while search text is non-empty (DocumentListener plus
  poll guard) and refreshes the list. Verified: hovered `Hans` showed
  `Hans - 0 drops`; typing `goblin` changed it to `Goblin - 42 drops`.
* Shop Stock rows clickable: when the hint says `shops match.`, `PanelFixes`
  attaches a mouse listener to each matching-shop row and its labels; a left
  click puts that shop name in the search field, which opens its stock. Also
  fixed `InputFocus` so a tap on a non-text Swing control does not reopen the
  soft keyboard when an old text field still owns Swing focus. Verified:
  typed `varrock`, tapped `Varrock Sword Shop`; search became the full shop
  name, stock (`Bronze sword`, `Iron sword`, ...) showed and the keyboard
  stayed closed.
* Screenshot on level-up with the keyboard open: new APK-only
  `rt4/Platform.java` shadows the client class and captures with Cacio
  `CTCScreen.getCurrentScreenRGB()` + `FullScreenWindowFactory` screen size
  under the capture lock instead of Robot/createScreenCapture. Verified: with
  the soft keyboard open, `addxp strength 100000` reached level 49; no
  exception in `jvm.log` and `screenshots/Level ups/Tutbot1_2026_12_24-19_44_25.png`
  was saved (valid 1067x600 PNG, viewed).
* Back key: `MainActivity.dispatchKeyEvent` hides the keyboard when it is open
  and otherwise does nothing (no `moveTaskToBack`). Verified: Back hid the
  keyboard (`mInputShown=false`) and a second Back left
  `topResumedActivity=net.ninelite.android/.MainActivity`.

Still not fixed / known emulator notes: `am start -n .MainActivity` while
backgrounded starts a second activity and fails boot (use `monkey -p
net.ninelite.android 1`); `adb root` drops `adb reverse` forwards. Not checked:
real phone with run41; arm64 APK was built but not installed.
