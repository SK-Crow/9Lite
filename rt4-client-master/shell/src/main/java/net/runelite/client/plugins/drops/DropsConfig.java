/*
 * 9Lite drops config (not RuneLite code).
 *
 * RuneLite core has no drop table lookup (its "Drops" is a plugin-hub project),
 * so this group is 9Lite's. One option, because the table itself has no variants:
 * whether the drops that are always dropped (bones, hides) take up the top of the
 * list.
 */
package net.runelite.client.plugins.drops;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(DropsConfig.GROUP)
public interface DropsConfig extends Config
{
	String GROUP = "drops";

	@ConfigItem(
		position = 1,
		keyName = "showAlwaysDrops",
		name = "Show always drops",
		description = "List the drops that are dropped every time, such as bones."
	)
	default boolean showAlwaysDrops()
	{
		return true;
	}
}
