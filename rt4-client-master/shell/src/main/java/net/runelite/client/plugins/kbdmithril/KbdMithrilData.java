/*
 * 9Lite King Black Dragon / Mithril dragons data (not RuneLite code).
 *
 * NPC ids, lair bounds and item ids come from 2009scape's KingBlackDragonNPC,
 * KingBlackDragonArea, MithrilDragonNPC, Tasks (Mithril dragons), AncientCavern,
 * npc_configs.json, npc_spawns.json and item_configs.json. The drop weights
 * come from drop_tables.json: the King Black Dragon entry (NPC 50 and 2642)
 * and the Mithril dragon entry (NPC 5363; NPC 8424 has no drop table).
 */
package net.runelite.client.plugins.kbdmithril;

import java.util.Locale;
import java.util.Map;

public final class KbdMithrilData {
	public static final int KBD_NPC_ID = 50;
	public static final int KBD_ALT_NPC_ID = 2642;
	public static final int MITHRIL_NPC_ID = 5363;
	public static final int MITHRIL_ALT_NPC_ID = 8424;

	public static final int VISAGE_ITEM_ID = 11286;
	public static final int VISAGE_NOTED_ITEM_ID = 11287;
	public static final int FULL_HELM_ITEM_ID = 11335;
	public static final int FULL_HELM_NOTED_ITEM_ID = 11336;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	/** Main-table weights and totals from 2009scape's drop_tables.json. */
	public static final double KBD_VISAGE_WEIGHT = 0.20404;
	public static final double KBD_MAIN_TOTAL_WEIGHT = 1020.20404;
	public static final double MITHRIL_VISAGE_WEIGHT = 0.07580995;
	public static final double MITHRIL_FULL_HELM_WEIGHT = 0.02369060939;
	public static final double MITHRIL_MAIN_TOTAL_WEIGHT = 758.09950055939;

	public static final int KBD_VISAGE_ONE_IN = 5000;
	public static final int MITHRIL_VISAGE_ONE_IN = 10000;
	public static final int MITHRIL_FULL_HELM_ONE_IN = 32000;

	/** The dragon lairs and the rest of the world. */
	public enum Area {
		KBD_LAIR("King Black Dragon lair", 0, 2256, 4680, 2287, 4711),
		ANCIENT_CAVERN("Ancient Cavern", 1, 1723, 5278, 1831, 5394),
		AWAY("Away", -1, 0, 0, 0, 0);

		public final String displayName;
		public final int plane;
		public final int minX;
		public final int minY;
		public final int maxX;
		public final int maxY;

		Area(String displayName, int plane, int minX, int minY, int maxX, int maxY) {
			this.displayName = displayName;
			this.plane = plane;
			this.minX = minX;
			this.minY = minY;
			this.maxX = maxX;
			this.maxY = maxY;
		}

		public boolean contains(int x, int y, int plane) {
			return this.plane >= 0 && this.plane == plane
				&& x >= minX && x <= maxX && y >= minY && y <= maxY;
		}
	}

	/** Rare gear tracked for both dragons. */
	public enum Gear {
		DRACONIC_VISAGE("Draconic visage", VISAGE_ITEM_ID, VISAGE_NOTED_ITEM_ID),
		DRAGON_FULL_HELM("Dragon full helm", FULL_HELM_ITEM_ID, FULL_HELM_NOTED_ITEM_ID);

		public final String displayName;
		public final int itemId;
		public final int notedItemId;

		Gear(String displayName, int itemId, int notedItemId) {
			this.displayName = displayName;
			this.itemId = itemId;
			this.notedItemId = notedItemId;
		}

		public int owned(Map<Integer, Integer> counts) {
			return count(counts, itemId) + count(counts, notedItemId);
		}

		public String statusText(Map<Integer, Integer> counts) {
			final int amount = owned(counts);
			return amount > 0 ? "Owned: " + formatNumber(amount) : "None";
		}
	}

	private KbdMithrilData() {
	}

	public static boolean isKbdNpc(int npcId) {
		return npcId == KBD_NPC_ID || npcId == KBD_ALT_NPC_ID;
	}

	public static boolean isMithrilNpc(int npcId) {
		return npcId == MITHRIL_NPC_ID || npcId == MITHRIL_ALT_NPC_ID;
	}

	public static boolean isDragonNpc(int npcId) {
		return isKbdNpc(npcId) || isMithrilNpc(npcId);
	}

	/** The lair at a tile, or Away when the tile is outside both lairs. */
	public static Area areaAt(int x, int y, int plane) {
		for (Area area : Area.values()) {
			if (area != Area.AWAY && area.contains(x, y, plane)) {
				return area;
			}
		}
		return Area.AWAY;
	}

	/** Rounds total weight / drop weight to a whole 1-in-N chance; -1 when invalid. */
	public static int oneIn(double weight, double totalWeight) {
		if (!(weight > 0.0) || !(totalWeight > 0.0) || weight > totalWeight) {
			return -1;
		}
		return (int) Math.round(totalWeight / weight);
	}

	public static String chanceText(int oneIn) {
		return oneIn > 0 ? "1/" + formatNumber(oneIn) : "-";
	}

	/** Merges item counts from one container into the map, ignoring empty slots. */
	public static void addContainer(Map<Integer, Integer> counts, int[] itemIds, int[] stackSizes) {
		if (itemIds == null || counts == null) {
			return;
		}
		for (int slot = 0; slot < itemIds.length; slot++) {
			final int id = itemIds[slot];
			if (id < 0) {
				continue;
			}
			final int amount = stackSizes == null || slot >= stackSizes.length
				? 1 : Math.max(1, stackSizes[slot]);
			counts.merge(id, amount, Integer::sum);
		}
	}

	/** Adds worn equipment; component 387 child 28 stores item id plus one, zero when empty. */
	public static void addEquipment(Map<Integer, Integer> counts, int[] rawTypes) {
		if (rawTypes == null || counts == null) {
			return;
		}
		for (int raw : rawTypes) {
			if (raw > 0) {
				counts.merge(raw - 1, 1, Integer::sum);
			}
		}
	}

	public static int count(Map<Integer, Integer> counts, int itemId) {
		if (counts == null) {
			return 0;
		}
		final Integer value = counts.get(itemId);
		return value == null ? 0 : Math.max(0, value);
	}

	public static String formatNumber(int value) {
		return String.format(Locale.US, "%,d", value);
	}
}
