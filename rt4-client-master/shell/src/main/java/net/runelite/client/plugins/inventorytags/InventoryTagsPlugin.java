/*
 * 9Lite inventory tags plugin (not RuneLite code).
 *
 * RuneLite's InventoryTagsPlugin/InventoryTagsOverlay are the behavioural
 * reference: an item you have tagged is marked in the inventory with a coloured
 * outline, an optional fill at a configurable opacity, and an optional
 * underline, and the colour is stored per item under "tag_<item id>" in the
 * "inventorytags" config group. This draws the same three styles in the same
 * order, on the same config keys, using the slot rectangles from
 * rt4.InventoryBounds - which in turn are the rectangles the client's own
 * inventory hit-test uses, so a tag lands exactly over the slot it belongs to.
 *
 * RuneLite tags from the item's right-click menu, on the inventory widget only;
 * this plugin appends "Tag item" / "Remove tag" to the backpack's menu entries
 * and refuses every other inventory component (a shop's stock, a bank's slots),
 * because the tag is drawn in the backpack's slot rectangles and nowhere else.
 * The stored tag keys are RuneLite's.
 */
package net.runelite.client.plugins.inventorytags;

import java.awt.Color;
import java.awt.Rectangle;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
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

@PluginDescriptor(
	name = "Inventory Tags",
	description = "Show a coloured tag over items in your inventory",
	configName = "inventorytags",
	tags = {"tag", "tags", "inventory", "item"},
	// Off by default, as in RuneLite (see docs/DEFAULTS_DECISION.md).
	enabledByDefault = false
)
public final class InventoryTagsPlugin extends Plugin implements OverlayPainter {
	/** Where RuneLite stores one item's tag: the group is the config group. */
	private static final String TAG_KEY_PREFIX = "tag_";
	/** The colour an id from the config list is tagged with. */
	private static final Color DEFAULT_TAG_COLOR = Color.GREEN;
	/**
	 * The colours the menu entry cycles through, in the order RuneLite's tag menu
	 * lists them. RuneLite offers one entry per colour; 9Lite's menu has room for
	 * one, so each use of "Tag item" moves to the next colour and "Remove tag"
	 * clears it.
	 */
	private static final Color[] TAG_COLORS = {
		Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.CYAN, Color.MAGENTA,
	};
	private static final String TAG_OPTION = "Tag item";
	private static final String UNTAG_OPTION = "Remove tag";
	/** The item the menu entries were added for, so they are not added twice per tick. */
	private int menuItemId = -1;
	/** Prints the components a tag entry was refused for, to check the gate in game. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugTags");
	/** The last refused component, so its line is printed once and not every cycle. */
	private int skippedComponentId = -1;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	public InventoryTagsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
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
		// The entries live in the client's menu, so the request for them has to be
		// withdrawn when the plugin goes away.
		MiniMenu.inventoryTagMenuOption = 0;
	}

	/** Applies a tag click: cycle to the next colour, or clear the tag. */
	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null || entry.getType() != MenuAction.RUNELITE) {
			return;
		}
		final String option = entry.getOption();
		final int itemId = entry.getParam0();
		if (itemId < 0) {
			return;
		}
		if (UNTAG_OPTION.equals(option)) {
			configManager.unsetConfiguration(InventoryTagsConfig.GROUP, TAG_KEY_PREFIX + itemId);
			menuItemId = -1;
			return;
		}
		if (!TAG_OPTION.equals(option)) {
			return;
		}
		final Color current = tagFor(itemId, configManager.getConfig(InventoryTagsConfig.class));
		final Color next = nextColor(current);
		configManager.setConfiguration(InventoryTagsConfig.GROUP, TAG_KEY_PREFIX + itemId,
			"{\"color\":\"" + hex(next) + "\"}");
		menuItemId = -1;
	}

	/** The colour after {@code current} in the cycle; the first one when untagged. */
	private static Color nextColor(Color current) {
		if (current == null) {
			return TAG_COLORS[0];
		}
		for (int i = 0; i < TAG_COLORS.length; i++) {
			if (sameRgb(TAG_COLORS[i], current)) {
				return TAG_COLORS[(i + 1) % TAG_COLORS.length];
			}
		}
		return TAG_COLORS[0];
	}

	private static boolean sameRgb(Color a, Color b) {
		return a.getRGB() == b.getRGB();
	}

	/** {@code rrggbb}, the form RuneLite stores a tag colour in. */
	private static String hex(Color color) {
		return String.format("%06x", color.getRGB() & 0xFFFFFF);
	}

	/**
	 * Tells the client which tag options the backpack item under the pointer should
	 * get: 1 for "Tag item", 2 when it is already tagged (so "Remove tag" is added
	 * too), 0 when the pointer is not over an item.
	 *
	 * <p>This has to be settled while the menu is still shut, because the client
	 * builds an item's entries in one pass when the menu opens and refuses new ones
	 * after that. The painter runs every frame, so the value it leaves behind is the
	 * one the next right-click uses.</p>
	 */
	private void updateMenuOption() {
		final Component inventory = openInventory();
		final int slot = MiniMenu.inventoryHoverSlot;
		final int itemId = inventory == null || slot < 0 ? -1 : InventoryBounds.itemAt(inventory, slot);
		if (itemId < 0) {
			// Deliberately not cleared here. Once a menu is open the backpack is covered, so the
			// painter cannot see the item it is still supposed to be describing; the client's own
			// recorded item (or a shutDown) decides when the option goes away.
			return;
		}
		final boolean tagged = tagFor(itemId, configManager.getConfig(InventoryTagsConfig.class)) != null;
		MiniMenu.inventoryTagMenuOption = tagged ? 2 : 1;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		updateMenuOption();
		final InventoryTagsConfig config = configManager.getConfig(InventoryTagsConfig.class);
		if (!config.showTagOutline() && !config.showTagFill() && !config.showTagUnderline()) {
			return;
		}
		final Component inventory = openInventory();
		if (inventory == null) {
			return;
		}
		// The backpack is an interface, and a painter's default clip is the game
		// view, so the clip has to come off for anything drawn over a slot to
		// survive.
		graphics.beginCanvasDrawing();
		try {
			final int slots = InventoryBounds.slotCount(inventory);
			for (int slot = 0; slot < slots; slot++) {
				final int itemId = InventoryBounds.itemAt(inventory, slot);
				if (itemId < 0) {
					continue;
				}
				final Color color = tagFor(itemId, config);
				if (color == null) {
					continue;
				}
				final Rectangle bounds = InventoryBounds.absoluteSlotBounds(inventory,
					InventoryBounds.INVENTORY_INTERFACE, slot);
				if (bounds == null) {
					continue;
				}
				drawTag(graphics, bounds, color, config);
			}
		} finally {
			graphics.endCanvasDrawing();
		}
	}

	/**
	 * The backpack component, or null when it is not on screen.
	 *
	 * <p>{@code rectangleLoop} is the client's frame counter: the layout pass sets it
	 * on every component it draws, so a component still carrying the current (or the
	 * previous) loop is drawn this frame - see
	 * {@link InventoryBounds#laidOutThisFrame}, which allows that one cycle because
	 * painters run in the middle of the pass. That is what keeps a tag from being
	 * painted over the game view while the backpack tab is closed: the component
	 * keeps its last drawn origin, but its stamp falls behind and it stops counting
	 * as drawn.</p>
	 */
	private static Component openInventory() {
		final Component inventory = InventoryBounds.component(InventoryBounds.INVENTORY_INTERFACE,
			InventoryBounds.INVENTORY_COMPONENT);
		if (inventory == null || !inventory.liteDrawValid || !InventoryBounds.laidOutThisFrame(inventory)) {
			return null;
		}
		return inventory;
	}

	/**
	 * The colour an item is tagged with, or null when it is not tagged. A stored
	 * tag wins over the config list, the way a right-click tag would.
	 */
	private Color tagFor(int itemId, InventoryTagsConfig config) {
		final String stored = configManager.getConfiguration(InventoryTagsConfig.GROUP,
			TAG_KEY_PREFIX + itemId);
		if (stored != null) {
			final Color parsed = parseTagColor(stored);
			if (parsed != null) {
				return parsed;
			}
		}
		return listed(itemId, config.taggedItems()) ? DEFAULT_TAG_COLOR : null;
	}

	/**
	 * Reads the colour out of a stored tag. RuneLite writes the tag as JSON
	 * ({@code {"color":"ff0000"}}), so the hex value is picked out of whatever
	 * surrounds it and the rest is not interpreted.
	 */
	static Color parseTagColor(String stored) {
		final int hash = stored.indexOf("color");
		if (hash < 0) {
			return null;
		}
		int i = hash + "color".length();
		while (i < stored.length() && !isHex(stored.charAt(i))) {
			i++;
		}
		int end = i;
		while (end < stored.length() && isHex(stored.charAt(end))) {
			end++;
		}
		if (end - i < 6) {
			return null;
		}
		try {
			return new Color(Integer.parseInt(stored.substring(i, i + 6), 16));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static boolean isHex(char c) {
		return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
	}

	/** Whether an item id appears in the comma separated list. */
	static boolean listed(int itemId, String ids) {
		if (ids == null || ids.isEmpty()) {
			return false;
		}
		for (String part : ids.split(",")) {
			final String trimmed = part.trim();
			if (trimmed.isEmpty()) {
				continue;
			}
			try {
				if (Integer.parseInt(trimmed) == itemId) {
					return true;
				}
			} catch (NumberFormatException ignored) {
				// A stray word in the list is skipped, not fatal.
			}
		}
		return false;
	}

	/** Outline, then fill, then underline: RuneLite's order, so the fill sits under the border. */
	private static void drawTag(OverlayGraphics graphics, Rectangle bounds, Color color,
		InventoryTagsConfig config) {
		if (config.showTagFill()) {
			final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(),
				Math.max(0, Math.min(255, config.fillOpacity())));
			graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height, fill);
		}
		if (config.showTagOutline()) {
			graphics.drawRect(bounds.x, bounds.y, bounds.width, bounds.height, color);
		}
		if (config.showTagUnderline()) {
			final int y = bounds.y + bounds.height - 1;
			graphics.drawLine(bounds.x, y, bounds.x + bounds.width, y, color);
		}
	}
}
