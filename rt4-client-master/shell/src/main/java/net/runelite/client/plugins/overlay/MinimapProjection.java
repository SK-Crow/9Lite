/*
 * 9Lite minimap projection (not RuneLite code).
 *
 * RuneLite's minimap overlays ask the game for a point on the minimap and the
 * minimap sprite handles the clipping. This client draws its own minimap inside
 * a component, with a projection in `MiniMap.renderMapIcon`: the tile's
 * distance from the player in quarter tiles, scaled by 256 / (zoom + 256),
 * rotated by the compass angle, then placed at the centre of the component.
 *
 * `MiniMap` records the component's rectangle, angle and zoom each time it
 * draws, which is the same frame the overlays paint in, so this repeats that
 * projection and culls anything outside the circle that shows.
 */
package net.runelite.client.plugins.overlay;

import rt4.MathUtils;
import rt4.MiniMap;
import rt4.PlayerList;

/** Places a scene tile on the minimap, in canvas pixels. */
public final class MinimapProjection {
	/** How old the minimap's own record may be; it is written every frame. */
	private static final long MAX_AGE_MS = 250L;

	private MinimapProjection() {
	}

	/** Whether the client drew a minimap recently enough to draw on it. */
	public static boolean ready() {
		return PlayerList.self != null
			&& MiniMap.liteWidth > 0 && MiniMap.liteHeight > 0
			&& System.currentTimeMillis() - MiniMap.liteDrawnAt < MAX_AGE_MS;
	}

	/** The canvas point for a scene tile, or null when it is off the minimap. */
	public static int[] project(int sceneX, int sceneY) {
		if (!ready()) {
			return null;
		}
		// The client calls its projection with the y difference first; this keeps
		// the same order so the rotation matches what it draws.
		final int dx = sceneY * 4 + 2 - PlayerList.self.yFine / 32;
		final int dy = sceneX * 4 + 2 - PlayerList.self.xFine / 32;
		final int maxRadius = Math.max(MiniMap.liteWidth, MiniMap.liteHeight) / 2 + 10;
		if (dx * dx + dy * dy > maxRadius * maxRadius) {
			return null;
		}
		final int sin = MathUtils.sin[MiniMap.liteAngle] * 256 / MiniMap.liteZoom;
		final int cos = MathUtils.cos[MiniMap.liteAngle] * 256 / MiniMap.liteZoom;
		final int screenX = (sin * dx + dy * cos) >> 16;
		final int screenY = (cos * dx - dy * sin) >> 16;
		final int x = MiniMap.liteWidth / 2 + MiniMap.liteX + screenX;
		final int y = MiniMap.liteHeight / 2 + MiniMap.liteY - screenY;
		// Only the circle the client shows is visible; anything outside it would
		// land on the frame around the map.
		final int radius = Math.min(MiniMap.liteWidth, MiniMap.liteHeight) / 2 - 2;
		final int centreX = MiniMap.liteWidth / 2 + MiniMap.liteX;
		final int centreY = MiniMap.liteHeight / 2 + MiniMap.liteY;
		final int offX = x - centreX;
		final int offY = y - centreY;
		if (offX * offX + offY * offY > radius * radius) {
			return null;
		}
		return new int[]{x, y};
	}
}
