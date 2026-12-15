/*
 * 9Lite boosts plugin (not RuneLite code).
 *
 * RuneLite's BoostsPlugin and BoostsOverlay are the behavioural reference. The
 * idea is the same: the client is told each skill's boosted level, so a skill
 * whose boosted level is above its base is boosted, and because a boost decays a
 * point at a time on a fixed cycle the panel can say when the next point goes and
 * when the next restoration from a drain arrives.
 *
 * RuneLite's rule, kept here: a boost point is lost every 100 game ticks, which
 * is 60 seconds on this server's 600 ms tick, and the countdown starts again when
 * `StatChanged` reports a level one lower than before. A drain works the same way
 * with one higher. RuneLite also has a Preserve-prayer branch for its 150-tick
 * cycle; 2009scape has no Preserve prayer, so that branch is left out.
 *
 * The panel is RuneLite's layout in this client's raster: the next decays and
 * restorations first ("Next + restore in 43s"), then one line per boosted skill
 * with the level in green, yellow as the boost nears its end (RuneLite's
 * threshold) and red for a drain, narrowed by the Display boosts setting.
 *
 * The compact panel is RuneLite's CompactBoostsOverlay: a 16 pixel icon, the
 * boosted level (or relative change), and the two buff/debuff images with
 * their countdown in seconds. Both it and the countdown infoboxes use
 * RuneLite's own buffed/debuffed images through BoostImages.
 *
 * The threshold notification follows RuneLite's rule: when a stat update takes a
 * boost from above the Boost threshold to at or below it, the plugin posts
 * "<Skill> level is getting low!" through the notification event. The Notify on
 * boost threshold switch is a boolean here because 9Lite has the one on-screen
 * notice channel.
 */
package net.runelite.client.plugins.boosts;

import java.awt.Color;
import java.awt.TrayIcon;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.PlayerList;
import rt4.Sprite;

@PluginDescriptor(
	name = "Boosts Information",
	description = "Show combat and/or skill boost information",
	tags = {"combat", "notifications", "skilling", "overlay"},
	configName = BoostsConfig.GROUP
)
public final class BoostsPlugin extends Plugin implements OverlayPainter {
	/** Prints each stat update, to check the boosts against a live world. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugBoosts");

	/** The skills RuneLite treats as boostable combat skills. */
	private static final Set<Skill> BOOSTABLE_COMBAT_SKILLS = EnumSet.of(
		Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC);

	/** RuneLite's boostable skilling skills, less its Sail skill (not in 2009). */
	private static final Set<Skill> BOOSTABLE_NON_COMBAT_SKILLS = EnumSet.of(
		Skill.MINING, Skill.AGILITY, Skill.SMITHING, Skill.HERBLORE, Skill.FISHING, Skill.THIEVING,
		Skill.COOKING, Skill.CRAFTING, Skill.FIREMAKING, Skill.FLETCHING, Skill.WOODCUTTING,
		Skill.RUNECRAFT, Skill.SLAYER, Skill.FARMING, Skill.CONSTRUCTION, Skill.HUNTER);

	/** RuneLite's cycle: a boost loses one point every 100 game ticks. */
	private static final int CHANGE_TICKS = 100;

	/** One game tick is 600 ms on this server, so 100 ticks is 60 seconds. */
	private static final int MILLIS_PER_TICK = 600;

	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BOOSTED_COLOR = Color.GREEN;
	private static final Color NEARLY_GONE_COLOR = Color.YELLOW;
	private static final Color DRAINED_COLOR = new Color(238, 51, 51);
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	/** RuneLite's CompactBoostsOverlay layout: 16 px icon, 2 px gap, 22 px text column. */
	private static final int COMPACT_ICON = 16;
	private static final int COMPACT_H_PADDING = 2;
	private static final int COMPACT_V_PADDING = 1;
	private static final int COMPACT_TEXT_WIDTH = 22;
	private static final Color COMPACT_URGENT_COLOR = Color.RED.brighter();

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final InfoBoxManager infoBoxManager;
	private final EventBus eventBus;

	/** The boxes this plugin owns, so a disable takes exactly them away. */
	private final List<InfoBox> infoBoxes = new ArrayList<>();

	/** The last boosted and base level seen for each skill, -1 until the first update. */
	private final int[] boostedLevels = new int[Skill.values().length];
	private final int[] baseLevels = new int[Skill.values().length];

