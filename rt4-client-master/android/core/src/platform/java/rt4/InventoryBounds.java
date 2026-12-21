package rt4;

/**
 * 2009Lite Android inventory constants. The desktop geometry helpers return
 * java.awt.Rectangle and are only used by the desktop shell.
 */
public final class InventoryBounds {
	public static final int INVENTORY_INTERFACE = 149;
	public static final int INVENTORY_COMPONENT = 0;
	public static final int INVENTORY_COMPONENT_ID = INVENTORY_INTERFACE << 16 | INVENTORY_COMPONENT;
	public static final int SLOT_SIZE = 32;

	private InventoryBounds() {
	}
}
