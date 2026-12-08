/*
 * 9Lite item stats plugin (not RuneLite code).
 *
 * RuneLite's ItemStatOverlay is the behavioural reference: it looks at the item
 * a menu entry refers to and adds price information while the menu is closed,
 * through its tooltip manager. 9Lite draws its own small panel instead, because
 * this client's tooltips belong to the game's interface system rather than to a
 * plugin layer - but it shows the same three lines RuneLite shows for an item
 * (its shop value, its high alchemy value and its Grand Exchange price) and
 * keeps RuneLite's labels.
 *
 * The item under the pointer comes from the same two fields the inventory tags
 * overlay uses: the component the pointer is over, and the slot the client's own
 * hit-test put it in (rt4.MiniMenu.inventoryHoverSlot, recorded beside the slot
 * rectangles in rt4.InventoryBounds). Prices come from rt4.ItemPrices, which
 * knows the bundled market table and falls back to the alchemy value.
 */
package net.runelite.client.plugins.itemstats;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Camera;
import rt4.Component;
import rt4.Cs1ScriptRunner;
import rt4.InterfaceList;
import rt4.InventoryBounds;
import rt4.JagString;
import rt4.MiniMenu;
import rt4.ObjType;
import rt4.ObjTypeList;

@PluginDescriptor(
	name = "Item Stats",
	description = "Show an item's value and price when you hover it in your inventory",
	configName = "itemstats",
	tags = {"price", "value", "alch", "ge", "tooltip"}
)
public final class ItemStatsPlugin extends Plugin implements OverlayPainter {
	private static final Color BACKGROUND = new Color(0, 0, 0, 190);
	private static final Color BORDER = new Color(90, 90, 90);
	/** Gap kept between the panel and the game view's edges, in pixels. */
	private static final int EDGE_INSET = 2;
	private static final Color NAME_COLOR = new Color(0xFF9040);
	private static final Color TEXT_COLOR = Color.WHITE;
	/** Space between the panel's right edge and the backpack panel it describes. */
	private static final int PANEL_GAP = 6;
	private static final int PADDING = 4;
	private static final int LINE_GAP = 2;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	public ItemStatsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
	}

	/**
	 * Above the static panels. This box is centred on the pointer, so hovering a
	 * slot low in the backpack puts it over the combat level panel in the
	 * bottom-right corner; drawn in the same pass the other panel covered its last
	 * line ("GE: ..." arrived as a bare number with its label cut away). A tooltip
	 * belongs on top, which is what this order buys. Debug drawing stays above it.
	 */
	@Override
	public int paintOrder() {
		return 100;
	}

	/**
	 * -D9lite.debugHover=true: print only the frames where the panel appears or
	 * disappears, with the reason it was left out. Step 269 fixed one cause of a
	 * blinking panel; this is how a second one is found without guessing.
	 */
	private static final boolean DEBUG_HOVER = Boolean.getBoolean("9lite.debugHover");
	private boolean drawnLastFrame;

	@Override
	public void paint(OverlayGraphics graphics) {
		final String skip = paintHover(graphics);
		if (DEBUG_HOVER && (skip == null) != drawnLastFrame) {
			System.out.println("Hover: item stats " + (skip == null ? "on" : "off (" + skip + ")")
				+ " at cycle " + rt4.client.loop);
		}
		drawnLastFrame = skip == null;
	}

	/** Draws the panel, or returns why it was left out this frame. */
	private String paintHover(OverlayGraphics graphics) {
		// RuneLite hides its item information while the menu is open, and the
		// hover fields are not maintained then either.
		if (Cs1ScriptRunner.isMenuOpen) {
			return "menu open";
		}
		// The pointer's inventory has to come from the hit test's own record, not
		// from InterfaceList.mouseOverInventoryInterface: that field is cleared
		// earlier in the same cycle than this painter runs, so it always reads as
		// empty here. The record is "where the pointer last was", so the slot
		// rectangle is checked against the pointer before the panel is drawn.
		final int slot = MiniMenu.inventoryHoverSlot;
		if (slot < 0 || MiniMenu.inventoryHoverComponentId < 0) {
			return "no hovered slot";
		}
		final Component inventory = InterfaceList.getComponent(MiniMenu.inventoryHoverComponentId);
		if (inventory == null || inventory.type != 2) {
			return "inventory gone";
		}
		if (!InventoryBounds.laidOutThisFrame(inventory)) {
			return "backpack hidden or stale (age " + (rt4.client.loop - inventory.rectangleLoop) + ")";
		}
		final java.awt.Rectangle hovered = InventoryBounds.absoluteSlotBounds(inventory,
			inventory.id >> 16, slot);
		if (hovered == null) {
			return "no slot bounds";
		}
		if (!hovered.contains(rt4.Mouse.lastMouseX, rt4.Mouse.lastMouseY)) {
			return "pointer left the slot (" + hovered.x + "," + hovered.y + " " + hovered.width + "x"
				+ hovered.height + " at " + rt4.Mouse.lastMouseX + "," + rt4.Mouse.lastMouseY + ")";
		}
		final int itemId = InventoryBounds.itemAt(inventory, slot);
		if (itemId < 0) {
			return "empty slot";
		}
		final ItemStatsConfig config = configManager.getConfig(ItemStatsConfig.class);
		final String[] lines = lines(itemId, config);
		if (lines.length == 0) {
			return "every line switched off";
		}
		// Beside the backpack rather than at the pointer: this pass runs while the
		// scene is drawn, before the interfaces, so anything painted inside the
		// backpack is covered by that panel's own item sprites. The space to the
		// left of the panel is game view, which is already drawn.
		//
		// It also has to stay inside that view. The interface area is drawn into a
		// cached raster that is only rebuilt when the interface itself changes, so a
		// panel that spilled onto it was never repainted: moving the pointer off a
		// slot left a smear of the last tooltip on the screen beside the backpack.
		if (Camera.viewportWidth <= 0 || Camera.viewportHeight <= 0) {
			return "no game view";
		}
		final int viewLeft = Camera.viewportX + EDGE_INSET;
		final int viewTop = Camera.viewportY + EDGE_INSET;
		final int viewRight = Camera.viewportX + Camera.viewportWidth - EDGE_INSET;
		final int viewBottom = Camera.viewportY + Camera.viewportHeight - EDGE_INSET;
		final int rightEdge = Math.min(viewRight, Math.max(viewLeft, inventory.liteDrawX - PANEL_GAP));
		drawPanel(graphics, lines, rightEdge, viewLeft, viewTop, viewBottom);
		return null;
	}

	/** The panel's lines: the name, then whichever price lines are switched on. */
	private static String[] lines(int itemId, ItemStatsConfig config) {
		final java.util.List<String> lines = new java.util.ArrayList<>(4);
		if (config.showItemName()) {
			lines.add(name(itemId));
		}
		if (config.showValue()) {
			lines.add("Value: " + format(shopValue(itemId)));
		}
		if (config.showHighAlchemy()) {
			lines.add("High alch: " + format(ItemPrices.highAlchemy(itemId)));
		}
		if (config.showPrice()) {
			final int price = ItemPrices.price(itemId);
			// A zero means the bundled table does not know the item; saying
			// "GE: 0" would read as a price rather than as "unknown".
			if (price > 0) {
				lines.add("GE: " + format(price));
			}
		}
		return lines.toArray(new String[0]);
	}

	/** The item's definition from the client's cache table, or null. */
	private static ObjType itemType(int itemId) {
		final ObjType cached = (ObjType) ObjTypeList.types.get(itemId);
		if (cached != null) {
			return cached;
		}
		return ObjTypeList.archive == null ? null : ObjTypeList.get(itemId);
	}

	private static String name(int itemId) {
		final ObjType type = itemType(ItemPrices.canonicalItemId(itemId));
		final JagString name = type == null ? null : type.name;
		return name == null ? "Item " + itemId : name.toString();
	}

	/** The shop value: the item's own cost in the cache. */
	private static int shopValue(int itemId) {
		final ObjType type = itemType(ItemPrices.canonicalItemId(itemId));
		return type == null ? 0 : type.cost;
	}

	/** 1000000 as 1,000,000, the way the game and RuneLite both write amounts. */
	static String format(int value) {
		final String digits = Integer.toString(value);
		final int start = digits.startsWith("-") ? 1 : 0;
		final StringBuilder out = new StringBuilder(digits.length() + digits.length() / 3);
		if (start == 1) {
			out.append('-');
		}
		for (int i = start; i < digits.length(); i++) {
			if (i > start && (digits.length() - i) % 3 == 0) {
				out.append(',');
			}
			out.append(digits.charAt(i));
		}
		return out.toString();
	}

	/** A dark box whose right edge is at {@code rightEdge}, kept inside the given limits. */
	private static void drawPanel(OverlayGraphics graphics, String[] lines, int rightEdge,
		int leftLimit, int topLimit, int bottomLimit) {
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, graphics.textWidth(line));
		}
		final int lineHeight = graphics.textHeight() + LINE_GAP;
		final int boxWidth = width + PADDING * 2;
		final int boxHeight = lines.length * lineHeight + PADDING * 2 - LINE_GAP;

		final int x = Math.max(leftLimit, rightEdge - boxWidth);
		int y = Math.max(topLimit, graphics.getMouseY() - boxHeight / 2);
		if (y + boxHeight > bottomLimit) {
			y = Math.max(topLimit, bottomLimit - boxHeight);
		}

		graphics.beginCanvasDrawing();
		try {
			graphics.fillRect(x, y, boxWidth, boxHeight, BACKGROUND);
			graphics.drawRect(x, y, boxWidth, boxHeight, BORDER);
			// 9Lite: the game font's y is the BOTTOM of the line box
			// (Font.render: baseY = y - lineHeight), so the first line starts one
			// line height down or the block bleeds out of the top of the box.
			int lineY = y + PADDING + graphics.textHeight() + 1;
			for (int i = 0; i < lines.length; i++) {
				graphics.drawStringLeft(lines[i], x + PADDING, lineY, i == 0 ? NAME_COLOR : TEXT_COLOR);
				lineY += lineHeight;
			}
		} finally {
			graphics.endCanvasDrawing();
		}
	}
}
