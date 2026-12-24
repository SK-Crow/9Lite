/*
 * 9Lite woodcutting plugin (not RuneLite code).
 *
 * RuneLite's WoodcuttingPlugin, WoodcuttingSession and WoodcuttingOverlay are
 * the behavioural reference: logs are counted from the game's own "You get some
 * logs." chat line, logs per hour are worked out from the session start once
 * three logs have been cut, the session goes inactive after the configured
 * timeout, and the overlay is a small panel in the top left of the game view
 * with a green "Woodcutting" title over the counts.
 *
 * The red "NOT woodcutting" title reads the local player's animation against
 * the hatchet animations in `SkillingAnimations` (from the server's own
 * `SkillingTool`), the bird-nest notice goes through the client's notification
 * box, and the stump respawn timers are calculated from the tree's own server
 * respawn rate and the online player count (with the tree's loc change as the
 * timer start).
 * Not ported, because nothing here can drive them: the redwood markers and
 * Forestry events (OSRS content).
 */
package net.runelite.client.plugins.woodcutting;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameObject;
import net.runelite.api.Tile;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import java.awt.TrayIcon;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.plugins.overlay.RespawnTimers;
import net.runelite.client.plugins.overlay.SkillingAnimations;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Woodcutting",
	description = "Show woodcutting session statistics",
	tags = {"woodcutting", "skilling", "respawn", "timers"},
	configName = "woodcutting",
	// Match RuneLite: off by default (DEFAULTS_DECISION.md).
	enabledByDefault = false
)
public final class WoodcuttingPlugin extends Plugin implements OverlayPainter {
	/** RuneLite's own pattern: "You get some logs.", "You get an oak log.". */
	private static final Pattern WOOD_CUT_PATTERN = Pattern.compile("You get (?:some|an)[\\w ]+(?:logs?|mushrooms)\\.");

	/** RuneLite's own test: the chat line the server sends when a nest drops. */
	private static final String NEST_MESSAGE = "A bird's nest falls out of the tree";
	/** RuneLite's notification text for it. */
	private static final String NEST_NOTIFICATION = "A bird nest has spawned!";

	private static final Color TITLE_COLOR = Color.GREEN;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);

	private static final int MARGIN = 8;
	private static final int PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final EventBus eventBus;

	/** Null until the first log of the session; dropped when the plugin stops. */
	private Session session;

	/** RuneLite's stump respawn timers, from the tree's own loc change. */
	private final RespawnTimers respawns;

	public WoodcuttingPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.eventBus = eventBus;
		this.respawns = new RespawnTimers(WoodcuttingNodes::isStump, WoodcuttingNodes::isTree, "woodcutting");
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		session = null;
		respawns.clear();
	}

	@Subscribe
	private void onGameObjectSpawned(GameObjectSpawned event) {
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null || tile.getSceneLocation() == null) {
			return;
		}
		final WorldPoint world = tile.getWorldLocation();
		if (world == null) {
			return;
		}
		respawns.spawned(world.getPlane(), world.getX(), world.getY(), object.getId());
	}

	@Subscribe
	private void onGameObjectDespawned(GameObjectDespawned event) {
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null) {
			return;
		}
		final WorldPoint world = tile.getWorldLocation();
		if (world == null) {
			return;
		}
		respawns.despawned(world.getPlane(), world.getX(), world.getY(), object.getId());
	}

	@Subscribe
	private void onChatMessage(ChatMessage event) {
		final String message = event.getMessage();
		if (message == null) {
			return;
		}
		// RuneLite looks for the nest line in every chat message, not only the
		// game's own: the server sends it as a game message, but the check is
		// the same one here, so a player typing it gets the notice too.
		if (message.contains(NEST_MESSAGE)) {
			// RuneLite notifies of the drop itself, not of a clue tier: OSRS
			// clue nests do not exist in 2009scape.
			if (configManager.getConfig(WoodcuttingConfig.class).showNestNotification()) {
				eventBus.post(new NotificationFired(Notification.ON, NEST_NOTIFICATION,
					TrayIcon.MessageType.INFO));
			}
			return;
		}
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.SPAM && type != ChatMessageType.GAMEMESSAGE
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		if (!WOOD_CUT_PATTERN.matcher(message).matches()) {
			return;
		}
		if (session == null) {
			session = new Session();
		}
		session.onLog();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		if (session == null || !session.active) {
			return;
		}
		final long timeout = configManager.getConfig(WoodcuttingConfig.class).statTimeout() * 60_000L;
		if (System.currentTimeMillis() - session.lastChopping >= timeout) {
			session.active = false;
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		if (configManager.getConfig(WoodcuttingConfig.class).showRespawnTimers()) {
			respawns.paint(graphics, PlayerList.self.movementQueueX[0], PlayerList.self.movementQueueY[0], TEXT_COLOR);
		}
		if (session == null || !session.active) {
			return;
		}
		final WoodcuttingConfig config = configManager.getConfig(WoodcuttingConfig.class);
		if (!config.showWoodcuttingStats()) {
			return;
		}

		// RuneLite's WoodcuttingOverlay: the title turns red with "NOT
		// woodcutting" while the local player is not in a chopping animation.
		final boolean chopping = SkillingAnimations.isWoodcutting(PlayerList.self.seqId);
		final String title = chopping ? "Woodcutting" : "NOT woodcutting";
		final Color titleColour = chopping ? TITLE_COLOR : Color.RED;

		final List<String[]> lines = new ArrayList<>();
		lines.add(new String[]{"Logs cut:", Integer.toString(session.logsCut)});
		if (session.logsPerHr > 0) {
			lines.add(new String[]{"Logs/hr:", Integer.toString(session.logsPerHr)});
		}

		// RuneLite's OverlayPanel, at its TOP_LEFT position: a dark box in the
		// corner of the game view, a green title, and a label/value line each.
		final int lineHeight = graphics.textHeight() + 2;
		int width = graphics.textWidth(title);
		for (String[] line : lines) {
			width = Math.max(width, graphics.textWidth(line[0]) + graphics.textWidth(line[1]) + 12);
		}
		width += PADDING * 2;
		final int height = PADDING * 2 + lineHeight * (1 + lines.size());
		final int x = Camera.viewportX + MARGIN;
		final int y = Camera.viewportY + MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// lineBottom, not y + PADDING: the game font's y is the bottom of the line,
		// so the box's top padding has to be turned into a line bottom or the text
		// rides a line high and spills out over the top of the panel.
		final int titleY = graphics.lineBottom(y + PADDING);
		graphics.drawStringCentred(title, x + width / 2, titleY, titleColour);
		int lineY = titleY + lineHeight;
		for (String[] line : lines) {
			graphics.drawStringLeft(line[0], x + PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(line[1], x + width - PADDING - graphics.textWidth(line[1]), lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	/** RuneLite's WoodcuttingSession: counts, rate and the last log's time. */
	private static final class Session {
		private final long start = System.currentTimeMillis();
		private long lastChopping = start;
		private int logsCut;
		private int logsPerHr;
		private boolean active = true;

		private void onLog() {
			lastChopping = System.currentTimeMillis();
			active = true;
			logsCut++;
			final long elapsed = lastChopping - start;
			// RuneLite waits for three logs before trusting the rate.
			if (logsCut >= 3 && elapsed > 0) {
				logsPerHr = (int) ((double) logsCut * 3_600_000.0 / elapsed);
			}
		}
	}
}
