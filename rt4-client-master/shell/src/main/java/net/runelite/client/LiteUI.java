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
		if (hasArg(args, "--config-items-test")) {
			configItemsTest();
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
		if (hasArg(args, "--boss-timer-test")) {
			bossTimerTest();
			return;
		}
		if (hasArg(args, "--doorkicker-test")) {
			doorKickerTest();
			return;
		}
		if (hasArg(args, "--fight-caves-test")) {
			fightCavesTest();
			return;
		}
		if (hasArg(args, "--god-wars-test")) {
			godWarsTest();
			return;
		}
		if (hasArg(args, "--bossing-minigames-test")) {
			bossingMinigamesTest();
			return;
		}
		if (hasArg(args, "--panel-refresh-test")) {
			panelRefreshTest();
			return;
		}
		if (hasArg(args, "--corporeal-test")) {
			corporealTest();
			return;
		}
		if (hasArg(args, "--torment-test")) {
			tormentTest();
			return;
		}
		if (hasArg(args, "--dagannoth-test")) {
			dagannothTest();
			return;
		}
		if (hasArg(args, "--kalphite-queen-test")) {
			kalphiteQueenTest();
			return;
		}
		if (hasArg(args, "--pest-control-test")) {
			pestControlTest();
			return;
		}
		if (hasArg(args, "--mage-training-test")) {
			mageTrainingTest();
			return;
		}
		if (hasArg(args, "--warriors-guild-test")) {
			warriorsGuildTest();
			return;
		}
		if (hasArg(args, "--kbd-mithril-test")) {
			kbdMithrilTest();
			return;
		}
		if (hasArg(args, "--attack-styles-test")) {
			attackStylesTest();
			return;
		}
		if (hasArg(args, "--fps-control-test")) {
			fpsControlTest();
			return;
		}
		if (hasArg(args, "--inventory-grid-test")) {
			inventoryGridTest();
			return;
		}
		if (hasArg(args, "--mouse-tooltips-test")) {
			mouseTooltipsTest();
			return;
		}
		if (hasArg(args, "--timestamp-test")) {
			timestampTest();
			return;
		}
		if (hasArg(args, "--examine-test")) {
			examineTest();
			return;
		}
		if (hasArg(args, "--inventory-viewer-test")) {
			inventoryViewerTest();
			return;
		}
		if (hasArg(args, "--chat-history-test")) {
			chatHistoryTest();
			return;
		}
		if (hasArg(args, "--smelting-test")) {
			smeltingTest();
			return;
		}
		if (hasArg(args, "--report-button-test")) {
			reportButtonTest();
			return;
		}
		if (hasArg(args, "--cooking-test")) {
			cookingTest();
			return;
		}
		if (hasArg(args, "--ammo-test")) {
			ammoTest();
			return;
		}
		if (hasArg(args, "--implings-test")) {
			implingsTest();
			return;
		}
		if (hasArg(args, "--random-events-test")) {
			randomEventsTest();
			return;
		}
		if (hasArg(args, "--item-prices-test")) {
			itemPricesTest();
			return;
		}
		if (hasArg(args, "--virtual-levels-test")) {
			virtualLevelsTest();
			return;
		}
		if (hasArg(args, "--swapper-test")) {
			swapperTest();
			return;
		}
		if (hasArg(args, "--shiftdrop-test")) {
			shiftDropTest();
			return;
		}
		if (hasArg(args, "--itemstats-test")) {
			itemStatsTest();
			return;
		}
		if (hasArg(args, "--server-debug-chat-test")) {
			serverDebugChatTest();
			return;
		}
		if (hasArg(args, "--quest-sheet-test")) {
			questSheetTest();
			return;
		}
		if (hasArg(args, "--quest-mark-test")) {
			questMarkTest();
			return;
		}
		if (hasArg(args, "--quest-sort-test")) {
			questSortTest();
			return;
		}
		if (hasArg(args, "--quest-filter-test")) {
			questFilterTest();
			return;
		}
		if (hasArg(args, "--search-escape-test")) {
			searchEscapeTest();
			return;
		}
		if (hasArg(args, "--quest-place-test")) {
			questPlaceTest();
			return;
		}
		if (hasArg(args, "--quest-helper-test")) {
			questHelperTest();
			return;
		}
		if (hasArg(args, "--quest-arrow-test")) {
			questArrowTest();
			return;
		}
		if (hasArg(args, "--press-text-test")) {
			pressTextTest();
			return;
		}
		if (hasArg(args, "--wheel-zoom-test")) {
			wheelZoomTest();
			return;
		}
		if (hasArg(args, "--tab-reply-test")) {
			tabReplyTest();
			return;
		}
		if (hasArg(args, "--bot-guard-test")) {
			if (!botSelfTest("--bot-guard-test")) {
				System.out.println("bot-guard-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-chat-test")) {
			if (!botSelfTest("--bot-chat-test")) {
				System.out.println("bot-chat-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-random-event-test")) {
			if (!botSelfTest("--bot-random-event-test")) {
				System.out.println("bot-random-event-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-gear-test")) {
			if (!botSelfTest("--bot-gear-test")) {
				System.out.println("bot-gear-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-reach-test")) {
			if (!botSelfTest("--bot-reach-test")) {
				System.out.println("bot-reach-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-director-test")) {
			if (!botSelfTest("--bot-director-test")) {
				System.out.println("bot-director-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-milestones-test")) {
			if (!botSelfTest("--bot-milestones-test")) {
				System.out.println("bot-milestones-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-memory-test")) {
			if (!botSelfTest("--bot-memory-test")) {
				System.out.println("bot-memory-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-xp-test")) {
			if (!botSelfTest("--bot-xp-test")) {
				System.out.println("bot-xp-test skipped: the bot sources are not in this checkout");
			}
			return;
		}
		if (hasArg(args, "--bot-chain-test")) {
			if (!botSelfTest("--bot-chain-test")) {
				System.out.println("bot-chain-test skipped: the bot sources are not in this checkout");
			}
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
		if (hasArg(args, "--input-cancel-test")) {
			inputCancelTest();
			return;
		}
		if (hasArg(args, "--progress-bar-test")) {
			progressBarTest();
			return;
		}
		if (hasArg(args, "--infobox-test")) {
			infoboxTest();
			return;
		}
		if (hasArg(args, "--overlay-mouse-test")) {
			overlayMouseTest();
			return;
		}
		if (hasArg(args, "--infobox-click-test")) {
			infoboxClickTest();
			return;
		}
		if (hasArg(args, "--icons-test")) {
			iconsTest();
			return;
		}
		if (hasArg(args, "--fullscreen-test")) {
			fullscreenTest();
			return;
		}
		if (hasArg(args, "--tile-test")) {
			tileConfigTest();
			return;
		}
		if (hasArg(args, "--ground-items-test")) {
			groundItemsTest();
			return;
		}
		if (hasArg(args, "--bank-value-test")) {
			bankValueTest();
			return;
		}
		if (hasArg(args, "--bank-organizer-test")) {
			bankOrganizerTest();
			return;
		}
		if (hasArg(args, "--agility-test")) {
			agilityTest();
			return;
		}
		if (hasArg(args, "--error-popup-test")) {
			errorPopupTest();
			return;
		}
		if (hasArg(args, "--host-dialog-test")) {
			hostDialogTest();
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

		// First start from a launcher (fresh data folder with the 9lite-first-run
		// flag): ask which server to use before the game reads config.json.
		net.runelite.client.ui.LiteHostDialog.promptIfFirstRun(new java.io.File("."));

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
		// A box or three in the infobox column, so its geometry and colours can be
		// measured on a screenshot without waiting for a game event (see
		// --infobox-test, which only proves the settings are read).
		final int previewBoxes = previewBoxCount(args);
		for (int i = 0; i < previewBoxes; i++) {
			final String text = "Box " + (i + 1);
			final net.runelite.client.plugins.infobox.InfoBox box =
				new net.runelite.client.plugins.infobox.InfoBox() {
					@Override
					public String getText() {
						return text;
					}

					@Override
					public String getName() {
						// Detach groups boxes by name, and an anonymous box has none.
						return text;
					}
				};
			box.setTooltip("Preview tooltip " + (i + 1));
			pluginManager.getInfoBoxManager().addInfoBox(box);
		}
		if (previewBoxes > 0) {
			System.out.println("infobox-preview boxes=" + previewBoxes);
		}

		// RT4 has no mixin layer, so the client's key events are handed to the
		// KeyManager here: RuneLite's ClientMixin hook, in the same place.
		net.runelite.client.rt4.Rt4KeyBridge.install(pluginManager.getKeyManager());
		pluginManager.applyEnabled();

		// RT4 has no event bus of its own: the bridge forwards the client's game
		// tick, game state changes and stat updates onto it.
		Rt4EventBridge eventBridge = new Rt4EventBridge(eventBus, configManager);
		eventBridge.setOverlayLayer(overlayLayer);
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
		// Native Android plugin list and settings screens call the live managers through this.
		net.runelite.client.ui.LiteMobileBridge.install(configManager, pluginManager);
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

	/**
	 * Runs one BigBeefDick self-test when the bot sources are in this checkout. The
	 * test class is excluded from the build when they are absent (shell/build.gradle),
	 * so a clone says the check was skipped instead of failing.
	 */
	private static boolean botSelfTest(String flag) {
		try {
			Class<?> cls = Class.forName("net.runelite.client.LiteBotSelfTests");
			return Boolean.TRUE.equals(cls.getMethod("run", String.class).invoke(null, flag));
		} catch (ClassNotFoundException ex) {
			return false;
		} catch (ReflectiveOperationException ex) {
			Throwable cause = ex.getCause();
			if (cause instanceof RuntimeException) {
				throw (RuntimeException) cause;
			}
			if (cause instanceof Error) {
				throw (Error) cause;
			}
			throw new RuntimeException(ex);
		}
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

		// A just-deleted config file means isEnabled answers with each descriptor's
		// own default, which is the number a fresh install ships with.
		int defaultOn = 0;
		for (net.runelite.client.plugins.lite.LitePluginManager.PluginEntry entry : manager.getEntries()) {
			if (manager.isEnabled(entry)) {
				defaultOn++;
			}
		}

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
			+ " started=" + started + " stopped=" + stopped + " failures=" + failures.size()
			+ " defaults=on:" + defaultOn + " off:" + (manager.getEntries().size() - defaultOn));
		for (String failure : failures) {
			System.out.println("plugin-toggle-test " + failure);
		}
		file.delete();
		// Starting the bot plugin creates its Swing panel, which starts AWT's
		// non-daemon event thread; without this the check never exits.
		System.exit(0);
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
		// Starting the bot plugin creates its Swing panel, which starts AWT's
		// non-daemon event thread; without this the check never exits.
		System.exit(0);
	}

	/**
	 * Drives the ported Door Kicker through the menu click it listens for, with no
	 * world: a door here is two scene coordinates and the kick lands on
	 * {@code rt4.PlayerList.self}, so both can be faked. It checks the rules that
	 * matter and would have caught step 336's problem before it reached a
	 * recording: the kick needs the door within a tile, it waits for the player to
	 * stop (a kick set mid-walk is never drawn), a click older than
	 * {@code WAIT_TICKS} is dropped, and the option/target match is RuneLite's.
	 */
	private static void doorKickerTest() {
		final rt4.Player self = new rt4.Player();
		rt4.PlayerList.self = self;
		rt4.Player.plane = 0;
		final net.runelite.client.plugins.doorkicker.DoorKickerPlugin plugin =
			new net.runelite.client.plugins.doorkicker.DoorKickerPlugin();
		plugin.startUp();

		// Standing beside the door: one tick and the kick is playing.
		doorKickerStand(self, 50, 50, 0);
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test standing seq=" + self.seqId);
		expect(self.seqId == 423, "an open door next to a standing player did not play the kick");

		// Mid-walk, as an autowalk door leaves you: nothing yet, then the kick
		// lands on the tick the queue drains.
		self.seqId = -1;
		doorKickerStand(self, 50, 50, 2);
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test walking seq=" + self.seqId);
		expect(self.seqId == -1, "the kick was set while the walk pose would cover it");
		doorKickerStand(self, 50, 50, 0);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test walked seq=" + self.seqId);
		expect(self.seqId == 423, "the deferred kick never played once the player stopped");

		// Out of reach and too late: the click expires instead of kicking a door
		// dragged into range seconds later.
		self.seqId = -1;
		doorKickerStand(self, 53, 50, 0);
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		for (int i = 0; i < 8; i++) {
			doorKickerTick(plugin);
		}
		doorKickerStand(self, 50, 50, 0);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test stale seq=" + self.seqId);
		expect(self.seqId == -1, "a click from eight ticks ago still kicked the door");

		// A gate's target is its own name, not "Door": it is kicked the same way.
		self.seqId = -1;
		doorKickerStand(self, 50, 50, 0);
		doorKickerClick(plugin, "Open", "<col=00ffff>Gate", 50, 51);
		System.out.println("doorkicker-test gate held=" + rt4.LocChangeDelay.holds(0, 50, 51));
		expect(rt4.LocChangeDelay.holds(0, 50, 51), "a gate click did not hold the gate shut");
		doorKickerTick(plugin);
		System.out.println("doorkicker-test gate seq=" + self.seqId);
		expect(self.seqId == 423, "an open gate next to a standing player did not play the kick");

		// A gate is two tiles, and its opened leaves lie up to two tiles from the
		// clicked one. Every part waits with the clicked tile, and all of them are
		// put back and released in the same cycle, so the gate swings as one gate
		// and not as two halves a moment apart.
		rt4.LocChangeDelay.release();
		doorKickerClick(plugin, "Open", "<col=00ffff>Gate", 50, 51);
		rt4.LocChangeDelay.applyLater(0, 50, 51, 2, 100, 0, 0, 12);
		rt4.LocChangeDelay.applyLater(0, 51, 51, 2, 101, 0, 0, 12);
		rt4.LocChangeDelay.applyLater(0, 51, 53, 2, 102, 0, 0, 12);
		System.out.println("doorkicker-test gate halves held=" + rt4.LocChangeDelay.holds(0, 50, 51)
			+ "," + rt4.LocChangeDelay.holds(0, 51, 51)
			+ "," + rt4.LocChangeDelay.holds(0, 51, 53)
			+ " far=" + rt4.LocChangeDelay.holds(0, 51, 54)
			+ " waiting=" + rt4.LocChangeDelay.pendingCount());
		expect(rt4.LocChangeDelay.holds(0, 50, 51) && rt4.LocChangeDelay.holds(0, 51, 51),
			"a gate's other half was not held with the clicked tile");
		expect(rt4.LocChangeDelay.holds(0, 51, 53), "a gate's opened leaf two tiles out was not held");
		expect(!rt4.LocChangeDelay.holds(0, 51, 54), "a gate held scenery three tiles away");
		expect(rt4.LocChangeDelay.pendingCount() == 3, "a part of the gate was not put back");
		int gateCycles = 0;
		while (rt4.LocChangeDelay.holds(0, 51, 51) && gateCycles < 100)
		{
			rt4.LocChangeDelay.loop();
			gateCycles++;
		}
		System.out.println("doorkicker-test gate opened after=" + gateCycles
			+ " waiting=" + rt4.LocChangeDelay.pendingCount()
			+ " clickedHalf=" + rt4.LocChangeDelay.holds(0, 50, 51));
		expect(gateCycles == 12, "the gate's parts did not give way together");
		expect(!rt4.LocChangeDelay.holds(0, 50, 51), "the clicked half of the gate was left held");
		expect(rt4.LocChangeDelay.pendingCount() == 0, "the gate's changes were left waiting");
		rt4.LocChangeDelay.release();
		self.seqId = -1;

		// Anything else that opens is left alone, and a floor hatch whose name
		// ends in a lower-case "door" is not a door on the tile in front.
		self.seqId = -1;
		doorKickerClick(plugin, "Open", "<col=00ffff>Chest", 50, 51);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test chest seq=" + self.seqId);
		expect(self.seqId == -1, "an opened chest played the kick");
		self.seqId = -1;
		doorKickerClick(plugin, "Open", "<col=00ffff>Trapdoor", 50, 51);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test trapdoor seq=" + self.seqId);
		expect(self.seqId == -1, "a trapdoor played the kick");

		doorKickerClick(plugin, "Close", "<col=00ffff>Door", 50, 51);
		doorKickerTick(plugin);
		System.out.println("doorkicker-test close seq=" + self.seqId);
		expect(self.seqId == -1, "closing a door played the kick");

		// A plane change between the click and the tick forgets the door, since
		// scene coordinates repeat on every level.
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		rt4.Player.plane = 1;
		doorKickerTick(plugin);
		System.out.println("doorkicker-test plane seq=" + self.seqId);
		expect(self.seqId == -1, "a door on another level was kicked");

		rt4.Player.plane = 0;

		// The door gives way at the kick's release frame, not when the server
		// opens it. The click holds the tile itself - before the click is sent, so
		// the server's change waits in the queue - and the kick shortens that hold
		// to its release frame. The neighbour is held too: a double door is two
		// tiles and the server changes both.
		rt4.LocChangeDelay.release();
		plugin.startUp();
		doorKickerStand(self, 50, 50, 0);
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		System.out.println("doorkicker-test click held=" + rt4.LocChangeDelay.holds(0, 50, 51)
			+ " neighbour=" + rt4.LocChangeDelay.holds(0, 51, 52)
			+ " two=" + rt4.LocChangeDelay.holds(0, 51, 53)
			+ " far=" + rt4.LocChangeDelay.holds(0, 53, 51));
		expect(rt4.LocChangeDelay.holds(0, 50, 51), "the click did not hold the door shut");
		expect(rt4.LocChangeDelay.holds(0, 51, 52), "the click did not hold the door's other half");
		expect(!rt4.LocChangeDelay.holds(0, 51, 53), "a door held scenery two tiles away");
		expect(!rt4.LocChangeDelay.holds(0, 53, 51), "the click held scenery two tiles away");
		self.seqId = -1;
		doorKickerTick(plugin);
		final int releaseCycles = net.runelite.client.plugins.doorkicker.DoorKickerPlugin.kickReleaseCycles();
		System.out.println("doorkicker-test kick held=" + rt4.LocChangeDelay.holds(0, 50, 51)
			+ " releaseCycles=" + releaseCycles + " seq=" + self.seqId);
		expect(rt4.LocChangeDelay.holds(0, 50, 51), "the kick dropped the door hold");
		expect(releaseCycles > 0, "the release frame never arrives");
		int held = 0;
		while (rt4.LocChangeDelay.holds(0, 50, 51) && held < 1000) {
			rt4.LocChangeDelay.loop();
			held++;
		}
		System.out.println("doorkicker-test door opened after=" + held);
		expect(held == releaseCycles, "the door opened at the wrong point in the kick");

		// The kick plays its own length out. The server resets the player's
		// animation about ten frames in; the hold drops that reset, keeps the
		// animation, and ends it itself once the last frame has had its time - so
		// the door opens half way through a kick that is still going, instead of
		// after a kick the server has already cut short.
		final int totalCycles = net.runelite.client.plugins.doorkicker.DoorKickerPlugin.kickTotalCycles();
		System.out.println("doorkicker-test kick length=" + totalCycles + " release=" + releaseCycles
			+ " held=" + rt4.SeqHold.held() + " blocksReset=" + rt4.SeqHold.blocks(-1)
			+ " allowsSame=" + rt4.SeqHold.blocks(423));
		expect(releaseCycles == Math.max(1, totalCycles / 2), "the door does not open half way through the kick");
		expect(rt4.SeqHold.held() && rt4.SeqHold.heldSeqId() == 423, "the kick is not protected from the server's animation reset");
		expect(rt4.SeqHold.blocks(-1), "the server's animation reset still cuts the kick");
		expect(!rt4.SeqHold.blocks(423), "a replay of the kick itself was blocked");
		int keptFor = 0;
		while (rt4.SeqHold.held() && keptFor < 1000) {
			rt4.SeqHold.loop();
			keptFor++;
		}
		System.out.println("doorkicker-test kick kept for=" + keptFor + " seqId=" + self.seqId);
		expect(keptFor == totalCycles, "the kick was not kept for its own length");
		expect(self.seqId == -1, "the kick was left frozen on its last frame");

		// A click that never reaches a door lets its hold go rather than leaving
		// the door shut for good.
		self.seqId = -1;
		doorKickerStand(self, 53, 50, 0);
		doorKickerClick(plugin, "Open", "<col=00ffff>Door", 50, 51);
		for (int i = 0; i < 8; i++) {
			doorKickerTick(plugin);
		}
		System.out.println("doorkicker-test dropped held=" + rt4.LocChangeDelay.holds(0, 50, 51));
		expect(!rt4.LocChangeDelay.holds(0, 50, 51), "a dropped click left the door held shut");

		// A door the kick put back is replayed, not forgotten, when the hold is cut
		// short - here by a new click (a walk click) during the kick. Dropping the
		// waiting change left the closed door drawn beside the server's open one
		// until the next login (the reported Edgeville furnace clone).
		rt4.LocChangeDelay.release();
		rt4.ChangeLocRequest.queue.clear();
		final rt4.Tile[][][] savedTiles = rt4.SceneGraph.tiles;
		rt4.SceneGraph.tiles = new rt4.Tile[1][64][64];
		rt4.SceneGraph.tiles[0][50][51] = new rt4.Tile(0, 50, 51);
		rt4.LocChangeDelay.hold(0, 50, 51, 120, 1);
		rt4.LocChangeDelay.applyLater(0, 50, 51, 0, 36918, 0, 1, 12);
		doorKickerClick(plugin, "Walk here", "Floor", 50, 52);
		final rt4.ChangeLocRequest replayed = (rt4.ChangeLocRequest) rt4.ChangeLocRequest.queue.head();
		System.out.println("doorkicker-test click mid-kick pending=" + rt4.LocChangeDelay.pendingCount()
			+ " replayed=" + (replayed == null ? "none" : replayed.newId + "@" + replayed.x + "," + replayed.y));
		expect(rt4.LocChangeDelay.pendingCount() == 0, "a click during the kick left the door put back");
		expect(replayed != null && replayed.newId == 36918 && replayed.x == 50 && replayed.y == 51,
			"a click during the kick dropped the put-back door instead of replaying the open one");
		rt4.ChangeLocRequest.queue.clear();
		rt4.SceneGraph.tiles = savedTiles;
		rt4.LocChangeDelay.release();

		plugin.shutDown();
		rt4.PlayerList.self = null;
	}

	private static void doorKickerClick(
		net.runelite.client.plugins.doorkicker.DoorKickerPlugin plugin,
		String option, String target, int x, int y) {
		plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(
			new net.runelite.client.rt4.Rt4MenuEntry(option, target, 0,
				net.runelite.api.MenuAction.GAME_OBJECT_FIRST_OPTION, x, y)));
	}

	private static void doorKickerTick(net.runelite.client.plugins.doorkicker.DoorKickerPlugin plugin) {
		plugin.onGameTick(new net.runelite.api.events.GameTick());
	}

	/** Puts the local player on a tile, with that many walk steps still queued. */
	private static void doorKickerStand(rt4.Player self, int x, int y, int queue) {
		self.xFine = x * 128 + 64;
		self.yFine = y * 128 + 64;
		self.movementQueueSize = queue;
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

		// Compass click (Camera plugin): the press is only a compass click when the
		// widget was drawn this frame, and the plugin's answer is yaw 0 with the
		// idle sway cleared, which is the camera facing north.
		System.out.println("camera-test compassNotDrawn over="
			+ rt4.MiniMap.isOverCompass(rt4.MiniMap.compassX + 1, rt4.MiniMap.compassY + 1));
		rt4.MiniMap.compassX = 10;
		rt4.MiniMap.compassY = 10;
		rt4.MiniMap.compassWidth = 48;
		rt4.MiniMap.compassHeight = 48;
		rt4.MiniMap.compassLive = true;
		rt4.MiniMap.compassDrawnAt = System.currentTimeMillis();
		System.out.println("camera-test compassHit inside=" + rt4.MiniMap.isOverCompass(20, 20)
			+ " outside=" + rt4.MiniMap.isOverCompass(70, 20));
		net.runelite.client.plugins.lite.CameraPlugin camera =
			new net.runelite.client.plugins.lite.CameraPlugin(null);
		net.runelite.client.plugins.lite.LiteCompassLook.set(camera);
		rt4.Camera.yawTarget = 512.0d;
		rt4.Camera.yawDrift = 23;
		boolean answered = net.runelite.client.plugins.lite.LiteCompassLook.click();
		System.out.println("camera-test compassClick answered=" + answered
			+ " yaw=" + (int) rt4.Camera.yawTarget + " drift=" + rt4.Camera.yawDrift);
		net.runelite.client.plugins.lite.LiteCompassLook.clear(camera);
		System.out.println("camera-test compassNoPlugin answered="
			+ net.runelite.client.plugins.lite.LiteCompassLook.click());
		rt4.MiniMap.compassLive = false;

		// Zoom range (step 340): the plugin's own defaults, applied by startUp, and
		// the wheel stopping at exactly those two numbers.
		java.io.File zoomFile = new java.io.File("9lite-camera-test.json");
		zoomFile.delete();
		net.runelite.client.config.ConfigManager zoomConfig =
			new net.runelite.client.config.ConfigManager(zoomFile);
		net.runelite.client.plugins.lite.CameraPlugin zoomPlugin =
			new net.runelite.client.plugins.lite.CameraPlugin(zoomConfig);
		zoomPlugin.startUp();
		System.out.println("camera-test zoomRange min=" + rt4.GlobalConfig.CAMERA_ZOOM_MIN
			+ " max=" + rt4.GlobalConfig.CAMERA_ZOOM_MAX);
		rt4.Camera.zoomTarget = 1.0d;
		rt4.Camera.zoomByWheel(-100);
		double closest = rt4.Camera.zoomTarget;
		rt4.Camera.zoomTarget = 1.0d;
		rt4.Camera.zoomByWheel(100);
		System.out.println("camera-test zoomWheel closest=" + closest
			+ " furthest=" + rt4.Camera.zoomTarget);
		zoomPlugin.shutDown();
		zoomFile.delete();
		rt4.Camera.zoomTarget = 1.0d;

		rt4.GlobalConfig.CAMERA_MIDDLE_CLICK_MENU = false;
		rt4.GlobalConfig.CAMERA_RIGHT_CLICK_MOVES = false;
		rt4.MiniMenu.size = 0;
		resetCamera();
	}

	/**
	 * 9Lite: the Menu Entry Swapper's Deposit-All checkbox, through the plugin's own
	 * path - a mini menu with the option off the top row, a PostMenuSort, and the
	 * option that ends up on the top row, which is the row a left click runs.
	 */
	private static void swapperTest() throws Exception {
		java.io.File file = new java.io.File("9lite-swapper-test.json");
		file.delete();
		net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		net.runelite.client.eventbus.EventBus eventBus = new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin plugin =
			new net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin(
				new net.runelite.client.input.KeyManager(null, eventBus), configManager);
		plugin.startUp();
		// The bus dispatches through ReflectUtil.privateLookupIn, which only works
		// for classes loaded by the plugin class loader - a harness class is not, so
		// the subscriber is called directly. The subscription path is the one the
		// client uses, and it is what the in-game runs of this plugin exercised.
		final java.lang.reflect.Method handler = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.class
			.getDeclaredMethod("onPostMenuSort", net.runelite.api.events.PostMenuSort.class);
		handler.setAccessible(true);
		final java.lang.reflect.Method clickHandler =
			net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.class
				.getDeclaredMethod("onMenuOptionClicked", net.runelite.api.events.MenuOptionClicked.class);
		clickHandler.setAccessible(true);

		final boolean defaultOn = configManager
			.getConfig(net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperConfig.class)
			.depositAll();
		final boolean makeAllDefault = configManager
			.getConfig(net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperConfig.class)
			.makeAll();
		final boolean tanAllDefault = configManager
			.getConfig(net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperConfig.class)
			.tanAll();
		System.out.println("swapper-test checkboxDefault=" + defaultOn + " makeAllDefault=" + makeAllDefault
			+ " tanAllDefault=" + tanAllDefault);
		if (!defaultOn) {
			throw new IllegalStateException("swapper-test: the Deposit-All checkbox is off by default");
		}
		if (!makeAllDefault) {
			throw new IllegalStateException("swapper-test: the Make All checkbox is off by default");
		}
		if (!tanAllDefault) {
			throw new IllegalStateException("swapper-test: the Tan All checkbox is off by default");
		}
		swapperMenu("Walk here", "Deposit-All", "Examine");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		swapperCheck("ticked", "Deposit-All");

		configManager.setConfiguration("menuentryswapper", "depositAll", false);
		swapperMenu("Walk here", "Deposit-All", "Examine");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		swapperCheck("unticked", "Examine");

		configManager.setConfiguration("menuentryswapper", "depositAll", true);
		swapperMenu("Deposit-All", "Walk here", "Examine");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		swapperCheck("fromBottom", "Deposit-All");

		// Tanning interface 324: Tan 1 is the top row, so the default Tan All
		// swap has to answer the click with Tan All. Turning the checkbox off
		// leaves the menu alone.
		swapperMenu(1003, "Cancel", "Tan 1", "Tan 5", "Tan 10", "Tan All", "Tan X");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int tanRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final String tanOption = tanRow < 0 ? "none" : rt4.MiniMenu.ops[tanRow].toString();
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public int leftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
			}

			@Override
			public int shiftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.shiftClickMenuEntry();
			}
		});
		final String tanTip = rt4.MiniMenu.getTooltipText().toString();
		rt4.LiteHooks.setListener(null);
		System.out.println("swapper-test tanAll row=" + tanRow + " option=" + tanOption
			+ " tooltip=" + tanTip);
		if (!"Tan All".equals(tanOption) || !tanTip.startsWith("Tan All")
			|| !net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.isTanAll("tan all")
			|| !net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.isTanAll("tan all soft leather")
			|| net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.isTanAll("tan 1")) {
			throw new IllegalStateException("swapper-test: a tanning click runs " + tanOption
				+ " with tooltip " + tanTip);
		}
		configManager.setConfiguration("menuentryswapper", "tanAll", false);
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int tanOffRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		System.out.println("swapper-test tanAllOff row=" + tanOffRow);
		if (tanOffRow != -1) {
			throw new IllegalStateException("swapper-test: Tan All was claimed with the checkbox off");
		}
		configManager.setConfiguration("menuentryswapper", "tanAll", true);

		// A deposit box's menu: the wanted option is an item option inside the
		// interface (action 9), which the client will not run on a left click by
		// itself. It has to stay where the game put it - reordering it is what made
		// the menu's entries look like they were rotating - and the click path has to
		// find it.
		swapperMenu(9, "Cancel", "Deposit-All", "Examine", "Deposit-X");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final String inventoryTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
		System.out.println("swapper-test inventoryTop=" + inventoryTop + " entry="
			+ net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry());
		if (!"Deposit-X".equals(inventoryTop)) {
			throw new IllegalStateException("swapper-test: the inventory menu was reordered (" + inventoryTop + ")");
		}
		// With the swapper answering the client's hook, a left click runs the
		// Deposit-All row instead of opening the menu.
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public int leftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
			}

			@Override
			public int shiftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.shiftClickMenuEntry();
			}
		});
		final int leftClickIndex = rt4.MiniMenu.leftClickIndex();
		final boolean opensMenu = rt4.MiniMenu.leftClickOpensMenu();
		System.out.println("swapper-test leftClickIndex=" + leftClickIndex + " opensMenu=" + opensMenu);
		if (leftClickIndex != 1 || opensMenu) {
			throw new IllegalStateException("swapper-test: leftClickIndex=" + leftClickIndex + " opensMenu=" + opensMenu);
		}
		// A production menu: interface 300 stacks four invisible buttons on every
		// item, which the client names "Make 1/5/X/All <item>". The top row is
		// "Make 1", so with Make All ticked the left click has to be the "Make All"
		// row; unticked, nothing is claimed and the top row runs as usual.
		// The rows in the order the client builds them (its last entry is the top one).
		swapperMenu(1003, "Cancel", "Make All Swords", "Make X Swords", "Make 5 Swords", "Make 1 Sword");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int makeAllRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final String makeAllOption = makeAllRow < 0 ? "none" : rt4.MiniMenu.ops[makeAllRow].toString();
		System.out.println("swapper-test makeAll row=" + makeAllRow + " option=" + makeAllOption
			+ " top=" + rt4.MiniMenu.ops[rt4.MiniMenu.size - 1]);
		if (!"Make All Swords".equals(makeAllOption)) {
			throw new IllegalStateException("swapper-test: a smithing left click runs " + makeAllOption);
		}
		configManager.setConfiguration("menuentryswapper", "makeAll", false);
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int makeAllOffRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		System.out.println("swapper-test makeAllOff row=" + makeAllOffRow);
		if (makeAllOffRow != -1) {
			throw new IllegalStateException("swapper-test: Make All was claimed with the checkbox off");
		}
		// "Make X Swords" is a different quantity, and must not be claimed either.
		if (net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.isProductionAll("make x swords")
			|| !net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.isProductionAll("make all swords")) {
			throw new IllegalStateException("swapper-test: the Make All matcher reads the quantities wrong");
		}

		// Cooking does not say "Make": cache script 1111 (the game's own label table)
		// builds "Cook All" for case 2, and step 350 matched only "Make All", so a
		// cooking menu never had its left click promoted.
		configManager.setConfiguration("menuentryswapper", "makeAll", true);
		swapperMenu(1003, "Cancel", "Cook All Shrimps", "Cook X Shrimps", "Cook 5 Shrimps", "Cook 1 Shrimp");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int cookRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final String cookOption = cookRow < 0 ? "none" : rt4.MiniMenu.ops[cookRow].toString();
		System.out.println("swapper-test cookAll row=" + cookRow + " option=" + cookOption);
		if (!"Cook All Shrimps".equals(cookOption)) {
			throw new IllegalStateException("swapper-test: a cooking left click runs " + cookOption);
		}
		// The quantity menu's rows are interface *buttons* (action 41), not interface
		// options (1003): the client sends their click as protocol 132. Before this
		// the plugin only answered for 1003 rows, so a promoted "Cook All" was sorted
		// to the top and the left click still opened the menu instead of running it.
		swapperMenu(41, "Cancel", "Cook All", "Cook X", "Cook 5", "Cook 1");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		rt4.VarpDomain.mouseButtons = 1;
		final int buttonRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final boolean buttonOpensMenu = rt4.MiniMenu.leftClickOpensMenu();
		final String buttonOption = buttonRow < 0 ? "none" : rt4.MiniMenu.ops[buttonRow].toString();
		System.out.println("swapper-test cookButton row=" + buttonRow + " option=" + buttonOption
			+ " opensMenu=" + buttonOpensMenu);
		if (!"Cook All".equals(buttonOption) || buttonOpensMenu) {
			throw new IllegalStateException("swapper-test: a button click runs " + buttonOption
				+ " and opensMenu=" + buttonOpensMenu);
		}
		// Smelting (interface 311) has no All row: only Smelt 1/5/10/X, all action 8
		// buttons. With Make All ticked the plugin adds Smelt All <bar> from the Smelt X
		// row, as the top and left-click row; unticked, the menu is left alone.
		configManager.setConfiguration("menuentryswapper", "makeAll", true);
		swapperMenu(8, "Cancel", "Smelt X <col=ff9040>Bronze", "Smelt 10 <col=ff9040>Bronze",
			"Smelt 5 <col=ff9040>Bronze", "Smelt 1 <col=ff9040>Bronze");
		rt4.MiniMenu.actions[0] = 1005;
		for (int i = 1; i < rt4.MiniMenu.size; i++) {
			rt4.MiniMenu.intArgs2[i] = (311 << 16) | (12 + i);
		}
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int smeltRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final String smeltTop = rt4.MiniMenu.size == 6
			? rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString() : "size=" + rt4.MiniMenu.size;
		final String smeltOption = smeltRow < 0 ? "none" : rt4.MiniMenu.ops[smeltRow].toString();
		System.out.println("swapper-test smeltAll row=" + smeltRow + " option=" + smeltOption
			+ " top=" + smeltTop + " action=" + (smeltRow < 0 ? -1 : rt4.MiniMenu.actions[smeltRow])
			+ " widget=" + (smeltRow < 0 ? -1 : rt4.MiniMenu.intArgs2[smeltRow]));
		if (rt4.MiniMenu.size != 6 || !"Smelt All <col=ff9040>Bronze".equals(smeltTop)
			|| smeltRow != 5 || rt4.MiniMenu.actions[5] != 8 || rt4.MiniMenu.intArgs2[5] != rt4.MiniMenu.intArgs2[1]) {
			throw new IllegalStateException("swapper-test: smelt all row=" + smeltRow + " option="
				+ smeltOption + " top=" + smeltTop + " size=" + rt4.MiniMenu.size);
		}
		if (!net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin
			.isSmeltAllOption("Smelt All <col=ff9040>Bronze", (311 << 16) | 13)
			|| net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin
			.isSmeltAllOption("Smelt All <col=ff9040>Bronze", (300 << 16) | 13)) {
			throw new IllegalStateException("swapper-test: the Smelt All click check reads the wrong row");
		}
		configManager.setConfiguration("menuentryswapper", "makeAll", false);
		swapperMenu(8, "Cancel", "Smelt X <col=ff9040>Bronze", "Smelt 10 <col=ff9040>Bronze",
			"Smelt 5 <col=ff9040>Bronze", "Smelt 1 <col=ff9040>Bronze");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int smeltOffRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		System.out.println("swapper-test smeltAllOff row=" + smeltOffRow + " size=" + rt4.MiniMenu.size);
		if (smeltOffRow != -1 || rt4.MiniMenu.size != 5) {
			throw new IllegalStateException("swapper-test: smelt all changed the menu with Make All off");
		}
		final java.util.function.Predicate<String> all =
			net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin::isProductionAll;
		// Every verb cache script 1111 can build, and the rows it must leave alone.
		// Keeping the whole table here is the guard against a verb being dropped
		// from the plugin's set: the rows with an item name after the verb ("Cook
		// All Shrimps", "Make All Swords") and every bare verb must promote, while
		// the quantities, the bank's "Withdraw-All", the deposit box's "Deposit
		// All" and the " but one" rows must not.
		final String[] promoted = {"make all", "make all swords", "cook all", "cook all shrimps",
			"roast all", "offer all", "sell all", "bake all", "cut all", "teleport all",
			"select all", "take all", "return all", "heat all", "add all", "smelt all",
			"smelt all bronze"};
		final String[] rejected = {"all", "cook", "make 1 sword", "make x swords", "cook 5",
			"cook x", "smelt 10 bronze", "take 1", "add 5", "withdraw all",
			"withdraw all but one", "deposit all", "deposit all but one", "make all but one"};
		int promotedOk = 0;
		int rejectedOk = 0;
		for (String option : promoted) {
			if (!all.test(option)) {
				throw new IllegalStateException("swapper-test: \"" + option + "\" is not read as an all row");
			}
			promotedOk++;
		}
		for (String option : rejected) {
			if (all.test(option)) {
				throw new IllegalStateException("swapper-test: \"" + option + "\" is read as an all row");
			}
			rejectedOk++;
		}
		System.out.println("swapper-test verbs promoted=" + promotedOk + "/" + promoted.length
			+ " rejected=" + rejectedOk + "/" + rejected.length);
		// The last check below wants nothing claimed at all, so Make All goes back
		// off with the Deposit-All checkbox there.
		configManager.setConfiguration("menuentryswapper", "makeAll", false);
		// The bank: every item offers Withdraw-1/5/10/All/X, spelled "Withdraw-All
		// <item>", and the top row is "Withdraw-1". A left click has to run
		// "Withdraw-All" and not "Withdraw-All but one", and the right-click menu
		// must keep the order the game built - nothing is reordered.
		swapperMenu(9, "Cancel", "Withdraw-1 Coins", "Withdraw-50 Coins", "Withdraw-10 Coins",
			"Withdraw-5 Coins", "Withdraw-X Coins", "Withdraw-All Coins", "Withdraw-All but one Coins");
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int bankRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		final String bankOption = bankRow < 0 ? "none" : rt4.MiniMenu.ops[bankRow].toString();
		final String bankTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
		System.out.println("swapper-test withdrawAll row=" + bankRow + " option=" + bankOption
			+ " top=" + bankTop);
		if (!"Withdraw-All Coins".equals(bankOption) || !"Withdraw-All but one Coins".equals(bankTop)) {
			throw new IllegalStateException("swapper-test: a bank click runs " + bankOption
				+ " with " + bankTop + " on top");
		}
		// Holding Shift while Withdraw-All is swapped runs Withdraw-1 instead,
		// and the tooltip and click path agree on that row.
		final boolean shiftWasDown = rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT];
		rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = true;
		try {
			rt4.MiniMenu.cursors[1] = 9;
			swapperMenu(9, "Cancel", "Withdraw-1 Coins", "Withdraw-50 Coins", "Withdraw-10 Coins",
				"Withdraw-5 Coins", "Withdraw-X Coins", "Withdraw-All Coins", "Withdraw-All but one Coins");
			rt4.MiniMenu.cursors[1] = 9;
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			final int shiftRow = rt4.MiniMenu.leftClickIndex();
			final String shiftOption = shiftRow < 0 ? "none" : rt4.MiniMenu.ops[shiftRow].toString();
			final String shiftTip = rt4.MiniMenu.getTooltipText().toString();
			final int shiftCursor = rt4.LoginManager.getActiveCursorId();
			System.out.println("swapper-test withdrawAllShift row=" + shiftRow + " option=" + shiftOption
				+ " tooltip=" + shiftTip + " cursor=" + shiftCursor);
			if (shiftRow != 1 || !"Withdraw-1 Coins".equals(shiftOption)
				|| !shiftTip.startsWith("Withdraw-1 Coins") || shiftCursor != 9) {
				throw new IllegalStateException("swapper-test: a Shift bank click runs " + shiftOption
					+ " with tooltip " + shiftTip + " and cursor " + shiftCursor);
			}
		} finally {
			rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = shiftWasDown;
		}
		configManager.setConfiguration("menuentryswapper", "withdrawAll", false);
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int bankOffRow = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
		System.out.println("swapper-test withdrawAllOff row=" + bankOffRow);
		if (bankOffRow != -1) {
			throw new IllegalStateException("swapper-test: Withdraw-All was claimed with the checkbox off");
		}

		// The same click path has to know the component's own options (action 1003)
		// as well as the item options (action 25) the deposit box uses.
		// The interface's own options (1003) and an inventory item's options inside
		// one (9 - what a deposit box actually uses) must both be recognised.
		rt4.MiniMenu.actions[0] = 1003;
		rt4.MiniMenu.actions[1] = 9;
		if (!rt4.MiniMenu.isInterfaceOption(0) || !rt4.MiniMenu.isInterfaceOption(1)) {
			throw new IllegalStateException("swapper-test: interface options are not recognised");
		}
		rt4.MiniMenu.cursors[2] = -1;
		rt4.MiniMenu.actions[2] = 42;
		if (rt4.MiniMenu.isInterfaceOption(2)) {
			throw new IllegalStateException("swapper-test: a world option looked like an interface option");
		}
		// With the option switched off nothing is claimed, so the plain row runs.
		configManager.setConfiguration("menuentryswapper", "depositAll", false);
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public int leftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry();
			}

			@Override
			public int shiftClickMenuEntry() {
				return net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.shiftClickMenuEntry();
			}
		});
		handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
		final int plainIndex = rt4.MiniMenu.leftClickIndex();
		System.out.println("swapper-test plainLeftClickIndex=" + plainIndex);
		if (plainIndex != rt4.MiniMenu.size - 1) {
			throw new IllegalStateException("swapper-test: an unclaimed click ran row " + plainIndex);
		}

		// NPCs: the last Attack or Pickpocket chosen becomes the top row and the
		// left click, even in one-button mouse mode. Another NPC keeps its own order.
		final int mouseButtonsWas = rt4.VarpDomain.mouseButtons;
		rt4.VarpDomain.mouseButtons = 1;
		try {
			final String man = "<col=ffff00>Man";
			final String[] manOptions = {"Cancel", "Examine", "Pickpocket", "Attack"};
			final short[] manActions = {1005, 1007, (short) rt4.MiniMenu.NPC_ACTION_2,
				(short) rt4.MiniMenu.NPC_ACTION_1};
			swapperNpcMenu(man, manOptions, manActions);
			clickHandler.invoke(plugin, new net.runelite.api.events.MenuOptionClicked(
				new net.runelite.client.rt4.Rt4MenuEntry("Pickpocket", man, 1,
					net.runelite.api.MenuAction.NPC_SECOND_OPTION, 0, 0)));
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			final int pickClick = rt4.MiniMenu.leftClickIndex();
			final String pickTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
			final boolean pickOpens = rt4.MiniMenu.leftClickOpensMenu();
			System.out.println("swapper-test npcPickpocket top=" + pickTop + " left=" + pickClick
				+ " opensMenu=" + pickOpens);
			if (!"Pickpocket".equals(pickTop) || pickClick != rt4.MiniMenu.size - 1 || pickOpens) {
				throw new IllegalStateException("swapper-test: a man's pickpocket is not the left click");
			}

			swapperNpcMenu(man, manOptions, manActions);
			clickHandler.invoke(plugin, new net.runelite.api.events.MenuOptionClicked(
				new net.runelite.client.rt4.Rt4MenuEntry("Attack", man, 1,
					net.runelite.api.MenuAction.NPC_FIRST_OPTION, 0, 0)));
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			final int attackClick = rt4.MiniMenu.leftClickIndex();
			final String attackTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
			final boolean attackOpens = rt4.MiniMenu.leftClickOpensMenu();
			System.out.println("swapper-test npcAttack top=" + attackTop + " left=" + attackClick
				+ " opensMenu=" + attackOpens);
			if (!"Attack".equals(attackTop) || attackClick != rt4.MiniMenu.size - 1 || attackOpens) {
				throw new IllegalStateException("swapper-test: a man's attack is not the left click");
			}

			swapperNpcMenu(man, manOptions, manActions);
			clickHandler.invoke(plugin, new net.runelite.api.events.MenuOptionClicked(
				new net.runelite.client.rt4.Rt4MenuEntry("Examine", man, 1,
					net.runelite.api.MenuAction.EXAMINE_NPC, 0, 0)));
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			swapperCheck("npcExamineKeepsLast", "Attack");

			final String cow = "<col=ffff00>Cow";
			final String[] cowOptions = {"Cancel", "Examine", "Attack"};
			final short[] cowActions = {1005, 1007, (short) rt4.MiniMenu.NPC_ACTION_1};
			swapperNpcMenu(cow, cowOptions, cowActions);
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			final int cowClick = net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin
				.leftClickMenuEntry();
			System.out.println("swapper-test npcOtherTarget top=" + rt4.MiniMenu.ops[rt4.MiniMenu.size - 1]
				+ " left="
				+ net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin.leftClickMenuEntry());
			if (cowClick != -1 || !"Attack".equals(rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString())) {
				throw new IllegalStateException("swapper-test: another NPC took the man's remembered option");
			}

			// Teleport is a default left-click swap: the runecrafting teleport NPCs
			// offer Teleport beside Talk-to, so a plain left click on Aubury, Wizard
			// Distentor or the Mage of Zamorak teleports instead of starting a talk.
			final String[] teleporters = {"<col=ffff00>Aubury", "<col=ffff00>Wizard Distentor",
				"<col=ffff00>Mage of Zamorak"};
			final String[] teleOptions = {"Cancel", "Examine", "Teleport", "Talk-to"};
			final short[] teleActions = {1005, 1007, (short) rt4.MiniMenu.NPC_ACTION_2,
				(short) rt4.MiniMenu.NPC_ACTION_1};
			for (String name : teleporters) {
				swapperNpcMenu(name, teleOptions, teleActions);
				handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
				final int teleClick = rt4.MiniMenu.leftClickIndex();
				final String teleTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
				final boolean teleOpens = rt4.MiniMenu.leftClickOpensMenu();
				System.out.println("swapper-test npcTeleport target=" + name + " top=" + teleTop
					+ " left=" + teleClick + " opensMenu=" + teleOpens);
				if (!"Teleport".equals(teleTop) || teleClick != rt4.MiniMenu.size - 1 || teleOpens) {
					throw new IllegalStateException("swapper-test: " + name
						+ " left click is not Teleport (top=" + teleTop + " left=" + teleClick + ")");
				}
			}
			// Step 924: Aubury's real menu has Teleport under Trade and Talk-to, and a
			// saved list that still names "Trade" promoted the shop's Trade row. On a
			// teleport NPC, Teleport must win over the other wanted options.
			final String savedOptions = configManager
				.getConfig(net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperConfig.class)
				.leftClickOptions();
			configManager.setConfiguration("menuentryswapper", "leftClickOptions",
				"Bank,Trade,Use-quickly,Teleport");
			swapperNpcMenu("<col=ffff00>Aubury",
				new String[]{"Cancel", "Examine", "Teleport", "Trade", "Talk-to"},
				new short[]{1005, 1007, (short) rt4.MiniMenu.NPC_ACTION_4,
					(short) rt4.MiniMenu.NPC_ACTION_3, (short) rt4.MiniMenu.NPC_ACTION_1});
			handler.invoke(plugin, new net.runelite.api.events.PostMenuSort());
			final int mixedClick = rt4.MiniMenu.leftClickIndex();
			final String mixedTop = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
			final boolean mixedOpens = rt4.MiniMenu.leftClickOpensMenu();
			System.out.println("swapper-test npcTeleportBeatsTrade top=" + mixedTop
				+ " left=" + mixedClick + " opensMenu=" + mixedOpens);
			if (!"Teleport".equals(mixedTop) || mixedClick != rt4.MiniMenu.size - 1 || mixedOpens) {
				throw new IllegalStateException("swapper-test: Trade beat Teleport on Aubury (top="
					+ mixedTop + " left=" + mixedClick + ")");
			}
			configManager.setConfiguration("menuentryswapper", "leftClickOptions", savedOptions);
		} finally {
			rt4.VarpDomain.mouseButtons = mouseButtonsWas;
		}
		rt4.LiteHooks.setListener(null);

		plugin.shutDown();
		rt4.MiniMenu.size = 0;
		file.delete();
	}

	/**
	 * Step 623: the Tab key replies to the last private message, and does nothing when there
	 * is no message to reply to. Two halves: the decision the listener makes, and the client's
	 * own record of who wrote, which is what the decision reads.
	 */
	private static void tabReplyTest() {
		expect(net.runelite.client.plugins.keyremapping.KeyRemappingPlugin.tabReplyCommand(null) == null
			&& net.runelite.client.plugins.keyremapping.KeyRemappingPlugin.tabReplyCommand("") == null,
			"tab-reply-test: Tab answered with no private message to reply to");
		expect("::reply".equals(net.runelite.client.plugins.keyremapping.KeyRemappingPlugin
			.tabReplyCommand("Zezima")),
			"tab-reply-test: Tab did not ask for a reply to a sender");
		rt4.Chat.size = 0;
		rt4.Chat.clearPrivateSender();
		rt4.Chat.add(rt4.JagString.of("Zezima"), 3, rt4.JagString.of("hello"));
		final String fromPlayer = rt4.Chat.lastPrivateSender;
		// The player's own sent message is type 6 and must not become the reply target.
		rt4.Chat.clearPrivateSender();
		rt4.Chat.add(rt4.JagString.of("Zezima"), 6, rt4.JagString.of("my own message"));
		final String afterOwn = rt4.Chat.lastPrivateSender;
		rt4.Chat.add(rt4.JagString.of("Bob"), 3, rt4.JagString.of("second"));
		final String afterSecond = rt4.Chat.lastPrivateSender;
		rt4.Chat.clearPrivateSender();
		final String afterLogout = rt4.Chat.lastPrivateSender;
		rt4.Chat.size = 0;
		expect("Zezima".equals(fromPlayer) && afterOwn.isEmpty() && "Bob".equals(afterSecond)
			&& afterLogout.isEmpty(),
			"tab-reply-test: the client remembered \"" + fromPlayer + "\" then \"" + afterOwn
				+ "\" then \"" + afterSecond + "\", and after a logout \"" + afterLogout + "\"");
		System.out.println("tab-reply-test none=true sender=" + fromPlayer + " own=" + afterOwn
			+ " next=" + afterSecond + " logout=\"" + afterLogout + "\"");
	}

	/**
	 * Camera wheel zoom. The frame's wheel reads have to add up rather than replace
	 * each other: the update loop and the draw loop are decoupled, and a replacing
	 * read dropped whatever notch the draw had not used yet, which is why the zoom
	 * skipped notches at random (measured live: 8 notches, 7 reaches of the zoom).
	 * A notch an interface scrolled with must not zoom, a notch with the pointer off
	 * the game view must not zoom, and the pending count must be capped.
	 */
	private static void wheelZoomTest() {
		final double step = rt4.GlobalConfig.CAMERA_ZOOM_STEP;
		rt4.GlobalConfig.MOUSEWHEEL_ZOOM = true;
		rt4.GlobalConfig.CAMERA_ZOOM_MAX = 1000.0d;
		rt4.Camera.viewportX = 0;
		rt4.Camera.viewportY = 0;
		rt4.Camera.viewportWidth = 765;
		rt4.Camera.viewportHeight = 503;
		rt4.Mouse.currentMouseX = 400;
		rt4.Mouse.currentMouseY = 300;
		rt4.Camera.zoom = 1.0d;
		rt4.Camera.zoomTarget = 1.0d;
		rt4.MouseWheel.wheelRotation = 0;
		rt4.MouseWheel.wheelConsumed = false;
		// Three reads of one notch each, as the update loop can do before the draw
		// runs, all have to reach the zoom.
		rt4.MouseWheel.addRotation(1);
		rt4.MouseWheel.addRotation(1);
		rt4.MouseWheel.addRotation(1);
		rt4.Camera.handleWheelZoom();
		final double threeNotches = rt4.Camera.zoomTarget;
		// A notch an interface scrolled with must not zoom.
		rt4.MouseWheel.addRotation(1);
		rt4.MouseWheel.wheelConsumed = true;
		rt4.Camera.handleWheelZoom();
		final double afterConsumed = rt4.Camera.zoomTarget;
		// A notch with the pointer off the game view must not zoom either.
		rt4.Mouse.currentMouseX = -1;
		rt4.MouseWheel.addRotation(1);
		rt4.Camera.handleWheelZoom();
		final double afterOutside = rt4.Camera.zoomTarget;
		final int pendingAfterOutside = rt4.MouseWheel.wheelRotation;
		// The pending count is capped, so a burst cannot queue a whole turn.
		for (int i = 0; i < 40; i++) {
			rt4.MouseWheel.addRotation(1);
		}
		final int capped = rt4.MouseWheel.wheelRotation;
		System.out.println("wheel-zoom-test threeNotches=" + threeNotches + " consumed=" + afterConsumed
			+ " outside=" + afterOutside + " pending=" + pendingAfterOutside + " capped=" + capped);
		final double expected = step * step * step;
		if (Math.abs(threeNotches - expected) > 1.0e-9d) {
			throw new IllegalStateException("wheel-zoom-test: three notches gave " + threeNotches
				+ ", expected " + expected);
		}
		if (afterConsumed != threeNotches || afterOutside != threeNotches) {
			throw new IllegalStateException("wheel-zoom-test: a notch that was not the camera's zoomed anyway ("
				+ afterConsumed + ", " + afterOutside + ")");
		}
		if (pendingAfterOutside != 0) {
			throw new IllegalStateException("wheel-zoom-test: " + pendingAfterOutside + " notches left pending");
		}
		if (capped != rt4.MouseWheel.MAX_PENDING) {
			throw new IllegalStateException("wheel-zoom-test: 40 notches pending as " + capped);
		}
		rt4.MouseWheel.wheelRotation = 0;
		rt4.Mouse.currentMouseX = -1;
		rt4.Camera.zoom = 1.0d;
		rt4.Camera.zoomTarget = 1.0d;
		rt4.Camera.viewportWidth = 0;
		rt4.Camera.viewportHeight = 0;
	}

	/**
	 * The server answers an account with the debug attribute with its packet dumps
	 * (`[IF ACTION]`, `[SCENERY INTERACT]`, ...) as ordinary game messages, and a
	 * player should never see them. The client drops a dump's header, its body and
	 * its closing line, and nothing else: a one-line dump has no block behind it, a
	 * dump whose closing line never arrives must not swallow the chat after it, and
	 * an ordinary message that merely starts with a bracket is kept.
	 */
	private static void serverDebugChatTest() {
		rt4.Chat.size = 0;
		int dropped = 0;
		final String[] block = {
			"[IF ACTION]--------------------------",
			"Iface: 762, Button: 73",
			"Slot: 0, ItemID: -1",
			"RCM Index: 0, Op: 168",
			"-------------------------------------",
		};
		for (String line : block) {
			debugChat(line, 0, "a dump line");
			dropped++;
		}
		debugChat("You chop some logs.", 1, "a game message after a closed dump");
		// A header with text after it is a single line, and no closing line follows.
		debugChat("[SCENERY INTERACT] NULL OPTION", 1, "a one-line dump");
		dropped++;
		debugChat("The door is locked.", 2, "a game message after a one-line dump");
		// A dump whose closing line never arrives: the first real line ends it.
		debugChat("[NPC INTERACT]-------------------", 2, "a dump header");
		debugChat("ID: 1, Index: 2", 2, "a dump body line");
		dropped += 2;
		debugChat("Welcome to 2009scape.", 3, "a game message ending an unclosed dump");
		// Not every debug line is a block: the interaction handlers print bare lines.
		debugChat("Handler=SmithingPlugin, used item=Item id=2349, name=Bronze bar, amount=1", 3,
			"a use-with handler line");
		dropped++;
		debugChat("used with=Scenery 2783", 3, "a use-with handler follow-up");
		dropped++;
		debugChat("Received interaction request Smelt", 3, "an interaction request line");
		dropped++;
		debugChat("Option handler being used=FurnaceOptionPlugin", 3, "an option handler line");
		dropped++;
		debugChat("Using item handler SmithingPlugin", 3, "an item handler line");
		dropped++;
		// That family's three lines go together, and the first real line ends it.
		debugChat("Unhandled use with interaction:", 3, "an unhandled use-with opener");
		debugChat("Used: Item id=2349", 3, "its first follow-up");
		debugChat("With: Scenery 2783", 3, "its second follow-up");
		dropped += 3;
		debugChat("Nothing interesting happens.", 4, "a game message after that family");
		// A message that merely starts with one of the dumps' words is kept.
		debugChat("You have 3 targets left.", 5, "a real message the filter must not take");
		// The rest of the server's debug vocabulary: bracketed one-liners and the
		// bare lines its handlers and world code print around the map.
		debugChat("[MIME_DEBUG] success count 3", 5, "a MIME debug line");
		debugChat("[AntiMacro] Fired 1.", 5, "an anti-macro line");
		debugChat("syntax error: id (optional) type rotation or rotation", 5, "a command syntax line");
		debugChat("Activated SomePlugin", 5, "a plugin activation line");
		debugChat("Varbit: 123, value 4", 5, "a dump body line with no block");
		dropped += 5;
		debugChat("You get some logs.", 6, "a real message after the debug vocabulary");
		// A bracketed message that is not one of the dumps is ordinary chat.
		debugChat("[Clan] hi", 7, "a bracketed non-dump line");
		final String top = rt4.Chat.messages[0].toString();
		System.out.println("server-debug-chat-test dropped=" + dropped + " kept=" + rt4.Chat.size
			+ " top=" + top);
		if (!"[Clan] hi".equals(top)) {
			throw new IllegalStateException("server-debug-chat-test: top line is " + top);
		}
		if (!"You get some logs.".equals(rt4.Chat.messages[1].toString())) {
			throw new IllegalStateException("server-debug-chat-test: the message after the debug lines was filtered");
		}
		if (!"You have 3 targets left.".equals(rt4.Chat.messages[2].toString())) {
			throw new IllegalStateException("server-debug-chat-test: a real message was filtered");
		}
		rt4.Chat.size = 0;
	}

	/**
	 * The quest sheet's parsing half: the server's tagged prose in, plain to-do
	 * lines out, with the crossed-out ones dropped.
	 */
	/**
	 * Every panel that has a search box binds Escape through SearchFields. This
	 * builds the panels themselves - not a bare JTextField - and checks each box
	 * they contain, so a panel added without the key is caught here rather than by
	 * opening it in game.
	 */
	/**
	 * The Quest Helper's data and saved progress: every guide file parses, every
	 * guide is a tracked quest, the progress string round-trips and clamps, the
	 * item line reads right, and the panel shows a guide when one is selected.
	 */
	/**
	 * The press tool's word rules, as pure functions: the two things live runs got
	 * wrong (step 599) are a `|` split by the shell and a space that a JVM flag cannot
	 * carry, plus the two-line label that a plain substring match missed.
	 */
	private static void pressTextTest() {
		final java.util.List<String> words = rt4.PressText.wordsOf("Log_In_(Existing_User)|Quest_List");
		expect(words.size() == 2 && "log in (existing user)".equals(words.get(0))
			&& "quest list".equals(words.get(1)),
			"press-text-test: the words read " + words);
		expect(rt4.PressText.wordsOf(null).isEmpty() && rt4.PressText.wordsOf("   ").isEmpty()
			&& rt4.PressText.wordsOf("a||").size() == 1,
			"press-text-test: an empty value must give no words, and a gap must be skipped");
		expect("log in (existing user)".equals(rt4.PressText.fold("Log In\n(Existing User)"))
			&& "a b".equals(rt4.PressText.fold("  A\t\tB  ")),
			"press-text-test: the fold reads \"" + rt4.PressText.fold("Log In\n(Existing User)") + "\"");
		System.out.println("press-text-test words=" + words.size() + " first=" + words.get(0));
	}

	/** Step 700: the Quest Helper world arrow and line geometry, with no world. */
	private static void questArrowTest() {
		final double eps = 1e-6;
		final double north = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.screenAngle(0, 10, 0);
		final double east = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.screenAngle(10, 0, 0);
		final double turnedEast = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.screenAngle(10, 0, Math.PI / 2);
		expect(Math.abs(north) < eps, "quest-arrow-test: north is not up: " + north);
		expect(Math.abs(east - Math.PI / 2) < eps, "quest-arrow-test: east is not right: " + east);
		expect(Math.abs(turnedEast - Math.PI) < eps,
			"quest-arrow-test: a quarter-turn camera did not turn east down: " + turnedEast);
		final int[] top = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.edgeTip(0, 0, 765, 503, 0, 18);
		final int[] right = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.edgeTip(0, 0, 765, 503, Math.PI / 2, 18);
		expect(top != null && top[0] == 382 && top[1] == 18,
			"quest-arrow-test: the north edge tip is wrong: " + (top == null ? "null" : top[0] + "," + top[1]));
		expect(right != null && right[0] == 746 && right[1] == 251,
			"quest-arrow-test: the east edge tip is wrong: " + (right == null ? "null" : right[0] + "," + right[1]));
		final int[] arrow = net.runelite.client.plugins.questlist.QuestWorldOverlay
			.edgeArrow(0, 382, 18, 10);
		expect(arrow.length == 6 && arrow[0] == 382 && arrow[1] == 18
				&& arrow[3] > arrow[1] && arrow[5] > arrow[1],
			"quest-arrow-test: the edge arrow does not point up from its tip");
		expect("1 tile".equals(net.runelite.client.plugins.questlist.QuestWorldOverlay
				.distanceLabel(0, -1))
				&& "12 tiles".equals(net.runelite.client.plugins.questlist.QuestWorldOverlay
				.distanceLabel(12, 3)),
			"quest-arrow-test: the distance label is wrong");
		System.out.println("quest-arrow-test north=0 east=90 turned=180 edge=" + top[0] + "," + top[1]
			+ " arrow=3 label=12 tiles");
	}

	private static boolean guideMetaHas(String quest, String... needles) {
		final net.runelite.client.plugins.questlist.QuestGuides.Guide guide =
			net.runelite.client.plugins.questlist.QuestGuides.of(quest);
		if (guide == null) {
			return false;
		}
		for (String needle : needles) {
			boolean found = false;
			for (String line : guide.generalRequirements) {
				found |= line.contains(needle);
			}
			for (String line : guide.requiredItems) {
				found |= line.equals(needle);
			}
			for (String line : guide.recommendedItems) {
				found |= line.equals(needle);
			}
			for (String line : guide.recommended) {
				found |= line.contains(needle);
			}
			for (String line : guide.enemies) {
				found |= line.contains(needle);
			}
			for (String line : guide.rewards) {
				found |= line.contains(needle);
			}
			if (!found) {
				return false;
			}
		}
		return true;
	}

	private static void questHelperTest() {
		final java.util.List<String> problems = net.runelite.client.plugins.questlist.QuestGuides.problems();
		if (!problems.isEmpty()) {
			throw new IllegalStateException("quest-helper-test: " + problems);
		}
		final int count = net.runelite.client.plugins.questlist.QuestGuides.count();
		if (count == 0 || count > net.runelite.client.plugins.questlist.QuestData.QUESTS.length) {
			throw new IllegalStateException("quest-helper-test: " + count + " guides for "
				+ net.runelite.client.plugins.questlist.QuestData.QUESTS.length + " tracked quests");
		}
		// Only some tracked quests have a written guide; every guide file must
		// still belong to a quest the generated table lists.
		for (String guideName : net.runelite.client.plugins.questlist.QuestGuides.names()) {
			boolean tracked = false;
			for (net.runelite.client.plugins.questlist.QuestData.Quest quest
				: net.runelite.client.plugins.questlist.QuestData.QUESTS) {
				if (quest.name.equals(guideName)) {
					tracked = true;
					break;
				}
			}
			if (!tracked) {
				throw new IllegalStateException("quest-helper-test: guide for untracked quest " + guideName);
			}
		}
		int guided = 0;
		int steps = 0;
		int marked = 0;
		int staged = 0;
		int lined = 0;
		for (net.runelite.client.plugins.questlist.QuestData.Quest quest
			: net.runelite.client.plugins.questlist.QuestData.QUESTS) {
			final net.runelite.client.plugins.questlist.QuestGuides.Guide guide =
				net.runelite.client.plugins.questlist.QuestGuides.of(quest.name);
			if (guide == null) {
				continue;
			}
			guided++;
			// Cook's Assistant needs 14 steps because each hunt and door is its own
			// step; 16 leaves room for the other rewritten guides.
			if (guide.steps.size() < 3 || guide.steps.size() > 16) {
				throw new IllegalStateException("quest-helper-test: " + quest.name + " has "
					+ guide.steps.size() + " steps");
			}
			for (int index = 0; index < guide.steps.size(); index++) {
				final net.runelite.client.plugins.questlist.QuestGuides.Step step = guide.steps.get(index);
				if (step.text.trim().isEmpty()) {
					throw new IllegalStateException("quest-helper-test: an empty step in " + quest.name);
				}
				// A world marker stands on one tile, so a step's place has to be a
				// real map tile and a real plane, or the tile highlight can never draw.
				if (step.hasPlace && (step.x < 0 || step.x > 16383 || step.y < 0 || step.y > 16383
					|| step.plane < 0 || step.plane > 3)) {
					throw new IllegalStateException("quest-helper-test: " + quest.name
						+ " has a step place that is not a map tile: " + step.x + "," + step.y
						+ "," + step.plane);
				}
				if (step.hasPlace) {
					marked++;
				}
				// A server stage value names exactly one step, or the auto-advance
				// could not pick one when the client reads that value.
				if (step.stage >= 0 && guide.stepForStage(step.stage) != index) {
					throw new IllegalStateException("quest-helper-test: stage " + step.stage
						+ " in " + quest.name + " does not name step " + (index + 1));
				}
				steps++;
			}
			if (guide.hasJournalLines()) {
				lined++;
			}
			if (guide.hasStages()) {
				staged++;
				if (guide.stepForStage(-2) != -1) {
					throw new IllegalStateException("quest-helper-test: " + quest.name
						+ " matched a value no step names");
				}
			}
		}
		if (guided != count) {
			throw new IllegalStateException("quest-helper-test: checked " + guided
				+ " guides of " + count);
		}
		// Step 582: every journal phrase lands on its own step, in every guide. A phrase
		// that names the wrong step would move the player to a step they have not reached
		// or skip one, and the guides are checked one phrase at a time here, not only in
		// the two quests the tests below use.
		int phrases = 0;
		for (String guideName : net.runelite.client.plugins.questlist.QuestGuides.names()) {
			final net.runelite.client.plugins.questlist.QuestGuides.Guide named =
				net.runelite.client.plugins.questlist.QuestGuides.of(guideName);
			for (int index = 0; index < named.steps.size(); index++) {
				final String phrase = named.steps.get(index).line;
				if (phrase.isEmpty()) {
					continue;
				}
				phrases++;
				final java.util.List<String> earlier = new java.util.ArrayList<>();
				for (int before = 0; before < index; before++) {
					final String line = named.steps.get(before).line;
					if (!line.isEmpty()) {
						earlier.add("<str>" + line + ".");
					}
				}
				final int toDoStep = named.stepForJournal(
					java.util.List.of(phrase + "."), earlier);
				expect(toDoStep == index, "quest-helper-test: " + guideName + " phrase \"" + phrase
					+ "\" names step " + (toDoStep + 1) + ", not " + (index + 1));
				if (index + 1 < named.steps.size()) {
					final int struckStep = named.stepForJournal(
						java.util.Collections.emptyList(), java.util.List.of("<str>" + phrase + "."));
					expect(struckStep == index + 1, "quest-helper-test: " + guideName + " struck phrase \""
						+ phrase + "\" names step " + (struckStep + 1) + ", not " + (index + 2));
				}
			}
		}
		System.out.println("quest-helper-test phrases=" + phrases + " land on their own step");
		// Step 608: a phrase that spans one of the server's own breaks must still match.
		// This is the sheet a live client read for The Restless Ghost at stage 30.
		final int acrossBreak = net.runelite.client.plugins.questlist.QuestGuides
			.of("The Restless Ghost")
			.stepForJournal(java.util.Arrays.asList("I should go and search the",
				"Wizard's Tower South West of", "Lumbridge", "for the", "Ghost's Skull."),
				java.util.Collections.<String>emptyList());
		expect(acrossBreak == 4, "quest-helper-test: a phrase split by the server's breaks named step "
			+ (acrossBreak + 1) + ", not 5");
		System.out.println("quest-helper-test across-break step=" + (acrossBreak + 1) + " of=7");
		// Step 609: a sheet that says "QUEST COMPLETE!" ends the guide, even when the quest
		// value still says in progress. This is the sheet a live client read at stage 100.
		final int doneSheet = net.runelite.client.plugins.questlist.QuestGuides
			.of("The Restless Ghost")
			.stepForJournal(java.util.Collections.singletonList("QUEST COMPLETE!"),
				java.util.Collections.<String>emptyList());
		expect(doneSheet == 7, "quest-helper-test: a complete sheet named step " + doneSheet
			+ ", not the guide's end of 7");
		System.out.println("quest-helper-test complete-sheet step=" + doneSheet + " of=7");
		// Step 568: the automatic mark takes its place from one function, so a step's
		// own tile wins and a step without one falls back to the quest's start.
		final net.runelite.client.plugins.questlist.QuestGuides.Guide ghost =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost");
		final net.runelite.client.plugins.questlist.QuestPlaces.Place firstStep =
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghost, 0);
		final net.runelite.client.plugins.questlist.QuestGuides.Step step0 = ghost.steps.get(0);
		expect(firstStep != null && firstStep.x == step0.x && firstStep.y == step0.y
			&& firstStep.plane == step0.plane && firstStep.label.startsWith("step 1 of "),
			"quest-helper-test: the first step's mark is not its own tile: " + firstStep);
		final net.runelite.client.plugins.questlist.QuestPlaces.Place atEnd =
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghost, ghost.steps.size());
		expect(atEnd != null && atEnd.x == ghost.startX && atEnd.y == ghost.startY
			&& atEnd.label.startsWith("start of "),
			"quest-helper-test: a guide with no step left does not fall back to its start");
		// Step 620: a step with no tile says so in the mark's label, so the fallback to the
		// quest's start is not read as this step's own place. Witch's Potion step 2 is a
		// step with no tile.
		final net.runelite.client.plugins.questlist.QuestGuides.Guide impForMark =
			net.runelite.client.plugins.questlist.QuestGuides.of("Witch's Potion");
		final net.runelite.client.plugins.questlist.QuestPlaces.Place noTile =
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(impForMark, 1);
		expect(noTile != null && noTile.label.endsWith(", this step has no tile")
			&& atEnd.label.endsWith(ghost.quest),
			"quest-helper-test: the mark's label is \"" + (noTile == null ? "none" : noTile.label)
				+ "\" for a step with no tile, and \"" + atEnd.label + "\" at the end");
		// Step 621: a basement tile is a separate map far north in tile numbers, so the header
		// must say where it is, not how far the numbers are apart. The Restless Ghost's step 6
		// is the Wizards' Tower basement at 3120,9566.
		final net.runelite.client.plugins.questlist.QuestGuides.Guide ghostWhere =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost");
		final String under = net.runelite.client.plugins.questlist.QuestPlaces.whereText(
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghostWhere, 5), 3244, 3205, 0);
		final String surface = net.runelite.client.plugins.questlist.QuestPlaces.whereText(
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghostWhere, 0), 3120, 9566, 0);
		expect("in a cave or basement".equals(under) && "on the surface".equals(surface),
			"quest-helper-test: the header says \"" + under + "\" and \"" + surface
				+ "\" across the surface and the underground");
		// Step 622: a long walk on the surface reads "far to the south-east", not a count of a
		// thousand tiles, and a short walk keeps its count.
		final String far = net.runelite.client.plugins.questlist.QuestPlaces.whereText(
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghostWhere, 0), 3244, 1205, 0);
		final String near = net.runelite.client.plugins.questlist.QuestPlaces.whereText(
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghostWhere, 0), 3232, 3205, 0);
		expect("far to the north".equals(far) && "12 tiles east".equals(near),
			"quest-helper-test: the header says \"" + far + "\" far away and \"" + near + "\" nearby");
		System.out.println("quest-helper-test marks step1=" + firstStep.x + "," + firstStep.y
			+ " end=" + atEnd.x + "," + atEnd.y + " no-tile=\"" + (noTile == null ? "none" : noTile.label)
			+ "\" under=\"" + under + "\" surface=\"" + surface + "\" far=\"" + far + "\"");

		// Step 570: the quest journal's own words name the step, which is the only
		// per-step signal a plain quest has. The text is Imp Catcher's own, copied
		// from ImpCatcher.drawJournal in the server.
		final net.runelite.client.plugins.questlist.QuestGuides.Guide imp =
			net.runelite.client.plugins.questlist.QuestGuides.of("Imp Catcher");
		final int startSheet = imp.stepForJournal(java.util.List.of(
			"I can start this quest by speaking to Wizard Mizgog who is", "in the Wizard's Tower",
			"There are no requirements for this quest."), java.util.List.<String>of());
		final int beadsSheet = imp.stepForJournal(java.util.List.of(
			"I need to collect some items by killing Imps.", "1 Black Bead", "1 Red Bead"),
			java.util.List.of("I have spoken to Wizard Mizgog."));
		final int allBeads = imp.stepForJournal(java.util.List.of(
			"I have collected all the missing beads and need to return them to Wizard Mizgog."),
			java.util.List.<String>of());
		expect(startSheet == 0 && beadsSheet == 1 && allBeads == 2,
			"quest-helper-test: the journal rule gives " + startSheet + ", " + beadsSheet
				+ ", " + allBeads + " for Imp Catcher steps 1, 2 and 3");
		System.out.println("quest-helper-test journal start=" + startSheet + " beads=" + beadsSheet
			+ " all=" + allBeads);
		// A child that holds a crossed-out sentence and a to-do sentence is split, so the
		// to-do line can still name a step: The Tourist Trap writes its journal that way.
		final java.util.List<String> mixed = net.runelite.client.plugins.questlist.QuestSheet.pieces(
			"<str>I have paid the dwarfs.</str> I should take the metal key to the dwarf.");
		expect(mixed.size() == 2 && mixed.get(0).startsWith("<str>")
			&& !mixed.get(1).contains("<str>") && mixed.get(1).startsWith("I should take"),
			"quest-helper-test: a mixed journal child is not split: " + mixed);
		// A struck run ends at the next tag, which is how the game's font draws it, so a
		// to-do sentence after a struck one in the same child stays a to-do line.
		final java.util.List<String> reset = net.runelite.client.plugins.questlist.QuestSheet.pieces(
			"Stop. <str>Done sentence <col=FF0000>To-do sentence");
		expect(reset.size() == 3 && reset.get(1).startsWith("<str>")
			&& !reset.get(2).contains("<str>"),
			"quest-helper-test: a colour tag does not end the strike: " + reset);
		System.out.println("quest-helper-test journal mixed=" + mixed.size() + " reset=" + reset.size());

		// The saved step, clamped to the guide, survives a config write and read.
		final String written = net.runelite.client.plugins.questlist.QuestGuides.withStep("", "Witch's House", 3);
		if (net.runelite.client.plugins.questlist.QuestGuides.current(written, "Witch's House") != 3) {
			throw new IllegalStateException("quest-helper-test: saved step does not read back: " + written);
		}
		final String clamped = net.runelite.client.plugins.questlist.QuestGuides.withStep(
			"Witch's House=99", "Witch's House", 99);
		if (net.runelite.client.plugins.questlist.QuestGuides.current(clamped, "Witch's House")
			!= net.runelite.client.plugins.questlist.QuestGuides.of("Witch's House").steps.size()) {
			throw new IllegalStateException("quest-helper-test: the step was not clamped: " + clamped);
		}
		final java.util.Set<String> carried = new java.util.HashSet<>(java.util.Set.of("egg"));
		final String line = net.runelite.client.plugins.questlist.QuestGuides.itemLine(
			java.util.List.of("Egg", "Bucket of milk"), carried);
		if (!line.equals("Egg (have), Bucket of milk (missing)")) {
			throw new IllegalStateException("quest-helper-test: item line is \"" + line + "\"");
		}
		// The panel builds, shows the selected guide and hides it again.
		final java.io.File file;
		try {
			file = java.io.File.createTempFile("9lite-quest-helper-test", ".json");
			file.deleteOnExit();
		} catch (java.io.IOException e) {
			throw new IllegalStateException("quest-helper-test: no temp config file", e);
		}
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		// The tile highlight is a saved option and is on for a fresh profile.
		if (!configManager.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class)
			.worldMarker()) {
			throw new IllegalStateException("quest-helper-test: the world tile marker is off by default");
		}
		final net.runelite.client.plugins.questlist.QuestListPanel panel =
			new net.runelite.client.plugins.questlist.QuestListPanel(configManager);
		panel.selectGuide("Witch's House");
		// The panel renders on the event thread, so the test waits for that queue.
		try {
			javax.swing.SwingUtilities.invokeAndWait(() -> { });
		} catch (Exception e) {
			throw new IllegalStateException("quest-helper-test: the event thread did not run", e);
		}
		if (!panel.isGuideVisible() || panel.guideLineCount() < 3) {
			throw new IllegalStateException("quest-helper-test: the guide block did not show (visible="
				+ panel.isGuideVisible() + " lines=" + panel.guideLineCount() + ")");
		}
		panel.selectGuide(null);
		try {
			javax.swing.SwingUtilities.invokeAndWait(() -> { });
		} catch (Exception e) {
			throw new IllegalStateException("quest-helper-test: the event thread did not run", e);
		}
		if (panel.isGuideVisible()) {
			throw new IllegalStateException("quest-helper-test: the guide block did not hide");
		}
		// The guide follows the game's own value. Varp 197 is the Tourist Trap's
		// quest config (TouristTrap.java: super(..., 197, 0, 1, 30)) and 30 is the
		// complete value; 1 is the older in-progress value, so it must not move the
		// guide back.
		boolean autoChecked = false;
		if (rt4.VarpDomain.activeVarps.length > 197) {
			final int before = rt4.VarpDomain.activeVarps[197];
			rt4.VarpDomain.activeVarps[197] = 30;
			panel.selectGuide("The Tourist Trap");
			try {
				javax.swing.SwingUtilities.invokeAndWait(() -> { });
			} catch (Exception e) {
				throw new IllegalStateException("quest-helper-test: the event thread did not run", e);
			}
			String progress = configManager.getConfig(
				net.runelite.client.plugins.questlist.QuestListConfig.class).progress();
			if (net.runelite.client.plugins.questlist.QuestGuides.current(progress, "The Tourist Trap") != 13) {
				throw new IllegalStateException("quest-helper-test: stage 30 left the guide at " + progress);
			}
			rt4.VarpDomain.activeVarps[197] = 1;
			try {
				javax.swing.SwingUtilities.invokeAndWait(() -> { });
			} catch (Exception e) {
				throw new IllegalStateException("quest-helper-test: the event thread did not run", e);
			}
			progress = configManager.getConfig(
				net.runelite.client.plugins.questlist.QuestListConfig.class).progress();
			if (net.runelite.client.plugins.questlist.QuestGuides.current(progress, "The Tourist Trap") != 13) {
				throw new IllegalStateException(
					"quest-helper-test: a repeated older value moved the guide back: " + progress);
			}
			rt4.VarpDomain.activeVarps[197] = before;
			autoChecked = true;
		}
		// Step 581: the panel's own refresh takes the step the journal's words name. The
		// sheet goes into interface 275, the panel reads it on its next refresh, and the
		// saved step must land on the step whose phrase the sheet carries.
		final rt4.Component[][] beforePanelSheet = rt4.InterfaceList.components;
		final rt4.Component[][] panelSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = panelSheets;
		final int journalStep2;
		final int journalStep4;
		try {
			panel.selectGuide(null);
			setSheet(panelSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			journalStep2 = panel.guideStep();
			setSheet(panelSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"<str>I need to collect some items by killing Imps.",
				"I have collected all the missing beads");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			journalStep4 = panel.guideStep();
		} finally {
			rt4.InterfaceList.components = beforePanelSheet;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(journalStep2 == 2 && journalStep4 == 3,
			"quest-helper-test: the panel took the journal to step " + journalStep2
				+ " then " + journalStep4 + ", not 2 then 3");
		System.out.println("quest-helper-test panel journal step=" + journalStep2 + " then=" + journalStep4);
		// Step 613: the guide block says which signal moved it. The sheet names step 4 and
		// the quest value names nothing, so the words are what moved it, and the block must
		// say so rather than claim the quest stage did.
		final rt4.Component[][] beforeNote = rt4.InterfaceList.components;
		final rt4.Component[][] noteSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = noteSheets;
		final String noteBlock;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			setSheet(noteSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.",
				"I have collected all the missing beads");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			noteBlock = String.join(" | ", panel.guideText());
		} finally {
			rt4.InterfaceList.components = beforeNote;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(noteBlock.contains("Your quest journal set this step")
			&& !noteBlock.contains("Your quest stage set this step"),
			"quest-helper-test: the block said \"" + noteBlock + "\"");
		System.out.println("quest-helper-test journal-note words="
			+ noteBlock.contains("Your quest journal set this step"));
		// Step 617: the note is not stuck on the journal. With no sheet at all and the quest
		// value naming a later step, the block must say the stage set it, so a player who
		// plays on sees the line change when the other signal takes over.
		final rt4.Component[][] beforeStageNote = rt4.InterfaceList.components;
		final rt4.Component[][] blankSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = blankSheets;
		final int beforeStageVarp = rt4.VarpDomain.activeVarps[107];
		final String stageBlock;
		final int stageStep;
		int stageValue = -1;
		int stageWanted = -1;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			// A quest whose journal was never read: no cached words at all, so only the value
			// can name a step. The Restless Ghost's value is 107.
			final net.runelite.client.plugins.questlist.QuestGuides.Guide cat =
				net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost");
			// The value that names the first step, so the guide cannot have got there by
			// holding an earlier step: the block can only credit the stage.
			for (int v = 0; v <= 20 && cat != null && stageValue < 0; v++) {
				if (cat.stepForStage(v) == 0) {
					stageValue = v;
					stageWanted = 0;
				}
			}
			rt4.VarpDomain.activeVarps[107] = stageValue;
			panel.selectGuide(null);
			pumpEdt();
			panel.selectGuide("The Restless Ghost");
			pumpEdt();
			stageStep = panel.guideStep();
			stageBlock = String.join(" | ", panel.guideText());
		} finally {
			rt4.VarpDomain.activeVarps[107] = beforeStageVarp;
			rt4.InterfaceList.components = beforeStageNote;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect((stageValue < 0 || stageStep == stageWanted + 1)
			&& !stageBlock.contains("Your quest journal set this step"),
			"quest-helper-test: with the sheet blank and the value on step " + (stageWanted + 1)
				+ " the block said \"" + stageBlock + "\"");
		expect(stageValue < 0 || stageBlock.contains("Your quest stage set this step"),
			"quest-helper-test: the value " + stageValue + " named step " + (stageWanted + 1)
				+ " but the block did not credit the stage: \"" + stageBlock + "\"");
		System.out.println("quest-helper-test stage-note step=" + stageStep + " value=" + stageValue
			+ " stage=" + stageBlock.contains("Your quest stage set this step")
			+ " words=" + stageBlock.contains("Your quest journal set this step"));
		// Step 584: the automatic advance has an off switch, and it must win. With it off
		// the sheet names step 2 and the guide stays at step 1; with it on the same sheet
		// moves the guide, so the switch, not a broken rule, is what stopped it.
		final rt4.Component[][] beforeSwitch = rt4.InterfaceList.components;
		final rt4.Component[][] switchSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = switchSheets;
		final int withOff;
		final int withOn;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "false");
			panel.selectGuide(null);
			setSheet(switchSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			panel.refresh();
			pumpEdt();
			withOff = panel.guideStep();
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "true");
			panel.refresh();
			pumpEdt();
			withOn = panel.guideStep();
		} finally {
			rt4.InterfaceList.components = beforeSwitch;
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "true");
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(withOff == 1 && withOn == 2,
			"quest-helper-test: with the switch off the guide moved to " + withOff
				+ " and with it on to " + withOn + "; expected 1 then 2");
		System.out.println("quest-helper-test switch off=" + withOff + " on=" + withOn);
		// Step 583: a Done click outranks the journal until the journal changes. The sheet
		// still names step 2, so without the hold the rule would pull the guide back to 2
		// on the next refresh and the button would look broken.
		final rt4.Component[][] beforeHold = rt4.InterfaceList.components;
		final rt4.Component[][] holdSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = holdSheets;
		final int afterDone;
		final int afterHeldRefresh;
		final int afterNewSheet;
		final int afterBack;
		final int afterBackHeld;
		try {
			// Start from the first step: the check above left this quest at step 4.
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			panel.selectGuide(null);
			setSheet(holdSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			panel.guideAction("done");
			pumpEdt();
			afterDone = panel.guideStep();
			panel.refresh();
			pumpEdt();
			afterHeldRefresh = panel.guideStep();
			setSheet(holdSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"<str>I need to collect some items by killing Imps.",
				"I have collected all the missing beads");
			panel.refresh();
			pumpEdt();
			afterNewSheet = panel.guideStep();
			panel.guideAction("back");
			pumpEdt();
			afterBack = panel.guideStep();
			panel.refresh();
			pumpEdt();
			afterBackHeld = panel.guideStep();
		} finally {
			rt4.InterfaceList.components = beforeHold;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(afterDone == 3 && afterHeldRefresh == 3 && afterNewSheet == 3 && afterBack == 2
			&& afterBackHeld == 2,
			"quest-helper-test: Done gave " + afterDone + " and held " + afterHeldRefresh
				+ ", the new sheet gave " + afterNewSheet + ", Back gave " + afterBack
				+ " and held " + afterBackHeld + "; expected 3, 3, 3, 2, 2");
		System.out.println("quest-helper-test hold done=" + afterDone + "/" + afterHeldRefresh
			+ " sheet=" + afterNewSheet + " back=" + afterBack + "/" + afterBackHeld);
		// Step 580: the plugin's overlay reads the open sheet itself, so a journal opened
		// while another plugin's panel shows is still seen. The test puts a made-up sheet
		// in interface 275 and calls the plugin's own read, not the panel's refresh.
		final rt4.Component[] sheet = new rt4.Component[12];
		for (int index = 0; index < sheet.length; index++) {
			sheet[index] = new rt4.Component();
		}
		sheet[2].text = rt4.JagString.parse("Imp Catcher");
		sheet[4].text = rt4.JagString.parse("<str>I have spoken to Wizard Mizgog.");
		sheet[5].text = rt4.JagString.parse("I need to collect some items by killing Imps.");
		final rt4.Component[][] interfaces = new rt4.Component[276][];
		interfaces[net.runelite.client.plugins.questlist.QuestSheet.INTERFACE] = sheet;
		final rt4.Component[][] beforeInterfaces = rt4.InterfaceList.components;
		rt4.InterfaceList.components = interfaces;
		try {
			new net.runelite.client.plugins.questlist.QuestListPlugin(configManager,
				new net.runelite.client.plugins.overlay.OverlayLayer()).readSheet();
		} finally {
			rt4.InterfaceList.components = beforeInterfaces;
		}
		final String readTitle = net.runelite.client.plugins.questlist.QuestSheet.lastTitle();
		final java.util.List<String> readLines =
			net.runelite.client.plugins.questlist.QuestSheet.cached("Imp Catcher");
		final java.util.List<String> readDone =
			net.runelite.client.plugins.questlist.QuestSheet.doneLines("Imp Catcher");
		expect("Imp Catcher".equals(readTitle) && readLines.size() == 1 && readDone.size() == 1
			&& readLines.get(0).startsWith("I need to collect"),
			"quest-helper-test: the plugin's overlay read \"" + readTitle + "\" to do "
				+ readLines + " done " + readDone);
		System.out.println("quest-helper-test sheet read title=" + readTitle + " todo="
			+ readLines.size() + " done=" + readDone.size());
		// Step 585: the saved step survives a restart. A new config manager on the same
		// file and a new panel must open the quest at the step the old one saved, which is
		// what makes closing the client harmless.
		final rt4.Component[][] beforeRestart = rt4.InterfaceList.components;
		final rt4.Component[][] restartSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = restartSheets;
		final int savedStep;
		final int restartedStep;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "true");
			panel.selectGuide(null);
			setSheet(restartSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			panel.guideAction("done");
			pumpEdt();
			savedStep = panel.guideStep();
			final net.runelite.client.plugins.questlist.QuestListPanel restarted =
				new net.runelite.client.plugins.questlist.QuestListPanel(
					new net.runelite.client.config.ConfigManager(file));
			restarted.selectGuide("Imp Catcher");
			pumpEdt();
			restartedStep = restarted.guideStep();
			restarted.selectGuide(null);
		} finally {
			rt4.InterfaceList.components = beforeRestart;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(savedStep == 3 && restartedStep == 3,
			"quest-helper-test: the guide saved step " + savedStep + " but a new panel opened at "
				+ restartedStep + "; expected 3 and 3");
		System.out.println("quest-helper-test restart saved=" + savedStep + " reopened="
			+ restartedStep);
		// Step 586: the automatic mark follows a step change and nothing else, so a
		// player who clears it keeps it clear until the guide really moves. With the
		// switch off, a step change must not mark anything.
		final boolean markOnStart;
		final boolean markAfterClear;
		final boolean markAfterStep;
		final boolean markWithSwitchOff;
		try {
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(null);
			panel.selectGuide("The Restless Ghost");
			pumpEdt();
			markOnStart = net.runelite.client.plugins.questlist.QuestPlaces.selected() != null;
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(null);
			panel.refresh();
			pumpEdt();
			markAfterClear = net.runelite.client.plugins.questlist.QuestPlaces.selected() != null;
			panel.guideAction("done");
			pumpEdt();
			markAfterStep = net.runelite.client.plugins.questlist.QuestPlaces.selected() != null;
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoMarkStep", "false");
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(null);
			panel.guideAction("done");
			pumpEdt();
			markWithSwitchOff = net.runelite.client.plugins.questlist.QuestPlaces.selected() != null;
		} finally {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoMarkStep", "true");
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(null);
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(markOnStart && !markAfterClear && markAfterStep && !markWithSwitchOff,
			"quest-helper-test: the automatic mark was on=" + markOnStart + " cleared="
				+ markAfterClear + " moved=" + markAfterStep + " off=" + markWithSwitchOff
				+ "; expected true, false, true, false");
		System.out.println("quest-helper-test automark on=" + markOnStart + " cleared="
			+ markAfterClear + " moved=" + markAfterStep + " off=" + markWithSwitchOff);
		// Step 587: a finished quest puts the guide at its end, whatever its steps say.
		// Imp Catcher's varp 160 reads 2 when the quest is complete.
		final int impTotal = net.runelite.client.plugins.questlist.QuestGuides.of("Imp Catcher")
			.steps.size();
		String completeStep;
		String completeLine = "skipped";
		if (rt4.VarpDomain.activeVarps.length > 160) {
			final int beforeVarp = rt4.VarpDomain.activeVarps[160];
			final int completeAtEnd;
			try {
				configManager.setConfiguration(
					net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
				rt4.VarpDomain.activeVarps[160] = 2;
				panel.selectGuide("Imp Catcher");
				pumpEdt();
				completeAtEnd = panel.guideStep();
				// Step 603: the report line must not name a step past the end. A live run
				// printed "step=8" for a seven-step guide when the quest was complete.
				completeLine = panel.journalLine();
			} finally {
				rt4.VarpDomain.activeVarps[160] = beforeVarp;
				panel.selectGuide(null);
				pumpEdt();
			}
			expect(completeAtEnd == impTotal + 1, "quest-helper-test: a complete quest left the guide at "
				+ completeAtEnd + ", not " + (impTotal + 1));
			completeStep = String.valueOf(completeAtEnd);
		} else {
			completeStep = "skipped";
		}
		expect(completeLine.contains(" step=done")
			&& completeLine.contains(" steps=" + impTotal),
			"quest-helper-test: a complete quest's report line was \"" + completeLine
				+ "\"; expected step=done and steps=" + impTotal);
		System.out.println("quest-helper-test complete step=" + completeStep + " of=" + (impTotal + 1));
		// Step 588: the guide never moves back on its own, and Done on the end stays at
		// the end. A player who opens an old journal sheet, or clicks Done one time too
		// many, must not lose their place.
		final rt4.Component[][] beforeClamp = rt4.InterfaceList.components;
		final rt4.Component[][] clampSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = clampSheets;
		final int reachedStep;
		final int afterOldSheet;
		final int doneAtEnd;
		final int doneAgain;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "true");
			panel.selectGuide(null);
			setSheet(clampSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"<str>I need to collect some items by killing Imps.",
				"I have collected all the missing beads");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			reachedStep = panel.guideStep();
			// The same player opens an older sheet: the rule must not pull the guide back.
			setSheet(clampSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.refresh();
			pumpEdt();
			afterOldSheet = panel.guideStep();
			panel.guideAction("done");
			pumpEdt();
			doneAtEnd = panel.guideStep();
			panel.guideAction("done");
			pumpEdt();
			doneAgain = panel.guideStep();
		} finally {
			rt4.InterfaceList.components = beforeClamp;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(reachedStep == 3 && afterOldSheet == 3 && doneAtEnd == 4 && doneAgain == 4,
			"quest-helper-test: the guide reached " + reachedStep + ", an old sheet gave "
				+ afterOldSheet + ", Done at the end gave " + doneAtEnd + " then " + doneAgain
				+ "; expected 3, 3, 4, 4");
		System.out.println("quest-helper-test clamp reached=" + reachedStep + " old=" + afterOldSheet
			+ " done=" + doneAtEnd + "/" + doneAgain);
		// Step 589: a guide reads its own quest's journal, not whichever sheet is open.
		// The cache is keyed by the sheet's title, so a sheet for another quest must
		// leave the guide alone even when it carries this quest's words.
		final String[] foreign = {"<str>I can start this quest by speaking to",
			"<str>I need to find the", "I should take this"};
		final rt4.Component[][] beforeForeign = rt4.InterfaceList.components;
		final rt4.Component[][] foreignSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = foreignSheets;
		final int withForeignSheet;
		final int withOwnSheet;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "autoAdvance", "true");
			panel.selectGuide(null);
			setSheet(foreignSheets, "Cook's Assistant", foreign);
			panel.selectGuide("Rune Mysteries");
			pumpEdt();
			withForeignSheet = panel.guideStep();
			setSheet(foreignSheets, "Rune Mysteries", foreign);
			panel.refresh();
			pumpEdt();
			withOwnSheet = panel.guideStep();
		} finally {
			rt4.InterfaceList.components = beforeForeign;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(withForeignSheet == 1 && withOwnSheet == 3,
			"quest-helper-test: another quest's sheet gave step " + withForeignSheet
				+ " and its own gave " + withOwnSheet + "; expected 1 then 3");
		System.out.println("quest-helper-test foreign sheet=" + withForeignSheet + " own="
			+ withOwnSheet);
		// Step 590: the line an owner sends back with -D9lite.journalDump=true carries the
		// sheet and the step, so the report names both.
		final rt4.Component[][] beforeDump = rt4.InterfaceList.components;
		final rt4.Component[][] dumpSheets = new rt4.Component[276][];
		rt4.InterfaceList.components = dumpSheets;
		final String dumpLine;
		try {
			// The saved step is set by hand here: this check is about the text of the line,
			// and an earlier check left the panel holding a step of its own.
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress",
				net.runelite.client.plugins.questlist.QuestGuides.withStep("", "Imp Catcher", 1));
			panel.selectGuide(null);
			setSheet(dumpSheets, "Imp Catcher",
				"<str>I can start this quest by speaking to Wizard Mizgog.",
				"I need to collect some items by killing Imps.");
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			dumpLine = panel.journalLine();
		} finally {
			rt4.InterfaceList.components = beforeDump;
			panel.selectGuide(null);
			pumpEdt();
		}
		expect(dumpLine.contains("journal-dump title=Imp Catcher")
			&& dumpLine.contains("todo=I need to collect some items by killing Imps")
			&& dumpLine.contains("done=I can start this quest by speaking to Wizard Mizgog")
			&& dumpLine.contains("guide=Imp Catcher step=2"),
			"quest-helper-test: the journal dump reads \"" + dumpLine + "\"");
		System.out.println("quest-helper-test " + dumpLine);
		// Step 592: the block shows the step the panel saved, not another one. Everything
		// above reads the saved number; this reads the words on the panel.
		final java.util.List<String> shown;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress",
				net.runelite.client.plugins.questlist.QuestGuides.withStep("", "Imp Catcher", 1));
			panel.selectGuide("Imp Catcher");
			pumpEdt();
			shown = panel.guideText();
		} finally {
			panel.selectGuide(null);
			pumpEdt();
		}
		final String blockText = String.join(" | ", shown);
		expect(shown.size() >= 3 && shown.get(0).contains("Guide: Imp Catcher")
			&& blockText.contains("Step 2 of 3")
			&& blockText.contains("Kill imps for the four beads")
			&& blockText.contains("Next: Give the four beads to Wizard Mizgog"),
			"quest-helper-test: the block shows \"" + blockText + "\"");
		System.out.println("quest-helper-test block lines=" + shown.size() + " step2="
			+ blockText.contains("Step 2 of 3"));
		// Step 593: a step that hands over or needs items lists them, and with the backpack
		// unheard of - no game, so nothing is carried - each one reads "(missing)".
		final java.util.List<String> itemBlock;
		try {
			configManager.setConfiguration(
				net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress",
				net.runelite.client.plugins.questlist.QuestGuides.withStep("", "Ernest the Chicken", 2));
			panel.selectGuide("Ernest the Chicken");
			pumpEdt();
			itemBlock = panel.guideText();
		} finally {
			panel.selectGuide(null);
			pumpEdt();
		}
		final String itemsShown = String.join(" | ", itemBlock);
		expect(itemsShown.contains("Items:") && itemsShown.contains("- Oil can (missing)")
			&& itemsShown.contains("Step 3 of"),
			"quest-helper-test: the item block reads \"" + itemsShown + "\"");
		System.out.println("quest-helper-test items listed=" + itemsShown.contains("Items:")
			+ " missing=" + itemsShown.contains("- Oil can (missing)"));
		// Step 944: the Quest Helper metadata, icon, active quest, item counts and
		// count/until auto-advance. The five easy guides were checked against the
		// server quest classes (docs/QUEST_HELPER_REVIEW.md).
		final net.runelite.client.plugins.questlist.QuestGuides.Guide cookMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Cook's Assistant");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide doricMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Doric's Quest");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide ghostMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide impMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Imp Catcher");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide runeMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Rune Mysteries");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide romeoMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Romeo & Juliet");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide ernestMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Ernest the Chicken");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide knightMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Knight's Sword");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide clockMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Clock Tower");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide druidMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Druidic Ritual");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide fishingMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Fishing Contest");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide plagueMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("Plague City");
		final net.runelite.client.plugins.questlist.QuestGuides.Guide digMeta =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Dig Site");
		// Step 949: the other fifty reviewed guides, in five batches. Each check names a
		// requirement, item, enemy or reward from docs/QUEST_HELPER_REVIEW.md.
		final boolean batchMetaOk =
			guideMetaHas("Black Knights' Fortress", "12 Quest Points", "Iron chainbody", "2500 Coins")
			&& guideMetaHas("Demon Slayer", "Delrith (level 27)", "Silverlight")
			&& guideMetaHas("Dragon Slayer", "18,650 Strength XP", "Anti-dragon shield")
			&& guideMetaHas("Pirate's Treasure", "Karamjan rum", "2 Quest Points")
			&& guideMetaHas("Prince Ali Rescue", "3 Beer", "700 Coins")
			&& guideMetaHas("Shield of Arrav", "20 Coins", "600 Coins")
			&& guideMetaHas("Vampire Slayer", "Count Draynor (level 34)", "4,825 Attack XP")
			&& guideMetaHas("Big Chompy Bird Hunting", "30 Ranged", "735 Ranged XP")
			&& guideMetaHas("Zogre Flesh Eaters", "Jungle Potion", "2,000 Herblore XP")
			&& guideMetaHas("Creature of Fenkenstrain", "Ghostspeak amulet", "1,000 Thieving XP")
			&& guideMetaHas("Death Plateau", "Iron bar", "3,000 Attack XP")
			&& guideMetaHas("Desert Treasure", "53 Thieving", "20,000 Magic XP")
			&& guideMetaHas("Elemental Workshop II", "2 Elemental metal", "7500 Smithing XP")
			&& guideMetaHas("Family Crest", "Family gauntlets", "Chronozon")
			&& guideMetaHas("Fight Arena", "Bouncer (level 137)", "12,175 Attack XP")
			&& guideMetaHas("The Fremennik Trials", "Knife", "3 Quest Points")
			&& guideMetaHas("Waterfall Quest", "6 Water rune", "13,750 Strength XP")
			&& guideMetaHas("Garden of Tranquility", "Secateurs", "5,000 Farming XP")
			&& guideMetaHas("Gertrude's Cat", "Doogle leaves", "1,525 Cooking XP")
			&& guideMetaHas("The Golem", "Level 20 Crafting", "1,000 Thieving XP")
			&& guideMetaHas("The Grand Tree", "Black Demon (level 172)", "7900 Agility XP")
			&& guideMetaHas("The Hand in the Sand", "Beer", "9,000 Crafting XP")
			&& guideMetaHas("Haunted Mine", "Priest in Peril", "22,000 Strength XP")
			&& guideMetaHas("Hazeel Cult", "Alomone", "2,000 Coins")
			&& guideMetaHas("Heroes' Quest", "55 Quest Points", "Access to the Heroes' Guild")
			&& guideMetaHas("Horror from the Deep", "Molten glass", "4662 Magic XP")
			&& guideMetaHas("Jungle Potion", "Clean snake weed", "775 Herblore XP")
			&& guideMetaHas("Lost City", "31 Crafting", "Tree Spirit (level 101)")
			&& guideMetaHas("Merlin's Crystal", "Bat bones", "Excalibur")
			&& guideMetaHas("Monk's Friend", "Child's blanket", "8 Law runes")
			&& guideMetaHas("Murder Mystery", "2,000 Coins")
			&& guideMetaHas("Nature Spirit", "Priest in Peril", "3,000 Crafting XP")
			&& guideMetaHas("Observatory Quest", "1 Molten glass", "2,250 Crafting XP")
			&& guideMetaHas("Priest in Peril", "50 Rune essence", "Wolfbane dagger")
			&& guideMetaHas("Rag and Bone Man", "8 Jug of vinegar", "500 Cooking XP")
			&& guideMetaHas("Recruitment Drive", "Druidic Ritual", "1,000 Prayer XP")
			&& guideMetaHas("Roving Elves", "Moss giant guardian (level 84)", "10,000 Strength XP")
			&& guideMetaHas("Scorpion Catcher", "Level 31 Prayer", "6,625 Strength XP")
			&& guideMetaHas("Sea Slug", "Oyster pearls", "7,175 Fishing XP")
			&& guideMetaHas("Sheep Herder", "Sheep feed", "3,100 Coins")
			&& guideMetaHas("A Soul's Bane", "Rope", "1 Quest Point")
			&& guideMetaHas("Tears of Guthix", "Sapphire lantern", "1,000 Crafting XP")
			&& guideMetaHas("Temple of Ikov", "20 Limpwurt root", "10,500 Ranged XP")
			&& guideMetaHas("The Tourist Trap", "Desert robe", "4,650 XP")
			&& guideMetaHas("Witch's House", "The Experiment (level 53)", "6,325 Hitpoints XP")
			&& guideMetaHas("Tree Gnome Village", "6 Logs", "11,450 Attack XP")
			&& guideMetaHas("Tribal Totem", "21 Thieving", "1,775 Thieving XP")
			&& guideMetaHas("Troll Stronghold", "12 Coins", "2 Mysterious lamps")
			&& guideMetaHas("All Fired Up", "Tinderbox", "20,000 Coins")
			&& guideMetaHas("While Guthix Sleeps", "270 Quest Points", "Lump of dragon metal");
		final boolean metaOk = cookMeta != null && doricMeta != null && ghostMeta != null
			&& impMeta != null && runeMeta != null && romeoMeta != null && ernestMeta != null && knightMeta != null
			&& clockMeta != null && druidMeta != null && fishingMeta != null && plagueMeta != null && digMeta != null
			&& cookMeta.requiredItems.contains("Egg")
			&& cookMeta.recommendedItems.contains("Empty pot")
			&& cookMeta.rewards.contains("300 Cooking XP")
			&& doricMeta.generalRequirements.get(0).contains("not required")
			&& doricMeta.requiredItems.contains("6 Clay")
			&& doricMeta.recommended.size() == 1
			&& ghostMeta.enemies.size() == 1 && ghostMeta.enemies.get(0).contains("Skeleton")
			&& ghostMeta.rewards.contains("1125 Prayer XP")
			&& impMeta.rewards.contains("Amulet of accuracy")
			&& impMeta.requiredItems.contains("Yellow bead")
			&& runeMeta.rewards.contains("Air talisman")
			&& romeoMeta.rewards.contains("5 Quest Points")
			&& ernestMeta.requiredItems.contains("Pressure gauge")
			&& ernestMeta.rewards.contains("300 Coins")
			&& knightMeta.generalRequirements.get(0).contains("10 Mining")
			&& knightMeta.requiredItems.contains("Blurite ore")
			&& knightMeta.rewards.contains("12,725 Smithing XP")
			&& clockMeta.rewards.contains("500 Coins")
			&& clockMeta.requiredItems.contains("White cog")
			&& druidMeta.rewards.contains("250 Herblore XP")
			&& druidMeta.requiredItems.contains("Raw bear meat")
			&& fishingMeta.requiredItems.contains("Garlic")
			&& fishingMeta.rewards.contains("2437 Fishing XP")
			&& plagueMeta.rewards.contains("An Ardougne teleport scroll")
			&& plagueMeta.requiredItems.contains("Dwellberries")
			&& digMeta.generalRequirements.get(0).contains("25 Thieving")
			&& digMeta.rewards.contains("2 Gold bars")
			&& batchMetaOk;
		expect(metaOk, "quest-helper-test: the checked quest metadata is wrong");
		final boolean iconOk = net.runelite.client.plugins.questlist.QuestListPanel.class
			.getResource("/net/runelite/client/plugins/questlist/quest_icon.png") != null
			&& net.runelite.client.plugins.questlist.QuestListPanel.class
			.getResource("/net/runelite/client/plugins/questlist/start.png") != null
			&& "/net/runelite/client/plugins/questlist/quest_icon.png".equals(
				net.runelite.client.plugins.questlist.QuestListPlugin.class
					.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).icon());
		expect(iconOk, "quest-helper-test: the Quest Helper icon is missing or not set on the plugin");
		final java.util.Map<String, Integer> clayBag = java.util.Map.of("clay", 6);
		final java.util.Map<String, Integer> halfBag = java.util.Map.of("clay", 4);
		final java.util.Map<String, Integer> clayBank = java.util.Map.of("clay", 2);
		final int stateHave = net.runelite.client.plugins.questlist.QuestGuides.itemState(
			"6 Clay", clayBag, java.util.Collections.emptyMap());
		final int stateBank = net.runelite.client.plugins.questlist.QuestGuides.itemState(
			"6 Clay", halfBag, clayBank);
		final int stateMissing = net.runelite.client.plugins.questlist.QuestGuides.itemState(
			"6 Clay", halfBag, java.util.Collections.emptyMap());
		expect(stateHave == 2 && stateBank == 1 && stateMissing == 0,
			"quest-helper-test: count item states are " + stateHave + ", " + stateBank
				+ ", " + stateMissing + "; expected 2, 1, 0");
		final net.runelite.client.plugins.questlist.QuestGuides.Step milkStep =
			net.runelite.client.plugins.questlist.QuestGuides.of("Cook's Assistant").steps.stream()
				.filter(step -> step.countAmount == 1 && "Bucket of milk".equals(step.countItem))
				.findFirst().orElse(null);
		final net.runelite.client.plugins.questlist.QuestGuides.Step altarStep =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost").steps.stream()
				.filter(step -> step.untilVarp == 728 && step.untilValue == 5)
				.findFirst().orElse(null);
		final boolean countRule = milkStep != null && altarStep != null
			&& net.runelite.client.plugins.questlist.QuestListPanel.autoStateDone(
				milkStep, java.util.Map.of("bucket of milk", 1), 0)
			&& !net.runelite.client.plugins.questlist.QuestListPanel.autoStateDone(
				milkStep, java.util.Collections.emptyMap(), 0)
			&& net.runelite.client.plugins.questlist.QuestListPanel.autoStateDone(
				altarStep, java.util.Collections.emptyMap(), 5)
			&& !net.runelite.client.plugins.questlist.QuestListPanel.autoStateDone(
				altarStep, java.util.Collections.emptyMap(), 0);
		expect(countRule, "quest-helper-test: the count or until auto-advance rule is wrong");
		final int untilStep;
		if (rt4.VarpDomain.activeVarps.length > 728) {
			final int before728 = rt4.VarpDomain.activeVarps[728];
			try {
				configManager.setConfiguration(
					net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress",
					net.runelite.client.plugins.questlist.QuestGuides.withStep(
						"", "The Restless Ghost", 5));
				rt4.VarpDomain.activeVarps[728] = 5;
				panel.selectGuide("The Restless Ghost");
				pumpEdt();
				untilStep = panel.guideStep();
			} finally {
				rt4.VarpDomain.activeVarps[728] = before728;
				configManager.setConfiguration(
					net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "progress", "");
				panel.selectGuide(null);
				pumpEdt();
			}
		} else {
			untilStep = -1;
		}
		expect(untilStep == 7 || untilStep == -1,
			"quest-helper-test: until varp 728=5 left the guide at step " + untilStep + ", not 7");
		// The overview sections and the full step list are drawn, and the quest list
		// and search box hide while a guide is open.
		panel.selectGuide("Cook's Assistant");
		pumpEdt();
		final String cookAll = String.join(" | ", panel.guideAllText());
		final boolean cookSections = cookAll.contains("Requirements:")
			&& cookAll.contains("Required items:") && cookAll.contains("- Bucket of milk")
			&& cookAll.contains("Recommended:") && cookAll.contains("- Empty pot")
			&& cookAll.contains("Rewards:") && cookAll.contains("300 Cooking XP")
			&& cookAll.contains("All steps:")
			&& cookAll.contains("Give the bucket of milk, pot of flour and egg to the Cook")
			&& !panel.isQuestListVisible() && !panel.isSearchVisible();
		panel.selectGuide("The Restless Ghost");
		pumpEdt();
		final String ghostAll = String.join(" | ", panel.guideAllText());
		final boolean ghostSections = ghostAll.contains("Enemies:")
			&& ghostAll.contains("Skeleton (level 13)");
		panel.selectGuide(null);
		pumpEdt();
		final boolean closedShowsList = panel.isQuestListVisible() && panel.isSearchVisible();
		final boolean uiOk = cookSections && ghostSections && closedShowsList;
		expect(uiOk, "quest-helper-test: the overview sections or step list did not show (cook="
			+ cookSections + " ghost=" + ghostSections + " closed=" + closedShowsList + ")");
		// The active quest is saved in the config and a new panel opens it.
		configManager.setConfiguration(
			net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "activeQuest", "Cook's Assistant");
		final net.runelite.client.plugins.questlist.QuestListPanel reopened =
			new net.runelite.client.plugins.questlist.QuestListPanel(
				new net.runelite.client.config.ConfigManager(file));
		pumpEdt();
		final boolean visibleOnStart = reopened.isGuideVisible();
		final int stepOnStart = reopened.guideStep();
		final String activeName = new net.runelite.client.config.ConfigManager(file)
			.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class).activeQuest();
		final boolean reopenedOk = visibleOnStart && stepOnStart >= 1
			&& "Cook's Assistant".equals(activeName);
		reopened.selectGuide(null);
		pumpEdt();
		expect(reopenedOk, "quest-helper-test: the active quest did not reopen (visible="
			+ visibleOnStart + " step=" + stepOnStart + " saved=\"" + activeName + "\")");
		System.out.println("quest-helper-test review=65 meta=" + metaOk + " icon=" + iconOk
			+ " counts=" + stateHave + stateBank + stateMissing + " rules=" + countRule
			+ " until=" + untilStep + " ui=" + uiOk + " active=" + reopenedOk);
		System.out.println("quest-helper-test guides=" + count + " tracked="
			+ net.runelite.client.plugins.questlist.QuestData.QUESTS.length + " steps=" + steps
			+ " marked=" + marked + " staged=" + staged + " lined=" + lined
			+ " auto=" + (autoChecked ? "varp197" : "skipped"));
		// The panels start Swing timers that keep AWT's event thread alive.
		System.exit(0);
	}

	private static void searchEscapeTest() {
		final java.io.File file;
		try {
			file = java.io.File.createTempFile("9lite-search-escape-test", ".json");
			file.deleteOnExit();
		} catch (java.io.IOException e) {
			throw new IllegalStateException("search-escape-test: no temp config file", e);
		}
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final javax.swing.JComponent[] panels = {
			new net.runelite.client.plugins.questlist.QuestListPanel(configManager),
			new net.runelite.client.plugins.drops.DropsPanel(configManager),
			new net.runelite.client.plugins.shop.ShopPlugin(configManager).getPanel(),
		};
		final int[] expected = {1, 1, 2};
		int fields = 0;
		for (int i = 0; i < panels.length; i++) {
			final java.util.List<javax.swing.JTextField> boxes = new java.util.ArrayList<>();
			collectTextFields(panels[i], boxes);
			if (boxes.size() != expected[i]) {
				throw new IllegalStateException("search-escape-test: " + panels[i].getClass().getSimpleName()
					+ " has " + boxes.size() + " search boxes, expected " + expected[i]);
			}
			for (javax.swing.JTextField box : boxes) {
				final Object action = box.getInputMap().get(javax.swing.KeyStroke.getKeyStroke(
					java.awt.event.KeyEvent.VK_ESCAPE, 0));
				if (!net.runelite.client.ui.SearchFields.CLEAR_ACTION.equals(action)) {
					throw new IllegalStateException("search-escape-test: a box in "
						+ panels[i].getClass().getSimpleName() + " does not clear on Escape (bound to " + action + ")");
				}
				if (box.getActionMap().get(net.runelite.client.ui.SearchFields.CLEAR_ACTION) == null) {
					throw new IllegalStateException("search-escape-test: a box in "
						+ panels[i].getClass().getSimpleName() + " has the key but no clear action");
				}
				fields++;
			}
		}
		System.out.println("search-escape-test panels=" + panels.length + " fields=" + fields);
	}

	/** Every JTextField under this component, in tree order. */
	private static void collectTextFields(java.awt.Component root, java.util.List<javax.swing.JTextField> out) {
		if (root instanceof javax.swing.JTextField) {
			out.add((javax.swing.JTextField) root);
			return;
		}
		if (root instanceof java.awt.Container) {
			for (java.awt.Component child : ((java.awt.Container) root).getComponents()) {
				collectTextFields(child, out);
			}
		}
	}

	/**
	 * The quest list's filter box, as words matched against a quest's name and the
	 * words of its state. Pure, so it runs without a window or a client.
	 */
	private static void questFilterTest() {
		final String cook = "Cook's Assistant";
		final String knights = "Black Knights' Fortress";
		final net.runelite.client.plugins.questlist.QuestData.Status notStarted = net.runelite.client.plugins.questlist.QuestData.Status.NOT_STARTED;
		final net.runelite.client.plugins.questlist.QuestData.Status progress = net.runelite.client.plugins.questlist.QuestData.Status.IN_PROGRESS;
		final net.runelite.client.plugins.questlist.QuestData.Status complete = net.runelite.client.plugins.questlist.QuestData.Status.COMPLETE;
		final Object[][] cases = {
			{"", cook, notStarted, true},
			{"   ", cook, notStarted, true},
			{null, cook, notStarted, true},
			{"cook", cook, notStarted, true},
			{"COOK", cook, notStarted, true},
			{"assistant", cook, notStarted, true},
			{"progress", knights, progress, true},
			{"progress", cook, notStarted, false},
			{"not started", cook, notStarted, true},
			{"not", knights, progress, false},
			{"started", cook, notStarted, true},
			{"started", knights, progress, true},
			{"complete", knights, progress, false},
			{"done", knights, progress, false},
			{"cook progress", cook, notStarted, false},
			{"knights progress", knights, progress, true},
			{"zzz", cook, notStarted, false},
		};
		for (Object[] c : cases) {
			final boolean want = (Boolean) c[3];
			final boolean got = net.runelite.client.plugins.questlist.QuestListPanel.matches(
				(String) c[0], (String) c[1], (net.runelite.client.plugins.questlist.QuestData.Status) c[2]);
			if (got != want) {
				throw new IllegalStateException("quest-filter-test: \"" + c[0] + "\" against " + c[1]
					+ " (" + c[2] + ") was " + got + ", wanted " + want);
			}
		}
		// The state words the rows show, so a filter matches what the eye reads.
		for (net.runelite.client.plugins.questlist.QuestData.Status status
			: new net.runelite.client.plugins.questlist.QuestData.Status[] {notStarted, progress, complete}) {
			final String words = net.runelite.client.plugins.questlist.QuestListPanel.statusWords(status);
			if (!net.runelite.client.plugins.questlist.QuestListPanel.matches(words, "Anything", status)) {
				throw new IllegalStateException("quest-filter-test: " + status + " does not match its own words \"" + words + "\"");
			}
		}
		// The starting place is searchable too: "varrock" finds the quests whose Map
		// line says Varrock, and a quest without a place is not found by one.
		final Object[][] places = {
			{"lumbridge", cook, "the Cook, Lumbridge Castle kitchen", true},
			{"varrock", "Demon Slayer", "Gypsy Aris, Varrock square", true},
			{"VARROCK", "Romeo & Juliet", "Romeo, Varrock square", true},
			{"varrock", "Witch's House", "", false},
			{"varrock complete", "Shield of Arrav", "Reldo, Varrock library", true},
			{"cook", "Witch's House", "", false},
		};
		for (Object[] c : places) {
			final boolean want = (Boolean) c[3];
			final boolean got = net.runelite.client.plugins.questlist.QuestListPanel.matches(
				(String) c[0], (String) c[1], complete, (String) c[2]);
			if (got != want) {
				throw new IllegalStateException("quest-filter-test: \"" + c[0] + "\" against " + c[1]
					+ " at \"" + c[2] + "\" was " + got + ", wanted " + want);
			}
		}
		if (!net.runelite.client.plugins.questlist.QuestListPanel.placeWords("Demon Slayer")
				.contains("varrock")
			|| !net.runelite.client.plugins.questlist.QuestListPanel.placeWords("Witch's House").isEmpty()) {
			throw new IllegalStateException("quest-filter-test: the place words do not come from QuestPlaces");
		}
		// Escape in the filter box empties it, and the box's own listener then
		// restores the full list and saves "" - checked through the real binding.
		final javax.swing.JTextField box = new javax.swing.JTextField("knight");
		net.runelite.client.ui.SearchFields.installClearKey(box);
		final javax.swing.Action clear = box.getActionMap().get(
			net.runelite.client.ui.SearchFields.CLEAR_ACTION);
		if (clear == null || !net.runelite.client.ui.SearchFields.CLEAR_ACTION.equals(box.getInputMap().get(
				javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0)))) {
			throw new IllegalStateException("quest-filter-test: the filter box has no Escape binding");
		}
		clear.actionPerformed(new java.awt.event.ActionEvent(box, 0,
			net.runelite.client.ui.SearchFields.CLEAR_ACTION));
		if (!box.getText().isEmpty()) {
			throw new IllegalStateException("quest-filter-test: Escape left \"" + box.getText() + "\"");
		}
		if (net.runelite.client.plugins.questlist.QuestListPanel.matches("complete", "Anything", complete) != true
			|| net.runelite.client.plugins.questlist.QuestListPanel.matches("complete", "Anything", notStarted) != false) {
			throw new IllegalStateException("quest-filter-test: the complete state is not filterable");
		}
		// The filter is kept in the quest list's own config group, so a restart
		// brings it back. Checked through a real ConfigManager and file.
		final java.io.File file;
		try {
			file = java.io.File.createTempFile("9lite-filter-test", ".json");
			file.deleteOnExit();
			final net.runelite.client.config.ConfigManager store = new net.runelite.client.config.ConfigManager(file);
			final String fresh = store.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class).filter();
			if (!"".equals(fresh)) {
				throw new IllegalStateException("quest-filter-test: a fresh config has filter \"" + fresh + "\"");
			}
			store.setConfiguration(net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "filter", "knight");
			final net.runelite.client.config.ConfigManager reloaded = new net.runelite.client.config.ConfigManager(file);
			final String kept = reloaded.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class).filter();
			if (!"knight".equals(kept)) {
				throw new IllegalStateException("quest-filter-test: the filter was not kept, read \"" + kept + "\"");
			}
			System.out.println("quest-filter-test persisted filter=\"" + kept + "\"");
		} catch (java.io.IOException e) {
			throw new IllegalStateException("quest-filter-test: no temp file for the config", e);
		}
		System.out.println("quest-filter-test cases=" + cases.length + " places=" + places.length
			+ " statusWords escape ok");
	}

	/**
	 * The quest list's sort orders, applied to the real table: by name, by points
	 * most first, by points fewest first, each with a name tie-break.
	 */
	private static void questSortTest() {
		final java.util.List<net.runelite.client.plugins.questlist.QuestData.Quest> byName =
			sorted(net.runelite.client.plugins.questlist.QuestSort.NAME);
		final java.util.List<net.runelite.client.plugins.questlist.QuestData.Quest> most =
			sorted(net.runelite.client.plugins.questlist.QuestSort.POINTS_MOST);
		final java.util.List<net.runelite.client.plugins.questlist.QuestData.Quest> fewest =
			sorted(net.runelite.client.plugins.questlist.QuestSort.POINTS_FEWEST);
		if (byName.size() != net.runelite.client.plugins.questlist.QuestData.QUESTS.length) {
			throw new IllegalStateException("quest-sort-test: a sort lost rows (" + byName.size() + ")");
		}
		for (int i = 1; i < byName.size(); i++) {
			if (byName.get(i - 1).name.compareTo(byName.get(i).name) > 0) {
				throw new IllegalStateException("quest-sort-test: name order breaks at " + byName.get(i).name);
			}
			if (most.get(i - 1).questPoints < most.get(i).questPoints) {
				throw new IllegalStateException("quest-sort-test: most-points order breaks at " + most.get(i).name);
			}
			if (fewest.get(i - 1).questPoints > fewest.get(i).questPoints) {
				throw new IllegalStateException("quest-sort-test: fewest-points order breaks at " + fewest.get(i).name);
			}
		}
		// Equal-points quests fall back to the name, so the list is stable.
		for (int i = 1; i < most.size(); i++) {
			final net.runelite.client.plugins.questlist.QuestData.Quest a = most.get(i - 1);
			final net.runelite.client.plugins.questlist.QuestData.Quest b = most.get(i);
			if (a.questPoints == b.questPoints && a.name.compareTo(b.name) > 0) {
				throw new IllegalStateException("quest-sort-test: the tie break is wrong at " + a.name + " / " + b.name);
			}
		}
		System.out.println("quest-sort-test rows=" + byName.size()
			+ " name=" + byName.get(0).name
			+ " most=" + most.get(0).name + " (" + most.get(0).questPoints + "p)"
			+ " fewest=" + fewest.get(0).name + " (" + fewest.get(0).questPoints + "p)");
	}

	private static java.util.List<net.runelite.client.plugins.questlist.QuestData.Quest> sorted(
		net.runelite.client.plugins.questlist.QuestSort sort) {
		final java.util.List<net.runelite.client.plugins.questlist.QuestData.Quest> list =
			new java.util.ArrayList<>(java.util.Arrays.asList(net.runelite.client.plugins.questlist.QuestData.QUESTS));
		list.sort(net.runelite.client.plugins.questlist.QuestListPanel.comparator(sort));
		return list;
	}

	/**
	 * The quest marker policy: when a sheet opening moves the mark, and when it must
	 * leave a click alone. Pure, so it runs without a window.
	 */
	private static void questMarkTest() {
		final class Case {
			final net.runelite.client.plugins.questlist.QuestMarkMode mode;
			final String sheet;
			final String last;
			final boolean want;

			Case(net.runelite.client.plugins.questlist.QuestMarkMode mode, String sheet, String last, boolean want) {
				this.mode = mode;
				this.sheet = sheet;
				this.last = last;
				this.want = want;
			}
		}
		final net.runelite.client.plugins.questlist.QuestMarkMode onOpen =
			net.runelite.client.plugins.questlist.QuestMarkMode.ON_OPEN;
		final net.runelite.client.plugins.questlist.QuestMarkMode every =
			net.runelite.client.plugins.questlist.QuestMarkMode.EVERY_OPEN;
		final net.runelite.client.plugins.questlist.QuestMarkMode manual =
			net.runelite.client.plugins.questlist.QuestMarkMode.MANUAL;
		final Case[] cases = {
			new Case(onOpen, null, null, false),
			new Case(onOpen, "", null, false),
			new Case(onOpen, "Cook's Assistant", null, true),
			new Case(onOpen, "Cook's Assistant", "Cook's Assistant", false),
			new Case(onOpen, "Cook's Assistant", "Demon Slayer", true),
			new Case(every, "Cook's Assistant", "Cook's Assistant", true),
			new Case(every, "Cook's Assistant", null, true),
			new Case(every, null, null, false),
			new Case(manual, "Cook's Assistant", null, false),
			new Case(manual, "Cook's Assistant", "Cook's Assistant", false),
			new Case(null, "Cook's Assistant", null, false),
		};
		for (Case c : cases) {
			final boolean got = net.runelite.client.plugins.questlist.QuestListPanel.shouldAutoMark(c.mode, c.sheet, c.last);
			if (got != c.want) {
				throw new IllegalStateException("quest-mark-test: " + c.mode + " sheet=" + c.sheet
					+ " last=" + c.last + " was " + got + ", wanted " + c.want);
			}
		}
		// The option itself: an enum in the quest list's config group, kept in file.
		final java.io.File file;
		try {
			file = java.io.File.createTempFile("9lite-mark-test", ".json");
			file.deleteOnExit();
			final net.runelite.client.config.ConfigManager store = new net.runelite.client.config.ConfigManager(file);
			final net.runelite.client.plugins.questlist.QuestListConfig defaults =
				store.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class);
			if (defaults.markMode() != onOpen) {
				throw new IllegalStateException("quest-mark-test: default mode is " + defaults.markMode());
			}
			store.setConfiguration(net.runelite.client.plugins.questlist.QuestListConfig.GROUP, "markMode", "MANUAL");
			final net.runelite.client.plugins.questlist.QuestListConfig saved =
				new net.runelite.client.config.ConfigManager(file)
					.getConfig(net.runelite.client.plugins.questlist.QuestListConfig.class);
			if (saved.markMode() != manual) {
				throw new IllegalStateException("quest-mark-test: saved mode reads " + saved.markMode());
			}
			// The discoverability hint: shown before any sheet, shown while an unmarked
			// sheet with a place is open, hidden otherwise.
			final String[][] hints = {
				{null, "true", "Open a quest's journal sheet and its steps appear here."},
				{"", "true", "Open a quest's journal sheet and its steps appear here."},
				{"Cook's Assistant", "true", "Click a row, or this block, to mark that quest on the ground and the minimap."},
				{"Cook's Assistant", "false", ""},
			};
			for (String[] h : hints) {
				final String got = net.runelite.client.plugins.questlist.QuestListPanel.clickHint(
					h[0], Boolean.parseBoolean(h[1]));
				if (!h[2].equals(got)) {
					throw new IllegalStateException("quest-mark-test: hint for " + h[0] + "/" + h[1]
						+ " reads \"" + got + "\"");
				}
			}
			System.out.println("quest-mark-test cases=" + cases.length + " hints=" + hints.length
				+ " saved=" + saved.markMode());
		} catch (java.io.IOException e) {
			throw new IllegalStateException("quest-mark-test: no temp file for the config", e);
		}
	}

	private static void questSheetTest() {
		final String blue = "<col=0000FF>";
		final String title = net.runelite.client.plugins.questlist.QuestSheet.strip("<col=8A0808>Cook's Assistant</col>");
		if (!"Cook's Assistant".equals(title)) {
			throw new IllegalStateException("quest-sheet-test: title reads " + title);
		}
		if (!net.runelite.client.plugins.questlist.QuestSheet.struck("<str>" + blue + "I have given the cook a bucket of milk.</str>")) {
			throw new IllegalStateException("quest-sheet-test: a crossed line was not seen as done");
		}
		if (net.runelite.client.plugins.questlist.QuestSheet.struck(blue + "I need to find a bucket of milk.")) {
			throw new IllegalStateException("quest-sheet-test: a live line was seen as done");
		}
		final String line = net.runelite.client.plugins.questlist.QuestSheet.strip(blue + "I need to find a <col=FF0000>bucket of milk</col>.<br>");
		if (!"I need to find a bucket of milk.".equals(line)) {
			throw new IllegalStateException("quest-sheet-test: strip reads " + line);
		}
		if (net.runelite.client.plugins.questlist.QuestSheet.isProse("qj7") || !net.runelite.client.plugins.questlist.QuestSheet.isProse(line) || net.runelite.client.plugins.questlist.QuestSheet.isProse("   ")) {
			throw new IllegalStateException("quest-sheet-test: the placeholder filter is wrong");
		}
		// Step 895: achievement diaries write a bare "*" spacer after each task; it
		// is hidden and not counted as a step.
		if (net.runelite.client.plugins.questlist.QuestSheet.isProse("*") || net.runelite.client.plugins.questlist.QuestSheet.isProse(" * ")) {
			throw new IllegalStateException("quest-sheet-test: a diary spacer is prose");
		}
		final java.util.List<String> diary = java.util.Arrays.asList(
			"<str><str>Do a task that is done.", "*",
			"<col=08088A>Do a task that is not done.", "*");
		final int[] diaryCounts = net.runelite.client.plugins.questlist.QuestSheet.counts(diary);
		if (diaryCounts[0] != 1 || diaryCounts[1] != 2) {
			throw new IllegalStateException("quest-sheet-test: diary counts read " + diaryCounts[0] + " of " + diaryCounts[1]);
		}
		final java.util.List<String> diaryLines = net.runelite.client.plugins.questlist.QuestSheet.pieces(
			"<str><str>Done task<br><br>*<br><br>Open task");
		if (diaryLines.size() != 2 || !net.runelite.client.plugins.questlist.QuestSheet.struck(diaryLines.get(0))) {
			throw new IllegalStateException("quest-sheet-test: diary pieces read " + diaryLines);
		}
		final java.util.List<String> lines = java.util.Arrays.asList(
			"It's the Duke of Lumbridge's birthday.", "I need to find a bucket of milk.");
		net.runelite.client.plugins.questlist.QuestSheet.remember("Cook's Assistant", lines);
		if (!lines.equals(net.runelite.client.plugins.questlist.QuestSheet.cached("Cook's Assistant"))) {
			throw new IllegalStateException("quest-sheet-test: the cache lost the sheet's lines");
		}
		// A sheet with two crossed-out steps and three left: the panel's count.
		final java.util.List<String> sheet = java.util.Arrays.asList(
			blue + "It's the Duke of Lumbridge's birthday.",
			"<str>" + blue + "I have given the cook a bucket of milk.</str>",
			"qj3",
			blue + "I need to find a bucket of milk.",
			"<str>" + blue + "I have given him an egg.</str>",
			"",
			blue + "I need to find an egg.");
		final int[] counts = net.runelite.client.plugins.questlist.QuestSheet.counts(sheet);
		if (counts[0] != 2 || counts[1] != 5) {
			throw new IllegalStateException("quest-sheet-test: counts read " + counts[0] + " of " + counts[1]);
		}
		net.runelite.client.plugins.questlist.QuestSheet.remember("Cook's Assistant", lines, counts[0], counts[1]);
		if (net.runelite.client.plugins.questlist.QuestSheet.doneCount("Cook's Assistant") != 2
			|| net.runelite.client.plugins.questlist.QuestSheet.stepCount("Cook's Assistant") != 5) {
			throw new IllegalStateException("quest-sheet-test: the remembered count is "
				+ net.runelite.client.plugins.questlist.QuestSheet.doneCount("Cook's Assistant") + " of "
				+ net.runelite.client.plugins.questlist.QuestSheet.stepCount("Cook's Assistant"));
		}
		final java.util.List<String> crossed = java.util.Arrays.asList(
			"I have given the cook a bucket of milk.", "I have given him an egg.");
		net.runelite.client.plugins.questlist.QuestSheet.remember("Cook's Assistant", lines, crossed, 2, 5);
		if (!crossed.equals(net.runelite.client.plugins.questlist.QuestSheet.doneLines("Cook's Assistant"))) {
			throw new IllegalStateException("quest-sheet-test: the crossed-out lines are "
				+ net.runelite.client.plugins.questlist.QuestSheet.doneLines("Cook's Assistant"));
		}
		final String struck = net.runelite.client.plugins.questlist.QuestListPanel.wrapStruck("I have given him an egg.", 30);
		if (!struck.equals("<html><s>I have given him an egg.</s></html>")) {
			throw new IllegalStateException("quest-sheet-test: the struck wrap reads " + struck);
		}
		final String progress = net.runelite.client.plugins.questlist.QuestListPanel.progressText("Cook's Assistant");
		if (!"2 of 5 lines crossed out".equals(progress)) {
			throw new IllegalStateException("quest-sheet-test: the progress line reads " + progress);
		}
		System.out.println("quest-sheet-test counts=" + counts[0] + "/" + counts[1] + " line=\"" + progress
			+ "\" crossed=" + net.runelite.client.plugins.questlist.QuestSheet.doneLines("Cook's Assistant").size());
		if (!net.runelite.client.plugins.questlist.QuestSheet.cached("Demon Slayer").isEmpty()) {
			throw new IllegalStateException("quest-sheet-test: an unread quest has lines");
		}
		if (!"Cook's Assistant".equals(net.runelite.client.plugins.questlist.QuestSheet.lastTitle())
			|| !lines.equals(net.runelite.client.plugins.questlist.QuestSheet.lastLines())) {
			throw new IllegalStateException("quest-sheet-test: the last sheet was not kept");
		}
		System.out.println("quest-sheet-test title=\"" + title + "\" line=\"" + line
			+ "\" cached=" + net.runelite.client.plugins.questlist.QuestSheet.cachedCount());
	}

	/**
	 * The quest places' pure half: the table's own data, the compass words, the
	 * distance and floor wording, and the mark toggle.
	 */
	private static void questPlaceTest() {
		final net.runelite.client.plugins.questlist.QuestPlaces.Place place =
			net.runelite.client.plugins.questlist.QuestPlaces.of("Black Knights' Fortress");
		if (place == null || place.x != 2962 || place.y != 3337 || place.plane != 2) {
			throw new IllegalStateException("quest-place-test: Sir Amik Varze's spawn is wrong");
		}
		if (net.runelite.client.plugins.questlist.QuestPlaces.of("No Such Quest") != null) {
			throw new IllegalStateException("quest-place-test: an unknown quest has a place");
		}
		final String[][] bearings = {
			{"north", "0", "10"}, {"north-east", "10", "10"}, {"east", "10", "0"},
			{"south-east", "10", "-10"}, {"south", "0", "-10"}, {"south-west", "-10", "-10"},
			{"west", "-10", "0"}, {"north-west", "-10", "10"}};
		for (String[] row : bearings) {
			final String got = net.runelite.client.plugins.questlist.QuestPlaces.bearing(
				Integer.parseInt(row[1]), Integer.parseInt(row[2]));
			if (!row[0].equals(got)) {
				throw new IllegalStateException("quest-place-test: " + row[1] + "," + row[2]
					+ " reads " + got + " not " + row[0]);
			}
		}
		if (!"here".equals(net.runelite.client.plugins.questlist.QuestPlaces.whereText(place, 2962, 3337, 2))) {
			throw new IllegalStateException("quest-place-test: standing on the tile is not 'here'");
		}
		if (!"10 tiles east".equals(net.runelite.client.plugins.questlist.QuestPlaces.whereText(place, 2952, 3337, 2))) {
			throw new IllegalStateException("quest-place-test: the distance wording is wrong");
		}
		final String floors = net.runelite.client.plugins.questlist.QuestPlaces.whereText(place, 2962, 3337, 0);
		if (!floors.contains("2 floors above")) {
			throw new IllegalStateException("quest-place-test: the floor wording is wrong: " + floors);
		}
		net.runelite.client.plugins.questlist.QuestPlaces.select("Black Knights' Fortress");
		if (!net.runelite.client.plugins.questlist.QuestPlaces.isSelected("Black Knights' Fortress")
			|| net.runelite.client.plugins.questlist.QuestPlaces.selected() == null) {
			throw new IllegalStateException("quest-place-test: the mark was not set");
		}
		net.runelite.client.plugins.questlist.QuestPlaces.select("Black Knights' Fortress");
		if (net.runelite.client.plugins.questlist.QuestPlaces.selected() != null) {
			throw new IllegalStateException("quest-place-test: clicking the mark again did not clear it");
		}
		// Step 920: a place that names an npc follows that npc in the loaded scene, so
		// the arrow, the tile box and the minimap dot move with him, and falls back to
		// its own tile when he is not in the scene.
		final net.runelite.client.plugins.questlist.QuestGuides.Guide ghostGuide =
			net.runelite.client.plugins.questlist.QuestGuides.of("The Restless Ghost");
		final net.runelite.client.plugins.questlist.QuestPlaces.Place step0 =
			net.runelite.client.plugins.questlist.QuestListPanel.stepPlace(ghostGuide, 0);
		if (step0 == null || !"Father Aereck".equals(step0.npc)) {
			throw new IllegalStateException("quest-place-test: step 1 does not name its npc: "
				+ (step0 == null ? "none" : step0.npc));
		}
		final int oldOriginX = rt4.Camera.originX;
		final int oldOriginY = rt4.Camera.originY;
		final int oldPlane = rt4.Player.plane;
		int npcSlot = -1;
		for (int i = 0; i < rt4.NpcList.npcs.length; i++) {
			if (rt4.NpcList.npcs[i] == null) {
				npcSlot = i;
				break;
			}
		}
		if (npcSlot < 0) {
			throw new IllegalStateException("quest-place-test: no free npc slot");
		}
		try {
			rt4.Camera.originX = 0;
			rt4.Camera.originY = 0;
			rt4.Player.plane = 0;
			final rt4.Npc aereck = new rt4.Npc();
			aereck.type = new rt4.NpcType();
			aereck.type.name = rt4.JagString.of("Father Aereck");
			aereck.xFine = (3248 << 7) + 64;
			aereck.yFine = (3208 << 7) + 64;
			rt4.NpcList.npcs[npcSlot] = aereck;
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(step0);
			net.runelite.client.plugins.questlist.QuestPlaces.Place moved =
				net.runelite.client.plugins.questlist.QuestPlaces.selected();
			if (moved == null || moved.x != 3248 || moved.y != 3208 || moved.plane != 0
				|| !"Father Aereck".equals(moved.npc)) {
				throw new IllegalStateException("quest-place-test: the mark did not follow the npc: "
					+ (moved == null ? "none" : moved.x + "," + moved.y + "," + moved.plane));
			}
			aereck.xFine = (3251 << 7) + 64;
			aereck.yFine = (3201 << 7) + 64;
			moved = net.runelite.client.plugins.questlist.QuestPlaces.selected();
			if (moved == null || moved.x != 3251 || moved.y != 3201) {
				throw new IllegalStateException("quest-place-test: the mark did not move with the npc: "
					+ (moved == null ? "none" : moved.x + "," + moved.y));
			}
			final rt4.Npc cook = new rt4.Npc();
			cook.type = new rt4.NpcType();
			cook.type.name = rt4.JagString.of("Cook");
			cook.xFine = (3205 << 7) + 64;
			cook.yFine = (3208 << 7) + 64;
			rt4.NpcList.npcs[npcSlot] = cook;
			net.runelite.client.plugins.questlist.QuestPlaces.select("Cook's Assistant");
			moved = net.runelite.client.plugins.questlist.QuestPlaces.selected();
			if (moved == null || moved.x != 3205 || moved.y != 3208
				|| !"Cook's Assistant".equals(moved.quest)) {
				throw new IllegalStateException("quest-place-test: the start mark did not follow the npc: "
					+ (moved == null ? "none" : moved.x + "," + moved.y + "," + moved.quest));
			}
			rt4.NpcList.npcs[npcSlot] = null;
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(step0);
			moved = net.runelite.client.plugins.questlist.QuestPlaces.selected();
			if (moved == null || moved.x != step0.x || moved.y != step0.y) {
				throw new IllegalStateException("quest-place-test: without the npc the mark left its tile: "
					+ (moved == null ? "none" : moved.x + "," + moved.y));
			}
			System.out.println("quest-place-test npc follow=true moved=3251,3201 start=cook fallback="
				+ step0.x + "," + step0.y);
		} finally {
			rt4.NpcList.npcs[npcSlot] = null;
			rt4.Camera.originX = oldOriginX;
			rt4.Camera.originY = oldOriginY;
			rt4.Player.plane = oldPlane;
			net.runelite.client.plugins.questlist.QuestPlaces.setSelected(null);
		}
		System.out.println("quest-place-test places="
			+ net.runelite.client.plugins.questlist.QuestPlaces.count()
			+ " knights=" + place.x + "," + place.y + "," + place.plane + " floors=\"" + floors + "\"");
	}

	/** Adds one game message and fails unless the chat box holds {@code expected} lines. */
	private static void debugChat(String line, int expected, String what) {
		rt4.Chat.add(rt4.JagString.EMPTY, 0, rt4.JagString.parse(line.replace("-", ")2")));
		if (rt4.Chat.size != expected) {
			throw new IllegalStateException("server-debug-chat-test: after " + what
				+ " the chat box holds " + rt4.Chat.size + " lines, expected " + expected);
		}
	}

	/** Builds a mini menu from option text, the last one on the top row. */
	private static void swapperMenu(String... options) {
		swapperMenu(0, options);
	}

	/** Builds an NPC mini menu with the target name on every row. */
	private static void swapperNpcMenu(String target, String[] options, short[] actions) {
		rt4.MiniMenu.size = options.length;
		for (int i = 0; i < options.length; i++) {
			rt4.MiniMenu.ops[i] = swapperOp(options[i]);
			rt4.MiniMenu.opBases[i] = swapperOp(target);
			rt4.MiniMenu.actions[i] = actions[i];
			rt4.MiniMenu.cursors[i] = -1;
			rt4.MiniMenu.keys[i] = 0L;
			rt4.MiniMenu.intArgs1[i] = 0;
			rt4.MiniMenu.intArgs2[i] = 0;
		}
	}

	/** Builds a mini menu whose rows all use {@code action} (1003 = inventory option). */
	private static void swapperMenu(int action, String... options) {
		rt4.MiniMenu.size = options.length;
		for (int i = 0; i < options.length; i++) {
			rt4.MiniMenu.ops[i] = swapperOp(options[i]);
			rt4.MiniMenu.opBases[i] = rt4.JagString.EMPTY;
			rt4.MiniMenu.actions[i] = (short) action;
			rt4.MiniMenu.cursors[i] = -1;
			rt4.MiniMenu.keys[i] = 0L;
			rt4.MiniMenu.intArgs1[i] = 0;
			rt4.MiniMenu.intArgs2[i] = 0;
		}
	}

	/**
	 * The option text as the client stores it: JagString.parse() reads bytes 40-45
	 * as escapes, so a hyphen is the pair {@code )2} - the same pair
	 * {@code JagString.HYPHEN} uses - and a plain '-' would eat the next letter.
	 */
	private static rt4.JagString swapperOp(String text) {
		return rt4.JagString.parse(text.replace("-", ")2"));
	}

	/**
	 * 9Lite: where the item tooltip goes for a given pointer. It follows the
	 * pointer in both directions - the box used to be pinned to the left of the
	 * backpack and only moved with the pointer vertically - and it stays on the
	 * canvas at the edges, flipping to the other side of the pointer first.
	 */
	private static void itemStatsTest() {
		itemStatsOrigin("middle", 500, 400, 1280, 800, 512, 412);
		itemStatsOrigin("backpack", 900, 400, 1280, 800, 912, 412);
		itemStatsOrigin("right edge", 1250, 400, 1280, 800, 1138, 412);
		itemStatsOrigin("bottom edge", 500, 780, 1280, 800, 512, 708);
		itemStatsOrigin("corner", 1279, 799, 1280, 800, 1167, 727);
		itemStatsEquipment();
		itemStatsConsumables();
	}

	/**
	 * 9Lite: the food and potion lines. Their numbers are 2009scape's own and grow
	 * with the level, so they are worked out for a fixed set of levels here: the
	 * real panel reads the player's base levels. Ids: 315 shrimps, 2428 attack
	 * potion, 2434 prayer potion, 3008 energy potion, 3024 super restore, 2450
	 * Zamorak brew and 1203 iron dagger (not a consumable).
	 */
	private static void itemStatsConsumables() {
		final int[] levels = new int[24];
		for (int i = 0; i < levels.length; i++) {
			levels[i] = 1;
		}
		levels[0] = 40;
		levels[1] = 40;
		levels[2] = 40;
		levels[5] = 50;
		levels[23] = 60;
		final String shrimp = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects.rows(315, levels));
		expect("Heals 3".equals(shrimp), "itemstats-test consumables: shrimps read \"" + shrimp + "\"");
		final String attack = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects.rows(2428, levels));
		expect("Attack +7".equals(attack), "itemstats-test consumables: attack potion read \"" + attack + "\"");
		final String prayer = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects.rows(2434, levels));
		expect("Prayer +19".equals(prayer), "itemstats-test consumables: prayer potion read \"" + prayer + "\"");
		final String energy = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects.rows(3008, levels));
		expect("Run energy +10".equals(energy), "itemstats-test consumables: energy potion read \"" + energy + "\"");
		final String restore = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects
			.rows(3024, levels));
		expect(restore.contains("Restores 8 + 25% of level (every skill)"),
			"itemstats-test consumables: super restore read \"" + restore + "\"");
		final String zammy = itemStatsRows(net.runelite.client.plugins.itemstats.ConsumableEffects
			.rows(2450, levels));
		// The server works each boost out as (int)(base + bonus * static level) at level 40:
		// attack 2 + 20%, strength 2 + 12% (6.8 cut to 6), defence -2 - 10%, prayer 0 + 10%
		// of level 50 rounded up.
		expect(zammy.contains("Damage 10") && zammy.contains("Attack +10")
			&& zammy.contains("Strength +6") && zammy.contains("Defence -6")
			&& zammy.contains("Prayer +5"),
			"itemstats-test consumables: Zamorak brew read \"" + zammy + "\"");
		expect(net.runelite.client.plugins.itemstats.ConsumableEffects
			.rows(1203, levels).isEmpty(),
			"itemstats-test consumables: a dagger was given a food line");
		System.out.println("itemstats-test consumables rows=6 shrimps=" + shrimp + " attack=" + attack
			+ " prayer=" + prayer + " zammy=" + zammy);
	}

	/**
	 * 9Lite: the equipment comparison inside the Item Stats panel. The table is
	 * the one tools/gen_equipment.py bakes in, so these are real items: 35
	 * Excalibur, 1203 Iron dagger, 1307 Bronze 2h sword and 1171 Wooden shield.
	 */
	private static void itemStatsEquipment() {
		final net.runelite.client.plugins.itemstats.EquipmentStats.Stats excalibur =
			net.runelite.client.plugins.itemstats.EquipmentStats.get(35);
		final net.runelite.client.plugins.itemstats.EquipmentStats.Stats dagger =
			net.runelite.client.plugins.itemstats.EquipmentStats.get(1203);
		final net.runelite.client.plugins.itemstats.EquipmentStats.Stats bronze2h =
			net.runelite.client.plugins.itemstats.EquipmentStats.get(1307);
		final net.runelite.client.plugins.itemstats.EquipmentStats.Stats shield =
			net.runelite.client.plugins.itemstats.EquipmentStats.get(1171);
		expect(excalibur != null && dagger != null && bronze2h != null && shield != null,
			"itemstats-test equipment: table entries missing");
		expect(excalibur.slot == 3 && !excalibur.twoHanded && excalibur.speed == 5,
			"itemstats-test equipment: Excalibur read wrong (slot " + excalibur.slot + ")");

		final String worn = itemStatsRows(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(excalibur, dagger, null, true, false));
		expect(worn.contains("Stab: +15") && worn.contains("Slash: +26")
			&& worn.contains("Melee strength: +21") && worn.contains("Speed: +1")
			&& worn.contains("Weight: +1.8") && worn.contains("Attack Bonus")
			&& worn.contains("Defence Bonus") && !worn.contains("Prayer:"),
			"itemstats-test equipment: dagger comparison wrong: " + worn);

		final String unarmed = itemStatsRows(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(excalibur, net.runelite.client.plugins.itemstats.EquipmentStats.UNARMED, null, true, false));
		expect(unarmed.contains("Stab: +20") && unarmed.contains("Speed: +1")
			&& unarmed.contains("Weight: +2.2"),
			"itemstats-test equipment: unarmed comparison wrong: " + unarmed);

		final String twoHanded = itemStatsRows(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(bronze2h, net.runelite.client.plugins.itemstats.EquipmentStats.UNARMED, shield, true, false));
		expect(twoHanded.contains("Stab: -4") && twoHanded.contains("Range: -5")
			&& twoHanded.contains("Defence Bonus"),
			"itemstats-test equipment: 2h shield removal wrong: " + twoHanded);

		final String overTwoHanded = itemStatsRows(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(shield, null, bronze2h, true, false));
		expect(overTwoHanded.contains("Weight: -3.6") && overTwoHanded.contains("Stab: +4"),
			"itemstats-test equipment: shield over 2h wrong: " + overTwoHanded);

		expect(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(net.runelite.client.plugins.itemstats.EquipmentStats.get(2), null, null, true, false).isEmpty(),
			"itemstats-test equipment: a non-equippable item produced rows");
		// Step 903: the server config gives tools and junk an equipment slot, but the
		// cache has no Wield/Wear/Equip option for them; they must not be in the table.
		expect(net.runelite.client.plugins.itemstats.EquipmentStats.get(8794) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(9625) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(7004) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(1917) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(1963) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(5329) == null
				&& net.runelite.client.plugins.itemstats.EquipmentStats.get(1351) != null,
			"itemstats-test equipment: a non-equippable item such as a saw has equipment stats");

		final String base = itemStatsRows(net.runelite.client.plugins.itemstats.EquipmentStats
			.compare(excalibur, dagger, null, false, true));
		expect(base.contains("Stab: 20 (+15)"),
			"itemstats-test equipment: base stats line wrong: " + base);

		System.out.println("itemstats-test equipment rows=6 worn=" + worn.length()
			+ " unarmed=" + unarmed.length() + " twoHanded=" + twoHanded.length());
	}

	private static String itemStatsRows(
		java.util.List<net.runelite.client.plugins.itemstats.EquipmentStats.Row> rows) {
		final StringBuilder text = new StringBuilder();
		for (net.runelite.client.plugins.itemstats.EquipmentStats.Row row : rows) {
			if (text.length() > 0) {
				text.append(" | ");
			}
			text.append(row.text);
		}
		return text.toString();
	}

	private static void itemStatsOrigin(String label, int mouseX, int mouseY, int canvasWidth,
		int canvasHeight, int expectedX, int expectedY) {
		final int[] origin = net.runelite.client.plugins.itemstats.ItemStatsPlugin.origin(mouseX, mouseY,
			100, 60, canvasWidth, canvasHeight);
		System.out.println("itemstats-test " + label + " mouse=" + mouseX + "," + mouseY
			+ " box=" + origin[0] + "," + origin[1]);
		if (origin[0] != expectedX || origin[1] != expectedY) {
			throw new IllegalStateException("itemstats-test " + label + ": expected "
				+ expectedX + "," + expectedY + ", got " + origin[0] + "," + origin[1]);
		}
	}

	/**
	 * 9Lite: the shift-click drop row. A food's menu lists Eat on top, then Use,
	 * then Drop; the rule used to run the second row, so a shift click on food
	 * "used" the item instead of dropping it. The click, its tooltip and its
	 * cursor all have to find the Drop row, and a menu without one keeps the old
	 * second row.
	 */
	private static void shiftDropTest() {
		final boolean shiftWasDown = rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT];
		final boolean wasEnabled = rt4.Cheat.shiftClick;
		rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = true;
		rt4.Cheat.shiftClick = true;
		try {
			// The client's own build order: the last row is the top one and Cancel is
			// the bottom row (ops[0]). This menu is a cooked chicken.
			swapperMenu("Cancel", "Examine", "Drop", "Use", "Eat");
			rt4.MiniMenu.actions[1] = 1006;
			rt4.MiniMenu.actions[2] = 58;
			rt4.MiniMenu.cursors[2] = 7;
			final int foodRow = rt4.MiniMenu.leftClickIndex();
			final String foodOption = rt4.MiniMenu.ops[foodRow].toString();
			final int foodCursor = rt4.LoginManager.getActiveCursorId();
			final String foodTip = rt4.MiniMenu.getTooltipText().toString();

			// An item whose only options are Use and Drop (bones, logs): the Drop row
			// is still the one a shift click takes.
			swapperMenu("Cancel", "Examine", "Drop", "Use");
			rt4.MiniMenu.actions[1] = 1006;
			rt4.MiniMenu.actions[2] = 58;
			final int plainRow = rt4.MiniMenu.leftClickIndex();
			final String plainOption = rt4.MiniMenu.ops[plainRow].toString();

			// Shift released on the same menu: the top row runs as usual.
			rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = false;
			final int plainClick = rt4.MiniMenu.leftClickIndex();
			final String plainClickOption = rt4.MiniMenu.ops[plainClick].toString();

			// A bank menu has no Drop at all, so the old second row still stands.
			rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = true;
			swapperMenu(1003, "Cancel", "Examine", "Withdraw-5", "Withdraw-1");
			rt4.MiniMenu.actions[1] = 1006;
			final int bankRow = rt4.MiniMenu.leftClickIndex();
			final String bankOption = rt4.MiniMenu.ops[bankRow].toString();
			System.out.println("shiftdrop-test food row=" + foodRow + " option=" + foodOption
				+ " cursor=" + foodCursor + " tooltip=" + foodTip);
			System.out.println("shiftdrop-test plain row=" + plainRow + " option=" + plainOption
				+ " bank row=" + bankRow + " option=" + bankOption
				+ " noShift row=" + plainClick + " option=" + plainClickOption);
			if (!"Drop".equals(foodOption) || foodCursor != 7 || !foodTip.startsWith("Drop")) {
				throw new IllegalStateException("shiftdrop-test: a shift click on food runs " + foodOption
					+ " with cursor " + foodCursor + " and tooltip " + foodTip);
			}
			if (!"Drop".equals(plainOption)) {
				throw new IllegalStateException("shiftdrop-test: a shift click on a Use/Drop item runs " + plainOption);
			}
			if (!"Withdraw-5".equals(bankOption)) {
				throw new IllegalStateException("shiftdrop-test: a bank menu's shift row is " + bankOption);
			}
			if (!"Use".equals(plainClickOption)) {
				throw new IllegalStateException("shiftdrop-test: a plain click on a Use/Drop item runs " + plainClickOption);
			}
		} finally {
			rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT] = shiftWasDown;
			rt4.Cheat.shiftClick = wasEnabled;
		}
	}

	/** Prints the top row (the entry a left click runs) and fails on a surprise. */
	private static void swapperCheck(String label, String expected) {
		final String leftClick = rt4.MiniMenu.ops[rt4.MiniMenu.size - 1].toString();
		System.out.println("swapper-test " + label + " leftClick=" + leftClick);
		if (!expected.equals(leftClick)) {
			throw new IllegalStateException("swapper-test " + label
				+ ": expected " + expected + " on top, got " + leftClick);
		}
	}

	/**
	 * Prints every sidebar icon's size and colour count, so a copied RuneLite PNG
	 * can be told apart from the drawn fallback (a handful of flat colours), and
	 * checks that a missing resource falls back instead of failing.
	 */
	private static void iconsTest() {
		String[][] plugins = {
			{"camera", ""}, {"graphics", ""}, {"grounditems", ""},
			{"tileindicators", ""}, {"playerindicators", ""}, {"keyremapping", ""},
			{"fishing", ""}, {"woodcutting", ""}, {"mining", ""}, {"smelting", ""},
			{"interacthighlight", ""}, {"groundmarkers", ""}, {"xpdrop", ""},
			{"questlist", ""}, {"drops", ""}, {"shop", ""}, {"screenshot", ""},
			{"commands", ""}, {"slayer", ""}, {"bossing", ""}, {"minigames", ""}, {"barrows", ""},
			{"fightcaves", ""}, {"godwars", ""}, {"hunter", ""},
			{"bigbeefdick", ""}, {"kalphitequeen", ""}, {"pestcontrol", ""},
			{"magetraining", ""}, {"warriorsguild", ""}, {"kbdmithril", ""},
			{"attackIndicator", ""}, {"fpscontrol", ""}, {"inventorygrid", ""},
			{"mousehighlight", ""}, {"timestamp", ""}, {"examine", ""}, {"inventoryViewer", ""},
			{"chathistory", ""}, {"reportButton", ""}, {"cooking", ""}, {"ammo", ""}, {"implings", ""},
			{"randomevents", ""}, {"itemprices", ""}, {"virtuallevels", ""},
			{"loottracker", "/net/runelite/client/plugins/loottracker/panel_icon.png"},
			{"notes", "/net/runelite/client/plugins/notes/notes_icon.png"},
			{"farming", "/net/runelite/client/plugins/farming/watch.png"},
			{"xptracker", "/skill_icons/overall.png"},
		};
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (String[] plugin : plugins) {
			java.awt.image.BufferedImage image = net.runelite.client.ui.LiteIcons.forPlugin(plugin[0], plugin[1]);
			if (image == net.runelite.client.ui.LiteIcons.PLUGIN) {
				throw new IllegalStateException("icons-test: " + plugin[0] + " uses the default plug icon");
			}
			int hash = 1;
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					hash = 31 * hash + image.getRGB(x, y);
				}
			}
			if (!seen.add(hash)) {
				throw new IllegalStateException("icons-test: " + plugin[0] + " shares its icon with another plugin");
			}
			printIcon("plugin " + plugin[0], image);
		}
		printIcon("configuration", net.runelite.client.ui.LiteIcons.CONFIG);
		printIcon("xptracker (vendor PNG)",
			net.runelite.client.ui.LiteIcons.forPlugin("xptracker", "/skill_icons/overall.png"));
		printIcon("xptracker (missing path)",
			net.runelite.client.ui.LiteIcons.forPlugin("xptracker", "/icons/does-not-exist.png"));
	}

	/**
	 * Checks the F11 fullscreen toggle on a real window under the virtual display:
	 * the frame covers the screen, then the saved bounds come back with the title
	 * bar on. This proves the window work only - the virtual display never
	 * delivers F11 to the toolkit (step 131), so pressing the key is the owner's
	 * check, through the same hotkey path the sidebar already uses.
	 */
	private static void fullscreenTest() throws Exception {
		final java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
			.getDefaultScreenDevice().getDefaultConfiguration().getBounds();
		final javax.swing.JFrame frame = new net.runelite.client.ui.ContainableFrame();
		javax.swing.SwingUtilities.invokeAndWait(() -> {
			frame.setTitle("fullscreen-test");
			frame.setSize(800, 600);
			frame.setLocation(10, 10);
			frame.setVisible(true);
		});
		Thread.sleep(500);
		final java.awt.Rectangle before = frame.getBounds();
		final boolean on = net.runelite.client.ui.Fullscreen.toggle(frame);
		Thread.sleep(500);
		final boolean deviceOn = net.runelite.client.ui.Fullscreen.isFullscreen(frame);
		final boolean activeOn = net.runelite.client.ui.Fullscreen.isActive(frame);
		final java.awt.Rectangle full = frame.getBounds();
		final boolean off = net.runelite.client.ui.Fullscreen.toggle(frame);
		Thread.sleep(500);
		final boolean deviceOff = net.runelite.client.ui.Fullscreen.isFullscreen(frame);
		final boolean activeOff = net.runelite.client.ui.Fullscreen.isActive(frame);
		final java.awt.Rectangle after = frame.getBounds();
		javax.swing.SwingUtilities.invokeAndWait(frame::dispose);

		// A window manager can report the frame with its decoration insets added
		// even while it fills the screen (measured with openbox: 1282x827 on a
		// 1280x800 screen), so the size is checked with a small tolerance and the
		// display's own full-screen window is checked as well.
		final boolean fills = Math.abs(full.width - screen.width) <= 32
			&& Math.abs(full.height - screen.height) <= 32;
		final boolean restored = after.width == before.width && after.height == before.height;
		System.out.println("fullscreen-test on=" + on + " " + full.width + "x" + full.height
			+ " device=" + deviceOn + " active=" + activeOn + ", off=" + off + " "
			+ after.width + "x" + after.height + " device=" + deviceOff + " active=" + activeOff
			+ " screen=" + screen.width + "x" + screen.height);
		if (!on || !deviceOn || !activeOn || !fills) {
			throw new IllegalStateException("fullscreen-test: the window did not fill the screen ("
				+ full.width + "x" + full.height + " wanted " + screen.width + "x" + screen.height + ")");
		}
		if (off || deviceOff || activeOff || !restored) {
			throw new IllegalStateException("fullscreen-test: the window did not come back ("
				+ after.width + "x" + after.height + " wanted " + before.width + "x" + before.height + ")");
		}
		// The binding itself: the default key has to be plain F11, and it must not be
		// the sidebar's Ctrl+F11. A live press cannot check this under the virtual
		// display - every function key arrives with a Ctrl bit set there (measured
		// in step 393), so the whole combo reads as Ctrl+F11 - but the values the
		// listener is built from are checked here.
		final net.runelite.client.config.RuneLiteConfig defaults =
			new net.runelite.client.config.RuneLiteConfig()
			{
			};
		final String fullscreenKey = defaults.fullscreenKey().toString();
		final String sidebarKey = defaults.sidebarToggleKey().toString();
		System.out.println("fullscreen-test: key " + fullscreenKey + ", sidebar key " + sidebarKey);
		if (!"F11".equals(fullscreenKey) || fullscreenKey.equals(sidebarKey)) {
			throw new IllegalStateException("fullscreen-test: the fullscreen key is \"" + fullscreenKey
				+ "\" (sidebar \"" + sidebarKey + "\")");
		}
		System.out.println("fullscreen-test: ok");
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
	/**
	 * Builds the fatal-error popup offline and prints what it says, so the dead-server
	 * message can be checked without a server, a closed port or a window on someone's
	 * desktop. The dimensions are what the screenshot of the same popup is held against.
	 */
	private static void errorPopupTest() {
		final String headline = "Cannot reach the update server at 127.0.0.2 - is it running?";
		final javax.swing.JDialog dialog = net.runelite.client.ui.LiteErrorDialog.create(null, headline,
			"The client could not reach 127.0.0.2 (server_port 43594). Start that server, or edit "
				+ "ip_management and server_port in client/config.json to match one that is running.");
		System.out.println("error-popup-test headline=" + net.runelite.client.ui.LiteErrorDialog.lastHeadline()
			+ " width=" + dialog.getWidth() + " height=" + dialog.getHeight()
			+ " modal=" + dialog.isModal() + " resizable=" + dialog.isResizable());
		expect(headline.equals(net.runelite.client.ui.LiteErrorDialog.lastHeadline()),
			"the popup headline is not the one it was built with");
		expect(net.runelite.client.ui.LiteErrorDialog.lastDetail().contains("127.0.0.2"),
			"the popup detail does not name the host");
		expect(dialog.getWidth() > 200 && dialog.getHeight() > 80, "the popup packed to an unusable size");
		dialog.dispose();
		// Building the dialog starts the AWT event thread, which is not a daemon:
		// without this the check prints its result and then never exits.
		System.exit(0);
	}

	/**
	 * Offline check of the first-run server dialog (docs/QUESTIONS.md #12):
	 * the dialog builds and packs, Save refuses a bad host, a good host is
	 * written to ip_management and ip_address with the other keys kept, the
	 * 9lite-first-run flag is removed on Save and on Skip, and a missing
	 * config.json gets the address plus the default ports.
	 */
	private static void hostDialogTest() {
		try {
			final java.io.File dir = java.nio.file.Files.createTempDirectory("9lite-host-test").toFile();
			final java.io.File config = new java.io.File(dir, "config.json");
			try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(config),
				java.nio.charset.StandardCharsets.UTF_8)) {
				w.write("{\"ip_management\":\"play.2009scape.org\",\"ip_address\":\"play.2009scape.org\","
					+ "\"world\":1,\"server_port\":43594,\"wl_port\":43595,\"js5_port\":43595,\"msaaSamples\":4}");
			}
			final java.io.File flag = new java.io.File(dir, net.runelite.client.ui.LiteHostDialog.FLAG_FILE);
			expect(flag.createNewFile(), "could not make the first-run flag");
			expect(net.runelite.client.ui.LiteHostDialog.promptPending(dir), "flag present but promptPending is false");
			expect("play.2009scape.org".equals(net.runelite.client.ui.LiteHostDialog.readHost(config)),
				"readHost did not read ip_management");

			final javax.swing.JDialog dialog = net.runelite.client.ui.LiteHostDialog.create(null, dir, config);
			System.out.println("host-dialog-test title=" + dialog.getTitle() + " width=" + dialog.getWidth()
				+ " height=" + dialog.getHeight() + " modal=" + dialog.getModalityType()
				+ " resizable=" + dialog.isResizable());
			expect(dialog.getWidth() > 300 && dialog.getHeight() > 120, "the dialog packed to an unusable size");
			expect(!dialog.isResizable(), "the dialog is resizable");
			final javax.swing.JTextField field = findPart(dialog, javax.swing.JTextField.class);
			expect(field != null, "no host field in the dialog");
			expect("play.2009scape.org".equals(field.getText()), "the field is not prefilled with the current host");
			final javax.swing.JButton save = findButton(dialog, "Save");
			final javax.swing.JButton skip = findButton(dialog, "Skip");
			expect(save != null && skip != null, "Save or Skip button is missing");

			field.setText("  ");
			save.doClick();
			expect("play.2009scape.org".equals(net.runelite.client.ui.LiteHostDialog.readHost(config)),
				"a blank host changed config.json");
			expect(flag.isFile(), "a refused Save removed the first-run flag");
			field.setText("bad host!");
			save.doClick();
			expect("play.2009scape.org".equals(net.runelite.client.ui.LiteHostDialog.readHost(config)),
				"an invalid host changed config.json");

			field.setText("127.0.0.1");
			save.doClick();
			expect(config.isFile(), "config.json is missing after Save");
			final com.google.gson.JsonObject saved = new com.google.gson.JsonParser()
				.parse(new java.io.FileReader(config)).getAsJsonObject();
			expect("127.0.0.1".equals(saved.get("ip_management").getAsString())
					&& "127.0.0.1".equals(saved.get("ip_address").getAsString()),
				"Save did not write ip_management and ip_address");
			expect(saved.get("world").getAsInt() == 1 && saved.get("server_port").getAsInt() == 43594
					&& saved.get("wl_port").getAsInt() == 43595 && saved.get("msaaSamples").getAsInt() == 4,
				"Save changed another key");
			expect(!flag.isFile(), "Save did not remove the first-run flag");
			expect(!net.runelite.client.ui.LiteHostDialog.promptPending(dir), "promptPending is still true after Save");
			expect(!dialog.isDisplayable(), "the dialog is still open after Save");
			System.out.println("host-dialog-test saved host=" + saved.get("ip_management").getAsString()
				+ " world=" + saved.get("world").getAsInt() + " port=" + saved.get("server_port").getAsInt());

			expect(flag.createNewFile(), "could not make the first-run flag again");
			final javax.swing.JDialog second = net.runelite.client.ui.LiteHostDialog.create(null, dir, config);
			final javax.swing.JTextField secondField = findPart(second, javax.swing.JTextField.class);
			expect(secondField != null && "127.0.0.1".equals(secondField.getText()),
				"the field is not prefilled with the saved host");
			findButton(second, "Skip").doClick();
			expect("127.0.0.1".equals(net.runelite.client.ui.LiteHostDialog.readHost(config)),
				"Skip changed config.json");
			expect(!flag.isFile(), "Skip did not remove the first-run flag");
			expect(!second.isDisplayable(), "the dialog is still open after Skip");
			second.dispose();
			dialog.dispose();

			final java.io.File fresh = new java.io.File(dir, "new.json");
			expect(net.runelite.client.ui.LiteHostDialog.saveHost(fresh, "localhost"), "saveHost refused localhost");
			final com.google.gson.JsonObject made = new com.google.gson.JsonParser()
				.parse(new java.io.FileReader(fresh)).getAsJsonObject();
			expect("localhost".equals(made.get("ip_management").getAsString())
					&& "localhost".equals(made.get("ip_address").getAsString())
					&& made.get("server_port").getAsInt() == 43594 && made.get("js5_port").getAsInt() == 43595,
				"a missing config.json was not created with the defaults");
			expect(!net.runelite.client.ui.LiteHostDialog.saveHost(fresh, "http://x"), "saveHost took a URL");
			expect(!net.runelite.client.ui.LiteHostDialog.saveHost(fresh, "bad host"), "saveHost took a space");
			expect(!net.runelite.client.ui.LiteHostDialog.saveHost(fresh, ""), "saveHost took an empty host");
			System.out.println("host-dialog-test OK (Save, Skip, invalid host, missing file, flag)");
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		}
		// Building the dialog starts the AWT event thread, which is not a daemon.
		System.exit(0);
	}

	private static <T extends java.awt.Component> T findPart(java.awt.Container root, Class<T> type) {
		for (java.awt.Component part : root.getComponents()) {
			if (type.isInstance(part)) {
				return type.cast(part);
			}
			if (part instanceof java.awt.Container) {
				final T found = findPart((java.awt.Container) part, type);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static javax.swing.JButton findButton(java.awt.Container root, String text) {
		for (java.awt.Component part : root.getComponents()) {
			if (part instanceof javax.swing.JButton && text.equals(((javax.swing.JButton) part).getText())) {
				return (javax.swing.JButton) part;
			}
			if (part instanceof java.awt.Container) {
				final javax.swing.JButton found = findButton((java.awt.Container) part, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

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
		// A fight takes the walking over (the server resets the queue), so the flag
		// from a click before the fight is dropped; a click made during the fight
		// keeps its own flag, and a fight ending puts nothing back.
		rt4.PlayerList.self = new rt4.Player();
		rt4.WalkFlag.reset();
		rt4.PlayerList.self.faceEntity = -1;
		rt4.LoginManager.mapFlagX = 3100;
		rt4.LoginManager.mapFlagY = 3200;
		rt4.WalkFlag.trackCombat();
		boolean walkKept = rt4.LoginManager.mapFlagX == 3100 && rt4.LoginManager.mapFlagY == 3200;
		rt4.PlayerList.self.faceEntity = 42;
		rt4.WalkFlag.trackCombat();
		boolean fightDropped = rt4.LoginManager.mapFlagX == 0;
		rt4.LoginManager.mapFlagX = 3001;
		rt4.LoginManager.mapFlagY = 3200;
		rt4.WalkFlag.trackCombat();
		boolean clickDuringFightKept = rt4.LoginManager.mapFlagX == 3001;
		rt4.PlayerList.self.faceEntity = -1;
		rt4.WalkFlag.trackCombat();
		rt4.LoginManager.mapFlagX = 3002;
		rt4.WalkFlag.trackCombat();
		boolean afterFightKept = rt4.LoginManager.mapFlagX == 3002;
		System.out.println("tile-test destination flag: walk kept=" + walkKept
			+ " fight dropped=" + fightDropped + " click during fight kept=" + clickDuringFightKept
			+ " after fight kept=" + afterFightKept);
		expect(walkKept, "the destination flag was dropped by a frame with no fight");
		expect(fightDropped, "a fight did not drop the destination flag");
		expect(clickDuringFightKept, "a walk clicked during a fight lost its flag");
		expect(afterFightKept, "a walk after a fight lost its flag");
		rt4.PlayerList.self = null;
		rt4.LoginManager.mapFlagX = 0;
	}

	/**
	 * The ground items count bug: two raw chickens on one tile read as three after
	 * one was taken. The client rewrote a stack's amount in place and then
	 * reported the whole remaining stack as a new spawn, which the shell added to
	 * what it already had. This drives the client's own reporting path with plain
	 * stacks (no cache, no models) and checks the amounts the shell is told.
	 */
	/**
	 * 9Lite: the Bank Value plugin's totals, text and title update. Real table
	 * entries: 315 Shrimps is 3 coins on the market, and the fake item types give
	 * it a shop cost of 100 (60 high alchemy). Item 990315 is the same Shrimps
	 * noted, so it must count as 315. Coins (995) are 1 each for alchemy.
	 */
	private static void bankValueTest() {
		rt4.ObjType shrimp = new rt4.ObjType();
		shrimp.cost = 100;
		rt4.ObjTypeList.types.put(shrimp, 315L);
		rt4.ObjType noted = new rt4.ObjType();
		noted.cost = 100;
		noted.certtemplate = 0;
		noted.certlink = 315;
		rt4.ObjTypeList.types.put(noted, 990315L);

		final net.runelite.client.plugins.bankvalue.BankValuePlugin.Value value =
			net.runelite.client.plugins.bankvalue.BankValuePlugin.calculate(
				new int[]{315, 990315, 995, -1, 0},
				new int[]{10, 5, 1000, 4, 7});
		expect(value.ge == 1045L && value.ha == 1900L,
			"bank-value-test totals: ge=" + value.ge + " ha=" + value.ha);

		final String geOnly = net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(1045L, 1900L, true, false, false);
		expect(" (1,045)".equals(geOnly), "bank-value-test GE only: \"" + geOnly + "\"");
		final String both = net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(1045L, 1900L, true, true, false);
		expect(" (GE: 1,045) (HA: 1,900)".equals(both),
			"bank-value-test both: \"" + both + "\"");
		final String haOnly = net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(1045L, 1900L, false, true, false);
		expect(" (1,900)".equals(haOnly), "bank-value-test HA only: \"" + haOnly + "\"");
		final String exact = net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(12345678L, 9000000L, true, true, true);
		expect(" (GE: 12,345,678) (HA: 9,000,000)".equals(exact),
			"bank-value-test exact: \"" + exact + "\"");
		final String shortForm = net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(12345678L, 9000000L, true, true, false);
		expect(" (GE: 12.3M) (HA: 9M)".equals(shortForm),
			"bank-value-test short: \"" + shortForm + "\"");
		expect(net.runelite.client.plugins.bankvalue.BankValuePlugin
			.formatValueText(0L, 0L, true, true, false).isEmpty(),
			"bank-value-test: zero totals were not blank");

		// The title path: a fake 762/24 and a real-looking container 95.
		rt4.Component[][] beforeComponents = rt4.InterfaceList.components;
		rt4.InterfaceList.components = new rt4.Component[
			net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_INTERFACE + 1][];
		rt4.Component[] bankChildren = new rt4.Component[
			net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_TITLE_CHILD + 1];
		rt4.Component title = new rt4.Component();
		title.id = net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_TITLE_COMPONENT;
		title.text = rt4.JagString.of("Bank of RuneScape");
		bankChildren[net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_TITLE_CHILD] = title;
		rt4.InterfaceList.components[
			net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_INTERFACE] = bankChildren;

		rt4.HashTable beforeContainers = rt4.Inv.objectContainerCache;
		rt4.Inv.objectContainerCache = new rt4.HashTable(32);
		rt4.Inv bank = new rt4.Inv();
		bank.objectIds = new int[]{315, 990315, 995};
		bank.objectStackSizes = new int[]{10, 5, 1000};
		rt4.Inv.objectContainerCache.put(bank,
			net.runelite.client.plugins.bankvalue.BankValuePlugin.BANK_CONTAINER);

		java.io.File configFile = new java.io.File("9lite-config-bank-value-test.json");
		configFile.delete();
		ConfigManager configManager = new ConfigManager(configFile);
		configManager.setConfiguration("bank", "showGE", true);
		configManager.setConfiguration("bank", "showHA", true);
		configManager.setConfiguration("bank", "showExact", false);
		net.runelite.client.plugins.bankvalue.BankValuePlugin plugin =
			new net.runelite.client.plugins.bankvalue.BankValuePlugin(configManager);
		plugin.startUp();
		plugin.update();
		final String fullTitle = title.text.toString();
		expect("Bank of RuneScape (GE: 1,045) (HA: 1,900)".equals(fullTitle),
			"bank-value-test title: \"" + fullTitle + "\"");
		configManager.setConfiguration("bank", "showGE", false);
		plugin.startUp();
		plugin.update();
		expect("Bank of RuneScape (1,900)".equals(title.text.toString()),
			"bank-value-test settings change: \"" + title.text + "\"");
		plugin.shutDown();
		expect("Bank of RuneScape".equals(title.text.toString()),
			"bank-value-test shutdown restore: \"" + title.text + "\"");
		configFile.delete();
		rt4.Inv.objectContainerCache = beforeContainers;
		rt4.InterfaceList.components = beforeComponents;
		rt4.ObjTypeList.types.remove(315L);
		rt4.ObjTypeList.types.remove(990315L);
		System.out.println("bank-value-test ge=" + value.ge + " ha=" + value.ha
			+ " title=\"" + fullTitle + "\" exact=\"" + exact + "\"");
	}

	/**
	 * 9Lite: Bank Organizer Auto Sort is on by default, and a new bank item is
	 * put into its sorted tab at the matching spot without pressing Sort again.
	 */
	private static void bankOrganizerTest() {
		final long[] ids = {987001L, 987002L, 987003L, 987004L, 987005L, 987006L};
		final String[] names = {"Bronze dagger", "Iron dagger", "Rune scimitar",
			"Bronze bar", "Air rune", "Coins"};
		final int[] costs = {100, 200, 50000, 5, 4, 1};
		for (int i = 0; i < ids.length; i++) {
			rt4.ObjType type = new rt4.ObjType();
			type.cost = costs[i];
			type.name = rt4.JagString.of(names[i]);
			rt4.ObjTypeList.types.put(type, ids[i]);
		}
		final java.io.File file = new java.io.File("9lite-bank-organizer-test.json");
		file.delete();
		try {
			net.runelite.client.config.ConfigManager configManager =
				new net.runelite.client.config.ConfigManager(file);
			final boolean autoDefault = configManager
				.getConfig(net.runelite.client.plugins.bankorganizer.BankOrganizerConfig.class)
				.autoSort();
			expect(autoDefault, "Bank Organizer Auto Sort is off by default");
			configManager.setConfiguration("bankorganizer", "autoSort", false);
			expect(!configManager.getConfig(
				net.runelite.client.plugins.bankorganizer.BankOrganizerConfig.class).autoSort(),
				"Bank Organizer Auto Sort could not be turned off");

			final java.util.List<int[]> layout = new java.util.ArrayList<>();
			layout.add(new int[]{987001, 1});
			layout.add(new int[]{987003, 1});
			layout.add(new int[]{987004, 4});
			layout.add(new int[]{987006, 0});
			final int[][] merged = net.runelite.client.plugins.bankorganizer.BankOrganizerPlugin
				.autoSortLayout(layout, new int[]{987001, 987002, 987003, 987004, 987005, 987006});
			expect(merged != null, "no new bank items were accepted");
			final int[] expectedIds = {987001, 987002, 987003, 987005, 987004, 987006};
			final int[] expectedTabs = {1, 1, 1, 3, 4, 0};
			expect(java.util.Arrays.equals(merged[0], expectedIds),
				"new items were not put into the sorted spots: " + java.util.Arrays.toString(merged[0]));
			expect(java.util.Arrays.equals(merged[1], expectedTabs),
				"new items got wrong tabs: " + java.util.Arrays.toString(merged[1]));
			expect(net.runelite.client.plugins.bankorganizer.BankOrganizerPlugin
				.autoSortLayout(layout, new int[]{987001, 987003, 987004, 987006}) == null,
				"existing items were treated as new");
			rt4.BankOrganizer.organize(merged[0], merged[1]);
			expect(rt4.BankOrganizer.hasTabbedLayout(), "the sorted layout has no numbered tab");
			expect("987001:1,987002:1,987003:1,987005:3,987004:4,987006:0"
				.equals(rt4.BankOrganizer.saveConfig()),
				"saved layout: " + rt4.BankOrganizer.saveConfig());
			rt4.BankOrganizer.clear();

			// Unstrung jewellery belongs to Crafting (8); unstrung bows and
			// ballistas stay in Woodcutting/Fletching (5).
			// Stardust is a Mining item (tab 4).
			final String[] unames = {"Gold amulet (u)", "Sapphire amulet (u)",
				"Unstrung symbol", "Unstrung emblem", "Unstrung lyre", "Shortbow (u)",
				"Unstrung light ballista", "Iban's staff (u)", "Stardust"};
			for (int i = 0; i < unames.length; i++) {
				rt4.ObjType type = new rt4.ObjType();
				type.cost = 100;
				type.name = rt4.JagString.of(unames[i]);
				rt4.ObjTypeList.types.put(type, 987101L + i);
			}
			final int[] ubank = new int[unames.length];
			for (int i = 0; i < ubank.length; i++) {
				ubank[i] = (int) (987101L + i);
			}
			final int[][] umerged = net.runelite.client.plugins.bankorganizer.BankOrganizerPlugin
				.autoSortLayout(new java.util.ArrayList<>(), ubank);
			final int[] utabs = new int[unames.length];
			for (int i = 0; i < umerged[0].length; i++) {
				for (int j = 0; j < ubank.length; j++) {
					if (umerged[0][i] == ubank[j]) {
						utabs[j] = umerged[1][i];
					}
				}
			}
			final int[] expectTabs = {8, 8, 8, 8, 8, 5, 5, 1, 4};
			expect(java.util.Arrays.equals(utabs, expectTabs),
				"unstrung items or stardust got wrong tabs: " + java.util.Arrays.toString(utabs));
			System.out.println("bank-organizer-test autoSortDefault=" + autoDefault
				+ " inserted=" + java.util.Arrays.toString(merged[0])
				+ " tabs=" + java.util.Arrays.toString(merged[1])
				+ " unstrungTabs=" + java.util.Arrays.toString(utabs));
		} finally {
			file.delete();
			for (long id : ids) {
				rt4.ObjTypeList.types.remove(id);
			}
			for (long id = 987101L; id < 987110L; id++) {
				rt4.ObjTypeList.types.remove(id);
			}
		}
	}

	private static void groundItemsTest() {
		final java.util.List<String> events = new java.util.ArrayList<>();
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public void itemSpawned(int level, int x, int y, int itemId, int quantity) {
				events.add("spawn " + itemId + " x" + quantity);
			}

			@Override
			public void itemDespawned(int level, int x, int y, int itemId, int quantity) {
				events.add("despawn " + itemId + " x" + quantity);
			}
		});
		rt4.SceneGraph.clearGroundAmounts();

		// Two chickens dropped on one tile are two nodes of one each.
		rt4.ObjStackEntity two = groundStack(2138, 1, 2138, 1);
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, two);
		System.out.println("ground-items-test two chickens: " + events);
		expect(events.equals(java.util.List.of("spawn 2138 x2")),
			"two chickens on one tile were not reported as a spawn of two");

		// Step 481: the shape the client really makes. OBJ_ADD appends a node even
		// when the tile already holds that item, and the drawn stack carries only
		// one node per type, so two drops of one item are two nodes and one drawn
		// item. The report must count the nodes, or the panel shows (1) for two.
		rt4.LinkedList list = new rt4.LinkedList();
		list.addTail(new rt4.ObjStackNode(objStack(2138, 1)));
		list.addTail(new rt4.ObjStackNode(objStack(2138, 1)));
		rt4.SceneGraph.objStacks[0][101][100] = list;
		events.clear();
		rt4.SceneGraph.reportGroundAmountsForTest(0, 101, 100, null);
		System.out.println("ground-items-test two nodes on one tile: " + events);
		expect(events.equals(java.util.List.of("spawn 2138 x2")),
			"two nodes of one item on one tile were not reported as a spawn of two");

		// A third chicken lands: only the new one is a spawn.
		events.clear();
		list.addTail(new rt4.ObjStackNode(objStack(2138, 1)));
		rt4.SceneGraph.reportGroundAmountsForTest(0, 101, 100, null);
		System.out.println("ground-items-test third node added: " + events);
		expect(events.equals(java.util.List.of("spawn 2138 x1")),
			"a third node on the tile was not reported as a spawn of one");

		// One is taken: one node leaves, and one is a despawn.
		events.clear();
		rt4.Node last = list.tail();
		if (last != null) {
			last.unlink();
		}
		rt4.SceneGraph.reportGroundAmountsForTest(0, 101, 100, null);
		System.out.println("ground-items-test one node taken: " + events);
		expect(events.equals(java.util.List.of("despawn 2138 x1")),
			"taking one node from three was not reported as a despawn of one");

		rt4.SceneGraph.objStacks[0][101][100] = null;

		// A redraw of the same stack reports nothing.
		events.clear();
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, two);
		System.out.println("ground-items-test unchanged rebuild: " + events);
		expect(events.isEmpty(), "an unchanged stack was reported again");

		// Taking one up: the server removes a node, so one chicken is left.
		events.clear();
		two.secondary = null;
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, two);
		System.out.println("ground-items-test one taken: " + events);
		expect(events.equals(java.util.List.of("despawn 2138 x1")),
			"taking one chicken from two was not reported as a despawn of one");

		// OBJ_COUNT rewrites the amount in place; the difference still shows.
		events.clear();
		((rt4.ObjStack) two.primary).amount = 3;
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, two);
		System.out.println("ground-items-test amount rewritten to three: " + events);
		expect(events.equals(java.util.List.of("spawn 2138 x2")),
			"an amount rewritten in place was not reported as a spawn of the difference");

		// A second item type on the same tile keeps its own count.
		events.clear();
		rt4.ObjStackEntity mixed = groundStack(2138, 3, 526, 1);
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, mixed);
		System.out.println("ground-items-test bones added: " + events);
		expect(events.equals(java.util.List.of("spawn 526 x1")),
			"a second item type on the tile was not reported on its own");

		// The tile empties.
		events.clear();
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, null);
		System.out.println("ground-items-test tile emptied: " + events);
		expect(events.equals(java.util.List.of("despawn 2138 x3", "despawn 526 x1")),
			"emptying the tile did not report both stacks gone");

		// A region load moves the stacks and the reported amounts together.
		events.clear();
		rt4.ObjStackEntity one = groundStack(2138, 1);
		rt4.SceneGraph.reportGroundAmountsForTest(0, 100, 100, one);
		events.clear();
		rt4.SceneGraph.shiftGroundAmounts(-1, -1);
		rt4.SceneGraph.reportGroundAmountsForTest(0, 99, 99, one);
		System.out.println("ground-items-test after a region shift: " + events);
		expect(events.isEmpty(), "a region load reported the items already on the ground again");

		// A new session starts from an empty floor.
		events.clear();
		rt4.SceneGraph.clearGroundAmounts();
		rt4.SceneGraph.reportGroundAmountsForTest(0, 99, 99, one);
		System.out.println("ground-items-test new session: " + events);
		expect(events.equals(java.util.List.of("spawn 2138 x1")),
			"a new session did not report the ground it starts with");

		// Step 936: two coin drops on one tile, 5 then 15. The menu moves the
		// best pile (15) to the list head, but the server takes the oldest (5),
		// so the removal must take 5 and leave 15.
		rt4.ObjStack c5 = objStack(995, 5);
		c5.groundOrder = rt4.SceneGraph.nextGroundOrder();
		rt4.ObjStack c15 = objStack(995, 15);
		c15.groundOrder = rt4.SceneGraph.nextGroundOrder();
		rt4.ObjStackNode n5 = new rt4.ObjStackNode(c5);
		rt4.ObjStackNode n15 = new rt4.ObjStackNode(c15);
		rt4.LinkedList coins = new rt4.LinkedList();
		coins.addTail(n5);
		coins.addTail(n15);
		coins.addHead(n15);
		rt4.SceneGraph.objStacks[0][102][100] = coins;
		events.clear();
		rt4.SceneGraph.reportGroundAmountsForTest(0, 102, 100, null);
		expect(events.equals(java.util.List.of("spawn 995 x20")),
			"two coin piles on one tile were not reported as 20: " + events);
		events.clear();
		final int takenAmount = rt4.SceneGraph.removeGroundItemForId(0, 102, 100, 995);
		rt4.SceneGraph.reportGroundAmountsForTest(0, 102, 100, null);
		System.out.println("ground-items-test oldest coin pile removed: " + takenAmount + " " + events);
		expect(takenAmount == 5, "the removal took " + takenAmount + " coins instead of the oldest pile of 5");
		expect(events.equals(java.util.List.of("despawn 995 x5")),
			"taking the 5 coin pile did not report a despawn of 5: " + events);
		expect(rt4.SceneGraph.groundItemQuantityForTest(0, 102, 100, 995) == 15,
			"15 coins should be left after taking the 5 pile");

		// An own private drop is taken before an older public pile.
		rt4.ObjStack pub = objStack(995, 20);
		pub.groundOrder = rt4.SceneGraph.nextGroundOrder();
		rt4.ObjStack own = objStack(995, 10);
		own.ownPrivate = true;
		own.groundOrder = rt4.SceneGraph.nextGroundOrder();
		own.groundCreatedAt = rt4.MonotonicClock.currentTimeMillis();
		rt4.LinkedList mixedCoins = new rt4.LinkedList();
		mixedCoins.addTail(new rt4.ObjStackNode(pub));
		mixedCoins.addTail(new rt4.ObjStackNode(own));
		rt4.SceneGraph.objStacks[0][102][101] = mixedCoins;
		expect(rt4.SceneGraph.removeGroundItemForId(0, 102, 101, 995) == 10,
			"an own private coin pile was not taken before an older public pile");
		rt4.SceneGraph.objStacks[0][102][100] = null;
		rt4.SceneGraph.objStacks[0][102][101] = null;

		rt4.SceneGraph.clearGroundAmounts();
		rt4.LiteHooks.setListener(null);
	}

	/** One ground item object, as a tile's node list holds it. */
	private static rt4.ObjStack objStack(int type, int amount) {
		rt4.ObjStack obj = new rt4.ObjStack();
		obj.type = type;
		obj.amount = amount;
		return obj;
	}

	/** A ground stack of type, amount pairs, as the client builds one for a tile. */
	private static rt4.ObjStackEntity groundStack(int... typeAmountPairs) {
		rt4.ObjStackEntity stack = new rt4.ObjStackEntity();
		rt4.Entity[] slots = new rt4.Entity[3];
		for (int i = 0; i < typeAmountPairs.length / 2 && i < slots.length; i++) {
			rt4.ObjStack obj = new rt4.ObjStack();
			obj.type = typeAmountPairs[i * 2];
			obj.amount = typeAmountPairs[i * 2 + 1];
			slots[i] = obj;
		}
		stack.primary = slots[0];
		stack.secondary = slots[1];
		stack.tertiary = slots[2];
		return stack;
	}

	/**
	 * Prints what the infobox overlay resolves its settings to: the box size
	 * (RuneLiteConfig#infoBoxSize, held to the overlay's range), the text outline, the
	 * vertical layout and the box background (RuneLiteConfig#overlayBackgroundColor),
	 * plus the grid it would draw for a given number of boxes. Both are read through ConfigManager, so this proves the path from
	 * the Configuration tab to the painter rather than the painter's arithmetic.
	 */
	/** How many preview boxes --infobox-preview asked for, 0 when it is absent. */
	private static int previewBoxCount(String[] args) {
		for (int i = 0; i < args.length; i++) {
			if (!"--infobox-preview".equals(args[i])) {
				continue;
			}
			if (i + 1 < args.length) {
				try {
					return Math.max(1, Math.min(8, Integer.parseInt(args[i + 1])));
				} catch (NumberFormatException ignored) {
					// fall through to the default
				}
			}
			return 3;
		}
		return 0;
	}

	/**
	 * The geometry behind click-to-dismiss, without a running game: which box a canvas
	 * point falls in, for both layouts and for a larger box size. The column's top-left is
	 * a parameter, so the numbers here are the ones step 288 measured on screen (origin
	 * canvas (13,8), 35 px boxes, 1 px gap, three across).
	 */
	private static void infoboxClickTest() {
		java.io.File file = new java.io.File("9lite-config-infobox-click-test.json");
		file.delete();
		net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		net.runelite.client.plugins.infobox.InfoBoxManager manager =
			new net.runelite.client.plugins.infobox.InfoBoxManager(configManager);
		net.runelite.client.plugins.infobox.InfoBoxOverlay overlay =
			new net.runelite.client.plugins.infobox.InfoBoxOverlay(manager,
				configManager.getConfig(net.runelite.client.config.RuneLiteConfig.class));

		final int left = 13;
		final int top = 8;

		// 35 px boxes, three across: box 0 is x 13-47, box 1 is 49-83, box 2 is 85-119.
		System.out.println("infobox-click-test default"
			+ " box0=" + overlay.indexAt(13, 8, 3, left, top)
			+ " box1=" + overlay.indexAt(65, 29, 3, left, top)
			+ " gap=" + overlay.indexAt(48, 8, 3, left, top)
			+ " right=" + overlay.indexAt(120, 8, 3, left, top)
			+ " below=" + overlay.indexAt(13, 44, 3, left, top));
		expect(overlay.indexAt(13, 8, 3, left, top) == 0, "the first box is not at the column origin");
		// (65,29) is the canvas point of the on-screen click in step 290 -> box 2.
		expect(overlay.indexAt(65, 29, 3, left, top) == 1, "the middle box is not under the measured click");
		expect(overlay.indexAt(48, 8, 3, left, top) == -1, "the 1 px gap between boxes was hit-tested as a box");
		expect(overlay.indexAt(120, 8, 3, left, top) == -1, "a point right of the last box was hit-tested");
		expect(overlay.indexAt(13, 44, 3, left, top) == -1, "a point below the row was hit-tested");

		// A 45 px box moves box 1 to x 59-103, so the same point still lands in box 1.
		configManager.setConfiguration("runelite", "infoBoxSize", 45);
		System.out.println("infobox-click-test size45"
			+ " box1=" + overlay.indexAt(65, 29, 3, left, top)
			+ " old-gap=" + overlay.indexAt(48, 8, 3, left, top));
		expect(overlay.indexAt(65, 29, 3, left, top) == 1, "the middle 45 px box is not under the same click");
		expect(overlay.indexAt(48, 8, 3, left, top) == 0, "x=48 should be inside box 0 once boxes are 45 px");

		// Vertical: one per row, so box 1 is 36 px below box 0 and nothing sits to the right.
		configManager.setConfiguration("runelite", "infoBoxSize", 35);
		configManager.setConfiguration("runelite", "infoBoxVertical", true);
		System.out.println("infobox-click-test vertical"
			+ " box0=" + overlay.indexAt(13, 8, 3, left, top)
			+ " box1=" + overlay.indexAt(13, 44, 3, left, top)
			+ " right=" + overlay.indexAt(49, 8, 3, left, top));
		expect(overlay.indexAt(13, 44, 3, left, top) == 1, "the second vertical box is not under its own point");
		expect(overlay.indexAt(49, 8, 3, left, top) == -1, "the vertical column hit-tested a point to its right");

		// No boxes: nothing to hit, whatever the point.
		System.out.println("infobox-click-test empty=" + overlay.indexAt(65, 29, 0, left, top));
		expect(overlay.indexAt(65, 29, 0, left, top) == -1, "an empty column hit-tested a box");

		// Where a column lands in each corner, for a 512 x 334 view at (4, 4): the
		// 35 px box is 196 x 35 across three boxes, and the bottom corners keep clear
		// of the tab strip when the layout draws it over the view.
		final int[] topLeft = net.runelite.client.plugins.infobox.InfoBoxOverlay.originFor(
			net.runelite.client.plugins.infobox.InfoboxCorner.TOP_LEFT,
			4, 4, 512, 334, 106, 35, 0, 15, 0);
		final int[] topRight = net.runelite.client.plugins.infobox.InfoBoxOverlay.originFor(
			net.runelite.client.plugins.infobox.InfoboxCorner.TOP_RIGHT,
			4, 4, 512, 334, 106, 35, 0, 0, 0);
		final int[] bottomLeft = net.runelite.client.plugins.infobox.InfoBoxOverlay.originFor(
			net.runelite.client.plugins.infobox.InfoboxCorner.BOTTOM_LEFT,
			4, 4, 512, 334, 106, 35, 0, 0, 60);
		final int[] second = net.runelite.client.plugins.infobox.InfoBoxOverlay.originFor(
			net.runelite.client.plugins.infobox.InfoboxCorner.TOP_RIGHT,
			4, 4, 512, 334, 106, 35, 36, 0, 0);
		System.out.println("infobox-click-test corners"
			+ " topLeft=" + topLeft[0] + "," + topLeft[1]
			+ " topRight=" + topRight[0] + "," + topRight[1]
			+ " bottomLeft=" + bottomLeft[0] + "," + bottomLeft[1]
			+ " secondTopRight=" + second[0] + "," + second[1]);
		expect(topLeft[0] == 12 && topLeft[1] == 27, "the top left column is not at 12,27");
		expect(topRight[0] == 402 && topRight[1] == 12, "the top right column is not at 402,12");
		expect(bottomLeft[0] == 12 && bottomLeft[1] == 235, "the bottom left column did not clear the tab strip");
		expect(second[1] == 48, "a second column in the same corner did not stack below the first");

		// The corner a drag is dropped nearest to.
		final net.runelite.client.plugins.infobox.InfoboxCorner drop = net.runelite.client.plugins.infobox.InfoBoxOverlay
			.nearestCorner(500, 330, 4, 4, 512, 334);
		System.out.println("infobox-click-test drop=" + drop);
		expect(drop == net.runelite.client.plugins.infobox.InfoboxCorner.BOTTOM_RIGHT,
			"a drop in the bottom right corner resolved to " + drop);

		// The box menu RuneLite offers: Detach and Flip on every box, Delete only on
		// a detached group.
		System.out.println("infobox-click-test menu"
			+ " default=" + net.runelite.client.plugins.infobox.InfoBoxOverlay.menuOptions(true)
			+ " detached=" + net.runelite.client.plugins.infobox.InfoBoxOverlay.menuOptions(false));
		expect(net.runelite.client.plugins.infobox.InfoBoxOverlay.menuOptions(true).size() == 2,
			"the default group's menu is not Detach and Flip");
		expect(net.runelite.client.plugins.infobox.InfoBoxOverlay.menuOptions(false).size() == 3,
			"a detached group has no Delete");

		// The rows go into the client's own menu, RuneLite's way: straight into its
		// arrays with an action code the game does not handle, and the row number kept
		// in the key so the click can come back to the overlay.
		final int before = rt4.MiniMenu.size;
		final boolean appended = rt4.MiniMenu.appendOverlayEntry("Detach", "<col=ffffff>InfoBox", 0);
		final int at = rt4.MiniMenu.size - 1;
		System.out.println("infobox-click-test rows"
			+ " added=" + appended + " before=" + before + " after=" + rt4.MiniMenu.size
			+ " action=" + rt4.MiniMenu.actions[at] + " key=" + rt4.MiniMenu.keys[at]
			+ " verb=" + rt4.MiniMenu.ops[at] + " target=" + rt4.MiniMenu.opBases[at]);
		expect(appended && rt4.MiniMenu.size == before + 1, "the menu row was not appended");
		expect(rt4.MiniMenu.actions[at] == (short) rt4.MiniMenu.LITE_OVERLAY_MENU,
			"the menu row did not get the overlay action code");
		expect(rt4.MiniMenu.keys[at] == 0L, "the menu row lost the overlay's index");
		expect("Detach".equals(rt4.MiniMenu.ops[at].toString()), "the menu row's verb is wrong");
		expect(rt4.MiniMenu.opBases[at].toString().endsWith("InfoBox"), "the menu row's target is wrong");

		// The group model itself: three boxes in the default column, Detach moves one
		// group of boxes (RuneLite moves every box with the same name) into a column of
		// its own, Flip turns that column vertical, Delete merges it back.
		manager.addInfoBox(new FakeInfoBox("Attack boost"));
		manager.addInfoBox(new FakeInfoBox("Next buff change"));
		manager.addInfoBox(new FakeInfoBox("Attack boost"));
		final net.runelite.client.plugins.infobox.InfoBox first =
			manager.getInfoBoxes().get(0);
		System.out.println("infobox-click-test groups"
			+ " layers=" + manager.getLayers().size()
			+ " boxes=" + manager.getInfoBoxes().size());
		expect(manager.getLayers().size() == 1, "three boxes did not share one column");

		manager.detach(first);
		System.out.println("infobox-click-test detach"
			+ " layers=" + manager.getLayers().size()
			+ " default=" + manager.getLayers().get(0).getBoxes().size()
			+ " detached=" + manager.getLayers().get(1).getBoxes().size());
		expect(manager.getLayers().size() == 2, "Detach did not make a second column");
		expect(manager.getLayers().get(0).getBoxes().size() == 1, "Detach left the wrong boxes behind");
		expect(manager.getLayers().get(1).getBoxes().size() == 2,
			"Detach did not move both boxes with the same name");
		expect(!manager.isDefault(first), "a detached box still reports the default column");

		manager.flip(first);
		System.out.println("infobox-click-test flip="
			+ manager.getLayers().get(1).getVertical());
		expect(Boolean.TRUE.equals(manager.getLayers().get(1).getVertical()), "Flip did not go vertical");

		final String detachedLayer = manager.layerNameOf(first);
		manager.moveLayer(detachedLayer, net.runelite.client.plugins.infobox.InfoboxCorner.BOTTOM_RIGHT);
		System.out.println("infobox-click-test corner=" + manager.getLayers().get(1).getCorner());
		expect(manager.getLayers().get(1).getCorner()
			== net.runelite.client.plugins.infobox.InfoboxCorner.BOTTOM_RIGHT, "the column did not move");

		// A second manager on the same config puts the boxes back in the stored
		// columns, which is what makes the corner and the flip survive a restart.
		net.runelite.client.config.ConfigManager reloaded =
			new net.runelite.client.config.ConfigManager(file);
		net.runelite.client.plugins.infobox.InfoBoxManager second1 =
			new net.runelite.client.plugins.infobox.InfoBoxManager(reloaded);
		second1.addInfoBox(new FakeInfoBox("Attack boost"));
		System.out.println("infobox-click-test stored"
			+ " layer=" + second1.layerNameOf(second1.getInfoBoxes().get(0))
			+ " corner=" + second1.getLayers().get(0).getCorner()
			+ " vertical=" + second1.getLayers().get(0).getVertical());
		expect(detachedLayer.equals(second1.layerNameOf(second1.getInfoBoxes().get(0))),
			"the detached layer was not read back from the config");
		expect(second1.getLayers().get(0).getCorner()
			== net.runelite.client.plugins.infobox.InfoboxCorner.BOTTOM_RIGHT, "the corner was not stored");
		expect(Boolean.TRUE.equals(second1.getLayers().get(0).getVertical()), "the flip was not stored");

		// Delete merges the detached column back into the default one.
		manager.delete(first);
		System.out.println("infobox-click-test delete"
			+ " layers=" + manager.getLayers().size()
			+ " boxes=" + manager.getInfoBoxes().size());
		expect(manager.getLayers().size() == 1, "Delete left a column behind");
		expect(manager.getInfoBoxes().size() == 3, "Delete lost a box");
		expect(manager.isDefault(first), "a merged box still reports its own column");
	}

	/** A box for the offline infobox tests: a name and a line of text, nothing drawn. */
	private static final class FakeInfoBox extends net.runelite.client.plugins.infobox.InfoBox {
		private final String name;

		FakeInfoBox(String name) {
			this.name = name;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public String getText() {
			return name;
		}
	}

	/**
	 * The plumbing behind click-to-dismiss: presses go to the registered consumers in
	 * order, the first claim stops the search, and a press nobody claims falls through
	 * so the client handles it exactly as it always did.
	 */
	private static void overlayMouseTest() {
		net.runelite.client.plugins.overlay.OverlayLayer layer =
			new net.runelite.client.plugins.overlay.OverlayLayer();
		final boolean[] secondConsulted = {false};
		layer.addMouseConsumer((x, y, button) -> x == 10 && y == 10);
		layer.addMouseConsumer((x, y, button) -> {
			secondConsulted[0] = true;
			return x == 20 && y == 20;
		});

		boolean claimed = layer.mousePressed(10, 10, 1);
		System.out.println("overlay-mouse-test first claimed=" + claimed
			+ " stopped=" + !secondConsulted[0]);
		expect(claimed, "the consumer registered first did not claim its press");
		expect(!secondConsulted[0], "consumers after the one that claimed were still asked");

		secondConsulted[0] = false;
		boolean second = layer.mousePressed(20, 20, 1);
		System.out.println("overlay-mouse-test second claimed=" + second
			+ " consulted=" + secondConsulted[0]);
		expect(second, "the second consumer did not get a press the first did not claim");
		expect(secondConsulted[0], "the second consumer was never asked");

		boolean miss = layer.mousePressed(30, 30, 1);
		System.out.println("overlay-mouse-test miss claimed=" + miss);
		expect(!miss, "a press no consumer wanted was claimed; the client would lose it");

		// With no consumers the layer must never claim, or the client would stop walking.
		boolean empty = new net.runelite.client.plugins.overlay.OverlayLayer().mousePressed(10, 10, 1);
		System.out.println("overlay-mouse-test empty claimed=" + empty);
		expect(!empty, "an empty overlay layer claimed a press");

		net.runelite.client.plugins.infobox.InfoBoxOverlay overlay =
			new net.runelite.client.plugins.infobox.InfoBoxOverlay(
				new net.runelite.client.plugins.infobox.InfoBoxManager(),
				new net.runelite.client.config.ConfigManager(
					new java.io.File("9lite-config-overlay-mouse-test.json"))
					.getConfig(net.runelite.client.config.RuneLiteConfig.class));
		boolean consumer =
			overlay instanceof net.runelite.client.plugins.overlay.OverlayLayer.MouseConsumer;
		System.out.println("overlay-mouse-test infobox-consumer=" + consumer);
		expect(consumer, "the infobox overlay no longer implements the mouse consumer interface");
	}

	/** Fails the harness loudly: the sweep treats an exception as a failed check. */
	private static void expect(boolean ok, String message) {
		if (!ok) {
			throw new IllegalStateException("harness: " + message);
		}
	}

	private static void fightCavesTest() {
		final String out = net.runelite.client.plugins.fightcaves.FightCavesPlugin.fightCavesTestSummary();
		System.out.println("fight-caves-test " + out);
		expect(out.contains("started=true") && out.contains("total=63")
			&& out.contains("wave1=1 Tz-Kih") && out.contains("wave62=2 Ket-Zek")
			&& out.contains("wave4=4 [1 Tz-Kek, 1 Tz-Kih]")
			&& out.contains("next=1 Tz-Kek, 2 Tz-Kih")
			&& out.contains("wave63=63 [1 TzTok-Jad]")
			&& out.contains("wave34=true") && out.contains("jad=true")
			&& out.contains("finished=true") && out.contains("active=false"),
			"the Fight Caves wave follow or wave rotation is wrong");
	}

	private static void godWarsTest() {
		final String out = net.runelite.client.plugins.godwars.GodWarsPlugin.godWarsTestSummary();
		System.out.println("god-wars-test " + out);
		expect(out.contains("factions=4")
			&& out.contains("bosses=6222:Kree'arra,6260:General Graardor,6247:Commander Zilyana,6203:K'ril Tsutsaroth")
			&& out.contains("lookup=true") && out.contains("childBase=true") && out.contains("time=true")
			&& out.contains("wait=Waiting")
			&& out.contains("max=Armadyl Max, Bandos 0, Saradomin 1, Zamorak 2")
			&& out.contains("region=true") && out.contains("chambers=true")
			&& out.contains("parse=0,40,4000,12,-1,-1")
			&& out.contains("overlay=[40, 0, 4000, 7]")
			&& out.contains("badOverlay=true")
			&& out.contains("counts=1,2,1,1")
			&& out.contains("summary=Armadyl 1, Bandos 2, Saradomin 1, Zamorak 1")
			&& out.contains("none=None")
			&& out.contains("altar=true:10:00,0:01,Ready:false:9:59:true:On cooldown:true:9:59")
			&& out.contains("loaded=true:40:true:1")
			&& out.contains("reset=false:-1:false:0:9:59"),
			"the God Wars data, parsing, protection or altar state is wrong");
		final java.io.File file = new java.io.File("9lite-god-wars-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.godwars.GodWarsConfig config =
			configManager.getConfig(net.runelite.client.plugins.godwars.GodWarsConfig.class);
		expect(config.showOverlay() && config.showProtection() && config.showAltar(),
			"the God Wars settings are not on by default");
		file.delete();
	}

	private static void bossingMinigamesTest() {
		final java.io.File file = new java.io.File("9lite-bossing-minigames-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.eventbus.EventBus eventBus =
			new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		final boolean[] result = new boolean[8];
		try {
			javax.swing.SwingUtilities.invokeAndWait(() -> {
				final net.runelite.client.plugins.bossing.BossingPlugin bossing =
					new net.runelite.client.plugins.bossing.BossingPlugin(configManager,
						new net.runelite.client.plugins.overlay.OverlayLayer(), eventBus);
				final net.runelite.client.ui.TrackerGroupPanel bossPanel = bossing.getPanel();
				result[0] = bossPanel.getChoiceNames().equals(java.util.Arrays.asList(
					"Barrows", "Corporeal Beast", "Dagannoth Kings", "Fight Caves", "God Wars", "Kalphite Queen",
					"KBD / Mithril Dragons", "Tormented Demons"));
				result[1] = "barrows".equals(bossPanel.getSelectedId())
					&& bossPanel.getSelectedPanel() != null;
				bossPanel.select("kalphitequeen");
				result[2] = "kalphitequeen".equals(bossPanel.getSelectedId())
					&& "kalphitequeen".equals(configManager.getConfiguration("bossing", "selectedBoss"));

				final net.runelite.client.plugins.bossing.BossingPlugin restored =
					new net.runelite.client.plugins.bossing.BossingPlugin(configManager,
						new net.runelite.client.plugins.overlay.OverlayLayer(), eventBus);
				result[3] = "kalphitequeen".equals(restored.getPanel().getSelectedId());
				bossPanel.select("barrows");
				result[3] &= "barrows".equals(bossPanel.getSelectedId())
					&& "barrows".equals(configManager.getConfiguration("bossing", "selectedBoss"));

				// A config saved before step 835 can still hold the old minigame choice
				// "barrows"; the panel must fall back to its first option.
				configManager.setConfiguration("minigames", "selectedMinigame", "barrows");

				final net.runelite.client.plugins.minigames.MinigamesPlugin minigames =
					new net.runelite.client.plugins.minigames.MinigamesPlugin(configManager,
						new net.runelite.client.plugins.overlay.OverlayLayer(), eventBus);
				final net.runelite.client.ui.TrackerGroupPanel miniPanel = minigames.getPanel();
				result[4] = miniPanel.getChoiceNames().equals(java.util.Arrays.asList(
					"Mage Training Arena", "Pest Control", "Warriors' Guild"));
				result[5] = "magetraining".equals(miniPanel.getSelectedId());
				miniPanel.select("pestcontrol");
				result[6] = "pestcontrol".equals(miniPanel.getSelectedId())
					&& "pestcontrol".equals(configManager.getConfiguration("minigames", "selectedMinigame"));

				new net.runelite.client.ui.LiteConfigPanel(configManager,
					net.runelite.client.plugins.bossing.BossingPlugin.configClasses(), "Bossing", false);
				new net.runelite.client.ui.LiteConfigPanel(configManager,
					net.runelite.client.plugins.minigames.MinigamesPlugin.configClasses(), "Minigames", false);
				result[7] = net.runelite.client.plugins.bossing.BossingPlugin.configClasses().size() == 8
					&& net.runelite.client.plugins.minigames.MinigamesPlugin.configClasses().size() == 3;
			});
			expect(result[0] && result[1] && result[2] && result[3]
				&& result[4] && result[5] && result[6] && result[7],
				"bossing-minigames-test: choices=" + result[0] + "," + result[4]
					+ " defaults=" + result[1] + "," + result[5]
					+ " saved=" + result[2] + "," + result[6]
					+ " restored=" + result[3] + " configs=" + result[7]);
			System.out.println("bossing-minigames-test choices=" + result[0] + "," + result[4]
				+ " defaults=" + result[1] + "," + result[5]
				+ " saved=" + result[2] + "," + result[6]
				+ " restored=" + result[3] + " configs=" + result[7]);
		} catch (Exception ex) {
			throw new IllegalStateException("bossing-minigames-test: " + ex, ex);
		} finally {
			file.delete();
		}
		// The child panels start Swing timers, which keep AWT's non-daemon event
		// thread alive after the check is done.
		System.exit(0);
	}

	private static void panelRefreshTest() {
		final net.runelite.client.ui.StableListPanel list = new net.runelite.client.ui.StableListPanel();
		list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
		list.beginRefresh();
		final javax.swing.JPanel row = new javax.swing.JPanel();
		final javax.swing.JLabel value = new javax.swing.JLabel("Alive");
		row.add(value);
		list.add(row);
		list.endRefresh();
		final java.awt.Component original = list.getComponent(0);

		list.beginRefresh();
		final javax.swing.JPanel nextRow = new javax.swing.JPanel();
		nextRow.add(new javax.swing.JLabel("Respawn 0:48"));
		list.add(nextRow);
		list.endRefresh();
		final java.awt.Component kept = list.getComponent(0);
		final String updated = ((javax.swing.JLabel) ((javax.swing.JPanel) kept).getComponent(0)).getText();
		final boolean reused = kept == original && "Respawn 0:48".equals(updated);

		list.beginRefresh();
		list.add(new javax.swing.JLabel("One"));
		list.add(new javax.swing.JLabel("Two"));
		list.endRefresh();
		final boolean replaced = list.getComponentCount() == 2;

		expect(reused && replaced,
			"panel-refresh-test: reused=" + reused + " replaced=" + replaced);
		System.out.println("panel-refresh-test reused=" + reused + " replaced=" + replaced);
	}

	private static void corporealTest() {
		final String out = net.runelite.client.plugins.corporeal.CorporealPlugin.corporealTestSummary();
		System.out.println("corporeal-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("shields=4 Arcane:13746->13738,Divine:13748->13740,Elysian:13750->13742,Spectral:13752->13744")
			&& out.contains("region=true") && out.contains("near=true")
			&& out.contains("stomp=true") && out.contains("time=true") && out.contains("respawn=true")
			&& out.contains("pieces=Arcane:3/3:Sigil, Elixir, Spirit shield:Ready to attach|Divine:3/3:Sigil, Elixir, Spirit shield:Ready to attach|Elysian:3/3:Elysian spirit shield:Complete|Spectral:2/3:Elixir, Spirit shield:Sigil")
			&& out.contains("merge=true")
			&& out.contains("alive=Alive") && out.contains("warn=true")
			&& out.contains("stompTicks=true,true,false")
			&& out.contains("blip=Alive")
			&& out.contains("kill=Respawn 0:48,Respawn 0:06,Due")
			&& out.contains("back=Alive")
			&& out.contains("msg=true:Respawn 0:48:Respawn 0:48:Alive")
			&& out.contains("other=true") && out.contains("away=Away")
			&& out.contains("reset=Away:false:false:false"),
			"the Corporeal Beast data, spirit shield pieces or state is wrong");
		final java.io.File file = new java.io.File("9lite-corporeal-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.corporeal.CorporealConfig config =
			configManager.getConfig(net.runelite.client.plugins.corporeal.CorporealConfig.class);
		expect(config.showOverlay() && config.showSpiritShields() && config.showRespawn(),
			"the Corporeal Beast settings are not on by default");
		file.delete();
	}

	private static void tormentTest() {
		final String out = net.runelite.client.plugins.torment.TormentedDemonsPlugin.tormentTestSummary();
		System.out.println("torment-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("styles=true")
			&& out.contains("region=true")
			&& out.contains("spawns=true")
			&& out.contains("messages=true")
			&& out.contains("constants=true")
			&& out.contains("gear=true:2/3:Lump, Slice:Shard finished=3/3:Dragon platebody:Complete")
			&& out.contains("merge=true")
			&& out.contains("alive=true:Melee:Magic:Active:Prayer: 43/43")
			&& out.contains("weaken=true:Down:false")
			&& out.contains("regain=true:Active")
			&& out.contains("flash=Active")
			&& out.contains("switch=Magic:Magic")
			&& out.contains("groupB=Melee:Melee")
			&& out.contains("drain=true:Prayer draining: 40/43:false:Prayer: 40/43")
			&& out.contains("low=true:Low prayer: 8/43")
			&& out.contains("rise=Prayer: 20/43")
			&& out.contains("other=true")
			&& out.contains("away=false:0:-1:Unknown:Unknown:Unknown")
			&& out.contains("reset=false:0:-1:Unknown:Unknown:Unknown"),
			"the Tormented Demons data, gear or state is wrong");
		final java.io.File file = new java.io.File("9lite-torment-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.torment.TormentedDemonsConfig config =
			configManager.getConfig(net.runelite.client.plugins.torment.TormentedDemonsConfig.class);
		expect(config.showOverlay() && config.showGear() && config.showShield()
			&& config.showPrayer(), "the Tormented Demons settings are not on by default");
		file.delete();
	}

	private static void dagannothTest() {
		final String out = net.runelite.client.plugins.dagannoth.DagannothKingsPlugin.dagannothTestSummary();
		System.out.println("dagannoth-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("styles=true")
			&& out.contains("region=true")
			&& out.contains("spawns=true")
			&& out.contains("constants=true")
			&& out.contains("time=true")
			&& out.contains("messages=true:SUPREME:4,PRIME:0,REX:2147483647,REX:12")
			&& out.contains("gear=true:2/4:Berserker, Seers:Archers, Warrior")
			&& out.contains("merge=true")
			&& out.contains("alive=true:3:Alive:Alive:Alive:West (2907, 4440):North (2910, 4457):East (2923, 4443)")
			&& out.contains("moved=West (2900, 4450)")
			&& out.contains("kill=true:2:Respawn 0:36:Alive:Alive")
			&& out.contains("dying=Respawn 0:36:Alive:Alive:Respawn 0:35:Alive:Alive:Due")
			&& out.contains("returned=3:Alive:Alive:Alive")
			&& out.contains("blip=Alive:Alive:Alive")
			&& out.contains("missing=Alive:Respawn 0:36:Alive")
			&& out.contains("other=true")
			&& out.contains("away=false:0:Away:Away:Away:West (2907, 4440):North (2910, 4457):East (2923, 4443)")
			&& out.contains("reenter=Away:Away:Away")
			&& out.contains("reset=false:0:Away:Away:Away"),
			"the Dagannoth Kings data, parser, gear or state is wrong");
		final java.io.File file = new java.io.File("9lite-dagannoth-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.dagannoth.DagannothKingsConfig config =
			configManager.getConfig(net.runelite.client.plugins.dagannoth.DagannothKingsConfig.class);
		expect(config.showOverlay() && config.showRespawns() && config.showPositions()
			&& config.showGear(), "the Dagannoth Kings settings are not on by default");
		file.delete();
	}

	private static void kalphiteQueenTest() {
		final String out = net.runelite.client.plugins.kalphitequeen.KalphiteQueenPlugin.kalphiteQueenTestSummary();
		System.out.println("kalphite-queen-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("protect=true")
			&& out.contains("region=true")
			&& out.contains("spawns=true")
			&& out.contains("constants=true")
			&& out.contains("time=true")
			&& out.contains("messages=true:5,0,2147483647,12")
			&& out.contains("gear=true")
			&& out.contains("merge=true")
			&& out.contains("phaseOne=Phase one:Alive")
			&& out.contains("phaseTwo=Phase two:Alive")
			&& out.contains("blip=Phase two:Alive")
			&& out.contains("kill=Respawn 0:27:Away:Respawn 0:15:Due:Alive:Phase one")
			&& out.contains("transform=Away:false:Phase two:Alive")
			&& out.contains("msg=true:Respawn 0:27:Away:Respawn 0:27:Respawn 0:25:Due:Alive:Phase one")
			&& out.contains("other=true")
			&& out.contains("away=false:Respawn 0:26:true")
			&& out.contains("reenter=Alive:Phase one:false")
			&& out.contains("reset=false:Away:Away:false"),
			"the Kalphite Queen data, parser, gear or state is wrong");
		final java.io.File file = new java.io.File("9lite-kalphite-queen-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.kalphitequeen.KalphiteQueenConfig config =
			configManager.getConfig(net.runelite.client.plugins.kalphitequeen.KalphiteQueenConfig.class);
		expect(config.showOverlay() && config.showPhase() && config.showRespawn()
			&& config.showGear(), "the Kalphite Queen settings are not on by default");
		file.delete();
	}

	private static void pestControlTest() {
		final String out = net.runelite.client.plugins.pestcontrol.PestControlPlugin.pestControlTestSummary();
		System.out.println("pest-control-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("constants=true")
			&& out.contains("messages=true:0,1,2,3")
			&& out.contains("health=true:250,0,200")
			&& out.contains("partialHealth=true")
			&& out.contains("timer=true:20,1,0")
			&& out.contains("mask=true")
			&& out.contains("gear=true:4,2,0")
			&& out.contains("merge=true")
			&& out.contains("enter=true:4:5:20 min:200,200,200,200:up,up,up,up")
			&& out.contains("shield=true:true:4:5:20 min:200,200,200,200:open,up,up,up")
			&& out.contains("damage=true:3:2:19 min:120,0,200,200:open,up,up,up")
			&& out.contains("allDead=true:0:0:1 min:0,0,0,0:open,up,up,up")
			&& out.contains("partial=true:4:0:20 min:200,-1,-1,-1:up,up,up,up")
			&& out.contains("stale=true:4:2:18 min:200,200,200,200:up,up,up,up")
			&& out.contains("leave=false:0:0:-:-1,-1,-1,-1:up,up,up,up")
			&& out.contains("reenter=true:4:4:20 min:250,250,250,250:up,up,up,up")
			&& out.contains("resets=true")
			&& out.contains("shutdown=true"),
			"the Pest Control data, parser, gear or state is wrong");
		final java.io.File file = new java.io.File("9lite-pest-control-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.pestcontrol.PestControlConfig config =
			configManager.getConfig(net.runelite.client.plugins.pestcontrol.PestControlConfig.class);
		expect(config.showOverlay() && config.showPortals() && config.showSpinners()
			&& config.showTimer() && config.showGear(),
			"the Pest Control settings are not on by default");
		file.delete();
	}

	private static void mageTrainingTest() {
		final String out = net.runelite.client.plugins.magetraining.MageTrainingPlugin.mageTrainingTestSummary();
		System.out.println("mage-training-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("roomMap=true")
			&& out.contains("rewards=true")
			&& out.contains("points=true:0,250,1200,2147483647")
			&& out.contains("hat=true:105,200,1200,50")
			&& out.contains("gear=true:5,7,2,0")
			&& out.contains("merge=true")
			&& out.contains("next=true:Infinity boots:82:85:Infinity gloves:515")
			&& out.contains("initial=true")
			&& out.contains("states=room=2 points=-1,-1,1200,-1:room=1 points=-1,200,1200,-1:room=-1 points=105,200,1200,50:room=-1 points=130,200,1250,50:room=3 points=130,200,1250,75:room=-1 points=130,200,1250,75")
			&& out.contains("hatState=room=-1 points=105,200,1200,50")
			&& out.contains("tele=room=0 points=105,-1,-1,-1:room=-1 points=105,-1,-1,-1")
			&& out.contains("resets=true")
			&& out.contains("shutdown=true"),
			"the Mage Training Arena data, parser, gear or state is wrong");
		final java.io.File file = new java.io.File("9lite-mage-training-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.magetraining.MageTrainingConfig config =
			configManager.getConfig(net.runelite.client.plugins.magetraining.MageTrainingConfig.class);
		expect(config.showOverlay() && config.showPoints() && config.showRewards()
			&& config.showGear(), "the Mage Training Arena settings are not on by default");
		file.delete();
	}

	private static void warriorsGuildTest() {
		final String out = net.runelite.client.plugins.warriorsguild.WarriorsGuildPlugin
			.warriorsGuildTestSummary();
		System.out.println("warriors-guild-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("areas=true")
			&& out.contains("waves=true")
			&& out.contains("defenders=true")
			&& out.contains("setRules=true")
			&& out.contains("defenderRules=true")
			&& out.contains("claim=true:0,250,2147483647")
			&& out.contains("claimTag=true:1250")
			&& out.contains("containers=true")
			&& out.contains("initial=true")
			&& out.contains("states=area=ANIMATION_ROOM wave=6 next=6 tokens=120,50,-1 defs=0 nextDef=0 ready=64 pieces=0,0,0,0,0,0,3"
				+ ":area=ANIMATION_ROOM wave=6 next=6 tokens=120,50,25 defs=0 nextDef=0 ready=64 pieces=0,0,0,0,0,0,3"
				+ ":area=ANIMATION_ROOM wave=6 next=6 tokens=145,50,0 defs=0 nextDef=0 ready=64 pieces=0,0,0,0,0,0,3"
				+ ":area=ANIMATION_ROOM wave=6 next=0 tokens=145,50,0 defs=65 nextDef=1 ready=65 pieces=3,0,0,0,0,0,3"
				+ ":area=ANIMATION_ROOM wave=0 next=0 tokens=145,50,0 defs=65 nextDef=6 ready=65 pieces=3,0,0,0,0,0,3"
				+ ":area=AWAY wave=-1 next=-1 tokens=145,50,0 defs=65 nextDef=6 ready=0 pieces=0,0,0,0,0,0,0")
			&& out.contains("resets=true")
			&& out.contains("shutdown=true"),
			"the Warriors' Guild data, parser, defender or state is wrong");
		final java.io.File file = new java.io.File("9lite-warriors-guild-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.warriorsguild.WarriorsGuildConfig config =
			configManager.getConfig(net.runelite.client.plugins.warriorsguild.WarriorsGuildConfig.class);
		expect(config.showOverlay() && config.showTokens() && config.showWave()
			&& config.showDefenders(), "the Warriors' Guild settings are not on by default");
		file.delete();
	}

	private static void kbdMithrilTest() {
		final String out = net.runelite.client.plugins.kbdmithril.KbdMithrilPlugin
			.kbdMithrilTestSummary();
		System.out.println("kbd-mithril-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("areas=true")
			&& out.contains("dragons=true")
			&& out.contains("gear=true")
			&& out.contains("chances=true:5000,10000,32000,1/5,000,1/32,000")
			&& out.contains("containers=true")
			&& out.contains("initial=true")
			&& out.contains("states=area=KBD_LAIR kbd=true mithril=0 visage=1 helm=0"
				+ ":area=KBD_LAIR kbd=true mithril=0 visage=1 helm=1"
				+ ":area=ANCIENT_CAVERN kbd=false mithril=2 visage=1 helm=2"
				+ ":area=AWAY kbd=false mithril=0 visage=1 helm=2")
			&& out.contains("resets=true")
			&& out.contains("shutdown=true"),
			"the KBD / Mithril dragon data, odds or state is wrong");
		final java.io.File file = new java.io.File("9lite-kbd-mithril-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.kbdmithril.KbdMithrilConfig config =
			configManager.getConfig(net.runelite.client.plugins.kbdmithril.KbdMithrilConfig.class);
		expect(config.showOverlay() && config.showItems() && config.showOdds()
			&& config.showPresence(), "the KBD / Mithril dragon settings are not on by default");
		file.delete();
	}

	private static void attackStylesTest() {
		final String out = net.runelite.client.plugins.attackstyles.AttackStylesPlugin
			.attackStylesTestSummary();
		System.out.println("attack-styles-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("table=true:rows=788")
			&& out.contains("parser=true:rows=2")
			&& out.contains("styles=true")
			&& out.contains("warnings=true")
			&& out.contains("initial=true")
			&& out.contains("states=style=CONTROLLED warned=false changedWarned=false"
				+ ":style=DEFENSIVE warned=true changedWarned=true"
				+ ":style=DEFENSIVE_CAST warned=true changedWarned=true"
				+ ":style=LONG_RANGE warned=true changedWarned=true"
				+ ":style=LONG_RANGE warned=false changedWarned=false"
				+ ":style=RAPID warned=false changedWarned=false")
			&& out.contains("resets=true")
			&& out.contains("shutdown=true"),
			"the Attack Styles weapon table, parser, rules or state is wrong");
		final java.io.File file = new java.io.File("9lite-attack-styles-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.attackstyles.AttackStylesConfig config =
			configManager.getConfig(net.runelite.client.plugins.attackstyles.AttackStylesConfig.class);
		expect(config.alwaysShowStyle() && !config.warnForDefence()
			&& !config.warnForAttack() && !config.warnForStrength()
			&& !config.warnForRanged() && !config.warnForMagic()
			&& config.showChatWarnings(),
			"the Attack Styles settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void fpsControlTest() {
		final String out = net.runelite.client.plugins.fpscontrol.FpsControlPlugin
			.fpsControlTestSummary();
		System.out.println("fps-control-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("labels=true")
			&& out.contains("colors=true")
			&& out.contains("initial=true")
			&& out.contains("applied=true")
			&& out.contains("clamped=true")
			&& out.contains("restored=true"),
			"the FPS Control bounds, colours, limits or restore state is wrong");
		final java.io.File file = new java.io.File("9lite-fps-control-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.fpscontrol.FpsControlConfig config =
			configManager.getConfig(net.runelite.client.plugins.fpscontrol.FpsControlConfig.class);
		expect(!config.limitFps() && config.maxFps() == 50
			&& !config.limitFpsUnfocused() && config.maxFpsUnfocused() == 50
			&& config.drawFps(),
			"the FPS Control settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void inventoryGridTest() {
		final String out = net.runelite.client.plugins.inventorygrid.InventoryGridPlugin
			.inventoryGridTestSummary();
		System.out.println("inventory-grid-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("initial=true")
			&& out.contains("gate=true")
			&& out.contains("supported=true")
			&& out.contains("colors=true")
			&& out.contains("resets=true"),
			"the Inventory Grid interfaces, drag state, colours or resets are wrong");
		final java.io.File file = new java.io.File("9lite-inventory-grid-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.inventorygrid.InventoryGridConfig config =
			configManager.getConfig(net.runelite.client.plugins.inventorygrid.InventoryGridConfig.class);
		expect(config.showItem() && config.showGrid() && config.showHighlight()
			&& new java.awt.Color(255, 255, 255, 45).equals(config.gridColor())
			&& new java.awt.Color(0, 255, 0, 45).equals(config.highlightColor()),
			"the Inventory Grid settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void mouseTooltipsTest() {
		final String out = net.runelite.client.plugins.mousehighlight.MouseHighlightPlugin
			.mouseTooltipsTestSummary();
		System.out.println("mouse-tooltips-test " + out);
		expect(out.contains("ids=true")
			&& out.contains("clean=true")
			&& out.contains("trivial=true")
			&& out.contains("menuGate=true")
			&& out.contains("interfaceGate=true")
			&& out.contains("nativeGate=true")
			&& out.contains("sampleGate=true")
			&& out.contains("resets=true"),
			"the Mouse Tooltips menu rules, interface gates, cleaning or resets are wrong");
		expect(net.runelite.client.plugins.mousehighlight.MouseHighlightPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Mouse Tooltips must be on by default, like RuneLite");
		final java.io.File file = new java.io.File("9lite-mouse-tooltips-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.mousehighlight.MouseHighlightConfig config =
			configManager.getConfig(net.runelite.client.plugins.mousehighlight.MouseHighlightConfig.class);
		expect(config.uiTooltip() && config.chatboxTooltip()
			&& !config.disableSpellbooktooltip(),
			"the Mouse Tooltips settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void timestampTest() {
		final String out = net.runelite.client.plugins.timestamp.TimestampPlugin
			.timestampTestSummary();
		System.out.println("timestamp-test " + out);
		expect(out.contains("format=true")
			&& out.contains("fallback=true")
			&& out.contains("wrap=true")
			&& out.contains("prefix=true")
			&& out.contains("select=true")
			&& out.contains("lifecycle=true")
			&& out.contains("resets=true"),
			"the Chat Timestamps format, fallback, colour or lifecycle rules are wrong");
		expect(!net.runelite.client.plugins.timestamp.TimestampPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Chat Timestamps must be off by default, like RuneLite");

		final java.io.File file = new java.io.File("9lite-timestamp-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.timestamp.TimestampConfig config =
			configManager.getConfig(net.runelite.client.plugins.timestamp.TimestampConfig.class);
		expect(config.opaqueTimestamp() == null && config.transparentTimestamp() == null
				&& "[HH:mm]".equals(config.timestampFormat()),
			"the Chat Timestamps settings do not match the RuneLite defaults");

		configManager.setConfiguration("timestamp", "format", "[yyyy]");
		final String year = new java.text.SimpleDateFormat("[yyyy]").format(new java.util.Date());
		final long now = System.currentTimeMillis() / 1000L;
		final net.runelite.client.plugins.timestamp.TimestampPlugin plugin =
			new net.runelite.client.plugins.timestamp.TimestampPlugin(configManager);
		plugin.startUp();
		final String plainPrefix = net.runelite.client.plugins.lite.LiteChatTimestamps
			.prefix(0, null, "hello", now);
		expect((year + " ").equals(plainPrefix),
			"the timestamp prefix does not use the configured format: " + plainPrefix);
		configManager.setConfiguration("timestamp", "opaqueTimestamp", java.awt.Color.RED);
		final String colourPrefix = net.runelite.client.plugins.lite.LiteChatTimestamps
			.prefix(0, null, "hello", now);
		expect(("<col=ff0000>" + year + "</col> ").equals(colourPrefix),
			"the opaque timestamp colour tag is wrong: " + colourPrefix);

		configManager.setConfiguration("timestamp", "format", "[yyyyq]");
		plugin.shutDown();
		plugin.startUp();
		final String badFormat = net.runelite.client.plugins.lite.LiteChatTimestamps
			.prefix(0, null, "hello", now);
		expect(badFormat.matches("^<col=ff0000>\\[\\d{2}:\\d{2}\\]</col> $")
				|| badFormat.matches("^\\[\\d{2}:\\d{2}\\] $"),
			"an invalid timestamp format did not fall back to [HH:mm]: " + badFormat);

		configManager.setConfiguration("timestamp", "format", "[yyyy]");
		plugin.shutDown();
		plugin.startUp();
		for (int i = 0; i < 100; i++) {
			rt4.Chat.messages[i] = null;
			rt4.Chat.names[i] = null;
			rt4.Chat.clans[i] = null;
			rt4.Chat.times[i] = 0L;
			rt4.Chat.types[i] = 0;
		}
		rt4.Chat.size = 0;
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public String chatTimestamp(int type, String name, String message, long epochSeconds) {
				final String prefix = net.runelite.client.plugins.lite.LiteChatTimestamps
					.prefix(type, name, message, epochSeconds);
				return prefix == null || prefix.isEmpty() ? null : prefix;
			}
		});
		rt4.Chat.add(rt4.JagString.of("Bob"), 1, rt4.JagString.of("hello"));
		rt4.Chat.add(null, 0, rt4.JagString.of("You get some logs."));
		final String prefix = "<col=ff0000>" + year + "</col> ";
		expect(rt4.Chat.names[1] != null && "Bob".equals(rt4.Chat.names[1].toString())
				&& "hello".equals(rt4.Chat.messages[1].toString())
				&& rt4.Chat.times[1] > 0L && rt4.Chat.times[0] > 0L,
			"Chat.add changed the stored chat line or its time");
		expect(rt4.Chat.displayName(1) != null
				&& (prefix + "Bob").equals(rt4.Chat.displayName(1).toString())
				&& "hello".equals(rt4.Chat.displayMessage(1).toString())
				&& rt4.Chat.displayName(0) == null
				&& (prefix + "You get some logs.").equals(rt4.Chat.displayMessage(0).toString()),
			"the chatbox timestamp was placed on the wrong part of the line");
		plugin.shutDown();
		expect(net.runelite.client.plugins.lite.LiteChatTimestamps.prefix(0, null, "hello", now) == null,
			"stopping Chat Timestamps left its formatter registered");
		expect("Bob".equals(rt4.Chat.displayName(1).toString())
				&& "You get some logs.".equals(rt4.Chat.displayMessage(0).toString()),
			"stopping Chat Timestamps did not remove timestamps from existing chat lines");
		rt4.LiteHooks.setListener(null);
		for (int i = 0; i < 100; i++) {
			rt4.Chat.messages[i] = null;
			rt4.Chat.names[i] = null;
			rt4.Chat.clans[i] = null;
			rt4.Chat.times[i] = 0L;
			rt4.Chat.types[i] = 0;
		}
		rt4.Chat.size = 0;
		file.delete();
	}

	private static void examineTest() {
		final String out = net.runelite.client.plugins.examine.ExaminePlugin.examineTestSummary();
		System.out.println("examine-test " + out);
		expect(out.contains("single=true") && out.contains("stack=true") && out.contains("none=true")
				&& out.contains("ge=true") && out.contains("alch=true") && out.contains("clamped=true")
				&& out.contains("pending=true"),
			"the Examine price line or menu classification is wrong: " + out);
		expect(net.runelite.client.plugins.examine.ExaminePlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Examine must be on by default, like RuneLite");

		for (int i = 0; i < 100; i++) {
			rt4.Chat.messages[i] = null;
			rt4.Chat.names[i] = null;
			rt4.Chat.clans[i] = null;
			rt4.Chat.times[i] = 0L;
			rt4.Chat.types[i] = 0;
		}
		rt4.Chat.size = 0;
		final rt4.ObjType bar = new rt4.ObjType();
		bar.cost = 100;
		bar.name = rt4.JagString.of("Bronze bar");
		rt4.ObjTypeList.types.put(bar, 2349L);
		final java.io.File file = new java.io.File("9lite-examine-test.json");
		file.delete();
		final net.runelite.client.plugins.examine.ExaminePlugin plugin =
			new net.runelite.client.plugins.examine.ExaminePlugin();
		rt4.LiteHooks.setListener(new rt4.LiteHooks.Listener() {
			@Override
			public void chatMessage(int type, String name, String message, String sender) {
				plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
					net.runelite.api.ChatMessageType.of(type), name, message, sender, 0));
			}
		});
		try {
			plugin.startUp();
			final net.runelite.client.rt4.Rt4MenuEntry groundEntry =
				new net.runelite.client.rt4.Rt4MenuEntry("Examine", "Bronze bar", 2349,
					net.runelite.api.MenuAction.EXAMINE_ITEM_GROUND, 0, 0);
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(groundEntry));
			// A different chat type must not consume the pending examine.
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.PUBLICCHAT, "Bob", "hello", null, 0));
			expect(rt4.Chat.size == 0, "Examine answered a different chat type");
			// 2009scape sends the examine reply as a game message (type 0).
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.GAMEMESSAGE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 1 && rt4.Chat.types[0] == 0
					&& rt4.Chat.messages[0] != null
					&& rt4.Chat.messages[0].toString().contains("Price of ")
					&& rt4.Chat.messages[0].toString().contains("Bronze bar")
					&& rt4.Chat.messages[0].toString().contains("HA value")
					&& rt4.Chat.messages[0].toString().contains("<col=0000ff>60</col>"),
				"Examine did not add the price line as a game message: "
					+ (rt4.Chat.size == 0 ? "<empty>" : rt4.Chat.messages[0]));
			// A second response with nothing queued must not add another line.
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.ITEM_EXAMINE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 1, "Examine answered an examine with no pending click");

			// Two clicks in a row: the plugin's own added line must not consume
			// the second pending examine.
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(groundEntry));
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(groundEntry));
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.ITEM_EXAMINE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 2, "Examine lost the second queued examine: size=" + rt4.Chat.size);
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.ITEM_EXAMINE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 3, "Examine did not answer the second queued examine: size=" + rt4.Chat.size);

			// Coins are skipped, like RuneLite.
			final net.runelite.client.rt4.Rt4MenuEntry coinsEntry =
				new net.runelite.client.rt4.Rt4MenuEntry("Examine", "Coins", 995,
					net.runelite.api.MenuAction.EXAMINE_ITEM_GROUND, 0, 0);
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(coinsEntry));
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.GAMEMESSAGE, null, "They're coins.", null, 0));
			expect(rt4.Chat.size == 3, "Examine added a price line for coins");

			// A game state change clears a pending examine.
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(groundEntry));
			final net.runelite.api.events.GameStateChanged state =
				new net.runelite.api.events.GameStateChanged();
			state.setGameState(net.runelite.api.GameState.LOGIN_SCREEN);
			plugin.onGameStateChanged(state);
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.GAMEMESSAGE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 3, "a game state change did not clear the pending examine");

			// Shutdown clears the pending examine too.
			plugin.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(groundEntry));
			plugin.shutDown();
			plugin.onChatMessage(new net.runelite.api.events.ChatMessage(null,
				net.runelite.api.ChatMessageType.GAMEMESSAGE, null, "It's a bronze bar.", null, 0));
			expect(rt4.Chat.size == 3, "stopping Examine did not clear the pending examine");
			plugin.startUp();
			plugin.shutDown();
		} finally {
			rt4.LiteHooks.setListener(null);
			rt4.ObjTypeList.types.remove(2349L);
			file.delete();
			for (int i = 0; i < 100; i++) {
				rt4.Chat.messages[i] = null;
				rt4.Chat.names[i] = null;
				rt4.Chat.clans[i] = null;
				rt4.Chat.times[i] = 0L;
				rt4.Chat.types[i] = 0;
			}
			rt4.Chat.size = 0;
		}
		System.out.println("examine-test lines=ok");
	}

	private static void chatHistoryTest() {
		final String out = net.runelite.client.plugins.chathistory.ChatHistoryPlugin
			.chatHistoryTestSummary();
		System.out.println("chat-history-test " + out);
		expect(out.contains("types=true") && out.contains("welcome=true") && out.contains("cap=true")
				&& out.contains("replay=true") && out.contains("queueClear=true")
				&& out.contains("clear=true") && out.contains("labels=true")
				&& out.contains("raw=true"),
			"the Chat History retention, clear or menu rules are wrong: " + out);
		expect(net.runelite.client.plugins.chathistory.ChatHistoryPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Chat History must be on by default, like RuneLite");

		final java.io.File file = new java.io.File("9lite-chat-history-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.chathistory.ChatHistoryConfig config =
			configManager.getConfig(net.runelite.client.plugins.chathistory.ChatHistoryConfig.class);
		expect(config.retainChatHistory() && config.pmTargetCycling() && config.copyToClipboard()
				&& config.clearHistory(),
			"the Chat History settings do not match the RuneLite defaults");

		final net.runelite.client.eventbus.EventBus eventBus =
			new net.runelite.client.eventbus.EventBus();
		configManager.setEventBus(eventBus);
		final net.runelite.client.plugins.overlay.OverlayLayer overlayLayer =
			new net.runelite.client.plugins.overlay.OverlayLayer();
		final net.runelite.client.plugins.chathistory.ChatHistoryPlugin plugin =
			new net.runelite.client.plugins.chathistory.ChatHistoryPlugin(configManager, overlayLayer);
		net.runelite.client.plugins.chathistory.ChatHistoryPlugin.resetChatStateForTest();
		plugin.startUp();
		eventBus.register(plugin);
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.PUBLICCHAT, "Alice", "hello history", "", 1700000200));
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.PRIVATECHAT, "Bob", "private history", "", 1700000201));
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", "not retained", "", 1700000202));
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.PRIVATECHATOUT, "Alice", "sent history", "", 1700000203));
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", "Welcome to 2009scape.", "", 1700000204));
		expect(rt4.Chat.size == 3 && rt4.Chat.types[0] == 6 && rt4.Chat.types[1] == 3
				&& rt4.Chat.types[2] == 2
				&& "sent history".equals(rt4.Chat.messages[0].toString())
				&& "Alice".equals(rt4.Chat.names[0].toString())
				&& "private history".equals(rt4.Chat.messages[1].toString())
				&& rt4.Chat.times[2] == 1700000200L
				&& "Bob".equals(rt4.Chat.lastPrivateSender),
			"Chat History did not retain and replay the login chat in order");
		eventBus.post(chatEvent(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", "Welcome to 2009scape.", "", 1700000205));
		expect(rt4.Chat.size == 6,
			"a second welcome message did not replay the saved lines again, like RuneLite");
		plugin.menuEntryClicked(net.runelite.client.plugins.chathistory.ChatHistoryPlugin
			.clearMenuIndex(net.runelite.client.plugins.chathistory.ChatHistoryPlugin.ChatTab.PUBLIC));
		expect(rt4.Chat.size == 4,
			"the Clear history menu row did not remove the public lines");
		plugin.menuEntryClicked(net.runelite.client.plugins.chathistory.ChatHistoryPlugin
			.clearMenuIndex(net.runelite.client.plugins.chathistory.ChatHistoryPlugin.ChatTab.ALL));
		expect(rt4.Chat.size == 0, "Clear history on the All tab did not empty the chat");
		eventBus.unregister(plugin);
		plugin.shutDown();
		net.runelite.client.plugins.chathistory.ChatHistoryPlugin.resetChatStateForTest();
		file.delete();
	}

	private static net.runelite.api.events.ChatMessage chatEvent(
			net.runelite.api.ChatMessageType type, String name, String message, String sender, int timestamp) {
		final net.runelite.client.rt4.Rt4MessageNode node =
			new net.runelite.client.rt4.Rt4MessageNode(type, name, sender, message, timestamp);
		return new net.runelite.api.events.ChatMessage(node, type, name, message, sender, timestamp);
	}

	private static void cookingTest() {
		final String out = net.runelite.client.plugins.cooking.CookingPlugin
			.cookingTestSummary();
		System.out.println("cooking-test " + out);
		expect(out.contains("messages=true") && out.contains("lines=true")
				&& out.contains("rateCached=true")
				&& out.contains("title=true") && out.contains("animations=true")
				&& out.contains("timeout=true") && out.contains("ferment=true")
				&& out.contains("wine=true"),
			"the Cooking message counts, panel lines, animation, timeout, ferment or wine timer are wrong: " + out);
		expect(net.runelite.client.plugins.cooking.CookingPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Cooking must be on by default, like RuneLite");
		final java.io.File file = new java.io.File("9lite-cooking-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.cooking.CookingConfig config =
			configManager.getConfig(net.runelite.client.plugins.cooking.CookingConfig.class);
		expect(config.statTimeout() == 5 && config.fermentTimer(),
			"the Cooking settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void ammoTest() {
		final String out = net.runelite.client.plugins.ammo.AmmoPlugin
			.ammoTestSummary();
		System.out.println("ammo-test " + out);
		expect(out.contains("weapon=true") && out.contains("format=true")
				&& out.contains("ammo=true") && out.contains("removed=true")
				&& out.contains("shutdown=true") && out.contains("defaults=true"),
			"the Ammo counter selection, formatting or shutdown is wrong: " + out);
		expect(!net.runelite.client.plugins.ammo.AmmoPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Ammo must be off by default, like RuneLite");
	}

	private static void implingsTest() {
		final String out = net.runelite.client.plugins.implings.ImplingsPlugin
			.implingsTestSummary();
		System.out.println("implings-test " + out);
		expect(out.contains("ids=true") && out.contains("names=true")
				&& out.contains("defaults=true") && out.contains("colors=true")
				&& out.contains("modes=true") && out.contains("primed=true")
				&& out.contains("notify=true") && out.contains("reset=true"),
			"the Implings mapping, defaults, modes, priming or notification is wrong: " + out);
		expect(net.runelite.client.plugins.implings.ImplingsPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Implings must be on by default, like RuneLite");
	}

	private static void randomEventsTest() {
		final String out = net.runelite.client.plugins.randomevents.RandomEventPlugin
			.randomEventsTestSummary();
		System.out.println("random-events-test " + out);
		expect(out.contains("ids=true") && out.contains("names=true")
				&& out.contains("defaults=true") && out.contains("options=true")
				&& out.contains("notifyAll=true") && out.contains("specific=true")
				&& out.contains("interaction=true") && out.contains("menu=true")
				&& out.contains("debounce=true") && out.contains("notify=true"),
			"the Random Events mapping, defaults, selection, menu filter or notification is wrong: " + out);
		expect(!net.runelite.client.plugins.randomevents.RandomEventPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Random Events must be off by default, like RuneLite");
	}

	private static void itemPricesTest() {
		final String out = net.runelite.client.plugins.itemprices.ItemPricesPlugin
			.itemPricesTestSummary();
		System.out.println("item-prices-test " + out);
		expect(out.contains("defaults=true") && out.contains("rows=true")
				&& out.contains("noted=true") && out.contains("ea=true")
				&& out.contains("haOnly=true") && out.contains("profit=true")
				&& out.contains("zero=true") && out.contains("coins=true")
				&& out.contains("inventory=true") && out.contains("placement=true"),
			"the Item Prices options, rows, coins, visibility or placement is wrong: " + out);
		expect(!net.runelite.client.plugins.itemprices.ItemPricesPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Item Prices must be off by default, like RuneLite");
	}

	private static void virtualLevelsTest() {
		final String out = net.runelite.client.plugins.virtuallevels.VirtualLevelsPlugin
			.virtualLevelsTestSummary();
		System.out.println("virtual-levels-test " + out);
		expect(out.contains("defaults=true") && out.contains("formula=true")
				&& out.contains("off=true") && out.contains("enabled=true")
				&& out.contains("level=true") && out.contains("total=true")
				&& out.contains("totalOff=true") && out.contains("refresh=true")
				&& out.contains("stopped=true") && out.contains("configApplied=true"),
			"the Virtual Levels defaults, level formula, total option or refresh is wrong: " + out);
		expect(!net.runelite.client.plugins.virtuallevels.VirtualLevelsPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Virtual Levels must be off by default, like RuneLite");
	}

	private static void reportButtonTest() {
		final String out = net.runelite.client.plugins.reportbutton.ReportButtonPlugin
			.reportButtonTestSummary();
		System.out.println("report-button-test " + out);
		expect(out.contains("labels=true") && out.contains("formats=true")
				&& out.contains("date=true") && out.contains("login=true")
				&& out.contains("idle=true") && out.contains("zones=true")
				&& out.contains("component=true"),
			"the Report Button time formats, labels or component text are wrong: " + out);
		expect(net.runelite.client.plugins.reportbutton.ReportButtonPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Report Button must be on by default, like RuneLite");
		final java.io.File file = new java.io.File("9lite-report-button-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.reportbutton.ReportButtonConfig config =
			configManager.getConfig(net.runelite.client.plugins.reportbutton.ReportButtonConfig.class);
		expect(config.time() == net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeStyle.LOGIN_TIME
				&& config.switchTimeFormat() == net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeFormat.TIME_12H,
			"the Report Button settings do not match the RuneLite defaults");
		configManager.setConfiguration(net.runelite.client.plugins.reportbutton.ReportButtonConfig.GROUP,
			"time", net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeStyle.UTC);
		configManager.setConfiguration(net.runelite.client.plugins.reportbutton.ReportButtonConfig.GROUP,
			"switchTimeFormat", net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeFormat.TIME_24H);
		final net.runelite.client.plugins.reportbutton.ReportButtonConfig changed =
			configManager.getConfig(net.runelite.client.plugins.reportbutton.ReportButtonConfig.class);
		expect(changed.time() == net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeStyle.UTC
				&& changed.switchTimeFormat() == net.runelite.client.plugins.reportbutton.ReportButtonConfig.TimeFormat.TIME_24H,
			"the Report Button enum settings did not round-trip");
		file.delete();
	}

	private static void smeltingTest() {
		final String out = net.runelite.client.plugins.smelting.SmeltingPlugin
			.smeltingTestSummary();
		System.out.println("smelting-test " + out);
		expect(out.contains("bars=true") && out.contains("cannonballs=true")
				&& out.contains("lines=true") && out.contains("rateCached=true") && out.contains("title=true")
				&& out.contains("animations=true") && out.contains("timeout=true"),
			"the Smelting message counts, panel lines, animation or timeout are wrong: " + out);
		expect(net.runelite.client.plugins.smelting.SmeltingPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Smelting must be on by default, like RuneLite");
		final java.io.File file = new java.io.File("9lite-smelting-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.smelting.SmeltingConfig config =
			configManager.getConfig(net.runelite.client.plugins.smelting.SmeltingConfig.class);
		expect(config.statTimeout() == 5,
			"the Smelting settings do not match the RuneLite defaults");
		file.delete();
	}

	private static void agilityTest() {
		final net.runelite.client.plugins.agility.AgilityCourse gnome =
			net.runelite.client.plugins.agility.AgilityCourse.forObstacle(2295);
		final net.runelite.client.plugins.agility.AgilityCourse barbarian =
			net.runelite.client.plugins.agility.AgilityCourse.forObstacle(2282);
		final net.runelite.client.plugins.agility.AgilityCourse wilderness =
			net.runelite.client.plugins.agility.AgilityCourse.forObstacle(2288);
		expect(gnome == net.runelite.client.plugins.agility.AgilityCourse.GNOME_STRONGHOLD
				&& barbarian == net.runelite.client.plugins.agility.AgilityCourse.BARBARIAN_OUTPOST
				&& wilderness == net.runelite.client.plugins.agility.AgilityCourse.WILDERNESS,
				"the three courses were not found by their obstacles");
		expect(java.util.Arrays.equals(gnome.nextObstacleIds(2295), new int[]{2285})
				&& java.util.Arrays.equals(gnome.nextObstacleIds(2312), new int[]{2314, 2315})
				&& java.util.Arrays.equals(gnome.nextObstacleIds(2286), new int[]{4058, 154})
				&& java.util.Arrays.equals(gnome.nextObstacleIds(4058), new int[]{2295})
				&& java.util.Arrays.equals(gnome.nextObstacleIds(154), new int[]{2295})
				&& gnome.isLastObstacle(4058) && gnome.isLastObstacle(154) && !gnome.isLastObstacle(2286),
				"the Gnome Stronghold obstacle order is wrong");
		expect(java.util.Arrays.equals(barbarian.nextObstacleIds(2302), new int[]{1948})
				&& java.util.Arrays.equals(barbarian.nextObstacleIds(1948), new int[]{2282})
				&& barbarian.isLastObstacle(1948) && !barbarian.isLastObstacle(2302),
				"the Barbarian Outpost obstacle order is wrong");
		expect(java.util.Arrays.equals(wilderness.nextObstacleIds(2288), new int[]{2283})
				&& java.util.Arrays.equals(wilderness.nextObstacleIds(37704), new int[]{2297})
				&& java.util.Arrays.equals(wilderness.nextObstacleIds(2328), new int[]{2288})
				&& wilderness.isLastObstacle(2328) && !wilderness.isLastObstacle(2297),
				"the Wilderness obstacle order is wrong");
		// Shortcuts and the course doors are not course obstacles.
		expect(net.runelite.client.plugins.agility.AgilityCourse.forObstacle(1276) == null
				&& net.runelite.client.plugins.agility.AgilityCourse.forObstacle(2115) == null
				&& net.runelite.client.plugins.agility.AgilityCourse.forObstacle(2307) == null,
				"a non-course object was taken as a course obstacle");
		final java.io.File file = new java.io.File("9lite-agility-test.json");
		file.delete();
		final net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		final net.runelite.client.plugins.agility.AgilityConfig config =
			configManager.getConfig(net.runelite.client.plugins.agility.AgilityConfig.class);
		expect(config.highlightNextObstacle() && java.awt.Color.GREEN.equals(config.overlayColor())
				&& config.showLapCount() && config.lapsPerHour() && config.lapTimeout() == 5,
				"the Agility settings do not match the defaults");
		file.delete();
		System.out.println("agility-test gnome=" + gnome.getName() + " barbarian=" + barbarian.getName()
			+ " wilderness=" + wilderness.getName() + " highlight=" + config.highlightNextObstacle()
			+ " color=" + Integer.toHexString(config.overlayColor().getRGB()));
	}

	private static void inventoryViewerTest() {
		final String out = net.runelite.client.plugins.inventoryviewer.InventoryViewerPlugin
			.inventoryViewerTestSummary();
		System.out.println("inventory-viewer-test " + out);
		expect(out.contains("layout=true") && out.contains("visibility=true")
				&& out.contains("slots=true") && out.contains("defaults=true")
				&& out.contains("settings=true") && out.contains("started=true")
				&& out.contains("toggled=true") && out.contains("repeat=true")
				&& out.contains("typed=true") && out.contains("wrong=true")
				&& out.contains("second=true") && out.contains("focus=true")
				&& out.contains("stopped=true") && out.contains("unregistered=true")
				&& out.contains("restarted=true"),
			"the Inventory Viewer layout, visibility, settings or hotkey are wrong: " + out);
		expect(!net.runelite.client.plugins.inventoryviewer.InventoryViewerPlugin.class
				.getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).enabledByDefault(),
			"Inventory Viewer must be off by default, like RuneLite");
	}

	private static void bossTimerTest() {
		java.util.List<net.runelite.client.plugins.bosstimer.BossData.Boss> bosses =
			net.runelite.client.plugins.bosstimer.BossData.all();
		expect(bosses.size() == 13, "expected 13 timed bosses, got " + bosses.size());
		net.runelite.client.plugins.bosstimer.BossData.Boss kbd =
			net.runelite.client.plugins.bosstimer.BossData.forId(50);
		expect(kbd != null && "King Black Dragon".equals(kbd.name)
			&& kbd.respawnTicks == 50 && kbd.iconItemId == 7980, "King Black Dragon entry is wrong");
		net.runelite.client.plugins.bosstimer.BossData.Boss kqFirst =
			net.runelite.client.plugins.bosstimer.BossData.forId(1158);
		net.runelite.client.plugins.bosstimer.BossData.Boss kqSecond =
			net.runelite.client.plugins.bosstimer.BossData.forId(1160);
		expect(kqFirst != null && kqFirst == kqSecond && kqFirst.respawnTicks == 45,
			"Kalphite Queen forms do not share one 45-tick entry");
		net.runelite.client.plugins.bosstimer.BossData.Boss td =
			net.runelite.client.plugins.bosstimer.BossData.forId(8349);
		for (int id = 8349; id <= 8366; id++) {
			expect(net.runelite.client.plugins.bosstimer.BossData.forId(id) == td,
				"Tormented demon id " + id + " is not on the shared entry");
		}
		expect(td != null && td.respawnTicks == 100, "Tormented demon respawn is not 100 ticks");
		expect(net.runelite.client.plugins.bosstimer.BossData.forId(2745) == null,
			"TzTok-Jad must not have a respawn timer");
		expect(net.runelite.client.plugins.bosstimer.BossData.forId(7133) == null
			&& net.runelite.client.plugins.bosstimer.BossData.forId(7134) == null,
			"Bork must not have a respawn timer");
		expect(net.runelite.client.plugins.bosstimer.BossData.forId(5247) == null,
			"Penance Queen must not have a respawn timer");

		net.runelite.client.plugins.bosstimer.RespawnTimerBox box =
			new net.runelite.client.plugins.bosstimer.RespawnTimerBox(kbd, 1_000_000L);
		expect("0:30".equals(box.textAt(1_000_000L)), "30s timer at start is not 0:30");
		expect("0:24".equals(box.textAt(1_005_900L)), "30s timer at 5.9s is not 0:24");
		expect(java.awt.Color.WHITE.equals(box.colorAt(1_000_000L)), "timer is red at start");
		expect(java.awt.Color.RED.brighter().equals(box.colorAt(1_028_000L)),
			"timer is not red in its last 10%");
		expect(!box.expiredAt(1_029_999L) && box.expiredAt(1_030_000L),
			"timer expiry boundary is wrong");
		expect("King Black Dragon".equals(box.getTooltip()) && "King Black Dragon".equals(box.getName()),
			"timer tooltip or name is wrong");
		System.out.println("boss-timer-test bosses=" + bosses.size()
			+ " kbd=" + kbd.respawnTicks + " kq=" + kqFirst.respawnTicks
			+ " td=" + td.respawnTicks + " display=" + box.textAt(1_005_900L));
	}

	private static void infoboxTest() {
		java.io.File file = new java.io.File("9lite-config-infobox-test.json");
		file.delete();
		net.runelite.client.config.ConfigManager configManager =
			new net.runelite.client.config.ConfigManager(file);
		net.runelite.client.plugins.infobox.InfoBoxOverlay overlay =
			new net.runelite.client.plugins.infobox.InfoBoxOverlay(
				new net.runelite.client.plugins.infobox.InfoBoxManager(),
				configManager.getConfig(net.runelite.client.config.RuneLiteConfig.class));

		System.out.println("infobox-test default " + overlay.describe(3));
		System.out.println("infobox-test default6 " + overlay.describe(6));

		configManager.setConfiguration("runelite", "infoBoxSize", 45);
		configManager.setConfiguration("runelite", "infoBoxTextOutline", true);
		System.out.println("infobox-test changed " + overlay.describe(3));

		configManager.setConfiguration("runelite", "infoBoxSize", 999);
		System.out.println("infobox-test high " + overlay.describe(1));

		configManager.setConfiguration("runelite", "infoBoxSize", 5);
		System.out.println("infobox-test low " + overlay.describe(1));

		configManager.setConfiguration("runelite", "infoBoxVertical", true);
		System.out.println("infobox-test vertical3 " + overlay.describe(3));
		System.out.println("infobox-test vertical6 " + overlay.describe(6));

		configManager.setConfiguration("runelite", "overlayBackgroundColor",
			new java.awt.Color(0, 0, 0, 128));
		System.out.println("infobox-test colour " + overlay.describe(3));

		configManager.unsetConfiguration("runelite", "infoBoxSize");
		configManager.unsetConfiguration("runelite", "infoBoxTextOutline");
		configManager.unsetConfiguration("runelite", "infoBoxVertical");
		configManager.unsetConfiguration("runelite", "overlayBackgroundColor");
		System.out.println("infobox-test reset " + overlay.describe(3));
		file.delete();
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

		// Step 845: a level goal bar, level 21 to level 25, 30% done, with one
		// divider at each level boundary (levels 22, 23 and 24).
		bar.setPositions(java.util.Arrays.asList(21, 45, 71));
		bar.setValue(30);
		bar.setLeftLabel("Lvl. 21");
		bar.setRightLabel("Lvl. 25");
		bar.repaint();
		bar.doLayout();
		java.awt.image.BufferedImage goalImage = new java.awt.image.BufferedImage(
			image.getWidth(), image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
		graphics = goalImage.createGraphics();
		graphics.setColor(net.runelite.client.ui.ColorScheme.DARKER_GRAY_COLOR);
		graphics.fillRect(0, 0, goalImage.getWidth(), goalImage.getHeight());
		wrapper.paint(graphics);
		graphics.dispose();
		java.io.File goalOut = new java.io.File(System.getProperty("java.io.tmpdir"), "xp-progress-bar-goal.png");
		try {
			javax.imageio.ImageIO.write(goalImage, "png", goalOut);
		} catch (java.io.IOException ex) {
			throw new IllegalStateException(ex);
		}
		// Row 2 is above the label text: a divider is a light column and two
		// dark columns there, on the fill and on the empty part of the bar alike.
		final int inset = 7;
		for (int position : new int[]{21, 45, 71}) {
			final int x = inset + bar.getWidth() * position / 100;
			System.out.println("progress-bar-test divider pos=" + position + " x=" + x
				+ " light=" + Integer.toHexString(goalImage.getRGB(x - 1, 2) & 0xFFFFFF)
				+ " dark=" + Integer.toHexString(goalImage.getRGB(x, 2) & 0xFFFFFF)
				+ Integer.toHexString(goalImage.getRGB(x + 1, 2) & 0xFFFFFF));
		}
		System.out.println("progress-bar-test goal wrote " + goalOut + " " + goalImage.getWidth() + "x" + goalImage.getHeight());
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

	/**
	 * Checks that the Escape input cancel scan finds an open chatbox input box
	 * and ignores one whose parent layer has been hidden, the way a closed
	 * "Enter the amount:" box leaves its field.
	 */
	private static void inputCancelTest() {
		rt4.InterfaceList.components = new rt4.Component[753][];
		rt4.InterfaceList.components[752] = new rt4.Component[6];
		rt4.Component layer = new rt4.Component();
		layer.id = 752 << 16 | 3;
		rt4.InterfaceList.components[752][3] = layer;
		rt4.Component field = new rt4.Component();
		field.id = 752 << 16 | 5;
		field.overlayer = layer.id;
		field.onDialogAbort = new Object[]{"script138"};
		rt4.InterfaceList.components[752][5] = field;

		rt4.Component open = rt4.ChatInput.activeDialogAbort();
		layer.hidden = true;
		rt4.Component closed = rt4.ChatInput.activeDialogAbort();
		System.out.println("input-cancel-test open=" + (open == null ? "null" : open.id)
			+ " closed=" + (closed == null ? "null" : closed.id));
		if (open != field || closed != null) {
			throw new IllegalStateException("input-cancel-test: visible box or hidden layer wrong");
		}
		rt4.InterfaceList.components = null;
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
	/**
	 * Puts a made-up quest sheet into interface 275: the title, then the sheet's prose
	 * lines. A line wrapped in {@code <str>} is struck through, which is how the game
	 * marks a finished step. Used by the journal checks in {@link #questHelperTest}.
	 */
	private static void setSheet(rt4.Component[][] all, String title, String... lines) {
		final rt4.Component[] sheet = new rt4.Component[12];
		for (int index = 0; index < sheet.length; index++) {
			sheet[index] = new rt4.Component();
		}
		sheet[2].text = rt4.JagString.parse(title);
		for (int index = 0; index < lines.length; index++) {
			sheet[4 + index].text = rt4.JagString.parse(lines[index]);
		}
		all[net.runelite.client.plugins.questlist.QuestSheet.INTERFACE] = sheet;
	}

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
		// A failed skill-sprite load must stay retryable; otherwise an early draw
		// before the cache is ready leaves every later skill box without an icon.
		boolean spriteRetry = false;
		try {
			final java.lang.reflect.Field software = net.runelite.client.ui.SkillSprites.class
				.getDeclaredField("SOFTWARE");
			software.setAccessible(true);
			final java.util.Map<?, ?> softwareMap = (java.util.Map<?, ?>) software.get(null);
			spriteRetry = !softwareMap.containsKey(skill);
		} catch (ReflectiveOperationException ex) {
			System.out.println("xp-tracker-test sprites=" + ex);
		}
		System.out.println("xp-tracker-test sprite-retry=" + spriteRetry);
		expect(spriteRetry, "a failed skill-sprite load is cached as null and never retried");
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

		// Combat: one action is a kill, averaged over recent kills. Two quick
		// kills that share one experience bank must average to one kill's worth.
		final String kills = net.runelite.client.plugins.xptracker.XpTrackerPlugin.killTestSummary();
		System.out.println("xp-tracker-test kills " + kills);
		expect(kills.contains("first=19") && kills.contains("second=25") && kills.contains("done=2")
			&& kills.contains("rapidBefore=9") && kills.contains("rapidAfter=18")
			&& kills.contains("rapidDone=2") && kills.contains("split=18"),
			"the kills-to-level figure is not the average recent kill's experience");

		// Level goals set in the panel (step 845): the bar runs from the current
		// level to the goal, and falls back to the next level when the goal is
		// cleared or reached.
		final String goalBefore = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		plugin.setGoal(skill, 15);
		final String goalBelow = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		plugin.setGoal(skill, 25);
		final String goalSet = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		final Integer goalSaved = new ConfigManager(file).getConfiguration("xptracker", "levelGoal_WOODCUTTING", Integer.class);
		final Integer startSaved = new ConfigManager(file).getConfiguration("xptracker", "levelGoalStart_WOODCUTTING", Integer.class);
		plugin.clearGoal(skill);
		final String goalCleared = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		final Integer startCleared = new ConfigManager(file).getConfiguration("xptracker", "levelGoalStart_WOODCUTTING", Integer.class);
		// Step 896: set a goal at level 21, then level up to 22: the bar must
		// still start at 21 and the percentage must go up, not down.
		plugin.setGoal(skill, 25);
		final double progressAtSet = plugin.getProgress(skill);
		final int level22Xp = net.runelite.api.Experience.getXpForLevel(22);
		source.xp[skill.ordinal()] = level22Xp;
		eventBus.post(new StatChanged(skill, level22Xp, 22, 22));
		final String goalAfterLevelUp = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		final double progressAfterLevelUp = plugin.getProgress(skill);
		final Integer startKept = new ConfigManager(file).getConfiguration("xptracker", "levelGoalStart_WOODCUTTING", Integer.class);
		final int goalXp = net.runelite.api.Experience.getXpForLevel(25);
		source.xp[skill.ordinal()] = goalXp;
		eventBus.post(new StatChanged(skill, goalXp, 25, 25));
		final String goalReached = plugin.getBarStartLevel(skill) + "->" + plugin.getBarEndLevel(skill);
		System.out.println("xp-tracker-test goals before=" + goalBefore + " below=" + goalBelow + " set=" + goalSet
			+ " saved=" + goalSaved + " start=" + startSaved + " cleared=" + goalCleared
			+ " startCleared=" + startCleared + " afterLevelUp=" + goalAfterLevelUp
			+ " progress=" + progressAtSet + "->" + progressAfterLevelUp + " startKept=" + startKept
			+ " reached=" + goalReached);
		expect("21->22".equals(goalBefore) && "21->22".equals(goalBelow) && "21->25".equals(goalSet)
			&& Integer.valueOf(25).equals(goalSaved) && Integer.valueOf(21).equals(startSaved)
			&& "21->22".equals(goalCleared) && startCleared == null
			&& "21->25".equals(goalAfterLevelUp) && progressAfterLevelUp > progressAtSet
			&& Integer.valueOf(21).equals(startKept) && "25->26".equals(goalReached),
			"the level goal does not set the bar's end level or keep its start level");
		final String dividers = net.runelite.client.plugins.xptracker.XpTrackerPlugin.dividerTestSummary();
		System.out.println("xp-tracker-test dividers " + dividers);
		expect(dividers.startsWith("levels=21->25 dividers=[") && dividers.endsWith("]")
			&& dividers.split(",").length == 3,
			"the level dividers do not mark every level the goal bar crosses");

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

	/**
	 * 9Lite: how many of a config interface's items the panel renders, and which it
	 * skips. {@code LiteConfigPanel.buildItems} filters on {@code @ConfigItem(hidden)},
	 * so this enumerates the same annotations and reports the split; it exists because
	 * the shell draws settings whose getters nothing reads (docs/PROGRESS.md step 283),
	 * and the fix for each is to hide it until something consumes it.
	 */
	private static void configItemsTest() {
		int total = 0;
		java.util.List<String> shown = new java.util.ArrayList<>();
		java.util.List<String> hidden = new java.util.ArrayList<>();
		for (java.lang.reflect.Method method : net.runelite.client.config.RuneLiteConfig.class.getMethods()) {
			net.runelite.client.config.ConfigItem item =
				method.getAnnotation(net.runelite.client.config.ConfigItem.class);
			if (item == null || method.getParameterCount() != 0) {
				continue;
			}
			total++;
			(item.hidden() ? hidden : shown).add(item.name());
		}
		System.out.println("config-items-test total=" + total + " shown=" + shown.size()
			+ " hidden=" + hidden.size());
		System.out.println("config-items-test shown=" + shown);
		System.out.println("config-items-test hidden=" + hidden);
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
