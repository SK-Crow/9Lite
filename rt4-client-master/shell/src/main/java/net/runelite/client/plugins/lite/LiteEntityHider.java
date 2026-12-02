/*
 * 9Lite entity hider gate (not RuneLite code).
 *
 * RuneLite's Entity Hider answers the client's shouldDraw callback: the client
 * asks whether an actor is drawn, and a plugin can say no. RT4 adds its actors to
 * the scene from rt4.ScriptRunner, so the client asks this gate first - via
 * LiteHooks.hideEntity - and the plugin registered here answers. A hider that
 * throws or is removed leaves the scene untouched.
 */
package net.runelite.client.plugins.lite;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class LiteEntityHider {
	/** A hider: return true to leave the actor out of the scene this frame. */
	public interface Hider {
		boolean hide(Object entity);
	}

	private static final Set<Hider> HIDERS = new CopyOnWriteArraySet<>();

	private LiteEntityHider() {
	}

	public static void add(Hider hider) {
		HIDERS.add(hider);
	}

	public static void remove(Hider hider) {
		HIDERS.remove(hider);
	}

	/** Whether any hider wants this actor hidden. Runs on the game thread. */
	public static boolean hide(Object entity) {
		if (entity == null || HIDERS.isEmpty()) {
			return false;
		}
		for (Hider hider : HIDERS) {
			try {
				if (hider.hide(entity)) {
					return true;
				}
			} catch (RuntimeException ex) {
				HIDERS.remove(hider);
				System.err.println("Entity hider " + hider.getClass().getSimpleName()
					+ " stopped hiding: " + ex);
			}
		}
		return false;
	}
}
