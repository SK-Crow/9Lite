/*
 * 9Lite loot group (not RuneLite code).
 *
 * RuneLite's grouped view folds every record with the same title (and type) into
 * one box and counts the kills behind it: the NPC's name, "x 3", the summed
 * value, and the items of all three kills under it. This class is that fold. The
 * order of the items inside a box is by total value, highest first, as
 * `LootTrackerBox.buildItems` sorts them in RuneLite.
 */
package net.runelite.client.plugins.loottracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class LootGroup {
	/** Boxes the panel draws at once; older groups stay in the history. */
	static final int PANEL_GROUPS = 50;

	/** The NPC the loot came from. */
	private final String title;
	/** RuneLite's subtitle: the NPC's level, or "(pickpocket)". */
	private final String subTitle;
	/** Records folded into this box, one per kill. */
	private final int kills;
	/** Item id to quantity, most valuable first, like RuneLite's box. */
	private final Map<Integer, Integer> items;
	private final int totalValue;
	/** The record behind a single-kill box, so Reset can delete just that kill. */
	private final LootRecord record;

	private LootGroup(String title, String subTitle, int kills, Map<Integer, Integer> items, int totalValue,
		LootRecord record) {
		this.title = title;
		this.subTitle = subTitle;
		this.kills = kills;
		this.items = Collections.unmodifiableMap(items);
		this.totalValue = totalValue;
		this.record = record;
	}

	/** Folds a newest-first record list into boxes, newest box first. */
	static List<LootGroup> group(List<LootRecord> records, int max, LootTrackerPriceType priceType) {
		final Map<String, Fold> folds = new LinkedHashMap<>();
		for (LootRecord record : records) {
			Fold fold = folds.get(record.getTitle());
			if (fold == null) {
				fold = new Fold(record.getTitle(), record.getSubTitle(), priceType);
				folds.put(record.getTitle(), fold);
			}
			fold.add(record);
		}
		final List<LootGroup> groups = new ArrayList<>(folds.size());
		for (Fold fold : folds.values()) {
			if (groups.size() >= max) {
				break;
			}
			groups.add(fold.finish(null));
		}
		return groups;
	}

	/** One box per record, newest first: RuneLite's single-kill view. */
	static List<LootGroup> single(List<LootRecord> records, int max, LootTrackerPriceType priceType) {
		final List<LootGroup> boxes = new ArrayList<>(Math.min(records.size(), max));
		for (LootRecord record : records) {
			if (boxes.size() >= max) {
				break;
			}
			final Fold fold = new Fold(record.getTitle(), record.getSubTitle(), priceType);
			fold.add(record);
			boxes.add(fold.finish(record));
		}
		return boxes;
	}

	String getTitle() {
		return title;
	}

	String getSubTitle() {
		return subTitle;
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

	LootRecord getRecord() {
		return record;
	}

	/** One box while it is being filled. */
	private static final class Fold {
		private final String title;
		private final String subTitle;
		private final LootTrackerPriceType priceType;
		private final Map<Integer, Integer> items = new LinkedHashMap<>();
		private int kills;

		private Fold(String title, String subTitle, LootTrackerPriceType priceType) {
			this.title = title;
			this.subTitle = subTitle;
			this.priceType = priceType;
		}

		private void add(LootRecord record) {
			kills += record.getKills();
			for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
				items.merge(entry.getKey(), entry.getValue(), Integer::sum);
			}
		}

		private LootGroup finish(LootRecord record) {
			final List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(items.entrySet());
			sorted.sort(Comparator.comparingLong(
				(Map.Entry<Integer, Integer> entry) -> (long) LootRecord.unitValue(entry.getKey(), priceType) * entry.getValue())
				.reversed());
			final Map<Integer, Integer> ordered = new LinkedHashMap<>();
			int value = 0;
			for (Map.Entry<Integer, Integer> entry : sorted) {
				ordered.put(entry.getKey(), entry.getValue());
				value += LootRecord.unitValue(entry.getKey(), priceType) * entry.getValue();
			}
			return new LootGroup(title, subTitle, kills, ordered, value, record);
		}
	}
}
