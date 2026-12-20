/*
 * 9Lite Warriors' Guild config (not RuneLite code).
 */
package net.runelite.client.plugins.warriorsguild;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(WarriorsGuildConfig.GROUP)
public interface WarriorsGuildConfig extends Config {
	String GROUP = "warriorsguild";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Warriors' Guild token, animated armour and defender panel over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showTokens",
		name = "Show tokens",
		description = "Show carried, bank and unclaimed Warrior Guild tokens."
	)
	default boolean showTokens() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showWave",
		name = "Show animated armour wave",
		description = "Show the current animated armour and the next complete set in your backpack."
	)
	default boolean showWave() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showDefenders",
		name = "Show defenders",
		description = "Show owned Bronze to Rune defenders and the next defender drop."
	)
	default boolean showDefenders() {
		return true;
	}
}
