/*
 * 9Lite NPC respawn timers (not RuneLite code).
 *
 * RuneLite's NpcIndicatorsPlugin memorises when a tagged NPC died and counts
 * down the respawn time it has learnt for that NPC. It knows whether the NPC
 * died because the injected client tells it the tick a despawn happened on and
 * because OSRS reuses the NPC's index when it respawns. This client has neither:
 * the NPC update packet simply stops listing the NPC, and the server may hand
 * the respawn a fresh index.
 *
 * So the only signal is the despawn itself, and the only way to know what it
 * means is what happens next: the server drops a dead NPC from the update and
 * sends it again on its respawn tile when the timer is up, so a despawn that
 * comes back a while later is a death, and a despawn that comes back at once
 * (a map rebuild, a region change) is not. The rule is RuneLite's own, run on
 * wall clock time instead of ticks:
 *
 *   1. A despawn within 15 tiles of the player is a candidate. 2009scape only
 *      renders NPCs within 15 tiles (MapDistance.RENDERING), so an NPC that
 *      despawns further out is leaving the scene, not dying.
 *   2. The candidate is held for one tick. If the NPC is back by then it was a
 *      rebuild. If it is not, it died, and its tile is counted down.
 *   3. When the NPC does come back, the time it took is stored per NPC id, so
 *      every later death of that NPC counts down straight away. The first one
 *      after login counts up, because nothing here knows the server's respawn
 *      time until it has seen a cycle.
 */
package net.runelite.client.plugins.npchighlight;

import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import net.runelite.api.NPC;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import rt4.Camera;

/** Counts down the respawn of highlighted NPCs this client saw die. */
public final class NpcRespawns {
	/** 2009scape's MapDistance.RENDERING: past this an NPC leaves the scene anyway. */
	private static final int VIEW_RANGE = 15;
	/** RuneLite's MAX_RESPAWN_TIME_TICKS (500 ticks) is the longest respawn worth believing. */
	private static final long MAX_CYCLE = 500L * 600L;
	/** A cycle this short is a scene rebuild, not a kill. */
	private static final long MIN_CYCLE = 1_000L;
	/** One game tick: a candidate has to outlive this to count as a death. */
	private static final long TICK = 600L;
	/** Tiles the player can cover in one tick is one; this is a teleport. */
	private static final int TELEPORT = 8;
	/** A death whose respawn was never seen is dropped after this. */
	private static final long FORGET = MAX_CYCLE;

	private final Map<Integer, Pending> pending = new HashMap<>();
	private final Map<Integer, Death> dead = new HashMap<>();
	/** How long each NPC id took to come back, in milliseconds. */
	private final Map<Integer, Long> cycles = new HashMap<>();

	private int originX = Integer.MIN_VALUE;
	private int originY = Integer.MIN_VALUE;
	private int lastPlayerX = Integer.MIN_VALUE;
	private int lastPlayerY = Integer.MIN_VALUE;
	/** Despawns before this are the login scene settling, not deaths. */
	private long quietUntil;

	/** A despawn that the next tick has to confirm. */
	private static final class Pending {
		private final int npcId;
		private final int sceneX;
		private final int sceneY;
		private final long at;

		private Pending(int npcId, int sceneX, int sceneY, long at) {
			this.npcId = npcId;
			this.sceneX = sceneX;
			this.sceneY = sceneY;
			this.at = at;
		}
	}

	/** A confirmed death, drawn until it respawns or its time runs out. */
	private static final class Death {
		private final int npcId;
		private final int sceneX;
		private final int sceneY;
		private final long at;

		private Death(Pending pending) {
			this.npcId = pending.npcId;
			this.sceneX = pending.sceneX;
			this.sceneY = pending.sceneY;
			this.at = pending.at;
		}
	}

	/** Called for every NPC that leaves the scene. */
	public void despawned(NPC npc, int playerX, int playerY) {
		checkOrigin();
		final long now = System.currentTimeMillis();
		if (now < quietUntil) {
			return;
		}
		final int sceneX = npc.getLocalLocation().getX() >> 7;
		final int sceneY = npc.getLocalLocation().getY() >> 7;
		if (Math.abs(sceneX - playerX) >= VIEW_RANGE || Math.abs(sceneY - playerY) >= VIEW_RANGE) {
			return;
		}
		pending.put(npc.getIndex(), new Pending(npc.getId(), sceneX, sceneY, now));
	}

	/** Called for every NPC that enters the scene, to time a death it ends. */
	public void spawned(NPC npc) {
		checkOrigin();
		final long now = System.currentTimeMillis();
		final int sceneX = npc.getLocalLocation().getX() >> 7;
		final int sceneY = npc.getLocalLocation().getY() >> 7;

		// A despawn that came back within a tick was a rebuild, not a death.
		final Pending returned = pending.remove(npc.getIndex());
		if (returned == null) {
			final Pending near = removeNear(npc.getId(), sceneX, sceneY);
			if (near != null) {
				record(near.at, npc.getId(), now);
				return;
			}
		}
		else {
			record(returned.at, npc.getId(), now);
			return;
		}

		// Otherwise this ends a death that is being counted down: its tile's
		// timer goes away and the time it took becomes this NPC's respawn time.
		Death ended = dead.remove(npc.getIndex());
		if (ended == null) {
			ended = removeNearDeath(npc.getId(), sceneX, sceneY);
		}
		if (ended != null) {
			record(ended.at, npc.getId(), now);
		}
	}

