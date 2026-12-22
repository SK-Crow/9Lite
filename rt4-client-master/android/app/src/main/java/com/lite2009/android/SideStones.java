package com.lite2009.android;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import rt4.Component;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.client;

/**
 * 2009Lite Android side stones: two compact columns of the cache's own tab
 * icons on the right edge of the game view, like stock mobile. The inner
 * column opens Inventory, Worn, Prayer, Magic, Combat and Quests; the outer
 * column opens Stats, Emotes, Music, Friends, Ignore, Clan and Settings, plus
 * Follower at the bottom of the inner column. A small handle collapses the
 * columns to one button; the state is saved as sideStonesHidden in
 * files/config.json. Shown only while logged in in resizable SD; sits left of
 * the game's own side panel on the right side of the 3D view.
 */
final class SideStones {
	interface Host {
		boolean canShow();
	}

	/** Tab index in {@link InterfaceList#TAB_PANES} for each column, top to bottom. */
	private static final int[] INNER = {3, 4, 5, 6, 0, 2, 7};
	private static final int[] OUTER = {1, 12, 13, 8, 9, 10, 11};
	private static final String[] NAMES = {
			"Combat", "Stats", "Quests", "Inventory", "Worn", "Prayer", "Magic", "Follower",
			"Friends", "Ignore", "Clan", "Settings", "Emotes", "Music"
	};
	private static final int COLOR_BG = 0x99101010;
	private static final int COLOR_ACTIVE_BG = 0x66FFA000;
	private static final int COLOR_ACTIVE = 0xFFFFA000;
	/** Width of the game's own side interface panel in canvas pixels, plus a small gap. */
	private static final int PANEL_INSET_PX = 196;

	private final Activity activity;
	private final Host host;
	private final LiteSidebar sidebar;
	private final FrameLayout root;
	private final LinearLayout panel;
	private final LinearLayout columns;
	private final Button handle;
	private final ImageView[][] icons = new ImageView[2][7];
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean attached = true;
	private boolean shown;
	private boolean hidden;
	private boolean iconsRequested;
	private int shownActive = -2;

