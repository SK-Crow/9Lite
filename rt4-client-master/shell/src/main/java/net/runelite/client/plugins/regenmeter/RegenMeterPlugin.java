/*
 * 9Lite regeneration meter plugin (not RuneLite code).
 *
 * RuneLite's RegenMeterPlugin and RegenMeterOverlay are the behavioural
 * reference. RuneLite draws a ring around the hitpoints orb that fills over the
 * 100 game ticks between hitpoints regenerating; the 2009 client has no orb, so
 * the same countdown is a small bar in the overlay column, drawn next to the
 * status bars panel: "HP regen" with the seconds left and a bar that fills the
 * way the ring would.
 *
 * The count is RuneLite's: a free-running 100-tick cycle that does not restart
 * when damage is taken, reset when the game state leaves the world, and nothing
 * drawn at full hitpoints unless the player asks for it. RuneLite halves the
 * cycle while Rapid Heal is active; prayer state is not readable in this client
 * (the prayer list is, but not which prayer is on), so every regen is counted at
 * the full 100 ticks - the bar runs slow while Rapid Heal is up.
 *
 * Not ported: the special attack ring (no special energy value here) and
 * RuneLite's inverted bar for a hitpoints boost above the base level. The
 * notification before the next point is ported: it posts RuneLite's message
 * through the shell's notification event.
 */
package net.runelite.client.plugins.regenmeter;

import java.awt.Color;
import java.awt.TrayIcon;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;

@PluginDescriptor(
	name = "Regeneration Meter",
	description = "Track and show the hitpoints regeneration timer",
	tags = {"combat", "health", "hitpoints", "overlay"},
	configName = RegenMeterConfig.GROUP
)
public final class RegenMeterPlugin extends Plugin implements OverlayPainter
{
	/** RuneLite's cycle: one hitpoint every 100 game ticks. */
	private static final int NORMAL_HP_REGEN_TICKS = 100;

	/** This server's game tick. */
	private static final int GAME_TICK_MILLIS = 600;

	private static final int HITPOINTS = 3;

	/** RuneLite's hitpoints ring colour (0x9B0703), brightened as it does. */
	private static final Color HITPOINTS_COLOR = brighter(0x9B0703);

	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color BAR_BACKGROUND = new Color(0, 0, 0, 140);
	private static final Color TEXT_COLOR = Color.WHITE;

	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int PANEL_WIDTH = 110;
	private static final int BAR_HEIGHT = 3;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final EventBus eventBus;

	/** Ticks into the current 100-tick cycle. */
	private int ticksSinceHPRegen;

	public RegenMeterPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp()
	{
		ticksSinceHPRegen = 0;
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		// Leaving the world restarts the count, as it does in RuneLite.
		ticksSinceHPRegen = 0;
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		ticksSinceHPRegen = (ticksSinceHPRegen + 1) % NORMAL_HP_REGEN_TICKS;

		final RegenMeterConfig config = configManager.getConfig(RegenMeterConfig.class);
		final int notifySeconds = config.getNotifyBeforeHpRegenSeconds();
		if (notifySeconds <= 0 || PlayerList.self == null) {
			return;
		}
		final int current = PlayerSkillXpTable.boostedLevels[HITPOINTS];
		final int base = PlayerSkillXpTable.baseLevels[HITPOINTS];
		if (base > 0 && current < base
			&& shouldNotifyHpRegenThisTick(notifySeconds, ticksSinceHPRegen, NORMAL_HP_REGEN_TICKS)) {
			eventBus.post(new NotificationFired(Notification.ON,
				"Your next hitpoint will regenerate soon!", TrayIcon.MessageType.INFO));
		}
	}

	/** RuneLite's rule: notify on the tick that is the chosen time before regen. */
	static boolean shouldNotifyHpRegenThisTick(int seconds, int ticksSinceHPRegen, int ticksPerHPRegen)
	{
		if (seconds <= 0 || ticksPerHPRegen <= 0) {
			return false;
		}
		final int ticksBeforeHPRegen = ticksPerHPRegen - ticksSinceHPRegen;
		final int notifyTick = (int) Math.ceil(seconds * 1000d / GAME_TICK_MILLIS);
		return ticksBeforeHPRegen == notifyTick;
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		final RegenMeterConfig config = configManager.getConfig(RegenMeterConfig.class);
		if (!config.showHitpoints())
		{
			return;
		}
		final int current = PlayerSkillXpTable.boostedLevels[HITPOINTS];
		final int base = PlayerSkillXpTable.baseLevels[HITPOINTS];
		// Nothing regenerates at full hitpoints, so RuneLite hides the ring then.
		if (base <= 0 || (current >= base && !config.showWhenNoChange()))
		{
			return;
		}

		final int remainingTicks = NORMAL_HP_REGEN_TICKS - ticksSinceHPRegen;
		final int remainingSeconds = (remainingTicks * GAME_TICK_MILLIS + 999) / 1000;

		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight + BAR_HEIGHT;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, PANEL_WIDTH, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, PANEL_WIDTH, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font's y is the bottom of the line, so the box's top padding is
		// turned into a line bottom; the text sits inside the box instead of above it.
		final int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft("HP regen", x + PANEL_PADDING, lineY, TEXT_COLOR);
		final String value = remainingSeconds + "s";
		graphics.drawStringLeft(value, x + PANEL_WIDTH - PANEL_PADDING - graphics.textWidth(value),
			lineY, HITPOINTS_COLOR);

		final int barX = x + PANEL_PADDING;
		final int barY = y + height - PANEL_PADDING - BAR_HEIGHT;
		final int barWidth = PANEL_WIDTH - PANEL_PADDING * 2;
		graphics.fillRect(barX, barY, barWidth, BAR_HEIGHT, BAR_BACKGROUND);
		final int filled = barWidth * ticksSinceHPRegen / NORMAL_HP_REGEN_TICKS;
		if (filled > 0)
		{
			graphics.fillRect(barX, barY, filled, BAR_HEIGHT, HITPOINTS_COLOR);
		}
	}

	/** RuneLite's brighter(): full saturation and brightness, same hue. */
	private static Color brighter(int color)
	{
		final float[] hsv = new float[3];
		Color.RGBtoHSB(color >>> 16, (color >> 8) & 0xFF, color & 0xFF, hsv);
		return Color.getHSBColor(hsv[0], 1.f, 1.f);
	}
}
