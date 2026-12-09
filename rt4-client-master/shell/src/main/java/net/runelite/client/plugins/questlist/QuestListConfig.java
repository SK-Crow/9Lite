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

	@ConfigItem(
		position = 4,
		keyName = "sort",
		name = "Sort quests by",
		description = "The order of the rows inside each state group: by name, or by the quest points they are worth."
	)
	default QuestSort sort()
	{
		return QuestSort.NAME;
	}

	@ConfigItem(
		position = 3,
		keyName = "filter",
		name = "Quest filter",
		description = "The last text typed in the panel's filter box. Kept so the filter survives a restart."
	)
	default String filter()
	{
		return "";
	}

	@ConfigItem(
		position = 5,
		keyName = "progress",
		name = "Guide progress",
		description = "Which step of each quest guide is showing. The guide's Back and Done links write this; "
			+ "you do not need to edit it."
	)
	default String progress()
	{
		return "";
	}

	@ConfigItem(
		position = 6,
		keyName = "worldMarker",
		name = "Highlight the marked tile in the game view",
		description = "Draw the place the panel marked - the quest's start or a guide step - as a "
			+ "red tile on the ground, as well as its dot on the minimap."
	)
	default boolean worldMarker()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "markMode",
		name = "Quest marker",
		description = "When a quest's start is marked on the minimap: as its journal opens (a click can clear it), "
			+ "whenever a journal is open, or only when a row or the journal block is clicked."
	)
	default QuestMarkMode markMode()
	{
		return QuestMarkMode.ON_OPEN;
	}
}
