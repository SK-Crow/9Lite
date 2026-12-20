package rt4;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 9Lite bank organizer view (step 783).
 *
 * <p>The organizer does not change the server bank container. It lays a sorted
 * view over the existing {@link BankPlaceholders} view: every item id gets a
 * remembered visual slot and tab (1-8, or 0 for the main tab), and the bank tab
 * count varbits are adjusted to that layout. Items are looked up by item id, so
 * a deposit or withdrawal keeps the rest of the sorted layout in place.</p>
 */
public final class BankOrganizer {
	private static final int TAB_COUNT = 8;
	private static final int TAB_VARBIT_FIRST = 4885;
	private static final int INSERT_MODE_VARBIT = 7000;

	public static final int TAB_MAIN = 0;
	public static final int TAB_COUNT_MAX = TAB_COUNT;

	private static final class Place {
		final int slot;
		final int tab;

		Place(int slot, int tab) {
			this.slot = slot;
			this.tab = Math.max(0, Math.min(TAB_COUNT, tab));
		}
	}

	private static final class Entry {
		final int baseSlot;
		final int tab;

		Entry(int baseSlot, int tab) {
			this.baseSlot = baseSlot;
			this.tab = tab;
		}
	}

	private static final class Ref {
		final int itemId;
		int tab;

		Ref(int itemId, int tab) {
			this.itemId = itemId;
			this.tab = tab;
		}
	}

	private static boolean active;
	private static final Map<Integer, Place> places = new LinkedHashMap<>();
	private static List<Entry> view = Collections.emptyList();
	private static final int[] tabCounts = new int[TAB_COUNT + 1];
	private static boolean dirty = true;

	private BankOrganizer() {
	}

	public static boolean isActive() {
		return active && !places.isEmpty();
	}

	public static boolean hasLayout() {
		return !places.isEmpty();
	}

	/** Whether any saved item is in a numbered tab rather than the main tab. */
	public static boolean hasTabbedLayout() {
		for (Place place : places.values()) {
			if (place.tab > 0) {
				return true;
			}
		}
		return false;
	}

	/** The saved layout as {itemId, tab} pairs in slot order. */
	public static List<int[]> layoutEntries() {
		final List<Map.Entry<Integer, Place>> ordered = new ArrayList<>(places.entrySet());
		ordered.sort(Comparator.comparingInt(e -> e.getValue().slot));
		final List<int[]> entries = new ArrayList<>(ordered.size());
		for (Map.Entry<Integer, Place> entry : ordered) {
			entries.add(new int[]{entry.getKey(), entry.getValue().tab});
		}
		return entries;
	}

	/** Called whenever the underlying placeholder view or bank container changes. */
	public static void markDirty() {
		dirty = true;
	}

	/** Replaces the organizer layout. itemIds and tabs have the same length. */
	public static void organize(int[] itemIds, int[] tabs) {
		if (itemIds == null || tabs == null || itemIds.length != tabs.length) {
			return;
		}
		places.clear();
		for (int i = 0; i < itemIds.length; i++) {
			if (itemIds[i] >= 0) {
				places.put(itemIds[i], new Place(i, tabs[i]));
			}
		}
		active = !places.isEmpty();
		dirty = true;
		notifyChanged();
	}

	/** Puts every item in the main tab in the order the base bank view has. */
	public static void unsort(int[] itemIds) {
		if (itemIds == null) {
			clear();
			return;
		}
		int[] tabs = new int[itemIds.length];
		organize(itemIds, tabs);
	}

