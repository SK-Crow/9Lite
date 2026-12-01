/*
 * 9Lite GPU settings (not RuneLite code).
 *
 * RuneLite calls its HD renderer plugin "GPU": it owns anti-aliasing, frame
 * pacing, the draw distance and the fog. This plugin is the same idea for the
 * RT4 client, which has its own JOGL renderer behind the same switches:
 *
 *  - anti-aliasing, anisotropic filtering, vsync and the frame limit are read by
 *    GlRenderer when it starts, exactly as before;
 *  - the draw distance is the far plane the renderer projects with, and the
 *    range the fog fades over. It is read every frame, so changing it is live;
 *  - "Extended draw distance" widens the culling radius to the whole loaded
 *    scene. It is read when the scene loads, so it applies on the next region;
 *  - "Remove fog" forces the fog off at the renderer: the scene asks for fog
 *    every frame, and a region's atmosphere and the in-game fog option both feed
 *    the same switch, so the override lives in GlRenderer.setFogEnabled.
 *
 * The scene itself is always 104 x 104 tiles - it is what the server sends - so
 * 52 tiles is the straight-ahead limit and 73 tiles clears the corners. Nothing
 * here can draw terrain past the scene edge; see docs/PROGRESS.md step 81.
 */
package net.runelite.client.plugins.lite;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.FogManager;
import rt4.GameShell;
import rt4.GlRenderer;
import rt4.GlobalConfig;
import rt4.Preferences;

@PluginDescriptor(
	name = "GPU",
	description = "Draw distance, fog, anti-aliasing, anisotropic filtering and frame rate.",
	configName = "graphics"
)
public final class GraphicsPlugin extends Plugin {
	private ConfigManager configManager;

	public GraphicsPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		final GraphicsConfig config = configManager.getConfig(GraphicsConfig.class);
		GlobalConfig.MSAA_SAMPLES = config.msaaSamples();
		GlobalConfig.ANISOTROPIC_FILTERING = config.anisotropicFiltering();
		GlobalConfig.FPS_LIMIT = config.fpsLimit();
		GlobalConfig.VSYNC = config.vsync();
		GlobalConfig.RESIZABLE_SD = config.resizableSd();

		GlobalConfig.setDrawDistance(config.drawDistance());
		GlobalConfig.EXTENDED_SCENE = config.extendedScene();
		GlobalConfig.FOG_DISABLED = config.removeFog();
		// The in-game option reports the fog as off too, so a script that reads
		// it - and the atmosphere update, which keys off it - agree with what is
		// actually drawn.
		Preferences.fogEnabled = !GlobalConfig.FOG_DISABLED;
		FogManager.invalidateFog();
		if (GlRenderer.enabled && GlRenderer.gl != null) {
			GlRenderer.setFogEnabled(!GlobalConfig.FOG_DISABLED);
		}

		System.out.println("GPU: draw distance " + GlobalConfig.TILE_DISTANCE + " tiles, extended scene "
			+ GlobalConfig.EXTENDED_SCENE + ", fog " + (GlobalConfig.FOG_DISABLED ? "off" : "on"));

		if (GameShell.canvas != null) {
			GameShell.applyFpsConfig();
		}
	}

	@Override
	public void shutDown() {
	}
}
