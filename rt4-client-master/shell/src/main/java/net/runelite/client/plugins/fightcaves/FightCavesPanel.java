/*
 * 9Lite Fight Caves panel (not RuneLite code).
 */
package net.runelite.client.plugins.fightcaves;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.StableListPanel;

public final class FightCavesPanel extends PluginPanel {
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private final FightCavesPlugin plugin;
	private final StableListPanel list = new StableListPanel();
	private final JLabel empty = new JLabel("Not in the Fight Caves.");

	public FightCavesPanel(FightCavesPlugin plugin) {
		this.plugin = plugin;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);
		empty.setForeground(MUTED_COLOR);
		empty.setFont(FontManager.getRunescapeSmallFont());
		empty.setBorder(new EmptyBorder(10, 10, 10, 10));
		add(list, BorderLayout.CENTER);
		refresh();
	}

	/** Rebuilds the wave rows from the plugin's current tracked state. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		list.beginRefresh();
		if (!plugin.isActive()) {
			list.add(empty);
		} else {
			list.add(header("Fight Caves"));
			list.add(box("Rotation", plugin.getCurrentWave() < 1 ? "Starting"
				: "Wave " + plugin.getCurrentWave() + " / " + FightCavesData.TOTAL_WAVES,
				VALUE_COLOR));
			list.add(box("Current wave", plugin.getCurrentSummary(), TEXT_COLOR));
			list.add(box("Remaining", plugin.getRemainingSummary(), TEXT_COLOR));
			if (plugin.getCurrentWave() < FightCavesData.TOTAL_WAVES) {
				list.add(box("Next wave", plugin.getNextSummary(), MUTED_COLOR));
			}
		}
		list.endRefresh();
	}

	private static JPanel header(String text) {
		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(8, 4, 2, 4));
		final JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(TITLE_COLOR);
		holder.add(label, BorderLayout.WEST);
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		return holder;
	}

	private static JPanel box(String title, String value, Color valueColor) {
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));
		final JLabel titleLabel = new JLabel(title);
		titleLabel.setFont(FontManager.getRunescapeSmallFont());
		titleLabel.setForeground(MUTED_COLOR);
		final JLabel valueLabel = new JLabel(value);
		valueLabel.setFont(FontManager.getRunescapeSmallFont());
		valueLabel.setForeground(valueColor);
		box.add(titleLabel);
		box.add(valueLabel);
		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}
}
