package rt4;

import org.openrs2.deob.annotation.OriginalMember;

import java.math.BigInteger;

public class GlobalConfig {
	// Jagex's RSA key:
	// public static final BigInteger RSA_MODULUS = new BigInteger("7162900525229798032761816791230527296329313291232324290237849263501208207972894053929065636522363163621000728841182238772712427862772219676577293600221789");
	// public static final BigInteger RSA_EXPONENT = new BigInteger("58778699976184461502525193738213253649000149147835990136706041084440742975821");

	//region 2009scape-compatibility Configuration
	@OriginalMember(owner = "client!um", name = "V", descriptor = "Ljava/math/BigInteger;")
	public static final BigInteger RSA_MODULUS = new BigInteger("96982303379631821170939875058071478695026608406924780574168393250855797534862289546229721580153879336741968220328805101128831071152160922518190059946555203865621183480223212969502122536662721687753974815205744569357388338433981424032996046420057284324856368815997832596174397728134370577184183004453899764051");

	@OriginalMember(owner = "client!gm", name = "X", descriptor = "Ljava/math/BigInteger;")
	public static final BigInteger RSA_EXPONENT = new BigInteger("65537");

	public static String EXTENDED_CONFIG_PATH = "config.json";

	// Server IP
	public static String DEFAULT_HOSTNAME = "test.2009scape.org";

	// Jagex had this at 40000+id
	public static int DEFAULT_PORT = 43594;

	// Jagex had this at 50000+id/443
	public static int ALTERNATE_PORT = 43593;

	// If this isn't set, the world server will need to send a default
	public static boolean SELECT_DEFAULT_WORLD = true;

	// Send strings instead of base37 for login/registration packets
	public static boolean LOGIN_USE_STRINGS = true;

	// Send additional information like user/serial/mac address
	public static boolean LOGIN_EXTRA_INFO = true;

	// Send an additional empty CRC for idx28 (not in this revision originally)
	public static boolean LOGIN_FAKE_IDX28 = true;

	// Packet opcode encryption
	public static boolean USE_ISAAC = false;
	//endregion

	// default distance is 28.
	//
	// 9Lite: the draw distance is the far plane the HD renderer projects with,
	// and the distance the fog fades out at. The scene itself is always 104 x 104
	// tiles (13 chunks a side, what the server sends), so 52 tiles is the most
	// that exists in front of the player - wider values only matter for the
	// corners, which are up to 73 tiles away. The GPU plugin sets both of these.
	public static int TILE_DISTANCE = 56;
	public static int VIEW_DISTANCE = TILE_DISTANCE * 128;
	public static float VIEW_FADE_DISTANCE = ((float) TILE_DISTANCE / 28.0f) * 256.0f;

	//region Draw distance and fog (9Lite GPU plugin)
	/**
	 * 9Lite: the culling radius the scene is built with. The vanilla client culls
	 * at the draw distance (56 by default), which is narrower than the 104 x 104
	 * scene it has loaded, so the corners of the loaded scene were never drawn.
	 * 75 tiles covers the whole of it from the middle. Set from the GPU plugin and
	 * read when the scene loads, because the visibility grid is sized then.
	 */
	public static int SCENE_RADIUS = 75;
	/**
	 * 9Lite: true when the GPU plugin's extended draw distance is on. The scene is
	 * then culled at {@link #SCENE_RADIUS} instead of at the draw distance.
	 */
	public static boolean EXTENDED_SCENE = true;
	/**
	 * 9Lite: force the fog off, whatever the in-game brightness and fog option
	 * say. The fog is what hides the edge of the loaded scene; with it off the
	 * whole 104 x 104 scene is drawn at full colour.
	 */
	public static boolean FOG_DISABLED = false;

	/**
	 * 9Lite: sets the draw distance in tiles. The far plane and the fog range are
	 * derived from it, so this also has to refresh the fog that was already
	 * uploaded to the driver.
	 */
	public static void setDrawDistance(int tiles) {
		TILE_DISTANCE = Math.max(25, Math.min(90, tiles));
		VIEW_DISTANCE = TILE_DISTANCE * 128;
		VIEW_FADE_DISTANCE = ((float) TILE_DISTANCE / 28.0f) * 256.0f;
	}

