/*
 * 9Lite overlay painter (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

/**
 * A plugin's drawing. Called on the game thread once per frame by
 * {@link OverlayLayer}, before the frame is presented.
 */
@FunctionalInterface
public interface OverlayPainter {
	void paint(OverlayGraphics graphics);

	/**
	 * Which pass this plugin paints in: 0 before 1, and registration order inside
	 * a pass. RuneLite's layers put NPC highlights above ground item labels; this
	 * is how a 9Lite plugin says the same thing.
	 */
	default int paintOrder() {
		return 0;
	}
}
