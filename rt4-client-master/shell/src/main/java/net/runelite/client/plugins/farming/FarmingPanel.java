/*
 * 9Lite farming panel (not RuneLite code).
 *
 * RuneLite's FarmingTabPanel is the behavioural reference: a scrollable list in
 * the sidebar, grouped under the farming region each patch belongs to, one box
 * per patch with the patch's name above and what is in it underneath, a patch
 * that is ready (or needs checking) in green and a diseased one in red. The
 * region headers and the grouping came in step 99. RuneLite's farming tabs are
 * the pages across the top (step 662): All, Herb, Tree, Fruit, Special, Flower,
 * Allotment, Bush and Hops, each showing only its patch types. RuneLite's "next
 * growth tick" line is still left out, because the five-minute tick is the
 * server's and the client is not told when it lands.
 *
 * The panel refreshes itself on a timer: a patch changes state rarely, and the
 * countdown only moves in minutes, so rebuilding a few dozen labels every couple
 * of seconds costs nothing and keeps the numbers honest without the client
 * needing to fire an event for it.
 */
package net.runelite.client.plugins.farming;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.StableListPanel;
import rt4.Camera;
import rt4.Player;
import rt4.PlayerList;
import rt4.VarbitTypeList;
import rt4.VarpDomain;

public final class FarmingPanel extends PluginPanel {
	/** How often the list is rebuilt, in milliseconds. */
	private static final int REFRESH_MS = 2000;
	/** Config key for the patches the player has clicked; not a settings row. */
	private static final String ATTUNED_KEY = "attuned";
	/** Hidden config keys for the server-side compost and protection the client learns from chat. */
	private static final String COMPOST_PREFIX = "compost_";
	private static final String PROTECTED_PREFIX = "protected_";

