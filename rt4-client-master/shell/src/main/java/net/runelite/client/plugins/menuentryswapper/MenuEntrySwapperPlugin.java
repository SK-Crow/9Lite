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
 *
 * For NPCs the plugin also remembers the last Attack or Pickpocket chosen on that
 * target name (step 905). The remembered row is moved to the top of the menu and
 * the click hook names it, so a right-click Pickpocket makes a plain left click
 * pickpocket the man, and a right-click Attack changes the left click back to
 * Attack. Examine does not change the memory, and another NPC keeps its own order.
 *
 * 9Lite also promotes the "all" row of a production menu (steps 350 and 357).
 * The smithing interface stacks four invisible buttons on every item and the
 * client names them "Make 1 Sword", "Make 5 Swords", "Make X Swords" and "Make
 * All Swords"; the top row is "Make 1", so a left click on a sword spent one
 * bar. Every skill spells that row its own way, from the game's own label table
 * (cache script 1111): "Cook All" for cooking, "Roast All", "Bake All", "Cut
 * All", "Heat All", "Fletch"-style "Make All", and the rest listed in the verb
 * set below. Any of them is a wanted option while the panel's **Make All**
 * checkbox is ticked, which is the same interface-option path Deposit-All uses -
 * the row is run from the click path and the menu keeps the game's own order.
 *
 * Smelting (interface 311) is the one production menu with no "all" row at all:
 * only Smelt 1/5/10/X. Step 703 adds a "Smelt All <bar>" row on top of those,
 * built from the bar's Smelt X button, while **Make All** is ticked. Clicking it
 * opens the game's "Enter the amount:" box, and the next tick enters 100.
 *
 * The bank's items offer "Withdraw-1 / 5 / 10 / All / X" the same way, and the
 * left click runs "Withdraw-1"; the **Withdraw All** checkbox (step 351) makes
 * it "Withdraw-All" on the same path, so the menu is untouched.
 *
 * The same plugin also owns the dialogue keys (step 403): **Space** continues a
 * chat dialogue and **1 to 5** choose an option, through {@link rt4.DialogueKeys}.
 * Both are menu clicks a keyboard can make, which is why they belong to this
 * plugin rather than to a new one.
 */package net.runelite.client.plugins.menuentryswapper;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.runelite.api.MenuAction;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import rt4.ChatInput;
import rt4.DialogueKeys;
import rt4.InterfaceKeys;
import rt4.JagString;
import rt4.MiniMenu;

@PluginDescriptor(
	name = "Menu Entry Swapper",
	description = "Change the left-click option of a menu entry",
	tags = {"menu", "swap", "bank", "trade"},
	configName = "menuentryswapper",
	// Kept on: useful and silent until used (DEFAULTS_DECISION.md).
	enabledByDefault = true
)
public final class MenuEntrySwapperPlugin extends Plugin implements KeyListener {
	private final KeyManager keyManager;
	private final ConfigManager configManager;

	public MenuEntrySwapperPlugin(KeyManager keyManager, ConfigManager configManager) {
		this.keyManager = keyManager;
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		// The dialogue keys are menu clicks, so they live here; the listener is
		// registered last among the key plugins, after Movement and Key Remapping,
		// because Space and the number keys belong to no other one of them.
		keyManager.registerKeyListener(this);
	}

	@Override
	public void shutDown() {
		keyManager.unregisterKeyListener(this);
		wantedOptions = java.util.Collections.emptyList();
		rememberedNpcOptions.clear();
		makeAllWanted = false;
		withdrawAllWanted = false;
		lightLogsWanted = false;
		tanAllWanted = false;
		smeltAllPending = false;
	}

