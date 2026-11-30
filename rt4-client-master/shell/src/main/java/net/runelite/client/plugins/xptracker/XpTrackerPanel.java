/*
 * 9Lite XP tracker panel (not RuneLite code).
 *
 * Same shape as RuneLite's XpPanel: an overall "Gained / Per hour" box that
 * appears once experience is seen, one info box per skill that gained
 * experience, and the "You have not gained experience yet." error panel while
 * nothing is tracked. The boxes are added in the plugin's display order rather
 * than in RuneLite's drag-and-drop pane, which is not vendored.
 */
package net.runelite.client.plugins.xptracker;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

public final class XpTrackerPanel extends PluginPanel {
	private final Map<Skill, XpInfoBox> infoBoxes = new EnumMap<>(Skill.class);
	private final List<Skill> shown = new ArrayList<>();

	private final JLabel overallExpGained = new JLabel(XpInfoBox.htmlLabel("Gained: ", 0));
	private final JLabel overallExpHour = new JLabel(XpInfoBox.htmlLabel("Per hour: ", 0));

	private final JPanel overallPanel = new JPanel();
	private final JLabel overallIcon = new JLabel();
	private final JPanel infoBoxPanel = new JPanel();
	private final PluginErrorPanel errorPanel = new PluginErrorPanel();

	private final XpTrackerPlugin plugin;

	XpTrackerPanel(XpTrackerPlugin plugin) {
		super();
		this.plugin = plugin;

		setBorder(new EmptyBorder(6, 6, 6, 6));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());

		final JPanel layoutPanel = new JPanel();
		layoutPanel.setLayout(new BoxLayout(layoutPanel, BoxLayout.Y_AXIS));
		layoutPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(layoutPanel, BorderLayout.NORTH);

		overallPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		overallPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallPanel.setLayout(new BorderLayout());
		overallPanel.setVisible(false); // only shown once the session gains experience

		final JMenuItem resetAll = new JMenuItem("Reset All");
		resetAll.addActionListener(e -> plugin.reset());

		final JMenuItem resetPerHour = new JMenuItem("Reset All/hr");
		resetPerHour.addActionListener(e -> plugin.resetAllPerHour());

		final JMenuItem pauseAll = new JMenuItem("Pause All");
		pauseAll.addActionListener(e -> plugin.pauseAll(true));

		final JMenuItem unpauseAll = new JMenuItem("Unpause All");
		unpauseAll.addActionListener(e -> plugin.pauseAll(false));

		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(resetAll);
		popupMenu.add(resetPerHour);
		popupMenu.add(pauseAll);
		popupMenu.add(unpauseAll);
		overallPanel.setComponentPopupMenu(popupMenu);

		overallIcon.setPreferredSize(new Dimension(35, 35));
		overallIcon.setHorizontalAlignment(SwingConstants.CENTER);
		overallIcon.setVerticalAlignment(SwingConstants.CENTER);

		final JPanel overallInfo = new JPanel();
		overallInfo.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallInfo.setLayout(new java.awt.GridLayout(2, 1));
		overallInfo.setBorder(new EmptyBorder(0, 10, 0, 0));

		overallExpGained.setFont(FontManager.getRunescapeSmallFont());
		overallExpHour.setFont(FontManager.getRunescapeSmallFont());

		overallInfo.add(overallExpGained);
		overallInfo.add(overallExpHour);

		overallPanel.add(overallIcon, BorderLayout.WEST);
		overallPanel.add(overallInfo, BorderLayout.CENTER);

		infoBoxPanel.setLayout(new BoxLayout(infoBoxPanel, BoxLayout.Y_AXIS));
		infoBoxPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		layoutPanel.add(overallPanel);
		layoutPanel.add(infoBoxPanel);

		errorPanel.setContent("Exp trackers", "You have not gained experience yet.");
		add(errorPanel, BorderLayout.CENTER);

		refresh();
	}

	/**
	 * The sidebar switched back to this panel: re-read the plugin state, so the
	 * panel shows the session as it is now rather than as it was last painted.
	 */
	@Override
	public void onActivate() {
		refresh();
	}

	/** Re-reads the plugin state. Safe to call from the tick thread. */
	public void refresh() {
		SwingUtilities.invokeLater(this::rebuild);
	}

	/** The skills the panel is showing, in display order (for the headless test). */
	public List<Skill> getShownSkills() {
		return new ArrayList<>(shown);
	}

	private void rebuild() {
		final XpTrackerConfig config = plugin.getConfig();

		final List<Skill> visible = new ArrayList<>();
		for (Skill skill : plugin.getOrder()) {
			if (plugin.isTouched(skill)) {
				visible.add(skill);
			}
		}

		if (!visible.equals(shown)) {
			infoBoxPanel.removeAll();
			for (Skill skill : visible) {
				infoBoxPanel.add(infoBoxes.computeIfAbsent(skill, s -> new XpInfoBox(plugin, config, s)));
			}
			shown.clear();
			shown.addAll(visible);
			infoBoxPanel.revalidate();
		}

		for (Skill skill : visible) {
			infoBoxes.get(skill).update(plugin.getSnapshot(skill), plugin.isPaused(skill));
		}

		if (overallIcon.getIcon() == null) {
			overallIcon.setIcon(SkillIcons.getOverall());
		}

		final XpSnapshotSingle total = plugin.getTotalSnapshot();
		if (total.getXpGainedInSession() > 0 && !overallPanel.isVisible()) {
			overallPanel.setVisible(true);
			remove(errorPanel);
		} else if (total.getXpGainedInSession() == 0 && overallPanel.isVisible()) {
			overallPanel.setVisible(false);
			add(errorPanel, BorderLayout.CENTER);
		}

		overallExpGained.setText(XpInfoBox.htmlLabel("Gained: ", total.getXpGainedInSession()));
		overallExpHour.setText(XpInfoBox.htmlLabel("Per hour: ", total.getXpPerHour()));

		revalidate();
		repaint();
	}
}
