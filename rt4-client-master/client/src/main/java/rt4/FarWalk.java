/*
 * 9Lite: walk to a clicked tile that is farther than the server will take you
 * in one go.
 *
 * The 2009scape server clamps every walk destination to
 * `ServerConstants.MAX_PATHFIND_DISTANCE` (25) tiles and pathfinds from there,
 * so a click on terrain that the extended scene (`Scene size (chunks)`) has
 * loaded but the server only knows part of walks you part of the way and stops.
 * The client's own pathfinder cannot help either: past the loaded collision map
 * it finds no route, and `PathFinder` sends the packet itself, so a failed
 * search sends nothing at all.
 *
 * This keeps the button held down, in effect: the far click is remembered as a
 * world tile, and while the player walks, the next leg of the *planned route* is
 * sent before the current one runs out, so the server never sees the player stop.
 * Each leg is short enough (24 tiles) that the server accepts it whole, and the
 * next one is planned from wherever the player has got to, so the walk goes round
 * walls and water instead of following the straight line the click described. The
 * scene recentres around the player as it goes, so the target stays loaded;
 * nothing needs to be loaded ahead of time. Walking stops when the target is
 * reached, when the player is blocked three times in a row, when the plane
 * changes, or on any other menu click.
 *
 * The whole loaded scene is one grid to the pathfinder: {@link PathFinder}
 * searches every tile of it, and the 24-tile legs are a packet limit of the
 * server (2009scape clamps a walk destination to MAX_PATHFIND_DISTANCE), not a
 * limit of the search.
 *
 * The map flag is re-pinned to the clicked tile every frame ({@link #pinFlag}),
 * so the tile indicator and the minimap flag show the destination rather than
 * jumping with each leg - the server clears the flag when a leg's route ends, and
 * the scene shift moves it by the chunk delta.
 *
 * Nothing here is RuneLite code; the idea is a 9Lite addition, driven by the
 * GPU plugin's "Walk to far tiles" switch.
 */
package rt4;

public final class FarWalk {
	/** 2009scape's `MAX_PATHFIND_DISTANCE`; anything farther is clamped by it. */
	private static final int SERVER_REACH = 24;
	/**
	 * Tiles per leg. The walk message carries 25 steps at most (ClientProt clamps
	 * it, and 2009scape clamps the destination to MAX_PATHFIND_DISTANCE), so a leg
	 * is kept inside 24 and the route is fed to the server in pieces.
	 */
	private static final int LEG_TILES = 24;
	/**
	 * 9Lite: how many tiles before the end of a leg the next one is sent. The
	 * server only ever accepts 24 tiles per message, so the next message has to
	 * arrive while the current route is still running - otherwise the player
	 * stands still for a tick or two between legs, which is the pause this
	 * removes. Six tiles is about 3.6 seconds of margin.
	 */
	private static final int TOPUP_TILES = 6;
	/** Ticks a leg must last before another may replace it, so a short leg cannot
	 * make the client send a walk every tick. */
	private static final int MIN_LEG_TICKS = 8;
	/** Ticks of standing still before a leg is re-sent: the recovery path, used
	 * when a route was lost, blocked or never started. */
	private static final int IDLE_TICKS = 2;
	/** Legs in a row that find no route, before the walk is given up. */
	private static final int MAX_FAILURES = 3;

	private static boolean active = false;
	private static int targetTileX = 0;
	private static int targetTileY = 0;
	private static int targetPlane = 0;
	private static int lastTileX = 0;
	private static int lastTileY = 0;
	private static int idleTicks = 0;
	private static int failures = 0;
	/** Scene tile the leg now being walked ends on, so the next one can be sent
	 * before it runs out. -1 before the first leg. */
	private static int legEndX = -1;
	private static int legEndY = -1;
	/** Ticks since the last leg was sent; see {@link #MIN_LEG_TICKS}. */
	private static int ticksSinceLeg = 0;

	private FarWalk() {
	}

	/** True while a far click is being walked to. */
	public static boolean isActive() {
		return active;
	}

	/**
	 * The clicked tile, as a scene tile, or null when no far walk is running. The
	 * map flag and the tile indicator read this so they stay on the destination
	 * while the legs are walked, instead of moving with each leg.
	 */
	public static int[] targetTile() {
		if (!active) {
			return null;
		}
		return new int[]{sceneTargetX(), sceneTargetY()};
	}

	/** Tiles left to the target, or 0 when no far walk is running. */
	public static int remainingTiles() {
		if (!active || PlayerList.self == null) {
			return 0;
		}
		int dx = sceneTargetX() - PlayerList.self.movementQueueX[0];
		int dy = sceneTargetY() - PlayerList.self.movementQueueY[0];
		return Math.max(Math.abs(dx), Math.abs(dy));
	}

