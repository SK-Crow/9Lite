/*
 * 9Lite Fight Caves plugin (not RuneLite code).
 *
 * Follows the active Fight Caves wave automatically. 2009scape announces every
 * wave with "Current wave: N." and owns the 63-wave rotation in
 * TzhaarFightCavesPlugin.spawnWave; FightCavesData replays that same formula.
 * The panel and overlay show the current wave, the wave NPCs still alive and
 * the next wave, so the rotation follows the run without a manual wave picker.
 */
package net.runelite.client.plugins.fightcaves;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.Text;
import rt4.Camera;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Fight Caves",
	description = "Follow the current Fight Caves wave rotation and show the current and next wave",
	tags = {"fight", "caves", "wave", "rotation", "jad", "tzhaar", "minigame"},
	configName = FightCavesConfig.GROUP
)
public final class FightCavesPlugin extends Plugin implements OverlayPainter {
	private static final Pattern WAVE = Pattern.compile("Current wave:\\s*(\\d+)\\.");
	private static final Pattern START = Pattern.compile("You're on your own now, JalYt\\.|Prepare to fight for your life!");
	private static final Pattern JAD = Pattern.compile("Look out, here comes TzTok-Jad!");
	private static final Pattern FINISHED = Pattern.compile(
		"You were victorious!|Well done in the cave, here, take TokKul as reward\\."
			+ "|Well I suppose you tried|You both impatient and also failure|Better luck next time\\.");

	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final FightCavesPanel panel = new FightCavesPanel(this);

	private boolean active;
	/** 1-based displayed wave number, or 0 before the first wave message. */
	private int currentWave;
	private Map<String, Integer> remaining = new LinkedHashMap<>();
	private String remainingSignature = "";
	private boolean changed;

	public FightCavesPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		reset();
		overlayLayer.addPainter(this);
		panel.refresh();
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		reset();
		panel.refresh();
	}

	public FightCavesPanel getPanel() {
		return panel;
	}

	private void reset() {
		active = false;
		currentWave = 0;
		remaining = new LinkedHashMap<>();
		remainingSignature = "";
		changed = true;
	}

	public boolean isActive() {
		return active;
	}

	public int getCurrentWave() {
		return currentWave;
	}

	public Map<String, Integer> getRemaining() {
		return new LinkedHashMap<>(remaining);
	}

	public String getCurrentSummary() {
		return currentWave < 1 ? "Starting" : FightCavesData.summary(currentWave);
	}

	public String getNextSummary() {
		if (currentWave < 1) {
			return FightCavesData.summary(1);
		}
		if (currentWave >= FightCavesData.TOTAL_WAVES) {
			return "Victory";
		}
		return FightCavesData.summary(currentWave + 1);
	}

	public String getRemainingSummary() {
		if (currentWave < 1) {
			return "Spawning";
		}
		return FightCavesData.remainingSummary(remaining);
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.DIALOG
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = Text.removeTags(event.getMessage()).trim();
		if (applyMessage(message)) {
			panel.refresh();
		}
	}

	/** Applies one server message; true when the tracked state changed. */
	boolean applyMessage(String message) {
		if (START.matcher(message).find()) {
			active = true;
			currentWave = 0;
			remaining.clear();
			remainingSignature = "";
			return true;
		}
		final Matcher wave = WAVE.matcher(message);
		if (wave.find()) {
			try {
				final int number = Integer.parseInt(wave.group(1));
				if (number >= 1 && number <= FightCavesData.TOTAL_WAVES) {
					active = true;
					currentWave = number;
					return true;
				}
			} catch (NumberFormatException ignored) {
				return false;
			}
		}
		if (JAD.matcher(message).find()) {
			if (currentWave != FightCavesData.TOTAL_WAVES) {
				active = true;
				currentWave = FightCavesData.TOTAL_WAVES;
				return true;
			}
			return false;
		}
		if (FINISHED.matcher(message).find()) {
			if (!active) {
				return false;
			}
			reset();
			return true;
		}
		return false;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (!active || PlayerList.self == null) {
			return;
		}
		final Map<String, Integer> counts = FightCavesData.remainingCounts();
		final String signature = counts.toString();
		if (!signature.equals(remainingSignature)) {
			remaining = counts;
			remainingSignature = signature;
			changed = true;
		}
		if (changed) {
			changed = false;
			panel.refresh();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST) {
			reset();
			panel.refresh();
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (!active || PlayerList.self == null || configManager == null) {
			return;
		}
		final FightCavesConfig config = configManager.getConfig(FightCavesConfig.class);
		if (!config.showOverlay()) {
			return;
		}
		final String title = currentWave < 1 ? "Fight Caves"
			: "Fight Caves - Wave " + currentWave + " / " + FightCavesData.TOTAL_WAVES;
		final String now = "Now: " + getCurrentSummary();
		final String next = "Next: " + getNextSummary();
		final boolean showNext = config.showNextWave();
		int width = Math.max(graphics.textWidth(title), graphics.textWidth(now));
		width = Math.max(width, showNext ? graphics.textWidth(next) : 0) + PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int lines = showNext ? 3 : 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(title, x + PANEL_PADDING, lineY, TITLE_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(now, x + PANEL_PADDING, lineY, TEXT_COLOR);
		if (showNext) {
			lineY += lineHeight;
			graphics.drawStringLeft(next, x + PANEL_PADDING, lineY, VALUE_COLOR);
		}
	}

	/** Synthetic check for --fight-caves-test, covering the automatic wave follow. */
	public static String fightCavesTestSummary() {
		final FightCavesPlugin plugin = new FightCavesPlugin(null, null);
		final boolean started = plugin.applyMessage("You're on your own now, JalYt.");
		plugin.applyMessage("Current wave: 4.");
		final int wave4 = plugin.getCurrentWave();
		final String w4 = plugin.getCurrentSummary();
		final String next = plugin.getNextSummary();
		plugin.applyMessage("Current wave: 63.");
		final int wave63 = plugin.getCurrentWave();
		final String w63 = plugin.getCurrentSummary();
		final boolean lord = plugin.applyMessage("Current wave: 34.");
		final boolean jad = plugin.applyMessage("Look out, here comes TzTok-Jad!");
		final boolean finished = plugin.applyMessage("You were victorious!");
		return "started=" + started
			+ " total=" + FightCavesData.TOTAL_WAVES
			+ " wave1=" + FightCavesData.summary(1)
			+ " wave62=" + FightCavesData.summary(62)
			+ " wave4=" + wave4 + " [" + w4 + "] next=" + next
			+ " wave63=" + wave63 + " [" + w63 + "]"
			+ " wave34=" + lord + " jad=" + jad
			+ " finished=" + finished + " active=" + plugin.isActive();
	}
}
