/*
 * 9Lite idle notifier config (not RuneLite code).
 *
 * RuneLite's IdleNotifierConfig has a dozen switches: animation, interaction,
 * movement, logout, six-hour logout, low hitpoints, low prayer, energy, oxygen,
 * special attack. This client can see idle animations, idle movement, low
 * hitpoints, low prayer and low/high run energy; the other branches need state
 * it does not expose.
 * RuneLite types its switches as Notification (on/off plus tray/sound/flash);
 * 9Lite has only the one on-screen notice channel, so they are plain booleans
 * here.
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

	@ConfigItem(
		position = 3,
		keyName = "movementIdle",
		name = "Idle movement notifications",
		description = "Configures if idle movement notifications are enabled e.g. running, walking."
	)
	default boolean movementIdle()
	{
		return false;
	}

	@ConfigItem(
		position = 4,
		keyName = "hitpointsNotification",
		name = "Hitpoints notification",
		description = "Configures if hitpoints notifications are enabled."
	)
	default boolean hitpointsNotification()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "hitpoints",
		name = "Hitpoints threshold",
		description = "The amount of hitpoints to send a notification at."
	)
	@Range(min = 1)
	default int hitpoints()
	{
		return 1;
	}

	@ConfigItem(
		position = 6,
		keyName = "prayerNotification",
		name = "Prayer notification",
		description = "Configures if prayer notifications are enabled."
	)
	default boolean prayerNotification()
	{
		return false;
	}

	@ConfigItem(
		position = 7,
		keyName = "prayer",
		name = "Prayer threshold",
		description = "The amount of prayer points to send a notification at."
	)
	@Range(min = 1)
	default int prayer()
	{
		return 1;
	}

	@ConfigItem(
		position = 8,
		keyName = "lowEnergyNotification",
		name = "Low energy notification",
		description = "Configures if low energy notifications are enabled."
	)
	default boolean lowEnergyNotification()
	{
		return false;
	}

	@ConfigItem(
		position = 9,
		keyName = "lowEnergy",
		name = "Low energy threshold",
		description = "The amount of energy points remaining to send a notification at."
	)
	@Units(Units.PERCENT)
	@Range(max = 99)
	default int lowEnergy()
	{
		return 0;
	}

	@ConfigItem(
		position = 10,
		keyName = "highEnergyNotification",
		name = "High energy notification",
		description = "Configures if high energy notifications are enabled."
	)
	default boolean highEnergyNotification()
	{
		return false;
	}

	@ConfigItem(
		position = 11,
		keyName = "highEnergy",
		name = "High energy threshold",
		description = "The amount of energy points reached to send a notification."
	)
	@Units(Units.PERCENT)
	@Range(min = 1, max = 100)
	default int highEnergy()
	{
		return 100;
	}
}
