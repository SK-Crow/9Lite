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
	 * The frame's last pass, after the client has painted its interfaces and the
	 * mini menu: a painter that has to sit above every widget - a tooltip that
	 * follows the pointer over the side panel - draws here, over the whole canvas
	 * rather than only the game view. Empty by default, so a plugin that draws
	 * during the scene writes nothing here.
	 */
	default void paintTop(OverlayGraphics graphics) {
	}

	/**
	 * Which pass this plugin paints in: 0 before 1, and registration order inside
	 * a pass. RuneLite's layers put NPC highlights above ground item labels; this
	 * is how a 9Lite plugin says the same thing.
	 */
	default int paintOrder() {
		return 0;
	}
}
