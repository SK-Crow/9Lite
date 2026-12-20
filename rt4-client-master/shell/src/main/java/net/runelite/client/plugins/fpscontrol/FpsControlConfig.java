/*
 * 9Lite FPS Control config (not RuneLite code).
 *
 * Defaults and keys follow RuneLite's fpscontrol group.
 */
package net.runelite.client.plugins.fpscontrol;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(FpsControlConfig.GROUP)
public interface FpsControlConfig extends Config {
	String GROUP = "fpscontrol";

	@ConfigItem(
		position = 1,
		keyName = "limitFps",
		name = "Limit global FPS",
		description = "Global FPS limit in effect regardless of whether the window is in focus or not."
	)
	default boolean limitFps() {
		return false;
	}

	@Range(min = 1, max = 360)
	@ConfigItem(
		position = 2,
		keyName = "maxFps",
		name = "Global FPS target",
		description = "Desired max global frames per second."
	)
	default int maxFps() {
		return 50;
	}

	@ConfigItem(
		position = 3,
		keyName = "limitFpsUnfocused",
		name = "Limit FPS unfocused",
		description = "FPS limit while the window is out of focus."
	)
	default boolean limitFpsUnfocused() {
		return false;
	}

	@Range(min = 1, max = 360)
	@ConfigItem(
		position = 4,
		keyName = "maxFpsUnfocused",
		name = "Unfocused FPS target",
		description = "Desired max frames per second for the unfocused window."
	)
	default int maxFpsUnfocused() {
		return 50;
	}

	@ConfigItem(
		position = 5,
		keyName = "drawFps",
		name = "Draw FPS indicator",
		description = "Show a number in the corner for the current FPS."
	)
	default boolean drawFps() {
		return true;
	}
}
