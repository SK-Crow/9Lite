/*
 * 9Lite quest table (generated - do not edit).
 *
 * Written by tools/gen_quests.py from 2009scape's own tree: the names come
 * from content/data/Quests.kt and the progress configs from each quest
 * class's constructor (Java super(...) or Kotlin class ... : Quest(...)).
 * Every entry is {varp, varbit or -1, not started, in progress, complete},
 * which is exactly what the server writes when it syncs a quest to the
 * client, so the panel reads the same numbers the quest journal does.
 * Three rows are corrected for values the server overwrites after the
 * sync: THE_GOLEM uses varbit 346, ZOGRE_FLESH_EATERS varbit 487 and
 * CREATURE_OF_FENKENSTRAIN complete value 8 (STATUS_OVERRIDES in the script).
 *
 * 65 of the 149 quests in this server build have a progress config; the
 * other 84 have none and are listed by name with no state.
 */
package net.runelite.client.plugins.questlist;

public final class QuestData
{
	/** How many quests the server's enum lists, tracked or not. */
	public static final int TOTAL_QUESTS = 149;

	/** Every quest name the server knows, in its own order. */
	public static final String[] ALL_NAMES =
	{
		"Myths of the White Lands",
		"Black Knights' Fortress",
		"Cook's Assistant",
		"Demon Slayer",
		"Doric's Quest",
		"Dragon Slayer",
		"Ernest the Chicken",
		"Goblin Diplomacy",
		"Imp Catcher",
		"The Knight's Sword",
		"Pirate's Treasure",
		"Prince Ali Rescue",
		"The Restless Ghost",
		"Romeo & Juliet",
		"Rune Mysteries",
		"Sheep Shearer",
		"Shield of Arrav",
		"Vampire Slayer",
		"Witch's Potion",
		"Animal Magnetism",
		"Between a Rock...",
		"Big Chompy Bird Hunting",
		"Biohazard",
		"Cabin Fever",
		"Clock Tower",
		"Contact!",
		"Zogre Flesh Eaters",
		"Creature of Fenkenstrain",
		"Darkness of Hallowvale",
		"Death to the Dorgeshuun",
		"Death Plateau",
		"Desert Treasure",
		"Devious Minds",
		"The Dig Site",
		"Druidic Ritual",
		"Dwarf Cannon",
		"Eadgar's Ruse",
		"Eagles' Peak",
		"Elemental Workshop I",
		"Elemental Workshop II",
		"Enakhra's Lament",
		"Enlightened Journey",
		"The Eyes of Glouphrie",
		"Fairytale I - Growing Pains",
		"Fairytale II - Cure a Queen",
		"Family Crest",
		"The Feud",
		"Fight Arena",
		"Fishing Contest",
		"Forgettable Tale...",
		"The Fremennik Trials",
		"Waterfall Quest",
		"Garden of Tranquility",
		"Gertrude's Cat",
		"Ghosts Ahoy",
		"The Giant Dwarf",
		"The Golem",
		"The Grand Tree",
		"The Hand in the Sand",
		"Haunted Mine",
		"Hazeel Cult",
		"Heroes' Quest",
		"Holy Grail",
		"Horror from the Deep",
		"Icthlarin's Little Helper",
		"In Aid of the Myreque",
		"In Search of the Myreque",
		"Jungle Potion",
		"Legend's Quest",
		"Lost City",
		"The Lost Tribe",
		"Lunar Diplomacy",
		"Making History",
		"Merlin's Crystal",
		"Monkey Madness",
		"Monk's Friend",
		"Mountain Daughter",
		"Mourning's End Part I",
		"Mourning's End Part II",
		"Murder Mystery",
		"My Arm's Big Adventure",
		"Nature Spirit",
		"Observatory Quest",
		"One Small Favour",
		"Plague City",
		"Priest in Peril",
		"Rag and Bone Man",
		"Ratcatchers",
		"Recipe for Disaster",
		"Recruitment Drive",
		"Regicide",
		"Roving Elves",
		"Royal Trouble",
		"Rum Deal",
		"Scorpion Catcher",
		"Sea Slug",
		"The Slug Menace",
		"Shades of Mort'ton",
		"Shadow of the Storm",
		"Sheep Herder",
		"Shilo Village",
		"A Soul's Bane",
		"Spirits of the Elid",
		"Swan Song",
		"Tai Bwo Wannai Trio",
		"A Tail of Two Cats",
		"Tears of Guthix",
		"Temple of Ikov",
		"Throne of Miscellania",
		"The Tourist Trap",
		"Witch's House",
		"Tree Gnome Village",
		"Tribal Totem",
		"Troll Romance",
		"Troll Stronghold",
		"Underground Pass",
		"Wanted!",
		"Watchtower",
		"Cold War",
		"The Fremennik Isles",
		"Tower of Life",
		"The Great Brain Robbery",
		"What Lies Below",
		"Olaf's Quest",
		"Another Slice of H.A.M",
		"Dream Mentor",
		"Grim Tales",
		"King's Ransom",
		"The Path of Glouphrie",
		"Back to my Roots",
		"Land of the Goblins",
		"Dealing with Scabaras",
		"Wolf Whistle",
		"As a First Resort...",
		"Catapult Construction",
		"Kennith's Concerns",
		"Legacy of Seergaze",
		"Perils of Ice Mountain",
		"TokTz-Ket-Dill",
		"Smoking Kills",
		"Rocking Out",
		"Spirit of Summer",
		"Meeting History",
		"All Fired Up",
		"Summer's End",
		"Defender of Varrock",
		"Swept Away",
		"While Guthix Sleeps",
		"In Pyre Need",
	};


