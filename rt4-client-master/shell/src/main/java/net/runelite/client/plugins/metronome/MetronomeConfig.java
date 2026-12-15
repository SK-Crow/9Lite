/*
 * 9Lite metronome config (not RuneLite code).
 *
 * RuneLite's metronome has three settings: the tick count, the tick volume and
 * the tock volume. The same keys, names, descriptions and defaults are used
 * here, so a config carried over from RuneLite reads the same.
 */
package net.runelite.client.plugins.metronome;

import net.runelite.api.SoundEffectVolume;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(MetronomeConfig.GROUP)
public interface MetronomeConfig extends Config
{
	String GROUP = "metronome";

	int VOLUME_MAX = SoundEffectVolume.HIGH;

	@ConfigItem(
		keyName = "tickCount",
		name = "Tick count",
		description = "Configures the tick on which a sound will be played.",
		position = 0
	)
	default int tickCount()
	{
		return 1;
	}

	@Range(max = VOLUME_MAX)
	@ConfigItem(
		keyName = "tickVolume",
		name = "Tick volume",
		description = "Configures the volume of the tick sound. A value of 0 will disable tick sounds.",
		position = 1
	)
	default int tickVolume()
	{
		return SoundEffectVolume.MEDIUM_HIGH;
	}

	@Range(max = VOLUME_MAX)
	@ConfigItem(
		keyName = "tockVolume",
		name = "Tock volume",
		description = "Configures the volume of the tock sound. A value of 0 will disable tock sounds.",
		position = 2
	)
	default int tockVolume()
	{
		return SoundEffectVolume.MUTED;
	}
}
