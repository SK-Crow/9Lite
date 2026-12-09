/*
 * 9Lite loot tracker panel (not RuneLite code).
 *
 * Same shape as RuneLite's LootTrackerPanel: a dark striped list of boxes, not a
 * list of timestamps. The top box sums the session (count and value), and under
 * it each source gets one box: the NPC's name in white, "x 2" when more than one
 * pickup is folded in, the value grey on the right, and the items below as the
 * game's own sprites in a five-a-row grid. A stack shows the amount written on
 * the sprite itself, exactly like RuneLite's item image and like the backpack -
 * there is no "3 x Coins (6 gp)" line anywhere.
 *
 * <p>The icons are RuneLite's look and RT4's picture: the image is the item's
 * inventory sprite at that quantity, drawn by {@link net.runelite.client.item.ItemIcons}
 * on the client thread and read here. A cell whose icon has not been drawn yet
 * stays empty, so the panel never blocks on the renderer.</p>
 */
package net.runelite.client.plugins.loottracker;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.item.ItemIcons;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.LiteIcons;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;
import net.runelite.client.util.QuantityFormatter;

public final class LootTrackerPanel extends PluginPanel {
	/** RuneLite packs five item sprites into a row of boxes. */
	private static final int ITEMS_PER_ROW = 5;
	/** One inventory sprite's slot, so the grid lines up whatever the item's size. */
	private static final int CELL_WIDTH = 36;
	private static final int CELL_HEIGHT = 32;
	private static final int TITLE_PADDING = 5;
	/** Coins carry their own value; RuneLite draws no price line for them. */
	private static final int COINS = 995;

	private final JLabel overallValue = new JLabel();
	private final JLabel overallCount = new JLabel();
	private final JPanel overallPanel = new JPanel();
	private final JPanel boxPanel = new JPanel();
	private final JPanel layoutPanel = new JPanel();
	private final PluginErrorPanel errorPanel = new PluginErrorPanel();

	/**
	 * {@code -D9lite.lootPanelShot=<file>} writes the panel to that PNG once, the
	 * first time it has all its icons. It is how the panel is checked and
	 * photographed without a display: the sidebar is 225 px wide there too.
	 */
	private static final String SHOT_PATH = System.getProperty("9lite.lootPanelShot");
	private boolean shotWritten;

	private final LootTrackerPlugin plugin;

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

		final JMenuItem reset = new JMenuItem("Reset");
		reset.addActionListener(e -> plugin.reset());
		final JPopupMenu popupMenu = new JPopupMenu();
		popupMenu.setBorder(new EmptyBorder(5, 5, 5, 5));
		popupMenu.add(reset);
		overallPanel.setComponentPopupMenu(popupMenu);

		boxPanel.setLayout(new BoxLayout(boxPanel, BoxLayout.Y_AXIS));
		boxPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		layoutPanel.add(overallPanel);
		layoutPanel.add(boxPanel);

		errorPanel.setContent("Loot tracker", "You have not received any loot yet.");
		add(errorPanel, BorderLayout.CENTER);

		refresh();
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
		final List<LootGroup> groups = LootGroup.group(plugin.getRecords(), LootGroup.PANEL_GROUPS);
		final boolean empty = groups.isEmpty();
		// Both directions are unconditional: a rebuild can arrive before the panel
		// is first shown, when the flags still say nothing has changed.
		overallPanel.setVisible(!empty);
		if (empty) {
			if (errorPanel.getParent() != this) {
				add(errorPanel, BorderLayout.CENTER);
			}
		} else if (errorPanel.getParent() == this) {
			remove(errorPanel);
		}

		overallCount.setText(label("Total count: ", plugin.getKillCount()));
		overallValue.setText(label("Total GE value: ", plugin.getTotalValue()));
		overallPanel.setToolTipText("<html>Loots picked up: " + QuantityFormatter.formatNumber(plugin.getLootCount())
			+ "<br>Kills with loot: " + QuantityFormatter.formatNumber(plugin.getKillCount())
			+ "<br>Total GE value: " + QuantityFormatter.formatNumber(plugin.getTotalValue()) + " gp</html>");

		boxPanel.removeAll();
		for (LootGroup group : groups) {
			boxPanel.add(lootBox(group));
		}
		boxPanel.revalidate();
		boxPanel.repaint();
		revalidate();
		repaint();
		writeShot(groups);
	}

	/**
	 * One box: a darker title strip with the source, its kills and its value, then
	 * the item grid. RuneLite draws the same three things in the same places.
	 */
	private JPanel lootBox(LootGroup group) {
		final JPanel box = new JPanel(new BorderLayout(0, 1));
		box.setBackground(ColorScheme.DARK_GRAY_COLOR);
		box.setBorder(new EmptyBorder(5, 0, 0, 0));

		final JPanel title = new JPanel();
		title.setLayout(new BoxLayout(title, BoxLayout.X_AXIS));
		title.setBackground(ColorScheme.DARKER_GRAY_COLOR.darker());
		title.setBorder(new EmptyBorder(7, 7, 7, 7));

		final JLabel name = new JLabel(group.getSource() == null ? "Loot" : group.getSource());
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(java.awt.Color.WHITE);
		// A minimum size of one pixel lets BoxLayout cut a long name short
		// instead of pushing the value off the box, as RuneLite does.
		name.setMinimumSize(new Dimension(1, name.getPreferredSize().height));
		title.add(name);

		title.add(Box.createRigidArea(new Dimension(TITLE_PADDING, 0)));
		if (group.getKills() > 1) {
			final JLabel kills = new JLabel("x " + group.getKills());
			kills.setFont(FontManager.getRunescapeSmallFont());
			kills.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			kills.setToolTipText("Average " + QuantityFormatter.formatNumber(group.getTotalValue() / group.getKills())
				+ " gp per pickup");
			title.add(kills);
		}
		title.add(Box.createHorizontalGlue());
		title.add(Box.createRigidArea(new Dimension(TITLE_PADDING, 0)));

		final int value = group.getTotalValue();
		final JLabel price = new JLabel("GE: " + QuantityFormatter.quantityToStackSize(value) + " gp");
		price.setFont(FontManager.getRunescapeSmallFont());
		price.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		price.setToolTipText(QuantityFormatter.formatNumber(value) + " gp");
		title.add(price);

		box.add(title, BorderLayout.NORTH);
		box.add(itemGrid(group.getItems()), BorderLayout.CENTER);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		return box;
	}

	/**
	 * The items of a box: RuneLite's grid, five cells a row, one pixel apart, each
	 * cell the size of an inventory slot. The icon already carries the amount, so
	 * a cell is only a label with a picture and a tooltip.
	 */
	private static JPanel itemGrid(Map<Integer, Integer> items) {
		final int rows = items.size() / ITEMS_PER_ROW + (items.size() % ITEMS_PER_ROW == 0 ? 0 : 1);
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
			+ QuantityFormatter.formatNumber(value) + "</font></html>";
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
				+ " boxes=" + groups.size() + " value=" + plugin.getTotalValue());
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
}
