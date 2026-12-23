/*
 * 9Lite Tormented Demons plugin (not RuneLite code).
 *
 * Reads the Tormented demon NPC forms (8349 to 8366) from the loaded scene,
 * maps each form to its protection and attack style from the server configs,
 * tracks the fire shield (graphic 1885 and the weaken/regain messages), and
 * warns when the player's prayer points are low or draining.
 */
package net.runelite.client.plugins.torment;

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
import rt4.PlayerSkillXpTable;

@PluginDescriptor(
	name = "Tormented Demons",
	description = "Show the current protection prayer, shield state, prayer warnings and dragon gear",
	tags = {"torment", "tormented", "demon", "demonics", "dragon", "claws", "platebody", "boss"},
	configName = TormentedDemonsConfig.GROUP,
	enabledByDefault = true
)
public final class TormentedDemonsPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int PRAYER_SKILL = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugTorment");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final TormentedDemonsPanel panel;

	private boolean inside;
	private int demonCount;
	private int focusNpcId = -1;
	private TormentedDemonData.DemonStyle protection;
	private TormentedDemonData.DemonStyle attack;
	private boolean shieldDown;
	private int prayerPoints;
	private int prayerMax;
	private int previousPrayer = -1;
	private long lastPrayerDropAt;

	public TormentedDemonsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this(configManager, overlayLayer, true);
	}

	TormentedDemonsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, boolean withPanel) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.panel = withPanel ? new TormentedDemonsPanel(this) : null;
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

	public TormentedDemonsPanel getPanel() {
		return panel;
	}

	/** Clears all session state on logout, hop or plugin shutdown. */
	void resetSession() {
		inside = false;
		demonCount = 0;
		focusNpcId = -1;
		protection = null;
		attack = null;
		shieldDown = false;
		prayerPoints = 0;
		prayerMax = 0;
		previousPrayer = -1;
		lastPrayerDropAt = 0L;
	}

	public boolean isInside() {
		return inside;
	}

	public int getDemonCount() {
		return demonCount;
	}

	public int getFocusNpcId() {
		return focusNpcId;
	}

	public String getProtectionName() {
		return protection == null ? "Unknown" : protection.displayName;
	}

	public String getAttackName() {
		return attack == null ? "Unknown" : attack.displayName;
	}

	public String getShieldStatus() {
		if (!inside || focusNpcId < 0) {
			return "Unknown";
		}
		return shieldDown ? "Down" : "Active";
	}

	public boolean isPrayerLow() {
		return prayerMax > 0 && prayerPoints <= TormentedDemonData.LOW_PRAYER_THRESHOLD;
	}

	public boolean isPrayerDraining(long now) {
		return lastPrayerDropAt > 0L && now - lastPrayerDropAt <= TormentedDemonData.PRAYER_DRAIN_WARN_MS;
	}

	public int getPrayerPoints() {
		return prayerPoints;
	}

	public int getPrayerMax() {
		return prayerMax;
	}

	public String getPrayerStatus(long now) {
		if (prayerMax <= 0) {
			return "Unknown";
		}
		final String points = prayerPoints + "/" + prayerMax;
		if (isPrayerLow()) {
			return "Low prayer: " + points;
		}
		if (isPrayerDraining(now)) {
			return "Prayer draining: " + points;
		}
		return "Prayer: " + points;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final int x = Camera.originX + (PlayerList.self.xFine >> 7);
		final int y = Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean nowInside = TormentedDemonData.isInArena(x, y);
		int count = 0;
		int nearestId = -1;
		boolean shieldFlash = false;
		if (nowInside) {
			int bestDistance = Integer.MAX_VALUE;
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null || !TormentedDemonData.isDemon(npc.type.id)) {
					continue;
				}
				count++;
				if (npc.spotAnimId == TormentedDemonData.SHIELD_GRAPHIC) {
					shieldFlash = true;
				}
				final int dx = (npc.xFine >> 7) - (PlayerList.self.xFine >> 7);
				final int dy = (npc.yFine >> 7) - (PlayerList.self.yFine >> 7);
				final int distance = dx * dx + dy * dy;
				if (distance < bestDistance) {
					bestDistance = distance;
					nearestId = npc.type.id;
				}
			}
		}
		final int points = PlayerSkillXpTable.boostedLevels[PRAYER_SKILL];
		final int max = PlayerSkillXpTable.baseLevels[PRAYER_SKILL];
		if (sample(nowInside, count, nearestId, shieldFlash, points, max, now)) {
			if (DEBUG) {
				System.out.println("Torment: inside=" + inside
					+ " demons=" + demonCount
					+ " focus=" + focusNpcId
					+ " protection=" + getProtectionName()
					+ " attack=" + getAttackName()
					+ " shield=" + getShieldStatus()
					+ " prayer=" + getPrayerStatus(now)
					+ " low=" + isPrayerLow()
					+ " draining=" + isPrayerDraining(now));
			}
			refreshPanel();
		}
	}

	/**
	 * Advances the tracked state for one tick. Returns true when visible state
	 * changed. Package-private so the headless check can drive the transitions.
	 */
	boolean sample(boolean nowInside, int count, int nearestId, boolean shieldFlash,
		int points, int max, long now) {
		final String before = snapshot(now);
		prayerPoints = Math.max(0, points);
		prayerMax = Math.max(0, max);
		if (!nowInside) {
			inside = false;
			demonCount = 0;
			focusNpcId = -1;
			protection = null;
			attack = null;
			shieldDown = false;
			prayerPoints = 0;
			prayerMax = 0;
			previousPrayer = -1;
			lastPrayerDropAt = 0L;
			return !before.equals(snapshot(now));
		}
		inside = true;
		demonCount = Math.max(0, count);
		if (demonCount == 0 || !TormentedDemonData.isDemon(nearestId)) {
			focusNpcId = -1;
			protection = null;
			attack = null;
			shieldDown = false;
		} else {
			focusNpcId = nearestId;
			protection = TormentedDemonData.protection(nearestId);
			attack = TormentedDemonData.attack(nearestId);
			if (shieldFlash) {
				shieldDown = false;
			}
		}
		if (previousPrayer >= 0) {
			if (prayerPoints < previousPrayer) {
				lastPrayerDropAt = now;
			} else if (prayerPoints > previousPrayer) {
				lastPrayerDropAt = 0L;
			}
		}
		previousPrayer = prayerPoints;
		return !before.equals(snapshot(now));
	}

	private String snapshot(long now) {
		return inside + ":" + demonCount + ":" + focusNpcId + ":" + getProtectionName()
			+ ":" + getAttackName() + ":" + getShieldStatus() + ":" + prayerPoints + ":"
			+ prayerMax + ":" + isPrayerLow() + ":" + isPrayerDraining(now) + ":"
			+ getPrayerStatus(now);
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
				System.out.println("Torment: message=" + message
					+ " shield=" + getShieldStatus());
			}
			refreshPanel();
		}
	}

	/** Applies one server shield message; true when the shield state changed. */
	boolean applyMessage(String message, long now) {
		if (TormentedDemonData.isWeakenMessage(message)) {
			if (shieldDown) {
				return false;
			}
			shieldDown = true;
			return true;
		}
		if (TormentedDemonData.isRegainMessage(message)) {
			if (!shieldDown) {
				return false;
			}
			shieldDown = false;
			return true;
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
		final Inv inventory = (Inv) Inv.objectContainerCache.get(TormentedDemonData.INVENTORY_CONTAINER);
		if (inventory != null) {
			TormentedDemonData.addContainer(counts, inventory.objectIds, inventory.objectStackSizes);
		}
		final Inv bank = (Inv) Inv.objectContainerCache.get(TormentedDemonData.BANK_CONTAINER);
		if (bank != null) {
			TormentedDemonData.addContainer(counts, bank.objectIds, bank.objectStackSizes);
		}
		final Component equipment = PlayerList.self == null || InterfaceList.components == null
			? null : InterfaceList.getComponent(TormentedDemonData.EQUIPMENT_COMPONENT);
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
		final TormentedDemonsConfig config = configManager.getConfig(TormentedDemonsConfig.class);
		if (!config.showOverlay() || !inside) {
			return;
		}
		final long now = System.currentTimeMillis();
		final List<String> lines = new ArrayList<>();
		final List<Color> colors = new ArrayList<>();
		lines.add("Demons: " + demonCount);
		colors.add(demonCount > 0 ? TEXT_COLOR : WARN_COLOR);
		if (focusNpcId >= 0) {
			lines.add("Protection: " + getProtectionName());
			colors.add(WARN_COLOR);
			lines.add("Attack: " + getAttackName());
			colors.add(TEXT_COLOR);
			if (config.showShield()) {
				lines.add("Shield: " + getShieldStatus());
				colors.add(shieldDown ? VALUE_COLOR : WARN_COLOR);
			}
		}
		if (config.showPrayer()) {
			lines.add(getPrayerStatus(now));
			colors.add(isPrayerLow() || isPrayerDraining(now) ? WARN_COLOR : VALUE_COLOR);
		}
		if (config.showGear()) {
			final TormentedDemonData.DragonGear gear =
				TormentedDemonData.gearFor(readOwnedItems());
			lines.add("Dragon claws: " + (gear.claws ? "Owned" : "None"));
			colors.add(gear.claws ? VALUE_COLOR : TEXT_COLOR);
			lines.add("Dragon platebody: " + gear.platePieces() + "/3");
			colors.add(gear.platePieces() == 3 ? VALUE_COLOR : TEXT_COLOR);
		}
		final String title = "Tormented Demons";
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

	/** Synthetic check for --torment-test, covering data, gear and state. */
	public static String tormentTestSummary() {
		boolean ids = TormentedDemonData.isDemon(8349) && TormentedDemonData.isDemon(8366)
			&& !TormentedDemonData.isDemon(8348) && !TormentedDemonData.isDemon(8367);
		int demonIds = 0;
		for (int id = TormentedDemonData.MIN_NPC_ID; id <= TormentedDemonData.MAX_NPC_ID; id++) {
			if (TormentedDemonData.isDemon(id)) {
				demonIds++;
			}
		}
		ids = ids && demonIds == 18;

		final TormentedDemonData.DemonStyle[] protectOrder = {
			TormentedDemonData.DemonStyle.MELEE, TormentedDemonData.DemonStyle.MAGIC,
			TormentedDemonData.DemonStyle.RANGE
		};
		final TormentedDemonData.DemonStyle[] attackOrder = {
			TormentedDemonData.DemonStyle.MAGIC, TormentedDemonData.DemonStyle.RANGE,
			TormentedDemonData.DemonStyle.MELEE
		};
		boolean styles = true;
		for (int id = TormentedDemonData.MIN_NPC_ID; id <= TormentedDemonData.MAX_NPC_ID; id++) {
			final int offset = (id - TormentedDemonData.MIN_NPC_ID) % 9;
			styles = styles && TormentedDemonData.protection(id) == protectOrder[offset % 3]
				&& TormentedDemonData.attack(id) == attackOrder[offset / 3];
		}
		styles = styles
			&& TormentedDemonData.protection(8349) == TormentedDemonData.DemonStyle.MELEE
			&& TormentedDemonData.attack(8349) == TormentedDemonData.DemonStyle.MAGIC
			&& TormentedDemonData.protection(8351) == TormentedDemonData.DemonStyle.RANGE
			&& TormentedDemonData.attack(8355) == TormentedDemonData.DemonStyle.MELEE
			&& TormentedDemonData.protection(8358) == TormentedDemonData.DemonStyle.MELEE
			&& TormentedDemonData.attack(8358) == TormentedDemonData.DemonStyle.MAGIC
			&& TormentedDemonData.protection(8366) == TormentedDemonData.DemonStyle.RANGE
			&& TormentedDemonData.attack(8366) == TormentedDemonData.DemonStyle.MELEE
			&& TormentedDemonData.protection(8348) == null
			&& TormentedDemonData.attack(8367) == null;

		final boolean region = TormentedDemonData.REGION_ID == 10329
			&& TormentedDemonData.REGION_MIN_X == 2560 && TormentedDemonData.REGION_MIN_Y == 5696
			&& TormentedDemonData.REGION_MAX_X == 2623 && TormentedDemonData.REGION_MAX_Y == 5759
			&& TormentedDemonData.isInArena(2560, 5696)
			&& TormentedDemonData.isInArena(2623, 5759)
			&& !TormentedDemonData.isInArena(2559, 5696)
			&& !TormentedDemonData.isInArena(2624, 5759)
			&& !TormentedDemonData.isInArena(2560, 5695)
			&& !TormentedDemonData.isInArena(2623, 5760);

		boolean spawns = TormentedDemonData.SPAWN_TILES.length == 6;
		for (int[] tile : TormentedDemonData.SPAWN_TILES) {
			spawns = spawns && TormentedDemonData.isInArena(tile[0], tile[1])
				&& TormentedDemonData.isSpawnTile(tile[0], tile[1]);
		}
		spawns = spawns && TormentedDemonData.isSpawnTile(2589, 5735)
			&& TormentedDemonData.isSpawnTile(2603, 5737)
			&& !TormentedDemonData.isSpawnTile(2589, 5736);

		final boolean messages = TormentedDemonData.isWeakenMessage(
				"The demon is temporarily weakened by your weapon.")
			&& TormentedDemonData.isRegainMessage(
				"The Tormented demon regains its strength against your weapon.")
			&& TormentedDemonData.isKillMessage(
				"Your Tormented demon killcount is now: <col=ff0000>4</col>.")
			&& TormentedDemonData.isKillMessage("Your Tormented demon killcount is now: 4.")
			&& !TormentedDemonData.isWeakenMessage("The demon is still shielded.")
			&& !TormentedDemonData.isRegainMessage("The demon is temporarily weakened by your weapon.")
			&& !TormentedDemonData.isKillMessage("Your Corporeal Beast killcount is now: 1.")
			&& !TormentedDemonData.isWeakenMessage(null)
			&& !TormentedDemonData.isRegainMessage("")
			&& !TormentedDemonData.isKillMessage(null);

		final boolean constants = TormentedDemonData.MIN_NPC_ID == 8349
			&& TormentedDemonData.MAX_NPC_ID == 8366
			&& TormentedDemonData.RESPAWN_TICKS == 100
			&& TormentedDemonData.MAX_LIFEPOINTS == 326
			&& TormentedDemonData.SHIELD_DOWN_MS == 60_000L
			&& TormentedDemonData.SHIELD_GRAPHIC == 1885
			&& TormentedDemonData.DARKLIGHT_ITEM_ID == 6746
			&& TormentedDemonData.HOLY_WATER_ITEM_ID == 732
			&& TormentedDemonData.DRAGON_CLAWS_ITEM_ID == 14484
			&& TormentedDemonData.DRAGON_PLATEBODY_ITEM_ID == 14479
			&& TormentedDemonData.ARMOUR_LUMP_ITEM_ID == 14472
			&& TormentedDemonData.ARMOUR_SLICE_ITEM_ID == 14474
			&& TormentedDemonData.ARMOUR_SHARD_ITEM_ID == 14476
			&& TormentedDemonData.INVENTORY_CONTAINER == 93
			&& TormentedDemonData.BANK_CONTAINER == 95
			&& TormentedDemonData.EQUIPMENT_COMPONENT == ((387 << 16) | 28);

		final Map<Integer, Integer> pieces = new LinkedHashMap<>();
		pieces.put(14484, 1);
		pieces.put(14472, 1);
		pieces.put(14474, 1);
		final TormentedDemonData.DragonGear partial = TormentedDemonData.gearFor(pieces);
		final Map<Integer, Integer> finished = new LinkedHashMap<>();
		finished.put(14479, 1);
		finished.put(14485, 1);
		final TormentedDemonData.DragonGear complete = TormentedDemonData.gearFor(finished);
		final boolean gear = partial.claws && !partial.platebody && partial.platePieces() == 2
			&& "Lump, Slice".equals(partial.ownedText()) && "Shard".equals(partial.missingText())
			&& complete.claws && complete.platebody && complete.platePieces() == 3
			&& "Dragon platebody".equals(complete.ownedText())
			&& "Complete".equals(complete.missingText())
			&& TormentedDemonData.gearFor(null).platePieces() == 0
			&& "None".equals(TormentedDemonData.gearFor(null).ownedText());

		final Map<Integer, Integer> merged = new LinkedHashMap<>();
		TormentedDemonData.addContainer(merged,
			new int[]{14472, -1, 14476}, new int[]{3, 0, 1});
		final boolean merge = merged.get(14472) == 3 && merged.get(14476) == 1
			&& !merged.containsKey(-1)
			&& TormentedDemonData.gearFor(merged).platePieces() == 2;

		final TormentedDemonsPlugin plugin = new TormentedDemonsPlugin(null, null, false);
		final boolean alive = plugin.sample(true, 3, 8349, false, 43, 43, 1000L);
		final String state = plugin.getProtectionName() + ":" + plugin.getAttackName()
			+ ":" + plugin.getShieldStatus() + ":" + plugin.getPrayerStatus(1000L);
		final boolean weaken = plugin.applyMessage(TormentedDemonData.WEAKEN_MESSAGE, 1100L);
		final String down = plugin.getShieldStatus();
		final boolean again = plugin.applyMessage(TormentedDemonData.WEAKEN_MESSAGE, 1150L);
		final boolean regain = plugin.applyMessage(TormentedDemonData.REGAIN_MESSAGE, 1200L);
		final String active = plugin.getShieldStatus();
		plugin.applyMessage(TormentedDemonData.WEAKEN_MESSAGE, 1250L);
		plugin.sample(true, 3, 8349, true, 43, 43, 1300L);
		final String flash = plugin.getShieldStatus();
		plugin.sample(true, 3, 8350, false, 43, 43, 2000L);
		final String switchStyle = plugin.getProtectionName() + ":" + plugin.getAttackName();
		plugin.sample(true, 1, 8364, false, 43, 43, 3000L);
		final String groupB = plugin.getProtectionName() + ":" + plugin.getAttackName();

		plugin.sample(true, 1, 8349, false, 40, 43, 4000L);
		final boolean draining = plugin.isPrayerDraining(4000L);
		final String drainText = plugin.getPrayerStatus(4000L);
		plugin.sample(true, 1, 8349, false, 40, 43, 7001L);
		final boolean drainedOnce = plugin.isPrayerDraining(7001L);
		final String normalText = plugin.getPrayerStatus(7001L);
		plugin.sample(true, 1, 8349, false, 8, 43, 8000L);
		final boolean low = plugin.isPrayerLow();
		final String lowText = plugin.getPrayerStatus(8000L);
		plugin.sample(true, 1, 8349, false, 20, 43, 9000L);
		final String riseText = plugin.getPrayerStatus(9000L);

		final boolean other = !plugin.applyMessage(
				"Your Tormented demon killcount is now: <col=ff0000>1</col>.", 9500L)
			&& !plugin.applyMessage("The demon is still shielded.", 9600L)
			&& !plugin.applyMessage(null, 9700L)
			&& !plugin.applyMessage("", 9800L);
		plugin.sample(false, 0, 0, false, 20, 43, 10_000L);
		final String away = plugin.isInside() + ":" + plugin.getDemonCount() + ":"
			+ plugin.getFocusNpcId() + ":" + plugin.getProtectionName() + ":"
			+ plugin.getShieldStatus() + ":" + plugin.getPrayerStatus(10_000L);
		plugin.sample(true, 2, 8349, false, 50, 50, 11_000L);
		plugin.resetSession();
		final String reset = plugin.isInside() + ":" + plugin.getDemonCount() + ":"
			+ plugin.getFocusNpcId() + ":" + plugin.getProtectionName() + ":"
			+ plugin.getShieldStatus() + ":" + plugin.getPrayerStatus(12_000L);

		return "ids=" + ids
			+ " styles=" + styles
			+ " region=" + region
			+ " spawns=" + spawns
			+ " messages=" + messages
			+ " constants=" + constants
			+ " gear=" + partial.claws + ":" + partial.platePieces() + "/3:"
			+ partial.ownedText() + ":" + partial.missingText()
			+ " finished=" + complete.platePieces() + "/3:" + complete.ownedText()
			+ ":" + complete.missingText()
			+ " merge=" + merge
			+ " alive=" + alive + ":" + state
			+ " weaken=" + weaken + ":" + down + ":" + again
			+ " regain=" + regain + ":" + active
			+ " flash=" + flash
			+ " switch=" + switchStyle
			+ " groupB=" + groupB
			+ " drain=" + draining + ":" + drainText + ":" + drainedOnce + ":" + normalText
			+ " low=" + low + ":" + lowText
			+ " rise=" + riseText
			+ " other=" + other
			+ " away=" + away
			+ " reset=" + reset;
	}
}
