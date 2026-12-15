/*
 * 9Lite chat gate (not RuneLite code).
 *
 * RuneLite's Chat Filter plugin checks a message before it reaches the chat
 * line buffer: it can drop the line or replace its text. RT4 adds its chat
 * lines in rt4.Chat.add, so the client asks this gate first - via
 * LiteHooks.filterChat - and the plugin registered here answers. A filter that
 * throws or is removed leaves the chat untouched.
 */
package net.runelite.client.plugins.lite;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class LiteChatFilters {
	/** A filter: return null to drop the message, or its replacement text. */
	public interface Filter {
		String filter(int type, String name, String message);

		/** Whether a repeated player chat line is blocked. */
		default boolean repeated(int type, String name, String message) {
			return false;
		}

		/** New text for the previous line if this duplicate is collapsed, else null. */
		default String collapse(int previousType, int type, String name, String message,
			String previousName, String previousMessage) {
			return null;
		}
	}

	private static final Set<Filter> FILTERS = new CopyOnWriteArraySet<>();

	private LiteChatFilters() {
	}

	public static void add(Filter filter) {
		FILTERS.add(filter);
	}

	public static void remove(Filter filter) {
		FILTERS.remove(filter);
	}

	/** The filtered text, or null when a filter drops the message. Game thread. */
	public static String filter(int type, String name, String message) {
		String text = message == null ? "" : message;
		for (Filter filter : FILTERS) {
			try {
				final String result = filter.filter(type, name, text);
				if (result == null) {
					return null;
				}
				text = result;
			} catch (RuntimeException ex) {
				FILTERS.remove(filter);
				System.err.println("Chat filter " + filter.getClass().getSimpleName()
					+ " stopped filtering: " + ex);
			}
		}
		return text;
	}

	/** Whether a filter blocks this repeated player chat line. Game thread. */
	public static boolean repeated(int type, String name, String message) {
		for (Filter filter : FILTERS) {
			try {
				if (filter.repeated(type, name, message)) {
					return true;
				}
			} catch (RuntimeException ex) {
				FILTERS.remove(filter);
				System.err.println("Chat filter " + filter.getClass().getSimpleName()
					+ " stopped filtering: " + ex);
			}
		}
		return false;
	}

	/** The new text for the previous line if this duplicate is collapsed. */
	public static String collapse(int previousType, int type, String name, String message,
		String previousName, String previousMessage) {
		for (Filter filter : FILTERS) {
			try {
				final String updated = filter.collapse(previousType, type, name, message,
					previousName, previousMessage);
				if (updated != null) {
					return updated;
				}
			} catch (RuntimeException ex) {
				FILTERS.remove(filter);
				System.err.println("Chat filter " + filter.getClass().getSimpleName()
					+ " stopped filtering: " + ex);
			}
		}
		return null;
	}
}
