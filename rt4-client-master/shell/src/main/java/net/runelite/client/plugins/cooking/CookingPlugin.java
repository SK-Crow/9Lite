/*
 * 9Lite cooking plugin (not RuneLite code).
 *
 * RuneLite's CookingPlugin, CookingSession, CookingOverlay and FermentTimer are
 * the behavioural reference: cooked and burnt food are counted from the game's
 * own chat lines, the panel sits at the top left of the game view with a green
 * "Cooking" title (red "NOT cooking" after three idle seconds), "Cooked:" and
 * "Burnt:" rows, and the session resets after "Reset stats" minutes. The
 * "Cooked:" row also shows actions per hour and the "Burnt:" row the burnt
 * percentage, as RuneLite's overlay does.
 *
 * 2009scape's cooking lines come from `StandardCookingPulse`, `PieCookingPulse`,
 * `PizzaCookingPulse` and `SinewCookingPulse`. Standard food says "You manage
 * to cook some ...", pie says "You successfully bake a delicious ...", pizza
 * says "You cook a delicious looking pizza.", sinew says "You dry a piece of
 * beef and extract the sinew.", and every burn starts "You accidentally burn".
 * RuneLite's other cooking prefixes are kept too, so the same lines count if
 * this server adds them.
 *
 * RuneLite takes actions per hour from the XP tracker; this client has no
 * XpTrackerService, so the session counts each cooked or burnt attempt itself.
 *
 * RuneLite triggers its wine ferment timer from the make-wine spot animation,
 * which 2009scape does not send. The timer is started here when a jug of
 * unfermented wine newly appears in the backpack while "Show wine ferment
 * timer" is on; the 13.8 second duration and red final three seconds match
 * RuneLite.
 */
package net.runelite.client.plugins.cooking;

import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.plugins.overlay.SkillingAnimations;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.Inv;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Cooking",
	description = "Show cooking statistics",
	tags = {"overlay", "skilling", "cook"},
	configName = CookingConfig.GROUP,
	// Match RuneLite: on by default (the descriptor has no enabledByDefault = false).
	enabledByDefault = true
)
public final class CookingPlugin extends Plugin implements OverlayPainter {
	/** Prints accepted cooking lines, session counts and wine timer starts. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugCooking");

	/** RuneLite's {@code InventoryID.INVENTORY}: the player's own backpack. */
	private static final int INVENTORY_ID = 93;
	/** 2009scape's jug of unfermented wine. */
	static final int UNFERMENTED_WINE = 1995;

	/** RuneLite's COOK_TIMEOUT: the title stays green this long after an action. */
	private static final int COOK_TIMEOUT_SECONDS = 3;

	private static final String[] COOK_PREFIXES = {
		"You successfully cook",
		"You successfully bake",
		"You successfully fry",
		"You manage to cook",
		"You roast a",
		"You spit-roast",
		"You cook",
		"Eventually the Jubbly",
		"You half-cook",
		"The undead meat is now cooked",
		"The undead chicken is now cooked",
		"You successfully scramble",
		"You dry a piece of meat",
		"You dry a piece of beef"
	};

	private static final String[] BURN_PREFIXES = {
		"You accidentally burn",
		"You burn the mushroom in the fire.",
		"Unfortunately the Jubbly",
		"You accidentally spoil"
	};

