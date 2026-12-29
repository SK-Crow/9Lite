package rt4;

import java.util.ArrayList;
import java.util.List;

/**
 * 9Lite: the client-side half of the Door Kicker plugin
 * ({@code net.runelite.client.plugins.doorkicker}).
 *
 * <p>The server opens a door the moment it processes the click and sends the new
 * scenery with, or before, the kick the plugin plays, so the client was drawing
 * an already-open door while the player kicked the air. The plugin puts the door
 * back the way it was for the length of the kick and lets the change through
 * when the foot lands, half way in: the door swings on the kick instead of
 * before it.</p>
 *
 * <p>Only the drawing is delayed. The server's door is open the whole time, so
 * collision, pathing and the door's own timer are untouched, and a player who
 * walks through an autowalk door still sees it open - the hold only starts once
 * the kick does.</p>
 *
 * <p>A gate is two tiles, and the server changes both halves in the same tick, so
 * the hold covers the clicked tile and its neighbours (a 3x3 block for a door,
 * and a 5x5 one for a gate, whose opened leaves are drawn a second tile beyond
 * the closed ones), and more than one change can be put back for the same
 * release: every tile of the group gives way in the one cycle, which is what
 * makes a gate swing as one gate and not as two halves a frame apart. Cycles are
 * the client's own 20 ms ones, thirty to a game tick.</p>
 */
public final class LocChangeDelay {

	/** The held tile's level, or -1 when nothing is held. */
	private static int level = -1;
	private static int x;
	private static int y;
	/** Cycles left before the held tile accepts its change. */
	private static int cycles;
	/**
	 * How far from the held tile changes wait, in tiles. One for a door (the
	 * tile and its neighbours); two for a gate, whose opened leaves are drawn a
	 * second tile beyond the closed ones.
	 */
	private static int radius = 1;

	/** Changes the client has already drawn, to apply once the hold runs out. */
	private static final List<Pending> pending = new ArrayList<>();

	private LocChangeDelay() {
	}

	/** Keeps every change on one tile, and its neighbours, waiting for {@code holdCycles} cycles. */
	public static void hold(int tileLevel, int tileX, int tileY, int holdCycles) {
		hold(tileLevel, tileX, tileY, holdCycles, 1);
	}

	/**
	 * Keeps every change within {@code holdRadius} tiles of one tile waiting for
	 * {@code holdCycles} cycles. A gate is held over two tiles because its opened
	 * leaves lie up to two tiles from the clicked half.
	 */
	public static void hold(int tileLevel, int tileX, int tileY, int holdCycles, int holdRadius) {
		// No waiting change may be dropped by a new hold: a door put back for a
		// kick that was cut short still has to return to the server's state.
		flushPending();
		arm(tileLevel, tileX, tileY, holdCycles, holdRadius);
	}

	/** Starts or moves the hold without touching the changes it is keeping. */
	private static void arm(int tileLevel, int tileX, int tileY, int holdCycles, int holdRadius) {
		level = tileLevel;
		x = tileX;
		y = tileY;
		cycles = holdCycles;
		radius = holdRadius < 0 ? 0 : holdRadius;
		if (Boolean.getBoolean("9lite.debugLoc")) {
			System.out.println("Loc: holding " + tileLevel + "," + tileX + "," + tileY + " for " + holdCycles
				+ " radius " + radius);
		}
	}

	/**
	 * Holds the tile and then applies one scenery change to it: for a door the
	 * client has already drawn open, which is put back and opened again on the
	 * kick. A negative id removes the loc. Two calls for a two-tile gate give both
	 * halves the same release cycle.
	 */
	public static void applyLater(int tileLevel, int tileX, int tileY, int layer, int id, int shape, int angle, int holdCycles) {
		// The hold stays anchored on the clicked tile: moving it to each change
		// in turn would slide a gate's block off the far corner and let that
		// corner's change through early.
		if (level < 0) {
			arm(tileLevel, tileX, tileY, holdCycles, radius);
		} else {
			cycles = holdCycles;
		}
		// No cap: at most one entry per layer of the snapshot block, added once per
		// kick, and evicting one would leave that door put back for good.
		pending.add(new Pending(tileLevel, tileX, tileY, layer, id, shape, angle));
	}

	/** How many changes are waiting for the hold to run out. */
	public static int pendingCount() {
		return pending.size();
	}

	/**
	 * Changes how long the current hold has left, keeping the tile and the
	 * changes waiting on it. Used when the kick starts: the click holds the door
	 * shut while the player walks up to it, and the kick then says exactly when
	 * the foot lands.
	 */
	public static void setCycles(int holdCycles) {
		if (level >= 0) {
			cycles = holdCycles;
		}
	}

	/**
	 * Drops the hold and replays every change it was keeping. A door the kick put
	 * back is handed to the loc queue here, so it returns to the server's state
	 * even when the hold is cut short before its release point: a new click
	 * during the kick, a plane change or a shutdown. Clearing the changes here
	 * left the put-back closed door drawn next to the server's open one until
	 * the next login.
	 */
	public static void release() {
		applyPending(dropHold());
	}

