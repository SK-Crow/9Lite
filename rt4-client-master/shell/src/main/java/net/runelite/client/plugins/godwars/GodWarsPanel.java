/*
 * 9Lite God Wars panel (not RuneLite code).
 */
package net.runelite.client.plugins.godwars;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.StableListPanel;

public final class GodWarsPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final GodWarsPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public GodWarsPanel(GodWarsPlugin plugin) {
		this.plugin = plugin;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(list, BorderLayout.CENTER);
		refresh();

		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	/** Rebuilds the panel from the plugin's tracked state. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		list.beginRefresh();
		list.add(header("God Wars Dungeon"));
		if (!plugin.isInside()) {
			list.add(note("Not in the God Wars Dungeon."));
		} else {
			list.add(header("Kill counts"));
			for (GodWarsData.Faction faction : GodWarsData.Faction.values()) {
				final int count = plugin.getKillCount(faction);
				final String value = count < 0 ? "-"
					: count >= GodWarsData.MAX_KILL_COUNT ? "Max" : Integer.toString(count);
				list.add(box(faction.displayName, value, count < 0 ? MUTED_COLOR : VALUE_COLOR));
			}
			list.add(header("Bosses"));
			for (GodWarsData.Faction faction : GodWarsData.Faction.values()) {
				final boolean alive = plugin.isBossAlive(faction);
				list.add(box(faction.bossName, plugin.getBossStatus(faction),
					alive ? VALUE_COLOR : MUTED_COLOR));
				list.add(note("Room: " + plugin.getRoomStatus(faction)));
			}
		}

		list.add(header("Protection"));
		for (GodWarsData.Faction faction : GodWarsData.Faction.values()) {
			final int count = plugin.getProtection(faction);
			list.add(box(faction.displayName, count == 0 ? "None" : Integer.toString(count),
				count == 0 ? MUTED_COLOR : VALUE_COLOR));
		}
		list.add(note("Wear a god item to stop that faction attacking."));

		list.add(header("Altar"));
		final String altar = plugin.getAltarStatus();
		list.add(box("Altar recharge", altar,
			"Ready".equals(altar) ? VALUE_COLOR : WARN_COLOR));
		list.add(note("The altar recharges once every 10 minutes."));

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

	private static JLabel note(String text) {
		final JLabel label = new JLabel("<html>" + text + "</html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(MUTED_COLOR);
		label.setBorder(new EmptyBorder(4, 6, 4, 6));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
		return label;
	}
}
