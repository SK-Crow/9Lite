package com.lite2009.android;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.Locale;

import rt4.Camera;
import rt4.Chat;
import rt4.ClientProt;
import rt4.Component;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.VarpDomain;

/**
 * 2009Lite Android hotkeys: five sidebar buttons whose tap and long-press action
 * names come from the shared config (touchHotkey1..5 copied to
 * GlobalConfig.TOUCH_HOTKEY_1..5, and touchHotkeyLong1..5 copied to
 * GlobalConfig.TOUCH_HOTKEY_LONG_1..5).
 *
 * <p>Actions: open a game tab (inventory, prayer, magic, stats, combat, worn,
 * quests, friends, ignore, clan, settings, emotes, music, follower), toggle
 * tap-to-drop or single-tap mode, point the camera north, open the soft
 * keyboard, save a screenshot, cycle the popout panel, open the Notes page,
 * toggle run/walk, open the world map, toggle chat, toggle the sidebar, copy the last
 * chat line, clear the chatbox, or none. Actions run on the game thread through
 * GameActions so the same client calls a desktop tab click makes are used.</p>
 */
final class Hotkeys {
	private static final String TAG = "2009Lite";
	static final int SLOTS = 5;
	/** The actions the picker offers, in the config's own action names. */
	static final String[] ACTIONS = {
			"inventory", "prayer", "magic", "stats", "combat", "worn", "quests", "friends",
			"ignore", "clan", "settings", "emotes", "music", "follower", "tapToDrop",
			"singleTap", "north", "keyboard", "screenshot", "panel", "notes", "run", "map", "chat", "sidebar",
			"copyChat", "clearChat", "none"
	};

	/** The popout panel, set by MainActivity so the panel and notes actions can reach it. */
	private static volatile PopoutPanel popout;
	/** The right sidebar, set by MainActivity so the sidebar action can toggle it. */
	private static volatile LiteSidebar sidebar;

	private Hotkeys() {
	}

	static void setPopout(PopoutPanel panel) {
		popout = panel;
	}

	static void setSidebar(LiteSidebar value) {
		sidebar = value;
	}

	/** The index of an action (or an alias) in {@link #ACTIONS}, or -1 when unknown. */
	static int indexOf(String action) {
		final String a = canonical(action);
		for (int i = 0; i < ACTIONS.length; i++) {
			if (ACTIONS[i].equals(a)) {
				return i;
			}
		}
		return -1;
	}

	/** Saves a picked action to config.json and to the live config field. */
	static void setAction(int slot, String action) {
		final String a = canonical(action);
		final String key = "touchHotkey" + slot;
		switch (slot) {
			case 1:
				GlobalConfig.TOUCH_HOTKEY_1 = a;
				break;
			case 2:
				GlobalConfig.TOUCH_HOTKEY_2 = a;
				break;
			case 3:
				GlobalConfig.TOUCH_HOTKEY_3 = a;
				break;
			case 4:
				GlobalConfig.TOUCH_HOTKEY_4 = a;
				break;
			case 5:
				GlobalConfig.TOUCH_HOTKEY_5 = a;
				break;
			default:
				return;
		}
		AppConfig.putString(key, a);
	}

	/** Saves a picked long-press action to config.json and to the live config field. */
	static void setLongAction(int slot, String action) {
		final String a = canonical(action);
		final String key = "touchHotkeyLong" + slot;
		switch (slot) {
			case 1:
				GlobalConfig.TOUCH_HOTKEY_LONG_1 = a;
				break;
			case 2:
				GlobalConfig.TOUCH_HOTKEY_LONG_2 = a;
				break;
			case 3:
				GlobalConfig.TOUCH_HOTKEY_LONG_3 = a;
				break;
			case 4:
				GlobalConfig.TOUCH_HOTKEY_LONG_4 = a;
				break;
			case 5:
				GlobalConfig.TOUCH_HOTKEY_LONG_5 = a;
				break;
			default:
				return;
		}
		AppConfig.putString(key, a);
	}

	/** Maps the older alias names to the canonical action names. */
	private static String canonical(String action) {
		final String a = normalize(action);
		switch (a) {
			case "skills":
				return "stats";
			case "equipment":
				return "worn";
			case "options":
				return "settings";
			case "summoning":
				return "follower";
			case "popout":
				return "panel";
			case "notepad":
				return "notes";
			case "runwalk":
			case "togglerun":
				return "run";
			case "worldmap":
				return "map";
			case "togglechat":
				return "chat";
			case "togglesidebar":
			case "minimizesidebar":
				return "sidebar";
			case "copychat":
			case "copylastchat":
			case "copylast":
				return "copychat";
			case "clearchat":
			case "clearchatlog":
				return "clearchat";
			default:
				return a;
		}
	}

