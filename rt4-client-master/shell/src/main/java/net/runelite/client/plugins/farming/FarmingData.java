/*
 * 9Lite farming patch data (not RuneLite code).
 *
 * The numbers are 2009scape's own farming data, read from the server in
 * `2009scape-master` (read-only): `FarmingPatch.kt` gives each patch's varbit
 * and kind, `PatchType.kt` the minutes one growth stage takes, and
 * `Plantable.kt` each crop's first state and its number of stages. A patch's
 * varbit holds `firstState + stage`, so a state of 4 or less is weeds (1-3) or
 * an empty, weeded patch (3), and anything above is a crop.
 *
 * Only the facts are here: the ids, the state numbers and the stage minutes.
 * No server code is copied, and nothing here talks to the server - the client
 * reads the same varbits the server writes.
 */
package net.runelite.client.plugins.farming;

/** RuneLite's farming patches, as 2009scape defines them. */
public final class FarmingData {

	/** One farming patch: where it is, which varbit holds it, what it grows. */
	public static final class Patch {
		public final String name;
		public final int varbit;
		public final String kind;

		Patch(String name, int varbit, String kind) {
			this.name = name;
			this.varbit = varbit;
			this.kind = kind;
		}
	}

	/**
	 * One compost bin: which varbit holds it, from 2009scape's `CompostBins.kt`
	 * (Falador 740, Catherby 741, Port Phasmatys 742, Ardougne 743).
	 */
	public static final class Bin {
		public final String name;
		public final int varbit;

		Bin(String name, int varbit) {
			this.name = name;
			this.varbit = varbit;
		}
	}

	/** 2009scape's four compost bins. */
	public static final Bin[] BINS = {
		new Bin("Falador compost bin", 740),
		new Bin("Catherby compost bin", 741),
		new Bin("Port Phasmatys compost bin", 742),
		new Bin("Ardougne compost bin", 743),
	};

	/**
	 * What a compost bin's varbit says, in RuneLite's wording, or null for an empty
	 * bin. 2009scape's `CompostBin.updateBit` is the encoding: 0 is empty, 0x40 is
	 * closed and rotting, 0x80 marks tomatoes and 0x20 marks supercompost, and the
	 * low five bits are the number of items in the bin (14 or 15 once it is done -
	 * 14 because taking the first item back out is what makes it 14).
	 */
	static String binText(int raw) {
		if (raw <= 0) {
			return null;
		}
		if ((raw & 0x40) != 0) {
			// Closed: the server picked a rot time between 35 and 50 minutes and does
			// not send it, so there is no honest countdown to show.
			return "Rotting";
		}
		final boolean tomatoes = (raw & 0x80) != 0;
		final boolean supercompost = (raw & 0x20) != 0;
		final int count = raw & 0x1F;
		if (count >= 14) {
			return "Ready" + (supercompost ? " (supercompost)" : tomatoes ? " (tomatoes)" : "");
		}
		return "Filling " + count + "/15" + (tomatoes ? " (tomatoes)" : "");
	}

	/** One thing that can be planted, and the states it passes through. */
	public static final class Crop {
		public final String name;
		public final int firstState;
		public final int stages;
		public final String kind;

		Crop(String name, int firstState, int stages, String kind) {
			this.name = name;
			this.firstState = firstState;
			this.stages = stages;
			this.kind = kind;
		}
	}

	/** What a patch's varbit says: which crop, how far along, and the flags. */
	public static final class State {
		public final Crop crop;
		/** The growth stage reached: 0 is what was just planted. */
		public final int stage;
		public final boolean diseased;
		public final boolean watered;

		State(Crop crop, int stage, boolean diseased, boolean watered) {
			this.crop = crop;
			this.stage = stage;
			this.diseased = diseased;
			this.watered = watered;
		}
	}

	/** The state a patch shows when it is empty and weeded. */
	public static final int EMPTY = 3;
	/** The state a patch shows when it is still covered in weeds. */
	public static final int WEEDS = 2;

	private static final int DISEASED_BIT = 0x80;
	/** Watered and dead share a bit in 2009scape; both mean "not dry". */
	private static final int WATERED_BIT = 0x40;

