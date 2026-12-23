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
	 * 9Lite: how many 8-tile chunks the scene spans, per side. Vanilla is 13, the
	 * 104 x 104 tiles a 2009scape server streams entities for. Larger values make
	 * the client read the extra chunks around that central area out of its own
	 * cache and draw them too; server coordinates are shifted into the middle.
	 * Odd numbers only, 13 or more. Nothing exists to draw past the central area
	 * on a dynamic (instanced) map, so those always stay 13.
	 */
	public static int SCENE_CHUNKS = 13;

	/** The scene width and length in tiles. */
	public static int sceneTiles() {
		return SCENE_CHUNKS * 8;
	}

	/** Tiles the scene extends past the server's 13 x 13 chunks, on every side. */
	public static int sceneTileOffset() {
		return (sceneTiles() - 104) / 2;
	}

	/**
	 * 9Lite: true once a scene has been built in this session. The scene size
	 * cannot change under a live scene - the terrain, the collision maps and the
	 * tile offset are all built from it, and the entities are placed with the
	 * offset that was in force - so a new value is held until the next login
	 * instead of moving the ground under the player.
	 */
	private static boolean sceneChunksInUse;
	/** The value waiting for the next login, 0 for none. */
	private static int pendingSceneChunks = 0;
	/**
	 * 9Lite: the scene size that was in force before the HD out-of-memory fallback
	 * cut it, 0 for none. The player's setting was not changed, so the next login
	 * builds that size again (see {@link #releaseSceneChunks}).
	 */
	private static int glOomPreviousChunks = 0;
	/**
	 * 9Lite: the chunk count of the scene that is actually built, which can be
	 * smaller than {@link #SCENE_CHUNKS} when the cache has no map data that far
	 * out (see {@link SceneGraph#availableChunks}). 0 before the first scene.
	 * The draw distance and the fog range follow it, so they are clamped to the
	 * world that exists rather than to the world that was asked for.
	 */
	public static int sceneChunksBuilt = 0;

	/**
	 * 9Lite: the largest scene size the Graphics option offers, in chunks - the
	 * ceiling its own {@code @Range(13, 63)} declares. Values that come from the
	 * config file rather than from the spinner are held to it too: a stored 999
	 * asked JS5 for 15,625 regions in step 262, nearly all of which have no map
	 * data, and the cache then clamped the scene to 49 chunks anyway. Holding the
	 * stored value to the declared range keeps the request and the option in step.
	 */
	public static final int MAX_SCENE_CHUNKS = 63;

	/**
	 * The size the client ships with. Never refused, whatever the heap: a default
	 * that a small machine cannot load would be a worse bug than a large scene.
	 */
	public static final int DEFAULT_SCENE_CHUNKS = 17;

	/**
	 * What a scene costs, fitted to the three sizes measured in step 275 (17 chunks
	 * 0.92 GB, 25 chunks 2.36 GB, 51 chunks 5.33 GB): a fixed cost plus about 23 KB
	 * per tile. The fit matches the large sizes, which is what the gate is for, and
	 * over-estimates the small ones (at 13 chunks it predicts 1.65 GB against the
	 * 0.92 GB measured), so it errs towards refusing rather than towards running out
	 * of memory.
	 */
	private static final long SCENE_BYTES_BASE = 1_400_000_000L;
	private static final long SCENE_BYTES_PER_TILE = 23552L;

	/**
	 * The share of the heap a scene may claim. The rest holds models, textures, the
	 * cache and the shell, and the numbers above are RSS rather than live heap, so
	 * this is deliberately well under one.
	 */
	private static final double SCENE_HEAP_SHARE = 0.6;

	/** Estimated bytes for a scene of this many chunks a side. */
	public static long sceneBytes(int chunks) {
		final long tiles = (long) chunks * 8 * chunks * 8;
		return SCENE_BYTES_BASE + tiles * SCENE_BYTES_PER_TILE;
	}

	/**
	 * The largest odd size from 13 up to {@code want} whose estimate fits the heap,
	 * or 0 when not even the floor fits.
	 */
	private static int largestSceneThatFits(int want) {
		final long allowance = (long) (Runtime.getRuntime().maxMemory() * SCENE_HEAP_SHARE);
		for (int chunks = want; chunks >= 13; chunks -= 2) {
			if (sceneBytes(chunks) <= allowance) {
				return chunks;
			}
		}
		return 0;
	}

	private static String gigabytes(long bytes) {
		return String.format(java.util.Locale.ROOT, "%.1f", bytes / 1e9);
	}

	public static void setSceneChunks(int chunks) {
		final int asked = chunks;
		chunks = Math.max(13, Math.min(MAX_SCENE_CHUNKS, chunks));
		if ((chunks & 0x1) == 0) {
			chunks = Math.min(MAX_SCENE_CHUNKS, chunks + 1);
		}
		if (asked != chunks) {
			System.out.println("GPU: scene size " + asked + " -> " + chunks + " chunks (the option offers 13 to "
				+ MAX_SCENE_CHUNKS + ")");
		}
		// 9Lite: a ceiling alone lets a 5 GB scene into a 2 GB heap, which dies as an
		// OutOfMemoryError during the scene build rather than as a setting that was
		// refused. The shipped default is exempt, so this can only ever refuse an
		// extended scene on a machine that cannot hold it.
		if (chunks > DEFAULT_SCENE_CHUNKS) {
			final long allowance = (long) (Runtime.getRuntime().maxMemory() * SCENE_HEAP_SHARE);
			if (sceneBytes(chunks) > allowance) {
				// Never below the shipped default: a small heap is no reason to run a
				// smaller scene than every install runs today.
				final int target = Math.max(largestSceneThatFits(chunks), DEFAULT_SCENE_CHUNKS);
				System.out.println("GPU: scene " + chunks + " chunks needs about " + gigabytes(sceneBytes(chunks))
					+ " GB, this heap allows about " + gigabytes(allowance) + " GB -> " + target + " chunks");
				chunks = target;
			}
		}
		if (sceneChunksInUse && chunks != SCENE_CHUNKS) {
			pendingSceneChunks = chunks;
			System.out.println("GPU: scene " + SCENE_CHUNKS + " -> " + chunks + " chunks waits for the next login"
				+ " (a live scene cannot be resized)");
			return;
		}
		SCENE_CHUNKS = chunks;
		pendingSceneChunks = 0;
	}

	/**
	 * 9Lite: applies a smaller scene at once, even while a scene is live. Only the
	 * HD out-of-memory fallback in LoginManager calls this: the scene is rebuilt
	 * from scratch right after, so the size can change, and the size that was in
	 * force is kept to come back at the next login.
	 */
	public static void forceSceneChunks(int chunks) {
		chunks = Math.max(13, Math.min(MAX_SCENE_CHUNKS, chunks));
		if ((chunks & 0x1) == 0) {
			chunks = Math.min(MAX_SCENE_CHUNKS, chunks + 1);
		}
		if (chunks >= SCENE_CHUNKS) {
			return;
		}
		if (glOomPreviousChunks == 0) {
			glOomPreviousChunks = SCENE_CHUNKS;
		}
		System.out.println("GPU: scene " + SCENE_CHUNKS + " -> " + chunks + " chunks now (GPU memory fallback)");
		SCENE_CHUNKS = chunks;
		pendingSceneChunks = 0;
	}

	/** Called when the client builds a scene, so the size above is in force. */
	public static void useSceneChunks() {
		sceneChunksInUse = true;
	}

	/** Called when a session ends; applies a size that was changed during it. */
	public static void releaseSceneChunks() {
		sceneChunksInUse = false;
		if (pendingSceneChunks != 0) {
			SCENE_CHUNKS = pendingSceneChunks;
			pendingSceneChunks = 0;
		} else if (glOomPreviousChunks != 0) {
			// The GPU memory fallback is over with the session it was needed in.
			SCENE_CHUNKS = glOomPreviousChunks;
		}
		glOomPreviousChunks = 0;
	}

	/** The nearest draw distance the GPU plugin offers, in tiles. */
	public static final int MIN_DRAW_DISTANCE = 25;

	/**
	 * The draw distance before the scene's own limit is applied to it. It starts at the far corner
	 * of the default 17-chunk scene (97 tiles), so the whole loaded scene is drawn even before the
	 * GPU plugin runs, and a smaller scene still clamps it down.
	 */
	private static int REQUESTED_DRAW_DISTANCE = 97;

	/**
	 * The farthest tile that exists in the loaded scene: the corner of the square
	 * the scene is, {@code sceneTiles / 2 * sqrt(2)} rounded up. 74 tiles at 13
	 * chunks, 119 at 21, 357 at 63. The far plane has nothing behind it, so this
	 * is the last draw distance that changes anything on screen - the GPU plugin's
	 * spinner stops here rather than offering numbers that draw the same picture.
	 */
	public static int maxDrawDistance() {
		return maxDrawDistance(sceneChunksBuilt > 0 ? sceneChunksBuilt : SCENE_CHUNKS);
	}

	/**
	 * The far corner of the scene size that is configured, ignoring what the cache
	 * could actually fill. The GPU plugin's spinner uses this: the setting is a
	 * request, and a spinner whose range followed the built scene would show - and
	 * write back - the value the clamp imposed instead of the one the player chose.
	 */
	public static int configuredMaxDrawDistance() {
		return maxDrawDistance(SCENE_CHUNKS);
	}

	private static int maxDrawDistance(int chunks) {
		int half = chunks * 4;
		int corner = (int) Math.ceil(half * Math.sqrt(2.0d));
		return Math.max(MIN_DRAW_DISTANCE, corner);
	}

	/**
	 * 9Lite: sets the draw distance in tiles, one tile per step. The far plane and
	 * the fog range are derived from it, so this also has to refresh the fog that
	 * was already uploaded to the driver. Clamped to the loaded scene: past its
	 * corner there is nothing left to draw, and a request for more is not an
	 * error, just the same picture.
	 */
	public static void setDrawDistance(int tiles) {
		// The request is kept as it was made: the clamp is re-applied whenever the
		// scene that is actually built changes size (a smaller scene where the
		// cache has no map data), so a value clamped by a 13 chunk scene comes back
		// to 93 when a 21 chunk scene is built again instead of staying at 74.
		REQUESTED_DRAW_DISTANCE = Math.max(MIN_DRAW_DISTANCE, tiles);
		applyDrawDistance();
	}

	/** The draw distance the player asked for, before the scene's own limit. */
	public static int requestedDrawDistance() {
		return REQUESTED_DRAW_DISTANCE;
	}

	/** Re-clamps the draw distance to the scene that is in use now. */
	public static void refreshDrawDistance() {
		applyDrawDistance();
	}

	private static void applyDrawDistance() {
		TILE_DISTANCE = Math.max(MIN_DRAW_DISTANCE, Math.min(maxDrawDistance(), REQUESTED_DRAW_DISTANCE));
		VIEW_DISTANCE = TILE_DISTANCE * 128;
		VIEW_FADE_DISTANCE = ((float) TILE_DISTANCE / 28.0f) * 256.0f;
	}

	/** The culling radius the next scene load should use. */
	public static int sceneRadius() {
		if (!GlRenderer.enabled) {
			return 25;
		}
		int radius = EXTENDED_SCENE ? Math.max(SCENE_RADIUS, TILE_DISTANCE) : TILE_DISTANCE;
		// The whole loaded scene has to sit inside the visibility grid, or the
		// extra chunks the cache gave us are culled before they ever draw.
		return Math.max(radius, sceneTiles() / 2 + 1);
	}
	//endregion

	/**
	 * 9Lite: walk to a clicked tile that is farther than the server takes in one
	 * go, by re-issuing the walk as the player gets there. See
	 * {@link FarWalk}. Set from the GPU plugin's "Walk to far tiles".
	 */
	public static boolean WALK_TO_FAR_TILES = true;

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
	// 9Lite: true once the GPU plugin has applied its own anti-aliasing setting.
	// The plugin owns the sample count from then on (it is the setting the GL
	// context is created with, and it has its own config file), and the game's
	// own Anti-aliasing option mirrors it instead of overwriting it. See the
	// opcode 6016 branch in ScriptRunner for what the lack of an owner caused.
	public static boolean MSAA_PLUGIN_OWNED = false;
	//endregion

	//region Frame pacing (Phase 2)
	// Render rate: 0 = follow the monitor refresh rate, -1 = uncapped,
	// any other value = that many frames per second.
	public static int FPS_LIMIT = 0;
	// 9Lite: render rate while the window is unfocused, -1 when off.
	// Used by the FPS Control plugin through GameShell.applyFpsConfig().
	public static int FPS_LIMIT_UNFOCUSED = -1;
	// Swap interval 1 (vsync) instead of 0. Only affects HD; SD has no swap.
	public static boolean VSYNC = false;
	//endregion

	//region Resizable SD (Phase 4)
	// When true, SD mode uses a window-filling canvas instead of the classic
	// fixed 765x503 frame. DisplayMode applies it from the client thread.
	public static volatile boolean RESIZABLE_SD = false;
	// 9Lite Android: canvas size in percent of the host view while resizable SD
	// is on (50, 75 or 100). The view scales the frame up to fill the screen, so
	// a lower value renders fewer pixels for better performance on a phone.
	public static volatile int RENDER_SCALE = 100;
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
	// Saved camera distance multiplier (Android sidebar Camera zoom slider; 1.0 = default).
	public static double CAMERA_ZOOM = 1.0d;
	//endregion

	//region Android touch (Phase 2)
	// Two-finger pinch zooms through Camera.addPinchZoom; one- and two-finger
	// drags over the 3D view rotate through Camera.addMouseDrag.
	public static boolean TOUCH_PINCH_ZOOM = true;
	public static boolean TOUCH_CAMERA_DRAG = true;
	// Hold time before a long press opens the right-click menu (stock mobile 400 ms).
	public static int TOUCH_LONG_PRESS_MS = 400;
	// Extra distance in dp a finger must move before a press becomes a drag (0 = system touch slop only).
	public static int TOUCH_DRAG_DEADZONE_DP = 0;
	// Tap an inventory item to drop it directly (Android setting, off by default).
	public static boolean TOUCH_TAP_TO_DROP = false;
	// Single-tap mode: a tap over the 3D view opens the right-click menu (off by default).
	public static boolean TOUCH_SINGLE_TAP = false;
	// A tap on the minimap opens the world map (stock mobile; on by default).
	public static boolean TOUCH_MINIMAP_MAP = true;
	// Taps on the chatbox background and chat text go through to the world behind it (off by default).
	public static boolean TOUCH_CHAT_THROUGH = false;
	// Five hotkey actions shown on the left edge, by name ("inventory", "tapToDrop", ...).
	public static String TOUCH_HOTKEY_1 = "inventory";
	public static String TOUCH_HOTKEY_2 = "prayer";
	public static String TOUCH_HOTKEY_3 = "magic";
	public static String TOUCH_HOTKEY_4 = "stats";
	public static String TOUCH_HOTKEY_5 = "combat";
	// Long-press action for each of the five hotkeys, by name ("none" does nothing).
	public static String TOUCH_HOTKEY_LONG_1 = "none";
	public static String TOUCH_HOTKEY_LONG_2 = "none";
	public static String TOUCH_HOTKEY_LONG_3 = "none";
	public static String TOUCH_HOTKEY_LONG_4 = "none";
	public static String TOUCH_HOTKEY_LONG_5 = "none";
	//endregion

	public static int JS5_RESPONSE_TIMEOUT = 5000;

        public static int AUDIO_SAMPLE_RATE = 22050; //default is 22050, buff is 44100

}
