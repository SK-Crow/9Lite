package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;


public class InterfaceList {
	/** Last component printed by the hover half of -D9lite.debugClick, so it logs once per component. */
	static String lastHoverDebug;
	/** State of the -D9lite.debugOpenInterface scanner: when it last opened one, and where it is. */
	static long lastDebugOpen;
	static int[] debugOpenIds;
	static int debugOpenPosition;

	/**
	 * Opens candidate interfaces one at a time into a tab slot, so the one that draws the panel you
	 * are looking for can be found by picture instead of guessed from the cache.
	 * <p>
	 * `-D9lite.debugOpenInterface=A-B` (or a single id) walks the range, one every 250 ms,
	 * logging "DebugOpen: id" as it goes; `-D9lite.debugOpenParent` sets the slot, defaulting to
	 * the fixed frame's tab pane (744:129). Debug only: nothing runs without the property.
	 */
	public static void debugOpenTick(@OriginalArg(0) String spec) {
		if (debugOpenIds == null) {
			@Pc(-1) int dash = spec.indexOf('-');
			@Pc(-1) int low;
			@Pc(-1) int high;
			if (dash > 0) {
				low = Integer.parseInt(spec.substring(0, dash).trim());
				high = Integer.parseInt(spec.substring(dash + 1).trim());
			} else {
				low = high = Integer.parseInt(spec.trim());
			}
			@Pc(-1) int[] ids = new int[Math.max(0, high - low + 1)];
			for (@Pc(-1) int i = 0; i < ids.length; i++) {
				ids[i] = low + i;
			}
			debugOpenIds = ids;
			System.out.println("DebugOpen: scanning " + low + ".." + high + ", one every 250 ms");
		}
		@Pc(-1) long now = System.currentTimeMillis();
		if (now - lastDebugOpen < 250L || debugOpenPosition >= debugOpenIds.length) {
			return;
		}
		lastDebugOpen = now;
		@Pc(-1) int interfaceId = debugOpenIds[debugOpenPosition++];
		@Pc(-1) String parentSpec = System.getProperty("9lite.debugOpenParent", "48889985");
		System.out.println("DebugOpen: " + interfaceId + " into " + parentSpec);
		Protocol.openTopLevelInterface(interfaceId, Integer.parseInt(parentSpec.trim()), 0);
	}
	@OriginalMember(owner = "client!p", name = "c", descriptor = "Lclient!ih;")
	public static final LinkedList lowPriorityRequests = new LinkedList();
	@OriginalMember(owner = "client!ch", name = "y", descriptor = "[Z")
	public static final boolean[] rectangleRedraw = new boolean[100];
	@OriginalMember(owner = "client!qj", name = "i", descriptor = "[I")
	public static final int[] keyChars = new int[128];
	@OriginalMember(owner = "client!sg", name = "q", descriptor = "[I")
	public static final int[] keyCodes = new int[128];
	@OriginalMember(owner = "client!rb", name = "b", descriptor = "Lclient!sc;")
	public static final HashTable properties = new HashTable(512);
	@OriginalMember(owner = "client!vh", name = "b", descriptor = "[I")
	public static final int[] rectangleX = new int[100];
	@OriginalMember(owner = "client!e", name = "sc", descriptor = "[I")
	public static final int[] rectangleY = new int[100];
	@OriginalMember(owner = "client!sd", name = "V", descriptor = "[I")
	public static final int[] rectangleWidth = new int[100];
	@OriginalMember(owner = "client!fe", name = "lb", descriptor = "[I")
	public static final int[] rectangleHeight = new int[100];
	@OriginalMember(owner = "client!pa", name = "R", descriptor = "[Z")
	public static final boolean[] rectangleDirty = new boolean[100];
	@OriginalMember(owner = "client!ql", name = "h", descriptor = "Lclient!na;")
	public static final JagString HIDDEN_OPTION_PREFIX = JagString.parse("Hidden)2");
	@OriginalMember(owner = "client!ja", name = "f", descriptor = "Lclient!ih;")
	public static final LinkedList mediumPriorityRequests = new LinkedList();
	@OriginalMember(owner = "client!ac", name = "i", descriptor = "Lclient!ih;")
	public static final LinkedList highPriorityRequests = new LinkedList();
	@OriginalMember(owner = "client!sc", name = "z", descriptor = "[Z")
	public static final boolean[] rectangleDirtySnapshot = new boolean[100];
	@OriginalMember(owner = "client!bn", name = "V", descriptor = "I")
	public static int rectangles = 0;
	@OriginalMember(owner = "client!md", name = "W", descriptor = "I")
	public static int topLevelInterface = -1;
	@OriginalMember(owner = "client!bm", name = "f", descriptor = "Lclient!ve;")
	public static Js5 spriteProvider;
	@OriginalMember(owner = "client!nd", name = "v", descriptor = "Lclient!ve;")
	public static Js5 fontProvider;
	@OriginalMember(owner = "client!qg", name = "ab", descriptor = "Lclient!ve;")
	public static Js5 interfaceProvider;
	@OriginalMember(owner = "client!qh", name = "g", descriptor = "Lclient!ve;")
	public static Js5 modelProvider;
	@OriginalMember(owner = "client!th", name = "j", descriptor = "[[Lclient!be;")
	public static Component[][] components;
	@OriginalMember(owner = "client!sc", name = "m", descriptor = "[Z")
	public static boolean[] interfaceLoaded;
	@OriginalMember(owner = "client!oj", name = "y", descriptor = "I")
	public static int keyQueueSize = 0;
	@OriginalMember(owner = "client!je", name = "fb", descriptor = "I")
	public static int transmitTimer = 1;
	@OriginalMember(owner = "client!ra", name = "J", descriptor = "I")
	public static int miscTransmitAt = 0;
	@OriginalMember(owner = "client!je", name = "T", descriptor = "Lclient!sc;")
	public static HashTable openInterfaces = new HashTable(8);
	@OriginalMember(owner = "client!wl", name = "h", descriptor = "Lclient!be;")
	public static Component gameViewportComponent = null;
	@OriginalMember(owner = "client!jd", name = "i", descriptor = "Lclient!be;")
	public static Component clickedInventoryComponent;
	@OriginalMember(owner = "client!nf", name = "h", descriptor = "Lclient!be;")
	public static Component mouseOverInventoryInterface;
	@OriginalMember(owner = "client!qk", name = "f", descriptor = "I")
	public static int clickedInventoryComponentY = 0;
	@OriginalMember(owner = "client!ef", name = "r", descriptor = "Lclient!be;")
	public static Component dragTargetComponent = null;
	@OriginalMember(owner = "client!bn", name = "O", descriptor = "I")
	public static int menuWidth;
	@OriginalMember(owner = "client!bc", name = "X", descriptor = "I")
	public static int menuHeight;
	@OriginalMember(owner = "client!si", name = "ab", descriptor = "I")
	public static int menuY;
	@OriginalMember(owner = "client!sh", name = "f", descriptor = "I")
	public static int dragParentY = -1;
	@OriginalMember(owner = "client!gd", name = "j", descriptor = "I")
	public static int clickedInventoryComponentCycle = 0;
	@OriginalMember(owner = "client!lj", name = "w", descriptor = "I")
	public static int clickedInventoryComponentX = 0;
	@OriginalMember(owner = "client!og", name = "e", descriptor = "Lclient!be;")
	public static Component hoveredComponent;
	/**
	 * 9Lite Android: the clickable interface part under the pointer in the last
	 * interface pass, or null. {@link DoubleTapRun} uses it so a double tap on an
	 * open interface (inventory, settings, bank) does not toggle run.
	 */
	public static volatile Component liteClickableUnderPointer;
	@OriginalMember(owner = "client!ok", name = "b", descriptor = "I")
	public static int menuX;
	@OriginalMember(owner = "client!lg", name = "b", descriptor = "Z")
	public static boolean dragParentFound = false;
	@OriginalMember(owner = "client!ac", name = "n", descriptor = "I")
	public static int mouseOverInventoryObjectIndex = 0;
	@OriginalMember(owner = "client!jj", name = "j", descriptor = "Z")
	public static boolean draggingClickedInventoryObject = false;
	@OriginalMember(owner = "client!rg", name = "s", descriptor = "I")
	public static int viewportX = -1;
	@OriginalMember(owner = "client!oj", name = "v", descriptor = "I")
	public static int currentRenderLoop = -2;
	@OriginalMember(owner = "client!pm", name = "hb", descriptor = "I")
	public static int worldMapDragStartX;
	@OriginalMember(owner = "client!fk", name = "e", descriptor = "I")
	public static int worldMapDragStartY;
	@OriginalMember(owner = "client!bj", name = "s", descriptor = "I")
	public static int dragSourceY = -1;
	@OriginalMember(owner = "client!kl", name = "s", descriptor = "I")
	public static int worldMapDragState = 0;
	@OriginalMember(owner = "client!jk", name = "p", descriptor = "I")
	public static int dragSourceX = -1;
	@OriginalMember(owner = "client!df", name = "n", descriptor = "I")
	public static int scrollbarDragMargin = 0;
	@OriginalMember(owner = "client!di", name = "H", descriptor = "Z")
	public static boolean scrollbarDragging = false;
	@OriginalMember(owner = "client!dh", name = "a", descriptor = "Z")
	public static boolean dragSourceFound = false;
	@OriginalMember(owner = "client!ja", name = "r", descriptor = "I")
	public static int currentCursorId = -1;
	/**
	 * 9Lite: the cursor the game last asked for. ClientCursor re-applies it when
	 * a plugin's cursor is removed, because the game only reinstalls its own
	 * cursor when the id it wants changes.
	 */
	public static int lastRequestedCursorId = -1;
	@OriginalMember(owner = "client!a", name = "h", descriptor = "I")
	public static int clickOffsetX;
	@OriginalMember(owner = "client!ve", name = "w", descriptor = "Z")
	public static boolean useStyledMenu = false;

	@OriginalMember(owner = "client!ab", name = "a", descriptor = "(ZLclient!ve;Lclient!ve;Lclient!ve;Lclient!ve;)V")
	public static void init(@OriginalArg(1) Js5 fontProvider, @OriginalArg(2) Js5 spriteProvider, @OriginalArg(3) Js5 interfaceProvider, @OriginalArg(4) Js5 modelProvider) {
		InterfaceList.spriteProvider = spriteProvider;
		InterfaceList.fontProvider = fontProvider;
		InterfaceList.interfaceProvider = interfaceProvider;
		InterfaceList.modelProvider = modelProvider;
		components = new Component[interfaceProvider.capacity()][];
		interfaceLoaded = new boolean[interfaceProvider.capacity()];
	}

	@OriginalMember(owner = "client!ig", name = "a", descriptor = "(BI)V")
	public static void unload(@OriginalArg(1) int interfaceId) {
		if (interfaceId == -1 || !interfaceLoaded[interfaceId]) {
			return;
		}
		interfaceProvider.discardUnpacked(interfaceId);
		if (components[interfaceId] == null) {
			return;
		}
		@Pc(27) boolean canUnload = true;
		for (@Pc(29) int i = 0; i < components[interfaceId].length; i++) {
			if (components[interfaceId][i] != null) {
				if (components[interfaceId][i].type == 2) {
					canUnload = false;
				} else {
					components[interfaceId][i] = null;
				}
			}
		}
		if (canUnload) {
			components[interfaceId] = null;
		}
		interfaceLoaded[interfaceId] = false;
	}

	@OriginalMember(owner = "client!tm", name = "b", descriptor = "(II)Z")
	public static boolean load(@OriginalArg(0) int interfaceId) {
		if (interfaceLoaded[interfaceId]) {
			return true;
		}

		if (interfaceProvider.isGroupReady(interfaceId)) {
			@Pc(25) int fileCount = interfaceProvider.getGroupCapacity(interfaceId);
			if (fileCount == 0) {
				interfaceLoaded[interfaceId] = true;
				return true;
			}
			if (components[interfaceId] == null) {
				components[interfaceId] = new Component[fileCount];
			}
			boolean complete = true;
			for (@Pc(46) int i = 0; i < fileCount; i++) {
				if (components[interfaceId][i] == null) {
					@Pc(62) byte[] data = interfaceProvider.fetchFile(interfaceId, i);
					if (data == null || data.length == 0) {
						// 9Lite: the cache can say a group is ready before its files have
						// data. Do not read data[0] on an empty array, and do not mark the
						// interface loaded until every file has data.
						complete = false;
						continue;
					}
					@Pc(74) Component component = components[interfaceId][i] = new Component();
					component.id = i + (interfaceId << 16);
					if (data[0] == -1) {
						component.decodeIf3(new Buffer(data));
					} else {
						component.decodeIf1(new Buffer(data));
					}
				}
			}
			if (!complete) {
				return false;
			}
			@Pc(-1) String debugInterface = System.getProperty("9lite.debugInterface");
			if (debugInterface != null && (debugInterface.equals("all") || debugInterface.equals(Integer.toString(interfaceId)))) {
				debugDumpInterface(interfaceId);
			}
			interfaceLoaded[interfaceId] = true;
			return true;
		} else {
			return false;
		}
	}

	/** Wall clock of the last -D9lite.debugFrame dump, so it prints once a second. */
	static long lastFrameDump;
	/** The interface -D9lite.debugLoadInterface already loaded, so it runs once. */
	static int debugLoadedInterface = -1;

	/**
	 * Loads one interface from the cache after login and dumps it
	 * (`-D9lite.debugLoadInterface=<id>`, add `-D9lite.debugInterfaceText=true` for text and
	 * options). The resizable frame 746 is only ever loaded by the server in resizable mode, so
	 * this inspects any interface without needing the mode that opens it. Debug only.
	 */
	public static void debugLoadInterface(@OriginalArg(0) int interfaceId) {
		if (debugLoadedInterface == interfaceId || getComponent((548 << 16) | 94) == null) {
			return;
		}
		debugLoadedInterface = interfaceId;
		System.out.println("LoadInterface: " + interfaceId + " loaded " + load(interfaceId));
		debugDumpInterface(interfaceId);
	}
	/** The -D9lite.debugRunScript spec already run, so the script only runs once. */
	static String lastDebugScript;

	/** The interface a children array belongs to, or -1 when every slot is empty. */
	static int ownerInterface(@OriginalArg(0) Component[] children) {
		for (@Pc(-1) int i = 0; i < children.length; i++) {
			if (children[i] != null) {
				return children[i].id >> 16;
			}
		}
		return -1;
	}

