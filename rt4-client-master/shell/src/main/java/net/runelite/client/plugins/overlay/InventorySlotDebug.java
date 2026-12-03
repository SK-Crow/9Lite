/*
 * 9Lite overlay painter (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

import java.awt.Color;
import rt4.Camera;

/**
 * Outlines the fixed backpack's slot rectangles, for checking the grid against
 * what the client actually draws. Enabled only with {@code -D9lite.debugInvGrid}.
 *
 * <p>The numbers come from a measurement, not from the component tree: the
 * client reports the inventory component's origin as 0,0 (see
 * {@code docs/PROGRESS.md} steps 133-169). The overlay layer paints in window
 * space, which is the space screenshots are measured in, so these are window
 * pixels. Slot 0's rectangle was found by locating the item sprites in a frame
 * with the backpack open: centres at 845,222 stepping 41.5 and 36.5 px, which
 * puts the rectangle at 829,206. The client lays its slots
 * out 32 px square with 10 and 4 px gaps ({@code Cs1ScriptRunner:604}), which is
 * the 42 and 36 px step used here. Whether these rectangles sit on the items is
 * exactly what this painter exists to show.
 */
public final class InventorySlotDebug implements OverlayPainter {
	private static final int PANEL_X = 829;
	private static final int PANEL_Y = 206;
	private static final int COLUMNS = 4;
	private static final int ROWS = 7;
	private static final int SLOT = 32;
	private static final int STEP_X = SLOT + 10;
	private static final int STEP_Y = SLOT + 4;
	private static final Color OUTLINE = new Color(255, 0, 255);

	@Override
	public void paint(OverlayGraphics graphics) {
		for (int slot = 0; slot < COLUMNS * ROWS; slot++) {
			final int x = Camera.viewportX + PANEL_X + (slot % COLUMNS) * STEP_X;
			final int y = Camera.viewportY + PANEL_Y + (slot / COLUMNS) * STEP_Y;
			graphics.drawRect(x, y, SLOT, SLOT, OUTLINE);
		}
	}

	/** Above the plugin panels, so the grid stays visible under them. */
	@Override
	public int paintOrder() {
		return 1000;
	}
}
