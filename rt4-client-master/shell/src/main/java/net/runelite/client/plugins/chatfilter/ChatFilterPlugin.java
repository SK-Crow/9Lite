/*
 * 9Lite chat filter (not RuneLite code).
 *
 * RuneLite's ChatFilterPlugin drops a chat line before it is drawn when it
 * matches the filtered words or phrases, optionally only for player chat. The
 * client here asks LiteHooks.suppressChat from rt4.Chat.add, which reaches this
 * plugin through LiteChatFilters, so a filtered line never enters the chat box
 * and never scrolls the history.
 *
 * Matching is whole-word and case-insensitive: "noob" hides "what a noob" but
 * not "noobish", which is RuneLite's rule for its word list.
 */
package net.runelite.client.plugins.chatfilter;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteChatFilters;
import net.runelite.client.plugins.lite.NameList;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Chat Filter",
	description = "Hide chat messages that contain words you do not want to see",
	tags = {"chat", "filter", "spam"},
	configName = "chatfilter"
)
public final class ChatFilterPlugin extends Plugin implements LiteChatFilters.Filter {
	/** Chat types that are player chat: public, private, friends and clan. */
	private static final int[] PLAYER_CHAT_TYPES = {2, 3, 7, 9, 41};

	private final ConfigManager configManager;
	private List<Pattern> patterns = new ArrayList<>();

	public ChatFilterPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		rebuild();
		LiteChatFilters.add(this);
	}

	@Override
	public void shutDown() {
		LiteChatFilters.remove(this);
		patterns = new ArrayList<>();
	}

	@Subscribe
	private void onConfigChanged(ConfigChanged event) {
		if (ChatFilterConfig.GROUP.equals(event.getGroup())) {
			rebuild();
		}
	}

	private void rebuild() {
		final List<String> words = NameList.parse(configManager.getConfig(ChatFilterConfig.class).filteredWords());
		final List<Pattern> built = new ArrayList<>(words.size());
		for (String word : words) {
			built.add(Pattern.compile("(?i)(?<![a-z0-9])" + Pattern.quote(word) + "(?![a-z0-9])"));
		}
		patterns = built;
	}

	@Override
	public boolean suppress(int type, String name, String message) {
		if (patterns.isEmpty() || message == null || message.isEmpty()) {
			return false;
		}
		if (!configManager.getConfig(ChatFilterConfig.class).filterGameMessages() && !isPlayerChat(type)) {
			return false;
		}
		for (Pattern pattern : patterns) {
			if (pattern.matcher(message).find()) {
				return true;
			}
		}
		return false;
	}

	private static boolean isPlayerChat(int type) {
		for (int playerType : PLAYER_CHAT_TYPES) {
			if (playerType == type) {
				return true;
			}
		}
		return false;
	}
}