	/**
	 * Whether a change on this tile has to wait. Called by
	 * {@code ChangeLocRequest.loop}.
	 *
	 * <p>The held area: a door is two tiles wide when it is a double door, and the
	 * server changes both halves in the same tick - measured on the Lumbridge
	 * castle door, which loses its west half (the clicked tile) and adds scenery on
	 * the tile beside it. A gate's opened leaves can be a second tile beyond the
	 * closed gate, so a gate holds a 5x5 block and a door a 3x3 one. Holding only
	 * the clicked tile left the other half opening at once, which is the door
	 * opening early again. A change to unrelated scenery inside the block waits at
	 * most the length of the kick, and nothing is lost: the queue applies it when
	 * the hold ends.</p>
	 */
	public static boolean holds(int tileLevel, int tileX, int tileY) {
		return level == tileLevel && cycles > 0
			&& Math.abs(tileX - x) <= radius && Math.abs(tileY - y) <= radius;
	}

	/**
	 * Runs the hold down by one cycle, and applies every change it was keeping for
	 * the end: called once per cycle, in game only, before the queue is walked so
	 * the changes are applied in the same cycle.
	 */
	public static void loop() {
		if (level < 0 || --cycles > 0) {
			return;
		}
		applyPending(dropHold());
	}

	/** Empties the hold and hands back the changes that were waiting on it. */
	private static List<Pending> dropHold() {
		if (level >= 0 && Boolean.getBoolean("9lite.debugLoc")) {
			System.out.println("Loc: hold dropped for " + x + "," + y + " with " + cycles + " cycles left");
		}
		final List<Pending> changes = new ArrayList<>(pending);
		level = -1;
		cycles = 0;
		radius = 1;
		pending.clear();
		return changes;
	}

	/**
	 * Pushes waiting changes back into the loc queue, so they are drawn again as
	 * soon as the queue runs (the caller for a release point, the next cycle for
	 * an early drop).
	 */
	private static void applyPending(List<Pending> changes) {
		// Before login, or in a check with no scene, there is nothing to re-apply
		// and the queue would have no tile to read the change from.
		if (changes.isEmpty() || SceneGraph.tiles == null) {
			return;
		}
		for (Pending change : changes) {
			// A new request rather than a replay of the server's: that one was
			// already applied, and this is the same change with the door put back
			// in between. It lands in this cycle's walk of the queue below, so
			// every half of a gate is drawn on the same cycle.
			ChangeLocRequest.push(change.level, change.y, change.angle, change.x, -1, change.id,
				change.layer, change.shape, 0);
			if (Boolean.getBoolean("9lite.debugLoc")) {
				System.out.println("Loc: delayed change released at cycle " + client.loop
					+ " id " + change.id + " at " + change.x + "," + change.y + " layer " + change.layer);
			}
		}
	}

	/** Hands waiting changes to the queue without ending the hold. */
	private static void flushPending() {
		if (pending.isEmpty()) {
			return;
		}
		final List<Pending> changes = new ArrayList<>(pending);
		pending.clear();
		applyPending(changes);
	}

	/**
	 * The loc on one wall or scenery layer of a scene tile, packed the way
	 * {@code SceneGraph}'s keys are: id in the top 32 bits, angle in bits 20-21,
	 * shape in bits 14-18. 0 means the layer is empty.
	 */
	public static long locKey(int tileLevel, int tileX, int tileY, int layer) {
		// Nothing is loaded before login, and the scene is rebuilt (and resized)
		// on every map load, so the bounds are the loaded ones.
		final Tile[][][] levels = SceneGraph.tiles;
		if (levels == null || tileLevel < 0 || tileLevel >= levels.length || levels[tileLevel] == null) {
			return 0L;
		}
		final Tile[][] tiles = levels[tileLevel];
		if (tileX < 0 || tileY < 0 || tileX >= tiles.length || tileY >= tiles[tileX].length) {
			return 0L;
		}
		switch (layer) {
			case 0:
				return SceneGraph.getWallKey(tileLevel, tileX, tileY);
			case 1:
				return SceneGraph.getWallDecorKey(tileLevel, tileX, tileY);
			case 2:
				return SceneGraph.getSceneryKey(tileLevel, tileX, tileY);
			case 3:
				return SceneGraph.getGroundDecorKey(tileLevel, tileX, tileY);
			default:
				return 0L;
		}
	}

	/** The loc id of a packed key, as {@code ChangeLocRequest.init} reads it. */
	public static int idOf(long key) {
		return key == 0L ? -1 : Integer.MAX_VALUE & (int) (key >>> 32);
	}

	/** The rotation of a packed key. */
	public static int angleOf(long key) {
		return (int) key >> 20 & 0x3;
	}

	/** The shape of a packed key. */
	public static int shapeOf(long key) {
		return (int) key >> 14 & 0x1F;
	}

	/** One scenery change waiting for the hold to run out. */
	private static final class Pending {
		private final int level;
		private final int x;
		private final int y;
		private final int layer;
		private final int id;
		private final int shape;
		private final int angle;

		private Pending(int level, int x, int y, int layer, int id, int shape, int angle) {
			this.level = level;
			this.x = x;
			this.y = y;
			this.layer = layer;
			this.id = id;
			this.shape = shape;
			this.angle = angle;
		}
	}
}
