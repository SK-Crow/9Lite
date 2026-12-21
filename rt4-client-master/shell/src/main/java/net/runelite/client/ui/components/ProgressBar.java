/*
 * Copyright (c) 2018, Psikoi <https://github.com/psikoi>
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
package net.runelite.client.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.util.Collections;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.shadowlabel.JShadowedLabel;

/**
 * A progress bar to be displayed underneath the GE offer item panels
 */
public class ProgressBar extends DimmableJPanel
{
	private static final Color DIVIDER_LIGHT_COLOR = new Color(205, 205, 205);
	private static final Color DIVIDER_DARK_COLOR = new Color(20, 20, 20);

	private int maximumValue;
	private int value;
	private List<Integer> positions = Collections.emptyList();

	private final JLabel leftLabel = new JShadowedLabel();
	private final JLabel rightLabel = new JShadowedLabel();
	private final JLabel centerLabel = new JShadowedLabel();
	private String centerLabelText = "";
	private String dimmedText = "";

	public ProgressBar()
	{
		setLayout(new GridLayout(1, 3));
		// The background color should be overridden
		setBackground(Color.GREEN.darker());
		setForeground(Color.GREEN.brighter());

		// 9Lite: JLabel centres the font's whole line box, not the glyphs it draws,
		// and the ascent carries the empty space above the capitals. With the same
		// inset above and below, the text therefore sits low by
		// ascent - capHeight - descent pixels, which is why RuneLite's 2 px top
		// inset works on its own font but not on the shell's substitute. Measure
		// the cap height and put that difference in the bottom inset instead, so
		// the capitals are centred in the bar whatever font is used, and make the
		// bar exactly tall enough to hold them.
		final Font font = FontManager.getRunescapeSmallFont();
		final FontMetrics metrics = getFontMetrics(font);
		final int capHeight = capHeight(font);
		final int topInset = Math.max(0, metrics.getDescent() + capHeight - metrics.getAscent());
		final int bottomInset = Math.max(0, metrics.getAscent() - capHeight - metrics.getDescent());
		setPreferredSize(new Dimension(100, Math.max(16, metrics.getHeight() + topInset + bottomInset)));

		leftLabel.setFont(font);
		leftLabel.setForeground(Color.WHITE);
		leftLabel.setBorder(new EmptyBorder(topInset, 5, bottomInset, 0));

		rightLabel.setFont(font);
		rightLabel.setForeground(Color.WHITE);
		rightLabel.setHorizontalAlignment(SwingConstants.RIGHT);
		rightLabel.setBorder(new EmptyBorder(topInset, 0, bottomInset, 5));

		centerLabel.setFont(font);
		centerLabel.setForeground(Color.WHITE);
		centerLabel.setHorizontalAlignment(SwingConstants.CENTER);
		centerLabel.setBorder(new EmptyBorder(topInset, 0, bottomInset, 0));

		// Adds components to be automatically redrawn when paintComponents is called
		add(leftLabel);
		add(centerLabel);
		add(rightLabel);
	}

	/** The height of a capital letter's ink above the baseline, in pixels. */
	private static int capHeight(Font font)
	{
		FontRenderContext context = new FontRenderContext(null, true, false);
		GlyphVector glyphs = font.createGlyphVector(context, "H");
		return Math.max(1, -glyphs.getPixelBounds(context, 0, 0).y);
	}

	@Override
	public void paint(Graphics g)
	{
		int percentage = getPercentage();
		int topWidth = (int) (getSize().width * (percentage / 100f));

		super.paint(g);
		g.setColor(getForeground());
		g.fillRect(0, 0, topWidth, getHeight());

		for (final Integer position : positions)
		{
			final int xCord = getSize().width * position / maximumValue;
			if (xCord > 0 && xCord < getSize().width)
			{
				// 9Lite (step 845): a divider has to read on the fill and on the
				// empty part of the bar, so it is a light line with a dark one
				// beside it, over the whole height.
				g.setColor(DIVIDER_LIGHT_COLOR);
				g.fillRect(xCord - 1, 0, 1, getHeight());
				g.setColor(DIVIDER_DARK_COLOR);
				g.fillRect(xCord, 0, 2, getHeight());
				g.setColor(getForeground());
			}
		}

		super.paintComponents(g);
	}

	@Override
	public void setDimmed(boolean dimmed)
	{
		super.setDimmed(dimmed);

		if (dimmed)
		{
			leftLabel.setForeground(Color.GRAY);
			rightLabel.setForeground(Color.GRAY);
			centerLabel.setText(dimmedText);
		}
		else
		{
			leftLabel.setForeground(Color.WHITE);
			rightLabel.setForeground(Color.WHITE);
			centerLabel.setText(centerLabelText);
		}
	}

	public void setLeftLabel(String txt)
	{
		leftLabel.setText(txt);
	}

	public void setRightLabel(String txt)
	{
		rightLabel.setText(txt);
	}

	public void setCenterLabel(String txt)
	{
		centerLabelText = txt;
		centerLabel.setText(isDimmed() ? dimmedText : txt);
	}

	public void setDimmedText(String txt)
	{
		dimmedText = txt;
		centerLabel.setText(isDimmed() ? txt : centerLabelText);
	}

	public int getPercentage()
	{
		if (maximumValue == 0)
		{
			return 0;
		}

		return (value * 100) / maximumValue;
	}

	public void setMaximumValue(int maximumValue)
	{
		this.maximumValue = maximumValue;
		repaint();
	}

	public void setValue(int value)
	{
		this.value = value;
		repaint();
	}

	public void setPositions(List<Integer> positions)
	{
		this.positions = positions;
		repaint();
	}
}
