package com.lite2009.android;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import rt4.GameShell;
import rt4.MiniMap;
import rt4.Player;
import rt4.PlayerSkillXpTable;
import rt4.VarpDomain;
import rt4.client;

/**
 * 2009Lite Android stock-style minimap orbs: three small round buttons left of
 * the minimap (Hitpoints, Prayer, Run energy). Hitpoints and Prayer show the
 * current points and open the Stats and Prayer tabs; Run shows the energy
 * percent and toggles run/walk. The 2009scape cache has no minimap orbs, so
 * these are app views anchored to the minimap rectangle the client draws each
 * frame.
 */
final class MinimapOrbs {
	interface Host {
		boolean canShow();
	}

	private static final int COLOR_HP = 0xFFE53935;
	private static final int COLOR_PRAYER = 0xFF42A5F5;
	private static final int COLOR_ORANGE = 0xFFFF9800;
	private static final int COLOR_WALK = 0xFF7A7A7A;
	private static final long MINIMAP_FRESH_MS = 500L;
	private static final int ORB_COUNT = 3;

	private final Activity activity;
	private final GameView gameView;
	private final Host host;
	private final FrameLayout[] orbs = new FrameLayout[ORB_COUNT];
	private final TextView[] valueViews = new TextView[ORB_COUNT];
	private final TextView[] stateViews = new TextView[ORB_COUNT];
	private final int[] lastX = new int[ORB_COUNT];
	private final int[] lastY = new int[ORB_COUNT];
	private final int[] ringColors = new int[ORB_COUNT];
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private boolean attached = true;
	private boolean shown;

