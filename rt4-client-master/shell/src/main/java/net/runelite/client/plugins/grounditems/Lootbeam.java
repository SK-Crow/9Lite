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
 * <p>RuneLite spawns a real game object with the beam model (5809) and the
 * light-streaming animation, then recolours the model's one face colour to the
 * beam's colour: the different colours are not different models, one model is
 * recoloured. {@link GroundItemsOverlay} inserts the same model into this
 * client's scene each frame, recoloured the same way, because RT4's scene
 * objects live for a frame. LIGHT is that model as it is; MODERN is the same
 * stream scaled, because 2009scape's cache does not carry RuneLite's newer
 * MODERN model (43330).</p>
 */
public final class Lootbeam
{
	/**
	 * Public because {@link GroundItemsConfig} returns it: the config proxy is
	 * generated in {@code com.sun.proxy}, which cannot see a package-private type.
	 */
	public enum Style
	{
		MODERN,
		LIGHT
	}

	private final int plane;
	private final int sceneX;
	private final int sceneY;
	private Color color;
	private Style style;

	Lootbeam(int plane, int sceneX, int sceneY, Color color, Style style)
	{
		this.plane = plane;
		this.sceneX = sceneX;
		this.sceneY = sceneY;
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
