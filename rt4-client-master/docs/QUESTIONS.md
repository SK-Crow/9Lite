# Open questions

1. **The configured test server is offline.** — **Resolved in Phase 0b.** The
   server in `2009scape-master/` was built and run locally with JDK 11 on 43595;
   the client logged in, and HD/SD plus MSAA were measured. See
   `docs/RUNNING.md` and `docs/RECON.md` §12. `test.2009scape.org` is still
   offline, but it no longer blocks runtime work.

2. **Should `client/plugins` be built for testing?** — **Resolved by AGENTS.md
   Phase 1:** implement the camera behaviour in core; the plugin path stays out
   of scope. A stock run still loads no plugin classes.

3. **Which JDK do you want recorded as canonical?** — **Resolved:** JDK 11 is
   the build/run JDK (Gradle 7.4.2), recorded in `docs/RUNNING.md`. JDK 25/27
   cannot drive this Gradle; JDK 17 was not tested.

4. **Which quest ids does the in-game quest journal colour from?** — **Resolved
   (step 203): the same per-quest varp the panel reads, but the server rewrites it
   from its own stage map every time the tab is opened, so `::setvarp` cannot
   change it.**
   `QuestRepository.syncronizeTab` sets quest points into varp **101** and then, for
   every quest, sets that quest's own varp (or varbit) to a value mapped from its
   stage by `Quest.getConfig`: `stage 0` -> `configs[1]`, `1..99` -> `configs[2]`,
   `>=100` -> `configs[3]`. Those are the ids the cache's quest interface colours
   from - Knight's Sword is varp 122, exactly as the panel reads.
   The catch is direction: the varps are *derived* from the server's in-memory
   `quests` map (`quest index -> stage`), not the other way round. `::setvarp 122 0 7`
   wrote the wire value only, and `TOPLEVEL` button 40 - the quest tab itself -
   runs `syncronizeTab` (`MainGameInterface.kt`), so opening the journal rewrote 122
   back to the mapped "not started" value. The panel looked green because it read
   the raw varp before that happened; "Quest Points: 0" stayed red because that is
   varp 101, which counts only quests whose *repository* stage is >= 100.
   To move the journal, move the map: `::quest` prints each quest's index and stage,
   `::setqueststage <index> 100` sets the stage (and `::allquest` completes them all),
   then clicking the quest tab re-syncs the colours. A quest helper reading the same
   varps is correct; nothing else depended on this.
   **Run in game (step 204), and the display half is still open:** with a mainland
test character, `::quest sword` reported The Knight's Sword index 22 stage 0,
   `::setqueststage 22 100` reported success, the quest tab was clicked (the
   `TOPLEVEL` button 40 that runs `syncronizeTab`), and the list still drew the quest
   in red with "Quest Points: 0" - both on the open interface and after reopening it.
   `::setvarp 122 0 7` with the journal open also changed nothing. So the server does
   push the varps as described, but **this client never recolours the quest list**:
   either the cache interface's colour logic is not run/refreshed by our client, or
   2009scape never sends per-quest text for interface 274 at all. Settling which needs
   the interface's script disassembled. The panel and the journal disagree because the
   journal never updates, not because they read different varps.
   **Answered by source in step 363: there is no colour logic to run.** The
   2009scape server has no code for interface 274 at all (`grep -rn "274"` over
   `Server/src/main` finds only a hairstyle constant and two unrelated ids), and
   `QuestRepository.syncronizeTab` sends nothing but varps and varbits - no text,
   no colour. On the client side, `dumps/498/498_interface_dump.txt` shows 274 as
   a list of static child texts ("Quest Points: 0", "Free Quests", then one child
   per quest name), and none of the 5,378 cs2 scripts in
   `2009scape-master/dumps/scripts/` mentions widget 274 - the only script that
   writes a quest panel is `2166_quest_points`, and it writes widget (190,2),
   which in this cache is an unrelated shape quiz. So the journal's red list is
   its static text, not a colour the client failed to update, and the accurate
   view of quest state in this tree is the 9Lite **Quest List** panel, which is
   generated from the server's own quest configs. Colouring the journal itself
   would be an addition, not a repair: the next step for it is RuneLite's
   `questlist` behaviour, rewriting the row text from `QuestData` (the journal
   rows are the same names, and `QuestData` already carries each quest's varp,
   varbit and its three stage values), which is recorded in `PROGRESS.md` step
   363.
   **Corrected by observation in step 365: the list does recolour, by itself.** With 9Lite's
   own journal code switched off, one headless session showed the whole list green after
   `::allquest`, ``::setqueststage 14 0`` turning "Black Knights' Fortress" red within the
   same second, and ``::setqueststage 14 10`` turning it green again
   (`docs/screenshots/questjournal_{complete,notstarted,inprogress}_step365.png`). 9Lite writes
   only green and amber, so the red row can only be the game's. So the step 363 reasoning -
   "static text, no script, nothing recolours" - was wrong somewhere: the rows do change with
   the state. (Step 367 measured the three colours: red when unstarted, (255,255,0) yellow when in
   progress, green when complete - so the journal already uses RuneLite's scheme and there is
   nothing for 9Lite to add there.) What still is not known is
   the mechanism (no cs2 script in the dump references widget 274 and the server sends no text
   for it), so a helper should not try to drive those rows. The per-stage journal prose does
   exist, though: `Quest.drawJournal` writes it into interface 275 when a quest is opened.

5. **The local test character is back on Tutorial Island.** — Resolved (step
   103). The Commands panel sends `::` commands without the chat line, so a
   character on the island can be teleported off it: clicking `Lumbridge` in the
   panel moved the test account to the mainland, and typing `to varrock` in its
   field and pressing Enter moved it again. The tutorial interface still shows
   its "speak with Terrova" line - the stage is not marked complete - but testing
   is no longer blocked. Original note: The account
   logged in this session (name `Testtest12`, same one used since step 82) came up at
   tutorial stage 71 - "You have almost completed the tutorial. All you need to do
   now is teleport to the mainland. Just speak with Terrova" - instead of in
   Lumbridge. That step owns the chatbox, so `::` commands could not be typed, and
   no NPC with a drop table was in reach; the Skippy skip (`SkipTutorialDialogue`,
   stage 71 at 3141,3089) is what put it there. Walking to Terrova and finishing the
   tutorial in a real session is the fix; it is a one-off character state, not a
   client bug, and steps 95-96's in-game checks are waiting on it.

6. **Is the login screen's username field editable at all?** — **Resolved (step
   202): the username is not, the password is, and a headless session can create
   a new character.**
   The Log In page's username box shows the account the client already has (the
   interface script reads `Player.usernameInput`) and ignores keystrokes: typing
   into it changed nothing, it never drew a caret, and pressing Enter produced no
   connection attempt. Clicking the **password** box and typing does work (12
   characters drew 12 stars), which is why the original test concluded the screen
   was read-only — it typed into the username box.
   A fresh character is still reachable: `Main Menu` -> `Create Account` -> Next
   through the date-of-birth and country pages -> the Username page takes typed
   text -> Next reports it available -> `I Agree` -> password twice -> `Create`
   -> "you have created your account" -> `Log In` and type the password. Done once
   on 2026-12-03 against the local server it created `Litetest01` on Tutorial
   Island (server log `[Player] Litetest01 initialising...`, title bar
   `2009Lite - Litetest01`). Recipe with screen coordinates in `RUNNING.md`.

   **Correction (step 304).** The field is not editable *when it already holds a name*, which is
   what step 202 tested. On a fresh data directory it is **empty and accepts typed text**: with
   plugins off (so the stock `RememberMyLogin` store is not read) the username box started blank,
   `xdotool type lite1litel` filled it, the password box took `testpass1`, and **Log In** worked
   against the local server (`[Player] Lite1litel initialising...`). So a headless/GPU session can
   log in without the Create Account flow; only a *prefilled* name locks the field.

