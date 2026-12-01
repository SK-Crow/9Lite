/*
 * 9Lite logout timer (not RuneLite code).
 *
 * RuneLite's LogoutTimerPlugin shows how long until the client logs out from
 * inactivity, and resets the clock when the player moves the mouse or presses a
 * key. The client here has its own idle logout, but it does not expose the
 * countdown, so this tracks the same two inputs itself - the mouse position the
 * client already reads, and its pressed-key table - against a configured
 * timeout and draws the time left.
 *
 * The notice is a small panel that only appears in the last minute, or all the
 * time when the setting asks for it, so it does not sit on the game view for a
 * whole session.
 */
package net.runelite.client.plugins.logouttimer;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import plugin.api.API;
import rt4.Camera;
import rt4.Keyboard;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Logout Timer",
	description = "Shows how long until the client logs out for being idle",
	tags = {"overlay", "idle", "logout", "afk"},
	configName = "logouttimer"
)
public final class LogoutTimerPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color WARNING_COLOR = new Color(220, 50, 50);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private long lastActivity;
	private int lastMouseX = -1;
	private int lastMouseY = -1;
	private boolean lastKeyDown;

	public LogoutTimerPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		lastActivity = System.currentTimeMillis();
		lastMouseX = -1;
		lastMouseY = -1;
		lastKeyDown = false;
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final LogoutTimerConfig config = configManager.getConfig(LogoutTimerConfig.class);
		observeInput();
		final long timeout = Math.max(60, config.timeoutSeconds()) * 1000L;
		final long remaining = timeout - (System.currentTimeMillis() - lastActivity);
		if (remaining <= 0) {
			return;
		}
		final int seconds = (int) ((remaining + 999) / 1000);
		if (!config.alwaysShow() && seconds > 60) {
			return;
		}

		final String text = "Logout in " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
		final int width = graphics.textWidth(text) + PANEL_PADDING * 2;
		final int height = graphics.textHeight() + PANEL_PADDING * 2;
		final int x = Camera.viewportX + Camera.viewportWidth - PANEL_MARGIN - width;
		final int y = Camera.viewportY + Camera.viewportHeight - PANEL_MARGIN - height - PanelLayout.place(height);
		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		graphics.drawStringLeft(text, x + PANEL_PADDING, y + PANEL_PADDING,
			seconds <= 15 ? WARNING_COLOR : TEXT_COLOR);
	}

	/** Any mouse movement or held key restarts the clock. */
	private void observeInput() {
		final int mouseX = API.GetMouseX();
		final int mouseY = API.GetMouseY();
		if (mouseX != lastMouseX || mouseY != lastMouseY) {
			lastMouseX = mouseX;
			lastMouseY = mouseY;
			lastActivity = System.currentTimeMillis();
		}
		boolean keyDown = false;
		for (boolean pressed : Keyboard.pressedKeys) {
			if (pressed) {
				keyDown = true;
				break;
			}
		}
		if (keyDown || lastKeyDown) {
			lastActivity = System.currentTimeMillis();
		}
		lastKeyDown = keyDown;
	}
}
