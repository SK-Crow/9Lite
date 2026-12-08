/*
 * 9Lite overlay panel stacking (not RuneLite code).
 *
 * RuneLite's overlay panels share the screen: `OverlayManager` paints them one
 * after another and each `OverlayPanel` at TOP_LEFT moves down by the height of
 * the ones already painted, so a woodcutting, mining and fishing panel sit in a
 * column instead of over each other. This is the same idea for this client's
 * overlay layer: a painter asks for the top of its box with the height it is
 * about to draw, gets a position below whatever has already been placed in this
 * frame, and reserves that space.
 */
package net.runelite.client.plugins.overlay;

/** Stacks the overlay panels down the top left corner, one frame at a time. */
public final class PanelLayout {
	/** RuneLite's gap between its panels. */
	private static final int GAP = 2;

	private static int nextY;

	private PanelLayout() {
	}

	/** Called by the overlay layer before it paints the plugins. */
	public static void beginFrame() {
		// The game view paints its own hover line - "Walk here", "Mine Rocks / 3 more
		// options" - across the top of the view, and the column used to start on top
		// of it. Start under it instead, so the panels keep their usual margin
		// measured from the bottom of that line rather than covering it.
		nextY = rt4.MiniMenu.hoverTextDepth();
	}

	/** The viewport-relative top for a panel of this height, then reserves it. */
	public static int place(int height) {
		final int y = nextY;
		nextY += height + GAP;
		return y;
	}
}
