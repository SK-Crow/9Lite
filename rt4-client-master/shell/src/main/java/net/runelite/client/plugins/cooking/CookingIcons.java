/*
 * 9Lite wine ferment icon (not RuneLite code).
 *
 * The ferment timer shows the jug of wine's own inventory sprite, built in
 * software by {@code Inv.getObjectSprite} and wrapped in a GL texture once when
 * the scene is GL. This is the same helper shape as the other infobox icons.
 */
package net.runelite.client.plugins.cooking;

import java.util.HashMap;
import java.util.Map;
import rt4.GlRenderer;
import rt4.GlSprite;
import rt4.Inv;
import rt4.SoftwareSprite;
import rt4.Sprite;

final class CookingIcons {
	private static final Map<Integer, Sprite> CACHE = new HashMap<>();
	/** 9Lite: step 864. The renderer epoch the cached sprites were built for. */
	private static int epoch = -1;

	private CookingIcons() {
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
					// No texture: the box keeps its countdown text.
					sprite = null;
				}
			}
			CACHE.put(itemId, sprite);
			return sprite;
		}
	}
}
