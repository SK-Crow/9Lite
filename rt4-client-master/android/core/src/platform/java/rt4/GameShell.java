package rt4;

/**
 * 2009Lite Android game shell.
 *
 * <p>Same fixed-timestep loop as the desktop GameShell, without AWT: the host
 * view provides the surface size and receives each rendered software frame.</p>
 */
public abstract class GameShell implements Runnable {

	public static final long[] logicTimes = new long[32];
	public static final long[] redrawTimes = new long[32];

	public static SignLink signLink;
	public static SignLink signLink2;

	/** Desktop host window; always null on Android. */
	public static Object frame;
	/** Desktop fullscreen frame; always null on Android. */
	public static Object fullScreenFrame;
	/** The app FrameHost (GameView). */
	public static Object canvas;

	public static volatile boolean focusIn = true;
	public static volatile boolean fullRedraw = true;

	public static int canvasWidth;
	public static int canvasHeight;
	public static int leftMargin = 0;
	public static int topMargin = 0;
	public static int frameWidth;
	public static int frameHeight;

	public static boolean focus;
	public static volatile boolean replaceCanvas = false;
	public static volatile long lastCanvasReplace = 0L;
	public static GameShell instance = null;
	public static boolean shutdown = false;
	public static int logicTimePointer;
	public static int clientBuild;
	public static boolean isJava5OrLater = true;
	public static int minimumDelay = 1;

	public static double VARIABLE_RENDER_RATE = 20.0d;
	public static long VARIABLE_RENDER_RATE_NS = (long) (VARIABLE_RENDER_RATE * 1_000_000.0d);

	public static final double FIXED_UPDATE_RATE = 20.0d;
	public static final long FIXED_UPDATE_RATE_NS = (long) (FIXED_UPDATE_RATE * 1_000_000.0d);

	public static final boolean BOT_HEADLESS = false;

	public static Thread thread;
	public static long killTime = 0L;
	public static boolean openWindowJavaScript;
	public static int instances = 0;
	public static Timer timer;
	public static int logicCycles;
	public static int redrawTimePointer;
	public static int partialRedraws = 500;
	public static double framesPerSecond = 0.0d;
	public static int maxMemory = 64;

	public static double canvasScale = 1.0d;
	public static double subpixelX = 0.5d;
	public static double subpixelY = 0.5d;

	public static long updateDelta = 0L;
	public static long renderDelta = 0L;

	private static volatile FrameHost host;
	private boolean error = false;

	private long lastFpsUpdate = 0L;
	private final double[] lastFps = new double[5];
	private int lastFpsIndex = 0;

	public static void attachHost(FrameHost host, int width, int height) {
		GameShell.host = host;
		canvas = host;
		frameWidth = width;
		frameHeight = height;
		canvasWidth = width;
		canvasHeight = height;
	}

	public static FrameHost getHost() {
		return host;
	}

	public static void providesignlink(SignLink signLink) {
		GameShell.signLink = signLink;
		signLink2 = signLink;
	}

