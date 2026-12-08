/*
 * 9Lite overlay graphics (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import plugin.api.TextModifier;
import rt4.Camera;
import rt4.GlRaster;
import rt4.GlRenderer;
import rt4.LiteOverlay;
import rt4.LiteProjection;
import rt4.SoftwareRaster;

/**
 * What an {@link OverlayPainter} draws with: canvas pixels, origin top left,
 * and the game's own projection and font.
 *
 * <p>{@link #project} is the world to screen step. It uses the client's own
 * projection ({@code ScriptRunner.projectToScreen}, the method its overhead
 * text and hint arrows use), so a point lands where the game drew that tile,
 * at any camera angle, zoom or window size. A point behind the camera, outside
 * the loaded scene or outside the game view projects to null so plugins can
 * simply skip it.</p>
 */
public final class OverlayGraphics {
	/** The canvas width, in the pixels plugin coordinates are in. */
	public int getWidth() {
		return LiteOverlay.width();
	}

	/** The canvas height, in the pixels plugin coordinates are in. */
	public int getHeight() {
		return LiteOverlay.height();
	}

	/**
	 * Projects a scene position to canvas pixels.
	 *
	 * @param xFine  x in 1/128 tiles (a tile's centre is {@code sceneX * 128 + 64})
	 * @param yFine  y in 1/128 tiles
	 * @param height height above the terrain, in the client's overhead-text units
	 * @return {x, y} in canvas pixels, or null when the point is not on the game view
	 */
	public int[] project(int xFine, int yFine, int height) {
		int[] point = LiteProjection.project(xFine, yFine, height);
		if (point == null) {
			return null;
		}
		// The scene viewport is where the 3D view is drawn; anything outside it
		// would be painted over the interfaces around it.
		if (point[0] < Camera.viewportX || point[0] >= Camera.viewportX + Camera.viewportWidth
			|| point[1] < Camera.viewportY || point[1] >= Camera.viewportY + Camera.viewportHeight) {
			return null;
		}
		return point;
	}

	/** Projects the centre of a scene tile, at {@code height} above its surface. */
	public int[] projectTile(int sceneX, int sceneY, int height) {
		return project(sceneX * 128 + 64, sceneY * 128 + 64, height);
	}

	/**
	 * A scene tile's four corners in canvas pixels, north west first and then
	 * clockwise, or null when any corner is outside the game view. Each corner is
	 * projected at the tile's own terrain height, so a marker on a slope follows
	 * the ground.
	 */
	public int[] projectTileQuad(int sceneX, int sceneY) {
		final int x0 = sceneX * 128;
		final int y0 = sceneY * 128;
		final int[] northWest = project(x0, y0, 0);
		final int[] northEast = project(x0 + 128, y0, 0);
		final int[] southEast = project(x0 + 128, y0 + 128, 0);
		final int[] southWest = project(x0, y0 + 128, 0);
		if (northWest == null || northEast == null || southEast == null || southWest == null) {
			return null;
		}
		return new int[]{
			northWest[0], northWest[1],
			northEast[0], northEast[1],
			southEast[0], southEast[1],
			southWest[0], southWest[1],
		};
	}

	/**
	 * Fills and outlines a scene tile at {@code borderWidth} pixels wide. A tile
	 * with a corner off the game view is skipped.
	 */
	public void drawTile(int sceneX, int sceneY, Color border, double borderWidth, Color fill) {
		final int[] quad = projectTileQuad(sceneX, sceneY);
		if (quad == null) {
			return;
		}
		fillPolygon(new int[]{quad[0], quad[2], quad[4], quad[6]},
			new int[]{quad[1], quad[3], quad[5], quad[7]}, fill);
		if (border.getAlpha() <= 0) {
			return;
		}
		final int thickness = Math.max(1, (int) Math.round(borderWidth));
		for (int i = 0; i < 4; i++) {
			final int next = (i + 1) % 4;
			drawLine(quad[i * 2], quad[i * 2 + 1], quad[next * 2], quad[next * 2 + 1], border, thickness);
		}
	}

	public void fillRect(int x, int y, int width, int height, Color color) {
		LiteOverlay.fillRect(x, y, width, height, color.getRGB(), color.getAlpha());
	}

