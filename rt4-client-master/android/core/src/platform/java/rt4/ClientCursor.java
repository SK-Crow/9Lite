package rt4;

/**
 * 2009Lite Android cursor holder. Android has no desktop mouse cursor.
 */
public final class ClientCursor {
	private ClientCursor() {
	}

	public static boolean isSet() {
		return false;
	}

	public static void clear() {
		InterfaceList.forgetAppliedCursor();
		InterfaceList.setCursor(InterfaceList.lastRequestedCursorId);
	}

	static boolean apply() {
		return false;
	}
}
