/*
 * 9Lite resource respawn rates (not RuneLite code).
 *
 * 2009scape's mining and woodcutting nodes have a minimum and maximum respawn
 * time in game ticks. The server picks the current duration from that range
 * and the number of online players (`getRespawnDuration` in `MiningNode.java`
 * and `WoodcuttingNode.java`), using `ServerConstants.MAX_PLAYERS` (2000) and
 * 600 ms ticks. `tools/gen_resource_respawns.py` copies every tracked rock and
 * tree's range into the resource this class parses.
 */
package net.runelite.client.plugins.overlay;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

final class RespawnRates {
	/** ServerConstants.MAX_PLAYERS from 2009scape's ServerConstants.kt. */
	static final int MAX_PLAYERS = 2000;
	/** One game tick, in milliseconds. */
	static final long TICK_MILLIS = 600L;

	private static final String RESOURCE =
		"/net/runelite/client/plugins/overlay/resource_respawns.txt";

	private static Map<String, int[]> rates;

	private RespawnRates() {
	}

	/**
	 * The respawn duration in milliseconds for a resource at the current
	 * player count, or -1 when the id is not in the generated table.
	 */
	static long durationMillis(String skill, int fullId, int players) {
		load();
		final int[] range = rates.get(skill + "|" + fullId);
		if (range == null) {
			return -1L;
		}
		return durationTicks(range[0], range[1], players) * TICK_MILLIS;
	}

	/**
	 * The shortest time in milliseconds a resource can stay empty: its minimum
	 * range, which the server's formula only adds to with more players. A full
	 * resource that appears on a depleted tile before this is a scene restore,
	 * not the server putting it back. Returns -1 for an id not in the table.
	 */
	static long minimumMillis(String skill, int fullId) {
		load();
		final int[] range = rates.get(skill + "|" + fullId);
		return range == null ? -1L : range[0] * TICK_MILLIS;
	}

	/** The server's own integer formula, clamped to at least one player. */
	static int durationTicks(int minimum, int maximum, int players) {
		final int online = Math.max(1, players);
		final double playerRatio = (double) MAX_PLAYERS / online;
		return (int) (minimum + ((maximum - minimum) / playerRatio));
	}

	private static synchronized void load() {
		if (rates != null) {
			return;
		}
		final Map<String, int[]> loaded = new HashMap<>();
		final InputStream stream = RespawnRates.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			System.out.println("Respawn timers: " + RESOURCE + " is missing, timers will be measured");
			rates = Collections.emptyMap();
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
				try {
					loaded.put(fields[0] + "|" + Integer.parseInt(fields[1]),
						new int[]{Integer.parseInt(fields[2]), Integer.parseInt(fields[3])});
				} catch (NumberFormatException ex) {
					// Skip a malformed line and keep the rest of the table.
				}
			}
		} catch (IOException ex) {
			System.out.println("Respawn timers: could not read " + RESOURCE + " (" + ex.getMessage() + ")");
		}
		rates = Collections.unmodifiableMap(loaded);
	}
}
