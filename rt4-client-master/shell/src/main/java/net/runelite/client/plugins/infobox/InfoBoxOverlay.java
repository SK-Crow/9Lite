/*
 * 9Lite infobox overlay (not RuneLite code).
 *
 * RuneLite's InfoBoxOverlay: a grid of boxes at the top left of the game view,
 * filled left to right and wrapping after four, each box its plugin icon with a
 * line of text along the bottom. This draws that grid with the client's own
 * raster, in the same 35 pixel boxes RuneLite uses by default, one pixel apart,
 * on RuneLite's box background colour.
 *
 * The grid asks {@link PanelLayout} for the top of its block before drawing, so
 * an overlay panel under it (the boosts panel, say) starts below the boxes
 * instead of over them; the overlay layer paints this painter first for that
 * reason.
 *
 * Not ported: RuneLite's drag and drop of boxes between its two corners, its
 * box menus, and its tooltip on hover. A plugin that wants a tooltip can set one
 * on the box; nothing draws it yet.
 */
package net.runelite.client.plugins.infobox;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import rt4.Camera;
import rt4.Sprite;

public final class InfoBoxOverlay implements OverlayPainter {
	/** RuneLite's default infobox size, from RuneLiteConfig#infoBoxSize. */
	private static final int SIZE = 35;
	/** RuneLite's InfoBoxOverlay gap between boxes. */
	private static final int GAP = 1;
	/** RuneLite's DEFAULT_WRAP_COUNT: boxes per row before wrapping. */
	private static final int PER_ROW = 4;
	/** The same margin the overlay panels keep from the view's edge. */
	private static final int MARGIN = 8;
	/** ComponentConstants.STANDARD_BACKGROUND_COLOR: brown, see-through. */
	private static final Color BACKGROUND = new Color(70, 61, 50, 156);
	/** RuneLite's InfoBoxComponent: the text sits this far above the bottom. */
	private static final int TEXT_SEPARATOR = 3;

	private final InfoBoxManager infoBoxManager;
	/** Prints the first grid it draws, so a session's log says the boxes work. */
	private boolean logged;

	public InfoBoxOverlay(InfoBoxManager infoBoxManager) {
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		final List<InfoBox> boxes = new ArrayList<>();
		for (InfoBox box : infoBoxManager.getInfoBoxes()) {
			try {
				if (box.render()) {
					boxes.add(box);
				}
			} catch (RuntimeException ex) {
				// One box that cannot work out whether it wants to be drawn must
				// not take the rest of the column down with it.
				System.err.println("Infobox " + box.getName() + " failed: " + ex);
			}
		}
		if (boxes.isEmpty()) {
			return;
		}
		if (!logged) {
			logged = true;
			System.out.println("Infoboxes: drawing " + boxes.size() + " box(es)");
		}

		final int columns = Math.min(boxes.size(), PER_ROW);
		final int rows = (boxes.size() + PER_ROW - 1) / PER_ROW;
		final int width = columns * (SIZE + GAP) - GAP;
		final int height = rows * (SIZE + GAP) - GAP;
		final int left = Camera.viewportX + MARGIN;
		final int top = Camera.viewportY + MARGIN + PanelLayout.place(height);

		for (int i = 0; i < boxes.size(); i++) {
			final InfoBox box = boxes.get(i);
			final int x = left + (i % PER_ROW) * (SIZE + GAP);
			final int y = top + (i / PER_ROW) * (SIZE + GAP);
			graphics.fillRect(x, y, SIZE, SIZE, BACKGROUND);

			Sprite image;
			String text;
			try {
				image = box.getImage();
				text = box.getText();
			} catch (RuntimeException ex) {
				System.err.println("Infobox " + box.getName() + " failed: " + ex);
				continue;
			}
			if (image != null && image.innerWidth > 0 && image.innerHeight > 0) {
				// The sprite trims itself to innerWidth x innerHeight at its own
				// offset inside the buffer, so the offset comes off the position.
				// An icon a little larger than the box (an inventory item is 36 x
				// 32) is centred anyway and overhangs, as RuneLite's does.
				graphics.drawSprite(image,
					x + (SIZE - image.innerWidth) / 2 - image.getXOffset(),
					y + (SIZE - image.innerHeight) / 2 - image.getYOffset());
			}
			if (text != null && !text.isEmpty()) {
				graphics.drawStringCentred(text, x + SIZE / 2, y + SIZE - TEXT_SEPARATOR,
					box.getTextColor());
			}
		}
	}
}
