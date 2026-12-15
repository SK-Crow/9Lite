/*
 * 9Lite loot tracker panel (not RuneLite code).
 *
 * The layout is RuneLite's LootTrackerPanel with RuneLite's LootTrackerBox: a top
 * box with the loot sprite and two lines, "Total count: N" and "Total value: X",
 * then one box per loot source - the NPC's name in white, its level ("(lvl-2)")
 * or "x 3" when several kills are folded into the box, the value in grey on the
 * right - and under it the items in a five-a-row grid, each cell the item's own
 * sprite with the amount drawn on it, exactly as RuneLite's `ItemManager` image
 * carries the quantity. There is no item text line and no second source name:
 * one box per NPC, the way RuneLite draws it.
 *
 * The action strip above the overall box is RuneLite's too: the expand/collapse
 * all button, then the grouped and single-kill view buttons, drawn with
 * RuneLite's own icons. The hidden-items button is left out because ignored
 * items are never recorded here, so there is nothing to show or hide.
 */
package net.runelite.client.plugins.loottracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import net.runelite.client.item.ItemIcons;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.LiteIcons;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.SwingUtil;

public final class LootTrackerPanel extends PluginPanel {
	/** RuneLite's LootTrackerBox packs five item sprites into a row. */
	private static final int ITEMS_PER_ROW = 5;
	/** One inventory sprite's slot, so the grid lines up whatever the item's size. */
	private static final int CELL_WIDTH = 36;
	private static final int CELL_HEIGHT = 32;
	private static final int TITLE_PADDING = 5;
	/** Coins carry their own value; RuneLite draws no price lines for them. */
	private static final int COINS = 995;
	private static final String RESET_ALL_WARNING_TEXT =
		"<html>This will permanently delete <b>all</b> loot.</html>";
	private static final String RESET_CURRENT_WARNING_TEXT =
		"This will permanently delete \"%s\" loot.";
	private static final String RESET_ONE_WARNING_TEXT =
		"This will delete one kill.";

	private static final ImageIcon SINGLE_LOOT_VIEW;
	private static final ImageIcon SINGLE_LOOT_VIEW_FADED;
	private static final ImageIcon SINGLE_LOOT_VIEW_HOVER;
	private static final ImageIcon GROUPED_LOOT_VIEW;
	private static final ImageIcon GROUPED_LOOT_VIEW_FADED;
	private static final ImageIcon GROUPED_LOOT_VIEW_HOVER;
	private static final ImageIcon COLLAPSE_ICON;
	private static final ImageIcon EXPAND_ICON;
	private static final ImageIcon BACK_ARROW_ICON;
	private static final ImageIcon BACK_ARROW_ICON_HOVER;

	private final JLabel overallCount = new JLabel();
	private final JLabel overallValue = new JLabel();
	private final JPanel overallPanel = new JPanel();
	private final JPanel actionsPanel = new JPanel();
	private final JPanel boxPanel = new JPanel();
	private final JPanel layoutPanel = new JPanel();
	private final PluginErrorPanel errorPanel = new PluginErrorPanel();

	private final JButton collapseBtn = new JButton();
	private final JRadioButton singleLootBtn = new JRadioButton();
	private final JRadioButton groupedLootBtn = new JRadioButton();
	private final JLabel detailsTitle = new JLabel();
	private final JButton backBtn = new JButton();

	/** The boxes currently shown, so Expand All / Collapse All can reach them. */
	private final List<LootBox> boxes = new ArrayList<>();

	/**
	 * {@code -D9lite.lootPanelShot=<file>} writes the panel to that PNG once, the
	 * first time it has all its icons. It is how the panel is checked and
	 * photographed without a display: the sidebar is 225 px wide there too.
	 * {@code -D9lite.lootPanelView=single},
	 * {@code -D9lite.lootPanelCollapsed=true} and
	 * {@code -D9lite.lootPanelDetails=<NPC>} exist only to photograph the other
	 * view states in the same way.
	 */
	private static final String SHOT_PATH = System.getProperty("9lite.lootPanelShot");
	private static final boolean SHOT_SINGLE =
		"single".equalsIgnoreCase(System.getProperty("9lite.lootPanelView"));
	private static final boolean SHOT_COLLAPSED =
		Boolean.getBoolean("9lite.lootPanelCollapsed");
	private static final String SHOT_DETAILS = System.getProperty("9lite.lootPanelDetails");
	private boolean shotWritten;

