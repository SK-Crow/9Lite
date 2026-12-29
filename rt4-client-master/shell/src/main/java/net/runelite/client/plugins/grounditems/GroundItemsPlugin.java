/*
 * Copyright (c) 2017, Aria <aria@ar1as.space>
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.plugins.grounditems;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.TrayIcon;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.SwingUtilities;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.Value;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Notification;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.item.ItemPrices;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.grounditems.config.HighlightTier;
import net.runelite.client.plugins.grounditems.config.ItemHighlightMode;
import net.runelite.client.plugins.grounditems.config.MenuHighlightMode;
import net.runelite.client.plugins.grounditems.config.OwnershipFilterMode;
import net.runelite.client.plugins.overlay.OverlayGraphics;
import net.runelite.client.plugins.overlay.OverlayLayer;
import net.runelite.client.plugins.overlay.OverlayPainter;
import net.runelite.client.plugins.overlay.SceneObjectPainter;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.Text;
import plugin.api.API;
import rt4.JagString;
import rt4.LinkedList;
import rt4.MiniMenu;
import rt4.Node;
import rt4.ObjStack;
import rt4.ObjStackNode;
import rt4.ObjType;
import rt4.ObjTypeList;
import rt4.Player;
import rt4.PlayerList;
import rt4.SceneGraph;

/**
 * RuneLite's ground items plugin, rebuilt on the RT4 client.
 *
 * <p>The behaviour, the settings and their defaults follow RuneLite's plugin.
 * Where 2009scape's client has no equivalent data, the port says so in place:
 * the cache carries one value per item, its shop value, so the high-alchemy
 * value is derived from it (60%, as 2009scape derives it) and the market price
 * comes from a table shipped inside the jar, the ground item protocol carries no
 * ownership or despawn time, and the shell has no OS
 * notification surface. Everything else - the highlighted and hidden lists with
 * quantities and wildcards, the price tiers and their colours, hiding under a
 * value, tile highlighting, menu recolouring, quantities and collapsing, the ALT
 * hotkey with its hide and highlight boxes, and lootbeams - is here.</p>
 */
@PluginDescriptor(
	name = "Ground Items",
	description = "Highlight ground items and/or show price information",
	configName = "grounditems",
	tags = {"grand", "exchange", "high", "alchemy", "prices", "highlight", "overlay", "lootbeam"}
)
public final class GroundItemsPlugin extends Plugin implements OverlayPainter, SceneObjectPainter
{
	private static final String HIGHLIGHT_COLOR_PREFIX = "highlight_";
	/** Ground items fit in a 104x104 scene, so a scene position packs into 7 bits each. */
	private static final int SCENE_GRID = 128;
	/** The client's loaded scene is 104 tiles square, indexed from its own corner. */
	private static final int SCENE_SIZE = 104;
	/** Coins: worth face value, never priced from the item table. */
	static final int COINS = 995;

	@Value
	static class PriceHighlight
	{
		private final int price;
		private final Color color;
	}

	@Getter(AccessLevel.PACKAGE)
	@Setter(AccessLevel.PACKAGE)
	private Map.Entry<Rectangle, GroundItem> textBoxBounds;

	@Getter(AccessLevel.PACKAGE)
	@Setter(AccessLevel.PACKAGE)
	private Map.Entry<Rectangle, GroundItem> hiddenBoxBounds;

	@Getter(AccessLevel.PACKAGE)
	@Setter(AccessLevel.PACKAGE)
	private Map.Entry<Rectangle, GroundItem> highlightBoxBounds;

	@Getter(AccessLevel.PACKAGE)
	@Setter(AccessLevel.PACKAGE)
	private boolean hotKeyPressed;

	@Getter(AccessLevel.PACKAGE)
	@Setter(AccessLevel.PACKAGE)
	private boolean hideAll;

	private ItemList highlightedItems = new ItemList(Collections.emptyList());
	private ItemList hiddenItems = new ItemList(Collections.emptyList());

	private final ConfigManager configManager;
	private final OverlayLayer overlayLayer;
	private final EventBus eventBus;
	private final GroundItemsOverlay overlay;
	private final GroundItemsConfig config;

	/** Ground items by scene tile, then by item id, as RuneLite's table is. */
	private final Map<Integer, Map<Integer, GroundItem>> collectedGroundItems = new LinkedHashMap<>();
	/** The scene origin the collected items are keyed against (see syncScene). */
	private int sceneOriginX = Integer.MIN_VALUE;

	/**
	 * When the last region load started. Items the client is handed while a
	 * region loads were already on the ground before the player saw them, so
	 * their spawn time is unknown and no despawn timer can be drawn for them;
	 * spawns arriving a moment after the load are real ones.
	 */
	private long regionLoadedAt = Long.MIN_VALUE;
	private int sceneOriginY = Integer.MIN_VALUE;
	private List<PriceHighlight> priceChecks = Collections.emptyList();
	private final Map<Integer, Lootbeam> lootbeams = new HashMap<>();
	/** Menu entries hidden by deprioritizeHiddenItems, as menu indices. */
	private final Set<Integer> deprioritizedMenus = new HashSet<>();

	private boolean altWasDown;
	private Instant lastHotkeyPress;
	private boolean mouseRegistered;
	/** Last item count reported by -D9lite.debugGround, so it only prints changes. */
	private int lastReportedItems = -1;
	/** Paint calls, to repeat the -D9lite.debugGround line every few hundred frames. */
	private int paints;

	private final MouseAdapter mouseAdapter = new MouseAdapter()
	{
		@Override
		public void mousePressed(MouseEvent e)
		{
			onMousePressed(e);
		}
	};

