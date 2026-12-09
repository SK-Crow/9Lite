package rt4;

/**
 * 9Lite: Space activates the interface option under the pointer.
 *
 * <p>Cooking's "How many would you like to cook?", the fletching product list and
 * the smithing anvil are interfaces whose options are buttons or inventory
 * slots: they answer a click on the thing under the mouse and nothing else, so
 * making several of them means moving the pointer and clicking each time. This
 * class lets Space do the click while the pointer stays where it is.</p>
 *
 * <p>The click is not rebuilt here. Every cycle the client already turns the
 * component under the pointer into mini-menu rows, and a left click runs one of
 * them ({@link MiniMenu#leftClickIndex}), so Space runs that same row through the
 * same {@link MiniMenu#doAction} the mouse uses: the same packet, the same
 * "please wait" marker, the same menu entry swapper rule for which row a left
 * click means. A row is only taken when its key names a component that is on
 * screen, so Space over the ground, an NPC or a player does nothing: the mouse
 * keeps those, and a key the player may hold down must not walk or attack.</p>
 */
public final class InterfaceKeys {
	/** {@code -D9lite.debugDialogue=true} prints what a Space press found. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugDialogue");

	private InterfaceKeys() {
	}

	/**
	 * Clicks the component the pointer is over, if it is one.
	 *
	 * @return true when a component was there and its click was sent
	 */
	public static boolean activateHovered() {
		if (busy()) {
			return false;
		}
		final int index = MiniMenu.leftClickIndex();
		final Component target = componentRow(index);
		if (target == null) {
			if (DEBUG) {
				System.out.println(index >= 0 && index < MiniMenu.size
					? "Interface: Space found no component under the pointer (row " + index
						+ ", action " + MiniMenu.actions[index] + ")"
					: "Interface: Space found no component under the pointer");
			}
			return false;
		}
		if (DEBUG) {
			System.out.println("Interface: Space clicks component " + (target.id >>> 16) + " child "
				+ (target.id & 0xFFFF) + ", row " + index + ", action " + MiniMenu.actions[index]);
		}
		MiniMenu.doAction(index, false);
		return true;
	}

	/** The component the mini-menu row at {@code index} belongs to, or null. */
	private static Component componentRow(int index) {
		if (index < 0 || index >= MiniMenu.size) {
			return null;
		}
		// A component row keeps the component id in the row's key; a player, NPC,
		// ground item or object row keeps an index or a packed position there,
		// which is no component.
		final Component component = InterfaceList.getComponent((int) MiniMenu.keys[index]);
		return component != null && ChatInput.isVisible(component) ? component : null;
	}

	/**
	 * No click is sent while a menu is open, while the last click waits for the
	 * server, or outside the world: the login screens reuse the same interfaces
	 * (see {@link DialogueKeys}).
	 */
	private static boolean busy() {
		return client.gameState != 30 || Cs1ScriptRunner.pleaseWaitComponent != null
			|| Cs1ScriptRunner.isMenuOpen;
	}
}
