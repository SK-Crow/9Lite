/*
 * 9Lite timers config (not RuneLite code).
 *
 * RuneLite's timers config (group `timers`, TimersAndBuffsConfig) has a
 * consumables section with an antifire, an antipoison and a stamina option. The
 * first two are here under the same keys, names and defaults; stamina is not a
 * 2009 potion, and the boss, spell and miscellaneous sections are for timers this
 * client has no signal for.
 */
package net.runelite.client.plugins.timers;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(TimersConfig.GROUP)
public interface TimersConfig extends Config
{
	String GROUP = "timers";

	@ConfigItem(
		position = 1,
		keyName = "showAntiFire",
		name = "Antifire timer",
		description = "Configures whether antifire timer is displayed."
	)
	default boolean showAntiFire()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showAntipoison",
		name = "Antipoison/venom timers",
		description = "Configures whether timers for poison and venom protection are displayed."
	)
	default boolean showAntiPoison()
	{
		return true;
	}
}
