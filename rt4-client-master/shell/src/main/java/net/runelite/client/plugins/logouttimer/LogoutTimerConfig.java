/*
 * 9Lite logout timer config (not RuneLite code).
 *
 * RuneLite's LogoutTimerConfig sets the idle timeout and how the timer is shown.
 * This client's own idle logout is five minutes, which is the default here.
 */
package net.runelite.client.plugins.logouttimer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("logouttimer")
public interface LogoutTimerConfig extends Config {
	@ConfigItem(
		position = 0,
		keyName = "timeoutSeconds",
		name = "Idle timeout",
		description = "How long the client sits idle before it logs out."
	)
	@Units(Units.SECONDS)
	@Range(min = 60, max = 1800)
	default int timeoutSeconds() {
		return 300;
	}

	@ConfigItem(
		position = 1,
		keyName = "alwaysShow",
		name = "Always show",
		description = "Show the countdown for the whole idle period instead of only its last minute."
	)
	default boolean alwaysShow() {
		return false;
	}
}
