/*
 * 9Lite Warriors' Guild panel (not RuneLite code).
 */
package net.runelite.client.plugins.warriorsguild;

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

public final class WarriorsGuildPanel extends PluginPanel {
	private static final int REFRESH_MS = 1000;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color VALUE_COLOR = new Color(170, 255, 170);
	private static final Color WARN_COLOR = new Color(255, 120, 120);

	private final WarriorsGuildPlugin plugin;
	private final StableListPanel list = new StableListPanel();

	public WarriorsGuildPanel(WarriorsGuildPlugin plugin) {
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
		list.add(header("Warriors' Guild"));
		list.add(box("Area", plugin.getAreaName(),
			plugin.getArea() == WarriorsGuildData.Area.AWAY ? MUTED_COLOR : VALUE_COLOR));

		list.add(header("Tokens"));
		list.add(box("Carried tokens", WarriorsGuildData.formatNumber(plugin.getCarriedTokens()), VALUE_COLOR));
		list.add(box("Bank tokens", WarriorsGuildData.formatNumber(plugin.getBankTokens()), VALUE_COLOR));
		list.add(box("Unclaimed tokens", plugin.getUnclaimedText(),
			plugin.getUnclaimedTokens() >= 0 ? VALUE_COLOR : MUTED_COLOR));
		list.add(box("Total tokens", plugin.getTotalTokensText(), VALUE_COLOR));
		final int carried = plugin.getCarriedTokens();
		final boolean canEnter = carried >= WarriorsGuildData.CYCLOPES_ENTRY_TOKENS;
		list.add(box("Cyclopes entry",
			canEnter ? "Ready" : "Need " + (WarriorsGuildData.CYCLOPES_ENTRY_TOKENS - carried) + " more",
			canEnter ? VALUE_COLOR : WARN_COLOR));
		list.add(note("Cyclopes cost 10 tokens to enter and 10 tokens each minute. "
			+ "Unclaimed tokens load from the claim dialogue.", 42));

		list.add(header("Animated armour"));
		final WarriorsGuildData.ArmourSet current = plugin.getCurrentWave();
		list.add(box("Current animated",
			current == null ? "None" : current.displayName + " (" + current.hitpoints + " HP)",
			current == null ? MUTED_COLOR : VALUE_COLOR));
		final WarriorsGuildData.ArmourSet next = plugin.getNextWave();
		list.add(box("Next wave",
			next == null ? "None ready" : next.tierName + " (" + next.tokenReward + " tokens)",
			next == null ? MUTED_COLOR : VALUE_COLOR));
		for (WarriorsGuildData.ArmourSet set : WarriorsGuildData.ArmourSet.values()) {
			final boolean ready = plugin.isWaveReady(set.ordinal());
			final int pieces = plugin.getWavePieceCount(set.ordinal());
			list.add(box(set.tierName + " wave",
				plugin.getWaveStatus(set),
				ready ? VALUE_COLOR : pieces > 0 ? Color.WHITE : MUTED_COLOR));
		}
		list.add(note("Next wave is the first complete set in your backpack, in Bronze to Rune order. "
			+ "The animator checks the backpack only.", 42));

		list.add(header("Defenders"));
		list.add(box("Defenders owned", plugin.getDefenderCount() + " / 7",
			plugin.getDefenderCount() == 7 ? VALUE_COLOR : Color.WHITE));
		list.add(box("Next defender drop", plugin.getNextDefenderText(),
			plugin.getDefenderCount() == 7 ? VALUE_COLOR : Color.WHITE));
		for (WarriorsGuildData.Defender defender : WarriorsGuildData.Defender.values()) {
			final boolean owned = plugin.ownsDefender(defender.ordinal());
			list.add(box(defender.displayName, owned ? "Owned" : "None",
				owned ? VALUE_COLOR : MUTED_COLOR));
		}
		list.add(note("Owned counts backpack, bank and worn equipment. "
			+ "Drops use a carried defender in the backpack or shield hand, not the bank.", 48));
		list.add(note("2009scape has Bronze to Rune defenders; it has no dragon defender item.", 36));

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
