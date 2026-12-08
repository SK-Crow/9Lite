/*
 * 9Lite quest list sort order (not RuneLite code).
 *
 * The rows are grouped by state (in progress, then not started, then complete),
 * which is the order the game's own journal puts them in. Within a group this
 * setting decides the order: by name, the long-standing behaviour, or by the
 * quest points the row already shows.
 */
package net.runelite.client.plugins.questlist;

public enum QuestSort
{
	NAME("Name"),
	POINTS_MOST("Quest points (most first)"),
	POINTS_FEWEST("Quest points (fewest first)");

	private final String label;

	QuestSort(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
