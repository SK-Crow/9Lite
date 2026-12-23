package rt4;

/**
 * 9Lite (step 850): predicts the route the 2009scape server's walk A* takes to a
 * destination tile, so the client knows whether a walk leg can cross a chunk
 * edge without the server bending the route.
 *
 * <p>2009scape's {@code SmartPathfinder.checkSingleTraversalAstar} estimates the
 * remaining distance to {@code end.sceneX} / {@code end.sceneY}: the destination
 * relative to the destination's own 8-tile chunk, while the tiles it searches are
 * relative to the player's chunk. The estimate is therefore off by 8 tiles for
 * each chunk between the player and the destination, and because a tile is only
 * relaxed once the route found can take extra steps (step 849: the rock click
 * that stepped north first). A leg that ends in the player's chunk has no error
 * and one that ends one step over the edge is a single move; a longer leg can be
 * bent.</p>
 *
 * <p>This class runs the same search on the client collision map and returns the
 * cost of the route the server would walk (a straight step costs 1, a diagonal
 * step 2). {@link MiniMenu#planLeg} accepts a leg only when that cost is no more
 * than the cost of the client's own planned route to the same tile, so the
 * server's route cannot be a detour. The neighbour order, the heap (a copy of
 * java.util.PriorityQueue, ties included), the collision flags and the heuristic
 * follow the server code; {@link SmartDestination} already does the same for the
 * object interaction search.</p>
 *
 * <p>The server's grid is the 13 x 13 chunk window around the player's chunk,
 * which is the client scene inset by {@link SceneGraph#TILE_OFFSET}; tiles here
 * are in that grid's coordinates (0..103, the player's chunk at 48..55).</p>
 */
public final class ServerWalk {
	private static final int W = 104;

	/* Neighbour order of the server's A*: S, W, N, E, SW, NW, SE, NE. */
	private static final int[] DX = {0, -1, 0, 1, -1, -1, 1, 1};
	private static final int[] DY = {-1, 0, 1, 0, -1, 1, -1, 1};
	private static final int[] MASK = {0x12C0102, 0x12C0108, 0x12C0120, 0x12C0180,
		0x12C010E, 0x12C0138, 0x12C0183, 0x12C01E0};
	private static final int[] DIAG_X = {0, 0, 0, 0, 0x12C0108, 0x12C0108, 0x12C0180, 0x12C0180};
	private static final int[] DIAG_Y = {0, 0, 0, 0, 0x12C0102, 0x12C0120, 0x12C0102, 0x12C0120};

	/** Heap copy, the same layout as {@link SmartDestination}'s. */
	private static final int[] heap = new int[W * W + 8];
	private static final byte[] seen = new byte[W * W];
	private static int heapSize;
	/** The server's biased heuristic target (see the class comment). */
	private static int targetX;
	private static int targetY;

	private ServerWalk() {
	}

	/**
	 * Cost of the route the server's walk A* takes from one scene tile to
	 * another, or -1 when it finds none (or the tiles are outside the server's
	 * grid). Only the plain walk the server runs for a size-1 player is modelled.
	 */
	public static int routeCost(int startSceneX, int startSceneY, int destSceneX, int destSceneY) {
		final int plane = Player.plane;
		if (plane < 0 || plane >= PathFinder.collisionMaps.length || PathFinder.collisionMaps[plane] == null) {
			return -1;
		}
		final CollisionMap map = PathFinder.collisionMaps[plane];
		final int off = SceneGraph.TILE_OFFSET;
		final int startX = startSceneX - off;
		final int startY = startSceneY - off;
		final int destX = destSceneX - off;
		final int destY = destSceneY - off;
		if (startX < 0 || startX >= W || startY < 0 || startY >= W || destX < 0 || destX >= W || destY < 0 || destY >= W) {
			return -1;
		}
		// end.sceneX/end.sceneY on the server: the destination relative to its own
		// chunk, expressed in the player's chunk grid.
		targetX = destX + 8 * ((startX >> 3) - (destX >> 3));
		targetY = destY + 8 * ((startY >> 3) - (destY >> 3));
		java.util.Arrays.fill(seen, (byte) 0);
		heapSize = 0;
		seen[startX * W + startY] = 99;
		heapAdd(startX << 8 | startY);
		final int[][] flags = map.flags;
		while (heapSize > 0) {
			final int p = heapPoll();
			final int curCost = p >> 16 & 0xFF;
			final int curX = p >> 8 & 0xFF;
			final int curY = p & 0xFF;
			if (curX == destX && curY == destY) {
				return curCost;
			}
			final int newCost = curCost + 1;
			final int absX = curX + off;
			final int absY = curY + off;
			for (int d = 0; d < 8; d++) {
				final int nx = curX + DX[d];
				final int ny = curY + DY[d];
				if (nx < 0 || nx >= W || ny < 0 || ny >= W || seen[nx * W + ny] != 0) {
					continue;
				}
				final int ax = nx + off;
				final int ay = ny + off;
				if ((flags[ax][ay] & MASK[d]) != 0) {
					continue;
				}
				final boolean diagonal = DX[d] != 0 && DY[d] != 0;
				if (diagonal) {
					if ((flags[curX + DX[d] + off][absY] & DIAG_X[d]) != 0) {
						continue;
					}
					if ((flags[absX][curY + DY[d] + off] & DIAG_Y[d]) != 0) {
						continue;
					}
				}
				seen[nx * W + ny] = 1;
				heapAdd((newCost + (diagonal ? 1 : 0)) << 16 | nx << 8 | ny);
			}
		}
		return -1;
	}

	/** f = step cost + Chebyshev distance to the server's biased target. */
	private static double score(int p) {
		final int cost = p >> 16 & 0xFF;
		final int x = p >> 8 & 0xFF;
		final int y = p & 0xFF;
		return cost + Math.max(Math.abs(targetX - x), Math.abs(targetY - y));
	}

	private static int compare(int a, int b) {
		final double fa = score(a);
		final double fb = score(b);
		if (fa < fb) {
			return -1;
		}
		if (fb < fa) {
			return 1;
		}
		return 0;
	}

	private static void heapAdd(int value) {
		int k = heapSize++;
		while (k > 0) {
			final int parent = k - 1 >>> 1;
			final int e = heap[parent];
			if (compare(value, e) >= 0) {
				break;
			}
			heap[k] = e;
			k = parent;
		}
		heap[k] = value;
	}

	private static int heapPoll() {
		final int head = heap[0];
		final int last = heap[--heapSize];
		if (heapSize > 0) {
			int k = 0;
			final int half = heapSize >>> 1;
			while (k < half) {
				int child = (k << 1) + 1;
				int c = heap[child];
				final int right = child + 1;
				if (right < heapSize && compare(heap[right], c) < 0) {
					c = heap[right];
					child = right;
				}
				if (compare(last, c) <= 0) {
					break;
				}
				heap[k] = c;
				k = child;
			}
			heap[k] = last;
		}
		return head;
	}
}
