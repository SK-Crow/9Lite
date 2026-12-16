/*
 * 9Lite quest helper world overlay (not RuneLite code).
 *
 * Draws the marked place in the game view: the red tile highlight, a blue route
 * on the ground from the player to the mark, and a blue 3D arrow over the mark.
 * The route follows the client's own pathfinder around walls and water when the
 * mark is in the loaded scene, and falls back to a straight line when no route
 * is found. The arrow is projected from 3D vertices at the marked tile, so it
 * turns and scales with the camera. When the mark is in the loaded scene but off
 * the game view, or outside the loaded scene, an arrow at the edge of the view
 * points toward it and shows the tile distance. A mark on another plane draws
 * nothing here: the minimap dot and the panel's "floors above/below" line carry
 * it instead.
 */
package net.runelite.client.plugins.questlist;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import rt4.Camera;
import rt4.PathFinder;
import rt4.Player;
import rt4.PlayerList;
import rt4.SceneGraph;

/** The Quest Helper's tile, ground route and arrow in the game view. */
public final class QuestWorldOverlay
{
	/** The marker's colour on the minimap and around the marked tile; RuneLite marks a destination in red. */
	private static final Color MARKER_COLOR = new Color(0xFF3030);
	/** The see-through fill inside the marked tile's outline, so the ground shows through. */
	private static final Color MARKER_FILL = new Color(0xFF3030 | 0x40000000, true);
	/** The marked tile's outline width, in canvas pixels. */
	private static final double MARKER_BORDER = 2.0;

	/** The blue of the ground route, arrow and edge arrow. */
	static final Color GUIDE_COLOR = new Color(0x2F9BFF);
	/** The line's colour, slightly see-through so the ground still shows. */
	private static final Color LINE_COLOR = new Color(0x2F, 0x9B, 0xFF, 190);
	/** The dark outline around the arrow so it reads on grass, sand and stone. */
	private static final Color ARROW_OUTLINE = new Color(0x08203A);
	/** The ground line's width in canvas pixels. */
	private static final int LINE_WIDTH = 2;
	/** Gap between the edge arrow and the edge of the game view. */
	private static final int EDGE_MARGIN = 18;
	/** Length of the edge arrow's triangle in canvas pixels. */
	private static final int EDGE_ARROW_SIZE = 10;

	/** The 3D arrow's geometry, in fine scene units and overhead height units. */
	private static final int ARROW_SHAFT_RADIUS = 14;
	private static final int ARROW_HEAD_RADIUS = 32;
	private static final int ARROW_TOP_HEIGHT = 170;
	private static final int ARROW_SHOULDER_HEIGHT = 100;
	private static final int ARROW_TIP_HEIGHT = 40;

	/** How long a planned route is kept before planning again, in milliseconds. */
	private static final long PATH_REFRESH_MS = 1000L;

	// The cached path: destination first, next to the player last, in scene tiles.
	private static int pathFromSceneX = -1;
	private static int pathFromSceneY = -1;
	private static int pathToSceneX = -1;
	private static int pathToSceneY = -1;
	private static int pathOriginX;
	private static int pathOriginY;
	private static int pathPlane = -1;
	private static long pathAt;
	private static int[] pathX = new int[0];
	private static int[] pathY = new int[0];

	private QuestWorldOverlay()
	{
	}

	/** Draws the marked place, using the player's tile and the current camera. */
	static void paint(OverlayGraphics graphics, QuestPlaces.Place place, QuestListConfig config)
	{
		if (place == null || PlayerList.self == null || place.plane != Player.plane)
		{
			return;
		}
		final int sceneX = place.x - Camera.originX;
		final int sceneY = place.y - Camera.originY;
		final boolean inScene = sceneX >= 0 && sceneY >= 0
			&& sceneX < SceneGraph.SIZE && sceneY < SceneGraph.SIZE;
		final int playerX = Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = Camera.originY + (PlayerList.self.yFine >> 7);
		final int dx = place.x - playerX;
		final int dy = place.y - playerY;

		if (config.worldLine() && inScene)
		{
			drawRoute(graphics, place, sceneX, sceneY, playerX, playerY);
		}
		if (config.worldMarker() && inScene)
		{
			graphics.drawTile(sceneX, sceneY, MARKER_COLOR, MARKER_BORDER, MARKER_FILL);
		}
		if (config.worldArrow())
		{
			if (inScene)
			{
				drawArrowModel(graphics, sceneX, sceneY);
			}
			else
			{
				drawEdgeArrow(graphics, dx, dy);
			}
		}
	}

