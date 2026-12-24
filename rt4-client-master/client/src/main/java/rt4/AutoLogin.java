package rt4;

/**
 * 9Lite: the account plugin's side of the login screen.
 *
 * <p>RT4's login screen is a cache interface (744) whose scripts draw the
 * fields, and the typed name and password are not kept anywhere this client
 * can write to, so "filled in for you" means the login is sent instead: this
 * class asks the shell for the saved account and calls
 * {@link LoginManager#startLogin}, which is the exact call the screen's own
 * Log In button makes through the {@code directlogin} script opcode. The player
 * lands on the world select screen with the account already logged in, and one
 * click still starts the game.</p>
 *
 * <p>It fires once per visit to the screen. A failed login leaves the screen
 * showing with its error, and nothing is retried, so a wrong stored password
 * cannot hammer the server; leaving the world (a logout) arms it again.</p>
 */
public final class AutoLogin {
	/** The screen's own Log In button and username label, by their text. */
	private static final JagString LOG_IN = JagString.parse("Log In");
	private static final JagString USERNAME = JagString.parse("Username:");

	/** How long to wait between two attempts, whatever else happens. */
	private static final long RETRY_MILLIS = 10000L;

	/** Whether a login has already been sent since the last time the world was left. */
	private static boolean attempted;
	/** Whether the player has been in the world since the last attempt. */
	private static boolean inWorld;
	/** When the last attempt was sent, to keep a failure from flooding the server. */
	private static long lastAttempt;

	private AutoLogin() {
	}

	/**
	 * Called once per frame while the login screens are drawn. Does nothing
	 * unless the "Please Log In" screen is up, the client is at the login state
	 * the scripts use, and the shell knows an account.
	 */
	/**
	 * Told every state change by the shell. Only the world matters here: this
	 * class is never called while the player is in it, so a logout cannot be
	 * seen from the login screen's own tick.
	 */
	public static void gameStateChanged(int state) {
		if (state == 30) {
			inWorld = true;
		}
	}

	public static void check() {
		// Step 521: the bot signs in from its own account file, never from the
		// account the owner's client remembers.
		if (LiteBotHooks.isBot()) {
			return;
		}
		if (inWorld) {
			// A logout, or the world was left some other way: the next visit to
			// the login screen may log in again. Nothing else arms it, because a
			// login the server refuses leaves the screen up and must not be
			// repeated - measured, a loop here sent one login a second at a
			// server that was answering with "invalid username or password".
			inWorld = false;
			attempted = false;
		}
		if (client.gameState != 10 || attempted) {
			return;
		}
		if (!loginScreenShowing()) {
			return;
		}
		if (System.currentTimeMillis() - lastAttempt < RETRY_MILLIS) {
			return;
		}
		// The same guards the cache's directlogin opcode uses: a login is only
		// sent between steps, never in the middle of another one.
		if (LoginManager.step != 0 || LoginManager.hopStep != 0
			|| CreateManager.step != 0 || WorldList.step != 0) {
			return;
		}
		final LiteHooks.Account account = LiteHooks.rememberedAccount();
		if (account == null) {
			return;
		}
		attempted = true;
		lastAttempt = System.currentTimeMillis();
		if (Boolean.getBoolean("9lite.debugLogin")) {
			System.out.println("AutoLogin: sending the saved account " + account.username);
		}
		LoginManager.startLogin(JagString.parse(account.username), JagString.parse(account.password), 0);
	}

	/**
	 * Whether the "Please Log In" screen is the one on show. The title screen,
	 * the log in screen and the main menu are all interface 744, and its scripts
	 * show and hide their parts, so the screen is told by its own two labels
	 * being visible at once.
	 */
	private static boolean loginScreenShowing() {
		final Component[] children = InterfaceList.components[LoginManager.loginScreenId];
		if (children == null) {
			return false;
		}
		boolean button = false;
		boolean label = false;
		for (Component child : children) {
			if (child == null || child.text == null || !ChatInput.isVisible(child)) {
				continue;
			}
			final String text = child.text.toString();
			if (text.equals(LOG_IN.toString())) {
				button = true;
			} else if (text.equals(USERNAME.toString())) {
				label = true;
			}
		}
		return button && label;
	}
}
