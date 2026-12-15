/*
 * 9Lite regeneration meter config (not RuneLite code).
 *
 * RuneLite's RegenMeterConfig, cut down to what this client can answer. "Show
 * hitpoints regen" is its showHitpoints and "Show at full hitpoints" its
 * showWhenNoChange, same keys, names and defaults.
 *
 * Not offered:
 * - "Show spec. attack regen": RuneLite draws a ring around the special attack
 *   orb, and the 2009 client has neither the orb nor a special-energy value it
 *   can read - its special attack bar only reports "on or off".
 *
 * "Hitpoint notification" is offered: it posts the same message through the
 * shell's notification event, and defaults to 0 (off) as in RuneLite.
 */
package net.runelite.client.plugins.regenmeter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(RegenMeterConfig.GROUP)
public interface RegenMeterConfig extends Config
{
	String GROUP = "regenmeter";

	@ConfigItem(
		position = 1,
		keyName = "showHitpoints",
		name = "Show hitpoints regen",
		description = "Show a bar for the hitpoints regeneration timer."
	)
	default boolean showHitpoints()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showWhenNoChange",
		name = "Show at full hitpoints",
		description = "Always show the hitpoints regen bar, even if there will be no stat change."
	)
	default boolean showWhenNoChange()
	{
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "notifyBeforeHpRegenDuration",
		name = "Hitpoint notification",
		description = "Notify approximately when your next hitpoint is about to regen. A value of 0 will disable notification."
	)
	@Units(Units.SECONDS)
	default int getNotifyBeforeHpRegenSeconds()
	{
		return 0;
	}
}
