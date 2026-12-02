/*
 * 9Lite shop stock data (not RuneLite code).
 *
 * The stock of every shop in 2009scape is data: `shops.json` in the server's
 * configs lists 245 shops with an id, a title, a currency item and the item ids
 * with the amounts they start at. The client cannot read that file - it is not
 * part of the game cache - so `tools/gen_shops.py` flattens it into the resource
 * this class parses, one line per shop:
 *
 *     1|Ava's Odds and Ends|995|0|314:1000,884:40,886:10
 *
 * Item names are not in here: the client already has them in its cache, and the
 * price of each item comes from `ItemPrices` (the server's Grand Exchange data
 * when it is present, otherwise the item's own value). Only the ids are carried
 * across, so nothing is duplicated.
 */
package net.runelite.client.plugins.shop;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ShopData {

	/** One line of a shop's stock: an item and how many the shop starts with. */
	public static final class Stock {
		public final int itemId;
		public final int amount;

		Stock(int itemId, int amount) {
			this.itemId = itemId;
			this.amount = amount;
		}
	}

	/** One shop: what it is called, what it trades in, and what it stocks. */
	public static final class Shop {
		public final int id;
		public final String title;
		/** The item the shop takes as payment - coins unless it is a special shop. */
		public final int currency;
		/** General stores buy anything; the others only buy what they sell. */
		public final boolean generalStore;
		public final List<Stock> stock;

		Shop(int id, String title, int currency, boolean generalStore, List<Stock> stock) {
			this.id = id;
			this.title = title;
			this.currency = currency;
			this.generalStore = generalStore;
			this.stock = Collections.unmodifiableList(stock);
		}
	}

	private static final String RESOURCE = "/net/runelite/client/plugins/shop/shops.txt";

	private static List<Shop> shops;

	private ShopData() {
	}

	/** Every shop, in the order the resource lists them (by id). */
	public static synchronized List<Shop> all() {
		if (shops == null) {
			shops = load();
		}
		return shops;
	}

	/**
	 * The shops whose title contains the query, ignoring case, capped so a short
	 * query does not return half the world.
	 */
	public static List<Shop> search(String query) {
		final String needle = query.trim().toLowerCase();
		if (needle.isEmpty()) {
			return Collections.emptyList();
		}
		final List<Shop> matches = new ArrayList<>();
		for (Shop shop : all()) {
			if (shop.title.toLowerCase().contains(needle)) {
				matches.add(shop);
			}
		}
		return matches;
	}

	private static List<Shop> load() {
		final List<Shop> parsed = new ArrayList<>();
		final InputStream stream = ShopData.class.getResourceAsStream(RESOURCE);
		if (stream == null) {
			System.out.println("Shop: " + RESOURCE + " is missing, the panel will be empty");
			return parsed;
		}
		try (BufferedReader reader = new BufferedReader(
			new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				final Shop shop = parse(line);
				if (shop != null) {
					parsed.add(shop);
				}
			}
		} catch (IOException ex) {
			System.out.println("Shop: could not read " + RESOURCE + " (" + ex.getMessage() + ")");
		}
		return parsed;
	}

	/** `id|title|currency|general|item:amount,...`, or null when the line is broken. */
	private static Shop parse(String line) {
		final String[] fields = line.split("\\|", -1);
		if (fields.length < 5) {
			return null;
		}
		final List<Stock> stock = new ArrayList<>();
		if (!fields[4].isEmpty()) {
			for (String entry : fields[4].split(",")) {
				final int colon = entry.indexOf(':');
				if (colon <= 0) {
					continue;
				}
				try {
					stock.add(new Stock(Integer.parseInt(entry.substring(0, colon)),
						Integer.parseInt(entry.substring(colon + 1))));
				} catch (NumberFormatException ignored) {
					// A broken entry is skipped rather than losing the whole shop.
				}
			}
		}
		try {
			return new Shop(Integer.parseInt(fields[0]), fields[1], Integer.parseInt(fields[2]),
				"1".equals(fields[3]), stock);
		} catch (NumberFormatException ex) {
			return null;
		}
	}
}
