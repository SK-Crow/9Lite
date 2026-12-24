package rt4;

import com.jogamp.opengl.GLException;
import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

import java.applet.Applet;
import java.applet.AppletContext;
import java.awt.*;
import java.awt.event.*;
import java.lang.reflect.Method;
import java.net.URL;

@OriginalClass("client!rc")
public abstract class GameShell extends Applet implements Runnable, FocusListener, WindowListener {

	@OriginalMember(owner = "client!sh", name = "l", descriptor = "[J")
	public static final long[] logicTimes = new long[32];

	@OriginalMember(owner = "client!ah", name = "k", descriptor = "[J")
	public static final long[] redrawTimes = new long[32];

	@OriginalMember(owner = "client!fk", name = "l", descriptor = "Lsignlink!ll;")
	public static SignLink signLink;

	@OriginalMember(owner = "client!d", name = "Y", descriptor = "Ljava/awt/Frame;")
	public static Frame frame;

	@OriginalMember(owner = "client!t", name = "m", descriptor = "Z")
	public static volatile boolean focusIn = true;

	@OriginalMember(owner = "client!fh", name = "P", descriptor = "Z")
	public static volatile boolean fullRedraw = true;

	@OriginalMember(owner = "client!md", name = "L", descriptor = "Ljava/awt/Canvas;")
	public static Canvas canvas;

	@OriginalMember(owner = "client!fh", name = "Y", descriptor = "Ljava/awt/Frame;")
	public static Frame fullScreenFrame;

	@OriginalMember(owner = "client!dl", name = "d", descriptor = "I")
	public static int canvasWidth;

	@OriginalMember(owner = "client!uj", name = "B", descriptor = "I")
	public static int canvasHeight;

	@OriginalMember(owner = "client!lf", name = "f", descriptor = "I")
	public static int leftMargin = 0;

	@OriginalMember(owner = "client!od", name = "e", descriptor = "I")
	public static int topMargin = 0;

	@OriginalMember(owner = "client!ca", name = "ab", descriptor = "Z")
	public static boolean focus;

	@OriginalMember(owner = "client!cl", name = "bb", descriptor = "Z")
	public static volatile boolean replaceCanvas = false;

	@OriginalMember(owner = "client!tk", name = "c", descriptor = "J")
	public static volatile long lastCanvasReplace = 0L;

	@OriginalMember(owner = "client!sj", name = "F", descriptor = "Lclient!rc;")
	public static GameShell instance = null;

	@OriginalMember(owner = "client!eh", name = "a", descriptor = "Z")
	public static boolean shutdown = false;

	@OriginalMember(owner = "client!ve", name = "F", descriptor = "I")
	public static int logicTimePointer;

	@OriginalMember(owner = "client!jh", name = "c", descriptor = "I")
	public static int frameHeight;

	@OriginalMember(owner = "client!kd", name = "pb", descriptor = "I")
	public static int clientBuild;

	@OriginalMember(owner = "client!fl", name = "U", descriptor = "I")
	public static int frameWidth;

	@OriginalMember(owner = "client!tc", name = "f", descriptor = "Z")
	public static boolean isJava5OrLater = false;

	@OriginalMember(owner = "client!sf", name = "d", descriptor = "I")
	public static int minimumDelay = 1;

	@OriginalMember(owner = "client!ba", name = "B", descriptor = "I")
	public static double VARIABLE_RENDER_RATE = 20.0d;
	public static long VARIABLE_RENDER_RATE_NS = (long) (VARIABLE_RENDER_RATE * 1_000_000.0d);

	public static final double FIXED_UPDATE_RATE = 20.0d;
	public static final long FIXED_UPDATE_RATE_NS = (long) (FIXED_UPDATE_RATE * 1_000_000.0d);

	// The last monitor refresh rate that could actually be read, 0 until then.
	// applyFpsConfig falls back to it when the device is not available yet.
	private static volatile int lastMonitorRate = 0;

	/**
	 * 9Lite: {@code -D9lite.botHeadless=true} runs this client with no window at
	 * all - no frame, no display, an offscreen canvas. It is the mode the
	 * BigBeefDick bot process uses (docs/BIGBEEFDICK_PLAN.md). The game loop,
	 * rendering, interfaces, input queues and packets are the same as a windowed
	 * client; only the frame and the peer are missing.
	 */
	public static final boolean BOT_HEADLESS = Boolean.getBoolean("9lite.botHeadless");

	// -D9lite.botShot=<file> writes the offscreen frame every few seconds, so a
	// headless run can be checked by looking at what it drew: there is no window
	// to screenshot.
	private static final String BOT_SHOT = System.getProperty("9lite.botShot");
	private static long lastBotShot = 0L;

	@OriginalMember(owner = "client!cm", name = "b", descriptor = "Ljava/lang/Thread;")
	public static Thread thread;

	@OriginalMember(owner = "client!fl", name = "w", descriptor = "J")
	public static long killTime = 0L;

	@OriginalMember(owner = "client!da", name = "M", descriptor = "Z")
	public static boolean openWindowJavaScript;

	@OriginalMember(owner = "client!fi", name = "l", descriptor = "I")
	public static int instances = 0;

	@OriginalMember(owner = "client!qe", name = "v", descriptor = "Lclient!s;")
	public static Timer timer;

	@OriginalMember(owner = "client!sg", name = "p", descriptor = "I")
	public static int logicCycles;

	@OriginalMember(owner = "client!ii", name = "i", descriptor = "I")
	public static int redrawTimePointer;

	@OriginalMember(owner = "client!ol", name = "fb", descriptor = "I")
	public static int partialRedraws = 500;

	@OriginalMember(owner = "client!tk", name = "v", descriptor = "I")
	public static double framesPerSecond = 0;

