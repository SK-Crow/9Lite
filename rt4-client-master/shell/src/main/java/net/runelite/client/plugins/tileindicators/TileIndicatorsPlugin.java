/*
 * 9Lite tile indicators plugin (not RuneLite code).
 *
 * RuneLite's TileIndicatorsOverlay is the behavioural reference: one marker for
 * the hovered tile, one for the destination tile and one for the player's true
 * tile, each with its own highlight colour, fill colour and border width, drawn
 * in that order so the true tile ends up on top. The markers are drawn inside
 * the client's frame through OverlayGraphics, with the client's own projection.
 */
package net.runelite.client.plugins.tileindicators;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import plugin.api.API;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Tile Indicators",
	description = "Highlight the tile you are currently moving to",
	configName = "tileindicators",
	// Kept on: the base client draws no walk-target marker (DEFAULTS_DECISION.md).
	enabledByDefault = true
)
public final class TileIndicatorsPlugin extends Plugin implements OverlayPainter {
	/** The scene is 104x104 tiles; this is how far around the player a hover is looked for. */
	private static final int HOVER_RADIUS = 14;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	public TileIndicatorsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final TileIndicatorsConfig config = configManager.getConfig(TileIndicatorsConfig.class);

		if (config.highlightHoveredTile()) {
			final int[] centre = trueTile();
			final int[] hovered = graphics.hoveredTile(centre[0], centre[1], HOVER_RADIUS);
			if (hovered != null) {
				drawTile(graphics, hovered[0], hovered[1], config.highlightHoveredColor(),
					config.hoveredTileBorderWidth(), config.hoveredTileFillColor());
			}
		}

		final int[] current = trueTile();

		if (config.highlightDestinationTile()) {
			// The client's own walk flag is the tile the last walk was sent to: the
			// end of the path, not the next step, and it stays put until the player
			// arrives (ScriptRunner clears it then) or the scene shifts. RuneLite
			// draws the same tile from Client.getLocalDestinationLocation.
			final int[] destination = API.GetMapFlagTile();
			// A walk that ends on the tile the player is already standing on would
			// put both markers on one tile, and two translucent fills over each
			// other come out darker than either. The current tile is the one that
			// matters there, so the destination is left out; hovering still stacks
			// on top of it, as it does on any other tile.
			final boolean sameAsCurrent = config.highlightCurrentTile() && sameTile(destination, current);
			if (destination != null && !sameAsCurrent) {
				drawTile(graphics, destination[0], destination[1], config.highlightDestinationColor(),
					config.destinationTileBorderWidth(), config.destinationTileFillColor());
			}
		}

		if (config.highlightCurrentTile()) {
			drawTile(graphics, current[0], current[1], config.highlightCurrentColor(),
				config.currentTileBorderWidth(), config.currentTileFillColor());
		}
	}

	/**
	 * Whether two scene tiles are the same tile. Null counts as nowhere: a walk
	 * flag that has been cleared matches nothing.
	 */
	public static boolean sameTile(int[] a, int[] b) {
		return a != null && b != null && a[0] == b[0] && a[1] == b[1];
	}

	/**
	 * The tile the game has the player on, rather than the interpolated model
	 * position: RuneLite's "true tile". While a step is queued that is the front of
	 * the movement queue, which the model is still sliding into; standing still the
	 * queue is empty and can still hold the previous tile, so the model's own tile
	 * is the authoritative one.
	 */
	private static int[] trueTile() {
		if (PlayerList.self.movementQueueSize > 0) {
			return new int[]{PlayerList.self.movementQueueX[0], PlayerList.self.movementQueueY[0]};
		}
		return new int[]{PlayerList.self.xFine >> 7, PlayerList.self.yFine >> 7};
	}

	/**
	 * Outlines a scene tile and fills it, at {@code borderWidth} pixels wide. The
	 * four corners are projected at their own terrain heights, so a marker on a
	 * slope follows the ground; a tile with a corner off the game view is skipped.
	 */
	private static void drawTile(OverlayGraphics graphics, int sceneX, int sceneY, Color border,
		double borderWidth, Color fill) {
		final int[] quad = projectedQuad(graphics, sceneX, sceneY);
		if (quad == null) {
			return;
		}
		final int[] xs = {quad[0], quad[2], quad[4], quad[6]};
		final int[] ys = {quad[1], quad[3], quad[5], quad[7]};
		graphics.fillPolygon(xs, ys, fill);
		if (border.getAlpha() <= 0) {
			return;
		}
		final int thickness = Math.max(1, (int) Math.round(borderWidth));
		for (int i = 0; i < 4; i++) {
			final int next = (i + 1) % 4;
			graphics.drawLine(xs[i], ys[i], xs[next], ys[next], border, thickness);
		}
	}

	/**
	 * The tile's four corners in canvas pixels, in the order north west, north
	 * east, south east, south west, or null when any corner is outside the game
	 * view.
	 */
	private static int[] projectedQuad(OverlayGraphics graphics, int sceneX, int sceneY) {
		final int x0 = sceneX * 128;
		final int y0 = sceneY * 128;
		final int[] northWest = graphics.project(x0, y0, 0);
		final int[] northEast = graphics.project(x0 + 128, y0, 0);
		final int[] southEast = graphics.project(x0 + 128, y0 + 128, 0);
		final int[] southWest = graphics.project(x0, y0 + 128, 0);
		if (northWest == null || northEast == null || southEast == null || southWest == null) {
			return null;
		}
		return new int[]{
			northWest[0], northWest[1],
			northEast[0], northEast[1],
			southEast[0], southEast[1],
			southWest[0], southWest[1],
		};
	}

}
