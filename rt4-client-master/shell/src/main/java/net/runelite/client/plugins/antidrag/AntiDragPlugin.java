/*
 * 9Lite anti drag plugin (not RuneLite code).
 *
 * RuneLite's AntiDragPlugin behaves the same way: an inventory left-click has to
 * be held for a drag delay before the item starts to follow the cursor, the delay
 * is only applied while shift is held by default, and control turns it off. It
 * exists because a quick click on an item is easy to turn into a drag by moving
 * the mouse a pixel too far - which, in a full inventory, swaps two items or
 * drops one.
 *
 * RuneLite writes the delay into the client's own drag delay setting and resets
 * it on shut-down. This client has no such setting, so the plugin puts the delay
 * in the shell's gate (LiteDragDelay) and the client asks LiteHooks.dragDelay()
 * where it starts a drag; shut-down puts 0 back, which is the vanilla 5-pixel
 * test on the next cycle.
 *
 * Key state is what decides whether the delay applies, so the plugin follows
 * shift and control itself: the delay is recomputed on every press and release,
 * on start-up (a settings change re-runs it) and shut-down.
 */
package net.runelite.client.plugins.antidrag;

import java.awt.event.KeyEvent;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteDragDelay;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Anti Drag",
	description = "Prevent dragging an item for a specified delay",
	tags = {"antidrag", "delay", "inventory", "items"},
	configName = AntiDragConfig.GROUP
)
public final class AntiDragPlugin extends Plugin implements KeyListener
{
	private final KeyManager keyManager;
	private final ConfigManager configManager;

	private boolean shiftHeld;
	private boolean ctrlHeld;

	public AntiDragPlugin(KeyManager keyManager, ConfigManager configManager)
	{
		this.keyManager = keyManager;
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		keyManager.registerKeyListener(this);
		apply();
	}

	@Override
	public void shutDown()
	{
		keyManager.unregisterKeyListener(this);
		shiftHeld = false;
		ctrlHeld = false;
		LiteDragDelay.set(0);
	}

	@Override
	public void keyPressed(KeyEvent event)
	{
		if (!track(event.getKeyCode(), true))
		{
			return;
		}
		apply();
	}

	@Override
	public void keyReleased(KeyEvent event)
	{
		if (!track(event.getKeyCode(), false))
		{
			return;
		}
		apply();
	}

	@Override
	public void keyTyped(KeyEvent event)
	{
	}

	/** Records a modifier change; true when this key is one of the two we follow. */
	private boolean track(int code, boolean down)
	{
		switch (code)
		{
			case KeyEvent.VK_SHIFT:
				shiftHeld = down;
				return true;
			case KeyEvent.VK_CONTROL:
				ctrlHeld = down;
				return true;
			default:
				return false;
		}
	}

	/** The delay the gate should hold right now, RuneLite's rule for each setting. */
	private void apply()
	{
		final AntiDragConfig config = configManager.getConfig(AntiDragConfig.class);
		boolean applies = !config.onShiftOnly() || shiftHeld;
		if (config.disableOnCtrl() && ctrlHeld)
		{
			applies = false;
		}
		LiteDragDelay.set(applies ? config.dragDelay() : 0);
	}
}
