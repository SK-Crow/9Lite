/*
 * 9Lite quest start places (not RuneLite code).
 *
 * <p>The journal sheet says what to do but never where, so the Quest List panel
 * offers a "Map" line that marks a quest's starting point on the minimap. The
 * coordinates are the spawn points of each quest's starting NPC, read out of the
 * 2009scape server's own data (`Server/data/configs/npc_configs.json` for the
 * name and `npc_spawns.json` for the tile) - not guesses, and not copied from
 * any other client.</p>
 *
 * <p>These are starting points only: a mid-quest objective can be anywhere, and
 * the prose that names it is not a map reference. The marker says "the person
 * who gives this quest is over there", which is what a helper can honestly offer
 * without a step-by-step walkthrough table.</p>
 */
package net.runelite.client.plugins.questlist;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import rt4.Camera;
import rt4.Npc;
import rt4.NpcList;
import rt4.Player;

public final class QuestPlaces
{
	/** A quest's starting tile. */
	public static final class Place
	{
		public final String quest;
		public final int x;
		public final int y;
		/** The plane the NPC stands on: 0 is ground, 1 and 2 are upstairs. */
		public final int plane;
		/** Who and where, for the panel's line. */
		public final String label;
		/**
		 * Step 920: the npc the mark follows, or null when the mark stays on its tile.
		 * A person walks about, so the arrow and the tile box move with him.
		 */
		public final String npc;

		Place(String quest, int x, int y, int plane, String label)
		{
			this(quest, x, y, plane, label, null);
		}

		Place(String quest, int x, int y, int plane, String label, String npc)
		{
			this.quest = quest;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.label = label;
			this.npc = npc == null || npc.trim().isEmpty() ? null : npc.trim();
		}

		/** A copy of this place moved to another map tile. */
		Place at(int x, int y, int plane)
		{
			return new Place(quest, x, y, plane, label, npc);
		}
	}

	private static final Map<String, Place> PLACES = new LinkedHashMap<>();
	/** How far from its own tile an npc may be and still be the one the mark names. */
	private static final int NPC_TRACK_RADIUS = 64;

	/** The quest currently marked on the minimap, if any. */
	private static Place selected;

	private static void add(String quest, int x, int y, int plane, String label)
	{
		// Step 920: the person a start place names is the first part of its label
		// ("the Cook, Lumbridge Castle kitchen" -> "Cook"), so the start mark follows
		// that npc too when he walks away from his spawn tile.
		final int comma = label.indexOf(',');
		String who = comma < 0 ? label : label.substring(0, comma);
		if (who.startsWith("the "))
		{
			who = who.substring(4);
		}
		PLACES.put(quest, new Place(quest, x, y, plane, label, who));
	}

	static
	{
		add("A Soul's Bane", 3309, 3453, 0, "Launa, by the rift in Taverley dungeon");
		add("Black Knights' Fortress", 2962, 3337, 2, "Sir Amik Varze, Falador Castle");
		add("Cook's Assistant", 3209, 3215, 0, "the Cook, Lumbridge Castle kitchen");
		add("Demon Slayer", 3203, 3424, 0, "Gypsy Aris, Varrock square");
		add("Ernest the Chicken", 3110, 3330, 0, "Veronica, outside Draynor Manor");
		add("Fishing Contest", 2875, 3482, 0, "Vestri, Hemenster");
		add("Gertrude's Cat", 3151, 3410, 0, "Gertrude, west of Varrock");
		add("Imp Catcher", 3103, 3163, 2, "Wizard Mizgog, Wizards' Tower");
		add("Merlin's Crystal", 2761, 3512, 0, "King Arthur, Camelot");
		add("Pirate's Treasure", 3053, 3249, 0, "Redbeard Frank, Port Sarim");
		add("Prince Ali Rescue", 3302, 3163, 0, "Hassan, Al Kharid palace");
		add("Priest in Peril", 3415, 3489, 2, "Drezel, Paterdomus");
		add("Romeo & Juliet", 3211, 3425, 0, "Romeo, Varrock square");
		add("Roving Elves", 2291, 3145, 0, "Eluned, Tirannwn");
		add("Rune Mysteries", 3212, 3220, 1, "Duke Horacio, Lumbridge Castle");
		add("Sheep Herder", 2616, 3302, 0, "Councillor Halgrive, East Ardougne");
		add("Shield of Arrav", 3208, 3496, 0, "Reldo, Varrock library");
		add("The Knight's Sword", 2974, 3343, 0, "the Squire, Falador Castle");
		add("The Restless Ghost", 3244, 3205, 0, "Father Aereck, Lumbridge church");
		add("Vampire Slayer", 3100, 3268, 0, "Morgan, Draynor Village");
	}

	private QuestPlaces()
	{
	}

	/** The starting place for a quest, or null. */
	public static Place of(String questName)
	{
		return PLACES.get(questName);
	}

	/** How many quests have a place; used by the self test. */
	public static int count()
	{
		return PLACES.size();
	}

