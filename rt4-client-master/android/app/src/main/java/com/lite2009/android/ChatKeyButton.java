package com.lite2009.android;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import rt4.client;

/**
 * 2009Lite Android stock-style keyboard button: a small keyboard icon at the
 * top-left of the game view, under the status pill. Tapping it opens the soft
 * keyboard for chat. Shown only while logged in; the chat input itself is the
 * game's own chatbox, so no tap is needed there first.
 */
final class ChatKeyButton {
	interface Host {
		boolean canShow();
	}

	private final Activity activity;
	private final Host host;
	private final ImageView button;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean attached = true;
	private boolean shown;

	private final Runnable tick = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			boolean show = host.canShow() && client.gameState == 30;
			if (show != shown) {
				shown = show;
				button.setVisibility(show ? View.VISIBLE : View.GONE);
			}
			mainHandler.postDelayed(this, 500L);
		}
	};

	ChatKeyButton(Activity activity, FrameLayout root, KeyboardInput keyboard, Host host) {
		this.activity = activity;
		this.host = host;

		button = new ImageView(activity);
		button.setImageResource(R.drawable.ic_keyboard);
		button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
		button.setPadding(dp(8), dp(8), dp(8), dp(8));
		button.setContentDescription("Open keyboard");
		button.setBackground(roundRect(0x99101010, dp(6)));
		button.setVisibility(View.GONE);
		button.setOnClickListener(view -> {
			if (keyboard != null) {
				keyboard.showSoftKeyboard();
			}
		});

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(40), dp(40));
		lp.gravity = Gravity.START | Gravity.TOP;
		lp.leftMargin = dp(8);
		lp.topMargin = dp(44);
		root.addView(button, lp);

		mainHandler.postDelayed(tick, 250L);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(tick);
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
