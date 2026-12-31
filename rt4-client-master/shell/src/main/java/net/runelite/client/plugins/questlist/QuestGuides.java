/*
 * 9Lite quest guide data (not RuneLite code).
 *
 * One text file per quest, in resources/net/runelite/client/plugins/questlist/
 * guides/. The format is documented in docs/QUEST_HELPER_PLAN.md: a title, an
 * optional start tile, requirements, then steps with their items and place.
 * The parser is strict so a typo in a file fails the self test instead of
 * showing a wrong step in game.
 *
 * The step text follows 2009scape's own quest classes. The Quest Helper plugin
 * (BSD-2-Clause) was reviewed for the shape of the feature; no code or text
 * from it is copied.
 */
package net.runelite.client.plugins.questlist;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import rt4.BankPlaceholders;
import rt4.Component;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.InventoryBounds;
import rt4.ObjType;
import rt4.ObjTypeList;

public final class QuestGuides
{
	public static final String DIR = "/net/runelite/client/plugins/questlist/guides/";

	/** One step of a guide. */
	public static final class Step
	{
		public final String text;
		public final List<String> items;
		public final int x;
		public final int y;
		public final int plane;
		public final boolean hasPlace;
		/** The watched value that means this step is the one to do, or -1. */
		public final int stage;
		/**
		 * Step 570: a phrase of the quest journal's own line for this step, lower case,
		 * or "". The journal is the server's prose for the quest's inner stage, so it
		 * names steps the quest's varp cannot - but it is only on screen while the
		 * sheet is open, which is why it is a second signal and not the first.
		 */
		public final String line;
		/**
		 * Step 920: the person this step talks to, or "". A person walks about, so the
		 * quest marker follows the npc with this name in the loaded scene instead of
		 * standing on the step's own tile.
		 */
		public final String npc;
		/** Optional section heading for the step list ("Getting started" ...). */
		public final String section;
		/** The count line ("20 Wool" -> 20 and "Wool"), or 0/"" when the step has none. */
		public final int countAmount;
		public final String countItem;
		/** The until value (varp/varbit=value) that ends the step, or -1. */
		public final int untilVarp;
		public final int untilVarbit;
		public final int untilValue;

		Step(String text, List<String> items, int x, int y, int plane, boolean hasPlace, int stage, String line, String npc,
			String section, int countAmount, String countItem, int untilVarp, int untilVarbit, int untilValue)
		{
			this.text = text;
			this.items = Collections.unmodifiableList(new ArrayList<>(items));
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.hasPlace = hasPlace;
			this.stage = stage;
			this.line = line == null ? "" : line;
			this.npc = npc == null ? "" : npc;
			this.section = section == null ? "" : section;
			this.countAmount = countAmount;
			this.countItem = countItem == null ? "" : countItem;
			this.untilVarp = untilVarp;
			this.untilVarbit = untilVarbit;
			this.untilValue = untilValue;
		}
	}

	/** One quest's guide. */
	public static final class Guide
	{
		public final String quest;
		public final int startX;
		public final int startY;
		public final int startPlane;
		public final boolean hasStart;
		public final String requirements;
		/** Structured quest requirements (skills, quests, points), one per line. */
		public final List<String> generalRequirements;
		/** Quest items needed, written "6 Clay" or "Bucket of milk". */
		public final List<String> requiredItems;
		/** General recommendations, one per line. */
		public final List<String> recommended;
		/** Recommended items, written "3 Coins" or "Amulet of ghostspeak". */
		public final List<String> recommendedItems;
		/** Enemies the player has to defeat. */
		public final List<String> enemies;
		/** Rewards, one per line. */
		public final List<String> rewards;
		/** Extra notes for the quest overview. */
		public final String notes;
		public final List<Step> steps;
		/** The varp the stages are read from, or -1. */
		public final int watchVarp;
		/** The varbit the stages are read from, or -1. */
		public final int watchVarbit;

