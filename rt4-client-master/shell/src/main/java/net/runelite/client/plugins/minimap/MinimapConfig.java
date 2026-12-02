/*
 * 9Lite minimap config (not RuneLite code).
 *
 * RuneLite's MinimapConfig has "Zoom" ("Enables zooming on the minimap") and
 * keeps the last zoom level under the same group. Both are here, with RuneLite's
 * key for the switch and the level stored as an int in this client's own units
 * (see MinimapPlugin).
 *
 * Only the zoom half of RuneLite's Minimap plugin is offered. Its dot colours,
 * "Hide minimap" and the rest need the client to draw the minimap through
 * RuneLite's own renderer, which this build does not do.
 */
package net.runelite.client.plugins.minimap;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(MinimapConfig.GROUP)
public interface MinimapConfig extends Config
{
	String GROUP = "minimap";

	@ConfigItem(
		position = 1,
		keyName = "zoom",
		name = "Zoom",
		description = "Enables zooming on the minimap with the mouse wheel."
	)
	default boolean zoom()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "zoomLevel",
		name = "Zoom level",
		description = "The zoom the minimap was left at; it changes with the wheel."
	)
	default int zoomLevel()
	{
		return 0;
	}
}
