/*
 * 9Lite window and sidebar icons (not RuneLite code).
 *
 * The logo is the project's own artwork (repo root 9lite.png), pre-scaled at
 * build time into net/runelite/client/ui/icons/9lite_<size>.png so the window
 * manager and tray get a correctly filtered image at every size.
 *
 * The sidebar icons follow what RuneLite does: a button carries the small image
 * its plugin supplies. Two of them are RuneLite's own drawings and are copied
 * with the rest of its assets (see docs/THIRD_PARTY.md): the Configuration gear
 * and the XP tracker's overall bar chart. The colour for every other button is
 * drawn here, because RuneLite has no image for plugins this build has that
 * RuneLite does not, and Jagex artwork is not ours to copy: the skill sprites
 * still come out of the game cache (plugins/xptracker/SkillIcons).
 *
 * A plugin names its icon in {@code @PluginDescriptor(icon = "...")}; when that
 * is empty, or the resource is missing, {@link #forPlugin} falls back to the
 * drawn icon so a stripped classpath still shows something.
 */
package net.runelite.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

public final class LiteIcons {
	public static final int[] ICON_SIZES = {16, 24, 32, 48, 64, 128};

	/** Loaded plugin icons, keyed by resource path. */
	private static final Map<String, BufferedImage> RESOURCE_CACHE = new ConcurrentHashMap<>();

	public static final BufferedImage ICON_128 = load(128);
	public static final BufferedImage ICON_16 = load(16);
	/** Everything the frame hands to the window manager, smallest first. */
	public static final List<BufferedImage> WINDOW_ICONS = windowIcons();

	public static final BufferedImage SIDEBAR_OPEN = chevron(false);
	public static final BufferedImage SIDEBAR_CLOSE = chevron(true);

	/** RuneLite's configuration gear (net/runelite/client/plugins/config/config_icon.png). */
	public static final BufferedImage CONFIG = resource("/net/runelite/client/plugins/config/config_icon.png", LiteIcons::gear);
	/** RuneLite's XP tracker overall icon (skill_icons/overall.png): a bar chart, not game art. */
	public static final BufferedImage SKILLS = resource("/skill_icons/overall.png", LiteIcons::skills);
	/** RuneLite's Screenshot toolbar icon (screenshot.png). */
	public static final BufferedImage SCREENSHOT = resource("/net/runelite/client/plugins/screenshot/screenshot.png", LiteIcons::screenshot);
	public static final BufferedImage PLUGIN = plug();
	/** The magnifier in the plugin list's search box. */
	public static final BufferedImage SEARCH = search();
	/** RuneLite's plugin switch: green with the knob right when on, grey with it left when off. */
	public static final BufferedImage TOGGLE_ON = toggle(true);
	public static final BufferedImage TOGGLE_OFF = toggle(false);

	private static final Color BACKGROUND = new Color(30, 30, 30);
	private static final Color ACCENT = new Color(255, 187, 0);
	private static final Color METAL = new Color(190, 190, 190);
	private static final Color METAL_DARK = new Color(90, 96, 104);

	private LiteIcons() {
	}

	/**
	 * The icon for a plugin's sidebar button and its row in the plugin list.
	 *
	 * @param configName the plugin's {@code configName}, which is what its
	 *                   {@code @PluginDescriptor} is keyed by
	 * @param iconPath   the resource the descriptor names, or empty
	 */
	public static BufferedImage forPlugin(String configName, String iconPath) {
		if (iconPath != null && !iconPath.isEmpty()) {
			return resource(iconPath, () -> drawn(configName));
		}
		return drawn(configName);
	}

	/** The drawn icon for a plugin, by config name. */
	private static BufferedImage drawn(String configName) {
		if (configName == null) {
			return PLUGIN;
		}
		switch (configName) {
			case "camera":
				return camera();
			case "graphics":
				return graphics();
			case "grounditems":
				return groundItems();
			case "tileindicators":
				return tileIndicators();
			case "playerindicators":
				return playerIndicators();
			case "loottracker":
				return lootTracker();
			case "fishing":
				return fishing();
			case "woodcutting":
				return woodcutting();
			case "mining":
				return mining();
			case "smelting":
				return smelting();
			case "cooking":
				return cooking();
			case "ammo":
				return ammo();
			case "implings":
				return implings();
			case "randomevents":
				return randomEvents();
			case "itemprices":
				return itemPrices();
			case "virtuallevels":
				return virtualLevels();
			case "interacthighlight":
				return interactHighlight();
			case "groundmarkers":
				return groundMarkers();
			case "keyremapping":
				return key();
			case "xptracker":
			case "xpdrop":
				return skills();
			case "questlist":
				return questList();
			case "drops":
				return drops();
			case "shop":
				return shop();
			case "screenshot":
				return screenshot();
			case "commands":
				return commands();
			case "slayer":
				return slayer();
			case "bossing":
				return bossing();
			case "minigames":
				return minigames();
			case "barrows":
				return barrows();
			case "fightcaves":
				return fightCaves();
			case "godwars":
				return godWars();
			case "corp":
				return corporeal();
			case "torment":
				return tormentedDemons();
			case "dagannoth":
				return dagannothKings();
			case "kalphitequeen":
				return kalphiteQueen();
			case "pestcontrol":
				return pestControl();
			case "magetraining":
				return mageTraining();
			case "warriorsguild":
				return warriorsGuild();
			case "kbdmithril":
				return kbdMithril();
			case "attackIndicator":
				return attackStyles();
			case "fpscontrol":
				return fpsControl();
			case "inventorygrid":
				return inventoryGrid();
			case "mousehighlight":
				return mouseTooltips();
			case "timestamp":
				return chatTimestamps();
			case "examine":
				return examine();
			case "chathistory":
				return chatHistory();
			case "reportButton":
				return reportButton();
			case "inventoryViewer":
				return inventoryViewer();
			case "hunter":
				return hunter();
			case "bigbeefdick":
				return botPanel();
			case "bankorganizer":
				return bankOrganizer();
			default:
				return PLUGIN;
		}
	}

	private static List<BufferedImage> windowIcons() {
		List<BufferedImage> icons = new ArrayList<>();
		for (int size : ICON_SIZES) {
			icons.add(load(size));
		}
		return Collections.unmodifiableList(icons);
	}

	/**
	 * Reads the pre-scaled logo. Falls back to drawn placeholder art if the
	 * resource is missing, so a stripped classpath still shows an icon.
	 */
	private static BufferedImage load(int size) {
		String path = "/net/runelite/client/ui/icons/9lite_" + size + ".png";
		try (InputStream in = LiteIcons.class.getResourceAsStream(path)) {
			if (in != null) {
				BufferedImage image = ImageIO.read(in);
				if (image != null) {
					return image;
				}
			}
		} catch (IOException ignored) {
			// fall through to the placeholder
		}
		System.err.println("9Lite icon missing: " + path);
		return placeholder(size);
	}

