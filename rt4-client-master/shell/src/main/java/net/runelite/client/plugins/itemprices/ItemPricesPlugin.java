/*
 * 9Lite item prices plugin (not RuneLite code).
 *
 * RuneLite's ItemPricesPlugin is the behavioural reference: it shows the Grand
 * Exchange price and high alchemy value of the hovered item as a small tooltip,
 * with optional price-each and alchemy-profit lines, hides the tooltip on
 * inventory items by default, and shows it while High Level Alchemy is
 * selected. 9Lite draws the panel itself instead of using RuneLite's tooltip
 * manager, because this client's tooltips belong to the game's interface
 * system.
 *
 * Inventory items come from the same hit-test record ItemStats uses; bank items
 * come from the menu hit-test record MiniMenu.lastBankItem/lastBankSlot, which
 * names the item and the visual bank slot directly. The bank stack size comes
 * from BankPlaceholders, so a placeholders view shows the placeholder count
 * (one) while a real bank item shows its real count.
 *
 * The panel is painted in the top pass at order 101, after Item Stats (order
 * 100), and is moved clear of Item Stats's box, so the two panels do not cover
 * each other when both plugins are on.
 */
package net.runelite.client.plugins.itemprices;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.itemstats.ItemStatsPlugin;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.util.QuantityFormatter;
import rt4.BankPlaceholders;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.Cs1ScriptRunner;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.InventoryBounds;
import rt4.MiniMenu;
import rt4.Node;
import rt4.ObjType;
import rt4.ObjTypeList;

@PluginDescriptor(
	name = "Item Prices",
	description = "Show the Grand Exchange price and high alchemy value of hovered items",
	configName = "itemprices",
	tags = {"price", "value", "alch", "ge", "tooltip", "profit", "coins"},
	enabledByDefault = false
)
public final class ItemPricesPlugin extends Plugin implements OverlayPainter {
	private static final int COINS = 995;
	private static final int NATURE_RUNE = 561;
	private static final int BACKPACK_INTERFACE = InventoryBounds.INVENTORY_INTERFACE;
	private static final int BANK_SIDE_INTERFACE = 763;
	private static final Color BACKGROUND = new Color(0, 0, 0, 190);
	private static final Color BORDER = new Color(90, 90, 90);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color PROFIT_COLOR = new Color(0x33EE33);
	private static final Color LOSS_COLOR = new Color(0xEE3333);
	private static final int PADDING = 4;
	private static final int LINE_GAP = 2;
	private static final int AVOID_GAP = 2;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugItemPrices");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private int drawnX;
	private int drawnY;
	private int drawnWidth;
	private int drawnHeight;
	private String lastDebug;

	public ItemPricesPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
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

	@Override
	public void paint(OverlayGraphics graphics) {
	}

	@Override
	public int paintOrder() {
		return 101;
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		if (drawnWidth > 0) {
			InterfaceList.redrawScreen(drawnX, drawnWidth, drawnY, drawnHeight);
			drawnWidth = 0;
		}
		final String state = paintTooltip(graphics);
		if (DEBUG && !java.util.Objects.equals(state, lastDebug)) {
			System.out.println("Prices: item prices " + state + " at cycle " + rt4.client.loop);
			lastDebug = state;
		}
	}

