package rt4;

/**
 * 9Lite Android: a double tap on the game view toggles run, as on OSRS Mobile.
 *
 * <p>2009scape toggles run on the server when the run orb is clicked: its
 * listener for interface 750 ({@code TOPSTAT_RUN_750}) calls
 * {@code player.settings.toggleRun()} for any button in that interface. The
 * orb is child 1 of interface 750, sent into the top bar slot of both frames
 * (548 and 746). Sending the same button click the orb's op 1 would send is
 * enough; the client keeps no run state of its own.</p>
 */
public final class DoubleTapRun {
	private static final int RUN_ORB_INTERFACE = 750;
	private static final int RUN_ORB_CHILD = 1;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugWheel");

	private DoubleTapRun() {
	}

	/**
	 * Toggles run if the canvas point is on the 3D game view (not on the
	 * minimap or an interface) and the run orb is loaded. Returns true when the
	 * click was sent.
	 */
	public static boolean toggleAt(int canvasX, int canvasY) {
		if (client.gameState != 30 || !Camera.isOverGameView(canvasX, canvasY)
			|| MiniMap.isOverMinimap(canvasX, canvasY) || InterfaceList.isOverChatBox(canvasX, canvasY)
			|| InterfaceList.liteClickableUnderPointer != null) {
			return false;
		}
		final Component orb = InterfaceList.getComponent((RUN_ORB_INTERFACE << 16) | RUN_ORB_CHILD);
		if (orb == null || orb.ops == null || orb.ops.length == 0 || orb.ops[0] == null) {
			return false;
		}
		final String op = orb.ops[0].toString();
		if (!op.toLowerCase().contains("run mode")) {
			return false;
		}
		if (!ClientProt.gameConnectionOpen()) {
			return false;
		}
		ClientProt.sendButtonClick(orb.ops[0], -1, 1, orb.id);
		if (DEBUG) {
			System.out.println("Double-tap run: orb " + (orb.id >> 16) + "/" + (orb.id & 0xFFFF) + " op " + op);
		}
		return true;
	}
}
