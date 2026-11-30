package com.formdev.flatlaf.ui;

import java.awt.Window;

/**
 * 9Lite shim for a class that only exists in RuneLite's FlatLaf fork.
 *
 * <p>RuneLite's fork bundles a native helper to keep the game window inside the
 * screen on Windows. The shell uses stock FlatLaf, so this shim reports the
 * helper as unavailable and does nothing. The vendored {@code ContainableFrame}
 * already guards both calls with {@link #isLoaded()}.</p>
 */
public final class FlatNativeWindowsLibrary {
	private static final boolean LOADED = false;

	private FlatNativeWindowsLibrary() {
	}

	public static boolean isLoaded() {
		return LOADED;
	}

	public static void setContainInScreen(Window window, boolean contain) {
	}
}
