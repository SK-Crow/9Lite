package rt4;

import java.awt.Canvas;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;

/**
 * 9Lite: the canvas of the bot's headless client ({@code -D9lite.botHeadless=true}).
 *
 * <p>It is a real {@link Canvas}, so every {@code GameShell.canvas} call site keeps
 * its type, but it never has a peer or a parent window: {@link #getGraphics()}
 * returns the graphics of an offscreen image, so the game loop, the interfaces and
 * the software raster all draw into memory and nothing appears on a display. A
 * headless JVM can construct a {@code Canvas}; it is adding one to a window that
 * fails, and headless mode never does that (docs/PROGRESS.md step 421).</p>
 */
public final class OffscreenCanvas extends Canvas {

	private BufferedImage image;
	private Graphics2D graphics;

	private void resizeImage(int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		if (this.image != null && this.image.getWidth() == width && this.image.getHeight() == height) {
			return;
		}
		if (this.graphics != null) {
			this.graphics.dispose();
		}
		this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		this.graphics = this.image.createGraphics();
	}

	@Override
	public Graphics getGraphics() {
		return this.graphics;
	}

	/**
	 * Writes the offscreen frame to a PNG file. Used by
	 * {@code -D9lite.botShot=<file>} so a headless run can be checked.
	 */
	public void save(String path) {
		if (this.image == null) {
			return;
		}
		try {
			javax.imageio.ImageIO.write(this.image, "png", new java.io.File(path));
		} catch (Exception ex) {
			System.out.println("Headless: could not write " + path + ": " + ex);
		}
	}

	@Override
	public Image createImage(int width, int height) {
		return new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
	}

	@Override
	public Image createImage(java.awt.image.ImageProducer producer) {
		return createImage(1, 1);
	}

	@Override
	public FontMetrics getFontMetrics(Font font) {
		return Toolkit.getDefaultToolkit().getFontMetrics(font);
	}

	@Override
	public void setSize(int width, int height) {
		super.setSize(width, height);
		resizeImage(width, height);
	}

	@Override
	public void setSize(java.awt.Dimension size) {
		setSize(size.width, size.height);
	}

	@Override
	public void setBounds(int x, int y, int width, int height) {
		super.setBounds(x, y, width, height);
		resizeImage(width, height);
	}

	@Override
	public boolean isShowing() {
		return false;
	}

	@Override
	public boolean isDisplayable() {
		return false;
	}

	// Nothing paints this canvas, so every repaint request is dropped instead of
	// asking a nonexistent peer for graphics.
	@Override
	public void repaint() {
	}

	@Override
	public void repaint(long tm) {
	}

	@Override
	public void repaint(long tm, int x, int y, int width, int height) {
	}

	@Override
	public void repaint(int x, int y, int width, int height) {
	}

	@Override
	public void requestFocus() {
	}

	@Override
	public void addNotify() {
	}
}