	/**
	 * The dialogue keys: Space continues a chat dialogue, 1 to 5 choose an option.
	 *
	 * <p>A key is swallowed only when it actually pressed a dialogue button, so
	 * Space still does whatever else it does when no dialogue is showing, and a
	 * number key is left to the game's own menus and interfaces. The chat line and
	 * the "Enter the amount" box keep their keys: {@link ChatInput#isFocused()}
	 * answers while either of them has the keyboard.</p>
	 */
	@Override
	public void keyPressed(KeyEvent event) {
		// The chatbox is visible the whole time, so ask whether it is taking
		// characters: isFocused() is true even with "Press Enter to Chat..."
		// showing, which kept every key below from running in the world.
		if (ChatInput.isTyping() || ChatInput.isDialogOpen()) {
			return;
		}
		// Ctrl, Alt and Meta are other things: the shell's own shortcuts, the
		// window manager, menus.
		if ((event.getModifiersEx() & (InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK
			| InputEvent.META_DOWN_MASK)) != 0) {
			return;
		}
		final MenuEntrySwapperConfig config = configManager.getConfig(MenuEntrySwapperConfig.class);
		final int code = event.getKeyCode();
		if (code == KeyEvent.VK_SPACE) {
			if (config.spaceContinues() && DialogueKeys.continueDialogue()) {
				event.consume();
				return;
			}
			// A make menu (cook, fletch, smith) has no dialogue button, so after
			// the dialogue case Space does what a left click on the pointer would.
			if (config.spaceClicksMenus() && InterfaceKeys.activateHovered()) {
				event.consume();
			}
			return;
		}
		final int number = optionNumber(code);
		if (number > 0 && config.numberKeys() && DialogueKeys.chooseOption(number)) {
			event.consume();
		}
	}

