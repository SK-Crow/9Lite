package com.lite2009.android;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.app.AlertDialog;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import rt4.AudioChannel;
import rt4.Camera;
import rt4.GameShell;
import rt4.GlobalConfig;
import rt4.client;

/**
 * 2009Lite Android sidebar, on the right like the desktop 9Lite window.
 *
 * <p>It is docked on the right edge with a narrow rail, like the desktop 9Lite
 * window: the panel is open by default and the rail icon minimizes or reopens
 * it. The game view shrinks to keep the whole canvas visible beside the dock.
 * The colours follow the desktop ColorScheme: dark gray panel, light gray text
 * and the orange 9Lite accent. Every setting applies at once and is saved to
 * files/config.json.</p>
 */
final class LiteSidebar {
	interface Host {
		boolean canShow();
	}

	private interface BoolCallback {
		void onValue(boolean value);
	}

	private interface IntCallback {
		void onValue(int value);
	}

	private static final int COLOR_BG = 0xFF1E1E1E;
	private static final int COLOR_DARK = 0xFF171717;
	private static final int COLOR_TEXT = 0xFFC6C6C6;
	private static final int COLOR_MUTED = 0xFFA5A5A5;
	private static final int COLOR_ORANGE = 0xFFDC8A00;
	private static final int COLOR_MEDIUM = 0xFF4D4D4D;
	/** Slider label formats for {@link #addSlider}. */
	private static final int FORMAT_DECIMAL = 0;
	private static final int FORMAT_MS = 1;
	private static final int FORMAT_DP = 2;
	private static final int FORMAT_SECONDS = 3;
	private static final int FORMAT_COUNT = 4;
	private static final int FORMAT_MINIMAP_ZOOM = 5;
	private static final int FORMAT_MINUTES = 6;
	private static final int FORMAT_PLAIN = 7;
	private static final int FORMAT_PERCENT = 8;

	private static final int[] FPS_VALUES = {0, 15, 20, 30, 60, -1};
	private static final String[] FPS_LABELS = {"Monitor", "15", "20", "30", "60", "Uncapped"};
	private static final int[] RENDER_SCALE_VALUES = {100, 75, 50};
	private static final String[] RENDER_SCALE_LABELS = {"100%", "75%", "50%"};

	private final Activity activity;
	private final Host host;
	private final GameView gameView;
	private final KeyboardInput keyboardInput;
	private final LinearLayout dock;
	private final LinearLayout panel;
	private final Button toggleButton;
	private final int panelWidth;
	private final int railWidth;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private final List<Runnable> refreshers = new ArrayList<>();
	private boolean open = true;
	private boolean dockUiReady;
	private boolean dockVisible;
	private boolean attached = true;
	private boolean refreshing;

