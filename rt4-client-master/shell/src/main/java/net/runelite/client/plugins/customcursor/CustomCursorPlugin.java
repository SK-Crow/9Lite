/*
 * 9Lite custom cursor plugin (not RuneLite code).
 *
 * RuneLite's CustomCursorPlugin builds an AWT cursor from a picture and sets it on
 * the client window, resetting it on shut-down. This is the same thing with the
 * picture taken from the game cache: the item's backpack icon, built by the
 * client's own renderer (Inv.getObjectSprite, the same call the item-charge
 * infobox uses), turned into an ARGB image and handed to
 * Toolkit.createCustomCursor with RuneLite's (0, 0) hotspot.
 *
 * The sprite can only be built once the object definitions are loaded, and the
 * window only exists once the shell has started, so the cursor is applied on the
 * first game tick after start-up rather than in startUp() itself; if either is
 * still missing the next tick tries again. A settings change re-runs startUp,
 * which forgets the applied cursor and applies the new one.
 */
package net.runelite.client.plugins.customcursor;

import java.awt.Cursor;
import java.awt.Frame;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.GameShell;
import rt4.Inv;
import rt4.SoftwareSprite;
import rt4.Sprite;

@PluginDescriptor(
	name = "Custom Cursor",
	description = "Replaces your mouse cursor image",
	tags = {"cursor", "mouse", "item"},
	configName = CustomCursorConfig.GROUP
)
public final class CustomCursorPlugin extends Plugin
{
	private final ConfigManager configManager;

	/** Whether the configured cursor is on the window; the tick applies it once. */
	private boolean applied;
	private Cursor current;

	public CustomCursorPlugin(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		applied = false;
	}

	@Override
	public void shutDown()
	{
		reset();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (applied)
		{
			return;
		}
		final CustomCursor choice = configManager.getConfig(CustomCursorConfig.class).selectedCursor();
		if (choice == null || choice == CustomCursor.NONE)
		{
			reset();
			applied = true;
			return;
		}
		final BufferedImage image = image(choice.getItemId());
		final Frame frame = window();
		if (image == null || frame == null)
		{
			return;
		}
		try
		{
			current = Toolkit.getDefaultToolkit().createCustomCursor(image, new Point(0, 0), choice.getName());
			frame.setCursor(current);
			applied = true;
			System.out.println("Custom cursor: " + choice.getName() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
		}
		catch (RuntimeException ex)
		{
			// A platform without custom cursors keeps the normal one.
			System.out.println("Custom cursor: " + choice.getName() + " not supported: " + ex);
			reset();
			applied = true;
		}
	}

	/** Puts the normal cursor back, on the window and on the canvas. */
	private void reset()
	{
		final Frame frame = window();
		if (frame != null)
		{
			frame.setCursor(Cursor.getDefaultCursor());
		}
		if (GameShell.canvas != null)
		{
			GameShell.canvas.setCursor(Cursor.getDefaultCursor());
		}
		current = null;
	}

	private static Frame window()
	{
		if (GameShell.frame != null)
		{
			return GameShell.frame;
		}
		if (GameShell.canvas != null)
		{
			final java.awt.Window owner = javax.swing.SwingUtilities.getWindowAncestor(GameShell.canvas);
			if (owner instanceof Frame)
			{
				return (Frame) owner;
			}
		}
		return null;
	}

	/**
	 * The item's icon as an ARGB image. Cache pixels are 0xRRGGBB with 0 meaning
	 * transparent, which is exactly how the client itself blits them.
	 */
	private static BufferedImage image(int itemId)
	{
		final Sprite sprite;
		try
		{
			sprite = Inv.getObjectSprite(0, itemId, false, 1, 1);
		}
		catch (RuntimeException ex)
		{
			return null;
		}
		if (!(sprite instanceof SoftwareSprite))
		{
			return null;
		}
		final SoftwareSprite software = (SoftwareSprite) sprite;
		final int[] pixels = software.pixels;
		final int width = software.width;
		final int height = software.height;
		if (pixels == null || width <= 0 || height <= 0 || pixels.length < width * height)
		{
			return null;
		}
		final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		final int[] argb = new int[width * height];
		for (int i = 0; i < argb.length; i++)
		{
			final int pixel = pixels[i];
			argb[i] = pixel == 0 ? 0 : 0xFF000000 | pixel;
		}
		image.setRGB(0, 0, width, height, argb, 0, width);
		return image;
	}
}
