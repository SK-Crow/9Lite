/*
 * 9Lite (BSD-2-Clause).
 *
 * Where the GPU plugin's stats readout goes. There is no single corner that is
 * free in every gameframe: the fixed frame keeps the hitpoints/prayer/energy
 * block in the top left and the 3D view stops above the chatbox, while the
 * resizable modes put the minimap inside the game view at the top right. RuneLite
 * lets its overlays be dragged; this client's overlay layer does not, so the
 * readout offers the corners instead - top right is clear in the fixed frame,
 * which is the one the client starts in.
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
