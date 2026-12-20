/*
 * 9Lite virtual levels gate (not RuneLite code).
 *
 * RuneLite's Virtual Levels changes the skills tab's base level to the level for
 * the skill's experience and, when its option is on, counts those levels in the
 * skill total. This client draws the skills tab with CS2 scripts 532 (base
 * level) and 544 (total level), so it asks LiteHooks.skillTabLevel and
 * skillTabTotalLevel for each value and the enabled plugin answers here.
 *
 * The state is read on the game thread and written from the plugin's start-up
 * and settings changes, so it is volatile. A change bumps LiteHooks's revision;
 * the client then re-runs the skills tab's stat scripts once so an open tab
 * updates without waiting for the next level-up.
 */
package net.runelite.client.plugins.lite;

import net.runelite.api.Experience;
import rt4.LiteHooks;
import rt4.PlayerSkillXpTable;

public final class LiteVirtualLevels {
	private static volatile boolean enabled;
	private static volatile boolean virtualTotal = true;

	private LiteVirtualLevels() {
	}

	public static void set(boolean on, boolean countTotal) {
		if (enabled == on && virtualTotal == countTotal) {
			return;
		}
		enabled = on;
		virtualTotal = countTotal;
		LiteHooks.skillTabChanged();
	}

	public static boolean enabled() {
		return enabled;
	}

	public static boolean virtualTotal() {
		return virtualTotal;
	}

	/** The skill tab base level: the virtual level while the plugin is on. */
	public static int skillTabLevel(int skill, int actualLevel, int xp) {
		if (!enabled || skill < 0 || skill >= PlayerSkillXpTable.ENABLED_SKILLS.length
			|| !PlayerSkillXpTable.ENABLED_SKILLS[skill]) {
			return actualLevel;
		}
		return Experience.getLevelForXp(Math.max(0, xp));
	}

	/** The skill tab total component: virtual levels only when the option is on. */
	public static int skillTabTotalLevel(int skill, int actualLevel, int xp) {
		if (!enabled || !virtualTotal) {
			return actualLevel;
		}
		return skillTabLevel(skill, actualLevel, xp);
	}
}
