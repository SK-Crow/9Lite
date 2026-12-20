/*
 * 9Lite King Black Dragon / Mithril dragons panel (not RuneLite code).
 */
package net.runelite.client.plugins.kbdmithril;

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

public final class KbdMithrilPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private final KbdMithrilPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public KbdMithrilPanel(KbdMithrilPlugin plugin) {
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
		list.add(header("KBD / Mithril Dragons"));
		list.add(box("Area", plugin.getAreaName(),
			plugin.getArea() == KbdMithrilData.Area.AWAY ? MUTED_COLOR : VALUE_COLOR));

		list.add(header("Rare gear"));
		for (KbdMithrilData.Gear gear : KbdMithrilData.Gear.values()) {
			final boolean owned = plugin.getOwnedCount(gear) > 0;
			list.add(box(gear.displayName, plugin.getGearStatus(gear),
				owned ? VALUE_COLOR : MUTED_COLOR));
		}
		list.add(note("Owned counts the backpack, bank and worn equipment.", 26));

		list.add(header("Drop odds"));
		list.add(box("King Black Dragon - visage",
			KbdMithrilData.chanceText(KbdMithrilData.KBD_VISAGE_ONE_IN), Color.WHITE));
		list.add(box("Mithril dragon - visage",
			KbdMithrilData.chanceText(KbdMithrilData.MITHRIL_VISAGE_ONE_IN), Color.WHITE));
		list.add(box("Mithril dragon - full helm",
			KbdMithrilData.chanceText(KbdMithrilData.MITHRIL_FULL_HELM_ONE_IN), Color.WHITE));
		list.add(note("Main-table drop weights from 2009scape's drop table for "
			+ "NPC 50 and 5363. Mithril NPC 8424 has no drop table.", 42));

		list.add(header("In view"));
		list.add(box("King Black Dragon", plugin.getKbdStatus(),
			plugin.isKbdInView() ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Mithril dragons", plugin.getMithrilStatus(),
			plugin.getMithrilInView() > 0 ? VALUE_COLOR : MUTED_COLOR));
		list.add(note("Boss respawn timers are in Boss Timers. Drops are in Loot Tracker.", 26));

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
