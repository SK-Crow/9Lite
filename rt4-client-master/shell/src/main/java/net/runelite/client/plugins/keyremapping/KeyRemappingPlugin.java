/*
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
 * Copyright (c) 2018, Abexlry <abexlry@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.plugins.keyremapping;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.ChatInput;
import rt4.PlayerList;

/**
 * RuneLite's Key Remapping plugin. The client script callbacks it uses there
 * (setChatboxInput and blockChatInput) are the chatbox lock in
 * {@link rt4.ChatInput}, and the logged-in check is RT4's own player state.
 */
@PluginDescriptor(
	name = "Key Remapping",
	description = "Allows use of WASD keys for camera movement with 'Press Enter to Chat', and remapping number keys to F-keys",
	tags = {"enter", "chat", "wasd", "camera"},
	configName = "keyremapping",
	// Kept on: RuneLite ships this off because OSRS has WASD and Press Enter to
	// Chat built in; the base 2009scape client does not (DEFAULTS_DECISION.md).
	enabledByDefault = true
)
public class KeyRemappingPlugin extends Plugin
{
	private final KeyManager keyManager;
	private final KeyRemappingListener inputListener;

	public KeyRemappingPlugin(KeyManager keyManager, ConfigManager configManager)
	{
		this.keyManager = keyManager;
		this.inputListener = new KeyRemappingListener(this, configManager.getConfig(KeyRemappingConfig.class));
	}

	@Override
	public void startUp()
	{
		keyManager.registerKeyListener(inputListener);

		// 9Lite: the lock, the prompt and the relock when the chatbox reappears
		// are this plugin's behaviour, so the client only runs them while it is
		// loaded. Turning the plugin off leaves vanilla 2009 chat.
		ChatInput.setEnabled(true);

		if (loggedIn())
		{
			lockChat();
		}
	}

	@Override
	public void shutDown()
	{
		if (loggedIn())
		{
			unlockChat();
		}

		ChatInput.setEnabled(false);

		keyManager.unregisterKeyListener(inputListener);
	}

	private static boolean loggedIn()
	{
		return PlayerList.self != null;
	}

	/**
	 * RuneLite keeps its own flag here. 9Lite reads the client's lock instead, so
	 * a lock or unlock the plugin did not cause (quick chat opening or closing, a
	 * logout, a dialog taking the chatbox) is always reflected: the listener
	 * would otherwise still think the player is typing.
	 */
	boolean isTyping()
	{
		return !ChatInput.isLocked();
	}

	void setTyping(boolean typing)
	{
		// The listener pairs every setTyping with unlockChat()/lockChat(); this
		// keeps the lock in step even if a future call forgets to.
		if (typing)
		{
			ChatInput.unlock();
		}
		else
		{
			ChatInput.lock();
		}
	}

	/**
	 * Check if something other than the chatbox is accepting key input.
	 */
	boolean chatboxFocused()
	{
		return ChatInput.isFocused();
	}

	/**
	 * Check if a dialog is open that will grab numerical input, to prevent F-key
	 * remapping from triggering. RT4 shows a dialog taking keys as another
	 * visible component with a key hook.
	 */
	boolean isDialogOpen()
	{
		return ChatInput.isDialogOpen();
	}

	boolean isOptionsDialogOpen()
	{
		// RT4's cache has no separate options-dialog component, so an options
		// dialog cannot be told apart from other dialogs. This only matters once
		// the Space key is remapped to something else.
		return false;
	}

	/**
	 * Step 623: the command the Tab key sends, or null when there is no private message to
	 * reply to. The server's own ::reply opens a reply prompt to the last sender, and it says
	 * so when there is none; the check here is what keeps Tab quiet in that case.
	 */
	public static String tabReplyCommand(String lastSender)
	{
		return lastSender == null || lastSender.isEmpty() ? null : "::reply";
	}

	/** Sends that command through the client, the way a typed cheat line goes. */
	static void tabReply()
	{
		final String command = tabReplyCommand(rt4.Chat.lastPrivateSender);
		if (command != null)
		{
			rt4.Cheat.sendCheatPacket(rt4.JagString.of(command));
		}
	}

	void lockChat()
	{
		ChatInput.lock();
	}

	void unlockChat()
	{
		ChatInput.unlock();
	}
}
