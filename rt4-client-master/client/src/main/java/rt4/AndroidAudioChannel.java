package rt4;

import java.awt.Component;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 9Lite Android: the bionic OpenJDK JRE ships no javax.sound mixer (no libjsound), so
 * PCM samples are streamed over a loopback TCP socket to the Android app, which plays
 * them with android.media.AudioTrack. Enabled by {@code -D9lite.android.audio.port}.
 */
final class AndroidAudioChannel extends AudioChannel {

	private static final int MAGIC = 0x394C4155; // "9LAU"

	private Socket socket;
	private OutputStream out;
	private byte[] outputBuffer;
	private int capacity;
	private int queuedFrames;
	private long lastConsumeTime;

	@Override
	public void init(Component parent) {
		this.outputBuffer = new byte[0x100 << (AudioChannel.stereo ? 2 : 1)];
	}

	@Override
	public void open(int size) throws Exception {
		int port = Integer.parseInt(System.getProperty("9lite.android.audio.port"));
		Socket s = new Socket();
		s.connect(new InetSocketAddress("127.0.0.1", port), 1000);
		s.setTcpNoDelay(true);
		OutputStream raw = new BufferedOutputStream(s.getOutputStream(), 4096);
		java.io.DataOutputStream header = new java.io.DataOutputStream(raw);
		header.writeInt(MAGIC);
		header.writeInt(AudioChannel.sampleRate);
		header.writeInt(AudioChannel.stereo ? 2 : 1);
		header.flush();
		this.socket = s;
		this.out = raw;
		this.capacity = size;
		this.queuedFrames = 0;
		this.lastConsumeTime = MonotonicClock.currentTimeMillis();
		System.out.println("Audio: android bridge connected on port " + port
			+ " (" + AudioChannel.sampleRate + " Hz, "
			+ (AudioChannel.stereo ? "stereo" : "mono") + ")");
	}

	@Override
	protected void close() {
		closeQuietly();
	}

	@Override
	protected void flush() {
		closeQuietly();
	}

	private void closeQuietly() {
		OutputStream o = this.out;
		this.out = null;
		if (o != null) {
			try {
				o.close();
			} catch (IOException ignored) {
			}
		}
		Socket s = this.socket;
		this.socket = null;
		if (s != null) {
			try {
				s.close();
			} catch (IOException ignored) {
			}
		}
		this.queuedFrames = 0;
	}

	@Override
	protected int getBufferSize() {
		long now = MonotonicClock.currentTimeMillis();
		long elapsed = now - this.lastConsumeTime;
		if (elapsed > 0L) {
			long consumed = elapsed * AudioChannel.sampleRate / 1000L;
			this.queuedFrames = (int) Math.max(0L, (long) this.queuedFrames - consumed);
			this.lastConsumeTime = now;
		}
		int cap = this.capacity > 0 ? this.capacity : 2048;
		return Math.min(this.queuedFrames, cap);
	}

	@Override
	protected void write() {
		short sampleCount = 256;
		if (AudioChannel.stereo) {
			sampleCount = 512;
		}
		for (int i = 0; i < sampleCount; i++) {
			int sample = this.samples[i];
			if ((sample + 8388608 & 0xFF000000) != 0) {
				sample = sample >> 31 ^ 0x7FFFFF;
			}
			this.outputBuffer[i * 2] = (byte) (sample >> 8);
			this.outputBuffer[i * 2 + 1] = (byte) (sample >> 16);
		}
		OutputStream o = this.out;
		if (o == null) {
			return;
		}
		try {
			o.write(this.outputBuffer, 0, sampleCount << 1);
			this.queuedFrames += 256;
		} catch (IOException ex) {
			System.out.println("Audio: android bridge write failed, reconnecting: " + ex);
			closeQuietly();
		}
	}
}
