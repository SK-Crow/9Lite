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
 * Deliberately not taken:
 * - while a chat line is being typed (the player is writing a message);
 * - while a component is listening for keys: that is a server dialog, the
 *   options interface or the "Enter the amount" box, and the 2009 scripts
 *   already answer Escape themselves where they want to (see the note in
 *   InterfaceList.processSubInterface).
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

	/** Closes the top-level window the same way its X does. */
	private static boolean closeModal() {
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
		return InterfaceList.showInventoryTab();
	}
}
