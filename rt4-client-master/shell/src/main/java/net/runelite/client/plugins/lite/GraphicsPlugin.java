/*
 * 9Lite GPU settings (not RuneLite code).
 *
 * RuneLite calls its HD renderer plugin "GPU": it owns anti-aliasing, frame
 * pacing, the draw distance and the fog. This plugin is the same idea for the
 * RT4 client, which has its own JOGL renderer behind the same switches:
 *
 *  - anti-aliasing (a dropdown of what RuneLite's GPU panel offers: Disabled or
 *    2x-16x MSAA), anisotropic filtering, vsync and the frame limit are read by
 *    GlRenderer when it starts, exactly as before;
 *  - the draw distance is the far plane the renderer projects with, and the
 *    range the fog fades over. It is read every frame, so changing it is live;
 *  - "Scene size (chunks)" is how big the scene is built: 13 chunks is the
 *    vanilla 104 x 104 the server streams entities for, and larger values pull
 *    the extra terrain and scenery out of the client's own cache. It is read
 *    when the scene loads, so it applies at the next login - and only to static
 *    maps, an instanced map only has the server's 13 x 13;
 *  - "Extended draw distance" culls at the scene edge instead of at 52 tiles,
 *    so all of the loaded scene is drawn. Read when the scene loads;
 *  - "Remove fog" forces the fog off at the renderer: the scene asks for fog
 *    every frame, and a region's atmosphere and the in-game fog option both feed
 *    the same switch, so the override lives in GlRenderer.setFogEnabled;
 *  - "Walk to far tiles" is not a renderer option at all, it is here because it
 *    exists for the scene size: the server walks a click 25 tiles at most, so
 *    without it a click into the extra terrain stops part of the way. The
 *    walking itself is rt4.FarWalk;
 *  - "Show GPU stats" draws a small readout of what the renderer actually got -
 *    frame rate, whether HD is on, the scene size in use, the draw distance and
 *    the granted multisampling and anisotropy - in the top right of the game
 *    view. It reports the driver's answer, not the request: "MSAA 4x of 16x"
 *    means 16x was asked for and 4x is what the context has.
 *
 * NPCs and players only exist inside the server's 104 x 104, so an extended
 * scene shows terrain and scenery past it and nothing else; see
 * docs/PROGRESS.md step 83. The scene is also clamped to what the cache has map
 * data for (step 115), which the stats readout shows as "clamped".
 *
 * Every setting is applied on its own, inside its own guard, so a single bad
 * value in 9lite-config.json cannot stop the rest from being applied or break
 * the plugin. Nothing here calls GL from the Swing thread: the values are stored
 * in GlobalConfig and the client thread picks them up.
 */
package net.runelite.client.plugins.lite;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.FogManager;
import rt4.GameShell;
import rt4.GlCleaner;
import rt4.GlRenderer;
import rt4.GlobalConfig;
import rt4.MiniMap;
import rt4.Preferences;
import rt4.SceneGraph;