	/**
	 * Draws the route on the ground from the player to the marked tile. The
	 * client's own pathfinder plans around walls and water when the mark is in
	 * the loaded scene; if no route is found, the straight line is drawn as
	 * before.
	 */
	private static void drawRoute(OverlayGraphics graphics, QuestPlaces.Place place,
		int sceneX, int sceneY, int playerX, int playerY)
	{
		final int playerSceneX = playerX - Camera.originX;
		final int playerSceneY = playerY - Camera.originY;
		if (!planPath(playerSceneX, playerSceneY, sceneX, sceneY))
		{
			drawStraightLine(graphics, place);
			return;
		}
		int previousX = -1;
		int previousY = -1;
		// PathFinder stores the destination first and the tile next to the player
		// last, so walk the array backwards to draw from the player outwards.
		for (int i = pathY.length - 1; i >= 0; i--)
		{
			final int[] point = graphics.project(pathX[i] * 128 + 64, pathY[i] * 128 + 64, 0);
			if (point == null)
			{
				previousX = -1;
				previousY = -1;
				continue;
			}
			if (previousX >= 0)
			{
				graphics.drawLine(previousX, previousY, point[0], point[1], LINE_COLOR, LINE_WIDTH);
			}
			previousX = point[0];
			previousY = point[1];
		}
	}

	/** Plans and caches a route from one scene tile to another, or returns false. */
	private static boolean planPath(int fromX, int fromY, int toX, int toY)
	{
		final long now = System.currentTimeMillis();
		final boolean same = fromX == pathFromSceneX && fromY == pathFromSceneY
			&& toX == pathToSceneX && toY == pathToSceneY
			&& Camera.originX == pathOriginX && Camera.originY == pathOriginY
			&& Player.plane == pathPlane;
		if (same && now - pathAt < PATH_REFRESH_MS)
		{
			return pathY.length > 0;
		}
		pathFromSceneX = fromX;
		pathFromSceneY = fromY;
		pathToSceneX = toX;
		pathToSceneY = toY;
		pathOriginX = Camera.originX;
		pathOriginY = Camera.originY;
		pathPlane = Player.plane;
		pathAt = now;
		pathX = new int[0];
		pathY = new int[0];
		if (Player.plane < 0 || Player.plane >= PathFinder.collisionMaps.length
			|| PathFinder.collisionMaps[Player.plane] == null
			|| fromX < 0 || fromY < 0 || toX < 0 || toY < 0
			|| fromX >= SceneGraph.SIZE || fromY >= SceneGraph.SIZE
			|| toX >= SceneGraph.SIZE || toY >= SceneGraph.SIZE)
		{
			return false;
		}
		if (!PathFinder.planPath(fromX, fromY, toX, toY) || PathFinder.plannedLength <= 0)
		{
			return false;
		}
		final int length = PathFinder.plannedLength;
		pathX = new int[length];
		pathY = new int[length];
		System.arraycopy(PathFinder.plannedX, 0, pathX, 0, length);
		System.arraycopy(PathFinder.plannedY, 0, pathY, 0, length);
		return true;
	}

	/**
	 * A straight line on the ground from the player's tile to the marked tile,
	 * sampled once per tile and projected at terrain height, so it follows slopes.
	 */
	private static void drawStraightLine(OverlayGraphics graphics, QuestPlaces.Place place)
	{
		final int startX = PlayerList.self.xFine;
		final int startY = PlayerList.self.yFine;
		final int endX = ((place.x - Camera.originX) << 7) + 64;
		final int endY = ((place.y - Camera.originY) << 7) + 64;
		final int dx = endX - startX;
		final int dy = endY - startY;
		final int span = Math.max(Math.abs(dx), Math.abs(dy));
		final int steps = Math.max(1, (span + 127) >> 7);
		int[] previous = null;
		for (int i = 0; i <= steps; i++)
		{
			final int xFine = startX + dx * i / steps;
			final int yFine = startY + dy * i / steps;
			final int[] point = graphics.project(xFine, yFine, 0);
			if (point == null)
			{
				previous = null;
				continue;
			}
			if (previous != null)
			{
				graphics.drawLine(previous[0], previous[1], point[0], point[1], LINE_COLOR, LINE_WIDTH);
			}
			previous = point;
		}
	}

