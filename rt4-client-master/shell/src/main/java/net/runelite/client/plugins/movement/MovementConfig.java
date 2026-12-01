/*
 * 9Lite movement config (not RuneLite code).
 *
 * RuneLite's plugin-hub "WASD Movement" plugin is the behavioural reference.
 * Its option set is not copied; 9Lite offers the keys and the one choice that
 * changes what they do.
 *
 * With diagonal movement off, only the dominant axis of a key combination is
 * walked (W with D held still walks straight); with it on, both are kept and
 * the player walks diagonally.
 *
 * Note that RuneLite's Key Remapping plugin maps WASD to camera rotation, and
 * 9Lite ships it on. While this plugin is enabled it takes the keys first, so
 * WASD walks and the camera is turned with the arrow keys, the middle mouse
 * button or the wheel, exactly as it is when RuneLite's hub plugin takes them.
 */
package net.runelite.client.plugins.movement;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(MovementConfig.GROUP)
public interface MovementConfig extends Config
{
	String GROUP = "movement";

	@ConfigItem(
		keyName = "diagonalMovement",
		name = "Diagonal movement",
		description = "Walk diagonally when two movement keys are held together.",
		position = 1
	)
	default boolean diagonalMovement()
	{
		return false;
	}
}
