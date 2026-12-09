/*
 * 9Lite equipment stats (not RuneLite code).
 *
 * RuneLite's ItemStatOverlay compares the hovered equipment item against the
 * item worn in the same slot and prints the difference, so the player sees the
 * buff or debuff before equipping it. This class holds the numbers that
 * comparison needs - one row per equippable item, generated from 2009scape's
 * own item configs by tools/gen_equipment.py - and the comparison itself, which
 * is a pure function so --itemstats-test can check it without a logged-in
 * client.
 *
 * The server's 15-number bonus array also holds a summoning value at index 10;
 * the table keeps the five attack values, the five defence values, strength and
 * prayer, which are the rows the 2009 equipment screen shows as combat stats.
 */
package net.runelite.client.plugins.itemstats;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.client.item.ItemPrices;

public final class EquipmentStats {
	static final String RESOURCE = "/net/runelite/client/plugins/itemstats/equipment.txt";

	public static final int SLOT_HAT = 0;
	public static final int SLOT_CAPE = 1;
	public static final int SLOT_AMULET = 2;
	public static final int SLOT_WEAPON = 3;
	public static final int SLOT_CHEST = 4;
	public static final int SLOT_SHIELD = 5;
	public static final int SLOT_LEGS = 7;
	public static final int SLOT_HANDS = 9;
	public static final int SLOT_FEET = 10;
	public static final int SLOT_RING = 12;
	public static final int SLOT_ARROWS = 13;

	/** The twelve kept bonus values, in the table's order. */
	public static final int STAB = 0;
	public static final int SLASH = 1;
	public static final int CRUSH = 2;
	public static final int MAGIC = 3;
	public static final int RANGE = 4;
	public static final int DEFENCE_STAB = 5;
	public static final int DEFENCE_SLASH = 6;
	public static final int DEFENCE_CRUSH = 7;
	public static final int DEFENCE_MAGIC = 8;
	public static final int DEFENCE_RANGE = 9;
	public static final int STRENGTH = 10;
	public static final int PRAYER = 11;

	/** What a bare fist compares against: speed 4 and no bonuses, as the server has it. */
	public static final Stats UNARMED = new Stats(SLOT_WEAPON, false, 4, 0D, new int[12]);

	private static final Color GOOD = new Color(0x33EE33);
	private static final Color BAD = new Color(0xEE3333);
	private static final Color NEUTRAL = new Color(0xCCCCCC);
	static final Color SECTION = new Color(0xFF9040);

	private EquipmentStats() {
	}

	/** One item's equipment numbers, or null when the table does not know the item. */
	public static Stats get(int itemId) {
		if (itemId < 0) {
			return null;
		}
		return Table.ITEMS.get(ItemPrices.canonicalItemId(itemId));
	}

	/** The numbers the tooltip compares with. */
	public static final class Stats {
		public final int slot;
		public final boolean twoHanded;
		public final int speed;
		public final double weight;
		public final int[] bonus;

		Stats(int slot, boolean twoHanded, int speed, double weight, int[] bonus) {
			this.slot = slot;
			this.twoHanded = twoHanded;
			this.speed = speed;
			this.weight = weight;
			this.bonus = bonus;
		}
	}

	/** One drawn tooltip line. The first line of the panel is the item name. */
	public static final class Row {
		public final String text;
		public final Color color;

		Row(String text, Color color) {
			this.text = text;
			this.color = color;
		}
	}

