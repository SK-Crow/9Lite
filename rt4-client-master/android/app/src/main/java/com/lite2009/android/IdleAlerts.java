package com.lite2009.android;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import rt4.Player;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;
import rt4.client;

/**
 * 2009Lite Android partial port of the desktop Idle Notifier plugin.
 *
 * <p>When enabled, the game thread is checked for activity: the local player's
 * animation id, fine position (walking or running) and total XP. After no
 * activity for the configured delay, an in-game Toast says
 * "You are now idle!". The next activity re-arms the alert.</p>
 *
 * <p>The movement-idle branch follows the desktop plugin: once the player's
 * tile changes, after the delay without another tile change and while the
 * player is not animating, a Toast says "You have stopped moving!", once per
 * stop.</p>
 *
 * <p>The low hitpoints, low prayer, low run energy and high run energy branches
 * follow the desktop plugin's thresholds and hysteresis, using the client's
 * base/boosted levels and {@code Player.runEnergy}. Each branch has its own
 * switch and threshold slider. The logout and interaction-idle branches are
 * not ported yet.</p>
 *
 * <p>Enabled by the sidebar "Idle alert" switch (saved as idleAlert); the delay
 * slider is "Idle alert delay" (saved as idleAlertSeconds, 5 to 60 seconds,
 * default 5). The movement branch has its own "Idle movement alert" switch
 * (saved as idleAlertMovement, default off like desktop). The threshold
 * branches are saved as idleAlertHitpoints, idleAlertHitpointsThreshold,
 * idleAlertPrayer, idleAlertPrayerThreshold, idleAlertLowEnergy,
 * idleAlertLowEnergyThreshold, idleAlertHighEnergy and
 * idleAlertHighEnergyThreshold.</p>
 */
final class IdleAlerts {
	private static final String TAG = "2009Lite";
	private static final String IDLE_MESSAGE = "You are now idle!";
	private static final String MOVEMENT_MESSAGE = "You have stopped moving!";
	private static final String LOW_HITPOINTS_MESSAGE = "You have low hitpoints!";
	private static final String LOW_PRAYER_MESSAGE = "You have low prayer!";
	private static final String LOW_ENERGY_MESSAGE = "You have low run energy!";
	private static final String HIGH_ENERGY_MESSAGE = "You have restored run energy!";
	private static final int HITPOINTS = 3;
	private static final int PRAYER = 5;
	private static final long CHECK_INTERVAL_MS = 100L;

	private static final Handler mainHandler = new Handler(Looper.getMainLooper());
	private static Context appContext;
	private static volatile boolean enabled;
	private static volatile boolean movementEnabled;
	private static volatile boolean hitpointsEnabled;
	private static volatile int hitpointsThreshold = 1;
	private static volatile boolean prayerEnabled;
	private static volatile int prayerThreshold = 1;
	private static volatile boolean lowEnergyEnabled;
	private static volatile int lowEnergyThreshold;
	private static volatile boolean highEnergyEnabled;
	private static volatile int highEnergyThreshold = 100;
	private static volatile int delaySeconds = 5;

	/** Game-thread state. */
	private static boolean seeded;
	private static boolean notified;
	private static long lastCheckMillis;
	private static long lastActivityMillis;
	private static int lastAnimation = Integer.MIN_VALUE;
	private static int lastXFine;
	private static int lastYFine;
	private static int lastXp = Integer.MIN_VALUE;
	/** Movement-idle tile tracking, like the desktop plugin. */
	private static int lastTileX = Integer.MIN_VALUE;
	private static int lastTileY = Integer.MIN_VALUE;
	private static long lastMovingMillis;
	private static boolean notifyPosition;
	/** Desktop threshold hysteresis flags. */
	private static boolean notifyHitpoints;
	private static boolean notifyPrayer;
	private static boolean shouldNotifyLowEnergy;
	private static boolean shouldNotifyHighEnergy;
	/** Energy flags wait for the first real energy value; 0 is the client default before login. */
	private static boolean energyKnown;

	private IdleAlerts() {
	}

	static void init(Context context) {
		appContext = context.getApplicationContext();
	}

