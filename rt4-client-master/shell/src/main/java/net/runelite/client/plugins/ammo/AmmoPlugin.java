/*
 * 9Lite ammo plugin (not RuneLite code).
 *
 * RuneLite's AmmoPlugin watches the worn equipment and shows the stackable item
 * in the weapon slot (darts, knives, chinchompas and other thrown weapons) or,
 * when the weapon is not stackable, the stackable item in the ammo slot. The
 * infobox carries the item's icon, its stack count short-formatted and the item
 * name as its tooltip.
 *
 * This client keeps the equipment in the server's fourteen-slot container
 * (interface 387, child 28): objTypes holds one past the item id and objCounts
 * holds the stack size. The plugin reads both every game tick, so an equip,
 * unequip or spent shot updates or removes the box without a container event.
 */
package net.runelite.client.plugins.ammo;

import java.util.List;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxManager;
import net.runelite.client.util.QuantityFormatter;
import rt4.Component;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.ObjType;
import rt4.ObjTypeList;

@PluginDescriptor(
	name = "Ammo",
	description = "Shows the current ammo the player has equipped",
	tags = {"bolts", "darts", "chinchompa", "equipment"},
	configName = "ammo",
	// Match RuneLite: off by default (its descriptor has enabledByDefault = false).
	enabledByDefault = false
)
public final class AmmoPlugin extends Plugin {
	/** Prints the item shown in the ammo box and when the box is removed. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugAmmo");

	/** The equipment container (interface 387, child 28) and its slots. */
	private static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;
	/** RuneLite's EquipmentInventorySlot.WEAPON and EquipmentInventorySlot.AMMO. */
	static final int WEAPON_SLOT = 3;
	static final int AMMO_SLOT = 13;

	private final InfoBoxManager infoBoxManager;

	private AmmoCounter counterBox;

	public AmmoPlugin(InfoBoxManager infoBoxManager) {
		this.infoBoxManager = infoBoxManager;
	}

	@Override
	public void startUp() {
		update();
	}

	@Override
	public void shutDown() {
		removeInfobox();
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		update();
	}

	/** Reads the worn container and keeps the infobox on RuneLite's choice of slot. */
	void update() {
		if (infoBoxManager == null) {
			return;
		}
		final Component equipment = equipment();
		if (equipment == null) {
			removeInfobox();
			return;
		}

		// A stackable weapon takes priority over the ammo slot, as RuneLite does.
		final int weaponId = slotItem(equipment, WEAPON_SLOT);
		if (weaponId >= 0) {
			final ObjType weapon = typeOf(weaponId);
			if (weapon != null && weapon.stackable == 1) {
				show(weaponId, slotCount(equipment, WEAPON_SLOT), nameOf(weapon));
				return;
			}
		}

		final int ammoId = slotItem(equipment, AMMO_SLOT);
		if (ammoId >= 0) {
			final ObjType ammo = typeOf(ammoId);
			if (ammo != null && ammo.stackable == 1) {
				show(ammoId, slotCount(equipment, AMMO_SLOT), nameOf(ammo));
				return;
			}
		}

		removeInfobox();
	}

	private void show(int itemId, int count, String name) {
		if (counterBox != null && counterBox.getItemId() == itemId) {
			final boolean changed = counterBox.getCount() != count;
			counterBox.setCount(count);
			if (DEBUG && changed) {
				System.out.println("Ammo: " + name + " (" + itemId + ") x" + count
					+ " = " + counterBox.getText());
			}
			return;
		}
		removeInfobox();
		counterBox = new AmmoCounter(itemId, count, name);
		infoBoxManager.addInfoBox(counterBox);
		if (DEBUG) {
			System.out.println("Ammo: showing " + name + " (" + itemId + ") x" + count
				+ " = " + counterBox.getText());
		}
	}

	private void removeInfobox() {
		if (counterBox == null) {
			return;
		}
		final int itemId = counterBox.getItemId();
		infoBoxManager.removeInfoBox(counterBox);
		counterBox = null;
		if (DEBUG) {
			System.out.println("Ammo: removed box for item " + itemId);
		}
	}

	/** The equipment container component, or null before the interfaces load. */
	private static Component equipment() {
		try {
			if (InterfaceList.components == null) {
				return null;
			}
			final Component component = InterfaceList.getComponent(EQUIPMENT_COMPONENT);
			if (component == null || component.objTypes == null || component.objCounts == null) {
				return null;
			}
			return component;
		} catch (RuntimeException ex) {
			return null;
		}
	}

	/** The item worn in a slot, or -1. Container slots hold one past the item id. */
	private static int slotItem(Component equipment, int slot) {
		if (slot < 0 || slot >= equipment.objTypes.length) {
			return -1;
		}
		final int raw = equipment.objTypes[slot];
		return raw > 0 ? raw - 1 : -1;
	}

	/** The stack size in a slot, 0 when the slot is empty or missing. */
	private static int slotCount(Component equipment, int slot) {
		if (slot < 0 || slot >= equipment.objCounts.length) {
			return 0;
		}
		return Math.max(0, equipment.objCounts[slot]);
	}

	private static ObjType typeOf(int itemId) {
		try {
			return ObjTypeList.get(itemId);
		} catch (RuntimeException ex) {
			return null;
		}
	}

