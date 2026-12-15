/*
 * 9Lite interact highlight (not RuneLite code).
 *
 * RuneLite's InteractHighlightPlugin and InteractHighlightOverlay are the
 * behavioural reference: the thing under the cursor, and the thing last
 * interacted with, are outlined, in a colour per kind (NPC, object, item) and
 * per state (hover, interact). RuneLite outlines the entity's model; this
 * client exposes no model or hull, so the overlay outlines the entity's tile
 * instead, which is the same shape the NPC and player indicators use here.
 *
 * How each half is fed:
 *
 * - Hover: RuneLite reads the top menu entry to know what is under the cursor.
 *   The client's menu is read directly, as Ground Items does, and the top entry
 *   (last in the client's own order, the default action) says whether the cursor
 *   is over an NPC, an object or a ground item. The tile itself comes from the
 *   tile under the cursor, found the way the tile indicators find their hovered
 *   tile: the tiles around the player are projected and the one whose quad
 *   contains the cursor wins (lowest on screen when tiles overlap on a slope).
 * - Interact: RuneLite keeps the clicked entity until the interaction ends. This
 *   client reports the click (MenuOptionClicked) but not when the interaction
 *   finishes, so the highlight is kept for a few seconds and replaced by the
 *   next click. Both differences are recorded in docs/PROGRESS.md.
 *
 * Players use the same trick as NPCs: the client's menu says only that the
 * cursor is over a player, and the hull under the cursor says which one. The
 * player's own body is skipped, as RuneLite skips it.
 */
package net.runelite.client.plugins.interacthighlight;

import java.awt.Color;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.MiniMenu;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Interact Highlight",
	description = "Outlines entities you interact with or hover over",
	configName = "interacthighlight"
)
public final class InteractHighlightPlugin extends Plugin implements OverlayPainter {
	/** Same reach as the tile indicators' hovered tile. */
	private static final int HOVER_RADIUS = 14;

	/** Nothing: RuneLite's outline has no fill. */
	private static final Color NO_FILL = new Color(0, 0, 0, 0);

	/**
	 * How long a click stays highlighted. RuneLite clears it when the
	 * interaction ends; the client does not report that, so it expires instead.
	 */
	private static final long INTERACT_LIFETIME = 10_000L;

	/** What a menu entry or the cursor is over. */
	private enum Kind {
		NPC, PLAYER, OBJECT, ITEM
	}

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** The tile under the cursor, or -1 when the cursor is not over one. */
	private int hoverX = -1;
	private int hoverY = -1;

	/**
	 * The NPC whose model was under the cursor when it was clicked, so its hull
	 * can be outlined while the interaction highlight lasts. RuneLite outlines the
	 * model; the client hands over the hull of the body it drew this frame.
	 */
	private Object clickedNpc;

	/**
	 * The player whose model was under the cursor when it was clicked, for the
	 * same reason as {@link #clickedNpc}.
	 */
	private Object clickedPlayer;

	private Kind clickedKind;
	private boolean clickedNpcAttacked;
	private int clickedX = -1;
	private int clickedY = -1;
	private long clickedAt;

