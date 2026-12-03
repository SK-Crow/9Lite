/*
 * 9Lite shell entry point (not RuneLite code).
 *
 * Phase 3 step 3a: build the vendored ClientUI around a placeholder RT4 client
 * adapter, so the real shell window can be proven before the game is attached.
 */
package net.runelite.client;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.name.Names;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.xptracker.XpSource;
import net.runelite.client.plugins.xptracker.XpTrackerPlugin;
import net.runelite.client.rt4.Rt4ClientAdapter;
import net.runelite.client.rt4.Rt4EventBridge;
import net.runelite.client.ui.ClientUI;
import net.runelite.client.ui.LiteNavigation;

public final class LiteUI {
	private static final String TITLE = "9Lite";

	private LiteUI() {
	}

	public static void main(String[] args) throws Exception {
		if (hasArg(args, "--config-self-test")) {
			configSelfTest();
			return;
		}
		if (hasArg(args, "--config-panel-test")) {
			configPanelTest();
			return;
		}
		if (hasArg(args, "--plugin-test")) {
			pluginTest();
			return;
		}
		if (hasArg(args, "--plugin-toggle-test")) {
			pluginToggleTest();
			return;
		}
		if (hasArg(args, "--xp-tracker-test")) {
			xpTrackerTest();
			return;
		}
		if (hasArg(args, "--camera-test")) {
			cameraTest();
			return;
		}
		if (hasArg(args, "--keyremap-test")) {
			keyRemapTest();
			return;
		}
		if (hasArg(args, "--progress-bar-test")) {
			progressBarTest();
			return;
		}
		if (hasArg(args, "--icons-test")) {
			iconsTest();
			return;
		}
		if (hasArg(args, "--tile-test")) {
			tileConfigTest();
			return;
		}

		// --command "to lumbridge": run one :: command once the player is in the
		// world, without going through the chatbox. The tutorial's script dialogue
		// owns the chat line, so a headless session cannot type a command at all,
		// and this is how the test account gets off the island and gets items.
		final String startupCommand = argValue(args, "--command");
		if (startupCommand != null) {
			Rt4EventBridge.requestCommand(startupCommand);
		}

		long smokeTestMillis = smokeTestMillis(args);

		// RuneLite installs its look and feel before it builds the client and any
		// plugin panels. Installing it later leaves those panels with the platform
		// look and feel (Metal draws a border around their scroll panes), so it has
		// to happen before the plugin manager creates the first panel.
		net.runelite.client.ui.laf.RuneLiteLAF.setup();

		Rt4ClientAdapter client = new Rt4ClientAdapter();
		client.startGame();
		ConfigManager configManager = new ConfigManager();
		// Queued work runs from the game tick, and a supplier that returns false is
		// run again next tick (RuneLite's contract); see Rt4ClientThread.
		net.runelite.client.rt4.Rt4ClientThread clientThread =
			new net.runelite.client.rt4.Rt4ClientThread();

		Injector injector = Guice.createInjector(new AbstractModule() {
			@Override
			protected void configure() {
				bind(Client.class).toInstance(client);
				bind(ConfigManager.class).toInstance(configManager);
				// 9Lite: this used to be `new RuneLiteConfig() {}` - the interface's own
				// defaults - so every option in the Configuration panel's RuneLite group
				// (Resize type, Lock window size, Contain in screen, Sidebar toggle key,
				// ...) was stored and shown by the panel but never seen by ClientUI,
				// which went on using the defaults. The proxy from ConfigManager reads
				// and writes the same store the panel does.
				bind(RuneLiteConfig.class).toInstance(configManager.getConfig(RuneLiteConfig.class));
				bind(ClientThread.class).toInstance(clientThread);
				bindConstant().annotatedWith(Names.named("safeMode")).to(false);
				bindConstant().annotatedWith(Names.named("runelite.title")).to(TITLE);
			}
		});

		EventBus eventBus = injector.getInstance(EventBus.class);
		configManager.setEventBus(eventBus);
		// One layer for every plugin that draws on the game view; the client paints
		// it from inside its own frame (see OverlayLayer).
		net.runelite.client.plugins.overlay.OverlayLayer overlayLayer =
			new net.runelite.client.plugins.overlay.OverlayLayer();
		net.runelite.client.plugins.lite.LitePluginManager pluginManager =
			new net.runelite.client.plugins.lite.LitePluginManager(configManager, eventBus, overlayLayer);
		// RT4 has no mixin layer, so the client's key events are handed to the
		// KeyManager here: RuneLite's ClientMixin hook, in the same place.
		net.runelite.client.rt4.Rt4KeyBridge.install(pluginManager.getKeyManager());
		pluginManager.applyEnabled();

		// RT4 has no event bus of its own: the bridge forwards the client's game
		// tick, game state changes and stat updates onto it.
		Rt4EventBridge eventBridge = new Rt4EventBridge(eventBus);
		eventBridge.setOverlayLayer(overlayLayer);
		eventBridge.setClientThread(clientThread);
		eventBridge.install();
		if (hasArg(args, "--event-log")) {
			eventBus.register(new EventLogger());
		}

		ClientUI clientUI = injector.getInstance(ClientUI.class);
		eventBus.register(clientUI);
		clientUI.init();
		LiteNavigation.install(clientUI, configManager, pluginManager);
		clientUI.show();

		if (smokeTestMillis > 0) {
			Thread.sleep(smokeTestMillis);
			System.exit(0);
		}
	}

