/*
 * 9Lite item charges config (not RuneLite code).
 *
 * RuneLite's ItemChargeConfig is the reference. The two warning colours and the
 * two warning counts are RuneLite's own (red at one charge, yellow at two), and
 * its "Infoboxes" option is here as well. RuneLite defaults that option to off
 * because it also writes charges into the item's own count; this client has only
 * the infobox, so it defaults to on - with it off there would be nothing to see.
 *
 * RuneLite's per-item toggles and its notification options are not ported: they
 * cover items 2009scape does not have, and this plugin has no notifier yet.
 */
package net.runelite.client.plugins.itemcharges;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ItemChargesConfig.GROUP)
public interface ItemChargesConfig extends Config
{
	String GROUP = "itemcharges";

	@ConfigItem(
		position = 1,
		keyName = "showInfoboxes",
		name = "Infoboxes",
		description = "Show an infobox with remaining charges for the charged items you carry or wear."
	)
	default boolean showInfoboxes()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "veryLowWarningColor",
		name = "Very low warning",
		description = "The colour of the charges when they are very low."
	)
	default Color veryLowWarningColor()
	{
		return Color.RED;
	}

	@ConfigItem(
		position = 3,
		keyName = "lowWarningColor",
		name = "Low warning",
		description = "The colour of the charges when they are low."
	)
	default Color lowWarningolor()
	{
		return Color.YELLOW;
	}

	@ConfigItem(
		position = 4,
		keyName = "veryLowWarning",
		name = "Very low warning",
		description = "The charge count for the very low warning colour."
	)
	default int veryLowWarning()
	{
		return 1;
	}

	@ConfigItem(
		position = 5,
		keyName = "lowWarning",
		name = "Low warning",
		description = "The charge count for the low warning colour."
	)
	default int lowWarning()
	{
		return 2;
	}
}
