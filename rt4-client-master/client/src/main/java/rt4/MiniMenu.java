package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;
import plugin.PluginRepository;
import plugin.api.API;
import plugin.api.MiniMenuEntry;

public class MiniMenu {
	/**
	 * 9Lite: the band the game view's hover text occupies - "Walk here", "Mine
	 * Rocks / 3 more options" - in game-frame pixels, and when it was last painted.
	 *
	 * <p>{@link #renderTooltip} draws that line across the top of the view, 15 pixels
	 * tall with its baseline at the bottom of that band, so the overlay panels that
	 * stack down the top left have to start under it: the first panel used to cover
	 * it exactly. Like the compass rectangle it is only trusted while fresh, because
	 * the line stops being drawn the moment nothing is hovered and the last band
	 * would otherwise keep the panels pushed down.</p>
	 */
	public static int hoverTextHeight;
	public static long hoverTextDrawnAt;

	/**
	 * How far below the game view's top edge the hover text reaches, or 0 when no
	 * hover text is being drawn. Panel painters add this to their own margin.
	 */
	public static int hoverTextDepth() {
		if (hoverTextHeight <= 0 || System.currentTimeMillis() - hoverTextDrawnAt > 250L) {
			return 0;
		}
		return hoverTextHeight;
	}

	@OriginalMember(owner = "client!df", name = "l", descriptor = "Lclient!na;")
	public static final JagString COLOR_GREEN = JagString.parse("<col=00ff00>");
	@OriginalMember(owner = "client!sc", name = "g", descriptor = "Lclient!na;")
	public static final JagString ARROW_ORANGE = JagString.parse(" )2> <col=ff9040>");
	@OriginalMember(owner = "client!uj", name = "C", descriptor = "[Lclient!na;")
	public static final JagString[] ops = new JagString[500];
	@OriginalMember(owner = "client!t", name = "v", descriptor = "[Lclient!na;")
	public static final JagString[] opBases = new JagString[500];
	@OriginalMember(owner = "client!d", name = "eb", descriptor = "[S")
	public static final short[] actions = new short[500];
	@OriginalMember(owner = "client!pf", name = "r", descriptor = "[I")
	public static final int[] cursors = new int[500];
	@OriginalMember(owner = "client!mi", name = "U", descriptor = "[J")
	public static final long[] keys = new long[500];
	@OriginalMember(owner = "client!pl", name = "e", descriptor = "[I")
	public static final int[] intArgs1 = new int[500];
	@OriginalMember(owner = "client!ef", name = "c", descriptor = "[I")
	public static final int[] intArgs2 = new int[500];
	@OriginalMember(owner = "client!nm", name = "bb", descriptor = "Lclient!na;")
	public static final JagString COLOR_RED = JagString.parse("<col=ff0000>");
	@OriginalMember(owner = "client!fb", name = "p", descriptor = "Lclient!na;")
	public static final JagString COLOR_LIGHT_RED = JagString.parse("<col=ff3000>");
	@OriginalMember(owner = "client!sc", name = "D", descriptor = "Lclient!na;")
	public static final JagString COLOR_ORANGE = JagString.parse("<col=ff7000>");
	@OriginalMember(owner = "client!si", name = "Z", descriptor = "Lclient!na;")
	public static final JagString COLOR_LIGHT_ORANGE = JagString.parse("<col=ffb000>");
	@OriginalMember(owner = "client!ag", name = "bb", descriptor = "Lclient!na;")
	public static final JagString COLOR_LIGHT_GREEN = JagString.parse("<col=40ff00>");
	@OriginalMember(owner = "client!dc", name = "v", descriptor = "Lclient!na;")
	public static final JagString COLOR_YELLOW_GREEN = JagString.parse("<col=c0ff00>");
	@OriginalMember(owner = "client!sf", name = "g", descriptor = "Lclient!na;")
	public static final JagString COLOR_YELLOW = JagString.parse("<col=ffff00>");
	@OriginalMember(owner = "client!vg", name = "f", descriptor = "Lclient!na;")
	public static final JagString COLOR_BRIGHT_GREEN = JagString.parse("<col=80ff00>");
	@OriginalMember(owner = "client!r", name = "d", descriptor = "Z")
	public static final boolean DEBUG_OPS = false;
	@OriginalMember(owner = "client!se", name = "m", descriptor = "Lclient!na;")
	public static final JagString ARROW_SUFFIX = JagString.parse(" )2>");
	@OriginalMember(owner = "client!a", name = "j", descriptor = "Lclient!na;")
	public static final JagString MORE_OPTIONS_PREFIX = JagString.parse("<col=ffffff> )4 ");
	@OriginalMember(owner = "client!cb", name = "fb", descriptor = "Lclient!na;")
	public static final JagString COLON_SEPARATOR = JagString.parse(": ");
	@OriginalMember(owner = "client!qf", name = "Q", descriptor = "Lclient!na;")
	public static final JagString ARROW_YELLOW = JagString.parse(" )2> <col=ffff00>");
	@OriginalMember(owner = "client!qf", name = "R", descriptor = "Lclient!na;")
	public static final JagString ARROW_PLAIN = JagString.parse(" )2> ");
	@OriginalMember(owner = "client!aj", name = "R", descriptor = "Lclient!na;")
	public static final JagString COLOR_ITEM_ORANGE = JagString.parse("<col=ff9040>");
	@OriginalMember(owner = "client!fl", name = "V", descriptor = "Lclient!na;")
	public static final JagString CLOSE_PARENTHESIS = JagString.parse("(Y");
	@OriginalMember(owner = "client!gd", name = "c", descriptor = "Lclient!na;")
	public static final JagString PLUS = JagString.parse(")0");
	@OriginalMember(owner = "client!jj", name = "g", descriptor = "Lclient!na;")
	public static final JagString OPEN_PARENTHESIS = JagString.parse(" (X");
	@OriginalMember(owner = "client!qi", name = "B", descriptor = "Lclient!na;")
	public static final JagString COLOR_WHITE = JagString.parse("<col=ffffff>");
	@OriginalMember(owner = "client!cb", name = "ab", descriptor = "Lclient!na;")
	public static final JagString ARROW_CYAN = JagString.parse(" )2> <col=00ffff>");
	@OriginalMember(owner = "client!ud", name = "Q", descriptor = "Lclient!na;")
	public static final JagString QUANTITY_SEPARATOR = JagString.parse(" x ");
	@OriginalMember(owner = "client!hd", name = "l", descriptor = "Lclient!na;")
	public static final JagString NULL = JagString.parse("null");
	@OriginalMember(owner = "client!ib", name = "k", descriptor = "Lclient!na;")
	public static final JagString ARROW_WHITE = JagString.parse(" )2> <col=ffffff>");
	@OriginalMember(owner = "client!tg", name = "e", descriptor = "Lclient!na;")
	public static final JagString COLOR_CYAN = JagString.parse("<col=00ffff>");
	@OriginalMember(owner = "client!uf", name = "q", descriptor = "Lclient!na;")
	public static final JagString NULL_TEXT = JagString.parse("Null");
	@OriginalMember(owner = "client!e", name = "pc", descriptor = "[I")
	public static final int[] tooltipBounds = new int[4];
	@OriginalMember(owner = "client!af", name = "l", descriptor = "[S")
	public static final short[] PLAYER_OPTION_ACTION_CODES = new short[]{30, 6, 31, 29, 10, 44, 37, 57};
	@OriginalMember(owner = "client!ck", name = "D", descriptor = "Lclient!na;")
	public static JagString selectedObjText = null;
	@OriginalMember(owner = "client!hn", name = "W", descriptor = "Lclient!na;")
	public static JagString targetVerb = null;
	@OriginalMember(owner = "client!sk", name = "kb", descriptor = "I")
	public static int size = 0;
	@OriginalMember(owner = "client!v", name = "b", descriptor = "Lclient!be;")
	public static Component pressedInventoryComponent;
	@OriginalMember(owner = "client!gd", name = "i", descriptor = "Lclient!na;")
	public static JagString targetOpBase = null;
	@OriginalMember(owner = "client!vd", name = "C", descriptor = "I")
	public static int itemTargetMode = 0;
	@OriginalMember(owner = "client!wf", name = "f", descriptor = "I")
	public static int targetMask;
	@OriginalMember(owner = "client!wf", name = "d", descriptor = "I")
	public static int selectedObjId;
	@OriginalMember(owner = "client!be", name = "Ec", descriptor = "I")
	public static int targetChildId = -1;
	@OriginalMember(owner = "client!fl", name = "P", descriptor = "I")
	public static int itemInteractionTick = 0;
	@OriginalMember(owner = "client!hj", name = "e", descriptor = "I")
	public static int targetInterfaceId;
	@OriginalMember(owner = "client!mh", name = "Y", descriptor = "Z")
	public static boolean walkPending = false;
	@OriginalMember(owner = "client!mj", name = "i", descriptor = "I")
	public static int walkDestPlane = 0;
	@OriginalMember(owner = "client!ha", name = "q", descriptor = "I")
	public static int walkDestTileX = 0;
	@OriginalMember(owner = "client!kd", name = "zb", descriptor = "I")
	public static int walkDestTileY = 0;
	@OriginalMember(owner = "client!ef", name = "g", descriptor = "I")
	public static int clickTileX = -1;
	@OriginalMember(owner = "client!jb", name = "p", descriptor = "I")
	public static int clickTileY = -1;
	@OriginalMember(owner = "client!id", name = "k", descriptor = "I")
	public static int clickOffsetY;
	@OriginalMember(owner = "client!u", name = "i", descriptor = "I")
	public static int targetCursorId;
	@OriginalMember(owner = "client!uf", name = "t", descriptor = "I")
	public static int pressedSlotIndex = 0;
	@OriginalMember(owner = "client!pk", name = "bb", descriptor = "Lclient!na;")
	public static JagString walkText;
	@OriginalMember(owner = "client!jl", name = "v", descriptor = "I")
	public static int minimapWalkState = 0;
	@OriginalMember(owner = "client!aa", name = "a", descriptor = "I")
	public static int pickResultCount = 0;
	@OriginalMember(owner = "client!cl", name = "Y", descriptor = "I")
	public static int defaultCursorId = -1;
	@OriginalMember(owner = "client!p", name = "e", descriptor = "I")
	public static int selectedObjSlot;
	@OriginalMember(owner = "client!jg", name = "b", descriptor = "I")
	public static int targetParamId;
	@OriginalMember(owner = "client!th", name = "n", descriptor = "Z")
	public static boolean isTargeting = false;
	@OriginalMember(owner = "client!bh", name = "t", descriptor = "I")
	public static int clickedInventoryIndex = 0;
	@OriginalMember(owner = "client!em", name = "D", descriptor = "I")
	public static int gregorianDateSeed;
	@OriginalMember(owner = "client!ml", name = "Q", descriptor = "I")
	public static int clickProcessingState = 0;

	/***********************
	 *   Action Constants  *
	 ***********************/
	/* Tiles */
	public static final int WALK_HERE = 60;
	/* NPCs */
	public static final int NPC_ACTION_1 = 17;
	public static final int NPC_ACTION_2 = 16;
	public static final int NPC_ACTION_3 = 4;
	public static final int NPC_ACTION_4 = 19;
	public static final int NPC_ACTION_5 = 2;
	public static final int NPC_EXAMINE = 1007;
	/* Players */
	public static final int PLAYER_ACTION_1 = 30;
	public static final int PLAYER_ACTION_BLOCK = 34;
	public static final int PLAYER_ACTION_TRADE = 29;
	public static final int PLAYER_REQ_ASSIST_ACTION = 37;
	public static final int PLAYER_FOLLOW_ACTION = 31;
	public static final int PLAYER_ACTION_5 = 57;
	/* Objects */
	public static final int OBJ_ACTION_1 = 47;
	private static final boolean DEBUG_BOT_USE = Boolean.getBoolean("9lite.debugBot");

	/** {@code -D9lite.debugClicks=true} prints every click a player makes (step 508). */
	private static final boolean DEBUG_CLICKS = Boolean.getBoolean("9lite.debugClicks");
	public static final int OBJ_EQUIP_ACTION = 5;
	public static final int OBJ_ACTION_4 = 35;
	public static final int OBJ_OPERATE_ACTION = 23;
	public static final int OBJ_ACTION_5 = 58;
	public static final int OBJ_EXAMINE = 1002;
	public static final int OBJ_PLAYER_ACTION = 1;
	public static final int OBJ_OBJSTACK_ACTION = 33;
	public static final int OBJ_NPC_ACTION = 26;
	public static final int OBJ_LOC_ACTION = 14;
	public static final int OBJ_OBJ_ACTION = 40;
	/* Object Stacks */
	public static final int OBJSTACK_ACTION_1 = 18;
	public static final int OBJSTACK_ACTION_2 = 20;
	/* Locations */
	public static final int LOC_ACTION_1 = 42;
	public static final int LOC_ACTION_2 = 50;
	public static final int LOC_ACTION_3 = 49;
	public static final int LOC_ACTION_4 = 46;
	public static final int LOC_ACTION_5 = 1001;
	public static final int LOC_ACTION_EXAMINE = 1004;
	/* Components */
	public static final int COMPONENT_ACTION_CLOSE = 28;
	public static final int COMPONENT_OBJSTACK_ACTION = 39;
	public static final int OBJ_IN_COMPONENT_ACTION_4 = 43;
	public static final int COMPONENT_LOC_ACTION = 38;
	public static final int LOGOUT_ACTION_2 = 59;
	public static final int LOGOUT_ACTION = 51;
	public static final int OBJ_IN_COMPONENT_ACTION_1 = 25;
	public static final int COMPONENT_PLAYER_ACTION = 15;
	public static final int COMPONENT_OBJ_ACTION = 3;
	public static final int COMPONENT_NPC_ACTION = 45;
	public static final int OBJ_EXAMINE_IN_COMPONENT = 1006;
	/* Unknown/Unidentified */
	public static final int UNKNOWN_13 = 13;
	public static final int UNKNOWN_22 = 22;
	public static final int UNKNOWN_48 = 48;
	public static final int UNKNOWN_12 = 12;
	public static final int UNKNOWN_36 = 36;
	public static final int UNKNOWN_6 = 6;
	public static final int UNKNOWN_24 = 24;
	public static final int UNKNOWN_7 = 7;
	public static final int UNKNOWN_8 = 8;
	public static final int UNKNOWN_11 = 11;
	public static final int UNKNOWN_32 = 32;
	public static final int UNKNOWN_21 = 21;
	public static final int UNKNOWN_9 = 9;
	public static final int UNKNOWN_1003 = 1003;
	public static final int UNKNOWN_41 = 41;
	public static final int UNKNOWN_10 = 10;
	public static final int UNKNOWN_44 = 44;
	/* 9Lite */
	/**
	 * A menu entry a shell plugin has claimed. The client dispatches no action for
	 * it; the shell sees the click on its own event bus and handles it there. Used
	 * for the ground markers plugin's "Mark tile" entry.
	 */
	public static final int LITE_TILE_MARK = 1600;

	/**
	 * 9Lite: an inventory entry the inventory tags plugin adds ("Tag item" /
	 * "Remove tag"). The client dispatches nothing for it; the plugin reads the
	 * click, the same way the tile mark entry works.
	 */
	public static final int LITE_INVENTORY_TAG = 1601;

	/**
	 * 9Lite: a row an overlay added to the client's own menu (the infobox box menu's
	 * Detach / Flip / Delete). The key holds the row's index in the overlay's list, so
	 * the client hands the click back to the shell, which runs the option and sends
	 * nothing to the server - RuneLite does the same with MenuAction.RUNELITE_INFOBOX.
	 */
	public static final int LITE_OVERLAY_MENU = 1602;

	/**
	 * 9Lite: a bank item's Placeholder / Remove placeholder row added by the
	 * bank placeholders plugin after the menu sort.
	 */
	public static final int LITE_BANK_PLACEHOLDER = 1603;

	/** The bank item and visual slot the pointer was last over, or -1. */
	public static int lastBankItem = -1;
	public static int lastBankSlot = -1;

	/**
	 * 9Lite: what the inventory tags plugin wants on a backpack item's menu - 0 for
	 * nothing, 1 for "Tag item", 2 for "Tag item" and "Remove tag" (already tagged).
	 * The plugin sets it, and the entry is added in the hit test below, which is the
	 * only place both the component and the slot are known for certain.
	 */
	public static int inventoryTagMenuOption;

	/** Backpack item and slot the pointer was last over, or -1. */
	public static int lastBackpackItem = -1;
	public static int lastBackpackSlot = -1;

	/*
	 * 9Lite: where the inventory component under the pointer was drawn, in canvas
	 * pixels, and which slot the pointer is in.
	 *
	 * The client hit-tests inventory slots from the component-local pointer position
	 * alone (see addComponentEntries below: the slot grid is derived from
	 * component.invMarginX/Y and the per-slot invOffsetX/Y), so nothing anywhere
	 * records where the grid sits on screen. Shell overlays need exactly that - a tag
	 * drawn over slot 5 has to know slot 5's pixels - and the only place the absolute
	 * origin is known is the caller that subtracts it to build the local position
	 * (Cs1ScriptRunner), which writes it here before calling in.
	 */
	public static int inventoryComponentX;
	public static int inventoryComponentY;
	/** Slot under the pointer, or -1 when the pointer is over the component only. */
	public static int inventoryHoverSlot = -1;
	/**
	 * The id of the inventory component the pointer was last inside, or -1.
	 *
	 * <p>Unlike {@code InterfaceList.mouseOverInventoryInterface}, which the
	 * interface cycle clears, this keeps the last hit so a painter running after
	 * the frame can still tell which inventory was hovered. It says where the
	 * pointer was, not where it is: a caller checks the slot rectangle against the
	 * pointer before trusting it.</p>
	 */
	public static int inventoryHoverComponentId = -1;


