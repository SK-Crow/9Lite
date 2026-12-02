/*
 * 9Lite infobox priority (not RuneLite code).
 *
 * RuneLite's InfoBoxPriority: boxes are drawn in priority order, and when more
 * arrive than fit the lowest priority ones are the ones pushed down the column.
 * The three values are RuneLite's.
 */
package net.runelite.client.plugins.infobox;

public enum InfoBoxPriority {
	HIGH,
	MED,
	LOW
}
