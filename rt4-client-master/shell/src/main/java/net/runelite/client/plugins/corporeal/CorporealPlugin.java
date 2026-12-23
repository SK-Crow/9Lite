/*
 * 9Lite Corporeal Beast plugin (not RuneLite code).
 *
 * Reads the Corporeal Beast (NPC 8133) and dark energy core (NPC 8127) from
 * the loaded scene, watches the stomp animation (10496) and graphic (1834),
 * starts the 80-tick respawn countdown from the server's kill-count message or
 * the Beast leaving the nearby scene, and counts the owned pieces for each of
 * the four spirit shields from the inventory, bank and equipment.
 */
package net.runelite.client.plugins.corporeal;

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
	name = "Corporeal Beast",
	description = "Track the Corporeal Beast respawn, stomp and dark core warnings and spirit shield pieces",
	tags = {"corp", "corporeal", "beast", "sigil", "spirit", "shield", "boss"},
	configName = CorporealConfig.GROUP,
	enabledByDefault = true
)
public final class CorporealPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int STOMP_WARNING_TICKS = 3;
	private static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;
	/** After the kill message the Beast may still show its death animation. */
	private static final long DEATH_ANIMATION_MS = 1500L;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugCorp");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final CorporealPanel panel;

	private boolean inside;
	private boolean alive;
	private boolean sawCorp;
	private boolean darkCoreActive;
	private int stompTicks;
	/** Consecutive ticks the Beast has been absent; 2 starts the respawn timer. */
	private int missingTicks;
	private long respawnAt;
	private long killMessageAt;
	private boolean changed;

	public CorporealPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	CorporealPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new CorporealPanel(this) : null;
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

	public CorporealPanel getPanel() {
		return panel;
	}

	/** Clears all session state, including the respawn timer, on logout or hop. */
	void resetSession() {
		inside = false;
		alive = false;
		sawCorp = false;
		darkCoreActive = false;
		stompTicks = 0;
		missingTicks = 0;
		respawnAt = 0L;
		killMessageAt = 0L;
		changed = true;
	}

	public boolean isInside() {
		return inside;
	}

	public boolean isAlive() {
		return alive;
	}

	public boolean isDarkCoreActive() {
		return darkCoreActive;
	}

	public boolean isStompWarning() {
		return stompTicks > 0;
	}

	public boolean isRespawnTimerRunning(long now) {
		return respawnAt > 0L && now < respawnAt;
	}

	public String getBossStatus(long now) {
		if (respawnAt > 0L) {
			return now < respawnAt ? "Respawn " + CorporealData.formatTime(respawnAt - now) : "Due";
		}
		if (!inside) {
			return "Away";
		}
		return alive ? "Alive" : "Away";
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean nowInside = CorporealData.isInLair(x, y);
		boolean corpAlive = false;
		boolean core = false;
		boolean stomp = false;
		if (nowInside) {
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null) {
					continue;
				}
				if (npc.type.id == CorporealData.CORP_NPC_ID) {
					corpAlive = true;
					if (CorporealData.isStomp(npc.seqId, npc.spotAnimId)) {
						stomp = true;
					}
				} else if (npc.type.id == CorporealData.DARK_CORE_NPC_ID) {
					core = true;
				}
			}
		}
		final boolean nearSpawn = nowInside && CorporealData.isNearSpawn(x, y);
		if (sample(nowInside, corpAlive, nearSpawn, core, stomp, now)) {
			if (DEBUG) {
				System.out.println("Corp: inside=" + inside
					+ " alive=" + alive
					+ " core=" + darkCoreActive
					+ " stomp=" + stompTicks
					+ " status=" + getBossStatus(now));
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(boolean nowInside, boolean corpAlive, boolean nearSpawn,
		boolean coreActive, boolean stomp, long now) {
		final String before = snapshot(now);
		if (!nowInside) {
			inside = false;
			alive = false;
			sawCorp = false;
			darkCoreActive = false;
			stompTicks = 0;
			missingTicks = 0;
			if (respawnAt > 0L && now >= respawnAt) {
				respawnAt = 0L;
				killMessageAt = 0L;
			}
			return !before.equals(snapshot(now));
		}
		inside = true;
		final boolean deathAnimation = respawnAt > now && killMessageAt > 0L
			&& now - killMessageAt < DEATH_ANIMATION_MS;
		if (corpAlive && !deathAnimation) {
			alive = true;
			sawCorp = true;
			missingTicks = 0;
			respawnAt = 0L;
			killMessageAt = 0L;
			if (stomp) {
				stompTicks = STOMP_WARNING_TICKS;
			} else if (stompTicks > 0) {
				stompTicks--;
			}
			darkCoreActive = coreActive;
		} else {
			if (corpAlive) {
				alive = false;
			} else if (sawCorp) {
				missingTicks++;
				if (missingTicks >= 2) {
					alive = false;
					if (respawnAt == 0L && nearSpawn) {
						respawnAt = now + CorporealData.RESPAWN_MS;
					}
				}
			} else {
				alive = false;
			}
			if (stompTicks > 0) {
				stompTicks--;
			}
			darkCoreActive = false;
		}
		return !before.equals(snapshot(now));
	}

	private String snapshot(long now) {
		return inside + ":" + alive + ":" + sawCorp + ":" + darkCoreActive + ":"
			+ stompTicks + ":" + missingTicks + ":" + respawnAt + ":" + killMessageAt + ":"
			+ getBossStatus(now);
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
				System.out.println("Corp: kill message -> " + getBossStatus(System.currentTimeMillis()));
			}
			refreshPanel();
		}
	}

	/** Applies one server message; true when the respawn timer changed. */
	boolean applyMessage(String message, long now) {
		if (!CorporealData.isCorpKillMessage(message)) {
			return false;
		}
		sawCorp = true;
		alive = false;
		respawnAt = now + CorporealData.RESPAWN_MS;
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
		final Inv inventory = (Inv) Inv.objectContainerCache.get(CorporealData.INVENTORY_CONTAINER);
		if (inventory != null) {
			CorporealData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(CorporealData.BANK_CONTAINER);
		if (bank != null) {
			CorporealData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(EQUIPMENT_COMPONENT);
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
		final CorporealConfig config = configManager.getConfig(CorporealConfig.class);
		if (!config.showOverlay() || !inside) {
			return;
		}
		final long now = System.currentTimeMillis();
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		if (config.showRespawn()) {
			lines.add("Status: " + getBossStatus(now));
			colors.add("Alive".equals(getBossStatus(now)) ? VALUE_COLOR : WARN_COLOR);
		}
		if (isStompWarning()) {
			lines.add("Stomp! Move out!");
			colors.add(WARN_COLOR);
		}
		if (darkCoreActive) {
			lines.add("Dark core active");
			colors.add(WARN_COLOR);
		}
		if (config.showSpiritShields()) {
			final Map<CorporealData.SpiritShield, CorporealData.ShieldPieces> pieces =
				CorporealData.allPieces(readOwnedItems());
			for (CorporealData.SpiritShield shield : CorporealData.SpiritShield.values()) {
				final CorporealData.ShieldPieces state = pieces.get(shield);
				lines.add(shield.displayName + ": " + state.ownedCount() + "/3");
				colors.add(state.ownedCount() == 3 ? VALUE_COLOR : TEXT_COLOR);
			}
		}
		final String title = "Corporeal Beast";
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

	/** Synthetic check for --corporeal-test, covering data, pieces and state. */
	public static String corporealTestSummary() {
		final CorporealData.SpiritShield[] shields = CorporealData.SpiritShield.values();
		final StringBuilder shieldIds = new StringBuilder();
		for (CorporealData.SpiritShield shield : shields) {
			if (shieldIds.length() > 0) {
				shieldIds.append(',');
			}
			shieldIds.append(shield.displayName).append(':')
				.append(shield.sigilId).append("->").append(shield.shieldId);
		}
		final boolean ids = CorporealData.CORP_NPC_ID == 8133
			&& CorporealData.DARK_CORE_NPC_ID == 8127
			&& CorporealData.STOMP_ANIMATION == 10496
			&& CorporealData.STOMP_GRAPHIC == 1834
			&& CorporealData.SPAWN_X == 2993 && CorporealData.SPAWN_Y == 4380;
		final boolean region = CorporealData.isInLair(2974, 4369)
			&& CorporealData.isInLair(3007, 4400)
			&& !CorporealData.isInLair(2973, 4369)
			&& !CorporealData.isInLair(3008, 4400)
			&& !CorporealData.isInLair(2974, 4368)
			&& !CorporealData.isInLair(3007, 4401);
		final boolean near = CorporealData.isNearSpawn(2993, 4380)
			&& CorporealData.isNearSpawn(3005, 4392)
			&& !CorporealData.isNearSpawn(3008, 4380)
			&& !CorporealData.isNearSpawn(2993, 4395);
		final boolean stomp = CorporealData.isStomp(10496, -1)
			&& CorporealData.isStomp(-1, 1834)
			&& !CorporealData.isStomp(10410, 1823)
			&& !CorporealData.isStomp(-1, -1);
		final boolean time = "0:00".equals(CorporealData.formatTime(0L))
			&& "0:01".equals(CorporealData.formatTime(1L))
			&& "0:48".equals(CorporealData.formatTime(CorporealData.RESPAWN_MS))
			&& "1:00".equals(CorporealData.formatTime(60_000L));
		final boolean respawn = CorporealData.RESPAWN_TICKS == 80
			&& CorporealData.RESPAWN_MS == 48_000L;

		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		counts.put(CorporealData.SpiritShield.ARCANE.sigilId, 1);
		counts.put(CorporealData.HOLY_ELIXIR, 1);
		counts.put(CorporealData.SPIRIT_SHIELD, 1);
		counts.put(CorporealData.SpiritShield.ELYSIAN.shieldId, 1);
		counts.put(CorporealData.SpiritShield.DIVINE.sigilId, 1);
		final Map<CorporealData.SpiritShield, CorporealData.ShieldPieces> pieces =
			CorporealData.allPieces(counts);
		final StringBuilder pieceSummary = new StringBuilder();
		for (CorporealData.SpiritShield shield : shields) {
			final CorporealData.ShieldPieces state = pieces.get(shield);
			if (pieceSummary.length() > 0) {
				pieceSummary.append('|');
			}
			pieceSummary.append(shield.displayName).append(':')
				.append(state.ownedCount()).append('/').append(3).append(':')
				.append(state.ownedText()).append(':').append(state.missingText());
		}
		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		CorporealData.addContainer(merged, new int[]{13746, -1, 13754}, new int[]{5, 0, 1});
		final boolean merge = merged.get(13746) == 5 && merged.get(13754) == 1
			&& !merged.containsKey(-1) && CorporealData.piecesFor(
				CorporealData.SpiritShield.ARCANE, merged).ownedCount() == 2;

		final CorporealPlugin plugin = new CorporealPlugin(null, null, false);
		plugin.sample(true, true, true, false, false, 1000L);
		final String alive = plugin.getBossStatus(1000L);
		plugin.sample(true, true, true, true, true, 1600L);
		final boolean warn = plugin.isDarkCoreActive() && plugin.isStompWarning();
		plugin.sample(true, true, true, false, false, 2200L);
		final boolean stomp2 = plugin.isStompWarning();
		plugin.sample(true, true, true, false, false, 2800L);
		final boolean stomp1 = plugin.isStompWarning();
		plugin.sample(true, true, true, false, false, 3400L);
		final boolean stomp0 = plugin.isStompWarning();
		plugin.sample(true, false, true, false, false, 3500L);
		final String blip = plugin.getBossStatus(3500L);
		plugin.sample(true, false, true, false, false, 4000L);
		final String killTimer = plugin.getBossStatus(4000L);
		final String midTimer = plugin.getBossStatus(46000L);
		final String due = plugin.getBossStatus(52000L);
		plugin.sample(true, true, true, false, false, 53000L);
		final String backAlive = plugin.getBossStatus(53000L);
		final boolean killMsg = plugin.applyMessage(
			"Your Corporeal Beast killcount is now: <col=ff0000>3</col>.", 60000L);
		final String msgTimer = plugin.getBossStatus(60000L);
		plugin.sample(true, true, true, false, false, 60500L);
		final String dying = plugin.getBossStatus(60500L);
		plugin.sample(true, true, true, false, false, 62000L);
		final String respawned = plugin.getBossStatus(62000L);
		final boolean ignoreOther = !plugin.applyMessage("The Beast devoured your familiar!", 70000L);
		plugin.sample(false, false, false, false, false, 70000L);
		final String away = plugin.getBossStatus(70000L);
		plugin.resetSession();
		final String reset = plugin.getBossStatus(70000L)
			+ ":" + plugin.isDarkCoreActive() + ":" + plugin.isStompWarning()
			+ ":" + plugin.isRespawnTimerRunning(70000L);

		return "ids=" + ids
			+ " shields=" + shields.length + " " + shieldIds
			+ " region=" + region
			+ " near=" + near
			+ " stomp=" + stomp
			+ " time=" + time
			+ " respawn=" + respawn
			+ " pieces=" + pieceSummary
			+ " merge=" + merge
			+ " alive=" + alive
			+ " warn=" + warn
			+ " stompTicks=" + stomp2 + "," + stomp1 + "," + stomp0
			+ " blip=" + blip
			+ " kill=" + killTimer + "," + midTimer + "," + due
			+ " back=" + backAlive
			+ " msg=" + killMsg + ":" + msgTimer + ":" + dying + ":" + respawned
			+ " other=" + ignoreOther
			+ " away=" + away
			+ " reset=" + reset;
	}
}
