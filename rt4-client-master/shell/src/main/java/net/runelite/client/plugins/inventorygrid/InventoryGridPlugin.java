/*
 * 9Lite Inventory Grid plugin (not RuneLite code).
 *
 * Shows a translucent grid over the inventory slots while an item is dragged,
 * highlights the slot under the pointer and draws a 30% preview of the dragged
 * item in the target slot and the target item back in the source slot. The
 * behaviour follows RuneLite's Inventory Grid plugin; the client's own drag
 * state provides the source slot, hovered target slot and slot rectangles.
 * This plugin is off by default, like RuneLite's Inventory Grid.
 */
package net.runelite.client.plugins.inventorygrid;

import java.awt.Color;
import java.awt.Rectangle;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Component;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.InventoryBounds;
import rt4.Mouse;
import rt4.Sprite;

@PluginDescriptor(
	name = "Inventory Grid",
	description = "Shows a grid over the inventory and a preview of where items will be dragged",
	tags = {"items", "overlay"},
	configName = InventoryGridConfig.GROUP,
	enabledByDefault = false
)
public final class InventoryGridPlugin extends Plugin implements OverlayPainter {
	/** The backpack, and the copy of the backpack drawn inside the bank window. */
	static final int INVENTORY_INTERFACE = InventoryBounds.INVENTORY_INTERFACE;
	static final int BANK_SIDE_INTERFACE = 763;
	/** RuneLite draws the preview at 0.3 alpha; 77/255 is the nearest byte. */
	static final int PREVIEW_ALPHA = 77;
	/** The item sprite args the client uses for a normal inventory item. */
	private static final int ITEM_SHADOW = 3153952;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugInventoryGrid");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private Component inventory;
	private boolean active;
	private int sourceSlot = -1;
	private int targetSlot = -1;
	private int draggedItemId = -1;
	private int targetItemId = -1;

