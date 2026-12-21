/*
 * 9Lite XP tracker info box (not RuneLite code).
 *
 * Layout and behaviour follow RuneLite's XpInfoBox: a 35x35 skill icon beside a
 * 2x2 grid of stats, a skill-coloured progress bar underneath, click to collapse
 * to a compact bar, and a right-click menu to reset or pause the skill.
 */
package net.runelite.client.plugins.xptracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.SkillColor;
import net.runelite.client.ui.components.ProgressBar;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.QuantityFormatter;

final class XpInfoBox extends JPanel {
	static final DecimalFormat TWO_DECIMAL_FORMAT = new DecimalFormat("0.00");

	static {
		TWO_DECIMAL_FORMAT.setRoundingMode(RoundingMode.DOWN);
	}

	private static final String PROGRESS_BAR_TOOLTIP =
		"<html>%s Actions done<br/>"
			+ "%s Actions/hr<br/>"
			+ "%s %s</html>";
	/** For a combat skill one action is one kill, so the labels say kills. */
	private static final String PROGRESS_BAR_TOOLTIP_KILLS =
		"<html>%s Kills<br/>"
			+ "%s Kills/hr<br/>"
			+ "%s %s</html>";
	private static final String HTML_LABEL_TEMPLATE =
		"<html><body style='color:%s'>%s<span style='color:white'>%s</span></body></html>";

	private static final EmptyBorder DEFAULT_PROGRESS_WRAPPER_BORDER = new EmptyBorder(0, 7, 7, 7);
	private static final EmptyBorder COMPACT_PROGRESS_WRAPPER_BORDER = new EmptyBorder(5, 1, 5, 5);

	private final XpTrackerPlugin plugin;
	private final XpTrackerConfig config;
	private final Skill skill;

	private final JPanel container = new JPanel();
	private final JPanel headerPanel = new JPanel();
	private final JPanel statsPanel = new JPanel();
	private final JPanel progressWrapper = new JPanel();

	private final ProgressBar progressBar = new ProgressBar();
	private final JLabel headerSkillIcon = new JLabel();
	private final JLabel compactSkillIcon = new JLabel();

	private final JLabel topLeftStat = new JLabel();
	private final JLabel bottomLeftStat = new JLabel();
	private final JLabel topRightStat = new JLabel();
	private final JLabel bottomRightStat = new JLabel();

	private final JMenuItem pauseSkill = new JMenuItem("Pause");
	private final JMenuItem setGoal = new JMenuItem("Set level goal...");
	private final JMenuItem clearGoal = new JMenuItem("Clear level goal");
	private boolean paused;

