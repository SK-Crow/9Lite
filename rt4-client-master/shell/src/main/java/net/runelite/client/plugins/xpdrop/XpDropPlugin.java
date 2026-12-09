/*
 * 9Lite XP drops (not RuneLite code).
 *
 * RuneLite's "XP Drop" plugin changes the drops the OSRS client draws: it hides
 * their skill icons and recolours the text when a combat prayer is on. This
 * client draws no experience drops at all, so this plugin draws RuneLite's
 * drops itself, the way a player sees them: the skill's own icon and the amount
 * gained, side by side, floating up the game view and fading out.
 *
 * The data is the shell's own `StatChanged` event, the same one the XP tracker
 * reads: each packet carries a skill's total experience, so a drop is the
 * difference from the last packet for that skill. The first packet for a skill
 * after a login is the account's loaded experience and is only the baseline, or
 * every login would show a drop for a whole session's experience. Skills past
 * Construction are not skills in this revision of the game (RuneLite's `Skill`
 * enum names that slot "Sailing"), so they are left out, as the tracker does.
 *
 * The icon is the cache's own skill sprite, read by
 * {@link net.runelite.client.ui.SkillSprites}; nothing is copied from RuneLite
 * or the game. Movement is frame-time based, so the drops rise at the same
 * speed whatever the frame rate, and the newest drop starts below the last one
 * so two gains in one tick are both readable.
 */
package net.runelite.client.plugins.xpdrop;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.ui.SkillSprites;
import rt4.Camera;
import rt4.PlayerList;
import rt4.Sprite;

@PluginDescriptor(
	name = "XP Drops",
	description = "Show experience gained as a skill icon and amount floating up the screen.",
	tags = {"experience", "levels", "xp", "xpdrop", "overlay"},
	configName = "xpdrop"
)
public final class XpDropPlugin extends Plugin implements OverlayPainter {
	/** {@code -D9lite.debugXpDrop=true} prints every drop and why one is skipped. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugXpDrop");

	/** Attack through Construction: the skills this revision of the game has. */
	private static final int CLASSIC_SKILLS = 23;

	/** RuneLite draws the amount in white and lets the font draw its shadow. */
	private static final Color TEXT_COLOR = Color.WHITE;

	/** Gap between the skill icon and its amount, in pixels. */
	private static final int ICON_GAP = 3;
	/** Vertical room a new drop starts below the last one, so drops do not overlap. */
	private static final int STACK_GAP = 18;
	/** How fast a drop rises, in pixels per second. */
	private static final double RISE_PIXELS_PER_SECOND = 30.0;
	/** A frame longer than this (a stall or a world load) moves the drops no further. */
	private static final double MAX_FRAME_SECONDS = 0.1;
	/** Only the newest drops are kept, so a burst cannot fill the view. */
	private static final int MAX_DROPS = 12;
	/**
	 * Where the drop column starts, a little past half the game view's height, so
	 * a drop is on screen for several seconds before it floats off the top.
	 */
	private static final double SPAWN_HEIGHT_FRACTION = 0.55;
	/** Range the display time is held to, so a stored value cannot hide every drop. */
	private static final int MIN_LIFETIME = 2;
	private static final int MAX_LIFETIME = 30;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Last experience seen per skill, -1 until the login's first packet. */
	private final int[] lastXp = new int[Skill.values().length];
	private final List<Drop> drops = new ArrayList<>();

	/** Last frame's time, for the rise; 0 until the first frame. */
	private long lastPaintNanos;