	/** The plugin's own tick count, started when the plugin is. */
	private int tick;
	/** The tick of the last point of decay and of the last restoration, or -1. */
	private int lastChangeDown = -1;
	private int lastChangeUp = -1;

	public BoostsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, InfoBoxManager infoBoxManager,
		EventBus eventBus) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.infoBoxManager = infoBoxManager;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp() {
		reset();
		overlayLayer.addPainter(this);
		addInfoBoxes();
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		removeInfoBoxes();
		reset();
	}

	/**
	 * RuneLite's layout: one box per skill that can be boosted, plus the two
	 * countdowns. Every box is added once and hides itself with render(), which
	 * is how RuneLite's indicators work too - the box only shows while the skill
	 * it belongs to is actually boosted.
	 */
	private void addInfoBoxes() {
		infoBoxes.add(new StatChangeIndicator(true, this));
		infoBoxes.add(new StatChangeIndicator(false, this));
		final Set<Skill> skills = EnumSet.noneOf(Skill.class);
		skills.addAll(BOOSTABLE_COMBAT_SKILLS);
		skills.addAll(BOOSTABLE_NON_COMBAT_SKILLS);
		for (Skill skill : skills) {
			infoBoxes.add(new BoostIndicator(skill, this));
		}
		for (InfoBox infoBox : infoBoxes) {
			infoBoxManager.addInfoBox(infoBox);
		}
		System.out.println("Boosts: " + infoBoxes.size() + " infoboxes registered");
	}

	private void removeInfoBoxes() {
		for (InfoBox infoBox : infoBoxes) {
			infoBoxManager.removeInfoBox(infoBox);
		}
		infoBoxes.clear();
	}

	BoostsConfig config() {
		return configManager.getConfig(BoostsConfig.class);
	}

	/** Whether the Display boosts setting puts this skill in the panel and boxes. */
	boolean showsSkill(Skill skill) {
		return shows(skill, config().displayBoosts());
	}

	int boostedLevel(Skill skill) {
		return boostedLevels[skill.ordinal()];
	}

	int baseLevel(Skill skill) {
		return baseLevels[skill.ordinal()];
	}

	/**
	 * Ticks left until the next decay, or -1 before the first one. RuneLite's
	 * StatChangeIndicator counts down whatever the Next buff change setting says;
	 * that setting only decides whether the panel spells the countdown out.
	 */
	int changeDownTicks() {
		return changeTicks(lastChangeDown);
	}

	int changeUpTicks() {
		return changeTicks(lastChangeUp);
	}

	private int changeTicks(int lastChange) {
		if (lastChange < 0) {
			return -1;
		}
		return Math.max(0, CHANGE_TICKS - (tick - lastChange));
	}

	private void reset() {
		for (int i = 0; i < boostedLevels.length; i++) {
			boostedLevels[i] = -1;
			baseLevels[i] = -1;
		}
		tick = 0;
		lastChangeDown = -1;
		lastChangeUp = -1;
	}

	@Subscribe
	private void onStatChanged(StatChanged event) {
		final Skill skill = event.getSkill();
		if (skill == null || !isBoostable(skill)) {
			return;
		}
		final int index = skill.ordinal();
		final int last = boostedLevels[index];
		final int current = event.getBoostedLevel();
		final int real = event.getLevel();

		// RuneLite's rule: a point lost starts the decay countdown, a point
		// regained starts the restoration countdown.
		if (last != -1 && current == last - 1) {
			lastChangeDown = tick;
		}
		if (last != -1 && current == last + 1) {
			lastChangeUp = tick;
		}
		boostedLevels[index] = current;
		baseLevels[index] = real;

		// RuneLite's threshold notice: the boost crosses from above the
		// threshold to at or below it on a stat update.
		final BoostsConfig config = config();
		final int boostThreshold = config.boostThreshold();
		final int lastBoost = last - real;
		final int boost = current - real;
		if (config.notifyOnBoost() && boost <= boostThreshold && boostThreshold < lastBoost) {
			if (DEBUG) {
				System.out.println("Boosts: threshold notice for " + skill);
			}
			eventBus.post(new NotificationFired(Notification.ON,
				skill.getName() + " level is getting low!", TrayIcon.MessageType.INFO));
		}

		if (DEBUG) {
			System.out.println("Boosts: " + skill + " " + current + "/" + real);
		}
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		tick++;
	}

	@Subscribe
	private void onGameStateChanged(GameStateChanged event) {
		// After a hop or a logout the countdowns are in an undefined state, as
		// RuneLite notes in its own handler.
		lastChangeDown = -1;
		lastChangeUp = -1;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final BoostsConfig config = config();
		if (config.displayPanel()) {
			paintPanel(graphics, config);
		}
		if (config.compactDisplay()) {
			paintCompact(graphics, config);
		}
	}

	private void paintPanel(OverlayGraphics graphics, BoostsConfig config) {
		final List<String[]> lines = new ArrayList<>();
		final List<Color> colours = new ArrayList<>();

		final int nextDown = ticksUntil(lastChangeDown, config.displayNextBuffChange());
		final int nextUp = ticksUntil(lastChangeUp, config.displayNextDebuffChange());
		if (nextDown >= 0) {
			lines.add(new String[]{"Next + restore in", seconds(nextDown)});
			colours.add(TEXT_COLOR);
		}
		if (nextUp >= 0) {
			lines.add(new String[]{"Next - restore in", seconds(nextUp)});
			colours.add(TEXT_COLOR);
		}

		final Set<Skill> shown = shownSkills(config.displayBoosts());
		for (Skill skill : shown) {
			final int index = skill.ordinal();
			final int boosted = boostedLevels[index];
			final int base = baseLevels[index];
			if (boosted < 0 || base < 0 || boosted == base) {
				continue;
			}
			final int boost = boosted - base;
			final Color colour = boost < 0 ? DRAINED_COLOR
				: boost <= config.boostThreshold() ? NEARLY_GONE_COLOR : BOOSTED_COLOR;

			String value;
			if (config.useRelativeBoost()) {
				value = (boost > 0 ? "+" : "") + boost;
			} else {
				value = boosted + "/" + base;
			}
			lines.add(new String[]{skill.getName(), value});
			colours.add(colour);
		}

		if (lines.isEmpty()) {
			return;
		}

		final int lineHeight = graphics.textHeight() + 2;
		int width = 0;
		for (String[] line : lines) {
			width = Math.max(width, graphics.textWidth(line[0]) + graphics.textWidth(line[1]) + 12);
		}
		width += PANEL_PADDING * 2;
		final int height = PANEL_PADDING * 2 + lineHeight * lines.size();
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// The game font's y is the bottom of the line, not its top, or the whole block
		// bleeds out of the top of the panel.
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		for (int i = 0; i < lines.size(); i++) {
			final String[] line = lines.get(i);
			final Color colour = colours.get(i);
			graphics.drawStringLeft(line[0], x + PANEL_PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(line[1], x + width - PANEL_PADDING - graphics.textWidth(line[1]),
				lineY, colour);
			lineY += lineHeight;
		}
	}

	/**
	 * RuneLite's CompactBoostsOverlay: one row per boosted skill with its small
	 * skill icon, the boosted level or relative change, and then the debuff and
	 * buff icons with the countdown in seconds. Drawn without a panel box, as
	 * RuneLite's Overlay does.
	 */
	private void paintCompact(OverlayGraphics graphics, BoostsConfig config) {
		final Set<Skill> shown = shownSkills(config.displayBoosts());
		final int nextUp = ticksUntil(lastChangeUp, config.displayNextDebuffChange());
		final int nextDown = ticksUntil(lastChangeDown, config.displayNextBuffChange());
		int rows = 0;
		for (Skill skill : shown) {
			final int boosted = boostedLevels[skill.ordinal()];
			final int base = baseLevels[skill.ordinal()];
			if (boosted >= 0 && base >= 0 && boosted != base) {
				rows++;
			}
		}
		if (nextUp >= 0) {
			rows++;
		}
		if (nextDown >= 0) {
			rows++;
		}
		if (rows == 0) {
			return;
		}

		final int textHeight = graphics.textHeight();
		final int rowHeight = Math.max(COMPACT_ICON, textHeight) + COMPACT_V_PADDING;
		final int height = rows * rowHeight;
		final int x = Camera.viewportX + PANEL_MARGIN;
		int rowY = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);
		for (Skill skill : shown) {
			final int boosted = boostedLevels[skill.ordinal()];
			final int base = baseLevels[skill.ordinal()];
			if (boosted < 0 || base < 0 || boosted == base) {
				continue;
			}
			final int boost = boosted - base;
			final Color colour = boost < 0 ? DRAINED_COLOR
				: boost <= config.boostThreshold() ? NEARLY_GONE_COLOR : BOOSTED_COLOR;
			final String text = config.useRelativeBoost()
				? (boost > 0 ? "+" : "") + boost
				: Integer.toString(boosted);
			drawCompactRow(graphics, BoostImages.skill(skill), text, colour, x, rowY, textHeight);
			rowY += rowHeight;
		}
		if (nextUp >= 0) {
			drawCompactRow(graphics, BoostImages.debuffedSmall(), secondsValue(nextUp),
				nextUp < 10 ? COMPACT_URGENT_COLOR : Color.WHITE, x, rowY, textHeight);
			rowY += rowHeight;
		}
		if (nextDown >= 0) {
			drawCompactRow(graphics, BoostImages.buffedSmall(), secondsValue(nextDown),
				nextDown < 10 ? COMPACT_URGENT_COLOR : Color.WHITE, x, rowY, textHeight);
		}
	}

	private static void drawCompactRow(OverlayGraphics graphics, Sprite image, String text, Color colour,
		int x, int y, int textHeight) {
		if (image != null) {
			graphics.drawSprite(image, x, y);
		}
		final int iconWidth = image == null ? COMPACT_ICON : image.width;
		final int textX = x + iconWidth + COMPACT_H_PADDING + COMPACT_TEXT_WIDTH - graphics.textWidth(text);
		final int textTop = y + Math.max(0, (COMPACT_ICON - (textHeight + 1)) / 2);
		graphics.drawStringLeft(text, textX, graphics.lineBottom(textTop), colour, true);
	}

	/**
	 * Ticks left until the next change of this kind, or -1 when it should not be
	 * shown. RuneLite restarts an ALWAYS countdown that has run out; the same rule
	 * is applied here so the line keeps moving while the setting asks for it.
	 */
	private int ticksUntil(int lastChange, BoostsConfig.DisplayChangeMode mode) {
		if (lastChange < 0 || mode == BoostsConfig.DisplayChangeMode.NEVER) {
			return -1;
		}
		if (mode == BoostsConfig.DisplayChangeMode.BOOSTED && !anyBoosted()) {
			return -1;
		}
		final int left = CHANGE_TICKS - (tick - lastChange);
		if (left <= 0) {
			if (mode == BoostsConfig.DisplayChangeMode.ALWAYS) {
				return CHANGE_TICKS;
			}
			return -1;
		}
		return left;
	}

	/** RuneLite's getChangeTime: ticks to a rounded "43s". */
	private static String seconds(int ticks) {
		return secondsValue(ticks) + "s";
	}

	/** RuneLite's getChangeTime in whole seconds, as the compact panel prints it. */
	private static String secondsValue(int ticks) {
		final long millis = (long) ticks * MILLIS_PER_TICK;
		return Long.toString((millis + 500) / 1000);
	}

	private boolean anyBoosted() {
		for (int i = 0; i < boostedLevels.length; i++) {
			if (boostedLevels[i] >= 0 && baseLevels[i] >= 0 && boostedLevels[i] != baseLevels[i]) {
				return true;
			}
		}
		return false;
	}

	private static Set<Skill> shownSkills(BoostsConfig.DisplayBoosts display) {
		final Set<Skill> shown = EnumSet.noneOf(Skill.class);
		switch (display) {
			case COMBAT:
				shown.addAll(BOOSTABLE_COMBAT_SKILLS);
				break;
			case NON_COMBAT:
				shown.addAll(BOOSTABLE_NON_COMBAT_SKILLS);
				break;
			case BOTH:
				shown.addAll(BOOSTABLE_COMBAT_SKILLS);
				shown.addAll(BOOSTABLE_NON_COMBAT_SKILLS);
				break;
			default:
				break;
		}
		return shown;
	}

	private static boolean shows(Skill skill, BoostsConfig.DisplayBoosts display) {
		return shownSkills(display).contains(skill);
	}

	private static boolean isBoostable(Skill skill) {
		return BOOSTABLE_COMBAT_SKILLS.contains(skill) || BOOSTABLE_NON_COMBAT_SKILLS.contains(skill);
	}
}
