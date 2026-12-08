/*
 * 9Lite item icons (not RuneLite code).
 *
 * RuneLite draws an item's icon with ItemManager.getImage(id), which renders the
 * item's model once and hands back a BufferedImage. RT4 has the same drawing
 * code under another name: Inv.getObjectSprite is what fills a backpack slot,
 * a 36x32 SoftwareSprite of the item's model in its inventory pose. This class
 * runs that renderer and copies the pixels out, so a Swing panel can show the
 * same picture the game does.
 *
 * <p>Inv.getObjectSprite draws through the client's shared software raster, so
 * it may only be called from the client thread - a GameTick handler is the place.
 * Panels read the finished image with {@link #get(int)} and never render.</p>
 */
package net.runelite.client.item;

import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import rt4.Inv;
import rt4.ObjTypeList;
import rt4.SoftwareSprite;
import rt4.Sprite;

public final class ItemIcons {
	/** Finished icons, item id to image. Read from the Swing thread, filled from the client thread. */
	private static final Map<Integer, BufferedImage> ICONS = new ConcurrentHashMap<>();

	private ItemIcons() {
	}

	/** The icon if it has been drawn, else null. Safe from any thread. */
	public static BufferedImage get(int itemId) {
		return ICONS.get(itemId);
	}

	/**
	 * Draws the item's icon if it is not cached yet. Client thread only: the
	 * renderer writes through the same raster the game draws its frame with.
	 * Answers the cached image, or null when the cache is not loaded or the item
	 * has no model (item 0, a broken id).
	 */
	public static BufferedImage prepare(int itemId) {
		final BufferedImage cached = ICONS.get(itemId);
		if (cached != null) {
			return cached;
		}
		if (itemId < 0 || ObjTypeList.archive == null) {
			return null;
		}
		final BufferedImage image = render(itemId);
		if (image != null) {
			ICONS.put(itemId, image);
		}
		return image;
	}

	/** Draws every missing icon of a record's items. Client thread only. */
	public static void prepareAll(Collection<Integer> itemIds) {
		for (Integer itemId : itemIds) {
			if (itemId != null) {
				prepare(itemId);
			}
		}
	}

	/**
	 * The item's inventory sprite as an ARGB image. State 0 and no shadow is what
	 * the backpack draws, so the icon matches the one in the player's inventory;
	 * the stack overlay is left off because the panel prints the quantity itself.
	 */
	private static BufferedImage render(int itemId) {
		final Sprite sprite = Inv.getObjectSprite(0, itemId, false, 1, 0);
		if (!(sprite instanceof SoftwareSprite)) {
			return null;
		}
		final SoftwareSprite software = (SoftwareSprite) sprite;
		final int width = software.innerWidth;
		final int height = software.innerHeight;
		if (width <= 0 || height <= 0 || software.pixels.length < width * height) {
			return null;
		}
		final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		final int[] row = new int[width];
		for (int y = 0; y < height; y++) {
			final int offset = y * width;
			for (int x = 0; x < width; x++) {
				// The client stores a sprite pixel as 0xRRGGBB, with 0 for "see
				// through" (SoftwareSprite.blitOpaque sets the alpha byte when it
				// copies), so the alpha byte is added here.
				final int pixel = software.pixels[offset + x];
				row[x] = pixel == 0 ? 0 : pixel | 0xFF000000;
			}
			image.setRGB(0, y, width, 1, row, 0, width);
		}
		return image;
	}
}