	/** The culling radius the next scene load should use. */
	public static int sceneRadius() {
		if (!GlRenderer.enabled) {
			return 25;
		}
		return EXTENDED_SCENE ? Math.max(SCENE_RADIUS, TILE_DISTANCE) : TILE_DISTANCE;
	}
	//endregion

	public static boolean USE_SHIFT_CLICK = true;
	public static boolean USE_TWEENING = true;
	public static boolean BILINEAR_MINIMAP = true;
	public static boolean MOUSEWHEEL_ZOOM = true;

	//region Text chat (9Lite)
	// 2009scape limits some accounts, and some worlds, to quick chat: Enter then
	// opens the phrase browser instead of a text line. When this is true, 9Lite
	// always offers the text line, so Enter starts typing, a second Enter sends
	// the message and Enter on an empty line closes it again. This is a 9Lite
	// behaviour, not RuneLite's: see the chat opcodes in ScriptRunner.
	public static boolean TEXT_CHAT = true;
	//endregion

	//region Antialiasing (Phase 2)
	// Requested MSAA sample count for HD mode: 0 (off), 2, 4, 8 or 16.
	// GlRenderer clamps this to what the driver grants and falls back to no MSAA.
	public static int MSAA_SAMPLES = 4;
	//endregion

	//region Frame pacing (Phase 2)
	// Render rate: 0 = follow the monitor refresh rate, -1 = uncapped,
	// any other value = that many frames per second.
	public static int FPS_LIMIT = 0;
	// Swap interval 1 (vsync) instead of 0. Only affects HD; SD has no swap.
	public static boolean VSYNC = false;
	//endregion

	//region Resizable SD (Phase 4)
	// When true, SD mode uses a window-filling canvas instead of the classic
	// fixed 765x503 frame. DisplayMode applies it from the client thread.
	public static volatile boolean RESIZABLE_SD = false;
	//endregion

	//region Anisotropic filtering (Phase 2)
	// Requested anisotropy for mipmapped terrain and model textures: 0 (off),
	// 2, 4, 8 or 16. Clamped to GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT; off when
	// GL_EXT_texture_filter_anisotropic is missing. Off is the safe default.
	public static int ANISOTROPIC_FILTERING = 0;
	//endregion

	//region OSRS-style camera (Phase 1)
	// Angles use the client's camera units (2048 = 360 degrees).
	// These mirror RuneLite's Camera plugin (net.runelite.client.plugins.camera):
	// which mouse buttons turn the camera, how far, and whether each axis is
	// inverted. RuneLite applies them through Client.setCameraMouseButtonMask,
	// setCameraSpeed, setInvertYaw and setInvertPitch.
	public static double CAMERA_SPEED = 1.0d;
	public static boolean CAMERA_INVERT_YAW = false;
	public static boolean CAMERA_INVERT_PITCH = false;
	// Right-click moves camera, and the entries that still open the menu.
	public static boolean CAMERA_RIGHT_CLICK_MOVES = false;
	public static boolean CAMERA_RIGHT_CLICK_OBJECTS = true;
	public static boolean CAMERA_RIGHT_CLICK_EXAMINE = false;
	public static boolean CAMERA_RIGHT_CLICK_MENU_BLOCKS = true;
	// Middle-button opens menu (RuneLite's middleClickMenu).
	public static boolean CAMERA_MIDDLE_CLICK_MENU = false;
	// When true, arrow keys only use the smooth frame-time path in GameShell.mainInputLoop.
	public static boolean SMOOTH_KEYBOARD_CAMERA = true;
	public static int CAMERA_MIN_PITCH = 128;
	public static int CAMERA_MAX_PITCH = 512;
	// Camera distance multiplier from scroll-wheel zoom (1.0 = default distance).
	public static double CAMERA_ZOOM_MIN = 0.5;
	public static double CAMERA_ZOOM_MAX = 1.75;
	public static double CAMERA_ZOOM_STEP = 1.15;
	public static double CAMERA_ZOOM_SMOOTHING = 0.35;
	//endregion

	public static int JS5_RESPONSE_TIMEOUT = 5000;

        public static int AUDIO_SAMPLE_RATE = 22050; //default is 22050, buff is 44100

}
