/*
 * 9Lite menu entry swapper config (not RuneLite code).
 *
 * RuneLite keeps one boolean per swap ("Bank", "Trade", "Pickpocket" ...) plus a
 * free text list for custom swaps. 9Lite has no per-entry reordering menu, so
 * the free text list is the whole feature: the options it names are the ones a
 * left click runs when they are on the menu.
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
		description = "Comma separated menu options that should become the left-click action when they are on the menu, for example Bank,Trade,Pick-up. Walk here is never swapped."
	)
	default String leftClickOptions() {
		return "Bank,Trade";
	}
}
