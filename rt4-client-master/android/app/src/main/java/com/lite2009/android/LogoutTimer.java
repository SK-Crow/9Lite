package com.lite2009.android;

import android.util.Log;

/**
 * 2009Lite Android partial port of the desktop Logout Timer plugin.
 *
 * <p>The desktop plugin shows how long the client has until it logs out for
 * being idle, and restarts the clock when the mouse moves or a key is held.
 * On Android the touch screen takes the place of the mouse, so any touch on the
 * app ({@link MainActivity#dispatchTouchEvent}) or any hardware key down
 * ({@link MainActivity#dispatchKeyEvent}) restarts the clock. The countdown is
 * shown in the game's top-left status pill (see {@link StatusHud}), for the
 * last minute of the idle period or all the time when "Always show logout
 * timer" is on, as the desktop setting does.</p>
 *
 * <p>Enabled by the sidebar "Logout timer" switch (saved as logoutTimer,
 * default off like desktop); "Idle timeout" slider 1 to 30 minutes (saved as
 * logoutTimerMinutes, default 5 minutes like desktop); "Always show logout
 * timer" switch (saved as logoutTimerAlwaysShow, default off). The clock is
 * this app's own count of idle touch/key time; the client's idle logout is not
 * changed by it.</p>
 */
final class LogoutTimer {
	private static final String TAG = "2009Lite";
	/** Desktop RuneLite warning colour point: the time turns red at 15 seconds. */
	static final int WARNING_SECONDS = 15;
	/** Without "Always show", the countdown only shows in the last minute. */
	private static final int SHOW_LAST_SECONDS = 60;
	private static final int MIN_MINUTES = 1;
	private static final int MAX_MINUTES = 30;

	private static volatile boolean enabled;
	private static volatile boolean alwaysShow;
	private static volatile int timeoutSeconds = 300;
	/** Main-thread state. */
	private static boolean seeded;
	private static long lastActivityMillis;
	private static int shownSeconds = -1;
	private static boolean loggedShown;
	private static boolean loggedWarning;

	private LogoutTimer() {
	}

	static void setEnabled(boolean value) {
		if (value != enabled) {
			reset();
		}
		enabled = value;
	}

	static boolean isEnabled() {
		return enabled;
	}

	static void setAlwaysShow(boolean value) {
		if (value != alwaysShow) {
			reset();
		}
		alwaysShow = value;
	}

	static boolean isAlwaysShow() {
		return alwaysShow;
	}

	static void setTimeoutMinutes(int minutes) {
		int clamped = Math.max(MIN_MINUTES, Math.min(MAX_MINUTES, minutes));
		if (clamped * 60 != timeoutSeconds) {
			timeoutSeconds = clamped * 60;
			reset();
		}
	}

	static int getTimeoutMinutes() {
		return timeoutSeconds / 60;
	}

	static int getTimeoutSeconds() {
		return timeoutSeconds;
	}

	private static void reset() {
		seeded = false;
		lastActivityMillis = 0L;
		shownSeconds = -1;
		loggedShown = false;
		loggedWarning = false;
	}

	/** Any touch or key down on the app restarts the idle clock (main thread). */
	static void noteActivity() {
		if (enabled && seeded) {
			lastActivityMillis = System.currentTimeMillis();
		}
	}

	/**
	 * Called once a second on the main thread from the status pill loop. Returns
	 * the seconds left when the countdown should show, or -1 when it is hidden.
	 */
	static int update(boolean loggedIn) {
		if (!enabled || !loggedIn) {
			reset();
			return -1;
		}
		final long now = System.currentTimeMillis();
		if (!seeded) {
			seeded = true;
			lastActivityMillis = now;
		}
		final long remainingMillis = timeoutSeconds * 1000L - (now - lastActivityMillis);
		final int seconds = remainingMillis <= 0L ? 0 : (int) ((remainingMillis + 999L) / 1000L);
		int show = -1;
		if (seconds > 0 && (alwaysShow || seconds <= SHOW_LAST_SECONDS)) {
			show = seconds;
		}
		shownSeconds = show;
		if (show >= 0 && !loggedShown) {
			loggedShown = true;
			loggedWarning = show <= WARNING_SECONDS;
			Log.i(TAG, "Logout timer: showing \"" + label(show) + "\" (idle timeout " + timeoutSeconds + "s)");
		} else if (show < 0 && loggedShown) {
			loggedShown = false;
			loggedWarning = false;
			Log.i(TAG, "Logout timer: hidden");
		} else if (show >= 0 && !loggedWarning && show <= WARNING_SECONDS) {
			loggedWarning = true;
			Log.i(TAG, "Logout timer: warning colour, " + show + "s left");
		}
		return show;
	}

	/** True while the shown countdown is in its last 15 seconds (desktop warning colour). */
	static boolean isWarning() {
		return shownSeconds >= 0 && shownSeconds <= WARNING_SECONDS;
	}

	static String label(int seconds) {
		return "Logout in " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}
}
