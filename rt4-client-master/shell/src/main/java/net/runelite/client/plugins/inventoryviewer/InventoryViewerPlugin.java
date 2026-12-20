/*
 * 9Lite Inventory Viewer plugin (not RuneLite code).
 *
 * RuneLite's InventoryViewerPlugin and InventoryViewerOverlay are the
 * behavioural reference. The plugin draws a bottom-right panel with the 28
 * backpack slots in a four-column grid, 36x32 item icons with the amount drawn
 * into the icon, and a blank placeholder for each empty slot so the panel does
 * not change size. The panel is off by default, as in RuneLite.
 *
 * The client's own inventory 93 is the backpack and item icons come from the
 * same renderer the backpack uses (Inv.getObjectSprite with item 1 outline and
 * the game's item shadow colour). RuneLite's hideIfInventoryActive hides the
 * panel while the inventory tab is open or the bank window is open; here that
 * is the showing backpack tab (interface 149) or bank interface 762.
 *
 * Settings follow RuneLite's inventoryViewer group: toggleKeybind (Keybind,
 * not set by default), hiddenDefault (off) and hideIfInventoryActive (off).
 * The keybind listener matches RuneLite's HotkeyListener: it fires once per
 * press, ignores repeats until release, consumes the key and its typed event,
 * and clears its pressed state when focus is lost.
 */
package net.runelite.client.plugins.inventoryviewer;

import java.awt.Color;
import java.awt.event.KeyEvent;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import rt4.Camera;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.InventoryBounds;
import rt4.Node;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.Sprite;

@PluginDescriptor(
	name = "Inventory Viewer",
	description = "Add an overlay showing the contents of your inventory",
	tags = {"alternate", "items", "overlay", "second"},
	configName = InventoryViewerConfig.GROUP,
	enabledByDefault = false
)
public final class InventoryViewerPlugin extends Plugin implements OverlayPainter {
	/** RuneLite's InventoryID.INV: 2009scape's backpack container id. */
	static final int INVENTORY_CONTAINER = 93;
	static final int INVENTORY_SIZE = 28;
	static final int COLUMNS = 4;
	static final int ROWS = 7;
	static final int ICON_WIDTH = 36;
	static final int ICON_HEIGHT = 32;
	static final int GAP_X = 6;
	static final int GAP_Y = 4;
	static final int BORDER = ComponentConstants.STANDARD_BORDER;
	/** RuneLite's PanelComponent preferred width: 4 * (36 + 6). */
	static final int PREFERRED_WIDTH = COLUMNS * (ICON_WIDTH + GAP_X);
	/** The panel's steady-state size: content plus the 4px border on each side. */
	static final int PANEL_WIDTH = COLUMNS * ICON_WIDTH + (COLUMNS - 1) * GAP_X + BORDER * 2;
	static final int PANEL_HEIGHT = ROWS * ICON_HEIGHT + (ROWS - 1) * GAP_Y + BORDER * 2;
	/** RuneLite's SnapCorners BORDER: the panel sits this far from the view edge. */
	static final int PANEL_MARGIN = 5;
	/** RuneLite's SpritePixels.DEFAULT_SHADOW_COLOR, also the backpack's shadow. */
	static final int ITEM_SHADOW = 3153952;
	static final int BANK_INTERFACE = 762;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugInventoryViewer");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final KeyManager keyManager;
	private final KeyListener hotkeyListener = new HotkeyListener();
	private boolean hidden;
	private boolean keyHeld;
	private boolean consumingTyped;
	private String lastDebug;

