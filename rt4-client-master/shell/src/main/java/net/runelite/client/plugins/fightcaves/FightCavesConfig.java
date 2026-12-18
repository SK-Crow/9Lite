/*
 * 9Lite Fight Caves config (not RuneLite code).
 */
package net.runelite.client.plugins.fightcaves;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(FightCavesConfig.GROUP)
public interface FightCavesConfig extends Config {
	String GROUP = "fightcaves";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show wave overlay",
		description = "Show the current Fight Caves wave and its monsters over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showNextWave",
		name = "Show next wave",
		description = "Show the next wave's monsters in the panel and the overlay."
	)
	default boolean showNextWave() {
		return true;
	}
}
