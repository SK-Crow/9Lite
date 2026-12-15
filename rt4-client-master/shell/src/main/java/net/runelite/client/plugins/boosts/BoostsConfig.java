/*
 * 9Lite boosts config (not RuneLite code).
 *
 * RuneLite's BoostsConfig is the behavioural reference: which skills the panel
 * shows, whether the level reads as "80/70" or as the difference ("+10"), how
 * long the next decay and the next restoration are shown for, and the threshold
 * under which a boost is coloured as nearly gone. The panel, the compact panel,
 * the infoboxes and the threshold notification are all here. The notification
 * is a switch rather than RuneLite's Notification object (off, tray, sound,
 * flash): 9Lite has one channel, the on-screen notice, so there is nothing to
 * choose.
 */
package net.runelite.client.plugins.boosts;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(BoostsConfig.GROUP)
public interface BoostsConfig extends Config
{
	String GROUP = "boosts";

	/** RuneLite's own list of what the panel may show. */
	enum DisplayBoosts
	{
		NONE,
		COMBAT,
		NON_COMBAT,
		BOTH
	}

	/** RuneLite's DisplayChangeMode: when the countdown to the next change shows. */
	enum DisplayChangeMode
	{
		NEVER,
		BOOSTED,
		ALWAYS
	}

	@ConfigItem(
		position = 1,
		keyName = "displayBoosts",
		name = "Display boosts",
		description = "Configures which boosted skills are displayed."
	)
	default DisplayBoosts displayBoosts()
	{
		return DisplayBoosts.BOTH;
	}

	@ConfigItem(
		position = 2,
		keyName = "relativeBoost",
		name = "Show relative boosts",
		description = "Show boosts relative to the base level, e.g. +10, instead of 80/70."
	)
	default boolean useRelativeBoost()
	{
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "displayNextBuffChange",
		name = "Next buff change",
		description = "Configures whether the next boost decay is displayed."
	)
	default DisplayChangeMode displayNextBuffChange()
	{
		return DisplayChangeMode.ALWAYS;
	}

	@ConfigItem(
		position = 4,
		keyName = "displayNextDebuffChange",
		name = "Next debuff change",
		description = "Configures whether the next restoration from a drain is displayed."
	)
	default DisplayChangeMode displayNextDebuffChange()
	{
		return DisplayChangeMode.ALWAYS;
	}

	/**
	 * RuneLite's default is the infoboxes on and the panel off: the boxes are
	 * what the game itself shows, and the panel is the extra. The panel stays
	 * available because it is where the countdowns are written out in words.
	 */
	@ConfigItem(
		position = 6,
		keyName = "displayIndicators",
		name = "Display infoboxes",
		description = "Configures whether to display boost infoboxes."
	)
	default boolean displayInfoboxes()
	{
		return true;
	}

	@ConfigItem(
		position = 7,
		keyName = "displayPanel",
		name = "Display panel",
		description = "Configures whether to display the boost panel."
	)
	default boolean displayPanel()
	{
		return false;
	}

	@ConfigItem(
		position = 8,
		keyName = "compactDisplay",
		name = "Compact display",
		description = "Displays skill boosts in a more compact panel."
	)
	default boolean compactDisplay()
	{
		return false;
	}

	@Range(min = 0, max = 99)
	@ConfigItem(
		position = 5,
		keyName = "boostThreshold",
		name = "Boost threshold",
		description = "The boost amount, at or below which the boost turns yellow."
	)
	default int boostThreshold()
	{
		return 30;
	}

	@ConfigItem(
		position = 9,
		keyName = "notifyOnBoost",
		name = "Notify on boost threshold",
		description = "Configures whether or not a notification will be sent when boosted stats drain to the boost threshold."
	)
	default boolean notifyOnBoost()
	{
		return false;
	}
}
