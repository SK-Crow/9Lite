/*
 * 9Lite ground markers plugin (not RuneLite code).
 *
 * RuneLite's GroundMarkerPlugin and GroundMarkerOverlay are the behavioural
 * reference: hold Shift while hovering a tile and the menu offers to mark or
 * unmark it, the marks are kept per map region across sessions, and every mark
 * in the scene is drawn as an outlined tile with a translucent fill. Colours,
 * option names, defaults and the section-less layout come from RuneLite's
 * GroundMarkerConfig.
 *
 * How it differs, and why (see docs/PROGRESS.md step 58):
 *
 * - The client has no menu entry objects to append to, only sorted arrays that
 *   the client owns. Rather than append an entry each frame, the "Walk here"
 *   entry is rewritten in place while Shift is held: same tile, same slot, its
 *   action swapped for a 9Lite one the client ignores and its text swapped for
 *   "Mark tile" or "Unmark tile". Releasing Shift puts the walk entry back.
 * - RuneLite keeps a colour and a label per mark, set from a colour picker and
 *   a text input. This client has neither in the shell, so every mark is drawn
 *   in the configured tile colour, which is RuneLite's behaviour for a marker
 *   that has no colour of its own.
 * - RuneLite draws marks on its minimap; this client has a minimap pass for
 *   that (see docs/PROGRESS.md step 64), behind RuneLite's own
 *   "Draw tiles on minimap" option (step 685).
 *
 * Tiles are stored per region the way RuneLite stores them: one config key per
 * region, named "region_<id>" as in RuneLite, holding the region-local
 * coordinates of every mark on the planes of that region.
 */
package net.runelite.client.plugins.groundmarkers;

import com.google.gson.Gson;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.MinimapPainter;
import net.runelite.client.plugins.overlay.MinimapProjection;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Camera;
import rt4.Cs1ScriptRunner;
import rt4.JagString;
import rt4.Keyboard;
import rt4.MiniMenu;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Ground Markers",
	description = "Enable marking of tiles using the Shift key",
	configName = "groundmarkers"
)
public final class GroundMarkerPlugin extends Plugin implements OverlayPainter, MinimapPainter {
	/** RuneLite's config group and region key prefix. */
	private static final String GROUP = GroundMarkerConfig.GROUND_MARKER_CONFIG_GROUP;
	private static final String REGION_PREFIX = "region_";

	/** RuneLite's drawing range: marks further than this from the player are skipped. */
	private static final int MAX_DRAW_DISTANCE = 32;

	/** Same reach as the tile indicators' hovered tile. */
	private static final int HOVER_RADIUS = 14;

	private static final String MARK = "Mark tile";
	private static final String UNMARK = "Unmark tile";

	private static final Gson GSON = new Gson();

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Marks per region id, as region-local x, y and plane, loaded on first use. */
	private final Map<Integer, List<int[]>> regions = new HashMap<>();

	/** The scene tile the "Mark tile" entry currently on the menu stands for. */
	private int markX = -1;
	private int markY = -1;

