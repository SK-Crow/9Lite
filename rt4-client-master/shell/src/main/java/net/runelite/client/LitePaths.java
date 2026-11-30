/*
 * 9Lite paths (not RuneLite code). Replaces RuneLite.RUNELITE_DIR and
 * RuneLite.PLUGIN_DATA for the vendored Plugin base class.
 */
package net.runelite.client;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class LitePaths {
	public static final Path DATA_DIR = Paths.get(System.getProperty("user.home"), ".9lite");
	public static final Path PLUGIN_DATA = DATA_DIR.resolve("plugin-data");

	private LitePaths() {
	}
}
