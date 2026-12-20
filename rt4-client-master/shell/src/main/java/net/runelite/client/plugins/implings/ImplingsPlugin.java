/*
 * 9Lite Implings plugin (not RuneLite code).
 *
 * RuneLite's ImplingsPlugin is the behavioural reference: nearby implings are
 * highlighted with their tile and their name, or a notification fires when one
 * enters the area. 9Lite reads the client's NPC list every tick
 * instead of using NpcSpawned/NpcChanged, because RT4 does not post an NPC
 * change event. The first scan after the plugin starts does not notify, so
 * implings already in the scene do not spam a fresh login.
 */
package net.runelite.client.plugins.implings;

import java.awt.Color;
import java.awt.TrayIcon;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.MinimapPainter;
import net.runelite.client.plugins.overlay.MinimapProjection;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Implings",
	description = "Highlight nearby implings and notify when one enters the area",
	tags = {"hunter", "minimap", "overlay", "imp"},
	configName = ImplingsConfig.GROUP
)
public final class ImplingsPlugin extends Plugin implements OverlayPainter, MinimapPainter
{
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugImplings");
	private static final int NAME_HEIGHT = 140;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final EventBus eventBus;
	/** Last impling NPC id seen at each NPC array index. */
	private final Map<Integer, Integer> seen = new HashMap<>();
	/** False until the first tick after startUp has primed {@link #seen}. */
	private boolean primed;

	public ImplingsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp()
	{
		seen.clear();
		primed = false;
		if (overlayLayer != null)
		{
			overlayLayer.addPainter(this);
			overlayLayer.addMinimapPainter(this);
		}
	}

	@Override
	public void shutDown()
	{
		if (overlayLayer != null)
		{
			overlayLayer.removePainter(this);
			overlayLayer.removeMinimapPainter(this);
		}
		seen.clear();
		primed = false;
	}