	public enum Status
	{
		NOT_STARTED, IN_PROGRESS, COMPLETE, UNKNOWN
	}

	public static final class Quest
	{
		public final String name;
		/** The quest's index in the server's repository. */
		public final int index;
		/** The journal's button id, from the quest class. */
		public final int buttonId;
		public final int questPoints;
		public final int varp;
		/** The varbit inside {@link #varp}, or -1 when the value is the varp itself. */
		public final int varbit;
		public final int notStarted;
		public final int inProgress;
		public final int complete;

		Quest(String name, int index, int buttonId, int questPoints, int varp, int varbit,
			int notStarted, int inProgress, int complete)
		{
			this.name = name;
			this.index = index;
			this.buttonId = buttonId;
			this.questPoints = questPoints;
			this.varp = varp;
			this.varbit = varbit;
			this.notStarted = notStarted;
			this.inProgress = inProgress;
			this.complete = complete;
		}

		/** What a raw varp (or varbit) value means. */
		public Status statusOf(int raw)
		{
			if (raw == complete)
			{
				return Status.COMPLETE;
			}
			if (raw == notStarted)
			{
				return Status.NOT_STARTED;
			}
			// Everything else is under way. Some quests write a bit mask to
			// their varp, which can be larger than the complete value, so only
			// the two exact values decide the ends.
			return raw > notStarted ? Status.IN_PROGRESS : Status.UNKNOWN;
		}
	}

