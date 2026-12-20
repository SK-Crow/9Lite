/*
 * 9Lite Attack Styles plugin (not RuneLite code).
 *
 * Shows the current combat style in an overlay and can warn when a style
 * that trains a selected skill is used. Style data comes from 2009scape's
 * WeaponInterface enum and item configs; varp 43 is the server's own style
 * index. This plugin is off by default, like RuneLite's Attack Styles.
 */
package net.runelite.client.plugins.attackstyles;

import java.awt.Color;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.Component;
import rt4.InterfaceList;
import rt4.JagString;
import rt4.PlayerList;
import rt4.VarpDomain;

@PluginDescriptor(
	name = "Attack Styles",
	description = "Show the current combat style and warn when a style trains a skill you want to avoid",
	tags = {"attack", "style", "combat", "defence", "ranged", "magic", "warn"},
	configName = AttackStylesConfig.GROUP,
	enabledByDefault = false
)
public final class AttackStylesPlugin extends Plugin implements OverlayPainter {
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color WARN_COLOR = new Color(255, 80, 80);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugAttackStyles");

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private AttackStylesData.Style style;
	private boolean warnedSkillSelected;
	private boolean styleChangedToWarned;

	public AttackStylesPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		resetSession();
		if (overlayLayer != null) {
			overlayLayer.addPainter(this);
		}
	}

	@Override
	public void shutDown() {
		if (overlayLayer != null) {
			overlayLayer.removePainter(this);
		}
		resetSession();
	}

	/** Clears state on logout, hop, connection loss or shutdown. */
	void resetSession() {
		style = null;
		warnedSkillSelected = false;
		styleChangedToWarned = false;
		if (DEBUG) {
			System.out.println("AttackStyles: session reset");
		}
	}

	public AttackStylesData.Style getStyle() {
		return style;
	}

	public boolean isWarnedSkillSelected() {
		return warnedSkillSelected;
	}

	public String getStyleName() {
		return style == null ? "Unknown" : style.displayName;
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		if (PlayerList.self == null) {
			return;
		}
		final AttackStylesConfig config = configManager == null ? null
			: configManager.getConfig(AttackStylesConfig.class);
		final int mask = config == null ? 0 : AttackStylesData.warnedMask(
			config.warnForAttack(), config.warnForStrength(), config.warnForDefence(),
			config.warnForRanged(), config.warnForMagic());
		final int weaponItemId = readWeaponItem();
		final int varp43 = VarpDomain.activeVarps[AttackStylesData.COM_MODE_VARP];
		if (sample(weaponItemId, varp43, mask)) {
			if (DEBUG) {
				System.out.println("AttackStyles: " + snapshot());
			}
		}
		if (styleChangedToWarned && config != null && config.showChatWarnings()) {
			rt4.Chat.add(JagString.EMPTY, 0, JagString.of(
				"Your attack style has been changed to " + getStyleName()));
		}
	}

	/**
	 * Advances the style for one tick. Returns true when the style or warning
	 * state changed. Package-private so the headless check can drive it.
	 */
	boolean sample(int weaponItemId, int varp43, int warnedMask) {
		final String before = snapshot();
		final AttackStylesData.Style previous = style;
		style = AttackStylesData.styleFor(weaponItemId, varp43);
		warnedSkillSelected = style != null && style.warned(warnedMask);
		styleChangedToWarned = style != null && previous != null && style != previous
			&& warnedSkillSelected;
		return !before.equals(snapshot());
	}

	private String snapshot() {
		return "style=" + (style == null ? "NONE" : style.name())
			+ " warned=" + warnedSkillSelected
			+ " changedWarned=" + styleChangedToWarned;
	}

	private static int readWeaponItem() {
		final Component equipment = InterfaceList.components == null
			? null : InterfaceList.getComponent(AttackStylesData.EQUIPMENT_COMPONENT);
		if (equipment == null || equipment.objTypes == null
			|| AttackStylesData.WEAPON_SLOT >= equipment.objTypes.length) {
			return -1;
		}
		// Equipment slots hold one past the item id, 0 when empty.
		final int raw = equipment.objTypes[AttackStylesData.WEAPON_SLOT];
		return raw > 0 ? raw - 1 : -1;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST) {
			resetSession();
		}
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null || configManager == null || style == null) {
			return;
		}
		final AttackStylesConfig config = configManager.getConfig(AttackStylesConfig.class);
		if (!config.alwaysShowStyle() && !warnedSkillSelected) {
			return;
		}
		final String title = "Attack style";
		final String value = style.displayName;
		final Color valueColor = warnedSkillSelected ? WARN_COLOR : TEXT_COLOR;
		int width = Math.max(graphics.textWidth(title), graphics.textWidth(value));
		width += PANEL_PADDING * 2;
		final int lineHeight = graphics.textHeight() + 2;
		final int height = PANEL_PADDING * 2 + lineHeight * 2;
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(title, x + PANEL_PADDING, lineY, TITLE_COLOR);
		lineY += lineHeight;
		graphics.drawStringLeft(value, x + PANEL_PADDING, lineY, valueColor);
	}

	/** Synthetic check for --attack-styles-test, covering data, parser and state. */
	public static String attackStylesTestSummary() {
		final WeaponInterface[] interfaces = WeaponInterface.values();
		final boolean ids = AttackStylesData.COM_MODE_VARP == 43
			&& AttackStylesData.EQUIPMENT_COMPONENT == ((387 << 16) | 28)
			&& AttackStylesData.WEAPON_SLOT == 3
			&& interfaces.length == 24
			&& interfaces[0] == WeaponInterface.UNARMED
			&& interfaces[1] == WeaponInterface.STAFF
			&& interfaces[11] == WeaponInterface.WHIP
			&& interfaces[16] == WeaponInterface.BOW
			&& interfaces[21] == WeaponInterface.SALAMANDER
			&& AttackStylesData.Skill.values().length == 5
			&& AttackStylesData.Style.values().length == 9
			&& "Accurate".equals(AttackStylesData.Style.ACCURATE.displayName)
			&& "Defensive casting".equals(AttackStylesData.Style.DEFENSIVE_CAST.displayName);

		final boolean table = !AttackStylesData.table().isEmpty()
			&& AttackStylesData.table().size() == 788
			&& AttackStylesData.weaponSlot(4151) == 11
			&& AttackStylesData.weaponSlot(1333) == 6
			&& AttackStylesData.weaponSlot(1337) == 10
			&& AttackStylesData.weaponSlot(841) == 16
			&& AttackStylesData.weaponSlot(10147) == 21
			&& AttackStylesData.weaponSlot(6082) == 20
			&& AttackStylesData.weaponSlot(1379) == 1
			&& AttackStylesData.weaponSlot(0) == -1
			&& AttackStylesData.weaponInterface(0) == WeaponInterface.UNARMED
			&& AttackStylesData.weaponInterface(4151) == WeaponInterface.WHIP
			&& AttackStylesData.weaponInterface(841) == WeaponInterface.BOW;

		String parserError = null;
		int parsedCount = -1;
		try {
			final java.util.Map<Integer, Integer> parsed = AttackStylesData.parseTable(
				new java.io.StringReader("# comment\n\n4151,11\nbad\n9999,24\n-1,2\n1333,6\n7,x\n10,1,2\n"));
			parsedCount = parsed.size();
			parserError = parsed.size() == 2 && parsed.get(4151) == 11 && parsed.get(1333) == 6
				? null : "unexpected rows";
		} catch (java.io.IOException ex) {
			parserError = ex.toString();
		}
		final boolean parser = parserError == null;

		boolean styles = AttackStylesData.styleFor(-1, 0) == AttackStylesData.Style.ACCURATE
			&& AttackStylesData.styleFor(-1, 1) == AttackStylesData.Style.AGGRESSIVE
			&& AttackStylesData.styleFor(-1, 2) == AttackStylesData.Style.DEFENSIVE
			&& AttackStylesData.styleFor(-1, 3) == null
			&& AttackStylesData.styleFor(-1, -1) == null
			&& AttackStylesData.styleFor(4151, 0) == AttackStylesData.Style.ACCURATE
			&& AttackStylesData.styleFor(4151, 1) == AttackStylesData.Style.CONTROLLED
			&& AttackStylesData.styleFor(4151, 2) == AttackStylesData.Style.DEFENSIVE
			&& AttackStylesData.styleFor(4151, 3) == null
			&& AttackStylesData.styleFor(1379, -1) == AttackStylesData.Style.DEFENSIVE_CAST
			&& AttackStylesData.styleFor(1379, 0) == AttackStylesData.Style.ACCURATE
			&& AttackStylesData.styleFor(1379, 1) == AttackStylesData.Style.AGGRESSIVE
			&& AttackStylesData.styleFor(1379, 2) == AttackStylesData.Style.DEFENSIVE
			&& AttackStylesData.styleFor(1379, 3) == AttackStylesData.Style.CAST
			&& AttackStylesData.styleFor(1379, 5) == null
			&& AttackStylesData.styleFor(841, 0) == AttackStylesData.Style.RANGE_ACCURATE
			&& AttackStylesData.styleFor(841, 1) == AttackStylesData.Style.RAPID
			&& AttackStylesData.styleFor(841, 2) == AttackStylesData.Style.LONG_RANGE
			&& AttackStylesData.styleFor(10147, 0) == AttackStylesData.Style.AGGRESSIVE
			&& AttackStylesData.styleFor(10147, 1) == AttackStylesData.Style.RANGE_ACCURATE
			&& AttackStylesData.styleFor(10147, 2) == AttackStylesData.Style.DEFENSIVE_CAST
			&& AttackStylesData.styleFor(6082, 1) == AttackStylesData.Style.AGGRESSIVE
			&& AttackStylesData.styleFor(6082, 2) == null;

		final int attack = AttackStylesData.warnedMask(true, false, false, false, false);
		final int defence = AttackStylesData.warnedMask(false, false, true, false, false);
		final int attackDefence = AttackStylesData.warnedMask(true, false, true, false, false);
		final int all = AttackStylesData.warnedMask(true, true, true, true, true);
		final boolean warnings = attack == 1 && defence == 4 && attackDefence == 5 && all == 31
			&& AttackStylesData.Style.ACCURATE.warned(attack)
			&& !AttackStylesData.Style.ACCURATE.warned(defence)
			&& AttackStylesData.Style.CONTROLLED.warned(attackDefence)
			&& AttackStylesData.Style.DEFENSIVE.warned(defence)
			&& AttackStylesData.Style.LONG_RANGE.warned(defence)
			&& AttackStylesData.Style.LONG_RANGE.warned(AttackStylesData.Skill.RANGED.bit())
			&& AttackStylesData.Style.DEFENSIVE_CAST.warned(AttackStylesData.Skill.MAGIC.bit())
			&& AttackStylesData.Style.RAPID.warned(AttackStylesData.Skill.RANGED.bit())
			&& !AttackStylesData.Style.CAST.warned(defence);

		final String resetState = "style=NONE warned=false changedWarned=false";
		final AttackStylesPlugin plugin = new AttackStylesPlugin(null, null);
		final boolean initial = resetState.equals(state(plugin))
			&& plugin.sample(-1, 0, 0) && plugin.getStyle() == AttackStylesData.Style.ACCURATE
			&& !plugin.isWarnedSkillSelected()
			&& "Accurate".equals(plugin.getStyleName());

		plugin.sample(4151, 1, 0);
		final String whipControlled = state(plugin);
		plugin.sample(4151, 2, defence);
		final String whipDefDefence = state(plugin);
		plugin.sample(1379, -1, all);
		final String staffDefCast = state(plugin);
		plugin.sample(841, 2, defence);
		final String bowLong = state(plugin);
		plugin.sample(841, 2, 0);
		final String bowLongNoWarn = state(plugin);
		plugin.sample(841, 1, 0);
		final String bowRapid = state(plugin);

		plugin.sample(841, 1, defence);
		final AttackStylesPlugin resetPlugin = new AttackStylesPlugin(null, null);
		boolean resets = true;
		for (GameState state : new GameState[]{GameState.LOGIN_SCREEN, GameState.HOPPING,
			GameState.CONNECTION_LOST}) {
			resetPlugin.sample(4151, 1, defence);
			final GameStateChanged event = new GameStateChanged();
			event.setGameState(state);
			resetPlugin.onGameStateChanged(event);
			resets &= resetState.equals(state(resetPlugin));
		}
		resetPlugin.sample(4151, 1, defence);
		resetPlugin.shutDown();
		final boolean shutdown = resetState.equals(state(resetPlugin));

		return "ids=" + ids
			+ " table=" + table + ":rows=" + AttackStylesData.table().size()
			+ " parser=" + parser + ":rows=" + parsedCount
			+ " styles=" + styles
			+ " warnings=" + warnings
			+ " initial=" + initial
			+ " states=" + whipControlled + ":" + whipDefDefence + ":" + staffDefCast
			+ ":" + bowLong + ":" + bowLongNoWarn + ":" + bowRapid
			+ " resets=" + resets
			+ " shutdown=" + shutdown;
	}

	private static String state(AttackStylesPlugin plugin) {
		return plugin.snapshot();
	}
}