	@Override
	public int paintOrder()
	{
		return 1;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST || state == GameState.LOADING)
		{
			// The NPC array is rebuilt for the new scene or account. Keep
			// primed so an impling in the new scene can still notify.
			seen.clear();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (configManager == null)
		{
			return;
		}
		final boolean allowNotify = primed;
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			final int npcId = npc == null || npc.type == null ? -1 : npc.type.id;
			observe(i, npcId, allowNotify);
		}
		primed = true;
	}

	/**
	 * Records the NPC at an index. Returns the notification message when one
	 * fires, an empty string for a new impling that stays quiet, or null when
	 * the NPC is not an impling or was already seen.
	 */
	String observe(int index, int npcId, boolean allowNotify)
	{
		final Impling.Type type = Impling.typeFor(npcId);
		if (type == null)
		{
			seen.remove(index);
			return null;
		}
		final Integer previous = seen.put(index, npcId);
		if (previous != null && previous == npcId)
		{
			return null;
		}
		if (DEBUG)
		{
			System.out.println("Implings: " + Impling.npcLabel(type) + " (" + npcId
				+ ") at index " + index);
		}
		final ImplingsConfig config = config();
		if (!allowNotify || modeFor(config, type) != ImplingsConfig.ImplingMode.NOTIFY)
		{
			return "";
		}
		final String message = Impling.npcLabel(type) + " is in the area";
		if (eventBus != null)
		{
			eventBus.post(new NotificationFired(Notification.ON, message, TrayIcon.MessageType.INFO));
		}
		if (DEBUG)
		{
			System.out.println("Implings: notify " + message);
		}
		return message;
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null || configManager == null)
		{
			return;
		}
		final ImplingsConfig config = config();
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || npc.type.name == null)
			{
				continue;
			}
			final Impling.Type type = Impling.typeFor(npc.type.id);
			if (type == null || modeFor(config, type) == ImplingsConfig.ImplingMode.NONE)
			{
				continue;
			}
			final Color color = colorFor(config, type);
			final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 30);
			// RuneLite's Implings never asks for a model hull: only the tile
			// outline and the name above the NPC.
			graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, 2, fill);
			final int[] point = graphics.project(npc.xFine, npc.yFine, NAME_HEIGHT);
			if (point != null)
			{
				graphics.drawStringCentred(npc.type.name.toString(), point[0], point[1], color);
			}
		}
	}

	@Override
	public void paintMinimap(OverlayGraphics graphics)
	{
		if (PlayerList.self == null || configManager == null)
		{
			return;
		}
		final ImplingsConfig config = config();
		if (!config.showName())
		{
			return;
		}
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || npc.type.name == null)
			{
				continue;
			}
			final Impling.Type type = Impling.typeFor(npc.type.id);
			if (type == null || modeFor(config, type) == ImplingsConfig.ImplingMode.NONE)
			{
				continue;
			}
			final int[] point = MinimapProjection.project(npc.xFine >> 7, npc.yFine >> 7);
			if (point != null)
			{
				graphics.drawStringCentred(npc.type.name.toString(), point[0], point[1] - 6,
					colorFor(config, type));
			}
		}
	}

	private ImplingsConfig config()
	{
		return configManager.getConfig(ImplingsConfig.class);
	}

	static ImplingsConfig.ImplingMode modeFor(ImplingsConfig config, Impling.Type type)
	{
		if (config == null)
		{
			return ImplingsConfig.ImplingMode.NONE;
		}
		switch (type)
		{
			case BABY:
				return config.showBaby();
			case YOUNG:
				return config.showYoung();
			case GOURMET:
				return config.showGourmet();
			case EARTH:
				return config.showEarth();
			case ESSENCE:
				return config.showEssence();
			case ECLECTIC:
				return config.showEclectic();
			case NATURE:
				return config.showNature();
			case MAGPIE:
				return config.showMagpie();
			case NINJA:
				return config.showNinja();
			case DRAGON:
				return config.showDragon();
			default:
				return ImplingsConfig.ImplingMode.NONE;
		}
	}

	static Color colorFor(ImplingsConfig config, Impling.Type type)
	{
		switch (type)
		{
			case BABY:
				return config.getBabyColor();
			case YOUNG:
				return config.getYoungColor();
			case GOURMET:
				return config.getGourmetColor();
			case EARTH:
				return config.getEarthColor();
			case ESSENCE:
				return config.getEssenceColor();
			case ECLECTIC:
				return config.getEclecticColor();
			case NATURE:
				return config.getNatureColor();
			case MAGPIE:
				return config.getMagpieColor();
			case NINJA:
				return config.getNinjaColor();
			case DRAGON:
				return config.getDragonColor();
			default:
				return Color.WHITE;
		}
	}

	/** Runs the pure-logic checks without a client, scene or overlay. */
	public static String implingsTestSummary()
	{
		final File file = new File("9lite-implings-test.json");
		file.delete();
		try
		{
			final ConfigManager configManager = new ConfigManager(file);
			final ImplingsConfig config = configManager.getConfig(ImplingsConfig.class);

			final boolean ids = Impling.mappedIds() == 20
				&& Impling.typeFor(1028) == Impling.Type.BABY
				&& Impling.typeFor(1035) == Impling.Type.MAGPIE
				&& Impling.typeFor(6053) == Impling.Type.NINJA
				&& Impling.typeFor(6054) == Impling.Type.DRAGON
				&& Impling.typeFor(6055) == Impling.Type.BABY
				&& Impling.typeFor(6064) == Impling.Type.DRAGON
				&& Impling.typeFor(6065) == null
				&& Impling.typeFor(0) == null;

			final boolean names = "Dragon".equals(Impling.Type.DRAGON.getName())
				&& "Dragon impling".equals(Impling.npcLabel(Impling.Type.DRAGON));

			final boolean defaults = config.showBaby() == ImplingsConfig.ImplingMode.NONE
				&& config.showYoung() == ImplingsConfig.ImplingMode.NONE
				&& config.showGourmet() == ImplingsConfig.ImplingMode.NONE
				&& config.showEarth() == ImplingsConfig.ImplingMode.NONE
				&& config.showEssence() == ImplingsConfig.ImplingMode.NONE
				&& config.showEclectic() == ImplingsConfig.ImplingMode.NONE
				&& config.showNature() == ImplingsConfig.ImplingMode.NONE
				&& config.showMagpie() == ImplingsConfig.ImplingMode.NONE
				&& config.showNinja() == ImplingsConfig.ImplingMode.NONE
				&& config.showDragon() == ImplingsConfig.ImplingMode.HIGHLIGHT
				&& !config.showName();

			final boolean colors = new Color(177, 143, 179).equals(config.getBabyColor())
				&& new Color(210, 85, 75).equals(config.getDragonColor())
				&& new Color(71, 70, 75).equals(config.getNinjaColor());

			final boolean modes = modeFor(config, Impling.Type.DRAGON)
					== ImplingsConfig.ImplingMode.HIGHLIGHT
				&& modeFor(config, Impling.Type.BABY) == ImplingsConfig.ImplingMode.NONE
				&& !Impling.Type.DRAGON.equals(Impling.Type.BABY);

			final EventBus eventBus = new EventBus();
			final Capture capture = new Capture();
			eventBus.register(capture);
			final ImplingsPlugin plugin = new ImplingsPlugin(configManager, null, eventBus);
			plugin.startUp();
			// A primed scan stays quiet, even though Dragon defaults to HIGHLIGHT.
			final String primedQuiet = plugin.observe(0, 6054, false);
			final boolean primed = "".equals(primedQuiet) && plugin.observe(0, 6054, true) == null
				&& capture.messages.isEmpty();

			configManager.setConfiguration(ImplingsConfig.GROUP, "showdragon", "NOTIFY");
			final String dragon = plugin.observe(1, 6054, true);
			final String dragonAgain = plugin.observe(1, 6054, true);
			final String babyQuiet = plugin.observe(2, 1028, true);
			configManager.setConfiguration(ImplingsConfig.GROUP, "showbaby", "HIGHLIGHT");
			final String babyHighlight = plugin.observe(3, 1028, true);
			configManager.setConfiguration(ImplingsConfig.GROUP, "showbaby", "NOTIFY");
			final String baby = plugin.observe(4, 1028, true);
			// A non-impling clears the index, so the same id can notify again.
			final String cleared = plugin.observe(4, -1, true);
			final String puro = plugin.observe(4, 6064, true);
			final String quietPrimed = plugin.observe(5, 6064, false);
			final boolean notify = "Dragon impling is in the area".equals(dragon)
				&& dragonAgain == null
				&& "".equals(babyQuiet)
				&& "".equals(babyHighlight)
				&& "Baby impling is in the area".equals(baby)
				&& cleared == null
				&& "Dragon impling is in the area".equals(puro)
				&& "".equals(quietPrimed)
				&& capture.messages.size() == 3
				&& "Dragon impling is in the area".equals(capture.messages.get(0))
				&& "Baby impling is in the area".equals(capture.messages.get(1))
				&& "Dragon impling is in the area".equals(capture.messages.get(2))
				&& capture.channelOk;

			plugin.shutDown();
			plugin.startUp();
			final String afterRestart = plugin.observe(1, 6054, true);
			final boolean reset = "Dragon impling is in the area".equals(afterRestart)
				&& capture.messages.size() == 4;
			plugin.shutDown();
			eventBus.unregister(capture);

			return "ids=" + ids + " names=" + names + " defaults=" + defaults
				+ " colors=" + colors + " modes=" + modes + " primed=" + primed
				+ " notify=" + notify + " reset=" + reset;
		}
		finally
		{
			file.delete();
		}
	}

	private static final class Capture
	{
		private final List<String> messages = new ArrayList<>();
		private boolean channelOk = true;

		@Subscribe
		public void onNotificationFired(NotificationFired event)
		{
			messages.add(event.getMessage());
			if (event.getNotification() != Notification.ON
				|| event.getType() != TrayIcon.MessageType.INFO)
			{
				channelOk = false;
			}
		}
	}
}
