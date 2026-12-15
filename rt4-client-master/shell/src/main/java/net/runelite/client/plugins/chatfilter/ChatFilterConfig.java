/*
 * 9Lite chat filter config (not RuneLite code).
 *
 * RuneLite's ChatFilterConfig has filtered words, a regex list, filtered names,
 * a per-type switch and accent stripping. 9Lite keeps the word list, the regex
 * list, filtered names, accent stripping and the "player chat only" switch.
 * **Filter type** selects RuneLite's censor words, censor message or remove message
 * behaviour. **Filter friends** and **Filter friends chat members** allow or skip
 * filtering those player groups. **Repeat filter** blocks a player chat message
 * once it repeats too many times. **Collapse game chat** and **Collapse player
 * chat** merge consecutive duplicate lines into one line with a `(N)` count.
 * RuneLite's clan chat switch is not offered: this client has no separate clan
 * channel, only its friends chat roster.
 */
package net.runelite.client.plugins.chatfilter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ChatFilterConfig.GROUP)
public interface ChatFilterConfig extends Config {
	String GROUP = "chatfilter";

	/** RuneLite's FilterType: how a matching line is changed. */
	enum ChatFilterType {
		CENSOR_WORDS,
		CENSOR_MESSAGE,
		REMOVE_MESSAGE
	}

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

	@ConfigItem(
		position = 2,
		keyName = "filteredRegex",
		name = "Filtered regex",
		description = "List of regular expressions to filter, one per line."
	)
	default String filteredRegex() {
		return "";
	}

	@ConfigItem(
		position = 3,
		keyName = "stripAccents",
		name = "Strip accents",
		description = "Remove accents before applying filters."
	)
	default boolean stripAccents() {
		return false;
	}

	@ConfigItem(
		position = 4,
		keyName = "filteredNames",
		name = "Filtered names",
		description = "List of filtered names, one per line. Accepts regular expressions."
	)
	default String filteredNames() {
		return "";
	}

	@ConfigItem(
		position = 5,
		keyName = "filterType",
		name = "Filter type",
		description = "Configures how the messages are filtered."
	)
	default ChatFilterType filterType() {
		return ChatFilterType.CENSOR_WORDS;
	}

	@ConfigItem(
		position = 6,
		keyName = "filterFriends",
		name = "Filter friends",
		description = "Filter your friends' messages."
	)
	default boolean filterFriends() {
		return false;
	}

	@ConfigItem(
		position = 7,
		keyName = "filterClan",
		name = "Filter friends chat members",
		description = "Filter your friends chat members' messages."
	)
	default boolean filterClan() {
		return false;
	}

	@ConfigItem(
		position = 8,
		keyName = "maxRepeatedPublicChats",
		name = "Repeat filter",
		description = "Block player chat message if repeated this many times. 0 is off."
	)
	default int maxRepeatedPublicChats() {
		return 0;
	}

	@ConfigItem(
		position = 9,
		keyName = "collapseGameChat",
		name = "Collapse game chat",
		description = "Collapse duplicate game chat messages into a single line."
	)
	default boolean collapseGameChat() {
		return false;
	}

	@ConfigItem(
		position = 10,
		keyName = "collapsePlayerChat",
		name = "Collapse player chat",
		description = "Collapse duplicate player chat messages into a single line."
	)
	default boolean collapsePlayerChat() {
		return false;
	}
}