	/** Loads a classpath image once, or draws the fallback when it is absent. */
	private static BufferedImage resource(String path, Supplier<BufferedImage> fallback) {
		BufferedImage cached = RESOURCE_CACHE.get(path);
		if (cached != null) {
			return cached;
		}
		BufferedImage image = null;
		try (InputStream in = LiteIcons.class.getResourceAsStream(path)) {
			if (in != null) {
				image = ImageIO.read(in);
			}
		} catch (IOException ex) {
			System.err.println("9Lite icon could not be read: " + path + ": " + ex);
		}
		if (image == null) {
			System.err.println("9Lite icon missing, drawing it instead: " + path);
			image = fallback.get();
		}
		RESOURCE_CACHE.putIfAbsent(path, image);
		return RESOURCE_CACHE.get(path);
	}

	private static BufferedImage blank() {
		return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
	}

	private static Graphics2D begin(BufferedImage image) {
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return graphics;
	}

	/** A blue lens in a grey camera body: the camera plugin. */
	private static BufferedImage camera() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(METAL_DARK);
		graphics.fillRoundRect(1, 4, 14, 10, 3, 3);
		graphics.setColor(METAL);
		graphics.fillRoundRect(2, 5, 12, 8, 2, 2);
		graphics.setColor(new Color(40, 120, 230));
		graphics.fillOval(5, 5, 7, 7);
		graphics.setColor(new Color(140, 200, 255));
		graphics.fillOval(6, 6, 3, 3);
		graphics.dispose();
		return image;
	}

	/** A framed picture with a sun and hills: the screenshot plugin. */
	private static BufferedImage screenshot() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(METAL);
		graphics.fillRoundRect(1, 3, 14, 11, 2, 2);
		graphics.setColor(new Color(80, 160, 230));
		graphics.fillRect(2, 4, 12, 9);
		graphics.setColor(new Color(250, 220, 100));
		graphics.fillOval(10, 5, 3, 3);
		Path2D hill = new Path2D.Float();
		hill.moveTo(2, 13);
		hill.lineTo(6, 8);
		hill.lineTo(9, 11);
		hill.lineTo(11, 9);
		hill.lineTo(14, 13);
		hill.closePath();
		graphics.setColor(new Color(70, 160, 80));
		graphics.fill(hill);
		graphics.dispose();
		return image;
	}

	/** A monitor with a lit screen: the graphics plugin. */
	private static BufferedImage graphics() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(METAL_DARK);
		graphics.fillRoundRect(1, 2, 14, 10, 2, 2);
		graphics.setColor(new Color(30, 70, 130));
		graphics.fillRect(2, 3, 12, 8);
		graphics.setColor(new Color(120, 220, 120));
		graphics.fillRect(3, 8, 3, 2);
		graphics.setColor(new Color(250, 210, 90));
		graphics.fillRect(7, 6, 3, 4);
		graphics.setColor(new Color(240, 120, 120));
		graphics.fillRect(11, 4, 2, 6);
		graphics.setColor(METAL);
		graphics.fillRect(6, 12, 4, 1);
		graphics.fillRect(4, 13, 8, 1);
		graphics.dispose();
		return image;
	}

	/** A gold coin with a sparkle: ground items. */
	private static BufferedImage groundItems() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(150, 100, 0));
		graphics.fillOval(2, 4, 11, 11);
		graphics.setColor(new Color(250, 205, 60));
		graphics.fillOval(3, 5, 9, 9);
		graphics.setColor(new Color(255, 240, 160));
		graphics.fillOval(5, 7, 3, 3);
		graphics.setColor(Color.WHITE);
		graphics.fillRect(11, 1, 1, 4);
		graphics.fillRect(9, 3, 5, 1);
		graphics.dispose();
		return image;
	}

	/** A player silhouette standing on a red marker tile. */
	private static BufferedImage playerIndicators() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Path2D diamond = new Path2D.Float();
		diamond.moveTo(8, 9);
		diamond.lineTo(14, 12);
		diamond.lineTo(8, 15);
		diamond.lineTo(2, 12);
		diamond.closePath();
		graphics.setColor(new Color(120, 20, 20));
		graphics.fill(diamond);
		graphics.setColor(new Color(255, 70, 70));
		graphics.setStroke(new BasicStroke(1.4f));
		graphics.draw(diamond);
		graphics.setColor(new Color(230, 230, 230));
		graphics.fillOval(6, 1, 4, 4);
		graphics.fillRoundRect(5, 5, 6, 5, 3, 3);
		graphics.dispose();
		return image;
	}

	/** A coin pouch with a coin on top: the loot tracker. */
	private static BufferedImage lootTracker() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The sack.
		graphics.setColor(new Color(120, 88, 40));
		graphics.fillRoundRect(3, 5, 10, 10, 6, 6);
		graphics.setColor(new Color(150, 112, 56));
		graphics.fillRoundRect(4, 8, 8, 6, 4, 4);
		// Its neck.
		graphics.setColor(new Color(90, 64, 28));
		graphics.fillRect(5, 4, 6, 2);
		// The coin.
		graphics.setColor(new Color(150, 100, 0));
		graphics.fillOval(6, 0, 8, 8);
		graphics.setColor(new Color(250, 205, 60));
		graphics.fillOval(7, 1, 6, 6);
		graphics.setColor(new Color(255, 240, 160));
		graphics.fillOval(8, 2, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A target with crosshairs: the interact highlight plugin. */
	private static BufferedImage interactHighlight() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(210, 210, 210));
		graphics.setStroke(new BasicStroke(1.4f));
		graphics.drawOval(4, 4, 8, 8);
		graphics.setColor(new Color(255, 170, 0));
		graphics.fillOval(7, 7, 2, 2);
		graphics.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(8, 1, 8, 4);
		graphics.drawLine(8, 12, 8, 15);
		graphics.drawLine(1, 8, 4, 8);
		graphics.drawLine(12, 8, 15, 8);
		graphics.dispose();
		return image;
	}

	/** A marked tile in yellow, seen in perspective over two plain tiles. */
	private static BufferedImage groundMarkers() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Path2D back = new Path2D.Float();
		back.moveTo(8, 2);
		back.lineTo(14, 5);
		back.lineTo(8, 8);
		back.lineTo(2, 5);
		back.closePath();
		graphics.setColor(new Color(70, 76, 84));
		graphics.fill(back);
		graphics.setColor(new Color(120, 128, 138));
		graphics.setStroke(new BasicStroke(1f));
		graphics.draw(back);
		Path2D front = new Path2D.Float();
		front.moveTo(8, 8);
		front.lineTo(14, 11);
		front.lineTo(8, 14);
		front.lineTo(2, 11);
		front.closePath();
		graphics.setColor(new Color(200, 170, 0));
		graphics.fill(front);
		graphics.setColor(new Color(255, 232, 60));
		graphics.setStroke(new BasicStroke(1.4f));
		graphics.draw(front);
		graphics.dispose();
		return image;
	}

	/** A pickaxe over a grey rock: the mining plugin. */
	private static BufferedImage mining() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The rock.
		Path2D rock = new Path2D.Float();
		rock.moveTo(2, 14);
		rock.lineTo(5, 9);
		rock.lineTo(11, 9);
		rock.lineTo(14, 14);
		rock.closePath();
		graphics.setColor(new Color(80, 80, 86));
		graphics.fill(rock);
		graphics.setColor(new Color(130, 130, 138));
		graphics.setStroke(new BasicStroke(1f));
		graphics.draw(rock);
		// The handle, bottom left to top right, over the rock.
		graphics.setColor(new Color(120, 84, 44));
		graphics.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(3, 13, 11, 3);
		// The double head.
		graphics.setColor(new Color(200, 210, 220));
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(7, 4, 13, 2);
		graphics.dispose();
		return image;
	}

	/** A steel axe on a brown handle: the woodcutting plugin. */
	private static BufferedImage woodcutting() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The handle, bottom left to top right.
		graphics.setColor(new Color(120, 84, 44));
		graphics.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(4, 14, 11, 5);
		// The head.
		Path2D head = new Path2D.Float();
		head.moveTo(9, 4);
		head.lineTo(14, 2);
		head.lineTo(15, 7);
		head.lineTo(10, 8);
		head.closePath();
		graphics.setColor(new Color(110, 120, 132));
		graphics.fill(head);
		graphics.setColor(new Color(200, 210, 220));
		graphics.setStroke(new BasicStroke(1f));
		graphics.draw(head);
		graphics.dispose();
		return image;
	}

	/** A cyan fish: the fishing plugin. */
	private static BufferedImage fishing() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Path2D body = new Path2D.Float();
		body.moveTo(1, 8);
		body.quadTo(5, 2, 11, 8);
		body.quadTo(5, 14, 1, 8);
		body.closePath();
		graphics.setColor(new Color(30, 80, 110));
		graphics.fill(body);
		graphics.setColor(new Color(0, 220, 255));
		graphics.setStroke(new BasicStroke(1.2f));
		graphics.draw(body);
		// The tail.
		Path2D tail = new Path2D.Float();
		tail.moveTo(11, 8);
		tail.lineTo(14, 4);
		tail.lineTo(14, 12);
		tail.closePath();
		graphics.setColor(new Color(0, 160, 200));
		graphics.fill(tail);
		// The eye.
		graphics.setColor(new Color(230, 250, 255));
		graphics.fillOval(3, 6, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A furnace with a glowing mouth: the smelting plugin. */
	private static BufferedImage smelting() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The chimney.
		graphics.setColor(new Color(90, 96, 104));
		graphics.fillRect(6, 1, 4, 5);
		graphics.setColor(new Color(55, 60, 66));
		graphics.drawRect(6, 1, 4, 5);
		// The furnace body.
		graphics.setColor(new Color(70, 74, 80));
		graphics.fillRoundRect(2, 6, 12, 9, 2, 2);
		graphics.setColor(new Color(35, 38, 42));
		graphics.drawRoundRect(2, 6, 12, 9, 2, 2);
		// The mouth and the fire inside it.
		graphics.setColor(new Color(40, 16, 8));
		graphics.fillRoundRect(5, 9, 6, 5, 2, 2);
		graphics.setColor(new Color(230, 110, 20));
		graphics.fillOval(6, 10, 4, 3);
		graphics.setColor(new Color(255, 220, 80));
		graphics.fillOval(7, 11, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A frying pan with an egg: the Cooking plugin. */
	private static BufferedImage cooking() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The pan and its handle.
		graphics.setColor(new Color(60, 62, 68));
		graphics.fillRoundRect(1, 5, 10, 9, 4, 4);
		graphics.setColor(new Color(125, 130, 138));
		graphics.drawRoundRect(1, 5, 10, 9, 4, 4);
		graphics.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.setColor(new Color(95, 70, 42));
		graphics.drawLine(10, 10, 15, 6);
		// The egg in the pan.
		graphics.setColor(new Color(245, 242, 230));
		graphics.fillOval(3, 7, 6, 5);
		graphics.setColor(new Color(250, 195, 45));
		graphics.fillOval(5, 8, 3, 3);
		graphics.dispose();
		return image;
	}

	/** An arrow with red fletching: the Ammo plugin. */
	private static BufferedImage ammo() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The wooden shaft, bottom left to top right.
		graphics.setColor(new Color(150, 110, 62));
		graphics.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(4, 12, 12, 4);
		// The steel head.
		graphics.setColor(new Color(205, 215, 228));
		graphics.fillPolygon(new int[]{14, 8, 14}, new int[]{2, 8, 2}, 3);
		graphics.setColor(new Color(110, 120, 132));
		graphics.drawPolygon(new int[]{14, 8, 14}, new int[]{2, 8, 2}, 3);
		// The red fletching at the tail.
		graphics.setColor(new Color(205, 58, 52));
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(2, 10, 5, 13);
		graphics.drawLine(4, 14, 7, 11);
		graphics.dispose();
		return image;
	}

	/** A purple winged imp: the Implings plugin. */
	private static BufferedImage implings() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The pale wings, one on each side.
		graphics.setColor(new Color(196, 178, 214));
		graphics.fillOval(0, 4, 6, 6);
		graphics.fillOval(10, 4, 6, 6);
		graphics.setColor(new Color(140, 112, 168));
		graphics.setStroke(new BasicStroke(1f));
		graphics.drawOval(0, 4, 6, 6);
		graphics.drawOval(10, 4, 6, 6);
		// The purple body and its darker outline.
		graphics.setColor(new Color(128, 74, 148));
		graphics.fillOval(4, 3, 8, 10);
		graphics.setColor(new Color(70, 36, 84));
		graphics.drawOval(4, 3, 8, 10);
		// The bright eyes and the little feet.
		graphics.setColor(new Color(250, 220, 80));
		graphics.fillOval(5, 7, 2, 2);
		graphics.fillOval(9, 7, 2, 2);
		graphics.setColor(new Color(70, 36, 84));
		graphics.fillRect(5, 13, 2, 2);
		graphics.fillRect(9, 13, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A pale die with red and dark pips: the Random Events plugin. */
	private static BufferedImage randomEvents() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(90, 96, 104));
		graphics.fillRoundRect(1, 1, 14, 14, 4, 4);
		graphics.setColor(new Color(238, 236, 222));
		graphics.fillRoundRect(2, 2, 12, 12, 3, 3);
		graphics.setColor(new Color(196, 48, 48));
		graphics.fillOval(4, 4, 3, 3);
		graphics.fillOval(9, 9, 3, 3);
		graphics.setColor(new Color(42, 42, 46));
		graphics.fillOval(9, 4, 2, 2);
		graphics.fillOval(4, 9, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A gold coin with a green price tag: the Item Prices plugin. */
	private static BufferedImage itemPrices() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The coin.
		graphics.setColor(new Color(205, 160, 40));
		graphics.fillOval(1, 2, 11, 11);
		graphics.setColor(new Color(248, 218, 110));
		graphics.fillOval(3, 4, 7, 7);
		graphics.setColor(new Color(120, 88, 20));
		graphics.drawLine(6, 5, 6, 10);
		graphics.drawLine(5, 6, 7, 6);
		graphics.drawLine(5, 9, 7, 9);
		// The green tag at the top right.
		graphics.setColor(new Color(52, 150, 76));
		graphics.fillPolygon(new int[]{8, 14, 14}, new int[]{1, 1, 8}, 3);
		graphics.setColor(new Color(22, 88, 42));
		graphics.drawPolygon(new int[]{8, 14, 14}, new int[]{1, 1, 8}, 3);
		graphics.setColor(new Color(235, 245, 232));
		graphics.fillOval(11, 4, 2, 2);
		graphics.dispose();
		return image;
	}

	/** Three rising bars and a sparkle: the Virtual Levels plugin. */
	private static BufferedImage virtualLevels() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(38, 46, 66));
		graphics.fillRoundRect(1, 1, 14, 14, 3, 3);
		graphics.setColor(new Color(196, 154, 58));
		graphics.fillRect(3, 9, 2, 4);
		graphics.setColor(new Color(236, 194, 76));
		graphics.fillRect(6, 6, 2, 7);
		graphics.setColor(new Color(255, 232, 130));
		graphics.fillRect(9, 3, 2, 10);
		graphics.setColor(new Color(120, 214, 255));
		graphics.fillOval(10, 1, 4, 4);
		graphics.setColor(new Color(234, 249, 255));
		graphics.fillOval(11, 2, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A red button with a clock face: the Report Button plugin. */
	private static BufferedImage reportButton() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(140, 30, 30));
		graphics.fillRoundRect(1, 3, 14, 10, 3, 3);
		graphics.setColor(new Color(235, 80, 70));
		graphics.drawRoundRect(1, 3, 14, 10, 3, 3);
		// The clock face on the button.
		graphics.setColor(new Color(245, 235, 220));
		graphics.fillOval(5, 4, 7, 7);
		graphics.setColor(new Color(50, 40, 40));
		graphics.drawOval(5, 4, 7, 7);
		graphics.drawLine(8, 7, 8, 5);
		graphics.drawLine(8, 7, 10, 8);
		graphics.dispose();
		return image;
	}

	/** A bone and a coin: the drop lookup. */
	private static BufferedImage drops() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The coin, behind the bone.
		graphics.setColor(new Color(120, 90, 20));
		graphics.fillOval(8, 7, 7, 7);
		graphics.setColor(new Color(255, 200, 60));
		graphics.fillOval(8, 7, 6, 6);
		graphics.setColor(new Color(120, 90, 20));
		graphics.drawOval(8, 7, 6, 6);
		// The bone, across it.
		graphics.setColor(new Color(235, 235, 220));
		graphics.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(3, 4, 9, 13);
		graphics.fillOval(1, 2, 4, 4);
		graphics.fillOval(7, 11, 4, 4);
		graphics.dispose();
		return image;
	}

	/** A steel magnifier: the search box. */
	private static BufferedImage search() {
		BufferedImage image = new BufferedImage(12, 12, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = begin(image);
		graphics.setColor(METAL_DARK);
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawOval(1, 1, 7, 7);
		graphics.drawLine(8, 8, 10, 10);
		graphics.dispose();
		return image;
	}

	/**
	 * RuneLite's plugin switch (its switcher_on.png, drawn here rather than
	 * copied): a rounded track with a round knob, green with the knob on the
	 * right when on, grey with it on the left when off.
	 */
	private static BufferedImage toggle(boolean on) {
		BufferedImage image = new BufferedImage(26, 13, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = begin(image);
		graphics.setColor(on ? new Color(0, 153, 0) : new Color(84, 84, 84));
		graphics.fillRoundRect(0, 1, 26, 11, 11, 11);
		graphics.setColor(on ? new Color(0, 112, 0) : new Color(56, 56, 56));
		graphics.drawRoundRect(0, 1, 25, 10, 11, 11);
		graphics.setColor(new Color(238, 238, 238));
		graphics.fillOval(on ? 14 : 2, 2, 10, 9);
		graphics.setColor(new Color(150, 150, 150));
		graphics.drawOval(on ? 14 : 2, 2, 10, 9);
		graphics.dispose();
		return image;
	}

	/** A bank chest with three sorted rows: the bank organizer. */
	private static BufferedImage bankOrganizer() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(92, 68, 42));
		graphics.fillRoundRect(1, 3, 14, 11, 3, 3);
		graphics.setColor(new Color(190, 150, 70));
		graphics.drawRoundRect(1, 3, 13, 10, 3, 3);
		graphics.setColor(new Color(230, 200, 120));
		for (int row = 0; row < 3; row++) {
			graphics.fillRect(4 + row, 5 + row * 3, 9 - row, 2);
		}
		graphics.dispose();
		return image;
	}

	/** A dark terminal with a green prompt: the commands panel. */
	private static BufferedImage commands() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(24, 26, 24));
		graphics.fillRoundRect(0, 2, 16, 12, 3, 3);
		graphics.setColor(new Color(90, 96, 104));
		graphics.drawRoundRect(0, 2, 15, 11, 3, 3);
		// The prompt: a chevron and the cursor.
		graphics.setColor(new Color(120, 220, 120));
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(4, 6, 6, 8);
		graphics.drawLine(6, 8, 4, 10);
		graphics.fillRect(8, 9, 5, 2);
		graphics.dispose();
		return image;
	}

	/** A coin purse with a coin at its mouth: the shops. */
	private static BufferedImage shop() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The purse, and the tie at its neck.
		graphics.setColor(new Color(126, 88, 54));
		graphics.fillRoundRect(3, 6, 10, 9, 6, 6);
		graphics.setColor(new Color(72, 48, 28));
		graphics.drawRoundRect(3, 6, 10, 9, 6, 6);
		graphics.setColor(new Color(52, 34, 20));
		graphics.fillRect(5, 5, 6, 2);
		// The coin, held out of the top.
		graphics.setColor(new Color(120, 90, 20));
		graphics.fillOval(6, 0, 8, 8);
		graphics.setColor(new Color(255, 200, 60));
		graphics.fillOval(6, 0, 7, 7);
		graphics.setColor(new Color(120, 90, 20));
		graphics.drawOval(6, 0, 7, 7);
		graphics.dispose();
		return image;
	}

	/** A rolled parchment with two lines of writing: the quest list. */
	private static BufferedImage questList() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(214, 196, 148));
		graphics.fillRoundRect(3, 2, 10, 12, 3, 3);
		graphics.setColor(new Color(140, 118, 72));
		graphics.drawRoundRect(3, 2, 10, 12, 3, 3);
		// The writing, and the seal at the foot of the scroll.
		graphics.setColor(new Color(90, 70, 40));
		graphics.drawLine(5, 6, 11, 6);
		graphics.drawLine(5, 8, 11, 8);
		graphics.drawLine(5, 10, 9, 10);
		graphics.setColor(new Color(200, 40, 40));
		graphics.fillOval(9, 10, 3, 3);
		graphics.dispose();
		return image;
	}

	/** An isometric tile in cyan: tile indicators. */
	private static BufferedImage tileIndicators() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Path2D diamond = new Path2D.Float();
		diamond.moveTo(8, 2);
		diamond.lineTo(14, 6);
		diamond.lineTo(8, 10);
		diamond.lineTo(2, 6);
		diamond.closePath();
		graphics.setColor(new Color(40, 90, 120));
		graphics.fill(diamond);
		graphics.setColor(new Color(0, 230, 255));
		graphics.setStroke(new BasicStroke(1.4f));
		graphics.draw(diamond);
		graphics.setColor(new Color(0, 160, 200));
		graphics.drawLine(8, 10, 8, 15);
		graphics.dispose();
		return image;
	}

	/** A gold key: key remapping. */
	private static BufferedImage key() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(205, 150, 20));
		graphics.setStroke(new BasicStroke(2.0f));
		graphics.drawOval(2, 3, 7, 7);
		graphics.drawLine(8, 9, 14, 15);
		graphics.drawLine(12, 13, 14, 11);
		graphics.dispose();
		return image;
	}

	/** A pale bone skull: the Slayer task panel. */
	private static BufferedImage slayer() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(232, 226, 208));
		graphics.fillOval(3, 1, 10, 10);
		graphics.fillRoundRect(5, 9, 6, 5, 2, 2);
		graphics.setColor(new Color(110, 104, 92));
		graphics.setStroke(new BasicStroke(0.8f));
		graphics.drawOval(3, 1, 10, 10);
		// The eye sockets, nose and teeth.
		graphics.setColor(new Color(36, 32, 30));
		graphics.fillOval(5, 5, 3, 3);
		graphics.fillOval(9, 5, 3, 3);
		Path2D nose = new Path2D.Float();
		nose.moveTo(8, 8);
		nose.lineTo(7, 10);
		nose.lineTo(9, 10);
		nose.closePath();
		graphics.fill(nose);
		graphics.drawLine(6, 12, 6, 14);
		graphics.drawLine(8, 12, 8, 14);
		graphics.drawLine(10, 12, 10, 14);
		graphics.dispose();
		return image;
	}

	/** A purple-lit tombstone: the Barrows tracker. */
	private static BufferedImage barrows() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The mound under the stone.
		graphics.setColor(new Color(40, 60, 46));
		graphics.fillOval(1, 12, 14, 4);
		// The tombstone.
		graphics.setColor(new Color(108, 108, 132));
		graphics.fillRoundRect(3, 1, 10, 13, 8, 8);
		graphics.setColor(new Color(46, 44, 62));
		graphics.setStroke(new BasicStroke(1f));
		graphics.drawRoundRect(3, 1, 10, 13, 8, 8);
		// Its glowing purple rune.
		Path2D rune = new Path2D.Float();
		rune.moveTo(8, 4);
		rune.lineTo(11, 8);
		rune.lineTo(8, 11);
		rune.lineTo(5, 8);
		rune.closePath();
		graphics.setColor(new Color(165, 85, 220));
		graphics.fill(rune);
		graphics.setColor(new Color(230, 180, 255));
		graphics.fillOval(7, 7, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A lava cave with a flame: the Fight Caves wave tracker. */
	private static BufferedImage fightCaves() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(64, 34, 26));
		graphics.fillRoundRect(1, 2, 14, 13, 6, 6);
		graphics.setColor(new Color(118, 58, 36));
		graphics.fillRoundRect(2, 3, 12, 11, 5, 5);
		graphics.setColor(new Color(226, 72, 24));
		graphics.fillOval(4, 5, 8, 10);
		// The flame in the mouth of the cave.
		Path2D flame = new Path2D.Float();
		flame.moveTo(8, 13);
		flame.quadTo(4, 10, 7, 6);
		flame.quadTo(8, 8, 9, 5);
		flame.quadTo(12, 9, 8, 13);
		flame.closePath();
		graphics.setColor(new Color(255, 196, 52));
		graphics.fill(flame);
		graphics.setColor(new Color(255, 246, 180));
		graphics.fillOval(7, 9, 3, 3);
		graphics.dispose();
		return image;
	}

	/** A four-colour heraldic shield: the God Wars tracker. */
	private static BufferedImage godWars() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Path2D shield = new Path2D.Float();
		shield.moveTo(2, 2);
		shield.lineTo(14, 2);
		shield.lineTo(14, 8);
		shield.lineTo(8, 15);
		shield.lineTo(2, 8);
		shield.closePath();
		graphics.setClip(shield);
		// Saradomin, Zamorak, Bandos and Armadyl.
		graphics.setColor(new Color(50, 185, 220));
		graphics.fillRect(2, 2, 6, 6);
		graphics.setColor(new Color(210, 60, 64));
		graphics.fillRect(8, 2, 6, 6);
		graphics.setColor(new Color(96, 165, 64));
		graphics.fillRect(2, 8, 6, 7);
		graphics.setColor(new Color(74, 124, 214));
		graphics.fillRect(8, 8, 6, 7);
		graphics.setClip(null);
		graphics.setColor(new Color(32, 32, 36));
		graphics.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.draw(shield);
		graphics.dispose();
		return image;
	}

	/** A dark beast head with red eyes: the Corporeal Beast tracker. */
	private static BufferedImage corporeal() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(78, 68, 96));
		graphics.fillOval(1, 3, 14, 11);
		graphics.setColor(new Color(40, 34, 52));
		graphics.fillOval(3, 5, 10, 8);
		// Horns.
		graphics.setColor(new Color(150, 140, 170));
		graphics.fillPolygon(new int[]{3, 5, 7}, new int[]{4, 0, 3}, 3);
		graphics.fillPolygon(new int[]{13, 11, 9}, new int[]{4, 0, 3}, 3);
		// Red eyes and teeth.
		graphics.setColor(new Color(255, 50, 50));
		graphics.fillOval(5, 7, 2, 2);
		graphics.fillOval(9, 7, 2, 2);
		graphics.setColor(new Color(230, 225, 210));
		graphics.fillRect(6, 11, 1, 2);
		graphics.fillRect(8, 11, 1, 2);
		graphics.fillRect(10, 11, 1, 2);
		graphics.dispose();
		return image;
	}

	/** A horned fiery demon with a small shield: the Tormented Demons tracker. */
	private static BufferedImage tormentedDemons() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Horns and head.
		graphics.setColor(new Color(90, 32, 24));
		graphics.fillPolygon(new int[]{3, 5, 7}, new int[]{4, 0, 3}, 3);
		graphics.fillPolygon(new int[]{13, 11, 9}, new int[]{4, 0, 3}, 3);
		graphics.setColor(new Color(188, 72, 36));
		graphics.fillOval(2, 3, 12, 10);
		graphics.setColor(new Color(255, 160, 50));
		graphics.fillOval(4, 5, 8, 6);
		// Eyes and mouth.
		graphics.setColor(new Color(255, 240, 150));
		graphics.fillRect(5, 7, 2, 2);
		graphics.fillRect(9, 7, 2, 2);
		graphics.setColor(new Color(110, 24, 18));
		graphics.fillRect(6, 10, 4, 1);
		// Small blue-white shield in the lower corner.
		graphics.setColor(new Color(160, 225, 255));
		graphics.fillPolygon(new int[]{9, 15, 15, 12}, new int[]{10, 10, 13, 15}, 4);
		graphics.setColor(new Color(40, 70, 100));
		graphics.drawPolygon(new int[]{9, 15, 15, 12}, new int[]{10, 10, 13, 15}, 4);
		graphics.dispose();
		return image;
	}

	/** Three coloured crowns: the Dagannoth Kings tracker. */
	private static BufferedImage dagannothKings() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		int[][] crowns = {
			{0, 13, 0, 6, 3, 9, 6, 6, 6, 13},
			{5, 14, 5, 5, 8, 9, 11, 5, 11, 14},
			{10, 13, 10, 6, 13, 9, 16, 6, 16, 13}
		};
		Color[] colors = {
			new Color(222, 86, 64), new Color(76, 142, 216), new Color(232, 190, 70)
		};
		for (int i = 0; i < crowns.length; i++) {
			final int[] p = crowns[i];
			graphics.setColor(colors[i]);
			graphics.fillPolygon(new int[]{p[0], p[2], p[4], p[6], p[8]},
				new int[]{p[1], p[3], p[5], p[7], p[9]}, 5);
			graphics.setColor(new Color(60, 40, 20));
			graphics.drawPolygon(new int[]{p[0], p[2], p[4], p[6], p[8]},
				new int[]{p[1], p[3], p[5], p[7], p[9]}, 5);
			graphics.fillRect(p[0], p[1] - 2, p[8] - p[0], 2);
		}
		graphics.setColor(new Color(240, 215, 110));
		graphics.fillRect(0, 12, 16, 1);
		graphics.dispose();
		return image;
	}

	/** A gold-and-brown scarab with red eyes: the Kalphite Queen tracker. */
	private static BufferedImage kalphiteQueen() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Legs behind the shell.
		graphics.setColor(new Color(92, 58, 24));
		graphics.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(3, 5, 1, 3);
		graphics.drawLine(3, 8, 0, 8);
		graphics.drawLine(3, 11, 1, 13);
		graphics.drawLine(13, 5, 15, 3);
		graphics.drawLine(13, 8, 16, 8);
		graphics.drawLine(13, 11, 15, 13);
		// Shell and wing split.
		graphics.setColor(new Color(214, 158, 52));
		graphics.fillOval(3, 3, 10, 11);
		graphics.setColor(new Color(128, 82, 24));
		graphics.drawOval(3, 3, 10, 11);
		graphics.drawLine(8, 4, 8, 13);
		// Head and red eyes.
		graphics.setColor(new Color(150, 100, 34));
		graphics.fillOval(5, 1, 6, 4);
		graphics.setColor(new Color(235, 50, 40));
		graphics.fillRect(6, 2, 1, 1);
		graphics.fillRect(9, 2, 1, 1);
		graphics.dispose();
		return image;
	}

	/** A silver helm with a purple visor: the Pest Control tracker. */
	private static BufferedImage pestControl() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Shoulder plates.
		graphics.setColor(new Color(78, 86, 98));
		graphics.fillRoundRect(2, 11, 12, 4, 3, 3);
		// Silver helmet dome.
		graphics.setColor(new Color(196, 202, 210));
		graphics.fillOval(4, 2, 8, 10);
		graphics.setColor(new Color(70, 78, 90));
		graphics.drawOval(4, 2, 8, 10);
		// Purple visor and highlight.
		graphics.setColor(new Color(104, 44, 148));
		graphics.fillRect(5, 6, 6, 2);
		graphics.setColor(new Color(190, 130, 240));
		graphics.fillRect(6, 6, 4, 1);
		// Gold crest.
		graphics.setColor(new Color(255, 187, 0));
		graphics.fillRect(7, 1, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A purple wizard hat with a gold band and star: the Mage Training Arena tracker. */
	private static BufferedImage mageTraining() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Dark purple hat brim.
		graphics.setColor(new Color(54, 30, 92));
		graphics.fillRoundRect(2, 11, 12, 3, 3, 3);
		// Hat cone and lighter left fold.
		graphics.setColor(new Color(88, 48, 146));
		graphics.fillPolygon(new int[]{8, 3, 13}, new int[]{1, 12, 12}, 3);
		graphics.setColor(new Color(130, 84, 198));
		graphics.fillPolygon(new int[]{8, 5, 9}, new int[]{3, 12, 12}, 3);
		// Gold band and star.
		graphics.setColor(new Color(255, 187, 0));
		graphics.fillRect(4, 10, 8, 2);
		graphics.fillRect(7, 5, 2, 3);
		graphics.fillRect(6, 6, 4, 1);
		// Pale magic glint at the tip.
		graphics.setColor(new Color(190, 240, 255));
		graphics.fillRect(8, 1, 1, 2);
		graphics.dispose();
		return image;
	}

	/** A blue-steel shield with a gold boss: the Warriors' Guild tracker. */
	private static BufferedImage warriorsGuild() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Dark steel shield rim.
		graphics.setColor(new Color(52, 62, 80));
		graphics.fillPolygon(new int[]{8, 14, 14, 8, 2, 2}, new int[]{1, 4, 10, 15, 10, 4}, 6);
		// Silver-blue face.
		graphics.setColor(new Color(132, 164, 204));
		graphics.fillPolygon(new int[]{8, 12, 12, 8, 4, 4}, new int[]{3, 5, 9, 12, 9, 5}, 6);
		// Paler left half.
		graphics.setColor(new Color(180, 206, 232));
		graphics.fillPolygon(new int[]{8, 4, 4, 8}, new int[]{3, 5, 9, 12}, 4);
		// Gold boss and bronze trim.
		graphics.setColor(new Color(255, 187, 0));
		graphics.fillRect(7, 6, 2, 2);
		graphics.setColor(new Color(190, 122, 54));
		graphics.fillRect(7, 3, 2, 2);
		graphics.fillRect(7, 10, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A dark red dragon head with a gold eye: the KBD / Mithril rare tracker. */
	private static BufferedImage kbdMithril() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// Horns and head.
		graphics.setColor(new Color(90, 86, 80));
		graphics.fillPolygon(new int[]{4, 6, 8, 4}, new int[]{1, 3, 4, 5}, 4);
		graphics.fillPolygon(new int[]{12, 10, 8, 12}, new int[]{1, 3, 4, 5}, 4);
		graphics.setColor(new Color(150, 38, 38));
		graphics.fillPolygon(new int[]{8, 13, 14, 12, 8, 4, 2, 3}, new int[]{4, 6, 10, 14, 15, 14, 10, 6}, 8);
		// Snout and pale jaw.
		graphics.setColor(new Color(184, 58, 48));
		graphics.fillRect(6, 9, 4, 4);
		graphics.setColor(new Color(224, 170, 112));
		graphics.fillRect(6, 13, 4, 2);
		// Gold eye and nostril.
		graphics.setColor(new Color(255, 200, 60));
		graphics.fillRect(10, 7, 2, 2);
		graphics.setColor(new Color(40, 24, 24));
		graphics.fillRect(7, 10, 1, 1);
		graphics.fillRect(9, 10, 1, 1);
		graphics.dispose();
		return image;
	}

	/** A red shield with a gold crown: the Bossing group. */
	private static BufferedImage bossing() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(70, 20, 20));
		graphics.fillPolygon(new int[]{8, 14, 13, 8, 3, 2}, new int[]{1, 3, 10, 15, 10, 3}, 6);
		graphics.setColor(new Color(178, 42, 42));
		graphics.fillPolygon(new int[]{8, 12, 11, 8, 5, 4}, new int[]{3, 5, 9, 13, 9, 5}, 6);
		graphics.setColor(new Color(255, 200, 60));
		graphics.fillPolygon(new int[]{5, 5, 7, 8, 9, 11, 11}, new int[]{10, 6, 8, 5, 8, 6, 10}, 7);
		graphics.setColor(new Color(255, 235, 160));
		graphics.fillRect(5, 10, 7, 1);
		graphics.dispose();
		return image;
	}

	/** A gold trophy on a blue tile: the Minigames group. */
	private static BufferedImage minigames() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(24, 44, 86));
		graphics.fillRoundRect(1, 1, 14, 14, 4, 4);
		graphics.setColor(new Color(40, 76, 132));
		graphics.fillRoundRect(2, 2, 12, 12, 3, 3);
		graphics.setColor(new Color(210, 160, 50));
		graphics.drawArc(1, 4, 5, 5, 90, 180);
		graphics.drawArc(10, 4, 5, 5, -90, 180);
		graphics.setColor(new Color(250, 210, 90));
		graphics.fillPolygon(new int[]{5, 11, 10, 6}, new int[]{3, 3, 9, 9}, 4);
		graphics.setColor(new Color(190, 132, 36));
		graphics.fillRect(7, 9, 2, 3);
		graphics.fillRect(5, 12, 6, 2);
		graphics.dispose();
		return image;
	}

	/** A tan paw print: the Hunter trap timers. */
	private static BufferedImage hunter() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		Color shade = new Color(112, 76, 40);
		Color fur = new Color(224, 188, 132);
		graphics.setColor(shade);
		graphics.fillOval(3, 7, 10, 7);
		graphics.fillOval(2, 3, 4, 5);
		graphics.fillOval(5, 1, 4, 5);
		graphics.fillOval(9, 1, 4, 5);
		graphics.fillOval(11, 4, 4, 5);
		graphics.setColor(fur);
		graphics.fillOval(4, 8, 8, 5);
		graphics.fillOval(3, 4, 2, 3);
		graphics.fillOval(6, 2, 2, 3);
		graphics.fillOval(10, 2, 2, 3);
		graphics.fillOval(12, 5, 2, 3);
		graphics.dispose();
		return image;
	}

	/** A robot head with green eyes: the bot's own panel. */
	private static BufferedImage botPanel() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		// The antenna and its red tip.
		graphics.setColor(new Color(190, 196, 204));
		graphics.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(8, 3, 8, 1);
		graphics.setColor(new Color(230, 80, 70));
		graphics.fillOval(7, 0, 2, 2);
		// The head and its dark face plate.
		graphics.setColor(new Color(128, 138, 150));
		graphics.fillRoundRect(2, 3, 12, 9, 4, 4);
		graphics.setColor(new Color(54, 60, 68));
		graphics.drawRoundRect(2, 3, 12, 9, 4, 4);
		graphics.setColor(new Color(32, 36, 42));
		graphics.fillRoundRect(4, 5, 8, 5, 2, 2);
		// The eyes.
		graphics.setColor(new Color(110, 235, 130));
		graphics.fillRect(5, 6, 2, 2);
		graphics.fillRect(9, 6, 2, 2);
		// The shoulders and a status light.
		graphics.setColor(new Color(96, 106, 118));
		graphics.fillRoundRect(4, 12, 8, 4, 2, 2);
		graphics.setColor(new Color(110, 235, 130));
		graphics.fillRect(7, 13, 2, 1);
		graphics.dispose();
		return image;
	}

	/** A speedometer dial with a red needle: FPS Control. */
	private static BufferedImage fpsControl() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(90, 110, 130));
		graphics.fillOval(2, 3, 12, 12);
		graphics.setColor(new Color(220, 230, 240));
		graphics.fillOval(3, 4, 10, 10);
		graphics.setColor(new Color(60, 70, 85));
		for (int i = 0; i < 5; i++) {
			int angle = (int) Math.round((150 + i * 60) * Math.PI / 180.0);
			int x1 = 8 + (int) Math.round(Math.cos(angle) * 4);
			int y1 = 9 + (int) Math.round(Math.sin(angle) * 4);
			int x2 = 8 + (int) Math.round(Math.cos(angle) * 5);
			int y2 = 9 + (int) Math.round(Math.sin(angle) * 5);
			graphics.fillRect(x1, y1, 1, 1);
			graphics.fillRect(x2, y2, 1, 1);
		}
		graphics.setColor(new Color(230, 50, 50));
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(8, 10, 12, 6);
		graphics.fillOval(7, 9, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A dark tooltip box with two text lines and a tail: Mouse Tooltips. */
	private static BufferedImage mouseTooltips() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(45, 46, 55));
		graphics.fillRoundRect(1, 1, 14, 9, 3, 3);
		graphics.setColor(new Color(160, 180, 210));
		graphics.drawRoundRect(1, 1, 14, 9, 3, 3);
		graphics.setColor(new Color(235, 238, 245));
		graphics.fillRect(4, 4, 8, 1);
		graphics.fillRect(4, 7, 5, 1);
		graphics.setColor(new Color(255, 190, 50));
		graphics.fillPolygon(new int[]{4, 8, 5}, new int[]{10, 10, 14}, 3);
		graphics.dispose();
		return image;
	}

	/** A magnifier over a gold coin: Examine. */
	private static BufferedImage examine() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(90, 70, 20));
		graphics.fillOval(1, 7, 8, 8);
		graphics.setColor(new Color(255, 200, 60));
		graphics.fillOval(2, 8, 6, 6);
		graphics.setColor(new Color(120, 90, 20));
		graphics.drawOval(2, 8, 6, 6);
		graphics.setColor(new Color(200, 220, 240));
		graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawOval(4, 1, 8, 8);
		graphics.drawLine(11, 8, 14, 12);
		graphics.setColor(new Color(120, 150, 190));
		graphics.fillOval(7, 4, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A speech bubble with a small clock: Chat History. */
	private static BufferedImage chatHistory() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(55, 105, 165));
		graphics.fillRoundRect(1, 2, 14, 10, 4, 4);
		graphics.fillPolygon(new int[]{4, 7, 4}, new int[]{11, 11, 15}, 3);
		graphics.setColor(new Color(155, 205, 250));
		graphics.drawRoundRect(1, 2, 14, 10, 4, 4);
		graphics.setColor(new Color(235, 240, 250));
		graphics.fillRect(4, 5, 8, 1);
		graphics.fillRect(4, 8, 5, 1);
		graphics.setColor(new Color(40, 46, 58));
		graphics.fillOval(10, 9, 6, 6);
		graphics.setColor(new Color(255, 205, 65));
		graphics.drawOval(10, 9, 6, 6);
		graphics.drawLine(13, 12, 13, 10);
		graphics.drawLine(13, 12, 15, 12);
		graphics.dispose();
		return image;
	}

	/** A small brown panel of four-by-three item slots: Inventory Viewer. */
	private static BufferedImage inventoryViewer() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(70, 61, 50));
		graphics.fillRoundRect(1, 1, 14, 14, 3, 3);
		graphics.setColor(new Color(170, 150, 110));
		graphics.drawRoundRect(1, 1, 14, 14, 3, 3);
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 4; col++) {
				if (row == 0 && col == 1) {
					graphics.setColor(new Color(90, 220, 110));
				} else if (row == 1 && col == 2) {
					graphics.setColor(new Color(255, 190, 50));
				} else if (row == 2 && col == 3) {
					graphics.setColor(new Color(90, 160, 230));
				} else {
					graphics.setColor(new Color(120, 105, 85));
				}
				graphics.fillRect(2 + col * 3, 2 + row * 4, 2, 2);
			}
		}
		graphics.dispose();
		return image;
	}

	/** A clock face with two hands: Chat Timestamps. */
	private static BufferedImage chatTimestamps() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(45, 46, 55));
		graphics.fillOval(2, 2, 11, 11);
		graphics.setColor(new Color(200, 210, 225));
		graphics.drawOval(2, 2, 11, 11);
		graphics.setColor(new Color(235, 238, 245));
		graphics.drawLine(8, 8, 8, 4);
		graphics.drawLine(8, 8, 11, 9);
		graphics.setColor(new Color(255, 190, 50));
		graphics.fillRect(7, 7, 2, 2);
		graphics.dispose();
		return image;
	}

	/** A four by four slot grid with one highlighted slot: Inventory Grid. */
	private static BufferedImage inventoryGrid() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		for (int row = 0; row < 4; row++) {
			for (int col = 0; col < 4; col++) {
				int x = 1 + col * 4;
				int y = 1 + row * 4;
				if (row == 1 && col == 2) {
					graphics.setColor(new Color(90, 220, 110));
					graphics.fillRect(x, y, 3, 3);
				} else {
					graphics.setColor(new Color(90, 100, 115));
					graphics.fillRect(x, y, 3, 3);
				}
			}
		}
		graphics.setColor(new Color(220, 230, 240));
		graphics.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(5, 13, 11, 4);
		graphics.dispose();
		return image;
	}

	/** A crossed sword and red warning mark: Attack Styles. */
	private static BufferedImage attackStyles() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(200, 210, 225));
		graphics.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(2, 13, 12, 3);
		graphics.setColor(new Color(140, 150, 170));
		graphics.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.drawLine(3, 9, 7, 13);
		graphics.setColor(new Color(255, 190, 50));
		graphics.fillRect(2, 13, 2, 2);
		graphics.setColor(new Color(230, 60, 60));
		graphics.fillOval(10, 9, 5, 5);
		graphics.setColor(Color.WHITE);
		graphics.fillRect(12, 10, 1, 3);
		graphics.dispose();
		return image;
	}

	/** A plug with red body and metal prongs: a plugin. */
	private static BufferedImage plug() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(METAL);
		graphics.fillRoundRect(6, 1, 2, 4, 1, 1);
		graphics.fillRoundRect(9, 1, 2, 4, 1, 1);
		graphics.setColor(new Color(200, 60, 60));
		graphics.fillRoundRect(4, 5, 9, 7, 2, 2);
		graphics.setColor(new Color(240, 120, 120));
		graphics.fillRect(5, 6, 3, 2);
		graphics.setColor(new Color(120, 40, 40));
		graphics.fillRect(7, 12, 3, 3);
		graphics.dispose();
		return image;
	}

	/** The fallback for RuneLite's bar chart, drawn if its PNG is absent. */
	private static BufferedImage skills() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(220, 60, 60));
		graphics.fillRect(2, 9, 3, 6);
		graphics.setColor(new Color(70, 200, 90));
		graphics.fillRect(6, 5, 3, 10);
		graphics.setColor(new Color(80, 140, 240));
		graphics.fillRect(10, 1, 3, 14);
		graphics.dispose();
		return image;
	}

	/** The fallback for RuneLite's configuration gear, drawn if its PNG is absent. */
	private static BufferedImage gear() {
		BufferedImage image = blank();
		Graphics2D graphics = begin(image);
		graphics.setColor(new Color(225, 225, 225));
		graphics.setStroke(new BasicStroke(2.0f));
		graphics.drawOval(2, 2, 12, 12);
		graphics.fillOval(6, 6, 4, 4);
		for (int i = 0; i < 8; i++) {
			double angle = Math.PI * i / 4.0;
			int x1 = (int) Math.round(8 + Math.cos(angle) * 6);
			int y1 = (int) Math.round(8 + Math.sin(angle) * 6);
			int x2 = (int) Math.round(8 + Math.cos(angle) * 7);
			int y2 = (int) Math.round(8 + Math.sin(angle) * 7);
			graphics.drawLine(x1, y1, x2, y2);
		}
		graphics.dispose();
		return image;
	}

	private static BufferedImage chevron(boolean flip) {
		BufferedImage image = new BufferedImage(10, 20, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(new Color(190, 190, 190));
		int x1 = flip ? 2 : 8;
		int x2 = flip ? 8 : 2;
		graphics.drawLine(x1, 4, x2, 10);
		graphics.drawLine(x2, 10, x1, 16);
		graphics.dispose();
		return image;
	}

	private static BufferedImage placeholder(int size) {
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(BACKGROUND);
		graphics.fillRect(0, 0, size, size);
		graphics.setColor(ACCENT);
		int border = Math.max(1, size / 16);
		graphics.fillRect(0, 0, size, border);
		graphics.fillRect(0, size - border, size, border);
		graphics.dispose();
		return image;
	}
}
