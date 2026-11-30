/*
 * 9Lite RT4 experience source (not RuneLite code).
 */
package net.runelite.client.plugins.xptracker;

import net.runelite.api.Skill;
import rt4.Player;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;

public final class Rt4XpSource implements XpSource {
	/**
	 * Attack through Construction. RT4 keeps 25 stat slots; the ones past
	 * Construction are not skills in this revision of the game, and RuneLite's
	 * {@link Skill} enum names that slot "Sailing", so they are left out rather
	 * than mislabelled.
	 */
	private static final int CLASSIC_SKILLS = 23;

	@Override
	public boolean isTracked(Skill skill) {
		return skill.ordinal() < CLASSIC_SKILLS;
	}

	@Override
	public int experience(Skill skill) {
		return isTracked(skill) ? PlayerSkillXpTable.experience[skill.ordinal()] : 0;
	}

	@Override
	public int baseLevel(Skill skill) {
		return isTracked(skill) ? PlayerSkillXpTable.baseLevels[skill.ordinal()] : 0;
	}

	@Override
	public boolean loggedIn() {
		return PlayerList.self != null;
	}

	@Override
	public long accountId() {
		// base37 of the login name: the client keeps it for the whole session, and
		// unlike the display name it never changes with a name change.
		return PlayerList.self == null ? 0L : Player.name37;
	}
}