	XpInfoBox(XpTrackerPlugin plugin, XpTrackerConfig config, Skill skill) {
		this.plugin = plugin;
		this.config = config;
		this.skill = skill;

		setLayout(new BorderLayout());
		setOpaque(false);
		setBorder(new EmptyBorder(5, 0, 0, 0));

		container.setLayout(new BorderLayout());
		container.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		final JMenuItem reset = new JMenuItem("Reset");
		reset.addActionListener(e -> plugin.resetSkill(skill));

		final JMenuItem resetOthers = new JMenuItem("Reset others");
		resetOthers.addActionListener(e -> plugin.resetOtherSkills(skill));

		final JMenuItem resetPerHour = new JMenuItem("Reset/hr");
		resetPerHour.addActionListener(e -> plugin.resetSkillPerHour(skill));

		pauseSkill.addActionListener(e -> plugin.pauseSkill(skill, !paused));

		// 9Lite (step 845): level goals are set here, in the XP tracker panel, not
		// in a game chatbox dialogue as RuneLite does it.
		setGoal.addActionListener(e -> promptGoal());
		clearGoal.addActionListener(e -> plugin.clearGoal(skill));

		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(setGoal);
		popupMenu.add(clearGoal);
		popupMenu.addSeparator();
		popupMenu.add(reset);
		popupMenu.add(resetOthers);
		popupMenu.add(resetPerHour);
		popupMenu.add(pauseSkill);
		popupMenu.addPopupMenuListener(new PopupMenuListener() {
			@Override
			public void popupMenuWillBecomeVisible(PopupMenuEvent popupMenuEvent) {
				pauseSkill.setText(paused ? "Unpause" : "Pause");
				final int goal = plugin.getGoalLevel(skill);
				clearGoal.setVisible(goal > 0);
				clearGoal.setText(goal > 0 ? "Clear level goal (Lvl. " + goal + ")" : "Clear level goal");
			}

			@Override
			public void popupMenuWillBecomeInvisible(PopupMenuEvent popupMenuEvent) {
			}

			@Override
			public void popupMenuCanceled(PopupMenuEvent popupMenuEvent) {
			}
		});

		headerPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		headerPanel.setLayout(new BorderLayout());

		// RuneLite uses no column gap, but its pixel font is narrower than the
		// platform font used here; without one the two columns touch.
		statsPanel.setLayout(new DynamicGridLayout(2, 2, 6, 0));
		statsPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		statsPanel.setBorder(new EmptyBorder(9, 2, 9, 2));

		topLeftStat.setFont(FontManager.getRunescapeSmallFont());
		bottomLeftStat.setFont(FontManager.getRunescapeSmallFont());
		topRightStat.setFont(FontManager.getRunescapeSmallFont());
		bottomRightStat.setFont(FontManager.getRunescapeSmallFont());

		statsPanel.add(topLeftStat);
		statsPanel.add(topRightStat);
		statsPanel.add(bottomLeftStat);
		statsPanel.add(bottomRightStat);

		headerSkillIcon.setPreferredSize(new Dimension(35, 35));
		headerSkillIcon.setHorizontalAlignment(SwingConstants.CENTER);
		headerSkillIcon.setVerticalAlignment(SwingConstants.CENTER);

		headerPanel.add(headerSkillIcon, BorderLayout.WEST);
		headerPanel.add(statsPanel, BorderLayout.CENTER);

		progressWrapper.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		progressWrapper.setLayout(new BorderLayout());
		progressWrapper.setBorder(DEFAULT_PROGRESS_WRAPPER_BORDER);

		progressBar.setMaximumValue(100);
		progressBar.setBackground(new Color(61, 56, 49));
		progressBar.setForeground(SkillColor.find(skill).getColor());
		progressBar.setDimmedText("Paused");

		compactSkillIcon.setPreferredSize(new Dimension(25, 16));
		compactSkillIcon.setHorizontalAlignment(SwingConstants.CENTER);
		compactSkillIcon.setVerticalAlignment(SwingConstants.CENTER);
		compactSkillIcon.setVisible(false);

		progressWrapper.add(compactSkillIcon, BorderLayout.WEST);
		progressWrapper.add(progressBar, BorderLayout.CENTER);

		container.add(headerPanel, BorderLayout.NORTH);
		container.add(progressWrapper, BorderLayout.SOUTH);

		container.setComponentPopupMenu(popupMenu);
		progressBar.setComponentPopupMenu(popupMenu);

		// Collapse/expand on left click, like RuneLite.
		final MouseAdapter clickToggleCompact = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getButton() == MouseEvent.BUTTON1) {
					plugin.setCompactView(skill, toggleCompactView());
				}
			}
		};
		container.addMouseListener(clickToggleCompact);
		progressBar.addMouseListener(clickToggleCompact);

		add(container, BorderLayout.NORTH);
	}

	/**
	 * The percent positions of the level dividers on a bar: one at every level
	 * boundary the bar crosses. A bar from the current level to the next level
	 * has none; with a level goal it spans several levels and gets one divider
	 * between each pair of them.
	 */
	static List<Integer> levelDividers(XpSnapshotSingle snapshot) {
		final List<Integer> positions = new ArrayList<>();
		final double span = snapshot.getEndGoalXp() - snapshot.getStartGoalXp();
		if (span > 0) {
			for (int level = snapshot.getStartLevel() + 1; level < snapshot.getEndLevel(); level++) {
				final double relativeStartExperience = Experience.getXpForLevel(level) - snapshot.getStartGoalXp();
				positions.add((int) (relativeStartExperience / span * 100));
			}
		}
		return positions;
	}

	/**
	 * Asks for a target level for this skill and gives it to the plugin, which
	 * redraws the bar from the current level to the goal.
	 */
	private void promptGoal() {
		final int current = plugin.getBaseLevel(skill);
		final int existing = plugin.getGoalLevel(skill);
		final int start = existing > 0 ? existing
			: Math.max(1, Math.min(Experience.MAX_REAL_LEVEL, current + 1));
		final JSpinner spinner = new JSpinner(new SpinnerNumberModel(start, 1, Experience.MAX_REAL_LEVEL, 1));
		final int result = JOptionPane.showConfirmDialog(this,
			new Object[]{"Goal level for " + skill.getName() + ":", spinner},
			"XP Tracker goal", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (result == JOptionPane.OK_OPTION) {
			plugin.setGoal(skill, (Integer) spinner.getValue());
		}
	}

	private boolean toggleCompactView() {
		final boolean isCompact = !headerPanel.isVisible();
		setCompactView(!isCompact);
		return !isCompact;
	}

	private void setCompactView(final boolean compact) {
		progressWrapper.setBorder(compact ? COMPACT_PROGRESS_WRAPPER_BORDER : DEFAULT_PROGRESS_WRAPPER_BORDER);
		headerPanel.setVisible(!compact);
		compactSkillIcon.setVisible(compact);
	}

	/** Re-reads the session state; must run on the Swing thread. */
	void update(XpSnapshotSingle snapshot, boolean skillPaused) {
		paused = skillPaused;

		// The sprite cache is only readable once the client has loaded it, so the
		// icons are retried here instead of being set in the constructor.
		if (headerSkillIcon.getIcon() == null) {
			headerSkillIcon.setIcon(SkillIcons.get(skill, 35, 35));
		}
		if (compactSkillIcon.getIcon() == null) {
			compactSkillIcon.setIcon(SkillIcons.get(skill, 16, 16));
		}

		// Update progress bar
		progressBar.setValue((int) snapshot.getSkillProgressToGoal());
		progressBar.setCenterLabel(config.progressBarLabel().getValueFunc().apply(snapshot));
		progressBar.setLeftLabel("Lvl. " + snapshot.getStartLevel());
		progressBar.setRightLabel(snapshot.getEndGoalXp() == Experience.MAX_SKILL_XP
			? "200M"
			: "Lvl. " + snapshot.getEndLevel());

		progressBar.setPositions(config.showIntermediateLevels()
			? levelDividers(snapshot)
			: Collections.emptyList());

		XpProgressBarLabel tooltipLabel = config.progressBarTooltipLabel();
		progressBar.setToolTipText(String.format(
			isKillSkill(skill) ? PROGRESS_BAR_TOOLTIP_KILLS : PROGRESS_BAR_TOOLTIP,
			snapshot.getActionsInSession(),
			snapshot.getActionsPerHour(),
			tooltipLabel.getValueFunc().apply(snapshot),
			tooltipLabel == XpProgressBarLabel.PERCENTAGE ? "of goal" : "till goal lvl"));

		progressBar.setDimmed(skillPaused);
		setCompactView(snapshot.isCompactView());

		topLeftStat.setText(htmlLabel(config.xpPanelLabel1(), snapshot));
		topRightStat.setText(htmlLabel(config.xpPanelLabel2(), snapshot));
		bottomLeftStat.setText(htmlLabel(config.xpPanelLabel3(), snapshot));
		bottomRightStat.setText(htmlLabel(config.xpPanelLabel4(), snapshot));
	}

	private String htmlLabel(XpPanelLabel panelLabel, XpSnapshotSingle snapshot) {
		String key = panelLabel.getKey();
		// One action of a combat skill is one kill, so that is what the count is.
		if (isActions(panelLabel) && isKillSkill(skill)) {
			key = key.replace("Action", "Kill");
		}

		String value = panelLabel.getValueFunc().apply(snapshot);
		return htmlLabel(key + ": ", value);
	}

	private static boolean isActions(XpPanelLabel panelLabel) {
		return panelLabel == XpPanelLabel.ACTIONS_LEFT
			|| panelLabel == XpPanelLabel.ACTIONS_HOUR
			|| panelLabel == XpPanelLabel.ACTIONS_DONE;
	}

	/**
	 * The skills whose experience comes from kills. The XP tracker counts one
	 * action per kill for these and shows the count as kills, not as hits.
	 */
	static boolean isKillSkill(Skill skill) {
		return skill == Skill.ATTACK || skill == Skill.STRENGTH || skill == Skill.DEFENCE
			|| skill == Skill.HITPOINTS || skill == Skill.RANGED || skill == Skill.MAGIC
			|| skill == Skill.SLAYER;
	}

	static String htmlLabel(String key, int value) {
		return htmlLabel(key, QuantityFormatter.quantityToRSDecimalStack(value, true));
	}

	static String htmlLabel(String key, String valueStr) {
		return String.format(HTML_LABEL_TEMPLATE, ColorUtil.toHexColor(ColorScheme.LIGHT_GRAY_COLOR), key, valueStr);
	}
}
