/*
 * 9Lite drops panel (not RuneLite code).
 *
 * A search box and the drop table of the NPC it names, read out of the resource
 * `tools/gen_drops.py` writes from the server's own drop data. RuneLite core has
 * no counterpart (the "Drops" plugin lives in its hub), so the layout is 9Lite's:
 * a field at the top, the matched NPC names under it, and - once exactly one name
 * is matched - that NPC's drops, always drops first, then the main table from the
 * most common to the rarest, then charm drops.
 *
 * Item names come from the client cache (`ObjTypeList`), which is also why the
 * panel can only resolve them after the cache has loaded.
 */
package net.runelite.client.plugins.drops;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import rt4.ObjType;
import rt4.ObjTypeList;

public final class DropsPanel extends PluginPanel
{
	/** How many names are listed as you type before asking for more letters. */
	private static final int MAX_NAME_ROWS = 12;
	/** How many drops of one NPC are shown. */
	private static final int MAX_DROP_ROWS = 80;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);
	private static final Color RARE_COLOR = new Color(0xFFC000);
	private static final Color ALWAYS_COLOR = new Color(0x9ACD9A);

	private final ConfigManager configManager;
	private final JTextField search = new JTextField();
	private final JPanel list = new JPanel();
	private final JLabel hint = new JLabel();

	/** The NPC whose menu entry is under the cursor, or null. */
	private String hovered;

	public DropsPanel(ConfigManager configManager)
	{
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setForeground(TEXT_COLOR);
		search.setCaretColor(TEXT_COLOR);
		search.setBorder(new EmptyBorder(4, 6, 4, 6));
		search.setFont(FontManager.getRunescapeSmallFont());
		net.runelite.client.ui.SearchFields.installClearKey(search);
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent event)
			{
				refresh();
			}

			@Override
			public void removeUpdate(DocumentEvent event)
			{
				refresh();
			}

			@Override
			public void changedUpdate(DocumentEvent event)
			{
				refresh();
			}
		});

		final JPanel top = new JPanel(new BorderLayout());
		top.setBackground(ColorScheme.DARK_GRAY_COLOR);
		top.setBorder(new EmptyBorder(8, 8, 4, 8));
		top.add(search, BorderLayout.CENTER);

		hint.setFont(FontManager.getRunescapeSmallFont());
		hint.setForeground(MUTED_COLOR);
		hint.setBorder(new EmptyBorder(6, 8, 6, 8));
		hint.setText("Type an NPC's name.");

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);

		final JPanel north = new JPanel();
		north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
		north.setBackground(ColorScheme.DARK_GRAY_COLOR);
		north.add(top);
		north.add(hint);

		add(north, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);
	}

	/** Rebuilds the list for whatever is in the search field. */
	public void refresh()
	{
		if (!SwingUtilities.isEventDispatchThread())
		{
			SwingUtilities.invokeLater(this::refresh);
			return;
		}
		final String query = search.getText();
		list.removeAll();
		if (hovered != null)
		{
			// A right-clicked NPC wins over the search box: the player is looking
			// at that one now, and the box keeps whatever they typed for later.
			render(hovered);
			return;
		}
		if (query.trim().isEmpty())
		{
			hint.setText("Type an NPC's name.");
			list.revalidate();
			list.repaint();
			return;
		}
		final List<String> matches = DropsData.search(query);
		if (matches.isEmpty())
		{
			hint.setText("No NPC with that name.");
			list.revalidate();
			list.repaint();
			return;
		}
		// An exact name (ignoring case) wins, so "Goblin" shows the drops rather
		// than the list of every NPC with "goblin" in its name.
		String chosen = null;
		for (String name : matches)
		{
			if (name.equalsIgnoreCase(query.trim()))
			{
				chosen = name;
				break;
			}
		}
		if (chosen == null && matches.size() == 1)
		{
			chosen = matches.get(0);
		}
		if (chosen == null)
		{
			hint.setText(matches.size() + " NPCs match.");
			for (int i = 0; i < Math.min(matches.size(), MAX_NAME_ROWS); i++)
			{
				final String name = matches.get(i);
				final int dropCount = DropsData.forName(name).size();
				list.add(row(name, dropCount + (dropCount == 1 ? " drop" : " drops"), TEXT_COLOR));
			}
			if (matches.size() > MAX_NAME_ROWS)
			{
				list.add(row("...", "keep typing", MUTED_COLOR));
			}
			list.revalidate();
			list.repaint();
			return;
		}

		render(chosen);
	}

	/** Puts one NPC's table in the list. */
	private void render(String name)
	{
		final List<DropsData.Drop> drops = DropsData.forName(name);
		final boolean showAlways = configManager.getConfig(DropsConfig.class).showAlwaysDrops();
		int shown = 0;
		int count = 0;
		for (DropsData.Drop drop : drops)
		{
			if (drop.kind == DropsData.Kind.ALWAYS && !showAlways)
			{
				continue;
			}
			count++;
		}
		list.removeAll();
		hint.setText(name + " - " + count + (count == 1 ? " drop" : " drops"));
		for (DropsData.Drop drop : drops)
		{
			if (drop.kind == DropsData.Kind.ALWAYS && !showAlways)
			{
				continue;
			}
			if (shown++ >= MAX_DROP_ROWS)
			{
				list.add(row("...", "and " + (count - MAX_DROP_ROWS) + " more", MUTED_COLOR));
				break;
			}
			list.add(dropRow(drop));
		}
		list.revalidate();
		list.repaint();
	}

	/** Follows the NPC under the cursor, or clears it when there is none. */
	public void setHovered(String name)
	{
		if (name == null ? hovered == null : name.equals(hovered))
		{
			return;
		}
		hovered = name;
		refresh();
	}

	private static JPanel dropRow(DropsData.Drop drop)
	{
		final String name = itemName(drop.itemId);
		final String amount = drop.amount();
		final String rate;
		final Color colour;
		if (drop.kind == DropsData.Kind.ALWAYS)
		{
			rate = "Always";
			colour = ALWAYS_COLOR;
		}
		else
		{
			rate = drop.oneIn <= 1 ? "Always" : "1/" + drop.oneIn;
			colour = drop.oneIn >= 1000 ? RARE_COLOR : TEXT_COLOR;
		}
		final String right = (drop.kind == DropsData.Kind.CHARM ? "charm " : "") + rate;
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel amountLabel = new JLabel(amount + " x " + name);
		amountLabel.setFont(FontManager.getRunescapeSmallFont());
		amountLabel.setForeground(colour);

		final JLabel rateLabel = new JLabel(right);
		rateLabel.setFont(FontManager.getRunescapeSmallFont());
		rateLabel.setForeground(MUTED_COLOR);

		box.add(amountLabel);
		box.add(rateLabel);

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	private static JPanel row(String left, String right, Color colour)
	{
		final JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(new EmptyBorder(4, 6, 4, 6));

		final JLabel name = new JLabel(left);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(colour);

		final JLabel detail = new JLabel(right);
		detail.setFont(FontManager.getRunescapeSmallFont());
		detail.setForeground(MUTED_COLOR);

		box.add(name);
		box.add(detail);

		final JPanel holder = new JPanel(new BorderLayout());
		holder.setBackground(ColorScheme.DARK_GRAY_COLOR);
		holder.setBorder(new EmptyBorder(0, 0, 2, 0));
		holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		holder.add(box, BorderLayout.CENTER);
		return holder;
	}

	/** The item's own name, or a plain placeholder until the cache is in. */
	private static String itemName(int itemId)
	{
		if (itemId == 0)
		{
			return "Nothing";
		}
		final ObjType type = ObjTypeList.get(itemId);
		return type == null || type.name == null ? "item " + itemId : type.name.toString();
	}
}
