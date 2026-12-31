/*
 * 9Lite quest list panel (not RuneLite code).
 *
 * This is the first consumer of the generated quest table (tools/gen_quests.py):
 * the client's own varps hold each quest's stage, because the server writes them
 * when it syncs a quest, so the list reads the same values the quest journal
 * draws its colours from - green complete, yellow under way, red not started.
 *
 * It is 9Lite's own panel rather than a port: RuneLite core has no quest list
 * (its quest helper is a plugin-hub project and needs step-by-step guidance this
 * repository does not have), and the in-game journal already lists the quests,
 * so this is the dataset made visible and testable.
 *
 * Only the quests the server actually tracks are listed: 65 of the 149 in its
 * enum carry a progress config. The rest have none in this build, so there is
 * no state to show, and they are counted in the header instead of filling the
 * panel with rows that never change.
 */
package net.runelite.client.plugins.questlist;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.SearchFields;
import net.runelite.client.ui.PluginPanel;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;
import rt4.VarbitTypeList;
import rt4.VarpDomain;

public final class QuestListPanel extends PluginPanel
{
	/** Characters per line in the journal block, measured against the 225 px sidebar. */
	private static final int SHEET_COLS = 30;

	/** How many of a quest's remembered journal lines go under its own row. */
	private static final int ROW_STEPS = 2;

	/** The quests the generated table tracks, by name. */
	private static final Set<String> TRACKED = new HashSet<>();

	static
	{
		for (QuestData.Quest quest : QuestData.QUESTS)
		{
			TRACKED.add(quest.name);
		}
	}

	/** How often the list is rebuilt, in milliseconds. */
	private static final int REFRESH_MS = 2000;

	private static final Color COMPLETE_COLOR = new Color(0x00C000);
	private static final Color IN_PROGRESS_COLOR = new Color(240, 207, 123);
	private static final Color NOT_STARTED_COLOR = new Color(0xE05050);
	/** Quest Helper's not-started list row is white, while missing items stay red. */
	private static final Color ROW_NOT_STARTED = Color.WHITE;
	/** Quest Helper's current-step row is orange with dark text. */
	private static final Color STEP_TEXT_DARK = new Color(20, 20, 20);
	private static final ImageIcon START_ICON = icon("/net/runelite/client/plugins/questlist/start.png");
	private static final ImageIcon BACK_ICON = icon("/net/runelite/client/plugins/loottracker/back_icon.png");
	private static final ImageIcon QUEST_ICON = icon("/net/runelite/client/plugins/questlist/quest_icon.png");

	private static ImageIcon icon(String path)
	{
		final java.net.URL url = QuestListPanel.class.getResource(path);
		return url == null ? null : new ImageIcon(url);
	}
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color LINK_COLOR = new Color(0xFFA030);
	private static final Color DIM_COLOR = new Color(0x707070);
	/** Step 620: the tail of a mark's label when the step has no tile of its own. */
	private static final String NO_TILE = ", this step has no tile";

	/** `-D9lite.debugQuestList=true` logs the panel's own mouse hits. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugQuestList");

	private final ConfigManager configManager;
	private final JTextField search = new JTextField();
	private final JPanel searchHolder = new JPanel();
	private final JPanel list = new JPanel();
	private final JLabel header = new JLabel();
	private final JPanel sheetBlock = new JPanel();
	private final JPanel guideBlock = new JPanel();

	/**
	 * What the panel last drew. The list and the journal block are only rebuilt
	 * when this changes: a rebuild on the 2 s timer used to replace the labels
	 * under the mouse between press and release, which swallowed every click on
	 * the "Map" line.
	 */
	/**
	 * Each row's box by component. The panel handles the double-click and looks the
	 * row up, because clicks here arrive at the panel rather than at the label under
	 * the pointer (measured, PROGRESS step 368).
	 */
	private final Map<Component, String> rowQuests = new IdentityHashMap<>();

	/** The guide's Back/Done/Mark/Hide links by component, for the same reason. */
	private final Map<Component, String> guideActions = new IdentityHashMap<>();

	/** The quest whose guide block is showing, or null. */
	private String guideQuest;

	/** The last journal that picked a guide, so a hidden guide stays hidden. */
	private String lastAutoGuide;
	private String lastGuideSignature = "";

	/** The sheet whose opening last moved the marker, so a manual toggle stays put. */
	private String lastAutoMarked;

	/** The guide and game value after a Done or Back, so the auto-advance waits for the next stage. */
	private String heldGuide;
	private int heldWatched = -1;
	/** The item count or until value after a Done or Back, for the same hold. */
	private String heldAutoKey = "";

	/** Step 570: the journal text after a Done or Back, so the journal rule waits for a change too. */
	private String heldJournal = "";

	/**
	 * {@code -D9lite.journalDump=true} prints what the quest sheet gave the panel and
	 * the step the guide is on, once per change. Step 572: a way to see the journal
	 * rule work in a live client without looking at the window.
	 */
	private static final boolean JOURNAL_DUMP = Boolean.getBoolean("9lite.journalDump");
	private String lastJournalDump = "";

	/** The step the marker was last moved to by itself, so a click that clears it stays cleared. */
	private String lastAutoStepMark = "";

	/** Set while the field is being filled from the config, so that is not saved back. */
	private boolean applyingFilter;

	private String lastListSignature = "";
	private String lastSheetSignature = "";
	private String lastHeaderText = "";

