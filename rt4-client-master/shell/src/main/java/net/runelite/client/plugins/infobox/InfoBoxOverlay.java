/*
 * 9Lite infobox overlay (not RuneLite code).
 *
 * RuneLite's InfoBoxOverlay: a grid of boxes filled left to right and wrapping
 * after four, each box its plugin icon with a line of text along the bottom.
 * This draws that grid with the client's own raster, in the same 35 pixel boxes
 * RuneLite uses by default, one pixel apart, on RuneLite's box background
 * colour.
 *
 * One column is drawn per layer, the way RuneLite draws one overlay per infobox
 * group: the default layer where the plugins' boxes go, and one layer per box
 * the player has detached with the box menu.
 *
 * The column at the top left asks {@link PanelLayout} for the top of its block
 * before drawing, so an overlay panel under it (the boosts panel, say) starts
 * below the boxes instead of over them; the overlay layer paints this painter
 * first for that reason. The other corners are measured from the view's own
 * edges, clear of the minimap's column at the top right and of the tab strip at
 * the bottom.
 *
 * What RuneLite does with the mouse, this does too:
 *
 * <ul>
 *   <li>A <b>left click</b> on a box dismisses it.</li>
 *   <li>Dragging a box moves its whole column, and the release snaps it to the
 *       nearest corner, remembered in the config (RuneLite lets an infobox
 *       overlay be dragged anywhere but keeps no position; this keeps one).</li>
 *   <li>A <b>right click</b> on a box puts RuneLite's three entries into the
 *       client's own right-click menu - Detach, Flip, and Delete on a detached
 *       group - which is where RuneLite's OverlayMenuEntry entries go. The rows
 *       are added through {@link rt4.MiniMenu#appendOverlayEntry} from
 *       {@code LiteHooks.menuChanged}, and the click comes back through
 *       {@code LiteHooks.overlayMenuClicked}.</li>
 *   <li>Hovering a box draws its tooltip, on the same background colour the
 *       boxes use (RuneLite's TooltipOverlay does the same with
 *       overlayBackgroundColor).</li>
 * </ul>
 */
package net.runelite.client.plugins.infobox;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.config.TooltipPositionType;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import rt4.Camera;
import rt4.Cs1ScriptRunner;
import rt4.DisplayMode;
import rt4.GlRenderer;
import rt4.MiniMenu;
import rt4.Sprite;

