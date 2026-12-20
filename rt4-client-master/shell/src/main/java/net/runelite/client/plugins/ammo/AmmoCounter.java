/*
 * 9Lite ammo counter infobox (not RuneLite code).
 *
 * RuneLite's AmmoCounter is a Counter box with the equipped item's image, the
 * stack size short-formatted (12.3K, 1.5M) and the item name as its tooltip.
 * This is that box on the 9Lite infobox chassis.
 */
package net.runelite.client.plugins.ammo;

import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import net.runelite.client.util.QuantityFormatter;
import rt4.Sprite;

final class AmmoCounter extends InfoBox {
	private final int itemId;
	private final String name;
	private int count;

	AmmoCounter(int itemId, int count, String name) {
		this.itemId = itemId;
		this.count = Math.max(0, count);
		this.name = name == null ? "" : name;
		setTooltip(this.name);
		setPriority(InfoBoxPriority.MED);
	}

	int getItemId() {
		return itemId;
	}

	int getCount() {
		return count;
	}

	void setCount(int count) {
		this.count = Math.max(0, count);
	}

	@Override
	public Sprite getImage() {
		return AmmoIcons.get(itemId);
	}

	@Override
	public String getText() {
		return QuantityFormatter.quantityToRSDecimalStack(count);
	}
}
