/*
 * 9Lite Kalphite Queen config (not RuneLite code).
 */
package net.runelite.client.plugins.kalphitequeen;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(KalphiteQueenConfig.GROUP)
public interface KalphiteQueenConfig extends Config {
	String GROUP = "kalphitequeen";

	@ConfigItem(
		position = 1,
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the Kalphite Queen phase, respawn timer and Dragon chainbody over the game view."
	)
	default boolean showOverlay() {
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "showPhase",
		name = "Show phase",
		description = "Show whether the Kalphite Queen is in phase one or phase two."
	)
	default boolean showPhase() {
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "showRespawn",
		name = "Show respawn timer",
		description = "Show the respawn countdown after the Kalphite Queen dies."
	)
	default boolean showRespawn() {
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "showGear",
		name = "Show dragon gear",
		description = "Show whether a Dragon chainbody is owned in the overlay."
	)
	default boolean showGear() {
		return true;
	}
}
