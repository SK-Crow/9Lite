/*
 * 9Lite minimap zoom gate (not RuneLite code).
 *
 * RuneLite's Minimap plugin asks the client to turn its built-in minimap zoom on
 * and off; the client owns the zoom level and the plugin only remembers it. This
 * client has a minimap zoom value of its own - MiniMap.zoomOffset, which scales
 * the map inside the circle and is also what the server uses to convert a click
 * on the minimap into a walk target - but nothing in the game UI changes it, so
 * the notch goes to the shell instead: the client asks this gate, the plugin
 * moves the offset and answers whether it took the notch.
 *
 * A gate with no plugin returns false, which leaves the wheel to the camera.
 */
package net.runelite.client.plugins.lite;

public final class LiteMinimapZoom {
	/** Answers a wheel notch over the minimap; true when it was used. */
	public interface Zoomer {
		boolean zoom(int notches);
	}

	private static volatile Zoomer zoomer;

	private LiteMinimapZoom() {
	}

	public static void set(Zoomer handler) {
		zoomer = handler;
	}

	public static void clear(Zoomer handler) {
		if (zoomer == handler) {
			zoomer = null;
		}
	}

	/** Runs on the game thread, at the end of a frame. */
	public static boolean zoom(int notches) {
		final Zoomer current = zoomer;
		if (current == null) {
			return false;
		}
		try {
			return current.zoom(notches);
		} catch (RuntimeException ex) {
			zoomer = null;
			System.err.println("Minimap zoom stopped: " + ex);
			return false;
		}
	}
}
