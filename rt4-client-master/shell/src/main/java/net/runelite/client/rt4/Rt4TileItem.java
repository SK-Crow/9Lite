/*
 * 9Lite ground item adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import net.runelite.api.Model;
import net.runelite.api.Node;
import net.runelite.api.TileItem;

/**
 * A ground item built from an RT4 ground stack. RT4 only tracks the item a
 * player can see on a tile (id and amount), not visibility timers.
 */
public final class Rt4TileItem implements TileItem {
	private final int id;
	private final int quantity;

	public Rt4TileItem(int id, int quantity) {
		this.id = id;
		this.quantity = quantity;
	}

	@Override
	public int getId() {
		return id;
	}

	@Override
	public int getQuantity() {
		return quantity;
	}

	@Override
	public int getVisibleTime() {
		return 0;
	}

	@Override
	public int getDespawnTime() {
		return 0;
	}

	@Override
	public int getOwnership() {
		return OWNERSHIP_NONE;
	}

	@Override
	public boolean isPrivate() {
		return false;
	}

	@Override
	public Model getModel() {
		return null;
	}

	@Override
	public int getModelHeight() {
		return 0;
	}

	@Override
	public void setModelHeight(int modelHeight) {
	}

	@Override
	public int getAnimationHeightOffset() {
		return 0;
	}

	@Override
	public int getRenderMode() {
		return RENDERMODE_DEFAULT;
	}

	@Override
	public Node getNext() {
		return null;
	}

	@Override
	public Node getPrevious() {
		return null;
	}

	@Override
	public long getHash() {
		return 0L;
	}
}
