/*
 * 9Lite report button plugin (not RuneLite code).
 *
 * RuneLite's ReportButtonPlugin is the behavioural reference: it replaces the
 * text on the chatbox Report button with a clock (login timer by default),
 * with a choice of date, UTC, Jagex HQ time, local time, game ticks or idle
 * time, and a 12/24-hour format for the clock styles.
 *
 * In this client the Report Abuse button is interface 751 child 29, a type 4
 * text component whose right-click option keeps the game's own "Report Abuse"
 * label. The text is rewritten on each game tick and restored on shutdown.
 *
 * RuneLite reads mouse and keyboard idle ticks from its client. RT4 has only a
 * mouse idle loop counter (20 ms per loop, reset by mouse movement, drag and
 * button release), so Idle Time uses that and has no keyboard component.
 */
package net.runelite.client.plugins.reportbutton;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.Component;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.Mouse;

@PluginDescriptor(
	name = "Report Button",
	description = "Replace the text on the Report button with the current time",
	tags = {"time", "utc", "clock"},
	configName = ReportButtonConfig.GROUP,
	// Match RuneLite: on by default (the descriptor has no enabledByDefault = false).
	enabledByDefault = true
)
public final class ReportButtonPlugin extends Plugin {
	/** The chatbox interface and the text child that draws "Report Abuse". */
	static final int CHATBOX_INTERFACE = 751;
	static final int REPORT_TEXT_CHILD = 29;
	static final int REPORT_TEXT_COMPONENT = (CHATBOX_INTERFACE << 16) | REPORT_TEXT_CHILD;

	/** The label the game puts on the button, restored when the plugin stops. */
	static final String DEFAULT_TEXT = "Report Abuse";

	/** Prints each change of the button text, for a live check. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugReportButton");

	private static final ZoneId JAGEX = ZoneId.of("Europe/London");

	/** RuneLite's idle tick length; RT4's mouse loop advances once per 20 ms. */
	private static final long MOUSE_LOOP_MILLIS = 20L;

	private static final DateTimeFormatter DURATION_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final ConfigManager configManager;
	/** Set when the player enters the world; null before the first login. */
	private Instant loginTime;
	/** Game ticks since login, for the Game Ticks style. */
	private int ticksSinceLogin;
	/** The text this plugin last wrote, so shutdown only removes our own text. */
	private String appliedText;

