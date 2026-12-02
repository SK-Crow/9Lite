/*
 * 9Lite drag delay gate (not RuneLite code).
 *
 * RuneLite's Anti Drag sets the client's own drag delay - the number of client
 * ticks an inventory left-click has to be held before the item follows the cursor
 * - and leaves it alone the rest of the time. This client has no such setting, so
 * the client asks LiteHooks.dragDelay() where it starts a drag and the plugin
 * registered here answers with a delay in client cycles (20 ms each).
 *
 * The value is read on the game thread and written from key events and the
 * plugin's start-up, so it is volatile and always a plain int: no plugin means no
 * delay, which is the client's vanilla behaviour.
 */
package net.runelite.client.plugins.lite;

public final class LiteDragDelay {
	/** Client cycles of 20 ms to wait before a drag starts. */
	private static volatile int ticks;

	private LiteDragDelay() {
	}

	public static void set(int delayTicks) {
		ticks = Math.max(0, delayTicks);
	}

	public static int ticks() {
		return ticks;
	}
}
