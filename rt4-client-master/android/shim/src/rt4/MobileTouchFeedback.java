package rt4;

/**
 * Android-only touch feedback matching OSRS Mobile. This class ships in the
 * APK-only shim jar, not in client-1.2.0.jar, so the desktop build draws no
 * highlights or tap circles.
 * a short highlight around the
 * entity or object the player taps, and a tap indicator circle (red for an
 * interaction, yellow for a plain walk). Drawn on the game view right after
 * the 3D scene and before the interfaces.
 *
 * <p>The tap circle matches the OSRS Mobile gif on the wiki: a solid filled
 * circle at the tap point that starts at about 5% of the view height, grows to
 * twice that radius and fades out over 400 ms.</p>
 */
public final class MobileTouchFeedback {
	private static final long HIGHLIGHT_MS = 1600L;
	private static final long TAP_MS = 400L;
	private static final float TAP_RADIUS_FRACTION = 0.05f;
	private static final float TAP_GROWTH = 2.0f;

	private static final int NONE = 0;
	private static final int LOC = 1;
	private static final int NPC = 2;
	private static final int OBJ = 3;
	private static final int PLAYER = 4;

	private static final int COLOR_NPC = 0xFFFF00;
	private static final int COLOR_LOC = 0x00A0FF;
	private static final int COLOR_OBJ = 0xFF7F00;
	private static final int COLOR_PLAYER = 0xFFFFFF;
	private static final int COLOR_TAP_INTERACT = 0xFF0000;
	private static final int COLOR_TAP_WALK = 0xFFFF00;

	private static int targetType = NONE;
	private static int entityIndex = -1;
	private static int worldTileX;
	private static int worldTileY;
	private static long targetStart;

	private static int ringX;
	private static int ringY;
	private static int ringColor;
	private static long ringStart;

	private MobileTouchFeedback() {
	}

	/**
	 * Records the target of a resolved menu action. Called for both a plain
	 * left click and a choice from the right-click menu.
	 */
	public static void onAction(int actionCode, int keyInt, int arg1, int arg2, boolean fromMenu) {
		final long now = System.currentTimeMillis();
		boolean interact = false;
		switch (actionCode) {
			case MiniMenu.LOC_ACTION_1:
			case MiniMenu.LOC_ACTION_2:
			case MiniMenu.LOC_ACTION_3:
			case MiniMenu.LOC_ACTION_4:
			case MiniMenu.LOC_ACTION_5:
			case MiniMenu.LOC_ACTION_EXAMINE:
			case MiniMenu.OBJ_LOC_ACTION:
				targetType = LOC;
				entityIndex = -1;
				worldTileX = Camera.originX + arg1;
				worldTileY = Camera.originY + arg2;
				interact = true;
				break;
			case MiniMenu.NPC_ACTION_1:
			case MiniMenu.NPC_ACTION_2:
			case MiniMenu.NPC_ACTION_3:
			case MiniMenu.NPC_ACTION_4:
			case MiniMenu.NPC_ACTION_5:
			case MiniMenu.NPC_EXAMINE:
			case MiniMenu.OBJ_NPC_ACTION:
				if (keyInt >= 0 && keyInt < NpcList.npcs.length && NpcList.npcs[keyInt] != null) {
					targetType = NPC;
					entityIndex = keyInt;
					interact = true;
				}
				break;
			case MiniMenu.OBJSTACK_ACTION_1:
			case MiniMenu.OBJSTACK_ACTION_2:
			case MiniMenu.OBJ_EXAMINE:
			case MiniMenu.OBJ_OBJSTACK_ACTION:
				targetType = OBJ;
				entityIndex = -1;
				worldTileX = Camera.originX + arg1;
				worldTileY = Camera.originY + arg2;
				interact = true;
				break;
			case MiniMenu.PLAYER_ACTION_1:
			case MiniMenu.PLAYER_ACTION_BLOCK:
			case MiniMenu.PLAYER_ACTION_TRADE:
			case MiniMenu.PLAYER_REQ_ASSIST_ACTION:
			case MiniMenu.PLAYER_FOLLOW_ACTION:
			case MiniMenu.PLAYER_ACTION_5:
			case MiniMenu.OBJ_PLAYER_ACTION:
				if (keyInt >= 0 && keyInt < PlayerList.players.length && PlayerList.players[keyInt] != null
					&& PlayerList.players[keyInt] != PlayerList.self) {
					targetType = PLAYER;
					entityIndex = keyInt;
					interact = true;
				}
				break;
			default:
				break;
		}
		if (interact) {
			targetStart = now;
			if (!fromMenu) {
				showRing(Mouse.clickX, Mouse.clickY, COLOR_TAP_INTERACT, now);
			}
		} else if (actionCode == MiniMenu.WALK_HERE) {
			targetType = NONE;
			if (!fromMenu) {
				showRing(Mouse.clickX, Mouse.clickY, COLOR_TAP_WALK, now);
			}
		}
	}