	/** Learns how long a respawn took, if the cycle is believable. */
	private void record(long despawnedAt, int npcId, long now) {
		final long cycle = now - despawnedAt;
		if (cycle >= MIN_CYCLE && cycle <= MAX_CYCLE) {
			cycles.put(npcId, cycle);
		}
	}

	/** The confirmed death of the same NPC on or next to a tile, if there is one. */
	private Death removeNearDeath(int npcId, int sceneX, int sceneY) {
		for (Iterator<Map.Entry<Integer, Death>> it = dead.entrySet().iterator(); it.hasNext(); ) {
			final Death candidate = it.next().getValue();
			if (candidate.npcId == npcId
				&& Math.abs(candidate.sceneX - sceneX) <= 1 && Math.abs(candidate.sceneY - sceneY) <= 1) {
				it.remove();
				return candidate;
			}
		}
		return null;
	}

	/** The pending despawn of the same NPC on or next to a tile, if there is one. */
	private Pending removeNear(int npcId, int sceneX, int sceneY) {
		for (Iterator<Map.Entry<Integer, Pending>> it = pending.entrySet().iterator(); it.hasNext(); ) {
			final Pending candidate = it.next().getValue();
			if (candidate.npcId == npcId
				&& Math.abs(candidate.sceneX - sceneX) <= 1 && Math.abs(candidate.sceneY - sceneY) <= 1) {
				it.remove();
				return candidate;
			}
		}
		return null;
	}

	/**
	 * Confirms the despawns that did not come back within a tick. A player that
	 * jumps further than {@link #TELEPORT} tiles between ticks has teleported or
	 * been moved by a cutscene, which drops every NPC around them: that is not a
	 * batch of deaths, so the slate is wiped instead.
	 */
	public void tick(int playerX, int playerY) {
		checkOrigin();
		if (lastPlayerX != Integer.MIN_VALUE
			&& (Math.abs(playerX - lastPlayerX) > TELEPORT || Math.abs(playerY - lastPlayerY) > TELEPORT)) {
			pending.clear();
			dead.clear();
		}
		lastPlayerX = playerX;
		lastPlayerY = playerY;

		final long now = System.currentTimeMillis();
		for (Iterator<Map.Entry<Integer, Pending>> it = pending.entrySet().iterator(); it.hasNext(); ) {
			final Map.Entry<Integer, Pending> entry = it.next();
			if (now - entry.getValue().at < TICK) {
				continue;
			}
			it.remove();
			dead.put(entry.getKey(), new Death(entry.getValue()));
		}
	}

	/** Draws the tile and the remaining time of every confirmed death. */
	public void paint(OverlayGraphics graphics, Color border, Color fill, double borderWidth) {
		checkOrigin();
		if (dead.isEmpty()) {
			return;
		}
		final long now = System.currentTimeMillis();
		for (Iterator<Death> it = dead.values().iterator(); it.hasNext(); ) {
			final Death death = it.next();
			final Long cycle = cycles.get(death.npcId);
			final long elapsed = now - death.at;
			// RuneLite stops drawing the moment the respawn is due.
			if (cycle != null ? elapsed >= cycle : elapsed >= FORGET) {
				it.remove();
				continue;
			}
			graphics.drawTile(death.sceneX, death.sceneY, border, borderWidth, fill);
			final int[] point = graphics.projectTile(death.sceneX, death.sceneY, 0);
			if (point == null) {
				continue;
			}
			final String text = cycle != null
				? String.format(Locale.US, "%.1f", (cycle - elapsed) / 1000.0)
				: (elapsed / 1000L) + "s";
			graphics.drawStringCentred(text, point[0], point[1] + graphics.textHeight() / 2, Color.WHITE);
		}
	}

	public void clear() {
		pending.clear();
		dead.clear();
		cycles.clear();
		lastPlayerX = Integer.MIN_VALUE;
		lastPlayerY = Integer.MIN_VALUE;
	}

	/**
	 * Ignore despawns for a few ticks: the login scene and every region load push
	 * a batch of NPCs out and a fresh batch in, which would otherwise all look
	 * like deaths.
	 */
	public void settle() {
		quietUntil = System.currentTimeMillis() + 3 * TICK;
	}

	/**
	 * A new scene invalidates every NPC in it; the learning survives because a
	 * respawn time belongs to the NPC, not to where the player is standing.
	 */
	private void checkOrigin() {
		if (Camera.originX == originX && Camera.originY == originY) {
			return;
		}
		originX = Camera.originX;
		originY = Camera.originY;
		pending.clear();
		dead.clear();
	}
}
