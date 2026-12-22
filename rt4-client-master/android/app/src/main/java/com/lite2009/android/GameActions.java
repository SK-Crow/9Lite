package com.lite2009.android;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;

import rt4.Camera;
import rt4.Chat;
import rt4.Component;
import rt4.InterfaceList;
import rt4.LiteHooks;
import rt4.PlayerSkillXpTable;
import rt4.MiniMap;
import rt4.MiniMenu;
import rt4.client;

/**
 * 2009Lite Android: runs actions that touch client state (tab switches,
 * config toggles, camera) on the game thread. The Android UI runs on its own
 * thread, so a hotkey posts here and {@link rt4.GameShell#mainInputLoop} drains
 * the queue through {@link LiteHooks.Listener#frame()}.
 */
final class GameActions {
	private static final String TAG = "2009Lite";
	private static final ConcurrentLinkedQueue<Runnable> queue = new ConcurrentLinkedQueue<>();
	private static final Handler mainHandler = new Handler(Looper.getMainLooper());
	private static boolean installed;
	private static boolean chatHiddenRestored;
	/** The tab last selected, a TAB_PANES index; the default is the inventory (3). */
	private static volatile int activeTab = 3;
	/** Adds [HH:mm] before chat lines when on (the sidebar Chat timestamps switch). */
	private static volatile boolean chatTimestamps;
	private static volatile boolean virtualLevels;
	private static volatile boolean virtualTotalLevel = true;
	private static volatile boolean collapseGameChat;
	private static volatile boolean collapsePlayerChat;
	/** MiniMap.zoomOffset: -20 zooms in the most, +10 zooms out the most, 0 is default. */
	private static volatile int minimapZoom;

	private GameActions() {
	}

	static synchronized void install() {
		if (installed) {
			return;
		}
		installed = true;
		LiteHooks.setListener(new LiteHooks.Listener() {
			@Override
			public void gameTick() {
				Metronome.onGameTick();
				Ammo.onGameTick();
			}

			/** Seeds the Boosts plugin state when the player logs in and clears it on exit. */
			@Override
			public void gameStateChanged(int state) {
				Boosts.onGameStateChanged(state);
				Ammo.onGameStateChanged(state);
			}

			/** Boosts plugin: tracks boosted and drained skills from stat updates. */
			@Override
			public void statChanged(int skill, int xp, int baseLevel, int boostedLevel) {
				Boosts.onStatChanged(skill, baseLevel, boostedLevel);
			}

			@Override
			public void frame() {
				drain();
				InterfaceList.keepChatBoxCollapsed();
				restoreChatHidden();
				// The client resets MiniMap.zoomOffset on login, so put the setting back.
				if (client.gameState == 30 && MiniMap.zoomOffset != minimapZoom) {
					MiniMap.zoomOffset = minimapZoom;
				}
				IdleAlerts.onFrame();
			}

			/** A tap on the minimap compass points the camera north (stock behaviour). */
			@Override
			public boolean compassClicked() {
				post(() -> Camera.yawTarget = 0.0d);
				return true;
			}

			/** Saves the login pair when the Account plugin's Remember account is on. */
			@Override
			public void loginAttempted(String username, String password) {
				Account.loginAttempted(username, password);
			}

			/** The saved account rt4.AutoLogin sends on the Please Log In screen. */
			@Override
			public LiteHooks.Account rememberedAccount() {
				return Account.rememberedAccount();
			}

			/** Remembers the tab last opened so the next launch comes back to it. */
			@Override
			public void tabSelected(int index) {
				if (index >= 0) {
					activeTab = index;
					AppConfig.putInt("lastTab", index);
				}
			}

			/** Background alerts for private messages and public chat name mentions. */
			@Override
			public void chatMessage(int type, String name, String message, String sender) {
				ChatAlerts.onChatMessage(type, name, message);
				ChatToggleButton.onChatMessage(type, message);
				ChatHistory.onChatMessage(type, name, message, sender);
			}

			/** Collapses a repeated chat line into "text (N)", like RuneLite Chat Filter. */
			@Override
			public String collapseChat(int previousType, int type, String name, String message,
					String previousName, String previousMessage) {
				if (previousType != type) {
					return null;
				}
				final boolean collapse;
				if (type == 1 || type == 2) {
					collapse = collapsePlayerChat;
				} else {
					collapse = collapseGameChat && isCollapsibleGame(type);
				}
				if (!collapse) {
					return null;
				}
				if (name == null ? previousName != null : !name.equals(previousName)) {
					return null;
				}
				final String base = message == null ? "" : message;
				final String previous = previousMessage == null ? "" : previousMessage;
				if (base.isEmpty()) {
					return null;
				}
				final int count;
				if (previous.equals(base)) {
					count = 2;
				} else if (previous.startsWith(base + " (") && previous.endsWith(")")) {
					try {
						count = Integer.parseInt(previous.substring(base.length() + 2, previous.length() - 1)) + 1;
					} catch (NumberFormatException ex) {
						return null;
					}
					if (count < 3) {
						return null;
					}
				} else {
					return null;
				}
				return base + " (" + count + ")";
			}

			/** Level for a skill's XP on the skills tab while Virtual levels is on. */
			@Override
			public int skillTabLevel(int skill, int actualLevel, int xp) {
				if (!virtualLevels || skill < 0 || skill >= PlayerSkillXpTable.ENABLED_SKILLS.length
						|| !PlayerSkillXpTable.ENABLED_SKILLS[skill]) {
					return actualLevel;
				}
				return virtualLevelForXp(xp);
			}

			/** Counts virtual levels in the skills tab total when Virtual total level is on. */
			@Override
			public int skillTabTotalLevel(int skill, int actualLevel, int xp) {
				if (!virtualLevels || !virtualTotalLevel) {
					return actualLevel;
				}
				return skillTabLevel(skill, actualLevel, xp);
			}

			/** [HH:mm] before each chat line when Chat timestamps is on; stored text stays clean. */
			@Override
			public String chatTimestamp(int type, String name, String message, long epochSeconds) {
				if (!chatTimestamps || epochSeconds <= 0L) {
					return null;
				}
				return new SimpleDateFormat("[HH:mm] ", Locale.US).format(new Date(epochSeconds * 1000L));
			}
		});
	}

