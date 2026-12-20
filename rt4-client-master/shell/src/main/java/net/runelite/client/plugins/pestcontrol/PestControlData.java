/*
 * 9Lite Pest Control data (not RuneLite code).
 *
 * The interface, NPC ids, portal offsets, messages, timer and Void Knight
 * item ids come from 2009scape's PestControlSession, PestControlActivityPlugin,
 * PCPortalNPC, PCSpinnerNPC, PCSquireNPC, Point of the shield drop messages,
 * item_configs.json and npc_configs.json.
 */
package net.runelite.client.plugins.pestcontrol;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PestControlData {
	public static final int INTERFACE_ID = 408;
	public static final int LANDER_INTERFACE_ID = 407;
	public static final int TIMER_CHILD = 0;
	public static final int SQUIRE_HEALTH_CHILD = 1;
	public static final int ZEAL_CHILD = 11;
	public static final int PORTAL_HEALTH_FIRST_CHILD = 13;
	public static final int PORTAL_COUNT = 4;

	public static final int PORTALS_DEAD_VARP = 719;
	public static final int PORTALS_DEAD_SHIFT = 28;
	public static final int PORTALS_DEAD_MASK = 0xF;

	public static final int[] SHIELD_DROP_TICKS = {50, 100, 150, 200};
	public static final int GAME_TICKS = 2000;
	public static final long TICK_MS = 600L;
	public static final long GAME_MS = GAME_TICKS * TICK_MS;
	public static final int LANDER_WAIT_TICKS = 500;
	public static final int MIN_TEAM_SIZE = 5;
	public static final int MAX_TEAM_SIZE = 25;
	public static final int NOVICE_PORTAL_HEALTH = 200;
	public static final int OTHER_PORTAL_HEALTH = 250;

	public static final int[] SPINNER_NPC_IDS = {3747, 3748, 3749, 3750, 3751};
	public static final int SQUIRE_NPC_ID = 3782;
	public static final int SQUIRE_NPC_ID_ALTERNATE = 3785;
	public static final int VOID_KNIGHT_NPC_ID = 3781;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;
	public static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;

	public static final int[] VOID_TOP_IDS = {8839, 10611};
	public static final int[] VOID_ROBE_IDS = {8840};
	public static final int[] VOID_GLOVES_IDS = {8842};
	public static final int[] VOID_HELM_IDS = {11663, 11664, 11665, 11674, 11675, 11676};
	public static final int[] VOID_MACE_IDS = {8841};

	private static final Pattern TIMER_PATTERN =
		Pattern.compile("^(\\d{1,2})\\s*min$", Pattern.CASE_INSENSITIVE);

	public enum Portal {
		PURPLE(0, "Purple", "west", 4, 31, "The purple, western portal shield has dropped!"),
		BLUE(1, "Blue", "east", 56, 28, "The blue, eastern portal shield has dropped!"),
		YELLOW(2, "Yellow", "south-east", 45, 10, "The yellow, south-eastern portal shield has dropped!"),
		RED(3, "Red", "south-west", 21, 9, "The red, south-western portal shield has dropped!");

		public final int index;
		public final String color;
		public final String direction;
		public final int localX;
		public final int localY;
		public final String shieldMessage;

		Portal(int index, String color, String direction, int localX, int localY, String shieldMessage) {
			this.index = index;
			this.color = color;
			this.direction = direction;
			this.localX = localX;
			this.localY = localY;
			this.shieldMessage = shieldMessage;
		}

		public String displayName() {
			return color + " (" + direction + ")";
		}
	}

	/** Void Knight armour ownership from the backpack, bank and equipment. */
	public static final class VoidGear {
		public final boolean top;
		public final boolean robe;
		public final boolean gloves;
		public final boolean helm;
		public final boolean mace;

		VoidGear(boolean top, boolean robe, boolean gloves, boolean helm, boolean mace) {
			this.top = top;
			this.robe = robe;
			this.gloves = gloves;
			this.helm = helm;
			this.mace = mace;
		}

		public int armourCount() {
			int count = 0;
			if (top) {
				count++;
			}
			if (robe) {
				count++;
			}
			if (gloves) {
				count++;
			}
			if (helm) {
				count++;
			}
			return count;
		}

		public boolean hasArmourSet() {
			return armourCount() == 4;
		}
	}

	private PestControlData() {
	}

	/** Maps every Pest Control portal NPC id (shielded or attackable) to its portal index, or -1. */
	public static int portalIndexForNpcId(int npcId) {
		if (npcId >= 7551 && npcId <= 7558) {
			return (npcId - 7551) % 4;
		}
		if (npcId >= 6150 && npcId <= 6157) {
			return (npcId - 6150) % 4;
		}
		if (npcId >= 6142 && npcId <= 6149) {
			return (npcId - 6142) % 4;
		}
		return -1;
	}

	public static boolean isSpinnerNpcId(int npcId) {
		for (int id : SPINNER_NPC_IDS) {
			if (id == npcId) {
				return true;
			}
		}
		return false;
	}

	/** Reads a portal health string such as "<col=00FF00>250" or "0"; null when malformed. */
	public static Integer parseHealth(String raw) {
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

	/** Reads the server timer text such as "20 min" into whole minutes, or null. */
	public static Integer parseTimer(String raw) {
		if (raw == null) {
			return null;
		}
		final String text = stripTags(raw).trim();
		final Matcher matcher = TIMER_PATTERN.matcher(text);
		if (!matcher.matches()) {
			return null;
		}
		try {
			return Integer.parseInt(matcher.group(1));
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/** Reads the four portal health children into an int[4], with -1 for missing or malformed text. */
	public static int[] parsePortalHealth(String[] texts) {
		final int[] out = new int[PORTAL_COUNT];
		for (int i = 0; i < PORTAL_COUNT; i++) {
			final Integer health = texts == null || i >= texts.length ? null : parseHealth(texts[i]);
			out[i] = health == null ? -1 : health;
		}
		return out;
	}

	/** Reads the dead-portal bitmask from varp 719 (value << 28). */
	public static int parseDeadMask(int varpValue) {
		return (varpValue >>> PORTALS_DEAD_SHIFT) & PORTALS_DEAD_MASK;
	}

	/** Parses one portal shield drop message into its portal, or null. */
	public static Portal parseShieldMessage(String message) {
		if (message == null) {
			return null;
		}
		final String text = stripTags(message).trim();
		for (Portal portal : Portal.values()) {
			if (portal.shieldMessage.equalsIgnoreCase(text)) {
				return portal;
			}
		}
		return null;
	}

	public static String formatTimer(int minutes) {
		return minutes < 0 ? "-" : minutes + " min";
	}

	/** Builds the Void Knight gear state from owned item counts. */
	public static VoidGear gearFor(Map<Integer, Integer> ownedCounts) {
		return new VoidGear(ownedAny(ownedCounts, VOID_TOP_IDS) > 0,
			ownedAny(ownedCounts, VOID_ROBE_IDS) > 0,
			ownedAny(ownedCounts, VOID_GLOVES_IDS) > 0,
			ownedAny(ownedCounts, VOID_HELM_IDS) > 0,
			ownedAny(ownedCounts, VOID_MACE_IDS) > 0);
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
