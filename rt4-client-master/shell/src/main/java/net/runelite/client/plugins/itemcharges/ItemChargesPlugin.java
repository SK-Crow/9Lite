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
 * backpack every tick and shown on the infobox chassis. A stack that changes
 * charge rebuilds its box; a stack that runs out, or leaves the backpack, takes
 * its box with it.
 *
 * Limits, and why:
 * - Only the backpack. 2009scape's client has no equipment container (worn items
 *   are drawn from the player's appearance, which carries no item ids), so a
 *   charged item that is worn is not seen here.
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
import rt4.Inv;
import rt4.ObjType;
import rt4.ObjTypeList;

@PluginDescriptor(
	name = "Item Charges",
	description = "Show the charges left in the charged items you carry",
	tags = {"inventory", "notifications", "overlay"},
	configName = ItemChargesConfig.GROUP
)
public final class ItemChargesPlugin extends Plugin {
	/** RuneLite's {@code InventoryID.INVENTORY}: the player's own backpack. */
	private static final int INVENTORY_ID = 93;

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
				if (itemId < 0) {
					continue;
				}
				final String name = nameOf(itemId);
				if (name == null) {
					continue;
				}
				final Matcher matcher = CHARGE_SUFFIX.matcher(name);
				if (!matcher.matches() || !TRACKED_ITEMS.contains(matcher.group(1))) {
					continue;
				}
				final String base = matcher.group(1);
				final int charges;
				try {
					charges = Integer.parseInt(matcher.group(2));
				} catch (NumberFormatException ex) {
					continue;
				}
				final int[] best = found.get(base);
				if (best == null || charges > best[1]) {
					found.put(base, new int[]{itemId, charges});
				}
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
