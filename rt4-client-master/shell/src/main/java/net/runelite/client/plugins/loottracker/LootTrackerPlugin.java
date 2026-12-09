/*
 * 9Lite loot tracker plugin (not RuneLite code).
 *
 * RuneLite's LootTracker is fed by NPC drop events: the injected client tells it
 * which NPC died and which items it dropped. The RT4 protocol sends neither, so
 * 9Lite records the next best thing: the items the player actually picks up,
 * credited to the NPC the client saw die just before.
 *
 * <p>Three signals from the client are combined. A ground stack being removed
 * ({@code ItemDespawned}) says an item left the floor near the player, and a
 * backpack snapshot ({@link Backpack}) taken every game tick says what the
 * player now holds. Only a backpack gain that matches a ground removal from the
 * last couple of ticks counts as loot, so withdrawing from a bank, a trade or a
 * shop, and the tutorial handing out items, never show up in the panel.</p>
 *
 * <p>The kill is inferred from the NPC list: the server does not say "this NPC
 * died", it removes the NPC the tick after, and RT4 calls
 * {@code LiteHooks.npcDespawned} just before the slot is cleared, so the client's
 * own copy of the NPC is still readable. An NPC that despawns while facing the
 * player, while the player is facing it, or while it still wears a hitsplat is
 * taken as a kill - that is what a fought-to-death NPC looks like, unlike one
 * that walked off the edge of the loaded scene. Loot picked up within
 * {@link #KILL_WINDOW_TICKS} ticks of that kill is credited to it, the way
 * RuneLite credits a drop to the NPC that was killed.</p>
 *
 * <p>Item icons are drawn for the panel the way RuneLite shows them: from the
 * item's own model, through the client's inventory sprite renderer
 * ({@link net.runelite.client.item.ItemIcons}).</p>
 *
 * <p><b>Drops.</b> A pickup is not the only way an item is loot. A ground stack
 * appearing near the player ({@code ItemSpawned}) is a drop: it is credited to
 * the NPC the player just killed, and an item the player dropped themselves
 * (the backpack went down by that amount as the stack appeared) is recorded
 * under the source "Dropped". A ground spawn waits two ticks before it is
 * credited, because the server sends a kill's drops before the NPC is removed,
 * so the kill that explains them is not known yet when they arrive. To keep the
 * books straight, a drop that is later picked up is not counted twice: a
 * recorded kill drop leaves a credit that the matching backpack gain spends.</p>
 */
package net.runelite.client.plugins.loottracker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.item.ItemIcons;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import rt4.NpcList;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.PlayerList;
import rt4.client;

@PluginDescriptor(
	name = "Loot Tracker",
	description = "Records the items you pick up, the items that drop around you, and the NPC they came from.",
	configName = "loottracker",
	tags = {"loot", "drops", "value", "kill"},
	icon = "/net/runelite/client/plugins/loottracker/panel_icon.png"
)
public final class LootTrackerPlugin extends Plugin {
	/** {@code -D9lite.debugLoot=true} prints every snapshot, match, kill and record. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugLoot");

	/**
	 * How many ticks a ground-item removal stays eligible for an inventory gain.
	 * The server sends both in the same packet cycle, but the packet can be
	 * applied between two ticks, so a small window is needed.
	 */
	private static final int MATCH_TICKS = 4;

	/**
	 * How long a kill keeps the loot credited to it. The drops of a kill are
	 * picked up over the next few seconds (bones, then the coins) and the server
	 * ticks every 600 ms, so 25 ticks is about fifteen seconds - long enough to
	 * finish the fight and take what dropped, short enough that a later pickup is
	 * not credited to a kill that had nothing to do with it. RuneLite has no such
	 * window: its server says which NPC dropped what.
	 */
	private static final int KILL_WINDOW_TICKS = 25;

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

	/**
	 * How long a ground spawn waits before it is credited. The server sends a
	 * kill's drops before the NPC is removed, so one or two ticks are needed for
	 * the kill to be known.
	 */
	private static final int SPAWN_DELAY_TICKS = 2;

