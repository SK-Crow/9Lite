/*
 * 9Lite Random Events plugin (not RuneLite code).
 *
 * RuneLite's RandomEventPlugin is the behavioural reference: it notifies when
 * a random-event NPC interacts with the local player, and removes the
 * Talk-to/Dismiss options from random-event NPCs that are not the player's
 * current event. 9Lite has no InteractingChanged event, so every game tick it
 * scans the NPC list for a random-event NPC whose faceEntity points at the
 * local player (the server p2add's the player's client index, 32768 + index,
 * in the NPC face-entity mask). The player-facing check mirrors RuneLite's
 * condition that the player is not interacting with that NPC. The first event
 * detected in a session is notified if its chosen option is on; later events
 * share RuneLite's 150-tick notification cooldown. Menu filtering runs on
 * PostMenuSort, after the client has sorted its rows and before it draws them.
 */
package net.runelite.client.plugins.randomevents;

import java.awt.TrayIcon;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Text;
import rt4.JagString;
import rt4.MiniMenu;
import rt4.NpcList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Random Events",
	description = "Notify when random events appear and remove talk/dismiss options on events that aren't yours",
	tags = {"random", "event", "notification", "menu"},
	configName = RandomEventConfig.GROUP,
	enabledByDefault = false
)
public final class RandomEventPlugin extends Plugin
{
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugRandomEvents");
	/** RuneLite's cooldown between two random-event notifications, in game ticks. */
	static final int RANDOM_EVENT_TIMEOUT = 150;
	private static final int PLAYER_CLIENT_INDEX_OFFSET = 32768;

	private final ConfigManager configManager;
	private final EventBus eventBus;
	private int tickCount;
	private int lastNotificationTick = -RANDOM_EVENT_TIMEOUT;
	private int currentRandomEventIndex = -1;

	public RandomEventPlugin(ConfigManager configManager, EventBus eventBus)
	{
		this.configManager = configManager;
		this.eventBus = eventBus;
	}

	@Override
	public void startUp()
	{
		reset();
	}

	@Override
	public void shutDown()
	{
		reset();
	}

	private void reset()
	{
		tickCount = 0;
		lastNotificationTick = -RANDOM_EVENT_TIMEOUT;
		currentRandomEventIndex = -1;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST)
		{
			reset();
		}
		else if (state == GameState.LOADING)
		{
			currentRandomEventIndex = -1;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickCount++;
		if (configManager == null || PlayerList.self == null)
		{
			return;
		}
		// RuneLite keeps currentRandomEvent until the NPC despawns; an index
		// whose NPC is gone or has changed to a non-event NPC is stale here.
		if (currentRandomEventIndex >= 0 && !isEventNpcAt(currentRandomEventIndex))
		{
			currentRandomEventIndex = -1;
		}
		if (currentRandomEventIndex >= 0)
		{
			return;
		}
		final int index = findInteractingEventNpc();
		if (index < 0)
		{
			return;
		}
		final rt4.Npc npc = NpcList.npcs[index];
		final String name = npc.type.name == null ? null : npc.type.name.toString();
		detect(index, npc.type.id, name);
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (event.getNpc() != null && event.getNpc().getIndex() == currentRandomEventIndex)
		{
			currentRandomEventIndex = -1;
		}
	}

	@Subscribe
	public void onPostMenuSort(PostMenuSort event)
	{
		if (configManager == null)
		{
			return;
		}
		final RandomEventConfig config = config();
		if (config == null || !config.removeMenuOptions())
		{
			return;
		}
		removeOtherEventMenuOptions(config.removeMenuOptions());
	}

	private static boolean isEventNpcAt(int index)
	{
		if (index < 0 || index >= NpcList.npcs.length)
		{
			return false;
		}
		final rt4.Npc npc = NpcList.npcs[index];
		return npc != null && npc.type != null && RandomEvent.forNpcId(npc.type.id) != null;
	}

