/*
 * 9Lite shell event bridge (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.util.ArrayList;
import java.util.HashMap;
import net.runelite.client.ui.ContainableFrame;
import java.util.List;
import java.util.Map;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.StatChanged;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.util.Text;
import rt4.Camera;
import rt4.Cs1ScriptRunner;
import rt4.JagString;
import rt4.LiteHooks;
import rt4.MiniMenu;
import rt4.NpcList;
import rt4.PlayerList;

/**
 * Forwards the RT4 client's own callbacks onto the RuneLite event bus, so
 * plugins see the game's tick, state, stat, menu, chat and world changes
 * instead of a wall clock.
 *
 * The client calls these from its game thread; the event bus dispatches
 * subscribers synchronously on it, so subscribers stay cheap.
 */
public final class Rt4EventBridge implements LiteHooks.Listener {
	private final EventBus eventBus;
	/** An overlay that drew something under the pointer may claim a left press. */
	@Override
	public boolean mousePressed(int x, int y, int button) {
		final net.runelite.client.plugins.overlay.OverlayLayer layer = overlayLayer;
		return layer != null && layer.mousePressed(x, y, button);
	}

	/** The drag that follows a press an overlay claimed, e.g. a box being moved. */
	@Override
	public boolean mouseDragged(int x, int y, int button) {
		final net.runelite.client.plugins.overlay.OverlayLayer layer = overlayLayer;
		return layer != null && layer.mouseDragged(x, y, button);
	}

	/** The release that ends that drag. */
	@Override
	public void mouseReleased(int x, int y, int button) {
		final net.runelite.client.plugins.overlay.OverlayLayer layer = overlayLayer;
		if (layer != null) {
			layer.mouseReleased(x, y, button);
		}
	}
	/** One-shot state for the {@code -D9lite.debugInv=true} inventory probe. */
	private boolean inventoryProbed;
	private int inventoryProbeTicks;
	private String lastHover = "";
	/** Last pointer position the client reported, for the same probe. */
	private String lastPointer = "";
	/** Last absolute inventory origin the hit-test reported, for the same probe. */
	private String lastInvOrigin = "";
	/** Last drawn inventory origin reported, for the same probe. */
	private String lastInvDraw = "";

	/**
	 * {@code -D9lite.debugInv=true} also logs every change of the hovered inventory
	 * slot with the pointer position, which is how a slot's real on-screen origin
	 * can be measured: the client records the component and the slot it is over
	 * ({@code MiniMenu:261}, {@code mouseOverInventoryObjectIndex}) but not where
	 * that slot was drawn.
	 */
	private void probeInventoryHover() {
		if (!Boolean.getBoolean("9lite.debugInv")) {
			return;
		}
		// The pointer position in the client's own space. The shell's canvas is
		// smaller than its window, so a test that aims at a slot from window pixels
		// has to convert through this first. Printed on change so a sweep maps the
		// two spaces directly.
		// ...and the interface hit-test's own pointer, which is where a click on a
		// side-panel tab has to land. If the two disagree, clicks on interfaces go
		// to the wrong place while world clicks stay correct, which is exactly the
		// symptom the dead tab strip showed.
		final String pointer = rt4.Mouse.lastMouseX + "," + rt4.Mouse.lastMouseY
			+ " interface " + rt4.ScriptRunner.interfaceMouseX + "," + rt4.ScriptRunner.interfaceMouseY;
		if (!pointer.equals(lastPointer)) {
			lastPointer = pointer;
			System.out.println("Mouse: " + pointer);
		}
		// The hit-test in Cs1ScriptRunner records the inventory component's
		// absolute draw origin every tick the pointer is inside its box, whether or
		// not a slot is filled. That is the number the slot rectangles need, and it
		// does not depend on hovering an item.
		final String origin = rt4.MiniMenu.inventoryComponentX + "," + rt4.MiniMenu.inventoryComponentY;
		if (!origin.equals(lastInvOrigin)) {
			lastInvOrigin = origin;
			System.out.println("Inv: origin " + origin + " at mouse " + rt4.Mouse.lastMouseX + ","
				+ rt4.Mouse.lastMouseY);
		}
		// The drawn origin InventoryBounds prefers: what the layout pass recorded for
		// the component this frame, if it has been drawn at all.
		final rt4.Component bag = rt4.InventoryBounds.fixedInventory();
		if (bag != null) {
			final java.awt.Point drawn = rt4.InventoryBounds.drawOrigin(bag);
			final String draw = drawn == null ? "none" : drawn.x + "," + drawn.y;
			if (!draw.equals(lastInvDraw)) {
				lastInvDraw = draw;
				System.out.println("Inv: drawOrigin " + draw + " valid " + bag.liteDrawValid + " component at "
					+ bag.x + "," + bag.y + " slot0 " + rt4.InventoryBounds.absoluteSlotBounds(bag,
						rt4.InventoryBounds.INVENTORY_INTERFACE, 0));
			}
		}
		final rt4.Component hovered = rt4.InterfaceList.mouseOverInventoryInterface;
		if (hovered == null) {
			return;
		}
		final int slot = rt4.MiniMenu.inventoryHoverSlot;
		int interfaceId = hovered.id >> 16;
		java.awt.Rectangle drawn = rt4.InventoryBounds.absoluteSlotBounds(hovered, interfaceId, slot);
		final String check = drawn == null ? "no-rect"
			: "rect " + drawn.x + "," + drawn.y + " " + drawn.width + "x" + drawn.height
				+ (drawn.contains(rt4.Mouse.lastMouseX, rt4.Mouse.lastMouseY) ? " MATCH" : " MISS");
		final String signature = interfaceId + ":" + (hovered.id & 0xFFFF) + " slot " + slot
			+ " origin " + rt4.MiniMenu.inventoryComponentX + "," + rt4.MiniMenu.inventoryComponentY
			+ " drawn " + hovered.liteDrawX + "," + hovered.liteDrawY + " " + check
			+ " at " + rt4.Mouse.lastMouseX + "," + rt4.Mouse.lastMouseY;
		if (!signature.equals(lastHover)) {
			lastHover = signature;
			System.out.println("Inv: hover " + signature);
		}
	}
	private GameState lastState = GameState.UNKNOWN;
	private String lastMenuSignature = "";
	private boolean menuOpen;

