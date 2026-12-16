package rt4;

/**
 * 9Lite: the chatbox input lock behind the Key Remapping plugin's "Press Enter
 * to Chat".
 *
 * <p>RuneLite does this from inside the client script: its client patch adds a
 * {@code setChatboxInput} callback that replaces the input line and a
 * {@code blockChatInput} callback that makes the script ignore the key. RT4 runs
 * the 2009 cache's scripts unchanged, so the same behaviour is applied around
 * them: while the input is locked the client does not hand the queued key events
 * to the chatbox's key hook, and the input line is painted with the prompt
 * instead of the text the player would be typing.</p>
 */
public final class ChatInput {
	public static final String PROMPT = "Press Enter to Chat...";

	/**
	 * The chatbox input line, interface 137 component 51. Observed in game: it is
	 * the component carrying the key hook, with text of the form
	 * {@code <name><img=3>: <col=0000ff>typed*}.
	 */
	public static final int INPUT_COMPONENT = 137 << 16 | 51;

	/**
	 * The layer over the chat line that carries quick chat's click options,
	 * interface 137 component 52: {@code op1=Public Quick Chat op2=Clan Quick Chat},
	 * {@code onop=script1049(event_op)}.
	 */
	public static final int QUICK_CHAT_COMPONENT = 137 << 16 | 52;

	/** The colour the client paints typed chat text in. */
	private static final String TYPED_TEXT_COLOUR = "<col=0000ff>";

	/**
	 * Where the chat script keeps the typed text: {@code %varclientstring_1} in
	 * clientscript 73, read and written by {@code ~script74}. It is the script's
	 * own copy, not the line it paints, so it has to be cleared alongside it.
	 */
	private static final int TYPED_TEXT_VARCSTR = 1;

	/** {@code -D9lite.debugChat=true} prints the chatbox layout once a second. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugChat");
	private static long lastDump;
	/** Last seen varp values, for the chat debug dump. */
	private static final int[] lastVarps = new int[VarpDomain.varp.length];

	private static volatile boolean locked = false;

	/**
	 * 9Lite: whether the Key Remapping plugin is running.
	 *
	 * <p>The lock, the "Press Enter to Chat..." prompt and the relock when the
	 * chatbox reappears are the plugin's feature, not the core client's: RuneLite
	 * has no such prompt with its plugin off. They are therefore gated on this
	 * flag, which only {@code KeyRemappingPlugin} sets, so with the plugin off the
	 * chat behaves exactly as the 2009 scripts do - typing works, no prompt, and no
	 * relock when the chatbox comes back after a dialog or a login.</p>
	 */
	private static volatile boolean enabled = false;
	/** Text of the input line when it was locked, so an unlock can restore it. */
	private static String savedText = "";
	private static volatile String pendingRestore = null;
	/** Whether the chatbox line was showing and listening on the last update. */
	private static boolean wasFocused = false;
	/** An Enter was left to the chat script so it can send the message. */
	private static volatile boolean sendPending = false;

	private ChatInput() {
	}

	public static boolean isLocked() {
		return enabled && locked;
	}

	/**
	 * 9Lite: claims or releases the chatbox for the Key Remapping plugin. Called
	 * from its startUp and shutDown only.
	 *
	 * <p>Turning it off drops the lock and puts the pre-lock line back, so a stale
	 * prompt cannot outlive the plugin.</p>
	 */
	public static void setEnabled(boolean on) {
		if (!on && locked) {
			Component input = input();
			if (input != null) {
				paint(input, TYPED_TEXT_COLOUR + savedText + "*");
			}
			locked = false;
			pendingRestore = null;
		}
		enabled = on;
	}

	/**
	 * True when this component's key hook must not see the key: the locked chatbox
	 * line. The whole component is compared, not its id: {@code Component.id} is
	 * only the child index, and the same index exists in every interface (137:18
	 * is quick chat's key hook, 137:51 the chat line).
	 *
	 * <p>The check runs when the key is delivered, after the key listener has had
	 * its say, so the Enter that starts typing is never blocked: the listener
	 * unlocks first, and the game then gets the key exactly as RuneLite's client
	 * patch lets it through.</p>
	 */
	public static boolean blocks(Component component) {
		return locked && component != null && component == input();
	}

	/**
	 * Enter while the prompt is showing: opens the text line.
	 *
	 * <p>2009scape's chatbox key script (clientscript 73) answers Enter with an
	 * empty line by opening quick chat, in both its branches: the quick-chat
	 * branch calls {@code script1050(0, "")} directly, and the text branch does
	 * the same when the typed string is empty. Quick chat is therefore never
	 * reached by pressing Enter in 9Lite: the key is kept here and the empty text
	 * line is painted instead, which is what RuneLite's OSRS chatbox does.</p>
	 */
	public static void startTyping() {
		savedText = "";
		pendingRestore = null;
		sendPending = false;
		locked = false;
		clearTyped();
		Component input = input();
		if (input != null) {
			paint(input, TYPED_TEXT_COLOUR + "*");
		}
	}

