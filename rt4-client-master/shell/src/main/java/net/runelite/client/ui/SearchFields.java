/*
 * 9Lite search-box keys (not RuneLite code, RuneLite behaviour).
 *
 * RuneLite's own search boxes empty on Escape. Every 9Lite panel that has one -
 * the quest list, the plugin list, the drops panel, the shop's two - binds the
 * same key through here, so they behave alike and there is one place to change.
 */
package net.runelite.client.ui;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

public final class SearchFields
{
	/** The action name the key maps to; exposed so a test can ask for it. */
	public static final String CLEAR_ACTION = "clear-search";

	private SearchFields()
	{
	}

	/**
	 * Binds Escape in this field to emptying it. The panels rebuild their lists
	 * from the field's own document listener, so clearing the text is all a
	 * caller has to do.
	 */
	public static void installClearKey(final JTextField field)
	{
		field.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), CLEAR_ACTION);
		field.getActionMap().put(CLEAR_ACTION, new AbstractAction()
		{
			@Override
			public void actionPerformed(ActionEvent event)
			{
				field.setText("");
			}
		});
	}
}