	static void setEnabled(boolean value) {
		if (value != enabled) {
			reset();
		}
		enabled = value;
	}

	static boolean isEnabled() {
		return enabled;
	}

	static void setDelaySeconds(int value) {
		int clamped = Math.max(5, Math.min(60, value));
		if (clamped != delaySeconds) {
			delaySeconds = clamped;
			reset();
		}
	}

	static int getDelaySeconds() {
		return delaySeconds;
	}

	static void setMovementEnabled(boolean value) {
		movementEnabled = value;
	}

	static boolean isMovementEnabled() {
		return movementEnabled;
	}

	static void setHitpointsEnabled(boolean value) {
		hitpointsEnabled = value;
	}

	static boolean isHitpointsEnabled() {
		return hitpointsEnabled;
	}

	static void setHitpointsThreshold(int value) {
		hitpointsThreshold = Math.max(1, Math.min(99, value));
	}

	static int getHitpointsThreshold() {
		return hitpointsThreshold;
	}

	static void setPrayerEnabled(boolean value) {
		prayerEnabled = value;
	}

	static boolean isPrayerEnabled() {
		return prayerEnabled;
	}

	static void setPrayerThreshold(int value) {
		prayerThreshold = Math.max(1, Math.min(99, value));
	}

	static int getPrayerThreshold() {
		return prayerThreshold;
	}

	static void setLowEnergyEnabled(boolean value) {
		lowEnergyEnabled = value;
	}

	static boolean isLowEnergyEnabled() {
		return lowEnergyEnabled;
	}

	static void setLowEnergyThreshold(int value) {
		lowEnergyThreshold = Math.max(0, Math.min(99, value));
	}

	static int getLowEnergyThreshold() {
		return lowEnergyThreshold;
	}

	static void setHighEnergyEnabled(boolean value) {
		highEnergyEnabled = value;
	}

	static boolean isHighEnergyEnabled() {
		return highEnergyEnabled;
	}

	static void setHighEnergyThreshold(int value) {
		highEnergyThreshold = Math.max(1, Math.min(100, value));
	}

	static int getHighEnergyThreshold() {
		return highEnergyThreshold;
	}

	private static void reset() {
		seeded = false;
		notified = false;
		lastCheckMillis = 0L;
		lastAnimation = Integer.MIN_VALUE;
		lastXp = Integer.MIN_VALUE;
		lastTileX = Integer.MIN_VALUE;
		lastTileY = Integer.MIN_VALUE;
		lastMovingMillis = 0L;
		notifyPosition = false;
		notifyHitpoints = true;
		notifyPrayer = true;
		shouldNotifyLowEnergy = false;
		shouldNotifyHighEnergy = false;
		energyKnown = false;
	}

	/** Called on the game thread from {@code LiteHooks.Listener.frame()}. */
	static void onFrame() {
		if (!enabled) {
			return;
		}
		if (client.gameState != 30 || PlayerList.self == null) {
			reset();
			return;
		}
		final long now = System.currentTimeMillis();
		if (lastCheckMillis != 0L && now - lastCheckMillis < CHECK_INTERVAL_MS) {
			return;
		}
		lastCheckMillis = now;

		final Player self = PlayerList.self;
		final int animation = self.seqId;
		final int xFine = self.xFine;
		final int yFine = self.yFine;
		final int xp = totalXp();

		if (!seeded) {
			seeded = true;
			notified = false;
			lastAnimation = animation;
			lastXFine = xFine;
			lastYFine = yFine;
			lastXp = xp;
			lastActivityMillis = now;
			lastTileX = xFine >> 7;
			lastTileY = yFine >> 7;
			lastMovingMillis = now;
			notifyPosition = false;
			return;
		}
		checkMovementIdle(now, xFine, yFine, animation);
		checkThresholds();
		if (animation != lastAnimation || xFine != lastXFine || yFine != lastYFine || xp != lastXp) {
			lastAnimation = animation;
			lastXFine = xFine;
			lastYFine = yFine;
			lastXp = xp;
			lastActivityMillis = now;
			notified = false;
			return;
		}
		if (!notified && now - lastActivityMillis >= delaySeconds * 1000L) {
			notified = true;
			notifyIdle();
		}
	}

