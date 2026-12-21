package com.lite2009.android;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.concurrent.ConcurrentLinkedQueue;

import rt4.Camera;
import rt4.Component;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.client;

/**
 * 2009Lite Android HUD: five hotkeys on the left edge and a settings button,
 * shown only while logged in. Hotkey actions run on the game thread through
 * the LiteHooks frame callback.
 */
final class MobileHud {
	interface Host {
		boolean canShowHud();

		void showKeyboard();
	}

	private final Activity activity;
	private final FrameLayout root;
	private final Host host;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private final ConcurrentLinkedQueue<Runnable> gameQueue = new ConcurrentLinkedQueue<>();
	private final FrameLayout hud;
	private final Button[] hotkeyButtons = new Button[5];
	private final String[] shownActions = new String[5];
	private boolean attached;

	private final Runnable poll = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			boolean show = host.canShowHud() && client.gameState == 30;
			int want = show ? android.view.View.VISIBLE : android.view.View.GONE;
			if (hud.getVisibility() != want) {
				hud.setVisibility(want);
			}
			refreshLabels();
			mainHandler.postDelayed(this, 400L);
		}
	};

	MobileHud(Activity activity, FrameLayout root, Host host) {
		this.activity = activity;
		this.root = root;
		this.host = host;
		this.hud = new FrameLayout(activity);
		LinearLayout column = new LinearLayout(activity);
		column.setOrientation(LinearLayout.VERTICAL);
		column.setClickable(false);

		int size = dp(38);
		int margin = dp(3);
		for (int i = 0; i < hotkeyButtons.length; i++) {
			final int index = i;
			Button button = new Button(activity);
			button.setAllCaps(false);
			button.setTextSize(10);
			button.setTextColor(Color.WHITE);
			button.setMinWidth(dp(48));
			button.setMinimumWidth(dp(48));
			button.setMinHeight(size);
			button.setMinimumHeight(size);
			button.setPadding(dp(6), 0, dp(6), 0);
			button.setBackground(roundRect(0x99101010, dp(8)));
			button.setOnClickListener(view -> enqueueAction(index));
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
					LinearLayout.LayoutParams.WRAP_CONTENT, size);
			lp.topMargin = margin;
			lp.bottomMargin = margin;
			column.addView(button, lp);
			hotkeyButtons[i] = button;
			shownActions[i] = null;
		}

		Button settings = new Button(activity);
		settings.setAllCaps(false);
		settings.setTextSize(10);
		settings.setText("\u2699");
		settings.setTextColor(Color.WHITE);
		settings.setMinWidth(dp(48));
		settings.setMinimumWidth(dp(48));
		settings.setMinHeight(size);
		settings.setMinimumHeight(size);
		settings.setPadding(dp(6), 0, dp(6), 0);
		settings.setBackground(roundRect(0x99101010, dp(8)));
		settings.setOnClickListener(view -> mainHandler.post(() -> MobileSettings.show(activity, root, this::refreshLabels)));
		LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, size);
		settingsLp.topMargin = margin * 2;
		column.addView(settings, settingsLp);

		FrameLayout.LayoutParams columnLp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
		columnLp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
		columnLp.leftMargin = dp(6);
		hud.addView(column, columnLp);
		hud.setClickable(false);
		hud.setVisibility(android.view.View.GONE);
		root.addView(hud, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
		attached = true;
		mainHandler.postDelayed(poll, 250L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(poll);
	}

	/** Drains queued hotkey actions; called on the game thread once per frame. */
	void drainGameQueue() {
		Runnable action;
		while ((action = gameQueue.poll()) != null) {
			action.run();
		}
	}

	private void enqueueAction(int index) {
		final String action = hotkeyAction(index);
		gameQueue.add(() -> perform(action));
	}

	private static String hotkeyAction(int index) {
		switch (index) {
			case 0:
				return GlobalConfig.TOUCH_HOTKEY_1;
			case 1:
				return GlobalConfig.TOUCH_HOTKEY_2;
			case 2:
				return GlobalConfig.TOUCH_HOTKEY_3;
			case 3:
				return GlobalConfig.TOUCH_HOTKEY_4;
			case 4:
				return GlobalConfig.TOUCH_HOTKEY_5;
			default:
				return "none";
		}
	}

	private void refreshLabels() {
		for (int i = 0; i < hotkeyButtons.length; i++) {
			String action = hotkeyAction(i);
			if (action == null) {
				action = "none";
			}
			if (!action.equals(shownActions[i])) {
				shownActions[i] = action;
				hotkeyButtons[i].setText(labelFor(action));
			}
		}
	}

	static String labelFor(String action) {
		if (action == null) {
			return "-";
		}
		switch (action.toLowerCase(java.util.Locale.ROOT)) {
			case "inventory":
				return "Inv";
			case "prayer":
				return "Pray";
			case "magic":
				return "Spell";
			case "stats":
				return "Stats";
			case "combat":
				return "Combat";
			case "quests":
				return "Quests";
			case "worn":
				return "Equip";
			case "follower":
				return "Follower";
			case "friends":
				return "Friends";
			case "ignore":
				return "Ignore";
			case "clan":
				return "Clan";
			case "options":
				return "Options";
			case "emotes":
				return "Emotes";
			case "music":
				return "Music";
			case "taptodrop":
				return "Drop";
			case "singletap":
				return "1-Tap";
			case "cameranorth":
				return "North";
			case "keyboard":
				return "Keys";
			case "none":
			default:
				return "-";
		}
	}

	private static int tabIndexFor(String action) {
		switch (action) {
			case "combat":
				return 0;
			case "stats":
				return 1;
			case "quests":
				return 2;
			case "inventory":
				return 3;
			case "worn":
				return 4;
			case "prayer":
				return 5;
			case "magic":
				return 6;
			case "follower":
				return 7;
			case "friends":
				return 8;
			case "ignore":
				return 9;
			case "clan":
				return 10;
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

	private void perform(String rawAction) {
		if (rawAction == null) {
			return;
		}
		String action = rawAction.toLowerCase(java.util.Locale.ROOT);
		if (action.equals("none") || action.isEmpty()) {
			return;
		}
		if (action.equals("taptodrop")) {
			GlobalConfig.TOUCH_TAP_TO_DROP = !GlobalConfig.TOUCH_TAP_TO_DROP;
			AppConfig.putBoolean("touchTapToDrop", GlobalConfig.TOUCH_TAP_TO_DROP);
			toastMessage("Tap to drop: " + (GlobalConfig.TOUCH_TAP_TO_DROP ? "on" : "off"));
			return;
		}
		if (action.equals("singletap")) {
			GlobalConfig.TOUCH_SINGLE_TAP = !GlobalConfig.TOUCH_SINGLE_TAP;
			AppConfig.putBoolean("touchSingleTap", GlobalConfig.TOUCH_SINGLE_TAP);
			toastMessage("Single-tap mode: " + (GlobalConfig.TOUCH_SINGLE_TAP ? "on" : "off"));
			return;
		}
		if (action.equals("cameranorth")) {
			Camera.yawTarget = 0.0d;
			return;
		}
		if (action.equals("keyboard")) {
			mainHandler.post(host::showKeyboard);
			return;
		}
		int tab = tabIndexFor(action);
		if (tab >= 0) {
			Component button = InterfaceList.tabButton(tab);
			if (button != null) {
				InterfaceList.selectTab(button);
			}
			return;
		}
		toastMessage("Unknown hotkey action: " + rawAction);
	}

	private void toastMessage(final String text) {
		mainHandler.post(() -> Toast.makeText(activity, text, Toast.LENGTH_SHORT).show());
	}

	private GradientDrawable roundRect(int color, int radius) {
		GradientDrawable shape = new GradientDrawable();
		shape.setColor(color);
		shape.setCornerRadius(radius);
		return shape;
	}

	private int dp(int value) {
		return Math.round(value * activity.getResources().getDisplayMetrics().density);
	}
}
