package rt4;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

/**
 * 2009Lite Android world map font. Pre-renders the same glyph atlas as the
 * desktop class, using Android's Canvas/Paint instead of AWT.
 */
public final class WorldMapFont {

	public static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!\"£$%^&*()-_=+[{]};:'@#~,<.>/?\\| " + 'Ä' + 'Ë' + 'Ï' + 'Ö' + 'Ü' + 'ä' + 'ë' + 'ï' + 'ö' + 'ü' + 'ÿ' + 'ß' + 'Á' + 'À' + 'É' + 'È' + 'Í' + 'Ì' + 'Ó' + 'Ò' + 'Ú' + 'Ù' + 'á' + 'à' + 'é' + 'è' + 'í' + 'ì' + 'ó' + 'ò' + 'ú' + 'ù' + 'Â' + 'Ê' + 'Î' + 'Ô' + 'Û' + 'â' + 'ê' + 'î' + 'ô' + 'û' + 'Æ' + 'æ';
	public static final int ALPHABET_SIZE = ALPHABET.length();
	private static final int[] CHAR_INDEXES = new int[256];

	private int dataIndex;
	private boolean grayscale;
	private byte[] data = new byte[100000];

	static {
		for (int i = 0; i < 256; i++) {
			int charIndex = ALPHABET.indexOf(i);
			if (charIndex == -1) {
				charIndex = 74;
			}
			CHAR_INDEXES[i] = charIndex * 9;
		}
	}

	public WorldMapFont(int size, boolean bold, Object component) {
		this.dataIndex = ALPHABET_SIZE * 9;
		this.grayscale = false;
		Paint paint = makePaint(size, bold);
		int maxAscent = (int) Math.ceil(-paint.getFontMetrics().ascent);
		int maxDescent = (int) Math.ceil(paint.getFontMetrics().descent);
		int lineHeight = (int) Math.ceil(-paint.getFontMetrics().ascent + paint.getFontMetrics().descent + paint.getFontMetrics().leading);
		int i;
		for (i = 0; i < ALPHABET_SIZE; i++) {
			this.preRenderGlyph(paint, maxAscent, maxDescent, lineHeight, ALPHABET.charAt(i), i, false);
		}
		if (this.grayscale) {
			this.dataIndex = ALPHABET_SIZE * 9;
			this.grayscale = false;
			paint = makePaint(size, false);
			maxAscent = (int) Math.ceil(-paint.getFontMetrics().ascent);
			maxDescent = (int) Math.ceil(paint.getFontMetrics().descent);
			lineHeight = (int) Math.ceil(-paint.getFontMetrics().ascent + paint.getFontMetrics().descent + paint.getFontMetrics().leading);
			for (i = 0; i < ALPHABET_SIZE; i++) {
				this.preRenderGlyph(paint, maxAscent, maxDescent, lineHeight, ALPHABET.charAt(i), i, false);
			}
			if (!this.grayscale) {
				this.dataIndex = ALPHABET_SIZE * 9;
				for (i = 0; i < ALPHABET_SIZE; i++) {
					this.preRenderGlyph(paint, maxAscent, maxDescent, lineHeight, ALPHABET.charAt(i), i, true);
				}
			}
		}
		byte[] trimmedData = new byte[this.dataIndex];
		for (int j = 0; j < this.dataIndex; j++) {
			trimmedData[j] = this.data[j];
		}
		this.data = trimmedData;
	}

	private static Paint makePaint(int size, boolean bold) {
		Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
		paint.setTextSize(size);
		paint.setTextAlign(Paint.Align.LEFT);
		return paint;
	}

	private void renderString(JagString s, int x, int y, int color, boolean shadow) {
		if (this.grayscale || color == 0) {
			shadow = false;
		}
		for (int i = 0; i < s.length(); i++) {
			int index = CHAR_INDEXES[s.charAt(i)];
			if (shadow) {
				this.renderGlyph(index, x + 1, y, 1, this.data);
				this.renderGlyph(index, x, y + 1, 1, this.data);
			}
			this.renderGlyph(index, x, y, color, this.data);
			x += this.data[index + 7];
		}
	}

	public int getLineHeight() {
		return this.data[8] - 1;
	}

