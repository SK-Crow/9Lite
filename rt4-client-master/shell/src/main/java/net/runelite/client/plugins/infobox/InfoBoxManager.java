/*
 * 9Lite infobox manager (not RuneLite code).
 *
 * RuneLite's InfoBoxManager owns the boxes and the overlays that draw them;
 * plugins add a box when they need one and remove it when they are done. This is
 * the same store: the boxes are held here and {@link InfoBoxOverlay} draws them
 * in priority order, so several plugins can put their timers in one column.
 *
 * The manager is created with the client and lives as long as it does: a box is
 * only on screen while the plugin that added it is enabled, and a disabled
 * plugin removes its own boxes in shutDown.
 */
package net.runelite.client.plugins.infobox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

public final class InfoBoxManager {
	private final List<InfoBox> infoBoxes = new CopyOnWriteArrayList<>();

	public void addInfoBox(InfoBox infoBox) {
		if (infoBox != null && !infoBoxes.contains(infoBox)) {
			infoBoxes.add(infoBox);
		}
	}

	public void removeInfoBox(InfoBox infoBox) {
		infoBoxes.remove(infoBox);
	}

	/** Removes every box the filter matches, for a plugin taking its own away. */
	public void removeInfoBoxes(Predicate<InfoBox> filter) {
		infoBoxes.removeIf(filter);
	}

	public void clear() {
		infoBoxes.clear();
	}

	/** The boxes in the order they are drawn: highest priority first. */
	public List<InfoBox> getInfoBoxes() {
		final List<InfoBox> sorted = new ArrayList<>(infoBoxes);
		sorted.sort(Comparator.comparingInt(box -> box.getPriority().ordinal()));
		return sorted;
	}
}
