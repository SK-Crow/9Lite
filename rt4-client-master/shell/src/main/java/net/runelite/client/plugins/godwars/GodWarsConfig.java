/*
 * 9Lite God Wars config (not RuneLite code).
 */
package net.runelite.client.plugins.godwars;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(GodWarsConfig.GROUP)
public interface GodWarsConfig extends Config {
	String GROUP = "godwars";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the God Wars kill counts, protection and altar status over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showProtection",
		name = "Show protection",
		description = "Show which god items you wear in the overlay."
	)
	default boolean showProtection() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showAltar",
		name = "Show altar timer",
		description = "Show the altar recharge cooldown in the overlay."
	)
	default boolean showAltar() {
		return true;
	}
}
