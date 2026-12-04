/*
 * 9Lite timers plugin (not RuneLite code).
 *
 * RuneLite's timers plugin draws a countdown box for each timed effect it can
 * see. On this client the effects live on the server, and the only thing the
 * client learns about them is what the server says in chat: the drink message,
 * a warning 30 seconds before the end, and the expiry message. Those three lines
 * are the whole signal, so they are what this plugin reads - it never guesses a
 * duration it has not been told the start of.
 *
 * Durations and messages are 2009scape's own, from the server's consumables
 * table and its potion tick (`Consumables.java`, `Player.tick`):
 *
 * | Potion | Effect | Time |
 * |---|---|---|
 * | antifire potion / antifire mix | `dragonfire:immunity` | 6:00 |
 * | antipoison | `poison:immunity` | 1:30 |
 * | antipoison+ | `poison:immunity` | 9:00 |
 * | antipoison++ | `poison:immunity` | 12:00 |
 * | super antipoison | `poison:immunity` | 6:00 |
 * | sanfew serum | `poison:immunity` | 1:30 |
 * | antidote+ mix | `poison:immunity` | 9:00 |
 * | antip supermix | `poison:immunity` | 6:00 |
 *
 * The boxes are the infobox chassis, so they sit with the other boxes in the
 * game view, in the order the player put them in.
 *
 * Not ported: RuneLite's boss, spell and miscellaneous sections (stamina,
 * teleblock, home teleport, vengeance, god wars, nightmare zone), which this
 * client has no signal for, and the "restore potion" and "overload" timers.
 */
package net.runelite.client.plugins.timers;

import java.util.Locale;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Timers",
	description = "Shows antifire and antipoison timers",
	tags = {"timer", "antifire", "antipoison", "potion", "infobox"},
	configName = TimersConfig.GROUP
)
public final class TimersPlugin extends Plugin
{
	private static final String DRINK_PREFIX = "You drink some of your ";
	private static final String WARNING_PREFIX = "You have 30 seconds remaining on your ";
	private static final String EXPIRY_PREFIX = "Your ";

	/** A game tick is 600 ms, so a minute is 100 ticks. */
	private static final int TICKS_PER_MINUTE = 100;
	/** The server's warning arrives with 30 seconds left, which is 50 ticks. */
	private static final int WARNING_TICKS = 50;

	private static final int ANTIFIRE_ITEM = 2452;
	private static final int ANTIFIRE_MIX_ITEM = 11505;
	private static final int ANTIPOISON_ITEM = 2446;
	private static final int ANTIPOISON_PLUS_ITEM = 5943;
	private static final int ANTIPOISON_PLUS_PLUS_ITEM = 5952;
	private static final int SUPER_ANTIPOISON_ITEM = 2448;
	private static final int SANFEW_ITEM = 10925;
	private static final int ANTIDOTE_PLUS_MIX_ITEM = 11501;
	private static final int ANTIP_SUPERMIX_ITEM = 11473;

	private final ConfigManager configManager;
	private final InfoBoxManager infoBoxManager;

	private TimerBox antifire;
	private TimerBox antipoison;

