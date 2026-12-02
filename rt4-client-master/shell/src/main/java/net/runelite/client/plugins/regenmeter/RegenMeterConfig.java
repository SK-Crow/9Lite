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
 * - "Hitpoint notification": it needs a notification system and defaults to 0
 *   (off) in RuneLite anyway.
 */
package net.runelite.client.plugins.regenmeter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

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
}
