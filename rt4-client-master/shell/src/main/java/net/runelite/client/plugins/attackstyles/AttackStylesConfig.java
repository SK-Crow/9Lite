/*
 * 9Lite Attack Styles config (not RuneLite code).
 *
 * Defaults follow RuneLite's attackIndicator group.
 */
package net.runelite.client.plugins.attackstyles;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(AttackStylesConfig.GROUP)
public interface AttackStylesConfig extends Config {
	String GROUP = "attackIndicator";

	@ConfigItem(
		position = 1,
		keyName = "alwaysShowStyle",
		name = "Always show style",
		description = "Show the current combat style even when it is not a warned skill."
	)
	default boolean alwaysShowStyle() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "warnForDefence",
		name = "Warn for Defence",
		description = "Warn when the selected style trains Defence."
	)
	default boolean warnForDefence() {
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "warnForAttack",
		name = "Warn for Attack",
		description = "Warn when the selected style trains Attack."
	)
	default boolean warnForAttack() {
		return false;
	}

	@ConfigItem(
		position = 4,
		keyName = "warnForStrength",
		name = "Warn for Strength",
		description = "Warn when the selected style trains Strength."
	)
	default boolean warnForStrength() {
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "warnForRanged",
		name = "Warn for Ranged",
		description = "Warn when the selected style trains Ranged."
	)
	default boolean warnForRanged() {
		return false;
	}

	@ConfigItem(
		position = 6,
		keyName = "warnForMagic",
		name = "Warn for Magic",
		description = "Warn when the selected style trains Magic."
	)
	default boolean warnForMagic() {
		return false;
	}

	@ConfigItem(
		position = 7,
		keyName = "showChatWarnings",
		name = "Show chat warnings",
		description = "Add a chat line when the attack style changes to a warned skill."
	)
	default boolean showChatWarnings() {
		return true;
	}
}
