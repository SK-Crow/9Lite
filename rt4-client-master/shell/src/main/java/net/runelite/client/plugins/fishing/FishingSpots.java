/*
 * 9Lite fishing spot table (not RuneLite code).
 *
 * RuneLite's net.runelite.client.game.FishingSpot is the same idea: a table of
 * NPC ids with a name per spot. Its ids are OSRS ids, so they do not match this
 * cache; the rows below are taken from the 2009scape server instead, which is
 * what decides what a spot actually offers here:
 *
 *   Server/src/main/content/global/skill/fishing/FishingSpot.kt   (ids)
 *   Server/src/main/content/global/skill/fishing/FishingOption.kt (fish)
 *
 * A spot offers several actions (a "Net / Bait" spot is a small net plus a
 * fishing rod), so the name lists every fish the spot's options can produce,
 * which is how RuneLite names its spots too ("Shrimp, Anchovies, Sardine,
 * Herring").
 */
package net.runelite.client.plugins.fishing;

import java.util.LinkedHashMap;
import java.util.Map;

final class FishingSpots
{
	/** One kind of fishing spot: its display name and the NPC ids it uses. */
	static final class Spot
	{
		private final String name;
		private final int fishItemId;
		private final int[] ids;

		private Spot(String name, int fishItemId, int... ids)
		{
			this.name = name;
			this.fishItemId = fishItemId;
			this.ids = ids;
		}

		String getName()
		{
			return name;
		}

		/** The raw fish item whose inventory sprite is drawn over the spot. */
		int getFishItemId()
		{
			return fishItemId;
		}

		int[] getIds()
		{
			return ids;
		}
	}

	/** FishingSpot.NET_BAIT: SMALL_NET (shrimp, anchovy) and BAIT (sardine, herring). */
	private static final Spot NET_BAIT = new Spot("Shrimp, Anchovies, Sardine, Herring", 317, 952, 316, 319,
		320, 323, 325, 326, 327, 330, 332, 404, 1331, 2724, 4908, 7045);

	/** FishingSpot.CAGE: CRAYFISH_CAGE. */
	private static final Spot CAGE = new Spot("Crayfish", 13435, 6267, 6996, 7862, 7863, 7864);

	/** FishingSpot.LURE_BAIT: LURE (trout, salmon, rainbow fish) and PIKE_BAIT. */
	private static final Spot LURE_BAIT = new Spot("Trout, Salmon, Rainbow fish, Pike", 335, 309, 310, 311, 314,
		315, 317, 318, 328, 329, 331, 403, 927, 1189, 1190, 3019);

	/** FishingSpot.CAGE_HARPOON: LOBSTER_CAGE and HARPOON (tuna, swordfish). */
	private static final Spot CAGE_HARPOON = new Spot("Lobster, Tuna, Swordfish", 377, 312, 321, 324, 333, 405,
		1332, 1399, 3804, 5470, 7046);

	/** FishingSpot.NET_HARPOON: BIG_NET (mackerel, cod, bass, seaweed) and SHARK_HARPOON. */
	private static final Spot NET_HARPOON = new Spot("Mackerel, Cod, Bass, Seaweed, Shark", 353, 313, 322, 334,
		406, 1191, 1333, 1405, 1406, 3574, 3575, 5471, 7044);

	/** FishingSpot.HARPOON_NET: HARPOON and MONKFISH_NET. */
	private static final Spot HARPOON_NET = new Spot("Tuna, Swordfish, Monkfish", 359, 3848, 3849);

	/** FishingSpot.SPOT_MORTMYRE: MORTMYRE_ROD. */
	private static final Spot MORTMYRE = new Spot("Slimy eel", 3379, 5748, 5749);

	/** FishingSpot.SPOT_LUMDSWAMP: LUMBDSWAMP_NET and LUMBDSWAMP_ROD. */
	private static final Spot LUMBRIDGE_SWAMP = new Spot("Frog spawn, Slimy eel, Cave eel", 5004, 2067, 2068);

	/** FishingSpot.SPOT_KBWANJI: KBWANJI_NET. */
	private static final Spot KARAMBWANJI = new Spot("Karambwanji", 3150, 1174);

	/** FishingSpot.SPOT_KARAMBWAN: KARAMBWAN_VES. */
	private static final Spot KARAMBWAN = new Spot("Karambwan", 3142, 1177);

	/** FishingSpot.BAIT_EELS: OILY_FISHING_ROD. */
	private static final Spot LAVA_EEL = new Spot("Lava eel", 2148, 800);

	private static final Spot[] ALL = {
		NET_BAIT, CAGE, LURE_BAIT, CAGE_HARPOON, NET_HARPOON, HARPOON_NET, MORTMYRE,
		LUMBRIDGE_SWAMP, KARAMBWANJI, KARAMBWAN, LAVA_EEL,
	};

	private static final Map<Integer, Spot> BY_ID = new LinkedHashMap<>();

	static
	{
		for (Spot spot : ALL)
		{
			for (int id : spot.getIds())
			{
				BY_ID.put(id, spot);
			}
		}
	}

	private FishingSpots()
	{
	}

	/** The spot an NPC id belongs to, or null when it is not a fishing spot. */
	static Spot forId(int npcId)
	{
		return BY_ID.get(npcId);
	}
}
