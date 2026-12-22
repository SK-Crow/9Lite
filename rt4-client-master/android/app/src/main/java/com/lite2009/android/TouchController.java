package com.lite2009.android;

import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

import rt4.Camera;
import rt4.Cs1ScriptRunner;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.Mouse;

/**
 * 2009Lite Android touch gesture state machine.
 *
 * <ul>
 *   <li>Tap (no movement, shorter than the long-press delay): left click at the release point.</li>
 *   <li>Long press: opens the right-click menu at the finger; sliding moves the menu highlight
 *       through {@link Mouse}; lifting on the menu selects the row, lifting off it cancels.</li>
 *   <li>Drag starting over the 3D view: rotates the camera through {@link Camera#addMouseDrag}.</li>
 *   <li>Two fingers: pinch zooms through {@link Camera#addPinchZoom}; the midpoint drag rotates
 *       the camera; a pinch or drag never becomes a click.</li>
 * </ul>
 *
 * All gestures are converted to fixed-SD canvas coordinates before they reach the client.
 */
final class TouchController {

	interface Mapper {
		/** Maps a view point to the canvas; false when it is outside the canvas. */
		boolean toCanvas(float viewX, float viewY, int[] out);

		/** Maps a view point to the canvas, clamped to the canvas edges. */
		void toCanvasClamped(float viewX, float viewY, int[] out);
	}

	interface Host {
		/** Called at the start of every new single-finger gesture (cancels pending work). */
		void onGestureStart();

		/** A tap at canvas coordinates. The host sends the left click or handles tap-to-drop. */
		void onTap(int canvasX, int canvasY);

		/**
		 * A long press that a host picker takes instead of the right-click menu (a chat
		 * filter button). Returns true when taken, so no menu opens at the finger.
		 */
		boolean onLongPressPick(int canvasX, int canvasY);

		/** Long-press feedback (haptic). */
		void onLongPress();
	}

	private enum State {
		IDLE,
		PENDING,
		CAMERA_DRAG,
		MENU,
		PINCH,
		IGNORE
	}

	private final Handler handler = new Handler(Looper.getMainLooper());
	private final int touchSlop;
	private final float density;
	private final Mapper mapper;
	private final Host host;
	private final int[] point = new int[2];
	private final int[] point2 = new int[2];

	private State state = State.IDLE;
	private int activePointerId = -1;
	private int secondPointerId = -1;
	private float downViewX;
	private float downViewY;
	private int downX;
	private int downY;
	private int lastX;
	private int lastY;
	private float lastPinchDistance;
	private float lastPinchMidX;
	private float lastPinchMidY;
	private boolean pinchOverView;
	private boolean longPressPosted;

	private final Runnable longPressRunnable = new Runnable() {
		@Override
		public void run() {
			longPressPosted = false;
			if (state != State.PENDING || activePointerId == -1) {
				return;
			}
			if (host.onLongPressPick(lastX, lastY)) {
				state = State.IGNORE;
				Mouse.cancelPress();
				host.onLongPress();
				return;
			}
			state = State.MENU;
			Mouse.touchMove(lastX, lastY);
			// Queue a right click at the finger: the client lays out its menu there.
			Mouse.touchDown(lastX, lastY, 2);
			Mouse.touchUp(lastX, lastY);
			host.onLongPress();
		}
	};

	TouchController(int touchSlop, float density, Mapper mapper, Host host) {
		this.touchSlop = touchSlop;
		this.density = density;
		this.mapper = mapper;
		this.host = host;
	}

	private void cancelLongPress() {
		if (longPressPosted) {
			handler.removeCallbacks(longPressRunnable);
			longPressPosted = false;
		}
	}

	private void reset() {
		cancelLongPress();
		state = State.IDLE;
		activePointerId = -1;
		secondPointerId = -1;
	}

	private static int findPointerIndex(MotionEvent event, int pointerId) {
		return event.findPointerIndex(pointerId);
	}

