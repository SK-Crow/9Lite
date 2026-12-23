package rt4;

/**
 * 9Lite: {@code -D9lite.pressText="Quest List"} presses one interface part by its
 * own words (step 595).
 *
 * <p>A live check of a panel needs the game's screens open, and the headless rigs
 * cannot click them: the world list takes no clicks at either mapping tried
 * (PROGRESS steps 573 to 577). A button press is a packet, not a pointer, so this
 * class sends the same packet a mouse click sends and a run can open the quest tab,
 * or one quest's journal, with no mouse at all.</p>
 *
 * <p>Every second it looks through every part of every loaded interface, in the
 * order the client holds them, and presses the first visible one whose text or
 * first option contains the words, ignoring case. Each word is pressed once, so a
 * screen that rebuilds itself cannot be pressed in a loop. Separate several words
 * with {@code |} to press them in turn, for example
 * {@code -D9lite.pressText="Quest List|Imp Catcher"}.</p>
 *
 * <p>Nothing here runs unless the property is set. It prints one line per press so
 * a run's log says what was pressed and whether the part was loaded.</p>
 */
public final class PressText {

	/** The words to press, in order; empty when the switch is off. */
	private static final String[] WORDS = words();

	/** Whether each word has been pressed already, so no loop can press it twice. */
	private static final boolean[] DONE = new boolean[WORDS.length];

	/** The shortest gap between two presses. */
	private static final long GAP_MILLIS = 1000L;

	private static long nextPress;

	private PressText() {
	}

	private static String[] words() {
		final String given = System.getProperty("9lite.pressText");
		if (given == null || given.trim().isEmpty()) {
			return new String[0];
		}
		final java.util.List<String> out = new java.util.ArrayList<>();
		for (String word : wordsOf(given)) {
			out.add(word);
		}
		return out.toArray(new String[0]);
	}

	/**
	 * The words of a `-D9lite.pressText` value, as the tool matches them: split on
	 * `|`, trimmed, `_` as a space, lower case. Public so the self test can check the
	 * two things a live run got wrong (a `|` split by the shell, and a space that a
	 * JVM flag cannot carry).
	 */
	public static java.util.List<String> wordsOf(String given) {
		final java.util.List<String> out = new java.util.ArrayList<>();
		if (given == null) {
			return out;
		}
		for (String part : given.split("\\|")) {
			final String word = fold(part.replace('_', ' '));
			if (!word.isEmpty()) {
				out.add(word);
			}
		}
		return out;
	}

	/** True when the switch asked for anything at all. */
	public static boolean active() {
		return WORDS.length > 0 || IDS.length > 0;
	}

	/**
	 * `-D9lite.pressId=744/254|744/253`: parts to press by number, in order, as
	 * `interface/child`. Step 601: the title screen's own link cannot be found by its
	 * words (the menu is not in the list of loaded parts), so a run presses it by the
	 * number the live interface dump prints.
	 */
	private static final int[] IDS = ids();

	private static int[] ids() {
		final String given = System.getProperty("9lite.pressId");
		if (given == null || given.trim().isEmpty()) {
			return new int[0];
		}
		final java.util.List<Integer> out = new java.util.ArrayList<>();
		for (String part : given.split("\\|")) {
			final String[] halves = part.trim().split("/");
			if (halves.length != 2) {
				continue;
			}
			try {
				out.add((Integer.parseInt(halves[0].trim()) << 16)
					| Integer.parseInt(halves[1].trim()));
			} catch (NumberFormatException ignored) {
				/* a bad number is skipped, so one typo cannot stop the others */
			}
		}
		final int[] ids = new int[out.size()];
		for (int index = 0; index < ids.length; index++) {
			ids[index] = out.get(index);
		}
		return ids;
	}

	/** The parts pressed by number so far, so none is pressed twice. */
	private static final boolean[] ID_DONE = new boolean[IDS.length];

		/** When the last count was printed, so -D9lite.debugPress says one line every 5 s. */
	private static long nextReport;
	/** How many parts have been looked at since the client started, for the report. */
	private static int scanned;
	/** How many of them were visible, for the report. */
	private static int visible;