	static String action(int slot) {
		switch (slot) {
			case 1:
				return GlobalConfig.TOUCH_HOTKEY_1;
			case 2:
				return GlobalConfig.TOUCH_HOTKEY_2;
			case 3:
				return GlobalConfig.TOUCH_HOTKEY_3;
			case 4:
				return GlobalConfig.TOUCH_HOTKEY_4;
			case 5:
				return GlobalConfig.TOUCH_HOTKEY_5;
			default:
				return "none";
		}
	}

	static String longAction(int slot) {
		switch (slot) {
			case 1:
				return GlobalConfig.TOUCH_HOTKEY_LONG_1;
			case 2:
				return GlobalConfig.TOUCH_HOTKEY_LONG_2;
			case 3:
				return GlobalConfig.TOUCH_HOTKEY_LONG_3;
			case 4:
				return GlobalConfig.TOUCH_HOTKEY_LONG_4;
			case 5:
				return GlobalConfig.TOUCH_HOTKEY_LONG_5;
			default:
				return "none";
		}
	}

	static String label(String action) {
		String a = normalize(action);
		switch (a) {
			case "inventory":
				return "Inventory";
			case "prayer":
				return "Prayer";
			case "magic":
				return "Magic";
			case "stats":
			case "skills":
				return "Stats";
			case "combat":
				return "Combat";
			case "worn":
			case "equipment":
				return "Worn";
			case "quests":
				return "Quests";
			case "friends":
				return "Friends";
			case "ignore":
				return "Ignore";
			case "clan":
				return "Clan";
			case "settings":
			case "options":
				return "Settings";
			case "emotes":
				return "Emotes";
			case "music":
				return "Music";
			case "follower":
			case "summoning":
				return "Follower";
			case "taptodrop":
				return "Tap to drop";
			case "singletap":
				return "Single-tap";
			case "north":
				return "Camera north";
			case "keyboard":
				return "Keyboard";
			case "screenshot":
				return "Screenshot";
			case "panel":
			case "popout":
				return "Popout panel";
			case "notes":
			case "notepad":
				return "Notes";
			case "run":
			case "runwalk":
			case "togglerun":
				return "Run/walk";
			case "map":
			case "worldmap":
				return "World map";
			case "chat":
			case "togglechat":
				return "Toggle chat";
			case "sidebar":
			case "togglesidebar":
				return "Sidebar";
			case "copychat":
			case "copylastchat":
				return "Copy chat";
			case "clearchat":
			case "clearchatlog":
				return "Clear chat";
			case "none":
			case "":
				return "None";
			default:
				return action;
		}
	}

	/**
	 * Runs the action. Tab actions and toggles run on the game thread; the
	 * keyboard action runs on the UI thread. {@code after} runs on the UI
	 * thread after a toggle changed the config so the sidebar can refresh.
	 */
	static void run(final Activity activity, final KeyboardInput keyboard, final GameView gameView, String action, final Runnable after) {
		final String a = normalize(action);
		final int tab = tabIndex(a);
		if (tab >= 0) {
			GameActions.post(() -> {
				Component button = InterfaceList.tabButton(tab);
				if (button == null || !InterfaceList.selectTab(button)) {
					Log.w(TAG, "Hotkey: tab " + a + " is not open");
				}
			});
			return;
		}
		switch (a) {
			case "taptodrop":
				toggle(activity, true, after);
				break;
			case "singletap":
				toggle(activity, false, after);
				break;
			case "north":
				GameActions.post(() -> Camera.yawTarget = 0.0d);
				break;
			case "keyboard":
				if (keyboard != null) {
					activity.runOnUiThread(keyboard::showSoftKeyboard);
				}
				break;
			case "screenshot":
				Screenshots.capture(activity, gameView);
				break;
			case "panel":
				if (popout != null) {
					activity.runOnUiThread(popout::cycleModeFromHotkey);
				}
				break;
			case "notes":
				if (popout != null) {
					activity.runOnUiThread(popout::openNotesFromHotkey);
				}
				break;
			case "run":
				toggleRun(activity);
				break;
			case "map":
				GameActions.post(() -> {
					if (!InterfaceList.openWorldMap()) {
						Log.w(TAG, "Hotkey: world map globe is not open");
					}
				});
				break;
			case "chat":
				GameActions.toggleChatBox();
				break;
			case "sidebar":
				if (sidebar != null) {
					activity.runOnUiThread(sidebar::toggle);
				}
				break;
			case "copychat":
				copyLastChat(activity);
				break;
			case "clearchat":
				GameActions.clearChat();
				Toast.makeText(activity, "Chat cleared", Toast.LENGTH_SHORT).show();
				break;
			default:
				// "none" or an unknown action name: do nothing.
				break;
		}
	}

