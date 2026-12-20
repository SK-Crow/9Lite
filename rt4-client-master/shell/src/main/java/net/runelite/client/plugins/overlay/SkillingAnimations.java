/*
 * 9Lite skilling animation ids (not RuneLite code).
 *
 * RuneLite's fishing, woodcutting and mining overlays read the local player's
 * animation each frame and turn the panel title red ("NOT woodcutting") when
 * the player is not performing the skill; the id sets come from its
 * `AnimationID`. OSRS ids are not 2009scape's, so these are taken from the
 * server this client talks to (server source, read only):
 *
 * - `content/data/skill/SkillingTool.java`: every hatchet and pickaxe constant
 *   carries its animation, e.g. `BRONZE_AXE(1351, 1, 0.05D, new Animation(879))`
 *   and `BRONZE_PICKAXE(1265, 1, 0.05D, new Animation(625))`, and
 *   `WoodcuttingSkillPulse`/`MiningListener` animate with it.
 * - `content/global/skill/gather/fishing/FishingOption.kt`: every fishing
 *   option carries its animation, e.g. `SMALL_NET(..., Animation(621), ...)`.
 * - `content/global/skill/smithing/smelting/SmeltingPulse.java` animates with
 *   3243, and `AmmoMouldOnFurnace.kt` uses 3243 and 827; RuneLite's furnace id
 *   899 is kept too, for the same reason its SmeltingOverlay checks it.
 * - `content/global/skill/cooking/StandardCookingPulse.java` animates with 883
 *   at a range and 897 at a fire, the same two ids RuneLite's CookingOverlay
 *   checks.
 */
package net.runelite.client.plugins.overlay;

import java.util.Arrays;

/** The animation a player is in while chopping, mining or fishing. */
public final class SkillingAnimations {
	/** Every hatchet's animation (bronze through rune, dragon and the class axes). */
	private static final int[] WOODCUTTING = {
		867, 869, 871, 873, 875, 877, 879, 2846, 10603, 10604, 10605, 10606, 10607
	};
	/** Every pickaxe's animation (bronze through rune, the adze and the class pickaxes). */
	private static final int[] MINING = {
		624, 625, 626, 627, 628, 629, 10222, 10251, 10608, 10609, 10610, 10611, 10612
	};
	/** Every fishing option's animation (net, bait, cage, harpoon, karambwan, class harpoons). */
	private static final int[] FISHING = {
		618, 619, 620, 621, 622, 1193, 10009, 10613, 10614, 10615, 10616, 10617
	};
	/** 2009scape's furnace and cannonball mould animations, plus RuneLite's furnace id. */
	private static final int[] SMELTING = {
		827, 899, 3243
	};
	/** Range and fire cooking animations (server StandardCookingPulse). */
	private static final int[] COOKING = {
		883, 897
	};

	private SkillingAnimations() {
	}

	public static boolean isWoodcutting(int sequenceId) {
		return Arrays.binarySearch(WOODCUTTING, sequenceId) >= 0;
	}

	public static boolean isMining(int sequenceId) {
		return Arrays.binarySearch(MINING, sequenceId) >= 0;
	}

	public static boolean isFishing(int sequenceId) {
		return Arrays.binarySearch(FISHING, sequenceId) >= 0;
	}

	public static boolean isSmelting(int sequenceId) {
		return Arrays.binarySearch(SMELTING, sequenceId) >= 0;
	}

	public static boolean isCooking(int sequenceId) {
		return Arrays.binarySearch(COOKING, sequenceId) >= 0;
	}
}
