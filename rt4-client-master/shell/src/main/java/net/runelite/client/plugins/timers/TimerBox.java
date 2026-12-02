/*
 * 9Lite timer infobox (not RuneLite code).
 *
 * RuneLite's TimerTimer: the potion's own icon with the time left on it as
 * m:ss, painted from a snap timer that RuneLite drives off game ticks. This is
 * that box; the ticks come from the plugin's GameTick handler, counted down from
 * the duration the server starts the effect with.
 */
package net.runelite.client.plugins.timers;

import java.awt.Color;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import rt4.Sprite;

final class TimerBox extends InfoBox
{
	/** One game tick is 600 ms, so this is the seconds left, rounded up. */
	private static final int MS_PER_TICK = 600;

	private final String name;
	private final int itemId;
	private int ticksRemaining;

	TimerBox(String name, int itemId)
	{
		this.name = name;
		this.itemId = itemId;
		setTooltip(name);
		setPriority(InfoBoxPriority.MED);
	}

	String name()
	{
		return name;
	}

	int itemId()
	{
		return itemId;
	}

	void start(int ticks)
	{
		ticksRemaining = ticks;
	}

	void setRemaining(int ticks)
	{
		ticksRemaining = Math.min(ticksRemaining, ticks);
	}

	/** One game tick passes; true while there is still time on the potion. */
	boolean tick()
	{
		if (ticksRemaining > 0)
		{
			ticksRemaining--;
		}
		return ticksRemaining > 0;
	}

	boolean running()
	{
		return ticksRemaining > 0;
	}

	void stop()
	{
		ticksRemaining = 0;
	}

	@Override
	public Sprite getImage()
	{
		return TimerIcons.get(itemId);
	}

	@Override
	public String getText()
	{
		final int seconds = (ticksRemaining * MS_PER_TICK + 999) / 1000;
		return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}

	@Override
	public Color getTextColor()
	{
		// RuneLite reddens a timer's last few seconds; five is its own threshold
		// for the boxes it turns red at all.
		return (ticksRemaining * MS_PER_TICK) <= 5000 ? Color.RED : Color.WHITE;
	}

	@Override
	public boolean render()
	{
		return running();
	}

	@Override
	public String getName()
	{
		return name;
	}
}
