package com.lite2009.android;

import android.util.Log;

import rt4.LiteHooks;

/**
 * Android port of the desktop Account plugin.
 *
 * <p>When "Remember account" is on, the username and password sent from the
 * login screen are saved in files/config.json (plain text, inside the app's
 * private data folder). While the "Please Log In" screen is up,
 * {@link rt4.AutoLogin} asks for the saved pair through
 * {@link LiteHooks.Listener#rememberedAccount()} and sends the login itself,
 * so the player only taps Log In on the title menu and needs no typing.</p>
 */
final class Account {
	private static final String TAG = "2009Lite";

	private static volatile boolean remember = true;

	private Account() {
	}

	static void setRemember(boolean value) {
		remember = value;
	}

	static boolean isRemember() {
		return remember;
	}

	/** The saved login name, or an empty string. */
	static String savedUsername() {
		final String user = AppConfig.getString("accountUsername", "");
		return user == null ? "" : user.trim();
	}

	private static String savedPassword() {
		final String password = AppConfig.getString("accountPassword", "");
		return password == null ? "" : password;
	}

	/** Saves a login pair from the sidebar's account dialog. */
	static synchronized void save(String username, String password) {
		final String user = username == null ? "" : username.trim();
		final String pass = password == null ? "" : password;
		if (user.equals(AppConfig.getString("accountUsername", ""))
				&& pass.equals(AppConfig.getString("accountPassword", ""))) {
			return;
		}
		AppConfig.putString("accountUsername", user);
		AppConfig.putString("accountPassword", pass);
		if (!user.isEmpty()) {
			Log.i(TAG, "Account: saved login name " + user);
		}
	}

	/**
	 * Called by {@code LoginManager.startLogin} before anything is sent: keeps
	 * the login pair when "Remember account" is on.
	 */
	static synchronized void loginAttempted(String username, String password) {
		if (!remember || username == null || password == null) {
			return;
		}
		final String user = username.trim();
		if (user.isEmpty() || password.isEmpty()) {
			return;
		}
		save(user, password);
	}

	/** The account for {@code rt4.AutoLogin}, or null when off or incomplete. */
	static LiteHooks.Account rememberedAccount() {
		if (!remember) {
			return null;
		}
		final String user = savedUsername();
		final String password = savedPassword();
		if (user.isEmpty() || password.isEmpty()) {
			return null;
		}
		return new LiteHooks.Account(user, password);
	}

	/** Removes the saved login name and password. */
	static synchronized void forget() {
		if (savedUsername().isEmpty() && savedPassword().isEmpty()) {
			return;
		}
		AppConfig.putString("accountUsername", "");
		AppConfig.putString("accountPassword", "");
		Log.i(TAG, "Account: forgot the saved account");
	}
}
