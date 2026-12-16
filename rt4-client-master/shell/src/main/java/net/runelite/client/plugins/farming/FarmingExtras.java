/*
 * 9Lite farming extras (not RuneLite code).
 *
 * 2009scape keeps a patch's compost and protection on the server only: neither
 * is in the patch's varbit, so the client cannot read them. RuneLite's farming
 * tracker has the same limit and learns them from the game's own messages and
 * the patch or farmer the player clicked. This class holds the message rules
 * and the farmer table, so the plugin and the offline checks use one copy.
 *
 * The farmer ids and their patches are 2009scape's `Farmers.kt`; the map
 * squares are RuneLite's `FarmingWorld` region ids, used for the nearby list.
 */
package net.runelite.client.plugins.farming;

import java.util.Locale;

public final class FarmingExtras
{
	private FarmingExtras()
	{
	}

	/** RuneLite's WorldPoint.getRegionID: the map square a tile falls in. */
	public static int regionId(int worldX, int worldY)
	{
		return (worldX >> 6) << 8 | worldY >> 6;
	}

	/** Whether a patch or bin is in the map square the player stands in. */
	public static boolean isNearby(int patchRegionId, int playerX, int playerY)
	{
		return patchRegionId != 0 && patchRegionId == regionId(playerX, playerY);
	}

	/**
	 * The compost a game message names, or null when the message is not about
	 * compost. An empty string means the soil is not treated (the inspect line).
	 */
	public static String compostFromMessage(String message)
	{
		if (message == null)
		{
			return null;
		}
		final String lower = message.toLowerCase(Locale.ROOT);
		if (lower.contains("soil has not been treated"))
		{
			return "";
		}
		if (!lower.contains("compost"))
		{
			return null;
		}
		if (lower.contains("you treat the ")
			|| lower.contains("has already been treated with")
			|| lower.contains("soil has been treated with"))
		{
			return lower.contains("supercompost") ? "supercompost" : "compost";
		}
		return null;
	}

	/** Whether an inspect message says the patch is looked after by a gardener. */
	public static boolean isInspectProtectedMessage(String message)
	{
		return message != null
			&& message.toLowerCase(Locale.ROOT).contains("nearby gardener is looking after this patch");
	}

	/** Whether a farmer's payment dialogue says the patch is now protected. */
	public static boolean isPaymentMessage(String message)
	{
		if (message == null)
		{
			return false;
		}
		final String lower = message.toLowerCase(Locale.ROOT);
		return lower.contains("that'll do nicely")
			|| lower.contains("alright, leave it with me");
	}

	/** Either protected message, for callers that do not care where it came from. */
	public static boolean isProtectedMessage(String message)
	{
		return isInspectProtectedMessage(message) || isPaymentMessage(message);
	}

	/** Whether a game message says the patch was cleared (compost and protection reset). */
	public static boolean isClearedMessage(String message)
	{
		return message != null
			&& message.toLowerCase(Locale.ROOT).contains("successfully cleared this patch");
	}

	/**
	 * The patch varbit a farmer's Pay option protects, or -1 when the NPC is not
	 * a farmer. The option picks the second patch of a two-patch farmer.
	 */
	public static int farmerPatchVarbit(int npcId, String option)
	{
		final int[] patches = farmerPatches(npcId);
		if (patches == null)
		{
			return -1;
		}
		final String lower = option == null ? "" : option.toLowerCase(Locale.ROOT);
		final int index = lower.contains("south") && patches.length > 1 ? 1 : 0;
		return patches[index];
	}

	private static int[] farmerPatches(int npcId)
	{
		switch (npcId)
		{
			case 2326: return new int[]{714, 715}; // Lyra, Port Phasmatys allotments
			case 2323: return new int[]{708, 709}; // Elstan, Falador allotments
			case 2340: return new int[]{701}; // Heskel, Falador tree
			case 2339: return new int[]{700}; // Alain, Taverley tree
			case 2324: return new int[]{710, 711}; // Dantaera, Catherby allotments
			case 2331: return new int[]{707}; // Ellena, Catherby fruit tree
			case 2330: return new int[]{706}; // Garth, Brimhaven fruit tree
			case 2344: return new int[]{705}; // Gileth, Tree Gnome Village fruit tree
			case 2860: return new int[]{4317}; // Amaethwr, Lletya fruit tree
			case 2332: return new int[]{716}; // Selena, Yanille hops
			case 2325: return new int[]{712, 713}; // Kragen, Ardougne allotments
			case 2343: return new int[]{704}; // Bolongo, Gnome Stronghold fruit tree
			case 1037: return new int[]{2953}; // Prissy Scilla, Gnome Stronghold tree
			case 2342: return new int[]{703}; // Fayeth, Lumbridge tree
			case 2341: return new int[]{702}; // Treznor, Varrock tree
			case 2333: return new int[]{718}; // Vasquen, Lumbridge hops
			case 2334: return new int[]{719}; // Rhonen, McGrubor hops
			case 2327: return new int[]{717}; // Francis, Entrana hops
			case 2335: return new int[]{732}; // Dreven, Champions' Guild bush
			case 2336: return new int[]{733}; // Taria, Rimmington bush
			case 2338: return new int[]{735}; // Torrell, Ardougne bush
			case 4560: return new int[]{720}; // Frizzy, Port Sarim spirit tree
			case 4561: return new int[]{722}; // Yulf, Etceteria spirit tree
			case 4562: return new int[]{724}; // Praistan, Karamja spirit tree
			case 8041: return new int[]{726}; // Imiago, calquat tree
			default: return null;
		}
	}

	/** The extra line under a patch: its compost and protection, or "". */
	public static String note(String compost, boolean isProtected)
	{
		final StringBuilder out = new StringBuilder();
		if (compost != null && !compost.isEmpty())
		{
			out.append(compost);
		}
		if (isProtected)
		{
			if (out.length() > 0)
			{
				out.append(", ");
			}
			out.append("protected");
		}
		return out.toString();
	}
}
