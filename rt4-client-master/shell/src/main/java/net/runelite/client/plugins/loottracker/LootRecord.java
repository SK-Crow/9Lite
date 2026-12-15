/*
 * 9Lite loot record (not RuneLite code).
 *
 * RuneLite's {@code LootTrackerRecord} is one loot event: a title (the NPC's
 * name), a subtitle (its combat level, or "(pickpocket)"), the items it dropped
 * and how many kills the record stands for. The RT4 protocol sends no drop
 * event, so 9Lite builds the same record from what it can see: the kill, and the
 * items the player then picks up. The shape is RuneLite's, so the panel can draw
 * it the same way.
 */
package net.runelite.client.plugins.loottracker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.client.item.ItemPrices;

final class LootRecord {
	private final long timeMillis;
	/** The NPC's name, as RuneLite's record title. */
	private final String title;
	/** "(lvl-2)", like RuneLite's subtitle, or null when the level is not known. */
	private final String subTitle;
	/** Item id to quantity, in the order the items were picked up. Grows per pickup. */
	private final Map<Integer, Integer> items = new LinkedHashMap<>();
	/** One kill. RuneLite's grouped view adds these up per NPC. */
	private final int kills = 1;

	LootRecord(long timeMillis, String title, String subTitle, Map<Integer, Integer> items) {
		this.timeMillis = timeMillis;
		this.title = title;
		this.subTitle = subTitle;
		addItems(items);
	}

	/** Adds a pickup's items to this kill, as RuneLite's record holds all of a kill's drops. */
	void addItems(Map<Integer, Integer> more) {
		for (Map.Entry<Integer, Integer> entry : more.entrySet()) {
			items.merge(entry.getKey(), entry.getValue(), Integer::sum);
		}
	}

	long getTimeMillis() {
		return timeMillis;
	}

	String getTitle() {
		return title;
	}

	String getSubTitle() {
		return subTitle;
	}

	Map<Integer, Integer> getItems() {
		return Collections.unmodifiableMap(items);
	}

	int getKills() {
		return kills;
	}

	/** What one unit of an item is worth in the chosen price type. */
	static int unitValue(int itemId, LootTrackerPriceType priceType) {
		return priceType == LootTrackerPriceType.HIGH_ALCHEMY
			? ItemPrices.highAlchemy(itemId)
			: ItemPrices.value(itemId);
	}

	/** The record's value at RuneLite's default Grand Exchange price type. */
	int getTotalValue() {
		return getTotalValue(LootTrackerPriceType.GRAND_EXCHANGE);
	}

	/** The record's value under the chosen price type, like RuneLite's LootTrackerItem. */
	int getTotalValue(LootTrackerPriceType priceType) {
		int value = 0;
		for (Map.Entry<Integer, Integer> entry : items.entrySet()) {
			value += unitValue(entry.getKey(), priceType) * entry.getValue();
		}
		return value;
	}
}
