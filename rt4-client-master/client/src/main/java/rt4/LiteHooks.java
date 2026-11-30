package rt4;

/**
 * 9Lite: the few places where the client hands control back to the shell.
 *
 * RT4's own plugin API has no game tick, no logout notification, no game state
 * change, and its menu and chat hooks are shaped for its own plugin format, so
 * the shell registers a listener here and the client calls it from the points
 * where those things actually happen. Every method runs on the game thread.
 */
public final class LiteHooks {
	public interface Listener {
		/** Called once every 600 ms of game time, and only while logged in. */
		default void gameTick() {
		}

		/** Called whenever the client changes state, with the new raw state id. */
		default void gameStateChanged(int state) {
		}

		/** Called after a stat update packet has been applied. */
		default void statChanged(int skill, int xp, int baseLevel, int boostedLevel) {
		}

		/** Called after the mini menu has been rebuilt and sorted, every cycle. */
		default void menuChanged() {
		}

		/** Called when entry {@code index} of the mini menu is about to run. */
		default void menuOptionClicked(int index) {
		}

		/** Called when a chat message is added to the chat history. */
		default void chatMessage(int type, String name, String message, String sender) {
		}

		/** Called when an NPC enters the local scene. */
		default void npcSpawned(int npcIndex) {
		}

		/** Called when an NPC leaves the local scene, before its slot is cleared. */
		default void npcDespawned(int npcIndex) {
		}

		/** Called when the top item on a ground stack is (re)created. */
		default void itemSpawned(int level, int x, int y, int itemId, int quantity) {
		}

		/** Called when a ground stack is removed. */
		default void itemDespawned(int level, int x, int y, int itemId, int quantity) {
		}

		/**
		 * Called once per frame, after the scene's own entities have been added
		 * and before the scene is drawn: the shell's plugins add scene models here,
		 * the way RuneLite's plugins spawn RuneLiteObjects.
		 */
		default void addSceneObjects() {
		}

		/**
		 * Called once per frame, after the interfaces have been drawn and before
		 * the frame is presented: the shell's plugin overlays draw here.
		 */
		default void drawOverlays() {
		}
	}

	private static volatile Listener listener;

	private LiteHooks() {
	}

	public static void setListener(Listener listener) {
		LiteHooks.listener = listener;
	}

	public static void gameTick() {
		Listener current = listener;
		if (current != null) {
			current.gameTick();
		}
	}

	public static void gameStateChanged(int state) {
		Listener current = listener;
		if (current != null) {
			current.gameStateChanged(state);
		}
	}

	public static void statChanged(int skill, int xp, int baseLevel, int boostedLevel) {
		Listener current = listener;
		if (current != null) {
			current.statChanged(skill, xp, baseLevel, boostedLevel);
		}
	}

	public static void menuChanged() {
		Listener current = listener;
		if (current != null) {
			current.menuChanged();
		}
	}

	public static void menuOptionClicked(int index) {
		Listener current = listener;
		if (current != null) {
			current.menuOptionClicked(index);
		}
	}

	public static void chatMessage(int type, String name, String message, String sender) {
		Listener current = listener;
		if (current != null) {
			current.chatMessage(type, name, message, sender);
		}
	}

	public static void npcSpawned(int npcIndex) {
		Listener current = listener;
		if (current != null) {
			current.npcSpawned(npcIndex);
		}
	}

	public static void npcDespawned(int npcIndex) {
		Listener current = listener;
		if (current != null) {
			current.npcDespawned(npcIndex);
		}
	}

	public static void itemSpawned(int level, int x, int y, int itemId, int quantity) {
		Listener current = listener;
		if (current != null) {
			current.itemSpawned(level, x, y, itemId, quantity);
		}
	}

	public static void itemDespawned(int level, int x, int y, int itemId, int quantity) {
		Listener current = listener;
		if (current != null) {
			current.itemDespawned(level, x, y, itemId, quantity);
		}
	}

	public static void addSceneObjects() {
		Listener current = listener;
		if (current != null) {
			current.addSceneObjects();
		}
	}

	public static void drawOverlays() {
		Listener current = listener;
		if (current != null) {
			current.drawOverlays();
		}
	}
}
