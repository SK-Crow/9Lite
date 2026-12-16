/*
 * 9Lite chat notifications (not RuneLite code).
 *
 * RuneLite's ChatNotificationsPlugin watches the chat for the player's own name
 * and for private messages, and sends them through its notifier. The same two
 * cases are here: the client posts ChatMessage for every line it adds, so this
 * compares the line against the local player's name and the message type, and
 * posts the notification event the notifier already draws.
 *
 * Only incoming player chat counts: your own messages (the client names the
 * sender) are ignored, or every line you send would notify you.
 */
package net.runelite.client.plugins.chatnotifications;

import java.awt.TrayIcon;
import java.util.Locale;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Chat Notifications",
	description = "Notify when someone says your name or sends you a private message",
	tags = {"chat", "notifications", "private"},
	configName = "chatnotifications",
	// Kept on: useful and silent until used (DEFAULTS_DECISION.md).
	enabledByDefault = true
)
public final class ChatNotificationsPlugin extends Plugin {
	private final ConfigManager configManager;
	private final EventBus eventBus;

	public ChatNotificationsPlugin(ConfigManager configManager, EventBus eventBus) {
		this.configManager = configManager;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp() {
	}

	@Override
	public void shutDown() {
	}

	@Subscribe
	private void onChatMessage(ChatMessage event) {
		final ChatNotificationsConfig config = configManager.getConfig(ChatNotificationsConfig.class);
		final String name = event.getName() == null ? "" : event.getName();
		final String message = event.getMessage() == null ? "" : event.getMessage();
		final ChatMessageType type = event.getType();

		if (type == ChatMessageType.PRIVATECHAT && config.privateMessage()) {
			notify("Private message from " + name + ": " + message);
			return;
		}

		if (!config.nameMention() || PlayerList.self == null) {
			return;
		}
		final String own = PlayerList.self.getName() == null ? "" : PlayerList.self.getName().toString();
		if (own.isEmpty() || name.equalsIgnoreCase(own)) {
			return;
		}
		if (message.toLowerCase(Locale.ROOT).contains(own.toLowerCase(Locale.ROOT))) {
			notify(name + " mentioned you: " + message);
		}
	}

	private void notify(String message) {
		eventBus.post(new NotificationFired(Notification.ON, message, TrayIcon.MessageType.INFO));
	}
}
