/*
 * 9Lite Slayer task data (not RuneLite code).
 *
 * 2009scape stores the current task in varp 2502: the server writes
 * `flags.taskFlags >> 4`, which leaves the task ordinal in bits 0-6, the
 * remaining amount in bits 7-14 and the can-earn-points flag in bit 16.
 * The task names and NPC ids come from 2009scape's `Tasks.java` enum through
 * `tools/gen_slayer.py`, keyed by that enum's ordinal.
 */
package net.runelite.client.plugins.slayer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import rt4.VarpDomain;

public final class SlayerData {
	/** The varp the server writes the task flags to (taskFlags >> 4). */
	public static final int TASK_VARP = 2502;

	private static final String RESOURCE = "/net/runelite/client/plugins/slayer/tasks.txt";

	/** One Slayer task from the server enum. */
	public static final class Task {
		public final int ordinal;
		public final String name;
		public final int[] npcIds;

		Task(int ordinal, String name, int[] npcIds) {
			this.ordinal = ordinal;
			this.name = name;
			this.npcIds = npcIds;
		}

		/** Whether an NPC id belongs to this task. */
		public boolean matches(int npcId) {
			for (int id : npcIds) {
				if (id == npcId) {
					return true;
				}
			}
			return false;
		}
	}

	private static List<Task> tasks;

	private SlayerData() {
	}

	/** The current varp value, or 0 before the cache or a login is ready. */
	public static int activeVarp() {
		return TASK_VARP < VarpDomain.activeVarps.length ? VarpDomain.activeVarps[TASK_VARP] : 0;
	}

	/** The task ordinal in bits 0-6 of varp 2502. */
	public static int decodeOrdinal(int varp) {
		return varp & 0x7F;
	}

	/** The remaining task count in bits 7-14 of varp 2502. */
	public static int decodeRemaining(int varp) {
		return (varp >>> 7) & 0xFF;
	}

	/** Whether the server has marked the account as able to earn points (bit 16). */
	public static boolean canEarnPoints(int varp) {
		return ((varp >>> 16) & 1) != 0;
	}

	/** The task for an ordinal, or null when the ordinal is out of range. */
	public static synchronized Task forOrdinal(int ordinal) {
		load();
		for (Task task : tasks) {
			if (task.ordinal == ordinal) {
				return task;
			}
		}
		return null;
	}

	private static void load() {
		if (tasks != null) {
			return;
		}
		final List<Task> parsed = new ArrayList<>();
		final InputStream stream = SlayerData.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			System.out.println("Slayer: " + RESOURCE + " is missing, the task list will be empty");
			tasks = Collections.emptyList();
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
				if (fields.length < 3) {
					continue;
				}
				final int ordinal;
				try {
					ordinal = Integer.parseInt(fields[0]);
				} catch (NumberFormatException ex) {
					continue;
				}
				final String[] parts = fields[2].split(",");
				final int[] ids = new int[parts.length];
				int count = 0;
				for (String part : parts) {
					try {
						ids[count++] = Integer.parseInt(part.trim());
					} catch (NumberFormatException ignored) {
						// Skip a malformed id rather than losing the whole task.
					}
				}
				final int[] trimmed = new int[count];
				System.arraycopy(ids, 0, trimmed, 0, count);
				parsed.add(new Task(ordinal, fields[1], trimmed));
			}
		} catch (IOException ex) {
			System.out.println("Slayer: could not read " + RESOURCE + " (" + ex.getMessage() + ")");
		}
		tasks = Collections.unmodifiableList(parsed);
	}
}
