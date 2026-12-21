package com.lite2009.android;

import android.os.Handler;
import android.os.Looper;

import rt4.GlobalConfig;
import rt4.JagString;
import rt4.LocalizedText;
import rt4.MiniMenu;
import rt4.Mouse;
import rt4.client;

/**
 * Android tap-to-drop (off by default, GlobalConfig.TOUCH_TAP_TO_DROP).
 *
 * <p>A tap in the inventory side panel lets the client build its hover menu for
 * that slot for a few ticks; if the menu has a Drop row, that row runs directly
 * (the same call a menu click makes). Otherwise the tap falls back to a normal
 * left click, so tabs and non-item clicks still work.</p>
 */
final class TapToDrop {
	private final Handler handler = new Handler(Looper.getMainLooper());
	private Runnable pending;

	void cancel() {
		if (pending != null) {
			handler.removeCallbacks(pending);
			pending = null;
		}
	}

	/**
	 * @return true when the tap was taken over (drop or delayed click).
	 */
	boolean onTap(final int x, final int y, final Runnable fallbackClick) {
		if (!GlobalConfig.TOUCH_TAP_TO_DROP || client.gameState != 30) {
			return false;
		}
		if (!isInventoryArea(x, y)) {
			return false;
		}
		cancel();
		Mouse.touchMove(x, y);
		pending = new Runnable() {
			@Override
			public void run() {
				pending = null;
				int row = findDropRow();
				if (row >= 0) {
					Mouse.clickX = x;
					Mouse.clickY = y;
					MiniMenu.doAction(row, false);
				} else if (fallbackClick != null) {
					fallbackClick.run();
				}
			}
		};
					handler.postDelayed(pending, 120L);
		return true;
	}

	private static boolean isInventoryArea(int x, int y) {
		// Fixed SD canvas 765x503: the side panel with the inventory tab occupies
		// the right-hand column below the minimap.
		return x >= 516 && x < 765 && y >= 160 && y < 503;
	}

	private static int findDropRow() {
		for (int i = MiniMenu.size - 1; i >= 0; i--) {
			// ops[] holds the verb alone ("Drop"); getOp() appends the target name.
			JagString op = MiniMenu.ops[i];
			if (op != null && op.strEquals(LocalizedText.DROP)) {
				return i;
			}
		}
		return -1;
	}
}