	/**
	 * Collapses or restores the chatbox and saves the state for the next launch.
	 * Only a real change is saved, so a tap before the login chat opens does not
	 * clear the saved value.
	 */
	static void toggleChatBox() {
		post(() -> {
			final boolean before = InterfaceList.isChatBoxCollapsed();
			final boolean after = InterfaceList.toggleChatBox();
			if (after != before) {
				AppConfig.putBoolean("chatHidden", after);
			}
		});
	}

	/** Applies the saved collapsed chatbox once per process, as soon as the chat is open. */
	private static void restoreChatHidden() {
		if (chatHiddenRestored || client.gameState != 30) {
			return;
		}
		if (!AppConfig.getBoolean("chatHidden", false)) {
			chatHiddenRestored = true;
			return;
		}
		if (InterfaceList.isChatBoxCollapsed() || InterfaceList.toggleChatBox()) {
			chatHiddenRestored = true;
		}
	}

	/** Turns the [HH:mm] chat line prefix on or off and redraws the chat lines. */
	static void setChatTimestamps(boolean value) {
		chatTimestamps = value;
		post(() -> Chat.transmitAt = InterfaceList.transmitTimer);
	}

	static boolean isChatTimestamps() {
		return chatTimestamps;
	}

	/** Empties the chatbox history and saved Chat History file on the game thread. */
	static void clearChat() {
		post(() -> {
			Chat.clear();
			ChatHistory.clear();
		});
	}

	/** Turns virtual skill levels past 99 on or off and redraws the skills tab. */
	static void setVirtualLevels(boolean value) {
		virtualLevels = value;
		LiteHooks.skillTabChanged();
	}

	static boolean isVirtualLevels() {
		return virtualLevels;
	}

	/** Turns counting virtual levels in the total level on or off and redraws the skills tab. */
	static void setVirtualTotalLevel(boolean value) {
		virtualTotalLevel = value;
		LiteHooks.skillTabChanged();
	}

	static boolean isVirtualTotalLevel() {
		return virtualTotalLevel;
	}

	/** Sets the minimap zoom offset (-20 in to +10 out) on the game thread. */
	static void setMinimapZoom(int offset) {
		minimapZoom = Math.max(-20, Math.min(10, offset));
		if (client.gameState == 30) {
			post(() -> MiniMap.zoomOffset = minimapZoom);
		}
	}

	static int getMinimapZoom() {
		return minimapZoom;
	}

	static void setCollapseGameChat(boolean value) {
		collapseGameChat = value;
	}

	static boolean isCollapseGameChat() {
		return collapseGameChat;
	}

	static void setCollapsePlayerChat(boolean value) {
		collapsePlayerChat = value;
	}

	static boolean isCollapsePlayerChat() {
		return collapsePlayerChat;
	}

	private static boolean isCollapsibleGame(int type) {
		switch (type) {
			case 0:
			case 4:
			case 27:
			case 28:
			case 29:
			case 105:
			case 116:
				return true;
			default:
				return false;
		}
	}

	/**
	 * RuneLite Experience.getLevelForXp: the level for an XP total from 1 to 126.
	 * The table stops at 126, which is 200M XP (the maximum skill XP).
	 */
	private static int virtualLevelForXp(int xp) {
		if (xp < 0) {
			return 1;
		}
		int total = 0;
		for (int level = 1; level <= 126; level++) {
			total += (int) ((double) level + 300.0D * Math.pow(2.0D, (double) level / 7.0D));
			if (xp < total / 4) {
				return level;
			}
		}
		return 126;
	}

	/** Sets the tab shown at start from lastTab, or the inventory when it is -1. */
	static void setActiveTab(int index) {
		activeTab = index >= 0 ? index : 3;
	}

	/** The tab last selected (a TAB_PANES index), for the side stone highlight. */
	static int activeTab() {
		return activeTab;
	}

	static void post(Runnable action) {
		queue.add(action);
	}

	/** Chat filter picked from the long-press list (0 All .. 6 Assist). */
	static void applyChatFilter(int index) {
		post(() -> InterfaceList.applyChatFilter(index));
	}

	/** Long-press on the chat toggle: run the game's own Report Abuse button option. */
	static void reportAbuse() {
		post(() -> {
			Component report = InterfaceList.chatReportButton();
			if (report != null) {
				MiniMenu.clickComponentFirstOption(report);
			}
		});
	}

	static void postToMain(Runnable action) {
		mainHandler.post(action);
	}

	private static void drain() {
		Runnable action;
		while ((action = queue.poll()) != null) {
			try {
				action.run();
			} catch (Throwable ex) {
				Log.w(TAG, "Game action failed", ex);
			}
		}
	}
}
