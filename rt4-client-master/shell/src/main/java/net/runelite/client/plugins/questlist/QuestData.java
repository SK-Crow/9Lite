/*
 * 9Lite quest table (generated - do not edit).
 *
 * Written by tools/gen_quests.py from 2009scape's own tree: the names come
 * from content/data/Quests.kt and the progress configs from each quest
 * class's super(...) call. Every entry is {varp, varbit or -1, not started, in progress, complete},
 * which is exactly what the server writes when it syncs a quest to the
 * client, so the panel reads the same numbers the quest journal does.
 *
 * 21 of the 149 quests in this server build have a progress config; the
 * rest are dialogue only and are listed by name with no state.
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
			// Everything else is a stage between the two, as the server's
			// own stage numbers are: 1 to 99 while the quest is under way.
			return raw == inProgress || (raw > notStarted && raw < complete && raw > 0)
				? Status.IN_PROGRESS : Status.UNKNOWN;
		}
	}

	public static final Quest[] QUESTS =
	{
		new Quest("Black Knights' Fortress", 14, 13, 3, 130, -1, 0, 1, 4), // BLACK_KNIGHTS_FORTRESS
		new Quest("Demon Slayer", 16, 15, 3, 222, -1, 0, 1, 3), // DEMON_SLAYER
		new Quest("Ernest the Chicken", 19, 18, 4, 32, -1, 0, 1, 3), // ERNEST_THE_CHICKEN
		new Quest("Imp Catcher", 21, 20, 1, 160, -1, 0, 1, 2), // IMP_CATCHER
		new Quest("The Knight's Sword", 22, 21, 1, 122, -1, 0, 1, 7), // THE_KNIGHTS_SWORD
		new Quest("Pirate's Treasure", 23, 22, 2, 71, -1, 0, 1, 4), // PIRATES_TREASURE
		new Quest("Prince Ali Rescue", 24, 23, 3, 273, -1, 0, 1, 110), // PRINCE_ALI_RESCUE
		new Quest("The Restless Ghost", 25, 24, 1, 107, -1, 0, 4, 5), // THE_RESTLESS_GHOST
		new Quest("Romeo & Juliet", 26, 25, 5, 144, -1, 0, 1, 100), // ROMEO_JULIET
		new Quest("Rune Mysteries", 27, 26, 1, 63, -1, 0, 1, 6), // RUNE_MYSTERIES
		new Quest("Shield of Arrav", 29, 28, 1, 145, -1, 0, 1, 7), // SHIELD_OF_ARRAV
		new Quest("Vampire Slayer", 30, 29, 3, 178, -1, 0, 1, 3), // VAMPIRE_SLAYER
		new Quest("Fishing Contest", 62, 61, 1, 11, -1, 0, 1, 5), // FISHING_CONTEST
		new Quest("Gertrude's Cat", 67, 66, 1, 180, -1, 0, 1, 100), // GERTRUDES_CAT
		new Quest("Merlin's Crystal", 87, 86, 6, 14, -1, 0, 1, 7), // MERLINS_CRYSTAL
		new Quest("Priest in Peril", 99, 98, 1, 302, -1, 0, 1, 100), // PRIEST_IN_PERIL
		new Quest("Roving Elves", 105, 104, 1, 402, -1, 0, 1, 6), // ROVING_ELVES
		new Quest("Sheep Herder", 113, 112, 4, 60, -1, 0, 1, 3), // SHEEP_HERDER
		new Quest("A Soul's Bane", 115, 114, 1, 709, -1, 0, 1, 1261), // A_SOULS_BANE
		new Quest("The Tourist Trap", 123, 122, 2, 197, -1, 0, 1, 30), // THE_TOURIST_TRAP
		new Quest("Witch's House", 124, 123, 4, 226, -1, 0, 1, 7), // WITCHS_HOUSE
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