	private static final Color READY_COLOR = new Color(0x00C000);
	private static final Color DISEASED_COLOR = new Color(0xFF4040);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);

	private final ConfigManager configManager;
	private final StableListPanel list = new StableListPanel();
	private final JLabel empty = new JLabel("Nothing planted.");
	private final JPanel tabBar = new JPanel(new GridLayout(0, 3, 4, 4));
	private final List<TabButton> tabButtons = new ArrayList<>();
	private Tab activeTab = Tab.ALL;
	/** Varbits of patches and bins the player has clicked. */
	private final Set<Integer> attuned = new HashSet<>();
	/** Compost state per patch varbit ("compost" or "supercompost"), learned from chat. */
	private final Map<Integer, String> compost = new HashMap<>();
	/** Patch varbits a gardener is protecting, learned from the inspect or Pay message. */
	private final Set<Integer> protectedPatches = new HashSet<>();

	public FarmingPanel(ConfigManager configManager) {
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		empty.setForeground(MUTED_COLOR);
		empty.setBorder(new EmptyBorder(10, 10, 10, 10));

		tabBar.setBackground(ColorScheme.DARK_GRAY_COLOR);
		tabBar.setBorder(new EmptyBorder(6, 6, 4, 6));
		final ButtonGroup group = new ButtonGroup();
		for (Tab tab : Tab.values()) {
			final JToggleButton button = new JToggleButton(tab.label);
			button.setFont(FontManager.getRunescapeSmallFont());
			button.setFocusPainted(false);
			button.setBorderPainted(false);
			button.setOpaque(true);
			button.setContentAreaFilled(true);
			button.setMargin(new Insets(2, 2, 2, 2));
			button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			button.setToolTipText(tab.tooltip);
			button.addActionListener((ActionEvent event) -> {
				activeTab = tab;
				updateTabStyle();
				refresh();
			});
			group.add(button);
			tabBar.add(button);
			tabButtons.add(new TabButton(tab, button));
		}
		updateTabStyle();
		loadAttuned();
		loadExtras();

		add(tabBar, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);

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
		final boolean onlyAttuned = config.onlyShowAttuned();
		final boolean showWeedy = config.showWeedyPatches();
		// RuneLite's nearby list: the patches in the map square the player is in,
		// with their own "Nearby" heading above the alphabetical region list.
		final int playerX = PlayerList.self == null ? 0 : Camera.originX + (PlayerList.self.xFine >> 7);
		final int playerY = PlayerList.self == null ? 0 : Camera.originY + (PlayerList.self.yFine >> 7);
		final boolean havePlayer = PlayerList.self != null;
		final List<Row> nearbyRows = new ArrayList<>();
		// RuneLite lists the regions alphabetically and the patches inside a region
		// growing first, so the map is sorted by key and each bucket by hand below.
		final Map<String, List<Row>> byRegion = new TreeMap<>();
		for (FarmingData.Patch patch : FarmingData.PATCHES) {
			if (onlyAttuned && !attuned.contains(patch.varbit)) {
				continue;
			}
			if (!activeTab.matches(patch.kind)) {
				continue;
			}
			final Row row = rowFor(patch, VarpDomain.getVarbit(patch.varbit), showWeedy,
				FarmingExtras.note(compost.get(patch.varbit), protectedPatches.contains(patch.varbit)));
			if (row == null) {
				continue;
			}
			if (havePlayer && FarmingExtras.isNearby(patch.regionId, playerX, playerY)) {
				nearbyRows.add(row);
			} else {
				byRegion.computeIfAbsent(patch.region, key -> new ArrayList<>()).add(row);
			}
		}
		// The compost bins belong to the special patches, as in RuneLite's farming tab.
		if (activeTab.showsBins()) {
			for (FarmingData.Bin bin : FarmingData.BINS) {
				if (onlyAttuned && !attuned.contains(bin.varbit)) {
					continue;
				}
				final String text = FarmingData.binText(VarpDomain.getVarbit(bin.varbit));
				if (text == null) {
					continue;
				}
				final Row row = new Row(bin.name, text, text.startsWith("Ready") ? READY_COLOR : TEXT_COLOR, true, "");
				if (havePlayer && FarmingExtras.isNearby(bin.regionId, playerX, playerY)) {
					nearbyRows.add(row);
				} else {
					byRegion.computeIfAbsent(bin.region, key -> new ArrayList<>()).add(row);
				}
			}
		}
		list.beginRefresh();
		if (nearbyRows.isEmpty() && byRegion.isEmpty()) {
			empty.setText(onlyAttuned ? "No patches clicked yet." : "Nothing planted.");
			list.add(empty);
			list.endRefresh();
			return;
		}
		if (!nearbyRows.isEmpty()) {
			nearbyRows.sort(Comparator.comparing((Row row) -> row.idle).thenComparing(row -> row.patch));
			list.add(header("Nearby"));
			for (Row row : nearbyRows) {
				list.add(box(row));
			}
		}
		for (Map.Entry<String, List<Row>> region : byRegion.entrySet()) {
			final List<Row> rows = region.getValue();
			rows.sort(Comparator.comparing((Row row) -> row.idle).thenComparing(row -> row.patch));
			list.add(header(region.getKey()));
			for (Row row : rows) {
				list.add(box(row));
			}
		}
		list.endRefresh();
	}

	/** What one patch's varbit says, or null when the patch should not be listed. */
	private static Row rowFor(FarmingData.Patch patch, int raw, boolean showWeedy, String note) {
		if (raw == FarmingData.EMPTY) {
			return showWeedy ? new Row(patch.name, "Empty", MUTED_COLOR, true, note) : null;
		}
		if (raw >= 0 && raw <= FarmingData.WEEDS) {
			return showWeedy ? new Row(patch.name, "Weeds", MUTED_COLOR, true, note) : null;
		}
		FarmingData.State state = FarmingData.parse(patch.kind, raw);
		if (state == null) {
			state = FarmingData.parseGrown(patch.kind, raw);
		}
		if (state == null) {
			return showWeedy ? new Row(patch.name, "State " + raw, MUTED_COLOR, true, note) : null;
		}
		final String name = state.crop.name;
		if (state.diseased) {
			return new Row(patch.name, name + " (diseased)", DISEASED_COLOR, false, note);
		}
		final int stagesLeft = state.crop.stages - state.stage;
		if (stagesLeft == 0) {
			// A tree or bush is not picked at this point: it is checked with the
			// secateurs first (RuneLite says "Check health" too).
			return new Row(patch.name,
				FarmingData.checkable(patch.kind) ? name + " (check health)" : name + " (ready)",
				READY_COLOR, false, note);
		}
		if (stagesLeft < 0) {
			if ("TREE_PATCH".equals(patch.kind) && state.stage == state.crop.stages + 1) {
				return new Row(patch.name, name + " (grown)", READY_COLOR, false, note);
			}
			if ("TREE_PATCH".equals(patch.kind) && state.stage == state.crop.stages + 2) {
				return new Row(patch.name, name + " (stump, regrows)", TEXT_COLOR, false, note);
			}
			if ("FRUIT_TREE_PATCH".equals(patch.kind) && state.stage == 25) {
				return new Row(patch.name, name + " (chopped, regrows)", TEXT_COLOR, false, note);
			}
			return showWeedy ? new Row(patch.name, name + " (state " + raw + ")", TEXT_COLOR, true, note) : null;
		}
		final int minutes = stagesLeft * FarmingData.stageMinutes(patch.kind);
		return new Row(patch.name, name + " (" + duration(minutes) + ")", TEXT_COLOR, false, note);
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
		if (!row.note.isEmpty()) {
			final JLabel note = new JLabel(row.note);
			note.setFont(FontManager.getRunescapeSmallFont());
			note.setForeground(MUTED_COLOR);
			box.add(note);
		}

		final int height = row.note.isEmpty() ? 44 : 60;
		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	/** Loads the clicked patches saved in the config, for the attunement switch. */
	private void loadAttuned() {
		attuned.clear();
		final String saved = configManager.getConfiguration(FarmingConfig.GROUP, ATTUNED_KEY);
		if (saved == null || saved.isEmpty()) {
			return;
		}
		for (String part : saved.split(",")) {
			try {
				attuned.add(Integer.parseInt(part.trim()));
			} catch (NumberFormatException ignored) {
				// A hand-edited bad value is skipped, not fatal.
			}
		}
	}

	/** Loads the saved compost and protection states. */
	private void loadExtras() {
		compost.clear();
		protectedPatches.clear();
		for (FarmingData.Patch patch : FarmingData.PATCHES) {
			loadExtra(patch.varbit);
		}
		for (FarmingData.Bin bin : FarmingData.BINS) {
			loadExtra(bin.varbit);
		}
	}

	private void loadExtra(int varbit) {
		final String state = configManager.getConfiguration(FarmingConfig.GROUP, COMPOST_PREFIX + varbit);
		if (state != null && !state.isEmpty()) {
			compost.put(varbit, state);
		}
		if ("true".equals(configManager.getConfiguration(FarmingConfig.GROUP, PROTECTED_PREFIX + varbit))) {
			protectedPatches.add(varbit);
		}
	}

	/** Sets a patch's compost from a chat message, or clears it when empty. */
	public void setCompost(int varbit, String state) {
		if (!FarmingData.isTrackedVarbit(varbit)) {
			return;
		}
		if (state == null || state.isEmpty()) {
			compost.remove(varbit);
			configManager.unsetConfiguration(FarmingConfig.GROUP, COMPOST_PREFIX + varbit);
		} else {
			compost.put(varbit, state);
			configManager.setConfiguration(FarmingConfig.GROUP, COMPOST_PREFIX + varbit, state);
		}
		refresh();
	}

	/** Sets or clears a patch's gardener protection. */
	public void setProtected(int varbit, boolean on) {
		if (!FarmingData.isTrackedVarbit(varbit)) {
			return;
		}
		if (on) {
			protectedPatches.add(varbit);
			configManager.setConfiguration(FarmingConfig.GROUP, PROTECTED_PREFIX + varbit, "true");
		} else {
			protectedPatches.remove(varbit);
			configManager.unsetConfiguration(FarmingConfig.GROUP, PROTECTED_PREFIX + varbit);
		}
		refresh();
	}

	/** Clears both compost and protection for a patch (digging it up). */
	public void clearExtras(int varbit) {
		if (compost.remove(varbit) != null) {
			configManager.unsetConfiguration(FarmingConfig.GROUP, COMPOST_PREFIX + varbit);
		}
		if (protectedPatches.remove(varbit)) {
			configManager.unsetConfiguration(FarmingConfig.GROUP, PROTECTED_PREFIX + varbit);
		}
		refresh();
	}

	/** Records a patch or bin the player clicked, and redraws when needed. */
	public void markAttuned(int varbit) {
		if (!attuned.add(varbit)) {
			return;
		}
		final StringBuilder joined = new StringBuilder();
		for (Integer id : attuned) {
			if (joined.length() > 0) {
				joined.append(',');
			}
			joined.append(id);
		}
		configManager.setConfiguration(FarmingConfig.GROUP, ATTUNED_KEY, joined.toString());
		refresh();
	}

	/** Paints the selected page, so the active tab stands out like RuneLite's. */
	private void updateTabStyle() {
		for (TabButton tabButton : tabButtons) {
			final boolean selected = tabButton.tab == activeTab;
			tabButton.button.setBackground(selected
				? ColorScheme.MEDIUM_GRAY_COLOR
				: ColorScheme.DARKER_GRAY_COLOR);
			tabButton.button.setForeground(selected ? TEXT_COLOR : MUTED_COLOR);
		}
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

	/**
	 * RuneLite's farming tabs: one page for each patch type, in the order of its
	 * Time Tracking tabs, with an All page first for the flat list this panel had
	 * before. The kind names are 2009scape's patch types from `FarmingData`.
	 */
	private enum Tab {
		ALL("All", "All patches", (String[]) null),
		HERB("Herb", "Herb patches", "HERB_PATCH"),
		TREE("Tree", "Tree and spirit tree patches", "TREE_PATCH", "SPIRIT_TREE_PATCH"),
		FRUIT("Fruit", "Fruit tree and calquat patches", "FRUIT_TREE_PATCH", "CALQUAT_TREE_PATCH"),
		SPECIAL("Special", "Special patches and compost bins", "BELLADONNA_PATCH", "CACTUS_PATCH",
			"EVIL_TURNIP_PATCH", "MUSHROOM_PATCH"),
		FLOWER("Flower", "Flower patches", "FLOWER_PATCH"),
		ALLOTMENT("Allotment", "Allotment patches", "ALLOTMENT"),
		BUSH("Bush", "Bush patches", "BUSH_PATCH"),
		HOPS("Hops", "Hops patches", "HOPS_PATCH");

		final String label;
		final String tooltip;
		private final String[] kinds;

		Tab(String label, String tooltip, String... kinds) {
			this.label = label;
			this.tooltip = tooltip;
			this.kinds = kinds;
		}

		boolean matches(String kind) {
			if (kinds == null) {
				return true;
			}
			for (String inTab : kinds) {
				if (inTab.equals(kind)) {
					return true;
				}
			}
			return false;
		}

		boolean showsBins() {
			return this == ALL || this == SPECIAL;
		}
	}

	/** One page button. */
	private static final class TabButton {
		final Tab tab;
		final JToggleButton button;

		TabButton(Tab tab, JToggleButton button) {
			this.tab = tab;
			this.button = button;
		}
	}

	/** One line of the list. */
	private static final class Row {
		final String patch;
		final String crop;
		final Color colour;
		final boolean idle;
		final String note;

		Row(String patch, String crop, Color colour, boolean idle, String note) {
			this.patch = patch;
			this.crop = crop;
			this.colour = colour;
			this.idle = idle;
			this.note = note == null ? "" : note;
		}
	}
}
