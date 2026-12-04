/*
 * 9Lite metronome plugin (not RuneLite code).
 *
 * RuneLite's metronome plays a short tick sound at the start of every game tick,
 * so a player can time actions to the server's 600 ms rhythm. It has no visual
 * output at all, which is why it was the last item of the quality-of-life pack.
 *
 * The sound is generated here rather than shipped: a 40 ms 1 kHz sine with a
 * 3 ms fade-in and a fast decay, written as 16-bit mono PCM at 22.05 kHz. That
 * keeps the plugin free of any audio asset, which matters because RuneLite's own
 * tick sound is theirs and the app's asset audit has to stay clean.
 *
 * Playback goes through `javax.sound.sampled` on a daemon thread, one tick at a
 * time: if a tick is still being written when the next one arrives it is
 * skipped, so a slow device can never build a queue of stale clicks. A machine
 * with no audio device (this headless container, for one) logs a single line and
 * then stays quiet instead of retrying 1.6 times a second.
 */
package net.runelite.client.plugins.metronome;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Metronome",
	description = "Plays a tick sound every game tick",
	tags = {"metronome", "tick", "timing", "sound", "audio"},
	configName = MetronomeConfig.GROUP
)
public final class MetronomePlugin extends Plugin
{
	/** 22.05 kHz mono 16-bit is plenty for a click and is always supported. */
	private static final float SAMPLE_RATE = 22050f;
	private static final int TICK_MILLIS = 40;
	private static final double TICK_HZ = 1000.0;
	private static final double FADE_IN_SECONDS = 0.003;
	private static final double DECAY_SECONDS = 0.012;
	/** Keep the click below full scale so it does not clip on small speakers. */
	private static final double PEAK = 0.9;

	private final ConfigManager configManager;
	private final AtomicBoolean playing = new AtomicBoolean();

	private ExecutorService player;
	private SourceDataLine line;
	private boolean unavailable;

	public MetronomePlugin(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		player = Executors.newSingleThreadExecutor(runnable ->
		{
			Thread thread = new Thread(runnable, "9lite-metronome");
			thread.setDaemon(true);
			return thread;
		});
		unavailable = false;
		System.out.println("Metronome: a tick every game tick, volume "
			+ configManager.getConfig(MetronomeConfig.class).metronomeVolume());
	}

	@Override
	public void shutDown()
	{
		if (player != null)
		{
			player.shutdownNow();
			player = null;
		}
		if (line != null)
		{
			line.stop();
			line.close();
			line = null;
		}
		playing.set(false);
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (unavailable || player == null)
		{
			return;
		}
		final int volume = configManager.getConfig(MetronomeConfig.class).metronomeVolume();
		if (volume <= 0)
		{
			return;
		}
		// One tick at a time: a device that cannot keep up drops the tick rather
		// than playing it late.
		if (!playing.compareAndSet(false, true))
		{
			return;
		}
		final byte[] pcm = tickPcm(volume);
		player.execute(() ->
		{
			try
			{
				if (line == null && !openLine(pcm.length))
				{
					return;
				}
				line.write(pcm, 0, pcm.length);
			}
			finally
			{
				playing.set(false);
			}
		});
	}

	private boolean openLine(int bytes)
	{
		final AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
		try
		{
			final SourceDataLine opened = AudioSystem.getSourceDataLine(format);
			opened.open(format, bytes * 4);
			opened.start();
			line = opened;
			return true;
		}
		catch (LineUnavailableException | IllegalArgumentException ex)
		{
			unavailable = true;
			System.out.println("Metronome: no audio device (" + ex.getMessage() + "), ticks are silent");
			return false;
		}
	}

	/**
	 * The click, as 16-bit little-endian mono PCM at {@link #SAMPLE_RATE}.
	 * Package-private so the tone can be checked without a sound device.
	 */
	static byte[] tickPcm(int volume)
	{
		final int samples = (int) (SAMPLE_RATE * TICK_MILLIS / 1000);
		final byte[] pcm = new byte[samples * 2];
		final double amplitude = PEAK * Math.max(0, Math.min(100, volume)) / 100.0;
		for (int i = 0; i < samples; i++)
		{
			final double seconds = i / (double) SAMPLE_RATE;
			final double fadeIn = Math.min(1.0, seconds / FADE_IN_SECONDS);
			final double decay = Math.exp(-seconds / DECAY_SECONDS);
			final double value = Math.sin(2 * Math.PI * TICK_HZ * seconds) * fadeIn * decay * amplitude;
			final int sample = (int) Math.round(value * Short.MAX_VALUE);
			pcm[i * 2] = (byte) (sample & 0xFF);
			pcm[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
		}
		return pcm;
	}
}
