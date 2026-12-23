package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;
import plugin.PluginRepository;

import java.awt.*;

@OriginalClass("client!od")
public final class DisplayMode {

	@OriginalMember(owner = "client!ib", name = "i", descriptor = "[Lclient!od;")
	public static DisplayMode[] cachedDisplayModes;
	@OriginalMember(owner = "client!rc", name = "M", descriptor = "Z")
	public static boolean start_GLRenderer = false;
	@OriginalMember(owner = "client!jk", name = "y", descriptor = "Z")
	public static boolean resizable = false;
	@OriginalMember(owner = "client!hi", name = "f", descriptor = "J")
	public static long canvasReplaceTime = 0L;

	@OriginalMember(owner = "client!od", name = "j", descriptor = "I")
	public int width;

	@OriginalMember(owner = "client!od", name = "k", descriptor = "I")
	public int refreshRate;

	@OriginalMember(owner = "client!od", name = "l", descriptor = "I")
	public int height;

	@OriginalMember(owner = "client!od", name = "m", descriptor = "I")
	public int bitDepth;

	public static boolean resizableSD = false;

	private static boolean resizableSdApplied = false;

	/**
	 * Applies {@link GlobalConfig#RESIZABLE_SD} on the client thread. The shell's
	 * Graphics plugin only sets the config value, because changing DisplayMode or
	 * swapping the canvas from the Swing thread is not safe.
	 */
	public static void applyResizableSd() {
		boolean want = GlobalConfig.RESIZABLE_SD;
		if (want == resizableSdApplied) {
			return;
		}
		// Switching mode before login crashes: the texture provider and the game
		// viewport do not exist yet (the same guard RT4's own plugin uses).
		if (GameShell.canvas == null || client.gameState != 30 || InterfaceList.gameViewportComponent == null) {
			return;
		}
		// HD already draws on a canvas that fills the window, straight through GL: there
		// is no fixed 765x503 frame to grow and no software frame buffer to size, so the
		// switch has nothing to do. Replacing the canvas here was worse than useless -
		// the live GL context kept drawing into the destroyed surface, so the window
		// froze on the last frame it had (the login screen) the moment the player entered
		// the world, while the game carried on behind it. The flag is left unapplied so
		// the switch still happens if the renderer is turned off later in the session.
		if (GlRenderer.enabled) {
			return;
		}
		resizableSdApplied = want;
		resizableSD = want;
		// Straight to the five-argument switch with useHD = false. The three-argument
		// overload decides "is this an HD switch?" from getWindowMode(), which already
		// reports 2 while resizable SD is on, so it took the jump for an HD start and
		// created a GL context for a plain SD resize - the JOGL crash under Xvfb, and
		// pointless work on a real GPU too. The current mode is passed as 0 so the
		// GL-context branch below is skipped as well.
		// Resize the existing canvas in place: swapping it disposes the old Cacio peer
		// with EventQueue.invokeAndWait while the EDT is dispatching a focus event
		// that needs the AWT tree lock this thread holds, which deadlocks the client
		// on Android the moment the world becomes playable (gameState 30).
		setWindowMode(false, 0, false, 0, GameShell.frameWidth, GameShell.frameHeight);
	}

	@OriginalMember(owner = "client!c", name = "a", descriptor = "(Ljava/awt/Frame;ZLsignlink!ll;)V")
	public static void exitFullScreen(@OriginalArg(0) Frame frame, @OriginalArg(2) SignLink signLink) {
		while (true) {
			@Pc(16) PrivilegedRequest request = signLink.exitFullScreen(frame);
			while (request.status == 0) {
				ThreadUtils.sleep(10L);
			}
			if (request.status == 1) {
				frame.setVisible(false);
				frame.dispose();
				return;
			}
			ThreadUtils.sleep(100L);
		}
	}

	/** Starts the client in HD wherever it would stay in SD, for test runs. */
	private static final boolean USE_HD = Boolean.getBoolean("9lite.useHD");