		Guide(String quest, int startX, int startY, int startPlane, boolean hasStart,
			String requirements, List<String> generalRequirements, List<String> requiredItems,
			List<String> recommended, List<String> recommendedItems, List<String> enemies,
			List<String> rewards, String notes, List<Step> steps, int watchVarp, int watchVarbit)
		{
			this.quest = quest;
			this.startX = startX;
			this.startY = startY;
			this.startPlane = startPlane;
			this.hasStart = hasStart;
			this.requirements = requirements;
			this.generalRequirements = Collections.unmodifiableList(new ArrayList<>(generalRequirements));
			this.requiredItems = Collections.unmodifiableList(new ArrayList<>(requiredItems));
			this.recommended = Collections.unmodifiableList(new ArrayList<>(recommended));
			this.recommendedItems = Collections.unmodifiableList(new ArrayList<>(recommendedItems));
			this.enemies = Collections.unmodifiableList(new ArrayList<>(enemies));
			this.rewards = Collections.unmodifiableList(new ArrayList<>(rewards));
			this.notes = notes == null ? "" : notes;
			this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
			this.watchVarp = watchVarp;
			this.watchVarbit = watchVarbit;
		}

		/** Whether any step names a server value. */
		public boolean hasStages()
		{
			for (Step step : steps)
			{
				if (step.stage >= 0)
				{
					return true;
				}
			}
			return false;
		}

		/** The step the watched value names, or -1 when it names none. */
		public int stepForStage(int value)
		{
			for (int i = 0; i < steps.size(); i++)
			{
				if (steps.get(i).stage == value)
				{
					return i;
				}
			}
			return -1;
		}

		/** Whether any step names a journal phrase, which is how a plain quest advances. */
		public boolean hasJournalLines()
		{
			for (Step step : steps)
			{
				if (!step.line.isEmpty())
				{
					return true;
				}
			}
			return false;
		}

		/**
		 * The furthest step the journal's own words name. A step's phrase on a to-do
		 * line means that step is the one to do; on a crossed-out line it means the
		 * step is done, so the next one is. -1 when no phrase matches.
		 */
		public int stepForJournal(List<String> toDo, List<String> struck)
		{
			// Step 609: the server writes "QUEST COMPLETE!" as the whole to-do list when a
			// quest is finished, and the quest value does not always say so (a stage set by
			// command left it on "in progress" while the sheet already said complete). The
			// sheet's own word wins: the guide's end, which is how a finished quest reads.
			if (holds(toDo, "quest complete"))
			{
				return steps.size();
			}
			int best = -1;
			for (int i = 0; i < steps.size(); i++)
			{
				final String phrase = steps.get(i).line;
				if (phrase.isEmpty())
				{
					continue;
				}
				if (holds(toDo, phrase) && i > best)
				{
					best = i;
				}
				// A crossed-out line that names this step pushes to the next one, but
				// never past the end of the guide.
				if (holds(struck, phrase) && i + 1 < steps.size() && i + 1 > best)
				{
					best = i + 1;
				}
			}
			return best;
		}

		/**
		 * True when one of the lines contains the phrase, ignoring case. Step 608: the
		 * server splits a sentence at its own breaks, and a phrase can span two of them -
		 * the live sheet read "I should go and search the | Wizard's Tower South West of",
		 * which never matched "...search the Wizard's Tower" - so the lines joined in order
		 * are tested as well.
		 */
		private static boolean holds(List<String> lines, String phrase)
		{
			if (lines == null || phrase == null || phrase.isEmpty())
			{
				return false;
			}
			final String wanted = folded(phrase);
			final StringBuilder joined = new StringBuilder();
			for (String line : lines)
			{
				if (line == null)
				{
					continue;
				}
				final String one = folded(line);
				if (one.contains(wanted))
				{
					return true;
				}
				if (joined.length() > 0)
				{
					joined.append(' ');
				}
				joined.append(one);
			}
			return joined.indexOf(wanted) >= 0;
		}

		/** Lower case, with every run of whitespace as one space. */
		private static String folded(String text)
		{
			return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
		}
	}

	private static final Map<String, Guide> GUIDES = new LinkedHashMap<>();
	private static final List<String> PROBLEMS = new ArrayList<>();
	private static boolean loaded;

	private static final Map<String, Integer> ITEM_IDS_BY_NAME = new java.util.HashMap<>();

	private QuestGuides()
	{
	}