	private static final Color TITLE_COLOR = Color.GREEN;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);

	private static final int MARGIN = 8;
	private static final int PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final InfoBoxManager infoBoxManager;

	/** Null until the first cooked or burnt item; dropped on timeout or stop. */
	private Session session;

	/** RuneLite's FermentTimer, while a wine is fermenting. */
	private FermentTimer fermentTimer;
	/** Last seen backpack count of unfermented wine, to notice a new one. */
	private int lastWineCount;
	private boolean wineCountKnown;

	public CookingPlugin(ConfigManager configManager, OverlayLayer overlayLayer,
		InfoBoxManager infoBoxManager) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void startUp() {
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		if (infoBoxManager != null && fermentTimer != null) {
			infoBoxManager.removeInfoBox(fermentTimer);
		}
		fermentTimer = null;
		session = null;
		lastWineCount = 0;
		wineCountKnown = false;
	}

	@Subscribe
	private void onChatMessage(ChatMessage event) {
		handleMessage(event.getType(), event.getMessage());
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		final long now = System.currentTimeMillis();
		if (session != null && configManager != null) {
			final int timeoutMinutes = configManager.getConfig(CookingConfig.class).statTimeout();
			if (timeoutMinutes != 0 && now - session.lastCookingAction >= timeoutMinutes * 60_000L) {
				if (DEBUG) {
					System.out.println("Cooking: session reset after " + timeoutMinutes + " minute(s)");
				}
				session = null;
			}
		}
		updateWineTimer(now);
	}

	void handleMessage(ChatMessageType type, String message) {
		if (message == null || (type != ChatMessageType.SPAM
			&& type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.MESBOX)) {
			return;
		}
		final long now = System.currentTimeMillis();
		if (startsWithAny(message, COOK_PREFIXES)) {
			if (session == null) {
				session = new Session(now);
			}
			session.onCook(now);
			debug("cooked", message);
			return;
		}
		if (startsWithAny(message, BURN_PREFIXES)) {
			if (session == null) {
				session = new Session(now);
			}
			session.onBurn(now);
			debug("burnt", message);
		}
	}

	private static boolean startsWithAny(String message, String[] prefixes) {
		for (String prefix : prefixes) {
			if (message.startsWith(prefix)) {
				return true;
			}
		}
		return false;
	}

	private void debug(String what, String message) {
		if (DEBUG) {
			System.out.println("Cooking: " + what + " matched \"" + message + "\" cooked="
				+ session.cookAmount + " burnt=" + session.burnAmount
				+ " actions=" + session.actions);
		}
	}

	/** Starts or resets the wine timer when a jug of unfermented wine appears. */
	private void updateWineTimer(long now) {
		if (configManager == null || infoBoxManager == null) {
			return;
		}
		final boolean enabled = configManager.getConfig(CookingConfig.class).fermentTimer();
		final int count = unfermentedWineCount();
		if (!wineCountKnown) {
			wineCountKnown = true;
			lastWineCount = count;
		}
		if (!enabled) {
			if (fermentTimer != null) {
				infoBoxManager.removeInfoBox(fermentTimer);
				fermentTimer = null;
			}
			lastWineCount = count;
			return;
		}
		if (count > lastWineCount) {
			if (fermentTimer == null) {
				fermentTimer = new FermentTimer();
				infoBoxManager.addInfoBox(fermentTimer);
			}
			fermentTimer.reset(now);
			if (DEBUG) {
				System.out.println("Cooking: wine ferment timer started, count=" + count);
			}
		}
		lastWineCount = count;
		if (fermentTimer != null && !fermentTimer.activeAt(now)) {
			infoBoxManager.removeInfoBox(fermentTimer);
			fermentTimer = null;
		}
	}

	private static int unfermentedWineCount() {
		final Inv inv = (Inv) Inv.objectContainerCache.get(INVENTORY_ID);
		if (inv == null || inv.objectIds == null || inv.objectStackSizes == null) {
			return 0;
		}
		int count = 0;
		final int length = Math.min(inv.objectIds.length, inv.objectStackSizes.length);
		for (int slot = 0; slot < length; slot++) {
			if (inv.objectIds[slot] == UNFERMENTED_WINE) {
				count += Math.max(1, inv.objectStackSizes[slot]);
			}
		}
		return count;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null || session == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final boolean cooking = SkillingAnimations.isCooking(PlayerList.self.seqId)
			|| now - session.lastCookingAction < COOK_TIMEOUT_SECONDS * 1000L;
		final String title = titleFor(cooking);
		final Color titleColour = cooking ? TITLE_COLOR : Color.RED;

		final List<String[]> lines = lines(now);
		final int lineHeight = graphics.textHeight() + 2;
		int width = graphics.textWidth(title);
		for (String[] line : lines) {
			width = Math.max(width, graphics.textWidth(line[0]) + graphics.textWidth(line[1]) + 12);
		}
		width += PADDING * 2;
		final int height = PADDING * 2 + lineHeight * (1 + lines.size());
		final int x = Camera.viewportX + MARGIN;
		final int y = Camera.viewportY + MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		final int titleY = graphics.lineBottom(y + PADDING);
		graphics.drawStringCentred(title, x + width / 2, titleY, titleColour);
		int lineY = titleY + lineHeight;
		for (String[] line : lines) {
			graphics.drawStringLeft(line[0], x + PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(line[1], x + width - PADDING - graphics.textWidth(line[1]), lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	private List<String[]> lines(long now) {
		final List<String[]> lines = new ArrayList<>();
		if (session == null) {
			return lines;
		}
		final String cooked = session.cookAmount + (session.cookAmount >= 1
			? " (" + session.actionsPerHour(now) + "/hr)" : "");
		final String burnt = session.burnAmount + (session.burnAmount >= 1
			? " (" + formatPercent(session.burntPercentage()) + "%)" : "");
		lines.add(new String[]{"Cooked:", cooked});
		lines.add(new String[]{"Burnt:", burnt});
		return lines;
	}

	private static String titleFor(boolean cooking) {
		return cooking ? "Cooking" : "NOT cooking";
	}

	static String formatPercent(double percent) {
		return new DecimalFormat("#.#").format(percent);
	}

	/** RuneLite's CookingSession plus the action rate its overlay reads. */
	static final class Session {
		long start;
		long lastCookingAction;
		int cookAmount;
		int burnAmount;
		int actions;
		int actionsPerHour;
		long actionsPerHourAt;

		Session(long now) {
			start = now;
			lastCookingAction = now;
		}

		void onCook(long now) {
			lastCookingAction = now;
			cookAmount++;
			actions++;
		}

		void onBurn(long now) {
			lastCookingAction = now;
			burnAmount++;
			actions++;
		}

		double burntPercentage() {
			final int total = cookAmount + burnAmount;
			return total == 0 ? 0.0 : ((double) burnAmount / total) * 100.0;
		}

		/**
		 * The rate is worked out again at most once a second. The overlay paint runs
		 * every frame, and the value only needs to change on the clock.
		 */
		int actionsPerHour(long now) {
			if (now - actionsPerHourAt >= 1000L) {
				actionsPerHourAt = now;
				final long elapsed = now - start;
				actionsPerHour = (actions <= 0 || elapsed <= 0) ? 0
					: (int) ((double) actions * 3_600_000.0 / elapsed);
			}
			return actionsPerHour;
		}
	}

	/** Synthetic check for --cooking-test. */
	public static String cookingTestSummary() {
		final CookingPlugin plugin = new CookingPlugin(null, null, null);
		plugin.handleMessage(ChatMessageType.SPAM, "You burn the seaweed into soda ash.");
		final boolean ignoredBefore = plugin.session == null;
		plugin.handleMessage(ChatMessageType.PUBLICCHAT, "You manage to cook some shrimps.");
		plugin.handleMessage(ChatMessageType.SPAM, "You manage to cook some shrimps.");
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "You successfully bake a delicious meat pie.");
		plugin.handleMessage(ChatMessageType.MESBOX, "You cook a delicious looking pizza.");
		plugin.handleMessage(ChatMessageType.SPAM, "You dry a piece of beef and extract the sinew.");
		final boolean cooked = plugin.session != null && plugin.session.cookAmount == 4
			&& plugin.session.burnAmount == 0 && plugin.session.actions == 4;
		plugin.handleMessage(ChatMessageType.SPAM, "You accidentally burn some shrimps.");
		plugin.handleMessage(ChatMessageType.SPAM, "You accidentally burn the pie.");
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "You accidentally burn the pizza.");
		plugin.handleMessage(ChatMessageType.SPAM, "Unfortunately the Jubbly burns.");
		final boolean burnt = plugin.session != null && plugin.session.cookAmount == 4
			&& plugin.session.burnAmount == 4 && plugin.session.actions == 8;

		final long now = System.currentTimeMillis();
		plugin.session.start = now - 1_800_000L;
		final List<String[]> rows = plugin.lines(now);
		final boolean lines = rows.size() == 2
			&& "Cooked:".equals(rows.get(0)[0])
			&& "4 (16/hr)".equals(rows.get(0)[1])
			&& "Burnt:".equals(rows.get(1)[0])
			&& "4 (50%)".equals(rows.get(1)[1]);
		// The rate is cached for one second: paint runs every frame.
		plugin.session.actionsPerHourAt = now;
		plugin.session.actionsPerHour = 777;
		final boolean rateCached = "4 (777/hr)".equals(plugin.lines(now).get(0)[1]);

		final boolean title = "Cooking".equals(titleFor(true))
			&& "NOT cooking".equals(titleFor(false));

		final boolean animations = SkillingAnimations.isCooking(883)
			&& SkillingAnimations.isCooking(897)
			&& !SkillingAnimations.isCooking(879)
			&& !SkillingAnimations.isCooking(-1);

		// Timeout: a session older than the default five minutes is dropped.
		final java.io.File file = new java.io.File("9lite-cooking-test.json");
		file.delete();
		final ConfigManager configManager = new ConfigManager(file);
		final CookingPlugin timed = new CookingPlugin(configManager, null, null);
		timed.handleMessage(ChatMessageType.SPAM, "You manage to cook some shrimps.");
		final boolean seeded = timed.session != null;
		timed.session.lastCookingAction = System.currentTimeMillis() - 6 * 60_000L;
		timed.onGameTick(new GameTick());
		final boolean timeout = seeded && timed.session == null;
		// Reset stats 0 disables the timeout reset.
		configManager.setConfiguration(CookingConfig.GROUP, "statTimeout", 0);
		timed.handleMessage(ChatMessageType.SPAM, "You manage to cook some shrimps.");
		timed.session.lastCookingAction = System.currentTimeMillis() - 6 * 60_000L;
		timed.onGameTick(new GameTick());
		final boolean timeoutOff = timed.session != null;

		final FermentTimer ferment = new FermentTimer();
		ferment.reset(1000L);
		final boolean fermentOk = "13".equals(ferment.textAt(1000L))
			&& Color.WHITE.equals(ferment.colorAt(1000L))
			&& ferment.activeAt(1000L)
			&& Color.RED.equals(ferment.colorAt(12_000L))
			&& !ferment.activeAt(14_799L);

		// Wine trigger: a new unfermented wine in the backpack adds the box.
		final rt4.HashTable oldContainers = Inv.objectContainerCache;
		final InfoBoxManager boxes = new InfoBoxManager();
		boolean wineTrigger = false;
		try {
			Inv.objectContainerCache = new rt4.HashTable(32);
			final Inv inv = new Inv();
			inv.objectIds = new int[28];
			inv.objectStackSizes = new int[28];
			java.util.Arrays.fill(inv.objectIds, -1);
			Inv.objectContainerCache.put(inv, INVENTORY_ID);
			final CookingPlugin winePlugin = new CookingPlugin(configManager, null, boxes);
			winePlugin.onGameTick(new GameTick());
			final boolean quiet = boxes.getInfoBoxes().isEmpty();
			inv.objectIds[0] = UNFERMENTED_WINE;
			inv.objectStackSizes[0] = 1;
			winePlugin.onGameTick(new GameTick());
			final boolean added = boxes.getInfoBoxes().stream()
				.anyMatch(FermentTimer.class::isInstance);
			winePlugin.shutDown();
			wineTrigger = quiet && added && boxes.getInfoBoxes().isEmpty();
		} finally {
			Inv.objectContainerCache = oldContainers;
			file.delete();
		}

		return "messages=" + (ignoredBefore && cooked && burnt)
			+ " lines=" + lines + " rateCached=" + rateCached + " title=" + title + " animations=" + animations
			+ " timeout=" + (timeout && timeoutOff) + " ferment=" + fermentOk
			+ " wine=" + wineTrigger;
	}
}
