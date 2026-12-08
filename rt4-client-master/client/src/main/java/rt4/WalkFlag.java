/*
 * 9Lite: keeps the destination flag honest when the player starts a fight.
 *
 * `LoginManager.mapFlagX/Y` is the tile the last walk was sent to. The
 * destination tile indicator and the minimap flag both read it, and it is
 * cleared when the player stands on it (ScriptRunner) or the server says the
 * route is done (CLEAR_MINIMAP_FLAG).
 *
 * A fight is not one of those: the client does not steer the player in combat.
 * The server does, and its combat pulse resets the walking queue when the fight
 * starts (`CombatPulse.start`), so a flag left from a click before the fight
 * describes a walk nobody is taking any more. The tile indicator then sat on
 * the old place for the whole fight - the report that started this class.
 *
 * The server does say when a fight begins: the combat pulse faces its victim
 * every tick and clears the face when it stops, and the local player's own
 * update carries the face entity (`PlayerFlags530.FaceEntity`). So a face where
 * there was none is the start of a fight, and that is when the flag is dropped.
 *
 * A ground click during the fight sets a new flag from its own walk as usual,
 * and that one is kept: only the start of the fight drops the tile from before
 * it. The marker comes back, on the new tile, as soon as the click is walked.
 */
package rt4;

public final class WalkFlag {
	/** Whether the previous frame had the player facing an entity. */
	private static boolean wasFighting = false;

	private WalkFlag() {
	}

	/**
	 * Called once per frame from the game loop, in game. Drops the destination
	 * flag on the frame a fight begins and remembers whether one is on.
	 */
	public static void trackCombat() {
		final boolean fighting = isFighting();
		if (began(fighting, wasFighting) && LoginManager.mapFlagX != 0) {
			if (Boolean.getBoolean("9lite.debugWalk")) {
				System.out.println("WalkFlag: fight began, destination flag "
					+ LoginManager.mapFlagX + "," + LoginManager.mapFlagY + " dropped");
			}
			LoginManager.mapFlagX = 0;
			LoginManager.mapFlagY = 0;
		}
		wasFighting = fighting;
	}

	/**
	 * Whether the local player is facing an entity, which is what a fight looks
	 * like from the client: the server only sends the player's face entity while
	 * a combat pulse is running (talking to an NPC faces a location instead).
	 */
	public static boolean isFighting() {
		return PlayerList.self != null && PlayerList.self.faceEntity != -1;
	}

	/** Whether a fight started between two frames: facing now, not before. */
	public static boolean began(boolean facingNow, boolean facingBefore) {
		return facingNow && !facingBefore;
	}

	/** Forgets the previous frame's state, for a fresh session or a reconnect. */
	public static void reset() {
		wasFighting = false;
	}
}
