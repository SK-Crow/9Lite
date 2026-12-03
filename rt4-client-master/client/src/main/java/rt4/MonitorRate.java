package rt4;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 9Lite: the display refresh rate, for the GPU plugin's "0 = monitor rate" FPS cap.
 * <p>
 * AWT cannot be trusted for this on Wayland. XWayland's XRandR emulation reports a
 * mode list but no real current mode, and {@code DisplayMode.getRefreshRate()} then
 * answers 60 for every screen - a 144 Hz panel was capped at 60 fps with the default
 * settings. The X server still forwards the compositor's mode list correctly, so on
 * Wayland the rate is read from {@code xrandr --current} instead: the active mode is
 * the token marked {@code *}. Everywhere else AWT's answer is used as before.
 * <p>
 * The parsed rate is cached because a display does not change refresh rate often and
 * this is called from the settings panel, which can re-apply the frame cap.
 */
public final class MonitorRate {

	private static final Pattern MODE = Pattern.compile("^\\s+\\d+x\\d+i?\\s+([0-9]+(?:\\.[0-9]+)?)\\*");
	private static final Pattern CONNECTED = Pattern.compile(" connected ");

	private static int cachedRate = -1;
	private static String source = "awt";

	private MonitorRate() {
	}

	/**
	 * The refresh rate to treat as "monitor rate". {@code awtRate} is what the frame's
	 * display mode answered (0 or negative when there is no device yet). On Wayland the
	 * XRandR rate wins; otherwise, and when XRandR cannot answer, AWT is used.
	 */
	public static int resolve(int awtRate) {
		if (cachedRate > 0) {
			return cachedRate;
		}
		if (!isWayland() && awtRate > 0) {
			if (awtRate != java.awt.DisplayMode.REFRESH_RATE_UNKNOWN) {
				source = "awt";
				return awtRate;
			}
		}
		int xrandr = fromXrandr();
		if (xrandr > 0) {
			cachedRate = xrandr;
			source = "xrandr";
			return xrandr;
		}
		source = "awt";
		return awtRate > 0 && awtRate != java.awt.DisplayMode.REFRESH_RATE_UNKNOWN ? awtRate : -1;
	}

	/** "awt", "xrandr" or "assumed" - for the FPS log line only. */
	public static String source() {
		return source;
	}

	/** True when this JVM is talking to an XWayland server, where AWT reports 60 Hz. */
	public static boolean isWayland() {
		if (System.getenv("WAYLAND_DISPLAY") != null || System.getenv("WAYLAND_SOCKET") != null) {
			return true;
		}
		return "wayland".equalsIgnoreCase(System.getenv("XDG_SESSION_TYPE"));
	}

	/**
	 * The active mode's refresh rate from {@code xrandr --current}, rounded to whole Hz,
	 * or -1 when xrandr is missing, fails or lists no active mode (Xvfb, for example).
	 * Package-visible so the parser can be exercised with captured output.
	 */
	static int fromXrandr() {
		try {
			ProcessBuilder builder = new ProcessBuilder("xrandr", "--current");
			builder.redirectErrorStream(false);
			Process process = builder.start();
			StringBuilder out = new StringBuilder();
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					out.append(line).append('\n');
				}
			}
			if (!process.waitFor(1500, TimeUnit.MILLISECONDS)) {
				process.destroyForcibly();
				return -1;
			}
			return parseXrandr(out.toString());
		} catch (Throwable ex) {
			return -1;
		}
	}

	/**
	 * The refresh rate of the first active mode on the first connected output, or -1.
	 * Xvfb prints no outputs at all; XWayland prints one line per mode with the current
	 * mode marked {@code *} and the preferred one {@code +}.
	 */
	static int parseXrandr(String output) {
		boolean connected = false;
		for (String line : output.split("\n")) {
			if (!connected) {
				// Only look at modes of a connected output; a disconnected one has none,
				// but Xvfb's "Screen 0:" header has to be skipped too.
				connected = CONNECTED.matcher(line).find();
				continue;
			}
			Matcher mode = MODE.matcher(line);
			if (mode.find()) {
				double rate = Double.parseDouble(mode.group(1));
				int rounded = (int) Math.round(rate);
				if (rounded >= 1 && rounded <= 1000) {
					return rounded;
				}
			}
		}
		return -1;
	}
}
