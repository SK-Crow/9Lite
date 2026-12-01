/*
 * 9Lite notes config (not RuneLite code).
 *
 * RuneLite stores the Notes panel's text in its config under the `notes` group,
 * one string, and that is what this does too. RuneLite's interface is a @ConfigItem
 * that the panel writes to on focus loss; the key name matches its own
 * (`notesData`) so a notes file looks the same whichever client wrote it.
 */
package net.runelite.client.plugins.notes;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(NotesConfig.GROUP)
public interface NotesConfig extends Config
{
	String GROUP = "notes";

	@ConfigItem(
		position = 1,
		keyName = "notesData",
		name = "Notes",
		description = "The contents of the Notes panel."
	)
	default String notesData()
	{
		return "";
	}
}
