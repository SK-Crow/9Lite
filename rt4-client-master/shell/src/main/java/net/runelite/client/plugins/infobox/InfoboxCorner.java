/*
 * 9Lite infobox corner (not RuneLite code).
 *
 * RuneLite's infobox overlay is an OverlayPanel at its own position, which the
 * player can drag anywhere and which is not remembered between runs. This build
 * has one game view and four corners the client's furniture leaves clear, so an
 * infobox column snaps to the nearest of them and the choice is remembered in
 * the config, the way RuneLite remembers a panel's corner elsewhere.
 */
package net.runelite.client.plugins.infobox;

public enum InfoboxCorner {
	TOP_LEFT,
	TOP_RIGHT,
	BOTTOM_LEFT,
	BOTTOM_RIGHT;

	/** The corner a stored value names, or null for anything else. */
	public static InfoboxCorner parse(String value) {
		if (value == null) {
			return null;
		}
		for (InfoboxCorner corner : values()) {
			if (corner.name().equalsIgnoreCase(value.trim())) {
				return corner;
			}
		}
		return null;
	}

	public boolean isTop() {
		return this == TOP_LEFT || this == TOP_RIGHT;
	}

	public boolean isLeft() {
		return this == TOP_LEFT || this == BOTTOM_LEFT;
	}
}