	/** Draws the panel, or returns a short debug state. */
	private String paintTooltip(OverlayGraphics graphics) {
		if (Cs1ScriptRunner.isMenuOpen) {
			return "off (menu open)";
		}
		if (configManager == null) {
			return "off (no config)";
		}
		final ItemPricesConfig config = configManager.getConfig(ItemPricesConfig.class);
		final int mouseX = rt4.Mouse.lastMouseX;
		final int mouseY = rt4.Mouse.lastMouseY;

		int slot = MiniMenu.inventoryHoverSlot;
		Component inventory = slot < 0 || MiniMenu.inventoryHoverComponentId < 0
			? null : InterfaceList.getComponent(MiniMenu.inventoryHoverComponentId);
		boolean stale = inventory == null || inventory.type != 2;
		if (!stale && InventoryBounds.laidOutThisFrame(inventory)) {
			final Rectangle recorded = InventoryBounds.absoluteSlotBounds(inventory,
				inventory.id >> 16, slot);
			stale = recorded == null || !recorded.contains(mouseX, mouseY);
		}
		if (stale) {
			inventory = InventoryBounds.typeTwoUnder(mouseX, mouseY);
			slot = inventory == null ? -1 : InventoryBounds.slotAtScreen(inventory,
				inventory.id >> 16, mouseX, mouseY);
		}
		if (inventory != null && (inventory.id >> 16) == BACKPACK_INTERFACE
			&& !InterfaceList.isTabPaneShown(BACKPACK_INTERFACE)) {
			inventory = null;
		}
		if (inventory != null && inventory.type == 2 && slot >= 0
			&& InventoryBounds.laidOutThisFrame(inventory)) {
			final int iface = inventory.id >> 16;
			final Rectangle bounds = InventoryBounds.absoluteSlotBounds(inventory, iface, slot);
			final int itemId = InventoryBounds.itemAt(inventory, slot);
			if (bounds != null && bounds.contains(mouseX, mouseY) && itemId >= 0
				&& (iface == BACKPACK_INTERFACE || iface == BANK_SIDE_INTERFACE)) {
				if (!showInventory(config, isAlching())) {
					return "off (inventory hidden)";
				}
				int quantity = 1;
				if (inventory.objCounts != null && slot < inventory.objCounts.length
					&& inventory.objCounts[slot] > 0) {
					quantity = inventory.objCounts[slot];
				}
				return drawForItem(graphics, itemId, quantity, config, "inventory");
			}
		}

		if (!isBankOpen()) {
			return "off (no bank)";
		}
		if (MiniMenu.lastBankItem < 0 || MiniMenu.lastBankSlot < 0) {
			return "off (no bank item)";
		}
		if (!bankItemHovered()) {
			return "off (bank item stale)";
		}
		int quantity = BankPlaceholders.virtualItemCount(MiniMenu.lastBankSlot);
		if (quantity <= 0) {
			quantity = rawBankQuantity(MiniMenu.lastBankItem);
		}
		if (quantity <= 0) {
			quantity = 1;
		}
		return drawForItem(graphics, MiniMenu.lastBankItem, quantity, config, "bank");
	}

	/** Whether the current menu was built for the last hovered bank slot. */
	private static boolean bankItemHovered() {
		for (int i = 0; i < MiniMenu.size; i++) {
			if (MiniMenu.intArgs2[i] == BankPlaceholders.BANK_MENU_COMPONENT_ID
				&& MiniMenu.intArgs1[i] == MiniMenu.lastBankSlot
				&& MiniMenu.isInterfaceOption(i)) {
				return true;
			}
		}
		return false;
	}

	/** A fallback count from the raw bank container when the virtual view is empty. */
	private static int rawBankQuantity(int itemId) {
		final Inv bank = (Inv) Inv.objectContainerCache.get(BankPlaceholders.BANK_CONTAINER);
		if (bank == null || bank.objectIds == null) {
			return 0;
		}
		long total = 0;
		for (int i = 0; i < bank.objectIds.length; i++) {
			if (bank.objectIds[i] != itemId) {
				continue;
			}
			final int count = bank.objectStackSizes != null && i < bank.objectStackSizes.length
				? bank.objectStackSizes[i] : 1;
			total += Math.max(1, count);
		}
		return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
	}

	/** Whether bank interface 762 is open. */
	private static boolean isBankOpen() {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer
				&& ((ComponentPointer) node).interfaceId == BankPlaceholders.BANK_INTERFACE) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether High Level Alchemy is the selected spell. The menu's own rows name
	 * the spell being cast, so no separate spell state is needed.
	 */
	private static boolean isAlching() {
		for (int i = 0; i < MiniMenu.size; i++) {
			final String op = MiniMenu.ops[i] == null ? "" : MiniMenu.ops[i].toString();
			final String base = MiniMenu.opBases[i] == null ? "" : MiniMenu.opBases[i].toString();
			if (op.contains("High Level Alchemy") || base.contains("High Level Alchemy")) {
				return true;
			}
		}
		return false;
	}

	/** RuneLite's inventory rule: hidden by default, shown while alching if allowed. */
	static boolean showInventory(ItemPricesConfig config, boolean alching) {
		if (!config.hideInventory()) {
			return true;
		}
		return alching && config.showWhileAlching();
	}

