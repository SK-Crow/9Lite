/*
 * 9Lite loot record (not RuneLite code).
 *
 * RuneLite keeps one record per kill, keyed by the NPC's name. The RT4 protocol
 * sends no drop events, so a 9Lite record is what the player picked up in one
 * tick: RuneLite's record shape (a time, the items and their total value)
 * without the source it cannot know.
 */
package net.runelite.client.plugins.loottracker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.client.item.ItemPrices;

final class LootRecord {
	private final long timeMillis;
	/** Item id to quantity, in the order the items were seen. */
	private final Map<Integer, Integer> items;
	private final int totalValue;

	LootRecord(long timeMillis, Map<Integer, Integer> items) {
		this.timeMillis = timeMillis;
		this.items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
		int value = 0;
		for (Map.Entry<Integer, Integer> entry : this.items.entrySet()) {
			// The market price when the shipped table knows the item, else its
			// alchemy value; `ItemPrices.value` owns that rule.
			value += ItemPrices.value(entry.getKey()) * entry.getValue();
		}
		this.totalValue = value;
	}

	long getTimeMillis() {
		return timeMillis;
	}

	Map<Integer, Integer> getItems() {
		return items;
	}

	int getTotalValue() {
		return totalValue;
	}
}
