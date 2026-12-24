/*
 * 9Lite plugin list panel (not RuneLite code).
 *
 * The shape of RuneLite's plugin list, drawn here instead of vendoring
 * RuneLite's PluginListPanel, which pulls in the plugin hub, account profiles
 * and the injected OSRS client:
 *
 *  - a search box at the top with RuneLite's magnifier, filtering as you type by
 *    plugin name, description, config name and the descriptor's tags;
 *  - one 20-pixel row per plugin: its icon, the name in white with the
 *    description as a tooltip, the configuration gear, and RuneLite's on/off
 *    switch (green with the knob right when the plugin is on).
 *
 * Clicking a row (or its gear) opens that plugin's settings, replacing the list
 * with the settings card and a "< Back" line, as before.
 */
package net.runelite.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.lite.LitePluginManager;
import net.runelite.client.util.SwingUtil;

public final class LitePluginListPanel extends PluginPanel {
	private static final String LIST = "list";
	private static final String SETTINGS = "settings";
	/** RuneLite's row height in the plugin list. */
	private static final int ROW_HEIGHT = 20;

	private final java.awt.CardLayout cards = new java.awt.CardLayout();
	private final JPanel settingsHolder = new JPanel(new BorderLayout());

	private final ConfigManager configManager;
	private final LitePluginManager pluginManager;