7. **Where does the fixed inventory get its slot geometry?** — Resolved (step
   172), and both plugins it was said to block already exist: `inventorytags` and
   `itemstats` are implemented and registered in `LitePluginManager`, and Inventory
   Tags paints through `InventoryBounds.absoluteSlotBounds`. The geometry comes
   from the client itself: slots are 32x32 with 10 and 4 px gaps (the loop in
   `Cs1ScriptRunner` step 134 quotes), and the absolute position is
   `Component.liteDrawX/Y`, which the layout pass records and which the probe
   showed valid and consistent with the fixed layout (step 171:
   `slot0 Rectangle[563,213,32,32]` on a 765-wide canvas, where 765 - 190 - 12 =
   563). `drawOrigin` still returns null before the first draw, and the value can
   belong to the previous canvas size for a frame after a resize. Original note:
   the item-index-to-slot constants were not exposed and there was no
   hover-a-component API.

8. **Is the product name "9Lite" or "2009Lite"?** — Answered (see 8b): the visible name is 2009Lite.
   `AGENTS.md` says the intended difference from RuneLite is the product name
   **2009Lite**, but every user-visible string in the build says **9Lite**: the window
   title (`LiteUI.TITLE`), the look-and-feel's `getName()`/`getDescription()`, the
   notification title, the AppImage (`9Lite-1.0.0-x86_64.AppImage`), the data directory
   (`9lite-config.json`, `NINE_LITE_DATA_DIR`) and the docs. Renaming the title bar alone
   would make it disagree with the AppImage and the repo folder, so nothing was renamed
   in step 210. If the answer is 2009Lite, the title, LAF name, notifier title, AppImage
   file name, `.desktop` entry and the doc headers all need to change together.

## 8b. (answered) Naming: 9Lite or 2009Lite

Resolved on the user's instruction to follow through: the **visible** name is now **2009Lite**,
per `AGENTS.md`. On-disk identifiers (`~/.9lite`, `NINE_LITE_DATA_DIR`, `9lite.*` system
properties, packaged paths, package namespace) were left alone so existing installs keep working.
See `PROGRESS.md` steps 222 and 223. The docs sweep is done too: the current-state docs
(`README_2009LITE.md`, `RUNNING.md`, `SETTINGS.md`, `THIRD_PARTY.md`) use 2009Lite, and every link
to the renamed file was fixed. What still carries the old name, deliberately: the dated log's
entries, planning docs quoting requests, and on-disk paths (the AppImage file name, `~/.9lite`,
the packaged directories) - see step 222 for why.

## 8c. (answered) Naming, again: 9Lite

On the user's instruction the visible name is **9Lite** again, reversing 8b (step 302): the window
title, the look-and-feel name and description, the notification title, the shutdown thread, the
AppImage output name, the `.desktop` entry, the `--config-items-test`-adjacent docs and the
current-state docs (`README_9LITE.md` - renamed from `README_2009LITE.md` - `RUNNING.md`,
`SETTINGS.md`, `THIRD_PARTY.md`, `PLUGINS.md`, `DEFAULTS_DECISION.md`). On-disk identifiers were
already `9lite` (`~/.9lite`, `NINE_LITE_DATA_DIR`, `9lite-config.json`, `9lite.*` system properties),
so nothing had to move and existing installs keep their settings.

Two things were left alone on purpose:

* `AGENTS.md` still says 2009Lite. It sits at the repo root, outside `rt4-client-master/`, which is
  the only folder this work may edit; the one line under **Goal** needs changing by hand.
* The config *group key* `runelite` and the copied RuneLite class names stay. Renaming the key would
  orphan every saved setting, and the class names are the attribution `THIRD_PARTY.md` requires.
\1

> **Partly resolved (steps 226-227).** The additive half is done: `minimap`, `combatlevel`,
> `screenshot`, `playerindicators` and `timers` (RuneLite's `timersandbuffs`) now default **on**, as
> RuneLite's do, verified in the shipped AppImage (42 descriptors, 35 on, 7 off). What remains open is only the subtractive half - the
> eleven plugins RuneLite disables and 9Lite ships enabled - because turning those off removes
> working features from new players.
>
> **See `DEFAULTS_DECISION.md`** (step 238): a per-plugin sheet of what each of the eleven does at
> its defaults here, whether a new player sees it, and exactly what turning it off would cost.
> Headline: two of them (`customcursor`, `inventorytags`) do nothing at their defaults, so they are
> free to flip; three (`tileindicators`, `statusbars`, `keyremapping`) fill gaps the 2009scape
> client has - the core draws no walk-destination marker at all, there are no hitpoints orbs, and
> key remapping is also what turns on "Press Enter to Chat".
>
> **Applied (step 244).** `customcursor`, `inventorytags` and `idlenotifier` now carry
> `enabledByDefault = false`, matching RuneLite. Measured on the shipped AppImage with a fresh
> profile: **42 descriptors, 32 on, 10 off** (was 35 on, 7 off), the three named in the off list,
> and a right-clicked battleaxe shows no **Tag item** entry. The remaining eight are a taste
> call: my suggestion is to keep `menuentryswapper` and `chatnotifications` on, and to decide
> `tileindicators`, `statusbars`, `keyremapping`, `logouttimer`, `woodcutting`, `mining` on how
> much of RuneLite's exact default list matters against features the base 2009scape client lacks.

Audit (2026-12-03, `PLUGINS.md` "Defaults vs RuneLite"): 15 of the 35 shared plugins start in a
different state than RuneLite's. Four that RuneLite enables are off here (minimap zoom, combat
level, screenshot, player indicators); eleven that RuneLite disables are on here (tile indicators,
woodcutting, mining, status bars, menu entry swapper, key remapping, custom cursor, idle notifier,
inventory tags, chat notifications, logout timer).

Matching RuneLite exactly means flipping all 15, which **turns off** menu entry swapper and tile
indicators for new players. Not matching means 2009Lite's first launch differs from RuneLite's.

Recommendation: match RuneLite (it is one line per plugin), but it is a product call, so it is
waiting for an answer rather than being changed.

> **Resolved (step 734).** The recommendation in `DEFAULTS_DECISION.md` is applied:
> `woodcutting`, `mining` and `logouttimer` now declare `enabledByDefault = false`, matching
> RuneLite. The five plugins kept on carry an explicit `enabledByDefault = true` with the reason:
> `tileindicators`, `statusbars` and `keyremapping` fill gaps in the base 2009scape client, and
> `menuentryswapper` and `chatnotifications` are useful and silent until used. Existing profiles
> keep their saved setting. `--plugin-toggle-test` on a fresh profile reports
> **49 plugins, defaults on:35, off:14, 0 failures**; the remaining on/off differences from
> RuneLite are the five intentional keepers.

## 10. Should the repo's `./gradlew :client:run` keep loading the stock RT4 plugins?

> **Measured (step 253).** They load from the checked-in `client/plugins/` (286 tracked files) and
> include `GroundItems`/`KondoKit`, which fetch `https://cdn.2009scape.org/gedata/latest.json` at
> startup: 111 samples of established TLS sessions over 160 s, one destination resolving exactly to
> `cdn.2009scape.org` (172.64.80.1), plus `GroundItems: Loading Remote GE Prices` in the log. The
> **product is unaffected** - the AppImage has no plugin directory, so the no-phone-home result
> stands for it.
>
> Options:
> (a) leave it as it is and keep the docs accurate (current state);
> (b) set `"loadPlugins": false` in `client/config.json` - measured to give zero non-loopback
> sockets and to drop the upstream xp-tracker panel and overlay, at the cost of the stock plugins;
> (c) delete the nine folders from `client/plugins` - 286 tracked deletions, so it is your git call.
>
\1
>
> **Resolved (step 302): option (b), and made the default.** `loadPlugins` is `false` in
> `GlobalJsonConfig` and in the shipped `client/config.json`, so the stock plugins are not scanned at
> all - in a repo run as well as the AppImage. The nine folders stay on disk because deleting 286
> tracked files is a git call; with the switch off nothing reads them, and `"loadPlugins": true`
> brings them back for a dev who wants them.

