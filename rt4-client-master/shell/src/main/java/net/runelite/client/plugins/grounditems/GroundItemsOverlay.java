/*
 * Copyright (c) 2017, Aria <aria@ar1as.space>
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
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
import java.awt.Rectangle;
import java.util.AbstractMap.SimpleEntry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.runelite.client.plugins.grounditems.config.ItemHighlightMode;
import net.runelite.client.plugins.grounditems.config.OwnershipFilterMode;
import net.runelite.client.plugins.grounditems.config.PriceDisplayMode;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.util.QuantityFormatter;

/**
 * Draws the ground items the plugin collected.
 *
 * <p>The layout follows RuneLite's overlay: the item name, the amount when there
 * is more than one, and the prices, centred on the item's tile; stacks on the
 * same tile are stacked upwards 15 pixels at a time; with the hotkey held, a
 * minus box (hide) and a plus box (highlight) are drawn to the right of each
 * name and clicking them edits the lists. RuneLite draws with {@code Graphics2D};
 * this draws with the client's own rasterisers through {@link OverlayGraphics}.</p>
 */
final class GroundItemsOverlay
{
	/** RuneLite culls items further than 2500 local units from the player. */
	private static final int MAX_LOCAL_DISTANCE = 2500;
	// We must offset the text on the z-axis such that
	// it doesn't obscure the ground items below it.
	private static final int OFFSET_Z = 20;
	// The 15 pixel gap between each drawn ground item.
	private static final int STRING_GAP = 15;
	// Size of the hidden/highlight boxes
	private static final int RECTANGLE_SIZE = 8;

	private final GroundItemsPlugin plugin;
	private final GroundItemsConfig config;
	private final StringBuilder itemStringBuilder = new StringBuilder();
	private final Map<Integer, Integer> offsetMap = new HashMap<>();

	GroundItemsOverlay(GroundItemsPlugin plugin, GroundItemsConfig config)
	{
		this.plugin = plugin;
		this.config = config;
	}