	private final JTextField search = new JTextField();
	/** The rows, rebuilt whenever the search text changes. */
	private final JPanel rows = new JPanel(new DynamicGridLayout(0, 1, 0, 2));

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
		JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 4));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel title = new JLabel("Plugins");
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		list.add(title);
		list.add(buildSearchField());

		rows.setBackground(ColorScheme.DARK_GRAY_COLOR);
		list.add(rows);

		fillRows();
		return list;
	}

	/** The search box: RuneLite's magnifier inside the field's left edge. */
	private JPanel buildSearchField() {
		JPanel field = new JPanel(new BorderLayout());
		field.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		JLabel lens = new JLabel(new ImageIcon(LiteIcons.SEARCH));
		lens.setBorder(new EmptyBorder(0, 6, 0, 5));
		field.add(lens, BorderLayout.WEST);

		SearchFields.installClearKey(search);
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setForeground(Color.WHITE);
		search.setCaretColor(Color.WHITE);
		search.setBorder(new EmptyBorder(5, 0, 5, 6));
		search.setToolTipText("Search plugins by name, description or tag");
		search.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent event) {
				fillRows();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {
				fillRows();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {
				fillRows();
			}
		});
		field.add(search, BorderLayout.CENTER);
		return field;
	}

	/** Rebuilds the visible rows for the current search text. */
	private void fillRows() {
		rows.removeAll();
		String query = search.getText().trim().toLowerCase(Locale.ROOT);
		int shown = 0;
		for (LitePluginManager.PluginEntry entry : ordered()) {
			if (!matches(entry, query)) {
				continue;
			}
			rows.add(buildRow(entry));
			shown++;
		}
		if (shown == 0 && !query.isEmpty()) {
			JLabel none = new JLabel("No plugins match.");
			none.setForeground(new Color(0xA0A0A0));
			none.setBorder(new EmptyBorder(4, 4, 4, 4));
			rows.add(none);
		}
		rows.revalidate();
		rows.repaint();
	}

	/**
	 * The rows in the order they are shown: alphabetical by the name the row
	 * displays, case-insensitively and independent of the machine's locale, so
	 * the list does not depend on the order the plugins happen to be registered
	 * in. The sort is stable, so two plugins with the same name keep their
	 * registration order, and it is applied on every rebuild - a search, or a
	 * row being rebuilt after a plugin is switched on or off - so the list never
	 * falls back to registration order.
	 */
	private List<LitePluginManager.PluginEntry> ordered() {
		final List<LitePluginManager.PluginEntry> entries = new ArrayList<>(pluginManager.getEntries());
		entries.sort(Comparator.comparing(
			entry -> entry.getName() == null ? "" : entry.getName(),
			String.CASE_INSENSITIVE_ORDER));
		return entries;
	}

	/**
	 * Whether a plugin matches the search text, by the same keys RuneLite
	 * searches on. Every whitespace-separated word has to occur somewhere in
	 * the name, description, id or tags, so a query like "respawn timers"
	 * finds Boss Timers, Woodcutting and Mining without needing the words to
	 * be adjacent in one field.
	 */
	private static boolean matches(LitePluginManager.PluginEntry entry, String query) {
		if (query.isEmpty()) {
			return true;
		}
		final StringBuilder haystack = new StringBuilder();
		haystack.append(entry.getName() == null ? "" : entry.getName()).append(' ')
			.append(entry.getDescription() == null ? "" : entry.getDescription()).append(' ')
			.append(entry.getId() == null ? "" : entry.getId());
		for (String tag : entry.getTags()) {
			haystack.append(' ').append(tag == null ? "" : tag);
		}
		final String text = haystack.toString().toLowerCase(Locale.ROOT);
		for (String word : query.split("\\s+")) {
			if (!word.isEmpty() && !text.contains(word)) {
				return false;
			}
		}
		return true;
	}

	private JPanel buildRow(LitePluginManager.PluginEntry entry) {
		// RuneLite's rows are 20 pixels tall. The width is left to the label: a
		// preferred width of 0 made the grid give the column no space at all and
		// the whole list drew blank.
		JPanel row = new JPanel(new BorderLayout(4, 0)) {
			@Override
			public Dimension getPreferredSize() {
				return new Dimension(super.getPreferredSize().width, ROW_HEIGHT);
			}
		};
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(1, 5, 1, 5));

		JLabel name = new JLabel(entry.getName());
		name.setForeground(Color.WHITE);
		name.setToolTipText(descriptionTooltip(entry));

		// RuneLite's row: the configuration gear (only when the plugin has
		// settings) and the on/off switch.
		JPanel buttons = new JPanel(new BorderLayout(4, 0));
		buttons.setOpaque(false);

		if (!entry.getConfigClasses().isEmpty()) {
			JLabel gear = new JLabel(new ImageIcon(LiteIcons.CONFIG));
			gear.setToolTipText("Edit plugin configuration");
			gear.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			gear.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent event) {
					openSettings(entry);
				}
			});
			buttons.add(gear, BorderLayout.WEST);
		}
		buttons.add(buildToggle(entry), BorderLayout.EAST);

		// Clicking anywhere on the row opens the settings: that is what a user
		// aims at, and RuneLite's list opens settings from its gear.
		MouseAdapter openOnClick = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				openSettings(entry);
			}
		};
		row.addMouseListener(openOnClick);
		name.addMouseListener(openOnClick);

		row.add(name, BorderLayout.CENTER);
		row.add(buttons, BorderLayout.EAST);
		return row;
	}

	/** The on/off switch, with RuneLite's tooltip wording. */
	private JToggleButton buildToggle(LitePluginManager.PluginEntry entry) {
		JToggleButton toggle = new JToggleButton(new ImageIcon(LiteIcons.TOGGLE_OFF));
		toggle.setSelectedIcon(new ImageIcon(LiteIcons.TOGGLE_ON));
		toggle.setSelected(pluginManager.isEnabled(entry));
		toggle.setToolTipText(toggle.isSelected() ? "Disable plugin" : "Enable plugin");
		toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		toggle.setPreferredSize(new Dimension(30, 13));
		SwingUtil.removeButtonDecorations(toggle);
		// The look-and-feel still paints a button background behind the switch,
		// which showed as a pale blue halo around it.
		toggle.setOpaque(false);
		toggle.setContentAreaFilled(false);
		toggle.setBorder(new EmptyBorder(0, 0, 0, 0));
		toggle.setFocusable(false);
		toggle.setRolloverEnabled(false);
		toggle.addItemListener(event ->
			toggle.setToolTipText(event.getStateChange() == ItemEvent.SELECTED ? "Disable plugin" : "Enable plugin"));
		toggle.addActionListener(event -> pluginManager.setEnabled(entry, toggle.isSelected()));
		return toggle;
	}

	private static String descriptionTooltip(LitePluginManager.PluginEntry entry) {
		String description = entry.getDescription();
		if (description == null || description.isEmpty()) {
			return entry.getName();
		}
		return "<html>" + entry.getName() + ":<br>" + description + "</html>";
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
		LiteConfigPanel settings = new LiteConfigPanel(configManager, entry.getConfigClasses(), entry.getName(), false);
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