	private final Runnable tick = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			final boolean fresh = MiniMap.liteWidth > 0 && MiniMap.liteHeight > 0
					&& System.currentTimeMillis() - MiniMap.liteDrawnAt <= MINIMAP_FRESH_MS;
			final boolean show = host.canShow() && client.gameState == 30 && fresh;
			if (show != shown) {
				shown = show;
				for (FrameLayout orb : orbs) {
					orb.setVisibility(show ? View.VISIBLE : View.GONE);
				}
			}
			if (show) {
				update();
				position();
			}
			mainHandler.postDelayed(this, 250L);
		}
	};

	MinimapOrbs(Activity activity, FrameLayout root, GameView gameView, Host host) {
		this.activity = activity;
		this.gameView = gameView;
		this.host = host;

		for (int i = 0; i < ORB_COUNT; i++) {
			lastX[i] = Integer.MIN_VALUE;
			lastY[i] = Integer.MIN_VALUE;
			final int index = i;
			final FrameLayout orb = new FrameLayout(activity);
			orb.setBackground(orbBackground(COLOR_WALK));
			orb.setClickable(true);
			orb.setFocusable(true);
			orb.setOnClickListener(view -> onOrbClick(index));

			LinearLayout column = new LinearLayout(activity);
			column.setOrientation(LinearLayout.VERTICAL);
			column.setGravity(Gravity.CENTER);
			TextView value = new TextView(activity);
			value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
			value.setTypeface(null, Typeface.BOLD);
			value.setTextColor(0xFFFFFFFF);
			value.setIncludeFontPadding(false);
			value.setGravity(Gravity.CENTER);
			TextView state = new TextView(activity);
			state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 6);
			state.setTextColor(0xFFC6C6C6);
			state.setIncludeFontPadding(false);
			state.setGravity(Gravity.CENTER);
			column.addView(value);
			column.addView(state);
			orb.addView(column, new FrameLayout.LayoutParams(
					FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
			orb.setVisibility(View.GONE);

			FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(36), dp(36));
			lp.gravity = Gravity.START | Gravity.TOP;
			root.addView(orb, lp);

			orbs[i] = orb;
			valueViews[i] = value;
			stateViews[i] = state;
		}

		mainHandler.postDelayed(tick, 250L);
	}

	/** Orb 0 = Hitpoints, orb 1 = Prayer, orb 2 = Run energy. */
	private void onOrbClick(int index) {
		if (index == 0) {
			Hotkeys.openTab("stats");
		} else if (index == 1) {
			Hotkeys.openTab("prayer");
		} else {
			Hotkeys.toggleRun(activity);
		}
	}

	private void update() {
		final int hp = PlayerSkillXpTable.boostedLevels[3];
		final int hpBase = PlayerSkillXpTable.baseLevels[3];
		setOrb(0, String.valueOf(hp), "HP", COLOR_HP,
				"Hitpoints " + hp + " / " + hpBase);
		final int prayer = PlayerSkillXpTable.boostedLevels[5];
		final int prayerBase = PlayerSkillXpTable.baseLevels[5];
		setOrb(1, String.valueOf(prayer), "PRAY", COLOR_PRAYER,
				"Prayer " + prayer + " / " + prayerBase);
		final int energy = Math.max(0, Math.min(100, Player.runEnergy));
		final boolean running = VarpDomain.varp[173] != 0;
		setOrb(2, String.valueOf(energy), running ? "RUN" : "WALK",
				running ? COLOR_ORANGE : COLOR_WALK,
				"Run energy " + energy + "%, " + (running ? "run on" : "run off"));
	}

	private void setOrb(int index, String value, String state, int ringColor, String description) {
		if (!value.contentEquals(valueViews[index].getText())) {
			valueViews[index].setText(value);
		}
		if (!state.contentEquals(stateViews[index].getText())) {
			stateViews[index].setText(state);
		}
		if (ringColors[index] != ringColor) {
			ringColors[index] = ringColor;
			orbs[index].setBackground(orbBackground(ringColor));
		}
		final CharSequence oldDescription = orbs[index].getContentDescription();
		if (oldDescription == null || !description.contentEquals(oldDescription)) {
			orbs[index].setContentDescription(description);
		}
	}

	/** Keeps the orb row just left of the minimap as drawn this frame, in view pixels. */
	private void position() {
		final int viewWidth = gameView.getWidth();
		final int viewHeight = gameView.getHeight();
		final int canvasWidth = GameShell.canvasWidth;
		final int canvasHeight = GameShell.canvasHeight;
		if (viewWidth <= 0 || viewHeight <= 0 || canvasWidth <= 0 || canvasHeight <= 0) {
			return;
		}
		final float scale = Math.min((float) viewWidth / (float) canvasWidth,
				(float) viewHeight / (float) canvasHeight);
		final float left = (viewWidth - canvasWidth * scale) / 2.0F;
		final float top = (viewHeight - canvasHeight * scale) / 2.0F;
		final int orbPx = dp(36);
		final int gap = dp(4);
		final int rightX = Math.round(left + MiniMap.liteX * scale) - orbPx - gap;
		final int y = Math.max(0, Math.min(viewHeight - orbPx,
				Math.round(top + MiniMap.liteY * scale) + dp(6)));
		for (int i = 0; i < ORB_COUNT; i++) {
			int x = rightX - (ORB_COUNT - 1 - i) * (orbPx + gap);
			x = Math.max(0, Math.min(viewWidth - orbPx, x));
			if (x == lastX[i] && y == lastY[i]) {
				continue;
			}
			lastX[i] = x;
			lastY[i] = y;
			FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) orbs[i].getLayoutParams();
			lp.leftMargin = x;
			lp.topMargin = y;
			orbs[i].setLayoutParams(lp);
		}
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(tick);
	}

	private GradientDrawable orbBackground(int ringColor) {
		GradientDrawable shape = new GradientDrawable();
		shape.setShape(GradientDrawable.OVAL);
		shape.setColor(0xCC101010);
		shape.setStroke(dp(2), ringColor);
		return shape;
	}

	private int dp(int value) {
		return Math.round(value * activity.getResources().getDisplayMetrics().density);
	}
}
