/*
 * 9Lite fishing spot icons (not RuneLite code).
 *
 * RuneLite's FishingSpotOverlay draws the raw fish's item image over each spot.
 * This client has no item manager, so the image is the client's own inventory
 * sprite: {@code Inv.getObjectSprite} builds the same pixels the backpack draws,
 * in software, and in HD the result is wrapped in a GL texture once and cached.
 */
package net.runelite.client.plugins.fishing;

import java.util.HashMap;
import java.util.Map;
import rt4.GlRenderer;
import rt4.GlSprite;
import rt4.Inv;
import rt4.SoftwareSprite;
import rt4.Sprite;

final class FishingIcons
{
	private static final Map<Integer, Sprite> CACHE = new HashMap<>();
	/** 9Lite: step 864. The renderer epoch the cached sprites were built for. */
	private static int epoch = -1;

	private FishingIcons()
	{
	}

	static Sprite get(int itemId)
	{
		synchronized (CACHE)
		{
			if (epoch != GlRenderer.spriteEpoch)
			{
				CACHE.clear();
				epoch = GlRenderer.spriteEpoch;
			}
			if (CACHE.containsKey(itemId))
			{
				return CACHE.get(itemId);
			}
			Sprite sprite = null;
			try
			{
				sprite = Inv.getObjectSprite(0, itemId, false, 1, 1);
			}
			catch (RuntimeException ex)
			{
				sprite = null;
			}
			if (sprite instanceof SoftwareSprite && GlRenderer.enabled && GlRenderer.gl != null)
			{
				try
				{
					sprite = new GlSprite((SoftwareSprite) sprite);
				}
				catch (RuntimeException ex)
				{
					// No texture: the spot keeps its tile and name.
					sprite = null;
				}
			}
			CACHE.put(itemId, sprite);
			return sprite;
		}
	}
}