	private FarmingData() {
	}
	static final Patch[] PATCHES = {
		new Patch("S Falador Allotment NW", 708, "ALLOTMENT"),
		new Patch("S Falador Allotment SE", 709, "ALLOTMENT"),
		new Patch("Catherby Allotment N", 710, "ALLOTMENT"),
		new Patch("Catherby Allotment S", 711, "ALLOTMENT"),
		new Patch("Ardougne Allotment S", 713, "ALLOTMENT"),
		new Patch("Ardougne Allotment N", 712, "ALLOTMENT"),
		new Patch("Port Phas Allotment NW", 714, "ALLOTMENT"),
		new Patch("Port Phas Allotment SE", 715, "ALLOTMENT"),
		new Patch("Harmony Island Allotment", 3402, "ALLOTMENT"),
		new Patch("Catherby Herb CE", 781, "HERB_PATCH"),
		new Patch("S Falador Herb NE", 780, "HERB_PATCH"),
		new Patch("Ardougne Herb CE", 782, "HERB_PATCH"),
		new Patch("Port Phas Herb NE", 783, "HERB_PATCH"),
		new Patch("Troll Stronghold Herb", 2788, "HERB_PATCH"),
		new Patch("S Falador Flower C", 728, "FLOWER_PATCH"),
		new Patch("Catherby Flower C", 729, "FLOWER_PATCH"),
		new Patch("Ardougne Flower C", 730, "FLOWER_PATCH"),
		new Patch("Port Phas Flower C", 731, "FLOWER_PATCH"),
		new Patch("Wilderness Flower", 5067, "FLOWER_PATCH"),
		new Patch("N Falador Tree", 701, "TREE_PATCH"),
		new Patch("Taverly Tree", 700, "TREE_PATCH"),
		new Patch("Gnome Stronghold Tree", 2953, "TREE_PATCH"),
		new Patch("Lumbridge Tree", 703, "TREE_PATCH"),
		new Patch("Varrock Tree", 702, "TREE_PATCH"),
		new Patch("Gnome Stronghold Fruit Tree", 704, "FRUIT_TREE_PATCH"),
		new Patch("Catherby Fruit Tree", 707, "FRUIT_TREE_PATCH"),
		new Patch("Tree Gnome Village Fruit Tree", 705, "FRUIT_TREE_PATCH"),
		new Patch("Brimhaven Fruit Tree", 706, "FRUIT_TREE_PATCH"),
		new Patch("Lletya Fruit Tree", 4317, "FRUIT_TREE_PATCH"),
		new Patch("Entrana Hops", 717, "HOPS_PATCH"),
		new Patch("Lumbridge Hops", 718, "HOPS_PATCH"),
		new Patch("Mcgrubor Hops", 719, "HOPS_PATCH"),
		new Patch("Yanille Hops", 716, "HOPS_PATCH"),
		new Patch("Champions Guild Bush", 732, "BUSH_PATCH"),
		new Patch("Rimmington Bush", 733, "BUSH_PATCH"),
		new Patch("Ardougne Bush", 735, "BUSH_PATCH"),
		new Patch("Etceteria Bush", 734, "BUSH_PATCH"),
		new Patch("Etceteria Spirit Tree", 722, "SPIRIT_TREE_PATCH"),
		new Patch("Port Sarim Spirit Tree", 720, "SPIRIT_TREE_PATCH"),
		new Patch("Karamja Spirit Tree", 724, "SPIRIT_TREE_PATCH"),
		new Patch("Draynor Belladonna", 748, "BELLADONNA_PATCH"),
		new Patch("Canifis Mushroom", 746, "MUSHROOM_PATCH"),
		new Patch("Alkharid Cactus", 744, "CACTUS_PATCH"),
		new Patch("Evil Turnip", 4291, "EVIL_TURNIP_PATCH"),
		new Patch("Calquat Tree", 726, "CALQUAT_TREE_PATCH"),
	};

