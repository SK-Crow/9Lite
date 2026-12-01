/*
 * 9Lite name lists (not RuneLite code).
 *
 * The matching RuneLite uses for the comma-separated tag lists in its config
 * panels (NPC indicators, player indicators and friends): values are split on
 * commas, trimmed, compared case-insensitively, and a single `*` matches any run
 * of characters between a prefix and a suffix. Kept in one place so every 9Lite
 * list of names behaves the same way.
 */
package net.runelite.client.plugins.lite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NameList {
	private NameList() {
	}

	/** Splits a config value into lower-case tags, dropping empty entries. */
	public static List<String> parse(String value) {
		final List<String> tags = new ArrayList<>();
		if (value == null) {
			return tags;
		}
		for (String part : value.split(",")) {
			final String tag = part.trim().toLowerCase(Locale.ROOT);
			if (!tag.isEmpty()) {
				tags.add(tag);
			}
		}
		return tags;
	}

	/** Whether {@code name} matches any tag in a list built by {@link #parse}. */
	public static boolean matchesAny(List<String> tags, String name) {
		if (name == null || name.isEmpty()) {
			return false;
		}
		final String lower = name.toLowerCase(Locale.ROOT);
		for (String tag : tags) {
			if (matches(tag, lower)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * RuneLite's single-wildcard rule: a tag matches when it is equal, or when it
	 * has a {@code *} and the name starts with what comes before it and ends with
	 * what comes after it.
	 */
	public static boolean matches(String tag, String name) {
		final int star = tag.indexOf('*');
		if (star < 0) {
			return tag.equals(name);
		}
		final String prefix = tag.substring(0, star);
		final String suffix = tag.substring(star + 1);
		return name.length() >= prefix.length() + suffix.length()
			&& name.startsWith(prefix) && name.endsWith(suffix);
	}
}
