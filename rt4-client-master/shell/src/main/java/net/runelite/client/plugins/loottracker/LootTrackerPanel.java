/*
 * 9Lite loot tracker panel (not RuneLite code).
 *
 * Same shape as RuneLite's LootTrackerPanel: an overall box with the session's
 * value, number of loots and number of kills, and one box per record headed by
 * the NPC the loot came from, each row showing the item's own icon, how many
 * were taken, its name and its value, newest first.
 *
 * <p>The icons are RuneLite's look and RT4's picture: the image is the item's
 * inventory sprite, drawn by {@link net.runelite.client.item.ItemIcons} on the
 * client thread and read here. A row whose icon has not been drawn yet is
 * still listed, just without a picture, so the panel never blocks on the
 * renderer.</p>
 */
package net.runelite.client.plugins.loottracker;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.item.ItemIcons;
import net.runelite.client.item.ItemPrices;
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
	private final JLabel overallKills = new JLabel();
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
		overallInfo.setLayout(new java.awt.GridLayout(3, 1));
		overallInfo.setBorder(new EmptyBorder(0, 10, 0, 0));

		overallValue.setFont(FontManager.getRunescapeSmallFont());
		overallCount.setFont(FontManager.getRunescapeSmallFont());
		overallKills.setFont(FontManager.getRunescapeSmallFont());
		overallInfo.add(overallValue);
		overallInfo.add(overallCount);
		overallInfo.add(overallKills);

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
		overallKills.setText(valueLabel("Kills: ", plugin.getKillCount()));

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

		// RuneLite titles a record with the NPC it came from; the time moves to
		// the line under it, and a pickup with no kill behind it keeps "Loot".
		final JLabel title = new JLabel(record.getSource() == null ? "Loot" : record.getSource());
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		final JLabel value = new JLabel(String.format("%,d gp", record.getTotalValue()));
		value.setFont(FontManager.getRunescapeSmallFont());
		value.setForeground(ColorScheme.PROGRESS_COMPLETE_COLOR);

		header.add(title, BorderLayout.WEST);
		header.add(value, BorderLayout.EAST);
		box.add(header);

		final JLabel time = new JLabel(TIME.format(new Date(record.getTimeMillis())));
		time.setFont(FontManager.getRunescapeSmallFont());
		time.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
		time.setBorder(new EmptyBorder(0, 0, 2, 0));
		box.add(time);

		for (Map.Entry<Integer, Integer> entry : record.getItems().entrySet()) {
			box.add(itemRow(entry.getKey(), entry.getValue()));
		}
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		return box;
	}

	/**
	 * One item of a record: its inventory sprite, then "3 x Coins (6 gp)". The
	 * picture is RuneLite's row layout; the sprite is the same one the game draws
	 * in the backpack, so the panel needs no icon sheet of its own.
	 */
	private static JPanel itemRow(int itemId, int quantity) {
		final JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		final BufferedImage icon = ItemIcons.get(itemId);
		if (icon != null) {
			final JLabel iconLabel = new JLabel(new ImageIcon(icon));
			iconLabel.setBorder(new EmptyBorder(0, 0, 0, 4));
			row.add(iconLabel, BorderLayout.WEST);
		}

		final String name = LootTrackerPlugin.itemName(itemId);
		final int itemValue = ItemPrices.value(itemId) * quantity;
		// Plain text rather than HTML: an HTML label's preferred width is
		// measured before the panel width is known and used to clip the row.
		final JLabel text = new JLabel(quantity + " x "
			+ (name == null ? "item " + itemId : name)
			+ " (" + String.format("%,d", itemValue) + " gp)");
		text.setFont(FontManager.getRunescapeSmallFont());
		text.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		row.add(text, BorderLayout.CENTER);
		return row;
	}

	private static String valueLabel(String prefix, int value) {
		return "<html><font color=#a0a0a0>" + prefix + "</font><font color=#ffffff>"
			+ String.format("%,d", value) + "</font></html>";
	}
}
