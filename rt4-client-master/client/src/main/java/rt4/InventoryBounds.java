/*
 * 9Lite inventory slot geometry (not RuneLite code).
 *
 * RuneLite asks its injected client for a widget's bounds
 * (client.getWidget(id).getBounds()) and gets the inventory slot rectangle back.
 * RT4 has no such call, so the shell could not draw anything per inventory slot -
 * which is the one thing RuneLite's Inventory Tags and Item Stats plugins need.
 *
 * The numbers are not invented here: they are the loop that draws a type-2
 * (inventory) component in Cs1ScriptRunner, around line 604:
 *
 *     for (row = 0; row < baseHeight; row++)
 *         for (col = 0; col < baseWidth; col++, slot++)
 *         {
 *             y = componentY + row * (invMarginY + 32);
 *             x = componentX + col * (invMarginX + 32);
 *             if (slot < 20) { x += invOffsetX[slot]; y += invOffsetY[slot]; }
 *             ...
 *             clipLeft < x + 32 && x < clipRight ...
 *         }
 *
 * So a slot is 32x32, spaced by invMarginX/Y, with the first twenty slots also
 * carrying their own pixel offsets. componentX/Y there are the component's
 * absolute position, which is what Component.x/y hold once the layout pass has
 * run, so this class only has to repeat the arithmetic.
 */

package rt4;

import java.awt.Rectangle;

public final class InventoryBounds {
	/** The fixed player inventory, as 2009scape sends it. */
	public static final int INVENTORY_INTERFACE = 149;
	public static final int INVENTORY_COMPONENT = 0;
	/**
	 * That component's {@code Component.id}: the interface in the high half and the
	 * child index in the low half, which is how every component id in this client
	 * is packed and what the menu's {@code intArgs2} holds.
	 */
	public static final int INVENTORY_COMPONENT_ID = INVENTORY_INTERFACE << 16 | INVENTORY_COMPONENT;
	/** A slot is 32x32 in this client (see the loop above). */
	public static final int SLOT_SIZE = 32;
	/**
	 * How old a layout stamp may be and still be drawn against, in client cycles
	 * (600 ms). The interface pass does not run on every cycle - it redraws a
	 * cached raster - so a stamp is routinely one or two cycles old while the
	 * backpack is on screen; step 354 (and the item stats panel blinking again
	 * after step 269) measured `age 2` on single cycles, one frame apart. A stamp
	 * that keeps falling behind for longer than this means the component is not
	 * being drawn, and {@code InterfaceList.isHidden} covers the closed tab.
	 */
	/** Kept for the documentation above; the freshness test no longer uses it. */
	private static final int MAX_STALE_CYCLES = 30;
	/** Only the first twenty slots can carry per-slot pixel offsets. */
	private static final int OFFSET_SLOTS = 20;

	private InventoryBounds() {
	}

	/**
	 * The fixed player inventory component, or null before login or while it is
	 * not loaded.
	 */
	public static Component fixedInventory() {
		return component(INVENTORY_INTERFACE, INVENTORY_COMPONENT);
	}

	/** Any loaded component, or null. */
	public static Component component(int interfaceId, int componentId) {
		Component[][] components = InterfaceList.components;
		if (components == null || interfaceId < 0 || interfaceId >= components.length) {
			return null;
		}
		Component[] children = components[interfaceId];
		if (children == null || componentId < 0 || componentId >= children.length) {
			return null;
		}
		return children[componentId];
	}

