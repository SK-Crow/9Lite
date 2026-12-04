/*
 * 9Lite custom cursor plugin (not RuneLite code).
 *
 * RuneLite's CustomCursorPlugin builds an AWT cursor from a picture and sets it on
 * the client window, resetting it on shut-down. This is the same thing with the
 * picture taken from the game cache: the item's backpack icon, built by the
 * client's own renderer (Inv.getObjectSprite, the same call the item-charge
 * infobox uses), turned into an ARGB image and installed with RuneLite's (0, 0)
 * hotspot.
 *
 * The cursor goes on the game canvas, not the window: the game installs the
 * cache's own cursors on the canvas (InterfaceList.setCursor, every cycle), and a
 * canvas cursor is drawn over its window's, so a cursor set on the frame was
 * never visible. The canvas is handed to rt4.ClientCursor, which InterfaceList
 * consults first, so the game's cursors leave the canvas alone while the
 * override is installed - and a new canvas (a display mode switch) gets it again.
 *
 * The sprite can only be built once the object definitions are loaded, and the
 * canvas only exists once the shell has started, so the cursor is applied on the
 * first game tick after start-up rather than in startUp() itself; if either is
 * still missing the next tick tries again. A settings change re-runs startUp,
 * which forgets the applied cursor and applies the new one on the next tick.
 */
package net.runelite.client.plugins.customcursor;

import java.awt.image.BufferedImage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.ClientCursor;
import rt4.GameShell;
import rt4.Inv;
import rt4.SoftwareSprite;
import rt4.Sprite;

@PluginDescriptor(
	name = "Custom Cursor",
	description = "Replaces your mouse cursor image",
	tags = {"cursor", "mouse", "item"},
	configName = CustomCursorConfig.GROUP,
	// Off by default, as in RuneLite (see docs/DEFAULTS_DECISION.md).
	enabledByDefault = false
)
public final class CustomCursorPlugin extends Plugin
{
	private final ConfigManager configManager;

	/**
	 * The choice that is on the canvas, or null when it is unknown and has to be
	 * applied - at start-up, after a restart, or while the cache is still loading.
	 */
	private CustomCursor installed;

	public CustomCursorPlugin(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		installed = null;
	}

	@Override
	public void shutDown()
	{
		installed = null;
		ClientCursor.clear();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final CustomCursor choice = configManager.getConfig(CustomCursorConfig.class).selectedCursor();
		if (choice == installed)
		{
			return;
		}
		if (choice == null || choice == CustomCursor.NONE)
		{
			ClientCursor.clear();
			installed = CustomCursor.NONE;
			System.out.println("Custom cursor: the normal cursor");
			return;
		}
		final BufferedImage image = image(choice.getItemId());
		if (image == null || GameShell.canvas == null)
		{
			// The object definitions or the window are not up yet.
			return;
		}
		installed = choice;
		if (!ClientCursor.set(image, 0, 0))
		{
			// The platform refuses custom cursors; the game's own cursor stays,
			// and there is nothing to gain from asking again every tick.
			System.out.println("Custom cursor: " + choice.getName() + " not supported here");
			return;
		}
		System.out.println("Custom cursor: " + choice.getName() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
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
