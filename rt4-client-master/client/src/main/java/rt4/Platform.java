package rt4;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;

/**
 * 2009Lite desktop platform hooks.
 *
 * <p>Operations that need desktop-only APIs (AWT screen capture, browser
 * calls, crash reporting) live here. Android compiles its own replacement of
 * this class from {@code android/core-platform}.</p>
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
			Window window = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusedWindow();
			if (window == null) {
				return null;
			}
			Point point = window.getLocationOnScreen();
			int x = (int) point.getX();
			int y = (int) point.getY();
			int w = window.getWidth();
			int h = window.getHeight();
			Robot robot = new Robot(window.getGraphicsConfiguration().getDevice());
			Rectangle captureSize = new Rectangle(x, y, w, h);
			BufferedImage image = robot.createScreenCapture(captureSize);
			File outputFile = new File(outputFolder, filename);
			ImageIO.write(image, "png", outputFile);
			return outputFile;
		} catch (Exception e) {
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