	private static void showRing(int x, int y, int color, long now) {
		ringX = x;
		ringY = y;
		ringColor = color;
		ringStart = now;
	}

	/** Draws the active highlight and tap indicator on the game view. */
	public static void draw() {
		if (client.gameState != 30 || PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		drawTarget(now);
		drawTap(now);
	}

	private static void drawTarget(long now) {
		if (targetType == NONE || now - targetStart > HIGHLIGHT_MS) {
			return;
		}
		int sceneX;
		int sceneY;
		int size = 1;
		int color;
		switch (targetType) {
			case NPC: {
				if (entityIndex < 0 || entityIndex >= NpcList.npcs.length) {
					return;
				}
				final Npc npc = NpcList.npcs[entityIndex];
				if (npc == null) {
					return;
				}
				sceneX = npc.xFine >> 7;
				sceneY = npc.yFine >> 7;
				size = npc.type.size;
				color = COLOR_NPC;
				break;
			}
			case PLAYER: {
				if (entityIndex < 0 || entityIndex >= PlayerList.players.length) {
					return;
				}
				final Player player = PlayerList.players[entityIndex];
				if (player == null || player == PlayerList.self) {
					return;
				}
				sceneX = player.xFine >> 7;
				sceneY = player.yFine >> 7;
				size = player.getSize();
				color = COLOR_PLAYER;
				break;
			}
			case LOC:
				sceneX = worldTileX - Camera.originX;
				sceneY = worldTileY - Camera.originY;
				color = COLOR_LOC;
				break;
			case OBJ:
				sceneX = worldTileX - Camera.originX;
				sceneY = worldTileY - Camera.originY;
				color = COLOR_OBJ;
				break;
			default:
				return;
		}
		if (sceneX < 0 || sceneX >= 104 || sceneY < 0 || sceneY >= 104) {
			return;
		}
		final int span = Math.max(1, Math.min(size, 5)) * 128;
		final int x0 = sceneX * 128;
		final int y0 = sceneY * 128;
		final int[] nw = project(x0, y0);
		final int[] ne = project(x0 + span, y0);
		final int[] se = project(x0 + span, y0 + span);
		final int[] sw = project(x0, y0 + span);
		if (nw == null || ne == null || se == null || sw == null) {
			return;
		}
		final int[] xs = {nw[0], ne[0], se[0], sw[0]};
		final int[] ys = {nw[1], ne[1], se[1], sw[1]};
		LiteOverlay.fillPolygon(xs, ys, color, 70);
		LiteOverlay.drawLine(xs[0], ys[0], xs[1], ys[1], color, 2);
		LiteOverlay.drawLine(xs[1], ys[1], xs[2], ys[2], color, 2);
		LiteOverlay.drawLine(xs[2], ys[2], xs[3], ys[3], color, 2);
		LiteOverlay.drawLine(xs[3], ys[3], xs[0], ys[0], color, 2);
	}

	private static int[] project(int xFine, int yFine) {
		final int[] point = LiteProjection.project(xFine, yFine, 0);
		if (point == null) {
			return null;
		}
		if (point[0] < Camera.viewportX || point[0] >= Camera.viewportX + Camera.viewportWidth
			|| point[1] < Camera.viewportY || point[1] >= Camera.viewportY + Camera.viewportHeight) {
			return null;
		}
		return point;
	}

	private static void drawTap(long now) {
		if (ringColor == 0) {
			return;
		}
		final long elapsed = now - ringStart;
		if (elapsed > TAP_MS) {
			return;
		}
		if (ringX < Camera.viewportX || ringX >= Camera.viewportX + Camera.viewportWidth
			|| ringY < Camera.viewportY || ringY >= Camera.viewportY + Camera.viewportHeight) {
			return;
		}
		final float t = elapsed / (float) TAP_MS;
		final int height = Camera.viewportHeight > 0 ? Camera.viewportHeight : GameShell.canvasHeight;
		final int base = Math.max(16, Math.round(height * TAP_RADIUS_FRACTION));
		final int radius = Math.round(base * (1.0f + (TAP_GROWTH - 1.0f) * t));
		final int alpha = Math.round((1.0f - t) * 255.0f);
		if (radius <= 0 || alpha <= 0) {
			return;
		}
		for (int dy = -radius; dy <= radius; dy++) {
			final int half = (int) Math.sqrt((double) (radius * radius - dy * dy));
			LiteOverlay.fillRect(ringX - half, ringY + dy, half * 2 + 1, 1, ringColor, alpha);
		}
	}
}
