/*
 * 9Lite Slayer plugin (not RuneLite code).
 *
 * RuneLite's Slayer plugin tracks the task from the server's varp and reads
 * completion chat lines for points and streak. This does the same against
 * 2009scape's varp 2502 (task in bits 0-6, remaining in bits 7-14 after the
 * server's `taskFlags >> 4`) and draws the task, the remaining count and a
 * highlight on the assigned task NPCs. Points, streak and total tasks are not
 * in a varp; they are filled in from 2009scape's completion messages.
 */
package net.runelite.client.plugins.slayer;

import java.awt.Color;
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
import rt4.Camera;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Slayer",
	description = "Show your current Slayer task and highlight the task NPCs",
	tags = {"slayer", "task", "tracker", "monsters", "skilling"},
	configName = SlayerConfig.GROUP
)
public final class SlayerPlugin extends Plugin implements OverlayPainter {
	private static final Pattern COMPLETED = Pattern.compile(
		"You've completed (\\d+) tasks? in a row and received (\\d+) points, with a total of (\\d+)");
	private static final Pattern TOTAL = Pattern.compile(
		"You have completed (\\d+) tasks? in total");

	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final SlayerPanel panel;

	private Integer points;
	private Integer streak;
	private Integer completed;
	private int lastNameVarp = -1;

	public SlayerPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = new SlayerPanel(configManager, this);
	}

	@Override
	public void startUp() {
		points = null;
		streak = null;
		completed = null;
		lastNameVarp = -1;
		overlayLayer.addPainter(this);
		panel.refresh();
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		points = null;
		streak = null;
		completed = null;
		lastNameVarp = -1;
		panel.refresh();
	}

	public SlayerPanel getPanel() {
		return panel;
	}

	public Integer getPoints() {
		return points;
	}

	public Integer getStreak() {
		return streak;
	}

	public Integer getCompleted() {
		return completed;
	}

	public String getPointsText() {
		return points == null ? "\u2014" : String.valueOf(points);
	}

	public String getStreakText() {
		return streak == null ? "\u2014" : String.valueOf(streak);
	}

	public String getCompletedText() {
		return completed == null ? "\u2014" : String.valueOf(completed);
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final int varp = SlayerData.activeVarp();
		if (varp != lastNameVarp) {
			lastNameVarp = varp;
			panel.refresh();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.LOGGING_IN) {
			points = null;
			streak = null;
			completed = null;
			lastNameVarp = -1;
			panel.refresh();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = event.getMessage();
		if (message == null) {
			return;
		}
		final Matcher completedMatch = COMPLETED.matcher(message);
		if (completedMatch.find()) {
			streak = parseInt(completedMatch.group(1), streak);
			points = parseInt(completedMatch.group(3), points);
			panel.refresh();
			return;
		}
		final Matcher totalMatch = TOTAL.matcher(message);
		if (totalMatch.find()) {
			completed = parseInt(totalMatch.group(1), completed);
			panel.refresh();
		}
	}

	private static Integer parseInt(String text, Integer fallback) {
		try {
			return Integer.valueOf(text);
		} catch (NumberFormatException ex) {
			return fallback;
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final int varp = SlayerData.activeVarp();
		final int remaining = SlayerData.decodeRemaining(varp);
		if (remaining <= 0) {
			return;
		}
		final SlayerData.Task task = SlayerData.forOrdinal(SlayerData.decodeOrdinal(varp));
		if (task == null) {
			return;
		}
		final SlayerConfig config = configManager.getConfig(SlayerConfig.class);
		if (config.highlightTaskNpcs()) {
			final Color color = config.highlightColor();
			final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 40);
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final rt4.Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null || !task.matches(npc.type.id)) {
					continue;
				}
				graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, 2, fill);
			}
		}
		if (!config.showOverlay()) {
			return;
		}
		final String title = "Slayer: " + task.name;
		final String left = "Remaining: " + remaining;
		final String pointsLine = points == null ? ""
			: "Points: " + points + (streak == null ? "" : "  Streak: " + streak);
		final int lineHeight = graphics.textHeight() + 2;
		int width = Math.max(graphics.textWidth(title), graphics.textWidth(left));
		width = Math.max(width, graphics.textWidth(pointsLine));
		width += PANEL_PADDING * 2;
		final int lines = pointsLine.isEmpty() ? 2 : 3;
		final int height = PANEL_PADDING * 2 + lineHeight * lines;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(title, x + PANEL_PADDING, lineY, TITLE_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(left, x + PANEL_PADDING, lineY, TEXT_COLOR);
		if (!pointsLine.isEmpty()) {
			lineY += lineHeight;
			graphics.drawStringLeft(pointsLine, x + PANEL_PADDING, lineY, VALUE_COLOR);
		}
	}
}
