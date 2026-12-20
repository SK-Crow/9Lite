/*
 * 9Lite bank organizer config (not RuneLite code).
 *
 * Auto Sort is on by default. Once the player presses Sort, each new item
 * added to the bank is inserted into its sorted tab and position without
 * pressing Sort again. Pressing Unsort stops Auto Sort until Sort is pressed
 * again.
 */
package net.runelite.client.plugins.bankorganizer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BankOrganizerConfig.GROUP)
public interface BankOrganizerConfig extends Config {
	String GROUP = "bankorganizer";

	@ConfigItem(
		position = 0,
		keyName = "autoSort",
		name = "Auto Sort",
		description = "After you press Sort once, keep putting new bank items into their correct sorted tab and place automatically."
	)
	default boolean autoSort() {
		return true;
	}
}
