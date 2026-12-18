package rt4;

/**
 * 9Lite: takes the client's own copy of a ground item out once the bag has it (step 645).
 *
 * <p>A take the server accepts puts the item in the backpack, but the pile can stay on the
 * floor. The server sends a removal for a public item, and for a private one only when its
 * dropper is near; a drop with no dropper therefore goes from the server without a word to
 * the client. The client then draws - and clicks - an item that is gone, and the next take on
 * that tile is answered with silence. Measured in step 644: the take works (the bag goes from
 * 2 to 3 of the same item) and the next take on the same tile does nothing.</p>
 *
 * <p>So a take remembers its item and tile. This class watches the backpack for a few seconds:
 * when the count of that item rises the take worked, and one unit comes out of the client's own
 * stack, exactly as {@code OBJ_DEL} would have done it. A take that was refused (out of reach,
 * not enough space, too late) leaves the bag alone, so a real pile is never removed.</p>
 */
public final class TakenPile {

	/** How long a take is watched. The bag update follows within a tick or two. */
	private static final long WINDOW_MS = 4000L;
	/**
	 * How long to wait after the bag changes for the server's own removal. The
	 * server sends it in the same tick as the bag update when it sends one at
	 * all; clearing locally before it arrives would remove a second item from a
	 * tile that holds two separate piles of the same item.
	 */
	private static final long SERVER_DEL_GRACE_MS = 1200L;

	private static int objId = -1;
	private static int tileX = -1;
	private static int tileY = -1;
	private static int plane = 0;
	private static int bagBefore = -1;
	/**
	 * The pile's amount when the take was sent. A take from a stack makes the server
	 * send the new amount, which the client applies; the amount no longer matches then,
	 * and nothing is removed here - only a pile the server left alone is cleared.
	 */
	private static int amountBefore = -1;
	private static long deadline = 0L;
	/** Whether the bag has shown the item, and when it first did. */
	private static boolean bagChanged = false;
	private static long bagChangedAt = 0L;

	private TakenPile() {
	}

	/**
	 * Notes a take that was just sent. World tiles are given as scene tiles, the way
	 * {@code MiniMenu} sends its ground item packet.
	 */
	public static void requested(int id, int x, int y) {
		objId = id;
		tileX = x;
		tileY = y;
		plane = Player.plane;
		bagBefore = bagCount(id);
		amountBefore = amountOnTile(id, x, y);
		deadline = MonotonicClock.currentTimeMillis() + WINDOW_MS;
		bagChanged = false;
		bagChangedAt = 0L;
		if (Boolean.getBoolean("9lite.debugObj")) {
			System.out.println("Take pile: watching " + id + " at " + x + "," + y + " plane " + plane
				+ ", bag has " + bagBefore);
		}
	}

	/** Runs every tick; see {@code client.mainLoop}. */
	public static void loop() {
		if (objId < 0) {
			return;
		}
		final int now = bagCount(objId);
		// A take can never put more in the bag than the pile held, so a bigger jump is
		// the bag being filled from elsewhere (a login sync) and clears nothing.
		if (!bagChanged && now > bagBefore && bagBefore >= 0 && amountBefore > 0 && now - bagBefore <= amountBefore) {
			bagChanged = true;
			bagChangedAt = MonotonicClock.currentTimeMillis();
			if (Boolean.getBoolean("9lite.debugObj")) {
				System.out.println("Take pile: bag has " + now + " of " + objId + " (was " + bagBefore
					+ "), waiting for server removal at " + tileX + "," + tileY);
			}
		}
		if (bagChanged) {
			if (MonotonicClock.currentTimeMillis() - bagChangedAt >= SERVER_DEL_GRACE_MS) {
				if (Boolean.getBoolean("9lite.debugObj")) {
					System.out.println("Take pile: no server removal for " + objId + " at " + tileX + "," + tileY
						+ ", clearing one");
				}
				clearOne();
				forget();
			}
			return;
		}
		if (MonotonicClock.currentTimeMillis() >= deadline) {
			if (Boolean.getBoolean("9lite.debugObj")) {
				System.out.println("Take pile: " + objId + " at " + tileX + "," + tileY
					+ " left, bag still has " + now);
			}
			forget();
		}
	}

	/**
	 * The server sent its own removal for a tile. If it matches the take being
	 * watched, that removal is the take: stop watching so the fallback does not
	 * remove a second pile of the same item from the tile.
	 */
	public static void serverRemoved(int id, int x, int y) {
		if (objId == id && tileX == x && tileY == y && plane == Player.plane) {
			if (Boolean.getBoolean("9lite.debugObj")) {
				System.out.println("Take pile: server removed " + id + " at " + x + "," + y
					+ ", stopping watch");
			}
			forget();
		}
	}

	/** Takes one unit of the item out of the tile's own list, the way {@code OBJ_DEL} unlinks one. */
	private static void clearOne() {
		if (plane < 0 || plane >= SceneGraph.objStacks.length) {
			return;
		}
		if (tileX < 0 || tileY < 0 || tileX >= SceneGraph.objStacks[plane].length
			|| tileY >= SceneGraph.objStacks[plane][tileX].length) {
			return;
		}
		final LinkedList stack = SceneGraph.objStacks[plane][tileX][tileY];
		if (stack == null) {
			return;
		}
		for (ObjStackNode node = (ObjStackNode) stack.head(); node != null; node = (ObjStackNode) stack.next()) {
			final ObjStack obj = node.value;
			if (obj.type != objId || obj.amount != amountBefore) {
				continue;
			}
			if (obj.amount > 1) {
				obj.amount--;
			} else {
				node.unlink();
				if (stack.head() == null) {
					SceneGraph.objStacks[plane][tileX][tileY] = null;
				}
			}
			// The same call the OBJ_DEL branch makes: it rebuilds the drawn stack from the list.
			Protocol.spawnGroundObject(tileY, tileX);
			return;
		}
	}

	/** The amount of an item on a scene tile, or -1 when the tile holds none. */
	private static int amountOnTile(int id, int x, int y) {
		if (plane < 0 || plane >= SceneGraph.objStacks.length) {
			return -1;
		}
		if (x < 0 || y < 0 || x >= SceneGraph.objStacks[plane].length
			|| y >= SceneGraph.objStacks[plane][x].length) {
			return -1;
		}
		final LinkedList stack = SceneGraph.objStacks[plane][x][y];
		for (ObjStackNode node = stack == null ? null : (ObjStackNode) stack.head(); node != null;
			node = (ObjStackNode) stack.next()) {
			if (node.value.type == id) {
				return node.value.amount;
			}
		}
		return -1;
	}

	/** How many of an item the backpack holds, or -1 when the bag is not built yet. */
	private static int bagCount(int id) {
		final Component bag = InterfaceList.getComponent(InventoryBounds.INVENTORY_COMPONENT_ID);
		if (bag == null || bag.objTypes == null || bag.objCounts == null) {
			return -1;
		}
		int total = 0;
		for (int slot = 0; slot < bag.objTypes.length && slot < bag.objCounts.length; slot++) {
			if (bag.objTypes[slot] - 1 == id) {
				total += bag.objCounts[slot];
			}
		}
		return total;
	}

	private static void forget() {
		objId = -1;
		tileX = -1;
		tileY = -1;
		bagBefore = -1;
		amountBefore = -1;
		bagChanged = false;
		bagChangedAt = 0L;
	}
}
