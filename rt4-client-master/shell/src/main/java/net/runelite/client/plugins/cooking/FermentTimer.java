/*
 * 9Lite wine ferment infobox (not RuneLite code).
 *
 * RuneLite's FermentTimer: a jug of wine icon with the seconds left before the
 * wine ferments, turning red in the last three seconds and hiding when the
 * time is up. RuneLite starts it from the make-wine spot animation; 2009scape
 * sends no spot animation, so the cooking plugin starts it when a jug of
 * unfermented wine appears in the backpack. The 13.8 second duration and the
 * three-second warning match RuneLite's timer.
 */
package net.runelite.client.plugins.cooking;

import java.awt.Color;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import rt4.Sprite;

final class FermentTimer extends InfoBox {
	static final long FERMENT_MILLIS = 13_800L;
	/** RuneLite's Jug of wine item. */
	static final int WINE_ITEM = 1993;

	private long fermentAt;

	FermentTimer() {
		setTooltip("Wine ferment timer");
		setPriority(InfoBoxPriority.MED);
	}

	void reset() {
		reset(System.currentTimeMillis());
	}

	void reset(long now) {
		fermentAt = now + FERMENT_MILLIS;
	}

	int secondsAt(long now) {
		return (int) ((fermentAt - now) / 1000L);
	}

	boolean activeAt(long now) {
		return secondsAt(now) > 0;
	}

	String textAt(long now) {
		return Integer.toString(secondsAt(now));
	}

	Color colorAt(long now) {
		return secondsAt(now) <= 3 ? Color.RED : Color.WHITE;
	}

	@Override
	public Sprite getImage() {
		return CookingIcons.get(WINE_ITEM);
	}

	@Override
	public String getText() {
		return textAt(System.currentTimeMillis());
	}

	@Override
	public Color getTextColor() {
		return colorAt(System.currentTimeMillis());
	}

	@Override
	public boolean render() {
		return activeAt(System.currentTimeMillis());
	}

	@Override
	public String getName() {
		return "Wine ferment timer";
	}
}
