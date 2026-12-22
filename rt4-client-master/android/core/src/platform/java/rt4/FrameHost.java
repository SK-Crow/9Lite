package rt4;

/**
 * Android host view for the software frame buffer.
 *
 * <p>Implemented by the app's GameView (a SurfaceView). GameShell calls
 * {@link #presentFrame} from the game thread after each rendered frame.</p>
 */
public interface FrameHost {
	int getHostWidth();

	int getHostHeight();

	void onCanvasResized(int width, int height);

	void presentFrame(int[] pixels, int width, int height);

	/** True while the app is backgrounded: skip software render frames, keep game logic. */
	default boolean isRenderPaused() {
		return false;
	}
}
