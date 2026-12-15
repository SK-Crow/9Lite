/*
 * 9Lite XP drop configuration (not RuneLite code).
 *
 * RuneLite's own XP Drop plugin only recolours and hides the drops the OSRS
 * client draws. This client draws none, so the plugin draws them itself; these
 * are the things about that drawing a player is likely to want to change.
 * RuneLite's "Standard color" is here; its prayer colours are not, because
 * this client cannot tell which prayer is active.
 */
package net.runelite.client.plugins.xpdrop;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("xpdrop")
public interface XpDropConfig extends Config {
	@ConfigItem(
		keyName = "hideSkillIcons",
		name = "Hide skill icons",
		description = "Show the experience amount without its skill icon.",
		position = 0
	)
	default boolean hideSkillIcons() {
		return false;
	}

	@ConfigItem(
		keyName = "standardColor",
		name = "Standard color",
		description = "XP drop color when no prayer is active.",
		position = 1
	)
	default Color standardColor() {
		return Color.WHITE;
	}

	@ConfigItem(
		keyName = "dropLifetime",
		name = "Display time",
		description = "Seconds a drop stays on the screen before it disappears (2 to 30).",
		position = 2
	)
	default int dropLifetime() {
		return 3;
	}

	@ConfigItem(
		keyName = "fakeXpDropDelay",
		name = "Fake XP drop delay",
		description = "Configures how many ticks should pass between fake XP drops, 0 to disable.",
		position = 3
	)
	default int fakeXpDropDelay() {
		return 0;
	}
}
