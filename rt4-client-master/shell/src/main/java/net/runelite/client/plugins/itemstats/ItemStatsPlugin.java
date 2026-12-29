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
 *
 * The equipment half follows RuneLite's ItemStatOverlay as well: when the
 * hovered item is worn in a slot, its attack, defence, strength, prayer, speed
 * and weight rows are compared with the item already in that slot and only the
 * change is shown, coloured green for better and red for worse. A two-handed
 * weapon also takes the shield off the comparison, and a shield over a
 * two-handed weapon takes the weapon off. The numbers come from
 * {@link EquipmentStats}, which tools/gen_equipment.py makes from the local
 * 2009scape item configs; the worn item comes from the equipment container
 * (interface 387), with the visible appearance as the fallback.
 *
 * The panel follows the pointer, both ways round, the way a tooltip does. That
 * is why it is painted in {@link OverlayPainter#paintTop}: the scene pass runs
 * before the interfaces, so a panel drawn there inside the backpack was covered
 * by the backpack's own sprites, and the panel used to be pinned to the left of
 * the backpack instead - moving with the pointer vertically only. The top pass
 * runs after every widget, so the box can sit under the pointer wherever it is,
 * including over the side panel.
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
	description = "Show an item's value, price and equipment bonuses when you hover it",
	configName = "itemstats",
	tags = {"price", "value", "alch", "ge", "tooltip", "equipment", "bonus", "stats"}
)
public final class ItemStatsPlugin extends Plugin implements OverlayPainter {
	private static final Color BACKGROUND = new Color(0, 0, 0, 190);
	private static final Color BORDER = new Color(90, 90, 90);
	/** Gap kept between the panel and the canvas edges, in pixels. */
	private static final int EDGE_INSET = 2;
	/** Gap between the pointer and the panel, so the cursor never covers it. */
	private static final int CURSOR_GAP = 12;
	private static final Color NAME_COLOR = new Color(0xFF9040);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final int PADDING = 4;
	private static final int LINE_GAP = 2;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** The box drawn last frame, so the interface it covered can be rebuilt. */
	private int drawnX;
	private int drawnY;
	private int drawnWidth;
	private int drawnHeight;
	/** The panel box drawn in the last top pass, or null; Item Prices uses it to avoid overlap. */
	private static java.awt.Rectangle lastDrawnPanel;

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
	 * Above the static panels. The box follows the pointer now, so it can land on
	 * the combat level panel in the bottom-right corner; drawn in the scene pass
	 * the panel's last line was covered by it ("GE: ..." arrived as a bare number
	 * with its label cut away). A tooltip belongs on top, which is what this order
	 * buys. Debug drawing stays above it.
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
	/** Last reported skip reason, so -D9lite.debugHover prints each change once. */
	private String lastSkip;

	/** Nothing is drawn during the scene; the tooltip belongs above the widgets. */
	@Override
	public void paint(OverlayGraphics graphics) {
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		// The box drawn last frame has to be given back to what it covered: the
		// client only rebuilds a rectangle that is marked dirty, and this pass runs
		// after that has happened for this frame.
		if (drawnWidth > 0) {
			InterfaceList.redrawScreen(drawnX, drawnWidth, drawnY, drawnHeight);
			drawnWidth = 0;
		}
		lastDrawnPanel = null;
		final String skip = paintTooltip(graphics);
		if (DEBUG_HOVER && !java.util.Objects.equals(skip, lastSkip)) {
			System.out.println("Hover: item stats " + (skip == null ? "on" : "off (" + skip + ")")
				+ " at cycle " + rt4.client.loop);
		}
		lastSkip = skip;
		drawnLastFrame = skip == null;
	}

	/** Draws the panel, or returns why it was left out this frame. */
	private String paintTooltip(OverlayGraphics graphics) {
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
		int slot = MiniMenu.inventoryHoverSlot;
		Component inventory = slot < 0 || MiniMenu.inventoryHoverComponentId < 0
			? null : InterfaceList.getComponent(MiniMenu.inventoryHoverComponentId);
		if (inventory == null || inventory.type != 2) {
			// 9Lite: with a bank, a shop or the trade window open the client's own slot
			// hit-test does not run for the backpack (its drawn rectangle is clipped by
			// the window in front of it), so the hover fields above stay empty even
			// though the item has a right-click menu. Every type-2 component records
			// where it was drawn each frame, so the slot is found from that instead.
			inventory = InventoryBounds.typeTwoUnder(rt4.Mouse.lastMouseX, rt4.Mouse.lastMouseY);
			slot = inventory == null ? -1 : InventoryBounds.slotAtScreen(inventory,
				inventory.id >> 16, rt4.Mouse.lastMouseX, rt4.Mouse.lastMouseY);
		}
		// 9Lite: the backpack component keeps its last drawn rectangle while a
		// different tab (spellbook, prayer, options) is the one on screen, so the
		// fallback above can find slots at the place the backpack would occupy and
		// the panel used to appear over the spellbook. Only trust the backpack when
		// its own tab is the showing one; a bank, shop or trade inventory is a modal
		// window and has no tab to check.
		if (inventory != null && (inventory.id >> 16) == BACKPACK_INTERFACE
			&& !InterfaceList.isTabPaneShown(BACKPACK_INTERFACE)) {
			return "backpack tab hidden";
		}
		if (slot < 0 || inventory == null || inventory.type != 2) {
			// 9Lite: bank, shop and trade slots are not reachable through the
			// inventory hit test at all. They are listed as a component's own options
			// ("Withdraw-1 Coins"), whose entry carries the row's text and no item id,
			// so the item is resolved by name from the option the hover text shows.
			final String subject = MiniMenu.hoveredInterfaceSubject();
			final int menuItem = itemIdByName(subject);
			if (DEBUG_HOVER) {
				System.out.println("Hover: menu subject " + subject + " -> item " + menuItem);
			}
			if (menuItem >= 0) {
				return drawForItem(graphics, menuItem) ? null : "every line switched off";
			}
			return slot < 0 || inventory == null ? "no hovered slot" : "inventory gone";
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
		return drawForItem(graphics, itemId) ? null : "every line switched off";
	}

	/**
	 * Draws the panel for one item under the pointer, and marks the rectangle so
	 * the next frame rebuilds whatever it covered. False when every line is
	 * switched off, which is the same as having nothing to show.
	 */
	private boolean drawForItem(OverlayGraphics graphics, int itemId) {
		final ItemStatsConfig config = configManager.getConfig(ItemStatsConfig.class);
		final java.util.List<EquipmentStats.Row> rows = rows(itemId, config);
		if (rows.isEmpty()) {
			return false;
		}
		int width = 0;
		for (EquipmentStats.Row row : rows) {
			width = Math.max(width, graphics.textWidth(row.text));
		}
		final int lineHeight = graphics.textHeight() + LINE_GAP;
		final int boxWidth = width + PADDING * 2;
		final int boxHeight = rows.size() * lineHeight + PADDING * 2 - LINE_GAP;
		final int[] origin = origin(graphics.getMouseX(), graphics.getMouseY(), boxWidth, boxHeight,
			rt4.LiteOverlay.width(), rt4.LiteOverlay.height());
		drawPanel(graphics, rows, origin[0], origin[1], boxWidth, boxHeight);
		// The area is marked so the next frame rebuilds the interface under the box
		// and blits the box itself (in SD only redrawn rectangles reach the canvas).
		InterfaceList.redrawScreen(origin[0], boxWidth, origin[1], boxHeight);
		drawnX = origin[0];
		drawnY = origin[1];
		drawnWidth = boxWidth;
		drawnHeight = boxHeight;
		lastDrawnPanel = new java.awt.Rectangle(origin[0], origin[1], boxWidth, boxHeight);
		return true;
	}

	/** The box this plugin drew in the last top pass, or null. */
	public static java.awt.Rectangle lastDrawnPanel() {
		return lastDrawnPanel == null ? null : new java.awt.Rectangle(lastDrawnPanel);
	}

	/**
	 * Where the panel goes for a pointer at {@code mouseX, mouseY}: to the right
	 * of and below the pointer by {@link #CURSOR_GAP}, flipped to the other side
	 * of the pointer when that would leave the canvas, and finally kept inside it.
	 * The pointer is followed in both directions, so hovering a slot in the
	 * backpack puts the box beside the pointer instead of left of the backpack.
	 */
	public static int[] origin(int mouseX, int mouseY, int boxWidth, int boxHeight, int canvasWidth, int canvasHeight) {
		int x = mouseX + CURSOR_GAP;
		if (x + boxWidth > canvasWidth - EDGE_INSET) {
			x = mouseX - CURSOR_GAP - boxWidth;
		}
		int y = mouseY + CURSOR_GAP;
		if (y + boxHeight > canvasHeight - EDGE_INSET) {
			y = mouseY - CURSOR_GAP - boxHeight;
		}
		x = Math.max(EDGE_INSET, Math.min(x, canvasWidth - EDGE_INSET - boxWidth));
		y = Math.max(EDGE_INSET, Math.min(y, canvasHeight - EDGE_INSET - boxHeight));
		return new int[]{x, y};
	}

	/**
	 * The panel's lines: the name, the price lines that are switched on, and the
	 * equipment comparison when the item can be worn.
	 */
	private static java.util.List<EquipmentStats.Row> rows(int itemId, ItemStatsConfig config) {
		final java.util.List<EquipmentStats.Row> rows = new java.util.ArrayList<>(20);
		if (config.showItemName()) {
			rows.add(new EquipmentStats.Row(name(itemId), NAME_COLOR));
		}
		if (config.showValue()) {
			rows.add(new EquipmentStats.Row("Value: " + format(shopValue(itemId)), TEXT_COLOR));
		}
		if (config.showHighAlchemy()) {
			rows.add(new EquipmentStats.Row("High alch: " + format(ItemPrices.highAlchemy(itemId)), TEXT_COLOR));
		}
		if (config.showPrice()) {
			final int price = ItemPrices.price(itemId);
			// A zero means the bundled table does not know the item; saying
			// "GE: 0" would read as a price rather than as "unknown".
			if (price > 0) {
				rows.add(new EquipmentStats.Row("GE: " + format(price), TEXT_COLOR));
			}
		}
		if (config.showConsumableEffects()) {
			rows.addAll(ConsumableEffects.rows(ItemPrices.canonicalItemId(itemId), levels()));
		}
		if (config.showEquipmentStats()) {
			rows.addAll(equipmentRows(itemId, config));
		}
		return rows;
	}

	/**
	 * The player's base levels, which is what a potion's boost is worked out from
	 * (the server uses the static level, not the boosted one). A bot logging in or
	 * a frame before the levels arrive reads as level 1, so a boost shows its flat
	 * part alone rather than a wrong number.
	 */
	private static int[] levels() {
		return rt4.PlayerSkillXpTable.baseLevels;
	}

	/** The backpack interface, the one whose tab has to be showing for a slot hover. */
	private static final int BACKPACK_INTERFACE = InventoryBounds.INVENTORY_COMPONENT_ID >> 16;
	/** The equipment container (interface 387, child 28) and its fourteen slots. */
	private static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;
	/** Equipment slot -> the appearance part that shows it, or -1 (ring, arrows). */
	private static final int[] APPEARANCE_PART =
		{0, 1, 2, 3, 4, 5, -1, 7, -1, 9, 10, -1, -1, -1};

	/**
	 * The item worn in an equipment slot, or -1. The container is the server's
	 * own fourteen-slot picture and includes the ring and the arrows; before it
	 * has been built the visible appearance carries the other ten slots.
	 */
	private static int wornItem(int slot) {
		final Component container = InterfaceList.getComponent(EQUIPMENT_COMPONENT);
		if (container != null && container.objTypes != null && slot >= 0 && slot < container.objTypes.length) {
			// Container slots hold one past the item id, 0 when empty.
			final int raw = container.objTypes[slot];
			return raw > 0 ? raw - 1 : -1;
		}
		final rt4.Player self = rt4.PlayerList.self;
		if (self == null || self.appearance == null || slot < 0 || slot >= APPEARANCE_PART.length) {
			return -1;
		}
		final int part = APPEARANCE_PART[slot];
		return part < 0 ? -1 : self.appearance.wornItem(part);
	}

	/**
	 * The buff or debuff from wearing the hovered item: its numbers against the
	 * item in the same slot, plus the shield a two-handed weapon displaces (or
	 * the two-handed weapon a shield displaces).
	 */
	/**
	 * True when the item's own definition offers Wield, Wear or Equip. An item with
	 * no such option cannot be equipped, so its equipment bonuses must not be shown
	 * (the server config gives tools and junk like a Saw an equipment slot anyway).
	 */
	private static boolean hasEquipOption(int itemId) {
		final ObjType type = itemType(ItemPrices.canonicalItemId(itemId));
		if (type == null) {
			return false;
		}
		return hasEquipOption(type.iops) || hasEquipOption(type.ops);
	}

	private static boolean hasEquipOption(JagString[] options) {
		if (options == null) {
			return false;
		}
		for (JagString option : options) {
			if (option == null) {
				continue;
			}
			final String text = option.toString().trim().toLowerCase(java.util.Locale.ROOT);
			if (text.startsWith("wield") || text.startsWith("wear") || text.startsWith("equip")) {
				return true;
			}
		}
		return false;
	}

	private static java.util.List<EquipmentStats.Row> equipmentRows(int itemId, ItemStatsConfig config) {
		if (!hasEquipOption(itemId)) {
			return java.util.Collections.emptyList();
		}
		final EquipmentStats.Stats hovered = EquipmentStats.get(itemId);
		if (hovered == null || hovered.slot < 0) {
			return java.util.Collections.emptyList();
		}
		final int worn = wornItem(hovered.slot);
		EquipmentStats.Stats current = null;
		EquipmentStats.Stats extra = null;
		if (hovered.slot == EquipmentStats.SLOT_WEAPON) {
			current = worn < 0 ? EquipmentStats.UNARMED : EquipmentStats.get(worn);
			if (hovered.twoHanded) {
				final int shield = wornItem(EquipmentStats.SLOT_SHIELD);
				extra = shield < 0 ? null : EquipmentStats.get(shield);
			}
		} else if (hovered.slot == EquipmentStats.SLOT_SHIELD) {
			current = worn < 0 ? null : EquipmentStats.get(worn);
			final int weapon = wornItem(EquipmentStats.SLOT_WEAPON);
			final EquipmentStats.Stats weaponStats = weapon < 0 ? null : EquipmentStats.get(weapon);
			if (weaponStats != null && weaponStats.twoHanded) {
				extra = weaponStats;
			}
		} else {
			current = worn < 0 ? null : EquipmentStats.get(worn);
		}
		if (DEBUG_HOVER) {
			final String key = "worn " + worn + " in " + hovered.slot + " for item " + itemId
				+ (extra == null ? "" : ", extra " + extra.slot);
			if (!key.equals(lastEquipmentKey)) {
				System.out.println("Hover: equipment " + key);
				lastEquipmentKey = key;
			}
		}
		return EquipmentStats.compare(hovered, current, extra, config.showWeight(), config.alwaysShowBaseStats());
	}

	/** Last equipment line printed, so -D9lite.debugHover does not repeat it. */
	private static String lastEquipmentKey;

	/**
	 * Item ids by lower-case name, built once from the client's cache table. The
	 * bank, shop and trade windows name an item but never pass its id, so the name
	 * is the only way back to the definition, and several ids share a name (the
	 * noted form, and in this cache a duplicate "Coins" that the price table has
	 * never heard of): the unnoted id with a market price is the one meant.
	 */
	private static final java.util.Map<String, Integer> ITEM_IDS_BY_NAME = new java.util.HashMap<>();

	private static int itemIdByName(String name) {
		if (name == null || name.isEmpty()) {
			return -1;
		}
		if (ITEM_IDS_BY_NAME.isEmpty() && ObjTypeList.archive != null) {
			try {
				for (int id = 0; id < ObjTypeList.capacity; id++) {
					final ObjType type = ObjTypeList.get(id);
					if (type == null || type.name == null) {
						continue;
					}
					final String key = type.name.toString().toLowerCase(java.util.Locale.ROOT);
					final Integer chosen = ITEM_IDS_BY_NAME.get(key);
					if (chosen == null || betterNameOwner(id, chosen)) {
						ITEM_IDS_BY_NAME.put(key, id);
					}
				}
			} catch (RuntimeException e) {
				// A partly built table is still better than none; the next call retries
				// the ids the scan had not reached.
				System.out.println("Item Stats: item names not fully indexed (" + e + ")");
			}
		}
		return ITEM_IDS_BY_NAME.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), -1);
	}

	/**
	 * Whether {@code candidate} is a better owner of a shared name than
	 * {@code chosen}: an unnoted item before its noted form, then an item the price
	 * table knows before one it does not.
	 */
	private static boolean betterNameOwner(int candidate, int chosen) {
		final ObjType a = ObjTypeList.get(candidate);
		final ObjType b = ObjTypeList.get(chosen);
		if (a == null) {
			return false;
		}
		if (b == null) {
			return true;
		}
		if ((a.certtemplate == -1) != (b.certtemplate == -1)) {
			return a.certtemplate == -1;
		}
		final int priceA = ItemPrices.price(candidate);
		final int priceB = ItemPrices.price(chosen);
		return priceA > 0 && priceB <= 0;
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

	/** A dark box at {@code x, y}. */
	private static void drawPanel(OverlayGraphics graphics, java.util.List<EquipmentStats.Row> rows, int x, int y,
		int boxWidth, int boxHeight) {
		graphics.beginCanvasDrawing();
		try {
			graphics.fillRect(x, y, boxWidth, boxHeight, BACKGROUND);
			graphics.drawRect(x, y, boxWidth, boxHeight, BORDER);
			// 9Lite: the game font's y is the BOTTOM of the line box
			// (Font.render: baseY = y - lineHeight), so the first line starts one
			// line height down or the block bleeds out of the top of the box.
			int lineY = y + PADDING + graphics.textHeight() + 1;
			for (EquipmentStats.Row row : rows) {
				graphics.drawStringLeft(row.text, x + PADDING, lineY, row.color);
				lineY += graphics.textHeight() + LINE_GAP;
			}
		} finally {
			graphics.endCanvasDrawing();
		}
	}
}
