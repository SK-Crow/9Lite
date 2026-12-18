package rt4;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 9Lite: the client-side bank placeholder view (step 704, draggable in step 714,
 * tab-aware in step 731).
 *
 * <p>2009scape's bank container has no placeholder entries, so this class keeps
 * a virtual banking order beside the real container 95. Marked items are shown
 * at their remembered visual slot whether the real stack is there or not. A
 * marked item with no real stack is a placeholder: the bank script sees it as a
 * slot with item id and count 1 so it builds the ordinary bank slot component,
 * and the renderer draws that slot faded with no count. Clicks are mapped back
 * to the real bank slot, and attempts to withdraw a missing placeholder are
 * dropped.</p>
 *
 * <p>The view is kept per bank tab. Empty placeholders add one visual slot to
 * their tab, and the bank tab count varbits (4885-4892) are adjusted by that
 * extra slot so the bank script's tab ranges stay aligned with the view. Raw
 * container changes (withdraw, deposit, swap, insert, tab move) are applied to
 * the old view tab by tab, so placeholders and moved real items keep their
 * visual positions instead of shifting across tabs.</p>
 */
public final class BankPlaceholders {
	public static final int BANK_CONTAINER = 95;
	public static final int BANK_INTERFACE = 762;
	public static final int BANK_MENU = 73;
	public static final int BANK_MENU_COMPONENT_ID = (BANK_INTERFACE << 16) | BANK_MENU;

	private static final int TAB_COUNT = 8;
	private static final int TAB_VARBIT_FIRST = 4885;
	private static final int INSERT_MODE_VARBIT = 7000;

	private static final class Raw {
		final int itemId;
		final int count;
		final int slot;

		Raw(int itemId, int count, int slot) {
			this.itemId = itemId;
			this.count = count;
			this.slot = slot;
		}
	}

	public static final class Entry {
		public final int itemId;
		public final int count;
		public final int rawSlot;
		public final boolean placeholder;

		Entry(int itemId, int count, int rawSlot, boolean placeholder) {
			this.itemId = itemId;
			this.count = count;
			this.rawSlot = rawSlot;
			this.placeholder = placeholder;
		}

		/** The count the bank script gets: 1 lets it create the slot component. */
		public int scriptCount() {
			return placeholder ? 1 : count;
		}
	}

	private static final class Mark {
		final int itemId;
		int slot;
		int tab;

		Mark(int itemId, int slot, int tab) {
			this.itemId = itemId;
			this.slot = slot;
			this.tab = tab;
		}
	}

	private static final class Placement {
		final int slot;
		final int itemId;
		final Entry entry;
		final int oldIndex;

		Placement(int slot, int itemId, Entry entry) {
			this(slot, itemId, entry, 0);
		}

		Placement(int slot, int itemId, Entry entry, int oldIndex) {
			this.slot = slot;
			this.itemId = itemId;
			this.entry = entry;
			this.oldIndex = oldIndex;
		}
	}

	private static boolean enabled;
	private static final Map<Integer, Mark> marks = new LinkedHashMap<>();
	/** Visual slots of real, unmarked items moved by a placeholder drag-swap. */
	private static final Map<Integer, Integer> order = new LinkedHashMap<>();
	private static List<Entry> view = Collections.emptyList();
	private static List<Raw> lastRaw = Collections.emptyList();
	private static int[] lastRawTabCounts = new int[TAB_COUNT + 1];
	private static int[] lastAdjustedTabCounts = new int[TAB_COUNT + 1];
	private static int lastMainCount;
	private static boolean snapshotReady;
	private static boolean dirty = true;

	private BankPlaceholders() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void setEnabled(boolean on) {
		enabled = on;
		dirty = true;
	}

	/** Loads the saved itemId:visualSlot pairs and turns the view on. */
	public static void start(String serialized) {
		start(serialized, "");
	}