	@OriginalMember(owner = "client!te", name = "C", descriptor = "I")
	public static int maxMemory = 64;
	@OriginalMember(owner = "client!fh", name = "cb", descriptor = "Lsignlink!ll;")
	public static SignLink signLink2;

	@OriginalMember(owner = "client!rc", name = "b", descriptor = "Z")
	private boolean error = false;

	public static double canvasScale = 1.0d;

	public static double subpixelX = 0.5d;

	public static double subpixelY = 0.5d;

	public static long updateDelta = 0;

	public static long renderDelta = 0;

	@OriginalMember(owner = "client!rc", name = "providesignlink", descriptor = "(Lsignlink!ll;)V")
	public static void providesignlink(@OriginalArg(0) SignLink signLink) {
		GameShell.signLink = signLink;
		signLink2 = signLink;
	}

	@OriginalMember(owner = "client!sd", name = "e", descriptor = "(I)V")
	public static void getMaxMemory() {
		maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1048576L) + 1;
	}

	@OriginalMember(owner = "client!la", name = "a", descriptor = "(Lsignlink!ll;Ljava/lang/Object;I)V")
	public static void flush(@OriginalArg(0) SignLink signLink, @OriginalArg(1) Object source) {
		if (signLink.eventQueue == null) {
			return;
		}

		for (@Pc(19) int i = 0; i < 50 && signLink.eventQueue.peekEvent() != null; i++) {
			ThreadUtils.sleep(1L);
		}
		if (source != null) {
			signLink.eventQueue.postEvent(new ActionEvent(source, 1001, "dummy"));
		}
	}

	@OriginalMember(owner = "client!ta", name = "a", descriptor = "(Z)V")
	public static void resetTimer() {
		timer.reset();
		@Pc(10) int i;
		for (i = 0; i < 32; i++) {
			redrawTimes[i] = 0L;
		}
		for (i = 0; i < 32; i++) {
			logicTimes[i] = 0L;
		}
		logicCycles = 0;
	}

	@OriginalMember(owner = "client!ja", name = "a", descriptor = "(II)V")
	public static void setFpsTarget(@OriginalArg(0) int fps) {
		if (fps <= 0) {
			// Uncapped: the render branch runs on every loop iteration.
			VARIABLE_RENDER_RATE = 0.0d;
			VARIABLE_RENDER_RATE_NS = 0L;
			return;
		}
		VARIABLE_RENDER_RATE = 1000.0d / (double) fps;
		VARIABLE_RENDER_RATE_NS = (int) (VARIABLE_RENDER_RATE * 1_000_000.0d);
	}

	/**
	 * Applies GlobalConfig.FPS_LIMIT and GlobalConfig.VSYNC. Called once from the
	 * client after config.json is read, which is also after the frame exists, so
	 * the monitor refresh rate can be queried for the default cap.
	 */
	public static void applyFpsConfig() {
		// 9Lite: the GPU plugin re-applies this from a settings panel, which can
		// happen before the shell has given the canvas a peer - the device is
		// then null and the rate unreadable. Keeping the last rate that was read
		// stops that call from dropping a 144 Hz panel to an assumed 60.
		@Pc(1) int monitor = lastMonitorRate;
		try {
			// 9Lite: AWT answers 60 Hz for every XWayland screen; MonitorRate reads the
			// compositor's mode list from xrandr there, and leaves other systems to AWT.
			@Pc(2) int rate = MonitorRate.resolve(getCurrentDevice().getDisplayMode().getRefreshRate());
			if (rate > 0 && rate != java.awt.DisplayMode.REFRESH_RATE_UNKNOWN) {
				monitor = lastMonitorRate = rate;
			}
		} catch (@Pc(3) Throwable ex) {
		}
		if (monitor == java.awt.DisplayMode.REFRESH_RATE_UNKNOWN || monitor <= 0) {
			monitor = 60;
		}
		@Pc(4) int target = 0;
		@Pc(5) String clientFps = System.getProperty("clientFps");
		if (clientFps != null) {
			target = Integer.parseInt(clientFps);
		}
		if (target == 0) {
			// 9Lite: the FPS Control plugin sets FPS_LIMIT_UNFOCUSED when
			// the window loses focus; the focused limit stays in FPS_LIMIT.
			target = !focusIn && GlobalConfig.FPS_LIMIT_UNFOCUSED > 0
				? GlobalConfig.FPS_LIMIT_UNFOCUSED : GlobalConfig.FPS_LIMIT;
		}
		if (target == 0) {
			target = monitor;
		}
		setFpsTarget(target);
		GlRenderer.setSwapInterval(GlobalConfig.VSYNC ? 1 : 0);
		System.out.println("FPS: " + (target < 0 ? "uncapped" : target + " fps target") + ", monitor " + monitor + " Hz (" + MonitorRate.source() + "), vsync " + (GlobalConfig.VSYNC ? "on" : "off"));
	}

	@OriginalMember(owner = "client!qh", name = "a", descriptor = "(Z)V")
	public static void updateCanvasSize() {
		@Pc(8) Container container;
		// 9Lite: kept so the software raster below can tell whether this call really
		// changed the canvas size.
		int previousCanvasWidth = canvasWidth;
		int previousCanvasHeight = canvasHeight;
		if (fullScreenFrame != null) {
			container = fullScreenFrame;
		} else if (frame == null) {
			container = signLink.applet;
		} else {
			container = frame;
		}
		if (BOT_HEADLESS) {
			// There is no container to measure. The bot renders at the fixed SD
			// frame unless it was told another size.
			frameWidth = Integer.getInteger("9lite.botWidth", 765);
			frameHeight = Integer.getInteger("9lite.botHeight", 503);
		} else {
			frameWidth = container.getSize().width;
			frameHeight = container.getSize().height;
		}
		@Pc(35) Insets insets;
		if (container != null && container == frame) {
			insets = frame.getInsets();
			frameHeight -= insets.bottom + insets.top;
			frameWidth -= insets.right + insets.left;
		}
		if (DisplayMode.getWindowMode() >= 2) {
			canvasWidth = frameWidth;
			leftMargin = 0;
			topMargin = 0;
			canvasHeight = frameHeight;
		} else {
			topMargin = 0;
			leftMargin = (frameWidth - 765) / 2;
			canvasHeight = 503;
			canvasWidth = 765;
		}
		if (GlRenderer.enabled) {
			GlRenderer.setCanvasSize(canvasWidth, canvasHeight);
		}
		canvas.setSize(canvasWidth, canvasHeight);
		/**
		 * 9Lite: the software raster was only ever allocated in DisplayMode.setWindowMode,
		 * so a canvas that changed size without a window-mode switch kept drawing into a
		 * framebuffer of the old size. In resizable SD that is visible as a black strip
		 * down the right of the world after logging in: the canvas and the interfaces grow
		 * to the window, the raster does not, and everything past its right edge is dropped.
		 * Recreate it here, where the canvas size is actually known to have changed. HD is
		 * handled by GlRenderer.setCanvasSize above, and the fixed frame never changes size.
		 */
		if (!GlRenderer.enabled && DisplayMode.getWindowMode() >= 2
			&& (canvasWidth != previousCanvasWidth || canvasHeight != previousCanvasHeight)) {
			SoftwareRaster.frameBuffer = FrameBuffer.create(canvasHeight, canvasWidth, canvas);
			SoftwareRaster.clear();
		}
		// One line per size change, with every number that has to agree for the world
		// to fill the window: the container the client measures, the canvas it sized,
		// the mode, and the raster it draws into. When they disagree the world is
		// letterboxed and overlays are clipped, so this is the line to ask for.
		System.out.println("Canvas: " + (BOT_HEADLESS ? "headless, no window"
			: "container " + container.getClass().getSimpleName() + " " + container.getSize().width + "x" + container.getSize().height)
			+ ", frame " + frameWidth + "x" + frameHeight + ", canvas "
			+ canvasWidth + "x" + canvasHeight + ", mode " + DisplayMode.getWindowMode() + ", raster "
			+ SoftwareRaster.width + "x" + SoftwareRaster.height + (GlRenderer.enabled ? ", HD" : ", SD"));
		if (container != null && container == frame) {
			insets = frame.getInsets();
			canvas.setLocation(insets.left + leftMargin, topMargin + insets.top);
		} else {
			canvas.setLocation(leftMargin, topMargin);
		}
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.layoutTopLevel(true);
		}
		paintFrameLetterbox();
	}

	@OriginalMember(owner = "client!l", name = "b", descriptor = "(I)V")
	public static void paintFrameLetterbox() {
		@Pc(7) int top = topMargin;
		@Pc(9) int left = leftMargin;
		@Pc(16) int bottom = frameHeight - canvasHeight - top;
		@Pc(23) int right = frameWidth - left - canvasWidth;
		if (left <= 0 && right <= 0 && top <= 0 && bottom <= 0) {
			return;
		}
		try {
			@Pc(46) Container container;
			if (fullScreenFrame != null) {
				container = fullScreenFrame;
			} else if (frame == null) {
				container = signLink.applet;
			} else {
				container = frame;
			}
			@Pc(59) int insetsTop = 0;
			@Pc(61) int insetsLeft = 0;
			if (frame == container) {
				@Pc(68) Insets insets = frame.getInsets();
				insetsLeft = insets.left;
				insetsTop = insets.top;
			}
			@Pc(77) Graphics g = container.getGraphics();
			g.setColor(Color.black);
			if (left > 0) {
				g.fillRect(insetsLeft, insetsTop, left, frameHeight);
			}
			if (top > 0) {
				g.fillRect(insetsLeft, insetsTop, frameWidth, top);
			}
			if (right > 0) {
				g.fillRect(insetsLeft + frameWidth - right, insetsTop, right, frameHeight);
			}
			if (bottom > 0) {
				g.fillRect(insetsLeft, insetsTop + frameHeight - bottom, frameWidth, bottom);
			}
		} catch (@Pc(132) Exception ex) {
		}
	}

	@OriginalMember(owner = "client!rc", name = "focusLost", descriptor = "(Ljava/awt/event/FocusEvent;)V")
	@Override
	public final void focusLost(@OriginalArg(0) FocusEvent event) {
		focusIn = false;
		if (canvas != null) {
			applyFpsConfig();
		}
	}

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(B)V")
	protected abstract void mainLoop();

	@OriginalMember(owner = "client!rc", name = "windowClosing", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowClosing(@OriginalArg(0) WindowEvent event) {
		this.destroy();
	}

	@OriginalMember(owner = "client!rc", name = "windowIconified", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowIconified(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "windowDeactivated", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowDeactivated(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "getAppletContext", descriptor = "()Ljava/applet/AppletContext;")
	@Override
	public final AppletContext getAppletContext() {
		if (frame == null) {
			return signLink == null || signLink.applet == this ? super.getAppletContext() : signLink.applet.getAppletContext();
		} else {
			return null;
		}
	}

	@OriginalMember(owner = "client!rc", name = "focusGained", descriptor = "(Ljava/awt/event/FocusEvent;)V")
	@Override
	public final void focusGained(@OriginalArg(0) FocusEvent event) {
		focusIn = true;
		fullRedraw = true;
		if (canvas != null) {
			applyFpsConfig();
		}
	}

	@OriginalMember(owner = "client!rc", name = "windowClosed", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowClosed(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "b", descriptor = "(I)Z")
	protected final boolean isHostnameValid() {
		return true;
	}

	@OriginalMember(owner = "client!rc", name = "b", descriptor = "(B)V")
	public final synchronized void addCanvas() {
		if (BOT_HEADLESS) {
			// Offscreen canvas: no parent, no peer, and getGraphics() draws into
			// an image (OffscreenCanvas).
			if (canvas != null) {
				canvas.removeFocusListener(this);
			}
			canvas = new OffscreenCanvas();
			canvas.setSize(canvasWidth, canvasHeight);
			focusIn = true;
			fullRedraw = true;
			focus = true;
			replaceCanvas = false;
			lastCanvasReplace = MonotonicClock.currentTimeMillis();
			System.out.println("Canvas: offscreen " + canvasWidth + "x" + canvasHeight + " (headless)");
			return;
		}
		if (canvas != null) {
			canvas.removeFocusListener(this);
			final Container oldParent = canvas.getParent();
			if (oldParent != null) {
				final Canvas oldCanvas = canvas;
				// 9Lite Android: removing a canvas disposes its peer, which waits on the
				// AWT event thread. Doing that from the game thread deadlocks with an event
				// being dispatched there, so hand the removal to the event thread.
				if (javax.swing.SwingUtilities.isEventDispatchThread()) {
					oldParent.remove(oldCanvas);
				} else {
					javax.swing.SwingUtilities.invokeLater(() -> oldParent.remove(oldCanvas));
				}
			}
		}
		@Pc(19) Container container;
		if (fullScreenFrame != null) {
			container = fullScreenFrame;
		} else if (frame == null) {
			container = signLink.applet;
		} else {
			container = frame;
		}
		container.setLayout(null);
		canvas = new GameCanvas(this);
		container.add(canvas);
		canvas.setSize(canvasWidth, canvasHeight);
		canvas.setVisible(true);
		if (container == frame) {
			@Pc(66) Insets insets = frame.getInsets();
			canvas.setLocation(leftMargin + insets.left, insets.top + topMargin);
		} else {
			canvas.setLocation(leftMargin, topMargin);
		}
		canvas.addFocusListener(this);
		canvas.requestFocus();
		focusIn = true;
		fullRedraw = true;
		focus = true;
		replaceCanvas = false;
		lastCanvasReplace = MonotonicClock.currentTimeMillis();
	}

	@OriginalMember(owner = "client!rc", name = "destroy", descriptor = "()V")
	@Override
	public final void destroy() {
		if (instance == this && !shutdown) {
			killTime = MonotonicClock.currentTimeMillis();
			ThreadUtils.sleep(5000L);
			signLink2 = null;
			this.shutdown(false);
		}
	}

	@OriginalMember(owner = "client!rc", name = "update", descriptor = "(Ljava/awt/Graphics;)V")
	@Override
	public final void update(@OriginalArg(0) Graphics graphics) {
		this.paint(graphics);
	}

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(Ljava/lang/String;I)V")
	protected final void error(@OriginalArg(0) String error) {
		if (this.error) {
			return;
		}
		this.error = true;
		System.out.println("error_game_" + error);
		// 9Lite: the browser would be navigated to an explanation page here. Hosted
		// in the shell there is no page, so the shell is told and can say it.
		LiteHooks.fatalError(error);
		try {
			this.getAppletContext().showDocument(new URL(this.getCodeBase(), "error_game_" + error + ".ws"), "_top");
		} catch (@Pc(47) Exception ex) {
		}
	}

	@OriginalMember(owner = "client!rc", name = "c", descriptor = "(B)V")
	protected abstract void mainQuit();

	@OriginalMember(owner = "client!rc", name = "c", descriptor = "(I)V")
	protected abstract void reset();

	@OriginalMember(owner = "client!rc", name = "getDocumentBase", descriptor = "()Ljava/net/URL;")
	@Override
	public final URL getDocumentBase() {
		if (frame == null) {
			return signLink == null || signLink.applet == this ? super.getDocumentBase() : signLink.applet.getDocumentBase();
		} else {
			return null;
		}
	}

	@OriginalMember(owner = "client!rc", name = "paint", descriptor = "(Ljava/awt/Graphics;)V")
	@Override
	public final synchronized void paint(@OriginalArg(0) Graphics graphics) {
		if (instance != this || shutdown) {
			return;
		}
		fullRedraw = true;
		if (isJava5OrLater && !GlRenderer.enabled && MonotonicClock.currentTimeMillis() - lastCanvasReplace > 1000L) {
			@Pc(29) Rectangle clipBounds = graphics.getClipBounds();
			if (clipBounds == null || clipBounds.width >= frameWidth && frameHeight <= clipBounds.height) {
				replaceCanvas = true;
			}
		}
	}

	@OriginalMember(owner = "client!rc", name = "windowDeiconified", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowDeiconified(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(IZ)V")
	private void shutdown(@OriginalArg(1) boolean clean) {
		synchronized (this) {
			if (shutdown) {
				return;
			}
			shutdown = true;
		}
		if (signLink.applet != null) {
			signLink.applet.destroy();
		}
		try {
			this.mainQuit();
		} catch (@Pc(34) Exception ex) {
		}
		if (canvas != null) {
			try {
				canvas.removeFocusListener(this);
				canvas.getParent().remove(canvas);
			} catch (@Pc(45) Exception ex) {
			}
		}
		if (signLink != null) {
			try {
				signLink.stop();
			} catch (@Pc(53) Exception ex) {
			}
		}
		this.reset();
		if (frame != null) {
			try {
				System.exit(0);
			} catch (@Pc(77) Throwable ex) {
			}
		}
		System.out.println("Shutdown complete - clean:" + clean);
	}

	@OriginalMember(owner = "client!rc", name = "windowActivated", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowActivated(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "b", descriptor = "(Z)V")
	private void mainLoopWrapper() {
		synchronized (this) {
			focus = focusIn;
		}
                setWindowTitle();
		try {
			this.mainLoop();
		} catch (GLException ex) {
			// 9Lite: an HD out-of-memory outside a scene build switches to SD
			// instead of ending the client (docs/PROGRESS.md step 857).
			if (!LoginManager.recoverFromRenderGlOutOfMemory(ex)) {
				throw ex;
			}
		}
	}

	public static GraphicsDevice getCurrentDevice() {
		// 9Lite: the shell can detach the game canvas from its frame and host
		// it inside the RuneLite-style window, leaving frame null. The canvas
		// also has no peer for the moment between leaving the frame and the
		// shell window becoming displayable, which means no graphics
		// configuration: the render loop must survive that gap.
		GraphicsConfiguration config = null;
		if (frame != null) {
			config = frame.getGraphicsConfiguration();
		} else if (canvas != null) {
			config = canvas.getGraphicsConfiguration();
		}
		if (config == null) {
			return null;
		}
		GraphicsDevice myScreen = config.getDevice();
		GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
		GraphicsDevice[] allScreens = env.getScreenDevices();
		for (int i = 0; i < allScreens.length; i++) {
			if (allScreens[i].equals(myScreen)) {
				return allScreens[i];
			}
		}
		return null;
	}

	long lastFpsUpdate = 0;
	double[] lastFps = new double[5];
	int lastFpsIndex = 0;

	/**
	 * 9Lite: {@code -D9lite.debugFps} prints one line a second with the frame times of
	 * that second. The on-screen readout only shows a five-sample average of one frame
	 * each, which cannot say whether a run was smooth or spiky; this can, and it lands
	 * in the log next to the GPU and MSAA lines (docs/PROGRESS.md step 327).
	 */
	private final double[] debugFrameMs = new double[4096];
	private int debugFrameCount;

	private void debugFpsSample() {
		if (renderDelta > 0L && debugFrameCount < debugFrameMs.length) {
			debugFrameMs[debugFrameCount++] = renderDelta / 1_000_000.0d;
		}
	}

	private void debugFpsLine() {
		if (debugFrameCount == 0) {
			return;
		}
		final double[] frames = java.util.Arrays.copyOf(debugFrameMs, debugFrameCount);
		debugFrameCount = 0;
		double total = 0.0d;
		for (int i = 0; i < frames.length; i++) {
			total += frames[i];
		}
		final double mean = total / frames.length;
		java.util.Arrays.sort(frames);
		final double p50 = frames[frames.length / 2];
		final double p99 = frames[Math.min(frames.length - 1, (int) Math.round(frames.length * 0.99d))];
		System.out.println(String.format("FPS: %.1f fps over %d frames, frame ms mean %.1f p50 %.1f p99 %.1f max %.1f",
			mean > 0.0d ? 1000.0d / mean : 0.0d, frames.length, mean, p50, p99, frames[frames.length - 1]));
	}

	/**
	 * 9Lite: test hook for the render-time fallback of step 857, so it can be
	 * checked on a GPU that has memory to spare. -D9lite.simulateGlOomDraw=&lt;n&gt;
	 * fails the next n HD frames drawn in the world (gameState 30 with the normal
	 * game frame 548 or 746 open, not the welcome screen) with the same exception
	 * text a GL_OUT_OF_MEMORY carries. Does nothing without the flag.
	 */
	private static int simulatedGlOomDrawLeft = Integer.getInteger("9lite.simulateGlOomDraw", 0);

	/**
	 * 9Lite: test hook for the display-mode switch on the 2009Scape lobby screen
	 * (docs/PROGRESS.md step 859). -D9lite.switchSdOnLobby=true switches HD to SD
	 * once, on the first frame the lobby pane 549 is drawn, with the same call the
	 * GPU fallback and the graphics options use. Does nothing without the flag.
	 */
	private static boolean simulatedSdSwitchOnLobby = Boolean.getBoolean("9lite.switchSdOnLobby");

	@OriginalMember(owner = "client!rc", name = "e", descriptor = "(I)V")
	private void mainRedrawWrapper() {
		long now = System.currentTimeMillis();
		final boolean debugFps = Boolean.getBoolean("9lite.debugFps");
		if (debugFps) {
			debugFpsSample();
		}
		if (now - lastFpsUpdate > 1000) {
			lastFps[lastFpsIndex++] = 1_000_000_000.0d / (double) renderDelta;
			double total = 0.0d;
			for (int i = 0; i < lastFps.length; ++i) {
				total += lastFps[i];
			}
			if (lastFpsIndex >= 5) {
				lastFpsIndex = 0;
			}
			framesPerSecond = Math.ceil(total / 5);
			lastFpsUpdate = now;
			if (debugFps) {
				debugFpsLine();
			}
		}

		if (partialRedraws++ > 50) {
			fullRedraw = true;
			partialRedraws -= 50;
			canvas.setSize(canvasWidth, canvasHeight);
			canvas.setVisible(true);
			GraphicsDevice device = getCurrentDevice();
			if (device != null) {
				canvasScale = device.getDefaultConfiguration().getDefaultTransform().getScaleX();
			}
			if (frame != null && fullScreenFrame == null) {
				@Pc(84) Insets insets = frame.getInsets();
				canvas.setLocation(insets.left + leftMargin, topMargin + insets.top);
			} else {
				canvas.setLocation(leftMargin, topMargin);
			}
		}
		if (simulatedSdSwitchOnLobby && GlRenderer.enabled && client.gameState == 30
				&& InterfaceList.topLevelInterface == 549) {
			simulatedSdSwitchOnLobby = false;
			System.out.println("Test: switching HD -> SD on the lobby screen " + InterfaceList.topLevelInterface);
			DisplayMode.setWindowMode(false, 0, true, DisplayMode.getWindowMode(), -1, -1);
		}
		try {
			if (GlRenderer.enabled && simulatedGlOomDrawLeft > 0 && client.gameState == 30
					&& (InterfaceList.topLevelInterface == 548 || InterfaceList.topLevelInterface == 746)) {
				simulatedGlOomDrawLeft--;
				throw new GLException("GL-Error 0x505 while uploading texture 12 of size 65536");
			}
			this.mainRedraw();
		} catch (GLException ex) {
			// 9Lite: an HD out-of-memory while drawing a frame switches to SD
			// instead of ending the client (docs/PROGRESS.md step 857).
			if (!LoginManager.recoverFromRenderGlOutOfMemory(ex)) {
				throw ex;
			}
		}
		saveBotShot();
	}

	/**
	 * 9Lite: -D9lite.botShot=&lt;file&gt; writes the offscreen frame every five
	 * seconds. A headless run has no window to screenshot, so this is how its
	 * rendering is checked (docs/PROGRESS.md step 421).
	 */
	private static void saveBotShot() {
		if (!BOT_HEADLESS || BOT_SHOT == null || !(canvas instanceof OffscreenCanvas)) {
			return;
		}
		long now = MonotonicClock.currentTimeMillis();
		if (now - lastBotShot < 5000L) {
			return;
		}
		lastBotShot = now;
		((OffscreenCanvas) canvas).save(BOT_SHOT);
		System.out.println("Headless: wrote " + BOT_SHOT + " (" + canvasWidth + "x" + canvasHeight + ")");
	}

	@OriginalMember(owner = "client!rc", name = "f", descriptor = "(I)V")
	protected abstract void mainRedraw();

	@OriginalMember(owner = "client!rc", name = "getCodeBase", descriptor = "()Ljava/net/URL;")
	@Override
	public final URL getCodeBase() {
		if (frame == null) {
			return signLink == null || signLink.applet == this ? super.getCodeBase() : signLink.applet.getCodeBase();
		} else {
			return null;
		}
	}

	public double calcUpdateDelta(double value) {
		return value / 1_000_000_000.0d * (double) updateDelta * value;
	}

	public double calcRenderDelta(double value) {
		return value / 1_000_000_000.0d * (double) renderDelta * value;
	}

	/**
	 * Temporary diagnostic for the north-walk / NPC-teleport report: prints where
	 * the client thinks the player and one NPC are, in world tiles, every few
	 * seconds. A rebuild that shifts the entities has to keep them on the same
	 * world tile - if the numbers move by 32 while the terrain does not, that is
	 * the teleport.
	 */
	private static int posLogCounter = 0;

	private static void logPositions() {
		// The input loop runs on the login screen too, where there is no local
		// player yet: this dereferenced it and killed the client with
		// "error_game_crash" about five seconds after the window opened.
		final Player self = PlayerList.self;
		if (self == null) {
			posLogCounter = 0;
			return;
		}
		if (++posLogCounter < 300) {
			return;
		}
		posLogCounter = 0;
		// xFine is in 128ths of a tile, and it is where the entity actually is:
		// movementQueue[0] is the destination the walk was queued for, which jumps
		// about with every click and said nothing about the current tile.
		@Pc(1) int selfX = self.xFine >> 7;
		@Pc(2) int selfY = self.yFine >> 7;
		String npcText = "none";
		for (int i = 0; i < NpcList.size; i++) {
			Npc npc = NpcList.npcs[NpcList.ids[i]];
			if (npc != null) {
				npcText = (Camera.originX + (npc.xFine >> 7)) + "," + (Camera.originY + (npc.yFine >> 7))
					+ " (id " + npc.type.id + ")";
				break;
			}
		}
		// yaw is what the minimap is rotated by, so a scripted walk needs it to
		// read the compass: north-up is compass + yaw == 0 (mod 2048).
		System.out.println("Pos: player world " + (Camera.originX + selfX) + "," + (Camera.originY + selfY)
			+ " scene " + selfX + "," + selfY + " origin " + Camera.originX + "," + Camera.originY
			+ " size " + SceneGraph.SIZE + " inset " + SceneGraph.TILE_OFFSET
			+ " yaw " + ((int) Camera.yawTarget & 0x7FF) + " compass " + (MiniMap.compassAngleOffset & 0x7FF)
			+ "; npc " + npcText);
		// 9Lite: the compass widget's rectangle, for a headless run that has to
		// click it without a screenshot to aim from.
		if (Boolean.getBoolean("9lite.debugCompass")) {
			System.out.println("Compass: x " + MiniMap.compassX + " y " + MiniMap.compassY
				+ " width " + MiniMap.compassWidth + " height " + MiniMap.compassHeight
				+ " live " + MiniMap.compassLive);
		}
	}

	public void mainInputLoop() {
		logPositions();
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

	@OriginalMember(owner = "client!rc", name = "run", descriptor = "()V")
	@Override
	public final void run() {
		try {
			if (SignLink.javaVendor != null) {
				@Pc(12) String javaVendor = SignLink.javaVendor.toLowerCase();
				if (javaVendor.contains("sun") || javaVendor.contains("apple")) {
					@Pc(24) String javaVersion = SignLink.javaVersion;
					if (javaVersion.equals("1.1") || javaVersion.startsWith("1.1.") || javaVersion.equals("1.2") || javaVersion.startsWith("1.2.")) {
						this.error("wrongjava");
						return;
					}
					minimumDelay = 5;
				} else if (javaVendor.contains("ibm") && (SignLink.javaVersion == null || SignLink.javaVersion.equals("1.4.2"))) {
					this.error("wrongjava");
					return;
				}
			}
			@Pc(76) int i;
			if (SignLink.javaVersion != null && SignLink.javaVersion.startsWith("1.")) {
				i = 2;
				@Pc(78) int minorVersion = 0;
				while (i < SignLink.javaVersion.length()) {
					@Pc(90) char c = SignLink.javaVersion.charAt(i);
					if (c < '0' || c > '9') {
						break;
					}
					minorVersion = minorVersion * 10 + c - '0';
					i++;
				}
				if (minorVersion >= 5) {
					isJava5OrLater = true;
				}
			}
			if (signLink.applet != null) {
				@Pc(125) Method setFocusCycleRoot = SignLink.setFocusCycleRoot;
				if (setFocusCycleRoot != null) {
					try {
						setFocusCycleRoot.invoke(signLink.applet, Boolean.TRUE);
					} catch (@Pc(142) Throwable ex) {
					}
				}
			}
			getMaxMemory();
			this.addCanvas();
			SoftwareRaster.frameBuffer = FrameBuffer.create(canvasHeight, canvasWidth, canvas);
			this.mainInit();
			timer = Timer.create();
			// 9Lite: dump the threads if the frame counter stops (see HangWatch).
			HangWatch.start();

			long lastUpdateTime = 0;
			long lastDrawTime = 0;
			long nextUpdate = 0;
			while (killTime == 0L) {
				if (GameShell.killTime > MonotonicClock.currentTimeMillis()) {
					break;
				}

				long currentTime = System.nanoTime();

				updateDelta = currentTime - lastUpdateTime;
				renderDelta = currentTime - lastDrawTime;

				nextUpdate = Math.min(FIXED_UPDATE_RATE_NS - updateDelta, VARIABLE_RENDER_RATE_NS - renderDelta);
				// Convert from ns to ms. Uncapped mode produces a negative value and
				// must not sleep at all (Thread.sleep rejects negatives).
				nextUpdate /= 1_000_000;
				if (nextUpdate > 0) {
					ThreadUtils.sleep(nextUpdate);
				}

				// Game update
				if (updateDelta >= FIXED_UPDATE_RATE_NS) {
					logicCycles = timer.count(minimumDelay, (int) FIXED_UPDATE_RATE);
					for (int cycle = 0; cycle < logicCycles; ++cycle) {
						this.mainLoopWrapper();
					}
					lastUpdateTime = currentTime;
					flush(signLink, canvas);
				}

				// Render update
				if (renderDelta >= VARIABLE_RENDER_RATE_NS) {
					this.mainInputLoop();
					this.mainRedrawWrapper();
					lastDrawTime = currentTime;
					Thread.yield();
				}
			}
		} catch (@Pc(198) Exception ex) {
			TracingException.report(null, ex);
			this.error("crash");
		}
		this.shutdown(true);
	}

	@OriginalMember(owner = "client!rc", name = "getParameter", descriptor = "(Ljava/lang/String;)Ljava/lang/String;")
	@Override
	public final String getParameter(@OriginalArg(0) String name) {
		if (frame == null) {
			return signLink == null || signLink.applet == this ? super.getParameter(name) : signLink.applet.getParameter(name);
		} else {
			return null;
		}
	}

	@OriginalMember(owner = "client!rc", name = "g", descriptor = "(I)V")
	protected abstract void mainInit();

	@OriginalMember(owner = "client!rc", name = "stop", descriptor = "()V")
	@Override
	public final void stop() {
		if (instance == this && !shutdown) {
			killTime = MonotonicClock.currentTimeMillis() + 4000L;
		}
	}

	@OriginalMember(owner = "client!rc", name = "init", descriptor = "()V")
	public abstract void init();

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(IIZILjava/lang/String;III)V")
	protected final void startApplication(@OriginalArg(0) int cacheId, @OriginalArg(4) String cacheSubDir) {
		try {
			leftMargin = 0;
			clientBuild = 530;
			frameWidth = 1024;
			frameHeight = 768;
			canvasWidth = frameWidth;
			canvasHeight = frameHeight;
			topMargin = 0;
			instance = this;
			if (BOT_HEADLESS) {
				// A headless client gets no frame: nothing may appear on the display.
				// The offscreen canvas is created in addCanvas.
				System.out.println("Headless: no window (-D9lite.botHeadless), " + frameWidth + "x" + frameHeight);
			} else {
				frame = new Frame();
				frame.setTitle("Jagex");
				frame.setResizable(true);
				frame.addWindowListener(this);
				frame.setVisible(true);
				frame.setBackground(Color.black);
				frame.toFront();
				frame.setIconImage(new javax.swing.ImageIcon(getClass().getResource("/saradomin.png")).getImage());
				@Pc(44) Insets insets = frame.getInsets();
				frame.setSize(insets.left + frameWidth + insets.right, insets.top + frameHeight + insets.bottom);
			}
                        configureTargetFPS();
			signLink2 = signLink = new SignLink(null, cacheId, cacheSubDir, 28);
			@Pc(76) PrivilegedRequest request = signLink.startThread(1, this);
			while (request.status == 0) {
				ThreadUtils.sleep(10L);
			}
			thread = (Thread) request.result;
		} catch (@Pc(91) Exception ex) {
			TracingException.report(null, ex);
		}
	}

        private void setWindowTitle() {
            String modeString = "2009Scape [Test]";
            if (GlobalJsonConfig.instance != null) {
                switch (GlobalJsonConfig.instance.ip_management) {
                    case "play.2009scape.org":
                        modeString = "2009Scape [Live]";
                        break;
                    case "test.2009scape.org":
                        modeString = "2009Scape [Test]";
                        break;
                    default:
                        modeString = "2009Scape [Local]";
                        break;
                }
            }
            if (PlayerList.self != null) {
                JagString name = PlayerList.self.username;
                if (name != null)
                    modeString += " - " + name.toString();
                else modeString += " - At Login";
            }
            if (frame != null)
                frame.setTitle(modeString);
        }

        private final void configureTargetFPS() {
            GameShell.applyFpsConfig();
        }

	@OriginalMember(owner = "client!rc", name = "windowOpened", descriptor = "(Ljava/awt/event/WindowEvent;)V")
	@Override
	public final void windowOpened(@OriginalArg(0) WindowEvent event) {
	}

	@OriginalMember(owner = "client!rc", name = "start", descriptor = "()V")
	@Override
	public final void start() {
		if (instance == this && !shutdown) {
			killTime = 0L;
		}
	}

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(BIIII)V")
	protected final void startApplet(@OriginalArg(2) int cacheId) {
		try {
			if (instance != null) {
				instances++;
				if (instances >= 3) {
					this.error("alreadyloaded");
					return;
				}
				this.getAppletContext().showDocument(this.getDocumentBase(), "_self");
				return;
			}
			instance = this;
			topMargin = 0;
			clientBuild = 1530;
			canvasWidth = 765;
			frameWidth = 765;
			leftMargin = 0;
			canvasHeight = 503;
			frameHeight = 503;
			@Pc(54) String openWindowJavaScriptStr = this.getParameter("openwinjs");
			openWindowJavaScript = openWindowJavaScriptStr != null && openWindowJavaScriptStr.equals("1");
			if (signLink == null) {
				signLink2 = signLink = new SignLink(this, cacheId, null, 0);
			}
			@Pc(86) PrivilegedRequest request = signLink.startThread(1, this);
			while (request.status == 0) {
				ThreadUtils.sleep(10L);
			}
			thread = (Thread) request.result;
		} catch (@Pc(103) Exception ex) {
			TracingException.report(null, ex);
			this.error("crash");
		}
	}

	/** 9Lite: sets the initial desktop window size and centres it. */
	public static void centerInitialWindow(@OriginalArg(0) int width, @OriginalArg(1) int height) {
		if (frame != null) {
			frame.setLocationRelativeTo(null);
			frame.setSize(width, height);
		}
	}

	/** 9Lite: measures the host container and resizes the canvas when it changed. */
	public static void pollHostSize() {
		if (fullScreenFrame != null || BOT_HEADLESS) {
			return;
		}
		@Pc(1) Container container;
		if (frame == null) {
			container = signLink == null ? null : signLink.applet;
		} else {
			container = frame;
		}
		if (container == null) {
			return;
		}
		int w = container.getSize().width;
		int h = container.getSize().height;
		if (container == frame) {
			@Pc(2) Insets insets = frame.getInsets();
			w -= insets.right + insets.left;
			h -= insets.top + insets.bottom;
		}
		if (w != frameWidth || h != frameHeight) {
			updateCanvasSize();
			DisplayMode.canvasReplaceTime = MonotonicClock.currentTimeMillis() + 500L;
		}
	}

	/** 9Lite: draws the software frame buffer to the desktop canvas. */
	public static void drawSoftwareFrameBuffer(@OriginalArg(0) boolean fullRedraw) {
		if ((client.gameState == 30 || client.gameState == 10) && Cheat.rectDebug == 0 && !fullRedraw) {
			try {
				@Pc(1) Graphics graphics = canvas.getGraphics();
				for (int h = 0; h < InterfaceList.rectangles; h++) {
					if (InterfaceList.rectangleRedraw[h]) {
						SoftwareRaster.frameBuffer.drawAt(InterfaceList.rectangleWidth[h], InterfaceList.rectangleX[h], InterfaceList.rectangleHeight[h], graphics, InterfaceList.rectangleY[h]);
						InterfaceList.rectangleRedraw[h] = false;
					}
				}
			} catch (@Pc(2) Exception ignored) {
				canvas.repaint();
			}
		} else if (client.gameState != 0) {
			try {
				@Pc(3) Graphics graphics = canvas.getGraphics();
				SoftwareRaster.frameBuffer.draw(graphics);
				for (int h = 0; h < InterfaceList.rectangles; h++) {
					InterfaceList.rectangleRedraw[h] = false;
				}
			} catch (@Pc(4) Exception ignored) {
				canvas.repaint();
			}
		}
	}

	/** 9Lite: draws the whole software frame buffer immediately. */
	public static void presentSoftwareFrameBuffer() {
		if (canvas == null || SoftwareRaster.frameBuffer == null) {
			return;
		}
		try {
			@Pc(1) Graphics graphics = canvas.getGraphics();
			if (graphics != null) {
				SoftwareRaster.frameBuffer.draw(graphics);
			}
		} catch (@Pc(2) Exception ex) {
			canvas.repaint();
		}
	}

	/** 9Lite: installs the cache cursor on the desktop canvas. */
	public static void setCursor(@OriginalArg(0) SoftwareSprite sprite, @OriginalArg(1) int hotX, @OriginalArg(2) int hotY) {
		if (sprite == null) {
			signLink.setCursor(null, -1, canvas, new Point(), -1);
		} else {
			signLink.setCursor(sprite.toFullImage(), sprite.innerWidth, canvas, new Point(hotX, hotY), sprite.innerHeight);
		}
	}
}