	/**
	 * Shows one of the frame's tab slots and hides the rest (-D9lite.debugShowSlot=<child>).
	 * <p>
	 * Only the frame's own children are touched. {@code processComponents} runs for every
	 * interface's children and most of them have more than 83 slots, so an unguarded loop hid
	 * children of unrelated interfaces too, which is why showing 548/94 in step 315 drew the login
	 * parchment and torch art instead of the Options panel.
	 */
	static void debugShowSlot(@OriginalArg(0) Component[] children, @OriginalArg(1) int slot) {
		@Pc(-1) int owner = ownerInterface(children);
		if (owner != 548 && owner != 746) {
			return;
		}
		// 2009scape opens tab n into child 83 + tab index of the fixed frame and 93 + tab index of
		// the resizable one (InterfaceType.TAB), so those fifteen slots are the tab pane.
		@Pc(-1) int first = owner == 746 ? 93 : 83;
		for (@Pc(-1) int i = first; i < first + 15 && i < children.length; i++) {
			@Pc(-1) Component child = children[i];
			if (child != null) {
				@Pc(-1) boolean wanted = i == slot;
				if (child.hidden == wanted) {
					child.hidden = !wanted;
					System.out.println("ShowSlot: " + (child.id >> 16) + "/" + i + (wanted ? " shown" : " hidden"));
				}
			}
		}
	}

	/**
	 * Prints the frame's fifteen tab slots, their visibility and the interface opened in each
	 * (-D9lite.debugFrame). That names every slot from the client's own state instead of from a
	 * picture, which is what step 315 was missing.
	 */
	static void debugFrame(@OriginalArg(0) Component[] children) {
		@Pc(-1) int owner = ownerInterface(children);
		if (owner != 548 && owner != 746) {
			return;
		}
		@Pc(-1) long now = System.currentTimeMillis();
		if (now - lastFrameDump < 1000L) {
			return;
		}
		lastFrameDump = now;
		@Pc(-1) int first = owner == 746 ? 93 : 83;
		System.out.println("Frame: " + owner + " tab slots:");
		for (@Pc(-1) int i = first; i < first + 15 && i < children.length; i++) {
			@Pc(-1) Component child = children[i];
			if (child == null) {
				System.out.println("Frame: " + owner + "/" + i + " empty");
				continue;
			}
			@Pc(-1) ComponentPointer ptr = (ComponentPointer) openInterfaces.get(child.id);
			System.out.println("Frame: " + owner + "/" + i + " at " + child.x + "," + child.y + " " + child.width + "x" + child.height + " hidden " + child.hidden + " if3 " + child.if3 + " open " + (ptr == null ? -1 : ptr.interfaceId) + debugOps(child));
		}
		if (owner == 746) {
			// The resizable frame's tab buttons: 41..54 are Combat Styles..Music Player. They load at
			// 0,0 0x0 and are laid out by the interface's scripts, so their live geometry is what
			// decides whether the strip can be clicked at all.
			System.out.println("Frame: 746 tab buttons:");
			for (@Pc(-1) int i = 41; i <= 54 && i < children.length; i++) {
				@Pc(-1) Component child = children[i];
				if (child == null) {
					System.out.println("Frame: 746/" + i + " empty");
					continue;
				}
				System.out.println("Frame: 746/" + i + " at " + child.x + "," + child.y + " " + child.width + "x" + child.height + " base " + child.baseX + "," + child.baseY + " " + child.baseWidth + "x" + child.baseHeight + " dyn " + child.dynamicWidthValue + "/" + child.dynamicHeightValue + " hidden " + child.hidden + " if3 " + child.if3 + debugOps(child));
			}
		}
	}

	/**
	 * Runs one cache client script once, with integer arguments, after the frame's tabs are open:
	 * `-D9lite.debugRunScript=115:11` runs script 115 with 11. 2009scape switches tabs by sending
	 * client script 115 with the tab index (`InterfaceManager.setViewedTab`), so this exercises the
	 * client's own tab-switch script without needing a server reply. Debug only.
	 */
	public static void debugRunScript(@OriginalArg(0) String spec) {
		if (spec.equals(lastDebugScript) || getComponent((548 << 16) | 94) == null) {
			return;
		}
		lastDebugScript = spec;
		@Pc(-1) String[] parts = spec.split(":");
		@Pc(-1) Object[] arguments = new Object[parts.length];
		for (@Pc(-1) int i = 0; i < parts.length; i++) {
			arguments[i] = Integer.parseInt(parts[i].trim());
		}
		System.out.println("RunScript: " + spec);
		@Pc(-1) HookRequest request = new HookRequest();
		request.arguments = arguments;
		ScriptRunner.run(request);
		System.out.println("RunScript: done " + spec);
	}

	/** The frame whose tab slot was last selected, and the slot, so a click can be logged. */
	static int selectedTabOwner = -1;
	static int selectedTabSlot = -1;
	/** The frame that already had its default tab shown, so it happens once. */
	static int defaultTabOwner = -1;
	/** The tab 2009scape itself starts on: the inventory. */
	static final int DEFAULT_TAB = 3;
	/**
	 * The tab to open on the next login, from the shell's saved state, or -1 for the
	 * default. A tab index is a position in {@link #TAB_PANES}, which is the server's
	 * own order and does not move between the fixed and resizable frames.
	 */
	static int preferredTab = -1;
	/**
	 * A tab switch a click asked for, re-applied over the next few frames. The clicked button's own
	 * script runs after the click handler and hides every pane of the frame, so a switch made
	 * inside the handler was undone in the resizable frame and left no pane at all (step 322).
	 */
	static int pendingTabOwner = -1;
	static int pendingTabSlot = -1;
	static int pendingTabFrames;

	/** The -D9lite.debugTab list already started, its next entry and when it last ran. */
	static String lastDebugTab;
	static int debugTabStep;
	static long lastDebugTabTime;

	/**
	 * The interface each tab opens, in the server's tab order: combat, stats, quest, inventory,
	 * worn, prayer, magic, follower, friends, ignore, clan, options, emotes, music. Follower has
	 * no interface in this cache, so its entry is -1.
	 *
	 * <p>Step 542: friends and ignore were the other way round, so a click on the Friends tab
	 * opened the ignore list and a click on Ignore opened the friends list. The server's own
	 * table is the authority: {@code InterfaceManager.DEFAULT_TABS} is {@code {92, 320, 274, 149,
	 * 387, 271, 192, 662, FRIENDS2_550, IGNORE2_551, 589, 261, 464, 187, 182}}, and
	 * {@code FriendsListInterface} is a {@code Component(FRIENDS2_550)}.</p>
	 */
	static final int[] TAB_PANES = {92, 320, 274, 149, 387, 271, 192, -1, 550, 551, 589, 261, 464, 187};

