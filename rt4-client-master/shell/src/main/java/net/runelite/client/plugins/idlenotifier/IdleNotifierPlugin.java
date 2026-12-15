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
 * The movement-idle branch follows RuneLite's rule: once the local player's tile
 * changes, a notice fires after the delay without another tile change, once per
 * stop, and only when the player is not animating. RuneLite's lastAnimation
 * crossing check is not copied because this plugin's animation timer differs.
 *
 * The low hitpoints, low prayer, low energy and high energy branches follow
 * RuneLite's thresholds and hysteresis, using the client's own base/boosted
 * levels and run energy. RuneLite's logout, six-hour, oxygen, special-attack and
 * interaction-idle branches still need state this client does not expose and are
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
import rt4.Player;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;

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

	/** RuneLite's wording for its animation and threshold branches. */
	private static final String IDLE_MESSAGE = "You are now idle!";
	private static final String MOVEMENT_MESSAGE = "You have stopped moving!";
	private static final String LOW_HITPOINTS_MESSAGE = "You have low hitpoints!";
	private static final String LOW_PRAYER_MESSAGE = "You have low prayer!";
	private static final String LOW_ENERGY_MESSAGE = "You have low run energy!";
	private static final String HIGH_ENERGY_MESSAGE = "You have restored run energy!";

	private static final int HITPOINTS = 3;
	private static final int PRAYER = 5;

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

	/** Movement-idle tile tracking, mirroring RuneLite's fields. */
	private int lastTileX = Integer.MIN_VALUE;
	private int lastTileY = Integer.MIN_VALUE;
	private long lastMovingMillis;
	private boolean notifyPosition;

	/** RuneLite's hysteresis flags for the threshold branches. */
	private boolean notifyHitpoints;
	private boolean notifyPrayer;
	private boolean shouldNotifyLowEnergy;
	private boolean shouldNotifyHighEnergy;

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
		lastTileX = Integer.MIN_VALUE;
		lastTileY = Integer.MIN_VALUE;
		lastMovingMillis = 0;
		notifyPosition = false;
		notifyHitpoints = true;
		notifyPrayer = true;
		shouldNotifyLowEnergy = false;
		shouldNotifyHighEnergy = false;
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

		checkMovementIdle(now, xFine, yFine, animation, config);
		checkLowHitpoints(config);
		checkLowPrayer(config);
		checkLowEnergy(config);
		checkHighEnergy(config);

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

	private void checkMovementIdle(long now, int xFine, int yFine, int animation, IdleNotifierConfig config) {
		final int tileX = xFine >> 7;
		final int tileY = yFine >> 7;
		if (lastTileX == Integer.MIN_VALUE) {
			lastTileX = tileX;
			lastTileY = tileY;
			return;
		}
		if (lastTileX == tileX && lastTileY == tileY) {
			if (notifyPosition && animation == -1 && now - lastMovingMillis >= config.idleNotificationDelay()) {
				notifyPosition = false;
				notify(config.movementIdle(), MOVEMENT_MESSAGE);
			}
		} else {
			notifyPosition = true;
			lastTileX = tileX;
			lastTileY = tileY;
			lastMovingMillis = now;
		}
	}

	private void checkLowHitpoints(IdleNotifierConfig config) {
		final int threshold = config.hitpoints();
		if (threshold == 0) {
			return;
		}
		if (PlayerSkillXpTable.baseLevels[HITPOINTS] > threshold) {
			if (PlayerSkillXpTable.boostedLevels[HITPOINTS] <= threshold) {
				if (!notifyHitpoints) {
					notifyHitpoints = true;
					notify(config.hitpointsNotification(), LOW_HITPOINTS_MESSAGE);
				}
			} else {
				notifyHitpoints = false;
			}
		}
	}

	private void checkLowPrayer(IdleNotifierConfig config) {
		final int threshold = config.prayer();
		if (threshold == 0) {
			return;
		}
		if (PlayerSkillXpTable.baseLevels[PRAYER] > threshold) {
			if (PlayerSkillXpTable.boostedLevels[PRAYER] <= threshold) {
				if (!notifyPrayer) {
					notifyPrayer = true;
					notify(config.prayerNotification(), LOW_PRAYER_MESSAGE);
				}
			} else {
				notifyPrayer = false;
			}
		}
	}

	private void checkLowEnergy(IdleNotifierConfig config) {
		final int threshold = config.lowEnergy();
		if (threshold >= 100) {
			return;
		}
		if (Player.runEnergy <= threshold) {
			if (shouldNotifyLowEnergy) {
				shouldNotifyLowEnergy = false;
				notify(config.lowEnergyNotification(), LOW_ENERGY_MESSAGE);
			}
		} else {
			shouldNotifyLowEnergy = true;
		}
	}

	private void checkHighEnergy(IdleNotifierConfig config) {
		final int threshold = config.highEnergy();
		if (threshold == 0) {
			return;
		}
		if (Player.runEnergy >= threshold) {
			if (shouldNotifyHighEnergy) {
				shouldNotifyHighEnergy = false;
				notify(config.highEnergyNotification(), HIGH_ENERGY_MESSAGE);
			}
		} else {
			shouldNotifyHighEnergy = true;
		}
	}

	private void notify(boolean enabled, String message) {
		if (enabled) {
			eventBus.post(new NotificationFired(Notification.ON, message, TrayIcon.MessageType.INFO));
		}
	}
}
