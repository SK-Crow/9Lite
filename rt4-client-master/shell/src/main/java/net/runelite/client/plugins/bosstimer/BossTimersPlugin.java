/*
 * 9Lite Boss Timers plugin (not RuneLite code).
 *
 * RuneLite's Boss Timers plugin watches NpcDespawned, looks the NPC id up in a
 * table of boss spawn times and item icons, and adds a RespawnTimer infobox.
 * This client is not told whether a despawn is a death: the same event fires
 * when a player logs in, loads a region, teleports, or walks far enough from an
 * NPC for 2009scape to remove it. The guards below are the ones NPC Indicators
 * already uses for its tile respawn timer:
 *
 *   1. Only a despawn within 15 tiles of the player is a candidate: past that
 *      2009scape's renderer removes NPCs anyway.
 *   2. Despawns for three ticks after a login or scene load are ignored.
 *   3. A candidate is held for one tick. A spawn of the same boss at the same
 *      place cancels it (a map rebuild or the Giant Mole's dig), so it is not a
 *      death.
 *   4. A player that moves more than 8 tiles in one tick teleported or was moved
 *      by a cutscene; pending candidates are dropped. A scene origin change
 *      drops them too.
 *
 * The respawn time and icon come from 2009scape's own NPC data, generated into
 * {@code bosses.txt}. A boss's earlier timer is replaced when it dies again,
 * the box is removed when its countdown runs out, and all boxes are removed on
 * shutdown or logout.
 */
package net.runelite.client.plugins.bosstimer;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import rt4.Camera;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Boss Timers",
	description = "Show a countdown infobox when a boss dies",
	tags = {"boss", "timer", "respawn", "spawn", "infobox", "pve"},
	configName = "bosstimer",
	enabledByDefault = true
)
public final class BossTimersPlugin extends Plugin {
	/** 2009scape's MapDistance.RENDERING: past this an NPC leaves the scene anyway. */
	private static final int VIEW_RANGE = 15;
	/** One game tick: a candidate has to outlive this to count as a death. */
	private static final long TICK = RespawnTimerBox.TICK_MILLIS;
	/** Tiles the player can cover in one tick is one; this is a teleport. */
	private static final int TELEPORT = 8;
	/** Despawns before this are the login/scene settling, not deaths. */
	private static final long QUIET_TICKS = 3 * TICK;

	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugEvents");

	private final InfoBoxManager infoBoxManager;
	/** Active timers by boss, so one boss has at most one countdown. */
	private final Map<BossData.Boss, RespawnTimerBox> active = new LinkedHashMap<>();
	/** Despawns waiting one tick for confirmation, keyed by NPC index. */
	private final Map<Integer, Pending> pending = new LinkedHashMap<>();

	private int originX = Integer.MIN_VALUE;
	private int originY = Integer.MIN_VALUE;
	private int lastPlayerX = Integer.MIN_VALUE;
	private int lastPlayerY = Integer.MIN_VALUE;
	private long quietUntil;

	/** A despawn that the next tick has to confirm. */
	private static final class Pending {
		private final BossData.Boss boss;
		private final int npcId;
		private final int sceneX;
		private final int sceneY;
		private final long at;

		private Pending(BossData.Boss boss, int npcId, int sceneX, int sceneY, long at) {
			this.boss = boss;
			this.npcId = npcId;
			this.sceneX = sceneX;
			this.sceneY = sceneY;
			this.at = at;
		}
	}

