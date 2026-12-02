/*
 * 9Lite shop config (not RuneLite code).
 *
 * RuneLite's shop handling is a hub plugin, so there is no config to copy. The
 * table shown here is the shop's starting stock, and one option is enough: some
 * players only want to know what a shop sells, not what it is worth.
 */
package net.runelite.client.plugins.shop;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ShopConfig.GROUP)
public interface ShopConfig extends Config
{
	String GROUP = "shop";

	@ConfigItem(
		keyName = "showPrices",
		name = "Show prices",
		description = "Show what each item is worth, in coins, next to its stock.",
		position = 1
	)
	default boolean showPrices()
	{
		return true;
	}
}
