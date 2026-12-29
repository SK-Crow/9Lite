/*
 * 9Lite quest sheet reading (not RuneLite code).
 *
 * <p>When a quest name is clicked in the game's journal, 2009scape's
 * `Quest.drawJournal` fills interface 275 with that quest's journal prose: the
 * situation, then one line per thing to do, and a line is struck through once it
 * is done (`Quest.line` writes `---.../--` as black `<str>` text). That prose is
 * the only per-stage quest text this server has - it is never sent as state, only
 * when the sheet is opened - so it cannot be read whenever the panel likes.</p>
 *
 * <p>This class therefore reads the sheet while it is open and remembers the
 * lines that are not yet struck out, keyed by the quest name in the sheet's title.
 * The Quest List panel then keeps showing "to do" lines for a quest after the
 * sheet is closed, which is the step-guidance half of a quest helper, sourced
 * from the game rather than invented here.</p>
 *
 * <p>Nothing is written to the interface: the sheet belongs to the game (see
 * `PROGRESS.md` step 365, where rewriting the journal's rows was retracted).</p>
 */
package net.runelite.client.plugins.questlist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rt4.Component;
import rt4.InterfaceList;

public final class QuestSheet
{
	/** The interface 2009scape draws a quest's journal sheet into (`Quest.JOURNAL_COMPONENT`). */
	public static final int INTERFACE = 275;

	/**
	 * How many un-struck lines are kept per quest. Step 571 raised this from 4: a guide
	 * step whose journal line came later than the first four could carry no phrase, and
	 * the sheet block only shows for quests the panel does not list, so nothing on
	 * screen changed for the tracked quests.
	 */
	private static final int MAX_LINES = 12;

	/** How many struck-out lines are kept per quest, for the journal block. 571: 6 to 12. */
	private static final int MAX_DONE = 12;

	/** The sheet's title child ("ifquestname"). */
	private static final int TITLE_CHILD = 2;

	/**
	 * First child that can carry journal prose. The server clears 0..310 before it
	 * draws a sheet (`Quest.drawJournal`), so nothing stale survives, and quests
	 * start their text at different children - Black Knights' Fortress begins in
	 * the qj1..qj8 range that a start at 12 cut in half.
	 */
	private static final int FIRST_LINE_CHILD = 4;

	/** Quest name -> the lines the journal has not crossed out, in sheet order. */
	private static final Map<String, List<String>> CACHE = new HashMap<>();

	/** Quest name -> how many of the sheet's prose lines the game has struck out. */
	private static final Map<String, Integer> DONE = new HashMap<>();

	/** Quest name -> how many prose lines the sheet had, struck out or not. */
	private static final Map<String, Integer> TOTAL = new HashMap<>();

	/** Quest name -> the lines the game has crossed out, in sheet order. */
	private static final Map<String, List<String>> DONE_LINES = new HashMap<>();

	/** The sheet read most recently, which is what the panel shows. */
	private static String lastTitle;
	private static List<String> lastLines = Collections.emptyList();
	private static List<String> lastDoneLines = Collections.emptyList();

	private QuestSheet()
	{
	}

	/**
	 * Reads the open sheet, if there is one, and remembers its un-struck lines.
	 * Returns true when a sheet was read, which is what the debug line and the
	 * self test ask for.
	 */
	public static boolean remember()
	{
		final String title = title();
		final List<String> lines = openLines();
		final int[] counts = openCounts();
		if (title == null || title.isEmpty() || lines.isEmpty())
		{
			return false;
		}
		remember(title, lines, openDoneLines(), counts[0], counts[1]);
		return true;
	}

	/**
	 * Remembers a sheet's lines under a quest name. Called by {@link #remember()}
	 * with what is on screen, and by the self test with a made-up sheet.
	 */
	public static void remember(String title, List<String> lines)
	{
		remember(title, lines, java.util.Collections.<String>emptyList(), 0, lines.size());
	}

	/**
	 * Remembers a sheet's un-struck lines and how many of its prose lines the game
	 * had already crossed out, which is the quest's own count of finished steps.
	 */
	public static void remember(String title, List<String> lines, int done, int total)
	{
		remember(title, lines, java.util.Collections.<String>emptyList(), done, total);
	}

