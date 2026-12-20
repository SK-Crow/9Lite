/*
 * 9Lite Mage Training Arena data (not RuneLite code).
 *
 * The room overlays, reward shop, Progress Hat dialogue, reward costs and
 * item ids come from 2009scape's MTAType, MTAZone, TelekineticZone,
 * AlchemistZone, EnchantingZone, GraveyardZone, MTAShop, ProgressHatDialogue,
 * EnchantSpell.kt, ActivityData, item_configs.json and npc_configs.json.
 */
package net.runelite.client.plugins.magetraining;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MageTrainingData {
	public static final int ROOM_COUNT = 4;

	public static final int SHOP_INTERFACE_ID = 197;
	public static final int SHOP_TELEKINETIC_CHILD = 8;
	public static final int SHOP_ENCHANTMENT_CHILD = 9;
	public static final int SHOP_ALCHEMIST_CHILD = 10;
	public static final int SHOP_GRAVEYARD_CHILD = 11;

	public static final int TELEKINETIC_INTERFACE_ID = 198;
	public static final int TELEKINETIC_POINTS_CHILD = 4;
	public static final int TELEKINETIC_SOLVED_CHILD = 7;
	public static final int ALCHEMISTS_INTERFACE_ID = 194;
	public static final int ALCHEMISTS_POINTS_CHILD = 3;
	public static final int ENCHANTERS_INTERFACE_ID = 195;
	public static final int ENCHANTERS_POINTS_CHILD = 9;
	public static final int GRAVEYARD_INTERFACE_ID = 196;
	public static final int GRAVEYARD_POINTS_CHILD = 12;

	public static final int FIRST_DIALOGUE_INTERFACE = 241;
	public static final int LAST_DIALOGUE_INTERFACE = 248;
	public static final int DIALOGUE_FIRST_TEXT_CHILD = 4;
	public static final int DIALOGUE_LAST_TEXT_CHILD = 7;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	public static final int[] INFINITY_HAT_IDS = {6918, 6919};
	public static final int[] INFINITY_TOP_IDS = {6916, 6917, 10605};
	public static final int[] INFINITY_BOTTOMS_IDS = {6924, 6925};
	public static final int[] INFINITY_GLOVES_IDS = {6922, 6923};
	public static final int[] INFINITY_BOOTS_IDS = {6920, 6921};
	public static final int[] MASTER_WAND_IDS = {6914, 6915};
	public static final int[] MAGES_BOOK_IDS = {6889, 6890};

	private static final Pattern HAT_TOTALS = Pattern.compile(
		"You have:\\s*(\\d+)\\s*Telekinetic,\\s*(\\d+)\\s*Alchemist,"
			+ "\\s*(\\d+)\\s*Enchantment,\\s*and\\s*(\\d+)\\s*Graveyard Pizazz Points\\.",
		Pattern.CASE_INSENSITIVE);

	/** The four rooms in MTAType ordinal order (the order of pizazzPoints). */
	public enum Room {
		TELEKINETIC(0, "Telekinetic Theatre", "Telekinetic", TELEKINETIC_INTERFACE_ID,
			TELEKINETIC_POINTS_CHILD, 0, -1, -1, -1, -1),
		ALCHEMISTS(1, "Alchemists' Playground", "Alchemist", ALCHEMISTS_INTERFACE_ID,
			ALCHEMISTS_POINTS_CHILD, 2, 3341, 9618, 3393, 9654),
		ENCHANTERS(2, "Enchantment Chamber", "Enchantment", ENCHANTERS_INTERFACE_ID,
			ENCHANTERS_POINTS_CHILD, 0, 3335, 9612, 3389, 9663),
		GRAVEYARD(3, "Creature Graveyard", "Graveyard", GRAVEYARD_INTERFACE_ID,
			GRAVEYARD_POINTS_CHILD, 1, 3333, 9610, 3390, 9663);

		public final int index;
		public final String displayName;
		public final String shortName;
		public final int overlayInterfaceId;
		public final int pointChild;
		public final int plane;
		public final int minX;
		public final int minY;
		public final int maxX;
		public final int maxY;

		Room(int index, String displayName, String shortName, int overlayInterfaceId,
			int pointChild, int plane, int minX, int minY, int maxX, int maxY) {
			this.index = index;
			this.displayName = displayName;
			this.shortName = shortName;
			this.overlayInterfaceId = overlayInterfaceId;
			this.pointChild = pointChild;
			this.plane = plane;
			this.minX = minX;
			this.minY = minY;
			this.maxX = maxX;
			this.maxY = maxY;
		}

		public boolean hasBounds() {
			return minX >= 0;
		}

		/** The Telekinetic room is a dynamic region, so it has no fixed bounds. */
		public boolean contains(int x, int y, int plane) {
			return hasBounds() && this.plane == plane
				&& x >= minX && x <= maxX && y >= minY && y <= maxY;
		}

		public static Room fromIndex(int index) {
			for (Room room : values()) {
				if (room.index == index) {
					return room;
				}
			}
			return null;
		}

		public static Room fromOverlayInterface(int interfaceId) {
			for (Room room : values()) {
				if (room.overlayInterfaceId == interfaceId) {
					return room;
				}
			}
			return null;
		}
	}

	/** Target rewards from MTAShop, with costs in room order: Tele, Alch, Ench, Grave. */
	public enum Reward {
		INFINITY_HAT("Infinity hat", INFINITY_HAT_IDS, 350, 400, 3000, 350),
		INFINITY_TOP("Infinity top", INFINITY_TOP_IDS, 400, 450, 4000, 400),
		INFINITY_BOTTOMS("Infinity bottoms", INFINITY_BOTTOMS_IDS, 450, 500, 5000, 450),
		INFINITY_GLOVES("Infinity gloves", INFINITY_GLOVES_IDS, 175, 225, 1500, 175),
		INFINITY_BOOTS("Infinity boots", INFINITY_BOOTS_IDS, 120, 120, 1200, 120),
		MASTER_WAND("Master wand", MASTER_WAND_IDS, 240, 240, 2400, 240),
		MAGES_BOOK("Mage's book", MAGES_BOOK_IDS, 500, 550, 6000, 500);

		public final String displayName;
		public final int[] itemIds;
		public final int[] cost;

		Reward(String displayName, int[] itemIds, int telekinetic, int alchemist,
			int enchantment, int graveyard) {
			this.displayName = displayName;
			this.itemIds = itemIds;
			this.cost = new int[]{telekinetic, alchemist, enchantment, graveyard};
		}

		public int totalCost() {
			int total = 0;
			for (int value : cost) {
				total += value;
			}
			return total;
		}

		public int missing(int[] points) {
			int missing = 0;
			for (int i = 0; i < ROOM_COUNT; i++) {
				missing += Math.max(0, cost[i] - pointAt(points, i));
			}
			return missing;
		}

		public boolean ready(int[] points) {
			for (int i = 0; i < ROOM_COUNT; i++) {
				if (pointAt(points, i) < cost[i]) {
					return false;
				}
			}
			return true;
		}

		public int need(int roomIndex, int[] points) {
			if (roomIndex < 0 || roomIndex >= ROOM_COUNT) {
				return 0;
			}
			return Math.max(0, cost[roomIndex] - pointAt(points, roomIndex));
		}

		/** Average completion over the four room currencies, 0 to 100. */
		public int percent(int[] points) {
			if (ready(points)) {
				return 100;
			}
			double sum = 0.0;
			for (int i = 0; i < ROOM_COUNT; i++) {
				sum += Math.min(1.0, (double) pointAt(points, i) / (double) cost[i]);
			}
			final int percent = (int) Math.round(sum * 100.0 / ROOM_COUNT);
			return Math.max(0, Math.min(100, percent));
		}
	}

	/** Owned Infinity robes, master wand and Mage's book. */
	public static final class RewardsGear {
		public final boolean hat;
		public final boolean top;
		public final boolean bottoms;
		public final boolean gloves;
		public final boolean boots;
		public final boolean masterWand;
		public final boolean mageBook;

		RewardsGear(boolean hat, boolean top, boolean bottoms, boolean gloves, boolean boots,
			boolean masterWand, boolean mageBook) {
			this.hat = hat;
			this.top = top;
			this.bottoms = bottoms;
			this.gloves = gloves;
			this.boots = boots;
			this.masterWand = masterWand;
			this.mageBook = mageBook;
		}

		public int infinityCount() {
			int count = 0;
			if (hat) {
				count++;
			}
			if (top) {
				count++;
			}
			if (bottoms) {
				count++;
			}
			if (gloves) {
				count++;
			}
			if (boots) {
				count++;
			}
			return count;
		}

		public boolean hasInfinitySet() {
			return infinityCount() == 5;
		}

		public int targetCount() {
			return infinityCount() + (masterWand ? 1 : 0) + (mageBook ? 1 : 0);
		}

		public boolean owns(Reward reward) {
			if (reward == null) {
				return false;
			}
			switch (reward) {
				case INFINITY_HAT:
					return hat;
				case INFINITY_TOP:
					return top;
				case INFINITY_BOTTOMS:
					return bottoms;
				case INFINITY_GLOVES:
					return gloves;
				case INFINITY_BOOTS:
					return boots;
				case MASTER_WAND:
					return masterWand;
				case MAGES_BOOK:
					return mageBook;
				default:
					return false;
			}
		}
	}

	private MageTrainingData() {
	}

	/** Reads a points string such as "250" or "<col=00FF00>0"; null when malformed. */
	public static Integer parsePoints(String raw) {
		if (raw == null) {
			return null;
		}
		final String text = stripTags(raw).trim();
		if (text.isEmpty()) {
			return null;
		}
		for (int i = 0; i < text.length(); i++) {
			if (!Character.isDigit(text.charAt(i))) {
				return null;
			}
		}
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/** Parses the Progress Hat totals line into Tele, Alch, Ench, Grave; null if absent. */
	public static int[] parseHatTotals(String raw) {
		if (raw == null) {
			return null;
		}
		final String text = stripTags(raw);
		final Matcher matcher = HAT_TOTALS.matcher(text);
		if (!matcher.find()) {
			return null;
		}
		final int[] result = new int[ROOM_COUNT];
		try {
			for (int i = 0; i < ROOM_COUNT; i++) {
				result[i] = Integer.parseInt(matcher.group(i + 1));
			}
		} catch (NumberFormatException ex) {
			return null;
		}
		return result;
	}

	/** Returns the unowned target reward that is closest to affordable. */
	public static Reward nextReward(Map<Integer, Integer> ownedCounts, int[] points) {
		final RewardsGear gear = gearFor(ownedCounts);
		Reward best = null;
		int bestMissing = Integer.MAX_VALUE;
		int bestTotal = Integer.MAX_VALUE;
		for (Reward reward : Reward.values()) {
			if (gear.owns(reward)) {
				continue;
			}
			final int missing = reward.missing(points);
			final int total = reward.totalCost();
			if (missing < bestMissing || (missing == bestMissing && total < bestTotal)) {
				best = reward;
				bestMissing = missing;
				bestTotal = total;
			}
		}
		return best;
	}

	/** Builds the reward gear state from owned item counts. */
	public static RewardsGear gearFor(Map<Integer, Integer> ownedCounts) {
		return new RewardsGear(
			ownedAny(ownedCounts, INFINITY_HAT_IDS) > 0,
			ownedAny(ownedCounts, INFINITY_TOP_IDS) > 0,
			ownedAny(ownedCounts, INFINITY_BOTTOMS_IDS) > 0,
			ownedAny(ownedCounts, INFINITY_GLOVES_IDS) > 0,
			ownedAny(ownedCounts, INFINITY_BOOTS_IDS) > 0,
			ownedAny(ownedCounts, MASTER_WAND_IDS) > 0,
			ownedAny(ownedCounts, MAGES_BOOK_IDS) > 0);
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

	public static String formatPoints(int value) {
		return value < 0 ? "-" : String.format(Locale.US, "%,d", value);
	}

	private static int pointAt(int[] points, int index) {
		return points != null && index >= 0 && index < points.length && points[index] > 0
			? points[index] : 0;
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

	private static int ownedAny(Map<Integer, Integer> counts, int[] itemIds) {
		if (counts == null) {
			return 0;
		}
		int total = 0;
		for (int itemId : itemIds) {
			final Integer value = counts.get(itemId);
			if (value != null && value > 0) {
				total += value;
			}
		}
		return total;
	}
}
