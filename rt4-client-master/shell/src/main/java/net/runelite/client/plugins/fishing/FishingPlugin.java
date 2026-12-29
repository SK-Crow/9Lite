/*
 * 9Lite fishing plugin (not RuneLite code).
 *
 * RuneLite's FishingSpotOverlay is the behavioural reference for the spots:
 * every NPC that is a fishing spot gets its tile outlined and, optionally, its
 * name above it, both in the configured overlay colour. RuneLite's
 * FishingOverlay is the reference for the session: a panel at the top left of
 * the game view with a green "Fishing" title, "Caught fish" and, once there are
 * more than two, "Fish/hr", with the session dropped after "Reset stats"
 * minutes without a catch.
 *
 * The count comes from the game's own "You catch ..." lines rather than from
 * the XP tracker (so the panel works with the XP tracker off), and the red
 * "NOT fishing" title reads the local player's animation against the fishing
 * animations in `SkillingAnimations` (from the server's own `FishingOption`).
 * "Only show current spot" is here too, driven by the spot the player last
 * clicked. The fish icon is the raw fish's own inventory sprite, built by
 * {@link FishingIcons}. The minnow timer and the trawler timer are still left
 * out: that content is OSRS.
 *
 * The spot table comes from this server's fishing data, not OSRS ids; see
 * {@link FishingSpots}.
 */
package net.runelite.client.plugins.fishing;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.NPC;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.PanelLayout;
import net.runelite.client.plugins.overlay.SkillingAnimations;
import net.runelite.client.ui.ColorScheme;
import rt4.Camera;
import rt4.NpcList;
import rt4.PlayerList;
import rt4.Sprite;

@PluginDescriptor(
	name = "Fishing",
	description = "Highlight fishing spots",
	configName = "fishing"
)
public final class FishingPlugin extends Plugin implements OverlayPainter {
	/** Prints every fishing NPC's id once, to check the table against a live world. */
	private static final boolean DEBUG = Boolean.getBoolean("9lite.debugFishing");

	/**
	 * How far above the spot the icon is drawn: ankle height, just above the
	 * water, instead of the 140 (shoulder height) the other overlays use.
	 */
	private static final int ICON_HEIGHT = 16;

	/** RuneLite draws the name 40 units above the icon. */
	private static final int NAME_HEIGHT = ICON_HEIGHT + 40;

	/** Nothing: RuneLite's spot marker is the outline only. */
	private static final Color NO_FILL = new Color(0, 0, 0, 0);

	/**
	 * RuneLite's own catch pattern. 2009scape prints "You catch a <fish>.",
	 * "You catch an <fish>.", "You catch some <fish>." and "You catch an
	 * enormous <fish>!" (FishingListener.kt / FishingPulse.kt).
	 */
	private static final Pattern CATCH_PATTERN = Pattern.compile("You catch (?:a|an|some) ");

	private static final Color TITLE_COLOR = Color.GREEN;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color PANEL_BACKGROUND = new Color(ColorScheme.DARKER_GRAY_COLOR.getRed(),
		ColorScheme.DARKER_GRAY_COLOR.getGreen(), ColorScheme.DARKER_GRAY_COLOR.getBlue(), 200);
	private static final int PANEL_MARGIN = 8;
	private static final int PANEL_PADDING = 5;

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final Set<Integer> debugged = new HashSet<>();
	private long lastDebugPrint;

	/** RuneLite's FishingSession, plus the counts its overlay reads elsewhere. */
	private long caughtStart;
	/** RuneLite's currentSpot: the spot the player last clicked on. */
	private FishingSpots.Spot currentSpot;

	private long lastFishCaught;
	private int caught;
	private int caughtPerHr;

	public FishingPlugin(ConfigManager configManager, OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
	}

	@Override
	public void startUp() {
		overlayLayer.addPainter(this);
	}

	@Override
	public void shutDown() {
		overlayLayer.removePainter(this);
		currentSpot = null;
	}

	@Override
	public void paint(OverlayGraphics graphics) {
		if (PlayerList.self == null) {
			return;
		}
		final FishingConfig config = configManager.getConfig(FishingConfig.class);
		paintSpots(graphics, config);
		paintSession(graphics, config);
	}

	private void paintSpots(OverlayGraphics graphics, FishingConfig config) {
		final Color color = config.overlayColor().darker();
		final boolean tiles = config.showSpotTiles();
		final boolean icons = config.showSpotIcons();
		final boolean names = config.showSpotNames();
		if (!tiles && !icons && !names && !DEBUG) {
			return;
		}

		// RuneLite's onlyCurrentSpot: once a spot has been clicked, every other
		// kind of spot is left undrawn until another kind is clicked or the plugin
		// restarts - the same rule its FishingSpotOverlay applies.
		final FishingSpots.Spot only = config.onlyCurrentSpot() ? currentSpot : null;

		for (int i = 0; i < NpcList.npcs.length; i++) {
			final rt4.Npc npc = NpcList.npcs[i];
			if (npc == null || npc.type == null) {
				continue;
			}
			final FishingSpots.Spot spot = FishingSpots.forId(npc.type.id);
			debug(npc, spot);
			if (spot == null || (only != null && spot != only)) {
				continue;
			}

			// The NPC stands inside its tile, so the marker is drawn from the tile
			// rather than from the entity, as the other tile markers are.
			if (tiles) {
				graphics.drawTile(npc.xFine >> 7, npc.yFine >> 7, color, 1, NO_FILL);
			}

			if (icons) {
				final Sprite icon = FishingIcons.get(spot.getFishItemId());
				if (icon != null && icon.innerWidth > 0 && icon.innerHeight > 0) {
					final int[] point = graphics.project(npc.xFine, npc.yFine, ICON_HEIGHT);
					if (point != null) {
						// The visible part of the sprite sits at its own offset inside
						// the buffer, so subtract it to centre the visible part.
						graphics.drawSprite(icon,
							point[0] - icon.innerWidth / 2 - icon.getXOffset(),
							point[1] - icon.innerHeight / 2 - icon.getYOffset());
					}
				}
			}

			if (names) {
				final int[] point = graphics.project(npc.xFine, npc.yFine, NAME_HEIGHT);
				if (point != null) {
					graphics.drawStringCentred(spot.getName(), point[0], point[1], color);
				}
			}
		}
	}

