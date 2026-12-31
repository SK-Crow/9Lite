/*
 * 9Lite mining plugin (not RuneLite code).
 *
 * RuneLite's MiningPlugin, MiningSession and MiningOverlay are the behavioural
 * reference: a panel at TOP_LEFT of the game view with a green "Mining" title,
 * "Total mined" and, once there are more than two, "Mined/hr"; the session is
 * dropped after the configured timeout with no ore.
 *
 * Two deliberate differences, both recorded in docs/PROGRESS.md:
 *
 * - RuneLite counts actions through the XP tracker (xp gained divided by xp per
 *   ore). This counts the game's own mine messages instead, so the overlay
 *   works with the XP tracker switched off, and it does not depend on a skill
 *   experience table for ores. 2009scape sends no mine message for rune or pure
 *   essence (MiningListener only sends one when `!isEssence`), so those count
 *   from backpack increases of items 1436 and 7936 while the mining animation
 *   is active.
 * The red "NOT mining" title is here: `SkillingAnimations` holds every
 * pickaxe's animation id from the server's own `SkillingTool`, and the title is
 * red while the local player is not in one.
 *
 * The rock respawn timers (RuneLite's MiningRocksOverlay) are here too.
 * RuneLite reads the respawn from the server's overlay timer script, and
 * 2009scape has no such packet. 2009scape's own respawn duration is calculated
 * per rock id from MiningNode's min/max ticks and the online player count, so
 * the timer counts down from the calculated time as soon as the rock depletes.
 */
package net.runelite.client.plugins.mining;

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
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.plugins.overlay.RespawnTimers;
import net.runelite.client.plugins.overlay.SkillingAnimations;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.Inv;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Mining",
	description = "Show mining session statistics",
	tags = {"mining", "skilling", "respawn", "timers"},
	configName = "mining",
	// Match RuneLite: off by default (DEFAULTS_DECISION.md).
	enabledByDefault = false
)
public final class MiningPlugin extends Plugin implements OverlayPainter {
	/** The ore line: "You manage to mine some iron ore." */
	private static final Pattern MINE_PATTERN = Pattern.compile("You manage to mine some .+\\.");

	/** Gems and other finds: "You just mined a sapphire!", "You just found a gem!". */
	private static final Pattern FIND_PATTERN = Pattern.compile("You just (?:mined|found) .+!");

	/** RuneLite's {@code InventoryID.INVENTORY}: the player's own backpack. */
	private static final int INVENTORY_ID = 93;
	private static final int RUNE_ESSENCE = 1436;
	private static final int PURE_ESSENCE = 7936;

	private static final Color TITLE_COLOR = Color.GREEN;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);

	private static final int MARGIN = 8;
	private static final int PADDING = 5;


	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Null when nothing has been mined since the timeout; that is what hides the panel. */
	private Session session;

	/** RuneLite's rock respawn timers, from the rock's own loc change. */
	private final RespawnTimers respawns;

	/** Essence in the backpack on the last tick, or -1 until the first read. */
	private int lastEssence = -1;
	private boolean lastTickMining;

	public MiningPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.respawns = new RespawnTimers(MiningNodes::isEmptyRock, MiningNodes::isRock, "mining");
	}

	@Override
	public void startUp() {
		lastEssence = -1;
		lastTickMining = false;
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		session = null;
		lastEssence = -1;
		lastTickMining = false;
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
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.SPAM && type != ChatMessageType.GAMEMESSAGE
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = event.getMessage();
		if (message == null) {
			return;
		}
		if (!MINE_PATTERN.matcher(message).matches() && !FIND_PATTERN.matcher(message).matches()) {
			return;
		}
		if (session == null) {
			session = new Session();
		}
		session.onMined(1);
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		countEssence();
		if (session == null) {
			return;
		}
		final long timeout = configManager.getConfig(MiningConfig.class).statTimeout() * 60_000L;
		if (System.currentTimeMillis() - session.lastMined >= timeout) {
			session = null;
		}
	}

	/**
	 * Counts rune and pure essence. 2009scape sends no chat line when an essence
	 * rock gives its item, so read the backpack instead. Only an increase on a
	 * tick while the pickaxe animation is active (or was active on the tick
	 * before, for an item update that arrives as the swing ends) is counted,
	 * so banking or withdrawing essence does not add to the session.
	 */
	private void countEssence() {
		final int essence = essenceInBackpack();
		final int previous = lastEssence;
		lastEssence = essence;
		final boolean mining = PlayerList.self != null
			&& SkillingAnimations.isMining(PlayerList.self.seqId);
		final boolean wasMining = lastTickMining;
		lastTickMining = mining;
		if (previous < 0 || essence <= previous || !(mining || wasMining)) {
			return;
		}
		if (session == null) {
			session = new Session();
		}
		session.onMined(essence - previous);
	}

	private static int essenceInBackpack() {
		return Inv.getSlotTotal(INVENTORY_ID, RUNE_ESSENCE)
			+ Inv.getSlotTotal(INVENTORY_ID, PURE_ESSENCE);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		respawns.paint(graphics, PlayerList.self.movementQueueX[0], PlayerList.self.movementQueueY[0], TEXT_COLOR);
		if (session == null) {
			return;
		}
		final MiningConfig config = configManager.getConfig(MiningConfig.class);
		if (!config.showMiningStats()) {
			return;
		}

		// RuneLite's MiningOverlay: the title turns red with "NOT mining" while
		// the local player is not in a mining animation.
		final boolean mining = SkillingAnimations.isMining(PlayerList.self.seqId);
		final String title = mining ? "Mining" : "NOT mining";
		final Color titleColour = mining ? TITLE_COLOR : Color.RED;

		final List<String[]> lines = new ArrayList<>();
		lines.add(new String[]{"Total mined:", Integer.toString(session.mined)});
		// RuneLite waits for three before showing the rate.
		if (session.mined > 2 && session.minedPerHr > 0) {
			lines.add(new String[]{"Mined/hr:", Integer.toString(session.minedPerHr)});
		}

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

	/** RuneLite's MiningSession plus the counts its overlay reads elsewhere. */
	private static final class Session {
		private final long start = System.currentTimeMillis();
		private long lastMined = start;
		private int mined;
		private int minedPerHr;

		private void onMined(int amount) {
			lastMined = System.currentTimeMillis();
			mined += amount;
			final long elapsed = lastMined - start;
			if (mined > 2 && elapsed > 0) {
				minedPerHr = (int) ((double) mined * 3_600_000.0 / elapsed);
			}
		}
	}
}
