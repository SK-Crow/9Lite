/*
 * 9Lite boosts images (not RuneLite code).
 *
 * RuneLite's BoostsPlugin loads four of its own PNGs: buffed.png and
 * debuffed.png for the countdown infoboxes, buffedsmall.png and
 * debuffedsmall.png for the compact panel. Those copies live beside this class
 * and are recorded in docs/THIRD_PARTY.md (step 666).
 *
 * The compact panel also needs the 16 x 16 skill icons RuneLite ships as PNGs.
 * Those are Jagex artwork and are not copied; the skill sprite comes out of the
 * game's own cache and is scaled here to the 16 x 16 size RuneLite's compact
 * layout expects.
 */
package net.runelite.client.plugins.boosts;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import net.runelite.client.ui.SkillSprites;
import net.runelite.client.util.ImageUtil;
import plugin.api.API;
import rt4.GlRenderer;
import rt4.SoftwareSprite;
import rt4.Sprite;

final class BoostImages {
	private static final int COMPACT_ICON = 16;

	private static Sprite buffed;
	private static Sprite debuffed;
	private static Sprite buffedSmall;
	private static Sprite debuffedSmall;
	private static final Map<Skill, Sprite> SKILLS = new EnumMap<>(Skill.class);
	/** 9Lite: step 864. The renderer epoch the cached sprites were built for. */
	private static int epoch = -1;

	private BoostImages() {
	}

	/** Drops every cached image when the renderer was rebuilt (a display-mode switch). */
	private static void checkEpoch() {
		if (epoch != GlRenderer.spriteEpoch) {
			epoch = GlRenderer.spriteEpoch;
			buffed = null;
			debuffed = null;
			buffedSmall = null;
			debuffedSmall = null;
			SKILLS.clear();
		}
	}

	/** RuneLite's buffed.png, 23 x 22, for the next buff change infobox. */
	static Sprite buffed() {
		checkEpoch();
		if (buffed == null) {
			buffed = load("buffed.png");
		}
		return buffed;
	}

	/** RuneLite's debuffed.png, 23 x 22, for the next debuff change infobox. */
	static Sprite debuffed() {
		checkEpoch();
		if (debuffed == null) {
			debuffed = load("debuffed.png");
		}
		return debuffed;
	}

	/** RuneLite's buffedsmall.png, 16 x 16, for a row in the compact panel. */
	static Sprite buffedSmall() {
		checkEpoch();
		if (buffedSmall == null) {
			buffedSmall = load("buffedsmall.png");
		}
		return buffedSmall;
	}

	/** RuneLite's debuffedsmall.png, 16 x 16, for a row in the compact panel. */
	static Sprite debuffedSmall() {
		checkEpoch();
		if (debuffedSmall == null) {
			debuffedSmall = load("debuffedsmall.png");
		}
		return debuffedSmall;
	}

	/** The skill's small 16 x 16 icon for the compact panel, from the game cache. */
	static Sprite skill(Skill skill) {
		checkEpoch();
		final Sprite cached = SKILLS.get(skill);
		if (cached != null) {
			return cached;
		}
		final SoftwareSprite software = SkillSprites.software(skill);
		if (software == null) {
			return null;
		}
		final BufferedImage image = small(software);
		if (image == null) {
			return null;
		}
		Sprite sprite = null;
		try {
			sprite = API.GetSpriteFromPNG(image);
		} catch (RuntimeException ex) {
			System.err.println("Boosts: could not make icon for " + skill + ": " + ex);
		}
		if (sprite != null) {
			SKILLS.put(skill, sprite);
		}
		return sprite;
	}

	private static Sprite load(String name) {
		try {
			final BufferedImage image = ImageUtil.loadImageResource(BoostImages.class, name);
			return image == null ? null : API.GetSpriteFromPNG(image);
		} catch (RuntimeException ex) {
			System.err.println("Boosts: could not read " + name + ": " + ex);
			return null;
		}
	}

	/** Fits the cache's full-size skill sprite, keeping its shape, into 16 x 16. */
	private static BufferedImage small(SoftwareSprite sprite) {
		final int width = sprite.width;
		final int height = sprite.height;
		if (width <= 0 || height <= 0 || sprite.pixels.length < width * height) {
			return null;
		}
		final BufferedImage source = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				final int pixel = sprite.pixels[y * width + x];
				source.setRGB(x, y, (pixel & 0xFFFFFF) == 0 ? 0 : 0xFF000000 | pixel);
			}
		}
		final double scale = Math.min((double) COMPACT_ICON / width, (double) COMPACT_ICON / height);
		final int scaledWidth = Math.max(1, (int) Math.round(width * scale));
		final int scaledHeight = Math.max(1, (int) Math.round(height * scale));
		final BufferedImage image = new BufferedImage(COMPACT_ICON, COMPACT_ICON, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		graphics.drawImage(source, (COMPACT_ICON - scaledWidth) / 2, (COMPACT_ICON - scaledHeight) / 2,
			scaledWidth, scaledHeight, null);
		graphics.dispose();
		return image;
	}
}
