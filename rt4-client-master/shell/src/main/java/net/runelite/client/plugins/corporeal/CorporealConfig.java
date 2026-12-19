/*
 * 9Lite Corporeal Beast config (not RuneLite code).
 */
package net.runelite.client.plugins.corporeal;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(CorporealConfig.GROUP)
public interface CorporealConfig extends Config {
	String GROUP = "corp";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Corporeal Beast respawn, stomp and dark core warnings over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showSpiritShields",
		name = "Show spirit shields",
		description = "Show the owned and missing pieces for each spirit shield in the overlay."
	)
	default boolean showSpiritShields() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showRespawn",
		name = "Show respawn timer",
		description = "Show the respawn countdown after the Corporeal Beast dies."
	)
	default boolean showRespawn() {
		return true;
	}
}
