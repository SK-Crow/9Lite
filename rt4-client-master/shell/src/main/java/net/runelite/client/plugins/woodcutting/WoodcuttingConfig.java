/*
 * 9Lite woodcutting config (not RuneLite code).
 *
 * RuneLite's WoodcuttingConfig is the behavioural reference, reduced to the
 * options this client can honour: the session timeout, the session overlay, the
 * bird-nest notification and the stump respawn timer overlay. The timers are
 * measured from the tree's own loc change (step 61 and 665). RuneLite's redwood
 * highlighting and the whole Forestry section are left out because 2009scape
 * has no redwood trees or Forestry. The nest notification is here as a switch
 * rather than RuneLite's Notification object (off, tray, sound, flash): 9Lite
 * has one channel, the on-screen notice, so there is nothing to choose.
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

	@ConfigItem(
		position = 6,
		keyName = "showRespawnTimers",
		name = "Show respawn timers",
		description = "Configures whether to display the respawn timer overlay."
	)
	default boolean showRespawnTimers()
	{
		return true;
	}
}