	/**
	 * Desktop movement-idle rule: the tile changed before, no tile change for the
	 * delay and no animation now means the player has stopped moving. One alert
	 * per stop. Tile tracking always runs so switching the alert on mid-stop works.
	 */
	private static void checkMovementIdle(long now, int xFine, int yFine, int animation) {
		final int tileX = xFine >> 7;
		final int tileY = yFine >> 7;
		if (tileX == lastTileX && tileY == lastTileY) {
			if (notifyPosition && animation == -1 && now - lastMovingMillis >= delaySeconds * 1000L) {
				notifyPosition = false;
				if (movementEnabled) {
					notifyMovement();
				}
			}
		} else {
			notifyPosition = true;
			lastTileX = tileX;
			lastTileY = tileY;
			lastMovingMillis = now;
		}
	}

	/** Desktop threshold rules and one-shot hysteresis, using the client's own state. */
	private static void checkThresholds() {
		if (hitpointsEnabled) {
			final int threshold = hitpointsThreshold;
			if (PlayerSkillXpTable.baseLevels[HITPOINTS] > threshold) {
				if (PlayerSkillXpTable.boostedLevels[HITPOINTS] <= threshold) {
					if (!notifyHitpoints) {
						notifyHitpoints = true;
						notify("Idle hitpoints alert shown: ", LOW_HITPOINTS_MESSAGE);
					}
				} else {
					notifyHitpoints = false;
				}
			}
		}
		if (prayerEnabled) {
			final int threshold = prayerThreshold;
			if (PlayerSkillXpTable.baseLevels[PRAYER] > threshold) {
				if (PlayerSkillXpTable.boostedLevels[PRAYER] <= threshold) {
					if (!notifyPrayer) {
						notifyPrayer = true;
						notify("Idle prayer alert shown: ", LOW_PRAYER_MESSAGE);
					}
				} else {
					notifyPrayer = false;
				}
			}
		}
		if (!energyKnown) {
			// Wait for the server's first energy value so the client default 0
			// does not look like a drop below the high threshold.
			if (Player.runEnergy > 0) {
				energyKnown = true;
				shouldNotifyLowEnergy = Player.runEnergy > lowEnergyThreshold;
				shouldNotifyHighEnergy = Player.runEnergy < highEnergyThreshold;
			}
			return;
		}
		if (lowEnergyEnabled) {
			if (Player.runEnergy <= lowEnergyThreshold) {
				if (shouldNotifyLowEnergy) {
					shouldNotifyLowEnergy = false;
					notify("Idle low energy alert shown: ", LOW_ENERGY_MESSAGE);
				}
			} else {
				shouldNotifyLowEnergy = true;
			}
		}
		if (highEnergyEnabled) {
			if (Player.runEnergy >= highEnergyThreshold) {
				if (shouldNotifyHighEnergy) {
					shouldNotifyHighEnergy = false;
					notify("Idle high energy alert shown: ", HIGH_ENERGY_MESSAGE);
				}
			} else {
				shouldNotifyHighEnergy = true;
			}
		}
	}

	private static int totalXp() {
		int total = 0;
		for (int i = 0; i < PlayerSkillXpTable.experience.length; i++) {
			if (PlayerSkillXpTable.ENABLED_SKILLS[i]) {
				total += PlayerSkillXpTable.experience[i];
			}
		}
		return total;
	}

	private static void notifyIdle() {
		Log.i(TAG, "Idle alert shown: " + IDLE_MESSAGE);
		if (appContext == null) {
			return;
		}
		mainHandler.post(() -> Toast.makeText(appContext, IDLE_MESSAGE, Toast.LENGTH_SHORT).show());
	}

	private static void notifyMovement() {
		notify("Idle movement alert shown: ", MOVEMENT_MESSAGE);
	}

	private static void notify(String logPrefix, String message) {
		Log.i(TAG, logPrefix + message);
		if (appContext == null) {
			return;
		}
		mainHandler.post(() -> Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show());
	}
}
