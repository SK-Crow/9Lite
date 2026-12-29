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
 *
 * The server rebuilds the client's scene when the player logs in, teleports,
 * or walks four chunks (32 tiles) away from the last scene centre, and then
 * re-sends every object whose state differs from the map. That repeats the
 * empty spawn for rocks and stumps that are still depleted, so a timer that
 * already runs on that tile keeps its countdown instead of starting again.
 * A rebuild also restores the map's own loc on those tiles: a full resource
 * that appears before the server's shortest respawn time (the table's
 * minimum) cannot be the server putting it back, so it is ignored and no
 * cycle is measured from it. The world-list player count is refreshed in the
 * background so the formula uses the current number of online players.
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.IntPredicate;
import rt4.Camera;
import rt4.LocType;
import rt4.LocTypeList;
import rt4.World;
import rt4.WorldList;

/** Respawn timers for resources the server replaces with an empty loc. */
public final class RespawnTimers {
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugEvents");
	/** RuneLite draws within its scene; this stops at 32 tiles. */
	private static final int RANGE = 32;
	/** A resource that never came back would otherwise stay drawn for ever. */
	private static final long FORGET = 300_000L;
	/** A known timer may show 0 for at most this long before it is dropped. */
	private static final long ZERO_GRACE = 1_000L;
	/** How often the world's online player count is refreshed while timers run. */
	private static final long PLAYER_REFRESH_MILLIS = 30_000L;
	/** Guards the one background thread that refreshes the player count. */
	private static boolean playerRefreshStarted;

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
			// A scene rebuild repeats the empty spawn of a resource that is
			// still depleted. Keep the countdown that already runs on this
			// tile so the timer stays on the server's respawn time.
			if (active.containsKey(key)) {
				if (DEBUG) {
					System.out.println("respawn: kept timer for " + id + " at " + x + "," + y);
				}
				return;
			}
			// The resource that was just taken: calculate its own duration from
			// the server's respawn rate for its full object id, with this tile's
			// last cycle as a fallback when the table does not know the id.
			final Integer fullId = tileResources.get(key);
			final long calculated = fullId == null ? -1L
				: RespawnRates.durationMillis(skillName, fullId, onlinePlayers());
			final Long measured = durations.get(key);
			final long known = calculated > 0 ? calculated : (measured == null ? 0L : measured);
			// The server places the stump or empty rock on the full resource's own tile,
			// which is the south-west tile of its footprint. A 3x3 tree (an oak, a yew)
			// then looked one tile east and north of the timer, so the pie goes on the
			// middle of the full resource's footprint instead of the anchor tile.
			final int[] footprint = footprint(fullId == null ? id : fullId);
			if (DEBUG) {
				System.out.println("respawn: timer " + id + " at " + x + "," + y + " full " + fullId
					+ " size " + footprint[0] + "x" + footprint[1] + " duration " + known);
			}
			active.put(key, new Entry(x, y, footprint[0], footprint[1], System.currentTimeMillis(), known));
			startPlayerRefresh();
		} else if (resourceId.test(id)) {
			final long now = System.currentTimeMillis();
			final Entry gone = active.get(key);
			if (gone != null) {
				final long elapsed = now - gone.start;
				final long minimum = RespawnRates.minimumMillis(skillName, id);
				if (minimum > 0 && elapsed < minimum - RespawnRates.TICK_MILLIS) {
					// The server cannot have put this resource back yet: its
					// shortest time is the table's minimum. A full resource
					// that appears on a depleted tile this early is the scene
					// restoring the map's own loc during a rebuild, so keep
					// counting and do not teach a false cycle.
					tileResources.put(key, id);
					if (DEBUG) {
						System.out.println("respawn: ignored early full " + id + " at " + x + "," + y
							+ " after " + elapsed + " ms, minimum " + minimum);
					}
					return;
				}
				active.remove(key);
				durations.put(key, elapsed);
			}
			tileResources.put(key, id);
		}
	}

	/** Called for every loc that leaves the scene; x and y are world tiles. */
	public void despawned(int plane, int x, int y, int id) {
		if (!resourceId.test(id)) {
			return;
		}
		final long key = key(plane, x, y);
		// A rebuild repeats the map's own full loc on a tile that still has a
		// running timer. Keep the id that was taken so a later timer on this
		// tile uses the resource's own rate, not the map loc's.
		if (!active.containsKey(key)) {
			tileResources.put(key, id);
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
			// A tile's centre is sceneX * 128 + 64; a resource with a width by length
			// footprint has its centre at sceneX * 128 + width * 64 (the client's own
			// addEntity). A 1x1 rock keeps its tile centre.
			final int[] point = graphics.project(sceneX * 128 + entry.width * 64,
				sceneY * 128 + entry.length * 64, 0);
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
		if (DEBUG && !active.isEmpty()) {
			System.out.println("respawn: cleared " + active.size() + " timers");
		}
		active.clear();
		durations.clear();
		tileResources.clear();
	}

	/**
	 * The online player count the server uses in its respawn formula. The
	 * world list the client reads at start was fetched before this login, so
	 * add one for the local player; a count refreshed in the background was
	 * read while the player was in the game and already includes them. Without
	 * a world list, assume one player.
	 */
	private static int onlinePlayers() {
		try {
			if (WorldList.loaded
				&& rt4.client.worldListId >= WorldList.minId
				&& rt4.client.worldListId <= WorldList.maxId) {
				final World world = WorldList.worlds[rt4.client.worldListId - WorldList.minId];
				if (world != null && world.players >= 0) {
					return world.players + (WorldList.playersWhileLoggedIn ? 0 : 1);
				}
			}
		} catch (RuntimeException ex) {
			// Fall through to the single-player estimate.
		}
		return 1;
	}

	/** Starts the single background thread that keeps the player count fresh. */
	private static synchronized void startPlayerRefresh() {
		if (playerRefreshStarted) {
			return;
		}
		playerRefreshStarted = true;
		final Thread thread = new Thread(() -> {
			while (true) {
				try {
					Thread.sleep(PLAYER_REFRESH_MILLIS);
				} catch (InterruptedException ex) {
					return;
				}
				WorldList.refreshPlayers();
			}
		}, "9lite-respawn-players");
		thread.setDaemon(true);
		thread.start();
	}

	private static long key(int plane, int x, int y) {
		return (long) plane << 40 | (long) x << 20 | y;
	}

	/** The footprint of a resource in tiles (width, length); 1x1 when the cache does not know it. */
	private static int[] footprint(int id) {
		try {
			final LocType type = LocTypeList.get(id);
			if (type != null) {
				return new int[]{Math.max(1, type.width), Math.max(1, type.length)};
			}
		} catch (RuntimeException | LinkageError ex) {
			// No cache yet: the tile centre is the old fallback.
		}
		return new int[]{1, 1};
	}

	/** A resource that is depleted right now. */
	private static final class Entry {
		private final int x;
		private final int y;
		/** The full resource's footprint in tiles, for its centre. */
		private final int width;
		private final int length;
		private final long start;
		/** Milliseconds the resource takes to come back, or 0 if unknown. */
		private final long duration;

		private Entry(int x, int y, int width, int length, long start, long duration) {
			this.x = x;
			this.y = y;
			this.width = width;
			this.length = length;
			this.start = start;
			this.duration = duration;
		}
	}
}
