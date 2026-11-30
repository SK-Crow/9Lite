/*
 * Copyright (c) 2021, Trevor <https://github.com/Trevor159>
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
package net.runelite.client.plugins.grounditems;

import java.awt.Color;

/**
 * A lootbeam on one tile.
 *
 * <p>RuneLite spawns a real game object with the beam model and animation. RT4
 * has no API for creating scene objects, so this is only the state of the beam
 * (where it is and what colour it is) and {@link GroundItemsOverlay} draws it on
 * the game view instead. The two styles differ in shape and shading, not in
 * model: MODERN is the wide two-tone beam, LIGHT the thin single-tone one.</p>
 */
final class Lootbeam
{
	enum Style
	{
		MODERN,
		LIGHT
	}

	private final int plane;
	private final int sceneX;
	private final int sceneY;
	private final int tileHeight;
	private Color color;
	private Style style;

	Lootbeam(int plane, int sceneX, int sceneY, int tileHeight, Color color, Style style)
	{
		this.plane = plane;
		this.sceneX = sceneX;
		this.sceneY = sceneY;
		this.tileHeight = tileHeight;
		this.color = color;
		this.style = style;
	}

	int getPlane()
	{
		return plane;
	}

	int getSceneX()
	{
		return sceneX;
	}

	int getSceneY()
	{
		return sceneY;
	}

	int getTileHeight()
	{
		return tileHeight;
	}

	Color getColor()
	{
		return color;
	}

	void setColor(Color color)
	{
		this.color = color;
	}

	Style getStyle()
	{
		return style;
	}

	void setStyle(Style style)
	{
		this.style = style;
	}
}