	/** Loads every guide once. Failures are kept in {@link #problems()}. */
	public static synchronized void load()
	{
		if (loaded)
		{
			return;
		}
		loaded = true;
		final List<String> names = new ArrayList<>();
		try (BufferedReader index = reader("index.txt"))
		{
			if (index == null)
			{
				PROBLEMS.add("guides/index.txt is missing");
				return;
			}
			String line;
			int number = 0;
			while ((line = index.readLine()) != null)
			{
				number++;
				final String name = line.trim();
				if (name.isEmpty() || name.startsWith("#"))
				{
					continue;
				}
				names.add(name);
			}
			if (names.isEmpty())
			{
				PROBLEMS.add("guides/index.txt lists no quests");
			}
		}
		catch (IOException e)
		{
			PROBLEMS.add("guides/index.txt: " + e);
			return;
		}
		for (String name : names)
		{
			try (BufferedReader in = reader(name + ".txt"))
			{
				if (in == null)
				{
					PROBLEMS.add(name + ": file is missing");
					continue;
				}
				final Guide guide = parse(name, in);
				GUIDES.put(guide.quest, guide);
			}
			catch (IOException e)
			{
				PROBLEMS.add(name + ": " + e.getMessage());
			}
			catch (IllegalArgumentException e)
			{
				PROBLEMS.add(name + ": " + e.getMessage());
			}
		}
	}

	private static BufferedReader reader(String file) throws IOException
	{
		final InputStream in = QuestGuides.class.getResourceAsStream(DIR + file);
		return in == null ? null : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
	}

