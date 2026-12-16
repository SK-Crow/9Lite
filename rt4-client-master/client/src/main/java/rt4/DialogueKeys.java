package rt4;

/**
 * 9Lite: the keyboard shortcuts for a chatbox dialogue, behind the Menu Entry
 * Swapper plugin: Space continues, and 1 to 5 choose an option.
 *
 * <p>The 2009 scripts answer the mouse: every dialogue line ends in a
 * "Click here to continue" button, and every option is its own button. Both are
 * resume-pause buttons, so the client builds a "Continue" menu row for the
 * component under the mouse and its click path sends protocol 132 with the
 * component's id ({@link MiniMenu#sendComponentClickPacket}). A key press has no
 * component under it, so this class finds the button itself and sends the same
 * packet the mouse click would, in the same order: the packet, then the
 * "please wait" marker and the redraw.</p>
 *
 * <p>The interface ids are 2009scape's own, from
 * {@code DialogueInterpreter.sendDialogues} and {@code sendOptions}: the server
 * opens 241 to 244 for a one to four line NPC dialogue (245 to 248 with the
 * continue hidden), 64 to 67 for the player's own lines (68 to 71 hidden),
 * 209 to 212 for a plain message, and 228, 230, 232 or 234 for two to five
 * options. An options interface keeps its title in child 1 and the options in
 * children 2 upwards, in the order they are drawn, so option {@code n} is child
 * {@code n + 2}.</p>
 */
public final class DialogueKeys {
	/** The interfaces that carry two, three, four and five options. */
	private static final int[] OPTION_INTERFACES = {228, 230, 232, 234};

	/** The interfaces that carry a "Click here to continue" button. */
	private static final int[] CONTINUE_INTERFACES = {
		// Player's own lines, then the same four with the continue hidden.
		64, 65, 66, 67, 68, 69, 70, 71,
		// Plain messages.
		209, 210, 211, 212,
		// NPC dialogue, item messages with one to four lines, and their hidden copies.
		241, 242, 243, 244, 245, 246, 247, 248,
	};

	/** {@code -D9lite.debugDialogue=true} prints what a key press found. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugDialogue");

	private DialogueKeys() {
	}

	/**
	 * Clicks the continue button of the dialogue that is showing, if there is one.
	 *
	 * @return true when a continue button was there and the click was sent
	 */
	public static boolean continueDialogue() {
		if (busy()) {
			return false;
		}
		for (int interfaceId : CONTINUE_INTERFACES) {
			Component button = continueButton(interfaceId);
			if (button != null) {
				if (DEBUG) {
					System.out.println("Dialogue: continue on " + interfaceId + " child "
						+ (button.id & 0xFFFF));
				}
				click(button);
				return true;
			}
		}
		return false;
	}

	/**
	 * Clicks option {@code number}, counting from 1, on the options dialogue that
	 * is showing.
	 *
	 * @return true when that option was there and the click was sent
	 */
	public static boolean chooseOption(int number) {
		if (number < 1 || number > 5 || busy()) {
			return false;
		}
		for (int interfaceId : OPTION_INTERFACES) {
			// The interface is showing only while one of its options is visible:
			// closing it hides the whole tree.
			if (optionButton(interfaceId, 1) == null) {
				continue;
			}
			Component option = optionButton(interfaceId, number);
			if (option == null) {
				if (DEBUG) {
					System.out.println("Dialogue: " + interfaceId + " has no option " + number);
				}
				return false;
			}
			if (DEBUG) {
				System.out.println("Dialogue: option " + number + " on " + interfaceId + " child "
					+ (option.id & 0xFFFF));
			}
			click(option);
			return true;
		}
		return false;
	}

	/** The words of option {@code number}, counting from 1, or null when it is not there. */
	public static String optionText(int number) {
		if (number < 1 || number > 5) {
			return null;
		}
		for (int interfaceId : OPTION_INTERFACES) {
			final Component option = optionButton(interfaceId, number);
			if (option != null) {
				return option.text.toString();
			}
		}
		return null;
	}

