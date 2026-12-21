/*
 * 9Lite agility courses (not RuneLite code).
 *
 * RuneLite's AgilityPlugin recognises a course by the obstacle the player just
 * used and counts a lap when the last obstacle of that course is used
 * (AgilityCourse enum). This client has no course state at all - 2009scape keeps
 * "obstacles passed" in the player's server-side extension, not in a varp - so
 * the same rule is used here, with the obstacle ids and their order taken from
 * the server's own course handlers.
 *
 * A course is a list of obstacles in order. One obstacle can have more than one
 * object id (the Gnome Stronghold's climb-down tree is 2314 or 2315, its pipe is
 * 4058 or 154), so each obstacle is a small array of ids.
 *
 * The three courses below are the ones whose handler lists every obstacle with
 * its course index (the flag AgilityHandler sets on the course):
 *   GnomeStrongholdCourse.kt: 0 log 2295, 1 netting 2285, 2 tree 35970,
 *     3 tightrope 2312, 4 tree 2314/2315, 5 netting 2286, 6 pipe 4058/154.
 *   BarbarianOutpostCourse.kt: 0 rope swing 2282, 1 log 2294, 2 netting 20211,
 *     3 ledge 2302, 4-6 low wall 1948 (the last obstacle).
 *   WildernessCourse.kt: 0 pipe 2288, 1 rope swing 2283, 2 stepping stones
 *     37704, 3 log 2297, 4 rock climb 2328.
 *
 * Brimhaven and the Agility Pyramid are left out: their handlers do not number
 * the obstacles (Brimhaven gives a ticket for each of twelve kinds in any
 * order, the Pyramid tracks progress with a varbit per level), so neither has
 * an ordered "next obstacle" to mark.
 */
package net.runelite.client.plugins.agility;

import java.util.HashMap;
import java.util.Map;

public enum AgilityCourse
{
	GNOME_STRONGHOLD("Gnome Stronghold", new int[][]{
		{2295}, {2285}, {35970}, {2312}, {2314, 2315}, {2286}, {4058, 154}}),
	BARBARIAN_OUTPOST("Barbarian Outpost", new int[][]{
		{2282}, {2294}, {20211}, {2302}, {1948}}),
	WILDERNESS("Wilderness", new int[][]{
		{2288}, {2283}, {37704}, {2297}, {2328}});

	private final String name;
	/** The obstacles in course order; each entry is the object ids of one obstacle. */
	private final int[][] obstacles;
	private final Map<Integer, Integer> indexById = new HashMap<>();

	AgilityCourse(String name, int[][] obstacles)
	{
		this.name = name;
		this.obstacles = obstacles;
		for (int i = 0; i < obstacles.length; i++)
		{
			for (int id : obstacles[i])
			{
				indexById.put(id, i);
			}
		}
	}

	/** The course this obstacle belongs to, or null. */
	public static AgilityCourse forObstacle(int objectId)
	{
		for (AgilityCourse course : values())
		{
			if (course.indexById.containsKey(objectId))
			{
				return course;
			}
		}
		return null;
	}

	/** Whether using this obstacle completes a lap. */
	public boolean isLastObstacle(int objectId)
	{
		final Integer index = indexById.get(objectId);
		return index != null && index == obstacles.length - 1;
	}

	/**
	 * The object ids of the obstacle that comes after the given one, in course
	 * order. After the last obstacle this is the first obstacle of the next lap.
	 * Empty when the id is not an obstacle of this course.
	 */
	public int[] nextObstacleIds(int objectId)
	{
		final Integer index = indexById.get(objectId);
		if (index == null)
		{
			return new int[0];
		}
		return obstacles[(index + 1) % obstacles.length];
	}

	public String getName()
	{
		return name;
	}
}
