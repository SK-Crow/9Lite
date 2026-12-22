# 9Lite for Android

9Lite is the 2009scape RT4 client with a touch-first, mobile layout. This page
covers the Android app: install, server address, controls, settings, lifecycle
and known issues.

Status: **SD only** (software renderer). It is built and tested on the Android
emulator (API 34, x86_64). It has not been checked on a real phone yet.

## 1. Install

* Package: `com.lite2009.android`
* Version: `1.2.0` (versionCode 120)
* Minimum Android: 9 (API 28). Target: Android 14 (API 34).
* Orientation: landscape.
* APK: `9Lite-1.2.0-android.apk` in the repository root (next to the desktop
  release files). It is a **debug build**, signed with the debug key. Sideload
  only; there is no store listing.
* Release APK: `9Lite-1.2.0-android-release.apk` (not debuggable) is built with
  `cd android && ./gradlew assembleRelease`. It is signed with the key in
  `android/keystore.properties` if that file exists (`storeFile`,
  `storePassword`, `keyAlias`, `keyPassword`; keep it private), otherwise with
  the debug key so it can still be sideloaded for testing. The build has no
  native libraries, so one universal APK covers all CPU types (no ABI split is
  needed).

Install with adb:

```
adb install -r 9Lite-1.2.0-android.apk
adb install -r 9Lite-1.2.0-android-release.apk
```

Or copy the APK to the phone and open it (allow install from unknown sources).

The APK does not contain the game cache. On first run the client downloads the
cache from the server over JS5 into the app's private files folder.

## 2. First launch and server address

1. Start the app. On the first launch a **Server address** form opens with
   `Server address` and `Port` fields, prefilled from the bundled
   `config.json` (default `10.0.2.2`, port `43594`; `10.0.2.2` is the PC
   loopback as seen from the Android emulator).
2. Type the server host (for example `192.168.1.50` for a 2009scape server on
   your PC) and port, then tap **Save and start**.
3. The app writes `ip_management`, `ip_address`, `server_port`, `wl_port`
   (port + 1) and `js5_port` (port + 1) into `files/config.json` in the app's
   private data folder, remembers that the server was set, and starts the
   client. Later launches skip the form.
4. To see the form again, clear the app data or reinstall.

For the local test world (see `docs/RUNNING.md`, Android build section): start
the server from `2009scape-master/Server` with `testworld.conf`, then use
`10.0.2.2` in the emulator. The local test server has no auth: any username
and password work.

Local network only: the app uses cleartext TCP to the game server
(`usesCleartextTraffic="true"`). It has no account system, no telemetry and no
other server contact. See section 7.

## 3. Controls

