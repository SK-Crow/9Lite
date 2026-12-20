/*
 * 9Lite Mouse Tooltips plugin (not RuneLite code).
 *
 * RuneLite's MouseHighlightPlugin and MouseHighlightOverlay are the behavioural
 * reference: while the right-click menu is closed, the top menu entry is drawn
 * as a small tooltip near the pointer. Trivial entries (walk, cancel, continue,
 * set heading and the sliding puzzle's Move) are skipped, and an interface
 * entry is gated by the plugin's Interface tooltips, Chatbox tooltips and
 * Disable spellbook tooltips settings. RuneLite puts the text through its
 * tooltip manager; 9Lite has no tooltip manager, so this plugin draws the box
 * itself in the top pass, after every widget and interface. The style follows
 * RuneLite's TooltipOverlay and TooltipComponent: Overlay color from the
 * RuneLite settings, white text, padding 4, 24 pixels under the pointer or
 * above it when Tooltip position is Above cursor, clamped to the canvas.
 *
 * The menu entries are the client's own MiniMenu arrays. The client's colour
 * and punctuation markers are removed before drawing, so the box shows
 * "Attack Cow" and "Wield Bronze dagger" instead of raw tags. Interface
 * entries are the actions InterfaceList.isInterfaceAction accepts; action
 * 1003 is RuneLite's CC_OP_LOW_PRIORITY and is always right-click only, and
 * actions 1600-1603 are 9Lite's own overlay menu rows, so neither gets a
 * tooltip. The native interface tooltip is left alone: while one is pending or
 * shown, this plugin hides its box the way RuneLite's varc check does.
 */
package net.runelite.client.plugins.mousehighlight;

import java.awt.Color;
import java.util.Objects;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.config.TooltipPositionType;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import rt4.Cs1ScriptRunner;
import rt4.InterfaceList;
import rt4.MiniMenu;
import rt4.Protocol;

@PluginDescriptor(
	name = "Mouse Tooltips",
	description = "Render default actions as a tooltip",
	tags = {"actions", "overlay"},
	configName = MouseHighlightConfig.GROUP
)
public final class MouseHighlightPlugin extends Plugin implements OverlayPainter {
	/** The chatbox interface, RuneLite's InterfaceID.CHATBOX. */
	static final int CHATBOX_INTERFACE = 137;
	/** The 2009scape spellbooks: standard, ancient and lunar. */
	static final int[] SPELLBOOK_INTERFACES = {192, 193, 430};

	/** First 9Lite overlay menu action; those rows are plugin-only. */
	private static final int LITE_ACTION_FIRST = 1600;
	/** The last 9Lite overlay menu action (LITE_BANK_PLACEHOLDER). */
	private static final int LITE_ACTION_LAST = 1603;
	/** RT4's action code for RuneLite's CC_OP_LOW_PRIORITY: right-click only. */
	private static final int LOW_PRIORITY_ACTION = 1003;

	/** RuneLite TooltipOverlay's gap under the pointer. */
	private static final int UNDER_OFFSET = 24;
	/** RuneLite TooltipComponent's padding on every side. */
	private static final int PADDING = 4;

	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugMouseTooltip");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final RuneLiteConfig runeLiteConfig;

	private String lastText;
	private String lastLogged;

