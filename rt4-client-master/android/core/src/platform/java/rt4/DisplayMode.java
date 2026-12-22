package rt4;

/**
 * 2009Lite Android display mode. SD only; the classic 765x503 canvas is scaled
 * to fit the view, or fills the view with "Resizable SD".
 */
public final class DisplayMode {

	public static DisplayMode[] cachedDisplayModes;
	public static boolean start_GLRenderer = false;
	public static boolean resizable = false;
	public static long canvasReplaceTime = 0L;

	public int width;
	public int refreshRate;
	public int height;
	public int bitDepth;

	public static boolean resizableSD = false;
	private static boolean resizableSdApplied = false;
	private static int renderScaleApplied = 100;

	private DisplayMode() {
	}

	public static void applyResizableSd() {
		boolean want = GlobalConfig.RESIZABLE_SD;
		int scale = GlobalConfig.RENDER_SCALE;
		if (want == resizableSdApplied && scale == renderScaleApplied) {
			return;
		}
		if (GameShell.canvas == null || client.gameState != 30 || InterfaceList.gameViewportComponent == null) {
			return;
		}
		resizableSdApplied = want;
		renderScaleApplied = scale;
		resizableSD = want;
		setWindowMode(true, 0, false, 0, 0, 0);
	}

	public static void exitFullScreen(Object frame, SignLink signLink) {
	}

	public static void setWindowMode(boolean replaceCanvas, int newMode, int width, int height) {
		setWindowMode(replaceCanvas, newMode, false, 0, width, height);
	}

	/** Kept for callers of the five-argument overload. */
	public static void setWindowMode(boolean replaceCanvas, int newMode, boolean useHD, int currentMode, int width, int height) {
		if (newMode > 0 && !resizableSD) {
			// HD is not available on Android Phase 1: stay in SD and store SD.
			newMode = 0;
			if (Preferences.windowMode != 0) {
				Preferences.windowMode = 0;
				Preferences.write(GameShell.signLink);
			}
		}
		canvasReplaceTime = 0L;
		GameShell.updateCanvasSize();
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.layoutTopLevel(true);
		}
		if (Protocol.socket != null && (client.gameState == 30 || client.gameState == 25)) {
			ClientProt.sendWindowDetails();
		}
		for (int i = 0; i < 100; i++) {
			InterfaceList.rectangleDirty[i] = true;
		}
		GameShell.fullRedraw = true;
	}

	public static int getWindowMode() {
		if (resizableSD) {
			return 2;
		}
		return 0;
	}

	public static DisplayMode[] getDisplayModes() {
		if (cachedDisplayModes == null) {
			DisplayMode mode = new DisplayMode();
			FrameHost host = GameShell.getHost();
			mode.width = host != null ? host.getHostWidth() : 1280;
			mode.height = host != null ? host.getHostHeight() : 720;
			mode.bitDepth = 32;
			mode.refreshRate = 60;
			cachedDisplayModes = new DisplayMode[]{mode};
		}
		return cachedDisplayModes;
	}

	public static DisplayMode[] getAvailableDisplayModes(SignLink signLink) {
		return getDisplayModes();
	}
}
