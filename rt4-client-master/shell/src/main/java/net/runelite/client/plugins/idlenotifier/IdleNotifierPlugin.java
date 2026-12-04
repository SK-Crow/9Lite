/*
 * 9Lite idle notifier (not RuneLite code).
 *
 * RuneLite's IdleNotifierPlugin is the behavioural reference: once the player has
 * been idle for the configured delay it notifies with "You are now idle!", and it
 * re-arms as soon as the player does something again. What counts as doing
 * something here is what this client can see - the local player's animation id
 * changing (skilling, fighting), the player moving (its fine position changing,
 * which the client holds every frame) and a stat update, since an action that
 * gains experience has done work even if the animation was unchanged between two
 * ticks.
 *
 * Movement matters: a player standing still has animation -1, and walking does
 * not always give the walking animation an id this client reports, so an animation
 * check alone left the notifier armed for the rest of the session after its first
 * notice.
 *
 * RuneLite's other branches need state this client does not expose (its own logout
 * timer, the six-hour timer, hitpoints, prayer, energy, oxygen, special attack),
 * and "interaction idle" needs to know when a combat interaction ends; those are
 * left out rather than faked.
 */
package net.runelite.client.plugins.idlenotifier;

import java.awt.TrayIcon;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Idle Notifier",
	description = "Notifies when you have gone idle",
	tags = {"idle", "notifications", "afk"},
	configName = IdleNotifierConfig.GROUP,
	// Off by default, as in RuneLite (see docs/DEFAULTS_DECISION.md).
	enabledByDefault = false
)
public final class IdleNotifierPlugin extends Plugin {
	/** Prints the idle clock every twenty ticks, to check the wiring in a live world. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugIdle");

	/** RuneLite's wording for its animation branch. */
	private static final String IDLE_MESSAGE = "You are now idle!";

	private final ConfigManager configManager;
	private final EventBus eventBus;

	/** When the player last did something, 0 until the first tick after login. */
	private long lastActivityMillis;
	/** Whether the idle notice has been sent since the last activity. */
	private boolean notified;
	/** The last animation id and fine position seen on the local player. */
	private int lastAnimation = Integer.MIN_VALUE;
	private int lastXFine = Integer.MIN_VALUE;
	private int lastYFine = Integer.MIN_VALUE;

	private int ticks;

	public IdleNotifierPlugin(ConfigManager configManager, EventBus eventBus) {
		this.configManager = configManager;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp() {
		lastActivityMillis = 0;
		notified = false;
		lastAnimation = Integer.MIN_VALUE;
		lastXFine = Integer.MIN_VALUE;
		lastYFine = Integer.MIN_VALUE;
		ticks = 0;
	}

	@Override
	public void shutDown() {
		startUp();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}

		final long now = System.currentTimeMillis();
		final int animation = PlayerList.self.seqId;
		final int xFine = PlayerList.self.xFine;
		final int yFine = PlayerList.self.yFine;

		if (lastActivityMillis == 0) {
			// The first tick after login only seeds the sensors: logging in is not
			// something the player did, or the notifier would never settle.
			lastAnimation = animation;
			lastXFine = xFine;
			lastYFine = yFine;
			lastActivityMillis = now;
			return;
		}

		if (animation != lastAnimation || xFine != lastXFine || yFine != lastYFine) {
			lastAnimation = animation;
			lastXFine = xFine;
			lastYFine = yFine;
			activity(now);
		}

		final IdleNotifierConfig config = configManager.getConfig(IdleNotifierConfig.class);
		if (!notified && now - lastActivityMillis >= config.idleNotificationDelay()) {
			notified = true;
			if (config.animationIdle()) {
				eventBus.post(new NotificationFired(Notification.ON, IDLE_MESSAGE, TrayIcon.MessageType.INFO));
			}
		}

		if (DEBUG && (ticks++ % 20) == 0) {
			System.out.println("IdleNotifier: anim=" + animation + " idleFor=" + (now - lastActivityMillis)
				+ " notified=" + notified);
		}
	}

	@Subscribe
	private void onStatChanged(StatChanged event) {
		// Gaining experience means the player is working, even when nothing moved.
		activity(System.currentTimeMillis());
	}

	/** The player did something: restart the idle clock and re-arm the notice. */
	private void activity(long now) {
		lastActivityMillis = now;
		notified = false;
	}
}