	void render(OverlayGraphics graphics)
	{
		final boolean dontShowOverlay = (config.itemHighlightMode() == ItemHighlightMode.MENU
			|| config.itemHighlightMode() == ItemHighlightMode.NONE
			|| plugin.isHideAll()) && !plugin.isHotKeyPressed();

		if (dontShowOverlay && !config.highlightTiles() && plugin.getLootbeams().isEmpty())
		{
			return;
		}

		final int[] player = GroundItemsPlugin.playerTile();
		if (player == null)
		{
			return;
		}

		offsetMap.clear();
		plugin.setTextBoxBounds(null);
		plugin.setHiddenBoxBounds(null);
		plugin.setHighlightBoxBounds(null);

		final OwnershipFilterMode ownershipFilterMode = config.ownershipFilterMode();
		final Collection<GroundItem> groundItemList = plugin.items();

		for (GroundItem item : groundItemList)
		{
			if (player[0] != item.getPlane()
				|| Math.abs(player[1] - item.getSceneX()) > 20
				|| Math.abs(player[2] - item.getSceneY()) > 20
				|| !plugin.shouldDisplayItem(ownershipFilterMode, item.getOwnership()))
			{
				continue;
			}

			plugin.updateItemColor(item);

			if (!item.highlighted && !plugin.isHotKeyPressed())
			{
				// Do not display hidden items
				if (item.hidden)
				{
					continue;
				}

				// Do not display non-highlighted items
				if (config.showHighlightedOnly())
				{
					continue;
				}
			}

			final Color color = item.color;

			if (config.highlightTiles())
			{
				drawTile(graphics, item, color);
			}

			if (dontShowOverlay)
			{
				continue;
			}

			final int tileKey = GroundItemsPlugin.tileKey(item.getPlane(), item.getSceneX(), item.getSceneY());
			final int offset = offsetMap.merge(tileKey, 1, Integer::sum) - 1;

			itemStringBuilder.append(item.getName());

			if (item.getQuantity() > 1)
			{
				itemStringBuilder.append(" (")
					.append(QuantityFormatter.quantityToStackSize(item.getQuantity()))
					.append(')');
			}

			if (item.getId() != GroundItemsPlugin.COINS)
			{
				final PriceDisplayMode displayMode = config.priceDisplayMode();
				if (displayMode == PriceDisplayMode.BOTH)
				{
					if (item.getGePrice() > 0)
					{
						itemStringBuilder.append(" (GE: ")
							.append(QuantityFormatter.quantityToStackSize(item.getGePrice()))
							.append(" gp)");
					}

					if (item.getHaPrice() > 0)
					{
						itemStringBuilder.append(" (HA: ")
							.append(QuantityFormatter.quantityToStackSize(item.getHaPrice()))
							.append(" gp)");
					}
				}
				else if (displayMode != PriceDisplayMode.OFF)
				{
					final long price = displayMode == PriceDisplayMode.GE
						? item.getGePrice()
						: item.getHaPrice();

					if (price > 0)
					{
						itemStringBuilder
							.append(" (")
							.append(QuantityFormatter.quantityToStackSize(price))
							.append(" gp)");
					}
				}
			}

			final String itemString = itemStringBuilder.toString();
			itemStringBuilder.setLength(0);

			final int[] textPoint = graphics.projectTile(item.getSceneX(), item.getSceneY(),
				item.getTileHeight() + OFFSET_Z);
			if (textPoint == null)
			{
				continue;
			}

			// RuneLite centres the label on the tile: Perspective.getCanvasTextLocation
			// returns the projected point with half the string's width taken off, and the
			// overlay draws from that point. The tile highlight boxes are laid out from the
			// same left edge, which is why the text and its boxes stay together.
			final int stringWidth = graphics.textWidth(itemString);
			final int textX = textPoint[0] - stringWidth / 2;
			final int textY = textPoint[1] - (STRING_GAP * offset);

			if (plugin.isHotKeyPressed())
			{
				final int stringHeight = graphics.textHeight();

				// Item bounds, as in RuneLite
				int x = textX - 2;
				int y = textY - stringHeight - 2;
				int width = stringWidth + 4;
				int height = stringHeight + 4;
				final Rectangle itemBounds = new Rectangle(x, y, width, height);

				// Hidden box
				x += width + 2;
				y = textY - (RECTANGLE_SIZE + stringHeight) / 2;
				width = height = RECTANGLE_SIZE;
				final Rectangle itemHiddenBox = new Rectangle(x, y, width, height);

				// Highlight box
				x += width + 2;
				final Rectangle itemHighlightBox = new Rectangle(x, y, width, height);

				final int mouseX = graphics.getMouseX();
				final int mouseY = graphics.getMouseY();
				final boolean mouseInBox = itemBounds.contains(mouseX, mouseY);
				final boolean mouseInHiddenBox = itemHiddenBox.contains(mouseX, mouseY);
				final boolean mouseInHighlightBox = itemHighlightBox.contains(mouseX, mouseY);

				if (mouseInBox)
				{
					plugin.setTextBoxBounds(new SimpleEntry<>(itemBounds, item));
				}
				else if (mouseInHiddenBox)
				{
					plugin.setHiddenBoxBounds(new SimpleEntry<>(itemHiddenBox, item));
				}
				else if (mouseInHighlightBox)
				{
					plugin.setHighlightBoxBounds(new SimpleEntry<>(itemHighlightBox, item));
				}

				// Draw background if hovering
				if (mouseInBox || mouseInHiddenBox || mouseInHighlightBox)
				{
					graphics.fillRect(itemBounds.x - 1, itemBounds.y - 1, itemBounds.width + 2,
						itemBounds.height + 2, new Color(0, 0, 0, 180));
				}

				// Draw hidden box
				drawRectangle(graphics, itemHiddenBox, mouseInHiddenBox ? Color.RED : color, item.hidden, true);

				// Draw highlight box
				drawRectangle(graphics, itemHighlightBox, mouseInHighlightBox ? Color.GREEN : color,
					item.highlighted, false);
			}

			graphics.drawStringLeft(itemString, textX, textY, color);
		}

		drawLootbeams(graphics);
	}

