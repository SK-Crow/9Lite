/*
 * 9Lite entity hider config (not RuneLite code).
 *
 * RuneLite's EntityHiderConfig, cut down to what this client can answer. "Hide
 * others" and "Hide local player" are RuneLite's own keys and names; "Hide NPCs"
 * is its hideNPCs.
 *
 * Not offered, because the 2009 client cannot answer them:
 * - "Hide dead NPCs": RuneLite decides death from an NPC's health ratio, which
 *   2009scape never sends.
 * - the friends, clan and team options: the client knows the friends list, but
 *   nothing here distinguishes friends chat from clan chat membership.
 * - "Hide others' 2D": the minimap draws its own dots from the player and NPC
 *   lists rather than from the scene, so hiding a model leaves its dot, the same
 *   as RuneLite's defaults.
 * - projectiles, thralls, pets, random events, world entities: none of these are
 *   tellable apart in this client.
 */
package net.runelite.client.plugins.entityhider;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(EntityHiderConfig.GROUP)
public interface EntityHiderConfig extends Config
{
	String GROUP = "entityhider";

	@ConfigItem(
		position = 1,
		keyName = "hidePlayers",
		name = "Hide others",
		description = "Configures whether or not other players are hidden."
	)
	default boolean hideOthers()
	{
		return false;
	}

	@ConfigItem(
		position = 2,
		keyName = "hideLocalPlayer",
		name = "Hide local player",
		description = "Configures whether or not your player is hidden."
	)
	default boolean hideLocalPlayer()
	{
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "hideNPCs",
		name = "Hide NPCs",
		description = "Configures whether or not NPCs are hidden."
	)
	default boolean hideNPCs()
	{
		return false;
	}
}
