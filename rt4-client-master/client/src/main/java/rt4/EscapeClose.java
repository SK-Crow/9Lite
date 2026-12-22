/*
 * 9Lite: Escape closes what the player has open.
 *
 * RuneLite's client closes the current interface on Escape, and OSRS does the
 * same: the bank, a shop, a dialog, the amount box. RT4 shipped without any
 * Escape handling at all - the key is coded (Keyboard.CODE_MAP[VK_ESCAPE] = 13)
 * but nothing reads it, so a window only closed if the player found its X.
 *
 * This is the client's own close path, not a new one: ClientProt.closeWidget is
 * what every X button calls, so the server sees the same CLOSE_MODAL packet it
 * already answers. The side tabs have no such packet (2009scape opens them once
 * at login and switching is the client's job, see InterfaceList.selectTab), so
 * Escape closes one by showing the inventory tab again, which is the tab
 * 2009scape itself starts on.
 *
 	 * A chatbox input box ("Enter the amount:", a name or string prompt, the Grand
	 * Exchange search) is cancelled first through the component's own
	 * onDialogAbort script, the same hook the server's abort packet would run.
	 * For the shared input box it also sends a zero count reply, which the server
	 * ignores while clearing the pending input handler.
 *
 * Still left alone:
 * - while a chat line is being typed (the player is writing a message).
 */
package rt4;

public final class EscapeClose {
	/** The client's own code for Escape, not java.awt's VK_ESCAPE. */
	private static final int ESCAPE = 13;

	private EscapeClose() {
	}

	/**
	 * Takes the Escape key when it closes something.
	 *
	 * @param code the client key code
	 * @return true when the key was taken, so the client must not see it
	 */
	public static boolean handleKey(int code) {
		if (code != ESCAPE) {
			return false;
		}
		// An input box laid over the chatbox gets Escape before the chat line
		// check: the line underneath is still focused and, with Key Remapping
		// off, unlocked too.
		if (cancelInput()) {
			return true;
		}
		// Only a chat line the player is typing in keeps the key: every other key
		// hook - a dialog's options, the amount box - is attached to a window that
		// Escape is meant to close.
		if (ChatInput.isFocused() && !ChatInput.isLocked()) {
			return false;
		}
		if (closeModal()) {
			return true;
		}
		return closeTab();
	}

	/**
	 * 9Lite Android: the Back button's close path. It is {@link #handleKey}
	 * without the chat-line typing check: on Android the chat line is never
	 * locked, and Back hides the soft keyboard before this runs, so the line
	 * being on screen must not stop Back from closing an input box, a modal or
	 * another side tab.
	 */
	public static boolean handleBack() {
		if (cancelInput()) {
			return true;
		}
		if (closeModal()) {
			return true;
		}
		return closeTab();
	}

	/** Runs the open input box's own abort hook and clears a count reply. */
	private static boolean cancelInput() {
		final Component input = ChatInput.activeDialogAbort();
		if (input == null) {
			return false;
		}
		// Script108 opens the amount, name and string boxes on this field. Script138
		// hides it, but the server still holds the input callback until its usual
		// reply arrives; a zero count reply is ignored by the server and clears
		// that callback for every input type.
		final boolean inputBox = input.id == (752 << 16 | 5);
		final HookRequest request = new HookRequest();
		request.arguments = input.onDialogAbort;
		request.source = input;
		ScriptRunner.run(request);
		if (inputBox) {
			Protocol.outboundBuffer.p1isaac(ClientProt.RESUME_P_COUNTDIALOG);
			Protocol.outboundBuffer.p4(0);
		}
		if (Boolean.getBoolean("9lite.debugEscape")) {
			System.out.println("Escape: cancelled input "
				+ (input.id >>> 16) + "/" + (input.id & 0xFFFF));
		}
		return true;
	}

	/** Closes the top-level window the same way its X does. */
	private static boolean closeModal() {
		// 9Lite: the world map is a top-level interface (755), not a modal pointer, so the
		// loop below cannot see it. Its own X button sends the close-widget packet; do the
		// same, which lets the server put the game frame back.
		// 9Lite: the world map is a top-level interface (755), not a modal pointer, so the
		// loop below cannot see it. Run its own X button (755/3, option "Close") through
		// the menu dispatcher, the same click a tap on that button makes.
		if (InterfaceList.topLevelInterface == 755) {
			final Component close = InterfaceList.getComponent(755 << 16 | 3);
			if (close != null && MiniMenu.clickComponentFirstOption(close)) {
				if (Boolean.getBoolean("9lite.debugEscape")) {
					System.out.println("Escape: closed world map");
				}
				return true;
			}
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (((ComponentPointer) node).type == 0) {
				if (Boolean.getBoolean("9lite.debugEscape")) {
					System.out.println("Escape: closing modal " + ((ComponentPointer) node).interfaceId);
				}
				ClientProt.closeWidget();
				return true;
			}
		}
		return false;
	}

	/** Goes back to the inventory tab when another side tab is showing. */
	private static boolean closeTab() {
		if (InterfaceList.selectedTabOwner < 0 || !InterfaceList.inventoryTabOpen()) {
			return false;
		}
		final int slot = InterfaceList.inventoryTabSlot();
		if (slot < 0 || slot == InterfaceList.selectedTabSlot) {
			return false;
		}
		if (Boolean.getBoolean("9lite.debugEscape")) {
			System.out.println("Escape: tab " + InterfaceList.selectedTabSlot + " -> inventory " + slot);
		}
		final boolean closed = InterfaceList.showInventoryTab();
		if (closed) {
			// The shell saves the tab and the Android side stones highlight it.
			LiteHooks.tabSelected(InterfaceList.DEFAULT_TAB);
		}
		return closed;
	}
}
