/*
 * 9Lite screenshot (not RuneLite code).
 *
 * RuneLite's ScreenshotPlugin saves a picture on a level up, on a hotkey and
 * when a chat command asks for one, into its screenshots folder. The client
 * already has that folder and the capture: API.Screenshot writes
 * ~/screenshots/<subfolder>/<name>_<date>.png from the frame it is drawing, in
 * both detail modes. So the plugin is the policy: which events take a picture
 * and where it goes.
 *
 * A level up is a StatChanged whose level is higher than the last one seen for
 * that skill. The first update of each skill only seeds the table, or logging in
 * would photograph every level you already have.
 */
package net.runelite.client.plugins.screenshot;

import java.awt.event.KeyEvent;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import plugin.api.API;

@PluginDescriptor(
	name = "Screenshot",
	description = "Save screenshots on level up and on a hotkey",
	tags = {"screenshot", "image", "level"},
	configName = "screenshot"
)
public final class ScreenshotPlugin extends Plugin implements KeyListener {
	private static final int SKILLS = 24;
	/** RuneLite's folder name for its level-up pictures. */
	private static final String LEVEL_UP_FOLDER = "Level ups";

	private final ConfigManager configManager;
	private final KeyManager keyManager;
	private final int[] lastLevels = new int[SKILLS];

	public ScreenshotPlugin(ConfigManager configManager, KeyManager keyManager) {
		this.configManager = configManager;
		this.keyManager = keyManager;
	}

	@Override
	public void startUp() {
		for (int i = 0; i < lastLevels.length; i++) {
			lastLevels[i] = -1;
		}
		keyManager.registerKeyListener(this);
	}

	@Override
	public void shutDown() {
		keyManager.unregisterKeyListener(this);
	}

	@Subscribe
	private void onStatChanged(StatChanged event) {
		final int index = event.getSkill().ordinal();
		if (index < 0 || index >= lastLevels.length) {
			return;
		}
		final int last = lastLevels[index];
		lastLevels[index] = event.getLevel();
		if (last < 0 || event.getLevel() <= last) {
			return;
		}
		if (configManager.getConfig(ScreenshotConfig.class).levelUp()) {
			API.Screenshot(LEVEL_UP_FOLDER);
		}
	}

	@Override
	public void keyPressed(KeyEvent event) {
		final ScreenshotConfig config = configManager.getConfig(ScreenshotConfig.class);
		if (Boolean.getBoolean("9lite.debugKeys")) {
			// Same diagnostic as HotkeyListener, so a hotkey that never fires can be
			// told apart from a listener that was never registered or never started.
			System.out.println("SCREENSHOT-HOTKEY '" + config.hotkey() + "' match="
				+ (config.hotkey() != null && config.hotkey().matches(event)));
		}
		if (config.hotkey() != null && config.hotkey().matches(event)) {
			if (config.folder() == null || config.folder().trim().isEmpty()) {
				API.Screenshot();
			} else {
				API.Screenshot(config.folder().trim());
			}
		}
	}

	@Override
	public void keyReleased(KeyEvent event) {
	}

	@Override
	public void keyTyped(KeyEvent event) {
	}
}
