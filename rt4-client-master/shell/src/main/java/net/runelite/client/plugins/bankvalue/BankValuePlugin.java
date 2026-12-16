/*
 * 9Lite bank value plugin (not RuneLite code).
 *
 * RuneLite's BankPlugin adds the bank's total value to the bank title:
 * "Bank of RuneScape (GE: 1.23M) (HA: 456K)". Its three value settings are
 * showGE, showHA and showExact. This port does the same on the 2009scape bank
 * interface 762: the title is component 762/24, and the items are container 95.
 *
 * The client's own bank container is read directly, so an empty placeholder
 * from the Bank Placeholders plugin has no stack to count. Noted items count as
 * the item they note, through ItemPrices.canonicalItemId. The market total uses
 * the same bundled table as the other 9Lite panels, and the high-alchemy total
 * uses the cache's own 60% rule; coins are worth 1 coin each for alchemy, as in
 * RuneLite. Unknown market prices count as 0, never as a guess.
 */
package net.runelite.client.plugins.bankvalue;

import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.QuantityFormatter;
import rt4.Component;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.JagString;

@PluginDescriptor(
	name = "Bank Value",
	description = "Show the total value of your bank in the bank title",
	configName = "bank",
	tags = {"bank", "value", "grand", "exchange", "high", "alchemy", "prices"},
	enabledByDefault = true
)
public final class BankValuePlugin extends Plugin {
	/** The 2009scape bank window and the child that draws its title. */
	public static final int BANK_INTERFACE = 762;
	public static final int BANK_TITLE_CHILD = 24;
	public static final int BANK_TITLE_COMPONENT = (BANK_INTERFACE << 16) | BANK_TITLE_CHILD;
	/** Container 95 is the real bank. */
	public static final int BANK_CONTAINER = 95;
	/** Coins: their alchemy value is their face value, 1 coin each. */
	private static final int COINS = 995;

	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugBankValue");

	/** A bank's two totals, in coins. */
	public static final class Value {
		public final long ge;
		public final long ha;

		public Value(long ge, long ha) {
			this.ge = ge;
			this.ha = ha;
		}
	}

	private final ConfigManager configManager;
	/** The title without our suffix, so it is never appended twice. */
	private String baseTitle;
	/** The exact title text we last wrote, or null. */
	private String appliedTitle;

	public BankValuePlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		// A settings change re-runs start-up: put the plain title back first so
		// the next tick builds the new suffix from the original text.
		restoreTitle();
	}

	@Override
	public void shutDown() {
		restoreTitle();
		baseTitle = null;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		update();
	}

	/** Recomputes the bank's totals and updates the title on the game thread. */
	public void update() {
		final BankValueConfig config = configManager.getConfig(BankValueConfig.class);
		final Component title = InterfaceList.getComponent(BANK_TITLE_COMPONENT);
		if (title == null || title.text == null) {
			appliedTitle = null;
			return;
		}
		final String current = title.text.toString();
		if (baseTitle == null
			|| (!current.equals(baseTitle) && !current.equals(appliedTitle))) {
			baseTitle = current;
		}
		final Value value = bankValue();
		final String updated = baseTitle + formatValueText(value.ge, value.ha,
			config.showGE(), config.showHA(), config.showExact());
		if (!updated.equals(current)) {
			title.text = JagString.of(updated);
			if (DEBUG) {
				System.out.println("BankValue: ge=" + value.ge + " ha=" + value.ha
					+ " title=\"" + updated + "\"");
			}
		}
		appliedTitle = updated;
	}

	/** Restores the plain bank title if our suffix is still there. */
	private void restoreTitle() {
		if (baseTitle == null || appliedTitle == null) {
			appliedTitle = null;
			return;
		}
		final Component title = InterfaceList.getComponent(BANK_TITLE_COMPONENT);
		if (title != null && title.text != null && appliedTitle.equals(title.text.toString())) {
			title.text = JagString.of(baseTitle);
		}
		appliedTitle = null;
	}

	/** The totals of the real bank container, or zero when no bank is loaded. */
	public static Value bankValue() {
		final Inv bank = (Inv) Inv.objectContainerCache.get(BANK_CONTAINER);
		if (bank == null || bank.objectIds == null || bank.objectStackSizes == null) {
			return new Value(0L, 0L);
		}
		return calculate(bank.objectIds, bank.objectStackSizes);
	}

	/** Sums the GE and high-alchemy value of each stack; empty slots are skipped. */
	public static Value calculate(int[] ids, int[] counts) {
		if (ids == null || counts == null) {
			return new Value(0L, 0L);
		}
		long ge = 0L;
		long ha = 0L;
		final int length = Math.min(ids.length, counts.length);
		for (int i = 0; i < length; i++) {
			final int id = ids[i];
			final int quantity = counts[i];
			if (id <= 0 || quantity <= 0) {
				continue;
			}
			ge += (long) ItemPrices.price(id) * quantity;
			ha += highAlchemyPrice(id) * quantity;
		}
		return new Value(ge, ha);
	}

	private static long highAlchemyPrice(int itemId) {
		if (itemId == COINS) {
			return 1L;
		}
		return ItemPrices.highAlchemy(itemId);
	}

	/**
	 * RuneLite's createValueText: GE first, HA second, each shown only when its
	 * option is on and its total is not zero. The label is added only when both
	 * totals are shown. Exact mode prints every digit; otherwise it uses the
	 * short K/M/B form.
	 */
	public static String formatValueText(long gePrice, long haPrice,
		boolean showGE, boolean showHA, boolean showExact) {
		final StringBuilder text = new StringBuilder();
		if (showGE && gePrice != 0L) {
			text.append(" (");
			if (showHA) {
				text.append("GE: ");
			}
			text.append(showExact
				? QuantityFormatter.formatNumber(gePrice)
				: QuantityFormatter.quantityToStackSize(gePrice));
			text.append(')');
		}
		if (showHA && haPrice != 0L) {
			text.append(" (");
			if (showGE) {
				text.append("HA: ");
			}
			text.append(showExact
				? QuantityFormatter.formatNumber(haPrice)
				: QuantityFormatter.quantityToStackSize(haPrice));
			text.append(')');
		}
		return text.toString();
	}
}
