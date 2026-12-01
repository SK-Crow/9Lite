# 9Lite plugins

The plugin set is written from scratch against the RT4 client. The RuneLite
plugin sources in `../runelite-master` are used as a behavioural reference only;
none of their code is copied into these plugins.

## What already exists

| Plugin | State | Notes |
|---|---|---|
| Camera | done | Mouse camera, zoom range, pitch limits (`camera` config group) |
| GPU | done (real-GPU check 2026-12-01) | The renderer's own settings, first in the list: MSAA, anisotropy, FPS cap, vsync, resizable SD, **Draw distance** (25-90 tiles, default 75), **Extended draw distance** (cull the whole 104 x 104 scene) and **Remove fog** (forced off in `GlRenderer.setFogEnabled`). 52 tiles is the straight-ahead limit of the scene the server sends and 73 clears its corners; past that there is no terrain to draw (`graphics` group, `PROGRESS.md` step 81) |
| Menu Entry Swapper | done | RuneLite's default swaps (Bank, Trade) plus any option named in **Left-click options** becomes the left-click action; the row is swapped with the top row in RT4's own menu arrays (`menuentryswapper` group, `PROGRESS.md` step 82) |
| Chat Filter | done | Whole-word, case-insensitive **Filtered words** drop a line before the chat box sees it, player chat only unless **Filter game messages** is on; the client asks the shell from `Chat.add` (`chatfilter` group, `PROGRESS.md` step 82) |
| Chat Notifications | done | A notice on a private message and when another player says your name (`chatnotifications` group, `PROGRESS.md` step 82) |
| Status Bars | done | Hitpoints, prayer and run energy in a game-view panel, coloured by how full each is (`statusbars` group, `PROGRESS.md` step 82) |
| Logout Timer | done | Idle countdown from mouse movement and held keys, shown in its last minute or always (`logouttimer` group, `PROGRESS.md` step 82) |
| Screenshot | done | Level-up screenshots into `Level ups`, plus a hotkey, through the client's own `API.Screenshot` (`screenshot` group, `PROGRESS.md` step 82) |
| Combat Level | done | Own combat level, and the level of the NPC in the top menu entry (`combatlevel` group, `PROGRESS.md` step 82) |
| Ground Items | done (RuneLite port) | Full rebuild from RuneLite's plugin: every `GroundItemsConfig` option (highlighted/hidden lists with wildcards, tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight, despawn timers), item labels with amounts and high-alchemy values, menu edits through `PostMenuSort`. Lootbeams are RuneLite's own beam now: the scene is given the cache's light-stream model **5809** (the same asset RuneLite's LIGHT style loads, verified byte-for-byte against the OSRS copy), recoloured to the item's colour and posed every frame with `ENAKH_LIGHT_STREAMING` (3101), with the model's own translucent faces left alone to make the stream and sparkles and only its texture references cleared. A 2D column is drawn only for a cache that has no model 5809; MODERN draws the same stream scaled up, because RuneLite's 43330 exists only in the OSRS cache and its animaya data cannot run here (see `PROGRESS.md` step 44). GE prices come from the baked-in table (`ItemPrices.price`, see `PROGRESS.md` step 80); an item the table does not know falls back to its high-alchemy value, which is also what the value tiers use. notifications only print, see `PROGRESS.md` steps 36 and 39. RuneLite's Despawn timer (Off / Pie / Ticks / Seconds) is done for stacks whose spawn this client saw: the length is the server's own 200 tick decay and the label goes green->yellow as the stack stops being private (`PROGRESS.md` step 67). Its settings panel opens, and the two item lists plus every value option are editable there and persist (`PROGRESS.md` step 42); its collected items follow the client when a new map region loads and anything the client no longer holds is culled (`PROGRESS.md` step 43) (`grounditems` group) |
| Tile Indicators | done (outline + fill, seen in game) | RuneLite's `tileindicators` behaviour: the destination, hovered and true tiles, each with its own toggle, highlight colour, fill colour and border width, the translucent fill included. RuneLite's cutscene suppression has no counterpart here because this client exposes no cutscene varbit (`tileindicators` group, `PROGRESS.md` steps 32 to 34 and 52) |
| NPC Indicators | done (tile + name + hull + respawn timer) | RuneLite's `npchighlight` behaviour for what this client can draw: a comma-separated, wildcard-capable name list, a tinted tile (own fill colour and border width) under each match, the NPC's name above its head, and - with RuneLite's "Draw names on minimap" option - the name above its dot on the minimap, and the model itself is outlined with RuneLite's hull. RuneLite's "Highlight menu style" (None, Level, Name, Both) is done by wrapping the right-click target in a colour tag, which this client's menu font already renders. **Show respawn timer** is done too: a tagged NPC that despawns near the player, stays gone for more than a tick and was not dropped by a teleport is counted down on its own tile, using the respawn time measured from its last cycle (the client is sent no respawn times, so the first death counts up instead). The pet filter is not offered: RuneLite asks the NPC definition whether it is a follower, and the 2009 cache has no such flag (`npcindicators` group, `PROGRESS.md` steps 41, 65, 66, 68 and 70) |
| Loot Tracker | done (console + panel, seen in game) | RuneLite's `loottracker` behaviour for what this client can feed. The engine sends no NPC-drop event, so loot is what the player picks up: a ground stack leaving the scene (`ItemDespawned`) matched within 2 ticks to a backpack quantity increase. Backpack, bank, shop, trade and `::item` gains come with no ground stack and are not recorded. Item list with wildcards to ignore, one console line per pickup with its value, and a panel with total value, loot count and one box per pickup (newest first, 250 kept). Values are the market price from the baked-in table, with high alchemy as the fallback for an item the table does not know (`ItemPrices.value`, `PROGRESS.md` step 80) (`loottracker` group, `PROGRESS.md` step 51) |
| Fishing | done (tiles, names, session stats, red "NOT fishing" title, only-current-spot, seen in game) | RuneLite's `fishing`: every fishing-spot NPC gets its tile outlined and, optionally, the fish it offers named above it, and the session panel sits in the top left of the game view with a green `Fishing` title, `Caught fish` and, once three are in, `Fish/hr`, counted off the game's own "You catch ..." lines and expiring after "Reset stats" minutes. The id table comes from the 2009scape server's fishing data (`FishingSpot.kt`, `FishingOption.kt`), because RuneLite's ids are OSRS ids. The red "NOT fishing" title is done from the local player's fishing animation (`plugins/overlay/SkillingAnimations.java`). RuneLite's "Only show current spot" is done: clicking a spot keeps only that kind drawn, the same rule as RuneLite's `FishingSpotOverlay` (`PROGRESS.md` step 63). Its spot icons and the minnow/aerial/trawler options are not offered - nothing here can drive them (`fishing` group, `PROGRESS.md` steps 52 and 56) |
| Woodcutting | done (session overlay, stump timers, red "NOT woodcutting" title, seen in game) | RuneLite's `woodcutting` session: logs counted off the game's own "You get some logs." chat line, `Logs/hr` once three logs are in, the session going inactive after "Reset stats" minutes, and RuneLite's `OverlayPanel` in the top left of the game view with a green `Woodcutting` title. Stump respawn timers are done (measured off the tree's own loc change, `PROGRESS.md` step 61; the shared tracker lives in `plugins/overlay/RespawnTimers.java`). The red "NOT woodcutting" title is done from the local player's chopping animation (`PROGRESS.md` step 62), and the bird-nest notice goes through the client's notification box (step 59). RuneLite's redwood markers and Forestry (OSRS content) are not offered (`woodcutting` group, `PROGRESS.md` step 53) |
| Mining | done (session overlay, ore counts, rock timers, red "NOT mining" title, seen in game) | RuneLite's `mining` session: ores counted off the game's own "You manage to mine some <ore>." and gem "You just mined/found ...!" chat lines, `Mined/hr` once three ores are in, the session going inactive after "Reset stats" minutes, and RuneLite's `OverlayPanel` in the top left of the game view with a green `Mining` title. RuneLite counts actions through the XP tracker and this counts the mine messages instead, so the panel works with the XP tracker off. Its rock respawn timers are measured off the rock's own loc change (`PROGRESS.md` step 60) and the red "NOT mining" title is done from the local player's pickaxe animation (step 62). The wall/essence cases and the varbit-driven rock overlay are not offered (OSRS content / no varbits) (`mining` group, `PROGRESS.md` step 54) |
| Ground Markers | done (Shift menu, drawn tiles, minimap squares, seen in game) | RuneLite's `groundmarkers`: Shift while hovering a tile turns the menu's walk entry into Mark tile / Unmark tile, marks are kept per map region in RuneLite's `groundMarker` group and drawn as an outlined tile with a translucent black fill, in RuneLite's tile colour, border width and fill opacity, within RuneLite's 32 tile range. The entry is rewritten in place because the client's menu is an array it owns (a Shift-click there cannot walk); RuneLite's minimap half is here: each mark is a square on the map in the tile colour ("Show on minimap", on by default, drawn in the minimap pass so the map cannot paint over it - `PROGRESS.md` step 64). RuneLite's per-mark colour and label and the world map orb's import/export/clear are not offered, for the reasons in `PROGRESS.md` step 58 (`groundmarkers` group) |
| Interact Highlight | done (hover + click, tile and NPC/player model, seen in game) | RuneLite's `interacthighlight`: the thing under the cursor and the thing last clicked are outlined, in RuneLite's per-kind and per-state colours (NPC hover yellow, NPC interact red, player hover cyan, player interact red, object and item hover cyan, both interact red), with the Show on hover / Show on interact toggles per kind and RuneLite's border width. The hover kind comes from the client's own top menu entry; the tile is the one under the cursor, found the way the tile indicators find theirs, and for NPCs and players the model is outlined with the same hull the indicators use - that hull is also what identifies the entity, since the client's menu gives only the action. Objects and items are outlined by tile only, because their hulls are not available. The attack-specific colours and the outline feather are not offered, and a clicked highlight lasts 10 s because the client does not report when an interaction ends (`interacthighlight` group, `PROGRESS.md` steps 57, 69 and 71) |
| Farming | done (patch states, crop and countdown) | RuneLite's Time Tracking farming half, as a sidebar panel: every patch's varbit is read out of the client (`VarpDomain`), matched against 2009scape's own data (45 patches, 69 crops, stage minutes) and shown as crop plus time to full growth, green when ready and red when diseased. **Show weedy patches** lists the weedy and empty ones after the planted. Trees, bushes and the other checkable patches read "check health" at their last growing stage rather than "ready", and the states past it are labelled: a tree's "grown" and "stump, regrows", a fruit tree's "chopped, regrows". The four **compost bins** are listed after the patches (Filling n/15, Rotting, Ready (supercompost), Ready (tomatoes), read from the bins' own varbits - step 78). Watered/dead cannot be told apart (one bit), and attunement plus compost/protection on the patches themselves are not ported (`farming` group, `PROGRESS.md` steps 73-78) |
| Boosts | done (levels, decay countdown, seen in game) | RuneLite's `boosts`: every skill whose boosted level differs from its base is listed in the top-left overlay panel with its next decay ("Next + restore in 41s") and next restoration ("Next - restore in 60s"), the level read as 76/70 or as +6, green while the boost lasts, yellow at or under the **Boost threshold** and red for a drain. RuneLite's rule is used unchanged: a point is lost every 100 game ticks (60 s here) and the countdown restarts when the stat update reports one point lower; RuneLite's Preserve-prayer branch is left out because 2009scape has no Preserve prayer. **Display boosts** (None/Combat/Non-combat/Both), **Show relative boosts**, **Next buff change**, **Next debuff change** and **Boost threshold** are all there; RuneLite's infoboxes, compact display and threshold notification are not ported (`boosts` group, `PROGRESS.md` step 76) |
| Idle Notifier | done (idle notice, seen in game) | RuneLite's `idlenotifier`, reduced to what this client can see: after the player has been idle for **Idle notification delay** it posts one notice through the same top-right box the other notifications use, with RuneLite's words "You are now idle!", and re-arms as soon as the player acts. Acting means the local player's animation changing, its fine position changing (moving or teleporting) or a stat update, because the animation alone left the notifier armed for a whole session after the first notice. RuneLite's logout, six-hour, hitpoints, prayer, energy, oxygen, special-attack and interaction-idle branches are not ported - this client exposes none of that state (`idlenotifier` group, `PROGRESS.md` step 77) |
| Notes | done (sidebar text box, seen in game) | RuneLite's `notes`: a text area filling a sidebar panel, wrapping on, saved to the `notes` config group under RuneLite's own `notesData` key when the editor loses focus (and again when the plugin is switched off), with ctrl+Z / ctrl+Y undo and redo at RuneLite's 500-edit limit. The text survived a client restart in the test. The sidebar button uses RuneLite's own `notes_icon.png`, credited in `THIRD_PARTY.md` (`notes` group, `PROGRESS.md` step 79) |
| Movement | done (WASD walking, camera-relative) | RuneLite has no core plugin for this; the plugin-hub "WASD Movement" is the reference and its source is not here, so 9Lite walks through the client's own `MiniMenu.setWalkDestination` (the left-click door) with the direction turned by the renderer's camera yaw. One option, **Diagonal movement**. It takes W/A/S/D before Key Remapping, so while it is on the camera is turned with the arrow keys, the wheel and the middle button (`movement` group, `PROGRESS.md` step 72) |
| Player Indicators | done (tile + name, seen in game) | RuneLite's `playerindicators` behaviour for what this client can draw: a comma-separated, wildcard-capable name list, a tinted tile under each match (own fill colour and border width) the player's name above their head and, with "Draw names on minimap", above their dot on the minimap. Who is in the scene comes from the client's `PlayerSpawned`/`PlayerDespawned` events, seeded on enable so players already standing there are included; positions are read live every frame. RuneLite's "Colorize player menu" is done the same way, by colour-tagging the target, and the model hull outline uses the same path as the NPC indicators. The friends/clan/team options are not offered (`playerindicators` group, `PROGRESS.md` steps 49, 50, 65, 66 and 68) |
| Window title | done | `9Lite - <player>` once logged in, from the shell's own `ClientUI` title code; the adapter now supplies the name (`rt4` adapter, see `PROGRESS.md` step 40) |
| XP Tracker | done (session) | RuneLite panel port: overall gained/per hour, per-skill boxes with icon, configurable labels (XP gained / left / hr / actions), skill-coloured progress bar with percentage or time-to-level, pause/reset/compact menus (`xptracker` group) |

