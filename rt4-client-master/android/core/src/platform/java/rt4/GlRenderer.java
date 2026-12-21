package rt4;

import com.jogamp.opengl.GL2;

/**
 * 2009Lite Android HD stub.
 *
 * <p>Android has no desktop OpenGL. This keeps the shared client compiling for
 * the SD-only phases with HD disabled. Android Phase 6 may replace it with an
 * OpenGL ES 3 renderer behind the same entry points.</p>
 */
public final class GlRenderer {
	private GlRenderer() {
	}

	public static final boolean enabled = false;

	public static float vFOV = 0.0F;
	public static float hFOV = 0.0F;
	public static int maxTextureUnits = 0;
	public static boolean bigEndian = false;
	public static boolean extTexture3dSupported = false;
	public static GL2 gl = null;
	public static boolean arbMultisampleSupported = false;
	public static int defaultTextureId = 0;
	public static int canvasHeight = 0;
	public static boolean arbVboSupported = false;
	public static boolean arbVertexProgramSupported = false;
	public static int canvasWidth = 0;
	public static boolean arbTextureCubeMapSupported = false;
	public static int animationClock = 0;
	public static boolean normalArrayEnabled = false;
	public static int requestedSamples = 0;
	public static int effectiveSamples = 0;
	public static boolean anisotropicSupported = false;
	public static int maxAnisotropy = 1;
	public static int effectiveAnisotropy = 0;
	public static String glVendor = "";
	public static String glRendererName = "";
	public static String glVersion = "";
	public static int maxSupportedSamples = 0;
	public static int leftMargin = 0;
	public static int topMargin = 0;
	public static int viewportWidth = 0;
	public static int viewportHeight = 0;
	public static String vendor = "";
	public static String renderer = "";
	public static int version = 0;

	public static void setFullscreenCamera(int nearClip, int farClip, int viewportWidth, int viewportHeight) {
	}

	public static void begin2DReplace() {
	}

	public static void resetTextureMatrix() {
	}

	public static void begin2DModulate() {
	}

	public static void setDepthBias(float distance, float bias) {
	}

	public static void requestFrameCapture() {
	}

	public static void swapBuffers() {
	}

	public static void initializePixelBuffer(int width, int height) {
	}

	public static void readPixels() {
	}

	public static void setFogEnabled(boolean enabled) {
	}

	public static void begin2DModulateAlt() {
	}

	public static void enableDepthMask() {
	}

	public static void setDepthTestEnabled(boolean enabled) {
	}

	public static void setDepthLayer(float layer) {
	}

	public static void draw() {
	}

	public static void createAndDestroyContext(Object canvas) {
	}

	public static void begin2DNoTexture() {
	}

	public static void setLightingEnabled(boolean enabled) {
	}

	public static float getDepthBias() {
		return 0.0F;
	}

	public static void clearDepthBuffer() {
	}

	public static void quit() {
	}

	public static void translateTextureMatrix(float x, float y, float z) {
	}

	public static void setupPerspectiveView(int x, int y, int width, int height, int centerX, int centerY, float pitchRotation, float yawRotation, int scaleX, int scaleY) {
	}

	public static void restoreLighting() {
	}

	public static void setTextureCombineAlphaMode(int mode) {
	}

	public static void clearColorAndDepthBuffers(int rgb) {
	}

	public static void setTextureId(int id) {
	}

	public static void disableDepthMask() {
	}

	public static float getProjectionDistance() {
		return 0.0F;
	}

	public static int resolveAnisotropy(int requested, boolean supported, int driverMax) {
		return requested;
	}

	public static boolean ownsGlContext() {
		return false;
	}

	public static void setSwapInterval(int interval) {
	}

	public static void applyAnisotropy(int target) {
	}

	public static int init(Object canvas, int numSamples) {
		return 0;
	}

	public static void setCanvasSize(int width, int height) {
		canvasWidth = width;
		canvasHeight = height;
	}

	public static void setViewportBounds(int x, int y, int width, int height) {
		leftMargin = x;
		topMargin = y;
		viewportWidth = width;
		viewportHeight = height;
	}

	public static void setupModelPreview(int centerX, int centerY, int zoom, int depthOffset, int scaleX, int scaleY) {
	}

	public static void setTextureCombineRgbMode(int mode) {
	}

	public static void resetMaterial() {
	}
}
