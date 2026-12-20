/*
 * 9Lite Pest Control panel (not RuneLite code).
 */
package net.runelite.client.plugins.pestcontrol;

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

public final class PestControlPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final PestControlPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public PestControlPanel(PestControlPlugin plugin) {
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
		list.add(header("Pest Control"));
		list.add(box("Activity", plugin.getActivityStatus(),
			plugin.isInside() ? VALUE_COLOR : MUTED_COLOR));
		if (plugin.isInside()) {
			list.add(box("Time left", plugin.getTimerText(), VALUE_COLOR));
			list.add(box("Portals remaining", plugin.getRemainingCount() + " / 4",
				plugin.getRemainingCount() > 0 ? VALUE_COLOR : WARN_COLOR));
		} else {
			list.add(note("Not in a Pest Control game.", 30));
		}

		list.add(header("Portals"));
		for (PestControlData.Portal portal : PestControlData.Portal.values()) {
			final int index = portal.index;
			final String status = plugin.getPortalStatusText(index);
			final Color color;
			if (!plugin.isPortalRemaining(index)) {
				color = MUTED_COLOR;
			} else if (plugin.getPortalHealth(index) <= 50 && plugin.getPortalHealth(index) >= 0) {
				color = WARN_COLOR;
			} else {
				color = VALUE_COLOR;
			}
			list.add(box(portal.displayName(), status, color));
		}

		list.add(header("Spinners"));
		final int spinners = plugin.getSpinnerCount();
		list.add(box("Spinner count", String.valueOf(spinners), spinners > 0 ? WARN_COLOR : VALUE_COLOR));
		list.add(note("Spinners heal portals while they live.", 30));

		list.add(header("Void Knight armour"));
		final PestControlData.VoidGear gear = PestControlData.gearFor(plugin.readOwnedItems());
		list.add(box("Armour set", gear.armourCount() + " / 4",
			gear.hasArmourSet() ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Top", gear.top ? "Owned" : "None", gear.top ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Robe", gear.robe ? "Owned" : "None", gear.robe ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Gloves", gear.gloves ? "Owned" : "None", gear.gloves ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Helm", gear.helm ? "Owned" : "None", gear.helm ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Mace", gear.mace ? "Owned" : "None", gear.mace ? VALUE_COLOR : MUTED_COLOR));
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
