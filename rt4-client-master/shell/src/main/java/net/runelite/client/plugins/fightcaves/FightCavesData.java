/*
 * 9Lite Fight Caves wave data (not RuneLite code).
 *
 * Replays 2009scape's TzhaarFightCavesPlugin.spawnWave formula into the 63
 * waves of the Fight Caves, so the plugin shows the same monster rotation the
 * server spawns without hard-coding a separate table.
 */
package net.runelite.client.plugins.fightcaves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class FightCavesData {
	/** 0-based wave index, spawn threshold, base NPC id: server WAVES table. */
	private static final int[][] WAVES = {
		{2734, 0},
		{2736, 2},
		{2739, 6},
		{2741, 14},
		{2743, 30},
		{2745, 62}
	};

	static final int TOTAL_WAVES = 63;

	private static final Map<Integer, String> NAMES = new LinkedHashMap<>();
	private static final List<Integer> ORDER = new ArrayList<>();

	static {
		add(2734, "Tz-Kih");
		add(2735, "Tz-Kih");
		add(2736, "Tz-Kek");
		add(2737, "Tz-Kek");
		add(2739, "Tok-Xil");
		add(2740, "Tok-Xil");
		add(2741, "Yt-MejKot");
		add(2742, "Yt-MejKot");
		add(2743, "Ket-Zek");
		add(2744, "Ket-Zek");
		add(2745, "TzTok-Jad");
		add(2746, "Yt-HurKot");
	}

	private FightCavesData() {
	}

	private static void add(int id, String name) {
		NAMES.put(id, name);
		ORDER.add(id);
	}

	/** One monster stack in a wave. */
	static final class Monster {
		final String name;
		final int count;

		Monster(String name, int count) {
			this.name = name;
			this.count = count;
		}
	}

	static String npcName(int id) {
		return NAMES.get(id);
	}

	static boolean isWaveMonster(int id) {
		return id >= 2734 && id <= 2746;
	}

	static List<Integer> npcOrder() {
		return Collections.unmodifiableList(ORDER);
	}

	/** The monster groups in 1-based displayed wave {@code wave}, 1..63. */
	static List<Monster> wave(int wave) {
		if (wave < 1 || wave > TOTAL_WAVES) {
			return Collections.emptyList();
		}
		final int index = wave - 1;
		final Map<String, Integer> counts = new LinkedHashMap<>();
		int count = index;
		for (int i = WAVES.length - 1; i >= 0; i--) {
			if (count >= WAVES[i][1]) {
				if (count > WAVES[i][1] * 2) {
					add(counts, WAVES[i][0] + 1);
					count -= WAVES[i][1] + 1;
				}
				add(counts, WAVES[i][0]);
				count -= WAVES[i][1] + 1;
			}
		}
		final List<Monster> out = new ArrayList<>(counts.size());
		for (Map.Entry<String, Integer> entry : counts.entrySet()) {
			out.add(new Monster(entry.getKey(), entry.getValue()));
		}
		return out;
	}

	private static void add(Map<String, Integer> counts, int id) {
		final String name = NAMES.get(id);
		if (name != null) {
			counts.merge(name, 1, Integer::sum);
		}
	}

	/** "2 Tz-Kek, 1 Tz-Kih", or "None" for a wave outside 1..63. */
	static String summary(int wave) {
		final List<Monster> monsters = wave(wave);
		if (monsters.isEmpty()) {
			return "None";
		}
		final StringBuilder out = new StringBuilder();
		for (Monster monster : monsters) {
			if (out.length() > 0) {
				out.append(", ");
			}
			out.append(monster.count).append(' ').append(monster.name);
		}
		return out.toString();
	}

	/** Counts the wave NPCs still in the client's scene, in stable name order. */
	static Map<String, Integer> remainingCounts() {
		final Map<String, Integer> counts = new LinkedHashMap<>();
		for (String name : new String[]{"Tz-Kih", "Tz-Kek", "Tok-Xil", "Yt-MejKot", "Ket-Zek", "TzTok-Jad", "Yt-HurKot"}) {
			counts.put(name, 0);
		}
		for (int i = 0; i < rt4.NpcList.npcs.length; i++) {
			final rt4.Npc npc = rt4.NpcList.npcs[i];
			if (npc == null || npc.type == null || !isWaveMonster(npc.type.id)) {
				continue;
			}
			final String name = NAMES.get(npc.type.id);
			if (name != null) {
				counts.merge(name, 1, Integer::sum);
			}
		}
		return counts;
	}

	static String remainingSummary(Map<String, Integer> counts) {
		if (counts == null || counts.isEmpty()) {
			return "Spawning";
		}
		final StringBuilder out = new StringBuilder();
		int total = 0;
		for (Map.Entry<String, Integer> entry : counts.entrySet()) {
			final int count = entry.getValue();
			if (count <= 0) {
				continue;
			}
			total += count;
			if (out.length() > 0) {
				out.append(", ");
			}
			out.append(count).append(' ').append(entry.getKey());
		}
		return total == 0 ? "Cleared" : out.toString();
	}
}