	/** Copies the newest chat line (name and text, tags removed) to the Android clipboard. */
	private static void copyLastChat(final Activity activity) {
		GameActions.post(() -> {
			String line = null;
			if (Chat.size > 0 && Chat.messages[0] != null) {
				final String message = stripTags(Chat.messages[0].toString()).trim();
				final String name = Chat.names[0] == null ? "" : stripTags(Chat.names[0].toString()).trim();
				line = name.isEmpty() ? message : name + ": " + message;
			}
			final String text = line;
			GameActions.postToMain(() -> {
				if (text == null || text.isEmpty()) {
					Toast.makeText(activity, "No chat line to copy", Toast.LENGTH_SHORT).show();
					return;
				}
				final ClipboardManager clipboard =
						(ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
				if (clipboard == null) {
					Toast.makeText(activity, "Clipboard not available", Toast.LENGTH_SHORT).show();
					return;
				}
				clipboard.setPrimaryClip(ClipData.newPlainText("9Lite chat", text));
				Toast.makeText(activity, "Chat line copied", Toast.LENGTH_SHORT).show();
			});
		});
	}

	private static String stripTags(String value) {
		return value.replaceAll("<[^>]*>", "");
	}

	/**
	 * Toggles run/walk by clicking the run orb component (750/1), or the Options
	 * tab Run button (261/3) if the orb is missing. Run state is varp 173.
	 */
	static void toggleRun(final Activity activity) {
		GameActions.post(() -> {
			if (!clickComponent(750, 1)) {
				clickComponent(261, 3);
			}
			new Handler(Looper.getMainLooper()).postDelayed(() -> Toast.makeText(activity,
					VarpDomain.varp[173] != 0 ? "Run: on" : "Run: off", Toast.LENGTH_SHORT).show(), 450L);
		});
	}

	private static boolean clickComponent(int iface, int child) {
		final int id = (iface << 16) | child;
		try {
			if (InterfaceList.getComponent(id) == null) {
				return false;
			}
			ClientProt.sendButtonClick(JagString.EMPTY, -1, 1, id);
			return true;
		} catch (RuntimeException ex) {
			Log.w(TAG, "Hotkey: could not click " + iface + "/" + child, ex);
			return false;
		}
	}

	private static void toggle(final Activity activity, final boolean tapToDrop, final Runnable after) {
		GameActions.post(() -> {
			final boolean value;
			if (tapToDrop) {
				value = !GlobalConfig.TOUCH_TAP_TO_DROP;
				GlobalConfig.TOUCH_TAP_TO_DROP = value;
				AppConfig.putBoolean("touchTapToDrop", value);
			} else {
				value = !GlobalConfig.TOUCH_SINGLE_TAP;
				GlobalConfig.TOUCH_SINGLE_TAP = value;
				AppConfig.putBoolean("touchSingleTap", value);
			}
			final String message = (tapToDrop ? "Tap to drop: " : "Single-tap mode: ") + (value ? "on" : "off");
			GameActions.postToMain(() -> {
				Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
				if (after != null) {
					after.run();
				}
			});
		});
	}

	/** Opens a side tab by action name on the game thread (used by the minimap orbs). */
	static void openTab(final String action) {
		final int tab = tabIndex(action);
		if (tab < 0) {
			return;
		}
		GameActions.post(() -> {
			Component button = InterfaceList.tabButton(tab);
			if (button == null || !InterfaceList.selectTab(button)) {
				Log.w(TAG, "Tab " + action + " is not open");
			}
		});
	}

	private static int tabIndex(String action) {
		switch (action) {
			case "combat":
				return 0;
			case "stats":
			case "skills":
				return 1;
			case "quests":
				return 2;
			case "inventory":
				return 3;
			case "worn":
			case "equipment":
				return 4;
			case "prayer":
				return 5;
			case "magic":
				return 6;
			case "follower":
			case "summoning":
				return 7;
			case "friends":
				return 8;
			case "ignore":
				return 9;
			case "clan":
				return 10;
			case "settings":
			case "options":
				return 11;
			case "emotes":
				return 12;
			case "music":
				return 13;
			default:
				return -1;
		}
	}

	private static String normalize(String action) {
		return action == null ? "" : action.trim().toLowerCase(Locale.US);
	}
}
