/*
 * 9Lite item stats config (not RuneLite code).
 *
 * RuneLite's ItemStatConfig is the naming reference for what an item is worth
 * being shown at all; its three price lines are "Value", "High alch" and the
 * Grand Exchange price, so the keys and labels here follow them. The equipment
 * half follows its "Enable equipment stats", "Show weight" and "Always show
 * base stats" switches; the consumable half (food and potion effects) still has
 * no table here, because 2009scape's item configs do not carry the heal and
 * boost amounts RuneLite reads from the OSRS cache.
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

	@ConfigItem(
		position = 4,
		keyName = "showEquipmentStats",
		name = "Show equipment stats",
		description = "Compare a wearable item's attack, defence, strength, prayer and speed bonuses with the item you have in that slot."
	)
	default boolean showEquipmentStats()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "alwaysShowBaseStats",
		name = "Always show base stats",
		description = "Show every bonus the item has, with the change in brackets, instead of only the bonuses that change."
	)
	default boolean alwaysShowBaseStats()
	{
		return false;
	}

	@ConfigItem(
		position = 6,
		keyName = "showWeight",
		name = "Show weight",
		description = "Show how the item changes your weight."
	)
	default boolean showWeight()
	{
		return true;
	}
}
