/*
 * 9Lite loot tracker plugin (not RuneLite code).
 *
 * RuneLite's LootTracker is fed by NPC drop events: the injected client tells it
 * which NPC died and which items it dropped. The RT4 protocol sends neither, so
 * 9Lite records the next best thing: the items the player actually picks up.
 *
 * <p>Two signals from the client are combined. A ground stack being removed
 * ({@code ItemDespawned}) says an item left the floor near the player, and a
 * backpack snapshot ({@link Backpack}) taken every game tick says what the
 * player now holds. Only a backpack gain that matches a ground removal from the
 * last couple of ticks counts as loot, so withdrawing from a bank, a trade or a
 * shop, and the tutorial handing out items, never show up in the panel.</p>
 */
package net.runelite.client.plugins.loottracker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemDespawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Loot Tracker",
	description = "Records the items you pick up, with their values.",
	configName = "loottracker",
	tags = {"loot", "drops", "value"},
	icon = "/net/runelite/client/plugins/loottracker/panel_icon.png"
)
public final class LootTrackerPlugin extends Plugin {
	/** {@code -D9lite.debugLoot=true} prints every snapshot, match and record. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugLoot");

	/**
	 * How many ticks a ground-item removal stays eligible for an inventory gain.
	 * The server sends both in the same packet cycle, but the packet can be
	 * applied between two ticks, so a small window is needed.
	 */
	private static final int MATCH_TICKS = 2;

	/** Records kept, bounded so the panel and the config value stay small. */
	private static final int MAX_RECORDS = 250;
	/** Where the history is persisted, in the plugin's own config group. */
	private static final String CONFIG_GROUP = "loottracker";
	private static final String RECORDS_KEY = "records";

	private final ConfigManager configManager;
	private final LootTrackerPanel panel;

	/** The backpack as of the last tick, item id to quantity. */
	private final Map<Integer, Integer> snapshot = new LinkedHashMap<>();
	/** Ground stacks removed lately, still waiting for a matching inventory gain. */
	private final Map<Integer, Pending> pending = new HashMap<>();
	/** Newest first. */
	private final List<LootRecord> records = new ArrayList<>();

	private List<String> ignored = new ArrayList<>();
	private long tick;
	private boolean loggedIn;
	private int totalValue;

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
		loadRecords();
		panel.refresh();
	}

	/**
	 * Reads the session history back, newest first.
	 *
	 * <p>RuneLite keeps its loot history in its config and shows it again after a
	 * restart; 9Lite kept it in memory only, so every restart started from an empty
	 * panel. The format is one record per line, {@code time|itemId:quantity,...},
	 * which is small enough for a config value and readable when someone opens the
	 * file. A line that does not parse is skipped rather than losing the rest.</p>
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
		final Map<Integer, Integer> items = new LinkedHashMap<>();
		for (String pair : line.substring(separator + 1).split(",")) {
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
		return items.isEmpty() ? null : new LootRecord(time, items);
	}

	/** Writes the whole history back, newest first. */
	private void saveRecords() {
		final StringBuilder out = new StringBuilder();
		for (LootRecord record : records) {
			if (out.length() > 0) {
				out.append('\n');
			}
			out.append(record.getTimeMillis()).append('|');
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
			return;
		}
		final Map<Integer, Integer> now = Backpack.snapshot();
		if (!loggedIn) {
			loggedIn = true;
			replaceSnapshot(now);
			return;
		}

		pending.values().removeIf(entry -> tick - entry.tick > MATCH_TICKS);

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
			if (matched <= 0) {
				continue;
			}
			waiting.remaining -= matched;
			if (isIgnored(id)) {
				continue;
			}
			looted.merge(id, matched, Integer::sum);
		}
		replaceSnapshot(now);

		if (looted.isEmpty()) {
			return;
		}
		final LootRecord record = new LootRecord(System.currentTimeMillis(), looted);
		records.add(0, record);
		while (records.size() > MAX_RECORDS) {
			records.remove(records.size() - 1);
		}
		totalValue += record.getTotalValue();
		if (configManager.getConfig(LootTrackerConfig.class).logToConsole()) {
			System.out.println("Loot Tracker: " + describe(record) + " (" + record.getTotalValue() + " gp)");
		}
		saveRecords();
		panel.refresh();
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
		final int quantity = Math.max(1, event.getItem().getQuantity());
		final Pending waiting = pending.get(id);
		if (waiting == null || tick - waiting.tick > MATCH_TICKS) {
			pending.put(id, new Pending(quantity, tick));
		} else {
			waiting.remaining += quantity;
			waiting.tick = tick;
		}
		if (DEBUG) {
			System.out.println("loot-debug ground removal " + id + " x" + quantity
				+ " at " + (event.getTile() == null ? "?" : event.getTile().getPlane()
					+ ":" + event.getTile().getSceneLocation()));
		}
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
		for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
			if (text.length() > 0) {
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

	/** "Reset": forgets every record, keeping the current backpack as the baseline. */
	public void reset() {
		records.clear();
		totalValue = 0;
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
