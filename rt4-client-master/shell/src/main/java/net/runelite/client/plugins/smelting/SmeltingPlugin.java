/*
 * 9Lite smelting plugin (not RuneLite code).
 *
 * RuneLite's SmeltingPlugin, SmeltingSession and SmeltingOverlay are the
 * behavioural reference: bars are counted from the game's own "You retrieve a
 * bar of ..." chat line, cannonballs from the cannonball messages, the red
 * "NOT smelting" title reads the local player's animation, and the small panel
 * sits at the top left of the game view with the counts and actions per hour.
 *
 * 2009scape's own lines differ from OSRS in two places, so the port follows the
 * server this client talks to (`SmeltingPulse.java` and
 * `AmmoMouldOnFurnace.kt`):
 *
 * - The Varrock armour line is "The magic of the Varrock armour enables you to
 *   smelt 2 bars at the same time." and still adds one to the bar count, as
 *   RuneLite's own Varrock message does.
 * - Cannonballs have no "You remove the cannonballs from the mould" line here;
 *   the server sends "The molten metal cools slowly to form 4 cannonballs." and
 *   then puts the balls in the backpack. The count is taken from that line.
 *
 * RuneLite takes its Actions/hr from the XP tracker; this client has no
 * XpTrackerService, so the session counts each successful smelt message itself.
 * The panel shows the same rows as RuneLite's: Bars, Cannonballs and, once more
 * than two actions are in, Actions/hr.
 */
package net.runelite.client.plugins.smelting;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.plugins.overlay.SkillingAnimations;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Smelting",
	description = "Show Smelting stats",
	tags = {"overlay", "skilling"},
	configName = SmeltingConfig.GROUP,
	// Match RuneLite: on by default (the descriptor has no enabledByDefault = false).
	enabledByDefault = true
)
public final class SmeltingPlugin extends Plugin implements OverlayPainter
{
	/** Prints accepted smelt lines and the session counts, for a live check. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugSmelting");

	/** 2009scape's cannonball line, e.g. "... to form 4 cannonballs.". */
	private static final Pattern CANNONBALLS_PATTERN = Pattern.compile(".* to form (\\d+) cannonballs\\.");

	private static final String BAR_PREFIX = "You retrieve a bar of";
	private static final String VARROCK_PREFIX = "The magic of the Varrock armour enables you to smelt 2 bars at the same time.";

	/** RuneLite's idle grace: the title stays green for 7 s after the last bar. */
	private static final int SMELT_TIMEOUT_SECONDS = 7;

