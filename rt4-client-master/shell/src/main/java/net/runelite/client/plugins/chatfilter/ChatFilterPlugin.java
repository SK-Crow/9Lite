/*
 * 9Lite chat filter (not RuneLite code).
 *
 * RuneLite's ChatFilterPlugin checks a chat line before it is drawn when it
 * matches the filtered words, phrases or names, optionally only for player
 * chat. The client here asks LiteHooks.filterChat from rt4.Chat.add, which
 * reaches this plugin through LiteChatFilters, so a filtered line can be
 * censored or never enter the chat box, as RuneLite's Filter type selects.
 *
 * Matching is whole-word and case-insensitive: "noob" hides "what a noob" but
 * not "noobish", which is RuneLite's rule for its word list. RuneLite's regex
 * list is matched case-insensitively as well, **Filtered names** matches the
 * sender's standardized name against one regular expression per line, and
 * **Strip accents** removes accents from both the patterns and the message
 * before matching. Bad regular expressions are ignored, as RuneLite does.
 */
package net.runelite.client.plugins.chatfilter;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.util.Text;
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
	/** RuneLite's player chat types: public, mod, private, friends, clan and autotyper. */
	private static final int[] PLAYER_CHAT_TYPES = {1, 2, 3, 7, 9, 41, 44, 90};
	/** RuneLite's replacement text for Filter type "Censor message". */
	static final String CENSOR_MESSAGE = "Hey, everyone, I just tried to say something very silly!";

	private final ConfigManager configManager;
	private List<Pattern> wordPatterns = new ArrayList<>();
	private List<Pattern> regexPatterns = new ArrayList<>();
	private List<Pattern> namePatterns = new ArrayList<>();
	private final Map<String, Integer> repeatCounts = new LinkedHashMap<String, Integer>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
			return size() > 100;
		}
	};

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
		wordPatterns = new ArrayList<>();
		regexPatterns = new ArrayList<>();
		namePatterns = new ArrayList<>();
		repeatCounts.clear();
	}

	@Subscribe
	private void onConfigChanged(ConfigChanged event) {
		if (ChatFilterConfig.GROUP.equals(event.getGroup())) {
			rebuild();
		}
	}

	private void rebuild() {
		repeatCounts.clear();
		final ChatFilterConfig config = configManager.getConfig(ChatFilterConfig.class);
		final boolean accents = config.stripAccents();
		final List<String> words = NameList.parse(config.filteredWords());
		final List<Pattern> builtWords = new ArrayList<>(words.size());
		for (String word : words) {
			final String plain = accents ? stripAccents(word) : word;
			builtWords.add(Pattern.compile("(?i)(?<![a-z0-9])" + Pattern.quote(plain) + "(?![a-z0-9])"));
		}
		wordPatterns = builtWords;

		final List<Pattern> builtRegex = new ArrayList<>();
		final String regexList = config.filteredRegex();
		if (regexList != null) {
			for (String line : regexList.split("\\r?\\n")) {
				final String expression = (accents ? stripAccents(line) : line).trim();
				if (expression.isEmpty()) {
					continue;
				}
				try {
					builtRegex.add(Pattern.compile(expression, Pattern.CASE_INSENSITIVE));
				} catch (PatternSyntaxException ex) {
					// RuneLite ignores a bad expression rather than failing the filter.
				}
			}
		}
		regexPatterns = builtRegex;

		final List<Pattern> builtNames = new ArrayList<>();
		final String nameList = config.filteredNames();
		if (nameList != null) {
			for (String line : nameList.split("\\r?\\n")) {
				final String expression = (accents ? stripAccents(line) : line).trim();
				if (expression.isEmpty()) {
					continue;
				}
				try {
					builtNames.add(Pattern.compile(expression, Pattern.CASE_INSENSITIVE));
				} catch (PatternSyntaxException ex) {
					// RuneLite ignores a bad expression rather than failing the filter.
				}
			}
		}
		namePatterns = builtNames;
	}

	@Override
	public String filter(int type, String name, String message) {
		if ((wordPatterns.isEmpty() && regexPatterns.isEmpty() && namePatterns.isEmpty())
			|| message == null || message.isEmpty()) {
			return message;
		}
		final ChatFilterConfig config = configManager.getConfig(ChatFilterConfig.class);
		if (!config.filterGameMessages() && !isPlayerChat(type)) {
			return message;
		}
		if (isPlayerChat(type) && name != null) {
			if (!config.filterFriends() && rt4.LiteHooks.isFriend(name)) {
				return message;
			}
			if (!config.filterClan() && rt4.LiteHooks.isFriendsChatMember(name)) {
				return message;
			}
		}
		final ChatFilterConfig.ChatFilterType filterType = config.filterType() == null
			? ChatFilterConfig.ChatFilterType.CENSOR_WORDS : config.filterType();
		if (name != null && isNameFiltered(name)) {
			switch (filterType) {
				case CENSOR_MESSAGE:
					return CENSOR_MESSAGE;
				case REMOVE_MESSAGE:
					return null;
				case CENSOR_WORDS:
				default:
					return stars(message.length());
			}
		}
		String text = config.stripAccents() ? stripAccents(message) : message;
		boolean changed = false;
		for (int pass = 0; pass < 2; pass++) {
			final List<Pattern> patterns = pass == 0 ? wordPatterns : regexPatterns;
			for (Pattern pattern : patterns) {
				final Matcher matcher = pattern.matcher(text);
				final StringBuilder sb = new StringBuilder();
				int index = 0;
				boolean matched = false;
				while (matcher.find()) {
					if (filterType == ChatFilterConfig.ChatFilterType.CENSOR_MESSAGE) {
						return CENSOR_MESSAGE;
					}
					if (filterType == ChatFilterConfig.ChatFilterType.REMOVE_MESSAGE) {
						return null;
					}
					sb.append(text, index, matcher.start()).append(stars(matcher.end() - matcher.start()));
					index = matcher.end();
					matched = true;
				}
				if (matched) {
					sb.append(text.substring(index));
					text = sb.toString();
					changed = true;
				}
			}
		}
		return changed ? text : message;
	}

	@Override
	public boolean repeated(int type, String name, String message) {
		if (type != 1 && type != 2) {
			return false;
		}
		final ChatFilterConfig config = configManager.getConfig(ChatFilterConfig.class);
		final int max = config.maxRepeatedPublicChats();
		if (max <= 0) {
			return false;
		}
		final String key = (name == null ? "" : name) + ":" + (message == null ? "" : message);
		final Integer count = repeatCounts.get(key);
		if (count != null && count > max) {
			return true;
		}
		repeatCounts.put(key, count == null ? 1 : count + 1);
		return false;
	}

	@Override
	public String collapse(int previousType, int type, String name, String message,
		String previousName, String previousMessage) {
		if (previousType != type) {
			return null;
		}
		final ChatFilterConfig config = configManager.getConfig(ChatFilterConfig.class);
		final boolean collapse = type == 1 || type == 2
			? config.collapsePlayerChat()
			: isCollapsibleGame(type) && config.collapseGameChat();
		if (!collapse) {
			return null;
		}
		if (name == null ? previousName != null : !name.equals(previousName)) {
			return null;
		}
		final String base = message == null ? "" : message;
		final String previous = previousMessage == null ? "" : previousMessage;
		if (base.isEmpty()) {
			return null;
		}
		int count;
		if (previous.equals(base)) {
			count = 2;
		} else if (previous.startsWith(base + " (") && previous.endsWith(")")) {
			try {
				count = Integer.parseInt(previous.substring(base.length() + 2, previous.length() - 1)) + 1;
			} catch (NumberFormatException ex) {
				return null;
			}
			if (count < 3) {
				return null;
			}
		} else {
			return null;
		}
		return base + " (" + count + ")";
	}

	private static boolean isCollapsibleGame(int type) {
		switch (type) {
			case 0: // game message
			case 4: // engine
			case 27: // item examine
			case 28: // NPC examine
			case 29: // object examine
			case 105: // spam
			case 116: // NPC say
				return true;
			default:
				return false;
		}
	}

	private static String stars(int length) {
		final StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append('*');
		}
		return sb.toString();
	}

	/** RuneLite's filtered-name check against the standardized sender name. */
	boolean isNameFiltered(String playerName) {
		final String sanitized = Text.standardize(playerName);
		for (Pattern pattern : namePatterns) {
			if (pattern.matcher(sanitized).find()) {
				return true;
			}
		}
		return false;
	}

	/** Removes combining accents, as RuneLite's StringUtils.stripAccents does. */
	static String stripAccents(String input) {
		return Normalizer.normalize(input, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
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