	/**
	 * Remembers a sheet: its un-struck lines, the lines the game crossed out (for
	 * the journal block), and the counts.
	 */
	public static void remember(String title, List<String> lines, List<String> doneLines, int done, int total)
	{
		CACHE.put(title, lines);
		DONE_LINES.put(title, doneLines);
		DONE.put(title, done);
		TOTAL.put(title, total);
		lastTitle = title;
		lastLines = lines;
		lastDoneLines = doneLines;
	}

	/** The lines the game has crossed out on a remembered quest's sheet. */
	public static List<String> doneLines(String questName)
	{
		final List<String> done = DONE_LINES.get(questName);
		return done == null ? Collections.emptyList() : done;
	}

	/** The crossed-out lines of the sheet read most recently. */
	public static List<String> lastDoneLines()
	{
		return lastDoneLines;
	}

	/** How many of a remembered quest's journal steps the game has struck out. */
	public static int doneCount(String questName)
	{
		final Integer done = DONE.get(questName);
		return done == null ? 0 : done;
	}

	/** How many prose lines a remembered quest's sheet had. */
	public static int stepCount(String questName)
	{
		final Integer total = TOTAL.get(questName);
		return total == null ? 0 : total;
	}

	/**
	 * Counts a sheet's prose lines: {done, total}. A line counts when it is prose
	 * (not a blank or an unfilled "qjN") and counts as done when the game wrote it
	 * with a strike-through (see {@link #struck}).
	 */
	public static int[] counts(List<String> taggedLines)
	{
		int done = 0;
		int total = 0;
		for (String raw : taggedLines)
		{
			if (raw == null || !isProse(strip(raw)))
			{
				continue;
			}
			total++;
			if (struck(raw))
			{
				done++;
			}
		}
		return new int[] {done, total};
	}

	/** The un-struck lines remembered for a quest, or an empty list. */
	public static List<String> cached(String questName)
	{
		final List<String> lines = CACHE.get(questName);
		return lines == null ? Collections.emptyList() : lines;
	}

	/** The title of the sheet read most recently, or null before any sheet is opened. */
	public static String lastTitle()
	{
		return lastTitle;
	}

	/** The un-struck lines of the sheet read most recently. */
	public static List<String> lastLines()
	{
		return lastLines;
	}

	/** How many quests have remembered lines; used by the self test. */
	public static int cachedCount()
	{
		return CACHE.size();
	}

	/** The open sheet's title, colour tags stripped, or null when no sheet is open. */
	public static String title()
	{
		final Component[] sheet = sheet();
		if (sheet == null || TITLE_CHILD >= sheet.length || sheet[TITLE_CHILD] == null
			|| sheet[TITLE_CHILD].text == null)
		{
			return null;
		}
		return strip(sheet[TITLE_CHILD].text.toString());
	}

	/** The open sheet's prose lines that are not struck out, in order. */
	public static List<String> openLines()
	{
		final Component[] sheet = sheet();
		final List<String> out = new ArrayList<>();
		if (sheet == null)
		{
			return out;
		}
		for (int i = FIRST_LINE_CHILD; i < sheet.length && out.size() < MAX_LINES; i++)
		{
			final Component child = sheet[i];
			if (child == null || child.text == null)
			{
				continue;
			}
			for (String piece : pieces(child.text.toString()))
			{
				if (out.size() >= MAX_LINES)
				{
					break;
				}
				if (!struck(piece))
				{
					out.add(piece);
				}
			}
		}
		return out;
	}

