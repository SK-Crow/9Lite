/*
 * 9Lite resource respawn timers (not RuneLite code).
 *
 * RuneLite's mining and woodcutting overlays both count down a depleted
 * resource: a rock that is a low mound, a tree that is a stump. They know how
 * long to count because the server tells them (the ADD_OVERLAYTIMER_LOC script
 * event carries the ticks). 2009scape sends no such packet, so the only signal
 * is the resource's own loc change: the server replaces the rock or tree with
 * its empty id for the respawn time, and puts it back when the time is up.
 *
 * This tracks that: the empty id spawning on a tile starts a timer, the full id
 * spawning on the same tile clears it and records how long the cycle took, so
 * later cycles on that tile can count down. The first cycle after a tile is new
 * counts up instead, which is all the client can know.
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.IntPredicate;

/** Respawn timers for resources the server replaces with an empty loc. */
public final class RespawnTimers {
	/** RuneLite draws within its scene; this stops at 32 tiles. */
	private static final int RANGE = 32;
	/** A resource that never came back would otherwise stay drawn for ever. */
	private static final long FORGET = 300_000L;

	private final IntPredicate depletedId;
	private final IntPredicate resourceId;

	/** Resources that are depleted right now, by tile. */
	private final Map<Long, Entry> active = new HashMap<>();
	/** How long the resource on a tile took to come back the last time it went. */
	private final Map<Long, Long> durations = new HashMap<>();

	public RespawnTimers(IntPredicate depletedId, IntPredicate resourceId) {
		this.depletedId = depletedId;
		this.resourceId = resourceId;
	}

	/** Called for every loc that appears in the scene. */
	public void spawned(int plane, int sceneX, int sceneY, int id) {
		final long key = key(plane, sceneX, sceneY);
		if (depletedId.test(id)) {
			// The resource that was just taken: the full id is not in this
			// change, so the countdown uses what this tile did last time.
			final Long known = durations.get(key);
			active.put(key, new Entry(sceneX, sceneY, System.currentTimeMillis(), known == null ? 0L : known));
		} else if (resourceId.test(id)) {
			final Entry gone = active.remove(key);
			if (gone != null) {
				durations.put(key, System.currentTimeMillis() - gone.start);
			}
		}
	}

	/** Draws RuneLite's progress pie and the seconds over every depleted resource in range. */
	public void paint(OverlayGraphics graphics, int playerX, int playerY, Color colour) {
		if (active.isEmpty()) {
			return;
		}
		final long now = System.currentTimeMillis();
		for (Iterator<Map.Entry<Long, Entry>> it = active.entrySet().iterator(); it.hasNext(); ) {
			final Entry entry = it.next().getValue();
			final long elapsed = now - entry.start;
			if (elapsed > FORGET) {
				it.remove();
				continue;
			}
			if (Math.abs(entry.sceneX - playerX) > RANGE || Math.abs(entry.sceneY - playerY) > RANGE) {
				continue;
			}
			final int[] point = graphics.projectTile(entry.sceneX, entry.sceneY, 0);
			if (point == null) {
				continue;
			}
			final double progress = entry.duration > 0
				? Math.min(1.0, elapsed / (double) entry.duration)
				: 0.0;
			graphics.drawProgressPie(point[0], point[1], 25, progress, Color.YELLOW, Color.ORANGE);
			final String text = entry.duration > 0
				? Long.toString(Math.max(0L, (entry.duration - elapsed + 999L) / 1000L))
				: (elapsed / 1000L) + "s";
			graphics.drawStringCentred(text, point[0],
				point[1] + graphics.textHeight() / 2 + 1, colour, true);
		}
	}

	public void clear() {
		active.clear();
		durations.clear();
	}

	private static long key(int plane, int sceneX, int sceneY) {
		return (long) plane << 40 | (long) sceneX << 20 | sceneY;
	}

	/** A resource that is depleted right now. */
	private static final class Entry {
		private final int sceneX;
		private final int sceneY;
		private final long start;
		/** Milliseconds the resource took to come back last time, or 0 if unknown. */
		private final long duration;

		private Entry(int sceneX, int sceneY, long start, long duration) {
			this.sceneX = sceneX;
			this.sceneY = sceneY;
			this.start = start;
			this.duration = duration;
		}
	}
}
