/*
 * 9Lite Mage Training Arena plugin (not RuneLite code).
 *
 * Reads the four room point values from the room overlays (interfaces 198,
 * 194, 195 and 196) and the Rewards Guardian shop (interface 197), parses
 * the Progress Hat totals dialogue, and reads progress toward the closest
 * unowned Infinity robes, master wand or Mage's book reward. Counts owned
 * reward gear across the backpack, bank and worn equipment.
 */
package net.runelite.client.plugins.magetraining;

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
import rt4.PlayerList;

@PluginDescriptor(
	name = "Mage Training Arena",
	description = "Show Pizazz points per room, progress to the next reward and owned Infinity robes, master wand and Mage's book",
	tags = {"mage", "training", "arena", "mta", "pizazz", "infinity", "wand", "book", "minigame"},
	configName = MageTrainingConfig.GROUP,
	enabledByDefault = true
)
public final class MageTrainingPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugMageTraining");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final MageTrainingPanel panel;

	private MageTrainingData.Room room;
	private final int[] points = {-1, -1, -1, -1};

	public MageTrainingPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	MageTrainingPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new MageTrainingPanel(this) : null;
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

	public MageTrainingPanel getPanel() {
		return panel;
	}

	/** Clears all state on logout, hop, connection loss or shutdown. */
	void resetSession() {
		room = null;
		Arrays.fill(points, -1);
	}

	public boolean isInRoom() {
		return room != null;
	}

	public MageTrainingData.Room getRoom() {
		return room;
	}

	public String getRoomName() {
		return room == null ? "Not in a room" : room.displayName;
	}

	public String getActivityStatus() {
		return room == null ? "Away" : "In room";
	}

	public int getPoints(int index) {
		return index >= 0 && index < points.length ? points[index] : -1;
	}

	public String getPointsText(int index) {
		return MageTrainingData.formatPoints(getPoints(index));
	}

	int[] copyPoints() {
		return points.clone();
	}

	public boolean hasKnownPoints() {
		for (int value : points) {
			if (value >= 0) {
				return true;
			}
		}
		return false;
	}

	public String getProgressText(MageTrainingData.Reward reward) {
		if (reward == null) {
			return "-";
		}
		if (reward.ready(points)) {
			return "Ready";
		}
		return reward.percent(points) + "% (" + reward.missing(points) + " points left)";
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final Component[][] all = InterfaceList.components;
		int roomIndex = -1;
		int roomPoints = -1;
		for (MageTrainingData.Room candidate : MageTrainingData.Room.values()) {
			if (isInterfaceOpen(candidate.overlayInterfaceId)) {
				roomIndex = candidate.index;
				roomPoints = readPoint(all, candidate.overlayInterfaceId, candidate.pointChild);
				break;
			}
		}
		int[] shopPoints = null;
		if (isInterfaceOpen(MageTrainingData.SHOP_INTERFACE_ID)) {
			shopPoints = new int[4];
			shopPoints[0] = readPoint(all, MageTrainingData.SHOP_INTERFACE_ID,
				MageTrainingData.SHOP_TELEKINETIC_CHILD);
			shopPoints[2] = readPoint(all, MageTrainingData.SHOP_INTERFACE_ID,
				MageTrainingData.SHOP_ENCHANTMENT_CHILD);
			shopPoints[1] = readPoint(all, MageTrainingData.SHOP_INTERFACE_ID,
				MageTrainingData.SHOP_ALCHEMIST_CHILD);
			shopPoints[3] = readPoint(all, MageTrainingData.SHOP_INTERFACE_ID,
				MageTrainingData.SHOP_GRAVEYARD_CHILD);
		}
		final int[] hatPoints = readHatPoints(all);
		if (sample(roomIndex, roomPoints, shopPoints, hatPoints)) {
			if (DEBUG) {
				System.out.println("MageTraining: " + snapshot());
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(int roomIndex, int roomPoints, int[] shopPoints, int[] hatPoints) {
		final String before = snapshot();
		if (roomIndex >= 0 && roomIndex < MageTrainingData.ROOM_COUNT) {
			room = MageTrainingData.Room.fromIndex(roomIndex);
			if (roomPoints >= 0) {
				points[roomIndex] = roomPoints;
			}
		} else {
			room = null;
		}
		applyPoints(shopPoints);
		applyPoints(hatPoints);
		return !before.equals(snapshot());
	}

	private void applyPoints(int[] values) {
		if (values == null) {
			return;
		}
		for (int i = 0; i < MageTrainingData.ROOM_COUNT && i < values.length; i++) {
			if (values[i] >= 0) {
				points[i] = values[i];
			}
		}
	}

	private String snapshot() {
		return "room=" + (room == null ? -1 : room.index) + " points="
			+ points[0] + "," + points[1] + "," + points[2] + "," + points[3];
	}

	private static int readPoint(Component[][] all, int interfaceId, int childId) {
		if (all == null || interfaceId < 0 || interfaceId >= all.length
			|| all[interfaceId] == null) {
			return -1;
		}
		final Integer parsed = MageTrainingData.parsePoints(childText(all[interfaceId], childId));
		return parsed == null ? -1 : parsed;
	}

	private static int[] readHatPoints(Component[][] all) {
		if (all == null) {
			return null;
		}
		for (int interfaceId = MageTrainingData.FIRST_DIALOGUE_INTERFACE;
			interfaceId <= MageTrainingData.LAST_DIALOGUE_INTERFACE; interfaceId++) {
			if (!isInterfaceOpen(interfaceId) || interfaceId >= all.length || all[interfaceId] == null) {
				continue;
			}
			final Component[] children = all[interfaceId];
			final StringBuilder text = new StringBuilder();
			for (int child = MageTrainingData.DIALOGUE_FIRST_TEXT_CHILD;
				child <= MageTrainingData.DIALOGUE_LAST_TEXT_CHILD; child++) {
				final String value = childText(children, child);
				if (value == null || value.isEmpty()) {
					continue;
				}
				if (text.length() > 0) {
					text.append(' ');
				}
				text.append(value);
			}
			final int[] parsed = MageTrainingData.parseHatTotals(text.toString());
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
		final Inv inventory = (Inv) Inv.objectContainerCache.get(MageTrainingData.INVENTORY_CONTAINER);
		if (inventory != null) {
			MageTrainingData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(MageTrainingData.BANK_CONTAINER);
		if (bank != null) {
			MageTrainingData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(MageTrainingData.EQUIPMENT_COMPONENT);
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
		final MageTrainingConfig config = configManager.getConfig(MageTrainingConfig.class);
		if (!config.showOverlay() || room == null) {
			return;
		}
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		lines.add("Room: " + room.displayName);
		colors.add(TEXT_COLOR);
		if (config.showPoints()) {
			for (MageTrainingData.Room r : MageTrainingData.Room.values()) {
				final int value = getPoints(r.index);
				lines.add(r.shortName + ": " + MageTrainingData.formatPoints(value));
				colors.add(value >= 0 ? VALUE_COLOR : TEXT_COLOR);
			}
		}
		Map<Integer, Integer> owned = null;
		if (config.showRewards() || config.showGear()) {
			owned = readOwnedItems();
		}
		if (config.showRewards()) {
			final MageTrainingData.Reward next = MageTrainingData.nextReward(owned, points);
			if (next == null) {
				lines.add("Next reward: all owned");
				colors.add(VALUE_COLOR);
			} else {
				final boolean ready = next.ready(points);
				lines.add("Next reward: " + next.displayName);
				colors.add(TEXT_COLOR);
				lines.add("Progress: " + getProgressText(next));
				colors.add(ready ? VALUE_COLOR : TEXT_COLOR);
			}
		}
		if (config.showGear()) {
			final MageTrainingData.RewardsGear gear = MageTrainingData.gearFor(owned);
			lines.add("Infinity robes: " + gear.infinityCount() + "/5");
			colors.add(gear.hasInfinitySet() ? VALUE_COLOR : TEXT_COLOR);
			lines.add("Master wand: " + (gear.masterWand ? "Owned" : "None"));
			colors.add(gear.masterWand ? VALUE_COLOR : TEXT_COLOR);
			lines.add("Mage's book: " + (gear.mageBook ? "Owned" : "None"));
			colors.add(gear.mageBook ? VALUE_COLOR : TEXT_COLOR);
		}
		final String title = "Mage Training Arena";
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

	private static String state(MageTrainingPlugin plugin) {
		return plugin.snapshot();
	}

	/** Synthetic check for --mage-training-test, covering data, parsing and state. */
	public static String mageTrainingTestSummary() {
		final MageTrainingData.Room[] rooms = MageTrainingData.Room.values();
		final MageTrainingData.Reward[] rewards = MageTrainingData.Reward.values();
		final boolean ids = rooms.length == 4
			&& rooms[0] == MageTrainingData.Room.TELEKINETIC
			&& rooms[1] == MageTrainingData.Room.ALCHEMISTS
			&& rooms[2] == MageTrainingData.Room.ENCHANTERS
			&& rooms[3] == MageTrainingData.Room.GRAVEYARD
			&& "Telekinetic Theatre".equals(rooms[0].displayName)
			&& "Alchemists' Playground".equals(rooms[1].displayName)
			&& "Enchantment Chamber".equals(rooms[2].displayName)
			&& "Creature Graveyard".equals(rooms[3].displayName)
			&& rooms[0].overlayInterfaceId == 198 && rooms[0].pointChild == 4
			&& rooms[1].overlayInterfaceId == 194 && rooms[1].pointChild == 3
			&& rooms[2].overlayInterfaceId == 195 && rooms[2].pointChild == 9
			&& rooms[3].overlayInterfaceId == 196 && rooms[3].pointChild == 12
			&& rooms[0].index == 0 && rooms[1].index == 1 && rooms[2].index == 2 && rooms[3].index == 3
			&& MageTrainingData.SHOP_INTERFACE_ID == 197
			&& MageTrainingData.SHOP_TELEKINETIC_CHILD == 8
			&& MageTrainingData.SHOP_ENCHANTMENT_CHILD == 9
			&& MageTrainingData.SHOP_ALCHEMIST_CHILD == 10
			&& MageTrainingData.SHOP_GRAVEYARD_CHILD == 11
			&& MageTrainingData.TELEKINETIC_SOLVED_CHILD == 7
			&& MageTrainingData.FIRST_DIALOGUE_INTERFACE == 241
			&& MageTrainingData.LAST_DIALOGUE_INTERFACE == 248
			&& MageTrainingData.DIALOGUE_FIRST_TEXT_CHILD == 4
			&& MageTrainingData.DIALOGUE_LAST_TEXT_CHILD == 7
			&& MageTrainingData.INVENTORY_CONTAINER == 93
			&& MageTrainingData.BANK_CONTAINER == 95
			&& MageTrainingData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final boolean roomMap = rooms[0] == MageTrainingData.Room.fromIndex(0)
			&& rooms[1] == MageTrainingData.Room.fromIndex(1)
			&& rooms[2] == MageTrainingData.Room.fromIndex(2)
			&& rooms[3] == MageTrainingData.Room.fromIndex(3)
			&& MageTrainingData.Room.fromIndex(4) == null
			&& rooms[0] == MageTrainingData.Room.fromOverlayInterface(198)
			&& rooms[1] == MageTrainingData.Room.fromOverlayInterface(194)
			&& rooms[2] == MageTrainingData.Room.fromOverlayInterface(195)
			&& rooms[3] == MageTrainingData.Room.fromOverlayInterface(196)
			&& MageTrainingData.Room.fromOverlayInterface(197) == null
			&& !rooms[0].hasBounds()
			&& rooms[1].contains(3366, 9623, 2) && !rooms[1].contains(3366, 9623, 0)
			&& rooms[2].contains(3363, 9649, 0) && !rooms[2].contains(3363, 9649, 1)
			&& rooms[3].contains(3363, 9639, 1) && !rooms[3].contains(3363, 9639, 2)
			&& rooms[1].plane == 2 && rooms[2].plane == 0 && rooms[3].plane == 1;

		final boolean rewardsOk = rewards.length == 7
			&& rewards[0] == MageTrainingData.Reward.INFINITY_HAT
			&& rewards[1] == MageTrainingData.Reward.INFINITY_TOP
			&& rewards[2] == MageTrainingData.Reward.INFINITY_BOTTOMS
			&& rewards[3] == MageTrainingData.Reward.INFINITY_GLOVES
			&& rewards[4] == MageTrainingData.Reward.INFINITY_BOOTS
			&& rewards[5] == MageTrainingData.Reward.MASTER_WAND
			&& rewards[6] == MageTrainingData.Reward.MAGES_BOOK
			&& "Infinity hat".equals(rewards[0].displayName)
			&& "Infinity top".equals(rewards[1].displayName)
			&& "Infinity bottoms".equals(rewards[2].displayName)
			&& "Infinity gloves".equals(rewards[3].displayName)
			&& "Infinity boots".equals(rewards[4].displayName)
			&& "Master wand".equals(rewards[5].displayName)
			&& "Mage's book".equals(rewards[6].displayName)
			&& rewards[0].cost[0] == 350 && rewards[0].cost[1] == 400
			&& rewards[0].cost[2] == 3000 && rewards[0].cost[3] == 350
			&& rewards[1].cost[0] == 400 && rewards[1].cost[1] == 450
			&& rewards[1].cost[2] == 4000 && rewards[1].cost[3] == 400
			&& rewards[2].cost[0] == 450 && rewards[2].cost[1] == 500
			&& rewards[2].cost[2] == 5000 && rewards[2].cost[3] == 450
			&& rewards[3].cost[0] == 175 && rewards[3].cost[1] == 225
			&& rewards[3].cost[2] == 1500 && rewards[3].cost[3] == 175
			&& rewards[4].cost[0] == 120 && rewards[4].cost[1] == 120
			&& rewards[4].cost[2] == 1200 && rewards[4].cost[3] == 120
			&& rewards[5].cost[0] == 240 && rewards[5].cost[1] == 240
			&& rewards[5].cost[2] == 2400 && rewards[5].cost[3] == 240
			&& rewards[6].cost[0] == 500 && rewards[6].cost[1] == 550
			&& rewards[6].cost[2] == 6000 && rewards[6].cost[3] == 500
			&& rewards[4].totalCost() == 1560 && rewards[1].totalCost() == 5250
			&& rewards[6].totalCost() == 7550
			&& rewards[0].itemIds.length == 2 && rewards[0].itemIds[0] == 6918
			&& rewards[0].itemIds[1] == 6919
			&& rewards[1].itemIds.length == 3 && rewards[1].itemIds[0] == 6916
			&& rewards[1].itemIds[1] == 6917 && rewards[1].itemIds[2] == 10605
			&& rewards[2].itemIds[0] == 6924 && rewards[2].itemIds[1] == 6925
			&& rewards[3].itemIds[0] == 6922 && rewards[3].itemIds[1] == 6923
			&& rewards[4].itemIds[0] == 6920 && rewards[4].itemIds[1] == 6921
			&& rewards[5].itemIds[0] == 6914 && rewards[5].itemIds[1] == 6915
			&& rewards[6].itemIds[0] == 6889 && rewards[6].itemIds[1] == 6890;

		final Integer pZero = MageTrainingData.parsePoints("0");
		final Integer pTagged = MageTrainingData.parsePoints("<col=00FF00>250");
		final Integer pSpace = MageTrainingData.parsePoints(" 1200 ");
		final Integer pMax = MageTrainingData.parsePoints("2147483647");
		final boolean pointParser = pZero != null && pZero == 0
			&& pTagged != null && pTagged == 250
			&& pSpace != null && pSpace == 1200
			&& pMax != null && pMax == 2147483647
			&& MageTrainingData.parsePoints(null) == null
			&& MageTrainingData.parsePoints("") == null
			&& MageTrainingData.parsePoints("   ") == null
			&& MageTrainingData.parsePoints("-1") == null
			&& MageTrainingData.parsePoints("+5") == null
			&& MageTrainingData.parsePoints("12x") == null
			&& MageTrainingData.parsePoints("1,200") == null
			&& MageTrainingData.parsePoints("99999999999") == null
			&& MageTrainingData.parsePoints("<col=00FF00>") == null;

		final int[] hat = MageTrainingData.parseHatTotals(
			"Ok, I suppose it's my job. You have:105 Telekinetic, 200 Alchemist,"
				+ " 1200 Enchantment, and 50 Graveyard Pizazz Points.");
		final int[] hatTagged = MageTrainingData.parseHatTotals(
			"<col=ff0000>Pizzaz Hat</col> Ok, I suppose it's my job. You have: "
				+ "<col=00ff00>5</col> Telekinetic,   0 Alchemist, 10 Enchantment,"
				+ " and 0 Graveyard Pizazz Points. Extra");
		final boolean hatParser = hat != null && hat.length == 4
			&& hat[0] == 105 && hat[1] == 200 && hat[2] == 1200 && hat[3] == 50
			&& hatTagged != null && hatTagged[0] == 5 && hatTagged[1] == 0
			&& hatTagged[2] == 10 && hatTagged[3] == 0
			&& MageTrainingData.parseHatTotals(null) == null
			&& MageTrainingData.parseHatTotals("") == null
			&& MageTrainingData.parseHatTotals("You have: 5 Telekinetic, 0 Alchemist,"
				+ " 10 Enchantment, and 0 Graveyard Pizzaz Points.") == null
			&& MageTrainingData.parseHatTotals("You have: -1 Telekinetic, 0 Alchemist,"
				+ " 10 Enchantment, and 0 Graveyard Pizazz Points.") == null
			&& MageTrainingData.parseHatTotals("You have: 5 Telekinetic, 0 Alchemist,"
				+ " 10 Enchantment. Graveyard Pizazz Points.") == null
			&& MageTrainingData.parseHatTotals("You have: 99999999999 Telekinetic,"
				+ " 0 Alchemist, 10 Enchantment, and 0 Graveyard Pizazz Points.") == null;

		final Map<Integer, Integer> fullSet = new LinkedHashMap<>();
		fullSet.put(6918, 1);
		fullSet.put(6916, 1);
		fullSet.put(6924, 1);
		fullSet.put(6922, 1);
		fullSet.put(6920, 1);
		fullSet.put(6914, 1);
		fullSet.put(6889, 1);
		final Map<Integer, Integer> altSet = new LinkedHashMap<>();
		altSet.put(6919, 1);
		altSet.put(10605, 1);
		altSet.put(6925, 1);
		altSet.put(6923, 1);
		altSet.put(6921, 1);
		altSet.put(6915, 1);
		altSet.put(6890, 1);
		final Map<Integer, Integer> partialSet = new LinkedHashMap<>();
		partialSet.put(6918, 1);
		partialSet.put(6916, 1);
		final Map<Integer, Integer> empty = new LinkedHashMap<>();
		empty.put(6918, 0);
		final MageTrainingData.RewardsGear fullGear = MageTrainingData.gearFor(fullSet);
		final MageTrainingData.RewardsGear altGear = MageTrainingData.gearFor(altSet);
		final MageTrainingData.RewardsGear partialGear = MageTrainingData.gearFor(partialSet);
		final MageTrainingData.RewardsGear emptyGear = MageTrainingData.gearFor(empty);
		final boolean gear = fullGear.hat && fullGear.top && fullGear.bottoms
			&& fullGear.gloves && fullGear.boots && fullGear.masterWand && fullGear.mageBook
			&& fullGear.infinityCount() == 5 && fullGear.hasInfinitySet()
			&& fullGear.targetCount() == 7 && fullGear.owns(rewards[0])
			&& fullGear.owns(rewards[6])
			&& altGear.infinityCount() == 5 && altGear.hasInfinitySet()
			&& altGear.masterWand && altGear.mageBook && altGear.targetCount() == 7
			&& partialGear.hat && partialGear.top && !partialGear.bottoms
			&& !partialGear.gloves && !partialGear.boots && !partialGear.masterWand
			&& !partialGear.mageBook && partialGear.infinityCount() == 2
			&& !partialGear.hasInfinitySet() && partialGear.targetCount() == 2
			&& partialGear.owns(rewards[0]) && !partialGear.owns(rewards[4])
			&& !emptyGear.hat && emptyGear.infinityCount() == 0
			&& MageTrainingData.gearFor(null).targetCount() == 0;

		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		MageTrainingData.addContainer(merged, new int[]{6916, -1, 6916, 6920}, new int[]{1, 0, 2, 1});
		final boolean merge = merged.get(6916) == 3 && merged.get(6920) == 1
			&& !merged.containsKey(-1) && MageTrainingData.gearFor(merged).top
			&& MageTrainingData.gearFor(merged).boots;

		final int[] zeroPoints = {0, 0, 0, 0};
		final int[] nearPoints = {105, 200, 1200, 50};
		final int[] readyPoints = {120, 120, 1200, 120};
		final int[] unknownPoints = {-1, -1, -1, -1};
		final MageTrainingData.Reward zeroNext = MageTrainingData.nextReward(empty, zeroPoints);
		final MageTrainingData.Reward nearNext = MageTrainingData.nextReward(empty, nearPoints);
		final MageTrainingData.Reward unknownNext = MageTrainingData.nextReward(empty, unknownPoints);
		final Map<Integer, Integer> bootOnly = new LinkedHashMap<>();
		bootOnly.put(6920, 1);
		final MageTrainingData.Reward bootNext = MageTrainingData.nextReward(bootOnly, readyPoints);
		final boolean nextReward = zeroNext == rewards[4] && nearNext == rewards[4]
			&& unknownNext == rewards[4] && !nearNext.ready(nearPoints)
			&& nearNext.percent(nearPoints) == 82 && nearNext.missing(nearPoints) == 85
			&& nearNext.need(0, nearPoints) == 15 && nearNext.need(1, nearPoints) == 0
			&& nearNext.need(2, nearPoints) == 0 && nearNext.need(3, nearPoints) == 70
			&& rewards[4].ready(readyPoints) && rewards[4].percent(readyPoints) == 100
			&& rewards[4].missing(readyPoints) == 0
			&& !rewards[4].ready(unknownPoints) && rewards[4].missing(unknownPoints) == 1560
			&& rewards[4].percent(unknownPoints) == 0
			&& bootNext == rewards[3]
			&& !rewards[3].ready(readyPoints) && rewards[3].missing(readyPoints) == 515
			&& MageTrainingData.nextReward(fullSet, readyPoints) == null
			&& MageTrainingData.nextReward(null, null) == rewards[4];

		final MageTrainingPlugin plugin = new MageTrainingPlugin(null, null, false);
		final String resetState = "room=-1 points=-1,-1,-1,-1";
		final boolean initial = resetState.equals(state(plugin))
			&& !plugin.sample(-1, -1, null, null)
			&& !plugin.isInRoom() && "Away".equals(plugin.getActivityStatus())
			&& "Not in a room".equals(plugin.getRoomName())
			&& !plugin.hasKnownPoints();
		plugin.sample(2, 1200, null, null);
		final String enterEnchant = state(plugin);
		plugin.sample(1, 200, null, null);
		final String enterAlchemists = state(plugin);
		plugin.sample(-1, -1, new int[]{105, 200, 1200, 50}, null);
		final String shop = state(plugin);
		plugin.sample(-1, -1, new int[]{130, -1, 1250, -1}, null);
		final String partialShop = state(plugin);
		plugin.sample(3, 75, null, null);
		final String graveyard = state(plugin);
		plugin.sample(-1, -1, null, null);
		final String leave = state(plugin);

		final MageTrainingPlugin hatPlugin = new MageTrainingPlugin(null, null, false);
		hatPlugin.sample(-1, -1, null, new int[]{105, 200, 1200, 50});
		final String hatState = state(hatPlugin);
		final MageTrainingPlugin roomOnly = new MageTrainingPlugin(null, null, false);
		roomOnly.sample(0, 105, null, null);
		final String teleRoom = state(roomOnly);
		roomOnly.sample(-1, -1, null, null);
		final String teleLeave = state(roomOnly);

		final MageTrainingPlugin resetPlugin = new MageTrainingPlugin(null, null, false);
		boolean resets = true;
		for (GameState state : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			resetPlugin.sample(2, 1200, new int[]{105, 200, 1200, 50}, null);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(state);
			resetPlugin.onGameStateChanged(event);
			resets &= resetState.equals(state(resetPlugin));
		}
		resetPlugin.sample(2, 1200, new int[]{105, 200, 1200, 50}, null);
		resetPlugin.shutDown();
		final boolean shutdown = resetState.equals(state(resetPlugin));

		return "ids=" + ids
			+ " roomMap=" + roomMap
			+ " rewards=" + rewardsOk
			+ " points=" + pointParser + ":" + pZero + "," + pTagged + "," + pSpace + "," + pMax
			+ " hat=" + hatParser + ":" + (hat == null ? "-" : hat[0] + "," + hat[1] + "," + hat[2] + "," + hat[3])
			+ " gear=" + gear + ":" + fullGear.infinityCount() + "," + fullGear.targetCount()
			+ "," + partialGear.infinityCount() + "," + emptyGear.infinityCount()
			+ " merge=" + merge
			+ " next=" + nextReward + ":" + nearNext.displayName + ":" + nearNext.percent(nearPoints)
			+ ":" + nearNext.missing(nearPoints) + ":" + bootNext.displayName
			+ ":" + rewards[3].missing(readyPoints)
			+ " initial=" + initial
			+ " states=" + enterEnchant + ":" + enterAlchemists + ":" + shop + ":"
			+ partialShop + ":" + graveyard + ":" + leave
			+ " hatState=" + hatState
			+ " tele=" + teleRoom + ":" + teleLeave
			+ " resets=" + resets
			+ " shutdown=" + shutdown;
	}
}