	private static boolean hasArg(String[] args, String name) {
		for (String arg : args) {
			if (name.equals(arg)) {
				return true;
			}
		}
		return false;
	}

	/** The argument following {@code name}, or null when it is absent. */
	private static String argValue(String[] args, String name) {
		for (int i = 0; i + 1 < args.length; i++) {
			if (name.equals(args[i])) {
				return args[i + 1];
			}
		}
		return null;
	}

	/**
	 * Starts and stops every registered plugin in turn with no game running and
	 * reports any that throw on the way. `setEnabled` catches the exception and
	 * prints `Could not start <name>: ...`, so the check counts those lines; this
	 * is the smoke test that would have caught the null canvas in
	 * {@code API.AddMouseListener} instead of a player finding it.
	 */
	private static void pluginToggleTest() {
		java.io.File file = new java.io.File("9lite-plugin-toggle-test.json");
		file.delete();
		ConfigManager configManager = new ConfigManager(file);
		net.runelite.client.eventbus.EventBus eventBus = new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		net.runelite.client.plugins.lite.LitePluginManager manager =
			new net.runelite.client.plugins.lite.LitePluginManager(configManager, eventBus,
				new net.runelite.client.plugins.overlay.OverlayLayer());

		java.io.ByteArrayOutputStream errors = new java.io.ByteArrayOutputStream();
		java.io.PrintStream realErr = System.err;
		int started = 0;
		int stopped = 0;
		System.setErr(new java.io.PrintStream(errors, true));
		try {
			for (net.runelite.client.plugins.lite.LitePluginManager.PluginEntry entry : manager.getEntries()) {
				manager.setEnabled(entry, true);
				started++;
				manager.setEnabled(entry, false);
				stopped++;
			}
		} finally {
			System.setErr(realErr);
		}

		String log = errors.toString();
		java.util.List<String> failures = new java.util.ArrayList<>();
		for (String line : log.split("\\R")) {
			if (line.startsWith("Could not ")) {
				failures.add(line);
			}
		}
		System.out.println("plugin-toggle-test plugins=" + manager.getEntries().size()
			+ " started=" + started + " stopped=" + stopped + " failures=" + failures.size());
		for (String failure : failures) {
			System.out.println("plugin-toggle-test " + failure);
		}
		file.delete();
	}

	private static void pluginTest() {
		java.io.File file = new java.io.File("9lite-plugin-test.json");
		file.delete();

		ConfigManager configManager = new ConfigManager(file);
		net.runelite.client.eventbus.EventBus eventBus = new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		net.runelite.client.plugins.lite.LitePluginManager manager =
			new net.runelite.client.plugins.lite.LitePluginManager(configManager, eventBus,
				new net.runelite.client.plugins.overlay.OverlayLayer());
		manager.applyEnabled();

		System.out.println("plugin-test default cameraSpeed=" + rt4.GlobalConfig.CAMERA_SPEED
			+ " rightClickMoves=" + rt4.GlobalConfig.CAMERA_RIGHT_CLICK_MOVES);
		configManager.setConfiguration("camera", "cameraSpeed", "2.5");
		configManager.setConfiguration("camera", "rightClickMovesCamera", true);
		System.out.println("plugin-test cameraSpeed=" + rt4.GlobalConfig.CAMERA_SPEED
			+ " rightClickMoves=" + rt4.GlobalConfig.CAMERA_RIGHT_CLICK_MOVES);
		configManager.setConfiguration("graphics", "fpsLimit", 30);
		System.out.println("plugin-test fpsLimit=" + rt4.GlobalConfig.FPS_LIMIT);
		configManager.setConfiguration("graphics", "vsync", true);
		System.out.println("plugin-test vsync=" + rt4.GlobalConfig.VSYNC);

		net.runelite.client.plugins.lite.LitePluginManager.PluginEntry camera = manager.getEntry("camera");
		manager.setEnabled(camera, false);
		configManager.setConfiguration("camera", "cameraSpeed", "3.5");
		System.out.println("plugin-test disabled cameraSpeed=" + rt4.GlobalConfig.CAMERA_SPEED);
		manager.setEnabled(camera, true);
		System.out.println("plugin-test re-enabled cameraSpeed=" + rt4.GlobalConfig.CAMERA_SPEED);
		System.out.println("plugin-test persisted enabled=" + manager.isEnabled(camera));
		file.delete();
	}

