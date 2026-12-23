/*
 * 9Lite King Black Dragon / Mithril dragons plugin (not RuneLite code).
 *
 * A small rare-drop tracker. It shows the lair area, owned Draconic visages
 * and Dragon full helms, the server drop chances and the dragons in the loaded
 * scene. Respawn timers stay in Boss Timers and drops stay in Loot Tracker.
 */
package net.runelite.client.plugins.kbdmithril;

import java.awt.Color;
import java.util.ArrayList;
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
import rt4.InterfaceList;
import rt4.Inv;
import rt4.Npc;
import rt4.NpcList;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "KBD / Mithril Dragons",
	description = "Show Draconic visage and Dragon full helm ownership, drop odds and dragons in view at the KBD lair and Ancient Cavern",
	tags = {"kbd", "king black dragon", "mithril dragon", "ancient cavern", "visage", "dragon full helm", "rare"},
	configName = KbdMithrilConfig.GROUP,
	enabledByDefault = true
)
public final class KbdMithrilPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugKbdMithril");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final KbdMithrilPanel panel;

	private KbdMithrilData.Area area = KbdMithrilData.Area.AWAY;
	private boolean kbdInView;
	private int mithrilInView;
	private final Map<Integer, Integer> ownedCounts = new LinkedHashMap<>();

	public KbdMithrilPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	KbdMithrilPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new KbdMithrilPanel(this) : null;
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

	public KbdMithrilPanel getPanel() {
		return panel;
	}

	/** Clears all session state on logout, hop, connection loss or shutdown. */
	void resetSession() {
		area = KbdMithrilData.Area.AWAY;
		kbdInView = false;
		mithrilInView = 0;
		ownedCounts.clear();
	}

	public KbdMithrilData.Area getArea() {
		return area;
	}

	public String getAreaName() {
		return area.displayName;
	}

	public boolean isKbdInView() {
		return kbdInView;
	}

	public int getMithrilInView() {
		return mithrilInView;
	}

	public String getKbdStatus() {
		return kbdInView ? "Alive" : "Not in view";
	}

	public String getMithrilStatus() {
		return mithrilInView + " in view";
	}

	public int getOwnedCount(KbdMithrilData.Gear gear) {
		return gear == null ? 0 : gear.owned(ownedCounts);
	}

	public String getGearStatus(KbdMithrilData.Gear gear) {
		return gear == null ? "None" : gear.statusText(ownedCounts);
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final int plane = Player.plane;
		boolean kbd = false;
		int mithril = 0;
		for (int i = 0; i < NpcList.npcs.length; i++) {
			final Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null) {
				continue;
			}
			if (KbdMithrilData.isKbdNpc(npc.type.id)) {
				kbd = true;
			} else if (KbdMithrilData.isMithrilNpc(npc.type.id)) {
				mithril++;
			}
		}
		final Map<Integer, Integer> backpack = readContainer(KbdMithrilData.INVENTORY_CONTAINER);
		final Map<Integer, Integer> bank = readContainer(KbdMithrilData.BANK_CONTAINER);
		final Map<Integer, Integer> equipment = readEquipment();
		if (sample(x, y, plane, kbd, mithril, backpack, bank, equipment)) {
			if (DEBUG) {
				System.out.println("KbdMithril: " + snapshot());
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(int x, int y, int plane, boolean kbdPresent, int mithrilCount,
		Map<Integer, Integer> backpack, Map<Integer, Integer> bank, Map<Integer, Integer> equipment) {
		final String before = snapshot();
		area = KbdMithrilData.areaAt(x, y, plane);
		kbdInView = kbdPresent;
		mithrilInView = Math.max(0, mithrilCount);
		ownedCounts.clear();
		merge(ownedCounts, backpack);
		merge(ownedCounts, bank);
		merge(ownedCounts, equipment);
		return !before.equals(snapshot());
	}

	private String snapshot() {
		return "area=" + area.name()
			+ " kbd=" + kbdInView
			+ " mithril=" + mithrilInView
			+ " visage=" + getOwnedCount(KbdMithrilData.Gear.DRACONIC_VISAGE)
			+ " helm=" + getOwnedCount(KbdMithrilData.Gear.DRAGON_FULL_HELM);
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

	private static Map<Integer, Integer> readContainer(int containerId) {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Inv inventory = (Inv) Inv.objectContainerCache.get(containerId);
		if (inventory != null) {
			KbdMithrilData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		return counts;
	}

	private static Map<Integer, Integer> readEquipment() {
		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(KbdMithrilData.EQUIPMENT_COMPONENT);
		if (equipment != null && equipment.objTypes != null) {
			KbdMithrilData.addEquipment(counts, equipment.objTypes);
		}
		return counts;
	}

	private static void merge(Map<Integer, Integer> target, Map<Integer, Integer> source) {
		if (source == null) {
			return;
		}
		for (Map.Entry<Integer, Integer> entry : source.entrySet()) {
			if (entry.getValue() != null && entry.getValue() > 0) {
				target.merge(entry.getKey(), entry.getValue(), Integer::sum);
			}
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null || configManager == null || area == KbdMithrilData.Area.AWAY) {
			return;
		}
		final KbdMithrilConfig config = configManager.getConfig(KbdMithrilConfig.class);
		if (!config.showOverlay()) {
			return;
		}
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		lines.add("Area: " + area.displayName);
		colors.add(TEXT_COLOR);
		if (config.showItems()) {
			final String visage = getGearStatus(KbdMithrilData.Gear.DRACONIC_VISAGE);
			final String helm = getGearStatus(KbdMithrilData.Gear.DRAGON_FULL_HELM);
			lines.add("Draconic visage: " + visage);
			colors.add(visage.startsWith("Owned") ? VALUE_COLOR : MUTED_COLOR);
			lines.add("Dragon full helm: " + helm);
			colors.add(helm.startsWith("Owned") ? VALUE_COLOR : MUTED_COLOR);
		}
		if (config.showOdds()) {
			lines.add("KBD visage: " + KbdMithrilData.chanceText(KbdMithrilData.KBD_VISAGE_ONE_IN));
			colors.add(TEXT_COLOR);
			lines.add("Mithril visage: " + KbdMithrilData.chanceText(KbdMithrilData.MITHRIL_VISAGE_ONE_IN)
				+ " | Full helm: " + KbdMithrilData.chanceText(KbdMithrilData.MITHRIL_FULL_HELM_ONE_IN));
			colors.add(TEXT_COLOR);
		}
		if (config.showPresence()) {
			lines.add("KBD: " + getKbdStatus() + " | Mithril in view: " + mithrilInView);
			colors.add(kbdInView || mithrilInView > 0 ? VALUE_COLOR : TEXT_COLOR);
		}
		final String title = "KBD / Mithril Dragons";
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

	private static String state(KbdMithrilPlugin plugin) {
		return plugin.snapshot();
	}

	private static Map<Integer, Integer> mapOf(int... pairs) {
		final Map<Integer, Integer> map = new LinkedHashMap<>();
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			map.put(pairs[i], pairs[i + 1]);
		}
		return map;
	}

	/** Synthetic check for --kbd-mithril-test, covering data, odds and state. */
	public static String kbdMithrilTestSummary() {
		final KbdMithrilData.Area[] areas = KbdMithrilData.Area.values();
		final KbdMithrilData.Gear[] gears = KbdMithrilData.Gear.values();
		final boolean ids = areas.length == 3
			&& areas[0] == KbdMithrilData.Area.KBD_LAIR
			&& areas[1] == KbdMithrilData.Area.ANCIENT_CAVERN
			&& areas[2] == KbdMithrilData.Area.AWAY
			&& "King Black Dragon lair".equals(areas[0].displayName)
			&& "Ancient Cavern".equals(areas[1].displayName)
			&& areas[0].plane == 0 && areas[1].plane == 1
			&& areas[0].minX == 2256 && areas[0].maxX == 2287
			&& areas[0].minY == 4680 && areas[0].maxY == 4711
			&& areas[1].minX == 1723 && areas[1].maxX == 1831
			&& areas[1].minY == 5278 && areas[1].maxY == 5394
			&& KbdMithrilData.KBD_NPC_ID == 50 && KbdMithrilData.KBD_ALT_NPC_ID == 2642
			&& KbdMithrilData.MITHRIL_NPC_ID == 5363 && KbdMithrilData.MITHRIL_ALT_NPC_ID == 8424
			&& KbdMithrilData.INVENTORY_CONTAINER == 93
			&& KbdMithrilData.BANK_CONTAINER == 95
			&& KbdMithrilData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final boolean areaMap = KbdMithrilData.areaAt(2273, 4698, 0) == KbdMithrilData.Area.KBD_LAIR
			&& KbdMithrilData.areaAt(2256, 4680, 0) == KbdMithrilData.Area.KBD_LAIR
			&& KbdMithrilData.areaAt(2287, 4711, 0) == KbdMithrilData.Area.KBD_LAIR
			&& KbdMithrilData.areaAt(2273, 4698, 1) == KbdMithrilData.Area.AWAY
			&& KbdMithrilData.areaAt(1781, 5340, 1) == KbdMithrilData.Area.ANCIENT_CAVERN
			&& KbdMithrilData.areaAt(1723, 5278, 1) == KbdMithrilData.Area.ANCIENT_CAVERN
			&& KbdMithrilData.areaAt(1831, 5394, 1) == KbdMithrilData.Area.ANCIENT_CAVERN
			&& KbdMithrilData.areaAt(1781, 5340, 0) == KbdMithrilData.Area.AWAY
			&& KbdMithrilData.areaAt(3200, 3200, 0) == KbdMithrilData.Area.AWAY
			&& KbdMithrilData.areaAt(1781, 5340, -1) == KbdMithrilData.Area.AWAY;

		final boolean dragons = KbdMithrilData.isKbdNpc(50) && KbdMithrilData.isKbdNpc(2642)
			&& !KbdMithrilData.isKbdNpc(5363)
			&& KbdMithrilData.isMithrilNpc(5363) && KbdMithrilData.isMithrilNpc(8424)
			&& !KbdMithrilData.isMithrilNpc(50)
			&& KbdMithrilData.isDragonNpc(50) && KbdMithrilData.isDragonNpc(2642)
			&& KbdMithrilData.isDragonNpc(5363) && KbdMithrilData.isDragonNpc(8424)
			&& !KbdMithrilData.isDragonNpc(4278) && !KbdMithrilData.isDragonNpc(-1);

		final boolean gearIds = gears.length == 2
			&& gears[0] == KbdMithrilData.Gear.DRACONIC_VISAGE
			&& gears[1] == KbdMithrilData.Gear.DRAGON_FULL_HELM
			&& "Draconic visage".equals(gears[0].displayName)
			&& "Dragon full helm".equals(gears[1].displayName)
			&& KbdMithrilData.VISAGE_ITEM_ID == 11286
			&& KbdMithrilData.VISAGE_NOTED_ITEM_ID == 11287
			&& KbdMithrilData.FULL_HELM_ITEM_ID == 11335
			&& KbdMithrilData.FULL_HELM_NOTED_ITEM_ID == 11336
			&& gears[0].itemId == 11286 && gears[0].notedItemId == 11287
			&& gears[1].itemId == 11335 && gears[1].notedItemId == 11336;

		final int kbdChance = KbdMithrilData.oneIn(KbdMithrilData.KBD_VISAGE_WEIGHT,
			KbdMithrilData.KBD_MAIN_TOTAL_WEIGHT);
		final int mithrilVisageChance = KbdMithrilData.oneIn(KbdMithrilData.MITHRIL_VISAGE_WEIGHT,
			KbdMithrilData.MITHRIL_MAIN_TOTAL_WEIGHT);
		final int mithrilHelmChance = KbdMithrilData.oneIn(KbdMithrilData.MITHRIL_FULL_HELM_WEIGHT,
			KbdMithrilData.MITHRIL_MAIN_TOTAL_WEIGHT);
		final boolean chances = kbdChance == KbdMithrilData.KBD_VISAGE_ONE_IN
			&& mithrilVisageChance == KbdMithrilData.MITHRIL_VISAGE_ONE_IN
			&& mithrilHelmChance == KbdMithrilData.MITHRIL_FULL_HELM_ONE_IN
			&& kbdChance == 5000 && mithrilVisageChance == 10000 && mithrilHelmChance == 32000
			&& KbdMithrilData.chanceText(kbdChance).equals("1/5,000")
			&& KbdMithrilData.chanceText(mithrilVisageChance).equals("1/10,000")
			&& KbdMithrilData.chanceText(mithrilHelmChance).equals("1/32,000")
			&& KbdMithrilData.chanceText(-1).equals("-")
			&& KbdMithrilData.oneIn(0.0, 100.0) == -1
			&& KbdMithrilData.oneIn(-1.0, 100.0) == -1
			&& KbdMithrilData.oneIn(1.0, 0.0) == -1
			&& KbdMithrilData.oneIn(2.0, 1.0) == -1
			&& KbdMithrilData.oneIn(Double.NaN, 100.0) == -1;

		final Map<Integer, Integer> counts = new LinkedHashMap<>();
		KbdMithrilData.addContainer(counts, new int[]{11286, -1, 11336, 11286}, new int[]{1, 0, 2, 3});
		KbdMithrilData.addContainer(counts, new int[]{11287}, new int[]{4});
		KbdMithrilData.addContainer(counts, null, null);
		final Map<Integer, Integer> equip = new LinkedHashMap<>();
		KbdMithrilData.addEquipment(equip, new int[]{0, 11335 + 1, -1, 11286 + 1});
		KbdMithrilData.addEquipment(equip, null);
		final boolean containers = KbdMithrilData.count(counts, 11286) == 4
			&& KbdMithrilData.count(counts, 11287) == 4
			&& KbdMithrilData.count(counts, 11336) == 2
			&& KbdMithrilData.count(counts, 9999) == 0
			&& KbdMithrilData.count(null, 11286) == 0
			&& KbdMithrilData.count(equip, 11335) == 1
			&& KbdMithrilData.count(equip, 11286) == 1
			&& KbdMithrilData.Gear.DRACONIC_VISAGE.owned(counts) == 8
			&& KbdMithrilData.Gear.DRAGON_FULL_HELM.owned(counts) == 2
			&& KbdMithrilData.Gear.DRACONIC_VISAGE.owned(equip) == 1
			&& KbdMithrilData.Gear.DRAGON_FULL_HELM.owned(equip) == 1
			&& KbdMithrilData.Gear.DRACONIC_VISAGE.owned(null) == 0
			&& "None".equals(KbdMithrilData.Gear.DRAGON_FULL_HELM.statusText(null))
			&& "Owned: 2".equals(KbdMithrilData.Gear.DRAGON_FULL_HELM.statusText(counts));

		final String resetState = "area=AWAY kbd=false mithril=0 visage=0 helm=0";
		final KbdMithrilPlugin plugin = new KbdMithrilPlugin(null, null, false);
		final boolean initial = resetState.equals(state(plugin))
			&& !plugin.sample(3200, 3200, 0, false, 0, null, null, null)
			&& plugin.getArea() == KbdMithrilData.Area.AWAY
			&& !plugin.isKbdInView() && plugin.getMithrilInView() == 0
			&& plugin.getOwnedCount(KbdMithrilData.Gear.DRACONIC_VISAGE) == 0
			&& "Not in view".equals(plugin.getKbdStatus())
			&& "0 in view".equals(plugin.getMithrilStatus())
			&& "None".equals(plugin.getGearStatus(KbdMithrilData.Gear.DRAGON_FULL_HELM));

		plugin.sample(2273, 4698, 0, true, 0, mapOf(11286, 1), null, null);
		final String kbdState = state(plugin);
		plugin.sample(2273, 4698, 0, true, 0, new LinkedHashMap<>(), mapOf(11335, 1),
			mapOf(11287, 1));
		final String gearState = state(plugin);
		plugin.sample(1781, 5340, 1, false, 2, mapOf(11336, 1), mapOf(11335, 1),
			mapOf(11286, 1));
		final String mithrilState = state(plugin);
		plugin.sample(3200, 3200, 0, false, 0, mapOf(11336, 1), mapOf(11335, 1),
			mapOf(11286, 1));
		final String leaveState = state(plugin);

		plugin.sample(1781, 5340, 1, false, 2, mapOf(11336, 1), mapOf(11335, 1),
			mapOf(11286, 1));
		final KbdMithrilPlugin resetPlugin = new KbdMithrilPlugin(null, null, false);
		boolean resets = true;
		for (GameState state : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			resetPlugin.sample(2273, 4698, 0, true, 0, mapOf(11286, 1), mapOf(11335, 1), null);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(state);
			resetPlugin.onGameStateChanged(event);
			resets &= resetState.equals(state(resetPlugin));
		}
		resetPlugin.sample(2273, 4698, 0, true, 0, mapOf(11286, 1), mapOf(11335, 1), null);
		resetPlugin.shutDown();
		final boolean shutdown = resetState.equals(state(resetPlugin));

		return "ids=" + ids
			+ " areas=" + areaMap
			+ " dragons=" + dragons
			+ " gear=" + gearIds
			+ " chances=" + chances + ":" + kbdChance + "," + mithrilVisageChance
			+ "," + mithrilHelmChance + "," + KbdMithrilData.chanceText(kbdChance)
			+ "," + KbdMithrilData.chanceText(mithrilHelmChance)
			+ " containers=" + containers
			+ " initial=" + initial
			+ " states=" + kbdState + ":" + gearState + ":" + mithrilState + ":" + leaveState
			+ " resets=" + resets
			+ " shutdown=" + shutdown;
	}
}
