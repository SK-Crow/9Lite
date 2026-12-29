package rt4;

import com.github.caciocavallosilano.cacio.ctc.CTCScreen;
import com.github.caciocavallosilano.cacio.peer.managed.FullScreenWindowFactory;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;

/**
 * Android copy of 2009Lite's desktop platform hooks. The APK classpath puts
 * the shim jar before the client jar, so this class replaces the desktop one
 * inside the APK only.
 *
 * The desktop captureScreen uses Robot.createScreenCapture of the focused
 * window. On Cacio that can index past the screen buffer (for example while
 * the soft keyboard shrinks the Android view). Android captures the full
 * Cacio virtual screen instead, under Cacio's own screen lock.
 */
public final class Platform {
	private Platform() {
	}

	public static boolean isDesktop() {
		return true;
	}

	public static void drawString(Graphics g, String text, int x, int y) {
		g.drawString(text, x, y);
	}

	public static int stringWidth(FontMetrics metrics, String text) {
		return metrics.stringWidth(text);
	}

	public static File captureScreen(String filename, String... subfolders) {
		String homeDirOverride = System.getProperty("clientHomeOverride");
		String homeDir = null;
		String osNameRaw = "";
		String osName = "";
		try {
			osNameRaw = System.getProperty("os.name");
		} catch (Exception ignored) {
			osNameRaw = "Unknown";
		}
		osName = osNameRaw.toLowerCase();
		if (homeDirOverride != null) {
			homeDir = homeDirOverride;
		} else {
			try {
				if (homeDir == null) {
					homeDir = System.getProperty("user.home") + File.separatorChar;
				}
				if (osName.startsWith("linux")) {
					String xdgHome = System.getenv("XDG_DATA_HOME");
					if (xdgHome != null) {
						homeDir = xdgHome + "/2009scape/";
					} else {
						homeDir += ".local/share/2009scape/";
					}
				} else if (osName.startsWith("mac")) {
					homeDir += "Library/Application Support/2009scape/";
				} else if (osName.startsWith("windows")) {
					homeDir += "2009scape\\";
				}
			} catch (Exception ex) {
			}
		}
		String subfolderPath = String.join(File.separator, subfolders);
		if (!subfolderPath.isEmpty()) {
			subfolderPath += File.separator;
		}
		File outputFolder = new File(homeDir + File.separatorChar + "screenshots" + File.separatorChar + subfolderPath);
		if (!outputFolder.exists()) {
			outputFolder.mkdirs();
		}
		try {
			Dimension dimension = FullScreenWindowFactory.getScreenDimension();
			int width = (int) dimension.getWidth();
			int height = (int) dimension.getHeight();
			int[] pixels = CTCScreen.getCurrentScreenRGB();
			if (pixels == null || width <= 0 || height <= 0 || pixels.length < width * height) {
				return null;
			}
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			image.setRGB(0, 0, width, height, pixels, 0, width);
			File outputFile = new File(outputFolder, filename);
			ImageIO.write(image, "png", outputFile);
			return outputFile;
		} catch (Throwable e) {
			e.printStackTrace();
		}
		return null;
	}

	public static void reportCrash(String errorStr) {
		try {
			if (GameShell.signLink2 == null || GameShell.signLink2.applet == null) {
				return;
			}
			URL codeBase;
			try {
				codeBase = GameShell.signLink2.applet.getCodeBase();
			} catch (RuntimeException ex) {
				codeBase = null;
			}
			if (codeBase == null) {
				return;
			}
			PrivilegedRequest request = GameShell.signLink2.openUrlStream(new URL(codeBase, "clienterror.ws?c=" + GameShell.clientBuild + "&u=" + Player.name37 + "&v1=" + SignLink.javaVendor + "&v2=" + SignLink.javaVersion + "&e=" + errorStr));
			while (request.status == 0) {
				ThreadUtils.sleep(1L);
			}
			if (request.status == 1) {
				DataInputStream stream = (DataInputStream) request.result;
				stream.read();
				stream.close();
			}
		} catch (Exception ex) {
		}
	}

	public static void openUrl(JagString targetUrl, boolean newWindow) {
		if (!newWindow) {
			try {
				GameShell.instance.getAppletContext().showDocument(targetUrl.toRelativeUrl(GameShell.instance.getCodeBase()), "_top");
			} catch (Exception ex) {
			}
			return;
		}
		if (GlRenderer.enabled && GameShell.openWindowJavaScript) {
			try {
				BrowserControl.call(GameShell.signLink.applet, "openjs", new Object[]{targetUrl.toRelativeUrl(GameShell.instance.getCodeBase()).toString()});
				return;
			} catch (Throwable ex) {
			}
		}
		try {
			GameShell.instance.getAppletContext().showDocument(targetUrl.toRelativeUrl(GameShell.instance.getCodeBase()), "_blank");
		} catch (Exception ex) {
		}
	}

	public static boolean showDocument(JagString url) {
		try {
			client.instance.getAppletContext().showDocument(url.toUrl(), "_self");
			return true;
		} catch (Exception ex) {
			return false;
		}
	}
}
