/*
 * 9Lite Tormented Demons data (not RuneLite code).
 *
 * The NPC ids, protection and attack styles, arena bounds, spawn tiles, shield
 * messages, respawn delay and dragon item ids come from 2009scape's
 * TormentedDemonNPC, TormentedDemonArea, npc_configs.json, npc_spawns.json,
 * drop_tables.json and item_configs.json.
 */
package net.runelite.client.plugins.torment;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TormentedDemonData {
	public static final int MIN_NPC_ID = 8349;
	public static final int MAX_NPC_ID = 8366;

	/** TormentedDemonArea uses ZoneBorders.forRegion(10329). */
	public static final int REGION_ID = 10329;
	public static final int REGION_MIN_X = (REGION_ID >> 8) << 6;
	public static final int REGION_MIN_Y = (REGION_ID & 0xFF) << 6;
	public static final int REGION_MAX_X = REGION_MIN_X + 63;
	public static final int REGION_MAX_Y = REGION_MIN_Y + 63;

	/** npc_configs.json respawn_delay for every Tormented demon id. */
	public static final int RESPAWN_TICKS = 100;
	public static final int MAX_LIFEPOINTS = 326;

	/** npc_spawns.json: four 8349 spawns and two 8358 spawns. */
	public static final int[][] SPAWN_TILES = {
		{2589, 5735}, {2589, 5713}, {2610, 5709}, {2613, 5732},
		{2601, 5710}, {2603, 5737}
	};

	/** TormentedDemonNPC: the fire shield is down for 60 seconds. */
	public static final long SHIELD_DOWN_MS = 60_000L;
	public static final int SHIELD_GRAPHIC = 1885;
	public static final int DARKLIGHT_ITEM_ID = 6746;
	public static final int HOLY_WATER_ITEM_ID = 732;

	/** TormentedDemonNPC: combat style graphics for the attack cue. */
	public static final int MAGIC_PROJECTILE_GRAPHIC = 1884;
	public static final int RANGED_PROJECTILE_GRAPHIC = 1887;

	public static final String WEAKEN_MESSAGE = "The demon is temporarily weakened by your weapon.";
	public static final String REGAIN_MESSAGE = "The Tormented demon regains its strength against your weapon.";
	public static final String KILL_MESSAGE = "Your Tormented demon killcount is now:";

	public static final int DRAGON_CLAWS_ITEM_ID = 14484;
	public static final int DRAGON_PLATEBODY_ITEM_ID = 14479;
	public static final int ARMOUR_LUMP_ITEM_ID = 14472;
	public static final int ARMOUR_SLICE_ITEM_ID = 14474;
	public static final int ARMOUR_SHARD_ITEM_ID = 14476;
	private static final int[] DRAGON_CLAWS_IDS = {14484, 14485, 14486};
	private static final int[] DRAGON_PLATEBODY_IDS = {14479, 14480, 14481};
	private static final int[] LUMP_IDS = {14472, 14473};
	private static final int[] SLICE_IDS = {14474, 14475};
	private static final int[] SHARD_IDS = {14476, 14477};

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	/** Warn on a low prayer pool and while protection prayer points drop. */
	public static final int LOW_PRAYER_THRESHOLD = 10;
	public static final long PRAYER_DRAIN_WARN_MS = 3000L;

	public enum DemonStyle {
		MELEE("Melee"),
		RANGE("Range"),
		MAGIC("Magic");

		public final String displayName;

		DemonStyle(String displayName) {
			this.displayName = displayName;
		}
	}

	/** One dragon armour piece's ownership across backpack, bank and equipment. */
	public static final class DragonGear {
		public final boolean claws;
		public final boolean platebody;
		public final boolean lump;
		public final boolean slice;
		public final boolean shard;

		DragonGear(boolean claws, boolean platebody, boolean lump, boolean slice, boolean shard) {
			this.claws = claws;
			this.platebody = platebody;
			this.lump = lump;
			this.slice = slice;
			this.shard = shard;
		}

		/** 0 to 3: lump, slice and shard; a finished platebody counts as 3. */
		public int platePieces() {
			if (platebody) {
				return 3;
			}
			int count = 0;
			if (lump) {
				count++;
			}
			if (slice) {
				count++;
			}
			if (shard) {
				count++;
			}
			return count;
		}

		public String ownedText() {
			if (platebody) {
				return "Dragon platebody";
			}
			final StringBuilder out = new StringBuilder();
			if (lump) {
				append(out, "Lump");
			}
			if (slice) {
				append(out, "Slice");
			}
			if (shard) {
				append(out, "Shard");
			}
			return out.length() == 0 ? "None" : out.toString();
		}

		public String missingText() {
			if (platebody) {
				return "Complete";
			}
			if (lump && slice && shard) {
				return "Blast fusion hammer";
			}
			final StringBuilder out = new StringBuilder();
			if (!lump) {
				append(out, "Lump");
			}
			if (!slice) {
				append(out, "Slice");
			}
			if (!shard) {
				append(out, "Shard");
			}
			return out.toString();
		}
	}

	private TormentedDemonData() {
	}

	public static boolean isDemon(int npcId) {
		return npcId >= MIN_NPC_ID && npcId <= MAX_NPC_ID;
	}

	/** Protection style from npc_configs.json and TormentedDemonNPC.MELEE/MAGE/RANGE. */
	public static DemonStyle protection(int npcId) {
		if (!isDemon(npcId)) {
			return null;
		}
		final int offset = (npcId - MIN_NPC_ID) % 9;
		switch (offset % 3) {
			case 0:
				return DemonStyle.MELEE;
			case 1:
				return DemonStyle.MAGIC;
			default:
				return DemonStyle.RANGE;
		}
	}

	/** Attack style from npc_configs.json combat_style for the same NPC id. */
	public static DemonStyle attack(int npcId) {
		if (!isDemon(npcId)) {
			return null;
		}
		final int group = ((npcId - MIN_NPC_ID) % 9) / 3;
		switch (group) {
			case 0:
				return DemonStyle.MAGIC;
			case 1:
				return DemonStyle.RANGE;
			default:
				return DemonStyle.MELEE;
		}
	}

	public static boolean isInArena(int x, int y) {
		return x >= REGION_MIN_X && x <= REGION_MAX_X
			&& y >= REGION_MIN_Y && y <= REGION_MAX_Y;
	}

	public static boolean isSpawnTile(int x, int y) {
		for (int[] tile : SPAWN_TILES) {
			if (tile[0] == x && tile[1] == y) {
				return true;
			}
		}
		return false;
	}

	public static boolean isWeakenMessage(String message) {
		return message != null && message.contains(WEAKEN_MESSAGE);
	}

	public static boolean isRegainMessage(String message) {
		return message != null && message.contains(REGAIN_MESSAGE);
	}

	public static boolean isKillMessage(String message) {
		return message != null && message.contains(KILL_MESSAGE);
	}

	/** Builds the dragon gear state from owned item counts. */
	public static DragonGear gearFor(Map<Integer, Integer> ownedCounts) {
		return new DragonGear(
			anyOwned(ownedCounts, DRAGON_CLAWS_IDS),
			anyOwned(ownedCounts, DRAGON_PLATEBODY_IDS),
			anyOwned(ownedCounts, LUMP_IDS),
			anyOwned(ownedCounts, SLICE_IDS),
			anyOwned(ownedCounts, SHARD_IDS));
	}

	/** Merges item counts from one container into the map, ignoring empty slots. */
	public static void addContainer(Map<Integer, Integer> ownedCounts, int[] itemIds, int[] stackSizes) {
		if (itemIds == null || ownedCounts == null) {
			return;
		}
		for (int slot = 0; slot < itemIds.length; slot++) {
			final int id = itemIds[slot];
			if (id < 0) {
				continue;
			}
			final int amount = stackSizes == null || slot >= stackSizes.length
				? 1 : Math.max(1, stackSizes[slot]);
			ownedCounts.merge(id, amount, Integer::sum);
		}
	}

	private static boolean anyOwned(Map<Integer, Integer> counts, int[] ids) {
		if (counts == null) {
			return false;
		}
		for (int id : ids) {
			final Integer value = counts.get(id);
			if (value != null && value > 0) {
				return true;
			}
		}
		return false;
	}

	private static void append(StringBuilder out, String value) {
		if (out.length() > 0) {
			out.append(", ");
		}
		out.append(value);
	}
}
