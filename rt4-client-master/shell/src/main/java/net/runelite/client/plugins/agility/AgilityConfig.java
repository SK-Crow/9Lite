/*
 * 9Lite agility config (not RuneLite code).
 *
 * RuneLite's AgilityConfig, cut down to what this client can answer: the lap
 * count, laps per hour and the idle timeout that hides the panel all come from
 * obstacle uses, which is all the client sees. "Show clickboxes", the marks of
 * grace and the Hallowed Sepulchre options need data and rendering this build
 * does not have.
 */
package net.runelite.client.plugins.agility;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(AgilityConfig.GROUP)
public interface AgilityConfig extends Config
{
	String GROUP = "agility";

	@ConfigItem(
		position = 1,
		keyName = "showLapCount",
		name = "Show lap count",
		description = "Show the lap count, the last lap time and the course name."
	)
	default boolean showLapCount()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "lapsPerHour",
		name = "Show laps per hour",
		description = "Show the lap rate for the current session."
	)
	default boolean lapsPerHour()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "lapTimeout",
		name = "Hide lap count",
		description = "Minutes without an obstacle before the lap count is hidden (0 keeps it)."
	)
	default int lapTimeout()
	{
		return 5;
	}

	@ConfigItem(
		position = 4,
		keyName = "highlightNextObstacle",
		name = "Highlight next obstacle",
		description = "Draw a marker on the next obstacle in the course you are on."
	)
	default boolean highlightNextObstacle()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "overlayColor",
		name = "Overlay color",
		description = "Color of agility overlay."
	)
	default Color overlayColor()
	{
		return Color.GREEN;
	}
}
