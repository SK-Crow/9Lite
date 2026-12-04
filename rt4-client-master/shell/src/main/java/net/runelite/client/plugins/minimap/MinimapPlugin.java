/*
 * 9Lite minimap zoom plugin (not RuneLite code).
 *
 * RuneLite's MinimapPlugin turns the client's minimap zoom on, remembers the zoom
 * level it was left at, and puts it back on start-up. The 2009 client has that
 * zoom already - MiniMap.zoomOffset, which scales the map inside the circle and
 * is sent to the server with a minimap walk so it can convert the click into a
 * tile - but the game never changes it, so the wheel over the minimap does here.
 *
 * The range is the client's own: -20 to +10, the values the camera-shake code in
 * Protocol jitters between, which is what the server understands when it scales a
 * minimap click. Outside that range the click would land on the wrong tile.
 *
 * The notch is taken from Camera.handleWheelZoom before the camera sees it, so
 * scrolling over the minimap never zooms the world, and the level is written back
 * to the config the way RuneLite keeps its zoomLevel, so it survives a restart.
 */
package net.runelite.client.plugins.minimap;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteMinimapZoom;
import rt4.MiniMap;

@PluginDescriptor(
	name = "Minimap",
	description = "Zoom the minimap with the mouse wheel",
	tags = {"items", "npcs", "players", "zoom"},
	configName = MinimapConfig.GROUP
)
public final class MinimapPlugin extends Plugin implements LiteMinimapZoom.Zoomer
{
	/** MiniMap.zoomOffset's own range: the values the client's shake code uses. */
	private static final int MIN_OFFSET = -20;
	private static final int MAX_OFFSET = 10;

	/** How much one wheel notch moves the zoom. */
	private static final int STEP = 2;

	private final ConfigManager configManager;

	private int offset;

	public MinimapPlugin(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		offset = clamp(configManager.getConfig(MinimapConfig.class).zoomLevel());
		apply();
		LiteMinimapZoom.set(this);
	}

	@Override
	public void shutDown()
	{
		LiteMinimapZoom.clear(this);
		offset = 0;
		apply();
	}

	/**
	 * A wheel notch over the minimap. Negative is a scroll up, which zooms in - so a
	 * negative notch must DECREASE the offset, since MiniMap.zoomOffset magnifies as it
	 * falls (measured in step 230: -20 was the most magnified, +10 the least).
	 */
	@Override
	public boolean zoom(int notches)
	{
		if (!configManager.getConfig(MinimapConfig.class).zoom())
		{
			return false;
		}
		offset = clamp(offset + notches * STEP);
		apply();
		configManager.setConfiguration(MinimapConfig.GROUP, "zoomLevel", offset);
		return true;
	}

	private void apply()
	{
		MiniMap.zoomOffset = offset;
	}

	private static int clamp(int value)
	{
		return Math.max(MIN_OFFSET, Math.min(MAX_OFFSET, value));
	}
}
