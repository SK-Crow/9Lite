/*
 * 9Lite report button config (not RuneLite code).
 *
 * RuneLite's ReportButtonConfig has two options: what text replaces the
 * Report button and a 12/24-hour time format. The group, keys, names,
 * descriptions and defaults follow RuneLite so the same settings carry over.
 */
package net.runelite.client.plugins.reportbutton;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ReportButtonConfig.GROUP)
public interface ReportButtonConfig extends Config {
	String GROUP = "reportButton";

	/** RuneLite's TimeStyle, with the same display labels. */
	enum TimeStyle {
		DATE("Date"),
		LOGIN_TIME("Login Timer"),
		UTC("UTC Time"),
		JAGEX("Jagex HQ Time"),
		LOCAL_TIME("Local Time"),
		GAME_TICKS("Game Ticks"),
		IDLE_TIME("Idle Time");

		private final String name;

		TimeStyle(String name) {
			this.name = name;
		}

		@Override
		public String toString() {
			return name;
		}
	}

	/** RuneLite's TimeFormat, with the same display labels. */
	enum TimeFormat {
		TIME_12H("12-hour"),
		TIME_24H("24-hour");

		private final String name;

		TimeFormat(String name) {
			this.name = name;
		}

		@Override
		public String toString() {
			return name;
		}
	}

	@ConfigItem(
		position = 1,
		keyName = "time",
		name = "Display options",
		description = "Configures what text the report button shows."
	)
	default TimeStyle time() {
		return TimeStyle.LOGIN_TIME;
	}

	@ConfigItem(
		position = 2,
		keyName = "switchTimeFormat",
		name = "Time format",
		description = "Configures time between 12 or 24 hour time format."
	)
	default TimeFormat switchTimeFormat() {
		return TimeFormat.TIME_12H;
	}
}
