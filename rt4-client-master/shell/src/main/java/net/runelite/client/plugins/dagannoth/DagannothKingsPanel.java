/*
 * 9Lite Dagannoth Kings panel (not RuneLite code).
 */
package net.runelite.client.plugins.dagannoth;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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

public final class DagannothKingsPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final DagannothKingsPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public DagannothKingsPanel(DagannothKingsPlugin plugin) {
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
		list.add(header("Dagannoth Kings"));
		final long now = System.currentTimeMillis();
		if (plugin.isInside()) {
			final int alive = plugin.getAliveCount();
			list.add(box("Kings alive", alive + "/3", alive == 3 ? VALUE_COLOR : WARN_COLOR));
			for (DagannothKingsData.King king : DagannothKingsData.King.values()) {
				final String status = plugin.getKingStatus(king, now);
				final boolean isAlive = "Alive".equals(status);
				list.add(box(king.displayName, status, isAlive ? VALUE_COLOR : WARN_COLOR));
				list.add(note(king.attackStyle + " attack; weak to " + king.weakStyle + ".<br>"
					+ "Immune to " + king.immuneText() + ".<br>"
					+ plugin.getPositionText(king) + ".", 56));
			}
			list.add(note("Respawn delay: 60 ticks (36 s).", 24));
		} else {
			list.add(note("Not in the Dagannoth Kings lair (region 11589).", 36));
		}

		list.add(header("Dagannoth gear"));
		final DagannothKingsData.RingGear gear =
			DagannothKingsData.gearFor(plugin.readOwnedItems());
		list.add(gearBox("Berserker ring", gear.berserker));
		list.add(gearBox("Archers ring", gear.archers));
		list.add(gearBox("Seers ring", gear.seers));
		list.add(gearBox("Warrior ring", gear.warrior));
		list.add(gearBox("Dragon axe", gear.dragonAxe));
		list.add(note("Rings owned: " + gear.ownedRingsText() + ".<br>Missing: "
			+ gear.missingRingsText() + ".", 42));

		list.endRefresh();
	}

	private static JPanel gearBox(String title, boolean owned) {
		return box(title, owned ? "Owned" : "None", owned ? VALUE_COLOR : MUTED_COLOR);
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
