/*
 * 9Lite idle notifier config (not RuneLite code).
 *
 * RuneLite's IdleNotifierConfig has a dozen switches: animation, interaction,
 * movement, logout, six-hour logout, low hitpoints, low prayer, energy, oxygen,
 * special attack. This first slice has the two that this client can see
 * honestly - idle animations and the delay - because a notification here is one
 * on-screen notice, not RuneLite's tray icon. RuneLite types its switches as
 * Notification (on/off plus tray/sound/flash); 9Lite has only the one channel, so
 * they are plain booleans here.
 */
package net.runelite.client.plugins.idlenotifier;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(IdleNotifierConfig.GROUP)
public interface IdleNotifierConfig extends Config
{
	String GROUP = "idlenotifier";

	@ConfigItem(
		position = 1,
		keyName = "animationIdle",
		name = "Idle animation notifications",
		description = "Configures if idle animation notifications are enabled."
	)
	default boolean animationIdle()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "idleNotificationDelay",
		name = "Idle notification delay",
		description = "The notification delay after the player is idle, in milliseconds."
	)
	@Units(Units.MILLISECONDS)
	@Range(min = 1000, max = 600000)
	default int idleNotificationDelay()
	{
		return 5000;
	}
}
