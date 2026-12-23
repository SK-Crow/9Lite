/*
 * 9Lite first-run server dialog (not RuneLite code).
 *
 * The launchers copy a bundled config.json into a fresh data folder and leave a
 * 9lite-first-run flag beside it. On the next start the shell asks which server
 * to play on, writes the answer into ip_management and ip_address in
 * config.json (keeping every other key), and removes the flag. See
 * docs/QUESTIONS.md #12.
 */
package net.runelite.client.ui;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public final class LiteHostDialog {
	/** The host the bundled client/config.json ships with. */
	public static final String DEFAULT_HOST = "play.2009scape.org";
	/** File the launcher creates beside a freshly copied config.json. */
	public static final String FLAG_FILE = "9lite-first-run";
	/** Width the message wraps at, in pixels. */
	private static final int TEXT_WIDTH = 460;

	private LiteHostDialog() {
	}

	/** True when the launcher marked this data folder as a fresh install. */
	public static boolean promptPending(File dir) {
		return new File(dir, FLAG_FILE).isFile();
	}

	/** Removes the flag, whether the host was saved or skipped. */
	public static void finish(File dir) {
		final File flag = new File(dir, FLAG_FILE);
		if (flag.isFile() && !flag.delete()) {
			System.out.println("9Lite: could not remove " + flag);
		}
	}

	/** Reads ip_management from a config.json, or {@link #DEFAULT_HOST}. */
	public static String readHost(File configFile) {
		if (configFile == null || !configFile.isFile()) {
			return DEFAULT_HOST;
		}
		try (Reader reader = new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8)) {
			final JsonElement root = new JsonParser().parse(reader);
			if (root != null && root.isJsonObject()) {
				final JsonElement host = root.getAsJsonObject().get("ip_management");
				if (host != null && host.isJsonPrimitive() && !host.getAsString().trim().isEmpty()) {
					return host.getAsString().trim();
				}
			}
		} catch (Exception ex) {
			System.out.println("9Lite: could not read " + configFile + ": " + ex);
		}
		return DEFAULT_HOST;
	}

	/** A host name with only the characters a server name can hold. */
	public static boolean validHost(String host) {
		if (host == null) {
			return false;
		}
		final String trimmed = host.trim();
		if (trimmed.isEmpty() || trimmed.length() > 253) {
			return false;
		}
		for (int i = 0; i < trimmed.length(); i++) {
			final char c = trimmed.charAt(i);
			final boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
				|| c == '.' || c == '-' || c == '_';
			if (!ok) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Writes the host into ip_management and ip_address, leaving every other
	 * key as it was. A missing config.json gets the address and the default
	 * ports. Returns false for a bad host or a write error.
	 */
	public static boolean saveHost(File configFile, String host) {
		if (!validHost(host)) {
			return false;
		}
		final String trimmed = host.trim();
		JsonObject root = new JsonObject();
		if (configFile.isFile()) {
			try (Reader reader = new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8)) {
				final JsonElement parsed = new JsonParser().parse(reader);
				if (parsed != null && parsed.isJsonObject()) {
					root = parsed.getAsJsonObject();
				}
			} catch (Exception ex) {
				System.out.println("9Lite: could not parse " + configFile + ": " + ex);
				return false;
			}
		}
		root.addProperty("ip_management", trimmed);
		root.addProperty("ip_address", trimmed);
		if (!root.has("world")) {
			root.addProperty("world", 1);
		}
		if (!root.has("server_port")) {
			root.addProperty("server_port", 43594);
		}
		if (!root.has("wl_port")) {
			root.addProperty("wl_port", 43595);
		}
		if (!root.has("js5_port")) {
			root.addProperty("js5_port", 43595);
		}
		try (Writer writer = new OutputStreamWriter(new FileOutputStream(configFile), StandardCharsets.UTF_8)) {
			new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
			writer.write("\n");
		} catch (Exception ex) {
			System.out.println("9Lite: could not write " + configFile + ": " + ex);
			return false;
		}
		System.out.println("9Lite: server address set to " + trimmed + " in " + configFile.getPath());
		return true;
	}

	/**
	 * Builds the dialog on the calling thread. Save writes the typed host and
	 * removes the flag; Skip keeps the current config and removes the flag.
	 */
	public static JDialog create(Window owner, final File dir, final File configFile) {
		final JDialog dialog = new JDialog(owner, "9Lite - Server address");
		dialog.setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
		dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

		final JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);

		final JLabel title = new JLabel(wrapped("Which server do you want to play on?"));
		title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 2f));
		title.setAlignmentX(0f);
		text.add(title);
		text.add(Box.createVerticalStrut(10));

		final JLabel body = new JLabel(wrapped("Type the server address. Use " + DEFAULT_HOST
			+ " for the live server, or 127.0.0.1 for a game server on this computer. "
			+ "You can change it later in config.json in the 9Lite data folder."));
		body.setAlignmentX(0f);
		text.add(body);
		text.add(Box.createVerticalStrut(10));

		final JTextField field = new JTextField(readHost(configFile), 30);
		field.setAlignmentX(0f);
		field.setMaximumSize(field.getPreferredSize());
		text.add(field);
		text.add(Box.createVerticalStrut(6));

		final JLabel error = new JLabel(" ");
		error.setForeground(java.awt.Color.RED);
		error.setAlignmentX(0f);
		text.add(error);

		final JButton skip = new JButton("Skip");
		skip.addActionListener(event -> {
			System.out.println("9Lite: server address prompt skipped, keeping " + readHost(configFile));
			finish(dir);
			dialog.dispose();
		});
		final JButton save = new JButton("Save");
		save.addActionListener(event -> {
			if (saveHost(configFile, field.getText())) {
				finish(dir);
				dialog.dispose();
			} else {
				error.setText("Enter a host name, for example " + DEFAULT_HOST + " or 127.0.0.1.");
			}
		});
		final JPanel buttons = new JPanel(new BorderLayout(8, 0));
		buttons.setOpaque(false);
		final JPanel right = new JPanel();
		right.setOpaque(false);
		right.add(skip);
		right.add(save);
		buttons.add(right, BorderLayout.EAST);

		final JPanel content = new JPanel(new BorderLayout(0, 12));
		content.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
		content.add(text, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);

		dialog.setContentPane(content);
		dialog.getRootPane().setDefaultButton(save);
		dialog.pack();
		dialog.setResizable(false);
		dialog.setLocationRelativeTo(owner);
		return dialog;
	}

	/**
	 * Shows the dialog when the launcher left the first-run flag in {@code dir}.
	 * Blocks the caller until the player picks Save or Skip, so the game reads
	 * the chosen address when it starts.
	 */
	public static void promptIfFirstRun(final File dir) {
		if (!promptPending(dir)) {
			return;
		}
		final File configFile = new File(dir, "config.json");
		System.out.println("9Lite: first run, asking for the server address (current " + readHost(configFile) + ")");
		final Runnable task = () -> create(null, dir, configFile).setVisible(true);
		try {
			if (SwingUtilities.isEventDispatchThread()) {
				task.run();
			} else {
				SwingUtilities.invokeAndWait(task);
			}
		} catch (Exception ex) {
			System.out.println("9Lite: could not show the server address dialog: " + ex);
		}
	}

	/** A label body that wraps at {@link #TEXT_WIDTH}, with the text escaped. */
	private static String wrapped(String text) {
		final String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
			.replace("\n", "<br>");
		return "<html><body style='width:" + TEXT_WIDTH + "px'>" + escaped + "</body></html>";
	}
}
