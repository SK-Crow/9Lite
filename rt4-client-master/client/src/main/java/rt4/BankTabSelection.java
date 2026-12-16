package rt4;

/**
 * 9Lite: keep the bank's selected tab in step with the server's tab counts.
 *
 * <p>2009scape's {@code BankContainer.collapseTab} moves a collapsed tab's
 * items to the main tab and sends the new tab counts, but leaves the selected
 * tab varbit (4893) on the removed tab. The bank script then draws no items
 * until another tab is clicked. When the bank is open and the selected tab's
 * count is zero, this sends the same button click a player would make on the
 * All tab (child 41), so the server selects it and updates the varbit.</p>
 */
public final class BankTabSelection {
	private static final int BANK_INTERFACE = 762;
	private static final int ALL_TAB_CHILD = 41;
	private static final int SELECTED_TAB_VARBIT = 4893;
	private static final int TAB_COUNT_VARBIT_FIRST = 4885;
	private static final int TAB_COUNT = 8;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugBank");

	/** The collapsed tab we already sent the All-tab click for, and when. */
	private static int sentForTab = -1;
	private static long sentAt;

	private BankTabSelection() {
	}

	/** Called once per client cycle from {@link Protocol#loop}. */
	public static void loop() {
		if (client.gameState != 30 || !isBankOpen()) {
			sentForTab = -1;
			return;
		}
		final int selected = VarpDomain.getVarbit(SELECTED_TAB_VARBIT) - 1;
		if (selected < 1 || selected > TAB_COUNT) {
			sentForTab = -1;
			return;
		}
		final int count = VarpDomain.getVarbit(TAB_COUNT_VARBIT_FIRST + selected - 1);
		if (count > 0) {
			sentForTab = -1;
			return;
		}
		final long now = MonotonicClock.currentTimeMillis();
		if (sentForTab == selected && now - sentAt < 1000L) {
			return;
		}
		final Component button = InterfaceList.getComponent((BANK_INTERFACE << 16) | ALL_TAB_CHILD);
		if (button == null) {
			return;
		}
		sentForTab = selected;
		sentAt = now;
		if (DEBUG) {
			System.out.println("Bank: selected tab " + selected + " is empty -> click All tab");
		}
		ClientProt.sendButtonClick(JagString.EMPTY, -1, 1, button.id);
	}

	private static boolean isBankOpen() {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer && ((ComponentPointer) node).interfaceId == BANK_INTERFACE) {
				return true;
			}
		}
		return false;
	}
}