	public XpDropPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		reset();
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		reset();
	}

	private void reset() {
		if (DEBUG && !drops.isEmpty()) {
			System.out.println("xp-drop: reset, dropping " + drops.size() + " drop(s)");
		}
		for (int i = 0; i < lastXp.length; i++) {
			lastXp[i] = -1;
		}
		drops.clear();
		lastPaintNanos = 0L;
	}

	@Subscribe
	private void onGameStateChanged(GameStateChanged event) {
		// A world load also enters LOGGED_IN (and LOADING before it), so only the
		// states that mean the character is gone clear the baseline; otherwise the
		// next real gain after a region load would be taken as the baseline.
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST) {
			reset();
		}
	}

	@Subscribe
	private void onStatChanged(StatChanged event) {
		final Skill skill = event.getSkill();
		if (skill == null || skill.ordinal() >= CLASSIC_SKILLS) {
			return;
		}
		final int index = skill.ordinal();
		final int xp = event.getXp();
		final int last = lastXp[index];
		lastXp[index] = xp;
		if (last < 0) {
			if (DEBUG) {
				System.out.println("xp-drop: baseline " + skill + "=" + xp);
			}
			return;
		}
		if (xp <= last) {
			// A stat restore, a lamp spent on another skill, or the same packet
			// again: not a gain, so nothing floats.
			return;
		}
		addDrop(skill, xp - last);
	}

	private void addDrop(Skill skill, int gained) {
		// The newest drop starts below the last one, so gains close together read as
		// a column instead of landing on each other; the first one starts at the
		// spawn point.
		int y = spawnY();
		if (!drops.isEmpty()) {
			y = (int) Math.round(drops.get(drops.size() - 1).y) + STACK_GAP;
		}
		final int bottom = Camera.viewportY + Camera.viewportHeight - 4;
		if (Camera.viewportHeight > 0 && y > bottom) {
			y = bottom;
		}
		drops.add(new Drop(skill, gained, y));
		while (drops.size() > MAX_DROPS) {
			drops.remove(0);
		}
		if (DEBUG) {
			System.out.println("xp-drop: " + skill + " +" + gained + " at y=" + y
				+ " (viewport " + Camera.viewportX + "," + Camera.viewportY + " "
				+ Camera.viewportWidth + "x" + Camera.viewportHeight + ")");
		}
	}

	/** Where a new drop starts: a little past half way down the game view. */
	private static int spawnY() {
		if (Camera.viewportHeight <= 0) {
			return 0;
		}
		return Camera.viewportY + (int) Math.round(Camera.viewportHeight * SPAWN_HEIGHT_FRACTION);
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			if (DEBUG && !drops.isEmpty()) {
				System.out.println("xp-drop: no local player, dropping " + drops.size() + " drop(s)");
			}
			drops.clear();
			return;
		}
		if (drops.isEmpty()) {
			lastPaintNanos = 0L;
			return;
		}

		final long now = System.nanoTime();
		double seconds = lastPaintNanos == 0L ? 0.0 : (now - lastPaintNanos) / 1.0e9;
		lastPaintNanos = now;
		if (seconds > MAX_FRAME_SECONDS) {
			seconds = MAX_FRAME_SECONDS;
		}
		final double rise = RISE_PIXELS_PER_SECOND * seconds;

		final XpDropConfig config = configManager.getConfig(XpDropConfig.class);
		final boolean hideIcons = config.hideSkillIcons();
		final long lifetime = Math.max(MIN_LIFETIME, Math.min(MAX_LIFETIME, config.dropLifetime()))
			* 1000L;
		final int top = Camera.viewportY + 2;
		final long nowMillis = System.currentTimeMillis();

		final Iterator<Drop> iterator = drops.iterator();
		while (iterator.hasNext()) {
			final Drop drop = iterator.next();
			drop.y -= rise;
			if (drop.y < top || nowMillis - drop.born > lifetime) {
				if (DEBUG) {
					System.out.println("xp-drop: removed " + drop.skill + " +" + drop.gained + " y="
						+ Math.round(drop.y) + " top=" + top + " age=" + (nowMillis - drop.born)
						+ " lifetime=" + lifetime);
				}
				iterator.remove();
				continue;
			}
			draw(graphics, drop, hideIcons);
		}
	}

	/** One drop: the skill's icon, then the amount, right-aligned as a pair. */
	private static void draw(OverlayGraphics graphics, Drop drop, boolean hideIcons) {
		final String amount = formatXp(drop.gained);
		final Sprite icon = hideIcons ? null : SkillSprites.overlay(drop.skill);
		final int textWidth = graphics.textWidth(amount);
		final int iconWidth = icon == null ? 0 : icon.innerWidth + ICON_GAP;
		final int width = iconWidth + textWidth;

		int left = Camera.viewportX + (Camera.viewportWidth - width) / 2;
		final int baseline = (int) Math.round(drop.y);

		if (icon != null) {
			// The visible part of the sprite sits at its own offset inside the
			// buffer, and drawPixels adds that offset back, so it is subtracted
			// to land the icon where it was measured.
			final int iconTop = baseline - graphics.textHeight() / 2 - icon.innerHeight / 2;
			graphics.drawSprite(icon, left - icon.getXOffset(), iconTop - icon.getYOffset());
			left += iconWidth;
		}
		graphics.drawStringLeft(amount, left, baseline, TEXT_COLOR);
	}

	/** 12345 -> "12,345", with no locale to depend on. */
	static String formatXp(int xp) {
		final String value = Integer.toString(xp);
		final StringBuilder out = new StringBuilder(value.length() + 4);
		for (int i = 0; i < value.length(); i++) {
			if (i > 0 && (value.length() - i) % 3 == 0) {
				out.append(',');
			}
			out.append(value.charAt(i));
		}
		return out.toString();
	}

	/** One floating drop, raised a little every frame. */
	private static final class Drop {
		private final Skill skill;
		private final int gained;
		private double y;
		private final long born = System.currentTimeMillis();

		private Drop(Skill skill, int gained, double y) {
			this.skill = skill;
			this.gained = gained;
			this.y = y;
		}
	}
}
