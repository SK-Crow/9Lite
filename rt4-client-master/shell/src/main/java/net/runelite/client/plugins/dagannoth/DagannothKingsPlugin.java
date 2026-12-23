/*
 * 9Lite Dagannoth Kings plugin (not RuneLite code).
 *
 * Reads Dagannoth Supreme (2881), Prime (2882) and Rex (2883) from the loaded
 * scene in region 11589, shows their attack and weakness styles and room
 * positions, starts 60-tick respawn timers from the server kill-count lines
 * or the king leaving the scene, and counts owned rings and the Dragon axe
 * across the backpack, bank and worn equipment.
 */
package net.runelite.client.plugins.dagannoth;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import rt4.InterfaceList;
import rt4.Inv;
import rt4.Npc;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Dagannoth Kings",
	description = "Track the three Dagannoth Kings, their styles, room positions, respawn timers and rings",
	tags = {"dagannoth", "kings", "rex", "prime", "supreme", "waterbirth", "rings", "axe", "boss"},
	configName = DagannothKingsConfig.GROUP,
	enabledByDefault = true
)
public final class DagannothKingsPlugin extends Plugin implements OverlayPainter {
	private static final DagannothKingsData.King[] KINGS = DagannothKingsData.King.values();
	private static final int KING_COUNT = KINGS.length;
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugDagannoth");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final DagannothKingsPanel panel;

	private boolean inside;
	private boolean[] alive = new boolean[KING_COUNT];
	private boolean[] sawKing = new boolean[KING_COUNT];
	private int[] missingTicks = new int[KING_COUNT];
	private int[] tileX = spawnXs();
	private int[] tileY = spawnYs();
	private long[] respawnAt = new long[KING_COUNT];
	private long[] killMessageAt = new long[KING_COUNT];

