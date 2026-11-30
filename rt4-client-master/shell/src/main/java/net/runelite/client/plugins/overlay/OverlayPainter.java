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
}
