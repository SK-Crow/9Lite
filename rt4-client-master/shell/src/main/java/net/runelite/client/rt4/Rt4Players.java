/*
 * 9Lite player adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.lang.reflect.Proxy;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * A player snapshot taken from RT4's player array, exposed through RuneLite's
 * {@link Player} interface with a dynamic proxy.
 *
 * <p>Name, position, animation and orientation are copied when the event fires,
 * so a pending despawn cannot read a cleared slot. Everything the shell does not
 * bridge yet - composition, health, interactions, spot animations - answers its
 * type's default, the same way the local player proxy in
 * {@code Rt4ClientAdapter} does.</p>
 */
public final class Rt4Players {
	private Rt4Players() {
	}

	public static Player create(rt4.Player player) {
		final String name = player.username == null ? "" : player.username.toString();
		final int plane = rt4.Player.plane;
		final WorldPoint worldLocation = Rt4World.fine(plane, player.xFine, player.yFine);
		final LocalPoint localLocation = new LocalPoint(player.xFine, player.yFine);
		final int animation = player.seqId;
		final int orientation = player.currentAngle;

		return (Player) Proxy.newProxyInstance(
			Rt4Players.class.getClassLoader(),
			new Class<?>[]{Player.class},
			(proxy, method, args) ->
			{
				switch (method.getName()) {
					case "getName":
						return name;
					case "getWorldLocation":
						return worldLocation;
					case "getLocalLocation":
						return localLocation;
					case "getAnimation":
						return animation;
					case "getOrientation":
					case "getCurrentOrientation":
						return orientation;
					case "toString":
						return "Rt4Player(" + name + ")";
					case "hashCode":
						return System.identityHashCode(proxy);
					case "equals":
						return proxy == args[0];
					default:
						return defaultValue(method.getReturnType());
				}
			});
	}

	static Object defaultValue(Class<?> type) {
		if (type == boolean.class) {
			return Boolean.FALSE;
		}
		if (type == byte.class) {
			return (byte) 0;
		}
		if (type == short.class) {
			return (short) 0;
		}
		if (type == int.class) {
			return 0;
		}
		if (type == long.class) {
			return 0L;
		}
		if (type == float.class) {
			return 0F;
		}
		if (type == double.class) {
			return 0D;
		}
		if (type == char.class) {
			return (char) 0;
		}
		return null;
	}
}
