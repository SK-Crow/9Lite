/*
 * 9Lite Inventory Grid config (not RuneLite code).
 *
 * Defaults, keys and descriptions follow RuneLite's inventorygrid group.
 */
package net.runelite.client.plugins.inventorygrid;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(InventoryGridConfig.GROUP)
public interface InventoryGridConfig extends Config {
	String GROUP = "inventorygrid";

	@ConfigItem(
		position = 2,
		keyName = "showHighlight",
		name = "Highlight background",
		description = "Show a background highlight on the new slot."
	)
	default boolean showHighlight() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showGrid",
		name = "Show grid",
		description = "Show a grid on the inventory while dragging."
	)
	default boolean showGrid() {
		return true;
	}

	@Alpha
	@ConfigItem(
		position = 4,
		keyName = "gridColor",
		name = "Grid color",
		description = "The color of the grid."
	)
	default Color gridColor() {
		return new Color(255, 255, 255, 45);
	}

	@Alpha
	@ConfigItem(
		position = 5,
		keyName = "highlightColor",
		name = "Highlight color",
		description = "The color of the new inventory slot highlight."
	)
	default Color highlightColor() {
		return new Color(0, 255, 0, 45);
	}

	@ConfigItem(
		position = 6,
		keyName = "showItem",
		name = "Show item",
		description = "Show a preview of the item in the new slot."
	)
	default boolean showItem() {
		return true;
	}
}
