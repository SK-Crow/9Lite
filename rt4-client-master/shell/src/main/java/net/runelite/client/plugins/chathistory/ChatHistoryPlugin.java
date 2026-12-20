/*
 * 9Lite Chat History plugin (not RuneLite code).
 *
 * RuneLite's ChatHistoryPlugin is the behavioural reference. It keeps a queue
 * of the last 100 player chat messages and replays them after the login welcome
 * message, so a logout, login or world hop does not empty the chatbox. RT4
 * clears its own 100-line chat arrays on login, so each queued message is saved
 * here as an immutable copy and restored with its original time by
 * {@link rt4.Chat#restore}.
 *
 * As in RuneLite, the queue keeps private messages (sent and received), public
 * chat, moderator chat, friends chat and console lines, but not game messages.
 *
 * The clear-history menu rows are added to the chatbox tab menus through
 * {@link OverlayLayer.MenuEntryProvider}. 2009scape has no built-in clear row,
 * so the option is offered for every tab, as RuneLite's setting names it.
 *
 * RuneLite's PM target cycling and copy-to-clipboard need OSRS varcs and a
 * "Report" chat line menu that RT4 does not have. Their config keys are kept for
 * parity, but this plugin does not act on them; docs/PLUGINS.md says so.
 */
package net.runelite.client.plugins.chathistory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayLayer;
import rt4.Chat;
import rt4.Cs1ScriptRunner;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.MiniMenu;

@PluginDescriptor(
	name = "Chat History",
	description = "Retain your chat history when logging in/out or world hopping",
	tags = {"chat", "history", "retain", "cycle", "pm"},
	configName = ChatHistoryConfig.GROUP,
	enabledByDefault = true
)
public final class ChatHistoryPlugin extends Plugin implements OverlayLayer.MenuEntryProvider {
	static final int MAX_HISTORY = 100;
	static final int OVERLAY_INDEX_BASE = 200;
	/** 2009scape's in-game chatbox interface, where the tab buttons live. */
	static final int CHATBOX_INTERFACE = 751;
	private static final int COMPONENT_OPTION_ACTION = 9;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugChatHistory");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final Deque<Entry> messageQueue = new ArrayDeque<>();
	private boolean active;

