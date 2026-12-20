/*
 * 9Lite Examine plugin (not RuneLite code).
 *
 * RuneLite's ExaminePlugin is the behavioural reference. After an item is
 * examined, it adds one chat line with the item's Grand Exchange average and
 * high-alchemy value:
 *
 *   Price of 5 x Bronze bar: GE average 250 HA value 300
 *
 * With a stack of 2 or more the total is followed by the per-item value in
 * parentheses. Coins are skipped, as in RuneLite. RT4 sends the examine
 * response as chat type 27 (ChatMessageType.ITEM_EXAMINE) in RuneLite, while
 * 2009scape sends it as a game message (type 0); both are accepted. The ground
 * item examine row is action 1002 and an item inside a component (backpack,
 * bank) is action 1006, whose key is the item id and whose int arguments are
 * the slot and component id. For a stack of 100000 or more RT4 answers the
 * examine itself without a server packet, so no price line is queued.
 *
 * The price line is added as a game message (type 0): 2009scape's chatbox
 * script does not draw type 27 lines on this cache, while RuneLite adds its
 * line as ChatMessageType.ITEM_EXAMINE. The plugin still accepts an examine
 * reply of either type, so it works with both servers.
 *
 * The plugin has no settings in RuneLite and is on by default.
 */
package net.runelite.client.plugins.examine;

import java.util.ArrayDeque;
import java.util.Deque;
import net.runelite.api.ChatMessageType;
import net.runelite.api.MenuAction;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.QuantityFormatter;
import rt4.Component;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.ObjType;
import rt4.ObjTypeList;

@PluginDescriptor(
	name = "Examine",
	description = "Shows additional examine information (eg. GE Average, HA Value)",
	tags = {"npcs", "items", "inventory", "objects", "prices", "high alchemy"},
	enabledByDefault = true
)
public final class ExaminePlugin extends Plugin {
	static final int COINS = 995;
	static final int PRICE_LINE_TYPE = 0;
	static final int LARGE_STACK = 100000;
	private static final String NORMAL_COLOUR = "<col=000000>";
	private static final String HIGHLIGHT_COLOUR = "<col=0000ff>";
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugExamine");

	private final Deque<PendingExamine> pending = new ArrayDeque<>();
	private boolean addingPriceLine;

	@Override
	public void startUp() {
		pending.clear();
		addingPriceLine = false;
	}