	/** The option a key chooses, from 1 to 5, or 0 for any other key. */
	private static int optionNumber(int keyCode) {
		if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_5) {
			return keyCode - KeyEvent.VK_1 + 1;
		}
		if (keyCode >= KeyEvent.VK_NUMPAD1 && keyCode <= KeyEvent.VK_NUMPAD5) {
			return keyCode - KeyEvent.VK_NUMPAD1 + 1;
		}
		return 0;
	}

	@Override
	public void keyReleased(KeyEvent event) {
	}

	@Override
	public void keyTyped(KeyEvent event) {
	}

	@Override
	public void focusLost() {
	}

	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugClick");
	private static String lastDebug = "";

	/** The options the last sort wanted, for the client's left-click path. */
	private static volatile List<String> wantedOptions = java.util.Collections.emptyList();

	/** Whether the next "Make All" production row is a wanted option. */
	private static volatile boolean makeAllWanted;

	/** Whether the next "Withdraw All" bank row is a wanted option. */
	private static volatile boolean withdrawAllWanted;

	/** Whether a ground log's "Light" row is a wanted option. */
	private static volatile boolean lightLogsWanted;

	/** Whether a tanning row's "Tan All" option is a wanted option. */
	private static volatile boolean tanAllWanted;

	/** Last Attack or Pickpocket chosen per NPC target name. */
	private static final Map<String, String> rememberedNpcOptions = new ConcurrentHashMap<>();

	/** Smelting interface 311: its bar buttons use action 8 and have no All row. */
	private static final int SMELTING_INTERFACE = 311;

	/** The amount the plugin's Smelt All row enters in the game's amount box. */
	public static final int SMELT_ALL_AMOUNT = 100;

	/** Game ticks to wait for the amount box before giving up. */
	private static final int SMELT_ALL_WAIT_TICKS = 10;

	/** Set by a click on Smelt All; the next tick with the amount box answers it. */
	private boolean smeltAllPending;
	private int smeltAllTicks;

	/**
	 * The menu row a plain left click should run, or -1 for the top row.
	 *
	 * <p>The client will not run an inventory option (action 1003) on a left click
	 * by itself: it turns that click into a right click and opens the menu, which is
	 * why a swapped-in "Deposit-All" opened the menu, and why reordering the rows
	 * under it made the deposit box's entries look like they were rotating. This
	 * answers the client's own hook instead ({@code LiteHooks.leftClickMenuEntry}):
	 * the click runs the wanted row where it already is, and the menu, in the game's
	 * own order, is what a right click shows.</p>
	 */
	public static int leftClickMenuEntry() {
		final List<String> wanted = wantedOptions;
		final int remembered = rememberedNpcRow();
		if (remembered >= 0) {
			return remembered;
		}
		if (lightLogsWanted) {
			// A ground log's "Light" row is a scene entry (action 21/34/18/20/24), and the
			// client will not run one of those on a left click while the menu has more than
			// two rows - in one-button mouse mode, which the test account uses, it opens the
			// menu instead ("Click: left menu row=-1 size=5 mouseButtons=1", step 389).
			// Naming the row here makes the click run it, so the log is lit by one click.
			for (int i = MiniMenu.size - 1; i >= 0; i--) {
				if (isGroundLogLightRow(i)) {
					return i;
				}
			}
		}
		if (wanted.isEmpty() && !tanAllWanted) {
			return -1;
		}
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (clickableRow(i) && matches(MiniMenu.ops[i], wanted)) {
				return i;
			}
		}
		// A world row the sort put on top for a wanted option (Bank, Trade with,
		// Teleport on a runecrafting NPC) is run by the click directly too. Without
		// this, a one-button mouse opened the menu on the swapped NPC instead of
		// teleporting, because the hook only claimed interface rows.
		if (MiniMenu.size > 0) {
			final int top = MiniMenu.size - 1;
			if (!MiniMenu.isInterfaceOption(top) && matches(MiniMenu.ops[top], wanted)) {
				return top;
			}
		}
		return -1;
	}

	/**
	 * The row a Shift left click should run, or -1 for the normal shift-click
	 * rule. While the Withdraw All swap is on and Shift is held, a bank item's
	 * menu runs "Withdraw-1" instead of "Withdraw-All". A menu without a
	 * Withdraw-All row is left alone, so Shift-drop on inventory items still works.
	 */
	public static int shiftClickMenuEntry() {
		if (!withdrawAllWanted || !rt4.Keyboard.pressedKeys[rt4.Keyboard.KEY_SHIFT]) {
			return -1;
		}
		boolean withdrawAll = false;
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (clickableRow(i) && MiniMenu.ops[i] != null
				&& isWithdrawAll(normalise(plain(MiniMenu.ops[i])))) {
				withdrawAll = true;
				break;
			}
		}
		if (!withdrawAll) {
			return -1;
		}
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (clickableRow(i) && MiniMenu.ops[i] != null
				&& isWithdrawOne(normalise(plain(MiniMenu.ops[i])))) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * Whether a row's click can be pointed at the wanted option.
	 *
	 * <p>Two kinds qualify. An interface option ({@link MiniMenu#isInterfaceOption}:
	 * 1003 and the item actions) is what a deposit box or a shop puts on an item.
	 * An interface button (action 41) is what the quantity menus are built from -
	 * "Make All Swords", "Cook All", "Cook 5" - and its click is sent as protocol
	 * 132 by the client's own click path. Both are run by {@code leftClickIndex}
	 * when this hook claims them; leaving action 41 out is why a promoted
	 * "Cook All" row was sorted to the top but a left click still only opened the
	 * menu (the client opens it for any menu of more than two rows in one-button
	 * mode unless this hook picks a row). Smelting's bar buttons use action 8
	 * (protocol 10), including the Smelt All row built from Smelt X.</p>
	 */
	private static boolean clickableRow(int index) {
		if (MiniMenu.isInterfaceOption(index)) {
			return true;
		}
		final int action = MiniMenu.actions[index] >= 2000
			? MiniMenu.actions[index] - 2000 : MiniMenu.actions[index];
		return action == MiniMenu.UNKNOWN_41 || action == MiniMenu.UNKNOWN_8;
	}

	@Subscribe
	private void onPostMenuSort(PostMenuSort event) {
		final MenuEntrySwapperConfig config = configManager.getConfig(MenuEntrySwapperConfig.class);
		final List<String> wanted = NameList.parse(config.leftClickOptions());
		// The panel's own checkbox, on by default. Matching normalises the hyphen,
		// so this covers "Deposit-All" and "Deposit All" alike.
		if (config.depositAll()) {
			wanted.add("deposit-all");
		}
		// The bank spells it "Withdraw-All <item>", so the item name is part of the
		// option text and the prefix rule below does the matching. "Withdraw-All but
		// one <item>" starts the same way and is a different option.
		withdrawAllWanted = config.withdrawAll();
		makeAllWanted = config.makeAll();
		lightLogsWanted = config.lightLogs();
		tanAllWanted = config.tanAll();
		wantedOptions = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(wanted));
		if (makeAllWanted) {
			addSmeltAllRow();
		}
		final int top = MiniMenu.size - 1;
		if (top >= 1) {
			final int remembered = rememberedNpcRow();
			if (remembered >= 0) {
				if (remembered != top) {
					swap(remembered, top);
				}
				return;
			}
		}
		if (wanted.isEmpty() && !makeAllWanted && !withdrawAllWanted && !lightLogsWanted
			&& !tanAllWanted) {
			return;
		}
		if (top < 1) {
			return;
		}
		if (rowWanted(top, wanted)) {
			return;
		}
		// Step 924: a runecrafting teleport NPC (Aubury, the essence-mine wizards)
		// offers Teleport beside Trade and Talk-to. The scan below takes the first
		// wanted row from the top, so a saved list that also names "Trade" (the old
		// default text) promoted the shop's Trade row instead of Teleport. Teleport
		// is the option the owner asked for on these NPCs, so it wins.
		final int teleportRow = wantedNpcTeleportRow(wanted);
		if (teleportRow >= 0) {
			swap(teleportRow, top);
			return;
		}
		for (int i = top - 1; i >= 0; i--) {
			if (!rowWanted(i, wanted)) {
				continue;
			}
			if (DEBUG) {
				final String line = "row " + i + " " + MiniMenu.ops[i] + " action=" + MiniMenu.actions[i]
					+ " skipped=" + MiniMenu.isInterfaceOption(i);
				if (!line.equals(lastDebug)) {
					lastDebug = line;
					System.out.println("Swapper: " + line);
				}
			}
			if (MiniMenu.isInterfaceOption(i)) {
				// An inventory option is left where the game put it: it runs from the
				// click path (leftClickMenuEntry) and the menu keeps its own order, so a
				// right click shows the standard list instead of a row the plugin moved.
				return;
			}
			swap(i, top);
			return;
		}
	}

	/**
	 * The row of a teleport NPC's "Teleport" option when Teleport is a wanted
	 * option, or -1. Only an NPC option row (not an interface row or a production
	 * "Teleport All" row) qualifies, and it must sit below the top row.
	 */
	private static int wantedNpcTeleportRow(List<String> wanted) {
		boolean wantedTeleport = false;
		for (String want : wanted) {
			if (normalise(want).equals("teleport")) {
				wantedTeleport = true;
				break;
			}
		}
		if (!wantedTeleport) {
			return -1;
		}
		for (int i = MiniMenu.size - 2; i >= 0; i--) {
			if (!isNpcOptionRow(i) || MiniMenu.ops[i] == null) {
				continue;
			}
			if (normalise(plain(MiniMenu.ops[i])).equals("teleport")) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * Whether a row is one this plugin should bring to the top: a configured option,
	 * a production "all" row, a bank "withdraw all" row, or a ground log's "Light".
	 */
	private static boolean rowWanted(int index, List<String> wanted) {
		return matches(MiniMenu.ops[index], wanted) || lightLogsWanted && isGroundLogLightRow(index);
	}

	/**
	 * Whether a row is the "Light" option of a log lying on the ground.
	 *
	 * <p>Ground item rows are built from the cache's own option list, with the
	 * item's name as the row's base ({@code MiniMenu.opBases}: {@code <col=...>Oak
	 * logs}) and the option itself the verb ("Light", "Take"). Logs are the items
	 * whose name is "Logs" or ends in " logs", which covers every type the game
	 * has - the server's firemaking listener answers the same ground item
	 * "light" option for all of them.</p>
	 */
	private static boolean isGroundLogLightRow(int index) {
		final JagString base = MiniMenu.opBases == null ? null : MiniMenu.opBases[index];
		final JagString option = MiniMenu.ops == null ? null : MiniMenu.ops[index];
		if (base == null || option == null) {
			return false;
		}
		final String verb = normalise(plain(option));
		if (!verb.equals("light") && !verb.startsWith("light ")) {
			return false;
		}
		final String name = normalise(plain(base));
		return name.equals("logs") || name.endsWith(" logs");
	}

	/** A menu string with the client's colour tags removed. */
	private static String plain(JagString text) {
		return text.toString().replaceAll("<[^>]*>", "");
	}

	/** A menu string with the client's colour tags removed. */
	private static String plain(String text) {
		return text == null ? "" : text.replaceAll("<[^>]*>", "");
	}

	/**
	 * Records the last Attack or Pickpocket chosen on an NPC. The option is
	 * remembered per target name, so pickpocketing one man makes Pickpocket the
	 * left click of every man, and choosing Attack from the right-click menu
	 * changes it back to Attack.
	 */
	private static void rememberNpcAction(MenuOptionClicked event) {
		final MenuAction action = event.getMenuAction();
		if (action == null || !isNpcOptionAction(action)) {
			return;
		}
		final String option = normalise(plain(event.getMenuOption()));
		if (!isRememberedNpcOption(option)) {
			return;
		}
		final String target = normalise(plain(event.getMenuTarget()));
		if (!target.isEmpty()) {
			rememberedNpcOptions.put(target, option);
		}
	}

	/** Whether a menu action is one of an NPC's five options. */
	private static boolean isNpcOptionAction(MenuAction action) {
		return action == MenuAction.NPC_FIRST_OPTION || action == MenuAction.NPC_SECOND_OPTION
			|| action == MenuAction.NPC_THIRD_OPTION || action == MenuAction.NPC_FOURTH_OPTION
			|| action == MenuAction.NPC_FIFTH_OPTION;
	}

	/** The NPC options this plugin remembers: thieving and combat. */
	private static boolean isRememberedNpcOption(String normalisedText) {
		return normalisedText.equals("attack") || normalisedText.equals("pickpocket");
	}

	/** Whether a menu row is an NPC option (Examine is left out). */
	private static boolean isNpcOptionRow(int index) {
		if (index < 0 || index >= MiniMenu.size) {
			return false;
		}
		int action = MiniMenu.actions[index];
		if (action >= 2000) {
			action -= 2000;
		}
		return action == MiniMenu.NPC_ACTION_1 || action == MiniMenu.NPC_ACTION_2
			|| action == MiniMenu.NPC_ACTION_3 || action == MiniMenu.NPC_ACTION_4
			|| action == MiniMenu.NPC_ACTION_5;
	}

	/**
	 * The row for the remembered option of the topmost NPC in the menu, or -1.
	 * The topmost NPC is the one under the pointer; only its remembered row is
	 * moved so another NPC's row is never promoted from the same menu.
	 */
	private static int rememberedNpcRow() {
		if (MiniMenu.size <= 0) {
			return -1;
		}
		String target = "";
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (isNpcOptionRow(i) && MiniMenu.opBases[i] != null) {
				target = normalise(plain(MiniMenu.opBases[i]));
				if (!target.isEmpty()) {
					break;
				}
			}
		}
		if (target.isEmpty()) {
			return -1;
		}
		final String want = rememberedNpcOptions.get(target);
		if (want == null) {
			return -1;
		}
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (!isNpcOptionRow(i) || MiniMenu.ops[i] == null || MiniMenu.opBases[i] == null) {
				continue;
			}
			if (target.equals(normalise(plain(MiniMenu.opBases[i])))
				&& want.equals(normalise(plain(MiniMenu.ops[i])))) {
				return i;
			}
		}
		return -1;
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
		if (makeAllWanted && isProductionAll(text)) {
			return true;
		}
		if (withdrawAllWanted && isWithdrawAll(text)) {
			return true;
		}
		if (tanAllWanted && isTanAll(text)) {
			return true;
		}
		for (String want : wanted) {
			if (normalise(want).equals(text)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The verbs the game's production menus use for their "all" row, from the label
	 * table in cache script 1111: case 0/9 builds "Make All", 2 "Cook All", 3 "Roast
	 * All", 4 "Offer All", 5 "Sell All", 6 "Bake All", 7 "Cut All", 10 "Teleport
	 * All", 11 "Select All", 13 "Take All", 14 "Return All", 15 "Heat All" and 16
	 * "Add All". "Smelt" is included for the plugin's own Smelt All row (smelting
	 * interface 311 has no All button). Case 8, "Deposit All", is deliberately absent:
	 * that is a bank row with its own **Deposit-All** checkbox, and claiming it here
	 * made that checkbox do nothing (measured by the self check below, which went red
	 * on it).
	 */
	private static final java.util.Set<String> PRODUCTION_ALL_VERBS = java.util.Set.of(
		"make", "cook", "roast", "offer", "sell", "bake", "cut",
		"teleport", "select", "take", "return", "heat", "add", "smelt");

	/**
	 * Whether an option is a production menu's "all" row. The row reads "Cook All",
	 * or "Make All Swords" / "Cook All Shrimps" with the item's name appended, so the
	 * verb is what is matched and any tail is ignored. The quantities - "Cook 5",
	 * "Make X Swords" - and the bank's "<verb> All but one" are left alone.
	 *
	 * <p>Step 350 matched only "Make All", so cooking ("Cook All"), smelting,
	 * fletching and the rest of the skills were never promoted.</p>
	 */
	public static boolean isProductionAll(String normalisedText) {
		final int at = normalisedText.indexOf(" all");
		if (at <= 0 || !PRODUCTION_ALL_VERBS.contains(normalisedText.substring(0, at))) {
			return false;
		}
		final String tail = normalisedText.substring(at + 4);
		// "Deposit All but one" and "Withdraw All but one" are different options.
		if (tail.startsWith(" but")) {
			return false;
		}
		return tail.isEmpty() || tail.startsWith(" ");
	}

	/**
	 * Adds "Smelt All <bar>" above the game's Smelt 1/5/10/X rows in smelting
	 * interface 311. The game has no All row here, so this copies the bar's Smelt X
	 * button (same action 8 and component id) and labels it Smelt All. Clicking it
	 * opens the game's "Enter the amount:" box; {@link #onGameTick} enters 100.
	 * Nothing is added when a Smelt All row is already there, or when Make All is
	 * off (this method is not called then).
	 */
	private static void addSmeltAllRow() {
		if (MiniMenu.size <= 0 || MiniMenu.size >= MiniMenu.ops.length) {
			return;
		}
		int xRow = -1;
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (MiniMenu.actions[i] != MiniMenu.UNKNOWN_8) {
				continue;
			}
			final int widget = MiniMenu.intArgs2[i];
			if (widget < 0 || (widget >>> 16) != SMELTING_INTERFACE) {
				continue;
			}
			final String text = normalise(plain(MiniMenu.ops[i]));
			if (text.startsWith("smelt all")) {
				return;
			}
			if (xRow < 0 && text.startsWith("smelt x")) {
				xRow = i;
			}
		}
		if (xRow < 0) {
			return;
		}
		final String raw = MiniMenu.ops[xRow].toString();
		if (raw.length() < 7 || !raw.regionMatches(true, 0, "Smelt X", 0, 7)) {
			return;
		}
		final int at = MiniMenu.size;
		MiniMenu.ops[at] = JagString.concatenate(new JagString[]{
			JagString.parse("Smelt All"), MiniMenu.ops[xRow].substring(7)});
		MiniMenu.opBases[at] = JagString.EMPTY;
		MiniMenu.cursors[at] = MiniMenu.cursors[xRow];
		MiniMenu.actions[at] = MiniMenu.actions[xRow];
		MiniMenu.keys[at] = MiniMenu.keys[xRow];
		MiniMenu.intArgs1[at] = MiniMenu.intArgs1[xRow];
		MiniMenu.intArgs2[at] = MiniMenu.intArgs2[xRow];
		MiniMenu.size = at + 1;
		if (DEBUG) {
			System.out.println("Swapper: added " + MiniMenu.ops[at] + " from " + MiniMenu.ops[xRow]);
		}
	}

	/**
	 * Whether an option is the plugin's Smelt All row: "Smelt All <bar>" on a
	 * button of smelting interface 311.
	 */
	public static boolean isSmeltAllOption(String option, int widget) {
		if (option == null || widget < 0 || (widget >>> 16) != SMELTING_INTERFACE) {
			return false;
		}
		return normalise(option.replaceAll("<[^>]*>", "")).startsWith("smelt all");
	}

	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		rememberNpcAction(event);
		if (!makeAllWanted || !isSmeltAllOption(event.getMenuOption(), event.getParam1())) {
			return;
		}
		smeltAllPending = true;
		smeltAllTicks = 0;
		if (DEBUG) {
			System.out.println("Swapper: smelt all clicked; waiting for amount box");
		}
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		if (!smeltAllPending) {
			return;
		}
		if (!makeAllWanted || ++smeltAllTicks > SMELT_ALL_WAIT_TICKS) {
			smeltAllPending = false;
			return;
		}
		if (!ChatInput.submitAmount(SMELT_ALL_AMOUNT)) {
			return;
		}
		smeltAllPending = false;
		if (DEBUG) {
			System.out.println("Swapper: smelt all entered " + SMELT_ALL_AMOUNT);
		}
	}

	/**
	 * Whether an option is a tanning interface's "Tan All" row. The option may
	 * carry the leather or hide name after it ("Tan All Soft leather"), and
	 * "Tan 1 / 5 / 10 / X" are different rows.
	 */
	public static boolean isTanAll(String normalisedText) {
		return normalisedText.equals("tan all") || normalisedText.startsWith("tan all ");
	}

	/**
	 * Whether an option is a bank item's "all" row. The client builds them as
	 * "Withdraw-All <item>", so the tail differs per item; "Withdraw-All but one"
	 * is a separate option and must not be taken for it.
	 */
	public static boolean isWithdrawAll(String normalisedText) {
		if (normalisedText.equals("withdraw all")) {
			return true;
		}
		return normalisedText.startsWith("withdraw all ")
			&& !normalisedText.startsWith("withdraw all but");
	}

	/**
	 * Whether an option is a bank item's "Withdraw-1" row. It is built as
	 * "Withdraw-1 <item>", so the item name follows the quantity; "Withdraw-10"
	 * and "Withdraw-1" with a longer number do not match.
	 */
	public static boolean isWithdrawOne(String normalisedText) {
		return normalisedText.equals("withdraw 1") || normalisedText.startsWith("withdraw 1 ");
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
