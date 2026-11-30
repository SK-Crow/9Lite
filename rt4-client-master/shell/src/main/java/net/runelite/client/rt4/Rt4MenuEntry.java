/*
 * 9Lite menu entry adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.runelite.api.Actor;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.widgets.Widget;

/**
 * A menu entry built from RT4's mini menu arrays.
 *
 * RT4 has no menu entry objects, only parallel arrays, so the bridge copies one
 * row into this. The option and target setters write back to the live arrays:
 * the client draws its menu from them right after the events are posted, so a
 * plugin that recolours or annotates an entry (as RuneLite's ground items does)
 * is seen in the menu. Ordering changes go through the arrays themselves.
 */
public final class Rt4MenuEntry implements MenuEntry {
	/** Row in the client's menu arrays, or -1 if this entry is not from the menu. */
	private int index = -1;
	private String option;
	private String target;
	private int identifier;
	private MenuAction type = MenuAction.UNKNOWN;
	private int param0;
	private int param1;
	private boolean forceLeftClick;
	private int worldViewId = -1;
	private boolean deprioritized;
	private int itemId;
	private int itemOp;
	@Nullable
	private NPC npc;
	private Consumer<MenuEntry> callback;

	public Rt4MenuEntry(String option, String target, int identifier, MenuAction type, int param0, int param1) {
		this.option = option == null ? "" : option;
		this.target = target == null ? "" : target;
		this.identifier = identifier;
		this.type = type == null ? MenuAction.UNKNOWN : type;
		this.param0 = param0;
		this.param1 = param1;
	}

	@Override
	public String getOption() {
		return option;
	}

	@Override
	public MenuEntry setOption(String option) {
		this.option = option;
		writeBack();
		return this;
	}

	@Override
	public String getTarget() {
		return target;
	}

	@Override
	public MenuEntry setTarget(String target) {
		this.target = target;
		writeBack();
		return this;
	}

	/** The row this entry came from in the client's menu arrays. */
	public int getIndex() {
		return index;
	}

	public void setIndex(int index) {
		this.index = index;
	}

	private void writeBack() {
		if (index < 0 || index >= rt4.MiniMenu.size) {
			return;
		}
		rt4.MiniMenu.ops[index] = rt4.JagString.parse(option);
		rt4.MiniMenu.opBases[index] = rt4.JagString.parse(target);
	}

	@Override
	public int getIdentifier() {
		return identifier;
	}

	@Override
	public MenuEntry setIdentifier(int identifier) {
		this.identifier = identifier;
		return this;
	}

	@Override
	public MenuAction getType() {
		return type;
	}

	@Override
	public MenuEntry setType(MenuAction type) {
		this.type = type;
		return this;
	}

	@Override
	public int getParam0() {
		return param0;
	}

	@Override
	public MenuEntry setParam0(int param0) {
		this.param0 = param0;
		return this;
	}

	@Override
	public int getParam1() {
		return param1;
	}

	@Override
	public MenuEntry setParam1(int param1) {
		this.param1 = param1;
		return this;
	}

	@Override
	public boolean isForceLeftClick() {
		return forceLeftClick;
	}

	@Override
	public MenuEntry setForceLeftClick(boolean forceLeftClick) {
		this.forceLeftClick = forceLeftClick;
		return this;
	}

	@Override
	public int getWorldViewId() {
		return worldViewId;
	}

	@Override
	public MenuEntry setWorldViewId(int worldViewId) {
		this.worldViewId = worldViewId;
		return this;
	}

	@Override
	public boolean isDeprioritized() {
		return deprioritized;
	}

	@Override
	public MenuEntry setDeprioritized(boolean deprioritized) {
		this.deprioritized = deprioritized;
		return this;
	}

	@Override
	public MenuEntry onClick(Consumer<MenuEntry> callback) {
		this.callback = callback;
		return this;
	}

	@Override
	public Consumer<MenuEntry> onClick() {
		return callback;
	}

	@Override
	public boolean isItemOp() {
		return itemOp > 0;
	}

	@Override
	public int getItemOp() {
		return itemOp;
	}

	@Override
	public int getItemId() {
		return itemId;
	}

	@Override
	public MenuEntry setItemId(int itemId) {
		this.itemId = itemId;
		return this;
	}

	public void setItemOp(int itemOp) {
		this.itemOp = itemOp;
	}

	@Nullable
	@Override
	public Widget getWidget() {
		return null;
	}

	@Nullable
	@Override
	public NPC getNpc() {
		return npc;
	}

	public void setNpc(@Nullable NPC npc) {
		this.npc = npc;
	}

	@Nullable
	@Override
	public Player getPlayer() {
		return null;
	}

	@Nullable
	@Override
	public Actor getActor() {
		return npc;
	}

	@Nullable
	@Override
	public Menu getSubMenu() {
		return null;
	}

	@Override
	public Menu createSubMenu() {
		throw new UnsupportedOperationException("RT4 has no submenus");
	}

	@Override
	public void deleteSubMenu() {
	}
}