	/** Grouped view is RuneLite's default and starts selected. */
	private boolean groupLoot = !SHOT_SINGLE;
	/** RuneLite's detail view: only boxes of this NPC title, or null for all. */
	private String currentView = SHOT_DETAILS == null || SHOT_DETAILS.isEmpty() ? null : SHOT_DETAILS;

	private final LootTrackerPlugin plugin;

	static {
		final BufferedImage singleLootImg = ImageUtil.loadImageResource(
			LootTrackerPanel.class, "/net/runelite/client/plugins/loottracker/single_loot_icon.png");
		final BufferedImage groupedLootImg = ImageUtil.loadImageResource(
			LootTrackerPanel.class, "/net/runelite/client/plugins/loottracker/grouped_loot_icon.png");
		final BufferedImage collapseImg = ImageUtil.loadImageResource(
			LootTrackerPanel.class, "/net/runelite/client/plugins/loottracker/collapsed.png");
		final BufferedImage expandedImg = ImageUtil.loadImageResource(
			LootTrackerPanel.class, "/net/runelite/client/plugins/loottracker/expanded.png");
		final BufferedImage backArrowImg = ImageUtil.loadImageResource(
			LootTrackerPanel.class, "/net/runelite/client/plugins/loottracker/back_icon.png");

		SINGLE_LOOT_VIEW = new ImageIcon(singleLootImg);
		SINGLE_LOOT_VIEW_FADED = new ImageIcon(ImageUtil.alphaOffset(singleLootImg, -180));
		SINGLE_LOOT_VIEW_HOVER = new ImageIcon(ImageUtil.alphaOffset(singleLootImg, -220));

		GROUPED_LOOT_VIEW = new ImageIcon(groupedLootImg);
		GROUPED_LOOT_VIEW_FADED = new ImageIcon(ImageUtil.alphaOffset(groupedLootImg, -180));
		GROUPED_LOOT_VIEW_HOVER = new ImageIcon(ImageUtil.alphaOffset(groupedLootImg, -220));

		COLLAPSE_ICON = new ImageIcon(collapseImg);
		EXPAND_ICON = new ImageIcon(expandedImg);

		BACK_ARROW_ICON = new ImageIcon(backArrowImg);
		BACK_ARROW_ICON_HOVER = new ImageIcon(ImageUtil.alphaOffset(backArrowImg, -180));
	}

	LootTrackerPanel(LootTrackerPlugin plugin) {
		super();
		this.plugin = plugin;

		setBorder(new EmptyBorder(6, 6, 6, 6));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());

		layoutPanel.setLayout(new BoxLayout(layoutPanel, BoxLayout.Y_AXIS));
		layoutPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(layoutPanel, BorderLayout.NORTH);

		// RuneLite's top box: a sprite on the left, two lines of totals beside it.
		overallPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallPanel.setLayout(new BorderLayout());
		overallPanel.setBorder(new EmptyBorder(8, 10, 8, 10));
		overallPanel.setVisible(false);

		final JLabel icon = new JLabel(new ImageIcon(
			LiteIcons.forPlugin("loottracker", "/net/runelite/client/plugins/loottracker/panel_icon.png")));
		icon.setBorder(new EmptyBorder(0, 0, 0, 10));

		final JPanel overallInfo = new JPanel();
		overallInfo.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		overallInfo.setLayout(new GridLayout(2, 1));
		overallInfo.setBorder(new EmptyBorder(2, 0, 2, 0));

		overallCount.setFont(FontManager.getRunescapeSmallFont());
		overallValue.setFont(FontManager.getRunescapeSmallFont());
		overallInfo.add(overallCount);
		overallInfo.add(overallValue);

		overallPanel.add(icon, BorderLayout.WEST);
		overallPanel.add(overallInfo, BorderLayout.CENTER);

		final JMenuItem reset = new JMenuItem("Reset All");
		reset.addActionListener(e -> {
			final String warning = currentView == null
				? RESET_ALL_WARNING_TEXT
				: String.format(RESET_CURRENT_WARNING_TEXT, currentView);
			if (confirmReset(overallPanel, warning)) {
				if (currentView == null) {
					plugin.reset();
				} else {
					plugin.resetTitle(currentView);
				}
			}
		});
		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(reset);
		overallPanel.setComponentPopupMenu(popupMenu);

		boxPanel.setLayout(new BoxLayout(boxPanel, BoxLayout.Y_AXIS));
		boxPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		actionsPanel.setLayout(new BorderLayout());
		actionsPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		actionsPanel.setPreferredSize(new Dimension(0, 30));
		actionsPanel.setBorder(new EmptyBorder(5, 5, 5, 10));
		actionsPanel.setVisible(false);

