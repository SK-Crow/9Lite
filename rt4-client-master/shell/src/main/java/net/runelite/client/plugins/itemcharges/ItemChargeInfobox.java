/*
 * 9Lite item charge infobox (not RuneLite code).
 *
 * RuneLite's ItemChargeInfobox: the item's own icon with the charges left under
 * it, the count turning the low and very low warning colours as it runs out. The
 * box is rebuilt with the item whenever the stack in the backpack changes, which
 * is what RuneLite does when its infobox no longer matches the item in the slot.
 */
package net.runelite.client.plugins.itemcharges;

import java.awt.Color;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import rt4.Sprite;

final class ItemChargeInfobox extends InfoBox {
	private final ItemChargesPlugin plugin;
	private final String itemName;

	private int itemId;
	private int charges;

	ItemChargeInfobox(ItemChargesPlugin plugin, String itemName, int itemId, int charges) {
		this.plugin = plugin;
		this.itemName = itemName;
		this.itemId = itemId;
		this.charges = charges;
		setTooltip(itemName);
		setPriority(InfoBoxPriority.MED);
	}

	int getItemId() {
		return itemId;
	}

	int getCharges() {
		return charges;
	}

	void set(int itemId, int charges) {
		this.itemId = itemId;
		this.charges = charges;
	}

	@Override
	public Sprite getImage() {
		return ItemChargeIcons.get(itemId);
	}

	@Override
	public String getText() {
		return String.valueOf(charges);
	}

	@Override
	public Color getTextColor() {
		final ItemChargesConfig config = plugin.config();
		if (charges <= config.veryLowWarning()) {
			return config.veryLowWarningColor();
		}
		if (charges <= config.lowWarning()) {
			return config.lowWarningolor();
		}
		return Color.WHITE;
	}

	@Override
	public String getName() {
		return "Charges " + itemName;
	}
}
