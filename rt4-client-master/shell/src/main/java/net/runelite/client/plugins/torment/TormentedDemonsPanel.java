/*
 * 9Lite Tormented Demons panel (not RuneLite code).
 */
package net.runelite.client.plugins.torment;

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

public final class TormentedDemonsPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final TormentedDemonsPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public TormentedDemonsPanel(TormentedDemonsPlugin plugin) {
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
		list.add(header("Tormented Demons"));
		final long now = System.currentTimeMillis();
		if (plugin.isInside()) {
			final int demons = plugin.getDemonCount();
			list.add(box("Tormented demons", demons + " in the arena",
				demons > 0 ? VALUE_COLOR : MUTED_COLOR));
			if (plugin.getFocusNpcId() >= 0) {
				list.add(box("Protection prayer", plugin.getProtectionName(), WARN_COLOR));
				list.add(box("Attack style", plugin.getAttackName(), MUTED_COLOR));
				list.add(box("Fire shield", plugin.getShieldStatus(),
					"Down".equals(plugin.getShieldStatus()) ? VALUE_COLOR : WARN_COLOR));
			} else {
				list.add(note("No Tormented demon is in view."));
			}
			list.add(box("Prayer", plugin.getPrayerStatus(now),
				plugin.isPrayerLow() || plugin.isPrayerDraining(now) ? WARN_COLOR : VALUE_COLOR));
			list.add(note("Protection swaps at 31 damage."));
			list.add(note("Darklight or holy water drops shield for 60s."));
		} else {
			list.add(note("Not in the Tormented Demons arena (region 10329)."));
		}

		list.add(header("Dragon gear"));
		final TormentedDemonData.DragonGear gear =
			TormentedDemonData.gearFor(plugin.readOwnedItems());
		list.add(box("Dragon claws", gear.claws ? "Owned" : "None",
			gear.claws ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Dragon platebody", gear.platePieces() + "/3 pieces",
			gear.platePieces() == 3 ? VALUE_COLOR : MUTED_COLOR));
		list.add(note("Owned: " + gear.ownedText() + "<br>Missing: " + gear.missingText() + "."));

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
		label.setHorizontalAlignment(JLabel.LEFT);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setBorder(new EmptyBorder(4, 6, 4, 6));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		return label;
	}
}
