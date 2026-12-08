/*
 * 9Lite shop panel (not RuneLite code).
 *
 * RuneLite has no core plugin that lists a shop's stock - its "Shop Prices" is a
 * hub plugin that annotates the shop interface - so this panel is 9Lite's own
 * shape, the same one the Drops panel uses: a search field, then either the shop
 * names that match, or - once one shop is chosen - that shop's stock.
 *
 * Each stock row is the item's name, how many the shop starts with, and what the
 * item is worth, in coins. Values come from `ItemPrices` (the server's Grand
 * Exchange snapshot when one is bundled, otherwise the item's own value), and
 * names come out of the client cache, so the panel can only fill in names once
 * the cache has loaded - before that it says how many items there are instead of
 * inventing names.
 *
 * 9Lite: the list has two searches. The first names a shop; the second filters
 * the stock of the shop that is showing by item name, so a long shelf can be
 * narrowed without scrolling it ("Shop Stock" then "sword"). Its text is kept on
 * the plugin, so a rebuilt panel does not lose it.
 */
package net.runelite.client.plugins.shop;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import rt4.ObjType;
import rt4.ObjTypeList;

public final class ShopPanel extends PluginPanel {
	/** How many shop names are listed as you type before asking for more letters. */
	private static final int MAX_NAME_ROWS = 12;
	/** How many stock rows of one shop are shown. */
	private static final int MAX_STOCK_ROWS = 60;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color CURRENCY_COLOR = new Color(0xFFC000);

	private final ShopPlugin plugin;
	private final ConfigManager configManager;
	private final JTextField search = new JTextField();
	private final JTextField itemSearch = new JTextField();
	private final JLabel itemLabel = new JLabel("Item name");
	private final JPanel list = new JPanel();
	private final JLabel hint = new JLabel();

	public ShopPanel(ShopPlugin plugin, ConfigManager configManager) {
		this.plugin = plugin;
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		styleField(search);
		net.runelite.client.ui.SearchFields.installClearKey(search);
		search.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent event) {
				refresh();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {
				refresh();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {
				refresh();
			}
		});

