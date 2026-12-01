/*
 * 9Lite shell event bridge (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.util.ArrayList;
import java.util.HashMap;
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

	public Rt4EventBridge(EventBus eventBus) {
		this.eventBus = eventBus;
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

	@Override
	public void drawMinimapOverlays() {
		if (overlayLayer != null) {
			overlayLayer.paintMinimap();
		}
	}

	/** Registers with the client. Call once, before the game loop starts. */
	public void install() {
		LiteHooks.setListener(this);
	}

	@Override
	public void gameTick() {
		if (clientThread != null) {
			clientThread.runPending();
		}
		eventBus.post(new GameTick());
	}

	@Override
	public void gameStateChanged(int state) {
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
	@Override
	public void menuChanged() {
		final boolean open = Cs1ScriptRunner.isMenuOpen;
		final List<MenuEntry> entries = readMenu();
		final String signature = menuSignature(entries);
		if (!signature.equals(lastMenuSignature)) {
			lastMenuSignature = signature;
			for (MenuEntry entry : entries) {
				eventBus.post(new MenuEntryAdded(entry));
			}
		}
		// The client sorts before this hook and draws after it, so this is where a
		// plugin can still reorder or collapse what it has been given.
		eventBus.post(new net.runelite.api.events.PostMenuSort());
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

	@Override
	public void menuOptionClicked(int index) {
		if (index < 0 || index >= MiniMenu.size) {
			return;
		}
		eventBus.post(new MenuOptionClicked(menuEntry(index)));
	}

	@Override
	public boolean suppressChat(int type, String name, String message) {
		return net.runelite.client.plugins.lite.LiteChatFilters.suppress(type,
			name == null ? "" : name, message == null ? "" : message);
	}

	@Override
	public void chatMessage(int type, String name, String message, String sender) {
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
		final int identifier = (int) MiniMenu.keys[index];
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
			case MiniMenu.OBJSTACK_ACTION_1:
				return MenuAction.GROUND_ITEM_FIRST_OPTION;
			case MiniMenu.OBJSTACK_ACTION_2:
				return MenuAction.GROUND_ITEM_SECOND_OPTION;
			case MiniMenu.OBJ_IN_COMPONENT_ACTION_1:
				return MenuAction.ITEM_FIRST_OPTION;
			case MiniMenu.OBJ_IN_COMPONENT_ACTION_4:
				return MenuAction.ITEM_FOURTH_OPTION;
			case MiniMenu.COMPONENT_OBJSTACK_ACTION:
				return MenuAction.CC_OP;
			case MiniMenu.COMPONENT_ACTION_CLOSE:
				return MenuAction.WIDGET_CLOSE;
			case MiniMenu.LITE_TILE_MARK:
				// A 9Lite entry the client does not dispatch; the plugin that put
				// it there reads the click itself.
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
