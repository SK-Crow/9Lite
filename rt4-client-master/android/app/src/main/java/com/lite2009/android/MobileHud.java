package com.lite2009.android;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;

import rt4.client;

/**
 * 2009Lite Android HUD: one settings button on the left edge, shown only while
 * logged in. It opens the 9Lite sidebar on the right.
 */
final class MobileHud {
	interface Host {
		boolean canShowHud();

		void toggleSidebar();
	}

	private final Activity activity;
	private final Host host;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private final Button settingsButton;
	private boolean attached;

	private final Runnable poll = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			boolean show = host.canShowHud() && client.gameState == 30;
			settingsButton.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
			mainHandler.postDelayed(this, 400L);
		}
	};

	MobileHud(Activity activity, FrameLayout root, Host host) {
		this.activity = activity;
		this.host = host;
		int size = dp(38);
		settingsButton = new Button(activity);
		settingsButton.setAllCaps(false);
		settingsButton.setTextSize(10);
		settingsButton.setText("\u2699");
		settingsButton.setTextColor(Color.WHITE);
		settingsButton.setMinWidth(dp(48));
		settingsButton.setMinimumWidth(dp(48));
		settingsButton.setMinHeight(size);
		settingsButton.setMinimumHeight(size);
		settingsButton.setPadding(dp(6), 0, dp(6), 0);
		settingsButton.setBackground(roundRect(0x99101010, dp(8)));
		settingsButton.setOnClickListener(view -> host.toggleSidebar());
		settingsButton.setVisibility(android.view.View.GONE);

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, size);
		lp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
		lp.leftMargin = dp(6);
		root.addView(settingsButton, lp);
		attached = true;
		mainHandler.postDelayed(poll, 250L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(poll);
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