	public void drawRect(int x, int y, int width, int height, Color color) {
		LiteOverlay.drawRect(x, y, width, height, color.getRGB());
	}

	public void drawLine(int x1, int y1, int x2, int y2, Color color) {
		LiteOverlay.drawLine(x1, y1, x2, y2, color.getRGB(), 1);
	}

	public void drawLine(int x1, int y1, int x2, int y2, Color color, int thickness) {
		LiteOverlay.drawLine(x1, y1, x2, y2, color.getRGB(), thickness);
	}

	/** Fills a polygon with a colour, blending it when the colour has alpha. */
	/** Outlines a polygon given as x,y pairs, closing it back to the first point. */
	public void drawPolygon(int[] points, Color color) {
		if (points == null || points.length < 6) {
			return;
		}
		for (int i = 0; i < points.length; i += 2) {
			final int next = (i + 2) % points.length;
			drawLine(points[i], points[i + 1], points[next], points[next + 1], color);
		}
	}

	public void fillPolygon(int[] xs, int[] ys, Color color) {
		if (color.getAlpha() <= 0) {
			return;
		}
		LiteOverlay.fillPolygon(xs, ys, color.getRGB(), color.getAlpha());
	}

	/**
	 * The scene tile under the cursor, or null when the cursor is not over one.
	 *
	 * <p>The client keeps no selected scene tile of its own, so the tiles within
	 * {@code radius} of the given centre are projected with this same projection
	 * and the one whose quad contains the cursor is taken. Tiles overlap where
	 * the terrain steps up, so the lowest quad on screen (the nearest to the
	 * camera) wins.</p>
	 *
	 * @param centreX scene x of the tile to search around, usually the player's
	 * @param centreY scene y of the tile to search around
	 */
	public int[] hoveredTile(int centreX, int centreY, int radius) {
		final int mouseX = getMouseX();
		final int mouseY = getMouseY();
		if (mouseX < 0 || mouseY < 0) {
			return null;
		}
		int[] best = null;
		int bestScreenY = Integer.MIN_VALUE;
		for (int sceneX = Math.max(0, centreX - radius); sceneX <= Math.min(103, centreX + radius); sceneX++) {
			for (int sceneY = Math.max(0, centreY - radius); sceneY <= Math.min(103, centreY + radius); sceneY++) {
				final int[] quad = projectTileQuad(sceneX, sceneY);
				if (quad == null || !contains(quad, mouseX, mouseY)) {
					continue;
				}
				final int screenY = (quad[1] + quad[3] + quad[5] + quad[7]) / 4;
				if (screenY > bestScreenY) {
					bestScreenY = screenY;
					best = new int[]{sceneX, sceneY};
				}
			}
		}
		return best;
	}

	/** Whether a point is inside the quad laid out by {@link #projectTileQuad}. */
	private static boolean contains(int[] quad, int x, int y) {
		boolean inside = false;
		for (int i = 0, j = 3; i < 4; j = i++) {
			final int xi = quad[i * 2];
			final int yi = quad[i * 2 + 1];
			final int xj = quad[j * 2];
			final int yj = quad[j * 2 + 1];
			if (yi > y != yj > y && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
				inside = !inside;
			}
		}
		return inside;
	}

	/** The mouse position in canvas pixels, as the client's own picking sees it. */
	public int getMouseX() {
		return plugin.api.API.GetMouseX();
	}

	public int getMouseY() {
		return plugin.api.API.GetMouseY();
	}

	/** Draws text with its centre at {@code x}. */
	public void drawStringCentred(String text, int x, int y, Color color) {
		drawStringCentred(text, x, y, color, false);
	}