public final class InfoBoxOverlay implements OverlayPainter, OverlayLayer.MouseConsumer,
	OverlayLayer.MenuEntryProvider {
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
	/**
	 * Height of the game's bottom tab strip, which is drawn over the game view in
	 * the layouts that fill the window; the fixed gameframe draws it outside the
	 * view, so the inset is only applied when the frame fills the window.
	 */
	private static final int TAB_STRIP_HEIGHT = 60;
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
	/**
	 * RuneLite dismisses a box on a click, so a press only becomes a drag once it
	 * has travelled this far; below it, the release is still a click.
	 */
	private static final int DRAG_THRESHOLD = 3;
	/** RuneLite's box menu entries, in its order. */
	static final String MENU_DETACH = "Detach";
	static final String MENU_FLIP = "Flip";
	static final String MENU_DELETE = "Delete";
	/**
	 * The target text each entry is drawn with, RuneLite's own: "Detach InfoBox"
	 * and "Flip InfoBox Group". White, as the client's own targets are.
	 */
	private static final String[] MENU_SUBJECTS = {
		"<col=ffffff>InfoBox", "<col=ffffff>InfoBox Group", "<col=ffffff>InfoBox Group"};

	private final InfoBoxManager infoBoxManager;
	private final RuneLiteConfig runeLiteConfig;
	/** The boxes, rectangles and layers of the last frame drawn, for hit testing. */
	private final List<InfoBox> drawnBoxes = new ArrayList<>();
	private final List<int[]> drawnRects = new ArrayList<>();
	private final List<String> drawnLayers = new ArrayList<>();
	/** Whether the first grid drawn has been logged, so a session's log says it works. */
	private boolean logged;

	/** The press that armed a drag: where it started and what it grabbed. */
	private boolean dragArmed;
	private boolean dragging;
	private int dragButton;
	private int pressX;
	private int pressY;
	private int dragX;
	private int dragY;
	private int grabX;
	private int grabY;
	private String dragLayer;
	private InfoBox dragBox;

	/** The box the menu rows were added for, and the rows themselves. */
	private InfoBox menuTarget;
	private final List<String> menuRows = new ArrayList<>();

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

	/** Whether a layer wraps one per row: its own flip, else the shared setting. */
	private boolean vertical(InfoBoxManager.Layer layer) {
		return layer.getVertical() != null ? layer.getVertical() : vertical();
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

	/** Boxes across the default column: one per row when vertical, four otherwise. */
	public int perRow() {
		return vertical() ? 1 : PER_ROW;
	}

	/** Where box {@code index} sits, given the column's top-left corner. */
	static int[] rectOf(int index, int left, int top, int perRow, int size) {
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
		return indexAt(x, y, boxes, left, top, perRow(), size());
	}

	static int indexAt(int x, int y, int boxes, int left, int top, int perRow, int size) {
		for (int i = 0; i < boxes; i++) {
			final int[] rect = rectOf(i, left, top, perRow, size);
			if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) {
				return i;
			}
		}
		return -1;
	}

	/** Width of the whole column for that many boxes. */
	public int columnsWidth(int boxes) {
		return columnsWidth(boxes, perRow(), size());
	}

	static int columnsWidth(int boxes, int perRow, int size) {
		return Math.min(boxes, perRow) * (size + GAP) - GAP;
	}

	/** Height of the whole column for that many boxes. */
	public int rowsHeight(int boxes) {
		return rowsHeight(boxes, perRow(), size());
	}

	static int rowsHeight(int boxes, int perRow, int size) {
		return ((boxes + perRow - 1) / perRow) * (size + GAP) - GAP;
	}

	/** What this overlay resolves its settings to, for the self-test. */
	public String describe(int boxes) {
		final int size = size();
		final int columns = Math.min(boxes, perRow());
		final int rows = (boxes + perRow() - 1) / perRow();
		final Color colour = background();
		return "size=" + size + " outline=" + outline() + " vertical=" + vertical()
			+ " tooltip=" + (tooltipAbove() ? "above" : "under")
			+ " background=" + colour.getRed() + "," + colour.getGreen() + "," + colour.getBlue()
			+ "," + colour.getAlpha()
			+ " grid=" + columns + "x" + rows
			+ " box=" + columnsWidth(boxes) + "x" + rowsHeight(boxes);
	}

	/**
	 * Where a column of this size sits in the given corner, in canvas coordinates.
	 *
	 * @param stacked how far into the corner earlier columns of the same corner
	 *                have already reached, so a second column sits clear of the
	 *                first instead of on top of it
	 * @param topInset what the top of the view is already used by - the client's
	 *                 own hover line, and the panels stacked under it
	 * @param bottomInset what the bottom of the view is already used by - the tab
	 *                    strip, in the layouts that draw it over the view
	 */
	public static int[] originFor(InfoboxCorner corner, int viewportX, int viewportY, int viewportWidth,
		int viewportHeight, int width, int height, int stacked, int topInset, int bottomInset) {
		final int[] origin = new int[2];
		origin[0] = corner.isLeft()
			? viewportX + MARGIN
			: viewportX + viewportWidth - MARGIN - width;
		if (corner.isTop()) {
			origin[1] = viewportY + MARGIN + topInset + stacked;
		} else {
			origin[1] = viewportY + viewportHeight - bottomInset - MARGIN - height - stacked;
		}
		return origin;
	}

	/** The nearest corner to a point in the game view, for a drop. */
	public static InfoboxCorner nearestCorner(int x, int y, int viewportX, int viewportY,
		int viewportWidth, int viewportHeight) {
		final boolean left = x - viewportX < viewportX + viewportWidth - x;
		final boolean top = y - viewportY < viewportY + viewportHeight - y;
		if (top) {
			return left ? InfoboxCorner.TOP_LEFT : InfoboxCorner.TOP_RIGHT;
		}
		return left ? InfoboxCorner.BOTTOM_LEFT : InfoboxCorner.BOTTOM_RIGHT;
	}

	/** The entries RuneLite offers on a box: Detach and Flip, plus Delete on a group. */
	public static List<String> menuOptions(boolean defaultLayer) {
		final List<String> options = new ArrayList<>();
		options.add(MENU_DETACH);
		options.add(MENU_FLIP);
		if (!defaultLayer) {
			options.add(MENU_DELETE);
		}
		return options;
	}

	/** Whether the tab strip is drawn over the game view in the current layout. */
	static int bottomInset() {
		return DisplayMode.resizableSD || GlRenderer.enabled ? TAB_STRIP_HEIGHT : 0;
	}

	/** One column this frame: its layer, its visible boxes and its measured size. */
	private static final class Column {
		private final InfoBoxManager.Layer layer;
		private final List<InfoBox> boxes;
		private final int perRow;
		private final int width;
		private final int height;

		private Column(InfoBoxManager.Layer layer, List<InfoBox> boxes, int perRow, int width, int height) {
			this.layer = layer;
			this.boxes = boxes;
			this.perRow = perRow;
			this.width = width;
			this.height = height;
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		drawnBoxes.clear();
		drawnRects.clear();
		drawnLayers.clear();

		final int size = size();
		final boolean outline = outline();
		final Color background = background();
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		InfoBox hovered = null;

		// Every column is measured before anything is placed, because the top-left
		// columns reserve one block together: the panels under them start below the
		// last box, so a detached column sits under the other boxes rather than under
		// whatever panel happened to be painted between the two.
		final List<Column> columns = new ArrayList<>();
		int topLeftHeight = 0;
		for (InfoBoxManager.Layer layer : infoBoxManager.getLayers()) {
			final List<InfoBox> boxes = visible(layer);
			if (boxes.isEmpty()) {
				continue;
			}
			final int perRow = vertical(layer) ? 1 : PER_ROW;
			final Column column = new Column(layer, boxes, perRow,
				columnsWidth(boxes.size(), perRow, size), rowsHeight(boxes.size(), perRow, size));
			columns.add(column);
			if (layer.getCorner() == InfoboxCorner.TOP_LEFT) {
				topLeftHeight += column.height + GAP;
			}
		}
		if (columns.isEmpty()) {
			menuTarget = null;
			menuRows.clear();
			return;
		}
		if (!logged) {
			logged = true;
			int boxes = 0;
			for (Column column : columns) {
				boxes += column.boxes.size();
			}
			System.out.println("Infoboxes: drawing " + boxes + " box(es) in "
				+ columns.size() + " column(s)");
		}
		if (topLeftHeight > 0) {
			topLeftHeight -= GAP;
		}
		final int topLeftOffset = topLeftHeight > 0 ? PanelLayout.place(topLeftHeight) : 0;
		int topLeftUsed = 0;
		// One stacking cursor per corner, so two columns in the same corner sit
		// clear of each other instead of over each other.
		final int[] stacked = new int[InfoboxCorner.values().length];

		for (Column column : columns) {
			final InfoboxCorner corner = column.layer.getCorner();
			final int left;
			final int top;
			if (dragging && column.layer.getName().equals(dragLayer)) {
				// The grabbed column follows the pointer until the release picks its
				// corner; it is drawn where it would land, not where it lives.
				left = dragX - grabX;
				top = dragY - grabY;
			} else if (corner == InfoboxCorner.TOP_LEFT) {
				left = Camera.viewportX + MARGIN;
				top = Camera.viewportY + MARGIN + topLeftOffset + topLeftUsed;
				topLeftUsed += column.height + GAP;
			} else {
				final int index = corner.ordinal();
				final int[] origin = originFor(corner, Camera.viewportX, Camera.viewportY,
					Camera.viewportWidth, Camera.viewportHeight, column.width, column.height,
					stacked[index], MiniMenu.hoverTextDepth(), bottomInset());
				left = origin[0];
				top = origin[1];
				stacked[index] += column.height + GAP;
			}

			for (int i = 0; i < column.boxes.size(); i++) {
				final InfoBox box = column.boxes.get(i);
				final int[] rect = rectOf(i, left, top, column.perRow, size);
				final int x = rect[0];
				final int y = rect[1];
				graphics.fillRect(x, y, size, size, background);
				drawnBoxes.add(box);
				drawnRects.add(rect);
				drawnLayers.add(column.layer.getName());
				if (mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size) {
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

	/** The boxes of a layer that asked to be drawn this frame. */
	private List<InfoBox> visible(InfoBoxManager.Layer layer) {
		final List<InfoBox> boxes = new ArrayList<>();
		for (InfoBox box : layer.getBoxes()) {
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
		return boxes;
	}

	/** The box of the last frame under a canvas point, or -1. */
	private int boxIndexAt(int x, int y) {
		for (int i = 0; i < drawnRects.size() && i < drawnBoxes.size(); i++) {
			final int[] rect = drawnRects.get(i);
			if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * RuneLite dismisses an infobox when it is clicked and drags its column when the
	 * press moves. The rectangles of the last frame are what is tested, so a press
	 * lands on what the player saw; claiming it stops the client turning it into a
	 * walk. A right press is left to the client, which opens its own menu - the rows
	 * this overlay adds to it are in {@link #appendMenuEntries}.
	 */
	@Override
	public boolean mousePressed(int x, int y, int button) {
		if (button != 1) {
			return false;
		}
		final int index = boxIndexAt(x, y);
		if (index < 0) {
			return false;
		}
		final InfoBox box = drawnBoxes.get(index);
		final int[] rect = drawnRects.get(index);
		dragArmed = true;
		dragging = false;
		dragButton = button;
		pressX = x;
		pressY = y;
		dragX = x;
		dragY = y;
		grabX = x - rect[0];
		grabY = y - rect[1];
		dragLayer = drawnLayers.get(index);
		dragBox = box;
		return true;
	}

	@Override
	public boolean mouseDragged(int x, int y, int button) {
		if (!dragArmed || button != dragButton) {
			return false;
		}
		if (!dragging && (Math.abs(x - pressX) > DRAG_THRESHOLD || Math.abs(y - pressY) > DRAG_THRESHOLD)) {
			dragging = true;
		}
		dragX = x;
		dragY = y;
		return true;
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
		if (!dragArmed || button != dragButton) {
			return;
		}
		dragArmed = false;
		final InfoBox box = dragBox;
		final String layer = dragLayer;
		final boolean moved = dragging;
		dragging = false;
		dragLayer = null;
		dragBox = null;
		if (moved && layer != null) {
			final InfoboxCorner corner = nearestCorner(x, y, Camera.viewportX, Camera.viewportY,
				Camera.viewportWidth, Camera.viewportHeight);
			infoBoxManager.moveLayer(layer, corner);
			System.out.println("Infobox column moved: " + layer + " -> " + corner
				+ " (dropped at " + x + "," + y + ")");
			return;
		}
		if (box != null) {
			dismiss(box);
		}
	}

	/**
	 * RuneLite's box menu, added to the client's own right-click menu: the three
	 * entries go on top of the game's rows, and the click comes back through
	 * {@link #menuEntryClicked}. Nothing is added while the menu is open, since
	 * that is the menu being read.
	 */
	@Override
	public boolean appendMenuEntries(int x, int y) {
		if (Cs1ScriptRunner.isMenuOpen) {
			return false;
		}
		final int index = boxIndexAt(x, y);
		if (index < 0) {
			return false;
		}
		final InfoBox box = drawnBoxes.get(index);
		final List<String> options = menuOptions(infoBoxManager.isDefault(box));
		final List<String> added = new ArrayList<>();
		// The client draws its menu from the last array entry down, so the rows are
		// added back to front to come out Detach, Flip, Delete from the top.
		for (int i = options.size() - 1; i >= 0; i--) {
			final String subject = MENU_SUBJECTS[Math.min(i, MENU_SUBJECTS.length - 1)];
			if (!MiniMenu.appendOverlayEntry(options.get(i), subject, i)) {
				break;
			}
			added.add(0, options.get(i));
		}
		if (added.isEmpty()) {
			menuTarget = null;
			menuRows.clear();
			return false;
		}
		menuTarget = box;
		menuRows.clear();
		menuRows.addAll(added);
		return true;
	}

	/** Runs the row the player picked in the client's menu. */
	@Override
	public void menuEntryClicked(int index) {
		final InfoBox box = menuTarget;
		if (box == null || index < 0 || index >= menuRows.size()) {
			return;
		}
		final String option = menuRows.get(index);
		menuTarget = null;
		menuRows.clear();
		System.out.println("Infobox menu: " + option + " " + box.getName());
		if (MENU_DETACH.equals(option)) {
			infoBoxManager.detach(box);
		} else if (MENU_FLIP.equals(option)) {
			infoBoxManager.flip(box);
		} else if (MENU_DELETE.equals(option)) {
			infoBoxManager.delete(box);
		}
	}

	/** RuneLite's click-to-dismiss: the box goes, the rest of the row moves along. */
	private void dismiss(InfoBox box) {
		infoBoxManager.removeInfoBox(box);
		for (int i = drawnBoxes.size() - 1; i >= 0; i--) {
			if (drawnBoxes.get(i) == box) {
				drawnBoxes.remove(i);
				drawnRects.remove(i);
				drawnLayers.remove(i);
			}
		}
		if (menuTarget == box) {
			menuTarget = null;
			menuRows.clear();
		}
		String name = box.getName();
		if (name == null || name.isEmpty()) {
			name = box.getText();
		}
		System.out.println("Infobox dismissed: " + name);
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
