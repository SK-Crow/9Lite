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
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.MiniMenu;
import rt4.Npc;
import rt4.NpcList;
import rt4.PlayerList;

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
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	/**
	 * Height of the game's bottom tab strip. The scene viewport runs to the
	 * bottom of the canvas and the strip is drawn over it, so anything anchored
	 * to the viewport's bottom edge - this panel used to sit at y = canvasHeight
	 * - 30 in a 940 pixel canvas - is hidden behind the tabs.
	 */
	private static final int TAB_STRIP_HEIGHT = 60;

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
		final String own = "Combat level: " + PlayerList.self.combatLevel;
		final String target = configManager.getConfig(CombatLevelConfig.class).showTarget()
			? hoveredNpcLevel() : null;
		if (target == null && !configManager.getConfig(CombatLevelConfig.class).showOwn()) {
			return;
		}

		final String[] lines = target == null ? new String[]{own} : new String[]{own, target};
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines.length;
		final int x = Camera.viewportX + Camera.viewportWidth - PANEL_MARGIN - width;
		// Bottom right, so it does not join the top-left column the other panels
		// stack in: asking PanelLayout for a slot there pushed this box up by the
		// height of every panel above it, and left a gap in their column.
		final int y = Camera.viewportY + Camera.viewportHeight - TAB_STRIP_HEIGHT - PANEL_MARGIN - height;

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font draws a line with this y as its bottom, so the padding is
		// the distance from the box top to the top of the text, not its baseline:
		// passing y + padding put the line above the box it was meant to sit in.
		int lineY = y + PANEL_PADDING + graphics.textHeight() + 1;
		for (String line : lines) {
			graphics.drawStringCentred(line, x + width / 2, lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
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
