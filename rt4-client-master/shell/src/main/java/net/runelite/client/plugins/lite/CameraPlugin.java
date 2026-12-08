package net.runelite.client.plugins.lite;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.Camera;
import rt4.GlobalConfig;

@PluginDescriptor(
	name = "Camera",
	description = "Expands zoom limit, provides vertical camera, and remaps mouse input keys",
	configName = "camera"
)
public final class CameraPlugin extends Plugin implements LiteCompassLook.Handler {
	private final ConfigManager configManager;

	public CameraPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		CameraConfig config = configManager.getConfig(CameraConfig.class);
		// RuneLite CameraPlugin.copyConfigs, in the same order.
		GlobalConfig.CAMERA_RIGHT_CLICK_MOVES = config.rightClickMovesCamera();
		GlobalConfig.CAMERA_RIGHT_CLICK_OBJECTS = config.rightClickObjects();
		GlobalConfig.CAMERA_RIGHT_CLICK_EXAMINE = config.rightClickExamine();
		GlobalConfig.CAMERA_RIGHT_CLICK_MENU_BLOCKS = config.rightClickMenuBlocksCamera();
		GlobalConfig.CAMERA_MIDDLE_CLICK_MENU = config.middleClickMenu();
		GlobalConfig.CAMERA_SPEED = config.cameraSpeed();
		GlobalConfig.CAMERA_INVERT_YAW = config.invertYaw();
		GlobalConfig.CAMERA_INVERT_PITCH = config.invertPitch();
		// 9Lite's own wheel zoom and pitch limits.
		GlobalConfig.MOUSEWHEEL_ZOOM = config.mouseWheelZoom();
		GlobalConfig.CAMERA_ZOOM_MIN = Math.max(10, config.zoomMinPercent()) / 100.0d;
		GlobalConfig.CAMERA_ZOOM_MAX = Math.max(GlobalConfig.CAMERA_ZOOM_MIN + 10, config.zoomMaxPercent()) / 100.0d;
		GlobalConfig.CAMERA_ZOOM_STEP = 1.0d + Math.max(1, config.zoomStepPercent()) / 100.0d;
		GlobalConfig.CAMERA_ZOOM_SMOOTHING = Math.min(100, Math.max(1, config.zoomSmoothingPercent())) / 100.0d;
		GlobalConfig.CAMERA_MIN_PITCH = Math.min(512, Math.max(64, config.minPitch()));
		GlobalConfig.CAMERA_MAX_PITCH = Math.min(512, Math.max(GlobalConfig.CAMERA_MIN_PITCH, config.maxPitch()));
		LiteCompassLook.set(this);
	}

	@Override
	public void shutDown() {
		LiteCompassLook.clear(this);
	}

	/**
	 * A single left click on the minimap's compass: the camera turns to face north,
	 * as it does when the compass is clicked in RuneLite.
	 *
	 * Yaw 0 is north here. The scene is drawn at `yawDrift + yawTarget`
	 * (ScriptRunner.render), the minimap at `compassAngleOffset + yawTarget`, so
	 * zeroing the target is what turns the view; the drift is the client's own idle
	 * sway, up to 40 units either way, and zeroing it too is what makes the view
	 * actually north instead of nearly north. The compass sprite is drawn at
	 * `yawTarget` alone, so the needle points straight up with it.
	 */
	@Override
	public boolean lookNorth() {
		Camera.yawTarget = 0.0d;
		Camera.yawDrift = 0;
		Camera.clampCameraAngle();
		return true;
	}
}
