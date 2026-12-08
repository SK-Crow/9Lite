/*
 * 9Lite compass click gate (not RuneLite code).
 *
 * In RuneLite, as in the game client, a single left click on the minimap's
 * compass turns the camera back to face north. The compass here is an interface
 * component (clientCode 1339) drawn by Cs1ScriptRunner.renderCompass, so the
 * press lands on the canvas like any other: the client asks this gate from
 * Mouse.mousePressed, once MiniMap.isOverCompass has said the pointer was on the
 * compass, and the Camera plugin registered here answers.
 *
 * A gate with no plugin returns false, which leaves the press to the client -
 * the compass then does whatever it did before, nothing.
 */
package net.runelite.client.plugins.lite;

public final class LiteCompassLook {
	/** Answers a compass click; true when it pointed the camera north. */
	public interface Handler {
		boolean lookNorth();
	}

	private static volatile Handler handler;

	private LiteCompassLook() {
	}

	public static void set(Handler responder) {
		handler = responder;
	}

	public static void clear(Handler responder) {
		if (handler == responder) {
			handler = null;
		}
	}

	/** Runs on the game thread, on the press itself. */
	public static boolean click() {
		final Handler current = handler;
		if (current == null) {
			return false;
		}
		try {
			return current.lookNorth();
		} catch (RuntimeException ex) {
			handler = null;
			System.err.println("Compass click stopped: " + ex);
			return false;
		}
	}
}
