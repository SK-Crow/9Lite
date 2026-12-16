/*
 * 9Lite Barrows panel (not RuneLite code).
 *
 * Reads varp 453 each second and lists the six brothers, the chest and the
 * Barrows item chance from 2009scape's own reward formula.
 */
package net.runelite.client.plugins.barrows;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Locale;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public final class BarrowsPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color DONE_COLOR = new Color(0x00C000);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private final JPanel list = new JPanel();

	public BarrowsPanel() {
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

	/** Rebuilds the panel from varp 453. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		list.removeAll();
		final int varp = BarrowsData.activeVarp();
		final int killed = BarrowsData.brothersKilled(varp);

		list.add(header("Brothers"));
		for (int i = 0; i < BarrowsData.BROTHER_NAMES.length; i++) {
			final boolean done = BarrowsData.isBrotherKilled(varp, i);
			list.add(box(BarrowsData.BROTHER_NAMES[i], done ? "Killed" : "Alive",
				done ? DONE_COLOR : TEXT_COLOR));
		}
		list.add(header("Chest"));
		list.add(box("Chest", BarrowsData.isChestOpened(varp) ? "Opened" : "Closed",
			BarrowsData.isChestOpened(varp) ? VALUE_COLOR : TEXT_COLOR));
		list.add(box("Kill count", String.valueOf(BarrowsData.killCount(varp)), VALUE_COLOR));

		list.add(header("Reward chance"));
		if (killed > 0) {
			final double chance = BarrowsData.itemChance(killed) * 100.0;
			list.add(box("Barrows item", String.format(Locale.US, "%.1f%%", chance), VALUE_COLOR));
			final String detail = (killed + 1) + " rolls at 1/" + BarrowsData.rollRate(killed);
			list.add(note(detail + " for at least one item."));
		} else {
			list.add(box("Barrows item", "0.0%", MUTED_COLOR));
			list.add(note("Kill a brother to roll for a Barrows item."));
		}
		list.revalidate();
		list.repaint();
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