	public QuestListPanel(ConfigManager configManager)
	{
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		header.setFont(FontManager.getRunescapeSmallFont());
		header.setForeground(MUTED_COLOR);
		header.setBorder(new EmptyBorder(8, 8, 6, 8));
		// In a vertical BoxLayout a JLabel defaults to centred alignment, so without
		// this it shrinks to its preferred width and floats in the middle of the
		// panel, wrapping its HTML earlier than the panel is wide.
		header.setAlignmentX(LEFT_ALIGNMENT);
		header.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

		sheetBlock.setLayout(new BoxLayout(sheetBlock, BoxLayout.Y_AXIS));
		sheetBlock.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		sheetBlock.setBorder(new EmptyBorder(4, 6, 6, 6));
		sheetBlock.setVisible(false);

		guideBlock.setLayout(new BoxLayout(guideBlock, BoxLayout.Y_AXIS));
		guideBlock.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		// The bottom gap keeps the links away from the first quest row, whose click
		// toggles the marker.
		guideBlock.setBorder(new EmptyBorder(6, 8, 10, 8));
		guideBlock.setVisible(false);
		guideBlock.setAlignmentX(LEFT_ALIGNMENT);

		search.setFont(FontManager.getRunescapeSmallFont());
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setForeground(TEXT_COLOR);
		search.setCaretColor(TEXT_COLOR);
		search.setBorder(new EmptyBorder(4, 6, 4, 6));
		search.setToolTipText("Filter by quest name, state (in progress, not started, complete) or starting place. Escape clears it");
		// The filter outlives the panel: it is stored with the plugin's settings,
		// the way RuneLite's own search boxes keep what was typed.
		applyingFilter = true;
		search.setText(configManager.getConfig(QuestListConfig.class).filter());
		applyingFilter = false;

		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent event)
			{
				filterChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent event)
			{
				filterChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent event)
			{
				filterChanged();
			}
		});
		SearchFields.installClearKey(search);
		searchHolder.setLayout(new BorderLayout());
		searchHolder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		searchHolder.setBorder(new EmptyBorder(6, 6, 0, 6));
		searchHolder.setAlignmentX(LEFT_ALIGNMENT);
		searchHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
		searchHolder.add(search, BorderLayout.CENTER);

		final JPanel north = new JPanel();
		north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
		north.setBackground(ColorScheme.DARK_GRAY_COLOR);
		north.add(searchHolder);
		north.add(header);
		north.add(guideBlock);
		north.add(sheetBlock);

		add(north, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);

		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent event)
			{
				// One click, not two: this window's clicks do reach the panel, but a
				// synthetic double-click never arrives with clickCount 2 (measured,
				// PROGRESS step 374), so the action is a single click.
				if (event.getClickCount() != 1)
				{
					return;
				}
				final Component deepest = SwingUtilities.getDeepestComponentAt(
					QuestListPanel.this, event.getX(), event.getY());
				final String action = guideActionAt(deepest);
				if (action != null)
				{
					handleGuideAction(action);
					return;
				}
				String quest = rowAt(deepest);
				// The journal block has no row to register: a label there was not
				// always the one the map held (measured, step 375), so the block is
				// matched by its position instead - a click anywhere in it acts on
				// the quest whose sheet it shows.
				if (quest == null && deepest != null && SwingUtilities.isDescendingFrom(deepest, sheetBlock)
					&& QuestSheet.lastTitle() != null && QuestPlaces.of(QuestSheet.lastTitle()) != null)
				{
					quest = QuestSheet.lastTitle();
				}
				if (DEBUG)
				{
					System.err.println("questlist: panel click -> " + quest);
				}
				if (quest != null)
				{
					// A row opens the quest's guide and marks its start, so one click
					// gives both the steps and the place.
					QuestPlaces.select(quest);
					activateGuide(quest);
				}
			}
		});

		// Step 944: the open guide is remembered in the config, so a client restart
		// puts the player back on the quest they were doing.
		final String savedActive = configManager.getConfig(QuestListConfig.class).activeQuest();
		if (savedActive != null && !savedActive.isEmpty() && QuestGuides.has(savedActive))
		{
			guideQuest = savedActive;
			// A sheet that was already open before this panel started must not
			// replace the saved quest on the first refresh; a new sheet click still will.
			lastAutoGuide = QuestSheet.lastTitle();
		}

		refresh();

		// Self-refreshing like the farming panel: a quest stage changes rarely,
		// but nothing tells the shell about it, so the list re-reads the varps.
		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	/**
	 * Whether opening this sheet should move the marker. {@code lastMarked} is the
	 * sheet that last moved it, so ON_OPEN acts once per journal rather than on
	 * every refresh - the sheet's text lingers in the interface after it closes, and
	 * re-applying would undo a click that cleared the mark (steps 375, 376).
	 */
	public static boolean shouldAutoMark(QuestMarkMode mode, String openSheet, String lastMarked)
	{
		if (mode == null || openSheet == null || openSheet.isEmpty() || mode == QuestMarkMode.MANUAL)
		{
			return false;
		}
		if (mode == QuestMarkMode.EVERY_OPEN)
		{
			return true;
		}
		return !openSheet.equals(lastMarked);
	}

	/** The quest whose row contains this component, or null when it is not a row. */
	private String rowAt(Component component)
	{
		for (Component c = component; c != null && c != this; c = c.getParent())
		{
			final String quest = rowQuests.get(c);
			if (quest != null)
			{
				return quest;
			}
		}
		return null;
	}

	/** The guide action for this component, or null when it is not a guide link. */
	private String guideActionAt(Component component)
	{
		for (Component c = component; c != null && c != this; c = c.getParent())
		{
			final String action = guideActions.get(c);
			if (action != null)
			{
				return action;
			}
		}
		return null;
	}

	/** Opens a quest's guide in the block above the list and saves it as active. */
	private void activateGuide(String quest)
	{
		guideQuest = quest;
		lastGuideSignature = "";
		lastSheetSignature = "";
		configManager.setConfiguration(QuestListConfig.GROUP, "activeQuest", quest == null ? "" : quest);
		refresh();
	}

	/** Opens a quest's guide in the block above the list. */
	public void selectGuide(String quest)
	{
		activateGuide(quest);
	}

	/** Whether the guide block is showing; used by the self test. */
	public boolean isGuideVisible()
	{
		return guideBlock.isVisible();
	}

	/** The number of labels in the guide block; used by the self test. */
	public int guideLineCount()
	{
		return guideBlock.getComponentCount();
	}

	/** Whether the quest list rows are showing; used by the self test. */
	public boolean isQuestListVisible()
	{
		return list.isVisible();
	}

	/** Whether the search box is showing; used by the self test. */
	public boolean isSearchVisible()
	{
		return searchHolder.isVisible();
	}

	/** Every label under the guide block, including the step list rows. */
	public java.util.List<String> guideAllText()
	{
		final java.util.List<String> out = new java.util.ArrayList<>();
		collectLabels(guideBlock, out);
		return out;
	}

	private static void collectLabels(Component root, java.util.List<String> out)
	{
		if (root instanceof JLabel)
		{
			final String text = ((JLabel) root).getText();
			if (text != null)
			{
				out.add(text.replace("<br>", " ")
					.replaceAll("<[^>]*>", "").replace('\n', ' ').trim());
			}
			return;
		}
		if (root instanceof java.awt.Container)
		{
			for (Component child : ((java.awt.Container) root).getComponents())
			{
				collectLabels(child, out);
			}
		}
	}

	/** The text of every label in the guide block, top to bottom, as plain words: the
	 *  block's labels are HTML with forced breaks, so the tags go and a break becomes
	 *  a space. Used by the self test to check what the block shows. */
	public java.util.List<String> guideText()
	{
		final java.util.List<String> out = new java.util.ArrayList<>();
		for (java.awt.Component child : guideBlock.getComponents())
		{
			if (child instanceof javax.swing.JLabel)
			{
				out.add(((javax.swing.JLabel) child).getText().replace("<br>", " ")
					.replaceAll("<[^>]*>", "").replace('\n', ' ').trim());
			}
		}
		return out;
	}

	/** The saved step of the selected guide, counting from 1; 0 when none is selected.
	 *  Used by the self test to see where the journal rule left the guide. */
	public int guideStep()
	{
		if (guideQuest == null)
		{
			return 0;
		}
		return QuestGuides.current(configManager.getConfig(QuestListConfig.class).progress(),
			guideQuest) + 1;
	}

	/** Runs one of the guide's own buttons: "back", "done", "mark" or "hide". For the
	 *  self test, which clicks the same handler the mouse does. */
	public void guideAction(String action)
	{
		handleGuideAction(action);
	}

	/** Back, Done, Mark and Hide, from the saved step. */
	private void handleGuideAction(String action)
	{
		if ("hide".equals(action))
		{
			activateGuide(null);
			return;
		}
		if (action != null && action.startsWith("step:"))
		{
			try
			{
				saveGuideStep(Integer.parseInt(action.substring(5)));
			}
			catch (NumberFormatException ignored)
			{
				// A broken action does nothing.
			}
			return;
		}
		final QuestGuides.Guide guide = QuestGuides.of(guideQuest);
		if (guide == null)
		{
			return;
		}
		final int total = guide.steps.size();
		final String progress = configManager.getConfig(QuestListConfig.class).progress();
		final int step = Math.min(QuestGuides.current(progress, guideQuest), total);
		if ("back".equals(action))
		{
			saveGuideStep(step - 1);
		}
		else if ("done".equals(action))
		{
			saveGuideStep(step + 1);
		}
		else if ("mark".equals(action))
		{
			final QuestPlaces.Place place = stepPlace(guide, step);
			if (place == null)
			{
				return;
			}
			QuestPlaces.setSelected(place);
			// The click asked for this step's mark, so the automatic one does not move it
			// again until the step changes.
			lastAutoStepMark = guideQuest + "|" + step;
			refresh();
		}
	}

	private void saveGuideStep(int step)
	{
		final String progress = configManager.getConfig(QuestListConfig.class).progress();
		configManager.setConfiguration(QuestListConfig.GROUP, "progress",
			QuestGuides.withStep(progress, guideQuest, step));
		// A click outranks the game's stage until the stage moves on, or Back would
		// jump forward again on the next two-second refresh.
		final QuestGuides.Guide guide = QuestGuides.of(guideQuest);
		heldGuide = guideQuest;
		heldWatched = watchedValue(guide, guideQuest);
		heldJournal = journalNow();
		heldAutoKey = autoStateKey(guide, step);
		refresh();
	}

	/** The item count or until value that ends this step, for the auto hold. */
	private static String autoStateKey(QuestGuides.Guide guide, int step)
	{
		if (guide == null || step < 0 || step >= guide.steps.size())
		{
			return "";
		}
		final QuestGuides.Step at = guide.steps.get(step);
		if (at.countAmount <= 0 && at.untilVarp < 0 && at.untilVarbit < 0)
		{
			return "";
		}
		final int count = at.countAmount <= 0 ? 0
			: QuestGuides.carriedCounts().getOrDefault(at.countItem.toLowerCase(java.util.Locale.ROOT), 0);
		final int until = untilValueOf(at);
		return "count=" + count + ";until=" + until;
	}

	private static int untilValueOf(QuestGuides.Step step)
	{
		if (step.untilVarbit >= 0)
		{
			return VarbitTypeList.archive == null ? -1 : VarpDomain.getVarbit(step.untilVarbit);
		}
		if (step.untilVarp >= 0)
		{
			return step.untilVarp < VarpDomain.activeVarps.length ? VarpDomain.activeVarps[step.untilVarp] : -1;
		}
		return -1;
	}

	/** True when the step's count and until conditions are met. */
	private static boolean autoStateDone(QuestGuides.Step step)
	{
		return autoStateDone(step, QuestGuides.carriedCounts(), untilValueOf(step));
	}

	/** The same rule on given bag counts and until value, so the self test can check it. */
	public static boolean autoStateDone(QuestGuides.Step step, Map<String, Integer> carried, int until)
	{
		boolean checked = false;
		if (step.countAmount > 0)
		{
			checked = true;
			final int have = carried == null ? 0
				: carried.getOrDefault(step.countItem.toLowerCase(java.util.Locale.ROOT), 0);
			if (have < step.countAmount)
			{
				return false;
			}
		}
		if (step.untilVarp >= 0 || step.untilVarbit >= 0)
		{
			checked = true;
			if (until != step.untilValue)
			{
				return false;
			}
		}
		return checked;
	}

	/**
	 * The value a guide watches: its own varp or varbit when it names one, else the
	 * quest's progress config. -1 when nothing can be read, so nothing advances.
	 */
	private static int watchedValue(QuestGuides.Guide guide, String questName)
	{
		if (guide != null)
		{
			if (guide.watchVarbit >= 0)
			{
				return VarbitTypeList.archive == null ? -1 : VarpDomain.getVarbit(guide.watchVarbit);
			}
			if (guide.watchVarp >= 0)
			{
				return guide.watchVarp < VarpDomain.activeVarps.length
					? VarpDomain.activeVarps[guide.watchVarp] : -1;
			}
		}
		for (QuestData.Quest quest : QuestData.QUESTS)
		{
			if (quest.name.equals(questName))
			{
				if (quest.varbit >= 0)
				{
					return VarbitTypeList.archive == null ? -1 : VarpDomain.getVarbit(quest.varbit);
				}
				return quest.varp >= 0 && quest.varp < VarpDomain.activeVarps.length
					? VarpDomain.activeVarps[quest.varp] : -1;
			}
		}
		return -1;
	}

	/**
	 * Moves the guide on when the game's own value names a later step. It never
	 * moves the guide back (a jailing or a repeated value must not undo progress)
	 * and waits after a Done or Back until the game's value changes.
	 */
	private void autoAdvanceGuide()
	{
		final QuestGuides.Guide guide = QuestGuides.of(guideQuest);
		if (guide == null)
		{
			return;
		}
		final QuestListConfig config = configManager.getConfig(QuestListConfig.class);
		if (!config.autoAdvance())
		{
			return;
		}
		final String progress = config.progress();
		final int total = guide.steps.size();
		final int saved = Math.min(QuestGuides.current(progress, guideQuest), total);
		int target = saved;
		// Step 568: a finished quest puts the guide at its end, whatever its steps say.
		if (statusFor(guideQuest) == QuestData.Status.COMPLETE)
		{
			target = total;
		}
		// The game's own stage value, where the guide carries one. It never moves the
		// guide back, and a Done or Back waits here until that value changes.
		if (guide.hasStages())
		{
			final int watched = watchedValue(guide, guideQuest);
			if (watched >= 0 && !(guideQuest.equals(heldGuide) && watched == heldWatched))
			{
				final int fromStage = guide.stepForStage(watched);
				if (fromStage > target)
				{
					target = fromStage;
				}
			}
		}
		// Step 570: the quest journal's own words, which name the steps the quest's varp
		// cannot. They are only on screen while the sheet is open, so this is the second
		// signal: it can move the guide on when the player reads the journal.
		if (guide.hasJournalLines() && !(guideQuest.equals(heldGuide) && heldJournal.equals(journalNow())))
		{
			final int fromJournal = guide.stepForJournal(QuestSheet.cached(guideQuest),
				QuestSheet.doneLines(guideQuest));
			if (fromJournal > target)
			{
				target = fromJournal;
			}
		}
		// Step 944: a step with a count or an until value advances itself when
		// the backpack or the game value really reaches it, unless a Done or Back
		// click was waiting for that same value to change.
		if (saved < total)
		{
			final QuestGuides.Step current = guide.steps.get(saved);
			final String key = autoStateKey(guide, saved);
			if (!key.isEmpty() && autoStateDone(current)
				&& !(guideQuest.equals(heldGuide) && key.equals(heldAutoKey)))
			{
				target = Math.max(target, saved + 1);
			}
		}
		if (target > saved)
		{
			configManager.setConfiguration(QuestListConfig.GROUP, "progress",
				QuestGuides.withStep(progress, guideQuest, target));
		}
	}

	/**
	 * The line {@code -D9lite.journalDump=true} prints: the sheet the client last read
	 * and the step the guide is on. Step 590 made it public so the self test can read
	 * it; an owner whose guide took the wrong step sends this line back.
	 */
	public String journalLine()
	{
		final QuestGuides.Guide guide = guideQuest == null ? null : QuestGuides.of(guideQuest);
		// Step 603: a finished quest stores one past the last step, so a live run printed
		// "step=8" for a seven-step guide. Say what it means, and name the step count.
		// Step 610: a stored step at or past the end reads as done whether or not the
		// quest value agrees - a run printed step=8 with the value still on "in progress".
		final boolean finished = guideQuest != null
			&& (statusFor(guideQuest) == QuestData.Status.COMPLETE
				|| (guide != null && QuestGuides.current(
					configManager.getConfig(QuestListConfig.class).progress(), guideQuest)
					>= guide.steps.size()));
		final String step = guideQuest == null ? "none"
			: finished ? "done"
			: String.valueOf(QuestGuides.current(
				configManager.getConfig(QuestListConfig.class).progress(), guideQuest) + 1);
		// Step 605: the saved number and the game's own value beside the step, so a run
		// can tell a click from a stage change when the step moves.
		final String saved = guideQuest == null ? "none"
			: String.valueOf(QuestGuides.current(
				configManager.getConfig(QuestListConfig.class).progress(), guideQuest));
		final String watched = guide == null ? "none" : String.valueOf(watchedValue(guide, guideQuest));
		// Step 617: which signal put the guide where it is, as the same word the block
		// shows, so a run can tell a stage move from a journal move without a screenshot.
		final int index = guide == null || finished ? -1
			: QuestGuides.current(
				configManager.getConfig(QuestListConfig.class).progress(), guideQuest);
		final String note = noteKind(guide, index, guide == null ? 0 : guide.steps.size(),
			guide == null ? -1 : watchedValue(guide, guideQuest),
			QuestSheet.cached(guideQuest), QuestSheet.doneLines(guideQuest));
		return "journal-dump title=" + QuestSheet.lastTitle()
			+ " todo=" + String.join(" | ", QuestSheet.lastLines())
			+ " done=" + String.join(" | ", QuestSheet.lastDoneLines())
			+ " guide=" + guideQuest + " step=" + step
			+ (guide == null ? "" : " steps=" + guide.steps.size())
			+ " saved=" + saved + " varp=" + watched
			// Step 610: what is marked on the map, so a run can see the mark follow the
			// step it is meant to mark instead of trusting the panel to look right.
			+ " mark=" + (QuestPlaces.selected() == null ? "none" : QuestPlaces.selected().label)
			+ " note=" + note;
	}

	/**
	 * Step 617: which of the two signals put the guide on this step, as one word:
	 * {@code stage} when the quest value names it, {@code journal} when only the
	 * journal's words do, {@code none} when neither does. The block and the dump both
	 * call it, so what the player sees and what a run prints cannot drift apart, and the
	 * value keeps its precedence: when both agree, the value is what moved it.
	 */
	public static String noteKind(QuestGuides.Guide guide, int step, int total, int value,
		java.util.List<String> toDo, java.util.List<String> struck)
	{
		if (guide == null || step < 0 || step >= total)
		{
			return "none";
		}
		if (guide.stepForStage(value) == step)
		{
			return "stage";
		}
		return guide.stepForJournal(toDo, struck) == step ? "journal" : "none";
	}

	/** Prints the sheet and the guide's step once per change, when the dump flag is on. */
	private void journalDump()
	{
		if (!JOURNAL_DUMP)
		{
			return;
		}
		final String line = journalLine();
		if (line.equals(lastJournalDump))
		{
			return;
		}
		lastJournalDump = line;
		System.out.println(line);
	}

	/** The guided quest's journal text at it stands, so a Done click can hold until it changes. */
	private String journalNow()
	{
		return QuestSheet.cached(guideQuest) + "|" + QuestSheet.doneLines(guideQuest);
	}

	/**
	 * Where the panel marks a step: its own place, else the quest's start, else
	 * nothing. One function, so the Mark step link, the automatic mark and the
	 * self test all agree what a step's place is.
	 */
	public static QuestPlaces.Place stepPlace(QuestGuides.Guide guide, int step)
	{
		if (guide == null)
		{
			return null;
		}
		final int total = guide.steps.size();
		final QuestGuides.Step at = step >= 0 && step < total ? guide.steps.get(step) : null;
		if (at != null && at.hasPlace)
		{
			// Step 920: a step that names an npc hands over its name, so the mark follows him.
			return new QuestPlaces.Place(guide.quest, at.x, at.y, at.plane,
				"step " + (step + 1) + " of " + guide.quest, at.npc);
		}
		if (guide.hasStart)
		{
			// Step 620: a step with no tile of its own falls back to the quest's start. Say so
			// in the label, so the panel does not send the player to the start as if that were
			// the way through this step. The end of a guide keeps the plain label.
			final boolean noTile = at != null && !at.hasPlace;
			final QuestPlaces.Place start = QuestPlaces.of(guide.quest);
			return new QuestPlaces.Place(guide.quest, guide.startX, guide.startY, guide.startPlane,
				"start of " + guide.quest + (noTile ? NO_TILE : ""),
				start == null ? null : start.npc);
		}
		return null;
	}

	/**
	 * Step 568: the owner asked for the current step to be marked without asking.
	 * The mark follows a step change and nothing else, so a click that clears it (or
	 * a mark the player sets elsewhere) stays put until the guide really moves.
	 */
	private void autoMarkStep()
	{
		final QuestListConfig config = configManager.getConfig(QuestListConfig.class);
		if (!config.autoMarkStep())
		{
			lastAutoStepMark = "";
			return;
		}
		final QuestGuides.Guide guide = QuestGuides.of(guideQuest);
		if (guide == null)
		{
			return;
		}
		final int step = Math.min(QuestGuides.current(config.progress(), guideQuest), guide.steps.size());
		final String key = guideQuest + "|" + step;
		if (key.equals(lastAutoStepMark))
		{
			return;
		}
		final QuestPlaces.Place place = stepPlace(guide, step);
		if (place == null)
		{
			return;
		}
		lastAutoStepMark = key;
		QuestPlaces.setSelected(place);
	}

	/**
	 * Draws the guide block: the quest, the current step, its items and the links.
	 * It is rebuilt only when its text or the carried items change, so the links do
	 * not move under the pointer between press and release.
	 */
	private void renderGuide()
	{
		final QuestGuides.Guide guide = QuestGuides.of(guideQuest);
		final QuestData.Status status = guide == null ? null : statusFor(guideQuest);
		final String progress = configManager.getConfig(QuestListConfig.class).progress();
		final int total = guide == null ? 0 : guide.steps.size();
		final int step = guide == null ? 0 : Math.min(QuestGuides.current(progress, guideQuest), total);
		// Step 613: the block tells the player which signal moved the guide. Step 617
		// moved the choice into noteKind, which the dump reads too; the value keeps
		// precedence, so a step both signals agree on reads as the value's.
		final String note = noteKind(guide, step, total,
			guide == null ? -1 : watchedValue(guide, guideQuest),
			QuestSheet.cached(guideQuest), QuestSheet.doneLines(guideQuest));
		final Map<String, Integer> carried = guide == null
			? java.util.Collections.<String, Integer>emptyMap() : QuestGuides.carriedCounts();
		// Always sample the bank container, even with no guide open, so the last
		// contents are remembered when the player closes the bank.
		final Map<String, Integer> banked = QuestGuides.bankCounts();
		final String signature = guideQuest + "|" + step + "|" + status + "|" + carried + "|" + banked
			+ "|" + note + "|" + (guide == null);
		if (signature.equals(lastGuideSignature))
		{
			return;
		}
		lastGuideSignature = signature;
		guideBlock.removeAll();
		guideActions.clear();
		final boolean open = guideQuest != null;
		searchHolder.setVisible(!open);
		header.setVisible(!open);
		list.setVisible(!open);
		if (open)
		{
			sheetBlock.setVisible(false);
		}
		if (!open)
		{
			guideBlock.setVisible(false);
			guideBlock.revalidate();
			guideBlock.repaint();
			return;
		}
		guideBlock.setVisible(true);

		if (guide == null)
		{
			addGuideBackRow();
			addGuideTitle("Guide: " + guideQuest, MUTED_COLOR);
			addGuideLine("No written guide for this quest yet.", TEXT_COLOR);
			addGuideLine("Open its journal to read the game's own steps for now.", MUTED_COLOR);
			addGuideNav("hide");
			finishGuideBlock();
			return;
		}

		addGuideBackRow();
		addGuideTitle("Guide: " + guide.quest, status == QuestData.Status.COMPLETE
			? COMPLETE_COLOR : IN_PROGRESS_COLOR);
		if (status == QuestData.Status.COMPLETE)
		{
			addGuideLine("Quest complete.", COMPLETE_COLOR);
		}
		else if (status == QuestData.Status.IN_PROGRESS)
		{
			addGuideLine("In progress", MUTED_COLOR);
		}

		// Quest Helper overview sections. Every list keeps its own heading so an
		// empty section never looks like missing data.
		if (!guide.generalRequirements.isEmpty() || !guide.requirements.isEmpty())
		{
			addGuideHeading("Requirements:");
			if (!guide.generalRequirements.isEmpty())
			{
				for (String line : guide.generalRequirements)
				{
					addGuideLine(line, TEXT_COLOR);
				}
			}
			else
			{
				addGuideLine(guide.requirements, TEXT_COLOR);
			}
		}
		if (!guide.requiredItems.isEmpty())
		{
			addGuideHeading("Required items:");
			for (String item : guide.requiredItems)
			{
				addGuideRequirementItem(item, QuestGuides.itemState(item, carried, banked));
			}
		}
		if (!guide.recommended.isEmpty() || !guide.recommendedItems.isEmpty())
		{
			addGuideHeading("Recommended:");
			for (String line : guide.recommended)
			{
				addGuideLine(line, MUTED_COLOR);
			}
			for (String item : guide.recommendedItems)
			{
				addGuideRequirementItem(item, QuestGuides.itemState(item, carried, banked));
			}
		}
		if (!guide.enemies.isEmpty())
		{
			addGuideHeading("Enemies:");
			for (String enemy : guide.enemies)
			{
				addGuideLine(enemy, NOT_STARTED_COLOR);
			}
		}
		if (!guide.rewards.isEmpty())
		{
			addGuideHeading("Rewards:");
			for (String reward : guide.rewards)
			{
				addGuideLine(reward, COMPLETE_COLOR);
			}
		}
		if (!guide.notes.isEmpty())
		{
			addGuideHeading("Notes:");
			for (String noteLine : guide.notes.split("\n"))
			{
				addGuideLine(noteLine, MUTED_COLOR);
			}
		}

		if (step >= total)
		{
			if (status != QuestData.Status.COMPLETE)
			{
				addGuideLine("All steps done. Go back to the quest giver to finish and get the reward.", TEXT_COLOR);
			}
			addGuideNav("back", "hide");
		}
		else
		{
			addGuideHeading("Steps:");
			addGuideLine("Step " + (step + 1) + " of " + total, LINK_COLOR);
			if ("stage".equals(note))
			{
				addGuideLine("Your quest stage set this step.", MUTED_COLOR);
			}
			else if ("journal".equals(note))
			{
				addGuideLine("Your quest journal set this step.", MUTED_COLOR);
			}
			addGuideLine(guide.steps.get(step).text, TEXT_COLOR);
			final List<String> items = guide.steps.get(step).items;
			if (!items.isEmpty())
			{
				addGuideLine("Items:", MUTED_COLOR);
				for (String item : items)
				{
					addGuideItem(item, QuestGuides.itemState(item, carried, banked));
				}
			}
			if (step + 1 < total)
			{
				addGuideLine("Next: " + guide.steps.get(step + 1).text, DIM_COLOR);
			}
			final boolean canMark = guide.steps.get(step).hasPlace || guide.hasStart;
			addGuideNav(step > 0 ? "back" : null, "done", canMark ? "mark" : null, "hide");
		}

		// Quest Helper's full step list: every step stays visible, the current one
		// is orange and can be clicked to jump to it.
		addGuideHeading("All steps:");
		String lastSection = null;
		for (int i = 0; i < total; i++)
		{
			final QuestGuides.Step at = guide.steps.get(i);
			if (!at.section.isEmpty() && !at.section.equals(lastSection))
			{
				lastSection = at.section;
				addGuideSection(at.section);
			}
			addGuideStepRow(i, at, i == step);
		}
		finishGuideBlock();
	}

	/** The Quest Helper back arrow at the top of the guide; it closes the guide. */
	private void addGuideBackRow()
	{
		final JPanel row = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		final JButton back = new JButton();
		if (BACK_ICON != null)
		{
			back.setIcon(BACK_ICON);
		}
		else
		{
			back.setText("Back");
		}
		back.setFont(FontManager.getRunescapeSmallFont());
		back.setForeground(LINK_COLOR);
		back.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		back.setBorderPainted(false);
		back.setContentAreaFilled(false);
		back.setFocusPainted(false);
		back.setOpaque(false);
		back.setBorder(new EmptyBorder(3, 2, 3, 8));
		back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		back.addActionListener(event -> handleGuideAction("hide"));
		guideActions.put(back, "hide");
		row.add(back);
		if (QUEST_ICON != null)
		{
			final JLabel icon = new JLabel(QUEST_ICON);
			icon.setBorder(new EmptyBorder(1, 0, 0, 0));
			row.add(icon);
		}
		final JLabel label = new JLabel("Quest Helper");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(MUTED_COLOR);
		row.add(label);
		guideBlock.add(row);
	}

	private void addGuideHeading(String text)
	{
		final JLabel heading = new JLabel(wrap(text, SHEET_COLS - 4));
		heading.setFont(FontManager.getRunescapeSmallFont());
		heading.setForeground(LINK_COLOR);
		heading.setAlignmentX(LEFT_ALIGNMENT);
		heading.setBorder(new EmptyBorder(6, 0, 1, 0));
		guideBlock.add(heading);
	}

	private void addGuideSection(String text)
	{
		final JLabel section = new JLabel(wrap("-- " + text + " --", SHEET_COLS - 6));
		section.setFont(FontManager.getRunescapeSmallFont());
		section.setForeground(MUTED_COLOR);
		section.setAlignmentX(LEFT_ALIGNMENT);
		section.setBorder(new EmptyBorder(4, 0, 1, 0));
		guideBlock.add(section);
	}

	/** A quest requirement item with its own count check against bag and bank. */
	private void addGuideRequirementItem(String item, int where)
	{
		final String suffix = where == 2 ? " (have)" : where == 1 ? " (bank)" : " (missing)";
		final JLabel line = new JLabel(wrap("- " + item + suffix, SHEET_COLS - 6));
		line.setFont(FontManager.getRunescapeSmallFont());
		line.setForeground(where > 0 ? COMPLETE_COLOR : NOT_STARTED_COLOR);
		line.setAlignmentX(LEFT_ALIGNMENT);
		guideBlock.add(line);
	}

	/** One row of the full step list; clicking it jumps to that step. */
	private void addGuideStepRow(int index, QuestGuides.Step at, boolean current)
	{
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setBackground(current ? ColorScheme.BRAND_ORANGE : ColorScheme.DARK_GRAY_COLOR);
		row.setBorder(new EmptyBorder(3, 4, 3, 4));
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		final JLabel number = new JLabel(String.valueOf(index + 1) + ".");
		number.setFont(FontManager.getRunescapeSmallFont());
		number.setForeground(current ? STEP_TEXT_DARK : LINK_COLOR);
		final JLabel text = new JLabel(wrap(at.text, SHEET_COLS - 12));
		text.setFont(FontManager.getRunescapeSmallFont());
		text.setForeground(current ? STEP_TEXT_DARK : ColorScheme.TEXT_COLOR);
		row.add(number, BorderLayout.WEST);
		row.add(text, BorderLayout.CENTER);
		final String action = "step:" + index;
		final MouseAdapter click = new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent event)
			{
				if (event.getClickCount() == 1)
				{
					handleGuideAction(action);
				}
			}
		};
		row.addMouseListener(click);
		text.addMouseListener(click);
		number.addMouseListener(click);
		guideActions.put(row, action);
		guideActions.put(text, action);
		guideActions.put(number, action);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		guideBlock.add(row);
	}

	private void finishGuideBlock()
	{
		guideBlock.revalidate();
		guideBlock.repaint();
		guideBlock.setMaximumSize(new Dimension(Integer.MAX_VALUE, guideBlock.getPreferredSize().height));
	}

	private void addGuideTitle(String text, Color colour)
	{
		final JLabel title = new JLabel("<html>" + escape(text) + "</html>");
		title.setFont(FontManager.getRunescapeSmallFont());
		title.setForeground(colour);
		// A vertical BoxLayout centres a label narrower than the block, which
		// starts short lines further right than long ones (measured, step 402).
		title.setAlignmentX(LEFT_ALIGNMENT);
		guideBlock.add(title);
	}

	private void addGuideLine(String text, Color colour)
	{
		final JLabel line = new JLabel(wrap(text, SHEET_COLS - 4));
		line.setFont(FontManager.getRunescapeSmallFont());
		line.setForeground(colour);
		line.setAlignmentX(LEFT_ALIGNMENT);
		guideBlock.add(line);
	}

	/** One item line: 2 = carried, 1 = in the bank, 0 = missing. */
	private void addGuideItem(String item, int where)
	{
		final String suffix = where == 2 ? " (have)" : where == 1 ? " (bank)" : " (missing)";
		final JLabel line = new JLabel(wrap("- " + item + suffix, SHEET_COLS - 6));
		line.setFont(FontManager.getRunescapeSmallFont());
		line.setForeground(where > 0 ? COMPLETE_COLOR : NOT_STARTED_COLOR);
		line.setAlignmentX(LEFT_ALIGNMENT);
		guideBlock.add(line);
	}

	/** The Back / Done / Mark / Hide row; a null action is left out. */
	private void addGuideNav(String... actions)
	{
		final JPanel nav = new JPanel();
		nav.setLayout(new BoxLayout(nav, BoxLayout.X_AXIS));
		nav.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		nav.setAlignmentX(LEFT_ALIGNMENT);
		nav.setBorder(new EmptyBorder(4, 0, 0, 0));
		for (String action : actions)
		{
			if (action == null)
			{
				continue;
			}
			addGuideLink(nav, action);
		}
		guideBlock.add(nav);
	}

	private void addGuideLink(JPanel nav, String action)
	{
		final String text;
		switch (action)
		{
			case "back":
				text = "Back";
				break;
			case "done":
				text = "Done";
				break;
			case "mark":
				text = "Mark step";
				break;
			default:
				text = "Hide guide";
				break;
		}
		final JLabel link = new JLabel(text);
		link.setFont(FontManager.getRunescapeSmallFont());
		link.setForeground(LINK_COLOR);
		link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		// The label is only as tall as its text, so a one or two pixel miss hit
		// the quest row underneath and toggled the marker instead (measured,
		// step 402). The padding and the row's top gap give the link a real hit area.
		link.setBorder(new EmptyBorder(3, 0, 3, 10));
		guideActions.put(link, action);
		nav.add(link);
	}

	private static QuestData.Status statusFor(String questName)
	{
		for (QuestData.Quest quest : QuestData.QUESTS)
		{
			if (quest.name.equals(questName))
			{
				return statusOf(quest);
			}
		}
		return QuestData.Status.UNKNOWN;
	}

	/** Saves the typed filter and rebuilds the list with it. */
	private void filterChanged()
	{
		if (!applyingFilter)
		{
			configManager.setConfiguration(QuestListConfig.GROUP, "filter", search.getText());
		}
		refresh();
	}

	/** Rebuilds the list from the quest varps. */
	public void refresh()
	{
		if (!SwingUtilities.isEventDispatchThread())
		{
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		// The journal prose only exists while a quest's sheet is open, so it is
		// read here and remembered for the rows below; see QuestSheet.
		QuestSheet.remember();
		// Opening a quest's journal sheet is the one event the shell can see for
		// "this quest matters now", so it is what moves the minimap marker. A
		// click on the panel would be nicer, but this window does not deliver
		// clicks to the panel's labels (PROGRESS step 368).
		final String openSheet = QuestSheet.lastTitle();
		if (openSheet != null && !openSheet.equals(lastAutoGuide) && QuestGuides.has(openSheet))
		{
			// Opening a quest's journal is the game's own "this is the quest I am
			// on" event, so the helper follows it until the player hides it.
			lastAutoGuide = openSheet;
			guideQuest = openSheet;
			configManager.setConfiguration(QuestListConfig.GROUP, "activeQuest", openSheet);
		}
		final QuestMarkMode markMode = configManager.getConfig(QuestListConfig.class).markMode();
		if (shouldAutoMark(markMode, openSheet, lastAutoMarked))
		{
			lastAutoMarked = openSheet;
			if (QuestPlaces.of(openSheet) != null)
			{
				QuestPlaces.setSelected(QuestPlaces.of(openSheet));
			}
		}
		autoAdvanceGuide();
		autoMarkStep();
		renderSheet();
		renderGuide();
		journalDump();

		final QuestListConfig config = configManager.getConfig(QuestListConfig.class);
		final List<Row> inProgress = new ArrayList<>();
		final List<Row> notStarted = new ArrayList<>();
		final List<Row> complete = new ArrayList<>();
		final String filter = search.getText();
		int points = 0;
		int done = 0;
		int shown = 0;
		for (QuestData.Quest quest : QuestData.QUESTS)
		{
			final QuestData.Status status = statusOf(quest);
			if (status == QuestData.Status.COMPLETE)
			{
				done++;
				points += quest.questPoints;
			}
			if (status == QuestData.Status.COMPLETE && !config.showCompleted())
			{
				continue;
			}
			if (!matches(filter, quest.name, status, placeWords(quest.name)))
			{
				continue;
			}
			shown++;
			final Row row = new Row(quest, status);
			if (status == QuestData.Status.COMPLETE)
			{
				complete.add(row);
			}
			else if (status == QuestData.Status.IN_PROGRESS)
			{
				inProgress.add(row);
			}
			else
			{
				notStarted.add(row);
			}
		}
		final Comparator<Row> order = Comparator.comparing(row -> row.quest, comparator(config.sort()));
		inProgress.sort(order);
		notStarted.sort(order);
		complete.sort(order);

		final int tracked = QuestData.QUESTS.length;
		final String sheetTitle = QuestSheet.lastTitle();
		final String hint = clickHint(sheetTitle, sheetTitle != null && QuestPlaces.of(sheetTitle) != null);
		final String headerText = "<html>" + done + " of " + tracked + " done, " + points
			+ (points == 1 ? " quest point" : " quest points") + "<br>"
			+ (QuestData.TOTAL_QUESTS - tracked)
			+ " more quests have no progress in this server build"
			+ (hint.isEmpty() ? "" : "<br><br>" + hint)
			+ markedText()
			+ (filter.trim().isEmpty() ? ""
				: "<br><br>" + shown + " of " + tracked + " match \"" + escape(filter.trim()) + "\"")
			+ "</html>";
		if (!headerText.equals(lastHeaderText))
		{
			header.setText(headerText);
			lastHeaderText = headerText;
		}

		final StringBuilder signature = new StringBuilder();
		signature.append(done).append('/').append(points).append(config.showCompleted())
			.append('\u0000').append(filter.trim().toLowerCase())
			.append('\u0000').append(config.sort());
		for (Row row : inProgress)
		{
			signature.append(row.quest.name).append('|').append(row.status).append('|')
				.append(QuestSheet.cached(row.quest.name)).append('|')
				.append(progressText(row.quest.name)).append('|')
				.append(QuestPlaces.isSelected(row.quest.name));
		}
		for (Row row : notStarted)
		{
			signature.append(row.quest.name).append('|').append(row.status).append('|')
				.append(QuestSheet.cached(row.quest.name)).append('|')
				.append(progressText(row.quest.name)).append('|')
				.append(QuestPlaces.isSelected(row.quest.name));
		}
		for (Row row : complete)
		{
			signature.append(row.quest.name).append('|').append(row.status);
		}
		if (!signature.toString().equals(lastListSignature))
		{
			lastListSignature = signature.toString();
			rowQuests.clear();
			list.removeAll();
			for (Row row : inProgress)
			{
				list.add(box(row));
			}
			for (Row row : notStarted)
			{
				list.add(box(row));
			}
			for (Row row : complete)
			{
				list.add(box(row));
			}
			if (shown == 0 && !filter.trim().isEmpty())
			{
				final JLabel none = new JLabel(wrap("No quests match \"" + filter.trim() + "\".", SHEET_COLS - 4));
				none.setFont(FontManager.getRunescapeSmallFont());
				none.setForeground(MUTED_COLOR);
				none.setBorder(new EmptyBorder(6, 6, 6, 6));
				list.add(none);
			}
			list.revalidate();
			list.repaint();
		}
	}

	/** Reads the quest's stage out of the client's varps. */
	private static QuestData.Status statusOf(QuestData.Quest quest)
	{
		if (quest.varp < 0 || quest.varp >= VarpDomain.activeVarps.length)
		{
			return QuestData.Status.UNKNOWN;
		}
		if (quest.varbit >= 0 && VarbitTypeList.archive == null)
		{
			return QuestData.Status.UNKNOWN;
		}
		final int raw = quest.varbit >= 0
			? VarpDomain.getVarbit(quest.varbit)
			: VarpDomain.activeVarps[quest.varp];
		return quest.statusOf(raw);
	}

	/**
	 * One quest's box: the name on its own line in the journal's colour, what
	 * state it is in underneath. Two lines because the sidebar is 225 pixels
	 * wide and quest names are long.
	 */
	private JPanel box(Row row)
	{
		// Step 944: Quest Helper style single-line row - coloured quest name and a
		// start-arrow button on the right. The active quest is highlighted.
		final String questName = row.quest.name;
		final boolean active = questName.equals(guideQuest) || QuestPlaces.isSelected(questName);
		final JPanel box = new JPanel(new BorderLayout(4, 0));
		box.setBackground(active ? ColorScheme.DARKER_GRAY_HOVER_COLOR : ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 4));
		box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		final JLabel name = new JLabel(questName);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(row.colour);
		name.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		final JButton arrow = new JButton();
		if (START_ICON != null)
		{
			arrow.setIcon(START_ICON);
		}
		else
		{
			arrow.setText(">");
		}
		arrow.setFont(FontManager.getRunescapeSmallFont());
		arrow.setForeground(LINK_COLOR);
		arrow.setBackground(active ? ColorScheme.DARKER_GRAY_HOVER_COLOR : ColorScheme.DARKER_GRAY_COLOR);
		arrow.setBorder(new EmptyBorder(1, 2, 1, 2));
		arrow.setBorderPainted(false);
		arrow.setContentAreaFilled(false);
		arrow.setFocusPainted(false);
		arrow.setOpaque(false);
		arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		arrow.addActionListener(event -> openRow(questName));

		box.add(name, BorderLayout.CENTER);
		box.add(arrow, BorderLayout.EAST);

		final MouseAdapter click = new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent event)
			{
				if (event.getClickCount() == 1)
				{
					openRow(questName);
				}
			}
		};
		box.addMouseListener(click);
		name.addMouseListener(click);

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 1, 0));
		final int height = Math.max(22, box.getPreferredSize().height);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, height + 1));
		holder.add(box, BorderLayout.CENTER);
		rowQuests.put(holder, questName);
		rowQuests.put(box, questName);
		rowQuests.put(name, questName);
		rowQuests.put(arrow, questName);
		return holder;
	}

	/** Opens a quest from its list row and marks its start. */
	private void openRow(String quest)
	{
		QuestPlaces.select(quest);
		activateGuide(quest);
	}

	/**
	 * The order of the rows inside a state group. Every order breaks a tie by
	 * name, so the list never jumps around between two equal quests.
	 */
	public static Comparator<QuestData.Quest> comparator(QuestSort sort)
	{
		final Comparator<QuestData.Quest> byName = Comparator.comparing(quest -> quest.name);
		if (sort == QuestSort.POINTS_MOST)
		{
			return Comparator.comparingInt((QuestData.Quest quest) -> quest.questPoints).reversed()
				.thenComparing(byName);
		}
		if (sort == QuestSort.POINTS_FEWEST)
		{
			return Comparator.comparingInt((QuestData.Quest quest) -> quest.questPoints).thenComparing(byName);
		}
		return byName;
	}

	/** The starting place's label in lower case, or "" for a quest without one. */
	public static String placeWords(String questName)
	{
		final QuestPlaces.Place place = QuestPlaces.of(questName);
		return place == null ? "" : place.label.toLowerCase(java.util.Locale.ROOT);
	}

	/**
	 * Whether a quest passes the filter box, ignoring where it starts.
	 */
	public static boolean matches(String query, String name, QuestData.Status status)
	{
		return matches(query, name, status, "");
	}

	/**
	 * Whether a quest passes the filter box. The text is split into words and
	 * every word must appear in the quest's name, in the words of its state
	 * ("in progress", "not started", "complete") or in the quest's starting place
	 * as the row's Map line names it, so "cook" filters by name, "progress" by
	 * state, "varrock" by where the quest begins, and "cook progress" by both.
	 */
	public static boolean matches(String query, String name, QuestData.Status status, String placeText)
	{
		final String text = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
		if (text.isEmpty())
		{
			return true;
		}
		final String nameText = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
		final String statusText = statusWords(status);
		final String place = placeText == null ? "" : placeText.toLowerCase(java.util.Locale.ROOT);
		for (String word : text.split("\\s+"))
		{
			if (!nameText.contains(word) && !statusText.contains(word) && !place.contains(word))
			{
				return false;
			}
		}
		return true;
	}

	/** The words a state is filtered by, matching the text the rows show. */
	public static String statusWords(QuestData.Status status)
	{
		switch (status)
		{
			case COMPLETE:
				return "complete done";
			case IN_PROGRESS:
				return "in progress started";
			case NOT_STARTED:
				return "not started";
			default:
				return "unknown";
		}
	}

	/** "2 of 5 lines crossed out" from the sheet, or null when it has not been read. */
	public static String progressText(String questName)
	{
		final int total = QuestSheet.stepCount(questName);
		if (total <= 0)
		{
			return null;
		}
		return QuestSheet.doneCount(questName) + " of " + total + " lines crossed out";
	}

	private static String stateText(Row row)
	{
		final String points = row.quest.questPoints == 1
			? "1 quest point"
			: row.quest.questPoints + " quest points";
		switch (row.status)
		{
			case COMPLETE:
				return "Complete, " + points;
			case IN_PROGRESS:
				return "In progress, " + points;
			case NOT_STARTED:
				return "Not started, " + points;
			default:
				return "State unknown";
		}
	}

	private static Color colourOf(QuestData.Status status)
	{
		switch (status)
		{
			case COMPLETE:
				return COMPLETE_COLOR;
			case IN_PROGRESS:
				return IN_PROGRESS_COLOR;
			case NOT_STARTED:
				return ROW_NOT_STARTED;
			default:
				return MUTED_COLOR;
		}
	}

	/**
	 * Draws the quest whose journal sheet was read last: its title and the lines
	 * the game has not crossed out. Hidden until a sheet has been opened, because
	 * the server sends this prose only on opening (see QuestSheet).
	 */
	private void renderSheet()
	{
		final String title = QuestSheet.lastTitle();
		final List<String> lines = QuestSheet.lastLines();
		final java.util.List<String> doneLines = title == null
			? java.util.Collections.<String>emptyList()
			: QuestSheet.doneLines(title);
		final String signature = title + "|" + lines + "|" + doneLines + "|"
			+ progressText(title == null ? "" : title)
			+ "|" + QuestPlaces.isSelected(title == null ? "" : title);
		if (signature.equals(lastSheetSignature))
		{
			return;
		}
		lastSheetSignature = signature;
		// A tracked quest shows its steps under its own row, so the block is only
		// for the quests this table does not list (84 of 149 on this server).
		final boolean show = title != null && !title.isEmpty() && !lines.isEmpty()
			&& !TRACKED.contains(title);
		sheetBlock.setVisible(show);
		if (!show)
		{
			sheetBlock.removeAll();
			return;
		}
		sheetBlock.removeAll();
		addSheetLine("Journal: " + title, TEXT_COLOR, true);
		final String progress = progressText(title);
		if (progress != null)
		{
			addSheetLine(progress, LINK_COLOR, true);
		}
		for (String line : lines)
		{
			addSheetLine(line, MUTED_COLOR, false);
		}
		if (!doneLines.isEmpty())
		{
			addSheetLine("Crossed out:", DIM_COLOR, true);
			for (String line : doneLines)
			{
				addDoneLine(line);
			}
			final int more = QuestSheet.doneCount(title) - doneLines.size();
			if (more > 0)
			{
				addSheetLine("- " + more + " more", DIM_COLOR, false);
			}
		}
		if (QuestPlaces.of(title) != null)
		{
			addMapLine(sheetBlock, title);
		}
		sheetBlock.revalidate();
		sheetBlock.repaint();
	}

	/** One crossed-out journal line, greyed and struck through like the game's own. */
	private void addDoneLine(String text)
	{
		final JLabel label = new JLabel(wrapStruck(text, SHEET_COLS));
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(DIM_COLOR);
		label.setAlignmentX(LEFT_ALIGNMENT);
		sheetBlock.add(label);
	}

	private void addSheetLine(String text, Color colour, boolean heading)
	{
		final JLabel label = new JLabel(heading
			? "<html>" + escape(text) + "</html>"
			: wrap(text, SHEET_COLS));
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(colour);
		label.setAlignmentX(LEFT_ALIGNMENT);
		sheetBlock.add(label);
	}

	/**
	 * Wraps journal prose to the sidebar's width on word boundaries. Swing's own
	 * HTML wrapping broke words in the middle when the label was narrower than the
	 * style width, so the breaks are made here instead.
	 */
	static String wrap(String text, int columns)
	{
		return "<html>" + wrapInner(text, columns) + "</html>";
	}

	/** The same wrapping with the whole block struck through, for done lines. */
	public static String wrapStruck(String text, int columns)
	{
		return "<html><s>" + wrapInner(text, columns) + "</s></html>";
	}

	/** The escaped, line-broken body that both wrappers put inside their tags. */
	private static String wrapInner(String text, int columns)
	{
		final StringBuilder out = new StringBuilder();
		int length = 0;
		for (String word : text.trim().split("\\s+"))
		{
			if (word.isEmpty())
			{
				continue;
			}
			if (length > 0 && length + 1 + word.length() > columns)
			{
				out.append("<br>");
				length = 0;
			}
			else if (length > 0)
			{
				out.append(' ');
				length++;
			}
			out.append(escape(word));
			length += word.length();
		}
		return out.toString();
	}

	/**
	 * The panel's one-line hint about what is clickable. Without it nothing in the
	 * panel says that rows and the journal block mark a quest on the ground and the
	 * minimap - the only other clue is the hand cursor.
	 */
	public static String clickHint(String openSheet, boolean hasPlace)
	{
		if (openSheet == null || openSheet.isEmpty())
		{
			return "Open a quest's journal sheet and its steps appear here.";
		}
		if (!hasPlace)
		{
			return "";
		}
		return "Click a row, or this block, to mark that quest on the ground and the minimap.";
	}

	/** The line naming a quest's starting place on the map. */
	private void addMapLine(JPanel parent, String questName)
	{
		final QuestPlaces.Place place = QuestPlaces.of(questName);
		final boolean marked = QuestPlaces.isSelected(questName);
		final JLabel link = new JLabel(wrap((marked ? "Marked: " : "Map: ") + place.label,
			SHEET_COLS - 2));
		link.setFont(FontManager.getRunescapeSmallFont());
		link.setForeground(LINK_COLOR);
		link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		link.setAlignmentX(LEFT_ALIGNMENT);
		parent.add(link);
		if (DEBUG)
		{
			SwingUtilities.invokeLater(() -> System.err.println("questlist: map label "
				+ place.quest + " bounds=" + link.getBounds() + " showing=" + link.isShowing()
				+ " parent=" + parent.getBounds()));
		}
	}

	/** The header's line for the marked quest, with how far away it is. */
	private static String markedText()
	{
		final QuestPlaces.Place place = QuestPlaces.selected();
		if (place == null)
		{
			return "";
		}
		// Step 620: when the mark fell back to the quest's start because this step has no
		// tile of its own, the header says so, so the player is not sent to the start as if
		// that were where this step happens.
		final String noTile = place.label != null && place.label.endsWith(NO_TILE)
			? " (this step has no tile)" : "";
		if (PlayerList.self == null)
		{
			return "<br><br>Marked: " + place.quest + noTile;
		}
		final int playerX = Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = Camera.originY + (PlayerList.self.yFine >> 7);
		return "<br><br>Marked: " + place.quest + " - "
			+ escape(QuestPlaces.whereText(place, playerX, playerY, Player.plane)) + noTile;
	}

	/** One journal line under a quest's row, wrapped and muted. */
	private static void addStep(JPanel box, String text)
	{
		final JLabel step = new JLabel(wrap(text, SHEET_COLS - 2));
		step.setFont(FontManager.getRunescapeSmallFont());
		step.setForeground(MUTED_COLOR);
		step.setAlignmentX(LEFT_ALIGNMENT);
		box.add(step);
	}

	/** HTML-escapes a quest line so a stray angle bracket cannot eat the label. */
	private static String escape(String text)
	{
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	/** One line of the list. */
	private static final class Row
	{
		final QuestData.Quest quest;
		final QuestData.Status status;
		final Color colour;

		Row(QuestData.Quest quest, QuestData.Status status)
		{
			this.quest = quest;
			this.status = status;
			this.colour = colourOf(status);
		}
	}
}