## Next, in this order

The suggestion list from 2026-12-01, in the order it should be built. The first
seven of that list are done (step 82); these are what is left.

1. **Infobox chassis**, then Boosts, timers and item charges on it - the column
   of icon + countdown boxes in the game view. It is what turns "panel with
   text" into RuneLite's timers and unblocks the two after it.
2. **Timers & Buffs / Item Charges** - varbit-driven potion and jewellery
   timers; the varbit reads farming already proved work.
3. **Agility** - lap counting from the course's own chat lines, like fishing.
4. **Entity hider** - hide other players, NPCs or dead NPCs; needs one
   renderer hook and a hull-safe skip.
5. **Small quality-of-life pack** - custom cursor, anti-drag, metronome, regen
   meter, minimap zoom.
6. **Clue scrolls** - needs an emote/clue dataset, so it is a data project as
   much as a plugin.
7. **Generator scripts** - farming patch wrappers, quest list, NPC drop tables
   and shop facts, each in the shape of `tools/gen_prices.py`.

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
| 12 | NPC tagging | `npchighlight` | `NpcList`, `NpcType` | - (done: tile and name; hull/outline need a model hook) |
| 13 | Boosts | `boosts` | `StatChanged` base/boosted levels, `GameTick` | - (done: panel and countdowns; infoboxes and notification not ported) |
| 14 | Idle Notifier | `idlenotifier` | local player animation and position, `StatChanged`, `GameTick` | - (done: animation/movement idle; logout and combat idle need state this client lacks) |
| 15 | Notes | `notes` | config storage only | - (done: panel, save on focus loss, undo/redo) |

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
   original 2009Lite art; do not borrow the plugin hub icon for it.
5. Draw at the icon's own size on the 16 px grid without smoothing, so the
   pixel art stays crisp at 1x and 2x display scaling.

Remaining: when a plugin gains a panel, or a new plugin arrives, give it its own
icon in `LiteIcons` (or RuneLite's PNG where one exists). Configuration, Plugins,
XP Tracker, Notes and Loot Tracker have RuneLite's own PNGs; Farming still gets
the drawn plug (RuneLite ships no `timetracking` panel icon in this checkout).

`Quest helper` is feasible but is the largest single item: it needs a quest
database (steps, requirements, item ids) that does not exist in this repo, plus
the overlay layer for the on-screen arrow and hint. It is worth doing after the
overlay work, not before.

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
   "NOT fishing" title and the OSRS minnow/trawler options are still open, for
   the reasons in those steps.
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
`NotificationFired` event; the woodcutting bird-nest notice uses it, and so will
anything else that needs to say something to the player (`PROGRESS.md` step 59).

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
   fruit-tree states are labelled (step 74). What is left is attunement, compost
   and protection on the patches (the bins themselves are done, step 78), and
   RuneLite's region pages. It is in the sidebar as a panel now, like RuneLite's
   Time Tracking tab (step 75).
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