	/** Draws the panel and marks its rectangle for the next frame. */
	private String drawForItem(OverlayGraphics graphics, int itemId, int quantity,
		ItemPricesConfig config, String source) {
		final List<Line> rows = tooltipRows(itemId, quantity, config);
		if (rows.isEmpty()) {
			return "off (no price lines)";
		}
		int width = 0;
		for (Line row : rows) {
			width = Math.max(width, graphics.textWidth(row.text));
		}
		final int lineHeight = graphics.textHeight() + LINE_GAP;
		final int boxWidth = width + PADDING * 2;
		final int boxHeight = rows.size() * lineHeight + PADDING * 2 - LINE_GAP;
		final int[] origin = place(graphics.getMouseX(), graphics.getMouseY(), boxWidth, boxHeight,
			rt4.LiteOverlay.width(), rt4.LiteOverlay.height(), ItemStatsPlugin.lastDrawnPanel(),
			"bank".equals(source));
		drawPanel(graphics, rows, origin[0], origin[1], boxWidth, boxHeight);
		InterfaceList.redrawScreen(origin[0], boxWidth, origin[1], boxHeight);
		drawnX = origin[0];
		drawnY = origin[1];
		drawnWidth = boxWidth;
		drawnHeight = boxHeight;
		return "on (" + source + " item=" + itemId + " qty=" + quantity + " rows=" + rows.size() + ")";
	}

	/**
	 * Where the panel goes: Item Stats's own placement for an inventory item, or
	 * above the pointer for a bank item (the bank's own hover label sits below
	 * the pointer there). The result is moved clear of Item Stats's box when the
	 * two would overlap. Tries below, above, right and left of that box, then
	 * keeps the result on the canvas.
	 */
	static int[] place(int mouseX, int mouseY, int boxWidth, int boxHeight,
		int canvasWidth, int canvasHeight, Rectangle avoid, boolean abovePointer) {
		final int[] base = abovePointer
			? aboveOrigin(mouseX, mouseY, boxWidth, boxHeight, canvasWidth, canvasHeight)
			: ItemStatsPlugin.origin(mouseX, mouseY, boxWidth, boxHeight, canvasWidth, canvasHeight);
		if (avoid == null || !intersects(base[0], base[1], boxWidth, boxHeight, avoid)) {
			return base;
		}
		final int[][] candidates = {
			{base[0], avoid.y + avoid.height + AVOID_GAP},
			{base[0], avoid.y - boxHeight - AVOID_GAP},
			{avoid.x + avoid.width + AVOID_GAP, base[1]},
			{avoid.x - boxWidth - AVOID_GAP, base[1]},
		};
		for (int[] candidate : candidates) {
			final int x = Math.max(2, Math.min(candidate[0], canvasWidth - 2 - boxWidth));
			final int y = Math.max(2, Math.min(candidate[1], canvasHeight - 2 - boxHeight));
			if (x >= 2 && y >= 2 && x + boxWidth <= canvasWidth - 2
				&& y + boxHeight <= canvasHeight - 2
				&& !intersects(x, y, boxWidth, boxHeight, avoid)) {
				return new int[]{x, y};
			}
		}
		return base;
	}

	/** Above the pointer to the right, flipped below when there is no room above. */
	static int[] aboveOrigin(int mouseX, int mouseY, int boxWidth, int boxHeight,
		int canvasWidth, int canvasHeight) {
		int x = mouseX + 12;
		if (x + boxWidth > canvasWidth - 2) {
			x = mouseX - 12 - boxWidth;
		}
		int y = mouseY - 12 - boxHeight;
		if (y < 2) {
			y = mouseY + 12;
		}
		x = Math.max(2, Math.min(x, canvasWidth - 2 - boxWidth));
		y = Math.max(2, Math.min(y, canvasHeight - 2 - boxHeight));
		return new int[]{x, y};
	}

	private static boolean intersects(int x, int y, int width, int height, Rectangle other) {
		return x < other.x + other.width && x + width > other.x
			&& y < other.y + other.height && y + height > other.y;
	}

	/** One drawn row: the text and its colour. */
	static final class Line {
		final String text;
		final Color color;

		Line(String text, Color color) {
			this.text = text;
			this.color = color;
		}
	}

