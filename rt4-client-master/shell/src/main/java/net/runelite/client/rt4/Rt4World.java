/*
 * 9Lite RT4 coordinate helper (not RuneLite code).
 */
package net.runelite.client.rt4;

import net.runelite.api.coords.WorldPoint;

/**
 * Converts RT4's scene coordinates to RuneLite world coordinates.
 *
 * RT4 keeps everything in scene space and uses {@code Camera.originX/Y} as the
 * world tile the scene starts at, so world = origin + scene.
 */
public final class Rt4World {
	private Rt4World() {
	}

	public static WorldPoint tile(int plane, int sceneX, int sceneY) {
		return new WorldPoint(rt4.Camera.originX + sceneX, rt4.Camera.originY + sceneY, plane);
	}

	/** Converts RT4's 1/128th-tile coordinates to a world tile. */
	public static WorldPoint fine(int plane, int xFine, int yFine) {
		return tile(plane, xFine / 128, yFine / 128);
	}
}
