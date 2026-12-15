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
import net.runelite.api.events.GameTick;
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

	/** RuneLite's default amount color; the font draws its own shadow. */
	private static final Color DEFAULT_TEXT_COLOR = Color.WHITE;

	/** Gap between the skill icon and its amount, in pixels. */
	private static final int ICON_GAP = 3;
	/** Vertical room a new drop takes above the last one, so drops do not overlap. */
	private static final int STACK_GAP = 18;
	/**
	 * The game view the original drops were designed against: 765x503, where the
	 * saved view is 512x334. The drop speed and travel below are given at this
	 * height and scaled with the view, which is how the original drops behave:
	 * they are faster and travel further on a bigger game view.
	 */
	private static final double REFERENCE_VIEW_HEIGHT = 503.0;
	/**
	 * How fast a drop rises, in pixels per second at the reference view height
	 * (60 px/s, the speed a vanilla-mimicking XP drop plugin uses by default).
	 */
	private static final double RISE_PIXELS_PER_SECOND = 60.0;
	/**
	 * How far a drop travels before it goes, in pixels at the reference view
	 * height: 120 px, two seconds of the rise above.
	 */
	private static final double TRAVEL_PIXELS = 120.0;
	/** A frame longer than this (a stall or a world load) moves the drops no further. */
	private static final double MAX_FRAME_SECONDS = 0.1;
	/** Only the newest drops are kept, so a burst cannot fill the view. */
	private static final int MAX_DROPS = 12;
	/**
	 * How far above the bottom of the game view the drop column sits, in pixels at
	 * the reference view height. The original drops appear at the bottom centre of
	 * the game view, above the chat box, not in the middle of it.
	 */
	private static final int BOTTOM_MARGIN = 20;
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

	/** The last real gain, repeated by RuneLite's fake XP drop delay. */
	private Skill lastSkill;
	private int lastGained;
	private int fakeTickCounter;
	private boolean hasDropped;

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
		lastSkill = null;
		lastGained = 0;
		fakeTickCounter = 0;
		hasDropped = false;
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
		lastSkill = skill;
		lastGained = xp - last;
		hasDropped = true;
		addDrop(skill, lastGained);
	}

	/**
	 * RuneLite's fake XP drop: after a real gain, repeat it every N ticks until
	 * the next real gain resets the counter. A delay of 0 turns it off.
	 */
	@Subscribe
	private void onGameTick(GameTick event) {
		final int delay = configManager.getConfig(XpDropConfig.class).fakeXpDropDelay();
		if (delay <= 0 || lastSkill == null || lastGained <= 0) {
			return;
		}
		if (hasDropped) {
			hasDropped = false;
			fakeTickCounter = 0;
			return;
		}
		fakeTickCounter++;
		if (!fakeDropDue(delay, fakeTickCounter)) {
			return;
		}
		addDrop(lastSkill, lastGained);
	}

	/** Whether this tick is one of RuneLite's fake-drop ticks. */
	static boolean fakeDropDue(int delay, int tickCounter) {
		return delay > 0 && tickCounter > 0 && tickCounter % delay == 0;
	}

	private void addDrop(Skill skill, int gained) {
		// The newest drop arrives at the bottom of the column and the older ones
		// move up by its height, the way the original drops stack above each other.
		for (int i = 0; i < drops.size(); i++) {
			drops.get(i).y -= STACK_GAP;
		}
		drops.add(new Drop(skill, gained, anchorY()));
		while (drops.size() > MAX_DROPS) {
			drops.remove(0);
		}
		if (DEBUG) {
			final Drop newest = drops.get(drops.size() - 1);
			System.out.println("xp-drop: " + skill + " +" + gained + " at y=" + Math.round(newest.y)
				+ " travel=" + Math.round(TRAVEL_PIXELS * viewScale())
				+ " rise=" + Math.round(RISE_PIXELS_PER_SECOND * viewScale()) + " px/s"
				+ " (viewport " + Camera.viewportX + "," + Camera.viewportY + " "
				+ Camera.viewportWidth + "x" + Camera.viewportHeight + ")");
		}
	}

	/**
	 * Where a new drop starts: the bottom centre of the game view, just above the
	 * bottom edge, which is where the original drops appear. The margin grows with
	 * the view so the column keeps the same look on a tall HD window.
	 */
	private static int anchorY() {
		if (Camera.viewportHeight <= 0) {
			return 0;
		}
		final int margin = (int) Math.round(BOTTOM_MARGIN * viewScale());
		final int baseline = Camera.viewportY + Camera.viewportHeight - margin;
		final int lowest = Camera.viewportY + Camera.viewportHeight - 4;
		return Math.min(baseline, lowest);
	}

	/**
	 * 1.0 on the 503 px game view the original drops were made for, above that on
	 * a taller view. The rise and the travel both use it.
	 */
	private static double viewScale() {
		if (Camera.viewportHeight <= 0) {
			return 1.0;
		}
		return Math.max(0.5, Camera.viewportHeight / REFERENCE_VIEW_HEIGHT);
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
		final double scale = viewScale();
		final double rise = RISE_PIXELS_PER_SECOND * scale * seconds;
		final double travel = TRAVEL_PIXELS * scale;

		final XpDropConfig config = configManager.getConfig(XpDropConfig.class);
		final boolean hideIcons = config.hideSkillIcons();
		final Color textColor = textColor(config);
		final long lifetime = Math.max(MIN_LIFETIME, Math.min(MAX_LIFETIME, config.dropLifetime()))
			* 1000L;
		final int top = Camera.viewportY + 2;
		final long nowMillis = System.currentTimeMillis();

		final Iterator<Drop> iterator = drops.iterator();
		while (iterator.hasNext()) {
			final Drop drop = iterator.next();
			drop.y -= rise;
			final double travelled = drop.startY - drop.y;
			if (drop.y < top || travelled >= travel || nowMillis - drop.born > lifetime) {
				if (DEBUG) {
					System.out.println("xp-drop: removed " + drop.skill + " +" + drop.gained + " y="
						+ Math.round(drop.y) + " top=" + top + " travelled=" + Math.round(travelled)
						+ "/" + Math.round(travel) + " age=" + (nowMillis - drop.born)
						+ " lifetime=" + lifetime);
				}
				iterator.remove();
				continue;
			}
			draw(graphics, drop, hideIcons, textColor);
		}
	}

	/** RuneLite's standard color, or white when the setting has no value. */
	static Color textColor(XpDropConfig config) {
		final Color color = config.standardColor();
		return color == null ? DEFAULT_TEXT_COLOR : color;
	}

	/** One drop: the skill's icon, then the amount, right-aligned as a pair. */
	private static void draw(OverlayGraphics graphics, Drop drop, boolean hideIcons, Color textColor) {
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
		graphics.drawStringLeft(amount, left, baseline, textColor);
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
		/** Where the drop started, so its travel can be measured against the limit. */
		private final double startY;
		private double y;
		private final long born = System.currentTimeMillis();

		private Drop(Skill skill, int gained, double y) {
			this.skill = skill;
			this.gained = gained;
			this.startY = y;
			this.y = y;
		}
	}
}
