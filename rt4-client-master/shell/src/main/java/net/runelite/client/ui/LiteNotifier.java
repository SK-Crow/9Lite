/*
 * 9Lite notifications (not RuneLite code).
 *
 * RuneLite's notifications are tray icons, optionally with a sound, a flashed
 * window and a chat message (see its Notification class and Notifier). This
 * client runs inside its own window with no tray integration and draws its
 * frame itself, so the one channel here is an on-screen notice: a small box in
 * the top right of the game view with the client's name and the message, shown
 * for a few seconds, newest last, three at a time.
 *
 * The feed is RuneLite's own event: plugins post NotificationFired, exactly as
 * they do there, so a plugin ported later only has to post the event.
 *
 * The notice is drawn in the top pass, above the interfaces. In the scene pass
 * the top-right corner of the 765 x 503 view is covered by the minimap and its
 * orbs, so a notice drawn there was never seen (found in step 667 when the
 * Boosts threshold notice was tested). The box drawn last frame is marked dirty
 * so the interface under it is rebuilt once the notice is gone.
 */
package net.runelite.client.ui;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Camera;
import rt4.InterfaceList;

/** The one place a 9Lite notification is shown. */
public final class LiteNotifier implements OverlayPainter {
	/** RuneLite puts its own name above the message; 9Lite puts hers. */
	private static final String TITLE = "9Lite";

	private static final Color BACKGROUND = new Color(30, 30, 30, 235);
	private static final Color BORDER = new Color(70, 70, 70, 255);
	private static final Color TITLE_COLOUR = ColorScheme.BRAND_ORANGE;
	private static final Color MESSAGE_COLOUR = Color.WHITE;

	/** How long a notice stays on screen: RuneLite's default timeout. */
	private static final long LIFETIME = 5_000L;

	/** RuneLite stacks a few; more than this and the oldest goes. */
	private static final int MAX_NOTICES = 3;

	private static final int MARGIN = 8;
	private static final int PADDING = 5;

	private final Deque<Notice> notices = new ArrayDeque<>();

	/** The union of last frame's notice boxes, so the interface under them is rebuilt. */
	private int drawnX;
	private int drawnY;
	private int drawnWidth;
	private int drawnHeight;

	private static final class Notice {
		private final String message;
		private final long expires;

		private Notice(String message, long expires) {
			this.message = message;
			this.expires = expires;
		}
	}

	/** Shows a message for {@link #LIFETIME} milliseconds. */
	public void notify(String message) {
		if (message == null || message.isEmpty()) {
			return;
		}
				synchronized (notices) {
			notices.addLast(new Notice(message, System.currentTimeMillis() + LIFETIME));
			while (notices.size() > MAX_NOTICES) {
				notices.removeFirst();
			}
		}
	}

	/** RuneLite's notification event, posted by the plugins that notify. */
	@Subscribe
	public void onNotificationFired(NotificationFired event) {
		if (event.getNotification() != null && event.getNotification().isEnabled()) {
			notify(event.getMessage());
		}
	}

	/** Nothing is drawn during the scene; the notice belongs above the widgets. */
	@Override
	public void paint(OverlayGraphics graphics) {
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		// The box drawn last frame has to be given back to what it covered: the
		// client only rebuilds a rectangle that is marked dirty, and this pass runs
		// after that has happened for this frame.
		if (drawnWidth > 0) {
			InterfaceList.redrawScreen(drawnX, drawnWidth, drawnY, drawnHeight);
			drawnWidth = 0;
		}

		final long now = System.currentTimeMillis();
		final int right = Camera.viewportX + Camera.viewportWidth - MARGIN;
		final int top = Camera.viewportY + MARGIN;
		int y = top;
		int minLeft = Integer.MAX_VALUE;
		int bottom = top;

		synchronized (notices) {
			for (Iterator<Notice> it = notices.iterator(); it.hasNext(); ) {
				final Notice notice = it.next();
				if (now >= notice.expires) {
					it.remove();
					continue;
				}
				final int titleWidth = graphics.textWidth(TITLE);
				final int messageWidth = graphics.textWidth(notice.message);
				final int boxWidth = Math.max(titleWidth, messageWidth) + PADDING * 2;
				final int lineHeight = graphics.textHeight();
				final int boxHeight = lineHeight * 2 + PADDING * 2;
				final int left = right - boxWidth;
				minLeft = Math.min(minLeft, left);

				graphics.fillRect(left, y, boxWidth, boxHeight, BACKGROUND);
				graphics.drawRect(left, y, boxWidth, boxHeight, BORDER);
				graphics.drawStringLeft(TITLE, left + PADDING, y + PADDING + lineHeight, TITLE_COLOUR);
				graphics.drawStringLeft(notice.message, left + PADDING, y + PADDING + lineHeight * 2,
					MESSAGE_COLOUR);
				y += boxHeight + MARGIN;
				bottom = y - MARGIN;
			}
		}
		if (minLeft != Integer.MAX_VALUE) {
			drawnX = minLeft;
			drawnY = top;
			drawnWidth = right - minLeft;
			drawnHeight = bottom - top;
		}
	}
}
