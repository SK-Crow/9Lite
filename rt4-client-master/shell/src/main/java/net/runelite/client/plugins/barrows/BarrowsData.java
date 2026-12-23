/*
 * 9Lite Barrows data (not RuneLite code).
 *
 * 2009scape writes the Barrows state to varp 453 (BarrowsActivityPlugin
 * sendConfiguration): bits 0-5 are the six brothers killed, bit 16 is the
 * chest opened and bits 17 and up are the separate Barrows kill count.
 * The reward chest only uses the brothers-killed bits: each killed brother
 * adds four possible item ids, the chest rolls `killed + 1` times, and each
 * roll wins a Barrows item at 1 in `450 - 58 * killed`.
 */
package net.runelite.client.plugins.barrows;

import rt4.VarpDomain;

public final class BarrowsData {
	public static final int VARP = 453;
	public static final String[] BROTHER_NAMES = {"Ahrim", "Dharok", "Guthan", "Karil", "Torag", "Verac"};
	public static final int[] BROTHER_NPCS = {2025, 2026, 2027, 2028, 2029, 2030};
	/** Surface mound tiles, from 2009scape's BarrowsCrypt exit locations. */
	public static final int[] MOUND_X = {3565, 3575, 3577, 3565, 3553, 3557};
	public static final int[] MOUND_Y = {3289, 3298, 3283, 3276, 3283, 3298};
	/** The protection prayer against each brother: Ahrim Magic, Karil Ranged, the rest Melee. */
	public static final String[] PROTECTION_PRAYERS = {"Magic", "Melee", "Melee", "Ranged", "Melee", "Melee"};
	public static final int CHEST_BIT = 16;
	public static final int KILLS_SHIFT = 17;

	private BarrowsData() {
	}

	/** The current varp value, or 0 before the cache or a login is ready. */
	public static int activeVarp() {
		return VARP < VarpDomain.activeVarps.length ? VarpDomain.activeVarps[VARP] : 0;
	}

	public static boolean isBrotherKilled(int varp, int index) {
		return (varp & (1 << index)) != 0;
	}

	public static int brothersKilled(int varp) {
		return Integer.bitCount(varp & 0x3F);
	}

	public static boolean isChestOpened(int varp) {
		return (varp & (1 << CHEST_BIT)) != 0;
	}

	public static int killCount(int varp) {
		return varp >>> KILLS_SHIFT;
	}

	/** The brother index for an NPC id, or -1 when it is not a Barrows brother. */
	public static int brotherIndexForNpc(int npcId) {
		for (int i = 0; i < BROTHER_NPCS.length; i++) {
			if (BROTHER_NPCS[i] == npcId) {
				return i;
			}
		}
		return -1;
	}

	/** The protection prayer for a brother, or an empty string for an unknown index. */
	public static String protectionPrayer(int index) {
		if (index < 0 || index >= PROTECTION_PRAYERS.length) {
			return "";
		}
		return "Protect from " + PROTECTION_PRAYERS[index];
	}

	/** The chance of at least one Barrows item from the server's chest formula. */
	public static double itemChance(int killed) {
		if (killed <= 0) {
			return 0.0;
		}
		final int rate = 450 - 58 * killed;
		if (rate <= 1) {
			return 1.0;
		}
		return 1.0 - Math.pow(1.0 - 1.0 / rate, killed + 1);
	}

	/** The per-roll denominator for a given number of brothers killed. */
	public static int rollRate(int killed) {
		return killed <= 0 ? 0 : Math.max(1, 450 - 58 * killed);
	}
}
