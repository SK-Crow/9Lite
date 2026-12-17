# 9Lite plugins

The plugin set is written from scratch against the RT4 client. The RuneLite
plugin sources in `../runelite-master` are used as a behavioural reference only;
none of their code is copied into these plugins. The one exception is **Door
Kicker**, which is Enriath's plugin-hub plugin (BSD-2-Clause) ported to this
client's hooks with its header kept - see `THIRD_PARTY.md`.

Every option any of them exposes is listed, with its config key and default, in
`docs/SETTINGS.md` - generated from the `@ConfigItem` interfaces by
`tools/gen_settings.py` so it cannot drift from the code.

## What already exists

| Plugin | State | Notes |
|---|---|---|
| Camera | done | Mouse camera, pitch limits (`camera` config group), wheel zoom from **25% to 350%** of the default distance (steps 340, doubled from 50-175%), and a single left click on the minimap's compass points the camera north (`PROGRESS.md` step 339). Every wheel notch reaches the zoom now: the frame's wheel reads add up instead of replacing each other (step 353) |
| GPU | done (SD check headless; HD needs a real-GPU look) | The renderer's own settings, first in the list: MSAA, anisotropy, FPS cap, vsync, resizable SD, **Draw distance** (no upper limit; default 75), **Scene size (chunks)** (13 = vanilla 104 x 104, odd numbers up to 63; larger scenes load and draw extra terrain and scenery from the local cache, with no NPCs or players out there), **Extended draw distance** (cull at the scene edge instead of at 52 tiles) and **Remove fog** (forced off in `GlRenderer.setFogEnabled`), and **Resizable SD** now works - it used to crash the client by starting the GL renderer for an SD switch (`PROGRESS.md` step 95). Scene size applies on the next region load (`graphics` group, `PROGRESS.md` steps 81 and 83) |
| Menu Entry Swapper | done | RuneLite's default swaps (Bank, Trade) plus **Deposit-All**, a checkbox that is ticked out of the box, and any option named in **Left-click options** becomes the left-click action. Options that belong to the world are swapped with the top row of RT4's own menu arrays; options that belong to an interface - a deposit box's "Deposit-All" on an item, a shop's "Sell" - are left where the game put them, because the client turns a left click on one of those into the right-click menu and moving those rows under the cursor made the entries look like they were rotating. For those the plugin answers `rt4.LiteHooks.leftClickMenuEntry()` instead and the click path runs the wanted row directly: left click deposits, right click shows the menu in the game's own order. The **Make All** checkbox, on out of the box, does the same for production menus (step 350): the smithing interface stacks four invisible buttons on every item and the client names them "Make 1 Sword", "Make 5 Swords", "Make X Swords" and "Make All Swords", so the left click used to spend one bar; with the box ticked a production menu's "<verb> All" row becomes the left click, which sends the item's own all-button. The verbs are the ones the game's own label table (cache script 1111) uses - Make All, Cook All, Roast All, Bake All, Cut All, Offer All, Sell All, Heat All, Teleport All and the rest - so cooking and every other production skill are covered, not just smithing (step 357). "Deposit All" is left to the Deposit-All checkbox below. The promoted row is also **run** by the left click rather than only moved: the quantity menus' rows are interface buttons (action 41) and the swapper's click hook claims them, so a plain click sends the game the button that was clicked instead of opening the right-click menu (step 358). **Withdraw All**, also on out of the box, does the same in the bank: a bank item's rows are "Withdraw-1 / 5 / 10 / 50 / X / All / All but one", the left click used to take one, and it now takes the whole stack ("All but one" is left alone and the menu keeps the game's order; A ground log is lit by a plain left click since step 389: **Light logs**, on out of the box, claims the ground item's own "Light" row for any item whose name is "Logs" or ends in " logs", so logs, oak, willow, teak, maple, mahogany, yew and magic logs all light instead of being picked up (the cache's ground rows are scene entries, which the client will not run on a left click in one-button mouse mode, so the row is named to the click path rather than only moved to the top; measured, one click on dropped Logs gives "The fire catches and the logs begin to burn."). The same plugin owns the **dialogue keys** (step 403): **Space continues**, on out of the box, presses a chat dialogue's "Click here to continue", and **Number keys choose options**, also on, presses the 1st to 5th option of a dialogue with options. Each key finds the button the game drew and sends the click a mouse sends on it (protocol 132 with that component, then the please-wait marker), so the game's own dialogue scripts answer it; a key is swallowed only when it really pressed a button, and the key does nothing while the chat line, a menu or the login screen has the keyboard. The interfaces are 2009scape's own: 241 to 244 for a one to four line NPC dialogue, 64 to 67 for the player's lines, 209 to 212 for a plain message and 228, 230, 232 or 234 for two to five options, whose title is child 1 and whose options are children 2 upwards. `menuentryswapper` group, `PROGRESS.md` steps 82, 342, 345, 350, 351, 357, 358, 360, 389 and 403; step 360 is the in-game proof of the smithing half, one left click on the anvil interface making five bronze daggers from five bars) **Space** does what a left click would do on a make menu (step 408): pressing it over a Cook, Fletch or Smith row runs that row's left click, and it still types a space in the chat box and does nothing over the world. Until step 412 the plugin skipped every key while the chatbox was on screen, which is always, so the key ran nothing anywhere; `ChatInput.isTyping()` now tells the "Press Enter to Chat" prompt from real typing. Measured at step 412: a space lands in the chat line, and over the world Space finds no component and runs nothing. A press over a live make menu is still unverified, because no make menu could be opened headless. **Smelting (interface 311) has no All row at all** - only Smelt 1/5/10/X - so while Make All is ticked the swapper adds **Smelt All <bar>** above them, built from that bar's Smelt X button (step 703). It is the right-click menu's first row and a plain left click runs it; clicking it opens the game's "Enter the amount:" box and the box's own key script answers **100**, so bars are made until the ores run out (measured live: 2 bronze bars from 2 copper and 2 tin by left click, 1 more by the right-click menu row, and 5 from 5+5; `docs/screenshots/smelt_all_menu.png`, `smelt_all_result.png`). |
| Account | done (seen in game) | 9Lite's own: there is no RuneLite plugin for this, because RuneLite signs in through the Jagex client. **Remember account**, on out of the box, saves the username and password the login screen sends, in the `account` group of `9lite-config.json` as plain text, and `rt4.AutoLogin` sends the saved pair again on the login screen, so the player goes from the main menu to the world select screen with one click on **Log In** and no typing. The login screen is interface 744 and its scripts own the typed text - 744:134 is the only key hook and its text stays empty while typing (measured) - so the boxes cannot be filled in; the login is sent instead. One attempt per visit and never two inside 10 s, and a refused one is not repeated until the player has been in the world and left it. The **Username** and **Password** settings can also be changed by hand, and the password is a secret field, drawn as dots in the settings panel (`account` group, `PROGRESS.md` steps 404 and 405) |
| Chat Filter | done | Whole-word, case-insensitive **Filtered words**, **Filtered regex** (one case-insensitive regular expression per line) and **Filtered names** (sender's standardized name against a regular expression) act on player chat only unless **Filter game messages** is on; **Strip accents** removes accents before matching. **Filter type** picks RuneLite's three actions: **Censor words** (default, each matched part becomes `*`), **Censor message** (the whole line becomes RuneLite's silly sentence) or **Remove message** (the line is dropped before the chat box sees it). **Filter friends** and **Filter friends chat members** (both off by default) decide whether friends and the current friends chat roster are filtered too; RuneLite's separate clan chat switch is not offered because this client has no clan channel, only its friends chat roster. **Repeat filter** (`maxRepeatedPublicChats`, default 0 = off) blocks a repeated public/mod chat line once it has repeated more than that many times. **Collapse game chat** and **Collapse player chat** (both off by default) merge consecutive duplicate lines into one line with a `(N)` count. The client asks the shell from `Chat.add` and from the player overhead text paths, so a player's overhead text is filtered too (a removed line leaves a blank overhead). Own messages are still filtered, unlike RuneLite. (`chatfilter` group, `PROGRESS.md` steps 82, 688, 689, 691, 692, 693, 694 and 695) |
| Chat Notifications | done | A notice on a private message and when another player says your name (`chatnotifications` group, `PROGRESS.md` step 82) |
| Status Bars | done | Hitpoints, prayer and run energy in a game-view panel, coloured by how full each is (`statusbars` group, `PROGRESS.md` step 82) |
| Logout Timer | done | Idle countdown from mouse movement and held keys, shown in its last minute or always (`logouttimer` group, `PROGRESS.md` step 82) |
| Screenshot | done, both triggers run | Level-up screenshots into `Level ups` and a hotkey, through the client's own `API.Screenshot` (`screenshot` group, `PROGRESS.md` step 82). A toolbar button takes a screenshot on click and opens the screenshots folder on right click, with RuneLite's `screenshot.png` icon (step 664). RuneLite's `notifyWhenTaken` (default true) and `copyToClipboard` (default false) options were added in step 690. Verified live in steps 231 (hotkey), 233 (level up) and 690 (notification and clipboard) |
| Combat Level | done | Own combat level, and the level of the NPC in the top menu entry (`combatlevel` group, `PROGRESS.md` step 82); RuneLite's **Show precise combat level** option adds the decimals to your own level and **Calculate next level** (on by default) shows the next-level breakdown when the mouse is over that panel (`PROGRESS.md` steps 678 and 679), and **Show level range in wilderness** (on by default) adds the attack range line while the server's wilderness overlay is open (`PROGRESS.md` step 686) |
| Ground Items | done (RuneLite port) | Full rebuild from RuneLite's plugin: every `GroundItemsConfig` option (highlighted/hidden lists with wildcards, tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight, despawn timers), item labels with amounts and high-alchemy values, menu edits through `PostMenuSort`. Lootbeams are RuneLite's own beam now: the scene is given the cache's light-stream model **5809** (the same asset RuneLite's LIGHT style loads, verified byte-for-byte against the OSRS copy), recoloured to the item's colour and posed every frame with `ENAKH_LIGHT_STREAMING` (3101), with the model's own translucent faces left alone to make the stream and sparkles and only its texture references cleared. A 2D column is drawn only for a cache that has no model 5809; MODERN draws the same stream scaled up, because RuneLite's 43330 exists only in the OSRS cache and its animaya data cannot run here (see `PROGRESS.md` step 44). GE prices come from the baked-in table (`ItemPrices.price`, see `PROGRESS.md` step 80); an item the table does not know falls back to its high-alchemy value, which is also what the value tiers use. highlighted-drop and valuable-drop notifications now post RuneLite's message through LiteNotifier (`PROGRESS.md` step 668). RuneLite's Despawn timer (Off / Pie / Ticks / Seconds) is done for stacks whose spawn this client saw: the length is the server's own 200 tick decay and the label goes green->yellow as the stack stops being private (`PROGRESS.md` step 67). Its settings panel opens, and the two item lists plus every value option are editable there and persist (`PROGRESS.md` step 42); its collected items follow the client when a new map region loads and anything the client no longer holds is culled (`PROGRESS.md` step 43). The amounts it counts are the client's own per-tile deltas, so taking one item from a stack of two leaves one (`PROGRESS.md` step 410). Coins are never hidden by the lists and always carry their amount on the label, even a single coin (`PROGRESS.md` step 416) (`grounditems` group) |
| Tile Indicators | done (outline + fill, seen in game) | RuneLite's `tileindicators` behaviour: the destination, hovered and true tiles, each with its own toggle, highlight colour, fill colour and border width, the translucent fill included. RuneLite's cutscene suppression has no counterpart here because this client exposes no cutscene varbit (`tileindicators` group, `PROGRESS.md` steps 32 to 34, 52 and 382). Starting a fight drops the destination marker: the server takes the walking over at that point, so the place clicked before the fight is not where the player is going (a ground click made during the fight keeps its own marker) (`WalkFlag`, step 382) |
| NPC Indicators | done (tile + name + hull + respawn timer) | RuneLite's `npchighlight` behaviour for what this client can draw: a comma-separated, wildcard-capable name list, a tinted tile (own fill colour and border width) under each match, the NPC's name above its head, and - with RuneLite's "Draw names on minimap" option - the name above its dot on the minimap, and the model itself is outlined with RuneLite's hull. RuneLite's "Highlight menu style" (None, Level, Name, Both) is done by wrapping the right-click target in a colour tag, which this client's menu font already renders. **Show respawn timer** is done too: a tagged NPC that despawns near the player, stays gone for more than a tick and was not dropped by a teleport is counted down on its own tile, using the respawn time measured from its last cycle (the client is sent no respawn times, so the first death counts up instead). The pet filter is not offered: RuneLite asks the NPC definition whether it is a follower, and the 2009 cache has no such flag (`npcindicators` group, `PROGRESS.md` steps 41, 65, 66, 68 and 70) |
| Loot Tracker | done (a real headless fight against the local server recorded 13 kills with their drops, and the panel was photographed with its icons; HD itself not run - `PROGRESS.md` step 424) | RuneLite's `loottracker` shape, as far as this client can feed it. RuneLite adds one record per loot event - the NPC's name, its level, the items it dropped - and its grouped view folds records of the same NPC into one box with a kill count. 9Lite builds the same records from what it can see: a kill (the despawn signals of `PROGRESS.md` step 391) opens the record at once, and every ground stack the server spawns within 2 tiles of the corpse in the next 8 ticks goes into it - the drops, which stay in the record whether the player picks them up, leaves them or somebody else takes them. So one box reads `Man | (lvl-2) | 4 gp` with the coins and the bones under it, and three kills of the same NPC read `x 3`. A kill whose drops nobody sees still counts, with an empty box. Items the player drops, bank withdrawals, trades and shop purchases are not loot and are never recorded (nothing reads the backpack): there is no `Loot` and no `Dropped` source, and the old pickup-only history is deleted on start. The pictures are drawn from the software sprite, so they are the same in SD and HD (step 424). The panel is RuneLite's: the top box with `Total count` and `Total value` beside the loot sprite, then one box per NPC - its name in white, `(lvl-2)` or `x 3`, the value in grey on the right - and the items in a five-a-row grid of 36x32 cells, each the item's own inventory sprite with the amount drawn on it, and RuneLite's item tooltip (name, count, GE and HA, coins have no price). Right-click the top box for RuneLite's **Reset All** and its confirmation (in detail view it resets that NPC only), or right-click a loot box for **Reset** (grouped view deletes every kill of that NPC, single view deletes that one kill) or **View details** (filters the panel and totals to that NPC, with RuneLite's back arrow beside its name); RuneLite's grouped/single view buttons and Collapse All / Expand All button are above the top box (with RuneLite's icons and tooltips), and a left click on a box folds or opens it. RuneLite's hide-ignored toggle is not offered (ignored items and sources are never recorded or shown); **Ignored items**, **Ignored loot sources** (wildcard names), **Log loot to console**, **Price type** (Grand Exchange or High Alchemy, GE by default), **Show price type** (`GE:`/`HA:` prefixes on box and total values, off by default) and **Remember loot** (saves loot between client sessions, on by default) and **Show chat message for NPC kills** (adds `You've killed a Goblin for 28 loot.` to the chat box, off by default) are (`loottracker` group) |
| Fishing | done (tiles, names, session stats, red "NOT fishing" title, only-current-spot, seen in game) | RuneLite's `fishing`: every fishing-spot NPC gets its tile outlined and, optionally, the fish it offers named above it, and the session panel sits in the top left of the game view with a green `Fishing` title, `Caught fish` and, once three are in, `Fish/hr`, counted off the game's own "You catch ..." lines and expiring after "Reset stats" minutes. The id table comes from the 2009scape server's fishing data (`FishingSpot.kt`, `FishingOption.kt`), because RuneLite's ids are OSRS ids. The red "NOT fishing" title is done from the local player's fishing animation (`plugins/overlay/SkillingAnimations.java`). RuneLite's "Only show current spot" is done: clicking a spot keeps only that kind drawn, the same rule as RuneLite's `FishingSpotOverlay` (`PROGRESS.md` step 63). Its spot icons are done (step 661): the raw fish's own inventory sprite is drawn above the spot, one per spot kind. The minnow/aerial/trawler options are not offered - that content is OSRS (`fishing` group, `PROGRESS.md` steps 52, 56 and 661) |
| Woodcutting | done (session overlay, stump timers, red "NOT woodcutting" title, seen in game) | RuneLite's `woodcutting` session: logs counted off the game's own "You get some logs." chat line, `Logs/hr` once three logs are in, the session going inactive after "Reset stats" minutes, and RuneLite's `OverlayPanel` in the top left of the game view with a green `Woodcutting` title. Stump respawn timers are done (measured off the tree's own loc change, `PROGRESS.md` step 61; the shared tracker lives in `plugins/overlay/RespawnTimers.java` and draws RuneLite's yellow-and-orange progress pie and the seconds, step 665; RuneLite's **Show respawn timers** switch, on by default, gates them, step 687; each depletion's time is calculated from 2009scape's own tree respawn range and the online player count using `resource_respawns.txt` from `tools/gen_resource_respawns.py`, so different trees get their own timers, step 706; the old shared first calibration from step 699 is no longer used). The red "NOT woodcutting" title is done from the local player's chopping animation (`PROGRESS.md` step 62), and the bird-nest notice goes through the client's notification box (step 59). RuneLite's redwood markers and Forestry (OSRS content) are not offered (`woodcutting` group, `PROGRESS.md` step 53) |
| Mining | done (session overlay, ore counts, rock timers, red "NOT mining" title, seen in game) | RuneLite's `mining` session: ores counted off the game's own "You manage to mine some <ore>." and gem "You just mined/found ...!" chat lines, `Mined/hr` once three ores are in, the session going inactive after "Reset stats" minutes, and RuneLite's `OverlayPanel` in the top left of the game view with a green `Mining` title. RuneLite counts actions through the XP tracker and this counts the mine messages instead, so the panel works with the XP tracker off. Its rock respawn timers are measured off the rock's own loc change (`PROGRESS.md` step 60), draw RuneLite's yellow-and-orange progress pie and the seconds (step 665), and the red "NOT mining" title is done from the local player's pickaxe animation (step 62). Each depletion's time is calculated from 2009scape's own rock respawn range and the online player count using `resource_respawns.txt` from `tools/gen_resource_respawns.py`, so different rocks get their own timers (step 706; the old shared first calibration from step 699 is no longer used). The wall/essence cases and the varbit-driven rock overlay are not offered (OSRS content / no varbits) (`mining` group, `PROGRESS.md` step 54) |
| Ground Markers | done (Shift menu, drawn tiles, minimap squares, seen in game) | RuneLite's `groundmarkers`: Shift while hovering a tile turns the menu's walk entry into Mark tile / Unmark tile, marks are kept per map region in RuneLite's `groundMarker` group and drawn as an outlined tile with a translucent black fill, in RuneLite's tile colour, border width and fill opacity, within RuneLite's 32 tile range. The entry is rewritten in place because the client's menu is an array it owns (a Shift-click there cannot walk); RuneLite's minimap half is here: each mark is a square on the map in the tile colour under RuneLite's "Draw tiles on minimap" option (`drawOnMinimap`, off by default, drawn in the minimap pass so the map cannot paint over it - `PROGRESS.md` steps 64 and 685). RuneLite's per-mark colour and label and the world map orb's import/export/clear are not offered, for the reasons in `PROGRESS.md` step 58 (`groundmarkers` group) |
| Interact Highlight | done (hover + click, tile and NPC/player model, seen in game) | RuneLite's `interacthighlight`: the thing under the cursor and the thing last clicked are outlined, in RuneLite's per-kind and per-state colours (NPC hover yellow, NPC interact red, player hover cyan, player interact red, object and item hover cyan, both interact red), with the Show on hover / Show on interact toggles per kind and RuneLite's border width. The hover kind comes from the client's own top menu entry; the tile is the one under the cursor, found the way the tile indicators find theirs, and for NPCs and players the model is outlined with the same hull the indicators use - that hull is also what identifies the entity, since the client's menu gives only the action. Objects and items are outlined by tile only, because their hulls are not available. RuneLite's separate NPC attack hover and NPC attack interact colours are used for the Attack action (the second NPC option) and for clicks on that action; the outline feather is not offered, and a clicked highlight lasts 10 s because the client does not report when an interaction ends (`interacthighlight` group, `PROGRESS.md` steps 57, 69, 71 and 680) |
| Farming | done (patch states, crop and countdown) | RuneLite's Time Tracking farming half, as a sidebar panel: every patch's varbit is read out of the client (`VarpDomain`), matched against 2009scape's own data (45 patches, 69 crops, stage minutes) and grouped under RuneLite's region names with a heading per region (step 99) and shown as crop plus time to full growth, green when ready and red when diseased. The patch, crop and stage-minute tables are generated from the server by `tools/gen_farming.py` (step 100). **Show weedy patches** lists the weedy and empty ones after the planted. Trees, bushes and the other checkable patches read "check health" at their last growing stage rather than "ready", and the states past it are labelled: a tree's "grown" and "stump, regrows", a fruit tree's "chopped, regrows". The four **compost bins** are listed after the patches (Filling n/15, Rotting, Ready (supercompost), Ready (tomatoes), read from the bins' own varbits - step 78). Watered/dead cannot be told apart (one bit). RuneLite's patch-type pages are a 3 x 3 tab bar (step 662), and **Only show clicked patches** is attunement (step 663): clicking a patch or bin adds its varbit to the saved list and hides the rest. **Step 733 adds the nearby list and compost/protection**: the patches in the player's map square show under a "Nearby" heading above the region list, and a patch's compost (compost/supercompost) and gardener protection are learned from the game's own patch, inspect and farmer Pay messages and saved in the config (`farming` group, `PROGRESS.md` steps 73-78, 733) |
| Boosts | done (infoboxes + panel + compact display + threshold notification, seen in game) | RuneLite's `boosts` on RuneLite's infobox chassis, with RuneLite's own defaults: **Display infoboxes** on and **Display panel** off, so what shows by default is the column of boxes at the top left, one per boosted skill - the skill's icon with the boosted level under it, green while the boost holds, yellow at or under **Boost threshold** and red for a drain - and the two countdown boxes (`Next buff change` / `Next debuff change`, two digits of game ticks, red under ten). The panel RuneLite also has is the same information in words: every skill whose boosted level differs from its base is listed with its next decay ("Next + restore in 41s") and next restoration ("Next - restore in 60s"), the level read as 76/70 or as +6, green while the boost lasts, yellow at or under the **Boost threshold** and red for a drain. RuneLite's rule is used unchanged: a point is lost every 100 game ticks (60 s here) and the countdown restarts when the stat update reports one point lower; RuneLite's Preserve-prayer branch is left out because 2009scape has no Preserve prayer. **Display boosts** (None/Combat/Non-combat/Both), **Show relative boosts**, **Next buff change**, **Next debuff change**, **Boost threshold**, **Display infoboxes**, **Display panel** and **Compact display** are all there; RuneLite's buffed/debuffed images are copied for the countdown boxes and compact rows (step 666), and **Notify on boost threshold** sends RuneLite's "<Skill> level is getting low!" notice when a boost drops to or below the threshold (step 667; a boolean switch instead of RuneLite's Notification object because 9Lite has one notice channel) (`boosts` group, `PROGRESS.md` steps 76, 84, 666 and 667) |
| Idle Notifier | done (idle notice, seen in game) | RuneLite's `idlenotifier`, reduced to what this client can see: after the player has been idle for **Idle notification delay** it shows one notice in a panel at the top left of the game view, stacked with the skilling panels through `PanelLayout`, with RuneLite's words "You are now idle!" (step 698 moved every Idle Notifier notice from the top-right notice box to this left-hand stack), and re-arms as soon as the player acts. Acting means the local player's animation changing, its fine position changing (moving or teleporting) or a stat update, because the animation alone left the notifier armed for a whole session after the first notice. **Idle movement notifications** (`movementIdle`, off) sends RuneLite's "You have stopped moving!" once per stop, after a tile change and the delay, when the player is not animating (step 697). Step 696 adds RuneLite's **Hitpoints notification** and **Hitpoints threshold**, **Prayer notification** and **Prayer threshold**, **Low energy notification** and **Low energy threshold**, and **High energy notification** and **High energy threshold**, using `PlayerSkillXpTable` base/boosted levels and `Player.runEnergy`, with RuneLite's wording ("You have low hitpoints!", "You have low prayer!", "You have low run energy!", "You have restored run energy!") and its one-shot hysteresis. The switches are booleans, as above. RuneLite's logout, six-hour, oxygen, special-attack and interaction-idle branches are still not ported - this client exposes none of that state (`idlenotifier` group, `PROGRESS.md` steps 77, 696 and 697) |
| Notes | done (sidebar text box, seen in game) | RuneLite's `notes`: a text area filling a sidebar panel, wrapping on, saved to the `notes` config group under RuneLite's own `notesData` key when the editor loses focus (and again when the plugin is switched off), with ctrl+Z / ctrl+Y undo and redo at RuneLite's 500-edit limit. The text survived a client restart in the test. The sidebar button uses RuneLite's own `notes_icon.png`, credited in `THIRD_PARTY.md` (`notes` group, `PROGRESS.md` step 79) |
| Movement | done (WASD walking, camera-relative) | RuneLite has no core plugin for this; the plugin-hub "WASD Movement" is the reference and its source is not here, so 9Lite walks through the client's own `MiniMenu.setWalkDestination` (the left-click door) with the direction turned by the renderer's camera yaw. One option, **Diagonal movement**. It takes W/A/S/D before Key Remapping, so while it is on the camera is turned with the arrow keys, the wheel and the middle button (`movement` group, `PROGRESS.md` step 72) |
| Player Indicators | done (tile + name, seen in game) | RuneLite's `playerindicators` behaviour for what this client can draw: a comma-separated, wildcard-capable name list, a tinted tile under each match (own fill colour and border width) the player's name above their head and, with "Draw names on minimap", above their dot on the minimap. Who is in the scene comes from the client's `PlayerSpawned`/`PlayerDespawned` events, seeded on enable so players already standing there are included; positions are read live every frame. RuneLite's "Colorize player menu" is done the same way, by colour-tagging the target, and the model hull outline uses the same path as the NPC indicators. The friends/clan/team options are not offered (`playerindicators` group, `PROGRESS.md` steps 49, 50, 65, 66 and 68) |
| Window title | done | `9Lite - <player>` once logged in, from the shell's own `ClientUI` title code; the adapter now supplies the name (`rt4` adapter, see `PROGRESS.md` step 40) |
| XP Tracker | done (session) | RuneLite panel port: overall gained/per hour, per-skill boxes with icon, configurable labels (XP gained / left / hr / actions), skill-coloured progress bar with percentage or time-to-level, pause/reset/compact menus (`xptracker` group). One action is one kill for Slayer, Hitpoints, Attack, Strength, Defence, Magic and Ranged: the experience a kill gave is banked per skill and counted as one action when the NPC dies, so those boxes read `Kills`, `Kills/hr` and `Kills Done` and the `Kills` figure is the experience left divided by the last kill's experience. The kill is inferred from the NPC's despawn (facing, last target, hitsplat) as in the Loot Tracker; the in-game kill was not verified in step 413 (`PROGRESS.md` step 413, `QUESTIONS.md` - an attack click starts no fight headless) |
| XP Drops | done (seen in game: SD, HD and a resizable window, steps 409 and 411) | RuneLite's "XP Drop" look for a client that draws no experience drops of its own: each gain shows the skill's own cache icon and the amount, side by side, floating up the game view. The amount is comma formatted ("12,345"), the icon comes from `net.runelite.client.ui.SkillSprites` (no game or RuneLite art is copied), and a new drop starts below the last one so two gains close together both read. A drop starts at the bottom centre of the game view, 20 px above its edge at the 765x503 reference height, and the older drops move up by 18 px, as the original drops stack; it rises 60 px/s and travels 120 px at that height, both scaled with the view height (92 px/s and 184 px at 770 px tall), and goes when the travel ends or when **Display time** (3 s) runs out, whichever is first (`PROGRESS.md` step 417). The data is the shell's `StatChanged`: the first packet per skill after a login is the baseline, so a login shows no drop, and skills past Construction are ignored. **Hide skill icons** draws the amount alone, and RuneLite's **Standard color** sets the amount colour (white by default); RuneLite's prayer colours are not offered because this client cannot tell which prayer is active. RuneLite's **Fake XP drop delay** repeats the last real gain every N ticks, 0 to disable (`xpdrop` group) |
| Boosts Information | done (infobox seen on screen, step 239) | RuneLite's boost panel in this client's raster: the next decay and restore ("Next + restore in 43s"), then one line per boosted skill - green, yellow as a boost nears its end, red for a drain - narrowed by **Display boosts**. A boost drains one point every 100 game ticks (60 s at this server's 600 ms tick) and the countdown restarts when `StatChanged` reports the level change; **Show relative boosts**, **Next buff change**, **Next debuff change**, **Display infoboxes** and **Display panel** are separate settings (`boosts` group). 2009scape has no Preserve prayer, so that branch of RuneLite's is absent |
| Bank Placeholders | done - right-click **Placeholder** / **Remove placeholder** on bank items, virtual bank view drawn at 50% with no count while empty, drag-swaps and tab moves move placeholders like regular items and remember the layout in the `bankplaceholders` config group (steps 704, 714, 731) | Server banks have no empty placeholder slots, so the client keeps a tab-aware virtual view beside container 95 (`rt4.BankPlaceholders`): marked items stay at their saved slot, an empty placeholder is shown faded (alpha 128) with no number, deposits refill that slot, clicks map visual slots to real slots, and withdraws on an empty placeholder are dropped. Empty placeholders add one slot to their tab's count varbit (4885-4892) so the bank script's tab ranges stay aligned. Removing an empty placeholder shifts later items left; removing one with stock keeps its slot. The right-click row is added after the menu sort. A drag-swap with an empty placeholder is done on the client (no server swap packet) and refreshes the open bank interface; a cross-tab placeholder swap sends a server tab move for the real item. A moved real item keeps a local visual slot in the `order` key while the `placeholders` key holds marked `itemId:slot:tab` entries (older `itemId:slot` entries are still read) |
| Bank Value | done - adds the bank's total Grand Exchange value, high-alchemy value and exact value to the bank title (`bank` group, step 716, `docs/screenshots/bank_value.png`) | Reads the real bank container 95 (not the placeholder view), sums `ItemPrices.price` and the cache's high-alchemy value (coins 1 each, noted items resolved to their base item), and writes the suffix into title component 762/24 each game tick. `showGE` (default on), `showHA` and `showExact` (default off); when both totals show, they are labelled `GE:` and `HA:`, otherwise unlabelled. Unknown market prices count as 0. The plain title is kept and restored on a settings change or shutdown so the suffix is never doubled |
| Boss Timers | done - countdown infobox on a 2009scape boss death, white countdown and red last 10%, seen live on the King Black Dragon (step 705) | RuneLite's `bosstimer`: a death puts a boss-drop icon and `m:ss` countdown in the infobox chassis, with the boss name as tooltip. The table is generated by `tools/gen_bosses.py` from 2009scape's `BossKillCounter.kt` and `npc_configs.json` (13 bosses, 31 NPC ids; King Black Dragon 0:30, Dagannoth Kings 0:36, Chaos Elemental and Tormented demon 1:00, Giant Mole 0:33.6, GWD bosses 1:30, Kalphite Queen 0:27, Corporeal Beast 0:48). Kalphite Queen's two forms (1158/1160) and all 18 Tormented demon ids share one entry. TzTok-Jad, Bork and Penance Queen are left out because they have no world respawn timer. Despawns are guarded by the NPC indicator rules: render range 15 tiles, quiet login/scene ticks, one-tick confirmation cancelled by a same-boss spawn, teleport jump and scene-origin drops. No settings (`bosstimer` config group) |
| Inventory Tags | done - outline from the `taggedItems` config (step 239), right-click **Tag item** / **Remove tag** appended after the menu sort, seen on screen both ways (step 243) | **Tag item** / **Remove tag** on the backpack's right-click menu, drawn as an outline, underline and/or fill over the slot using `rt4.InventoryBounds` - the same rectangles the client's own hit-test uses - with the fill's opacity configurable and the tagged ids kept in the settings (`inventorytags` group). Only the backpack is tagged: a shop's stock and the bank's slots are refused |
| Item Stats | done (follows the pointer over the backpack since step 385; bank slots since step 392; equipment comparison since step 397; first seen in HD, step 157) | Hovering an item prints its name, value, high-alchemy value and GE price in a box beside the pointer, each switchable (`itemstats` group). A wearable item also gets a comparison with the item in that slot: weight, prayer, speed, melee strength, then attack and defence stab/slash/crush/magic/range, showing only the change ("Stab: +13") in green for better or red for worse, or every base value with the change in brackets with **Always show base stats** on. A two-handed weapon takes the shield off the comparison and a shield over a two-handed weapon takes the weapon off, as RuneLite's plugin does. The numbers come from `equipment.txt`, generated from 2009scape's item configs by `tools/gen_equipment.py`; the worn item is read from the equipment container (interface 387), falling back to the visible appearance. Prices come from the bundled market table, falling back to the alchemy value. In the backpack the hovered slot is the one the client's hit-test recorded; a bank slot is listed as a component option ("Withdraw-1 Coins") with no item id, so the item is found by the option's subject name (`MiniMenu.hoveredInterfaceSubject`, then a name-to-id table built once from the cache, preferring the unnoted id the price table knows). A shop's stock shares that path and was verified live in step 744. The box is drawn after the interfaces (the `paintTop` pass), so it can sit over the backpack and follows the pointer both ways round, flipping at the canvas edges. Since step 567 food and drinks get their own lines (switch **Show food and potion effects**, `showConsumableEffects`): "Heals 14" for food, the skill boosts, prayer points, run energy, immunity timers and cures for a potion ("Attack +7", "Prayer +19", "Run energy +10", "Poison immunity 90 s", "Restores 8 + 25% of level (every skill)"), in green when the number goes up and red when it goes down. The amounts are 2009scape's own, from `consumables.txt` generated by `tools/gen_consumables.py` out of the server's `Consumables.java`, and each boost is worked out for the player's base level, so the line says what the next dose will do. 531 item ids are in the table (every dose of every potion); the drinks this tool cannot describe - kebabs, the rock cake, Wizard's Mind Bomb and the rest of the bespoke effects - get no line rather than a guess |
| Door Kicker | ported, seen in game in SD and HD (steps 332, 334, 335); ships **off** like a hub plugin; the kick waits for the player to stand (step 337), plays its full length (step 349) and the door gives way **half way into it** (step 383), with the pose in `doorkicker_kick_step338.png` | Enriath's plugin-hub plugin: an **Open** click on a door plays the unarmed kick (animation 423) on the local player once the door is within a tile, instead of the walking/opening pose, and the door stays shut until the foot lands. Client-side only - no packet is sent. The target is the menu entry's own two scene coordinates, and the plane is remembered because scene coordinates repeat on every level here. A gate carries its own name ("Gate"), so the target match accepts a `Gate` suffix as well as `Door` and gates kick like doors; the suffix test is case-sensitive on purpose, so a `Trapdoor` (a floor hatch) is left alone (step 383). This client draws the walk's limb frames over whatever sequence is playing, so the kick waits until `movementQueueSize` is 0 - the next tick when nothing is walking (RuneLite's behaviour), one or two ticks later on the 205 autowalk doors, which push the player through and re-shut after `INTERACT_AGAIN_DELAY`; a click older than 6 ticks is dropped. The server opens the door when it processes the click, which is before the kick, so the plugin reads the four loc layers of a block around the click - 3x3 for a door, **5x5 for a gate**, whose opened leaves sit up to two tiles from the closed ones and whose two halves the server changes in the same tick - holds all of them shut with `rt4.LocChangeDelay` **from the click itself**, so the server's change waits in the queue instead of being drawn, puts back every changed layer of the block for the kick, and gives all of them way in the one release cycle (`LocChangeDelay` keeps a list of changes, up to eight, and pushes them together, with the block anchored on the clicked tile), so a gate swings as one gate and not as two halves a moment apart (step 395); measured live on the Lumbridge cow-field gate, both closed halves and both opened leaves applied at cycle 9057 after a kick at 9031 (step 396), and the kick shortens that hold to 50% of sequence 423 - 26 of its 52 cycles, so 520 ms of a 1.04 s kick (step 354, halved from 75% in step 383). Only the drawing waits: the server's door is open throughout and nothing is sent. The kick itself is kept for its own length by `rt4.SeqHold`: the server sends the player's animation reset for the door interaction it has finished about ten frames into the kick (measured: 24 of its 52 cycles), and `rt4.Player.animate` dropped it there, so the door used to open into an idle pose; the hold drops that reset and anything of the same or lower priority on the local player, ends the animation itself once the last frame has played, and sends nothing. No settings, no panel, nothing drawn; the plugin logs one `DoorKicker: kicked the door at x,y, kick N cycles, opening it in M (cycle C)` line per kick so a headless run can see it, `-D9lite.debugLoc` prints the hold and `-D9lite.debugMenu` prints the menu under the pointer. `enabledByDefault = false` because RuneLite's copy comes from the plugin hub and is absent from a fresh install; it is still in the list, one toggle away. `--doorkicker-test` checks the reach, the wait, the stale drop, the `Open` match on a `Door` and on a `Gate` (and not on a chest or a `Trapdoor`), the plane guard, that both halves of a gate are held and put back and give way in the same cycle (step 395), the door hold's length and the sequence hold (held, blocks a reset, allows a replay of itself, ends the animation) with no world; `PROGRESS.md` step 338 has the live run for the door hold and step 349 the one that measured the full kick with the door changing at cycle 39 of 52 (26 since step 383) |
| Shop Stock | done (panel opened and listed a shop's stock, step 239) | Search a shop's name to see what it stocks, with prices behind **Show prices** (`shop` group). The stock table is generated from the server's data by `tools/gen_shops.py`; item names and values come from the cache. Live quantities are not shown - a shelf changes as players trade and the client is not told those numbers outside the shop interface |
| Slayer | done - task panel, overlay and task-NPC highlight (step 751) | Reads 2009scape's varp 2502 (the server writes `taskFlags >> 4`): task ordinal in bits 0-6 and remaining count in bits 7-14. Task names and NPC ids come from 2009scape's `Tasks.java` through `tools/gen_slayer.py`; the overlay and the sidebar panel show the task and remaining count, and assigned task NPCs are marked in the scene (`slayer` group; **Show task overlay**, **Highlight task NPCs**, **Highlight color**). Points, streak and total tasks are not in a varp; they are filled in from 2009scape's completion chat lines (`You've completed N tasks in a row ...`, `You have completed N tasks in total`) once those lines are seen in the session (live-checked in steps 757 and 758: a non-Turael cow task completion showed Points 2, Task streak 1 and Tasks completed 6; the 10-task streak showed 5 points, the 50-task streak showed 15 points clamped at 64000, and a Goblins task from the same generated table showed Remaining 5) |
| Barrows | done - brother, chest and reward-chance panel; overlay and remaining-brother highlight (step 751) | Reads varp 453 (`BarrowsActivityPlugin.sendConfiguration`): bits 0-5 are Ahrim, Dharok, Guthan, Karil, Torag and Verac killed, bit 16 is the chest opened and bits 17+ are the separate Barrows kill count. The reward estimate replays 2009scape's `RewardChest.kt` formula: `killed + 1` rolls at 1 in `450 - 58 * killed` for at least one Barrows item. The overlay appears while the varp is non-zero; the panel always lists every brother, the chest, kill count and chance; remaining brothers in the scene are highlighted (`barrows` group; **Show overlay**, **Highlight remaining brothers**, **Highlight color**) |
| Hunter | done - trap panel, world timers and trap tile highlight (step 751) | Follows 2009scape's trap scenery ids from `Traps.java`, `TrapSetting`, `DeadfallSetting` and `NetTrapSetting`: placed, catching, caught and failed states across bird snares, box traps, rabbit snares, imp boxes, deadfall traps and net traps. Each trap has the server's 100-tick (60 s) lifetime from placement, restarted when it reaches the caught state; despawns and scene-origin changes remove it, and the panel and overlay show the trap name, state and `m:ss` time left (`hunter` group; **Show trap timers**, **Highlight trap tiles**). The client is not told trap ownership, so every trap scenery object that appears near the player is tracked; static net-trap scenery is excluded by object id. Timers rely on seeing the trap spawn, so traps already placed before the client sees the scene are not picked up |

## Next, in this order

The suggestion list from 2026-12-01, in the order it should be built. The first
seven of that list are done (step 82); these are what is left.

1. ~~**Infobox chassis**, then Boosts, timers and item charges on it~~ - the
   chassis and Boosts are done (step 84): `InfoBox`/`InfoBoxManager`/
   `InfoBoxOverlay` in `plugins/infobox`, boxes drawn top left in priority order,
   BoostIndicator and StatChangeIndicator on it. Item charges came in on it at
   step 85 and the potion timers at step 92.
2. ~~**Timers & Buffs / Item Charges**~~ - done: the jewellery half is in as
   **Item Charges** (step 85), read from the charge in the item's own name, and
   the potion half is in as **Timers** (step 92). The potions have no varp -
   they are server-side effects - so the timers read the server's own drink,
   warning and expiry lines and count down from 2009scape's durations.
3. ~~**Agility**~~ - done (step 90) as lap counting from the obstacle that ends the
   course, which is how RuneLite counts it too; the chat lines turned out to be
   unnecessary. Gnome Stronghold only, because the other courses' last obstacle
   cannot be read out of the server's code the same way. The work also fixed the
   bridge, which was handing plugins the low half of a scenery key instead of the
   object id.
4. ~~**Entity hider**~~ - done (step 86): `LiteHooks.hideEntity` asked from
   `ScriptRunner`'s four actor loops, one hook and no renderer change. Other
   players, the local player and NPCs hide; dead NPCs are not offered because
   there is no health ratio to read.
5. **Small quality-of-life pack** - four of the five are in: **Anti Drag** and
   the **regeneration meter** (step 87), the **custom cursor** (step 88) and
   **minimap zoom** on the wheel (step 89, on the client's own `zoomOffset`).
   The **metronome** is in too (step 98): a synthesised 40 ms tick on every game
   tick, volume 0-100, no audio asset copied. Its sound is the one thing headless
   cannot confirm - the container has no audio device, so the plugin logs a single
   "no audio device, ticks are silent" line there - which is why it is listed as
   "needs a listen" rather than verified.
6. ~~**Clue scrolls**~~ - done (step 91). The dataset is `tools/gen_clues.py`
   reading 2009scape's three treasure trail handlers (131 clues: 49 emote, 25
   map, 57 coordinate) into `ClueData.java`; the plugin shows the scroll text, the
   items an emote clue wants, the dig tile and a hint arrow.
7. **Generator scripts** - farming patch wrappers, quest list, NPC drop tables
   and shop facts, each in the shape of `tools/gen_prices.py`. The **quest list**
   is done (step 93, refreshed in step 707): `tools/gen_quests.py` writes
   `QuestData.java` (149 names, 65 of them with the server's progress varps) and the **Quest Helper** panel is its
   first consumer. The **NPC drop tables** are done too (step 94):
   `tools/gen_drops.py` turns the server's `drop_tables.json` into a 10696-line
   resource and the **Drops** panel searches it. The **farming patch wrappers** are
   done too (step 100): `tools/gen_farming.py` reads the server's `FarmingPatch.kt`,
   `PatchType.kt` and `Plantable.kt` and regenerates the 45 patches, 69 crops and
   22 patch types inside `FarmingData.java`, so the table cannot drift from the
   server again. The **shop facts** are done too (step 101): `tools/gen_shops.py`
   turns the server's `shops.json` into `shops.txt` (245 shops, 2481 stock rows)
   and the **Shop** panel searches it. The **teleport list** is generated the same
   way (step 103): `tools/gen_teleports.py` reads
   `ServerConstants.TELEPORT_DESTINATIONS` into `teleports.txt`, which the
   **Commands** panel turns into buttons. Nothing is left in this list.

## The requested set

`Ref` is the RuneLite plugin directory inside `runelite-master` that can be read
locally as a reference, or `none` when this checkout has no counterpart and the
source would have to come from elsewhere.

| # | Plugin | Ref in `../runelite-master` | RT4 data it needs | Blocked on |
|---|---|---|---|---|
| 1 | XP Tracker | `xptracker` | `PlayerSkillXpTable.experience/baseLevels` | - (done) |
| 2 | Action Tooltips | `mousehighlight`, `interacthighlight` | entity under the cursor, menu entries | - (done as interact highlight: hover and clicked tiles; RuneLite's widget tooltips need interfaces this client does not expose) |
| 3 | Loot logger | `loottracker` | `Inv` snapshots, `ItemDespawned` ground removals | - (done: pickups only, market values) |
| 4 | WASD | none (plugin-hub only) | `Keyboard`, `Mouse`, camera yaw | - (done: W/A/S/D walk through the chat box's own key capture, with camera yaw; `PROGRESS.md` step 73) |
| 5 | Ground tiles + tile indicator | `tileindicators`, `groundmarkers` | `SceneGraph` tiles, `Camera` projection | - (done: indicator and ground markers) |
| 6 | Quest helper | none (plugin-hub only) | quest varps (`VarpDomain`), interface ids | quest dataset + overlay |
| 7 | Ground items | `grounditems` | `ObjStack`/`ObjStackNode`, item names | price table, ownership, despawn timers (done without them) |
| 8 | Camera | `camera` | `Camera`, `GlobalConfig` | - (done) |
| 9 | Fishing / Woodcutting / Mining | `fishing`, `woodcutting`, `mining` | spot/rock ids, `NpcList`/`SceneGraph`, xp drops | overlay layer |
| 10 | Farming tracker | `timetracking` (partial) | patch varbits, `VarpDomain` | varbit map for 2009scape patches |
| 11 | Player indicators | `playerindicators` | `PlayerList`, `Player` name/combat/skull | - (done: name list, tile and name; hull/outline need a model hook) |
| 12 | NPC tagging | `npchighlight` | `NpcList`, `NpcType` | - (done: hull switch, tile, true tile, south-west tile, south-west true tile, name, minimap names, menu highlight, respawn timer; outline needs a model hook) |
| 13 | Boosts | `boosts` | `StatChanged` base/boosted levels, `GameTick` | - (done: panel, compact display, infoboxes, RuneLite's buffed/debuffed images and threshold notification) |
| 14 | Idle Notifier | `idlenotifier` | local player animation and position, `StatChanged`, `GameTick`; `PlayerSkillXpTable` levels and `Player.runEnergy` | - (done: animation idle, movement idle, hitpoints/prayer thresholds, low/high energy; logout and combat idle need state this client lacks) |
| 15 | Notes | `notes` | config storage only | - (done: panel, save on focus loss, undo/redo) |
| 16 | Item Charges | `itemcharges` | backpack and equipment item ids and names, `ObjTypeList` | - (done: backpack and worn charges read from the item name, using the equipment container with the appearance fallback; varbit-charged items have no varbit) |
| 17 | Entity Hider | `entityhider` | the scene's actor loops, `PlayerList.self` | - (done: hide others, hide local player, hide NPCs; dead NPCs and the friend/clan options need state this client lacks) |
| 18 | Anti Drag | `antidrag` | the inventory click's cycle count (`Protocol`), `GameTick` | - (done: delay in client ticks, shift-only by default, control turns it off) |
| 19 | Regeneration Meter | `regenmeter` | `GameTick`, `GameStateChanged`, hitpoints levels | - (done: hitpoints bar and RuneLite's hitpoint notification; the special-attack ring needs a special energy value this client does not have) |
| 20 | Custom Cursor | `customcursor` | `Inv.getObjectSprite` item icons, the AWT window | - (done: item-icon cursors; RuneLite's RS3 pictures are Jagex art, and equipped-weapon/custom-image need data this build lacks) |
| 21 | Minimap (zoom) | `minimap` | `MiniMap.zoomOffset`, the wheel | - (done: wheel zoom in the client's own -20..+10 range; dot colours and hide-minimap need RuneLite's own minimap renderer) |
| 22 | Agility | `agility` | `MenuOptionClicked` object ids, `GameTick`-free timestamps | - (done: Gnome Stronghold laps, last lap time, laps/hour; the other courses need obstacle tables this build cannot read, and laps-until-level needs the XP maths) |
| 23 | Clue Scroll | `cluescrolls` | the backpack container, `ClueData` (generated from the server) | - (done: text, emote items, dig tile, hint arrow; the map picture, world map marker, music overlay and Identify entry need rendering or menus this build does not have) |
| 24 | Timers | `timers` | the chat lines the server sends for potion effects | - (done: antifire and antipoison countdowns in the infobox chassis, the 30-second warning state and the expiry removal all seen on screen (step 245); stamina, teleblock, home teleport and vengeance have no signal on this client; boss respawns are in Boss Timers) |
| 25 | Metronome | none (plugin-hub only) | `GameTick` from the bridge | - (done: RuneLite's tick count, tick volume and tock volume are offered, with a generated tick and a lower-pitched tock; in a live headless session the plugin fired on real game ticks and logged its single "no audio device (… 22050 Hz, 16 bit, mono …), ticks are silent" line, so the tick, the PCM format and the no-device fallback are exercised; hearing it needs a machine with sound) |
| 25 | Quest Helper | `questlist` | `QuestData` (generated from the server), the quest varps, and the journal sheet (interface 275) | - (done: a **filter box** above the list that narrows rows by quest name or state as you type ("2 of 149 match \"knight\""), with a no-match line, the text kept in the config so it survives a restart, a **Sort quests by** option (name, or quest points most or fewest first) inside each state group, and a **click on a row, or anywhere in the journal block, marks that quest on the minimap** (click it again to clear), with the automatic behaviour when a journal opens chosen by a three-way **Quest marker** option (on open, on every open, or only when clicked), and a header line telling the player that rows and the block are clickable, and a search box that also matches where a quest starts ("varrock" finds the Varrock quests, Escape clears it) - the same Escape clear now works in the plugin list, drops and shop searches and is asserted by `--search-escape-test`, which builds those panels and checks every box;  the tracked quests with their state and quest points, plus **the game's own journal prose on the quest rows** - the sheet you open is read, its un-struck lines are kept and shown under that quest's row (the header block covers the quests the table does not track), so they stay visible after the sheet closes; that is the helper's first slice. It also counts the lines the journal has crossed out ("3 of 8 lines crossed out"), so a started quest shows how much of its own to-do list is left, and the block prints those done lines greyed and struck through under a "Crossed out:" heading. Opening a quest's sheet also marks its **starting point on the minimap** (a red dot, plus distance and direction in the panel's header; 20 quests have a start tile, taken from the server's own NPC spawn data). Still missing: the prose arrives only on opening, one sheet at a time. **Step 399 adds the written guide**: one strict text file per quest with written steps (65 files, 439 steps, from the server's own quest classes), selected by a row click or by opening the journal, with the current step, its items marked have or missing from the backpack, Back and Done saved per quest in the config, **Mark step** on the minimap, and Hide; a finished quest shows as complete from its varp. **Step 400 adds the world marker**: the marked place is also drawn as a red tile on the ground in the game view, through the overlay layer's own scene projection, with a **Highlight the marked tile in the game view** option (on by default; the minimap dot stays either way), and the panel's hint line now reads "mark that quest on the ground and the minimap". **Step 700 adds the world arrow and ground line**: a blue line on the terrain from the player's tile to the marked tile, a blue arrow over the marked tile, and an arrow at the edge of the game view pointing toward the mark with the tile distance when the tile is off screen or outside the loaded scene, with **Show the world arrow** and **Draw the world line** options (both on by default; `QuestWorldOverlay`). **Step 733 adds the 3D arrow, the route and bank checks**: the arrow over the mark is now a shaded 3D model projected at the tile, the ground line follows the client's own pathfinder around walls and water (falling back to a straight line when no route is found), and the guide's item lines show items held in the bank (raw container 95) as "(bank)". **Step 401 makes the guide follow the game's own stage values** where the server writes them to the client: 7 guides carry a `watch:` line (including Demon Slayer's bit mask on varp 222, The Restless Ghost's varp 728 and The Tourist Trap's varp 907), the panel moves itself on and never back, and Done/Back hold it until the game's value changes. A bit mask value now reads as in progress instead of "State unknown". **Step 568 makes the guide automatic**: **Always mark the current step** (`autoMarkStep`, on) keeps the step you are on marked on the minimap and the ground and moves the mark along as the step changes, so the Mark step link is only needed after clearing it by hand; and **Auto-advance the guide** (`autoAdvance`, on) moves it on by itself on the game's own value. **Step 569 measured what that value really is**: `Quest.getConfig` sends only three values per quest - not started, in progress, complete - and keeps the finer stage (10, 20, 30 ...) in the player's save on the server. Only Demon Slayer (varp 222), The Restless Ghost (728) and The Tourist Trap (907) write their varp themselves, so only those three advance step by step. Every guide except A Soul's Bane now carries `stage:` lines measured from the server's own quest class - at least the not-started value on the first step and the in-progress value on the second - so they move to step 2 when the quest starts and to the end when it is complete, and no further. A Soul's Bane has no line at all: its server class is commented out, so the quest never starts. **Step 570 adds a second, finer signal**: the quest journal itself. The server draws interface 275 from the quest's inner stage, so its prose names the step even when the value cannot. A guide step may now carry `line:` - a phrase of that step's own journal line - and the panel advances to the step the sheet names, and one step on when that line is crossed out. Step 571 raised the sheet's memory from 4 to 12 to-do and 6 to 12 crossed-out lines, so a step whose journal line comes further down the sheet can name itself; The Tourist Trap and the steps below the old cut-off got their phrases, and every one of them was checked against the server's own text. This only works after the player opens that quest's journal, because the prose is sent when the sheet is drawn and never as state. The game's journal colours itself (red unstarted, green started or done), so 9Lite does not touch those rows - step 364 tried, step 365 retracted it. **Steps 578 to 590 make that rule safe and proven without a live client**: `tools/check_guide_lines.py` fails the selfcheck if any of the 330 phrases is not in the server's own text or sits on two steps; the plugin's overlay reads the sheet even while another panel shows (`readSheet`, once per 500 ms), so the rule no longer depends on the Quest List panel being visible; and `--quest-helper-test` now proves all 345 phrases land on their own step, the whole path from interface 275 to the saved step, that Done and Back hold until the journal changes, that the auto-advance and auto-mark switches win, that the guide never moves back, holds at its end, reads only its own quest's sheet, keeps its step across a restart, jumps to the end when the quest is complete, and prints the `-D9lite.journalDump` line correctly. Unverified: that the game draws the sheet those tests copy. `docs/QUEST_HELPER_CHECK.md` is the owner's five-minute check for that) |
| 26 | Drops | `drops` | `drop_tables.json` from the server, item names from the cache | - (done and verified in game, step 99: search an NPC by name for its drops and rates, always/main/charm, and the panel follows the NPC under the cursor - hovering a chicken logged `npc=41/Chicken` and `forName("Chicken")` returns its 5-row table; `npc_ids.txt` maps id to name) |
| 27 | Shop | `shop` | the server's `shops.json` (generated into `shops.txt`), item names and values from the cache | - (done, step 101: search a shop's name for what it stocks and what each item is worth, with prices on a `Show prices` switch; the counts are what the shop *starts* with, because a shelf's live quantity is only sent inside the shop interface) |
| 28 | Commands | `commands` | `ServerConstants.TELEPORT_DESTINATIONS` (generated), `rt4.Cheat` | - (done and verified in game, step 103: a field that sends any `::` command and a button per `::to` destination, because the tutorial and dialogs take the chat line away; clicking `Lumbridge` moved a Tutorial Island character to the mainland, and `to varrock` typed into the field moved it again) |
| 29 | Respawn timers (boss timers) | `bosstimer`, and the respawn half of `npchighlight` | `NpcSpawned`/`NpcDespawned`, NPC id and name, `GameTick`, the infobox chassis | requested 2026-12-09, **done** 2026-12-15 (step 705): **Boss Timers** draws a boss-drop icon and `m:ss` countdown when a listed 2009scape boss despawns; respawn ticks come from the server's own `npc_configs.json` through `tools/gen_bosses.py`, not from guesses. Seen live on the King Black Dragon: timer 0:30, red at 0:01, removed at respawn; a teleport away from the boss made no timer. See `docs/screenshots/boss_timers_kbd.png` and `boss_timers_kbd_last_seconds.png` |
| 30 | BigBeefDick (AI bot player) | none (new; no RuneLite counterpart) | a second headless 9Lite client, a local LLM, the plugin's own memory files | requested 2026-12-09, **in progress**: the plan is `BIGBEEFDICK_PLAN.md`. Done so far: headless mode with no window and a never-seen account logging itself in (step 421), the character design screen pressed through to the requested look (step 425), and the bot's own side panel with status, position, last trained skill and a drawn character model (step 426, `docs/screenshots/bigbeefdick_panel_step426.png`). The action layer is part built (step 427: it can fight and wear an item, and it cannot walk yet). Chat, the LLM, the Current Resources box and the memory are not built yet. A plugin named BigBeefDick spawns a second 9Lite client in a new headless mode (`-D9lite.botHeadless=true`, no window, offscreen canvas, 10 fps, no audio), logs it in as `BigBeefDick`, plays the real game through the client's own clicking and packet code, and lets a bundled llama.cpp server with Qwen2.5-0.5B-Instruct Q4 choose one action per decision from a fixed list (walk, attack, use, pick up, eat, equip, train, bank, say, wait). The panel shows the bot's status, tile, last trained skill and time, a render of its character in its gear, and a Current Resources box (CPU, RAM, GPU, I/O) updated every 5 seconds. Memory: a journal with a rolling summary, per-player notes with "seen X ago", and a goal that survives restarts. The personality is a crude but friendly 2007scape redditor. Ships off, like a plugin-hub plugin. Step 475: the panel works in the owner's client too, reading the bot's shared status file for its tile and its work, and a Start bot / Stop bot button sits under Status; the bot never starts on its own. Step 540: a **Stuck** button under them drops every job the bot is caught in - trip, bank, shop, cook, fishing, the rock it sticks to, the tiles it gave up on - and lets it plan again where it stands, so a loop ends without a stop and a fresh login  **Step 701 makes the chat remember the conversation**: each person has their own history of player lines and the bot's own replies (12 turns, 10 minutes), the model prompt sends the bot's earlier replies as assistant turns and the current line only once, a short answer to the bot's own question gets an immediate follow-up reply, and the fallback no longer repeats the same question. Measured live with two clients: `Tutbot11 what are you doing` -> `Just chilling here mate you`, then `Tutbot11 mining silver` -> `Nice mate good luck with the mining` (`docs/screenshots/bot_chat_context.png`).  **Step 717 adds random event handling**: the bot talks to Genie, Drunken Dwarf and Rick Turpentine, answers Sandwich Lady (reads the requested food from her line) and Certer (reads the three labels and presses button 8-10), picks Strange Plant's fruit, attacks hostile event monsters with their own Attack option even above the normal fight limit, and runs away from Swarm because it has no Attack option (`PROGRESS.md` Step 717). **Step 718 adds hostile-event survival**: while a hostile event owns the bot, it eats food below 60% hitpoints and runs away below 35% with no food so the server ends the event (README Known issues). **Step 719 adds the Mime event**: the bot reads the mime's animation and presses the matching interface 188 emote button until three performances succeed, then takes the reward and returns to where it came from. **Step 720 adds the Freaky Forester event**: the bot reads the requested pheasant from the dialogue, kills that pheasant, picks up its raw pheasant, hands it to the forester and enters the exit portal for the reward. **Step 721 adds the Pillory event**: the bot unlocks cage wall 6836, reads the lock and key model IDs on interface 189 and presses the matching key button three times until it escapes. **Step 722 adds the Surprise Exam event**: the bot talks to Mr. Mordaut, reads the pattern and option item IDs on interface 103 and presses the missing-item answer button until three questions are correct, then reads the door hint and opens the matching exit door. **Step 723 adds the Quiz Master event**: the bot answers the odd-model questions on interface 191 from the server's model sets and chooses the 1000 Coins prize. **Step 724 adds the Drill Demon event**: the bot reads Sergeant Damien's ordered exercise, uses the mat whose sign varbit matches it, and repeats until four correct exercises. **Step 725 adds the Candlelight event**: the bot walks to the candle stands, moves interface 178's camera to each unlit tall candle and lights it, closes the interface, then talks to Pious Pete for the reward. **Step 726 adds the Evil Bob event**: the bot asks the servant for the fishing spot, reads the cutscene direction, catches and uncooks the fish, gives it to Evil Bob and leaves by the portal. **Step 727 adds the Maze event**: the bot walks the loaded scene with its own BFS, opens the closed autowalk doors on the way, reroutes around a door that refuses from the current side, and touches the center shrine once inside the chamber; Maze chests are not opened. **Step 728 fixes the gear swap**: BotGear marks gear already worn at login as worn once, so the old weapon that drops into the bag does not replace the new one; a live Evil Chicken kill with an Abyssal whip dropped and picked up 83 Feathers. **Step 729 makes BotGear score the bag against the worn gear** from the bundled equipment table: it picks the best weapon by melee attack and strength, armour by defence and strength, and never puts a downgrade back on; a live run with a Rune scimitar before an Abyssal whip in the bag wielded the whip and kept it (`PROGRESS.md` Step 729). **Step 713 fixes the chat output**: bot lines use `JagString.of` instead of `JagString.parse`, so commas and other punctuation are not turned into `œ`, and the word "mate" is gone from every phrase, fallback, small-talk line and the model prompt (`PROGRESS.md` Step 713). **Step 715 fixes the walk clicks**: every bot walk waits for the tile it clicked before sending another, `walkTo` plans without sending a probe packet first, and urgent flees or aside steps may still replace a walk (`PROGRESS.md` Step 715). |
| 31 | Bank Value | `bank` | the bank item container and `ItemPrices` (GE price and high-alchemy value) | requested 2026-12-15, **done** (step 716) - RuneLite's `bank` plugin shows the bank's total value: GE total, high-alchemy total and exact bank value (`showGE`, `showHA`, `showExact`). The three settings are in the bank title; see the plugin table above and `docs/screenshots/bank_value.png`. |
| 32 | Android app | a separate Android project (not this Swing/JOGL shell), the 2009scape SD client/renderer path | **queued, absolute last, after BigBeefDick** (2026-12-16). The desktop shell cannot be ported; the feasible route is a separate `android/` app, SD first, with real-device testing. "Real OSRS mobile feel" is much harder, and HD is a large renderer project (months). No Android code has started. |

## Sidebar icons: RuneLite's, in colour (requested 2026-11-30, done 2026-11-30)

The sidebar is currently monochrome. `net.runelite.client.ui.LiteIcons` draws
every glyph itself in one grey (`210, 210, 210`): a gear for Configuration, two
boxes for Plugins, and the same three ascending bars for every plugin panel
button, so the XP Tracker entry looks like everything else.

RuneLite does not draw its sidebar icons: each navigation button gets the 16 px
PNG its plugin ships, and they are colourful. From
`runelite-master/runelite-client/src/main/resources`:

| Button | File | Size | Colours |
|---|---|---|---|
| Configuration | `net/runelite/client/plugins/config/config_icon.png` | 16x15 | 115 |
| XP Tracker | `skill_icons/overall.png` | 23x22 | 20 |
| Friend notes | `plugins/friendnotes/note_icon.png` | 20x17 | 180 |
| Grand Exchange | `plugins/grandexchange/ge_icon.png` | 17x15 | 156 |
| Loot tracker | `plugins/loottracker/panel_icon.png` | 20x20 | 41 |
| Plugin hub | `plugins/config/plugin_hub_icon.png` | 21x21 | 169 |

`PluginListPanel` does not put icons on the plugin *rows*; the colour comes from
the navigation buttons on the toolbar, which is where this work belongs.

**Done.** `@PluginDescriptor` gained `icon()` (a resource path, empty for the
drawn one); `LitePluginManager.PluginEntry.getIcon()` resolves it through
`LiteIcons.forPlugin`, which loads the resource once, caches it by path, and
falls back to a drawn icon per `configName`. `LiteNavigation` builds every
navigation button with the plugin's icon, and `LitePluginListPanel` puts the
same icon on each plugin's row, so the whole sidebar carries colour. The
descriptor has no RuneLite counterpart (RuneLite plugins pass the image to the
`NavigationButton` they build), so this is a documented 9Lite addition.

How it was done:

1. Give a plugin its own icon: an `icon` in `@PluginDescriptor` (resource path)
   or a drawn icon per `configName`, loaded once with `ImageIO`, falling back to
   the drawn one when the resource is missing, so a stripped classpath still
   shows something.
2. Copy RuneLite's own drawings for the buttons that match (Configuration, XP
   Tracker's overall bar chart, and whatever else gets a panel). Record every
   copied PNG in `docs/THIRD_PARTY.md` with its path, size and origin, the same
   way the code copies are recorded.
3. Keep the Jagex rule: do not copy Jagex-derived sprites. The 28
   `skill_icons/*.png` skill sprites are Jagex art and are already read out of
   the game cache at runtime by `plugins/xptracker/SkillIcons`; that stays.
   Ask the user before shipping any icon whose origin is unclear.
4. The Plugins button has no RuneLite counterpart (RuneLite opens the plugin
   list from its Configuration panel), so it keeps a drawn glyph or gets
   original 9Lite art; do not borrow the plugin hub icon for it.
5. Draw at the icon's own size on the 16 px grid without smoothing, so the
   pixel art stays crisp at 1x and 2x display scaling.

Remaining: when a plugin gains a panel, or a new plugin arrives, give it its own
icon in `LiteIcons` (or RuneLite's PNG where one exists). Configuration, Plugins,
XP Tracker, Notes, Loot Tracker and Farming have RuneLite's own PNGs: Farming
uses the watch that is RuneLite's button for its Time Tracking panel, which is
where RuneLite keeps farming (step 407).

`Quest helper` is feasible but is the largest single item: it needs a quest
database (steps, requirements, item ids) that does not exist in this repo, plus
the overlay layer for the on-screen arrow and hint. The overlay work is done and
its database has a first slice (the quest table and **Quest List** panel, step
93: names, points, journal button and progress varps for the 65 quests this server
tracks); the per-stage steps are still missing.

`Farming tracker` needs the 2009scape patch varbits; the RuneLite plugin's
patch table is written for OSRS and has to be re-derived. `timetracking` is only
a useful reference for the panel layout.

## Source that would help

Everything below can be read right now in
`runelite-master/runelite-client/src/main/java/net/runelite/client/plugins/`:
`xptracker`, `loottracker`, `grounditems`, `groundmarkers`, `tileindicators`,
`playerindicators`, `npchighlight`, `camera`, `fishing`, `woodcutting`,
`mining`, `timetracking`, `mousehighlight`, `interacthighlight`, plus the
supporting `runelite-api` classes already vendored in `shell/src/main/java`.

Not in this checkout, so the source would have to be supplied:

* **WASD** - a plugin-hub project, not part of RuneLite core.
* **Quest helper** - a plugin-hub project, not part of RuneLite core.
* **A full farming tracker** - RuneLite core only has `timetracking`.

## Shared pieces still to build

1. **Overlay layer.** Done. A Swing panel cannot be stacked over the game: RT4
   renders into a heavyweight OpenGL canvas, which hides lightweight siblings.
   The client instead calls `LiteHooks.drawOverlays()` from inside its own frame
   (after the interfaces, before the buffer is presented) and
   `plugins/overlay/OverlayLayer` paints the enabled plugins there with the
   client's own 2D rasterisers and pixel font, clipped to the 3D viewport.
   `OverlayPainter.paintOrder()` orders them into passes; the NPC indicators ask
   for the later pass so their names, hulls and respawn countdowns sit above the
   ground item labels, as RuneLite's layers do.
2. **World to screen projection.** Done. `rt4.LiteProjection` wraps
   `ScriptRunner.projectToScreen` — the projection the client already uses for
   overhead text, head icons and hint arrows, so it matches the scene by
   construction instead of re-deriving the camera maths. `OverlayGraphics`
   exposes it in canvas pixels and returns null for points behind the camera or
   outside the game view.
3. **Item names and prices.** Done. `net.runelite.client.item.ItemPrices` is the
   one place for all of it: `canonicalItemId` (a noted item resolves to what it
   notes), `highAlchemy` (60% of the shop value, rounded, as 2009scape derives
   it) and `price` (the market table, 0 when unknown), with `value` as the one
   answer for "what is this worth" (the market price, else high alchemy). Every
   plugin prices items
   through it, so the ground items plugin and the loot logger cannot drift.
   Market prices are optional and never fetched: `ItemPrices` reads a table from
   the jar if one exists, and `tools/gen_prices.py` bakes one in from the local
   2009scape Grand Exchange database. The table is **not shipped in the tree**
   (git ignored, see `THIRD_PARTY.md`), so a stock build prices by high alchemy;
   to add market prices run `python3 tools/gen_prices.py` from
   `rt4-client-master/` and rebuild resources.
4. **Event coverage.** From the client's own loop and its own choke points
   (`Rt4EventBridge`), plugins get `GameTick`, `GameStateChanged`,
   `StatChanged`, `ChatMessage`, `MenuEntryAdded`, `MenuOpened`,
   `MenuOptionClicked`, `NpcSpawned`, `NpcDespawned`, `ItemSpawned`,
   `ItemDespawned`, `PlayerSpawned`, `PlayerDespawned`, `GameObjectSpawned` and
   `GameObjectDespawned`. Locs are announced for server-driven changes (open a
   door, chop a tree, a loc respawns); the locs a region's map data places when
   the scene loads are not announced, because they would flood the bus with
   thousands of events per region and no consumer needs them yet - a plugin that
   wants them can walk `SceneGraph.tiles` instead (see `PROGRESS.md` step 45).
5. **Infobox columns.** Done as far as the mouse goes (step 347): RuneLite's
   layer model behind it (`InfoBoxManager.Layer` per group, `InfoBox.layer`),
   its box menu on a right click - **Detach**, **Flip**, and **Delete** on a
   detached group, added to the client's own right-click menu (step 348: the
   client takes overlay rows through `MiniMenu.appendOverlayEntry`, action code
   1602, and hands the click back with `LiteHooks.overlayMenuClicked`) - and
   dragging a column,
   which snaps to the nearest corner of the game view. Each column's corner and
   orientation are kept in the config (`infoboxoverlay` group), so what the player
   arranges survives a restart, which RuneLite does not do. Not ported: dropping
   one column onto another to merge them (RuneLite's `onDrag`), and the menu
   the client's own right-click menu (done in step 348; the rows sit under the
   game's first row rather than above it because the client sorts its menu before
   overlays add theirs).

## Order

Ordered by what unblocks the most work per hour, not by how flashy it is. Each
stage finishes before the next starts, because the later items reuse the same
plumbing.

**Stage 0 - foundations (done).** Overlay layer, world-to-screen projection,
the event bridge, NPC spawns/despawns, item spawns/despawns. Ground items and
tile indicators are built on top and are done (ground items as a full RuneLite
port; tile indicators without the fill).

**Stage 1 - the three gaps everything else waits on.** Small, each one unlocks
one or more features, and none needs new UI:

1. **Player spawn/despawn events.** **Done** (`PlayerSpawned`/`PlayerDespawned`
   with name, position, animation and orientation). Unblocks player indicators.
2. **Loc spawn/despawn events** (`GameObjectSpawned/Despawned`). **Done** for
   server-driven changes; map-load locs are deliberately left out for now. Both
   were checked live against the local server (step 45).
3. **Bundled item prices.** **Done** (`prices.json` + `ItemPrices`, with the
   alchemy rule fixed to 60%). Unblocks real lootbeam tiers, ground-item value
   colours and the whole loot logger.

**Stage 2 - overlays on the proven layer.** Highest payoff, lowest risk, all
reusing `OverlayLayer` and the projection:

4. **Player indicators** (needs 1). **Done** - name list with wildcards, tinted
   tile and the name above the head, on the `PlayerSpawned`/`PlayerDespawned`
   events. Verified in game against a second client: the fill, the outline and
   the name all followed a walking player (`PROGRESS.md` step 50). The wildcard matching moved into `plugins/lite/NameList`, which the
   NPC indicators now use too, and the tile drawing into
   `OverlayGraphics.drawTile`, so the two plugins draw and match identically.
5. **Loot logger** (needs 3; `ItemSpawned` already exists). **Done** - the
   pickup matcher (`ItemDespawned` plus a backpack gain within 2 ticks), a
   console line per pickup and a panel with the running total and one box per
   pickup, priced by high alchemy. Seen in game with 25 air runes and 25 bronze
   arrows picked up from the ground, `::item` correctly not logged, and both
   the empty and filled states of the panel (`PROGRESS.md` step 51).
6. **Tile indicator fill**. **Done** - the translucent fill under the
   destination, hovered and current tiles, in each one's own config colour,
   completing the tile indicators.

**Stage 3 - skill helpers.** Small, self-contained, and they share the
`StatChanged` plumbing: fishing, woodcutting, mining, in that order (most
useful first, same shape each time).

1. **Fishing**. **Done** - the spot overlay with tiles and names, its id table
   taken from the server's own fishing data, and the session panel (fish count,
   fish/hr, timeout) counted off the catch lines. Seen in game at the Lumbridge
   river and in the swamp (`PROGRESS.md` steps 52 and 56). Spot icons, the red
   "NOT fishing" title are done; the spot icons are done in step 661. The OSRS
   minnow/trawler options are still open, for the reasons in those steps.
2. **Woodcutting**. **Done** - the session overlay (logs, logs/hr, timeout), counted
   off the chat line. Seen in game chopping normal trees west of Lumbridge
   (`PROGRESS.md` step 53), the bird-nest notice through the client's
   notification box (step 59), the stump respawn timers (step 61) and the red
   "NOT woodcutting" title (step 62).
3. **Mining**. **Done** - the session overlay (ores, ores/hr, timeout), counted off the
   chat lines. Seen in game in the Lumbridge Swamp mine (`PROGRESS.md` step 54).
   Rock respawn timers are done (measured, step 60), the red "NOT mining" title is done (step 62);
   the varbit-driven rock overlay is still open, for the reasons in that step.

**Stage 3 is complete.** Its three items are done; what the backlog still holds
is Stage 4's (blocked on source or data that is not here) and the small open
pieces named in each step.

**Notifications** are one channel in the shell (`LiteNotifier`), fed by RuneLite's
`NotificationFired` event; the woodcutting bird-nest notice, idle notifier and
Boosts threshold notice use it (`PROGRESS.md` steps 59 and 667). The notice box
is drawn in the top pass above the interfaces, because the minimap covers the
top-right corner during the scene pass (step 667).

**Ground markers** (the second half of requested item 5) landed after Stage 3,
since it reuses the hover scan and the tile drawing but needed its own menu
handling. See `PROGRESS.md` step 58.

**Stage 4 - the big ones, last.** Each is large or needs source/data that is not
here, so nothing else should wait on them:

7. **WASD** - **done** (step 72): the hub project's source is not in this
   checkout, but the behaviour did not need it - the keys walk through the
   client's own walk destination, so that item is closed.
8. **Farming tracker** - **first slice done** (step 73): the patch varbits are
   derived from 2009scape's own farming data and the panel shows each planted
   crop with its countdown, and the check-health, grown, stump and chopped
   fruit-tree states are labelled (step 74). RuneLite's patch-type pages are in
   as a 3 x 3 tab bar (step 662): All, Herb, Tree, Fruit, Special, Flower,
   Allotment, Bush and Hops, with the compost bins on All and Special only.
   Attunement is in too (step 663): **Only show clicked patches** filters to the
   patches and bins you have clicked, saved in the config. Step 733 adds
   the nearby list, compost and protection on the patches (the bins themselves are
   done, step 78); the farming tracker is complete apart from the next growth tick. It is in the sidebar as a panel now, like
   RuneLite's Time Tracking tab (step 75).
9. **Quest helper** - the largest item: needs a quest database that does not
   exist in this repo, plus everything from Stages 1 and 2.

**Running alongside (checks, not build items):** the lootbeam and ground-item
labels need a look on the real GPU, and the Ground Items Alt hotkey needs a
check on KDE, where Alt is often taken by the window manager.

Sidebar icons are independent of that order and can land at any point; they
only touch `LiteIcons`, `NavigationButton` and the plugin descriptors.

## Done on request

* **Player name in the title bar** (requested 2026-11-30, done 2026-11-30). The
  window reads `9Lite - <name>` once a login succeeds. The vendored `ClientUI`
  already did the work: its `GameStateChanged` handler polls
  `Client.getLocalPlayer().getName()` and sets the title when
  `RuneLiteConfig.usernameInTitle()` is on. Three things were missing
  underneath, and all three are now in `Rt4ClientAdapter`:
  * `getLocalPlayer()` returned null. It now returns a dynamic proxy for
    `net.runelite.api.Player` whose `getName()` is the player's name and whose
    other methods answer their type's default, because the title is all the
    shell asks a player for today.
  * `getLauncherDisplayName()` returned null; it now returns the same name, so
    the title set during startup also carries it.
  * The name itself comes from `Player.usernameInput` (title-cased, the login
    name of the session that is running), falling back to
    `PlayerList.self.username`. `self.username` arrives with the appearance
    packet, and reading it first meant the title could keep the name from the
    previous session after logging out and back in as somebody else.
* **`ClientThread` now keeps its contract** (`rt4/Rt4ClientThread`). RuneLite's
  `ClientThread.invokeLater` runs a supplier on the client thread and calls it
  again on later ticks until it returns true; the shell used to run it once and
  drop it, which broke the title's "keep asking until the player exists" loop.
  Queued work now runs from the game tick, and unfinished suppliers stay queued.
  Nothing else in the shell calls `invokeLater`/`invoke`.

The title drops the name on logout only when `ClientUI` next re-titles; its
handler listens for `LOGGED_IN` alone, exactly as upstream RuneLite does, so the
last name stays visible on the login screen. That is RuneLite's behaviour, not a
9Lite regression.

## Defaults vs RuneLite (audited 2026-12-03)

"Looks like RuneLite" includes *starting up* like RuneLite, not just being able to reach the same
state by hand. Both codebases use the same mechanism - `@PluginDescriptor(enabledByDefault = ...)`
with the annotation defaulting to `true` - so the two default tables are directly comparable.

### Method

Read every plugin descriptor in `2009scape-master`'s RuneLite copy and in `shell/src`, took the
*effective* default per plugin directory (explicit value, else `true`), and intersected: 45 plugin
directories on our side, 139 in RuneLite, **35 in common**. Each of the 15 mismatches below was
then confirmed by grepping that plugin's descriptor in RuneLite by hand, not just from the parse.

### The 15 deviations

| Plugin | RuneLite | 9Lite | Ours is... |
| --- | --- | --- | --- |
| minimap | on (undeclared) | ~~off~~ **on** (fixed, step 226) | — |
| combatlevel | on (undeclared) | ~~off~~ **on** (fixed, step 226) | — |
| screenshot | on (undeclared) | ~~off~~ **on** (fixed, step 226) | — |
| playerindicators | on (undeclared) | ~~off~~ **on** (fixed, step 226) | — |
| tileindicators | **off** | on (explicit, kept on, step 734) | fills the missing walk-target marker |
| woodcutting | **off** | ~~on~~ **off** (fixed, step 734) | — |
| mining | **off** | ~~on~~ **off** (fixed, step 734) | — |
| statusbars | **off** | on (explicit, kept on, step 734) | fills the missing HP/prayer orbs |
| menuentryswapper | **off** | on (explicit, kept on, step 734) | useful, silent until used |
| keyremapping | **off** | on (explicit, kept on, step 734) | WASD and Press Enter to Chat |
| customcursor | **off** | ~~on~~ **off** (fixed, step 244) | — |
| idlenotifier | **off** | ~~on~~ **off** (fixed, step 244) | — |
| inventorytags | **off** | ~~on~~ **off** (fixed, step 244) | — |
| chatnotifications | **off** | on (explicit, kept on, step 734) | useful, silent until used |
| logouttimer | **off** | ~~on~~ **off** (fixed, step 734) | — |

### Reading it

Two different stories, and they are not equally defensible:

* **RuneLite on, 9Lite off (4).** All four are explicit `false` in our source, so somebody chose
  them, but from a player's side this is the visible one: a RuneLite player starts with the minimap
  zoom, combat levels, screenshots and player highlights available and a 9Lite player does not.
  (Note our `minimap` plugin is wheel-zoom, not the minimap widget itself, which exists either way.)
* **RuneLite off, 9Lite on (8).** Three of the original eleven were flipped to RuneLite's values in step 244 (`customcursor`, `idlenotifier`, `inventorytags`, all no-ops or nags); the eight left are a product call, sheeted in `DEFAULTS_DECISION.md`.
* ~~**RuneLite off, 9Lite on (11).**~~ These are the "extra" overlays and input helpers. They are on
  because each was built here as a headline feature of the port, and turning them off would remove
  something a 9Lite player may already rely on - `menuentryswapper` and `tileindicators` in
  particular are large, deliberate pieces of work.

### What was done about it

**Step 226 fixed the first group:** the four that RuneLite enables now default on here too, verified by reading the shipped AppImage's descriptors (42 descriptors, 34 on at that point, 35 after step 227).

**Step 227 checked the other side**, including the three names that differ between the trees, and
found one more additive mismatch plus two false alarms. Of the plugins 9Lite shipped off,
`antidrag`, `chatfilter`, `entityhider`, `interacthighlight` and `metronome` are off in RuneLite
too (match). `timers` corresponds to RuneLite's **`timersandbuffs`**, which is **on** by default, so
`timers` was flipped on as well. `commands` is *not* RuneLite's `chatcommands` - ours runs server
commands and teleports from a panel, which RuneLite has no equivalent of - so it stays off; and
`movement` has no counterpart, so nothing changed.

**Step 734 applied `DEFAULTS_DECISION.md`:** `woodcutting`, `mining` and `logouttimer` were
flipped off to match RuneLite. `tileindicators`, `statusbars`, `keyremapping`, `menuentryswapper`
and `chatnotifications` stay on, now with an explicit `enabledByDefault = true` and the reason in
the source. On a fresh profile `--plugin-toggle-test` reports **49 plugins, defaults on:35,
off:14, failures:0**. Existing profiles keep their saved values because stored values win over
defaults.
