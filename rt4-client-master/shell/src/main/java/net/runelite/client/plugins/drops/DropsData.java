/*
 * 9Lite NPC drop table (not RuneLite code).
 *
 * The client cache has no drop information at all - an NPC's table lives on the
 * server in Server/data/configs/drop_tables.json - so the table is generated from
 * that file by tools/gen_drops.py and shipped as a resource next to this class.
 * One line per drop, grouped by NPC name:
 *
 *     name|itemId|min|max|oneIn|kind
 *
 * `oneIn` is the chance as one in N (1 for an always drop, 0 when the server's
 * weights give no answer) and `kind` is a (always), m (main table) or c (charm).
 */
package net.runelite.client.plugins.drops;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class DropsData
{
	private static final String RESOURCE = "/net/runelite/client/plugins/drops/drops.txt";

	public enum Kind
	{
		ALWAYS, MAIN, CHARM
	}

	public static final class Drop
	{
		public final int itemId;
		public final int min;
		public final int max;
		/** One in N, 1 for an always drop, 0 when the weights give no answer. */
		public final int oneIn;
		public final Kind kind;

		Drop(int itemId, int min, int max, int oneIn, Kind kind)
		{
			this.itemId = itemId;
			this.min = min;
			this.max = max;
			this.oneIn = oneIn;
			this.kind = kind;
		}

		/** "5" or "2-12". */
		public String amount()
		{
			return min == max ? String.valueOf(min) : min + "-" + max;
		}
	}

	private static final String IDS_RESOURCE = "/net/runelite/client/plugins/drops/npc_ids.txt";

	/** NPC name -> drops, in the order the generator wrote them. */
	private static Map<String, List<Drop>> byName;

	/** NPC id -> name, so a menu entry's NPC can be looked up by the name it shares. */
	private static Map<Integer, String> byId;

	private DropsData()
	{
	}

	/** Every NPC name that has a drop table, alphabetically. */
	public static synchronized List<String> names()
	{
		return new ArrayList<>(load().keySet());
	}

	public static synchronized List<Drop> forName(String name)
	{
		final List<Drop> drops = load().get(name);
		return drops == null ? Collections.<Drop>emptyList() : drops;
	}

	/**
	 * The name a right-clicked NPC's table is filed under, or null when the NPC has
	 * no table in this server build. Same-named NPCs share one table by design.
	 */
	public static synchronized String nameForId(int npcId)
	{
		load();
		if (byId == null)
		{
			final Map<Integer, String> loaded = new java.util.HashMap<>();
			final InputStream stream = DropsData.class.getResourceAsStream(IDS_RESOURCE);
			if (stream != null)
			{
				try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
				{
					String line;
					while ((line = reader.readLine()) != null)
					{
						final int bar = line.indexOf('|');
						if (bar <= 0)
						{
							continue;
						}
						try
						{
							loaded.put(Integer.parseInt(line.substring(0, bar)), line.substring(bar + 1));
						}
						catch (NumberFormatException ex)
						{
							// A malformed line is skipped.
						}
					}
				}
				catch (IOException ex)
				{
					// Leave what was read.
				}
			}
			byId = loaded;
		}
		return byId.get(npcId);
	}

	/** The NPC names containing {@code query}, case-insensitively. */
	public static synchronized List<String> search(String query)
	{
		final String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		final List<String> matches = new ArrayList<>();
		if (needle.isEmpty())
		{
			return matches;
		}
		for (String name : load().keySet())
		{
			if (name.toLowerCase(Locale.ROOT).contains(needle))
			{
				matches.add(name);
			}
		}
		return matches;
	}

	private static Map<String, List<Drop>> load()
	{
		if (byName != null)
		{
			return byName;
		}
		final Map<String, List<Drop>> loaded = new LinkedHashMap<>();
		final InputStream stream = DropsData.class.getResourceAsStream(RESOURCE);
		if (stream == null)
		{
			// No resource (a stripped build): an empty table is better than a
			// crash, and the panel says so.
			byName = loaded;
			return byName;
		}
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = reader.readLine()) != null)
			{
				final String[] parts = line.split("\\|");
				if (parts.length != 6)
				{
					continue;
				}
				final Kind kind;
				switch (parts[5])
				{
					case "a":
						kind = Kind.ALWAYS;
						break;
					case "c":
						kind = Kind.CHARM;
						break;
					default:
						kind = Kind.MAIN;
						break;
				}
				try
				{
					loaded.computeIfAbsent(parts[0], key -> new ArrayList<>()).add(new Drop(
						Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
						Integer.parseInt(parts[3]), Integer.parseInt(parts[4]), kind));
				}
				catch (NumberFormatException ex)
				{
					// A malformed line is skipped rather than taking the table down.
				}
			}
		}
		catch (IOException ex)
		{
			// Leave what was read; the panel shows whatever arrived.
		}
		byName = loaded;
		return byName;
	}
}