	/**
	 * Called from the ground-click handler before the ordinary click path is
	 * walked. Returns true when the click was taken over, in which case the
	 * caller must not path to the clicked tile itself.
	 */
	public static boolean onWalkClick(int sceneX, int sceneY) {
		if (!GlobalConfig.WALK_TO_FAR_TILES || !inGame()) {
			cancel();
			return false;
		}
		int selfX = PlayerList.self.movementQueueX[0];
		int selfY = PlayerList.self.movementQueueY[0];
		int distance = Math.max(Math.abs(sceneX - selfX), Math.abs(sceneY - selfY));
		if (distance <= SERVER_REACH) {
			// Inside one server hop: the ordinary click already goes all the way.
			cancel();
			return false;
		}
		active = true;
		targetTileX = Camera.originX + sceneX;
		targetTileY = Camera.originY + sceneY;
		targetPlane = Player.plane;
		lastTileX = selfX;
		lastTileY = selfY;
		idleTicks = 0;
		failures = 0;
		System.out.println("FarWalk: target " + targetTileX + "," + targetTileY + " (" + distance + " tiles)");
		if (!step()) {
			// No route at all: hand the click back to the ordinary path so it can
			// try its own (approximate) route instead of the click doing nothing.
			cancel();
			return false;
		}
		return true;
	}

	/** Called once per game tick from the client loop, in game only. */
	public static void onTick() {
		if (!active) {
			return;
		}
		if (!GlobalConfig.WALK_TO_FAR_TILES || !inGame() || Player.plane != targetPlane) {
			cancel();
			return;
		}
		// 9Lite: one tile short is not arrival. This used to stop at
		// `remainingTiles() <= 1`, so a far click ended one tile away from the tile
		// that was clicked - the last leg is cheap, so walk it.
		if (remainingTiles() == 0) {
			System.out.println("FarWalk: arrived at " + targetTileX + "," + targetTileY);
			cancel();
			return;
		}
		pinFlag();
		ticksSinceLeg++;
		int selfX = PlayerList.self.movementQueueX[0];
		int selfY = PlayerList.self.movementQueueY[0];
		if (selfX != lastTileX || selfY != lastTileY) {
			// Still walking the leg that was asked for.
			lastTileX = selfX;
			lastTileY = selfY;
			idleTicks = 0;
		} else {
			idleTicks++;
		}
		// Top up before the leg runs out: the next walk message is sent while the
		// current route is still running, so the player keeps moving instead of
		// stopping for a tick or two between legs. A leg that has stopped short -
		// blocked, or its route lost - is re-sent after IDLE_TICKS instead.
		int toLegEnd = legEndX < 0 ? Integer.MAX_VALUE : Math.max(Math.abs(selfX - legEndX), Math.abs(selfY - legEndY));
		boolean due = toLegEnd <= TOPUP_TILES ? ticksSinceLeg >= MIN_LEG_TICKS : idleTicks >= IDLE_TICKS;
		if (!due) {
			return;
		}
		idleTicks = 0;
		if (!step()) {
			if (++failures >= MAX_FAILURES) {
				System.out.println("FarWalk: giving up on " + targetTileX + "," + targetTileY + " (" + remainingTiles() + " tiles short)");
				cancel();
			}
		} else {
			failures = 0;
		}
	}

	/**
	 * Keeps the map flag on the clicked tile, every frame while a far walk is
	 * running. Three things move or clear it: the server's CLEAR_MINIMAP_FLAG when
	 * a leg's route ends, ScriptRunner when the player stands on the flag, and the
	 * scene shift, which moves it by the chunk delta. Re-pinning after all of them
	 * is what makes the tile indicator and the minimap flag sit on the destination
	 * for the whole journey instead of jumping to the end of each leg.
	 */
	public static void pinFlag() {
		if (!active || PlayerList.self == null || client.gameState != 30) {
			return;
		}
		int sceneX = sceneTargetX();
		int sceneY = sceneTargetY();
		if (sceneX == 0 && sceneY == 0) {
			// 0,0 is how the client spells "no flag"; leave it alone there.
			return;
		}
		if (LoginManager.mapFlagX != sceneX || LoginManager.mapFlagY != sceneY) {
			if (Boolean.getBoolean("9lite.debugWalk")) {
				System.out.println("FarWalk: pin flag " + LoginManager.mapFlagX + "," + LoginManager.mapFlagY
					+ " -> " + sceneX + "," + sceneY);
			}
			LoginManager.mapFlagX = sceneX;
			LoginManager.mapFlagY = sceneY;
		}
	}

