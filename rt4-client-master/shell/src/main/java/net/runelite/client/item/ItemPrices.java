/*
 * 9Lite item prices (not RuneLite code).
 */
package net.runelite.client.item;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import rt4.ObjType;
import rt4.ObjTypeList;

/**
 * The one place an item's worth comes from: its noted form, its high-alchemy
 * value, and the market price table shipped inside the jar.
 *
 * <p>The table is optional. {@code tools/gen_prices.py} bakes one in from the
 * local 2009scape Grand Exchange database; with no table every market lookup
 * answers 0 and callers price items by high alchemy, which is 60% of the shop
 * value in this era. Nothing is ever fetched at runtime.</p>
 */
public final class ItemPrices {
	private static final String RESOURCE = "/net/runelite/client/item/prices.json";
	private static final double HIGH_ALCHEMY_RATIO = 0.6D;

	private ItemPrices() {
	}

	/**
	 * The item a stack of this id is really worth: a noted item counts as the item
	 * it notes, so no caller has to repeat the certificate lookup.
	 */
	public static int canonicalItemId(int itemId) {
		final ObjType type = itemType(itemId);
		if (type == null || type.certtemplate == -1 || type.certlink < 0) {
			return itemId;
		}
		return type.certlink;
	}

	/** The market price of an item, or 0 when no table is shipped or the item is unknown. */
	public static int price(int itemId) {
		final Integer price = market().get(canonicalItemId(itemId));
		return price == null ? 0 : price;
	}

	/**
	 * What an item is worth when it is recorded as loot: the market price when
	 * the table knows the item, otherwise the high-alchemy value. That is the
	 * order RuneLite's own loot tracker uses - the Grand Exchange price, with
	 * the item's alchemy value only when there is no market for it.
	 */
	public static int value(int itemId) {
		final int price = price(itemId);
		return price > 0 ? price : highAlchemy(itemId);
	}

	/**
	 * The high-alchemy value: 60% of the shop value, rounded half up. That is the
	 * rule 2009scape applies ({@code ItemDefinition.getAlchemyValue(true)}); this
	 * era's cache has no separate alchemy field.
	 */
	public static int highAlchemy(int itemId) {
		final ObjType type = itemType(canonicalItemId(itemId));
		return type == null ? 0 : Math.max(0, (int) Math.rint(type.cost * HIGH_ALCHEMY_RATIO));
	}

	/**
	 * An item's definition, read from the client's own cache table first - the
	 * table {@code ObjTypeList.get} fills - so this works the moment an item
	 * exists and never disagrees with the client's own view.
	 */
	private static ObjType itemType(int itemId) {
		if (itemId < 0) {
			return null;
		}
		final ObjType cached = (ObjType) ObjTypeList.types.get(itemId);
		if (cached != null) {
			return cached;
		}
		// Nothing cached and no archive yet (startup), so there is no definition.
		return ObjTypeList.archive == null ? null : ObjTypeList.get(itemId);
	}

	private static Map<Integer, Integer> market() {
		return Table.MARKET;
	}

	/** Loaded once, on first use, by whichever thread asks first. */
	private static final class Table {
		static final Map<Integer, Integer> MARKET = load();
	}

	private static Map<Integer, Integer> load() {
		try (InputStream in = ItemPrices.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				// No table baked in: items are priced by alchemy alone.
				return Collections.emptyMap();
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				final PricesFile file = new Gson().fromJson(reader, PricesFile.class);
				if (file == null || file.prices == null) {
					return Collections.emptyMap();
				}
				final Map<Integer, Integer> market = new HashMap<>(file.prices.size() * 2);
				for (Map.Entry<String, Integer> entry : file.prices.entrySet()) {
					final Integer value = entry.getValue();
					if (value == null || value < 0) {
						// A null or negative price means "unknown", not "free".
						continue;
					}
					try {
						market.put(Integer.parseInt(entry.getKey()), value);
					} catch (NumberFormatException ignored) {
						// A damaged id is skipped; the rest of the table still loads.
					}
				}
				return Collections.unmodifiableMap(market);
			}
		} catch (IOException | RuntimeException ex) {
			// A damaged file must not take the client down: price by alchemy.
			System.err.println("9lite: bundled item prices ignored: " + ex);
			return Collections.emptyMap();
		}
	}

	/** The shipped file's shape; the generator's extra notes are ignored. */
	private static final class PricesFile {
		Map<String, Integer> prices;
	}
}
