/*
 * 9Lite movement plugin (not RuneLite code).
 *
 * W, A, S and D walk, in the direction they point on screen. See
 * {@link rt4.WalkKeys} for the turn and the walk itself, and
 * {@link MovementConfig} for the one option and for how this plugin sits next to
 * RuneLite's Key Remapping.
 *
 * The plugin is registered before Key Remapping in `LitePluginManager`, so the
 * keys reach it first; it swallows a key only when a walk actually started, so
 * the login screen, the chat line and dialogs keep their keyboard.
 */
package net.runelite.client.plugins.movement;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.WalkKeys;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Movement",
	description = "Walk with W, A, S and D, in the direction they point on screen",
	tags = {"walk", "wasd", "movement", "keys"},
	configName = MovementConfig.GROUP
)
public class MovementPlugin extends Plugin implements KeyListener
{
	private final KeyManager keyManager;
	private final ConfigManager configManager;

	/** The movement keys held right now, so a combination can walk diagonally. */
	private final Set<Integer> held = new HashSet<>();

	public MovementPlugin(KeyManager keyManager, ConfigManager configManager)
	{
		this.keyManager = keyManager;
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		held.clear();
		keyManager.registerKeyListener(this);
	}

	@Override
	public void shutDown()
	{
		keyManager.unregisterKeyListener(this);
		held.clear();
	}

	@Override
	public void keyPressed(KeyEvent event)
	{
		final int code = event.getKeyCode();
		if (!isMovementKey(code))
		{
			return;
		}
		// Ctrl, Alt and Meta are other things: Alt-click menus, the render
		// settings shortcut, the window manager.
		final int modifiers = event.getModifiersEx();
		if ((modifiers & (InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK | InputEvent.META_DOWN_MASK)) != 0)
		{
			return;
		}

		held.add(code);

		int x = (held.contains(KeyEvent.VK_D) ? 1 : 0) - (held.contains(KeyEvent.VK_A) ? 1 : 0);
		int y = (held.contains(KeyEvent.VK_S) ? 1 : 0) - (held.contains(KeyEvent.VK_W) ? 1 : 0);

		// Auto-repeat makes a held key walk on, a tile at a time.
		final MovementConfig config = configManager.getConfig(MovementConfig.class);
		if (WalkKeys.step(x, y, config.diagonalMovement()))
		{
			event.consume();
		}
	}

	@Override
	public void keyReleased(KeyEvent event)
	{
		held.remove(event.getKeyCode());
	}

	@Override
	public void keyTyped(KeyEvent event)
	{
	}

	@Override
	public void focusLost()
	{
		held.clear();
	}

	private static boolean isMovementKey(int code)
	{
		return code == KeyEvent.VK_W || code == KeyEvent.VK_A || code == KeyEvent.VK_S || code == KeyEvent.VK_D;
	}
}
