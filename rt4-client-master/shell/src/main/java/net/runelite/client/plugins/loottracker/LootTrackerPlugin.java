/*
 * 9Lite loot tracker plugin (not RuneLite code).
 *
 * RuneLite's LootTracker is fed by the injected client, which is told by the
 * server which NPC died and which items it dropped. The RT4 protocol says
 * neither, so 9Lite builds the same shape from what the client can see.
 *
 * <p><b>One record per kill, as in RuneLite.</b> A record is the NPC's name, its
 * combat level as the subtitle, and the items that landed on the ground when it
 * died. The panel groups the records by name, which is what RuneLite's grouped
 * view draws. There is no "Loot" or "Dropped" source: only an NPC's drops are
 * recorded, and items the player drops or takes from a bank never appear.</p>
 *
 * <p><b>The kill.</b> The server does not say "this NPC died"; it removes the NPC
 * the tick after, and RT4 calls {@code LiteHooks.npcDespawned} just before the
 * slot is cleared, so the client's own copy of the NPC is still readable. An NPC
 * that despawns while facing the player, while the player was facing it, or
 * while it still wears a hitsplat, and within 15 tiles, is a kill. The record is
 * made at that moment, so a kill counts even before a single item is seen.</p>
 *
 * <p><b>The items: the drops on the ground, not the pickups.</b> The server
 * spawns a dead NPC's drops as ground stacks on and next to its tile, and the
 * client sees each one as {@code ItemSpawned}. A spawn within
 * {@link #LOOT_RANGE_TILES} of the corpse, on its plane, while the kill is open,
 * is that kill's loot - whether the player picks it up or not. Spawns are also
 * kept for a few ticks before the death packet, because the two packets can
 * arrive either way round. Nothing here watches the backpack, so a withdrawal,
 * a trade or a shop purchase can never look like loot.</p>
 *
 * <p><b>The pictures.</b> Each item is drawn by the client's own inventory
 * sprite renderer through {@link net.runelite.client.item.ItemIcons}, with the
 * amount written on the picture, which is what RuneLite's item image is: the
 * sprite plus the number, no text line.</p>
 */
package net.runelite.client.plugins.loottracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.TileItem;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.item.ItemIcons;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import net.runelite.client.util.QuantityFormatter;
import rt4.NpcList;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.PlayerList;
import rt4.client;

@PluginDescriptor(
	name = "Loot Tracker",
	description = "Records the loot of each NPC you kill, with the items and their value.",
	configName = "loottracker",
	tags = {"loot", "drops", "value", "kill"},
	icon = "/net/runelite/client/plugins/loottracker/panel_icon.png"
)
public final class LootTrackerPlugin extends Plugin {
	/** {@code -D9lite.debugLoot=true} prints every kill, drop and ignored spawn. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugLoot");

	/**
	 * How long a kill stays open for its drops. A drop is spawned by the server
	 * on the death tick, so a few ticks is enough; the window is generous because
	 * the death packet and the spawn packets can arrive a tick apart.
	 */
	private static final int KILL_WINDOW_TICKS = 8;

	/**
	 * How far from the corpse a ground stack can appear and still be its drop.
	 * The server puts the loot on the NPC's own tile or one next to it.
	 */
	private static final int LOOT_RANGE_TILES = 2;

	/**
	 * How many ticks a spawn is remembered before the death packet. The server
	 * can send the spawn packets before the removal of the NPC, and then the
	 * spawns would have no kill to go to.
	 */
	private static final int SPAWN_LEAD_TICKS = 3;

	/** Ground spawns remembered, newest last, for the ordering above. */
	private static final int SPAWN_MEMORY = 24;

	/**
	 * How far from the player a dead NPC can be and still count. A melee kill is
	 * next to the player, a ranging or magic kill a few tiles away; anything
	 * further was not a kill this player was part of.
	 */
	private static final int KILL_RANGE_TILES = 15;

	/**
	 * How long the NPC the player was last seen facing can be taken as its
	 * target. The server clears the player's facing when the NPC dies, and the
	 * removal arrives after that, so the facing has to be remembered a few ticks
	 * back for the corpse to be recognised as this player's kill.
	 */
	private static final int TARGET_TICKS = 6;

