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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "NPC Indicators",
	description = "Highlight NPCs by name",
	configName = "npcindicators"
)
public final class NpcIndicatorsPlugin extends Plugin implements OverlayPainter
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
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}

		final NpcIndicatorsConfig config = configManager.getConfig(NpcIndicatorsConfig.class);
		final List<String> wanted = tags(config.getNpcToHighlight());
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
			if (!matchesAny(wanted, name))
			{
				continue;
			}

			if (tiles)
			{
				final int[] quad = projectedQuad(graphics, npc.xFine, npc.yFine);
				if (quad != null)
				{
					graphics.fillPolygon(
						new int[]{quad[0], quad[2], quad[4], quad[6]},
						new int[]{quad[1], quad[3], quad[5], quad[7]}, fill);
					for (int corner = 0; corner < 4; corner++)
					{
						final int next = (corner + 1) % 4;
						graphics.drawLine(quad[corner * 2], quad[corner * 2 + 1],
							quad[next * 2], quad[next * 2 + 1], color, borderWidth);
					}
				}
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

	/** The tile the NPC stands on, projected as four corners at the NPC's fine position. */
	private static int[] projectedQuad(OverlayGraphics graphics, int xFine, int yFine)
	{
		// The NPC's own coordinates are inside the tile, so the tile is found by
		// rounding down; the corners are then built from the tile, not the entity.
		final int tileX = xFine >> 7;
		final int tileY = yFine >> 7;
		final int[][] corners = {{0, 0}, {128, 0}, {128, 128}, {0, 128}};
		final int[] quad = new int[8];
		for (int i = 0; i < 4; i++)
		{
			final int[] point = graphics.project(tileX * 128 + corners[i][0], tileY * 128 + corners[i][1], 0);
			if (point == null)
			{
				return null;
			}
			quad[i * 2] = point[0];
			quad[i * 2 + 1] = point[1];
		}
		return quad;
	}

	/** Splits the comma-separated config value the way RuneLite's tag lists are read. */
	static List<String> tags(String value)
	{
		final List<String> tags = new ArrayList<>();
		if (value == null)
		{
			return tags;
		}
		for (String part : value.split(","))
		{
			final String tag = part.trim().toLowerCase(Locale.ROOT);
			if (!tag.isEmpty())
			{
				tags.add(tag);
			}
		}
		return tags;
	}

	static boolean matchesAny(List<String> tags, String name)
	{
		if (name == null || name.isEmpty())
		{
			return false;
		}
		final String lower = name.toLowerCase(Locale.ROOT);
		for (String tag : tags)
		{
			if (matches(tag, lower))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * RuneLite's list matching: a name matches when it is equal, or when the tag
	 * uses {@code *} as a wildcard (prefix and suffix around the first star).
	 */
	static boolean matches(String tag, String name)
	{
		final int star = tag.indexOf('*');
		if (star < 0)
		{
			return tag.equals(name);
		}
		final String prefix = tag.substring(0, star);
		final String suffix = tag.substring(star + 1);
		return name.length() >= prefix.length() + suffix.length()
			&& name.startsWith(prefix) && name.endsWith(suffix);
	}
}
