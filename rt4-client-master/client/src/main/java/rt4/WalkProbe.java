/*
 * 9Lite: per-tick walk trace, enabled with -D9lite.debugWalk=true.
 *
 * The north/east "invisible wall" report has two possible shapes and they look
 * the same in the existing `Pos:` line: either the client keeps consuming its
 * own movement queue while the body does not move, or the server keeps sending
 * the player back to a tile he has already walked off. This prints the fields
 * that tell them apart - xFine (where the body is), movementQueue[0] and the
 * queue length (where the client thinks it is going), and a count of inbound
 * server teleports - once a tick while anything is moving, and every ten ticks
 * while nothing is.
 *
 * Nothing here changes behaviour; without the property it costs one static
 * boolean read per tick.
 */
package rt4;

public final class WalkProbe {
	private static final boolean ENABLED = Boolean.getBoolean("9lite.debugWalk");

	private static int ticks = 0;
	private static int lastXFine = -1;
	private static int lastYFine = -1;
	private static int lastQueueX = -1;
	private static int lastQueueY = -1;
	private static int lastQueueSize = -1;
	private static int corrections = 0;
	private static int lastReportedCorrections = 0;

	private WalkProbe() {
	}

	/** Called once per game tick from the client loop. */
	public static void tick() {
		if (!ENABLED) {
			return;
		}
		Player self = PlayerList.self;
		if (self == null || client.gameState != 30) {
			return;
		}
		ticks++;
		boolean changed = self.xFine != lastXFine || self.yFine != lastYFine
			|| self.movementQueueX[0] != lastQueueX || self.movementQueueY[0] != lastQueueY
			|| self.movementQueueSize != lastQueueSize;
		boolean corrected = corrections != lastReportedCorrections;
		if (changed || corrected || ticks % 10 == 0) {
			// xFine is in 128ths of a tile; movementQueue[0] is the tile the
			// client is walking towards, not the tile it is on.
			System.out.println("WalkTick: body " + (Camera.originX + (self.xFine >> 7)) + "," + (Camera.originY + (self.yFine >> 7))
				+ " fine " + self.xFine + "," + self.yFine
				+ " queue " + self.movementQueueX[0] + "," + self.movementQueueY[0] + " len " + self.movementQueueSize
				+ " seq " + self.movementSeqId + " corrections " + corrections
				+ " scene " + SceneGraph.SIZE + " inset " + SceneGraph.TILE_OFFSET
				+ " origin " + Camera.originX + "," + Camera.originY);
		}
		lastXFine = self.xFine;
		lastYFine = self.yFine;
		lastQueueX = self.movementQueueX[0];
		lastQueueY = self.movementQueueY[0];
		lastQueueSize = self.movementQueueSize;
		lastReportedCorrections = corrections;
	}

	/** An inbound packet that moved the local player to a tile outright. */
	public static void serverTeleport(String source, int sceneX, int sceneY) {
		if (!ENABLED) {
			return;
		}
		corrections++;
		System.out.println("WalkServer: " + source + " -> scene " + sceneX + "," + sceneY
			+ " world " + (Camera.originX + sceneX) + "," + (Camera.originY + sceneY)
			+ " (#" + corrections + ")");
	}
}
