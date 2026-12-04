/*
 * 9Lite commands plugin (not RuneLite code).
 *
 * Why this exists: the client's chatbox already sends server commands - typing
 * `::to lumbridge` in chat goes through `rt4.Cheat.execute`, which sends the
 * client's command packet (opcode 44) with everything after the `::`. But the
 * chatbox is not always available: the tutorial replaces it with its own
 * message panel, which is exactly when a new test account needs a teleport, and
 * a dialog does the same. This plugin sends the same command from a panel
 * instead of the chat line.
 *
 * Nothing is intercepted or faked: the command text is handed to the same
 * `Cheat.execute` the chatbox uses, on the client's own thread (from GameTick,
 * which the bridge fires on that thread), so the packet is written and flushed
 * with the game's own cycle and the server decides what the player may do. Our
 * local test world makes new players admins, so `::to` and `::tele` work there;
 * on another server they are simply refused.
 */
package net.runelite.client.plugins.commands;

import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.Cheat;
import rt4.JagString;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Commands",
	description = "Run server commands and teleport from a panel, without the chatbox",
	tags = {"commands", "teleport", "admin", "developer", "chat"},
	configName = "commands"
)
public final class CommandPlugin extends Plugin {
	/**
	 * Commands clicked in the panel wait here until the next game tick, so the
	 * packet is written on the client's own thread rather than on the Swing one.
	 */
	private final AtomicReference<String> pending = new AtomicReference<>();
	private final CommandPanel panel = new CommandPanel(this);

	@Override
	public void startUp() {
		pending.set(null);
	}

	@Override
	public void shutDown() {
		pending.set(null);
	}

	/** The sidebar panel this plugin puts the command box and teleports in. */
	public CommandPanel getPanel() {
		return panel;
	}

	/**
	 * Queues a command for the next game tick. A leading `::` is accepted and
	 * dropped, so the panel can pass what the player would type in chat.
	 */
	public void send(String command) {
		if (command == null) {
			return;
		}
		String trimmed = command.trim();
		while (trimmed.startsWith("::")) {
			trimmed = trimmed.substring(2).trim();
		}
		if (trimmed.isEmpty()) {
			return;
		}
		pending.set(trimmed);
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		final String command = pending.getAndSet(null);
		if (command == null) {
			return;
		}
		try {
			Cheat.execute(JagString.parse("::" + command));
		} catch (RuntimeException ex) {
			// A command the client cannot build a packet for must not take the
			// game tick down with it.
			System.err.println("Commands: could not run ::" + command + ": " + ex);
		}
	}
}
