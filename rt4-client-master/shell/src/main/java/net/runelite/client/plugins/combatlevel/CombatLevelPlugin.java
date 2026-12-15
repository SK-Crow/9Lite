/*
 * 9Lite combat level (not RuneLite code).
 *
 * RuneLite's CombatLevelPlugin puts the player's combat level in the toolbar and
 * shows a hovered NPC's level beside it. This client draws its own toolbar, so
 * both numbers go in a small panel at the bottom right of the game view: your
 * own level from the local player, and the level of the NPC under the cursor,
 * read from the menu entry the client has already built for it.
 *
 * The NPC is only taken when the top menu entry is an NPC action, so standing
 * on a tile with an item, an object and an NPC around does not report the wrong
 * creature.
 */
package net.runelite.client.plugins.combatlevel;

import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.MiniMenu;
import rt4.Node;
import rt4.Npc;
import rt4.NpcList;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;

@PluginDescriptor(
	name = "Combat Level",
	description = "Shows your combat level and the level of the NPC under the cursor",
	tags = {"overlay", "combat", "level"},
	configName = "combatlevel"
)
public final class CombatLevelPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color LEVELS_HEADER_COLOR = new Color(0xFF981F);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int TOOLTIP_GAP = 4;
	/**
	 * Height of the game's bottom tab strip. The scene viewport runs to the
	 * bottom of the canvas and the strip is drawn over it, so anything anchored
	 * to the viewport's bottom edge - this panel used to sit at y = canvasHeight
	 * - 30 in a 940 pixel canvas - is hidden behind the tabs.
	 */
	private static final int TAB_STRIP_HEIGHT = 60;
	private static final DecimalFormat PRECISE_FORMAT = new DecimalFormat("#.###");
	/** RuneLite's wilderness level widget: interface 381, component 1. */
	private static final int WILDERNESS_LEVEL_INTERFACE = 381;
	private static final int WILDERNESS_LEVEL_CHILD = 1;
	private static final int MIN_COMBAT_LEVEL = 3;
	private static final Pattern WILDERNESS_LEVEL_PATTERN = Pattern.compile("^Level: (\\d+)$");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	public CombatLevelPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		// Before the first scene is drawn the viewport is empty; anchoring to it
		// put the panel at negative coordinates.
		if (PlayerList.self == null || Camera.viewportWidth <= 0 || Camera.viewportHeight <= 0) {
			return;
		}
		final CombatLevelConfig config = configManager.getConfig(CombatLevelConfig.class);
		final String own = ownCombatLevelText(PlayerList.self, config.showPreciseCombatLevel());
		final String target = config.showTarget() ? hoveredNpcLevel() : null;
		final String range = config.wildernessAttackLevelRange()
			? wildernessAttackRange(PlayerList.self.combatLevel) : null;
		if (target == null && range == null && !config.showOwn()) {
			return;
		}

		final List<String> lines = new ArrayList<>();
		lines.add(own);
		if (target != null) {
			lines.add(target);
		}
		if (range != null) {
			lines.add(range);
		}
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines.size();
		final int x = Camera.viewportX + Camera.viewportWidth - PANEL_MARGIN - width;
		// Bottom right, so it does not join the top-left column the other panels
		// stack in: asking PanelLayout for a slot there pushed this box up by the
		// height of every panel above it, and left a gap in their column.
		final int y = Camera.viewportY + Camera.viewportHeight - TAB_STRIP_HEIGHT - PANEL_MARGIN - height;

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font's y is the bottom of the line, so the padding alone put the
		// text above the box it was meant to sit in.
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		for (String line : lines) {
			graphics.drawStringCentred(line, x + width / 2, lineY, TEXT_COLOR);
			lineY += lineHeight;
		}

		if (config.showLevelsUntil() && PlayerList.self.combatLevel != Experience.MAX_COMBAT_LEVEL
			&& graphics.getMouseX() >= x && graphics.getMouseX() < x + width
			&& graphics.getMouseY() >= y && graphics.getMouseY() < y + height) {
			drawLevelsUntil(graphics, x + width, y);
		}
	}

	/** RuneLite's hover breakdown, drawn above the combat level panel. */
	private static void drawLevelsUntil(OverlayGraphics graphics, int right, int panelTop) {
		final int[] levels = PlayerSkillXpTable.baseLevels;
		final List<String> lines = levelsUntilLines(
			levels[Skill.ATTACK.ordinal()], levels[Skill.STRENGTH.ordinal()],
			levels[Skill.DEFENCE.ordinal()], levels[Skill.HITPOINTS.ordinal()],
			levels[Skill.MAGIC.ordinal()], levels[Skill.RANGED.ordinal()],
			levels[Skill.PRAYER.ordinal()]);
		if (lines.isEmpty()) {
			return;
		}
		final List<String> all = new ArrayList<>();
		all.add("Next combat level:");
		all.addAll(lines);
		int width = 0;
		for (String line : all) {
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * all.size();
		final int x = right - width;
		final int y = panelTop - TOOLTIP_GAP - height;
		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		for (int i = 0; i < all.size(); i++) {
			graphics.drawStringLeft(all.get(i), x + PANEL_PADDING, lineY,
				i == 0 ? LEVELS_HEADER_COLOR : TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	/** RuneLite's next-level lines, or none when every combat skill is at its limit. */
	static List<String> levelsUntilLines(int attack, int strength, int defence, int hitpoints,
		int magic, int ranged, int prayer) {
		final List<String> lines = new ArrayList<>();
		if (attack <= 0 || strength <= 0 || defence <= 0 || hitpoints <= 0
			|| magic <= 0 || ranged <= 0 || prayer <= 0) {
			return lines;
		}
		if (attack + strength < Experience.MAX_REAL_LEVEL * 2) {
			lines.add(Experience.getNextCombatLevelMelee(attack, strength, defence, hitpoints,
				magic, ranged, prayer) + " Attack/Strength");
		}
		if (hitpoints + defence < Experience.MAX_REAL_LEVEL * 2) {
			lines.add(Experience.getNextCombatLevelHpDef(attack, strength, defence, hitpoints,
				magic, ranged, prayer) + " Defence/Hitpoints");
		}
		if (ranged < Experience.MAX_REAL_LEVEL) {
			lines.add(Experience.getNextCombatLevelRange(attack, strength, defence, hitpoints,
				magic, ranged, prayer) + " Ranged");
		}
		if (magic < Experience.MAX_REAL_LEVEL) {
			lines.add(Experience.getNextCombatLevelMagic(attack, strength, defence, hitpoints,
				magic, ranged, prayer) + " Magic");
		}
		if (prayer < Experience.MAX_REAL_LEVEL) {
			lines.add(Experience.getNextCombatLevelPrayer(attack, strength, defence, hitpoints,
				magic, ranged, prayer) + " Prayer");
		}
		return lines;
	}

	/** RuneLite's precise combat level, falling back to the server's whole number before skills load. */
	static String ownCombatLevelText(rt4.Player self, boolean precise) {
		if (!precise) {
			return "Combat level: " + self.combatLevel;
		}
		final int[] levels = PlayerSkillXpTable.baseLevels;
		final int attack = levels[Skill.ATTACK.ordinal()];
		final int strength = levels[Skill.STRENGTH.ordinal()];
		final int defence = levels[Skill.DEFENCE.ordinal()];
		final int hitpoints = levels[Skill.HITPOINTS.ordinal()];
		final int magic = levels[Skill.MAGIC.ordinal()];
		final int ranged = levels[Skill.RANGED.ordinal()];
		final int prayer = levels[Skill.PRAYER.ordinal()];
		if (attack <= 0 || strength <= 0 || defence <= 0 || hitpoints <= 0
			|| magic <= 0 || ranged <= 0 || prayer <= 0) {
			return "Combat level: " + self.combatLevel;
		}
		final double preciseLevel = Experience.getCombatLevelPrecise(attack, strength, defence, hitpoints,
			magic, ranged, prayer);
		return "Combat level: " + PRECISE_FORMAT.format(preciseLevel);
	}

	/** RuneLite's wilderness attack range, or null when not in the wilderness. */
	static String wildernessAttackRange(int combatLevel) {
		final int wildernessLevel = wildernessLevel();
		if (wildernessLevel <= 0) {
			return null;
		}
		return "Attack range: " + combatAttackRange(combatLevel, wildernessLevel);
	}

	/** RuneLite's min-max range for a combat level and wilderness level. */
	static String combatAttackRange(int combatLevel, int wildernessLevel) {
		return Math.max(MIN_COMBAT_LEVEL, combatLevel - wildernessLevel) + "-"
			+ Math.min(Experience.MAX_COMBAT_LEVEL, combatLevel + wildernessLevel);
	}

	/** The server's wilderness level from the open wilderness overlay, or 0. */
	static int wildernessLevel() {
		boolean open = false;
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer && ((ComponentPointer) node).interfaceId == WILDERNESS_LEVEL_INTERFACE) {
				open = true;
				break;
			}
		}
		final Component component = InterfaceList.getComponent(
			(WILDERNESS_LEVEL_INTERFACE << 16) | WILDERNESS_LEVEL_CHILD);
		if (!open || component == null || component.text == null) {
			return 0;
		}
		final Matcher matcher = WILDERNESS_LEVEL_PATTERN.matcher(component.text.toString());
		return matcher.matches() ? Integer.parseInt(matcher.group(1)) : 0;
	}

	/** The combat level of the NPC the top menu entry belongs to, or null. */
	private static String hoveredNpcLevel() {
		final int top = MiniMenu.size - 1;
		if (top < 0) {
			return null;
		}
		final int action = MiniMenu.actions[top];
		final int code = action >= 2000 ? action - 2000 : action;
		if (code != MiniMenu.NPC_ACTION_1 && code != MiniMenu.NPC_ACTION_2 && code != MiniMenu.NPC_ACTION_3
			&& code != MiniMenu.NPC_ACTION_4 && code != MiniMenu.NPC_ACTION_5) {
			return null;
		}
		final int index = (int) MiniMenu.keys[top];
		if (index < 0 || index >= NpcList.npcs.length) {
			return null;
		}
		final Npc npc = NpcList.npcs[index];
		if (npc == null || npc.type == null) {
			return null;
		}
		return "Target level: " + npc.type.combatLevel;
	}
}