@PluginDescriptor(
	name = "GPU",
	description = "Draw distance, fog, anti-aliasing, anisotropic filtering and frame rate.",
	configName = "graphics"
)
public final class GraphicsPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	/** Height of the game's bottom tab strip, which is drawn over the viewport. */
	private static final int TAB_STRIP_HEIGHT = 60;
	/** How old the minimap's recorded rectangle may be; the client writes it every frame it draws. */
	private static final long MINIMAP_FRESH_MS = 250L;
	/**
	 * How far left of the minimap's own rectangle the readout stops. The map's
	 * hitpoints, prayer and run icons are drawn outside that rectangle in a column
	 * to its left, and their numbers reach about 50 pixels further left still (the
	 * map component is only the map), so the plain 8-pixel margin left the box under
	 * the numbers. 56 clears the whole column and keeps the readout visibly separate
	 * from the map and its icons.
	 */
	private static final int MINIMAP_CLEARANCE = 56;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	/** Last anchored rectangle, so the layout is logged when it changes rather than per frame. */
	private int[] lastAnchor;

	public GraphicsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		final GraphicsConfig config = configManager.getConfig(GraphicsConfig.class);

		// Each setting is applied on its own. A malformed value in the file (a
		// number where a boolean is expected, an unknown anti-aliasing name) makes
		// reading that one item throw, and without a guard per item the settings
		// after it would silently keep their defaults.
		apply("anti-aliasing", () -> {
			GlobalConfig.MSAA_SAMPLES = clampSamples(config.msaaSamples().samples());
			// From here the plugin owns the sample count: the game's own
			// Anti-aliasing option mirrors it instead of overwriting it (opcode
			// 6016 in ScriptRunner), and the in-game screen is seeded from the
			// value that actually wins rather than from config.json.
			GlobalConfig.MSAA_PLUGIN_OWNED = true;
			Preferences.antiAliasingMode = GlobalConfig.MSAA_SAMPLES <= 0 ? 0 : GlobalConfig.MSAA_SAMPLES <= 2 ? 1 : 2;
		});
		apply("anisotropic filtering", () -> GlobalConfig.ANISOTROPIC_FILTERING = clampAnisotropy(config.anisotropicFiltering().samples()));
		apply("frame limit", () -> GlobalConfig.FPS_LIMIT = clampFps(config.fpsLimit()));
		apply("vsync", () -> GlobalConfig.VSYNC = config.vsync());
		apply("resizable SD", () -> GlobalConfig.RESIZABLE_SD = config.resizableSd());

		// The draw distance is clamped to the loaded scene's far corner
		// (GlobalConfig.maxDrawDistance), so the scene size has to be applied first:
		// the other order clamped against the previous scene size, and a 93-tile draw
		// distance on a 21-chunk scene came out as 74 - the 13-chunk corner - which
		// quietly cut the far plane short of the terrain the scene had loaded.
		apply("scene size", () -> GlobalConfig.setSceneChunks(config.sceneChunks()));
		apply("draw distance", () -> GlobalConfig.setDrawDistance(config.drawDistance()));
		apply("extended scene", () -> GlobalConfig.EXTENDED_SCENE = config.extendedScene());
		apply("fog", () -> {
			GlobalConfig.FOG_DISABLED = config.removeFog();
			// The in-game option reports the fog as off too, so a script that reads
			// it - and the atmosphere update, which keys off it - agree with what is
			// actually drawn. It is restored to the player's own value when the
			// override is switched off, rather than forced on.
			Preferences.overrideFog(GlobalConfig.FOG_DISABLED);
			FogManager.invalidateFog();
		});
		apply("walk to far tiles", () -> GlobalConfig.WALK_TO_FAR_TILES = config.walkToFarTiles());
		apply("stats overlay", () -> {
			if (config.showStats()) {
				overlayLayer.addPainter(this);
			} else {
				overlayLayer.removePainter(this);
			}
		});

		// No GL call here. startUp runs on Swing (the plugin list's switch and
		// every settings change), and a GL call from that thread aborts the JVM
		// in libGLdispatch. Nothing is lost: GlRenderer.setFogEnabled reads
		// FOG_DISABLED itself, the scene asks it for fog every frame, and the frame
		// limit and swap interval are recorded for the client thread to apply.

		System.out.println("GPU: scene " + GlobalConfig.SCENE_CHUNKS + " chunks (" + GlobalConfig.sceneTiles()
			+ " tiles), draw distance " + GlobalConfig.TILE_DISTANCE + " of " + GlobalConfig.maxDrawDistance()
			+ (GlobalConfig.TILE_DISTANCE < GlobalConfig.requestedDrawDistance()
				? " (asked " + GlobalConfig.requestedDrawDistance() + ")" : "")
			+ ", extended scene " + GlobalConfig.EXTENDED_SCENE + ", fog " + (GlobalConfig.FOG_DISABLED ? "off" : "on")
			+ ", MSAA " + GlobalConfig.MSAA_SAMPLES + "x, anisotropy " + GlobalConfig.ANISOTROPIC_FILTERING + "x"
			+ ", vsync " + (GlobalConfig.VSYNC ? "on" : "off") + ", fps " + GlobalConfig.FPS_LIMIT);

		if (GameShell.canvas != null) {
			GameShell.applyFpsConfig();
		}
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		// The game's own Anti-aliasing option is free to set the sample count
		// again once the plugin is not the one choosing it.
		GlobalConfig.MSAA_PLUGIN_OWNED = false;
		// The plugin owns the fog override, so switching it off has to hand the
		// in-game option back instead of leaving the player's fog removed.
		apply("fog", () -> {
			GlobalConfig.FOG_DISABLED = false;
			Preferences.overrideFog(false);
			FogManager.invalidateFog();
		});
	}

	/** Runs one setting's application, logging and swallowing its failure. */
	private static void apply(String name, Runnable setting) {
		try {
			setting.run();
		} catch (RuntimeException ex) {
			System.out.println("GPU: ignoring the " + name + " setting, its value could not be read: " + ex);
		}
	}

	/** MSAA steps the driver is offered: 0, 2, 4, 8 or 16. */
	private static int clampSamples(int samples) {
		if (samples < 2) {
			return 0;
		}
		if (samples >= 16) {
			return 16;
		}
		return samples >= 8 ? 8 : samples >= 4 ? 4 : 2;
	}

	private static int clampAnisotropy(int value) {
		if (value < 2) {
			return 0;
		}
		if (value >= 16) {
			return 16;
		}
		return value >= 8 ? 8 : value >= 4 ? 4 : 2;
	}

	private static int clampFps(int fps) {
		return Math.max(-1, Math.min(1000, fps));
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		// Before the first scene is drawn the viewport is empty, and anchoring to it
		// puts the box at negative coordinates.
		if (Camera.viewportWidth <= 0 || Camera.viewportHeight <= 0) {
			return;
		}
		final String[] lines = statsLines();
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines.length;

		// No corner is free in every gameframe, so the corner is a setting: the fixed
		// frame keeps its hitpoints block in the top left and stops the 3D view above
		// the chatbox, and the resizable modes put the minimap inside the view at the
		// top right. The overlay layer cannot drag a box, so top right steps left of
		// the minimap when the two would overlap. Bottom left is anchored above the
		// tab strip, the same way the combat level panel is, because the client draws
		// the strip over the viewport.
		final StatsCorner corner = configManager.getConfig(GraphicsConfig.class).statsCorner();
		// The drawable area, not just the reported viewport: while a resizable
		// gameframe is still the width it was built at, the viewport can be wider than
		// the frame being drawn into, and the extra strip silently throws pixels away
		// (that is how this box went missing after a login in resizable SD).
		final int[] clip = OverlayGraphics.getClip();
		int areaLeft = Camera.viewportX;
		int areaTop = Camera.viewportY;
		int areaRight = Camera.viewportX + Camera.viewportWidth;
		int areaBottom = Camera.viewportY + Camera.viewportHeight;
		final boolean clipped = clip[2] > 0 && clip[3] > 0;
		if (clipped) {
			areaLeft = Math.max(areaLeft, clip[0]);
			areaTop = Math.max(areaTop, clip[1]);
			areaRight = Math.min(areaRight, clip[0] + clip[2]);
			areaBottom = Math.min(areaBottom, clip[1] + clip[3]);
		}
		if (areaRight - areaLeft < width || areaBottom - areaTop < height + TAB_STRIP_HEIGHT) {
			// No room in this layout: a half-drawn box is worse than none, and the next
			// frame after the client has rebuilt the frame will have room.
			return;
		}
		final int left = areaLeft + PANEL_MARGIN;
		final int right = areaRight - PANEL_MARGIN - width;
		final int top = areaTop + PANEL_MARGIN;
		final int bottom = areaBottom - TAB_STRIP_HEIGHT - PANEL_MARGIN - height;
		int x = left;
		int y = corner == StatsCorner.TOP_LEFT ? top : bottom;
		boolean leftOfMinimap = false;
		// Every other top-left panel asks PanelLayout for its slot, so the status bars,
		// boosts and infoboxes stack down the corner instead of over each other. This
		// box anchored at the corner itself and landed exactly on the status bars (both
		// at viewport + 8), which made both unreadable in every layout - step 304 saw it
		// at TOP_LEFT in resizable HD and step 328 reproduces it.
		if (corner == StatsCorner.TOP_LEFT) {
			y = top + PanelLayout.place(height);
			if (y + height > areaBottom - TAB_STRIP_HEIGHT) {
				return;
			}
		} else if (corner == StatsCorner.TOP_RIGHT) {
			x = right;
			y = top;
			// The minimap's column - the circle, the health bar under it and the icons
			// around it - is the gameframe's own furniture, and a box sharing the corner
			// reads as part of it even where the two only just miss each other (steps
			// 304 and 328 both put it there). Sit left of the whole column instead,
			// whether or not the rectangles touch, and keep the plain corner only when
			// the view is too narrow to hold both.
			final int stepped = MiniMap.liteX - MINIMAP_CLEARANCE - width;
			// The box only steps when it would actually share the map's corner: the
			// fixed gameframe draws the map outside the 3D view, and the box keeps its
			// place there rather than jumping left for a map it never meets.
			if (minimapRecorded() && x + width > MiniMap.liteX - PANEL_MARGIN && stepped >= left) {
				x = stepped;
				leftOfMinimap = true;
			}
		}
		reportAnchor(areaLeft, areaTop, areaRight, areaBottom, x, y, clipped, leftOfMinimap);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font's y is the bottom of the line, so the padding is turned into
		// a line bottom.
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		for (String line : lines) {
			graphics.drawStringLeft(line, x + PANEL_PADDING, lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	/**
	 * One line per layout, not per frame: where the box went and, when the raster
	 * clip cut the viewport down, that it did. "reduced" is the interesting case -
	 * a resizable gameframe that is still narrower than the canvas shows the world
	 * only up to the clip, and that is why the box sits left of where the viewport
	 * says it should.
	 */
	private void reportAnchor(int areaLeft, int areaTop, int areaRight, int areaBottom, int x, int y,
		boolean clipped, boolean leftOfMinimap) {
		final int[] anchor = {areaLeft, areaTop, areaRight, areaBottom, x, y, clipped ? 1 : 0, leftOfMinimap ? 1 : 0};
		if (java.util.Arrays.equals(anchor, lastAnchor)) {
			return;
		}
		lastAnchor = anchor;
		System.out.println("GPU: stats box at " + x + "," + y + " in " + (areaRight - areaLeft) + "x"
			+ (areaBottom - areaTop) + " of viewport " + Camera.viewportX + "," + Camera.viewportY + " "
			+ Camera.viewportWidth + "x" + Camera.viewportHeight + (clipped ? " (clipped to the drawable area)" : "")
			+ (leftOfMinimap ? " (left of the minimap at " + MiniMap.liteX + "," + MiniMap.liteY
				+ " " + MiniMap.liteWidth + "x" + MiniMap.liteHeight + ")" : ""));
	}

	/**
	 * Whether the client has recorded where it last drew the minimap. The rectangle
	 * is the map component's own, and it is only trusted while it is fresh, so a
	 * layout with no minimap - the login screen, or a frame that has not drawn one
	 * yet - is left alone.
	 *
	 * <p>The step off the map is decided on the horizontal band alone: the box only
	 * crowds the minimap when its right edge reaches the map's column, and where the
	 * two are in that column - level with the circle, or level with the health bar
	 * and the buttons under it - does not matter. The earlier test also required the
	 * vertical bands to overlap, so a box sitting level with the health bar was left
	 * in place and drew under it (step 346).</p>
	 */
	private static boolean minimapRecorded() {
		return MiniMap.liteWidth > 0 && MiniMap.liteHeight > 0
			&& System.currentTimeMillis() - MiniMap.liteDrawnAt <= MINIMAP_FRESH_MS;
	}

	/**
	 * What the renderer is actually doing, not what it was asked to do: the frame
	 * rate the client measured, the sample count and anisotropy the context
	 * granted, and the scene size that was built (which the cache can clamp below
	 * the configured size).
	 */
	private String[] statsLines() {
		final double fps = GameShell.framesPerSecond;
		final String frames = fps > 0.0d
			? String.format("FPS %.0f  %.1f ms", fps, 1000.0d / fps)
			: "FPS -";
		final String mode;
		if (GlRenderer.enabled) {
			mode = "HD  MSAA " + GlRenderer.effectiveSamples + "x of " + GlRenderer.requestedSamples
				+ "x  aniso " + GlRenderer.effectiveAnisotropy + "x of " + GlRenderer.maxAnisotropy + "x";
		} else {
			mode = "SD (software raster)";
		}
		final String scene = "Scene " + SceneGraph.SIZE + "  ("
			+ (SceneGraph.CHUNKS < GlobalConfig.SCENE_CHUNKS
				? SceneGraph.CHUNKS + " of " + GlobalConfig.SCENE_CHUNKS + " chunks"
				: SceneGraph.CHUNKS + " chunks")
			+ ")  draw " + GlobalConfig.TILE_DISTANCE + " of " + GlobalConfig.maxDrawDistance();
		// The client's own on-card buffers, not the driver's free VRAM: how much of
		// the GPU memory the renderer holds right now (the same numbers GlCleaner
		// frees against), so a scene that keeps growing or fails to build can be
		// read from the box next to the FPS.
		final String memory;
		if (GlRenderer.enabled) {
			memory = "GPU mem " + (GlCleaner.onCardGeometry >> 20) + " MB geometry, "
				+ ((GlCleaner.onCard2d + GlCleaner.onCardTexture) >> 20) + " MB textures";
		} else {
			memory = "GPU mem -  (SD)";
		}
		final String switches = "Fog " + (GlobalConfig.FOG_DISABLED ? "off" : "on")
			+ "  vsync " + (GlobalConfig.VSYNC ? "on" : "off")
			+ "  cap " + (GlobalConfig.FPS_LIMIT < 0 ? "none" : GlobalConfig.FPS_LIMIT == 0 ? "monitor" : Integer.toString(GlobalConfig.FPS_LIMIT));
		return new String[]{frames, mode, scene, memory, switches};
	}
}