	public GroundItemsPlugin(ConfigManager configManager, OverlayLayer overlayLayer, EventBus eventBus)
	{
		this.configManager = configManager;
		this.overlayLayer = overlayLayer;
		this.eventBus = eventBus;
		this.config = configManager.getConfig(GroundItemsConfig.class);
		this.overlay = new GroundItemsOverlay(this, config);
	}

	@Override
	public void startUp()
	{
		if (Boolean.getBoolean("9lite.debugGround"))
		{
			System.out.println("GroundItems: started");
		}
		overlayLayer.addPainter(this);
		if (Boolean.getBoolean("9lite.debugGround"))
		{
			System.out.println("GroundItems: painter added");
		}
		if (!mouseRegistered)
		{
			mouseRegistered = true;
			API.AddMouseListener(mouseAdapter);
		}
		reset();
	}

	@Override
	public void shutDown()
	{
		if (Boolean.getBoolean("9lite.debugGround"))
		{
			System.out.println("GroundItems: shut down (painter removed)");
		}
		overlayLayer.removePainter(this);
		collectedGroundItems.clear();
		lootbeams.clear();
	}

	/** Painted by the overlay layer, between the scene and the interface. */
	@Override
	public void paint(OverlayGraphics graphics)
	{
		updateHotkey();
		syncScene();
		cullMissingGroundItems();
		if (Boolean.getBoolean("9lite.debugGround"))
		{
			final int drawn = items().size();
			if (drawn != lastReportedItems || paints++ % 300 == 0)
			{
				lastReportedItems = drawn;
				int projected = 0;
				String onScreen = "none";
				String first = "none";
				for (GroundItem item : items())
				{
					if ("none".equals(first))
					{
						first = "first " + item.getName() + " scene " + item.getSceneX() + "," + item.getSceneY()
							+ " plane " + item.getPlane();
					}
					final int[] point = graphics.projectTile(item.getSceneX(), item.getSceneY(),
						GroundItemsPlugin.itemLayerHeight(item.getPlane(), item.getSceneX(), item.getSceneY()));
					if (point != null)
					{
						projected++;
						onScreen = item.getName() + " scene " + item.getSceneX() + "," + item.getSceneY()
							+ " -> " + point[0] + "," + point[1];
					}
				}
				// With nothing on screen there is no projected sample to show, and the
				// question this probe exists to answer is whether the labels fail to
				// project or the items are simply out of view. The first item's tile is
				// printed so the two can be told apart.
				final String sample = projected + " of " + drawn + " project, e.g. " + onScreen + "; " + first;
				System.out.println("GroundItems: items=" + drawn + " tiles=" + collectedGroundItems.size()
					+ " viewport " + rt4.Camera.viewportX + "," + rt4.Camera.viewportY + " "
					+ rt4.Camera.viewportWidth + "x" + rt4.Camera.viewportHeight + " first " + sample);
			}
		}
		overlay.render(graphics);
	}

	/**
	 * Adds the lootbeams to the scene as real models, before the client draws it.
	 * RuneLite spawns a beam object with an animation; this is its RT4
	 * counterpart, re-added every frame because the scene's temporary objects are
	 * cleared each cycle.
	 */
	@Override
	public void addSceneObjects()
	{
		syncScene();
		cullMissingGroundItems();
		overlay.addSceneObjects();
	}

	Map<Integer, Map<Integer, GroundItem>> getCollectedGroundItems()
	{
		return collectedGroundItems;
	}

	Collection<GroundItem> items()
	{
		final List<GroundItem> items = new ArrayList<>();
		for (Map<Integer, GroundItem> tile : collectedGroundItems.values())
		{
			items.addAll(tile.values());
		}
		return items;
	}

	/**
	 * Keeps the collected items aligned with the loaded scene.
	 *
	 * <p>A scene position is relative to the map region the client has loaded, and
	 * when a new region loads the client moves every ground item by the origin
	 * delta and drops the ones that fall outside the scene
	 * ({@code LoginManager.loadRegion}). It does that silently: a moved item sends
	 * no spawn or despawn event. The plugin's own copies have to move the same
	 * way, or a beer dropped in Lumbridge is drawn over Varrock - the same scene
	 * square, a different place in the world.</p>
	 */
	private void syncScene()
	{
		final int originX = rt4.Camera.originX;
		final int originY = rt4.Camera.originY;
		if (originX == sceneOriginX && originY == sceneOriginY)
		{
			return;
		}

		final boolean firstScene = sceneOriginX == Integer.MIN_VALUE;
		final int deltaX = firstScene ? 0 : originX - sceneOriginX;
		final int deltaY = firstScene ? 0 : originY - sceneOriginY;
		sceneOriginX = originX;
		sceneOriginY = originY;
		regionLoadedAt = System.currentTimeMillis();

		if (deltaX == 0 && deltaY == 0)
		{
			return;
		}

		// The client copies old[x + delta] to new[x], so a stored scene position
		// moves by minus the origin delta.
		shiftCollectedItems(-deltaX, -deltaY);

		// Beams are keyed by tile, so rebuild them from the moved items.
		lootbeams.clear();
		handleLootbeams();
	}

	/** Moves every collected item with the scene, dropping the ones that leave it. */
	private void shiftCollectedItems(int shiftX, int shiftY)
	{
		if (shiftX == 0 && shiftY == 0)
		{
			return;
		}

		final Map<Integer, Map<Integer, GroundItem>> moved = new LinkedHashMap<>();
		for (Map<Integer, GroundItem> tile : collectedGroundItems.values())
		{
			for (GroundItem item : tile.values())
			{
				final int sceneX = item.getSceneX() + shiftX;
				final int sceneY = item.getSceneY() + shiftY;
				if (sceneX < 0 || sceneX >= SCENE_SIZE || sceneY < 0 || sceneY >= SCENE_SIZE)
				{
					continue;
				}

				item.setSceneX(sceneX);
				item.setSceneY(sceneY);
				moved.computeIfAbsent(tileKey(item.getPlane(), sceneX, sceneY), key -> new LinkedHashMap<>())
					.put(item.getId(), item);
			}
		}

		collectedGroundItems.clear();
		collectedGroundItems.putAll(moved);
	}

