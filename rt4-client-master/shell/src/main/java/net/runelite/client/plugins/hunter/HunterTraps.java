/*
 * 9Lite Hunter trap data (not RuneLite code).
 *
 * 2009scape turns a placed trap into scenery object ids through Traps.java,
 * TrapSetting, DeadfallSetting and NetTrapSetting. The placed id is the
 * setting's first object, a catch briefly shows a catching id and then the
 * node's final (caught) id, and a failed catch shows the fail id. Each trap
 * lives for 100 game ticks (60 seconds at 600 ms/tick), counted from placement
 * and started again when a catch finishes.
 *
 * Net trap "original" and "net" ids are normal map scenery, so they are left
 * out of the table; only the trap states the server spawns are tracked.
 */
package net.runelite.client.plugins.hunter;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class HunterTraps {
	/** How long a trap lasts, in game ticks, as TrapWrapper sets it. */
	public static final int LIFETIME_TICKS = 100;

	public enum State {
		PLACED("Set"),
		CATCHING("Catching"),
		CAUGHT("Caught"),
		FAILED("Failed");

		public final String label;

		State(String label) {
			this.label = label;
		}
	}

	/** The type and state an object id stands for. */
	public static final class Info {
		public final String name;
		public final State state;

		Info(String name, State state) {
			this.name = name;
			this.state = state;
		}
	}

	/** A copy of one live trap for the panel and overlay. */
	public static final class Snapshot {
		public final String name;
		public final State state;
		public final int sceneX;
		public final int sceneY;
		public final int plane;
		public final long remainingTicks;
		public final String time;

		Snapshot(String name, State state, int sceneX, int sceneY, int plane,
			long remainingTicks, String time) {
			this.name = name;
			this.state = state;
			this.sceneX = sceneX;
			this.sceneY = sceneY;
			this.plane = plane;
			this.remainingTicks = remainingTicks;
			this.time = time;
		}
	}

	/** One tracked trap at a scene tile. */
	public static final class Trap {
		public final int sceneX;
		public final int sceneY;
		public final int plane;
		public String name;
		public State state;
		public int objectId;
		public long expiresTick;
		public long missingSince = -1L;

		Trap(String name, State state, int objectId, int sceneX, int sceneY, int plane,
			long expiresTick) {
			this.name = name;
			this.state = state;
			this.objectId = objectId;
			this.sceneX = sceneX;
			this.sceneY = sceneY;
			this.plane = plane;
			this.expiresTick = expiresTick;
		}
	}

	private static final Map<Integer, Info> BY_OBJECT = new HashMap<>();

	static {
		final String bird = "Bird snare";
		add(19175, bird, State.PLACED);
		add(19174, bird, State.FAILED);
		for (int id : new int[]{19179, 19183, 19185, 19181, 19177, 28931}) {
			add(id, bird, State.CATCHING);
		}
		for (int id : new int[]{19180, 19184, 19186, 19182, 19178, 28930}) {
			add(id, bird, State.CAUGHT);
		}

		final String box = "Box trap";
		add(19187, box, State.PLACED);
		add(19192, box, State.FAILED);
		add(19188, box, State.CATCHING);
		add(19189, box, State.CAUGHT);

		add(19333, "Rabbit snare", State.PLACED);

		final String imp = "Imp box";
		add(19223, imp, State.PLACED);
		add(19224, imp, State.FAILED);
		add(19226, imp, State.CAUGHT);

		final String deadfall = "Deadfall";
		add(28937, deadfall, State.PLACED);
		add(19206, deadfall, State.PLACED);
		for (int id : new int[]{19213, 19214, 19211, 19212, 19208, 19209, 19210, 28939, 28940}) {
			add(id, deadfall, State.CATCHING);
		}
		for (int id : new int[]{19218, 19217, 19216, 28941}) {
			add(id, deadfall, State.CAUGHT);
		}

		final String net = "Net trap";
		// Bent: placed.
		for (int id : new int[]{19678, 28563, 19650, 19662, 19670}) {
			add(id, net, State.PLACED);
		}
		// Failing / failed.
		for (int id : new int[]{19676, 19677, 28752, 28753, 19657, 19656, 19660, 19661, 19668, 19669}) {
			add(id, net, State.FAILED);
		}
		for (int id : new int[]{19674, 28750, 19655, 19658, 19666}) {
			add(id, net, State.CATCHING);
		}
		for (int id : new int[]{19675, 28751, 19654, 19659, 19667}) {
			add(id, net, State.CAUGHT);
		}
	}

	private HunterTraps() {
	}

	private static void add(int id, String name, State state) {
		BY_OBJECT.put(id, new Info(name, state));
	}

	/** The trap type and state for a scenery object id, or null. */
	public static Info forObject(int objectId) {
		return BY_OBJECT.get(objectId);
	}

	/** mm:ss for a number of remaining game ticks. */
	public static String timeText(long remainingTicks) {
		final long seconds = Math.max(0L, remainingTicks) * 600L / 1000L;
		return String.format(Locale.US, "%d:%02d", seconds / 60L, seconds % 60L);
	}
}
