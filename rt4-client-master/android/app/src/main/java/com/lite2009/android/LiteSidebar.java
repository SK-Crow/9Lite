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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

import rt4.GameShell;
import rt4.GlobalConfig;
import rt4.client;

/**
 * 2009Lite Android sidebar, on the right like the desktop 9Lite window.
 *
 * <p>It opens from the settings button on the left edge and sits beside the
 * game view (the game view shrinks to keep the whole canvas visible). The
 * colours follow the desktop ColorScheme: dark gray panel, light gray text and
 * the orange 9Lite accent. Every setting applies at once and is saved to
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
	private static final int[] FPS_VALUES = {0, 30, 60, -1};
	private static final String[] FPS_LABELS = {"Monitor", "30", "60", "Uncapped"};

	private final Activity activity;
	private final Host host;
	private final GameView gameView;
	private final FrameLayout overlay;
	private final int panelWidth;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean open;
	private boolean attached = true;

	private final Runnable poll = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			if (open && !host.canShow()) {
				setOpen(false);
			}
			mainHandler.postDelayed(this, 400L);
		}
	};

	LiteSidebar(Activity activity, FrameLayout root, GameView gameView, Host host) {
		this.activity = activity;
		this.gameView = gameView;
		this.host = host;
		int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
		this.panelWidth = Math.max(dp(150), Math.min(dp(230), screenWidth * 30 / 100));

		LinearLayout panel = new LinearLayout(activity);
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

		overlay = new FrameLayout(activity);
		overlay.setClickable(false);
		FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
				panelWidth, FrameLayout.LayoutParams.MATCH_PARENT);
		panelLp.gravity = Gravity.END;
		overlay.addView(panel, panelLp);
		overlay.setVisibility(View.GONE);
		root.addView(overlay, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
		mainHandler.postDelayed(poll, 400L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(poll);
	}

	void toggle() {
		if (!open && !host.canShow()) {
			return;
		}
		setOpen(!open);
	}

	private void setOpen(boolean value) {
		if (open == value) {
			return;
		}
		open = value;
		overlay.setVisibility(open ? View.VISIBLE : View.GONE);
		ViewGroup.LayoutParams lp = gameView.getLayoutParams();
		if (lp instanceof FrameLayout.LayoutParams) {
			((FrameLayout.LayoutParams) lp).rightMargin = open ? panelWidth : 0;
			gameView.setLayoutParams(lp);
		}
	}

	private void buildContent(LinearLayout content) {
		addSection(content, "DISPLAY");
		addSwitch(content, "Resizable SD (full screen)", GlobalConfig.RESIZABLE_SD, value -> {
			GlobalConfig.RESIZABLE_SD = value;
			AppConfig.putBoolean("resizableSd", value);
		});
		addFpsRow(content);

		addSection(content, "CAMERA");
		addSlider(content, "Camera sensitivity", 25, 300, 5,
				(int) Math.round(GlobalConfig.CAMERA_SPEED * 100.0d), true, value -> {
					double speed = value / 100.0d;
					GlobalConfig.CAMERA_SPEED = speed;
					AppConfig.putDouble("cameraSpeed", speed);
				});
		addSwitch(content, "Invert yaw", GlobalConfig.CAMERA_INVERT_YAW, value -> {
			GlobalConfig.CAMERA_INVERT_YAW = value;
			AppConfig.putBoolean("invertYaw", value);
		});
		addSwitch(content, "Invert pitch", GlobalConfig.CAMERA_INVERT_PITCH, value -> {
			GlobalConfig.CAMERA_INVERT_PITCH = value;
			AppConfig.putBoolean("invertPitch", value);
		});
		addSwitch(content, "Pinch to zoom", GlobalConfig.TOUCH_PINCH_ZOOM, value -> {
			GlobalConfig.TOUCH_PINCH_ZOOM = value;
			AppConfig.putBoolean("touchPinchZoom", value);
		});
		addSwitch(content, "Drag to turn camera", GlobalConfig.TOUCH_CAMERA_DRAG, value -> {
			GlobalConfig.TOUCH_CAMERA_DRAG = value;
			AppConfig.putBoolean("touchCameraDrag", value);
		});

		addSection(content, "MOBILE CONTROLS");
		addSwitch(content, "Tap to drop", GlobalConfig.TOUCH_TAP_TO_DROP, value -> {
			GlobalConfig.TOUCH_TAP_TO_DROP = value;
			AppConfig.putBoolean("touchTapToDrop", value);
		});
		addSwitch(content, "Single-tap mode", GlobalConfig.TOUCH_SINGLE_TAP, value -> {
			GlobalConfig.TOUCH_SINGLE_TAP = value;
			AppConfig.putBoolean("touchSingleTap", value);
		});
		addSlider(content, "Long tap delay", 150, 1500, 50,
				GlobalConfig.TOUCH_LONG_PRESS_MS, false, value -> {
					GlobalConfig.TOUCH_LONG_PRESS_MS = value;
					AppConfig.putInt("touchLongPressMs", value);
				});
	}

	private void addFpsRow(LinearLayout parent) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, dp(4), 0, dp(4));
		TextView label = new TextView(activity);
		label.setText("FPS limit");
		label.setTextColor(COLOR_TEXT);
		label.setTextSize(14);
		row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final Button value = new Button(activity);
		value.setAllCaps(false);
		value.setTextSize(13);
		value.setTextColor(COLOR_TEXT);
		value.setBackground(roundRect(COLOR_DARK, dp(4)));
		value.setPadding(dp(10), dp(2), dp(10), dp(2));
		value.setMinWidth(dp(84));
		value.setMinimumWidth(dp(84));
		value.setMinHeight(dp(32));
		value.setMinimumHeight(dp(32));
		value.setText(fpsLabel(GlobalConfig.FPS_LIMIT));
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

	private void addSwitch(LinearLayout parent, String label, boolean checked, final BoolCallback callback) {
		Switch row = new Switch(activity);
		row.setText(label);
		row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		row.setTextColor(COLOR_TEXT);
		row.setChecked(checked);
		int[][] states = {{android.R.attr.state_checked}, {}};
		row.setThumbTintList(new ColorStateList(states, new int[]{COLOR_ORANGE, COLOR_MEDIUM}));
		row.setTrackTintList(new ColorStateList(states, new int[]{0x66DC8A00, COLOR_DARK}));
		row.setPadding(0, dp(2), 0, dp(2));
		row.setOnCheckedChangeListener((button, value) -> callback.onValue(value));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private void addSlider(LinearLayout parent, String label, final int min, final int max, final int step,
			int current, final boolean hundredths, final IntCallback callback) {
		final TextView heading = new TextView(activity);
		heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		heading.setTextColor(COLOR_TEXT);
		heading.setText(sliderLabel(label, current, hundredths));
		heading.setPadding(0, dp(8), 0, 0);
		parent.addView(heading, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		final SeekBar bar = new SeekBar(activity);
		int steps = (max - min) / step;
		bar.setMax(steps);
		bar.setProgress(Math.max(0, Math.min(steps, Math.round((float) (current - min) / step))));
		bar.setProgressTintList(ColorStateList.valueOf(COLOR_ORANGE));
		bar.setThumbTintList(ColorStateList.valueOf(COLOR_ORANGE));
		bar.setProgressBackgroundTintList(ColorStateList.valueOf(COLOR_MEDIUM));
		bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				int value = min + progress * step;
				heading.setText(sliderLabel(label, value, hundredths));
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
		parent.addView(bar, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
	}

	private static String sliderLabel(String label, int value, boolean hundredths) {
		if (hundredths) {
			return label + ": " + String.format(Locale.US, "%.2f", value / 100.0d);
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
