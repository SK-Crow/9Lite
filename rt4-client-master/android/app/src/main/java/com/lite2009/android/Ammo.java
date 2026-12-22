package com.lite2009.android;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import rt4.Component;
import rt4.InterfaceList;
import rt4.ObjType;
import rt4.ObjTypeList;

/**
 * 2009Lite Android partial port of the desktop Ammo plugin.
 *
 * <p>RuneLite's Ammo plugin shows the stackable item in the weapon slot (darts,
 * knives, chinchompas and other thrown weapons) or, when the weapon is not
 * stackable, the stackable item in the ammo slot. This client keeps the worn
 * items in the server's fourteen-slot container (interface 387, child 28):
 * {@code objTypes} holds one past the item id and {@code objCounts} holds the
 * stack size.</p>
 *
 * <p>{@code GameActions} calls {@link #onGameTick()} on the game thread each
 * game tick while logged in, and {@link #onGameStateChanged(int)} when the
 * client state changes. The top-left status pill (see {@link StatusHud}) shows
 * one line: {@code Ammo: <item name> (<count>)}, with the desktop short count
 * format ({@code 12.3K}, {@code 1.5M}). The sidebar {@code AMMO} switch
 * "Show ammo" saves {@code showAmmo} (default off like the desktop plugin).
 * The desktop infobox with the item icon and tooltip is not ported.</p>
 */
final class Ammo {
	/** The equipment container (interface 387, child 28) and its slots. */
	private static final int EQUIPMENT_COMPONENT = (387 << 16) | 28;
	/** RuneLite's EquipmentInventorySlot.WEAPON and EquipmentInventorySlot.AMMO. */
	private static final int WEAPON_SLOT = 3;
	private static final int AMMO_SLOT = 13;

	private static final String[] SUFFIXES = {"", "K", "M", "B"};

	private static final Object lock = new Object();
	private static int itemId = -1;
	private static String itemName = "";
	private static int count;

	static volatile boolean enabled;

	private Ammo() {
	}

	static void setEnabled(boolean value) {
		enabled = value;
		if (!value) {
			clear();
		}
	}

	static boolean isEnabled() {
		return enabled;
	}

	static void clear() {
		synchronized (lock) {
			itemId = -1;
			itemName = "";
			count = 0;
		}
	}

	/** Called on the game thread from {@code LiteHooks.Listener.gameStateChanged}. */
	static void onGameStateChanged(int state) {
		if (state != 30) {
			clear();
		}
	}

	/** Called on the game thread each game tick while logged in. */
	static void onGameTick() {
		if (!enabled) {
			clear();
			return;
		}
		final Component equipment = equipment();
		if (equipment == null) {
			clear();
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
		clear();
	}

	private static void show(int id, int amount, String name) {
		synchronized (lock) {
			if (itemId == id && count == amount && itemName.equals(name)) {
				return;
			}
			itemId = id;
			count = amount;
			itemName = name;
		}
	}

	/** The status-pill line, or null when nothing is shown (main thread). */
	static String line() {
		if (!enabled) {
			return null;
		}
		synchronized (lock) {
			if (itemId < 0) {
				return null;
			}
			return "Ammo: " + itemName + " (" + formatCount(count) + ")";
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

	private static ObjType typeOf(int id) {
		try {
			return ObjTypeList.get(id);
		} catch (RuntimeException ex) {
			return null;
		}
	}

	private static String nameOf(ObjType type) {
		return type.name == null ? "" : type.name.toString();
	}

	/** RuneLite's QuantityFormatter.quantityToRSDecimalStack(count, false). */
	static String formatCount(int quantity) {
		final String quantityStr = String.valueOf(quantity);
		if (quantityStr.length() <= 4) {
			return quantityStr;
		}
		final int power = (int) Math.log10(quantity);
		final DecimalFormat format = new DecimalFormat("#,###.#",
				DecimalFormatSymbols.getInstance(Locale.ENGLISH));
		format.setRoundingMode(RoundingMode.FLOOR);
		return format.format(quantity / Math.pow(10, (power / 3) * 3)) + SUFFIXES[power / 3];
	}
}
