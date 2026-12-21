package com.lite2009.android;

import android.app.Activity;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import rt4.GlobalConfig;

/**
 * 2009Lite Android mobile settings panel. It shows the touch and camera
 * options that work in the SD client. Each change applies at once through
 * GlobalConfig and is saved to files/config.json.
 */
final class MobileSettings {

	private MobileSettings() {
	}

	static void show(final Activity activity, final FrameLayout root, final Runnable onChanged) {
		int pad = dp(activity, 16);
		LinearLayout layout = new LinearLayout(activity);
		layout.setOrientation(LinearLayout.VERTICAL);
		layout.setPadding(pad, pad, pad, pad);
		layout.setBackgroundColor(0xF2303030);

		TextView title = new TextView(activity);
		title.setText("Mobile settings");
		title.setTextSize(20);
		title.setTextColor(Color.WHITE);
		layout.addView(title);

		Switch tapToDrop = addSwitch(activity, layout, "Tap to drop",
				"Tap an item in the backpack to drop it. Items turn red.",
				GlobalConfig.TOUCH_TAP_TO_DROP);
		tapToDrop.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.TOUCH_TAP_TO_DROP = checked;
			AppConfig.putBoolean("touchTapToDrop", checked);
			onChanged.run();
		});

		Switch singleTap = addSwitch(activity, layout, "Single-tap mode",
				"Tap the game view to open its right-click menu.",
				GlobalConfig.TOUCH_SINGLE_TAP);
		singleTap.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.TOUCH_SINGLE_TAP = checked;
			AppConfig.putBoolean("touchSingleTap", checked);
			onChanged.run();
		});

		Switch pinch = addSwitch(activity, layout, "Pinch to zoom",
				"Two fingers zoom the camera.",
				GlobalConfig.TOUCH_PINCH_ZOOM);
		pinch.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.TOUCH_PINCH_ZOOM = checked;
			AppConfig.putBoolean("touchPinchZoom", checked);
			onChanged.run();
		});

		Switch drag = addSwitch(activity, layout, "Drag to turn camera",
				"Drag over the game view to turn the camera.",
				GlobalConfig.TOUCH_CAMERA_DRAG);
		drag.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.TOUCH_CAMERA_DRAG = checked;
			AppConfig.putBoolean("touchCameraDrag", checked);
			onChanged.run();
		});

		addSlider(activity, layout, "Long tap delay", 150, 1500, 50,
				GlobalConfig.TOUCH_LONG_PRESS_MS, " ms", value -> {
					GlobalConfig.TOUCH_LONG_PRESS_MS = value;
					AppConfig.putInt("touchLongPressMs", value);
					onChanged.run();
				});
		addSlider(activity, layout, "Camera sensitivity", 25, 300, 5,
				(int) Math.round(GlobalConfig.CAMERA_SPEED * 100.0d), " x 0.01",
				value -> {
					double speed = value / 100.0d;
					GlobalConfig.CAMERA_SPEED = speed;
					AppConfig.putDouble("cameraSpeed", speed);
					onChanged.run();
				});

		Switch invertYaw = addSwitch(activity, layout, "Invert yaw",
				"Drag the other way to turn the camera.",
				GlobalConfig.CAMERA_INVERT_YAW);
		invertYaw.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.CAMERA_INVERT_YAW = checked;
			AppConfig.putBoolean("invertYaw", checked);
			onChanged.run();
		});

		Switch invertPitch = addSwitch(activity, layout, "Invert pitch",
				"Drag the other way to raise or lower the camera.",
				GlobalConfig.CAMERA_INVERT_PITCH);
		invertPitch.setOnCheckedChangeListener((button, checked) -> {
			GlobalConfig.CAMERA_INVERT_PITCH = checked;
			AppConfig.putBoolean("invertPitch", checked);
			onChanged.run();
		});

		Button close = new Button(activity);
		close.setText("Close");
		layout.addView(close, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final ScrollView scroll = new ScrollView(activity);
		scroll.setBackgroundColor(0xCC000000);
		scroll.setFillViewport(true);
		scroll.setClickable(true);
		scroll.addView(layout, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		root.addView(scroll, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
		close.setOnClickListener(view -> root.removeView(scroll));
	}

	private interface IntCallback {
		void onValue(int value);
	}

	private static Switch addSwitch(Activity activity, LinearLayout parent, String label, String hint, boolean checked) {
		Switch row = new Switch(activity);
		row.setText(label);
		row.setTextSize(16);
		row.setTextColor(Color.WHITE);
		row.setChecked(checked);
		row.setPadding(0, dp(activity, 6), 0, 0);
		parent.addView(row, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		TextView note = new TextView(activity);
		note.setText(hint);
		note.setTextSize(12);
		note.setTextColor(0xFFB0B0B0);
		parent.addView(note);
		return row;
	}

	private static void addSlider(Activity activity, LinearLayout parent, final String label,
			final int min, final int max, final int step, int current, final String suffix, final IntCallback callback) {
		final TextView heading = new TextView(activity);
		heading.setTextSize(16);
		heading.setTextColor(Color.WHITE);
		heading.setText(formatLabel(label, current, suffix));
		parent.addView(heading);

		final SeekBar bar = new SeekBar(activity);
		int steps = (max - min) / step;
		bar.setMax(steps);
		bar.setProgress(Math.max(0, Math.min(steps, Math.round((float) (current - min) / step))));
		bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				int value = min + progress * step;
				heading.setText(formatLabel(label, value, suffix));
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
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
	}

	private static String formatLabel(String label, int value, String suffix) {
		if (suffix != null && suffix.startsWith(" x 0.01")) {
			return label + ": " + String.format(java.util.Locale.US, "%.2f", value / 100.0d);
		}
		return label + ": " + value + suffix;
	}

	private static int dp(Activity activity, int value) {
		return Math.round(value * activity.getResources().getDisplayMetrics().density);
	}
}
