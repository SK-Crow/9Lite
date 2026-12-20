package rt4;

import com.jogamp.opengl.GL2;
import plugin.api.API;
import plugin.api.FontColor;
import plugin.api.FontType;
import plugin.api.TextModifier;

/**
 * 9Lite: the drawing primitives the shell's overlays use.
 *
 * <p>RT4 renders straight into a heavyweight OpenGL canvas, so a Swing panel
 * cannot be stacked over the game view. Overlays are drawn inside the client's
 * own frame instead, through {@code LiteHooks.drawOverlays()}: these wrap the
 * client's 2D rasterisers and the same pixel font it writes overhead text
 * with, in canvas pixels with the origin at the top left.</p>
 */
public final class LiteOverlay {
	private LiteOverlay() {
	}

	public static int width() {
		return GameShell.canvasWidth;
	}

	public static int height() {
		return GameShell.canvasHeight;
	}

	/** Fills a rectangle. {@code alpha} of 255 is opaque. */
	public static void fillRect(int x, int y, int width, int height, int rgb, int alpha) {
		API.FillRect(x, y, width, height, rgb & 0xFFFFFF, alpha >= 255 ? 0 : alpha);
	}

	public static void drawRect(int x, int y, int width, int height, int rgb) {
		API.DrawRect(x, y, width, height, rgb & 0xFFFFFF);
	}

	/**
	 * Fills a polygon, blending when {@code alpha} is below 255.
	 *
	 * <p>The client's rasterisers have no polygon primitive, so this walks the rows
	 * the polygon covers and fills one horizontal span per row, which is cheap
	 * because a projected tile is only a few dozen rows tall.</p>
	 */
	public static void fillPolygon(int[] xs, int[] ys, int rgb, int alpha) {
		final int count = Math.min(xs.length, ys.length);
		if (count < 3) {
			return;
		}
		int minY = ys[0];
		int maxY = ys[0];
		for (int i = 1; i < count; i++) {
			minY = Math.min(minY, ys[i]);
			maxY = Math.max(maxY, ys[i]);
		}
		final int[] crossings = new int[count];
		for (int y = minY; y < maxY; y++) {
			int found = 0;
			for (int i = 0; i < count; i++) {
				final int j = i == 0 ? count - 1 : i - 1;
				final int y0 = ys[j];
				final int y1 = ys[i];
				if (y0 <= y && y < y1 || y1 <= y && y < y0) {
					crossings[found++] = xs[j] + (y - y0) * (xs[i] - xs[j]) / (y1 - y0);
				}
			}
			java.util.Arrays.sort(crossings, 0, found);
			for (int i = 0; i + 1 < found; i += 2) {
				final int left = crossings[i];
				final int width = crossings[i + 1] - left + 1;
				if (width > 0) {
					API.FillRect(left, y, width, 1, rgb & 0xFFFFFF, alpha >= 255 ? 0 : alpha);
				}
			}
		}
	}

	public static void drawLine(int x1, int y1, int x2, int y2, int rgb, int thickness) {
		if (GlRenderer.enabled) {
			// The HD renderer turns on back-face culling for the 3D scene and never
			// turns it off again. A thick line is a single-sided quad whose winding
			// follows the direction it is drawn in, so half of the four edges of a
			// tile (drawn in opposite directions) were culled and only two sides
			// came out. 2D overlay lines are never part of the scene, so culling is
			// switched off for the line and restored for the next scene frame.
			GlRenderer.gl.glDisable(GL2.GL_CULL_FACE);
			try {
				GlRaster.drawThickLine(x1, y1, x2, y2, rgb & 0xFFFFFF, Math.max(1, thickness));
			} finally {
				GlRenderer.gl.glEnable(GL2.GL_CULL_FACE);
			}
		} else {
			SoftwareRaster.drawThickLine(x1, y1, x2, y2, rgb & 0xFFFFFF, Math.max(1, thickness));
		}
	}

	/** Draws text in the game's own small font, in the colour's RGB. */
	public static void drawText(String text, int x, int y, int rgb, TextModifier alignment) {
		API.DrawText(FontType.SMALL, new FontColor(rgb & 0xFFFFFF), alignment, text, x, y);
	}

	/**
	 * Draws a cache sprite with its top left at {@code x, y}, through whichever
	 * renderer is active: a software sprite blits into the software raster, a GL
	 * sprite draws its own texture. Sprites are cached by the caller, so the
	 * texture is built once rather than every frame.
	 */
	public static void drawSprite(Sprite sprite, int x, int y) {
		if (sprite != null) {
			sprite.drawPixels(x, y);
		}
	}

	/** Draws a cache sprite at {@code alpha} of 0-255. */
	public static void drawSprite(Sprite sprite, int x, int y, int alpha) {
		if (sprite != null) {
			sprite.renderAlpha(x, y, Math.max(0, Math.min(255, alpha)));
		}
	}

	/** The width of {@code text} in the game's small font, in canvas pixels. */
	public static int textWidth(String text) {
		return Fonts.p11Full.getStringWidth(JagString.of(text));
	}

	/** The height of one line of the game's small font. */
	public static int textHeight() {
		return Fonts.p11Full.lineHeight > 0 ? Fonts.p11Full.lineHeight : 12;
	}

	/** Limits drawing to a rectangle: left and top are inclusive. */
	public static void setClip(int left, int top, int right, int bottom) {
		if (GlRenderer.enabled) {
			GlRaster.setClip(left, top, right, bottom);
		} else {
			SoftwareRaster.setClip(left, top, right, bottom);
		}
	}

	public static void resetClip() {
		if (GlRenderer.enabled) {
			GlRaster.resetClipRegion();
		} else {
			SoftwareRaster.setClip(0, 0, GameShell.canvasWidth, GameShell.canvasHeight);
		}
	}
}
