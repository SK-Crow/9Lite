package rt4;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * 2009Lite Android audio channel: the desktop AudioChannel/JavaAudioChannel
 * logic, writing 16-bit PCM through android.media.AudioTrack (usage GAME).
 *
 * <p>Same mixing model as the desktop client: a channel has one PcmStream,
 * loop() is driven by AudioThread every 10 ms, and 256-sample blocks are
 * queued to the device while the queue is below the target buffer size. The
 * queue fill is measured from AudioTrack's playback head position. If the
 * device cannot open an AudioTrack, the channel stays silent and the game keeps
 * running.</p>
 *
 * <p>While the app is in the background {@link #setPaused(boolean)} suspends
 * output so game sound does not play behind other apps; the stream jumps to
 * the current position when the app returns.</p>
 */
public class AudioChannel {
	public static boolean stereo = true;
	public static int threadPriority = 2;
	public static AudioThread thread;
	public static int sampleRate = 22050;

	private static volatile boolean paused;
	private static volatile boolean muted = Boolean.getBoolean("9lite.mute");

	private PcmStream stream;
	public int[] samples;
	private int bufferAdjustment;
	public int sampleRate2;
	public int bufferCapacity;
	private final int maxActiveChannels = 32;
	private long time = MonotonicClock.currentTimeMillis();
	private final PcmStream[] priorityBucketHeads = new PcmStream[8];
	private int consumedSamples = 0;
	private long calculateConsumptionAt = 0L;
	private int priorityUpdateCountdown = 0;
	private boolean skipConsumptionCheck = true;
	private final PcmStream[] priorityBucketTails = new PcmStream[8];
	private long closeUntil = 0L;
	private int prevConsumedSamples = 0;
	private int prevBufferSize = 0;

	// AudioTrack state (the Android replacement for JavaAudioChannel's SourceDataLine).
	private AudioTrack track;
	private byte[] outputBuffer;
	private int queuedCapacity = 16384;
	private long writtenFrames = 0L;
	private boolean loggedPcm = false;

	public static void init(boolean stereo) {
		threadPriority = 2;
		AudioChannel.stereo = stereo;
		sampleRate = GlobalConfig.AUDIO_SAMPLE_RATE;
	}

	/** Called from MainActivity.onPause/onResume: no game sound while backgrounded. */
	public static void setPaused(boolean value) {
		paused = value;
	}

	/** The sidebar "Mute sound" switch (saved as audioMuted in config.json); the device stays open, every sample is silence. */
	public static void setMuted(boolean value) {
		muted = value;
	}

	public static boolean isMuted() {
		return muted;
	}

	public static AudioChannel create(int bufferSize, SignLink signLink, Object component, int channelId) {
		if (sampleRate == 0) {
			throw new IllegalStateException();
		}
		try {
			AudioChannel audioChannel = new AudioChannel();
			audioChannel.sampleRate2 = bufferSize;
			audioChannel.samples = new int[(stereo ? 2 : 1) * 256];
			audioChannel.init(component);
			audioChannel.bufferCapacity = (bufferSize & -1024) + 1024;
			if (audioChannel.bufferCapacity > 16384) {
				audioChannel.bufferCapacity = 16384;
			}
			audioChannel.open(audioChannel.bufferCapacity);
			if (threadPriority > 0 && thread == null) {
				thread = new AudioThread();
				thread.signLink = signLink;
				signLink.startThread(threadPriority, thread);
			}
			if (thread != null) {
				if (thread.channels[channelId] != null) {
					throw new IllegalArgumentException();
				}
				thread.channels[channelId] = audioChannel;
			}
			return audioChannel;
		} catch (Throwable ex) {
			System.out.println("Audio: could not open AudioTrack, sound is off (" + ex + ")");
			return new AudioChannel();
		}
	}

	public static void setInactive(PcmStream stream) {
		if (stream.sound != null) {
			stream.sound.position = 0;
		}
		stream.active = false;
		for (PcmStream subStream = stream.firstSubStream(); subStream != null; subStream = stream.nextSubStream()) {
			setInactive(subStream);
		}
	}

	protected void write() throws Exception {
		int sampleCount = stereo ? 512 : 256;
		AudioTrack output = this.track;
		if (output == null) {
			return;
		}
		int bytes = sampleCount << 1;
		if (!this.loggedPcm) {
			for (int i = 0; i < sampleCount; i++) {
				if (this.samples[i] != 0) {
					this.loggedPcm = true;
					System.out.println("Audio: PCM flowing, first non-zero sample at " + i + " (" + sampleRate + " Hz, " + (stereo ? "stereo" : "mono") + ")");
					break;
				}
			}
		}
		if (muted) {
			java.util.Arrays.fill(this.outputBuffer, 0, bytes, (byte) 0);
		} else {
			for (int i = 0; i < sampleCount; i++) {
				int sample = this.samples[i];
			if ((sample + 8388608 & 0xFF000000) != 0) {
				sample = sample >> 31 ^ 0x7FFFFF;
			}
				this.outputBuffer[i * 2] = (byte) (sample >> 8);
				this.outputBuffer[i * 2 + 1] = (byte) (sample >> 16);
			}
		}
		int written = output.write(this.outputBuffer, 0, bytes);
		if (written > 0) {
			this.writtenFrames += written / (stereo ? 4 : 2);
		}
	}

	public void open(int capacity) throws Exception {
		flush();
		int channelMask = stereo ? AudioFormat.CHANNEL_OUT_STEREO : AudioFormat.CHANNEL_OUT_MONO;
		int bytes = capacity << (stereo ? 2 : 1);
		int minBuffer = AudioTrack.getMinBufferSize(sampleRate, channelMask, AudioFormat.ENCODING_PCM_16BIT);
		if (minBuffer <= 0) {
			throw new IllegalStateException("AudioTrack.getMinBufferSize=" + minBuffer);
		}
		int bufferBytes = Math.max(minBuffer, bytes);
		AudioAttributes attributes = new AudioAttributes.Builder()
				.setUsage(AudioAttributes.USAGE_GAME)
				.setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
				.build();
		AudioFormat format = new AudioFormat.Builder()
				.setSampleRate(sampleRate)
				.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
				.setChannelMask(channelMask)
				.build();
		AudioTrack newTrack = new AudioTrack.Builder()
				.setAudioAttributes(attributes)
				.setAudioFormat(format)
				.setBufferSizeInBytes(bufferBytes)
				.setTransferMode(AudioTrack.MODE_STREAM)
				.build();
		if (newTrack.getState() != AudioTrack.STATE_INITIALIZED) {
			newTrack.release();
			throw new IllegalStateException("AudioTrack not initialised");
		}
		this.outputBuffer = new byte[0x100 << (stereo ? 2 : 1)];
		this.queuedCapacity = capacity;
		this.writtenFrames = 0L;
		this.track = newTrack;
		newTrack.play();
	}

	protected void close() throws Exception {
		flush();
	}

	protected void flush() {
		AudioTrack old = this.track;
		this.track = null;
		if (old != null) {
			try {
				old.pause();
				old.flush();
			} catch (Throwable ignored) {
			}
			try {
				old.release();
			} catch (Throwable ignored) {
			}
		}
	}

	private void read(int[] buf) {
		int bufSize = stereo ? 512 : 256;
		ArrayUtils.clear(buf, 0, bufSize);
		this.priorityUpdateCountdown -= 256;
		if (this.stream != null && this.priorityUpdateCountdown <= 0) {
			this.priorityUpdateCountdown += sampleRate >> 4;
			setInactive(this.stream);
			this.insertStreamByPriority(this.stream, this.stream.getEffectiveVolume());
			int activeCount = 0;
			int bucketMask = 255;
			int priority = 7;
			fillChannels:
			while (bucketMask != 0) {
				int bucketIdx;
				int positionThreshold;
				if (priority < 0) {
					bucketIdx = priority & 0x3;
					positionThreshold = -(priority >> 2);
				} else {
					bucketIdx = priority;
					positionThreshold = 0;
				}
				for (int mask = bucketMask >>> bucketIdx & 0x11111111; mask != 0; mask >>>= 0x4) {
					if ((mask & 0x1) != 0) {
						bucketMask &= ~(0x1 << bucketIdx);
						PcmStream prev = null;
						PcmStream current = this.priorityBucketHeads[bucketIdx];
						processStream:
						while (true) {
							while (true) {
								if (current == null) {
									break processStream;
								}
								Sound sound = current.sound;
								if (sound == null || sound.position <= positionThreshold) {
									current.active = true;
									int channelCount = current.getActiveChannelCount();
									activeCount += channelCount;
									if (sound != null) {
										sound.position += channelCount;
									}
									if (activeCount >= this.maxActiveChannels) {
										break fillChannels;
									}
									PcmStream subStream = current.firstSubStream();
									if (subStream != null) {
										int parentPriority = current.effectivePriority;
										while (subStream != null) {
											this.insertStreamByPriority(subStream, parentPriority * subStream.getEffectiveVolume() >> 8);
											subStream = current.nextSubStream();
										}
									}
									PcmStream next = current.nextPriorityStream;
									current.nextPriorityStream = null;
									if (prev == null) {
										this.priorityBucketHeads[bucketIdx] = next;
									} else {
										prev.nextPriorityStream = next;
									}
									if (next == null) {
										this.priorityBucketTails[bucketIdx] = prev;
									}
									current = next;
								} else {
									bucketMask |= 0x1 << bucketIdx;
									prev = current;
									current = current.nextPriorityStream;
								}
							}
						}
					}
					bucketIdx += 4;
					positionThreshold++;
				}
				priority--;
			}
			for (priority = 0; priority < 8; priority++) {
				PcmStream head = this.priorityBucketHeads[priority];
				this.priorityBucketHeads[priority] = this.priorityBucketTails[priority] = null;
				while (head != null) {
					PcmStream next = head.nextPriorityStream;
					head.nextPriorityStream = null;
					head = next;
				}
			}
		}
		if (this.priorityUpdateCountdown < 0) {
			this.priorityUpdateCountdown = 0;
		}
		if (this.stream != null) {
			this.stream.read(buf, 0, 256);
		}
		this.time = MonotonicClock.currentTimeMillis();
	}

	public final synchronized void loop() {
		if (this.samples == null) {
			return;
		}
		long now = MonotonicClock.currentTimeMillis();
		try {
			if (paused) {
				if (this.track != null) {
					flush();
				}
				this.closeUntil = now + 1000L;
				return;
			}
			if (this.closeUntil != 0L) {
				if (now < this.closeUntil) {
					return;
				}
				this.open(this.bufferCapacity);
				this.skipConsumptionCheck = true;
				this.closeUntil = 0L;
			}
			int bufferSize = this.getBufferSize();
			if (this.consumedSamples < this.prevBufferSize - bufferSize) {
				this.consumedSamples = this.prevBufferSize - bufferSize;
			}
			int targetBufferSize = this.sampleRate2 + this.bufferAdjustment;
			if (targetBufferSize + 256 > 16384) {
				targetBufferSize = 16128;
			}
			if (this.bufferCapacity < targetBufferSize + 256) {
				this.bufferCapacity += 1024;
				if (this.bufferCapacity > 16384) {
					this.bufferCapacity = 16384;
				}
				this.flush();
				bufferSize = 0;
				this.open(this.bufferCapacity);
				if (this.bufferCapacity < targetBufferSize + 256) {
					targetBufferSize = this.bufferCapacity - 256;
					this.bufferAdjustment = targetBufferSize - this.sampleRate2;
				}
				this.skipConsumptionCheck = true;
			}
			while (targetBufferSize > bufferSize) {
				bufferSize += 256;
				this.read(this.samples);
				this.write();
			}
			if (now > this.calculateConsumptionAt) {
				if (this.skipConsumptionCheck) {
					this.skipConsumptionCheck = false;
				} else if (this.consumedSamples == 0 && this.prevConsumedSamples == 0) {
					this.flush();
					this.closeUntil = now + 2000L;
					return;
				} else {
					this.bufferAdjustment = Math.min(this.prevConsumedSamples, this.consumedSamples);
					this.prevConsumedSamples = this.consumedSamples;
				}
				this.calculateConsumptionAt = now + 2000L;
				this.consumedSamples = 0;
			}
			this.prevBufferSize = bufferSize;
		} catch (Exception ex) {
			System.out.println("Audio: output error, reopening (" + ex + ")");
			this.flush();
			this.closeUntil = now + 2000L;
		}
		try {
			if (now > this.time + 500000L) {
				now = this.time;
			}
			while (now > this.time + 5000L) {
				this.skip();
				this.time += 256000 / sampleRate;
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			this.time = now;
		}
	}

	public final synchronized void setStream(PcmStream stream) {
		this.stream = stream;
	}

	private void insertStreamByPriority(PcmStream stream, int priority) {
		int bucket = priority >> 5;
		PcmStream tail = this.priorityBucketTails[bucket];
		if (tail == null) {
			this.priorityBucketHeads[bucket] = stream;
		} else {
			tail.nextPriorityStream = stream;
		}
		this.priorityBucketTails[bucket] = stream;
		stream.effectivePriority = priority;
	}

	protected int getBufferSize() throws Exception {
		AudioTrack output = this.track;
		if (output == null) {
			return 0;
		}
		// Frames queued to the device: written frames minus frames played.
		long played = output.getPlaybackHeadPosition() & 0xFFFFFFFFL;
		long queued = this.writtenFrames - played;
		if (queued < 0L) {
			queued = 0L;
		}
		if (queued > this.queuedCapacity) {
			queued = this.queuedCapacity;
		}
		return (int) queued;
	}

	public final synchronized void forceClose() {
		this.skipConsumptionCheck = true;
		try {
			this.close();
		} catch (Exception ex) {
			ex.printStackTrace();
			this.flush();
			this.closeUntil = MonotonicClock.currentTimeMillis() + 2000L;
		}
	}

	public final void pauseConsumptionCheck() {
		this.skipConsumptionCheck = true;
	}

	private void skip() {
		this.priorityUpdateCountdown -= 256;
		if (this.priorityUpdateCountdown < 0) {
			this.priorityUpdateCountdown = 0;
		}
		if (this.stream != null) {
			this.stream.skip(256);
		}
	}

	public final synchronized void quit() {
		if (thread != null) {
			boolean allClosed = true;
			for (int i = 0; i < 2; i++) {
				if (thread.channels[i] == this) {
					thread.channels[i] = null;
				}
				if (thread.channels[i] != null) {
					allClosed = false;
				}
			}
			if (allClosed) {
				thread.stop = true;
				while (thread.running) {
					ThreadUtils.sleep(50L);
				}
				thread = null;
			}
		}
		this.flush();
		this.samples = null;
	}

	public void init(Object component) throws Exception {
	}
}