	public InteractHighlightPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
		overlayLayer.addHullConsumer(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		overlayLayer.removeHullConsumer(this);
		clickedKind = null;
		clickedNpcAttacked = false;
		clickedNpc = null;
		clickedPlayer = null;
		hoverX = -1;
	}

	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null) {
			return;
		}
		final Kind kind = kindOf(entry.getType());
		if (kind == null) {
			return;
		}
		// The tile the cursor was over when the click was made: the client
		// rebuilds its menu from the same cursor, so this is the clicked thing.
		if (hoverX < 0) {
			return;
		}
		clickedKind = kind;
		clickedNpcAttacked = kind == Kind.NPC && isNpcAttackAction(entry.getType());
		clickedX = hoverX;
		clickedY = hoverY;
		clickedAt = System.currentTimeMillis();
		clickedNpc = kind == Kind.NPC ? npcUnderCursor() : null;
		clickedPlayer = kind == Kind.PLAYER ? playerUnderCursor() : null;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final InteractHighlightConfig config = configManager.getConfig(InteractHighlightConfig.class);
		final int[] hoveredTile = graphics.hoveredTile(PlayerList.self.xFine >> 7,
			PlayerList.self.yFine >> 7, HOVER_RADIUS);
		hoverX = hoveredTile == null ? -1 : hoveredTile[0];
		hoverY = hoveredTile == null ? -1 : hoveredTile[1];

		final Kind hovered = hoveredKind();
		final boolean hoveredAttack = hovered == Kind.NPC && topMenuIsAttack();
		if (hovered != null && hoverX >= 0 && showHover(config, hovered)) {
			final Color tileColor = hovered == Kind.NPC
				? npcHoverColor(config, hoveredAttack) : hoverColor(config, hovered);
			graphics.drawTile(hoverX, hoverY, tileColor, config.borderWidth(), NO_FILL);
		}

		// RuneLite outlines the model under the cursor as well as its tile. The
		// hull is also what says which NPC that is: the client's menu only gives
		// the action, not the entity. An attack action uses RuneLite's separate
		// NPC attack hover color.
		if (hovered == Kind.NPC && showHover(config, Kind.NPC)) {
			for (rt4.Npc npc : hoveredNpcs()) {
				graphics.drawPolygon(overlayLayer.hullFor(npc), npcHoverColor(config, hoveredAttack));
			}
		}
		if (hovered == Kind.PLAYER && showHover(config, Kind.PLAYER)) {
			for (rt4.Player player : hoveredPlayers()) {
				graphics.drawPolygon(overlayLayer.hullFor(player), hoverColor(config, Kind.PLAYER));
			}
		}

		if (clickedKind != null && System.currentTimeMillis() - clickedAt > INTERACT_LIFETIME) {
			clickedKind = null;
			clickedNpcAttacked = false;
			clickedNpc = null;
			clickedPlayer = null;
		}
		if (clickedKind != null && clickedX >= 0 && showInteract(config, clickedKind)) {
			final Color tileColor = clickedKind == Kind.NPC
				? npcInteractColor(config, clickedNpcAttacked) : interactColor(config, clickedKind);
			graphics.drawTile(clickedX, clickedY, tileColor, config.borderWidth(), NO_FILL);
			if (clickedNpc != null) {
				graphics.drawPolygon(overlayLayer.hullFor(clickedNpc), npcInteractColor(config, clickedNpcAttacked));
			}
			if (clickedPlayer != null) {
				graphics.drawPolygon(overlayLayer.hullFor(clickedPlayer), interactColor(config, Kind.PLAYER));
			}
		}
	}

	/** Every NPC whose model hull contains the cursor. */
	private java.util.List<rt4.Npc> hoveredNpcs() {
		final java.util.List<rt4.Npc> hit = new java.util.ArrayList<>(1);
		final OverlayGraphics graphics = overlayLayer.getGraphics();
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		for (rt4.Npc npc : NpcList.npcs) {
			final int[] hull = npc == null ? null : overlayLayer.hullFor(npc);
			if (hull != null && contains(hull, mouseX, mouseY)) {
				hit.add(npc);
			}
		}
		return hit;
	}

	/** The one NPC under the cursor when it was clicked, if there is one. */
	private Object npcUnderCursor() {
		final java.util.List<rt4.Npc> hit = hoveredNpcs();
		return hit.isEmpty() ? null : hit.get(0);
	}

	/**
	 * Every player whose model hull contains the cursor, the player's own body
	 * excepted - RuneLite does not outline you either.
	 */
	private java.util.List<rt4.Player> hoveredPlayers() {
		final java.util.List<rt4.Player> hit = new java.util.ArrayList<>(1);
		final OverlayGraphics graphics = overlayLayer.getGraphics();
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		for (rt4.Player player : PlayerList.players) {
			if (player == null || player == PlayerList.self) {
				continue;
			}
			final int[] hull = overlayLayer.hullFor(player);
			if (hull != null && contains(hull, mouseX, mouseY)) {
				hit.add(player);
			}
		}
		return hit;
	}

	/** The one player under the cursor when it was clicked, if there is one. */
	private Object playerUnderCursor() {
		final java.util.List<rt4.Player> hit = hoveredPlayers();
		return hit.isEmpty() ? null : hit.get(0);
	}

	/** Point in polygon, over the hull's x,y pairs. */
	private static boolean contains(int[] points, int x, int y) {
		boolean inside = false;
		for (int i = 0, j = points.length - 2; i < points.length; j = i, i += 2) {
			final int xi = points[i];
			final int yi = points[i + 1];
			final int xj = points[j];
			final int yj = points[j + 1];
			if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
				inside = !inside;
			}
		}
		return inside;
	}

	/**
	 * What the cursor is over, from the top entry of the client's own menu -
	 * RuneLite's {@code getMenuEntries()} last entry when its menu is closed.
	 * Reading it here rather than off an event makes it always current; the
	 * client rebuilds the menu every cycle.
	 */
	private static Kind hoveredKind() {
		if (MiniMenu.size <= 0) {
			return null;
		}
		int code = MiniMenu.actions[MiniMenu.size - 1];
		if (code >= 2000) {
			code -= 2000;
		}
		switch (code) {
			case MiniMenu.NPC_ACTION_1:
			case MiniMenu.NPC_ACTION_2:
			case MiniMenu.NPC_ACTION_3:
			case MiniMenu.NPC_ACTION_4:
			case MiniMenu.NPC_ACTION_5:
			case MiniMenu.NPC_EXAMINE:
				return Kind.NPC;
			case MiniMenu.PLAYER_ACTION_1:
			case MiniMenu.PLAYER_FOLLOW_ACTION:
			case MiniMenu.PLAYER_ACTION_TRADE:
			case MiniMenu.PLAYER_REQ_ASSIST_ACTION:
			case MiniMenu.PLAYER_ACTION_5:
				return Kind.PLAYER;
			case MiniMenu.LOC_ACTION_1:
			case MiniMenu.LOC_ACTION_2:
			case MiniMenu.LOC_ACTION_3:
			case MiniMenu.LOC_ACTION_4:
			case MiniMenu.LOC_ACTION_5:
			case MiniMenu.LOC_ACTION_EXAMINE:
				return Kind.OBJECT;
			case MiniMenu.OBJSTACK_ACTION_1:
			case MiniMenu.OBJSTACK_ACTION_2:
				return Kind.ITEM;
			default:
				return null;
		}
	}

	/** Whether a clicked menu action is the NPC attack action. */
	static boolean isNpcAttackAction(MenuAction action) {
		return action == MenuAction.NPC_SECOND_OPTION;
	}

	/** Whether the client's top menu entry is the NPC attack action. */
	static boolean topMenuIsAttack() {
		if (MiniMenu.size <= 0) {
			return false;
		}
		int code = MiniMenu.actions[MiniMenu.size - 1];
		if (code >= 2000) {
			code -= 2000;
		}
		return code == MiniMenu.NPC_ACTION_2;
	}

	/** RuneLite's NPC hover color: the attack color for an attack action. */
	static Color npcHoverColor(InteractHighlightConfig config, boolean attacked) {
		return attacked ? config.npcAttackHoverHighlightColor() : config.npcHoverHighlightColor();
	}

	/** RuneLite's NPC interact color: the attack color for an attack action. */
	static Color npcInteractColor(InteractHighlightConfig config, boolean attacked) {
		return attacked ? config.npcAttackHighlightColor() : config.npcInteractHighlightColor();
	}

	/** The kind a clicked menu entry names, or null for anything else. */
	private static Kind kindOf(MenuAction action) {
		if (action == null) {
			return null;
		}
		switch (action) {
			case NPC_FIRST_OPTION:
			case NPC_SECOND_OPTION:
			case NPC_THIRD_OPTION:
			case NPC_FOURTH_OPTION:
			case NPC_FIFTH_OPTION:
			case EXAMINE_NPC:
				return Kind.NPC;
			case PLAYER_FIRST_OPTION:
			case PLAYER_SECOND_OPTION:
			case PLAYER_THIRD_OPTION:
			case PLAYER_FOURTH_OPTION:
			case PLAYER_FIFTH_OPTION:
				return Kind.PLAYER;
			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
			case EXAMINE_OBJECT:
				return Kind.OBJECT;
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
			case EXAMINE_ITEM_GROUND:
				return Kind.ITEM;
			default:
				return null;
		}
	}

	private static boolean showHover(InteractHighlightConfig config, Kind kind) {
		switch (kind) {
			case NPC:
				return config.npcShowHover();
			case PLAYER:
				return config.playerShowHover();
			case OBJECT:
				return config.objectShowHover();
			default:
				return config.itemShowHover();
		}
	}

	private static boolean showInteract(InteractHighlightConfig config, Kind kind) {
		switch (kind) {
			case NPC:
				return config.npcShowInteract();
			case PLAYER:
				return config.playerShowInteract();
			case OBJECT:
				return config.objectShowInteract();
			default:
				return config.itemShowInteract();
		}
	}

	private static Color hoverColor(InteractHighlightConfig config, Kind kind) {
		switch (kind) {
			case NPC:
				return config.npcHoverHighlightColor();
			case PLAYER:
				return config.playerHoverHighlightColor();
			case OBJECT:
				return config.objectHoverHighlightColor();
			default:
				return config.itemHoverHighlightColor();
		}
	}

	private static Color interactColor(InteractHighlightConfig config, Kind kind) {
		switch (kind) {
			case NPC:
				return config.npcInteractHighlightColor();
			case PLAYER:
				return config.playerInteractHighlightColor();
			case OBJECT:
				return config.objectInteractHighlightColor();
			default:
				return config.itemInteractHighlightColor();
		}
	}
}