	@OriginalMember(owner = "client!th", name = "a", descriptor = "(ZIIII)V")
	public static void setWindowMode(@OriginalArg(0) boolean replaceCanvas, @OriginalArg(1) int newMode, @OriginalArg(3) int width, @OriginalArg(4) int height) {
		// 9Lite: -D9lite.forceSD=true pins the client to SD. Headless runs need it:
		// the login screen's own script re-applies the account's saved display mode
		// (ScriptRunner opcode 5000-something writes Preferences.windowMode), so a
		// character last played in HD asks for HD again, and under Xvfb the JOGL GLX
		// context creation SIGSEGVs on llvmpipe before the login screen is even usable.
		if (newMode > 0 && Boolean.getBoolean("9lite.forceSD")) {
			newMode = 0;
		}
		// 9Lite: -D9lite.useHD=true asks for HD wherever the client would stay in
		// SD. It exists for test runs: the login screen's display script keeps the
		// account's saved SD mode, and there is no other way to reach HD without
		// clicking that screen.
		if (newMode == 0 && USE_HD) {
			newMode = 1;
		}
		canvasReplaceTime = 0L;
		@Pc(4) int currentMode = getWindowMode();
		if (newMode == 3 || currentMode == 3) {
			replaceCanvas = true;
		}
		@Pc(44) boolean useHD = currentMode > 0 != newMode > 0;
		if (replaceCanvas && newMode > 0 && !resizableSD) {
			useHD = true;
		}
		setWindowMode(replaceCanvas, newMode, useHD, currentMode, width, height);
	}

	@OriginalMember(owner = "client!le", name = "a", descriptor = "(I)I")
	public static int getWindowMode() {
		if (GameShell.fullScreenFrame != null) {
			return 3;
		} else if ((GlRenderer.enabled && resizable) || resizableSD) {
			return 2;
		} else if (GlRenderer.enabled && !resizable) {
			return 1;
		} else {
			return 0;
		}
	}