	/**
	 * Reads one guide. The first line must be "# Name"; a step may end with
	 * "---", and a new "step:" also closes the previous one, so a forgotten
	 * separator does not swallow the step.
	 */
	static Guide parse(String expectedName, BufferedReader in) throws IOException
	{
		String line = in.readLine();
		if (line == null)
		{
			throw new IllegalArgumentException("the file is empty");
		}
		line = line.trim();
		if (!line.startsWith("#"))
		{
			throw new IllegalArgumentException("the first line must be \"# " + expectedName + "\"");
		}
		final String title = line.substring(1).trim();
		if (!title.equals(expectedName))
		{
			throw new IllegalArgumentException("the title is \"" + title + "\", not \"" + expectedName + "\"");
		}

		int startX = 0;
		int startY = 0;
		int startPlane = 0;
		boolean hasStart = false;
		int watchVarp = -1;
		int watchVarbit = -1;
		String requirements = "";
		final List<String> generalRequirements = new ArrayList<>();
		final List<String> requiredItems = new ArrayList<>();
		final List<String> recommended = new ArrayList<>();
		final List<String> recommendedItems = new ArrayList<>();
		final List<String> enemies = new ArrayList<>();
		final List<String> rewards = new ArrayList<>();
		final StringBuilder notes = new StringBuilder();
		final List<Step> steps = new ArrayList<>();

		String text = null;
		List<String> items = new ArrayList<>();
		int x = 0;
		int y = 0;
		int plane = 0;
		boolean hasPlace = false;
		int stage = -1;
		String stepLine = "";
		String npc = "";
		String section = "";
		int countAmount = 0;
		String countItem = "";
		int untilVarp = -1;
		int untilVarbit = -1;
		int untilValue = -1;

		int number = 1;
		while ((line = in.readLine()) != null)
		{
			number++;
			final String raw = line.trim();
			if (raw.isEmpty())
			{
				continue;
			}
			if (raw.startsWith("#"))
			{
				continue;
			}
			if (raw.equals("---"))
			{
				if (text != null)
				{
					steps.add(new Step(text, items, x, y, plane, hasPlace, stage, stepLine, npc,
						section, countAmount, countItem, untilVarp, untilVarbit, untilValue));
					text = null;
					items = new ArrayList<>();
					hasPlace = false;
					stage = -1;
					stepLine = "";
					npc = "";
					countAmount = 0;
					countItem = "";
					untilVarp = -1;
					untilVarbit = -1;
					untilValue = -1;
				}
				continue;
			}
			final int colon = raw.indexOf(':');
			if (colon < 0)
			{
				throw new IllegalArgumentException("line " + number + " has no key: " + raw);
			}
			final String key = raw.substring(0, colon).trim().toLowerCase(Locale.ROOT);
			final String value = raw.substring(colon + 1).trim();
			switch (key)
			{
				case "start":
				{
					final int[] tile = tile(value, number);
					startX = tile[0];
					startY = tile[1];
					startPlane = tile[2];
					hasStart = true;
					break;
				}
				case "requirements":
					requirements = value.equalsIgnoreCase("none") ? "" : value;
					break;
				case "requirement":
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty requirement");
					}
					generalRequirements.add(value);
					break;
				case "required-item":
					if (value.isEmpty() || value.equalsIgnoreCase("none"))
					{
						throw new IllegalArgumentException("line " + number + " has an empty required-item");
					}
					requiredItems.add(value);
					break;
				case "recommended":
					if (value.isEmpty() || value.equalsIgnoreCase("none"))
					{
						throw new IllegalArgumentException("line " + number + " has an empty recommended");
					}
					recommended.add(value);
					break;
				case "recommended-item":
					if (value.isEmpty() || value.equalsIgnoreCase("none"))
					{
						throw new IllegalArgumentException("line " + number + " has an empty recommended-item");
					}
					recommendedItems.add(value);
					break;
				case "enemy":
					if (value.isEmpty() || value.equalsIgnoreCase("none"))
					{
						throw new IllegalArgumentException("line " + number + " has an empty enemy");
					}
					enemies.add(value);
					break;
				case "reward":
					if (value.isEmpty() || value.equalsIgnoreCase("none"))
					{
						throw new IllegalArgumentException("line " + number + " has an empty reward");
					}
					rewards.add(value);
					break;
				case "notes":
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has empty notes");
					}
					if (notes.length() > 0)
					{
						notes.append('\n');
					}
					notes.append(value);
					break;
				case "section":
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty section");
					}
					section = value;
					break;
				case "step":
					if (text != null)
					{
						steps.add(new Step(text, items, x, y, plane, hasPlace, stage, stepLine, npc,
							section, countAmount, countItem, untilVarp, untilVarbit, untilValue));
						items = new ArrayList<>();
						hasPlace = false;
						stage = -1;
						stepLine = "";
						npc = "";
						countAmount = 0;
						countItem = "";
						untilVarp = -1;
						untilVarbit = -1;
						untilValue = -1;
					}
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty step");
					}
					text = value;
					break;
				case "option":
					// Step 564: the word of the thing's own option to click, for a step whose
					// first option is not the one meant (a ladder offers Climb-up and Climb-down).
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty option");
					}
					break;
				case "use":
					// Step 927: the item the bot uses on the step's scenery object (Grain on
					// the Hopper, Empty pot on the Flour bin).
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty use");
					}
					break;
				case "pick":
					// Step 927: the dialogue option numbers, one per menu in the talk.
					if (!value.matches("\\d+(\\s*,\\s*\\d+)*"))
					{
						throw new IllegalArgumentException("line " + number + ": pick is a number or a comma list");
					}
					for (String part : value.split(","))
					{
						final int pick = Integer.parseInt(part.trim());
						if (pick < 1 || pick > 5)
						{
							throw new IllegalArgumentException("line " + number + ": pick must be 1 to 5");
						}
					}
					break;
				case "until":
					// Step 927: the varp or varbit value that ends an object step (the hopper
					// controls set varp 695 to 1; the scenery itself does not change).
					if (!value.matches("(?i)(varp|varbit)\\s+\\d+\\s*=\\s*\\d+"))
					{
						throw new IllegalArgumentException("line " + number + ": until is \"varp N=V\" or \"varbit N=V\"");
					}
					if (text == null)
					{
						throw new IllegalArgumentException("line " + number + ": until comes before its step");
					}
					final String[] untilParts = value.trim().split("\\s+|=");
					final int untilId = Integer.parseInt(untilParts[1]);
					untilValue = Integer.parseInt(untilParts[untilParts.length - 1]);
					if (untilParts[0].equalsIgnoreCase("varbit"))
					{
						untilVarbit = untilId;
					}
					else
					{
						untilVarp = untilId;
					}
					break;
				case "gives":
					// Step 563: the items a step hands over. The bot reads it, so a talk that
					// gives an amulet is done when the amulet is in hand; the panel shows the
					// step's own words, so it needs no more than a check that the line is there.
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty gives");
					}
					break;
				case "take":
					// Step 922: a ground item the bot picks up at the step's tile (the shears
					// on Fred's table). The bot reads it; the panel shows the step's words.
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty take");
					}
					break;
				case "count":
					// Step 922: how many of an item the bag must hold for the step to end,
					// written "20 Wool". The bot reads it, and the panel can auto-advance
					// when the backpack really holds that many.
					if (!value.matches("\\d+\\s+.+"))
					{
						throw new IllegalArgumentException("line " + number + ": count is \"N Item\"");
					}
					if (text == null)
					{
						throw new IllegalArgumentException("line " + number + ": count comes before its step");
					}
					final String[] countParts = value.split("\\s+", 2);
					countAmount = Integer.parseInt(countParts[0]);
					countItem = countParts[1].trim();
					break;
				case "object":
					// Step 563: the thing a step uses. The bot reads it, so a step that names a
					// coffin or an altar is clicked instead of talked to; the panel shows the
					// step's own words, so it needs no more than a check that the name is there.
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty object");
					}
					break;
				case "npc":
					// Step 562: the person a step talks to. The bot reads it, so a step that names
					// someone is walked to that person where he stands; step 920 keeps the name so
					// the quest marker follows that npc in the world too.
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty npc");
					}
					npc = value;
					break;
				case "items":
					items = new ArrayList<>();
					if (!value.isEmpty() && !value.equalsIgnoreCase("none"))
					{
						for (String item : value.split(","))
						{
							final String name = item.trim();
							if (!name.isEmpty())
							{
								items.add(name);
							}
						}
					}
					break;
				case "at":
				{
					final int[] tile = tile(value, number);
					x = tile[0];
					y = tile[1];
					plane = tile[2];
					hasPlace = true;
					break;
				}
				case "stand":
				{
					// Step 922: the exact tile the bot stands on before clicking the object
					// (the north side of the Lumbridge spinning wheel). The bot reads it; the
					// panel shows the step's own words, so only the tile is checked.
					tile(value, number);
					break;
				}
				case "watch":
				{
					final String[] parts = value.split("\\s+");
					if (parts.length != 2
						|| (!parts[0].equalsIgnoreCase("varp") && !parts[0].equalsIgnoreCase("varbit")))
					{
						throw new IllegalArgumentException("line " + number + ": watch is \"varp N\" or \"varbit N\"");
					}
					final int id;
					try
					{
						id = Integer.parseInt(parts[1]);
					}
					catch (NumberFormatException e)
					{
						throw new IllegalArgumentException("line " + number + ": the watched id is not a number");
					}
					if (id < 0)
					{
						throw new IllegalArgumentException("line " + number + ": the watched id is negative");
					}
					if (watchVarp >= 0 || watchVarbit >= 0)
					{
						throw new IllegalArgumentException("line " + number + ": only one watch line is allowed");
					}
					if (parts[0].equalsIgnoreCase("varbit"))
					{
						watchVarbit = id;
					}
					else
					{
						watchVarp = id;
					}
					break;
				}
				case "line":
					// Step 570: a phrase from the quest journal's own line for this step. The
					// panel matches it against the sheet's to-do and crossed-out lines.
					if (text == null)
					{
						throw new IllegalArgumentException("line " + number + ": line comes before its step");
					}
					if (value.length() < 8)
					{
						throw new IllegalArgumentException("line " + number + ": the journal phrase is too short");
					}
					stepLine = value.toLowerCase(Locale.ROOT);
					break;
				case "stage":
					if (text == null)
					{
						throw new IllegalArgumentException("line " + number + ": stage comes before its step");
					}
					try
					{
						stage = Integer.parseInt(value);
					}
					catch (NumberFormatException e)
					{
						throw new IllegalArgumentException("line " + number + ": the stage is not a number");
					}
					if (stage < 0)
					{
						throw new IllegalArgumentException("line " + number + ": the stage is negative");
					}
					break;
				default:
					throw new IllegalArgumentException("line " + number + " has an unknown key: " + key);
			}
		}
		if (text != null)
		{
			steps.add(new Step(text, items, x, y, plane, hasPlace, stage, stepLine, npc,
				section, countAmount, countItem, untilVarp, untilVarbit, untilValue));
		}
		if (steps.size() < 3)
		{
			throw new IllegalArgumentException("only " + steps.size() + " steps; a guide needs at least 3");
		}
		// A stage value names exactly one step, or the auto-advance could not pick.
		final Set<Integer> seen = new HashSet<>();
		boolean staged = false;
		for (Step step : steps)
		{
			if (step.stage < 0)
			{
				continue;
			}
			staged = true;
			if (!seen.add(step.stage))
			{
				throw new IllegalArgumentException("the stage " + step.stage + " is on two steps");
			}
		}
		if (!staged && (watchVarp >= 0 || watchVarbit >= 0))
		{
			throw new IllegalArgumentException("a watch line needs at least one stage");
		}
		// Step 571: a journal phrase names one step. Two steps with the same words would
		// always pick the later one and skip the earlier, so the file is wrong.
		final Set<String> lines = new HashSet<>();
		for (Step step : steps)
		{
			if (!step.line.isEmpty() && !lines.add(step.line))
			{
				throw new IllegalArgumentException("the journal phrase \"" + step.line
					+ "\" is on two steps");
			}
		}
		return new Guide(expectedName, startX, startY, startPlane, hasStart, requirements,
			generalRequirements, requiredItems, recommended, recommendedItems, enemies, rewards,
			notes.toString(), steps, watchVarp, watchVarbit);
	}

	private static int[] tile(String value, int line) throws IOException
	{
		final String[] parts = value.split(",");
		if (parts.length != 3)
		{
			throw new IOException("line " + line + ": a tile is x,y,plane");
		}
		try
		{
			return new int[] {Integer.parseInt(parts[0].trim()),
				Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim())};
		}
		catch (NumberFormatException e)
		{
			throw new IOException("line " + line + ": a tile is three numbers");
		}
	}

	public static Guide of(String quest)
	{
		load();
		return quest == null ? null : GUIDES.get(quest);
	}

	public static boolean has(String quest)
	{
		return of(quest) != null;
	}

	public static int count()
	{
		load();
		return GUIDES.size();
	}

	public static List<String> names()
	{
		load();
		return new ArrayList<>(GUIDES.keySet());
	}

	/** What the loader could not read; empty when every file is good. */
	public static List<String> problems()
	{
		load();
		return Collections.unmodifiableList(new ArrayList<>(PROBLEMS));
	}

	// ---- saved progress, "Quest=step;Quest=step" ----

	public static Map<String, Integer> parse(String config)
	{
		final Map<String, Integer> out = new LinkedHashMap<>();
		if (config == null)
		{
			return out;
		}
		for (String part : config.split(";"))
		{
			final int equals = part.indexOf('=');
			if (equals <= 0)
			{
				continue;
			}
			final String quest = part.substring(0, equals).trim();
			try
			{
				out.put(quest, Math.max(0, Integer.parseInt(part.substring(equals + 1).trim())));
			}
			catch (NumberFormatException e)
			{
				// A damaged entry is dropped; the rest of the file still reads.
			}
		}
		return out;
	}

	public static String format(Map<String, Integer> progress)
	{
		final List<String> quests = new ArrayList<>(progress.keySet());
		Collections.sort(quests);
		final StringBuilder out = new StringBuilder();
		for (String quest : quests)
		{
			if (out.length() > 0)
			{
				out.append(';');
			}
			out.append(quest).append('=').append(Math.max(0, progress.get(quest)));
		}
		return out.toString();
	}

	public static int current(String config, String quest)
	{
		final Integer step = parse(config).get(quest);
		return step == null ? 0 : step;
	}

	/** The saved step, clamped to the guide's length, as a new config string. */
	public static String withStep(String config, String quest, int step)
	{
		final Map<String, Integer> progress = parse(config);
		final Guide guide = of(quest);
		final int last = guide == null ? 0 : guide.steps.size();
		progress.put(quest, Math.max(0, Math.min(step, last)));
		return format(progress);
	}

	// ---- items ----

	/**
	 * "Egg (have), Pot of flour (bank), Rope (missing)". The carried and banked
	 * sets are lower case; names that the cache cannot resolve are shown as they
	 * are written in the guide. Keeping this overload for callers with no bank.
	 */
	public static String itemLine(List<String> items, Set<String> carried)
	{
		return itemLine(items, carried, Collections.<String>emptySet());
	}

	/** Like {@link #itemLine(List, Set)}, with the items held in the bank too. */
	public static String itemLine(List<String> items, Set<String> carried, Set<String> banked)
	{
		if (items == null || items.isEmpty())
		{
			return "";
		}
		final StringBuilder out = new StringBuilder();
		for (String item : items)
		{
			if (out.length() > 0)
			{
				out.append(", ");
			}
			final String key = item.toLowerCase(Locale.ROOT);
			out.append(item).append(carried.contains(key) ? " (have)"
				: banked.contains(key) ? " (bank)" : " (missing)");
		}
		return out.toString();
	}

	/** The item names in the backpack, lower case. */
	public static Set<String> carriedNames()
	{
		final Set<String> names = new LinkedHashSet<>();
		final Component inventory = InventoryBounds.component(
			InventoryBounds.INVENTORY_INTERFACE, InventoryBounds.INVENTORY_COMPONENT);
		if (inventory == null || inventory.objTypes == null)
		{
			return names;
		}
		for (int raw : inventory.objTypes)
		{
			if (raw <= 0)
			{
				continue;
			}
			final ObjType type = ObjTypeList.get(raw - 1);
			if (type != null && type.name != null)
			{
				names.add(type.name.toString().toLowerCase(Locale.ROOT));
			}
		}
		return names;
	}

	/** The item names in the backpack with their stack counts, lower case. */
	public static Map<String, Integer> carriedCounts()
	{
		final Map<String, Integer> counts = new LinkedHashMap<>();
		final Component inventory = InventoryBounds.component(
			InventoryBounds.INVENTORY_INTERFACE, InventoryBounds.INVENTORY_COMPONENT);
		if (inventory == null || inventory.objTypes == null)
		{
			return counts;
		}
		for (int i = 0; i < inventory.objTypes.length; i++)
		{
			final int raw = inventory.objTypes[i];
			if (raw <= 0)
			{
				continue;
			}
			final ObjType type = ObjTypeList.get(raw - 1);
			if (type == null || type.name == null)
			{
				continue;
			}
			final int amount = inventory.objCounts != null && i < inventory.objCounts.length
				&& inventory.objCounts[i] > 0 ? inventory.objCounts[i] : 1;
			counts.merge(type.name.toString().toLowerCase(Locale.ROOT), amount, Integer::sum);
		}
		return counts;
	}

	/** Bank item names seen while the bank was open; the server clears container 95 on close. */
	private static Set<String> rememberedBankNames = Collections.emptySet();
	private static Map<String, Integer> rememberedBankCounts = Collections.emptyMap();

	/** Drops the remembered bank contents, so a logout or account switch cannot show stale items. */
	public static void clearBankNames()
	{
		rememberedBankNames = Collections.emptySet();
		rememberedBankCounts = Collections.emptyMap();
	}

	/** The item names in the bank with their stack counts, lower case. */
	public static Map<String, Integer> bankCounts()
	{
		final Map<String, Integer> counts = new LinkedHashMap<>();
		if (rt4.client.gameState != 30)
		{
			return rememberedBankCounts;
		}
		try
		{
			final Inv bank = (Inv) Inv.objectContainerCache.get(BankPlaceholders.BANK_CONTAINER);
			if (bank == null || bank.objectIds == null || bank.objectStackSizes == null)
			{
				return rememberedBankCounts;
			}
			for (int i = 0; i < bank.objectIds.length; i++)
			{
				final int raw = bank.objectIds[i];
				if (raw < 0 || i >= bank.objectStackSizes.length || bank.objectStackSizes[i] <= 0)
				{
					continue;
				}
				final ObjType type = ObjTypeList.get(raw);
				if (type != null && type.name != null)
				{
					counts.merge(type.name.toString().toLowerCase(Locale.ROOT), bank.objectStackSizes[i], Integer::sum);
				}
			}
			if (InterfaceList.getComponent(BankPlaceholders.BANK_MENU_COMPONENT_ID) != null
				|| !counts.isEmpty())
			{
				rememberedBankCounts = Collections.unmodifiableMap(new LinkedHashMap<>(counts));
				return rememberedBankCounts;
			}
		}
		catch (RuntimeException ignored)
		{
			// The bank table may not be loaded yet.
		}
		return rememberedBankCounts;
	}

	/** The item name of a requirement line like "6 Clay" -> "Clay". */
	public static String itemNameOf(String spec)
	{
		if (spec == null)
		{
			return "";
		}
		final java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("^\\s*(\\d+)\\s+(.+)$").matcher(spec);
		return matcher.matches() ? matcher.group(2).trim() : spec.trim();
	}

	/** The amount of a requirement line like "6 Clay" -> 6, or 1 when no number is written. */
	public static int itemAmountOf(String spec)
	{
		if (spec == null)
		{
			return 1;
		}
		final java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("^\\s*(\\d+)\\s+(.+)$").matcher(spec);
		return matcher.matches() ? Integer.parseInt(matcher.group(1)) : 1;
	}

	/** 2 = enough carried, 1 = enough carried plus bank, 0 = missing. */
	public static int itemState(String spec, Map<String, Integer> carried, Map<String, Integer> banked)
	{
		final String key = itemNameOf(spec).toLowerCase(Locale.ROOT);
		final int amount = itemAmountOf(spec);
		final int have = carried == null ? 0 : carried.getOrDefault(key, 0);
		if (have >= amount)
		{
			return 2;
		}
		final int stored = banked == null ? 0 : banked.getOrDefault(key, 0);
		return have + stored >= amount ? 1 : 0;
	}

	/** The item names in the bank (raw container 95), lower case. */
	public static Set<String> bankNames()
	{
		final Set<String> names = new LinkedHashSet<>();
		// The client keeps container 95 after logout until the next login resets
		// the session. Do not read it outside the world, or the login screen would
		// put the old account's bank back into the remembered set after a clear.
		if (rt4.client.gameState != 30)
		{
			return rememberedBankNames;
		}
		try
		{
			final Inv bank = (Inv) Inv.objectContainerCache.get(BankPlaceholders.BANK_CONTAINER);
			if (bank == null || bank.objectIds == null || bank.objectStackSizes == null)
			{
				return rememberedBankNames;
			}
			for (int i = 0; i < bank.objectIds.length; i++)
			{
				// Container 95 stores the item id already zero-based (Protocol passes
				// itemId - 1 to Inv.updateContainer), unlike the interface's objTypes.
				final int raw = bank.objectIds[i];
				if (raw < 0 || i >= bank.objectStackSizes.length || bank.objectStackSizes[i] <= 0)
				{
					continue;
				}
				final ObjType type = ObjTypeList.get(raw);
				if (type != null && type.name != null)
				{
					names.add(type.name.toString().toLowerCase(Locale.ROOT));
				}
			}
			// Only update the remembered set while the bank interface is open, so
			// closing the bank keeps the last known contents instead of clearing them.
			if (InterfaceList.getComponent(BankPlaceholders.BANK_MENU_COMPONENT_ID) != null
				|| !names.isEmpty())
			{
				rememberedBankNames = Collections.unmodifiableSet(new LinkedHashSet<>(names));
				return rememberedBankNames;
			}
		}
		catch (RuntimeException ignored)
		{
			// The bank table may not be loaded yet; an empty set means no bank check.
		}
		return rememberedBankNames;
	}

	/** Resolves a guide's item name through the cache table, like Item Stats does. */
	public static int itemIdByName(String name)
	{
		if (name == null || name.isEmpty())
		{
			return -1;
		}
		if (ITEM_IDS_BY_NAME.isEmpty() && ObjTypeList.archive != null)
		{
			for (int id = 0; id < ObjTypeList.capacity; id++)
			{
				final ObjType type = ObjTypeList.get(id);
				if (type == null || type.name == null || type.certtemplate != -1)
				{
					continue;
				}
				ITEM_IDS_BY_NAME.putIfAbsent(
					type.name.toString().toLowerCase(Locale.ROOT), id);
			}
		}
		return ITEM_IDS_BY_NAME.getOrDefault(name.toLowerCase(Locale.ROOT), -1);
	}
}
