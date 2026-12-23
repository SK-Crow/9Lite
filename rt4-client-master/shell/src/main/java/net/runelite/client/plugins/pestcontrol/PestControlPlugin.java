/*
 * 9Lite Pest Control plugin (not RuneLite code).
 *
 * Reads the Pest Control overlay (interface 408) while a game is running:
 * child 0 is the win timer ("20 min" down to "1 min"), children 13 to 16 are
 * the four portal healths (purple west, blue east, yellow south-east and red
 * south-west), and varp 719 holds the destroyed-portal bitmask (value << 28).
 * Counts spinners (NPC 3747-3751) in the loaded scene, follows the four shield
 * drop messages and counts owned Void Knight armour pieces across the
 * backpack, bank and worn equipment.
 */
package net.runelite.client.plugins.pestcontrol;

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
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.Node;
import rt4.Npc;
import rt4.NpcList;
import rt4.PlayerList;
import rt4.VarpDomain;

@PluginDescriptor(
	name = "Pest Control",
	description = "Show portal health, which portals remain, spinner count, win timer and Void Knight armour",
	tags = {"pest", "control", "void", "knight", "portal", "spinner", "minigame"},
	configName = PestControlConfig.GROUP,
	enabledByDefault = true
)
public final class PestControlPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugPestControl");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final PestControlPanel panel;

	private boolean inside;
	private final int[] portalHealth = {-1, -1, -1, -1};
	private int deadMask;
	private final boolean[] shieldDropped = new boolean[PestControlData.PORTAL_COUNT];
	private int spinnerCount;
	private int winMinutes = -1;

	public PestControlPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	PestControlPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new PestControlPanel(this) : null;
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

	public PestControlPanel getPanel() {
		return panel;
	}

	/** Clears all session state on leaving, logout, hop, connection loss or shutdown. */
	void resetSession() {
		inside = false;
		Arrays.fill(portalHealth, -1);
		deadMask = 0;
		Arrays.fill(shieldDropped, false);
		spinnerCount = 0;
		winMinutes = -1;
	}

	public boolean isInside() {
		return inside;
	}

	public String getActivityStatus() {
		return inside ? "In game" : "Away";
	}

	public int getPortalHealth(int index) {
		return index >= 0 && index < portalHealth.length ? portalHealth[index] : -1;
	}

	public int getRemainingCount() {
		int count = 0;
		for (int i = 0; i < PestControlData.PORTAL_COUNT; i++) {
			if (isPortalRemaining(i)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * A portal remains while its health text is above zero. A stale varp mask
	 * from an earlier game never overrides a live positive health string.
	 */
	public boolean isPortalRemaining(int index) {
		if (!inside || index < 0 || index >= PestControlData.PORTAL_COUNT) {
			return false;
		}
		final int health = portalHealth[index];
		if (health > 0) {
			return true;
		}
		if (health == 0) {
			return false;
		}
		return (deadMask & (1 << index)) == 0;
	}

	public boolean isShieldDropped(int index) {
		return inside && index >= 0 && index < shieldDropped.length && shieldDropped[index];
	}

	public String getPortalStatusText(int index) {
		if (!inside) {
			return "Away";
		}
		if (!isPortalRemaining(index)) {
			return "Destroyed";
		}
		final int health = portalHealth[index];
		if (health < 0) {
			return "Unknown";
		}
		return health + (isShieldDropped(index) ? " (open)" : " (shielded)");
	}

	public int getSpinnerCount() {
		return spinnerCount;
	}

	public String getTimerText() {
		return inside ? PestControlData.formatTimer(winMinutes) : "-";
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final boolean active = isInterfaceOpen(PestControlData.INTERFACE_ID);
		int[] health = null;
		int minutes = -1;
		if (active) {
			final Component[] children = readInterfaceChildren();
			if (children != null) {
				final String[] texts = new String[PestControlData.PORTAL_COUNT];
				for (int i = 0; i < PestControlData.PORTAL_COUNT; i++) {
					texts[i] = childText(children, PestControlData.PORTAL_HEALTH_FIRST_CHILD + i);
				}
				health = PestControlData.parsePortalHealth(texts);
				final Integer parsedTimer = PestControlData.parseTimer(
					childText(children, PestControlData.TIMER_CHILD));
				if (parsedTimer != null) {
					minutes = parsedTimer;
				}
			}
		}
		final int mask = active && VarpDomain.activeVarps.length > PestControlData.PORTALS_DEAD_VARP
			? PestControlData.parseDeadMask(VarpDomain.activeVarps[PestControlData.PORTALS_DEAD_VARP]) : 0;
		final int spinners = active ? scanSpinners() : 0;
		if (sample(active, health, mask, spinners, minutes)) {
			if (DEBUG) {
				System.out.println("PestControl: " + snapshot());
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(boolean active, int[] health, int mask, int spinners, int minutes) {
		final String before = snapshot();
		if (!active) {
			resetSession();
			return !before.equals(snapshot());
		}
		inside = true;
		if (health != null) {
			for (int i = 0; i < PestControlData.PORTAL_COUNT && i < health.length; i++) {
				if (health[i] >= 0) {
					portalHealth[i] = health[i];
				}
			}
		}
		deadMask = mask & PestControlData.PORTALS_DEAD_MASK;
		spinnerCount = Math.max(0, spinners);
		if (minutes >= 0) {
			winMinutes = minutes;
		}
		return !before.equals(snapshot());
	}

	private String snapshot() {
		final StringBuilder health = new StringBuilder();
		final StringBuilder shields = new StringBuilder();
		for (int i = 0; i < PestControlData.PORTAL_COUNT; i++) {
			if (i > 0) {
				health.append(',');
				shields.append(',');
			}
			health.append(portalHealth[i]);
			shields.append(shieldDropped[i] ? "open" : "up");
		}
		return inside + ":" + getRemainingCount() + ":" + spinnerCount + ":" + getTimerText()
			+ ":" + health + ":" + shields;
	}

	private static String childText(Component[] children, int childId) {
		if (children == null || childId < 0 || childId >= children.length) {
			return null;
		}
		final Component child = children[childId];
		return child == null || child.text == null ? null : child.text.toString();
	}

	private static Component[] readInterfaceChildren() {
		final Component[][] all = InterfaceList.components;
		if (all == null || all.length <= PestControlData.INTERFACE_ID
			|| all[PestControlData.INTERFACE_ID] == null) {
			return null;
		}
		return all[PestControlData.INTERFACE_ID];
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

	private static int scanSpinners() {
		int count = 0;
		for (int i = 0; i < NpcList.npcs.length; i++) {
			final Npc npc = NpcList.npcs[i];
			if (npc != null && npc.type != null && PestControlData.isSpinnerNpcId(npc.type.id)) {
				count++;
			}
		}
		return count;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.DIALOG
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = Text.removeTags(event.getMessage()).trim();
		if (applyShieldMessage(message)) {
			if (DEBUG) {
				System.out.println("PestControl: shield message -> " + message);
			}
			refreshPanel();
		}
	}

	/** Marks one portal's shield as dropped; true when that state changed. */
	boolean applyShieldMessage(String message) {
		final PestControlData.Portal portal = PestControlData.parseShieldMessage(message);
		if (portal == null || !inside || shieldDropped[portal.index]) {
			return false;
		}
		shieldDropped[portal.index] = true;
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
		final Inv inventory = (Inv) Inv.objectContainerCache.get(PestControlData.INVENTORY_CONTAINER);
		if (inventory != null) {
			PestControlData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(PestControlData.BANK_CONTAINER);
		if (bank != null) {
			PestControlData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(PestControlData.EQUIPMENT_COMPONENT);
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
		final PestControlConfig config = configManager.getConfig(PestControlConfig.class);
		if (!config.showOverlay() || !inside) {
			return;
		}
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		if (config.showTimer()) {
			lines.add("Time left: " + getTimerText());
			colors.add(VALUE_COLOR);
		}
		if (config.showPortals()) {
			final int remaining = getRemainingCount();
			lines.add("Portals: " + remaining + "/4 remain");
			colors.add(remaining > 0 ? VALUE_COLOR : WARN_COLOR);
			for (PestControlData.Portal portal : PestControlData.Portal.values()) {
				final int health = getPortalHealth(portal.index);
				lines.add(portal.displayName() + ": " + getPortalStatusText(portal.index));
				colors.add(!isPortalRemaining(portal.index) ? TEXT_COLOR
					: health <= 50 && health >= 0 ? WARN_COLOR : VALUE_COLOR);
			}
		}
		if (config.showSpinners()) {
			lines.add("Spinners: " + spinnerCount);
			colors.add(spinnerCount > 0 ? WARN_COLOR : VALUE_COLOR);
		}
		if (config.showGear()) {
			final PestControlData.VoidGear gear = PestControlData.gearFor(readOwnedItems());
			lines.add("Void armour: " + gear.armourCount() + "/4");
			colors.add(gear.hasArmourSet() ? VALUE_COLOR : TEXT_COLOR);
			if (gear.mace) {
				lines.add("Void mace: Owned");
				colors.add(VALUE_COLOR);
			}
		}
		final String title = "Pest Control";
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

	private static String state(PestControlPlugin plugin) {
		return plugin.snapshot();
	}

	/** Synthetic check for --pest-control-test, covering data, parsing and state. */
	public static String pestControlTestSummary() {
		final PestControlData.Portal[] portals = PestControlData.Portal.values();
		final boolean ids = portals.length == 4
			&& portals[0] == PestControlData.Portal.PURPLE && "Purple (west)".equals(portals[0].displayName())
			&& portals[1] == PestControlData.Portal.BLUE && "Blue (east)".equals(portals[1].displayName())
			&& portals[2] == PestControlData.Portal.YELLOW && "Yellow (south-east)".equals(portals[2].displayName())
			&& portals[3] == PestControlData.Portal.RED && "Red (south-west)".equals(portals[3].displayName())
			&& portals[0].localX == 4 && portals[0].localY == 31
			&& portals[1].localX == 56 && portals[1].localY == 28
			&& portals[2].localX == 45 && portals[2].localY == 10
			&& portals[3].localX == 21 && portals[3].localY == 9
			&& PestControlData.portalIndexForNpcId(6142) == 0
			&& PestControlData.portalIndexForNpcId(6145) == 3
			&& PestControlData.portalIndexForNpcId(6146) == 0
			&& PestControlData.portalIndexForNpcId(6149) == 3
			&& PestControlData.portalIndexForNpcId(6150) == 0
			&& PestControlData.portalIndexForNpcId(6157) == 3
			&& PestControlData.portalIndexForNpcId(7551) == 0
			&& PestControlData.portalIndexForNpcId(7558) == 3
			&& PestControlData.portalIndexForNpcId(6141) == -1
			&& PestControlData.portalIndexForNpcId(6158) == -1
			&& PestControlData.portalIndexForNpcId(7550) == -1
			&& PestControlData.portalIndexForNpcId(7559) == -1
			&& PestControlData.isSpinnerNpcId(3747) && PestControlData.isSpinnerNpcId(3751)
			&& !PestControlData.isSpinnerNpcId(3746) && !PestControlData.isSpinnerNpcId(3752)
			&& PestControlData.SQUIRE_NPC_ID == 3782
			&& PestControlData.SQUIRE_NPC_ID_ALTERNATE == 3785
			&& PestControlData.VOID_KNIGHT_NPC_ID == 3781;

		int tickSum = 0;
		for (int tick : PestControlData.SHIELD_DROP_TICKS) {
			tickSum += tick;
		}
		final boolean constants = PestControlData.INTERFACE_ID == 408
			&& PestControlData.LANDER_INTERFACE_ID == 407
			&& PestControlData.TIMER_CHILD == 0
			&& PestControlData.SQUIRE_HEALTH_CHILD == 1
			&& PestControlData.ZEAL_CHILD == 11
			&& PestControlData.PORTAL_HEALTH_FIRST_CHILD == 13
			&& PestControlData.PORTAL_COUNT == 4
			&& PestControlData.PORTALS_DEAD_VARP == 719
			&& PestControlData.PORTALS_DEAD_SHIFT == 28
			&& PestControlData.PORTALS_DEAD_MASK == 0xF
			&& PestControlData.SHIELD_DROP_TICKS.length == 4 && tickSum == 500
			&& PestControlData.SHIELD_DROP_TICKS[0] == 50
			&& PestControlData.SHIELD_DROP_TICKS[3] == 200
			&& PestControlData.GAME_TICKS == 2000
			&& PestControlData.TICK_MS == 600L
			&& PestControlData.GAME_MS == 1_200_000L
			&& PestControlData.LANDER_WAIT_TICKS == 500
			&& PestControlData.MIN_TEAM_SIZE == 5
			&& PestControlData.MAX_TEAM_SIZE == 25
			&& PestControlData.NOVICE_PORTAL_HEALTH == 200
			&& PestControlData.OTHER_PORTAL_HEALTH == 250
			&& PestControlData.SPINNER_NPC_IDS.length == 5
			&& PestControlData.INVENTORY_CONTAINER == 93
			&& PestControlData.BANK_CONTAINER == 95
			&& PestControlData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final boolean messages = PestControlData.parseShieldMessage(portals[0].shieldMessage) == portals[0]
			&& PestControlData.parseShieldMessage(portals[1].shieldMessage) == portals[1]
			&& PestControlData.parseShieldMessage(portals[2].shieldMessage) == portals[2]
			&& PestControlData.parseShieldMessage(portals[3].shieldMessage) == portals[3]
			&& PestControlData.parseShieldMessage("  <col=ff0000>" + portals[3].shieldMessage + "</col> ") == portals[3]
			&& PestControlData.parseShieldMessage(null) == null
			&& PestControlData.parseShieldMessage("") == null
			&& PestControlData.parseShieldMessage("The purple portal shield has dropped!") == null
			&& PestControlData.parseShieldMessage("The orange, northern portal shield has dropped!") == null
			&& "The purple, western portal shield has dropped!".equals(portals[0].shieldMessage)
			&& "The blue, eastern portal shield has dropped!".equals(portals[1].shieldMessage)
			&& "The yellow, south-eastern portal shield has dropped!".equals(portals[2].shieldMessage)
			&& "The red, south-western portal shield has dropped!".equals(portals[3].shieldMessage);

		final Integer healthTagged = PestControlData.parseHealth("<col=00FF00>250");
		final Integer healthRedZero = PestControlData.parseHealth("<col=FF0000>0");
		final Integer healthPlain = PestControlData.parseHealth(" 200 ");
		final boolean healthParser = healthTagged != null && healthTagged == 250
			&& healthRedZero != null && healthRedZero == 0
			&& healthPlain != null && healthPlain == 200
			&& PestControlData.parseHealth(null) == null
			&& PestControlData.parseHealth("") == null
			&& PestControlData.parseHealth("LOTS!") == null
			&& PestControlData.parseHealth("-1") == null
			&& PestControlData.parseHealth("12x") == null
			&& PestControlData.parseHealth("<col=00FF00>") == null;

		final Integer timer20 = PestControlData.parseTimer("20 min");
		final Integer timer1 = PestControlData.parseTimer(" 1 min ");
		final Integer timer0 = PestControlData.parseTimer("<col=ff0000>0   min</col>");
		final boolean timerParser = timer20 != null && timer20 == 20
			&& timer1 != null && timer1 == 1
			&& timer0 != null && timer0 == 0
			&& PestControlData.parseTimer(null) == null
			&& PestControlData.parseTimer("") == null
			&& PestControlData.parseTimer("LOTS!") == null
			&& PestControlData.parseTimer("-1 min") == null
			&& PestControlData.parseTimer("20") == null
			&& PestControlData.parseTimer("100 min") == null
			&& PestControlData.parseTimer("Next Departure: 2 min") == null
			&& "20 min".equals(PestControlData.formatTimer(20))
			&& "-".equals(PestControlData.formatTimer(-1));

		final boolean mask = PestControlData.parseDeadMask(0) == 0
			&& PestControlData.parseDeadMask(1 << 28) == 1
			&& PestControlData.parseDeadMask((3 << 28) | 0x0FFFFFFF) == 3
			&& PestControlData.parseDeadMask(0xF0000000) == 0xF;

		final int[] parsedHealths = PestControlData.parsePortalHealth(
			new String[]{"<col=00FF00>250", null, "<col=FF0000>0", "oops"});
		final boolean partialHealth = parsedHealths.length == 4
			&& parsedHealths[0] == 250 && parsedHealths[1] == -1
			&& parsedHealths[2] == 0 && parsedHealths[3] == -1;

		final Map<Integer, Integer> fullSet = new LinkedHashMap<>();
		fullSet.put(8839, 1);
		fullSet.put(8840, 1);
		fullSet.put(8842, 1);
		fullSet.put(11664, 1);
		fullSet.put(8841, 1);
		final Map<Integer, Integer> altSet = new LinkedHashMap<>();
		altSet.put(10611, 1);
		altSet.put(11676, 1);
		final Map<Integer, Integer> empty = new LinkedHashMap<>();
		empty.put(8839, 0);
		final PestControlData.VoidGear fullGear = PestControlData.gearFor(fullSet);
		final PestControlData.VoidGear altGear = PestControlData.gearFor(altSet);
		final PestControlData.VoidGear emptyGear = PestControlData.gearFor(empty);
		final boolean gear = fullGear.top && fullGear.robe && fullGear.gloves && fullGear.helm
			&& fullGear.mace && fullGear.armourCount() == 4 && fullGear.hasArmourSet()
			&& altGear.top && !altGear.robe && !altGear.gloves && altGear.helm
			&& !altGear.mace && altGear.armourCount() == 2 && !altGear.hasArmourSet()
			&& !emptyGear.top && !emptyGear.mace && emptyGear.armourCount() == 0
			&& PestControlData.gearFor(null).armourCount() == 0;

		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		PestControlData.addContainer(merged, new int[]{8839, -1, 8839, 8842}, new int[]{1, 0, 2, 1});
		final boolean merge = merged.get(8839) == 3 && merged.get(8842) == 1
			&& !merged.containsKey(-1) && PestControlData.gearFor(merged).top
			&& PestControlData.gearFor(merged).gloves;

		final PestControlPlugin plugin = new PestControlPlugin(null, null, false);
		plugin.sample(true, new int[]{200, 200, 200, 200}, 0, 5, 20);
		final String enter = state(plugin);
		final boolean shieldChanged = plugin.applyShieldMessage(portals[0].shieldMessage)
			&& !plugin.applyShieldMessage(portals[0].shieldMessage)
			&& !plugin.applyShieldMessage("The orange, northern portal shield has dropped!")
			&& !new PestControlPlugin(null, null, false).applyShieldMessage(portals[0].shieldMessage);
		final String shield = state(plugin);
		plugin.sample(true, new int[]{120, 0, 200, -1}, 1 << 1, 2, 19);
		final String damage = state(plugin);
		plugin.sample(true, new int[]{0, 0, 0, 0}, 0xF, 0, 1);
		final String allDead = state(plugin);
		plugin.sample(false, null, 0, 0, -1);
		final String leave = state(plugin);
		plugin.sample(true, new int[]{250, 250, 250, 250}, 0, 4, 20);
		final String reenter = state(plugin);
		final String resetState = "false:0:0:-:-1,-1,-1,-1:up,up,up,up";

		final PestControlPlugin partial = new PestControlPlugin(null, null, false);
		partial.sample(true, new int[]{200, -1, -1, -1}, 0, 0, 20);
		final String partialState = state(partial);

		final PestControlPlugin stale = new PestControlPlugin(null, null, false);
		stale.sample(true, new int[]{200, 200, 200, 200}, 0xF, 2, 18);
		final String staleState = state(stale);

		final PestControlPlugin resetPlugin = new PestControlPlugin(null, null, false);
		boolean resets = true;
		for (GameState state : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			resetPlugin.sample(true, new int[]{200, 200, 200, 200}, 0, 3, 20);
			resetPlugin.applyShieldMessage(portals[0].shieldMessage);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(state);
			resetPlugin.onGameStateChanged(event);
			resets &= resetState.equals(state(resetPlugin));
		}
		resetPlugin.sample(true, new int[]{200, 200, 200, 200}, 0, 3, 20);
		resetPlugin.shutDown();
		final boolean shutdown = resetState.equals(state(resetPlugin));

		return "ids=" + ids
			+ " constants=" + constants
			+ " messages=" + messages + ":" + portals[0].index + "," + portals[1].index + ","
			+ portals[2].index + "," + portals[3].index
			+ " health=" + healthParser + ":" + healthTagged + "," + healthRedZero + "," + healthPlain
			+ " partialHealth=" + partialHealth
			+ " timer=" + timerParser + ":" + timer20 + "," + timer1 + "," + timer0
			+ " mask=" + mask
			+ " gear=" + gear + ":" + fullGear.armourCount() + "," + altGear.armourCount()
			+ "," + emptyGear.armourCount()
			+ " merge=" + merge
			+ " enter=" + enter
			+ " shield=" + shieldChanged + ":" + shield
			+ " damage=" + damage
			+ " allDead=" + allDead
			+ " partial=" + partialState
			+ " stale=" + staleState
			+ " leave=" + leave
			+ " reenter=" + reenter
			+ " resets=" + resets
			+ " shutdown=" + shutdown;
	}
}
