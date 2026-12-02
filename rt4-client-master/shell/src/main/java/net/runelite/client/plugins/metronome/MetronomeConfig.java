/*
 * 9Lite metronome config (not RuneLite code).
 *
 * RuneLite's metronome offers one setting, the volume of the tick it plays; the
 * same key, name and default are used here.
 */
package net.runelite.client.plugins.metronome;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(MetronomeConfig.GROUP)
public interface MetronomeConfig extends Config
{
	String GROUP = "metronome";

	@Range(min = 0, max = 100)
	@ConfigItem(
		position = 1,
		keyName = "metronomeVolume",
		name = "Metronome volume",
		description = "Volume of the tick played at the start of every game tick. 0 is silent."
	)
	default int metronomeVolume()
	{
		return 50;
	}
}