	public static final Quest[] QUESTS =
	{
		new Quest("Black Knights' Fortress", 14, 13, 3, 130, -1, 0, 1, 4), // BLACK_KNIGHTS_FORTRESS
		new Quest("Cook's Assistant", 15, 14, 1, 29, -1, 0, 1, 2), // COOKS_ASSISTANT
		new Quest("Demon Slayer", 16, 15, 3, 222, -1, 0, 1, 3), // DEMON_SLAYER
		new Quest("Doric's Quest", 17, 16, 1, 31, -1, 0, 1, 100), // DORICS_QUEST
		new Quest("Dragon Slayer", 18, 17, 2, 176, -1, 0, 1, 10), // DRAGON_SLAYER
		new Quest("Ernest the Chicken", 19, 18, 4, 32, -1, 0, 1, 3), // ERNEST_THE_CHICKEN
		new Quest("Imp Catcher", 21, 20, 1, 160, -1, 0, 1, 2), // IMP_CATCHER
		new Quest("The Knight's Sword", 22, 21, 1, 122, -1, 0, 1, 7), // THE_KNIGHTS_SWORD
		new Quest("Pirate's Treasure", 23, 22, 2, 71, -1, 0, 1, 4), // PIRATES_TREASURE
		new Quest("Prince Ali Rescue", 24, 23, 3, 273, -1, 0, 1, 110), // PRINCE_ALI_RESCUE
		new Quest("The Restless Ghost", 25, 24, 1, 107, -1, 0, 4, 5), // THE_RESTLESS_GHOST
		new Quest("Romeo & Juliet", 26, 25, 5, 144, -1, 0, 1, 100), // ROMEO_JULIET
		new Quest("Rune Mysteries", 27, 26, 1, 63, -1, 0, 1, 6), // RUNE_MYSTERIES
		new Quest("Sheep Shearer", 28, 27, 1, 179, -1, 0, 20, 21), // SHEEP_SHEARER
		new Quest("Shield of Arrav", 29, 28, 1, 145, -1, 0, 1, 7), // SHIELD_OF_ARRAV
		new Quest("Vampire Slayer", 30, 29, 3, 178, -1, 0, 1, 3), // VAMPIRE_SLAYER
		new Quest("Witch's Potion", 31, 30, 1, 67, -1, 0, 1, 3), // WITCHS_POTION
		new Quest("Big Chompy Bird Hunting", 35, 34, 2, 293, -1, 0, 1, 65), // BIG_CHOMPY_BIRD_HUNTING
		new Quest("Clock Tower", 38, 37, 1, 10, -1, 0, 1, 8), // CLOCK_TOWER
		new Quest("Zogre Flesh Eaters", 40, 39, 1, 455, 487, 0, 1, 13), // ZOGRE_FLESH_EATERS
		new Quest("Creature of Fenkenstrain", 41, 40, 2, 399, -1, 0, 1, 8), // CREATURE_OF_FENKENSTRAIN
		new Quest("Death Plateau", 44, 43, 1, 314, -1, 0, 1, 80), // DEATH_PLATEAU
		new Quest("Desert Treasure", 45, 44, 3, 440, 358, 0, 1, 15), // DESERT_TREASURE
		new Quest("The Dig Site", 47, 46, 2, 131, -1, 0, 1, 9), // THE_DIG_SITE
		new Quest("Druidic Ritual", 48, 47, 4, 80, -1, 0, 3, 4), // DRUIDIC_RITUAL
		new Quest("Elemental Workshop II", 53, 52, 1, 2639, -1, 0, 1, 11), // ELEMENTAL_WORKSHOP_II
		new Quest("Family Crest", 59, 58, 1, 148, -1, 0, 1, 11), // FAMILY_CREST
		new Quest("Fight Arena", 61, 60, 2, 17, -1, 0, 1, 14), // FIGHT_ARENA
		new Quest("Fishing Contest", 62, 61, 1, 11, -1, 0, 1, 5), // FISHING_CONTEST
		new Quest("The Fremennik Trials", 64, 63, 3, 347, -1, 0, 1, 10), // THE_FREMENNIK_TRIALS
		new Quest("Waterfall Quest", 65, 64, 1, 65, -1, 0, 1, 10), // WATERFALL_QUEST
		new Quest("Garden of Tranquility", 66, 65, 2, 553, 961, 0, 1, 60), // GARDEN_OF_TRANQUILITY
		new Quest("Gertrude's Cat", 67, 66, 1, 180, -1, 0, 1, 100), // GERTRUDES_CAT
		new Quest("The Golem", 70, 69, 1, 437, 346, 0, 1, 10), // THE_GOLEM
		new Quest("The Grand Tree", 71, 70, 5, 150, -1, 0, 1, 160), // THE_GRAND_TREE
		new Quest("The Hand in the Sand", 72, 71, 1, 0, 1527, 0, 1, 160), // THE_HAND_IN_THE_SAND
		new Quest("Haunted Mine", 73, 72, 2, 382, -1, 0, 1, 11), // HAUNTED_MINE
		new Quest("Hazeel Cult", 74, 73, 1, 223, -1, 0, 1, 9), // HAZEEL_CULT
		new Quest("Heroes' Quest", 75, 74, 1, 188, -1, 0, 1, 15), // HEROES_QUEST
		new Quest("Horror from the Deep", 77, 76, 2, 34, -1, 0, 1, 10), // HORROR_FROM_THE_DEEP
		new Quest("Jungle Potion", 81, 80, 1, 175, -1, 0, 1, 12), // JUNGLE_POTION
		new Quest("Lost City", 83, 82, 3, 147, -1, 0, 1, 6), // LOST_CITY
		new Quest("Merlin's Crystal", 87, 86, 6, 14, -1, 0, 1, 7), // MERLINS_CRYSTAL
		new Quest("Monk's Friend", 89, 88, 1, 30, -1, 0, 1, 80), // MONKS_FRIEND
		new Quest("Murder Mystery", 93, 92, 3, 192, -1, 0, 1, 2), // MURDER_MYSTERY
		new Quest("Nature Spirit", 95, 94, 2, 307, -1, 0, 1, 110), // NATURE_SPIRIT
		new Quest("Observatory Quest", 96, 95, 2, 112, -1, 0, 1, 7), // OBSERVATORY_QUEST
		new Quest("Plague City", 98, 97, 1, 165, -1, 0, 1, 29), // PLAGUE_CITY
		new Quest("Priest in Peril", 99, 98, 1, 302, -1, 0, 1, 100), // PRIEST_IN_PERIL
		new Quest("Rag and Bone Man", 100, 99, 2, 714, -1, 0, 1, 4), // RAG_AND_BONE_MAN
		new Quest("Recruitment Drive", 103, 102, 1, 496, -1, 0, 1, 2), // RECRUITMENT_DRIVE
		new Quest("Roving Elves", 105, 104, 1, 402, -1, 0, 1, 6), // ROVING_ELVES
		new Quest("Scorpion Catcher", 108, 107, 1, 76, -1, 0, 1, 6), // SCORPION_CATCHER
		new Quest("Sea Slug", 109, 108, 1, 159, -1, 0, 1, 12), // SEA_SLUG
		new Quest("Sheep Herder", 113, 112, 4, 60, -1, 0, 1, 3), // SHEEP_HERDER
		new Quest("A Soul's Bane", 115, 114, 1, 709, -1, 0, 1, 1261), // A_SOULS_BANE
		new Quest("Tears of Guthix", 120, 119, 1, 449, 451, 0, 1, 2), // TEARS_OF_GUTHIX
		new Quest("Temple of Ikov", 121, 120, 1, 26, -1, 0, 1, 80), // TEMPLE_OF_IKOV
		new Quest("The Tourist Trap", 123, 122, 2, 197, -1, 0, 1, 30), // THE_TOURIST_TRAP
		new Quest("Witch's House", 124, 123, 4, 226, -1, 0, 1, 7), // WITCHS_HOUSE
		new Quest("Tree Gnome Village", 125, 124, 2, 111, -1, 0, 1, 9), // TREE_GNOME_VILLAGE
		new Quest("Tribal Totem", 126, 125, 1, 200, -1, 0, 1, 5), // TRIBAL_TOTEM
		new Quest("Troll Stronghold", 128, 127, 1, 317, -1, 0, 1, 50), // TROLL_STRONGHOLD
		new Quest("All Fired Up", 157, 156, 1, 1282, 5133, 0, 1, 90), // ALL_FIRED_UP
		new Quest("While Guthix Sleeps", 161, 160, 5, 5491, -1, 0, 1, 900), // WHILE_GUTHIX_SLEEPS
	};

	private QuestData()
	{
	}

	public static Quest forIndex(int index)
	{
		for (Quest quest : QUESTS)
		{
			if (quest.index == index)
			{
				return quest;
			}
		}
		return null;
	}
}
