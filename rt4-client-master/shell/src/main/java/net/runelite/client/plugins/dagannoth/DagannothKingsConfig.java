/*
 * 9Lite Dagannoth Kings config (not RuneLite code).
 */
package net.runelite.client.plugins.dagannoth;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(DagannothKingsConfig.GROUP)
public interface DagannothKingsConfig extends Config {
	String GROUP = "dagannoth";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Dagannoth Kings status, styles, positions and gear over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showRespawns",
		name = "Show respawn timers",
		description = "Show a countdown timer for each dead king in the overlay."
	)
	default boolean showRespawns() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showPositions",
		name = "Show room positions",
		description = "Show which side of the chamber each king is on in the overlay."
	)
	default boolean showPositions() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showGear",
		name = "Show Dagannoth gear",
		description = "Show owned rings and the Dragon axe in the overlay."
	)
	default boolean showGear() {
		return true;
	}
}
