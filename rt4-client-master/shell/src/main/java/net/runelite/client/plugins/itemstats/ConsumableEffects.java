/*
 * 9Lite consumable effects (not RuneLite code).
 *
 * Food and potions say nothing about themselves in this client's cache: the
 * heal amount and the boosts are the server's numbers, held in 2009scape's own
 * consumable table. RuneLite's Item Stats plugin reads the equivalent numbers
 * from the OSRS cache, so its "Heals 14" line has no counterpart to reuse here;
 * this class reads the table tools/gen_consumables.py makes from the server
 * instead, and works the boost out for the level the player has now, so the
 * line says what the next bite or dose will do.
 *
 * Every method is a pure function of the table and a set of levels, so
 * --itemstats-test can check the numbers without a logged-in client.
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

public final class ConsumableEffects {
	static final String RESOURCE = "/net/runelite/client/plugins/itemstats/consumables.txt";

	/** A boost that goes up, and one that goes down. RuneLite colours both the same way. */
	private static final Color GOOD = new Color(0x40FF40);
	private static final Color BAD = new Color(0xFF4040);
	private static final Color PLAIN = Color.WHITE;

	/** The server's skill order, which is also the client's (PlayerSkillXpTable). */
	static final String[] SKILLS = {"attack", "defence", "strength", "hitpoints", "range", "prayer",
		"magic", "cooking", "woodcutting", "fletching", "fishing", "firemaking", "crafting",
		"smithing", "mining", "herblore", "agility", "thieving", "slayer", "farming", "runecrafting",
		"hunter", "construction", "summoning"};

	/** One item's effects: the tokens the generator wrote, or null while the table is not read. */
	private static Map<Integer, String> table;

	/** A table of skill levels: the player's base levels, or a fixed set for a test. */
	private ConsumableEffects() {
	}

	private static Map<Integer, String> table() {
		if (table == null) {
			final Map<Integer, String> loaded = new HashMap<>();
			final InputStream stream = ConsumableEffects.class.getResourceAsStream(RESOURCE);
			if (stream != null) {
				try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
					String line;
					while ((line = reader.readLine()) != null) {
						line = line.trim();
						if (line.isEmpty() || line.startsWith("#")) {
							continue;
						}
						final int bar = line.indexOf('|');
						if (bar <= 0) {
							continue;
						}
						try {
							loaded.put(Integer.parseInt(line.substring(0, bar)), line.substring(bar + 1));
						} catch (NumberFormatException ignored) {
							// A line the table cannot use is skipped, not fatal.
						}
					}
				} catch (IOException e) {
					System.out.println("Item Stats: consumable table not read (" + e + ")");
				}
			}
			table = loaded;
		}
		return table;
	}

	/** True when the table knows what eating or drinking this item does. */
	public static boolean knows(int itemId) {
		final String tokens = table().get(itemId);
		return tokens != null && !tokens.isEmpty();
	}

	/**
	 * The panel's lines for a consumable: one per effect, worked out for the
	 * levels given. Empty for an item that is not food or a drink.
	 */
	public static List<EquipmentStats.Row> rows(int itemId, int[] levels) {
		final String tokens = table().get(itemId);
		if (tokens == null || tokens.isEmpty()) {
			return Collections.emptyList();
		}
		final List<EquipmentStats.Row> rows = new ArrayList<>(8);
		for (String token : tokens.split(";")) {
			final EquipmentStats.Row row = row(token, levels);
			if (row != null) {
				rows.add(row);
			}
		}
		return rows;
	}

	/** One token as a line, or null when the token is empty or its number is zero. */
	private static EquipmentStats.Row row(String token, int[] levels) {
		final String[] parts = token.split(":");
		if (parts.length == 0 || parts[0].isEmpty()) {
			return null;
		}
		switch (parts[0]) {
			case "heal": {
				final String amount = parts.length > 1 ? parts[1] : "";
				return new EquipmentStats.Row("Heals " + amount, PLAIN);
			}
			case "healpct": {
				final int base = (int) number(parts, 1);
				final double percent = number(parts, 2);
				if (parts.length > 2) {
					return new EquipmentStats.Row("Heals " + (base > 0 ? base + " + " : "")
						+ trim(percent) + "% of hitpoints", PLAIN);
				}
				return new EquipmentStats.Row("Heals " + trim(number(parts, 1)) + "% of hitpoints", PLAIN);
			}
			case "damage": {
				return new EquipmentStats.Row("Damage " + trim(number(parts, 1)), BAD);
			}
			case "skill": {
				final int level = level(parts.length > 1 ? parts[1] : "", levels);
				final int value = (int) (number(parts, 2) + number(parts, 3) * level);
				if (value == 0) {
					return null;
				}
				return new EquipmentStats.Row(skillName(parts[1]) + (value > 0 ? " +" : " ") + value,
					value > 0 ? GOOD : BAD);
			}
			case "skillr": {
				return new EquipmentStats.Row(skillName(parts[1]) + " +" + parts[2] + "-" + parts[3], GOOD);
			}
			case "restore": {
				final String extra = parts.length > 3 ? " (every skill)" : "";
				return new EquipmentStats.Row("Restores " + trim(number(parts, 1)) + " + "
					+ Math.round(number(parts, 2) * 100) + "% of level" + extra, GOOD);
			}
			case "prayer": {
				final int level = level("prayer", levels);
				final double raw = number(parts, 1) + number(parts, 2) * level;
				final int value = (int) (parts.length > 3 ? Math.ceil(raw) : Math.floor(raw));
				if (value == 0) {
					return null;
				}
				return new EquipmentStats.Row("Prayer" + (value > 0 ? " +" : " ") + value,
					value > 0 ? GOOD : BAD);
			}
			case "prayerr": {
				return new EquipmentStats.Row("Prayer +" + parts[1], GOOD);
			}
			case "energy":
			case "energyr": {
				return new EquipmentStats.Row("Run energy +" + (parts.length > 1 ? parts[1] : ""), GOOD);
			}
			case "summon": {
				if (parts.length > 1 && "special".equals(parts[1])) {
					return new EquipmentStats.Row("Restores the summoning special", GOOD);
				}
				final int level = level("summoning", levels);
				final int value = (int) (number(parts, 1) + number(parts, 2) * level);
				return value == 0 ? null : new EquipmentStats.Row("Summoning +" + value, GOOD);
			}
			case "timer": {
				return new EquipmentStats.Row(capitalise(parts[1]) + " for " + parts[2] + " s", GOOD);
			}
			case "cure": {
				return new EquipmentStats.Row("Cures " + parts[1], GOOD);
			}
			default:
				return null;
		}
	}

	/** The base level of a skill by name, or 1 when the set is too small. */
	static int level(String skill, int[] levels) {
		for (int i = 0; i < SKILLS.length; i++) {
			if (SKILLS[i].equals(skill)) {
				return levels != null && i < levels.length && levels[i] > 0 ? levels[i] : 1;
			}
		}
		return 1;
	}

	private static String skillName(String skill) {
		if (skill == null || skill.isEmpty()) {
			return "Skill";
		}
		return Character.toUpperCase(skill.charAt(0)) + skill.substring(1);
	}

	private static String capitalise(String text) {
		if (text == null || text.isEmpty()) {
			return "";
		}
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	/** A number at {@code index} of the parts, or 0. */
	private static double number(String[] parts, int index) {
		if (index >= parts.length || parts[index].isEmpty()) {
			return 0;
		}
		try {
			return Double.parseDouble(parts[index]);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** A number without a trailing .0, the way the table writes it. */
	private static String trim(double value) {
		if (value == Math.rint(value)) {
			return Integer.toString((int) value);
		}
		return Double.toString(value);
	}
}
