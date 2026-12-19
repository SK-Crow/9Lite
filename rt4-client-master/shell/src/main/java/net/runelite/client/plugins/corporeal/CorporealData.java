/*
 * 9Lite Corporeal Beast data (not RuneLite code).
 *
 * The NPC ids, dark core, stomp animation and graphic, lair bounds, spawn tile
 * and spirit shield item ids come from 2009scape's CorporealBeastNPC,
 * CorpAreaController, npc_configs.json, npc_spawns.json and
 * SpiritShieldBlessListener.
 */
package net.runelite.client.plugins.corporeal;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CorporealData {
	public static final int CORP_NPC_ID = 8133;
	public static final int DARK_CORE_NPC_ID = 8127;
	public static final int STOMP_ANIMATION = 10496;
	public static final int STOMP_GRAPHIC = 1834;

	public static final int REGION_MIN_X = 2974;
	public static final int REGION_MIN_Y = 4369;
	public static final int REGION_MAX_X = 3007;
	public static final int REGION_MAX_Y = 4400;
	public static final int SPAWN_X = 2993;
	public static final int SPAWN_Y = 4380;
	public static final int VIEW_RANGE = 15;

	/** npc_configs.json respawn_delay for 8133, also the Boss Timers entry. */
	public static final int RESPAWN_TICKS = 80;
	public static final long TICK_MS = 600L;
	public static final long RESPAWN_MS = RESPAWN_TICKS * TICK_MS;

	public static final int SPIRIT_SHIELD = 13734;
	public static final int BLESSED_SPIRIT_SHIELD = 13736;
	public static final int HOLY_ELIXIR = 13754;

	public static final int INVENTORY_CONTAINER = 93;
	public static final int BANK_CONTAINER = 95;

	public enum SpiritShield {
		ARCANE("Arcane", "Arcane spirit shield", 13746, 13738),
		DIVINE("Divine", "Divine spirit shield", 13748, 13740),
		ELYSIAN("Elysian", "Elysian spirit shield", 13750, 13742),
		SPECTRAL("Spectral", "Spectral spirit shield", 13752, 13744);

		public final String displayName;
		public final String finishedName;
		public final int sigilId;
		public final int shieldId;

		SpiritShield(String displayName, String finishedName, int sigilId, int shieldId) {
			this.displayName = displayName;
			this.finishedName = finishedName;
			this.sigilId = sigilId;
			this.shieldId = shieldId;
		}
	}

	/** One spirit shield's owned pieces, from the inventory, bank and equipment. */
	public static final class ShieldPieces {
		public final SpiritShield shield;
		public final boolean finishedShield;
		public final boolean sigil;
		public final boolean elixir;
		public final boolean spiritShield;

		ShieldPieces(SpiritShield shield, boolean finishedShield, boolean sigil,
			boolean elixir, boolean spiritShield) {
			this.shield = shield;
			this.finishedShield = finishedShield;
			this.sigil = sigil;
			this.elixir = elixir;
			this.spiritShield = spiritShield;
		}

		/** 0 to 3: the sigil, the holy elixir and a spirit shield (or blessed one). */
		public int ownedCount() {
			if (finishedShield) {
				return 3;
			}
			int count = 0;
			if (sigil) {
				count++;
			}
			if (elixir) {
				count++;
			}
			if (spiritShield) {
				count++;
			}
			return count;
		}

		public String ownedText() {
			if (finishedShield) {
				return shield.finishedName;
			}
			final StringBuilder out = new StringBuilder();
			if (sigil) {
				append(out, "Sigil");
			}
			if (elixir) {
				append(out, "Elixir");
			}
			if (spiritShield) {
				append(out, "Spirit shield");
			}
			return out.length() == 0 ? "None" : out.toString();
		}

		public String missingText() {
			if (finishedShield) {
				return "Complete";
			}
			final StringBuilder out = new StringBuilder();
			if (!sigil) {
				append(out, "Sigil");
			}
			if (!elixir) {
				append(out, "Elixir");
			}
			if (!spiritShield) {
				append(out, "Spirit shield");
			}
			return out.length() == 0 ? "Ready to attach" : out.toString();
		}
	}

	private CorporealData() {
	}

	public static boolean isInLair(int x, int y) {
		return x >= REGION_MIN_X && x <= REGION_MAX_X && y >= REGION_MIN_Y && y <= REGION_MAX_Y;
	}

	/** True when the player is close enough to the spawn tile to see the Beast. */
	public static boolean isNearSpawn(int x, int y) {
		return Math.abs(x - SPAWN_X) < VIEW_RANGE && Math.abs(y - SPAWN_Y) < VIEW_RANGE;
	}

	public static boolean isStomp(int animationId, int graphicId) {
		return animationId == STOMP_ANIMATION || graphicId == STOMP_GRAPHIC;
	}

	public static boolean isCorpKillMessage(String message) {
		return message != null && message.contains("Your Corporeal Beast killcount is now:");
	}

	/**
	 * Builds the piece state for one shield from owned item counts.
	 * A owned item has a count greater than zero.
	 */
	public static ShieldPieces piecesFor(SpiritShield shield, Map<Integer, Integer> ownedCounts) {
		final int finished = owned(ownedCounts, shield.shieldId);
		final boolean sigil = owned(ownedCounts, shield.sigilId) > 0;
		final boolean elixir = owned(ownedCounts, HOLY_ELIXIR) > 0;
		final boolean spirit = owned(ownedCounts, SPIRIT_SHIELD) > 0
			|| owned(ownedCounts, BLESSED_SPIRIT_SHIELD) > 0;
		return new ShieldPieces(shield, finished > 0, sigil, elixir, spirit);
	}

	/** Builds the piece state for all four shields from owned item counts. */
	public static Map<SpiritShield, ShieldPieces> allPieces(Map<Integer, Integer> ownedCounts) {
		final Map<SpiritShield, ShieldPieces> out = new LinkedHashMap<>();
		for (SpiritShield shield : SpiritShield.values()) {
			out.put(shield, piecesFor(shield, ownedCounts));
		}
		return out;
	}

	/** Merges item counts from one container into the map, ignoring empty slots. */
	public static void addContainer(Map<Integer, Integer> ownedCounts, int[] itemIds, int[] stackSizes) {
		if (itemIds == null || ownedCounts == null) {
			return;
		}
		for (int slot = 0; slot < itemIds.length; slot++) {
			final int id = itemIds[slot];
			if (id < 0) {
				continue;
			}
			final int amount = stackSizes == null || slot >= stackSizes.length
				? 1 : Math.max(1, stackSizes[slot]);
			ownedCounts.merge(id, amount, Integer::sum);
		}
	}

	public static String formatTime(long millis) {
		if (millis <= 0L) {
			return "0:00";
		}
		final long totalSeconds = (millis + 999L) / 1000L;
		return (totalSeconds / 60L) + ":" + (totalSeconds % 60L < 10L ? "0" : "")
			+ (totalSeconds % 60L);
	}

	private static int owned(Map<Integer, Integer> counts, int itemId) {
		if (counts == null) {
			return 0;
		}
		final Integer value = counts.get(itemId);
		return value == null ? 0 : value;
	}

	private static void append(StringBuilder out, String value) {
		if (out.length() > 0) {
			out.append(", ");
		}
		out.append(value);
	}
}
