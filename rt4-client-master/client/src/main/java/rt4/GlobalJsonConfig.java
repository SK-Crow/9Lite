package rt4;

import com.google.gson.Gson;

import java.io.FileReader;

public class GlobalJsonConfig {
	public static GlobalJsonConfig instance = null;

	/**
	 * 9Lite: the host this client is pointed at, for the shell's error messages.
	 * The fields below are package private, and the shell is not in this package.
	 */
	public String host() {
		return ip_management;
	}

	/** The game port, which the update-server port is derived from. */
	public int port() {
		return server_port;
	}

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
	/** Saved camera distance multiplier (Android zoom slider; 1.0 = default). */
	double cameraZoom = GlobalConfig.CAMERA_ZOOM;
	// Android touch settings, see GlobalConfig.
	boolean touchPinchZoom = GlobalConfig.TOUCH_PINCH_ZOOM;
	boolean touchCameraDrag = GlobalConfig.TOUCH_CAMERA_DRAG;
	int touchLongPressMs = GlobalConfig.TOUCH_LONG_PRESS_MS;
	int touchDragDeadzone = GlobalConfig.TOUCH_DRAG_DEADZONE_DP;
	boolean touchTapToDrop = GlobalConfig.TOUCH_TAP_TO_DROP;
	boolean touchSingleTap = GlobalConfig.TOUCH_SINGLE_TAP;
	boolean touchMinimapMap = GlobalConfig.TOUCH_MINIMAP_MAP;
	boolean touchChatThrough = GlobalConfig.TOUCH_CHAT_THROUGH;
	String touchHotkey1 = GlobalConfig.TOUCH_HOTKEY_1;
	String touchHotkey2 = GlobalConfig.TOUCH_HOTKEY_2;
	String touchHotkey3 = GlobalConfig.TOUCH_HOTKEY_3;
	String touchHotkey4 = GlobalConfig.TOUCH_HOTKEY_4;
	String touchHotkey5 = GlobalConfig.TOUCH_HOTKEY_5;
	String touchHotkeyLong1 = GlobalConfig.TOUCH_HOTKEY_LONG_1;
	String touchHotkeyLong2 = GlobalConfig.TOUCH_HOTKEY_LONG_2;
	String touchHotkeyLong3 = GlobalConfig.TOUCH_HOTKEY_LONG_3;
	String touchHotkeyLong4 = GlobalConfig.TOUCH_HOTKEY_LONG_4;
	String touchHotkeyLong5 = GlobalConfig.TOUCH_HOTKEY_LONG_5;
	int msaaSamples = GlobalConfig.MSAA_SAMPLES;
	int anisotropicFiltering = GlobalConfig.ANISOTROPIC_FILTERING;
	int fpsLimit = GlobalConfig.FPS_LIMIT;
	boolean vsync = GlobalConfig.VSYNC;
	/** Fill the window with the software renderer instead of the fixed 765x503 frame. */
	boolean resizableSd = GlobalConfig.RESIZABLE_SD;
	/** Android canvas size in percent of the view while resizable SD is on (50, 75 or 100). */
	int renderScale = GlobalConfig.RENDER_SCALE;
	/**
	 * Load the 2009scape plugin folder. Off by default: 9Lite ships its own
	 * plugins and the stock set is what spammed the game view and fetched
	 * cdn.2009scape.org at startup (docs/QUESTIONS.md #10). A config.json that
	 * asks for them can still turn them on.
	 */
	public boolean loadPlugins = false;
	public String pluginsFolder = "plugins";
}
