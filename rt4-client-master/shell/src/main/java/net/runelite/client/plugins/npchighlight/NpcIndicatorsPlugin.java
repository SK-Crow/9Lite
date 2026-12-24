/*
 * 9Lite NPC indicators plugin (not RuneLite code).
 *
 * RuneLite's NpcIndicatorsPlugin is the behavioural reference: a list of NPC
 * names from the config is matched against the NPCs in the scene (wildcards
 * allowed), and every match can get a model hull, a tinted tile, its true tile
 * footprint, its south-west tile or south-west true tile, and its name above it,
 * all through the same overlay layer and client projection as the other 9Lite
 * overlays. RuneLite's respawn timer is here too: the client
 * hands over the NPC spawns and despawns, and {@link NpcRespawns} turns them
 * into a countdown on the tile the NPC died on.
 */
package net.runelite.client.plugins.npchighlight;

import java.awt.Color;
import java.util.List;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.NameList;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.MinimapPainter;
import net.runelite.client.plugins.overlay.MinimapProjection;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.Text;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "NPC Indicators",
	description = "Highlight NPCs by name",
	tags = {"npc", "highlight", "respawn", "timers"},
	configName = "npcindicators"
)
public final class NpcIndicatorsPlugin extends Plugin implements OverlayPainter, MinimapPainter
{
	/**
	 * How far above the NPC's tile the name is drawn. The client's projection
	 * takes a world height and subtracts it from the tile's own height, so a
	 * positive value lifts the text above the ground (0 sits on it).
	 */
	private static final int NAME_HEIGHT = 140;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final NpcRespawns respawns = new NpcRespawns();

	public NpcIndicatorsPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp()
	{
		overlayLayer.addPainter(this);
		overlayLayer.addMinimapPainter(this);
		overlayLayer.addHullConsumer(this);
		respawns.settle();
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
		overlayLayer.removeMinimapPainter(this);
		overlayLayer.removeHullConsumer(this);
		respawns.clear();
	}

	/**
	 * RuneLite puts NPC highlights above ground item labels, so a respawn
	 * countdown on a tile with drops on it stays readable.
	 */
	@Override
	public int paintOrder()
	{
		return 1;
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}

		final NpcIndicatorsConfig config = configManager.getConfig(NpcIndicatorsConfig.class);
		final List<String> wanted = NameList.parse(config.getNpcToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}

		final Color color = config.highlightColor();
		final Color fill = config.fillColor();
		final int borderWidth = Math.max(1, (int) Math.round(config.borderWidth()));
		final boolean hull = config.highlightHull();
		final boolean tiles = config.highlightTile();
		final boolean trueTiles = config.highlightTrueTile();
		final boolean southWestTiles = config.highlightSouthWestTile();
		final boolean southWestTrueTiles = config.highlightSouthWestTrueTile();
		final boolean names = config.drawNames();