	/**
	 * The loc the client last reported on each scene tile and layer, so a change
	 * that repeats - the client re-adds a loc while its model streams in - only
	 * reaches plugins once. Cleared when the scene origin moves, because the
	 * scene coordinates then mean different world tiles.
	 */
	private final Map<Integer, LocState> locs = new HashMap<>();
	private int locOriginX = Integer.MIN_VALUE;
	private int locOriginY = Integer.MIN_VALUE;
	private boolean eventDebug = Boolean.getBoolean("9lite.debugEvents");
	private net.runelite.client.plugins.overlay.OverlayLayer overlayLayer;
	private Rt4ClientThread clientThread;

	/**
	 * The config group and key the last game tab is saved under, next to the window
	 * state ClientUI keeps in the same group ("clientSidebarClosed", "clientMaximized").
	 */
	private static final String CONFIG_GROUP = "runelite";
	private static final String CONFIG_CLIENT_TAB = "clientTab";
	private final net.runelite.client.config.ConfigManager configManager;

	public Rt4EventBridge(EventBus eventBus) {
		this(eventBus, null);
	}

	public Rt4EventBridge(EventBus eventBus, net.runelite.client.config.ConfigManager configManager) {
		this.eventBus = eventBus;
		this.configManager = configManager;
	}

	/**
	 * Gives the bridge the shell's client thread, so work queued from Swing or
	 * from the event bus runs on the next game tick.
	 */
	public void setClientThread(Rt4ClientThread clientThread) {
		this.clientThread = clientThread;
	}

	/**
	 * Gives the bridge the shell's overlay layer, so the client's per-frame
	 * overlay callback has somewhere to paint. Without it the client still calls
	 * the hook, and nothing is drawn.
	 */
	public void setOverlayLayer(net.runelite.client.plugins.overlay.OverlayLayer overlayLayer) {
		this.overlayLayer = overlayLayer;
	}

	/** The client's frame, before the scene is drawn: plugins add their models. */
	@Override
	public void addSceneObjects() {
		if (overlayLayer != null) {
			// Hulls belong to one frame; the scene draws its models after this.
			overlayLayer.clearModelHulls();
			overlayLayer.addSceneObjects();
		}
	}

	/** One actor body model, with the camera arguments its render call got. */
	@Override
	public void modelDrawn(Object entity, rt4.Model model, int orientation, int sceneX, int sceneZ,
		int sceneY, int sinPitch, int cosPitch, int sinYaw, int cosYaw) {
		if (overlayLayer != null && overlayLayer.wantsModelHulls()) {
			overlayLayer.modelDrawn(entity, model, orientation, sceneX, sceneZ, sceneY,
				sinPitch, cosPitch, sinYaw, cosYaw);
		}
	}

	/** The client's frame, after the interfaces and before the buffer is shown. */
	@Override
	public void drawOverlays() {
		if (overlayLayer != null) {
			overlayLayer.paint();
		}
	}

	/** The frame's last pass: overlays that belong above the interfaces. */
	@Override
	public void drawTopOverlays() {
		if (overlayLayer != null) {
			overlayLayer.paintTop();
		}
	}

	@Override
	public void drawMinimapOverlays() {
		if (overlayLayer != null) {
			overlayLayer.paintMinimap();
		}
	}



	/** Registers with the client. Call once, before the game loop starts. */
	public void install() {
		LiteHooks.setListener(this);
		// The tab the player had open last time, so the first frame after login opens
		// that one instead of the inventory. InterfaceList only needs the index; a tab
		// the server never opens falls back to the inventory on its own.
		if (configManager != null) {
			final String stored = configManager.getConfiguration(CONFIG_GROUP, CONFIG_CLIENT_TAB);
			if (stored != null) {
				try {
					rt4.InterfaceList.setPreferredTab(Integer.parseInt(stored.trim()));
				} catch (NumberFormatException ex) {
					System.err.println("Ignoring stored tab \"" + stored + "\": not a tab index");
				}
			}
		}
	}