		// RuneLite's detail view header: back arrow and the NPC's name on the
		// left, the view controls on the right.
		final JPanel leftTitleContainer = new JPanel(new BorderLayout(5, 0));
		leftTitleContainer.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		detailsTitle.setForeground(Color.WHITE);
		detailsTitle.setText(currentView == null ? "" : currentView);
		SwingUtil.removeButtonDecorations(backBtn);
		backBtn.setIcon(BACK_ARROW_ICON);
		backBtn.setRolloverIcon(BACK_ARROW_ICON_HOVER);
		backBtn.setVisible(currentView != null);
		backBtn.addActionListener(ev -> {
			currentView = null;
			backBtn.setVisible(false);
			detailsTitle.setText("");
			rebuild();
		});
		leftTitleContainer.add(backBtn, BorderLayout.WEST);
		leftTitleContainer.add(detailsTitle, BorderLayout.CENTER);
		actionsPanel.add(buildViewControls(), BorderLayout.EAST);
		actionsPanel.add(leftTitleContainer, BorderLayout.WEST);

		layoutPanel.add(actionsPanel);
		layoutPanel.add(overallPanel);
		layoutPanel.add(boxPanel);

		errorPanel.setContent("Loot tracker", "You have not received any loot yet.");
		add(errorPanel, BorderLayout.CENTER);