	/**
	 * Presses one child of an interface the server has open, with the packet a
	 * mouse press sends. Some chatbox menus are drawn as buttons that carry no
	 * words of their own - the "how many" menu a cook opens is one - so a bot
	 * cannot find them by text and has to name the child itself.
	 *
	 * @return true when the interface was open and the press was sent
	 */
	public static boolean pressChild(int interfaceId, int childId) {
		if (busy() || !open(interfaceId)) {
			return false;
		}
		final Component component = InterfaceList.getComponent(interfaceId << 16 | childId);
		if (component == null) {
			return false;
		}
		if (DEBUG) {
			System.out.println("Dialogue: press " + interfaceId + " child " + childId);
		}
		click(component);
		return true;
	}

	/** Whether any dialogue with a visible Continue button is showing. */
	public static boolean continueShowing() {
		if (busy()) {
			return false;
		}
		for (int interfaceId : CONTINUE_INTERFACES) {
			if (continueButton(interfaceId) != null) {
				return true;
			}
		}
		return false;
	}

	/** Whether an options dialogue is showing, so a number key means an option. */
	public static boolean optionsShowing() {
		for (int interfaceId : OPTION_INTERFACES) {
			if (optionButton(interfaceId, 1) != null) {
				return true;
			}
		}
		return false;
	}

	/**
	 * No click is sent while the last one waits for the server, or a menu is open,
	 * or nobody is logged in.
	 *
	 * <p>The login screen reuses the options interface for its own buttons: typing
	 * a password there found 228's two buttons and sent a click for the digits in
	 * it (measured, step 403). The chatbox only exists in the world, so a dialogue
	 * click before login can never be right.</p>
	 */
	private static boolean busy() {
		// gameState 30 is the world itself: the login, welcome and world-select
		// screens are 5, 10 and 28, and the client makes its own player object
		// before any of them finishes (see client.java), so PlayerList.self alone
		// does not tell a dialogue from a login field.
		return client.gameState != 30 || Cs1ScriptRunner.pleaseWaitComponent != null
			|| Cs1ScriptRunner.isMenuOpen;
	}

	/**
	 * The visible continue button of an interface, or null.
	 *
	 * <p>Only the resume-pause button is a continue: the interface also draws the
	 * title and the lines, and these have no server buttons behind them.</p>
	 */
	private static Component continueButton(int interfaceId) {
		if (!open(interfaceId)) {
			return null;
		}
		final Component[] children = InterfaceList.components[interfaceId];
		if (children == null) {
			return null;
		}
		for (Component child : children) {
			if (child != null && visible(child)
				&& InterfaceList.getServerActiveProperties(child).isResumePauseButtonEnabled()) {
				return child;
			}
		}
		return null;
	}

	/**
	 * Option {@code number}, counting from 1, of an options interface, or null.
	 *
	 * <p>An option with no text is a slot the server did not fill, so it is not
	 * offered: the cache's own five-slot interface would otherwise take a number
	 * key that belongs to the game's menu.</p>
	 */
	private static Component optionButton(int interfaceId, int number) {
		// 9Lite, step 484: an interface that is no longer open keeps its children and
		// their "visible" flags, so a stale options dialogue looked open for ever. The
		// tutorial's own message boxes are written over the chatbox too, and that is
		// how the bot came to answer an option that was not on the screen. Only an
		// interface the server still has open can offer an option.
		if (!open(interfaceId)) {
			return null;
		}
		// child 1 is the title, so option 1 is child 2
		final Component option = InterfaceList.getComponent(interfaceId << 16 | (number + 1));
		if (option == null || option.text == null || option.text.toString().trim().isEmpty()
			|| !visible(option)) {
			return null;
		}
		return option;
	}

	/** Whether the server still has this interface open in the frame. */
	private static boolean open(int interfaceId) {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (((ComponentPointer) node).interfaceId == interfaceId) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether a component is on screen. The continue button is a sprite, not text,
	 * so its own text says nothing here.
	 */
	private static boolean visible(Component component) {
		return ChatInput.isVisible(component);
	}

	/**
	 * The click a mouse makes on a resume-pause button, as
	 * {@link MiniMenu#doAction(int)} sends it: protocol 132 with the component,
	 * then the please-wait marker and the redraw so the button cannot be pressed
	 * twice before the server answers.
	 */
	private static void click(Component component) {
		MiniMenu.sendComponentClickPacket(component.createdComponentId, component.id);
		Cs1ScriptRunner.pleaseWaitComponent = InterfaceList.getComponent(component.id);
		InterfaceList.redraw(Cs1ScriptRunner.pleaseWaitComponent);
	}
}
