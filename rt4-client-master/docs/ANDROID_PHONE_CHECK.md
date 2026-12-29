# Android phone check list

These are the checks that cannot be done on the emulator. The owner runs them
on the real phone and reports pass or fail for each line.

## Install

* APK for the phone: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.4.0.apk`
  (arm64, versionCode 5, versionName 1.4.0, 75,437,530 bytes, md5
  `2b2688c691020edd4f34682028450d60`, Android 9 or newer).
  This APK is signed with the release key. Later release APKs install over it.
* The x86_64 file (`9Lite-1.4.0-x86_64.apk`, md5
  `a6aba280deb55ea1384968ac06b15f08`) is for the emulator only.
* This build keeps all Android bridge code in the APK-only shim jar; the
  desktop build and `shell/` sources are unchanged. BigBeefDick is removed
  from the Android build (desktop only): the Android `shell.jar` has no
  BigBeefDick plugin classes or resources, so the Plugins list does not show it.

## 1. First start and manual login (fresh install, no saved account)

1. Start with no saved account (install fresh or clear app data). Enter the
   server address and press Done on the keyboard (or press Back to hide the
   keyboard and tap Connect).
2. On the title tap Log In. The "Please Log In" form shows and the soft
   keyboard opens by itself.
3. Press Back. The keyboard hides and the full form is visible.
4. Tap the area between Password and Log In (not a text box). The keyboard
   must stay closed.
5. Tap the Username box, type a name, press Back. Tap the Password box, type
   the password, press Back.
6. Tap Log In. The keyboard must stay closed while the login is sent. The
   "Click Here To Play" screen shows, then the world.

Pass: the keyboard never covers the Log In button after Back.

## 2. Soft keyboard in game

* Open the Configuration tab -> tap "☰ Menu" -> Chat / keyboard -> type a
  line -> send.
* Send one line with the keyboard's Enter key and one by tapping.
* On the emulator this path was fixed: with the ☰ Menu Swing button focused,
  Chat / keyboard now focuses the game view before Enter (`KEY code=10 ...
  source=GameCanvas`), the keyboard opens, typed lines `hi` and `ok2` sent, and
  the keyboard closed after Enter. Please re-check with this APK on the phone.
* Open a game text box (for example a bank amount or GE search) and type.
* Tap "☰ Menu" -> Paste from clipboard with text on the clipboard.
* Open Configuration panel -> tap "Game size". The keyboard opens and the
  view shrinks. Press Back.

## 3. HD mode

* Fixed SD title (default): tap HD -> the game asks "Your display has been
  changed. Do you want to keep this setting? Yes / No" within 10 seconds.
  Tap Yes. HD must stay on.
* Log in and enter the world in HD. Watch the screen, menus, walking and
  camera drag.
* Check the frame rate feel and how warm the phone gets after about 5 minutes.
* Switch back to SD on the title and log in again.

Pass: no freeze, no crash, HD stays on after Yes, SD still works.

## 4. Touch and gestures

* Tap to walk; long-press a tree or NPC for the right-click menu.
* Back with the keyboard open hides the keyboard; Back with the keyboard
  closed must leave the game in front, not background it.
* Commands panel: after Send/Enter the field must be empty; Drops search must
  show the typed NPC even after hovering another NPC; tap a matching shop row
  in Shop Stock to open its stock; a level-up screenshot with the keyboard
  open must save a PNG to `Level ups` without an error.
* Double-tap the world (not the minimap, chatbox or inventory): Run toggles
  on and off; double-tap in the inventory or settings stays two normal taps.
* Chat scrollbar: tap the up/down arrows, tap the track and drag the thumb;
  the history moves (fixed SD is checked on the emulator; check resizable SD
  on the phone too).
* Two-finger drag: scroll the world (zoom), the sidebar panels, the chat box,
  and an open interface list (bank or settings). On the emulator every plugin
  panel that has scrollable content scrolled with two fingers (see
  `docs/ANDROID_TODO.md`); please repeat on the phone.
* Pinch to zoom.
* Touch feels right at the screen edges and near the cutout.

## 5. Screen layout and lifecycle

* Check the display cutout / rounded corners and the real aspect ratio (the
  emulator cutout and 1600x720 size override are already checked; the window
  covers the whole screen with no floating menu button over the game).
* Sidebar open and closed; the "☰ Menu" button sits at the top of the
  Configuration tab and does not cover the "Game size" row.
* Press Home, return to the app: the game is still running and the
  notification "9Lite - The game is running" is there.
* Lock the screen, wait 10 seconds, unlock and return.
* Configuration tab -> "☰ Menu" -> Change server address: tap the field, the keyboard opens and the
  dialog stays visible; press Done on the keyboard to save (or press Back and
  tap Save). "Restart now" restarts the app.

## 6. Performance and heat

* Rough frame rate in SD and HD in the open world, bank, and a busy area.
* Phone temperature after 5 minutes in HD.
* If the game lags or crashes, Configuration tab -> "☰ Menu" -> Share log and keep the file.

## 7. Audio

* Sound effects and music play through the phone speaker/headset without
  crackle. Keys click and interface sounds play.

## 8. Plugins & settings screen (real Swing panel)

* Open the Configuration tab -> tap "☰ Menu" -> "Plugins & settings" (last row
  of the menu). The real Swing Plugins panel opens in the right sidebar, with
  its search box, plugin rows and on/off switches. No native Android plugin
  list or settings screen opens, and the soft keyboard does not open by itself
  when the panel appears.
* Search `bigbeef`: the list must say `No plugins match.` (BigBeefDick is
  desktop only and is not in the Android build).
* Tap the search box: the soft keyboard must open now. Type `camera` to filter.
  Tap the Camera row: the real Camera settings card opens in the sidebar.
  Change Camera speed (for example 1.5), then turn Mouse wheel zoom off and
  on. Tap `< Back` to return.
* Search `ground items` and open the real Ground Items settings card (its
  content is taller than the sidebar: 1320 vs 600 on the emulator). Scroll the
  card with two fingers: rows and headings must stay readable. The GPU and XP
  Tracker cards fit fully in the sidebar on the emulator (no scroll range), so
  use Ground Items for the two-finger scroll check.
* Close and reopen the app: the changed values and plugin state must still be
  there. Turn a plugin off and on with its row switch; the sidebar tab for
  that plugin must disappear and reappear.
* Real plugin panels: every enabled plugin with a panel has its own real tab in
  the sidebar (and the Plugins list opens its real settings card). Open Notes
  in the Plugins list, tap `< Back`, then tap the Notes sidebar icon (or open
  Plugins and tap Notes): the real Notes panel opens in the sidebar. Type a
  few lines, wait for it to save, restart the app: the text must still be
  there.
* Check the other plugin panels the same way: Commands, Drops, Slayer,
  XP Tracker, Shop Stock, Hunter, Bossing, Minigames, Farming, Loot Tracker
  and Quest Helper. Each must draw and work like its desktop panel (same Swing
  UI), scroll with two fingers, accept taps and text, and leave the game
  running behind it. Commands is off by default: turn it on with its row
  switch first, then open its sidebar tab and use its command field and Send.

Pass: values save and survive a restart; settings cards and plugin panels show
the real Swing UI; panels accept taps, scrolling and text; BigBeefDick does not
appear; no crash while the game runs behind.

## Report

For each section: Pass, or Fail with one or two lines on what happened.
Screenshots or a shared log help for anything that fails.
