/*
 * Copyright (c) 2018, Tomas Slusny <slusnucky@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.plugins.npchighlight;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

/**
 * 9Lite: RuneLite's {@code NpcIndicatorsConfig} with only the settings this
 * client implements kept (see {@code docs/THIRD_PARTY.md}). Keys, names,
 * descriptions and defaults are RuneLite's, so a config carried over
 * from RuneLite reads the same. The hull, tile, true tile, south-west tile,
 * south-west true tile, minimap names, menu highlight and respawn timer are
 * here; the outline and outline feather options are not, because nothing here
 * draws a model outline. The pet filter is not offered either: RuneLite asks
 * the NPC definition whether it is a follower, and the 2009 cache this client
 * reads does not carry that flag.
 */
@ConfigGroup(NpcIndicatorsConfig.GROUP)
public interface NpcIndicatorsConfig extends Config
{
	String GROUP = "npcindicators";

	@ConfigItem(
		position = 0,
		keyName = "npcToHighlight",
		name = "NPCs to highlight",
		description = "List of NPC names to highlight. Format: npc1, npc2, npc3 (a * matches any run of characters)"
	)
	default String getNpcToHighlight()
	{
		return "";
	}

	@Alpha
	@ConfigItem(
		position = 1,
		keyName = "npcColor",
		name = "Highlight color",
		description = "Color of the NPC highlight border, menu, and text."
	)
	default Color highlightColor()
	{
		return Color.CYAN;
	}

	@Alpha
	@ConfigItem(
		position = 2,
		keyName = "fillColor",
		name = "Fill color",
		description = "Color of the NPC highlight fill."
	)
	default Color fillColor()
	{
		return new Color(0, 255, 255, 20);
	}

	@ConfigItem(
		position = 3,
		keyName = "borderWidth",
		name = "Border width",
		description = "Width of the highlighted NPC border."
	)
	default double borderWidth()
	{
		return 2;
	}

	@ConfigItem(
		position = 4,
		keyName = "highlightTile",
		name = "Highlight tile",
		description = "Configures whether or not NPC should be highlighted by tile."
	)
	default boolean highlightTile()
	{
		return false;
	}

	@ConfigItem(
		position = 6,
		keyName = "highlightHull",
		name = "Highlight hull",
		description = "Configures whether or not NPC should be highlighted by hull."
	)
	default boolean highlightHull()
	{
		return true;
	}

	@ConfigItem(
		position = 7,
		keyName = "highlightTrueTile",
		name = "Highlight true tile",
		description = "Configures whether or not NPC should be highlighted by true tile."
	)
	default boolean highlightTrueTile()
	{
		return false;
	}

	@ConfigItem(
		position = 8,
		keyName = "highlightSouthWestTile",
		name = "Highlight south west tile",
		description = "Configures whether or not NPC should be highlighted by south western tile."
	)
	default boolean highlightSouthWestTile()
	{
		return false;
	}

	@ConfigItem(
		position = 9,
		keyName = "highlightSouthWestTrueTile",
		name = "Highlight south west true tile",
		description = "Configures whether or not NPC should be highlighted by south western true tile."
	)
	default boolean highlightSouthWestTrueTile()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "drawNames",
		name = "Draw names above NPC",
		description = "Configures whether or not NPC names should be drawn above the NPC."
	)
	default boolean drawNames()
	{
		return false;
	}
	@ConfigItem(
		position = 10,
		keyName = "drawMinimapNames",
		name = "Draw names on minimap",
		description = "Configures whether or not highlighted NPC names should be drawn on the minimap."
	)
	default boolean drawMinimapNames()
	{
		return false;
	}

	/**
	 * RuneLite's menu highlight choices: nothing, only the level, only the name,
	 * or the whole target.
	 */
	enum MenuHighlightStyle
	{
		NONE,
		LEVEL,
		NAME,
		// the whole target
		BOTH
	}

	@ConfigItem(
		position = 11,
		keyName = "highlightMenuStyle",
		name = "Highlight menu style",
		description = "Highlight style in the right-click menu."
	)
	default MenuHighlightStyle highlightMenuStyle()
	{
		return MenuHighlightStyle.NONE;
	}

	@ConfigItem(
		position = 13,
		keyName = "showRespawnTimer",
		name = "Show respawn timer",
		description = "Show respawn timer of tagged NPCs."
	)
	default boolean showRespawnTimer()
	{
		return false;
	}

}