	/**
	 * The comparison rows: the hovered item's own values and the change against
	 * what is worn, following RuneLite's ItemStatOverlay. With
	 * {@code alwaysShowBase} off only the stats that move are listed, which is
	 * the "what happens if I equip this" view; with it on every non-zero stat is
	 * listed as "value (+change)". {@code extra} is the item that comes off as
	 * well: the shield when a two-handed weapon goes on, or the weapon when a
	 * shield goes on over one. Speed and weight are inverted - a lower number is
	 * the better one - and coloured to match.
	 */
	public static List<Row> compare(Stats hovered, Stats current, Stats extra,
		boolean showWeight, boolean alwaysShowBase) {
		final List<Row> rows = new ArrayList<>();
		if (hovered == null || hovered.slot < 0) {
			return rows;
		}
		final int[] diff = new int[12];
		for (int i = 0; i < diff.length; i++) {
			diff[i] = hovered.bonus[i] - bonus(current, i) - bonus(extra, i);
		}
		if (showWeight) {
			final double wornWeight = (current == null ? 0D : current.weight) + (extra == null ? 0D : extra.weight);
			final double change = hovered.weight - wornWeight;
			if (change != 0D || alwaysShowBase && hovered.weight != 0D) {
				rows.add(row("Weight", hovered.weight, change, true, alwaysShowBase, true));
			}
		}
		add(rows, "Prayer", hovered.bonus[PRAYER], diff[PRAYER], false, alwaysShowBase);
		if (hovered.slot == SLOT_WEAPON) {
			add(rows, "Speed", hovered.speed, hovered.speed - (current == null ? UNARMED.speed : current.speed),
				true, alwaysShowBase);
		}
		add(rows, "Melee strength", hovered.bonus[STRENGTH], diff[STRENGTH], false, alwaysShowBase);

		final List<Row> attack = new ArrayList<>();
		add(attack, "Stab", hovered.bonus[STAB], diff[STAB], false, alwaysShowBase);
		add(attack, "Slash", hovered.bonus[SLASH], diff[SLASH], false, alwaysShowBase);
		add(attack, "Crush", hovered.bonus[CRUSH], diff[CRUSH], false, alwaysShowBase);
		add(attack, "Magic", hovered.bonus[MAGIC], diff[MAGIC], false, alwaysShowBase);
		add(attack, "Range", hovered.bonus[RANGE], diff[RANGE], false, alwaysShowBase);
		if (!attack.isEmpty()) {
			rows.add(new Row("Attack Bonus", SECTION));
			rows.addAll(attack);
		}

		final List<Row> defence = new ArrayList<>();
		add(defence, "Stab", hovered.bonus[DEFENCE_STAB], diff[DEFENCE_STAB], false, alwaysShowBase);
		add(defence, "Slash", hovered.bonus[DEFENCE_SLASH], diff[DEFENCE_SLASH], false, alwaysShowBase);
		add(defence, "Crush", hovered.bonus[DEFENCE_CRUSH], diff[DEFENCE_CRUSH], false, alwaysShowBase);
		add(defence, "Magic", hovered.bonus[DEFENCE_MAGIC], diff[DEFENCE_MAGIC], false, alwaysShowBase);
		add(defence, "Range", hovered.bonus[DEFENCE_RANGE], diff[DEFENCE_RANGE], false, alwaysShowBase);
		if (!defence.isEmpty()) {
			rows.add(new Row("Defence Bonus", SECTION));
			rows.addAll(defence);
		}
		return rows;
	}

	private static int bonus(Stats stats, int index) {
		return stats == null ? 0 : stats.bonus[index];
	}

	private static void add(List<Row> rows, String label, int value, int change, boolean inverse, boolean alwaysShowBase) {
		if (alwaysShowBase ? value == 0 && change == 0 : change == 0) {
			return;
		}
		rows.add(row(label, value, change, inverse, alwaysShowBase, false));
	}

	private static Row row(String label, double value, double change, boolean inverse, boolean alwaysShowBase,
		boolean isWeight) {
		final String changeText = (change > 0D ? "+" : "") + format(change, isWeight);
		final String text = alwaysShowBase
			? label + ": " + format(value, isWeight) + " (" + changeText + ")"
			: label + ": " + changeText;
		return new Row(text, change == 0D ? NEUTRAL : change > 0D != inverse ? GOOD : BAD);
	}

	/** A bonus as an integer, or a weight with up to two decimals. */
	static String format(double value, boolean isWeight) {
		if (!isWeight) {
			return Integer.toString((int) value);
		}
		final String text = String.format(java.util.Locale.ROOT, "%.2f", value);
		final String trimmed = text.indexOf('.') < 0 ? text : text.replaceAll("0+$", "").replaceAll("\\.$", "");
		return trimmed.equals("-0") ? "0" : trimmed;
	}

	/** Loaded once, on first use. */
	private static final class Table {
		static final Map<Integer, Stats> ITEMS = load();
	}

	private static Map<Integer, Stats> load() {
		try (InputStream in = EquipmentStats.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				return Collections.emptyMap();
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
				final Map<Integer, Stats> items = new HashMap<>();
				String line;
				while ((line = reader.readLine()) != null) {
					if (line.isEmpty() || line.charAt(0) == '#') {
						continue;
					}
					final String[] parts = line.split("\\|", 6);
					if (parts.length != 6) {
						continue;
					}
					try {
						final String[] bonusText = parts[5].split(",");
						if (bonusText.length != 12) {
							continue;
						}
						final int[] bonus = new int[12];
						for (int i = 0; i < 12; i++) {
							bonus[i] = Integer.parseInt(bonusText[i]);
						}
						items.put(Integer.parseInt(parts[0]), new Stats(
							Integer.parseInt(parts[1]),
							"1".equals(parts[2]),
							Integer.parseInt(parts[3]),
							Double.parseDouble(parts[4]),
							bonus));
					} catch (NumberFormatException ignored) {
						// A damaged line is skipped; the rest of the table still loads.
					}
				}
				return Collections.unmodifiableMap(items);
			}
		} catch (IOException | RuntimeException ex) {
			System.err.println("9lite: bundled equipment stats ignored: " + ex);
			return Collections.emptyMap();
		}
	}
}
