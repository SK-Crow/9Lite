/*
 * 9Lite teleport destinations (not RuneLite code).
 *
 * The server's `::to <name>` command reads its places from
 * `ServerConstants.TELEPORT_DESTINATIONS`; that Kotlin file is not shipped with
 * the client, so `tools/gen_teleports.py` flattens it into the resource this
 * class parses, one destination per line:
 *
 *     lumbridge|3222|3217|0
 *
 * The name is the first alias the server lists, which is what the panel sends
 * back as `to <name>`; the coordinates are carried along so the list reads on
 * its own and a future map or marker feature has them.
 */
package net.runelite.client.plugins.commands;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TeleportData {

	/** One place `::to` knows about. */
	public static final class Teleport {
		/** The server's own alias, lower case: what the command is given. */
		public final String name;
		public final int x;
		public final int y;
		public final int plane;

		Teleport(String name, int x, int y, int plane) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.plane = plane;
		}

		/** The alias as a button label: "grand exchange" -> "Grand Exchange". */
		public String label() {
			final StringBuilder label = new StringBuilder(name.length());
			for (String word : name.split(" ")) {
				if (word.isEmpty()) {
					continue;
				}
				if (label.length() > 0) {
					label.append(' ');
				}
				label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
			}
			return label.toString();
		}
	}

	private static final String RESOURCE = "/net/runelite/client/plugins/commands/teleports.txt";

	private static List<Teleport> places;

	private TeleportData() {
	}

	/** Every destination, in the server's own order. */
	public static synchronized List<Teleport> all() {
		if (places == null) {
			places = load();
		}
		return places;
	}

	private static List<Teleport> load() {
		final List<Teleport> parsed = new ArrayList<>();
		final InputStream stream = TeleportData.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			System.out.println("Commands: " + RESOURCE + " is missing, the teleport list will be empty");
			return parsed;
		}
		try (BufferedReader reader = new BufferedReader(
			new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				final Teleport place = parse(line);
				if (place != null) {
					parsed.add(place);
				}
			}
		} catch (IOException ex) {
			System.out.println("Commands: could not read " + RESOURCE + " (" + ex.getMessage() + ")");
		}
		return Collections.unmodifiableList(parsed);
	}

	/** `name|x|y|plane`, or null when the line is broken. */
	private static Teleport parse(String line) {
		final String[] fields = line.split("\\|", -1);
		if (fields.length < 4) {
			return null;
		}
		try {
			return new Teleport(fields[0], Integer.parseInt(fields[1]), Integer.parseInt(fields[2]),
				Integer.parseInt(fields[3]));
		} catch (NumberFormatException ex) {
			return null;
		}
	}
}
