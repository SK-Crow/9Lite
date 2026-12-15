/*
 * 9Lite item charges plugin (not RuneLite code).
 *
 * RuneLite's itemcharges plugin keeps a count of what is left in charged
 * jewellery: a games necklace with five teleports left says five. RuneLite reads
 * that from item ids in its ItemWithCharge table and from varbits for the items
 * whose count is not in their name.
 *
 * This client has neither table nor varbits to spare, but 2009scape names the
 * charge in the item itself - "Games necklace(5)", "Ring of duelling(3)",
 * "Amulet of glory(2)" - so the count is read from the name of each item in the
 * backpack and the worn equipment every tick and shown on the infobox chassis.
 * A stack that changes charge rebuilds its box; a stack that runs out, or
 * leaves both the backpack and the equipment, takes its box with it.
 *
 * The worn items come from the server's equipment container (interface 387,
 * child 28), with the visible appearance as the fallback for the ten slots it
 * carries, exactly as Item Stats reads them.
 *
 * Limits, and why:
 * - Only items whose charge is in the name. RuneLite's ring of forging, bracelet
 *   of slaughter and the rest keep the count in a varbit, and 2009scape exposes
 *   no such varbit.
 */
package net.runelite.client.plugins.itemcharges;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import rt4.Component;
import rt4.InterfaceList;
import rt4.Inv;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Item Charges",
	description = "Show the charges left in the charged items you carry",
	tags = {"inventory", "notifications", "overlay"},
	configName = ItemChargesConfig.GROUP
)
public final class ItemChargesPlugin extends Plugin {
	/** RuneLite's {@code InventoryID.INVENTORY}: the player's own backpack. */
	private static final int INVENTORY_ID = 93;

	/** The equipment container (interface 387, child 28) and its fourteen slots. */
	private static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;
	/** Equipment slot -> the appearance part that shows it, or -1 (ring, arrows). */
	private static final int[] APPEARANCE_PART =
		{0, 1, 2, 3, 4, 5, -1, 7, -1, 9, 10, -1, -1, -1};

	/** "Games necklace(5)": the charge is the number in the brackets. */
	private static final Pattern CHARGE_SUFFIX = Pattern.compile("^(.*?)\\((\\d{1,2})\\)$");

	/**
	 * The charged items RuneLite's itemcharges knows about, by the name the 2009
	 * cache gives them. Both spellings of the duelling ring are here because
	 * RuneLite and the 2009 cache disagree on it; an entry the cache does not
	 * have simply never matches.
	 */
	private static final Set<String> TRACKED_ITEMS = new HashSet<>(Arrays.asList(
		"Games necklace",
		"Ring of duelling",
		"Ring of dueling",
		"Amulet of glory",
		"Skills necklace",
		"Combat bracelet",
		"Digsite pendant",
		"Necklace of passage",
		"Bracelet of slaughter",
		"Expeditious bracelet",
		"Amulet of bounty",
		"Dodgy necklace",
		"Bracelet of clay"
	));

	private final ConfigManager configManager;
	private final InfoBoxManager infoBoxManager;

	/** One box per charged item, keyed by the item's name without its charge. */
	private final Map<String, ItemChargeInfobox> infoBoxes = new LinkedHashMap<>();

	public ItemChargesPlugin(ConfigManager configManager, InfoBoxManager infoBoxManager) {
		this.configManager = configManager;
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void startUp() {
		update();
	}

	@Override
	public void shutDown() {
		removeAll();
	}

	ItemChargesConfig config() {
		return configManager.getConfig(ItemChargesConfig.class);
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		update();
	}

	/**
	 * Matches the boxes to the backpack: one box per charged item, holding the
	 * best stack of it (the one with the most charges left).
	 */
	private void update() {
		if (!config().showInfoboxes()) {
			removeAll();
			return;
		}

		final Map<String, int[]> found = new LinkedHashMap<>();
		final Inv inventory = (Inv) Inv.objectContainerCache.get(INVENTORY_ID);
		if (inventory != null) {
			for (int slot = 0; slot < inventory.objectIds.length; slot++) {
				final int itemId = inventory.objectIds[slot];
				if (itemId >= 0) {
					recordFound(found, itemId);
				}
			}
		}
		for (int slot = 0; slot < APPEARANCE_PART.length; slot++) {
			final int itemId = wornItem(slot);
			if (itemId >= 0) {
				recordFound(found, itemId);
			}
		}

		for (Map.Entry<String, int[]> entry : found.entrySet()) {
			final String base = entry.getKey();
			final int itemId = entry.getValue()[0];
			final int charges = entry.getValue()[1];
			ItemChargeInfobox infoBox = infoBoxes.get(base);
			if (infoBox == null) {
				infoBox = new ItemChargeInfobox(this, base, itemId, charges);
				infoBoxes.put(base, infoBox);
				infoBoxManager.addInfoBox(infoBox);
			} else if (infoBox.getItemId() != itemId || infoBox.getCharges() != charges) {
				infoBox.set(itemId, charges);
			}
		}

		for (String base : new HashSet<>(infoBoxes.keySet())) {
			if (!found.containsKey(base)) {
				infoBoxManager.removeInfoBox(infoBoxes.remove(base));
			}
		}
	}

	/** Adds a charged item to the best stack for its base name. */
	private static void recordFound(Map<String, int[]> found, int itemId) {
		final String name = nameOf(itemId);
		if (name == null) {
			return;
		}
		final Matcher matcher = CHARGE_SUFFIX.matcher(name);
		if (!matcher.matches() || !TRACKED_ITEMS.contains(matcher.group(1))) {
			return;
		}
		final String base = matcher.group(1);
		final int charges;
		try {
			charges = Integer.parseInt(matcher.group(2));
		} catch (NumberFormatException ex) {
			return;
		}
		final int[] best = found.get(base);
		if (best == null || charges > best[1]) {
			found.put(base, new int[]{itemId, charges});
		}
	}

	/**
	 * The item worn in an equipment slot, or -1. The container is the server's
	 * own fourteen-slot picture and includes the ring and the arrows; before it
	 * has been built the visible appearance carries the other ten slots.
	 */
	private static int wornItem(int slot) {
		// Before the client has loaded its interfaces (offline tests, the login
		// screen) the component table itself is null, not just the component.
		final Component container = InterfaceList.components == null
			? null : InterfaceList.getComponent(EQUIPMENT_COMPONENT);
		if (container != null && container.objTypes != null && slot >= 0 && slot < container.objTypes.length) {
			// Container slots hold one past the item id, 0 when empty.
			final int raw = container.objTypes[slot];
			return raw > 0 ? raw - 1 : -1;
		}
		final Player self = PlayerList.self;
		if (self == null || self.appearance == null || slot < 0 || slot >= APPEARANCE_PART.length) {
			return -1;
		}
		final int part = APPEARANCE_PART[slot];
		return part < 0 ? -1 : self.appearance.wornItem(part);
	}

	private void removeAll() {
		for (InfoBox infoBox : infoBoxes.values()) {
			infoBoxManager.removeInfoBox(infoBox);
		}
		infoBoxes.clear();
	}

	private static String nameOf(int itemId) {
		if (ObjTypeList.archive == null) {
			return null;
		}
		final ObjType type;
		try {
			type = ObjTypeList.get(itemId);
		} catch (RuntimeException ex) {
			return null;
		}
		return type == null || type.name == null ? null : type.name.toString();
	}
}