	@Override
	public void shutDown() {
		pending.clear();
		addingPriceLine = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		pending.clear();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event) {
		final PendingExamine next = examineFor(event);
		if (next == null) {
			return;
		}
		pending.add(next);
		if (DEBUG) {
			System.out.println("Examine: queued item " + next.itemId + " x" + next.quantity);
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		if (addingPriceLine || pending.isEmpty()) {
			return;
		}
		final PendingExamine examine = pending.peek();
		if (examine.responseType != event.getType() && event.getType() != ChatMessageType.GAMEMESSAGE) {
			return;
		}
		pending.poll();
		if (DEBUG) {
			System.out.println("Examine: response for item " + examine.itemId + " x" + examine.quantity
				+ " (" + event.getMessage() + ")");
		}
		if (examine.itemId == COINS) {
			return;
		}
		final String line = priceMessage(examine.itemId, examine.quantity);
		if (line == null) {
			return;
		}
		if (DEBUG) {
			System.out.println("Examine: " + line);
		}
		// Chat.add asks LiteHooks for the new line, which posts a ChatMessage of
		// the same type back to the event bus. The flag stops that echo from
		// consuming the next queued examine.
		addingPriceLine = true;
		try {
			rt4.Chat.add(JagString.EMPTY, PRICE_LINE_TYPE, JagString.of(line));
		} finally {
			addingPriceLine = false;
		}
	}

	private static PendingExamine examineFor(MenuOptionClicked event) {
		final String option = event.getMenuOption();
		final MenuAction action = event.getMenuAction();
		if (!"Examine".equals(option) || action == null || event.getId() <= 0) {
			return null;
		}
		if (action == MenuAction.EXAMINE_ITEM_GROUND) {
			return pendingFor(option, action, event.getId(), 1);
		}
		if (action == MenuAction.CC_OP_LOW_PRIORITY) {
			final Component component = InterfaceList.components == null
				? null : InterfaceList.getComponent(event.getParam1());
			if (component == null || component.objCounts == null) {
				return null;
			}
			final int slot = event.getParam0();
			if (slot < 0 || slot >= component.objCounts.length) {
				return null;
			}
			return pendingFor(option, action, event.getId(), component.objCounts[slot]);
		}
		return null;
	}

	/**
	 * Queues an item examine for the given menu action and stack count, or
	 * returns null when the row is not an item examine RT4 sends to the server.
	 */
	static PendingExamine pendingFor(String option, MenuAction action, int id, int count) {
		if (!"Examine".equals(option) || action == null || id <= 0) {
			return null;
		}
		if (action == MenuAction.EXAMINE_ITEM_GROUND) {
			return new PendingExamine(ChatMessageType.ITEM_EXAMINE, id, 1);
		}
		if (action == MenuAction.CC_OP_LOW_PRIORITY) {
			if (count >= LARGE_STACK) {
				return null;
			}
			return new PendingExamine(ChatMessageType.ITEM_EXAMINE, id, Math.max(1, count));
		}
		return null;
	}

	/** The chat line for an examined item, or null when it has no price. */
	static String priceMessage(int itemId, int quantity) {
		final int canonical = ItemPrices.canonicalItemId(itemId);
		final ObjType type = itemType(canonical);
		final String name = type == null || type.name == null ? "Item " + canonical : type.name.toString();
		final int gePrice = ItemPrices.price(canonical);
		final int alchPrice = ItemPrices.highAlchemy(canonical);
		return buildPriceMessage(name, quantity, gePrice, alchPrice);
	}

	/**
	 * Formats RuneLite's examine line with its default colours: normal text is
	 * black and the highlighted parts (item, values) are blue. Returns null
	 * when both prices are zero, like RuneLite.
	 */
	static String buildPriceMessage(String name, int quantity, long gePrice, int alchPrice) {
		if (gePrice <= 0 && alchPrice <= 0) {
			return null;
		}
		final int count = Math.max(1, quantity);
		final StringBuilder message = new StringBuilder();
		append(message, NORMAL_COLOUR, "Price of ");
		append(message, HIGHLIGHT_COLOUR, (count > 1 ? QuantityFormatter.formatNumber(count) + " x " : "")
			+ (name == null ? "Item" : name));
		append(message, NORMAL_COLOUR, ":");
		if (gePrice > 0) {
			append(message, NORMAL_COLOUR, " GE average ");
			append(message, HIGHLIGHT_COLOUR, QuantityFormatter.formatNumber(gePrice * count));
			if (count > 1) {
				append(message, NORMAL_COLOUR, " (");
				append(message, HIGHLIGHT_COLOUR, QuantityFormatter.formatNumber(gePrice));
				append(message, NORMAL_COLOUR, "ea)");
			}
		}
		if (alchPrice > 0) {
			append(message, NORMAL_COLOUR, " HA value ");
			append(message, HIGHLIGHT_COLOUR, QuantityFormatter.formatNumber((long) alchPrice * count));
			if (count > 1) {
				append(message, NORMAL_COLOUR, " (");
				append(message, HIGHLIGHT_COLOUR, QuantityFormatter.formatNumber(alchPrice));
				append(message, NORMAL_COLOUR, "ea)");
			}
		}
		return message.toString();
	}

	private static void append(StringBuilder message, String colour, String text) {
		message.append(colour).append(text).append("</col>");
	}

	private static ObjType itemType(int itemId) {
		final ObjType cached = (ObjType) ObjTypeList.types.get(itemId);
		if (cached != null) {
			return cached;
		}
		return ObjTypeList.archive == null ? null : ObjTypeList.get(itemId);
	}

	/** The headless check summary for --examine-test. */
	public static String examineTestSummary() {
		final String single = buildPriceMessage("Bronze bar", 1, 1000, 60);
		final String expectedSingle = "<col=000000>Price of </col><col=0000ff>Bronze bar</col>"
			+ "<col=000000>:</col><col=000000> GE average </col><col=0000ff>1,000</col>"
			+ "<col=000000> HA value </col><col=0000ff>60</col>";
		final boolean one = expectedSingle.equals(single);

		final String stack = buildPriceMessage("Bronze bar", 5, 1000, 60);
		final String expectedStack = "<col=000000>Price of </col><col=0000ff>5 x Bronze bar</col>"
			+ "<col=000000>:</col><col=000000> GE average </col><col=0000ff>5,000</col>"
			+ "<col=000000> (</col><col=0000ff>1,000</col><col=000000>ea)</col>"
			+ "<col=000000> HA value </col><col=0000ff>300</col>"
			+ "<col=000000> (</col><col=0000ff>60</col><col=000000>ea)</col>";
		final boolean many = expectedStack.equals(stack);

		final boolean none = buildPriceMessage("Bronze bar", 1, 0, 0) == null;
		final String geOnly = buildPriceMessage("Bronze bar", 1, 1234567, 0);
		final boolean ge = geOnly != null && geOnly.contains("GE average") && geOnly.contains("1,234,567")
			&& !geOnly.contains("HA value");
		final String alchOnly = buildPriceMessage("Bronze bar", 1, 0, 60);
		final boolean alch = alchOnly != null && !alchOnly.contains("GE average")
			&& alchOnly.contains("HA value") && alchOnly.contains("60");
		final String low = buildPriceMessage("Bronze bar", 0, 10, 0);
		final String negative = buildPriceMessage("Bronze bar", -4, 10, 0);
		final boolean clamped = low != null && negative != null && !low.contains(" x ")
			&& !negative.contains(" x ") && low.contains("<col=0000ff>10</col>");

		final PendingExamine ground = pendingFor("Examine", MenuAction.EXAMINE_ITEM_GROUND, 2349, 0);
		final PendingExamine backpack = pendingFor("Examine", MenuAction.CC_OP_LOW_PRIORITY, 2349, 5);
		final PendingExamine empty = pendingFor("Examine", MenuAction.CC_OP_LOW_PRIORITY, 2349, 0);
		final PendingExamine huge = pendingFor("Examine", MenuAction.CC_OP_LOW_PRIORITY, 2349, LARGE_STACK);
		final PendingExamine wrongOption = pendingFor("Drop", MenuAction.CC_OP_LOW_PRIORITY, 2349, 1);
		final PendingExamine wrongAction = pendingFor("Examine", MenuAction.EXAMINE_OBJECT, 2349, 1);
		final PendingExamine badId = pendingFor("Examine", MenuAction.EXAMINE_ITEM_GROUND, 0, 1);
		final boolean pendingOk = ground != null && ground.itemId == 2349 && ground.quantity == 1
			&& ground.responseType == ChatMessageType.ITEM_EXAMINE
			&& backpack != null && backpack.itemId == 2349 && backpack.quantity == 5
			&& empty != null && empty.quantity == 1
			&& huge == null && wrongOption == null && wrongAction == null && badId == null;

		return "single=" + one + " stack=" + many + " none=" + none + " ge=" + ge + " alch=" + alch
			+ " clamped=" + clamped + " pending=" + pendingOk;
	}

	static final class PendingExamine {
		final ChatMessageType responseType;
		final int itemId;
		final int quantity;

		PendingExamine(ChatMessageType responseType, int itemId, int quantity) {
			this.responseType = responseType;
			this.itemId = itemId;
			this.quantity = quantity;
		}
	}
}
