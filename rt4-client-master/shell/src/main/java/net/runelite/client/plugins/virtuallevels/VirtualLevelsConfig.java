/*
 * 9Lite Virtual Levels config (not RuneLite code).
 *
 * The group, key, label, description and default follow RuneLite's
 * VirtualLevelsConfig so the saved settings and documented defaults stay the
 * same.
 */
package net.runelite.client.plugins.virtuallevels;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(VirtualLevelsConfig.GROUP)
public interface VirtualLevelsConfig extends Config
{
	String GROUP = "virtuallevels";

	@ConfigItem(
		position = 0,
		keyName = "virtualTotalLevel",
		name = "Virtual total level",
		description = "Count virtual levels towards total level."
	)
	default boolean virtualTotalLevel()
	{
		return true;
	}
}