	/** Removes the organizer override and returns to the base bank view. */
	public static void clear() {
		places.clear();
		active = false;
		view = Collections.emptyList();
		tabCounts[0] = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			tabCounts[t] = 0;
		}
		dirty = true;
		notifyChanged();
	}

	/** Plugin shutdown: hide the organized view but keep the saved layout. */
	public static void stop() {
		active = false;
		view = Collections.emptyList();
		dirty = true;
	}

	public static void restore(String serialized) {
		places.clear();
		if (serialized != null && !serialized.isEmpty()) {
			int slot = 0;
			for (String part : serialized.split("[,;]")) {
				final String trimmed = part.trim();
				if (trimmed.isEmpty()) {
					continue;
				}
				final int colon = trimmed.indexOf(':');
				if (colon <= 0) {
					continue;
				}
				try {
					final int itemId = Integer.parseInt(trimmed.substring(0, colon).trim());
					final int tab = Integer.parseInt(trimmed.substring(colon + 1).trim());
					if (itemId >= 0) {
						places.put(itemId, new Place(slot++, tab));
					}
				} catch (NumberFormatException ignored) {
					// A stray token in the saved string is skipped.
				}
			}
		}
		active = !places.isEmpty();
		dirty = true;
		if (active) {
			notifyChanged();
		}
	}

	public static String saveConfig() {
		if (places.isEmpty()) {
			return "";
		}
		final List<Map.Entry<Integer, Place>> ordered = new ArrayList<>(places.entrySet());
		ordered.sort(Comparator.comparingInt(e -> e.getValue().slot));
		final StringBuilder builder = new StringBuilder();
		for (Map.Entry<Integer, Place> entry : ordered) {
			if (builder.length() > 0) {
				builder.append(',');
			}
			builder.append(entry.getKey()).append(':').append(entry.getValue().tab);
		}
		return builder.toString();
	}

	public static void update() {
		if (isActive()) {
			ensureView();
		}
	}

	private static void ensureView() {
		if (dirty) {
			rebuild();
			dirty = false;
		}
	}

	private static int tabRank(int tab) {
		return tab <= 0 || tab > TAB_COUNT ? TAB_COUNT + 1 : tab;
	}

	private static void rebuild() {
		final int baseSize = BankPlaceholders.viewSize();
		final List<Entry> entries = new ArrayList<>(baseSize);
		final boolean[] used = new boolean[baseSize];
		if (active && !places.isEmpty()) {
			final Map<Integer, Integer> baseById = new HashMap<>();
			for (int i = 0; i < baseSize; i++) {
				final int itemId = BankPlaceholders.virtualItemType(i);
				if (itemId >= 0 && !baseById.containsKey(itemId)) {
					baseById.put(itemId, i);
				}
			}
			final List<Map.Entry<Integer, Place>> ordered = new ArrayList<>(places.entrySet());
			ordered.sort(Comparator.comparingInt(e -> e.getValue().slot));
			for (Map.Entry<Integer, Place> entry : ordered) {
				final Integer baseSlot = baseById.get(entry.getKey());
				if (baseSlot == null || used[baseSlot]) {
					continue;
				}
				used[baseSlot] = true;
				entries.add(new Entry(baseSlot, entry.getValue().tab));
			}
		}
		for (int i = 0; i < baseSize; i++) {
			if (!used[i]) {
				entries.add(new Entry(i, TAB_MAIN));
			}
		}
		entries.sort(Comparator.comparingInt(e -> tabRank(e.tab)));
		view = entries;
		for (int t = 0; t <= TAB_COUNT; t++) {
			tabCounts[t] = 0;
		}
		for (Entry entry : view) {
			if (entry.tab >= 1 && entry.tab <= TAB_COUNT) {
				tabCounts[entry.tab]++;
			}
		}
	}

	private static int baseSlotForVisual(int visualSlot) {
		ensureView();
		if (visualSlot < 0 || visualSlot >= view.size()) {
			return -1;
		}
		return view.get(visualSlot).baseSlot;
	}

	public static int virtualItemType(int slot) {
		if (!isActive()) {
			return BankPlaceholders.virtualItemType(slot);
		}
		final int baseSlot = baseSlotForVisual(slot);
		return baseSlot < 0 ? -1 : BankPlaceholders.virtualItemType(baseSlot);
	}

	public static int virtualItemCount(int slot) {
		if (!isActive()) {
			return BankPlaceholders.virtualItemCount(slot);
		}
		final int baseSlot = baseSlotForVisual(slot);
		return baseSlot < 0 ? 0 : BankPlaceholders.virtualItemCount(baseSlot);
	}

	public static int virtualSlotTotal(int itemId) {
		return BankPlaceholders.virtualSlotTotal(itemId);
	}

	public static int serverSlotForVisual(int slot) {
		if (!isActive()) {
			return BankPlaceholders.serverSlotForVisual(slot);
		}
		final int baseSlot = baseSlotForVisual(slot);
		return baseSlot < 0 ? -1 : BankPlaceholders.serverSlotForVisual(baseSlot);
	}

	public static boolean isVisualPlaceholder(int slot) {
		if (!isActive()) {
			return BankPlaceholders.isVisualPlaceholder(slot);
		}
		final int baseSlot = baseSlotForVisual(slot);
		return baseSlot >= 0 && BankPlaceholders.isVisualPlaceholder(baseSlot);
	}

	public static boolean isBankPlaceholderComponent(Component component) {
		if (!isActive()) {
			return BankPlaceholders.isBankPlaceholderComponent(component);
		}
		if (component == null || component.type != 5
			|| component.id != BankPlaceholders.BANK_MENU_COMPONENT_ID
			|| component.createdComponentId < 0) {
			return false;
		}
		ensureView();
		return isVisualPlaceholder(component.createdComponentId)
			&& virtualItemType(component.createdComponentId) == component.objId;
	}

	public static int tabForVisual(int visualSlot) {
		if (!isActive()) {
			return BankPlaceholders.tabForVisual(visualSlot);
		}
		ensureView();
		if (visualSlot < 0 || visualSlot >= view.size()) {
			return -1;
		}
		return view.get(visualSlot).tab;
	}

	public static int adjustVarbit(int id, int adjustedValue) {
		if (!isActive()) {
			return BankPlaceholders.adjustVarbit(id, adjustedValue);
		}
		if (id < TAB_VARBIT_FIRST || id > TAB_VARBIT_FIRST + TAB_COUNT - 1) {
			return adjustedValue;
		}
		ensureView();
		return tabCounts[id - (TAB_VARBIT_FIRST - 1)];
	}

	/** Swaps or inserts two visual slots while keeping the organizer layout. */
	public static void onVisualSwap(int sourceVisual, int targetVisual) {
		if (!isActive()) {
			BankPlaceholders.onVisualSwap(sourceVisual, targetVisual);
			return;
		}
		if (sourceVisual == targetVisual || sourceVisual < 0 || targetVisual < 0) {
			return;
		}
		ensureView();
		if (sourceVisual >= view.size() || targetVisual >= view.size()) {
			return;
		}
		final List<Ref> refs = currentRefs();
		if (sourceVisual >= refs.size() || targetVisual >= refs.size()) {
			return;
		}
		final Ref source = refs.get(sourceVisual);
		final Ref target = refs.get(targetVisual);
		final int sourceTab = source.tab;
		final int targetTab = target.tab;
		if (VarpDomain.getVarbitRaw(INSERT_MODE_VARBIT) == 1) {
			refs.remove(sourceVisual);
			int at = targetVisual;
			if (at > refs.size()) {
				at = refs.size();
			}
			if (at < 0) {
				at = 0;
			}
			source.tab = targetTab;
			refs.add(at, source);
		} else {
			refs.set(sourceVisual, target);
			refs.set(targetVisual, source);
			source.tab = targetTab;
			target.tab = sourceTab;
		}
		applyRefs(refs);
	}

	/** Moves a visual bank item into another tab, at the end of that tab. */
	public static boolean onVisualTabMove(int visualSlot, int tabIndex) {
		if (!isActive()) {
			return BankPlaceholders.onVisualTabMove(visualSlot, tabIndex);
		}
		if (visualSlot < 0 || tabIndex < 0 || tabIndex > TAB_COUNT) {
			return false;
		}
		ensureView();
		if (visualSlot >= view.size()) {
			return false;
		}
		final List<Ref> refs = currentRefs();
		if (visualSlot >= refs.size()) {
			return false;
		}
		final Ref moved = refs.remove(visualSlot);
		moved.tab = tabIndex;
		int insertAt;
		if (tabIndex == TAB_MAIN) {
			insertAt = refs.size();
		} else {
			insertAt = -1;
			for (int i = refs.size() - 1; i >= 0; i--) {
				if (refs.get(i).tab == tabIndex) {
					insertAt = i + 1;
					break;
				}
			}
			if (insertAt < 0) {
				insertAt = refs.size();
				for (int i = 0; i < refs.size(); i++) {
					if (tabRank(refs.get(i).tab) > tabRank(tabIndex)) {
						insertAt = i;
						break;
					}
				}
			}
		}
		refs.add(insertAt, moved);
		applyRefs(refs);
		return true;
	}

	private static List<Ref> currentRefs() {
		final List<Ref> refs = new ArrayList<>(view.size());
		for (Entry entry : view) {
			final int itemId = BankPlaceholders.virtualItemType(entry.baseSlot);
			if (itemId >= 0) {
				refs.add(new Ref(itemId, entry.tab));
			}
		}
		return refs;
	}

	private static void applyRefs(List<Ref> refs) {
		places.clear();
		for (int i = 0; i < refs.size(); i++) {
			final Ref ref = refs.get(i);
			places.put(ref.itemId, new Place(i, ref.tab));
		}
		active = !places.isEmpty();
		dirty = true;
		notifyChanged();
	}

	private static void notifyChanged() {
		Inv.updatedInventories[Inv.updatedInventoriesWriterIndex++ & 0x1F] = BankPlaceholders.BANK_CONTAINER;
	}
}