	/**
	 * The slot of a frame's tab panes that holds the given interface, or -1.
	 * <p>
	 * Slots cannot be counted off from the tab index in both frames: 2009scape opens the fixed
	 * frame's tabs into 83 + n, but in the resizable frame it opens friends into 746/102 and
	 * 746/101 stays empty, so from friends upwards the index and the slot differ. The pane each
	 * slot already holds is the server's own statement of which tab it is, so that is the key
	 * (-D9lite.debugTab prints what it finds).
	 */
	static int tabSlotForPane(@OriginalArg(0) int owner, @OriginalArg(1) int paneInterface) {
		@Pc(-1) Component[] frame = components[owner];
		if (frame == null || paneInterface < 0) {
			return -1;
		}
		@Pc(-1) int first = owner == 746 ? 93 : 83;
		for (@Pc(-1) int i = first; i < first + 15 && i < frame.length; i++) {
			@Pc(-1) Component child = frame[i];
			if (child == null) {
				continue;
			}
			@Pc(-1) ComponentPointer ptr = (ComponentPointer) openInterfaces.get(child.id);
			if (ptr != null && ptr.interfaceId == paneInterface) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * The tab index a frame's tab button opens, or -1.
	 * <p>
	 * Each tab button names its tab in its first option, so the option word is the key, and the
	 * index is a position in {@link #TAB_PANES}. The order is the server's own tab order
	 * ({@code InterfaceManager.restoreTabs}).
	 * <p>
	 * Log Out is deliberately absent: its button is 548/69 (the cross above the minimap), not one
	 * of the fifteen slots' buttons, and clicking it shows the logout pane (548/97, interface 182)
	 * without any help from here - measured in step 318.
	 */
	static int tabIndexFor(@OriginalArg(0) String op) {
		@Pc(-1) int index;
		if (op.equals("Combat Styles")) {
			index = 0;
		} else if (op.equals("Stats") || op.equals("Skills")) {
			index = 1;
		} else if (op.equals("Quest List")) {
			index = 2;
		} else if (op.equals("Inventory")) {
			index = 3;
		} else if (op.equals("Worn Equipment")) {
			index = 4;
		} else if (op.equals("Prayer List")) {
			index = 5;
		} else if (op.equals("Magic Spellbook")) {
			index = 6;
		} else if (op.equals("Summoning") || op.equals("Follower Details")) {
			// The fixed frame's Summoning button uses the family name; the resizable frame's button
			// (746/48) says Follower Details, the 2009 label for the same tab.
			index = 7;
		} else if (op.equals("Friends List")) {
			index = 8;
		} else if (op.equals("Ignore List")) {
			index = 9;
		} else if (op.equals("Clan Chat")) {
			index = 10;
		} else if (op.equals("Options")) {
			index = 11;
		} else if (op.equals("Emotes")) {
			index = 12;
		} else if (op.equals("Music Player")) {
			index = 13;
		} else {
			return -1;
		}
		return index;
	}

	/**
	 * Shows one of a frame's fifteen tab slots and hides the rest, the switch the server makes
	 * with client script 115 ({@code InterfaceManager.setViewedTab}). Returns true when it acted.
	 */
	static boolean showTabSlot(@OriginalArg(0) int owner, @OriginalArg(1) int slot) {
		if (owner != 548 && owner != 746) {
			return false;
		}
		@Pc(-1) Component[] frame = components[owner];
		if (frame == null) {
			return false;
		}
		@Pc(-1) int first = owner == 746 ? 93 : 83;
		if (slot < first || slot >= first + 15) {
			return false;
		}
		// Nothing opened in that slot means the tab is not available (Summoning, 548/90).
		if (slot >= frame.length || frame[slot] == null || openInterfaces.get(frame[slot].id) == null) {
			return false;
		}
		for (@Pc(-1) int i = first; i < first + 15 && i < frame.length; i++) {
			@Pc(-1) Component child = frame[i];
			if (child != null) {
				child.hidden = i != slot;
			}
		}
		// Laying the tab out and repainting the frame is what makes the switch visible now rather
		// than on the next unrelated redraw: a hidden flag alone marks nothing dirty.
		layoutComponent(frame[slot], false);
		for (@Pc(-1) int r = 0; r < rectangles; r++) {
			rectangleDirty[r] = true;
		}
		selectedTabOwner = owner;
		selectedTabSlot = slot;
		return true;
	}

	/** 9Lite Android: the chatbox toggle state, set by the HUD chat button. */
	private static boolean chatBoxCollapsed;
	/** The chat container's and filter buttons' hidden flags from before the collapse. */
	private static boolean chatBoxSavedChatHidden;
	private static boolean chatBoxSavedFilterHidden;
	private static int chatBoxSavedOwner = -1;

	/** 9Lite: whether the Android HUD chat button has collapsed the chatbox. */
	public static boolean isChatBoxCollapsed() {
		return chatBoxCollapsed;
	}

	/** The frame that is on screen, or -1 when it is not a chat frame. */
	private static int chatFrameOwner() {
		if (components == null || client.gameState != 30) {
			return -1;
		}
		final int owner = topLevelInterface;
		return owner != 746 && owner != 548 || components[owner] == null ? -1 : owner;
	}

	/** The frame child that holds CHATTOP_752: 746/70 resizable, 548/75 fixed. */
	private static int chatContainerSlot(@OriginalArg(0) int owner) {
		return owner == 746 ? 70 : 75;
	}

	/** The frame child that holds FILTERBUTTONS_751: 746/23 resizable, 548/14 fixed. */
	private static int chatFilterSlot(@OriginalArg(0) int owner) {
		return owner == 746 ? 23 : 14;
	}

	/** Hides or shows the chat frame children. Returns true when a flag changed. */
	private static boolean applyChatBoxHidden(@OriginalArg(0) boolean hide) {
		final int owner = chatFrameOwner();
		if (owner < 0) {
			return false;
		}
		final Component[] frame = components[owner];
		final int chatSlot = chatContainerSlot(owner);
		final int filterSlot = chatFilterSlot(owner);
		boolean changed = false;
		if (chatSlot < frame.length && frame[chatSlot] != null && frame[chatSlot].hidden != hide) {
			frame[chatSlot].hidden = hide;
			changed = true;
		}
		if (filterSlot < frame.length && frame[filterSlot] != null && frame[filterSlot].hidden != hide) {
			frame[filterSlot].hidden = hide;
			changed = true;
		}
		if (changed) {
			ScriptRunner.forceRedrawAllRectangles();
		}
		return changed;
	}

	/**
	 * 9Lite Android: collapses or restores the chatbox, the frame's 752 container and the
	 * 751 filter buttons. The client's own hidden flag is used, so picking skips the chat
	 * too and the world behind it takes taps. Returns the collapsed state after the call.
	 */
	public static boolean toggleChatBox() {
		final int owner = chatFrameOwner();
		if (owner < 0) {
			return chatBoxCollapsed;
		}
		final Component[] frame = components[owner];
		final int chatSlot = chatContainerSlot(owner);
		final int filterSlot = chatFilterSlot(owner);
		if (!chatBoxCollapsed) {
			// No chatbox opened in that slot (login screen, no chat): nothing to collapse.
			if (chatSlot >= frame.length || frame[chatSlot] == null || openInterfaces.get(frame[chatSlot].id) == null) {
				return chatBoxCollapsed;
			}
			chatBoxSavedOwner = owner;
			chatBoxSavedChatHidden = frame[chatSlot].hidden;
			chatBoxSavedFilterHidden = filterSlot < frame.length && frame[filterSlot] != null && frame[filterSlot].hidden;
			chatBoxCollapsed = true;
			applyChatBoxHidden(true);
		} else {
			final boolean sameFrame = chatBoxSavedOwner == owner;
			if (chatSlot < frame.length && frame[chatSlot] != null) {
				frame[chatSlot].hidden = sameFrame && chatBoxSavedChatHidden;
			}
			if (filterSlot < frame.length && frame[filterSlot] != null) {
				frame[filterSlot].hidden = sameFrame && chatBoxSavedFilterHidden;
			}
			chatBoxCollapsed = false;
			ScriptRunner.forceRedrawAllRectangles();
		}
		return chatBoxCollapsed;
	}

	/**
	 * 9Lite Android: scrolls the chatbox history with a wheel notch (two-finger drag over
	 * the chatbox). The chatbox history is a scrollable interface component; its own
	 * onScroll script swallows the wheel without moving it, so the Android input bridge
	 * calls this instead. Returns true when a scrollable chatbox component was found.
	 */
	public static boolean scrollChatBox(@OriginalArg(0) int rotation) {
		Component target = findChatScroll(components[752], 0) ;
		if (target == null) {
			target = findChatScroll(components[137], 0);
		}
		if (target == null) {
			return false;
		}
		int max = target.scrollMaxV - target.height;
		if (max > 0 && rotation != 0) {
			// Drag up (negative notch) moves toward newer lines, drag down toward older ones, the
			// same direction as dragging a list with the finger.
			int next = MathUtils.clamp(0, max, target.scrollY - rotation * 45);
			if (Boolean.getBoolean("9lite.debugWheel")) {
				System.out.println("Chat scroll: id=" + Integer.toHexString(target.id) + " h=" + target.height
					+ " max=" + target.scrollMaxV + " y=" + target.scrollY + " -> " + next);
			}
			if (next != target.scrollY) {
				target.scrollY = next;
				redraw(target);
			}
		}
		return true;
	}

	/**
	 * 9Lite Android: the chat scrollbar is drawn by script components (interface 137 child 57),
	 * not by handleScrollbar, so touch on it is routed here. The bar is 16 px wide, 7 px in
	 * from the chatbox's right edge, 7 px down, with the two 16 px arrow buttons at its ends.
	 * Returns {x, y, width, height} in canvas pixels, or null when there is no chatbox.
	 */
	public static int[] chatScrollbarBounds() {
		final int owner = chatFrameOwner();
		if (owner < 0 || chatBoxCollapsed) {
			return null;
		}
		final Component[] frame = components[owner];
		final int chatSlot = chatContainerSlot(owner);
		if (chatSlot >= frame.length || frame[chatSlot] == null) {
			return null;
		}
		final Component chat = frame[chatSlot];
		if (chat.hidden || chat.width < 32 || chat.height < 64) {
			return null;
		}
		return new int[] {chat.x + chat.width - 23, chat.y + 7, 16, chat.height - 29};
	}

	/** Finds the scrollable chat history component for touch scrolling. */
	private static Component chatScrollTarget() {
		Component target = components[752] == null ? null : findChatScroll(components[752], 0);
		if (target == null && components[137] != null) {
			target = findChatScroll(components[137], 0);
		}
		return target == null || target.scrollMaxV <= target.height ? null : target;
	}

	/**
	 * 9Lite Android: a tap on the chat scrollbar. The top and bottom 16 px arrows scroll one
	 * wheel step (45 px, same as the two-finger scroll); a tap on the track jumps the thumb
	 * there (same mapping as handleScrollbar).
	 * x and y are canvas pixels. Returns true when the tap was on the scrollbar.
	 */
	public static boolean chatScrollbarTap(int x, int y) {
		final int[] b = chatScrollbarBounds();
		if (b == null || x < b[0] || x >= b[0] + b[2] || y < b[1] || y >= b[1] + b[3]) {
			return false;
		}
		final Component target = chatScrollTarget();
		if (target == null) {
			return true;
		}
		final int max = target.scrollMaxV - target.height;
		final int rel = y - b[1];
		int next;
		if (rel < 16) {
			next = target.scrollY - 45;
		} else if (rel >= b[3] - 16) {
			next = target.scrollY + 45;
		} else {
			next = chatScrollbarTrack(target, max, b[3], rel);
		}
		next = MathUtils.clamp(0, max, next);
		if (Boolean.getBoolean("9lite.debugWheel")) {
			System.out.println("Chat scrollbar tap: y=" + y + " rel=" + rel + " " + target.scrollY + " -> " + next);
		}
		if (next != target.scrollY) {
			target.scrollY = next;
			redraw(target);
		}
		return true;
	}

	/** 9Lite Android: a drag on the chat scrollbar track moves the thumb to the finger. */
	public static boolean chatScrollbarDrag(int y) {
		final int[] b = chatScrollbarBounds();
		if (b == null || y < b[1] || y >= b[1] + b[3]) {
			return false;
		}
		final Component target = chatScrollTarget();
		if (target == null) {
			return true;
		}
		final int max = target.scrollMaxV - target.height;
		final int rel = MathUtils.clamp(16, b[3] - 17, y - b[1]);
		final int next = chatScrollbarTrack(target, max, b[3], rel);
		if (Boolean.getBoolean("9lite.debugWheel")) {
			System.out.println("Chat scrollbar drag: y=" + y + " rel=" + rel + " " + target.scrollY + " -> " + next);
		}
		if (next != target.scrollY) {
			target.scrollY = next;
			redraw(target);
		}
		return true;
	}

	private static int chatScrollbarTrack(@OriginalArg(0) Component target, @OriginalArg(1) int max, @OriginalArg(2) int barH, @OriginalArg(3) int rel) {
		int thumbSize = barH * (barH - 32) / target.scrollMaxV;
		if (thumbSize < 8) {
			thumbSize = 8;
		}
		final int trackRange = barH - thumbSize - 32;
		if (trackRange <= 0) {
			return 0;
		}
		final int thumbPos = MathUtils.clamp(0, trackRange, rel - 16 - thumbSize / 2);
		return (int) ((long) max * thumbPos / trackRange);
	}

	/** Finds the scrollable chat history component depth-first. */
	private static Component findChatScroll(@Pc(0) Component[] list, int depth) {
		if (list == null || depth > 4) {
			return null;
		}
		for (int i = 0; i < list.length; i++) {
			Component c = list[i];
			if (c == null) {
				continue;
			}
			if (c.type == 0 && c.height > 0 && c.scrollMaxV > c.height) {
				return c;
			}
			Component child = findChatScroll(c.createdComponents, depth + 1);
			if (child != null) {
				return child;
			}
		}
		return null;
	}

	/**
	 * 9Lite: whether a canvas point is over the chatbox container (the frame child that
	 * holds CHATTOP_752). The rectangle comes from the frame's own layout, so it is right in
	 * both fixed and resizable SD. False when the chatbox is hidden.
	 */
	public static boolean isOverChatBox(@OriginalArg(0) int x, @OriginalArg(1) int y) {
		final int owner = chatFrameOwner();
		if (owner < 0) {
			return false;
		}
		final Component[] frame = components[owner];
		final int chatSlot = chatContainerSlot(owner);
		if (chatSlot >= frame.length || frame[chatSlot] == null) {
			return false;
		}
		final Component chat = frame[chatSlot];
		if (chat.hidden || chat.width <= 0 || chat.height <= 0) {
			return false;
		}
		return x >= chat.x && y >= chat.y && x < chat.x + chat.width && y < chat.y + chat.height;
	}

	/**
	 * 9Lite Android: whether a tap on this component should pass through the chatbox to the
	 * world behind it (the Android "Tap through chat" setting). True for the chatbox
	 * background and chat text (752, 137), including the quick-chat click layer 137/52, so
	 * they add no menu rows and take no clicks. Clickable chatbox parts stay usable: text
	 * fields, buttons, and components with options (NPC dialogue choices). False when the
	 * setting is off or the chatbox is hidden.
	 */
	public static boolean isTapThroughChat(@OriginalArg(0) Component component) {
		if (!GlobalConfig.TOUCH_CHAT_THROUGH || component == null) {
			return false;
		}
		final int owner = component.id >> 16;
		if (owner != 752 && owner != 137) {
			return false;
		}
		final int frame = chatFrameOwner();
		if (frame < 0) {
			return false;
		}
		final Component[] children = components[frame];
		final int slot = chatContainerSlot(frame);
		if (slot >= children.length || children[slot] == null || children[slot].hidden) {
			return false;
		}
		if (component.id == ChatInput.QUICK_CHAT_COMPONENT) {
			return true;
		}
		if (component.type == 16 || component.buttonType != 0 || component.hasEventHandlers) {
			return false;
		}
		if (!component.if3) {
			return true;
		}
		if (getServerActiveProperties(component).events != 0) {
			return false;
		}
		for (int row = 0; row < 10; row++) {
			if (getOp(component, row) != null) {
				return false;
			}
		}
		return true;
	}

	/** 9Lite Android: chat filter click layers (751) and their boxes, in tab order. */
	private static final int[] CHAT_FILTER_LAYERS = {2, 5, 8, 12, 16, 20, 24};
	private static final int[] CHAT_FILTER_BOXES = {1, 4, 7, 11, 15, 19, 23};

	/**
	 * 9Lite Android: which chat filter button (0 All, 1 Game, 2 Public, 3 Private, 4 Clan,
	 * 5 Trade, 6 Assist) is at canvas point x,y, or -1. Reads the same 751 children the
	 * game lays out in the frame's filter child, so it follows both SD and resizable SD.
	 */
	public static int chatFilterAt(@OriginalArg(0) int x, @OriginalArg(1) int y) {
		final int owner = chatFrameOwner();
		if (owner < 0 || components[751] == null) {
			return -1;
		}
		final Component[] frame = components[owner];
		final int slot = chatFilterSlot(owner);
		if (slot >= frame.length || frame[slot] == null || frame[slot].hidden) {
			return -1;
		}
		final Component filter = frame[slot];
		final Component[] buttons = components[751];
		for (int i = 0; i < CHAT_FILTER_BOXES.length; i++) {
			final int boxId = CHAT_FILTER_BOXES[i];
			final int layerId = CHAT_FILTER_LAYERS[i];
			if (boxId >= buttons.length || layerId >= buttons.length || buttons[boxId] == null || buttons[layerId] == null) {
				continue;
			}
			final Component box = buttons[boxId];
			final int left = filter.x + box.x;
			final int top = filter.y + box.y;
			if (x >= left && y >= top && x < left + box.width && y < top + box.height) {
				return i;
			}
		}
		return -1;
	}

	/** 9Lite Android: runs chat filter index through its own click layer's option row. */
	public static boolean applyChatFilter(@OriginalArg(0) int index) {
		if (index < 0 || index >= CHAT_FILTER_LAYERS.length) {
			return false;
		}
		final Component layer = getComponent(751 << 16 | CHAT_FILTER_LAYERS[index]);
		return layer != null && MiniMenu.clickComponentFirstOption(layer);
	}

	/**
	 * 9Lite Android: the cache side-stone icon for a tab index as ARGB pixels packed
	 * as {width, height, pixels...}, or null. Uses the resizable SD frame's icon
	 * children (746/56..746/69, the cache's side_icons sprites) and returns null for
	 * other frames so the caller can fall back to text.
	 */
	public static int[] tabIconPixels(@OriginalArg(0) int index) {
		if (index < 0 || index >= TAB_PANES.length || components == null || components[746] == null) {
			return null;
		}
		final Component icon = getComponent(746 << 16 | (56 + index));
		if (icon == null) {
			return null;
		}
		final Sprite sprite = icon.getSprite(false);
		if (!(sprite instanceof SoftwareSprite)) {
			return null;
		}
		final SoftwareSprite sw = (SoftwareSprite) sprite;
		final int w = sw.width;
		final int h = sw.height;
		if (w <= 0 || h <= 0 || sw.pixels == null || sw.pixels.length < w * h) {
			return null;
		}
		final int[] out = new int[2 + w * h];
		out[0] = w;
		out[1] = h;
		for (int i = 0; i < w * h; i++) {
			final int pixel = sw.pixels[i];
			out[2 + i] = pixel == 0 ? 0 : (pixel & 0xFF000000) != 0 ? pixel : 0xFF000000 | pixel;
		}
		return out;
	}

	/**
	 * 9Lite Android: the minimap world map globe (746/110 in resizable SD, 548/66 in
	 * SD), or null when it is not on screen.
	 */
	public static Component worldMapGlobe() {
		final Component[] candidates = {getComponent(746 << 16 | 110), getComponent(548 << 16 | 66)};
		for (int i = 0; i < candidates.length; i++) {
			final Component globe = candidates[i];
			if (globe != null && globe.width > 0 && globe.height > 0 && ChatInput.isVisible(globe)) {
				return globe;
			}
		}
		return null;
	}

	/** 9Lite Android: runs the world map globe's own World Map option (same as clicking it). */
	public static boolean openWorldMap() {
		final Component globe = worldMapGlobe();
		return globe != null && MiniMenu.clickComponentFirstOption(globe);
	}

	/**
	 * 9Lite Android: the game's own Report Abuse chat filter button (the 751/27 click
	 * layer, whose option is "Report Abuse"), the long-press action of the chat toggle.
	 * Returns null when the chatbox or the button is not on screen.
	 */
	public static Component chatReportButton() {
		final Component report = getComponent(751 << 16 | 27);
		if (report == null || report.width <= 0 || report.height <= 0 || !ChatInput.isVisible(report)) {
			return null;
		}
		final int owner = chatFrameOwner();
		if (owner < 0) {
			return null;
		}
		final Component[] frame = components[owner];
		final int slot = chatFilterSlot(owner);
		if (slot >= frame.length || frame[slot] == null || frame[slot].hidden) {
			return null;
		}
		return report;
	}

	/**
	 * 9Lite Android: called each frame while collapsed, so a chatbox reopened by the server
	 * (window mode change, relog) stays hidden until the player presses the chat button.
	 */
	public static void keepChatBoxCollapsed() {
		if (!chatBoxCollapsed) {
			return;
		}
		final int owner = chatFrameOwner();
		if (owner < 0) {
			return;
		}
		final Component[] frame = components[owner];
		final int chatSlot = chatContainerSlot(owner);
		if (chatSlot >= frame.length || frame[chatSlot] == null || openInterfaces.get(frame[chatSlot].id) == null) {
			return;
		}
		applyChatBoxHidden(true);
	}

	/**
	 * 9Lite: which frame has its tab strip on screen, or -1. The inventory tab is what
	 * says so: 2009scape opens every tab at login, and the login screen's 548 has none.
	 */
	static int tabFrameOwner() {
		if (components == null) {
			return -1;
		}
		if (tabSlotForPane(746, 149) >= 0) {
			return 746;
		}
		if (tabSlotForPane(548, 149) >= 0) {
			return 548;
		}
		return -1;
	}

	/** 9Lite: whether a tab strip is on screen at all ({@link EscapeClose}). */
	public static boolean inventoryTabOpen() {
		return tabFrameOwner() >= 0;
	}

	/**
	 * 9Lite: whether the tab pane that holds {@code paneInterface} is the one on
	 * screen. The server switches tabs by hiding every other slot's pane, so the
	 * pane's own frame child carries the answer. A screen with no tab strip, or a
	 * pane that is not open at all, answers true; callers only use this to reject
	 * a pane that is open but hidden.
	 */
	public static boolean isTabPaneShown(@OriginalArg(0) int paneInterface) {
		final int owner = tabFrameOwner();
		if (owner < 0) {
			return true;
		}
		final int slot = tabSlotForPane(owner, paneInterface);
		if (slot < 0 || components[owner] == null || slot >= components[owner].length) {
			return true;
		}
		final Component pane = components[owner][slot];
		return pane != null && !pane.hidden;
	}

	/** 9Lite: the slot the inventory tab occupies, or -1. */
	public static int inventoryTabSlot() {
		final int owner = tabFrameOwner();
		return owner < 0 ? -1 : tabSlotForPane(owner, TAB_PANES[DEFAULT_TAB]);
	}

	/**
	 * 9Lite: shows the inventory tab again, the way a click on its button does. Used by
	 * {@link EscapeClose}; no tab button's script runs afterwards, so nothing undoes it.
	 */
	public static boolean showInventoryTab() {
		final int owner = tabFrameOwner();
		if (owner < 0 || components[owner] == null) {
			return false;
		}
		return showTabForIndex(owner, components[owner], DEFAULT_TAB);
	}

	/**
	 * 9Lite: the tab strip button that opens the tab at a {@link #TAB_PANES} index, or
	 * null. Each tab button names its tab in its first option, which is the same key
	 * {@link #selectTab} uses, so a bot can find the button for the tab the game is
	 * flashing ({@link VarpDomain} varbit 3756) and press the button itself - which is
	 * the click a player makes, and the one the server's tutorial reads (step 484).
	 */
	public static Component tabButton(@OriginalArg(0) int index) {
		final int owner = tabFrameOwner();
		if (owner < 0 || components[owner] == null) {
			return null;
		}
		for (Component child : components[owner]) {
			if (child == null || child.ops == null || child.ops.length == 0 || child.ops[0] == null) {
				continue;
			}
			if (tabIndexFor(child.ops[0].toString().trim()) == index) {
				return child;
			}
		}
		return null;
	}

	/**
	 * Handles a click on one of the frame's tab buttons by showing that tab's slot. The server
	 * opens every tab into its own slot at login and never answers a tab click, so switching
	 * between them is the client's job.
	 */
	public static boolean selectTab(@OriginalArg(0) Component button) {
		if (button.ops == null || button.ops.length == 0 || button.ops[0] == null) {
			return false;
		}
		@Pc(-1) int owner = button.id >> 16;
		@Pc(-1) int index = tabIndexFor(button.ops[0].toString().trim());
		if (index < 0) {
			return false;
		}
		@Pc(-1) int slot = tabSlotForPane(owner, TAB_PANES[index]);
		if (slot < 0) {
			// The server has not opened that tab into any slot yet; the fixed frame's order is
			// 83 + n, which is where it will appear.
			slot = (owner == 746 ? 93 : 83) + index;
		}
		if (!showTabSlot(owner, slot)) {
			return false;
		}
		pendingTabOwner = owner;
		pendingTabSlot = slot;
		pendingTabFrames = 4;
		// The shell saves this, so the next launch opens the same tab.
		LiteHooks.tabSelected(index);
		return true;
	}

	/**
	 * Selects tabs the way a click on their buttons does, one every three seconds from a comma
	 * separated list (`-D9lite.debugTab=Options,Friends`), and prints the index, the slot it
	 * resolved to and whether the slot was shown. Debug only.
	 */
	public static void debugSelectTab(@OriginalArg(0) String spec) {
		if (!spec.equals(lastDebugTab)) {
			lastDebugTab = spec;
			debugTabStep = 0;
		}
		@Pc(-1) String[] parts = spec.split(",");
		if (debugTabStep >= parts.length) {
			return;
		}
		// Wait for a frame that has its tabs open: the login screen loads 548 too, but with no
		// panes in it, and a step spent there is a step lost.
		@Pc(-1) int owner = tabSlotForPane(746, 149) >= 0 ? 746 : (tabSlotForPane(548, 149) >= 0 ? 548 : -1);
		if (owner < 0) {
			return;
		}
		@Pc(-1) long now = System.currentTimeMillis();
		if (now - lastDebugTabTime < 3000L) {
			return;
		}
		lastDebugTabTime = now;
		@Pc(-1) String op = parts[debugTabStep++].trim();
		@Pc(-1) int index = tabIndexFor(op);
		if (index < 0) {
			// A short name is easier to pass through JDK_JAVA_OPTIONS, which splits on spaces.
			index = tabIndexFor(op + " List");
		}
		if (index < 0) {
			index = tabIndexFor(op + " Chat");
		}
		@Pc(-1) int slot = index < 0 ? -1 : tabSlotForPane(owner, TAB_PANES[index]);
		@Pc(-1) boolean shown = slot >= 0 && showTabSlot(owner, slot);
		System.out.println("DebugTab: " + op + " index " + index + " frame " + owner + " slot " + slot + " shown " + shown);
	}

	/**
	 * Shows the default tab once the frame's slots are open - the inventory, which is the tab
	 * 2009scape itself starts on ({@code InterfaceManager.currentTabIndex = 3}).
	 */
	static void showDefaultTab(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children) {
		if (defaultTabOwner == owner || owner != 548 && owner != 746) {
			return;
		}
		if (showTabForIndex(owner, children, preferredTab)) {
			defaultTabOwner = owner;
		}
	}

	/**
	 * Opens the tab at a {@link #TAB_PANES} index, or the inventory when that one is not
	 * open in this frame - a tab the server did not send has no slot to show.
	 */
	private static boolean showTabForIndex(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children, @OriginalArg(2) int wanted) {
		final int index = wanted >= 0 && wanted < TAB_PANES.length && TAB_PANES[wanted] >= 0 ? wanted : DEFAULT_TAB;
		final int first = owner == 746 ? 93 : 83;
		for (int attempt = 0; attempt < 2; attempt++) {
			final int tab = attempt == 0 ? index : DEFAULT_TAB;
			@Pc(-1) int slot = tabSlotForPane(owner, TAB_PANES[tab]);
			if (slot < 0) {
				slot = first + tab;
			}
			if (slot < children.length && children[slot] != null && openInterfaces.get(children[slot].id) != null) {
				if (showTabSlot(owner, slot)) {
					return true;
				}
			}
			if (index == DEFAULT_TAB) {
				break;
			}
		}
		return false;
	}

	/**
	 * The tab to open when the next frame first lays out: a {@link #TAB_PANES} index, or -1
	 * for the inventory. Set by the shell from the tab the player last had open, so a
	 * relaunch comes back to it.
	 */
	public static void setPreferredTab(@OriginalArg(0) int index) {
		preferredTab = index;
		if (Boolean.getBoolean("9lite.debugTab")) {
			System.out.println("PreferredTab: " + index);
		}
	}

	/** Set once by -D9lite.debugHidePanes, so the panes are hidden only once. */
	static boolean debugPanesHidden;
	/** When the "every pane hidden" line was last printed, to keep it rare. */
	static long lastKeepLog;

	/**
	 * 9Lite: a tab frame must always show one pane.
	 *
	 * <p>A clicked tab button's own script hides all fifteen panes after the click
	 * handler has run; the pending switch covers the next four frames. Measured in
	 * step 483, the inventory and skills frames still went blank after a few tab
	 * presses back and forth, which is the same all-hidden state arriving later. So
	 * every frame, if no slot of the frame shows a pane while slots hold open
	 * interfaces, the last selected one is shown again (the inventory when nothing
	 * was selected yet).</p>
	 */
	static void keepTabShown(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children) {
		if (owner != 548 && owner != 746 || children == null || client.gameState != 30) {
			return;
		}
		// The inventory is the frame's own default tab: when it is gone, the server
		// has closed the panes, even if one or two (Options, Logout) are left open.
		if (tabSlotForPane(owner, TAB_PANES[DEFAULT_TAB]) < 0 && restoreTabPanes(owner, children)) {
			return;
		}
		final int first = owner == 746 ? 93 : 83;
		boolean anyOpen = false;
		for (int i = first; i < first + 15 && i < children.length; i++) {
			final Component child = children[i];
			if (child == null || openInterfaces.get(child.id) == null) {
				continue;
			}
			anyOpen = true;
			if (!child.hidden) {
				return;
			}
		}
		if (!anyOpen) {
			return;
		}
		int slot = selectedTabOwner == owner && selectedTabSlot >= first && selectedTabSlot < first + 15
			? selectedTabSlot
			: first + DEFAULT_TAB;
		if (showTabSlot(owner, slot)) {
			final long now = System.currentTimeMillis();
			if (now - lastKeepLog > 5000L) {
				lastKeepLog = now;
				System.out.println("Tab: every pane of " + owner + " was hidden, showed slot " + slot + " again");
			}
		}
	}

	/** Prints a frame's fifteen tab slots once a second (-D9lite.debugSlots). */
	static long lastSlotDump;

	static void debugSlots(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children) {
		if (owner != 548 && owner != 746) {
			return;
		}
		final long now = System.currentTimeMillis();
		if (now - lastSlotDump < 1000L) {
			return;
		}
		lastSlotDump = now;
		final int first = owner == 746 ? 93 : 83;
		for (int i = first; i < first + 15 && i < children.length; i++) {
			final Component child = children[i];
			if (child == null) {
				System.out.println("Slots: " + owner + "/" + i + " empty");
				continue;
			}
			final ComponentPointer ptr = (ComponentPointer) openInterfaces.get(child.id);
			System.out.println("Slots: " + owner + "/" + i + " pane " + (ptr == null ? -1 : ptr.interfaceId)
				+ " hidden " + child.hidden + " at " + child.x + "," + child.y + " " + child.width + "x" + child.height);
		}
	}

	/** When the panes were last reopened, so a server that closes them again is not fought every frame. */
	static long lastRestoreLog;

	/** True when at least one of the frame's fifteen slots holds an open interface. */
	static boolean anyPaneOpen(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children) {
		final int first = owner == 746 ? 93 : 83;
		for (int i = first; i < first + 15 && i < children.length; i++) {
			final Component child = children[i];
			if (child != null && openInterfaces.get(child.id) != null) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 9Lite: opens the tab panes the frame has lost, into their own slots.
	 *
	 * <p>The server opens all fifteen tabs at login, but it also closes them again
	 * in some places - measured in step 483 on tutorial island, where the frame kept
	 * its size and its background and every slot's interface was gone, so the
	 * inventory, skills and the other panes drew nothing at all. The tab interfaces
	 * are client-side views of data the server keeps sending (inventory, skills,
	 * prayers), so opening them again here gives the player the panel back without
	 * any packet. Called at most once every five seconds.</p>
	 */
	static boolean restoreTabPanes(@OriginalArg(0) int owner, @OriginalArg(1) Component[] children) {
		final long now = System.currentTimeMillis();
		if (now - lastRestoreLog < 5000L) {
			return false;
		}
		final int first = owner == 746 ? 93 : 83;
		int opened = 0;
		for (int i = 0; i < TAB_PANES.length; i++) {
			final int pane = TAB_PANES[i];
			final int slot = first + i;
			if (pane < 0 || slot >= children.length || children[slot] == null || openInterfaces.get(children[slot].id) != null) {
				continue;
			}
			// The server unloaded the interface when it closed it, so load it again first:
			// an open pointer with no loaded components draws nothing.
			load(pane);
			Protocol.openTopLevelInterface(pane, children[slot].id, 0);
			opened++;
		}
		if (opened == 0) {
			return false;
		}
		lastRestoreLog = now;
		System.out.println("Tab: the frame had no panes, opened " + opened + " again");
		showTabForIndex(owner, children, preferredTab);
		return true;
	}

	/** Clears `hidden` on the children that are game tabs (-D9lite.debugShowTabs). */
	static void showTabStrip(@OriginalArg(0) Component[] children) {
		for (@Pc(-1) int i = 0; i < children.length; i++) {
			@Pc(-1) Component child = children[i];
			if (child != null && child.hidden && child.ops != null && child.ops.length > 0 && child.ops[0] != null) {
				@Pc(-1) String op = child.ops[0].toString();
				if (op.equals("Options") || op.equals("Inventory") || op.equals("Combat Styles") || op.equals("Quest List") || op.equals("Worn Equipment") || op.equals("Prayer List") || op.equals("Magic Spellbook") || op.equals("Clan Chat") || op.equals("Emotes") || op.equals("Music Player")) {
					child.hidden = false;
					System.out.println("ShowTabs: " + (child.id >> 16) + "/" + (child.id & 0xffff) + " " + op);
				}
			}
		}
	}

	/** The right-click options of one child, for -D9lite.debugInterfaceText: `[0] Options [1] Close`. */
	static String debugOps(@OriginalArg(0) Component component) {
		if (component.ops == null) {
			return "";
		}
		@Pc(-1) StringBuilder ops = new StringBuilder();
		for (@Pc(-1) int i = 0; i < component.ops.length; i++) {
			if (component.ops[i] != null) {
				ops.append(" [").append(i).append("] ").append(component.ops[i].toString());
			}
		}
		return ops.toString();
	}

	/** Prints every child the cache defines for one interface (-D9lite.debugInterface=<id>). */
	static void debugDumpInterface(@OriginalArg(0) int interfaceId) {
		@Pc(-1) Component[] children = components[interfaceId];
		if (children == null) {
			System.out.println("Interface: " + interfaceId + " has no components");
			return;
		}
		System.out.println("Interface: " + interfaceId + ", " + children.length + " files");
		for (@Pc(-1) int i = 0; i < children.length; i++) {
			@Pc(-1) Component child = children[i];
			if (child == null) {
				System.out.println("Interface: " + interfaceId + "/" + i + " empty");
				continue;
			}
			System.out.println("Interface: " + interfaceId + "/" + i + " type " + child.type + " at " + child.x + "," + child.y + " " + child.width + "x" + child.height + " overlayer " + child.overlayer + " hidden " + child.hidden + " if3 " + child.if3 + " clientCode " + child.clientCode + " handlers " + child.hasEventHandlers + (System.getProperty("9lite.debugInterfaceText") != null ? " text " + child.text.toString() + debugOps(child) : ""));
		}
	}

	@OriginalMember(owner = "client!eb", name = "d", descriptor = "(I)V")
	public static void reset() {
		components = new Component[interfaceProvider.capacity()][];
		interfaceLoaded = new boolean[interfaceProvider.capacity()];
		defaultTabOwner = -1;
		selectedTabOwner = -1;
		selectedTabSlot = -1;
	}

	@OriginalMember(owner = "client!i", name = "i", descriptor = "(Z)V")
	public static void redrawActiveInterfaces() {
		for (@Pc(6) ComponentPointer ptr = (ComponentPointer) openInterfaces.head(); ptr != null; ptr = (ComponentPointer) openInterfaces.next()) {
			@Pc(14) int interfaceId = ptr.interfaceId;
			if (load(interfaceId)) {
				@Pc(21) boolean isIf3 = true;
				@Pc(25) Component[] comps = components[interfaceId];
				@Pc(27) int parentId;
				for (parentId = 0; parentId < comps.length; parentId++) {
					if (comps[parentId] != null) {
						isIf3 = comps[parentId].if3;
						break;
					}
				}
				if (!isIf3) {
					parentId = (int) ptr.key;
					@Pc(60) Component parent = getComponent(parentId);
					if (parent != null) {
						redraw(parent);
					}
				}
			}
		}
	}

	public static void fullRedrawAllInterfaces() {
		// Loop over all the possible interfaces
		for (int i = 0; i < components.length; i++) {
			if (components[i] == null) {
				load(i);
			}
			if (components[i] == null) {
				continue;
			}
			for (int j = 0; j < components[i].length; j++) {
				if (components[i][j] != null) {
					redraw(components[i][j]);
				}
			}
		}
	}

	@OriginalMember(owner = "client!af", name = "a", descriptor = "(BI)Lclient!be;")
	public static Component getComponent(@OriginalArg(1) int id) {
		try {
			@Pc(7) int parent = id >> 16;
			@Pc(18) int child = id & 0xFFFF;
			if (components == null || parent < 0 || components.length <= parent) {
				return null;
			}
			if (components[parent] == null || components[parent].length == 0
				|| components[parent].length <= child || components[parent][child] == null) {
				@Pc(33) boolean success = load(parent);
				if (!success) {
					return null;
				}
			}
			if (components[parent] == null || components[parent].length == 0 || components[parent].length <= child) {
				return null;
			}
			return components[parent][child];
		} catch (Exception ex) {
			ex.printStackTrace();
			return null;
		}
	}

	@OriginalMember(owner = "client!client", name = "b", descriptor = "(Lclient!be;)Lclient!bf;")
	public static ServerActiveProperties getServerActiveProperties(@OriginalArg(0) Component component) {
		@Pc(13) ServerActiveProperties props = (ServerActiveProperties) properties.get(((long) component.id << 32) + (long) component.createdComponentId);
		return props == null ? component.properties : props;
	}

	@OriginalMember(owner = "client!dg", name = "a", descriptor = "(ILclient!be;)V")
	public static void redraw(@OriginalArg(1) Component component) {
		if (currentRenderLoop == component.rectangleLoop) {
			rectangleDirty[component.rectangle] = true;
		}
	}

	@OriginalMember(owner = "client!qj", name = "a", descriptor = "(Lclient!be;BI)Lclient!na;")
	public static JagString getOp(@OriginalArg(0) Component component, @OriginalArg(2) int opIndex) {
		if (!getServerActiveProperties(component).isButtonEnabled(opIndex) && component.onOptionClick == null) {
			return null;
		} else if (component.ops == null || component.ops.length <= opIndex || component.ops[opIndex] == null || component.ops[opIndex].trim().length() == 0) {
			return Cheat.qaOpTest ? JagString.concatenate(new JagString[]{HIDDEN_OPTION_PREFIX, JagString.parseInt(opIndex)}) : null;
		} else {
			return component.ops[opIndex];
		}
	}

	@OriginalMember(owner = "client!qf", name = "a", descriptor = "(BII)Lclient!be;")
	public static Component getComponent(@OriginalArg(1) int parentId, @OriginalArg(2) int childId) {
		@Pc(7) Component parent = getComponent(parentId);
		if (childId == -1) {
			return parent;
		} else if (parent == null || parent.createdComponents == null || parent.createdComponents.length <= childId) {
			return null;
		} else {
			return parent.createdComponents[childId];
		}
	}

	@OriginalMember(owner = "client!gg", name = "e", descriptor = "(II)V")
	public static void resetAnimations(@OriginalArg(0) int interfaceId) {
		if (!load(interfaceId)) {
			return;
		}
		@Pc(15) Component[] children = components[interfaceId];
		for (@Pc(17) int i = 0; i < children.length; i++) {
			@Pc(29) Component child = children[i];
			if (child != null) {
				child.seqNextFrame = 1;
				child.seqFrame = 0;
				child.seqCycle = 0;
			}
		}
	}

	@OriginalMember(owner = "client!rb", name = "a", descriptor = "(ZB)V")
	public static void layoutTopLevel(@OriginalArg(0) boolean forceResize) {
		layoutInterface(GameShell.canvasHeight, forceResize, topLevelInterface, GameShell.canvasWidth);
	}

	@OriginalMember(owner = "client!ta", name = "a", descriptor = "(IZIII)V")
	public static void layoutInterface(@OriginalArg(0) int height, @OriginalArg(1) boolean forceResize, @OriginalArg(3) int interfaceId, @OriginalArg(4) int width) {
		if (load(interfaceId)) {
			layoutComponents(-1, forceResize, width, height, components[interfaceId]);
		}
	}

	@OriginalMember(owner = "client!bg", name = "a", descriptor = "(Lclient!be;ZI)V")
	public static void layoutComponent(@OriginalArg(0) Component component, @OriginalArg(1) boolean forceResize) {
		@Pc(20) int scrollW = component.scrollMaxH == 0 ? component.width : component.scrollMaxH;
		@Pc(32) int scrollH = component.scrollMaxV == 0 ? component.height : component.scrollMaxV;
		layoutComponents(component.id, forceResize, scrollW, scrollH, components[component.id >> 16]);
		if (component.createdComponents != null) {
			layoutComponents(component.id, forceResize, scrollW, scrollH, component.createdComponents);
		}
		@Pc(66) ComponentPointer ptr = (ComponentPointer) openInterfaces.get(component.id);
		if (ptr != null) {
			layoutInterface(scrollH, forceResize, ptr.interfaceId, scrollW);
		}
	}

	@OriginalMember(owner = "client!vk", name = "a", descriptor = "(IZIII[Lclient!be;)V")
	public static void layoutComponents(@OriginalArg(0) int overlayerId, @OriginalArg(1) boolean forceResize, @OriginalArg(2) int width, @OriginalArg(4) int height, @OriginalArg(5) Component[] children) {
		for (@Pc(3) int i = 0; i < children.length; i++) {
			@Pc(19) Component child = children[i];
			if (child != null && child.overlayer == overlayerId) {
				calculateSize(height, width, child, forceResize);
				calculatePosition(child, height, width);
				if (child.scrollMaxH - child.width < child.scrollX) {
					child.scrollX = child.scrollMaxH - child.width;
				}
				if (child.scrollY > child.scrollMaxV - child.height) {
					child.scrollY = child.scrollMaxV - child.height;
				}
				if (child.scrollY < 0) {
					child.scrollY = 0;
				}
				if (child.scrollX < 0) {
					child.scrollX = 0;
				}
				if (child.type == 0) {
					layoutComponent(child, forceResize);
				}
			}
		}
	}

	@OriginalMember(owner = "client!fn", name = "c", descriptor = "(II)V")
	public static void runOnLoadScripts(@OriginalArg(0) int interfaceId) {
		if (interfaceId == -1 || !load(interfaceId)) {
			return;
		}
		@Pc(31) Component[] children = components[interfaceId];
		for (@Pc(33) int i = 0; i < children.length; i++) {
			@Pc(41) Component child = children[i];
			if (child != null && child.onLoad != null) {
				// 9Lite: steps 653 and 656. A re-run of an on-load script on an already
				// loaded interface must start with no script-created children, as on a
				// fresh load. Some on-load scripts append children with
				// getExtraChildGap without clearing first, so every re-run added another
				// full set. Only the components measured to do that on themselves are
				// cleared, so other tabs' dynamic children are left alone.
				boolean clearCreated = clearsCreatedOnLoad(interfaceId, i);
				if (clearCreated) {
					child.createdComponents = null;
				}
				@Pc(50) HookRequest hookRequest = new HookRequest();
				hookRequest.arguments = child.onLoad;
				hookRequest.source = child;
				ScriptRunner.run(2000000, hookRequest);
			}
		}
	}

	/** Latest skills tab change seen by the client, so a plugin toggle re-runs the scripts once. */
	private static int seenSkillTabRevision;

	/**
	 * 9Lite: re-run the skills tab's stat hooks after Virtual Levels starts, stops
	 * or changes an option while the tab is already open. The client's own stat
	 * packet only fires on a stat change, so a toggle would otherwise keep the
	 * old text until the next level-up.
	 */
	public static void refreshSkillTab() {
		final int revision = LiteHooks.skillTabRevision();
		if (revision == seenSkillTabRevision) {
			return;
		}
		seenSkillTabRevision = revision;
		if (components == null || components.length <= 320 || components[320] == null) {
			return;
		}
		for (Component child : components[320]) {
			if (child != null && child.onStatTransmit != null) {
				HookRequest request = new HookRequest();
				request.source = child;
				request.arguments = child.onStatTransmit;
				lowPriorityRequests.addTail(request);
			}
		}
	}

	/**
	 * 9Lite: step 656. The on-load components whose script appends extra children to
	 * themselves with getExtraChildGap and does not clear them first. Script 1087 -> 1088
	 * adds the eight border sprites for 590/1, 746/74, 752/2, 768/10 and 793/0; script
	 * 1369 -> 1088 adds the world map border for 755/0. The other on-load chains that
	 * append clear first (651 clears before 584, 3387 before 2601, 1298 before 2786,
	 * 1509 before 1088) or write fixed slots, so they are not listed here.
	 */
	private static boolean clearsCreatedOnLoad(@OriginalArg(0) int interfaceId, @OriginalArg(1) int componentId) {
		if (interfaceId == 590) {
			return componentId == 1;
		}
		if (interfaceId == 746) {
			return componentId == 74;
		}
		if (interfaceId == 752) {
			return componentId == 2;
		}
		if (interfaceId == 755) {
			return componentId == 0;
		}
		if (interfaceId == 768) {
			return componentId == 10;
		}
		if (interfaceId == 793) {
			return componentId == 0;
		}
		return false;
	}

	@OriginalMember(owner = "client!ke", name = "a", descriptor = "(ZLclient!wk;Z)V")
	public static void closeInterface(@OriginalArg(0) boolean shouldUnload, @OriginalArg(1) ComponentPointer pointer) {
		@Pc(9) int componentId = (int) pointer.key;
		@Pc(16) int interfaceId = pointer.interfaceId;
		pointer.unlink();
		if (shouldUnload) {
			unload(interfaceId);
		}
		removeProperties(interfaceId);
		@Pc(32) Component component = getComponent(componentId);
		if (component != null) {
			redraw(component);
		}
		@Pc(41) int menuSize = MiniMenu.size;
		@Pc(43) int maxWidth;
		for (maxWidth = 0; maxWidth < menuSize; maxWidth++) {
			if (isInterfaceAction(MiniMenu.actions[maxWidth])) {
				MiniMenu.remove(maxWidth);
			}
		}
		if (MiniMenu.size == 1) {
			Cs1ScriptRunner.isMenuOpen = false;
			redrawScreen(menuX, menuWidth, menuY, menuHeight);
		} else {
			redrawScreen(menuX, menuWidth, menuY, menuHeight);
			maxWidth = Fonts.b12Full.getStringWidth(LocalizedText.CHOOSE_OPTION);
			for (@Pc(75) int i = 0; i < MiniMenu.size; i++) {
				@Pc(88) int opWidth = Fonts.b12Full.getStringWidth(MiniMenu.getOp(i));
				if (maxWidth < opWidth) {
					maxWidth = opWidth;
				}
			}
			menuHeight = MiniMenu.size * 15 + (useStyledMenu ? 26 : 22);
			menuWidth = maxWidth + 8;
		}
		if (topLevelInterface != -1) {
			runScripts(1, topLevelInterface);
		}
	}

	@OriginalMember(owner = "client!ii", name = "a", descriptor = "(Lclient!be;III)V")
	public static void calculatePosition(@OriginalArg(0) Component component, @OriginalArg(2) int parentH, @OriginalArg(3) int parentW) {
		if (component.xMode == 0) {
			component.y = component.baseY;
		} else if (component.xMode == 1) {
			component.y = (parentH - component.height) / 2 + component.baseY;
		} else if (component.xMode == 2) {
			component.y = parentH - component.height - component.baseY;
		} else if (component.xMode == 3) {
			component.y = component.baseY * parentH >> 14;
		} else if (component.xMode == 4) {
			component.y = (parentH * component.baseY >> 14) + (parentH - component.height) / 2;
		} else {
			component.y = parentH - (parentH * component.baseY >> 14) - component.height;
		}
		if (component.yMode == 0) {
			component.x = component.baseX;
		} else if (component.yMode == 1) {
			component.x = component.baseX + (parentW - component.width) / 2;
		} else if (component.yMode == 2) {
			component.x = parentW - component.baseX - component.width;
		} else if (component.yMode == 3) {
			component.x = component.baseX * parentW >> 14;
		} else if (component.yMode == 4) {
			component.x = (component.baseX * parentW >> 14) + (parentW - component.width) / 2;
		} else {
			component.x = parentW - (parentW * component.baseX >> 14) - component.width;
		}
		if (!Cheat.qaOpTest || getServerActiveProperties(component).events == 0 && component.type != 0) {
			return;
		}
		if (component.y < 0) {
			component.y = 0;
		} else if (component.height + component.y > parentH) {
			component.y = parentH - component.height;
		}
		if (component.x < 0) {
			component.x = 0;
		} else if (parentW < component.x + component.width) {
			component.x = parentW - component.width;
		}
	}

	@OriginalMember(owner = "client!fn", name = "a", descriptor = "(ILclient!be;)V")
	public static void update(@OriginalArg(1) Component component) {
		@Pc(7) Component parent = getParent(component);
		@Pc(19) int parentW;
		@Pc(17) int parentH;
		if (parent == null) {
			parentH = GameShell.canvasHeight;
			parentW = GameShell.canvasWidth;
		} else {
			parentH = parent.height;
			parentW = parent.width;
		}
		calculateSize(parentH, parentW, component, false);
		calculatePosition(component, parentH, parentW);
	}

	@OriginalMember(owner = "client!lk", name = "a", descriptor = "(IIILclient!be;Z)V")
	public static void calculateSize(@OriginalArg(0) int parentH, @OriginalArg(2) int parentW, @OriginalArg(3) Component component, @OriginalArg(4) boolean triggerResize) {
		@Pc(4) int oldW = component.width;
		@Pc(7) int oldH = component.height;
		if (component.dynamicWidthValue == 0) {
			component.width = component.baseWidth;
		} else if (component.dynamicWidthValue == 1) {
			component.width = parentW - component.baseWidth;
		} else if (component.dynamicWidthValue == 2) {
			component.width = component.baseWidth * parentW >> 14;
		} else if (component.dynamicWidthValue == 3) {
			if (component.type == 2) {
				component.width = component.baseWidth * 32 + (component.baseWidth - 1) * component.invMarginX;
			} else if (component.type == 7) {
				component.width = component.baseWidth * 115 + component.invMarginX * (component.baseWidth - 1);
			}
		}
		if (component.dynamicHeightValue == 0) {
			component.height = component.baseHeight;
		} else if (component.dynamicHeightValue == 1) {
			component.height = parentH - component.baseHeight;
		} else if (component.dynamicHeightValue == 2) {
			component.height = parentH * component.baseHeight >> 14;
		} else if (component.dynamicHeightValue == 3) {
			if (component.type == 2) {
				component.height = (component.baseHeight - 1) * component.invMarginY + component.baseHeight * 32;
			} else if (component.type == 7) {
				component.height = component.baseHeight * 12 + (component.baseHeight - 1) * component.invMarginY;
			}
		}
		if (component.dynamicWidthValue == 4) {
			component.width = component.aspectWidth * component.height / component.aspectHeight;
		}
		if (component.dynamicHeightValue == 4) {
			component.height = component.aspectHeight * component.width / component.aspectWidth;
		}
		if (Cheat.qaOpTest && (getServerActiveProperties(component).events != 0 || component.type == 0)) {
			if (component.height < 5 && component.width < 5) {
				component.height = 5;
				component.width = 5;
			} else {
				if (component.width <= 0) {
					component.width = 5;
				}
				if (component.height <= 0) {
					component.height = 5;
				}
			}
		}
		if (component.clientCode == 1337) {
			gameViewportComponent = component;
		}
		if (triggerResize && component.onResize != null && (oldW != component.width || component.height != oldH)) {
			@Pc(305) HookRequest hookRequest = new HookRequest();
			hookRequest.arguments = component.onResize;
			hookRequest.source = component;
			lowPriorityRequests.addTail(hookRequest);
		}
	}

	@OriginalMember(owner = "client!wl", name = "a", descriptor = "(Lclient!be;I)Lclient!be;")
	public static Component getParent(@OriginalArg(0) Component component) {
		if (component.overlayer != -1) {
			return getComponent(component.overlayer);
		}
		@Pc(28) int interfaceId = component.id >>> 16;
		@Pc(33) HashTableIterator iter = new HashTableIterator(openInterfaces);
		for (@Pc(38) ComponentPointer ptr = (ComponentPointer) iter.first(); ptr != null; ptr = (ComponentPointer) iter.next()) {
			if (interfaceId == ptr.interfaceId) {
				return getComponent((int) ptr.key);
			}
		}
		return null;
	}

	@OriginalMember(owner = "client!kf", name = "a", descriptor = "(IIBII)V")
	public static void redrawScreen(@OriginalArg(0) int x, @OriginalArg(1) int w, @OriginalArg(3) int y, @OriginalArg(4) int h) {
		for (@Pc(12) int i = 0; i < rectangles; i++) {
			if (rectangleWidth[i] + rectangleX[i] > x && w + x > rectangleX[i] && y < rectangleHeight[i] + rectangleY[i] && rectangleY[i] < y + h) {
				rectangleDirty[i] = true;
			}
		}
	}

	@OriginalMember(owner = "client!we", name = "b", descriptor = "(BI)V")
	public static void removeProperties(@OriginalArg(1) int interfaceId) {
		for (@Pc(11) Node node = properties.head(); node != null; node = properties.next()) {
			if ((node.key >> 48 & 0xFFFFL) == (long) interfaceId) {
				node.unlink();
			}
		}
	}

	@OriginalMember(owner = "client!ed", name = "a", descriptor = "(III)V")
	public static void runScripts(@OriginalArg(1) int scriptId, @OriginalArg(2) int interfaceId) {
		if (load(interfaceId)) {
			runScriptsRecursive(components[interfaceId], scriptId);
		}
	}

	@OriginalMember(owner = "client!aa", name = "a", descriptor = "([Lclient!be;ZI)V")
	public static void runScriptsRecursive(@OriginalArg(0) Component[] children, @OriginalArg(2) int scriptId) {
		for (@Pc(11) int i = 0; i < children.length; i++) {
			@Pc(23) Component child = children[i];
			if (child != null) {
				if (child.type == 0) {
					if (child.createdComponents != null) {
						runScriptsRecursive(child.createdComponents, scriptId);
					}
					@Pc(49) ComponentPointer ptr = (ComponentPointer) openInterfaces.get(child.id);
					if (ptr != null) {
						runScripts(scriptId, ptr.interfaceId);
					}
				}
				@Pc(72) HookRequest hookRequest;
				if (scriptId == 0 && child.onDialogAbort != null) {
					hookRequest = new HookRequest();
					hookRequest.arguments = child.onDialogAbort;
					hookRequest.source = child;
					ScriptRunner.run(hookRequest);
				}
				if (scriptId == 1 && child.onWidgetsOpenClose != null) {
					if (child.createdComponentId >= 0) {
						@Pc(103) Component parent = getComponent(child.id);
						if (parent == null || parent.createdComponents == null || child.createdComponentId >= parent.createdComponents.length || parent.createdComponents[child.createdComponentId] != child) {
							continue;
						}
					}
					hookRequest = new HookRequest();
					hookRequest.arguments = child.onWidgetsOpenClose;
					hookRequest.source = child;
					ScriptRunner.run(hookRequest);
				}
			}
		}
	}

	@OriginalMember(owner = "client!eg", name = "a", descriptor = "(IIIIIIII)V")
	public static void processSubInterface(@OriginalArg(0) int scrollY, @OriginalArg(1) int y, @OriginalArg(3) int scrollX, @OriginalArg(4) int h, @OriginalArg(5) int interfaceId, @OriginalArg(6) int x, @OriginalArg(7) int w) {
		if (load(interfaceId)) {
			processComponents(components[interfaceId], -1, x, y, h, w, scrollY, scrollX);
		}
	}

	@OriginalMember(owner = "client!client", name = "a", descriptor = "([Lclient!be;IIIIIII)V")
	/** Wall clock of the last -D9lite.debugInterfaceLive dump, so it prints once a second. */
	static long lastLiveInterfaceDump;

	public static void processComponents(@OriginalArg(0) Component[] children, @OriginalArg(1) int overlayerId, @OriginalArg(2) int clipLeft, @OriginalArg(3) int clipTop, @OriginalArg(4) int clipRight, @OriginalArg(5) int clipBottom, @OriginalArg(6) int parentX, @OriginalArg(7) int parentY) {
		@Pc(-1) String liveInterface = System.getProperty("9lite.debugInterfaceLive");
		if (liveInterface != null) {
			// The cache loads these children at 0,0 0x0 and CS2 scripts position them, so the
			// load-time dump cannot say where a tab ends up. This one prints - once a second -
			// only the children that have a size, which is what a click could ever reach.
			@Pc(-1) Component anyChild = null;
			for (@Pc(-1) int i = 0; i < children.length && anyChild == null; i++) {
				anyChild = children[i];
			}
			if (anyChild != null && liveInterface.equals(Integer.toString(anyChild.id >> 16))) {
				@Pc(-1) long now = System.currentTimeMillis();
				if (now - lastLiveInterfaceDump > 1000L) {
					lastLiveInterfaceDump = now;
					System.out.println("LiveInterface: " + liveInterface + " sized children:");
					for (@Pc(-1) int i = 0; i < children.length; i++) {
						@Pc(-1) Component sized = children[i];
						if (sized != null && sized.width > 0) {
							// Step 601: with -D9lite.debugInterfaceText the dump also says what the part
							// holds and its first option, which is how a run finds the child to press.
							final @Pc(-1) boolean text = System.getProperty("9lite.debugInterfaceText") != null;
							System.out.println("LiveInterface: " + liveInterface + "/" + i + " type " + sized.type + " at " + sized.x + "," + sized.y + " " + sized.width + "x" + sized.height + " overlayer " + sized.overlayer + " hidden " + sized.hidden + " if3 " + sized.if3 + " clientCode " + sized.clientCode + " handlers " + sized.hasEventHandlers + (text ? " text \"" + (sized.text == null ? "" : sized.text.toString().replace('\n', ' ')) + "\" op \"" + (sized.ops != null && sized.ops.length > 0 && sized.ops[0] != null ? sized.ops[0].toString() : "") + "\"" : ""));
						}
					}
				}
			}
		}
		if (Boolean.getBoolean("9lite.debugShowTabs")) {
			// The tab strip of the fixed frame (548) and the resizable one (746) ships hidden; this
			// clears the flag on every child whose first option is a tab name. Debug only, and
			// idempotent, so it can run every frame.
			showTabStrip(children);
		}
		showDefaultTab(ownerInterface(children), children);
		if (pendingTabFrames > 0 && ownerInterface(children) == pendingTabOwner) {
			pendingTabFrames--;
			showTabSlot(pendingTabOwner, pendingTabSlot);
		}
		// -D9lite.debugHidePanes=true hides every pane once, so the guard below can be
		// seen working in a run.
		if (Boolean.getBoolean("9lite.debugHidePanes") && !debugPanesHidden) {
			debugPanesHidden = true;
			final int debugOwner = ownerInterface(children);
			final int debugFirst = debugOwner == 746 ? 93 : 83;
			for (int i = debugFirst; i < debugFirst + 15 && i < children.length; i++) {
				if (children[i] != null) {
					children[i].hidden = true;
				}
			}
			System.out.println("Tab: debug hid every pane of " + debugOwner);
		}
		keepTabShown(ownerInterface(children), children);
		@Pc(-1) String debugSlot = System.getProperty("9lite.debugShowSlot");
		if (debugSlot != null) {
			// The frame gets every tab interface opened into its own slot (548/83..97) and shows
			// one of them; this shows a chosen slot instead. -D9lite.debugShowSlot=94 is Options.
			debugShowSlot(children, Integer.parseInt(debugSlot.trim()));
		}
		if (Boolean.getBoolean("9lite.debugFrame")) {
			debugFrame(children);
		}
		if (Boolean.getBoolean("9lite.debugSlots")) {
			debugSlots(ownerInterface(children), children);
		}
		@Pc(-1) String debugScript = System.getProperty("9lite.debugRunScript");
		if (debugScript != null) {
			debugRunScript(debugScript.trim());
		}
		@Pc(-1) String debugLoad = System.getProperty("9lite.debugLoadInterface");
		if (debugLoad != null) {
			debugLoadInterface(Integer.parseInt(debugLoad.trim()));
		}
		@Pc(-1) String debugTab = System.getProperty("9lite.debugTab");
		if (debugTab != null) {
			debugSelectTab(debugTab.trim());
		}
		for (@Pc(1) int i = 0; i < children.length; i++) {
			@Pc(9) Component component = children[i];
			if (component != null && component.overlayer == overlayerId && (!component.if3 || component.type == 0 || component.hasEventHandlers || getServerActiveProperties(component).events != 0 || component == Cs1ScriptRunner.dragParentComponent || component.clientCode == 1338) && (!component.if3 || !isHidden(component))) {
				@Pc(50) int absX = component.x + parentX;
				@Pc(55) int absY = component.y + parentY;
				@Pc(61) int left;
				@Pc(63) int top;
				@Pc(65) int right;
				@Pc(67) int bottom;
				if (component.type == 2) {
					left = clipLeft;
					top = clipTop;
					right = clipRight;
					bottom = clipBottom;
				} else {
					@Pc(73) int compRight = absX + component.width;
					@Pc(78) int compBottom = absY + component.height;
					if (component.type == 9) {
						compRight++;
						compBottom++;
					}
					left = absX > clipLeft ? absX : clipLeft;
					top = absY > clipTop ? absY : clipTop;
					right = compRight < clipRight ? compRight : clipRight;
					bottom = compBottom < clipBottom ? compBottom : clipBottom;
				}
				if (Boolean.getBoolean("9lite.debugClick") && Mouse.lastMouseX >= left && Mouse.lastMouseY >= top && Mouse.lastMouseX < right && Mouse.lastMouseY < bottom) {
					// The hover half of -D9lite.debugClick: which component is under the
					// pointer, as interface/child and where the client thinks it is. Printed
					// once per component rather than every frame.
					@Pc(-1) String hover = "Hover: " + (component.id >> 16) + "/" + (component.id & 0xffff) + " type " + component.type + " at " + absX + "," + absY + " " + component.width + "x" + component.height + " clipped " + left + "," + top + " " + (right - left) + "x" + (bottom - top) + (component.if3 ? " active" : "");
					if (!hover.equals(lastHoverDebug)) {
						lastHoverDebug = hover;
						System.out.println(hover);
					}
				}
				if (Mouse.lastMouseX >= absX && Mouse.lastMouseY >= absY
					&& Mouse.lastMouseX < absX + component.width && Mouse.lastMouseY < absY + component.height
					&& (component.buttonType != 0 || component.type == 2 || getOp(component, 0) != null)) {
					liteClickableUnderPointer = component;
				}
				if (component == Cs1ScriptRunner.draggedComponent) {
					dragSourceFound = true;
					dragSourceX = absX;
					dragSourceY = absY;
				}
				if (!component.if3 || left < right && top < bottom) {
					if (component.type == 0) {
						if (!component.if3 && isHidden(component) && hoveredComponent != component) {
							continue;
						}
						if (component.noClickThrough && Mouse.lastMouseX >= left && Mouse.lastMouseY >= top && Mouse.lastMouseX < right && Mouse.lastMouseY < bottom) {
							for (@Pc(164) HookRequest req = (HookRequest) lowPriorityRequests.head(); req != null; req = (HookRequest) lowPriorityRequests.next()) {
								if (req.cancelOnMouseExit) {
									req.unlink();
									req.source.mouseOver = false;
								}
							}
							if (Cs1ScriptRunner.dragElapsedTicks == 0) {
								Cs1ScriptRunner.draggedComponent = null;
								Cs1ScriptRunner.dragParentComponent = null;
							}
							worldMapDragState = 0;
						}
					}
					if (component.if3) {
						@Pc(207) boolean isHovered;
						isHovered = Mouse.lastMouseX >= left && Mouse.lastMouseY >= top && Mouse.lastMouseX < right && Mouse.lastMouseY < bottom;
						@Pc(212) boolean isPressed = Mouse.pressedButton == 1 && isHovered;
						@Pc(221) boolean isClicked = Mouse.clickButton == 1 && Mouse.clickX >= left && Mouse.clickY >= top && Mouse.clickX < right && Mouse.clickY < bottom;
						if (isTapThroughChat(component)) {
							isHovered = false;
							isPressed = false;
							isClicked = false;
						}
						@Pc(243) int j;
						@Pc(322) int k;
						if (component.keyCodes != null) {
							for (j = 0; j < component.keyCodes.length; j++) {
								if (Keyboard.pressedKeys[component.keyCodes[j]]) {
									if (component.keyRepeatTimers == null || client.loop >= component.keyRepeatTimers[j]) {
										@Pc(279) byte modifier = component.keyModifiers[j];
										if (modifier == 0 || ((modifier & 0x2) == 0 || Keyboard.pressedKeys[Keyboard.KEY_ALT]) && ((modifier & 0x1) == 0 || Keyboard.pressedKeys[Keyboard.KEY_CTRL]) && ((modifier & 0x4) == 0 || Keyboard.pressedKeys[Keyboard.KEY_SHIFT])) {
											ClientProt.sendButtonClick(JagString.EMPTY, -1, j + 1, component.id);
											k = component.keyRepeatDelays[j];
											if (component.keyRepeatTimers == null) {
												component.keyRepeatTimers = new int[component.keyCodes.length];
											}
											if (k == 0) {
												component.keyRepeatTimers[j] = Integer.MAX_VALUE;
											} else {
												component.keyRepeatTimers[j] = client.loop + k;
											}
										}
									}
								} else if (component.keyRepeatTimers != null) {
									component.keyRepeatTimers[j] = 0;
								}
							}
						}
						if (isClicked) {
							Cs1ScriptRunner.startComponentDrag(Mouse.clickY - absY, Mouse.clickX - absX, component);
						}
						if (Cs1ScriptRunner.draggedComponent != null && Cs1ScriptRunner.draggedComponent != component && isHovered && getServerActiveProperties(component).isDragTarget()) {
							dragTargetComponent = component;
						}
						if (component == Cs1ScriptRunner.dragParentComponent) {
							dragParentFound = true;
							Cs1ScriptRunner.dragBoundsMinX = absX;
							dragParentY = absY;
						}
						if (component.hasEventHandlers || component.clientCode != 0) {
							@Pc(399) HookRequest request;
							if (isHovered && MouseWheel.wheelRotation != 0 && component.onScroll != null) {
								MouseWheel.wheelConsumed = true;
								request = new HookRequest();
								request.cancelOnMouseExit = true;
								request.source = component;
								request.mouseY = MouseWheel.wheelRotation;
								request.arguments = component.onScroll;
								lowPriorityRequests.addTail(request);
								// 9Lite: the notch is spent, so the pending count starts again from
								// zero - otherwise the same one would scroll this interface again on
								// the next pass (the count now carries over between frames).
								MouseWheel.wheelRotation = 0;
							}
							if (Cs1ScriptRunner.draggedComponent != null || clickedInventoryComponent != null || Cs1ScriptRunner.isMenuOpen || component.clientCode != 1400 && worldMapDragState > 0) {
								isClicked = false;
								isPressed = false;
								isHovered = false;
							}
							@Pc(508) int skill;
							if (component.clientCode != 0) {
								if (component.clientCode == 1337) {
									gameViewportComponent = component;
									redraw(component);
									continue;
								}
								if (component.clientCode == 1338) {
									if (isClicked) {
										clickOffsetX = Mouse.clickX - absX;
										MiniMenu.clickOffsetY = Mouse.clickY - absY;
									}
									continue;
								}
								if (component.clientCode == 1400) {
									WorldMap.component = component;
									if (isClicked) {
										if (Keyboard.pressedKeys[Keyboard.KEY_CTRL] && LoginManager.staffModLevel > 0) {
											j = (int) ((double) (Mouse.clickX - absX - component.width / 2) * 2.0D / (double) WorldMap.zoom);
											skill = (int) ((double) (Mouse.clickY - absY - component.height / 2) * 2.0D / (double) WorldMap.zoom);
											k = WorldMap.viewX + j;
											@Pc(516) int mapY = WorldMap.viewY + skill;
											@Pc(520) int tileX = k + WorldMap.originX;
											@Pc(528) int tileY = WorldMap.length + WorldMap.originY - mapY - 1;
											Cheat.teleport(tileX, tileY, 0);
											ClientProt.closeWidget();
											continue;
										}
										worldMapDragState = 1;
										Cs1ScriptRunner.dragStartMouseX = Mouse.lastMouseX;
										Cs1ScriptRunner.dragStartMouseY = Mouse.lastMouseY;
										continue;
									}
									if (isPressed && worldMapDragState > 0) {
										if (worldMapDragState == 1 && (Cs1ScriptRunner.dragStartMouseX != Mouse.lastMouseX || Cs1ScriptRunner.dragStartMouseY != Mouse.lastMouseY)) {
											worldMapDragStartX = WorldMap.viewX;
											worldMapDragStartY = WorldMap.viewY;
											worldMapDragState = 2;
										}
										if (worldMapDragState == 2) {
											WorldMap.setViewX(worldMapDragStartX + (int) ((double) (Cs1ScriptRunner.dragStartMouseX - Mouse.lastMouseX) * 2.0D / (double) WorldMap.targetZoom));
											WorldMap.setViewY(worldMapDragStartY + (int) ((double) (Cs1ScriptRunner.dragStartMouseY - Mouse.lastMouseY) * 2.0D / (double) WorldMap.targetZoom));
										}
										continue;
									}
									worldMapDragState = 0;
									continue;
								}
								if (component.clientCode == 1401) {
									if (isPressed) {
										WorldMap.setViewFromMousePosition(component.width, Mouse.lastMouseY - absY, Mouse.lastMouseX - absX, component.height);
									}
									continue;
								}
								if (component.clientCode == 1402) {
									if (!GlRenderer.enabled) {
										redraw(component);
									}
									continue;
								}
							}
							if (!component.dragging && isClicked) {
								component.dragging = true;
								if (component.onClickRepeat != null) {
									request = new HookRequest();
									request.cancelOnMouseExit = true;
									request.source = component;
									request.mouseX = Mouse.clickX - absX;
									request.mouseY = Mouse.clickY - absY;
									request.arguments = component.onClickRepeat;
									lowPriorityRequests.addTail(request);
								}
							}
							if (component.dragging && isPressed && component.onDrag != null) {
								request = new HookRequest();
								request.cancelOnMouseExit = true;
								request.source = component;
								request.mouseX = Mouse.lastMouseX - absX;
								request.mouseY = Mouse.lastMouseY - absY;
								request.arguments = component.onDrag;
								lowPriorityRequests.addTail(request);
							}
							if (component.dragging && !isPressed) {
								component.dragging = false;
								if (component.onRelease != null) {
									request = new HookRequest();
									request.cancelOnMouseExit = true;
									request.source = component;
									request.mouseX = Mouse.lastMouseX - absX;
									request.mouseY = Mouse.lastMouseY - absY;
									request.arguments = component.onRelease;
									mediumPriorityRequests.addTail(request);
								}
							}
							if (isPressed && component.onHold != null) {
								request = new HookRequest();
								request.cancelOnMouseExit = true;
								request.source = component;
								request.mouseX = Mouse.lastMouseX - absX;
								request.mouseY = Mouse.lastMouseY - absY;
								request.arguments = component.onHold;
								lowPriorityRequests.addTail(request);
							}
							if (!component.mouseOver && isHovered) {
								component.mouseOver = true;
								if (component.onMouseOver != null) {
									request = new HookRequest();
									request.cancelOnMouseExit = true;
									request.source = component;
									request.mouseX = Mouse.lastMouseX - absX;
									request.mouseY = Mouse.lastMouseY - absY;
									request.arguments = component.onMouseOver;
									lowPriorityRequests.addTail(request);
								}
							}
							if (component.mouseOver && isHovered && component.onMouseRepeat != null) {
								request = new HookRequest();
								request.cancelOnMouseExit = true;
								request.source = component;
								request.mouseX = Mouse.lastMouseX - absX;
								request.mouseY = Mouse.lastMouseY - absY;
								request.arguments = component.onMouseRepeat;
								lowPriorityRequests.addTail(request);
							}
							if (component.mouseOver && !isHovered) {
								component.mouseOver = false;
								if (component.onMouseLeave != null) {
									request = new HookRequest();
									request.cancelOnMouseExit = true;
									request.source = component;
									request.mouseX = Mouse.lastMouseX - absX;
									request.mouseY = Mouse.lastMouseY - absY;
									request.arguments = component.onMouseLeave;
									mediumPriorityRequests.addTail(request);
								}
							}
							if (component.onTimer != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onTimer;
								highPriorityRequests.addTail(request);
							}
							@Pc(966) HookRequest request2;
							if (component.onVarcTransmit != null && VarcDomain.updatedVarcsWriterIndex > component.updatedVarcsReaderIndex) {
								// 9Lite: step 656. The world map (755/0) sets script 1369 on varclient_622
								// transmit; that script calls 1088, which appends another eight
								// border sprites without clearing first. Rebuild them from empty.
								if (component.id == 755 << 16) {
									component.createdComponents = null;
								}
								if (component.varcTriggers == null || VarcDomain.updatedVarcsWriterIndex - component.updatedVarcsReaderIndex > 32) {
									request = new HookRequest();
									request.source = component;
									request.arguments = component.onVarcTransmit;
									lowPriorityRequests.addTail(request);
								} else {
									checkVarcs:
									for (j = component.updatedVarcsReaderIndex; j < VarcDomain.updatedVarcsWriterIndex; j++) {
										skill = VarcDomain.updatedVarcs[j & 0x1F];
										for (k = 0; k < component.varcTriggers.length; k++) {
											if (component.varcTriggers[k] == skill) {
												request2 = new HookRequest();
												request2.source = component;
												request2.arguments = component.onVarcTransmit;
												lowPriorityRequests.addTail(request2);
												break checkVarcs;
											}
										}
									}
								}
								component.updatedVarcsReaderIndex = VarcDomain.updatedVarcsWriterIndex;
							}
							if (component.onVarcstrTransmit != null && VarcDomain.updatedVarcstrsWriterIndex > component.updatedVarcstrsReaderIndex) {
								if (component.varcstrTriggers == null || VarcDomain.updatedVarcstrsWriterIndex - component.updatedVarcstrsReaderIndex > 32) {
									request = new HookRequest();
									request.source = component;
									request.arguments = component.onVarcstrTransmit;
									lowPriorityRequests.addTail(request);
								} else {
									checkVarcstrs:
									for (j = component.updatedVarcstrsReaderIndex; j < VarcDomain.updatedVarcstrsWriterIndex; j++) {
										skill = VarcDomain.updatedVarcstrs[j & 0x1F];
										for (k = 0; k < component.varcstrTriggers.length; k++) {
											if (component.varcstrTriggers[k] == skill) {
												request2 = new HookRequest();
												request2.source = component;
												request2.arguments = component.onVarcstrTransmit;
												lowPriorityRequests.addTail(request2);
												break checkVarcstrs;
											}
										}
									}
								}
								component.updatedVarcstrsReaderIndex = VarcDomain.updatedVarcstrsWriterIndex;
							}
							if (component.onVarpTransmit != null && VarpDomain.updatedVarpsWriterIndex > component.updatedVarpsReaderIndex) {
								if (component.varpTriggers == null || VarpDomain.updatedVarpsWriterIndex - component.updatedVarpsReaderIndex > 32) {
									request = new HookRequest();
									request.source = component;
									request.arguments = component.onVarpTransmit;
									lowPriorityRequests.addTail(request);
								} else {
									checkVarps:
									for (j = component.updatedVarpsReaderIndex; j < VarpDomain.updatedVarpsWriterIndex; j++) {
										skill = VarpDomain.updatedVarps[j & 0x1F];
										for (k = 0; k < component.varpTriggers.length; k++) {
											if (component.varpTriggers[k] == skill) {
												request2 = new HookRequest();
												request2.source = component;
												request2.arguments = component.onVarpTransmit;
												lowPriorityRequests.addTail(request2);
												break checkVarps;
											}
										}
									}
								}
								component.updatedVarpsReaderIndex = VarpDomain.updatedVarpsWriterIndex;
							}
							if (component.onInvTransmit != null && Inv.updatedInventoriesWriterIndex > component.updatedInventoriesReaderIndex) {
								if (component.inventoryTriggers == null || Inv.updatedInventoriesWriterIndex - component.updatedInventoriesReaderIndex > 32) {
									request = new HookRequest();
									request.source = component;
									request.arguments = component.onInvTransmit;
									lowPriorityRequests.addTail(request);
								} else {
									outer:
									for (j = component.updatedInventoriesReaderIndex; j < Inv.updatedInventoriesWriterIndex; j++) {
										skill = Inv.updatedInventories[j & 0x1F];
										for (k = 0; k < component.inventoryTriggers.length; k++) {
											if (component.inventoryTriggers[k] == skill) {
												request2 = new HookRequest();
												request2.source = component;
												request2.arguments = component.onInvTransmit;
												lowPriorityRequests.addTail(request2);
												break outer;
											}
										}
									}
								}
								component.updatedInventoriesReaderIndex = Inv.updatedInventoriesWriterIndex;
							}
							if (component.onStatTransmit != null && PlayerSkillXpTable.updatedStatsWriterIndex > component.updatedStatsReaderIndex) {
								if (component.statTriggers == null || PlayerSkillXpTable.updatedStatsWriterIndex - component.updatedStatsReaderIndex > 32) {
									request = new HookRequest();
									request.source = component;
									request.arguments = component.onStatTransmit;
									lowPriorityRequests.addTail(request);
								} else {
									outer:
									for (j = component.updatedStatsReaderIndex; j < PlayerSkillXpTable.updatedStatsWriterIndex; j++) {
										skill = PlayerSkillXpTable.updatedStats[j & 0x1F];
										for (k = 0; k < component.statTriggers.length; k++) {
											if (component.statTriggers[k] == skill) {
												request2 = new HookRequest();
												request2.source = component;
												request2.arguments = component.onStatTransmit;
												lowPriorityRequests.addTail(request2);
												break outer;
											}
										}
									}
								}
								component.updatedStatsReaderIndex = PlayerSkillXpTable.updatedStatsWriterIndex;
							}
							if (Chat.transmitAt > component.lastTransmitTimer && component.onMsg != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onMsg;
								lowPriorityRequests.addTail(request);
							}
							if (FriendsList.transmitAt > component.lastTransmitTimer && component.onFriendTransmit != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onFriendTransmit;
								lowPriorityRequests.addTail(request);
							}
							if (ClanChat.transmitAt > component.lastTransmitTimer && component.onClanTransmit != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onClanTransmit;
								lowPriorityRequests.addTail(request);
							}
							if (StockMarketManager.transmitAt > component.lastTransmitTimer && component.onStockTransmit != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onStockTransmit;
								lowPriorityRequests.addTail(request);
							}
							if (miscTransmitAt > component.lastTransmitTimer && component.onMiscTransmit != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onMiscTransmit;
								lowPriorityRequests.addTail(request);
							}
							component.lastTransmitTimer = transmitTimer;
							// 9Lite: a locked chatbox (Key Remapping's "Press Enter to Chat") is
							// RuneLite's blockChatInput: keys reach no input, only the chat
							// script's own line is cut off, so dialogs and the options
							// interface still answer Escape and the number keys.
							if (component.onKey != null && !ChatInput.blocks(component)) {
								for (j = 0; j < keyQueueSize; j++) {
									@Pc(1430) HookRequest keyRequest = new HookRequest();
									keyRequest.source = component;
									keyRequest.keyCode = keyCodes[j];
									keyRequest.keyChar = keyChars[j];
									keyRequest.arguments = component.onKey;
									lowPriorityRequests.addTail(keyRequest);
								}
							}
							if (Camera.splineJustFinished && component.onMinimapUnlock != null) {
								request = new HookRequest();
								request.source = component;
								request.arguments = component.onMinimapUnlock;
								lowPriorityRequests.addTail(request);
							}
						}
					}
					if (!component.if3 && Cs1ScriptRunner.draggedComponent == null && clickedInventoryComponent == null && !Cs1ScriptRunner.isMenuOpen) {
						if ((component.hoverOverlayer >= 0 || component.overColor != 0) && Mouse.lastMouseX >= left && Mouse.lastMouseY >= top && Mouse.lastMouseX < right && Mouse.lastMouseY < bottom) {
							if (component.hoverOverlayer >= 0) {
								hoveredComponent = children[component.hoverOverlayer];
							} else {
								hoveredComponent = component;
							}
						}
						if (component.type == 8 && Mouse.lastMouseX >= left && Mouse.lastMouseY >= top && Mouse.lastMouseX < right && Mouse.lastMouseY < bottom) {
							Protocol.tooltipComponent = component;
						}
						if (component.scrollMaxV > component.height) {
							handleScrollbar(Mouse.lastMouseY, component.height, component, Mouse.lastMouseX, absX + component.width, absY, component.scrollMaxV);
						}
					}
					if (component.type == 0) {
						processComponents(children, component.id, left, top, right, bottom, absX - component.scrollX, absY - component.scrollY);
						if (component.createdComponents != null) {
							processComponents(component.createdComponents, component.id, left, top, right, bottom, absX - component.scrollX, absY - component.scrollY);
						}
						@Pc(1595) ComponentPointer subPtr = (ComponentPointer) openInterfaces.get(component.id);
						if (subPtr != null) {
							processSubInterface(absX, top, absY, right, subPtr.interfaceId, left, bottom);
						}
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!aa", name = "a", descriptor = "(SI)Z")
	public static boolean isInterfaceAction(@OriginalArg(0) short actionCode) {
		if (actionCode == 47 || actionCode == 5 || actionCode == 43 || actionCode == 35 || actionCode == 58 || actionCode == 22 || actionCode == 40 || actionCode == 3) {
			return true;
		} else if (actionCode == 9 || actionCode == 12 || actionCode == 1006 || actionCode == 1003) {
			return true;
		} else if (actionCode == 25 || actionCode == 23 || actionCode == 48 || actionCode == 7 || actionCode == 13) {
			return true;
		} else {
			return actionCode == 8 || actionCode == 32 || actionCode == 28 || actionCode == 59 || actionCode == 51 || actionCode == 41;
		}
	}

	@OriginalMember(owner = "client!fm", name = "a", descriptor = "(ZI)V")
	public static void resetToLoginScreen(@OriginalArg(0) boolean fullReset) {
		if (fullReset) {
			if (topLevelInterface != -1) {
				unload(topLevelInterface);
			}
			for (@Pc(18) ComponentPointer ptr = (ComponentPointer) openInterfaces.head(); ptr != null; ptr = (ComponentPointer) openInterfaces.next()) {
				closeInterface(true, ptr);
			}
			topLevelInterface = -1;
			openInterfaces = new HashTable(8);
			reset();
			topLevelInterface = LoginManager.loginScreenId;
			layoutTopLevel(false);
			ScriptRunner.forceRedrawAllRectangles();
			runOnLoadScripts(topLevelInterface);
			if (Boolean.getBoolean("9lite.debugLogin")) {
				dumpLoginScreen();
			}
		}
		MiniMenu.defaultCursorId = -1;
		setCursor(ScriptRunner.scriptCursorId);
		PlayerList.self = new Player();
		PlayerList.self.yFine = 3000;
		PlayerList.self.xFine = 3000;
		if (!GlRenderer.enabled) {
			Flames.load(client.js5Archive8);
			client.setGameState(10);
			return;
		}
		if (Camera.cameraType == 2) {
			Camera.renderX = Camera.lockedTargetX << 7;
			Camera.renderY = Camera.lockedTargetY << 7;
		} else {
			Camera.updateLoginScreenCamera();
		}
		FogManager.setInstantFade();
		LoginManager.setupLoadingScreenRegion();
		client.setGameState(28);
	}

	/** Frames since the last login dump, for {@code -D9lite.debugLogin=true}. */
	private static int debugLoginTicks = 0;

	/**
	 * {@code -D9lite.debugLogin=true} prints every component of the login screen.
	 *
	 * <p>The two fields a player types into are components of the cache's login
	 * interface, and the account plugin fills them by id, so the ids have to be
	 * readable from a plain run.</p>
	 */
	private static void dumpLoginScreen() {
		debugInterface(topLevelInterface);
	}

	/**
	 * Prints the parts of an interface that carry text or keys, which is what the
	 * login screen's two fields are.
	 */
	private static void debugInterfaceText(int interfaceId) {
		final Component[] children = components[interfaceId];
		if (children == null) {
			return;
		}
		for (Component child : children) {
			if (child == null || (!visibleText(child) && child.onKey == null)) {
				continue;
			}
			System.out.println("Login: " + (child.id >> 16) + ":" + (child.id & 0xFFFF)
				+ " hidden " + child.hidden + " key " + (child.onKey != null) + " text " + child.text);
		}
	}

	private static boolean visibleText(Component component) {
		return component.text != null && component.text.toString().trim().length() > 0;
	}

	/** Prints every component of an interface, for the debug flags above. */
	public static void debugInterface(int interfaceId) {
		final Component[] children = components[interfaceId];
		if (children == null) {
			System.out.println("Login: interface " + interfaceId + " has no components");
			return;
		}
		for (Component child : children) {
			if (child == null) {
				continue;
			}
			System.out.println("Login: " + (child.id >> 16) + ":" + (child.id & 0xFFFF)
				+ " type " + child.type + " hidden " + child.hidden
				+ " key " + (child.onKey != null) + " text " + child.text);
		}
	}

	@OriginalMember(owner = "client!jg", name = "a", descriptor = "(IBIII)V")
	public static void forceRedrawScreen(@OriginalArg(0) int x, @OriginalArg(2) int y, @OriginalArg(3) int h, @OriginalArg(4) int w) {
		for (@Pc(3) int i = 0; i < rectangles; i++) {
			if (x < rectangleX[i] + rectangleWidth[i] && x + w > rectangleX[i] && rectangleY[i] + rectangleHeight[i] > y && rectangleY[i] < h + y) {
				rectangleRedraw[i] = true;
			}
		}
	}

	@OriginalMember(owner = "client!jm", name = "a", descriptor = "(Z)V")
	public static void updateLoginScreen() {
		// 9Lite: the account plugin's saved account is sent from here, which is
		// once per frame while the login screens are drawn.
		AutoLogin.check();
		if (Boolean.getBoolean("9lite.debugLogin") && ++debugLoginTicks % 150 == 0) {
			// The title, log in and main menu screens are all interface 744, swapped
			// by its scripts, so the dump repeats and shows the text a field holds.
			System.out.println("Login: screen interface " + topLevelInterface);
			debugInterfaceText(topLevelInterface);
		}
		if (topLevelInterface != -1) {
			updateAnimations(topLevelInterface);
		}
		for (@Pc(15) int i = 0; i < rectangles; i++) {
			if (rectangleDirty[i]) {
				rectangleRedraw[i] = true;
			}
			rectangleDirtySnapshot[i] = rectangleDirty[i];
			rectangleDirty[i] = false;
		}
		Cs1ScriptRunner.gameSceneTooltipX = -1;
		mouseOverInventoryInterface = null;
		currentRenderLoop = client.loop;
		if (GlRenderer.enabled) {
			ScriptRunner.glSceneNeedsRender = true;
		}
		viewportX = -1;
		if (topLevelInterface != -1) {
			rectangles = 0;
			Cs1ScriptRunner.renderTopLevelInterface();
		}
		if (GlRenderer.enabled) {
			GlRaster.resetClipRegion();
		} else {
			SoftwareRaster.resetClip();
		}
		Protocol.sceneDelta = 0;
	}

	@OriginalMember(owner = "client!client", name = "a", descriptor = "(Lclient!be;)Lclient!be;")
	public static Component getDragRenderParent(@OriginalArg(0) Component component) {
		@Pc(4) int depth = getServerActiveProperties(component).getDragDepth();
		if (depth == 0) {
			return null;
		}
		for (@Pc(10) int i = 0; i < depth; i++) {
			component = getComponent(component.overlayer);
			if (component == null) {
				return null;
			}
		}
		return component;
	}

	@OriginalMember(owner = "client!client", name = "c", descriptor = "(Lclient!be;)Z")
	public static boolean isHidden(@OriginalArg(0) Component component) {
		if (Cheat.qaOpTest) {
			if (getServerActiveProperties(component).events != 0) {
				return false;
			}
			if (component.type == 0) {
				return false;
			}
		}
		return component.hidden;
	}

	@OriginalMember(owner = "client!tc", name = "a", descriptor = "(IILclient!be;BIIII)V")
	public static void handleScrollbar(@OriginalArg(0) int mouseY, @OriginalArg(1) int scrollbarH, @OriginalArg(2) Component component, @OriginalArg(4) int mouseX, @OriginalArg(5) int barX, @OriginalArg(6) int barY, @OriginalArg(7) int scrollRange) {
		if (scrollbarDragging) {
			scrollbarDragMargin = 32;
		} else {
			scrollbarDragMargin = 0;
		}
		scrollbarDragging = false;
		@Pc(139) int thumbSize;
		if (Mouse.pressedButton != 0) {
			if (barX <= mouseX && barX + 16 > mouseX && mouseY >= barY && barY + 16 > mouseY) {
				component.scrollY -= 4;
				redraw(component);
			} else if (mouseX >= barX && mouseX < barX + 16 && mouseY >= scrollbarH + barY - 16 && scrollbarH + barY > mouseY) {
				component.scrollY += 4;
				redraw(component);
			} else if (mouseX >= barX - scrollbarDragMargin && mouseX < barX + scrollbarDragMargin + 16 && mouseY >= barY + 16 && scrollbarH + barY - 16 > mouseY) {
				thumbSize = scrollbarH * (scrollbarH - 32) / scrollRange;
				if (thumbSize < 8) {
					thumbSize = 8;
				}
				@Pc(150) int trackRange = scrollbarH - thumbSize - 32;
				@Pc(162) int thumbPos = mouseY - thumbSize / 2 - barY - 16;
				component.scrollY = (scrollRange - scrollbarH) * thumbPos / trackRange;
				redraw(component);
				scrollbarDragging = true;
			}
		}
		if (MouseWheel.wheelRotation == 0) {
			return;
		}
		thumbSize = component.width;
		if (barX - thumbSize <= mouseX && barY <= mouseY && mouseX < barX + 16 && scrollbarH + barY >= mouseY) {
			component.scrollY += MouseWheel.wheelRotation * 45;
			redraw(component);
			MouseWheel.wheelConsumed = true;
			// 9Lite: spent, so it cannot scroll again on the next pass (see client.loop).
			MouseWheel.wheelRotation = 0;
		}
	}

	@OriginalMember(owner = "client!hh", name = "a", descriptor = "(II)V")
	public static void updateAnimations(@OriginalArg(1) int interfaceId) {
		if (load(interfaceId)) {
			updateAnimationsRecursive(-1, components[interfaceId]);
		}
	}

	@OriginalMember(owner = "client!jd", name = "a", descriptor = "(II[Lclient!be;)V")
	public static void updateAnimationsRecursive(@OriginalArg(1) int overlayerId, @OriginalArg(2) Component[] children) {
		for (@Pc(7) int i = 0; i < children.length; i++) {
			@Pc(15) Component child = children[i];
			if (child != null && child.overlayer == overlayerId && (!child.if3 || !isHidden(child))) {
				if (child.type == 0) {
					if (!child.if3 && isHidden(child) && child != hoveredComponent) {
						continue;
					}
					updateAnimationsRecursive(child.id, children);
					if (child.createdComponents != null) {
						updateAnimationsRecursive(child.id, child.createdComponents);
					}
					@Pc(73) ComponentPointer ptr = (ComponentPointer) openInterfaces.get(child.id);
					if (ptr != null) {
						updateAnimations(ptr.interfaceId);
					}
				}
				if (child.type == 6) {
					@Pc(105) int seqId;
					if (child.modelSeqId != -1 || child.activeModelSeqId != -1) {
						@Pc(100) boolean active = Cs1ScriptRunner.isTrue(child);
						if (active) {
							seqId = child.activeModelSeqId;
						} else {
							seqId = child.modelSeqId;
						}
						if (seqId != -1) {
							@Pc(118) SeqType seq = SeqTypeList.get(seqId);
							if (seq != null) {
								child.seqCycle += Protocol.sceneDelta;
								while (child.seqCycle > seq.frameDelay[child.seqFrame]) {
									child.seqCycle -= seq.frameDelay[child.seqFrame];
									child.seqFrame++;
									if (seq.frames.length <= child.seqFrame) {
										child.seqFrame -= seq.replayoff;
										if (child.seqFrame < 0 || seq.frames.length <= child.seqFrame) {
											child.seqFrame = 0;
										}
									}
									child.seqNextFrame = child.seqFrame + 1;
									if (seq.frames.length <= child.seqNextFrame) {
										child.seqNextFrame -= seq.replayoff;
										if (child.seqNextFrame < 0 || seq.frames.length <= child.seqNextFrame) {
											child.seqNextFrame = -1;
										}
									}
									redraw(child);
								}
							}
						}
					}
					if (child.modelRotationSpeed != 0 && !child.if3) {
						@Pc(239) int xSpeed = child.modelRotationSpeed >> 16;
						@Pc(243) int xDelta = xSpeed * Protocol.sceneDelta;
						seqId = child.modelRotationSpeed << 16 >> 16;
						child.modelXAngle = xDelta + child.modelXAngle & 0x7FF;
						seqId *= Protocol.sceneDelta;
						child.modelYAngle = child.modelYAngle + seqId & 0x7FF;
						redraw(child);
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!gg", name = "c", descriptor = "(II)V")
	public static void setCursor(@OriginalArg(0) int cursorId) {
		lastRequestedCursorId = cursorId;
		// 9Lite: a plugin's cursor (Custom Cursor) owns the canvas while it is
		// installed. The game keeps asking for its own here every cycle, so the
		// override is applied from this method rather than from the plugin: a
		// new canvas - a display mode switch - gets it again on the next call.
		if (ClientCursor.apply()) {
			return;
		}
		if (!Preferences.cursorsEnabled) {
			cursorId = -1;
		}
		if (cursorId == currentCursorId) {
			return;
		}
		if (cursorId != -1) {
			@Pc(24) CursorType cursorType = CursorTypeList.get(cursorId);
			@Pc(28) SoftwareSprite sprite = cursorType.getSprite();
			if (sprite == null) {
				cursorId = -1;
			} else {
				GameShell.setCursor(sprite, cursorType.hotSpotX, cursorType.hotSpotY);
				currentCursorId = cursorId;
			}
		}
		if (cursorId == -1 && currentCursorId != -1) {
			GameShell.setCursor(null, 0, 0);
			currentCursorId = -1;
		}
	}

	/**
	 * 9Lite: forget which cursor is on the canvas, so the next setCursor call
	 * installs one even if it is the same id as before. Used when a plugin's
	 * cursor is removed and the game's own cursor has to come back.
	 */
	static void forgetAppliedCursor() {
		currentCursorId = -2;
	}
}
