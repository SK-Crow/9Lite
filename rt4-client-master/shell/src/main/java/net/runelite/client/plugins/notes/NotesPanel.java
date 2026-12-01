/*
 * 9Lite notes panel (not RuneLite code).
 *
 * RuneLite's NotesPanel is the behavioural reference: one text area filling the
 * sidebar, line wrapping on, the text loaded from the `notes` config group when
 * the panel is built and written back whenever the editor loses focus, with
 * ctrl+Z and ctrl+Y for undo and redo. The text is saved as one string, so it
 * survives a restart the same way RuneLite's does.
 *
 * Differences: RuneLite reparents its panel into the sidebar to get a full-height
 * editor; here the panel is built unwrapped and the text area sits in its own
 * scroll pane, so a long note scrolls inside the panel instead of pushing the
 * sidebar. The colours are the sidebar's own.
 */
package net.runelite.client.plugins.notes;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import javax.swing.AbstractAction;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;

public final class NotesPanel extends PluginPanel {
	private final ConfigManager configManager;
	private final JTextArea editor = new JTextArea();
	private final UndoManager undoRedo = new UndoManager();

	public NotesPanel(ConfigManager configManager) {
		super(false);
		this.configManager = configManager;

		setLayout(new BorderLayout());
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		editor.setTabSize(2);
		editor.setLineWrap(true);
		editor.setWrapStyleWord(true);
		editor.setOpaque(true);
		editor.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		editor.setForeground(ColorScheme.TEXT_COLOR);
		editor.setCaretColor(ColorScheme.TEXT_COLOR);
		editor.setBorder(new EmptyBorder(6, 6, 6, 6));
		editor.setText(configManager.getConfig(NotesConfig.class).notesData());

		// RuneLite raises the undo limit because every keystroke is one edit.
		undoRedo.setLimit(500);
		editor.getDocument().addUndoableEditListener(event -> undoRedo.addEdit(event.getEdit()));
		editor.getInputMap().put(KeyStroke.getKeyStroke("control Z"), "Undo");
		editor.getInputMap().put(KeyStroke.getKeyStroke("control Y"), "Redo");
		editor.getActionMap().put("Undo", new AbstractAction("Undo") {
			@Override
			public void actionPerformed(ActionEvent event) {
				try {
					if (undoRedo.canUndo()) {
						undoRedo.undo();
					}
				} catch (CannotUndoException ignored) {
					// Nothing left to undo.
				}
			}
		});
		editor.getActionMap().put("Redo", new AbstractAction("Redo") {
			@Override
			public void actionPerformed(ActionEvent event) {
				try {
					if (undoRedo.canRedo()) {
						undoRedo.redo();
					}
				} catch (CannotRedoException ignored) {
					// Nothing left to redo.
				}
			}
		});

		// RuneLite saves when the editor loses focus rather than on every keystroke.
		editor.addFocusListener(new FocusListener() {
			@Override
			public void focusGained(FocusEvent event) {
			}

			@Override
			public void focusLost(FocusEvent event) {
				save();
			}
		});

		final JScrollPane scroll = new JScrollPane(editor);
		scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
		scroll.getViewport().setBackground(ColorScheme.DARKER_GRAY_COLOR);
		add(scroll, BorderLayout.CENTER);
	}

	/** Writes the editor's text back to the config. */
	public void save() {
		final Document document = editor.getDocument();
		try {
			configManager.setConfiguration(NotesConfig.GROUP, "notesData",
				document.getText(0, document.getLength()));
		} catch (BadLocationException ignored) {
			// The document always holds its own text; nothing to do if it does not.
		}
	}

	/** The editor itself, for a caller that wants to focus it. */
	public JTextArea getEditor() {
		return editor;
	}
}
