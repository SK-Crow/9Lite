/*
 * 9Lite Kalphite Queen plugin (not RuneLite code).
 *
 * Reads the Kalphite Queen's first form (NPC 1158) and second form (NPC 1160)
 * from the loaded scene in region 13972, shows the current phase and its
 * protection weakness, starts the 45-tick (27 s) respawn timer from the server
 * kill-count message or the second form leaving the scene, and counts owned
 * Dragon chainbodies across the backpack, bank and worn equipment.
 */
package net.runelite.client.plugins.kalphitequeen;

import java.awt.Color;
import java.util.ArrayList;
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
	name = "Kalphite Queen",
	description = "Track the Kalphite Queen phase, respawn timer and Dragon chainbody",
	tags = {"kalphite", "queen", "kq", "kq1", "kq2", "chainbody", "dragon", "boss"},
	configName = KalphiteQueenConfig.GROUP,
	enabledByDefault = true
)
public final class KalphiteQueenPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugKalphite");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final KalphiteQueenPanel panel;

	private boolean inside;
	private boolean alive;
	private boolean sawQueen;
	private KalphiteQueenData.Phase phase;
	/** Consecutive ticks the second form has been absent; 2 starts the respawn timer. */
	private int missingTicks;
	private long respawnAt;
	private long killMessageAt;

	public KalphiteQueenPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	KalphiteQueenPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new KalphiteQueenPanel(this) : null;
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

	public KalphiteQueenPanel getPanel() {
		return panel;
	}

	/** Clears all session state, including the respawn timer, on logout or hop. */
	void resetSession() {
		inside = false;
		alive = false;
		sawQueen = false;
		phase = null;
		missingTicks = 0;
		respawnAt = 0L;
		killMessageAt = 0L;
	}

	public boolean isInside() {
		return inside;
	}

	public boolean isAlive() {
		return alive;
	}

	public KalphiteQueenData.Phase getPhase() {
		return alive ? phase : null;
	}

	public String getPhaseName() {
		final KalphiteQueenData.Phase current = getPhase();
		return current == null ? "Away" : current.displayName;
	}

	public boolean isRespawnTimerRunning(long now) {
		return respawnAt > 0L && now < respawnAt;
	}

	public boolean isRespawnDue(long now) {
		return respawnAt > 0L && now >= respawnAt;
	}

	public String getQueenStatus(long now) {
		if (respawnAt > 0L) {
			return now < respawnAt
				? "Respawn " + KalphiteQueenData.formatTime(respawnAt - now) : "Due";
		}
		if (!inside) {
			return "Away";
		}
		return alive ? "Alive" : "Away";
	}

	/** Overlay status, shortened to Down when the respawn timer setting is off. */
	private String getOverlayStatus(long now, boolean showRespawns) {
		final String status = getQueenStatus(now);
		if (!showRespawns && (status.startsWith("Respawn ") || "Due".equals(status))) {
			return "Down";
		}
		return status;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean nowInside = KalphiteQueenData.isInLair(x, y);
		boolean firstForm = false;
		boolean secondForm = false;
		if (nowInside) {
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null) {
					continue;
				}
				if (npc.type.id == KalphiteQueenData.FIRST_FORM_NPC_ID) {
					firstForm = true;
				} else if (npc.type.id == KalphiteQueenData.SECOND_FORM_NPC_ID) {
					secondForm = true;
				}
			}
		}
		if (sample(nowInside, firstForm, secondForm, now)) {
			if (DEBUG) {
				System.out.println("Kalphite: inside=" + inside
					+ " alive=" + alive
					+ " phase=" + getPhaseName()
					+ " status=" + getQueenStatus(now));
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(boolean nowInside, boolean firstFormPresent, boolean secondFormPresent, long now) {
		final String before = snapshot(now);
		if (!nowInside) {
			// Leaving the lair clears the tracked form but keeps a running countdown.
			inside = false;
			alive = false;
			sawQueen = false;
			phase = null;
			missingTicks = 0;
			if (respawnAt > 0L && now >= respawnAt) {
				respawnAt = 0L;
				killMessageAt = 0L;
			}
			return !before.equals(snapshot(now));
		}
		inside = true;
		final boolean deathAnimation = respawnAt > now && killMessageAt > 0L
			&& now - killMessageAt < KalphiteQueenData.DEATH_ANIMATION_MS;
		if (secondFormPresent && !deathAnimation) {
			alive = true;
			sawQueen = true;
			phase = KalphiteQueenData.Phase.TWO;
			missingTicks = 0;
			respawnAt = 0L;
			killMessageAt = 0L;
		} else if (firstFormPresent && !secondFormPresent) {
			alive = true;
			sawQueen = true;
			phase = KalphiteQueenData.Phase.ONE;
			missingTicks = 0;
			respawnAt = 0L;
			killMessageAt = 0L;
		} else if (phase == KalphiteQueenData.Phase.ONE) {
			// First form dies and transforms into the second form: no respawn timer.
			alive = false;
			phase = null;
			missingTicks = 0;
		} else if (alive && phase == KalphiteQueenData.Phase.TWO) {
			if (missingTicks == 0) {
				// One missing tick is a scene blip; keep the Queen alive until the next tick.
				missingTicks = 1;
			} else {
				missingTicks++;
				if (missingTicks >= 2) {
					alive = false;
					phase = null;
					if (respawnAt == 0L) {
						respawnAt = now + KalphiteQueenData.RESPAWN_MS;
						killMessageAt = 0L;
					}
				}
			}
		} else {
			alive = false;
			phase = null;
		}
		return !before.equals(snapshot(now));
	}

	private String snapshot(long now) {
		return inside + ":" + alive + ":" + sawQueen + ":" + phase + ":" + missingTicks
			+ ":" + respawnAt + ":" + killMessageAt + ":" + getQueenStatus(now)
			+ ":" + getPhaseName();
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
				System.out.println("Kalphite: kill message -> " + getQueenStatus(System.currentTimeMillis()));
			}
			refreshPanel();
		}
	}

	/** Applies one server message; true when the respawn timer changed. */
	boolean applyMessage(String message, long now) {
		if (KalphiteQueenData.parseKillMessage(message) == null) {
			return false;
		}
		sawQueen = true;
		alive = false;
		phase = null;
		missingTicks = 0;
		respawnAt = now + KalphiteQueenData.RESPAWN_MS;
		killMessageAt = now;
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
		final Inv inventory = (Inv) Inv.objectContainerCache.get(KalphiteQueenData.INVENTORY_CONTAINER);
		if (inventory != null) {
			KalphiteQueenData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(KalphiteQueenData.BANK_CONTAINER);
		if (bank != null) {
			KalphiteQueenData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(KalphiteQueenData.EQUIPMENT_COMPONENT);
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
		final KalphiteQueenConfig config = configManager.getConfig(KalphiteQueenConfig.class);
		if (!config.showOverlay() || !inside) {
			return;
		}
		final long now = System.currentTimeMillis();
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		final String status = getOverlayStatus(now, config.showRespawn());
		lines.add("Status: " + status);
		colors.add("Alive".equals(status) ? VALUE_COLOR
			: "Away".equals(status) ? TEXT_COLOR : WARN_COLOR);
		final KalphiteQueenData.Phase current = getPhase();
		if (config.showPhase() && current != null) {
			lines.add("Phase: " + current.displayName);
			colors.add(current == KalphiteQueenData.Phase.ONE ? TEXT_COLOR : WARN_COLOR);
			lines.add("Weak to: " + current.weakTo);
			colors.add(VALUE_COLOR);
		}
		if (config.showGear()) {
			final KalphiteQueenData.DragonChainGear gear =
				KalphiteQueenData.gearFor(readOwnedItems());
			lines.add("Dragon chainbody: " + gear.statusText());
			colors.add(gear.chainbody ? VALUE_COLOR : TEXT_COLOR);
		}
		final String title = "Kalphite Queen";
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

	/** Synthetic check for --kalphite-queen-test, covering data, parsing and state. */
	public static String kalphiteQueenTestSummary() {
		final KalphiteQueenData.Phase one = KalphiteQueenData.Phase.ONE;
		final KalphiteQueenData.Phase two = KalphiteQueenData.Phase.TWO;

		final boolean ids = one.npcId == 1158 && two.npcId == 1160
			&& "Phase one".equals(one.displayName) && "Phase two".equals(two.displayName)
			&& KalphiteQueenData.FIRST_FORM_NPC_ID == 1158
			&& KalphiteQueenData.SECOND_FORM_NPC_ID == 1160
			&& KalphiteQueenData.Phase.forNpcId(1158) == one
			&& KalphiteQueenData.Phase.forNpcId(1160) == two
			&& KalphiteQueenData.Phase.forNpcId(1157) == null
			&& KalphiteQueenData.Phase.forNpcId(1161) == null
			&& KalphiteQueenData.Phase.forNpcId(2881) == null;

		final boolean protect = "Magic and Ranged".equals(one.protectedFrom)
			&& "Melee".equals(one.weakTo)
			&& "Melee".equals(two.protectedFrom)
			&& "Magic or Ranged".equals(two.weakTo);

		final boolean region = KalphiteQueenData.REGION_ID == 13972
			&& KalphiteQueenData.REGION_MIN_X == 3456
			&& KalphiteQueenData.REGION_MIN_Y == 9472
			&& KalphiteQueenData.REGION_MAX_X == 3519
			&& KalphiteQueenData.REGION_MAX_Y == 9535
			&& KalphiteQueenData.isInLair(3456, 9472)
			&& KalphiteQueenData.isInLair(3519, 9535)
			&& !KalphiteQueenData.isInLair(3455, 9472)
			&& !KalphiteQueenData.isInLair(3520, 9535)
			&& !KalphiteQueenData.isInLair(3456, 9471)
			&& !KalphiteQueenData.isInLair(3519, 9536);

		final boolean spawns = KalphiteQueenData.SPAWN_X == 3484
			&& KalphiteQueenData.SPAWN_Y == 9491
			&& KalphiteQueenData.isSpawnTile(3484, 9491)
			&& KalphiteQueenData.isInLair(3484, 9491)
			&& !KalphiteQueenData.isSpawnTile(3484, 9492);

		final boolean constants = KalphiteQueenData.RESPAWN_TICKS == 45
			&& KalphiteQueenData.RESPAWN_MS == 27_000L
			&& KalphiteQueenData.MAX_LIFEPOINTS == 255
			&& KalphiteQueenData.TRANSFORM_ANIMATION == 6270
			&& KalphiteQueenData.TRANSFORM_GRAPHIC == 1055
			&& KalphiteQueenData.DRAGON_CHAINBODY_ITEM_ID == 3140
			&& KalphiteQueenData.DRAGON_CHAINBODY_NOTED_ID == 3141
			&& KalphiteQueenData.INVENTORY_CONTAINER == 93
			&& KalphiteQueenData.BANK_CONTAINER == 95
			&& KalphiteQueenData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final boolean time = "0:00".equals(KalphiteQueenData.formatTime(0L))
			&& "0:00".equals(KalphiteQueenData.formatTime(-5L))
			&& "0:01".equals(KalphiteQueenData.formatTime(1L))
			&& "0:27".equals(KalphiteQueenData.formatTime(27_000L))
			&& "1:00".equals(KalphiteQueenData.formatTime(60_000L));

		final Integer validTagged = KalphiteQueenData.parseKillMessage(
			"Your Kalphite Queen killcount is now: <col=ff0000>5</col>.");
		final Integer validPlain = KalphiteQueenData.parseKillMessage(
			"Your Kalphite Queen killcount is now: 0.");
		final Integer validMax = KalphiteQueenData.parseKillMessage(
			"Your Kalphite Queen killcount is now: 2147483647.");
		final Integer validSpaces = KalphiteQueenData.parseKillMessage(
			"  Your Kalphite Queen killcount is now: <col=ff0000> 12 </col>.  ");
		final boolean invalidMessage = KalphiteQueenData.parseKillMessage(null) == null
			&& KalphiteQueenData.parseKillMessage("") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite Queen killcount is now: oops.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite Queen killcount is now: -1.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite Queen killcount is now: <col=ff0000></col>.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite Queen killcount is now: 99999999999.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Dagannoth Rex killcount is now: 1.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite Queen slayer count is now: 1.") == null
			&& KalphiteQueenData.parseKillMessage(
				"Your Kalphite killcount is now: 1.") == null;
		final boolean messages = validTagged != null && validTagged == 5
			&& validPlain != null && validPlain == 0
			&& validMax != null && validMax == Integer.MAX_VALUE
			&& validSpaces != null && validSpaces == 12
			&& invalidMessage;

		final Map<Integer, Integer> normal = new LinkedHashMap<>();
		normal.put(3140, 1);
		final Map<Integer, Integer> noted = new LinkedHashMap<>();
		noted.put(3141, 2);
		final Map<Integer, Integer> zero = new LinkedHashMap<>();
		zero.put(3140, 0);
		final boolean gear = KalphiteQueenData.gearFor(normal).chainbody
			&& "Owned".equals(KalphiteQueenData.gearFor(normal).statusText())
			&& KalphiteQueenData.gearFor(noted).chainbody
			&& !KalphiteQueenData.gearFor(zero).chainbody
			&& "None".equals(KalphiteQueenData.gearFor(zero).statusText())
			&& !KalphiteQueenData.gearFor(null).chainbody;

		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		KalphiteQueenData.addContainer(merged, new int[]{3140, -1, 3141}, new int[]{3, 0, 1});
		final boolean merge = merged.get(3140) == 3 && merged.get(3141) == 1
			&& !merged.containsKey(-1) && KalphiteQueenData.gearFor(merged).chainbody;

		final KalphiteQueenPlugin plugin = new KalphiteQueenPlugin(null, null, false);
		plugin.sample(true, true, false, 1000L);
		final String phaseOne = plugin.getPhaseName() + ":" + plugin.getQueenStatus(1000L);
		plugin.sample(true, false, true, 1600L);
		final String phaseTwo = plugin.getPhaseName() + ":" + plugin.getQueenStatus(1600L);
		plugin.sample(true, false, false, 2200L);
		final String blip = plugin.getPhaseName() + ":" + plugin.getQueenStatus(2200L);
		plugin.sample(true, false, false, 2800L);
		final String killTimer = plugin.getQueenStatus(2800L) + ":" + plugin.getPhaseName();
		final String midTimer = plugin.getQueenStatus(15_000L);
		final String due = plugin.getQueenStatus(30_000L);
		plugin.sample(true, true, false, 31_000L);
		final String backAlive = plugin.getQueenStatus(31_000L) + ":" + plugin.getPhaseName();

		final KalphiteQueenPlugin transformPlugin = new KalphiteQueenPlugin(null, null, false);
		transformPlugin.sample(true, true, false, 1000L);
		transformPlugin.sample(true, false, false, 1600L);
		final String transformGap = transformPlugin.getQueenStatus(1600L) + ":"
			+ transformPlugin.isRespawnTimerRunning(1600L);
		transformPlugin.sample(true, false, true, 2200L);
		final String transformDone = transformPlugin.getPhaseName() + ":"
			+ transformPlugin.getQueenStatus(2200L);

		final boolean killMsg = plugin.applyMessage(
			"Your Kalphite Queen killcount is now: <col=ff0000>3</col>.", 40_000L);
		final String msgTimer = plugin.getQueenStatus(40_000L) + ":" + plugin.getPhaseName();
		plugin.sample(true, false, true, 40_500L);
		final String dying = plugin.getQueenStatus(40_500L);
		plugin.sample(true, false, false, 42_000L);
		final String afterGuard = plugin.getQueenStatus(42_000L);
		final String msgDue = plugin.getQueenStatus(67_000L);
		plugin.sample(true, true, false, 68_000L);
		final String msgReturned = plugin.getQueenStatus(68_000L) + ":" + plugin.getPhaseName();

		final boolean ignoreOther = !plugin.applyMessage(null, 70_000L)
			&& !plugin.applyMessage("", 70_000L)
			&& !plugin.applyMessage("Your Kalphite Queen killcount is now: oops.", 70_000L)
			&& !plugin.applyMessage("Your Dagannoth Rex killcount is now: 1.", 70_000L)
			&& !plugin.applyMessage("Your Kalphite Queen slayer count is now: 1.", 70_000L);

		plugin.applyMessage("Your Kalphite Queen killcount is now: 4.", 80_000L);
		plugin.sample(false, false, false, 81_000L);
		final String away = plugin.isInside() + ":" + plugin.getQueenStatus(81_000L) + ":"
			+ plugin.isRespawnTimerRunning(81_000L);
		plugin.sample(true, true, false, 82_000L);
		final String reenter = plugin.getQueenStatus(82_000L) + ":" + plugin.getPhaseName()
			+ ":" + plugin.isRespawnTimerRunning(82_000L);

		plugin.applyMessage("Your Kalphite Queen killcount is now: 5.", 90_000L);
		plugin.resetSession();
		final String reset = plugin.isInside() + ":" + plugin.getQueenStatus(91_000L)
			+ ":" + plugin.getPhaseName() + ":" + plugin.isRespawnTimerRunning(91_000L);

		return "ids=" + ids
			+ " protect=" + protect
			+ " region=" + region
			+ " spawns=" + spawns
			+ " constants=" + constants
			+ " time=" + time
			+ " messages=" + messages + ":" + validTagged + "," + validPlain + ","
			+ validMax + "," + validSpaces
			+ " gear=" + gear
			+ " merge=" + merge
			+ " phaseOne=" + phaseOne
			+ " phaseTwo=" + phaseTwo
			+ " blip=" + blip
			+ " kill=" + killTimer + ":" + midTimer + ":" + due + ":" + backAlive
			+ " transform=" + transformGap + ":" + transformDone
			+ " msg=" + killMsg + ":" + msgTimer + ":" + dying + ":" + afterGuard + ":"
			+ msgDue + ":" + msgReturned
			+ " other=" + ignoreOther
			+ " away=" + away
			+ " reenter=" + reenter
			+ " reset=" + reset;
	}
}
