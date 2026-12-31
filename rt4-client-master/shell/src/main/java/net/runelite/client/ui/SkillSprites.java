/*
 * 9Lite skill sprites (not RuneLite code).
 *
 * RuneLite's skill icons are PNGs it ships. Those are Jagex artwork and are not
 * RuneLite's to license, so nothing is copied: the sprites are read at runtime
 * from the same sprite cache the game client itself displays, using the sprite
 * ids RuneLite's SpriteID assigns to the 2009 era sprite set.
 *
 * The XP tracker draws its icons into Swing, so it wants a BufferedImage; the
 * infoboxes draw in the game view, so they want a sprite. Both come from the
 * same SoftwareSprite, cached here once: the XP tracker converts it, the
 * infoboxes wrap it in a GL texture when the HD renderer is the one drawing.
 */
package net.runelite.client.ui;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import rt4.GlRenderer;
import rt4.GlSprite;
import rt4.InterfaceList;
import rt4.SoftwareSprite;
import rt4.Sprite;
import rt4.SpriteLoader;

public final class SkillSprites {
	private static final Map<Skill, SoftwareSprite> SOFTWARE = new EnumMap<>(Skill.class);
	private static final Map<Skill, Sprite> OVERLAY = new EnumMap<>(Skill.class);
	/** 9Lite: step 864. The renderer epoch the wrapped overlay sprites were built for. */
	private static int overlayEpoch = -1;
	/** 9Lite: step 946. The sprite provider the cached sprites came from. */
	private static Object softwareProvider;

	private SkillSprites() {
	}

	/** The skill's cache sprite, trimmed as the sprite cache stores it, or null. */
	public static SoftwareSprite software(Skill skill) {
		if (skill == null) {
			return null;
		}
		// 9Lite: step 946. A new sprite provider invalidates every cached sprite.
		if (softwareProvider != InterfaceList.spriteProvider) {
			SOFTWARE.clear();
			OVERLAY.clear();
			softwareProvider = InterfaceList.spriteProvider;
		}
		if (SOFTWARE.containsKey(skill)) {
			return SOFTWARE.get(skill);
		}
		final int spriteId = spriteId(skill);
		SoftwareSprite loaded = null;
		if (spriteId >= 0 && InterfaceList.spriteProvider != null) {
			try {
				loaded = SpriteLoader.loadSoftwareSprite(0, InterfaceList.spriteProvider, spriteId);
			} catch (RuntimeException ex) {
				loaded = null;
			}
		}
		// 9Lite: step 946. A failed load is not cached: the sprite cache may not
		// be ready yet, and the XP tracker retries each box until it has an icon.
		if (loaded != null) {
			SOFTWARE.put(skill, loaded);
		}
		return loaded;
	}

	/**
	 * The skill's sprite for drawing in the game view: the software sprite when
	 * the software renderer is on, and a GL texture wrapped around the same
	 * pixels when the HD renderer is. The wrap happens on first use, which is
	 * inside a frame, so the GL context exists by then.
	 */
	public static Sprite overlay(Skill skill) {
		if (skill == null) {
			return null;
		}
		if (overlayEpoch != GlRenderer.spriteEpoch) {
			OVERLAY.clear();
			overlayEpoch = GlRenderer.spriteEpoch;
		}
		if (OVERLAY.containsKey(skill)) {
			return OVERLAY.get(skill);
		}
		final SoftwareSprite software = software(skill);
		if (software == null) {
			return null;
		}
		Sprite sprite = software;
		if (GlRenderer.enabled && GlRenderer.gl != null) {
			try {
				sprite = new GlSprite(software);
			} catch (RuntimeException ex) {
				// A texture that cannot be built leaves the box without an icon
				// rather than stopping the frame.
				sprite = software;
			}
		}
		OVERLAY.put(skill, sprite);
		return sprite;
	}

	public static int spriteId(Skill skill) {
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
