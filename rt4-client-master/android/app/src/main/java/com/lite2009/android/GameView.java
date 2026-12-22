package com.lite2009.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.ViewConfiguration;

import rt4.Camera;
import rt4.Cs1ScriptRunner;
import rt4.FrameHost;
import rt4.GameShell;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.MiniMap;
import rt4.Mouse;
import rt4.client;

/**
 * 2009Lite Android game view: a SurfaceView that receives the software frame
 * buffer from the game thread and feeds touch input through TouchController.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, FrameHost, TouchController.Mapper, TouchController.Host {
	private final SurfaceHolder holder;
	private volatile int hostWidth = 1280;
	private volatile int hostHeight = 720;

	private Bitmap bitmap;
	private int[] argbFrame;
	private final Paint paint = new Paint();
	private final Rect srcRect = new Rect();
	private final RectF dstRect = new RectF();

	private final TouchController touchController;
	private final TapToDrop tapToDrop = new TapToDrop();
	private KeyboardInput keyboardInput;
	private volatile boolean presentationPaused;

	public GameView(Context context) {
		super(context);
		holder = getHolder();
		holder.addCallback(this);
		setFocusable(false);
		setFocusableInTouchMode(false);
		int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
		float density = context.getResources().getDisplayMetrics().density;
		touchController = new TouchController(touchSlop, density, this, this);
		paint.setFilterBitmap(true);
	}

	void setKeyboardInput(KeyboardInput input) {
		this.keyboardInput = input;
	}

	@Override
	public void surfaceCreated(SurfaceHolder holder) {
	}

	@Override
	public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
		hostWidth = width;
		hostHeight = height;
		if (GameShell.getHost() == null) {
			GameShell.attachHost(this, width, height);
		}
	}

	@Override
	public void surfaceDestroyed(SurfaceHolder holder) {
	}

	@Override
	public int getHostWidth() {
		return hostWidth;
	}

	@Override
	public int getHostHeight() {
		return hostHeight;
	}

	@Override
	public void onCanvasResized(int width, int height) {
	}

	/** A copy of the latest game frame (the software pixel buffer), or null before the first frame. */
	synchronized Bitmap snapshot() {
		if (bitmap == null) {
			return null;
		}
		return bitmap.copy(Bitmap.Config.ARGB_8888, false);
	}

	/** During onPause the game loop keeps the session alive, but no frames are rendered. */
	void setPresentationPaused(boolean paused) {
		this.presentationPaused = paused;
	}

	@Override
	public boolean isRenderPaused() {
		return presentationPaused;
	}

	@Override
	public void presentFrame(int[] pixels, int width, int height) {
		if (presentationPaused) {
			return;
		}
		Surface surface = holder.getSurface();
		if (surface == null || !surface.isValid()) {
			return;
		}
		synchronized (this) {
			if (bitmap == null || bitmap.getWidth() != width || bitmap.getHeight() != height) {
				if (bitmap != null) {
					bitmap.recycle();
				}
				bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
				argbFrame = new int[width * height];
			}
			int count = Math.min(argbFrame.length, pixels.length);
			for (int i = 0; i < count; i++) {
				argbFrame[i] = pixels[i] | 0xFF000000;
			}
			// Tint the per-frame copy, never the client's own frame buffer.
			InventoryHighlight.apply(argbFrame, width, height);
			bitmap.setPixels(argbFrame, 0, width, 0, 0, width, height);
			Canvas canvas = null;
			try {
				canvas = holder.lockCanvas();
				if (canvas == null) {
					return;
				}
				int viewWidth = canvas.getWidth();
				int viewHeight = canvas.getHeight();
				canvas.drawColor(Color.BLACK);
				float scale = Math.min((float) viewWidth / (float) width, (float) viewHeight / (float) height);
				float drawWidth = width * scale;
				float drawHeight = height * scale;
				float left = (viewWidth - drawWidth) / 2.0F;
				float top = (viewHeight - drawHeight) / 2.0F;
				srcRect.set(0, 0, width, height);
				dstRect.set(left, top, left + drawWidth, top + drawHeight);
				canvas.drawBitmap(bitmap, srcRect, dstRect, paint);
			} catch (Throwable ignored) {
			} finally {
				if (canvas != null) {
					try {
						holder.unlockCanvasAndPost(canvas);
					} catch (Throwable ignored) {
					}
				}
			}
		}
	}

	// ---- TouchController.Mapper ----

	@Override
	public boolean toCanvas(float viewX, float viewY, int[] out) {
		int viewWidth = getWidth();
		int viewHeight = getHeight();
		int canvasWidth = GameShell.canvasWidth;
		int canvasHeight = GameShell.canvasHeight;
		if (viewWidth <= 0 || viewHeight <= 0 || canvasWidth <= 0 || canvasHeight <= 0) {
			return false;
		}
		float scale = canvasScale(viewWidth, viewHeight, canvasWidth, canvasHeight);
		float left = (viewWidth - canvasWidth * scale) / 2.0F;
		float top = (viewHeight - canvasHeight * scale) / 2.0F;
		float cx = (viewX - left) / scale;
		float cy = (viewY - top) / scale;
		if (cx < 0 || cy < 0 || cx >= canvasWidth || cy >= canvasHeight) {
			return false;
		}
		out[0] = (int) cx;
		out[1] = (int) cy;
		return true;
	}

	@Override
	public void toCanvasClamped(float viewX, float viewY, int[] out) {
		int viewWidth = getWidth();
		int viewHeight = getHeight();
		int canvasWidth = GameShell.canvasWidth;
		int canvasHeight = GameShell.canvasHeight;
		if (viewWidth <= 0 || viewHeight <= 0 || canvasWidth <= 0 || canvasHeight <= 0) {
			out[0] = 0;
			out[1] = 0;
			return;
		}
		float scale = canvasScale(viewWidth, viewHeight, canvasWidth, canvasHeight);
		float left = (viewWidth - canvasWidth * scale) / 2.0F;
		float top = (viewHeight - canvasHeight * scale) / 2.0F;
		int cx = (int) ((viewX - left) / scale);
		int cy = (int) ((viewY - top) / scale);
		out[0] = Math.max(0, Math.min(canvasWidth - 1, cx));
		out[1] = Math.max(0, Math.min(canvasHeight - 1, cy));
	}

	private static float canvasScale(int viewWidth, int viewHeight, int canvasWidth, int canvasHeight) {
		return Math.min((float) viewWidth / (float) canvasWidth, (float) viewHeight / (float) canvasHeight);
	}

	// ---- TouchController.Host ----

	@Override
	public void onGestureStart() {
		tapToDrop.cancel();
	}

	@Override
	public void onTap(final int x, final int y) {
		if (tapToDrop.onTap(x, y, () -> click(x, y))) {
			return;
		}
		// Compass tap points the camera north (the game's own compass click); it
		// must not be taken for the minimap world map tap below.
		if (client.gameState == 30 && MiniMap.isOverCompass(x, y)) {
			click(x, y);
			return;
		}
		if (GlobalConfig.TOUCH_MINIMAP_MAP && client.gameState == 30 && !Cs1ScriptRunner.isMenuOpen
				&& isMinimapTap(x, y)) {
			openWorldMap();
			return;
		}
		if (handleSingleTap(x, y)) {
			return;
		}
		if (keyboardInput != null && keyboardInput.shouldShowForTap(x, y)) {
			keyboardInput.showSoftKeyboard();
		}
		click(x, y);
	}

	/**
	 * Single-tap mode: taps over the 3D view open the right-click menu, and the
	 * next tap picks a row (or closes the menu when it lands outside it).
	 */
	private static boolean handleSingleTap(int x, int y) {
		if (!GlobalConfig.TOUCH_SINGLE_TAP || client.gameState != 30) {
			return false;
		}
		if (Cs1ScriptRunner.isMenuOpen) {
			int menuX = InterfaceList.menuX;
			int menuY = InterfaceList.menuY;
			int menuWidth = InterfaceList.menuWidth;
			int menuHeight = InterfaceList.menuHeight;
			boolean onMenu = menuWidth > 0 && menuHeight > 0
					&& x >= menuX && x < menuX + menuWidth && y >= menuY && y < menuY + menuHeight;
			if (onMenu) {
				click(x, y);
			} else {
				Cs1ScriptRunner.isMenuOpen = false;
				InterfaceList.redrawScreen(menuX, menuWidth, menuY, menuHeight);
				Mouse.cancelPress();
			}
			return true;
		}
		if (!Camera.isOverGameView(x, y)) {
			return false;
		}
		Mouse.touchMove(x, y);
		Mouse.touchDown(x, y, 2);
		Mouse.touchUp(x, y);
		return true;
	}

	/**
	 * Stock mobile: a tap on the minimap circle opens the world map. The circle
	 * sits at the top-right of the game canvas (first checked at 729x720, where
	 * it is centred at (canvasWidth - 109, 72) with radius about 70).
	 */
	private static boolean isMinimapTap(int x, int y) {
		int canvasWidth = GameShell.canvasWidth;
		if (canvasWidth <= 0) {
			return false;
		}
		int dx = x - (canvasWidth - 109);
		int dy = y - 72;
		return dx * dx + dy * dy <= 70 * 70;
	}

	/**
	 * Runs the game's own world map globe icon (746/110 or 548/66) through its
	 * World Map option, so a single tap opens the map directly instead of the
	 * globe's Choose Option menu. Falls back to the globe's canvas point.
	 */
	private static void openWorldMap() {
		if (InterfaceList.openWorldMap()) {
			return;
		}
		click(GameShell.canvasWidth - 22, 155);
	}

	private static void click(int x, int y) {
		Mouse.touchDown(x, y, 1);
		Mouse.touchUp(x, y);
	}

	@Override
	public boolean onLongPressPick(int x, int y) {
		final int filter = InterfaceList.chatFilterAt(x, y);
		if (filter < 0) {
			return false;
		}
		final String[] labels = {"All", "Game", "Public", "Private", "Clan", "Trade", "Assist"};
		new android.app.AlertDialog.Builder(getContext())
				.setTitle("Chat filter")
				.setSingleChoiceItems(labels, filter, (dialog, which) -> {
					dialog.dismiss();
					GameActions.applyChatFilter(which);
				})
				.setNegativeButton("Cancel", null)
				.show();
		return true;
	}

	@Override
	public void onLongPress() {
		performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		return touchController.onTouchEvent(event);
	}
}