	/**
	 * The price lines for one item stack, following RuneLite's ItemPricesOverlay:
	 * coins are shown as "N gp"; a stack shows the total and, when Show price
	 * each is on, the unit price in brackets; zero GE or HA values are skipped;
	 * the profit line uses high alchemy minus the GE price minus a nature rune.
	 */
	static List<Line> tooltipRows(int itemId, int quantity, ItemPricesConfig config) {
		final int id = ItemPrices.canonicalItemId(itemId);
		final long qty = Math.max(1, quantity);
		if (id == COINS) {
			return Collections.singletonList(new Line(QuantityFormatter.formatNumber(qty) + " gp", TEXT_COLOR));
		}
		final ObjType type = itemType(id);
		if (type != null && type.cost <= 0) {
			return Collections.emptyList();
		}
		final int gePrice = ItemPrices.price(id);
		final int haPrice = ItemPrices.highAlchemy(id);
		final List<Line> rows = new ArrayList<>(3);
		if (config.showGEPrice() && gePrice > 0) {
			final String each = config.showEA() && qty > 1
				? " (" + QuantityFormatter.quantityToStackSize(gePrice) + " ea)" : "";
			rows.add(new Line("GE: " + QuantityFormatter.quantityToStackSize((long) gePrice * qty)
				+ " gp" + each, TEXT_COLOR));
		}
		if (config.showHAValue() && haPrice > 0) {
			final String each = config.showEA() && qty > 1
				? " (" + QuantityFormatter.quantityToStackSize(haPrice) + " ea)" : "";
			rows.add(new Line("HA: " + QuantityFormatter.quantityToStackSize((long) haPrice * qty)
				+ " gp" + each, TEXT_COLOR));
			if (config.showAlchProfit() && gePrice > 0) {
				final long unit = (long) haPrice - gePrice - ItemPrices.price(NATURE_RUNE);
				if (unit != 0) {
					final String eachProfit = config.showEA() && qty > 1
						? " (" + unit + " ea)" : "";
					rows.add(new Line("HA Profit: " + (unit * qty) + " gp" + eachProfit,
						unit > 0 ? PROFIT_COLOR : LOSS_COLOR));
				}
			}
		}
		return rows;
	}

	/** The item's definition from the client's cache table, or null. */
	private static ObjType itemType(int itemId) {
		final ObjType cached = (ObjType) ObjTypeList.types.get(itemId);
		if (cached != null) {
			return cached;
		}
		return ObjTypeList.archive == null ? null : ObjTypeList.get(itemId);
	}

	private static void drawPanel(OverlayGraphics graphics, List<Line> rows, int x, int y,
		int boxWidth, int boxHeight) {
		graphics.beginCanvasDrawing();
		try {
			graphics.fillRect(x, y, boxWidth, boxHeight, BACKGROUND);
			graphics.drawRect(x, y, boxWidth, boxHeight, BORDER);
			int lineY = y + PADDING + graphics.textHeight() + 1;
			for (Line row : rows) {
				graphics.drawStringLeft(row.text, x + PADDING, lineY, row.color);
				lineY += graphics.textHeight() + LINE_GAP;
			}
		} finally {
			graphics.endCanvasDrawing();
		}
	}

	/** Config defaults checked in headless tests, without a loaded config manager. */
	private static final class Defaults implements ItemPricesConfig {
		@Override
		public boolean showGEPrice() {
			return true;
		}

		@Override
		public boolean showHAValue() {
			return true;
		}

		@Override
		public boolean showEA() {
			return true;
		}

		@Override
		public boolean hideInventory() {
			return true;
		}

		@Override
		public boolean showAlchProfit() {
			return false;
		}

		@Override
		public boolean showWhileAlching() {
			return true;
		}
	}

	private static final class Options implements ItemPricesConfig {
		boolean ge = true;
		boolean ha = true;
		boolean ea = true;
		boolean hide = true;
		boolean profit = false;
		boolean whileAlching = true;

		@Override
		public boolean showGEPrice() {
			return ge;
		}

		@Override
		public boolean showHAValue() {
			return ha;
		}

		@Override
		public boolean showEA() {
			return ea;
		}

		@Override
		public boolean hideInventory() {
			return hide;
		}

		@Override
		public boolean showAlchProfit() {
			return profit;
		}

		@Override
		public boolean showWhileAlching() {
			return whileAlching;
		}
	}