	/**
	 * A left click on the chatbox line focuses the text line, the way RuneLite's
	 * chatbox does, instead of opening quick chat.
	 *
	 * <p>That layer's op 1 is "Public Quick Chat" (clientscript 1049 answers it with
	 * {@code ~script1050(0, "")}), so clicking the line used to open quick chat in
	 * both builds. The right-click entries are untouched: quick chat is still
	 * reachable from its own menu, exactly as RuneLite leaves it.</p>
	 *
	 * @return true when the click was taken, so no quick chat opens
	 */
	public static boolean clickFocusesChat(int componentId, int op) {
		if (componentId != QUICK_CHAT_COMPONENT || op != 1 || !GlobalConfig.TEXT_CHAT) {
			return false;
		}
		Component line = input();
		if (line == null || !isVisible(line) || isDialogOpen()) {
			// The line is not the input on screen (another chatbox input mode or a
			// dialog is up): leave the click to the game.
			return false;
		}
		if (locked) {
			startTyping();
		}
		// Already typing: the click is taken and nothing happens, so it cannot wipe
		// the line the player is in the middle of.
		return true;
	}

	/**
	 * Enter while the text line is open. The key is left to the chat script when
	 * there is a message to send, and taken when the line is empty, which closes
	 * the line and brings the prompt back.
	 *
	 * @return true when 9Lite took the key, so the client must not see it
	 */
	public static boolean enterTyping() {
		if (typedText().isEmpty()) {
			lock();
			return true;
		}
		sendPending = true;
		return false;
	}

	/**
	 * Empties the chat script's copy of the typed text.
	 *
	 * <p>The script only clears that copy itself when it handles a key, and the
	 * key that ends typing is the one 9Lite takes: the backspace on the last
	 * character is blocked, so the script never sees it and would keep the
	 * character. Left alone it reappears in front of the next key typed, so every
	 * place 9Lite starts or ends a line clears it to match the painted line.</p>
	 */
	public static void clearTyped() {
		VarcDomain.varcstrs[TYPED_TEXT_VARCSTR] = JagString.EMPTY;
	}

	/** Locks the chatbox: typed keys no longer reach the chat script. */
	public static void lock() {
		if (!enabled) {
			return;
		}
		savedText = typedText();
		locked = true;
	}

	/** Locks the chatbox again from scratch, without keeping the old text. */
	public static void relock() {
		if (!enabled) {
			return;
		}
		savedText = "";
		pendingRestore = null;
		locked = true;
	}

	/** Unlocks the chatbox, so the next keys reach the chat script again. */
	public static void unlock() {
		locked = false;
		pendingRestore = savedText;
	}

	/** The chatbox input line, or null before the chatbox interface is loaded. */
	public static Component input() {
		return component(INPUT_COMPONENT);
	}

	/** The "Enter the amount" text field, interface 752 component 5. */
	private static final int AMOUNT_COMPONENT = 752 << 16 | 5;

	/**
	 * Answers the game's "Enter the amount:" box with {@code amount}, as if the
	 * player had typed it and pressed Enter: each digit goes to the box's own key
	 * script (clientscript 112), then Enter does too. That script sends the count
	 * reply and hides the box, so the chatbox returns to normal behind it.
	 * Returns false when the box is not showing.
	 */
	public static boolean submitAmount(int amount) {
		Component field = component(AMOUNT_COMPONENT);
		if (field == null || field.onKey == null || !isVisible(field)) {
			return false;
		}
		final String digits = Integer.toString(amount);
		for (int i = 0; i < digits.length(); i++) {
			runInputKey(field, -1, digits.charAt(i));
		}
		runInputKey(field, Keyboard.KEY_ENTER, -1);
		return true;
	}

	private static void runInputKey(Component field, int keyCode, int keyChar) {
		HookRequest request = new HookRequest();
		request.arguments = field.onKey.clone();
		request.source = field;
		request.keyCode = keyCode;
		request.keyChar = keyChar;
		ScriptRunner.run(request);
	}

	/** A component by its interface-and-child id, or null when it is not loaded. */
	public static Component component(int id) {
		Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		int iface = id >>> 16;
		int child = id & 0xFFFF;
		if (iface >= all.length || all[iface] == null || child >= all[iface].length) {
			return null;
		}
		return all[iface][child];
	}

