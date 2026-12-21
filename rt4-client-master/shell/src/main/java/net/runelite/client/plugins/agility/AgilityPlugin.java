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
 * The next obstacle highlight: after a course obstacle is clicked, every object
 * in the scene with the id of the next obstacle in that course's order gets a
 * tile marker. After the last obstacle the first one of the next lap is marked.
 * Only course obstacles are marked - shortcuts and the odd obstacles that are
 * not part of a course are never in AgilityCourse. The scene objects are kept
 * from the client's own GameObjectSpawned and GameObjectDespawned events.
 *
 * Not ported: RuneLite's session timer and its "laps until level" line (needs the
 * agility level and XP table maths it does not do here), the clickboxes and the
 * marks of grace.
 */
package net.runelite.client.plugins.agility;

import java.awt.Color;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.api.GameObject;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Tile;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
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
import rt4.Player;
import rt4.PlayerList;
import rt4.SceneGraph;

@PluginDescriptor(
	name = "Agility",
	description = "Show the lap count and the next obstacle of the agility course",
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
	/** Tiles from the player within which the next obstacle is marked. */
	private static final int HIGHLIGHT_RANGE = 32;
	/** Alpha of the tile marker fill under the next obstacle. */
	private static final int FILL_ALPHA = 50;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Course obstacles that are in the scene now, by world tile. */
	private final Map<Long, Set<Integer>> obstacles = new HashMap<>();
	/** The object ids of the next obstacle to mark; empty when none. */
	private int[] nextObstacle = new int[0];

	private AgilityCourse course;
	private int laps;
	private long sessionStart;
	private long lastLapStart;
	private long lastObstacle;
	private long lastLapMillis = -1L;
	private String rateText = "";
	private long rateAt;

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
			rateAt = 0L;
			rateText = "";
		}
		lastObstacle = now;
		nextObstacle = clicked.nextObstacleIds(objectId);
		if (clicked.isLastObstacle(objectId))
		{
			laps++;
			lastLapMillis = now - lastLapStart;
			lastLapStart = now;
			System.out.println("Agility: lap " + laps + " of " + clicked.getName()
				+ " in " + String.format(Locale.ROOT, "%.1fs", lastLapMillis / 1000d));
		}
	}

	/**
	 * Remembers every course obstacle loc the client reports, so the next
	 * obstacle can be marked where it is in the scene. Other locs (shortcuts,
	 * scenery that is not part of a course) are ignored.
	 */
	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null || AgilityCourse.forObstacle(object.getId()) == null)
		{
			return;
		}
		final WorldPoint world = tile.getWorldLocation();
		if (world == null)
		{
			return;
		}
		obstacles.computeIfAbsent(tileKey(world.getPlane(), world.getX(), world.getY()),
			k -> new HashSet<>()).add(object.getId());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null)
		{
			return;
		}
		final WorldPoint world = tile.getWorldLocation();
		if (world == null)
		{
			return;
		}
		final long key = tileKey(world.getPlane(), world.getX(), world.getY());
		final Set<Integer> ids = obstacles.get(key);
		if (ids != null)
		{
			ids.remove(object.getId());
			if (ids.isEmpty())
			{
				obstacles.remove(key);
			}
		}
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		final AgilityConfig config = configManager.getConfig(AgilityConfig.class);
		final long now = System.currentTimeMillis();
		final int timeoutMinutes = config.lapTimeout();
		final boolean active = course != null
			&& (timeoutMinutes <= 0 || now - lastObstacle <= timeoutMinutes * 60_000L);
		if (active && config.highlightNextObstacle())
		{
			paintNextObstacle(graphics, config.overlayColor());
		}
		if (!active || !config.showLapCount())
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

	/**
	 * Marks the tile of every scene object whose id is the next obstacle's, on
	 * the player's plane and near the player. Entries that left the loaded scene
	 * are dropped: the client announces a loc again when the player comes back.
	 */
	private void paintNextObstacle(OverlayGraphics graphics, Color color)
	{
		if (PlayerList.self == null || nextObstacle.length == 0)
		{
			return;
		}
		final Set<Integer> wanted = new HashSet<>();
		for (int id : nextObstacle)
		{
			wanted.add(id);
		}
		final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), FILL_ALPHA);
		final int plane = Player.plane;
		final int playerX = PlayerList.self.xFine >> 7;
		final int playerY = PlayerList.self.yFine >> 7;
		for (Iterator<Map.Entry<Long, Set<Integer>>> it = obstacles.entrySet().iterator(); it.hasNext(); )
		{
			final Map.Entry<Long, Set<Integer>> entry = it.next();
			final long key = entry.getKey();
			final int sceneX = (int) (key >> 20 & 0xFFFFF) - Camera.originX;
			final int sceneY = (int) (key & 0xFFFFF) - Camera.originY;
			if (sceneX < 0 || sceneY < 0 || sceneX >= SceneGraph.SIZE || sceneY >= SceneGraph.SIZE)
			{
				it.remove();
				continue;
			}
			if ((int) (key >>> 40) != plane
				|| Math.abs(sceneX - playerX) > HIGHLIGHT_RANGE
				|| Math.abs(sceneY - playerY) > HIGHLIGHT_RANGE)
			{
				continue;
			}
			if (!disjoint(entry.getValue(), wanted))
			{
				graphics.drawTile(sceneX, sceneY, color, 2, fill);
			}
		}
	}

	private static boolean disjoint(Set<Integer> tileIds, Set<Integer> wanted)
	{
		for (int id : tileIds)
		{
			if (wanted.contains(id))
			{
				return false;
			}
		}
		return true;
	}

	/** Key of a world tile (plane, x, y) for the obstacle map. */
	private static long tileKey(int plane, int x, int y)
	{
		return (long) plane << 40 | (long) x << 20 | y;
	}

	/**
	 * Laps an hour at the rate since the session started; empty under a minute.
	 * Worked out again at most once a second: the overlay paint runs every frame.
	 */
	private String rate(long now)
	{
		if (now - rateAt >= 1000L)
		{
			rateAt = now;
			final long elapsed = now - sessionStart;
			rateText = (laps == 0 || elapsed < 60_000L) ? ""
				: Math.round(laps * 3_600_000d / elapsed) + "/hr";
		}
		return rateText;
	}

	private void reset()
	{
		obstacles.clear();
		nextObstacle = new int[0];
		course = null;
		laps = 0;
		lastLapMillis = -1L;
		sessionStart = 0L;
		lastLapStart = 0L;
		lastObstacle = 0L;
		rateText = "";
		rateAt = 0L;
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