	/**
	 * Splits one child's text into its sentences, each tagged `<str>` when the game
	 * drew it through. Step 570: a child can hold both a crossed-out sentence and a
	 * to-do one - The Tourist Trap writes its whole journal in one call - so judging
	 * the whole child as struck put its to-do lines on the wrong side and made the
	 * journal rule skip a step.
	 */
	public static List<String> pieces(String tagged)
	{
		final List<String> out = new ArrayList<>();
		if (tagged == null)
		{
			return out;
		}
		boolean through = false;
		int from = 0;
		int i = 0;
		while (i < tagged.length())
		{
			if (tagged.charAt(i) == '<')
			{
				final int close = tagged.indexOf('>', i);
				if (close < 0)
				{
					break;
				}
				final String tag = tagged.substring(i, close + 1);
				// The game's font starts a strike at <str> and clears it at the next
				// colour or effect tag, so a struck run ends at any other tag. That is
				// how a to-do sentence after a crossed-out one stays a to-do line.
				addPiece(out, tagged.substring(from, i), through);
				through = tag.equals("<str>");
				i = close + 1;
				from = i;
				continue;
			}
			i++;
		}
		addPiece(out, tagged.substring(from), through);
		return out;
	}

	private static void addPiece(List<String> out, String piece, boolean through)
	{
		final String line = strip(piece);
		if (isProse(line))
		{
			out.add(through ? "<str>" + line : line);
		}
	}

	/** The open sheet's crossed-out prose lines, in order, up to {@link #MAX_DONE}. */
	public static List<String> openDoneLines()
	{
		final Component[] sheet = sheet();
		final List<String> out = new ArrayList<>();
		if (sheet == null)
		{
			return out;
		}
		for (int i = FIRST_LINE_CHILD; i < sheet.length && out.size() < MAX_DONE; i++)
		{
			final Component child = sheet[i];
			if (child == null || child.text == null)
			{
				continue;
			}
			for (String piece : pieces(child.text.toString()))
			{
				if (out.size() >= MAX_DONE)
				{
					break;
				}
				if (struck(piece))
				{
					out.add(strip(piece));
				}
			}
		}
		return out;
	}

	/**
	 * Counts the open sheet's prose lines from the first prose child on. Unlike
	 * {@link #openLines} this does not stop at {@link #MAX_LINES}: the count is
	 * about the whole sheet.
	 */
	public static int[] openCounts()
	{
		final Component[] sheet = sheet();
		final List<String> raw = new ArrayList<>();
		if (sheet != null)
		{
			for (int i = FIRST_LINE_CHILD; i < sheet.length; i++)
			{
				if (sheet[i] != null && sheet[i].text != null)
				{
					raw.addAll(pieces(sheet[i].text.toString()));
				}
			}
		}
		return counts(raw);
	}

	/** The sheet's components, or null when no sheet is loaded. */
	private static Component[] sheet()
	{
		final Component[][] all = InterfaceList.components;
		if (all == null || INTERFACE < 0 || INTERFACE >= all.length)
		{
			return null;
		}
		final Component[] sheet = all[INTERFACE];
		if (sheet == null || sheet.length <= TITLE_CHILD)
		{
			return null;
		}
		return sheet;
	}

	/** True when the client has drawn this line through, i.e. the step is done. */
	public static boolean struck(String tagged)
	{
		return tagged != null && tagged.contains("<str>");
	}

	/**
	 * Whether a stripped line is journal prose rather than a placeholder. The
	 * cache's labels are the literal names "qj1".."qj48" until the server fills
	 * them, and blank children are the server clearing the sheet between quests.
	 * Step 895: achievement diaries are drawn into this same sheet and write a
	 * bare "*" after every task as a spacer (server AchievementDiary.open); it
	 * is layout, not a step, so it is hidden and not counted.
	 */
	public static boolean isProse(String line)
	{
		if (line == null)
		{
			return false;
		}
		final String trimmed = line.trim();
		if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("ifquestname") || trimmed.equals("*"))
		{
			return false;
		}
		return !trimmed.matches("qj[0-9]+");
	}

	/** Strips the colour and formatting tags the server writes, joining <br> splits with a space. */
	public static String strip(String tagged)
	{
		if (tagged == null)
		{
			return "";
		}
		String out = tagged.replace("<br>", " ");
		while (true)
		{
			final int open = out.indexOf('<');
			if (open < 0)
			{
				break;
			}
			final int close = out.indexOf('>', open);
			if (close < 0)
			{
				break;
			}
			out = out.substring(0, open) + out.substring(close + 1);
		}
		return out.replace("  ", " ").trim();
	}
}
