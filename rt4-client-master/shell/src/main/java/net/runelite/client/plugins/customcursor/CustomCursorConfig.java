/*
 * 9Lite custom cursor config (not RuneLite code).
 *
 * RuneLite's CustomCursorConfig is a single option, "Cursor", with its own enum
 * of pictures. The key (cursorStyle), the name and the default are kept; the
 * choices are the item icons in CustomCursor.
 */
package net.runelite.client.plugins.customcursor;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(CustomCursorConfig.GROUP)
public interface CustomCursorConfig extends Config
{
	String GROUP = "customcursor";

	@ConfigItem(
		position = 1,
		keyName = "cursorStyle",
		name = "Cursor",
		description = "Replaces the mouse cursor with an item icon."
	)
	default CustomCursor selectedCursor()
	{
		return CustomCursor.NONE;
	}
}