| Touch | Action |
|---|---|
| Tap | Left click (walk, use interface). Taps in the login username/password boxes, the visible chatbox, or a text input dialog open the soft keyboard. The chatbox area follows the chatbox on screen in both fixed and resizable SD, and follows the chat toggle when chat is hidden. |
| Long press (400 ms, setting) | Opens the right-click menu under the finger with a short vibration. Slide to a row and lift to run it; lift outside the menu to cancel. On a chat filter button (All, Game, Public, Private, Clan, Trade, Assist) it opens a list to pick the chat filter instead. |
| Drag on the 3D view | Turns the camera (yaw and pitch). A drag never clicks. |
| Drag on the interface | Ignored by the camera; normal interface behaviour. |
| Two fingers | Pinch zoom (when **Pinch to zoom** is on). |
| Tap compass | Points the camera north. |
| Tap minimap | Opens the world map (when **Tap minimap opens map** is on); with that option off it is a normal minimap click. |
| Tap minimap orbs | A row of three round orbs just left of the minimap: Hitpoints (red ring, current HP), Prayer (blue ring, current prayer points) and Run energy (`RUN` orange ring or `WALK` gray ring). Tapping HP opens the Stats tab; tapping Prayer opens the Prayer tab; tapping Run toggles run/walk (same as the Run/walk hotkey, with the `Run: on/off` Toast). The orbs hide while the world map is open. The 2009scape cache has no minimap orbs, so these are app views anchored to the minimap. |
| Tap panel button (≡) | Bottom-left popout panel: one tap cycles hidden (small button only), compact (Status: name, combat level, hitpoints, prayer, run energy) and expanded (Status also shows position and total XP; Notes is taller). Saved as `popoutMode` (0 hidden, 1 compact, 2 expanded). |
| Tap panel tabs / Notes box | Panel page tabs `Status`, `Notes`, `Session` and `Cmd` (Commands) (saved as `popoutPage`, 0 Status, 1 Notes, 2 Session, 3 Commands). `Session` shows time played, XP gained and XP per hour since login; expanded mode adds the top three skills by XP gained (the session starts and resets at each login; the `Reset` button below the rows starts it again from now). `Cmd` has a command field and a `Send` button: Send runs a server command through the same path as typing `::` in chat (the `::` is optional, for example `to lumbridge`), shows `Queued ::<command>` and hides the keyboard; the field text is kept after Send and not saved. Below the status line is a horizontally scrolling row of teleport buttons from `assets/teleports.txt` (the desktop Commands menu's `::to` list, built by `tools/gen_teleports.py`); tapping one runs `to <name>` and shows `Queued ::to <name>`. Tapping the Notes box opens the soft keyboard; Back hides the keyboard first. Notes text is saved in `popoutNotes`. The `Share` button below the Notes box opens the Android share sheet with the notes as plain text; if the notes are empty it shows `Notes are empty` instead. The `Copy` button next to `Share` puts the notes on the Android clipboard and shows `Notes copied`; empty notes show `Notes are empty`. |
| Tap side stone | Opens that game tab. Two columns of the game's own tab icons sit in resizable SD on the right of the 3D view, left of the game's side panel (inner: Inventory, Worn, Prayer, Magic, Combat, Quests, Follower; outer: Stats, Emotes, Music, Friends, Ignore, Clan, Settings). The small handle above them collapses or expands the columns; saved as `sideStonesHidden`. The side stone of the open tab has an orange tint and border; it follows tab clicks, side stones and Back to the inventory. |

**Back button:** hides the soft keyboard when it is open. While logged in it
closes what is open, like the desktop Escape key: an open right-click menu, an
input box, a modal interface, the world map, or another side tab (it shows the
inventory tab again). When nothing is open, it opens the **Exit 9Lite?** dialog. **Cancel**
(or Back again) keeps the game running. **Exit** closes the app and stops the
background service.

There is no left-side button row. All settings and the five hotkeys are in
the right sidebar. The app remembers the side tab you last opened and opens it again at the
next login (`lastTab` in `files/config.json`; the inventory tab is the
default). A keyboard icon at the top-left of the game view (under the
status pill, shown only in game) opens the soft keyboard for chat. A speech
bubble icon sits next to it: tap it to hide the chatbox and its filter tabs so
the 3D world shows behind; tap it again to bring the chatbox back (the icon
turns orange while chat is hidden and the hidden state is saved as `chatHidden`
so the next launch starts the same way). While the chatbox is hidden, a new player or
private chat line, or a game/server news line that names you, shows a small orange
dot on the bubble; showing the chat clears it.
Long-press the speech bubble to open the game's **Report Abuse** screen.

## 4. Right sidebar

A dark panel is docked to the right edge of the game screen while in game
(hidden on the login screen). A narrow rail with a gear icon sits at its right.
Tap the gear (or the `›` chevron in the panel header) to minimize it; tap the
gear again to reopen it. While the panel is open the gear is orange; minimized,
it is gray. The game view shrinks to fit beside the dock. Changes apply at once
and are saved to `files/config.json`. The app remembers whether the panel was
minimized and starts the same way at the next launch (`sidebarMinimized` in
`files/config.json`, default off).

### DISPLAY

| Setting | Default | Notes |
|---|---|---|
| Resizable SD (full screen) | On | After login the software renderer fills the game area at device resolution instead of the fixed 765x503 frame. Still SD, not GPU. |
| FPS limit | Monitor | Cycles Monitor / 15 / 20 / 30 / 60 / Uncapped. |
| Show FPS | Off | Adds the current frame rate (for example `60 FPS`) to the top-left status pill while logged in. Saved as `showFps`. |
| Keep screen on | On | Keeps the display awake while the app is open; turn it off to let the screen time out. Saved as `keepScreenOn`. |
| Render scale | 100% | Cycles 100% / 75% / 50% of the game area resolution while Resizable SD is on. The view scales the frame up to fill the screen, so a lower value does less work on a phone. Only while Resizable SD is on. |
| Minimap zoom | Default | Partial port of the desktop Minimap plugin: slider changes the game's own minimap zoom offset from -20 (most zoomed in) to +10 (most zoomed out) in steps of 2; `0` is the default. Shown as `default`, `in N` or `out N`. Saved as `minimapZoom` and put back after login. The desktop mouse-wheel over the minimap and RuneLite's other minimap options (dot colours, hide minimap) are not ported. |

### CAMERA

| Setting | Default | Notes |
|---|---|---|
| Camera sensitivity | 1.00 | Slider 0.25 to 3.00 in steps of 0.05 (stored as `cameraSpeed`). |
| Camera zoom | 1.00 | Slider 0.50 to 1.75 in steps of 0.05 (stored as `cameraZoom`). 1.00 is the default camera distance; lower is closer. Applied at start, so the saved zoom comes back after a restart. |
| Invert yaw | Off | |
| Invert pitch | Off | |
| Pinch to zoom | On | Two-finger zoom. |
| Drag to turn camera | On | Drag on the 3D view rotates the camera. |

### MOBILE CONTROLS

| Setting | Default | Notes |
|---|---|---|
| Tap to drop | Off | With this on, a tap on an inventory item runs its Drop row and item slots get a red tint. |
| Single-tap mode | Off | With this on, a tap over the 3D view opens the right-click menu and the next tap picks a row (or closes the menu). Interface taps stay normal clicks. |
| Tap minimap opens map | On | A single tap on the minimap circle opens the world map. Saved as `touchMinimapMap`. |
| Tap through chat | Off | With this on, taps on the chatbox background and chat text go to the world behind it, and do not open the soft keyboard. Text fields, buttons and dialogue choices in the chatbox still work; use the keyboard button to type. Saved as `touchChatThrough`. |
| Chat alerts | On | While the app is in the background, a private message from another player, or a public chat line, game message or server news line that names your character (whole word, any case), posts a silent notification; markup tags are removed from the text and tapping the notification returns to the game. Alerts clear when you return to the game, and turning this switch off clears any alert and stops new ones. Uses notification permission and channel `9lite_alerts`. Saved as `chatAlerts`. |
| Chat timestamps | Off | Adds `[HH:mm]` before each chat line, like the desktop chat timestamps; the stored chat text stays clean. Toggling redraws the chatbox at once. Saved as `chatTimestamps`. |
| Idle alert | Off | Partial port of the desktop Idle Notifier: while logged in, after the player has not animated, moved or gained XP for the delay, an in-game Toast says `You are now idle!`. The next activity re-arms it. Saved as `idleAlert`. The logout and interaction-idle branches, the desktop notice panel and background notifications are not ported. |
| Idle alert delay | 5 s | Slider 5 to 60 seconds in steps of 5, saved as `idleAlertSeconds`. Changing it restarts the idle clock. |
| Idle movement alert | Off | Partial port of the desktop Idle Notifier movement branch: after the player's tile changes and then stays the same for the delay with no animation, an in-game Toast says `You have stopped moving!`, once per stop, like the desktop plugin. Uses the same `Idle alert delay`. Saved as `idleAlertMovement`. |
| Low hitpoints alert | Off | Partial port of the desktop Idle Notifier threshold branch: when the base Hitpoints level is above the threshold and the current Hitpoints drop to or below it, an in-game Toast says `You have low hitpoints!`, once until Hitpoints rise above the threshold again, like the desktop plugin. Needs `Idle alert` on. Saved as `idleAlertHitpoints`. |
| Hitpoints threshold | 1 | Slider 1 to 99, saved as `idleAlertHitpointsThreshold`. |
| Low prayer alert | Off | Partial port of the desktop Idle Notifier threshold branch: when the base Prayer level is above the threshold and the current Prayer points drop to or below it, an in-game Toast says `You have low prayer!`, once until Prayer rises above the threshold again, like the desktop plugin. Needs `Idle alert` on. Saved as `idleAlertPrayer`. |
| Prayer threshold | 1 | Slider 1 to 99, saved as `idleAlertPrayerThreshold`. |
| Low energy alert | Off | Partial port of the desktop Idle Notifier threshold branch: when run energy drops to or below the threshold after being above it, an in-game Toast says `You have low run energy!`, once until it rises above the threshold again, like the desktop plugin. Needs `Idle alert` on. Saved as `idleAlertLowEnergy`. |
| Low energy threshold | 0% | Slider 0 to 99%, saved as `idleAlertLowEnergyThreshold`. |
| High energy alert | Off | Partial port of the desktop Idle Notifier threshold branch: when run energy reaches the threshold after being below it, an in-game Toast says `You have restored run energy!`, once until it drops below the threshold again, like the desktop plugin. Needs `Idle alert` on. Saved as `idleAlertHighEnergy`. |
| High energy threshold | 100% | Slider 1 to 100%, saved as `idleAlertHighEnergyThreshold`. |
| Logout timer | Off | Partial port of the desktop Logout Timer: shows how long the app has until it logs out for being idle, as `Logout in m:ss` in the top-left status pill, on its own line under the time, network and battery row. The countdown shows for the last minute of the idle period, or all the time with `Always show logout timer` on, and turns red in its last 15 seconds. Any touch on the app or hardware key down restarts the clock (touch takes the place of the desktop mouse). Saved as `logoutTimer`. The clock is the app's own count of idle touch/key time; the client's own idle logout is not changed. |
| Idle timeout | 5 min | Slider 1 to 30 minutes, saved as `logoutTimerMinutes`. Changing it restarts the idle clock. |
| Always show logout timer | Off | Shows the logout countdown for the whole idle period instead of only its last minute. Saved as `logoutTimerAlwaysShow`. |
| Retain chat history | On | Partial port of the desktop Chat History plugin: saves the last 100 player chat lines (public, private, clan, trade and assist; not game or news lines) in `files/chat_history.tsv` and puts them back after the login welcome line with their original times, including after an app restart. Saved as `retainChatHistory`. Turning it off, or the Clear chat hotkey action, clears the saved history. The desktop clear-history tab menu rows, PM target cycling and copy-chat rows are not ported. |
| Collapse game chat | Off | Collapses duplicate game messages into the previous line as `text (2)`, `text (3)`, like the desktop Chat Filter option. Saved as `collapseGameChat`. |
| Collapse player chat | Off | Collapses duplicate player chat lines from the same player into `text (2)`, `text (3)`, like the desktop Chat Filter option. Saved as `collapsePlayerChat`. |
| Long tap delay | 400 ms | Slider 150 to 1500 ms in steps of 50. |
| Drag deadzone | 0 dp | Extra finger travel (dp) added to the system touch slop before a press becomes a camera drag. Below it the press is a tap. Slider 0 to 60 dp in steps of 2, saved as `touchDragDeadzone`. |

While the 2009scape welcome screen (interface `549`, `CLICK HERE TO PLAY`) is open, the side stones and the popout panel (card and button) hide so they cannot cover that button. They come back when the welcome screen closes.

### ACCOUNT

| Setting | Default | Notes |
|---|---|---|
| Remember account | On | Port of the desktop Account plugin. On: the login name and password sent from the login screen are saved in `files/config.json` as plain text (`accountUsername`, `accountPassword`), and on the next launch the client sends the saved login as soon as the **Please Log In** screen shows, so after tapping **Log In** on the title screen the game goes to the welcome screen with no typing. One attempt per visit; a refused login is not retried until the world is entered and left. Off: nothing is saved and no saved login is sent. Saved as `rememberAccount`. |
| Saved account | None | Shows the saved login name, or `None`. Tap it to open the **Saved account** dialog with `Username` and `Password` boxes: **Save** writes them to `accountUsername` and `accountPassword`, **Forget** clears both, **Cancel** closes. |

### STATS

| Setting | Default | Notes |
|---|---|---|
| Virtual levels | Off | Shows the level for a skill's XP past 99 on the Stats tab, as the desktop Virtual Levels plugin does (up to level 126 at 200M XP). Toggling redraws the open Stats tab at once. Saved as `virtualLevels`. |
| Virtual total level | On | Counts virtual levels in the Stats tab total level while Virtual levels is on. Toggling redraws the open Stats tab at once. Saved as `virtualTotalLevel`. |
| Show boosts | On | Partial port of the desktop Boosts Information plugin. While logged in, the top-left status pill shows a line for each boostable skill whose boosted level is not its base level: green when the boost is above the threshold, yellow at or below it (desktop default 30), red for a drain. Uses the desktop skill names and RuneLite's boostable skill list. Saved as `showBoosts`. |
| Show relative boosts | Off | With Show boosts on, shows `+16` / `-9` instead of `86/70` (desktop "Show relative boosts"). Saved as `boostRelative`. |
| Boost threshold | 30 | Slider 0 to 99: the boost amount at or below which a boost shows yellow instead of green (desktop "Boost threshold" default 30). Saved as `boostThreshold`. |

### HOTKEYS

Five rows (`Hotkey 1` to `Hotkey 5`). Each row has a label and an action
button. Tap the button to run its tap action; long-press the button (with a
short vibration) to run its long-press action. Tap the `Hotkey N` label to open
the actions dialog: pick `Tap action` or `Long-press action`, then pick an
action from the list. The tap choice is saved to `touchHotkey1..5` and the
long-press choice to `touchHotkeyLong1..5` in `files/config.json`; both are kept
across restarts. Actions: `inventory`, `prayer`, `magic`, `stats`, `combat`,
`worn`, `quests`, `friends`, `ignore`, `clan`, `settings`, `emotes`, `music`,
`follower`, `tapToDrop`, `singleTap`, `north` (camera north), `keyboard` (open
the soft keyboard), `screenshot` (save the game and HUD to
`Pictures/9Lite/9Lite_<date>_<time>.png`; on Android 10 and later it also posts a
silent `Screenshot saved` notification with a preview and a `Share` action, and
tapping the notification opens the Android share sheet for the image), `panel` (cycle the popout panel: hidden, compact, expanded), `notes`
(open the popout panel on the Notes page in expanded mode), `run` (toggle
run/walk and show `Run: on` or `Run: off`), `map` (open the world map), `chat`
(hide or show the chatbox, the same as the speech bubble button and saved as
`chatHidden`), `sidebar` (minimize the right sidebar, the same as the gear icon;
the gear on the rail reopens the sidebar), `copyChat` (copy the newest chat line
to the clipboard with tags removed and show `Chat line copied`, or `No chat line
to copy` when the chat is empty), `clearChat` (empty the chatbox history and the saved Chat History
file, and show `Chat cleared`), `none`. Defaults: inventory / prayer / magic / stats / combat for tap,
and `none` for long-press.

### AUDIO

| Setting | Default | Notes |
|---|---|---|
| Mute sound | Off | On: every sample sent to the audio device is silence. The device stays open, so music and sound skip ahead normally and unmuting takes effect at once. Saved as `audioMuted`. |
| Metronome | Off | Partial port of the desktop Metronome: every Nth game tick plays a short generated tick sound through Android `AudioTrack` (40 ms, 1 kHz, no audio asset). The tick volume is the desktop default (medium high); the tock is muted and its volume setting is not exposed. The `Mute sound` switch does not mute it. Saved as `metronome`. |
| Metronome tick count | 1 tick | Slider 1 to 10 ticks, saved as `metronomeTickCount`. Changing it restarts the tick count. |

A small status pill in the top-left of the game view shows the time, network
type (Wi-Fi/Mobile/Ethernet/Offline) and battery percent. Tap the battery for a
Toast with the exact percent. With **Show FPS** on, the frame rate is added at
the right end of the pill. When the **Logout timer** switch is on, the countdown
appears on its own line inside the pill, under the time, network and battery row.

## 5. Backgrounding and the foreground service

* When the client starts, the app starts a foreground service (`LiteService`).
  Its ongoing notification shows **9Lite — The game is running** with a white
  `9` icon, in the "Game session" channel (low importance, shown under
  **Silent** in the notification shade). Tap the notification to reopen the
  game. The notification cannot be swiped away while the service runs.
* On Android 13+ the first start asks for notification permission ("Allow 9Lite
  to send you notifications?"). The request does not block the game. If you
  deny it, the service still runs; the notification is hidden.
* **Home** (or switching apps) keeps the process and network session alive.
  While the app is paused the software frame render stops (`GameShell` skips
  the redraw frame) and game audio is suspended (`AudioChannel.setPaused`); game
  logic and the socket keep running. On returning to the app, rendering and
  audio start again in the same session.
* **Exit** in the Back dialog stops the service and closes the app.
* Swiping 9Lite away in the task switcher (or tapping **Clear all**) also closes
  the app, the same as **Exit**: `LiteService.onTaskRemoved` removes the
  notification, stops the service and ends the game process. The server sees
  the connection close and disconnects the player.
* Process death (for example a system kill or force-stop) ends the session.
  With the sidebar **Remember account** switch on (the default), the login
  name and password are saved in the app's private `files/config.json` and sent
  again next launch; turn it off or use **Forget** in the **Saved account**
  dialog to clear them. The server address is always saved.

Measured on the emulator (single sample, `-gpu guest`, in game): app CPU was
96.0 % in the foreground, 7.5 % in the background, and 94.5 % after resume.

## 6. Build and run

Build (separate Gradle build in `android/`, needs JDK 17 and the Android SDK;
the desktop build stays on JDK 11):

```
cd rt4-client-master/android
JAVA_HOME=/var/home/nicholas/Documents/GitHub/9Lite/rt4-client-master/.tools/jdk-17 \
    ./gradlew --no-daemon assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
# copied by the build to: ../9Lite-1.2.0-android.apk
```

Headless emulator (no window, no audio):

```
$ANDROID_HOME/emulator/emulator -avd lite_api34 -no-window -no-audio -no-boot-anim \
    -gpu guest -feature -Vulkan -no-snapshot -no-metrics
adb wait-for-device
adb shell getprop sys.boot_completed     # wait for 1
adb install -r 9Lite-1.2.0-android.apk
adb shell am start -W -n com.lite2009.android/.MainActivity
adb exec-out screencap -p > /tmp/9lite.png
```

More notes (JDK split, AVD setup, local test server, adb input examples) are in
`docs/RUNNING.md`, section "Android build".

## 7. Known issues and limits

* **SD only.** HD/GPU is not available in the app. HD on Android is a separate
  plan (`docs/ANDROID_HD_PLAN.md`); the current GLES 3 activities
  (`GlesProbeActivity`, `GlesMeshProbeActivity`) are debug probes, not the game
  renderer.
* **Sound: audible output not yet checked on a phone.** Game audio now runs
  through `android.media.AudioTrack` (usage GAME, 22050 Hz stereo, same mixer
  and in-game Music/Sound settings as the desktop client). On the headless
  emulator the track opens unmuted and the music stream writes non-zero PCM,
  but the emulator runs with `-no-audio`, so no sound can be heard there. Use
  the sidebar **Mute sound** switch or the in-game Music/Sound settings to
  control it. The emulator also reopens the track about every 4 s because its
  dummy audio sink does not advance the playback head; that is not expected on
  a real device.
* **Saved account is stored as plain text.** With **Remember account** on, the
  login name and password are in `files/config.json` inside the app's private
  data folder (no Android keystore encryption). Turn the switch off or press
  **Forget** to remove them.
* **Emulator only so far.** Touch feel, pinch zoom, performance, battery and
  thermals on a real phone are not measured. The emulator cannot inject a
  two-finger pinch, so pinch zoom is untested on the emulator.
* **Screen shapes.** Notches, cutouts, 6–7" aspect ratios and DPI scaling on
  real phones need a check. The app is landscape-only.
* **Background lifetime.** Android battery optimisers can kill background apps.
  If the session ends after long backgrounding, exempt 9Lite from battery
  optimisation in system settings.
* **No cache download progress screen.** On the first connection the screen
  shows the normal loading screen while JS5 downloads the cache.
* **Keyboard-visible Back.** The code hides the keyboard first on Back, but
  this branch could not be reproduced with `adb input` on the emulator.
* **No plugin list on Android yet.** A small set of plugins is adapted to the
  sidebar and popout panel; the other desktop plugins are not ported yet. The
  plugin list on screen, the plugin core and the remaining ports are Android
  Phase 4. See `docs/ANDROID_PLUGINS.md` for the status of every plugin.
* **Debug APK.** Sideload only; no release signing, no ABI split.
* **Network proof is a short sample.** While in game on the emulator the app
  had one TCP socket, to the configured game server (`10.0.2.2:43595`), and no
  UDP sockets. See `docs/PROGRESS.md` ("Android Phase 5: network proof").
  Android's own network stack (netsimd) on the emulator was the only path to
  that server.

## 8. Settings file

The app keeps its config in `files/config.json` in the app's private data
folder (seeded from `android/app/src/main/assets/config.json` on first run).
Settings changed in the sidebar are written back there. Keys used on Android:

| Key | Default | Meaning |
|---|---|---|
| `ip_management`, `ip_address` | `10.0.2.2` | Server host |
| `server_port` | `43594` | Game/login port entered in the Server address form |
| `wl_port`, `js5_port` | `43595` | Update server (JS5) port, saved as port + 1 |
| `resizableSd` | `true` | Fill the game area at device resolution |
| `keepScreenOn` | `true` | Keep the display awake while the app is open |
| `fpsLimit` | `0` | 0 = monitor, -1 = uncapped, or 15/20/30/60 |
| `cameraSpeed` | `1.0` | Camera sensitivity |
| `invertYaw`, `invertPitch` | `false` | Invert camera axes |
| `touchPinchZoom`, `touchCameraDrag` | `true` | Touch camera gestures |
| `touchLongPressMs` | `400` | Long-press delay |
| `touchTapToDrop` | `false` | Single tap on an inventory item drops it |
| `touchSingleTap` | `false` | Tap opens the right-click menu, next tap picks a row |
| `audioMuted` | `false` | Sidebar AUDIO "Mute sound": send silence to the audio device |
| `sideStonesHidden` | `false` | Side stones collapsed to the small handle |
| `chatHidden` | `false` | Chatbox and filter tabs hidden with the speech bubble button |
| `chatAlerts` | `true` | Background notifications for private messages and name mentions |
| `chatTimestamps` | `false` | Prefix chat lines with `[HH:mm]` |
| `virtualLevels` | `false` | Sidebar STATS "Virtual levels": show levels past 99 from XP |
| `virtualTotalLevel` | `true` | Sidebar STATS "Virtual total level": count them in the total level |
| `showBoosts` | `true` | Sidebar STATS "Show boosts": boosted and drained skills under the status pill |
| `boostRelative` | `false` | Sidebar STATS "Show relative boosts": `+N` / `-N` instead of `boosted/base` |
| `boostThreshold` | `30` | Sidebar STATS "Boost threshold": boosts at or below this show yellow |
| `collapseGameChat` | `false` | Sidebar MOBILE CONTROLS "Collapse game chat" |
| `collapsePlayerChat` | `false` | Sidebar MOBILE CONTROLS "Collapse player chat" |
| `popoutMode` | `0` | Popout panel mode: hidden, compact or expanded |
| `popoutPage` | `0` | Popout panel page: 0 Status, 1 Notes, 2 Session, 3 Commands |
| `popoutNotes` | `""` | Saved notes text |

Other keys in the file (`cameraMaxPitch`, `cameraZoomMin/Max/Step/Smoothing`,
`world`, `msaaSamples`, `anisotropicFiltering`, `vsync`, `loadPlugins`, ...)
belong to the shared client and desktop options; HD/GPU keys, and plugin keys
not mapped in `docs/ANDROID_PLUGINS.md`, have no effect on Android yet. `touchHotkey1..5` set the five sidebar hotkey
actions (default `inventory`, `prayer`, `magic`, `stats`, `combat`), and
`touchHotkeyLong1..5` set their long-press actions (default `none`). `touchMinimapMap`
controls the minimap world map tap (default `true`).

## 9. Further reading

* `docs/ANDROID_PLAN.md` - phases and status.
* `docs/ANDROID_PLUGINS.md` - every desktop plugin and its Android status.
* `docs/ANDROID_HD_PLAN.md` - HD on GLES feasibility and spikes.
* `docs/PROGRESS.md` - every Android change, test and screenshot reference.
* `docs/RUNNING.md` - build, emulator and local server commands.
* `docs/SCREENSHOT_INDEX.md` - all screenshots (`docs/screenshots/android_*.png`).
* `docs/THIRD_PARTY.md` - copied third-party code and licences.

The sidebar `ABOUT` section shows the app version and has a `Licences and
credits` button. It opens an `About 9Lite` dialog with the licence and
third-party notice summary.
