/*
 * 9Lite Tormented Demons config (not RuneLite code).
 */
package net.runelite.client.plugins.torment;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(TormentedDemonsConfig.GROUP)
public interface TormentedDemonsConfig extends Config {
	String GROUP = "torment";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Tormented Demons protection, shield and prayer status over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showGear",
		name = "Show dragon gear",
		description = "Show owned Dragon claws and Dragon platebody pieces in the overlay."
	)
	default boolean showGear() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showShield",
		name = "Show shield state",
		description = "Show whether the fire shield is active or weakened by Darklight or holy water."
	)
	default boolean showShield() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showPrayer",
		name = "Show prayer warning",
		description = "Show low prayer and prayer-drain warnings in the overlay."
	)
	default boolean showPrayer() {
		return true;
	}
}