	/**
	 * How long a recorded kill drop is remembered, so picking it up later is not
	 * counted a second time as a pickup.
	 */
	private static final int DROP_CREDIT_TICKS = 100;

	/** The source an item the player dropped themselves is recorded under. */
	private static final String DROPPED = "Dropped";

	/** Records kept, bounded so the panel and the config value stay small. */	private static final int MAX_RECORDS = 250;
	/** Where the history is persisted, in the plugin's own config group. */
	private static final String CONFIG_GROUP = "loottracker";
	private static final String RECORDS_KEY = "records";

	private final ConfigManager configManager;
	private final LootTrackerPanel panel;

	/** The backpack as of the last tick, item id to quantity. */
	private final Map<Integer, Integer> snapshot = new LinkedHashMap<>();
	/** Ground stacks removed lately, still waiting for a matching inventory gain. */
	private final Map<Integer, Pending> pending = new HashMap<>();
	/**
	 * Bag gains no ground removal has claimed yet. The server sends the backpack
	 * and ground updates in either order, so a pickup can be seen bag-first.
	 */
	private final Map<Integer, Pending> earlyGains = new HashMap<>();
	/**
	 * Bag losses seen lately. A ground spawn matched to one of them is the item
	 * the player dropped, not a monster's drop.
	 */
	private final Map<Integer, Pending> backpackLosses = new HashMap<>();
	/** Ground spawns seen but not credited yet, in arrival order. */
	private final List<Candidate> candidates = new ArrayList<>();
	/** Amount of an item already recorded as a drop, still waiting to be picked up. */
	private final Map<Integer, Pending> dropCredits = new HashMap<>();
	/** Ground stack amounts, by tile and item id, so a re-sent stack is only its increase. */
	private final Map<Long, Integer> groundStacks = new HashMap<>();
	/** Newest first. */
	private final List<LootRecord> records = new ArrayList<>();

	private List<String> ignored = new ArrayList<>();
	private long tick;
	private boolean loggedIn;
	private int totalValue;

	/** The NPC the player was last seen facing, and the tick that was seen. */
	private int lastTargetIndex = -1;
	private long lastTargetTick;
	/** The NPC of the last kill, and the tick its loot stops being credited to it. */
	private String activeSource;
	private long activeSourceExpiry;
	/** Set when the panel is waiting for icons the client thread has not drawn yet. */
	private boolean iconsPending;

	public LootTrackerPlugin(ConfigManager configManager) {
		this.configManager = configManager;
		this.panel = new LootTrackerPanel(this);
	}

	@Override
	public void startUp() {
		ignored = NameList.parse(configManager.getConfig(LootTrackerConfig.class).ignoredItems());
		loggedIn = false;
		snapshot.clear();
		pending.clear();
		earlyGains.clear();
		backpackLosses.clear();
		candidates.clear();
		dropCredits.clear();
		groundStacks.clear();
		activeSource = null;
		activeSourceExpiry = 0;
		loadRecords();
		panel.refresh();
	}

	/**
	 * Re-reads the settings after a change. Saving a record writes to this
	 * plugin's own config group, so the manager's settings hook lands here: it
	 * must not touch the live session, or the kill being tracked and the
	 * backpack baseline would be lost on the first pickup.
	 */
	public void reloadSettings() {
		ignored = NameList.parse(configManager.getConfig(LootTrackerConfig.class).ignoredItems());
		panel.refresh();
	}

