/*
 * 9Lite Hunter config (not RuneLite code).
 */
package net.runelite.client.plugins.hunter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(HunterConfig.GROUP)
public interface HunterConfig extends Config
{
	String GROUP = "hunter";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show trap timers",
		description = "Show the trap name, state and time left above each nearby trap."
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "highlightTraps",
		name = "Highlight trap tiles",
		description = "Mark the tile under each nearby trap."
	)
	default boolean highlightTraps()
	{
		return true;
	}
}
