/*
 * 9Lite loot tracker config (not RuneLite code).
 *
 * RuneLite's LootTrackerConfig is the reference, reduced to the options this
 * client can honour: RuneLite learns loot from the server's own NPC-drop event,
 * which the RT4 protocol does not send, so 9Lite records what the player picks up
 * after a kill. The lootbeam, notification and sync options belong to that event
 * feed and are left out; price type, the price-type label, Remember loot and the
 * NPC kill chat message are included.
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
		keyName = "ignoredEvents",
		name = "Ignored loot sources",
		description = "NPCs or sources that are never recorded. Format: NPC1, NPC2 (a * matches any run of characters)"
	)
	default String ignoredEvents()
	{
		return "";
	}

	@ConfigItem(
		position = 2,
		keyName = "logToConsole",
		name = "Log loot to console",
		description = "Print each recorded loot, with its value, to the client console."
	)
	default boolean logToConsole()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "priceType",
		name = "Price type",
		description = "What type of price to use for calculating value."
	)
	default LootTrackerPriceType priceType()
	{
		return LootTrackerPriceType.GRAND_EXCHANGE;
	}

	@ConfigItem(
		position = 4,
		keyName = "showPriceType",
		name = "Show price type",
		description = "Whether to show a GE: or HA: next to the total values in the tracker."
	)
	default boolean showPriceType()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "syncPanel",
		name = "Remember loot",
		description = "Saves loot between client sessions."
	)
	default boolean rememberLoot()
	{
		return true;
	}

	@ConfigItem(
		position = 6,
		keyName = "npcKillChatMessage",
		name = "Show chat message for NPC kills",
		description = "Adds a chat message with monster name and kill value when receiving loot from an NPC kill."
	)
	default boolean npcKillChatMessage()
	{
		return false;
	}
}
