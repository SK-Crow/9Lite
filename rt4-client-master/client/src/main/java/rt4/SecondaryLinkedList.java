package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

@OriginalClass("client!ce")
public final class SecondaryLinkedList {

	@OriginalMember(owner = "client!ce", name = "n", descriptor = "Lclient!rg;")
	private SecondaryNode cursor;

	@OriginalMember(owner = "client!ce", name = "l", descriptor = "Lclient!rg;")
	private final SecondaryNode sentinel = new SecondaryNode();

	@OriginalMember(owner = "client!ce", name = "<init>", descriptor = "()V")
	public SecondaryLinkedList() {
		this.sentinel.secondaryNext = this.sentinel;
		this.sentinel.secondaryPrev = this.sentinel;
	}

	@OriginalMember(owner = "client!gk", name = "a", descriptor = "(Lclient!rg;Lclient!rg;B)V")
	public static void insertAfter(@OriginalArg(0) SecondaryNode after, @OriginalArg(1) SecondaryNode node) {
		if (node.secondaryPrev != null) {
			node.unlinkSecondary();
		}
		node.secondaryPrev = after;
		node.secondaryNext = after.secondaryNext;
		node.secondaryPrev.secondaryNext = node;
		node.secondaryNext.secondaryPrev = node;
	}

	@OriginalMember(owner = "client!ce", name = "a", descriptor = "(I)I")
	public final int size() {
		@Pc(3) int count = 0;
		@Pc(7) SecondaryNode node = this.sentinel.secondaryNext;
		while (node != this.sentinel) {
			node = node.secondaryNext;
			count++;
		}
		return count;
	}

	/**
	 * 9Lite: rebuild this list as empty. A null link where the sentinel should be
	 * means the list was damaged (a lost update from two threads, or a node unlinked
	 * while a second reference to it was still being walked). Nothing in a broken
	 * linked list can be recovered, so the callers below drop it and start again; a
	 * caller holding a cache over this list has to throw that away too.
	 */
	public final void reset() {
		this.cursor = null;
		this.sentinel.secondaryNext = this.sentinel;
		this.sentinel.secondaryPrev = this.sentinel;
	}

	@OriginalMember(owner = "client!ce", name = "b", descriptor = "(B)Lclient!rg;")
	public final SecondaryNode head() {
		@Pc(3) SecondaryNode node = this.sentinel.secondaryNext;
		if (this.sentinel == node) {
			this.cursor = null;
			return null;
		} else if (node == null) {
			this.reset();
			return null;
		} else {
			this.cursor = node.secondaryNext;
			return node;
		}
	}

	@OriginalMember(owner = "client!ce", name = "b", descriptor = "(I)Lclient!rg;")
	public final SecondaryNode removeHead() {
		@Pc(7) SecondaryNode node = this.sentinel.secondaryNext;
		if (node == this.sentinel) {
			return null;
		} else if (node == null) {
			// 9Lite: this is the frame the login crash died in - the sentinel's next
			// link was null, so calling a method on it threw NullPointerException.
			System.out.println("Cache: LRU queue lost its links, rebuilding it");
			this.reset();
			return null;
		} else {
			node.unlinkSecondary();
			return node;
		}
	}

	@OriginalMember(owner = "client!ce", name = "c", descriptor = "(I)Lclient!rg;")
	public final SecondaryNode next() {
		@Pc(2) SecondaryNode node = this.cursor;
		if (node == this.sentinel) {
			this.cursor = null;
			return null;
		} else if (node == null) {
			return null;
		} else {
			this.cursor = node.secondaryNext;
			return node;
		}
	}

	@OriginalMember(owner = "client!ce", name = "a", descriptor = "(Lclient!rg;B)V")
	public final void addTail(@OriginalArg(0) SecondaryNode node) {
		if (node.secondaryPrev != null) {
			node.unlinkSecondary();
		}
		node.secondaryPrev = this.sentinel.secondaryPrev;
		node.secondaryNext = this.sentinel;
		node.secondaryPrev.secondaryNext = node;
		node.secondaryNext.secondaryPrev = node;
	}

	@OriginalMember(owner = "client!ce", name = "d", descriptor = "(I)V")
	public final void clear() {
		while (true) {
			@Pc(15) SecondaryNode node = this.sentinel.secondaryNext;
			if (this.sentinel == node) {
				this.cursor = null;
				return;
			}
			if (node == null) {
				this.reset();
				return;
			}
			node.unlinkSecondary();
		}
	}
}
