/*
 * 9Lite Mage Training Arena panel (not RuneLite code).
 */
package net.runelite.client.plugins.magetraining;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Map;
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

public final class MageTrainingPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);
	private static final Color TEXT_COLOR = Color.WHITE;

	private final MageTrainingPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public MageTrainingPanel(MageTrainingPlugin plugin) {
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
		list.add(header("Mage Training Arena"));
		list.add(box("Activity", plugin.getActivityStatus(),
			plugin.isInRoom() ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Room", plugin.getRoomName(), plugin.isInRoom() ? VALUE_COLOR : MUTED_COLOR));

		list.add(header("Pizazz points"));
		for (MageTrainingData.Room room : MageTrainingData.Room.values()) {
			final int value = plugin.getPoints(room.index);
			list.add(box(room.displayName, MageTrainingData.formatPoints(value),
				value >= 0 ? VALUE_COLOR : MUTED_COLOR));
		}
		list.add(note("Points load from room overlays, the Rewards Guardian shop or the Progress Hat.", 48));

		final Map<Integer, Integer> owned = plugin.readOwnedItems();
		final MageTrainingData.Reward next = MageTrainingData.nextReward(owned, plugin.copyPoints());
		list.add(header("Next reward"));
		if (next == null) {
			list.add(box("Rewards", "All target rewards owned", VALUE_COLOR));
		} else {
			final boolean ready = next.ready(plugin.copyPoints());
			list.add(box("Reward", next.displayName, ready ? VALUE_COLOR : TEXT_COLOR));
			list.add(box("Progress", plugin.getProgressText(next),
				ready ? VALUE_COLOR : TEXT_COLOR));
			for (MageTrainingData.Room room : MageTrainingData.Room.values()) {
				final int points = plugin.getPoints(room.index);
				final int cost = next.cost[room.index];
				final String value = MageTrainingData.formatPoints(points) + " / "
					+ MageTrainingData.formatPoints(cost);
				list.add(box(room.shortName, value,
					points >= cost ? VALUE_COLOR : points >= 0 ? TEXT_COLOR : MUTED_COLOR));
			}
		}

		list.add(header("Reward gear"));
		final MageTrainingData.RewardsGear gear = MageTrainingData.gearFor(owned);
		list.add(box("Infinity robes", gear.infinityCount() + " / 5",
			gear.hasInfinitySet() ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Infinity hat", gear.hat ? "Owned" : "None",
			gear.hat ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Infinity top", gear.top ? "Owned" : "None",
			gear.top ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Infinity bottoms", gear.bottoms ? "Owned" : "None",
			gear.bottoms ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Infinity gloves", gear.gloves ? "Owned" : "None",
			gear.gloves ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Infinity boots", gear.boots ? "Owned" : "None",
			gear.boots ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Master wand", gear.masterWand ? "Owned" : "None",
			gear.masterWand ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Mage's book", gear.mageBook ? "Owned" : "None",
			gear.mageBook ? VALUE_COLOR : MUTED_COLOR));
		list.add(note("Counts backpack, bank and worn equipment.", 36));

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
		holder.setAlignmentX(Component.LEFT_ALIGNMENT);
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
		holder.setAlignmentX(Component.LEFT_ALIGNMENT);
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	private static JLabel note(String text, int height) {
		final JLabel label = new JLabel("<html>" + text + "</html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(MUTED_COLOR);
		label.setHorizontalAlignment(JLabel.LEFT);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setBorder(new EmptyBorder(4, 6, 4, 6));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		return label;
	}
}
