/*
 * 9Lite loot tracker config (not RuneLite code).
 *
 * RuneLite's LootTrackerConfig is the behavioural reference, reduced to what
 * this client can feed: RuneLite learns loot from NPC drop events, which the
 * RT4 protocol does not send, so 9Lite records what the player picks up from
 * the ground. The price-type, lootbeam and notification options are left out
 * with it.
 */
package net.runelite.client.plugins.loottracker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(LootTrackerConfig.GROUP)
public interface LootTrackerConfig extends Config
{
	String GROUP = "loottracker";

	@ConfigItem(
		position = 0,
		keyName = "ignoredItems",
		name = "Ignored items",
		description = "Items that are never recorded. Format: item1, item2 (a * matches any run of characters)"
	)
	default String ignoredItems()
	{
		return "";
	}

	@ConfigItem(
		position = 1,
		keyName = "logToConsole",
		name = "Log loot to console",
		description = "Print each recorded loot, with its value, to the client console."
	)
	default boolean logToConsole()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "recordDrops",
		name = "Record drops",
		description = "Also record items that land on the ground: a killed NPC's drops are credited to it, and items you drop yourself are recorded under 'Dropped'. An item that is then picked up is not counted twice."
	)
	default boolean recordDrops()
	{
		return true;
	}
}
