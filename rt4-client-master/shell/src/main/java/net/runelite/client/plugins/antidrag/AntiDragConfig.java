/*
 * 9Lite anti drag config (not RuneLite code).
 *
 * RuneLite's AntiDragConfig, same keys, names and defaults. The delay is in
 * client ticks of 20 ms - RuneLite's unit, and its default is one game tick (30
 * of them, 600 ms) - but this client starts a drag after 5 cycles regardless, so
 * anything below that is the vanilla behaviour.
 */
package net.runelite.client.plugins.antidrag;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(AntiDragConfig.GROUP)
public interface AntiDragConfig extends Config
{
	String GROUP = "antiDrag";

	@ConfigItem(
		position = 1,
		keyName = "dragDelay",
		name = "Drag delay",
		description = "Configures the inventory drag delay in client ticks (20ms)."
	)
	default int dragDelay()
	{
		return 30;
	}

	@ConfigItem(
		position = 2,
		keyName = "onShiftOnly",
		name = "On shift only",
		description = "Configures whether to only adjust the delay while holding shift."
	)
	default boolean onShiftOnly()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "disableOnCtrl",
		name = "Disable on control pressed",
		description = "Configures whether to ignore the delay while holding control."
	)
	default boolean disableOnCtrl()
	{
		return false;
	}
}
