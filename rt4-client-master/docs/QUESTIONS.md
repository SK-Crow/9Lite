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

## Using one item on another does not work from a left click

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

## An attack click on an NPC starts no fight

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
covered by `--xp-tracker-test` (`xp-tracker-test kills first=19 second=37 done=2`).