	@OriginalMember(owner = "client!va", name = "a", descriptor = "(IZILclient!be;)V")
	public static void addComponentEntries(@OriginalArg(0) int mouseY, @OriginalArg(2) int mouseX, @OriginalArg(3) Component component) {
		if (component.buttonType == 1) {
			add(-1, 0L, JagString.EMPTY, 0, (short) 8, component.option, component.id);
		}
		@Pc(47) JagString verb;
		if (component.buttonType == 2 && !isTargeting) {
			verb = MiniMap.getTargetVerb(component);
			if (verb != null) {
				add(-1, 0L, JagString.concatenate(new JagString[]{COLOR_GREEN, component.optionSuffix}), -1, (short) 32, verb, component.id);
			}
		}
		if (component.buttonType == 3) {
			add(-1, 0L, JagString.EMPTY, 0, (short) 28, LocalizedText.CLOSE, component.id);
		}
		if (component.buttonType == 4) {
			add(-1, 0L, JagString.EMPTY, 0, (short) 59, component.option, component.id);
		}
		if (component.buttonType == 5) {
			add(-1, 0L, JagString.EMPTY, 0, (short) 51, component.option, component.id);
		}
		if (component.buttonType == 6 && Cs1ScriptRunner.pleaseWaitComponent == null) {
			add(-1, 0L, JagString.EMPTY, -1, (short) 41, component.option, component.id);
		}
		@Pc(173) int row;
		@Pc(171) int slotIndex;
		if (component.type == 2) {
			slotIndex = 0;
			for (row = 0; row < component.baseHeight; row++) {
				for (@Pc(183) int col = 0; col < component.baseWidth; col++) {
					@Pc(195) int slotX = (component.invMarginX + 32) * col;
					@Pc(202) int slotY = (component.invMarginY + 32) * row;
					if (slotIndex < 20) {
						slotY += component.invOffsetY[slotIndex];
						slotX += component.invOffsetX[slotIndex];
					}
					if (mouseX >= slotX && slotY <= mouseY && slotX + 32 > mouseX && slotY + 32 > mouseY) {
						InterfaceList.mouseOverInventoryInterface = component;
						clickedInventoryIndex = slotIndex;
						inventoryHoverSlot = slotIndex;
						inventoryHoverComponentId = component.id;
						// 9Lite: the inventory tags entry is added here, with the backpack item
						// the same hit test just found, so it never depends on fields that a later
						// interface cycle may have cleared.
						if (Boolean.getBoolean("9lite.debugTags")) {
							System.out.println("menu tag: component=" + component.id + " backpack="
								+ InventoryBounds.INVENTORY_COMPONENT_ID + " option=" + inventoryTagMenuOption);
						}
						// 9Lite: remember the backpack item under the pointer so the tag option can be
						// appended after the sort - MiniMenu.add refuses entries once the menu is open,
						// and the pass that builds an item's entries is thrown away by the rebuild.
						if (component.id == InventoryBounds.INVENTORY_COMPONENT_ID && component.objTypes[slotIndex] > 0) {
							lastBackpackItem = component.objTypes[slotIndex] - 1;
							lastBackpackSlot = slotIndex;
						} else {
							lastBackpackItem = -1;
							lastBackpackSlot = -1;
						}
						if (component.objTypes[slotIndex] > 0) {
							@Pc(267) ServerActiveProperties serverProps = InterfaceList.getServerActiveProperties(component);
							@Pc(276) ObjType objType = ObjTypeList.get(component.objTypes[slotIndex] - 1);
							if (itemTargetMode == 1 && serverProps.isObjOpsEnabled()) {
								if (MiniMap.selectedComponentId != component.id || selectedObjSlot != slotIndex) {
									add(-1, objType.id, JagString.concatenate(new JagString[]{selectedObjText, ARROW_ORANGE, objType.name}), slotIndex, (short) 40, LocalizedText.USE, component.id);
								}
							} else if (isTargeting && serverProps.isObjOpsEnabled()) {
								@Pc(596) ParamType paramType = targetParamId == -1 ? null : ParamTypeList.get(targetParamId);
								if ((targetMask & 0x10) != 0 && (paramType == null || objType.getParam(paramType.defaultInt, targetParamId) != paramType.defaultInt)) {
									add(targetCursorId, objType.id, JagString.concatenate(new JagString[]{targetOpBase, ARROW_ORANGE, objType.name}), slotIndex, (short) 3, targetVerb, component.id);
								}
							} else {
								@Pc(296) JagString[] options = objType.iops;
								if (DEBUG_OPS) {
									options = annotateOps(options);
								}
								@Pc(309) int i;
								@Pc(334) byte actionId;
								if (serverProps.isObjOpsEnabled()) {
									for (i = 4; i >= 3; i--) {
										if (options != null && options[i] != null) {
											if (i == 3) {
												actionId = 35;
											} else {
												actionId = 58;
											}
											add(-1, objType.id, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), slotIndex, actionId, options[i], component.id);
										}
									}
								}
								if (serverProps.isObjUseEnabled()) {
									add(MiniMap.useCursor, objType.id, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), slotIndex, (short) 22, LocalizedText.USE, component.id);
								}
								if (serverProps.isObjOpsEnabled() && options != null) {
									for (i = 2; i >= 0; i--) {
										if (options[i] != null) {
											actionId = 0;
											if (i == 0) {
												actionId = 47;
											}
											if (i == 1) {
												actionId = 5;
											}
											if (i == 2) {
												actionId = 43;
											}
											add(-1, objType.id, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), slotIndex, actionId, options[i], component.id);
										}
									}
								}
								options = component.invOptions;
								if (DEBUG_OPS) {
									options = annotateOps(options);
								}
								if (options != null) {
									for (i = 4; i >= 0; i--) {
										if (options[i] != null) {
											actionId = 0;
											if (i == 0) {
												actionId = 25;
											}
											if (i == 1) {
												actionId = 23;
											}
											if (i == 2) {
												actionId = 48;
											}
											if (i == 3) {
												actionId = 7;
											}
											if (i == 4) {
												actionId = 13;
											}
											add(-1, objType.id, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), slotIndex, actionId, options[i], component.id);
										}
									}
								}
								add(MiniMap.examineCursor, objType.id, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), slotIndex, (short) 1006, LocalizedText.EXAMINE, component.id);
							}
						}
					}
					slotIndex++;
				}
			}
		}
		if (!component.if3) {
			return;
		}
		if (component.id == BankPlaceholders.BANK_MENU_COMPONENT_ID && component.createdComponentId >= 0 && component.objId >= 0) {
			lastBankItem = component.objId;
			lastBankSlot = component.createdComponentId;
		}
		if (!isTargeting) {
			for (slotIndex = 9; slotIndex >= 5; slotIndex--) {
				@Pc(765) JagString opText = InterfaceList.getOp(component, slotIndex);
				if (opText != null) {
					add(getOpCursor(slotIndex, component), slotIndex + 1, component.optionBase, component.createdComponentId, (short) 1003, opText, component.id);
				}
			}
			verb = MiniMap.getTargetVerb(component);
			if (verb != null) {
				add(-1, 0L, component.optionBase, component.createdComponentId, (short) 32, verb, component.id);
			}
			for (row = 4; row >= 0; row--) {
				@Pc(828) JagString opText = InterfaceList.getOp(component, row);
				if (opText != null) {
					add(getOpCursor(row, component), row + 1, component.optionBase, component.createdComponentId, (short) 9, opText, component.id);
				}
			}
			if (InterfaceList.getServerActiveProperties(component).isResumePauseButtonEnabled()) {
				add(-1, 0L, JagString.EMPTY, component.createdComponentId, (short) 41, LocalizedText.CONTINUE, component.id);
			}
		} else if (InterfaceList.getServerActiveProperties(component).isUseTarget() && (targetMask & 0x20) != 0) {
			add(targetCursorId, 0L, JagString.concatenate(new JagString[]{targetOpBase, ARROW_PLAIN, component.optionBase}), component.createdComponentId, (short) 12, targetVerb, component.id);
		}
	}

	@OriginalMember(owner = "client!hj", name = "a", descriptor = "(IJBLclient!na;ISLclient!na;I)V")
	public static void add(@OriginalArg(0) int cursor, @OriginalArg(1) long key, @OriginalArg(3) JagString opName, @OriginalArg(4) int intArg1, @OriginalArg(5) short action, @OriginalArg(6) JagString op, @OriginalArg(7) int intArg2) {
		if (Cs1ScriptRunner.isMenuOpen || size >= 500) {
			return;
		}
		ops[size] = op;
		opBases[size] = opName;
		cursors[size] = cursor == -1 ? defaultCursorId : cursor;
		actions[size] = action;
		keys[size] = key;
		intArgs1[size] = intArg1;
		intArgs2[size] = intArg2;
		PluginRepository.DrawMiniMenu(new MiniMenuEntry(size));
		size++;
	}

	@OriginalMember(owner = "client!wl", name = "b", descriptor = "(I)V")
	/**
	 * 9Lite: appends the inventory tags option to the menu after it has been sorted.
	 *
	 * <p>It cannot be added through {@link #add}: that refuses entries once a menu is open,
	 * and the open menu is the one that survives (the build that fills Wield/Use/Drop is
	 * rebuilt when the menu opens). The backpack item and slot come from the hit test that
	 * recorded them, so the entry always names the right item. Only one option per item is
	 * written, however many frames pass.</p>
	 */
	public static void appendInventoryTagEntries() {
		if (inventoryTagMenuOption <= 0 || lastBackpackItem < 0 || size <= 1) {
			return;
		}
		for (int i = 0; i < size; i++) {
			if (actions[i] == (short) LITE_INVENTORY_TAG && intArgs1[i] == lastBackpackItem) {
				return;
			}
		}
		appendEntry(JagString.parse("Tag item"), lastBackpackItem, lastBackpackSlot);
		if (inventoryTagMenuOption > 1) {
			appendEntry(JagString.parse("Remove tag"), lastBackpackItem, lastBackpackSlot);
		}
	}

	/**
	 * 9Lite: appends the bank placeholders option ("Placeholder" or "Remove
	 * placeholder") to the bank item menu. The row is put just under the top row,
	 * so a plain left click still runs the game's own top bank option.
	 */
	public static void appendBankPlaceholderEntries() {
		if (!BankPlaceholders.isEnabled() || lastBankItem < 0 || lastBankSlot < 0 || size < 2) {
			return;
		}
		for (int i = 0; i < size; i++) {
			if (actions[i] == (short) LITE_BANK_PLACEHOLDER && intArgs1[i] == lastBankItem && intArgs2[i] == lastBankSlot) {
				return;
			}
		}
		if (size >= ops.length) {
			return;
		}
		final int at = size - 1;
		for (int i = size; i > at; i--) {
			ops[i] = ops[i - 1];
			opBases[i] = opBases[i - 1];
			cursors[i] = cursors[i - 1];
			actions[i] = actions[i - 1];
			keys[i] = keys[i - 1];
			intArgs1[i] = intArgs1[i - 1];
			intArgs2[i] = intArgs2[i - 1];
		}
		final boolean marked = BankPlaceholders.isMarked(lastBankItem);
		ops[at] = JagString.parse(marked ? "Remove placeholder" : "Placeholder");
		opBases[at] = JagString.EMPTY;
		cursors[at] = defaultCursorId;
		actions[at] = (short) LITE_BANK_PLACEHOLDER;
		keys[at] = 0L;
		intArgs1[at] = lastBankItem;
		intArgs2[at] = lastBankSlot;
		size++;
	}

	/**
	 * 9Lite: appends a row an overlay asked for, exactly as
	 * {@link #appendInventoryTagEntries} does it - straight into the arrays, past
	 * {@link #add}'s open-menu guard, and only while the menu is closed. The overlay
	 * is asked again on the next build, so a player moving off the box takes its rows
	 * with them.
	 *
	 * @param index the overlay's own row number, handed back on the click
	 * @return false when the menu is full or already built for this frame
	 */
	public static boolean appendOverlayEntry(String verb, String subject, int index) {
		if (size >= ops.length) {
			return false;
		}
		final int at = size;
		ops[at] = JagString.parse(verb);
		opBases[at] = subject == null ? JagString.EMPTY : JagString.parse(subject);
		cursors[at] = defaultCursorId;
		actions[at] = (short) LITE_OVERLAY_MENU;
		keys[at] = index;
		intArgs1[at] = 0;
		intArgs2[at] = 0;
		size = at + 1;
		return true;
	}

	/**
	 * 9Lite: the subject of the option the hover text is showing, when that option
	 * belongs to an interface component, or null.
	 *
	 * <p>The bank, shop and trade windows list their items through a component's
	 * own options (the {@code component.if3} block of addComponentEntries), so the
	 * entry carries the row's text in its option base and the item id nowhere: the
	 * name is the only handle there is. {@link #isInterfaceOption} tells those
	 * entries apart from the world's, and the hover text shows the last entry after
	 * sorting ("Withdraw-1" rather than "Cancel"), which is also the menu's first
	 * row.</p>
	 *
	 * @return the subject text without colour tags, or null outside an interface
	 */
	public static String hoveredInterfaceSubject() {
		debugEntries();
		if (size <= 0 || !isInterfaceOption(size - 1)) {
			return null;
		}
		final JagString base = opBases[size - 1];
		if (base == null) {
			return null;
		}
		final String text = base.toString();
		final int tag = text.lastIndexOf('>');
		final String subject = tag >= 0 ? text.substring(tag + 1) : text;
		return subject.isEmpty() ? null : subject;
	}

	/** -D9lite.debugMenu=true: one line per entry whenever the first entries change. */
	private static void debugEntries() {
		if (!Boolean.getBoolean("9lite.debugMenu")) {
			return;
		}
		final StringBuilder signature = new StringBuilder();
		for (int i = 0; i < size && i < 8; i++) {
			signature.append(i).append(':').append(actions[i]).append('/').append(keys[i]).append('/')
				.append(intArgs1[i]).append('/').append(intArgs2[i]).append(' ');
		}
		if (signature.toString().equals(debugSignature)) {
			return;
		}
		debugSignature = signature.toString();
		System.out.println("menu entries: size=" + size);
		for (int i = 0; i < size && i < 8; i++) {
			System.out.println("  " + i + " action=" + actions[i] + " key=" + keys[i] + " arg1=" + intArgs1[i]
				+ " arg2=" + intArgs2[i] + " op=" + (ops[i] == null ? "null" : ops[i].toString())
				+ " base=" + (opBases[i] == null ? "null" : opBases[i].toString()));
		}
	}

	/** Last entry signature printed by the debug dump, so a steady menu prints once. */
	private static String debugSignature = "";

	/** One entry written straight into the arrays, past {@link #add}'s open-menu guard. */
	private static void appendEntry(JagString option, int itemId, int slot) {
		if (size >= ops.length) {
			return;
		}
		final int at = size;
		ops[at] = option;
		opBases[at] = JagString.EMPTY;
		cursors[at] = defaultCursorId;
		actions[at] = (short) LITE_INVENTORY_TAG;
		keys[at] = 0L;
		intArgs1[at] = itemId;
		intArgs2[at] = slot;
		size = at + 1;
	}

	public static void sort() {
		@Pc(3) boolean sorted = false;
		while (!sorted) {
			sorted = true;
			for (@Pc(13) int i = 0; i < size - 1; i++) {
				if ((actions[i] < 1000 && actions[i + 1] > 1000) || (actions[i] > 7000 && actions[i + 1] > actions[i])) {
					@Pc(41) JagString swapOpBase = opBases[i];
					sorted = false;
					opBases[i] = opBases[i + 1];
					opBases[i + 1] = swapOpBase;
					@Pc(61) JagString swapOp = ops[i];
					ops[i] = ops[i + 1];
					ops[i + 1] = swapOp;
					@Pc(79) int swapIntArg1 = intArgs1[i];
					intArgs1[i] = intArgs1[i + 1];
					intArgs1[i + 1] = swapIntArg1;
					@Pc(97) int swapIntArg2 = intArgs2[i];
					intArgs2[i] = intArgs2[i + 1];
					intArgs2[i + 1] = swapIntArg2;
					@Pc(115) int swapCursor = cursors[i];
					cursors[i] = cursors[i + 1];
					cursors[i + 1] = swapCursor;
					@Pc(133) short swapAction = actions[i];
					actions[i] = actions[i + 1];
					actions[i + 1] = swapAction;
					@Pc(151) long swapKey = keys[i];
					keys[i] = keys[i + 1];
					keys[i + 1] = swapKey;
				}
			}
		}
	}

	/**
	 * 9Lite: a menu row a bot action builds for itself, so the action runs through
	 * the same dispatcher a player's click uses ({@link #doAction}). The name and
	 * cursor are empty because nobody sees the row.
	 *
	 * <p>{@link #add} refuses rows once a menu is open, which is right for clicks
	 * and wrong here: a bot acts when nothing is open, and its row is removed the
	 * moment the action is sent.</p>
	 *
	 * @return the row's index, or -1 when the menu is full
	 */
	public static int addBotRow(long key, int intArg1, int action, int intArg2) {
		if (size >= 500) {
			return -1;
		}
		ops[size] = JagString.EMPTY;
		opBases[size] = JagString.EMPTY;
		cursors[size] = defaultCursorId;
		actions[size] = (short) action;
		keys[size] = key;
		intArgs1[size] = intArg1;
		intArgs2[size] = intArg2;
		return size++;
	}

	/**
	 * 9Lite: clicks a backpack item with the row a player's own right-click makes.
	 *
	 * <p>Measured in step 499: a row built by hand sent nothing. The log said "Wield
	 * Shortbow from slot 17" every two seconds and the bow stayed in the bag, with
	 * both option codes tried. The row a player's hover builds goes through
	 * {@link #addComponentEntries}, which takes the action code from the option's own
	 * place and writes the item id, the slot and the component id in the order the
	 * server's decoder reads them. This method runs that builder for one slot and
	 * clicks the row it made, so the packet is the player's packet and not a copy.</p>
	 *
	 * <p>Rows are only built while no menu is open, and every row this made is removed
	 * again, so the player's own menu is left as it was.</p>
	 *
	 * @param verb the option's own text ("Wield", "Eat", "Use"), or null for the
	 *             first item option the builder makes
	 * @return true when such a row was built and its action sent
	 */
	public static boolean clickBagItem(Component component, int slot, String verb) {
		if (component == null || component.objTypes == null || component.baseWidth <= 0
			|| slot < 0 || slot >= component.objTypes.length) {
			return false;
		}
		final ServerActiveProperties props = InterfaceList.getServerActiveProperties(component);
		if (DEBUG_BOT_USE) {
			// Step 500 measures this line: it says whether the client builds item rows at
			// all for this bag, or whether the server's active properties switch them off.
			System.out.println("menu build: type=" + component.type + " w=" + component.baseWidth
				+ " h=" + component.baseHeight + " item=" + (component.objTypes[slot] - 1)
				+ " objOps=" + props.isObjOpsEnabled() + " useOps=" + props.isObjUseEnabled()
				+ " open=" + Cs1ScriptRunner.isMenuOpen + " size=" + size);
		}
		if (Cs1ScriptRunner.isMenuOpen || size >= 400) {
			return false;
		}
		final int col = slot % component.baseWidth;
		final int row = slot / component.baseWidth;
		int x = (component.invMarginX + 32) * col;
		int y = (component.invMarginY + 32) * row;
		if (slot < 20 && component.invOffsetX != null && component.invOffsetY != null) {
			x += component.invOffsetX[slot];
			y += component.invOffsetY[slot];
		}
		final int start = size;
		// A player's pointer sits in the middle of the slot; the hit test is local.
		addComponentEntries(y + 16, x + 16, component);
		if (DEBUG_BOT_USE) {
			for (int i = start; i < size; i++) {
				System.out.println("menu row " + i + ": " + ops[i] + "/" + keys[i] + " slot "
					+ intArgs1[i] + " component " + intArgs2[i] + " action " + actions[i]);
			}
		}
		int found = -1;
		for (int i = start; i < size; i++) {
			if (intArgs1[i] != slot || intArgs2[i] != component.id || actions[i] >= 1000) {
				continue;
			}
			if (verb != null) {
				final String op = ops[i] == null ? "" : ops[i].toString();
				if (!op.equalsIgnoreCase(verb)) {
					continue;
				}
			}
			found = i;
			break;
		}
		if (found >= 0) {
			if (DEBUG_BOT_USE) {
				System.out.println("menu item: " + ops[found] + " item " + keys[found] + " slot "
					+ intArgs1[found] + " component " + intArgs2[found] + " action " + actions[found]);
			}
			doAction(found, true);
		}
		while (size > start) {
			remove(size - 1);
		}
		return found >= 0;
	}

	/**
	 * 9Lite Android: runs a component's own option row (the row its menu would show)
	 * through the same dispatcher a player's click uses. Used by the chat toggle's
	 * long-press Report Abuse action. Returns true when such a row was found and run.
	 */
	public static boolean clickComponentFirstOption(Component component) {
		if (component == null || Cs1ScriptRunner.isMenuOpen || size >= 400) {
			return false;
		}
		final int start = size;
		addComponentEntries(0, 0, component);
		int found = -1;
		for (int i = size - 1; i >= start; i--) {
			int action = actions[i] >= 2000 ? actions[i] - 2000 : actions[i];
			if (intArgs2[i] == component.id && (action == 9 || action == 1003 || action == 41)) {
				found = i;
				break;
			}
		}
		if (found >= 0) {
			doAction(found, true);
		}
		while (size > start) {
			remove(size - 1);
		}
		return found >= 0;
	}

	/**
	 * 9Lite: maps a clicked bank slot from the visual view to the real bank
	 * container slot. The visual view can be reordered by Bank Organizer or
	 * Bank Placeholders, so the slot the server receives must be the raw slot
	 * that holds the clicked item. An empty placeholder has no raw slot and the
	 * click is dropped instead of taking whatever sits there.
	 */
	private static void mapBankMenuSlot(int index) {
		if (intArgs2[index] != BankPlaceholders.BANK_MENU_COMPONENT_ID) {
			return;
		}
		if (!BankOrganizer.isActive() && !BankPlaceholders.isEnabled()) {
			return;
		}
		final int visual = intArgs1[index];
		if (visual < 0) {
			return;
		}
		final int serverSlot = BankOrganizer.serverSlotForVisual(visual);
		if (serverSlot < 0) {
			actions[index] = 1005;
			keys[index] = 0L;
			return;
		}
		if (serverSlot != visual) {
			intArgs1[index] = serverSlot;
		}
	}

	/** 9Lite: throws away a row {@link #addBotRow} made. */
	public static void removeBotRow(int index) {
		if (index >= 0 && index < size) {
			remove(index);
		}
	}

	@OriginalMember(owner = "client!qe", name = "b", descriptor = "(II)V")
	public static void remove(@OriginalArg(1) int i) {
		size--;
		if (size == i) {
			return;
		}
		ArrayUtils.copy(ops, i + 1, ops, i, size - i);
		ArrayUtils.copy(opBases, i + 1, opBases, i, size - i);
		ArrayUtils.copy(cursors, i + 1, cursors, i, size - i);
		ArrayUtils.copy(actions, i + 1, actions, i, size - i);
		ArrayUtils.copy(keys, i + 1, keys, i, size - i);
		ArrayUtils.copy(intArgs1, i + 1, intArgs1, i, size - i);
		ArrayUtils.copy(intArgs2, i + 1, intArgs2, i, size - i);
	}

	@OriginalMember(owner = "client!wa", name = "a", descriptor = "(IZ)Lclient!na;")
	public static JagString getOp(@OriginalArg(0) int i) {
		try {
			return opBases[i].length() > 0 ? JagString.concatenate(new JagString[]{ops[i], LocalizedText.MINISEPARATOR, opBases[i]}) : ops[i];
		} catch (NullPointerException npe) {
			int ui = 4;
			return JagString.EMPTY;
		}
	}

	@OriginalMember(owner = "client!i", name = "p", descriptor = "(II)V")
	public static void doAction(@OriginalArg(1) int actionIndex) {
		doAction(actionIndex, true);
	}

	/**
	 * @param fromMenu false for a plain left click, which is what tells the
	 *                 chatbox line apart from the quick chat entries in its own
	 *                 right-click menu
	 */
	public static void doAction(int actionIndex, boolean fromMenu) {
		if (actionIndex < 0) {
			return;
		}
		int clickAction = actions[actionIndex];
		if (clickAction >= 2000) {
			clickAction -= 2000;
		}
		if (!fromMenu && clickAction == 9
			&& ChatInput.clickFocusesChat(intArgs2[actionIndex], (int) keys[actionIndex])) {
			// 9Lite: a left click on the chatbox line focuses the text line instead
			// of opening quick chat.
			return;
		}
		if (clickAction == LITE_OVERLAY_MENU) {
			// An overlay's own row: the shell runs it, the game sends nothing.
			LiteHooks.overlayMenuClicked((int) keys[actionIndex]);
			return;
		}
		LiteHooks.menuOptionClicked(actionIndex);
		mapBankMenuSlot(actionIndex);
		@Pc(15) int menuArg1 = intArgs1[actionIndex];
		@Pc(19) int menuArg2 = intArgs2[actionIndex];
		@Pc(23) int actionCode = actions[actionIndex];
		if (actionCode >= 2000) {
			actionCode -= 2000;
		}
		if (DEBUG_CLICKS) {
			// The owner's own clicks, so a run of the tutorial shows which row a player
			// uses at each step (step 508). No bot code reads this line.
			final long clickKey = keys[actionIndex];
			final String where = PlayerList.self == null ? "?"
				: (Camera.originX + (PlayerList.self.xFine >> 7)) + ","
				+ (Camera.originY + (PlayerList.self.yFine >> 7));
			System.out.println("Click: action " + actionCode + " id " + (clickKey >>> 32)
				+ " key " + clickKey + " arg1 " + intArgs1[actionIndex]
				+ " arg2 " + intArgs2[actionIndex] + " player " + where
				+ (fromMenu ? " menu" : " left"));
		}
		if (actionCode != WALK_HERE) {
			// 9Lite: any other click gives up a far walk and a pending auto-walk
			// duplicate check. Mining a rock, for example, can auto-walk the player
			// back to a tile they already stood on, and the next click on the same
			// destination must not be mistaken for a repeated click.
			FarWalk.cancel();
			resetAutoWalk();
		}
		// 9Lite: a new click gives up a loc action that was waiting for a walk.
		clearPendingLoc();
		@Pc(31) long key = keys[actionIndex];
		@Pc(36) int keyInt = (int) keys[actionIndex];
		@Pc(43) Player player;
		if (actionCode == PLAYER_FOLLOW_ACTION) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.type = 2;
				Cross.milliseconds = 0;
				Cross.x = Mouse.clickX;
				Cross.y = Mouse.clickY;
				Protocol.outboundBuffer.p1isaac(71);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode == LOC_ACTION_4) {
			locAction(247, key, menuArg1, menuArg2);
		}
		if (actionCode == OBJ_OBJ_ACTION) {
			Protocol.outboundBuffer.p1isaac(27);
			Protocol.outboundBuffer.p2(selectedObjSlot);
			Protocol.outboundBuffer.ip4(menuArg2);
			Protocol.outboundBuffer.ip2(menuArg1);
			Protocol.outboundBuffer.ip4(MiniMap.selectedComponentId);
			Protocol.outboundBuffer.ip2add(selectedObjId);
			Protocol.outboundBuffer.ip2add(keyInt);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		@Pc(192) Npc npc;
		if (actionCode == NPC_ACTION_4) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.x = Mouse.clickX;
				Cross.type = 2;
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Protocol.outboundBuffer.p1isaac(30);
				Protocol.outboundBuffer.p2(keyInt);
			}
		}
		if (actionCode == NPC_ACTION_1) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.x = Mouse.clickX;
				Cross.milliseconds = 0;
				Cross.type = 2;
				Cross.y = Mouse.clickY;
				Protocol.outboundBuffer.p1isaac(78);
				Protocol.outboundBuffer.ip2(keyInt);
			}
		}
		if (actionCode == UNKNOWN_44) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.x = Mouse.clickX;
				Cross.type = 2;
				Cross.y = Mouse.clickY;
				Cross.milliseconds = 0;
				Protocol.outboundBuffer.p1isaac(133);
				Protocol.outboundBuffer.ip2(keyInt);
			}
		}
		if (actionCode == OBJ_ACTION_5) {
			Protocol.outboundBuffer.p1isaac(135);
			Protocol.outboundBuffer.p2add(keyInt);
			Protocol.outboundBuffer.p2add(menuArg1);
			Protocol.outboundBuffer.mp4(menuArg2);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == LOC_ACTION_1) {
			locAction(254, key, menuArg1, menuArg2);
		}
		if (actionCode == COMPONENT_ACTION_CLOSE) {
			ClientProt.closeWidget();
		}
		if (actionCode == COMPONENT_NPC_ACTION) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.x = Mouse.clickX;
				Cross.type = 2;
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Protocol.outboundBuffer.p1isaac(239);
				Protocol.outboundBuffer.ip4(targetInterfaceId);
				Protocol.outboundBuffer.p2add(targetChildId);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		@Pc(560) boolean pathFound;
		if (actionCode == OBJSTACK_ACTION_1) {
			if (client.game == 1) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			} else {
				pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				if (!pathFound) {
					PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				}
			}
			Cross.x = Mouse.clickX;
			Cross.milliseconds = 0;
			Cross.type = 2;
			Cross.y = Mouse.clickY;
			if (Boolean.getBoolean("9lite.debugObj")) {
				System.out.println("Take: id " + keyInt + " x " + (Camera.originX + menuArg1)
					+ " y " + (Camera.originY + menuArg2));
			}
			Protocol.outboundBuffer.p1isaac(66);
			Protocol.outboundBuffer.ip2(Camera.originX + menuArg1);
			Protocol.outboundBuffer.p2(keyInt);
			Protocol.outboundBuffer.ip2add(menuArg2 + Camera.originY);
			// 9Lite: a take the server accepts can leave the pile on the floor, so the
			// client drops its own copy once the bag has the item (step 645).
			TakenPile.requested(keyInt, menuArg1, menuArg2);
		}
		if (actionCode == LOC_ACTION_5) {
			locAction(170, key, menuArg1, menuArg2);
		}
		if (actionCode == OBJ_EXAMINE) {
			Cross.type = 2;
			Cross.x = Mouse.clickX;
			Cross.y = Mouse.clickY;
			Cross.milliseconds = 0;
			Protocol.outboundBuffer.p1isaac(92);
			Protocol.outboundBuffer.ip2add(keyInt);
		}
		@Pc(693) Component component;
		if (actionCode == OBJ_EXAMINE_IN_COMPONENT) {
			component = InterfaceList.getComponent(menuArg2);
			if (component == null || component.objCounts[menuArg1] < 100000) {
				Protocol.outboundBuffer.p1isaac(92);
				Protocol.outboundBuffer.ip2add(keyInt);
			} else {
				Chat.add(JagString.EMPTY, 0, JagString.concatenate(new JagString[]{JagString.parseInt(component.objCounts[menuArg1]), QUANTITY_SEPARATOR, ObjTypeList.get(keyInt).name}));
			}
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == WALK_HERE) {
			if (keyInt == 0) {
				if (API.IsRoofVisibilityActive()) {
					API.ClearDestinationRoofTarget();
				}
				// 9Lite: key 0 is the game view's own "Walk here" row. addEntries built
				// it from the mouse pixel, so menuArg1/menuArg2 are that point after a
				// trip through the projection's bounds - a pixel offset in SD, frustum
				// units in HD - and never a tile. Arm the picker with the click itself
				// so it resolves the tile that was clicked; walking those numbers as a
				// tile is what ran the player hundreds of tiles away.
				setWalkAtScreenPoint(Player.plane, Mouse.clickX, Mouse.clickY);
			} else if (keyInt == 1) {
				if (LoginManager.staffModLevel > 0 && Keyboard.pressedKeys[Keyboard.KEY_CTRL] && Keyboard.pressedKeys[Keyboard.KEY_SHIFT]) {
					Cheat.teleport(Camera.originX + menuArg1, Camera.originY + menuArg2, Player.plane);
				} else if (FarWalk.onWalkClick(menuArg1, menuArg2)) {
					// 9Lite: past the server's one-hop range, and FarWalk is walking
					// there a leg at a time. It has already sent the first leg.
				} else if (startLegWalk(menuArg1, menuArg2)) {
					// 9Lite (step 850): the minimap's "Walk here" row is walked in legs
					// too; the first leg is already on the wire.
				} else if (PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, true, 0, menuArg1, 0, 0, 1, menuArg2, PlayerList.self.movementQueueX[0])) {
					if (API.IsRoofVisibilityActive()) {
						API.SetDestinationRoofTarget(menuArg1, menuArg2);
					}
					// 9Lite, step 488: the 14 bytes a minimap walk carries after its path
					// are written inside sendMovePacket now. Written here they landed after
					// whatever else the frame had queued, and the server read them as
					// packets of their own: the ISAAC stream lost step and the server
					// dropped the client for "a high rate of invalid packets".
				}
			}
		}
		if (actionCode == NPC_EXAMINE) {
			Cross.milliseconds = 0;
			Cross.type = 2;
			Cross.y = Mouse.clickY;
			Cross.x = Mouse.clickX;
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				@Pc(884) NpcType npcType = npc.type;
				if (npcType.multiNpcs != null) {
					npcType = npcType.getMultiNpc();
				}
				if (npcType != null) {
					Protocol.outboundBuffer.p1isaac(72);
					Protocol.outboundBuffer.p2(npcType.id);
				}
			}
		}
		if (actionCode == OBJ_ACTION_1) {
			Protocol.outboundBuffer.p1isaac(156);
			Protocol.outboundBuffer.ip2add(menuArg1);
			Protocol.outboundBuffer.p2add(keyInt);
			Protocol.outboundBuffer.ip4(menuArg2);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == COMPONENT_OBJ_ACTION) {
			Protocol.outboundBuffer.p1isaac(253);
			Protocol.outboundBuffer.ip4(targetInterfaceId);
			Protocol.outboundBuffer.ip2add(menuArg1);
			Protocol.outboundBuffer.ip4(menuArg2);
			Protocol.outboundBuffer.p2add(keyInt);
			Protocol.outboundBuffer.ip2(targetChildId);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == UNKNOWN_10) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.type = 2;
				Cross.y = Mouse.clickY;
				Cross.x = Mouse.clickX;
				Cross.milliseconds = 0;
				Protocol.outboundBuffer.p1isaac(4);
				Protocol.outboundBuffer.ip2(keyInt);
			}
		}
		if (actionCode == UNKNOWN_41 && Cs1ScriptRunner.pleaseWaitComponent == null) {
			sendComponentClickPacket(menuArg1, menuArg2);
			Cs1ScriptRunner.pleaseWaitComponent = InterfaceList.getComponent(menuArg2, menuArg1);
			InterfaceList.redraw(Cs1ScriptRunner.pleaseWaitComponent);
		}
		if (actionCode == LOC_ACTION_3) {
			// Step 865: walk to the object first; an action sent from out of range made
			// the server clamp the walk to 25 tiles and run the option there.
			locAction(84, key, menuArg1, menuArg2);
		}
		if (actionCode == OBJ_OPERATE_ACTION) {
			Protocol.outboundBuffer.p1isaac(206);
			Protocol.outboundBuffer.p2add(keyInt);
			Protocol.outboundBuffer.ip2(menuArg1);
			Protocol.outboundBuffer.ip4(menuArg2);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == OBJ_LOC_ACTION) {
			// Step 550: the path find is the gate in front of this packet. When it answers
			// false the click sends nothing at all, which looks exactly like the server
			// refusing the use. Measured in step 548 at the Lumbridge range, five use clicks
			// left no trace; this line says which half refused.
			final boolean reachable = PathFinder.findPathToLoc(key, menuArg2, menuArg1);
			if (DEBUG_BOT_USE) {
				System.out.println("Bot: use on loc " + ((int) (key >>> 32) & Integer.MAX_VALUE) + " at "
					+ (Camera.originX + menuArg1) + "," + (Camera.originY + menuArg2) + " item "
					+ selectedObjId + " slot " + selectedObjSlot + " path=" + reachable);
			}
			if (reachable) {
				if (DEBUG_BOT_USE) {
					// 9Lite: proof that a use-on-object packet leaves the client, and what
					// it carries, for the bot's cooking test.
					System.out.println("Bot: use send item " + selectedObjId + " slot " + selectedObjSlot
						+ " component " + MiniMap.selectedComponentId + " object "
						+ ((int) (key >>> 32) & Integer.MAX_VALUE) + " at " + (Camera.originX + menuArg1)
						+ "," + (Camera.originY + menuArg2));
				}
				Protocol.outboundBuffer.p1isaac(134);
				Protocol.outboundBuffer.p2add(Camera.originX + menuArg1);
				Protocol.outboundBuffer.p2(selectedObjId);
				Protocol.outboundBuffer.ip2(menuArg2 + Camera.originY);
				Protocol.outboundBuffer.p2(selectedObjSlot);
				Protocol.outboundBuffer.mp4(MiniMap.selectedComponentId);
				Protocol.outboundBuffer.p2add((int) (key >>> 32) & Integer.MAX_VALUE);
			}
		}
		if (actionCode == PLAYER_REQ_ASSIST_ACTION) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.milliseconds = 0;
				Cross.type = 2;
				Cross.y = Mouse.clickY;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(114);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode == UNKNOWN_9 || actionCode == UNKNOWN_1003) {
			ClientProt.sendButtonClick(opBases[actionIndex], menuArg1, keyInt, menuArg2);
		}
		if (actionCode == OBJ_EQUIP_ACTION) {
			Protocol.outboundBuffer.p1isaac(55);
			Protocol.outboundBuffer.ip2(keyInt);
			Protocol.outboundBuffer.p2add(menuArg1);
			Protocol.outboundBuffer.imp4(menuArg2);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == UNKNOWN_21) {
			if (client.game == 1) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			} else {
				pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				if (!pathFound) {
					PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				}
			}
			Cross.type = 2;
			Cross.x = Mouse.clickX;
			Cross.milliseconds = 0;
			Cross.y = Mouse.clickY;
			Protocol.outboundBuffer.p1isaac(228);
			Protocol.outboundBuffer.p2(keyInt);
			Protocol.outboundBuffer.ip2(Camera.originX + menuArg1);
			Protocol.outboundBuffer.ip2add(Camera.originY + menuArg2);
		}
		if (actionCode == NPC_ACTION_3) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.type = 2;
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(148);
				Protocol.outboundBuffer.p2add(keyInt);
			}
		}
		if (actionCode == UNKNOWN_32) {
			component = InterfaceList.getComponent(menuArg2, menuArg1);
			if (component != null) {
				cancelTargeting();
				@Pc(1493) ServerActiveProperties serverProps = InterfaceList.getServerActiveProperties(component);
				startTargeting(menuArg2, menuArg1, serverProps.getTargetMask(), serverProps.targetParam, component.targetCursor, component.defaultTargetCursor);
				itemTargetMode = 0;
				targetVerb = MiniMap.getTargetVerb(component);
				if (targetVerb == null) {
					targetVerb = NULL_TEXT;
				}
				if (component.if3) {
					targetOpBase = JagString.concatenate(new JagString[]{component.optionBase, COLOR_WHITE});
				} else {
					targetOpBase = JagString.concatenate(new JagString[]{COLOR_GREEN, component.optionSuffix, COLOR_WHITE});
				}
			}
			return;
		}
		if (actionCode == PLAYER_ACTION_TRADE) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.y = Mouse.clickY;
				Cross.milliseconds = 0;
				Cross.type = 2;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(180);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode == OBJ_ACTION_4) {
			Protocol.outboundBuffer.p1isaac(161);
			Protocol.outboundBuffer.ip4(menuArg2);
			Protocol.outboundBuffer.ip2add(keyInt);
			Protocol.outboundBuffer.ip2add(menuArg1);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == COMPONENT_PLAYER_ACTION) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.milliseconds = 0;
				Cross.type = 2;
				Cross.x = Mouse.clickX;
				Cross.y = Mouse.clickY;
				Protocol.outboundBuffer.p1isaac(195);
				Protocol.outboundBuffer.p2add(targetChildId);
				Protocol.outboundBuffer.ip4(targetInterfaceId);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode == PLAYER_ACTION_BLOCK) {
			if (client.game == 1) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			} else {
				pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				if (!pathFound) {
					PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				}
			}
			Cross.x = Mouse.clickX;
			Cross.type = 2;
			Cross.y = Mouse.clickY;
			Cross.milliseconds = 0;
			Protocol.outboundBuffer.p1isaac(109);
			Protocol.outboundBuffer.ip2(menuArg2 + Camera.originY);
			Protocol.outboundBuffer.p2(menuArg1 + Camera.originX);
			Protocol.outboundBuffer.ip2add(keyInt);
		}
		if (actionCode == OBJ_IN_COMPONENT_ACTION_1) {
			Protocol.outboundBuffer.p1isaac(81);
			Protocol.outboundBuffer.p2add(menuArg1);
			Protocol.outboundBuffer.p2(keyInt);
			Protocol.outboundBuffer.imp4(menuArg2);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == NPC_ACTION_5) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.y = Mouse.clickY;
				Cross.type = 2;
				Cross.x = Mouse.clickX;
				Cross.milliseconds = 0;
				Protocol.outboundBuffer.p1isaac(218);
				Protocol.outboundBuffer.ip2(keyInt);
			}
		}
		@Pc(1955) int varpIndex;
		if (actionCode == LOGOUT_ACTION) {
			Protocol.outboundBuffer.p1isaac(10);
			Protocol.outboundBuffer.p4(menuArg2);
			component = InterfaceList.getComponent(menuArg2);
			if (component.cs1Scripts != null && component.cs1Scripts[0][0] == 5) {
				varpIndex = component.cs1Scripts[0][1];
				if (VarpDomain.activeVarps[varpIndex] != component.cs1ComparisonOperands[0]) {
					VarpDomain.activeVarps[varpIndex] = component.cs1ComparisonOperands[0];
					VarpDomain.refreshMagicVarp(varpIndex);
				}
			}
		}
		if (actionCode == OBJ_NPC_ACTION) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.type = 2;
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(115);
				Protocol.outboundBuffer.mp4(MiniMap.selectedComponentId);
				Protocol.outboundBuffer.ip2(selectedObjSlot);
				Protocol.outboundBuffer.ip2(keyInt);
				Protocol.outboundBuffer.ip2add(selectedObjId);
			}
		}
		if (actionCode == LOGOUT_ACTION_2) {
			Protocol.outboundBuffer.p1isaac(10);
			Protocol.outboundBuffer.p4(menuArg2);
			component = InterfaceList.getComponent(menuArg2);
			if (component.cs1Scripts != null && component.cs1Scripts[0][0] == 5) {
				varpIndex = component.cs1Scripts[0][1];
				VarpDomain.activeVarps[varpIndex] = 1 - VarpDomain.activeVarps[varpIndex];
				VarpDomain.refreshMagicVarp(varpIndex);
			}
		}
		if (actionCode == OBJ_OBJSTACK_ACTION) {
			pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			if (!pathFound) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			}
			Cross.x = Mouse.clickX;
			Cross.milliseconds = 0;
			Cross.y = Mouse.clickY;
			Cross.type = 2;
			Protocol.outboundBuffer.p1isaac(101);
			Protocol.outboundBuffer.ip2add(menuArg1 + Camera.originX);
			Protocol.outboundBuffer.ip2(selectedObjSlot);
			Protocol.outboundBuffer.ip2(selectedObjId);
			Protocol.outboundBuffer.ip2(keyInt);
			Protocol.outboundBuffer.ip2add(Camera.originY + menuArg2);
			Protocol.outboundBuffer.mp4(MiniMap.selectedComponentId);
		}
		if (actionCode == LOC_ACTION_EXAMINE) {
			Cross.milliseconds = 0;
			Cross.x = Mouse.clickX;
			Cross.type = 2;
			Cross.y = Mouse.clickY;
			Protocol.outboundBuffer.p1isaac(94);
			Protocol.outboundBuffer.ip2add(keyInt);
		}
		if (actionCode == UNKNOWN_11) {
			if (keyInt == 0) {
				minimapWalkState = 1;
				// 9Lite: also a game-view point (addEntries' use-on-ground row), resolved
				// the same way; only key 1 carries a tile.
				setClickTileFromScreen(Player.plane, Mouse.clickX, Mouse.clickY);
			} else if (keyInt == 1) {
				Protocol.outboundBuffer.p1isaac(131);
				Protocol.outboundBuffer.mp4(targetInterfaceId);
				Protocol.outboundBuffer.p2add(Camera.originX + menuArg1);
				Protocol.outboundBuffer.ip2add(targetChildId);
				Protocol.outboundBuffer.p2add(menuArg2 + Camera.originY);
			}
		}
		if (actionCode == UNKNOWN_8) {
			component = InterfaceList.getComponent(menuArg2);
			@Pc(2287) boolean shouldSend = true;
			if (component.clientCode > 0) {
				shouldSend = handleSpecialButtonAction(component);
			}
			if (shouldSend) {
				Protocol.outboundBuffer.p1isaac(10);
				Protocol.outboundBuffer.p4(menuArg2);
			}
		}
		if (actionCode == OBJ_PLAYER_ACTION) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Cross.type = 2;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(248);
				Protocol.outboundBuffer.ip2add(keyInt);
				Protocol.outboundBuffer.p2(selectedObjId);
				Protocol.outboundBuffer.p2(selectedObjSlot);
				Protocol.outboundBuffer.mp4(MiniMap.selectedComponentId);
			}
		}
		if (actionCode == UNKNOWN_7) {
			Protocol.outboundBuffer.p1isaac(85);
			Protocol.outboundBuffer.imp4(menuArg2);
			Protocol.outboundBuffer.p2(menuArg1);
			Protocol.outboundBuffer.p2add(keyInt);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == UNKNOWN_24) {
			if (client.game == 1) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			} else {
				pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				if (!pathFound) {
					PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				}
			}
			Cross.type = 2;
			Cross.y = Mouse.clickY;
			Cross.x = Mouse.clickX;
			Cross.milliseconds = 0;
			Protocol.outboundBuffer.p1isaac(48);
			Protocol.outboundBuffer.p2add(menuArg1 + Camera.originX);
			Protocol.outboundBuffer.ip2add(keyInt);
			Protocol.outboundBuffer.ip2(Camera.originY + menuArg2);
		}
		if (actionCode == COMPONENT_LOC_ACTION && PathFinder.findPathToLoc(key, menuArg2, menuArg1)) {
			Protocol.outboundBuffer.p1isaac(233);
			Protocol.outboundBuffer.ip2add(menuArg2 + Camera.originY);
			Protocol.outboundBuffer.p2add(Camera.originX + menuArg1);
			Protocol.outboundBuffer.ip2add(targetChildId);
			Protocol.outboundBuffer.imp4(targetInterfaceId);
			Protocol.outboundBuffer.p2add((int) (key >>> 32) & Integer.MAX_VALUE);
		}
		if (actionCode == UNKNOWN_13) {
			Protocol.outboundBuffer.p1isaac(6);
			Protocol.outboundBuffer.p4(menuArg2);
			Protocol.outboundBuffer.p2add(menuArg1);
			Protocol.outboundBuffer.ip2(keyInt);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == PLAYER_ACTION_5) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.type = 2;
				Cross.y = Mouse.clickY;
				Cross.x = Mouse.clickX;
				Cross.milliseconds = 0;
				Protocol.outboundBuffer.p1isaac(175);
				Protocol.outboundBuffer.p2add(keyInt);
			}
		}
		if (actionCode == OBJ_OBJ_ACTION) {
			// 9Lite, step 484: an item used on another item. The row this action stands
			// for is built where the pointer is over the second item while an item is in
			// hand (addComponentEntries), and nothing dispatched it, so using one item on
			// another sent no packet at all (docs/QUESTIONS.md, step 412). The server's
			// decoder for it (Decoders530 USEWITH_ITEM, opcode 27) reads the used slot and
			// interface, the second item's slot and interface, then the two item ids.
			// Step 484: the first field is read as a plain short (big endian), the other
			// three as little endian; with the slot written little endian the item in hand
			// never reached a log, and the tinderbox had to be used on it again and again.
			Protocol.outboundBuffer.p1isaac(27);
			Protocol.outboundBuffer.p2(selectedObjSlot);
			Protocol.outboundBuffer.ip4(MiniMap.selectedComponentId);
			Protocol.outboundBuffer.ip2(menuArg1);
			Protocol.outboundBuffer.ip4(menuArg2);
			Protocol.outboundBuffer.ip2add(selectedObjId);
			Protocol.outboundBuffer.ip2add(keyInt);
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == UNKNOWN_22) {
			cancelTargeting();
			component = InterfaceList.getComponent(menuArg2);
			MiniMap.selectedComponentId = menuArg2;
			selectedObjSlot = menuArg1;
			itemTargetMode = 1;
			selectedObjId = keyInt;
			InterfaceList.redraw(component);
			selectedObjText = JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, ObjTypeList.get(keyInt).name, COLOR_WHITE});
			if (selectedObjText == null) {
				selectedObjText = NULL;
			}
			return;
		}
		if (actionCode == LOC_ACTION_2) {
			// Step 865: walk to the object first; an action sent from out of range made
			// the server clamp the walk to 25 tiles and run the option there.
			locAction(194, key, menuArg1, menuArg2);
		}
		if (actionCode == UNKNOWN_48) {
			Protocol.outboundBuffer.p1isaac(154);
			Protocol.outboundBuffer.ip2(menuArg1);
			Protocol.outboundBuffer.imp4(menuArg2);
			Protocol.outboundBuffer.ip2add(keyInt);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == PLAYER_ACTION_1) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.milliseconds = 0;
				Cross.x = Mouse.clickX;
				Cross.y = Mouse.clickY;
				Cross.type = 2;
				Protocol.outboundBuffer.p1isaac(68);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode == OBJ_IN_COMPONENT_ACTION_4) {
			Protocol.outboundBuffer.p1isaac(153);
			Protocol.outboundBuffer.ip4(menuArg2);
			Protocol.outboundBuffer.ip2(menuArg1);
			Protocol.outboundBuffer.ip2(keyInt);
			itemInteractionTick = 0;
			pressedInventoryComponent = InterfaceList.getComponent(menuArg2);
			pressedSlotIndex = menuArg1;
		}
		if (actionCode == COMPONENT_OBJSTACK_ACTION) {
			pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			if (!pathFound) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			}
			Cross.y = Mouse.clickY;
			Cross.x = Mouse.clickX;
			Cross.type = 2;
			Cross.milliseconds = 0;
			Protocol.outboundBuffer.p1isaac(73);
			Protocol.outboundBuffer.imp4(targetInterfaceId);
			Protocol.outboundBuffer.p2(Camera.originY + menuArg2);
			Protocol.outboundBuffer.ip2add(keyInt);
			Protocol.outboundBuffer.ip2add(menuArg1 + Camera.originX);
			Protocol.outboundBuffer.ip2(targetChildId);
		}
		if (actionCode == UNKNOWN_12) {
			Protocol.outboundBuffer.p1isaac(82);
			Protocol.outboundBuffer.p2(targetChildId);
			Protocol.outboundBuffer.imp4(menuArg2);
			Protocol.outboundBuffer.p4(targetInterfaceId);
			Protocol.outboundBuffer.ip2add(menuArg1);
		}
		if (actionCode == UNKNOWN_36) {
			if (keyInt == 0) {
				Protocol.viewportWalkState = 1;
				// 9Lite: "Face here" is a click on the ground; resolve it to a tile and let
				// Protocol send 179 for it. Its menuArg1/menuArg2 are a projection point,
				// not a tile, and were being walked as one.
				setClickTileFromScreen(Player.plane, Mouse.clickX, Mouse.clickY);
			} else if (LoginManager.staffModLevel > 0 && Keyboard.pressedKeys[Keyboard.KEY_CTRL] && Keyboard.pressedKeys[Keyboard.KEY_SHIFT]) {
				Cheat.teleport(menuArg1 + Camera.originX, Camera.originY - -menuArg2, Player.plane);
			} else {
				Protocol.outboundBuffer.p1isaac(179);
				Protocol.outboundBuffer.p2(menuArg2 + Camera.originY);
				Protocol.outboundBuffer.p2(menuArg1 + Camera.originX);
			}
		}
		if (actionCode == UNKNOWN_6) {
			player = PlayerList.players[keyInt];
			if (player != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, player.movementQueueX[0], 1, 0, 2, player.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.y = Mouse.clickY;
				Cross.milliseconds = 0;
				Cross.type = 2;
				Cross.x = Mouse.clickX;
				Protocol.outboundBuffer.p1isaac(106);
				Protocol.outboundBuffer.p2(keyInt);
			}
		}
		if (actionCode == OBJSTACK_ACTION_2) {
			if (client.game == 1) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
			} else {
				pathFound = PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 0, false, 0, menuArg1, 0, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				if (!pathFound) {
					PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, menuArg1, 1, 0, 2, menuArg2, PlayerList.self.movementQueueX[0]);
				}
			}
			Cross.y = Mouse.clickY;
			Cross.milliseconds = 0;
			Cross.x = Mouse.clickX;
			Cross.type = 2;
			Protocol.outboundBuffer.p1isaac(33);
			Protocol.outboundBuffer.p2(keyInt);
			Protocol.outboundBuffer.p2(Camera.originX + menuArg1);
			Protocol.outboundBuffer.ip2(Camera.originY + menuArg2);
		}
		if (actionCode == NPC_ACTION_2) {
			npc = NpcList.npcs[keyInt];
			if (npc != null) {
				PathFinder.findPath(PlayerList.self.movementQueueY[0], 0, 1, false, 0, npc.movementQueueX[0], 1, 0, 2, npc.movementQueueY[0], PlayerList.self.movementQueueX[0]);
				Cross.x = Mouse.clickX;
				Cross.milliseconds = 0;
				Cross.y = Mouse.clickY;
				Cross.type = 2;
				Protocol.outboundBuffer.p1isaac(3);
				Protocol.outboundBuffer.ip2add(keyInt);
			}
		}
		if (actionCode >= 7990 && actionCode <= 7999) {
			int index = actionCode - 7990;
			API.miniMenuCustomActions[index].run();
		}
		if (itemTargetMode != 0) {
			itemTargetMode = 0;
			InterfaceList.redraw(InterfaceList.getComponent(MiniMap.selectedComponentId));
		}
		if (isTargeting) {
			cancelTargeting();
		}
		if (pressedInventoryComponent != null && itemInteractionTick == 0) {
			InterfaceList.redraw(pressedInventoryComponent);
		}
	}

	@OriginalMember(owner = "client!jj", name = "a", descriptor = "(IBI)Lclient!na;")
	public static JagString getCombatLevelColor(@OriginalArg(0) int otherLevel, @OriginalArg(2) int selfLevel) {
		@Pc(4) int delta = selfLevel - otherLevel;
		if (delta < -9) {
			return COLOR_RED;
		} else if (delta < -6) {
			return COLOR_LIGHT_RED;
		} else if (delta < -3) {
			return COLOR_ORANGE;
		} else if (delta < 0) {
			return COLOR_LIGHT_ORANGE;
		} else if (delta > 9) {
			return COLOR_GREEN;
		} else if (delta > 6) {
			return COLOR_LIGHT_GREEN;
		} else if (delta <= 3) {
			return delta > 0 ? COLOR_YELLOW_GREEN : COLOR_YELLOW;
		} else {
			return COLOR_BRIGHT_GREEN;
		}
	}

	@OriginalMember(owner = "client!ob", name = "a", descriptor = "(IIIIIIB)V")
	public static void addEntries(@OriginalArg(0) int screenY, @OriginalArg(1) int width, @OriginalArg(2) int height, @OriginalArg(3) int screenX, @OriginalArg(4) int mouseY, @OriginalArg(5) int mouseX) {
		@Pc(15) int i;
		@Pc(47) int x;
		if (itemTargetMode == 0) {
			@Pc(13) int upperY = Rasteriser.screenUpperY;
			i = Rasteriser.screenLowerY;
			@Pc(17) int upperX = Rasteriser.screenUpperX;
			@Pc(19) int lowerX = Rasteriser.screenLowerX;
			@Pc(33) int worldX = (mouseX - screenX) * (upperX - lowerX) / width + lowerX;
			x = i + (upperY - i) * (mouseY - screenY) / height;
			if (isTargeting && (targetMask & 0x40) != 0) {
				@Pc(61) Component targetComponent = InterfaceList.getComponent(targetInterfaceId, targetChildId);
				if (targetComponent == null) {
					cancelTargeting();
				} else {
					add(targetCursorId, 0L, ARROW_SUFFIX, worldX, (short) 11, targetVerb, x);
				}
			} else {
				if (client.game == 1) {
					add(-1, 0L, JagString.EMPTY, worldX, (short) 36, LocalizedText.FACEHERE, x);
				}
				add(-1, 0L, JagString.EMPTY, worldX, (short) 60, walkText, x);
			}
		}
		@Pc(112) long lastKey = -1L;
		for (i = 0; i < pickResultCount; i++) {
			@Pc(121) long pickKey = Model.pickResults[i];
			x = (int) pickKey & 0x7F;
			@Pc(133) int entityType = (int) pickKey >> 29 & 0x3;
			@Pc(140) int entityId = (int) (pickKey >>> 32) & Integer.MAX_VALUE;
			@Pc(147) int y = (int) pickKey >> 7 & 0x7F;
			if (pickKey != lastKey) {
				lastKey = pickKey;
				@Pc(240) int j;
				if (entityType == 2 && SceneGraph.isLocValid(Player.plane, x, y, pickKey)) {
					@Pc(172) LocType locType = LocTypeList.get(entityId);
					if (locType.multiLocs != null) {
						locType = locType.getMultiLoc();
					}
					if (locType == null) {
						continue;
					}
					if (itemTargetMode == 1) {
						add(MiniMap.useCursor, pickKey, JagString.concatenate(new JagString[]{selectedObjText, ARROW_CYAN, locType.name}), x, (short) 14, LocalizedText.USE, y);
					} else if (isTargeting) {
						@Pc(363) ParamType paramType = targetParamId == -1 ? null : ParamTypeList.get(targetParamId);
						if ((targetMask & 0x4) != 0 && (paramType == null || locType.getParam(paramType.defaultInt, targetParamId) != paramType.defaultInt)) {
							add(targetCursorId, pickKey, JagString.concatenate(new JagString[]{targetOpBase, ARROW_CYAN, locType.name}), x, (short) 38, targetVerb, y);
						}
					} else {
						@Pc(228) JagString[] locOps = locType.ops;
						if (DEBUG_OPS) {
							locOps = annotateOps(locOps);
						}
						if (locOps != null) {
							for (j = 4; j >= 0; j--) {
								if (locOps[j] != null) {
									@Pc(254) short actionId = 0;
									if (j == 0) {
										actionId = 42;
									}
									if (j == 1) {
										actionId = 50;
									}
									@Pc(268) int cursorId = -1;
									if (j == 2) {
										actionId = 49;
									}
									if (locType.cursor1Op == j) {
										cursorId = locType.cursor1;
									}
									if (j == 3) {
										actionId = 46;
									}
									if (j == locType.cursor2Op) {
										cursorId = locType.cursor2;
									}
									if (j == 4) {
										actionId = 1001;
									}
									add(cursorId, pickKey, JagString.concatenate(new JagString[]{COLOR_CYAN, locType.name}), x, actionId, locOps[j], y);
								}
							}
						}
						add(MiniMap.examineCursor, locType.id, JagString.concatenate(new JagString[]{COLOR_CYAN, locType.name}), x, (short) 1004, LocalizedText.EXAMINE, y);
					}
				}
				@Pc(514) int otherFineX;
				@Pc(526) int otherFineY;
				@Pc(479) int minFineX;
				@Pc(493) int k;
				@Pc(502) Npc otherNpc;
				@Pc(597) Player otherPlayer;
				if (entityType == 1) {
					@Pc(421) Npc npc = NpcList.npcs[entityId];
					if ((npc.type.size & 0x1) == 0 && (npc.xFine & 0x7F) == 0 && (npc.yFine & 0x7F) == 0 || (npc.type.size & 0x1) == 1 && (npc.xFine & 0x7F) == 64 && (npc.yFine & 0x7F) == 64) {
						minFineX = npc.xFine + 64 - npc.type.size * 64;
						j = npc.yFine - (npc.type.size - 1) * 64;
						for (k = 0; k < NpcList.size; k++) {
							otherNpc = NpcList.npcs[NpcList.ids[k]];
							otherFineX = otherNpc.xFine + 64 - otherNpc.type.size * 64;
							otherFineY = otherNpc.yFine + 64 - otherNpc.type.size * 64;
							if (otherNpc != null && npc != otherNpc && otherFineX >= minFineX && npc.type.size - (otherFineX - minFineX >> 7) >= otherNpc.type.size && j <= otherFineY && otherNpc.type.size <= npc.type.size - (otherFineY - j >> 7)) {
								addNpcEntries(otherNpc.type, x, NpcList.ids[k], y);
							}
						}
						for (k = 0; k < PlayerList.size; k++) {
							otherPlayer = PlayerList.players[PlayerList.ids[k]];
							otherFineX = otherPlayer.xFine + 64 - otherPlayer.getSize() * 64;
							otherFineY = otherPlayer.yFine + 64 - otherPlayer.getSize() * 64;
							if (otherPlayer != null && otherFineX >= minFineX && otherPlayer.getSize() <= npc.type.size - (otherFineX - minFineX >> 7) && otherFineY >= j && otherPlayer.getSize() <= npc.type.size - (otherFineY - j >> 7)) {
								addPlayerEntries(PlayerList.ids[k], y, otherPlayer, x);
							}
						}
					}
					addNpcEntries(npc.type, x, entityId, y);
				}
				if (entityType == 0) {
					@Pc(688) Player player = PlayerList.players[entityId];
					if ((player.xFine & 0x7F) == 64 && (player.yFine & 0x7F) == 64) {
						minFineX = player.xFine - (player.getSize() - 1) * 64;
						j = player.yFine + 64 - player.getSize() * 64;
						for (k = 0; k < NpcList.size; k++) {
							otherNpc = NpcList.npcs[NpcList.ids[k]];
							otherFineX = otherNpc.xFine + 64 - otherNpc.type.size * 64;
							otherFineY = otherNpc.yFine + 64 - otherNpc.type.size * 64;
							if (otherNpc != null && otherFineX >= minFineX && otherNpc.type.size <= player.getSize() - (otherFineX - minFineX >> 7) && otherFineY >= j && otherNpc.type.size <= player.getSize() - (otherFineY - j >> 7)) {
								addNpcEntries(otherNpc.type, x, NpcList.ids[k], y);
							}
						}
						for (k = 0; k < PlayerList.size; k++) {
							otherPlayer = PlayerList.players[PlayerList.ids[k]];
							otherFineX = otherPlayer.xFine - (otherPlayer.getSize() - 1) * 64;
							otherFineY = otherPlayer.yFine + 64 - otherPlayer.getSize() * 64;
							if (otherPlayer != null && otherPlayer != player && minFineX <= otherFineX && otherPlayer.getSize() <= player.getSize() - (otherFineX - minFineX >> 7) && otherFineY >= j && otherPlayer.getSize() <= player.getSize() - (otherFineY - j >> 7)) {
								addPlayerEntries(PlayerList.ids[k], y, otherPlayer, x);
							}
						}
					}
					addPlayerEntries(entityId, y, player, x);
				}
				if (entityType == 3) {
					@Pc(931) LinkedList objStacks = SceneGraph.objStacks[Player.plane][x][y];
					if (objStacks != null) {
						for (@Pc(940) ObjStackNode node = (ObjStackNode) objStacks.tail(); node != null; node = (ObjStackNode) objStacks.prev()) {
							j = node.value.type;
							@Pc(951) ObjType objType = ObjTypeList.get(j);
							if (itemTargetMode == 1) {
								add(MiniMap.useCursor, j, JagString.concatenate(new JagString[]{selectedObjText, ARROW_ORANGE, objType.name}), x, (short) 33, LocalizedText.USE, y);
							} else if (isTargeting) {
								@Pc(1142) ParamType paramType = targetParamId == -1 ? null : ParamTypeList.get(targetParamId);
								if ((targetMask & 0x1) != 0 && (paramType == null || objType.getParam(paramType.defaultInt, targetParamId) != paramType.defaultInt)) {
									add(targetCursorId, j, JagString.concatenate(new JagString[]{targetOpBase, ARROW_ORANGE, objType.name}), x, (short) 39, targetVerb, y);
								}
							} else {
								@Pc(997) JagString[] objOps = objType.ops;
								if (DEBUG_OPS) {
									objOps = annotateOps(objOps);
								}
								for (otherFineX = 4; otherFineX >= 0; otherFineX--) {
									if (objOps != null && objOps[otherFineX] != null) {
										@Pc(1025) byte actionCode = 0;
										if (otherFineX == 0) {
											actionCode = 21;
										}
										if (otherFineX == 1) {
											actionCode = 34;
										}
										@Pc(1041) int cursorId = -1;
										if (otherFineX == objType.cursor1Op) {
											cursorId = objType.cursor1;
										}
										if (otherFineX == 2) {
											actionCode = 18;
										}
										if (objType.cursor2Op == otherFineX) {
											cursorId = objType.cursor2;
										}
										if (otherFineX == 3) {
											actionCode = 20;
										}
										if (otherFineX == 4) {
											actionCode = 24;
										}
										add(cursorId, j, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), x, actionCode, objOps[otherFineX], y);
									}
								}
								add(MiniMap.examineCursor, j, JagString.concatenate(new JagString[]{COLOR_ITEM_ORANGE, objType.name}), x, (short) 1002, LocalizedText.EXAMINE, y);
							}
						}
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!bc", name = "f", descriptor = "(B)Lclient!na;")
	public static JagString getTooltipText() {
		@Pc(32) JagString tooltipText;
		final int shiftEntry = Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && size > 2
			? LiteHooks.shiftClickMenuEntry() : -1;
		if (itemTargetMode == 1 && size < 2) {
			tooltipText = JagString.concatenate(new JagString[]{LocalizedText.USE, LocalizedText.MINISEPARATOR, selectedObjText, ARROW_SUFFIX});
		} else if (isTargeting && size < 2) {
			tooltipText = JagString.concatenate(new JagString[]{targetVerb, LocalizedText.MINISEPARATOR, targetOpBase, ARROW_SUFFIX});
		} else if (shiftEntry >= 0 && shiftEntry < size) {
			tooltipText = getOp(shiftEntry);
		} else if (Cheat.shiftClick && Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && size > 2) {
			tooltipText = getOp(shiftClickIndex());
		} else {
			// 9Lite: show the row a plain left click will run, so a swapped
			// option such as Tan All or Withdraw-All is named in the top-left
			// text rather than the game's original top row.
			final int clickEntry = LiteHooks.leftClickMenuEntry();
			tooltipText = getOp(clickEntry >= 0 && clickEntry < size ? clickEntry : size - 1);
		}
		if (size > 2) {
			tooltipText = JagString.concatenate(new JagString[]{tooltipText, MORE_OPTIONS_PREFIX, JagString.parseInt(size - 2), LocalizedText.MOREOPTIONS});
		}
		return tooltipText;
	}

	@OriginalMember(owner = "client!wk", name = "a", descriptor = "(I[Lclient!na;)[Lclient!na;")
	public static JagString[] annotateOps(@OriginalArg(1) JagString[] ops) {
		@Pc(8) JagString[] annotatedOps = new JagString[5];
		for (@Pc(15) int i = 0; i < 5; i++) {
			annotatedOps[i] = JagString.concatenate(new JagString[]{JagString.parseInt(i), COLON_SEPARATOR});
			if (ops != null && ops[i] != null) {
				annotatedOps[i] = JagString.concatenate(new JagString[]{annotatedOps[i], ops[i]});
			}
		}
		return annotatedOps;
	}

	@OriginalMember(owner = "client!u", name = "a", descriptor = "(Lclient!me;IIII)V")
	public static void addNpcEntries(@OriginalArg(0) NpcType npcType, @OriginalArg(1) int npcIndex, @OriginalArg(3) int key, @OriginalArg(4) int intArg2) {
		if (size >= 400) {
			return;
		}
		if (npcType.multiNpcs != null) {
			npcType = npcType.getMultiNpc();
		}
		if (npcType == null || !npcType.interactive) {
			return;
		}
		@Pc(35) JagString npcName = npcType.name;
		if (npcType.combatLevel != 0) {
			@Pc(47) JagString levelLabel = client.game == 1 ? LocalizedText.RATING : LocalizedText.LEVEL;
			npcName = JagString.concatenate(new JagString[]{npcName, getCombatLevelColor(npcType.combatLevel, PlayerList.self.combatLevel), OPEN_PARENTHESIS, levelLabel, JagString.parseInt(npcType.combatLevel), CLOSE_PARENTHESIS});
		}
		if (itemTargetMode == 1) {
			add(MiniMap.useCursor, key, JagString.concatenate(new JagString[]{selectedObjText, ARROW_YELLOW, npcName}), npcIndex, (short) 26, LocalizedText.USE, intArg2);
		} else if (isTargeting) {
			@Pc(378) ParamType paramType = targetParamId == -1 ? null : ParamTypeList.get(targetParamId);
			if ((targetMask & 0x2) != 0 && (paramType == null || npcType.getParam(targetParamId, paramType.defaultInt) != paramType.defaultInt)) {
				add(targetCursorId, key, JagString.concatenate(new JagString[]{targetOpBase, ARROW_YELLOW, npcName}), npcIndex, (short) 45, targetVerb, intArg2);
			}
		} else {
			@Pc(129) JagString[] npcOps = npcType.ops;
			if (DEBUG_OPS) {
				npcOps = annotateOps(npcOps);
			}
			@Pc(140) int opIndex;
			if (npcOps != null) {
				for (opIndex = 4; opIndex >= 0; opIndex--) {
					if (npcOps[opIndex] != null && (client.game != 0 || !npcOps[opIndex].equalsIgnoreCase(LocalizedText.ATTACK))) {
						@Pc(161) byte actionCode = 0;
						if (opIndex == 0) {
							actionCode = 17;
						}
						if (opIndex == 1) {
							actionCode = 16;
						}
						@Pc(176) int cursorId = -1;
						if (opIndex == 2) {
							actionCode = 4;
						}
						if (opIndex == 3) {
							actionCode = 19;
						}
						if (npcType.cursor1Op == opIndex) {
							cursorId = npcType.cursor1;
						}
						if (opIndex == npcType.cursor2Op) {
							cursorId = npcType.cursor2;
						}
						if (opIndex == 4) {
							actionCode = 2;
						}
						add(cursorId, key, JagString.concatenate(new JagString[]{ COLOR_YELLOW, npcName}), npcIndex, actionCode, npcOps[opIndex], intArg2);
					}
				}
			}
			if (client.game == 0 && npcOps != null) {
				for (opIndex = 4; opIndex >= 0; opIndex--) {
					if (npcOps[opIndex] != null && npcOps[opIndex].equalsIgnoreCase(LocalizedText.ATTACK)) {
						@Pc(271) short priority = 0;
						if (npcType.combatLevel > PlayerList.self.combatLevel) {
							priority = 2000; //THIS iS FOR LEFT CLICK ATTACK
						}
						@Pc(281) short attackActionCode = 0;
						if (opIndex == 0) {
							attackActionCode = 17;
						}
						if (opIndex == 1) {
							attackActionCode = 16;
						}
						if (opIndex == 2) {
							attackActionCode = 4;
						}
						if (opIndex == 3) {
							attackActionCode = 19;
						}
						if (opIndex == 4) {
							attackActionCode = 2;
						}
						if (attackActionCode != 0) {
							attackActionCode += priority;
						}
						add(npcType.attackCursor, key, JagString.concatenate(new JagString[]{ COLOR_YELLOW, npcName}), npcIndex, attackActionCode, npcOps[opIndex], intArg2);
					}
				}
			}
			add(MiniMap.examineCursor, key, JagString.concatenate(new JagString[]{ COLOR_YELLOW, npcName}), npcIndex, (short) 1007, LocalizedText.EXAMINE, intArg2);
		}
	}

	@OriginalMember(owner = "client!rj", name = "a", descriptor = "(IIILclient!e;I)V")
	public static void addPlayerEntries(@OriginalArg(0) int playerIndex, @OriginalArg(2) int key, @OriginalArg(3) Player other, @OriginalArg(4) int intArg2) {
		if (PlayerList.self == other || size >= 400) {
			return;
		}
		@Pc(158) JagString string;
		if (other.skill == 0) {
			@Pc(22) boolean withinCombatRange = true;
			if (PlayerList.self.combatRange != -1 && other.combatRange != -1) {
				//combat range calculation for PvP worlds
				@Pc(43) int highestCombatLevel = Math.max(other.combatLevel, PlayerList.self.combatLevel);
				@Pc(58) int highestCombatRange = Math.min(other.combatRange, PlayerList.self.combatRange);
				@Pc(69) int calc = (highestCombatLevel * 10) / 100 + highestCombatRange + 5;
				@Pc(76) int combatDelta = PlayerList.self.combatLevel - other.combatLevel;
				if (combatDelta < 0) {
					combatDelta = -combatDelta;
				}
				if (calc < combatDelta) {
					withinCombatRange = false;
				}
			}
			@Pc(95) JagString levelLabel = client.game == 1 ? LocalizedText.RATING : LocalizedText.LEVEL;
			if (other.combatLevelWithSummoning > other.combatLevel) {
				string = JagString.concatenate(new JagString[]{other.getName(), withinCombatRange ? getCombatLevelColor(other.combatLevel, PlayerList.self.combatLevel) : COLOR_WHITE, OPEN_PARENTHESIS, levelLabel, JagString.parseInt(other.combatLevel), PLUS, JagString.parseInt(other.combatLevelWithSummoning - other.combatLevel), CLOSE_PARENTHESIS});
			} else {
				string = JagString.concatenate(new JagString[]{other.getName(), withinCombatRange ? getCombatLevelColor(other.combatLevel, PlayerList.self.combatLevel) : COLOR_WHITE, OPEN_PARENTHESIS, levelLabel, JagString.parseInt(other.combatLevel), CLOSE_PARENTHESIS});
			}
		} else {
			string = JagString.concatenate(new JagString[]{other.getName(), OPEN_PARENTHESIS, LocalizedText.SKILL, JagString.parseInt(other.skill), CLOSE_PARENTHESIS});
		}
		@Pc(275) int i;
		if (itemTargetMode == 1) {
			add(MiniMap.useCursor, playerIndex, JagString.concatenate(new JagString[]{selectedObjText, ARROW_WHITE, string}), intArg2, (short) 1, LocalizedText.USE, key);
		} else if (!isTargeting) {
			for (i = 7; i >= 0; i--) {
				if (Player.options[i] != null) {
					@Pc(291) short priority = 0;
					if (client.game == 0 && Player.options[i].equalsIgnoreCase(LocalizedText.ATTACK)) {
						if (other.combatLevel > PlayerList.self.combatLevel) {
							priority = 2000;
						}
						if (PlayerList.self.team != 0 && other.team != 0) {
							if (PlayerList.self.team == other.team) {
								priority = 2000;
							} else {
								priority = 0;
							}
						}
					} else if (Player.secondaryOptions[i]) {
						priority = 2000;
					}
					@Pc(353) short baseActionCode = PLAYER_OPTION_ACTION_CODES[i];
					@Pc(358) short actionCode = (short) (baseActionCode + priority);
					add(Player.cursors[i], playerIndex, JagString.concatenate(new JagString[]{COLOR_WHITE, string}), intArg2, actionCode, Player.options[i], key);
				}
			}
		} else if ((targetMask & 0x8) != 0) {
			add(targetCursorId, playerIndex, JagString.concatenate(new JagString[]{targetOpBase, ARROW_WHITE, string}), intArg2, (short) 15, targetVerb, key);
		}
		for (i = 0; i < size; i++) {
			if (actions[i] == 60) {
				opBases[i] = JagString.concatenate(new JagString[]{COLOR_WHITE, string});
				break;
			}
		}
	}

	@OriginalMember(owner = "client!aj", name = "a", descriptor = "(BILclient!be;)I")
	public static int getOpCursor(@OriginalArg(1) int opIndex, @OriginalArg(2) Component component) {
		if (!InterfaceList.getServerActiveProperties(component).isButtonEnabled(opIndex) && component.onOptionClick == null) {
			return -1;
		} else if (component.dragTargets == null || opIndex >= component.dragTargets.length) {
			return -1;
		} else {
			return component.dragTargets[opIndex];
		}
	}

	/** The destination the last auto-walk was issued for, and where from. */
	private static int autoWalkTileX = -1;
	private static int autoWalkTileY = -1;
	private static int autoWalkFromX = -1;
	private static int autoWalkFromY = -1;

	/**
	 * 9Lite: forget the last auto-walk once the player has moved. Without this a
	 * player who left the tile and came back by another route - clicking a rock
	 * auto-walks them to it - would have the next click on the same destination
	 * dropped as a duplicate, even though it is a new walk.
	 */
	public static void tickAutoWalk() {
		if (autoWalkTileX == -1) {
			return;
		}
		final Player self = PlayerList.self;
		if (self == null) {
			resetAutoWalk();
			return;
		}
		if ((self.xFine >> 7) != autoWalkFromX || (self.yFine >> 7) != autoWalkFromY) {
			resetAutoWalk();
		}
	}

	/** Clears the duplicate-click record so the next walk is always sent. */
	private static void resetAutoWalk() {
		autoWalkTileX = -1;
		autoWalkTileY = -1;
		autoWalkFromX = -1;
		autoWalkFromY = -1;
	}

	/**
	 * 9Lite: a loc action that waits for the player to walk up to the object
	 * (step 843). The server starts a scenery interaction script with the tile it
	 * pathfinds when the action arrives, and its walk pulse can finish on a
	 * different tile; a click on a rock far away then walked the player beside the
	 * rock and never started the script. So an out-of-reach object is walked to
	 * with a plain world walk first, and the action goes out when the player
	 * stands on the tile in front of it.
	 */
	private static int pendingLocOpcode = 0;
	private static long pendingLocKey = 0L;
	/** Step 851: the object tile, in world coordinates (the scene recentres). */
	private static int pendingLocArgX = 0;
	private static int pendingLocArgY = 0;
	/** Step 851: every pending-walk tile below is a world tile, not a scene one. */
	private static int pendingLocTileX = -1;
	private static int pendingLocTileY = -1;
	private static int pendingLocTicks = 0;
	private static int pendingLocAtTile = 0;
	/** Step 849: tile of the walk leg in progress (step 851: world coords). */
	private static int pendingLegX = -1;
	private static int pendingLegY = -1;
	/** Step 850: tile the current leg was sent from (step 851: world coords). */
	private static int pendingLegFromX = -1;
	private static int pendingLegFromY = -1;
	/** Step 851: the tile the server last stopped short on, and how often. */
	private static int pendingStopX = -1;
	private static int pendingStopY = -1;
	private static int pendingStops = 0;
	/** Ticks before a pending loc action is dropped (a walk that never arrives). */
	private static final int PENDING_LOC_TIMEOUT = 40;
	/** Scratch for {@link #planLeg}: the tile of the next walk leg (scene coords). */
	private static final int[] legTile = new int[2];
	/** Step 850: true while a ground click is being walked in legs. */
	private static boolean pendingGround = false;
	/** Scratch for {@link #planLeg}: route tiles up to one leg, and the lengths the server walks as planned. */
	private static final int[] legRouteX = new int[25];
	private static final int[] legRouteY = new int[25];
	private static final boolean[] legOk = new boolean[25];

	/**
	 * Sends a scenery action, or walks to the object first when it is out of reach.
	 * The walk is MOVE_GAMECLICK (moveType 0) to the tile the server's interaction
	 * A* picks for the object ({@link SmartDestination}), which is also the tile
	 * the destination marker shows (step 844).
	 */
	private static void locAction(int opcode, long key, int argX, int argY) {
		final Player self = PlayerList.self;
		boolean smart = false;
		if (self != null) {
			try {
				smart = SmartDestination.find(key, argX, argY);
			} catch (RuntimeException ex) {
				smart = false;
			}
			if (Boolean.getBoolean("9lite.debugWalk")) {
				System.out.println("LocDest: loc " + argX + "," + argY + " from " + self.movementQueueX[0] + "," + self.movementQueueY[0]
					+ " -> " + (smart ? SmartDestination.tileX + "," + SmartDestination.tileY : "none"));
			}
		}
		if (smart) {
			final int tileX = SmartDestination.tileX;
			final int tileY = SmartDestination.tileY;
			Cross.x = Mouse.clickX;
			Cross.y = Mouse.clickY;
			Cross.milliseconds = 0;
			Cross.type = 2;
			final int fromX = self.movementQueueX[0];
			final int fromY = self.movementQueueY[0];
			if (tileX == (self.xFine >> 7) && tileY == (self.yFine >> 7)) {
				// The player already stands on the tile in reach: no walk needed.
				writeLocAction(opcode, key, argX, argY);
				return;
			}
			// Step 849/850: walk in legs (see planLeg). Step 851: plan a leg at every
			// distance; a click more than a server hop (24 tiles) away used to be
			// sent as one walk, which the server clamped, so the player stopped
			// short of the object and the action never went out.
			int legX = tileX;
			int legY = tileY;
			if (planLeg(fromX, fromY, tileX, tileY)) {
				legX = legTile[0];
				legY = legTile[1];
			}
			if (Boolean.getBoolean("9lite.debugWalk")) {
				System.out.println("LocLeg: start " + (Camera.originX + fromX) + "," + (Camera.originY + fromY)
					+ " -> leg " + (Camera.originX + legX) + "," + (Camera.originY + legY)
					+ " dest " + (Camera.originX + tileX) + "," + (Camera.originY + tileY));
			}
			PathFinder.findPath(self.movementQueueY[0], 0, 0, false, 0, legX, 0, 0, 0, legY, fromX);
			if (PathFinder.lastPathSent && PathFinder.lastPathEntries > 0) {
				pendingLocOpcode = opcode;
				pendingGround = false;
				pendingLocKey = key;
				pendingLocArgX = Camera.originX + argX;
				pendingLocArgY = Camera.originY + argY;
				pendingLocTileX = Camera.originX + tileX;
				pendingLocTileY = Camera.originY + tileY;
				pendingLegX = Camera.originX + legX;
				pendingLegY = Camera.originY + legY;
				pendingLegFromX = Camera.originX + fromX;
				pendingLegFromY = Camera.originY + fromY;
				pendingStopX = -1;
				pendingStopY = -1;
				pendingStops = 0;
				pendingLocTicks = 0;
				pendingLocAtTile = 0;
				pinPendingLocFlag();
				return;
			}
			// No walk went out (the tile is out of the client's reach): let the
			// server walk, as it did before.
			writeLocAction(opcode, key, argX, argY);
			return;
		}
		// Fallback when the server rule finds no tile: walk to the end of the old
		// path to the object (step 843).
		PathFinder.findPathToLoc(key, argY, argX, 0);
		final int destX = PathFinder.queueX[0];
		final int destY = PathFinder.queueY[0];
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println("FarLoc: sent " + PathFinder.lastPathSent + " entries " + PathFinder.lastPathEntries
				+ " dest " + (Camera.originX + destX) + "," + (Camera.originY + destY));
		}
		// The path end is the player's own tile when the object is already in reach.
		final boolean atDest = self != null && destX == (self.xFine >> 7) && destY == (self.yFine >> 7);
		// Step 865: arm the pending walk for any path the client could send. A path
		// over 25 corners is clamped by sendMovePacket; the stop-short recovery in
		// tickPendingLoc plans the next leg from where the server stops.
		if (!atDest && PathFinder.lastPathSent && PathFinder.lastPathEntries > 0) {
			pendingLocOpcode = opcode;
			pendingGround = false;
			pendingLocKey = key;
			pendingLocArgX = Camera.originX + argX;
			pendingLocArgY = Camera.originY + argY;
			pendingLocTileX = Camera.originX + destX;
			pendingLocTileY = Camera.originY + destY;
			pendingLegX = pendingLocTileX;
			pendingLegY = pendingLocTileY;
			pendingLegFromX = Camera.originX + (self == null ? 0 : self.movementQueueX[0]);
			pendingLegFromY = Camera.originY + (self == null ? 0 : self.movementQueueY[0]);
			pendingStopX = -1;
			pendingStopY = -1;
			pendingStops = 0;
			pendingLocTicks = 0;
			pendingLocAtTile = 0;
			return;
		}
		writeLocAction(opcode, key, argX, argY);
	}

	/** Puts a scenery action on the wire, with the same fields the click uses. */
	private static void writeLocAction(int opcode, long key, int argX, int argY) {
		int id = Integer.MAX_VALUE & (int) (key >>> 32);
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println("LocAct: op " + opcode + " loc " + (Camera.originX + argX) + "," + (Camera.originY + argY)
				+ " scene " + argX + "," + argY + " player " + (Camera.originX + (PlayerList.self == null ? -1 : PlayerList.self.movementQueueX[0]))
				+ "," + (Camera.originY + (PlayerList.self == null ? -1 : PlayerList.self.movementQueueY[0])));
		}
		if (opcode == 254) {
			Protocol.outboundBuffer.p1isaac(254);
			Protocol.outboundBuffer.ip2(argX + Camera.originX);
			Protocol.outboundBuffer.p2add(id);
			Protocol.outboundBuffer.p2(argY + Camera.originY);
		} else if (opcode == 247) {
			Protocol.outboundBuffer.p1isaac(247);
			Protocol.outboundBuffer.ip2(Camera.originY + argY);
			Protocol.outboundBuffer.ip2add(argX + Camera.originX);
			Protocol.outboundBuffer.p2(id);
		} else if (opcode == 194) {
			Protocol.outboundBuffer.p1isaac(194);
			Protocol.outboundBuffer.ip2add(argY + Camera.originY);
			Protocol.outboundBuffer.ip2(argX + Camera.originX);
			Protocol.outboundBuffer.p2(id);
		} else if (opcode == 84) {
			Protocol.outboundBuffer.p1isaac(84);
			Protocol.outboundBuffer.ip2add(id);
			Protocol.outboundBuffer.ip2add(argY + Camera.originY);
			Protocol.outboundBuffer.ip2(argX + Camera.originX);
		} else if (opcode == 170) {
			Protocol.outboundBuffer.p1isaac(170);
			Protocol.outboundBuffer.ip2add(id);
			Protocol.outboundBuffer.ip2add(argX + Camera.originX);
			Protocol.outboundBuffer.ip2add(argY + Camera.originY);
		}
	}

	/** Forgets a pending loc action or ground leg walk. */
	public static void clearPendingLoc() {
		pendingLocOpcode = 0;
		pendingGround = false;
		pendingLocTileX = -1;
		pendingLocTileY = -1;
		pendingLegX = -1;
		pendingLegY = -1;
		pendingLegFromX = -1;
		pendingLegFromY = -1;
		pendingStopX = -1;
		pendingStopY = -1;
		pendingStops = 0;
		pendingLocTicks = 0;
		pendingLocAtTile = 0;
	}

	/** Keeps the destination marker on the interaction tile while its walk runs. */
	public static void pinPendingLocFlag() {
		if (!pendingWalkActive() || pendingLocTileX < 0) {
			return;
		}
		// Step 851: the pending tile is a world tile; the flag is a scene tile.
		final int sceneX = pendingLocTileX - Camera.originX;
		final int sceneY = pendingLocTileY - Camera.originY;
		if (sceneX < 0 || sceneY < 0 || sceneX >= SceneGraph.SIZE || sceneY >= SceneGraph.SIZE) {
			return;
		}
		LoginManager.mapFlagX = sceneX;
		LoginManager.mapFlagY = sceneY;
	}

	/**
	 * Step 849: picks the tile of the next walk leg on the way to (toX,toY) and
	 * leaves it in {@link #legTile}. Returns false at the target tile.
	 *
	 * The server's SmartPathfinder A* estimates the distance to
	 * end.sceneX/end.sceneY - the destination relative to the destination's own
	 * 8-tile chunk - while the tiles it searches are relative to the player's
	 * chunk. The estimate is off by 8 tiles for each chunk between the player and
	 * the destination, and because a tile is only relaxed once, the first route
	 * found keeps the bend: a walk from (3297,3312) to the tile in front of the
	 * rock at (3303,3310) starts with a step north. The client cannot change the
	 * server's search, but it can walk in legs: a leg that ends inside the
	 * player's own chunk has an exact estimate, and one step over a chunk edge is
	 * a single adjacent move whatever the estimate says. The next leg is the last
	 * route tile in the player's chunk, or the first tile past the edge when the
	 * edge is one step away.
	 */
	/** True while an object click or a ground click is being walked to. */
	private static boolean pendingWalkActive() {
		return pendingLocOpcode != 0 || pendingGround;
	}

	/**
	 * Step 850: picks the tile of the next walk leg on the way to (toX,toY) and
	 * leaves it in {@link #legTile}. Returns false at the target tile.
	 *
	 * The server's walk A* estimates the distance to the destination relative to
	 * the destination's own chunk while it searches the player's chunk (step 849;
	 * {@link ServerWalk} runs the same search on the client). So a leg the server
	 * walks along the client's route without extra steps can cross a chunk edge;
	 * the leg is the longest one (up to 24 tiles) whose server route costs no more
	 * than the client route to the same tile. When even the first tile's route
	 * differs (different collision flags), the chunk rule from step 849 is kept.
	 * With run on the server moves two tiles a tick, so an intermediate leg of odd
	 * length is cut one tile shorter to end on an even, full-speed step.
	 *
	 * Step 851: a leg also stays inside the server's 25-tile reach measured the
	 * way the server measures it - straight-line distance, so a diagonal leg
	 * cannot be longer than 24 in a straight line - or the server would clamp the
	 * destination and stop short of the leg tile.
	 */
	private static boolean planLeg(int fromX, int fromY, int toX, int toY) {
		legTile[0] = toX;
		legTile[1] = toY;
		if (fromX == toX && fromY == toY) {
			return false;
		}
		if (!PathFinder.planPath(fromX, fromY, toX, toY) || PathFinder.plannedLength <= 0) {
			return true;
		}
		final int corners = PathFinder.plannedLength;
		if (PathFinder.plannedX[0] != toX || PathFinder.plannedY[0] != toY) {
			return true;
		}
		// plannedX/Y hold the corners, destination first and the corner next to the
		// player last: step each straight part one tile at a time, up to 24 tiles.
		int count = 0;
		int cx = fromX;
		int cy = fromY;
		for (int i = corners - 1; i >= 0 && count < 24; i--) {
			final int tx = PathFinder.plannedX[i];
			final int ty = PathFinder.plannedY[i];
			while ((cx != tx || cy != ty) && count < 24) {
				cx += Integer.compare(tx, cx);
				cy += Integer.compare(ty, cy);
				count++;
				legRouteX[count] = cx;
				legRouteY[count] = cy;
			}
		}
		final boolean arrived = cx == toX && cy == toY;
		final int maxSteps = count;
		int px = fromX;
		int py = fromY;
		int cost = 0;
		int leg = 0;
		for (int d = 1; d <= maxSteps; d++) {
			final int tx = legRouteX[d];
			final int ty = legRouteY[d];
			cost += tx != px && ty != py ? 2 : 1;
			px = tx;
			py = ty;
			final int serverCost = ServerWalk.routeCost(fromX, fromY, tx, ty);
			final int ddx = tx - fromX;
			final int ddy = ty - fromY;
			legOk[d] = serverCost >= 0 && serverCost <= cost && ddx * ddx + ddy * ddy <= 25 * 25;
			if (legOk[d]) {
				leg = d;
			}
		}
		if (leg == 0) {
			// No length matched (the server's collision flags disagree with the
			// client's): keep the chunk rule, a leg ending inside the player's chunk
			// or one step over its edge.
			final int chunkX = fromX >> 3;
			final int chunkY = fromY >> 3;
			int cross = 0;
			for (int d = 1; d <= maxSteps; d++) {
				if ((legRouteX[d] >> 3) != chunkX || (legRouteY[d] >> 3) != chunkY) {
					cross = d;
					break;
				}
			}
			leg = cross > 1 ? cross - 1 : (cross == 1 ? 1 : maxSteps);
		} else if (leg < maxSteps || !arrived) {
			// An intermediate leg of odd length would end on a one-tile run step.
			if ((leg & 1) == 1 && leg > 1 && legOk[leg - 1]) {
				leg--;
			}
		}
		legTile[0] = legRouteX[leg];
		legTile[1] = legRouteY[leg];
		return true;
	}

	/**
	 * Step 850: walks a ground click in legs when the route crosses a chunk edge
	 * further than one tile, so the server's chunk-biased walk estimate cannot
	 * bend it (the same reason {@link #locAction} walks an object click in legs,
	 * step 849). The legs follow the client's own planned route; a leg that the
	 * server's route matches is allowed to cross chunk edges, so a walk over open
	 * ground is one message. Returns true when the click was taken over and the
	 * first leg is on the wire; false lets the caller send its usual single walk.
	 */
	public static boolean startLegWalk(int tileX, int tileY) {
		final Player self = PlayerList.self;
		if (self == null || client.gameState != 30) {
			return false;
		}
		final int fromX = self.movementQueueX[0];
		final int fromY = self.movementQueueY[0];
		final int distance = Math.max(Math.abs(tileX - fromX), Math.abs(tileY - fromY));
		if (distance <= 1 || distance > 24) {
			return false;
		}
		if ((fromX >> 3) == (tileX >> 3) && (fromY >> 3) == (tileY >> 3)) {
			return false;
		}
		if (!PathFinder.planPath(fromX, fromY, tileX, tileY)) {
			return false;
		}
		final int destX = PathFinder.plannedX[0];
		final int destY = PathFinder.plannedY[0];
		if (destX == fromX && destY == fromY) {
			return false;
		}
		if (!planLeg(fromX, fromY, destX, destY)) {
			return false;
		}
		final int legX = legTile[0];
		final int legY = legTile[1];
		if (legX == destX && legY == destY) {
			// The server walks the whole route as planned: one ordinary message.
			return false;
		}
		PathFinder.findPath(self.movementQueueY[0], 0, 0, true, 0, legX, 0, 0, 0, legY, self.movementQueueX[0]);
		if (!PathFinder.lastPathSent || PathFinder.lastPathEntries <= 0 || PathFinder.lastPathEntries > 25) {
			return false;
		}
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println("GroundLeg: start " + fromX + "," + fromY + " -> leg " + legX + "," + legY + " dest " + destX + "," + destY);
		}
		pendingLocOpcode = 0;
		pendingLocKey = 0L;
		pendingLocArgX = 0;
		pendingLocArgY = 0;
		pendingGround = true;
		pendingLocTileX = Camera.originX + destX;
		pendingLocTileY = Camera.originY + destY;
		pendingLegX = Camera.originX + legX;
		pendingLegY = Camera.originY + legY;
		pendingLegFromX = Camera.originX + fromX;
		pendingLegFromY = Camera.originY + fromY;
		pendingStopX = -1;
		pendingStopY = -1;
		pendingStops = 0;
		pendingLocTicks = 0;
		pendingLocAtTile = 0;
		pinPendingLocFlag();
		return true;
	}

	/** Called once per game tick from the client loop, in game only. */
	public static void tickPendingLoc() {
		if (!pendingWalkActive()) {
			return;
		}
		final Player self = PlayerList.self;
		if (self == null || client.gameState != 30) {
			clearPendingLoc();
			return;
		}
		if (++pendingLocTicks > PENDING_LOC_TIMEOUT) {
			clearPendingLoc();
			return;
		}
		final int serverX = self.movementQueueX[0];
		final int serverY = self.movementQueueY[0];
		// Step 851: the pending tiles are world tiles. The scene recentres by four
		// chunks (32 tiles) as the player walks, so a stored scene tile pointed 32
		// tiles further north after a rebuild and the walk kept going that way.
		final int serverWX = Camera.originX + serverX;
		final int serverWY = Camera.originY + serverY;
		if (pendingLegX == pendingLocTileX && pendingLegY == pendingLocTileY) {
			// On the last tile: a ground walk has arrived; an object action waits one
			// tick for the server to finish the walk and then goes out.
			if (serverWX == pendingLocTileX && serverWY == pendingLocTileY) {
				if (pendingGround) {
					clearPendingLoc();
					return;
				}
				if (++pendingLocAtTile >= 2) {
					writeLocAction(pendingLocOpcode, pendingLocKey,
						pendingLocArgX - Camera.originX, pendingLocArgY - Camera.originY);
					clearPendingLoc();
				}
				return;
			}
			pendingLocAtTile = 0;
		} else if (serverWX == pendingLegX && serverWY == pendingLegY) {
			// tickPendingLeg usually starts the next leg per frame; this is the fallback.
			sendNextLeg(self, serverX, serverY);
			return;
		}
		pendingLocAtTile = 0;
		// The server stopped on a tile other than the leg tile (its own route ended
		// short of it): plan again from where the player really is. A click that
		// has just gone out must not be dropped before the server's first move
		// arrives: until then the player stands on the tile the leg was sent from
		// and movementQueueSize is 0, so the check waits two ticks and skips a
		// player still on that tile until eight ticks have passed (step 850: that
		// race cancelled nearly every out-of-reach click after the walk started).
		final boolean awayFromLegStart = serverWX != pendingLegFromX || serverWY != pendingLegFromY;
		if (pendingLocTicks >= 2 && (awayFromLegStart || pendingLocTicks >= 8)
				&& self.movementQueueSize == 0 && serverX == (self.xFine >> 7) && serverY == (self.yFine >> 7)) {
			planLeg(serverX, serverY, pendingLocTileX - Camera.originX, pendingLocTileY - Camera.originY);
			final int legWX = Camera.originX + legTile[0];
			final int legWY = Camera.originY + legTile[1];
			if (legWX == serverWX && legWY == serverWY) {
				// Already on the destination tile: let the arrival branch finish.
				pendingLegX = pendingLocTileX;
				pendingLegY = pendingLocTileY;
				return;
			}
			// Step 851: the next leg is still the tile the server stopped short of,
			// so send it again from where the server is. (Step 850 cleared the whole
			// click here when the planned tile matched the pending leg, which is
			// exactly the case of a server that stopped one packet short: the
			// player just stopped and an object was never used.) Only a server that
			// stops on the same tile three times in a row ends the click.
			if (legWX == pendingLegX && legWY == pendingLegY && serverWX == pendingStopX && serverWY == pendingStopY) {
				if (++pendingStops >= 3) {
					clearPendingLoc();
					return;
				}
			} else {
				pendingStopX = serverWX;
				pendingStopY = serverWY;
				pendingStops = 1;
			}
			sendNextLeg(self, serverX, serverY);
		}
	}

	/**
	 * Step 849: walks the next leg the moment the server has moved the player onto
	 * the leg tile. Called every frame from the client loop. The server's tile is
	 * the head of the client's movement queue, so this goes out a whole tick
	 * earlier than a per-tick check would, and the next leg's walk replaces the
	 * finished one without the player standing between the legs.
	 */
	public static void tickPendingLeg() {
		if (!pendingWalkActive()) {
			return;
		}
		final Player self = PlayerList.self;
		if (self == null || client.gameState != 30) {
			return;
		}
		if (pendingLegX == pendingLocTileX && pendingLegY == pendingLocTileY) {
			return;
		}
		if (Camera.originX + self.movementQueueX[0] == pendingLegX
				&& Camera.originY + self.movementQueueY[0] == pendingLegY) {
			sendNextLeg(self, self.movementQueueX[0], self.movementQueueY[0]);
		}
	}

	/** Plans and sends the next walk leg from the player's current tile. */
	private static void sendNextLeg(Player self, int fromX, int fromY) {
		final int destSceneX = pendingLocTileX - Camera.originX;
		final int destSceneY = pendingLocTileY - Camera.originY;
		planLeg(fromX, fromY, destSceneX, destSceneY);
		final int legSceneX = legTile[0];
		final int legSceneY = legTile[1];
		pendingLegX = Camera.originX + legSceneX;
		pendingLegY = Camera.originY + legSceneY;
		pendingLegFromX = Camera.originX + fromX;
		pendingLegFromY = Camera.originY + fromY;
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println((pendingGround ? "GroundLeg: from " : "LocLeg: from ") + pendingLegFromX + "," + pendingLegFromY
				+ " -> leg " + pendingLegX + "," + pendingLegY + " dest " + pendingLocTileX + "," + pendingLocTileY);
		}
		PathFinder.findPath(self.movementQueueY[0], 0, 0, false, 0, legSceneX, 0, 0, 0, legSceneY, fromX);
		if (!PathFinder.lastPathSent || PathFinder.lastPathEntries <= 0 || PathFinder.lastPathEntries > 25) {
			// That leg did not go out: try the rest of the walk in one go.
			pendingLegX = pendingLocTileX;
			pendingLegY = pendingLocTileY;
			PathFinder.findPath(self.movementQueueY[0], 0, 0, false, 0, destSceneX, 0, 0, 0, destSceneY, fromX);
			if (!PathFinder.lastPathSent || PathFinder.lastPathEntries <= 0 || PathFinder.lastPathEntries > 25) {
				clearPendingLoc();
				return;
			}
		}
		pendingLocTicks = 0;
		pendingLocAtTile = 0;
		pinPendingLocFlag();
	}

	/** Scratch space for {@link SceneGraph#pickGroundTile}; one click at a time. */
	private static final int[] pickedTile = new int[2];

	/**
	 * 9Lite: walk to the ground under a click in the game view.
	 *
	 * <p>{@code screenX}/{@code screenY} are the click in canvas coordinates. They
	 * are turned into a tile right here, by {@link SceneGraph#pickGroundTile}, and
	 * the walk is sent at once - it no longer waits for a render pass, because in
	 * HD the software tile loop that used to resolve the click is not what draws
	 * the scene, so a click left to it walked nowhere at all (and the menu row it
	 * came from carries the projection's own idea of the point - a pixel offset in
	 * SD, GL frustum units in HD - never a tile).</p>
	 */
	/** The canvas pixel the client's own projection puts a tile's centre at, for
	 * the debug line: "off" when that projection rejects the tile. */
	private static String projected(int tileX, int tileY) {
		int[] projected = LiteProjection.project((tileX << 7) + 64, (tileY << 7) + 64, 0);
		return projected == null ? "off" : projected[0] + "," + projected[1];
	}

	public static void setWalkAtScreenPoint(@OriginalArg(0) int plane, @OriginalArg(1) int screenX, @OriginalArg(2) int screenY) {
		walkPending = true;
		walkDestPlane = plane;
		clickTileX = -1;
		clickTileY = -1;
		if (!SceneGraph.pickGroundTile(screenX, screenY, plane, pickedTile)) {
			return;
		}
		final int tileX = pickedTile[0];
		final int tileY = pickedTile[1];
		walkDestTileX = tileX;
		walkDestTileY = tileY;
		if (Boolean.getBoolean("9lite.debugWalk")) {
			System.out.println("Walk: click " + screenX + "," + screenY + " -> scene " + tileX + "," + tileY
				+ " from " + PlayerList.self.movementQueueX[0] + "," + PlayerList.self.movementQueueY[0]
				+ " yaw " + Camera.cameraYaw + " pitch " + Camera.cameraPitch
				+ " view " + Camera.viewportWidth + "x" + Camera.viewportHeight
				+ (GlRenderer.enabled ? " hd" : " sd")
				+ " proj " + projected(tileX, tileY));
		}
		if (PlayerList.self == null || plane != Player.plane || client.gameState != 30) {
			return;
		}
		// The same destination is only asked for again once the player has moved, so
		// a click on a blocked tile cannot flood the server.
		final int selfX = PlayerList.self.movementQueueX[0];
		final int selfY = PlayerList.self.movementQueueY[0];
		if (tileX == autoWalkTileX && tileY == autoWalkTileY && selfX == autoWalkFromX && selfY == autoWalkFromY) {
			return;
		}
		autoWalkTileX = tileX;
		autoWalkTileY = tileY;
		autoWalkFromX = selfX;
		autoWalkFromY = selfY;
		Cross.milliseconds = 0;
		Cross.type = 1;
		Cross.x = Mouse.clickX;
		Cross.y = Mouse.clickY;
		clearPendingLoc();
		if (!FarWalk.onWalkClick(tileX, tileY) && !startLegWalk(tileX, tileY)) {
			PathFinder.findPath(selfY, 0, 0, true, 0, tileX, 0, 0, 0, tileY, selfX);
		}
	}

	/**
	 * 9Lite: resolve a ground click to a tile without walking, for the menu rows that
	 * need one - "Face here" (36) and use-item-on-ground (11). Their callers send the
	 * packet themselves from {@code Protocol}, which reads {@link #clickTileX}.
	 */
	public static void setClickTileFromScreen(@OriginalArg(0) int plane, @OriginalArg(1) int screenX, @OriginalArg(2) int screenY) {
		walkPending = true;
		walkDestPlane = plane;
		clickTileX = -1;
		clickTileY = -1;
		if (SceneGraph.pickGroundTile(screenX, screenY, plane, pickedTile)) {
			clickTileX = pickedTile[0];
			clickTileY = pickedTile[1];
			walkDestTileX = clickTileX;
			walkDestTileY = clickTileY;
		}
	}

	@OriginalMember(owner = "client!il", name = "a", descriptor = "(III)V")
	public static void setWalkDestination(@OriginalArg(0) int plane, @OriginalArg(1) int tileX, @OriginalArg(2) int tileY) {
		walkPending = true;
		walkDestPlane = plane;
		walkDestTileX = tileX;
		walkDestTileY = tileY;
		clickTileX = -1;
		clickTileY = -1;
		// 9Lite: these callers all pass a real tile (minimap click, WASD), so they are
		// walked here.
		// 9Lite: nothing consumed walkPending - SceneGraph only drew the
		// destination flag and cleared it at the end of the frame - so a minimap
		// click, a "Walk here" menu action and the WASD keys stored a tile and the
		// player never moved. Walk it here, the way a ground click does (moveType
		// 0, closest reachable tile when the target cannot be reached).
		// The same destination is only asked for again once the player has moved,
		// so a held key or a click on a blocked tile cannot flood the server.
		if (PlayerList.self == null || plane != Player.plane || client.gameState != 30) {
			return;
		}
		int selfX = PlayerList.self.movementQueueX[0];
		int selfY = PlayerList.self.movementQueueY[0];
		if (tileX == autoWalkTileX && tileY == autoWalkTileY && selfX == autoWalkFromX && selfY == autoWalkFromY) {
			return;
		}
		autoWalkTileX = tileX;
		autoWalkTileY = tileY;
		autoWalkFromX = selfX;
		autoWalkFromY = selfY;
		clearPendingLoc();
		if (!FarWalk.onWalkClick(tileX, tileY) && !startLegWalk(tileX, tileY)) {
			PathFinder.findPath(selfY, 0, 0, true, 0, tileX, 0, 0, 0, tileY, selfX);
		}
	}

	@OriginalMember(owner = "client!wi", name = "c", descriptor = "(II)Z")
	public static boolean isComponentOptionAction(@OriginalArg(0) int index) {
		if (index < 0) {
			return false;
		}
		@Pc(12) int action = actions[index];
		if (action >= 2000) {
			action -= 2000;
		}
		return action == 1003;
	}

	/**
	 * 9Lite: whether entry {@code index} belongs to an interface component rather
	 * than to the world - the component's own options (1003), an inventory item's
	 * options inside an interface (9, and 25/23/48/13 for the item actions) like
	 * "Deposit-All" in a deposit box or "Sell" in a shop. The client will not run
	 * one of these on a left click by itself: it turns the click into the
	 * right-click menu instead (always, in one-button mouse mode). That is the menu
	 * the swapper has to leave alone - reordering these rows under the cursor made
	 * the deposit box's entries look like they were rotating, and the option it had
	 * been asked to left-click could never run - so it stays in the game's own order
	 * and {@link #leftClickIndex} runs the wanted row from the click path instead.
	 */
	public static boolean isInterfaceOption(@OriginalArg(0) int index) {
		if (index < 0 || index >= size) {
			return false;
		}
		@Pc(12) int action = actions[index];
		if (action >= 2000) {
			action -= 2000;
		}
		return action == 1003 || action == UNKNOWN_9 || action == OBJ_IN_COMPONENT_ACTION_1
			|| action == OBJ_OPERATE_ACTION || action == UNKNOWN_48 || action == UNKNOWN_13;
	}

	@OriginalMember(owner = "client!ud", name = "a", descriptor = "(ILclient!be;)Z")
	public static boolean handleSpecialButtonAction(@OriginalArg(1) Component component) {
		if (component.clientCode == 205) {
			Protocol.logoutOnDisconnectTimer = 250;
			return true;
		} else {
			return false;
		}
	}

	@OriginalMember(owner = "client!ec", name = "a", descriptor = "(B)V")
	public static void cancelTargeting() {
		if (!isTargeting) {
			return;
		}
		@Pc(19) Component component = InterfaceList.getComponent(targetInterfaceId, targetChildId);
		if (component != null && component.onUseWith != null) {
			@Pc(29) HookRequest hookRequest = new HookRequest();
			hookRequest.arguments = component.onUseWith;
			hookRequest.source = component;
			ScriptRunner.run(hookRequest);
		}
		isTargeting = false;
		defaultCursorId = -1;
		InterfaceList.redraw(component);
	}

	@OriginalMember(owner = "client!ub", name = "b", descriptor = "(IIIIIII)V")
	public static void startTargeting(@OriginalArg(0) int interfaceId, @OriginalArg(1) int childId, @OriginalArg(2) int mask, @OriginalArg(3) int paramId, @OriginalArg(4) int cursorId, @OriginalArg(6) int defaultCursor) {
		@Pc(8) Component component = InterfaceList.getComponent(interfaceId, childId);
		if (component != null && component.onUse != null) {
			@Pc(19) HookRequest hookRequest = new HookRequest();
			hookRequest.source = component;
			hookRequest.arguments = component.onUse;
			ScriptRunner.run(hookRequest);
		}
		targetChildId = childId;
		targetParamId = paramId;
		targetInterfaceId = interfaceId;
		targetMask = mask;
		isTargeting = true;
		targetCursorId = cursorId;
		defaultCursorId = defaultCursor;
		InterfaceList.redraw(component);
	}

	@OriginalMember(owner = "client!dm", name = "a", descriptor = "(Lclient!be;III)V")
	public static void renderTooltip(@OriginalArg(0) Component component, @OriginalArg(2) int y, @OriginalArg(3) int x) {
		if (size < 2 && itemTargetMode == 0 && !isTargeting) {
			return;
		}
		@Pc(24) JagString tooltipText = getTooltipText();
		if (component == null) {
			@Pc(40) int wavyWidth = Fonts.b12Full.renderWavyText(tooltipText, x + 4, y - -15, client.aRandom1, gregorianDateSeed);
			InterfaceList.redrawScreen(x + 4, Fonts.b12Full.getStringWidth(tooltipText) + wavyWidth, y, 15);
			// 9Lite: the band that line occupies, so the overlay panels stack below it.
			hoverTextHeight = 15;
			hoverTextDrawnAt = System.currentTimeMillis();
			return;
		}
		@Pc(59) Font font = component.getFont(Sprites.nameIcons);
		if (font == null) {
			font = Fonts.b12Full;
		}
		font.renderWavyTextAligned(tooltipText, x, y, component.width, component.height, component.color, component.shadowColor, component.halign, component.valign, client.aRandom1, gregorianDateSeed, tooltipBounds);
		InterfaceList.redrawScreen(tooltipBounds[0], tooltipBounds[2], tooltipBounds[1], tooltipBounds[3]);
	}

	/**
	 * 9Lite: the row a plain left click runs. Shift-click runs the menu's Drop row
	 * ({@link #shiftClickIndex}); otherwise this is the row the menu swapper named
	 * for the left click, falling back to the top row.
	 */
	public static int leftClickIndex() {
		if (Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && size > 2) {
			final int shifted = LiteHooks.shiftClickMenuEntry();
			if (shifted >= 0 && shifted < size) {
				return shifted;
			}
		}
		if (Cheat.shiftClick && Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && size > 2) {
			return shiftClickIndex();
		}
		final int swapped = LiteHooks.leftClickMenuEntry();
		return swapped >= 0 && swapped < size ? swapped : size - 1;
	}

	/**
	 * 9Lite: the row a shift click runs - RuneLite's shift-drop, which is the menu's
	 * own Drop, wherever it sits.
	 *
	 * <p>The row is found by its option text, and only among the game's own rows
	 * (an action under 1000; Examine and the entries this client appends are above
	 * that). A menu with no Drop at all keeps the second row from the top, which is
	 * all the rule used to be: on an item whose only options are Use and Drop that
	 * second row is Drop and a shift click dropped it, but food lists Eat, Use,
	 * Drop, so a shift click ran Use - the item went on the cursor instead of the
	 * floor. Nothing else about the row changes: the click runs it exactly as the
	 * game would, so the drop packet and its cursor are the item's own.</p>
	 */
	public static int shiftClickIndex() {
		if (size < 2) {
			return size - 1;
		}
		for (int i = size - 1; i >= 0; i--) {
			if (actions[i] < 1000 && ops[i] != null && ops[i].equalsIgnoreCase(LocalizedText.DROP)) {
				return i;
			}
		}
		return size - 2;
	}

	/**
	 * 9Lite: whether a left click opens this menu instead of running a row. An
	 * inventory option on top is the client's own reason for opening it, but a row
	 * the menu swapper assigned to the left click is run directly instead - that is
	 * what keeps "Deposit-All" to a single click and leaves the menu, in the game's
	 * own order, to the right click.
	 */
	public static boolean leftClickOpensMenu() {
		int swapped = LiteHooks.leftClickMenuEntry();
		if (Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && size > 2) {
			final int shifted = LiteHooks.shiftClickMenuEntry();
			if (shifted >= 0 && shifted < size) {
				swapped = shifted;
			}
		}
		if (Boolean.getBoolean("9lite.debugClick")) {
			// Why a left click opened the menu instead of running a row.
			System.out.println("Click: left menu row=" + swapped + " size=" + size + " mouseButtons=" + VarpDomain.mouseButtons);
			for (int i = size - 1; i >= 0; i--) {
				System.out.println("Click:   [" + i + "] " + ops[i] + " action=" + actions[i]);
			}
		}
		if (swapped >= 0 && swapped < size) {
			return false;
		}
		return VarpDomain.mouseButtons == 1 && size > 2 || isComponentOptionAction(size - 1);
	}

	@OriginalMember(owner = "client!ej", name = "h", descriptor = "(I)V")
	public static void processClick() {
		if (clickProcessingState == 2) {
			if (ScriptRunner.interfaceMouseX == Mouse.lastHandledClickX && ScriptRunner.interfaceMouseY == Mouse.lastHandledClickY) {
				clickProcessingState = 0;
				// 9Lite: which row a left click runs (see leftClickIndex).
				doAction(leftClickIndex(), false);
			}
		} else if (ScriptRunner.interfaceMouseX == Mouse.clickX && ScriptRunner.interfaceMouseY == Mouse.clickY) {
			clickProcessingState = 0;
			doAction(leftClickIndex(), false);
		} else {
			Mouse.lastHandledClickY = Mouse.clickY;
			clickProcessingState = 2;
			Mouse.lastHandledClickX = Mouse.clickX;
		}
	}

	@OriginalMember(owner = "client!aa", name = "a", descriptor = "(IZI)V")
	public static void sendComponentClickPacket(@OriginalArg(0) int slot, @OriginalArg(2) int componentId) {
		if (Boolean.getBoolean("9lite.debugClick")) {
			// The other half of -D9lite.debugClick: a click that reached the point of
			// telling the server about a component.
			System.out.println("Click: component " + componentId + " slot " + slot + " -> proto 132");
		}
		Protocol.outboundBuffer.p1isaac(132);
		Protocol.outboundBuffer.imp4(componentId);
		Protocol.outboundBuffer.ip2(slot);
	}

	@OriginalMember(owner = "client!lf", name = "b", descriptor = "(I)V")
	public static void drawA() {
		@Pc(3) int menuY = InterfaceList.menuY;
		@Pc(9) int menuWidth = InterfaceList.menuWidth;
		@Pc(11) int menuX = InterfaceList.menuX;
		@Pc(15) int menuHeight = InterfaceList.menuHeight;
		if (GlRenderer.enabled) {
			GlRaster.fillRect(menuX, menuY, menuWidth, menuHeight, 6116423);
			GlRaster.fillRect(menuX + 1, menuY + 1, menuWidth - 2, 16, 0);
			GlRaster.drawRect(menuX + 1, menuY + 18, menuWidth - 2, menuHeight + -19, 0);
		} else {
			SoftwareRaster.fillRect(menuX, menuY, menuWidth, menuHeight, 6116423);
			SoftwareRaster.fillRect(menuX + 1, menuY + 1, menuWidth - 2, 16, 0);
			SoftwareRaster.drawRect(menuX + 1, menuY + 18, menuWidth - 2, menuHeight + -19, 0);
		}
		Fonts.b12Full.renderLeft(LocalizedText.CHOOSE_OPTION, menuX + 3, menuY + 14, 6116423, -1);
		@Pc(96) int mouseY = Mouse.lastMouseY;
		@Pc(98) int mouseX = Mouse.lastMouseX;
		for (@Pc(107) int i = 0; i < size; i++) {
			@Pc(127) int entryY = (size - i - 1) * 15 + menuY + 31;
			@Pc(129) int color = 16777215; //WHITE
			if (menuX < mouseX && mouseX < menuX + menuWidth && entryY - 13 < mouseY && mouseY < entryY + 3) {
				color = 16776960; //YELLOW
			}
			Fonts.b12Full.renderLeft(getOp(i), menuX + 3, entryY, color, 0);
		}
		InterfaceList.forceRedrawScreen(InterfaceList.menuX, InterfaceList.menuY, InterfaceList.menuHeight, InterfaceList.menuWidth);
	}

	@OriginalMember(owner = "client!ij", name = "a", descriptor = "(B)V")
	public static void drawB() {
		@Pc(3) int menuX = InterfaceList.menuX;
		@Pc(9) int menuY = InterfaceList.menuY;
		@Pc(11) int menuHeight = InterfaceList.menuHeight;
		@Pc(13) int menuWidth = InterfaceList.menuWidth;
		if (LoginManager.menuHeaderFillSprite == null || LoginManager.menuHeaderEdgeSprite == null) {
			if (client.js5Archive8.isFileReady(LoginManager.menuHeaderFillSpriteId) && client.js5Archive8.isFileReady(LoginManager.menuHeaderEdgeSpriteId)) {
				LoginManager.menuHeaderFillSprite = SoftwareSprite.loadSoftwareAlphaSprite(client.js5Archive8, LoginManager.menuHeaderFillSpriteId);
				LoginManager.menuHeaderEdgeSprite = SoftwareSprite.loadSoftwareAlphaSprite(client.js5Archive8, LoginManager.menuHeaderEdgeSpriteId);
				if (GlRenderer.enabled) {
					if (LoginManager.menuHeaderFillSprite instanceof SoftwareAlphaSprite) {
						LoginManager.menuHeaderFillSprite = new GlAlphaSprite((SoftwareSprite) LoginManager.menuHeaderFillSprite);
					} else {
						LoginManager.menuHeaderFillSprite = new GlSprite((SoftwareSprite) LoginManager.menuHeaderFillSprite);
					}
					if (LoginManager.menuHeaderEdgeSprite instanceof SoftwareAlphaSprite) {
						LoginManager.menuHeaderEdgeSprite = new GlAlphaSprite((SoftwareSprite) LoginManager.menuHeaderEdgeSprite);
					} else {
						LoginManager.menuHeaderEdgeSprite = new GlSprite((SoftwareSprite) LoginManager.menuHeaderEdgeSprite);
					}
				}
			} else if (GlRenderer.enabled) {
				GlRaster.fillRectAlpha(menuX, menuY, menuWidth, 20, LoginManager.menuFillColor, 256 - LoginManager.menuFillTransparency);
			} else {
				SoftwareRaster.fillRectAlpha(menuX, menuY, menuWidth, 20, LoginManager.menuFillColor, 256 - LoginManager.menuFillTransparency);
			}
		}
		@Pc(112) int mouseX;
		@Pc(114) int mouseY;
		if (LoginManager.menuHeaderFillSprite != null && LoginManager.menuHeaderEdgeSprite != null) {
			mouseX = menuWidth / LoginManager.menuHeaderFillSprite.width;
			for (mouseY = 0; mouseY < mouseX; mouseY++) {
				LoginManager.menuHeaderFillSprite.render(mouseY * LoginManager.menuHeaderFillSprite.width + menuX, menuY);
			}
			LoginManager.menuHeaderEdgeSprite.render(menuX, menuY);
			LoginManager.menuHeaderEdgeSprite.renderHorizontalFlip(menuX + menuWidth - LoginManager.menuHeaderEdgeSprite.width, menuY);
		}
		Fonts.b12Full.renderLeft(LocalizedText.CHOOSE_OPTION, menuX + 3, menuY + 14, LoginManager.menuTextColor, -1);
		if (GlRenderer.enabled) {
			GlRaster.fillRectAlpha(menuX, menuY + 20, menuWidth, menuHeight - 20, LoginManager.menuFillColor, 256 - LoginManager.menuFillTransparency);
		} else {
			SoftwareRaster.fillRectAlpha(menuX, menuY + 20, menuWidth, menuHeight - 20, LoginManager.menuFillColor, 256 - LoginManager.menuFillTransparency);
		}
		mouseY = Mouse.lastMouseY;
		mouseX = Mouse.lastMouseX;
		@Pc(203) int i;
		@Pc(219) int entryY;
		for (i = 0; i < size; i++) {
			entryY = (size - i - 1) * 15 + menuY + 35;
			if (menuX < mouseX && mouseX < menuX + menuWidth && mouseY > entryY - 13 && mouseY < entryY + 3) {
				if (GlRenderer.enabled) {
					GlRaster.fillRectAlpha(menuX, entryY - 13, menuWidth, 16, LoginManager.menuHighlightColor, 256 - LoginManager.menuHighlightTransparency);
				} else {
					SoftwareRaster.fillRectAlpha(menuX, entryY - 13, menuWidth, 16, LoginManager.menuHighlightColor, 256 - LoginManager.menuHighlightTransparency);
				}
			}
		}
		if ((LoginManager.menuBottomFillSprite == null || LoginManager.menuSideFillSprite == null || LoginManager.menuBottomEdgeSprite == null) && client.js5Archive8.isFileReady(LoginManager.menuBottomFillSpriteId) && client.js5Archive8.isFileReady(LoginManager.menuSideFillSpriteId) && client.js5Archive8.isFileReady(LoginManager.menuBottomEdgeSpriteId)) {
			LoginManager.menuBottomFillSprite = SoftwareSprite.loadSoftwareAlphaSprite(client.js5Archive8, LoginManager.menuBottomFillSpriteId);
			LoginManager.menuSideFillSprite = SoftwareSprite.loadSoftwareAlphaSprite(client.js5Archive8, LoginManager.menuSideFillSpriteId);
			LoginManager.menuBottomEdgeSprite = SoftwareSprite.loadSoftwareAlphaSprite(client.js5Archive8, LoginManager.menuBottomEdgeSpriteId);
			if (GlRenderer.enabled) {
				if (LoginManager.menuBottomFillSprite instanceof SoftwareAlphaSprite) {
					LoginManager.menuBottomFillSprite = new GlAlphaSprite((SoftwareSprite) LoginManager.menuBottomFillSprite);
				} else {
					LoginManager.menuBottomFillSprite = new GlSprite((SoftwareSprite) LoginManager.menuBottomFillSprite);
				}
				if (LoginManager.menuSideFillSprite instanceof SoftwareAlphaSprite) {
					LoginManager.menuSideFillSprite = new GlAlphaSprite((SoftwareSprite) LoginManager.menuSideFillSprite);
				} else {
					LoginManager.menuSideFillSprite = new GlSprite((SoftwareSprite) LoginManager.menuSideFillSprite);
				}
				if (LoginManager.menuBottomEdgeSprite instanceof SoftwareAlphaSprite) {
					LoginManager.menuBottomEdgeSprite = new GlAlphaSprite((SoftwareSprite) LoginManager.menuBottomEdgeSprite);
				} else {
					LoginManager.menuBottomEdgeSprite = new GlSprite((SoftwareSprite) LoginManager.menuBottomEdgeSprite);
				}
			}
		}
		@Pc(418) int textColor;
		if (LoginManager.menuBottomFillSprite != null && LoginManager.menuSideFillSprite != null && LoginManager.menuBottomEdgeSprite != null) {
			i = menuWidth / LoginManager.menuBottomFillSprite.width;
			for (entryY = 0; entryY < i; entryY++) {
				LoginManager.menuBottomFillSprite.render(menuX + LoginManager.menuBottomFillSprite.width * entryY, menuHeight + menuY + -LoginManager.menuBottomFillSprite.height);
			}
			entryY = (menuHeight - 20) / LoginManager.menuSideFillSprite.height;
			for (textColor = 0; textColor < entryY; textColor++) {
				LoginManager.menuSideFillSprite.render(menuX, menuY + textColor * LoginManager.menuSideFillSprite.height + 20);
				LoginManager.menuSideFillSprite.renderHorizontalFlip(menuX + menuWidth - LoginManager.menuSideFillSprite.width, menuY + 20 + textColor * LoginManager.menuSideFillSprite.height);
			}
			LoginManager.menuBottomEdgeSprite.render(menuX, menuHeight + menuY - LoginManager.menuBottomEdgeSprite.height);
			LoginManager.menuBottomEdgeSprite.renderHorizontalFlip(menuX + menuWidth - LoginManager.menuBottomEdgeSprite.width, menuY - -menuHeight + -LoginManager.menuBottomEdgeSprite.height);
		}
		for (i = 0; i < size; i++) {
			entryY = (size - i - 1) * 15 + menuY + 35;
			textColor = LoginManager.menuTextColor;
			if (menuX < mouseX && menuWidth + menuX > mouseX && entryY - 13 < mouseY && mouseY < entryY + 3) {
				textColor = LoginManager.menuHighlightTextColor;
			}
			Fonts.b12Full.renderLeft(getOp(i), menuX + 3, entryY, textColor, 0);
		}
		InterfaceList.forceRedrawScreen(InterfaceList.menuX, InterfaceList.menuY, InterfaceList.menuHeight, InterfaceList.menuWidth);
	}
}
