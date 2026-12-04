/*
 * 9Lite: a mouse cursor supplied by a plugin, held on the game canvas.
 *
 * The game owns the canvas cursor. InterfaceList.setCursor installs the cache's
 * own cursors (the hand over a door, the crosshair in the world) through
 * SignLink/CursorManager, and LoginManager calls it every cycle, so a plugin
 * that set the cursor on the window frame changed nothing visible - a
 * Component's own cursor sits on top of its window's - and a canvas cursor it
 * did set was replaced the next time the game changed its own.
 *
 * This holder is consulted first by InterfaceList.setCursor, which leaves the
 * canvas alone while an override is installed. Clearing it hands the canvas
 * back to the game on the next call, and a new canvas (a mode switch or a
 * resize that re-creates it) gets the override again the next time the game
 * asks for its cursor, because the canvas the override is on is remembered.
 */
package rt4;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;

public final class ClientCursor {
	private static BufferedImage image;
	private static int hotSpotX;
	private static int hotSpotY;
	/**
	 * The canvas the cursor is on. A different canvas means it has to be put on
	 * again - the game replaces it on a display mode switch.
	 */
	private static Component installedOn;
	/** Set when the platform refuses custom cursors, so it is not retried every frame. */
	private static boolean unsupported;

	private ClientCursor() {
	}

	/**
	 * Installs {@code cursorImage} as the canvas cursor, with the hot spot at
	 * {@code hotX, hotY}. Replaces any override already installed.
	 *
	 * @return false when the platform will not take a custom cursor, in which
	 *         case the game's own cursors carry on as if this was never called
	 */
	public static boolean set(BufferedImage cursorImage, int hotX, int hotY) {
		if (cursorImage == null) {
			clear();
			return true;
		}
		image = cursorImage;
		hotSpotX = hotX;
		hotSpotY = hotY;
		installedOn = null;
		unsupported = false;
		return applyToCanvas();
	}

	/** Gives the canvas back to the game's own cursors. */
	public static void clear() {
		if (image == null) {
			return;
		}
		image = null;
		installedOn = null;
		unsupported = false;
		// The game only re-applies its cursor when the id it wants changes, and
		// the id it wants has not changed while the override was in place, so
		// forget what is on the canvas and ask for the current one again.
		InterfaceList.forgetAppliedCursor();
		InterfaceList.setCursor(InterfaceList.lastRequestedCursorId);
	}

	public static boolean isSet() {
		return image != null;
	}

	/**
	 * Called at the top of InterfaceList.setCursor.
	 *
	 * @return true when the override owns the canvas, so the caller must not
	 *         install the game's cursor
	 */
	static boolean apply() {
		if (image == null || unsupported) {
			return false;
		}
		final Component canvas = GameShell.canvas;
		if (canvas == null) {
			// Nothing to put it on yet; the next call tries again.
			return true;
		}
		if (canvas != installedOn) {
			return applyToCanvas();
		}
		return true;
	}

	private static boolean applyToCanvas() {
		final Component canvas = GameShell.canvas;
		if (canvas == null) {
			return true;
		}
		try {
			canvas.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(fit(image),
				new Point(hotSpotX, hotSpotY), "9Lite cursor"));
			installedOn = canvas;
			return true;
		} catch (RuntimeException ex) {
			unsupported = true;
			installedOn = null;
			System.out.println("ClientCursor: custom cursor not supported: " + ex);
			return false;
		}
	}

	/**
	 * AWT custom cursors are limited to the toolkit's best size - 32 x 32 on
	 * X11, which is smaller than some item icons - and an image over it is
	 * refused rather than clipped, so scale it down instead of failing.
	 */
	private static BufferedImage fit(BufferedImage source) {
		final Dimension best = Toolkit.getDefaultToolkit()
			.getBestCursorSize(source.getWidth(), source.getHeight());
		if (best == null || best.width <= 0 || best.height <= 0 || best.width >= source.getWidth()
			&& best.height >= source.getHeight()) {
			return source;
		}
		final BufferedImage scaled = new BufferedImage(best.width, best.height, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = scaled.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
			RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.drawImage(source, 0, 0, best.width, best.height, null);
		graphics.dispose();
		return scaled;
	}
}