	public static void cancel() {
		// Give the marker back when the walk is dropped, so a walk that was given up
		// does not leave a flag on a tile nobody is heading for. A walk that ended by
		// arriving keeps it until the client clears it, as an ordinary click does.
		if (active) {
			int[] target = targetTile();
			if (target != null && LoginManager.mapFlagX == target[0] && LoginManager.mapFlagY == target[1]
				&& remainingTiles() > 0) {
				LoginManager.mapFlagX = 0;
				LoginManager.mapFlagY = 0;
			}
		}
		active = false;
		failures = 0;
		idleTicks = 0;
		legEndX = -1;
		legEndY = -1;
		ticksSinceLeg = 0;
	}

	private static boolean step() {
		if (!inGame()) {
			return false;
		}
		Player self = PlayerList.self;
		// For the log only: how long since the last leg, and whether the player was
		// still walking when this one went out (a top-up) or had stopped (a restart).
		final int waited = ticksSinceLeg;
		final int queued = self.movementQueueSize;
		int selfX = self.movementQueueX[0];
		int selfY = self.movementQueueY[0];
		int dx = sceneTargetX() - selfX;
		int dy = sceneTargetY() - selfY;
		int length = Math.max(Math.abs(dx), Math.abs(dy));
		if (length <= 0) {
			System.out.println("FarWalk: arrived at " + targetTileX + "," + targetTileY);
			cancel();
			return true;
		}
		// Plan the whole route first: PathFinder searches every tile of the loaded
		// scene, so the route already goes round walls, water and buildings. The
		// plan is not sent - one walk message carries 25 steps - so its first leg is
		// walked now and the next one is sent before that leg runs out, replanned
		// from the new position. This is what keeps the walk on route across the map
		// instead of following the straight line the click described.
		if (PathFinder.planPath(selfX, selfY, sceneTargetX(), sceneTargetY()) && PathFinder.plannedLength > 1) {
			int routeLength = PathFinder.plannedLength;
			int sendLength = Math.min(routeLength, LEG_TILES);
			// The queue is destination first and the tile next to the player last, so
			// the leg is the tail of the route, copied in that same order.
			System.arraycopy(PathFinder.plannedX, routeLength - sendLength, PathFinder.queueX, 0, sendLength);
			System.arraycopy(PathFinder.plannedY, routeLength - sendLength, PathFinder.queueY, 0, sendLength);
			// moveType 0 (MOVE_GAMECLICK): a far-walk leg is an ordinary world walk.
			ClientProt.sendMovePacket(sendLength, 0);
			// Remember where this leg ends, so the next one is sent before it runs out.
			legEndX = PathFinder.plannedX[routeLength - sendLength];
			legEndY = PathFinder.plannedY[routeLength - sendLength];
			ticksSinceLeg = 0;
			System.out.println("FarWalk: leg of " + sendLength + " tiles along a " + routeLength
				+ "-tile route -> " + sceneTargetX() + "," + sceneTargetY()
				+ " leg end " + legEndX + "," + legEndY
				+ " after " + waited + " ticks, queue " + queued
				+ " flag " + LoginManager.mapFlagX + "," + LoginManager.mapFlagY
				+ " (target scene " + sceneTargetX() + "," + sceneTargetY() + ")");
			lastTileX = selfX;
			lastTileY = selfY;
			idleTicks = 0;
			return true;
		}
		int leg = Math.min(length, LEG_TILES);
		// No route could be planned (the destination is walled off, or the collision
		// map does not cover it yet): fall back to the straight line in shrinking
		// legs, so the walk still makes progress where it can.
		for (int attempt = 0; attempt < 4; attempt++) {
			int step = leg - attempt * (leg / 4);
			if (step <= 0) {
				continue;
			}
			int toX = selfX + (int) Math.round((double) dx * step / length);
			int toY = selfY + (int) Math.round((double) dy * step / length);
			if (toX == selfX && toY == selfY) {
				continue;
			}
			if (toX < 0 || toY < 0 || toX >= SceneGraph.SIZE || toY >= SceneGraph.SIZE) {
				continue;
			}
			// moveType 0 (MOVE_GAMECLICK): a far-walk leg is an ordinary world walk.
			// It used to go out as MOVE_MINIMAPCLICK without that packet's 14 extra
			// bytes, which left the outbound stream 14 bytes short per leg.
			if (PathFinder.findPath(self.movementQueueY[0], 0, 0, true, 0, toX, 0, 0, 0, toY, self.movementQueueX[0])) {
				legEndX = toX;
				legEndY = toY;
				ticksSinceLeg = 0;
				System.out.println("FarWalk: leg " + step + " of " + length + " tiles -> " + toX + "," + toY
					+ " after " + waited + " ticks, queue " + queued);
				lastTileX = selfX;
				lastTileY = selfY;
				idleTicks = 0;
				return true;
			}
		}
		return false;
	}

	private static int sceneTargetX() {
		return targetTileX - Camera.originX;
	}

	private static int sceneTargetY() {
		return targetTileY - Camera.originY;
	}

	private static boolean inGame() {
		return client.gameState == 30 && PlayerList.self != null;
	}
}
