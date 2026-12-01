/*
 * 9Lite status bars config (not RuneLite code).
 *
 * RuneLite's StatusBarsConfig picks which of its bars are shown and where. 9Lite
 * draws one panel, so the switch is per line.
 */
package net.runelite.client.plugins.statusbars;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("statusbars")
public interface StatusBarsConfig extends Config {
	@ConfigItem(position = 0, keyName = "showHitpoints", name = "Hitpoints", description = "Show current hitpoints over base.")
	default boolean showHitpoints() {
		return true;
	}

	@ConfigItem(position = 1, keyName = "showPrayer", name = "Prayer", description = "Show current prayer points over base.")
	default boolean showPrayer() {
		return true;
	}

	@ConfigItem(position = 2, keyName = "showRunEnergy", name = "Run energy", description = "Show run energy as a percentage.")
	default boolean showRunEnergy() {
		return true;
	}
}
