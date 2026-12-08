/*
 * 9Lite quest list plugin (not RuneLite code).
 *
 * A thin owner of {@link QuestListPanel}, like the farming and loot tracker
 * plugins: the plugin is on when its sidebar entry is, and the panel does the
 * reading. It exists so the generated quest table has a consumer in the client,
 * and it is where a quest helper would start from - the dataset, the varps and
 * the panel are the parts a helper needs before the step guidance.
 *
 * The game's own quest journal is not touched: the client colours its rows from
 * the quest state itself, which step 365 of PROGRESS records (step 364 tried to
 * colour them from here and was reverted as redundant).
 */
package net.runelite.client.plugins.questlist;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.MinimapPainter;
import net.runelite.client.plugins.overlay.MinimapProjection;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Quest List",
	description = "Lists the quests this server tracks and how far along each is",
	tags = {"quest", "journal", "progress", "points"},
	configName = QuestListConfig.GROUP
)
public final class QuestListPlugin extends Plugin implements MinimapPainter
{
	/** The marker's colour on the minimap; RuneLite marks a destination in red. */
	private static final Color MARKER_COLOR = new Color(0xFF3030);

	private final ConfigManager configManager;
	private final QuestListPanel panel;
	private final OverlayLayer overlayLayer;

	public QuestListPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = new QuestListPanel(configManager);
	}

	@Override
	public void startUp()
	{
		panel.refresh();
		overlayLayer.addMinimapPainter(this);
	}

	/**
	 * Marks the selected quest's starting tile on the minimap. Only the tile the
	 * minimap can show is drawn - same plane, inside the loaded scene, inside the
	 * circle - and the panel's line carries the distance when it cannot be.
	 */
	@Override
	public void paintMinimap(OverlayGraphics graphics)
	{
		final QuestPlaces.Place place = QuestPlaces.selected();
		if (place == null || PlayerList.self == null || place.plane != Player.plane)
		{
			return;
		}
		final int sceneX = place.x - Camera.originX;
		final int sceneY = place.y - Camera.originY;
		if (sceneX < 0 || sceneY < 0 || sceneX > 103 || sceneY > 103)
		{
			return;
		}
		final int[] dot = MinimapProjection.project(sceneX, sceneY);
		if (dot == null)
		{
			return;
		}
		graphics.fillRect(dot[0] - 4, dot[1] - 4, 9, 9, Color.BLACK);
		graphics.fillRect(dot[0] - 3, dot[1] - 3, 7, 7, MARKER_COLOR);
	}

	/** Nothing to undo: the panel's own timer stops with the process. Public because the
	 *  plugin manager in another package wires this method up. */
	@Override
	public void shutDown()
	{
		overlayLayer.removeMinimapPainter(this);
	}

	/** The sidebar panel this plugin puts the quests in. */
	public QuestListPanel getPanel()
	{
		return panel;
	}
}
