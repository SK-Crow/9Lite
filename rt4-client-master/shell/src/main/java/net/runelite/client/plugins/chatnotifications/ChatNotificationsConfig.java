/*
 * 9Lite chat notifications config (not RuneLite code).
 *
 * RuneLite's ChatNotificationsConfig has a switch per chat channel (friends,
 * clan, guest clan) and a "highlight own name" colour. This client has one
 * notification channel and cannot recolour a chat line, so the two cases it can
 * do are the two switches.
 */
package net.runelite.client.plugins.chatnotifications;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ChatNotificationsConfig.GROUP)
public interface ChatNotificationsConfig extends Config {
	String GROUP = "chatnotifications";

	@ConfigItem(
		position = 0,
		keyName = "nameMention",
		name = "Notify on name mention",
		description = "Notify when another player says your name in chat."
	)
	default boolean nameMention() {
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "privateMessage",
		name = "Notify on private message",
		description = "Notify when a private message arrives."
	)
	default boolean privateMessage() {
		return true;
	}
}
