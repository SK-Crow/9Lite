/*
 * 9Lite plugin list panel (not RuneLite code).
 *
 * Phase 3 step 5: lists the 9Lite plugins with enable toggles and opens each
 * plugin's settings. Replaced by RuneLite's PluginListPanel once it is vendored.
 */
package net.runelite.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.ImageIcon;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.lite.LitePluginManager;

public final class LitePluginListPanel extends PluginPanel {
	private static final String LIST = "list";
	private static final String SETTINGS = "settings";

	private final CardLayout cards = new CardLayout();
	private final JPanel settingsHolder = new JPanel(new BorderLayout());

	private final ConfigManager configManager;
	private final LitePluginManager pluginManager;

	public LitePluginListPanel(ConfigManager configManager, LitePluginManager pluginManager) {
		super();
		this.configManager = configManager;
		this.pluginManager = pluginManager;

		setLayout(cards);
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		// The list keeps its rows at their natural height with empty space below
		// them, as RuneLite's plugin list does, instead of the grid spreading
		// them over the whole sidebar.
		add(new NaturalHeightPanel(buildList()), LIST);
		add(settingsHolder, SETTINGS);
	}

	private JPanel buildList() {
		JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel title = new JLabel("Plugins");
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		list.add(title);

		for (LitePluginManager.PluginEntry entry : pluginManager.getEntries()) {
			list.add(buildRow(entry));
		}
		return list;
	}

	private JPanel buildRow(LitePluginManager.PluginEntry entry) {
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		JCheckBox toggle = new JCheckBox();
		toggle.setOpaque(false);
		toggle.setSelected(pluginManager.isEnabled(entry));
		toggle.addActionListener(event -> pluginManager.setEnabled(entry, toggle.isSelected()));

		JLabel name = new JLabel("<html><b>" + entry.getName() + "</b><br>"
			+ "<font color='#a0a0a0'>" + entry.getDescription() + "</font></html>");
		name.setForeground(Color.WHITE);
		name.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		name.setToolTipText("Open " + entry.getName() + " settings");
		name.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				openSettings(entry);
			}
		});

		JLabel open = new JLabel(">", SwingConstants.CENTER);
		open.setForeground(Color.WHITE);
		open.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		open.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				openSettings(entry);
			}
		});

		// The plugin's own icon, so the list carries the same colour as
		// RuneLite's sidebar buttons.
		JLabel icon = new JLabel(new ImageIcon(entry.getIcon()));
		icon.setToolTipText(entry.getName());

		JPanel west = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		west.setOpaque(false);
		west.add(toggle);
		west.add(icon);

		// Clicking anywhere on the row opens the settings, not only the name or
		// the arrow: that is what a user aims at, and it is what RuneLite's
		// plugin list does with its gear button.
		MouseAdapter openOnClick = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				openSettings(entry);
			}
		};
		row.addMouseListener(openOnClick);
		west.addMouseListener(openOnClick);
		icon.addMouseListener(openOnClick);

		row.add(west, BorderLayout.WEST);
		row.add(name, BorderLayout.CENTER);
		row.add(open, BorderLayout.EAST);
		return row;
	}

	private void openSettings(LitePluginManager.PluginEntry entry) {
		settingsHolder.removeAll();

		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);
		JLabel back = new JLabel("< Back");
		back.setForeground(Color.WHITE);
		back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		back.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				showCard(LIST);
			}
		});
		header.add(back, BorderLayout.NORTH);

		// Not a wrapped panel: this card lives inside the list panel's own scroll
		// pane, and a second scrollbar would clip the settings at 225 px.
		LiteConfigPanel settings = new LiteConfigPanel(configManager, entry.getConfigClass(), entry.getName(), false);
		header.add(settings, BorderLayout.CENTER);
		settingsHolder.add(header, BorderLayout.CENTER);
		settingsHolder.revalidate();
		showCard(SETTINGS);
	}

	/**
	 * Shows one of the two cards at its first line. The card layout reports the
	 * taller card's height as its preferred height, so the sidebar can still be
	 * scrolled after switching; without this, opening a short settings page while
	 * the list was scrolled to the bottom showed the empty space below it.
	 */
	private void showCard(String card) {
		cards.show(this, card);
		if (getScrollPane() != null) {
			getScrollPane().getVerticalScrollBar().setValue(0);
		}
	}
}