	public BossTimersPlugin(InfoBoxManager infoBoxManager) {
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void startUp() {
		reset();
		settle();
	}

	@Override
	public void shutDown() {
		clearTimers();
		pending.clear();
		resetPosition();
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event) {
		if (PlayerList.self == null) {
			return;
		}
		checkOrigin();
		final long now = System.currentTimeMillis();
		if (now < quietUntil) {
			return;
		}
		final NPC npc = event.getNpc();
		if (npc == null) {
			return;
		}
		final BossData.Boss boss = BossData.forId(npc.getId());
		if (boss == null) {
			return;
		}
		final int sceneX = npc.getLocalLocation().getX() >> 7;
		final int sceneY = npc.getLocalLocation().getY() >> 7;
		final int playerX = PlayerList.self.xFine >> 7;
		final int playerY = PlayerList.self.yFine >> 7;
		if (Math.abs(sceneX - playerX) >= VIEW_RANGE || Math.abs(sceneY - playerY) >= VIEW_RANGE) {
			return;
		}
		pending.put(npc.getIndex(), new Pending(boss, npc.getId(), sceneX, sceneY, now));
		if (DEBUG) {
			System.out.println("Boss Timers: candidate " + boss.name + " id " + npc.getId()
				+ " #" + npc.getIndex() + " at " + sceneX + "," + sceneY);
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event) {
		if (pending.isEmpty()) {
			return;
		}
		checkOrigin();
		final NPC npc = event.getNpc();
		if (npc == null) {
			return;
		}
		final BossData.Boss boss = BossData.forId(npc.getId());
		if (boss == null) {
			return;
		}
		Pending returned = pending.remove(npc.getIndex());
		if (returned != null && returned.boss != boss) {
			pending.put(npc.getIndex(), returned);
			returned = null;
		}
		if (returned == null) {
			for (Iterator<Map.Entry<Integer, Pending>> it = pending.entrySet().iterator(); it.hasNext(); ) {
				final Pending candidate = it.next().getValue();
				if (candidate.boss == boss && Math.abs(candidate.sceneX - (npc.getLocalLocation().getX() >> 7)) <= 2
					&& Math.abs(candidate.sceneY - (npc.getLocalLocation().getY() >> 7)) <= 2) {
					it.remove();
					returned = candidate;
					break;
				}
			}
		}
		if (returned != null && DEBUG) {
			System.out.println("Boss Timers: " + boss.name + " returned before the tick, not a death");
		}
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		checkOrigin();
		if (PlayerList.self == null) {
			return;
		}
		final int playerX = PlayerList.self.xFine >> 7;
		final int playerY = PlayerList.self.yFine >> 7;
		if (lastPlayerX != Integer.MIN_VALUE
			&& (Math.abs(playerX - lastPlayerX) > TELEPORT || Math.abs(playerY - lastPlayerY) > TELEPORT)) {
			if (DEBUG && !pending.isEmpty()) {
				System.out.println("Boss Timers: player jumped, dropping " + pending.size() + " pending");
			}
			pending.clear();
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
			createTimer(entry.getValue().boss, entry.getValue().at, entry.getValue().npcId);
		}

		for (Iterator<Map.Entry<BossData.Boss, RespawnTimerBox>> it = active.entrySet().iterator(); it.hasNext(); ) {
			final Map.Entry<BossData.Boss, RespawnTimerBox> entry = it.next();
			if (!entry.getValue().expiredAt(now)) {
				continue;
			}
			it.remove();
			infoBoxManager.removeInfoBox(entry.getValue());
			System.out.println("Boss Timers: " + entry.getKey().name + " timer ended");
			if (DEBUG) {
				System.out.println("Boss Timers: removed expired timer for " + entry.getKey().name);
			}
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		settle();
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING) {
			clearTimers();
			pending.clear();
			resetPosition();
		}
	}

	private void createTimer(BossData.Boss boss, long despawnedAt, int npcId) {
		final RespawnTimerBox previous = active.remove(boss);
		if (previous != null) {
			infoBoxManager.removeInfoBox(previous);
		}
		final RespawnTimerBox timer = new RespawnTimerBox(boss, despawnedAt);
		active.put(boss, timer);
		infoBoxManager.addInfoBox(timer);
		final int seconds = boss.respawnTicks * 600 / 1000;
		final String display = String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60);
		System.out.println("Boss Timers: " + boss.name + " died (id " + npcId + "), timer " + display);
		if (DEBUG) {
			System.out.println("Boss Timers: added timer for " + boss.name + " ticks " + boss.respawnTicks);
		}
	}

	private void clearTimers() {
		for (RespawnTimerBox timer : active.values()) {
			infoBoxManager.removeInfoBox(timer);
		}
		active.clear();
	}

	private void reset() {
		clearTimers();
		pending.clear();
		resetPosition();
	}

	private void resetPosition() {
		lastPlayerX = Integer.MIN_VALUE;
		lastPlayerY = Integer.MIN_VALUE;
		originX = Integer.MIN_VALUE;
		originY = Integer.MIN_VALUE;
	}

	/** Ignore despawns for a few ticks: login and region loads push a batch out. */
	private void settle() {
		quietUntil = System.currentTimeMillis() + QUIET_TICKS;
	}

	/** A new scene invalidates every NPC in it; pending despawns cannot be deaths. */
	private void checkOrigin() {
		if (Camera.originX == originX && Camera.originY == originY) {
			return;
		}
		originX = Camera.originX;
		originY = Camera.originY;
		if (DEBUG && !pending.isEmpty()) {
			System.out.println("Boss Timers: scene moved, dropping " + pending.size() + " pending");
		}
		pending.clear();
	}
}
