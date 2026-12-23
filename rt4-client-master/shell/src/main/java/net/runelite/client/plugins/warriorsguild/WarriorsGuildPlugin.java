/*
 * 9Lite Warriors' Guild plugin (not RuneLite code).
 *
 * Counts Warrior Guild tokens in the backpack, bank and unclaimed ledger
 * (the claim dialogue is parsed from interfaces 241-248). Finds the nearest
 * animated armour NPC (4278-4284) and the next complete armour set in the
 * backpack. Tracks owned Bronze to Rune defenders (8844-8850) and the next
 * defender drop using the server's carried-defender rule.
 */
package net.runelite.client.plugins.warriorsguild;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.GameState;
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
import rt4.Camera;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.Node;
import rt4.Npc;
import rt4.NpcList;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Warriors' Guild",
	description = "Show Warrior Guild tokens, the current and next animated armour wave and owned Bronze to Rune defenders",
	tags = {"warriors", "guild", "burthorpe", "tokens", "animated", "armour", "defender", "cyclopes"},
	configName = WarriorsGuildConfig.GROUP,
	enabledByDefault = true
)
public final class WarriorsGuildPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugWarriorsGuild");
	private static final int SET_COUNT = WarriorsGuildData.ArmourSet.values().length;
	private static final int DEFENDER_COUNT = WarriorsGuildData.Defender.values().length;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final WarriorsGuildPanel panel;

	private WarriorsGuildData.Area area = WarriorsGuildData.Area.AWAY;
	private int currentWaveIndex = -1;
	private int nextWaveIndex = -1;
	private int carriedTokens;
	private int bankTokens;
	private int unclaimedTokens = -1;
	private int lastCarriedTokens;
	private int defenderMask;
	private int nextDefenderIndexValue;
	private final int[] pieceCounts = new int[SET_COUNT];

	public WarriorsGuildPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	WarriorsGuildPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new WarriorsGuildPanel(this) : null;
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

	public WarriorsGuildPanel getPanel() {
		return panel;
	}

	/** Clears all state on logout, hop, connection loss or shutdown. */
	void resetSession() {
		area = WarriorsGuildData.Area.AWAY;
		currentWaveIndex = -1;
		nextWaveIndex = -1;
		carriedTokens = 0;
		bankTokens = 0;
		unclaimedTokens = -1;
		lastCarriedTokens = 0;
		defenderMask = 0;
		nextDefenderIndexValue = 0;
		Arrays.fill(pieceCounts, 0);
	}

	public WarriorsGuildData.Area getArea() {
		return area;
	}

	public String getAreaName() {
		return area.displayName;
	}

	public int getCarriedTokens() {
		return carriedTokens;
	}

	public int getBankTokens() {
		return bankTokens;
	}

	public int getUnclaimedTokens() {
		return unclaimedTokens;
	}

	public String getUnclaimedText() {
		return unclaimedTokens < 0 ? "Unknown" : WarriorsGuildData.formatNumber(unclaimedTokens);
	}

	public String getTotalTokensText() {
		if (unclaimedTokens < 0) {
			return WarriorsGuildData.formatNumber(carriedTokens + bankTokens) + " (+ unclaimed)";
		}
		return WarriorsGuildData.formatNumber(carriedTokens + bankTokens + unclaimedTokens);
	}

	public WarriorsGuildData.ArmourSet getCurrentWave() {
		return WarriorsGuildData.ArmourSet.fromIndex(currentWaveIndex);
	}

	public WarriorsGuildData.ArmourSet getNextWave() {
		return WarriorsGuildData.ArmourSet.fromIndex(nextWaveIndex);
	}

	public boolean isWaveReady(int index) {
		return index >= 0 && index < SET_COUNT && (nextWaveIndex == index
			|| (getReadyMask() & (1 << index)) != 0);
	}

	public int getWavePieceCount(int index) {
		return index >= 0 && index < SET_COUNT ? pieceCounts[index] : 0;
	}

	public String getWaveStatus(WarriorsGuildData.ArmourSet set) {
		if (set == null) {
			return "-";
		}
		final boolean ready = (getReadyMask() & (1 << set.ordinal())) != 0;
		if (ready) {
			return "Ready (" + set.tokenReward + " tokens)";
		}
		final int pieces = getWavePieceCount(set.ordinal());
		return pieces + " of 3 pieces (" + set.tokenReward + " tokens)";
	}

	public int getDefenderCount() {
		int count = 0;
		for (int i = 0; i < DEFENDER_COUNT; i++) {
			if ((defenderMask & (1 << i)) != 0) {
				count++;
			}
		}
		return count;
	}

	public boolean ownsDefender(int index) {
		return index >= 0 && index < DEFENDER_COUNT && (defenderMask & (1 << index)) != 0;
	}

	public WarriorsGuildData.Defender getNextDefender() {
		return WarriorsGuildData.Defender.fromIndex(nextDefenderIndexValue);
	}

	public String getNextDefenderText() {
		final WarriorsGuildData.Defender next = getNextDefender();
		if (next == null) {
			return "-";
		}
		if (nextDefenderIndexValue == DEFENDER_COUNT - 1 && next == WarriorsGuildData.Defender.RUNE) {
			return next.displayName + " (highest)";
		}
		return next.displayName;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final int plane = Player.plane;
		final int animatedNpcId = scanAnimatedArmourNpc();
		final Map<Integer, Integer> backpack = readContainer(WarriorsGuildData.INVENTORY_CONTAINER);
		final Map<Integer, Integer> bank = readContainer(WarriorsGuildData.BANK_CONTAINER);
		final Map<Integer, Integer> equipment = readEquipment();
		final Integer claimTokens = readClaimTokens();
		if (sample(x, y, plane, animatedNpcId, backpack, bank, equipment, claimTokens)) {
			if (DEBUG) {
				System.out.println("WarriorsGuild: " + snapshot());
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(int x, int y, int plane, int animatedNpcId, Map<Integer, Integer> backpack,
		Map<Integer, Integer> bank, Map<Integer, Integer> equipment, Integer claimDialogueTokens) {
		final String before = snapshot();
		area = WarriorsGuildData.areaAt(x, y, plane);
		final WarriorsGuildData.ArmourSet current = WarriorsGuildData.ArmourSet.fromNpcId(animatedNpcId);
		currentWaveIndex = current == null ? -1 : current.ordinal();
		nextWaveIndex = WarriorsGuildData.nextWaveIndex(backpack);
		WarriorsGuildData.pieceCounts(backpack, pieceCounts);

		carriedTokens = WarriorsGuildData.count(backpack, WarriorsGuildData.TOKEN_ITEM_ID);
		bankTokens = WarriorsGuildData.count(bank, WarriorsGuildData.TOKEN_ITEM_ID);
		if (unclaimedTokens > 0 && carriedTokens > lastCarriedTokens) {
			unclaimedTokens = Math.max(0, unclaimedTokens - (carriedTokens - lastCarriedTokens));
		}
		if (claimDialogueTokens != null && claimDialogueTokens >= 0) {
			unclaimedTokens = claimDialogueTokens;
		}
		lastCarriedTokens = carriedTokens;

		defenderMask = WarriorsGuildData.ownedDefenderMask(backpack, bank, equipment);
		final int highestCarried = WarriorsGuildData.carriedDefenderIndex(backpack, equipment);
		nextDefenderIndexValue = WarriorsGuildData.nextDefenderIndex(highestCarried);
		return !before.equals(snapshot());
	}

	private int getReadyMask() {
		int mask = 0;
		for (int i = 0; i < SET_COUNT; i++) {
			if (pieceCounts[i] == WarriorsGuildData.ArmourSet.values()[i].pieces.length) {
				mask |= 1 << i;
			}
		}
		return mask;
	}

	private String snapshot() {
		final StringBuilder pieces = new StringBuilder();
		for (int i = 0; i < SET_COUNT; i++) {
			if (i > 0) {
				pieces.append(',');
			}
			pieces.append(pieceCounts[i]);
		}
		return "area=" + area.name()
			+ " wave=" + currentWaveIndex
			+ " next=" + nextWaveIndex
			+ " tokens=" + carriedTokens + "," + bankTokens + "," + unclaimedTokens
			+ " defs=" + defenderMask
			+ " nextDef=" + nextDefenderIndexValue
			+ " ready=" + getReadyMask()
			+ " pieces=" + pieces;
	}

	/** Returns the claim token count for the tick, or null when no claim line is open. */
	private static Integer readClaimTokens() {
		final Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		for (int interfaceId = WarriorsGuildData.FIRST_DIALOGUE_INTERFACE;
			interfaceId <= WarriorsGuildData.LAST_DIALOGUE_INTERFACE; interfaceId++) {
			if (!isInterfaceOpen(interfaceId) || interfaceId >= all.length || all[interfaceId] == null) {
				continue;
			}
			final Component[] children = all[interfaceId];
			final StringBuilder text = new StringBuilder();
			for (int child = WarriorsGuildData.DIALOGUE_FIRST_TEXT_CHILD;
				child <= WarriorsGuildData.DIALOGUE_LAST_TEXT_CHILD; child++) {
				final String value = childText(children, child);
				if (value == null || value.isEmpty()) {
					continue;
				}
				if (text.length() > 0) {
					text.append(' ');
				}
				text.append(value);
			}
			final Integer parsed = WarriorsGuildData.parseClaimTokens(text.toString());
			if (parsed != null) {
				return parsed;
			}
		}
		return null;
	}

	private static String childText(Component[] children, int childId) {
		if (children == null || childId < 0 || childId >= children.length) {
			return null;
		}
		final Component child = children[childId];
		return child == null || child.text == null ? null : child.text.toString();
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

	/** Finds the nearest animated armour NPC in the loaded scene. */
	private static int scanAnimatedArmourNpc() {
		int nearestId = -1;
		int nearestDistance = Integer.MAX_VALUE;
		final int playerX = PlayerList.self == null ? 0 : PlayerList.self.xFine >> 7;
		final int playerY = PlayerList.self == null ? 0 : PlayerList.self.yFine >> 7;
		for (int i = 0; i < NpcList.npcs.length; i++) {
			final Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null
				|| WarriorsGuildData.ArmourSet.fromNpcId(npc.type.id) == null) {
				continue;
			}
			final int distance = Math.abs((npc.xFine >> 7) - playerX)
				+ Math.abs((npc.yFine >> 7) - playerY);
			if (distance < nearestDistance) {
				nearestDistance = distance;
				nearestId = npc.type.id;
			}
		}
		return nearestId;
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
		final Map<Integer, Integer> counts = readContainer(WarriorsGuildData.INVENTORY_CONTAINER);
		merge(counts, readContainer(WarriorsGuildData.BANK_CONTAINER));
		merge(counts, readEquipment());
		return counts;
	}

	private static Map<Integer, Integer> readContainer(int containerId) {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Inv inventory = (Inv) Inv.objectContainerCache.get(containerId);
		if (inventory != null) {
			WarriorsGuildData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		return counts;
	}

	private static Map<Integer, Integer> readEquipment() {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(WarriorsGuildData.EQUIPMENT_COMPONENT);
		if (equipment != null && equipment.objTypes != null) {
			WarriorsGuildData.addEquipment(counts, equipment.objTypes);
		}
		return counts;
	}

	private static void merge(Map<Integer, Integer> target, Map<Integer, Integer> source) {
		for (Map.Entry<Integer, Integer> entry : source.entrySet()) {
			if (entry.getValue() != null && entry.getValue() > 0) {
				target.merge(entry.getKey(), entry.getValue(), Integer::sum);
			}
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null || configManager == null || area == WarriorsGuildData.Area.AWAY) {
			return;
		}
		final WarriorsGuildConfig config = configManager.getConfig(WarriorsGuildConfig.class);
		if (!config.showOverlay()) {
			return;
		}
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		lines.add("Area: " + area.displayName);
		colors.add(TEXT_COLOR);
		if (config.showTokens()) {
			lines.add("Tokens: " + WarriorsGuildData.formatNumber(carriedTokens) + " carried");
			colors.add(VALUE_COLOR);
			lines.add("Bank: " + WarriorsGuildData.formatNumber(bankTokens)
				+ " | Unclaimed: " + getUnclaimedText());
			colors.add(TEXT_COLOR);
		}
		if (config.showWave()) {
			final WarriorsGuildData.ArmourSet current = getCurrentWave();
			lines.add("Current animated: " + (current == null ? "None"
				: current.displayName + " (" + current.hitpoints + " HP)"));
			colors.add(current == null ? MUTED_COLOR : VALUE_COLOR);
			final WarriorsGuildData.ArmourSet next = getNextWave();
			lines.add("Next wave: " + (next == null ? "None ready"
				: next.tierName + " (" + next.tokenReward + " tokens)"));
			colors.add(next == null ? TEXT_COLOR : VALUE_COLOR);
		}
		if (config.showDefenders()) {
			lines.add("Defenders: " + getDefenderCount() + "/7");
			colors.add(TEXT_COLOR);
			lines.add("Next defender: " + getNextDefenderText());
			colors.add(VALUE_COLOR);
		}
		final String title = "Warriors' Guild";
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

	private static String state(WarriorsGuildPlugin plugin) {
		return plugin.snapshot();
	}

	private static Map<Integer, Integer> mapOf(int... pairs) {
		final Map<Integer, Integer> map = new LinkedHashMap<>();
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			map.put(pairs[i], pairs[i + 1]);
		}
		return map;
	}

	/** Synthetic check for --warriors-guild-test, covering data, parsing and state. */
	public static String warriorsGuildTestSummary() {
		final WarriorsGuildData.Area[] areas = WarriorsGuildData.Area.values();
		final WarriorsGuildData.ArmourSet[] sets = WarriorsGuildData.ArmourSet.values();
		final WarriorsGuildData.Defender[] defenders = WarriorsGuildData.Defender.values();
		final boolean ids = areas.length == 6
			&& areas[0] == WarriorsGuildData.Area.ANIMATION_ROOM
			&& areas[1] == WarriorsGuildData.Area.CYCLOPES_ROOM
			&& areas[2] == WarriorsGuildData.Area.BARREL_ROOM
			&& areas[3] == WarriorsGuildData.Area.CATAPULT_ROOM
			&& areas[4] == WarriorsGuildData.Area.GUILD
			&& areas[5] == WarriorsGuildData.Area.AWAY
			&& "Animation room".equals(areas[0].displayName)
			&& "Cyclopes room".equals(areas[1].displayName)
			&& "Barrel room".equals(areas[2].displayName)
			&& "Catapult room".equals(areas[3].displayName)
			&& "Warriors' Guild".equals(areas[4].displayName)
			&& areas[0].plane == 0 && areas[1].plane == 2
			&& areas[0].minX == 2849 && areas[0].maxX == 2861
			&& areas[0].minY == 3534 && areas[0].maxY == 3545
			&& areas[1].minX == 2838 && areas[1].maxX == 2876
			&& areas[1].minY == 3534 && areas[1].maxY == 3556
			&& areas[2].minX == 2861 && areas[2].maxX == 2876
			&& areas[2].minY == 3536 && areas[2].maxY == 3543
			&& areas[3].plane == 1 && areas[3].minX == 2837 && areas[3].maxX == 2847
			&& areas[4].minX == 2837 && areas[4].maxX == 2876
			&& areas[4].minY == 3534 && areas[4].maxY == 3556
			&& WarriorsGuildData.TOKEN_ITEM_ID == 8851
			&& WarriorsGuildData.INVENTORY_CONTAINER == 93
			&& WarriorsGuildData.BANK_CONTAINER == 95
			&& WarriorsGuildData.EQUIPMENT_COMPONENT == ((387 << 16) | 28)
			&& WarriorsGuildData.FIRST_DIALOGUE_INTERFACE == 241
			&& WarriorsGuildData.LAST_DIALOGUE_INTERFACE == 248
			&& WarriorsGuildData.DIALOGUE_FIRST_TEXT_CHILD == 4
			&& WarriorsGuildData.DIALOGUE_LAST_TEXT_CHILD == 7
			&& WarriorsGuildData.CYCLOPES_ENTRY_TOKENS == 100
			&& WarriorsGuildData.CYCLOPES_ENTRY_COST == 10
			&& WarriorsGuildData.CYCLOPES_CRUMBLE_TOKENS == 10
			&& WarriorsGuildData.CYCLOPES_CRUMBLE_TICKS == 100;

		final boolean areaMap = WarriorsGuildData.areaAt(2850, 3535, 0) == WarriorsGuildData.Area.ANIMATION_ROOM
			&& WarriorsGuildData.areaAt(2861, 3540, 0) == WarriorsGuildData.Area.ANIMATION_ROOM
			&& WarriorsGuildData.areaAt(2870, 3540, 0) == WarriorsGuildData.Area.BARREL_ROOM
			&& WarriorsGuildData.areaAt(2842, 3545, 1) == WarriorsGuildData.Area.CATAPULT_ROOM
			&& WarriorsGuildData.areaAt(2860, 3548, 2) == WarriorsGuildData.Area.CYCLOPES_ROOM
			&& WarriorsGuildData.areaAt(2870, 3548, 0) == WarriorsGuildData.Area.GUILD
			&& WarriorsGuildData.areaAt(2850, 3535, 1) == WarriorsGuildData.Area.GUILD
			&& WarriorsGuildData.areaAt(3000, 3000, 0) == WarriorsGuildData.Area.AWAY
			&& WarriorsGuildData.areaAt(2850, 3535, -1) == WarriorsGuildData.Area.AWAY;

		final boolean waves = sets.length == 7
			&& sets[0] == WarriorsGuildData.ArmourSet.BRONZE
			&& sets[1] == WarriorsGuildData.ArmourSet.IRON
			&& sets[2] == WarriorsGuildData.ArmourSet.STEEL
			&& sets[3] == WarriorsGuildData.ArmourSet.BLACK
			&& sets[4] == WarriorsGuildData.ArmourSet.MITHRIL
			&& sets[5] == WarriorsGuildData.ArmourSet.ADAMANT
			&& sets[6] == WarriorsGuildData.ArmourSet.RUNE
			&& "Bronze".equals(sets[0].tierName) && "Rune".equals(sets[6].tierName)
			&& "Animated Bronze Armour".equals(sets[0].displayName)
			&& "Animated Rune Armour".equals(sets[6].displayName)
			&& sets[0].npcId == 4278 && sets[1].npcId == 4279 && sets[2].npcId == 4280
			&& sets[3].npcId == 4281 && sets[4].npcId == 4282
			&& sets[5].npcId == 4283 && sets[6].npcId == 4284
			&& sets[0].tokenReward == 5 && sets[1].tokenReward == 10 && sets[2].tokenReward == 15
			&& sets[3].tokenReward == 20 && sets[4].tokenReward == 25
			&& sets[5].tokenReward == 30 && sets[6].tokenReward == 40
			&& sets[0].hitpoints == 10 && sets[1].hitpoints == 20 && sets[2].hitpoints == 40
			&& sets[3].hitpoints == 60 && sets[4].hitpoints == 80
			&& sets[5].hitpoints == 99 && sets[6].hitpoints == 120
			&& sets[0].pieces[0] == 1155 && sets[0].pieces[1] == 1117 && sets[0].pieces[2] == 1075
			&& sets[1].pieces[0] == 1153 && sets[1].pieces[1] == 1115 && sets[1].pieces[2] == 1067
			&& sets[2].pieces[0] == 1157 && sets[2].pieces[1] == 1119 && sets[2].pieces[2] == 1069
			&& sets[3].pieces[0] == 1165 && sets[3].pieces[1] == 1125 && sets[3].pieces[2] == 1077
			&& sets[4].pieces[0] == 1159 && sets[4].pieces[1] == 1121 && sets[4].pieces[2] == 1071
			&& sets[5].pieces[0] == 1161 && sets[5].pieces[1] == 1123 && sets[5].pieces[2] == 1073
			&& sets[6].pieces[0] == 1163 && sets[6].pieces[1] == 1127 && sets[6].pieces[2] == 1079
			&& WarriorsGuildData.ArmourSet.fromNpcId(4278) == sets[0]
			&& WarriorsGuildData.ArmourSet.fromNpcId(4284) == sets[6]
			&& WarriorsGuildData.ArmourSet.fromNpcId(4285) == null
			&& WarriorsGuildData.ArmourSet.fromIndex(6) == sets[6]
			&& WarriorsGuildData.ArmourSet.fromIndex(7) == null
			&& sets[0].indexOfNpcId(4278) == 0 && sets[0].indexOfNpcId(4285) == -1;

		final boolean defenderIds = defenders.length == 7
			&& defenders[0] == WarriorsGuildData.Defender.BRONZE
			&& defenders[1] == WarriorsGuildData.Defender.IRON
			&& defenders[2] == WarriorsGuildData.Defender.STEEL
			&& defenders[3] == WarriorsGuildData.Defender.BLACK
			&& defenders[4] == WarriorsGuildData.Defender.MITHRIL
			&& defenders[5] == WarriorsGuildData.Defender.ADAMANT
			&& defenders[6] == WarriorsGuildData.Defender.RUNE
			&& defenders[0].itemId == 8844 && defenders[1].itemId == 8845
			&& defenders[2].itemId == 8846 && defenders[3].itemId == 8847
			&& defenders[4].itemId == 8848 && defenders[5].itemId == 8849
			&& defenders[6].itemId == 8850
			&& "Bronze defender".equals(defenders[0].displayName)
			&& "Rune defender".equals(defenders[6].displayName)
			&& WarriorsGuildData.Defender.fromItemId(8844) == defenders[0]
			&& WarriorsGuildData.Defender.fromItemId(8850) == defenders[6]
			&& WarriorsGuildData.Defender.fromItemId(12954) == null
			&& WarriorsGuildData.Defender.fromIndex(6) == defenders[6]
			&& WarriorsGuildData.Defender.fromIndex(7) == null
			&& WarriorsGuildData.nextDefenderIndex(-1) == 0
			&& WarriorsGuildData.nextDefenderIndex(0) == 1
			&& WarriorsGuildData.nextDefenderIndex(5) == 6
			&& WarriorsGuildData.nextDefenderIndex(6) == 6;

		final Integer claimZero = WarriorsGuildData.parseClaimTokens(
			"I'm afraid you have not earned any tokens yet. Try some of the activities around the guild to earn some.");
		final Integer claimEarned = WarriorsGuildData.parseClaimTokens(
			"Of course! Here you go, you've earned 250 tokens!");
		final Integer claimTaggedComma = WarriorsGuildData.parseClaimTokens(
			"<col=ff0000>Ghommal</col> Of course! Here you go, you've earned"
				+ " <col=00ff00>1,250</col> tokens!");
		final Integer claimCurly = WarriorsGuildData.parseClaimTokens(
			"Of course! Here you go, you\u2019ve earned 25 tokens!");
		final Integer claimMax = WarriorsGuildData.parseClaimTokens(
			"Of course! Here you go, you've earned 2147483647 tokens!");
		final boolean claimParser = claimZero != null && claimZero == 0
			&& claimEarned != null && claimEarned == 250
			&& claimTaggedComma == null
			&& claimCurly != null && claimCurly == 25
			&& claimMax != null && claimMax == 2147483647
			&& WarriorsGuildData.parseClaimTokens(null) == null
			&& WarriorsGuildData.parseClaimTokens("") == null
			&& WarriorsGuildData.parseClaimTokens("   ") == null
			&& WarriorsGuildData.parseClaimTokens("Of course! Here you go, you've earned -5 tokens!") == null
			&& WarriorsGuildData.parseClaimTokens("Of course! Here you go, you've earned 99999999999 tokens!") == null
			&& WarriorsGuildData.parseClaimTokens("Of course! Here you go, you've earned 5 tokens") == null
			&& WarriorsGuildData.parseClaimTokens("I'm afraid you have not earned any tokens yet.") == null
			&& WarriorsGuildData.parseClaimTokens("Good day.") == null;

		// Colour tags are removed, so a tagged number without commas parses as one number.
		final Integer claimTaggedNumber = WarriorsGuildData.parseClaimTokens(
			"<col=ff0000>Ghommal</col> Of course! Here you go, you've earned <col=00ff00>1250</col> tokens!");
		final boolean claimTagOk = claimTaggedNumber != null && claimTaggedNumber == 1250;

		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		WarriorsGuildData.addContainer(counts, new int[]{8851, -1, 1155, 8851}, new int[]{100, 0, 1, 50});
		WarriorsGuildData.addContainer(counts, new int[]{8851}, new int[]{25});
		WarriorsGuildData.addContainer(counts, null, null);
		final Map<Integer, Integer> equip = new LinkedHashMap<>();
		WarriorsGuildData.addEquipment(equip, new int[]{0, 1163 + 1, -1, 8850 + 1});
		WarriorsGuildData.addEquipment(equip, null);
		final boolean containers = WarriorsGuildData.count(counts, 8851) == 175
			&& WarriorsGuildData.count(counts, 1155) == 1
			&& WarriorsGuildData.count(counts, 9999) == 0
			&& WarriorsGuildData.count(null, 8851) == 0
			&& WarriorsGuildData.count(equip, 1163) == 1
			&& WarriorsGuildData.count(equip, 8850) == 1
			&& WarriorsGuildData.count(equip, 0) == 0;

		final Map<Integer, Integer> fullRune = mapOf(1163, 1, 1127, 1, 1079, 1);
		final Map<Integer, Integer> fullBronze = mapOf(1155, 1, 1117, 1, 1075, 1);
		final Map<Integer, Integer> twoSets = mapOf(1163, 1, 1127, 1, 1079, 1,
			1155, 1, 1117, 1, 1075, 1);
		final Map<Integer, Integer> partial = mapOf(1155, 1, 1117, 1, 1199, 4);
		final Map<Integer, Integer> none = mapOf(8851, 20);
		final int[] piecesOut = new int[7];
		final boolean setRules = sets[6].ready(fullRune) && sets[6].pieceCount(fullRune) == 3
			&& sets[0].ready(fullBronze) && !sets[1].ready(fullBronze)
			&& !sets[0].ready(partial) && sets[0].pieceCount(partial) == 2
			&& !sets[6].ready(none)
			&& WarriorsGuildData.nextWaveIndex(fullRune) == 6
			&& WarriorsGuildData.nextWaveIndex(twoSets) == 0
			&& WarriorsGuildData.nextWaveIndex(partial) == -1
			&& WarriorsGuildData.nextWaveIndex(null) == -1
			&& WarriorsGuildData.readyMask(twoSets) == ((1 << 0) | (1 << 6))
			&& WarriorsGuildData.pieceCounts(partial, piecesOut) == 7
			&& piecesOut[0] == 2 && piecesOut[6] == 0;

		final Map<Integer, Integer> defenderBackpack = mapOf(8844, 1, 8851, 120);
		final Map<Integer, Integer> defenderBank = mapOf(8850, 1);
		final Map<Integer, Integer> defenderEquip = mapOf(8844, 1);
		final boolean defenderRules =
			WarriorsGuildData.ownedDefenderMask(defenderBackpack, defenderBank, null) == ((1 << 0) | (1 << 6))
			&& WarriorsGuildData.ownedDefenderMask(defenderBackpack, null, null) == 1
			&& WarriorsGuildData.ownedDefenderMask(null, null, defenderEquip) == 1
			&& WarriorsGuildData.ownedDefenderMask(null, null, null) == 0
			&& WarriorsGuildData.carriedDefenderIndex(defenderBackpack, null) == 0
			&& WarriorsGuildData.carriedDefenderIndex(defenderBackpack, defenderEquip) == 0
			&& WarriorsGuildData.carriedDefenderIndex(null, defenderBank) == 6
			&& WarriorsGuildData.carriedDefenderIndex(new LinkedHashMap<>(), null) == -1
			&& WarriorsGuildData.carriedDefenderIndex(null, defenderEquip) == 0;

		final String resetState = "area=AWAY wave=-1 next=-1 tokens=0,0,-1 defs=0 nextDef=0"
			+ " ready=0 pieces=0,0,0,0,0,0,0";
		final WarriorsGuildPlugin plugin = new WarriorsGuildPlugin(null, null, false);
		final boolean initial = resetState.equals(state(plugin))
			&& !plugin.sample(3000, 3000, 0, -1, null, null, null, null)
			&& plugin.getArea() == WarriorsGuildData.Area.AWAY
			&& !plugin.isWaveReady(0)
			&& plugin.getCurrentWave() == null && plugin.getNextWave() == null
			&& plugin.getDefenderCount() == 0
			&& "Bronze defender".equals(plugin.getNextDefenderText());

		final Map<Integer, Integer> runeTokens = mapOf(1163, 1, 1127, 1, 1079, 1, 8851, 120);
		plugin.sample(2855, 3540, 0, 4284, runeTokens, mapOf(8851, 50), null, null);
		final String animationStart = state(plugin);
		plugin.sample(2855, 3540, 0, 4284, runeTokens, mapOf(8851, 50), null, 25);
		final String claimSeen = state(plugin);
		final Map<Integer, Integer> runeTokensClaimed = mapOf(1163, 1, 1127, 1, 1079, 1, 8851, 145);
		plugin.sample(2855, 3540, 0, 4284, runeTokensClaimed, mapOf(8851, 50), null, null);
		final String claimTaken = state(plugin);

		final Map<Integer, Integer> bothSetsTokens = mapOf(1155, 1, 1117, 1, 1075, 1,
			1163, 1, 1127, 1, 1079, 1, 8851, 145, 8844, 1);
		plugin.sample(2855, 3540, 0, 4284, bothSetsTokens, mapOf(8851, 50, 8850, 1), null, null);
		final String twoSetsState = state(plugin);
		plugin.sample(2855, 3540, 0, 4278, bothSetsTokens, mapOf(8851, 50, 8850, 1), mapOf(8850, 1), null);
		final String defenderState = state(plugin);
		plugin.sample(3000, 3000, 0, -1, mapOf(8851, 145, 8844, 1, 8850, 1),
			mapOf(8851, 50), mapOf(8850, 1), null);
		final String leaveState = state(plugin);

		plugin.sample(2855, 3540, 0, 4284, runeTokens, mapOf(8851, 50), null, 25);
		plugin.sample(2855, 3540, 0, 4284, runeTokensClaimed, mapOf(8851, 50), null, null);
		plugin.sample(3000, 3000, 0, -1, runeTokensClaimed, mapOf(8851, 50), null, null);

		final WarriorsGuildPlugin resetPlugin = new WarriorsGuildPlugin(null, null, false);
		boolean resets = true;
		for (GameState state : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			resetPlugin.sample(2855, 3540, 0, 4284, runeTokensClaimed, mapOf(8851, 50),
				mapOf(8850, 1), 25);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(state);
			resetPlugin.onGameStateChanged(event);
			resets &= resetState.equals(state(resetPlugin));
		}
		resetPlugin.sample(2855, 3540, 0, 4284, runeTokensClaimed, mapOf(8851, 50),
			mapOf(8850, 1), 25);
		resetPlugin.shutDown();
		final boolean shutdown = resetState.equals(state(resetPlugin));

		return "ids=" + ids
			+ " areas=" + areaMap
			+ " waves=" + waves
			+ " defenders=" + defenderIds
			+ " setRules=" + setRules
			+ " defenderRules=" + defenderRules
			+ " claim=" + claimParser + ":" + claimZero + "," + claimEarned + "," + claimMax
			+ " claimTag=" + claimTagOk + ":" + claimTaggedNumber
			+ " containers=" + containers
			+ " initial=" + initial
			+ " states=" + animationStart + ":" + claimSeen + ":" + claimTaken + ":"
			+ twoSetsState + ":" + defenderState + ":" + leaveState
			+ " resets=" + resets
			+ " shutdown=" + shutdown;
	}
}
