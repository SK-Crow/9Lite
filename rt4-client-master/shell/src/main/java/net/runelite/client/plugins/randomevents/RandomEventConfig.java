/*
 * 9Lite Random Events plugin config (not RuneLite code).
 *
 * Uses the RuneLite config group, keys, labels, sections and defaults for the
 * events that exist in 2009scape. RuneLite types each notification option as a
 * Notification object (off, tray, sound, flash); 9Lite has one on-screen notice
 * channel, so they are switches here. Options for events 2009scape does not
 * have are left out; Maze, Mime and Surprise Exam share the Mysterious Old Man
 * NPC (410), so its option covers all three. Extra 2009scape events (Evil
 * Chicken, Strange Plant, Swarm, Tree spirit, River troll, Rock Golem, Shade,
 * Zombie and Candlelight's Priest) notify only through "Notify for all events".
 */
package net.runelite.client.plugins.randomevents;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(RandomEventConfig.GROUP)
public interface RandomEventConfig extends Config
{
	String GROUP = "randomevents";

	@ConfigSection(
		name = "Notification settings",
		description = "Choose which random events will trigger notifications when spawned.",
		position = 99
	)
	String notificationSection = "section";

	@ConfigItem(
		keyName = "removeMenuOptions",
		name = "Remove others' menu options",
		description = "Remove menu options from random events for other players.",
		position = -3
	)
	default boolean removeMenuOptions()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyAll",
		name = "Notify for all events",
		description = "Notify for every random event, including those without their own option.",
		position = -2,
		section = notificationSection
	)
	default boolean notifyAllEvents()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyBob",
		name = "Notify on Evil Bob",
		description = "Notify when Evil Bob appears.",
		section = notificationSection
	)
	default boolean notifyBob()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyCerters",
		name = "Notify on certers",
		description = "Notify when a certer appears.",
		section = notificationSection
	)
	default boolean notifyCerters()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyDemon",
		name = "Notify on Drill Demon",
		description = "Notify when Drill Demon appears.",
		section = notificationSection
	)
	default boolean notifyDemon()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyDwarf",
		name = "Notify on Drunken Dwarf",
		description = "Notify when the Drunken Dwarf appears.",
		section = notificationSection
	)
	default boolean notifyDwarf()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyForester",
		name = "Notify on Freaky Forester",
		description = "Notify when the Freaky Forester appears.",
		section = notificationSection
	)
	default boolean notifyForester()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyGenie",
		name = "Notify on Genie",
		description = "Notify when the Genie appears.",
		section = notificationSection
	)
	default boolean notifyGenie()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyMoM",
		name = "Notify on Mysterious Old Man",
		description = "Notify when the Mysterious Old Man appears.",
		section = notificationSection
	)
	default boolean notifyMoM()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyPillory",
		name = "Notify on pillory",
		description = "Notify when the Pillory Guard appears.",
		section = notificationSection
	)
	default boolean notifyPillory()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyQuiz",
		name = "Notify on Quiz Master",
		description = "Notify when the Quiz Master appears.",
		section = notificationSection
	)
	default boolean notifyQuiz()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifySandwich",
		name = "Notify on Sandwich Lady",
		description = "Notify when the Sandwich Lady appears.",
		section = notificationSection
	)
	default boolean notifySandwich()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyTurpentine",
		name = "Notify on Rick Turpentine",
		description = "Notify when Rick Turpentine appears.",
		section = notificationSection
	)
	default boolean notifyTurpentine()
	{
		return false;
	}
}