	/**
	 * Feeds real AWT mouse events into rt4.Mouse and prints what the camera did,
	 * for checking RuneLite Camera plugin's button rules without a world: two
	 * camera units per pixel times Camera speed, the invert flags, the middle
	 * press and the right-press remapping.
	 */
	private static void cameraTest() {
		rt4.Camera.viewportX = 0;
		rt4.Camera.viewportY = 0;
		rt4.Camera.viewportWidth = 512;
		rt4.Camera.viewportHeight = 334;

		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(110, 100);
		System.out.println("camera-test middle dx10 dyaw=" + (int) rt4.Camera.yawTarget);

		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(100, 110);
		System.out.println("camera-test middle dy10 dpitch=" + (int) (rt4.Camera.pitchTarget - 128));

		rt4.GlobalConfig.CAMERA_SPEED = 2.0d;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(110, 100);
		System.out.println("camera-test speed2 dx10 dyaw=" + (int) rt4.Camera.yawTarget);

		rt4.GlobalConfig.CAMERA_INVERT_YAW = true;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(110, 100);
		System.out.println("camera-test invertYaw dx10 dyaw=" + (int) rt4.Camera.yawTarget);
		rt4.GlobalConfig.CAMERA_SPEED = 1.0d;
		rt4.GlobalConfig.CAMERA_INVERT_YAW = false;

		rt4.Camera.viewportWidth = 0;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(110, 100);
		System.out.println("camera-test offView dx10 dyaw=" + (int) rt4.Camera.yawTarget);
		rt4.Camera.viewportWidth = 512;

		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON3, 100, 100);
		drag(110, 100);
		System.out.println("camera-test rmbDefault dyaw=" + (int) rt4.Camera.yawTarget
			+ " click=" + rt4.Mouse.pendingClickButton);

