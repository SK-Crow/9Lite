package com.lite2009.android;

import rt4.Component;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.client;

/**
 * 2009Lite Android tap-to-drop marker: tints the item slots of the backpack
 * red (stock mobile shows the items that a tap will drop). Runs on the game
 * thread inside GameView.presentFrame, on the software frame before it is
 * copied to the Bitmap.
 */
final class InventoryHighlight {
	private static final int SLOT_SIZE = 32;
	private static final int OFFSET_SLOTS = 20;
	private static final float RED = 0.20F;

	private InventoryHighlight() {
	}

	static void apply(int[] pixels, int width, int height) {
		if (!GlobalConfig.TOUCH_TAP_TO_DROP || client.gameState != 30 || pixels == null) {
			return;
		}
		Component[][] all = InterfaceList.components;
		if (all == null || all.length <= 149 || all[149] == null || all[149].length == 0) {
			return;
		}
		Component inv = all[149][0];
		if (inv == null || inv.type != 2 || !inv.liteDrawValid || inv.objTypes == null) {
			return;
		}
		if (!InterfaceList.isTabPaneShown(149)) {
			return;
		}
		int count = Math.min(inv.baseWidth * inv.baseHeight, inv.objTypes.length);
		for (int slot = 0; slot < count; slot++) {
			if (inv.objTypes[slot] <= 0) {
				continue;
			}
			int col = slot % inv.baseWidth;
			int row = slot / inv.baseWidth;
			int x = inv.liteDrawX + col * (inv.invMarginX + SLOT_SIZE);
			int y = inv.liteDrawY + row * (inv.invMarginY + SLOT_SIZE);
			if (slot < OFFSET_SLOTS && inv.invOffsetX != null && inv.invOffsetY != null) {
				x += inv.invOffsetX[slot];
				y += inv.invOffsetY[slot];
			}
			tintRect(pixels, width, height, x, y, SLOT_SIZE, SLOT_SIZE);
		}
	}

	private static void tintRect(int[] pixels, int width, int height, int x0, int y0, int w, int h) {
		int xs = Math.max(0, x0);
		int ys = Math.max(0, y0);
		int xe = Math.min(width, x0 + w);
		int ye = Math.min(height, y0 + h);
		for (int y = ys; y < ye; y++) {
			int row = y * width;
			for (int x = xs; x < xe; x++) {
				int p = pixels[row + x] & 0x00FFFFFF;
				int r = (p >> 16) & 0xFF;
				int g = (p >> 8) & 0xFF;
				int b = p & 0xFF;
				r = (int) (r + (255 - r) * RED);
				g = (int) (g * (1.0F - RED));
				b = (int) (b * (1.0F - RED));
				pixels[row + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
			}
		}
	}
}