	/**
	 * RuneLite's tile highlight: the item's colour as the outline over a
	 * translucent black fill.
	 */
	private void drawTile(OverlayGraphics graphics, GroundItem item, Color color)
	{
		final int[] quad = projectedQuad(graphics, item.getSceneX(), item.getSceneY());
		if (quad == null)
		{
			return;
		}
		final Color fill = new Color(0, 0, 0, 50);
		graphics.fillPolygon(new int[]{quad[0], quad[2], quad[4], quad[6]},
			new int[]{quad[1], quad[3], quad[5], quad[7]}, fill);
		for (int i = 0; i < 4; i++)
		{
			final int j = (i + 1) % 4;
			graphics.drawLine(quad[i * 2], quad[i * 2 + 1], quad[j * 2], quad[j * 2 + 1], color);
		}
	}

	/** The four corners of a scene tile, projected at their own terrain heights. */
	private static int[] projectedQuad(OverlayGraphics graphics, int sceneX, int sceneY)
	{
		final int[] quad = new int[8];
		final int[][] corners = {{0, 0}, {128, 0}, {128, 128}, {0, 128}};
		for (int i = 0; i < 4; i++)
		{
			final int xFine = sceneX * 128 + corners[i][0];
			final int yFine = sceneY * 128 + corners[i][1];
			final int height = rt4.SceneGraph.getTileHeight(rt4.Player.plane, xFine, yFine);
			final int[] point = graphics.project(xFine, yFine, height);
			if (point == null)
			{
				return null;
			}
			quad[i * 2] = point[0];
			quad[i * 2 + 1] = point[1];
		}
		return quad;
	}

	/**
	 * Draws a lootbeam as a column of light over its tile. RuneLite spawns a beam
	 * model with an animation instead; RT4 cannot add scene objects, so this is
	 * drawn on the game view at the tile the item is on.
	 */
	private void drawLootbeams(OverlayGraphics graphics)
	{
		if (plugin.getLootbeams().isEmpty())
		{
			return;
		}

		final int time = (int) (System.currentTimeMillis() % 2000L);
		final float pulse = 1.0f - Math.abs(time - 1000) / 1000.0f;
		final int[] player = GroundItemsPlugin.playerTile();

		for (Lootbeam beam : plugin.getLootbeams().values())
		{
			if (player == null || player[0] != beam.getPlane())
			{
				continue;
			}
			final Color color = beam.getColor();
			if (color == null)
			{
				continue;
			}
			final int alpha = (int) (60 + 120 * pulse);
			final int height = 160;
			final int halfWidth = beam.getStyle() == Lootbeam.Style.MODERN ? 9 : 4;
			final int xFine = beam.getSceneX() * 128 + 64;
			final int yFine = beam.getSceneY() * 128 + 64;
			final int base = beam.getTileHeight();
			final int[] bottom = graphics.project(xFine, yFine, base);
			final int[] top = graphics.project(xFine, yFine, base + height);
			if (bottom == null || top == null)
			{
				continue;
			}

			final Color body = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, alpha));
			final Color core = new Color(255, 255, 255, Math.min(255, alpha));

			graphics.fillPolygon(
				new int[]{bottom[0] - halfWidth, bottom[0] + halfWidth, top[0] + halfWidth / 2, top[0] - halfWidth / 2},
				new int[]{bottom[1], bottom[1], top[1], top[1]}, body);
			graphics.fillPolygon(
				new int[]{bottom[0] - halfWidth / 3, bottom[0] + halfWidth / 3, top[0] + halfWidth / 4, top[0] - halfWidth / 4},
				new int[]{bottom[1], bottom[1], top[1], top[1]}, core);
		}
	}

	private void drawRectangle(OverlayGraphics graphics, Rectangle rect, Color color, boolean inList,
		boolean hiddenBox)
	{
		graphics.drawRect(rect.x + 1, rect.y + 1, rect.width, rect.height, Color.BLACK);
		graphics.drawRect(rect.x, rect.y, rect.width, rect.height, color);

		if (inList)
		{
			graphics.fillRect(rect.x, rect.y, rect.width, rect.height, color);
		}

		// Minus symbol
		graphics.drawLine(rect.x + 2, rect.y + (rect.height / 2), rect.x + rect.width - 2,
			rect.y + (rect.height / 2), Color.WHITE);

		if (!hiddenBox)
		{
			// Plus symbol
			graphics.drawLine(rect.x + (rect.width / 2), rect.y + 2, rect.x + (rect.width / 2),
				rect.y + rect.height - 2, Color.WHITE);
		}
	}
}