	private static String nameOf(ObjType type) {
		return type.name == null ? "" : type.name.toString();
	}

	/** Synthetic check for --ammo-test. */
	public static String ammoTestSummary() {
		final Component[][] oldComponents = InterfaceList.components;
		final int dartId = 880001;
		final int swordId = 880002;
		final int arrowId = 880003;
		final int junkId = 880004;
		final ObjType dart = new ObjType();
		dart.stackable = 1;
		dart.name = JagString.parse("Rune dart");
		final ObjType sword = new ObjType();
		sword.stackable = 0;
		sword.name = JagString.parse("Bronze sword");
		final ObjType arrow = new ObjType();
		arrow.stackable = 1;
		arrow.name = JagString.parse("Bronze arrows");
		final ObjType junk = new ObjType();
		junk.stackable = 0;
		junk.name = JagString.parse("Bent ammo");
		ObjTypeList.types.put(dart, dartId);
		ObjTypeList.types.put(sword, swordId);
		ObjTypeList.types.put(arrow, arrowId);
		ObjTypeList.types.put(junk, junkId);

		final Component equipment = new Component();
		equipment.objTypes = new int[14];
		equipment.objCounts = new int[14];
		InterfaceList.components = new Component[388][];
		InterfaceList.components[387] = new Component[29];
		InterfaceList.components[387][28] = equipment;

		final InfoBoxManager boxes = new InfoBoxManager();
		final AmmoPlugin plugin = new AmmoPlugin(boxes);
		boolean weapon = false;
		boolean format = false;
		boolean ammo = false;
		boolean removed = false;
		boolean shutdown = false;
		try {
			plugin.startUp();
			final boolean quiet = boxes.getInfoBoxes().isEmpty();

			// A stackable weapon wins over the stackable ammo slot.
			equipment.objTypes[WEAPON_SLOT] = dartId + 1;
			equipment.objCounts[WEAPON_SLOT] = 12345;
			equipment.objTypes[AMMO_SLOT] = arrowId + 1;
			equipment.objCounts[AMMO_SLOT] = 5000;
			plugin.onGameTick(new GameTick());
			final List<InfoBox> shown = boxes.getInfoBoxes();
			weapon = quiet && shown.size() == 1 && shown.get(0) instanceof AmmoCounter
				&& ((AmmoCounter) shown.get(0)).getItemId() == dartId
				&& ((AmmoCounter) shown.get(0)).getCount() == 12345
				&& "Rune dart".equals(shown.get(0).getTooltip());
			final InfoBox firstBox = shown.isEmpty() ? null : shown.get(0);

			// Same item, new count: the count is updated in place and short-formatted.
			equipment.objCounts[WEAPON_SLOT] = 1_500_000;
			plugin.onGameTick(new GameTick());
			final List<InfoBox> afterChange = boxes.getInfoBoxes();
			format = afterChange.size() == 1 && afterChange.get(0) == firstBox
				&& "1.5M".equals(afterChange.get(0).getText());
			final String twelveK = QuantityFormatter.quantityToRSDecimalStack(12345);
			format = format && "12.3K".equals(twelveK);

			// A non-stackable weapon falls back to the stackable ammo slot.
			equipment.objTypes[WEAPON_SLOT] = swordId + 1;
			equipment.objCounts[WEAPON_SLOT] = 1;
			plugin.onGameTick(new GameTick());
			final List<InfoBox> fallback = boxes.getInfoBoxes();
			ammo = fallback.size() == 1 && fallback.get(0) instanceof AmmoCounter
				&& ((AmmoCounter) fallback.get(0)).getItemId() == arrowId
				&& "5000".equals(fallback.get(0).getText())
				&& "Bronze arrows".equals(fallback.get(0).getTooltip());

			// Non-stackable ammo shows no box, and an empty slot removes it.
			equipment.objTypes[AMMO_SLOT] = junkId + 1;
			equipment.objCounts[AMMO_SLOT] = 5;
			plugin.onGameTick(new GameTick());
			removed = boxes.getInfoBoxes().isEmpty();

			// Shutdown removes a box that is still shown.
			equipment.objTypes[WEAPON_SLOT] = 0;
			equipment.objCounts[WEAPON_SLOT] = 0;
			equipment.objTypes[AMMO_SLOT] = arrowId + 1;
			equipment.objCounts[AMMO_SLOT] = 100;
			plugin.onGameTick(new GameTick());
			final boolean reShown = boxes.getInfoBoxes().size() == 1;
			plugin.shutDown();
			shutdown = reShown && boxes.getInfoBoxes().isEmpty();
		} finally {
			plugin.shutDown();
			InterfaceList.components = oldComponents;
			ObjTypeList.types.remove(dartId);
			ObjTypeList.types.remove(swordId);
			ObjTypeList.types.remove(arrowId);
			ObjTypeList.types.remove(junkId);
		}

		final PluginDescriptor descriptor = AmmoPlugin.class.getAnnotation(PluginDescriptor.class);
		final boolean defaults = !descriptor.enabledByDefault()
			&& "ammo".equals(descriptor.configName())
			&& "Ammo".equals(descriptor.name());
		return "weapon=" + weapon + " format=" + format + " ammo=" + ammo
			+ " removed=" + removed + " shutdown=" + shutdown + " defaults=" + defaults;
	}
}
