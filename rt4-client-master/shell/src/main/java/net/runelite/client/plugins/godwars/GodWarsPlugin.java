/*
 * 9Lite God Wars Dungeon plugin (not RuneLite code).
 *
 * Reads the four faction kill counts from 2009scape's own God Wars overlay
 * (interfaces 597/601/598/599), counts worn god protection items, tracks the
 * ten-minute altar recharge from the server's messages, and shows which boss
 * chambers hold other players. Boss respawn timers stay in Boss Timers.
 */
package net.runelite.client.plugins.godwars;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.Text;
import rt4.Camera;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.Node;
import rt4.Npc;
import rt4.NpcList;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "God Wars",
	description = "Track God Wars kill counts, god protection, altar recharge and boss rooms",
	tags = {"god", "wars", "gwd", "bandos", "armadyl", "saradomin", "zamorak", "boss", "altar"},
	configName = GodWarsConfig.GROUP,
	enabledByDefault = true
)
public final class GodWarsPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int WORN_PARTS = 12;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugGodWars");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final GodWarsPanel panel;

	private boolean inside;
	private int[] killCounts = emptyKillCounts();
	private int[] protection = new int[GodWarsData.Faction.values().length];
	private boolean[] bossAlive = new boolean[GodWarsData.Faction.values().length];
	private int[] chamberPlayers = new int[GodWarsData.Faction.values().length];
	private long altarReadyAt;
	private boolean altarUnknown;
	private boolean changed;

	public GodWarsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	GodWarsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new GodWarsPanel(this) : null;
	}

	private void refreshPanel() {
		if (panel != null) {
			panel.refresh();
		}
	}

	@Override
	public void startUp() {
		resetSession();
		altarReadyAt = 0L;
		altarUnknown = false;
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
		refreshPanel();
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		resetSession();
		altarReadyAt = 0L;
		altarUnknown = false;
		refreshPanel();
	}

	public GodWarsPanel getPanel() {
		return panel;
	}

	/** Clears the dungeon session but keeps the altar cooldown, which the server saves. */
	void resetSession() {
		inside = false;
		killCounts = emptyKillCounts();
		protection = new int[GodWarsData.Faction.values().length];
		bossAlive = new boolean[GodWarsData.Faction.values().length];
		chamberPlayers = new int[GodWarsData.Faction.values().length];
		changed = true;
	}

	/** Test hook: loads a dungeon state so the reset path can be checked headless. */
	void loadTestState(boolean inside, int[] killCounts, boolean[] bossAlive, int[] chamberPlayers) {
		this.inside = inside;
		this.killCounts = killCounts.clone();
		this.bossAlive = bossAlive.clone();
		this.chamberPlayers = chamberPlayers.clone();
	}

	private static int[] emptyKillCounts() {
		final int[] counts = new int[GodWarsData.Faction.values().length];
		Arrays.fill(counts, -1);
		return counts;
	}

	public boolean isInside() {
		return inside;
	}

	public int getKillCount(GodWarsData.Faction faction) {
		return killCounts[faction.ordinal()];
	}

	public int getProtection(GodWarsData.Faction faction) {
		return protection[faction.ordinal()];
	}

	public boolean isBossAlive(GodWarsData.Faction faction) {
		return bossAlive[faction.ordinal()];
	}

	public int getChamberPlayers(GodWarsData.Faction faction) {
		return chamberPlayers[faction.ordinal()];
	}

	public String getKillCountSummary() {
		return GodWarsData.killCountSummary(killCounts);
	}

	public String getProtectionSummary() {
		return GodWarsData.protectionSummary(protection);
	}

	public String getBossStatus(GodWarsData.Faction faction) {
		if (!inside) {
			return "Away";
		}
		return bossAlive[faction.ordinal()] ? "Alive" : "Away";
	}

	public String getRoomStatus(GodWarsData.Faction faction) {
		if (!inside) {
			return "Unknown";
		}
		final int others = chamberPlayers[faction.ordinal()];
		return others == 0 ? "Free" : others + (others == 1 ? " other player" : " other players");
	}

	public String getAltarStatus() {
		return getAltarStatus(System.currentTimeMillis());
	}

	public String getAltarStatus(long now) {
		if (altarReadyAt > now) {
			return GodWarsData.formatTime(altarReadyAt - now);
		}
		return altarUnknown ? "On cooldown" : "Ready";
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean nowInside = GodWarsData.isInGwd(x, y);
		if (nowInside != inside) {
			inside = nowInside;
			if (!inside) {
				killCounts = emptyKillCounts();
			}
			changed = true;
		}

		final int[] newProtection = readProtection();
		if (!Arrays.equals(newProtection, protection)) {
			protection = newProtection;
			changed = true;
		}

		if (inside) {
			final int[] newCounts = readKillCounts();
			if (newCounts != null && !Arrays.equals(newCounts, killCounts)) {
				killCounts = newCounts;
				changed = true;
			}
			final boolean[] newBosses = scanBosses();
			if (!Arrays.equals(newBosses, bossAlive)) {
				bossAlive = newBosses;
				changed = true;
			}
			final int[] newRooms = scanChambers();
			if (!Arrays.equals(newRooms, chamberPlayers)) {
				chamberPlayers = newRooms;
				changed = true;
			}
		} else {
			final boolean[] noBosses = new boolean[GodWarsData.Faction.values().length];
			if (!Arrays.equals(noBosses, bossAlive)) {
				bossAlive = noBosses;
				changed = true;
			}
			final int[] noRooms = new int[GodWarsData.Faction.values().length];
			if (!Arrays.equals(noRooms, chamberPlayers)) {
				chamberPlayers = noRooms;
				changed = true;
			}
		}

		if (altarReadyAt > 0L && now >= altarReadyAt) {
			altarReadyAt = 0L;
			altarUnknown = false;
			changed = true;
		}
		if (changed) {
			changed = false;
			if (DEBUG) {
				System.out.println("GodWars: inside=" + inside
					+ " kc=" + Arrays.toString(killCounts)
					+ " protection=" + Arrays.toString(protection)
					+ " bosses=" + Arrays.toString(bossAlive)
					+ " rooms=" + Arrays.toString(chamberPlayers)
					+ " altar=" + getAltarStatus(now));
			}
			refreshPanel();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.DIALOG
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = Text.removeTags(event.getMessage()).trim();
		if (applyMessage(message)) {
			if (DEBUG) {
				System.out.println("GodWars: altar=\"" + message + "\" state=" + getAltarStatus());
			}
			refreshPanel();
		}
	}

	boolean applyMessage(String message) {
		return applyMessage(message, System.currentTimeMillis());
	}

	/** Applies one server message; true when the altar state changed. */
	boolean applyMessage(String message, long now) {
		if (message == null) {
			return false;
		}
		if (message.contains("You recharge your Prayer points.")) {
			altarReadyAt = now + GodWarsData.ALTAR_COOLDOWN_MS;
			altarUnknown = false;
			return true;
		}
		if (message.contains("The gods blessed you recently")) {
			if (altarReadyAt <= now && !altarUnknown) {
				altarUnknown = true;
				return true;
			}
		}
		return false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST) {
			resetSession();
			refreshPanel();
		}
	}

	private int[] readProtection() {
		final Player self = PlayerList.self;
		if (self == null || self.appearance == null) {
			return new int[GodWarsData.Faction.values().length];
		}
		final int[] worn = new int[WORN_PARTS];
		for (int part = 0; part < WORN_PARTS; part++) {
			worn[part] = self.appearance.wornItem(part);
		}
		return GodWarsData.protectionCounts(worn);
	}

	private int[] readKillCounts() {
		final Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		for (int interfaceId : GodWarsData.OVERLAY_IDS) {
			if (!isInterfaceOpen(interfaceId) || interfaceId >= all.length || all[interfaceId] == null) {
				continue;
			}
			final Component[] children = all[interfaceId];
			final int base = GodWarsData.overlayChildBase(interfaceId);
			if (children.length < base + GodWarsData.Faction.values().length) {
				continue;
			}
			final String[] texts = new String[GodWarsData.Faction.values().length];
			for (int i = 0; i < texts.length; i++) {
				final Component child = children[base + i];
				if (child == null || child.text == null) {
					texts[i] = null;
				} else {
					texts[i] = child.text.toString();
				}
			}
			final int[] parsed = GodWarsData.parseKillCounts(texts);
			if (parsed != null) {
				return parsed;
			}
		}
		return null;
	}

	private static boolean isInterfaceOpen(int interfaceId) {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer && ((ComponentPointer) node).interfaceId == interfaceId) {
				return true;
			}
		}
		return false;
	}

	private boolean[] scanBosses() {
		final boolean[] alive = new boolean[GodWarsData.Faction.values().length];
		for (int i = 0; i < NpcList.npcs.length; i++) {
			final Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null) {
				continue;
			}
			final GodWarsData.Faction faction = GodWarsData.factionForBossId(npc.type.id);
			if (faction != null) {
				alive[faction.ordinal()] = true;
			}
		}
		return alive;
	}

	private int[] scanChambers() {
		final int[] counts = new int[GodWarsData.Faction.values().length];
		for (int i = 0; i < PlayerList.players.length; i++) {
			final Player player = PlayerList.players[i];
			if (player == null || player == PlayerList.self) {
				continue;
			}
			final int x = Camera.originX + (player.xFine >> 7);
			final int y = Camera.originY + (player.yFine >> 7);
			final GodWarsData.Faction faction = GodWarsData.chamberAt(x, y);
			if (faction != null) {
				counts[faction.ordinal()]++;
			}
		}
		return counts;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (!inside || PlayerList.self == null || configManager == null) {
			return;
		}
		final GodWarsConfig config = configManager.getConfig(GodWarsConfig.class);
		if (!config.showOverlay()) {
			return;
		}
		final List<String> lines = new ArrayList<>();
		lines.add("KC: " + getKillCountSummary());
		if (config.showProtection()) {
			lines.add("Protection: " + getProtectionSummary());
		}
		if (config.showAltar()) {
			lines.add("Altar: " + getAltarStatus());
		}
		final String title = "God Wars Dungeon";
		int width = graphics.textWidth(title);
		for (String line : lines) {
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * (lines.size() + 1);
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(title, x + PANEL_PADDING, lineY, TITLE_COLOR);
		for (int i = 0; i < lines.size(); i++) {
			lineY += lineHeight;
			final String line = lines.get(i);
			final Color color = i == lines.size() - 1 && config.showAltar()
				&& !"Ready".equals(getAltarStatus()) ? WARN_COLOR : TEXT_COLOR;
			graphics.drawStringLeft(line, x + PANEL_PADDING, lineY, color);
		}
	}

	/** Synthetic check for --god-wars-test, covering data, parsing and altar state. */
	public static String godWarsTestSummary() {
		final GodWarsData.Faction[] factions = GodWarsData.Faction.values();
		final StringBuilder bosses = new StringBuilder();
		for (GodWarsData.Faction faction : factions) {
			if (bosses.length() > 0) {
				bosses.append(',');
			}
			bosses.append(faction.bossId).append(':').append(faction.bossName);
		}
		final boolean bossLookup = GodWarsData.factionForBossId(6222) == GodWarsData.Faction.ARMADYL
			&& GodWarsData.factionForBossId(6260) == GodWarsData.Faction.BANDOS
			&& GodWarsData.factionForBossId(6247) == GodWarsData.Faction.SARADOMIN
			&& GodWarsData.factionForBossId(6203) == GodWarsData.Faction.ZAMORAK
			&& GodWarsData.factionForBossId(2745) == null;
		final boolean childBase = GodWarsData.overlayChildBase(601) == 6
			&& GodWarsData.overlayChildBase(599) == 6 && GodWarsData.overlayChildBase(597) == 7
			&& GodWarsData.overlayChildBase(598) == 7;
		final boolean time = "0:01".equals(GodWarsData.formatTime(1L))
			&& "1:00".equals(GodWarsData.formatTime(59999L))
			&& "10:00".equals(GodWarsData.formatTime(600000L));
		final String waitSummary = GodWarsData.killCountSummary(new int[]{-1, -1, -1, -1});
		final String maxSummary = GodWarsData.killCountSummary(new int[]{4000, 0, 1, 2});
		final boolean region = GodWarsData.isInGwd(2816, 5248) && GodWarsData.isInGwd(2943, 5375)
			&& !GodWarsData.isInGwd(2815, 5248) && !GodWarsData.isInGwd(2944, 5375)
			&& !GodWarsData.isInGwd(2816, 5247) && !GodWarsData.isInGwd(2816, 5376);
		final boolean chambers = GodWarsData.chamberAt(2833, 5302) == GodWarsData.Faction.ARMADYL
			&& GodWarsData.chamberAt(2870, 5360) == GodWarsData.Faction.BANDOS
			&& GodWarsData.chamberAt(2898, 5267) == GodWarsData.Faction.SARADOMIN
			&& GodWarsData.chamberAt(2927, 5324) == GodWarsData.Faction.ZAMORAK
			&& GodWarsData.chamberAt(2900, 5300) == null;
		final int p0 = GodWarsData.parseKillCount("0");
		final int p40 = GodWarsData.parseKillCount("40");
		final int pMax = GodWarsData.parseKillCount("Max");
		final int pTag = GodWarsData.parseKillCount("<col=ff0000>12</col>");
		final int pBad = GodWarsData.parseKillCount("oops");
		final int pNull = GodWarsData.parseKillCount(null);
		final int[] overlay = GodWarsData.parseKillCounts(new String[]{"40", "0", "Max", "7"});
		final boolean badOverlay = GodWarsData.parseKillCounts(new String[]{"40", "x", "0", "0"}) == null;

		final int[] worn = new int[12];
		worn[0] = 11694;
		worn[4] = 11724;
		worn[5] = 11726;
		worn[7] = 11698;
		worn[9] = 11716;
		worn[10] = 995;
		final int[] counts = GodWarsData.protectionCounts(worn);
		final String summary = GodWarsData.protectionSummary(counts);
		final String none = GodWarsData.protectionSummary(GodWarsData.protectionCounts(new int[0]));

		final GodWarsPlugin plugin = new GodWarsPlugin(null, null, false);
		final boolean recharge = plugin.applyMessage("You recharge your Prayer points.", 1000L);
		final String a10 = plugin.getAltarStatus(1000L);
		final String a01 = plugin.getAltarStatus(600999L);
		final String ready = plugin.getAltarStatus(601000L);
		final boolean earlyIgnored = plugin.applyMessage(
			"The gods blessed you recently - this time they ignore your prayers.", 2000L);
		final String stillActive = plugin.getAltarStatus(2000L);
		final boolean ignored = plugin.applyMessage(
			"The gods blessed you recently - this time they ignore your prayers.", 601000L);
		final String cooldown = plugin.getAltarStatus(601000L);
		final boolean recharge2 = plugin.applyMessage("You recharge your Prayer points.", 602000L);
		final String a959 = plugin.getAltarStatus(603000L);
		plugin.loadTestState(true, new int[]{40, 0, 4000, 7},
			new boolean[]{true, false, false, true}, new int[]{0, 1, 0, 2});
		final String loaded = plugin.isInside() + ":" + plugin.getKillCount(GodWarsData.Faction.ARMADYL)
			+ ":" + plugin.isBossAlive(GodWarsData.Faction.ARMADYL)
			+ ":" + plugin.getChamberPlayers(GodWarsData.Faction.BANDOS);
		plugin.resetSession();
		final String afterReset = plugin.isInside() + ":" + plugin.getKillCount(GodWarsData.Faction.ARMADYL)
			+ ":" + plugin.isBossAlive(GodWarsData.Faction.ARMADYL)
			+ ":" + plugin.getChamberPlayers(GodWarsData.Faction.BANDOS)
			+ ":" + plugin.getAltarStatus(603000L);

		return "factions=" + factions.length
			+ " bosses=" + bosses
			+ " lookup=" + bossLookup
			+ " childBase=" + childBase
			+ " time=" + time
			+ " wait=" + waitSummary
			+ " max=" + maxSummary
			+ " region=" + region
			+ " chambers=" + chambers
			+ " parse=" + p0 + "," + p40 + "," + pMax + "," + pTag + "," + pBad + "," + pNull
			+ " overlay=" + Arrays.toString(overlay)
			+ " badOverlay=" + badOverlay
			+ " counts=" + counts[0] + "," + counts[1] + "," + counts[2] + "," + counts[3]
			+ " summary=" + summary
			+ " none=" + none
			+ " altar=" + recharge + ":" + a10 + "," + a01 + "," + ready
			+ ":" + earlyIgnored + ":" + stillActive + ":" + ignored + ":" + cooldown
			+ ":" + recharge2 + ":" + a959
			+ " loaded=" + loaded
			+ " reset=" + afterReset;
	}
}
