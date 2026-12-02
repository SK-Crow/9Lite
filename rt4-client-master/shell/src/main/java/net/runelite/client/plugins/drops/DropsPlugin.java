/*
 * 9Lite drops plugin (not RuneLite code).
 *
 * A thin owner of {@link DropsPanel}, like the farming and quest list plugins: the
 * plugin is on when its sidebar entry is, and the panel does the searching.
 */
package net.runelite.client.plugins.drops;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.eventbus.Subscribe;

@PluginDescriptor(
	name = "Drops",
	description = "Looks up an NPC's drops and how often each one drops",
	tags = {"drops", "drop", "loot", "rates", "npc"},
	configName = DropsConfig.GROUP
)
public final class DropsPlugin extends Plugin
{
	private final DropsPanel panel;

	/**
	 * The entries of the current menu rebuild, in the order RT4 posted them.
	 * RT4 posts one {@link MenuEntryAdded} per entry whenever the menu changes
	 * and one {@link PostMenuSort} at the end of every cycle, so the list is only
	 * read when it is non-empty: an empty one means the menu did not change.
	 *
	 * The order is not the menu's order - the first entry is the `Cancel` row,
	 * which carries no NPC (verified in game), so the list is scanned for the
	 * first entry that has one instead of trusting a position.
	 */
	private final List<MenuEntry> pending = new ArrayList<>();

	public DropsPlugin(ConfigManager configManager)
	{
		this.panel = new DropsPanel(configManager);
	}

	@Override
	public void startUp()
	{
		panel.refresh();
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		pending.add(event.getMenuEntry());
	}

	/**
	 * Follows the NPC under the cursor. Every NPC row of the menu points at the
	 * same NPC, so any of them identifies the hovered one; the order the entries
	 * arrive in does not matter. `Cancel`, `Walk here` and the like carry no NPC
	 * and are skipped, which leaves the panel empty over bare ground.
	 */
	@Subscribe
	public void onPostMenuSort(PostMenuSort event)
	{
		if (pending.isEmpty())
		{
			return;
		}
		NPC npc = null;
		for (final MenuEntry entry : pending)
		{
			if (entry.getNpc() != null)
			{
				npc = entry.getNpc();
				break;
			}
		}
		pending.clear();
		panel.setHovered(npc == null ? null : DropsData.nameForId(npc.getId()));
	}

	@Override
	public void shutDown()
	{
	}

	/** The sidebar panel this plugin puts the drop tables in. */
	public DropsPanel getPanel()
	{
		return panel;
	}
}