	static final Crop[] CROPS = {
		new Crop("Marigold seed", 8, 4, "FLOWER_PATCH"),
		new Crop("Rosemary seed", 13, 4, "FLOWER_PATCH"),
		new Crop("Nasturtium seed", 18, 4, "FLOWER_PATCH"),
		new Crop("Woad seed", 23, 4, "FLOWER_PATCH"),
		new Crop("Limpwurt seed", 28, 4, "FLOWER_PATCH"),
		new Crop("White lily seed", 37, 4, "FLOWER_PATCH"),
		new Crop("Potato seed", 6, 4, "ALLOTMENT"),
		new Crop("Onion seed", 13, 4, "ALLOTMENT"),
		new Crop("Cabbage seed", 20, 4, "ALLOTMENT"),
		new Crop("Tomato seed", 27, 4, "ALLOTMENT"),
		new Crop("Sweetcorn seed", 34, 6, "ALLOTMENT"),
		new Crop("Strawberry seed", 43, 6, "ALLOTMENT"),
		new Crop("Watermelon seed", 52, 8, "ALLOTMENT"),
		new Crop("Barley seed", 49, 4, "HOPS_PATCH"),
		new Crop("Hammerstone hop seed", 4, 4, "HOPS_PATCH"),
		new Crop("Asgarnian hop seed", 11, 5, "HOPS_PATCH"),
		new Crop("Jute plant seed", 56, 5, "HOPS_PATCH"),
		new Crop("Yanillian hop seed", 19, 6, "HOPS_PATCH"),
		new Crop("Krandorian hop seed", 28, 7, "HOPS_PATCH"),
		new Crop("Wildblood hop seed", 38, 8, "HOPS_PATCH"),
		new Crop("Oak sapling", 8, 4, "TREE_PATCH"),
		new Crop("Willow sapling", 15, 6, "TREE_PATCH"),
		new Crop("Maple sapling", 24, 8, "TREE_PATCH"),
		new Crop("Yew sapling", 35, 10, "TREE_PATCH"),
		new Crop("Magic Tree sapling", 48, 12, "TREE_PATCH"),
		new Crop("Apple tree sapling", 8, 6, "FRUIT_TREE_PATCH"),
		new Crop("Banana tree sapling", 35, 6, "FRUIT_TREE_PATCH"),
		new Crop("Orange tree sapling", 72, 6, "FRUIT_TREE_PATCH"),
		new Crop("Curry tree sapling", 99, 6, "FRUIT_TREE_PATCH"),
		new Crop("Pineapple plant", 136, 6, "FRUIT_TREE_PATCH"),
		new Crop("Papaya tree sapling", 163, 6, "FRUIT_TREE_PATCH"),
		new Crop("Palm tree sapling", 200, 6, "FRUIT_TREE_PATCH"),
		new Crop("Redberry bush seed", 5, 5, "BUSH_PATCH"),
		new Crop("Cadavaberry bush seed", 15, 6, "BUSH_PATCH"),
		new Crop("Dwellberry bush seed", 26, 7, "BUSH_PATCH"),
		new Crop("Jangerberry bush seed", 38, 8, "BUSH_PATCH"),
		new Crop("Whiteberry bush seed", 51, 8, "BUSH_PATCH"),
		new Crop("Poison ivy bush seed", 197, 8, "BUSH_PATCH"),
		new Crop("Guam seed", 4, 4, "HERB_PATCH"),
		new Crop("Marrentill seed", 11, 4, "HERB_PATCH"),
		new Crop("Tarromin seed", 18, 4, "HERB_PATCH"),
		new Crop("Harralander seed", 25, 4, "HERB_PATCH"),
		new Crop("Ranarr seed", 32, 4, "HERB_PATCH"),
		new Crop("Avantoe seed", 39, 4, "HERB_PATCH"),
		new Crop("Toadflax seed", 46, 4, "HERB_PATCH"),
		new Crop("Irit seed", 53, 4, "HERB_PATCH"),
		new Crop("Kwuarm seed", 68, 4, "HERB_PATCH"),
		new Crop("Snapdragon seed", 75, 4, "HERB_PATCH"),
		new Crop("Cadantine seed", 82, 4, "HERB_PATCH"),
		new Crop("Lantadyme seed", 89, 4, "HERB_PATCH"),
		new Crop("Dwarf weed seed", 96, 4, "HERB_PATCH"),
		new Crop("Torstol seed", 103, 4, "HERB_PATCH"),
		new Crop("Gout tuber", 192, 4, "HERB_PATCH"),
		new Crop("Spirit weed seed", 204, 4, "HERB_PATCH"),
		new Crop("Belladonna seed", 4, 4, "BELLADONNA_PATCH"),
		new Crop("Mushroom spore", 4, 6, "MUSHROOM_PATCH"),
		new Crop("Cactus seed", 8, 7, "CACTUS_PATCH"),
		new Crop("Evil turnip seed", 4, 1, "EVIL_TURNIP_PATCH"),
		new Crop("Calquat tree sapling", 4, 8, "CALQUAT_TREE_PATCH"),
		new Crop("Spirit tree sapling", 8, 12, "SPIRIT_TREE_PATCH"),
		new Crop("Vine seed", 4, 3, "VINE_PATCH"),
		new Crop("Pink orchid seed", 4, 3, "PINK_ORCHID_PATCH"),
		new Crop("Yellow orchid seed", 4, 3, "YELLOW_ORCHID_PATCH"),
		new Crop("Snowdrop seed", 4, 3, "SNOWDROP_PATCH"),
		new Crop("Delphinium seed", 4, 3, "DELPHINIUM_PATCH"),
		new Crop("Pink rose seed", 4, 3, "PINK_ROSE_PATCH"),
		new Crop("Red rose seed", 4, 3, "RED_ROSE_PATCH"),
		new Crop("White rose seed", 4, 3, "WHITE_ROSE_PATCH"),
		new Crop("White tree sapling", 4, 4, "WHITE_TREE_PATCH"),
	};

