/*
 * 9Lite item icons (not RuneLite code).
 *
 * RuneLite draws an item's icon with ItemManager.getImage(id, quantity, stackable),
 * which renders the item's model once - with the amount written into the picture -
 * and hands back a BufferedImage. RT4 has the same drawing code under another
 * name: Inv.getObjectSprite is what fills a backpack slot, a 36x32 SoftwareSprite
 * of the item's model in its inventory pose. Given a quantity it also draws the
 * amount in the game's own font and colours at the top left of the icon (yellow
 * under 100K, white "12K", green "12M"), which is the number RuneLite shows on a
 * stack. This class runs that renderer and copies the pixels out, so a Swing
 * panel can show the same picture the game does.
 *
 * <p>Inv.getObjectSprite draws through the client's shared software raster, so
 * it may only be called from the client thread - a GameTick handler is the place.
 * Panels read the finished image with {@link #get(int, int)} and never render.</p>
 */
package net.runelite.client.item;

import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import rt4.Inv;
import rt4.ObjTypeList;
import rt4.SoftwareSprite;

public final class ItemIcons {
	/** Quantity an icon is drawn for when the caller has none. */
	public static final int NO_QUANTITY = 1;

	/**
	 * Finished icons, keyed by item id and the quantity written on the picture.
	 * Read from the Swing thread, filled from the client thread.
	 */
	private static final Map<Long, BufferedImage> ICONS = new ConcurrentHashMap<>();

	private ItemIcons() {
	}

	/** The icon with no amount on it, if it has been drawn, else null. */
	public static BufferedImage get(int itemId) {
		return get(itemId, NO_QUANTITY);
	}

	/** The icon drawn for this quantity, if it has been drawn, else null. Any thread. */
	public static BufferedImage get(int itemId, int quantity) {
		return ICONS.get(key(itemId, quantity));
	}

	/** Draws the icon with no amount on it if it is not cached yet. Client thread only. */
	public static BufferedImage prepare(int itemId) {
		return prepare(itemId, NO_QUANTITY);
	}

	/**
	 * Draws the item's icon for this quantity if it is not cached yet. Client
	 * thread only: the renderer writes through the same raster the game draws its
	 * frame with. Answers the cached image, or null when the cache is not loaded
	 * or the item has no model (item 0, a broken id).
	 *
	 * <p>Above one the client writes the amount onto the picture, the same call
	 * the backpack makes, so the icon carries RuneLite's "item sprite + number"
	 * exactly as the game draws it: no separate label, and the game's own
	 * yellow/white/green by size.</p>
	 */
	public static BufferedImage prepare(int itemId, int quantity) {
		final int amount = Math.max(NO_QUANTITY, quantity);
		final long key = key(itemId, amount);
		final BufferedImage cached = ICONS.get(key);
		if (cached != null) {
			return cached;
		}
		if (itemId < 0 || ObjTypeList.archive == null) {
			return null;
		}
		final BufferedImage image = render(itemId, amount);
		if (image != null) {
			ICONS.put(key, image);
		}
		return image;
	}

	/** Draws every missing icon of an item collection, with no amount on it. Client thread only. */
	public static void prepareAll(Collection<Integer> itemIds) {
		for (Integer itemId : itemIds) {
			if (itemId != null) {
				prepare(itemId);
			}
		}
	}

	private static long key(int itemId, int quantity) {
		return ((long) itemId << 32) | (quantity & 0xFFFFFFFFL);
	}

	/**
	 * The item's inventory sprite as an ARGB image. State 0 and no shadow is what
	 * the backpack draws; the amount is drawn by the client when there is more
	 * than one, as in the backpack. Its count forms are used too (a pile of coins
	 * grows with the stack), because the same call picks them by quantity.
	 */
	private static BufferedImage render(int itemId, int quantity) {
		// The software sprite itself, never the HD wrapper: getObjectSprite hands
		// back a GlSprite in HD, which has no readable picture, so the loot panel
		// drew no icons at all in HD (docs/PROGRESS.md step 424).
		final SoftwareSprite software = Inv.renderSoftwareSprite(0, false, itemId, quantity > 1, 0, quantity, false);
		if (software == null) {
			return null;
		}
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
