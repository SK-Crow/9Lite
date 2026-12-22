package com.lite2009.android;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import rt4.InterfaceList;
import rt4.client;

/**
 * 2009Lite Android chat toggle button: a small speech bubble icon next to the
 * keyboard button. Tapping it collapses or restores the game's chatbox so the
 * 3D world behind it is clear on a small screen. Long-pressing it clicks the
 * game's own Report Abuse chat button (stock mobile behaviour). Shown only
 * while logged in; the chat starts expanded, so the default layout is the
 * stock one.
 */
final class ChatToggleButton {
	interface Host {
		boolean canShow();
	}

	/** Set by a chat line while the chatbox is collapsed; cleared when it shows again. */
	private static volatile boolean unread;

	private final Activity activity;
	private final Host host;
	private final ImageView button;
	private final View badge;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean attached = true;
	private boolean shown;
	private boolean collapsed;
	private boolean badgeShown;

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
			boolean nowCollapsed = InterfaceList.isChatBoxCollapsed();
			if (nowCollapsed != collapsed) {
				collapsed = nowCollapsed;
				button.setBackground(roundRect(collapsed ? 0xCC7A3A00 : 0x99101010, dp(6)));
				if (!collapsed) {
					unread = false;
				}
			}
			final boolean showBadge = collapsed && unread;
			if (showBadge != badgeShown) {
				badgeShown = showBadge;
				badge.setVisibility(showBadge ? View.VISIBLE : View.GONE);
			}
			final String desc = collapsed
					? (showBadge ? "Show chat (new message)" : "Show chat")
					: "Hide chat";
			if (!desc.contentEquals(String.valueOf(button.getContentDescription()))) {
				button.setContentDescription(desc);
			}
			mainHandler.postDelayed(this, 500L);
		}
	};

	ChatToggleButton(Activity activity, FrameLayout root, Host host) {
		this.activity = activity;
		this.host = host;

		button = new ImageView(activity);
		button.setImageResource(R.drawable.ic_chat_toggle);
		button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
		button.setPadding(dp(8), dp(8), dp(8), dp(8));
		button.setContentDescription("Hide chat");
		button.setBackground(roundRect(0x99101010, dp(6)));
		button.setVisibility(View.GONE);
		button.setOnClickListener(view -> GameActions.toggleChatBox());
		button.setOnLongClickListener(view -> {
			view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
			GameActions.reportAbuse();
			return true;
		});

		FrameLayout holder = new FrameLayout(activity);
		holder.addView(button, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
		badge = new View(activity);
		badge.setBackground(roundRect(0xFFFFA000, dp(6)));
		badge.setVisibility(View.GONE);
		FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(dp(11), dp(11));
		badgeLp.gravity = Gravity.END | Gravity.TOP;
		holder.addView(badge, badgeLp);
		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(40), dp(40));
		lp.gravity = Gravity.START | Gravity.TOP;
		lp.leftMargin = dp(56);
		lp.topMargin = dp(44);
		root.addView(holder, lp);

		mainHandler.postDelayed(tick, 250L);
	}

	/** Marks a new chat line while the chatbox is collapsed, for the orange dot on the bubble. */
	static void onChatMessage(int type, String message) {
		final boolean mark = (type == 1 || type == 2 || type == 3 || type == 7 || type == 9)
				|| (type == 0 && ChatAlerts.mentionsSelf(message));
		if (!mark) {
			return;
		}
		if (InterfaceList.isChatBoxCollapsed()) {
			unread = true;
		}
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
