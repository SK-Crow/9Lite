package rt4;

/**
 * 2009Lite Android audio stub: Phase 1 runs muted. A later phase replaces this
 * with an AudioTrack backend behind the same methods.
 */
public class AudioChannel {
	public static boolean stereo = true;
	public static int threadPriority = 0;
	public static Object thread;
	public static int sampleRate = 22050;

	public static void init(boolean stereo) {
		AudioChannel.stereo = stereo;
		sampleRate = GlobalConfig.AUDIO_SAMPLE_RATE;
	}

	public static AudioChannel create(int bufferSize, SignLink signLink, Object component, int channelId) {
		return new AudioChannel();
	}

	public static void setInactive(PcmStream stream) {
	}

	public void setStream(PcmStream stream) {
	}

	public void loop() {
	}

	public void quit() {
	}

	public void forceClose() {
	}

	public void pauseConsumptionCheck() {
	}
}
