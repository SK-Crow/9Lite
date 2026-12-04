/*
 * 9Lite menu entry swapper (not RuneLite code).
 *
 * RuneLite's MenuEntrySwapperPlugin is the behavioural reference: it changes
 * which entry a left click runs, so a bank booth banks instead of opening the
 * menu and a ground item is picked up instead of walked to. Its defaults are
 * the three swaps most people set first, "Bank", "Trade" and "Use-quickly".
 *
 * RT4 has no menu entry list to edit - it has parallel arrays that it rebuilds
 * and sorts every cycle, with the last row being the left-click action. The
 * bridge posts PostMenuSort after the client has sorted and before it draws, so
 * that hook swaps the wanted row with the top row: every array travels
 * together, so the entry keeps its action, target and arguments, and a left
 * click runs it because the client reads the last row.
 *
 * Only the top row is touched, and only when it is not already the wanted
 * option, so the menu is not rearranged further than the swap needs.
 */
package net.runelite.client.plugins.menuentryswapper;

import java.util.List;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import rt4.JagString;
import rt4.MiniMenu;

@PluginDescriptor(
	name = "Menu Entry Swapper",
	description = "Change the left-click option of a menu entry",
	tags = {"menu", "swap", "bank", "trade"},
	configName = "menuentryswapper"
)
public final class MenuEntrySwapperPlugin extends Plugin {
	private final ConfigManager configManager;

	public MenuEntrySwapperPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
	}

	@Override
	public void shutDown() {
	}

	@Subscribe
	private void onPostMenuSort(PostMenuSort event) {
		final MenuEntrySwapperConfig config = configManager.getConfig(MenuEntrySwapperConfig.class);
		final List<String> wanted = NameList.parse(config.leftClickOptions());
		if (wanted.isEmpty()) {
			return;
		}
		final int top = MiniMenu.size - 1;
		if (top < 1) {
			return;
		}
		if (matches(MiniMenu.ops[top], wanted)) {
			return;
		}
		for (int i = top - 1; i >= 0; i--) {
			if (matches(MiniMenu.ops[i], wanted)) {
				swap(i, top);
				return;
			}
		}
	}

	/** Whether an entry's option text is one of the wanted options. */
	private static boolean matches(JagString option, List<String> wanted) {
		if (option == null) {
			return false;
		}
		// The client colours some options with <col=...> tags; the text is what
		// the user configured.
		final String text = normalise(option.toString().replaceAll("<[^>]*>", ""));
		if (text.isEmpty() || text.equals("walk here") || text.equals("cancel")) {
			return false;
		}
		for (String want : wanted) {
			if (normalise(want).equals(text)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The form both sides are compared in: lower case, and a hyphen read as a
	 * space. The option text is cache data, so "Use-quickly" and "Use quickly"
	 * are the same swap; "Use" on its own stays a different one, which is why
	 * this does not strip the hyphen instead of replacing it.
	 */
	private static String normalise(String text) {
		return text.toLowerCase(java.util.Locale.ROOT).replace('-', ' ').replaceAll("\\s+", " ").trim();
	}

	/** Moves an entry to the top row by swapping every array RT4 keeps for it. */
	private static void swap(int from, int to) {
		final JagString option = MiniMenu.ops[from];
		MiniMenu.ops[from] = MiniMenu.ops[to];
		MiniMenu.ops[to] = option;

		final JagString base = MiniMenu.opBases[from];
		MiniMenu.opBases[from] = MiniMenu.opBases[to];
		MiniMenu.opBases[to] = base;

		final short action = MiniMenu.actions[from];
		MiniMenu.actions[from] = MiniMenu.actions[to];
		MiniMenu.actions[to] = action;

		final int cursor = MiniMenu.cursors[from];
		MiniMenu.cursors[from] = MiniMenu.cursors[to];
		MiniMenu.cursors[to] = cursor;

		final long key = MiniMenu.keys[from];
		MiniMenu.keys[from] = MiniMenu.keys[to];
		MiniMenu.keys[to] = key;

		final int arg1 = MiniMenu.intArgs1[from];
		MiniMenu.intArgs1[from] = MiniMenu.intArgs1[to];
		MiniMenu.intArgs1[to] = arg1;

		final int arg2 = MiniMenu.intArgs2[from];
		MiniMenu.intArgs2[from] = MiniMenu.intArgs2[to];
		MiniMenu.intArgs2[to] = arg2;
	}
}
