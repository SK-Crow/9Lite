/*
 * 9Lite experience source (not RuneLite code).
 *
 * Keeps the XP tracker independent of RT4 statics so it can be exercised
 * headlessly against synthetic experience values.
 */
package net.runelite.client.plugins.xptracker;

import net.runelite.api.Skill;

public interface XpSource {
	/** Whether this build of the game has the skill at all. */
	boolean isTracked(Skill skill);

	int experience(Skill skill);

	int baseLevel(Skill skill);

	/** Whether a player is logged in right now (RuneLite's GameState.LOGGED_IN). */
	boolean loggedIn();

	/**
	 * A stable id for the logged-in account, 0 while unknown. RuneLite resets the
	 * session on a different account hash; this is the same check without one.
	 */
	long accountId();
}
