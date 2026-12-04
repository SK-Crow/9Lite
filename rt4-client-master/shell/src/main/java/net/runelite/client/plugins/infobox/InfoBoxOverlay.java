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
 * Not ported: RuneLite's drag and drop of boxes between its two corners and its
 * box menus. Its tooltip on hover is drawn: a box's {@link InfoBox#getTooltip()}
 * appears in a small panel under the cursor, on the same background colour the
 * boxes use (RuneLite's TooltipOverlay does the same with overlayBackgroundColor).
 */
package net.runelite.client.plugins.infobox;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.config.TooltipPositionType;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import rt4.Camera;
import rt4.Sprite;

public final class InfoBoxOverlay implements OverlayPainter, OverlayLayer.MouseConsumer {
	/** RuneLite's default infobox size, from RuneLiteConfig#infoBoxSize. */
	private static final int SIZE = 35;
	/**
	 * The range the configured size is held to. RuneLite passes the value straight
	 * through, which lets a typo collapse the grid or push it off the view; the
	 * bounds are wide enough to cover RuneLite's own 35 and the sizes its users pick.
	 */
	private static final int MIN_SIZE = 20;
	private static final int MAX_SIZE = 64;
	/** RuneLite's InfoBoxOverlay gap between boxes. */
	private static final int GAP = 1;
	/** RuneLite's DEFAULT_WRAP_COUNT: boxes per row before wrapping. */
	private static final int PER_ROW = 4;
	/** The same margin the overlay panels keep from the view's edge. */
	private static final int MARGIN = 8;
	/** ComponentConstants.STANDARD_BACKGROUND_COLOR: brown, see-through. */
	private static final Color BACKGROUND = ComponentConstants.STANDARD_BACKGROUND_COLOR;
	/** RuneLite's InfoBoxComponent: the text sits this far above the bottom. */
	private static final int TEXT_SEPARATOR = 3;
	/** Where the hover tooltip sits relative to the pointer, and its padding. */
	private static final int TOOLTIP_OFFSET_X = 12;
	private static final int TOOLTIP_OFFSET_Y = 14;
	private static final int TOOLTIP_PADDING = 3;
	/** How far the tooltip is kept from the edge of the game view. */
	private static final int EDGE_INSET = 2;

	private final InfoBoxManager infoBoxManager;
	/** The boxes and rectangles of the last frame drawn, for hit testing a click. */
	private final List<InfoBox> drawnBoxes = new ArrayList<>();
	private final List<int[]> drawnRects = new ArrayList<>();
	private final RuneLiteConfig runeLiteConfig;
	/** Prints the first grid it draws, so a session's log says the boxes work. */
	private boolean logged;

	public InfoBoxOverlay(InfoBoxManager infoBoxManager, RuneLiteConfig runeLiteConfig) {
		this.infoBoxManager = infoBoxManager;
		this.runeLiteConfig = runeLiteConfig;
	}

	/** The configured box size, held to a range that keeps the grid drawable. */
	private int size() {
		if (runeLiteConfig == null) {
			return SIZE;
		}
		return Math.max(MIN_SIZE, Math.min(MAX_SIZE, runeLiteConfig.infoBoxSize()));
	}

	/** The box background: RuneLite's "Overlay color", shared with the panels. */
	private Color background() {
		return runeLiteConfig == null ? BACKGROUND : runeLiteConfig.overlayBackgroundColor();
	}

	/** RuneLite's "Display infoboxes vertically": one box per row instead of four. */
	private boolean vertical() {
		return runeLiteConfig != null && runeLiteConfig.infoBoxVertical();
	}

	/** RuneLite's "Tooltip position": above the pointer instead of under it. */
	private boolean tooltipAbove() {
		return runeLiteConfig != null
			&& runeLiteConfig.tooltipPosition() == TooltipPositionType.ABOVE_CURSOR;
	}

	/** RuneLite's "Outline infobox text": a halo round the text instead of a shadow. */
	private boolean outline() {
		return runeLiteConfig != null && runeLiteConfig.infoBoxTextOutline();
	}

	/** Boxes across the column: one per row when vertical, RuneLite's three otherwise. */
	public int perRow() {
		return vertical() ? 1 : PER_ROW;
	}

	/** Where box {@code index} sits, given the column's top-left corner. */
	private int[] rectOf(int index, int left, int top) {
		final int size = size();
		final int perRow = perRow();
		return new int[]{
			left + (index % perRow) * (size + GAP),
			top + (index / perRow) * (size + GAP),
			size, size};
	}

	/**
	 * Index of the box containing a canvas point, or -1 for a point in the gaps, outside
	 * the column, or past the last box. Painting and hit-testing both go through this, so
	 * a click lands on the box the pointer is drawn over.
	 */
	public int indexAt(int x, int y, int boxes, int left, int top) {
		for (int i = 0; i < boxes; i++) {
			final int[] rect = rectOf(i, left, top);
			if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) {
				return i;
			}
		}
		return -1;
	}

	/** Width of the whole column for that many boxes. */
	public int columnsWidth(int boxes) {
		final int size = size();
		return Math.min(boxes, perRow()) * (size + GAP) - GAP;
	}

	/** Height of the whole column for that many boxes. */
	public int rowsHeight(int boxes) {
		final int size = size();
		return ((boxes + perRow() - 1) / perRow()) * (size + GAP) - GAP;
	}

	/** What this overlay resolves its settings to, for the self-test. */
	public String describe(int boxes) {
		final int size = size();
		final int columns = Math.min(boxes, perRow());
		final int rows = (boxes + perRow() - 1) / perRow();
		final Color colour = background();
		return "size=" + size + " outline=" + outline() + " vertical=" + vertical()
			+ " tooltip=" + (tooltipAbove() ? "above" : "under")
			+ " background=" + colour.getRed() + "," + colour.getGreen() + ","
			+ colour.getBlue() + "," + colour.getAlpha()
			+ " grid=" + columns + "x" + rows
			+ " box=" + columnsWidth(boxes) + "x" + rowsHeight(boxes);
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

		final int size = size();
		final boolean outline = outline();
		final Color background = background();
		final int perRow = perRow();
		final int width = columnsWidth(boxes.size());
		final int height = rowsHeight(boxes.size());
		final int left = Camera.viewportX + MARGIN;
		final int top = Camera.viewportY + MARGIN + PanelLayout.place(height);

		drawnBoxes.clear();
		drawnRects.clear();
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		final int hit = indexAt(mouseX, mouseY, boxes.size(), left, top);
		InfoBox hovered = null;
		for (int i = 0; i < boxes.size(); i++) {
			final InfoBox box = boxes.get(i);
			final int[] rect = rectOf(i, left, top);
			final int x = rect[0];
			final int y = rect[1];
			graphics.fillRect(x, y, size, size, background);
			drawnBoxes.add(box);
			drawnRects.add(rect);
			if (hit == i) {
				hovered = box;
			}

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
					x + (size - image.innerWidth) / 2 - image.getXOffset(),
					y + (size - image.innerHeight) / 2 - image.getYOffset());
			}
			if (text != null && !text.isEmpty()) {
				graphics.drawStringCentred(text, x + size / 2, y + size - TEXT_SEPARATOR,
					box.getTextColor(), outline);
			}
		}

		if (hovered != null) {
			String tooltip;
			try {
				tooltip = hovered.getTooltip();
			} catch (RuntimeException ex) {
				tooltip = null;
			}
			if (tooltip != null && !tooltip.isEmpty()) {
				drawTooltip(graphics, tooltip, background);
			}
		}
	}

	/**
	 * RuneLite dismisses an infobox when it is clicked. The rectangles of the last
	 * frame are what is tested, so the click lands on what the player saw; claiming
	 * the press stops the client turning it into a walk or a menu.
	 */
	@Override
	public boolean mousePressed(int x, int y, int button) {
		if (button != 1) {
			return false;
		}
		for (int i = 0; i < drawnRects.size() && i < drawnBoxes.size(); i++) {
			final int[] rect = drawnRects.get(i);
			if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) {
				final InfoBox box = drawnBoxes.get(i);
				infoBoxManager.removeInfoBox(box);
				drawnBoxes.remove(i);
				drawnRects.remove(i);
				String name = box.getName();
				if (name == null || name.isEmpty()) {
					name = box.getText();
				}
				System.out.println("Infobox dismissed: " + name);
				return true;
			}
		}
		return false;
	}

	/**
	 * RuneLite's hover tooltip: the box's text in a small panel just below and to
	 * the right of the pointer, kept inside the game view. Drawn last, so it sits
	 * over the boxes it belongs to.
	 */
	private void drawTooltip(OverlayGraphics graphics, String text, Color background) {
		final int textWidth = graphics.textWidth(text);
		final int textHeight = graphics.textHeight();
		final int width = textWidth + TOOLTIP_PADDING * 2;
		final int height = textHeight + TOOLTIP_PADDING * 2;
		final int minX = Camera.viewportX + EDGE_INSET;
		final int minY = Camera.viewportY + EDGE_INSET;
		final int maxX = Camera.viewportX + Camera.viewportWidth - EDGE_INSET - width;
		final int maxY = Camera.viewportY + Camera.viewportHeight - EDGE_INSET - height;
		final int x = Math.max(minX, Math.min(maxX, graphics.getMouseX() + TOOLTIP_OFFSET_X));
		// RuneLite's tooltip position: under the pointer (default) or above it. The
		// result is clamped into the view, which near the top edge means an "above"
		// tooltip sits against the view's top rather than flipping under the pointer.
		final boolean above = tooltipAbove();
		final int wanted = above
			? graphics.getMouseY() - TOOLTIP_OFFSET_Y - height
			: graphics.getMouseY() + TOOLTIP_OFFSET_Y;
		final int y = Math.max(minY, Math.min(maxY, wanted));
		graphics.fillRect(x, y, width, height, background);
		graphics.drawLine(x, y, x + width - 1, y, Color.BLACK);
		graphics.drawStringLeft(text, x + TOOLTIP_PADDING, y + TOOLTIP_PADDING + textHeight - 3,
			Color.WHITE);
	}
}