	/**
	 * Whether the chatbox is showing and listening for keys.
	 *
	 * <p>This is also how quick chat is told apart from normal chat, the one place
	 * 9Lite cannot simply copy RuneLite: quick chat keeps the chatbox line on
	 * screen but moves the key hook to the phrase browser (component 137:18), so
	 * the line itself stops listening. That state means the player already has
	 * input, so the prompt is hidden, keys are neither blocked nor remapped, and
	 * the browser's own keys work.</p>
	 */
	public static boolean isFocused() {
		Component input = input();
		return input != null && input.onKey != null && isVisible(input);
	}

	/**
	 * Whether a component is drawn: its whole chain of parents has to be visible.
	 *
	 * <p>RT4 prunes hidden parents when it draws and processes components, so a
	 * child keeps its own visible flag and its key hook while its parent layer is
	 * hidden. The chatbox input modes are all like that: the "Enter the amount"
	 * box closes by hiding 752:3 (clientscript 112) and leaves its text field
	 * 752:5 behind, still hooked and still holding the number it was given.</p>
	 */
	public static boolean isVisible(Component component) {
		Component current = component;
		for (int depth = 0; current != null && depth < 8; depth++) {
			if (current.hidden) {
				return false;
			}
			current = InterfaceList.getParent(current);
		}
		return true;
	}

	/**
	 * Whether characters typed now go into the chat line.
	 *
	 * <p>{@link #isFocused()} answers whether the chatbox line is on screen and
	 * listening, which it is the whole time the chatbox is drawn - the prompt
	 * "Press Enter to Chat..." is that same listening line. The line takes
	 * characters only after Enter unlocked it, so a key handler that wants to know
	 * whether the player is typing has to ask this instead.</p>
	 */
	public static boolean isTyping() {
		if (!enabled) {
			// Text chat off: the game's own line listens only while it is open,
			// which is exactly what isFocused answers.
			return isFocused();
		}
		return !locked;
	}

	/**
	 * The visible component that owns an open chatbox input box's abort hook,
	 * or null when no input box is open.
	 *
	 * <p>The game attaches its abort script to the input field: script138 on
	 * 752:5 for "Enter the amount:", "Enter name:" and string input, and
	 * script572 on 389:9 for the Grand Exchange search. Like
	 * {@link #isDialogOpen()}, the scan ignores a field whose parent layer is
	 * hidden, which is how a closed box leaves its hook behind.</p>
	 */
	public static Component activeDialogAbort() {
		Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		for (Component[] components : all) {
			if (components == null) {
				continue;
			}
			for (Component component : components) {
				if (component != null && component.onDialogAbort != null && isVisible(component)) {
					return component;
				}
			}
		}
		return null;
	}

	/**
	 * Whether some other visible component is taking keys, which is how a chat
	 * dialog, the "Enter the amount" box, or a keyboard-listening overlay shows up
	 * in RT4.
	 *
	 * <p>A component counts only while it is actually drawn: a closed chatbox input
	 * mode leaves its field hooked behind a hidden parent, and that hook on its own
	 * would make every later key look like a dialog's.</p>
	 */
	public static boolean isDialogOpen() {
		Component[][] all = InterfaceList.components;
		if (all == null) {
			return false;
		}
		final Component input = input();
		for (Component[] components : all) {
			if (components == null) {
				continue;
			}
			for (Component component : components) {
				if (component != null && component.onKey != null && component != input
					&& isVisible(component)) {
					return true;
				}
			}
		}
		return false;
	}

	/** The characters typed into the chatbox, without the name prefix or cursor. */
	public static String typedText() {
		if (locked) {
			// The line is showing the prompt, not what the player typed.
			return "";
		}
		Component input = input();
		return input == null || input.text == null ? "" : typedText(input.text.toString());
	}

	static String typedText(String text) {
		int colon = text.indexOf(':');
		String rest = colon < 0 ? text : text.substring(colon + 1);
		StringBuilder out = new StringBuilder(rest.length());
		for (int i = 0; i < rest.length(); i++) {
			char c = rest.charAt(i);
			if (c == '<') {
				int end = rest.indexOf('>', i);
				if (end > i) {
					i = end;
					continue;
				}
			}
			out.append(c);
		}
		int start = 0;
		while (start < out.length() && out.charAt(start) == ' ') {
			start++;
		}
		out.delete(0, start);
		if (out.length() > 0 && out.charAt(out.length() - 1) == '*') {
			out.setLength(out.length() - 1);
		}
		return out.toString();
	}

