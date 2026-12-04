/*
 * 9Lite menu entry swapper config (not RuneLite code).
 *
 * RuneLite keeps one boolean per swap ("Bank", "Trade", "Pickpocket" ...) plus a
 * free text list for custom swaps. 9Lite has no per-entry reordering menu, so
 * the free text list is the whole feature: the options it names are the ones a
 * left click runs when they are on the menu.
 *
 * The default covers the three everyday swaps: the bank booth, the trade and the
 * shop's "Use-quickly". Option text comes from the cache, so it is matched as the
 * client spells it, case-insensitively and with a hyphen read as a space. That is
 * why the trade is spelled "Trade with" and not RuneLite's "Trade": the client's
 * option text for another player is "Trade with", and matching is exact (step 205).
 *
 * The comment belongs up here rather than inside the method: `tools/gen_settings.py`
 * reads the default from the text straight after the annotation, so a comment
 * between the signature and the `return` hides the setting from `docs/SETTINGS.md`.
 */
package net.runelite.client.plugins.menuentryswapper;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("menuentryswapper")
public interface MenuEntrySwapperConfig extends Config {
	@ConfigItem(
		position = 0,
		keyName = "leftClickOptions",
		name = "Left-click options",
		description = "Comma separated menu options that should become the left-click action when they are on the menu, for example Bank,Trade with,Use-quickly. Walk here is never swapped."
	)
	default String leftClickOptions() {
		return "Bank,Trade with,Use-quickly";
	}
}
