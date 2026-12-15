/*
 * 9Lite screenshot config (not RuneLite code).
 *
 * RuneLite's ScreenshotConfig switches per event (level up, pet, death, clue,
 * duel) and keeps a folder name. 9Lite has the level-up switch and the hotkey.
 */
package net.runelite.client.plugins.screenshot;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Keybind;

@ConfigGroup("screenshot")
public interface ScreenshotConfig extends Config {
	@ConfigItem(
		position = 0,
		keyName = "levelUp",
		name = "Screenshot on level up",
		description = "Save a screenshot when a skill level goes up, in the Level ups folder."
	)
	default boolean levelUp() {
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "hotkey",
		name = "Screenshot hotkey",
		description = "Press to save a screenshot. Click the field and press a key to set it."
	)
	default Keybind hotkey() {
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		position = 2,
		keyName = "folder",
		name = "Folder",
		description = "Subfolder of the screenshots folder the hotkey saves into. Empty saves at the top level."
	)
	default String folder() {
		return "";
	}

	@ConfigItem(
		position = 3,
		keyName = "notifyWhenTaken",
		name = "Notify when taken",
		description = "Configures whether or not you are notified when a screenshot has been taken."
	)
	default boolean notifyWhenTaken() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "copyToClipboard",
		name = "Copy to clipboard",
		description = "Copies the saved screenshot to clipboard."
	)
	default boolean copyToClipboard() {
		return false;
	}
}
