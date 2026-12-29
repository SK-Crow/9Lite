package net.runelite.client.plugins.bankplaceholders;

import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.BankPlaceholders;

/**
 * 9Lite bank placeholders plugin (step 704).
 *
 * <p>2009scape's bank has no placeholders in its server container, so the
 * plugin keeps a client-side placeholder order and remembers it between
 * sessions. A bank item gets a "Placeholder" / "Remove placeholder" entry on
 * its right-click menu. Withdrawn items stay in their slot as a faded icon with
 * no count, and a click on that empty placeholder sends nothing to the server.
 * An empty placeholder can still be dragged and swapped with real items like
 * any other bank item; those swaps are kept on the client and remembered.
 * The whole view lives in {@link BankPlaceholders} in the client.</p>
 */
@PluginDescriptor(
	name = "Bank Placeholders",
	description = "Keep withdrawn bank items as faded placeholders and remember them",
	configName = "bankplaceholders",
	tags = {"bank", "placeholder", "placeholders", "item"},
	enabledByDefault = true
)
public final class BankPlaceholdersPlugin extends Plugin {
	private static final String GROUP = "bankplaceholders";
	private static final String KEY = "placeholders";
	private static final String ORDER_KEY = "order";

	private final ConfigManager configManager;
	private String lastSaved = "";
	private String lastOrderSaved = "";

	public BankPlaceholdersPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		String saved = configManager.getConfiguration(GROUP, KEY);
		if (saved == null) {
			saved = "";
		}
		String savedOrder = configManager.getConfiguration(GROUP, ORDER_KEY);
		if (savedOrder == null) {
			savedOrder = "";
		}
		BankPlaceholders.start(saved, savedOrder);
		lastSaved = BankPlaceholders.saveConfig();
		lastOrderSaved = BankPlaceholders.saveOrderConfig();
	}

	@Override
	public void shutDown() {
		BankPlaceholders.stop();
	}

	private void persist() {
		final String saved = BankPlaceholders.saveConfig();
		if (!saved.equals(lastSaved)) {
			lastSaved = saved;
			if (saved.isEmpty()) {
				configManager.unsetConfiguration(GROUP, KEY);
			} else {
				configManager.setConfiguration(GROUP, KEY, saved);
			}
		}
		final String savedOrder = BankPlaceholders.saveOrderConfig();
		if (!savedOrder.equals(lastOrderSaved)) {
			lastOrderSaved = savedOrder;
			if (savedOrder.isEmpty()) {
				configManager.unsetConfiguration(GROUP, ORDER_KEY);
			} else {
				configManager.setConfiguration(GROUP, ORDER_KEY, savedOrder);
			}
		}
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		BankPlaceholders.update();
		persist();
	}

	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null) {
			return;
		}
		if (entry.getType() == MenuAction.RUNELITE) {
			final String option = entry.getOption();
			if ("Placeholder".equals(option)) {
				BankPlaceholders.mark(entry.getParam0(), entry.getParam1());
				persist();
			} else if ("Remove placeholder".equals(option)) {
				BankPlaceholders.unmark(entry.getParam0());
				persist();
			}
		}
	}
}