	/** Marks a quest on the minimap, or clears the mark when it is already marked. */
	public static void select(String questName)
	{
		selected = isSelected(questName) ? null : PLACES.get(questName);
	}

	/** Marks exactly this place, or clears when null. */
	public static void setSelected(Place place)
	{
		selected = place;
	}

	public static Place selected()
	{
		return live(selected);
	}

	/**
	 * Step 920: the marked place, moved to the npc it names while that npc is in the
	 * loaded scene. Every reader asks selected(), so the world arrow, the tile box,
	 * the ground line, the minimap dot and the panel's distance all follow the npc.
	 */
	private static Place live(Place place)
	{
		if (place == null || place.npc == null)
		{
			return place;
		}
		final int[] tile = npcTile(place);
		return tile == null ? place : place.at(tile[0], tile[1], tile[2]);
	}

	/** The world tile and plane of the nearest npc with the place's name, or null. */
	static int[] npcTile(Place place)
	{
		final String wanted = place.npc.trim().toLowerCase(Locale.ROOT);
		int bestX = 0;
		int bestY = 0;
		int bestDistance = Integer.MAX_VALUE;
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || npc.type.name == null)
			{
				continue;
			}
			if (!npc.type.name.toString().trim().toLowerCase(Locale.ROOT).equals(wanted))
			{
				continue;
			}
			final int worldX = Camera.originX + (npc.xFine >> 7);
			final int worldY = Camera.originY + (npc.yFine >> 7);
			final int distance = Math.max(Math.abs(worldX - place.x), Math.abs(worldY - place.y));
			if (distance <= NPC_TRACK_RADIUS && distance < bestDistance)
			{
				bestDistance = distance;
				bestX = worldX;
				bestY = worldY;
			}
		}
		// The loaded scene holds the player's plane, so the npc stands on Player.plane.
		return bestDistance == Integer.MAX_VALUE ? null : new int[] {bestX, bestY, Player.plane};
	}

	public static boolean isSelected(String questName)
	{
		return selected != null && selected.quest.equals(questName);
	}

	/**
	 * Step 621: the first tile row of the underground maps. The Wizards' Tower basement sits at
	 * y 9566 and the rest of the underground is above that, while the surface stays below 4000.
	 */
	public static final int UNDERGROUND_Y = 9000;

	/**
	 * Step 622: past this many tiles the exact count stops helping, so the header says "far to
	 * the south-east" instead of "1234 tiles south-east". The world is about 4000 tiles across.
	 */
	public static final int FAR_TILES = 200;

	/** Tiles between two points, counted the way the game walks: the larger axis. */
	public static int distance(int dx, int dy)
	{
		return Math.max(Math.abs(dx), Math.abs(dy));
	}

	/** The compass word for a step, from "north" round to "north-west". */
	public static String bearing(int dx, int dy)
	{
		if (dx == 0 && dy == 0)
		{
			return "here";
		}
		// 0 degrees is east and grows anticlockwise, as atan2's y is north.
		final double degrees = Math.toDegrees(Math.atan2(dy, dx));
		final String[] words = {"east", "north-east", "north", "north-west",
			"west", "south-west", "south", "south-east"};
		final int sector = ((int) Math.round(degrees / 45.0) + 8) % 8;
		return words[sector];
	}

	/**
	 * How to describe a place from a player's tile, e.g. "12 tiles north-west" or
	 * "here, one floor below".
	 */
	public static String whereText(Place place, int playerX, int playerY, int playerPlane)
	{
		if (place == null)
		{
			return "";
		}
		final int dx = place.x - playerX;
		final int dy = place.y - playerY;
		final int tiles = distance(dx, dy);
		final StringBuilder out = new StringBuilder();
		// Step 621: a basement or cave is a separate map far to the north in tile numbers, so a
		// plain count reads "6369 tiles north" for the Wizards' Tower basement. Say where it is
		// instead of how far the numbers are apart.
		final boolean placeUnder = place.y >= UNDERGROUND_Y;
		final boolean playerUnder = playerY >= UNDERGROUND_Y;
		if (placeUnder != playerUnder)
		{
			out.append(placeUnder ? "in a cave or basement" : "on the surface");
		}
		else if (tiles == 0)
		{
			out.append("here");
		}
		else if (tiles > FAR_TILES)
		{
			// Step 622: a count of a thousand tiles is no help to a player walking there.
			out.append("far to the ").append(bearing(dx, dy));
		}
		else
		{
			out.append(tiles).append(tiles == 1 ? " tile " : " tiles ").append(bearing(dx, dy));
		}
		if (place.plane != playerPlane)
		{
			final int floors = Math.abs(place.plane - playerPlane);
			out.append(place.plane > playerPlane ? ", " : ", ")
				.append(floors).append(floors == 1 ? " floor " : " floors ")
				.append(place.plane > playerPlane ? "above" : "below");
		}
		return out.toString();
	}
}
