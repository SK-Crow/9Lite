/*
 * 9Lite Hunter plugin (not RuneLite code).
 *
 * Tracks the trap objects 2009scape places in the scene. A trap is born when a
 * known trap scenery id spawns near the player, changes state when the server
 * transforms it (set, catching, caught or failed), and is removed when the
 * scenery despawns or its 100-tick lifetime runs out. Caught traps start a
 * fresh 100-tick countdown, as TrapWrapper does. The panel lists them and the
 * overlay draws their timer above the trap tile.
 *
 * The client is not told who owns a trap, so this tracks every trap scenery
 * object that appears while watching; static net-trap scenery is excluded by
 * object id.
 */
package net.runelite.client.plugins.hunter;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Hunter",
	description = "Show timers for nearby Hunter traps",
	tags = {"hunter", "traps", "timers", "skilling"},
	configName = HunterConfig.GROUP
)
public final class HunterPlugin extends Plugin implements OverlayPainter {
	/** Traps further than this from the player are ignored (scene-load noise). */
	private static final int MAX_DISTANCE = 20;
	/** Ticks after expiry before a trap whose despawn was missed is dropped. */
	private static final int EXPIRY_GRACE_TICKS = 5;

	private static final Color PLACED_COLOR = new Color(0, 255, 255);
	private static final Color CATCHING_COLOR = new Color(255, 255, 0);
	private static final Color CAUGHT_COLOR = new Color(0, 200, 0);
	private static final Color FAILED_COLOR = new Color(255, 64, 64);

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final HunterPanel panel;
	private final Map<Long, HunterTraps.Trap> traps = new LinkedHashMap<>();

	private long currentTick;
	private int originX = Integer.MIN_VALUE;
	private int originY = Integer.MIN_VALUE;

	public HunterPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = new HunterPanel(this);
	}

	@Override
	public void startUp() {
		synchronized (traps) {
			traps.clear();
			originX = Integer.MIN_VALUE;
			originY = Integer.MIN_VALUE;
		}
		overlayLayer.addPainter(this);
		panel.refresh();
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		synchronized (traps) {
			traps.clear();
		}
		panel.refresh();
	}

	public HunterPanel getPanel() {
		return panel;
	}

	/** A copy of the current traps, safe for the sidebar's Swing timer. */
	public List<HunterTraps.Snapshot> snapshot() {
		synchronized (traps) {
			final List<HunterTraps.Snapshot> out = new ArrayList<>(traps.size());
			for (HunterTraps.Trap trap : traps.values()) {
				final long remaining = Math.max(0L, trap.expiresTick - currentTick);
				out.add(new HunterTraps.Snapshot(trap.name, trap.state, trap.sceneX, trap.sceneY,
					trap.plane, remaining, HunterTraps.timeText(remaining)));
			}
			return out;
		}
	}

	private static long key(int plane, int sceneX, int sceneY) {
		return ((long) plane << 32) | ((long) sceneX << 16) | (sceneY & 0xFFFFL);
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event) {
		if (PlayerList.self == null) {
			return;
		}
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null) {
			return;
		}
		final HunterTraps.Info info = HunterTraps.forObject(object.getId());
		if (info == null) {
			return;
		}
		final Point scene = tile.getSceneLocation();
		final int sceneX = scene.getX();
		final int sceneY = scene.getY();
		final int plane = tile.getPlane();
		final int playerX = PlayerList.self.xFine >> 7;
		final int playerY = PlayerList.self.yFine >> 7;
		if (Math.abs(sceneX - playerX) > MAX_DISTANCE || Math.abs(sceneY - playerY) > MAX_DISTANCE) {
			return;
		}
		synchronized (traps) {
			checkOriginLocked();
			final long key = key(plane, sceneX, sceneY);
			HunterTraps.Trap trap = traps.get(key);
			if (trap == null) {
				trap = new HunterTraps.Trap(info.name, info.state, object.getId(), sceneX, sceneY, plane,
					currentTick + HunterTraps.LIFETIME_TICKS);
				traps.put(key, trap);
				System.out.println("Hunter: " + info.name + " " + info.state.label + " at "
					+ sceneX + "," + sceneY);
			} else {
				final boolean wasCaught = trap.state == HunterTraps.State.CAUGHT;
				trap.name = info.name;
				trap.state = info.state;
				trap.objectId = object.getId();
				trap.missingSince = -1L;
				if (info.state == HunterTraps.State.CAUGHT && !wasCaught) {
					trap.expiresTick = currentTick + HunterTraps.LIFETIME_TICKS;
					System.out.println("Hunter: " + info.name + " caught at " + sceneX + "," + sceneY);
				}
			}
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event) {
		if (PlayerList.self == null) {
			return;
		}
		final GameObject object = event.getGameObject();
		final Tile tile = event.getTile();
		if (object == null || tile == null || HunterTraps.forObject(object.getId()) == null) {
			return;
		}
		final Point scene = tile.getSceneLocation();
		synchronized (traps) {
			checkOriginLocked();
			final HunterTraps.Trap trap = traps.get(key(tile.getPlane(), scene.getX(), scene.getY()));
			if (trap != null && trap.objectId == object.getId()) {
				trap.missingSince = currentTick;
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		synchronized (traps) {
			currentTick++;
			checkOriginLocked();
			for (Iterator<Map.Entry<Long, HunterTraps.Trap>> it = traps.entrySet().iterator(); it.hasNext(); ) {
				final HunterTraps.Trap trap = it.next().getValue();
				if (trap.missingSince >= 0 && currentTick > trap.missingSince) {
					it.remove();
				} else if (currentTick > trap.expiresTick + EXPIRY_GRACE_TICKS) {
					it.remove();
				}
			}
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.LOADING
			|| state == GameState.CONNECTION_LOST) {
			synchronized (traps) {
				traps.clear();
				originX = Integer.MIN_VALUE;
				originY = Integer.MIN_VALUE;
			}
		}
	}

	/** Drops traps when the scene moves: their scene coordinates no longer match. */
	private void checkOriginLocked() {
		if (Camera.originX == originX && Camera.originY == originY) {
			return;
		}
		originX = Camera.originX;
		originY = Camera.originY;
		traps.clear();
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final HunterConfig config = configManager.getConfig(HunterConfig.class);
		if (!config.showOverlay() && !config.highlightTraps()) {
			return;
		}
		for (HunterTraps.Snapshot trap : snapshot()) {
			if (trap.plane != Player.plane) {
				continue;
			}
			final Color color = colorFor(trap.state);
			if (config.highlightTraps()) {
				final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 45);
				graphics.drawTile(trap.sceneX, trap.sceneY, color, 2, fill);
			}
			if (config.showOverlay()) {
				final int[] point = graphics.project(trap.sceneX * 128 + 64, trap.sceneY * 128 + 64, 130);
				if (point != null) {
					final String label = trap.name + ": " + trap.state.label + " " + trap.time;
					graphics.drawStringCentred(label, point[0], point[1], color, true);
				}
			}
		}
	}

	private static Color colorFor(HunterTraps.State state) {
		switch (state) {
			case CAUGHT:
				return CAUGHT_COLOR;
			case FAILED:
				return FAILED_COLOR;
			case CATCHING:
				return CATCHING_COLOR;
			default:
				return PLACED_COLOR;
		}
	}
}
