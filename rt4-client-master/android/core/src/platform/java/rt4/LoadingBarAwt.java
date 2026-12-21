package rt4;

/**
 * 2009Lite Android loading bar. Drawn into the software rasteriser instead of
 * an AWT Graphics context.
 */
public class LoadingBarAwt {

	public static void render(Object color, boolean redraw, JagString text, int progress) {
		try {
			if (redraw) {
				SoftwareRaster.fillRect(0, 0, GameShell.canvasWidth, GameShell.canvasHeight, 0);
			}
			int x = GameShell.canvasWidth / 2 - 152;
			int y = GameShell.canvasHeight / 2 - 18;
			SoftwareRaster.drawRect(x, y, 304, 34, 9179409);
			SoftwareRaster.fillRect(x + 2, y + 2, progress * 3, 30, 9179409);
			SoftwareRaster.fillRect(x + 2 + progress * 3, y + 2, 300 - progress * 3, 30, 0);
			SoftwareRaster.drawRect(x + 1, y + 1, 302, 32, 0);
			GameShell.presentSoftwareFrameBuffer();
		} catch (Exception ignored) {
		}
	}

	public static void clear() {
	}
}