	/** Headless checks for --item-prices-test: options, rows, coins, visibility, placement. */
	public static String itemPricesTestSummary() {
		boolean defaults = true;
		final ItemPricesConfig def = new Defaults();
		defaults &= def.showGEPrice() && def.showHAValue() && def.showEA()
			&& def.hideInventory() && !def.showAlchProfit() && def.showWhileAlching();
		defaults &= ItemPricesConfig.GROUP.equals("itemprices");
		defaults &= "showGEPrice".equals(keyName("showGEPrice"))
			&& "showHAValue".equals(keyName("showHAValue"))
			&& "showEA".equals(keyName("showEA"))
			&& "hideInventory".equals(keyName("hideInventory"))
			&& "showAlchProfit".equals(keyName("showAlchProfit"))
			&& "showWhileAlching".equals(keyName("showWhileAlching"));

		final ObjType shrimp = new ObjType();
		shrimp.cost = 100;
		shrimp.name = rt4.JagString.of("Shrimps");
		ObjTypeList.types.put(shrimp, 315L);
		final ObjType noted = new ObjType();
		noted.cost = 100;
		noted.certtemplate = 0;
		noted.certlink = 315;
		noted.name = rt4.JagString.of("Shrimps");
		ObjTypeList.types.put(noted, 990315L);

		boolean rowsOk = false;
		boolean notedOk = false;
		boolean eaOk = false;
		boolean haOnlyOk = false;
		boolean profitOk = false;
		boolean zeroOk = false;
		boolean coinsOk = false;
		final Options options = new Options();
		try {
			final int ge = ItemPrices.price(315);
			final int ha = ItemPrices.highAlchemy(315);
			List<Line> rows = tooltipRows(315, 10, options);
			rowsOk = rows.size() == 2
				&& ("GE: " + QuantityFormatter.quantityToStackSize(ge * 10L) + " gp ("
					+ QuantityFormatter.quantityToStackSize(ge) + " ea)").equals(rows.get(0).text)
				&& ("HA: " + QuantityFormatter.quantityToStackSize(ha * 10L) + " gp ("
					+ QuantityFormatter.quantityToStackSize(ha) + " ea)").equals(rows.get(1).text);

			List<Line> notedRows = tooltipRows(990315, 5, options);
			notedOk = notedRows.size() == 2 && notedRows.get(0).text.startsWith("GE: ")
				&& notedRows.get(1).text.startsWith("HA: ");

			List<Line> single = tooltipRows(315, 1, options);
			options.ea = false;
			options.profit = true;
			List<Line> profitRows = tooltipRows(315, 10, options);
			final long unit = (long) ha - ge - ItemPrices.price(NATURE_RUNE);
			eaOk = single.size() == 2 && !single.get(0).text.contains(" ea)")
				&& !profitRows.isEmpty() && !profitRows.get(0).text.contains(" ea)");
			profitOk = profitRows.size() == (unit == 0 ? 2 : 3)
				&& (unit == 0 || ("HA Profit: " + unit * 10 + " gp").equals(profitRows.get(2).text))
				&& (unit == 0 || (unit > 0 ? PROFIT_COLOR : LOSS_COLOR).equals(profitRows.get(2).color));

			options.ge = false;
			options.ha = true;
			options.ea = true;
			options.profit = false;
			List<Line> haOnly = tooltipRows(315, 10, options);
			haOnlyOk = haOnly.size() == 1 && haOnly.get(0).text.startsWith("HA: ");

			options.ha = false;
			zeroOk = tooltipRows(315, 10, options).isEmpty();

			List<Line> coinRows = tooltipRows(995, 12345, options);
			coinsOk = coinRows.size() == 1 && "12,345 gp".equals(coinRows.get(0).text);
		} finally {
			ObjTypeList.types.remove(315L);
			ObjTypeList.types.remove(990315L);
		}

		final Options inv = new Options();
		boolean inventoryOk = !showInventory(inv, false) && showInventory(inv, true);
		inv.hide = false;
		inventoryOk = inventoryOk && showInventory(inv, false);
		inv.hide = true;
		inv.whileAlching = false;
		inventoryOk = inventoryOk && !showInventory(inv, true);

		int[] plain = place(5, 5, 120, 60, 1280, 800, null, false);
		int[] plainExpected = ItemStatsPlugin.origin(5, 5, 120, 60, 1280, 800);
		int[] above = place(55, 104, 120, 60, 765, 503, null, true);
		Rectangle stats = new Rectangle(20, 30, 150, 100);
		int[] moved = place(5, 5, 120, 60, 1280, 800, stats, false);
		boolean placementOk = plain[0] == plainExpected[0] && plain[1] == plainExpected[1]
			&& above[0] == 67 && above[1] == 32
			&& !intersects(moved[0], moved[1], 120, 60, stats)
			&& moved[0] >= 2 && moved[1] >= 2 && moved[0] + 120 <= 1278 && moved[1] + 60 <= 798;

		return "defaults=" + defaults + " rows=" + rowsOk + " noted=" + notedOk
			+ " ea=" + eaOk + " haOnly=" + haOnlyOk + " profit=" + profitOk
			+ " zero=" + zeroOk + " coins=" + coinsOk + " inventory=" + inventoryOk
			+ " placement=" + placementOk;
	}

	private static String keyName(String method) {
		try {
			return ItemPricesConfig.class.getMethod(method).getAnnotation(ConfigItem.class).keyName();
		} catch (NoSuchMethodException e) {
			return "";
		}
	}
}