## 11. A dead server leaves the client on "Connecting to update server" with no message

> **Measured (step 257).** A fresh data directory pointed at a closed port logs
> `error_game_js5connect` and keeps retrying `openSocket(127.0.0.1:43600)`; the window shows a black
> screen, the sidebar, and "RuneScape is loading - please wait… / Connecting to update server" with
> the bar at zero, indefinitely. `GameShell.error()` would open `error_game_js5connect.ws` in a
> browser to explain it; hosted in the shell that navigation throws inside its own `try`/`catch`, so
> the only record is a log line nobody sees.
>
> Options: (a) leave it and keep it documented (current state); (b) after N failed update-server
> attempts, show a dialog or a line on the loading screen naming the host and port; (c) put the
> failing step in the window title. (b) and (c) are new UI, so they are your call rather than mine.
>
> **Partly done (step 276): (c), the smallest version.** `GameShell.error` now tells the shell
> (`LiteHooks.fatalError`), and the shell puts the reason in the window title -
> `2009Lite - Cannot reach the update server at 127.0.0.2 - is it running?` - with the host and port in the
> log.\1
>
> **Done (step 302): option (b).** `Rt4EventBridge.fatalError` now also opens a popup
> (`net.runelite.client.ui.LiteErrorDialog`) that names the host it dialled, the config keys to edit and
> a Close button; the window title from step 276 stays, and the log still carries the host, the port and
> `error_game_<name>`. Built offline by `--error-popup-test`; opened for real against a closed port on
> the rebuilt image. What is left of this question is #12 (which server ships), which step 279 answered. (which server ships) and, if you want one, an in-window message instead of the title.

> **Owner's call and resolution (steps 735-736):** the loading line under the bar now reads
> `Cannot reach server, retrying...` when the update server is unreachable. The core client shows it
> in place of `Connecting to update server` (`LocalizedText.MAINLOAD_RETRY`, shown through
> `mainLoadSecondaryText`), keeps retrying on `js5connect`/`js5io` instead of stopping, and still
> stops on the terminal errors (`js5connect_outofdate`, `js5crc`, `js5connect_full`). The popup and
> window title from steps 276 and 302 stay until the update server answers; then the title returns
> to `9Lite` and the popup closes (step 742). What is left is #12 (which host the shipped config points at).

## 12. What server should the shipped config point at?

