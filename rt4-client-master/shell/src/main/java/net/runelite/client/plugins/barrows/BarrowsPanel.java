/*
 * 9Lite Barrows panel (not RuneLite code).
 *
 * Reads varp 453 each second and lists the six brothers, the chest and the
 * Barrows item chance from 2009scape's own reward formula.
 *
 * The labels are built once and only their text and colours change, so the
 * panel does not rebuild or re-layout its rows on every tick.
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
	private final JLabel[] brotherStatus = new JLabel[BarrowsData.BROTHER_NAMES.length];
	private final JLabel chestStatus = createValueLabel();
	private final JLabel killCount = createValueLabel();
	private final JLabel itemChance = createValueLabel();
	private final JLabel rewardNote = new JLabel();
	private int lastVarp = Integer.MIN_VALUE;

	public BarrowsPanel() {
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		buildRows();
		add(list, BorderLayout.CENTER);
		refresh();

		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	private void buildRows() {
		list.add(header("Brothers"));
		for (int i = 0; i < BarrowsData.BROTHER_NAMES.length; i++) {
			brotherStatus[i] = createValueLabel();
			list.add(box(BarrowsData.BROTHER_NAMES[i] + " (" + BarrowsData.MOUND_X[i] + ", "
				+ BarrowsData.MOUND_Y[i] + ")", brotherStatus[i]));
		}
		list.add(header("Chest"));
		list.add(box("Chest", chestStatus));
		list.add(box("Kill count", killCount));

		list.add(header("Reward chance"));
		list.add(box("Barrows item", itemChance));
		rewardNote.setFont(FontManager.getRunescapeSmallFont());
		rewardNote.setForeground(MUTED_COLOR);
		rewardNote.setBorder(new EmptyBorder(4, 6, 4, 6));
		rewardNote.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
		list.add(rewardNote);
	}

	/** Updates the panel from varp 453 without rebuilding its components. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		final int varp = BarrowsData.activeVarp();
		if (varp == lastVarp) {
			return;
		}
		lastVarp = varp;
		final int killed = BarrowsData.brothersKilled(varp);

		for (int i = 0; i < brotherStatus.length; i++) {
			final boolean done = BarrowsData.isBrotherKilled(varp, i);
			brotherStatus[i].setText((done ? "Killed" : "Alive") + " - " + BarrowsData.protectionPrayer(i));
			brotherStatus[i].setForeground(done ? DONE_COLOR : TEXT_COLOR);
		}
		final boolean opened = BarrowsData.isChestOpened(varp);
		chestStatus.setText(opened ? "Opened" : "Closed");
		chestStatus.setForeground(opened ? VALUE_COLOR : TEXT_COLOR);
		killCount.setText(String.valueOf(BarrowsData.killCount(varp)));

		if (killed > 0) {
			final double chance = BarrowsData.itemChance(killed) * 100.0;
			itemChance.setText(String.format(Locale.US, "%.1f%%", chance));
			itemChance.setForeground(VALUE_COLOR);
			final String detail = (killed + 1) + " rolls at 1/" + BarrowsData.rollRate(killed);
			rewardNote.setText("<html>" + detail + " for at least one item.</html>");
		} else {
			itemChance.setText("0.0%");
			itemChance.setForeground(MUTED_COLOR);
			rewardNote.setText("<html>Kill a brother to roll for a Barrows item.</html>");
		}
		list.revalidate();
		list.repaint();
	}

	private static JLabel createValueLabel() {
		final JLabel label = new JLabel();
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(TEXT_COLOR);
		return label;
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

	private static JPanel box(String title, JLabel valueLabel) {
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel titleLabel = new JLabel(title);
		titleLabel.setFont(FontManager.getRunescapeSmallFont());
		titleLabel.setForeground(MUTED_COLOR);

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
