/*
 * 9Lite loot tracker config (not RuneLite code).
 *
 * RuneLite's LootTrackerConfig is the reference, reduced to the options this
 * client can honour: RuneLite learns loot from the server's own NPC-drop event,
 * which the RT4 protocol does not send, so 9Lite records what the player picks up
 * after a kill. The price-type, lootbeam, notification and sync options belong to
 * that event feed and are left out.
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
}
