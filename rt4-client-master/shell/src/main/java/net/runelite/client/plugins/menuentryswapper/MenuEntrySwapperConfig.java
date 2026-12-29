/*
 * 9Lite menu entry swapper config (not RuneLite code).
 *
 * RuneLite keeps one boolean per swap ("Bank", "Trade", "Pickpocket" ...) plus a
 * free text list for custom swaps. 9Lite has the free text list for everything
 * else and checkboxes for the swaps that are on by default, including
 * **Deposit-All**, **Make All**, **Withdraw All**, **Light logs** and
 * **Tan All**. The text list is lowercase tags, one option per comma, and the
 * everyday defaults are Bank, Trade with, Use-quickly and Teleport (the runecrafting
 * essence-mine and abyss NPCs offer Teleport beside Talk-to).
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
		description = "Comma separated menu options that should become the left-click action when they are on the menu, for example Bank,Trade with,Use-quickly,Teleport. Walk here is never swapped."
		) 
	default String leftClickOptions() {
		return "Bank,Trade with,Use-quickly,Teleport";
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
	// Smelting (interface 311) has no All row, so step 703 adds "Smelt All" as
	// the top row and answers the amount box with 100.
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

	// A dialogue line answers the mouse and nothing else, so a quest is a run of
	// clicks on "Click here to continue". This makes Space press that button, and
	// it is pressed once: the key is swallowed, so the game's own scripts never
	// see it as well.
	@ConfigItem(
		position = 5,
		keyName = "spaceContinues",
		name = "Space continues",
		description = "Press Space to continue a chat dialogue, such as a quest's, instead of clicking the line."
	)
	default boolean spaceContinues() {
		return true;
	}

	// A dialogue with options has one button per option, and the mouse picks one.
	// The number keys pick the same buttons, from 1 (the top option) to 5.
	@ConfigItem(
		position = 6,
		keyName = "numberKeys",
		name = "Number keys choose options",
		description = "Press 1 to 5 on a chat dialogue with options to choose the first to fifth option."
	)
	default boolean numberKeys() {
		return true;
	}

	// The make menus (cooking's "How many?", the fletching list, the smithing
	// anvil) answer a click on the option and nothing else. Space does that click
	// for the option under the pointer, through the same path the mouse uses.
	@ConfigItem(
		position = 7,
		keyName = "spaceClicksMenus",
		name = "Space clicks menus",
		description = "Press Space in a make menu (cooking, fletching, smithing and any other interface option) to do what a left click on the thing under the pointer does."
	)
			default boolean spaceClicksMenus() {
		return true;
	}

	// Tanning interface 324 offers Tan 1, Tan 5, Tan 10, Tan X and Tan All for
	// each hide or leather. The top row is Tan 1, so a left click tans one item.
	// This promotes Tan All, matching the option text with or without the item
	// name after it.
	@ConfigItem(
		position = 8,
		keyName = "tanAll",
		name = "Tan All",
		description = "Left-click a leather or hide in the tanning interface to tan all of it, instead of one."
	)
	default boolean tanAll() {
		return true;
	}
}
