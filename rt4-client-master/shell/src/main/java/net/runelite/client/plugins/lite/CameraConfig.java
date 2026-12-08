package net.runelite.client.plugins.lite;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

/**
 * The mouse options are RuneLite's Camera plugin ones, with the same names,
 * descriptions and defaults (net.runelite.client.plugins.camera.CameraConfig).
 * RuneLite hands them to the client through Client.setCameraMouseButtonMask,
 * setCameraSpeed, setInvertYaw and setInvertPitch; 9Lite does the same through
 * rt4.GlobalConfig.
 */
@ConfigGroup("camera")
public interface CameraConfig extends Config {
	@ConfigSection(name = "Mouse settings", description = "Mouse settings.", position = 10)
	String mouseSettingsSection = "mouseSettings";

	@ConfigItem(keyName = "cameraSpeed", name = "Camera speed", description = "Speed which the camera moves from input.", position = 7)
	default double cameraSpeed() {
		return 1.0d;
	}

	@ConfigItem(keyName = "invertYaw", name = "Invert yaw", description = "Makes moving the camera horizontally with the mouse backwards.", position = 12, section = mouseSettingsSection)
	default boolean invertYaw() {
		return false;
	}

	@ConfigItem(keyName = "invertPitch", name = "Invert pitch", description = "Makes moving the camera vertically with the mouse backwards.", position = 13, section = mouseSettingsSection)
	default boolean invertPitch() {
		return false;
	}

	@ConfigItem(keyName = "rightClickMovesCamera", name = "Right-click moves camera", description = "Remaps right-click to middle mouse click.", position = 7, section = mouseSettingsSection)
	default boolean rightClickMovesCamera() {
		return false;
	}

	@ConfigItem(keyName = "rightClickObjects", name = "Right-click objects", description = "Right-clicking objects opens the menu when 'Right-click moves camera' is on.", position = 8, section = mouseSettingsSection)
	default boolean rightClickObjects() {
		return true;
	}

	@ConfigItem(keyName = "rightClickExamine", name = "Right-click examine", description = "Right-clicking examinable objects opens the menu when 'Right-click moves camera' is on.", position = 9, section = mouseSettingsSection)
	default boolean rightClickExamine() {
		return false;
	}

	@ConfigItem(keyName = "rightClickMenuBlocksCamera", name = "Right-click menu blocks camera", description = "Prevents camera movement when 'Right-click moves camera' is on and the right-click menu is opened due to either 'Right-click objects' or 'Right-click examine' being on.", position = 10, section = mouseSettingsSection)
	default boolean rightClickMenuBlocksCamera() {
		return true;
	}

	@ConfigItem(keyName = "middleClickMenu", name = "Middle-button opens menu", description = "Remaps middle mouse click to right-click.", position = 11, section = mouseSettingsSection)
	default boolean middleClickMenu() {
		return false;
	}
	// endregion

	// region wheel zoom (9Lite)
	@ConfigItem(keyName = "mouseWheelZoom", name = "Mouse wheel zoom", description = "Zoom the camera with the mouse wheel over the game view.", position = 20)
	default boolean mouseWheelZoom() {
		return true;
	}

	// The range is twice 9Lite's first one (50% to 175%), so the wheel reaches as
	// far in and as far out again as it used to. Past VIEW_DISTANCE - 2 *
	// VIEW_FADE_DISTANCE the camera cannot see the player any more, so
	// Camera.calculateRenderPosition stops it there whatever the setting says.
	@ConfigItem(keyName = "zoomMinPercent", name = "Closest zoom %", description = "Closest camera distance, as a percentage of the default.", position = 21)
	default int zoomMinPercent() {
		return 25;
	}

	@ConfigItem(keyName = "zoomMaxPercent", name = "Furthest zoom %", description = "Furthest camera distance, as a percentage of the default.", position = 22)
	default int zoomMaxPercent() {
		return 350;
	}

	@ConfigItem(keyName = "zoomStepPercent", name = "Zoom step %", description = "How much one wheel notch zooms.", position = 23)
	default int zoomStepPercent() {
		return 15;
	}

	@ConfigItem(keyName = "zoomSmoothingPercent", name = "Zoom smoothing %", description = "How quickly the camera settles on a new zoom level.", position = 24)
	default int zoomSmoothingPercent() {
		return 35;
	}

	@ConfigItem(keyName = "minPitch", name = "Minimum pitch", description = "Lowest camera pitch (128 = level, 512 = top down).", position = 25)
	default int minPitch() {
		return 128;
	}

	@ConfigItem(keyName = "maxPitch", name = "Maximum pitch", description = "Highest camera pitch (128 = level, 512 = top down).", position = 26)
	default int maxPitch() {
		return 512;
	}
	// endregion
}