	/** Loads marked items and the saved visual positions of moved real items. */
	public static void start(String serialized, String serializedOrder) {
		marks.clear();
		order.clear();
		if (serialized != null) {
			for (String part : serialized.split("[,;]")) {
				String trimmed = part.trim();
				if (trimmed.isEmpty()) {
					continue;
				}
				int colon = trimmed.indexOf(':');
				if (colon <= 0) {
					continue;
				}
				try {
					int itemId = Integer.parseInt(trimmed.substring(0, colon).trim());
					String rest = trimmed.substring(colon + 1).trim();
					int secondColon = rest.indexOf(':');
					int slot = Integer.parseInt(secondColon >= 0 ? rest.substring(0, secondColon).trim() : rest);
					int tab = -1;
					if (secondColon >= 0) {
						tab = Integer.parseInt(rest.substring(secondColon + 1).trim());
					}
					if (itemId >= 0 && slot >= 0) {
						marks.put(itemId, new Mark(itemId, slot, tab >= 0 && tab <= TAB_COUNT ? tab : -1));
					}
				} catch (NumberFormatException ignored) {
					// A stray token in the saved string is skipped.
				}
			}
		}
		if (serializedOrder != null) {
			for (String part : serializedOrder.split("[,;]")) {
				String trimmed = part.trim();
				if (trimmed.isEmpty()) {
					continue;
				}
				int colon = trimmed.indexOf(':');
				if (colon <= 0) {
					continue;
				}
				try {
					int itemId = Integer.parseInt(trimmed.substring(0, colon).trim());
					int slot = Integer.parseInt(trimmed.substring(colon + 1).trim());
					if (itemId >= 0 && slot >= 0 && !marks.containsKey(itemId)) {
						order.put(itemId, slot);
					}
				} catch (NumberFormatException ignored) {
					// A stray token in the saved string is skipped.
				}
			}
		}
		resetSnapshot();
		enabled = true;
		dirty = true;
	}

	public static void stop() {
		enabled = false;
		resetSnapshot();
		dirty = true;
	}

	private static void resetSnapshot() {
		view = Collections.emptyList();
		lastRaw = Collections.emptyList();
		lastRawTabCounts = new int[TAB_COUNT + 1];
		lastAdjustedTabCounts = new int[TAB_COUNT + 1];
		lastMainCount = 0;
		snapshotReady = false;
	}

	public static String saveConfig() {
		if (marks.isEmpty()) {
			return "";
		}
		final List<Integer> ids = new ArrayList<>(marks.keySet());
		Collections.sort(ids);
		final StringBuilder builder = new StringBuilder();
		for (Integer id : ids) {
			if (builder.length() > 0) {
				builder.append(',');
			}
			final Mark mark = marks.get(id);
			builder.append(id).append(':').append(mark.slot).append(':').append(mark.tab);
		}
		return builder.toString();
	}

	/** Persists the visual slots of real items moved by a placeholder swap. */
	public static String saveOrderConfig() {
		if (order.isEmpty()) {
			return "";
		}
		final List<Integer> ids = new ArrayList<>(order.keySet());
		Collections.sort(ids);
		final StringBuilder builder = new StringBuilder();
		for (Integer id : ids) {
			if (builder.length() > 0) {
				builder.append(',');
			}
			builder.append(id).append(':').append(order.get(id));
		}
		return builder.toString();
	}

	public static boolean isMarked(int itemId) {
		return marks.containsKey(itemId);
	}

	public static void mark(int itemId, int visualSlot) {
		if (!enabled || itemId < 0 || visualSlot < 0) {
			return;
		}
		ensureView();
		final int index = indexOfItem(itemId);
		if (index < 0) {
			return;
		}
		marks.put(itemId, new Mark(itemId, index, tabForVisual(index)));
		order.remove(itemId);
		normalizeMarkTabs();
		syncPlacementSlots();
		notifyViewChanged();
	}

	/**
	 * Removes a placeholder mark. A marked item that still has stock stays at
	 * its visual slot as an ordinary moved item (no shift). An empty
	 * placeholder disappears, so the items after it shift left by one.
	 */
	public static void unmark(int itemId) {
		if (!enabled) {
			return;
		}
		ensureView();
		final Mark mark = marks.remove(itemId);
		if (mark == null) {
			return;
		}
		final int index = indexOfItem(itemId);
		if (index >= 0) {
			final Entry entry = view.get(index);
			if (entry.placeholder) {
				view.remove(index);
			} else {
				order.put(itemId, index);
			}
		}
		normalizeMarkTabs();
		syncPlacementSlots();
		notifyViewChanged();
	}

	/** Called when container 95 is updated or cleared. */
	public static void markDirty() {
		dirty = true;
		BankOrganizer.markDirty();
	}

	/** Whether a varp carries one of the bank tab count varbits (4885-4892). */
	public static boolean isTabCountVarp(int varpId) {
		for (int t = 1; t <= TAB_COUNT; t++) {
			final VarbitType type = VarbitTypeList.get(TAB_VARBIT_FIRST - 1 + t);
			if (type != null && type.baseVar == varpId) {
				return true;
			}
		}
		return false;
	}

	/** A logout or reset drops the raw snapshot, but keeps the saved slots. */
	public static void onSessionClear() {
		resetSnapshot();
		dirty = true;
		BankOrganizer.markDirty();
	}

	/**
	 * Returns the bank tab index for a bank tab component: 0 for the main (all
	 * items) tab, 1 to 8 for the numbered tabs, or -1 for any other component.
	 */
	public static int bankTabIndexForComponent(int componentId) {
		if ((componentId >>> 16) != BANK_INTERFACE) {
			return -1;
		}
		final int child = componentId & 0xFFFF;
		if (child == 41 || child == 74) {
			return 0;
		}
		if (child >= 25 && child <= 39 && (child & 1) == 1) {
			return (41 - child) / 2;
		}
		return -1;
	}