	/**
	 * Paints the input line for the current state. Called once per client update,
	 * after the interfaces have run, which is where RuneLite's setChatboxInput
	 * callback fires.
	 */
	public static void apply() {
		if (DEBUG) {
			dump();
		}
		Component input = input();
		boolean focused = isFocused();

		// The chatbox appeared or went away (login, logout, a dialog or quick chat
		// replacing it): the player starts locked out again, prompt and all, rather
		// than keeping whatever typing state the old screen left behind.
		if (focused != wasFocused) {
			// 9Lite: only the Key Remapping plugin owns the lock; with it off the
			// chatbox comes back the way the scripts left it.
			if (enabled) {
				relock();
			}
		}
		wasFocused = focused;

		if (!focused) {
			return;
		}
		// 9Lite: widen the click layer to the whole input line, so a click anywhere
		// on it focuses the text line. Clientscript 1362 sizes that layer to the
		// player-name prefix alone (parawidth of "<chat_playername><img=3>:"), which
		// is why in 2009 "click the chat line" only worked over the name.
		if (GlobalConfig.TEXT_CHAT) {
			Component click = component(QUICK_CHAT_COMPONENT);
			if (click != null && !click.hidden && click.width != input.width) {
				click.width = input.width;
			}
		}
		if (!locked && sendPending && typedText().isEmpty()) {
			// The chat script has sent the message and cleared its text: the
			// prompt comes back for the next one.
			sendPending = false;
			lock();
		}
		if (enabled && locked) {
			paint(input, PROMPT);
			return;
		}
		String restore = pendingRestore;
		if (restore != null) {
			pendingRestore = null;
			paint(input, TYPED_TEXT_COLOUR + restore + "*");
		}
	}

	private static void paint(Component input, String text) {
		String current = input.text == null ? "" : input.text.toString();
		int colon = current.indexOf(':');
		String prefix = colon < 0 ? "" : current.substring(0, colon + 1);
		String painted = prefix + " " + text;
		if (!painted.equals(current)) {
			input.text = JagString.parse(painted);
			InterfaceList.redraw(input);
		}
	}

	/**
	 * Prints every varp that changed since the last dump. The chatbox's chat mode
	 * (text or quick chat) is a player setting kept in a varp, and this is how it
	 * was found; it is only printed with the chat debug flag on.
	 */
	private static void dumpVarps() {
		StringBuilder changed = null;
		for (int id = 0; id < lastVarps.length; id++) {
			int value = VarpDomain.varp[id];
			if (value != lastVarps[id]) {
				lastVarps[id] = value;
				if (changed == null) {
					changed = new StringBuilder("chat-varps");
				}
				changed.append(' ').append(id).append('=').append(value);
			}
		}
		if (changed != null) {
			System.out.println(changed);
		}
	}

	/**
	 * Diagnostic for checking the chatbox against a live game: the input line,
	 * every visible component listening for keys, and the whole chatbox
	 * interface. Prints once a second.
	 */
	private static void dump() {
		long now = System.currentTimeMillis();
		if (now - lastDump < 1000L) {
			return;
		}
		lastDump = now;

		dumpVarps();

		Component input = input();
		System.out.println("chat-dump locked=" + locked + " focused=" + isFocused()
			+ " dialog=" + isDialogOpen() + " top=" + InterfaceList.topLevelInterface
			+ " textChat=" + GlobalConfig.TEXT_CHAT + " underage=" + LoginManager.playerUnderage
			+ " consent=" + LoginManager.parentalChatConsent
			+ " quickChatWorld=" + LoginManager.mapQuickChat
			+ " staff=" + LoginManager.staffModLevel
			+ " input=" + (input == null ? "null" : (input.hidden ? "hidden" : "shown")
			+ " text=[" + input.text + "] onKey=" + (input.onKey != null)
			+ " w=" + input.width + " h=" + input.height));

		// Every visible component, including runtime-created children, that takes
		// keys or shows text with a colon in it: the chatbox input line is one of
		// these, wherever the cache puts it.
		Component[][] all = InterfaceList.components;
		if (all == null) {
			return;
		}
		for (int iface = 0; iface < all.length; iface++) {
			dumpComponents(iface, all[iface], 0);
		}
	}

	private static void dumpComponents(int iface, Component[] components, int depth) {
		if (components == null || depth > 4) {
			return;
		}
		for (Component component : components) {
			if (component == null || component.hidden) {
				continue;
			}
			String text = component.text == null ? "" : component.text.toString();
			if (component.onKey != null || text.contains(":")) {
				System.out.println("chat-dump c " + (iface << 16 | component.id)
					+ " depth=" + depth + " type=" + component.type
					+ " at=" + component.x + "," + component.y
					+ " size=" + component.width + "x" + component.height
					+ " onKey=" + (component.onKey != null)
					+ " text=[" + text + "]");
			}
			dumpComponents(iface, component.createdComponents, depth + 1);
		}
	}
}
