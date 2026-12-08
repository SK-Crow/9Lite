package rt4;

/**
 * 9Lite: the client-side half of the Door Kicker plugin
 * ({@code net.runelite.client.plugins.doorkicker}).
 *
 * <p>The server opens a door the moment it processes the click and sends the new
 * scenery with, or before, the kick the plugin plays, so the client was drawing
 * an already-open door while the player kicked the air. The plugin puts the door
 * back the way it was for the length of the kick and lets the change through
 * when the foot lands, three quarters of the way in: the door swings on the kick
 * instead of before it.</p>
 *
 * <p>Only the drawing is delayed. The server's door is open the whole time, so
 * collision, pathing and the door's own timer are untouched, and a player who
 * walks through an autowalk door still sees it open - the hold only starts once
 * the kick does.</p>
 *
 * <p>One tile at a time is enough: a kick is one door, and a new click ends the
 * previous one. Cycles are the client's own 20 ms ones, thirty to a game tick.</p>
 */
public final class LocChangeDelay {

	/** The held tile's level, or -1 when nothing is held. */
	private static int level = -1;
	private static int x;
	private static int y;
	/** Cycles left before the held tile accepts its change. */
	private static int cycles;

	/** A change the client has already drawn, to apply once the hold runs out. */
	private static boolean pending;
	private static int pendingLayer;
	private static int pendingId;
	private static int pendingShape;
	private static int pendingAngle;

	private LocChangeDelay() {
	}

	/** Keeps every change on one tile waiting for {@code holdCycles} client cycles. */
	public static void hold(int tileLevel, int tileX, int tileY, int holdCycles) {
		level = tileLevel;
		x = tileX;
		y = tileY;
		cycles = holdCycles;
		pending = false;
		if (Boolean.getBoolean("9lite.debugLoc")) {
			System.out.println("Loc: holding " + tileLevel + "," + tileX + "," + tileY + " for " + holdCycles);
		}
	}

	/**
	 * Holds the tile and then applies one scenery change to it: for a door the
	 * client has already drawn open, which is put back and opened again on the
	 * kick. A negative id removes the loc.
	 */
	public static void applyLater(int tileLevel, int tileX, int tileY, int layer, int id, int shape, int angle, int holdCycles) {
		hold(tileLevel, tileX, tileY, holdCycles);
		pending = true;
		pendingLayer = layer;
		pendingId = id;
		pendingShape = shape;
		pendingAngle = angle;
	}

	/**
	 * Changes how long the current hold has left, keeping the tile. Used when the
	 * kick starts: the click holds the door shut while the player walks up to it,
	 * and the kick then says exactly when the foot lands.
	 */
	public static void setCycles(int holdCycles) {
		if (level >= 0) {
			cycles = holdCycles;
		}
	}

	/** Drops the hold, so a change already waiting is applied on the next cycle. */
	public static void release() {
		if (level >= 0 && Boolean.getBoolean("9lite.debugLoc")) {
			System.out.println("Loc: hold dropped for " + x + "," + y + " with " + cycles + " cycles left");
		}
		level = -1;
		cycles = 0;
		pending = false;
	}

	/**
	 * Whether a change on this tile has to wait. Called by
	 * {@code ChangeLocRequest.loop}.
	 *
	 * <p>The tile and its eight neighbours: a door is two tiles wide when it is a
	 * double door, and the server changes both halves in the same tick - measured
	 * on the Lumbridge castle door, which loses its west half (the clicked tile)
	 * and adds scenery on the tile beside it. Holding only the clicked tile left
	 * the other half opening at once, which is the door opening early again. A
	 * change to unrelated scenery one tile away waits at most the length of the
	 * kick, and nothing is lost: the queue applies it when the hold ends.</p>
	 */
	public static boolean holds(int tileLevel, int tileX, int tileY) {
		return level == tileLevel && cycles > 0
			&& Math.abs(tileX - x) <= 1 && Math.abs(tileY - y) <= 1;
	}

	/**
	 * Runs the hold down by one cycle, and applies the change it was keeping for
	 * the end: called once per cycle, in game only, before the queue is walked so
	 * the change is applied in the same cycle.
	 */
	public static void loop() {
		if (level < 0 || --cycles > 0) {
			return;
		}
		final int heldLevel = level;
		final int heldX = x;
		final int heldY = y;
		final boolean apply = pending;
		final int layer = pendingLayer;
		final int id = pendingId;
		final int shape = pendingShape;
		final int angle = pendingAngle;
		release();
		if (apply) {
			// A new request rather than a replay of the server's: that one was
			// already applied, and this is the same change with the door put back
			// in between. It lands in this cycle's walk of the queue below.
			ChangeLocRequest.push(heldLevel, heldY, angle, heldX, -1, id, layer, shape, 0);
			if (Boolean.getBoolean("9lite.debugLoc")) {
				System.out.println("Loc: delayed change released at cycle " + client.loop
					+ " id " + id + " at " + heldX + "," + heldY + " layer " + layer);
			}
		}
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
}
