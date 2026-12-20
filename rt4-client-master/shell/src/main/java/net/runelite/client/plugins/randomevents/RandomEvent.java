/*
 * 9Lite Random Events plugin NPC data (not RuneLite code).
 *
 * The NPC ids come from the 2009scape server's RandomEvents enum and its event
 * NPC classes. Hostile events pick one id from a combat-level range, so every
 * id in the range maps to the same event. Maze, Mime and Surprise Exam share
 * the Mysterious Old Man id (410) in 2009scape.
 */
package net.runelite.client.plugins.randomevents;

import java.util.HashMap;
import java.util.Map;

public enum RandomEvent
{
	SANDWICH_LADY("Sandwich lady", "notifySandwich"),
	GENIE("Genie", "notifyGenie"),
	CANDLELIGHT("Priest", null),
	CERTER("Giles", "notifyCerters"),
	MYSTERIOUS_OLD_MAN("Mysterious Old Man", "notifyMoM"),
	DRILL_DEMON("Sergeant Damien", "notifyDemon"),
	EVIL_CHICKEN("Evil Chicken", null),
	STRANGE_PLANT("Strange Plant", null),
	SWARM("Swarm", null),
	EVIL_BOB("Evil Bob", "notifyBob"),
	DRUNKEN_DWARF("Drunken Dwarf", "notifyDwarf"),
	RICK_TURPENTINE("Rick Turpentine", "notifyTurpentine"),
	FREAKY_FORESTER("Freaky Forester", "notifyForester"),
	PILLORY_GUARD("Pillory Guard", "notifyPillory"),
	TREE_SPIRIT("Tree spirit", null),
	QUIZ_MASTER("Quiz Master", "notifyQuiz"),
	RIVER_TROLL("River troll", null),
	ROCK_GOLEM("Rock Golem", null),
	SHADE("Shade", null),
	ZOMBIE("Zombie", null);

	private static final Map<Integer, RandomEvent> BY_NPC_ID = new HashMap<>();

	static
	{
		put(3117, SANDWICH_LADY);
		put(409, GENIE);
		put(3206, CANDLELIGHT);
		put(2538, CERTER);
		put(410, MYSTERIOUS_OLD_MAN);
		put(2790, DRILL_DEMON);
		for (int id = 2463; id <= 2468; id++)
		{
			put(id, EVIL_CHICKEN);
		}
		put(407, STRANGE_PLANT);
		put(408, STRANGE_PLANT);
		put(411, SWARM);
		put(2478, EVIL_BOB);
		put(956, DRUNKEN_DWARF);
		put(2476, RICK_TURPENTINE);
		put(2458, FREAKY_FORESTER);
		put(2791, PILLORY_GUARD);
		for (int id = 438; id <= 443; id++)
		{
			put(id, TREE_SPIRIT);
		}
		put(2477, QUIZ_MASTER);
		put(391, RIVER_TROLL);
		put(413, ROCK_GOLEM);
		for (int id = 425; id <= 430; id++)
		{
			put(id, SHADE);
		}
		for (int id = 419; id <= 424; id++)
		{
			put(id, ZOMBIE);
		}
	}

	private final String npcName;
	private final String configKey;

	RandomEvent(String npcName, String configKey)
	{
		this.npcName = npcName;
		this.configKey = configKey;
	}

	public String getNpcName()
	{
		return npcName;
	}

	/** RuneLite's notification key for this event, or null when it has none. */
	public String getConfigKey()
	{
		return configKey;
	}

	private static void put(int npcId, RandomEvent event)
	{
		BY_NPC_ID.put(npcId, event);
	}

	/** The event for an NPC id, or null when the NPC is not a random event. */
	public static RandomEvent forNpcId(int npcId)
	{
		return BY_NPC_ID.get(npcId);
	}

	/** The count of mapped NPC ids, for the synthetic check. */
	static int mappedIds()
	{
		return BY_NPC_ID.size();
	}
}