	/**
	 * Drops collected items the client no longer has on the ground.
	 *
	 * <p>The client clears whole chunks of ground items when they unload without
	 * sending a despawn for each one, so the plugin's map can hold items that are
	 * not there any more. An entry only stays when its tile still carries that
	 * item id, which is also what keeps a label from being drawn for an item the
	 * player cannot see or pick up.</p>
	 */
	private void cullMissingGroundItems()
	{
		boolean changed = false;
		for (Iterator<Map.Entry<Integer, Map<Integer, GroundItem>>> tiles = collectedGroundItems.entrySet().iterator();
			tiles.hasNext(); )
		{
			final Map<Integer, GroundItem> tile = tiles.next().getValue();
			for (Iterator<GroundItem> items = tile.values().iterator(); items.hasNext(); )
			{
				final GroundItem item = items.next();
				final int onGround = groundQuantity(item);
				if (onGround <= 0)
				{
					items.remove();
					changed = true;
				}
				else if (onGround != item.getQuantity())
				{
					// Step 936: keep the label on the count the ground really holds.
					// Event deltas can land on a later pile; the node list is the truth.
					item.setQuantity(onGround);
					item.reset();
				}
			}

			if (tile.isEmpty())
			{
				tiles.remove();
				changed = true;
			}
		}

		if (changed)
		{
			lootbeams.keySet().retainAll(collectedGroundItems.keySet());
		}
	}

	/** How many of this item the client holds on its tile, from the tile's node list. */
	private static int groundQuantity(GroundItem item)
	{
		final int plane = item.getPlane();
		final int sceneX = item.getSceneX();
		final int sceneY = item.getSceneY();
		if (plane < 0 || plane >= SceneGraph.objStacks.length
			|| sceneX < 0 || sceneX >= SCENE_SIZE || sceneY < 0 || sceneY >= SCENE_SIZE)
		{
			return 0;
		}

		final LinkedList stack = SceneGraph.objStacks[plane][sceneX][sceneY];
		if (stack == null)
		{
			return 0;
		}

		int total = 0;
		for (Node node = stack.head(); node != null; node = stack.next())
		{
			if (node instanceof ObjStackNode)
			{
				final ObjStack obj = ((ObjStackNode) node).value;
				if ((obj.type & 0x7FFF) == (item.getId() & 0x7FFF))
				{
					total += obj.amount;
				}
			}
		}
		return total;
	}

	/* ------------------------------------------------------------------ *
	 * Ground item collection
	 * ------------------------------------------------------------------ */

	@Subscribe
	public void onItemSpawned(ItemSpawned itemSpawned)
	{
		syncScene();
		final int plane = itemSpawned.getTile().getPlane();
		final int sceneX = itemSpawned.getTile().getSceneLocation().getX();
		final int sceneY = itemSpawned.getTile().getSceneLocation().getY();
		final int itemId = itemSpawned.getItem().getId();
		final int quantity = itemSpawned.getItem().getQuantity();
		if (Boolean.getBoolean("9lite.debugGroundItems"))
		{
			System.out.println("ground-items: spawn " + itemId + " x" + quantity + " at (" + sceneX + "," + sceneY + ")");
		}

		// A stack that was already on the ground has no known age, so its timer
		// cannot be drawn. The debug flag treats every spawn as a live one, which
		// is how the countdown is checked in game without waiting for a drop.
		final boolean live = System.currentTimeMillis() - regionLoadedAt > 2000L
			|| Boolean.getBoolean("9lite.debugGroundItemTimersAll");
		final GroundItem groundItem = buildGroundItem(plane, sceneX, sceneY, itemId, quantity, live);
		if (groundItem == null)
		{
			return;
		}

		final Map<Integer, GroundItem> tile = collectedGroundItems
			.computeIfAbsent(tileKey(plane, sceneX, sceneY), k -> new LinkedHashMap<>());
		final GroundItem existing = tile.get(itemId);
		if (existing != null)
		{
			existing.setQuantity(existing.getQuantity() + groundItem.getQuantity());
			// The spawn time remains set at the oldest spawn
			existing.reset();
		}
		else
		{
			tile.put(itemId, groundItem);
		}

		if (shouldDisplayItem(config.ownershipFilterMode(), groundItem.getOwnership()))
		{
			notifyHighlightedItem(groundItem);
		}

		handleLootbeam(plane, sceneX, sceneY);
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned itemDespawned)
	{
		syncScene();
		final int plane = itemDespawned.getTile().getPlane();
		final int sceneX = itemDespawned.getTile().getSceneLocation().getX();
		final int sceneY = itemDespawned.getTile().getSceneLocation().getY();
		final int itemId = itemDespawned.getItem().getId();
		final int quantity = itemDespawned.getItem().getQuantity();

		final int key = tileKey(plane, sceneX, sceneY);
		final Map<Integer, GroundItem> tile = collectedGroundItems.get(key);
		if (tile == null)
		{
			return;
		}

		final GroundItem groundItem = tile.get(itemId);
		if (groundItem == null)
		{
			return;
		}

		if (groundItem.getQuantity() <= quantity)
		{
			tile.remove(itemId);
			if (tile.isEmpty())
			{
				collectedGroundItems.remove(key);
			}
		}
		else
		{
			groundItem.setQuantity(groundItem.getQuantity() - quantity);
			// When picking up an item when multiple stacks appear on the ground,
			// it is not known which item is picked up, so we invalidate the spawn
			// time
			groundItem.setSpawnTime(null);
			groundItem.reset();
		}

		handleLootbeam(plane, sceneX, sceneY);
	}

