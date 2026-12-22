# 9Lite Android plugin coverage

This file lists every plugin registered in `LitePluginManager` (70 entries, plus
the 11 child trackers bundled inside Bossing and Minigames) and its Android
status. It is the Android coverage list asked for by the Android plan (Phase 4
exit and final docs). The desktop list with full feature notes is
`docs/PLUGINS.md`, and desktop plugin settings are in `docs/SETTINGS.md`.

Status values:

* **Ported** - the plugin's logic runs on Android in the same way as desktop and
  is checked on the 1280x720 emulator.
* **Adapted** - Android has a touch-screen form of the plugin, or a part of it.
  The emulator checks are in `docs/PROGRESS.md`; limits are listed below.
* **Not ported yet** - the plugin is desktop-only for now. Android has no UI or
  overlay for it, and its desktop config keys do nothing in the app.
* **Dropped** - the plugin needs a desktop mouse or window and will not be
  ported (Android plan section 5.4).

The Android sidebar settings are listed in `docs/README_ANDROID.md`. A desktop
`config.json` can be imported, but only the keys mapped in that file take
effect.

## Android plugins (70 registered)

### Ported or adapted (21)

| Plugin (class) | Status | Android form and limits |
|---|---|---|
| GPU (`GraphicsPlugin`) | Adapted | The `DISPLAY` sidebar section: `Resizable SD (full screen)`, `FPS limit` (15/20/30/60/Monitor), `Show FPS`, `Keep screen on` and `Render scale` (50-200%). SD only: MSAA, anisotropy, vsync, fog, draw distance and scene size are not available; HD is a separate plan (`docs/ANDROID_HD_PLAN.md`). |
| Camera (`CameraPlugin`) | Adapted | Touch drag turns the camera, two-finger pinch zooms, and the `CAMERA` sidebar section has sensitivity, zoom slider, invert yaw, invert pitch, pinch and drag switches. Tap the compass for north. Wheel and middle-button camera controls do not apply to touch. |
| Virtual Levels (`VirtualLevelsPlugin`) | Ported | `STATS` sidebar switches `Virtual levels` and `Virtual total level`; shows the level for XP past 99 on the Stats tab (up to 126) and can count it in the total level. Redraws the open Stats tab at once. |
| Chat Timestamps (`TimestampPlugin`) | Adapted | `Chat timestamps` switch adds `[HH:mm]` before each chat line; stored chat text stays clean. Uses the device time. |
| Chat Filter (`ChatFilterPlugin`) | Adapted | `Collapse game chat` and `Collapse player chat` switches collapse duplicate lines as `text (2)`, `text (3)`. Word filters, repeat limits and name filters are not ported. |
| Chat Notifications (`ChatNotificationsPlugin`) | Adapted | Background Android notifications on channel `9lite_alerts` for private messages and for public, game or news lines that mention your character (markup tags removed), plus the unread dot on the hidden-chat speech bubble. It does not use the desktop highlight or sound options. |
| Minimap (`MinimapPlugin`) | Adapted | The `Minimap zoom` slider changes the game's own `MiniMap.zoomOffset` from -20 (zoom in) to +10 (zoom out) in steps of 2, saved as `minimapZoom` (default 0) and put back after login. The desktop mouse-wheel over the minimap and RuneLite's other minimap options (dot colours, hide minimap) are not ported. |
| Metronome (`MetronomePlugin`) | Adapted | The `Metronome` switch and `Metronome tick count` slider (1 to 10 ticks, default 1): every Nth game tick plays a generated 40 ms tick sound through Android `AudioTrack` (no audio asset). Tick volume is the desktop default (medium high) and the tock is muted; the tock volume setting, `Mute sound` interaction and the desktop `javax.sound` line are not ported. |
| Chat History (`ChatHistoryPlugin`) | Adapted | The `Retain chat history` switch (default on): saves the last 100 player chat lines (public, private, clan, trade and assist; not game or news) in `files/chat_history.tsv` and replays them with their original times after the login welcome line, including after an app restart. Turning it off or the Clear chat hotkey clears the saved history. The desktop clear-history tab menu rows, PM target cycling and copy-chat rows are not ported. |
| Logout Timer (`LogoutTimerPlugin`) | Adapted | The `Logout timer` switch, `Idle timeout` slider (1 to 30 minutes, default 5) and `Always show logout timer` switch: the top-left status pill shows `Logout in m:ss` for the last minute of the idle time, or always, in red for the last 15 seconds. Any touch or hardware key down restarts the clock (touch takes the place of the desktop mouse), and the countdown hides at zero. The desktop panel and the client's own idle logout are not changed or hooked; the clock is the app's own idle-time count. |
| Idle Notifier (`IdleNotifierPlugin`) | Adapted | The `Idle alert` switch and `Idle alert delay` slider (5 to 60 seconds, default 5): while logged in, after the player's animation, position and total XP do not change for the delay, an in-game Toast says `You are now idle!`. The next activity re-arms it. The `Idle movement alert` switch (default off like desktop) adds the movement-idle Toast `You have stopped moving!` after the player's tile changes and then stays the same for the delay with no animation, once per stop. The threshold switches and sliders `Low hitpoints alert` (`idleAlertHitpoints`, threshold 1 to 99 default 1), `Low prayer alert` (`idleAlertPrayer`, threshold 1 to 99 default 1), `Low energy alert` (`idleAlertLowEnergy`, threshold 0 to 99% default 0) and `High energy alert` (`idleAlertHighEnergy`, threshold 1 to 100% default 100) follow the desktop thresholds and one-shot hysteresis, using `PlayerSkillXpTable` base/boosted levels and `Player.runEnergy`, with the desktop wording (`You have low hitpoints!`, `You have low prayer!`, `You have low run energy!`, `You have restored run energy!`). The logout and interaction-idle branches, the desktop notice panel and background notifications are not ported. |
| Screenshot (`ScreenshotPlugin`) | Adapted | The `screenshot` hotkey saves the game and HUD to `Pictures/9Lite/9Lite_<date>_<time>.png`, posts a `Screenshot saved` notification with `Share` on Android 10+, and tapping it opens the share sheet. Automatic triggers (level-up, loot, clue, etc.) and the desktop hotkeys are not ported. |
| Notes (`NotesPlugin`) | Adapted | Popout panel `Notes` page with a saved text box, `Share` and `Copy` buttons. The desktop sidebar panel is replaced by the popout page. |
| Commands (`CommandPlugin`) | Adapted | Popout panel `Cmd` page: command text field and `Send` button (same path as `::` in chat), plus teleport buttons from `assets/teleports.txt`. The desktop command panel is replaced by the popout page. |
| XP Tracker (`XpTrackerPlugin`) | Adapted | Popout panel `Session` page shows time played, XP gained, XP per hour and the top three skills by XP gained, with a `Reset` button. The desktop XP history panel, per-skill tracker pages and session config options are not ported. |
| FPS Control (`FpsControlPlugin`) | Adapted | `FPS limit` in `DISPLAY` (15/20/30/60 or Monitor). |
| Status Bars (`StatusBarsPlugin`) | Adapted | Minimap orbs show hitpoints, prayer and run energy, and tapping an orb opens its tab. The desktop bar styles, boost counters and hide options are not ported. |
| Report Button (`ReportButtonPlugin`) | Adapted | Long-press the chat speech bubble clicks the game's own `Report Abuse` chat button. The desktop report button, report timer and its config options are not ported. |
| Combat Level (`CombatLevelPlugin`) | Adapted | The popout `Status` page shows the player's combat level. The desktop combat-level overlays and target/minimap displays are not ported. |
| Account (`AccountPlugin`) | Adapted | The app shows the game's login screen with the soft keyboard, and the first-launch form remembers the server address and port. New `Account.java`: the sidebar `ACCOUNT` section has a `Remember account` switch (default on, `rememberAccount`) and a `Saved account` row that opens a `Username` / `Password` dialog with `Save` and `Forget`. With the switch on, the login pair sent from the login screen is saved as plain text in `files/config.json` (`accountUsername`, `accountPassword`) and `rt4.AutoLogin` sends it on the `Please Log In` screen, so no typing is needed after the title `Log In` tap; one attempt per visit, not retried until the world is entered and left. With the switch off nothing is saved or sent. The password is not encrypted with the Android keystore. |
| Boosts Information (`BoostsPlugin`) | Adapted | `Boosts.java`: the top-left status pill shows a line for each boostable skill whose boosted level is not its base level, in the desktop colours (green boost above the threshold, yellow at or below it, red drain) and with the desktop skill names. `STATS` sidebar has `Show boosts` (default on like the desktop plugin), `Show relative boosts` (`+16` / `-9` instead of `86/70`) and a `Boost threshold` slider 0 to 99 (default 30). The desktop infoboxes, compact panel, boost/restore countdowns and boost threshold notification are not ported. |

