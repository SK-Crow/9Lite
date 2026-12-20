/*
 * 9Lite Slayer panel (not RuneLite code).
 *
 * The task and remaining count come from varp 2502, so they survive a relogin.
 * Points, streak and total tasks are not in a varp; 2009scape only prints them
 * in the task-completion chat lines, so the panel shows them once those lines
 * have been seen in this session.
 */
package net.runelite.client.plugins.slayer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.StableListPanel;

public final class SlayerPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private final ConfigManager configManager;
	private final SlayerPlugin plugin;
	private final StableListPanel list = new StableListPanel();
	private final JLabel empty = new JLabel("No Slayer task.");

	public SlayerPanel(ConfigManager configManager, SlayerPlugin plugin) {
		this.configManager = configManager;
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

		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	/** Rebuilds the task lines from the current varp and the session chat state. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		list.beginRefresh();
		final int varp = SlayerData.activeVarp();
		final int remaining = SlayerData.decodeRemaining(varp);
		final SlayerData.Task task = remaining > 0
			? SlayerData.forOrdinal(SlayerData.decodeOrdinal(varp)) : null;
		if (remaining <= 0 || task == null) {
			list.add(empty);
		} else {
			list.add(header("Slayer task"));
			list.add(box(task.name, "Remaining: " + remaining, TEXT_COLOR));
			if (!SlayerData.canEarnPoints(varp)) {
				list.add(note("Points are not yet enabled for this account."));
			}
			list.add(header("Progress"));
			list.add(box("Points", plugin.getPointsText(), VALUE_COLOR));
			list.add(box("Task streak", plugin.getStreakText(), VALUE_COLOR));
			list.add(box("Tasks completed", plugin.getCompletedText(), VALUE_COLOR));
			if (plugin.getPoints() == null || plugin.getStreak() == null || plugin.getCompleted() == null) {
				list.add(note("Completion chat lines fill in the counters."));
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

	private static JLabel note(String text) {
		final JLabel label = new JLabel("<html>" + text + "</html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(MUTED_COLOR);
		label.setBorder(new EmptyBorder(4, 6, 4, 6));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
		return label;
	}
}