	/** RuneLite's FishingOverlay panel, drawn only while a session is running. */
	private void paintSession(OverlayGraphics graphics, FishingConfig config) {
		if (lastFishCaught == 0 || !config.showFishingStats()) {
			return;
		}

		// RuneLite's FishingOverlay: the title turns red with "NOT fishing" while
		// the local player is not in a fishing animation.
		final boolean fishing = SkillingAnimations.isFishing(PlayerList.self.seqId);
		final String title = fishing ? "Fishing" : "NOT fishing";
		final Color titleColour = fishing ? TITLE_COLOR : Color.RED;

		final List<String[]> lines = new ArrayList<>();
		lines.add(new String[]{"Caught fish:", Integer.toString(caught)});
		// RuneLite waits for three before showing the rate.
		if (caught > 2 && caughtPerHr > 0) {
			lines.add(new String[]{"Fish/hr:", Integer.toString(caughtPerHr)});
		}

		final int lineHeight = graphics.textHeight() + 2;
		int width = graphics.textWidth(title);
		for (String[] line : lines) {
			width = Math.max(width, graphics.textWidth(line[0]) + graphics.textWidth(line[1]) + 12);
		}
		width += PANEL_PADDING * 2;
		final int height = PANEL_PADDING * 2 + lineHeight * (1 + lines.size());
		final int x = Camera.viewportX + PANEL_MARGIN;
		final int y = Camera.viewportY + PANEL_MARGIN + PanelLayout.place(height);

		graphics.fillRect(x, y, width, height, PANEL_BACKGROUND);
		graphics.drawRect(x, y, width, height, ColorScheme.MEDIUM_GRAY_COLOR);
		// lineBottom, not y + PANEL_PADDING: the game font's y is the bottom of the
		// line, so the box's top padding has to be turned into a line bottom or the
		// text rides a line high and spills out over the top of the panel.
		final int titleY = graphics.lineBottom(y + PANEL_PADDING);
		graphics.drawStringCentred(title, x + width / 2, titleY, titleColour);
		int lineY = titleY + lineHeight;
		for (String[] line : lines) {
			graphics.drawStringLeft(line[0], x + PANEL_PADDING, lineY, TEXT_COLOR);
			graphics.drawStringLeft(line[1], x + width - PANEL_PADDING - graphics.textWidth(line[1]), lineY, TEXT_COLOR);
			lineY += lineHeight;
		}
	}

	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final NPC npc = event.getMenuEntry().getNpc();
		if (npc == null) {
			return;
		}
		final FishingSpots.Spot spot = FishingSpots.forId(npc.getId());
		if (spot != null) {
			currentSpot = spot;
		}
	}

	@Subscribe
	private void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.SPAM && type != ChatMessageType.GAMEMESSAGE
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = event.getMessage();
		if (message == null || !CATCH_PATTERN.matcher(message).find()) {
			return;
		}

		final long now = System.currentTimeMillis();
		if (lastFishCaught == 0) {
			caughtStart = now;
			caught = 0;
			caughtPerHr = 0;
		}
		lastFishCaught = now;
		caught++;
		final long elapsed = now - caughtStart;
		if (caught > 2 && elapsed > 0) {
			caughtPerHr = (int) ((double) caught * 3_600_000.0 / elapsed);
		}
	}

	@Subscribe
	private void onGameTick(GameTick event) {
		if (lastFishCaught == 0) {
			return;
		}
		final long timeout = configManager.getConfig(FishingConfig.class).statTimeout() * 60_000L;
		if (System.currentTimeMillis() - lastFishCaught >= timeout) {
			lastFishCaught = 0;
		}
	}

	/**
	 * With {@code -D9lite.debugFishing=true}, prints the id of every NPC whose
	 * name mentions fishing, whether the table knows it, and every id the table
	 * matched that no NPC used. This is how the server-derived ids are checked
	 * against a running world.
	 */
	private void debug(rt4.Npc npc, FishingSpots.Spot spot) {
		if (!DEBUG) {
			return;
		}
		final String name = npc.type.name == null ? "" : npc.type.name.toString();
		if (spot == null && !name.toLowerCase().contains("fish")) {
			return;
		}
		if (!debugged.add(npc.type.id)) {
			return;
		}
		final long now = System.currentTimeMillis();
		if (now - lastDebugPrint < 500) {
			return;
		}
		lastDebugPrint = now;
		System.out.println("fishing-debug npc " + npc.type.id + " \"" + name + "\" "
			+ (spot == null ? "not in the spot table" : "spot: " + spot.getName()));
	}
}