### Not ported yet (43)

These are desktop plugins for now; none of their settings are in the Android
sidebar. The first feature to use one of them gets its Android form from the
plan section 5.

| Plugin (class) | Status | Note |
|---|---|---|
| Ground Items (`GroundItemsPlugin`) | Not ported yet | |
| Loot Tracker (`LootTrackerPlugin`) | Not ported yet | |
| Tile Indicators (`TileIndicatorsPlugin`) | Not ported yet | |
| Inventory Tags (`InventoryTagsPlugin`) | Not ported yet | |
| Bank Placeholders (`BankPlaceholdersPlugin`) | Not ported yet | |
| Bank Organizer (`BankOrganizerPlugin`) | Not ported yet | |
| Bank Value (`BankValuePlugin`) | Not ported yet | |
| Item Stats (`ItemStatsPlugin`) | Not ported yet | No long-press info card yet. |
| Item Prices (`ItemPricesPlugin`) | Not ported yet | |
| NPC Indicators (`NpcIndicatorsPlugin`) | Not ported yet | |
| Entity Hider (`EntityHiderPlugin`) | Not ported yet | |
| Player Indicators (`PlayerIndicatorsPlugin`) | Not ported yet | |
| Item Charges (`ItemChargesPlugin`) | Not ported yet | |
| Regeneration Meter (`RegenMeterPlugin`) | Not ported yet | |
| Timers (`TimersPlugin`) | Not ported yet | |
| Boss Timers (`BossTimersPlugin`) | Not ported yet | |
| Clue Scroll (`ClueScrollPlugin`) | Not ported yet | |
| Agility (`AgilityPlugin`) | Not ported yet | |
| Farming (`FarmingPlugin`) | Not ported yet | |
| Slayer (`SlayerPlugin`) | Not ported yet | |
| Bossing (`BossingPlugin`) | Not ported yet | With its 8 child trackers (below). |
| Minigames (`MinigamesPlugin`) | Not ported yet | With its 3 child trackers (below). |
| Attack Styles (`AttackStylesPlugin`) | Not ported yet | |
| Inventory Grid (`InventoryGridPlugin`) | Not ported yet | |
| Inventory Viewer (`InventoryViewerPlugin`) | Not ported yet | |
| Examine (`ExaminePlugin`) | Not ported yet | The game's own `Examine` row works from the long-press menu; the plugin overlay is not ported. |
| Hunter (`HunterPlugin`) | Not ported yet | |
| Drops (`DropsPlugin`) | Not ported yet | |
| Quest Helper (`QuestListPlugin`) | Not ported yet | |
| Shop Stock (`ShopPlugin`) | Not ported yet | |
| Fishing (`FishingPlugin`) | Not ported yet | |
| Woodcutting (`WoodcuttingPlugin`) | Not ported yet | |
| Mining (`MiningPlugin`) | Not ported yet | |
| Smelting (`SmeltingPlugin`) | Not ported yet | |
| Cooking (`CookingPlugin`) | Not ported yet | |
| Ammo (`AmmoPlugin`) | Not ported yet | |
| Implings (`ImplingsPlugin`) | Not ported yet | |
| Random Events (`RandomEventPlugin`) | Not ported yet | |
| Interact Highlight (`InteractHighlightPlugin`) | Not ported yet | |
| Ground Markers (`GroundMarkerPlugin`) | Not ported yet | |
| Menu Entry Swapper (`MenuEntrySwapperPlugin`) | Not ported yet | The Android `Tap to drop` and `Single-tap mode` switches in `MOBILE CONTROLS` are separate mobile controls, not the desktop menu swaps. |
| Door Kicker (`DoorKickerPlugin`) | Not ported yet | |
| XP Drops (`XpDropPlugin`) | Not ported yet | |