	private GroundItem buildGroundItem(int plane, int sceneX, int sceneY, int itemId, int quantity, boolean live)
	{
		final ObjType type = ObjTypeList.get(itemId);
		if (type == null || type.name == null)
		{
			return null;
		}

		// `ItemPrices` owns the noted-item rule and the alchemy rule, so the loot
		// logger prices items exactly the same way.
		final int realItemId = ItemPrices.canonicalItemId(itemId);

		final GroundItem groundItem = GroundItem.builder()
			.id(itemId)
			.itemId(realItemId)
			.name(type.name.toString())
			.quantity(quantity)
			.plane(plane)
			.sceneX(sceneX)
			.sceneY(sceneY)
			// Market price when the shipped table knows the item, else 0; the
			// alchemy value is derived from the cached shop value (60%, rounded).
			.haPrice(ItemPrices.highAlchemy(realItemId))
			.gePrice(ItemPrices.price(realItemId))
			.tradeable(type.stockMarket)
			// The client is only sent items it can pick up, and 2009scape's ground
			// item protocol has no per-player ownership, so every item counts as the
			// player's own.
			.ownership(net.runelite.api.TileItem.OWNERSHIP_SELF)
			// Null when the stack was already there: an unknown age cannot be
			// counted down, and RuneLite nulls this for the same reason.
			.spawnTime(live ? Instant.now() : null)
			.stackable(type.stackable == 1)
			.build();

		return groundItem;
	}



	private void reset()
	{
		highlightedItems = new ItemList(Text.fromCSV(config.getHighlightItems()));
		hiddenItems = new ItemList(Text.fromCSV(config.getHiddenItems()));

		// Cache colors
		final List<PriceHighlight> checks = new ArrayList<>(4);

		if (config.insaneValuePrice() > 0)
		{
			checks.add(new PriceHighlight(config.insaneValuePrice(), config.insaneValueColor()));
		}
		if (config.highValuePrice() > 0)
		{
			checks.add(new PriceHighlight(config.highValuePrice(), config.highValueColor()));
		}
		if (config.mediumValuePrice() > 0)
		{
			checks.add(new PriceHighlight(config.mediumValuePrice(), config.mediumValueColor()));
		}
		if (config.lowValuePrice() > 0)
		{
			checks.add(new PriceHighlight(config.lowValuePrice(), config.lowValueColor()));
		}
		priceChecks = Collections.unmodifiableList(checks);

		for (GroundItem item : items())
		{
			item.reset();
		}
		handleLootbeams();
	}

	/* ------------------------------------------------------------------ *
	 * Colours and lists
	 * ------------------------------------------------------------------ */

	void updateItemColor(GroundItem item)
	{
		if (item == null || item.color != null)
		{
			return;
		}

		final Color highlighted = getHighlighted(item);
		final boolean hidden = isHidden(item);

		item.highlighted = highlighted != null;
		item.hidden = hidden;
		item.color = getItemColor(highlighted, hidden);
	}

	private Color getHighlighted(GroundItem groundItem)
	{
		final Color itemColor = getItemColor(groundItem.getItemId());

		final int hiddenOrHighlighted = isHiddenOrHighlighted(groundItem);
		if (hiddenOrHighlighted == HIGHLIGHTED)
		{
			return itemColor != null ? itemColor : config.highlightedColor();
		}

		// Explicit hide takes priority over implicit highlight
		if (hiddenOrHighlighted == HIDDEN)
		{
			return null;
		}

		// item highlight colors take priority over price thresholds
		if (itemColor != null)
		{
			return itemColor;
		}

		final long price = getValueByMode(groundItem.getGePrice(), groundItem.getHaPrice());
		for (PriceHighlight highlight : priceChecks)
		{
			if (price > highlight.getPrice())
			{
				return highlight.getColor();
			}
		}

		return null;
	}

	private boolean isHidden(GroundItem groundItem)
	{
		// Coins stay visible whatever the lists say: the amount of money on the
		// floor is what a player wants from the overlay, and a saved hidden list
		// that carried "Coins" used to make it disappear.
		if (groundItem.getId() == COINS)
		{
			return false;
		}

		final int hiddenOrHighlighted = isHiddenOrHighlighted(groundItem);
		final boolean canBeHidden = groundItem.getGePrice() > 0 || groundItem.isTradeable() || !config.dontHideUntradeables();
		final boolean underGe = groundItem.getGePrice() < config.getHideUnderValue();
		final boolean underHa = groundItem.getHaPrice() < config.getHideUnderValue();

		// Explicit highlight takes priority over implicit hide
		return hiddenOrHighlighted == HIDDEN || (hiddenOrHighlighted != HIGHLIGHTED && canBeHidden && underGe && underHa);
	}

	private static final int NONE = 0;
	private static final int HIGHLIGHTED = 1;
	private static final int HIDDEN = 2;

	private int isHiddenOrHighlighted(GroundItem item)
	{
		int hl = highlightedItems.matches(item);
		if (hl == ItemList.EXACT)
		{
			return HIGHLIGHTED;
		}

		int hi = hiddenItems.matches(item);
		if (hi == ItemList.EXACT)
		{
			return HIDDEN;
		}

		if (hl == ItemList.WILDCARD)
		{
			return HIGHLIGHTED;
		}
		if (hi == ItemList.WILDCARD)
		{
			return HIDDEN;
		}

		return NONE;
	}

