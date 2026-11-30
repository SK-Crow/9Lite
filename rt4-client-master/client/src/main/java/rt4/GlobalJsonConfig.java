package rt4;

import com.google.gson.Gson;

import java.io.FileReader;

public class GlobalJsonConfig {
	public static GlobalJsonConfig instance = null;

	public static void load(String path) {
		Gson gson = new Gson();

		try {
			instance = gson.fromJson(new FileReader(path), GlobalJsonConfig.class);
		} catch (Exception ex) {
			System.err.println("No config.json file, using defaults");
		}
	}

	// ----

	String ip_management;
	String ip_address;
	int world;
	int server_port;
	int wl_port;
	int js5_port;
	boolean mouseWheelZoom = GlobalConfig.MOUSEWHEEL_ZOOM;
	/** Offer a text chat line even when the game limits the account to quick chat. */
	boolean textChat = GlobalConfig.TEXT_CHAT;
	// RuneLite Camera plugin settings, see GlobalConfig.
	double cameraSpeed = GlobalConfig.CAMERA_SPEED;
	boolean invertYaw = GlobalConfig.CAMERA_INVERT_YAW;
	boolean invertPitch = GlobalConfig.CAMERA_INVERT_PITCH;
	boolean rightClickMovesCamera = GlobalConfig.CAMERA_RIGHT_CLICK_MOVES;
	boolean rightClickObjects = GlobalConfig.CAMERA_RIGHT_CLICK_OBJECTS;
	boolean rightClickExamine = GlobalConfig.CAMERA_RIGHT_CLICK_EXAMINE;
	boolean rightClickMenuBlocksCamera = GlobalConfig.CAMERA_RIGHT_CLICK_MENU_BLOCKS;
	boolean middleClickMenu = GlobalConfig.CAMERA_MIDDLE_CLICK_MENU;
	int cameraMaxPitch = GlobalConfig.CAMERA_MAX_PITCH;
	double cameraZoomMin = GlobalConfig.CAMERA_ZOOM_MIN;
	double cameraZoomMax = GlobalConfig.CAMERA_ZOOM_MAX;
	double cameraZoomStep = GlobalConfig.CAMERA_ZOOM_STEP;
	double cameraZoomSmoothing = GlobalConfig.CAMERA_ZOOM_SMOOTHING;
	int msaaSamples = GlobalConfig.MSAA_SAMPLES;
	int anisotropicFiltering = GlobalConfig.ANISOTROPIC_FILTERING;
	int fpsLimit = GlobalConfig.FPS_LIMIT;
	boolean vsync = GlobalConfig.VSYNC;
	/** Load the 2009scape plugin folder. 9Lite is replacing those plugins with its own. */
	public boolean loadPlugins = true;
	public String pluginsFolder = "plugins";
}
