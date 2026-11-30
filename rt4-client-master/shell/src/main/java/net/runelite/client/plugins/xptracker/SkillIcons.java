/*
 * 9Lite skill icons (not RuneLite code).
 *
 * RuneLite ships the skill icons as PNGs. Those are Jagex artwork and are not
 * RuneLite's to license, so nothing is copied: the icons are read at runtime
 * from the same sprite cache the game client itself displays, using the sprite
 * ids RuneLite's SpriteID assigns to the 2009 era sprite set.
 */
package net.runelite.client.plugins.xptracker;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.ImageIcon;
import net.runelite.api.Skill;
import rt4.InterfaceList;
import rt4.SoftwareSprite;
import rt4.SpriteLoader;

final class SkillIcons {
	private static final Map<Skill, BufferedImage> CACHE = new EnumMap<>(Skill.class);
	private static BufferedImage totalImage;

	private SkillIcons() {
	}

	static ImageIcon get(Skill skill, int width, int height) {
		return icon(image(skill), width, height);
	}

	/**
	 * The overall icon RuneLite shows in the total box is its own little bar
	 * chart, not game art. This draws an equivalent 23x22 chart: three
	 * ascening red, green and blue bars.
	 */
	static ImageIcon getOverall() {
		if (totalImage == null) {
			totalImage = drawOverall();
		}
		return new ImageIcon(totalImage);
	}

	private static BufferedImage drawOverall() {
		BufferedImage image = new BufferedImage(23, 22, BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D g = image.createGraphics();
		g.setColor(new java.awt.Color(20, 20, 20));
		g.fillRect(0, 10, 8, 12);
		g.fillRect(7, 1, 9, 21);
		g.fillRect(15, 13, 8, 9);

		bar(g, 1, new java.awt.Color(176, 52, 44), new java.awt.Color(120, 31, 26), 11);
		bar(g, 8, new java.awt.Color(76, 140, 58), new java.awt.Color(52, 100, 40), 2);
		bar(g, 16, new java.awt.Color(58, 80, 148), new java.awt.Color(38, 54, 106), 14);
		g.dispose();
		return image;
	}

	private static void bar(java.awt.Graphics2D g, int x, java.awt.Color body, java.awt.Color shading, int top) {
		g.setColor(body);
		g.fillRect(x, top, 6, 21 - top);
		g.setColor(shading);
		g.fillRect(x, 21 - (21 - top) / 3, 6, (21 - top) / 3);
		g.setColor(new java.awt.Color(255, 255, 255, 70));
		g.fillRect(x, top, 1, 21 - top);
	}

	/**
	 * RuneLite's skill icons are PNGs that already have their final size (18-25 px)
	 * and are drawn at 1:1 inside the 35x35 header label, never stretched to fill
	 * it. The cache sprites are used the same way: their own size, shrunk only if
	 * one would not fit the label.
	 */
	private static ImageIcon icon(BufferedImage image, int maxWidth, int maxHeight) {
		if (image == null) {
			return null;
		}
		int width = image.getWidth();
		int height = image.getHeight();
		if (width <= maxWidth && height <= maxHeight) {
			return new ImageIcon(image);
		}
		double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
		int scaledWidth = Math.max(1, (int) Math.round(width * scale));
		int scaledHeight = Math.max(1, (int) Math.round(height * scale));
		return new ImageIcon(image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH));
	}

	private static BufferedImage image(Skill skill) {
		BufferedImage cached = CACHE.get(skill);
		if (cached != null) {
			return cached;
		}
		BufferedImage loaded = load(spriteId(skill));
		if (loaded != null) {
			CACHE.put(skill, loaded);
		}
		return loaded;
	}

	private static BufferedImage load(int spriteId) {
		if (spriteId < 0 || InterfaceList.spriteProvider == null) {
			return null;
		}
		SoftwareSprite sprite = SpriteLoader.loadSoftwareSprite(0, InterfaceList.spriteProvider, spriteId);
		if (sprite == null) {
			return null;
		}


		// The pixel buffer is width x height; innerWidth/innerHeight hold the
		// trimmed extents, which is not the shape of that buffer.
		int width = sprite.width;
		int height = sprite.height;
		if (width <= 0 || height <= 0 || sprite.pixels.length < width * height) {
			return null;
		}

		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int pixel = sprite.pixels[y * width + x];
				// Palette index 0 is the transparent colour in the sprite cache.
				image.setRGB(x, y, (pixel & 0xFFFFFF) == 0 ? 0 : 0xFF000000 | pixel);
			}
		}
		return image;
	}

	private static int spriteId(Skill skill) {
		switch (skill) {
			case ATTACK: return 197;
			case STRENGTH: return 198;
			case DEFENCE: return 199;
			case RANGED: return 200;
			case PRAYER: return 201;
			case MAGIC: return 202;
			case HITPOINTS: return 203;
			case AGILITY: return 204;
			case HERBLORE: return 205;
			case THIEVING: return 206;
			case CRAFTING: return 207;
			case FLETCHING: return 208;
			case MINING: return 209;
			case SMITHING: return 210;
			case FISHING: return 211;
			case COOKING: return 212;
			case FIREMAKING: return 213;
			case WOODCUTTING: return 214;
			case RUNECRAFT: return 215;
			case SLAYER: return 216;
			case FARMING: return 217;
			case HUNTER: return 220;
			case CONSTRUCTION: return 221;
			default: return -1;
		}
	}
}
