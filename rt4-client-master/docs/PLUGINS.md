# 9Lite plugins

The plugin set is written from scratch against the RT4 client. The RuneLite
plugin sources in `../runelite-master` are used as a behavioural reference only;
none of their code is copied into these plugins.

## What already exists

| Plugin | State | Notes |
|---|---|---|
| Camera | done | Mouse camera, zoom range, pitch limits (`camera` config group) |
| Graphics | done | MSAA, anisotropy, FPS cap, vsync, resizable SD (`graphics` group) |
| Ground Items | done (RuneLite port) | Full rebuild from RuneLite's plugin: every `GroundItemsConfig` option (highlighted/hidden lists with wildcards, tiers, lootbeam, ALT reveal, menu quantities and colours, tile highlight, despawn timers), item labels with amounts and high-alchemy values, menu edits through `PostMenuSort`. Lootbeams are RuneLite's own beam now: the scene is given the cache's light-stream model **5809** (the same asset RuneLite's LIGHT style loads, verified byte-for-byte against the OSRS copy), recoloured to the item's colour and posed every frame with `ENAKH_LIGHT_STREAMING` (3101), with the model's own translucent faces left alone to make the stream and sparkles and only its texture references cleared. A 2D column is drawn only for a cache that has no model 5809; MODERN draws the same stream scaled up, because RuneLite's 43330 exists only in the OSRS cache and its animaya data cannot run here (see `PROGRESS.md` step 44). GE prices are 0 (no price feed), so the value tiers work off each item's high-alchemy value; despawn timers cannot run and notifications only print, see `PROGRESS.md` steps 36 and 39. Its settings panel opens, and the two item lists plus every value option are editable there and persist (`PROGRESS.md` step 42); its collected items follow the client when a new map region loads and anything the client no longer holds is culled (`PROGRESS.md` step 43) (`grounditems` group) |
| Tile Indicators | done (outline) | The tile the player is on and the end of their path are outlined on the ground; the translucent fill is not drawn yet (`tileindicators` group) |
| NPC Indicators | done (tile + name) | RuneLite's `npchighlight` behaviour for what this client can draw: a comma-separated, wildcard-capable name list, a tinted tile (own fill colour and border width) under each match, and the NPC's name above its head. Model hull/outline, minimap names, menu highlight, respawn timer and the pet filter are not offered (`npcindicators` group, `PROGRESS.md` step 41) |
| Window title | done | `9Lite - <player>` once logged in, from the shell's own `ClientUI` title code; the adapter now supplies the name (`rt4` adapter, see `PROGRESS.md` step 40) |
| XP Tracker | done (session) | RuneLite panel port: overall gained/per hour, per-skill boxes with icon, configurable labels (XP gained / left / hr / actions), skill-coloured progress bar with percentage or time-to-level, pause/reset/compact menus (`xptracker` group) |

## The requested set

`Ref` is the RuneLite plugin directory inside `runelite-master` that can be read
locally as a reference, or `none` when this checkout has no counterpart and the
source would have to come from elsewhere.

| # | Plugin | Ref in `../runelite-master` | RT4 data it needs | Blocked on |
|---|---|---|---|---|
| 1 | XP Tracker | `xptracker` | `PlayerSkillXpTable.experience/baseLevels` | - (done) |
| 2 | Action Tooltips | `mousehighlight`, `interacthighlight` | entity under the cursor, menu entries | overlay layer |
| 3 | Loot logger | `loottracker` | `Inv` snapshots, `ObjStack` drops, chat loot lines | item name/price table |
| 4 | WASD | none (plugin-hub only) | `Keyboard`, `Mouse`, camera yaw | keyboard capture in the canvas |
| 5 | Ground tiles + tile indicator | `tileindicators`, `groundmarkers` | `SceneGraph` tiles, `Camera` projection | - (done: indicator; ground markers not started) |
| 6 | Quest helper | none (plugin-hub only) | quest varps (`VarpDomain`), interface ids | quest dataset + overlay |
| 7 | Ground items | `grounditems` | `ObjStack`/`ObjStackNode`, item names | price table, ownership, despawn timers (done without them) |
| 8 | Camera | `camera` | `Camera`, `GlobalConfig` | - (done) |
| 9 | Fishing / Woodcutting / Mining | `fishing`, `woodcutting`, `mining` | spot/rock ids, `NpcList`/`SceneGraph`, xp drops | overlay layer |
| 10 | Farming tracker | `timetracking` (partial) | patch varbits, `VarpDomain` | varbit map for 2009scape patches |
| 11 | Player indicators | `playerindicators` | `PlayerList`, `Player` name/combat/skull | overlay layer |
| 12 | NPC tagging | `npchighlight` | `NpcList`, `NpcType` | - (done: tile and name; hull/outline need a model hook) |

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
icon in `LiteIcons` (or RuneLite's PNG where one exists). The four plugins with
a panel today are Configuration, Plugins and XP Tracker, all covered.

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
2. **World to screen projection.** Done. `rt4.LiteProjection` wraps
   `ScriptRunner.projectToScreen` — the projection the client already uses for
   overhead text, head icons and hint arrows, so it matches the scene by
   construction instead of re-deriving the camera maths. `OverlayGraphics`
   exposes it in canvas pixels and returns null for points behind the camera or
   outside the game view.
3. **Item names and prices.** Ground items and the loot logger colour by value.
   The client must not phone home, so a price file has to be bundled with the
   build (or generated from the local server cache) rather than fetched at
   runtime.
4. **Event coverage.** From the client's own loop and its own choke points
   (`Rt4EventBridge`), plugins get `GameTick`, `GameStateChanged`,
   `StatChanged`, `ChatMessage`, `MenuEntryAdded`, `MenuOpened`,
   `MenuOptionClicked`, `NpcSpawned`, `NpcDespawned`, `ItemSpawned` and
   `ItemDespawned`. Locs (`GameObjectSpawned/Despawned`) and player spawns are
   still missing.

## Order

1. Overlay layer + projection (unblocks 2, 5, 7, 9, 11, 12). **Done.**
2. Ground items and tile indicators - the highest-value overlays, and they
   prove the overlay layer. **Done** (ground items as a full RuneLite port
   without GE prices, and tile indicator outlines without the fill).
3. Player indicators and NPC tagging - same layer, more entity data. **NPC
   tagging done** (tile + name); player indicators are not started and need
   player spawn events.
4. Loot logger and the skill helpers (fishing/woodcutting/mining).
5. WASD, then farming tracker, then quest helper.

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