	/** The bank tab component id for a tab index (0 = main, 1-8 = tabs). */
	public static int tabComponentId(int tabIndex) {
		if (tabIndex < 0 || tabIndex > TAB_COUNT) {
			return -1;
		}
		return (BANK_INTERFACE << 16) | (41 - 2 * tabIndex);
	}

	/** The tab index that holds a visual slot, or -1 when out of range. */
	public static int tabForVisual(int visualSlot) {
		if (!enabled) {
			return -1;
		}
		ensureView();
		if (visualSlot < 0 || visualSlot >= view.size()) {
			return -1;
		}
		int start = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			final int end = start + lastAdjustedTabCounts[t];
			if (visualSlot < end) {
				return t;
			}
			start = end;
		}
		return 0;
	}

	/**
	 * Moves a visual bank slot into a bank tab on the client. tabIndex 0 is the
	 * main (all items) tab; 1 to 8 are the numbered tabs. An empty placeholder
	 * has no server slot, so this keeps it in the tab the player dragged it to
	 * instead of sending its visual slot to the server.
	 */
	public static boolean onVisualTabMove(int visualSlot, int tabIndex) {
		if (!enabled || visualSlot < 0 || tabIndex < 0) {
			return false;
		}
		ensureView();
		if (visualSlot >= view.size()) {
			return false;
		}
		final Entry entry = view.get(visualSlot);
		if (!isPlacement(entry.itemId)) {
			// A free raw item is moved by the server's tab move packet.
			return false;
		}
		final int sourceTab = tabForVisual(visualSlot);
		final int targetEnd = tabEnd(tabIndex);
		int insertAt = targetEnd;
		if (visualSlot < insertAt) {
			insertAt--;
		}
		view.remove(visualSlot);
		if (insertAt > view.size()) {
			insertAt = view.size();
		}
		if (insertAt < 0) {
			insertAt = 0;
		}
		view.add(insertAt, entry);
		final Mark movedMark = marks.get(entry.itemId);
		if (movedMark != null) {
			movedMark.tab = tabIndex;
		}
		normalizeMarkTabs();
		syncPlacementSlots();
		notifyViewChanged();
		return true;
	}

	/**
	 * Swaps (or inserts, in insert mode) two visual bank slots. A placeholder
	 * has no server slot, so the move is done here. When the server will also
	 * change the raw container, the affected tabs are frozen so the raw change
	 * keeps the visual result.
	 */
	public static void onVisualSwap(int sourceVisual, int targetVisual) {
		if (!enabled || sourceVisual == targetVisual || sourceVisual < 0 || targetVisual < 0) {
			return;
		}
		ensureView();
		if (sourceVisual >= view.size() || targetVisual >= view.size()) {
			return;
		}
		final Entry source = view.get(sourceVisual);
		final Entry target = view.get(targetVisual);
		final int sourceTab = tabForVisual(sourceVisual);
		final int targetTab = tabForVisual(targetVisual);
		final boolean insert = VarpDomain.getVarbitRaw(INSERT_MODE_VARBIT) == 1;
		if (insert) {
			final Entry moved = view.remove(sourceVisual);
			int at = targetVisual;
			if (at > view.size()) {
				at = view.size();
			}
			view.add(at, moved);
			final Mark movedMark = marks.get(moved.itemId);
			if (movedMark != null) {
				movedMark.tab = targetTab;
			}
		} else {
			Collections.swap(view, sourceVisual, targetVisual);
			final Mark sourceMark = marks.get(source.itemId);
			if (sourceMark != null) {
				sourceMark.tab = targetTab;
			}
			final Mark targetMark = marks.get(target.itemId);
			if (targetMark != null) {
				targetMark.tab = sourceTab;
			}
		}
		normalizeMarkTabs();
		// Keep every unmarked real item in the affected tabs at its current
		// visual slot, so a placeholder swap, including one with no server
		// change, is remembered after a restart.
		freezeTab(sourceTab);
		if (targetTab != sourceTab) {
			freezeTab(targetTab);
		}
		syncPlacementSlots();
		notifyViewChanged();
	}

	/**
	 * Re-runs the open bank interface's container callback so the item icons and
	 * menu slots match the virtual view. The server container did not change for
	 * a placeholder move, so the client sends this as a local change.
	 */
	private static void notifyViewChanged() {
		dirty = true;
		BankOrganizer.markDirty();
		Inv.updatedInventories[Inv.updatedInventoriesWriterIndex++ & 0x1F] = BANK_CONTAINER;
	}

	private static boolean isPlacement(int itemId) {
		return marks.containsKey(itemId) || order.containsKey(itemId);
	}

	private static int indexOfItem(int itemId) {
		for (int i = 0; i < view.size(); i++) {
			if (view.get(i).itemId == itemId) {
				return i;
			}
		}
		return -1;
	}

	private static void syncPlacementSlots() {
		for (int i = 0; i < view.size(); i++) {
			final Entry entry = view.get(i);
			final Mark mark = marks.get(entry.itemId);
			if (mark != null) {
				mark.slot = i;
			} else if (order.containsKey(entry.itemId)) {
				order.put(entry.itemId, i);
			}
		}
	}

	private static int sumAdjustedTabs() {
		int sum = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			sum += lastAdjustedTabCounts[t];
		}
		return sum;
	}

	private static int tabEnd(int tabIndex) {
		if (tabIndex == 0) {
			return view.size();
		}
		int end = 0;
		for (int t = 1; t <= tabIndex; t++) {
			end += lastAdjustedTabCounts[t];
		}
		return Math.min(end, view.size());
	}

	/**
	 * Turns every free raw item in a tab into a moved item at its current
	 * visual slot. Used after a client drag that the server will also apply, so
	 * the server's raw reorder does not move the other items in that tab.
	 */
	private static void freezeTab(int tabIndex) {
		if (tabIndex < 0) {
			return;
		}
		int start = 0;
		final int end;
		if (tabIndex == 0) {
			start = sumAdjustedTabs();
			end = view.size();
		} else {
			for (int t = 1; t < tabIndex; t++) {
				start += lastAdjustedTabCounts[t];
			}
			end = Math.min(view.size(), start + lastAdjustedTabCounts[tabIndex]);
		}
		for (int i = start; i < end; i++) {
			final Entry entry = view.get(i);
			if (!marks.containsKey(entry.itemId) && !order.containsKey(entry.itemId)) {
				order.put(entry.itemId, i);
			}
		}
	}

	/**
	 * Maps a visual bank slot to the real slot in container 95, or -1 for an
	 * empty placeholder (which has no real item).
	 */
	public static int serverSlotForVisual(int visualSlot) {
		ensureView();
		if (visualSlot < 0 || visualSlot >= view.size()) {
			return -1;
		}
		return view.get(visualSlot).rawSlot;
	}

	public static boolean isVisualPlaceholder(int visualSlot) {
		ensureView();
		return visualSlot >= 0 && visualSlot < view.size() && view.get(visualSlot).placeholder;
	}

	public static boolean isBankPlaceholderComponent(Component component) {
		if (!enabled || component == null || component.type != 5
			|| component.id != BANK_MENU_COMPONENT_ID || component.createdComponentId < 0) {
			return false;
		}
		ensureView();
		final int slot = component.createdComponentId;
		if (slot < 0 || slot >= view.size()) {
			return false;
		}
		final Entry entry = view.get(slot);
		return entry.placeholder && entry.itemId == component.objId;
	}

	/** The number of visual slots in the base bank view (step 783). */
	public static int viewSize() {
		ensureView();
		return view.size();
	}

	public static int virtualItemType(int slot) {
		ensureView();
		return slot >= 0 && slot < view.size() ? view.get(slot).itemId : -1;
	}

	public static int virtualItemCount(int slot) {
		ensureView();
		return slot >= 0 && slot < view.size() ? view.get(slot).scriptCount() : 0;
	}

	public static int virtualSlotTotal(int itemId) {
		ensureView();
		int total = 0;
		for (Entry entry : view) {
			if (entry.itemId == itemId) {
				total += entry.scriptCount();
			}
		}
		return total;
	}

	/** Lets the plugin persist slot shifts after a container update. */
	public static void update() {
		if (enabled) {
			ensureView();
		}
	}

	/**
	 * Adds the empty placeholders of a tab to the bank's tab count varbit so
	 * the bank script's tab ranges include the virtual slots.
	 */
	public static int adjustVarbit(int id, int rawValue) {
		if (!enabled || id < TAB_VARBIT_FIRST || id > TAB_VARBIT_FIRST + TAB_COUNT - 1) {
			return rawValue;
		}
		ensureView();
		if (!snapshotReady) {
			return rawValue;
		}
		final int tab = id - (TAB_VARBIT_FIRST - 1);
		return lastAdjustedTabCounts[tab];
	}

	private static void ensureView() {
		if (dirty) {
			rebuild();
			dirty = false;
		}
	}

	private static void rebuild() {
		final List<Raw> raw = readRaw();
		final int[] rawTabCounts = readRawTabCounts();
		if (!snapshotReady && raw.isEmpty() && !isBankOpen()
			&& (!marks.isEmpty() || !order.isEmpty())) {
			// After login the bank container is empty until the bank opens.
			// Keep the saved layout instead of collapsing placeholders to slot
			// 0 and dropping saved real-item positions.
			return;
		}
		if (snapshotReady && sameRaw(lastRaw, raw) && sameCounts(lastRawTabCounts, rawTabCounts)) {
			return;
		}
		if (snapshotReady) {
			transformForRawChange(raw, rawTabCounts);
		} else {
			lastRaw = raw;
			lastRawTabCounts = rawTabCounts;
			buildFromScratch(raw, rawTabCounts);
		}
		lastRaw = raw;
		lastRawTabCounts = rawTabCounts;
		snapshotReady = true;
	}

	private static boolean isBankOpen() {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (((ComponentPointer) node).interfaceId == BANK_INTERFACE) {
				return true;
			}
		}
		return false;
	}

	private static List<Raw> readRaw() {
		final List<Raw> raw = new ArrayList<>();
		final Inv inv = (Inv) Inv.objectContainerCache.get(BANK_CONTAINER);
		if (inv != null && inv.objectIds != null) {
			final int[] ids = inv.objectIds;
			final int[] counts = inv.objectStackSizes;
			for (int i = 0; i < ids.length; i++) {
				final int id = ids[i];
				if (id < 0) {
					continue;
				}
				final int count = counts != null && i < counts.length ? counts[i] : 0;
				raw.add(new Raw(id, count, i));
			}
		}
		return raw;
	}

	private static int[] readRawTabCounts() {
		final int[] counts = new int[TAB_COUNT + 1];
		for (int t = 1; t <= TAB_COUNT; t++) {
			counts[t] = Math.max(0, VarpDomain.getVarbitRaw(TAB_VARBIT_FIRST - 1 + t));
		}
		return counts;
	}

	private static int rawTabStart(int tab, int[] rawTabCounts, int rawSize) {
		if (tab <= 0) {
			int sum = 0;
			for (int t = 1; t <= TAB_COUNT; t++) {
				sum += rawTabCounts[t];
			}
			return Math.min(sum, rawSize);
		}
		int start = 0;
		for (int t = 1; t < tab; t++) {
			start += rawTabCounts[t];
		}
		return Math.min(start, rawSize);
	}

	private static int rawTabEnd(int tab, int[] rawTabCounts, int rawSize) {
		if (tab <= 0) {
			return rawSize;
		}
		final int end = rawTabStart(tab, rawTabCounts, rawSize) + rawTabCounts[tab];
		return Math.min(end, rawSize);
	}

	private static int tabOfRawSlot(int rawSlot, int[] rawTabCounts, int rawSize) {
		int start = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			final int end = Math.min(rawSize, start + rawTabCounts[t]);
			if (rawSlot < end) {
				return t;
			}
			start = end;
		}
		return 0;
	}

	private static void buildFromScratch(List<Raw> raw, int[] rawTabCounts) {
		final Map<Integer, Raw> rawById = new HashMap<>();
		for (Raw item : raw) {
			rawById.put(item.itemId, item);
		}
		for (Iterator<Integer> it = order.keySet().iterator(); it.hasNext(); ) {
			final int itemId = it.next();
			if (marks.containsKey(itemId) || !rawById.containsKey(itemId)) {
				it.remove();
			}
		}
		final List<Entry> entries = new ArrayList<>();
		for (Raw item : raw) {
			if (!marks.containsKey(item.itemId) && !order.containsKey(item.itemId)) {
				entries.add(new Entry(item.itemId, item.count, item.slot, false));
			}
		}
		final List<Placement> placements = new ArrayList<>();
		for (Mark mark : marks.values()) {
			final Raw real = rawById.get(mark.itemId);
			final Entry entry = real != null
				? new Entry(mark.itemId, real.count, real.slot, false)
				: new Entry(mark.itemId, 0, -1, true);
			placements.add(new Placement(mark.slot, mark.itemId, entry));
		}
		for (Map.Entry<Integer, Integer> moved : order.entrySet()) {
			final Raw real = rawById.get(moved.getKey());
			if (real != null) {
				placements.add(new Placement(moved.getValue(), real.itemId,
					new Entry(real.itemId, real.count, real.slot, false)));
			}
		}
		placements.sort((a, b) -> {
			final int bySlot = Integer.compare(a.slot, b.slot);
			return bySlot != 0 ? bySlot : Integer.compare(a.itemId, b.itemId);
		});
		for (Placement placement : placements) {
			final int at = Math.max(0, Math.min(placement.slot, entries.size()));
			entries.add(at, placement.entry);
		}
		view = entries;
		normalizeMarkTabs();
		syncPlacementSlots();
	}

	/** Recomputes the adjusted tab counts from the marks' stored tabs. */
	private static void computeAdjustedCountsFromMarkTabs() {
		final int[] adjusted = new int[TAB_COUNT + 1];
		for (int t = 1; t <= TAB_COUNT; t++) {
			adjusted[t] = lastRawTabCounts[t];
		}
		final Map<Integer, Raw> rawById = new HashMap<>();
		for (Raw item : lastRaw) {
			rawById.put(item.itemId, item);
		}
		for (Mark mark : marks.values()) {
			if (mark.tab < 0 || mark.tab > TAB_COUNT) {
				continue;
			}
			final Raw real = rawById.get(mark.itemId);
			final int rawTab = real != null
				? tabOfRawSlot(real.slot, lastRawTabCounts, lastRaw.size()) : -1;
			if (real == null) {
				if (mark.tab >= 1) {
					adjusted[mark.tab]++;
				}
			} else if (rawTab != mark.tab) {
				// A refilled placeholder stays in its placeholder tab even when
				// the server put the raw stack in another tab.
				if (mark.tab >= 1) {
					adjusted[mark.tab]++;
				}
				if (rawTab >= 1) {
					adjusted[rawTab] = Math.max(0, adjusted[rawTab] - 1);
				}
			}
		}
		lastAdjustedTabCounts = adjusted;
		lastMainCount = Math.max(0, view.size() - sumAdjustedTabs());
	}

	/**
	 * Keeps each mark's stored tab in step with its raw item (when it has one)
	 * and its visual slot (when it is an empty placeholder).
	 */
	private static void normalizeMarkTabs() {
		final Map<Integer, Raw> rawById = new HashMap<>();
		for (Raw item : lastRaw) {
			rawById.put(item.itemId, item);
		}
		for (Mark mark : marks.values()) {
			final Raw real = rawById.get(mark.itemId);
			if (real != null) {
				// Keep a valid saved/visual tab: a refilled placeholder stays in
				// its old tab even when the raw stack is in the main tab.
				if (mark.tab < 0 || mark.tab > TAB_COUNT) {
					mark.tab = tabOfRawSlot(real.slot, lastRawTabCounts, lastRaw.size());
				}
			} else if (mark.tab < 0 || mark.tab > TAB_COUNT) {
				mark.tab = 0;
			}
		}
		for (int pass = 0; pass < TAB_COUNT + 2; pass++) {
			computeAdjustedCountsFromMarkTabs();
			boolean changed = false;
			for (Mark mark : marks.values()) {
				if (rawById.containsKey(mark.itemId)) {
					continue;
				}
				final int index = indexOfItem(mark.itemId);
				if (index < 0) {
					continue;
				}
				final int tab = tabForVisualIndex(index);
				if (tab >= 0 && tab != mark.tab) {
					mark.tab = tab;
					changed = true;
				}
			}
			if (!changed) {
				break;
			}
		}
		computeAdjustedCountsFromMarkTabs();
	}

	private static int tabForVisualIndex(int visualSlot) {
		int start = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			final int end = start + lastAdjustedTabCounts[t];
			if (visualSlot < end) {
				return t;
			}
			start = end;
		}
		return 0;
	}

	private static void transformForRawChange(List<Raw> raw, int[] rawTabCounts) {
		final Map<Integer, Raw> rawById = new HashMap<>();
		for (Raw item : raw) {
			rawById.put(item.itemId, item);
		}
		final Map<Integer, Raw> oldRawById = new HashMap<>();
		for (Raw item : lastRaw) {
			oldRawById.put(item.itemId, item);
		}
		for (Iterator<Integer> it = order.keySet().iterator(); it.hasNext(); ) {
			final int itemId = it.next();
			if (marks.containsKey(itemId) || !rawById.containsKey(itemId)) {
				it.remove();
			}
		}

		final List<List<Entry>> oldTabs = new ArrayList<>();
		for (int t = 0; t <= TAB_COUNT; t++) {
			oldTabs.add(new ArrayList<Entry>());
		}
		int pos = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			int len = Math.min(lastAdjustedTabCounts[t], view.size() - pos);
			if (len < 0) {
				len = 0;
			}
			oldTabs.get(t).addAll(view.subList(pos, pos + len));
			pos += len;
		}
		oldTabs.get(0).addAll(view.subList(pos, view.size()));
		// A collapsed tab moves its items to the end of the main tab. Keep its
		// old entries in the main tab's old list so placeholders keep their
		// order relative to the items that moved with them.
		for (int t = 1; t <= TAB_COUNT; t++) {
			if (isTabCollapsed(t, raw, rawTabCounts)) {
				oldTabs.get(0).addAll(oldTabs.get(t));
			}
		}

		final Map<Integer, Integer> targetTab = new HashMap<>();
		for (Mark mark : marks.values()) {
			final Raw real = rawById.get(mark.itemId);
			if (real != null) {
				int tab;
				if (!oldRawById.containsKey(mark.itemId)) {
					// Refilling an empty placeholder: keep it in the placeholder's
					// tab and anchored visual position, not the raw stack's tab.
					tab = mark.tab;
					if (tab < 0 || tab > TAB_COUNT) {
						tab = findTabOfItem(oldTabs, mark.itemId);
					}
					if (tab < 0) {
						tab = tabForOldSlot(mark.slot);
					}
					if (tab >= 1 && tab <= TAB_COUNT && isTabCollapsed(tab, raw, rawTabCounts)) {
						tab = 0;
					}
				} else {
					tab = tabOfRawSlot(real.slot, rawTabCounts, raw.size());
				}
				targetTab.put(mark.itemId, tab);
			} else {
				int tab = mark.tab;
				if (tab < 0 || tab > TAB_COUNT) {
					tab = findTabOfItem(oldTabs, mark.itemId);
				}
				if (tab < 0) {
					tab = tabForOldSlot(mark.slot);
				}
				if (tab >= 1 && tab <= TAB_COUNT && isTabCollapsed(tab, raw, rawTabCounts)) {
					tab = 0;
				}
				targetTab.put(mark.itemId, tab);
			}
			mark.tab = targetTab.get(mark.itemId);
		}
		for (Integer itemId : order.keySet()) {
			final Raw real = rawById.get(itemId);
			if (real != null) {
				targetTab.put(itemId, tabOfRawSlot(real.slot, rawTabCounts, raw.size()));
			}
		}

		final List<List<Raw>> newRawByTab = new ArrayList<>();
		for (int t = 0; t <= TAB_COUNT; t++) {
			newRawByTab.add(new ArrayList<Raw>());
		}
		for (int t = 1; t <= TAB_COUNT; t++) {
			final int start = rawTabStart(t, rawTabCounts, raw.size());
			final int end = rawTabEnd(t, rawTabCounts, raw.size());
			for (int i = start; i < end; i++) {
				final Raw item = raw.get(i);
				if (!isPlacement(item.itemId)) {
					newRawByTab.get(t).add(item);
				}
			}
		}
		final int mainStart = rawTabStart(0, rawTabCounts, raw.size());
		for (int i = mainStart; i < raw.size(); i++) {
			final Raw item = raw.get(i);
			if (!isPlacement(item.itemId)) {
				newRawByTab.get(0).add(item);
			}
		}

		final List<List<Entry>> newTabs = new ArrayList<>();
		for (int t = 0; t <= TAB_COUNT; t++) {
			newTabs.add(new ArrayList<Entry>());
		}

		for (int t = 0; t <= TAB_COUNT; t++) {
			final List<Entry> oldList = oldTabs.get(t);
			final List<Raw> newRaw = newRawByTab.get(t);
			final Map<Integer, Raw> newRawById = new HashMap<>();
			for (Raw item : newRaw) {
				newRawById.put(item.itemId, item);
			}

			final List<Entry> kept = new ArrayList<>();
			for (Entry entry : oldList) {
				if (isPlacement(entry.itemId)) {
					final Integer tab = targetTab.get(entry.itemId);
					if (tab != null && tab == t) {
						kept.add(updatePlacementEntry(entry.itemId, rawById));
					}
				} else {
					final Raw real = newRawById.get(entry.itemId);
					if (real != null) {
						kept.add(new Entry(real.itemId, real.count, real.slot, false));
					}
				}
			}

			final Map<Integer, Integer> newRawIndex = new HashMap<>();
			for (int i = 0; i < newRaw.size(); i++) {
				newRawIndex.put(newRaw.get(i).itemId, i);
			}
			final List<Placement> placements = new ArrayList<>();
			for (int i = 0; i < kept.size(); i++) {
				final Entry entry = kept.get(i);
				if (!isPlacement(entry.itemId)) {
					continue;
				}
				int prevId = -1;
				for (int j = i - 1; j >= 0; j--) {
					final Entry prev = kept.get(j);
					if (!isPlacement(prev.itemId)) {
						prevId = prev.itemId;
						break;
					}
				}
				int nextId = -1;
				for (int j = i + 1; j < kept.size(); j++) {
					final Entry next = kept.get(j);
					if (!isPlacement(next.itemId)) {
						nextId = next.itemId;
						break;
					}
				}
				int oldRawBefore = 0;
				for (int j = 0; j < i; j++) {
					if (!isPlacement(kept.get(j).itemId)) {
						oldRawBefore++;
					}
				}
				int rawSlotKey = 0;
				final Raw realPlacement = rawById.get(entry.itemId);
				if (realPlacement != null && !entry.placeholder) {
					final boolean refilled = !oldRawById.containsKey(entry.itemId);
					for (Raw item : newRaw) {
						if (item.slot < realPlacement.slot) {
							rawSlotKey++;
						}
					}
					if (refilled && prevId < 0 && nextId < 0) {
						rawSlotKey = 0;
					}
				}
				int key;
				final Integer p = prevId >= 0 ? newRawIndex.get(prevId) : null;
				final Integer n = nextId >= 0 ? newRawIndex.get(nextId) : null;
				if (p != null && n != null) {
					if (p < n) {
						key = p + 1;
					} else {
						key = realPlacement != null ? rawSlotKey : oldRawBefore;
					}
				} else if (p != null) {
					key = p + 1;
				} else if (n != null) {
					key = n;
				} else {
					key = realPlacement != null && (entry.placeholder || oldRawById.containsKey(entry.itemId))
						? rawSlotKey : 0;
				}
				key = Math.max(0, Math.min(key, newRaw.size()));
				placements.add(new Placement(key, entry.itemId, entry, i));
			}
			placements.sort((a, b) -> {
				final int byKey = Integer.compare(a.slot, b.slot);
				return byKey != 0 ? byKey : Integer.compare(a.oldIndex, b.oldIndex);
			});

			final List<Entry> merged = new ArrayList<>();
			int pi = 0;
			for (int i = 0; i <= newRaw.size(); i++) {
				while (pi < placements.size() && placements.get(pi).slot == i) {
					merged.add(placements.get(pi).entry);
					pi++;
				}
				if (i < newRaw.size()) {
					final Raw item = newRaw.get(i);
					merged.add(new Entry(item.itemId, item.count, item.slot, false));
				}
			}
			for (Map.Entry<Integer, Integer> e : targetTab.entrySet()) {
				final int itemId = e.getKey();
				if (e.getValue() != t) {
					continue;
				}
				boolean present = false;
				for (Entry entry : merged) {
					if (entry.itemId == itemId) {
						present = true;
						break;
					}
				}
				if (!present) {
					merged.add(updatePlacementEntry(itemId, rawById));
				}
			}
			newTabs.set(t, merged);
		}

		final List<Entry> newView = new ArrayList<>();
		for (int t = 1; t <= TAB_COUNT; t++) {
			newView.addAll(newTabs.get(t));
		}
		newView.addAll(newTabs.get(0));
		view = newView;
		lastRaw = raw;
		lastRawTabCounts = rawTabCounts;
		normalizeMarkTabs();
		syncPlacementSlots();
	}

	private static boolean isTabCollapsed(int tab, List<Raw> raw, int[] rawTabCounts) {
		if (tab < 1 || tab > TAB_COUNT || lastRawTabCounts[tab] <= 0 || rawTabCounts[tab] != 0) {
			return false;
		}
		final int oldStart = rawTabStart(tab, lastRawTabCounts, lastRaw.size());
		final int oldEnd = rawTabEnd(tab, lastRawTabCounts, lastRaw.size());
		final int newMainStart = rawTabStart(0, rawTabCounts, raw.size());
		for (int i = oldStart; i < oldEnd && i < lastRaw.size(); i++) {
			final int itemId = lastRaw.get(i).itemId;
			for (int j = newMainStart; j < raw.size(); j++) {
				if (raw.get(j).itemId == itemId) {
					return true;
				}
			}
		}
		return false;
	}

	private static Entry updatePlacementEntry(int itemId, Map<Integer, Raw> rawById) {
		final Raw real = rawById.get(itemId);
		if (real != null) {
			return new Entry(itemId, real.count, real.slot, false);
		}
		return new Entry(itemId, 0, -1, true);
	}

	private static int findTabOfItem(List<List<Entry>> tabs, int itemId) {
		for (int t = 0; t <= TAB_COUNT; t++) {
			for (Entry entry : tabs.get(t)) {
				if (entry.itemId == itemId) {
					return t;
				}
			}
		}
		return -1;
	}

	private static int tabForOldSlot(int slot) {
		int start = 0;
		for (int t = 1; t <= TAB_COUNT; t++) {
			final int end = start + lastAdjustedTabCounts[t];
			if (slot < end) {
				return t;
			}
			start = end;
		}
		return 0;
	}

	private static boolean sameRaw(List<Raw> a, List<Raw> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			final Raw left = a.get(i);
			final Raw right = b.get(i);
			if (left.itemId != right.itemId || left.slot != right.slot || left.count != right.count) {
				return false;
			}
		}
		return true;
	}

	private static boolean sameCounts(int[] a, int[] b) {
		for (int i = 0; i < a.length; i++) {
			if (a[i] != b[i]) {
				return false;
			}
		}
		return true;
	}
}
