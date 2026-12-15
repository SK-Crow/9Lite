/*
 * 9Lite fishing config (not RuneLite code).
 *
 * RuneLite's FishingConfig is the behavioural reference, reduced to the options
 * this client can honour: the spot tiles, the fish icon, the spot names and
 * their colour, and the session statistics timeout and switch. RuneLite also
 * keeps a minnow timer and a trawler timer; that content is OSRS, so those
 * options are left out rather than shown doing nothing.
 */
package net.runelite.client.plugins.fishing;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(FishingConfig.GROUP)
public interface FishingConfig extends Config
{
	String GROUP = "fishing";

	@ConfigItem(
		position = 1,
		keyName = "showTiles",
		name = "Display spot tiles",
		description = "Configures whether tiles for fishing spots are highlighted."
	)
	default boolean showSpotTiles()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showIcons",
		name = "Display spot icons",
		description = "Configures whether icons for fishing spots are displayed."
	)
	default boolean showSpotIcons()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showNames",
		name = "Display spot names",
		description = "Configures whether names for fishing spots are displayed."
	)
	default boolean showSpotNames()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		position = 4,
		keyName = "overlayColor",
		name = "Overlay color",
		description = "Color of overlays."
	)
	default Color overlayColor()
	{
		return Color.CYAN;
	}

	@ConfigItem(
		position = 5,
		keyName = "onlyCurrentSpot",
		name = "Only show current spot",
		description = "Limit the spot overlay to the spot the player last clicked on."
	)
	default boolean onlyCurrentSpot()
	{
		return false;
	}

	@ConfigItem(
		position = 7,
		keyName = "statTimeout",
		name = "Reset stats",
		description = "The time until fishing session data is reset in minutes."
	)
	@Units(Units.MINUTES)
	default int statTimeout()
	{
		return 5;
	}

	@ConfigItem(
		position = 8,
		keyName = "showFishingStats",
		name = "Show fishing session stats",
		description = "Display the fishing session stats."
	)
	default boolean showFishingStats()
	{
		return true;
	}
}