	private Color getItemColor(Color highlighted, boolean hidden)
	{
		if (highlighted != null)
		{
			return highlighted;
		}

		if (hidden)
		{
			return config.hiddenColor();
		}

		return config.defaultColor();
	}

	Color getItemColor(int itemId)
	{
		return configManager.getConfiguration(GroundItemsConfig.GROUP, HIGHLIGHT_COLOR_PREFIX + itemId, Color.class);
	}

	void setItemColor(int itemId, Color color)
	{
		configManager.setConfiguration(GroundItemsConfig.GROUP, HIGHLIGHT_COLOR_PREFIX + itemId, color);
		reset();
	}

	void unsetItemColor(int itemId)
	{
		configManager.unsetConfiguration(GroundItemsConfig.GROUP, HIGHLIGHT_COLOR_PREFIX + itemId);
		reset();
	}

	/**
	 * Adds an item to a list, or removes it: RuneLite's ALT click on a name, a
	 * hidden box or a highlight box.
	 */
	void updateList(String item, boolean hiddenList)
	{
		final List<String> hiddenItemSet = new ArrayList<>(Text.fromCSV(config.getHiddenItems()));
		final List<String> highlightedItemSet = new ArrayList<>(Text.fromCSV(config.getHighlightItems()));

		if (hiddenList)
		{
			highlightedItemSet.removeIf(item::equalsIgnoreCase);
		}
		else
		{
			hiddenItemSet.removeIf(item::equalsIgnoreCase);
		}

		final List<String> items = hiddenList ? hiddenItemSet : highlightedItemSet;
		if (!items.removeIf(item::equalsIgnoreCase))
		{
			items.add(item);
		}

		configManager.setConfiguration(GroundItemsConfig.GROUP, "hiddenItems", Text.toCSV(hiddenItemSet));
		configManager.setConfiguration(GroundItemsConfig.GROUP, "highlightedItems", Text.toCSV(highlightedItemSet));
	}

	private long getValueByMode(long gePrice, int haPrice)
	{
		switch (config.valueCalculationMode())
		{
			case GE:
				return gePrice;
			case HA:
				return haPrice;
			default: // Highest
				return Math.max(gePrice, haPrice);
		}
	}

	boolean shouldDisplayItem(OwnershipFilterMode filterMode, int ownership)
	{
		switch (filterMode)
		{
			case DROPS:
				return ownership == net.runelite.api.TileItem.OWNERSHIP_SELF
					|| ownership == net.runelite.api.TileItem.OWNERSHIP_GROUP;
			default:
				return true;
		}
	}

	/* ------------------------------------------------------------------ *
	 * Hotkey (ALT by default)
	 * ------------------------------------------------------------------ */

	/**
	 * RuneLite gets this from key press and release events. The 9Lite client does
	 * not route key events to the shell, so the bound keys are polled once per
	 * frame; a press edge still drives the double-tap hide-all.
	 */
	private void updateHotkey()
	{
		final Keybind bind = config.hotkey();
		final boolean down = bind != null && keybindDown(bind);

		if (down && !altWasDown)
		{
			if (hideAll)
			{
				hideAll = false;
				hotKeyPressed = true;
				lastHotkeyPress = null;
			}
			else if (lastHotkeyPress != null && !hotKeyPressed && config.doubleTapDelay() > 0
				&& Duration.between(lastHotkeyPress, Instant.now()).compareTo(Duration.ofMillis(config.doubleTapDelay())) < 0)
			{
				hideAll = true;
				lastHotkeyPress = null;
			}
			else
			{
				hotKeyPressed = true;
				lastHotkeyPress = Instant.now();
			}
		}
		else if (!down && altWasDown)
		{
			hotKeyPressed = false;
			textBoxBounds = null;
			hiddenBoxBounds = null;
			highlightBoxBounds = null;
		}

		altWasDown = down;
	}

	private static boolean keybindDown(Keybind bind)
	{
		final int modifiers = bind.getModifiers();
		if ((modifiers & InputEvent.ALT_DOWN_MASK) != 0 && !API.IsKeyPressed(KeyEvent.VK_ALT))
		{
			return false;
		}
		if ((modifiers & InputEvent.CTRL_DOWN_MASK) != 0 && !API.IsKeyPressed(KeyEvent.VK_CONTROL))
		{
			return false;
		}
		if ((modifiers & InputEvent.SHIFT_DOWN_MASK) != 0 && !API.IsKeyPressed(KeyEvent.VK_SHIFT))
		{
			return false;
		}
		if ((modifiers & InputEvent.META_DOWN_MASK) != 0 && !API.IsKeyPressed(KeyEvent.VK_META))
		{
			return false;
		}

		final int keyCode = bind.getKeyCode();
		return keyCode == KeyEvent.VK_UNDEFINED || API.IsKeyPressed(keyCode);
	}

	private void onMousePressed(MouseEvent e)
	{
		if (!hotKeyPressed)
		{
			return;
		}

		final java.awt.Point mousePos = e.getPoint();

		if (SwingUtilities.isLeftMouseButton(e))
		{
			if (hiddenBoxBounds != null && hiddenBoxBounds.getKey().contains(mousePos))
			{
				updateList(hiddenBoxBounds.getValue().getName(), true);
				return;
			}
			if (highlightBoxBounds != null && highlightBoxBounds.getKey().contains(mousePos))
			{
				updateList(highlightBoxBounds.getValue().getName(), false);
				return;
			}
			if (textBoxBounds != null && textBoxBounds.getKey().contains(mousePos))
			{
				updateList(textBoxBounds.getValue().getName(), false);
			}
		}
		else if (SwingUtilities.isRightMouseButton(e) && textBoxBounds != null
			&& textBoxBounds.getKey().contains(mousePos))
		{
			updateList(textBoxBounds.getValue().getName(), true);
		}
	}

