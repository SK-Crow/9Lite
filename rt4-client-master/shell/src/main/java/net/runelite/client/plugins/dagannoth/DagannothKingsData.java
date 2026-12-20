/*
 * 9Lite Dagannoth Kings data (not RuneLite code).
 *
 * The NPC ids, combat styles, immunities, hit caps, spawn tiles, respawn
 * delay, lair region and ring and axe item ids come from 2009scape's
 * DagannothKingNPC, WaterBirthDungeonZone, npc_configs.json, npc_spawns.json,
 * drop_tables.json and item_configs.json.
 */
package net.runelite.client.plugins.dagannoth;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DagannothKingsData {
	/** WaterBirthDungeonZone registers region 11589 for the kings' chamber. */
	public static final int REGION_ID = 11589;
	public static final int REGION_MIN_X = (REGION_ID >> 8) << 6;
	public static final int REGION_MIN_Y = (REGION_ID & 0xFF) << 6;
	public static final int REGION_MAX_X = REGION_MIN_X + 63;
	public static final int REGION_MAX_Y = REGION_MIN_Y + 63;

	/** npc_configs.json respawn_delay for 2881, 2882 and 2883. */
	public static final int RESPAWN_TICKS = 60;
	public static final long TICK_MS = 600L;
	public static final long RESPAWN_MS = RESPAWN_TICKS * TICK_MS;
	public static final long DEATH_ANIMATION_MS = 1500L;
	public static final int MAX_LIFEPOINTS = 255;

	private static final int[] BERSERKER_RING_IDS = {6737, 6738};
	private static final int[] ARCHERS_RING_IDS = {6733, 6734};
	private static final int[] SEERS_RING_IDS = {6731, 6732};
	private static final int[] WARRIOR_RING_IDS = {6735, 6736};
	private static final int[] DRAGON_AXE_IDS = {6739, 6740};

	public static final int BERSERKER_RING_ITEM_ID = 6737;
	public static final int ARCHERS_RING_ITEM_ID = 6733;
	public static final int SEERS_RING_ITEM_ID = 6731;
	public static final int WARRIOR_RING_ITEM_ID = 6735;
	public static final int DRAGON_AXE_ITEM_ID = 6739;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	public static final String KILL_MESSAGE_PREFIX = " killcount is now:";

	public enum King {
		SUPREME(2881, "Dagannoth Supreme", "Supreme", "Ranged", "Melee", "Magic", 30,
			2907, 4440, "West"),
		PRIME(2882, "Dagannoth Prime", "Prime", "Magic", "Ranged", "Melee", 61,
			2910, 4457, "North"),
		REX(2883, "Dagannoth Rex", "Rex", "Melee", "Magic", "Ranged", 28,
			2923, 4443, "East");

		public final int npcId;
		public final String displayName;
		public final String shortName;
		public final String attackStyle;
		public final String weakStyle;
		public final String immuneStyle;
		public final int maxHit;
		public final int spawnX;
		public final int spawnY;
		public final String roomPosition;

		King(int npcId, String displayName, String shortName, String attackStyle,
			String weakStyle, String immuneStyle, int maxHit,
			int spawnX, int spawnY, String roomPosition) {
			this.npcId = npcId;
			this.displayName = displayName;
			this.shortName = shortName;
			this.attackStyle = attackStyle;
			this.weakStyle = weakStyle;
			this.immuneStyle = immuneStyle;
			this.maxHit = maxHit;
			this.spawnX = spawnX;
			this.spawnY = spawnY;
			this.roomPosition = roomPosition;
		}

		public String styleText() {
			return attackStyle + ", weak to " + weakStyle;
		}

		public String immuneText() {
			return immuneStyle;
		}

		public String spawnText() {
			return roomPosition + " (" + spawnX + ", " + spawnY + ")";
		}

		public static King forNpcId(int npcId) {
			for (King king : values()) {
				if (king.npcId == npcId) {
					return king;
				}
			}
			return null;
		}
	}

	/** A parsed kill-count line: which king died and the new count. */
	public static final class KillMessage {
		public final King king;
		public final int count;

		KillMessage(King king, int count) {
			this.king = king;
			this.count = count;
		}
	}

	/** One ring or Dragon axe ownership state across backpack, bank and equipment. */
	public static final class RingGear {
		public final boolean berserker;
		public final boolean archers;
		public final boolean seers;
		public final boolean warrior;
		public final boolean dragonAxe;

		RingGear(boolean berserker, boolean archers, boolean seers, boolean warrior,
			boolean dragonAxe) {
			this.berserker = berserker;
			this.archers = archers;
			this.seers = seers;
			this.warrior = warrior;
			this.dragonAxe = dragonAxe;
		}

		/** 0 to 4: how many different rings are owned. */
		public int ringCount() {
			int count = 0;
			if (berserker) {
				count++;
			}
			if (archers) {
				count++;
			}
			if (seers) {
				count++;
			}
			if (warrior) {
				count++;
			}
			return count;
		}

		public String ownedRingsText() {
			final StringBuilder out = new StringBuilder();
			if (berserker) {
				append(out, "Berserker");
			}
			if (archers) {
				append(out, "Archers");
			}
			if (seers) {
				append(out, "Seers");
			}
			if (warrior) {
				append(out, "Warrior");
			}
			return out.length() == 0 ? "None" : out.toString();
		}

		public String missingRingsText() {
			final StringBuilder out = new StringBuilder();
			if (!berserker) {
				append(out, "Berserker");
			}
			if (!archers) {
				append(out, "Archers");
			}
			if (!seers) {
				append(out, "Seers");
			}
			if (!warrior) {
				append(out, "Warrior");
			}
			return out.length() == 0 ? "Complete" : out.toString();
		}
	}

	private DagannothKingsData() {
	}

	public static boolean isInLair(int x, int y) {
		return x >= REGION_MIN_X && x <= REGION_MAX_X
			&& y >= REGION_MIN_Y && y <= REGION_MAX_Y;
	}

	public static boolean isSpawnTile(int x, int y) {
		for (King king : King.values()) {
			if (king.spawnX == x && king.spawnY == y) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Parses "Your Dagannoth Supreme killcount is now: <col=ff0000>4</col>."
	 * and the plain form. Returns null for null, empty, malformed or other
	 * bosses' messages.
	 */
	public static KillMessage parseKillMessage(String message) {
		if (message == null || message.isEmpty()) {
			return null;
		}
		final String trimmed = message.trim();
		for (King king : King.values()) {
			final String prefix = "Your " + king.displayName + KILL_MESSAGE_PREFIX;
			if (!trimmed.startsWith(prefix)) {
				continue;
			}
			String rest = trimmed.substring(prefix.length()).trim();
			rest = rest.replaceAll("<[^>]*>", "").trim();
			if (rest.endsWith(".")) {
				rest = rest.substring(0, rest.length() - 1).trim();
			}
			if (rest.isEmpty()) {
				return null;
			}
			for (int i = 0; i < rest.length(); i++) {
				if (!Character.isDigit(rest.charAt(i))) {
					return null;
				}
			}
			try {
				return new KillMessage(king, Integer.parseInt(rest));
			} catch (NumberFormatException ex) {
				return null;
			}
		}
		return null;
	}

	/** Builds the ring and Dragon axe state from owned item counts. */
	public static RingGear gearFor(Map<Integer, Integer> ownedCounts) {
		return new RingGear(
			anyOwned(ownedCounts, BERSERKER_RING_IDS),
			anyOwned(ownedCounts, ARCHERS_RING_IDS),
			anyOwned(ownedCounts, SEERS_RING_IDS),
			anyOwned(ownedCounts, WARRIOR_RING_IDS),
			anyOwned(ownedCounts, DRAGON_AXE_IDS));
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

	public static String formatTime(long millis) {
		if (millis <= 0L) {
			return "0:00";
		}
		final long totalSeconds = (millis + 999L) / 1000L;
		return (totalSeconds / 60L) + ":" + (totalSeconds % 60L < 10L ? "0" : "")
			+ (totalSeconds % 60L);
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
