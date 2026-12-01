/*
 * 9Lite NPC indicators plugin (not RuneLite code).
 *
 * RuneLite's NpcIndicatorsPlugin is the behavioural reference: a list of NPC
 * names from the config is matched against the NPCs in the scene (wildcards
 * allowed), and every match gets a tinted tile and, optionally, its name above
 * it. RuneLite draws a model hull and an outline on the GPU; this client has no
 * model-outline hook yet, so the tile fill, tile border and the name above the
 * NPC are what it draws, through the same overlay layer and client projection as
 * the other 9Lite overlays.
 */
package net.runelite.client.plugins.npchighlight;

import java.awt.Color;
import java.util.List;
import net.runelite.api.events.MenuEntryAdded;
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
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
		overlayLayer.removeMinimapPainter(this);
		overlayLayer.removeHullConsumer(this);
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
		final boolean tiles = config.highlightTile();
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
			graphics.drawPolygon(overlayLayer.hullFor(npc), color);

			if (tiles)
			{
				// The NPC's own coordinates are inside the tile, so the tile is found
				// by rounding down; the marker is drawn from the tile, not the entity.
				graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, borderWidth, fill);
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