	public ReportButtonPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		if (rt4.client.gameState == 30 && loginTime == null) {
			loginTime = Instant.now();
			ticksSinceLogin = 0;
		}
		updateReportButtonTime();
	}

	@Override
	public void shutDown() {
		restore();
		loginTime = null;
		ticksSinceLogin = 0;
		appliedText = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.STARTING
			|| state == GameState.CONNECTION_LOST || state == GameState.LOGGING_IN
			|| state == GameState.HOPPING) {
			loginTime = null;
			ticksSinceLogin = 0;
		} else if (state == GameState.LOGGED_IN && loginTime == null) {
			loginTime = Instant.now();
			ticksSinceLogin = 0;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (rt4.client.gameState != 30) {
			return;
		}
		if (loginTime == null) {
			loginTime = Instant.now();
			ticksSinceLogin = 0;
		}
		ticksSinceLogin++;
		updateReportButtonTime();
	}

	private void updateReportButtonTime() {
		if (rt4.client.gameState != 30 || configManager == null || InterfaceList.components == null) {
			return;
		}
		final Component reportButton = InterfaceList.getComponent(REPORT_TEXT_COMPONENT);
		if (reportButton == null) {
			return;
		}
		final ReportButtonConfig config = configManager.getConfig(ReportButtonConfig.class);
		final String text = textFor(config, Instant.now());
		final String current = reportButton.text == null ? null : reportButton.text.toString();
		if (text.equals(current) && text.equals(appliedText)) {
			return;
		}
		reportButton.text = JagString.of(text);
		appliedText = text;
		if (DEBUG) {
			System.out.println("ReportButton: time=" + config.time() + " text=\"" + text + "\"");
		}
	}

	/** Restores the game's own label if our text is still on the button. */
	private void restore() {
		if (appliedText == null || InterfaceList.components == null) {
			return;
		}
		final Component reportButton = InterfaceList.getComponent(REPORT_TEXT_COMPONENT);
		if (reportButton != null && reportButton.text != null
			&& appliedText.equals(reportButton.text.toString())) {
			reportButton.text = JagString.of(DEFAULT_TEXT);
		}
	}

	private String textFor(ReportButtonConfig config, Instant now) {
		final DateTimeFormatter format = timeFormat(config.switchTimeFormat());
		switch (config.time()) {
			case UTC:
				return formatInZone(now, ZoneOffset.UTC, format);
			case JAGEX:
				return formatInZone(now, JAGEX, format);
			case LOCAL_TIME:
				return formatInZone(now, ZoneId.systemDefault(), format);
			case LOGIN_TIME:
				return formatLoginTime(loginTime, now);
			case IDLE_TIME:
				return formatIdle(Mouse.getIdleLoops() * MOUSE_LOOP_MILLIS);
			case DATE:
				return formatDate(now);
			case GAME_TICKS:
				return Integer.toString(ticksSinceLogin);
			default:
				return "Report";
		}
	}

	/** RuneLite's time format: 24-hour HH:mm:ss, or the locale's medium time. */
	static DateTimeFormatter timeFormat(ReportButtonConfig.TimeFormat format) {
		return format == ReportButtonConfig.TimeFormat.TIME_24H
			? DateTimeFormatter.ofPattern("HH:mm:ss")
			: DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM);
	}

	/** Login timer, e.g. 01:02:03; "Report" until the player has logged in. */
	static String formatLoginTime(Instant login, Instant now) {
		if (login == null) {
			return "Report";
		}
		final long seconds = Math.floorMod(Duration.between(login, now).getSeconds(), 86_400L);
		return LocalTime.ofSecondOfDay(seconds).format(DURATION_FORMAT);
	}

	/** Idle time as RuneLite's mm:ss duration. */
	static String formatIdle(long millis) {
		final long seconds = Math.max(0L, millis / 1000L);
		return String.format(Locale.ROOT, "%02d:%02d", (seconds / 60L) % 60L, seconds % 60L);
	}

	static String formatInZone(Instant instant, ZoneId zone, DateTimeFormatter format) {
		return instant.atZone(zone).toLocalTime().format(format);
	}

	/** RuneLite's "MMM. dd, yyyy" date, in the system locale and zone. */
	static String formatDate(Instant instant) {
		return new SimpleDateFormat("MMM. dd, yyyy").format(Date.from(instant));
	}

	/** Synthetic check for --report-button-test. */
	public static String reportButtonTestSummary() {
		final boolean labels = "Date".equals(ReportButtonConfig.TimeStyle.DATE.toString())
			&& "Login Timer".equals(ReportButtonConfig.TimeStyle.LOGIN_TIME.toString())
			&& "UTC Time".equals(ReportButtonConfig.TimeStyle.UTC.toString())
			&& "Jagex HQ Time".equals(ReportButtonConfig.TimeStyle.JAGEX.toString())
			&& "Local Time".equals(ReportButtonConfig.TimeStyle.LOCAL_TIME.toString())
			&& "Game Ticks".equals(ReportButtonConfig.TimeStyle.GAME_TICKS.toString())
			&& "Idle Time".equals(ReportButtonConfig.TimeStyle.IDLE_TIME.toString())
			&& "12-hour".equals(ReportButtonConfig.TimeFormat.TIME_12H.toString())
			&& "24-hour".equals(ReportButtonConfig.TimeFormat.TIME_24H.toString());

		final Locale oldLocale = Locale.getDefault();
		final TimeZone oldZone = TimeZone.getDefault();
		final boolean formats;
		final boolean date;
		try {
			Locale.setDefault(Locale.US);
			TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
			final DateTimeFormatter fmt24 = timeFormat(ReportButtonConfig.TimeFormat.TIME_24H);
			final DateTimeFormatter fmt12 = timeFormat(ReportButtonConfig.TimeFormat.TIME_12H);
			final LocalTime afternoon = LocalTime.of(14, 5, 9);
			final String time12 = fmt12.format(afternoon);
			formats = "14:05:09".equals(fmt24.format(afternoon))
				&& time12.contains("2:05:09")
				&& time12.contains("PM")
				&& !"14:05:09".equals(time12);
			date = "Jan. 01, 1970".equals(formatDate(Instant.EPOCH));
		} finally {
			Locale.setDefault(oldLocale);
			TimeZone.setDefault(oldZone);
		}

		final DateTimeFormatter fmt24 = timeFormat(ReportButtonConfig.TimeFormat.TIME_24H);
		final boolean login = "Report".equals(formatLoginTime(null, Instant.EPOCH))
			&& "01:02:03".equals(formatLoginTime(Instant.ofEpochSecond(1000L),
				Instant.ofEpochSecond(1000L + 3723L)))
			&& "00:00:01".equals(formatLoginTime(Instant.ofEpochSecond(1000L),
				Instant.ofEpochSecond(1000L + 86_401L)));
		final boolean idle = "00:00".equals(formatIdle(-1L))
			&& "00:02".equals(formatIdle(2000L))
			&& "03:00".equals(formatIdle(180_000L));
		final boolean zones = "12:34:56".equals(formatInZone(
				Instant.parse("2026-12-20T12:34:56Z"), ZoneOffset.UTC, fmt24))
			&& "12:34:56".equals(formatInZone(
				Instant.parse("2026-12-20T12:34:56Z"), JAGEX, fmt24))
			&& "13:00:00".equals(formatInZone(
				Instant.parse("2026-07-01T12:00:00Z"), JAGEX, fmt24));

		final java.io.File file = new java.io.File("9lite-report-button-test.json");
		file.delete();
		final Component[][] oldComponents = InterfaceList.components;
		final int oldState = rt4.client.gameState;
		final boolean componentOk;
		try {
			final ConfigManager configManager = new ConfigManager(file);
			configManager.setConfiguration(ReportButtonConfig.GROUP, "time",
				ReportButtonConfig.TimeStyle.GAME_TICKS);
			final ReportButtonPlugin plugin = new ReportButtonPlugin(configManager);
			final Component report = new Component();
			report.text = JagString.parse(DEFAULT_TEXT);
			InterfaceList.components = new Component[CHATBOX_INTERFACE + 1][];
			InterfaceList.components[CHATBOX_INTERFACE] = new Component[REPORT_TEXT_CHILD + 1];
			InterfaceList.components[CHATBOX_INTERFACE][REPORT_TEXT_CHILD] = report;
			rt4.client.gameState = 30;
			plugin.startUp();
			plugin.onGameTick(new GameTick());
			final String gameTicks = report.text.toString();
			configManager.setConfiguration(ReportButtonConfig.GROUP, "time",
				ReportButtonConfig.TimeStyle.LOGIN_TIME);
			plugin.loginTime = Instant.now().minusSeconds(65L);
			plugin.updateReportButtonTime();
			final String loginText = report.text.toString();
			final boolean applied = "1".equals(gameTicks) && loginText.matches("00:01:\\d{2}");
			plugin.shutDown();
			componentOk = applied && DEFAULT_TEXT.equals(report.text.toString());
		} finally {
			InterfaceList.components = oldComponents;
			rt4.client.gameState = oldState;
			file.delete();
		}

		return "labels=" + labels + " formats=" + formats + " date=" + date
			+ " login=" + login + " idle=" + idle + " zones=" + zones
			+ " component=" + componentOk;
	}
}