	public DagannothKingsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	DagannothKingsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new DagannothKingsPanel(this) : null;
	}

	private static int[] spawnXs() {
		final int[] out = new int[KING_COUNT];
		for (int i = 0; i < KING_COUNT; i++) {
			out[i] = KINGS[i].spawnX;
		}
		return out;
	}

	private static int[] spawnYs() {
		final int[] out = new int[KING_COUNT];
		for (int i = 0; i < KING_COUNT; i++) {
			out[i] = KINGS[i].spawnY;
		}
		return out;
	}

	private void refreshPanel() {
		if (panel != null) {
			panel.refresh();
		}
	}

	@Override
	public void startUp() {
		resetSession();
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
		refreshPanel();
	}

	public DagannothKingsPanel getPanel() {
		return panel;
	}

	/** Clears all session state and timers on leaving, logout, hop or shutdown. */
	void resetSession() {
		inside = false;
		alive = new boolean[KING_COUNT];
		sawKing = new boolean[KING_COUNT];
		missingTicks = new int[KING_COUNT];
		tileX = spawnXs();
		tileY = spawnYs();
		respawnAt = new long[KING_COUNT];
		killMessageAt = new long[KING_COUNT];
	}

	public boolean isInside() {
		return inside;
	}

	public int getAliveCount() {
		int count = 0;
		for (boolean value : alive) {
			if (value) {
				count++;
			}
		}
		return count;
	}

	public boolean isKingAlive(DagannothKingsData.King king) {
		return alive[king.ordinal()];
	}

	public boolean isRespawnTimerRunning(DagannothKingsData.King king, long now) {
		final int i = king.ordinal();
		return respawnAt[i] > 0L && now < respawnAt[i];
	}

	public String getKingStatus(DagannothKingsData.King king, long now) {
		final int i = king.ordinal();
		if (!inside) {
			return "Away";
		}
		if (alive[i]) {
			return "Alive";
		}
		if (respawnAt[i] > 0L) {
			return now < respawnAt[i]
				? "Respawn " + DagannothKingsData.formatTime(respawnAt[i] - now) : "Due";
		}
		return "Away";
	}

	/** Overlay status, shortened to Down when the respawn timer setting is off. */
	private String getOverlayStatus(DagannothKingsData.King king, long now, boolean showRespawns) {
		final String status = getKingStatus(king, now);
		if (!showRespawns && (status.startsWith("Respawn ") || "Due".equals(status))) {
			return "Down";
		}
		return status;
	}

	public String getPositionText(DagannothKingsData.King king) {
		final int i = king.ordinal();
		if (inside && alive[i] && tileX[i] >= 0 && tileY[i] >= 0) {
			return king.roomPosition + " (" + tileX[i] + ", " + tileY[i] + ")";
		}
		return king.spawnText();
	}

	public String statusSummary(long now) {
		final StringBuilder out = new StringBuilder();
		for (int i = 0; i < KING_COUNT; i++) {
			if (i > 0) {
				out.append(':');
			}
			out.append(getKingStatus(KINGS[i], now));
		}
		return out.toString();
	}

	public String positionSummary() {
		final StringBuilder out = new StringBuilder();
		for (int i = 0; i < KING_COUNT; i++) {
			if (i > 0) {
				out.append(':');
			}
			out.append(getPositionText(KINGS[i]));
		}
		return out.toString();
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean nowInside = DagannothKingsData.isInLair(x, y);
		final boolean[] present = new boolean[KING_COUNT];
		final int[] npcX = new int[KING_COUNT];
		final int[] npcY = new int[KING_COUNT];
		Arrays.fill(npcX, -1);
		Arrays.fill(npcY, -1);
		if (nowInside) {
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null) {
					continue;
				}
				final DagannothKingsData.King king =
					DagannothKingsData.King.forNpcId(npc.type.id);
				if (king == null) {
					continue;
				}
				final int index = king.ordinal();
				present[index] = true;
				npcX[index] = Camera.originX + (npc.xFine >> 7);
				npcY[index] = Camera.originY + (npc.yFine >> 7);
			}
		}
		if (sample(nowInside, present, npcX, npcY, now)) {
			if (DEBUG) {
				System.out.println("Dagannoth: inside=" + inside
					+ " alive=" + getAliveCount()
					+ " status=" + statusSummary(now)
					+ " positions=" + positionSummary());
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(boolean nowInside, boolean[] present, int[] npcX, int[] npcY, long now) {
		final String before = snapshot(now);
		if (!nowInside) {
			resetSession();
			return !before.equals(snapshot(now));
		}
		inside = true;
		for (int i = 0; i < KING_COUNT; i++) {
			final DagannothKingsData.King king = KINGS[i];
			final boolean isPresent = present != null && i < present.length && present[i];
			final boolean deathAnimation = respawnAt[i] > now && killMessageAt[i] > 0L
				&& now - killMessageAt[i] < DagannothKingsData.DEATH_ANIMATION_MS;
			if (isPresent && !deathAnimation) {
				alive[i] = true;
				sawKing[i] = true;
				missingTicks[i] = 0;
				respawnAt[i] = 0L;
				killMessageAt[i] = 0L;
				final int tx = npcX != null && i < npcX.length ? npcX[i] : -1;
				final int ty = npcY != null && i < npcY.length ? npcY[i] : -1;
				if (tx >= 0 && ty >= 0) {
					tileX[i] = tx;
					tileY[i] = ty;
				} else {
					tileX[i] = king.spawnX;
					tileY[i] = king.spawnY;
				}
			} else if (deathAnimation) {
				alive[i] = false;
				missingTicks[i] = 0;
				tileX[i] = king.spawnX;
				tileY[i] = king.spawnY;
			} else if (alive[i] && missingTicks[i] == 0) {
				// One missing tick is a scene blip; keep the king alive until the next tick.
				missingTicks[i] = 1;
			} else if (sawKing[i]) {
				missingTicks[i]++;
				if (missingTicks[i] >= 2) {
					alive[i] = false;
					tileX[i] = king.spawnX;
					tileY[i] = king.spawnY;
					if (respawnAt[i] == 0L) {
						respawnAt[i] = now + DagannothKingsData.RESPAWN_MS;
						killMessageAt[i] = 0L;
					}
				}
			} else {
				alive[i] = false;
				tileX[i] = king.spawnX;
				tileY[i] = king.spawnY;
			}
		}
		return !before.equals(snapshot(now));
	}

	private String snapshot(long now) {
		return inside + ":" + getAliveCount() + ":" + Arrays.toString(alive) + ":"
			+ Arrays.toString(missingTicks) + ":" + Arrays.toString(respawnAt) + ":"
			+ Arrays.toString(killMessageAt) + ":" + statusSummary(now) + ":"
			+ positionSummary();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.DIALOG
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = Text.removeTags(event.getMessage()).trim();
		if (applyMessage(message, System.currentTimeMillis())) {
			if (DEBUG) {
				System.out.println("Dagannoth: kill message -> " + statusSummary(System.currentTimeMillis()));
			}
			refreshPanel();
		}
	}

	/** Applies one server message; true when a king's respawn timer changed. */
	boolean applyMessage(String message, long now) {
		final DagannothKingsData.KillMessage kill =
			DagannothKingsData.parseKillMessage(message);
		if (kill == null) {
			return false;
		}
		final int i = kill.king.ordinal();
		sawKing[i] = true;
		alive[i] = false;
		missingTicks[i] = 0;
		respawnAt[i] = now + DagannothKingsData.RESPAWN_MS;
		killMessageAt[i] = now;
		tileX[i] = kill.king.spawnX;
		tileY[i] = kill.king.spawnY;
		return true;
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

	/** Counts owned items across the backpack, bank and worn equipment. */
	public Map<Integer, Integer> readOwnedItems() {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Inv inventory = (Inv) Inv.objectContainerCache.get(DagannothKingsData.INVENTORY_CONTAINER);
		if (inventory != null) {
			DagannothKingsData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(DagannothKingsData.BANK_CONTAINER);
		if (bank != null) {
			DagannothKingsData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(DagannothKingsData.EQUIPMENT_COMPONENT);
		if (equipment != null && equipment.objTypes != null) {
			for (int raw : equipment.objTypes) {
				if (raw > 0) {
					counts.merge(raw - 1, 1, Integer::sum);
				}
			}
		}
		return counts;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null || configManager == null) {
			return;
		}
		final DagannothKingsConfig config = configManager.getConfig(DagannothKingsConfig.class);
		if (!config.showOverlay() || !inside) {
			return;
		}
		final long now = System.currentTimeMillis();
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		final int aliveCount = getAliveCount();
		lines.add("Kings: " + aliveCount + "/3 alive");
		colors.add(aliveCount == 3 ? VALUE_COLOR : WARN_COLOR);
		for (DagannothKingsData.King king : KINGS) {
			final String status = getOverlayStatus(king, now, config.showRespawns());
			final StringBuilder line = new StringBuilder();
			line.append(king.shortName).append(": ").append(status)
				.append(" (").append(king.attackStyle).append(')');
			if (config.showPositions()) {
				line.append(" - ").append(king.roomPosition);
			}
			lines.add(line.toString());
			colors.add("Alive".equals(status) ? VALUE_COLOR
				: "Away".equals(status) ? TEXT_COLOR : WARN_COLOR);
		}
		if (config.showGear()) {
			final DagannothKingsData.RingGear gear =
				DagannothKingsData.gearFor(readOwnedItems());
			addGearLine(lines, colors, "Berserker ring", gear.berserker);
			addGearLine(lines, colors, "Archers ring", gear.archers);
			addGearLine(lines, colors, "Seers ring", gear.seers);
			addGearLine(lines, colors, "Warrior ring", gear.warrior);
			addGearLine(lines, colors, "Dragon axe", gear.dragonAxe);
		}
		final String title = "Dagannoth Kings";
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
			graphics.drawStringLeft(lines.get(i), x + PANEL_PADDING, lineY, colors.get(i));
		}
	}

	private static void addGearLine(List<String> lines, List<Color> colors,
		String name, boolean owned) {
		lines.add(name + ": " + (owned ? "Owned" : "None"));
		colors.add(owned ? VALUE_COLOR : TEXT_COLOR);
	}

	private static String messageSummary(DagannothKingsData.KillMessage message) {
		return message == null ? "null" : message.king.name() + ":" + message.count;
	}

	/** Synthetic check for --dagannoth-test, covering data, parsing and state. */
	public static String dagannothTestSummary() {
		final DagannothKingsData.King supreme = DagannothKingsData.King.SUPREME;
		final DagannothKingsData.King prime = DagannothKingsData.King.PRIME;
		final DagannothKingsData.King rex = DagannothKingsData.King.REX;

		final boolean ids = KING_COUNT == 3
			&& supreme.npcId == 2881 && prime.npcId == 2882 && rex.npcId == 2883
			&& "Dagannoth Supreme".equals(supreme.displayName)
			&& "Dagannoth Prime".equals(prime.displayName)
			&& "Dagannoth Rex".equals(rex.displayName)
			&& DagannothKingsData.King.forNpcId(2881) == supreme
			&& DagannothKingsData.King.forNpcId(2882) == prime
			&& DagannothKingsData.King.forNpcId(2883) == rex
			&& DagannothKingsData.King.forNpcId(2880) == null
			&& DagannothKingsData.King.forNpcId(2884) == null
			&& DagannothKingsData.King.forNpcId(8349) == null;

		final boolean styles = "Ranged".equals(supreme.attackStyle)
			&& "Melee".equals(supreme.weakStyle) && "Magic".equals(supreme.immuneStyle)
			&& supreme.maxHit == 30
			&& "Magic".equals(prime.attackStyle)
			&& "Ranged".equals(prime.weakStyle) && "Melee".equals(prime.immuneStyle)
			&& prime.maxHit == 61
			&& "Melee".equals(rex.attackStyle)
			&& "Magic".equals(rex.weakStyle) && "Ranged".equals(rex.immuneStyle)
			&& rex.maxHit == 28
			&& "Ranged, weak to Melee".equals(supreme.styleText())
			&& "Magic, weak to Ranged".equals(prime.styleText())
			&& "Melee, weak to Magic".equals(rex.styleText());

		final boolean region = DagannothKingsData.REGION_ID == 11589
			&& DagannothKingsData.REGION_MIN_X == 2880
			&& DagannothKingsData.REGION_MIN_Y == 4416
			&& DagannothKingsData.REGION_MAX_X == 2943
			&& DagannothKingsData.REGION_MAX_Y == 4479
			&& DagannothKingsData.isInLair(2880, 4416)
			&& DagannothKingsData.isInLair(2943, 4479)
			&& !DagannothKingsData.isInLair(2879, 4416)
			&& !DagannothKingsData.isInLair(2944, 4479)
			&& !DagannothKingsData.isInLair(2880, 4415)
			&& !DagannothKingsData.isInLair(2943, 4480);

		final boolean spawns = supreme.spawnX == 2907 && supreme.spawnY == 4440
			&& prime.spawnX == 2910 && prime.spawnY == 4457
			&& rex.spawnX == 2923 && rex.spawnY == 4443
			&& "West".equals(supreme.roomPosition)
			&& "North".equals(prime.roomPosition)
			&& "East".equals(rex.roomPosition)
			&& "West (2907, 4440)".equals(supreme.spawnText())
			&& "North (2910, 4457)".equals(prime.spawnText())
			&& "East (2923, 4443)".equals(rex.spawnText())
			&& DagannothKingsData.isSpawnTile(2907, 4440)
			&& DagannothKingsData.isSpawnTile(2910, 4457)
			&& DagannothKingsData.isSpawnTile(2923, 4443)
			&& !DagannothKingsData.isSpawnTile(2907, 4441);

		final boolean constants = DagannothKingsData.RESPAWN_TICKS == 60
			&& DagannothKingsData.RESPAWN_MS == 36_000L
			&& DagannothKingsData.MAX_LIFEPOINTS == 255
			&& DagannothKingsData.BERSERKER_RING_ITEM_ID == 6737
			&& DagannothKingsData.ARCHERS_RING_ITEM_ID == 6733
			&& DagannothKingsData.SEERS_RING_ITEM_ID == 6731
			&& DagannothKingsData.WARRIOR_RING_ITEM_ID == 6735
			&& DagannothKingsData.DRAGON_AXE_ITEM_ID == 6739
			&& DagannothKingsData.INVENTORY_CONTAINER == 93
			&& DagannothKingsData.BANK_CONTAINER == 95
			&& DagannothKingsData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final boolean time = "0:00".equals(DagannothKingsData.formatTime(0L))
			&& "0:00".equals(DagannothKingsData.formatTime(-5L))
			&& "0:01".equals(DagannothKingsData.formatTime(1L))
			&& "0:36".equals(DagannothKingsData.formatTime(36_000L))
			&& "1:00".equals(DagannothKingsData.formatTime(60_000L));

		final String validTagged = messageSummary(DagannothKingsData.parseKillMessage(
			"Your Dagannoth Supreme killcount is now: <col=ff0000>4</col>."));
		final String validPlain = messageSummary(DagannothKingsData.parseKillMessage(
			"Your Dagannoth Prime killcount is now: 0."));
		final String validMax = messageSummary(DagannothKingsData.parseKillMessage(
			"Your Dagannoth Rex killcount is now: 2147483647."));
		final String validSpaces = messageSummary(DagannothKingsData.parseKillMessage(
			"  Your Dagannoth Rex killcount is now: <col=ff0000> 12 </col>.  "));
		final boolean invalid = DagannothKingsData.parseKillMessage(null) == null
			&& DagannothKingsData.parseKillMessage("") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth Supreme killcount is now: oops.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth Supreme killcount is now: -1.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth Supreme killcount is now: <col=ff0000></col>.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth Rex killcount is now: 99999999999.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Corporeal Beast killcount is now: 1.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth killcount is now: 1.") == null
			&& DagannothKingsData.parseKillMessage(
				"Your Dagannoth Supreme slayer count is now: 1.") == null;
		final boolean messages = "SUPREME:4".equals(validTagged)
			&& "PRIME:0".equals(validPlain)
			&& "REX:2147483647".equals(validMax)
			&& "REX:12".equals(validSpaces) && invalid;

		final Map<Integer, Integer> partial = new LinkedHashMap<>();
		partial.put(6737, 1);
		partial.put(6732, 2);
		partial.put(6740, 1);
		final DagannothKingsData.RingGear g1 = DagannothKingsData.gearFor(partial);
		final Map<Integer, Integer> full = new LinkedHashMap<>();
		full.put(6737, 1);
		full.put(6733, 1);
		full.put(6731, 1);
		full.put(6735, 1);
		full.put(6739, 1);
		final DagannothKingsData.RingGear g2 = DagannothKingsData.gearFor(full);
		final DagannothKingsData.RingGear g0 = DagannothKingsData.gearFor(null);
		final boolean gear = g1.ringCount() == 2 && g1.berserker && g1.seers
			&& !g1.archers && !g1.warrior && g1.dragonAxe
			&& "Berserker, Seers".equals(g1.ownedRingsText())
			&& "Archers, Warrior".equals(g1.missingRingsText())
			&& g2.ringCount() == 4 && g2.dragonAxe
			&& "Complete".equals(g2.missingRingsText())
			&& g0.ringCount() == 0 && !g0.dragonAxe
			&& "None".equals(g0.ownedRingsText())
			&& "Berserker, Archers, Seers, Warrior".equals(g0.missingRingsText());

		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		DagannothKingsData.addContainer(merged, new int[]{6737, -1, 6735}, new int[]{1, 0, 1});
		final boolean merge = merged.get(6737) == 1 && merged.get(6735) == 1
			&& !merged.containsKey(-1) && DagannothKingsData.gearFor(merged).ringCount() == 2;

		final DagannothKingsPlugin plugin = new DagannothKingsPlugin(null, null, false);
		final boolean[] all = {true, true, true};
		final int[] spawnX = {2907, 2910, 2923};
		final int[] spawnY = {4440, 4457, 4443};
		final boolean aliveSample = plugin.sample(true, all, spawnX, spawnY, 1000L);
		final String alive = plugin.getAliveCount() + ":" + plugin.statusSummary(1000L)
			+ ":" + plugin.positionSummary();
		plugin.sample(true, all, new int[]{2900, 2910, 2923}, new int[]{4450, 4457, 4443}, 1500L);
		final String moved = plugin.getPositionText(supreme);
		final boolean kill = plugin.applyMessage(
			"Your Dagannoth Supreme killcount is now: <col=ff0000>1</col>.", 2000L);
		final String afterKill = plugin.getAliveCount() + ":" + plugin.statusSummary(2000L);
		plugin.sample(true, all, spawnX, spawnY, 2500L);
		final String dying = plugin.statusSummary(2500L);
		plugin.sample(true, new boolean[]{false, true, true}, spawnX, spawnY, 3600L);
		final String dyingGone = plugin.statusSummary(3600L);
		final String due = plugin.getKingStatus(supreme, 38_000L);
		plugin.sample(true, all, spawnX, spawnY, 39_000L);
		final String returned = plugin.getAliveCount() + ":" + plugin.statusSummary(39_000L);
		plugin.sample(true, all, spawnX, spawnY, 50_000L);
		plugin.sample(true, new boolean[]{true, false, true}, spawnX, spawnY, 50_600L);
		final String blip = plugin.statusSummary(50_600L);
		plugin.sample(true, new boolean[]{true, false, true}, spawnX, spawnY, 51_200L);
		final String missingTimer = plugin.statusSummary(51_200L);
		final boolean ignoreOther = !plugin.applyMessage(null, 52_000L)
			&& !plugin.applyMessage("", 52_000L)
			&& !plugin.applyMessage("Your Dagannoth Supreme killcount is now: oops.", 52_000L)
			&& !plugin.applyMessage("Your Corporeal Beast killcount is now: 1.", 52_000L);
		plugin.sample(false, new boolean[KING_COUNT], null, null, 60_000L);
		final String away = plugin.isInside() + ":" + plugin.getAliveCount() + ":"
			+ plugin.statusSummary(60_000L) + ":" + plugin.positionSummary();
		plugin.sample(true, new boolean[KING_COUNT], null, null, 61_000L);
		final String reenter = plugin.statusSummary(61_000L);
		plugin.applyMessage("Your Dagannoth Rex killcount is now: 2.", 62_000L);
		plugin.resetSession();
		final String reset = plugin.isInside() + ":" + plugin.getAliveCount() + ":"
			+ plugin.statusSummary(63_000L);

		return "ids=" + ids
			+ " styles=" + styles
			+ " region=" + region
			+ " spawns=" + spawns
			+ " constants=" + constants
			+ " time=" + time
			+ " messages=" + messages + ":" + validTagged + "," + validPlain + ","
			+ validMax + "," + validSpaces
			+ " gear=" + gear + ":" + g1.ringCount() + "/4:" + g1.ownedRingsText()
			+ ":" + g1.missingRingsText()
			+ " merge=" + merge
			+ " alive=" + aliveSample + ":" + alive
			+ " moved=" + moved
			+ " kill=" + kill + ":" + afterKill
			+ " dying=" + dying + ":" + dyingGone + ":" + due
			+ " returned=" + returned
			+ " blip=" + blip
			+ " missing=" + missingTimer
			+ " other=" + ignoreOther
			+ " away=" + away
			+ " reenter=" + reenter
			+ " reset=" + reset;
	}
}