	/** Minutes one growth stage takes, per patch kind. */
	static int stageMinutes(String kind) {
		switch (kind) {
			case "DELPHINIUM_PATCH":
			case "EVIL_TURNIP_PATCH":
			case "FLOWER_PATCH":
			case "PINK_ORCHID_PATCH":
			case "PINK_ROSE_PATCH":
			case "RED_ROSE_PATCH":
			case "SNOWDROP_PATCH":
			case "VINE_PATCH":
			case "WHITE_ROSE_PATCH":
			case "YELLOW_ORCHID_PATCH":
				return 5;
			case "ALLOTMENT":
			case "HOPS_PATCH":
				return 10;
			case "BUSH_PATCH":
			case "HERB_PATCH":
				return 20;
			case "MUSHROOM_PATCH":
				return 30;
			case "TREE_PATCH":
				return 40;
			case "CACTUS_PATCH":
				return 60;
			case "BELLADONNA_PATCH":
				return 80;
			case "CALQUAT_TREE_PATCH":
			case "FRUIT_TREE_PATCH":
			case "WHITE_TREE_PATCH":
				return 160;
			case "SPIRIT_TREE_PATCH":
				return 295;
			default:
				return 0;
		}
	}

	/**
	 * Whether a patch of this kind has to be checked with the secateurs once it
	 * has finished growing. 2009scape's own list: trees, bushes, fruit trees,
	 * spirit trees, cacti and calquats.
	 */
	static boolean checkable(String kind) {
		switch (kind) {
			case "TREE_PATCH":
			case "BUSH_PATCH":
			case "FRUIT_TREE_PATCH":
			case "SPIRIT_TREE_PATCH":
			case "CACTUS_PATCH":
			case "CALQUAT_TREE_PATCH":
				return true;
			default:
				return false;
		}
	}

	/**
	 * The states a patch shows after its last growing stage, for the kinds that
	 * have them: 2009scape puts a tree's choppable state one past its
	 * check-health state and the stump one past that, and a chopped fruit tree
	 * 25 past its first state.
	 */
	static State parseGrown(String kind, int raw) {
		for (Crop crop : CROPS) {
			if (!crop.kind.equals(kind)) {
				continue;
			}
			if ("TREE_PATCH".equals(kind)
				&& (raw == crop.firstState + crop.stages + 1 || raw == crop.firstState + crop.stages + 2)) {
				return new State(crop, raw - crop.firstState, false, false);
			}
			if ("FRUIT_TREE_PATCH".equals(kind) && raw == crop.firstState + 25) {
				return new State(crop, 25, false, false);
			}
		}
		return null;
	}

	/** The crop a raw varbit value names in this kind of patch, or null. */
	static Crop find(String kind, int raw) {
		for (Crop crop : CROPS) {
			if (crop.kind.equals(kind) && raw >= crop.firstState && raw <= crop.firstState + crop.stages) {
				return crop;
			}
		}
		return null;
	}

	/**
	 * Reads a patch's varbit value: the crop, its stage and the two flags.
	 * A value that is a crop's own state is taken as it is - 2009scape adds the
	 * flags on top of it, and a crop's numbers can themselves have those bits
	 * set (kwuarm is 68, which has the watered bit), so the plain reading is
	 * tried first.
	 */
	static State parse(String kind, int raw) {
		Crop crop = find(kind, raw);
		if (crop != null) {
			return new State(crop, raw - crop.firstState, false, false);
		}
		crop = find(kind, raw & ~DISEASED_BIT);
		if (crop != null && (raw & DISEASED_BIT) != 0) {
			return new State(crop, (raw & ~DISEASED_BIT) - crop.firstState, true, false);
		}
		crop = find(kind, raw & ~WATERED_BIT);
		if (crop != null && (raw & WATERED_BIT) != 0) {
			return new State(crop, (raw & ~WATERED_BIT) - crop.firstState, false, true);
		}
		crop = find(kind, raw & ~(DISEASED_BIT | WATERED_BIT));
		if (crop != null) {
			return new State(crop, (raw & ~(DISEASED_BIT | WATERED_BIT)) - crop.firstState, true, true);
		}
		return null;
	}
}

