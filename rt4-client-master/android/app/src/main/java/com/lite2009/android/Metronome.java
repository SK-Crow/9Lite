package com.lite2009.android;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 2009Lite Android partial port of the desktop Metronome plugin.
 *
 * <p>On each game tick from {@code LiteHooks.Listener.gameTick()} it counts
 * ticks and plays a short generated tick sound every "Metronome tick count"
 * ticks. The sound is a 40 ms 1 kHz sine with a fade-in and decay, 16-bit mono
 * PCM at 22.05 kHz, generated here so no audio asset is shipped. The tick
 * volume is the desktop default (medium high); the tock is muted, as on
 * desktop. The tock volume setting is not exposed yet.</p>
 *
 * <p>Enabled by the sidebar "Metronome" switch (saved as metronome, default off);
 * "Metronome tick count" slider is 1 to 10 ticks (saved as metronomeTickCount,
 * default 1).</p>
 */
final class Metronome {
	private static final String TAG = "2009Lite";
	private static final float SAMPLE_RATE = 22050f;
	private static final int TICK_MILLIS = 40;
	private static final double TICK_HZ = 1000.0;
	private static final double FADE_IN_SECONDS = 0.003;
	private static final double DECAY_SECONDS = 0.012;
	private static final double PEAK = 0.9;
	/** Desktop default tick volume: SoundEffectVolume.MEDIUM_HIGH. */
	private static final int TICK_VOLUME = 96;

	private static final ExecutorService player = Executors.newSingleThreadExecutor(runnable -> {
		final Thread thread = new Thread(runnable, "9lite-metronome");
		thread.setDaemon(true);
		return thread;
	});
	private static final AtomicBoolean playing = new AtomicBoolean();
	/** Game-thread state. */
	private static volatile boolean enabled;
	private static volatile int tickCount = 1;
	private static int tickCounter;
	private static boolean logged;
	private static boolean unavailable;
	/** Playback-thread state. */
	private static AudioTrack track;

	private Metronome() {
	}

	static void setEnabled(boolean value) {
		if (value != enabled) {
			tickCounter = 0;
			logged = false;
		}
		enabled = value;
	}

	static boolean isEnabled() {
		return enabled;
	}

	static void setTickCount(int value) {
		final int clamped = Math.max(1, Math.min(10, value));
		if (clamped != tickCount) {
			tickCount = clamped;
			tickCounter = 0;
			logged = false;
		}
	}

	static int getTickCount() {
		return tickCount;
	}

	/** Called on the game thread from {@code LiteHooks.Listener.gameTick()}. */
	static void onGameTick() {
		if (!enabled || unavailable) {
			return;
		}
		tickCounter++;
		if (tickCounter % tickCount != 0) {
			return;
		}
		if (!playing.compareAndSet(false, true)) {
			return;
		}
		player.execute(() -> {
			try {
				playTick();
				if (!logged) {
					logged = true;
					Log.i(TAG, "Metronome: tick sound played, every " + tickCount + " tick(s)");
				}
			} catch (Throwable ex) {
				unavailable = true;
				Log.w(TAG, "Metronome: audio unavailable (" + ex.getMessage() + "), ticks are silent");
			} finally {
				playing.set(false);
			}
		});
	}

	private static void playTick() {
		final byte[] pcm = tickPcm();
		if (track == null) {
			final int minBuffer = AudioTrack.getMinBufferSize((int) SAMPLE_RATE,
					AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
			final int bufferSize = Math.max(pcm.length, minBuffer);
			track = new AudioTrack.Builder()
					.setAudioAttributes(new AudioAttributes.Builder()
							.setUsage(AudioAttributes.USAGE_GAME)
							.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
							.build())
					.setAudioFormat(new AudioFormat.Builder()
							.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
							.setSampleRate((int) SAMPLE_RATE)
							.setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
							.build())
					.setBufferSizeInBytes(bufferSize)
					.setTransferMode(AudioTrack.MODE_STATIC)
					.build();
			track.write(pcm, 0, pcm.length);
		} else {
			track.stop();
			track.reloadStaticData();
		}
		track.play();
	}

	/** 40 ms 1 kHz sine with a 3 ms fade-in and fast decay, 16-bit mono PCM. */
	private static byte[] tickPcm() {
		final int samples = (int) (SAMPLE_RATE * TICK_MILLIS / 1000);
		final byte[] pcm = new byte[samples * 2];
		final double amplitude = PEAK * Math.max(0, Math.min(127, TICK_VOLUME)) / 127.0;
		for (int i = 0; i < samples; i++) {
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
