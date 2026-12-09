/*
 * 9Lite farming plugin (not RuneLite code).
 *
 * RuneLite keeps farming in the sidebar, as a tab of its Time Tracking panel,
 * rather than in the game view: there is no farming overlay to port. This plugin
 * is therefore a thin owner of {@link FarmingPanel} - the plugin is on when the
 * navigation entry is, and the panel lists the patches.
 *
 * Where the numbers come from: the client already holds every patch's varbit -
 * the server writes them and `VarpDomain` decodes them, so the tracker only
 * reads (`rt4.FarmingData` has the ids and the states). A patch holds
 * `firstState + stage`, one stage every `stageMinutes(kind)` minutes, so the
 * time left is (stages - stage) x those minutes. 2009scape syncs growth to
 * five-minute boundaries, which can make a stage arrive a little early; the
 * countdown is therefore approximate to within one cycle.
 *
 * Not shown yet: RuneLite's region list (only the patches around you), compost,
 * protection payments, and RuneLite's "next growth tick" header.
 */
package net.runelite.client.plugins.farming;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Farming",
	description = "Show the crops in your farming patches and when they grow",
	tags = {"farming", "patches", "crops", "timers"},
	configName = FarmingConfig.GROUP,
	// RuneLite keeps farming in its Time Tracking panel, and the button for that
	// panel is this watch. Copied byte-for-byte from
	// runelite-master/.../timetracking/watch.png (BSD-2-Clause, recorded in
	// docs/THIRD_PARTY.md), so the sidebar button is RuneLite's artwork instead
	// of the drawn plug.
	icon = "/net/runelite/client/plugins/farming/watch.png"
)
public final class FarmingPlugin extends Plugin {
	private final FarmingPanel panel;

	public FarmingPlugin(ConfigManager configManager) {
		this.panel = new FarmingPanel(configManager);
	}

	@Override
	public void startUp() {
		panel.refresh();
	}

	@Override
	public void shutDown() {
	}

	/** The sidebar panel this plugin puts its patches in. */
	public FarmingPanel getPanel() {
		return panel;
	}
}
