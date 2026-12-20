/*
 * 9Lite chat timestamp gate (not RuneLite code).
 *
 * RuneLite's Timestamp plugin answers the chatMessageBuilding script callback
 * with a timestamp string for each chat line. RT4 has no such script callback,
 * so the client stores each line's epoch time in rt4.Chat and asks this gate
 * for the prefix when the chatbox script reads the line. The plugin registered
 * here answers; when no plugin is registered the chat is untouched.
 */
package net.runelite.client.plugins.lite;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class LiteChatTimestamps {
	/** A formatter: the prefix for one chat line, or null/empty for none. */
	public interface Formatter {
		String prefix(int type, String name, String message, long epochSeconds);
	}

	private static final Set<Formatter> FORMATTERS = new CopyOnWriteArraySet<>();

	private LiteChatTimestamps() {
	}

	public static void add(Formatter formatter) {
		FORMATTERS.add(formatter);
	}

	public static void remove(Formatter formatter) {
		FORMATTERS.remove(formatter);
	}

	/** The timestamp prefix for a chat line, or null when none is active. Game thread. */
	public static String prefix(int type, String name, String message, long epochSeconds) {
		for (Formatter formatter : FORMATTERS) {
			try {
				final String result = formatter.prefix(type, name,
					message == null ? "" : message, epochSeconds);
				if (result != null && !result.isEmpty()) {
					return result;
				}
			} catch (RuntimeException ex) {
				FORMATTERS.remove(formatter);
				System.err.println("Chat timestamp formatter " + formatter.getClass().getSimpleName()
					+ " stopped formatting: " + ex);
			}
		}
		return null;
	}
}
