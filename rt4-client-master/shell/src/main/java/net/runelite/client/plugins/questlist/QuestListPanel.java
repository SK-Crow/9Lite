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
 * Only the quests the server actually tracks are listed: 21 of the 149 in its
 * enum carry a progress config. The rest are dialogue-only in this build, so
 * there is no state to show, and they are counted in the header instead of
 * filling the panel with rows that never change.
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
	private static final Color IN_PROGRESS_COLOR = new Color(0xFFC000);
	private static final Color NOT_STARTED_COLOR = new Color(0xE05050);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color LINK_COLOR = new Color(0xFFA030);
	private static final Color DIM_COLOR = new Color(0x707070);

	/** `-D9lite.debugQuestList=true` logs the panel's own mouse hits. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugQuestList");

	private final ConfigManager configManager;
	private final JTextField search = new JTextField();
	private final JPanel list = new JPanel();
	private final JLabel header = new JLabel();
	private final JPanel sheetBlock = new JPanel();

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

	/** The sheet whose opening last moved the marker, so a manual toggle stays put. */
	private String lastAutoMarked;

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
		final JPanel searchHolder = new JPanel(new BorderLayout());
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
					QuestPlaces.select(quest);
					refresh();
				}
			}
		});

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
		final QuestMarkMode markMode = configManager.getConfig(QuestListConfig.class).markMode();
		if (shouldAutoMark(markMode, openSheet, lastAutoMarked))
		{
			lastAutoMarked = openSheet;
			if (QuestPlaces.of(openSheet) != null)
			{
				QuestPlaces.setSelected(QuestPlaces.of(openSheet));
			}
		}
		renderSheet();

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
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel name = new JLabel(row.quest.name);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(row.colour);

		final JLabel state = new JLabel(stateText(row));
		state.setFont(FontManager.getRunescapeSmallFont());
		state.setForeground(TEXT_COLOR);

		box.add(name);
		box.add(state);

		// The journal's own count: how many of its to-do lines the game has
		// struck out, out of how many it listed.
		final String progress = progressText(row.quest.name);
		if (progress != null && row.status != QuestData.Status.COMPLETE)
		{
			final JLabel count = new JLabel(progress);
			count.setFont(FontManager.getRunescapeSmallFont());
			count.setForeground(LINK_COLOR);
			box.add(count);
		}

		// The game's own journal lines for this quest, read from its sheet this
		// session; a finished quest has nothing left to do, so it gets none.
		final List<String> steps = row.status == QuestData.Status.COMPLETE
			? java.util.Collections.<String>emptyList()
			: QuestSheet.cached(row.quest.name);
		final int shown = Math.min(steps.size(), ROW_STEPS);
		for (int i = 0; i < shown; i++)
		{
			addStep(box, "- " + steps.get(i));
		}
		if (steps.size() > shown)
		{
			addStep(box, "- " + (steps.size() - shown) + " more");
		}
		if (row.status != QuestData.Status.COMPLETE && QuestPlaces.of(row.quest.name) != null)
		{
			addMapLine(box, row.quest.name);
		}

		if (QuestPlaces.of(row.quest.name) != null)
		{
			// A cursor, not a tooltip: ToolTipManager gives a tooltipped component a
			// mouse listener of its own, which makes it the click target and stops
			// the panel's row handler from ever seeing the click (measured, step 374).
			box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		// The height comes from the box itself rather than a line count: the row
		// grew a progress line and a map line over the last steps, and the old
		// "44 pixels plus steps" allowance clipped the third line in half.
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height + 2));
		holder.add(box, BorderLayout.CENTER);
		rowQuests.put(holder, row.quest.name);
		return holder;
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
				return NOT_STARTED_COLOR;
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
		// for the quests this table does not list (128 of 149 on this server).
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
		sheetBlock.add(label);
	}

	private void addSheetLine(String text, Color colour, boolean heading)
	{
		final JLabel label = new JLabel(heading
			? "<html>" + escape(text) + "</html>"
			: wrap(text, SHEET_COLS));
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(colour);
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
	 * panel says that rows and the journal block put a quest on the minimap - the
	 * only other clue is the hand cursor.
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
		return "Click a row, or this block, to mark that quest on the minimap.";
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
		if (PlayerList.self == null)
		{
			return "<br><br>Marked: " + place.quest;
		}
		final int playerX = Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = Camera.originY + (PlayerList.self.yFine >> 7);
		return "<br><br>Marked: " + place.quest + " - "
			+ escape(QuestPlaces.whereText(place, playerX, playerY, Player.plane));
	}

	/** One journal line under a quest's row, wrapped and muted. */
	private static void addStep(JPanel box, String text)
	{
		final JLabel step = new JLabel(wrap(text, SHEET_COLS - 2));
		step.setFont(FontManager.getRunescapeSmallFont());
		step.setForeground(MUTED_COLOR);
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