	/** The {@code openInterfaces} entry for an interface drawn as a sub-interface. */
	private static ComponentPointer pointerFor(int interfaceId) {
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			final ComponentPointer pointer = (ComponentPointer) node;
			if (pointer.interfaceId == interfaceId) {
				return pointer;
			}
		}
		return null;
	}

	/**
	 * The on-screen origin of an interface's contents.
	 *
	 * <p>A component's own {@code x}/{@code y} are relative to the interface that
	 * hosts it, and an interface is drawn wherever the component hosting it sits
	 * ({@code InterfaceList:1070}, {@code processSubInterface(absX, ...,
	 * subPtr.interfaceId, ...)}). The backpack is three levels deep in a fixed
	 * layout - interface 149 sits in component 96 of the side panel 746, which sits
	 * in a component of the top-level 548 - so one level is not enough and this
	 * walks the whole chain, the same fields the client adds while drawing.</p>
	 */
	public static java.awt.Point origin(int interfaceId) {
		int x = 0;
		int y = 0;
		int current = interfaceId;
		// The chain is at most a handful deep; the guard only stops a cycle from
		// hanging a render thread if a host ever points back at itself.
		for (int depth = 0; depth < 8; depth++) {
			final ComponentPointer pointer = pointerFor(current);
			if (pointer == null) {
				break;
			}
			final Component host = InterfaceList.getComponent((int) pointer.key);
			if (host == null) {
				break;
			}
			x += host.x - host.scrollX;
			y += host.y - host.scrollY;
			current = (int) pointer.key >> 16;
		}
		return new java.awt.Point(x, y);
	}

	/** A component's absolute top-left on screen, host chain included. */
	public static java.awt.Point absoluteOrigin(Component component, int interfaceId) {
		final java.awt.Point origin = origin(interfaceId);
		return new java.awt.Point(component.x + origin.x, component.y + origin.y);
	}

	/**
	 * Where the component was last drawn, in canvas pixels, or null before its
	 * first layout pass.
	 *
	 * <p>This is the origin the client's own slot hit-test uses: it subtracts
	 * {@code componentX} from the pointer before checking the slot grid
	 * ({@code Cs1ScriptRunner}, the {@code addComponentEntries} call), so drawing a
	 * slot rectangle at {@code drawOrigin() + the slot's local coordinates} puts it
	 * exactly where the client will report a hover. {@code Cs1ScriptRunner} records
	 * it on every pass.</p>
	 */
	public static java.awt.Point drawOrigin(Component component) {
		if (component == null || !component.liteDrawValid) {
			return null;
		}
		return new java.awt.Point(component.liteDrawX, component.liteDrawY);
	}

	/**
	 * {@link #slotBounds} as canvas coordinates, for drawing: the drawn origin when
	 * the component has been laid out, otherwise the host chain, which only answers
	 * correctly for a fixed layout.
	 */
	/**
	 * 9Lite: whether a component's layout data is from this frame, for the overlay
	 * painters.
	 *
	 * <p>The layout pass stamps {@code rectangleLoop} with {@code client.loop} as it
	 * visits each component, and the overlay painters run from inside that same pass
	 * (straight after the game view is drawn, see {@code Cs1ScriptRunner}), so a
	 * component laid out <em>after</em> the game view - the backpack is - still
	 * carries the previous cycle's stamp when a painter asks for it. An exact
	 * {@code rectangleLoop == client.loop} test therefore flickered: true on cycles
	 * where that component happened to be visited before the game view, false on the
	 * others, which made the item tooltip and the inventory tags blink.
	 *
	 * <p>One cycle of slack was not enough: the interface pass redraws a cached
	 * raster, so it is skipped on some cycles and the stamp reaches two cycles of
	 * age while the backpack is plainly on screen - measured after step 269, the
	 * item stats panel vanished on single frames with `age 2` every twenty cycles or
	 * so. The stamp is now allowed {@link #MAX_STALE_CYCLES} of age, and "on screen"
	 * is decided by {@code liteDrawValid} and {@code InterfaceList.isHidden} instead:
	 * a component that was never laid out, or whose tab is closed, still fails.
	 */
	public static boolean laidOutThisFrame(Component component) {
		if (component == null || !component.liteDrawValid || InterfaceList.isHidden(component)) {
			return false;
		}
		// 9Lite: the age of the layout stamp is deliberately not part of this. A whole
		// interface is a cached raster that is only rebuilt when a rectangle is dirty, so
		// a window that is simply being looked at keeps its components' stamps for
		// hundreds of cycles: with the bank open, interface 149's stamp was measured at
		// age 463 in step 388 while it was plainly on screen, which made every slot test
		// fail. What decides "on screen" is liteDrawValid (it has been drawn at least
		// once) and isHidden (its tab is not the one showing); a component that moves
		// - a scrolled list, a tab switch, a resize - is redrawn and re-stamped as it
		// moves, so a stale stamp still points at where it is now.
		return true;
	}

	public static Rectangle absoluteSlotBounds(Component component, int interfaceId, int slot) {
		final Rectangle relative = slotBounds(component, slot);
		if (relative == null) {
			return null;
		}
		final java.awt.Point drawn = drawOrigin(component);
		final java.awt.Point origin = drawn != null ? drawn : absoluteOrigin(component, interfaceId);
		relative.x += origin.x - component.x;
		relative.y += origin.y - component.y;
		return relative;
	}

	/** The slot at a canvas point, or -1. */
	public static int slotAtScreen(Component component, int interfaceId, int x, int y) {
		final int count = slotCount(component);
		for (int slot = 0; slot < count; slot++) {
			final Rectangle bounds = absoluteSlotBounds(component, interfaceId, slot);
			if (bounds != null && bounds.contains(x, y)) {
				return slot;
			}
		}
		return -1;
	}

	/** Number of slots a type-2 component has, 0 for anything else. */
	public static int slotCount(Component component) {
		if (component == null || component.type != 2) {
			return 0;
		}
		return component.baseWidth * component.baseHeight;
	}

	/**
	 * The screen rectangle of one slot, or null when the component is not an
	 * inventory or the slot is outside it.
	 */
	public static Rectangle slotBounds(Component component, int slot) {
		final int count = slotCount(component);
		if (slot < 0 || slot >= count) {
			return null;
		}
		final int col = slot % component.baseWidth;
		final int row = slot / component.baseWidth;
		int x = component.x + col * (component.invMarginX + SLOT_SIZE);
		int y = component.y + row * (component.invMarginY + SLOT_SIZE);
		if (slot < OFFSET_SLOTS && component.invOffsetX != null && component.invOffsetY != null) {
			x += component.invOffsetX[slot];
			y += component.invOffsetY[slot];
		}
		return new Rectangle(x, y, SLOT_SIZE, SLOT_SIZE);
	}

	/**
	 * 9Lite: the type-2 component the pointer is over, or null.
	 *
	 * <p>With a bank, a shop or the trade window open the game does not draw the
	 * backpack's own interface 149 at all: those windows carry their own copy of
	 * the inventory, with its own component id, and only that copy is laid out.
	 * The shell's overlays therefore cannot ask for 149 by name - they have to use
	 * whichever inventory was drawn under the pointer.</p>
	 */
	public static Component typeTwoUnder(int x, int y) {
		final Component[][] all = InterfaceList.components;
		if (all == null) {
			return null;
		}
		Component found = null;
		for (Component[] children : all) {
			if (children == null) {
				continue;
			}
			for (Component component : children) {
				if (component == null || component.type != 2) {
					continue;
				}
				if (!laidOutThisFrame(component)) {
					continue;
				}
				if (slotAtScreen(component, component.id >> 16, x, y) >= 0) {
					found = component;
				}
			}
		}
		return found;
	}

	/** The slot under a screen point, or -1. */
	public static int slotAt(Component component, int x, int y) {
		final int count = slotCount(component);
		for (int slot = 0; slot < count; slot++) {
			final Rectangle bounds = slotBounds(component, slot);
			if (bounds != null && bounds.contains(x, y)) {
				return slot;
			}
		}
		return -1;
	}

	/**
	 * The item in a slot, or -1. Type-2 components keep their contents themselves,
	 * one past the item id (0 means empty).
	 */
	public static int itemAt(Component component, int slot) {
		if (component == null || component.objTypes == null || slot < 0 || slot >= component.objTypes.length) {
			return -1;
		}
		final int id = component.objTypes[slot];
		return id > 0 ? id - 1 : -1;
	}
}