	/** Records kept, bounded so the config value stays small. */
	private static final int MAX_RECORDS = 250;
	/** Where the history is persisted, in the plugin's own config group. */
	private static final String CONFIG_GROUP = "loottracker";
	/** The history format: one record per line, {@code time|name|level|item:qty,...}. */
	private static final String RECORDS_KEY = "history";
	/** The pickup-only history this tracker wrote before it recorded kills. */
	private static final String LEGACY_RECORDS_KEY = "records";

	private final ConfigManager configManager;
	private final LootTrackerPanel panel;

	/** Newest first, one record per kill. */
	private final List<LootRecord> records = new ArrayList<>();
	/** Ground stacks seen in the last few ticks, in case a drop beats its kill here. */
	private final List<Spawn> recentSpawns = new ArrayList<>();

	private List<String> ignored = new ArrayList<>();
	private List<String> ignoredEvents = new ArrayList<>();
	private long tick;
	private boolean loggedIn;

	/** The NPC the player was last seen facing, and the tick that was seen. */
	private int lastTargetIndex = -1;
	private long lastTargetTick;

	/** The kill loot is credited to, the tile it died on, and the tick its window closes. */
	private String killTitle;
	private String killSubTitle;
	private long killExpiry;
	private LootRecord killRecord;
	private boolean killChatPending;
	private boolean killChatSent;
	private WorldPoint killTile;
	private int killPlane;

	/** Set when the panel is waiting for icons the client thread has not drawn yet. */
	private boolean iconsPending;

	public LootTrackerPlugin(ConfigManager configManager) {
		this.configManager = configManager;
		this.panel = new LootTrackerPanel(this);
	}

	@Override
	public void startUp() {
		ignored = NameList.parse(configManager.getConfig(LootTrackerConfig.class).ignoredItems());
		ignoredEvents = NameList.parse(configManager.getConfig(LootTrackerConfig.class).ignoredEvents());
		loggedIn = false;
		recentSpawns.clear();
		resetKill();
		if (configManager.getConfig(LootTrackerConfig.class).rememberLoot()) {
			loadRecords();
		} else {
			records.clear();
			iconsPending = false;
		}
		panel.refresh();
		if (DEBUG) {
			System.out.println("loot-debug plugin started, " + records.size() + " records");
		}
	}

	/**
	 * Re-reads the settings after a change. Saving a record writes to this
	 * plugin's own config group, so the manager's settings hook lands here: it
	 * must not touch the live session, or the kill being tracked would be lost.
	 */
	public void reloadSettings() {
		final LootTrackerConfig config = configManager.getConfig(LootTrackerConfig.class);
		ignored = NameList.parse(config.ignoredItems());
		ignoredEvents = NameList.parse(config.ignoredEvents());
		panel.refresh();
	}

	/**
	 * Reads the session history back, newest first: one record per line,
	 * {@code time|name|level|item:qty,...}. A line that does not parse is skipped
	 * rather than losing the rest. A kill that dropped nothing is kept with an
	 * empty item list, because it still counts as a kill. The format this tracker
	 * wrote before it recorded kills is deleted, because its records have no NPC
	 * level and its sources were pickups, not kills.
	 */
	private void loadRecords() {
		final String stored = configManager.getConfiguration(CONFIG_GROUP, RECORDS_KEY);
		if (configManager.getConfiguration(CONFIG_GROUP, LEGACY_RECORDS_KEY) != null) {
			configManager.setConfiguration(CONFIG_GROUP, LEGACY_RECORDS_KEY, (String) null);
		}
		records.clear();
		if (stored == null || stored.isEmpty()) {
			return;
		}
		int skipped = 0;
		for (String line : stored.split("\n")) {
			final LootRecord record = parseRecord(line);
			if (record == null) {
				skipped++;
				continue;
			}
			records.add(record);
			if (records.size() >= MAX_RECORDS) {
				break;
			}
		}
		iconsPending = !records.isEmpty();
		System.out.println("Loot Tracker: restored " + records.size() + " records worth " + getTotalValue() + " gp"
			+ (skipped == 0 ? "" : ", skipped " + skipped + " damaged"));
	}

