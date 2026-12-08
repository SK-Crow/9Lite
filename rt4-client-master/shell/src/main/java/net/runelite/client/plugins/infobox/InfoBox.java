/*
 * 9Lite infobox (not RuneLite code).
 *
 * RuneLite's InfoBox is an abstract box: an image, a line of text over it, a
 * tooltip, a priority, and a render() the box uses to hide itself without being
 * removed. This is that shape, cut down to what the overlay here can draw: the
 * image is a cache sprite rather than a BufferedImage because the box is drawn
 * inside the game view, not into Swing.
 *
 * A box is added to the manager once and then asks to be hidden, exactly as
 * RuneLite's plugins do it: the boost boxes live as long as the plugin and draw
 * themselves only while a boost is up.
 *
 * Which column the box is drawn in is the manager's business (RuneLite's
 * InfoBox#layer): the manager records it here when the box is added and when it
 * is detached into a group of its own.
 */
package net.runelite.client.plugins.infobox;

import java.awt.Color;
import rt4.Sprite;

public abstract class InfoBox {
	private String tooltip = "";
	private InfoBoxPriority priority = InfoBoxPriority.MED;
	/** The column this box is drawn in, as {@link InfoBoxManager} recorded it. */
	private String layer;

	/** The icon drawn in the box, or null for a box that is only its text. */
	public Sprite getImage() {
		return null;
	}

	/** The line drawn along the bottom of the box. */
	public abstract String getText();

	/** The colour of that line; RuneLite's boxes are white unless they say otherwise. */
	public Color getTextColor() {
		return Color.WHITE;
	}

	/** Whether the box is drawn this frame. */
	public boolean render() {
		return true;
	}

	/** The box's name, for the log, for tooltips and for grouping. */
	public String getName() {
		return getClass().getSimpleName();
	}

	public String getTooltip() {
		return tooltip;
	}

	public void setTooltip(String tooltip) {
		this.tooltip = tooltip == null ? "" : tooltip;
	}

	public InfoBoxPriority getPriority() {
		return priority;
	}

	public void setPriority(InfoBoxPriority priority) {
		this.priority = priority == null ? InfoBoxPriority.MED : priority;
	}

	/** The column this box is drawn in, or null while no manager holds it. */
	public String getLayerName() {
		return layer;
	}

	void setLayerName(String layer) {
		this.layer = layer;
	}
}
