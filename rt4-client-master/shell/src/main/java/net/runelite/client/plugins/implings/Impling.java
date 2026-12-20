/*
 * 9Lite Implings plugin NPC data (not RuneLite code).
 *
 * The wild and Puro-Puro NPC ids come from the 2009scape server's ImplingData.
 */
package net.runelite.client.plugins.implings;

import java.util.HashMap;
import java.util.Map;

public final class Impling
{
	public enum Type
	{
		BABY("Baby"),
		YOUNG("Young"),
		GOURMET("Gourmet"),
		EARTH("Earth"),
		ESSENCE("Essence"),
		ECLECTIC("Eclectic"),
		NATURE("Nature"),
		MAGPIE("Magpie"),
		NINJA("Ninja"),
		DRAGON("Dragon");

		private final String name;

		Type(String name)
		{
			this.name = name;
		}

		public String getName()
		{
			return name;
		}
	}

	private static final Map<Integer, Type> BY_NPC_ID = new HashMap<>();

	static
	{
		// Wild implings.
		put(1028, Type.BABY);
		put(1029, Type.YOUNG);
		put(1030, Type.GOURMET);
		put(1031, Type.EARTH);
		put(1032, Type.ESSENCE);
		put(1033, Type.ECLECTIC);
		put(1034, Type.NATURE);
		put(1035, Type.MAGPIE);
		put(6053, Type.NINJA);
		put(6054, Type.DRAGON);
		// Puro-Puro implings.
		put(6055, Type.BABY);
		put(6056, Type.YOUNG);
		put(6057, Type.GOURMET);
		put(6058, Type.EARTH);
		put(6059, Type.ESSENCE);
		put(6060, Type.ECLECTIC);
		put(6061, Type.NATURE);
		put(6062, Type.MAGPIE);
		put(6063, Type.NINJA);
		put(6064, Type.DRAGON);
	}

	private Impling()
	{
	}

	private static void put(int npcId, Type type)
	{
		BY_NPC_ID.put(npcId, type);
	}

	/** The impling type for an NPC id, or null when the NPC is not an impling. */
	public static Type typeFor(int npcId)
	{
		return BY_NPC_ID.get(npcId);
	}

	/** The count of mapped NPC ids, for the synthetic check. */
	static int mappedIds()
	{
		return BY_NPC_ID.size();
	}

	static String npcLabel(Type type)
	{
		return type.getName() + " impling";
	}
}