	private static LootRecord parseRecord(String line) {
		// time|title|level|items - the title is the NPC's name and holds no '|'.
		final String[] parts = line.split("\\|", 4);
		if (parts.length < 4) {
			return null;
		}
		final long time;
		final int level;
		try {
			time = Long.parseLong(parts[0]);
			level = Integer.parseInt(parts[2]);
		} catch (NumberFormatException e) {
			return null;
		}
		if (parts[1].isEmpty()) {
			return null;
		}
		final Map<Integer, Integer> items = new LinkedHashMap<>();
		for (String pair : parts[3].split(",")) {
			final int colon = pair.indexOf(':');
			if (colon <= 0) {
				continue;
			}
			try {
				items.put(Integer.parseInt(pair.substring(0, colon)), Integer.parseInt(pair.substring(colon + 1)));
			} catch (NumberFormatException e) {
				// One damaged pair does not lose the record's other items.
			}
		}
		return new LootRecord(time, parts[1], level > 0 ? "(lvl-" + level + ")" : null, items);
	}

	/** Writes the whole history back, newest first, when Remember loot is on. */
	private void saveRecords() {
		if (!configManager.getConfig(LootTrackerConfig.class).rememberLoot()) {
			return;
		}
		final StringBuilder out = new StringBuilder();
		for (LootRecord record : records) {
			if (out.length() > 0) {
				out.append('\n');
			}
			out.append(record.getTimeMillis()).append('|').append(record.getTitle()).append('|');
			out.append(levelOf(record.getSubTitle())).append('|');
			boolean first = true;
			for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
				if (!first) {
					out.append(',');
				}
				first = false;
				out.append(entry.getKey()).append(':').append(entry.getValue());
			}
			if (first) {
				// A kill that dropped nothing still needs a fourth field, or the
				// line loses its trailing '|' and is dropped when it is read back.
				out.append('.');
			}
		}
		configManager.setConfiguration(CONFIG_GROUP, RECORDS_KEY, out.toString());
	}

	/** The level back out of a "(lvl-2)" subtitle, or 0 when there is none. */
	private static int levelOf(String subTitle) {
		if (subTitle == null || !subTitle.startsWith("(lvl-") || !subTitle.endsWith(")")) {
			return 0;
		}
		try {
			return Integer.parseInt(subTitle.substring(5, subTitle.length() - 1));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	@Override
	public void shutDown() {
		loggedIn = false;
		recentSpawns.clear();
		resetKill();
		panel.refresh();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		tick++;
		// Restored records need their pictures drawn too, and the client thread is
		// the only place the sprite renderer may run. This is above the login test
		// because the history is drawn at the title screen as well.
		if (iconsPending) {
			prepareIcons();
		}
		if (killChatPending && killRecord != null) {
			killChatPending = false;
			killChatSent = true;
			sendKillChatMessage(killRecord);
		}
		// The client has no local player between logins: forget the open kill and
		// anything waiting for it, so a drop from the next session is not credited
		// to a kill from this one.
		if (PlayerList.self == null) {
			loggedIn = false;
			recentSpawns.clear();
			resetKill();
			lastTargetIndex = -1;
			return;
		}
		loggedIn = true;
		// Remember what the player is facing: an attack sets this to the NPC's
		// index, and the server clears it when the NPC dies, one packet before the
		// removal the despawn handler sees.
		final int facing = PlayerList.self.faceEntity;
		if (facing >= 0 && facing < 32768) {
			lastTargetIndex = facing;
			lastTargetTick = tick;
		}
		recentSpawns.removeIf(spawn -> tick - spawn.tick > SPAWN_LEAD_TICKS + KILL_WINDOW_TICKS);
	}

	/**
	 * A ground stack appeared. Within the open kill's window and range it is that
	 * kill's loot; otherwise it is remembered for a few ticks in case the kill's
	 * death packet has not arrived yet.
	 */
	@Subscribe
	private void onItemSpawned(ItemSpawned event) {
		if (!loggedIn || event.getItem() == null || event.getTile() == null) {
			return;
		}
		final TileItem item = event.getItem();
		final int id = item.getId();
		if (id < 0) {
			return;
		}
		final int quantity = Math.max(1, item.getQuantity());
		final WorldPoint tile = event.getTile().getWorldLocation();
		if (DEBUG) {
			System.out.println("loot-debug ground spawn " + id + " x" + quantity + " at " + describe(tile)
				+ " kill=" + killTitle + " window=" + (killTitle != null && tick <= killExpiry));
		}
		if (inKillWindow(tile)) {
			addDrop(id, quantity);
			return;
		}
		recentSpawns.add(new Spawn(tick, id, quantity, tile));
		while (recentSpawns.size() > SPAWN_MEMORY) {
			recentSpawns.remove(0);
		}
	}

	/**
	 * An NPC left the scene. RT4 calls its despawn hook just before the slot is
	 * cleared, so the client's own NPC is still in {@code NpcList.npcs} here and
	 * its facing, hitsplats and position can be read - none of which the API's
	 * {@code NpcDespawned} snapshot carries.
	 */
	@Subscribe
	private void onNpcDespawned(NpcDespawned event) {
		if (!loggedIn || PlayerList.self == null) {
			return;
		}
		final int index = event.getNpc().getIndex();
		if (index < 0 || index >= NpcList.npcs.length) {
			return;
		}
		final rt4.Npc npc = NpcList.npcs[index];
		if (npc == null || npc.type == null || npc.type.name == null) {
			return;
		}
		final String name = npc.type.name.toString();
		if (DEBUG && npc.type.combatLevel > 0) {
			System.out.println("loot-debug despawn " + name + " #" + index + " lvl=" + npc.type.combatLevel
				+ " face=" + npc.faceEntity + " selfFace=" + PlayerList.self.faceEntity
				+ " hit=" + recentlyHit(npc) + " dist=" + distanceTiles(npc)
				+ " target=" + wasTarget(index) + " kill=" + isKill(index, npc));
		}
		if (name.isEmpty() || !isKill(index, npc) || isEventIgnored(name)) {
			return;
		}
		startKill(index, npc, name);
	}

	/**
	 * Opens a kill: its record exists from this moment, so the kill counts even
	 * if every drop is taken by somebody else before this client sees it. Spawns
	 * that arrived just before the death packet are adopted here.
	 */
	private void startKill(int index, rt4.Npc npc, String name) {
		final WorldPoint tile = eventTileOf(index);
		killTitle = name;
		killSubTitle = npc.type.combatLevel > 0 ? "(lvl-" + npc.type.combatLevel + ")" : null;
		killExpiry = tick + KILL_WINDOW_TICKS;
		killTile = tile;
		killPlane = tile == null ? -1 : tile.getPlane();
		killRecord = new LootRecord(System.currentTimeMillis(), killTitle, killSubTitle, Collections.emptyMap());
		killChatPending = false;
		killChatSent = false;
		records.add(0, killRecord);
		while (records.size() > MAX_RECORDS) {
			records.remove(records.size() - 1);
		}
		iconsPending = true;
		if (DEBUG) {
			System.out.println("loot-debug kill " + name + " " + killSubTitle + " at " + describe(tile));
		}
		// The spawn packets can come before the removal: take the ones that are
		// close to this corpse and no older than the lead window.
		final Iterator<Spawn> iterator = recentSpawns.iterator();
		while (iterator.hasNext()) {
			final Spawn spawn = iterator.next();
			if (tick - spawn.tick <= SPAWN_LEAD_TICKS && near(spawn.tile)) {
				iterator.remove();
				addDrop(spawn.itemId, spawn.quantity);
			}
		}
		saveRecords();
		panel.refresh();
	}

	/** Adds one ground stack to the open kill. */
	private void addDrop(int itemId, int quantity) {
		if (killRecord == null || isIgnored(itemId)) {
			return;
		}
		killRecord.addItems(Collections.singletonMap(itemId, quantity));
		killExpiry = tick + KILL_WINDOW_TICKS;
		if (!killChatSent) {
			killChatPending = true;
		}
		iconsPending = true;
		prepareIcons();
		if (configManager.getConfig(LootTrackerConfig.class).logToConsole()) {
			System.out.println("Loot Tracker: " + describe(killTitle, killRecord.getItems())
				+ " (" + killRecord.getTotalValue() + " gp)");
		}
		saveRecords();
		panel.refresh();
	}

	/** Whether a ground stack is this kill's drop: same plane, close, window open. */
	private boolean inKillWindow(WorldPoint tile) {
		return killTitle != null && killRecord != null && tick <= killExpiry && near(tile);
	}

	private boolean near(WorldPoint tile) {
		if (tile == null || killTile == null) {
			return false;
		}
		if (killPlane >= 0 && tile.getPlane() != killPlane) {
			return false;
		}
		return Math.max(Math.abs(tile.getX() - killTile.getX()), Math.abs(tile.getY() - killTile.getY()))
			<= LOOT_RANGE_TILES;
	}

	/** The world tile of a dying NPC, from the client's own NPC list. */
	private static WorldPoint eventTileOf(int index) {
		if (index < 0 || index >= NpcList.npcs.length) {
			return null;
		}
		final rt4.Npc npc = NpcList.npcs[index];
		if (npc == null) {
			return null;
		}
		// Scene fine coordinates, the same space the client walks in; the world
		// tile adds the scene origin the client holds in Camera.originX/Y.
		return new WorldPoint((npc.xFine >> 7) + rt4.Camera.originX, (npc.yFine >> 7) + rt4.Camera.originY,
			rt4.Player.plane);
	}

	/**
	 * Whether a despawned NPC was killed rather than unloaded. Three signals, any
	 * of which is enough, and a distance limit so an NPC across the map cannot
	 * be credited: the NPC facing the player and the player facing the NPC are
	 * what a fight looks like (the server clears both when one side dies, but the
	 * removal arrives first), and a hitsplat still on screen means it took
	 * damage in the last few seconds. An NPC that simply walks out of the loaded
	 * scene faces where it is going and carries no hitsplat.
	 */
	private boolean isKill(int index, rt4.Npc npc) {
		if (npc.type.combatLevel <= 0 || distanceTiles(npc) > KILL_RANGE_TILES) {
			return false;
		}
		// The player was fighting this NPC a moment ago: the strongest signal, and
		// the only one the server leaves intact when it clears the facing on death.
		if (wasTarget(index)) {
			return true;
		}
		if (npc.faceEntity == 32768 + PlayerList.selfId) {
			return true;
		}
		if (npc.faceEntity >= 0 && npc.faceEntity < 32768 && PlayerList.self.faceEntity == npc.faceEntity) {
			return true;
		}
		return recentlyHit(npc);
	}

	/** Whether the player was facing this NPC within the last few ticks. */
	private boolean wasTarget(int index) {
		return lastTargetIndex == index && tick - lastTargetTick <= TARGET_TICKS;
	}

	/** Whether any of the NPC's four hitsplats is still on screen. */
	private static boolean recentlyHit(rt4.Npc npc) {
		for (int i = 0; i < npc.hitVisibleUntil.length; i++) {
			if (npc.hitVisibleUntil[i] > client.loop) {
				return true;
			}
		}
		return false;
	}

	/** Chebyshev distance from the player, in tiles. */
	private static int distanceTiles(rt4.Npc npc) {
		return Math.max(Math.abs(npc.xFine - PlayerList.self.xFine),
			Math.abs(npc.yFine - PlayerList.self.yFine)) / 128;
	}

	/** Forgets the open kill. */
	private void resetKill() {
		killTitle = null;
		killSubTitle = null;
		killExpiry = 0;
		killRecord = null;
		killTile = null;
		killPlane = -1;
		killChatPending = false;
		killChatSent = false;
	}

	/** RuneLite's kill-value line: "You've killed a Goblin for 28 loot." */
	void sendKillChatMessage(LootRecord record) {
		final LootTrackerConfig config = configManager.getConfig(LootTrackerConfig.class);
		if (!config.npcKillChatMessage() || record == null || record.getItems().isEmpty()) {
			return;
		}
		final String title = record.getTitle();
		if (title == null || title.isEmpty()) {
			return;
		}
		final String prefix = "aeiou".indexOf(Character.toLowerCase(title.charAt(0))) >= 0 ? "an" : "a";
		final String message = "You've killed " + prefix + " " + title + " for "
			+ QuantityFormatter.quantityToStackSize(record.getTotalValue(config.priceType())) + " loot.";
		rt4.Chat.add(rt4.JagString.EMPTY, 0, rt4.JagString.of(message));
	}

	private static String describe(WorldPoint tile) {
		return tile == null ? "?" : tile.getX() + "," + tile.getY() + " plane " + tile.getPlane();
	}

	/**
	 * Draws any item icon the panel is missing. The client thread is the only
	 * place the inventory sprite renderer may run, so this happens here rather
	 * than in the panel, and the panel is redrawn once the icons exist.
	 *
	 * <p>The panel shows folded boxes, so what it needs is one icon per item
	 * <em>and quantity</em>: the amount is drawn into the sprite, and a box that
	 * merged three kills' coins needs the summed amount, not one kill's.</p>
	 */
	private void prepareIcons() {
		if (!iconsPending) {
			return;
		}
		boolean missing = false;
		boolean drawn = false;
		for (LootGroup group : LootGroup.group(records, LootGroup.PANEL_GROUPS,
			configManager.getConfig(LootTrackerConfig.class).priceType())) {
			for (Map.Entry<Integer, Integer> entry : group.getItems().entrySet()) {
				if (ItemIcons.get(entry.getKey(), entry.getValue()) != null) {
					continue;
				}
				drawn = true;
				if (ItemIcons.prepare(entry.getKey(), entry.getValue()) == null) {
					missing = true;
				}
			}
		}
		if (!missing) {
			iconsPending = false;
		}
		if (drawn) {
			panel.refresh();
		}
	}

	private boolean isIgnored(int itemId) {
		if (ignored.isEmpty()) {
			return false;
		}
		final String name = itemName(itemId);
		return name != null && NameList.matchesAny(ignored, name);
	}

	/** Whether a loot source is in the Ignored loot sources list. */
	boolean isEventIgnored(String name) {
		return NameList.matchesAny(ignoredEvents, name);
	}

	/** The item's name from the client's cache table, or null before it is loaded. */
	static String itemName(int itemId) {
		if (ObjTypeList.archive == null) {
			return null;
		}
		final ObjType type = ObjTypeList.get(itemId);
		return type == null || type.name == null ? null : type.name.toString();
	}

	/** "27 x Coins, 1 x Bones" for a record, in item order. */
	static String describe(String title, Map<Integer, Integer> items) {
		final StringBuilder text = new StringBuilder();
		if (title != null) {
			text.append(title).append(": ");
		}
		for (Map.Entry<Integer, Integer> entry : items.entrySet()) {
			if (text.length() > 0 && text.charAt(text.length() - 1) != ' ') {
				text.append(", ");
			}
			final String name = itemName(entry.getKey());
			text.append(entry.getValue()).append(" x ").append(name == null ? "item " + entry.getKey() : name);
		}
		return text.toString();
	}

	/** Newest first; a copy, so the panel can read it off the tick thread safely. */
	List<LootRecord> getRecords() {
		return new ArrayList<>(records);
	}

	int getTotalValue() {
		int value = 0;
		for (LootRecord record : records) {
			value += record.getTotalValue();
		}
		return value;
	}

	/** Kills, which is RuneLite's "Total count". */
	int getKillCount() {
		int kills = 0;
		for (LootRecord record : records) {
			kills += record.getKills();
		}
		return kills;
	}

	/** "Reset All": forgets every record. */
	public void reset() {
		records.clear();
		resetKill();
		// The history is shared with the next session, so it has to go from the
		// config too, or Reset would only last until the next restart.
		saveRecords();
		panel.refresh();
	}

	/** Grouped view's per-box Reset: deletes every kill of one NPC. */
	void resetTitle(String title) {
		if (records.removeIf(record -> title.equals(record.getTitle()))) {
			saveRecords();
			panel.refresh();
		}
	}

	/** Single view's per-box Reset: deletes just the one kill behind the box. */
	void resetRecord(LootRecord record) {
		if (record != null && records.remove(record)) {
			saveRecords();
			panel.refresh();
		}
	}

	LootTrackerConfig getConfig() {
		return configManager.getConfig(LootTrackerConfig.class);
	}

	public LootTrackerPanel getPanel() {
		return panel;
	}

	/** A ground stack seen before its kill reached this client. */
	private static final class Spawn {
		private final long tick;
		private final int itemId;
		private final int quantity;
		private final WorldPoint tile;

		private Spawn(long tick, int itemId, int quantity, WorldPoint tile) {
			this.tick = tick;
			this.itemId = itemId;
			this.quantity = quantity;
			this.tile = tile;
		}
	}
}