	/**
	 * A small 3D arrow over the marked tile: a square shaft, a tapered shoulder
	 * and a point, projected from the tile at several heights so the arrow turns
	 * and scales with the camera. Faces are drawn far-to-near with shading.
	 */
	private static void drawArrowModel(OverlayGraphics graphics, int sceneX, int sceneY)
	{
		final int cx = sceneX * 128 + 64;
		final int cy = sceneY * 128 + 64;
		// N, E, S, W around the tile centre.
		final int[] dirX = {0, 1, 0, -1};
		final int[] dirY = {-1, 0, 1, 0};
		final int[][] top = new int[4][];
		final int[][] shaftBottom = new int[4][];
		final int[][] headBase = new int[4][];
		for (int i = 0; i < 4; i++)
		{
			top[i] = graphics.project(cx + dirX[i] * ARROW_SHAFT_RADIUS, cy + dirY[i] * ARROW_SHAFT_RADIUS, ARROW_TOP_HEIGHT);
			shaftBottom[i] = graphics.project(cx + dirX[i] * ARROW_SHAFT_RADIUS, cy + dirY[i] * ARROW_SHAFT_RADIUS, ARROW_SHOULDER_HEIGHT);
			headBase[i] = graphics.project(cx + dirX[i] * ARROW_HEAD_RADIUS, cy + dirY[i] * ARROW_HEAD_RADIUS, ARROW_SHOULDER_HEIGHT);
		}
		final int[] tip = graphics.project(cx, cy, ARROW_TIP_HEIGHT);
		if (tip == null)
		{
			drawDownArrow(graphics, graphics.projectTile(sceneX, sceneY, 0));
			return;
		}
		for (int i = 0; i < 4; i++)
		{
			if (top[i] == null || shaftBottom[i] == null || headBase[i] == null)
			{
				drawDownArrow(graphics, graphics.projectTile(sceneX, sceneY, 0));
				return;
			}
		}
		final List<Face> faces = new ArrayList<>();
		// Top cap.
		faces.add(face(new int[][]{top[0], top[1], top[2], top[3]}));
		for (int i = 0; i < 4; i++)
		{
			final int next = (i + 1) % 4;
			// Shaft side.
			faces.add(face(new int[][]{top[i], top[next], shaftBottom[next], shaftBottom[i]}));
			// Flat shoulder ring between the shaft and the arrowhead.
			faces.add(face(new int[][]{shaftBottom[i], headBase[i], headBase[next], shaftBottom[next]}));
			// Arrowhead side.
			faces.add(face(new int[][]{headBase[i], headBase[next], tip}));
		}
		faces.sort(Comparator.comparingDouble(f -> f.averageY));
		for (int i = 0; i < faces.size(); i++)
		{
			final Face face = faces.get(i);
			final double t = faces.size() <= 1 ? 0.0 : (double) i / (faces.size() - 1);
			graphics.fillPolygon(face.xs, face.ys, shade(GUIDE_COLOR, 0.65 + 0.55 * t));
			graphics.drawPolygon(face.points, ARROW_OUTLINE);
		}
	}

	private static Face face(int[][] vertices)
	{
		final int[] xs = new int[vertices.length];
		final int[] ys = new int[vertices.length];
		final int[] points = new int[vertices.length * 2];
		double sumY = 0;
		for (int i = 0; i < vertices.length; i++)
		{
			xs[i] = vertices[i][0];
			ys[i] = vertices[i][1];
			points[i * 2] = xs[i];
			points[i * 2 + 1] = ys[i];
			sumY += ys[i];
		}
		return new Face(xs, ys, points, sumY / vertices.length);
	}

	private static Color shade(Color base, double factor)
	{
		final int r = clamp((int) Math.round(base.getRed() * factor), 0, 255);
		final int g = clamp((int) Math.round(base.getGreen() * factor), 0, 255);
		final int b = clamp((int) Math.round(base.getBlue() * factor), 0, 255);
		return new Color(r, g, b, base.getAlpha());
	}

	private static final class Face
	{
		final int[] xs;
		final int[] ys;
		final int[] points;
		final double averageY;

		Face(int[] xs, int[] ys, int[] points, double averageY)
		{
			this.xs = xs;
			this.ys = ys;
			this.points = points;
			this.averageY = averageY;
		}
	}

	/** A blue arrow pointing down at the marked tile, used when the 3D arrow cannot project. */
	private static void drawDownArrow(OverlayGraphics graphics, int[] tilePoint)
	{
		if (tilePoint == null)
		{
			return;
		}
		final int tileX = tilePoint[0];
		final int tileY = tilePoint[1];
		final int tipY = tileY - 6;
		final int[] xs = {tileX, tileX + 8, tileX + 3, tileX + 3, tileX - 3, tileX - 3, tileX - 8};
		final int[] ys = {tipY, tipY - 10, tipY - 10, tipY - 26, tipY - 26, tipY - 10, tipY - 10};
		graphics.fillPolygon(xs, ys, GUIDE_COLOR);
		graphics.drawPolygon(new int[]{
			tileX, tipY,
			tileX + 8, tipY - 10,
			tileX + 3, tipY - 10,
			tileX + 3, tipY - 26,
			tileX - 3, tipY - 26,
			tileX - 3, tipY - 10,
			tileX - 8, tipY - 10,
		}, ARROW_OUTLINE);
	}

