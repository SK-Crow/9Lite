package rt4;

import java.util.Arrays;

/**
 * 2009Lite Android keyboard queue. Touch keyboard and hardware key events are
 * pushed into the same queues the client's key loop reads.
 */
public final class Keyboard {

	public static final int KEY_SHIFT = 81;
	public static final int KEY_CTRL = 82;
	public static final int KEY_ENTER = 84;
	public static final int KEY_BACK_SPACE = 85;
	public static final int KEY_ALT = 86;
	public static final int KEY_LEFT = 96;
	public static final int KEY_RIGHT = 97;
	public static final int KEY_UP = 98;
	public static final int KEY_DOWN = 99;

	public static final int[] eventQueue = new int[128];
	public static final int[] CODE_MAP = new int[521];
	public static final int[] typedCodeQueue = new int[128];
	public static final int[] typedCharQueue = new int[128];
	public static final boolean[] pressedKeys = new boolean[112];

	public static int eventQueueWriterIndex = 0;
	public static int eventQueueReaderIndex = 0;
	public static int typedQueueWriterIndex = 0;
	public static int typedQueueReaderIndex = 0;
	public static Keyboard instance = new Keyboard();
	public static volatile int idleLoops = 0;
	public static int prevTypedQueueWriterIndex = 0;
	public static int keyCode;
	public static int keyChar;

	static {
		Arrays.fill(CODE_MAP, -1);
	}

	private Keyboard() {
	}

	public static void stop(Object component) {
		eventQueueWriterIndex = -1;
	}

	public static void start(Object component) {
	}

	public static void quit() {
		synchronized (Keyboard.class) {
			instance = null;
		}
	}

	public static void init() {
	}

	public static boolean getKey(int key) {
		if (key < 0 || key >= CODE_MAP.length || CODE_MAP[key] < 0) {
			return false;
		}
		return pressedKeys[CODE_MAP[key]];
	}

	public static void loop() {
		synchronized (Keyboard.class) {
			typedQueueReaderIndex = prevTypedQueueWriterIndex;
			idleLoops++;
			if (eventQueueWriterIndex < 0) {
				for (int key = 0; key < pressedKeys.length; key++) {
					pressedKeys[key] = false;
				}
				eventQueueWriterIndex = eventQueueReaderIndex;
			} else {
				while (eventQueueWriterIndex != eventQueueReaderIndex) {
					int key = eventQueue[eventQueueReaderIndex];
					eventQueueReaderIndex = eventQueueReaderIndex + 1 & 0x7F;
					if (key >= 0) {
						if (key < pressedKeys.length) {
							pressedKeys[key] = true;
						}
					} else {
						int released = ~key;
						if (released >= 0 && released < pressedKeys.length) {
							pressedKeys[released] = false;
						}
					}
				}
			}
			prevTypedQueueWriterIndex = typedQueueWriterIndex;
		}
	}

	public static boolean nextKey() {
		synchronized (Keyboard.class) {
			if (prevTypedQueueWriterIndex == typedQueueReaderIndex) {
				return false;
			}
			keyCode = typedCodeQueue[typedQueueReaderIndex];
			keyChar = typedCharQueue[typedQueueReaderIndex];
			typedQueueReaderIndex = typedQueueReaderIndex + 1 & 0x7F;
			return true;
		}
	}

	public static int getIdleLoops() {
		return idleLoops;
	}

	/** Android key press mapped to the client's internal key code. */
	public static void androidKeyDown(int code) {
		synchronized (Keyboard.class) {
			idleLoops = 0;
			if (code < 0) {
				return;
			}
			if (eventQueueWriterIndex >= 0) {
				eventQueue[eventQueueWriterIndex] = code;
				eventQueueWriterIndex = eventQueueWriterIndex + 1 & 0x7F;
				if (eventQueueWriterIndex == eventQueueReaderIndex) {
					eventQueueWriterIndex = -1;
				}
			}
			int index = typedQueueWriterIndex + 1 & 0x7F;
			if (index != typedQueueReaderIndex) {
				typedCodeQueue[typedQueueWriterIndex] = code;
				typedCharQueue[typedQueueWriterIndex] = -1;
				typedQueueWriterIndex = index;
			}
		}
	}

	/** Android typed character (letters, numbers, symbols). */
	public static void androidKeyTyped(int c) {
		synchronized (Keyboard.class) {
			idleLoops = 0;
			int index = typedQueueWriterIndex + 1 & 0x7F;
			if (index != typedQueueReaderIndex) {
				typedCodeQueue[typedQueueWriterIndex] = -1;
				typedCharQueue[typedQueueWriterIndex] = c;
				typedQueueWriterIndex = index;
			}
		}
	}

	public static void androidKeyUp(int code) {
		synchronized (Keyboard.class) {
			if (code < 0 || eventQueueWriterIndex < 0) {
				return;
			}
			eventQueue[eventQueueWriterIndex] = ~code;
			eventQueueWriterIndex = eventQueueWriterIndex + 1 & 0x7F;
			if (eventQueueWriterIndex == eventQueueReaderIndex) {
				eventQueueWriterIndex = -1;
			}
		}
	}

	public static boolean androidTypedPending() {
		return prevTypedQueueWriterIndex != typedQueueReaderIndex || typedQueueWriterIndex != typedQueueReaderIndex;
	}
}
