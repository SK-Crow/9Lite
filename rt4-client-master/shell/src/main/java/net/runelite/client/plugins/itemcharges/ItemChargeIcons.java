/*
 * 9Lite item icons (not RuneLite code).
 *
 * The infobox shows the item itself, so the icon comes from the client's own
 * inventory renderer: {@code Inv.getObjectSprite} builds the same sprite the
 * backpack draws, in software, whether the scene is software or GL. In HD the
 * pixels are wrapped in a GL texture once and cached, which is how the skill
 * icons are drawn too.
 */
package net.runelite.client.plugins.itemcharges;

import java.util.HashMap;
import java.util.Map;
import rt4.GlRenderer;
import rt4.GlSprite;
import rt4.Inv;
import rt4.SoftwareSprite;
import rt4.Sprite;

final class ItemChargeIcons {
	private static final Map<Integer, Sprite> CACHE = new HashMap<>();
	/** 9Lite: step 864. The renderer epoch the cached sprites were built for. */
	private static int epoch = -1;

	private ItemChargeIcons() {
	}

	static Sprite get(int itemId) {
		synchronized (CACHE) {
			if (epoch != GlRenderer.spriteEpoch) {
				CACHE.clear();
				epoch = GlRenderer.spriteEpoch;
			}
			if (CACHE.containsKey(itemId)) {
				return CACHE.get(itemId);
			}
			Sprite sprite = null;
			try {
				sprite = Inv.getObjectSprite(0, itemId, false, 1, 1);
			} catch (RuntimeException ex) {
				sprite = null;
			}
			if (sprite instanceof SoftwareSprite && GlRenderer.enabled && GlRenderer.gl != null) {
				try {
					sprite = new GlSprite((SoftwareSprite) sprite);
				} catch (RuntimeException ex) {
					// No texture: the box keeps the item's name and count.
					sprite = null;
				}
			}
			CACHE.put(itemId, sprite);
			return sprite;
		}
	}
}
