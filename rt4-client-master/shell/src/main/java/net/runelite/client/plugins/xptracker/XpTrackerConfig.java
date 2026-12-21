/*
 * 9Lite XP tracker configuration (not RuneLite code).
 *
 * Mirrors the RuneLite options that change what the panel draws: the four info
 * box labels, the progress bar label and tooltip, intermediate level markers
 * and whether recently trained skills move to the top.
 */
package net.runelite.client.plugins.xptracker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("xptracker")
public interface XpTrackerConfig extends Config {
	@ConfigItem(keyName = "levelUpLog", name = "Level-up messages", description = "Print level ups to the client log.", position = 0)
	default boolean levelUpLog() {
		return true;
	}

	@ConfigItem(keyName = "intermediateLevelMarkers", name = "Show intermediate level markers",
		description = "Draws a divider on the progress bar at every level it crosses.", position = 1)
	default boolean showIntermediateLevels() {
		return true;
	}

	@ConfigItem(keyName = "prioritizeRecentXpSkills", name = "Move recently trained skills to top",
		description = "Sorts the info boxes by most recently gained experience.", position = 2)
	default boolean prioritizeRecentXpSkills() {
		return false;
	}

	@ConfigItem(keyName = "xpPanelLabel1", name = "Top-left XP info label",
		description = "Information displayed in the top-left of an XP info box.", position = 3)
	default XpPanelLabel xpPanelLabel1() {
		return XpPanelLabel.XP_GAINED;
	}

	@ConfigItem(keyName = "xpPanelLabel2", name = "Top-right XP info label",
		description = "Information displayed in the top-right of an XP info box.", position = 4)
	default XpPanelLabel xpPanelLabel2() {
		return XpPanelLabel.XP_LEFT;
	}

	@ConfigItem(keyName = "xpPanelLabel3", name = "Bottom-left XP info label",
		description = "Information displayed in the bottom-left of an XP info box.", position = 5)
	default XpPanelLabel xpPanelLabel3() {
		return XpPanelLabel.XP_HOUR;
	}

	@ConfigItem(keyName = "xpPanelLabel4", name = "Bottom-right XP info label",
		description = "Information displayed in the bottom-right of an XP info box.", position = 6)
	default XpPanelLabel xpPanelLabel4() {
		return XpPanelLabel.ACTIONS_LEFT;
	}

	@ConfigItem(keyName = "progressBarLabel", name = "Progress bar label",
		description = "Shows the time to the goal or the percentage complete in the progress bar.", position = 7)
	default XpProgressBarLabel progressBarLabel() {
		return XpProgressBarLabel.PERCENTAGE;
	}

	@ConfigItem(keyName = "progressBarTooltipLabel", name = "Progress bar tooltip label",
		description = "Shows the time to the goal or the percentage complete in the progress bar tooltip.", position = 8)
	default XpProgressBarLabel progressBarTooltipLabel() {
		return XpProgressBarLabel.TIME_TO_LEVEL;
	}
}
