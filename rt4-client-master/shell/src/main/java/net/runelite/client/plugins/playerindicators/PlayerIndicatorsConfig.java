/*
 * 9Lite player indicators config (not RuneLite code).
 *
 * RuneLite's PlayerIndicatorsConfig is the behavioural reference, reduced to
 * what this client can draw: one name list, one highlight colour, a tile fill
 * and the name above the player. Friends, clan, team and party options are not
 * offered because this client has no friends or clan lists to read, and the
 * model hull, minimap names and menu colouring need hooks it does not have.
 */
package net.runelite.client.plugins.playerindicators;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(PlayerIndicatorsConfig.GROUP)
public interface PlayerIndicatorsConfig extends Config
{
	String GROUP = "playerindicators";

	@ConfigItem(
		position = 0,
		keyName = "playersToHighlight",
		name = "Players to highlight",
		description = "List of player names to highlight. Format: player1, player2 (a * matches any run of characters)"
	)
	default String getPlayersToHighlight()
	{
		return "";
	}

	@Alpha
	@ConfigItem(
		position = 1,
		keyName = "playerColor",
		name = "Highlight color",
		description = "Color of the player highlight border and text."
	)
	default Color highlightColor()
	{
		return Color.RED;
	}

	@Alpha
	@ConfigItem(
		position = 2,
		keyName = "fillColor",
		name = "Fill color",
		description = "Color of the player highlight fill."
	)
	default Color fillColor()
	{
		return new Color(255, 0, 0, 20);
	}

	@ConfigItem(
		position = 3,
		keyName = "borderWidth",
		name = "Border width",
		description = "Width of the highlighted player border."
	)
	default double borderWidth()
	{
		return 2;
	}

	@ConfigItem(
		position = 4,
		keyName = "highlightTile",
		name = "Highlight tile",
		description = "Configures whether or not highlighted players are marked by tile."
	)
	default boolean highlightTile()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "drawNames",
		name = "Draw names above players",
		description = "Configures whether or not player names should be drawn above the player."
	)
	default boolean drawNames()
	{
		return true;
	}
	@ConfigItem(
		position = 12,
		keyName = "drawMinimapNames",
		name = "Draw names on minimap",
		description = "Configures whether or not highlighted player names should be drawn on the minimap."
	)
	default boolean drawMinimapNames()
	{
		return false;
	}

	@ConfigItem(
		position = 13,
		keyName = "colorPlayerMenu",
		name = "Colorize player menu",
		description = "Color right-click menu for players."
	)
	default boolean colorPlayerMenu()
	{
		return true;
	}

}
