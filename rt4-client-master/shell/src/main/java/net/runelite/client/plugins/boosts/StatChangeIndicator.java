/*
 * 9Lite stat change infobox (not RuneLite code).
 *
 * RuneLite's StatChangeIndicator: one box for the next boost decay and one for
 * the next restoration from a drain, each a two digit countdown in game ticks
 * that turns red under ten. The boxes use RuneLite's own buffed.png and
 * debuffed.png through BoostImages (step 666).
 */
package net.runelite.client.plugins.boosts;

import java.awt.Color;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import rt4.Sprite;

final class StatChangeIndicator extends InfoBox {
	private static final Color URGENT_COLOR = new Color(238, 51, 51).brighter();

	/** True for the restoration from a drain, false for the decay of a boost. */
	private final boolean up;
	private final BoostsPlugin plugin;

	StatChangeIndicator(boolean up, BoostsPlugin plugin) {
		this.up = up;
		this.plugin = plugin;
		setTooltip(up ? "Next debuff change" : "Next buff change");
		setPriority(InfoBoxPriority.MED);
	}

	private int ticks() {
		return up ? plugin.changeUpTicks() : plugin.changeDownTicks();
	}

	@Override
	public Sprite getImage() {
		return up ? BoostImages.debuffed() : BoostImages.buffed();
	}

	@Override
	public String getText() {
		final int ticks = ticks();
		return ticks < 0 ? "" : String.format("%02d", ticks);
	}

	@Override
	public Color getTextColor() {
		return ticks() < 10 ? URGENT_COLOR : Color.WHITE;
	}

	@Override
	public boolean render() {
		return plugin.config().displayInfoboxes() && ticks() >= 0;
	}

	@Override
	public String getName() {
		return up ? "Debuff timer" : "Buff timer";
	}
}
