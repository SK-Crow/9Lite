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
 * The patch-type pages are here (step 662): All, Herb, Tree, Fruit, Special,
 * Flower, Allotment, Bush and Hops. Attunement is here too (step 663): **Only
 * show clicked patches** filters to the patches and bins the player clicked.
 * Not shown yet: RuneLite's nearby-region list, compost and protection on the
 * patches, and RuneLite's "next growth tick" header.
 */
package net.runelite.client.plugins.farming;

import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.LocType;
import rt4.LocTypeList;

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

	/**
	 * RuneLite's attunement: the patch you click is the patch the tracker keeps.
	 * A farming patch object carries its patch's varbit, so the varbit is read
	 * from the clicked object's definition, as 2009scape's own `forObjectID` does.
	 */
	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null || !isObjectAction(entry.getType())) {
			return;
		}
		final LocType type = LocTypeList.get(entry.getIdentifier());
		if (type == null) {
			return;
		}
		final int varbit = type.getVarbit();
		if (varbit >= 0 && FarmingData.isTrackedVarbit(varbit)) {
			panel.markAttuned(varbit);
		}
	}

	private static boolean isObjectAction(MenuAction action) {
		return action == MenuAction.GAME_OBJECT_FIRST_OPTION
			|| action == MenuAction.GAME_OBJECT_SECOND_OPTION
			|| action == MenuAction.GAME_OBJECT_THIRD_OPTION
			|| action == MenuAction.GAME_OBJECT_FOURTH_OPTION
			|| action == MenuAction.GAME_OBJECT_FIFTH_OPTION
			|| action == MenuAction.EXAMINE_OBJECT;
	}

	/** The sidebar panel this plugin puts its patches in. */
	public FarmingPanel getPanel() {
		return panel;
	}
}
