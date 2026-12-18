/*
 * 9Lite God Wars Dungeon data (not RuneLite code).
 *
 * The faction order, boss ids, protection items and chamber bounds come from
 * 2009scape's GodwarsMapzone and GodwarsBossNPC. The client reads the four
 * kill counts from the server's own overlay interface (597/601/598/599).
 */
package net.runelite.client.plugins.godwars;

public final class GodWarsData {
	public static final int REGION_MIN_X = 2816;
	public static final int REGION_MIN_Y = 5248;
	public static final int REGION_MAX_X = 2943;
	public static final int REGION_MAX_Y = 5375;

	public static final int[] OVERLAY_IDS = {597, 601, 598, 599};
	public static final int MAX_KILL_COUNT = 4000;
	public static final long ALTAR_COOLDOWN_MS = 600_000L;

	public enum Faction {
		ARMADYL("Armadyl", "Kree'arra", 6222, 2824, 5296, 2842, 5308,
			87, 11694, 11718, 11720, 11722, 12670, 12671, 14671),
		BANDOS("Bandos", "General Graardor", 6260, 2864, 5351, 2876, 5369,
			11061, 11696, 11724, 11726, 11728),
		SARADOMIN("Saradomin", "Commander Zilyana", 6247, 2889, 5258, 2907, 5276,
			1718, 2412, 2415, 2661, 2663, 2665, 2667, 3479, 3675, 3489, 3840,
			4682, 6762, 8055, 10384, 10386, 10388, 10390, 10440, 10446, 10452,
			10458, 10464, 10470, 11181, 11698, 11730),
		ZAMORAK("Zamorak", "K'ril Tsutsaroth", 6203, 2918, 5318, 2936, 5331,
			11716, 11700, 2414, 2417, 2653, 2655, 2657, 2659, 3478, 3674, 3841,
			3842, 3852, 4683, 6764, 8056, 10368, 10370, 10372, 10374, 10444,
			10450, 10456, 10460, 10468, 10474, 10776, 10786, 10790);

		public final String displayName;
		public final String bossName;
		public final int bossId;
		public final int minX;
		public final int minY;
		public final int maxX;
		public final int maxY;
		private final int[] protectionItems;

		Faction(String displayName, String bossName, int bossId,
			int minX, int minY, int maxX, int maxY, int... protectionItems) {
			this.displayName = displayName;
			this.bossName = bossName;
			this.bossId = bossId;
			this.minX = minX;
			this.minY = minY;
			this.maxX = maxX;
			this.maxY = maxY;
			this.protectionItems = protectionItems;
		}

		public boolean protects(int itemId) {
			for (int id : protectionItems) {
				if (id == itemId) {
					return true;
				}
			}
			return false;
		}

		public boolean inChamber(int x, int y) {
			return x >= minX && x <= maxX && y >= minY && y <= maxY;
		}
	}

	private GodWarsData() {
	}

	public static boolean isInGwd(int x, int y) {
		return x >= REGION_MIN_X && x <= REGION_MAX_X && y >= REGION_MIN_Y && y <= REGION_MAX_Y;
	}

	public static Faction chamberAt(int x, int y) {
		for (Faction faction : Faction.values()) {
			if (faction.inChamber(x, y)) {
				return faction;
			}
		}
		return null;
	}

	public static Faction factionForBossId(int npcId) {
		for (Faction faction : Faction.values()) {
			if (faction.bossId == npcId) {
				return faction;
			}
		}
		return null;
	}

	public static int overlayChildBase(int interfaceId) {
		return interfaceId == 601 || interfaceId == 599 ? 6 : 7;
	}

	/** Parses one kill count cell; "Max" is the server's 4000 cap. */
	public static int parseKillCount(String text) {
		if (text == null) {
			return -1;
		}
		String value = stripTags(text).trim();
		if (value.isEmpty()) {
			return -1;
		}
		if (value.equalsIgnoreCase("Max")) {
			return MAX_KILL_COUNT;
		}
		try {
			final int parsed = Integer.parseInt(value);
			if (parsed < 0) {
				return -1;
			}
			return Math.min(parsed, MAX_KILL_COUNT);
		} catch (NumberFormatException ex) {
			return -1;
		}
	}

	/** Parses the four faction cells, or null when any cell is missing or bad. */
	public static int[] parseKillCounts(String[] texts) {
		if (texts == null || texts.length < Faction.values().length) {
			return null;
		}
		final int[] counts = new int[Faction.values().length];
		for (int i = 0; i < counts.length; i++) {
			counts[i] = parseKillCount(texts[i]);
			if (counts[i] < 0) {
				return null;
			}
		}
		return counts;
	}

	/** Counts worn protection items for each faction, in enum order. */
	public static int[] protectionCounts(int[] wornItems) {
		final int[] counts = new int[Faction.values().length];
		if (wornItems == null) {
			return counts;
		}
		for (int itemId : wornItems) {
			if (itemId < 0) {
				continue;
			}
			for (Faction faction : Faction.values()) {
				if (faction.protects(itemId)) {
					counts[faction.ordinal()]++;
				}
			}
		}
		return counts;
	}

	public static String protectionSummary(int[] counts) {
		if (counts == null || counts.length < Faction.values().length) {
			return "None";
		}
		final StringBuilder out = new StringBuilder();
		for (Faction faction : Faction.values()) {
			final int count = counts[faction.ordinal()];
			if (count <= 0) {
				continue;
			}
			if (out.length() > 0) {
				out.append(", ");
			}
			out.append(faction.displayName).append(' ').append(count);
		}
		return out.length() == 0 ? "None" : out.toString();
	}

	public static String killCountSummary(int[] counts) {
		if (counts == null || counts.length < Faction.values().length) {
			return "Waiting";
		}
		final StringBuilder out = new StringBuilder();
		for (Faction faction : Faction.values()) {
			final int count = counts[faction.ordinal()];
			if (count < 0) {
				return "Waiting";
			}
			if (out.length() > 0) {
				out.append(", ");
			}
			out.append(faction.displayName).append(' ')
				.append(count >= MAX_KILL_COUNT ? "Max" : Integer.toString(count));
		}
		return out.toString();
	}

	public static String formatTime(long millis) {
		if (millis <= 0L) {
			return "0:00";
		}
		final long totalSeconds = (millis + 999L) / 1000L;
		return (totalSeconds / 60L) + ":" + (totalSeconds % 60L < 10L ? "0" : "")
			+ (totalSeconds % 60L);
	}

	private static String stripTags(String text) {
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
