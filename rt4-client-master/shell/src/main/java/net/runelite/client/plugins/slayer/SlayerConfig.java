/*
 * 9Lite Slayer config (not RuneLite code).
 */
package net.runelite.client.plugins.slayer;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(SlayerConfig.GROUP)
public interface SlayerConfig extends Config
{
	String GROUP = "slayer";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show task overlay",
		description = "Show the current Slayer task and how many are left over the game view."
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "highlightTaskNpcs",
		name = "Highlight task NPCs",
		description = "Mark NPCs that count towards the current Slayer task."
	)
	default boolean highlightTaskNpcs()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		position = 3,
		keyName = "highlightColor",
		name = "Highlight color",
		description = "Color of the tile marked under a task NPC."
	)
	default Color highlightColor()
	{
		return new Color(255, 64, 64);
	}
}
