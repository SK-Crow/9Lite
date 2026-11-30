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
}
