/*
 * 9Lite woodcutting config (not RuneLite code).
 *
 * RuneLite's WoodcuttingConfig is the behavioural reference, reduced to the two
 * options this client can honour: the session timeout and the session overlay.
 * RuneLite also has bird-nest and clue-nest notifications, redwood highlighting,
 * tree respawn timers and the whole Forestry section; this client has no
 * item-sprite drawing and no loc respawn timer from the server (2009scape sends
 * the respawn to the client as a script this protocol does not carry), so those
 * are left out rather than shown doing nothing. The nest notification is here as
 * a switch rather than RuneLite's Notification object (off, tray, sound, flash):
 * 9Lite has one channel, the on-screen notice, so there is nothing to choose.
 */
package net.runelite.client.plugins.woodcutting;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(WoodcuttingConfig.GROUP)
public interface WoodcuttingConfig extends Config
{
	String GROUP = "woodcutting";

	@ConfigItem(
		position = 1,
		keyName = "statTimeout",
		name = "Reset stats",
		description = "Configures the time until statistic is reset. Also configures when tree indicator is hidden."
	)
	@Units(Units.MINUTES)
	default int statTimeout()
	{
		return 5;
	}

	@ConfigItem(
		position = 4,
		keyName = "showWoodcuttingStats",
		name = "Show session stats",
		description = "Configures whether to display woodcutting session stats."
	)
	default boolean showWoodcuttingStats()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "showNestNotification",
		name = "Bird nest notification",
		description = "Configures whether to notify you of a bird nest spawn."
	)
	default boolean showNestNotification()
	{
		return true;
	}
}
