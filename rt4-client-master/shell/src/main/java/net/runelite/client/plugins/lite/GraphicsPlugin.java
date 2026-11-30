package net.runelite.client.plugins.lite;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.GameShell;
import rt4.GlobalConfig;

@PluginDescriptor(
	name = "Graphics",
	description = "Anti-aliasing, anisotropic filtering and frame rate.",
	configName = "graphics"
)
public final class GraphicsPlugin extends Plugin {
	private final ConfigManager configManager;

	public GraphicsPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		GraphicsConfig config = configManager.getConfig(GraphicsConfig.class);
		GlobalConfig.MSAA_SAMPLES = config.msaaSamples();
		GlobalConfig.ANISOTROPIC_FILTERING = config.anisotropicFiltering();
		GlobalConfig.FPS_LIMIT = config.fpsLimit();
		GlobalConfig.VSYNC = config.vsync();
		GlobalConfig.RESIZABLE_SD = config.resizableSd();
		if (GameShell.canvas != null) {
			GameShell.applyFpsConfig();
		}
	}

	@Override
	public void shutDown() {
	}
}
