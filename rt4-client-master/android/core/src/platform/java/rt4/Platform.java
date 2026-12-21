package rt4;

import android.graphics.Bitmap;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;

/**
 * 2009Lite Android platform hooks (replacement for the desktop Platform).
 */
public final class Platform {
	private static final String TAG = "2009Lite";

	private Platform() {
	}

	public static boolean isDesktop() {
		return false;
	}

	/** Saves the current software frame as a PNG in the app files dir. */
	public static File captureScreen(String filename, String... subfolders) {
		try {
			String home = System.getProperty("9lite.home");
			if (home == null || home.isEmpty()) {
				return null;
			}
			FrameBuffer frameBuffer = SoftwareRaster.frameBuffer;
			if (frameBuffer == null || frameBuffer.pixels == null) {
				return null;
			}
			int width = SoftwareRaster.width;
			int height = SoftwareRaster.height;
			if (width <= 0 || height <= 0) {
				return null;
			}
			File folder = new File(home, "screenshots");
			for (String subfolder : subfolders) {
				if (subfolder != null && !subfolder.isEmpty()) {
					folder = new File(folder, subfolder);
				}
			}
			if (!folder.exists() && !folder.mkdirs()) {
				return null;
			}
			int[] argb = new int[width * height];
			int[] src = frameBuffer.pixels;
			for (int i = 0; i < argb.length && i < src.length; i++) {
				argb[i] = src[i] | 0xFF000000;
			}
			Bitmap bitmap = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888);
			File output = new File(folder, filename);
			FileOutputStream out = new FileOutputStream(output);
			try {
				bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
			} finally {
				out.close();
				bitmap.recycle();
			}
			return output;
		} catch (Throwable ex) {
			Log.e(TAG, "captureScreen failed", ex);
			return null;
		}
	}

	/** Android sends no crash reports to any server; the log line is enough. */
	public static void reportCrash(String errorStr) {
		Log.e(TAG, "Crash: " + errorStr);
	}

	/** Android has no browser integration in v1; links are ignored. */
	public static void openUrl(JagString targetUrl, boolean newWindow) {
		Log.i(TAG, "openUrl ignored: " + targetUrl);
	}

	public static boolean showDocument(JagString url) {
		return false;
	}
}
