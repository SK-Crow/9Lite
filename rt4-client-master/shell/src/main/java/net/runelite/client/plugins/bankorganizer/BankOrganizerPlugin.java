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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
	private static final String SORTED_KEY = "sorted";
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
	private boolean autoSortActive;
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
		final String savedSorted = configManager.getConfiguration(GROUP, SORTED_KEY);
		autoSortActive = savedSorted != null ? Boolean.parseBoolean(savedSorted)
			: BankOrganizer.hasTabbedLayout();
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
		if (autoSortActive && BankOrganizer.hasLayout()
			&& configManager.getConfig(BankOrganizerConfig.class).autoSort()) {
			autoSortNewItems();
		}
		persist();
	}

	/** Inserts bank items that are not in the saved layout, without pressing Sort. */
	private void autoSortNewItems() {
		final int[] ids = bankItemIds();
		if (ids.length == 0) {
			return;
		}
		final int[][] merged = autoSortLayout(BankOrganizer.layoutEntries(), ids);
		if (merged == null) {
			return;
		}
		BankOrganizer.organize(merged[0], merged[1]);
		lastApplied = BankOrganizer.saveConfig();
		if (DEBUG) {
			System.out.println("BankOrganizer: auto-sorted " + merged[0].length
				+ " items, layout=" + lastApplied);
		}
	}

	private void setAutoSortActive(boolean active) {
		autoSortActive = active;
		if (active) {
			configManager.setConfiguration(GROUP, SORTED_KEY, true);
		} else {
			configManager.unsetConfiguration(GROUP, SORTED_KEY);
		}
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
		setAutoSortActive(true);
		lastApplied = BankOrganizer.saveConfig();
		if (DEBUG) {
			System.out.println("BankOrganizer: sorted " + ordered.length + " items, layout="
				+ lastApplied);
			for (PlanItem item : items) {
				System.out.println("BankOrganizer: item tab=" + item.tab + " style=" + item.style
					+ " kind=" + item.kind + " rank=" + item.rank + " tier=" + item.tier
					+ " group=" + item.group + " level=" + item.level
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
		setAutoSortActive(false);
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

	static final int KIND_WEAPON = 0;
	static final int KIND_ARMOUR = 1;
	static final int KIND_OTHER = 2;

	static final class PlanItem {
		final int itemId;
		final String name;
		final int tab;
		final int style;
		final int kind;
		final int rank;
		final long tier;
		final int group;
		final int level;
		final int slot;
		final long quality;

		PlanItem(int itemId, String name, int tab, int style, int kind, int rank, long tier,
			int group, int level, int slot, long quality) {
			this.itemId = itemId;
			this.name = name;
			this.tab = tab;
			this.style = style;
			this.kind = kind;
			this.rank = rank;
			this.tier = tier;
			this.group = group;
			this.level = level;
			this.slot = slot;
			this.quality = quality;
		}
	}

	private static PlanItem withTab(PlanItem item, int tab) {
		if (item.tab == tab) {
			return item;
		}
		return new PlanItem(item.itemId, item.name, tab, item.style, item.kind, item.rank,
			item.tier, item.group, item.level, item.slot, item.quality);
	}

	/**
	 * Merges new bank item ids into an existing saved layout. Existing items keep
	 * their order; each new item goes into its sorted tab at the matching spot.
	 * @return {ordered item ids, tabs}, or null when there is nothing new.
	 */
	public static int[][] autoSortLayout(List<int[]> layout, int[] bankIds) {
		if (layout == null || bankIds == null) {
			return null;
		}
		final Set<Integer> known = new HashSet<>();
		final Map<Integer, List<PlanItem>> byTab = new LinkedHashMap<>();
		for (int[] entry : layout) {
			if (entry == null || entry.length < 2 || entry[0] < 0) {
				continue;
			}
			final int itemId = entry[0];
			if (!known.add(itemId)) {
				continue;
			}
			final PlanItem placed = withTab(classify(itemId), entry[1]);
			List<PlanItem> bucket = byTab.get(placed.tab);
			if (bucket == null) {
				bucket = new ArrayList<>();
				byTab.put(placed.tab, bucket);
			}
			bucket.add(placed);
		}
		final List<PlanItem> fresh = new ArrayList<>();
		for (int itemId : bankIds) {
			if (itemId >= 0 && known.add(itemId)) {
				fresh.add(classify(itemId));
			}
		}
		if (fresh.isEmpty()) {
			return null;
		}
		final Comparator<PlanItem> order = planOrderComparator();
		for (PlanItem item : fresh) {
			List<PlanItem> bucket = byTab.get(item.tab);
			if (bucket == null) {
				bucket = new ArrayList<>();
				byTab.put(item.tab, bucket);
			}
			int at = bucket.size();
			for (int i = 0; i < bucket.size(); i++) {
				if (order.compare(item, bucket.get(i)) < 0) {
					at = i;
					break;
				}
			}
			bucket.add(at, item);
		}
		final List<Integer> tabOrder = new ArrayList<>();
		for (int t = TAB_COMBAT; t <= TAB_CRAFT; t++) {
			if (byTab.containsKey(t)) {
				tabOrder.add(t);
			}
		}
		for (Integer t : byTab.keySet()) {
			if (!tabOrder.contains(t)) {
				tabOrder.add(t);
			}
		}
		int total = 0;
		for (Integer t : tabOrder) {
			total += byTab.get(t).size();
		}
		final int[] ordered = new int[total];
		final int[] tabs = new int[total];
		int at = 0;
		for (Integer t : tabOrder) {
			for (PlanItem item : byTab.get(t)) {
				ordered[at] = item.itemId;
				tabs[at] = item.tab;
				at++;
			}
		}
		return new int[][]{ordered, tabs};
	}

	private static Comparator<PlanItem> planComparator() {
		return (a, b) -> {
			int byTab = Integer.compare(tabRank(a.tab), tabRank(b.tab));
			if (byTab != 0) {
				return byTab;
			}
			return planOrderComparator().compare(a, b);
		};
	}

	/** Orders two items inside the same tab, ignoring the tab itself. */
	private static Comparator<PlanItem> planOrderComparator() {
		return (a, b) -> {
			if (a.tab == TAB_COMBAT) {
				int byStyle = Integer.compare(a.style, b.style);
				if (byStyle != 0) {
					return byStyle;
				}
				int byKind = Integer.compare(a.kind, b.kind);
				if (byKind != 0) {
					return byKind;
				}
				int byRank = Integer.compare(a.rank, b.rank);
				if (byRank != 0) {
					return byRank;
				}
				int byTier = Long.compare(a.tier, b.tier);
				if (byTier != 0) {
					return byTier;
				}
			} else if (a.tab == TAB_MAIN) {
				int byGroup = Integer.compare(a.group, b.group);
				if (byGroup != 0) {
					return byGroup;
				}
			} else {
				int byGroup = Integer.compare(a.group, b.group);
				if (byGroup != 0) {
					return byGroup;
				}
				int byLevel = Integer.compare(a.level, b.level);
				if (byLevel != 0) {
					return byLevel;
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
		int kind = KIND_OTHER;
		int rank = 0;
		long tier = 500;
		int group = 0;
		int level = 0;
		int slot = 99;

		if (isMiningName(n)) {
			tab = TAB_MINING;
		} else if (isWoodName(n)) {
			tab = TAB_WOOD;
		} else if (isUnstrungJewellery(n)) {
			tab = TAB_CRAFT;
		} else if (isFarmName(n)) {
			tab = TAB_FARM;
		} else if (isHerbloreIngredient(n)) {
			tab = TAB_FARM;
		} else if (isFishName(n)) {
			tab = TAB_FISH;
		} else if (isRuneAmmoName(n)) {
			tab = TAB_RUNES;
		} else if (isSummoningName(n)) {
			tab = TAB_CRAFT;
		} else if (isPrayerName(n)) {
			tab = TAB_SUPPLIES;
		} else if (isConsumable(n)) {
			tab = TAB_SUPPLIES;
		} else if (isCraftToolOrHunterName(n)) {
			tab = TAB_CRAFT;
		} else if (stats != null && stats.slot >= 0 && !n.equals("snake charm")) {
			tab = TAB_COMBAT;
			style = combatStyle(stats);
			slot = slotRank(stats.slot);
			kind = gearKind(n, stats);
			tier = materialTier(n);
			rank = kind == KIND_WEAPON ? weaponRank(n, style) : armourRank(n, stats);
		} else if (isCombatName(n)) {
			tab = TAB_COMBAT;
			kind = weaponName(n) ? KIND_WEAPON : KIND_ARMOUR;
			tier = materialTier(n);
			rank = kind == KIND_WEAPON ? weaponRank(n, style) : armourRank(n, null);
			slot = 80;
		} else if (isCraftName(n)) {
			tab = TAB_CRAFT;
		}
		if (tab != TAB_COMBAT && tab != TAB_MAIN) {
			group = groupRank(tab, n);
			level = levelToObtain(tab, n);
		} else if (tab == TAB_MAIN) {
			group = currencyRank(n);
		}
		return new PlanItem(itemId, name, tab, style, kind, rank, tier, group, level, slot, quality);
	}

	private static boolean gearName(String n) {
		return weaponName(n) || armourName(n);
	}

	private static boolean isCombatName(String n) {
		return gearName(n) || isGearSet(n);
	}

	private static boolean isGearSet(String n) {
		return n.contains("armour set")
			|| ((n.contains("d'hide") || n.contains("dragonhide")) && n.contains(" set"))
			|| n.startsWith("barrows - ") || n.contains("wizard set")
			|| n.contains("third age") || n.equals("enchanted set");
	}

	private static boolean weaponName(String n) {
		return n.contains("dagger") || n.contains("longsword") || hasWord(n, "sword")
			|| n.contains("godsword") || n.contains("scimitar") || hasWord(n, "mace")
			|| n.contains("battleaxe") || hasWord(n, "axe") || n.contains("warhammer")
			|| hasWord(n, "claws") 			|| n.contains("halberd")
			|| hasWord(n, "spear") || hasWord(n, "hasta") || hasWord(n, "whip")
			|| hasWord(n, "hilt")
			|| n.contains("crossbow") || n.contains("bow") || n.contains("staff")
			|| hasWord(n, "wand") || hasWord(n, "2h") || n.contains("two-handed")
			|| n.contains("two handed");
	}

	private static boolean armourName(String n) {
		return n.contains("helm") || n.contains("platebody") || n.contains("chainbody")
			|| n.contains("platelegs") || n.contains("plateskirt") || n.contains("shield")
			|| hasWord(n, "gloves") || hasWord(n, "gauntlets") || hasWord(n, "vambraces")
			|| hasWord(n, "boots") || hasWord(n, "cape") || hasWord(n, "cloak")
			|| hasWord(n, "amulet") || hasWord(n, "necklace") || hasWord(n, "ring")
			|| hasWord(n, "coif") || hasWord(n, "hat") || hasWord(n, "mask")
			|| hasWord(n, "hood") || hasWord(n, "defender") || hasWord(n, "robe")
			|| hasWord(n, "robes") || hasWord(n, "body") || hasWord(n, "chaps")
			|| hasWord(n, "legs") || hasWord(n, "skirt") || hasWord(n, "visage");
	}

	private static int gearKind(String n, EquipmentStats.Stats stats) {
		if (stats != null && stats.slot == EquipmentStats.SLOT_WEAPON) {
			return KIND_WEAPON;
		}
		if (weaponName(n)) {
			return KIND_WEAPON;
		}
		if (stats != null) {
			switch (stats.slot) {
				case EquipmentStats.SLOT_SHIELD:
				case EquipmentStats.SLOT_HAT:
				case EquipmentStats.SLOT_CHEST:
				case EquipmentStats.SLOT_LEGS:
				case EquipmentStats.SLOT_HANDS:
				case EquipmentStats.SLOT_FEET:
				case EquipmentStats.SLOT_CAPE:
				case EquipmentStats.SLOT_AMULET:
				case EquipmentStats.SLOT_RING:
					return KIND_ARMOUR;
				default:
					break;
			}
		}
		return armourName(n) ? KIND_ARMOUR : KIND_OTHER;
	}

	/** Weapons order: type first (dagger, sword, ...), then material tier. */
	private static int weaponRank(String n, int style) {
		if (n.contains("dagger")) return 10;
		if (n.contains("longsword")) return 30;
		if (hasWord(n, "sword")) return 20;
		if (n.contains("scimitar")) return 40;
		if (hasWord(n, "mace")) return 50;
		if (n.contains("godsword")) return 25;
		if (hasWord(n, "hilt")) return 24;
		if (n.contains("battleaxe")) return 60;
		if (hasWord(n, "axe")) return 60;
		if (n.contains("warhammer")) return 70;
		if (n.contains("two-handed") || n.contains("two handed") || hasWord(n, "2h")) return 80;
		if (hasWord(n, "claws")) return 90;
		if (n.contains("halberd")) return 100;
		if (hasWord(n, "spear") || hasWord(n, "hasta")) return 110;
		if (hasWord(n, "whip")) return 120;
		if (n.contains("crossbow")) return 210;
		if (n.contains("bow")) return 200;
		if (n.contains("staff")) return 300;
		if (hasWord(n, "wand")) return 310;
		if (style == 1) return 220;
		if (style == 2) return 320;
		return 150;
	}

	/** Armour order: full helm, med helm, platebody, chainbody, platelegs, plateskirt, gloves, boots. */
	private static boolean barrowsName(String n) {
		return n.startsWith("dharok") || n.startsWith("verac") || n.startsWith("torag")
			|| n.startsWith("guthan") || n.startsWith("karil") || n.startsWith("ahrim");
	}

	private static int armourRank(String n, EquipmentStats.Stats stats) {
		if (barrowsName(n)) {
			if (n.contains("helm") || n.contains("hood") || n.contains("coif")) return 10;
			if (n.contains("body") || n.contains("top") || n.contains("brassard")) return 30;
			if (n.contains("legs")) return 50;
			if (n.contains("skirt") || n.contains("chaps")) return 60;
		}
		if (n.contains("full helm") || n.contains("full helmet")) return 10;
		if (n.contains("med helm") || n.contains("med helmet")) return 20;
		if (n.contains("platebody")) return 30;
		if (n.contains("chainbody")) return 40;
		if (n.contains("platelegs")) return 50;
		if (n.contains("plateskirt")) return 60;
		if (hasWord(n, "gloves") || hasWord(n, "gauntlets") || hasWord(n, "vambraces")) return 70;
		if (hasWord(n, "boots")) return 80;
		if (n.contains("shield") || hasWord(n, "defender") || hasWord(n, "visage")) return 90;
		if (hasWord(n, "cape") || hasWord(n, "cloak")) return 100;
		if (hasWord(n, "amulet") || hasWord(n, "necklace")) return 110;
		if (hasWord(n, "ring")) return 120;
		if (n.contains("helm")) return 25;
		if (stats != null) {
			switch (stats.slot) {
				case EquipmentStats.SLOT_HAT: return 25;
				case EquipmentStats.SLOT_CHEST: return 35;
				case EquipmentStats.SLOT_LEGS: return 55;
				case EquipmentStats.SLOT_HANDS: return 70;
				case EquipmentStats.SLOT_FEET: return 80;
				case EquipmentStats.SLOT_SHIELD: return 90;
				case EquipmentStats.SLOT_CAPE: return 100;
				case EquipmentStats.SLOT_AMULET: return 110;
				case EquipmentStats.SLOT_RING: return 120;
				default: break;
			}
		}
		return 200;
	}

	/** Material quality groups, low to high: bronze, iron, steel, black, mithril, rune, dragon. */
	private static long materialTier(String n) {
		if ((hasWord(n, "third") || hasWord(n, "3rd")) && hasWord(n, "age")) return 110;
		if (barrowsName(n)) return 92;
		if (hasWord(n, "dragon") || hasWord(n, "draconic")) return 80;
		if (hasWord(n, "crystal")) return 75;
		if (hasWord(n, "rune")) return 70;
		if (hasWord(n, "saradomin") || hasWord(n, "zamorak") || hasWord(n, "guthix")
			|| hasWord(n, "armadyl") || hasWord(n, "bandos") || hasWord(n, "ancient")) {
			return 72;
		}
		if (hasWord(n, "void")) return 68;
		if (hasWord(n, "obsidian")) return 65;
		if (hasWord(n, "granite")) return 62;
		if (hasWord(n, "adamant")) return 60;
		if (n.contains("rock-shell") || n.contains("rock shell") || hasWord(n, "rockshell")) return 62;
		if (hasWord(n, "spined")) return 58;
		if (hasWord(n, "mystic")) return 55;
		if (hasWord(n, "mithril")) return 50;
		if (hasWord(n, "skeletal")) return 50;
		if (hasWord(n, "splitbark")) return 45;
		if (hasWord(n, "initiate") || hasWord(n, "proselyte") || hasWord(n, "white")) return 42;
		if (hasWord(n, "black")) return 40;
		if (n.contains("d'hide") || hasWord(n, "dragonhide")) {
			if (hasWord(n, "green")) return 35;
			if (hasWord(n, "blue")) return 45;
			if (hasWord(n, "red")) return 55;
			return 60;
		}
		if (hasWord(n, "steel")) return 30;
		if (hasWord(n, "studded")) return 8;
		if (hasWord(n, "hardleather")) return 6;
		if (hasWord(n, "leather")) return 5;
		if (hasWord(n, "iron")) return 20;
		if (hasWord(n, "bronze")) return 10;
		return 500;
	}

	private static boolean isMiningName(String n) {
		return hasWord(n, "pickaxe") || (hasWord(n, "pick") && hasWord(n, "head"))
			|| hasWord(n, "ore") || hasWord(n, "bar")
			|| hasWord(n, "bars") || hasWord(n, "coal") || hasWord(n, "clay")
			|| hasWord(n, "essence") || hasWord(n, "anvil") || hasWord(n, "hammer")
			|| hasWord(n, "stardust") || hasWord(n, "furnace") || isMiningStone(n);
	}

	private static boolean isMiningStone(String n) {
		return n.equals("limestone") || n.equals("limestone brick")
			|| n.startsWith("sandstone (") || n.startsWith("granite (")
			|| n.equals("marble block") || n.equals("spadeful of coke")
			|| n.equals("rubium");
	}

	private static boolean isWoodName(String n) {
		return ((hasWord(n, "axe") || hasWord(n, "hatchet")) && !n.contains("dharok"))
			|| hasWord(n, "tinderbox") || hasWord(n, "logs") || hasWord(n, "log")
			|| hasWord(n, "bowstring") || hasPhrase(n, "bow string")
			|| hasPhrase(n, "crossbow string") || hasWord(n, "shaft") || isFletchingUnstrung(n)
			|| hasWord(n, "feather") || n.equals("knife") || hasWord(n, "flax")
			|| hasWord(n, "limbs") || hasWord(n, "stock")
			|| hasWord(n, "plank") || hasWord(n, "planks") || hasWord(n, "saw")
			|| (hasWord(n, "nails") && !n.startsWith("nail beast"))
			|| n.equals("magic string") || n.equals("sawdust") || n.equals("charcoal")
			|| hasWord(n, "kindling") || hasWord(n, "firelighter") || n.equals("sinew")
			|| isLightSourceName(n);
	}

	/** An unstrung bow, crossbow or ballista is Fletching work. Unstrung jewellery is not. */
	private static boolean isFletchingUnstrung(String n) {
		return (hasWord(n, "unstrung") || n.contains("(u)"))
			&& (n.contains("bow") || n.contains("ballista"));
	}

	/**
	 * Unstrung jewellery (amulets, necklaces, bracelets, rings) and the other
	 * stringed Crafting items. They are Crafting work, not Fletching work.
	 */
	private static boolean isUnstrungJewellery(String n) {
		if (!hasWord(n, "unstrung") && !n.contains("(u)")) {
			return false;
		}
		return hasWord(n, "amulet") || hasWord(n, "necklace") || hasWord(n, "bracelet")
			|| hasWord(n, "ring") || hasWord(n, "symbol") || hasWord(n, "emblem")
			|| hasWord(n, "lyre");
	}

	private static boolean isLightSourceName(String n) {
		switch (n) {
			case "torch":
			case "unlit torch":
			case "lit torch":
			case "candle":
			case "lit candle":
			case "black candle":
			case "lit black candle":
			case "candle lantern":
			case "bullseye lantern":
			case "oil lamp":
			case "oil lantern":
			case "oil lantern frame":
				return true;
			default:
				return false;
		}
	}

	private static boolean isFarmName(String n) {
		return hasWord(n, "seed") || hasWord(n, "seeds") || hasWord(n, "sapling")
			|| hasWord(n, "seedling") || hasWord(n, "spore") || hasWord(n, "compost")
			|| hasWord(n, "herb") || hasWord(n, "grimy") || hasWord(n, "clean")
			|| hasWord(n, "vial") || hasWord(n, "dibber") || hasWord(n, "rake")
			|| hasWord(n, "spade") || hasWord(n, "watering") || hasWord(n, "secateurs")
			|| hasWord(n, "trowel") || hasWord(n, "weed") || hasWord(n, "weeds")
			|| hasWord(n, "leaf") || hasWord(n, "tuber") || hasWord(n, "tubers")
			|| n.equals("acorn") || hasWord(n, "roots") || n.contains("supercompost")
			|| hasWord(n, "goutweed") || n.equals("marigolds") || n.equals("nasturtiums")
			|| n.equals("rosemary") || isFarmToolName(n);
	}

	private static boolean isFarmToolName(String n) {
		return hasWord(n, "rake") || hasWord(n, "spade") || hasWord(n, "dibber")
			|| hasWord(n, "watering") || hasWord(n, "secateurs")
			|| hasWord(n, "trowel") || n.equals("plant cure") || n.equals("scarecrow")
			|| n.equals("fungicide") || n.equals("pestle and mortar");
	}

	private static boolean isFishName(String n) {
		return hasWord(n, "raw") || hasWord(n, "fish") || hasWord(n, "rod")
			|| (hasWord(n, "net") && !n.contains("butterfly")) || hasWord(n, "harpoon") || hasWord(n, "bait")
			|| hasWord(n, "flour") || hasWord(n, "dough") || hasWord(n, "egg")
			|| hasWord(n, "milk") || hasWord(n, "potato") || hasWord(n, "onion")
			|| hasWord(n, "tomato") || hasWord(n, "cabbage") || hasWord(n, "banana")
			|| hasWord(n, "cheese") || hasWord(n, "lobster") || hasWord(n, "swordfish")
			|| hasWord(n, "shark") || hasWord(n, "trout") || hasWord(n, "salmon")
			|| hasWord(n, "tuna") || hasWord(n, "herring") || hasWord(n, "sardine")
			|| hasWord(n, "anchovies") || hasWord(n, "shrimps") || hasWord(n, "monkfish")
			|| hasWord(n, "anglerfish") || hasWord(n, "karambwan") || hasWord(n, "manta")
			|| hasWord(n, "turtle") || hasWord(n, "crayfish") || hasWord(n, "pike")
			|| hasWord(n, "bass") || hasWord(n, "mackerel") || hasWord(n, "cod")
			|| hasWord(n, "eel") || hasWord(n, "seaweed") || n.contains("fishing")
			|| hasWord(n, "carp") || hasWord(n, "sturgeon") || hasWord(n, "whitefish")
			|| hasWord(n, "loach") || isRawFishName(n) || isCookingTool(n)
			|| isCookingIngredientName(n)
			|| (n.startsWith("burnt ") && !n.equals("burnt diary") && !hasWord(n, "bones"))
			|| n.equals("ruined chompy")
			|| n.startsWith("half baked ") || n.startsWith("half made ");
	}

	private static boolean isRawFishName(String n) {
		return n.equals("oyster") || n.equals("whitefish") || n.equals("loach")
			|| n.equals("leaping sturgeon") || n.equals("karambwanji")
			|| n.equals("worm") || n.equals("worms");
	}

	private static boolean isCookingTool(String n) {
		switch (n) {
			case "batta tin":
			case "crunchy tray":
			case "cocktail shaker":
			case "empty spice shaker":
			case "skewer stick":
			case "cooking pot":
			case "kettle":
			case "full kettle":
			case "hot kettle":
			case "teapot":
			case "teapot with leaves":
			case "tea flask":
			case "calquat keg":
				return true;
			default:
				return false;
		}
	}

	private static boolean isRuneAmmoName(String n) {
		return n.endsWith(" rune") || n.endsWith(" runes") || n.equals("rune")
			|| n.equals("astral rune shards") || n.equals("rune shards")
			|| hasWord(n, "talisman") || hasWord(n, "arrow") || hasWord(n, "arrows")
			|| hasWord(n, "arrowtip") || hasWord(n, "arrowtips")
			|| hasWord(n, "bolt") || hasWord(n, "bolts") || hasWord(n, "bolttips")
			|| hasWord(n, "dart") || hasWord(n, "darts") || hasWord(n, "javelin")
			|| hasWord(n, "javelins") || hasWord(n, "cannonball")
			|| hasPhrase(n, "cannon ball") || hasWord(n, "arrowhead")
			|| hasWord(n, "arrowheads") || hasWord(n, "grapple")
			|| hasWord(n, "throwing") || n.contains(" knife") || n.contains("thrownaxe")
			|| isMagicTabletName(n);
	}

	private static boolean isMagicTabletName(String n) {
		switch (n) {
			case "ardougne teleport":
			case "camelot teleport":
			case "falador teleport":
			case "lumbridge teleport":
			case "varrock teleport":
			case "watchtower t'port":
			case "watchtower teleport":
			case "teleport to house":
			case "telekinetic grab":
			case "bones to bananas":
			case "bones to peaches":
			case "enchant dragonstn.":
			case "enchant onyx":
			case "tele-orb":
				return true;
			default:
				return false;
		}
	}

	private static boolean isSummoningName(String n) {
		if (n.startsWith("summoning potion")) return true;
		if (isSummoningCharm(n)) return true;
		if (n.equals("pouch") || n.equals("spirit shards") || n.equals("spirit shard")) return true;
		return pouchLevel(n) > 0 || scrollLevel(n) > 0;
	}

	private static boolean isSummoningCharm(String n) {
		return hasWord(n, "charm") && !n.equals("snake charm");
	}

	private static boolean isCraftToolOrHunterName(String n) {
		return hasWord(n, "chisel") || hasWord(n, "needle") || hasWord(n, "thread")
			|| hasWord(n, "wool") || hasWord(n, "mould") || isHunterName(n)
			|| isCraftSupplyName(n);
	}

	private static boolean isCraftSupplyName(String n) {
		return hasWord(n, "glass") || hasWord(n, "sand") || n.contains("soda ash")
			|| n.equals("unpowered orb") || n.equals("air orb") || n.equals("earth orb")
			|| n.equals("fire orb") || n.equals("water orb") || n.equals("battlestaff")
			|| n.equals("tiara") || n.equals("pottery") || n.equals("unfired pot")
			|| n.equals("unfired plant pot") || n.equals("unfired pot lid")
			|| n.equals("plant pot") || n.equals("pot lid") || n.equals("pot")
			|| n.equals("empty pot") || n.equals("lantern lens") || n.equals("light orb")
			|| n.equals("empty light orb") || n.contains("glassblowing pipe")
			|| n.equals("shears") || n.equals("steel studs") || n.equals("bronze wire")
			|| n.equals("jute fibre") || n.equals("clockwork") || n.equals("silk")
			|| n.equals("strip of cloth") || n.equals("snakeskin")
			|| hasWord(n, "fur");
	}

	private static boolean isCraftName(String n) {
		return n.endsWith("hide") || hasWord(n, "leather") || hasWord(n, "gem")
			|| hasWord(n, "sapphire") || hasWord(n, "emerald") || hasWord(n, "ruby")
			|| hasWord(n, "diamond") || hasWord(n, "dragonstone") || hasWord(n, "opal")
			|| hasWord(n, "jade") || hasWord(n, "topaz") || n.equals("onyx") || n.equals("uncut onyx")
			|| hasWord(n, "chisel")
			|| hasWord(n, "needle") || hasWord(n, "thread") || hasWord(n, "wool")
			|| hasWord(n, "trap") || hasWord(n, "snare") || hasWord(n, "impling")
			|| hasWord(n, "butterfly") || hasWord(n, "jar") || hasWord(n, "hunter")
			|| hasWord(n, "mould") || hasWord(n, "noose") || hasWord(n, "teasing")
			|| hasWord(n, "fur") || n.equals("snakeskin") || n.equals("shears")
			|| n.equals("steel studs") || n.equals("bronze wire") || n.equals("jute fibre")
			|| n.equals("clockwork") || n.equals("silk") || n.equals("strip of cloth");
	}

	private static int groupRank(int tab, String n) {
		switch (tab) {
			case TAB_MINING:
				if (hasWord(n, "pickaxe") || (hasWord(n, "pick") && hasWord(n, "head"))) return 0;
				if (n.equals("rune essence") || n.equals("pure essence")) return 1;
				if (isMiningStone(n)) {
					if (n.equals("limestone brick") || n.equals("spadeful of coke")) return 4;
					return 2;
				}
				if (hasWord(n, "ore") || hasWord(n, "coal") || hasWord(n, "clay")
					|| hasWord(n, "essence") || hasWord(n, "stardust")) return 2;
				if (hasWord(n, "bar") || hasWord(n, "bars")) return 3;
				return 4;
			case TAB_WOOD:
				if (hasWord(n, "axe") || hasWord(n, "hatchet")) return 0;
				if (hasWord(n, "logs") || hasWord(n, "log")) return 1;
				if (hasWord(n, "tinderbox") || isLightSourceName(n)
					|| hasWord(n, "firelighter") || hasWord(n, "kindling")) return 2;
				if (n.equals("sawdust") || hasWord(n, "plank") || hasWord(n, "planks")
					|| hasWord(n, "saw") || hasWord(n, "nails")) return 5;
				if (hasWord(n, "unstrung") || n.contains("(u)")) return 4;
				return 3;
			case TAB_FARM:
				if (isFarmToolName(n)) return 0;
				if (hasWord(n, "seed") || hasWord(n, "seeds") || hasWord(n, "sapling")
					|| hasWord(n, "seedling") || hasWord(n, "spore") || hasWord(n, "tuber")
					|| hasWord(n, "tubers") || n.equals("acorn") || n.equals("marigolds")
					|| n.equals("nasturtiums") || n.equals("rosemary")) return 1;
				if (isHerbName(n)) return 2;
				if (hasWord(n, "compost") || n.contains("supercompost") || hasWord(n, "weed")
					|| hasWord(n, "weeds") || hasWord(n, "leaf") || hasWord(n, "roots")) return 3;
				if (hasWord(n, "vial") || isHerbloreIngredient(n)) return 4;
				return 5;
			case TAB_FISH:
				if (isFishingTool(n)) return 0;
				if (hasWord(n, "raw") || isRawFishName(n)) return 1;
				if (isCookedFish(n)) return 2;
				return 3;
			case TAB_RUNES:
				if (isRuneName(n) || n.equals("astral rune shards") || n.equals("rune shards")) return 0;
				if (hasWord(n, "talisman")) return 1;
				if (hasWord(n, "arrow") || hasWord(n, "arrows")
					|| hasWord(n, "arrowtip") || hasWord(n, "arrowtips")
					|| hasWord(n, "arrowhead") || hasWord(n, "arrowheads")) return 2;
				if (hasWord(n, "bolt") || hasWord(n, "bolts")
					|| hasWord(n, "bolttips") || hasWord(n, "grapple")) return 3;
				if (hasWord(n, "dart") || hasWord(n, "darts")) return 4;
				if (hasWord(n, "javelin") || hasWord(n, "javelins")) return 5;
				if (hasWord(n, "cannonball") || hasPhrase(n, "cannon ball")) return 7;
				if (n.contains(" knife") || hasWord(n, "throwing") || n.contains("thrownaxe")) return 6;
				return 8;
			case TAB_CRAFT:
				if (hasWord(n, "chisel") || hasWord(n, "needle") || hasWord(n, "thread")
					|| hasWord(n, "wool") || hasWord(n, "mould") || n.equals("shears")
					|| n.equals("steel studs") || n.equals("bronze wire")
					|| n.equals("jute fibre") || n.equals("clockwork") || n.equals("silk")
					|| n.equals("strip of cloth")) return 0;
				if (isUnstrungJewellery(n)) return 3;
				if (isGemName(n)) return 1;
				if (n.endsWith("hide") || hasWord(n, "leather") || hasWord(n, "fur")
					|| n.equals("snakeskin")) return 2;
				if (isHunterName(n)) return 4;
				if (isSummoningName(n)) return summoningGroup(n);
				return 10;
			case TAB_SUPPLIES:
				if (isPotionName(n)) return 0;
				if (isPrayerName(n)) return 2;
				return 1;
			default:
				return 0;
		}
	}

	private static boolean isRuneName(String n) {
		return n.endsWith(" rune") || n.endsWith(" runes") || n.equals("rune");
	}

	/** Main-tab currency order: most used currencies first. */
	private static int currencyRank(String n) {
		switch (n) {
			case "coins": return 0;
			case "tokkul": return 1;
			case "castle wars ticket": return 2;
			case "archery ticket": return 3;
			case "agility arena ticket": return 4;
			case "ecto-token": return 5;
			case "warrior guild token": return 6;
			case "fist of guthix token": return 7;
			case "champions token": return 8;
			case "gnomecopter ticket": return 9;
			case "paramaya ticket": return 10;
			case "ship ticket": return 11;
			case "minecart ticket": return 12;
			case "frog token": return 13;
			case "sphinx's token": return 14;
			case "dragon token": return 15;
			case "crunchy claw token": return 16;
			case "old coin": return 17;
			case "ancient coin": return 18;
			case "reward token": return 19;
			default: return 1000;
		}
	}

	private static int summoningGroup(String n) {
		if (isSummoningCharm(n)) return 5;
		if (n.startsWith("summoning potion")) return 9;
		if (n.equals("pouch") || n.endsWith(" pouch")) return 6;
		if (scrollLevel(n) > 0) return 7;
		if (n.equals("spirit shards") || n.equals("spirit shard")) return 8;
		return 10;
	}

	private static int summoningLevel(String n) {
		if (isSummoningCharm(n)) return charmLevel(n);
		if (n.startsWith("summoning potion")) return 40;
		final int pouch = pouchLevel(n);
		if (pouch > 0) return pouch;
		final int scroll = scrollLevel(n);
		if (scroll > 0) return scroll;
		return 1;
	}

	private static int charmLevel(String n) {
		if (n.contains("gold")) return 1;
		if (n.contains("green")) return 18;
		if (n.contains("crimson")) return 19;
		if (n.contains("obsidian")) return 22;
		if (n.contains("blue")) return 23;
		if (n.contains("ravager") || n.contains("shifter") || n.contains("spinner")
			|| n.contains("torcher")) return 34;
		if (n.contains("abyssal")) return 54;
		if (n.contains("talon")) return 77;
		return 1;
	}

	private static boolean isPrayerName(String n) {
		return n.equals("bones") || n.endsWith(" bones") || n.equals("ashes")
			|| n.endsWith(" ashes") || n.equals("asyn remains") || n.equals("fiyr remains")
			|| n.equals("loar remains") || n.equals("phrin remains") || n.equals("riyl remains")
			|| n.equals("bonemeal") || n.equals("bucket of slime");
	}

	private static boolean isHerbloreIngredient(String n) {
		switch (n) {
			case "eye of newt":
			case "unicorn horn":
			case "unicorn horn dust":
			case "limpwurt root":
			case "red spiders' eggs":
			case "snape grass":
			case "white berries":
			case "dragon scale dust":
			case "crushed nest":
			case "wine of zamorak":
			case "potato cactus":
			case "toad's legs":
			case "swamp toad":
			case "chocolate dust":
			case "ground ashes":
			case "goat horn dust":
			case "silver dust":
			case "rune dust":
			case "vampire dust":
			case "cactus spine":
			case "bird's nest":
			case "arcenia root":
			case "ground guam":
			case "ground charcoal":
			case "ground thistle":
			case "dried thistle":
			case "ground tooth":
			case "gorak claw powder":
			case "nail beast nails":
			case "blue dragon scale":
			case "desert goat horn":
			case "star flower":
			case "fever grass":
			case "primweed":
			case "lavender":
			case "tansymum":
			case "stinkbloom":
			case "kebbit teeth dust":
			case "grenwall spikes":
			case "cave nightshade":
			case "mort myre fungus":
			case "mort myre pear":
			case "mort myre stem":
			case "redberries":
			case "dwellberries":
			case "jangerberries":
			case "cadava berries":
			case "swamp tar":
			case "blamish snail slime":
			case "blamish oil":
			case "ardrigal mixture":
			case "snakeweed mixture":
				return true;
			default:
				return false;
		}
	}

	private static int herbloreIngredientLevel(String n) {
		switch (n) {
			case "eye of newt": return 3;
			case "ground guam": return 3;
			case "unicorn horn":
			case "unicorn horn dust": return 5;
			case "limpwurt root":
			case "red spiders' eggs": return 12;
			case "ground ashes": return 15;
			case "redberries": return 10;
			case "swamp tar": return 19;
			case "blamish snail slime":
			case "blamish oil": return 25;
			case "chocolate dust": return 26;
			case "white berries": return 30;
			case "toad's legs":
			case "swamp toad": return 34;
			case "desert goat horn":
			case "goat horn dust": return 36;
			case "dwellberries": return 36;
			case "cadava berries": return 22;
			case "snape grass": return 38;
			case "mort myre fungus": return 52;
			case "kebbit teeth dust": return 53;
			case "star flower":
			case "gorak claw powder":
			case "cactus spine":
			case "silver dust":
			case "rune dust": return 57;
			case "vampire dust": return 60;
			case "fever grass":
			case "nail beast nails": return 65;
			case "blue dragon scale":
			case "dragon scale dust": return 69;
			case "wine of zamorak": return 72;
			case "potato cactus": return 76;
			case "jangerberries": return 78;
			case "crushed nest":
			case "bird's nest": return 81;
			case "cave nightshade": return 82;
			case "grenwall spikes": return 92;
			default: return 1;
		}
	}

	private static boolean isCookingIngredientName(String n) {
		final String base = n.replaceAll("\\(\\d+\\)", "").trim();
		return base.equals("potatoes") || base.equals("onions") || base.equals("tomatoes")
			|| base.equals("cabbages") || base.equals("bananas") || base.equals("apples")
			|| base.equals("oranges") || base.equals("strawberries") || base.equals("cooking apple")
			|| base.equals("orange") || base.equals("pineapple") || base.equals("papaya")
			|| base.equals("sweetcorn") || base.equals("watermelon") || base.equals("watermelon slice")
			|| base.equals("grapes") || base.equals("strawberry") || base.equals("cornflour")
			|| base.equals("cornflour mixture") || base.equals("pot of cornflour")
			|| base.equals("pot of cream") || base.equals("pat of butter")
			|| base.equals("barley") || base.equals("barley malt") || base.equals("ale yeast")
			|| base.equals("hops") || base.equals("krandorian hops") || base.equals("asgarnian hops")
			|| base.equals("hammerstone hops") || base.equals("kelda hops")
			|| base.equals("wildblood hops") || base.equals("yanillian hops")
			|| base.equals("gnome spice") || base.equals("spice")
			|| base.equals("milk") || base.equals("egg") || base.equals("cheese")
			|| base.equals("flour") || base.equals("dough") || base.equals("tomato")
			|| base.equals("potato") || base.equals("onion") || base.equals("cabbage")
			|| base.equals("banana") || base.equals("grain") || base.equals("pot of vinegar")
			|| base.equals("jug of vinegar") || base.equals("nettles") || base.equals("nettle-water")
			|| base.equals("red hot sauce") || base.equals("spicy sauce") || base.equals("caviar")
			|| base.equals("roe") || base.equals("frog spawn") || base.equals("anchovy oil")
			|| base.equals("anchovy paste") || base.equals("equa leaves") || base.equals("cinnamon")
			|| base.equals("vanilla pod") || base.equals("ground kelp") || base.equals("kelp")
			|| base.equals("lemon") || base.equals("lime") || base.equals("orange chunks")
			|| base.equals("orange slices") || base.equals("lemon chunks") || base.equals("lemon slices")
			|| base.equals("lime chunks") || base.equals("lime slices") || base.equals("pineapple chunks")
			|| base.equals("peach") || base.equals("papaya fruit") || base.equals("calquat fruit")
			|| base.equals("coconut") || base.equals("coconut shell") || base.equals("mushroom")
			|| base.equals("mushrooms") || base.equals("sliced mushrooms") || base.equals("chopped garlic")
			|| base.equals("chopped ugthanki") || base.equals("garlic") || base.equals("garlic powder")
			|| base.equals("doogle leaves") || base.equals("tea leaves") || base.equals("cup of water")
			|| base.equals("cup of hot water") || base.equals("jug of water")
			|| base.equals("karambwanji paste") || base.equals("breadcrumbs")
			|| base.equals("fat snail") || base.equals("lean snail") || base.equals("thin snail")
			|| base.equals("dyed orange") || base.equals("apple mush");
	}

	private static boolean isHerbName(String n) {
		return hasWord(n, "grimy") || hasWord(n, "clean") || hasWord(n, "goutweed")
			|| containsAny(n, "guam", "marrentill", "tarromin", "harralander", "ranarr",
				"toadflax", "irit", "avantoe", "kwuarm", "snapdragon", "cadantine",
				"lantadyme", "dwarf weed", "torstol", "spirit weed", "snake weed",
				"ardrigal", "sito foil", "volencia moss", "rogue's purse");
	}

	private static boolean isGemName(String n) {
		return hasWord(n, "gem") || containsAny(n, "sapphire", "emerald", "ruby", "diamond",
			"dragonstone", "opal", "jade", "topaz", "onyx");
	}

	private static boolean isHunterName(String n) {
		return hasWord(n, "trap") || hasWord(n, "snare") || hasWord(n, "impling")
			|| hasWord(n, "butterfly") || hasWord(n, "jar") || hasWord(n, "hunter")
			|| hasWord(n, "noose") || hasWord(n, "teasing")
			|| isKebbitHunterName(n) || hasWord(n, "chinchompa") || isButterflyName(n);
	}

	private static boolean isKebbitHunterName(String n) {
		switch (n) {
			case "kebbit":
			case "kebbit spike":
			case "long kebbit spike":
			case "kebbit teeth":
				return true;
			default:
				return false;
		}
	}

	private static boolean isButterflyName(String n) {
		switch (n) {
			case "black warlock":
			case "snowy knight":
			case "cerulean twitch":
			case "crimson swift":
			case "golden warbler":
			case "copper longtail":
			case "tropical wagtail":
			case "ruby harvest":
				return true;
			default:
				return false;
		}
	}

	private static boolean isPotionName(String n) {
		return hasWord(n, "potion") || hasWord(n, "brew") || hasWord(n, "restore")
			|| hasWord(n, "antidote") || hasWord(n, "antipoison") || hasWord(n, "sanfew")
			|| hasWord(n, "serum") || hasWord(n, "mix") || hasWord(n, "poison")
			|| n.equals("hangover cure") || n.equals("herbal tincture")
			|| n.contains("(unf)") || n.matches(".*\\([1-4]\\).*");
	}

	private static boolean isFishingTool(String n) {
		return hasWord(n, "rod") || hasWord(n, "net") || hasWord(n, "harpoon")
			|| hasWord(n, "bait") || hasWord(n, "vessel") || n.contains("lobster pot")
			|| n.contains("fishing") || isCookingTool(n)
			|| n.equals("worm") || n.equals("worms");
	}

	private static boolean isCookedFish(String n) {
		return hasWord(n, "lobster") || hasWord(n, "swordfish") || hasWord(n, "shark")
			|| hasWord(n, "trout") || hasWord(n, "salmon") || hasWord(n, "tuna")
			|| hasWord(n, "herring") || hasWord(n, "sardine") || hasWord(n, "anchovies")
			|| hasWord(n, "shrimps") || hasWord(n, "monkfish") || hasWord(n, "anglerfish")
			|| hasWord(n, "karambwan") || hasWord(n, "manta") || hasWord(n, "turtle")
			|| hasWord(n, "crayfish") || hasWord(n, "pike") || hasWord(n, "bass")
			|| hasWord(n, "mackerel") || hasWord(n, "cod") || hasWord(n, "eel")
			|| hasWord(n, "seaweed") || hasWord(n, "meat") || hasWord(n, "chicken")
			|| hasWord(n, "bread") || hasWord(n, "cake") || hasWord(n, "pie")
			|| hasWord(n, "pizza") || hasWord(n, "stew") || hasWord(n, "curry")
			|| hasWord(n, "kebab") || hasWord(n, "carp");
	}

	private static int levelToObtain(int tab, String n) {
		switch (tab) {
			case TAB_MINING: return miningLevel(n);
			case TAB_WOOD: return woodLevel(n);
			case TAB_FARM: return farmLevel(n);
			case TAB_FISH: return fishLevel(n);
			case TAB_RUNES: return runeAmmoLevel(n);
			case TAB_CRAFT: return craftLevel(n);
			case TAB_SUPPLIES: return supplyLevel(n);
			default: return 999;
		}
	}

	private static int miningLevel(String n) {
		if (hasWord(n, "pickaxe") || (hasWord(n, "pick") && hasWord(n, "head"))) {
			if (n.contains("dragon")) return 61;
			if (n.contains("rune")) return 41;
			if (n.contains("adamant")) return 31;
			if (n.contains("mithril")) return 21;
			if (n.contains("steel")) return 6;
			return 1;
		}
		if (hasWord(n, "bar") || hasWord(n, "bars")) {
			if (n.contains("bronze")) return 1;
			if (n.contains("blurite")) return 8;
			if (n.contains("iron")) return 15;
			if (n.contains("silver")) return 20;
			if (n.contains("steel")) return 30;
			if (n.contains("gold")) return 40;
			if (n.contains("mithril")) return 50;
			if (n.contains("adamant")) return 70;
			if (n.contains("rune") || n.contains("runite")) return 85;
			return 999;
		}
		if (hasWord(n, "stardust")) return 10;
		if (hasWord(n, "ore") || hasWord(n, "coal") || hasWord(n, "clay")
			|| hasWord(n, "essence")) {
			if (hasWord(n, "clay")) return 1;
			if (hasWord(n, "essence")) return n.contains("pure") ? 30 : 1;
			if (n.contains("copper") || n.contains("tin")) return 1;
			if (n.contains("blurite")) return 10;
			if (n.contains("iron")) return 15;
			if (n.contains("silver")) return 20;
			if (hasWord(n, "coal")) return 30;
			if (n.contains("gold")) return 40;
			if (n.contains("mithril")) return 55;
			if (n.contains("adamant")) return 70;
			if (n.contains("rune") || n.contains("runite")) return 85;
			return 999;
		}
		return 1;
	}

	private static int woodLevel(String n) {
		if (hasWord(n, "plank") || hasWord(n, "planks")) {
			if (n.contains("mahogany")) return 40;
			if (n.contains("teak")) return 35;
			if (n.contains("oak")) return 15;
			return 1;
		}
		if (hasWord(n, "nails") || hasWord(n, "saw")) return 1;
		if (hasWord(n, "axe") || hasWord(n, "hatchet")) {
			if (n.contains("dragon")) return 61;
			if (n.contains("rune")) return 41;
			if (n.contains("adamant")) return 31;
			if (n.contains("mithril")) return 21;
			if (n.contains("steel")) return 6;
			if (n.contains("black")) return 6;
			return 1;
		}
		if (hasWord(n, "logs") || hasWord(n, "log")) {
			if (n.contains("magic")) return 75;
			if (n.contains("yew")) return 60;
			if (n.contains("mahogany")) return 50;
			if (n.contains("maple")) return 45;
			if (n.contains("eucalyptus")) return 40;
			if (n.contains("teak")) return 35;
			if (n.contains("willow")) return 30;
			if (n.contains("oak")) return 15;
			return 1;
		}
		if (hasWord(n, "unstrung") || n.contains("(u)")) {
			return bowLevel(n);
		}
		return 1;
	}

	private static int bowLevel(String n) {
		if (n.contains("magic")) return n.contains("short") ? 80 : 85;
		if (n.contains("yew")) return n.contains("short") ? 65 : 70;
		if (n.contains("maple")) return n.contains("short") ? 50 : 55;
		if (n.contains("willow")) return n.contains("short") ? 35 : 40;
		if (n.contains("oak")) return n.contains("short") ? 20 : 25;
		if (n.contains("comp")) return 35;
		if (n.contains("bronze c'bow")) return 9;
		if (n.contains("blurite c'bow")) return 11;
		if (n.contains("iron c'bow")) return 39;
		if (n.contains("steel c'bow")) return 46;
		if (n.contains("mithril c'bow")) return 54;
		if (n.contains("adamant c'bow")) return 61;
		if (n.contains("runite c'bow")) return 69;
		if (n.contains("shortbow")) return 5;
		if (n.contains("longbow")) return 10;
		return 999;
	}

	private static int farmLevel(String n) {
		if (isFarmToolName(n)) return 1;
		if (n.equals("acorn")) return 15;
		if (n.equals("marigolds")) return 2;
		if (n.equals("rosemary")) return 11;
		if (n.equals("nasturtiums")) return 24;
		if (hasWord(n, "goutweed")) return 29;
		if (hasWord(n, "roots")) return 1;
		if (hasWord(n, "vial")) return 1;
		if (hasWord(n, "seed") || hasWord(n, "seeds") || hasWord(n, "sapling")
			|| hasWord(n, "seedling") || hasWord(n, "spore") || hasWord(n, "tuber")
			|| hasWord(n, "tubers")) {
			return seedLevel(n);
		}
		if (isHerbName(n)) return herbLevel(n);
		if (isHerbloreIngredient(n)) return herbloreIngredientLevel(n);
		return 1;
	}

	private static int seedLevel(String n) {
		if (n.contains("potato")) return 1;
		if (n.contains("onion")) return 5;
		if (n.contains("cabbage")) return 7;
		if (n.contains("tomato")) return 12;
		if (n.contains("sweetcorn")) return 20;
		if (n.contains("strawberry")) return 31;
		if (n.contains("watermelon")) return 47;
		if (n.contains("marigold")) return 2;
		if (n.contains("rosemary")) return 11;
		if (n.contains("nasturtium")) return 24;
		if (n.contains("woad")) return 25;
		if (n.contains("limpwurt")) return 26;
		if (n.contains("white lily")) return 52;
		if (n.contains("barley")) return 3;
		if (n.contains("hammerstone")) return 4;
		if (n.contains("asgarnian")) return 8;
		if (n.contains("jute")) return 13;
		if (n.contains("yanillian")) return 16;
		if (n.contains("krandorian")) return 21;
		if (n.contains("wildblood")) return 28;
		if (n.contains("oak")) return 15;
		if (n.contains("willow")) return 30;
		if (n.contains("maple")) return 45;
		if (n.contains("yew")) return 60;
		if (n.contains("magic")) return 75;
		if (n.contains("apple")) return 27;
		if (n.contains("banana")) return 33;
		if (n.contains("orange")) return 39;
		if (n.contains("curry")) return 42;
		if (n.contains("pineapple")) return 51;
		if (n.contains("papaya")) return 57;
		if (n.contains("palm")) return 68;
		if (n.contains("redberry")) return 10;
		if (n.contains("cadavaberry")) return 22;
		if (n.contains("dwellberry")) return 36;
		if (n.contains("jangerberry")) return 48;
		if (n.contains("whiteberry")) return 59;
		if (n.contains("poison ivy")) return 70;
		if (n.contains("guam")) return 9;
		if (n.contains("marrentill")) return 14;
		if (n.contains("tarromin")) return 19;
		if (n.contains("harralander")) return 26;
		if (n.contains("ranarr")) return 32;
		if (n.contains("toadflax")) return 38;
		if (n.contains("irit")) return 44;
		if (n.contains("avantoe")) return 50;
		if (n.contains("kwuarm")) return 56;
		if (n.contains("snapdragon")) return 62;
		if (n.contains("cadantine")) return 67;
		if (n.contains("lantadyme")) return 73;
		if (n.contains("dwarf weed")) return 79;
		if (n.contains("torstol")) return 85;
		if (n.contains("gout tuber")) return 29;
		if (n.contains("spirit") && !n.contains("weed")) return 83;
		if (n.contains("spirit")) return 36;
		if (n.contains("belladonna")) return 63;
		if (n.contains("mushroom")) return 53;
		if (n.contains("cactus")) return 55;
		if (n.contains("evil turnip")) return 42;
		if (n.contains("calquat")) return 72;
		if (n.contains("scarecrow")) return 23;
		if (n.contains("white tree")) return 1;
		return 1;
	}

	private static int herbLevel(String n) {
		if (n.contains("guam")) return 3;
		if (n.contains("marrentill")) return 5;
		if (n.contains("tarromin")) return 11;
		if (n.contains("harralander")) return 20;
		if (n.contains("ranarr")) return 25;
		if (n.contains("toadflax")) return 30;
		if (n.contains("spirit weed")) return 35;
		if (n.contains("irit")) return 40;
		if (n.contains("avantoe")) return 48;
		if (n.contains("kwuarm")) return 54;
		if (n.contains("snapdragon")) return 59;
		if (n.contains("cadantine")) return 65;
		if (n.contains("lantadyme")) return 67;
		if (n.contains("dwarf weed")) return 70;
		if (n.contains("torstol")) return 75;
		if (n.contains("goutweed")) return 29;
		return 3;
	}

	private static int fishLevel(String n) {
		if (isFishingTool(n)) {
			if (n.contains("lobster pot")) return 40;
			if (n.contains("harpoon")) return 35;
			if (n.contains("oily")) return 53;
			if (n.contains("vessel")) return 65;
			if (n.contains("fly")) return 20;
			if (n.contains("big")) return 16;
			return 1;
		}
		if (hasWord(n, "raw")) {
			if (n.contains("shrimps") || n.contains("crayfish") || n.contains("giant carp")) return 1;
			if (n.contains("karambwanji")) return 5;
			if (n.contains("sardine")) return 5;
			if (n.contains("herring") || n.contains("mackerel")) return 10;
			if (n.contains("anchovies")) return 15;
			if (n.contains("cod")) return 18;
			if (n.contains("trout")) return 20;
			if (n.contains("pike")) return 25;
			if (n.contains("slimy eel")) return 28;
			if (n.contains("salmon")) return 30;
			if (n.contains("frog spawn")) return 33;
			if (n.contains("tuna")) return 35;
			if (n.contains("cave eel")) return 38;
			if (n.contains("lobster")) return 40;
			if (n.contains("bass")) return 46;
			if (n.contains("swordfish")) return 50;
			if (n.contains("lava eel")) return 53;
			if (n.contains("monkfish")) return 62;
			if (n.contains("karambwan")) return 65;
			if (n.contains("shark")) return 76;
			if (n.contains("turtle")) return 79;
			if (n.contains("manta")) return 81;
			return 999;
		}
		if (isRawFishName(n)) {
			if (n.equals("oyster")) return 16;
			if (n.equals("karambwanji")) return 5;
			return 1;
		}
		if (isCookedFish(n)) return cookedFishLevel(n);
		return 1;
	}

	private static int cookedFishLevel(String n) {
		if (n.contains("shrimps") || n.contains("anchovies") || n.contains("sardine")) return 1;
		if (n.contains("herring")) return 5;
		if (n.contains("mackerel")) return 10;
		if (n.contains("trout")) return 15;
		if (n.contains("cod")) return 18;
		if (n.contains("pike")) return 20;
		if (n.contains("salmon")) return 25;
		if (n.contains("tuna") || n.contains("karambwan")) return 30;
		if (n.contains("lobster") || n.contains("cake")) return 40;
		if (n.contains("bass")) return 43;
		if (n.contains("swordfish")) return 45;
		if (n.contains("monkfish")) return 62;
		if (n.contains("shark")) return 80;
		if (n.contains("turtle")) return 82;
		if (n.contains("manta")) return 91;
		if (n.contains("bread") || n.contains("meat") || n.contains("chicken")
			|| n.contains("kebab") || hasWord(n, "carp")) return 1;
		if (n.contains("pie")) return 10;
		if (n.contains("stew")) return 25;
		if (n.contains("pizza")) return 35;
		if (n.contains("curry")) return 60;
		if (n.contains("seaweed") || n.contains("eel") || n.contains("crayfish")) return 1;
		return 999;
	}

	private static int runeAmmoLevel(String n) {
		if (n.equals("astral rune shards")) return 82;
		if (n.equals("rune shards")) return 1;
		if (hasWord(n, "grapple")) return n.contains("mith") ? 59 : 1;
		if (isMagicTabletName(n)) return magicTabletLevel(n);
		if (isRuneName(n) || hasWord(n, "talisman")) {
			if (n.contains("air")) return 1;
			if (n.contains("mind")) return 2;
			if (n.contains("water")) return 5;
			if (n.contains("earth")) return 9;
			if (n.contains("fire")) return 14;
			if (n.contains("body")) return 20;
			if (n.contains("cosmic")) return 27;
			if (n.contains("chaos")) return 35;
			if (n.contains("nature")) return 44;
			if (n.contains("law")) return 54;
			if (n.contains("death")) return 65;
			if (n.contains("blood")) return 77;
			if (n.contains("soul")) return 90;
			if (n.contains("astral")) return 82;
			if (n.contains("mist")) return 6;
			if (n.contains("dust")) return 10;
			if (n.contains("mud")) return 13;
			if (n.contains("smoke")) return 19;
			if (n.contains("steam")) return 19;
			if (n.contains("lava")) return 23;
			return 1;
		}
		if (hasWord(n, "arrow") || hasWord(n, "arrows") || hasWord(n, "arrowtip")
			|| hasWord(n, "arrowtips") || hasWord(n, "arrowhead") || hasWord(n, "arrowheads")) {
			return ammoTierLevel(n, 1, 15, 30, 45, 60, 75, 90);
		}
		if (hasWord(n, "bolt") || hasWord(n, "bolts") || hasWord(n, "bolttips")) {
			return ammoTierLevel(n, 9, 39, 46, 54, 61, 69, 84);
		}
		if (hasWord(n, "dart") || hasWord(n, "darts")) {
			return ammoTierLevel(n, 1, 22, 37, 52, 67, 81, 90);
		}
		if (hasWord(n, "javelin") || hasWord(n, "javelins")) {
			return ammoTierLevel(n, 3, 17, 32, 47, 62, 77, 90);
		}
		if (n.contains(" knife") || hasWord(n, "throwing")) {
			return ammoTierLevel(n, 7, 22, 37, 52, 67, 81, 90);
		}
		if (hasWord(n, "cannonball") || hasPhrase(n, "cannon ball")) return 35;
		return 999;
	}

	private static int magicTabletLevel(String n) {
		switch (n) {
			case "varrock teleport": return 25;
			case "lumbridge teleport":
			case "telekinetic grab": return 31;
			case "falador teleport": return 37;
			case "teleport to house": return 40;
			case "camelot teleport": return 45;
			case "ardougne teleport": return 51;
			case "watchtower t'port":
			case "watchtower teleport": return 58;
			case "bones to bananas": return 15;
			case "bones to peaches": return 60;
			case "enchant dragonstn.": return 68;
			case "enchant onyx": return 87;
			default: return 1;
		}
	}

	private static int ammoTierLevel(String n, int bronze, int iron, int steel, int mithril,
		int adamant, int rune, int dragon) {
		if (n.contains("dragon")) return dragon;
		if (n.contains("rune")) return rune;
		if (n.contains("adamant")) return adamant;
		if (n.contains("mithril")) return mithril;
		if (n.contains("steel")) return steel;
		if (n.contains("iron")) return iron;
		if (n.contains("bronze")) return bronze;
		if (n.contains("blurite")) return 11;
		if (n.contains("opal")) return 11;
		if (n.contains("pearl")) return 14;
		if (n.contains("jade")) return 26;
		if (n.contains("topaz")) return 29;
		if (n.contains("sapphire")) return 36;
		if (n.contains("emerald")) return 40;
		if (n.contains("ruby")) return 46;
		if (n.contains("diamond")) return 50;
		if (n.contains("onyx")) return 73;
		return 999;
	}

	private static int craftLevel(String n) {
		if (isSummoningName(n)) return summoningLevel(n);
		if (hasWord(n, "chisel") || hasWord(n, "needle") || hasWord(n, "thread")
			|| hasWord(n, "wool") || hasWord(n, "mould")) return 1;
		if (isUnstrungJewellery(n)) {
			// Crafting levels from the 2009scape jewellery Crafting enum.
			if (n.contains("gold")) return 8;
			if (n.contains("sapphire")) return 24;
			if (n.contains("emerald")) return 31;
			if (n.contains("ruby")) return 50;
			if (n.contains("diamond")) return 70;
			if (n.contains("dragonstone")) return 80;
			if (n.contains("onyx")) return 90;
			if (n.contains("symbol")) return 16;
			return 1;
		}
		if (isGemName(n)) {
			if (n.contains("opal")) return 1;
			if (n.contains("jade")) return 13;
			if (n.contains("topaz")) return 16;
			if (n.contains("sapphire")) return 20;
			if (n.contains("emerald")) return 27;
			if (n.contains("ruby")) return 34;
			if (n.contains("diamond")) return 43;
			if (n.contains("dragonstone")) return 55;
			if (n.contains("onyx")) return 67;
			return 999;
		}
		if (n.endsWith("hide") || hasWord(n, "leather") || n.equals("snakeskin")
			|| hasWord(n, "fur")) {
			if (n.contains("black")) return 79;
			if (n.contains("red")) return 73;
			if (n.contains("blue")) return 66;
			if (n.contains("green")) return 57;
			if (n.contains("snake")) return 30;
			if (n.contains("hard")) return 10;
			return 1;
		}
		if (isHunterName(n)) {
			if (n.equals("red chinchompa")) return 63;
			if (n.equals("chinchompa")) return 53;
			if (n.contains("dragon") && n.contains("impling")) return 83;
			if (n.contains("ninja")) return 74;
			if (n.contains("magpie")) return 65;
			if (n.contains("nature")) return 58;
			if (n.contains("eclectic")) return 50;
			if (n.contains("ess")) return 42;
			if (n.contains("earth")) return 36;
			if (n.contains("gourm")) return 28;
			if (n.contains("young")) return 22;
			if (n.contains("baby")) return 17;
			if (n.contains("box trap")) return 27;
			if (n.contains("butterfly net")) return 15;
			if (n.contains("impling jar") || n.contains("butterfly jar")) return 17;
			if (n.contains("teasing")) return 31;
			if (n.contains("rabbit")) return 27;
			return 1;
		}
		return 1;
	}

	private static int supplyLevel(String n) {
		if (isPotionName(n)) return potionLevel(n);
		if (isPrayerName(n)) return 1;
		return foodLevel(n);
	}

	private static int potionLevel(String n) {
		if (n.contains("(unf)")) {
			if (n.contains("guam")) return 3;
			if (n.contains("marrentill") || n.contains("rogue's purse")) return 5;
			if (n.contains("tarromin")) return 12;
			if (n.contains("harralander")) return 22;
			if (n.contains("ranarr")) return 30;
			if (n.contains("toadflax")) return 34;
			if (n.contains("spirit weed")) return 40;
			if (n.contains("irit")) return 45;
			if (n.contains("avantoe")) return 50;
			if (n.contains("kwuarm")) return 55;
			if (n.contains("snapdragon")) return 63;
			if (n.contains("cadantine")) return 66;
			if (n.contains("lantadyme")) return 69;
			if (n.contains("dwarf weed")) return 72;
			if (n.contains("torstol")) return 75;
			return 999;
		}
		if (n.contains("weapon poison++")) return 82;
		if (n.contains("weapon poison+")) return 73;
		if (n.contains("weapon poison")) return 60;
		if (n.contains("antipoison++")) return 79;
		if (n.contains("antipoison+")) return 68;
		if (n.contains("super antipoison")) return 48;
		if (n.contains("antipoison")) return 5;
		if (n.contains("sanfew")) return 65;
		if (n.contains("super restore")) return 63;
		if (n.contains("restore")) return 22;
		if (n.contains("super attack")) return 45;
		if (n.contains("attack")) return 3;
		if (n.contains("super strength")) return 55;
		if (n.contains("strength")) return 12;
		if (n.contains("super defence")) return 66;
		if (n.contains("defence")) return 30;
		if (n.contains("super energy")) return 52;
		if (n.contains("energy")) return 26;
		if (n.contains("prayer")) return 38;
		if (n.contains("summoning")) return 40;
		if (n.contains("super fishing explosive")) return 31;
		if (n.contains("fishing")) return 50;
		if (n.contains("hunter") || n.contains("hunting")) return 53;
		if (n.contains("agility")) return 34;
		if (n.contains("combat")) return 36;
		if (n.contains("ranging")) return 72;
		if (n.contains("magic essence")) return 57;
		if (n.contains("magic")) return 76;
		if (n.contains("zamorak brew")) return 78;
		if (n.contains("saradomin brew")) return 81;
		if (n.contains("antifire")) return 69;
		if (n.contains("relicym")) return 8;
		if (n.contains("serum 207")) return 15;
		if (n.contains("blamish oil")) return 25;
		if (n.contains("shrink-me")) return 52;
		if (n.contains("compost")) return 1;
		return 1;
	}

	private static int foodLevel(String n) {
		if (n.contains("shrimps") || n.contains("anchovies") || n.contains("sardine")) return 1;
		if (n.contains("herring")) return 5;
		if (n.contains("trout")) return 15;
		if (n.contains("salmon")) return 25;
		if (n.contains("tuna") || n.contains("karambwan")) return 30;
		if (n.contains("lobster")) return 40;
		if (n.contains("swordfish")) return 45;
		if (n.contains("monkfish")) return 62;
		if (n.contains("shark")) return 80;
		if (n.contains("manta")) return 91;
		if (n.contains("turtle")) return 82;
		if (n.contains("bread") || n.contains("meat") || n.contains("chicken")
			|| n.contains("kebab")) return 1;
		if (n.contains("pie")) return 10;
		if (n.contains("stew")) return 25;
		if (n.contains("pizza")) return 35;
		if (n.contains("cake")) return 40;
		if (n.contains("curry")) return 60;
		if (isDrinkName(n) || isPreparedFoodName(n)) return 1;
		return 999;
	}

	private static boolean containsAny(String text, String... parts) {
		for (String part : parts) {
			if (text.contains(part)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isConsumable(String n) {
		if (isPotionName(n)) {
			return true;
		}
		if (isDrinkName(n) || isPreparedFoodName(n)) {
			return true;
		}
		return hasWord(n, "cake") || hasWord(n, "bread") || hasWord(n, "pie")
			|| hasWord(n, "pizza") || hasWord(n, "stew") || hasWord(n, "curry")
			|| hasWord(n, "kebab") || hasWord(n, "cooked") || hasWord(n, "lobster")
			|| hasWord(n, "swordfish") || hasWord(n, "shark") || hasWord(n, "trout")
			|| hasWord(n, "salmon") || hasWord(n, "tuna") || hasWord(n, "herring")
			|| hasWord(n, "sardine") || hasWord(n, "anchovies") || hasWord(n, "shrimps")
			|| hasWord(n, "monkfish") || hasWord(n, "anglerfish") || hasWord(n, "karambwan")
			|| hasWord(n, "meat") || hasWord(n, "chicken") || hasWord(n, "chocolate")
			|| hasWord(n, "crackers") || hasWord(n, "bandages");
	}

	private static boolean isDrinkName(String n) {
		if (n.equals("empty wine bottle") || n.equals("keg of beer")
			|| n.equals("beer-soaked hand") || n.endsWith(" barrel") || n.endsWith(" glass")) {
			return false;
		}
		if (hasWord(n, "ale") || hasWord(n, "beer") || hasWord(n, "stout")
			|| hasWord(n, "cider") || hasWord(n, "mead") || hasWord(n, "wine")
			|| hasWord(n, "rum") || hasWord(n, "vodka") || hasWord(n, "whisky")
			|| hasWord(n, "gin") || hasWord(n, "brandy") || hasWord(n, "grog")
			|| hasWord(n, "bitter") || hasWord(n, "punch") || hasWord(n, "blast")) {
			return true;
		}
		return n.contains("chef's delight") || n.contains("axeman's folly")
			|| n.contains("slayer's respite") || n.contains("slayer respite")
			|| n.contains("blurberry special") || n.equals("short green guy")
			|| n.equals("drunk dragon") || n.equals("choc saturday")
			|| n.contains("wizard blizzard") || n.contains("mind bomb")
			|| n.equals("mature wmb") || n.startsWith("mixed ")
			|| n.startsWith("premade ") || n.contains("nettle tea")
			|| n.equals("cup of tea") || n.equals("tenti pineapple")
			|| n.equals("alco-chunks");
	}

	private static boolean isPreparedFoodName(String n) {
		switch (n) {
			case "baguette":
			case "roll":
			case "triangle sandwich":
			case "square sandwich":
			case "crackers":
			case "chilli con carne":
			case "choc-ice":
			case "brulee":
			case "brulee supreme":
			case "field ration":
			case "bandages":
			case "tofu":
			case "poisoned tofu":
			case "wrapped oomlie":
			case "seasoned chompy":
			case "skewered beast":
			case "skewered chompy":
			case "skewered rabbit":
			case "roast frog":
			case "roast rabbit":
			case "frogburger":
			case "frogspawn gumbo":
			case "green gloop soup":
			case "bat shish":
			case "grubs ? la mode":
			case "stuffed snake":
			case "odd stuffed snake":
			case "spider on stick":
			case "spinach roll":
			case "tenti pineapple":
			case "alco-chunks":
			case "monkey nuts":
			case "tchiki monkey nuts":
			case "tchiki nut paste":
			case "fried mushrooms":
			case "fried onions":
			case "veg ball":
			case "worm hole":
			case "spicy maggots":
			case "spicy worm":
			case "fillets":
			case "king worm":
				return true;
			default:
				return hasWord(n, "batta") || hasWord(n, "crunchies") || n.startsWith("grubs ");
		}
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

	private static int pouchLevel(String n) {
		switch (n) {
			case "abyssal lurker pouch": return 62;
			case "abyssal parasite pouch": return 54;
			case "abyssal titan pouch": return 93;
			case "adamant minotaur pouch": return 76;
			case "albino rat pouch": return 23;
			case "arctic bear pouch": return 71;
			case "barker toad pouch": return 66;
			case "beaver pouch": return 33;
			case "bloated leech pouch": return 49;
			case "bronze minotaur pouch": return 36;
			case "bull ant pouch": return 40;
			case "bunyip pouch": return 68;
			case "compost mound pouch": return 28;
			case "desert wyrm pouch": return 18;
			case "dreadfowl pouch": return 4;
			case "evil turnip pouch": return 42;
			case "fire titan pouch": return 79;
			case "forge regent pouch": return 76;
			case "fruit bat pouch": return 69;
			case "geyser titan pouch": return 89;
			case "giant chinchompa pouch": return 29;
			case "giant ent pouch": return 78;
			case "granite crab pouch": return 16;
			case "granite lobster pouch": return 74;
			case "honey badger pouch": return 32;
			case "hydra pouch": return 80;
			case "ibis pouch": return 56;
			case "ice titan pouch": return 79;
			case "iron minotaur pouch": return 46;
			case "iron titan pouch": return 95;
			case "karam. overlord pouch": return 58;
			case "lava titan pouch": return 83;
			case "macaw pouch": return 41;
			case "magpie pouch": return 47;
			case "mithril minotaur pouch": return 66;
			case "moss titan pouch": return 79;
			case "obsidian golem pouch": return 73;
			case "pack yak pouch": return 96;
			case "praying mantis pouch": return 75;
			case "pyrelord pouch": return 46;
			case "ravenous locust pouch": return 70;
			case "rune minotaur pouch": return 86;
			case "smoke devil pouch": return 61;
			case "sp. cockatrice pouch": return 43;
			case "sp. coraxatrice pouch": return 43;
			case "sp. guthatrice pouch": return 43;
			case "sp. pengatrice pouch": return 43;
			case "sp. saratrice pouch": return 43;
			case "sp. vulatrice pouch": return 43;
			case "sp. zamatrice pouch": return 43;
			case "spirit cobra pouch": return 63;
			case "spirit dagannoth pouch": return 83;
			case "spirit graahk pouch": return 57;
			case "spirit jelly pouch": return 55;
			case "spirit kalphite pouch": return 25;
			case "spirit kyatt pouch": return 57;
			case "spirit larupia pouch": return 57;
			case "spirit mosquito pouch": return 17;
			case "spirit scorpion pouch": return 19;
			case "spirit spider pouch": return 10;
			case "spirit terrorbird pouch": return 52;
			case "spirit tz-kih pouch": return 22;
			case "spirit wolf pouch": return 1;
			case "steel minotaur pouch": return 56;
			case "steel titan pouch": return 99;
			case "stranger plant pouch": return 64;
			case "swamp titan pouch": return 85;
			case "talon beast pouch": return 77;
			case "thorny snail pouch": return 13;
			case "unicorn stallion pouch": return 88;
			case "vampire bat pouch": return 31;
			case "void ravager pouch": return 34;
			case "void shifter pouch": return 34;
			case "void spinner pouch": return 34;
			case "void torcher pouch": return 34;
			case "war tortoise pouch": return 67;
			case "wolpertinger pouch": return 92;
			default: return 0;
		}
	}

	private static int scrollLevel(String n) {
		switch (n) {
			case "abyssal drain scroll": return 54;
			case "abyssal stealth scroll": return 62;
			case "acorn missile scroll": return 78;
			case "addy bull rush scroll": return 76;
			case "ambush scroll": return 57;
			case "arctic blast scroll": return 71;
			case "blood drain scroll": return 49;
			case "boil scroll": return 89;
			case "bronze bull rush scroll": return 36;
			case "call to arms scroll": return 34;
			case "cheese feast scroll": return 23;
			case "crushing claw scroll": return 74;
			case "deadly claw scroll": return 77;
			case "dissolve scroll": return 55;
			case "doomsphere scroll": return 58;
			case "dreadfowl strike scroll": return 4;
			case "dust cloud scroll": return 61;
			case "ebon thunder scroll": return 83;
			case "egg spawn scroll": return 10;
			case "electric lash scroll": return 18;
			case "essence shipment scroll": return 93;
			case "evil flames scroll": return 42;
			case "explode scroll": return 29;
			case "famine scroll": return 70;
			case "fireball assault scroll": return 22;
			case "fish rain scroll": return 56;
			case "fruitfall scroll": return 69;
			case "generate compost scroll": return 28;
			case "goad scroll": return 57;
			case "healing aura scroll": return 88;
			case "herbcall scroll": return 41;
			case "howl scroll": return 1;
			case "immense heat scroll": return 46;
			case "inferno scroll": return 76;
			case "insane ferocity scroll": return 32;
			case "iron bull rush scroll": return 46;
			case "iron within scroll": return 95;
			case "magic focus scroll": return 92;
			case "mantis strike scroll": return 75;
			case "mith bull rush scroll": return 66;
			case "multichop scroll": return 33;
			case "oph. incubation scroll": return 63;
			case "pester scroll": return 17;
			case "petrifying gaze scroll": return 43;
			case "poisonous blast scroll": return 64;
			case "regrowth scroll": return 80;
			case "rending scroll": return 57;
			case "rune bull rush scroll": return 86;
			case "sandstorm scroll": return 25;
			case "slime spray scroll": return 13;
			case "spike shot scroll": return 83;
			case "steel bull rush scroll": return 56;
			case "steel of legends scroll": return 99;
			case "stony shell scroll": return 16;
			case "swallow whole scroll": return 68;
			case "swamp plague scroll": return 85;
			case "testudo scroll": return 67;
			case "thieving fingers scroll": return 47;
			case "tireless run scroll": return 52;
			case "titan's con. scroll": return 79;
			case "toad bark scroll": return 66;
			case "unburden scroll": return 40;
			case "vampire touch scroll": return 31;
			case "venom shot scroll": return 19;
			case "volcanic str. scroll": return 73;
			case "winter storage scroll": return 96;
			default: return 0;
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