	public GroundMarkerPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
		overlayLayer.addMinimapPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		overlayLayer.removeMinimapPainter(this);
		regions.clear();
	}

	/**
	 * Keeps the tile under the cursor markable while Shift is held, and puts the
	 * walk entry back when it is released. RuneLite adds a menu entry per frame;
	 * the client's menu here is an array it rebuilds, so the walk entry is
	 * rewritten in place instead - one entry, the same slot, no growth.
	 */
	@Subscribe
	private void onPostMenuSort(PostMenuSort event) {
		final int index = walkEntryIndex();
		if (index < 0) {
			return;
		}
		if (Cs1ScriptRunner.isMenuOpen) {
			// The menu is open and the cursor is over it, not over the tile the
			// menu was opened on: keep the entry as it was and only put the walk
			// back when Shift is released.
			if (!Keyboard.pressedKeys[Keyboard.KEY_SHIFT]
				&& MiniMenu.actions[index] == MiniMenu.LITE_TILE_MARK) {
				restoreWalk(index);
			}
			return;
		}
		if (!Keyboard.pressedKeys[Keyboard.KEY_SHIFT]) {
			if (MiniMenu.actions[index] == MiniMenu.LITE_TILE_MARK) {
				restoreWalk(index);
			}
			return;
		}
		// The client's walk entry holds screen coordinates, not a tile, so the
		// tile under the cursor is found the way the tile indicators find theirs.
		final int[] tile = PlayerList.self == null ? null : overlayLayer.getGraphics().hoveredTile(
			PlayerList.self.xFine >> 7, PlayerList.self.yFine >> 7, HOVER_RADIUS);
		if (tile == null) {
			if (MiniMenu.actions[index] == MiniMenu.LITE_TILE_MARK) {
				restoreWalk(index);
			}
			return;
		}
		markX = tile[0];
		markY = tile[1];
		final boolean marked = isMarked(markX, markY, Player.plane);
		MiniMenu.ops[index] = JagString.parse(marked ? UNMARK : MARK);
		MiniMenu.opBases[index] = JagString.EMPTY;
		MiniMenu.actions[index] = (short) MiniMenu.LITE_TILE_MARK;
		// The entry carries the tile, so the click reads it back from the entry
		// itself instead of depending on when the menu was built. The client
		// rebuilds a walk entry from the mouse every frame and never reads these
		// two for an action it does not dispatch.
		MiniMenu.intArgs1[index] = markX;
		MiniMenu.intArgs2[index] = markY;
	}

	/** The top entry if it is the walk entry, or the one just rewritten. */
	private static int walkEntryIndex() {
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			if (MiniMenu.actions[i] == MiniMenu.WALK_HERE || MiniMenu.actions[i] == MiniMenu.LITE_TILE_MARK) {
				return i;
			}
		}
		return -1;
	}

	/** Puts the client's own walk entry back, as the scene menu builds it. */
	private static void restoreWalk(int index) {
		MiniMenu.ops[index] = MiniMenu.walkText;
		MiniMenu.opBases[index] = JagString.EMPTY;
		MiniMenu.actions[index] = (short) MiniMenu.WALK_HERE;
		MiniMenu.keys[index] = 0L;
	}

	/** Marks or unmarks the tile the clicked entry names. */
	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null || entry.getType() != MenuAction.RUNELITE) {
			return;
		}
		final String option = entry.getOption();
		if (!MARK.equals(option) && !UNMARK.equals(option)) {
			return;
		}
		final int sceneX = entry.getParam0() >= 0 ? entry.getParam0() : markX;
		final int sceneY = entry.getParam1() >= 0 ? entry.getParam1() : markY;
		if (sceneX < 0 || sceneY < 0) {
			return;
		}
		toggle(sceneX, sceneY, Player.plane);
	}

	private void toggle(int sceneX, int sceneY, int plane) {
		final int worldX = Camera.originX + sceneX;
		final int worldY = Camera.originY + sceneY;
		final int regionId = regionId(worldX, worldY);
		final int regionX = worldX & 63;
		final int regionY = worldY & 63;

		final List<int[]> points = new ArrayList<>(points(regionId));
		boolean removed = false;
		for (int i = points.size() - 1; i >= 0; i--) {
			final int[] point = points.get(i);
			if (point.length >= 3 && point[0] == regionX && point[1] == regionY && point[2] == plane) {
				points.remove(i);
				removed = true;
			}
		}
		if (!removed) {
			points.add(new int[]{regionX, regionY, plane});
		}

		final String key = REGION_PREFIX + regionId;
		if (points.isEmpty()) {
			// RuneLite unsets the key rather than storing an empty list, so a
			// region the player has cleared leaves nothing behind.
			configManager.unsetConfiguration(GROUP, key);
		} else {
			configManager.setConfiguration(GROUP, key, GSON.toJson(points));
		}
		regions.put(regionId, points);
	}

	/** Whether the scene tile carries a mark on that plane, for the menu text. */
	private boolean isMarked(int sceneX, int sceneY, int plane) {
		final int worldX = Camera.originX + sceneX;
		final int worldY = Camera.originY + sceneY;
		final int regionX = worldX & 63;
		final int regionY = worldY & 63;
		for (int[] point : points(regionId(worldX, worldY))) {
			if (point.length >= 3 && point[0] == regionX && point[1] == regionY && point[2] == plane) {
				return true;
			}
		}
		return false;
	}

	/** The marks saved for a region, read from the config once and then kept. */
	private List<int[]> points(int regionId) {
		final List<int[]> cached = regions.get(regionId);
		if (cached != null) {
			return cached;
		}
		final List<int[]> points = new ArrayList<>();
		final String json = configManager.getConfiguration(GROUP, REGION_PREFIX + regionId);
		if (json != null && !json.isEmpty()) {
			try {
				final int[][] loaded = GSON.fromJson(json, int[][].class);
				if (loaded != null) {
					for (int[] point : loaded) {
						if (point != null && point.length >= 3) {
							points.add(point);
						}
					}
				}
			} catch (RuntimeException ex) {
				// A hand-edited or older value: keep the region empty rather
				// than failing the draw.
				System.err.println("9Lite: ignoring ground markers for region " + regionId + ": " + ex);
			}
		}
		regions.put(regionId, points);
		return points;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final GroundMarkerConfig config = configManager.getConfig(GroundMarkerConfig.class);
		final Color color = config.markerColor();
		final int opacity = Math.max(0, Math.min(255, config.fillOpacity()));
		final Color fill = new Color(0, 0, 0, opacity);
		final int plane = Player.plane;
		final int playerX = Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = Camera.originY + (PlayerList.self.yFine >> 7);

		for (int regionId : regionsNear(playerX, playerY)) {
			for (int[] point : points(regionId)) {
				if (point[2] != plane) {
					continue;
				}
				final int worldX = ((regionId >> 8) & 0xFF) << 6 | point[0] & 63;
				final int worldY = (regionId & 0xFF) << 6 | point[1] & 63;
				final int dx = worldX - playerX;
				final int dy = worldY - playerY;
				if (dx * dx + dy * dy >= MAX_DRAW_DISTANCE * MAX_DRAW_DISTANCE) {
					continue;
				}
				final int sceneX = worldX - Camera.originX;
				final int sceneY = worldY - Camera.originY;
				if (sceneX < 0 || sceneY < 0 || sceneX > 103 || sceneY > 103) {
					continue;
				}
				graphics.drawTile(sceneX, sceneY, color, config.borderWidth(), fill);
			}
		}
	}

	/**
	 * RuneLite's minimap half of the plugin: one square per mark on the map, in
	 * the same colour as the tile. It runs in the minimap pass, after the client
	 * draws the map, or the map would paint over it.
	 */
	@Override
	public void paintMinimap(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final GroundMarkerConfig config = configManager.getConfig(GroundMarkerConfig.class);
		if (!config.drawTileOnMinimmap()) {
			return;
		}
		final Color color = config.markerColor();
		final int plane = Player.plane;
		final int playerX = Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = Camera.originY + (PlayerList.self.yFine >> 7);

		for (int regionId : regionsNear(playerX, playerY)) {
			for (int[] point : points(regionId)) {
				if (point[2] != plane) {
					continue;
				}
				final int worldX = ((regionId >> 8) & 0xFF) << 6 | point[0] & 63;
				final int worldY = (regionId & 0xFF) << 6 | point[1] & 63;
				final int dx = worldX - playerX;
				final int dy = worldY - playerY;
				if (dx * dx + dy * dy >= MAX_DRAW_DISTANCE * MAX_DRAW_DISTANCE) {
					continue;
				}
				final int sceneX = worldX - Camera.originX;
				final int sceneY = worldY - Camera.originY;
				if (sceneX < 0 || sceneY < 0 || sceneX > 103 || sceneY > 103) {
					continue;
				}
				final int[] dot = MinimapProjection.project(sceneX, sceneY);
				if (dot != null) {
					graphics.fillRect(dot[0] - 2, dot[1] - 2, 4, 4, color);
				}
			}
		}
	}

	/**
	 * The region ids that can hold a mark near the player. Marks are only drawn
	 * within {@link #MAX_DRAW_DISTANCE} of the player, so the two-by-two block of
	 * regions around them is enough; the scene never spans more than that from
	 * the player's own tile.
	 */
	private static Set<Integer> regionsNear(int playerX, int playerY) {
		final Set<Integer> ids = new HashSet<>(4);
		for (int x = playerX - MAX_DRAW_DISTANCE; x <= playerX + MAX_DRAW_DISTANCE; x += MAX_DRAW_DISTANCE) {
			for (int y = playerY - MAX_DRAW_DISTANCE; y <= playerY + MAX_DRAW_DISTANCE; y += MAX_DRAW_DISTANCE) {
				ids.add(regionId(x, y));
			}
		}
		ids.add(regionId(playerX, playerY));
		return ids;
	}

	/** RuneLite's WorldPoint.getRegionID: the map square the tile falls in. */
	private static int regionId(int worldX, int worldY) {
		return (worldX >> 6) << 8 | worldY >> 6;
	}
}