	@Override
	public void tabSelected(int index) {
		if (configManager != null) {
			configManager.setConfiguration(CONFIG_GROUP, CONFIG_CLIENT_TAB, String.valueOf(index));
		}
	}

	/**
	 * {@code ::} commands to run once the player is in the world, set from
	 * {@code --command} (see {@link net.runelite.client.LiteUI}). Same path the
	 * Commands panel uses, so it works while a dialogue owns the chatbox.
	 *
	 * <p>Semicolons separate several commands, which is what makes a multi-teleport
	 * regression run possible in one session: each map rebuild resizes the scene
	 * ({@code SceneGraph.SIZE}) and that is exactly what used to crash the client.
	 * They are spaced out so one teleport's map load finishes before the next.</p>
	 */
	private static final java.util.List<String> pendingCommands = new java.util.ArrayList<>();
	/** Ticks to wait between two queued commands, about three seconds. */
	private static final int COMMAND_SPACING_TICKS = 16;
	private int ticksSinceCommand;

	/** Asks for commands to be run, semicolons separating more than one. */
	public static void requestCommand(String commands) {
		for (String command : commands.split(";")) {
			final String trimmed = command.trim();
			if (!trimmed.isEmpty()) {
				pendingCommands.add(trimmed);
			}
		}
	}

	private void runPendingCommand() {
		if (pendingCommands.isEmpty()) {
			return;
		}
		if (rt4.PlayerList.self == null) {
			return;
		}
		if (ticksSinceCommand++ < COMMAND_SPACING_TICKS) {
			return;
		}
		ticksSinceCommand = 0;
		final String command = pendingCommands.remove(0);
		System.out.println("Client: running command " + command);
		rt4.Cheat.execute(rt4.JagString.parse("::" + command));
	}

	@Override
	public void gameTick() {
		if (clientThread != null) {
			clientThread.runPending();
		}
		runPendingCommand();
		probeInventoryBounds();
		probeInventoryHover();
		eventBus.post(new GameTick());
	}

	/**
	 * {@code -D9lite.debugInv=true} prints the inventory geometry once, a few ticks
	 * after login, so the numbers {@code rt4.InventoryBounds} computes can be held
	 * against a screenshot. It also lists every visible type-2 (inventory)
	 * component, which is how the fixed backpack is identified rather than assumed.
	 */
	private void probeInventoryBounds() {
		if (!Boolean.getBoolean("9lite.debugInv") || inventoryProbed || ++inventoryProbeTicks < 5) {
			return;
		}
		inventoryProbed = true;
		final rt4.Component[][] all = rt4.InterfaceList.components;
		if (all == null) {
			return;
		}
		for (int interfaceId = 0; interfaceId < all.length; interfaceId++) {
			final rt4.Component[] children = all[interfaceId];
			if (children == null) {
				continue;
			}
			for (int componentId = 0; componentId < children.length; componentId++) {
				final rt4.Component component = children[componentId];
				if (component == null || component.type != 2 || component.baseWidth <= 0 || component.baseHeight <= 0) {
					continue;
				}
				System.out.println("Inv: " + interfaceId + ":" + componentId + " " + component.baseWidth + "x"
					+ component.baseHeight + " at " + component.x + "," + component.y + " slot "
					+ rt4.InventoryBounds.SLOT_SIZE + " margin " + component.invMarginX + "," + component.invMarginY
					+ " firstItem " + rt4.InventoryBounds.itemAt(component, 0));
			}
		}
		final rt4.HashTableIterator hosts = new rt4.HashTableIterator(rt4.InterfaceList.openInterfaces);
		for (rt4.Node node = hosts.first(); node != null; node = hosts.next()) {
			final rt4.ComponentPointer ptr = (rt4.ComponentPointer) node;
			final rt4.Component host = rt4.InterfaceList.getComponent((int) ptr.key);
			System.out.println("Inv: open host " + (ptr.key >> 16) + ":" + (ptr.key & 0xFFFF)
				+ " -> interface " + ptr.interfaceId + " host "
				+ (host == null ? "unresolved" : host.x + "," + host.y + " " + host.width + "x" + host.height));
		}
		final rt4.Component bag = rt4.InventoryBounds.fixedInventory();
		if (bag == null) {
			System.out.println("Inv: fixed inventory 149:0 not loaded");
			return;
		}
		System.out.println("Inv: 149:0 at " + bag.x + "," + bag.y + " slots " + rt4.InventoryBounds.slotCount(bag)
			+ " slot0 " + rt4.InventoryBounds.slotBounds(bag, 0) + " slot27 "
			+ rt4.InventoryBounds.slotBounds(bag, 27));
		System.out.println("Inv: absolute origin "
			+ rt4.InventoryBounds.absoluteOrigin(bag, rt4.InventoryBounds.INVENTORY_INTERFACE)
			+ " abs slot0 " + rt4.InventoryBounds.absoluteSlotBounds(bag,
				rt4.InventoryBounds.INVENTORY_INTERFACE, 0)
			+ " abs slot27 " + rt4.InventoryBounds.absoluteSlotBounds(bag,
				rt4.InventoryBounds.INVENTORY_INTERFACE, 27));
		for (int slot = 0; slot < rt4.InventoryBounds.slotCount(bag); slot++) {
			final int item = rt4.InventoryBounds.itemAt(bag, slot);
			if (item >= 0) {
				System.out.println("Inv: slot " + slot + " item " + item + " x"
					+ rt4.InventoryBounds.slotBounds(bag, slot).x);
			}
		}
	}

