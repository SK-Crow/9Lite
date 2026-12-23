package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

import java.io.IOException;

public class ClientProt {

	public static final int CLIENT_CHEAT = 44;
	public static final int CLAN_JOINCHAT_LEAVECHAT = 104;
	public static final int CLAN_KICKUSER = 162; // or CLANCHANNEL_KICKUSER
	public static final int FRIENDLIST_ADD = 120;
	public static final int FRIENDLIST_DEL = 57;
	public static final int FRIEND_SETRANK = 188;
	public static final int IGNORELIST_ADD = 34;
	public static final int IGNORELIST_DEL = 213;
	public static final int WINDOW_STATUS = 243; // assumed
	public static final int TRANSMITVAR_VERIFYID = 177;
	public static final int EVENT_MOUSE_MOVE = 123;
	public static final int EVENT_MOUSE_CLICK = 75;
	public static final int EVENT_CAMERA_POSITION = 21;
	public static final int EVENT_APPLET_FOCUS = 22;
	public static final int RESUME_P_COUNTDIALOG = 23;
	public static final int RESUME_P_NAMEDIALOG = 244;
	public static final int RESUME_P_STRINGDIALOG = 65;
	public static final int SET_CHATFILTERSETTINGS = 157;
	public static final int BUG_REPORT = 99;
	public static final int SOUND_SONGEND = 137;
	public static final int MOVE_GAMECLICK = 215;
	public static final int MOVE_MINIMAPCLICK = 39;
	public static final int CLOSE_MODAL = 184;
	public static final int NO_TIMEOUT = 93; // assumed

