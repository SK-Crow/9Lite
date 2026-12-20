/*
 * 9Lite Pest Control config (not RuneLite code).
 */
package net.runelite.client.plugins.pestcontrol;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(PestControlConfig.GROUP)
public interface PestControlConfig extends Config {
	String GROUP = "pestcontrol";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Pest Control portal, spinner, timer and gear panel over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showPortals",
		name = "Show portals",
		description = "Show which portals remain, their health and shield state."
	)
	default boolean showPortals() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showSpinners",
		name = "Show spinners",
		description = "Show how many spinners are alive in the arena."
	)
	default boolean showSpinners() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showTimer",
		name = "Show win timer",
		description = "Show the minutes left on the Pest Control win timer."
	)
	default boolean showTimer() {
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "showGear",
		name = "Show Void Knight gear",
		description = "Show which Void Knight armour pieces and mace are owned."
	)
	default boolean showGear() {
		return true;
	}
}
