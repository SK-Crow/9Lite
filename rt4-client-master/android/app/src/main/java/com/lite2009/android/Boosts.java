package com.lite2009.android;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import rt4.PlayerSkillXpTable;

/**
 * 2009Lite Android partial port of the desktop Boosts Information plugin.
 *
 * <p>Follows the desktop plugin's rule: a boostable skill whose boosted level
 * is above its base level is boosted, and one below is drained. The game
 * thread updates the levels from {@code LiteHooks.Listener.statChanged} and
 * seeds them from {@code PlayerSkillXpTable} when the player logs in; the
 * top-left status pill (see {@link StatusHud}) shows one line per changed
 * skill with the desktop colours: green for a boost above the threshold,
 * yellow for a boost at or below it (RuneLite's default 30) and red for a
 * drain. "Show relative boosts" prints "+16" / "-9" instead of "86/70".</p>
 *
 * <p>Enabled by the sidebar "Show boosts" switch (saved as showBoosts, default
 * on like the desktop plugin). "Show relative boosts" is saved as
 * boostRelative (default off like desktop); "Boost threshold" is a 0 to 99
 * slider saved as boostThreshold (default 30 like desktop). The desktop
 * infoboxes, compact panel, countdown lines and boost threshold notification
 * are not ported.</p>
 */
final class Boosts {
	/** RuneLite skill indices, the same order as 2009scape's skill table. */
	private static final int ATTACK = 0;
	private static final int DEFENCE = 1;
	private static final int STRENGTH = 2;
	private static final int RANGED = 4;
	private static final int MAGIC = 6;

	/** RuneLite's boostable combat and non-combat skills, in skill order. */
	private static final int[] BOOSTABLE = {
		ATTACK, DEFENCE, STRENGTH, RANGED, MAGIC,
		7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22
	};

	private static final String[] NAMES = {
		"Attack", "Defence", "Strength", "Hitpoints", "Ranged", "Prayer", "Magic",
		"Cooking", "Woodcutting", "Fletching", "Fishing", "Firemaking", "Crafting",
		"Smithing", "Mining", "Herblore", "Agility", "Thieving", "Slayer", "Farming",
		"Runecraft", "Hunter", "Construction"
	};

	/** Desktop colours: green boost, yellow near the threshold, red drain. */
	private static final int COLOR_BOOSTED = 0xFF00FF00;
	private static final int COLOR_NEARLY_GONE = 0xFFFFFF00;
	private static final int COLOR_DRAINED = 0xFFEE3333;

	private static final Object lock = new Object();
	private static final int[] baseLevels = new int[NAMES.length];
	private static final int[] boostedLevels = new int[NAMES.length];

	static volatile boolean enabled = true;
	static volatile boolean relative;
	static volatile int threshold = 30;

	static {
		clear();
	}

	private Boosts() {
	}

	static void setEnabled(boolean value) {
		enabled = value;
	}

	static boolean isEnabled() {
		return enabled;
	}

	static void setRelative(boolean value) {
		relative = value;
	}

	static boolean isRelative() {
		return relative;
	}

	static void setThreshold(int value) {
		threshold = Math.max(0, Math.min(99, value));
	}

	static int getThreshold() {
		return threshold;
	}

	private static void clear() {
		synchronized (lock) {
			for (int i = 0; i < NAMES.length; i++) {
				baseLevels[i] = -1;
				boostedLevels[i] = -1;
			}
		}
	}

	/** Called on the game thread from {@code LiteHooks.Listener.gameStateChanged}. */
	static void onGameStateChanged(int state) {
		if (state != 30) {
			clear();
			return;
		}
		synchronized (lock) {
			for (int skill : BOOSTABLE) {
				baseLevels[skill] = PlayerSkillXpTable.baseLevels[skill];
				boostedLevels[skill] = PlayerSkillXpTable.boostedLevels[skill];
			}
		}
	}

	/** Called on the game thread from {@code LiteHooks.Listener.statChanged}. */
	static void onStatChanged(int skill, int baseLevel, int boostedLevel) {
		if (skill < 0 || skill >= NAMES.length) {
			return;
		}
		synchronized (lock) {
			baseLevels[skill] = baseLevel;
			boostedLevels[skill] = boostedLevel;
		}
	}

	/** One line for the status pill: the skill name and its coloured value. */
	static final class Row {
		final String name;
		final String value;
		final int color;

		Row(String name, String value, int color) {
			this.name = name;
			this.value = value;
			this.color = color;
		}
	}

	/** Boosted and drained skills in skill order, for the status pill (main thread). */
	static List<Row> rows() {
		if (!enabled) {
			return Collections.emptyList();
		}
		final int limit = threshold;
		final boolean useRelative = relative;
		final List<Row> rows = new ArrayList<>();
		synchronized (lock) {
			for (int skill : BOOSTABLE) {
				final int base = baseLevels[skill];
				final int boosted = boostedLevels[skill];
				if (base <= 0 || boosted <= 0 || boosted == base) {
					continue;
				}
				final int boost = boosted - base;
				final int color = boost < 0 ? COLOR_DRAINED
						: boost <= limit ? COLOR_NEARLY_GONE : COLOR_BOOSTED;
				final String value = useRelative
						? (boost > 0 ? "+" : "") + boost
						: boosted + "/" + base;
				rows.add(new Row(NAMES[skill], value, color));
			}
		}
		return rows;
	}
}
