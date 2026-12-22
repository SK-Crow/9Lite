package com.lite2009.android;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import rt4.GameShell;
import rt4.client;

/**
 * 2009Lite Android stock-style status icons: a small pill in the top-left of
 * the game view with the time, the network type and the battery level. Tapping
 * the battery shows the exact percentage. Shown only while logged in.
 */
final class StatusHud {
	interface Host {
		boolean canShow();
	}

	/** Sidebar "Show FPS" setting: adds the frame rate to the status pill. */
	static volatile boolean showFps;

	private final Activity activity;
	private final Host host;
	private final LinearLayout bar;
	private final TextView clockView;
	private final TextView networkView;
	private final TextView batteryView;
	private final TextView fpsView;
	private final TextView ammoView;
	private final LinearLayout boostBox;
	private final TextView logoutView;
	private String boostSignature = "";
	private String ammoSignature = "";
	private final ConnectivityManager connectivity;
	private final ConnectivityManager.NetworkCallback networkCallback;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean attached = true;
	private boolean shown;
	private int batteryPercent = -1;
	private boolean charging;

	private final Runnable tick = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			boolean show = host.canShow() && client.gameState == 30;
			if (show != shown) {
				shown = show;
				bar.setVisibility(show ? View.VISIBLE : View.GONE);
			}
			if (show) {
				fpsView.setVisibility(showFps ? View.VISIBLE : View.GONE);
				update();
			} else {
				LogoutTimer.update(false);
				updateBoosts();
			}
			mainHandler.postDelayed(this, 1000L);
		}
	};

	StatusHud(Activity activity, FrameLayout root, Host host) {
		this.activity = activity;
		this.host = host;
		connectivity = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);

		// Vertical: the status row on top, and the optional Logout timer countdown
		// on its own line below, so the countdown is never hidden by the HP orb.
		bar = new LinearLayout(activity);
		bar.setOrientation(LinearLayout.VERTICAL);
		bar.setPadding(dp(8), dp(2), dp(8), dp(2));
		bar.setBackground(roundRect(0x99101010, dp(6)));
		bar.setClickable(false);
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		bar.addView(row, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		clockView = addText(row);
		networkView = addText(row);
		batteryView = addText(row);
		fpsView = addText(row);
		fpsView.setVisibility(View.GONE);
		ammoView = addText(bar);
		ammoView.setVisibility(View.GONE);
		boostBox = new LinearLayout(activity);
		boostBox.setOrientation(LinearLayout.VERTICAL);
		boostBox.setVisibility(View.GONE);
		bar.addView(boostBox, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		logoutView = addText(bar);
		logoutView.setVisibility(View.GONE);
		batteryView.setClickable(true);
		batteryView.setOnClickListener(view -> {
			String text = batteryPercent < 0 ? "Battery level unknown"
					: "Battery: " + batteryPercent + "%" + (charging ? " (charging)" : "");
			Toast.makeText(activity, text, Toast.LENGTH_SHORT).show();
		});
		bar.setVisibility(View.GONE);

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
		lp.gravity = Gravity.START | Gravity.TOP;
		lp.leftMargin = dp(6);
		lp.topMargin = dp(6);
		root.addView(bar, lp);

		networkCallback = new ConnectivityManager.NetworkCallback() {
			@Override
			public void onAvailable(Network network) {
				mainHandler.post(StatusHud.this::updateNetwork);
			}

			@Override
			public void onLost(Network network) {
				mainHandler.post(StatusHud.this::updateNetwork);
			}

			@Override
			public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
				mainHandler.post(StatusHud.this::updateNetwork);
			}
		};
		if (connectivity != null) {
			try {
				connectivity.registerDefaultNetworkCallback(networkCallback);
			} catch (Exception ignored) {
				// Status icons are optional; the game does not depend on them.
			}
		}
		mainHandler.postDelayed(tick, 250L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(tick);
		if (connectivity != null) {
			try {
				connectivity.unregisterNetworkCallback(networkCallback);
			} catch (Exception ignored) {
			}
		}
	}

	private TextView addText(LinearLayout row) {
		TextView view = new TextView(activity);
		view.setTextColor(0xFFC6C6C6);
		view.setTextSize(11);
		view.setPadding(dp(4), 0, dp(4), 0);
		row.addView(view, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		return view;
	}

	private void update() {
		Calendar now = Calendar.getInstance();
		clockView.setText(String.format(Locale.US, "%02d:%02d",
				now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)));

		Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
		if (battery != null) {
			int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
			int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
			if (level >= 0 && scale > 0) {
				batteryPercent = Math.round(level * 100f / scale);
			}
			int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
			charging = status == BatteryManager.BATTERY_STATUS_CHARGING
					|| status == BatteryManager.BATTERY_STATUS_FULL;
		}
		batteryView.setText((charging ? "\u26A1 " : "") + (batteryPercent < 0 ? "--%" : batteryPercent + "%"));
		fpsView.setText(String.format(Locale.US, "%d FPS", (int) Math.round(GameShell.framesPerSecond)));
		int logoutSeconds = LogoutTimer.update(client.gameState == 30);
		logoutView.setVisibility(logoutSeconds >= 0 ? View.VISIBLE : View.GONE);
		if (logoutSeconds >= 0) {
			logoutView.setText(LogoutTimer.label(logoutSeconds));
			logoutView.setTextColor(LogoutTimer.isWarning() ? 0xFFDC3232 : 0xFFC6C6C6);
		}
		updateAmmo();
		updateBoosts();
		updateNetwork();
	}

	/** Ammo plugin: one status-pill line with the equipped stackable weapon or ammo. */
	private void updateAmmo() {
		final String line = Ammo.line();
		final String key = line == null ? "" : line;
		if (key.equals(ammoSignature)) {
			return;
		}
		ammoSignature = key;
		if (line == null) {
			ammoView.setVisibility(View.GONE);
		} else {
			ammoView.setText(line);
			ammoView.setVisibility(View.VISIBLE);
		}
	}

	/** Boosts Information: one coloured line per boosted or drained skill. */
	private void updateBoosts() {
		final List<Boosts.Row> rows = Boosts.rows();
		final StringBuilder signature = new StringBuilder();
		for (int i = 0; i < rows.size(); i++) {
			final Boosts.Row row = rows.get(i);
			signature.append(row.name).append('|').append(row.value).append('|')
					.append(row.color).append('\n');
		}
		final String key = signature.toString();
		if (key.equals(boostSignature)) {
			return;
		}
		boostSignature = key;
		boostBox.removeAllViews();
		if (rows.isEmpty()) {
			boostBox.setVisibility(View.GONE);
			return;
		}
		boostBox.setVisibility(View.VISIBLE);
		for (int i = 0; i < rows.size(); i++) {
			final Boosts.Row row = rows.get(i);
			LinearLayout line = new LinearLayout(activity);
			line.setOrientation(LinearLayout.HORIZONTAL);
			TextView name = new TextView(activity);
			name.setText(row.name);
			name.setTextColor(0xFFC6C6C6);
			name.setTextSize(11);
			name.setPadding(dp(4), 0, 0, 0);
			line.addView(name, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			TextView value = new TextView(activity);
			value.setText(row.value);
			value.setTextColor(row.color);
			value.setTextSize(11);
			value.setPadding(dp(6), 0, dp(4), 0);
			line.addView(value, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			boostBox.addView(line, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		}
	}

	private void updateNetwork() {
		String label = "Offline";
		Network network = connectivity == null ? null : connectivity.getActiveNetwork();
		NetworkCapabilities caps = network == null ? null : connectivity.getNetworkCapabilities(network);
		if (caps != null) {
			if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
				label = "Wi-Fi";
			} else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
				label = "Mobile";
			} else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
				label = "Ethernet";
			} else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
				label = "Online";
			}
			if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
				label = "Offline";
			}
		}
		networkView.setText(label);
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