	@OriginalMember(owner = "client!pm", name = "a", descriptor = "(ZIZIZII)V")
	public static void setWindowMode(@OriginalArg(0) boolean replaceCanvas, @OriginalArg(1) int newMode, @OriginalArg(2) boolean useHD, @OriginalArg(3) int currentMode, @OriginalArg(5) int width, @OriginalArg(6) int height) {
		// 9Lite: an HD start that reports success and is then reverted to SD comes
		// through here as newMode 0 while the renderer is live. The caller is the only
		// thing that can explain it, so name it when asked to.
		if (Boolean.getBoolean("9lite.debugGraphics") && newMode == 0 && currentMode > 0 && GlRenderer.enabled) {
			System.out.println("Canvas: HD revert to SD requested");
			new Exception("HD revert").printStackTrace(System.out);
		}
		if (useHD) {
			GlRenderer.quit();
		}
		if (GameShell.fullScreenFrame != null && (newMode != 3 || width != Preferences.fullScreenWidth || height != Preferences.fullScreenHeight)) {
			exitFullScreen(GameShell.fullScreenFrame, GameShell.signLink);
			GameShell.fullScreenFrame = null;
		}
		if (newMode == 3 && GameShell.fullScreenFrame == null) {
			GameShell.fullScreenFrame = createFullScreenFrame(0, height, width, GameShell.signLink);
			if (GameShell.fullScreenFrame != null) {
				Preferences.fullScreenHeight = height;
				Preferences.fullScreenWidth = width;
				Preferences.write(GameShell.signLink);
			}
		}
		/**
		 * If somehow the above code block fails to produce a frame for Fullscreen then this block is a safeguard
		 * to fall back to Standard Mode.
 		 */
		if (newMode == 3 && GameShell.fullScreenFrame == null) {
			// Falling back from fullscreen: the saved mode, but never 3 again.
			setWindowMode(true, Preferences.windowMode == 3 ? 2 : Preferences.windowMode, true, currentMode, -1, -1);
			return;
		}
		@Pc(85) Container container = null;
		@Pc(109) Insets insets;
		if (GameShell.BOT_HEADLESS) {
			// 9Lite: a headless client has no window to measure; the bot keeps the
			// fixed SD size (docs/PROGRESS.md step 421).
			GameShell.frameWidth = Integer.getInteger("9lite.botWidth", 765);
			GameShell.frameHeight = Integer.getInteger("9lite.botHeight", 503);
		} else {
			if (GameShell.fullScreenFrame != null) {
				container = GameShell.fullScreenFrame;
			} else if (GameShell.frame == null) {
				container = GameShell.signLink.applet;
			} else {
				container = GameShell.frame;
			}
			GameShell.frameWidth = container.getSize().width;
			GameShell.frameHeight = container.getSize().height;
			if (GameShell.frame == container) {
				insets = GameShell.frame.getInsets();
				GameShell.frameWidth -= insets.right + insets.left;
				GameShell.frameHeight -= insets.bottom + insets.top;
			}
		}
		if (newMode >= 2 || resizableSD) {
			GameShell.canvasWidth = GameShell.frameWidth;
			GameShell.canvasHeight = GameShell.frameHeight;
			GameShell.leftMargin = 0;
			GameShell.topMargin = 0;
		} else {
			GameShell.topMargin = 0;
			GameShell.leftMargin = (GameShell.frameWidth - 765) / 2;
			GameShell.canvasWidth = 765;
			GameShell.canvasHeight = 503;
		}
		/**
		 * This code bock executes for Fullscreen mode and removes current canvas in main frame window
		 * with a new canvas for the fullscreen frame window. Else if no canvas is replaced then just makes
		 * size adjustments to current canvas.
		 */
		// 9Lite: a canvas swap is only safe when the GL renderer is going to be started
		// again on the new canvas (the HD start below) or does not exist at all (SD).
		// Swapping it out from under a live context left the window showing a still frame
		// for ever, so a plain SD-style switch while HD is running resizes in place.
		boolean swapCanvas = replaceCanvas;
		if (swapCanvas && GlRenderer.enabled && !useHD) {
			swapCanvas = false;
		}
		if (swapCanvas) {
			Keyboard.stop(GameShell.canvas);
			Mouse.stop(GameShell.canvas);
			if (client.mouseWheel != null) {
				client.mouseWheel.stop(GameShell.canvas);
			}
			client.instance.addCanvas();
			Keyboard.start(GameShell.canvas);
			Mouse.start(GameShell.canvas);
			if (client.mouseWheel != null) {
				client.mouseWheel.start(GameShell.canvas);
			}
		} else {
			if (GlRenderer.enabled) {
				GlRenderer.setCanvasSize(GameShell.canvasWidth, GameShell.canvasHeight);
			}
			GameShell.canvas.setSize(GameShell.canvasWidth, GameShell.canvasHeight);
			if (container != null && GameShell.frame == container) {
				insets = GameShell.frame.getInsets();
				GameShell.canvas.setLocation(insets.left + GameShell.leftMargin, insets.top + GameShell.topMargin);
			} else {
				GameShell.canvas.setLocation(GameShell.leftMargin, GameShell.topMargin);
			}
		}
		/**
		 * 9Lite: the resizable-SD switch keeps the mode at 0 on both sides, so neither the
		 * block above (it needs newMode > 0) nor the "back to SD" block below (it needs
		 * currentMode > 0) allocates the software raster - it kept the size it was created
		 * with at startup (RT4's own 1024x768 frame) while the canvas grew to the window,
		 * and everything past the raster's right edge was dropped: the black strip down
		 * the right of the world after logging in. Allocate it for the canvas it now has.
		 */
		if (resizableSD && !GlRenderer.enabled && SoftwareRaster.frameBuffer != null
			&& (SoftwareRaster.width != GameShell.canvasWidth || SoftwareRaster.height != GameShell.canvasHeight)) {
			SoftwareRaster.frameBuffer = FrameBuffer.create(GameShell.canvasHeight, GameShell.canvasWidth, GameShell.canvas);
			SoftwareRaster.clear();
		}
		/**
		 * One line per window-mode switch, with the same numbers as GameShell's resize line,
		 * because the switch changes them without going through updateCanvasSize and a log
		 * that only showed the pre-switch state is how the raster/resize mismatch hid.
		 */
		System.out.println("Canvas: mode " + currentMode + " -> " + newMode + (resizableSD ? " (resizable SD)" : "")
			+ ", canvas " + GameShell.canvasWidth + "x" + GameShell.canvasHeight + ", raster "
			+ SoftwareRaster.width + "x" + SoftwareRaster.height + (GlRenderer.enabled ? ", HD" : ", SD"));
		/**
		 * newMode 0 is no mode, so this would be a reset of the canvas and glrenderer
		 */
		if (newMode == 0 && currentMode > 0 && !resizableSD) {
			// 9Lite: the mode is stored along with the mode that is applied, in both
			// directions - see the matching write in the HD start below.
			// Not while resizable SD is on: `resizableSD` makes getWindowMode() report 2,
			// so an ordinary SD canvas reset (every window resize) looked like an HD -> SD
			// switch and stored 0, throwing away a saved HD mode (step 324).
			if (Preferences.windowMode != 0) {
				Preferences.windowMode = 0;
				Preferences.write(GameShell.signLink);
			}
		}
		if (newMode == 0 && currentMode > 0 && GlRenderer.enabled) {
			// Only a renderer that is actually running has a context to tear down.
			// Resizable SD reports mode 2 through getWindowMode(), so this branch
			// used to create a GL context for a plain SD canvas reset - a needless
			// context on a real GPU and the JOGL/GLX SIGSEGV under Xvfb.
			GlRenderer.createAndDestroyContext(GameShell.canvas);
		}
		/**
		 *  This Code block starts on mode 1=HD,2=HDResize,3=Fullscreen. It also Starts the GLrenderer.
		 */
		if (useHD && newMode > 0) {
			// 9Lite: the mode the client actually entered has to be the mode it has
			// stored. The login screen's display confirmation compares the saved mode
			// with the one in effect; when an HD start came from the GPU plugin or the
			// HD button rather than from that screen's own setter, the saved value was
			// still 0 (SD) and the confirmation kept re-showing "The change of detail
			// mode has been cancelled" - a modal that came back every frame and took
			// the login screen with it.
			if (Preferences.windowMode != newMode) {
				Preferences.windowMode = newMode;
				Preferences.write(GameShell.signLink);
			}
			GameShell.canvas.setIgnoreRepaint(true);
			if (!start_GLRenderer) {
				SceneGraph.clear();
				SoftwareRaster.frameBuffer = null;
				SoftwareRaster.frameBuffer = FrameBuffer.create(GameShell.canvasHeight, GameShell.canvasWidth, GameShell.canvas);
				SoftwareRaster.clear();
				if (client.gameState == 5) {
					LoadingBar.render(true, Fonts.b12Full);
				} else {
					Fonts.drawTextOnScreen(false, LocalizedText.LOADING);
				}
				try {
					@Pc(269) Graphics graphics = GameShell.canvas.getGraphics();
					SoftwareRaster.frameBuffer.draw(graphics);
				} catch (@Pc(277) Exception ignored) {
				}
				GameShell.paintFrameLetterbox(); // Creates a black background for SD Mode window, gameplay frame will render on top of.
				if (currentMode == 0) {
					if(resizableSD)
						SoftwareRaster.frameBuffer = FrameBuffer.create(GameShell.frameHeight, GameShell.frameWidth, GameShell.canvas);
					else
						SoftwareRaster.frameBuffer = FrameBuffer.create(503, 765, GameShell.canvas);
				} else {
					SoftwareRaster.frameBuffer = null;
				}

				/**
				 * Code below tries to trigger GLProfile.initSingleton() through a queue in PrivilegedRequest where it waits
				 * for its turn. This along with the while loop waits long enough to cause a de-sync in the start process which causes
				 * lag and delay when switching to HD Mode and when launching the client in HD Mode.
				 * GLProfile.initSingleton() is automatically run starting with jogl 2.0 and later. So no need to execute it.
				 * After it returns status code 1, it also sets an important variable start_GLRenderer to true.
				 * This triggers the needed GLRenderer.init() function which we can control to be true manually as intended.
				 **/

				/**
				 @Pc(300) PrivilegedRequest glNativesRequest = GameShell.signLink.loadGlNatives(client.instance.getClass());
				 while (glNativesRequest.status == 0) {
				 ThreadUtils.sleep(100L);
				 }
				 if (glNativesRequest.status == 1) {
				 start_GLRenderer = true;
				 }
				 */

				start_GLRenderer = true; // Manually set here to allow GLRenderer.init() to execute.
			}
			if (start_GLRenderer) {
				GlRenderer.init(GameShell.canvas, GlobalConfig.MSAA_SAMPLES);
			}
		}
		// If HD Mode fails, this restarts the whole process to enter into SD Mode
		if (!GlRenderer.enabled && newMode > 0) {
			setWindowMode(true, 0, true, currentMode, -1, -1);
			return;
		}
		/**
		 * Executes once when the client is launched. Doesn't need to be executed more than that.
		 */
		if (newMode > 0 && currentMode == 0) {
			GameShell.thread.setPriority(5);
			SoftwareRaster.frameBuffer = null;
			SoftwareModel.enableDepthSortMode();
			// 200 was too small for a view like Draynor bank facing north-west: more than 200
			// textures were in use at once, so the LRU evicted textures every frame and the next
			// frame regenerated and uploaded them again (about 50 texture uploads a frame). 1024
			// holds every texture a scene can reach without letting the cache grow without bound.
			((Js5GlTextureProvider) Rasteriser.textureProvider).setCapacity(1024);
			if (Preferences.highDetailLighting) {
				Rasteriser.setBrightness(0.7F);
			}
			LoginManager.clearLoginScreenSprites();
		} else if (newMode == 0 && currentMode > 0) { // This is when client switches from any other mode to SD Mode
			GameShell.thread.setPriority(1);
			// 9Lite: every canvas resize runs this path with resizableSD on, so without the
			// size check each sidebar toggle threw away and reallocated a full framebuffer
			// (1249x779 is nearly 4 MB) for a buffer that already had the right size.
			final int wantWidth = resizableSD ? GameShell.frameWidth : 765;
			final int wantHeight = resizableSD ? GameShell.frameHeight : 503;
			if (SoftwareRaster.frameBuffer == null || SoftwareRaster.width != wantWidth || SoftwareRaster.height != wantHeight) {
				SoftwareRaster.frameBuffer = FrameBuffer.create(wantHeight, wantWidth, GameShell.canvas);
			}
			SoftwareModel.enableBucketSortMode();
			ParticleSystem.quit();
			((Js5GlTextureProvider) Rasteriser.textureProvider).setCapacity(20);
			if (Preferences.highDetailLighting) {
				if (Preferences.brightness == 1) {
					Rasteriser.setBrightness(0.9F);
				}
				if (Preferences.brightness == 2) {
					Rasteriser.setBrightness(0.8F);
				}
				if (Preferences.brightness == 3) {
					Rasteriser.setBrightness(0.7F);
				}
				if (Preferences.brightness == 4) {
					Rasteriser.setBrightness(0.6F);
				}
			}
			GlTile.resetStaticBuffers();
			LoginManager.clearLoginScreenSprites();
		}
		SceneGraph.levelsHidden = !SceneGraph.allLevelsAreVisible();
		if (useHD) {
			client.reloadResourcesOnDisplayModeChange();
		}
		resizable = newMode == 2; // resizeable should only be done in HD-Resizeable mode and not full screen mode.
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.layoutTopLevel(true);
		}
		if (Protocol.socket != null && (client.gameState == 30 || client.gameState == 25)) {
			// 9Lite: held while the 2009Scape lobby screen is open (see sendWindowDetailsOrDefer).
			ClientProt.sendWindowDetailsOrDefer();
		}
		for (@Pc(466) int i = 0; i < 100; i++) {
			InterfaceList.rectangleDirty[i] = true;
		}
		GameShell.fullRedraw = true;
		PluginRepository.reloadPlugins();
	}

	@OriginalMember(owner = "client!ab", name = "c", descriptor = "(B)[Lclient!od;")
	public static DisplayMode[] getDisplayModes() {
		if (cachedDisplayModes == null) {
			@Pc(16) DisplayMode[] available = getAvailableDisplayModes(GameShell.signLink);
			@Pc(20) DisplayMode[] filtered = new DisplayMode[available.length];
			@Pc(22) int count = 0;
			nextMode:
			for (@Pc(24) int i = 0; i < available.length; i++) {
				@Pc(32) DisplayMode mode = available[i];
				if ((mode.bitDepth <= 0 || mode.bitDepth >= 24) && mode.width >= 800 && mode.height >= 600) {
					for (@Pc(52) int j = 0; j < count; j++) {
						@Pc(59) DisplayMode existing = filtered[j];
						if (mode.width == existing.width && existing.height == mode.height) {
							if (mode.bitDepth > existing.bitDepth) {
								filtered[j] = mode;
							}
							continue nextMode;
						}
					}
					filtered[count] = mode;
					count++;
				}
			}
			cachedDisplayModes = new DisplayMode[count];
			ArrayUtils.copy(filtered, 0, cachedDisplayModes, 0, count);
			@Pc(112) int[] sortKeys = new int[cachedDisplayModes.length];
			for (@Pc(114) int i = 0; i < cachedDisplayModes.length; i++) {
				@Pc(122) DisplayMode mode = cachedDisplayModes[i];
				sortKeys[i] = mode.height * mode.width;
			}
			ArrayUtils.sort(sortKeys, cachedDisplayModes);
		}
		return cachedDisplayModes;
	}

	@OriginalMember(owner = "client!pm", name = "a", descriptor = "(ILsignlink!ll;)[Lclient!od;")
	public static DisplayMode[] getAvailableDisplayModes(@OriginalArg(1) SignLink signLink) {
		if (!signLink.isFullScreenSupported()) {
			return new DisplayMode[0];
		}
		@Pc(17) PrivilegedRequest request = signLink.getDisplayModes();
		while (request.status == 0) {
			ThreadUtils.sleep(10L);
		}
		if (request.status == 2) {
			return new DisplayMode[0];
		}
		@Pc(39) int[] data = (int[]) request.result;
		@Pc(45) DisplayMode[] modes = new DisplayMode[data.length >> 2];
		for (@Pc(47) int i = 0; i < modes.length; i++) {
			@Pc(59) DisplayMode mode = new DisplayMode();
			modes[i] = mode;
			mode.width = data[i << 2];
			mode.height = data[(i << 2) + 1];
			mode.bitDepth = data[(i << 2) + 2];
			mode.refreshRate = data[(i << 2) + 3];
		}
		return modes;
	}

	@OriginalMember(owner = "client!nf", name = "a", descriptor = "(IIIIILsignlink!ll;)Ljava/awt/Frame;")
	public static Frame createFullScreenFrame(@OriginalArg(2) int bitDepth, @OriginalArg(3) int height, @OriginalArg(4) int width, @OriginalArg(5) SignLink signLink) {
		if (!signLink.isFullScreenSupported()) {
			return null;
		}
		@Pc(20) DisplayMode[] displayModes = getAvailableDisplayModes(signLink);
		if (displayModes == null) {
			return null;
		}
		@Pc(27) boolean found = false;
		for (@Pc(29) int i = 0; i < displayModes.length; i++) {
			if (width == displayModes[i].width && height == displayModes[i].height && (!found || displayModes[i].bitDepth > bitDepth)) {
				bitDepth = displayModes[i].bitDepth;
				found = true;
			}
		}
		if (!found) {
			return null;
		}
		@Pc(90) PrivilegedRequest request = signLink.enterFullScreen(bitDepth, height, width);
		while (request.status == 0) {
			ThreadUtils.sleep(10L);
		}
		@Pc(103) Frame frame = (Frame) request.result;
		if (frame == null) {
			return null;
		} else if (request.status == 2) {
			exitFullScreen(frame, signLink);
			return null;
		} else {
			return frame;
		}
	}

}
