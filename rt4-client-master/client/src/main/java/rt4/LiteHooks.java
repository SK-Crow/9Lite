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

		/** Called on the game thread once per rendered frame, before input is applied. */
		default void frame() {
		}

		/** Called whenever the client changes state, with the new raw state id. */
		default void gameStateChanged(int state) {
		}

		/** Called when the player chooses Quit; the shell closes the client like its window close button. */
		default void exitRequested() {
		}

		/**
		 * Called when the client gives up: {@code js5connect}, {@code js5io},
		 * {@code crash} and the other names {@code GameShell.error} takes. A browser
		 * would open {@code error_game_<name>.ws} to explain it; hosted here there is
		 * no page to open, so the shell has to say something instead.
		 */
		default void fatalError(String error) {
		}

		/**
		 * Called when the update server answers after a transient connect failure,
		 * so the shell can clear the error title and popup from {@link #fatalError}.
		 */
		default void updateServerRecovered() {
		}

		/** Called after a stat update packet has been applied. */
		default void statChanged(int skill, int xp, int baseLevel, int boostedLevel) {
		}

		/**
		 * Called after the mini menu has been rebuilt and sorted, every cycle. An
		 * overlay with rows of its own appends them here, through
		 * {@link MiniMenu#appendOverlayEntry}.
		 */
		default void menuChanged() {
		}

		/**
		 * Called when a row an overlay appended to the client's menu is clicked, with
		 * the row number the overlay gave it. The client sends nothing to the server,
		 * which is how the infobox box menu behaves like RuneLite's.
		 */
		default void overlayMenuClicked(int index) {
		}

		/**
		 * Called on a left press over the game view, before the client acts on it,
		 * with the pointer in the client's own canvas coordinates. Returning true
		 * consumes the press: nothing walks, no menu opens, no camera drag starts.
		 * This is how an overlay claims a click on something it drew.
		 */
		default boolean mousePressed(int x, int y, int button) {
			return false;
		}

		/**
		 * Called on every drag while a press an overlay claimed is still held, with
		 * the pointer in canvas coordinates. Returning true keeps the drag: the
		 * camera does not turn and the client does not walk. An overlay that draws
		 * something draggable answers here; one with nothing to move leaves it.
		 */
		default boolean mouseDragged(int x, int y, int button) {
			return false;
		}

		/** Called on the release that ends a drag an overlay claimed. */
		default void mouseReleased(int x, int y, int button) {
		}

		/** Called when entry {@code index} of the mini menu is about to run. */
		default void menuOptionClicked(int index) {
		}

		/**
		 * The menu row a plain left click should run, or -1 for the top row. The
		 * client will not run an inventory option (action 1003) on a left click by
		 * itself - it turns that click into a right click and opens the menu - so the
		 * menu swapper answers here for the options it has been asked to left-click,
		 * and the click runs one of them without the menu ever opening.
		 */
		default int leftClickMenuEntry() {
			return -1;
		}

		/**
		 * The menu row a left click should run while Shift is held, or -1 for the
		 * normal shift-click rule (shift-drop). The menu swapper answers here for a
		 * bank item whose left click was swapped to Withdraw-All: holding Shift runs
		 * Withdraw-1 instead.
		 */
		default int shiftClickMenuEntry() {
			return -1;
		}

		/**
		 * Called before a chat message is added to the chat history. Returning
		 * true drops the message.
		 */
		default boolean suppressChat(int type, String name, String message) {
			return false;
		}

		/**
		 * Called before a chat message is added to the chat history. Returning
		 * null drops the message; returning other text replaces it.
		 */
		default String filterChat(int type, String name, String message) {
			return suppressChat(type, name, message) ? null : message;
		}

		/**
		 * Called before a player's overhead text is shown. Returning null or an
		 * empty result leaves a blank overhead, as RuneLite does for removed text.
		 */
		default String filterOverheadChat(String name, String message) {
			final String filtered = filterChat(2, name, message);
			return filtered == null ? " " : filtered;
		}

		/** Whether a repeated player chat line should be blocked. */
		default boolean repeatedChat(int type, String name, String message) {
			return false;
		}

		/**
		 * New text for the previous chat line when this line is a collapsed
		 * duplicate, or null when the line is added normally.
		 */
		default String collapseChat(int previousType, int type, String name, String message,
			String previousName, String previousMessage) {
			return null;
		}

		/** Whether a chat sender is on the friend list (not counting yourself). */
		default boolean isFriend(String name) {
			return false;
		}

		/** Whether a chat sender is in the current friends chat roster. */
		default boolean isFriendsChatMember(String name) {
			return false;
		}

		/**
		 * The timestamp prefix the chatbox shows before a chat line, or null for
		 * none. The line's name and message stay unchanged for filters and events.
		 */
		default String chatTimestamp(int type, String name, String message, long epochSeconds) {
			return null;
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

		/**
		 * Called at the end of the player-info packet, once the new players' names
		 * and appearance are decoded, for every player that entered the scene.
		 */
		default void playerSpawned(int playerIndex) {
		}

		/** Called when a player leaves the local scene, before its slot is cleared. */
		default void playerDespawned(int playerIndex) {
		}

		/**
		 * Called when a loc on a scene tile is added, replaced or removed; a
		 * negative id means the tile no longer carries a loc on that layer.
		 */
		default void locChanged(int level, int x, int y, int layer, int locId, int shape, int orientation) {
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
		 * A game tab was selected from the side panel's buttons. The index is the tab
		 * strip's own order ({@code InterfaceList.TAB_PANES}), which the shell saves so
		 * the next launch can open the same tab.
		 */
		default void tabSelected(int index) {
		}

		/**
		 * Called during the scene, after the world is drawn and before the rest of the
		 * interface: the shell's plugin overlays draw here on top of the world and
		 * under every widget, as RuneLite's ABOVE_SCENE overlays do.
		 */
		default void drawOverlays() {
		}

		/**
		 * Called once per frame, after the interfaces and the mini menu have been
		 * painted and before the frame is presented: the shell's overlays that have
		 * to sit above every widget draw here - a tooltip that follows the pointer
		 * into the side panel cannot be drawn during the scene, because the panel is
		 * painted afterwards and would cover it.
		 */
		default void drawTopOverlays() {
		}

		/**
		 * Called once per frame, straight after the minimap has been drawn: the
		 * shell's plugins that mark tiles on the map draw here, so their marks
		 * are not painted over by the map itself.
		 */
		default void drawMinimapOverlays() {
		}


		/**
		 * Whether this actor should be left out of the scene entirely. Asked once
		 * per actor per frame, before the scene adds it, by the shell's entity
		 * hider: a hidden actor is not drawn, is not under the cursor and has no
		 * overhead icons.
		 */
		default boolean hideEntity(Object entity) {
			return false;
		}

		/**
		 * How long, in client cycles of 20 ms, an inventory left-click has to be
		 * held before the item starts to follow the cursor. RuneLite's Anti Drag
		 * raises the client's own drag delay; this client has no such setting, so
		 * the shell answers here and the drag start waits instead. 0 is the
		 * client's normal behaviour.
		 */
		default int dragDelay() {
			return 0;
		}

		/**
		 * The level the skills tab shows for one skill. The client asks for each
		 * base-level text script (CS2 script 532) and receives the real level by
		 * default; RuneLite's Virtual Levels answers with the level for the skill's
		 * experience instead.
		 */
		default int skillTabLevel(int skill, int actualLevel, int xp) {
			return actualLevel;
		}

		/**
		 * The level the skills tab's total counts for one skill. The total text
		 * script (544) sums this over every enabled skill; the default is the real
		 * level, and Virtual Levels answers with the virtual level when its
		 * virtual total option is on.
		 */
		default int skillTabTotalLevel(int skill, int actualLevel, int xp) {
			return actualLevel;
		}

		/**
		 * A wheel notch over the round minimap. Returning true means the shell
		 * zoomed the minimap with it and the camera (and the interfaces) must leave
		 * the notch alone.
		 */
		default boolean zoomMinimap(int notches) {
			return false;
		}

		/**
		 * A left press on the minimap's compass widget. Returning true consumes the
		 * press; the Camera plugin answers by pointing the camera north, which is what
		 * clicking the compass does in RuneLite.
		 */
		default boolean compassClicked() {
			return false;
		}

		/**
		 * Called for every actor body model as the scene draws it, with the same
		 * camera arguments `Model.render` receives. The shell turns these into the
		 * screen hull the indicators outline.
		 */
		default void modelDrawn(Object entity, Model model, int orientation, int sceneX, int sceneZ,
			int sceneY, int sinPitch, int cosPitch, int sinYaw, int cosYaw) {
		}

		/**
		 * Called when the login screen submits a username and a password, before
		 * anything is sent: the account plugin saves what the player typed here.
		 */
		default void loginAttempted(String username, String password) {
		}

		/**
		 * The account the login screen should use on its own, or null. Answered only
		 * while the "Please Log In" screen is showing, and only when the account
		 * plugin has both a username and a password saved.
		 */
		default Account rememberedAccount() {
			return null;
		}
	}

	/** A login name and password the account plugin can fill in. */
	public static final class Account {
		public final String username;
		public final String password;

		public Account(String username, String password) {
			this.username = username;
			this.password = password;
		}
	}

	private static volatile Listener listener;

	private LiteHooks() {
	}

	public static void setListener(Listener listener) {
		LiteHooks.listener = listener;
	}

	public static void loginAttempted(String username, String password) {
		Listener current = listener;
		if (current != null) {
			current.loginAttempted(username, password);
		}
	}

	public static Account rememberedAccount() {
		Listener current = listener;
		return current == null ? null : current.rememberedAccount();
	}

	public static void gameTick() {
		Listener current = listener;
		if (current != null) {
			current.gameTick();
		}
	}

	public static void frame() {
		Listener current = listener;
		if (current != null) {
			current.frame();
		}
	}

	public static void gameStateChanged(int state) {
		Listener current = listener;
		if (current != null) {
			current.gameStateChanged(state);
		}
	}

	/** Asks the shell to close the client. Returns false when no listener handled it. */
	public static boolean exitRequested() {
		Listener current = listener;
		if (current == null) {
			return false;
		}
		current.exitRequested();
		return true;
	}

	public static void fatalError(String error) {
		Listener current = listener;
		if (current != null) {
			current.fatalError(error);
		}
	}

	public static void updateServerRecovered() {
		Listener current = listener;
		if (current != null) {
			current.updateServerRecovered();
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

	public static void overlayMenuClicked(int index) {
		Listener current = listener;
		if (current != null) {
			current.overlayMenuClicked(index);
		}
	}

	public static int leftClickMenuEntry() {
		Listener current = listener;
		return current != null ? current.leftClickMenuEntry() : -1;
	}

	public static int shiftClickMenuEntry() {
		Listener current = listener;
		return current != null ? current.shiftClickMenuEntry() : -1;
	}

	public static boolean suppressChat(int type, String name, String message) {
		Listener current = listener;
		return current != null && current.suppressChat(type, name, message);
	}

	public static String filterChat(int type, String name, String message) {
		Listener current = listener;
		return current != null ? current.filterChat(type, name, message) : message;
	}

	public static String filterOverheadChat(String name, String message) {
		Listener current = listener;
		return current != null ? current.filterOverheadChat(name, message) : message;
	}

	public static boolean repeatedChat(int type, String name, String message) {
		Listener current = listener;
		return current != null && current.repeatedChat(type, name, message);
	}

	public static String collapseChat(int previousType, int type, String name, String message,
		String previousName, String previousMessage) {
		Listener current = listener;
		return current == null ? null : current.collapseChat(previousType, type, name, message,
			previousName, previousMessage);
	}

	public static boolean isFriend(String name) {
		Listener current = listener;
		return current != null && current.isFriend(name);
	}

	public static boolean isFriendsChatMember(String name) {
		Listener current = listener;
		return current != null && current.isFriendsChatMember(name);
	}

	public static String chatTimestamp(int type, String name, String message, long epochSeconds) {
		Listener current = listener;
		return current == null ? null : current.chatTimestamp(type, name, message, epochSeconds);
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

	public static void playerSpawned(int playerIndex) {
		Listener current = listener;
		if (current != null) {
			current.playerSpawned(playerIndex);
		}
	}

	public static void playerDespawned(int playerIndex) {
		Listener current = listener;
		if (current != null) {
			current.playerDespawned(playerIndex);
		}
	}

	public static void locChanged(int level, int x, int y, int layer, int locId, int shape, int orientation) {
		Listener current = listener;
		if (current != null) {
			current.locChanged(level, x, y, layer, locId, shape, orientation);
		}
	}

	public static void addSceneObjects() {
		Listener current = listener;
		if (current != null) {
			current.addSceneObjects();
		}
	}

	public static void drawMinimapOverlays() {
		Listener current = listener;
		if (current != null) {
			current.drawMinimapOverlays();
		}
	}

	public static boolean mousePressed(int x, int y, int button) {
		Listener current = listener;
		return current != null && current.mousePressed(x, y, button);
	}

	public static boolean mouseDragged(int x, int y, int button) {
		Listener current = listener;
		return current != null && current.mouseDragged(x, y, button);
	}

	public static void mouseReleased(int x, int y, int button) {
		Listener current = listener;
		if (current != null) {
			current.mouseReleased(x, y, button);
		}
	}

	public static boolean hideEntity(Object entity) {
		Listener current = listener;
		return current != null && current.hideEntity(entity);
	}

	public static int dragDelay() {
		Listener current = listener;
		return current != null ? current.dragDelay() : 0;
	}

	/** The skills tab level hook; the default, and no listener, is the real level. */
	public static int skillTabLevel(int skill, int actualLevel, int xp) {
		Listener current = listener;
		return current != null ? current.skillTabLevel(skill, actualLevel, xp) : actualLevel;
	}

	/** The skills tab total hook; the default, and no listener, is the real level. */
	public static int skillTabTotalLevel(int skill, int actualLevel, int xp) {
		Listener current = listener;
		return current != null ? current.skillTabTotalLevel(skill, actualLevel, xp) : actualLevel;
	}

	private static final java.util.concurrent.atomic.AtomicInteger skillTabRevision =
		new java.util.concurrent.atomic.AtomicInteger();

	/** Called when a shell plugin changes what the skills tab should show. */
	public static void skillTabChanged() {
		skillTabRevision.incrementAndGet();
	}

	/** The latest skills tab change, polled by the client to re-run its stat scripts. */
	public static int skillTabRevision() {
		return skillTabRevision.get();
	}

	public static boolean zoomMinimap(int notches) {
		Listener current = listener;
		return current != null && current.zoomMinimap(notches);
	}

	public static boolean compassClicked() {
		Listener current = listener;
		return current != null && current.compassClicked();
	}

	public static void modelDrawn(Object entity, Model model, int orientation, int sceneX, int sceneZ,
		int sceneY, int sinPitch, int cosPitch, int sinYaw, int cosYaw) {
		Listener current = listener;
		if (current != null) {
			current.modelDrawn(entity, model, orientation, sceneX, sceneZ, sceneY, sinPitch, cosPitch, sinYaw, cosYaw);
		}
	}

	public static void drawOverlays() {
		Listener current = listener;
		if (current != null) {
			current.drawOverlays();
		}
	}

	/** The frame's last drawing pass, after the interfaces have been painted. */
	public static void drawTopOverlays() {
		Listener current = listener;
		if (current != null) {
			current.drawTopOverlays();
		}
	}

	/** A side-panel tab was selected, so the shell can save it for the next launch. */
	public static void tabSelected(int index) {
		Listener current = listener;
		if (current != null) {
			current.tabSelected(index);
		}
	}

}