	public MouseHighlightPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.runeLiteConfig = configManager == null ? null
			: configManager.getConfig(RuneLiteConfig.class);
	}

	@Override
	public void startUp() {
		resetState();
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		resetState();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST) {
			resetState();
		}
	}

	/** Clears the tooltip when the player logs out or the plugin stops. */
	void resetState() {
		lastText = null;
		lastLogged = null;
	}

	/** Nothing is drawn during the scene; the tooltip belongs above the widgets. */
	@Override
	public void paint(OverlayGraphics graphics) {
	}

	/** Above the item stats panel and the other overlays, below debug drawing. */
	@Override
	public int paintOrder() {
		return 900;
	}

	@Override
	public void paintTop(OverlayGraphics graphics) {
		final boolean menuOpen = Cs1ScriptRunner.isMenuOpen;
		final int size = MiniMenu.size;
		int action = 0;
		int componentId = 0;
		String option = null;
		String target = null;
		if (!menuOpen && size > 0) {
			final int top = Math.min(size, MiniMenu.ops.length) - 1;
			if (top >= 0) {
				action = MiniMenu.actions[top];
				componentId = MiniMenu.intArgs2[top];
				option = raw(MiniMenu.ops[top]);
				target = raw(MiniMenu.opBases[top]);
			}
		}
		final MouseHighlightConfig config = configManager == null ? null
			: configManager.getConfig(MouseHighlightConfig.class);
		final boolean uiTooltip = config != null && config.uiTooltip();
		final boolean chatboxTooltip = config != null && config.chatboxTooltip();
		final boolean disableSpellbook = config != null && config.disableSpellbooktooltip();
		final String text = sample(menuOpen, size, action, componentId, option, target,
			uiTooltip, chatboxTooltip, disableSpellbook,
			Protocol.tooltipComponent != null, Protocol.tooltipTimer);
		if (DEBUG && !Objects.equals(text, lastLogged)) {
			lastLogged = text;
			System.out.println("Mouse Tooltips: " + (text == null ? "none" : text));
		}
		if (text != null) {
			drawTooltip(graphics, text);
		}
	}

	/**
	 * Advances the visible tooltip for one frame. Package-private so the
	 * headless check can drive the menu, interface and native-tooltip rules.
	 */
	String sample(boolean menuOpen, int size, int action, int componentId,
		String option, String target, boolean uiTooltip, boolean chatboxTooltip,
		boolean disableSpellbook, boolean nativeComponent, int nativeTimer) {
		String text = null;
		if (!menuOpen && size > 0 && !nativeTooltipPending(nativeComponent, nativeTimer)) {
			text = tooltip(action, componentId, option, target,
				uiTooltip, chatboxTooltip, disableSpellbook);
		}
		lastText = text;
		return text;
	}

	String currentTooltip() {
		return lastText;
	}

	/** The native tooltip timer is counting up, so RuneLite would hide its own. */
	static boolean nativeTooltipPending(boolean nativeComponent, int nativeTimer) {
		return nativeComponent && nativeTimer > 0;
	}

	/** Whether this action belongs to an interface component rather than the world. */
	static boolean isWidgetAction(int action) {
		int code = action >= 2000 ? action - 2000 : action;
		return code >= 0 && code <= Short.MAX_VALUE && InterfaceList.isInterfaceAction((short) code);
	}

	static boolean isSpellbook(int groupId) {
		for (int spellbook : SPELLBOOK_INTERFACES) {
			if (spellbook == groupId) {
				return true;
			}
		}
		return false;
	}

	/** RuneLite's trivial options, and the sliding puzzle's Move. */
	static boolean isTrivial(String option, String target) {
		switch (option) {
			case "Walk here":
			case "Cancel":
			case "Continue":
			case "Set heading":
				return true;
			case "Move":
				return target != null && target.contains("Sliding piece");
			default:
				return false;
		}
	}

	/**
	 * RuneLite's MouseHighlightOverlay rule without the menu-open and timers:
	 * returns the tooltip text, or null when this entry shows none.
	 */
	static String tooltip(int action, int componentId, String option, String target,
		boolean uiTooltip, boolean chatboxTooltip, boolean disableSpellbook) {
		int code = action >= 2000 ? action - 2000 : action;
		if (code >= LITE_ACTION_FIRST && code <= LITE_ACTION_LAST) {
			// 9Lite's own overlay rows are always right-click only.
			return null;
		}
		if (code == LOW_PRIORITY_ACTION) {
			// RuneLite skips CC_OP_LOW_PRIORITY: always right-click only.
			return null;
		}
		final String op = clean(option);
		final String base = clean(target);
		if (op.isEmpty() || isTrivial(op, base)) {
			return null;
		}
		if (isWidgetAction(code)) {
			final int groupId = componentId >> 16;
			if (!uiTooltip) {
				return null;
			}
			if (!chatboxTooltip && groupId == CHATBOX_INTERFACE) {
				return null;
			}
			if (disableSpellbook && isSpellbook(groupId)) {
				return null;
			}
		}
		return base.isEmpty() ? op : op + " " + base;
	}

	/** Removes the client's colour tags and punctuation markers from a menu string. */
	static String clean(String raw) {
		if (raw == null) {
			return "";
		}
		String text = raw.replaceAll("<[^>]*>", "");
		// The client draws its separator arrow as the characters " )2> ".
		text = text.replace(" )2> ", " -> ").replace(" )2>", " -> ").replace(")2>", "->");
		text = text.replace(")1", ",").replace(")2", "-")
			.replace(")3", ".").replace(")4", "/");
		text = text.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
		return text;
	}

	private static String raw(rt4.JagString text) {
		return text == null ? null : text.toString();
	}

	/** Draws the tooltip near the pointer in RuneLite's tooltip style. */
	private void drawTooltip(OverlayGraphics graphics, String text) {
		final int mouseX = graphics.getMouseX();
		final int mouseY = graphics.getMouseY();
		if (mouseX < 0 || mouseY < 0) {
			return;
		}
		final int canvasWidth = graphics.getWidth();
		final int canvasHeight = graphics.getHeight();
		final int textWidth = graphics.textWidth(text);
		final int textHeight = graphics.textHeight();
		final int width = textWidth + PADDING * 2;
		final int height = textHeight + PADDING * 2;
		final int x = Math.max(0, Math.min(canvasWidth - width, mouseX));
		final boolean above = runeLiteConfig != null
			&& runeLiteConfig.tooltipPosition() == TooltipPositionType.ABOVE_CURSOR;
		final int wantedY = above ? mouseY - height : mouseY + UNDER_OFFSET;
		final int y = Math.max(0, Math.min(canvasHeight - height, wantedY));
		Color background = runeLiteConfig == null ? null : runeLiteConfig.overlayBackgroundColor();
		if (background == null) {
			background = new Color(70, 61, 50);
		}
		graphics.fillRect(x, y, width, height, background);
		// drawStringLeft takes the bottom of the line box. The small font's
		// glyphs start one pixel into the line box and descenders reach two
		// pixels below it, so one pixel above the centred line box balances the
		// visible gap above and below the text.
		graphics.drawStringLeft(text, x + PADDING,
			y + PADDING + textHeight - 1, Color.WHITE);
	}

	/** Synthetic check for --mouse-tooltips-test. */
	public static String mouseTooltipsTestSummary() {
		final boolean ids = "mousehighlight".equals(MouseHighlightConfig.GROUP)
			&& CHATBOX_INTERFACE == 137
			&& SPELLBOOK_INTERFACES.length == 3
			&& isSpellbook(192) && isSpellbook(193) && isSpellbook(430)
			&& !isSpellbook(137) && !isSpellbook(149)
			&& isWidgetAction(9) && isWidgetAction(47) && isWidgetAction(1003)
			&& isWidgetAction(1006) && !isWidgetAction(17) && !isWidgetAction(14)
			&& !isWidgetAction(1601) && isWidgetAction(2009);

		final boolean clean = "Cow".equals(clean("<col=ffff00>Cow"))
			&& "Attack Cow".equals(clean("Attack") + " " + clean("<col=ffff00>Cow"))
			&& "Bronze bar -> Cow".equals(clean(" <col=ff9040>Bronze bar )2> <col=ffff00>Cow"))
			&& "Dragon's axe".equals(clean("<col=ff9040>Dragon's axe"))
			&& "a, b-c.d/e".equals(clean("a)1 b)2c)3d)4e"))
			&& "".equals(clean(null));

		final boolean trivial = isTrivial("Walk here", "")
			&& isTrivial("Cancel", "")
			&& isTrivial("Continue", "")
			&& isTrivial("Set heading", "")
			&& isTrivial("Move", "Sliding piece 3")
			&& !isTrivial("Move", "Cow")
			&& !isTrivial("Attack", "Cow");

		final boolean menuGate = "Attack Cow".equals(
				tooltip(17, 0, "Attack", "<col=ffff00>Cow", true, true, false))
			&& tooltip(17, 0, "Walk here", "", true, true, false) == null
			&& tooltip(17, 0, "Cancel", "", true, true, false) == null
			&& tooltip(17, 0, "Move", "Sliding piece", true, true, false) == null
			&& tooltip(17, 0, "Move", "Cow", true, true, false).equals("Move Cow")
			&& tooltip(17, 0, "", "Cow", true, true, false) == null
			&& tooltip(17, 0, null, "Cow", true, true, false) == null
			&& tooltip(17, 0, "Talk-to", "", true, true, false).equals("Talk-to")
			&& tooltip(MiniMenu.LITE_INVENTORY_TAG, (149 << 16), "Tag", "Coins",
				true, true, false) == null
			&& tooltip(LOW_PRIORITY_ACTION, (149 << 16), "Withdraw-5", "Coins",
				true, true, false) == null
			&& tooltip(2000 + 17, 0, "Attack", "<col=ffff00>Cow", true, true, false)
				.equals("Attack Cow");

		final boolean interfaceGate = "Wield Bronze dagger".equals(
				tooltip(47, (149 << 16), "Wield", "<col=ff9040>Bronze dagger",
					true, true, false))
			&& tooltip(47, (149 << 16), "Wield", "<col=ff9040>Bronze dagger",
				false, true, false) == null
			&& tooltip(47, (149 << 16), "Wield", "<col=ff9040>Bronze dagger",
				false, false, false) == null
			&& tooltip(9, (CHATBOX_INTERFACE << 16), "Click", "Chat",
				true, false, false) == null
			&& "Click Chat".equals(tooltip(9, (CHATBOX_INTERFACE << 16), "Click", "Chat",
				true, true, false))
			&& tooltip(9, (192 << 16), "Cast", "Home teleport",
				true, true, true) == null
			&& tooltip(9, (193 << 16), "Cast", "Ice Barrage",
				true, true, true) == null
			&& tooltip(9, (430 << 16), "Cast", "Vengeance",
				true, true, true) == null
			&& "Cast Ice Barrage".equals(tooltip(9, (193 << 16), "Cast", "Ice Barrage",
				true, true, false))
			&& "Attack Cow".equals(tooltip(17, 0, "Attack", "<col=ffff00>Cow",
				false, false, true))
			&& "Open Bank".equals(tooltip(9, (762 << 16), "Open", "Bank",
				true, true, true));

		final boolean nativeGate = !nativeTooltipPending(false, 50)
			&& !nativeTooltipPending(true, 0)
			&& nativeTooltipPending(true, 1)
			&& nativeTooltipPending(true, 50);

		final MouseHighlightPlugin plugin = new MouseHighlightPlugin(null, null);
		final boolean sampleGate = plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, false, 0).equals("Attack Cow")
			&& "Attack Cow".equals(plugin.currentTooltip())
			&& plugin.sample(true, 1, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, false, 0) == null
			&& plugin.sample(false, 0, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, false, 0) == null
			&& plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, true, 1) == null
			&& plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, true, 0).equals("Attack Cow");

		plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
			true, true, false, false, 0);
		boolean resets = plugin.currentTooltip() != null;
		for (GameState gameState : new GameState[]{GameState.LOGIN_SCREEN,
			GameState.HOPPING, GameState.CONNECTION_LOST}) {
			plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
				true, true, false, false, 0);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(gameState);
			plugin.onGameStateChanged(event);
			resets &= plugin.currentTooltip() == null;
		}
		plugin.sample(false, 1, 17, 0, "Attack", "<col=ffff00>Cow",
			true, true, false, false, 0);
		plugin.shutDown();
		resets &= plugin.currentTooltip() == null;

		return "ids=" + ids
			+ " clean=" + clean
			+ " trivial=" + trivial
			+ " menuGate=" + menuGate
			+ " interfaceGate=" + interfaceGate
			+ " nativeGate=" + nativeGate
			+ " sampleGate=" + sampleGate
			+ " resets=" + resets;
	}
}
