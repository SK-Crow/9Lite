/*
 * 9Lite boss respawn infobox (not RuneLite code).
 *
 * RuneLite's RespawnTimer is a Timer infobox: the boss icon, the time left as
 * m:ss, a tooltip with the boss name, and the text turning red for the last
 * 10% of the wait. This is that box, measured against wall clock time from the
 * tick the boss was seen to despawn, as RuneLite's Timer does from its own
 * creation time.
 */
package net.runelite.client.plugins.bosstimer;

import java.awt.Color;
import java.util.Locale;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import rt4.Sprite;

public final class RespawnTimerBox extends InfoBox {
	/** One game tick is 600 ms. */
	static final long TICK_MILLIS = 600L;

	private final BossData.Boss boss;
	private final long startMillis;
	private final long durationMillis;
	private final long endMillis;

	public RespawnTimerBox(BossData.Boss boss, long startMillis) {
		this.boss = boss;
		this.startMillis = startMillis;
		this.durationMillis = boss.respawnTicks * TICK_MILLIS;
		this.endMillis = startMillis + durationMillis;
		setTooltip(boss.name);
		setPriority(InfoBoxPriority.MED);
	}

	public BossData.Boss getBoss() {
		return boss;
	}

	/** Whether the countdown has run out at {@code now}. */
	public boolean expiredAt(long now) {
		return now >= endMillis;
	}

	public boolean expired() {
		return expiredAt(System.currentTimeMillis());
	}

	/** RuneLite Timer#getText: floor seconds, m:ss. */
	public String textAt(long now) {
		final long remaining = Math.max(0L, endMillis - now);
		final int seconds = (int) (remaining / 1000L);
		final int minutes = (seconds % 3600) / 60;
		final int secs = seconds % 60;
		return String.format(Locale.US, "%d:%02d", minutes, secs);
	}

	/** RuneLite Timer#getTextColor: red for the last 10% of the wait. */
	public Color colorAt(long now) {
		final long remaining = Math.max(0L, endMillis - now);
		if (remaining / 1000L < durationMillis / 1000L * 0.10) {
			return Color.RED.brighter();
		}
		return Color.WHITE;
	}

	public long startMillis() {
		return startMillis;
	}

	@Override
	public Sprite getImage() {
		return BossIcons.get(boss.iconItemId);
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
		return !expired();
	}

	@Override
	public String getName() {
		return boss.name;
	}
}
