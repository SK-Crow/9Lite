/*
 * 9Lite XP drop configuration (not RuneLite code).
 *
 * RuneLite's own XP Drop plugin only recolours and hides the drops the OSRS
 * client draws. This client draws none, so the plugin draws them itself; these
 * are the two things about that drawing a player is likely to want to change.
 */
package net.runelite.client.plugins.xpdrop;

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
		keyName = "dropLifetime",
		name = "Display time",
		description = "Seconds a drop stays on the screen before it disappears (2 to 30).",
		position = 1
	)
	default int dropLifetime() {
		return 8;
	}
}
