package rt4;

/**
 * 9Lite (step 844): the server's rule for the tile a player interacts with a
 * scenery object from. 2009scape's SmartPathfinder runs an A* (a straight step
 * costs 1, a diagonal step costs 2, the estimate is the Chebyshev distance to
 * the object) and stops at the first tile it pops that passes the object's
 * interaction test. The client's CollisionMap has the same three tests
 * (isAtWall, isAtWallDecor, isInsideOrOutsideRect) as the server's
 * canDoorInteract, canDecorationInteract and canInteract, so the same search
 * on the client collision map finds the tile the server will pick from a given
 * start tile. The client walks to that tile and shows it as the destination
 * marker, so the marker and the tile the server's script uses are the same.
 *
 * The client scene can be larger than the server's 104 x 104 grid; that grid
 * is the 13 x 13 chunk window, which is the client scene area inset by
 * {@link SceneGraph#TILE_OFFSET}. Tiles here are kept in the server's grid
 * coordinates (0..103, the player's chunk at 48..55) and moved into client
 * scene coordinates only for the collision lookups.
 */
public final class SmartDestination {
	private static final int W = 104;

	/** The heap is a copy of java.util.PriorityQueue's, so ties pop the same way. */
	private static final int[] heap = new int[W * W + 8];
	private static final byte[] visited = new byte[W * W];
	private static int heapSize;
	/** The object's tile in the server's grid coordinates (the A* estimate). */
	private static int destSceneX;
	private static int destSceneY;

	/** Client scene tile the server will use, or -1 when the search found none. */
	public static int tileX = -1;
	public static int tileY = -1;

	/* Neighbour order of the server's A*: S, W, N, E, SW, NW, SE, NE. */
	private static final int[] DX = {0, -1, 0, 1, -1, -1, 1, 1};
	private static final int[] DY = {-1, 0, 1, 0, -1, 1, -1, 1};
	private static final int[] MASK = {0x12C0102, 0x12C0108, 0x12C0120, 0x12C0180,
		0x12C010E, 0x12C0138, 0x12C0183, 0x12C01E0};
	private static final int[] DIAG_X = {0, 0, 0, 0, 0x12C0108, 0x12C0108, 0x12C0180, 0x12C0180};
	private static final int[] DIAG_Y = {0, 0, 0, 0, 0x12C0102, 0x12C0120, 0x12C0102, 0x12C0120};

	/**
	 * Finds the client scene tile the server will interact with the object from,
	 * starting at the tile the player is on. {@code locX} and {@code locY} are
	 * the object's tiles in client scene coordinates.
	 */
	public static boolean find(long key, int locX, int locY) {
		tileX = -1;
		tileY = -1;
		final int shape = (int) key >> 14 & 0x1F;
		final int angle = (int) key >> 20 & 0x3;
		final int id = (int) (key >>> 32) & Integer.MAX_VALUE;
		final int sizeX;
		final int sizeY;
		final int type;
		final int rotation;
		int walkingFlag;
		if (shape == 10 || shape == 11 || shape == 22) {
			LocType locType = LocTypeList.get(id);
			if (angle == 0 || angle == 2) {
				sizeY = locType.length;
				sizeX = locType.width;
			} else {
				sizeY = locType.width;
				sizeX = locType.length;
			}
			walkingFlag = locType.blocksides;
			if (angle != 0) {
				walkingFlag = (walkingFlag << angle & 0xF) + (walkingFlag >> 4 - angle);
			}
			type = 0;
			rotation = 0;
		} else {
			sizeX = 0;
			sizeY = 0;
			type = shape + 1;
			rotation = angle;
			walkingFlag = 0;
		}
		Player self = PlayerList.self;
		final int plane = Player.plane;
		if (self == null || plane < 0 || plane >= PathFinder.collisionMaps.length || PathFinder.collisionMaps[plane] == null) {
			return false;
		}
		final CollisionMap map = PathFinder.collisionMaps[plane];
		final int off = SceneGraph.TILE_OFFSET;
		destSceneX = locX - off;
		destSceneY = locY - off;
		final int startX = self.movementQueueX[0] - off;
		final int startY = self.movementQueueY[0] - off;
		if (startX < 0 || startX >= W || startY < 0 || startY >= W) {
			return false;
		}
		java.util.Arrays.fill(visited, (byte) 0);
		heapSize = 0;
		visited[startX * W + startY] = 1;
		heapAdd(startX << 8 | startY);
		int[][] flags = map.flags;
		while (heapSize > 0) {
			final int p = heapPoll();
			final int curCost = p >> 16 & 0xFF;
			final int curX = p >> 8 & 0xFF;
			final int curY = p & 0xFF;
			final int absX = curX + off;
			final int absY = curY + off;
			if (curX == destSceneX && curY == destSceneY) {
				tileX = absX;
				tileY = absY;
				return true;
			}
			if (type != 0) {
				if ((type < 5 || type == 10) && map.isAtWall(locY, absX, absY, locX, type - 1, 1, rotation)) {
					tileX = absX;
					tileY = absY;
					return true;
				}
				if (type < 10 && map.isAtWallDecor(locY, type - 1, locX, absY, 1, rotation, absX)) {
					tileX = absX;
					tileY = absY;
					return true;
				}
			}
			if (sizeX != 0 && sizeY != 0 && map.isInsideOrOutsideRect(locX, absY, absX, 1, sizeX, walkingFlag, locY, sizeY)) {
				tileX = absX;
				tileY = absY;
				return true;
			}
			final int newCost = curCost + 1;
			for (int d = 0; d < 8; d++) {
				final int nx = curX + DX[d];
				final int ny = curY + DY[d];
				if (nx < 0 || nx >= W || ny < 0 || ny >= W || visited[nx * W + ny] != 0) {
					continue;
				}
				final int ax = nx + off;
				final int ay = ny + off;
				if ((flags[ax][ay] & MASK[d]) != 0) {
					continue;
				}
				if (DX[d] != 0 && DY[d] != 0) {
					// The server checks both side tiles of a diagonal step too.
					if ((flags[curX + DX[d] + off][absY] & DIAG_X[d]) != 0) {
						continue;
					}
					if ((flags[absX][curY + DY[d] + off] & DIAG_Y[d]) != 0) {
						continue;
					}
				}
				visited[nx * W + ny] = 1;
				heapAdd(newCost + (DX[d] != 0 && DY[d] != 0 ? 1 : 0) << 16 | nx << 8 | ny);
			}
		}
		return false;
	}

	/** f = step cost + Chebyshev distance to the object tile, as on the server. */
	private static double score(int p) {
		final int cost = p >> 16 & 0xFF;
		final int x = p >> 8 & 0xFF;
		final int y = p & 0xFF;
		return cost + Math.max(Math.abs(destSceneX - x), Math.abs(destSceneY - y));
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
