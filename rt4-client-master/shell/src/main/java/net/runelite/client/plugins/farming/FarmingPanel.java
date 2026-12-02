/*
 * 9Lite farming panel (not RuneLite code).
 *
 * RuneLite's FarmingTabPanel is the behavioural reference: a scrollable list in
 * the sidebar, grouped under the farming region each patch belongs to, one box
 * per patch with the patch's name above and what is in it underneath, a patch
 * that is ready (or needs checking) in green and a diseased one in red. The
 * region headers and the grouping came in step 99; RuneLite's "next growth
 * tick" line is still left out, because the five-minute tick is the server's and
 * the client is not told when it lands.
 *
 * The panel refreshes itself on a timer: a patch changes state rarely, and the
 * countdown only moves in minutes, so rebuilding a few dozen labels every couple
 * of seconds costs nothing and keeps the numbers honest without the client
 * needing to fire an event for it.
 */
package net.runelite.client.plugins.farming;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import rt4.VarbitTypeList;
import rt4.VarpDomain;

public final class FarmingPanel extends PluginPanel {
	/** How often the list is rebuilt, in milliseconds. */
	private static final int REFRESH_MS = 2000;

	private static final Color READY_COLOR = new Color(0x00C000);
	private static final Color DISEASED_COLOR = new Color(0xFF4040);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);

	private final ConfigManager configManager;
	private final JPanel list = new JPanel();
	private final JLabel empty = new JLabel("Nothing planted.");

	public FarmingPanel(ConfigManager configManager) {
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		empty.setForeground(MUTED_COLOR);
		empty.setBorder(new EmptyBorder(10, 10, 10, 10));

		add(list, BorderLayout.NORTH);

		refresh();

		// Self-refreshing: the countdowns move even when nothing happens to the
		// player, so no game event drives this list.
		final Timer timer = new Timer(REFRESH_MS, event -> refresh());
		timer.setRepeats(true);
		timer.start();
	}

	/** Rebuilds the list from the patches' varbits, grouped by region. */
	public void refresh() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		if (VarbitTypeList.archive == null) {
			// The varbit table comes out of the cache; before that (the login
			// screen, or a client still loading) there is nothing to read.
			return;
		}
		final FarmingConfig config = configManager.getConfig(FarmingConfig.class);
		// RuneLite lists the regions alphabetically and the patches inside a region
		// growing first, so the map is sorted by key and each bucket by hand below.
		final Map<String, List<Row>> byRegion = new TreeMap<>();
		for (FarmingData.Patch patch : FarmingData.PATCHES) {
			final Row row = rowFor(patch, VarpDomain.getVarbit(patch.varbit), config.showWeedyPatches());
			if (row != null) {
				byRegion.computeIfAbsent(patch.region, key -> new ArrayList<>()).add(row);
			}
		}
		// The compost bins sit in their own region, next to the patches there.
		for (FarmingData.Bin bin : FarmingData.BINS) {
			final String text = FarmingData.binText(VarpDomain.getVarbit(bin.varbit));
			if (text != null) {
				byRegion.computeIfAbsent(bin.region, key -> new ArrayList<>())
					.add(new Row(bin.name, text, text.startsWith("Ready") ? READY_COLOR : TEXT_COLOR, true));
			}
		}
		list.removeAll();
		if (byRegion.isEmpty()) {
			list.add(empty);
			list.revalidate();
			list.repaint();
			return;
		}
		for (Map.Entry<String, List<Row>> region : byRegion.entrySet()) {
			final List<Row> rows = region.getValue();
			rows.sort(Comparator.comparing((Row row) -> row.idle).thenComparing(row -> row.patch));
			list.add(header(region.getKey()));
			for (Row row : rows) {
				list.add(box(row));
			}
		}
		list.revalidate();
		list.repaint();
	}

	/** What one patch's varbit says, or null when the patch should not be listed. */
	private static Row rowFor(FarmingData.Patch patch, int raw, boolean showWeedy) {
		if (raw == FarmingData.EMPTY) {
			return showWeedy ? new Row(patch.name, "Empty", MUTED_COLOR, true) : null;
		}
		if (raw >= 0 && raw <= FarmingData.WEEDS) {
			return showWeedy ? new Row(patch.name, "Weeds", MUTED_COLOR, true) : null;
		}
		FarmingData.State state = FarmingData.parse(patch.kind, raw);
		if (state == null) {
			state = FarmingData.parseGrown(patch.kind, raw);
		}
		if (state == null) {
			return showWeedy ? new Row(patch.name, "State " + raw, MUTED_COLOR, true) : null;
		}
		final String name = state.crop.name;
		if (state.diseased) {
			return new Row(patch.name, name + " (diseased)", DISEASED_COLOR, false);
		}
		final int stagesLeft = state.crop.stages - state.stage;
		if (stagesLeft == 0) {
			// A tree or bush is not picked at this point: it is checked with the
			// secateurs first (RuneLite says "Check health" too).
			return new Row(patch.name,
				FarmingData.checkable(patch.kind) ? name + " (check health)" : name + " (ready)",
				READY_COLOR, false);
		}
		if (stagesLeft < 0) {
			if ("TREE_PATCH".equals(patch.kind) && state.stage == state.crop.stages + 1) {
				return new Row(patch.name, name + " (grown)", READY_COLOR, false);
			}
			if ("TREE_PATCH".equals(patch.kind) && state.stage == state.crop.stages + 2) {
				return new Row(patch.name, name + " (stump, regrows)", TEXT_COLOR, false);
			}
			if ("FRUIT_TREE_PATCH".equals(patch.kind) && state.stage == 25) {
				return new Row(patch.name, name + " (chopped, regrows)", TEXT_COLOR, false);
			}
			return showWeedy ? new Row(patch.name, name + " (state " + raw + ")", TEXT_COLOR, true) : null;
		}
		final int minutes = stagesLeft * FarmingData.stageMinutes(patch.kind);
		return new Row(patch.name, name + " (" + duration(minutes) + ")", TEXT_COLOR, false);
	}

	/** A region's heading, the way RuneLite's farming tab labels each group. */
	private static JPanel header(String region) {
		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(8, 4, 2, 4));
		final JLabel label = new JLabel(region);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(TEXT_COLOR);
		holder.add(label, BorderLayout.WEST);
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		return holder;
	}

	/**
	 * One patch's box: the patch on its own line and what is in it underneath,
	 * in the state's colour. Two lines rather than one because the sidebar is 225
	 * pixels wide - patch names and "Potato seed (1h 20m)" together do not fit on
	 * one line, and Swing would ellipsise the part that matters.
	 */
	private static JPanel box(Row row) {
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel patch = new JLabel(row.patch);
		patch.setFont(FontManager.getRunescapeSmallFont());
		patch.setForeground(MUTED_COLOR);

		final JLabel crop = new JLabel(row.crop);
		crop.setFont(FontManager.getRunescapeSmallFont());
		crop.setForeground(row.colour);

		box.add(patch);
		box.add(crop);

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	/** RuneLite's own wording for a countdown: "12m", "1h 20m". */
	private static String duration(int minutes) {
		if (minutes <= 0) {
			return "ready";
		}
		if (minutes < 60) {
			return minutes + "m";
		}
		final int hours = minutes / 60;
		final int rest = minutes % 60;
		return rest == 0 ? hours + "h" : hours + "h " + rest + "m";
	}

	/** One line of the list. */
	private static final class Row {
		final String patch;
		final String crop;
		final Color colour;
		final boolean idle;

		Row(String patch, String crop, Color colour, boolean idle) {
			this.patch = patch;
			this.crop = crop;
			this.colour = colour;
			this.idle = idle;
		}
	}
}