	public InventoryGridPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		resetState();
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		resetState();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST) {
			resetState();
		}
	}

	/** Clears the overlay when the drag ends, the player logs out or the plugin stops. */
	void resetState() {
		inventory = null;
		active = false;
		sourceSlot = -1;
		targetSlot = -1;
		draggedItemId = -1;
		targetItemId = -1;
	}

	static boolean isSupportedInterface(int interfaceId) {
		return interfaceId == INVENTORY_INTERFACE || interfaceId == BANK_SIDE_INTERFACE;
	}

	static boolean isSupportedInventory(Component component) {
		if (component == null || component.type != 2 || component.objTypes == null) {
			return false;
		}
		return isSupportedInterface(component.id >> 16);
	}

	/**
	 * Advances the drag state for one frame. Returns true when the state changed.
	 * Package-private so the headless check can drive it.
	 */
	boolean sample(Component inventory, boolean dragging, int sourceSlot, int targetSlot) {
		final String before = snapshot();
		if (!dragging || !isSupportedInventory(inventory)) {
			resetState();
			return !before.equals(snapshot());
		}
		final int count = InventoryBounds.slotCount(inventory);
		if (sourceSlot < 0 || sourceSlot >= count) {
			resetState();
			return !before.equals(snapshot());
		}
		final int itemId = InventoryBounds.itemAt(inventory, sourceSlot);
		if (itemId < 0) {
			resetState();
			return !before.equals(snapshot());
		}
		final int target = targetSlot >= 0 && targetSlot < count ? targetSlot : -1;
		this.inventory = inventory;
		this.active = true;
		this.sourceSlot = sourceSlot;
		this.targetSlot = target;
		this.draggedItemId = itemId;
		this.targetItemId = target >= 0 ? InventoryBounds.itemAt(inventory, target) : -1;
		return !before.equals(snapshot());
	}

	private String snapshot() {
		return "active=" + active
			+ " source=" + sourceSlot
			+ " target=" + targetSlot
			+ " item=" + draggedItemId
			+ " targetItem=" + targetItemId;
	}

	/**
	 * The colour to fill a slot with, or null when nothing should be drawn.
	 * RuneLite fills the hovered slot with the highlight colour when that is on,
	 * otherwise every slot with the grid colour when Show grid is on.
	 */
	static Color fillFor(boolean hovered, boolean showGrid, boolean showHighlight,
		Color gridColor, Color highlightColor) {
		if (hovered && showHighlight) {
			return highlightColor;
		}
		return showGrid ? gridColor : null;
	}

	/** The slot under the pointer, or -1 when it is outside this inventory. */
	private static int targetSlotAt(Component inventory) {
		if (!isSupportedInventory(inventory)) {
			return -1;
		}
		return InventoryBounds.slotAtScreen(inventory, inventory.id >> 16,
			Mouse.lastMouseX, Mouse.lastMouseY);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		// Inventory Grid draws in the top pass, after every interface.
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		final Component dragged = InterfaceList.clickedInventoryComponent;
		final int target = InterfaceList.draggingClickedInventoryObject
			? targetSlotAt(dragged) : -1;
		final boolean changed = sample(dragged,
			InterfaceList.draggingClickedInventoryObject,
			InterfaceList.mouseOverInventoryObjectIndex, target);
		if (changed && DEBUG) {
			System.out.println("InventoryGrid: " + snapshot());
		}
		if (!active || configManager == null) {
			return;
		}
		final InventoryGridConfig config = configManager.getConfig(InventoryGridConfig.class);
		final int interfaceId = inventory.id >> 16;
		final int slots = InventoryBounds.slotCount(inventory);
		final Rectangle sourceBounds = InventoryBounds.absoluteSlotBounds(inventory,
			interfaceId, sourceSlot);
		final Rectangle targetBounds = targetSlot >= 0
			? InventoryBounds.absoluteSlotBounds(inventory, interfaceId, targetSlot) : null;

		for (int slot = 0; slot < slots; slot++) {
			final Rectangle bounds = InventoryBounds.absoluteSlotBounds(inventory,
				interfaceId, slot);
			if (bounds == null) {
				continue;
			}
			final boolean hovered = targetSlot >= 0 && slot == targetSlot;
			if (config.showItem() && hovered) {
				if (targetBounds != null) {
					drawPreview(graphics, sourceSlot, draggedItemId, targetBounds);
				}
				if (sourceBounds != null && targetItemId >= 0) {
					drawPreview(graphics, targetSlot, targetItemId, sourceBounds);
				}
			}
			final Color fill = fillFor(hovered, config.showGrid(), config.showHighlight(),
				config.gridColor(), config.highlightColor());
			if (fill != null) {
				graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height, fill);
			}
		}
	}

	/** Draws one slot's item sprite at the preview opacity over the given bounds. */
	private void drawPreview(OverlayGraphics graphics, int slot, int itemId, Rectangle bounds) {
		if (itemId < 0 || inventory.objCounts == null || slot < 0
			|| slot >= inventory.objCounts.length) {
			return;
		}
		final Sprite sprite = Inv.getObjectSprite(1, itemId, inventory.objDrawText,
			inventory.objCounts[slot], ITEM_SHADOW);
		graphics.drawSprite(sprite, bounds.x, bounds.y, PREVIEW_ALPHA);
	}

	/** Synthetic check for --inventory-grid-test, covering interfaces, drag state and config. */
	public static String inventoryGridTestSummary() {
		final boolean ids = "inventorygrid".equals(InventoryGridConfig.GROUP)
			&& INVENTORY_INTERFACE == 149
			&& BANK_SIDE_INTERFACE == 763
			&& PREVIEW_ALPHA == 77
			&& isSupportedInterface(149)
			&& isSupportedInterface(763)
			&& !isSupportedInterface(762)
			&& !isSupportedInterface(90)
			&& !isSupportedInterface(-1);

		final Component bag = new Component();
		bag.id = (INVENTORY_INTERFACE << 16) | 0;
		bag.type = 2;
		bag.baseWidth = 4;
		bag.baseHeight = 7;
		bag.objTypes = new int[28];
		bag.objCounts = new int[28];
		bag.objTypes[0] = 4151 + 1;
		bag.objCounts[0] = 1;
		bag.objTypes[5] = 995 + 1;
		bag.objCounts[5] = 100;
		final Component bankSide = new Component();
		bankSide.id = (BANK_SIDE_INTERFACE << 16) | 0;
		bankSide.type = 2;
		bankSide.baseWidth = 4;
		bankSide.baseHeight = 7;
		bankSide.objTypes = new int[28];
		bankSide.objCounts = new int[28];
		bankSide.objTypes[0] = 4151 + 1;
		bankSide.objCounts[0] = 1;
		final Component bankMain = new Component();
		bankMain.id = (762 << 16) | 73;
		bankMain.type = 2;
		bankMain.baseWidth = 4;
		bankMain.baseHeight = 7;
		bankMain.objTypes = new int[28];
		bankMain.objCounts = new int[28];
		bankMain.objTypes[0] = 4151 + 1;
		final Component notInventory = new Component();
		notInventory.id = (INVENTORY_INTERFACE << 16) | 0;
		notInventory.type = 0;
		notInventory.objTypes = new int[28];

		final String reset = "active=false source=-1 target=-1 item=-1 targetItem=-1";
		final InventoryGridPlugin plugin = new InventoryGridPlugin(null, null);
		final boolean initial = reset.equals(state(plugin));
		final boolean gate = !plugin.sample(bag, false, 0, 5)
			&& reset.equals(state(plugin))
			&& !plugin.sample(bag, true, 1, 5)
			&& reset.equals(state(plugin));

		final boolean supported = plugin.sample(bag, true, 0, 5)
			&& "active=true source=0 target=5 item=4151 targetItem=995".equals(state(plugin))
			&& plugin.sample(bankSide, true, 0, -1)
			&& "active=true source=0 target=-1 item=4151 targetItem=-1".equals(state(plugin))
			&& plugin.sample(bag, true, 0, 6)
			&& "active=true source=0 target=6 item=4151 targetItem=-1".equals(state(plugin))
			&& plugin.sample(bag, true, 0, 28)
			&& "active=true source=0 target=-1 item=4151 targetItem=-1".equals(state(plugin))
			&& plugin.sample(bag, true, 28, 5)
			&& reset.equals(state(plugin))
			&& plugin.sample(bag, true, 0, 5)
			&& !plugin.sample(bag, true, 0, 5)
			&& plugin.sample(bankMain, true, 0, 5)
			&& reset.equals(state(plugin))
			&& !plugin.sample(notInventory, true, 0, 5)
			&& reset.equals(state(plugin))
			&& !plugin.sample(null, true, 0, 5)
			&& reset.equals(state(plugin));

		final Color white = new Color(255, 255, 255, 45);
		final Color green = new Color(0, 255, 0, 45);
		final boolean colors = green.equals(fillFor(true, true, true, white, green))
			&& white.equals(fillFor(true, true, false, white, green))
			&& green.equals(fillFor(true, false, true, white, green))
			&& fillFor(true, false, false, white, green) == null
			&& white.equals(fillFor(false, true, true, white, green))
			&& fillFor(false, false, true, white, green) == null
			&& white.equals(fillFor(false, true, false, white, green));

		plugin.sample(bag, true, 0, 5);
		boolean resets = true;
		for (GameState gameState : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			plugin.sample(bag, true, 0, 5);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(gameState);
			plugin.onGameStateChanged(event);
			resets &= reset.equals(state(plugin));
		}
		plugin.sample(bag, true, 0, 5);
		plugin.shutDown();
		resets &= reset.equals(state(plugin));

		return "ids=" + ids
			+ " initial=" + initial
			+ " gate=" + gate
			+ " supported=" + supported
			+ " colors=" + colors
			+ " resets=" + resets;
	}

	private static String state(InventoryGridPlugin plugin) {
		return plugin.snapshot();
	}
}
