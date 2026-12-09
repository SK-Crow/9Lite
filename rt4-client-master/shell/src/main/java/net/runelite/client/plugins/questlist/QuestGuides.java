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
import rt4.Component;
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

		Step(String text, List<String> items, int x, int y, int plane, boolean hasPlace, int stage)
		{
			this.text = text;
			this.items = Collections.unmodifiableList(new ArrayList<>(items));
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.hasPlace = hasPlace;
			this.stage = stage;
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
		public final List<Step> steps;
		/** The varp the stages are read from, or -1. */
		public final int watchVarp;
		/** The varbit the stages are read from, or -1. */
		public final int watchVarbit;

		Guide(String quest, int startX, int startY, int startPlane, boolean hasStart,
			String requirements, List<Step> steps, int watchVarp, int watchVarbit)
		{
			this.quest = quest;
			this.startX = startX;
			this.startY = startY;
			this.startPlane = startPlane;
			this.hasStart = hasStart;
			this.requirements = requirements;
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
		final List<Step> steps = new ArrayList<>();

		String text = null;
		List<String> items = new ArrayList<>();
		int x = 0;
		int y = 0;
		int plane = 0;
		boolean hasPlace = false;
		int stage = -1;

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
					steps.add(new Step(text, items, x, y, plane, hasPlace, stage));
					text = null;
					items = new ArrayList<>();
					hasPlace = false;
					stage = -1;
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
				case "step":
					if (text != null)
					{
						steps.add(new Step(text, items, x, y, plane, hasPlace, stage));
						items = new ArrayList<>();
						hasPlace = false;
						stage = -1;
					}
					if (value.isEmpty())
					{
						throw new IllegalArgumentException("line " + number + " has an empty step");
					}
					text = value;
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
			steps.add(new Step(text, items, x, y, plane, hasPlace, stage));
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
		return new Guide(expectedName, startX, startY, startPlane, hasStart, requirements, steps,
			watchVarp, watchVarbit);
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
	 * "Egg (have), Pot of flour (missing)". The carried set is lower case; names
	 * that the cache cannot resolve are shown as they are written in the guide.
	 */
	public static String itemLine(List<String> items, Set<String> carried)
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
			out.append(item).append(carried.contains(item.toLowerCase(Locale.ROOT))
				? " (have)" : " (missing)");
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
