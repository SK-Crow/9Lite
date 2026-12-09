/*
 * 9Lite loot group (not RuneLite code).
 *
 * RuneLite's panel draws one box per loot event: the NPC's name, how many kills
 * it counts, the total value on the right, and the drop's items underneath as
 * sprites. A 9Lite record is one pickup, so a panel of records reads as a log of
 * timestamps - which is exactly what the owner did not want. A group is the same
 * record list folded by source, the way RuneLite's grouped view folds kills:
 * every item's quantities are added up, the value is summed, and the kills count
 * is how many records went into the box.
 */
package net.runelite.client.plugins.loottracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.client.item.ItemPrices;

final class LootGroup {
	/** Boxes the panel draws at once; older groups stay in the history. */
	static final int PANEL_GROUPS = 50;

	/** The NPC the loot is credited to, or null when no kill preceded it. */
	private final String source;
	/** Records folded into this box: one per pickup, so one per drop taken. */
	private final int kills;
	/** Item id to quantity, most valuable first, like RuneLite's box. */
	private final Map<Integer, Integer> items;
	private final int totalValue;

	private LootGroup(String source, int kills, Map<Integer, Integer> items, int totalValue) {
		this.source = source;
		this.kills = kills;
		this.items = Collections.unmodifiableMap(items);
		this.totalValue = totalValue;
	}

	/**
	 * Folds a newest-first record list into boxes, newest box first. The order of
	 * the items inside a box is by total value, highest first, which is RuneLite's
	 * order too, so the best drop of a kill is the first icon.
	 */
	static List<LootGroup> group(List<LootRecord> records, int max) {
		final Map<String, Fold> folds = new LinkedHashMap<>();
		for (LootRecord record : records) {
			final String key = record.getSource() == null ? "" : record.getSource();
			Fold fold = folds.get(key);
			if (fold == null) {
				fold = new Fold(record.getSource());
				folds.put(key, fold);
			}
			fold.add(record);
		}

		final List<LootGroup> groups = new ArrayList<>(folds.size());
		for (Fold fold : folds.values()) {
			if (groups.size() >= max) {
				break;
			}
			groups.add(fold.finish());
		}
		return groups;
	}

	String getSource() {
		return source;
	}

	int getKills() {
		return kills;
	}

	Map<Integer, Integer> getItems() {
		return items;
	}

	int getTotalValue() {
		return totalValue;
	}

	/** One box while it is being filled. */
	private static final class Fold {
		private final String source;
		private final Map<Integer, Integer> items = new LinkedHashMap<>();
		private int kills;
		private int totalValue;

		private Fold(String source) {
			this.source = source;
		}

		private void add(LootRecord record) {
			kills++;
			totalValue += record.getTotalValue();
			for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
				final int merged = items.getOrDefault(entry.getKey(), 0) + entry.getValue();
				items.put(entry.getKey(), merged);
			}
		}

		private LootGroup finish() {
			final List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(items.entrySet());
			sorted.sort(Comparator.comparingLong(
				(Map.Entry<Integer, Integer> entry) -> (long) ItemPrices.value(entry.getKey()) * entry.getValue())
				.reversed());
			final Map<Integer, Integer> ordered = new LinkedHashMap<>();
			for (Map.Entry<Integer, Integer> entry : sorted) {
				ordered.put(entry.getKey(), entry.getValue());
			}
			return new LootGroup(source, kills, ordered, totalValue);
		}
	}
}