	/**
	 * 9Lite: the client has given up (no update server, no game server, a crash).
	 *
	 * <p>In a browser this error navigates to {@code error_game_<name>.ws}, a page
	 * that explains what went wrong. There is no browser here and the navigation
	 * fails inside the client's own {@code try}. The loading line under the bar is
	 * set by the core client itself (step 736), so the shell adds the reason where
	 * a user can see it without reading a log: the window title and a popup. The log line still
	 * gets the server, because that is what has to be started or edited.</p>
	 */
	@Override
	public void fatalError(String error) {
		final String message = fatalMessage(error);
		// The ports stay out of the title: the update server's is server_port plus
		// the world id, which this side does not have. Naming the config keys that
		// do describe the address is more useful than one port that may be wrong.
		final rt4.GlobalJsonConfig config = rt4.GlobalJsonConfig.instance;
		System.out.println("9Lite: " + message + (config == null ? ""
			: " (config.json ip_management=" + config.host() + ", server_port=" + config.port() + ")")
			+ " (error_game_" + error + ")");
		for (java.awt.Window window : java.awt.Window.getWindows()) {
			if (window instanceof ContainableFrame && window.isShowing()) {
				((ContainableFrame) window).setTitle("9Lite - " + message);
			}
		}
		net.runelite.client.ui.LiteErrorDialog.show(message, fatalDetail(error));
	}

	/** Clears the stale error title and popup after the update server answers. */
	@Override
	public void updateServerRecovered() {
		for (java.awt.Window window : java.awt.Window.getWindows()) {
			if (window instanceof ContainableFrame && window.isShowing()) {
				((ContainableFrame) window).setTitle("9Lite");
			}
		}
		net.runelite.client.ui.LiteErrorDialog.dismiss();
	}

	/**
	 * The popup's second paragraph: the address the client dialled and what to do
	 * about it. The title alone says the server is unreachable, which is only half
	 * of what a player needs to know - the host and the config keys to edit are
	 * the other half.
	 */
	private static String fatalDetail(String error) {
		final rt4.GlobalJsonConfig config = rt4.GlobalJsonConfig.instance;
		final String address = config == null
			? "the address in client/config.json"
			: config.host() + " (server_port " + config.port() + ")";
		if (error.startsWith("js5connect") || "js5io".equals(error) || "js5crc".equals(error)) {
			return "The client could not reach " + address + ". Start that server, or edit "
				+ "ip_management and server_port in client/config.json to match one that is "
				+ "running. The client keeps retrying, so this popup can be closed. "
				+ "docs/RUNNING.md has the local-server recipe.";
		}
		if (error.startsWith("worldlist")) {
			return "The client could not read the server list from " + address
				+ ". Check ip_management and wl_port in client/config.json.";
		}
		if ("wrongjava".equals(error)) {
			return "This Java cannot run the client. docs/RUNNING.md names the JDK it needs.";
		}
		return "The client stopped with error_game_" + error
			+ ". docs/RUNNING.md and the log have the details.";
	}

	/** A sentence for the errors {@code GameShell.error} reports, with the server. */
	private static String fatalMessage(String error) {
		final rt4.GlobalJsonConfig config = rt4.GlobalJsonConfig.instance;
		final String server = config == null ? "" : " at " + config.host();
		if (error.startsWith("js5connect") || "js5io".equals(error) || "js5crc".equals(error)
			|| "js5connect_outofdate".equals(error)) {
			return "Cannot reach the update server" + server + " - is it running?";
		}
		if (error.startsWith("worldlist")) {
			return "Cannot reach the server list" + server;
		}
		if ("wrongjava".equals(error)) {
			return "This Java cannot run the client - see docs/RUNNING.md";
		}
		return "The client stopped with error_game_" + error;
	}

	@Override
	public void gameStateChanged(int state) {
		// The account plugin's auto-login needs to know the world was reached, so a
		// later logout can log in again (rt4.AutoLogin).
		rt4.AutoLogin.gameStateChanged(state);
		final GameState gameState = gameState(state);
		if (gameState == lastState) {
			return;
		}
		lastState = gameState;
		// A new scene, or a logout, invalidates every loc the bridge has on file.
		locs.clear();
		locOriginX = Integer.MIN_VALUE;
		locOriginY = Integer.MIN_VALUE;
		final GameStateChanged event = new GameStateChanged();
		event.setGameState(gameState);
		eventBus.post(event);
	}

	@Override
	public void statChanged(int skillId, int xp, int baseLevel, int boostedLevel) {
		// 2009scape has no skill past construction; the enum's extra entries stay unused.
		if (skillId < 0 || skillId >= 23) {
			return;
		}
		eventBus.post(new StatChanged(Skill.values()[skillId], xp, baseLevel, boostedLevel));
	}

