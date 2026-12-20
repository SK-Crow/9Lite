/*
 * 9Lite Chat Timestamps plugin (not RuneLite code).
 *
 * RuneLite's TimestampPlugin is the behavioural reference. It answers the
 * chatMessageBuilding script callback with the message's time formatted by a
 * user pattern (default "[HH:mm]"), wrapped in the chosen colour tag when one
 * is set. RT4 has no script callback there, so this plugin registers a
 * formatter with LiteChatTimestamps; rt4.Chat stores each line's epoch and
 * the chatbox script asks for the prefix before the sender or message.
 *
 * As in RuneLite the plugin is off by default. An invalid format falls back to
 * "[HH:mm]". 2009scape has no chatbox transparency switch, so the opaque
 * colour is used; the transparent colour is kept for config parity.
 */
package net.runelite.client.plugins.timestamp;

import java.awt.Color;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteChatTimestamps;

@PluginDescriptor(
	name = "Chat Timestamps",
	description = "Add timestamps to chat messages",
	tags = {"timestamp"},
	configName = TimestampConfig.GROUP,
	enabledByDefault = false
)
public final class TimestampPlugin extends Plugin implements LiteChatTimestamps.Formatter {
	static final String DEFAULT_FORMAT = "[HH:mm]";

	private final ConfigManager configManager;
	private SimpleDateFormat formatter;

	public TimestampPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		updateFormatter();
		LiteChatTimestamps.add(this);
	}

	@Override
	public void shutDown() {
		LiteChatTimestamps.remove(this);
		formatter = null;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event) {
		if (TimestampConfig.GROUP.equals(event.getGroup()) && "format".equals(event.getKey())) {
			updateFormatter();
		}
	}

	@Override
	public String prefix(int type, String name, String message, long epochSeconds) {
		if (formatter == null) {
			return "";
		}
		final TimestampConfig config = configManager == null ? null
			: configManager.getConfig(TimestampConfig.class);
		final Color colour = config == null ? null
			: timestampColour(false, config.opaqueTimestamp(), config.transparentTimestamp());
		return buildPrefix(generateTimestamp(epochSeconds, ZoneId.systemDefault()), colour);
	}

	String generateTimestamp(long epochSeconds, ZoneId zoneId) {
		if (formatter == null) {
			return "";
		}
		return formatTimestamp(formatter, epochSeconds, zoneId);
	}

	private void updateFormatter() {
		String pattern = null;
		if (configManager != null) {
			final TimestampConfig config = configManager.getConfig(TimestampConfig.class);
			pattern = config.timestampFormat();
		}
		formatter = newFormatter(pattern);
	}

	/** RuneLite's formatter rule: a bad pattern falls back to [HH:mm]. */
	static SimpleDateFormat newFormatter(String pattern) {
		if (pattern == null) {
			return new SimpleDateFormat(DEFAULT_FORMAT);
		}
		try {
			return new SimpleDateFormat(pattern);
		} catch (IllegalArgumentException ex) {
			return new SimpleDateFormat(DEFAULT_FORMAT);
		}
	}

	static String formatTimestamp(SimpleDateFormat formatter, long epochSeconds, ZoneId zoneId) {
		final ZonedDateTime time = ZonedDateTime.ofInstant(
			Instant.ofEpochSecond(epochSeconds), zoneId);
		return formatter.format(Date.from(time.toInstant()));
	}

	/** RuneLite's ColorUtil.wrapWithColorTag without its alpha handling. */
	static String wrapTimestamp(String timestamp, Color colour) {
		if (timestamp == null || timestamp.isEmpty() || colour == null) {
			return timestamp == null ? "" : timestamp;
		}
		return String.format("<col=%06x>%s</col>", colour.getRGB() & 0xFFFFFF, timestamp);
	}

	static String buildPrefix(String timestamp, Color colour) {
		if (timestamp == null || timestamp.isEmpty()) {
			return "";
		}
		return wrapTimestamp(timestamp, colour) + " ";
	}

	/** RuneLite selects the transparent colour only on a transparent chatbox. */
	static Color timestampColour(boolean chatboxTransparent, Color opaque, Color transparent) {
		return chatboxTransparent ? transparent : opaque;
	}

	/** Synthetic check for --timestamp-test. */
	public static String timestampTestSummary() {
		final SimpleDateFormat utc = newFormatter("yyyy-MM-dd HH:mm:ss");
		utc.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
		final boolean format = "1970-01-01 00:00:00"
				.equals(formatTimestamp(utc, 0L, ZoneId.of("UTC")))
			&& DEFAULT_FORMAT.equals(newFormatter(null).toPattern())
			&& DEFAULT_FORMAT.equals(newFormatter(DEFAULT_FORMAT).toPattern())
			&& "".equals(formatTimestamp(newFormatter(""), 0L, ZoneId.of("UTC")));

		final boolean fallback = DEFAULT_FORMAT.equals(newFormatter("[yyyyq]").toPattern())
			&& DEFAULT_FORMAT.equals(newFormatter(null).toPattern());

		final boolean wrap = "[00:00]".equals(wrapTimestamp("[00:00]", null))
			&& "<col=ff0000>[00:00]</col>".equals(wrapTimestamp("[00:00]", Color.RED))
			&& "<col=00ff00>[00:00]</col>".equals(
				wrapTimestamp("[00:00]", new Color(0, 255, 0, 128)))
			&& "".equals(wrapTimestamp("", Color.RED));

		final boolean prefix = "[00:00] ".equals(buildPrefix("[00:00]", null))
			&& "<col=ff0000>[00:00]</col> ".equals(buildPrefix("[00:00]", Color.RED))
			&& "".equals(buildPrefix("", Color.RED));

		final boolean select = Color.RED.equals(timestampColour(true, Color.WHITE, Color.RED))
			&& Color.WHITE.equals(timestampColour(false, Color.WHITE, Color.RED))
			&& Color.WHITE.equals(timestampColour(false, Color.WHITE, null))
			&& timestampColour(false, Color.WHITE, null) == Color.WHITE
			&& timestampColour(false, null, Color.RED) == null;

		final TimestampPlugin plugin = new TimestampPlugin(null);
		final boolean stopped = plugin.prefix(0, null, "hello", 0L).isEmpty();
		plugin.startUp();
		final boolean active = !plugin.prefix(0, null, "hello", 0L).isEmpty();
		plugin.shutDown();
		final boolean resets = plugin.prefix(0, null, "hello", 0L).isEmpty()
			&& LiteChatTimestamps.prefix(0, null, "hello", 0L) == null;

		return "format=" + format
			+ " fallback=" + fallback
			+ " wrap=" + wrap
			+ " prefix=" + prefix
			+ " select=" + select
			+ " lifecycle=" + (stopped && active)
			+ " resets=" + resets;
	}
}
