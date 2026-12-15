/*
 * 9Lite farming config (not RuneLite code).
 *
 * RuneLite's Time Tracking plugin (its farming half) is the behavioural
 * reference. This first slice lists the patches that have something planted,
 * so it needs one option: whether weedy and empty patches are listed as well,
 * which is useful while standing at a farm and useless anywhere else.
 */
package net.runelite.client.plugins.farming;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(FarmingConfig.GROUP)
public interface FarmingConfig extends Config
{
	String GROUP = "farming";

	@ConfigItem(
		keyName = "showWeedyPatches",
		name = "Show weedy patches",
		description = "Also list the patches that are covered in weeds or empty.",
		position = 1
	)
	default boolean showWeedyPatches()
	{
		return false;
	}

	@ConfigItem(
		keyName = "onlyShowAttuned",
		name = "Only show clicked patches",
		description = "Only show the farming patches and compost bins you have clicked. Click one in the game to add it.",
		position = 2
	)
	default boolean onlyShowAttuned()
	{
		return false;
	}
}
