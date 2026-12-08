/*
 * 9Lite menu entry swapper config (not RuneLite code).
 *
 * RuneLite keeps one boolean per swap ("Bank", "Trade", "Pickpocket" ...) plus a
 * free text list for custom swaps. 9Lite has the free text list for everything
 * else and a checkbox for the one swap that is on by default: **Deposit-All**,
 * the bank's deposit button. The text list is lowercase tags, one option per
 * comma, and is empty out of the box.
 *
 * The defaults cover the three everyday swaps: the bank booth, the trade, the
 * shop's "Use-quickly", and Deposit-All. Option text comes from the cache, so it is matched as the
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

	@ConfigItem(
		position = 1,
		keyName = "depositAll",
		name = "Deposit-All",
		description = "Make Deposit-All the left-click action when it is on the menu."
	)
	default boolean depositAll() {
		return true;
	}

	// The smithing menu reads "Make 1 Sword / Make 5 Swords / Make X Swords / Make
	// All Swords", so the left click runs "Make 1" by itself: one bar per click,
	// which is never what anybody wants. Every production menu has that row under
	// its own verb - cooking's is "Cook All", roasting's "Roast All" - so this
	// promotes whichever one the menu offers, and a left click does the batch.
	@ConfigItem(
		position = 2,
		keyName = "makeAll",
		name = "Make All",
		description = "Left-click an item in a production menu (smithing, smelting, cooking, fletching and the rest that offer it) to make, cook or cut all of it, instead of one."
	)
	default boolean makeAll() {
		return true;
	}

	// Bank items offer "Withdraw-1", "Withdraw-5", "Withdraw-10", "Withdraw-All"
	// and "Withdraw-X", and the left click runs "Withdraw-1" - one item per click
	// out of a bank that holds thousands. This promotes "Withdraw-All" instead.
	@ConfigItem(
		position = 3,
		keyName = "withdrawAll",
		name = "Withdraw All",
		description = "Left-click a bank item to withdraw all of it, instead of one."
	)
	default boolean withdrawAll() {
		return true;
	}

	// A log on the ground carries the cache's own options, "Light" among them, and
	// the client puts "Take" on top, so a left click picked the log up. Every log
	// type is covered: the option is "Light" and the item's name ends in "logs".
	@ConfigItem(
		position = 4,
		keyName = "lightLogs",
		name = "Light logs",
		description = "Left-click logs lying on the ground (logs, oak, willow, teak, maple, mahogany, yew, magic and the rest) to light them, instead of picking them up."
	)
	default boolean lightLogs() {
		return true;
	}
}