### Dropped (6)

| Plugin (class) | Status | Reason |
|---|---|---|
| Custom Cursor (`CustomCursorPlugin`) | Dropped | There is no cursor on a touch screen. |
| Movement (`MovementPlugin`) | Dropped | Keyboard movement remap; touch moves by tap-to-walk only. |
| Mouse Tooltips (`MouseHighlightPlugin`) | Dropped | Hover only. |
| Anti Drag (`AntiDragPlugin`) | Dropped | Mouse drag-delay tuning; there is no mouse. |
| Key Remapping (`KeyRemappingPlugin`) | Dropped | Desktop function keys and shift hotkeys; optional physical-keyboard support is a later item. |
| BigBeefDick (`BigBeefDickPlugin`) | Dropped | Desktop Swing panel novelty plugin; out of scope. |

Counting check: 21 ported/adapted (1 ported + 20 adapted) + 43 not ported yet
+ 6 dropped = 70 registered plugins.

## Child trackers bundled in Bossing and Minigames (11, all not ported yet)

These folders do not register themselves in `LitePluginManager`; Bossing and
Minigames start them as children.

| Tracker | Parent | Status |
|---|---|---|
| Barrows | Bossing | Not ported yet |
| Corporeal Beast | Bossing | Not ported yet |
| Dagannoth Kings | Bossing | Not ported yet |
| Fight Caves | Bossing | Not ported yet |
| God Wars | Bossing | Not ported yet |
| Kalphite Queen | Bossing | Not ported yet |
| KBD / Mithril Dragons | Bossing | Not ported yet |
| Tormented Demons | Bossing | Not ported yet |
| Mage Training Arena | Minigames | Not ported yet |
| Pest Control | Minigames | Not ported yet |
| Warriors' Guild | Minigames | Not ported yet |

## Desktop-only features outside the plugin list

The desktop shell also has window features that do not exist on Android: window
title, tray icon, exit warning dialog, opacity, always on top, window chrome
settings, the legacy `plugin-playground` loader, KondoKit and the desktop Swing
plugin list. The Android sidebar replaces the plugin list for the features that
are available; a full in-app plugin list is still Android Phase 4 work.

## Not proven

* No real phone has been used for any Android feature in this file.
* Only the features named in `docs/PROGRESS.md` and `docs/README_ANDROID.md`
  were checked on the x86_64 API 34 emulator at 1280x720 (density override 420);
  other features inherited from the shared client were compiled on desktop, not
  run on Android.
* Plugin settings that exist only in desktop config groups are not filtered out
  on import; they are simply unused by the app.
