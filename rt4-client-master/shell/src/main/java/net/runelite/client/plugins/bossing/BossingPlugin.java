/*
 * 9Lite Bossing plugin (not RuneLite code).
 *
 * One sidebar tab for the boss trackers. The dropdown selects which tracker
 * panel is shown, and all eight trackers stay active so their overlays, respawn
 * timers and state still work while another boss is selected.
 */
package net.runelite.client.plugins.bossing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.barrows.BarrowsConfig;
import net.runelite.client.plugins.barrows.BarrowsPlugin;
import net.runelite.client.plugins.corporeal.CorporealConfig;
import net.runelite.client.plugins.corporeal.CorporealPlugin;
import net.runelite.client.plugins.dagannoth.DagannothKingsConfig;
import net.runelite.client.plugins.dagannoth.DagannothKingsPlugin;
import net.runelite.client.plugins.fightcaves.FightCavesConfig;
import net.runelite.client.plugins.fightcaves.FightCavesPlugin;
import net.runelite.client.plugins.godwars.GodWarsConfig;
import net.runelite.client.plugins.godwars.GodWarsPlugin;
import net.runelite.client.plugins.kalphitequeen.KalphiteQueenConfig;
import net.runelite.client.plugins.kalphitequeen.KalphiteQueenPlugin;
import net.runelite.client.plugins.kbdmithril.KbdMithrilConfig;
import net.runelite.client.plugins.kbdmithril.KbdMithrilPlugin;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.torment.TormentedDemonsConfig;
import net.runelite.client.plugins.torment.TormentedDemonsPlugin;
import net.runelite.client.ui.TrackerGroupPanel;

@PluginDescriptor(
	name = "Bossing",
	description = "Track bosses from one sidebar tab with a dropdown selector",
	tags = {"boss", "bossing", "barrows", "corporeal", "dagannoth", "fight", "caves", "godwars", "kalphite", "kbd", "tormented", "tracker"},
	configName = "bossing",
	enabledByDefault = true
)
public final class BossingPlugin extends Plugin {
	private final EventBus eventBus;
	private final List<Child> children = new ArrayList<>();
	private final TrackerGroupPanel panel;

	public BossingPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus) {
		this.eventBus = eventBus;

		final BarrowsPlugin barrows = new BarrowsPlugin(configManager, overlayLayer);
		addChild(barrows, barrows::startUp, barrows::shutDown, barrows.getPanel()::refresh);
		final CorporealPlugin corporeal = new CorporealPlugin(configManager, overlayLayer);
		addChild(corporeal, corporeal::startUp, corporeal::shutDown, corporeal.getPanel()::refresh);
		final DagannothKingsPlugin dagannoth = new DagannothKingsPlugin(configManager, overlayLayer);
		addChild(dagannoth, dagannoth::startUp, dagannoth::shutDown, dagannoth.getPanel()::refresh);
		final FightCavesPlugin fightCaves = new FightCavesPlugin(configManager, overlayLayer);
		addChild(fightCaves, fightCaves::startUp, fightCaves::shutDown, fightCaves.getPanel()::refresh);
		final GodWarsPlugin godWars = new GodWarsPlugin(configManager, overlayLayer);
		addChild(godWars, godWars::startUp, godWars::shutDown, godWars.getPanel()::refresh);
		final KalphiteQueenPlugin kalphiteQueen = new KalphiteQueenPlugin(configManager, overlayLayer);
		addChild(kalphiteQueen, kalphiteQueen::startUp, kalphiteQueen::shutDown,
			kalphiteQueen.getPanel()::refresh);
		final KbdMithrilPlugin kbdMithril = new KbdMithrilPlugin(configManager, overlayLayer);
		addChild(kbdMithril, kbdMithril::startUp, kbdMithril::shutDown, kbdMithril.getPanel()::refresh);
		final TormentedDemonsPlugin tormentedDemons = new TormentedDemonsPlugin(configManager, overlayLayer);
		addChild(tormentedDemons, tormentedDemons::startUp, tormentedDemons::shutDown,
			tormentedDemons.getPanel()::refresh);

		final List<TrackerGroupPanel.Option> options = Arrays.asList(
			new TrackerGroupPanel.Option("barrows", "Barrows", barrows.getPanel()),
			new TrackerGroupPanel.Option("corp", "Corporeal Beast", corporeal.getPanel()),
			new TrackerGroupPanel.Option("dagannoth", "Dagannoth Kings", dagannoth.getPanel()),
			new TrackerGroupPanel.Option("fightcaves", "Fight Caves", fightCaves.getPanel()),
			new TrackerGroupPanel.Option("godwars", "God Wars", godWars.getPanel()),
			new TrackerGroupPanel.Option("kalphitequeen", "Kalphite Queen", kalphiteQueen.getPanel()),
			new TrackerGroupPanel.Option("kbdmithril", "KBD / Mithril Dragons", kbdMithril.getPanel()),
			new TrackerGroupPanel.Option("torment", "Tormented Demons", tormentedDemons.getPanel()));
		panel = new TrackerGroupPanel(configManager, "bossing", "selectedBoss", "Bossing", options);
	}

	private void addChild(Plugin plugin, Runnable start, Runnable stop, Runnable refresh) {
		children.add(new Child(plugin, start, stop, refresh));
	}

	/** The settings panels shown for Bossing, one per bundled tracker. */
	public static List<Class<? extends Config>> configClasses() {
		return Arrays.asList(
			BarrowsConfig.class,
			CorporealConfig.class,
			DagannothKingsConfig.class,
			FightCavesConfig.class,
			GodWarsConfig.class,
			KalphiteQueenConfig.class,
			KbdMithrilConfig.class,
			TormentedDemonsConfig.class);
	}

	@Override
	public void startUp() {
		for (Child child : children) {
			if (eventBus != null) {
				eventBus.register(child.plugin);
			}
			child.start.run();
		}
		refreshPanel();
	}

	@Override
	public void shutDown() {
		for (int i = children.size() - 1; i >= 0; i--) {
			final Child child = children.get(i);
			child.stop.run();
			if (eventBus != null) {
				eventBus.unregister(child.plugin);
			}
		}
		refreshPanel();
	}

	/** Redraws every bundled panel after a setting changes. */
	public void refreshPanel() {
		for (Child child : children) {
			child.refresh.run();
		}
	}

	public TrackerGroupPanel getPanel() {
		return panel;
	}

	private static final class Child {
		private final Plugin plugin;
		private final Runnable start;
		private final Runnable stop;
		private final Runnable refresh;

		private Child(Plugin plugin, Runnable start, Runnable stop, Runnable refresh) {
			this.plugin = plugin;
			this.start = start;
			this.stop = stop;
			this.refresh = refresh;
		}
	}
}
