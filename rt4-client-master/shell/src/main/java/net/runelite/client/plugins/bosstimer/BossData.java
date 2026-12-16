/*
 * 9Lite boss respawn data (not RuneLite code).
 *
 * RuneLite's Boss Timers plugin has a hand-kept enum of OSRS boss ids, spawn
 * times and item icons. This client talks to 2009scape, whose boss list and
 * respawn delays are data in the server tree; `tools/gen_bosses.py` flattens
 * them into the resource this class parses, one line per NPC id:
 *
 *     npc id|boss name|respawn ticks|icon item id
 *
 * Several ids can map to one boss: the Kalphite Queen's first and second forms
 * share one entry, and so do all 18 Tormented demon ids.
 */
package net.runelite.client.plugins.bosstimer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BossData {

	/** One boss: its display name, respawn time and countdown icon. */
	public static final class Boss {
		public final String name;
		public final int respawnTicks;
		public final int iconItemId;

		Boss(String name, int respawnTicks, int iconItemId) {
			this.name = name;
			this.respawnTicks = respawnTicks;
			this.iconItemId = iconItemId;
		}
	}

	private static final String RESOURCE = "/net/runelite/client/plugins/bosstimer/bosses.txt";

	private static Map<Integer, Boss> byId;
	private static List<Boss> bosses;

	private BossData() {
	}

	/** The boss an NPC id belongs to, or null when it is not a timed boss. */
	public static synchronized Boss forId(int npcId) {
		load();
		return byId.get(npcId);
	}

	/** Every timed boss, in the order the resource first names them. */
	public static synchronized List<Boss> all() {
		load();
		return bosses;
	}

	private static void load() {
		if (byId != null) {
			return;
		}
		final Map<Integer, Boss> ids = new LinkedHashMap<>();
		final Map<String, Boss> names = new LinkedHashMap<>();
		final InputStream stream = BossData.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			System.out.println("Boss Timers: " + RESOURCE + " is missing, the boss list will be empty");
			byId = Collections.emptyMap();
			bosses = Collections.emptyList();
			return;
		}
		try (BufferedReader reader = new BufferedReader(
			new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				final String[] fields = line.split("\\|", -1);
				if (fields.length < 4) {
					continue;
				}
				final int npcId;
				final int ticks;
				final int icon;
				try {
					npcId = Integer.parseInt(fields[0]);
					ticks = Integer.parseInt(fields[2]);
					icon = Integer.parseInt(fields[3]);
				} catch (NumberFormatException ex) {
					continue;
				}
				final String name = fields[1];
				Boss boss = names.get(name);
				if (boss == null) {
					boss = new Boss(name, ticks, icon);
					names.put(name, boss);
				}
				ids.put(npcId, boss);
			}
		} catch (IOException ex) {
			System.out.println("Boss Timers: could not read " + RESOURCE + " (" + ex.getMessage() + ")");
		}
		byId = Collections.unmodifiableMap(ids);
		bosses = Collections.unmodifiableList(new ArrayList<>(names.values()));
	}
}
