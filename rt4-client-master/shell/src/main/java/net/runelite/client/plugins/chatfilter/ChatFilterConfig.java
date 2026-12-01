/*
 * 9Lite chat filter config (not RuneLite code).
 *
 * RuneLite's ChatFilterConfig has a filtered words list, filtered names, a
 * regex list and a per-type switch. 9Lite keeps the word list and the "player
 * chat only" switch; the rest is left out until there is a use for it.
 */
package net.runelite.client.plugins.chatfilter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ChatFilterConfig.GROUP)
public interface ChatFilterConfig extends Config {
	String GROUP = "chatfilter";

	@ConfigItem(
		position = 0,
		keyName = "filteredWords",
		name = "Filtered words",
		description = "Comma separated words or phrases. A message containing one is hidden before the chat box sees it."
	)
	default String filteredWords() {
		return "";
	}

	@ConfigItem(
		position = 1,
		keyName = "filterGameMessages",
		name = "Filter game messages",
		description = "Also filter messages the game itself sends, not only player chat."
	)
	default boolean filterGameMessages() {
		return false;
	}
}