		rt4.GlobalConfig.CAMERA_RIGHT_CLICK_MOVES = true;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON3, 100, 100);
		drag(110, 100);
		System.out.println("camera-test rmbEmptyMenu dyaw=" + (int) rt4.Camera.yawTarget
			+ " click=" + rt4.Mouse.pendingClickButton);

		rt4.MiniMenu.size = 1;
		rt4.MiniMenu.actions[0] = rt4.MiniMenu.LOC_ACTION_1;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON3, 100, 100);
		drag(110, 100);
		System.out.println("camera-test rmbObject dyaw=" + (int) rt4.Camera.yawTarget
			+ " click=" + rt4.Mouse.pendingClickButton);

		rt4.GlobalConfig.CAMERA_MIDDLE_CLICK_MENU = true;
		resetCamera();
		press(java.awt.event.MouseEvent.BUTTON2, 100, 100);
		drag(110, 100);
		System.out.println("camera-test mbMenu dyaw=" + (int) rt4.Camera.yawTarget
			+ " click=" + rt4.Mouse.pendingClickButton);

		rt4.GlobalConfig.CAMERA_MIDDLE_CLICK_MENU = false;
		rt4.GlobalConfig.CAMERA_RIGHT_CLICK_MOVES = false;
		rt4.MiniMenu.size = 0;
		resetCamera();
	}

	/**
	 * Prints every sidebar icon's size and colour count, so a copied RuneLite PNG
	 * can be told apart from the drawn fallback (a handful of flat colours), and
	 * checks that a missing resource falls back instead of failing.
	 */
	private static void iconsTest() {
		String[] plugins = {"camera", "graphics", "grounditems", "tileindicators", "keyremapping", "xptracker"};
		for (String plugin : plugins) {
			printIcon("plugin " + plugin, net.runelite.client.ui.LiteIcons.forPlugin(plugin, ""));
		}
		printIcon("configuration", net.runelite.client.ui.LiteIcons.CONFIG);
		printIcon("xptracker (RuneLite PNG)",
			net.runelite.client.ui.LiteIcons.forPlugin("xptracker", "/skill_icons/overall.png"));
		printIcon("xptracker (missing path)",
			net.runelite.client.ui.LiteIcons.forPlugin("xptracker", "/icons/does-not-exist.png"));
	}

	private static void printIcon(String name, java.awt.image.BufferedImage image) {
		java.util.Set<Integer> colours = new java.util.HashSet<>();
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				colours.add(image.getRGB(x, y));
			}
		}
		System.out.println("icons-test " + name + "=" + image.getWidth() + "x" + image.getHeight()
			+ " colours=" + colours.size());
	}

	/**
	 * Prints the XP tracker progress bar's geometry and draws it.
	 *
	 * <p>RuneLite's ProgressBar assumes its own RuneScape font, where a capital
	 * fills the ascent down to the descent; the shell substitutes a system font in
	 * which it does not, so the bar derives its own insets from the cap height.
	 * This prints the font metrics, the bar and label bounds, and renders the bar
	 * to a PNG.</p>
	 */
	/**
	 * Prints what the tile indicators config resolves to for the saved settings,
	 * without starting the client: the stored value, the defaults behind it, and
	 * the colour and border values the overlay draws with.
	 */
	private static void tileConfigTest() {
		net.runelite.client.config.ConfigManager manager = new net.runelite.client.config.ConfigManager();
		System.out.println("tile-test file=" + manager.getFile());
		System.out.println("tile-test stored highlightCurrentTile="
			+ manager.getConfiguration("tileindicators", "highlightCurrentTile"));
		net.runelite.client.plugins.tileindicators.TileIndicatorsConfig config =
			manager.getConfig(net.runelite.client.plugins.tileindicators.TileIndicatorsConfig.class);
		System.out.println("tile-test current=" + config.highlightCurrentTile()
			+ " destination=" + config.highlightDestinationTile()
			+ " hovered=" + config.highlightHoveredTile());
		System.out.println("tile-test destination colour=" + config.highlightDestinationColor()
			+ " alpha=" + config.highlightDestinationColor().getAlpha()
			+ " fill=" + config.destinationTileFillColor() + " alpha=" + config.destinationTileFillColor().getAlpha()
			+ " border=" + config.destinationTileBorderWidth());
		System.out.println("tile-test current colour=" + config.highlightCurrentColor()
			+ " alpha=" + config.highlightCurrentColor().getAlpha()
			+ " fill=" + config.currentTileFillColor() + " alpha=" + config.currentTileFillColor().getAlpha());
		System.out.println("tile-test hovered colour=" + config.highlightHoveredColor()
			+ " alpha=" + config.highlightHoveredColor().getAlpha());
		// A walk that ends where the player already stands must not stack the two
		// fills; a walk to any other tile keeps its own marker.
		boolean overlapHidden = config.highlightCurrentTile()
			&& net.runelite.client.plugins.tileindicators.TileIndicatorsPlugin.sameTile(
				new int[]{55, 54}, new int[]{55, 54});
		boolean neighbourKept = !(config.highlightCurrentTile()
			&& net.runelite.client.plugins.tileindicators.TileIndicatorsPlugin.sameTile(
				new int[]{57, 51}, new int[]{55, 54}));
		boolean clearedKept = !(config.highlightCurrentTile()
			&& net.runelite.client.plugins.tileindicators.TileIndicatorsPlugin.sameTile(
				null, new int[]{55, 54}));
		System.out.println("tile-test destination on the current tile hidden=" + overlapHidden
			+ " neighbour drawn=" + neighbourKept + " cleared flag drawn=" + clearedKept);
	}

	private static void progressBarTest() {
		net.runelite.client.ui.components.ProgressBar bar =
			new net.runelite.client.ui.components.ProgressBar();
		bar.setMaximumValue(100);
		bar.setValue(50);
		bar.setLeftLabel("Lvl. 9");
		bar.setCenterLabel("50,00%");
		bar.setRightLabel("Lvl. 10");

		javax.swing.JPanel wrapper = new javax.swing.JPanel(new java.awt.BorderLayout());
		wrapper.setBorder(new javax.swing.border.EmptyBorder(0, 7, 7, 7));
		wrapper.add(bar, java.awt.BorderLayout.CENTER);
		wrapper.setSize(182, wrapper.getPreferredSize().height);
		wrapper.doLayout();
		bar.doLayout();

		java.awt.Font font = net.runelite.client.ui.FontManager.getRunescapeSmallFont();
		java.awt.FontMetrics metrics = bar.getFontMetrics(font);
		System.out.println("progress-bar-test font=" + font.getFontName() + " size=" + font.getSize2D()
			+ " ascent=" + metrics.getAscent() + " descent=" + metrics.getDescent()
			+ " height=" + metrics.getHeight());
		System.out.println("progress-bar-test wrapper=" + wrapper.getWidth() + "x" + wrapper.getHeight()
			+ " bar=" + bar.getWidth() + "x" + bar.getHeight()
			+ " barPref=" + bar.getPreferredSize().width + "x" + bar.getPreferredSize().height);
		for (java.awt.Component label : bar.getComponents()) {
			System.out.println("progress-bar-test label=[" + ((javax.swing.JLabel) label).getText()
				+ "] bounds=" + label.getBounds()
				+ " pref=" + label.getPreferredSize().width + "x" + label.getPreferredSize().height
				+ " textHeight=" + label.getFontMetrics(label.getFont()).getHeight());
		}

		java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
			Math.max(1, wrapper.getWidth()), Math.max(1, wrapper.getHeight()),
			java.awt.image.BufferedImage.TYPE_INT_RGB);
		java.awt.Graphics2D graphics = image.createGraphics();
		graphics.setColor(net.runelite.client.ui.ColorScheme.DARKER_GRAY_COLOR);
		graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
		wrapper.paint(graphics);
		graphics.dispose();
		java.io.File out = new java.io.File(System.getProperty("java.io.tmpdir"), "xp-progress-bar.png");
		try {
			javax.imageio.ImageIO.write(image, "png", out);
		} catch (java.io.IOException ex) {
			throw new IllegalStateException(ex);
		}
		System.out.println("progress-bar-test wrote " + out + " " + image.getWidth() + "x" + image.getHeight());
	}

	/**
	 * Runs the Key Remapping plugin against a stand-in chatbox and synthetic key
	 * events: the WASD remap, the Press Enter to Chat lock, the Escape and
	 * Backspace transitions, the dialog guard, and the keybind config round trip.
	 */
	private static void keyRemapTest() {
		java.io.File file = new java.io.File("9lite-keyremap-test.json");
		file.delete();

		net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		net.runelite.client.eventbus.EventBus eventBus = new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		net.runelite.client.input.KeyManager keyManager =
			new net.runelite.client.input.KeyManager(null, eventBus);
		net.runelite.client.plugins.keyremapping.KeyRemappingPlugin plugin =
			new net.runelite.client.plugins.keyremapping.KeyRemappingPlugin(keyManager, configManager);
		net.runelite.client.plugins.keyremapping.KeyRemappingConfig config =
			configManager.getConfig(net.runelite.client.plugins.keyremapping.KeyRemappingConfig.class);

		// The chatbox input line RT4 provides once the chatbox interface is loaded.
		rt4.Component input = new rt4.Component();
		input.id = rt4.ChatInput.INPUT_COMPONENT;
		input.onKey = new Object[]{"chatbox"};
		input.text = rt4.JagString.parse("camtester<img=3>: <col=0000ff>*");
		rt4.InterfaceList.components = new rt4.Component[745][];
		rt4.InterfaceList.components[137] = new rt4.Component[52];
		rt4.InterfaceList.components[137][51] = input;

		plugin.startUp();
		rt4.ChatInput.lock();
		rt4.ChatInput.apply();
		System.out.println("keyremap-test defaults up=" + java.awt.event.KeyEvent.getKeyText(config.up().getKeyCode())
			+ " down=" + java.awt.event.KeyEvent.getKeyText(config.down().getKeyCode())
			+ " left=" + java.awt.event.KeyEvent.getKeyText(config.left().getKeyCode())
			+ " right=" + java.awt.event.KeyEvent.getKeyText(config.right().getKeyCode())
			+ " cameraRemap=" + config.cameraRemap()
			+ " enabledByDefault=" + plugin.getClass()
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault());
		System.out.println("keyremap-test locked text=" + input.text);

		java.awt.event.KeyEvent w = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_W, 'w');
		keyManager.processKeyPressed(w);
		java.awt.event.KeyEvent typedW = key(java.awt.event.KeyEvent.KEY_TYPED, java.awt.event.KeyEvent.VK_UNDEFINED, 'w');
		keyManager.processKeyTyped(typedW);
		System.out.println("keyremap-test lockedW key=" + java.awt.event.KeyEvent.getKeyText(w.getKeyCode())
			+ " char=" + (int) w.getKeyChar() + " typedConsumed=" + typedW.isConsumed());
		keyManager.processKeyReleased(key(java.awt.event.KeyEvent.KEY_RELEASED, java.awt.event.KeyEvent.VK_W, 'w'));

		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n'));
		rt4.ChatInput.apply();
		System.out.println("keyremap-test enter locked=" + rt4.ChatInput.isLocked() + " text=" + input.text);

		java.awt.event.KeyEvent typingW = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_W, 'w');
		keyManager.processKeyPressed(typingW);
		System.out.println("keyremap-test typingW key=" + java.awt.event.KeyEvent.getKeyText(typingW.getKeyCode()));
		keyManager.processKeyReleased(key(java.awt.event.KeyEvent.KEY_RELEASED, java.awt.event.KeyEvent.VK_W, 'w'));

		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ESCAPE, (char) 27));
		rt4.ChatInput.apply();
		System.out.println("keyremap-test escape locked=" + rt4.ChatInput.isLocked() + " text=" + input.text);

		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n'));
		rt4.ChatInput.apply();
		// The chat script keeps its own copy of the typed text (%varclientstring_1)
		// and the backspace that ends typing is blocked from it, so the copy has to
		// be emptied along with the line or it comes back with the next key.
		rt4.VarcDomain.varcstrs[1] = rt4.JagString.parse("x");
		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_BACK_SPACE, '\b'));
		System.out.println("keyremap-test backspaceOnEmpty locked=" + rt4.ChatInput.isLocked()
			+ " scriptText=[" + rt4.VarcDomain.varcstrs[1] + "]");

		// Enter with nothing typed closes the line and never reaches the chat
		// script, so quick chat cannot open from the keyboard.
		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n'));
		java.awt.event.KeyEvent emptyEnter = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n');
		keyManager.processKeyPressed(emptyEnter);
		System.out.println("keyremap-test emptyEnter consumed=" + emptyEnter.isConsumed()
			+ " locked=" + rt4.ChatInput.isLocked());

		// Enter with text is left to the chat script so it can send, and the prompt
		// returns once the script has cleared the line.
		keyManager.processKeyPressed(key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n'));
		input.text = rt4.JagString.parse("camtester<img=3>: <col=0000ff>hello*");
		java.awt.event.KeyEvent sendEnter = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n');
		keyManager.processKeyPressed(sendEnter);
		System.out.println("keyremap-test sendEnter consumed=" + sendEnter.isConsumed()
			+ " locked=" + rt4.ChatInput.isLocked());
		input.text = rt4.JagString.parse("camtester<img=3>: <col=0000ff>*");
		rt4.ChatInput.apply();
		System.out.println("keyremap-test afterSend locked=" + rt4.ChatInput.isLocked()
			+ " text=" + input.text);

		// A left click on the chatbox line focuses the text line; quick chat keeps
		// its right-click entries (op 2 and up) and anything else is left alone.
		rt4.ChatInput.lock();
		System.out.println("keyremap-test clickLine op1=" + rt4.ChatInput.clickFocusesChat(137 << 16 | 52, 1)
			+ " locked=" + rt4.ChatInput.isLocked()
			+ " op2=" + rt4.ChatInput.clickFocusesChat(137 << 16 | 52, 2)
			+ " elsewhere=" + rt4.ChatInput.clickFocusesChat(137 << 16 | 51, 1));

		configManager.setConfiguration("keyremapping", "cameraRemap", false);
		rt4.ChatInput.lock();
		java.awt.event.KeyEvent noRemap = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_W, 'w');
		keyManager.processKeyPressed(noRemap);
		System.out.println("keyremap-test remapOff key=" + java.awt.event.KeyEvent.getKeyText(noRemap.getKeyCode()));

		configManager.setConfiguration("keyremapping", "cameraRemap", true);
		configManager.setConfiguration("keyremapping", "fkeyRemap", true);
		rt4.ChatInput.lock();
		java.awt.event.KeyEvent fkey = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_1, '1');
		keyManager.processKeyPressed(fkey);
		System.out.println("keyremap-test fkeyRemap key=" + java.awt.event.KeyEvent.getKeyText(fkey.getKeyCode()));

		// A dialog with its own key hook: F-keys stay as number keys.
		rt4.Component dialog = new rt4.Component();
		dialog.id = 744 << 16 | 134;
		dialog.onKey = new Object[]{"dialog"};
		rt4.InterfaceList.components[744] = new rt4.Component[135];
		rt4.InterfaceList.components[744][134] = dialog;
		java.awt.event.KeyEvent dialogKey = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_1, '1');
		keyManager.processKeyPressed(dialogKey);
		System.out.println("keyremap-test fkeyInDialog key=" + java.awt.event.KeyEvent.getKeyText(dialogKey.getKeyCode())
			+ " dialogOpen=" + rt4.ChatInput.isDialogOpen());

		// A dialog with its own input (2009scape's "Enter the amount" box) owns
		// Enter: the key is left for it and no chat line opens over it.
		java.awt.event.KeyEvent dialogEnter = key(java.awt.event.KeyEvent.KEY_PRESSED, java.awt.event.KeyEvent.VK_ENTER, '\n');
		keyManager.processKeyPressed(dialogEnter);
		System.out.println("keyremap-test enterInDialog consumed=" + dialogEnter.isConsumed()
			+ " locked=" + rt4.ChatInput.isLocked());

		configManager.setConfiguration("keyremapping", "up",
			new net.runelite.client.config.ModifierlessKeybind(java.awt.event.KeyEvent.VK_I, 0));
		net.runelite.client.plugins.keyremapping.KeyRemappingConfig reloaded =
			new net.runelite.client.config.ConfigManager(file)
				.getConfig(net.runelite.client.plugins.keyremapping.KeyRemappingConfig.class);
		System.out.println("keyremap-test persistedUp=" + java.awt.event.KeyEvent.getKeyText(reloaded.up().getKeyCode()));

		plugin.shutDown();
		rt4.InterfaceList.components = null;
		rt4.ChatInput.unlock();
		file.delete();
	}

	private static java.awt.event.KeyEvent key(int id, int keyCode, char keyChar) {
		java.awt.event.KeyEvent event = new java.awt.event.KeyEvent(new java.awt.Canvas(), id,
			System.currentTimeMillis(), 0, keyCode, keyChar);
		// Synthetic events have no extended key code, which the keybind matching
		// uses; real AWT events carry one.
		try {
			java.lang.reflect.Field field = java.awt.event.KeyEvent.class.getDeclaredField("extendedKeyCode");
			field.setAccessible(true);
			field.setInt(event, keyCode);
		} catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
		return event;
	}

	private static void resetCamera() {
		release(java.awt.event.MouseEvent.BUTTON2);
		release(java.awt.event.MouseEvent.BUTTON3);
		rt4.Camera.applyMouseDrag();
		rt4.Camera.yawTarget = 0;
		rt4.Camera.pitchTarget = 128;
		rt4.Mouse.pendingClickButton = 0;
	}

	private static void press(int button, int x, int y) {
		int mask = button == java.awt.event.MouseEvent.BUTTON3
			? java.awt.event.MouseEvent.BUTTON3_DOWN_MASK
			: java.awt.event.MouseEvent.BUTTON2_DOWN_MASK;
		rt4.Mouse.instance.mousePressed(mouseEvent(java.awt.event.MouseEvent.MOUSE_PRESSED, x, y, mask, button));
	}

	private static void drag(int x, int y) {
		rt4.Mouse.instance.mouseDragged(mouseEvent(java.awt.event.MouseEvent.MOUSE_DRAGGED, x, y, 0, java.awt.event.MouseEvent.NOBUTTON));
		rt4.Camera.applyMouseDrag();
	}

	private static void release(int button) {
		rt4.Mouse.instance.mouseReleased(mouseEvent(java.awt.event.MouseEvent.MOUSE_RELEASED, 100, 100, 0, button));
	}

	private static java.awt.event.MouseEvent mouseEvent(int id, int x, int y, int modifiersEx, int button) {
		return new java.awt.event.MouseEvent(new java.awt.Canvas(), id, System.currentTimeMillis(), modifiersEx, x, y, 1, false, button);
	}

	/**
	 * Drives the XP tracker with synthetic experience values, so its counters can
	 * be checked without a logged-in game. Expected: 500 woodcutting xp and one
	 * level up from levels 10 to 11.
	 */
	private static void pumpEdt() {
		try {
			javax.swing.SwingUtilities.invokeAndWait(() -> {
			});
		} catch (InterruptedException | java.lang.reflect.InvocationTargetException ex) {
			System.out.println("xp-tracker-test edt=" + ex);
		}
	}

	private static void xpTrackerTest() {
		java.io.File file = new java.io.File("9lite-xp-tracker-test.json");
		file.delete();

		ConfigManager configManager = new ConfigManager(file);
		EventBus eventBus = new EventBus();
		configManager.setEventBus(eventBus);

		FakeXpSource source = new FakeXpSource();
		XpTrackerPlugin plugin = new XpTrackerPlugin(source, configManager);
		eventBus.register(plugin);
		plugin.startUp();

		Skill skill = Skill.WOODCUTTING;
		source.level[skill.ordinal()] = 10;
		source.xp[skill.ordinal()] = 1000;
		source.account = 111L;
		source.loggedIn = true;

		GameStateChanged login = new GameStateChanged();
		login.setGameState(GameState.LOGGED_IN);
		eventBus.post(login);
		eventBus.post(new GameTick());

		source.xp[skill.ordinal()] = 1150;
		eventBus.post(new StatChanged(skill, 1150, 10, 10));
		source.xp[skill.ordinal()] = 1400;
		eventBus.post(new StatChanged(skill, 1400, 10, 10));

		source.level[skill.ordinal()] = 11;
		source.xp[skill.ordinal()] = 1500;
		eventBus.post(new StatChanged(skill, 1500, 11, 11));
		eventBus.post(new GameTick());

		System.out.println("xp-tracker-test gained=" + plugin.getGained(skill));
		System.out.println("xp-tracker-test level=" + plugin.getBaseLevel(skill));
		System.out.println("xp-tracker-test untouched=" + plugin.getGained(Skill.MINING));
		System.out.println("xp-tracker-test rate=" + plugin.getRate(skill));

		// A region load: RT4 goes LOADING then LOGGED_IN again, same character.
		GameStateChanged loading = new GameStateChanged();
		loading.setGameState(GameState.LOADING);
		eventBus.post(loading);
		eventBus.post(login);
		System.out.println("xp-tracker-test region-load=" + plugin.getGained(skill));

		// A logout and back in: the same character keeps its session.
		GameStateChanged loginScreen = new GameStateChanged();
		loginScreen.setGameState(GameState.LOGIN_SCREEN);
		eventBus.post(loginScreen);
		eventBus.post(login);
		System.out.println("xp-tracker-test relogin=" + plugin.getGained(skill));

		// Reset All keeps tracking instead of waiting for the next login.
		source.xp[skill.ordinal()] = 1600;
		plugin.reset();
		source.xp[skill.ordinal()] = 1650;
		eventBus.post(new StatChanged(skill, 1650, 11, 11));
		System.out.println("xp-tracker-test after-reset=" + plugin.getGained(skill));

		// The panel keeps what it is showing across a sidebar tab switch: switching
		// away and back only re-reads the plugin state.
		pumpEdt();
		System.out.println("xp-tracker-test shown-before-tab-switch=" + plugin.getPanel().getShownSkills());
		plugin.getPanel().onActivate();
		pumpEdt();
		System.out.println("xp-tracker-test shown-after-tab-switch=" + plugin.getPanel().getShownSkills());

		// A different character starts a new session; its own stats are the baseline.
		source.account = 222L;
		source.xp[skill.ordinal()] = 5000;
		eventBus.post(login);
		source.xp[skill.ordinal()] = 5100;
		eventBus.post(new StatChanged(skill, 5100, 12, 12));
		System.out.println("xp-tracker-test other-account=" + plugin.getGained(skill));

		// A skill still at 0 when the session starts: the login packet for it is
		// the baseline, and the first real gain on top of that counts.
		final Skill untrained = Skill.FISHING;
		eventBus.post(new StatChanged(untrained, 0, 1, 1));
		source.xp[untrained.ordinal()] = 300;
		eventBus.post(new StatChanged(untrained, 300, 1, 1));
		System.out.println("xp-tracker-test from-zero=" + plugin.getGained(untrained));

		file.delete();
	}

	/**
	 * Prints every bridged event, for checking the bridge against a real game
	 * (`--event-log`). Diagnostic only; nothing else uses it.
	 */
	private static final class EventLogger {
		@net.runelite.client.eventbus.Subscribe
		private void onGameTick(net.runelite.api.events.GameTick event) {
			// One line per game tick, so this is the event that proves the bridge's
			// heartbeat is running: every tick-driven plugin depends on it.
			System.out.println("event game-tick");
		}

		@net.runelite.client.eventbus.Subscribe
		private void onStatChanged(net.runelite.api.events.StatChanged event) {
			System.out.println("event stat skill=" + event.getSkill() + " xp=" + event.getXp()
				+ " level=" + event.getLevel() + " boosted=" + event.getBoostedLevel());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onGameStateChanged(GameStateChanged event) {
			System.out.println("event game-state " + event.getGameState());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onChatMessage(net.runelite.api.events.ChatMessage event) {
			System.out.println("event chat " + event.getType() + " name=" + event.getName()
				+ " sender=" + event.getSender() + " message=" + event.getMessage());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onMenuEntryAdded(net.runelite.api.events.MenuEntryAdded event) {
			System.out.println("event menu-entry option=" + event.getOption() + " target=" + event.getTarget()
				+ " type=" + event.getType() + " id=" + event.getIdentifier()
				+ " p0=" + event.getActionParam0() + " p1=" + event.getActionParam1());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onMenuOpened(net.runelite.api.events.MenuOpened event) {
			System.out.println("event menu-opened entries=" + event.getMenuEntries().length);
		}

		@net.runelite.client.eventbus.Subscribe
		private void onMenuOptionClicked(net.runelite.api.events.MenuOptionClicked event) {
			System.out.println("event menu-click option=" + event.getMenuOption() + " target=" + event.getMenuTarget()
				+ " action=" + event.getMenuAction() + " id=" + event.getId());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onNpcSpawned(net.runelite.api.events.NpcSpawned event) {
			System.out.println("event npc-spawn id=" + event.getNpc().getId() + " name=" + event.getNpc().getName()
				+ " index=" + event.getNpc().getIndex() + " at=" + event.getNpc().getWorldLocation());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onNpcDespawned(net.runelite.api.events.NpcDespawned event) {
			System.out.println("event npc-despawn id=" + event.getNpc().getId() + " index=" + event.getNpc().getIndex());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onItemSpawned(net.runelite.api.events.ItemSpawned event) {
			System.out.println("event item-spawn id=" + event.getItem().getId() + " qty=" + event.getItem().getQuantity()
				+ " at=" + event.getTile().getWorldLocation());
		}

		@net.runelite.client.eventbus.Subscribe
		private void onItemDespawned(net.runelite.api.events.ItemDespawned event) {
			System.out.println("event item-despawn id=" + event.getItem().getId()
				+ " at=" + event.getTile().getWorldLocation());
		}
	}

	/** Experience source for the headless XP tracker test. */
	private static final class FakeXpSource implements XpSource {
		private final int[] xp = new int[Skill.values().length];
		private final int[] level = new int[Skill.values().length];
		private long account;
		private boolean loggedIn;

		@Override
		public boolean isTracked(Skill skill) {
			return skill.ordinal() < 23;
		}

		@Override
		public int experience(Skill skill) {
			return xp[skill.ordinal()];
		}

		@Override
		public int baseLevel(Skill skill) {
			return level[skill.ordinal()];
		}

		@Override
		public boolean loggedIn() {
			return loggedIn;
		}

		@Override
		public long accountId() {
			return loggedIn ? account : 0L;
		}
	}

	private static void configPanelTest() {
		java.io.File file = new java.io.File("9lite-config-panel-test.json");
		file.delete();

		ConfigManager configManager = new ConfigManager(file);
		javax.swing.JCheckBox box = findCheckBox(
			new net.runelite.client.ui.LiteConfigPanel(configManager), "Lock window size");
		if (box == null) {
			System.out.println("config-panel-test checkbox=missing");
			return;
		}
		box.doClick();

		ConfigManager reloaded = new ConfigManager(file);
		System.out.println("config-panel-test file=" + file + " exists=" + file.exists());
		System.out.println("config-panel-test persisted=" + reloaded.getConfig(RuneLiteConfig.class).lockWindowSize());
		file.delete();
	}

	private static javax.swing.JCheckBox findCheckBox(java.awt.Container container, String label) {
		javax.swing.JLabel labelComponent = null;
		javax.swing.JCheckBox box = null;
		for (java.awt.Component component : container.getComponents()) {
			if (component instanceof javax.swing.JLabel && label.equals(((javax.swing.JLabel) component).getText())) {
				labelComponent = (javax.swing.JLabel) component;
			}
			if (component instanceof javax.swing.JCheckBox) {
				box = (javax.swing.JCheckBox) component;
			}
		}
		if (labelComponent != null && box != null) {
			return box;
		}
		for (java.awt.Component component : container.getComponents()) {
			if (component instanceof java.awt.Container) {
				javax.swing.JCheckBox found = findCheckBox((java.awt.Container) component, label);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static void configSelfTest() {
		java.io.File file = new java.io.File("9lite-config-selftest.json");
		file.delete();

		ConfigManager writer = new ConfigManager(file);
		writer.setConfiguration("runelite", "lockWindowSize", true);
		writer.setConfiguration("runelite", "uiWindowOpacity", 90);

		ConfigManager reader = new ConfigManager(file);
		RuneLiteConfig config = reader.getConfig(RuneLiteConfig.class);
		System.out.println("config-self-test file=" + file);
		System.out.println("config-self-test lockWindowSize=" + config.lockWindowSize());
		System.out.println("config-self-test uiWindowOpacity=" + config.windowOpacity());
		System.out.println("config-self-test rememberScreenBounds(default)=" + config.rememberScreenBounds());
		file.delete();
	}

	private static long smokeTestMillis(String[] args) {
		for (int i = 0; i < args.length - 1; i++) {
			if ("--smoke-test".equals(args[i])) {
				return Long.parseLong(args[i + 1]);
			}
		}
		return 0;
	}
}
