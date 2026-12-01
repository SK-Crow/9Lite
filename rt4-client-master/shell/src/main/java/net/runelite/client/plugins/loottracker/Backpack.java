/*
 * 9Lite backpack reader (not RuneLite code).
 *
 * The client keeps every inventory it has been sent in one table keyed by
 * inventory id. RuneLite calls the player's own 28-slot inventory id 93
 * ({@code InventoryID.INVENTORY}); 2009scape uses the same id for the backpack,
 * so the loot tracker reads it straight from the client instead of waiting for
 * an inventory hook that does not exist yet.
 */
package net.runelite.client.plugins.loottracker;

import java.util.LinkedHashMap;
import java.util.Map;
import rt4.Inv;

final class Backpack {
	/** The player's backpack: RuneLite's {@code InventoryID.INVENTORY}. */
	private static final int INVENTORY_ID = 93;

	private Backpack() {
	}

	/**
	 * The backpack's contents summed per item id, in slot order. An empty map
	 * when the client has no inventory yet (before login), never null.
	 */
	static Map<Integer, Integer> snapshot() {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Inv inv = (Inv) Inv.objectContainerCache.get(INVENTORY_ID);
		if (inv == null) {
			return counts;
		}
		for (int slot = 0; slot < inv.objectIds.length; slot++) {
			final int id = inv.objectIds[slot];
			if (id < 0) {
				continue;
			}
			// The client stores 1 for anything unstackable; a zero would mean a
			// slot the server has not filled properly, which is not a loss.
			final int quantity = Math.max(1, inv.objectStackSizes[slot]);
			counts.merge(id, quantity, Integer::sum);
		}
		return counts;
	}
}