	/**
	 * RT4 rebuilds the mini menu every 20 ms cycle, so the entries only become
	 * events when they change. {@link MenuOpened} is the closed-to-open edge.
	 */
	/**
	 * The row a plain left click should run (see {@link rt4.LiteHooks}). The menu
	 * swapper answers: it is the only thing that knows which option the player asked
	 * to left-click, and inventory options are the ones the client will not run by
	 * itself.
	 */
	@Override
	public int leftClickMenuEntry() {
		return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
	}

	@Override
	public int shiftClickMenuEntry() {
		return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.shiftClickMenuEntry();
	}

	/**
	 * The account plugin keeps the name and password the login screen sent, and
	 * hands them back while the login screen is up (see {@link rt4.AutoLogin}).
	 */
	@Override
	public void exitRequested() {
		net.runelite.client.ui.ClientUI.requestShutdown();
	}

	@Override
	public void loginAttempted(String username, String password) {
		net.runelite.client.plugins.account.AccountPlugin.loginAttempted(username, password);
	}

	@Override
	public LiteHooks.Account rememberedAccount() {
		return net.runelite.client.plugins.account.AccountPlugin.rememberedAccount();
	}

	@Override
	public void menuChanged() {
		final boolean open = Cs1ScriptRunner.isMenuOpen;
		// The game's own rows are sorted by now, and the menu is drawn after this
		// hook: an overlay's rows go on top of them here, as RuneLite's menu entries
		// do, and before the menu is read below so the events describe what the
		// player sees.
		if (!open && overlayLayer != null) {
			overlayLayer.appendMenuEntries();
		}
		final List<MenuEntry> entries = readMenu();
		final String signature = menuSignature(entries);
		if (!signature.equals(lastMenuSignature)) {
			if (Boolean.getBoolean("9lite.debugMenu")) {
				// What the game view offers under the pointer, printed when it
				// changes: a headless run can find an object to click by hovering a
				// grid of points instead of by reading screenshots.
				final StringBuilder line = new StringBuilder("Menu: ");
				line.append(rt4.Mouse.lastMouseX).append(',').append(rt4.Mouse.lastMouseY);
				for (MenuEntry entry : entries) {
					line.append(" [").append(entry.getOption()).append(' ').append(entry.getTarget()).append(']');
				}
				System.out.println(line);
			}
			for (MenuEntry entry : entries) {
				eventBus.post(new MenuEntryAdded(entry));
			}
		}
		// The client sorts before this hook and draws after it, so this is where a
		// plugin can still reorder or collapse what it has been given.
		eventBus.post(new net.runelite.api.events.PostMenuSort());
		// Remember the menu the plugins leave behind: the client rebuilds its own
		// menu every cycle, so a plugin edit has to be reported and applied again
		// while the player still hovers the same spot.
		lastMenuSignature = menuSignature(readMenu());
		// RT4 opens the menu a cycle before its options are appended, so wait for
		// the first frame that has real entries instead of reporting "Cancel" alone.
		if (open && !menuOpen && entries.size() > 1) {
			menuOpen = true;
			final MenuOpened event = new MenuOpened();
			event.setMenuEntries(entries.toArray(new MenuEntry[0]));
			eventBus.post(event);
		} else if (!open) {
			menuOpen = false;
		}
	}

	/** A row an overlay added to the client's menu: hand it back, send nothing. */
	@Override
	public void overlayMenuClicked(int index) {
		final net.runelite.client.plugins.overlay.OverlayLayer layer = overlayLayer;
		if (layer != null) {
			layer.menuEntryClicked(index);
		}
	}

	@Override
	public void menuOptionClicked(int index) {
		if (index < 0 || index >= MiniMenu.size) {
			return;
		}
		eventBus.post(new MenuOptionClicked(menuEntry(index)));
	}

	@Override
	public boolean hideEntity(Object entity) {
		return net.runelite.client.plugins.lite.LiteEntityHider.hide(entity);
	}

	@Override
	public int dragDelay() {
		return net.runelite.client.plugins.lite.LiteDragDelay.ticks();
	}

	@Override
	public int skillTabLevel(int skill, int actualLevel, int xp) {
		return net.runelite.client.plugins.lite.LiteVirtualLevels.skillTabLevel(skill, actualLevel, xp);
	}

	@Override
	public int skillTabTotalLevel(int skill, int actualLevel, int xp) {
		return net.runelite.client.plugins.lite.LiteVirtualLevels.skillTabTotalLevel(skill, actualLevel, xp);
	}

	@Override
	public boolean zoomMinimap(int notches) {
		return net.runelite.client.plugins.lite.LiteMinimapZoom.zoom(notches);
	}

	@Override
	public boolean compassClicked() {
		return net.runelite.client.plugins.lite.LiteCompassLook.click();
	}

	@Override
	public String filterChat(int type, String name, String message) {
		return net.runelite.client.plugins.lite.LiteChatFilters.filter(type,
			name, message == null ? "" : message);
	}

	@Override
	public boolean repeatedChat(int type, String name, String message) {
		return net.runelite.client.plugins.lite.LiteChatFilters.repeated(type,
			name, message == null ? "" : message);
	}

