/*
 * 9Lite Barrows config (not RuneLite code).
 */
package net.runelite.client.plugins.barrows;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BarrowsConfig.GROUP)
public interface BarrowsConfig extends Config
{
	String GROUP = "barrows";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the brothers killed and chest chance over the game view while a run is active."
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "highlightBrothers",
		name = "Highlight remaining brothers",
		description = "Mark Barrows brothers in the scene until they are killed."
	)
	default boolean highlightBrothers()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		position = 3,
		keyName = "highlightColor",
		name = "Highlight color",
		description = "Color of the tile marked under a remaining Barrows brother."
	)
	default Color highlightColor()
	{
		return new Color(255, 170, 0);
	}

	@ConfigItem(
		position = 4,
		keyName = "showMounds",
		name = "Show mounds",
		description = "Mark the six Barrows brother mounds on the surface with a coloured tile."
	)
	default boolean showMounds()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "showProtectionPrayers",
		name = "Show protection prayers",
		description = "Label each mound with the brother's name and protection prayer."
	)
	default boolean showProtectionPrayers()
	{
		return true;
	}
}
