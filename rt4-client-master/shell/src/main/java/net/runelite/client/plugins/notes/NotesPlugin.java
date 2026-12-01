/*
 * 9Lite notes plugin (not RuneLite code).
 *
 * RuneLite's NotesPlugin is a sidebar panel and nothing else, so this one is too:
 * the plugin owns the panel, the panel owns the text, and the text lives in the
 * `notes` config group. Its sidebar button uses RuneLite's own notes icon
 * (`net/runelite/client/plugins/notes/notes_icon.png`, copied and credited in
 * docs/THIRD_PARTY.md).
 */
package net.runelite.client.plugins.notes;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Notes",
	description = "A free-form notes box in the sidebar",
	tags = {"notes", "todo", "panel"},
	configName = NotesConfig.GROUP,
	icon = "/net/runelite/client/plugins/notes/notes_icon.png"
)
public final class NotesPlugin extends Plugin {
	private final NotesPanel panel;

	public NotesPlugin(ConfigManager configManager) {
		this.panel = new NotesPanel(configManager);
	}

	@Override
	public void startUp() {
	}

	@Override
	public void shutDown() {
		// RuneLite saves on focus loss; switching the plugin off is not a focus loss,
		// so write once more in case the cursor is still in the box.
		panel.save();
	}

	/** The sidebar panel this plugin puts its notes in. */
	public NotesPanel getPanel() {
		return panel;
	}
}
