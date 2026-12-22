package rt4;

/**
 * 2009Lite Android audio mixer thread: the same loop as the desktop
 * AudioThread, started through the app SignLink. Runs on a worker thread and
 * calls loop() on both audio channels (music = 0, sound = 1) every 10 ms.
 */
public final class AudioThread implements Runnable {
	public SignLink signLink;
	public final AudioChannel[] channels = new AudioChannel[2];
	public volatile boolean stop = false;
	public volatile boolean running = false;

	@Override
	public final void run() {
		this.running = true;
		try {
			while (!this.stop) {
				for (int i = 0; i < 2; i++) {
					AudioChannel channel = this.channels[i];
					if (channel != null) {
						channel.loop();
					}
				}
				ThreadUtils.sleep(10L);
				GameShell.flush(this.signLink, null);
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			TracingException.report(null, ex);
		} finally {
			this.running = false;
		}
	}
}