		// The client's NPC array is indexed by entity index and mostly empty; the
		// null check is what the loop mostly does, so walking it every frame costs
		// far less than tracking spawns and having to keep the tag list in sync.
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || npc.type.name == null)
			{
				continue;
			}

			final String name = npc.type.name.toString();
			if (!NameList.matchesAny(wanted, name))
			{
				continue;
			}

			// RuneLite outlines the model itself; the client hands over the projected
			// hull of the body it drew this frame.
			if (hull)
			{
				graphics.drawPolygon(overlayLayer.hullFor(npc), color);
			}

			final int size = Math.max(1, npc.getSize());
			if (tiles)
			{
				// The NPC's own coordinates are inside the tile, so the tile is found
				// by rounding down; the marker is drawn from the tile, not the entity.
				graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, borderWidth, fill);
			}

			if (trueTiles)
			{
				final int[] southWest = trueTile(npc, size);
				graphics.drawTileArea(southWest[0], southWest[1], size, color, borderWidth, fill);
			}

			if (southWestTiles)
			{
				// RuneLite shifts the actor's local position back by half its
				// footprint: the centre minus (size - 1)/2 tiles is the south-west
				// corner of the body it is drawing.
				final int swX = (npc.xFine - (size - 1) * 64) >> 7;
				final int swY = (npc.yFine - (size - 1) * 64) >> 7;
				graphics.drawTile(swX, swY, color, borderWidth, fill);
			}

			if (southWestTrueTiles)
			{
				final int[] southWest = trueTile(npc, size);
				graphics.drawTile(southWest[0], southWest[1], color, borderWidth, fill);
			}

			if (names)
			{
				final int[] point = graphics.project(npc.xFine, npc.yFine, NAME_HEIGHT);
				if (point != null)
				{
					graphics.drawStringCentred(name, point[0], point[1], color);
				}
			}
		}

		if (config.showRespawnTimer())
		{
			respawns.paint(graphics, color, fill, borderWidth);
		}
	}

	/**
	 * The tile the game has the NPC on, rather than the interpolated model
	 * position: RuneLite's true tile, and the south-west corner of its footprint.
	 * While a step is queued that is the front of the movement queue; standing
	 * still the model's centre minus half its footprint is the same tile.
	 */
	private static int[] trueTile(rt4.Npc npc, int size)
	{
		if (npc.movementQueueSize > 0)
		{
			return new int[]{npc.movementQueueX[0], npc.movementQueueY[0]};
		}
		return new int[]{(npc.xFine - size * 64) >> 7, (npc.yFine - size * 64) >> 7};
	}

	/**
	 * RuneLite's respawn timer, first half: a despawn inside the server's render
	 * distance is held until the next tick, because a scene or region rebuild
	 * despawns and respawns the same NPC immediately.
	 */
	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (PlayerList.self == null || !timersOn())
		{
			return;
		}
		final NPC npc = event.getNpc();
		if (NameList.matchesAny(NameList.parse(config().getNpcToHighlight()), npc.getName()))
		{
			respawns.despawned(npc, PlayerList.self.xFine >> 7, PlayerList.self.yFine >> 7);
		}
	}

	/** The respawn half: an NPC that comes back ends its countdown and teaches its time. */
	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		if (!timersOn())
		{
			return;
		}
		respawns.spawned(event.getNpc());
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		respawns.tick(PlayerList.self.xFine >> 7, PlayerList.self.yFine >> 7);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		respawns.settle();
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			respawns.clear();
		}
	}

	private NpcIndicatorsConfig config()
	{
		return configManager.getConfig(NpcIndicatorsConfig.class);
	}

	private boolean timersOn()
	{
		return config().showRespawnTimer();
	}
	/**
	 * RuneLite's NPC minimap names: the name of every highlighted NPC above its
	 * dot on the map, in the highlight colour, drawn in the minimap pass.
	 */
	@Override
	public void paintMinimap(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		final NpcIndicatorsConfig config = configManager.getConfig(NpcIndicatorsConfig.class);
		if (!config.drawMinimapNames())
		{
			return;
		}
		final List<String> wanted = NameList.parse(config.getNpcToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}
		final Color color = config.highlightColor();

		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || npc.type.name == null)
			{
				continue;
			}
			final String name = npc.type.name.toString();
			if (!NameList.matchesAny(wanted, name))
			{
				continue;
			}
			final int[] point = MinimapProjection.project(npc.xFine >> 7, npc.yFine >> 7);
			if (point != null)
			{
				graphics.drawStringCentred(name, point[0], point[1] - 6, color);
			}
		}
	}

	/**
	 * RuneLite's menu highlight: the right-click target of a highlighted NPC is
	 * wrapped in a colour tag, which this client's own menu font understands (the
	 * same tags `MiniMenu` builds for itself). The tags are stripped before they
	 * are added, so the entry does not collect one per menu rebuild.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		final NpcIndicatorsConfig config = configManager.getConfig(NpcIndicatorsConfig.class);
		final NpcIndicatorsConfig.MenuHighlightStyle style = config.highlightMenuStyle();
		if (style == NpcIndicatorsConfig.MenuHighlightStyle.NONE)
		{
			return;
		}
		final List<String> wanted = NameList.parse(config.getNpcToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}
		final String target = event.getTarget();
		if (target == null || target.isEmpty())
		{
			return;
		}
		if (!matchesTarget(wanted, target))
		{
			return;
		}
		event.getMenuEntry().setTarget(recolorTarget(target, style, config.highlightColor()));
	}

	/** Whether a menu target names one of the highlighted NPCs. */
	private static boolean matchesTarget(List<String> wanted, String target)
	{
		final String plain = Text.removeTags(target);
		final int level = plain.indexOf("  (level-");
		final String name = level >= 0 ? plain.substring(0, level) : plain;
		return NameList.matchesAny(wanted, name);
	}

	/** RuneLite's NpcIndicatorsPlugin.recolorMenuTarget. */
	private static String recolorTarget(String target, NpcIndicatorsConfig.MenuHighlightStyle style, Color color)
	{
		if (style == NpcIndicatorsConfig.MenuHighlightStyle.BOTH)
		{
			return ColorUtil.prependColorTag(Text.removeTags(target), color);
		}

		String name;
		String level;
		final int mark = target.lastIndexOf('<');
		if (target.contains("  (level-") && mark > 0)
		{
			name = target.substring(0, mark);
			level = target.substring(mark);
		}
		else
		{
			name = target;
			level = null;
		}

		if (style == NpcIndicatorsConfig.MenuHighlightStyle.NAME)
		{
			String recoloured = ColorUtil.prependColorTag(Text.removeTags(name), color);
			if (level != null)
			{
				recoloured += level;
			}
			return recoloured;
		}

		String recoloured = Text.removeTags(name);
		if (level != null)
		{
			recoloured += ColorUtil.prependColorTag(Text.removeTags(level), color);
		}
		return recoloured;
	}

}
