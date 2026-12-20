/*
 * 9Lite Warriors' Guild data (not RuneLite code).
 *
 * Values come from 2009scape's AnimationRoom, AnimatedArmour, CyclopesRoom,
 * BarrelRoom, CatapultRoom, WarriorsGuild (ClaimTokenDialogue), ActivityData,
 * item_configs.json and npc_configs.json. The server has Bronze to Rune
 * defenders (8844-8850); it has no dragon defender item.
 */
package net.runelite.client.plugins.warriorsguild;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WarriorsGuildData {
	public static final int TOKEN_ITEM_ID = 8851;
	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	public static final int FIRST_DIALOGUE_INTERFACE = 241;
	public static final int LAST_DIALOGUE_INTERFACE = 248;
	public static final int DIALOGUE_FIRST_TEXT_CHILD = 4;
	public static final int DIALOGUE_LAST_TEXT_CHILD = 7;

	/** CyclopesRoom: 100 tokens to enter, 10 taken to enter, 10 crumble each minute. */
	public static final int CYCLOPES_ENTRY_TOKENS = 100;
	public static final int CYCLOPES_ENTRY_COST = 10;
	public static final int CYCLOPES_CRUMBLE_TOKENS = 10;
	public static final int CYCLOPES_CRUMBLE_TICKS = 100;

	private static final Pattern CLAIM_EARNED = Pattern.compile(
		"Of\\s+course!\\s*Here\\s+you\\s+go,\\s*you[\\u2019']ve\\s+earned\\s+(\\d+)\\s+tokens!",
		Pattern.CASE_INSENSITIVE);
	private static final Pattern CLAIM_NONE = Pattern.compile(
		"I[\\u2019']m\\s+afraid\\s+you\\s+have\\s+not\\s+earned\\s+any\\s+tokens\\s+yet\\."
			+ "\\s*Try\\s+some\\s+of\\s+the\\s+activities\\s+around\\s+the\\s+guild\\s+to\\s+earn\\s+some\\.",
		Pattern.CASE_INSENSITIVE);

	/** Known Warriors' Guild rooms and the building around them. */
	public enum Area {
		ANIMATION_ROOM("Animation room", 0, 2849, 3534, 2861, 3545),
		CYCLOPES_ROOM("Cyclopes room", 2, 2838, 3534, 2876, 3556),
		BARREL_ROOM("Barrel room", 0, 2861, 3536, 2876, 3543),
		CATAPULT_ROOM("Catapult room", 1, 2837, 3542, 2847, 3556),
		GUILD("Warriors' Guild", -1, 2837, 3534, 2876, 3556),
		AWAY("Away", -2, 0, 0, 0, 0);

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
			return plane >= 0 && this.plane >= -1 && (this.plane == -1 || this.plane == plane)
				&& x >= minX && x <= maxX && y >= minY && y <= maxY;
		}
	}

	/** Armour sets from AnimationRoom.ArmourSet, in tier order. */
	public enum ArmourSet {
		BRONZE("Bronze", "Animated Bronze Armour", 4278, 5, 10, 1155, 1117, 1075),
		IRON("Iron", "Animated Iron Armour", 4279, 10, 20, 1153, 1115, 1067),
		STEEL("Steel", "Animated Steel Armour", 4280, 15, 40, 1157, 1119, 1069),
		BLACK("Black", "Animated Black Armour", 4281, 20, 60, 1165, 1125, 1077),
		MITHRIL("Mithril", "Animated Mithril Armour", 4282, 25, 80, 1159, 1121, 1071),
		ADAMANT("Adamant", "Animated Adamant Armour", 4283, 30, 99, 1161, 1123, 1073),
		RUNE("Rune", "Animated Rune Armour", 4284, 40, 120, 1163, 1127, 1079);

		public final String tierName;
		public final String displayName;
		public final int npcId;
		public final int tokenReward;
		public final int hitpoints;
		public final int[] pieces;

		ArmourSet(String tierName, String displayName, int npcId, int tokenReward, int hitpoints,
			int helm, int platebody, int platelegs) {
			this.tierName = tierName;
			this.displayName = displayName;
			this.npcId = npcId;
			this.tokenReward = tokenReward;
			this.hitpoints = hitpoints;
			this.pieces = new int[]{helm, platebody, platelegs};
		}

		public static ArmourSet fromIndex(int index) {
			final ArmourSet[] values = values();
			return index >= 0 && index < values.length ? values[index] : null;
		}

		public static ArmourSet fromNpcId(int npcId) {
			for (ArmourSet set : values()) {
				if (set.npcId == npcId) {
					return set;
				}
			}
			return null;
		}

		public int indexOfNpcId(int npcId) {
			for (ArmourSet set : values()) {
				if (set.npcId == npcId) {
					return set.ordinal();
				}
			}
			return -1;
		}

		public int pieceCount(Map<Integer, Integer> backpack) {
			int count = 0;
			for (int piece : pieces) {
				if (count(backpack, piece) > 0) {
					count++;
				}
			}
			return count;
		}

		public boolean ready(Map<Integer, Integer> backpack) {
			return pieceCount(backpack) == pieces.length;
		}
	}

	/** Defenders from CyclopesRoom.DEFENDERS. */
	public enum Defender {
		BRONZE(8844, "Bronze defender"),
		IRON(8845, "Iron defender"),
		STEEL(8846, "Steel defender"),
		BLACK(8847, "Black defender"),
		MITHRIL(8848, "Mithril defender"),
		ADAMANT(8849, "Adamant defender"),
		RUNE(8850, "Rune defender");

		public final int itemId;
		public final String displayName;

		Defender(int itemId, String displayName) {
			this.itemId = itemId;
			this.displayName = displayName;
		}

		public static Defender fromIndex(int index) {
			final Defender[] values = values();
			return index >= 0 && index < values.length ? values[index] : null;
		}

		public static Defender fromItemId(int itemId) {
			for (Defender defender : values()) {
				if (defender.itemId == itemId) {
					return defender;
				}
			}
			return null;
		}
	}

	private WarriorsGuildData() {
	}

	/** The room area at a tile; the specific rooms win over the building. */
	public static Area areaAt(int x, int y, int plane) {
		for (Area area : Area.values()) {
			if (area != Area.AWAY && area != Area.GUILD && area.contains(x, y, plane)) {
				return area;
			}
		}
		return Area.GUILD.contains(x, y, plane) ? Area.GUILD : Area.AWAY;
	}

	/** The first complete set in the backpack, in Bronze to Rune order. */
	public static int nextWaveIndex(Map<Integer, Integer> backpack) {
		final ArmourSet[] sets = ArmourSet.values();
		for (int i = 0; i < sets.length; i++) {
			if (sets[i].ready(backpack)) {
				return i;
			}
		}
		return -1;
	}

	public static int readyMask(Map<Integer, Integer> backpack) {
		int mask = 0;
		final ArmourSet[] sets = ArmourSet.values();
		for (int i = 0; i < sets.length; i++) {
			if (sets[i].ready(backpack)) {
				mask |= 1 << i;
			}
		}
		return mask;
	}

	public static int pieceCounts(Map<Integer, Integer> backpack, int[] out) {
		final ArmourSet[] sets = ArmourSet.values();
		for (int i = 0; i < sets.length; i++) {
			final int count = sets[i].pieceCount(backpack);
			if (out != null && i < out.length) {
				out[i] = count;
			}
		}
		return sets.length;
	}

	/** Defender bits owned across the backpack, bank and worn equipment. */
	public static int ownedDefenderMask(Map<Integer, Integer> backpack, Map<Integer, Integer> bank,
		Map<Integer, Integer> equipment) {
		int mask = 0;
		final Defender[] defenders = Defender.values();
		for (int i = 0; i < defenders.length; i++) {
			final int id = defenders[i].itemId;
			if (count(backpack, id) > 0 || count(bank, id) > 0 || count(equipment, id) > 0) {
				mask |= 1 << i;
			}
		}
		return mask;
	}

	/** Highest defender in the backpack or shield hand; the bank does not count. */
	public static int carriedDefenderIndex(Map<Integer, Integer> backpack, Map<Integer, Integer> equipment) {
		final Defender[] defenders = Defender.values();
		for (int i = defenders.length - 1; i >= 0; i--) {
			final int id = defenders[i].itemId;
			if (count(backpack, id) > 0 || count(equipment, id) > 0) {
				return i;
			}
		}
		return -1;
	}

	/** Mirrors CyclopesRoom.getDefenderIndex and its drop increment. */
	public static int nextDefenderIndex(int highestCarried) {
		final int last = Defender.values().length - 1;
		if (highestCarried < 0) {
			return 0;
		}
		return highestCarried >= last ? last : highestCarried + 1;
	}

	/** Parses the token claim dialogue lines; null when the text is not a claim line. */
	public static Integer parseClaimTokens(String raw) {
		if (raw == null) {
			return null;
		}
		final String text = stripTags(raw).replace('\u00A0', ' ').trim();
		if (text.isEmpty()) {
			return null;
		}
		final Matcher earned = CLAIM_EARNED.matcher(text);
		if (earned.find()) {
			try {
				return Integer.parseInt(earned.group(1));
			} catch (NumberFormatException ex) {
				return null;
			}
		}
		if (CLAIM_NONE.matcher(text).find()) {
			return 0;
		}
		return null;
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

	public static String stripTags(String text) {
		String out = text;
		while (true) {
			final int open = out.indexOf('<');
			if (open < 0) {
				break;
			}
			final int close = out.indexOf('>', open);
			if (close < 0) {
				break;
			}
			out = out.substring(0, open) + out.substring(close + 1);
		}
		return out;
	}
}
