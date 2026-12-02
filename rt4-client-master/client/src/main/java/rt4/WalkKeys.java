/*
 * 9Lite WASD movement (not RuneLite code).
 *
 * RuneLite has no core plugin for this; the plugin-hub "WASD Movement" plugin is
 * the behavioural reference: W, A, S and D walk the player one tile in the
 * direction they point *on screen*, so the keys follow the camera as it turns,
 * and holding a key walks on.
 *
 * The walk itself is the client's own. A left-click on a tile ends up in
 * `MiniMenu.setWalkDestination`, which stores the destination and lets the path
 * search run on the next tick, so these keys go through that same door instead
 * of sending anything of their own.
 *
 * The screen-to-world turn is the renderer's: `SoftwareModel.render` rotates a
 * world offset (dx, dz) into screen space with the sine and cosine of
 * `Camera.cameraYaw` (16.16 fixed point):
 *
 *     screenX =  dx * cos + dz * sin
 *     depth   =  dz * cos - dx * sin
 *
 * so the inverse, used here, is
 *
 *     dx = screenX * cos - depth * sin
 *     dz = screenX * sin + depth * cos
 *
 * with screen y running down the screen, which is -depth.
 */
package rt4;

public final class WalkKeys {

	private WalkKeys() {
	}

	/**
	 * Walks one tile in a screen direction: {@code x} is right and {@code y} is
	 * down, each -1, 0 or 1.
	 *
	 * <p>With {@code diagonal} off only the dominant axis of the direction is
	 * used, so pressing W with D held still walks straight; with it on both
	 * components are kept and the player walks diagonally.</p>
	 *
	 * @return whether a walk was started, so the caller can swallow the key
	 */
	public static boolean step(int x, int y, boolean diagonal) {
		if (PlayerList.self == null || Player.plane < 0 || x == 0 && y == 0) {
			return false;
		}
		// The chat line and dialogs own the keyboard while they are up: a "w"
		// must type, not walk. `isFocused()` alone is not that test - the line is
		// focused while it shows "Press Enter to Chat...", as Key Remapping's own
		// typing check (`!ChatInput.isLocked()`) shows.
		if (ChatInput.isFocused() && !ChatInput.isLocked() || ChatInput.isDialogOpen()) {
			return false;
		}

		final int sin = MathUtils.sin[Camera.cameraYaw & 0x7FF];
		final int cos = MathUtils.cos[Camera.cameraYaw & 0x7FF];

		x = Math.max(-1, Math.min(1, x));
		y = Math.max(-1, Math.min(1, y));
		final int depth = -y;

		int dx = (x * cos - depth * sin) >> 16;
		int dz = (x * sin + depth * cos) >> 16;
		dx = Math.max(-1, Math.min(1, dx));
		dz = Math.max(-1, Math.min(1, dz));

		if (!diagonal) {
			if (Math.abs(dx) >= Math.abs(dz)) {
				dz = 0;
			} else {
				dx = 0;
			}
		}

		// Player coordinates are scene coordinates, the space the path search
		// expects (the same tiles the cursor picks).
		final int tileX = (PlayerList.self.xFine >> 7) + dx;
		final int tileY = (PlayerList.self.yFine >> 7) + dz;
		if (tileX < 0 || tileY < 0 || tileX >= SceneGraph.SIZE || tileY >= SceneGraph.SIZE) {
			return false;
		}

		MiniMenu.setWalkDestination(Player.plane, tileX, tileY);
		return true;
	}
}
