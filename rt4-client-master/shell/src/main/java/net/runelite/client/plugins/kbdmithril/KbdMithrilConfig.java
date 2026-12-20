/*
 * 9Lite King Black Dragon / Mithril dragons config (not RuneLite code).
 */
package net.runelite.client.plugins.kbdmithril;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(KbdMithrilConfig.GROUP)
public interface KbdMithrilConfig extends Config {
	String GROUP = "kbdmithril";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the King Black Dragon and Mithril dragon tracker over the game view while in a lair."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showItems",
		name = "Show rare gear",
		description = "Show owned Draconic visages and Dragon full helms."
	)
	default boolean showItems() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showOdds",
		name = "Show drop odds",
		description = "Show the 2009scape drop chances for both lairs."
	)
	default boolean showOdds() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showPresence",
		name = "Show dragons in view",
		description = "Show whether the King Black Dragon and how many Mithril dragons are in the loaded scene."
	)
	default boolean showPresence() {
		return true;
	}
}
