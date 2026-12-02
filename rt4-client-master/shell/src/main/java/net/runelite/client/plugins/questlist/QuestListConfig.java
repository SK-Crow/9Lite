/*
 * 9Lite quest list config (not RuneLite code).
 *
 * RuneLite has no quest list of its own - the quest helper is a plugin-hub
 * project - so this group is 9Lite's. The one option matches what the game's
 * quest journal already does, hiding the completed quests when asked.
 */
package net.runelite.client.plugins.questlist;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(QuestListConfig.GROUP)
public interface QuestListConfig extends Config
{
	String GROUP = "questlist";

	@ConfigItem(
		position = 1,
		keyName = "showCompleted",
		name = "Show completed quests",
		description = "List the quests that are already finished."
	)
	default boolean showCompleted()
	{
		return true;
	}
}
