/*
 * 9Lite Corporeal Beast panel (not RuneLite code).
 */
package net.runelite.client.plugins.corporeal;

import java.awt.BorderLayout;
import java.awt.Color;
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

public final class CorporealPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final CorporealPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public CorporealPanel(CorporealPlugin plugin) {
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
		list.add(header("Corporeal Beast"));
		final long now = System.currentTimeMillis();
		final String status = plugin.getBossStatus(now);
		if (plugin.isInside()) {
			list.add(box("Corporeal Beast", status, "Alive".equals(status) ? VALUE_COLOR
				: "Away".equals(status) ? MUTED_COLOR : WARN_COLOR));
			if (plugin.isStompWarning()) {
				list.add(box("Stomp", "Move out of the Beast!", WARN_COLOR));
			}
			if (plugin.isDarkCoreActive()) {
				list.add(box("Dark energy core", "Active", WARN_COLOR));
			}
			list.add(note("The Beast halves melee and ranged damage that is not from a spear or hasta."));
		} else if (plugin.isRespawnTimerRunning(now)) {
			list.add(box("Respawn", status, WARN_COLOR));
		} else {
			list.add(note("Not in the Corporeal Beast lair."));
		}

		list.add(header("Spirit shields"));
		final Map<CorporealData.SpiritShield, CorporealData.ShieldPieces> pieces =
			CorporealData.allPieces(plugin.readOwnedItems());
		for (CorporealData.SpiritShield shield : CorporealData.SpiritShield.values()) {
			final CorporealData.ShieldPieces state = pieces.get(shield);
			final String value = "Pieces " + state.ownedCount() + "/3";
			list.add(box(shield.displayName, value, state.ownedCount() == 3 ? VALUE_COLOR : MUTED_COLOR));
			list.add(note("Owned: " + state.ownedText() + ". Missing: " + state.missingText() + "."));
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
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
		return label;
	}
}