	private final Runnable poll = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			syncVisibility();
			mainHandler.postDelayed(this, 250L);
		}
	};

	LiteSidebar(Activity activity, FrameLayout root, GameView gameView, KeyboardInput keyboardInput, Host host) {
		this.activity = activity;
		this.gameView = gameView;
		this.keyboardInput = keyboardInput;
		this.host = host;
		int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
		this.panelWidth = Math.max(dp(150), Math.min(dp(230), screenWidth * 34 / 100));
		this.railWidth = dp(44);
		this.open = !AppConfig.getBoolean("sidebarMinimized", false);

		panel = new LinearLayout(activity);
		panel.setOrientation(LinearLayout.VERTICAL);
		panel.setBackgroundColor(COLOR_BG);
		panel.setClickable(true);

		// Header: product name in the orange accent and a close chevron.
		LinearLayout header = new LinearLayout(activity);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding(dp(12), dp(6), dp(4), dp(6));
		TextView title = new TextView(activity);
		title.setText("9Lite");
		title.setTextColor(COLOR_ORANGE);
		title.setTextSize(18);
		title.setTypeface(null, android.graphics.Typeface.BOLD);
		header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		Button close = new Button(activity);
		close.setText("\u203A");
		close.setAllCaps(false);
		close.setTextColor(COLOR_TEXT);
		close.setTextSize(22);
		close.setBackgroundColor(Color.TRANSPARENT);
		close.setPadding(0, 0, 0, 0);
		close.setMinWidth(dp(40));
		close.setMinimumWidth(dp(40));
		close.setMinHeight(dp(36));
		close.setMinimumHeight(dp(36));
		close.setOnClickListener(view -> setOpen(false));
		header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(36)));
		panel.addView(header, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		View divider = new View(activity);
		divider.setBackgroundColor(COLOR_DARK);
		panel.addView(divider, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));

		ScrollView scroll = new ScrollView(activity);
		scroll.setFillViewport(true);
		LinearLayout content = new LinearLayout(activity);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(dp(12), 0, dp(12), dp(16));
		buildContent(content);
		scroll.addView(content, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		panel.addView(scroll, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

		// Right-edge rail, always visible in game: its icon minimizes or reopens the panel.
		LinearLayout rail = new LinearLayout(activity);
		rail.setOrientation(LinearLayout.VERTICAL);
		rail.setBackgroundColor(COLOR_DARK);
		toggleButton = new Button(activity);
		toggleButton.setAllCaps(false);
		toggleButton.setText("\u2699");
		toggleButton.setTextSize(18);
		toggleButton.setPadding(0, 0, 0, 0);
		toggleButton.setMinWidth(0);
		toggleButton.setMinimumWidth(0);
		toggleButton.setMinHeight(0);
		toggleButton.setMinimumHeight(0);
		toggleButton.setOnClickListener(view -> toggle());
		rail.addView(toggleButton, new LinearLayout.LayoutParams(railWidth, dp(44)));

		dock = new LinearLayout(activity);
		dock.setOrientation(LinearLayout.HORIZONTAL);
		dock.setClickable(true);
		dock.addView(panel, new LinearLayout.LayoutParams(panelWidth, LinearLayout.LayoutParams.MATCH_PARENT));
		View edge = new View(activity);
		edge.setBackgroundColor(COLOR_DARK);
		dock.addView(edge, new LinearLayout.LayoutParams(Math.max(1, dp(1)), LinearLayout.LayoutParams.MATCH_PARENT));
		dock.addView(rail, new LinearLayout.LayoutParams(railWidth, LinearLayout.LayoutParams.MATCH_PARENT));
		dock.setVisibility(View.GONE);
		FrameLayout.LayoutParams dockLp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT);
		dockLp.gravity = Gravity.END;
		root.addView(dock, dockLp);
		panel.setVisibility(open ? View.VISIBLE : View.GONE);
		dockUiReady = true;
		updateToggleButton();
		mainHandler.postDelayed(poll, 250L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(poll);
	}

	/** Width taken on the right by the dock, so HUD overlays can sit beside it. */
	int gameRightMargin() {
		return dockVisible ? railWidth + (open ? panelWidth : 0) : 0;
	}

	void toggle() {
		if (!host.canShow() || client.gameState != 30) {
			return;
		}
		setOpen(!open);
	}

	/** Re-reads the shared config fields into the sidebar controls (main thread). */
	void refresh() {
		if (attached && dockVisible) {
			refreshFromConfig();
		}
	}

	private void syncVisibility() {
		boolean show = host.canShow() && client.gameState == 30;
		if (show == dockVisible) {
			return;
		}
		dockVisible = show;
		dock.setVisibility(show ? View.VISIBLE : View.GONE);
		if (show) {
			refreshFromConfig();
		}
		applyGameMargin();
	}

	/** The controls are built before the client loads config.json; sync them once it is loaded. */
	private void refreshFromConfig() {
		refreshing = true;
		try {
			for (Runnable ref : refreshers) {
				ref.run();
			}
		} finally {
			refreshing = false;
		}
	}

	private void setOpen(boolean value) {
		if (open == value) {
			return;
		}
		open = value;
		panel.setVisibility(open ? View.VISIBLE : View.GONE);
		updateToggleButton();
		applyGameMargin();
		if (dockUiReady) {
			AppConfig.putBoolean("sidebarMinimized", !value);
		}
	}

	private void applyGameMargin() {
		int margin = 0;
		if (dockVisible) {
			margin = railWidth + (open ? panelWidth : 0);
		}
		ViewGroup.LayoutParams lp = gameView.getLayoutParams();
		if (lp instanceof FrameLayout.LayoutParams && ((FrameLayout.LayoutParams) lp).rightMargin != margin) {
			((FrameLayout.LayoutParams) lp).rightMargin = margin;
			gameView.setLayoutParams(lp);
		}
	}

	private void updateToggleButton() {
		toggleButton.setTextColor(open ? COLOR_ORANGE : COLOR_TEXT);
		toggleButton.setBackground(roundRect(open ? 0x33DC8A00 : 0x00000000, dp(6)));
	}

	private void buildContent(LinearLayout content) {
		addSection(content, "DISPLAY");
		addSwitch(content, "Resizable SD (full screen)", () -> GlobalConfig.RESIZABLE_SD, value -> {
			GlobalConfig.RESIZABLE_SD = value;
			AppConfig.putBoolean("resizableSd", value);
		});
		addFpsRow(content);
		addSwitch(content, "Show FPS", () -> StatusHud.showFps, value -> {
			StatusHud.showFps = value;
			AppConfig.putBoolean("showFps", value);
		});
		addSwitch(content, "Keep screen on", () -> AppConfig.getBoolean("keepScreenOn", true), value -> {
			AppConfig.putBoolean("keepScreenOn", value);
			if (activity instanceof MainActivity) {
				((MainActivity) activity).setKeepScreenOn(value);
			}
		});
		addRenderScaleRow(content);
		addSlider(content, "Minimap zoom", -20, 10, 2, FORMAT_MINIMAP_ZOOM,
				GameActions::getMinimapZoom, value -> {
					GameActions.setMinimapZoom(value);
					AppConfig.putInt("minimapZoom", value);
				});

		addSection(content, "CAMERA");
		addSlider(content, "Camera sensitivity", 25, 300, 5, FORMAT_DECIMAL,
				() -> (int) Math.round(GlobalConfig.CAMERA_SPEED * 100.0d), value -> {
					double speed = value / 100.0d;
					GlobalConfig.CAMERA_SPEED = speed;
					AppConfig.putDouble("cameraSpeed", speed);
				});
		final int zoomMin = Math.max(10, (int) Math.round(GlobalConfig.CAMERA_ZOOM_MIN * 100.0d));
		final int zoomMax = Math.max(zoomMin + 5, (int) Math.round(GlobalConfig.CAMERA_ZOOM_MAX * 100.0d));
		addSlider(content, "Camera zoom", zoomMin, zoomMax, 5, FORMAT_DECIMAL,
				() -> (int) Math.round(Camera.zoomTarget * 100.0d), value -> {
					double zoom = value / 100.0d;
					GlobalConfig.CAMERA_ZOOM = zoom;
					Camera.setZoomDistance(zoom);
					AppConfig.putDouble("cameraZoom", zoom);
				});
		addSwitch(content, "Invert yaw", () -> GlobalConfig.CAMERA_INVERT_YAW, value -> {
			GlobalConfig.CAMERA_INVERT_YAW = value;
			AppConfig.putBoolean("invertYaw", value);
		});
		addSwitch(content, "Invert pitch", () -> GlobalConfig.CAMERA_INVERT_PITCH, value -> {
			GlobalConfig.CAMERA_INVERT_PITCH = value;
			AppConfig.putBoolean("invertPitch", value);
		});
		addSwitch(content, "Pinch to zoom", () -> GlobalConfig.TOUCH_PINCH_ZOOM, value -> {
			GlobalConfig.TOUCH_PINCH_ZOOM = value;
			AppConfig.putBoolean("touchPinchZoom", value);
		});
		addSwitch(content, "Drag to turn camera", () -> GlobalConfig.TOUCH_CAMERA_DRAG, value -> {
			GlobalConfig.TOUCH_CAMERA_DRAG = value;
			AppConfig.putBoolean("touchCameraDrag", value);
		});

		addSection(content, "MOBILE CONTROLS");
		addSwitch(content, "Tap to drop", () -> GlobalConfig.TOUCH_TAP_TO_DROP, value -> {
			GlobalConfig.TOUCH_TAP_TO_DROP = value;
			AppConfig.putBoolean("touchTapToDrop", value);
		});
		addSwitch(content, "Single-tap mode", () -> GlobalConfig.TOUCH_SINGLE_TAP, value -> {
			GlobalConfig.TOUCH_SINGLE_TAP = value;
			AppConfig.putBoolean("touchSingleTap", value);
		});
		addSwitch(content, "Tap minimap opens map", () -> GlobalConfig.TOUCH_MINIMAP_MAP, value -> {
			GlobalConfig.TOUCH_MINIMAP_MAP = value;
			AppConfig.putBoolean("touchMinimapMap", value);
		});
		addSwitch(content, "Tap through chat", () -> GlobalConfig.TOUCH_CHAT_THROUGH, value -> {
			GlobalConfig.TOUCH_CHAT_THROUGH = value;
			AppConfig.putBoolean("touchChatThrough", value);
		});
		addSwitch(content, "Chat alerts", () -> ChatAlerts.enabled, value -> {
			ChatAlerts.enabled = value;
			AppConfig.putBoolean("chatAlerts", value);
			if (!value) {
				ChatAlerts.clear();
			}
		});
		addSwitch(content, "Idle alert", IdleAlerts::isEnabled, value -> {
			IdleAlerts.setEnabled(value);
			AppConfig.putBoolean("idleAlert", value);
		});
		addSlider(content, "Idle alert delay", 5, 60, 5, FORMAT_SECONDS,
				IdleAlerts::getDelaySeconds, value -> {
					IdleAlerts.setDelaySeconds(value);
					AppConfig.putInt("idleAlertSeconds", value);
				});
		addSwitch(content, "Idle movement alert", IdleAlerts::isMovementEnabled, value -> {
			IdleAlerts.setMovementEnabled(value);
			AppConfig.putBoolean("idleAlertMovement", value);
		});
		addSwitch(content, "Low hitpoints alert", IdleAlerts::isHitpointsEnabled, value -> {
			IdleAlerts.setHitpointsEnabled(value);
			AppConfig.putBoolean("idleAlertHitpoints", value);
		});
		addSlider(content, "Hitpoints threshold", 1, 99, 1, FORMAT_PLAIN,
				IdleAlerts::getHitpointsThreshold, value -> {
					IdleAlerts.setHitpointsThreshold(value);
					AppConfig.putInt("idleAlertHitpointsThreshold", value);
				});
		addSwitch(content, "Low prayer alert", IdleAlerts::isPrayerEnabled, value -> {
			IdleAlerts.setPrayerEnabled(value);
			AppConfig.putBoolean("idleAlertPrayer", value);
		});
		addSlider(content, "Prayer threshold", 1, 99, 1, FORMAT_PLAIN,
				IdleAlerts::getPrayerThreshold, value -> {
					IdleAlerts.setPrayerThreshold(value);
					AppConfig.putInt("idleAlertPrayerThreshold", value);
				});
		addSwitch(content, "Low energy alert", IdleAlerts::isLowEnergyEnabled, value -> {
			IdleAlerts.setLowEnergyEnabled(value);
			AppConfig.putBoolean("idleAlertLowEnergy", value);
		});
		addSlider(content, "Low energy threshold", 0, 99, 1, FORMAT_PERCENT,
				IdleAlerts::getLowEnergyThreshold, value -> {
					IdleAlerts.setLowEnergyThreshold(value);
					AppConfig.putInt("idleAlertLowEnergyThreshold", value);
				});
		addSwitch(content, "High energy alert", IdleAlerts::isHighEnergyEnabled, value -> {
			IdleAlerts.setHighEnergyEnabled(value);
			AppConfig.putBoolean("idleAlertHighEnergy", value);
		});
		addSlider(content, "High energy threshold", 1, 100, 1, FORMAT_PERCENT,
				IdleAlerts::getHighEnergyThreshold, value -> {
					IdleAlerts.setHighEnergyThreshold(value);
					AppConfig.putInt("idleAlertHighEnergyThreshold", value);
				});
		addSwitch(content, "Logout timer", LogoutTimer::isEnabled, value -> {
			LogoutTimer.setEnabled(value);
			AppConfig.putBoolean("logoutTimer", value);
		});
		addSlider(content, "Idle timeout", 1, 30, 1, FORMAT_MINUTES,
				LogoutTimer::getTimeoutMinutes, value -> {
					LogoutTimer.setTimeoutMinutes(value);
					AppConfig.putInt("logoutTimerMinutes", value);
				});
		addSwitch(content, "Always show logout timer", LogoutTimer::isAlwaysShow, value -> {
			LogoutTimer.setAlwaysShow(value);
			AppConfig.putBoolean("logoutTimerAlwaysShow", value);
		});
		addSwitch(content, "Chat timestamps", GameActions::isChatTimestamps, value -> {
			GameActions.setChatTimestamps(value);
			AppConfig.putBoolean("chatTimestamps", value);
		});
		addSwitch(content, "Retain chat history", ChatHistory::isEnabled, value -> {
			ChatHistory.setEnabled(value);
			AppConfig.putBoolean("retainChatHistory", value);
		});
		addSwitch(content, "Collapse game chat", GameActions::isCollapseGameChat, value -> {
			GameActions.setCollapseGameChat(value);
			AppConfig.putBoolean("collapseGameChat", value);
		});
		addSwitch(content, "Collapse player chat", GameActions::isCollapsePlayerChat, value -> {
			GameActions.setCollapsePlayerChat(value);
			AppConfig.putBoolean("collapsePlayerChat", value);
		});
		addSlider(content, "Long tap delay", 150, 1500, 50, FORMAT_MS,
				() -> GlobalConfig.TOUCH_LONG_PRESS_MS, value -> {
					GlobalConfig.TOUCH_LONG_PRESS_MS = value;
					AppConfig.putInt("touchLongPressMs", value);
				});
		addSlider(content, "Drag deadzone", 0, 60, 2, FORMAT_DP,
				() -> GlobalConfig.TOUCH_DRAG_DEADZONE_DP, value -> {
					GlobalConfig.TOUCH_DRAG_DEADZONE_DP = value;
					AppConfig.putInt("touchDragDeadzone", value);
				});

		addSection(content, "ACCOUNT");
		addSwitch(content, "Remember account", Account::isRemember, value -> {
			Account.setRemember(value);
			AppConfig.putBoolean("rememberAccount", value);
		});
		addAccountRow(content);

		addSection(content, "STATS");
		addSwitch(content, "Virtual levels", GameActions::isVirtualLevels, value -> {
			GameActions.setVirtualLevels(value);
			AppConfig.putBoolean("virtualLevels", value);
		});
		addSwitch(content, "Virtual total level", GameActions::isVirtualTotalLevel, value -> {
			GameActions.setVirtualTotalLevel(value);
			AppConfig.putBoolean("virtualTotalLevel", value);
		});
		addSwitch(content, "Show boosts", Boosts::isEnabled, value -> {
			Boosts.setEnabled(value);
			AppConfig.putBoolean("showBoosts", value);
		});
		addSwitch(content, "Show relative boosts", Boosts::isRelative, value -> {
			Boosts.setRelative(value);
			AppConfig.putBoolean("boostRelative", value);
		});
		addSlider(content, "Boost threshold", 0, 99, 1, FORMAT_PLAIN,
				Boosts::getThreshold, value -> {
					Boosts.setThreshold(value);
					AppConfig.putInt("boostThreshold", value);
				});

		addSection(content, "AMMO");
		addSwitch(content, "Show ammo", Ammo::isEnabled, value -> {
			Ammo.setEnabled(value);
			AppConfig.putBoolean("showAmmo", value);
		});

		addSection(content, "HOTKEYS");
		for (int slot = 1; slot <= Hotkeys.SLOTS; slot++) {
			addHotkeyRow(content, slot);
		}

		addSection(content, "AUDIO");
		addSwitch(content, "Mute sound", AudioChannel::isMuted, value -> {
			AudioChannel.setMuted(value);
			AppConfig.putBoolean("audioMuted", value);
		});
		addSwitch(content, "Metronome", Metronome::isEnabled, value -> {
			Metronome.setEnabled(value);
			AppConfig.putBoolean("metronome", value);
		});
		addSlider(content, "Metronome tick count", 1, 10, 1, FORMAT_COUNT,
				Metronome::getTickCount, value -> {
					Metronome.setTickCount(value);
					AppConfig.putInt("metronomeTickCount", value);
				});

		addSection(content, "ABOUT");
		addAbout(content);
	}

	private void addAbout(LinearLayout parent) {
		String version = "1.2.0";
		try {
			version = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
		} catch (Exception ignored) {
		}
		final String versionText = version;
		TextView label = new TextView(activity);
		label.setText("9Lite " + versionText + " (Android)");
		label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		label.setTextColor(COLOR_TEXT);
		label.setPadding(0, dp(4), 0, dp(4));
		parent.addView(label, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		Button licences = new Button(activity);
		licences.setAllCaps(false);
		licences.setText("Licences and credits");
		licences.setTextSize(13);
		licences.setTextColor(COLOR_TEXT);
		licences.setBackground(roundRect(COLOR_DARK, dp(4)));
		licences.setPadding(dp(10), dp(2), dp(10), dp(2));
		licences.setMinHeight(dp(32));
		licences.setMinimumHeight(dp(32));
		licences.setOnClickListener(view -> {
			TextView message = new TextView(activity);
			message.setText("9Lite " + versionText + " for Android\n\n"
					+ "Based on the 9Lite RT4 client for 2009scape. The source code is free software under the GNU Affero General Public License v3; see the LICENSE file in the source tree.\n\n"
					+ "This app ships no game cache or Jagex artwork. It downloads game data from the server address you entered. RuneScape and Jagex are trademarks of Jagex Ltd.\n\n"
					+ "Third-party code notices (including the RuneLite BSD 2-Clause licence where used) are in docs/THIRD_PARTY.md in the source tree.");
			message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
			message.setTextColor(COLOR_TEXT);
			message.setPadding(dp(20), dp(8), dp(20), dp(8));
			ScrollView body = new ScrollView(activity);
			body.addView(message, new ViewGroup.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			new AlertDialog.Builder(activity)
					.setTitle("About 9Lite")
					.setView(body)
					.setPositiveButton("Close", null)
					.show();
		});
		parent.addView(licences, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private void addFpsRow(LinearLayout parent) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, dp(4), 0, dp(4));
		TextView label = new TextView(activity);
		label.setText("FPS limit");
		label.setTextColor(COLOR_TEXT);
		label.setTextSize(13);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final Button value = new Button(activity);
		value.setAllCaps(false);
		value.setTextSize(12);
		value.setTextColor(COLOR_TEXT);
		value.setBackground(roundRect(COLOR_DARK, dp(4)));
		value.setPadding(dp(6), dp(2), dp(6), dp(2));
		value.setMinWidth(dp(64));
		value.setMinimumWidth(dp(64));
		value.setMinHeight(dp(32));
		value.setMinimumHeight(dp(32));
		value.setText(fpsLabel(GlobalConfig.FPS_LIMIT));
		refreshers.add(() -> value.setText(fpsLabel(GlobalConfig.FPS_LIMIT)));
		value.setOnClickListener(view -> {
			int next = FPS_VALUES[0];
			for (int i = 0; i < FPS_VALUES.length; i++) {
				if (FPS_VALUES[i] == GlobalConfig.FPS_LIMIT) {
					next = FPS_VALUES[(i + 1) % FPS_VALUES.length];
					break;
				}
			}
			GlobalConfig.FPS_LIMIT = next;
			AppConfig.putInt("fpsLimit", next);
			GameShell.applyFpsConfig();
			value.setText(fpsLabel(next));
		});
		row.addView(value, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private void addAccountRow(LinearLayout parent) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, dp(4), 0, dp(4));
		TextView label = new TextView(activity);
		label.setText("Saved account");
		label.setTextColor(COLOR_TEXT);
		label.setTextSize(13);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final Button value = new Button(activity);
		value.setAllCaps(false);
		value.setTextSize(12);
		value.setTextColor(COLOR_TEXT);
		value.setBackground(roundRect(COLOR_DARK, dp(4)));
		value.setPadding(dp(6), dp(2), dp(6), dp(2));
		value.setMinWidth(dp(64));
		value.setMinimumWidth(dp(64));
		value.setMinHeight(dp(32));
		value.setMinimumHeight(dp(32));
		value.setText(accountLabel());
		refreshers.add(() -> value.setText(accountLabel()));
		value.setOnClickListener(view -> showAccountDialog(value));
		row.addView(value, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private static String accountLabel() {
		final String user = Account.savedUsername();
		return user.isEmpty() ? "None" : user;
	}

	/** Edits or clears the saved login pair (desktop Account plugin Username/Password settings). */
	private void showAccountDialog(final Button value) {
		int pad = dp(12);
		LinearLayout layout = new LinearLayout(activity);
		layout.setOrientation(LinearLayout.VERTICAL);
		layout.setPadding(pad, pad, pad, pad);
		TextView hint = new TextView(activity);
		hint.setText("Kept as plain text in files/config.json.");
		hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		hint.setTextColor(COLOR_TEXT);
		layout.addView(hint, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		final EditText userField = new EditText(activity);
		userField.setSingleLine(true);
		userField.setHint("Username");
		userField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		userField.setText(Account.savedUsername());
		userField.setInputType(android.text.InputType.TYPE_CLASS_TEXT
				| android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
				| android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
		layout.addView(userField, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));
		final EditText passField = new EditText(activity);
		passField.setSingleLine(true);
		passField.setHint("Password");
		passField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		passField.setText(AppConfig.getString("accountPassword", ""));
		passField.setInputType(android.text.InputType.TYPE_CLASS_TEXT
				| android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
				| android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
		layout.addView(passField, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));
		new AlertDialog.Builder(activity)
				.setTitle("Saved account")
				.setView(layout)
				.setPositiveButton("Save", (dialog, which) -> {
					Account.save(userField.getText().toString(), passField.getText().toString());
					value.setText(accountLabel());
				})
				.setNeutralButton("Forget", (dialog, which) -> {
					Account.forget();
					value.setText(accountLabel());
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void addHotkeyRow(LinearLayout parent, final int slot) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, dp(4), 0, dp(4));
		TextView label = new TextView(activity);
		label.setText("Hotkey " + slot);
		label.setTextColor(COLOR_TEXT);
		label.setTextSize(13);
		label.setPadding(0, dp(6), 0, dp(6));
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final Button value = new Button(activity);
		value.setAllCaps(false);
		value.setTextSize(12);
		value.setTextColor(COLOR_TEXT);
		value.setBackground(roundRect(COLOR_DARK, dp(4)));
		value.setPadding(dp(6), dp(2), dp(6), dp(2));
		value.setMinWidth(dp(64));
		value.setMinimumWidth(dp(64));
		value.setMinHeight(dp(32));
		value.setMinimumHeight(dp(32));
		value.setText(Hotkeys.label(Hotkeys.action(slot)));
		refreshers.add(() -> value.setText(Hotkeys.label(Hotkeys.action(slot))));
		value.setOnClickListener(view -> Hotkeys.run(activity, keyboardInput, gameView, Hotkeys.action(slot), this::refresh));
		// Long-press the button to run its long-press action; tap the label to set
		// the tap and long-press actions.
		value.setOnLongClickListener(view -> {
			view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
			Hotkeys.run(activity, keyboardInput, gameView, Hotkeys.longAction(slot), this::refresh);
			return true;
		});
		label.setOnClickListener(view -> showHotkeyPicker(slot, value));
		row.addView(value, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	/** Chooses the tap or long-press action for a hotkey slot and saves it to files/config.json. */
	private void showHotkeyPicker(final int slot, final Button value) {
		final String[] options = {
			"Tap action: " + Hotkeys.label(Hotkeys.action(slot)),
			"Long-press action: " + Hotkeys.label(Hotkeys.longAction(slot))
		};
		new AlertDialog.Builder(activity)
				.setTitle("Hotkey " + slot + " actions")
				.setItems(options, (dialog, which) -> pickHotkeyAction(slot, which == 1, value))
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void pickHotkeyAction(final int slot, final boolean longPress, final Button value) {
		final String[] labels = new String[Hotkeys.ACTIONS.length];
		for (int i = 0; i < labels.length; i++) {
			labels[i] = Hotkeys.label(Hotkeys.ACTIONS[i]);
		}
		final int checked = Hotkeys.indexOf(longPress ? Hotkeys.longAction(slot) : Hotkeys.action(slot));
		new AlertDialog.Builder(activity)
				.setTitle("Hotkey " + slot + (longPress ? " long-press action" : " tap action"))
				.setSingleChoiceItems(labels, checked, (dialog, which) -> {
					final String action = Hotkeys.ACTIONS[which];
					if (longPress) {
						Hotkeys.setLongAction(slot, action);
					} else {
						Hotkeys.setAction(slot, action);
						value.setText(Hotkeys.label(action));
					}
					dialog.dismiss();
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void addRenderScaleRow(LinearLayout parent) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, dp(4), 0, dp(4));
		TextView label = new TextView(activity);
		label.setText("Render scale");
		label.setTextColor(COLOR_TEXT);
		label.setTextSize(13);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final Button value = new Button(activity);
		value.setAllCaps(false);
		value.setTextSize(12);
		value.setTextColor(COLOR_TEXT);
		value.setBackground(roundRect(COLOR_DARK, dp(4)));
		value.setPadding(dp(6), dp(2), dp(6), dp(2));
		value.setMinWidth(dp(64));
		value.setMinimumWidth(dp(64));
		value.setMinHeight(dp(32));
		value.setMinimumHeight(dp(32));
		value.setText(renderScaleLabel(GlobalConfig.RENDER_SCALE));
		refreshers.add(() -> value.setText(renderScaleLabel(GlobalConfig.RENDER_SCALE)));
		value.setOnClickListener(view -> {
			int next = RENDER_SCALE_VALUES[0];
			for (int i = 0; i < RENDER_SCALE_VALUES.length; i++) {
				if (RENDER_SCALE_VALUES[i] == GlobalConfig.RENDER_SCALE) {
					next = RENDER_SCALE_VALUES[(i + 1) % RENDER_SCALE_VALUES.length];
					break;
				}
			}
			GlobalConfig.RENDER_SCALE = next;
			AppConfig.putInt("renderScale", next);
			value.setText(renderScaleLabel(next));
		});
		row.addView(value, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private static String renderScaleLabel(int value) {
		for (int i = 0; i < RENDER_SCALE_VALUES.length; i++) {
			if (RENDER_SCALE_VALUES[i] == value) {
				return RENDER_SCALE_LABELS[i];
			}
		}
		return value + "%";
	}

	private static String fpsLabel(int value) {
		for (int i = 0; i < FPS_VALUES.length; i++) {
			if (FPS_VALUES[i] == value) {
				return FPS_LABELS[i];
			}
		}
		return String.valueOf(value);
	}

	private void addSection(LinearLayout parent, String text) {
		TextView heading = new TextView(activity);
		heading.setText(text);
		heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		heading.setTextColor(COLOR_MUTED);
		heading.setLetterSpacing(0.08f);
		heading.setPadding(0, dp(14), 0, dp(2));
		parent.addView(heading, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private void addSwitch(LinearLayout parent, String label, final BooleanSupplier getter, final BoolCallback callback) {
		Switch row = new Switch(activity);
		row.setText(label);
		row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		row.setTextColor(COLOR_TEXT);
		row.setChecked(getter.getAsBoolean());
		int[][] states = {{android.R.attr.state_checked}, {}};
		row.setThumbTintList(new ColorStateList(states, new int[]{COLOR_ORANGE, COLOR_MEDIUM}));
		row.setTrackTintList(new ColorStateList(states, new int[]{0x66DC8A00, COLOR_DARK}));
		row.setPadding(0, dp(2), 0, dp(2));
		row.setOnCheckedChangeListener((button, value) -> {
			if (!refreshing) {
				callback.onValue(value);
			}
		});
		refreshers.add(() -> {
			boolean value = getter.getAsBoolean();
			if (row.isChecked() != value) {
				row.setChecked(value);
			}
		});
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private void addSlider(LinearLayout parent, String label, final int min, final int max, final int step,
			final int format, final IntSupplier getter, final IntCallback callback) {
		final TextView heading = new TextView(activity);
		heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		heading.setTextColor(COLOR_TEXT);
		heading.setPadding(0, dp(8), 0, 0);
		parent.addView(heading, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		final SeekBar bar = new SeekBar(activity);
		final int steps = (max - min) / step;
		bar.setMax(steps);
		bar.setProgressTintList(ColorStateList.valueOf(COLOR_ORANGE));
		bar.setThumbTintList(ColorStateList.valueOf(COLOR_ORANGE));
		bar.setProgressBackgroundTintList(ColorStateList.valueOf(COLOR_MEDIUM));
		bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				int value = min + progress * step;
				heading.setText(sliderLabel(label, value, format));
				if (fromUser) {
					callback.onValue(value);
				}
			}

			@Override
			public void onStartTrackingTouch(SeekBar seekBar) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar seekBar) {
			}
		});
		refreshers.add(() -> {
			int current = getter.getAsInt();
			int progress = Math.max(0, Math.min(steps, Math.round((float) (current - min) / step)));
			if (bar.getProgress() != progress) {
				bar.setProgress(progress);
			}
			heading.setText(sliderLabel(label, current, format));
		});
		refreshers.get(refreshers.size() - 1).run();
		parent.addView(bar, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private static String sliderLabel(String label, int value, int format) {
		if (format == FORMAT_DECIMAL) {
			return label + ": " + String.format(Locale.US, "%.2f", value / 100.0d);
		}
		if (format == FORMAT_DP) {
			return label + ": " + value + " dp";
		}
		if (format == FORMAT_SECONDS) {
			return label + ": " + value + " s";
		}
		if (format == FORMAT_COUNT) {
			return label + ": " + value + " tick" + (value == 1 ? "" : "s");
		}
		if (format == FORMAT_MINUTES) {
			return label + ": " + value + " min";
		}
		if (format == FORMAT_PLAIN) {
			return label + ": " + value;
		}
		if (format == FORMAT_PERCENT) {
			return label + ": " + value + "%";
		}
		if (format == FORMAT_MINIMAP_ZOOM) {
			if (value == 0) {
				return label + ": default";
			}
			return value < 0 ? label + ": in " + (-value) : label + ": out " + value;
		}
		return label + ": " + value + " ms";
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
