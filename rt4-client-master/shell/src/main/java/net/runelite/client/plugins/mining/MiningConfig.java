/*
 * 9Lite mining config (not RuneLite code).
 *
 * RuneLite's MiningConfig has exactly these two options; its mining-adjacent
 * extras live in other plugins (the rock respawn overlay is driven by varbits
 * this client does not expose), so nothing else is offered here.
 */
package net.runelite.client.plugins.mining;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(MiningConfig.GROUP)
public interface MiningConfig extends Config
{
	String GROUP = "mining";

	@ConfigItem(
		position = 0,
		keyName = "statTimeout",
		name = "Reset stats",
		description = "Duration the mining indicator and session stats are displayed before being reset."
	)
	@Units(Units.MINUTES)
	default int statTimeout()
	{
		return 5;
	}

	@ConfigItem(
		position = 1,
		keyName = "showMiningStats",
		name = "Show session stats",
		description = "Configures whether to display mining session stats."
	)
	default boolean showMiningStats()
	{
		return true;
	}
}
