# Android todo list

This file is the Android-only work list. Last updated 2026-12-24.

The Android app is the real desktop 9Lite client (real shell and plugins) on an
embedded bionic OpenJDK JVM with Caciocavallo. It lives in `android/`.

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
* Interaction highlights and filled red/yellow tap circles (OSRS Mobile style).
* Soft keyboard on the login form and on Swing text fields; game view shrinks.
* Plugin list search and plugin settings on Android.
* APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0.apk` (versionCode 3,
  versionName 1.2.0; signed with the local release key, not the debug key).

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

* [x] New on-screen menu button ("☰", moved to top centre so it no longer covers
  the 9Lite Configuration panel's "Game size" row) with "Chat / keyboard". It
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
* [x] Background test: Back from the game moved the task to the background
  (home screen shown), the service stayed in the foreground, then
  `am start` brought the game back with the chat message still there.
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
* The native menu button now sits at top centre (no longer over the sidebar);
  tapping the Configuration panel's "Game size" field focuses it and opens the
  soft keyboard, which shrinks the Android view as designed.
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
    (arm64), 73.6 MB, md5 `a06e305c8065c9154ebff2abd5a06a2d`.
  * Emulator APK: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0-x86_64.apk`,
    74.2 MB, md5 `7cfdff632743f1ae031a9260ce266111`.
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

- [ ] Route B native mobile UI over the real JVM (see `docs/ANDROID_PLAN.md`):
  native settings screens and plugin panels if the desktop shell is too small
  on a phone.
