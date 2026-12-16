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
		/**
		 * The RuneLite farming region this patch belongs to. RuneLite groups its
		 * farming tab under region headers and names them for the place; the ones
		 * this client has are the ones from RuneLite's FarmingWorld that exist in
		 * 2009 - a few places RuneLite folds into a bigger region are folded the
		 * same way here (the Port Phasmatys allotments and the Canifis mushrooms
		 * are both "Morytania", the McGrubor's Wood hops are "Seers' Village").
		 */
		public final String region;
		/** RuneLite's map square for this patch, or 0 when none is known. */
		public final int regionId;
		public final int varbit;
		public final String kind;

		Patch(String name, String region, int regionId, int varbit, String kind) {
			this.name = name;
			this.region = region;
			this.regionId = regionId;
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
		public final String region;
		public final int regionId;
		public final int varbit;

		Bin(String name, String region, int regionId, int varbit) {
			this.name = name;
			this.region = region;
			this.regionId = regionId;
			this.varbit = varbit;
		}
	}

	/** Whether a varbit belongs to one of the tracked farming patches or bins. */
	public static boolean isTrackedVarbit(int varbit) {
		for (Patch patch : PATCHES) {
			if (patch.varbit == varbit) {
				return true;
			}
		}
		for (Bin bin : BINS) {
			if (bin.varbit == varbit) {
				return true;
			}
		}
		return false;
	}

	/** 2009scape's four compost bins. */
	public static final Bin[] BINS = {
		new Bin("Falador compost bin", "Falador", 12083, 740),
		new Bin("Catherby compost bin", "Catherby", 11062, 741),
		new Bin("Port Phasmatys compost bin", "Morytania", 14391, 742),
		new Bin("Ardougne compost bin", "Ardougne", 10548, 743),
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
		// BEGIN GENERATED PATCHES
		new Patch("S Falador Allotment NW", "Falador", 12083, 708, "ALLOTMENT"),
		new Patch("S Falador Allotment SE", "Falador", 12083, 709, "ALLOTMENT"),
		new Patch("Catherby Allotment N", "Catherby", 11062, 710, "ALLOTMENT"),
		new Patch("Catherby Allotment S", "Catherby", 11062, 711, "ALLOTMENT"),
		new Patch("Ardougne Allotment S", "Ardougne", 10548, 713, "ALLOTMENT"),
		new Patch("Ardougne Allotment N", "Ardougne", 10548, 712, "ALLOTMENT"),
		new Patch("Port Phas Allotment NW", "Morytania", 14391, 714, "ALLOTMENT"),
		new Patch("Port Phas Allotment SE", "Morytania", 14391, 715, "ALLOTMENT"),
		new Patch("Harmony Island Allotment", "Harmony", 15148, 3402, "ALLOTMENT"),
		new Patch("Catherby Herb CE", "Catherby", 11062, 781, "HERB_PATCH"),
		new Patch("S Falador Herb NE", "Falador", 12083, 780, "HERB_PATCH"),
		new Patch("Ardougne Herb CE", "Ardougne", 10548, 782, "HERB_PATCH"),
		new Patch("Port Phas Herb NE", "Morytania", 14391, 783, "HERB_PATCH"),
		new Patch("Troll Stronghold Herb", "Troll Stronghold", 11321, 2788, "HERB_PATCH"),
		new Patch("S Falador Flower C", "Falador", 12083, 728, "FLOWER_PATCH"),
		new Patch("Catherby Flower C", "Catherby", 11062, 729, "FLOWER_PATCH"),
		new Patch("Ardougne Flower C", "Ardougne", 10548, 730, "FLOWER_PATCH"),
		new Patch("Port Phas Flower C", "Morytania", 14391, 731, "FLOWER_PATCH"),
		new Patch("Wilderness Flower", "Wilderness", 0, 5067, "FLOWER_PATCH"),
		new Patch("N Falador Tree", "Falador", 11828, 701, "TREE_PATCH"),
		new Patch("Taverly Tree", "Taverley", 11573, 700, "TREE_PATCH"),
		new Patch("Gnome Stronghold Tree", "Gnome Stronghold", 9781, 2953, "TREE_PATCH"),
		new Patch("Lumbridge Tree", "Lumbridge", 12594, 703, "TREE_PATCH"),
		new Patch("Varrock Tree", "Varrock", 12854, 702, "TREE_PATCH"),
		new Patch("Gnome Stronghold Fruit Tree", "Gnome Stronghold", 9781, 704, "FRUIT_TREE_PATCH"),
		new Patch("Catherby Fruit Tree", "Catherby", 11317, 707, "FRUIT_TREE_PATCH"),
		new Patch("Tree Gnome Village Fruit Tree", "Tree Gnome Village", 9777, 705, "FRUIT_TREE_PATCH"),
		new Patch("Brimhaven Fruit Tree", "Brimhaven", 11058, 706, "FRUIT_TREE_PATCH"),
		new Patch("Lletya Fruit Tree", "Lletya", 9265, 4317, "FRUIT_TREE_PATCH"),
		new Patch("Entrana Hops", "Entrana", 11060, 717, "HOPS_PATCH"),
		new Patch("Lumbridge Hops", "Lumbridge", 12851, 718, "HOPS_PATCH"),
		new Patch("Mcgrubor Hops", "Seers' Village", 10551, 719, "HOPS_PATCH"),
		new Patch("Yanille Hops", "Yanille", 10288, 716, "HOPS_PATCH"),
		new Patch("Champions Guild Bush", "Champions' Guild", 12596, 732, "BUSH_PATCH"),
		new Patch("Rimmington Bush", "Rimmington", 11570, 733, "BUSH_PATCH"),
		new Patch("Ardougne Bush", "Ardougne", 10290, 735, "BUSH_PATCH"),
		new Patch("Etceteria Bush", "Etceteria", 10300, 734, "BUSH_PATCH"),
		new Patch("Etceteria Spirit Tree", "Etceteria", 10300, 722, "SPIRIT_TREE_PATCH"),
		new Patch("Port Sarim Spirit Tree", "Port Sarim", 12082, 720, "SPIRIT_TREE_PATCH"),
		new Patch("Karamja Spirit Tree", "Karamja", 11058, 724, "SPIRIT_TREE_PATCH"),
		new Patch("Draynor Belladonna", "Draynor Manor", 12340, 748, "BELLADONNA_PATCH"),
		new Patch("Canifis Mushroom", "Morytania", 13622, 746, "MUSHROOM_PATCH"),
		new Patch("Alkharid Cactus", "Al Kharid", 13106, 744, "CACTUS_PATCH"),
		new Patch("Evil Turnip", "Draynor Manor", 12340, 4291, "EVIL_TURNIP_PATCH"),
		new Patch("Calquat Tree", "Tai Bwo Wannai", 11056, 726, "CALQUAT_TREE_PATCH"),
		// END GENERATED PATCHES
	};

	static final Crop[] CROPS = {
		// BEGIN GENERATED CROPS
		new Crop("marigold seed", 8, 4, "FLOWER_PATCH"),
		new Crop("rosemary seed", 13, 4, "FLOWER_PATCH"),
		new Crop("nasturtium seed", 18, 4, "FLOWER_PATCH"),
		new Crop("woad seed", 23, 4, "FLOWER_PATCH"),
		new Crop("limpwurt seed", 28, 4, "FLOWER_PATCH"),
		new Crop("white lily seed", 37, 4, "FLOWER_PATCH"),
		new Crop("potato seed", 6, 4, "ALLOTMENT"),
		new Crop("onion seed", 13, 4, "ALLOTMENT"),
		new Crop("cabbage seed", 20, 4, "ALLOTMENT"),
		new Crop("tomato seed", 27, 4, "ALLOTMENT"),
		new Crop("sweetcorn seed", 34, 6, "ALLOTMENT"),
		new Crop("strawberry seed", 43, 6, "ALLOTMENT"),
		new Crop("watermelon seed", 52, 8, "ALLOTMENT"),
		new Crop("barley seed", 49, 4, "HOPS_PATCH"),
		new Crop("Hammerstone hop seed", 4, 4, "HOPS_PATCH"),
		new Crop("Asgarnian hop seed", 11, 5, "HOPS_PATCH"),
		new Crop("jute plant seed", 56, 5, "HOPS_PATCH"),
		new Crop("Yanillian hop seed", 19, 6, "HOPS_PATCH"),
		new Crop("Krandorian hop seed", 28, 7, "HOPS_PATCH"),
		new Crop("Wildblood hop seed", 38, 8, "HOPS_PATCH"),
		new Crop("oak sapling", 8, 4, "TREE_PATCH"),
		new Crop("willow sapling", 15, 6, "TREE_PATCH"),
		new Crop("maple sapling", 24, 8, "TREE_PATCH"),
		new Crop("yew sapling", 35, 10, "TREE_PATCH"),
		new Crop("magic Tree sapling", 48, 12, "TREE_PATCH"),
		new Crop("apple tree sapling", 8, 6, "FRUIT_TREE_PATCH"),
		new Crop("banana tree sapling", 35, 6, "FRUIT_TREE_PATCH"),
		new Crop("orange tree sapling", 72, 6, "FRUIT_TREE_PATCH"),
		new Crop("curry tree sapling", 99, 6, "FRUIT_TREE_PATCH"),
		new Crop("pineapple plant", 136, 6, "FRUIT_TREE_PATCH"),
		new Crop("papaya tree sapling", 163, 6, "FRUIT_TREE_PATCH"),
		new Crop("palm tree sapling", 200, 6, "FRUIT_TREE_PATCH"),
		new Crop("redberry bush seed", 5, 5, "BUSH_PATCH"),
		new Crop("cadavaberry bush seed", 15, 6, "BUSH_PATCH"),
		new Crop("dwellberry bush seed", 26, 7, "BUSH_PATCH"),
		new Crop("jangerberry bush seed", 38, 8, "BUSH_PATCH"),
		new Crop("whiteberry bush seed", 51, 8, "BUSH_PATCH"),
		new Crop("poison ivy bush seed", 197, 8, "BUSH_PATCH"),
		new Crop("guam seed", 4, 4, "HERB_PATCH"),
		new Crop("marrentill seed", 11, 4, "HERB_PATCH"),
		new Crop("tarromin seed", 18, 4, "HERB_PATCH"),
		new Crop("harralander seed", 25, 4, "HERB_PATCH"),
		new Crop("ranarr seed", 32, 4, "HERB_PATCH"),
		new Crop("avantoe seed", 39, 4, "HERB_PATCH"),
		new Crop("toadflax seed", 46, 4, "HERB_PATCH"),
		new Crop("irit seed", 53, 4, "HERB_PATCH"),
		new Crop("kwuarm seed", 68, 4, "HERB_PATCH"),
		new Crop("snapdragon seed", 75, 4, "HERB_PATCH"),
		new Crop("cadantine seed", 82, 4, "HERB_PATCH"),
		new Crop("lantadyme seed", 89, 4, "HERB_PATCH"),
		new Crop("dwarf weed seed", 96, 4, "HERB_PATCH"),
		new Crop("torstol seed", 103, 4, "HERB_PATCH"),
		new Crop("gout tuber", 192, 4, "HERB_PATCH"),
		new Crop("spirit weed seed", 204, 4, "HERB_PATCH"),
		new Crop("belladonna seed", 4, 4, "BELLADONNA_PATCH"),
		new Crop("mushroom spore", 4, 6, "MUSHROOM_PATCH"),
		new Crop("cactus seed", 8, 7, "CACTUS_PATCH"),
		new Crop("evil turnip seed", 4, 1, "EVIL_TURNIP_PATCH"),
		new Crop("calquat tree sapling", 4, 8, "CALQUAT_TREE_PATCH"),
		new Crop("spirit tree sapling", 8, 12, "SPIRIT_TREE_PATCH"),
		new Crop("vine seed", 4, 3, "VINE_PATCH"),
		new Crop("pink orchid seed", 4, 3, "PINK_ORCHID_PATCH"),
		new Crop("yellow orchid seed", 4, 3, "YELLOW_ORCHID_PATCH"),
		new Crop("snowdrop seed", 4, 3, "SNOWDROP_PATCH"),
		new Crop("delphinium seed", 4, 3, "DELPHINIUM_PATCH"),
		new Crop("pink rose seed", 4, 3, "PINK_ROSE_PATCH"),
		new Crop("red rose seed", 4, 3, "RED_ROSE_PATCH"),
		new Crop("white rose seed", 4, 3, "WHITE_ROSE_PATCH"),
		new Crop("white tree sapling", 4, 4, "WHITE_TREE_PATCH"),
		// END GENERATED CROPS
	};

	/**
	 * Minutes one growth stage takes, per patch kind. Generated from 2009scape's
	 * `PatchType.stageGrowthTime` by `tools/gen_farming.py`.
	 */
	static int stageMinutes(String kind) {
		// BEGIN GENERATED MINUTES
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
		// END GENERATED MINUTES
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