	boolean onTouchEvent(MotionEvent event) {
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				return handleDown(event);
			case MotionEvent.ACTION_POINTER_DOWN:
				return handlePointerDown(event);
			case MotionEvent.ACTION_MOVE:
				return handleMove(event);
			case MotionEvent.ACTION_POINTER_UP:
				return handlePointerUp(event);
			case MotionEvent.ACTION_UP:
				return handleUp(event);
			case MotionEvent.ACTION_CANCEL:
				Mouse.cancelPress();
				reset();
				return true;
			default:
				return true;
		}
	}

	private boolean handleDown(MotionEvent event) {
		// A new gesture always starts clean.
		cancelLongPress();
		state = State.IDLE;
		activePointerId = event.getPointerId(0);
		secondPointerId = -1;
		downViewX = event.getX(0);
		downViewY = event.getY(0);
		if (!mapper.toCanvas(downViewX, downViewY, point)) {
			// Touched the black letterbox bars: ignore the whole gesture.
			state = State.IGNORE;
			return true;
		}
		downX = lastX = point[0];
		downY = lastY = point[1];
		host.onGestureStart();
		Mouse.touchMove(downX, downY);
		state = State.PENDING;
		int delay = Math.max(150, Math.min(1500, GlobalConfig.TOUCH_LONG_PRESS_MS));
		handler.postDelayed(longPressRunnable, delay);
		longPressPosted = true;
		return true;
	}

	private boolean handlePointerDown(MotionEvent event) {
		if (state == State.PENDING || state == State.CAMERA_DRAG) {
			cancelLongPress();
			int index = event.getActionIndex();
			int id = event.getPointerId(index);
			if (id == activePointerId) {
				return true;
			}
			secondPointerId = id;
			int firstIndex = findPointerIndex(event, activePointerId);
			if (firstIndex < 0) {
				return true;
			}
			mapper.toCanvasClamped(event.getX(firstIndex), event.getY(firstIndex), point);
			mapper.toCanvasClamped(event.getX(index), event.getY(index), point2);
			lastPinchDistance = (float) Math.hypot(point2[0] - point[0], point2[1] - point[1]);
			lastPinchMidX = (point[0] + point2[0]) / 2.0F;
			lastPinchMidY = (point[1] + point2[1]) / 2.0F;
			pinchOverView = Camera.isOverGameView(downX, downY);
			state = State.PINCH;
		}
		return true;
	}

	private boolean handleMove(MotionEvent event) {
		if (state == State.IDLE || state == State.MENU) {
			if (state == State.MENU) {
				int index = findPointerIndex(event, activePointerId);
				if (index >= 0 && mapper.toCanvas(event.getX(index), event.getY(index), point)) {
					lastX = point[0];
					lastY = point[1];
					Mouse.touchMove(lastX, lastY);
				}
			}
			return true;
		}
		if (state == State.PINCH) {
			int firstIndex = findPointerIndex(event, activePointerId);
			int secondIndex = findPointerIndex(event, secondPointerId);
			if (firstIndex < 0 || secondIndex < 0) {
				return true;
			}
			mapper.toCanvasClamped(event.getX(firstIndex), event.getY(firstIndex), point);
			mapper.toCanvasClamped(event.getX(secondIndex), event.getY(secondIndex), point2);
			float distance = (float) Math.hypot(point2[0] - point[0], point2[1] - point[1]);
			float midX = (point[0] + point2[0]) / 2.0F;
			float midY = (point[1] + point2[1]) / 2.0F;
			if (pinchOverView) {
				if (lastPinchDistance > 20.0F && distance > 20.0F) {
					double factor = (double) lastPinchDistance / (double) distance;
					if (Math.abs(1.0d - factor) > 0.002d) {
						Camera.addPinchZoom(factor);
					}
				}
				Camera.addMouseDrag((int) (midX - lastPinchMidX), (int) (midY - lastPinchMidY));
			}
			lastPinchDistance = distance;
			lastPinchMidX = midX;
			lastPinchMidY = midY;
			Mouse.touchMove((int) midX, (int) midY);
			return true;
		}
		if (state == State.IGNORE) {
			return true;
		}

		int index = findPointerIndex(event, activePointerId);
		if (index < 0) {
			return true;
		}
		float viewX = event.getX(index);
		float viewY = event.getY(index);
		float dx = viewX - downViewX;
		float dy = viewY - downViewY;
		if (state == State.PENDING) {
			float deadzone = (float) touchSlop + Math.max(0, GlobalConfig.TOUCH_DRAG_DEADZONE_DP) * density;
			if ((float) Math.hypot(dx, dy) > deadzone) {
				cancelLongPress();
				if (GlobalConfig.TOUCH_CAMERA_DRAG && Camera.isOverGameView(downX, downY)) {
					state = State.CAMERA_DRAG;
					lastX = downX;
					lastY = downY;
				} else {
					state = State.IGNORE;
					Mouse.cancelPress();
					return true;
				}
			} else {
				return true;
			}
		}
		if (state == State.CAMERA_DRAG) {
			mapper.toCanvasClamped(viewX, viewY, point);
			if (point[0] != lastX || point[1] != lastY) {
				Camera.addMouseDrag(point[0] - lastX, point[1] - lastY);
				lastX = point[0];
				lastY = point[1];
			}
			Mouse.touchMove(lastX, lastY);
		}
		return true;
	}

	private boolean handlePointerUp(MotionEvent event) {
		int id = event.getPointerId(event.getActionIndex());
		if (state == State.MENU) {
			// The menu belongs to the first finger; ignore any extra finger lifting.
			return true;
		}
		if (state == State.PINCH) {
			if (id == activePointerId || id == secondPointerId) {
				// Keep ignoring the rest of this gesture so the remaining finger
				// cannot turn into a drag or a click when it lifts.
				state = State.IGNORE;
				secondPointerId = -1;
			}
		}
		return true;
	}

	private boolean handleUp(MotionEvent event) {
		if (state == State.PINCH || state == State.MENU && event.getPointerId(0) != activePointerId) {
			reset();
			Mouse.cancelPress();
			return true;
		}
		if (state == State.PINCH || state == State.IGNORE) {
			reset();
			Mouse.cancelPress();
			return true;
		}
		int index = findPointerIndex(event, activePointerId);
		float viewX = event.getX();
		float viewY = event.getY();
		if (index >= 0) {
			viewX = event.getX(index);
			viewY = event.getY(index);
		}
		boolean inside = mapper.toCanvas(viewX, viewY, point);
		if (state == State.MENU) {
			int menuX = InterfaceList.menuX;
			int menuY = InterfaceList.menuY;
			int menuWidth = InterfaceList.menuWidth;
			int menuHeight = InterfaceList.menuHeight;
			boolean onMenu = inside && xInMenu(point[0], point[1], menuX, menuY, menuWidth, menuHeight);
			if (onMenu && Cs1ScriptRunner.isMenuOpen) {
				Mouse.touchDown(point[0], point[1], 1);
				Mouse.touchUp(point[0], point[1]);
			} else {
				if (Cs1ScriptRunner.isMenuOpen) {
					Cs1ScriptRunner.isMenuOpen = false;
					InterfaceList.redrawScreen(InterfaceList.menuX, InterfaceList.menuWidth, InterfaceList.menuY, InterfaceList.menuHeight);
				}
				Mouse.cancelPress();
			}
			reset();
			return true;
		}
		if (state == State.PENDING) {
			cancelLongPress();
			if (inside) {
				host.onTap(point[0], point[1]);
			}
		}
		reset();
		return true;
	}

	private static boolean xInMenu(int x, int y, int menuX, int menuY, int menuWidth, int menuHeight) {
		return menuWidth > 0 && menuHeight > 0 && x >= menuX && x < menuX + menuWidth && y >= menuY && y < menuY + menuHeight;
	}
}