	public ChatHistoryPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		// A settings change re-applies plugins without a shutdown; keep the
		// queue, and do not register the menu provider twice.
		if (overlayLayer != null) {
			overlayLayer.removeMenuProvider(this);
			overlayLayer.addMenuProvider(this);
		}
		active = true;
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removeMenuProvider(this);
		}
		active = false;
		messageQueue.clear();
	}

	/** Saved values for one replayed chat line. */
	static final class Entry {
		final int rawType;
		final String name;
		final String message;
		final String sender;
		final long timestamp;

		Entry(int rawType, String name, String message, String sender, long timestamp) {
			this.rawType = rawType;
			this.name = name;
			this.message = message == null ? "" : message;
			this.sender = sender == null ? "" : sender;
			this.timestamp = timestamp;
		}
	}

	/** One chatbox tab, with the 2009scape raw chat types it shows. */
	public enum ChatTab {
		ALL("All", null),
		GAME("Game", new int[]{0}),
		PUBLIC("Public", new int[]{1, 2, 17}),
		PRIVATE("Private", new int[]{3, 5, 6, 7, 18, 19}),
		CLAN("Clan", new int[]{9, 11, 16, 20}),
		TRADE("Trade", new int[]{4, 8, 12, 14, 15, 21}),
		ASSIST("Assist", new int[]{10, 13});

		final String label;
		final int[] rawTypes;

		ChatTab(String label, int[] rawTypes) {
			this.label = label;
			this.rawTypes = rawTypes;
		}

		boolean matches(int rawType) {
			if (this == ALL) {
				return true;
			}
			for (int type : rawTypes) {
				if (type == rawType) {
					return true;
				}
			}
			return false;
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		if (!active || event == null) {
			return;
		}
		final ChatMessageType type = event.getType();
		final String message = event.getMessage() == null ? "" : event.getMessage();
		if (isWelcome(type, message)) {
			final ChatHistoryConfig config = config();
			if (config == null || !config.retainChatHistory()) {
				if (DEBUG) {
					System.out.println("ChatHistory: welcome seen; retention off");
				}
				return;
			}
			replay();
			return;
		}
		if (!isRetained(type)) {
			return;
		}
		final int rawType = rawType(type);
		if (rawType <= 0) {
			return;
		}
		final long timestamp = event.getTimestamp() <= 0
			? System.currentTimeMillis() / 1000L : event.getTimestamp();
		offer(messageQueue, new Entry(rawType, event.getName(), message, event.getSender(), timestamp));
		if (DEBUG) {
			System.out.println("ChatHistory: queued type=" + rawType + " name=" + event.getName()
				+ " msg=" + message + " queue=" + messageQueue.size());
		}
	}

	private void replay() {
		if (messageQueue.isEmpty()) {
			if (DEBUG) {
				System.out.println("ChatHistory: welcome seen; nothing to replay");
			}
			return;
		}
		final int restored = replayIntoChat(messageQueue);
		if (DEBUG) {
			System.out.println("ChatHistory: replayed " + restored + " message(s) after welcome");
		}
	}

	@Override
	public boolean appendMenuEntries(int x, int y) {
		if (!active || Cs1ScriptRunner.isMenuOpen) {
			return false;
		}
		final ChatHistoryConfig config = config();
		if (config == null || !config.clearHistory()) {
			return false;
		}
		final ChatTab tab = currentMenuTab();
		if (tab == null) {
			return false;
		}
		final int index = OVERLAY_INDEX_BASE + tab.ordinal();
		for (int i = 0; i < MiniMenu.size; i++) {
			if (MiniMenu.actions[i] == (short) MiniMenu.LITE_OVERLAY_MENU && MiniMenu.keys[i] == index) {
				return false;
			}
		}
		return MiniMenu.appendOverlayEntry(clearLabel(tab), "", index);
	}

	@Override
	public void menuEntryClicked(int index) {
		if (index < OVERLAY_INDEX_BASE || index >= OVERLAY_INDEX_BASE + ChatTab.values().length) {
			return;
		}
		final ChatHistoryConfig config = config();
		if (config == null || !config.clearHistory()) {
			return;
		}
		clearHistoryFor(ChatTab.values()[index - OVERLAY_INDEX_BASE]);
	}

	/** The tab whose button menu the client currently holds, or null. */
	static ChatTab currentMenuTab() {
		for (int i = 0; i < MiniMenu.size; i++) {
			final int action = MiniMenu.actions[i] >= 2000 ? MiniMenu.actions[i] - 2000 : MiniMenu.actions[i];
			final ChatTab tab = tabForMenuEntry(action, MiniMenu.intArgs2[i], text(MiniMenu.opBases[i]));
			if (tab != null) {
				return tab;
			}
		}
		return null;
	}

	/** Matches an action-9 component row in chatbox interface 751 to its tab. */
	static ChatTab tabForMenuEntry(int action, int componentId, String base) {
		if (action != COMPONENT_OPTION_ACTION || (componentId >>> 16) != CHATBOX_INTERFACE) {
			return null;
		}
		return tabForBase(base);
	}

	static ChatTab tabForBase(String base) {
		if (base == null) {
			return null;
		}
		for (ChatTab tab : ChatTab.values()) {
			if (tab.label.equalsIgnoreCase(base)) {
				return tab;
			}
		}
		return null;
	}

	/** The overlay row index for a tab, used by menuEntryClicked and the tests. */
	public static int clearMenuIndex(ChatTab tab) {
		return OVERLAY_INDEX_BASE + tab.ordinal();
	}

	static String clearLabel(ChatTab tab) {
		if (tab == null) {
			return null;
		}
		return tab == ChatTab.ALL ? "Clear history" : tab.label + ": Clear history";
	}

	/** RuneLite's retained message kinds; game messages are not kept. */
	static boolean isRetained(ChatMessageType type) {
		if (type == null) {
			return false;
		}
		switch (type) {
			case PRIVATECHATOUT:
			case PRIVATECHAT:
			case MODPRIVATECHAT:
			case PUBLICCHAT:
			case MODCHAT:
			case FRIENDSCHAT:
			case CLAN_GUEST_CHAT:
			case CLAN_GUEST_MESSAGE:
			case CLAN_CHAT:
			case CLAN_MESSAGE:
			case CLAN_GIM_CHAT:
			case CLAN_GIM_MESSAGE:
			case CONSOLE:
				return true;
			default:
				return false;
		}
	}

	/** The raw RT4 type to restore; negative enum-only types cannot be drawn. */
	static int rawType(ChatMessageType type) {
		return type == null ? -1 : type.getType();
	}

	/** The login welcome line: RT4 sends it as a game message, not WELCOME. */
	static boolean isWelcome(ChatMessageType type, String message) {
		if (message == null || (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.WELCOME)) {
			return false;
		}
		final String lower = message.toLowerCase(Locale.ROOT);
		return lower.startsWith("welcome to 2009scape")
			|| lower.startsWith("welcome to runescape")
			|| lower.startsWith("welcome to old school runescape");
	}

	static void offer(Deque<Entry> queue, Entry entry) {
		while (queue.size() >= MAX_HISTORY) {
			queue.pollFirst();
		}
		queue.addLast(entry);
	}

	/** Replays oldest to newest so the newest restored line ends at index 0. */
	static int replayIntoChat(Iterable<Entry> entries) {
		int restored = 0;
		for (Entry entry : entries) {
			Chat.restore(entry.name, entry.rawType, entry.message, entry.sender, entry.timestamp);
			restored++;
		}
		return restored;
	}

	void clearHistoryFor(ChatTab tab) {
		if (tab == null) {
			return;
		}
		clearQueue(messageQueue, tab);
		final int removed = clearChatLines(tab);
		if (DEBUG) {
			System.out.println("ChatHistory: cleared " + tab + " lines=" + removed
				+ " queue=" + messageQueue.size());
		}
	}

	static void clearQueue(Deque<Entry> queue, ChatTab tab) {
		if (tab == ChatTab.ALL) {
			queue.clear();
		} else if (tab != null) {
			queue.removeIf(entry -> tab.matches(entry.rawType));
		}
	}

	static int clearChatLines(ChatTab tab) {
		if (tab == null) {
			return 0;
		}
		final int visible = Math.min(Chat.size, 100);
		int kept = 0;
		int removed = 0;
		for (int i = 0; i < visible; i++) {
			if (tab.matches(Chat.types[i])) {
				removed++;
				continue;
			}
			if (kept != i) {
				Chat.types[kept] = Chat.types[i];
				Chat.names[kept] = Chat.names[i];
				Chat.messages[kept] = Chat.messages[i];
				Chat.clans[kept] = Chat.clans[i];
				Chat.phraseIds[kept] = Chat.phraseIds[i];
				Chat.recentMessages[kept] = Chat.recentMessages[i];
				Chat.times[kept] = Chat.times[i];
			}
			kept++;
		}
		for (int i = kept; i < 100; i++) {
			Chat.types[i] = 0;
			Chat.names[i] = null;
			Chat.messages[i] = null;
			Chat.clans[i] = null;
			Chat.phraseIds[i] = 0;
			Chat.recentMessages[i] = 0L;
			Chat.times[i] = 0L;
		}
		Chat.size = kept;
		if (removed > 0) {
			Chat.transmitAt = InterfaceList.transmitTimer;
		}
		if (tab == ChatTab.ALL || tab == ChatTab.PRIVATE) {
			Chat.clearPrivateSender();
		}
		return removed;
	}

	private ChatHistoryConfig config() {
		return configManager == null ? null : configManager.getConfig(ChatHistoryConfig.class);
	}

	private static String text(JagString value) {
		return value == null ? null : value.toString();
	}

	/** Clears the shared RT4 chat arrays; for --chat-history-test only. */
	public static void resetChatStateForTest() {
		for (int i = 0; i < 100; i++) {
			Chat.types[i] = 0;
			Chat.names[i] = null;
			Chat.messages[i] = null;
			Chat.clans[i] = null;
			Chat.phraseIds[i] = 0;
			Chat.recentMessages[i] = 0L;
			Chat.times[i] = 0L;
		}
		Chat.size = 0;
		Chat.clearPrivateSender();
	}

	/** Synthetic check for --chat-history-test. */
	public static String chatHistoryTestSummary() {
		resetChatStateForTest();
		final boolean types = isRetained(ChatMessageType.PRIVATECHATOUT)
			&& isRetained(ChatMessageType.PRIVATECHAT)
			&& isRetained(ChatMessageType.MODPRIVATECHAT)
			&& isRetained(ChatMessageType.PUBLICCHAT)
			&& isRetained(ChatMessageType.MODCHAT)
			&& isRetained(ChatMessageType.FRIENDSCHAT)
			&& isRetained(ChatMessageType.CLAN_CHAT)
			&& isRetained(ChatMessageType.CLAN_MESSAGE)
			&& isRetained(ChatMessageType.CLAN_GUEST_CHAT)
			&& isRetained(ChatMessageType.CLAN_GUEST_MESSAGE)
			&& isRetained(ChatMessageType.CLAN_GIM_CHAT)
			&& isRetained(ChatMessageType.CLAN_GIM_MESSAGE)
			&& isRetained(ChatMessageType.CONSOLE)
			&& !isRetained(ChatMessageType.GAMEMESSAGE)
			&& !isRetained(ChatMessageType.ENGINE)
			&& !isRetained(ChatMessageType.LOGINLOGOUTNOTIFICATION)
			&& !isRetained(ChatMessageType.UNKNOWN);
		final boolean welcome = isWelcome(ChatMessageType.GAMEMESSAGE, "Welcome to 2009scape.")
			&& isWelcome(ChatMessageType.WELCOME, "Welcome to Old School RuneScape.")
			&& isWelcome(ChatMessageType.GAMEMESSAGE, "welcome to runescape")
			&& !isWelcome(ChatMessageType.GAMEMESSAGE, "Welcome to the Grand Exchange.")
			&& !isWelcome(ChatMessageType.PUBLICCHAT, "Welcome to 2009scape.")
			&& !isWelcome(ChatMessageType.GAMEMESSAGE, null);

		final Deque<Entry> queue = new ArrayDeque<>();
		for (int i = 0; i < 105; i++) {
			offer(queue, new Entry(2, "Player", "line " + i, "", 1000 + i));
		}
		final boolean cap = queue.size() == MAX_HISTORY && "line 5".equals(queue.peekFirst().message)
			&& "line 104".equals(queue.peekLast().message);

		final Deque<Entry> replay = new ArrayDeque<>();
		offer(replay, new Entry(2, "Alice", "public line", "", 1700000100L));
		offer(replay, new Entry(3, "Bob", "private line", "", 1700000101L));
		offer(replay, new Entry(9, "Carol", "clan line", "Clan", 1700000102L));
		final int restored = replayIntoChat(replay);
		final boolean replayOk = restored == 3 && Chat.size == 3
			&& Chat.types[0] == 9 && Chat.types[1] == 3 && Chat.types[2] == 2
			&& "Carol".equals(Chat.names[0].toString())
			&& "Clan".equals(Chat.clans[0].toString())
			&& "private line".equals(Chat.messages[1].toString())
			&& Chat.times[2] == 1700000100L
			&& "Bob".equals(Chat.lastPrivateSender);

		final Deque<Entry> clearQueue = new ArrayDeque<>(replay);
		clearQueue(clearQueue, ChatTab.PUBLIC);
		final boolean queueClearOk = clearQueue.size() == 2 && clearQueue.peekFirst().rawType == 3
			&& clearQueue.peekLast().rawType == 9;
		clearQueue(clearQueue, ChatTab.ALL);
		final boolean queueAll = clearQueue.isEmpty();

		final int privateCleared = clearChatLines(ChatTab.PRIVATE);
		final boolean lineClear = privateCleared == 1 && Chat.size == 2 && Chat.types[0] == 9
			&& Chat.types[1] == 2 && Chat.lastPrivateSender.isEmpty();
		final int publicCleared = clearChatLines(ChatTab.PUBLIC);
		final int restCleared = clearChatLines(ChatTab.ALL);
		final boolean clearOk = lineClear && publicCleared == 1 && restCleared == 1 && Chat.size == 0;

		final boolean labels = "Clear history".equals(clearLabel(ChatTab.ALL))
			&& "Public: Clear history".equals(clearLabel(ChatTab.PUBLIC))
			&& "Assist: Clear history".equals(clearLabel(ChatTab.ASSIST))
			&& tabForMenuEntry(9, CHATBOX_INTERFACE << 16 | 8, "Public") == ChatTab.PUBLIC
			&& tabForMenuEntry(9, CHATBOX_INTERFACE << 16 | 8, "All") == ChatTab.ALL
			&& tabForMenuEntry(9, CHATBOX_INTERFACE << 16 | 8, "Missing") == null
			&& tabForMenuEntry(41, CHATBOX_INTERFACE << 16, "Public") == null
			&& tabForMenuEntry(9, 137 << 16, "Public") == null;

		final boolean raw = rawType(ChatMessageType.FRIENDSCHAT) == 9
			&& rawType(ChatMessageType.PUBLICCHAT) == 2
			&& rawType(ChatMessageType.PRIVATECHAT) == 3
			&& rawType(ChatMessageType.PRIVATECHATOUT) == 6
			&& rawType(ChatMessageType.CONSOLE) == 99;

		resetChatStateForTest();
		return "types=" + types + " welcome=" + welcome + " cap=" + cap
			+ " replay=" + replayOk + " queueClear=" + (queueClearOk && queueAll)
			+ " clear=" + clearOk + " labels=" + labels + " raw=" + raw;
	}
}