	private void renderGlyphGrayscale(int[] dest, byte[] src, int color, int srcIndex, int destIndex, int w, int h, int destStride, int srcStride) {
		for (int y = -h; y < 0; y++) {
			for (int x = -w; x < 0; x++) {
				int intensity = src[srcIndex++] & 0xFF;
				if (intensity <= 30) {
					destIndex++;
				} else if (intensity >= 230) {
					dest[destIndex++] = color;
				} else {
					int backgroundColor = dest[destIndex];
					dest[destIndex++] = ((color & 0xFF00FF) * intensity + (backgroundColor & 0xFF00FF) * (256 - intensity) & 0xFF00FF00) + ((color & 0xFF00) * intensity + (backgroundColor & 0xFF00) * (256 - intensity) & 0xFF0000) >> 8;
				}
			}
			destIndex += destStride;
			srcIndex += srcStride;
		}
	}

	private void renderGlyph(int index, int x, int y, int color, byte[] src) {
		int drawX = x + src[index + 5];
		int drawY = y - src[index + 6];
		int width = src[index + 3];
		int height = src[index + 4];
		int srcIndex = src[index] * 16384 + src[index + 1] * 128 + src[index + 2];
		int destIndex = drawX + drawY * SoftwareRaster.width;
		int destStride = SoftwareRaster.width - width;
		int srcStride = 0;
		if (drawY < SoftwareRaster.clipTop) {
			int clip = SoftwareRaster.clipTop - drawY;
			height -= clip;
			srcIndex += clip * width;
			destIndex += clip * SoftwareRaster.width;
		}
		if (drawY + height > SoftwareRaster.clipBottom) {
			height = SoftwareRaster.clipBottom - drawY;
		}
		if (drawX < SoftwareRaster.clipLeft) {
			int clip = SoftwareRaster.clipLeft - drawX;
			width -= clip;
			destIndex += clip;
			srcIndex += clip;
		}
		if (drawX + width > SoftwareRaster.clipRight) {
			int clip = drawX + width - SoftwareRaster.clipRight;
			width -= clip;
			srcStride += clip;
			destStride += clip;
		}
		if (width <= 0 || height <= 0) {
			return;
		}
		if (this.grayscale) {
			this.renderGlyphGrayscale(SoftwareRaster.pixels, src, color, srcIndex, destIndex, width, height, destStride, srcStride);
		} else {
			this.renderGlyphMono(SoftwareRaster.pixels, src, color, srcIndex, destIndex, width, height, destStride, srcStride);
		}
	}

	private void renderGlyphMono(int[] dest, byte[] src, int color, int srcIndex, int destIndex, int w, int h, int destStride, int srcStride) {
		int widthQuads = -(w >> 2);
		int widthRemainder = -(w & 0x3);
		for (int y = -h; y < 0; y++) {
			int q;
			for (q = widthQuads; q < 0; q++) {
				if (src[srcIndex++] == 0) {
					destIndex++;
				} else {
					dest[destIndex++] = color;
				}
				if (src[srcIndex++] == 0) {
					destIndex++;
				} else {
					dest[destIndex++] = color;
				}
				if (src[srcIndex++] == 0) {
					destIndex++;
				} else {
					dest[destIndex++] = color;
				}
				if (src[srcIndex++] == 0) {
					destIndex++;
				} else {
					dest[destIndex++] = color;
				}
			}
			for (q = widthRemainder; q < 0; q++) {
				if (src[srcIndex++] == 0) {
					destIndex++;
				} else {
					dest[destIndex++] = color;
				}
			}
			destIndex += destStride;
			srcIndex += srcStride;
		}
	}

	public void renderStringCenter(JagString text, int x, int y, int color) {
		int halfWidth = this.getStringWidth(text) / 2;
		int ascent = this.getAscent();
		if (x - halfWidth <= SoftwareRaster.clipRight && (x + halfWidth >= SoftwareRaster.clipLeft && (y - ascent <= SoftwareRaster.clipBottom && y >= 0))) {
			this.renderString(text, x - halfWidth, y, color, true);
		}
	}

