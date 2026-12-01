/*
 * 9Lite game object adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.lang.reflect.Proxy;
import net.runelite.api.GameObject;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * A loc snapshot taken from the scene when the client announces a loc change,
 * exposed through RuneLite's {@link GameObject} interface with a dynamic proxy.
 *
 * <p>The loc id, its scene tile and its layer, shape and orientation are real;
 * the model and hull are not bridged, so they answer null.</p>
 */
public final class Rt4GameObjects {
	private Rt4GameObjects() {
	}

	/**
	 * @param plane       the loc's plane
	 * @param sceneX      the loc's scene tile x
	 * @param sceneY      the loc's scene tile y
	 * @param layer       RT4's loc layer (0 wall, 1 wall decor, 2 scenery, 3 ground decor)
	 * @param id          the loc id
	 * @param shape       RT4's loc shape (0-22)
	 * @param orientation RT4's loc rotation (0-3)
	 */
	public static GameObject create(int plane, int sceneX, int sceneY, int layer, int id, int shape,
		int orientation) {
		final WorldPoint worldLocation = Rt4World.tile(plane, sceneX, sceneY);
		final LocalPoint localLocation = new LocalPoint(sceneX * 128 + 64, sceneY * 128 + 64);
		final Point sceneMin = new Point(sceneX, sceneY);
		final Point sceneMax = new Point(sceneX, sceneY);
		final long hash = (long) plane << Rt4TileObjectOffsets.PLANE
			| (long) sceneX << Rt4TileObjectOffsets.X
			| (long) sceneY << Rt4TileObjectOffsets.Y;

		return (GameObject) Proxy.newProxyInstance(
			Rt4GameObjects.class.getClassLoader(),
			new Class<?>[]{GameObject.class},
			(proxy, method, args) ->
			{
				switch (method.getName()) {
					case "getId":
						return id;
					case "getPlane":
						return plane;
					case "getSceneMinLocation":
						return sceneMin;
					case "getSceneMaxLocation":
						return sceneMax;
					case "getWorldLocation":
						return worldLocation;
					case "getLocalLocation":
						return localLocation;
					case "getOrientation":
					case "getModelOrientation":
						return orientation;
					case "getX":
						return sceneX;
					case "getY":
						return sceneY;
					case "getZ":
						return plane;
					case "getConfig":
						return -1;
					case "getHash":
						return hash;
					case "toString":
						return "Rt4GameObject(" + id + " at " + sceneX + "," + sceneY + " layer " + layer
							+ " shape " + shape + ")";
					case "hashCode":
						return System.identityHashCode(proxy);
					case "equals":
						return proxy == args[0];
					default:
						return Rt4Players.defaultValue(method.getReturnType());
				}
			});
	}

	/** RT4's scene coordinates are 7 bits each and 2 bits of plane, as RuneLite packs them. */
	private static final class Rt4TileObjectOffsets {
		static final int Y = 0;
		static final int X = 7;
		static final int PLANE = 14;
	}
}
