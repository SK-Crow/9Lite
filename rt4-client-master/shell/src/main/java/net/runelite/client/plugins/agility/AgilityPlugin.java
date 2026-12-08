/*
 * 9Lite agility plugin (not RuneLite code).
 *
 * RuneLite's AgilityPlugin tells the course from the obstacle the player uses and
 * counts a lap when the last obstacle of that course is used, then shows laps,
 * laps per hour and the course in an overlay panel. This is the same count on the
 * same signal: a scenery click arrives as MenuOptionClicked with the object's id
 * as its identifier, AgilityCourse maps the id to a course, and the course's last
 * obstacle ends a lap.
 *
 * The client has no course progress of its own - 2009scape keeps "obstacles
 * passed" on the server - so, as in RuneLite, the count is the obstacle uses the
 * client saw, and a lap is the last obstacle rather than a check that the other
 * six were used. Switching course starts a new session, an obstacle use refreshes
 * the panel, and it disappears after the configured idle minutes.
 *
 * Not ported: RuneLite's session timer and its "laps until level" line (needs the
 * agility level and XP table maths it does not do here), the clickboxes and the
 * marks of grace.
 */
package net.runelite.client.plugins.agility;

import java.awt.Color;
import java.util.Locale;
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
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;

@PluginDescriptor(
	name = "Agility",
	description = "Show the lap count for the agility course",
	tags = {"skilling", "overlay", "laps"},
	configName = AgilityConfig.GROUP
)
public final class AgilityPlugin extends Plugin implements OverlayPainter
{
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private AgilityCourse course;
	private int laps;
	private long sessionStart;
	private long lastLapStart;
	private long lastObstacle;
	private long lastLapMillis = -1L;

	public AgilityPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp()
	{
		reset();
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
		reset();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null || !isObjectAction(entry.getType()))
		{
			return;
		}
		final int objectId = entry.getIdentifier();
		final AgilityCourse clicked = AgilityCourse.forObstacle(objectId);
		if (clicked == null)
		{
			return;
		}
		final long now = System.currentTimeMillis();
		if (course != clicked)
		{
			// A different course: the session starts over, as it does in RuneLite.
			course = clicked;
			laps = 0;
			lastLapMillis = -1L;
			sessionStart = now;
			lastLapStart = now;
		}
		lastObstacle = now;
		if (clicked.isLastObstacle(objectId))
		{
			laps++;
			lastLapMillis = now - lastLapStart;
			lastLapStart = now;
			System.out.println("Agility: lap " + laps + " of " + clicked.getName()
				+ " in " + String.format(Locale.ROOT, "%.1fs", lastLapMillis / 1000d));
		}
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (course == null)
		{
			return;
		}
		final AgilityConfig config = configManager.getConfig(AgilityConfig.class);
		if (!config.showLapCount())
		{
			return;
		}
		final long now = System.currentTimeMillis();
		final int timeoutMinutes = config.lapTimeout();
		if (timeoutMinutes > 0 && now - lastObstacle > timeoutMinutes * 60_000L)
		{
			return;
		}

		final String lapsLine = "Laps: " + laps;
		final String rate = config.lapsPerHour() ? rate(now) : "";
		final String lastLap = lastLapMillis < 0 ? "" : String.format(Locale.ROOT, "Last lap: %.1fs", lastLapMillis / 1000d);
		final int lineHeight = graphics.textHeight() + 2;

		int width = graphics.textWidth(course.getName());
		width = Math.max(width, graphics.textWidth(lapsLine) + graphics.textWidth(rate) + 12);
		width = Math.max(width, graphics.textWidth(lastLap));
		width += PANEL_PADDING * 2;

		final int lines = lastLap.isEmpty() ? 2 : 3;
		final int height = PANEL_PADDING * 2 + lineHeight * lines;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font's y is the bottom of the line, so the box's top padding is
		// turned into a line bottom; the text sits inside the box instead of above it.
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(course.getName(), x + PANEL_PADDING, lineY, TITLE_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(lapsLine, x + PANEL_PADDING, lineY, TEXT_COLOR);
		if (!rate.isEmpty())
		{
			graphics.drawStringLeft(rate, x + width - PANEL_PADDING - graphics.textWidth(rate), lineY, VALUE_COLOR);
		}
		if (!lastLap.isEmpty())
		{
			lineY += lineHeight;
			graphics.drawStringLeft(lastLap, x + PANEL_PADDING, lineY, TEXT_COLOR);
		}
	}

	/** Laps an hour at the rate since the session started; empty under a minute. */
	private String rate(long now)
	{
		final long elapsed = now - sessionStart;
		if (laps == 0 || elapsed < 60_000L)
		{
			return "";
		}
		return Math.round(laps * 3_600_000d / elapsed) + "/hr";
	}

	private void reset()
	{
		course = null;
		laps = 0;
		lastLapMillis = -1L;
		sessionStart = 0L;
		lastLapStart = 0L;
		lastObstacle = 0L;
	}

	/** The five scenery options; anything else (NPCs, items, widgets) is not an obstacle. */
	private static boolean isObjectAction(MenuAction action)
	{
		return action == MenuAction.GAME_OBJECT_FIRST_OPTION
			|| action == MenuAction.GAME_OBJECT_SECOND_OPTION
			|| action == MenuAction.GAME_OBJECT_THIRD_OPTION
			|| action == MenuAction.GAME_OBJECT_FOURTH_OPTION
			|| action == MenuAction.GAME_OBJECT_FIFTH_OPTION;
	}
}
