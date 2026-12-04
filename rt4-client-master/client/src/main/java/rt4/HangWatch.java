/*
 * 9Lite: catch the client standing still.
 *
 * The owner's report is that loading a new chunk with the GPU renderer freezes
 * the game for good - no exception, no log line, just no more frames. A hang
 * leaves no stack trace, so the only way to see where it stopped is to ask the
 * JVM for one while it is still alive. This thread does that: it samples the
 * frame counter that the game loop bumps, and when the counter has not moved for
 * {@link #STALL_MS} it prints every thread's stack to the log.
 *
 * It is off unless {@code -D9lite.hangWatch=true} is passed, so an ordinary run
 * does not print dumps when the window is merely minimised or the loader is slow.
 * The dump is bounded (one every {@link #COOLDOWN_MS}) and the thread is a daemon,
 * so it can never keep the client alive.
 */
package rt4;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;

public final class HangWatch {
	/** No frame for this long is a hang, not a slow rebuild. */
	private static final long STALL_MS = 8000;
	/** How often a stall may be dumped, so one freeze does not fill the log. */
	private static final long COOLDOWN_MS = 30000;
	/** How many stalls are dumped in one run. */
	private static final int MAX_DUMPS = 4;

	private static volatile boolean started;

	private HangWatch() {
	}

	/** Called once, on the game thread, before the first frame. */
	public static void start() {
		if (started || !Boolean.getBoolean("9lite.hangWatch")) {
			return;
		}
		started = true;
		Thread watch = new Thread(HangWatch::run, "9lite-hang-watch");
		watch.setDaemon(true);
		watch.setPriority(Thread.MIN_PRIORITY);
		watch.start();
		System.out.println("HangWatch: on - a stall of " + STALL_MS + " ms prints a thread dump");
	}

	private static void run() {
		long lastLoop = client.loop;
		long lastFrameAt = System.currentTimeMillis();
		long lastDumpAt = 0L;
		int dumps = 0;
		while (true) {
			try {
				Thread.sleep(1000L);
			} catch (InterruptedException ex) {
				return;
			}
			long now = System.currentTimeMillis();
			long loop = client.loop;
			if (loop != lastLoop) {
				lastLoop = loop;
				lastFrameAt = now;
				continue;
			}
			long stalled = now - lastFrameAt;
			if (stalled < STALL_MS || now - lastDumpAt < COOLDOWN_MS || dumps >= MAX_DUMPS) {
				continue;
			}
			lastDumpAt = now;
			dumps++;
			System.out.println("HangWatch: no frame for " + stalled + " ms (loop " + loop + ", dump " + dumps
				+ " of " + MAX_DUMPS + "), HD=" + GlRenderer.enabled + ", scene " + SceneGraph.SIZE + " tiles"
				+ ", gameState=" + client.gameState);
			dump();
			System.out.println("HangWatch: end of dump");
		}
	}

	private static void dump() {
		try {
			ThreadMXBean bean = ManagementFactory.getThreadMXBean();
			ThreadInfo[] threads = bean.dumpAllThreads(true, true);
			for (ThreadInfo info : threads) {
				System.out.println("HangWatch: \"" + info.getThreadName() + "\" " + info.getThreadState()
					+ (info.getLockName() == null ? "" : " waiting on " + info.getLockName())
					+ (info.getLockOwnerName() == null ? "" : " held by " + info.getLockOwnerName()));
				StackTraceElement[] stack = info.getStackTrace();
				for (int i = 0; i < stack.length; i++) {
					System.out.println("HangWatch:     at " + stack[i]);
				}
			}
		} catch (Throwable ex) {
			System.out.println("HangWatch: could not dump threads: " + ex);
		}
	}
}