	@Override
	public String collapseChat(int previousType, int type, String name, String message,
		String previousName, String previousMessage) {
		return net.runelite.client.plugins.lite.LiteChatFilters.collapse(previousType, type,
			name, message == null ? "" : message, previousName, previousMessage == null ? "" : previousMessage);
	}

	@Override
	public String chatTimestamp(int type, String name, String message, long epochSeconds) {
		final String prefix = net.runelite.client.plugins.lite.LiteChatTimestamps.prefix(
			type, name, message, epochSeconds);
		return prefix == null || prefix.isEmpty() ? null : prefix;
	}

	@Override
	public boolean isFriend(String name) {
		final String wanted = standardChatName(name);
		if (wanted.isEmpty()) {
			return false;
		}
		if (PlayerList.self != null && PlayerList.self.username != null
			&& wanted.equals(standardChatName(PlayerList.self.username.toString()))) {
			return false;
		}
		for (int i = 0; i < rt4.FriendsList.size; i++) {
			if (rt4.FriendsList.usernames[i] != null
				&& wanted.equals(standardChatName(rt4.FriendsList.usernames[i].toString()))) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isFriendsChatMember(String name) {
		final String wanted = standardChatName(name);
		if (wanted.isEmpty() || rt4.ClanChat.members == null) {
			return false;
		}
		final int limit = Math.min(rt4.ClanChat.size, rt4.ClanChat.members.length);
		for (int i = 0; i < limit; i++) {
			final rt4.ClanMember member = rt4.ClanChat.members[i];
			if (member != null && member.username != null
				&& wanted.equals(standardChatName(member.username.toString()))) {
				return true;
			}
		}
		return false;
	}

	private static String standardChatName(String name) {
		return name == null ? "" : Text.standardize(Text.sanitize(name));
	}

	@Override
	public void chatMessage(int type, String name, String message, String sender) {
		if (eventDebug) {
			// Plugins match on the mapped type, so print both: the raw int the client used
			// and what it became (a wrong mapping silently disables whole plugins).
			System.out.println("chat raw=" + type + " mapped=" + ChatMessageType.of(type)
				+ " name=" + name + " msg=" + message);
		}
		final Rt4MessageNode node = new Rt4MessageNode(ChatMessageType.of(type), name, sender, message,
			(int) (System.currentTimeMillis() / 1000L));
		eventBus.post(new ChatMessage(node, node.getType(), node.getName(), node.getValue(), node.getSender(),
			node.getTimestamp()));
	}

	@Override
	public void npcSpawned(int npcIndex) {
		final Rt4Npc npc = npcAt(npcIndex);
		if (npc != null) {
			eventBus.post(new NpcSpawned(npc));
		}
	}

	@Override
	public void npcDespawned(int npcIndex) {
		final Rt4Npc npc = npcAt(npcIndex);
		if (Boolean.getBoolean("9lite.debugLoot")) {
			System.out.println("loot-debug bridge despawn #" + npcIndex + " " + (npc == null ? "(no snapshot)" : npc.getName()));
		}
		if (npc != null) {
			eventBus.post(new NpcDespawned(npc));
		}
	}

	@Override
	public void playerSpawned(int playerIndex) {
		final Player player = playerAt(playerIndex);
		if (player == null) {
			return;
		}
		if (eventDebug) {
			System.out.println("events: player spawned " + player.getName() + " #" + playerIndex);
		}
		eventBus.post(new PlayerSpawned(player));
	}

	@Override
	public void playerDespawned(int playerIndex) {
		final Player player = playerAt(playerIndex);
		if (player == null) {
			return;
		}
		if (eventDebug) {
			System.out.println("events: player despawned " + player.getName() + " #" + playerIndex);
		}
		eventBus.post(new PlayerDespawned(player));
	}

	/**
	 * Announces a loc add, replace or remove. The client re-adds a loc while its
	 * model streams in and reverts a temporary change, so only a real change of
	 * id reaches plugins; the removal of a loc that was never announced is dropped.
	 */
	@Override
	public void locChanged(int level, int x, int y, int layer, int locId, int shape, int orientation) {
		if (Camera.originX != locOriginX || Camera.originY != locOriginY) {
			locOriginX = Camera.originX;
			locOriginY = Camera.originY;
			locs.clear();
		}

		final int key = level << 26 | x << 19 | y << 12 | layer;
		LocState previous = locs.get(key);
		if (previous == null) {
			// The hook runs before the client applies the change, so the scene's
			// own key for this tile still holds the loc that is being replaced or
			// removed. That is how a change to a loc nobody has seen change yet
			// still gets its despawn.
			previous = sceneLoc(level, x, y, layer);
		}
		if (previous != null && previous.id == locId) {
			return;
		}

		final Rt4Tile tile = new Rt4Tile(level, x, y);
		if (previous != null) {
			final GameObject gone = Rt4GameObjects.create(level, x, y, layer, previous.id, previous.shape,
				previous.orientation);
			locs.remove(key);
			if (eventDebug) {
				System.out.println("events: object despawned " + previous.id + " at " + x + "," + y
					+ " layer " + layer);
			}
			final GameObjectDespawned event = new GameObjectDespawned();
			event.setTile(tile);
			event.setGameObject(gone);
			eventBus.post(event);
		}

		if (locId >= 0) {
			locs.put(key, new LocState(locId, shape, orientation));
			if (eventDebug) {
				System.out.println("events: object spawned " + locId + " at " + x + "," + y
					+ " layer " + layer + " shape " + shape);
			}
			final GameObjectSpawned spawned = new GameObjectSpawned();
			spawned.setTile(tile);
			spawned.setGameObject(Rt4GameObjects.create(level, x, y, layer, locId, shape, orientation));
			eventBus.post(spawned);
		}
	}

	@Override
	public void itemSpawned(int level, int x, int y, int itemId, int quantity) {
		final Rt4Tile tile = new Rt4Tile(level, x, y);
		final Rt4TileItem item = new Rt4TileItem(itemId, quantity);
		tile.addGroundItem(item);
		eventBus.post(new ItemSpawned(tile, item));
	}

	@Override
	public void itemDespawned(int level, int x, int y, int itemId, int quantity) {
		final Rt4Tile tile = new Rt4Tile(level, x, y);
		final Rt4TileItem item = new Rt4TileItem(itemId, quantity);
		eventBus.post(new ItemDespawned(tile, item));
	}

	/** The loc the scene holds on one tile and layer right now, or null. */
	private static LocState sceneLoc(int level, int x, int y, int layer) {
		final long key;
		switch (layer) {
			case 0:
				key = rt4.SceneGraph.getWallKey(level, x, y);
				break;
			case 1:
				key = rt4.SceneGraph.getWallDecorKey(level, x, y);
				break;
			case 2:
				key = rt4.SceneGraph.getSceneryKey(level, x, y);
				break;
			default:
				key = rt4.SceneGraph.getGroundDecorKey(level, x, y);
				break;
		}
		if (key == 0L) {
			return null;
		}
		final int id = Integer.MAX_VALUE & (int) (key >>> 32);
		return new LocState(id, (int) key >> 14 & 0x1F, (int) key >> 20 & 0x3);
	}

	private static Player playerAt(int playerIndex) {
		if (playerIndex < 0 || playerIndex >= PlayerList.players.length) {
			return null;
		}
		final rt4.Player player = PlayerList.players[playerIndex];
		return player == null ? null : Rt4Players.create(player);
	}

	/** The loc on one scene tile and layer, as the bridge last reported it. */
	private static final class LocState {
		final int id;
		final int shape;
		final int orientation;

		LocState(int id, int shape, int orientation) {
			this.id = id;
			this.shape = shape;
			this.orientation = orientation;
		}
	}

	private static Rt4Npc npcAt(int npcIndex) {
		if (npcIndex < 0 || npcIndex >= NpcList.npcs.length) {
			return null;
		}
		final rt4.Npc npc = NpcList.npcs[npcIndex];
		return npc == null || npc.type == null ? null : new Rt4Npc(npc, npcIndex);
	}

	private static List<MenuEntry> readMenu() {
		final List<MenuEntry> entries = new ArrayList<>(MiniMenu.size);
		for (int i = 0; i < MiniMenu.size; i++) {
			entries.add(menuEntry(i));
		}
		return entries;
	}

	private static Rt4MenuEntry menuEntry(int index) {
		final int action = MiniMenu.actions[index];
		final int code = action >= 2000 ? action - 2000 : action;
		// A scenery entry's key is the 64-bit pick result: scene x in the low 7
		// bits, scene y in the next 7, the entity kind above those and the
		// location id in the top half, which is what identifies the object.
		final int identifier = isObjectAction(code)
			? (int) (MiniMenu.keys[index] >>> 32) & Integer.MAX_VALUE
			: (int) MiniMenu.keys[index];
		final Rt4MenuEntry entry = new Rt4MenuEntry(text(MiniMenu.ops[index]), text(MiniMenu.opBases[index]),
			identifier, menuAction(code), MiniMenu.intArgs1[index], MiniMenu.intArgs2[index]);
		entry.setIndex(index);
		if (isNpcAction(code)) {
			entry.setNpc(npcAt(identifier));
		}
		if (isFirstItemAction(code)) {
			entry.setItemOp(1);
		}
		return entry;
	}

	private static String menuSignature(List<MenuEntry> entries) {
		final StringBuilder builder = new StringBuilder(64);
		for (MenuEntry entry : entries) {
			builder.append(entry.getOption()).append('|')
				.append(entry.getTarget()).append('|')
				.append(entry.getType().getId()).append('|')
				.append(entry.getIdentifier()).append('|')
				.append(entry.getParam0()).append('|')
				.append(entry.getParam1()).append('\n');
		}
		return builder.toString();
	}

	private static boolean isObjectAction(int code) {
		return code == MiniMenu.LOC_ACTION_1 || code == MiniMenu.LOC_ACTION_2 || code == MiniMenu.LOC_ACTION_3
			|| code == MiniMenu.LOC_ACTION_4 || code == MiniMenu.LOC_ACTION_5 || code == MiniMenu.LOC_ACTION_EXAMINE
			|| code == MiniMenu.OBJ_LOC_ACTION;
	}

	private static boolean isNpcAction(int code) {
		return code == MiniMenu.NPC_ACTION_1 || code == MiniMenu.NPC_ACTION_2 || code == MiniMenu.NPC_ACTION_3
			|| code == MiniMenu.NPC_ACTION_4 || code == MiniMenu.NPC_ACTION_5 || code == MiniMenu.NPC_EXAMINE;
	}

	private static boolean isFirstItemAction(int code) {
		return code == MiniMenu.OBJ_IN_COMPONENT_ACTION_1 || code == MiniMenu.OBJSTACK_ACTION_1;
	}

	/**
	 * Maps RT4's action codes onto RuneLite's menu actions. RT4 names the codes
	 * it handles, so the NPC, object, ground item, player and component ops map
	 * cleanly; a few legacy codes stay UNKNOWN until something needs them.
	 */
	static MenuAction menuAction(int code) {
		switch (code) {
			case MiniMenu.WALK_HERE:
				return MenuAction.WALK;
			case MiniMenu.NPC_ACTION_1:
				return MenuAction.NPC_FIRST_OPTION;
			case MiniMenu.NPC_ACTION_2:
				return MenuAction.NPC_SECOND_OPTION;
			case MiniMenu.NPC_ACTION_3:
				return MenuAction.NPC_THIRD_OPTION;
			case MiniMenu.NPC_ACTION_4:
				return MenuAction.NPC_FOURTH_OPTION;
			case MiniMenu.NPC_ACTION_5:
				return MenuAction.NPC_FIFTH_OPTION;
			case MiniMenu.NPC_EXAMINE:
				return MenuAction.EXAMINE_NPC;
			case MiniMenu.LOC_ACTION_1:
				return MenuAction.GAME_OBJECT_FIRST_OPTION;
			case MiniMenu.LOC_ACTION_2:
				return MenuAction.GAME_OBJECT_SECOND_OPTION;
			case MiniMenu.LOC_ACTION_3:
				return MenuAction.GAME_OBJECT_THIRD_OPTION;
			case MiniMenu.LOC_ACTION_4:
				return MenuAction.GAME_OBJECT_FOURTH_OPTION;
			case MiniMenu.LOC_ACTION_5:
				return MenuAction.GAME_OBJECT_FIFTH_OPTION;
			case MiniMenu.PLAYER_ACTION_1:
				return MenuAction.PLAYER_FIRST_OPTION;
			case MiniMenu.PLAYER_FOLLOW_ACTION:
				return MenuAction.PLAYER_SECOND_OPTION;
			case MiniMenu.PLAYER_ACTION_TRADE:
				return MenuAction.PLAYER_THIRD_OPTION;
			case MiniMenu.PLAYER_REQ_ASSIST_ACTION:
				return MenuAction.PLAYER_FOURTH_OPTION;
			case MiniMenu.PLAYER_ACTION_5:
				return MenuAction.PLAYER_FIFTH_OPTION;
			case MiniMenu.LOC_ACTION_EXAMINE:
				return MenuAction.EXAMINE_OBJECT;
			case MiniMenu.OBJ_LOC_ACTION:
				return MenuAction.ITEM_USE_ON_GAME_OBJECT;
			case MiniMenu.OBJSTACK_ACTION_1:
				return MenuAction.GROUND_ITEM_FIRST_OPTION;
			case MiniMenu.OBJSTACK_ACTION_2:
				return MenuAction.GROUND_ITEM_SECOND_OPTION;
			case MiniMenu.OBJ_EXAMINE:
				return MenuAction.EXAMINE_ITEM_GROUND;
			case MiniMenu.OBJ_EXAMINE_IN_COMPONENT:
				return MenuAction.CC_OP_LOW_PRIORITY;
			case MiniMenu.OBJ_IN_COMPONENT_ACTION_1:
				return MenuAction.ITEM_FIRST_OPTION;
			case MiniMenu.OBJ_IN_COMPONENT_ACTION_4:
				return MenuAction.ITEM_FOURTH_OPTION;
			case MiniMenu.COMPONENT_OBJSTACK_ACTION:
				return MenuAction.CC_OP;
			case MiniMenu.COMPONENT_ACTION_CLOSE:
				return MenuAction.WIDGET_CLOSE;
			case MiniMenu.LITE_TILE_MARK:
			case MiniMenu.LITE_INVENTORY_TAG:
			case MiniMenu.LITE_BANK_PLACEHOLDER:
				// 9Lite entries the client does not dispatch; the plugin that put
				// them there reads the click itself.
				return MenuAction.RUNELITE;
			case 1005: // the "Cancel" entry RT4 puts in an empty menu
				return MenuAction.CANCEL;
			default:
				return MenuAction.UNKNOWN;
		}
	}

	private static String text(JagString string) {
		return string == null ? "" : string.toString();
	}

	private static GameState gameState(int state) {
		for (GameState candidate : GameState.values()) {
			if (candidate.getState() == state) {
				return candidate;
			}
		}
		return GameState.UNKNOWN;
	}
}
