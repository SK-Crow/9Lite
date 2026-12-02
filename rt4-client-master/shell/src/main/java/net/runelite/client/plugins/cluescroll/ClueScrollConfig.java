/*
 * 9Lite clue scroll config (not RuneLite code).
 *
 * RuneLite's ClueScrollConfig (group `cluescrolls`) offers "Display hint arrows"
 * and "Identify". The arrow is here under the same key and name; "Identify" - a
 * menu entry that shows the clue's level - is not, because this client's menus are
 * rebuilt every cycle from the client's own entries and the shell has no way to
 * add an entry to them.
 */
package net.runelite.client.plugins.cluescroll;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ClueScrollConfig.GROUP)
public interface ClueScrollConfig extends Config
{
	String GROUP = "cluescrolls";

	@ConfigItem(
		position = 1,
		keyName = "displayHintArrows",
		name = "Display hint arrows",
		description = "Show an arrow pointing towards where the clue is answered."
	)
	default boolean displayHintArrows()
	{
		return true;
	}
}