	public TimersPlugin(ConfigManager configManager, InfoBoxManager infoBoxManager)
	{
		this.configManager = configManager;
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void startUp()
	{
		antifire = new TimerBox("Antifire", ANTIFIRE_ITEM);
		antipoison = new TimerBox("Antipoison", ANTIPOISON_ITEM);
	}

	@Override
	public void shutDown()
	{
		if (antifire != null)
		{
			infoBoxManager.removeInfoBox(antifire);
		}
		if (antipoison != null)
		{
			infoBoxManager.removeInfoBox(antipoison);
		}
		antifire = null;
		antipoison = null;
	}

	/** Prints when a warning or expiry line is matched, so a log can show these branches live. */
	private static void debugMatch(String what, String name)
	{
		if (Boolean.getBoolean("9lite.debugEvents"))
		{
			System.out.println("timers: " + what + " matched \"" + name + "\"");
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.SPAM && type != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		// The warning and expiry lines arrive wrapped in colour tags and end in a
		// trailing space, so the raw text never matches the prefixes below. Strip
		// the tags and the padding first (RuneLite's plugins do the same).
		final String message = Text.removeTags(event.getMessage()).trim();
		if (message == null || antifire == null)
		{
			return;
		}
		if (message.startsWith(DRINK_PREFIX))
		{
			final String name = message.substring(DRINK_PREFIX.length()).toLowerCase(Locale.ROOT);
			drink(name);
		}
		else if (message.startsWith(WARNING_PREFIX))
		{
			final String name = message.substring(WARNING_PREFIX.length()).toLowerCase(Locale.ROOT);
			if (name.startsWith("antifire"))
			{
				antifire.setRemaining(WARNING_TICKS);
				debugMatch("warning", name);
			}
			else if (name.startsWith("antipoison"))
			{
				antipoison.setRemaining(WARNING_TICKS);
				debugMatch("warning", name);
			}
		}
		else if (message.startsWith(EXPIRY_PREFIX) && message.endsWith(" has expired."))
		{
			final String name = message.substring(EXPIRY_PREFIX.length()).toLowerCase(Locale.ROOT);
			if (name.startsWith("antifire"))
			{
				stop(antifire);
				debugMatch("expiry", name);
			}
			else if (name.startsWith("antipoison") || name.startsWith("poison immunity"))
			{
				// This server ends antipoison with "Your poison immunity has expired."
				// rather than naming the potion, so the bare "antipoison" test misses it.
				stop(antipoison);
				debugMatch("expiry", name);
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (antifire == null)
		{
			return;
		}
		if (antifire.running() && !antifire.tick())
		{
			stop(antifire);
		}
		if (antipoison.running() && !antipoison.tick())
		{
			stop(antipoison);
		}
	}

	/** Starts the timer the potion's own effect starts on the server. */
	private void drink(String name)
	{
		if (name.contains("antifire"))
		{
			final boolean mix = name.contains("mix");
			start(true, mix ? ANTIFIRE_MIX_ITEM : ANTIFIRE_ITEM, 6 * TICKS_PER_MINUTE);
		}
		else if (name.contains("antipoison"))
		{
			if (name.contains("++"))
			{
				start(false, ANTIPOISON_PLUS_PLUS_ITEM, 12 * TICKS_PER_MINUTE);
			}
			else if (name.contains("+"))
			{
				start(false, ANTIPOISON_PLUS_ITEM, 9 * TICKS_PER_MINUTE);
			}
			else if (name.contains("super"))
			{
				start(false, SUPER_ANTIPOISON_ITEM, 6 * TICKS_PER_MINUTE);
			}
			else
			{
				start(false, ANTIPOISON_ITEM, 90);
			}
		}
		else if (name.contains("sanfew"))
		{
			start(false, SANFEW_ITEM, 90);
		}
		else if (name.contains("antip supermix"))
		{
			start(false, ANTIP_SUPERMIX_ITEM, 6 * TICKS_PER_MINUTE);
		}
		else if (name.contains("antidote+"))
		{
			start(false, ANTIDOTE_PLUS_MIX_ITEM, 9 * TICKS_PER_MINUTE);
		}
	}

	/**
	 * Starts a box, keeping the one on screen when the same potion is drunk again,
	 * and giving it the new potion's icon when a stronger dose takes over.
	 */
	private void start(boolean fire, int itemId, int ticks)
	{
		final TimersConfig config = configManager.getConfig(TimersConfig.class);
		if (fire ? !config.showAntiFire() : !config.showAntiPoison())
		{
			return;
		}
		TimerBox box = fire ? antifire : antipoison;
		if (box == null)
		{
			return;
		}
		if (box.itemId() != itemId)
		{
			infoBoxManager.removeInfoBox(box);
			box = new TimerBox(fire ? "Antifire" : "Antipoison", itemId);
			if (fire)
			{
				antifire = box;
			}
			else
			{
				antipoison = box;
			}
		}
		box.start(ticks);
		infoBoxManager.addInfoBox(box);
	}

	private void stop(TimerBox box)
	{
		box.stop();
		infoBoxManager.removeInfoBox(box);
	}
}