	private final Runnable tick = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			final boolean show = host.canShow() && client.gameState == 30 && GlobalConfig.RESIZABLE_SD;
			if (show != shown) {
				shown = show;
				panel.setVisibility(show ? View.VISIBLE : View.GONE);
			}
			if (show) {
				position();
				final int active = GameActions.activeTab();
				if (active != shownActive) {
					shownActive = active;
					applyActive(active);
				}
				if (!iconsRequested) {
					iconsRequested = true;
					requestIcons();
				}
			}
			mainHandler.postDelayed(this, 250L);
		}
	};

	SideStones(Activity activity, FrameLayout root, LiteSidebar sidebar, Host host) {
		this.activity = activity;
		this.host = host;
		this.sidebar = sidebar;
		this.root = root;
		this.hidden = AppConfig.getBoolean("sideStonesHidden", false);

		panel = new LinearLayout(activity);
		panel.setOrientation(LinearLayout.VERTICAL);
		panel.setGravity(Gravity.END);
		panel.setClickable(false);

		handle = new Button(activity);
		handle.setAllCaps(false);
		handle.setTextSize(12);
		handle.setPadding(0, 0, 0, 0);
		handle.setMinWidth(0);
		handle.setMinimumWidth(0);
		handle.setMinHeight(0);
		handle.setMinimumHeight(0);
		handle.setOnClickListener(view -> setHidden(!hidden));
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(22), dp(18));
		handleLp.gravity = Gravity.END;
		handleLp.bottomMargin = dp(1);
		panel.addView(handle, handleLp);

		columns = new LinearLayout(activity);
		columns.setOrientation(LinearLayout.HORIZONTAL);
		columns.setClickable(false);
		LinearLayout inner = new LinearLayout(activity);
		inner.setOrientation(LinearLayout.VERTICAL);
		LinearLayout outer = new LinearLayout(activity);
		outer.setOrientation(LinearLayout.VERTICAL);
		outer.setPadding(dp(2), 0, 0, 0);
		for (int i = 0; i < INNER.length; i++) {
			icons[0][i] = addStone(inner, INNER[i], i);
		}
		for (int i = 0; i < OUTER.length; i++) {
			icons[1][i] = addStone(outer, OUTER[i], i);
		}
		columns.addView(inner, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		columns.addView(outer, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		panel.addView(columns, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		panel.setVisibility(View.GONE);
		applyHidden();

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
		lp.gravity = Gravity.END | Gravity.TOP;
		lp.topMargin = dp(60);
		root.addView(panel, lp);
		position();
		mainHandler.postDelayed(tick, 250L);
	}

	private ImageView addStone(LinearLayout column, final int tab, int row) {
		final ImageView stone = new ImageView(activity);
		stone.setScaleType(ImageView.ScaleType.FIT_CENTER);
		stone.setPadding(dp(1), dp(1), dp(1), dp(1));
		stone.setBackground(stoneBackground(false));
		stone.setContentDescription(NAMES[tab]);
		stone.setOnClickListener(view -> GameActions.post(() -> {
			Component button = InterfaceList.tabButton(tab);
			if (button != null) {
				InterfaceList.selectTab(button);
			}
		}));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(22));
		lp.bottomMargin = dp(1);
		column.addView(stone, lp);
		return stone;
	}

	/** Tints the side stone of the tab that is open, so the current tab is easy to see. */
	private void applyActive(int active) {
		for (int c = 0; c < icons.length; c++) {
			final int[] tabs = c == 0 ? INNER : OUTER;
			for (int i = 0; i < icons[c].length; i++) {
				icons[c][i].setBackground(stoneBackground(tabs[i] == active));
			}
		}
	}

	private GradientDrawable stoneBackground(boolean active) {
		GradientDrawable shape = roundRect(active ? COLOR_ACTIVE_BG : COLOR_BG, dp(4));
		if (active) {
			shape.setStroke(dp(1), COLOR_ACTIVE);
		}
		return shape;
	}

	private void setHidden(boolean value) {
		hidden = value;
		AppConfig.putBoolean("sideStonesHidden", value);
		applyHidden();
		position();
	}

	private void applyHidden() {
		columns.setVisibility(hidden ? View.GONE : View.VISIBLE);
		handle.setText(hidden ? "\u2039" : "\u203A");
		handle.setContentDescription(hidden ? "Show side stones" : "Hide side stones");
		handle.setTextColor(0xFFC6C6C6);
		handle.setBackground(roundRect(COLOR_BG, dp(4)));
	}

	/** Sits left of the game's side panel, on the right side of the 3D view. */
	private void position() {
		FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
		int margin = sidebar.gameRightMargin() + PANEL_INSET_PX;
		if (lp.rightMargin != margin) {
			lp.rightMargin = margin;
			panel.setLayoutParams(lp);
		}
	}

	/** Reads the cache side-stone sprites on the game thread, until all are loaded. */
	private void requestIcons() {
		GameActions.post(() -> {
			int[][][] loaded = new int[2][][];
			loaded[0] = new int[INNER.length][];
			loaded[1] = new int[OUTER.length][];
			boolean complete = true;
			for (int c = 0; c < icons.length; c++) {
				int[] tabs = c == 0 ? INNER : OUTER;
				for (int i = 0; i < tabs.length; i++) {
					int[] data = InterfaceList.tabIconPixels(tabs[i]);
					if (data == null) {
						complete = false;
					} else {
						loaded[c][i] = data;
					}
				}
			}
			if (complete) {
				GameActions.postToMain(() -> applyIcons(loaded));
			} else {
				iconsRequested = false;
			}
		});
	}

	private void applyIcons(int[][][] loaded) {
		if (!attached) {
			return;
		}
		for (int c = 0; c < icons.length; c++) {
			for (int i = 0; i < icons[c].length; i++) {
				int[] data = loaded[c][i];
				if (data == null || data.length < 2) {
					icons[c][i].setImageResource(R.drawable.ic_chat_toggle);
					continue;
				}
				int w = data[0];
				int h = data[1];
				int[] pixels = new int[w * h];
				System.arraycopy(data, 2, pixels, 0, pixels.length);
				icons[c][i].setImageBitmap(Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888));
			}
		}
		iconsRequested = true;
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
