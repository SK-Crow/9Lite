/*
 * 9Lite player indicators plugin (not RuneLite code).
 *
 * RuneLite's PlayerIndicatorsPlugin is the behavioural reference: a list of
 * player names from the config is matched against the players in the scene
 * (wildcards allowed), and every match gets its name above its head and,
 * optionally, a tinted tile. RuneLite draws the tile, the name and a model hull
 * on the GPU; this client has no model-hull hook, so the tile and the name are
 * what it draws, through the same overlay layer and client projection as the
 * NPC indicators.
 *
 * <p>Who is in the scene comes from the client's own {@code PlayerSpawned} and
 * {@code PlayerDespawned} events rather than from RuneLite's injected player
 * list: the paint loop is re-reading live positions every frame, but the event
 * set is what says a slot holds a player the client told us about. Enabling the
 * plugin seeds it from the players already standing there.</p>
 */
package net.runelite.client.plugins.playerindicators;

import java.awt.Color;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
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
import rt4.PlayerList;

@PluginDescriptor(
	name = "Player Indicators",
	description = "Highlight players by name",
	configName = "playerindicators"
)
public final class PlayerIndicatorsPlugin extends Plugin implements OverlayPainter, MinimapPainter
{
	/**
	 * How far above the player's tile the name is drawn. The client's projection
	 * takes a world height and subtracts it from the tile's own height, so a
	 * positive value lifts the text above the ground; players are taller than the
	 * NPC marker, hence the larger value.
	 */
	private static final int NAME_HEIGHT = 160;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Lower-case names the client announced as spawned and has not announced as despawned. */
	private final Set<String> inScene = new HashSet<>();

	public PlayerIndicatorsPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp()
	{
		// Enabling the plugin, or changing its settings, must not forget the
		// players already in the scene: their spawn events fired before now.
		seedFromScene();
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
		inScene.clear();
	}

	@Subscribe
	public void onPlayerSpawned(PlayerSpawned event)
	{
		remember(event.getPlayer() == null ? null : event.getPlayer().getName());
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned event)
	{
		final String name = event.getPlayer() == null ? null : event.getPlayer().getName();
		if (name != null)
		{
			inScene.remove(name.toLowerCase(Locale.ROOT));
		}
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}

		final PlayerIndicatorsConfig config = configManager.getConfig(PlayerIndicatorsConfig.class);
		final List<String> wanted = NameList.parse(config.getPlayersToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}

		final Color color = config.highlightColor();
		final Color fill = config.fillColor();
		final double borderWidth = config.borderWidth();
		final boolean tiles = config.highlightTile();
		final boolean names = config.drawNames();
		if (!tiles && !names)
		{
			return;
		}

		// The client's player array is indexed by slot and mostly empty, so the
		// null check is what this loop mostly does. Positions are read live: the
		// event set only decides whether a slot is a player the client announced.
		for (int i = 0; i < PlayerList.players.length; i++)
		{
			final rt4.Player player = PlayerList.players[i];
			if (player == null || player.username == null)
			{
				continue;
			}

			final String name = player.username.toString();
			if (!inScene.contains(name.toLowerCase(Locale.ROOT)))
			{
				continue;
			}
			if (!NameList.matchesAny(wanted, name))
			{
				continue;
			}

			// RuneLite outlines the model; this is the hull the client drew.
			graphics.drawPolygon(overlayLayer.hullFor(player), color);

			if (tiles)
			{
				graphics.drawTile(player.xFine >> 7, player.yFine >> 7, color, borderWidth, fill);
			}

			if (names)
			{
				final int[] point = graphics.project(player.xFine, player.yFine, NAME_HEIGHT);
				if (point != null)
				{
					graphics.drawStringCentred(name, point[0], point[1], color);
				}
			}
		}
	}

	/**
	 * RuneLite's PlayerIndicatorsMinimapOverlay: the name of every highlighted
	 * player above their dot on the map, in the highlight colour. It runs in the
	 * minimap pass, after the client has drawn the map.
	 */
	@Override
	public void paintMinimap(OverlayGraphics graphics)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		final PlayerIndicatorsConfig config = configManager.getConfig(PlayerIndicatorsConfig.class);
		if (!config.drawMinimapNames())
		{
			return;
		}
		final List<String> wanted = NameList.parse(config.getPlayersToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}
		final Color color = config.highlightColor();

		for (int i = 0; i < PlayerList.players.length; i++)
		{
			final rt4.Player player = PlayerList.players[i];
			if (player == null || player.username == null)
			{
				continue;
			}
			final String name = player.username.toString();
			if (!inScene.contains(name.toLowerCase(Locale.ROOT)) || !NameList.matchesAny(wanted, name))
			{
				continue;
			}
			final int[] point = MinimapProjection.project(player.xFine >> 7, player.yFine >> 7);
			if (point != null)
			{
				graphics.drawStringCentred(name, point[0], point[1] - 6, color);
			}
		}
	}

	private void seedFromScene()
	{
		for (rt4.Player player : PlayerList.players)
		{
			if (player != null && player.username != null)
			{
				remember(player.username.toString());
			}
		}
	}

	private void remember(String name)
	{
		if (name != null && !name.isEmpty())
		{
			inScene.add(name.toLowerCase(Locale.ROOT));
		}
	}
	/**
	 * RuneLite's "Colorize player menu": the right-click target of a highlighted
	 * player is wrapped in a colour tag, which this client's menu font renders.
	 * Tags are stripped first so repeated menu rebuilds cannot stack them.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (PlayerList.self == null)
		{
			return;
		}
		final PlayerIndicatorsConfig config = configManager.getConfig(PlayerIndicatorsConfig.class);
		if (!config.colorPlayerMenu())
		{
			return;
		}
		final List<String> wanted = NameList.parse(config.getPlayersToHighlight());
		if (wanted.isEmpty())
		{
			return;
		}
		final String target = event.getTarget();
		if (target == null || target.isEmpty())
		{
			return;
		}
		final String plain = Text.removeTags(target);
		final int level = plain.indexOf("  (level-");
		final String name = level >= 0 ? plain.substring(0, level) : plain;
		if (!inScene.contains(name.toLowerCase(Locale.ROOT)) || !NameList.matchesAny(wanted, name))
		{
			return;
		}
		event.getMenuEntry().setTarget(ColorUtil.prependColorTag(plain, config.highlightColor()));
	}

}
