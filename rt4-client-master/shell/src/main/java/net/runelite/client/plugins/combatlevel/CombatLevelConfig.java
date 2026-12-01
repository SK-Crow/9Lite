/*
 * 9Lite combat level config (not RuneLite code).
 *
 * RuneLite's CombatLevelConfig is a single switch: show the player level in the
 * toolbar. The target level goes with it here, so there is one switch for each.
 */
package net.runelite.client.plugins.combatlevel;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("combatlevel")
public interface CombatLevelConfig extends Config {
	@ConfigItem(position = 0, keyName = "showOwn", name = "Show your combat level", description = "Draw your own combat level in the game view.")
	default boolean showOwn() {
		return true;
	}

	@ConfigItem(position = 1, keyName = "showTarget", name = "Show the target's combat level", description = "Draw the combat level of the NPC under the cursor.")
	default boolean showTarget() {
		return true;
	}
}
