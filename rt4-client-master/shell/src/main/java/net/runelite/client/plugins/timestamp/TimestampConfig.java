/*
 * 9Lite Chat Timestamps config (not RuneLite code).
 *
 * Keys, names and descriptions follow RuneLite's timestamp group. RuneLite
 * leaves the two colour methods abstract, so the config manager returns null
 * until a colour is picked; the default methods here return that same null.
 */
package net.runelite.client.plugins.timestamp;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(TimestampConfig.GROUP)
public interface TimestampConfig extends Config {
	String GROUP = "timestamp";

	@ConfigItem(
		keyName = "opaqueTimestamp",
		name = "Timestamps (opaque)",
		position = 1,
		description = "Color of timestamps from the Timestamps plugin (opaque)."
	)
	default Color opaqueTimestamp() {
		return null;
	}

	@ConfigItem(
		keyName = "transparentTimestamp",
		name = "Timestamps (transparent)",
		position = 2,
		description = "Color of timestamps from the Timestamps plugin (transparent)."
	)
	default Color transparentTimestamp() {
		return null;
	}

	@ConfigItem(
		keyName = "format",
		name = "Timestamp format",
		position = 3,
		description = "Customize your timestamp format by using the following characters:<br>"
			+ "'yyyy' : year<br>"
			+ "'MM' : month<br>"
			+ "'dd' : day<br>"
			+ "'HH' : hour in 24 hour format<br>"
			+ "'hh' : hour in 12 hour format<br>"
			+ "'mm' : minute<br>"
			+ "'ss' : second<br>"
			+ "'a'  : AM/PM"
	)
	default String timestampFormat() {
		return "[HH:mm]";
	}
}
