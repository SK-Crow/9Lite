/*
 * 9Lite item stats config (not RuneLite code).
 *
 * RuneLite's ItemStatConfig is the naming reference for what an item is worth
 * being shown at all; its three price lines are "Value", "High alch" and the
 * Grand Exchange price, so the keys and labels here follow them. Only the price
 * half of RuneLite's Item Stats plugin exists in 9Lite: the consumable and
 * equipment halves need the food, potion and equipment tables RuneLite derives
 * from the OSRS cache, which this client does not have.
 */
package net.runelite.client.plugins.itemstats;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ItemStatsConfig.GROUP)
public interface ItemStatsConfig extends Config
{
	String GROUP = "itemstats";

	@ConfigItem(
		position = 0,
		keyName = "showItemName",
		name = "Show item name",
		description = "Show the item's name above its price lines."
	)
	default boolean showItemName()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "showValue",
		name = "Show value",
		description = "Show the item's shop value."
	)
	default boolean showValue()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showHighAlchemy",
		name = "Show high alch",
		description = "Show what the item high alchs for."
	)
	default boolean showHighAlchemy()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showPrice",
		name = "Show GE price",
		description = "Show the item's Grand Exchange price, when the bundled price table knows it."
	)
	default boolean showPrice()
	{
		return true;
	}
}
