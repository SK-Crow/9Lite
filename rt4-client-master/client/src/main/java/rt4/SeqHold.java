package rt4;

/**
 * 9Lite: the client-side half of the Door Kicker plugin
 * ({@code net.runelite.client.plugins.doorkicker}), for the kick itself.
 *
 * <p>The plugin plays the kick on the local player, but the server has no idea
 * it is happening: half a second after the door opens it sends the player's
 * animation reset ({@code ANIM -1}) for the interaction it has finished, and
 * {@code Player.animate} stops the kick where it stands - ten frames into a
 * twenty frame animation measured on the local server. The player kicks, the
 * leg drops, and the door then opens into an idle pose.</p>
 *
 * <p>This holds one animation on the local player for the animation's own
 * length: {@code Player.animate} drops a reset, or any sequence of the same or
 * lower priority, while the hold lasts, and {@link #loop()} ends the animation
 * itself when the last frame has had its time, so nothing is left frozen on the
 * last pose. It is cosmetic and client-side only - no packet is sent, and the
 * server's own idea of the player's animation is untouched.</p>
 *
 * <p>A hold belongs to the local player: other players' poses are the server's
 * business, and a second hold replaces the first.</p>
 */
public final class SeqHold {

	/** The animation being kept, or -1 when nothing is held. */
	private static int seqId = -1;
	/** Cycles left before the animation is allowed to be replaced. */
	private static int cycles;

	private SeqHold() {
	}

	/** Keeps one animation on the local player for {@code holdCycles} cycles. */
	public static void hold(int animationId, int holdCycles) {
		seqId = animationId;
		cycles = Math.max(1, holdCycles);
		if (Boolean.getBoolean("9lite.debugKick")) {
			System.out.println("Kick: holding sequence " + animationId + " for " + cycles + " cycles (cycle " + client.loop + ")");
		}
	}

	/**
	 * Whether a server animation change has to be dropped: a reset, or a
	 * sequence that would replace the held one at the same or lower priority.
	 * The held sequence itself is never blocked, so its replay still works.
	 */
	public static boolean blocks(int newSeqId) {
		if (seqId == -1 || newSeqId == seqId) {
			return false;
		}
		if (newSeqId == -1) {
			return true;
		}
		final SeqType held = SeqTypeList.get(seqId);
		final SeqType next = SeqTypeList.get(newSeqId);
		return held != null && next != null && next.priority <= held.priority;
	}

	/**
	 * Runs the hold down by one cycle, and stops the animation once its own
	 * length has played: the last frame is left standing otherwise, because the
	 * reset that would have ended it was dropped.
	 */
	public static void loop() {
		if (seqId == -1) {
			return;
		}
		if (Boolean.getBoolean("9lite.debugKick")) {
			final Player self = PlayerList.self;
			if (self != null) {
				System.out.println("KickSample: cycle " + client.loop + " seq " + self.seqId + " frame " + self.seqFrame
					+ " next " + self.seqNextFrame + " clock " + self.seqDelayClock + " delay " + self.seqDelay
					+ " held " + cycles);
			}
		}
		if (--cycles > 0) {
			return;
		}
		final Player self = PlayerList.self;
		if (self != null && self.seqId == seqId) {
			self.seqId = -1;
		}
		if (Boolean.getBoolean("9lite.debugKick")) {
			System.out.println("Kick: sequence " + seqId + " finished at cycle " + client.loop
				+ (self == null ? "" : ", player seq now " + self.seqId));
		}
		seqId = -1;
		cycles = 0;
	}

	/** Drops the hold; the next animation change from the server applies. */
	public static void clear() {
		seqId = -1;
		cycles = 0;
	}

	/** Whether an animation is being held. */
	public static boolean held() {
		return seqId != -1;
	}

	/** The held animation's id, or -1. */
	public static int heldSeqId() {
		return seqId;
	}

	/** Cycles left on the hold. */
	public static int cyclesLeft() {
		return cycles;
	}
}
