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
import java.time.Instant;
import java.util.AbstractMap.SimpleEntry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.JagexColor;
import net.runelite.client.plugins.grounditems.config.DespawnTimerMode;
import net.runelite.client.plugins.grounditems.config.ItemHighlightMode;
import net.runelite.client.plugins.grounditems.config.OwnershipFilterMode;
import net.runelite.client.plugins.grounditems.config.PriceDisplayMode;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.util.QuantityFormatter;
import rt4.Model;
import rt4.RawModel;
import rt4.SceneGraph;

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
	/**
	 * The label's height above the stack's own models, RuneLite's
	 * {@code GroundItemsOverlay.OFFSET_Z}. Note what the height argument of
	 * {@link OverlayGraphics#project} means: it is measured up from the tile
	 * surface (0 is the ground), the same way the client's own overhead text is
	 * projected, not an absolute scene height and not the terrain's height.
	 */
	static final int OFFSET_Z = 20;
	// The 15 pixel gap between each drawn ground item.
	private static final int STRING_GAP = 15;
	// Size of the hidden/highlight boxes
	private static final int RECTANGLE_SIZE = 8;
	// RuneLite's despawn timer colours and pie size
	private static final Color PRIVATE_TIMER_COLOR = Color.GREEN;
	private static final Color PUBLIC_TIMER_COLOR = Color.YELLOW;
	private static final int TIMER_OVERLAY_DIAMETER = 10;
	/**
	 * RuneLite's LIGHT lootbeam model, the light stream from Enakhra's temple.
	 * This cache carries it under the same id RuneLite asks for: 418 vertices,
	 * 392 faces, every face colour 6371, which RuneLite recolours to the beam
	 * colour. Its own alpha is what makes the stream and its sparkles, so the
	 * model is used as it is apart from that recolour.
	 */
	private static final int FULL_TILE = 128;
	private static final int LIGHT_MODEL_ID = 5809;
	/** The model's own colour, the one RuneLite recolours to the beam colour. */
	private static final short BEAM_SOURCE_COLOR = 6371;

	private final GroundItemsPlugin plugin;
	private final GroundItemsConfig config;
	private final StringBuilder itemStringBuilder = new StringBuilder();
	private final Map<Integer, Integer> offsetMap = new HashMap<>();
	/** One built beam model per style and colour. */
	private final Map<Long, Model> beamModels = new HashMap<>();
	private final java.util.Set<Integer> beamsLogged = new java.util.HashSet<>();
	private boolean beamModelMissing;
	private boolean beamModelLogged;
	private boolean beamAddFailedLogged;
	private long lastBeamLog;
	private static final int LIGHT_ANIMATION_ID = 3101;
	private static final long animationStart = System.currentTimeMillis();

	/** Throttles the -D9lite.debugGround label line to one a second. */
	private static long lastLabelLog;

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

				// Beams are real scene models, added before the scene was drawn. Only a
		// cache without the model falls back to the drawn 2D column.
		if (beamModelMissing)
		{
			drawFallbackLootbeams(graphics);
		}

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

			// Coins always carry their amount, even a single coin: the label exists
			// to say how much money is on the floor.
			if (item.getQuantity() > 1 || item.getId() == GroundItemsPlugin.COINS)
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
				GroundItemsPlugin.itemLayerHeight(item.getPlane(), item.getSceneX(), item.getSceneY())
					+ OFFSET_Z);
			if (textPoint == null)
			{
				continue;
			}

			// RuneLite centres the label on the tile: Perspective.getCanvasTextLocation
			// returns the projected point with half the string's width taken off, and
			// the overlay draws from that point. The tile highlight boxes are laid out
			// from the same left edge, which is why the text and its boxes stay
			// together.
			final int stringWidth = graphics.textWidth(itemString);
			final int textX = textPoint[0] - stringWidth / 2;
			final int textY = textPoint[1] - (STRING_GAP * offset);

			if (Boolean.getBoolean("9lite.debugGround") && System.currentTimeMillis() - lastLabelLog > 1000L)
			{
				lastLabelLog = System.currentTimeMillis();
				System.out.println("GroundItems: label \"" + itemString + "\" tile " + item.getSceneX() + ","
					+ item.getSceneY() + " project " + textPoint[0] + "," + textPoint[1]
					+ " draw " + textX + "," + textY + " colour " + Integer.toHexString(color.getRGB())
					+ " width " + stringWidth + " dontShowOverlay " + dontShowOverlay);
			}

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

				if (mouseInBox || mouseInHiddenBox || mouseInHighlightBox)
				{
					graphics.fillRect(itemBounds.x - 1, itemBounds.y - 1, itemBounds.width + 2,
						itemBounds.height + 2, new Color(0, 0, 0, 180));
				}

				drawRectangle(graphics, itemHiddenBox, mouseInHiddenBox ? Color.RED : color, item.hidden, true);
				drawRectangle(graphics, itemHighlightBox, mouseInHighlightBox ? Color.GREEN : color,
					item.highlighted, false);
			}

			graphics.drawStringLeft(itemString, textX, textY, color);

			final DespawnTimerMode timerMode = config.groundItemTimers();
			if (timerMode != DespawnTimerMode.OFF)
			{
				drawDespawnTimer(graphics, item, timerMode, textX, textY, stringWidth);
			}
		}
	}

	/**
	 * RuneLite's despawn timer: the stack's remaining life, in ticks or seconds,
	 * or a pie that drains as it goes. The colour is RuneLite's too - green while
	 * the stack is still private to its owner, yellow once it is public.
	 */
	private void drawDespawnTimer(OverlayGraphics graphics, GroundItem item, DespawnTimerMode mode,
		int textX, int textY, int stringWidth)
	{
		final Instant spawnTime = item.getSpawnTime();
		if (spawnTime == null)
		{
			return;
		}

		final long remaining = spawnTime.toEpochMilli() + GroundItem.DESPAWN_MILLIS
			- System.currentTimeMillis();
		if (remaining <= 0L)
		{
			return;
		}

		final Color timerColor = remaining > GroundItem.PRIVATE_MILLIS
			? PRIVATE_TIMER_COLOR
			: PUBLIC_TIMER_COLOR;

		if (mode == DespawnTimerMode.PIE)
		{
			drawTimerPie(graphics, textX, textY, remaining, timerColor);
			return;
		}

		final String timerText = mode == DespawnTimerMode.SECONDS
			? String.format(" - %.1f", remaining / 1000f)
			: " - " + (remaining / 600L);
		graphics.drawStringLeft(timerText, textX + stringWidth, textY, timerColor);
	}

	/**
	 * The pie half of the timer. RuneLite draws a 10 px circle whose filled
	 * sector shrinks as the stack ages; this client's overlay layer has no arc
	 * call, so the sector is drawn as a polygon of its own outline points.
	 */
	private void drawTimerPie(OverlayGraphics graphics, int textX, int textY, long remaining, Color color)
	{
		final int radius = TIMER_OVERLAY_DIAMETER / 2;
		final int centreX = textX - TIMER_OVERLAY_DIAMETER + radius;
		final int centreY = textY - TIMER_OVERLAY_DIAMETER / 2 + radius;
		final double fraction = Math.min(1.0, remaining / (double) GroundItem.DESPAWN_MILLIS);

		final int steps = Math.max(3, (int) Math.ceil(fraction * 40));
		final int[] xs = new int[steps + 2];
		final int[] ys = new int[steps + 2];
		xs[0] = centreX;
		ys[0] = centreY;
		for (int i = 0; i <= steps; i++)
		{
			// Drained as it ages, starting at twelve o'clock and going clockwise,
			// which is how RuneLite's progress pie is built.
			final double angle = -Math.PI / 2 + 2 * Math.PI * fraction * i / steps;
			xs[i + 1] = centreX + (int) Math.round(Math.cos(angle) * radius);
			ys[i + 1] = centreY + (int) Math.round(Math.sin(angle) * radius);
		}
		graphics.fillPolygon(xs, ys, color);
	}

	/**
	 * Fills and outlines the item's tile, measured in the scene so it follows the
	 * perspective, as RuneLite's tile polygon does.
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

	private static int[] projectedQuad(OverlayGraphics graphics, int sceneX, int sceneY)
	{
		final int[] quad = new int[8];
		final int[][] corners = {{0, 0}, {128, 0}, {128, 128}, {0, 128}};
		for (int i = 0; i < 4; i++)
		{
			final int xFine = sceneX * 128 + corners[i][0];
			final int yFine = sceneY * 128 + corners[i][1];
			final int[] point = graphics.project(xFine, yFine, 0);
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
	 * Adds every visible lootbeam to the scene as a real model, anchored on the
	 * top of the item stack. Called once per frame before the scene is drawn; the
	 * client's temporary scene objects are cleared each frame, so the beam is
	 * simply re-added while the item is there and disappears with it.
	 *
	 * <p>This is RuneLite's own path: its {@code Lootbeam} spawns a game object
	 * with model 5809 and the light-streaming animation. Only a cache without
	 * that model falls back to the drawn 2D column.</p>
	 */
	void addSceneObjects()
	{
		if (beamModelMissing)
		{
			return;
		}

		final int[] player = GroundItemsPlugin.playerTile();
		if (player == null)
		{
			return;
		}

		final long now = System.currentTimeMillis();
		for (Lootbeam beam : plugin.getLootbeams().values())
		{
			if (player[0] != beam.getPlane())
			{
				continue;
			}
			final Color color = beam.getColor();
			if (color != null)
			{
				addBeam(beam.getPlane(), beam.getSceneX(), beam.getSceneY(), beam.getStyle(), color, now);
			}
		}
	}

	/**
	 * Puts one beam model on a tile: standing on the item stack, in the beam's
	 * colour, and posed with the stream's own animation for this moment.
	 */
	private void addBeam(int plane, int sceneX, int sceneY, Lootbeam.Style style, Color color, long now)
	{
		// The stream model is drawn with its own face colours; the beam colour is
		// painted onto every face instead of recolouring one source colour, which
		// only matches OSRS's model, not this cache's.
		final Model model = beamModel(style, color);
		if (model == null)
		{
			return;
		}

		final int xFine = sceneX * 128 + 64;
		final int yFine = sceneY * 128 + 64;
		// Scene space grows downwards, so a height is subtracted to go up: the
		// stack's own height lifts the beam so its flared base sits on the items,
		// the way the client lifts a projectile or a spot animation.
		final int base = GroundItemsPlugin.itemLayerHeight(plane, sceneX, sceneY);
		final int zFine = SceneGraph.getTileHeight(plane, xFine, yFine) - base;

		// RuneLite draws the stream with Enakhra's light-streaming animation,
		// which is what turns the flat ribbon into a moving column of light.
		final Model copy = animate(model, now);
		if (style == Lootbeam.Style.MODERN)
		{
			copy.resize(FULL_TILE, FULL_TILE + 40, FULL_TILE);
		}
		final boolean added = SceneGraph.add(plane, xFine, yFine, zFine, 60, copy, 0, -1L, false);
		if (Boolean.getBoolean("9lite.debugGroundItems") && beamsLogged.add(plane << 16 | sceneX << 8 | sceneY))
		{
			System.out.println("ground-items: beam at tile (" + sceneX + "," + sceneY + ") plane " + plane
				+ " z " + zFine + " colour " + Integer.toHexString(color.getRGB())
				+ " added " + added);
		}
		if (!added && !beamAddFailedLogged)
		{
			beamAddFailedLogged = true;
			System.out.println("ground-items: lootbeam could not be placed at tile ("
				+ sceneX + "," + sceneY + "): the tile is full");
		}
	}

	/**
	 * Returns the stream model posed for this moment with the animation RuneLite
	 * uses (ENAKH_LIGHT_STREAMING). Without it the stream is a flat ribbon that
	 * is all but invisible; the animation is what opens it into a column.
	 */
	private static Model animate(Model model, long now)
	{
		final rt4.SeqType sequence = rt4.SeqTypeList.get(LIGHT_ANIMATION_ID);
		if (sequence == null || sequence.frames == null || sequence.frames.length == 0
			|| sequence.frameDelay == null)
		{
			return model.copyForAnimation(true, true, true);
		}

		int total = 0;
		for (int delay : sequence.frameDelay)
		{
			total += Math.max(1, delay);
		}
		final int cycle = (int) (((now - animationStart) / 20L) % total);
		int frame = 0;
		int elapsed = 0;
		while (frame < sequence.frameDelay.length - 1 && cycle >= elapsed + sequence.frameDelay[frame])
		{
			elapsed += Math.max(1, sequence.frameDelay[frame]);
			frame++;
		}
		return sequence.animateLocSoftware(frame, -1, model, 0, cycle - elapsed);
	}

	/**
	 * Builds (or returns) the beam model for one style and colour. The model is
	 * read from the client's own model archive and recoloured from its source
	 * colour (6371) to the item's colour, exactly as RuneLite's LIGHT style does;
	 * its alpha faces and the animation supply the stream and the sparkles.
	 */
	private Model beamModel(Lootbeam.Style style, Color color)
	{
		if (beamModelMissing)
		{
			return null;
		}

		final long key = (long) style.ordinal() << 32 | (color.getRGB() & 0xFFFFFFL);
		final Model cached = beamModels.get(key);
		if (cached != null)
		{
			return cached;
		}

		final RawModel raw = RawModel.create(rt4.client.js5Archive7, LIGHT_MODEL_ID);
		if (raw == null)
		{
			beamModelMissing = true;
			if (!beamModelLogged)
			{
				beamModelLogged = true;
				System.out.println("ground-items: lootbeam model " + LIGHT_MODEL_ID
					+ " is not in this cache; keeping the 2D lootbeam");
			}
			return null;
		}

		final short hsl = JagexColor.rgbToHSL(color.getRGB() & 0xFFFFFF, 1.0D);
		// RuneLite's LIGHT style recolours the model's one face colour (6371) to
		// the beam colour. This cache's copy of the model carries that same
		// colour and the same alpha faces as the one RuneLite loads, but its
		// faces are mapped to texture 111 instead of being flat-coloured, so the
		// texture references are dropped and the faces take the beam colour. The
		// alpha is left exactly as the model has it: those translucent faces are
		// the stream and its sparkles, and the animation moves them.
		raw.recolor(BEAM_SOURCE_COLOR, hsl);
		for (int i = 0; i < raw.triangleCount; i++)
		{
			if (raw.triangleTextures != null)
			{
				raw.triangleTextures[i] = -1;
			}
			if (raw.triangleTextureIndex != null)
			{
				raw.triangleTextureIndex[i] = -1;
			}
		}
		final Model model = raw.createModel(64, 768, -50, -10, -50);
		// Model space has Y growing downwards, so the stream's -457 minimum is
		// 457 units above its origin: it already stands on the tile, and moving
		// it by -minY would bury it in the ground.
		beamModels.put(key, model);

		if (!beamModelLogged && Boolean.getBoolean("9lite.debugGroundItems"))
		{
			beamModelLogged = true;
			int textured = 0;
			int maxAlpha = 0;
			for (int i = 0; i < raw.triangleCount; i++)
			{
				if (raw.triangleTextures != null && raw.triangleTextures[i] != -1)
				{
					textured++;
				}
				if (raw.triangleAlpha != null)
				{
					maxAlpha = Math.max(maxAlpha, raw.triangleAlpha[i] & 0xFF);
				}
			}
			System.out.println("ground-items: lootbeam model " + LIGHT_MODEL_ID
				+ " loaded: "
				+ raw.vertexCount + " vertices, " + raw.triangleCount + " triangles, "
				+ textured + " textured, max alpha " + maxAlpha + ", x "
				+ model.getMinX() + ".." + model.getMaxX() + ", y " + model.getMinY()
				+ ", z " + model.getMinZ() + ".." + model.getMaxZ()
				+ ", texture " + (raw.triangleTextures == null ? "none" : String.valueOf(raw.triangleTextures[0])));
		}
		return model;
	}

	/**
	 * The old screen-space beam, kept for a cache that has no light-stream
	 * model. It is a column of light over the tile, measured in the scene so it
	 * stays in perspective; MODERN is wide with a bright core, LIGHT is thin.
	 */
	private void drawFallbackLootbeams(OverlayGraphics graphics)
	{
		if (plugin.getLootbeams().isEmpty())
		{
			return;
		}

		final int[] player = GroundItemsPlugin.playerTile();
		if (player == null)
		{
			return;
		}

		final float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 260.0));

		for (Lootbeam beam : plugin.getLootbeams().values())
		{
			if (player[0] != beam.getPlane())
			{
				continue;
			}
			final Color color = beam.getColor();
			if (color == null)
			{
				continue;
			}

			final boolean modern = beam.getStyle() == Lootbeam.Style.MODERN;
			final int base = GroundItemsPlugin.itemLayerHeight(beam.getPlane(), beam.getSceneX(), beam.getSceneY());
			final int height = modern ? 300 : 260;
			final int radius = modern ? 60 : 14;
			final int xFine = beam.getSceneX() * 128 + 64;
			final int yFine = beam.getSceneY() * 128 + 64;

			final int[] centre = graphics.project(xFine, yFine, base);
			final int[] left = graphics.project(xFine - radius, yFine, base);
			final int[] right = graphics.project(xFine + radius, yFine, base);
			if (centre == null || left == null || right == null)
			{
				continue;
			}

			// The top of the beam is usually above the game view when the item is
			// near the player, and the projection rejects points outside it. Shorten
			// the beam until its top is on screen, rather than dropping the whole
			// beam - otherwise the beam is only visible from a distance.
			int topHeight = height;
			int[] top = null;
			while (topHeight >= 40)
			{
				top = graphics.project(xFine, yFine, base + topHeight);
				if (top != null)
				{
					break;
				}
				topHeight -= 20;
			}
			if (top == null)
			{
				continue;
			}

			if (Boolean.getBoolean("9lite.debugGroundItems"))
			{
				System.out.println("ground-items: lootbeam " + beam.getStyle() + " tile=(" + beam.getSceneX()
					+ "," + beam.getSceneY() + ") base=" + base + " top=" + topHeight
					+ " at=(" + centre[0] + "," + centre[1] + ")->" + top[1]);
			}

			// A faint pool of light on the tile, so the beam does not float.
			final int[] north = graphics.project(xFine, yFine - 64, base);
			final int[] south = graphics.project(xFine, yFine + 64, base);
			if (north != null && south != null)
			{
				graphics.fillPolygon(
					new int[]{left[0], north[0], right[0], south[0]},
					new int[]{left[1], north[1], right[1], south[1]},
					withAlpha(color, modern ? 45 : 30));
			}

			final int bodyAlpha = modern ? 55 + (int) (55 * pulse) : 110;
			drawBeam(graphics, left, right, top, 0.18, withAlpha(color, bodyAlpha));

			// The brighter part of the beam, and its white core.
			drawBeam(graphics, left, right, top, 0.11,
				withAlpha(brighten(color), modern ? 55 + (int) (40 * pulse) : 80));
			drawBeam(graphics, left, right, top, 0.03,
				new Color(255, 255, 255, modern ? 35 + (int) (45 * pulse) : 60));
		}
	}

	/**
	 * Fills one tapered slice of a beam: full width at the base, converging to
	 * {@code width} of that width at the top.
	 */
	private static void drawBeam(OverlayGraphics graphics, int[] left, int[] right, int[] top, double width,
		Color color)
	{
		final int dx = (int) ((right[0] - left[0]) * width);
		final int dy = (int) ((right[1] - left[1]) * width);
		graphics.fillPolygon(
			new int[]{left[0], right[0], top[0] + dx, top[0] - dx},
			new int[]{left[1], right[1], top[1] + dy, top[1] - dy}, color);
	}

	private static Color withAlpha(Color color, int alpha)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
	}

	/** A lighter shade of a colour, for the inside of a beam. */
	private static Color brighten(Color color)
	{
		return new Color(
			color.getRed() + (255 - color.getRed()) * 2 / 5,
			color.getGreen() + (255 - color.getGreen()) * 2 / 5,
			color.getBlue() + (255 - color.getBlue()) * 2 / 5,
			color.getAlpha());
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
