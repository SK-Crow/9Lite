/*
 * 9Lite grouped tracker panel (not RuneLite code).
 */
package net.runelite.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;

/**
 * One sidebar panel that switches between several plugin panels with a dropdown.
 *
 * The selected id is saved in the config store so the same entry is shown when
 * the sidebar is reopened or the client restarts.
 */
public final class TrackerGroupPanel extends PluginPanel {
	private static final Color TITLE_COLOR = new Color(255, 187, 0);

	/** One selectable tracker. */
	public static final class Option {
		private final String id;
		private final String name;
		private final PluginPanel panel;

		public Option(String id, String name, PluginPanel panel) {
			this.id = id;
			this.name = name;
			this.panel = panel;
		}
	}

	private static final class Choice {
		private final String id;
		private final String name;

		private Choice(String id, String name) {
			this.id = id;
			this.name = name;
		}

		@Override
		public String toString() {
			return name;
		}
	}

	private final ConfigManager configManager;
	private final String configGroup;
	private final String configKey;
	private final JComboBox<Choice> selector = new JComboBox<>();
	private final JPanel cards = new JPanel(new CardLayout());
	private final Map<String, Choice> choices = new LinkedHashMap<>();
	private final Map<String, PluginPanel> panels = new LinkedHashMap<>();
	private String selectedId;

	public TrackerGroupPanel(ConfigManager configManager, String configGroup, String configKey,
		String title, List<Option> options) {
		super(false);
		this.configManager = configManager;
		this.configGroup = configGroup;
		this.configKey = configKey;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		final JPanel top = new JPanel(new BorderLayout(0, 4));
		top.setBackground(ColorScheme.DARK_GRAY_COLOR);
		top.setBorder(new EmptyBorder(8, 8, 6, 8));

		final JLabel heading = new JLabel(title);
		heading.setFont(FontManager.getRunescapeBoldFont());
		heading.setForeground(TITLE_COLOR);
		top.add(heading, BorderLayout.NORTH);

		selector.setFont(FontManager.getRunescapeSmallFont());
		selector.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		selector.setForeground(Color.WHITE);
		selector.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		selector.setToolTipText("Select what to track");
		top.add(selector, BorderLayout.CENTER);

		cards.setBackground(ColorScheme.DARK_GRAY_COLOR);

		for (Option option : options) {
			final Choice choice = new Choice(option.id, option.name);
			choices.put(option.id, choice);
			panels.put(option.id, option.panel);
			selector.addItem(choice);
			cards.add(option.panel.getWrappedPanel(), option.id);
		}

		final String stored = configManager == null ? null
			: configManager.getConfiguration(configGroup, configKey);
		Choice initial = choices.get(stored);
		if (initial == null && !options.isEmpty()) {
			initial = choices.get(options.get(0).id);
		}
		if (initial != null) {
			selectedId = initial.id;
			selector.setSelectedItem(initial);
			((CardLayout) cards.getLayout()).show(cards, selectedId);
		}

		selector.addActionListener(event -> {
			final Choice choice = (Choice) selector.getSelectedItem();
			if (choice == null) {
				return;
			}
			if (!choice.id.equals(selectedId)) {
				selectedId = choice.id;
				((CardLayout) cards.getLayout()).show(cards, selectedId);
			}
			if (configManager != null) {
				configManager.setConfiguration(configGroup, configKey, selectedId);
			}
		});

		add(top, BorderLayout.NORTH);
		add(cards, BorderLayout.CENTER);
	}

	/** The dropdown labels, in the order they are shown. */
	public List<String> getChoiceNames() {
		final List<String> names = new ArrayList<>();
		for (Choice choice : choices.values()) {
			names.add(choice.name);
		}
		return names;
	}

	public String getSelectedId() {
		return selectedId;
	}

	public String getSelectedName() {
		final Choice choice = choices.get(selectedId);
		return choice == null ? null : choice.name;
	}

	public PluginPanel getSelectedPanel() {
		return panels.get(selectedId);
	}

	/** Selects one tracker by id, on the Swing event thread. */
	public void select(String id) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> select(id));
			return;
		}
		final Choice choice = choices.get(id);
		if (choice != null) {
			selector.setSelectedItem(choice);
		}
	}
}
