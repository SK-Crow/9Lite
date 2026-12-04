/*
 * 9Lite error popup (not RuneLite code).
 *
 * RT4's browser build explained a fatal error by navigating to
 * error_game_<name>.ws. There is no browser here, so the shell has to say it in
 * a window: this is the dialog the client's fatal-error hook opens.
 */
package net.runelite.client.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public final class LiteErrorDialog {
	/** Width the message wraps at, in pixels. */
	private static final int TEXT_WIDTH = 460;
	/** The popup that is up, if any; only touched on the event thread. */
	private static JDialog open;
	/** What the last popup was built with, so the offline check can read it. */
	private static String lastHeadline = "";
	private static String lastDetail = "";

	private LiteErrorDialog() {
	}

	public static String lastHeadline() {
		return lastHeadline;
	}

	public static String lastDetail() {
		return lastDetail;
	}

	/**
	 * Builds the popup without showing it, on the calling thread. The owner is
	 * the shell's frame, so the dialog stays with the game window instead of
	 * floating over whatever else is on the desktop.
	 *
	 * <p>Both paragraphs are labels with an HTML body, which is what makes them
	 * wrap. A {@link javax.swing.JTextArea} does not work here: with line wrap on,
	 * its preferred height is computed against a width it does not have yet at
	 * pack time, so the dialog came out one line tall and clipped the text. The
	 * button row sits in {@code SOUTH} of a {@link BorderLayout} for the same
	 * reason - in a single vertical box it was pushed off the bottom edge.</p>
	 */
	public static JDialog create(Window owner, String headline, String detail) {
		lastHeadline = headline;
		lastDetail = detail;

		final JDialog dialog = new JDialog(owner, "9Lite");
		dialog.setModalityType(Dialog.ModalityType.MODELESS);
		dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

		final JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);

		final JLabel title = new JLabel(wrapped(headline));
		title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 2f));
		title.setAlignmentX(0f);
		text.add(title);
		text.add(Box.createVerticalStrut(10));

		final JLabel body = new JLabel(wrapped(detail));
		body.setAlignmentX(0f);
		text.add(body);

		final JButton close = new JButton("Close");
		close.addActionListener(event -> dialog.dispose());
		final JPanel buttons = new JPanel(new BorderLayout());
		buttons.setOpaque(false);
		buttons.add(close, BorderLayout.EAST);

		final JPanel content = new JPanel(new BorderLayout(0, 12));
		content.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
		content.add(text, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);

		dialog.setContentPane(content);
		dialog.getRootPane().setDefaultButton(close);
		dialog.pack();
		dialog.setResizable(false);
		dialog.setLocationRelativeTo(owner);
		return dialog;
	}

	/** A label body that wraps at {@link #TEXT_WIDTH}, with the text escaped. */
	private static String wrapped(String text) {
		final String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
			.replace("\n", "<br>");
		return "<html><body style='width:" + TEXT_WIDTH + "px'>" + escaped + "</body></html>";
	}

	/**
	 * Opens the popup, or brings the one already up to the front. The client
	 * calls this from its game thread, so the work is handed to the event thread
	 * and never blocks the tick that reported the error.
	 */
	public static void show(final String headline, final String detail) {
		SwingUtilities.invokeLater(() -> {
			if (open != null && open.isShowing()) {
				open.toFront();
				return;
			}
			open = create(ownerFrame(), headline, detail);
			open.setVisible(true);
		});
	}

	/** Closes the popup if one is up. Used by the offline check. */
	public static void dismiss() {
		final Runnable task = () -> {
			if (open != null) {
				open.dispose();
				open = null;
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			task.run();
		} else {
			SwingUtilities.invokeLater(task);
		}
	}

	/** The shell's frame when it is already showing, otherwise no owner. */
	private static Window ownerFrame() {
		for (Window window : Window.getWindows()) {
			if (window instanceof ContainableFrame && window.isShowing()) {
				return window;
			}
		}
		return null;
	}
}