	/** A triangle at the edge of the game view pointing toward a mark out of sight. */
	private static void drawEdgeArrow(OverlayGraphics graphics, int dx, int dy)
	{
		if (dx == 0 && dy == 0)
		{
			return;
		}
		final double yaw = Camera.cameraYaw * (Math.PI * 2.0 / 2048.0);
		final double angle = screenAngle(dx, dy, yaw);
		final int[] tip = edgeTip(Camera.viewportX, Camera.viewportY, Camera.viewportWidth,
			Camera.viewportHeight, angle, EDGE_MARGIN);
		if (tip == null)
		{
			return;
		}
		final int[] outline = edgeArrow(angle, tip[0], tip[1], EDGE_ARROW_SIZE + 2);
		graphics.fillPolygon(new int[]{outline[0], outline[2], outline[4]},
			new int[]{outline[1], outline[3], outline[5]}, ARROW_OUTLINE);
		final int[] triangle = edgeArrow(angle, tip[0], tip[1], EDGE_ARROW_SIZE);
		graphics.fillPolygon(new int[]{triangle[0], triangle[2], triangle[4]},
			new int[]{triangle[1], triangle[3], triangle[5]}, GUIDE_COLOR);

		final String label = distanceLabel(dx, dy);
		final int half = Math.max(1, graphics.textWidth(label) / 2);
		final int labelX = clamp(tip[0] - (int) Math.round(Math.sin(angle) * (EDGE_ARROW_SIZE + 18)),
			Camera.viewportX + half + 2, Camera.viewportX + Camera.viewportWidth - half - 2);
		final int labelY = clamp(tip[1] + (int) Math.round(Math.cos(angle) * (EDGE_ARROW_SIZE + 18)),
			Camera.viewportY + graphics.textHeight() + 2,
			Camera.viewportY + Camera.viewportHeight - 2);
		graphics.drawStringCentred(label, labelX, labelY, Color.WHITE, true);
	}

	/**
	 * The screen direction of a world offset: 0 is north/up, and the angle grows
	 * clockwise, as the edge-arrow maths expects. The camera yaw is applied the
	 * same way {@code ScriptRunner.projectToScreen} rotates the point, so the
	 * arrow keeps pointing at the same world tile when the camera turns.
	 */
	public static double screenAngle(double dx, double dy, double yawRadians)
	{
		final double cos = Math.cos(yawRadians);
		final double sin = Math.sin(yawRadians);
		final double screenRight = dx * cos + dy * sin;
		final double screenUp = dy * cos - dx * sin;
		return Math.atan2(screenRight, screenUp);
	}

	/** The point on the game view's inner ellipse in direction {@code angle}, or null with no view. */
	public static int[] edgeTip(int viewportX, int viewportY, int width, int height, double angle, int margin)
	{
		if (width <= 0 || height <= 0)
		{
			return null;
		}
		final int centreX = viewportX + width / 2;
		final int centreY = viewportY + height / 2;
		final double radiusX = Math.max(4, width / 2 - margin);
		final double radiusY = Math.max(4, height / 2 - margin);
		return new int[]{
			centreX + (int) Math.round(Math.sin(angle) * radiusX),
			centreY - (int) Math.round(Math.cos(angle) * radiusY),
		};
	}

	/**
	 * The three corners of an edge arrow, its point at {@code tipX, tipY} and its
	 * base behind it, as x0,y0,x1,y1,x2,y2. The angle is the screen direction
	 * returned by {@link #screenAngle}.
	 */
	public static int[] edgeArrow(double angle, int tipX, int tipY, int size)
	{
		final double outX = Math.sin(angle);
		final double outY = -Math.cos(angle);
		final double sideX = Math.cos(angle);
		final double sideY = Math.sin(angle);
		final double baseX = tipX - outX * size;
		final double baseY = tipY - outY * size;
		final double half = size * 0.7;
		return new int[]{
			tipX, tipY,
			(int) Math.round(baseX + sideX * half), (int) Math.round(baseY + sideY * half),
			(int) Math.round(baseX - sideX * half), (int) Math.round(baseY - sideY * half),
		};
	}

	/** The distance label shown under an edge arrow, in tiles. */
	public static String distanceLabel(int dx, int dy)
	{
		final int tiles = QuestPlaces.distance(dx, dy);
		return tiles == 1 ? "1 tile" : tiles + " tiles";
	}

	private static int clamp(int value, int min, int max)
	{
		return Math.max(min, Math.min(max, value));
	}
}