	private static final Color TITLE_COLOR = Color.GREEN;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);

	private static final int MARGIN = 8;
	private static final int PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	/** Null until the first smelt of the session; dropped on timeout or stop. */
	private Session session;

	public SmeltingPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp()
	{
		if (overlayLayer != null)
		{
			overlayLayer.addPainter(this);
		}
	}

	@Override
	public void shutDown()
	{
		if (overlayLayer != null)
		{
			overlayLayer.removePainter(this);
		}
		session = null;
	}

	@Subscribe
	private void onChatMessage(ChatMessage event)
	{
		handleMessage(event.getType(), event.getMessage());
	}

	@Subscribe
	private void onGameTick(GameTick event)
	{
		if (session == null || configManager == null)
		{
			return;
		}
		final long timeout = configManager.getConfig(SmeltingConfig.class).statTimeout() * 60_000L;
		if (System.currentTimeMillis() - session.lastItemSmelted >= timeout)
		{
			if (DEBUG)
			{
				System.out.println("Smelting: session reset after " + configManager.getConfig(SmeltingConfig.class).statTimeout() + " minute(s)");
			}
			session = null;
		}
	}

	private void handleMessage(ChatMessageType type, String message)
	{
		if (message == null || (type != ChatMessageType.SPAM && type != ChatMessageType.GAMEMESSAGE))
		{
			return;
		}
		if (message.startsWith(BAR_PREFIX))
		{
			if (session == null)
			{
				session = new Session();
			}
			session.onBar();
			debug("bar", message);
			return;
		}
		if (message.startsWith(VARROCK_PREFIX))
		{
			if (session == null)
			{
				session = new Session();
			}
			// RuneLite counts the Varrock message as a bar, not a second action.
			session.onVarrockBar();
			debug("varrock", message);
			return;
		}
		final Matcher matcher = CANNONBALLS_PATTERN.matcher(message);
		if (matcher.matches())
		{
			final int amount;
			try
			{
				amount = Integer.parseInt(matcher.group(1));
			}
			catch (NumberFormatException ex)
			{
				return;
			}
			if (amount <= 0)
			{
				return;
			}
			if (session == null)
			{
				session = new Session();
			}
			session.onCannonBalls(amount);
			debug("cannonballs", message);
		}
	}

	private void debug(String what, String message)
	{
		if (DEBUG)
		{
			System.out.println("Smelting: " + what + " matched \"" + message + "\" bars="
				+ session.barsSmelted + " cannonballs=" + session.cannonBallsSmelted
				+ " actions=" + session.actions);
		}
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (PlayerList.self == null || session == null)
		{
			return;
		}
		final boolean smelting = SkillingAnimations.isSmelting(PlayerList.self.seqId)
			|| System.currentTimeMillis() - session.lastItemSmelted < SMELT_TIMEOUT_SECONDS * 1000L;
		final String title = titleFor(smelting);
		final Color titleColour = smelting ? TITLE_COLOR : Color.RED;

		final List<String[]> lines = lines();
		if (lines.isEmpty())
		{
			return;
		}

		final int lineHeight = graphics.textHeight() + 2;
		int width = graphics.textWidth(title);
		for (String[] line : lines)
		{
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
		for (String[] line : lines)
		{
			graphics.drawStringLeft(line[0], x + PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(line[1], x + width - PADDING - graphics.textWidth(line[1]), lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	private List<String[]> lines()
	{
		final List<String[]> lines = new ArrayList<>();
		if (session == null || session.actions <= 0)
		{
			return lines;
		}
		if (session.barsSmelted > 0)
		{
			lines.add(new String[]{"Bars:", Integer.toString(session.barsSmelted)});
		}
		if (session.cannonBallsSmelted > 0)
		{
			lines.add(new String[]{"Cannonballs:", Integer.toString(session.cannonBallsSmelted)});
		}
		if (session.actions > 2)
		{
			lines.add(new String[]{"Actions/hr:", Integer.toString(session.actionsPerHour())});
		}
		return lines;
	}

	private static String titleFor(boolean smelting)
	{
		return smelting ? "Smelting" : "NOT smelting";
	}

	/** Synthetic check for --smelting-test. */
	public static String smeltingTestSummary()
	{
		final SmeltingPlugin plugin = new SmeltingPlugin(null, null);
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "You place the required ores and attempt to create a bar of Bronze.");
		final boolean ignoredBefore = plugin.session == null;
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "You retrieve a bar of bronze.");
		plugin.handleMessage(ChatMessageType.SPAM, "You retrieve a bar of iron.");
		// A public chat line that happens to start the same way must be ignored.
		plugin.handleMessage(ChatMessageType.PUBLICCHAT, "You retrieve a bar of steel.");
		// The Varrock armour line adds a bar but is not a second action.
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE,
			"The magic of the Varrock armour enables you to smelt 2 bars at the same time.");
		final boolean bars = plugin.session != null && plugin.session.barsSmelted == 3
			&& plugin.session.actions == 2;
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "The molten metal cools slowly to form 4 cannonballs.");
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "The molten metal cools slowly to form 0 cannonballs.");
		final boolean cannonballs = plugin.session != null && plugin.session.cannonBallsSmelted == 4
			&& plugin.session.actions == 3;
		plugin.handleMessage(ChatMessageType.GAMEMESSAGE, "You retrieve a bar of mithril.");
		final boolean lines = plugin.session != null && plugin.session.actions == 4
			&& plugin.lines().size() == 3
			&& "Bars:".equals(plugin.lines().get(0)[0])
			&& "4".equals(plugin.lines().get(0)[1])
			&& "Cannonballs:".equals(plugin.lines().get(1)[0])
			&& "4".equals(plugin.lines().get(1)[1])
			&& "Actions/hr:".equals(plugin.lines().get(2)[0]);
		// The rate is cached for one second: paint runs every frame.
		plugin.session.actionsPerHourAt = System.currentTimeMillis();
		plugin.session.actionsPerHour = 12345;
		final boolean rateCached = "12345".equals(plugin.lines().get(2)[1]);

		final boolean title = "Smelting".equals(titleFor(true))
			&& "NOT smelting".equals(titleFor(false));

		final boolean animations = SkillingAnimations.isSmelting(3243)
			&& SkillingAnimations.isSmelting(827)
			&& SkillingAnimations.isSmelting(899)
			&& !SkillingAnimations.isSmelting(879)
			&& !SkillingAnimations.isSmelting(-1);

		// Timeout: a session older than the configured minutes is dropped on the tick.
		final java.io.File file = new java.io.File("9lite-smelting-test.json");
		file.delete();
		final ConfigManager configManager = new ConfigManager(file);
		final SmeltingPlugin timed = new SmeltingPlugin(configManager, null);
		timed.handleMessage(ChatMessageType.GAMEMESSAGE, "You retrieve a bar of bronze.");
		final boolean seeded = timed.session != null;
		timed.session.lastItemSmelted = System.currentTimeMillis() - 6 * 60_000L;
		timed.onGameTick(new GameTick());
		final boolean timeout = seeded && timed.session == null;
		file.delete();

		return "bars=" + (ignoredBefore && bars) + " cannonballs=" + cannonballs
			+ " lines=" + lines + " rateCached=" + rateCached + " title=" + title
			+ " animations=" + animations + " timeout=" + timeout;
	}

	/** RuneLite's SmeltingSession: counts, actions and the last smelt's time. */
	private static final class Session
	{
		private final long start = System.currentTimeMillis();
		private long lastItemSmelted = start;
		private int barsSmelted;
		private int cannonBallsSmelted;
		private int actions;
		private int actionsPerHour;
		private long actionsPerHourAt;

		private void onBar()
		{
			barsSmelted++;
			actions++;
			lastItemSmelted = System.currentTimeMillis();
		}

		private void onVarrockBar()
		{
			barsSmelted++;
			lastItemSmelted = System.currentTimeMillis();
		}

		private void onCannonBalls(int amount)
		{
			cannonBallsSmelted += amount;
			actions++;
			lastItemSmelted = System.currentTimeMillis();
		}

		/**
		 * The rate is worked out again at most once a second. The overlay paint runs
		 * every frame, and the value only needs to change on the clock.
		 */
		private int actionsPerHour()
		{
			final long now = System.currentTimeMillis();
			if (now - actionsPerHourAt >= 1000L)
			{
				actionsPerHourAt = now;
				final long elapsed = now - start;
				actionsPerHour = elapsed <= 0 ? 0 : (int) (actions * 3_600_000L / elapsed);
			}
			return actionsPerHour;
		}
	}
}