	public InventoryViewerPlugin(ConfigManager configManager, OverlayLayer overlayLayer, KeyManager keyManager) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.keyManager = keyManager;
	}

	@Override
	public void startUp() {
		hidden = config() != null && config().hiddenDefault();
		if (DEBUG) {
			final InventoryViewerConfig current = config();
			System.out.println("InventoryViewer: keybind="
				+ (current == null ? "<no config>" : current.toggleKeybind())
				+ " hiddenDefault=" + (current != null && current.hiddenDefault()));
		}
		keyHeld = false;
		consumingTyped = false;
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
		if (keyManager != null) {
			keyManager.registerKeyListener(hotkeyListener);
		}
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		if (keyManager != null) {
			keyManager.unregisterKeyListener(hotkeyListener);
		}
		hidden = false;
		keyHeld = false;
		consumingTyped = false;
		lastDebug = null;
	}

	private InventoryViewerConfig config() {
		return configManager == null ? null : configManager.getConfig(InventoryViewerConfig.class);
	}

	/** Whether the overlay is currently toggled hidden. */
	boolean isHidden() {
		return hidden;
	}

	void toggle() {
		hidden = !hidden;
		if (DEBUG) {
			System.out.println("InventoryViewer: hidden=" + hidden);
		}
	}

	/** RuneLite HotkeyListener: toggles on a fresh press, ignores held repeats. */
	private final class HotkeyListener implements KeyListener {
		@Override
		public void focusLost() {
			keyHeld = false;
			consumingTyped = false;
		}

		@Override
		public void keyPressed(KeyEvent e) {
			final InventoryViewerConfig config = config();
			final Keybind bind = config == null ? null : config.toggleKeybind();
			if (DEBUG && bind != null
				&& (e.getKeyCode() == bind.getKeyCode() || bind.matches(e))) {
				System.out.println("InventoryViewer: key code=" + e.getKeyCode()
					+ " ext=" + e.getExtendedKeyCode() + " mods=" + e.getModifiersEx()
					+ " bind=" + bind);
			}
			if (bind == null || !bind.matches(e)) {
				return;
			}
			final boolean wasPressed = keyHeld;
			keyHeld = true;
			if (!wasPressed) {
				toggle();
			}
			if (Keybind.getModifierForKeyCode(e.getKeyCode()) == null) {
				consumingTyped = true;
				e.consume();
			}
		}

		@Override
		public void keyReleased(KeyEvent e) {
			final InventoryViewerConfig config = config();
			final Keybind bind = config == null ? null : config.toggleKeybind();
			if (bind != null && bind.matches(e)) {
				keyHeld = false;
				consumingTyped = false;
			}
		}

		@Override
		public void keyTyped(KeyEvent e) {
			if (consumingTyped) {
				e.consume();
			}
		}
	}

	/** RuneLite's visibility rule: hidden, hidden on inventory/bank, or no container. */
	static boolean shouldRender(boolean hidden, boolean hideIfInventoryActive,
		boolean inventoryTabActive, boolean bankOpen, boolean inventoryPresent) {
		if (hidden) {
			return false;
		}
		if (hideIfInventoryActive && (inventoryTabActive || bankOpen)) {
			return false;
		}
		return inventoryPresent;
	}

	static int slotX(int slot) {
		return BORDER + (slot % COLUMNS) * (ICON_WIDTH + GAP_X);
	}

	static int slotY(int slot) {
		return BORDER + (slot / COLUMNS) * (ICON_HEIGHT + GAP_Y);
	}

	/** The item id in a backpack slot, or -1. Container 93 stores ids directly. */
	static int itemIdAt(Inv inventory, int slot) {
		if (inventory == null || inventory.objectIds == null || slot < 0 || slot >= INVENTORY_SIZE
			|| slot >= inventory.objectIds.length) {
			return -1;
		}
		return inventory.objectIds[slot];
	}

	static int itemCountAt(Inv inventory, int slot) {
		if (inventory == null || inventory.objectStackSizes == null || slot < 0 || slot >= INVENTORY_SIZE
			|| slot >= inventory.objectStackSizes.length) {
			return 0;
		}
		return inventory.objectStackSizes[slot];
	}

	static int occupiedSlots(Inv inventory) {
		int count = 0;
		for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
			if (itemIdAt(inventory, slot) >= 0 && itemCountAt(inventory, slot) > 0) {
				count++;
			}
		}
		return count;
	}

	private static Inv inventory() {
		return (Inv) Inv.objectContainerCache.get(INVENTORY_CONTAINER);
	}

	/** The showing backpack tab (interface 149), as in RuneLite's TOPLEVEL_PANEL. */
	static boolean inventoryTabActive() {
		return InterfaceList.isTabPaneShown(InventoryBounds.INVENTORY_INTERFACE);
	}

	/** Whether the bank interface 762 is open, like RuneLite's Bankmain widget check. */
	static boolean bankOpen() {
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

	/** The panel background: RuneLite's Overlay color, defaulting to the standard brown. */
	private Color background() {
		if (configManager == null) {
			return ComponentConstants.STANDARD_BACKGROUND_COLOR;
		}
		final Color configured = configManager.getConfig(RuneLiteConfig.class).overlayBackgroundColor();
		return configured == null ? ComponentConstants.STANDARD_BACKGROUND_COLOR : configured;
	}

	/** The flags the item's icon carries, matching RuneLite's ItemQuantityMode. */
	static boolean drawAmount(int itemId, int quantity) {
		final ObjType type = ObjTypeList.get(itemId);
		return type != null ? type.stackable == 1 : quantity > 1;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		final InventoryViewerConfig config = config();
		final Inv inventory = inventory();
		final boolean tabActive = inventoryTabActive();
		final boolean bank = bankOpen();
		final boolean show = shouldRender(hidden,
			config != null && config.hideIfInventoryActive(), tabActive, bank, inventory != null);
		if (DEBUG) {
			final String summary = "visible=" + show + " hidden=" + hidden
				+ " items=" + occupiedSlots(inventory) + " tab=" + tabActive + " bank=" + bank;
			if (!summary.equals(lastDebug)) {
				lastDebug = summary;
				System.out.println("InventoryViewer: " + summary);
			}
		}
		if (!show) {
			return;
		}
		final int x = Camera.viewportX + Camera.viewportWidth - PANEL_MARGIN - PANEL_WIDTH;
		final int y = Camera.viewportY + Camera.viewportHeight - PANEL_MARGIN - PANEL_HEIGHT;
		graphics.fillRect(x, y, PANEL_WIDTH, PANEL_HEIGHT, background());
		for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
			final int itemId = itemIdAt(inventory, slot);
			final int quantity = itemCountAt(inventory, slot);
			if (itemId < 0 || quantity <= 0) {
				continue;
			}
			final Sprite sprite = Inv.getObjectSprite(1, itemId, drawAmount(itemId, quantity),
				quantity, ITEM_SHADOW);
			if (sprite != null) {
				graphics.drawSprite(sprite, x + slotX(slot), y + slotY(slot));
			}
		}
	}

	/** Synthetic check for --inventory-viewer-test. */
	public static String inventoryViewerTestSummary() {
		final boolean layout = COLUMNS == 4 && ROWS == 7 && INVENTORY_SIZE == COLUMNS * ROWS
			&& ICON_WIDTH == 36 && ICON_HEIGHT == 32
			&& PREFERRED_WIDTH == 168
			&& PANEL_WIDTH == 170 && PANEL_HEIGHT == 256
			&& slotX(0) == 4 && slotY(0) == 4
			&& slotX(3) == 130 && slotY(3) == 4
			&& slotX(4) == 4 && slotY(4) == 40
			&& slotX(27) == 130 && slotY(27) == 220
			&& slotX(27) + ICON_WIDTH + BORDER == PANEL_WIDTH
			&& slotY(27) + ICON_HEIGHT + BORDER == PANEL_HEIGHT;

		final boolean visibility = shouldRender(false, false, true, false, true)
			&& shouldRender(false, false, false, true, true)
			&& !shouldRender(true, false, false, false, true)
			&& !shouldRender(false, false, false, false, false)
			&& !shouldRender(false, true, true, false, true)
			&& !shouldRender(false, true, false, true, true)
			&& shouldRender(false, true, false, false, true);

		final Inv bag = new Inv();
		bag.objectIds = new int[INVENTORY_SIZE];
		bag.objectStackSizes = new int[INVENTORY_SIZE];
		for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
			bag.objectIds[slot] = -1;
		}
		bag.objectIds[0] = 2428;
		bag.objectStackSizes[0] = 1;
		bag.objectIds[1] = 995;
		bag.objectStackSizes[1] = 100;
		bag.objectIds[27] = 4151;
		bag.objectStackSizes[27] = 1;
		bag.objectIds[5] = 1234;
		bag.objectStackSizes[5] = 0;
		final boolean slots = itemIdAt(bag, 0) == 2428 && itemCountAt(bag, 0) == 1
			&& itemIdAt(bag, 1) == 995 && itemCountAt(bag, 1) == 100
			&& itemIdAt(bag, 5) == 1234 && itemCountAt(bag, 5) == 0
			&& itemIdAt(bag, 2) == -1 && itemCountAt(bag, 2) == 0
			&& itemIdAt(bag, 27) == 4151 && itemCountAt(bag, 27) == 1
			&& itemIdAt(bag, 28) == -1 && itemCountAt(bag, 28) == 0
			&& itemIdAt(null, 0) == -1 && itemCountAt(null, 0) == 0
			&& occupiedSlots(bag) == 3
			&& occupiedSlots(null) == 0;

		final java.io.File file = new java.io.File("9lite-inventory-viewer-test.json");
		file.delete();
		final ConfigManager configManager = new ConfigManager(file);
		final InventoryViewerConfig defaults = configManager.getConfig(InventoryViewerConfig.class);
		final boolean defaultsOk = InventoryViewerConfig.GROUP.equals("inventoryViewer")
			&& Keybind.NOT_SET.equals(defaults.toggleKeybind())
			&& !defaults.hiddenDefault()
			&& !defaults.hideIfInventoryActive();
		configManager.setConfiguration(InventoryViewerConfig.GROUP, "toggleKeybind",
			new Keybind(KeyEvent.VK_F9, 0));
		configManager.setConfiguration(InventoryViewerConfig.GROUP, "hiddenDefault", true);
		configManager.setConfiguration(InventoryViewerConfig.GROUP, "hideIfInventoryActive", true);
		final InventoryViewerConfig changed = configManager.getConfig(InventoryViewerConfig.class);
		final boolean settings = changed.toggleKeybind().getKeyCode() == KeyEvent.VK_F9
			&& changed.hiddenDefault() && changed.hideIfInventoryActive();

		final OverlayLayer overlayLayer = new OverlayLayer();
		final KeyManager keyManager = new KeyManager(null,
			new net.runelite.client.eventbus.EventBus());
		final InventoryViewerPlugin plugin = new InventoryViewerPlugin(configManager, overlayLayer, keyManager);
		plugin.startUp();
		final boolean startedHidden = plugin.isHidden() && !overlayLayer.isEmpty();
		// A fresh press toggles and consumes key + typed; the held repeat does not toggle again.
		final KeyEvent press = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(press);
		final boolean toggledShown = !plugin.isHidden() && press.isConsumed();
		final KeyEvent repeat = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(repeat);
		final boolean repeatIgnored = !plugin.isHidden();
		final KeyEvent typed = keyEvent(KeyEvent.KEY_TYPED, KeyEvent.VK_UNDEFINED, 'x');
		keyManager.processKeyTyped(typed);
		final boolean typedConsumed = typed.isConsumed();
		final KeyEvent wrong = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F8, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(wrong);
		final boolean wrongIgnored = !plugin.isHidden() && !wrong.isConsumed();
		keyManager.processKeyReleased(keyEvent(KeyEvent.KEY_RELEASED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED));
		final KeyEvent second = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(second);
		final boolean secondToggles = plugin.isHidden() && second.isConsumed();
		// Focus loss clears the held state, so the next press toggles again.
		plugin.hotkeyListener.focusLost();
		final KeyEvent afterFocus = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(afterFocus);
		final boolean focusReset = !plugin.isHidden();
		plugin.shutDown();
		final boolean stopped = !plugin.isHidden() && overlayLayer.isEmpty();
		final KeyEvent afterStop = keyEvent(KeyEvent.KEY_PRESSED, KeyEvent.VK_F9, KeyEvent.CHAR_UNDEFINED);
		keyManager.processKeyPressed(afterStop);
		final boolean unregistered = !plugin.isHidden() && !afterStop.isConsumed();
		// A fresh start with hiddenDefault true starts hidden again.
		plugin.startUp();
		final boolean restarted = plugin.isHidden();
		plugin.shutDown();
		file.delete();

		return "layout=" + layout
			+ " visibility=" + visibility
			+ " slots=" + slots
			+ " defaults=" + defaultsOk
			+ " settings=" + settings
			+ " started=" + startedHidden
			+ " toggled=" + toggledShown
			+ " repeat=" + repeatIgnored
			+ " typed=" + typedConsumed
			+ " wrong=" + wrongIgnored
			+ " second=" + secondToggles
			+ " focus=" + focusReset
			+ " stopped=" + stopped
			+ " unregistered=" + unregistered
			+ " restarted=" + restarted;
	}

	private static KeyEvent keyEvent(int id, int keyCode, char keyChar) {
		final KeyEvent event = new KeyEvent(new java.awt.Canvas(), id, System.currentTimeMillis(),
			0, keyCode, keyChar);
		try {
			final java.lang.reflect.Field field = KeyEvent.class.getDeclaredField("extendedKeyCode");
			field.setAccessible(true);
			field.setInt(event, keyCode);
		} catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
		return event;
	}
}
