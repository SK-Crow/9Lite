/*
 * 9Lite clue scroll plugin (not RuneLite code).
 *
 * RuneLite's ClueScrollPlugin turns the clue item the player is carrying into the
 * answer: the text on the scroll, the items an emote clue asks for, where a map or
 * coordinate clue digs, and a hint arrow pointing that way. The clues themselves
 * are not in the client cache, so they come from 2009scape's own treasure trail
 * handlers through tools/gen_clues.py (see ClueData).
 *
 * The trigger is the backpack, like RuneLite's: every game tick the inventory
 * container is scanned for a known clue id, and the panel follows whichever clue
 * is in it (RuneLite reads the clue's item container too, one event ahead of the
 * tick).
 *
 * The panel is this client's usual stacked panel, not RuneLite's clue box: the
 * text is wrapped to the panel, emote clues list each slot's items by name (this
 * client has no item-icon row in a panel), and the hint arrow is a triangle at the
 * edge of the view in the direction of the target with the distance in tiles.
 *
 * Not ported: the map picture for a map clue (RuneLite shows the map interface
 * itself), the world map marker, the music overlay, and "Identify".
 */
package net.runelite.client.plugins.cluescroll;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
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
import rt4.Inv;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.PlayerList;

@PluginDescriptor(
	name = "Clue Scroll",
	description = "Shows the answer to the clue scroll you are carrying",
	tags = {"clue", "scroll", "treasure", "overlay"},
	configName = ClueScrollConfig.GROUP
)
public final class ClueScrollPlugin extends Plugin implements OverlayPainter
{
	/** RuneLite's {@code InventoryID.INVENTORY}: the player's own backpack. */
	private static final int INVENTORY_ID = 93;

	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 210);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color TITLE_COLOR = new Color(255, 187, 0);
	private static final Color ANSWER_COLOR = new Color(170, 255, 170);

	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;
	private static final int MAX_TEXT_WIDTH = 210;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;

	private ClueData.Clue clue;

	public ClueScrollPlugin(ConfigManager configManager, OverlayLayer overlayLayer)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp()
	{
		clue = null;
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown()
	{
		overlayLayer.removePainter(this);
		clue = null;
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final Inv inventory = (Inv) Inv.objectContainerCache.get(INVENTORY_ID);
		if (inventory == null)
		{
			clue = null;
			return;
		}
		ClueData.Clue found = null;
		for (int slot = 0; slot < inventory.objectIds.length && found == null; slot++)
		{
			final int itemId = inventory.objectIds[slot];
			if (itemId >= 0)
			{
				found = ClueData.forId(itemId);
			}
		}
		clue = found;
	}

	@Override
	public void paint(OverlayGraphics graphics)
	{
		if (clue == null || PlayerList.self == null)
		{
			return;
		}
		final List<String> lines = new ArrayList<>();
		final List<String> answers = new ArrayList<>();
		for (String text : clue.getText().replace("<br>", "\n").split("\n"))
		{
			if (!text.trim().isEmpty())
			{
				lines.addAll(wrap(graphics, text.trim()));
			}
		}
		switch (clue.getKind())
		{
			case EMOTE:
				if (!clue.getEmote().isEmpty())
				{
					final String emote = clue.getCommenceEmote().isEmpty()
						? clue.getEmote()
						: clue.getEmote() + " then " + clue.getCommenceEmote();
					answers.add("Emote: " + emote);
				}
				for (int[] group : clue.getItems())
				{
					final List<String> names = new ArrayList<>();
					for (int itemId : group)
					{
						final String name = nameOf(itemId);
						if (name != null)
						{
							names.add(name);
						}
					}
					if (!names.isEmpty())
					{
						answers.addAll(wrap(graphics, "Equip: " + String.join(" or ", names)));
					}
				}
				break;
			case MAP:
			case COORDINATE:
				answers.add("Dig at " + clue.getX() + ", " + clue.getY()
					+ (clue.getPlane() == 0 ? "" : " (level " + clue.getPlane() + ")"));
				break;
			default:
				break;
		}

		final int lineHeight = graphics.textHeight() + 1;
		final int lines_ = lines.size() + answers.size() + 1;
		final int height = PANEL_PADDING * 2 + lineHeight * lines_;
		int width = graphics.textWidth(clue.getLevel() + " clue");
		for (String line : lines)
		{
			width = Math.max(width, graphics.textWidth(line));
		}
		for (String line : answers)
		{
			width = Math.max(width, graphics.textWidth(line));
		}
		width += PANEL_PADDING * 2;

		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);
		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);

		// The game font's y is the bottom of the line, so the box's top padding is
		// turned into a line bottom; the text sits inside the box instead of above it.
		int lineY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringLeft(clue.getLevel() + " clue", x + PANEL_PADDING, lineY, TITLE_COLOR);
		for (String line : lines)
		{
			lineY += lineHeight;
			graphics.drawStringLeft(line, x + PANEL_PADDING, lineY, TEXT_COLOR);
		}
		for (String line : answers)
		{
			lineY += lineHeight;
			graphics.drawStringLeft(line, x + PANEL_PADDING, lineY, ANSWER_COLOR);
		}

		if (configManager.getConfig(ClueScrollConfig.class).displayHintArrows())
		{
			drawHintArrow(graphics);
		}
	}

	/** A triangle at the edge of the view pointing at the answer, with the distance. */
	private void drawHintArrow(OverlayGraphics graphics)
	{
		if (clue.getKind() == ClueData.Kind.EMOTE || (clue.getX() == 0 && clue.getY() == 0))
		{
			return;
		}
		// The player's tile, the same way the overlays here project positions.
		final int dx = clue.getX() - (PlayerList.self.xFine >> 7);
		final int dy = clue.getY() - (PlayerList.self.yFine >> 7);
		if (dx == 0 && dy == 0)
		{
			graphics.drawStringCentred("You are standing on it", Camera.viewportX + Camera.viewportWidth / 2,
				Camera.viewportY + 40, ANSWER_COLOR);
			return;
		}
		final int centreX = Camera.viewportX + Camera.viewportWidth / 2;
		final int centreY = Camera.viewportY + Camera.viewportHeight / 2;
		// Screen angles here run clockwise from north, which is up.
		final double angle = Math.atan2(dx, dy);
		final int radiusX = Camera.viewportWidth / 2 - 20;
		final int radiusY = Camera.viewportHeight / 2 - 20;
		final int tipX = centreX + (int) (Math.sin(angle) * radiusX);
		final int tipY = centreY - (int) (Math.cos(angle) * radiusY);
		final int size = 7;
		final int[] xs = {
			tipX + (int) (Math.sin(angle) * size),
			tipX + (int) (Math.sin(angle + 2.5) * size),
			tipX + (int) (Math.sin(angle - 2.5) * size)
		};
		final int[] ys = {
			tipY - (int) (Math.cos(angle) * size),
			tipY + (int) (Math.cos(angle + 2.5) * size),
			tipY + (int) (Math.cos(angle - 2.5) * size)
		};
		graphics.fillPolygon(xs, ys, TITLE_COLOR);
		final String distance = Math.round(Math.sqrt(dx * dx + dy * dy)) + " tiles";
		graphics.drawStringCentred(distance, tipX, tipY - 14, TEXT_COLOR);
	}

	/** Splits one line of clue text on the panel's width, at word boundaries. */
	private static List<String> wrap(OverlayGraphics graphics, String text)
	{
		final List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" "))
		{
			final String candidate = line.length() == 0 ? word : line + " " + word;
			if (line.length() > 0 && graphics.textWidth(candidate) > MAX_TEXT_WIDTH)
			{
				out.add(line.toString());
				line = new StringBuilder(word);
			}
			else
			{
				line = new StringBuilder(candidate);
			}
		}
		if (line.length() > 0)
		{
			out.add(line.toString());
		}
		return out;
	}

	private static String nameOf(int itemId)
	{
		final ObjType type = ObjTypeList.get(itemId);
		return type == null || type.name == null ? null : type.name.toString();
	}
}