		// 9Lite: the second search narrows the stock of the shop that is showing
		// to the items whose name contains what is typed. It is filled from the
		// plugin before the listener is attached, so restoring the text does not
		// write it straight back.
		itemLabel.setForeground(MUTED_COLOR);
		itemLabel.setFont(FontManager.getRunescapeSmallFont());
		itemLabel.setBorder(new EmptyBorder(4, 6, 0, 6));
		styleField(itemSearch);
		itemSearch.setText(plugin.getItemFilter());
		net.runelite.client.ui.SearchFields.installClearKey(itemSearch);
		itemSearch.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent event) {
				onItemFilterChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {
				onItemFilterChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {
				onItemFilterChanged();
			}
		});

		hint.setForeground(MUTED_COLOR);
		hint.setFont(FontManager.getRunescapeSmallFont());
		hint.setBorder(new EmptyBorder(4, 6, 4, 6));

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		final JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
		top.setBackground(ColorScheme.DARK_GRAY_COLOR);
		search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		itemSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		top.add(search);
		top.add(itemLabel);
		top.add(itemSearch);
		top.add(hint);

		add(top, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);

		refresh();
	}

	/** Both search boxes look the same. */
	private static void styleField(JTextField field) {
		field.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		field.setForeground(TEXT_COLOR);
		field.setCaretColor(TEXT_COLOR);
		field.setBorder(new EmptyBorder(4, 6, 4, 6));
		field.setFont(FontManager.getRunescapeSmallFont());
	}

	private void onItemFilterChanged() {
		plugin.setItemFilter(itemSearch.getText());
		refresh();
	}

	/** The typed item name, trimmed and lower case, or "" for no filtering. */
	private String itemFilter() {
		return itemSearch.getText().trim().toLowerCase();
	}

	/** Re-reads the search box and rebuilds the list. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		final String query = search.getText();
		final boolean showPrices = configManager.getConfig(ShopConfig.class).showPrices();
		list.removeAll();
		if (query.trim().isEmpty()) {
			hint.setText("Type a shop's name.");
			list.revalidate();
			list.repaint();
			return;
		}
		final List<ShopData.Shop> matches = ShopData.search(query);
		if (matches.isEmpty()) {
			hint.setText("No shop with that name.");
			list.revalidate();
			list.repaint();
			return;
		}
		// An exact title wins, so "Edgeville General Store" shows its stock rather
		// than the list of every shop with "edgeville" in its name.
		ShopData.Shop chosen = null;
		for (ShopData.Shop shop : matches) {
			if (shop.title.equalsIgnoreCase(query.trim())) {
				chosen = shop;
				break;
			}
		}
		if (chosen == null && matches.size() == 1) {
			chosen = matches.get(0);
		}
		if (chosen == null) {
			hint.setText(matches.size() + " shops match.");
			for (int i = 0; i < Math.min(matches.size(), MAX_NAME_ROWS); i++) {
				final ShopData.Shop shop = matches.get(i);
				final int count = shop.stock.size();
				list.add(row(shop.title, count + (count == 1 ? " item" : " items"), TEXT_COLOR));
			}
			if (matches.size() > MAX_NAME_ROWS) {
				list.add(row("...", "keep typing", MUTED_COLOR));
			}
			list.revalidate();
			list.repaint();
			return;
		}

		render(chosen, showPrices);
	}

	/** Puts one shop's stock in the list. */
	private void render(ShopData.Shop shop, boolean showPrices) {
		list.removeAll();
		final String filter = itemFilter();
		final String typed = itemSearch.getText().trim();

		// 9Lite: count the matches before drawing, so the cap and the "and N
		// more" line are about the filtered shelf rather than the whole one.
		int matches = 0;
		for (ShopData.Stock stock : shop.stock) {
			if (matchesName(stock.itemId, filter)) {
				matches++;
			}
		}
		if (filter.isEmpty()) {
			hint.setText(shop.title + (shop.generalStore ? " - general store" : ""));
		} else if (matches == 0) {
			hint.setText(shop.title + " - no item name matches \"" + typed + "\"");
			list.revalidate();
			list.repaint();
			return;
		} else {
			hint.setText(shop.title + " - " + matches + (matches == 1 ? " item" : " items")
				+ " matching \"" + typed + "\"");
		}
		int shown = 0;
		for (ShopData.Stock stock : shop.stock) {
			if (!matchesName(stock.itemId, filter)) {
				continue;
			}
			if (shown++ >= MAX_STOCK_ROWS) {
				list.add(row("...", "and " + (matches - MAX_STOCK_ROWS) + " more", MUTED_COLOR));
				break;
			}
			// Prices come out of the cache (through the item's own definition), so
			// they are only shown once the cache is in - before that the row is
			// just the count.
			String detail = stock.amount + " in stock";
			if (showPrices && cacheReady()) {
				detail += " - " + format(ItemPrices.price(stock.itemId));
			}
			list.add(row(itemName(stock.itemId), detail, TEXT_COLOR));
		}
		if (shop.currency != 995) {
			// Most shops take coins; the ones that do not (tokkul, trading sticks,
			// ecto-tokens) should say what they take rather than imply coins.
			list.add(row("Currency", itemName(shop.currency), CURRENCY_COLOR));
		}
		list.revalidate();
		list.repaint();
	}

	private static JPanel row(String left, String right, Color colour) {
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel name = new JLabel(left);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(colour);

		final JLabel detail = new JLabel(right);
		detail.setFont(FontManager.getRunescapeSmallFont());
		detail.setForeground(MUTED_COLOR);

		box.add(name);
		box.add(detail);

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	/**
	 * Whether the client cache has loaded. `ObjTypeList.get` dereferences the
	 * archive, so asking it too early throws; the panel is opened from the login
	 * screen often enough that this has to be checked rather than caught.
	 */
	private static boolean cacheReady() {
		return ObjTypeList.archive != null;
	}

	/**
	 * Whether an item's name contains {@code needle}, which is already trimmed and
	 * lower case. An empty needle matches everything. Before the cache is in the
	 * name is the "item 123" placeholder, which is what gets matched then.
	 */
	private static boolean matchesName(int itemId, String needle) {
		return needle.isEmpty() || itemName(itemId).toLowerCase().contains(needle);
	}

	/** The item's own name, or a plain placeholder until the cache is in. */
	private static String itemName(int itemId) {
		if (!cacheReady()) {
			return "item " + itemId;
		}
		final ObjType type = ObjTypeList.get(itemId);
		return type == null || type.name == null ? "item " + itemId : type.name.toString();
	}

	/** RuneLite's coin convention: 1,234 / 12.3k / 4.56m. */
	private static String format(int coins) {
		if (coins >= 10_000_000) {
			return String.format("%.2fm", coins / 1_000_000.0);
		}
		if (coins >= 100_000) {
			return String.format("%.1fk", coins / 1_000.0);
		}
		return String.format("%,d", coins);
	}
}
