/*
 * 9Lite Barrows plugin (not RuneLite code).
 *
 * RuneLite's Barrows plugin shows the brothers killed and a reward estimate.
 * This reads 2009scape's varp 453 directly: bits 0-5 are the six brothers,
 * bit 16 is the chest opened and bits 17+ are the separate kill count. The
 * overlay appears while a run is active (varp is non-zero); the sidebar panel
 * always lists the state. Remaining brothers in the scene can be marked.
 */
package net.runelite.client.plugins.barrows;

import java.awt.Color;
import java.util.Locale;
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
import rt4.NpcList;
import rt4.PlayerList;
import rt4.SceneGraph;

@PluginDescriptor(
	name = "Barrows",
	description = "Track the Barrows brothers, chest and item chance, and highlight remaining brothers",
	tags = {"barrows", "minigame", "brothers", "tracker", "overlay"},
	configName = BarrowsConfig.GROUP
)
public final class BarrowsPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color DONE_COLOR = new Color(0x00C000);
	private static final Color MAGIC_COLOR = new Color(0, 128, 255);
	private static final Color RANGED_COLOR = new Color(0, 200, 0);
	private static final Color MELEE_COLOR = new Color(255, 64, 64);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final BarrowsPanel panel = new BarrowsPanel();
	private int lastVarp = -1;

	public BarrowsPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		lastVarp = -1;
		overlayLayer.addPainter(this);
		panel.refresh();
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		lastVarp = -1;
		panel.refresh();
	}

	public BarrowsPanel getPanel() {
		return panel;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final int varp = BarrowsData.activeVarp();
		if (varp != lastVarp) {
			lastVarp = varp;
			panel.refresh();
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final int varp = BarrowsData.activeVarp();
		final BarrowsConfig config = configManager.getConfig(BarrowsConfig.class);
		if (config.showMounds() || config.showProtectionPrayers()) {
			for (int i = 0; i < BarrowsData.BROTHER_NAMES.length; i++) {
				final int sceneX = BarrowsData.MOUND_X[i] - Camera.originX;
				final int sceneY = BarrowsData.MOUND_Y[i] - Camera.originY;
				if (sceneX < 0 || sceneY < 0 || sceneX >= SceneGraph.SIZE || sceneY >= SceneGraph.SIZE) {
					continue;
				}
				final Color color = moundColor(i);
				if (config.showMounds()) {
					final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 40);
					graphics.drawTile(sceneX, sceneY, color, 2, fill);
				}
				if (config.showProtectionPrayers()) {
					final int[] point = graphics.projectTile(sceneX, sceneY, 0);
					if (point != null) {
						final String label = BarrowsData.BROTHER_NAMES[i] + " - " + BarrowsData.protectionPrayer(i);
						graphics.drawStringCentred(label, point[0], point[1] - 12, color, true);
					}
				}
			}
		}
		if (config.highlightBrothers()) {
			final Color color = config.highlightColor();
			final Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), 40);
			for (int i = 0; i < NpcList.npcs.length; i++) {
				final rt4.Npc npc = NpcList.npcs[i];
				if (npc == null || npc.type == null) {
					continue;
				}
				final int brother = BarrowsData.brotherIndexForNpc(npc.type.id);
				if (brother < 0 || BarrowsData.isBrotherKilled(varp, brother)) {
					continue;
				}
				graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, 2, fill);
			}
		}
		if (!config.showOverlay() || varp == 0) {
			return;
		}
		final int killed = BarrowsData.brothersKilled(varp);
		final String title = "Barrows: " + killed + "/6 brothers";
		final String chest = "Chest: " + (BarrowsData.isChestOpened(varp) ? "Opened" : "Closed");
		final double chance = BarrowsData.itemChance(killed) * 100.0;
		final String chanceLine = killed > 0
			? String.format(Locale.US, "Item chance: %.1f%%", chance) : "Item chance: 0.0%";
		final int lineHeight = graphics.textHeight() + 2;
		int width = Math.max(graphics.textWidth(title), graphics.textWidth(chest));
		width = Math.max(width, graphics.textWidth(chanceLine)) + PANEL_PADDING * 2;
		final int height = PANEL_PADDING * 2 + lineHeight * 3;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(title, x + PANEL_PADDING, lineY, TITLE_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(chest, x + PANEL_PADDING, lineY, TEXT_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(chanceLine, x + PANEL_PADDING, lineY, VALUE_COLOR);
	}

	/** Ahrim is Magic (blue), Karil is Ranged (green) and the rest are Melee (red). */
	private static Color moundColor(int index) {
		switch (BarrowsData.PROTECTION_PRAYERS[index]) {
			case "Magic":
				return MAGIC_COLOR;
			case "Ranged":
				return RANGED_COLOR;
			default:
				return MELEE_COLOR;
		}
	}
}
