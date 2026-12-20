/*
 * 9Lite Kalphite Queen data (not RuneLite code).
 *
 * The NPC ids, forms, transform animation and graphic, lair bounds, spawn
 * tile, respawn delay, kill message and Dragon chainbody item ids come from
 * 2009scape's KalphiteQueenNPC, KalphiteQueenArea, BossKillCounter.kt,
 * npc_configs.json, npc_spawns.json, drop_tables.json and item_configs.json.
 */
package net.runelite.client.plugins.kalphitequeen;

import java.util.LinkedHashMap;
import java.util.Map;

public final class KalphiteQueenData {
	public static final int FIRST_FORM_NPC_ID = 1158;
	public static final int SECOND_FORM_NPC_ID = 1160;
	public static final int TRANSFORM_ANIMATION = 6270;
	public static final int TRANSFORM_GRAPHIC = 1055;

	/** KalphiteQueenArea borders x 3456..3519, y 9472..9535 on plane 0. */
	public static final int REGION_ID = 13972;
	public static final int REGION_MIN_X = 3456;
	public static final int REGION_MIN_Y = 9472;
	public static final int REGION_MAX_X = 3519;
	public static final int REGION_MAX_Y = 9535;

	/** npc_spawns.json entry {3484,9491,0,1,2}- for Kalphite Queen 1158. */
	public static final int SPAWN_X = 3484;
	public static final int SPAWN_Y = 9491;

	/** npc_configs.json respawn_delay for 1160, also the Boss Timers entry. */
	public static final int RESPAWN_TICKS = 45;
	public static final long TICK_MS = 600L;
	public static final long RESPAWN_MS = RESPAWN_TICKS * TICK_MS;
	public static final long DEATH_ANIMATION_MS = 1500L;
	public static final int MAX_LIFEPOINTS = 255;

	public static final int DRAGON_CHAINBODY_ITEM_ID = 3140;
	public static final int DRAGON_CHAINBODY_NOTED_ID = 3141;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	public static final String KILL_MESSAGE_PREFIX = "Your Kalphite Queen killcount is now:";

	public enum Phase {
		ONE(FIRST_FORM_NPC_ID, "Phase one", "Magic and Ranged", "Melee",
			"Protected from Magic and Ranged. Use Melee."),
		TWO(SECOND_FORM_NPC_ID, "Phase two", "Melee", "Magic or Ranged",
			"Protected from Melee. Use Magic or Ranged.");

		public final int npcId;
		public final String displayName;
		public final String protectedFrom;
		public final String weakTo;
		public final String hint;

		Phase(int npcId, String displayName, String protectedFrom, String weakTo, String hint) {
			this.npcId = npcId;
			this.displayName = displayName;
			this.protectedFrom = protectedFrom;
			this.weakTo = weakTo;
			this.hint = hint;
		}

		public static Phase forNpcId(int npcId) {
			for (Phase phase : values()) {
				if (phase.npcId == npcId) {
					return phase;
				}
			}
			return null;
		}
	}

	/** Dragon chainbody ownership from the backpack, bank and equipment. */
	public static final class DragonChainGear {
		public final boolean chainbody;

		DragonChainGear(boolean chainbody) {
			this.chainbody = chainbody;
		}

		public String statusText() {
			return chainbody ? "Owned" : "None";
		}
	}

	private KalphiteQueenData() {
	}

	public static boolean isInLair(int x, int y) {
		return x >= REGION_MIN_X && x <= REGION_MAX_X
			&& y >= REGION_MIN_Y && y <= REGION_MAX_Y;
	}

	public static boolean isSpawnTile(int x, int y) {
		return x == SPAWN_X && y == SPAWN_Y;
	}

	/**
	 * Parses "Your Kalphite Queen killcount is now: <col=ff0000>5</col>." and
	 * the plain form. Returns null for null, empty, malformed or other bosses'
	 * messages.
	 */
	public static Integer parseKillMessage(String message) {
		if (message == null || message.isEmpty()) {
			return null;
		}
		final String trimmed = message.trim();
		if (!trimmed.startsWith(KILL_MESSAGE_PREFIX)) {
			return null;
		}
		String rest = trimmed.substring(KILL_MESSAGE_PREFIX.length()).trim();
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
			return Integer.parseInt(rest);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/** Builds the Dragon chainbody state from owned item counts. */
	public static DragonChainGear gearFor(Map<Integer, Integer> ownedCounts) {
		return new DragonChainGear(owned(ownedCounts, DRAGON_CHAINBODY_ITEM_ID) > 0
			|| owned(ownedCounts, DRAGON_CHAINBODY_NOTED_ID) > 0);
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

	private static int owned(Map<Integer, Integer> counts, int itemId) {
		if (counts == null) {
			return 0;
		}
		final Integer value = counts.get(itemId);
		return value == null ? 0 : value;
	}
}
