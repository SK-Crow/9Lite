/*
 * 9Lite loot record (not RuneLite code).
 *
 * RuneLite keeps one record per kill, keyed by the NPC's name. The RT4 protocol
 * sends no drop events, so a 9Lite record is what the player picked up, plus the
 * NPC the client saw die just before it: RuneLite's record shape (a time, the
 * source, the items and their total value) with the source inferred rather than
 * sent by the server.
 */
package net.runelite.client.plugins.loottracker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.client.item.ItemPrices;

final class LootRecord {
	private final long timeMillis;
	/** The NPC the loot is credited to, or null when no kill preceded it. */
	private final String source;
	/** Item id to quantity, in the order the items were seen. */
	private final Map<Integer, Integer> items;
	private final int totalValue;

	LootRecord(long timeMillis, String source, Map<Integer, Integer> items) {
		this.timeMillis = timeMillis;
		this.source = source == null || source.isEmpty() ? null : source;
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

	/** The NPC this loot came from, or null when it was not picked up after a kill. */
	String getSource() {
		return source;
	}

	Map<Integer, Integer> getItems() {
		return items;
	}

	int getTotalValue() {
		return totalValue;
	}
}