	@OriginalMember(owner = "client!vg", name = "a", descriptor = "(Lclient!na;IIBI)V")
	public static void sendButtonClick(@OriginalArg(0) JagString opBase, @OriginalArg(1) int childId, @OriginalArg(2) int op, @OriginalArg(4) int componentId) {
		if (Boolean.getBoolean("9lite.debugClick")) {
			System.out.println("Button: " + (componentId >> 16) + "/" + (componentId & 0xffff) + " child " + childId + " op " + op + " opBase " + opBase.toString());
		}
		@Pc(8) Component component = InterfaceList.getComponent(componentId, childId);
		if (component == null) {
			return;
		}
		if (InterfaceList.selectTab(component) && Boolean.getBoolean("9lite.debugClick")) {
			// The tab strip is client-side: this click shows the tab's frame slot instead of
			// waiting for a server reply that 2009scape never sends for a tab.
			System.out.println("Tab: " + component.ops[0].toString() + " -> " + InterfaceList.selectedTabOwner + "/" + InterfaceList.selectedTabSlot);
		}
		if (component.onOptionClick != null) {
			@Pc(19) HookRequest hookRequest = new HookRequest();
			hookRequest.arguments = component.onOptionClick;
			hookRequest.source = component;
			hookRequest.opBase = opBase;
			hookRequest.op = op;
			ScriptRunner.run(hookRequest);
		}
		@Pc(37) boolean sendToServer = true;
		if (component.clientCode > 0) {
			sendToServer = MiniMenu.handleSpecialButtonAction(component);
		}
		if (!sendToServer || !InterfaceList.getServerActiveProperties(component).isButtonEnabled(op - 1)) {
			return;
		}
		// 9Lite: with no game connection there is nobody to send the click to.
		// PressText (or getComponent, which loads an interface on demand) can find
		// an in-game part while the title screen is up; the outbound buffer has no
		// ISAAC key yet, and writing the packet threw in Packet.p1isaac and ended
		// the client with error_game_crash (step 860).
		if (!gameConnectionOpen()) {
			return;
		}
		// 9Lite: a display-mode change held back on the lobby screen goes out just
		// before the play click that starts the game (see sendWindowDetailsOrDefer).
		if (windowDetailsPending && componentId == WELCOME_PLAY_BUTTON) {
			sendWindowDetails();
		}
		if (op == 1) {
			Protocol.outboundBuffer.p1isaac(155);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 2) {
			Protocol.outboundBuffer.p1isaac(196);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 3) {
			Protocol.outboundBuffer.p1isaac(124);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 4) {
			Protocol.outboundBuffer.p1isaac(199);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 5) {
			Protocol.outboundBuffer.p1isaac(234);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 6) {
			Protocol.outboundBuffer.p1isaac(168);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 7) {
			Protocol.outboundBuffer.p1isaac(166);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 8) {
			Protocol.outboundBuffer.p1isaac(64);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 9) {
			Protocol.outboundBuffer.p1isaac(53);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
		if (op == 10) {
			Protocol.outboundBuffer.p1isaac(9);
			Protocol.outboundBuffer.p4(componentId);
			Protocol.outboundBuffer.p2(childId);
		}
	}

	@OriginalMember(owner = "client!pi", name = "c", descriptor = "(III)V")
	public static void sendMovePacket(@OriginalArg(1) int pathLength, @OriginalArg(2) int moveType) {
		if (PathFinder.planning) {
			// 9Lite: this is a plan, not a walk (see PathFinder.planPath): keep the
			// route and send nothing, and leave the map flag alone.
			int copy = Math.min(pathLength, PathFinder.plannedX.length);
			for (int i = 0; i < copy; i++) {
				PathFinder.plannedX[i] = PathFinder.queueX[i];
				PathFinder.plannedY[i] = PathFinder.queueY[i];
			}
			PathFinder.plannedLength = copy;
			return;
		}
		PathFinder.lastPathSent = true;
		@Pc(13) int clampedLength = pathLength;
		if (pathLength > 25) {
			clampedLength = 25;
		}
		pathLength--;
		@Pc(23) int startX = PathFinder.queueX[pathLength];
		@Pc(27) int startY = PathFinder.queueY[pathLength];
		if (moveType == 0) {
			Protocol.outboundBuffer.p1isaac(ClientProt.MOVE_GAMECLICK);
			Protocol.outboundBuffer.p1(clampedLength + clampedLength + 3);
		}
		if (moveType == 1) {
			Protocol.outboundBuffer.p1isaac(ClientProt.MOVE_MINIMAPCLICK);
			Protocol.outboundBuffer.p1(clampedLength + clampedLength + 3 + 14);
		}
		if (moveType == 2) {
			Protocol.outboundBuffer.p1isaac(77);
			Protocol.outboundBuffer.p1(clampedLength + clampedLength + 3);
		}
		Protocol.outboundBuffer.p1add(Keyboard.pressedKeys[Keyboard.KEY_CTRL] ? 1 : 0);
		Protocol.outboundBuffer.p2(Camera.originX + startX);
		Protocol.outboundBuffer.p2add(Camera.originY + startY);
		LoginManager.mapFlagY = PathFinder.queueY[0];
		LoginManager.mapFlagX = PathFinder.queueX[0];
		if (FarWalk.isActive()) {
			// 9Lite: a far walk is one journey, so the flag belongs on the tile that
			// was clicked - not on the end of whichever leg is being walked, which
			// made the destination marker jump every few tiles.
			int[] target = FarWalk.targetTile();
			if (target != null) {
				LoginManager.mapFlagX = target[0];
				LoginManager.mapFlagY = target[1];
			}
		}
		for (@Pc(126) int i = 1; i < clampedLength; i++) {
			pathLength--;
			Protocol.outboundBuffer.p1add(PathFinder.queueX[pathLength] - startX);
			Protocol.outboundBuffer.p1sub(PathFinder.queueY[pathLength] - startY);
		}
		if (moveType == 1) {
			// Measured, step 487: MINIMAP_WALK (39) carries 14 bytes after the path -
			// clicked x, clicked y, the view rotation, and values the server reads and
			// ignores. The client wrote none of them but declared them in the length,
			// so the server took 14 bytes of the next packet, the ISAAC stream lost
			// sync, and every minimap walk cost invalid packets. Five of those and the
			// server dropped the client for "a high rate of invalid packets", which is
			// what stopped every walk from being heard at stage 26.
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p2((int) Camera.yawTarget);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p2(0);
			Protocol.outboundBuffer.p2(0);
			Protocol.outboundBuffer.p1(0);
			Protocol.outboundBuffer.p1(0);
		}
	}

	@OriginalMember(owner = "client!mc", name = "f", descriptor = "(B)V")
	public static void closeWidget() {
		Protocol.outboundBuffer.p1isaac(ClientProt.CLOSE_MODAL);
		for (@Pc(18) ComponentPointer pointer = (ComponentPointer) InterfaceList.openInterfaces.head(); pointer != null; pointer = (ComponentPointer) InterfaceList.openInterfaces.next()) {
			if (pointer.type == 0) {
				InterfaceList.closeInterface(true, pointer);
			}
		}
		if (Cs1ScriptRunner.pleaseWaitComponent != null) {
			InterfaceList.redraw(Cs1ScriptRunner.pleaseWaitComponent);
			Cs1ScriptRunner.pleaseWaitComponent = null;
		}
	}

	@OriginalMember(owner = "client!wh", name = "a", descriptor = "(IILclient!na;)V")
	public static void clickPlayerOption(@OriginalArg(0) int option, @OriginalArg(2) JagString playerName) {
		@Pc(7) JagString formattedName = playerName.toBase37Name().toTitleCase();
		@Pc(13) boolean found = false;
		for (@Pc(15) int i = 0; i < PlayerList.size; i++) {
			@Pc(28) Player player = PlayerList.players[PlayerList.ids[i]];
			if (player != null && player.username != null && player.username.equalsIgnoreCase(formattedName)) {
				found = true;
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				if (option == 1) {
					Protocol.outboundBuffer.p1isaac(68);
					Protocol.outboundBuffer.ip2add(PlayerList.ids[i]);
				} else if (option == 4) {
					Protocol.outboundBuffer.p1isaac(180);
					Protocol.outboundBuffer.ip2add(PlayerList.ids[i]);
				} else if (option == 5) {
					Protocol.outboundBuffer.p1isaac(4);
					Protocol.outboundBuffer.ip2(PlayerList.ids[i]);
				} else if (option == 6) {
					Protocol.outboundBuffer.p1isaac(133);
					Protocol.outboundBuffer.ip2(PlayerList.ids[i]);
				} else if (option == 7) {
					Protocol.outboundBuffer.p1isaac(114);
					Protocol.outboundBuffer.ip2add(PlayerList.ids[i]);
				}
				break;
			}
		}
		if (!found) {
			Chat.add(JagString.EMPTY, 0, JagString.concatenate(new JagString[]{LocalizedText.UNABLETOFIND, formattedName}));
		}
	}

	/** 2009Scape's lobby pane, with the welcome screen (interface 378) inside it. */
	private static final int LOBBY_PANE = 549;
	/** 378/140, the welcome screen's "Click here to play" button (LoginInterface.kt). */
	private static final int WELCOME_PLAY_BUTTON = (378 << 16) | 140;
	/** A display-mode change to tell the server about once the lobby screen closes. */
	private static boolean windowDetailsPending;

	/**
	 * 9Lite: true when a game packet can be sent - the game socket is open, the
	 * outbound buffer has its ISAAC key (the login handshake is done), and the
	 * client is in a game state (loading 25, HD login load 28, or in the world 30),
	 * not on the title or login screen. The socket alone is not enough: the world
	 * list fetch and the login handshake share {@code Protocol.socket}, and the key
	 * stays set after a logout.
	 */
	public static boolean gameConnectionOpen() {
		return Protocol.socket != null && Protocol.outboundBuffer.hasKey()
			&& (client.gameState == 25 || client.gameState == 28 || client.gameState == 30);
	}

	/**
	 * 9Lite: a window-mode change while the 2009Scape lobby screen is open is held
	 * back instead of being sent at once. The server answers a changed window mode
	 * with the game frame (548 or 746), the default tabs and the info bars, which
	 * replaces the welcome pane 549 without the player ever pressing "Click Here To
	 * Play", and the game is never set up (Hitpoints 0/0, Run energy 0%, no player
	 * model, empty inventory). The held packet goes out with the play click, before
	 * the click itself, so the server knows the new mode when it handles that click
	 * and builds the game frame for it. Nothing is held when the lobby is not open.
	 */
	public static void sendWindowDetailsOrDefer() {
		if (Protocol.socket != null && InterfaceList.topLevelInterface == LOBBY_PANE) {
			windowDetailsPending = true;
			return;
		}
		sendWindowDetails();
	}

	@OriginalMember(owner = "client!ej", name = "i", descriptor = "(I)V")
	public static void sendWindowDetails() {
		windowDetailsPending = false;
		Protocol.outboundBuffer.p1isaac(ClientProt.WINDOW_STATUS);
		Protocol.outboundBuffer.p1(DisplayMode.getWindowMode());
		Protocol.outboundBuffer.p2(GameShell.canvasWidth);
		Protocol.outboundBuffer.p2(GameShell.canvasHeight);
		Protocol.outboundBuffer.p1(Preferences.antiAliasingMode);
	}

	/**
	 * Calls since the last idle packet was allowed out. The scene rebuild calls
	 * {@code ping(true)} at each of its steps - a dozen calls in a few
	 * milliseconds - and every one of them used to put a PING on the wire and
	 * flush the shared outbound buffer where it stood. Two things followed: the
	 * server logged "Skipping packet 93 because already received more than 10"
	 * for a second or two after every rebuild, and a flush taken in the middle of
	 * a packet being built sent those half-written bytes out behind the ping's
	 * id. At most one forced ping per {@link #PING_MIN_CALLS} calls now, and only
	 * when the buffer is empty, so a ping can neither pile up nor split a packet.
	 */
	private static int callsSincePing = 0;

	private static final int PING_MIN_CALLS = 10;

	/** When the last idle packet went out, in ms. The login and scene load call
	 * {@code ping(true)} from a tight loop, where a call count alone still lets
	 * several through in one server tick; this caps them in time as well. */
	private static long lastPingAt = 0L;

	private static final long PING_MIN_MS = 250L;

	@OriginalMember(owner = "client!ah", name = "a", descriptor = "(BZ)V")
	public static void ping(@OriginalArg(1) boolean force) {
		client.audioLoop();
		if (client.gameState != 30 && client.gameState != 25) {
			return;
		}
		Protocol.ticksSinceWrite++;
		callsSincePing++;
		if (!force) {
			if (Protocol.ticksSinceWrite < 50) {
				return;
			}
		} else if (callsSincePing < PING_MIN_CALLS || MonotonicClock.currentTimeMillis() - lastPingAt < PING_MIN_MS) {
			return;
		}
		if (LoginManager.pingFailed || Protocol.socket == null) {
			return;
		}
		if (Protocol.outboundBuffer.offset != 0) {
			// Another packet is half written. Leave the idle packet for a later
			// call - queueing it here is what made the pings arrive in bursts -
			// and keep the counters so the next call tries again.
			return;
		}
		Protocol.ticksSinceWrite = 0;
		callsSincePing = 0;
		lastPingAt = MonotonicClock.currentTimeMillis();
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println("Ping: " + lastPingAt + (force ? " forced" : " idle"));
		}
		Protocol.outboundBuffer.p1isaac(ClientProt.NO_TIMEOUT);
		try {
			Protocol.socket.write(Protocol.outboundBuffer.data, Protocol.outboundBuffer.offset);
			Protocol.outboundBuffer.offset = 0;
		} catch (@Pc(53) IOException ex) {
			LoginManager.pingFailed = true;
		}
		client.audioLoop();
	}

}
