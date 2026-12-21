package rt4;

/**
 * 2009Lite Android mouse wheel replacement. A physical mouse is optional;
 * pinch zoom feeds Camera directly in Phase 2.
 */
public class MouseWheel {

	public static int wheelRotation = 0;
	public static boolean wheelConsumed = false;
	public static final int MAX_PENDING = 12;

	public static void addRotation(int rotation) {
		if (rotation != 0) {
			wheelRotation = MathUtils.clamp(-MAX_PENDING, MAX_PENDING, wheelRotation + rotation);
		}
	}

	public static MouseWheel create() {
		return new MouseWheel();
	}

	public int getRotation() {
		return 0;
	}

	public void stop(Object component) {
	}

	public void start(Object component) {
	}
}
