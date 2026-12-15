/*
 * 9Lite combat level config (not RuneLite code).
 *
 * RuneLite's CombatLevelConfig shows the player level, precise decimals and the
 * next-level breakdown. The target level goes with it here, so there is one
 * switch for each.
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

	@ConfigItem(position = 2, keyName = "showPreciseCombatLevel", name = "Show precise combat level", description = "Displays your combat level with accurate decimals.")
	default boolean showPreciseCombatLevel() {
		return false;
	}

	@ConfigItem(position = 3, keyName = "showLevelsUntil", name = "Calculate next level", description = "Mouse over the combat level to calculate what skill levels will increase combat.")
	default boolean showLevelsUntil() {
		return true;
	}

	@ConfigItem(position = 4, keyName = "wildernessAttackLevelRange", name = "Show level range in wilderness", description = "Displays a PvP-world-like attack level range in the wilderness.")
	default boolean wildernessAttackLevelRange() {
		return true;
	}
}
