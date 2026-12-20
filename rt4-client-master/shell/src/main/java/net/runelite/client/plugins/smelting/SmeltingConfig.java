/*
 * 9Lite smelting config (not RuneLite code).
 *
 * RuneLite's SmeltingConfig has one option, the reset timeout in minutes. The
 * key, group and default are kept so the same setting carries over.
 */
package net.runelite.client.plugins.smelting;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(SmeltingConfig.GROUP)
public interface SmeltingConfig extends Config
{
	String GROUP = "smelting";

	@ConfigItem(
		position = 1,
		keyName = "statTimeout",
		name = "Reset stats",
		description = "The time it takes for the current smelting session to be reset."
	)
	@Units(Units.MINUTES)
	default int statTimeout()
	{
		return 5;
	}
}