	public static void getMaxMemory() {
		maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1048576L) + 1;
	}

	public static void flush(SignLink signLink, Object source) {
	}

	public static void resetTimer() {
		if (timer != null) {
			timer.reset();
		}
		int i;
		for (i = 0; i < 32; i++) {
			redrawTimes[i] = 0L;
		}
		for (i = 0; i < 32; i++) {
			logicTimes[i] = 0L;
		}
		logicCycles = 0;
	}

	public static void setFpsTarget(int fps) {
		if (fps <= 0) {
			VARIABLE_RENDER_RATE = 0.0d;
			VARIABLE_RENDER_RATE_NS = 0L;
			return;
		}
		VARIABLE_RENDER_RATE = 1000.0d / (double) fps;
		VARIABLE_RENDER_RATE_NS = (int) (VARIABLE_RENDER_RATE * 1_000_000.0d);
	}

	public static void applyFpsConfig() {
		int monitor = 60;
		int target = 0;
		String clientFps = System.getProperty("clientFps");
		if (clientFps != null) {
			target = Integer.parseInt(clientFps);
		}
		if (target == 0) {
			target = !focusIn && GlobalConfig.FPS_LIMIT_UNFOCUSED > 0
					? GlobalConfig.FPS_LIMIT_UNFOCUSED : GlobalConfig.FPS_LIMIT;
		}
		if (target == 0) {
			target = monitor;
		}
		setFpsTarget(target);
		GlRenderer.setSwapInterval(GlobalConfig.VSYNC ? 1 : 0);
		System.out.println("FPS: " + (target < 0 ? "uncapped" : target + " fps target") + ", monitor " + monitor + " Hz, vsync " + (GlobalConfig.VSYNC ? "on" : "off"));
	}

	public static void updateCanvasSize() {
		int previousCanvasWidth = canvasWidth;
		int previousCanvasHeight = canvasHeight;
		FrameHost currentHost = host;
		if (currentHost != null) {
			frameWidth = currentHost.getHostWidth();
			frameHeight = currentHost.getHostHeight();
		}
		// GameView scales/letterboxes the framebuffer on screen, so the canvas
		// always starts at the raster origin.
		leftMargin = 0;
		topMargin = 0;
		if (DisplayMode.getWindowMode() >= 2) {
			int scale = GlobalConfig.RENDER_SCALE;
			if (scale < 50 || scale > 100) {
				scale = 100;
			}
			canvasWidth = Math.max(1, frameWidth * scale / 100);
			canvasHeight = Math.max(1, frameHeight * scale / 100);
		} else {
			canvasHeight = 503;
			canvasWidth = 765;
		}
		GlRenderer.setCanvasSize(canvasWidth, canvasHeight);
		if (currentHost != null) {
			currentHost.onCanvasResized(canvasWidth, canvasHeight);
		}
		if (!GlRenderer.enabled && canvas != null
				&& (SoftwareRaster.width != canvasWidth || SoftwareRaster.height != canvasHeight
				|| canvasWidth != previousCanvasWidth || canvasHeight != previousCanvasHeight)) {
			SoftwareRaster.frameBuffer = FrameBuffer.create(canvasHeight, canvasWidth, canvas);
			SoftwareRaster.clear();
		}
		System.out.println("Canvas: host " + frameWidth + "x" + frameHeight + ", canvas "
				+ canvasWidth + "x" + canvasHeight + ", mode " + DisplayMode.getWindowMode() + ", raster "
				+ SoftwareRaster.width + "x" + SoftwareRaster.height + ", SD, renderScale "
				+ GlobalConfig.RENDER_SCALE + "%");
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.layoutTopLevel(true);
		}
	}

	public static void paintFrameLetterbox() {
	}

	public static void pollHostSize() {
		FrameHost currentHost = host;
		if (currentHost == null) {
			return;
		}
		int w = currentHost.getHostWidth();
		int h = currentHost.getHostHeight();
		if (w != frameWidth || h != frameHeight) {
			updateCanvasSize();
			DisplayMode.canvasReplaceTime = MonotonicClock.currentTimeMillis() + 500L;
		}
	}

	public static void centerInitialWindow(int width, int height) {
	}

	public static void drawSoftwareFrameBuffer(boolean fullRedraw) {
		if (client.gameState != 0 && SoftwareRaster.frameBuffer != null) {
			presentSoftwareFrameBuffer();
			for (int h = 0; h < InterfaceList.rectangles; h++) {
				InterfaceList.rectangleRedraw[h] = false;
			}
		}
	}

	public static void presentSoftwareFrameBuffer() {
		FrameHost currentHost = host;
		if (currentHost != null && SoftwareRaster.frameBuffer != null) {
			SoftwareRaster.frameBuffer.present(currentHost);
		}
	}

	public static void setCursor(SoftwareSprite sprite, int hotX, int hotY) {
	}

	public String getParameter(String name) {
		return null;
	}

	protected final boolean isHostnameValid() {
		return true;
	}

	private void mainLoopWrapper() {
		synchronized (this) {
			focus = focusIn;
		}
		this.mainLoop();
	}

	private void mainRedrawWrapper() {
		long now = System.currentTimeMillis();
		if (now - lastFpsUpdate > 1000L) {
			if (renderDelta > 0L) {
				lastFps[lastFpsIndex++] = 1_000_000_000.0d / (double) renderDelta;
			}
			double total = 0.0d;
			for (int i = 0; i < lastFps.length; ++i) {
				total += lastFps[i];
			}
			if (lastFpsIndex >= 5) {
				lastFpsIndex = 0;
			}
			framesPerSecond = Math.ceil(total / 5.0d);
			lastFpsUpdate = now;
		}
		this.mainRedraw();
	}

	public static void error(String error) {
		System.out.println("error_game_" + error);
		LiteHooks.fatalError(error);
	}

	protected final void startApplication(int cacheId, String cacheSubDir) {
		try {
			leftMargin = 0;
			clientBuild = 530;
			frameWidth = 1024;
			frameHeight = 768;
			canvasWidth = frameWidth;
			canvasHeight = frameHeight;
			topMargin = 0;
			instance = this;
			applyFpsConfig();
			signLink2 = signLink = new SignLink(null, cacheId, cacheSubDir, 28);
			PrivilegedRequest request = signLink.startThread(1, this);
			while (request.status == 0) {
				ThreadUtils.sleep(10L);
			}
			thread = (Thread) request.result;
		} catch (Exception ex) {
			TracingException.report(null, ex);
		}
	}

	protected final void startApplet(int cacheId) {
		startApplication(cacheId, "runescape");
	}

	private synchronized void addCanvas() {
		canvas = host;
		focusIn = true;
		fullRedraw = true;
		focus = true;
		replaceCanvas = false;
		lastCanvasReplace = MonotonicClock.currentTimeMillis();
	}

	private void shutdown(boolean clean) {
		synchronized (this) {
			if (shutdown) {
				return;
			}
			shutdown = true;
		}
		try {
			this.mainQuit();
		} catch (Exception ex) {
		}
		if (signLink != null) {
			try {
				signLink.stop();
			} catch (Exception ex) {
			}
		}
		this.reset();
		System.out.println("Shutdown complete - clean:" + clean);
	}

	public void mainInputLoop() {
		LiteHooks.frame();
		DisplayMode.applyResizableSd();
		boolean cameraChanged = false;
		if (Keyboard.pressedKeys[Keyboard.KEY_UP] || Keyboard.pressedKeys[Keyboard.KEY_DOWN] || Keyboard.pressedKeys[Keyboard.KEY_LEFT] || Keyboard.pressedKeys[Keyboard.KEY_RIGHT]) {
			double vertical = calcRenderDelta(18.0d);
			if (Keyboard.pressedKeys[Keyboard.KEY_UP]) {
				Camera.pitchTarget += vertical;
			} else if (Keyboard.pressedKeys[Keyboard.KEY_DOWN]) {
				Camera.pitchTarget -= vertical;
			}
			double horizontal = calcRenderDelta(24.0d);
			if (Keyboard.pressedKeys[Keyboard.KEY_LEFT]) {
				Camera.yawTarget -= horizontal;
			} else if (Keyboard.pressedKeys[Keyboard.KEY_RIGHT]) {
				Camera.yawTarget += horizontal;
			}
			cameraChanged = true;
		}
		if (Camera.applyMouseDrag()) {
			cameraChanged = true;
		}
		Camera.updateZoom();
		if (cameraChanged) {
			Camera.clampCameraAngle();
		}
	}

	@Override
	public final void run() {
		try {
			isJava5OrLater = true;
			getMaxMemory();
			this.addCanvas();
			SoftwareRaster.frameBuffer = FrameBuffer.create(canvasHeight, canvasWidth, canvas);
			this.mainInit();
			timer = Timer.create();
			long lastUpdateTime = 0L;
			long lastDrawTime = 0L;
			while (killTime == 0L) {
				if (GameShell.killTime > MonotonicClock.currentTimeMillis()) {
					break;
				}
				long currentTime = System.nanoTime();
				updateDelta = currentTime - lastUpdateTime;
				renderDelta = currentTime - lastDrawTime;
				long nextUpdate = Math.min(FIXED_UPDATE_RATE_NS - updateDelta, VARIABLE_RENDER_RATE_NS - renderDelta);
				nextUpdate /= 1_000_000L;
				if (nextUpdate > 0L) {
					ThreadUtils.sleep(nextUpdate);
				}
				if (updateDelta >= FIXED_UPDATE_RATE_NS) {
					logicCycles = timer.count(minimumDelay, (int) FIXED_UPDATE_RATE);
					for (int cycle = 0; cycle < logicCycles; ++cycle) {
						this.mainLoopWrapper();
					}
					lastUpdateTime = currentTime;
					flush(signLink, canvas);
				}
				if (renderDelta >= VARIABLE_RENDER_RATE_NS) {
					this.mainInputLoop();
					FrameHost currentHost = host;
					if (currentHost == null || !currentHost.isRenderPaused()) {
						this.mainRedrawWrapper();
					}
					lastDrawTime = currentTime;
					Thread.yield();
				}
			}
		} catch (Exception ex) {
			TracingException.report(null, ex);
			error("crash");
		}
		shutdown(true);
	}

	public double calcUpdateDelta(double value) {
		return value / 1_000_000_000.0d * (double) updateDelta * value;
	}

	public double calcRenderDelta(double value) {
		return value / 1_000_000_000.0d * (double) renderDelta * value;
	}

	public final void stop() {
		if (instance == this && !shutdown) {
			killTime = MonotonicClock.currentTimeMillis() + 4000L;
		}
	}

	public final void destroy() {
		if (instance == this && !shutdown) {
			killTime = MonotonicClock.currentTimeMillis();
			signLink2 = null;
			shutdown(false);
		}
	}

	public final void start() {
		if (instance == this && !shutdown) {
			killTime = 0L;
		}
	}

	protected abstract void mainLoop();

	protected abstract void mainQuit();

	protected abstract void reset();

	protected abstract void mainRedraw();

	protected abstract void mainInit();

	public abstract void init();
}