> **Measured (step 260).** The AppImage bundles `client/config.json` as-is, and that file currently
> has `ip_management` and `ip_address` = **`127.0.0.1`** (ports 43594/43595) because this tree was
> pointed at the local test world in Phase 0b. `GlobalConfig.DEFAULT_HOSTNAME` is
> `test.2009scape.org`, which Phase 0 found offline. So a fresh install connects to nothing, and
> with the silent failure in #11 the user gets a frozen "Connecting to update server" and no clue.
> The README said the bundled config pointed at `192.168.0.16` (the upstream author's LAN) - that is
> no longer true and has been corrected.
>
> Options: (a) keep `127.0.0.1` and require the user to run the bundled server or edit the config
> (current state, documented); (b) ship a real public host once there is one to ship; (c) ask on
> first run - a dialog that writes the host - which also fixes #11 in the same place. All three are
> product calls, so this one is yours.
>
> **Resolved (step 279): option (b).** There is a public host to ship, and it is not a guess:
> 2009scape's launcher keeps its profiles in
> `gitlab.com/2009scape/tools/remote-config/server_profiles.json`, whose entry for **"Live server"**
> is `ip_management`/`ip_address` = `play.2009scape.org`, ports 43594 / 43595 / 43595 - the same
> field names and values this client's `config.json` uses. Measured from here:
> `play.2009scape.org:43595` accepts (the client logged `openSocket(play.2009scape.org:43595)`, loaded
> the cache and reached the login screen), while `:43594` refused this machine's connection probe -
> the game socket only opens for a real login attempt, which needs an account. `client/config.json`
> now ships `play.2009scape.org`; a fresh install therefore reaches the login screen instead of a dead
> localhost. Option (a) remains the documented path for local play, and (c) is still open if a
> first-run prompt is wanted.
>
> **Done (step 853): option (c), a first-run server dialog.** The AppImage launcher
> (`tools/appimage/9lite`) and the Windows launcher (`tools/windows/9Lite.bat`) now leave a
> `9lite-first-run` flag beside a freshly copied `config.json`. On the next start the shell
> (`net.runelite.client.ui.LiteHostDialog`, called from `LiteUI.main` before the game starts)
> shows a modal dialog, `Which server do you want to play on?`, with the current host filled in
> and `Skip` / `Save` buttons. `Save` checks the host name, writes `ip_management` and
> `ip_address` in `config.json` and keeps every other key (a missing file is created with the
> default ports); `Skip` keeps the current config; both remove the flag, so the dialog appears
> once per fresh data folder. To see it again, create an empty `9lite-first-run` file in the data
> folder. Verified offline with `--host-dialog-test` and live through the launcher script from an
> empty data folder: the dialog appeared prefilled with `play.2009scape.org`, typing `127.0.0.1`
> and pressing `Save` wrote both address keys, kept `world` 1, `server_port` 43594 and
> `msaaSamples` 4, removed the flag, and the client then logged
> `openSocket(127.0.0.1:43595)` and `Cannot reach the update server at 127.0.0.1`; a second start
> on the same folder showed no dialog, the plain `9Lite` title, and connected to `127.0.0.1`.
> The Windows launcher change was not run.

## 13. Is a nine-gigabyte scene acceptable? (scene size has a floor, no ceiling)

> **Measured (step 262).** `GlobalConfig.setSceneChunks` clamps only the bottom (`Math.max(13, n)`,
> then odd-rounding), so a stored or typed `sceneChunks` of 999 reaches the client. The cache then
> clamps it to `392 x 392 tiles (49 chunks)` - correctly, and with a clear log line - but that scene
> costs **8.7 GB RSS** and asks JS5 for 15,625 regions, 14,656 of which have no map data at all
> ("their ground is impassable"). Nothing crashed; it is just enormous, and a user can type the
> number into the "Scene size (chunks)" spinner, which declares no bounds.
>
> Options: (a) leave it - the cache clamp keeps it correct, and extended scenes are the point of the
> feature; (b) clamp the stored value (and the spinner) at something like 21 or 25 chunks, roughly
> 1-2 GB, and log the clamp; (c) keep the size but gate on free memory, so big scenes are allowed on
> a workstation and refused on a small laptop; (d) leave the ceiling but make the log line say what
> it will cost ("about 9 GB"). (a) and (d) are free; (b) and (c) are small changes to code that is
> otherwise finished, so they are your call.
>
> **Partly done (step 275).** (b)'s free half and (d) are in: `GlobalConfig.MAX_SCENE_CHUNKS = 63` now
> holds a stored value to the same range the spinner declares (999 -> 63, logged), and a scene of 25 chunks
> or more prints its tile count and an RSS estimate (`about 2.3 GB` at 25, from a two-point fit). Measured
> after the change: 999 -> 63 -> cache-clamped 51 chunks, **72 region requests instead of 15,625**, and
> **5.33 GB** instead of 8.7 GB; 25 chunks 2.36 GB; the 17-chunk default 0.92 GB and silent. That leaves
> the actual product call: whether the ceiling should come down to 21-25 chunks (1-2 GB on the same fit)
> or be gated on free memory.
>
> **Resolved (step 280): option (c), a heap gate, with (b)'s ceiling left at 63.** `setSceneChunks` now
> estimates a size's cost (1.4 GB + about 23 KB/tile, the step-275 fit) and, for anything above the
> shipped default, refuses a size that would want more than 60% of `Runtime.maxMemory()`, logging the
> cost, the allowance and the size it settled on. Measured: 63 chunks on a 3 GB heap ->
> `needs about 7.4 GB, this heap allows about 1.9 GB -> 17 chunks`, and the built scene came back
> `scene 17 chunks (136 tiles)`; 63 chunks on this machine's default 16.8 GB heap -> allowed, `scene 63
> chunks (504 tiles)` built; the default 17 -> no gate line at all. The default is exempt so a small
> machine never gets less than today, and the stored setting is not rewritten, so a later launch on a
> bigger heap can use the size asked for.

## 14. (answered) Can a tracked quest's row ever show crossed-out lines?

No, so the row does not try. The Quest List's journal block prints the crossed-out lines it reads off
interface 275, and step 378 was going to give the rows the same treatment. 2009scape only strikes a
journal line where the quest's own prose asks for it: `Quest.line` turns `---` into `<str>`, and grepping
the server content for `---` finds Cook's Assistant, Elemental Workshop I and II and The Fremennik Trials
(none of them tracked by `QuestData`), plus A Soul's Bane's `"--- QUEST COMPLETE ---"` on its stage-100
page. A completed row shows no steps at all, so no tracked quest can produce one: a struck line in a row
would be unreachable code. The block keeps the feature, because it is shown for whichever sheet the
player opened, tracked or not.

## 15. (answered) Where should the raw chicken picture on the cook dialog sit, and how bad is it in HD?

Step 386 measured the raw shrimps picture as complete and the raw chicken picture as cut flat across the top (neck
and both leg stubs end together at y = 523) in SD, where the dialog preview is drawn by the software model renderer.
The bag icon of the same chicken is intact, so the model is fine and only the dialog preview cuts it. The owner saw
the chicken look "off" in HD, which cannot be run here (JOGL segfaults headless, reproducible), so whether HD cuts it
the same way, cuts it more, or shows something else is unknown.

What would settle it: a screenshot of the cook dialog with raw chicken in HD, and whether the cut is at the same
height as `screenshots/cookall_dialog_raw_chicken_sd_top.png`. If HD is worse, the difference is in
`GlRenderer.setupModelPreview` (preview scale and near plane) rather than in the model; if it is the same, the fix
belongs in the shared preview placement and would change both modes.

**Resolved (step 387): it was drawn too high, and it is now centred.** Widened instrumentation showed the picture is a
type 6 model component with `objId == -1` (`modelType` 4, item 2138), so the `-model.getMinY() / 2` offset that
`Inv.renderObjectSprite` gives the inventory icon was never applied to it. `Cs1ScriptRunner` now computes that offset
for `if3 == false` previews and passes it to the camera, the same way the `if3` branch already did. Measured in SD: the
raw chicken picture moved from rows 523..552 to 537..567 with both leg tips whole, and the raw shrimps moved 1 px and
stayed complete (`screenshots/cookdialog_raw_chicken_fixed_sd*.png`). HD is still unverified: JOGL segfaults headless
and the HD preview branch was not touched, so the owner still has to look at it there.

**Owner's answer (2026-12-08): deferred.** The remaining five defaults stay as they are; the item is struck from the
working list until the owner decides what should start on. Nothing changed in the code.

## (answered) Using one item on another does not work from a left click

**Answered in step 636: it works; the step-412 clicks were between two icons.** On `hdtab1` a
left click on the Tinderbox ran "Use", the hover over the Logs said "Use Tinderbox -> Logs", and
one left click there lit a fire ("The fire catches and the logs begin to burn."). A Knife on two
logs opened the fletching menu (interface 309, "What would you like to make?") on the first
click. The bag's first-row icon centres sit 41 px apart (screen x 815, 857, 897, 939), and a
click in the gap between two icons has no row at all - its right-click menu holds only "Cancel",
and the left click runs nothing, which looks like a lost mode. See `docs/PROGRESS.md` step 636.

**Found in step 412 while trying to open a fletching menu headless.** With a knife
in the inventory and the menu entry swapper's **Left-click options** set to `Use`,
a left click on the knife runs "Use Knife" (the hover text and the log both say
so), but the next left click on a stack of logs runs "Use Logs" instead of using
the knife on the logs, so the fletching menu (interface 309) never opens. Choosing
Use from the knife's right-click menu behaves the same way.

How it is meant to work: the client's "Use" action sets `MiniMenu.itemTargetMode`,
and the next click on another inventory item should send the item-on-item packet.
Either the mode is cleared between the two clicks, or the click path for an
inventory component runs the item's own "Use" row before it checks the mode.

Why it matters: every make menu that is opened by using an item on another item
or on an object needs this - fletching (knife on logs), cooking (food on a range),
smithing (bar on an anvil), smelting (ore on a furnace), and the crafting menus.
The production menus that open on their own (the anvil after a bar is used) are the
same path.

Measured in step 412 (`docs/PROGRESS.md`), one client, one account, two knives lost
to the attempt. Not fixed: step 412 only removed a guard that stopped Space from
running at all, and the owner's request was to test that key, not this.

## (answered) An attack click on an NPC starts no fight

**Answered in step 634: the row and the packet are fine; the character was in the tutorial.**
The cutting character's save held `tutorial:stage` 1, and the server lets a tutorial character
take damage but deal none (the same cause step 437 found for the bot). On `hdtab1`, whose save
has `tutorial:stage` 71 with `tutorial:complete`, the client's own attack row (action 16,
`MiniMenu.NPC_ACTION_2`) starts a real fight: `Click: action 16 id 0 key 6203 arg1 0 arg2 0
player 3257,3276 menu`, Attack experience 40 -> 84, Hitpoints 1175 -> 1189, and the chat
reported `You've just advanced an Attack level! You have reached level 2.`
(`docs/screenshots/attack_row_step634.png`).

The `arg1=0 arg2=0` in the old log was not a fault: an NPC row keeps its NPC index in `key`,
and only the walk row uses the two integer arguments for a scene pixel. **Still unverified:** a
mouse click on a walking cow from this build - every attempt here landed on the tile or a
thistle and walked instead, which is a limit of the test, not of the client.

The original note follows.

**Found in step 413 while trying to kill a cow to check the XP tracker's kill
count.** Every click that selected `Attack Cow (level: 2)` (a left click over the
cow, and the same row of the cow's right-click menu) logged
`Click: mouse ... last action=16 ... op=Attack Cow` and nothing else happened: the
player did not step towards the cow or swing, no hitsplat appeared, no experience
arrived and the cow never despawned. The clicks that missed an NPC logged
`op=Walk here` and did walk, so the click itself reaches the client.

Tried at the cow field south of Lumbridge (`::tele 3253 3270`) with cows two to
twelve tiles away, and in the Lumbridge cow pen with a cow behind the fence, on
the SD client (`-D9lite.forceSD=true`) at the fixed 765x503 frame. Nothing in the
chat box said why (no "I can't reach that!").

How it is meant to work: the client's menu action for an NPC carries the NPC
index, and the attack packet sends it. The debug line shows `arg1=0 arg2=0` for
the attack row where a walk row shows its scene pixel, so the index may not be
reaching the action at all, or the packet may be dropped later.

Why it matters: the XP tracker's kills-to-level figure for the combat skills needs
a real kill (step 413), the Loot Tracker's kill detection needs one, and so does
any check of combat XP drops.

Not fixed, not measured beyond the above. The arithmetic of the kill count is
covered by `--xp-tracker-test` (`xp-tracker-test kills first=19 second=25 done=2 xpLeft=3647 rapidBefore=9 rapidAfter=18 rapidDone=2 split=18`).

## Mini-menu rows cannot be clicked where they are drawn

**Found in step 415** while trying to take one item from a ground stack. With the
coins menu drawn at title y 450 and rows at 469, 485, 501 and 517 after a
right-click at (808,445), a click at 485 ran the first row (`Use Coins`) and a
click at 501 ran the second (`Drop Coins`): the click lands on the row drawn one
place above it, about 16 px offset. The same probe on the bones menu
(`Bury`, `Use`, `Drop`, `Examine`, `Cancel`) ran `Bury Bones` for every y from
426 to 465, so one constant offset does not describe both menus.

Why it matters: any headless script that uses a right-click menu (drop an item,
take an item, use an item on another) has to guess the hit row, and a wrong guess
runs the wrong option (`Bury Bones`, `Light Logs`, `Eat Shark`). The same
mismatch probably explains why item-on-item (`docs/QUESTIONS.md`, step 412) and
an attack click (step 413) go nowhere: the row that runs is not the row that was
aimed at.

**Re-tested in step 633: it does not reproduce.** The drawn row and the clicked row come
from one expression - `menuY + 31 + 15 * (size - 1 - index)`, and its band
`entryY - 13 .. entryY + 3` - and the glyphs fill that band (`Font.render` draws up from
`y - lineHeight`). Measured on the local world, SD, canvas `765x503` at screen `242,149`:
the title and rows of three menus sat exactly where the formula puts them, a click on the
`Cancel` row of the ground menu cancelled and did **not** climb the ladder or walk to the
tile behind it, and a click on the top row of a 5-row item menu ran that row (`Wield`).

What the step 415 note most likely read is the canvas offset: rows read from a window-relative
capture and clicked in screen coordinates are off by that offset, and one row is 15 px. A
probe of this must print the menu rectangle, each row's band and the click in **canvas**
pixels - step 633 built that line but the client's in-world prints stopped at the login
screen, so it is not kept.

**Closed in step 660.** The middle rows of a many-row menu now have their own clicks: on a
4-row coins menu `Drop` removed the coins and `Examine` printed `Lovely money!`; on a 5-row
bones menu `Use` set `Use Bones ->` and `Drop` removed the bones. The styled menu is not
enabled by this revision's cache: script 1433 on 746/4 does not call script 51, and opcode
5424 never ran during a full login, so the plain `drawA` menu is the correct path. The
`drawB` path itself is therefore untested. Item-on-item and the attack click need their own
probe; the row geometry is not the reason they fail. The attack half is answered by step
634: the row works on a character past the tutorial.

## (answered) BigBeefDick: four decisions for the owner

Answered 2026-12-10:

1. **Model on disk:** bundle it. The AppImage grows to about 450 MB.
2. **Where the bot plays:** the same server as the player, as a normal account.
3. **How crude:** the owner allows slurs, sexual content and harassment, but not
gay content, and clarified that the bot is a straight man who is not interested
in men. **The slurs, the sexual content and the harassment are not built** (see
`BIGBEEFDICK_PLAN.md` section 1.5). The bot is crude and profane and talks trash;
it does not use slurs, does not produce sexual content and does not target a
player. That is a hard rule in the prompt and a filter in code, not a setting.
The prompt is the owner's file and he rewrote it on 2026-12-10:
`shell/src/main/resources/net/runelite/client/plugins/bigbeefdick/personality.txt`
(including "you are straight, not attracted to men"). A `chat-filter.txt` was
written next to it and the owner deleted it; the chat phase will therefore carry
a small fixed check in code for two things only, a line about a player's race or
sexuality and a real-life threat, which are dropped before sending.
4. **Appearance:** bald, orange beard, muscular, black shirt, blue pants, black
shoes.

## The headless bot client still needs a display server

**Measured in step 421.** `-D9lite.botHeadless=true` was designed to run with no
display at all, and it cannot: `GameShell` extends `java.applet.Applet`, whose
constructor throws `java.awt.HeadlessException` when the JVM runs with
`-Djava.awt.headless=true`. Without `DISPLAY` the JVM sets that flag by itself,
so the first thing the client does is fail.

What the mode does guarantee, measured: no `Frame` is created, the canvas is an
offscreen `BufferedImage`, the game loop renders the title screen and the world
into it at the configured frame rate, and `xdotool search --name 9Lite` finds no
window on the display that is running. So on Linux the bot process needs an X
server but shows nothing on it - a private `Xvfb` screen is enough, and the
plugin can start one.

**Answered in step 928.** The AppImage now bundles `Xvfb` (about 1.9 MB for
the binary and its non-glibc libraries, under `usr/lib/9lite/xvfb`). When
`DISPLAY` is unset the launcher starts a private Xvfb on the first free display
starting at `:99`, sets `DISPLAY` for the client, and stops Xvfb when the client
exits; with `DISPLAY` set it uses the existing display. The bundle and its
licenses are noted in `docs/THIRD_PARTY.md`.

## What is the separate "Loot" part the owner sees?

**Asked in step 424, not yet answered.** The owner reported a separate part
called `Loot` that "shouldn't be a thing". No panel, plugin, tooltip, header or
nav label with the name `Loot` exists: `shell/src` and the resources hold the
name only inside the Loot Tracker's own class names and its `loot`/`drops` tags,
and the only other tracker of ground items is the Ground Items plugin, whose
label is `Ground Items` and whose colour overlay is the one drawn over the
items on the floor. The loot history is a single list, `loottracker.history`,
and nothing writes a second one.

So the answer needs one detail from the owner: where the word appears (a sidebar
button's tooltip, a box inside the loot panel, a corner of the game screen, or
another program), and what it shows. Until then it cannot be removed, because
every candidate removal would be a guess.

## ANSWERED (steps 644-645) - a cow's Bones cannot be taken, but a dropped item can

**Step 645 found the last piece: the take works and the pile outlives it by about two seconds.**
On a cow drop (`pile: 882x1` at scene 60,44) the first take put the item in the bag, but the
client kept drawing the pile until the server's own `ObjDel` arrived about two seconds later.
Two more takes in that gap were sent into an item the server no longer had, and the server
answers those with silence - which is the dead click the owner saw. The client now clears its
own copy of a taken item as soon as the bag shows it (`rt4/TakenPile.java`), so the pile goes at
the same moment as the bag change, or sooner. Steps 644 and 645 have the logs.

**Step 644: the take works. The silence comes from a pile the client still draws after the
server item is gone.** With temporary prints in the read-only server (removed again) the take
packet arrived with the right id, tile and option, the item was found, and the bag got it:
`TAKEDBG take id=526 amount=1 ... added=true` several times for bones (also 554, 556, 882,
1739, 12158). The bot's own count rose from 2 to 3 on a take of 882. When it then took the
same tile again, the client still drew the item, the server had none, and nothing happened and
no message came - which is what the owner saw as "I can't reach that" or a dead click. See step
644 for the full log lines and the correction to step 643.

The bot takes an item it dropped itself (backpack 7 -> 8), but the Bones a cow
leaves cannot be taken, even standing on the tile, over 200 seconds. Reading
`GroundItemManager.get` and `GroundItem.isPrivate`, an NPC drop created with a
null looter is private with no owner until it turns public, and a private item
is only returned to the player whose uid matches `dropperUid`.

Is that the intended behaviour of this server build, and should the bot wait for
a drop to turn public, or is the client sending the take in a way the server
rejects? No action taken either way.

## Why does a delivered attack never damage the monster? (step 435) - ANSWERED, step 437

The bot sends the Attack packet (ClientProt 3 with the NPC index), the server
accepts it - the player's face-entity becomes that NPC, and the panel line says
"you are already in a fight" - but Attack experience stays at 175 for the whole
run, while Hitpoints experience rises, so only the monster lands hits.

Reproduced three ways, all with the same result:
- the planner (`-D9lite.botAuto=true`) at a cow field, after walking to the cow;
- `-D9lite.botAttackNearest=3` at 3253,3270;
- `-D9lite.botAttackNearest=2` at 3238,3299 (chickens), 60 seconds.

Step 427 measured three kills with the same attack code, so either something
between step 427 and now changed the fight, or this character's saved state does.

Step 436 ruled out the easy answers: the attack now goes through the client's own
menu row (not a hand-written packet), the player stands next to the monster's body
(the log prints both tiles and the monster's size), the experience rate is the
default, and the equipment id is a real item (1291, bronze longsword, slot 3).
The key clue: a second account at the same spot gained Attack experience from
being attacked (32 to 36) while its own attack never fired. So a fight the monster
starts gives experience, and a fight the client starts does not.

**Answered, step 437:** the character's save still had `tutorial:stage` 1, and a
character the server counts as being in the tutorial takes damage but deals none.
Setting `tutorial:stage` past 71 together with `tutorial:complete` made the same
character fight normally (Attack experience 207 -> 211, then 263 -> 291 under the
planner). The client was right all along.

## Why does using raw beef on the Lumbridge range not cook it? - ANSWERED, step 456; quest done by the bot in step 477

Step 477: the bot now does Cook's Assistant itself and the server confirms it (cooking
300 xp, quest certificate). Cooking still fails afterwards: five uses on the range and
its neighbours, no cook, and the server log shows
`Skipping packet 135 because already received more than 10` during the run. So the
remaining problem is the use packet, not the quest: either its opcode is not the one
this server's decoder expects (`Decoders530.kt`, `USEWITH_SCENERY`) or it is sent too
often. Settle it with a server-side print of the decoded scenery id and tile, or by
sending one use with a one-tick gap and watching the same log.

## Old answer

The owner answered it: that range needs the Cook's Assistant quest done. The server
answers a use on it with silence for that reason, and nothing in the client is wrong.
So the server print this question asked for is not needed, and the request is
withdrawn. The cooking code stays as it is; it will work once the bot has done the
quest or finds a range that has no requirement.

## Old: why does using raw beef on the Lumbridge range not cook it? (needs server print)

Client side is clean: step 443 showed the use packet carries raw beef 2132, slot 0,
the backpack component and object 114 at world 3212,3215. Step 452 tried the same use
on that tile and its four neighbours - five sends, five misses, nothing cooked and no
dialogue.

With correct values on five tiles, the remaining suspect is the server's own lookup,
`RegionManager.getObject(x, y, z, 114, null)` in `PacketProcessor.processUseWith`: a
miss there is answered with silence. One temporary print in that function (or in
`RegionManager.getObject`) would settle it. The server folder is read-only here, so
that print needs the user's approval.

## Old: why does using raw beef on the Lumbridge range not cook it?

Answered on the client side (step 443): the use packet does leave the client, with
item 2132, slot 0, component 9764864 and object 114 at world 3212,3215. The fault is
on the server, which answers with silence - `PacketProcessor.processUseWith` sends
`sendClearMinimap` and stops when any of its four lookups fails: the inventory slot,
`RegionManager.getObject(x, y, z, 114, null)`, `item.id != itemId` or
`node.id != nodeId`.

The next check needs one temporary print in the server's `processUseWith` (the
server is read-only here, so this needs the user's permission). The alternative is
a client-side examine of the same object, which shows whether the server knows
object 114 at that tile.

## Why does a shop buy click not reach the till? (answered, step 471)

Answered in part by step 449. The shelf is not lost: the server fills container 92
and interface 620 draws from it, so `Inv.getItemType(92, slot)` lists the stock -
the Lumbridge general store sells pots, jugs, shears, buckets, a bowl, a cake tin, a
tinderbox, a chisel, a hammer, a map and Stronghold notes, and no food at all.

The buy packet itself is right. Measured in step 469, the server answers every
buy click with its own message ("That item doesn't appear to be there anymore. Please
try again."), which only its shop code sends. So the click reaches the till; the
server's stock lookup finds an empty container for slots 0 to 33 while the client
shows the real shelf from `shops.json`. That fault is inside the server (read-only
here), and the character also had 0 coins.

Answered in step 470: the attribute is set by the shop's own main stock tab.
`Shop.showTab(player, true)` runs `sendInterfaceConfig(620, 23, !main)`, and the server
reads the main tab from that setting, which is false until the player clicks child 25 of
interface 620 (or the shop sets it on open, which this one did not). `BotShop.selectMainTab`
sends that click, and the same buy click then takes the coins.

One more trap came out of the same work (step 471): the shelf container holds the plain
item id, not the id plus one, so reading it with `+ 1` names the neighbour and hides every
food option. See `PROGRESS.md` step 471.

Second answer from step 471: not every keeper opens a shelf from the Trade row. Aemad
answers with a talk box, Wydin opens interface 623 instead, and Karim only has Talk-to.
`BotShop.waitForShop` continues the dialogue and picks the wares option, which opens 620.

## Old: why does the shop stock grid (620/23) hold no items in this client?

The server opens the shop with a run script that fills component 23 of interface
620, and the shop screen opens (see step 447). But in the client that component has
no item array, its 34 slot children are empty, and a buy click on any slot sends
nothing: 34 Buy 1 clicks left the coin count at exactly 2957 (step 448).

Either the fork does not apply the server's stock to that container, or the items
arrive for a different component id. A player using this build would see an empty
shelf, so this is worth checking on the real display as well.

## Why does a cooking range ignore the use-on-object click? - ANSWERED (the range answers; the gate was the quest)

**Answered:** the use-on-object does reach the range. Step 512/513 got the range's own line back
("You need to have completed the Cook's Assistant quest in order to use that range"), which only the
range's plugin sends, so the server's object lookup succeeded on that tile. Step 641 re-checked the
wire format against `Decoders530.kt` `USEWITH_SCENERY(134)` field by field (x as short+128, item
id big-endian, y little-endian, slot, four bytes that the decoder skips, then the object id as
short+128) and every field matches. Step 517 then cooked a whole bag on the bot's own fire. What
was left of the step-474 report was the quest gate, not the click. The original note follows.

Measured at the Lumbridge castle range (client tile 68,63 = world 3212,3215, object 114
"Cooking range"). The bot stands next to it and sends packet 134 with item 317 (raw
shrimps), inventory slot 24, component 149:0 and the object id. The server's own
decoder for 134 (`Decoders530.kt`, `USEWITH_SCENERY`) reads exactly those fields, then
`PacketProcessor` looks the object up with `RegionManager.getObject(x, y, z, id, null)`
and returns without a word when the object is not there. The client's `debugBot` log
shows the packet leaving with the right values, and it was sent for the range's own
tile and its four neighbours. The raw shrimps stayed in the bag, and no server message
came back, so the lookup failed for all five tiles.

So the client and the server disagree about which object stands on that tile, or about
its id. The server's map is read-only here. Until that is understood, cooking stays
behind `-D9lite.botFishFood=true` and the bot buys its food. A check on the real display
is worth doing: use raw shrimps on the Lumbridge range by hand and see whether the
character cooks.

**Why does the owner's client log out after walking away from the shop?** - **Open,
needs the owner's server log.** Step 476 found and fixed the walking: the food
shopping loop ran in every client and walked the character to a shop keeper. The
logout did not happen in either local test run, and the owner's client connects to
`192.168.0.16`, not the local test world, so its server decides that. The log of
that server at the moment of the disconnect (idle logout, its own movement check, or
a second login on the same account) would name the cause. The AppImage rebuild with
the fix is what to try first.

## Does the bot get off Tutorial Island by itself?

**Open, step 480.** The bot can read a dialogue's written lines, pick an answer
with the model, talk to the nearest person and use the nearest door, gate, stair
or ladder. Those are the moves the tutorial asks for, and it did talk to the Cook
and answer him twice without any quest code. What is not measured: a fresh
character walking the island from the first guide to the mainland. The risk is the
model: Qwen2.5-0.5B reads the answer texts, but it is a weak reasoner and a wrong
click costs a tutorial step. A run needs a new account, a window, and enough time
to watch the log; `-D9lite.botTalkNow=true` starts the conversations for such a
test.

## Why does the design screen's Next button do nothing?

**Measured, step 482.** Clicking 771/47 sends the button click, but the server's
`CharacterDesign.handleButtons` has no case for 47, so it answers nothing and the
client's please-wait marker stays on the button. Three presses that change nothing
make `BotDesign` press Confirm (771/362, which the server does handle), and the
screen closes. Whether the real client switches pages through a client-side script
that a bot click does not run is not settled; it does not block getting past the
screen.

## Why does the tutorial's fire not light?

**Measured, step 484.** On `TutBot1`, stage 9 ("Cooking your shrimp ... First
light a fire: chop down a tree and then use the tinderbox on the logs") the
follower has a log in the backpack, presses Use on the tinderbox (action 22), then
sends item on item (protocol 27) with the tinderbox's slot and the log's slot, on
a clear tile, every five seconds. The client log says `Bot: used Tinderbox on Logs
in slot 4` each time, and the log stays in the bag; no fire appears and the keep-
alive stage never moves.

What is known:

* The same packet at stage 8 was enough for the tutorial's own receiver
  (`TutorialUseWithReceiver`, `event.used == TINDERBOX_590 && event.with ==
  LOGS_1511`) to move the stage to 9, so the fields arrive with the right ids.
* Stage 9 moves only on `LitFireEvent`, which `FireMakingPulse.createFire` sends.
* The pulse's own gates are `checkFreeTileForFire`, a tinderbox in the bag, a
  firemaking level, and `success()`; the bot has the tinderbox and the level, and
  it now steps off a wall before lighting, so the free tile is the first suspect.

What is not settled: which gate refuses, because the server in this tree logs
nothing for it and the client only sees "no change". A next run should watch the
server's own messages (the chat box is hidden on the island during this stage) or
step the follower through tiles until `checkFreeTileForFire` passes.

## Why does cooking more than one fish do nothing? - ANSWERED, step 513

The menu reaches the client, and the bot answers it. It is chatbox interface **307**: children
3, 4, 5 and 6 are four buttons with no words of their own, child 7 says "How many would you
like to cook?", and a press on child 6 cooks the whole bag. `DialogueKeys.pressChild` sends the
press, `BotCook.answerCookMenu` presses it once and then watches the bag. Measured: five raw
beef became a Cooked meat in the bag, with the game's line "You manage to cook some beef."

The rest of the step-512 silence was a different fault, measured in step 513: the bot stood four
tiles short of the Lumbridge range and the server answered "I can't reach that", so no menu ever
opened. See `docs/PROGRESS.md` step 513.

**The old measurement, kept:** the same use-on-object click that gets an answer with one raw
shrimp gets no answer at all with five:

```
1 shrimp:  Bot: use send item 317 slot 4 component 9764864 object 114 at 3212,3215
           Bot: chat 0 : You need to have completed the Cook's Assistant quest ...
5 shrimps: Bot: use send item 317 slot 4 component 9764864 object 114 at 3212,3215
           (no chat line, no dialogue, the raw count stays 5)
```

The server's own code says why the two differ: `CookingRewrite` opens `CookingDialogue`
when `amountInInventory(player, item.id) > 1`, and that dialogue asks how many to cook.
The client never shows such a dialogue (the open interfaces after the click are the
default client tree only, and no options interface is up), so the bot cannot answer it,
and every later use is dropped while it waits. One raw fish in the bag cooks with no
menu.

The open question this entry ended with - which interface and which button is "cook all" -
is answered above: interface 307, child 6, and the client does draw it. What is still open is
the live plan run that cooks a whole bag and then eats: `-D9lite.botFishFood` stays off until
that is measured. A level-1 cook burns about half of what it puts on the fire, which is the
game's own rule, so "has food" needs a few cooking levels before it is reliable.

## What interrupts the cook job in the Lumbridge kitchen? - OPEN, step 515

Measured, headless, local server, `TutBot1` standing in the kitchen (3211,3214) with three raw
beef and no logs, so cooking has to use the range:

```
Bot: cook raw Raw beef 3 in the bag
Bot: cook found Cooking range at 68,71 options none
Bot: cook use Cooking range object 114 at tile 68,71 from slot 0
Bot: the game says "Dialogue opening - LumbridgeCookDialogue, key=278"
Bot: cook walking to 68,71 dist=2
...
Bot: cook walking to 68,71 dist=3
```

The use-on-range packet went out from two tiles away, then the Cook's dialogue opened, and for
the next two minutes the bot only walked between distance 2 and 3 of the same range without a
cook, so no beef was cooked and no refusal was ever heard.

Two candidates, neither measured yet:

* the plan's own "ask" action won a choice in between and talked to the Cook, and the dialogue
  in progress then eats the use;
* the cook job's walk is restarted every frame, so the character never stands still long enough
  for the use to land.

An earlier live run in the same kitchen (step 512) had the bot four tiles short and the server
answered "I can't reach that.", which step 513 fixed by walking closer. This looks like a
different fault: the use is sent, then something else takes the character away.

## What interrupts the cook job in the Lumbridge kitchen? - ANSWERED, step 516

Two jobs were driving the character at once. The food trip (`BotShop`) took the **Cook** for a
shop keeper - a Talk-to row is all that npc has - walked to him, opened his dialogue and chose a
line, while the cook job asked for a walk to the range every 1.2 s. Each walk cancelled the
other, so the bot stood at distance 2 and 3 and nothing cooked. After that was fixed, a second
run showed the shop's `busy()` holding the plan for its whole 90 s cap even with no keeper in
sight.

Both are fixed in step 516: the shop only takes a Talk-to npc for a seller when the name sounds
like one, and it stands aside while the cook job runs. The same run then reached the range, used
it, answered the count menu, heard the server's "You need to have completed the Cook's Assistant
quest in order to use that range." and lit its own fire.

Answered in step 517: the whole fire path was measured in one plan run (lit, fire found, use,
count menu answered, every beef gone from the bag).

## Why does the server answer "I can't reach that!" for a Net from one tile away? - ANSWERED, steps 646-647

**Step 647: the Net works from the shore. The test tile was in water.** The client's own collision
map flags every tile around `(3248,3160)` with `0x200000`, which is water (`CollisionMap.flagTile`),
and `PathFinder` refuses to step on it. The server's destination `(3247,3161)` is the shore tile
beside the spot: the bot walked to it (`walk to 55,49 path=true`), clicked Net and caught two
shrimps (Fishing 60 -> 80 xp, "You catch some shrimps."). What went wrong before:

* the refusal runs in steps 642 and 646 stood on `(3248,3160)`, a water tile kept by a save or a
teleport; the distance from there to `(3247,3161)` is 1.41, over the fishing listener's 1;
* `BotReach` called a tile walkable when `flags & 0x100 == 0`, but water carries only `0x200000`,
so the bot's reach map called the sea walkable and showed every tile around the spot as land,
while the client path finder refused every water step (`path=false`).

Fixed in step 647 in the bot files: `BotReach.SOLID` now uses the same block bits as `PathFinder`
(`0x12C0100`), so water is not walkable; `BotFish.findSpot` skips a spot with no reachable tile
beside it, and a spot it cannot walk beside is left alone for 30 s. Measured headless at Al Kharid
from the bank tile `(3246,3160)`: `fish spot #3182 ...`, walk to `(3247,3161)`, Net, 2 raw shrimps,
Fishing 60 -> 80 xp. Step 646's two other bot fixes stay: every refusal is heard (game lines are
counted, not compared by text) and the stands around a spot are tried in turn.

**Step 646 measured** (one temporary print in `ScriptProcessor.postMovement`, removed again):

```
NPCDBG index=3182 id=323 opt=0 option=Net npcLoc=[3248, 3161, 0] self=[3248, 3160, 0]
REACHDBG dest=[3247, 3161, 0] self=[3248, 3160, 0] dist=1.4142135623730951 los=true apRange=1 inApp=false
```

The server checks its reach against **its own destination tile**, not against the spot. From the
water tile the distance was 1.41, the listener allows 1, so its script never ran and the answer
was "I can't reach that!". The step-646 entry called that destination tile water; step 647's
collision map showed it is the shore tile. The step-642 note follows.

**Step 520 said this was the teleported test save, by implication: a fresh character at the same Al
Kharid spot fished four times. Step 642 reproduced it anyway on the current build:** `hdtab1`
teleported to 3248,3160, took a small net, found the Al Kharid spot in the menu (`Menu: 248,196
[Cancel] [Examine Fishing spot] [Walk here] [Bait Fishing spot] [Net Fishing spot]`), and clicked
Net within 0.2 s of the hover. Three attempts, three `I can't reach that!` in chat; no cast, no
catch. The client sent the Net row for the NPC under the pointer, so the row and the packet are
not the fault.

Where the message comes from, read in the server: `core/game/interaction/ScriptProcessor.kt:220`
sends it when the option's own script did not run, the player did not move and has finished moving.
`FishingListener.defineInteraction` allows `allowedDistance = 1`, and the player stands one tile
from the spot. So either the server's copy of that spot is not the tile the client draws, or its
range check measures something else.

The next check needs one of two things, both outside this client: a temporary print in the server's
`ScriptProcessor` naming the target and the distance when it sends that line, or a bot run with
`-D9lite.debugBot` that prints the NPC index the client sends beside the server's own spot list. The
original note follows. (Done in step 646; corrected in step 647: the destination tile is the shore
tile, and the old test tile was water. See the top of this entry.)

Measured, headless, local server. `TutBot1` stands on the bank beside a net spot with a small
net in the bag and fishing level 1:

```
Bot: fish spot #3182 type 323 options Net/Bait world 3248,3161 plane 0 self 3248,3160 level 1
Bot: fish Net on Fishing spot #3182 dist=1, fishing 30 xp, raw 0
Bot: fish Net caught nothing yet, fishing 30 xp, raw 0
Bot: chat 0 : I can't reach that!
```

The same happens at the Draynor spot (3086,3227 from 3086,3226), forty times in three minutes,
and the server never sends its own "You cast out your net...". Its `FishingListener` allows
`allowedDistance = 1`, so the client and the server disagree about where the spot is, or the
player is still moving when the click arrives.

Cheapest next test, which needs the real display: stand on the same tile by hand and click Net.
If the character fishes, the fault is in how the bot sends the row; if not, the spot cannot be
fished from that tile in this test world, and the bot has to stand somewhere else.

## Why did the bot never ask Skippy? - ANSWERED, step 520

Inside `BotFollow.skipTutorial()` the dialogue check came before the search for Skippy, and the
tutorial's own instruction pages count as a dialogue, so the method returned "continue" on page
after page and never reached the Skippy search. The order is now: options menu, Skippy, a
dialogue's continue, a person called instructor.

Measured on a fresh character with the final build: the bot walks to Skippy, talks to him, takes
"Yes, I'd like to skip the tutorial.", then "Yes, I'm ready." at the Magic instructor, and plays
in Lumbridge about 40 seconds after login.

Still open: the tinderbox-on-logs lesson is never reached now, so the two-tile step aside in
`clearUnderfoot()` (added because flowers sit on the ground beside the tree) is built but unrun.

## Why does the HD side panel lose its background after a tab switch? - ANSWERED, step 650

Resolved. The owner's report was an HD side panel without its stone frame after a display-mode
switch; it was reproduced on the GPU rig as HD -> SD -> HD (Options panel at 2498x1366), not on a
fresh SD -> HD start.

The side panel's interior is a semi-transparent alpha sprite (alpha 0.6) and shows the world
through it by design; a fresh HD start looks the same. The missing part was the stone border:
frame 746 has a border layer, 746/74, with eight tiled/corner sprites (ids 820-827). Its script
hides the layer in SD, and because the server does not reopen interface 746 after switching back
to HD, the script hid the border again before drawing.

Fix: `Cs1ScriptRunner.renderInterface` sets 746/74 hidden false right before drawing interface
746 (which is only used in HD). `GlRenderer.quit` now clears the 2D sprite caches when the GL
context is destroyed, alpha sprites register their texture ids, sprite uploads use texture unit
0, and `GlRenderer.setTextureId` always binds. Measured on the GPU rig: the border is present
after HD -> SD -> HD and matches a fresh HD start. The owner's own client was not run.

## Display mode switch on the welcome screen leaves the player in the world without stats - ANSWERED, step 859

Resolved. When a display-mode switch happened while the 2009Scape lobby screen (`Click
Here To Play`, interface 378/message model inside pane 549) was open, the client sent
`ClientProt.sendWindowDetails()` at the end of `DisplayMode.setWindowMode`. The server's
`InterfaceManager.switchWindowMode` answers a changed window mode with `openWindowsPane`
(548 or 746), the default tabs and the info bars. On the lobby that replaced pane 549
before the play button was pressed; the game setup (`LoginConfiguration.configureGameWorld`:
Hitpoints, Run energy, inventory, player model) only runs after the welcome screen's play
click (378/140), so the world showed with Hitpoints 0/0, Run energy 0%, no player model
and an empty inventory.

Fix (client only): `ClientProt.sendWindowDetailsOrDefer()` holds the window-details packet
while `InterfaceList.topLevelInterface == 549` (`windowDetailsPending`), and
`sendButtonClick` sends it just before the welcome screen's play click, so the server knows
the new mode when it handles that click; `configureGameWorld` then opens the frame for it.
The scene rebuild from `reloadResourcesOnDisplayModeChange` is unchanged.

Measured on the GPU rig (`-D9lite.useHD=true -D9lite.switchSdOnLobby=true`): after the
switch to SD the welcome screen stayed up (`CLICK HERE TO PLAY`), and pressing it entered
the world with Hitpoints 31/31, Prayer 5/19, Run energy 100%, player model and inventory
(`docs/PROGRESS.md` step 859). Also measured across the resizable boundary (resizable HD
2 -> fixed SD 0 at the lobby): the welcome screen stayed up and the play click entered the
SD world in the fixed 765x503 frame with the same full stats and inventory (step 861).
With `resizableSd: true` (fixed HD 1, SD fallback at the lobby): resizable SD turned on
while the welcome screen was still up (canvas 773x506, welcome screen intact), and the
play click entered the world in the resizable 746 layout with the same full stats and
inventory (step 862). With `resizableSd: true` and the HD -> SD fallback in a loaded
world (`-D9lite.simulateGlOomDraw=1`, frame 548 in fixed HD): resizable SD turned on in
the world (`Canvas: mode 0 -> 0 (resizable SD), canvas 773x506, raster 773x506`), the
server opened the 746 layout, and the world, stats and inventory stayed intact (step 863).
The in-world switch was also measured by clicking the Graphics Options itself in a loaded
world: SD -> HD (small) -> SD in fixed frame 548 (and HD (small) -> HD fullscreen in the
746 layout) rebuilt the scene and redrew the overlays with the stats and inventory intact;
the first run found the shell's cached overlay sprites were handed to the other renderer
after a switch and threw `Overlay FishingPlugin stopped drawing: java.lang.NullPointerException`,
which `GlRenderer.spriteEpoch` (bumped in `GlRenderer.quit()`) and epoch checks in the shell
sprite caches fixed (step 864).
