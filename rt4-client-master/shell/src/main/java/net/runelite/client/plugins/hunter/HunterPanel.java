/*
 * 9Lite Hunter panel (not RuneLite code).
 *
 * Lists the traps the plugin has seen spawn near the player, with the state the
 * server's scenery id shows and the time left before the trap collapses.
 */
package net.runelite.client.plugins.hunter;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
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

public final class HunterPanel extends PluginPanel {
	private static final int REFRESH_MS = 500;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color CAUGHT_COLOR = new Color(0x00C000);
	private static final Color FAILED_COLOR = new Color(0xFF4040);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);

	private final HunterPlugin plugin;
	private final StableListPanel list = new StableListPanel();
	private final JLabel empty = new JLabel("No traps nearby.");

	public HunterPanel(HunterPlugin plugin) {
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

	/** Rebuilds the trap list from the plugin's live maps. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		final List<HunterTraps.Snapshot> traps = plugin.snapshot();
		list.beginRefresh();
		if (traps.isEmpty()) {
			list.add(empty);
		} else {
			list.add(header("Hunter traps"));
			for (HunterTraps.Snapshot trap : traps) {
				final Color color = colorFor(trap.state);
				list.add(box(trap.name, trap.state.label + "  " + trap.time, color));
			}
		}
		list.endRefresh();
	}

	private static Color colorFor(HunterTraps.State state) {
		switch (state) {
			case CAUGHT:
				return CAUGHT_COLOR;
			case FAILED:
				return FAILED_COLOR;
			case CATCHING:
				return TITLE_COLOR;
			default:
				return VALUE_COLOR;
		}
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
