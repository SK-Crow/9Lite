/*
 * 9Lite shop plugin (not RuneLite code).
 *
 * RuneLite core has no shop stock panel, so there is nothing to port here: the
 * panel is 9Lite's own, in the same shape as the Drops panel. The plugin is a
 * thin owner of it - on when the navigation entry is, listing the stock the
 * server's own `shops.json` describes.
 *
 * Nothing is read from the running server and nothing is sent anywhere: the
 * stock table is a resource generated from the server's data file at build time
 * (`tools/gen_shops.py`), and item names and values come from the client cache.
 * Live quantities are not shown - a shop's shelf changes as players trade, and
 * the client is not told those numbers outside the shop interface itself.
 */
package net.runelite.client.plugins.shop;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Shop Stock",
	description = "Search a shop's name for what it stocks",
	tags = {"shop", "stock", "store", "prices", "items"},
	configName = "shop"
)
public final class ShopPlugin extends Plugin {
	private final ShopPanel panel;
	/**
	 * 9Lite: the item-name search, kept here rather than in the panel so a panel
	 * that is thrown away and rebuilt comes back with the same filter.
	 */
	private String itemFilter = "";

	public ShopPlugin(ConfigManager configManager) {
		this.panel = new ShopPanel(this, configManager);
	}

	/** The item name the stock list is filtered by; "" when it is not filtered. */
	public String getItemFilter() {
		return itemFilter;
	}

	public void setItemFilter(String filter) {
		this.itemFilter = filter == null ? "" : filter;
	}

	@Override
	public void startUp() {
		panel.refresh();
	}

	@Override
	public void shutDown() {
	}

	/** The sidebar panel this plugin puts the shops in. */
	public ShopPanel getPanel() {
		return panel;
	}
}
