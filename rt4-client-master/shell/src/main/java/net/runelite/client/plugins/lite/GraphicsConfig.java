package net.runelite.client.plugins.lite;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.DynamicRange;
import net.runelite.client.config.Range;
import net.runelite.client.config.ResettableConfig;
import rt4.GlobalConfig;

/**
 * The GPU settings, with defaults chosen for a mid-range PC: a modern discrete
 * card or a recent integrated GPU (roughly a GTX 1650 / RX 6400 class and up).
 * MSAA x4 and x4 anisotropy cost little at this client's texture sizes, a 17
 * chunk (136 x 136 tile) scene is most of the way to the cache's far terrain
 * without the build time and memory of the 21-chunk one, and the frame limit
 * follows the monitor with vsync off so the renderer is not asked for frames a
 * mid-range GPU cannot deliver twice. The 96-tile draw distance is that scene's
 * far corner, so the whole loaded scene is drawn.
 *
 * Keep every default method's body to the bare {@code return} shown here: the
 * settings reference in docs/SETTINGS.md is generated from these methods, and a
 * comment inside the body hides the option from it.
 *
 * The panel offers "Reset to defaults" (this interface is a ResettableConfig),
 * which puts every one of these back to the values below.
 */
@ConfigGroup("graphics")
public interface GraphicsConfig extends Config, DynamicRange, ResettableConfig {
	@ConfigItem(keyName = "msaaSamples", name = "Anti-aliasing", description = "MSAA sample count, or Disabled. The driver clamps it to what it offers. Takes effect on the next graphics start.", position = 0)
	default AntiAliasingMode msaaSamples() {
		return AntiAliasingMode.MSAA_4;
	}

	@ConfigItem(keyName = "anisotropicFiltering", name = "Anisotropic filtering", description = "Anisotropic filtering level for textured terrain and models, or Disabled. The driver clamps it to what it offers. Takes effect on the next graphics start.", position = 1)
	default AnisotropyMode anisotropicFiltering() {
		return AnisotropyMode.X4;
	}

	// -1 is a real value (uncapped), so the spinner must offer it; without a
	// range the panel's spinner would clamp it away.
	@Range(min = -1, max = 1000)
	@ConfigItem(keyName = "fpsLimit", name = "FPS limit", description = "0 = monitor refresh rate, -1 = uncapped, or a target frame rate. Applied immediately.", position = 2)
	default int fpsLimit() {
		return 0;
	}

	@ConfigItem(keyName = "vsync", name = "VSync", description = "Synchronise rendering with the display refresh. Applied immediately, from the next frame.", position = 3)
	default boolean vsync() {
		return false;
	}

	@ConfigItem(keyName = "resizableSd", name = "Resizable SD", description = "Make standard detail fill the window instead of the fixed 765x503 frame. Applies while logged in; HD always resizes.", position = 4)
	default boolean resizableSd() {
		return false;
	}

	/**
	 * The draw distance, in tiles. Nothing is clipped beyond the loaded scene, so
	 * there is no upper limit here: a large value simply has nothing left to cull.
	 * The scene size below is what actually decides how much exists to draw.
	 */
	/**
	 * One tile per step, up to the far corner of the loaded scene. The corner is
	 * the last tile that exists, so every step changes what is drawn and the
	 * spinner stops before it can offer a number that draws the same picture -
	 * which is what the old fixed range did (anything past 75 on a 13-chunk
	 * scene was a no-op). The bounds follow "Scene size (chunks)" and are taken
	 * when the panel is built, so change the scene size first, then reopen it.
	 *
	 * The default 97 is the far corner of the default 17-chunk scene (68 * sqrt 2
	 * is 96.2, rounded up): every tile that loads is drawn. Step 629 measured that
	 * corner at 1869x1000: 37.2 ms a frame at the whole scene against 20.1 ms at 40
	 * tiles, so the far tiles are where the time goes. Raise it for a bigger scene,
	 * lower it for the frame rate.
	 */
	@Range(min = GlobalConfig.MIN_DRAW_DISTANCE, max = 4096)
	@ConfigItem(keyName = "drawDistance", name = "Draw distance", description = "How far the HD renderer draws, in tiles: one tile per step, up to the far corner of the scene that is actually loaded - a smaller scene than asked for (where the cache has no map data) lowers this on its own. Applied immediately in HD.", position = 5)
	default int drawDistance() {
		return 97;
	}

