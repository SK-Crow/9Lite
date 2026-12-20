/*
 * 9Lite FPS Control plugin (not RuneLite code).
 *
 * Shows the measured frame rate in the top-right corner of the game canvas
 * and applies the global and unfocused frame limits through the client's own
 * frame pacing (GlobalConfig.FPS_LIMIT and FPS_LIMIT_UNFOCUSED). The plugin
 * is off by default, like RuneLite's FPS Control.
 */
package net.runelite.client.plugins.fpscontrol;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.GameShell;
import rt4.GlobalConfig;

@PluginDescriptor(
	name = "FPS Control",
	description = "Show current FPS and/or set an FPS limit",
	tags = {"frames", "framerate", "limit", "overlay"},
	configName = FpsControlConfig.GROUP,
	enabledByDefault = false
)
public final class FpsControlPlugin extends Plugin implements OverlayPainter {
	private static final int MIN_FPS = 1;
	private static final int MAX_FPS = 360;
	private static final String FPS_SUFFIX = " FPS";
	private static final int MARGIN = 2;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugFpsControl");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private boolean active;
	private boolean savedLimits;
	private int savedFpsLimit;
	private int savedUnfocusedLimit;
	private boolean enforced;

	public FpsControlPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		if (!savedLimits) {
			savedFpsLimit = GlobalConfig.FPS_LIMIT;
			savedUnfocusedLimit = GlobalConfig.FPS_LIMIT_UNFOCUSED;
			savedLimits = true;
		}
		active = true;
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
		applyConfig();
	}

	@Override
	public void shutDown() {
		active = false;
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		if (savedLimits) {
			GlobalConfig.FPS_LIMIT = savedFpsLimit;
			GlobalConfig.FPS_LIMIT_UNFOCUSED = savedUnfocusedLimit;
			savedLimits = false;
		}
		enforced = false;
		if (GameShell.canvas != null) {
			GameShell.applyFpsConfig();
		}
		if (DEBUG) {
			System.out.println("FpsControl: stopped, restored fps=" + GlobalConfig.FPS_LIMIT
				+ " unfocused=" + GlobalConfig.FPS_LIMIT_UNFOCUSED);
		}
	}

	/** Re-reads the settings after a config change while the plugin is on. */
	public void reloadConfig() {
		if (active) {
			applyConfig();
		}
	}

	private void applyConfig() {
		if (configManager == null) {
			return;
		}
		final FpsControlConfig config = configManager.getConfig(FpsControlConfig.class);
		GlobalConfig.FPS_LIMIT = config.limitFps()
			? clampFps(config.maxFps()) : savedFpsLimit;
		GlobalConfig.FPS_LIMIT_UNFOCUSED = config.limitFpsUnfocused()
			? clampFps(config.maxFpsUnfocused()) : savedUnfocusedLimit;
		enforced = config.limitFps() || config.limitFpsUnfocused();
		if (GameShell.canvas != null) {
			GameShell.applyFpsConfig();
		}
		if (DEBUG) {
			System.out.println("FpsControl: " + snapshot());
		}
	}

	private String snapshot() {
		return "enforced=" + enforced
			+ " fps=" + GlobalConfig.FPS_LIMIT
			+ " unfocused=" + GlobalConfig.FPS_LIMIT_UNFOCUSED
			+ " focused=" + GameShell.focusIn;
	}

	static int clampFps(int fps) {
		return Math.max(MIN_FPS, Math.min(MAX_FPS, fps));
	}

	static String fpsLabel(int fps) {
		return fps + FPS_SUFFIX;
	}

	/** RuneLite's colour: red while a limit is enforced, yellow otherwise. */
	static Color indicatorColor(boolean focused, boolean limitFps, boolean limitFpsUnfocused) {
		return limitFps || (limitFpsUnfocused && !focused) ? Color.RED : Color.YELLOW;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		// The FPS indicator is drawn in the top pass, above every interface.
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		if (configManager == null) {
			return;
		}
		final FpsControlConfig config = configManager.getConfig(FpsControlConfig.class);
		if (!config.drawFps()) {
			return;
		}
		final String text = fpsLabel((int) Math.round(GameShell.framesPerSecond));
		final int width = graphics.textWidth(text);
		final int x = Math.max(MARGIN, graphics.getWidth() - width - MARGIN);
		final int y = graphics.lineBottom(MARGIN);
		graphics.drawStringLeft(text, x, y,
			indicatorColor(GameShell.focusIn, config.limitFps(), config.limitFpsUnfocused()));
	}

	/** Synthetic check for --fps-control-test, covering bounds, label, colour and config. */
	public static String fpsControlTestSummary() {
		final boolean ids = "fpscontrol".equals(FpsControlConfig.GROUP)
			&& clampFps(-5) == 1
			&& clampFps(1) == 1
			&& clampFps(50) == 50
			&& clampFps(360) == 360
			&& clampFps(999) == 360;
		final boolean labels = "0 FPS".equals(fpsLabel(0))
			&& "1 FPS".equals(fpsLabel(1))
			&& "20 FPS".equals(fpsLabel(20))
			&& "144 FPS".equals(fpsLabel(144));
		final boolean colors = Color.YELLOW.equals(indicatorColor(true, false, false))
			&& Color.YELLOW.equals(indicatorColor(false, false, false))
			&& Color.RED.equals(indicatorColor(true, true, false))
			&& Color.RED.equals(indicatorColor(false, true, false))
			&& Color.YELLOW.equals(indicatorColor(true, false, true))
			&& Color.RED.equals(indicatorColor(false, false, true));

		int oldLimit = GlobalConfig.FPS_LIMIT;
		int oldUnfocused = GlobalConfig.FPS_LIMIT_UNFOCUSED;
		boolean initial = false;
		boolean applied = false;
		boolean clamped = false;
		boolean restored = false;
		final java.io.File file = new java.io.File("9lite-fps-control-summary.json");
		file.delete();
		try {
			final ConfigManager configManager = new ConfigManager(file);
			GlobalConfig.FPS_LIMIT = 60;
			GlobalConfig.FPS_LIMIT_UNFOCUSED = -1;
			final FpsControlPlugin plugin = new FpsControlPlugin(configManager, null);
			plugin.startUp();
			initial = GlobalConfig.FPS_LIMIT == 60
				&& GlobalConfig.FPS_LIMIT_UNFOCUSED == -1
				&& plugin.snapshot().equals("enforced=false fps=60 unfocused=-1 focused=true");

			configManager.setConfiguration("fpscontrol", "limitFps", true);
			configManager.setConfiguration("fpscontrol", "maxFps", 120);
			configManager.setConfiguration("fpscontrol", "limitFpsUnfocused", true);
			configManager.setConfiguration("fpscontrol", "maxFpsUnfocused", 30);
			plugin.reloadConfig();
			applied = GlobalConfig.FPS_LIMIT == 120
				&& GlobalConfig.FPS_LIMIT_UNFOCUSED == 30
				&& "enforced=true fps=120 unfocused=30 focused=true".equals(plugin.snapshot());

			configManager.setConfiguration("fpscontrol", "maxFps", 999);
			configManager.setConfiguration("fpscontrol", "maxFpsUnfocused", 0);
			plugin.reloadConfig();
			clamped = GlobalConfig.FPS_LIMIT == 360
				&& GlobalConfig.FPS_LIMIT_UNFOCUSED == 1
				&& "enforced=true fps=360 unfocused=1 focused=true".equals(plugin.snapshot());

			plugin.shutDown();
			restored = GlobalConfig.FPS_LIMIT == 60
				&& GlobalConfig.FPS_LIMIT_UNFOCUSED == -1
				&& !plugin.isActive();
		} finally {
			GlobalConfig.FPS_LIMIT = oldLimit;
			GlobalConfig.FPS_LIMIT_UNFOCUSED = oldUnfocused;
			file.delete();
		}
		return "ids=" + ids
			+ " labels=" + labels
			+ " colors=" + colors
			+ " initial=" + initial
			+ " applied=" + applied
			+ " clamped=" + clamped
			+ " restored=" + restored;
	}

	boolean isActive() {
		return active;
	}
}