	private void preRenderGlyph(Paint paint, int maxAscent, int maxDescent, int lineHeight, char ch, int glyphIndex, boolean doubleRender) {
		String glyph = String.valueOf(ch);
		int advanceWidth = (int) Math.ceil(paint.measureText(glyph));
		int charWidth = Math.max(1, advanceWidth);
		if (doubleRender) {
			if (ch == '/') {
				doubleRender = false;
			}
			if (ch == 'f' || ch == 't' || ch == 'w' || ch == 'v' || ch == 'k' || ch == 'x' || ch == 'y' || ch == 'A' || ch == 'V' || ch == 'W') {
				charWidth++;
			}
		}
		int totalHeight = Math.max(1, maxAscent + maxDescent);
		int[] pixels = new int[charWidth * totalHeight];
		try {
			Bitmap bitmap = Bitmap.createBitmap(charWidth, totalHeight, Bitmap.Config.ARGB_8888);
			Canvas canvas = new Canvas(bitmap);
			canvas.drawColor(Color.BLACK);
			paint.setColor(Color.WHITE);
			canvas.drawText(glyph, 0, maxAscent, paint);
			if (doubleRender) {
				canvas.drawText(glyph, 1, maxAscent, paint);
			}
			bitmap.getPixels(pixels, 0, charWidth, 0, 0, charWidth, totalHeight);
			bitmap.recycle();
		} catch (Throwable ignored) {
		}
		int minX = 0;
		int minY = 0;
		int maxX = charWidth;
		int maxY = totalHeight;
		int row;
		int col;
		int pixel;
		findMinY:
		for (row = 0; row < totalHeight; row++) {
			for (col = 0; col < charWidth; col++) {
				pixel = pixels[col + row * charWidth];
				if ((pixel & 0xFFFFFF) != 0) {
					minY = row;
					break findMinY;
				}
			}
		}
		findMinX:
		for (row = 0; row < charWidth; row++) {
			for (col = 0; col < totalHeight; col++) {
				pixel = pixels[row + col * charWidth];
				if ((pixel & 0xFFFFFF) != 0) {
					minX = row;
					break findMinX;
				}
			}
		}
		findMaxY:
		for (row = totalHeight - 1; row >= 0; row--) {
			for (col = 0; col < charWidth; col++) {
				pixel = pixels[col + row * charWidth];
				if ((pixel & 0xFFFFFF) != 0) {
					maxY = row + 1;
					break findMaxY;
				}
			}
		}
		findMaxX:
		for (row = charWidth - 1; row >= 0; row--) {
			for (col = 0; col < totalHeight; col++) {
				pixel = pixels[row + col * charWidth];
				if ((pixel & 0xFFFFFF) != 0) {
					maxX = row + 1;
					break findMaxX;
				}
			}
		}
		this.data[glyphIndex * 9] = (byte) (this.dataIndex / 16384);
		this.data[glyphIndex * 9 + 1] = (byte) (this.dataIndex / 128 & 0x7F);
		this.data[glyphIndex * 9 + 2] = (byte) (this.dataIndex & 0x7F);
		this.data[glyphIndex * 9 + 3] = (byte) (maxX - minX);
		this.data[glyphIndex * 9 + 4] = (byte) (maxY - minY);
		this.data[glyphIndex * 9 + 5] = (byte) minX;
		this.data[glyphIndex * 9 + 6] = (byte) (maxAscent - minY);
		this.data[glyphIndex * 9 + 7] = (byte) advanceWidth;
		this.data[glyphIndex * 9 + 8] = (byte) lineHeight;
		for (row = minY; row < maxY; row++) {
			for (col = minX; col < maxX; col++) {
				pixel = pixels[col + row * charWidth] & 0xFF;
				if (pixel > 30 && pixel < 230) {
					this.grayscale = true;
				}
				if (this.dataIndex < this.data.length) {
					this.data[this.dataIndex++] = (byte) pixel;
				}
			}
		}
	}

	private int getStringWidth(JagString text) {
		int width = 0;
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == 64 && i + 4 < text.length() && text.charAt(i + 4) == 64) {
				i += 4;
			} else if (text.charAt(i) == 126 && i + 4 < text.length() && text.charAt(i + 4) == 126) {
				i += 4;
			} else {
				width += this.data[CHAR_INDEXES[text.charAt(i)] + 7];
			}
		}
		return width;
	}

	public int getAscent() {
		return this.data[6];
	}
}
