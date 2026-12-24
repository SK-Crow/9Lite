# Android phone check list

These are the checks that cannot be done on the emulator. The owner runs them
on the real phone and reports pass or fail for each line.

## Install

* APK for the phone: `/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0.apk`
  (arm64, 73.6 MB, md5 `a06e305c8065c9154ebff2abd5a06a2d`, Android 9 or newer).
  This APK is signed with the new release key. Remove the old debug-signed
  app first (uninstall), then install this file; uninstalling erases the saved
  account and server address. Later release APKs install over this one.
* The x86_64 file (`9Lite-1.2.0-x86_64.apk`) is for the emulator only.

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

* Tap the "☰" button at top centre -> Chat / keyboard -> type a line -> send.
* Send one line with the keyboard's Enter key and one by tapping.
* Open a game text box (for example a bank amount or GE search) and type.
* Tap "☰" -> Paste from clipboard with text on the clipboard.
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
* Double-tap the world (not the minimap, chatbox or inventory): Run toggles
  on and off; double-tap in the inventory or settings stays two normal taps.
* Chat scrollbar: tap the up/down arrows, tap the track and drag the thumb;
  the history moves (fixed SD is checked on the emulator; check resizable SD
  on the phone too).
* Two-finger drag: scroll the world (zoom), the sidebar panels, the chat box,
  and an open interface list (bank or settings).
* Pinch to zoom.
* Touch feels right at the screen edges and near the cutout.

## 5. Screen layout and lifecycle

* Check the display cutout / rounded corners and the real aspect ratio (the
  emulator cutout and 1600x720 size override are already checked; the window
  covers the whole screen and "☰" sits below a top cutout).
* Sidebar open and closed; the "☰" button does not cover the Configuration
  panel.
* Press Home, return to the app: the game is still running and the
  notification "9Lite - The game is running" is there.
* Lock the screen, wait 10 seconds, unlock and return.
* "☰" -> Change server address: tap the field, the keyboard opens and the
  dialog stays visible; press Done on the keyboard to save (or press Back and
  tap Save). "Restart now" restarts the app.

## 6. Performance and heat

* Rough frame rate in SD and HD in the open world, bank, and a busy area.
* Phone temperature after 5 minutes in HD.
* If the game lags or crashes, "☰" -> Share log and keep the file.

## 7. Audio

* Sound effects and music play through the phone speaker/headset without
  crackle. Keys click and interface sounds play.

## Report

For each section: Pass, or Fail with one or two lines on what happened.
Screenshots or a shared log help for anything that fails.
