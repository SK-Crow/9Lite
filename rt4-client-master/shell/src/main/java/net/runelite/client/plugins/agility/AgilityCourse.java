/*
 * 9Lite agility courses (not RuneLite code).
 *
 * RuneLite's AgilityPlugin recognises a course by the obstacle the player just
 * used and counts a lap when the last obstacle of that course is used
 * (AgilityCourse enum). This client has no course state at all - 2009scape keeps
 * "obstacles passed" in the player's server-side extension, not in a varp - so
 * the same rule is used here, with the obstacle ids and their order taken from
 * the server's own course handler.
 *
 * The Gnome Stronghold course is the one whose handler lists every obstacle with
 * its course index (GnomeStrongholdCourse.kt: 2295 log, 2285 netting, 35970 tree,
 * 2312 tightrope, 2314/2315 tree, 2286 netting, then the 4058/154 pipe at the
 * end). The other courses drive their obstacles through shared helpers with a
 * course index of -1, so their last obstacle cannot be told from their code the
 * same way; they are left out rather than guessed.
 *
 * The pipe is the last obstacle by the server's own numbering: squeezing through
 * it is the interaction that grants the course's completion experience.
 */
package net.runelite.client.plugins.agility;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public enum AgilityCourse
{
	GNOME_STRONGHOLD("Gnome Stronghold", new int[]{2295, 2285, 35970, 2312, 2314, 2315, 2286, 4058, 154},
		new int[]{4058, 154});

	private final String name;
	private final Set<Integer> obstacles;
	private final Set<Integer> lastObstacles;

	AgilityCourse(String name, int[] obstacles, int[] lastObstacles)
	{
		this.name = name;
		this.obstacles = ids(obstacles);
		this.lastObstacles = ids(lastObstacles);
	}

	/** The course this obstacle belongs to, or null. */
	public static AgilityCourse forObstacle(int objectId)
	{
		for (AgilityCourse course : values())
		{
			if (course.obstacles.contains(objectId))
			{
				return course;
			}
		}
		return null;
	}

	/** Whether using this obstacle completes a lap. */
	public boolean isLastObstacle(int objectId)
	{
		return lastObstacles.contains(objectId);
	}

	public String getName()
	{
		return name;
	}

	private static Set<Integer> ids(int[] values)
	{
		final Set<Integer> set = new HashSet<>();
		Arrays.stream(values).forEach(set::add);
		return set;
	}
}
