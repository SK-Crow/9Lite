package rt4;

/**
 * 2009Lite Android touch-driven replacement for the AWT Mouse listener.
 * Keeps the same static fields the client reads in Mouse.loop().
 */
public final class Mouse {

	public static int clickX = 0;
	public static int clickY = 0;
	public static int lastMouseY = 0;
	public static int lastMouseX = 0;
	public static Mouse instance = new Mouse();
	public static volatile int idleLoops = 0;
	public static int clickButton = 0;
	public static int pressedButton = 0;
	public static volatile long pendingClickTime = 0L;
	public static volatile int pendingClickX = 0;
	public static volatile int pendingPressedButton = 0;
	public static long clickTime = 0L;
	public static volatile int pendingClickButton = 0;
	public static volatile int currentMouseY = -1;
	public static volatile int currentMouseX = -1;
	public static volatile int pendingClickY = 0;
	public static int lastHandledClickX = 0;
	public static long prevClickTime = 0L;
	public static int lastHandledClickY = 0;

	private Mouse() {
	}

	public static void stop(Object component) {
		pendingPressedButton = 0;
	}

	public static void start(Object component) {
	}

	public static void quit() {
		synchronized (Mouse.class) {
			instance = null;
		}
	}

	public static void loop() {
		synchronized (Mouse.class) {
			pressedButton = pendingPressedButton;
			lastMouseX = currentMouseX;
			lastMouseY = currentMouseY;
			clickButton = pendingClickButton;
			clickX = pendingClickX;
			idleLoops++;
			clickY = pendingClickY;
			clickTime = pendingClickTime;
			pendingClickButton = 0;
		}
	}

	public static int getIdleLoops() {
		return idleLoops;
	}

	public static void setIdleLoops(int value) {
		idleLoops = value;
	}

	/**
	 * Called by the Android touch controller when a finger goes down.
	 * button 1 is a left click, button 2 a right click (the client's clickButton
	 * values); the overlay hook receives the desktop convention 1 or 3.
	 */
	public static void touchDown(int x, int y, int button) {
		synchronized (Mouse.class) {
			idleLoops = 0;
			currentMouseX = x;
			currentMouseY = y;
			if (button == 1 && MiniMap.isOverCompass(x, y) && LiteHooks.compassClicked()) {
				return;
			}
			if (LiteHooks.mousePressed(x, y, button == 1 ? 1 : 3)) {
				return;
			}
			pendingClickX = x;
			pendingClickY = y;
			pendingClickTime = MonotonicClock.currentTimeMillis();
			pendingClickButton = button == 1 ? 1 : 2;
			pendingPressedButton = button == 1 ? 1 : 2;
		}
	}

	/** Called by the Android touch controller when the finger lifts. */
	public static void touchUp(int x, int y) {
		synchronized (Mouse.class) {
			idleLoops = 0;
			currentMouseX = x;
			currentMouseY = y;
			pendingPressedButton = 0;
		}
	}

	/** Called by the Android touch controller for pointer movement. */
	public static void touchMove(int x, int y) {
		synchronized (Mouse.class) {
			idleLoops = 0;
			currentMouseX = x;
			currentMouseY = y;
		}
	}

	public static void cancelPress() {
		synchronized (Mouse.class) {
			pendingPressedButton = 0;
			pendingClickButton = 0;
		}
	}
}
