/*
 * 9Lite commands panel (not RuneLite code).
 *
 * RuneLite has no equivalent - its commands are typed in the chatbox - so this
 * is 9Lite's own panel, in the shape the Drops and Shop panels use: a field at
 * the top, then a list.
 *
 * The field takes a server command without the `::` (or with it; the plugin
 * strips it) and sends it through the same path the chatbox uses. Below it is
 * the server's own `::to` list, one button per destination, so a test account
 * can be moved around without typing: that list is generated from
 * `ServerConstants.TELEPORT_DESTINATIONS` by `tools/gen_teleports.py`.
 *
 * The status line says "Queued", not "Sent": the command is written on the next
 * game tick, and the panel cannot see whether the server accepted it - the
 * answer appears in the game's own chat, as it does for the chatbox.
 */
package net.runelite.client.plugins.commands;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public final class CommandPanel extends PluginPanel {
	private static final Color MUTED_COLOR = new Color(0xA0A0A0);

	private final CommandPlugin plugin;
	private final JTextField field = new JTextField();
	private final JLabel status = new JLabel(" ");

	public CommandPanel(CommandPlugin plugin) {
		this.plugin = plugin;

		setBackground(ColorScheme.DARK_GRAY_COLOR);
		final JPanel rows = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		rows.setBackground(ColorScheme.DARK_GRAY_COLOR);

		final JLabel title = new JLabel("Commands");
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		rows.add(title);

		final JLabel hint = new JLabel("<html>Runs a server command, the same as typing it in chat. "
			+ "The server must allow it - the local test world makes new players admins.</html>");
		hint.setForeground(MUTED_COLOR);
		hint.setFont(FontManager.getRunescapeSmallFont());
		rows.add(hint);

		rows.add(buildCommandRow());

		status.setForeground(MUTED_COLOR);
		status.setFont(FontManager.getRunescapeSmallFont());
		rows.add(status);

		final JLabel teleports = new JLabel("Teleports (" + TeleportData.all().size() + ")");
		teleports.setForeground(Color.WHITE);
		teleports.setFont(FontManager.getRunescapeSmallFont());
		rows.add(teleports);

		final JPanel grid = new JPanel(new GridLayout(0, 2, 4, 4));
		grid.setBackground(ColorScheme.DARK_GRAY_COLOR);
		for (TeleportData.Teleport place : TeleportData.all()) {
			grid.add(button(place.label(), () -> run("to " + place.name, "::to " + place.name)));
		}
		rows.add(grid);

		add(rows, BorderLayout.CENTER);
	}

	/** The command field and its Send button. */
	private JPanel buildCommandRow() {
		final JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);

		field.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		field.setForeground(Color.WHITE);
		field.setCaretColor(Color.WHITE);
		field.setBorder(new EmptyBorder(4, 6, 4, 6));
		field.setFont(FontManager.getRunescapeSmallFont());
		field.setToolTipText("Command without the ::, for example: to lumbridge");
		// Enter sends, as it does in the game's own chat line.
		field.addActionListener(event -> sendTyped());
		row.add(field, BorderLayout.CENTER);

		final JButton send = button("Send", this::sendTyped);
		send.setPreferredSize(new Dimension(52, 22));
		row.add(send, BorderLayout.EAST);
		return row;
	}

	private void sendTyped() {
		final String text = field.getText();
		if (text.trim().isEmpty()) {
			return;
		}
		run(text, text.trim().startsWith("::") ? text.trim() : "::" + text.trim());
	}

	/** Sends one command and says what was queued. */
	private void run(String command, String shown) {
		plugin.send(command);
		status.setText("Queued " + shown);
	}

	/** A flat RuneLite-style button: dark fill, white small text, no chrome. */
	private static JButton button(String text, Runnable action) {
		final JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setForeground(Color.WHITE);
		button.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		button.setFocusPainted(false);
		button.setBorderPainted(false);
		button.setOpaque(true);
		button.setMargin(new java.awt.Insets(2, 4, 2, 4));
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		button.addActionListener((ActionEvent event) -> action.run());
		return button;
	}
}
