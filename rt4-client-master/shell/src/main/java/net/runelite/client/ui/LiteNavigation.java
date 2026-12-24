/*
 * 9Lite sidebar navigation (not RuneLite code).
 *
 * Configuration holds the client settings; Plugins lists the 9Lite plugins, and
 * every enabled plugin that has a panel gets its own sidebar entry. Replaced by
 * RuneLite's PluginManager-driven navigation once vendored.
 */
package net.runelite.client.ui;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.lite.LitePluginManager;
import net.runelite.client.util.LinkBrowser;
import plugin.api.API;

public final class LiteNavigation {
	private LiteNavigation() {
	}

	public static void install(ClientUI clientUI, ConfigManager configManager, LitePluginManager pluginManager) {
		clientUI.addNavigation(NavigationButton.builder()
			.icon(LiteIcons.CONFIG)
			.tooltip("Configuration")
			.priority(0)
			.panel(new LiteConfigPanel(configManager))
			.build());

		clientUI.addNavigation(NavigationButton.builder()
			.icon(LiteIcons.PLUGIN)
			.tooltip("Plugins")
			.priority(1)
			.panel(new LitePluginListPanel(configManager, pluginManager))
			.build());

		Map<String, NavigationButton> pluginButtons = new HashMap<>();
		Map<String, NavigationButton> toolbarButtons = new HashMap<>();
		pluginManager.addEnableListener((entry, enabled) -> {
			if (hasToolbarButton(entry.getId())) {
				NavigationButton existing = toolbarButtons.remove(entry.getId());
				if (existing != null) {
					clientUI.removeNavigation(existing);
				}
				if (enabled) {
					NavigationButton button = toolbarButtonFor(entry);
					toolbarButtons.put(entry.getId(), button);
					clientUI.addNavigation(button);
				}
				return;
			}
			if (entry.getPanel() == null) {
				return;
			}
			NavigationButton existing = pluginButtons.remove(entry.getId());
			if (existing != null) {
				clientUI.removeNavigation(existing);
			}
			if (enabled) {
				NavigationButton button = buttonFor(pluginManager, entry);
				pluginButtons.put(entry.getId(), button);
				clientUI.addNavigation(button);
			}
		});

		for (LitePluginManager.PluginEntry entry : pluginManager.getEntries()) {
			if (!pluginManager.isEnabled(entry)) {
				continue;
			}
			if (hasToolbarButton(entry.getId())) {
				NavigationButton button = toolbarButtonFor(entry);
				toolbarButtons.put(entry.getId(), button);
				clientUI.addNavigation(button);
			} else if (entry.getPanel() != null) {
				NavigationButton button = buttonFor(pluginManager, entry);
				pluginButtons.put(entry.getId(), button);
				clientUI.addNavigation(button);
			}
		}
	}

	/** Plugins whose RuneLite button sits in the client toolbar, not the sidebar. */
	private static boolean hasToolbarButton(String id) {
		return "screenshot".equals(id);
	}

	/** RuneLite's Screenshot toolbar button: click takes a picture, right click opens the folder. */
	private static NavigationButton toolbarButtonFor(LitePluginManager.PluginEntry entry) {
		return NavigationButton.builder()
			.icon(entry.getIcon())
			.tooltip("Take screenshot")
			.priority(2)
			.onClick(() -> API.Screenshot())
			.popup(Collections.singletonMap("Open screenshot folder...", LiteNavigation::openScreenshotFolder))
			.build();
	}

	private static void openScreenshotFolder() {
		File dir = new File(clientHome(), "screenshots");
		if (!dir.isDirectory()) {
			dir.mkdirs();
		}
		LinkBrowser.open(dir.getAbsolutePath());
	}

	/** The client home, the same folder the cache and preferences live in. */
	private static File clientHome() {
		String override = System.getProperty("clientHomeOverride");
		if (override != null && !override.isEmpty()) {
			return new File(override);
		}
		String os = String.valueOf(System.getProperty("os.name")).toLowerCase();
		if (os.startsWith("linux")) {
			String xdg = System.getenv("XDG_DATA_HOME");
			if (xdg != null && !xdg.isEmpty()) {
				return new File(xdg, "2009scape");
			}
			return new File(System.getProperty("user.home"), ".local/share/2009scape");
		}
		if (os.startsWith("mac")) {
			return new File(System.getProperty("user.home"), "Library/Application Support/2009scape");
		}
		if (os.startsWith("windows")) {
			return new File(System.getProperty("user.home"), "2009scape");
		}
		return new File(System.getProperty("user.home"));
	}

	private static NavigationButton buttonFor(LitePluginManager pluginManager, LitePluginManager.PluginEntry entry) {
		// The plugin's own icon, so the sidebar is as colourful as RuneLite's:
		// RuneLite also builds these buttons with per-plugin images.
		return NavigationButton.builder()
			.icon(entry.getIcon())
			.tooltip(entry.getName())
			.priority(10)
			.panel(entry.getPanel())
			.build();
	}
}
