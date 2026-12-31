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
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.MinimapPainter;
import net.runelite.client.plugins.overlay.MinimapProjection;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Quest Helper",
	description = "Lists the quests this server tracks, how far along each is, and the steps of the quest you pick",
	tags = {"quest", "guide", "helper", "steps", "journal", "progress", "points"},
	configName = QuestListConfig.GROUP,
	icon = "/net/runelite/client/plugins/questlist/quest_icon.png"
)
public final class QuestListPlugin extends Plugin implements MinimapPainter, OverlayPainter
{
	/** The marker's colour on the minimap; RuneLite marks a destination in red. */
	private static final Color MARKER_COLOR = new Color(0xFF3030);

	/** How often the open quest sheet is read, in milliseconds. */
	private static final long SHEET_READ_MS = 500;

	private final ConfigManager configManager;
	private final QuestListPanel panel;
	private final OverlayLayer overlayLayer;

	/** When the sheet was last read, so the overlay's frame rate does not drive it. */
	private long lastSheetRead;

	/** The account whose bank contents may be remembered, or 0 while unknown. */
	private long bankAccount;

	public QuestListPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = new QuestListPanel(configManager);
	}

	@Override
	public void startUp()
	{
		QuestGuides.clearBankNames();
		bankAccount = accountId();
		panel.refresh();
		overlayLayer.addMinimapPainter(this);
		overlayLayer.addPainter(this);
	}

	@Subscribe
	private void onGameStateChanged(GameStateChanged event)
	{
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			QuestGuides.clearBankNames();
			bankAccount = 0L;
			panel.refresh();
			return;
		}
		if (state == GameState.LOGGED_IN)
		{
			final long account = accountId();
			if (account != 0L && bankAccount != 0L && account != bankAccount)
			{
				QuestGuides.clearBankNames();
				panel.refresh();
			}
			if (account != 0L)
			{
				bankAccount = account;
			}
		}
	}

	private static long accountId()
	{
		return PlayerList.self == null ? 0L : Player.name37;
	}

	/**
	 * Marks the selected place on the minimap. Only the tile the minimap can show
	 * is drawn - same plane, inside the loaded scene, inside the circle - and the
	 * panel's line carries the distance when it cannot be.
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

	/**
	 * Draws the marked place in the game view, the world half of the minimap
	 * dot: the red tile highlight, a blue ground line to it and a blue arrow over
	 * it, or an edge arrow pointing to it when it is out of sight. A place on
	 * another plane draws nothing here; the option switches choose which parts
	 * draw, and the minimap dot is drawn separately.
	 */
	@Override
	public void paint(OverlayGraphics graphics)
	{
		// Step 579: read the sheet here, not only in the panel's refresh. The panel is
		// hidden while another plugin's panel shows, and a journal opened then was never
		// seen, so the journal rule had nothing to match when the panel came back.
		readSheet();
		QuestWorldOverlay.paint(graphics, QuestPlaces.selected(),
			configManager.getConfig(QuestListConfig.class));
	}

	/**
	 * Reads the open quest sheet at most every {@link #SHEET_READ_MS}, whatever panel is
	 * showing. The panel's refresh still reads it too, so a sheet opened while the panel
	 * is up is seen at once.
	 */
	public void readSheet()
	{
		final long now = System.currentTimeMillis();
		if (now - lastSheetRead < SHEET_READ_MS)
		{
			return;
		}
		lastSheetRead = now;
		QuestSheet.remember();
	}

	/** Nothing to undo: the panel's own timer stops with the process. Public because the
	 *  plugin manager in another package wires this method up. */
	@Override
	public void shutDown()
	{
		QuestGuides.clearBankNames();
		bankAccount = 0L;
		overlayLayer.removeMinimapPainter(this);
		overlayLayer.removePainter(this);
	}

	/** The sidebar panel this plugin puts the quests in. */
	public QuestListPanel getPanel()
	{
		return panel;
	}
}
