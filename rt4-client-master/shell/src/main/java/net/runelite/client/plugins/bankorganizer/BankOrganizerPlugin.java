/*
 * 9Lite bank organizer plugin (not RuneLite code).
 */
package net.runelite.client.plugins.bankorganizer;

import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.itemstats.EquipmentStats;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.BankOrganizer;
import rt4.BankPlaceholders;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.Node;
import rt4.InterfaceList;
import rt4.InventoryBounds;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.VarpDomain;

@PluginDescriptor(
	name = "Bank Organizer",
	description = "Adds Sort and Unsort buttons to the bank to put items into sorted tabs",
	configName = "bankorganizer",
	tags = {"bank", "sort", "organizer", "tabs", "items"},
	enabledByDefault = true
)
public final class BankOrganizerPlugin extends Plugin implements OverlayPainter, OverlayLayer.MouseConsumer {
	private static final String GROUP = "bankorganizer";
	private static final String KEY = "layout";
	private static final int BANK_INTERFACE = BankPlaceholders.BANK_INTERFACE;
	private static final int TITLE_COMPONENT = (BANK_INTERFACE << 16) | 24;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugBankOrganizer");

	private static final Color BUTTON_FILL = new Color(62, 51, 39, 245);
	private static final Color BUTTON_HOVER = new Color(88, 72, 52, 255);
	private static final Color BUTTON_BORDER = new Color(138, 122, 92);
	private static final Color BUTTON_TEXT = new Color(255, 235, 180);
	private static final int SORT_WIDTH = 48;
	private static final int UNSORT_WIDTH = 58;
	private static final int BUTTON_HEIGHT = 22;
	private static final int BUTTON_GAP = 6;
	private static final int BUTTON_MARGIN = 8;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private String lastSaved = "";
	private String lastApplied = "";
	private boolean drawnLast;
	private static boolean boundsLogged;

