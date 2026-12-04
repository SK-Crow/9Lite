/*
 * 9Lite status bars (not RuneLite code).
 *
 * RuneLite's StatusBarsPlugin draws the hitpoints, prayer and run energy bars
 * round the minimap. This client already draws its own orb-less interface, so
 * the same numbers go in a small panel in the game view instead: hitpoints and
 * prayer as current/base, run energy as a percentage, each coloured by how full
 * it is, the way RuneLite colours its bars.
 *
 * The figures come from where the client keeps them: the boosted and base
 * levels in PlayerSkillXpTable, and Player.runEnergy, which the run energy
 * packet writes.
 */
package net.runelite.client.plugins.statusbars;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;

@PluginDescriptor(
	name = "Status Bars",
	description = "Shows hitpoints, prayer and run energy in the game view",
	tags = {"overlay", "hitpoints", "prayer", "run", "energy"},
	configName = "statusbars"
)
public final class StatusBarsPlugin extends Plugin implements OverlayPainter {
	/** Skill ids in the client's own tables. */
	private static final int HITPOINTS = 3;
	private static final int PRAYER = 5;

	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color GOOD = new Color(0, 200, 80);
	private static final Color MEDIUM = new Color(230, 190, 0);
	private static final Color LOW = new Color(220, 50, 50);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	public StatusBarsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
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
		if (PlayerList.self == null) {
			return;
		}
		final StatusBarsConfig config = configManager.getConfig(StatusBarsConfig.class);
		final String[] labels = new String[3];
		final String[] values = new String[3];
		final Color[] colours = new Color[3];
		int lines = 0;

		if (config.showHitpoints()) {
			final int current = PlayerSkillXpTable.boostedLevels[HITPOINTS];
			final int base = PlayerSkillXpTable.baseLevels[HITPOINTS];
			labels[lines] = "Hitpoints";
			values[lines] = current + "/" + base;
			colours[lines] = levelColour(current, base);
			lines++;
		}
		if (config.showPrayer()) {
			final int current = PlayerSkillXpTable.boostedLevels[PRAYER];
			final int base = PlayerSkillXpTable.baseLevels[PRAYER];
			if (base > 0) {
				labels[lines] = "Prayer";
				values[lines] = current + "/" + base;
				colours[lines] = levelColour(current, base);
				lines++;
			}
		}
		if (config.showRunEnergy()) {
			labels[lines] = "Run energy";
			values[lines] = Player.runEnergy + "%";
			colours[lines] = levelColour(Player.runEnergy, 100);
			lines++;
		}
		if (lines == 0) {
			return;
		}

		final int lineHeight = graphics.textHeight() + 2;
		int width = 0;
		for (int i = 0; i < lines; i++) {
			width = Math.max(width, graphics.textWidth(labels[i]) + graphics.textWidth(values[i]) + 12);
		}
		width += PANEL_PADDING * 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font draws a line with this y as its bottom, not its top: Font.render
		// does `baseY = y - lineHeight`. Passing y + padding therefore put the whole
		// block one line height above the panel, so the text bled out of the box. The
		// first line's bottom is a line height below the top padding, and the +1 lines
		// the glyphs up with the box the way CombatLevelPlugin does.
		int lineY = y + PANEL_PADDING + graphics.textHeight() + 1;
		for (int i = 0; i < lines; i++) {
			graphics.drawStringLeft(labels[i], x + PANEL_PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(values[i], x + width - PANEL_PADDING - graphics.textWidth(values[i]),
				lineY, colours[i]);
			lineY += lineHeight;
		}
	}

	/** Green above half, yellow above a fifth, red below that. */
	private static Color levelColour(int current, int base) {
		if (base <= 0) {
			return GOOD;
		}
		final int percent = current * 100 / base;
		return percent > 50 ? GOOD : percent > 20 ? MEDIUM : LOW;
	}
}
