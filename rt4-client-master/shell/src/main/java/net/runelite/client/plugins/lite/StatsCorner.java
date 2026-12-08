/*
 * 9Lite (BSD-2-Clause).
 *
 * Where the GPU plugin's stats readout goes. There is no single corner that is
 * free in every gameframe: the fixed frame keeps the hitpoints/prayer/energy
 * block in the top left and the 3D view stops above the chatbox, while the
 * resizable modes put the minimap inside the game view at the top right, with its
 * health bar under it and its icons around it. RuneLite lets its overlays be
 * dragged; this client's overlay layer does not, so the readout offers the corners
 * instead, and top right sits left of the minimap's whole column rather than in
 * the same corner, falling back to the plain corner only when the view is too
 * narrow for both.
 */
package net.runelite.client.plugins.lite;

public enum StatsCorner {
	TOP_RIGHT("Top right"),
	TOP_LEFT("Top left"),
	BOTTOM_LEFT("Bottom left");

	private final String name;

	StatsCorner(String name) {
		this.name = name;
	}

	@Override
	public String toString() {
		return name;
	}
}