	private static int findInteractingEventNpc()
	{
		if (PlayerList.self == null || PlayerList.selfId < 0)
		{
			return -1;
		}
		final int selfFace = PlayerList.self.faceEntity;
		for (int i = 0; i < NpcList.npcs.length; i++)
		{
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null || RandomEvent.forNpcId(npc.type.id) == null)
			{
				continue;
			}
			if (isPlayerInteraction(npc.faceEntity, PlayerList.selfId, selfFace, i))
			{
				return i;
			}
		}
		return -1;
	}

	/**
	 * Whether an NPC's face-entity value points at the local player and the
	 * player is not facing that NPC, RuneLite's interaction condition.
	 */
	static boolean isPlayerInteraction(int faceEntity, int selfId, int selfFaceEntity, int npcIndex)
	{
		return selfId >= 0 && faceEntity == PLAYER_CLIENT_INDEX_OFFSET + selfId
			&& selfFaceEntity != npcIndex;
	}

	/**
	 * Records the event NPC at an index. Returns the notification message when
	 * one fires, or null when the event is unknown, the cooldown blocks it, or
	 * the chosen notification option is off.
	 */
	String detect(int index, int npcId, String npcName)
	{
		final RandomEvent event = RandomEvent.forNpcId(npcId);
		if (event == null)
		{
			return null;
		}
		currentRandomEventIndex = index;
		if (tickCount - lastNotificationTick <= RANDOM_EVENT_TIMEOUT)
		{
			if (DEBUG)
			{
				System.out.println("RandomEvents: " + event.getNpcName() + " (" + npcId
					+ ") at index " + index + " blocked by cooldown");
			}
			return null;
		}
		lastNotificationTick = tickCount;
		if (!shouldNotify(config(), event))
		{
			if (DEBUG)
			{
				System.out.println("RandomEvents: " + event.getNpcName() + " (" + npcId
					+ ") at index " + index + " (notify off)");
			}
			return null;
		}
		final String message = messageFor(npcName == null || npcName.isEmpty()
			? event.getNpcName() : npcName);
		if (eventBus != null)
		{
			eventBus.post(new NotificationFired(Notification.ON, message, TrayIcon.MessageType.INFO));
		}
		if (DEBUG)
		{
			System.out.println("RandomEvents: notify " + message + " (" + npcId + ") at index " + index);
		}
		return message;
	}

	/** Clears the current event when its NPC index despawns; for the synthetic check. */
	void despawned(int index)
	{
		if (index == currentRandomEventIndex)
		{
			currentRandomEventIndex = -1;
		}
	}

	/** Advances the tick counter without a client; for the synthetic check. */
	void tickForTest()
	{
		tickCount++;
	}

	int currentEventIndex()
	{
		return currentRandomEventIndex;
	}

	static String messageFor(String npcName)
	{
		return "Random event spawned: " + (npcName == null ? "" : npcName);
	}

	static boolean shouldNotify(RandomEventConfig config, RandomEvent event)
	{
		if (config == null || event == null)
		{
			return false;
		}
		if (specificEnabled(config, event))
		{
			return true;
		}
		return config.notifyAllEvents();
	}

	static boolean specificEnabled(RandomEventConfig config, RandomEvent event)
	{
		if (config == null || event == null)
		{
			return false;
		}
		switch (event)
		{
			case SANDWICH_LADY:
				return config.notifySandwich();
			case GENIE:
				return config.notifyGenie();
			case CERTER:
				return config.notifyCerters();
			case MYSTERIOUS_OLD_MAN:
				return config.notifyMoM();
			case DRILL_DEMON:
				return config.notifyDemon();
			case EVIL_BOB:
				return config.notifyBob();
			case DRUNKEN_DWARF:
				return config.notifyDwarf();
			case RICK_TURPENTINE:
				return config.notifyTurpentine();
			case FREAKY_FORESTER:
				return config.notifyForester();
			case PILLORY_GUARD:
				return config.notifyPillory();
			case QUIZ_MASTER:
				return config.notifyQuiz();
			default:
				return false;
		}
	}

	/**
	 * Whether a menu row is a Talk-to/Dismiss option on a random-event NPC
	 * that is not the player's current event. Priority attack rows carry +2000
	 * in the action code, so the code is normalised first.
	 */
	static boolean shouldRemoveMenuOption(int actionCode, String option, int npcIndex,
		int currentRandomEventIndex, int npcId, boolean removeMenuOptions)
	{
		if (!removeMenuOptions || npcIndex == currentRandomEventIndex)
		{
			return false;
		}
		if (RandomEvent.forNpcId(npcId) == null)
		{
			return false;
		}
		return isEventOption(actionCode, option);
	}

	static boolean isEventOption(int actionCode, String option)
	{
		int code = actionCode >= 2000 ? actionCode - 2000 : actionCode;
		if (code != MiniMenu.NPC_ACTION_1 && code != MiniMenu.NPC_ACTION_2
			&& code != MiniMenu.NPC_ACTION_3 && code != MiniMenu.NPC_ACTION_4
			&& code != MiniMenu.NPC_ACTION_5)
		{
			return false;
		}
		final String plain = option == null ? "" : Text.removeTags(option);
		return "Talk-to".equals(plain) || "Dismiss".equals(plain);
	}

	private void removeOtherEventMenuOptions(boolean removeMenuOptions)
	{
		final int size = MiniMenu.size;
		if (size <= 0)
		{
			return;
		}
		final boolean[] drop = new boolean[size];
		boolean any = false;
		for (int i = 0; i < size; i++)
		{
			final int action = MiniMenu.actions[i];
			final String option = text(MiniMenu.ops[i]);
			if (!isEventOption(action, option))
			{
				continue;
			}
			final int npcIndex = (int) MiniMenu.keys[i];
			if (npcIndex < 0 || npcIndex >= NpcList.npcs.length)
			{
				continue;
			}
			final rt4.Npc npc = NpcList.npcs[npcIndex];
			if (npc == null || npc.type == null)
			{
				continue;
			}
			if (!shouldRemoveMenuOption(action, option, npcIndex, currentRandomEventIndex,
				npc.type.id, removeMenuOptions))
			{
				continue;
			}
			drop[i] = true;
			any = true;
			if (DEBUG)
			{
				final String name = npc.type.name == null ? "" : npc.type.name.toString();
				System.out.println("RandomEvents: removed " + Text.removeTags(option) + " for "
					+ name + " (" + npc.type.id + ") at index " + npcIndex);
			}
		}
		if (!any)
		{
			return;
		}
		final JagString[] ops = new JagString[size];
		final JagString[] bases = new JagString[size];
		final short[] actions = new short[size];
		final int[] cursors = new int[size];
		final long[] keys = new long[size];
		final int[] args1 = new int[size];
		final int[] args2 = new int[size];
		int n = 0;
		for (int i = 0; i < size; i++)
		{
			if (!drop[i])
			{
				ops[n] = MiniMenu.ops[i];
				bases[n] = MiniMenu.opBases[i];
				actions[n] = MiniMenu.actions[i];
				cursors[n] = MiniMenu.cursors[i];
				keys[n] = MiniMenu.keys[i];
				args1[n] = MiniMenu.intArgs1[i];
				args2[n] = MiniMenu.intArgs2[i];
				n++;
			}
		}
		for (int i = 0; i < n; i++)
		{
			MiniMenu.ops[i] = ops[i];
			MiniMenu.opBases[i] = bases[i];
			MiniMenu.actions[i] = actions[i];
			MiniMenu.cursors[i] = cursors[i];
			MiniMenu.keys[i] = keys[i];
			MiniMenu.intArgs1[i] = args1[i];
			MiniMenu.intArgs2[i] = args2[i];
		}
		MiniMenu.size = n;
	}

	private RandomEventConfig config()
	{
		return configManager == null ? null : configManager.getConfig(RandomEventConfig.class);
	}

	private static String text(JagString string)
	{
		return string == null ? "" : string.toString();
	}

	/** Runs the pure-logic checks without a client, scene or overlay. */
	public static String randomEventsTestSummary()
	{
		final java.io.File file = new java.io.File("9lite-random-events-test.json");
		file.delete();
		try
		{
			final ConfigManager configManager = new ConfigManager(file);
			final RandomEventConfig config = configManager.getConfig(RandomEventConfig.class);

			final boolean ids = RandomEvent.mappedIds() == 41
				&& RandomEvent.forNpcId(956) == RandomEvent.DRUNKEN_DWARF
				&& RandomEvent.forNpcId(2476) == RandomEvent.RICK_TURPENTINE
				&& RandomEvent.forNpcId(410) == RandomEvent.MYSTERIOUS_OLD_MAN
				&& RandomEvent.forNpcId(407) == RandomEvent.STRANGE_PLANT
				&& RandomEvent.forNpcId(408) == RandomEvent.STRANGE_PLANT
				&& RandomEvent.forNpcId(2463) == RandomEvent.EVIL_CHICKEN
				&& RandomEvent.forNpcId(2468) == RandomEvent.EVIL_CHICKEN
				&& RandomEvent.forNpcId(438) == RandomEvent.TREE_SPIRIT
				&& RandomEvent.forNpcId(443) == RandomEvent.TREE_SPIRIT
				&& RandomEvent.forNpcId(419) == RandomEvent.ZOMBIE
				&& RandomEvent.forNpcId(424) == RandomEvent.ZOMBIE
				&& RandomEvent.forNpcId(425) == RandomEvent.SHADE
				&& RandomEvent.forNpcId(430) == RandomEvent.SHADE
				&& RandomEvent.forNpcId(3206) == RandomEvent.CANDLELIGHT
				&& RandomEvent.forNpcId(2479) == null
				&& RandomEvent.forNpcId(1) == null;

			final boolean names = "Drunken Dwarf".equals(RandomEvent.DRUNKEN_DWARF.getNpcName())
				&& "Sandwich lady".equals(RandomEvent.SANDWICH_LADY.getNpcName())
				&& "Mysterious Old Man".equals(RandomEvent.MYSTERIOUS_OLD_MAN.getNpcName())
				&& "Strange Plant".equals(RandomEvent.STRANGE_PLANT.getNpcName())
				&& "Priest".equals(RandomEvent.CANDLELIGHT.getNpcName());

			final boolean defaults = config.removeMenuOptions()
				&& !config.notifyAllEvents()
				&& !config.notifyBob() && !config.notifyCerters() && !config.notifyDemon()
				&& !config.notifyDwarf() && !config.notifyForester() && !config.notifyGenie()
				&& !config.notifyMoM() && !config.notifyPillory() && !config.notifyQuiz()
				&& !config.notifySandwich() && !config.notifyTurpentine()
				&& !shouldNotify(config, RandomEvent.DRUNKEN_DWARF)
				&& !shouldNotify(config, RandomEvent.EVIL_CHICKEN);

			boolean options = true;
			int keyed = 0;
			for (RandomEvent event : RandomEvent.values())
			{
				final String key = event.getConfigKey();
				if (key == null)
				{
					if (specificEnabled(config, event))
					{
						options = false;
					}
					continue;
				}
				keyed++;
				configManager.setConfiguration(RandomEventConfig.GROUP, key, "true");
				if (!specificEnabled(config, event) || !shouldNotify(config, event))
				{
					options = false;
				}
				for (RandomEvent other : RandomEvent.values())
				{
					if (other != event && specificEnabled(config, other))
					{
						options = false;
					}
				}
				configManager.unsetConfiguration(RandomEventConfig.GROUP, key);
			}
			options &= keyed == 11
				&& "notifyDwarf".equals(RandomEvent.DRUNKEN_DWARF.getConfigKey())
				&& "notifyTurpentine".equals(RandomEvent.RICK_TURPENTINE.getConfigKey())
				&& "notifyMoM".equals(RandomEvent.MYSTERIOUS_OLD_MAN.getConfigKey())
				&& RandomEvent.EVIL_CHICKEN.getConfigKey() == null;

			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyAll", "true");
			final boolean notifyAll = shouldNotify(config, RandomEvent.EVIL_CHICKEN)
				&& shouldNotify(config, RandomEvent.STRANGE_PLANT)
				&& shouldNotify(config, RandomEvent.RIVER_TROLL)
				&& shouldNotify(config, RandomEvent.SANDWICH_LADY)
				&& shouldNotify(config, RandomEvent.DRUNKEN_DWARF);
			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyAll", "false");
			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyDwarf", "true");
			final boolean specificWins = shouldNotify(config, RandomEvent.DRUNKEN_DWARF)
				&& !shouldNotify(config, RandomEvent.GENIE)
				&& "Random event spawned: Drunken Dwarf".equals(
					RandomEventPlugin.messageFor("Drunken Dwarf"));

			final boolean interaction = isPlayerInteraction(32768 + 5, 5, -1, 42)
				&& !isPlayerInteraction(32768 + 5, 5, 42, 42)
				&& !isPlayerInteraction(32768 + 6, 5, -1, 42)
				&& !isPlayerInteraction(-1, 5, -1, 42)
				&& !isPlayerInteraction(32768, -1, -1, 42);

			final boolean menu = shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Talk-to", 7, -1, 956, true)
				&& shouldRemoveMenuOption(MiniMenu.NPC_ACTION_5, "Dismiss", 7, 3, 956, true)
				&& shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1 + 2000, "Talk-to", 7, -1, 956, true)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Talk-to", 7, 7, 956, true)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Attack", 7, -1, 956, true)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Talk-to", 7, -1, 1, true)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Talk-to", 7, -1, 956, false)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_EXAMINE, "Talk-to", 7, -1, 956, true)
				&& !shouldRemoveMenuOption(MiniMenu.NPC_ACTION_1, "Examine", 7, -1, 956, true)
				&& !isEventOption(MiniMenu.NPC_ACTION_1, "Trade");

			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyGenie", "true");
			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyDwarf", "true");
			final EventBus eventBus = new EventBus();
			final Capture capture = new Capture();
			eventBus.register(capture);
			final RandomEventPlugin plugin = new RandomEventPlugin(configManager, eventBus);
			plugin.startUp();
			plugin.tickForTest();
			final String first = plugin.detect(10, 956, "Drunken Dwarf");
			final boolean currentSet = plugin.currentEventIndex() == 10;
			plugin.despawned(10);
			final boolean despawned = plugin.currentEventIndex() == -1;
			plugin.detect(11, 409, "Genie");
			final int blockedCount = capture.messages.size();
			plugin.despawned(11);
			for (int i = 0; i < RANDOM_EVENT_TIMEOUT; i++)
			{
				plugin.tickForTest();
			}
			final String boundary = plugin.detect(12, 409, "Genie");
			plugin.despawned(12);
			plugin.tickForTest();
			final String second = plugin.detect(13, 409, "Genie");
			final boolean debounce = "Random event spawned: Drunken Dwarf".equals(first)
				&& currentSet && despawned
				&& blockedCount == 1
				&& boundary == null
				&& "Random event spawned: Genie".equals(second);

			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyDwarf", "false");
			plugin.shutDown();
			plugin.startUp();
			plugin.tickForTest();
			final String quiet = plugin.detect(20, 956, "Drunken Dwarf");
			configManager.setConfiguration(RandomEventConfig.GROUP, "notifyDwarf", "true");
			plugin.shutDown();
			plugin.startUp();
			plugin.tickForTest();
			final String afterReset = plugin.detect(20, 956, "Drunken Dwarf");
			final boolean notify = quiet == null
				&& "Random event spawned: Drunken Dwarf".equals(afterReset)
				&& capture.messages.size() == 3
				&& "Random event spawned: Drunken Dwarf".equals(capture.messages.get(0))
				&& "Random event spawned: Genie".equals(capture.messages.get(1))
				&& "Random event spawned: Drunken Dwarf".equals(capture.messages.get(2))
				&& capture.channelOk;
			plugin.shutDown();
			eventBus.unregister(capture);

			return "ids=" + ids + " names=" + names + " defaults=" + defaults
				+ " options=" + options + " notifyAll=" + notifyAll
				+ " specific=" + specificWins + " interaction=" + interaction
				+ " menu=" + menu + " debounce=" + debounce + " notify=" + notify;
		}
		finally
		{
			file.delete();
		}
	}

	private static final class Capture
	{
		private final java.util.List<String> messages = new java.util.ArrayList<>();
		private boolean channelOk = true;

		@Subscribe
		public void onNotificationFired(NotificationFired event)
		{
			messages.add(event.getMessage());
			if (event.getNotification() != Notification.ON
				|| event.getType() != TrayIcon.MessageType.INFO)
			{
				channelOk = false;
			}
		}
	}
}