	/* ------------------------------------------------------------------ *
	 * Menu
	 * ------------------------------------------------------------------ */

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		final MenuAction type = MenuAction.of(event.getType());
		if (type == MenuAction.GROUND_ITEM_FIRST_OPTION || type == MenuAction.GROUND_ITEM_SECOND_OPTION
			|| type == MenuAction.GROUND_ITEM_THIRD_OPTION || type == MenuAction.GROUND_ITEM_FOURTH_OPTION
			|| type == MenuAction.GROUND_ITEM_FIFTH_OPTION || type == MenuAction.WIDGET_TARGET_ON_GROUND_ITEM)
		{
			final GroundItem groundItem = findGroundItem(event.getIdentifier());
			if (groundItem == null)
			{
				return;
			}

			updateItemColor(groundItem);

			final int quantity = groundItem.getQuantity();
			final boolean canBeRecolored = groundItem.highlighted
				|| (groundItem.hidden && config.recolorMenuHiddenItems());

			final MenuEntry entry = event.getMenuEntry();
			if ((config.itemHighlightMode() == ItemHighlightMode.MENU || config.itemHighlightMode() == ItemHighlightMode.BOTH)
				&& canBeRecolored && !groundItem.color.equals(config.defaultColor()))
			{
				final MenuHighlightMode mode = config.menuHighlightMode();

				if (mode == MenuHighlightMode.BOTH || mode == MenuHighlightMode.OPTION)
				{
					entry.setOption(ColorUtil.prependColorTag(entry.getOption(), groundItem.color));
				}

				if (mode == MenuHighlightMode.BOTH || mode == MenuHighlightMode.NAME)
				{
					// <col=ff9040>Logs
					// <col=00ff00>Telekinetic Grab</col><col=ffffff> -> <col=ff9040>Logs
					final String target = entry.getTarget();
					final int i = target.lastIndexOf('>');
					if (i > 11)
					{
						entry.setTarget(target.substring(0, i - 11) + ColorUtil.colorTag(groundItem.color)
							+ target.substring(i + 1));
					}
				}
			}

			if (config.showMenuItemQuantities() && groundItem.isStackable() && quantity > 1)
			{
				entry.setTarget(entry.getTarget() + " (" + quantity + ")");
			}

			if (groundItem.hidden && !groundItem.highlighted && config.deprioritizeHiddenItems())
			{
				entry.setDeprioritized(true);
				deprioritizedMenus.add(indexOf(entry));
			}
		}
	}

	private static int indexOf(MenuEntry entry)
	{
		return entry instanceof net.runelite.client.rt4.Rt4MenuEntry
			? ((net.runelite.client.rt4.Rt4MenuEntry) entry).getIndex() : -1;
	}

	/**
	 * RuneLite collapses and deprioritizes on ClientTick, before the menu is
	 * drawn. The RT4 client rebuilds its menu every cycle, so the same work runs
	 * on {@link PostMenuSort}, right after the client has sorted its entries and
	 * before it draws them.
	 */
	@Subscribe
	public void onPostMenuSort(PostMenuSort event)
	{
		if (!deprioritizedMenus.isEmpty())
		{
			deprioritize();
			deprioritizedMenus.clear();
		}

		if (config.collapseEntries())
		{
			collapse();
		}
	}

	/** Moves the entries the plugin marked to the bottom of the menu, keeping order. */
	private void deprioritize()
	{
		final int size = MiniMenu.size;
		final int[] order = new int[size];
		int tail = 0;
		for (int i = 0; i < size; i++)
		{
			if (deprioritizedMenus.contains(i))
			{
				order[tail++] = i;
			}
		}
		final int deprioritized = tail;
		for (int i = 0; i < size; i++)
		{
			if (!deprioritizedMenus.contains(i))
			{
				order[tail++] = i;
			}
		}
		if (deprioritized == 0 || deprioritized == size)
		{
			return;
		}

		final JagString[] ops = new JagString[size];
		final JagString[] bases = new JagString[size];
		final short[] actions = new short[size];
		final int[] cursors = new int[size];
		final long[] keys = new long[size];
		final int[] args1 = new int[size];
		final int[] args2 = new int[size];
		for (int i = 0; i < size; i++)
		{
			final int from = order[i];
			ops[i] = MiniMenu.ops[from];
			bases[i] = MiniMenu.opBases[from];
			actions[i] = MiniMenu.actions[from];
			cursors[i] = MiniMenu.cursors[from];
			keys[i] = MiniMenu.keys[from];
			args1[i] = MiniMenu.intArgs1[from];
			args2[i] = MiniMenu.intArgs2[from];
		}
		for (int i = 0; i < size; i++)
		{
			MiniMenu.ops[i] = ops[i];
			MiniMenu.opBases[i] = bases[i];
			MiniMenu.actions[i] = actions[i];
			MiniMenu.cursors[i] = cursors[i];
			MiniMenu.keys[i] = keys[i];
			MiniMenu.intArgs1[i] = args1[i];
			MiniMenu.intArgs2[i] = args2[i];
		}
	}

	/**
	 * Collapses equal ground item entries into one, with the count appended, as
	 * RuneLite's "Collapse ground item menu" does.
	 */
	private void collapse()
	{
		final int size = MiniMenu.size;
		if (size < 2)
		{
			return;
		}

		final Map<String, Integer> counts = new LinkedHashMap<>();
		final List<Integer> kept = new ArrayList<>(size);
		final List<Integer> removed = new ArrayList<>();

		for (int i = 0; i < size; i++)
		{
			if (!isGroundItemMenu(i))
			{
				kept.add(i);
				continue;
			}
			final String key = text(MiniMenu.ops[i]) + '\u0000' + text(MiniMenu.opBases[i]);
			final Integer first = counts.get(key);
			if (first == null)
			{
				counts.put(key, i);
				kept.add(i);
			}
			else
			{
				counts.put(key, first + 0);
				removed.add(first);
			}
		}

		if (removed.isEmpty())
		{
			return;
		}

		// Count how many times each kept entry appeared.
		final Map<Integer, Integer> totals = new LinkedHashMap<>();
		for (int i = 0; i < size; i++)
		{
			if (!isGroundItemMenu(i))
			{
				continue;
			}
			final String key = text(MiniMenu.ops[i]) + '\u0000' + text(MiniMenu.opBases[i]);
			totals.merge(counts.get(key), 1, Integer::sum);
		}

		for (Map.Entry<Integer, Integer> entry : totals.entrySet())
		{
			if (entry.getValue() > 1)
			{
				MiniMenu.opBases[entry.getKey()] = JagString.parse(
					text(MiniMenu.opBases[entry.getKey()]) + " x " + entry.getValue());
			}
		}

		// Rebuild the arrays without the duplicates.
		final Set<Integer> drop = new HashSet<>(removed);
		final JagString[] ops = new JagString[size];
		final JagString[] bases = new JagString[size];
		final short[] actions = new short[size];
		final int[] cursors = new int[size];
		final long[] keys = new long[size];
		final int[] args1 = new int[size];
		final int[] args2 = new int[size];
		int n = 0;
		for (int i = 0; i < size; i++)
		{
			if (!drop.contains(i))
			{
				ops[n] = MiniMenu.ops[i];
				bases[n] = MiniMenu.opBases[i];
				actions[n] = MiniMenu.actions[i];
				cursors[n] = MiniMenu.cursors[i];
				keys[n] = MiniMenu.keys[i];
				args1[n] = MiniMenu.intArgs1[i];
				args2[n] = MiniMenu.intArgs2[i];
				n++;
			}
		}
		for (int i = 0; i < n; i++)
		{
			MiniMenu.ops[i] = ops[i];
			MiniMenu.opBases[i] = bases[i];
			MiniMenu.actions[i] = actions[i];
			MiniMenu.cursors[i] = cursors[i];
			MiniMenu.keys[i] = keys[i];
			MiniMenu.intArgs1[i] = args1[i];
			MiniMenu.intArgs2[i] = args2[i];
		}
		MiniMenu.size = n;
	}

	private static boolean isGroundItemMenu(int index)
	{
		final int action = MiniMenu.actions[index];
		final int code = action >= 2000 ? action - 2000 : action;
		return code == MiniMenu.OBJSTACK_ACTION_1 || code == MiniMenu.OBJSTACK_ACTION_2;
	}

	private static String text(JagString string)
	{
		return string == null ? "" : string.toString();
	}

	/* ------------------------------------------------------------------ *
	 * Lootbeams
	 * ------------------------------------------------------------------ */

	Map<Integer, Lootbeam> getLootbeams()
	{
		return lootbeams;
	}

	private void handleLootbeam(int plane, int sceneX, int sceneY)
	{
		if (!(config.showLootbeamForHighlighted() || config.showLootbeamTier() != HighlightTier.OFF))
		{
			lootbeams.remove(tileKey(plane, sceneX, sceneY));
			return;
		}

		long highestPrice = -1;
		GroundItem highestItem = null;
		final Map<Integer, GroundItem> tile = collectedGroundItems.get(tileKey(plane, sceneX, sceneY));
		if (tile == null)
		{
			lootbeams.remove(tileKey(plane, sceneX, sceneY));
			return;
		}

		for (GroundItem groundItem : tile.values())
		{
			if (!shouldDisplayItem(config.ownershipFilterMode(), groundItem.getOwnership()))
			{
				continue;
			}

			/*
			 * highlighted items have the highest priority so if an item is highlighted
			 * at this location we can early return
			 */
			int hiddenOrHighlight = isHiddenOrHighlighted(groundItem);
			if (config.showLootbeamForHighlighted() && hiddenOrHighlight == HIGHLIGHTED)
			{
				Color color = getItemColor(groundItem.getItemId());
				addLootbeam(groundItem, color != null ? color : config.highlightedColor());
				return;
			}

			// Explicit hide takes priority over implicit highlight
			if (hiddenOrHighlight == HIDDEN)
			{
				continue;
			}

			long itemPrice = getValueByMode(groundItem.getGePrice(), groundItem.getHaPrice());
			if (itemPrice > highestPrice)
			{
				highestPrice = itemPrice;
				highestItem = groundItem;
			}
		}

		if (highestItem != null && config.showLootbeamTier() != HighlightTier.OFF)
		{
			for (PriceHighlight highlight : priceChecks)
			{
				if (highestPrice > highlight.getPrice()
					&& highestPrice > config.showLootbeamTier().getValueFromTier(config))
				{
					// use color from the most expensive item
					Color color = getItemColor(highestItem.getItemId());
					addLootbeam(highestItem, color != null ? color : highlight.getColor());
					return;
				}
			}
		}

		lootbeams.remove(tileKey(plane, sceneX, sceneY));
	}

	private void handleLootbeams()
	{
		for (Map.Entry<Integer, Map<Integer, GroundItem>> tile : collectedGroundItems.entrySet())
		{
			if (tile.getValue().isEmpty())
			{
				continue;
			}
			final GroundItem any = tile.getValue().values().iterator().next();
			handleLootbeam(any.getPlane(), any.getSceneX(), any.getSceneY());
		}
	}

	private void addLootbeam(GroundItem item, Color color)
	{
		final int key = tileKey(item.getPlane(), item.getSceneX(), item.getSceneY());
		final Lootbeam lootbeam = lootbeams.get(key);
		if (lootbeam == null)
		{
			lootbeams.put(key, new Lootbeam(item.getPlane(), item.getSceneX(), item.getSceneY(),
				color, config.lootbeamStyle()));
		}
		else
		{
			lootbeam.setColor(color);
			lootbeam.setStyle(config.lootbeamStyle());
		}
	}

	/* ------------------------------------------------------------------ *
	 * Notifications
	 * ------------------------------------------------------------------ */

	/**
	 * RuneLite sends an OS notification through its Notifier. 9Lite posts the
	 * same message as a NotificationFired event through its one notice channel.
	 * RuneLite's Notification object is replaced by the plugin's two existing
	 * switches (Notify for highlighted drops and Notify tier).
	 */
	private void notifyHighlightedItem(GroundItem item)
	{
		final int hiddenOrHighlighted = isHiddenOrHighlighted(item);

		final boolean shouldNotifyHighlighted = config.notifyHighlightedDrops()
			&& hiddenOrHighlighted == HIGHLIGHTED;

		final boolean shouldNotifyTier = config.notifyTier() != HighlightTier.OFF
			&& getValueByMode(item.getGePrice(), item.getHaPrice()) > config.notifyTier().getValueFromTier(config)
			&& hiddenOrHighlighted != HIDDEN;

		final String dropType;
		if (shouldNotifyHighlighted)
		{
			dropType = "highlighted";
		}
		else if (shouldNotifyTier)
		{
			dropType = "valuable";
		}
		else
		{
			return;
		}

		final StringBuilder message = new StringBuilder()
			.append("You received a ")
			.append(dropType)
			.append(" drop: ")
			.append(item.getName());
		if (item.getQuantity() > 1)
		{
			message.append(" (")
				.append(QuantityFormatter.quantityToStackSize(item.getQuantity()))
				.append(')');
		}

		if (Boolean.getBoolean("9lite.debugGroundItems"))
		{
			System.out.println("ground-items: " + message);
		}
		eventBus.post(new NotificationFired(Notification.ON, message.toString(), TrayIcon.MessageType.INFO));
	}

	/* ------------------------------------------------------------------ *
	 * Helpers
	 * ------------------------------------------------------------------ */

	static int tileKey(int plane, int sceneX, int sceneY)
	{
		return (plane * SCENE_GRID + sceneX) * SCENE_GRID + sceneY;
	}

	/**
	 * The ground item a menu entry is for. RT4's menu arrays do not carry the
	 * scene position of a ground item, so the entry's item id picks the stack and
	 * the one nearest the cursor on screen wins.
	 */
	private GroundItem findGroundItem(int itemId)
	{
		GroundItem best = null;
		int bestDistance = Integer.MAX_VALUE;
		final int mouseX = plugin.api.API.GetMouseX();
		final int mouseY = plugin.api.API.GetMouseY();

		for (GroundItem item : items())
		{
			if (item.getId() != itemId)
			{
				continue;
			}
			final int[] point = rt4.LiteProjection.project(item.getSceneX() * 128 + 64,
				item.getSceneY() * 128 + 64,
				itemLayerHeight(item.getPlane(), item.getSceneX(), item.getSceneY()) + GroundItemsOverlay.OFFSET_Z);
			if (point == null)
			{
				continue;
			}
			final int distance = Math.abs(point[0] - mouseX) + Math.abs(point[1] - mouseY);
			if (distance < bestDistance)
			{
				bestDistance = distance;
				best = item;
			}
		}

		return best;
	}

	/**
	 * The height of a ground stack's own models above its tile, in the client's
	 * height units. RT4 keeps it on the tile's {@code ObjStack} models as
	 * {@code minY} (the client's {@code AABB} bottom, always negative), and only
	 * fills it in when it draws the stack, so a stack that has not been drawn yet
	 * reports 0 - the caller's own offset still keeps its label off the ground.
	 * This is RuneLite's {@code ItemLayer.getHeight()}, which RuneLite adds to its
	 * label's z offset for exactly the same reason.
	 */
	static int itemLayerHeight(int plane, int sceneX, int sceneY)
	{
		final rt4.Tile[][] tilesByX = SceneGraph.tiles == null || plane < 0 || plane >= SceneGraph.tiles.length
			? null
			: SceneGraph.tiles[plane];
		if (tilesByX == null || sceneX < 0 || sceneX >= tilesByX.length
			|| tilesByX[sceneX] == null || sceneY < 0 || sceneY >= tilesByX[sceneX].length)
		{
			return 0;
		}
		final rt4.Tile tile = tilesByX[sceneX][sceneY];
		if (tile == null || tile.objStack == null)
		{
			return 0;
		}

		int height = 0;
		for (rt4.Entity model : new rt4.Entity[]{tile.objStack.primary, tile.objStack.secondary, tile.objStack.tertiary})
		{
			// -32768 is the client's "model not built yet" sentinel.
			final int minY = model == null ? -32768 : model.getMinY();
			if (minY != -32768 && minY < 0)
			{
				height = Math.max(height, -minY);
			}
		}
		return height;
	}

	/** The player's own tile, for distance culling that matches RuneLite's. */
	static int[] playerTile()
	{
		if (PlayerList.self == null)
		{
			return null;
		}
		final int plane = Player.plane;
		final int x = PlayerList.self.xFine >> 7;
		final int y = PlayerList.self.yFine >> 7;
		return new int[]{plane, x, y};
	}

}
