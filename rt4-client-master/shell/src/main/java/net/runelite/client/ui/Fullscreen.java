/*
 * 9Lite fullscreen helper (not RuneLite code).
 *
 * RuneLite has no fullscreen key: its window is resizable and the game is drawn
 * inside a framed canvas. The RT4 client this shell hosts is the 2009scape one,
 * where F11 is the game's own fullscreen key, and the owner expects that key
 * here (docs/README_9LITE.md, known issues). This class does the window work for
 * that key and nothing else.
 *
 * <p>Two ways exist to fill the screen. The display's own full-screen window is
 * the real thing - no title bar, and the game gets the whole screen - and it is
 * tried first on the frame as it is; X11 accepts it, and a decorated window is
 * dropped onto the screen as a full-screen override so the title bar goes away
 * with it. When that is refused, the frame is hidden, made undecorated and shown
 * again before the same call, which is the pattern every Java fullscreen example
 * uses; the window is only disposed for that because X11 will not change the
 * decoration of a window that is on screen. When the display does not support
 * full-screen windows at all (some Wayland compositors), the frame is maximised
 * instead: the title bar stays, but the game still fills the screen.</p>
 */
package net.runelite.client.ui;

import java.awt.GraphicsDevice;
import java.awt.Rectangle;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.swing.JFrame;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class Fullscreen
{
	/** The bounds to go back to when fullscreen is left, per frame. */
	private static final Map<JFrame, Rectangle> SAVED = new WeakHashMap<>();
	/** The frames this class put on the display's full-screen window. */
	private static final Set<JFrame> ON_DEVICE =
		Collections.newSetFromMap(new WeakHashMap<>());

	private Fullscreen()
	{
	}

	/** Whether the frame is the display's full-screen window right now. */
	public static boolean isFullscreen(JFrame frame)
	{
		if (frame == null)
		{
			return false;
		}
		final GraphicsDevice device = frame.getGraphicsConfiguration().getDevice();
		return device.getFullScreenWindow() == frame;
	}

	/**
	 * Whether this class has put the frame into fullscreen and not taken it out
	 * yet. Unlike {@link #isFullscreen(JFrame)}, this also covers the maximised
	 * fallback used when the display has no full-screen windows. Escape uses this
	 * so it leaves both kinds.
	 */
	public static boolean isActive(JFrame frame)
	{
		return frame != null && SAVED.containsKey(frame);
	}

	/**
	 * Fills the screen, or puts the window back. The toggle decides by its own
	 * record rather than by the window state, so a window the player had already
	 * maximised is not mistaken for a fullscreen one on the first press.
	 *
	 * @return whether the window is fullscreen afterwards
	 */
	public static boolean toggle(JFrame frame)
	{
		return set(frame, !SAVED.containsKey(frame));
	}

	/**
	 * @param fullscreen true to fill the screen, false to put the window back
	 *			where it was
	 * @return whether the window is fullscreen afterwards
	 */
	public static boolean set(JFrame frame, boolean fullscreen)
	{
		if (frame == null)
		{
			return false;
		}
		if (!fullscreen)
		{
			leave(frame);
			return false;
		}

		if (SAVED.containsKey(frame))
		{
			return true;
		}
		final Rectangle restore = frame.getBounds();
		SAVED.put(frame, restore);

		final GraphicsDevice device = frame.getGraphicsConfiguration().getDevice();
		if (device.isFullScreenSupported())
		{
			try
			{
				device.setFullScreenWindow(frame);
			}
			catch (RuntimeException e)
			{
				log.debug("fullscreen: the decorated window was refused", e);
			}
			if (device.getFullScreenWindow() != frame)
			{
				// X11 will not change a window that is on screen: rebuild the peer
				// undecorated and ask again.
				try
				{
					frame.setVisible(false);
					frame.dispose();
					frame.setUndecorated(true);
					frame.setVisible(true);
					device.setFullScreenWindow(frame);
				}
				catch (RuntimeException e)
				{
					log.warn("fullscreen: the display refused the full-screen window", e);
				}
			}
			if (device.getFullScreenWindow() == frame)
			{
				ON_DEVICE.add(frame);
				log.info("fullscreen: on, display full-screen window, {}x{}",
					frame.getWidth(), frame.getHeight());
				return true;
			}
		}

		// No full-screen window: maximising is the closest thing the window
		// manager offers.
		frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
		log.info("fullscreen: on, maximised instead ({}), {}x{}", device.getIDstring(),
			frame.getWidth(), frame.getHeight());
		return true;
	}

	/** Leaves fullscreen. Returns whether the window had been fullscreen. */
	private static boolean leave(JFrame frame)
	{
		final Rectangle restore = SAVED.remove(frame);
		if (restore == null)
		{
			return false;
		}
		if (ON_DEVICE.remove(frame))
		{
			final GraphicsDevice device = frame.getGraphicsConfiguration().getDevice();
			device.setFullScreenWindow(null);
			if (frame.isUndecorated())
			{
				try
				{
					frame.setVisible(false);
					frame.dispose();
					frame.setUndecorated(false);
					frame.setVisible(true);
				}
				catch (RuntimeException e)
				{
					log.warn("fullscreen: could not put the title bar back", e);
				}
			}
		}
		frame.setExtendedState(JFrame.NORMAL);
		frame.setBounds(restore);
		log.info("fullscreen: off, back to {}x{} at {},{}", restore.width, restore.height,
			restore.x, restore.y);
		return true;
	}
}
