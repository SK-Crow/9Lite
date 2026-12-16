/*
 * 9Lite bank value config (not RuneLite code).
 *
 * RuneLite's BankConfig is the naming reference for the three value options,
 * so the keys and defaults match it. Only the options this client can show are
 * here; the bank right-click, seed vault, bank pin and search shortcut options
 * belong to RuneLite's OSRS bank hooks and are not part of the requested set.
 */
package net.runelite.client.plugins.bankvalue;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BankValueConfig.GROUP)
public interface BankValueConfig extends Config {
	String GROUP = "bank";

	@ConfigItem(
		keyName = "showGE",
		name = "Show Grand Exchange price",
		description = "Show Grand Exchange price total (GE).",
		position = 1
	)
	default boolean showGE() {
		return true;
	}

	@ConfigItem(
		keyName = "showHA",
		name = "Show high alchemy price",
		description = "Show high alchemy price total (HA).",
		position = 2
	)
	default boolean showHA() {
		return false;
	}

	@ConfigItem(
		keyName = "showExact",
		name = "Show exact bank value",
		description = "Show exact bank value.",
		position = 3
	)
	default boolean showExact() {
		return false;
	}
}
