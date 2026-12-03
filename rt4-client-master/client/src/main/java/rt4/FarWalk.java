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
 * world tile, and every time the player comes to a stop the client walks to the
 * next leg of the line towards it - a leg short enough (16 tiles) that the
 * server accepts it whole. The scene recentres around the player as it goes, so
 * the target comes into range on its own; nothing needs to be loaded ahead of
 * time. Walking stops when the target is reached, when the player is blocked
 * three times in a row, when the plane changes, or on any other menu click.
 *
 * Nothing here is RuneLite code; the idea is a 9Lite addition, driven by the
 * GPU plugin's "Walk to far tiles" switch.
 */
package rt4;

public final class FarWalk {
	/** 2009scape's `MAX_PATHFIND_DISTANCE`; anything farther is clamped by it. */
	private static final int SERVER_REACH = 24;
	/** Tiles per leg. Chebyshev 16 is at most 22.6 tiles, inside the clamp. */
	private static final int LEG_TILES = 16;
	/** Ticks of standing still before the next leg is walked. */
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

	private FarWalk() {
	}

	/** True while a far click is being walked to. */
	public static boolean isActive() {
		return active;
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
			cancel();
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
		int selfX = PlayerList.self.movementQueueX[0];
		int selfY = PlayerList.self.movementQueueY[0];
		if (selfX != lastTileX || selfY != lastTileY) {
			// Still walking the leg that was asked for.
			lastTileX = selfX;
			lastTileY = selfY;
			idleTicks = 0;
			return;
		}
		if (++idleTicks < IDLE_TICKS) {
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

	public static void cancel() {
		active = false;
		failures = 0;
		idleTicks = 0;
	}

	private static boolean step() {
		if (!inGame()) {
			return false;
		}
		Player self = PlayerList.self;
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
		int leg = Math.min(length, LEG_TILES);
		// The straight line can run into a wall or a river; shorter legs give
		// the pathfinder something it can always reach.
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
				System.out.println("FarWalk: leg " + step + " of " + length + " tiles -> " + toX + "," + toY);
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
