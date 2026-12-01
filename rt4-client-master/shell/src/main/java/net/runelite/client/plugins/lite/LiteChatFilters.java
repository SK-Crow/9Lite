/*
 * 9Lite chat gate (not RuneLite code).
 *
 * RuneLite's Chat Filter plugin decides whether a message is added to the chat
 * box at all: its client mixin checks the filters before the message reaches
 * the chat line buffer. RT4 adds its chat lines in rt4.Chat.add, so the client
 * asks this gate first - via LiteHooks.suppressChat - and the plugin registered
 * here answers. A filter that throws or is removed leaves the chat untouched.
 */
package net.runelite.client.plugins.lite;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class LiteChatFilters {
	/** A filter: return true to drop the message before the chat box sees it. */
	public interface Filter {
		boolean suppress(int type, String name, String message);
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

	/** Whether any filter wants this message dropped. Runs on the game thread. */
	public static boolean suppress(int type, String name, String message) {
		for (Filter filter : FILTERS) {
			try {
				if (filter.suppress(type, name, message)) {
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
}
