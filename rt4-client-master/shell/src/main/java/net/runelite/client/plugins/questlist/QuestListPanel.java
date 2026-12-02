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
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import rt4.VarpDomain;

public final class QuestListPanel extends PluginPanel
{
	/** How often the list is rebuilt, in milliseconds. */
	private static final int REFRESH_MS = 2000;

	private static final Color COMPLETE_COLOR = new Color(0x00C000);
	private static final Color IN_PROGRESS_COLOR = new Color(0xFFC000);
	private static final Color NOT_STARTED_COLOR = new Color(0xE05050);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);

	private final ConfigManager configManager;
	private final JPanel list = new JPanel();
	private final JLabel header = new JLabel();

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

		add(header, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);

		refresh();

		// Self-refreshing like the farming panel: a quest stage changes rarely,
		// but nothing tells the shell about it, so the list re-reads the varps.
		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	/** Rebuilds the list from the quest varps. */
	public void refresh()
	{
		if (!SwingUtilities.isEventDispatchThread())
		{
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		final QuestListConfig config = configManager.getConfig(QuestListConfig.class);
		final List<Row> inProgress = new ArrayList<>();
		final List<Row> notStarted = new ArrayList<>();
		final List<Row> complete = new ArrayList<>();
		int points = 0;
		int done = 0;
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
		final Comparator<Row> byName = Comparator.comparing(row -> row.quest.name);
		inProgress.sort(byName);
		notStarted.sort(byName);
		complete.sort(byName);

		final int tracked = QuestData.QUESTS.length;
		header.setText("<html>" + done + " of " + tracked + " done, " + points
			+ (points == 1 ? " quest point" : " quest points") + "<br>"
			+ (QuestData.TOTAL_QUESTS - tracked)
			+ " more quests have no progress in this server build</html>");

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
		list.revalidate();
		list.repaint();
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
	private static JPanel box(Row row)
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

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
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
