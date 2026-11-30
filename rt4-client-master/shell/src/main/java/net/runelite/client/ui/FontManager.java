package net.runelite.client.ui;

import java.awt.Font;

/**
 * 9Lite font provider.
 *
 * <p>RuneLite's FontManager loads {@code runescape.ttf}, {@code
 * runescape_bold.ttf} and {@code runescape_small.ttf}. Those files are
 * Jagex-derived artwork and are not licensed for redistribution, so they are
 * not copied. This replacement uses the platform sans-serif font until the
 * shell gets its own licensed font. The getter names match what the vendored
 * UI classes expect.</p>
 *
 * <p>The sizes are one step below RuneLite's nominal 16 px because the two
 * designs do not share a cap height: the RuneScape fonts are pixel fonts with
 * roughly 7 px tall capitals at size 16, while the platform sans-serif at 16 px
 * draws 11 px capitals, which made every panel's text look larger than
 * RuneLite's. 11 px sans-serif gives 8 px capitals, matching RuneLite's small
 * text, and 15 px gives 11 px capitals for titles and bold labels.</p>
 */
public final class FontManager {
	private static final Font DEFAULT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
	private static final Font DEFAULT_BOLD_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	private static final Font SMALL_FONT = DEFAULT_FONT.deriveFont(11.0F);

	private FontManager() {
	}

	public static Font getDefaultFont() {
		return DEFAULT_FONT;
	}

	public static Font getDefaultBoldFont() {
		return DEFAULT_BOLD_FONT;
	}

	public static Font getRunescapeFont() {
		return DEFAULT_FONT;
	}

	public static Font getRunescapeBoldFont() {
		return DEFAULT_BOLD_FONT;
	}

	public static Font getRunescapeSmallFont() {
		return SMALL_FONT;
	}

	public static Font getFallbackFont(String family, int style, int size) {
		return new Font(family, style, size);
	}
}
