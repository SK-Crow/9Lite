/*
 * 9Lite overlay graphics (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import plugin.api.TextModifier;
import rt4.Camera;
import rt4.LiteOverlay;
import rt4.LiteProjection;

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
	public void fillPolygon(int[] xs, int[] ys, Color color) {
		if (color.getAlpha() <= 0) {
			return;
		}
		LiteOverlay.fillPolygon(xs, ys, color.getRGB(), color.getAlpha());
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

	/** The width of {@code text} in the game's small font, in canvas pixels. */
	public int textWidth(String text) {
		return LiteOverlay.textWidth(text);
	}

	/** The height of one line of the game's small font, in canvas pixels. */
	public int textHeight() {
		return LiteOverlay.textHeight();
	}

	/** Limits drawing to the game view, so overlays never paint over interfaces. */
	void setGameViewClip() {
		LiteOverlay.setClip(Camera.viewportX, Camera.viewportY,
			Camera.viewportX + Camera.viewportWidth, Camera.viewportY + Camera.viewportHeight);
	}

	void resetClip() {
		LiteOverlay.resetClip();
	}
}
