package rt4;

/**
 * 9Lite: world to screen projection for the shell's overlays.
 *
 * <p>RT4 does not expose the projection it uses for overhead text, head icons
 * and hint arrows, but it is {@link ScriptRunner#projectToScreen}: subtract the
 * render camera, rotate the point by the camera yaw, tilt it by the camera
 * pitch over its distance from the camera, then divide by that distance to get
 * a screen offset from the viewport centre. That is the same maths the scene's
 * perspective view is set up with, so a point projected here lands on the
 * pixel the game drew it at, at any zoom, pitch, size and window mode.</p>
 *
 * <p>The shell calls this from {@code LiteHooks.drawOverlays()}, inside the
 * frame, so {@code Camera.viewport*} and {@code ScriptRunner.viewportZoom} are
 * the values that frame was rendered with.</p>
 */
public final class LiteProjection {
	private LiteProjection() {
	}

	/**
	 * Projects a point in scene fine coordinates to canvas pixels.
	 *
	 * @param xFine  x in 1/128 tiles, as {@link PathingEntity#xFine}
	 * @param yFine  y in 1/128 tiles, as {@link PathingEntity#yFine}
	 * @param height height above the terrain, in the same units the client uses
	 *               for overhead text (0 is the tile surface)
	 * @return {x, y} in canvas pixels, y growing downwards, or null when the
	 *         point is behind the camera or outside the loaded scene
	 */
	public static int[] project(int xFine, int yFine, int height) {
		final int width = Camera.viewportWidth;
		final int viewHeight = Camera.viewportHeight;
		if (width <= 0 || viewHeight <= 0) {
			return null;
		}
		ScriptRunner.projectToScreen(width >> 1, ScriptRunner.viewportZoom, yFine, height,
			viewHeight >> 1, xFine, ScriptRunner.viewportZoom);
		if (ScriptRunner.screenX < 0 || ScriptRunner.screenY < 0) {
			return null;
		}
		// projectToScreen writes both offsets from the top left of the viewport,
		// y downwards: that is how the client itself uses them (see drawOverheads,
		// which draws head icons at "top + screenY"). The shell draws in the same
		// canvas pixels, so the viewport origin is all that is added. Adding
		// viewHeight - screenY here mirrors the markers about the centre of the
		// view, which is what made tiles float at the player's chest.
		return new int[]{Camera.viewportX + ScriptRunner.screenX, Camera.viewportY + ScriptRunner.screenY};
	}

	/** The height of a tile's surface, for a point given in fine coordinates. */
	public static int tileHeight(int plane, int xFine, int yFine) {
		return SceneGraph.getTileHeight(plane, xFine, yFine);
	}
}