	/** Called once per frame. Does nothing until its words are on screen. */
	public static void loop()
	{
		if (!active()) {
			return;
		}
		final long now = MonotonicClock.currentTimeMillis();
		if (Boolean.getBoolean("9lite.debugPress") && now >= nextReport) {
			nextReport = now + 5000L;
			System.out.println("Press: looked at " + scanned + " parts, " + visible
				+ " visible, words \"" + String.join("|", WORDS) + "\", ids " + IDS.length);
			scanned = 0;
			visible = 0;
		}
		if (now < nextPress) {
			return;
		}
		// 9Lite: a press is a game packet, so wait for the game connection.
		// getComponent loads an interface on demand, so at the title screen the
		// in-game parts can be found before the outbound buffer has its ISAAC key;
		// pressing one there crashed the client with error_game_crash (step 860).
		// Waiting instead of pressing keeps the part for the press in the world.
		if (!ClientProt.gameConnectionOpen()) {
			return;
		}
		for (int index = 0; index < IDS.length; index++) {
			if (ID_DONE[index]) {
				continue;
			}
			final Component byId = InterfaceList.getComponent(IDS[index], -1);
			if (byId == null) {
				continue;
			}
			nextPress = now + GAP_MILLIS;
			ID_DONE[index] = true;
			final JagString byIdOp = byId.ops != null && byId.ops.length > 0 && byId.ops[0] != null
				? byId.ops[0] : JagString.EMPTY;
			System.out.println("Press: id " + (IDS[index] >> 16) + "/" + (IDS[index] & 0xffff)
				+ " op " + byIdOp.toString());
			ClientProt.sendButtonClick(byIdOp, -1, 1, IDS[index]);
			return;
		}
		for (int index = 0; index < WORDS.length; index++) {
			if (DONE[index]) {
				continue;
			}
			final Component found = find(WORDS[index], index);
			if (found == null) {
				continue;
			}
			nextPress = now + GAP_MILLIS;
			DONE[index] = true;
			final JagString op = found.ops != null && found.ops.length > 0 && found.ops[0] != null
				? found.ops[0] : JagString.EMPTY;
			System.out.println("Press: \"" + WORDS[index] + "\" -> " + (found.id >> 16) + "/"
				+ (found.id & 0xffff) + " op " + op.toString());
			ClientProt.sendButtonClick(op, -1, 1, found.id);
			return;
		}
	}

	/**
	 * The first visible part whose text or first option holds the word. A word
	 * that is already pressed is skipped, so two parts with the same words are
	 * pressed in turn rather than the first one twice.
	 */
	private static Component find(String word, int skippedBefore) {
		int skipped = 0;
		// Step 597: the array itself is null before the first interface loads - the
		// title screen is drawn before it exists - and reading it threw a
		// NullPointerException that crashed the client (measured on the rig).
		if (InterfaceList.components == null) {
			return null;
		}
		for (Component[] children : InterfaceList.components) {
			if (children == null) {
				continue;
			}
			for (Component child : children) {
				if (child == null) {
					continue;
				}
				scanned++;
				if (!ChatInput.isVisible(child)) {
					continue;
				}
				visible++;
				if (!holds(child, word)) {
					continue;
				}
				if (skipped++ < skippedBefore) {
					continue;
				}
				return child;
			}
		}
		return null;
	}

	/**
	 * True when the part's text or any of its options holds the word. The text is
	 * folded first: the game draws two-line labels with a line break in the middle
	 * ("Log In\n(Existing User)"), so a phrase written with a space only matches the
	 * folded form (step 599: the title screen's own link was missed without this).
	 */
	private static boolean holds(Component component, String word) {
		if (component.text != null && fold(component.text.toString()).contains(word)) {
			return true;
		}
		if (component.ops == null) {
			return false;
		}
		for (JagString op : component.ops) {
			if (op != null && fold(op.toString()).contains(word)) {
				return true;
			}
		}
		return false;
	}

	/** Lower case, with every run of whitespace as one space. Public for the self test. */
	public static String fold(String text) {
		return text.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ").trim();
	}
}