	public BankOrganizerPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		String saved = configManager.getConfiguration(GROUP, KEY);
		if (saved == null) {
			saved = "";
		}
		BankOrganizer.restore(saved);
		lastSaved = saved;
		overlayLayer.addPainter(this);
		overlayLayer.addMouseConsumer(this);
		if (DEBUG) {
			System.out.println("BankOrganizer: started layout=" + (lastSaved.isEmpty() ? "(none)" : lastSaved));
		}
	}

	@Override
	public void shutDown() {
		persist();
		BankOrganizer.stop();
		overlayLayer.removePainter(this);
		overlayLayer.removeMouseConsumer(this);
		drawnLast = false;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		BankOrganizer.update();
		persist();
	}

	private void persist() {
		final String saved = BankOrganizer.saveConfig();
		if (!saved.equals(lastSaved)) {
			lastSaved = saved;
			if (saved.isEmpty()) {
				configManager.unsetConfiguration(GROUP, KEY);
			} else {
				configManager.setConfiguration(GROUP, KEY, saved);
			}
		}
	}

	/** Reads a loaded component without asking InterfaceList to reload a closed interface. */
	private static Component rawComponent(int id) {
		final Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		final int parent = id >>> 16;
		final int child = id & 0xFFFF;
		if (parent < 0 || parent >= all.length || all[parent] == null
			|| child >= all[parent].length) {
			return null;
		}
		return all[parent][child];
	}

	private static String describe(Component component) {
		if (component == null) {
			return "null";
		}
		return "id=" + (component.id >>> 16) + "/" + (component.id & 0xFFFF)
			+ " type=" + component.type + " x=" + component.x + " y=" + component.y
			+ " w=" + component.width + " h=" + component.height;
	}

	/** @return the canvas rectangle of the bank window, or null when it is not open. */
	private static int[] bankBounds() {
		if (!isBankOpen()) {
			return null;
		}
		final Component root = rawComponent(BANK_INTERFACE << 16);
		final Component title = rawComponent(TITLE_COMPONENT);
		final Point origin = InventoryBounds.origin(BANK_INTERFACE);
		if (origin == null) {
			return null;
		}
		final int left = origin.x + (root != null ? root.x : 17);
		final int top = origin.y + (root != null ? root.y : 25);
		final int width = root != null && root.width > 0 ? root.width : 488;
		final int height = root != null && root.height > 0 ? root.height : 305;
		if (DEBUG && !boundsLogged) {
			boundsLogged = true;
			System.out.println("BankOrganizer: origin=" + origin + " root=" + describe(root)
				+ " title=" + describe(title) + " buttons="
				+ Arrays.toString(new int[]{left, top, width, height}));
		}
		return new int[]{left, top, width, height};
	}

	private static int[] sortBounds() {
		final int[] bank = bankBounds();
		if (bank == null) {
			return null;
		}
		final int x = bank[0] + bank[2] - BUTTON_MARGIN - SORT_WIDTH - BUTTON_GAP - UNSORT_WIDTH;
		final int y = bank[1] + bank[3] - BUTTON_MARGIN - BUTTON_HEIGHT;
		return new int[]{x, y, SORT_WIDTH, BUTTON_HEIGHT};
	}

	private static int[] unsortBounds() {
		final int[] sort = sortBounds();
		if (sort == null) {
			return null;
		}
		return new int[]{sort[0] + SORT_WIDTH + BUTTON_GAP, sort[1], UNSORT_WIDTH, BUTTON_HEIGHT};
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		// The bank buttons draw in the top pass, over the interfaces.
	}

	@Override
	public int paintOrder() {
		return 90;
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		final int[] sort = sortBounds();
		if (sort == null) {
			drawnLast = false;
			boundsLogged = false;
			return;
		}
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		drawButton(graphics, sort, "Sort", mouseX, mouseY);
		final int[] unsort = unsortBounds();
		if (unsort != null) {
			drawButton(graphics, unsort, "Unsort", mouseX, mouseY);
		}
		drawnLast = true;
	}

	private static void drawButton(OverlayGraphics graphics, int[] rect, String label, int mouseX, int mouseY) {
		final boolean hover = mouseX >= rect[0] && mouseX < rect[0] + rect[2]
			&& mouseY >= rect[1] && mouseY < rect[1] + rect[3];
		graphics.fillRect(rect[0], rect[1], rect[2], rect[3], hover ? BUTTON_HOVER : BUTTON_FILL);
		graphics.drawRect(rect[0], rect[1], rect[2], rect[3], BUTTON_BORDER);
		graphics.drawStringCentred(label, rect[0] + rect[2] / 2,
			rect[1] + rect[3] / 2 + graphics.textHeight() / 2 - 1, BUTTON_TEXT);
	}

	@Override
	public boolean mousePressed(int x, int y, int button) {
		if (button != 1 || !isBankOpen()) {
			return false;
		}
		final int[] sort = sortBounds();
		if (sort != null && contains(sort, x, y)) {
			sortBank();
			return true;
		}
		final int[] unsort = unsortBounds();
		if (unsort != null && contains(unsort, x, y)) {
			unsortBank();
			return true;
		}
		return false;
	}

	private static boolean contains(int[] rect, int x, int y) {
		return x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3];
	}

	private static boolean isBankOpen() {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer
				&& ((ComponentPointer) node).interfaceId == BANK_INTERFACE) {
				return true;
			}
		}
		return false;
	}

	private void sortBank() {
		final int[] itemIds = bankItemIds();
		if (itemIds.length == 0) {
			return;
		}
		final int[] tabs = new int[itemIds.length];
		final List<PlanItem> items = new ArrayList<>(itemIds.length);
		for (int id : itemIds) {
			items.add(classify(id));
		}
		items.sort(planComparator());
		final int[] ordered = new int[items.size()];
		for (int i = 0; i < items.size(); i++) {
			final PlanItem item = items.get(i);
			ordered[i] = item.itemId;
			tabs[i] = item.tab;
		}
		BankOrganizer.organize(ordered, tabs);
		lastApplied = BankOrganizer.saveConfig();
		if (DEBUG) {
			System.out.println("BankOrganizer: sorted " + ordered.length + " items, layout="
				+ lastApplied);
			for (PlanItem item : items) {
				System.out.println("BankOrganizer: item tab=" + item.tab + " style=" + item.style
					+ " slot=" + item.slot + " quality=" + item.quality + " id=" + item.itemId
					+ " name=" + item.name);
			}
			final StringBuilder counts = new StringBuilder();
			for (int t = 1; t <= 8; t++) {
				counts.append(' ').append(VarpDomain.getVarbit(4884 + t));
			}
			System.out.println("BankOrganizer: tab counts" + counts);
		}
	}

	private void unsortBank() {
		final int[] itemIds = bankItemIds();
		BankOrganizer.unsort(itemIds);
		lastApplied = BankOrganizer.saveConfig();
		if (DEBUG) {
			final StringBuilder counts = new StringBuilder();
			for (int t = 1; t <= 8; t++) {
				counts.append(' ').append(VarpDomain.getVarbit(4884 + t));
			}
			System.out.println("BankOrganizer: unsorted " + itemIds.length + " items, tab counts"
				+ counts);
		}
	}

	private static int[] bankItemIds() {
		final int n = BankPlaceholders.viewSize();
		final List<Integer> ids = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			final int id = BankPlaceholders.virtualItemType(i);
			if (id >= 0 && !ids.contains(id)) {
				ids.add(id);
			}
		}
		final int[] result = new int[ids.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = ids.get(i);
		}
		return result;
	}

	static final int TAB_COMBAT = 1;
	static final int TAB_SUPPLIES = 2;
	static final int TAB_RUNES = 3;
	static final int TAB_MINING = 4;
	static final int TAB_WOOD = 5;
	static final int TAB_FISH = 6;
	static final int TAB_FARM = 7;
	static final int TAB_CRAFT = 8;
	static final int TAB_MAIN = 0;

	static final class PlanItem {
		final int itemId;
		final String name;
		final int tab;
		final int style;
		final int slot;
		final long quality;

		PlanItem(int itemId, String name, int tab, int style, int slot, long quality) {
			this.itemId = itemId;
			this.name = name;
			this.tab = tab;
			this.style = style;
			this.slot = slot;
			this.quality = quality;
		}
	}

	private static Comparator<PlanItem> planComparator() {
		return (a, b) -> {
			int byTab = Integer.compare(tabRank(a.tab), tabRank(b.tab));
			if (byTab != 0) {
				return byTab;
			}
			if (a.tab == TAB_COMBAT) {
				int byStyle = Integer.compare(a.style, b.style);
				if (byStyle != 0) {
					return byStyle;
				}
				int bySlot = Integer.compare(a.slot, b.slot);
				if (bySlot != 0) {
					return bySlot;
				}
			}
			int byQuality = Long.compare(a.quality, b.quality);
			if (byQuality != 0) {
				return byQuality;
			}
			int byName = a.name.compareTo(b.name);
			if (byName != 0) {
				return byName;
			}
			return Integer.compare(a.itemId, b.itemId);
		};
	}

	private static int tabRank(int tab) {
		return tab <= 0 || tab > BankOrganizer.TAB_COUNT_MAX ? BankOrganizer.TAB_COUNT_MAX + 1 : tab;
	}

	static PlanItem classify(int itemId) {
		final int canonical = ItemPrices.canonicalItemId(itemId);
		final ObjType type = ObjTypeList.get(canonical);
		String name = type == null ? "" : type.name.toString();
		final String n = name.toLowerCase(Locale.ROOT);
		final EquipmentStats.Stats stats = EquipmentStats.get(canonical);
		final long quality = ItemPrices.value(itemId) > 0 ? ItemPrices.value(itemId)
			: (type == null ? 0 : type.cost);
		int tab = TAB_MAIN;
		int style = 0;
		int slot = 99;

		if (hasWord(n, "pickaxe") || hasWord(n, "ore") || hasWord(n, "bar") || hasWord(n, "coal")
			|| hasWord(n, "clay") || hasWord(n, "essence") || hasWord(n, "anvil")
			|| hasWord(n, "hammer") || hasWord(n, "furnace")) {
			tab = TAB_MINING;
		} else if (hasWord(n, "axe") || hasWord(n, "hatchet") || hasWord(n, "tinderbox")
			|| hasWord(n, "logs") || hasWord(n, "log") || hasWord(n, "bowstring")
			|| hasPhrase(n, "bow string") || hasWord(n, "shaft") || hasWord(n, "unstrung")
			|| hasWord(n, "feather") || n.equals("knife") || hasWord(n, "flax")) {
			tab = TAB_WOOD;
		} else if (hasWord(n, "seed") || hasWord(n, "seeds") || hasWord(n, "sapling")
			|| hasWord(n, "compost") || hasWord(n, "herb") || hasWord(n, "grimy")
			|| hasWord(n, "clean") || hasWord(n, "vial") || hasWord(n, "dibber")
			|| hasWord(n, "rake") || hasWord(n, "spade") || hasWord(n, "watering")
			|| hasWord(n, "secateurs") || hasWord(n, "trowel") || hasWord(n, "weed")
			|| hasWord(n, "leaf")) {
			tab = TAB_FARM;
		} else if (hasWord(n, "raw") || hasWord(n, "fish") || hasWord(n, "rod")
			|| hasWord(n, "net") || hasWord(n, "harpoon") || hasWord(n, "bait")
			|| hasWord(n, "flour") || hasWord(n, "dough") || hasWord(n, "egg")
			|| hasWord(n, "milk") || hasWord(n, "potato") || hasWord(n, "onion")
			|| hasWord(n, "tomato") || hasWord(n, "cabbage") || hasWord(n, "banana")
			|| hasWord(n, "cheese")) {
			tab = TAB_FISH;
		} else if (n.endsWith(" rune") || n.equals("rune") || hasWord(n, "talisman")
			|| hasWord(n, "arrow") || hasWord(n, "arrows") || hasWord(n, "bolt")
			|| hasWord(n, "bolts") || hasWord(n, "dart") || hasWord(n, "darts")
			|| hasWord(n, "javelin") || hasWord(n, "javelins") || hasWord(n, "cannonball")
			|| hasWord(n, "throwing") || n.endsWith(" knife")) {
			tab = TAB_RUNES;
		} else if (isConsumable(n)) {
			tab = TAB_SUPPLIES;
		} else if (stats != null && stats.slot >= 0) {
			tab = TAB_COMBAT;
			style = combatStyle(stats);
			slot = slotRank(stats.slot);
		} else if (hasWord(n, "sword") || hasWord(n, "scimitar") || hasWord(n, "dagger")
			|| hasWord(n, "mace") || hasWord(n, "whip") || hasWord(n, "staff")
			|| hasWord(n, "bow") || hasWord(n, "crossbow") || hasWord(n, "halberd")
			|| hasWord(n, "spear") || hasWord(n, "shield") || hasWord(n, "helm")
			|| hasWord(n, "helmet") || hasWord(n, "platebody") || hasWord(n, "platelegs")
			|| hasWord(n, "plateskirt") || hasWord(n, "chainbody") || hasWord(n, "kiteshield")) {
			tab = TAB_COMBAT;
			slot = 80;
		} else if (n.endsWith("hide") || hasWord(n, "leather") || hasWord(n, "gem")
			|| hasWord(n, "sapphire") || hasWord(n, "emerald") || hasWord(n, "ruby")
			|| hasWord(n, "diamond") || hasWord(n, "dragonstone") || hasWord(n, "chisel")
			|| hasWord(n, "needle") || hasWord(n, "thread") || hasWord(n, "wool")
			|| hasWord(n, "trap") || hasWord(n, "snare") || hasWord(n, "impling")
			|| hasWord(n, "butterfly") || hasWord(n, "jar") || hasWord(n, "hunter")
			|| hasWord(n, "mould")) {
			tab = TAB_CRAFT;
		}
		return new PlanItem(itemId, name, tab, style, slot, quality);
	}

	private static boolean isConsumable(String n) {
		if (hasWord(n, "potion") || hasWord(n, "brew") || hasWord(n, "restore")
			|| hasWord(n, "antidote") || hasWord(n, "sanfew")
			|| n.matches(".*\\([1-4]\\).*")) {
			return true;
		}
		return hasWord(n, "cake") || hasWord(n, "bread") || hasWord(n, "pie")
			|| hasWord(n, "pizza") || hasWord(n, "stew") || hasWord(n, "curry")
			|| hasWord(n, "kebab") || hasWord(n, "cooked") || hasWord(n, "lobster")
			|| hasWord(n, "swordfish") || hasWord(n, "shark") || hasWord(n, "trout")
			|| hasWord(n, "salmon") || hasWord(n, "tuna") || hasWord(n, "herring")
			|| hasWord(n, "sardine") || hasWord(n, "anchovies") || hasWord(n, "shrimps")
			|| hasWord(n, "monkfish") || hasWord(n, "anglerfish") || hasWord(n, "karambwan")
			|| hasWord(n, "meat") || hasWord(n, "chicken");
	}

	private static int combatStyle(EquipmentStats.Stats stats) {
		final int melee = Math.max(stats.bonus[EquipmentStats.STAB],
			Math.max(stats.bonus[EquipmentStats.SLASH], stats.bonus[EquipmentStats.CRUSH]));
		final int ranged = stats.bonus[EquipmentStats.RANGE];
		final int magic = stats.bonus[EquipmentStats.MAGIC];
		if (magic > melee && magic > ranged) {
			return 2;
		}
		if (ranged > melee && ranged > magic) {
			return 1;
		}
		return 0;
	}

	private static int slotRank(int slot) {
		switch (slot) {
			case EquipmentStats.SLOT_WEAPON: return 0;
			case EquipmentStats.SLOT_SHIELD: return 1;
			case EquipmentStats.SLOT_HAT: return 2;
			case EquipmentStats.SLOT_CHEST: return 3;
			case EquipmentStats.SLOT_LEGS: return 4;
			case EquipmentStats.SLOT_HANDS: return 5;
			case EquipmentStats.SLOT_FEET: return 6;
			case EquipmentStats.SLOT_CAPE: return 7;
			case EquipmentStats.SLOT_AMULET: return 8;
			case EquipmentStats.SLOT_RING: return 9;
			case EquipmentStats.SLOT_ARROWS: return 10;
			default: return 20;
		}
	}

	private static boolean hasWord(String text, String word) {
		for (String token : text.split("[^a-z0-9]+")) {
			if (token.equals(word)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasPhrase(String text, String phrase) {
		return text.contains(phrase);
	}
}
