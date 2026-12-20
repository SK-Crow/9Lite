/*
 * 9Lite Minigames plugin (not RuneLite code).
 *
 * One sidebar tab for the minigame trackers. The dropdown selects which tracker
 * panel is shown, and all four trackers stay active so their overlays and state
 * still follow the game while another minigame is selected.
 */
package net.runelite.client.plugins.minigames;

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
import net.runelite.client.plugins.magetraining.MageTrainingConfig;
import net.runelite.client.plugins.magetraining.MageTrainingPlugin;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.pestcontrol.PestControlConfig;
import net.runelite.client.plugins.pestcontrol.PestControlPlugin;
import net.runelite.client.plugins.warriorsguild.WarriorsGuildConfig;
import net.runelite.client.plugins.warriorsguild.WarriorsGuildPlugin;
import net.runelite.client.ui.TrackerGroupPanel;

@PluginDescriptor(
	name = "Minigames",
	description = "Track minigames from one sidebar tab with a dropdown selector",
	tags = {"minigame", "minigames", "barrows", "pest", "control", "mage", "training", "warriors", "guild"},
	configName = "minigames",
	enabledByDefault = true
)
public final class MinigamesPlugin extends Plugin {
	private final EventBus eventBus;
	private final List<Child> children = new ArrayList<>();
	private final TrackerGroupPanel panel;

	public MinigamesPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus) {
		this.eventBus = eventBus;

		final BarrowsPlugin barrows = new BarrowsPlugin(configManager, overlayLayer);
		addChild(barrows, barrows::startUp, barrows::shutDown, barrows.getPanel()::refresh);
		final MageTrainingPlugin mageTraining = new MageTrainingPlugin(configManager, overlayLayer);
		addChild(mageTraining, mageTraining::startUp, mageTraining::shutDown,
			mageTraining.getPanel()::refresh);
		final PestControlPlugin pestControl = new PestControlPlugin(configManager, overlayLayer);
		addChild(pestControl, pestControl::startUp, pestControl::shutDown, pestControl.getPanel()::refresh);
		final WarriorsGuildPlugin warriorsGuild = new WarriorsGuildPlugin(configManager, overlayLayer);
		addChild(warriorsGuild, warriorsGuild::startUp, warriorsGuild::shutDown,
			warriorsGuild.getPanel()::refresh);

		final List<TrackerGroupPanel.Option> options = Arrays.asList(
			new TrackerGroupPanel.Option("barrows", "Barrows", barrows.getPanel()),
			new TrackerGroupPanel.Option("magetraining", "Mage Training Arena", mageTraining.getPanel()),
			new TrackerGroupPanel.Option("pestcontrol", "Pest Control", pestControl.getPanel()),
			new TrackerGroupPanel.Option("warriorsguild", "Warriors' Guild", warriorsGuild.getPanel()));
		panel = new TrackerGroupPanel(configManager, "minigames", "selectedMinigame", "Minigames", options);
	}

	private void addChild(Plugin plugin, Runnable start, Runnable stop, Runnable refresh) {
		children.add(new Child(plugin, start, stop, refresh));
	}

	/** The settings panels shown for Minigames, one per bundled tracker. */
	public static List<Class<? extends Config>> configClasses() {
		return Arrays.asList(
			BarrowsConfig.class,
			MageTrainingConfig.class,
			PestControlConfig.class,
			WarriorsGuildConfig.class);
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