	/**
	 * Draws text with its centre at {@code x}, optionally with a one pixel black
	 * outline instead of the font's own shadow (RuneLite's "Outline infobox text"
	 * option). The game font always draws its shadow, so the outlined text keeps it
	 * behind the outline; the difference is the halo all the way round.
	 */
	public void drawStringCentred(String text, int x, int y, Color color, boolean outline) {
		if (outline) {
			final int black = Color.BLACK.getRGB();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					if (dx != 0 || dy != 0) {
						LiteOverlay.drawText(text, x + dx, y + dy, black, TextModifier.CENTER);
					}
				}
			}
		}
		LiteOverlay.drawText(text, x, y, color.getRGB(), TextModifier.CENTER);
	}

	/** Draws text with its left edge at {@code x}. */
	public void drawStringLeft(String text, int x, int y, Color color) {
		LiteOverlay.drawText(text, x, y, color.getRGB(), TextModifier.LEFT);
	}

	/**
	 * Draws text with its left edge at {@code x}, optionally with a one pixel
	 * black outline instead of the font's own shadow (RuneLite's text outline
	 * option). The game font always draws its shadow, so the outlined text keeps
	 * it behind the outline; the difference is the halo all the way round.
	 */
	public void drawStringLeft(String text, int x, int y, Color color, boolean outline) {
		if (outline) {
			final int black = Color.BLACK.getRGB();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					if (dx != 0 || dy != 0) {
						LiteOverlay.drawText(text, x + dx, y + dy, black, TextModifier.LEFT);
					}
				}
			}
		}
		LiteOverlay.drawText(text, x, y, color.getRGB(), TextModifier.LEFT);
	}

	/**
	 * Draws a cache sprite with its top left at {@code x, y}. Used by the
	 * infoboxes for their icons; the sprite is scaled by the caller, so nothing
	 * here resamples.
	 */
	public void drawSprite(rt4.Sprite sprite, int x, int y) {
		LiteOverlay.drawSprite(sprite, x, y);
	}

	/** The width of {@code text} in the game's small font, in canvas pixels. */
	public int textWidth(String text) {
		return LiteOverlay.textWidth(text);
	}

	/** The height of one line of the game's small font, in canvas pixels. */
	public int textHeight() {
		return LiteOverlay.textHeight();
	}

	/**
	 * The y to draw a line at so that its top edge is {@code top} pixels down the
	 * panel.
	 *
	 * <p>The game font positions a line by the <em>bottom</em> of its line box
	 * ({@code Font.render} starts at {@code y - lineHeight}), so a panel that lays
	 * itself out from its own top edge has to add the line height. Passing the
	 * padding alone draws the whole block one line too high: it bleeds out over the
	 * top edge of the box and leaves the bottom of the box empty. Use this for the
	 * first line, then add the line spacing for each line after it.</p>
	 */
	public int lineBottom(int top) {
		return top + textHeight() + 1;
	}

	/** Limits drawing to the game view, so overlays never paint over interfaces. */
	/**
	 * Drops the game-view clip, so a painter can draw where the interfaces are -
	 * the minimap, for a plugin that marks tiles on it. Pair it with
	 * {@link #endCanvasDrawing()}, or the plugins painted after this one lose
	 * their clip.
	 */
	public void beginCanvasDrawing() {
		resetClip();
	}

	/** Puts the game-view clip back after {@link #beginCanvasDrawing()}. */
	public void endCanvasDrawing() {
		setGameViewClip();
	}

	/**
	 * The rectangle the raster will actually accept pixels into, as
	 * <code>{x, y, width, height}</code> in game-frame coordinates.
	 * <p>
	 * This is not the same as {@link Camera#viewportWidth}: while a resizable
	 * gameframe is being rebuilt the client can report a viewport that is wider than
	 * the frame it is drawing into, and anything past the clip is discarded rather
	 * than moved. A painter that wants to be seen should stay inside the smaller of
	 * the two. Width or height is 0 when the raster has no clip set yet.
	 */
	public static int[] getClip() {
		if (GlRenderer.enabled) {
			return new int[]{GlRaster.clipLeft, GlRaster.clipTop,
				GlRaster.clipRightEdge() - GlRaster.clipLeft, GlRaster.clipBottom - GlRaster.clipTop};
		}
		return new int[]{SoftwareRaster.clipLeft, SoftwareRaster.clipTop,
			SoftwareRaster.clipRight - SoftwareRaster.clipLeft, SoftwareRaster.clipBottom - SoftwareRaster.clipTop};
	}

	void setGameViewClip() {
		LiteOverlay.setClip(Camera.viewportX, Camera.viewportY,
			Camera.viewportX + Camera.viewportWidth, Camera.viewportY + Camera.viewportHeight);
	}

	void resetClip() {
		LiteOverlay.resetClip();
	}
}
