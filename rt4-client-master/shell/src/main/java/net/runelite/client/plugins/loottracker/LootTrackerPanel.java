/*
 * 9Lite loot tracker panel (not RuneLite code).
 *
 * Same shape as RuneLite's LootTrackerPanel: an overall box with the session's
 * value and number of loots, and one box per record listing the items with
 * their quantities and values, newest first. RuneLite shows an item icon and the
 * NPC name per record; this client has no drop source and no item sprite in the
 * shell, so a record is titled with its time and the rows are text.
 */
package net.runelite.client.plugins.loottracker;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

public final class LootTrackerPanel extends PluginPanel {
	/** Records drawn at once; the rest stay in the plugin, so a long session stays smooth. */
	private static final int VISIBLE_RECORDS = 50;

	private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss");

	private final JLabel overallValue = new JLabel();
	private final JLabel overallCount = new JLabel();
	private final JPanel overallPanel = new JPanel();
	private final JPanel recordPanel = new JPanel();
	private final PluginErrorPanel errorPanel = new PluginErrorPanel();

	private final LootTrackerPlugin plugin;

	LootTrackerPanel(LootTrackerPlugin plugin) {
		super();
		this.plugin = plugin;

		setBorder(new EmptyBorder(6, 6, 6, 6));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());

		final JPanel layoutPanel = new JPanel();
		layoutPanel.setLayout(new BoxLayout(layoutPanel, BoxLayout.Y_AXIS));
		layoutPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(layoutPanel, BorderLayout.NORTH);

		overallPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		overallPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallPanel.setLayout(new BorderLayout());
		overallPanel.setVisible(false);

		final JMenuItem reset = new JMenuItem("Reset");
		reset.addActionListener(e -> plugin.reset());
		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(reset);
		overallPanel.setComponentPopupMenu(popupMenu);

		final JPanel overallInfo = new JPanel();
		overallInfo.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallInfo.setLayout(new java.awt.GridLayout(2, 1));
		overallInfo.setBorder(new EmptyBorder(0, 10, 0, 0));

		overallValue.setFont(FontManager.getRunescapeSmallFont());
		overallCount.setFont(FontManager.getRunescapeSmallFont());
		overallInfo.add(overallValue);
		overallInfo.add(overallCount);

		// The icon column keeps the text lined up with RuneLite's box, which has
		// the item sprite there.
		final JLabel spacer = new JLabel();
		spacer.setPreferredSize(new Dimension(35, 35));
		spacer.setHorizontalAlignment(SwingConstants.CENTER);

		overallPanel.add(spacer, BorderLayout.WEST);
		overallPanel.add(overallInfo, BorderLayout.CENTER);

		recordPanel.setLayout(new BoxLayout(recordPanel, BoxLayout.Y_AXIS));
		recordPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		layoutPanel.add(overallPanel);
		layoutPanel.add(recordPanel);

		errorPanel.setContent("Loot Tracker", "You have not picked anything up yet.");
		add(errorPanel, BorderLayout.CENTER);

		refresh();
	}

	@Override
	public void onActivate() {
		refresh();
	}

	/** Re-reads the plugin state. Safe to call from the tick thread. */
	public void refresh() {
		SwingUtilities.invokeLater(this::rebuild);
	}

	private void rebuild() {
		final List<LootRecord> records = plugin.getRecords();
		final boolean empty = records.isEmpty();
		// Both directions are unconditional: a rebuild can arrive before the panel
		// is first shown, when the flags still say nothing has changed.
		overallPanel.setVisible(!empty);
		if (empty) {
			if (errorPanel.getParent() != this) {
				add(errorPanel, BorderLayout.CENTER);
			}
		} else if (errorPanel.getParent() == this) {
			remove(errorPanel);
		}

		overallValue.setText(valueLabel("Value: ", plugin.getTotalValue()));
		overallCount.setText(valueLabel("Loots: ", plugin.getLootCount()));

		final int shown = Math.min(records.size(), VISIBLE_RECORDS);
		recordPanel.removeAll();
		for (int i = 0; i < shown; i++) {
			recordPanel.add(recordBox(records.get(i)));
		}
		if (records.size() > shown) {
			final JLabel more = new JLabel("and " + (records.size() - shown) + " older");
			more.setFont(FontManager.getRunescapeSmallFont());
			more.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			more.setBorder(new EmptyBorder(2, 4, 2, 4));
			recordPanel.add(more);
		}
		recordPanel.revalidate();
		recordPanel.repaint();
		revalidate();
		repaint();
	}

	private JPanel recordBox(LootRecord record) {
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(6, 8, 6, 8));

		final JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		final JLabel title = new JLabel("Loot " + TIME.format(new Date(record.getTimeMillis())));
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		final JLabel value = new JLabel(String.format("%,d gp", record.getTotalValue()));
		value.setFont(FontManager.getRunescapeSmallFont());
		value.setForeground(ColorScheme.PROGRESS_COMPLETE_COLOR);

		header.add(title, BorderLayout.WEST);
		header.add(value, BorderLayout.EAST);
		box.add(header);

		for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
			final String name = LootTrackerPlugin.itemName(entry.getKey());
			final int itemValue = net.runelite.client.item.ItemPrices.highAlchemy(entry.getKey())
				* entry.getValue();
			// Plain text rather than HTML: an HTML label's preferred width is
			// measured before the panel width is known and used to clip the row.
			final JLabel row = new JLabel(entry.getValue() + " x "
				+ (name == null ? "item " + entry.getKey() : name)
				+ " (" + String.format("%,d", itemValue) + " gp)");
			row.setFont(FontManager.getRunescapeSmallFont());
			row.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			row.setBorder(new EmptyBorder(1, 0, 0, 0));
			box.add(row);
		}
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		return box;
	}

	private static String valueLabel(String prefix, int value) {
		return "<html><font color=#a0a0a0>" + prefix + "</font><font color=#ffffff>"
			+ String.format("%,d", value) + "</font></html>";
	}
}
