/*
 * 9Lite item prices config (not RuneLite code).
 *
 * The group, keys, labels and defaults follow RuneLite's itemprices plugin so
 * the saved settings and the documented defaults stay the same.
 */
package net.runelite.client.plugins.itemprices;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ItemPricesConfig.GROUP)
public interface ItemPricesConfig extends Config
{
	String GROUP = "itemprices";

	@ConfigItem(
		position = 0,
		keyName = "showGEPrice",
		name = "Show Grand Exchange prices",
		description = "Show the Grand Exchange price of an item."
	)
	default boolean showGEPrice()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "showHAValue",
		name = "Show high alchemy values",
		description = "Show the high alchemy value of an item."
	)
	default boolean showHAValue()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showEA",
		name = "Show price each on stacks",
		description = "Show the price of one item in a stack."
	)
	default boolean showEA()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "hideInventory",
		name = "Hide tooltips on inventory items",
		description = "Hide the price panel on inventory items."
	)
	default boolean hideInventory()
	{
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showAlchProfit",
		name = "Show high alchemy profit",
		description = "Show the profit from casting High Level Alchemy on the item."
	)
	default boolean showAlchProfit()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "showWhileAlching",
		name = "Show prices while alching",
		description = "Show the price panel on inventory items while High Level Alchemy is selected."
	)
	default boolean showWhileAlching()
	{
		return true;
	}
}
