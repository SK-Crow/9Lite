/*
 * 9Lite Mage Training Arena config (not RuneLite code).
 */
package net.runelite.client.plugins.magetraining;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(MageTrainingConfig.GROUP)
public interface MageTrainingConfig extends Config {
	String GROUP = "magetraining";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Mage Training Arena room points, next reward and gear panel over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showPoints",
		name = "Show Pizazz points",
		description = "Show points earned in each of the four rooms."
	)
	default boolean showPoints() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showRewards",
		name = "Show next reward",
		description = "Show progress toward the closest unowned Infinity robes, master wand or Mage's book reward."
	)
	default boolean showRewards() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showGear",
		name = "Show reward gear",
		description = "Show owned Infinity robes, master wand and Mage's book."
	)
	default boolean showGear() {
		return true;
	}
}
