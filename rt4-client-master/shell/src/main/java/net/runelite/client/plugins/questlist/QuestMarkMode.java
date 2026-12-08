/*
 * 9Lite quest marker policy (not RuneLite code).
 *
 * Step 368 marked whichever quest's journal opened last. Step 375 made that happen
 * once per sheet so a click could clear it, which is a decision the player should
 * be able to make: some want the marker to follow every journal they open, some
 * only want it when they ask, and some want to be left alone after clearing it.
 */
package net.runelite.client.plugins.questlist;

public enum QuestMarkMode
{
	ON_OPEN("Mark when a quest's journal opens"),
	EVERY_OPEN("Re-mark whenever a journal is open"),
	MANUAL("Only when clicked");

	private final String label;

	QuestMarkMode(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
