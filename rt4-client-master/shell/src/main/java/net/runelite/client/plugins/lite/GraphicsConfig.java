package net.runelite.client.plugins.lite;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("graphics")
public interface GraphicsConfig extends Config {
	@ConfigItem(keyName = "msaaSamples", name = "Anti-aliasing", description = "MSAA sample count: 0, 2, 4, 8 or 16. The driver clamps it to what it offers. Takes effect on the next graphics start.", position = 0)
	default int msaaSamples() {
		return 4;
	}

	@ConfigItem(keyName = "anisotropicFiltering", name = "Anisotropic filtering", description = "Anisotropic filtering level for mipmapped textures: 0, 2, 4, 8 or 16.", position = 1)
	default int anisotropicFiltering() {
		return 0;
	}

	// -1 is a real value (uncapped), so the spinner must offer it; without a
	// range the panel's spinner would clamp it away.
	@Range(min = -1, max = 1000)
	@ConfigItem(keyName = "fpsLimit", name = "FPS limit", description = "0 = monitor refresh rate, -1 = uncapped, or a target frame rate.", position = 2)
	default int fpsLimit() {
		return 0;
	}

	@ConfigItem(keyName = "vsync", name = "VSync", description = "Synchronise rendering with the display refresh.", position = 3)
	default boolean vsync() {
		return false;
	}

	@ConfigItem(keyName = "resizableSd", name = "Resizable SD", description = "Make standard detail fill the window instead of the fixed 765x503 frame. Applies while logged in; HD always resizes.", position = 4)
	default boolean resizableSd() {
		return false;
	}

	/**
	 * The draw distance, in tiles. 52 tiles is how far the loaded scene reaches
	 * straight ahead from the middle of the scene; the corners reach 73. Values
	 * above 52 only stop the corners being clipped, they cannot draw terrain the
	 * server never sent.
	 */
	@Range(min = 25, max = 90)
	@ConfigItem(keyName = "drawDistance", name = "Draw distance", description = "How far the HD renderer draws, in tiles. The scene is 104 x 104 tiles, so 52 is the straight-ahead limit and 73 covers the corners. Applied immediately in HD.", position = 5)
	default int drawDistance() {
		return 75;
	}

	@ConfigItem(keyName = "extendedScene", name = "Extended draw distance", description = "Cull the scene at the draw distance instead of at 52 tiles, so the whole 104 x 104 scene is drawn. Takes effect when the scene next loads.", position = 6)
	default boolean extendedScene() {
		return true;
	}

	@ConfigItem(keyName = "removeFog", name = "Remove fog", description = "Force the fog off, including the region atmosphere the game applies. Without fog the far edge of the loaded scene is visible as the sky.", position = 7)
	default boolean removeFog() {
		return true;
	}
}
