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

import java.awt.Image;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.config.Notification;
import plugin.api.API;

@PluginDescriptor(
	name = "Screenshot",
	description = "Save screenshots on level up and on a hotkey",
	tags = {"screenshot", "image", "level"},
	configName = "screenshot",
	icon = "/net/runelite/client/plugins/screenshot/screenshot.png"
)
public final class ScreenshotPlugin extends Plugin implements KeyListener {
	private static final int SKILLS = 24;
	/** RuneLite's folder name for its level-up pictures. */
	private static final String LEVEL_UP_FOLDER = "Level ups";

	private final ConfigManager configManager;
	private final KeyManager keyManager;
	private final EventBus eventBus;
	private final int[] lastLevels = new int[SKILLS];

	public ScreenshotPlugin(ConfigManager configManager, KeyManager keyManager, EventBus eventBus) {
		this.configManager = configManager;
		this.keyManager = keyManager;
		this.eventBus = eventBus;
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
			takeScreenshot(LEVEL_UP_FOLDER);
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
			takeScreenshot(config.folder() == null || config.folder().trim().isEmpty()
				? null : config.folder().trim());
		}
	}

	/** Save one screenshot and apply RuneLite's copy and notify options. */
	private void takeScreenshot(String folder) {
		final ScreenshotConfig config = configManager.getConfig(ScreenshotConfig.class);
		final File file = folder == null ? API.Screenshot() : API.Screenshot(folder);
		if (file == null) {
			return;
		}
		final boolean copied = config.copyToClipboard() && copyToClipboard(file);
		if (config.notifyWhenTaken()) {
			final String text = copied
				? "A screenshot was saved and inserted into your clipboard!"
				: "A screenshot was saved to " + file;
			eventBus.post(new NotificationFired(Notification.ON, text, TrayIcon.MessageType.INFO));
		}
	}

	/** Copy a saved PNG to the system clipboard; headless sessions have none. */
	private static boolean copyToClipboard(File file) {
		try {
			final BufferedImage image = ImageIO.read(file);
			if (image == null) {
				return false;
			}
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new TransferableImage(image), null);
			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	private static final class TransferableImage implements Transferable {
		private final Image image;

		private TransferableImage(Image image) {
			this.image = image;
		}

		@Override
		public DataFlavor[] getTransferDataFlavors() {
			return new DataFlavor[]{DataFlavor.imageFlavor};
		}

		@Override
		public boolean isDataFlavorSupported(DataFlavor flavor) {
			return DataFlavor.imageFlavor.equals(flavor);
		}

		@Override
		public Object getTransferData(DataFlavor flavor) throws java.awt.datatransfer.UnsupportedFlavorException {
			if (!isDataFlavorSupported(flavor)) {
				throw new java.awt.datatransfer.UnsupportedFlavorException(flavor);
			}
			return image;
		}
	}

	@Override
	public void keyReleased(KeyEvent event) {
	}

	@Override
	public void keyTyped(KeyEvent event) {
	}
}
