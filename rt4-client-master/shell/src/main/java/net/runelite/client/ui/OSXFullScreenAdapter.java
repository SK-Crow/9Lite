package net.runelite.client.ui;

/**
 * 9Lite replacement for RuneLite's macOS full-screen adapter.
 *
 * <p>RuneLite's version compiles against Apple's {@code com.apple.eawt} classes,
 * which only exist in Apple's JDK. This build targets Linux and uses the JDK
 * full-screen fallback in {@link ContainableFrame}, so the adapter is a no-op
 * until a macOS build is set up.</p>
 */
final class OSXFullScreenAdapter {
	private OSXFullScreenAdapter() {
	}

	static void install(ContainableFrame frame) {
	}
}