		refresh();
	}

	/**
	 * RuneLite's view controls: Collapse/Expand All, grouped view and single
	 * kill view, each with RuneLite's icon and tooltip.
	 */
	private JPanel buildViewControls() {
		final JPanel viewControls = new JPanel(new GridLayout(1, 3, 10, 0));
		viewControls.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		SwingUtil.removeButtonDecorations(collapseBtn);
		collapseBtn.setIcon(EXPAND_ICON);
		collapseBtn.setSelectedIcon(COLLAPSE_ICON);
		SwingUtil.addModalTooltip(collapseBtn, "Expand All", "Collapse All");
		collapseBtn.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		collapseBtn.setUI(new BasicButtonUI()); // substance breaks the layout
		collapseBtn.addActionListener(ev -> changeCollapse());
		viewControls.add(collapseBtn);

		SwingUtil.removeButtonDecorations(groupedLootBtn);
		groupedLootBtn.setIcon(GROUPED_LOOT_VIEW_FADED);
		groupedLootBtn.setRolloverIcon(GROUPED_LOOT_VIEW_HOVER);
		groupedLootBtn.setSelectedIcon(GROUPED_LOOT_VIEW);
		groupedLootBtn.setToolTipText("Group loot by source");
		groupedLootBtn.addActionListener(e -> changeGrouping(true));
		groupedLootBtn.setSelected(groupLoot);

		SwingUtil.removeButtonDecorations(singleLootBtn);
		singleLootBtn.setIcon(SINGLE_LOOT_VIEW_FADED);
		singleLootBtn.setRolloverIcon(SINGLE_LOOT_VIEW_HOVER);
		singleLootBtn.setSelectedIcon(SINGLE_LOOT_VIEW);
		singleLootBtn.setToolTipText("Show each kill separately");
		singleLootBtn.addActionListener(e -> changeGrouping(false));
		singleLootBtn.setSelected(!groupLoot);

		final ButtonGroup groupSingleGroup = new ButtonGroup();
		groupSingleGroup.add(singleLootBtn);
		groupSingleGroup.add(groupedLootBtn);

		viewControls.add(groupedLootBtn);
		viewControls.add(singleLootBtn);
		return viewControls;
	}

	@Override
	public void onActivate() {
		refresh();
	}

	/** Re-reads the plugin state. Safe to call from the tick thread. */
	public void refresh() {
		SwingUtilities.invokeLater(this::rebuild);
	}

	private void rebuild() {
		final LootTrackerConfig config = plugin.getConfig();
		final LootTrackerPriceType priceType = config.priceType();
		final boolean showPriceType = config.showPriceType();
		final List<LootRecord> matching = new ArrayList<>();
		int kills = 0;
		int geValue = 0;
		int haValue = 0;
		for (LootRecord record : plugin.getRecords()) {
			if (plugin.isEventIgnored(record.getTitle())) {
				continue;
			}
			if (currentView != null && !currentView.equals(record.getTitle())) {
				continue;
			}
			matching.add(record);
			kills += record.getKills();
			geValue += record.getTotalValue(LootTrackerPriceType.GRAND_EXCHANGE);
			haValue += record.getTotalValue(LootTrackerPriceType.HIGH_ALCHEMY);
		}
		final int value = priceType == LootTrackerPriceType.HIGH_ALCHEMY ? haValue : geValue;
		final List<LootGroup> groups = groupLoot
			? LootGroup.group(matching, LootGroup.PANEL_GROUPS, priceType)
			: LootGroup.single(matching, LootGroup.PANEL_GROUPS, priceType);
		final boolean empty = groups.isEmpty();
		// Both directions are unconditional: a rebuild can arrive before the panel
		// is first shown, when the flags still say nothing has changed. The action
		// strip stays up in detail view so the back arrow cannot disappear.
		actionsPanel.setVisible(!empty || currentView != null);
		overallPanel.setVisible(!empty);
		if (empty) {
			if (errorPanel.getParent() != this) {
				add(errorPanel, BorderLayout.CENTER);
			}
		} else if (errorPanel.getParent() == this) {
			remove(errorPanel);
		}

		// RuneLite's overall box: the kills behind the loot, and what it is worth.
		final String priceTypeLabel = showPriceType
			? (priceType == LootTrackerPriceType.HIGH_ALCHEMY ? "HA " : "GE ")
			: "";
		overallCount.setText(label("Total count: ", kills));
		overallValue.setText(label("Total " + priceTypeLabel + "value: ", value));
		overallValue.setToolTipText("<html>Total GE price: " + QuantityFormatter.formatNumber(geValue)
			+ "<br>Total HA price: " + QuantityFormatter.formatNumber(haValue) + "</html>");

		boxes.clear();
		boxPanel.removeAll();
		for (LootGroup group : groups) {
			final LootBox box = lootBox(group, priceType, showPriceType);
			boxes.add(box);
			boxPanel.add(box);
		}
		updateCollapseText();
		if (SHOT_COLLAPSED && !boxes.isEmpty() && !isAllCollapsed()) {
			changeCollapse();
		}
		boxPanel.revalidate();
		boxPanel.repaint();
		revalidate();
		repaint();
		writeShot(groups);
	}

	/** RuneLite's grouped/single switch, redrawing every box. */
	private void changeGrouping(boolean group) {
		groupLoot = group;
		(group ? groupedLootBtn : singleLootBtn).setSelected(true);
		rebuild();
	}

	/** RuneLite's Expand All / Collapse All switch. */
	private void changeCollapse() {
		final boolean isAllCollapsed = isAllCollapsed();
		for (LootBox box : boxes) {
			if (isAllCollapsed) {
				box.expand();
			} else if (!box.isCollapsed()) {
				box.collapse();
			}
		}
		updateCollapseText();
		boxPanel.revalidate();
		boxPanel.repaint();
	}

	private void updateCollapseText() {
		collapseBtn.setSelected(isAllCollapsed());
	}

	private boolean isAllCollapsed() {
		return boxes.stream().filter(LootBox::isCollapsed).count() == boxes.size();
	}

	/**
	 * One box, as RuneLite's LootTrackerBox draws it: a darker title strip with
	 * the source, its level or kill count, and its value, then the item grid.
	 */
	private LootBox lootBox(LootGroup group, LootTrackerPriceType priceType, boolean showPriceType) {
		final JPanel title = new JPanel();
		title.setLayout(new BoxLayout(title, BoxLayout.X_AXIS));
		title.setBackground(ColorScheme.DARKER_GRAY_COLOR.darker());
		title.setBorder(new EmptyBorder(7, 7, 7, 7));

		final JLabel name = new JLabel(group.getTitle());
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);
		// A minimum size of one pixel lets BoxLayout cut a long name short
		// instead of pushing the value off the box, as RuneLite does.
		name.setMinimumSize(new Dimension(1, name.getPreferredSize().height));
		title.add(name);

		title.add(Box.createRigidArea(new Dimension(TITLE_PADDING, 0)));
		final JLabel subTitle = new JLabel();
		subTitle.setFont(FontManager.getRunescapeSmallFont());
		subTitle.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		if (group.getKills() > 1) {
			subTitle.setText("x " + group.getKills());
			subTitle.setToolTipText(QuantityFormatter.formatNumber(group.getTotalValue() / group.getKills())
				+ " gp (average)");
		} else if (group.getSubTitle() != null) {
			subTitle.setText(group.getSubTitle());
		}
		title.add(subTitle);
		title.add(Box.createHorizontalGlue());
		title.add(Box.createRigidArea(new Dimension(TITLE_PADDING, 0)));

		// RuneLite's box value: plain by default, or prefixed GE: / HA: when the
		// Show price type option is on.
		final String pricePrefix = showPriceType
			? (priceType == LootTrackerPriceType.HIGH_ALCHEMY ? "HA: " : "GE: ")
			: "";
		final JLabel price = new JLabel(pricePrefix + QuantityFormatter.quantityToStackSize(group.getTotalValue()) + " gp");
		price.setFont(FontManager.getRunescapeSmallFont());
		price.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		price.setToolTipText(QuantityFormatter.formatNumber(group.getTotalValue()) + " gp");
		title.add(price);

		final LootBox box = new LootBox(title, itemGrid(group.getItems()));
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));

		// RuneLite's per-box Reset: grouped view deletes every kill of that
		// source, single view deletes just the one kill behind the box.
		final JMenuItem reset = new JMenuItem("Reset");
		reset.addActionListener(e -> {
			final String warning = groupLoot
				? String.format(RESET_CURRENT_WARNING_TEXT, group.getTitle())
				: RESET_ONE_WARNING_TEXT;
			if (!confirmReset(box, warning)) {
				return;
			}
			if (groupLoot) {
				plugin.resetTitle(group.getTitle());
			} else {
				plugin.resetRecord(group.getRecord());
			}
		});
		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(reset);

		// RuneLite's View details: filter the panel to this NPC and show the
		// back arrow beside its name.
		final JMenuItem details = new JMenuItem("View details");
		details.addActionListener(e -> {
			currentView = group.getTitle();
			detailsTitle.setText(currentView);
			backBtn.setVisible(true);
			rebuild();
		});
		popupMenu.add(details);
		box.setComponentPopupMenu(popupMenu);

		// RuneLite lets a left click on the box fold it up and open it again.
		box.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getButton() == MouseEvent.BUTTON1) {
					if (box.isCollapsed()) {
						box.expand();
					} else {
						box.collapse();
					}
					updateCollapseText();
					boxPanel.revalidate();
					boxPanel.repaint();
				}
			}
		});
		return box;
	}

	/**
	 * The items of a box: RuneLite's grid, five cells a row, one pixel apart, each
	 * cell the size of an inventory slot. The icon already carries the amount, so
	 * a cell is only a label with a picture and a tooltip.
	 */
	private static JPanel itemGrid(Map<Integer, Integer> items) {
		// A kill that dropped nothing still gets its box, so the grid keeps one
		// empty row rather than a zero-height panel.
		final int rows = Math.max(1, items.size() / ITEMS_PER_ROW + (items.size() % ITEMS_PER_ROW == 0 ? 0 : 1));
		final JPanel grid = new JPanel(new GridLayout(rows, ITEMS_PER_ROW, 1, 1));
		grid.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		final Iterator<Map.Entry<Integer, Integer>> iterator = items.entrySet().iterator();
		for (int i = 0; i < rows * ITEMS_PER_ROW; i++) {
			final JPanel slot = new JPanel();
			slot.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			if (iterator.hasNext()) {
				final Map.Entry<Integer, Integer> entry = iterator.next();
				final JLabel icon = new JLabel();
				icon.setPreferredSize(new Dimension(CELL_WIDTH, CELL_HEIGHT));
				icon.setHorizontalAlignment(SwingConstants.CENTER);
				icon.setVerticalAlignment(SwingConstants.CENTER);
				final BufferedImage image = ItemIcons.get(entry.getKey(), entry.getValue());
				if (image != null) {
					icon.setIcon(new ImageIcon(image));
				}
				icon.setToolTipText(toolTip(entry.getKey(), entry.getValue()));
				slot.add(icon);
			}
			grid.add(slot);
		}
		return grid;
	}

	/** RuneLite's item tooltip: the name and count, then the GE and alchemy totals. */
	private static String toolTip(int itemId, int quantity) {
		final String name = LootTrackerPlugin.itemName(itemId);
		final StringBuilder text = new StringBuilder("<html>");
		text.append(name == null ? "item " + itemId : name)
			.append(" x ").append(QuantityFormatter.formatNumber(quantity));
		if (itemId != COINS) {
			final int unit = ItemPrices.value(itemId);
			text.append("<br>GE: ").append(QuantityFormatter.quantityToStackSize((long) unit * quantity));
			if (quantity > 1) {
				text.append(" (").append(QuantityFormatter.quantityToStackSize(unit)).append(" ea)");
			}
			final int alch = ItemPrices.highAlchemy(itemId);
			if (alch > 0) {
				text.append("<br>HA: ").append(QuantityFormatter.quantityToStackSize((long) alch * quantity));
				if (quantity > 1) {
					text.append(" (").append(QuantityFormatter.quantityToStackSize(alch)).append(" ea)");
				}
			}
		}
		return text.append("</html>").toString();
	}

	/** RuneLite's two-tone label: grey for what the number is, white for the number. */
	private static String label(String prefix, int value) {
		return "<html><font color=#a5a5a5>" + prefix + "</font><font color=#ffffff>"
			+ QuantityFormatter.quantityToStackSize(value) + "</font></html>";
	}

	/** RuneLite's Reset confirmation dialog; No is the default button. */
	private static boolean confirmReset(Component parent, String message) {
		return JOptionPane.showOptionDialog(parent, message, "Are you sure?",
			JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
			null, new String[]{"Yes", "No"}, "No") == JOptionPane.YES_OPTION;
	}

	/**
	 * Writes the panel to the PNG named by {@code -D9lite.lootPanelShot}, once,
	 * and only when every cell has its icon - a picture of empty slots would not
	 * show what the panel looks like. The panel is laid out by hand at the
	 * sidebar's width because it may not be on screen at all.
	 */
	private void writeShot(List<LootGroup> groups) {
		if (SHOT_PATH == null || shotWritten || groups.isEmpty()) {
			return;
		}
		for (LootGroup group : groups) {
			for (Map.Entry<Integer, Integer> entry : group.getItems().entrySet()) {
				if (ItemIcons.get(entry.getKey(), entry.getValue()) == null) {
					return;
				}
			}
		}
		shotWritten = true;
		final int width = 225;
		layoutPanel.setSize(width, layoutPanel.getPreferredSize().height);
		layoutTree(layoutPanel);
		final java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
			width, layoutPanel.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
		final java.awt.Graphics2D graphics = image.createGraphics();
		layoutPanel.printAll(graphics);
		graphics.dispose();
		try {
			javax.imageio.ImageIO.write(image, "png", new java.io.File(SHOT_PATH));
			System.out.println("loot-panel-shot: " + SHOT_PATH + " " + width + "x" + layoutPanel.getHeight()
				+ " boxes=" + groups.size() + " value=" + plugin.getTotalValue()
				+ " view=" + (groupLoot ? "grouped" : "single")
				+ " collapsed=" + isAllCollapsed()
				+ " details=" + (currentView == null ? "-" : currentView)
				+ " price=" + (plugin.getConfig().priceType() == LootTrackerPriceType.HIGH_ALCHEMY ? "ha" : "ge")
				+ " showPrice=" + plugin.getConfig().showPriceType());
		} catch (java.io.IOException ex) {
			System.out.println("loot-panel-shot: could not write " + SHOT_PATH + ": " + ex);
		}
	}

	/** Lays out a container and everything inside it, without a window. */
	private static void layoutTree(java.awt.Container container) {
		container.doLayout();
		for (java.awt.Component child : container.getComponents()) {
			if (child instanceof java.awt.Container) {
				layoutTree((java.awt.Container) child);
			}
		}
	}

	/** A loot box that can fold its item grid away, like RuneLite's LootTrackerBox. */
	private static final class LootBox extends JPanel {
		private final JPanel title;
		private final JPanel items;

		private LootBox(JPanel title, JPanel items) {
			super(new BorderLayout(0, 1));
			this.title = title;
			this.items = items;
			setBackground(ColorScheme.DARK_GRAY_COLOR);
			setBorder(new EmptyBorder(5, 0, 0, 0));
			add(title, BorderLayout.NORTH);
			add(items, BorderLayout.CENTER);
		}

		private void collapse() {
			if (!isCollapsed()) {
				items.setVisible(false);
				applyDimmer(false);
			}
		}

		private void expand() {
			if (isCollapsed()) {
				items.setVisible(true);
				applyDimmer(true);
			}
		}

		private boolean isCollapsed() {
			return !items.isVisible();
		}

		private void applyDimmer(boolean brighten) {
			for (Component component : title.getComponents()) {
				final Color color = component.getForeground();
				component.setForeground(brighten ? color.brighter() : color.darker());
			}
		}
	}
}
