/*
 * 9Lite ground markers config (not RuneLite code).
 *
 * RuneLite's GroundMarkerConfig is the reference: the same group, the same keys
 * and names for the options that exist here, and the same defaults. RuneLite's
 * "Draw tiles on minimap" and "Show import/export/clear options" are not
 * offered: this client draws nothing on its minimap from a plugin, and the
 * world map orb menu those options add does not exist here either. See
 * docs/PROGRESS.md step 58.
 */
package net.runelite.client.plugins.groundmarkers;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(GroundMarkerConfig.GROUND_MARKER_CONFIG_GROUP)
public interface GroundMarkerConfig extends Config
{
	String GROUND_MARKER_CONFIG_GROUP = "groundMarker";

	@Alpha
	@ConfigItem(
		keyName = "markerColor",
		name = "Tile color",
		description = "The default color for marked tiles.",
		position = 0
	)
	default Color markerColor()
	{
		return Color.YELLOW;
	}

	@ConfigItem(
		keyName = "borderWidth",
		name = "Border width",
		description = "Width of the marked tile border.",
		position = 1
	)
	@Range(
		min = 1,
		max = 8
	)
	default double borderWidth()
	{
		return 2;
	}

	@ConfigItem(
		keyName = "minimap",
		name = "Show on minimap",
		description = "Show marked tiles on the minimap.",
		position = 3
	)
	default boolean minimap()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fillOpacity",
		name = "Fill opacity",
		description = "Opacity of the tile fill color.",
		position = 2
	)
	@Range(
		max = 255
	)
	default int fillOpacity()
	{
		return 50;
	}
}
