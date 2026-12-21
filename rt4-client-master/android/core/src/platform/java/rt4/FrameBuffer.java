package rt4;

/**
 * 2009Lite Android software frame buffer.
 *
 * <p>Owns the ARGB pixel array the software rasteriser writes into and presents
 * it to the Android host view.</p>
 */
public class FrameBuffer {
	public int[] pixels;
	protected int height;
	protected int width;

	/**
	 * Creates a frame buffer. The shared client calls this as
	 * create(canvasHeight, canvasWidth, canvas).
	 */
	public static FrameBuffer create(int height, int width, Object component) {
		FrameBuffer frameBuffer = new FrameBuffer();
		frameBuffer.init(height, width);
		return frameBuffer;
	}

	public void init(int height, int width) {
		this.height = height;
		this.width = width;
		this.pixels = new int[width * height + 1];
		this.makeTarget();
	}

	public final void makeTarget() {
		SoftwareRaster.setSize(this.pixels, this.width, this.height);
	}

	public void present(FrameHost host) {
		if (host != null) {
			host.presentFrame(this.pixels, this.width, this.height);
		}
	}
}
