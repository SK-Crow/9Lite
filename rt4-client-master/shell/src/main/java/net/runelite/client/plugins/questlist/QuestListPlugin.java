/*
 * 9Lite quest list plugin (not RuneLite code).
 *
 * A thin owner of {@link QuestListPanel}, like the farming and loot tracker
 * plugins: the plugin is on when its sidebar entry is, and the panel does the
 * reading. It exists so the generated quest table has a consumer in the client,
 * and it is where a quest helper would start from - the dataset, the varps and
 * the panel are the parts a helper needs before the step guidance.
 */
package net.runelite.client.plugins.questlist;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Quest List",
	description = "Lists the quests this server tracks and how far along each is",
	tags = {"quest", "journal", "progress", "points"},
	configName = QuestListConfig.GROUP
)
public final class QuestListPlugin extends Plugin
{
	private final QuestListPanel panel;

	public QuestListPlugin(ConfigManager configManager)
	{
		this.panel = new QuestListPanel(configManager);
	}

	@Override
	public void startUp()
	{
		panel.refresh();
	}

	@Override
	public void shutDown()
	{
	}

	/** The sidebar panel this plugin puts the quests in. */
	public QuestListPanel getPanel()
	{
		return panel;
	}
}
