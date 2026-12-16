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
 * The server's respawn duration is deterministic per node id for a given
 * online player count: `MiningNode.getRespawnDuration()` and
 * `WoodcuttingNode.getRespawnDuration()` take a minimum and maximum range in
 * ticks and scale it by `MAX_PLAYERS / online players`. `tools/gen_resource_respawns.py`
 * copies every tracked node's range into `resource_respawns.txt`, and
 * `RespawnRates` works out each depletion's duration from that node's own range
 * and the current player count. Timers therefore count down at once for every
 * rock and tree, and different resources get their own times instead of
 * sharing the first measured one.
 *
 * If an id is missing from the table (or the resource has not been generated),
 * the timer falls back to the last full cycle seen on that same tile, and
 * counts up until the first cycle has been measured.
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.IntPredicate;
import rt4.Camera;
import rt4.World;
import rt4.WorldList;

/** Respawn timers for resources the server replaces with an empty loc. */
public final class RespawnTimers {
	/** RuneLite draws within its scene; this stops at 32 tiles. */
	private static final int RANGE = 32;
	/** A resource that never came back would otherwise stay drawn for ever. */
	private static final long FORGET = 300_000L;
	/** A known timer may show 0 for at most this long before it is dropped. */
	private static final long ZERO_GRACE = 1_000L;

	private final IntPredicate depletedId;
	private final IntPredicate resourceId;
	private final String skillName;

	/** Resources that are depleted right now, by world tile. */
	private final Map<Long, Entry> active = new HashMap<>();
	/** How long the resource on a tile took to come back the last time it went. */
	private final Map<Long, Long> durations = new HashMap<>();
	/** The full resource id last seen on each world tile, so a stump or empty rock can be named. */
	private final Map<Long, Integer> tileResources = new HashMap<>();

	public RespawnTimers(IntPredicate depletedId, IntPredicate resourceId, String skillName) {
		this.depletedId = depletedId;
		this.resourceId = resourceId;
		this.skillName = skillName;
	}

	/** Called for every loc that appears in the scene; x and y are world tiles. */
	public void spawned(int plane, int x, int y, int id) {
		final long key = key(plane, x, y);
		if (depletedId.test(id)) {
			// The resource that was just taken: calculate its own duration from
			// the server's respawn rate for its full object id, with this tile's
			// last cycle as a fallback when the table does not know the id.
			final Integer fullId = tileResources.get(key);
			final long calculated = fullId == null ? -1L
				: RespawnRates.durationMillis(skillName, fullId, onlinePlayers());
			final Long measured = durations.get(key);
			final long known = calculated > 0 ? calculated : (measured == null ? 0L : measured);
			active.put(key, new Entry(x, y, System.currentTimeMillis(), known));
		} else if (resourceId.test(id)) {
			tileResources.put(key, id);
			final Entry gone = active.remove(key);
			if (gone != null) {
				durations.put(key, System.currentTimeMillis() - gone.start);
			}
		}
	}

	/** Called for every loc that leaves the scene; x and y are world tiles. */
	public void despawned(int plane, int x, int y, int id) {
		if (resourceId.test(id)) {
			tileResources.put(key(plane, x, y), id);
		}
	}

	/** Draws RuneLite's progress pie and the seconds over every depleted resource in range. */
	public void paint(OverlayGraphics graphics, int playerX, int playerY, Color colour) {
		if (active.isEmpty()) {
			return;
		}
		final long now = System.currentTimeMillis();
		pruneExpired(now);
		for (Map.Entry<Long, Entry> mapEntry : active.entrySet()) {
			final Entry entry = mapEntry.getValue();
			final long elapsed = now - entry.start;
			// The entry is keyed in world tiles; the scene coordinates follow
			// the current scene origin, so the mark stays on the right tile
			// after a region reload.
			final int sceneX = entry.x - Camera.originX;
			final int sceneY = entry.y - Camera.originY;
			if (Math.abs(sceneX - playerX) > RANGE || Math.abs(sceneY - playerY) > RANGE) {
				continue;
			}
			final int[] point = graphics.projectTile(sceneX, sceneY, 0);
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

	/**
	 * Drops entries that are too old to draw. A known timer is dropped one
	 * second after it reaches 0, so a missed respawn event (for example after
	 * leaving the area and coming back) cannot leave a 0 on screen for ever.
	 */
	void pruneExpired(long now) {
		for (Iterator<Map.Entry<Long, Entry>> it = active.entrySet().iterator(); it.hasNext(); ) {
			final Entry entry = it.next().getValue();
			final long elapsed = now - entry.start;
			if (elapsed > FORGET || (entry.duration > 0 && elapsed >= entry.duration + ZERO_GRACE)) {
				it.remove();
			}
		}
	}

	public void clear() {
		active.clear();
		durations.clear();
		tileResources.clear();
	}

	/**
	 * The online player count the server uses in its respawn formula. The
	 * client reads the current world's count from the world list when it is
	 * loaded; that list was fetched before this login, so add one for the local
	 * player. Without a world list, assume one player.
	 */
	private static int onlinePlayers() {
		try {
			if (WorldList.loaded
				&& rt4.client.worldListId >= WorldList.minId
				&& rt4.client.worldListId <= WorldList.maxId) {
				final World world = WorldList.worlds[rt4.client.worldListId - WorldList.minId];
				if (world != null && world.players >= 0) {
					return world.players + 1;
				}
			}
		} catch (RuntimeException ex) {
			// Fall through to the single-player estimate.
		}
		return 1;
	}

	private static long key(int plane, int x, int y) {
		return (long) plane << 40 | (long) x << 20 | y;
	}

	/** A resource that is depleted right now. */
	private static final class Entry {
		private final int x;
		private final int y;
		private final long start;
		/** Milliseconds the resource takes to come back, or 0 if unknown. */
		private final long duration;

		private Entry(int x, int y, long start, long duration) {
			this.x = x;
			this.y = y;
			this.start = start;
			this.duration = duration;
		}
	}
}