	@Override
	default int[] bounds(String keyName) {
		if ("drawDistance".equals(keyName)) {
			// The configured corner, not the built one: the clamp that a scene with
			// missing map data applies is reported by "Show GPU stats", and a range
			// that shrank with it would show - and write back - 74 where the player
			// had chosen 93.
			return new int[]{GlobalConfig.MIN_DRAW_DISTANCE, GlobalConfig.configuredMaxDrawDistance()};
		}
		return null;
	}

	/**
	 * The scene size in 8-tile chunks. 13 chunks is the vanilla 104 x 104 tiles,
	 * which is all a 2009scape server sends entities for; bigger scenes are read
	 * from the client's own cache, so terrain and scenery appear further out but
	 * no NPCs or players do.
	 */
	@Range(min = 13, max = 63)
	@ConfigItem(keyName = "sceneChunks", name = "Scene size (chunks)", description = "Chunks a side, odd, 13 or more (an even number is rounded up to the next odd one). 13 = vanilla 104 x 104 tiles. Larger scenes load and draw extra terrain from the local cache beyond the server's area (no NPCs out there). Applies at the next login: a live scene cannot be resized.", position = 6)
	default int sceneChunks() {
		return 17;
	}

	@ConfigItem(keyName = "extendedScene", name = "Extended draw distance", description = "Cull the scene at its own edge instead of at 52 tiles, so all of the loaded scene is drawn. Takes effect when the scene next loads.", position = 7)
	default boolean extendedScene() {
		return true;
	}

	@ConfigItem(keyName = "removeFog", name = "Remove fog", description = "Force the fog off, including the region atmosphere the game applies. Without fog the far edge of the loaded scene is visible as the sky.", position = 8)
	default boolean removeFog() {
		return true;
	}

	/**
	 * The server walks a click 25 tiles at most, and the client only sends a
	 * walk it found a path for, so a click into the extra terrain the scene
	 * size loaded used to stop part of the way. With this on the click is
	 * remembered and walked a leg at a time, so you arrive.
	 */
	@ConfigItem(keyName = "walkToFarTiles", name = "Walk to far tiles", description = "Keep walking towards a click that is farther than the server walks in one go, by re-issuing the walk as you get there, so a click into the extra scene takes you all the way.", position = 9)
	default boolean walkToFarTiles() {
		return true;
	}

	/**
	 * A readout of what the renderer actually got, not what it was asked for.
	 * The panel cannot change its own labels at runtime, so the facts that only
	 * exist after the context is created - the granted sample count, the driver's
	 * anisotropy limit, the scene size after the cache clamp - are shown here.
	 */
	@ConfigItem(keyName = "showStats", name = "Show GPU stats", description = "Draw a small readout in the game view: frame rate and frame time, HD or SD, the granted MSAA and anisotropy, the scene size in use, the draw distance, fog, vsync and the frame cap.", position = 10)
	default boolean showStats() {
		return false;
	}

	@ConfigItem(keyName = "statsCorner", name = "Stats corner", description = "Which corner the readout sits in. Top right keeps clear of the minimap's whole column - the circle, the health bar under it and the icons around it - by sitting to its left, and stays in the corner only when the view is too narrow for both; top left stacks below the status bars and the other top-left panels; bottom left sits above the tab strip.", position = 11)
	default StatsCorner statsCorner() {
		return StatsCorner.TOP_RIGHT;
	}
}