	/**
	 * Reads the session history back, newest first.
	 *
	 * <p>RuneLite keeps its loot history in its config and shows it again after a
	 * restart; 9Lite kept it in memory only, so every restart started from an empty
	 * panel. The format is one record per line,
	 * {@code time|source|itemId:quantity,...}, which is small enough for a config
	 * value and readable when someone opens the file. A line that does not parse
	 * is skipped rather than losing the rest. Records written before the source
	 * column existed have no second {@code |} and are read as sourceless.</p>
	 */
	private void loadRecords() {
		final String stored = configManager.getConfiguration(CONFIG_GROUP, RECORDS_KEY);
		records.clear();
		totalValue = 0;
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
			totalValue += record.getTotalValue();
			if (records.size() >= MAX_RECORDS) {
				break;
			}
		}
		iconsPending = !records.isEmpty();
		System.out.println("Loot Tracker: restored " + records.size() + " records worth " + totalValue + " gp"
			+ (skipped == 0 ? "" : ", skipped " + skipped + " damaged"));
	}

	private static LootRecord parseRecord(String line) {
		final int separator = line.indexOf('|');
		if (separator <= 0) {
			return null;
		}
		final long time;
		try {
			time = Long.parseLong(line.substring(0, separator));
		} catch (NumberFormatException e) {
			return null;
		}
		String rest = line.substring(separator + 1);
		String source = null;
		final int next = rest.indexOf('|');
		if (next >= 0) {
			source = rest.substring(0, next);
			rest = rest.substring(next + 1);
		}
		final Map<Integer, Integer> items = new LinkedHashMap<>();
		for (String pair : rest.split(",")) {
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
		return items.isEmpty() ? null : new LootRecord(time, source, items);
	}

	/** Writes the whole history back, newest first. */
	private void saveRecords() {
		final StringBuilder out = new StringBuilder();
		for (LootRecord record : records) {
			if (out.length() > 0) {
				out.append('\n');
			}
			out.append(record.getTimeMillis()).append('|');
			if (record.getSource() != null) {
				out.append(record.getSource());
			}
			out.append('|');
			boolean first = true;
			for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
				if (!first) {
					out.append(',');
				}
				first = false;
				out.append(entry.getKey()).append(':').append(entry.getValue());
			}
		}
		configManager.setConfiguration(CONFIG_GROUP, RECORDS_KEY, out.toString());
	}

	@Override
	public void shutDown() {
		loggedIn = false;
		pending.clear();
		earlyGains.clear();
		backpackLosses.clear();
		candidates.clear();
		dropCredits.clear();
		groundStacks.clear();
		activeSource = null;
		panel.refresh();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		tick++;
		// The client has no local player between logins, and its backpack is
		// cleared with it: take the first in-game tick as the baseline instead of
		// counting whatever the login packet put there as loot.
		if (PlayerList.self == null) {
			loggedIn = false;
			snapshot.clear();
			pending.clear();
			earlyGains.clear();
			activeSource = null;
			lastTargetIndex = -1;
			return;
		}
		// Remember what the player is facing: an attack sets this to the NPC's
		// index, and the server clears it when the NPC dies, one packet before the
		// removal the despawn handler sees.
		final int facing = PlayerList.self.faceEntity;
		if (facing >= 0 && facing < 32768) {
			lastTargetIndex = facing;
			lastTargetTick = tick;
		}

		final Map<Integer, Integer> now = Backpack.snapshot();
		if (!loggedIn) {
			loggedIn = true;
			replaceSnapshot(now);
			prepareIcons();
			return;
		}

		pending.values().removeIf(entry -> tick - entry.tick > MATCH_TICKS);
		earlyGains.values().removeIf(entry -> tick - entry.tick > MATCH_TICKS);
		backpackLosses.values().removeIf(entry -> tick - entry.tick > MATCH_TICKS);
		dropCredits.values().removeIf(entry -> tick - entry.tick > DROP_CREDIT_TICKS);

		final Map<Integer, Integer> looted = new LinkedHashMap<>();
		for (Map.Entry<Integer, Integer> entry : now.entrySet()) {
			final int id = entry.getKey();
			final int gained = entry.getValue() - snapshot.getOrDefault(id, 0);
			if (gained <= 0) {
				continue;
			}
			final Pending waiting = pending.get(id);
			final int matched = waiting == null ? 0 : Math.min(gained, waiting.remaining);
			if (DEBUG) {
				System.out.println("loot-debug gain " + id + " x" + gained
					+ " pending=" + (waiting == null ? 0 : waiting.remaining) + " matched=" + matched);
			}
			if (matched > 0) {
				waiting.remaining -= matched;
				if (waiting.remaining <= 0) {
					pending.remove(id);
				}
				if (!isIgnored(id)) {
					looted.merge(id, matched, Integer::sum);
				}
			}
			final int unclaimed = gained - matched;
			if (unclaimed > 0) {
				final Pending early = earlyGains.get(id);
				if (early == null || tick - early.tick > MATCH_TICKS) {
					earlyGains.put(id, new Pending(unclaimed, tick));
				} else {
					early.remaining += unclaimed;
					early.tick = tick;
				}
			}
		}
		recordLosses(now);
		replaceSnapshot(now);
		prepareIcons();
		// A ground spawn of a kill's drop arrives before the kill does, so it is
		// credited a couple of ticks later, here.
		flushCandidates();

		if (looted.isEmpty()) {
			return;
		}
		final Map<Integer, Integer> fresh = withoutRecordedDrops(looted);
		if (!fresh.isEmpty()) {
			finishLoot(fresh, currentSource());
		}
	}

	/**
	 * Remembers what the backpack lost this tick. A ground spawn of that item
	 * within the next couple of ticks is the player's own drop.
	 */
	private void recordLosses(Map<Integer, Integer> now) {
		for (Map.Entry<Integer, Integer> entry : snapshot.entrySet()) {
			final int left = entry.getValue() - now.getOrDefault(entry.getKey(), 0);
			if (left <= 0) {
				continue;
			}
			final Pending loss = backpackLosses.get(entry.getKey());
			if (loss == null || tick - loss.tick > MATCH_TICKS) {
				backpackLosses.put(entry.getKey(), new Pending(left, tick));
			} else {
				loss.remaining += left;
				loss.tick = tick;
			}
		}
	}

	/**
	 * Credits the ground spawns seen a couple of ticks ago. A spawn waits, because
	 * the server sends a kill's drops before the NPC is removed, so the kill that
	 * explains them is not known when they arrive. A spawn that matches a backpack
	 * loss is the player's own drop; one inside an active kill's window is that
	 * NPC's drop; anything else (another player's drop, the scene filling in at
	 * login) is forgotten.
	 */
	private void flushCandidates() {
		if (candidates.isEmpty()) {
			return;
		}
		final Iterator<Candidate> iterator = candidates.iterator();
		while (iterator.hasNext()) {
			final Candidate candidate = iterator.next();
			if (tick - candidate.tick < SPAWN_DELAY_TICKS) {
				continue;
			}
			iterator.remove();
			if (tick - candidate.tick > MATCH_TICKS + SPAWN_DELAY_TICKS) {
				continue;
			}
			final int lost = claimLoss(candidate.itemId, candidate.quantity);
			if (lost > 0) {
				if (DEBUG) {
					System.out.println("loot-debug drop " + candidate.itemId + " x" + lost + " by the player");
				}
				finishLoot(Collections.singletonMap(candidate.itemId, lost), DROPPED);
				continue;
			}
			if (activeSource == null || tick > activeSourceExpiry) {
				continue;
			}
			final String source = currentSource();
			if (source == null) {
				continue;
			}
			if (DEBUG) {
				System.out.println("loot-debug drop " + candidate.itemId + " x" + candidate.quantity
					+ " from " + source);
			}
			// Recorded now, so picking it up later is not a second record.
			addCredit(candidate.itemId, candidate.quantity);
			finishLoot(Collections.singletonMap(candidate.itemId, candidate.quantity), source);
		}
	}

	/** Takes up to {@code quantity} from this item's backpack losses, and says how much it took. */
	private int claimLoss(int itemId, int quantity) {
		final Pending loss = backpackLosses.get(itemId);
		if (loss == null || tick - loss.tick > MATCH_TICKS) {
			return 0;
		}
		final int used = Math.min(quantity, loss.remaining);
		loss.remaining -= used;
		if (loss.remaining <= 0) {
			backpackLosses.remove(itemId);
		}
		return used;
	}

	/** Remembers that a recorded drop of this item is still on the floor. */
	private void addCredit(int itemId, int quantity) {
		final Pending credit = dropCredits.get(itemId);
		if (credit == null || tick - credit.tick > DROP_CREDIT_TICKS) {
			dropCredits.put(itemId, new Pending(quantity, tick));
		} else {
			credit.remaining += quantity;
			credit.tick = tick;
		}
	}

	/**
	 * Removes from a backpack gain the amount already recorded as a drop, so the
	 * same item is not counted once when it falls and again when it is taken.
	 */
	private Map<Integer, Integer> withoutRecordedDrops(Map<Integer, Integer> items) {
		final Map<Integer, Integer> out = new LinkedHashMap<>();
		for (Map.Entry<Integer, Integer> entry : items.entrySet()) {
			int quantity = entry.getValue();
			final Pending credit = dropCredits.get(entry.getKey());
			if (credit != null && tick - credit.tick <= DROP_CREDIT_TICKS) {
				final int used = Math.min(quantity, credit.remaining);
				credit.remaining -= used;
				quantity -= used;
				if (credit.remaining <= 0) {
					dropCredits.remove(entry.getKey());
				}
			}
			if (quantity > 0) {
				out.put(entry.getKey(), quantity);
			}
		}
		return out;
	}

	/** Adds one finished pickup to the history, the totals and the panel. */
	private void finishLoot(Map<Integer, Integer> items) {
		finishLoot(items, currentSource());
	}

	/** Adds one finished pickup or drop to the history, the totals and the panel. */
	private void finishLoot(Map<Integer, Integer> items, String source) {
		final LootRecord record = new LootRecord(System.currentTimeMillis(), source, items);
		records.add(0, record);
		while (records.size() > MAX_RECORDS) {
			records.remove(records.size() - 1);
		}
		totalValue += record.getTotalValue();
		iconsPending = true;
		prepareIcons();
		if (configManager.getConfig(LootTrackerConfig.class).logToConsole()) {
			System.out.println("Loot Tracker: " + describe(record) + " (" + record.getTotalValue() + " gp)");
		}
		saveRecords();
		panel.refresh();
	}

	/**
	 * An item landed on the ground near the player. It is only a candidate until
	 * its source is known: a kill's drops arrive before the NPC is removed, and a
	 * drop of the player's own arrives beside a backpack that just went down.
	 */
	@Subscribe
	private void onItemSpawned(ItemSpawned event) {
		if (!loggedIn || event.getItem() == null || event.getTile() == null || PlayerList.self == null) {
			if (DEBUG) {
				System.out.println("loot-debug ground spawn ignored: not in a session yet");
			}
			return;
		}
		if (!configManager.getConfig(LootTrackerConfig.class).recordDrops()) {
			if (DEBUG) {
				System.out.println("loot-debug ground spawn ignored: Record drops is off");
			}
			return;
		}
		final int id = event.getItem().getId();
		if (id < 0 || isIgnored(id)) {
			return;
		}
		final net.runelite.api.Point scene = event.getTile().getSceneLocation();
		final int level = event.getTile().getPlane();
		final int x = scene.getX();
		final int y = scene.getY();
		if (distanceTiles(x, y) > KILL_RANGE_TILES) {
			return;
		}
		// The client reports the whole stack, not the increase: the scene filling
		// in at login and a stack sent again both look like drops without this.
		final long key = groundKey(level, x, y, id);
		final int amount = Math.max(1, event.getItem().getQuantity());
		final int previous = groundStacks.getOrDefault(key, 0);
		groundStacks.put(key, amount);
		final int added = amount - previous;
		if (DEBUG) {
			System.out.println("loot-debug ground spawn " + id + " x" + amount + " (was " + previous
				+ ") at " + level + ":" + x + "," + y + " dist=" + distanceTiles(x, y));
		}
		if (added <= 0) {
			return;
		}
		candidates.add(new Candidate(key, id, added, tick));
	}

	@Subscribe
	private void onItemDespawned(ItemDespawned event) {
		if (!loggedIn || event.getItem() == null) {
			return;
		}
		final int id = event.getItem().getId();
		if (id < 0) {
			return;
		}
		int quantity = Math.max(1, event.getItem().getQuantity());
		if (DEBUG) {
			System.out.println("loot-debug ground removal " + id + " x" + quantity
				+ " at " + (event.getTile() == null ? "?" : event.getTile().getPlane()
					+ ":" + event.getTile().getSceneLocation()));
		}
		// Keep the ledger of what lies on each tile, and forget a candidate of this
		// item there: it left the floor, so the pickup is what gets recorded.
		if (event.getTile() != null) {
			final net.runelite.api.Point scene = event.getTile().getSceneLocation();
			final long key = groundKey(event.getTile().getPlane(), scene.getX(), scene.getY(), id);
			final int left = Math.max(0, groundStacks.getOrDefault(key, 0) - quantity);
			if (left == 0) {
				groundStacks.remove(key);
			} else {
				groundStacks.put(key, left);
			}
			candidates.removeIf(candidate -> candidate.key == key);
		}
		// A bag gain of this item that no removal claimed yet is the other half of
		// this pickup: the backpack packet reached the client first.
		final Pending early = earlyGains.get(id);
		if (early != null && tick - early.tick <= MATCH_TICKS) {
			final int matched = Math.min(quantity, early.remaining);
			early.remaining -= matched;
			if (early.remaining <= 0) {
				earlyGains.remove(id);
			}
			quantity -= matched;
			if (DEBUG) {
				System.out.println("loot-debug removal claimed waiting gain " + id + " x" + matched);
			}
			final Map<Integer, Integer> fresh = withoutRecordedDrops(Collections.singletonMap(id, matched));
			if (!fresh.isEmpty()) {
				finishLoot(fresh, currentSource());
			}
		}
		if (quantity <= 0) {
			return;
		}
		final Pending waiting = pending.get(id);
		if (waiting == null || tick - waiting.tick > MATCH_TICKS) {
			pending.put(id, new Pending(quantity, tick));
		} else {
			waiting.remaining += quantity;
			waiting.tick = tick;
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
			System.out.println("loot-debug despawn " + name + " #" + index + " face=" + npc.faceEntity
				+ " selfFace=" + PlayerList.self.faceEntity + " hit=" + recentlyHit(npc)
				+ " dist=" + distanceTiles(npc) + " target=" + wasTarget(index)
				+ " kill=" + isKill(index, npc));
		}
		if (name.isEmpty() || !isKill(index, npc)) {
			return;
		}
		activeSource = name;
		activeSourceExpiry = tick + KILL_WINDOW_TICKS;
		if (DEBUG) {
			System.out.println("loot-debug kill " + name + " #" + index
				+ " face=" + npc.faceEntity + " selfFace=" + PlayerList.self.faceEntity);
		}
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

	/**
	 * A key for the ground stack ledger: the plane, the scene tile and the item
	 * id packed into one long. Ids reach five figures and scene coordinates four,
	 * so the fields get 16 bits each above the plane.
	 */
	private static long groundKey(int level, int x, int y, int itemId) {
		return ((long) (level & 3) << 44) | ((long) (x & 0x3FFF) << 30) | ((long) (y & 0x3FFF) << 16)
			| (itemId & 0xFFFF);
	}

	/** Chebyshev distance from the player to a scene tile, in tiles. */
	private static int distanceTiles(int x, int y) {
		return Math.max(Math.abs(x * 128 + 64 - PlayerList.self.xFine),
			Math.abs(y * 128 + 64 - PlayerList.self.yFine)) / 128;
	}

	/** Chebyshev distance from the player, in tiles. */
	private static int distanceTiles(rt4.Npc npc) {
		return Math.max(Math.abs(npc.xFine - PlayerList.self.xFine),
			Math.abs(npc.yFine - PlayerList.self.yFine)) / 128;
	}

	/**
	 * The NPC the next loot is credited to, or null. Once a kill has been
	 * credited its window is extended, so the bones and then the coins of the
	 * same corpse both read as that NPC's loot.
	 */
	private String currentSource() {
		if (activeSource == null) {
			return null;
		}
		if (tick > activeSourceExpiry) {
			activeSource = null;
			return null;
		}
		activeSourceExpiry = tick + KILL_WINDOW_TICKS;
		return activeSource;
	}

	private void replaceSnapshot(Map<Integer, Integer> now) {
		snapshot.clear();
		snapshot.putAll(now);
		if (DEBUG) {
			final StringBuilder text = new StringBuilder("loot-debug backpack");
			for (Map.Entry<Integer, Integer> entry : now.entrySet()) {
				text.append(' ').append(entry.getKey()).append('x').append(entry.getValue());
			}
			System.out.println(text);
		}
	}

	/**
	 * Draws any item icon the panel is missing. The client thread is the only
	 * place the inventory sprite renderer may run, so this happens here rather
	 * than in the panel, and the panel is redrawn once the icons exist.
	 *
	 * <p>The panel shows folded boxes, not records, so what it needs is one icon
	 * per item <em>and quantity</em>: the amount is drawn into the sprite, and a
	 * box that merged three pickups of 27 coins needs the "81" sprite, not the
	 * "27" one. The same grouping the panel draws is run here to find them.</p>
	 */
	private void prepareIcons() {
		if (!iconsPending) {
			return;
		}
		boolean missing = false;
		for (LootGroup group : LootGroup.group(records, LootGroup.PANEL_GROUPS)) {
			for (Map.Entry<Integer, Integer> entry : group.getItems().entrySet()) {
				if (ItemIcons.get(entry.getKey(), entry.getValue()) != null) {
					continue;
				}
				if (ItemIcons.prepare(entry.getKey(), entry.getValue()) == null) {
					missing = true;
				}
			}
		}
		if (!missing) {
			iconsPending = false;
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

	/** The item's name from the client's cache table, or null before it is loaded. */
	static String itemName(int itemId) {
		if (ObjTypeList.archive == null) {
			return null;
		}
		final ObjType type = ObjTypeList.get(itemId);
		return type == null || type.name == null ? null : type.name.toString();
	}

	/** "27 x Coins, 1 x Bones" for a record, in item order. */
	static String describe(LootRecord record) {
		final StringBuilder text = new StringBuilder();
		if (record.getSource() != null) {
			text.append(record.getSource()).append(": ");
		}
		for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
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
		return totalValue;
	}

	int getLootCount() {
		return records.size();
	}

	/** Records credited to an NPC: the kills that produced loot. */
	int getKillCount() {
		int kills = 0;
		for (LootRecord record : records) {
			if (record.getSource() != null) {
				kills++;
			}
		}
		return kills;
	}

	/** "Reset": forgets every record, keeping the current backpack as the baseline. */
	public void reset() {
		records.clear();
		totalValue = 0;
		activeSource = null;
		// The history is shared with the next session, so it has to go from the
		// config too, or Reset would only last until the next restart.
		saveRecords();
		panel.refresh();
	}

	LootTrackerConfig getConfig() {
		return configManager.getConfig(LootTrackerConfig.class);
	}

	public LootTrackerPanel getPanel() {
		return panel;
	}

	/** A ground spawn that may be a drop, waiting for its source to be known. */
	private static final class Candidate {
		private final long key;
		private final int itemId;
		private final int quantity;
		private final long tick;

		private Candidate(long key, int itemId, int quantity, long tick) {
			this.key = key;
			this.itemId = itemId;
			this.quantity = quantity;
			this.tick = tick;
		}
	}

	/** A ground stack that left the floor, and how much of it is still unmatched. */
	private static final class Pending {
		private int remaining;
		private long tick;

		private Pending(int remaining, long tick) {
			this.remaining = remaining;
			this.tick = tick;
		}
	}
}
