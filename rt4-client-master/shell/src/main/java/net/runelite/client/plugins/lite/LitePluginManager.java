/*
 * 9Lite plugin manager (not RuneLite code).
 *
 * A small registry that loads plugins, persists their enable state, re-applies
 * their settings on config changes, and subscribes enabled plugins to the event
 * bus. RuneLite's real PluginManager is not vendored yet; this covers the 9Lite
 * plugin set.
 */
package net.runelite.client.plugins.lite;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.keyremapping.KeyRemappingConfig;
import net.runelite.client.plugins.keyremapping.KeyRemappingPlugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.xptracker.Rt4XpSource;
import net.runelite.client.plugins.xptracker.XpTrackerConfig;
import net.runelite.client.plugins.xptracker.XpTrackerPlugin;
import net.runelite.client.ui.LiteIcons;
import net.runelite.client.ui.PluginPanel;

	public final class LitePluginManager {
	private static final String GROUP = "liteplugins";
	/**
	 * The one plugin the bot's client runs: its own panel. Step 523: the panel
	 * plugin is also what writes the status file the owner's window reads, so
	 * turning every plugin off in the bot left the owner looking at "not running"
	 * while the bot played.
	 */
	private static final String BOT_PLUGIN_ID = "bigbeefdick";

	private final ConfigManager configManager;
	private final EventBus eventBus;
	private final KeyManager keyManager;
	private final net.runelite.client.ui.LiteNotifier notifier = new net.runelite.client.ui.LiteNotifier();
	private final net.runelite.client.plugins.infobox.InfoBoxManager infoBoxManager;
	private final List<PluginEntry> entries = new ArrayList<>();
	private final List<EnableListener> listeners = new ArrayList<>();

	/** Notified whenever a plugin is toggled, so the sidebar can follow it. */
	public interface EnableListener {
		void onEnabledChanged(PluginEntry entry, boolean enabled);
	}

	public LitePluginManager(ConfigManager configManager, EventBus eventBus,
		net.runelite.client.plugins.overlay.OverlayLayer overlayLayer) {
		this.configManager = configManager;
		this.eventBus = eventBus;
		this.keyManager = new KeyManager(null, eventBus);
		// The infobox columns remember their corners and their flipped state, so the
		// manager is given the config store the rest of the shell uses.
		this.infoBoxManager = new net.runelite.client.plugins.infobox.InfoBoxManager(configManager);

		// The infobox column is registered before any panel, so it is painted first
		// and the panels below it start under it instead of over it. It draws
		// nothing at all while no plugin has put a box in it.
		final net.runelite.client.plugins.infobox.InfoBoxOverlay infoBoxOverlay =
			new net.runelite.client.plugins.infobox.InfoBoxOverlay(infoBoxManager,
				configManager.getConfig(net.runelite.client.config.RuneLiteConfig.class));
		overlayLayer.addPainter(infoBoxOverlay);
		// The column draws clickable boxes, so it also gets the first look at a press,
		// and its box menu is added to the client's own right-click menu.
		overlayLayer.addMouseConsumer(infoBoxOverlay);
		overlayLayer.addMenuProvider(infoBoxOverlay);

		// The GPU settings own the world itself - draw distance, fog and the
		// renderer switches - so they come first in the list.
		GraphicsPlugin graphicsPlugin = new GraphicsPlugin(configManager, overlayLayer);
		add(graphicsPlugin, graphicsPlugin::startUp, graphicsPlugin::shutDown, GraphicsConfig.class, null);

		CameraPlugin cameraPlugin = new CameraPlugin(configManager);
		add(cameraPlugin, cameraPlugin::startUp, cameraPlugin::shutDown, CameraConfig.class, null);

		// WASD walking goes in before Key Remapping: both want W/A/S/D, and the
		// player's feet are the more useful owner while this plugin is on (the
		// camera keeps the arrow keys, the wheel and the middle button).
		net.runelite.client.plugins.movement.MovementPlugin movementPlugin =
			new net.runelite.client.plugins.movement.MovementPlugin(keyManager, configManager);
		add(movementPlugin, movementPlugin::startUp, movementPlugin::shutDown,
			net.runelite.client.plugins.movement.MovementConfig.class, null);

		KeyRemappingPlugin keyRemappingPlugin = new KeyRemappingPlugin(keyManager, configManager);
		add(keyRemappingPlugin, keyRemappingPlugin::startUp, keyRemappingPlugin::shutDown,
			KeyRemappingConfig.class, null);

		// Overlay plugins: they register with the overlay layer while enabled, and
		// read their settings as they draw, so a settings change only needs a
		// start-up (which re-registers the same painter).
		net.runelite.client.plugins.grounditems.GroundItemsPlugin groundItemsPlugin =
			new net.runelite.client.plugins.grounditems.GroundItemsPlugin(configManager, overlayLayer, eventBus);
		add(groundItemsPlugin, groundItemsPlugin::startUp, groundItemsPlugin::shutDown,
			net.runelite.client.plugins.grounditems.GroundItemsConfig.class, null);

		net.runelite.client.plugins.loottracker.LootTrackerPlugin lootTrackerPlugin =
			new net.runelite.client.plugins.loottracker.LootTrackerPlugin(configManager);
		// A settings change only re-reads the ignored list. Saving a record writes
		// to this plugin's own config group, so running its start-up here would
		// clear the backpack baseline and the kill credit in the middle of a
		// fight, and print the "restored" line again on every pickup.
		add(lootTrackerPlugin, lootTrackerPlugin::startUp, lootTrackerPlugin::shutDown,
			lootTrackerPlugin::reloadSettings, net.runelite.client.plugins.loottracker.LootTrackerConfig.class,
			lootTrackerPlugin.getPanel());

		net.runelite.client.plugins.tileindicators.TileIndicatorsPlugin tileIndicatorsPlugin =
			new net.runelite.client.plugins.tileindicators.TileIndicatorsPlugin(configManager, overlayLayer);
		add(tileIndicatorsPlugin, tileIndicatorsPlugin::startUp, tileIndicatorsPlugin::shutDown,
			net.runelite.client.plugins.tileindicators.TileIndicatorsConfig.class, null);

		net.runelite.client.plugins.inventorytags.InventoryTagsPlugin inventoryTagsPlugin =
			new net.runelite.client.plugins.inventorytags.InventoryTagsPlugin(configManager, overlayLayer);
		add(inventoryTagsPlugin, inventoryTagsPlugin::startUp, inventoryTagsPlugin::shutDown,
			net.runelite.client.plugins.inventorytags.InventoryTagsConfig.class, null);

		// Bank placeholders are a client-side view of the bank container: the
		// plugin remembers the marked items and the virtual view does the rest.
		net.runelite.client.plugins.bankplaceholders.BankPlaceholdersPlugin bankPlaceholdersPlugin =
			new net.runelite.client.plugins.bankplaceholders.BankPlaceholdersPlugin(configManager);
		add(bankPlaceholdersPlugin, bankPlaceholdersPlugin::startUp, bankPlaceholdersPlugin::shutDown,
			null, null);

		// The bank organizer lays a sorted virtual view and its Sort/Unsort
		// buttons over the bank; it is off until the player presses Sort.
		net.runelite.client.plugins.bankorganizer.BankOrganizerPlugin bankOrganizerPlugin =
			new net.runelite.client.plugins.bankorganizer.BankOrganizerPlugin(configManager, overlayLayer);
		add(bankOrganizerPlugin, bankOrganizerPlugin::startUp, bankOrganizerPlugin::shutDown,
			null, null);

		// The bank title carries the bank's total value; the plugin reads the real
		// bank container and leaves empty placeholders out of the sum.
		net.runelite.client.plugins.bankvalue.BankValuePlugin bankValuePlugin =
			new net.runelite.client.plugins.bankvalue.BankValuePlugin(configManager);
		add(bankValuePlugin, bankValuePlugin::startUp, bankValuePlugin::shutDown,
			net.runelite.client.plugins.bankvalue.BankValueConfig.class, null);

		net.runelite.client.plugins.itemstats.ItemStatsPlugin itemStatsPlugin =
			new net.runelite.client.plugins.itemstats.ItemStatsPlugin(configManager, overlayLayer);
		add(itemStatsPlugin, itemStatsPlugin::startUp, itemStatsPlugin::shutDown,
			net.runelite.client.plugins.itemstats.ItemStatsConfig.class, null);

		// Item Prices shows the GE and high-alchemy value of a hovered bank or
		// inventory stack; it reads its settings as it draws and is off by
		// default, like RuneLite.
		net.runelite.client.plugins.itemprices.ItemPricesPlugin itemPricesPlugin =
			new net.runelite.client.plugins.itemprices.ItemPricesPlugin(configManager, overlayLayer);
		add(itemPricesPlugin, itemPricesPlugin::startUp, itemPricesPlugin::shutDown, () -> {},
			net.runelite.client.plugins.itemprices.ItemPricesConfig.class, null);

		// Virtual Levels shows levels past 99 on the skills tab and can count them
		// in the total; it is off by default, like RuneLite.
		net.runelite.client.plugins.virtuallevels.VirtualLevelsPlugin virtualLevelsPlugin =
			new net.runelite.client.plugins.virtuallevels.VirtualLevelsPlugin(configManager);
		add(virtualLevelsPlugin, virtualLevelsPlugin::startUp, virtualLevelsPlugin::shutDown,
			virtualLevelsPlugin::reloadSettings,
			net.runelite.client.plugins.virtuallevels.VirtualLevelsConfig.class, null);

		net.runelite.client.plugins.npchighlight.NpcIndicatorsPlugin npcIndicatorsPlugin =
			new net.runelite.client.plugins.npchighlight.NpcIndicatorsPlugin(configManager, overlayLayer);
		add(npcIndicatorsPlugin, npcIndicatorsPlugin::startUp, npcIndicatorsPlugin::shutDown,
			net.runelite.client.plugins.npchighlight.NpcIndicatorsConfig.class, null);

		// The entity hider sits beside the two indicators: it answers the scene's
		// own "should this actor be added" question rather than drawing anything.
		net.runelite.client.plugins.entityhider.EntityHiderPlugin entityHiderPlugin =
			new net.runelite.client.plugins.entityhider.EntityHiderPlugin(configManager);
		add(entityHiderPlugin, entityHiderPlugin::startUp, entityHiderPlugin::shutDown,
			net.runelite.client.plugins.entityhider.EntityHiderConfig.class, null);

		net.runelite.client.plugins.playerindicators.PlayerIndicatorsPlugin playerIndicatorsPlugin =
			new net.runelite.client.plugins.playerindicators.PlayerIndicatorsPlugin(configManager, overlayLayer);
		add(playerIndicatorsPlugin, playerIndicatorsPlugin::startUp, playerIndicatorsPlugin::shutDown,
			net.runelite.client.plugins.playerindicators.PlayerIndicatorsConfig.class, null);

		net.runelite.client.plugins.notes.NotesPlugin notesPlugin =
			new net.runelite.client.plugins.notes.NotesPlugin(configManager);
		add(notesPlugin, notesPlugin::startUp, notesPlugin::shutDown,
			net.runelite.client.plugins.notes.NotesConfig.class, notesPlugin.getPanel());

		net.runelite.client.plugins.idlenotifier.IdleNotifierPlugin idleNotifierPlugin =
			new net.runelite.client.plugins.idlenotifier.IdleNotifierPlugin(configManager, overlayLayer);
		add(idleNotifierPlugin, idleNotifierPlugin::startUp, idleNotifierPlugin::shutDown,
			net.runelite.client.plugins.idlenotifier.IdleNotifierConfig.class, null);

		net.runelite.client.plugins.boosts.BoostsPlugin boostsPlugin =
			new net.runelite.client.plugins.boosts.BoostsPlugin(configManager, overlayLayer, infoBoxManager, eventBus);
		add(boostsPlugin, boostsPlugin::startUp, boostsPlugin::shutDown,
			net.runelite.client.plugins.boosts.BoostsConfig.class, null);

		// Item charges go after the boosts: both use the infobox column, and the
		// boost boxes are the higher priority of the two.
		net.runelite.client.plugins.itemcharges.ItemChargesPlugin itemChargesPlugin =
			new net.runelite.client.plugins.itemcharges.ItemChargesPlugin(configManager, infoBoxManager);
		add(itemChargesPlugin, itemChargesPlugin::startUp, itemChargesPlugin::shutDown,
			net.runelite.client.plugins.itemcharges.ItemChargesConfig.class, null);

		// Anti Drag and the regen meter are a small quality-of-life pair: one gates
		// the inventory drag, the other counts the hitpoints cycle. Neither draws
		// over the world unless the player turns it on.
		net.runelite.client.plugins.antidrag.AntiDragPlugin antiDragPlugin =
			new net.runelite.client.plugins.antidrag.AntiDragPlugin(keyManager, configManager);
		add(antiDragPlugin, antiDragPlugin::startUp, antiDragPlugin::shutDown,
			net.runelite.client.plugins.antidrag.AntiDragConfig.class, null);

		net.runelite.client.plugins.regenmeter.RegenMeterPlugin regenMeterPlugin =
			new net.runelite.client.plugins.regenmeter.RegenMeterPlugin(configManager, overlayLayer, eventBus);
		add(regenMeterPlugin, regenMeterPlugin::startUp, regenMeterPlugin::shutDown,
			net.runelite.client.plugins.regenmeter.RegenMeterConfig.class, null);

		// The custom cursor changes the window's pointer rather than drawing
		// anything, so it goes last: it needs the window and the object
		// definitions, both of which exist by the first game tick.
		// Timers only move infoboxes around, so they follow the boxes' own settings.
		net.runelite.client.plugins.timers.TimersPlugin timersPlugin =
			new net.runelite.client.plugins.timers.TimersPlugin(configManager, infoBoxManager);
		add(timersPlugin, timersPlugin::startUp, timersPlugin::shutDown,
			net.runelite.client.plugins.timers.TimersConfig.class, null);

		// Boss Timers drive the same infobox chassis as the potion timers.
		net.runelite.client.plugins.bosstimer.BossTimersPlugin bossTimersPlugin =
			new net.runelite.client.plugins.bosstimer.BossTimersPlugin(infoBoxManager);
		add(bossTimersPlugin, bossTimersPlugin::startUp, bossTimersPlugin::shutDown,
			null, null);

		// The metronome only makes a sound, so it needs nothing from the shell but
		// the game tick the bridge already forwards.
		net.runelite.client.plugins.metronome.MetronomePlugin metronomePlugin =
			new net.runelite.client.plugins.metronome.MetronomePlugin(configManager);
		add(metronomePlugin, metronomePlugin::startUp, metronomePlugin::shutDown,
			net.runelite.client.plugins.metronome.MetronomeConfig.class, null);

		// Clue scrolls read the backpack and draw one panel and an arrow, so they
		// belong with the other panels.
		net.runelite.client.plugins.cluescroll.ClueScrollPlugin clueScrollPlugin =
			new net.runelite.client.plugins.cluescroll.ClueScrollPlugin(configManager, overlayLayer);
		add(clueScrollPlugin, clueScrollPlugin::startUp, clueScrollPlugin::shutDown,
			net.runelite.client.plugins.cluescroll.ClueScrollConfig.class, null);

		// Agility counts obstacle uses; it draws only its own lap panel, so it
		// sits with the other panels and leaves the scene alone.
		net.runelite.client.plugins.agility.AgilityPlugin agilityPlugin =
			new net.runelite.client.plugins.agility.AgilityPlugin(configManager, overlayLayer);
		add(agilityPlugin, agilityPlugin::startUp, agilityPlugin::shutDown,
			net.runelite.client.plugins.agility.AgilityConfig.class, null);

		// The minimap zoom owns the wheel over the minimap, so it goes before the
		// camera plugin's wheel handler has anything to do.
		net.runelite.client.plugins.minimap.MinimapPlugin minimapPlugin =
			new net.runelite.client.plugins.minimap.MinimapPlugin(configManager);
		add(minimapPlugin, minimapPlugin::startUp, minimapPlugin::shutDown,
			net.runelite.client.plugins.minimap.MinimapConfig.class, null);

		net.runelite.client.plugins.customcursor.CustomCursorPlugin customCursorPlugin =
			new net.runelite.client.plugins.customcursor.CustomCursorPlugin(configManager);
		add(customCursorPlugin, customCursorPlugin::startUp, customCursorPlugin::shutDown,
			net.runelite.client.plugins.customcursor.CustomCursorConfig.class, null);

		net.runelite.client.plugins.farming.FarmingPlugin farmingPlugin =
			new net.runelite.client.plugins.farming.FarmingPlugin(configManager);
		// Its list is rebuilt on its own timer, so the refresh a settings change
		// asks for is just another rebuild.
		add(farmingPlugin, farmingPlugin::startUp, farmingPlugin::shutDown,
			farmingPlugin.getPanel()::refresh, net.runelite.client.plugins.farming.FarmingConfig.class,
			farmingPlugin.getPanel());

		// Slayer, Barrows and Hunter read their state from the server's own varps
		// or trap scenery. Their panels rebuild on their own timers, so a settings
		// change only redraws them.
		net.runelite.client.plugins.slayer.SlayerPlugin slayerPlugin =
			new net.runelite.client.plugins.slayer.SlayerPlugin(configManager, overlayLayer);
		add(slayerPlugin, slayerPlugin::startUp, slayerPlugin::shutDown,
			slayerPlugin.getPanel()::refresh, net.runelite.client.plugins.slayer.SlayerConfig.class,
			slayerPlugin.getPanel());

		net.runelite.client.plugins.barrows.BarrowsPlugin barrowsPlugin =
			new net.runelite.client.plugins.barrows.BarrowsPlugin(configManager, overlayLayer);
		add(barrowsPlugin, barrowsPlugin::startUp, barrowsPlugin::shutDown,
			barrowsPlugin.getPanel()::refresh, net.runelite.client.plugins.barrows.BarrowsConfig.class,
			barrowsPlugin.getPanel());

		net.runelite.client.plugins.fightcaves.FightCavesPlugin fightCavesPlugin =
			new net.runelite.client.plugins.fightcaves.FightCavesPlugin(configManager, overlayLayer);
		add(fightCavesPlugin, fightCavesPlugin::startUp, fightCavesPlugin::shutDown,
			fightCavesPlugin.getPanel()::refresh, net.runelite.client.plugins.fightcaves.FightCavesConfig.class,
			fightCavesPlugin.getPanel());

		net.runelite.client.plugins.godwars.GodWarsPlugin godWarsPlugin =
			new net.runelite.client.plugins.godwars.GodWarsPlugin(configManager, overlayLayer);
		add(godWarsPlugin, godWarsPlugin::startUp, godWarsPlugin::shutDown,
			godWarsPlugin.getPanel()::refresh, net.runelite.client.plugins.godwars.GodWarsConfig.class,
			godWarsPlugin.getPanel());

		net.runelite.client.plugins.corporeal.CorporealPlugin corporealPlugin =
			new net.runelite.client.plugins.corporeal.CorporealPlugin(configManager, overlayLayer);
		add(corporealPlugin, corporealPlugin::startUp, corporealPlugin::shutDown,
			corporealPlugin.getPanel()::refresh, net.runelite.client.plugins.corporeal.CorporealConfig.class,
			corporealPlugin.getPanel());

		net.runelite.client.plugins.torment.TormentedDemonsPlugin tormentedDemonsPlugin =
			new net.runelite.client.plugins.torment.TormentedDemonsPlugin(configManager, overlayLayer);
		add(tormentedDemonsPlugin, tormentedDemonsPlugin::startUp, tormentedDemonsPlugin::shutDown,
			tormentedDemonsPlugin.getPanel()::refresh, net.runelite.client.plugins.torment.TormentedDemonsConfig.class,
			tormentedDemonsPlugin.getPanel());

		net.runelite.client.plugins.dagannoth.DagannothKingsPlugin dagannothKingsPlugin =
			new net.runelite.client.plugins.dagannoth.DagannothKingsPlugin(configManager, overlayLayer);
		add(dagannothKingsPlugin, dagannothKingsPlugin::startUp, dagannothKingsPlugin::shutDown,
			dagannothKingsPlugin.getPanel()::refresh, net.runelite.client.plugins.dagannoth.DagannothKingsConfig.class,
			dagannothKingsPlugin.getPanel());

		net.runelite.client.plugins.kalphitequeen.KalphiteQueenPlugin kalphiteQueenPlugin =
			new net.runelite.client.plugins.kalphitequeen.KalphiteQueenPlugin(configManager, overlayLayer);
		add(kalphiteQueenPlugin, kalphiteQueenPlugin::startUp, kalphiteQueenPlugin::shutDown,
			kalphiteQueenPlugin.getPanel()::refresh, net.runelite.client.plugins.kalphitequeen.KalphiteQueenConfig.class,
			kalphiteQueenPlugin.getPanel());

		net.runelite.client.plugins.pestcontrol.PestControlPlugin pestControlPlugin =
			new net.runelite.client.plugins.pestcontrol.PestControlPlugin(configManager, overlayLayer);
		add(pestControlPlugin, pestControlPlugin::startUp, pestControlPlugin::shutDown,
			pestControlPlugin.getPanel()::refresh, net.runelite.client.plugins.pestcontrol.PestControlConfig.class,
			pestControlPlugin.getPanel());

		net.runelite.client.plugins.magetraining.MageTrainingPlugin mageTrainingPlugin =
			new net.runelite.client.plugins.magetraining.MageTrainingPlugin(configManager, overlayLayer);
		add(mageTrainingPlugin, mageTrainingPlugin::startUp, mageTrainingPlugin::shutDown,
			mageTrainingPlugin.getPanel()::refresh, net.runelite.client.plugins.magetraining.MageTrainingConfig.class,
			mageTrainingPlugin.getPanel());

		net.runelite.client.plugins.warriorsguild.WarriorsGuildPlugin warriorsGuildPlugin =
			new net.runelite.client.plugins.warriorsguild.WarriorsGuildPlugin(configManager, overlayLayer);
		add(warriorsGuildPlugin, warriorsGuildPlugin::startUp, warriorsGuildPlugin::shutDown,
			warriorsGuildPlugin.getPanel()::refresh,
			net.runelite.client.plugins.warriorsguild.WarriorsGuildConfig.class,
			warriorsGuildPlugin.getPanel());

		net.runelite.client.plugins.kbdmithril.KbdMithrilPlugin kbdMithrilPlugin =
			new net.runelite.client.plugins.kbdmithril.KbdMithrilPlugin(configManager, overlayLayer);
		add(kbdMithrilPlugin, kbdMithrilPlugin::startUp, kbdMithrilPlugin::shutDown,
			kbdMithrilPlugin.getPanel()::refresh,
			net.runelite.client.plugins.kbdmithril.KbdMithrilConfig.class,
			kbdMithrilPlugin.getPanel());

		net.runelite.client.plugins.attackstyles.AttackStylesPlugin attackStylesPlugin =
			new net.runelite.client.plugins.attackstyles.AttackStylesPlugin(configManager, overlayLayer);
		add(attackStylesPlugin, attackStylesPlugin::startUp, attackStylesPlugin::shutDown,
			() -> {}, net.runelite.client.plugins.attackstyles.AttackStylesConfig.class, null);

		net.runelite.client.plugins.fpscontrol.FpsControlPlugin fpsControlPlugin =
			new net.runelite.client.plugins.fpscontrol.FpsControlPlugin(configManager, overlayLayer);
		add(fpsControlPlugin, fpsControlPlugin::startUp, fpsControlPlugin::shutDown,
			fpsControlPlugin::reloadConfig, net.runelite.client.plugins.fpscontrol.FpsControlConfig.class, null);

		net.runelite.client.plugins.inventorygrid.InventoryGridPlugin inventoryGridPlugin =
			new net.runelite.client.plugins.inventorygrid.InventoryGridPlugin(configManager, overlayLayer);
		add(inventoryGridPlugin, inventoryGridPlugin::startUp, inventoryGridPlugin::shutDown,
			() -> {}, net.runelite.client.plugins.inventorygrid.InventoryGridConfig.class, null);

		net.runelite.client.plugins.inventoryviewer.InventoryViewerPlugin inventoryViewerPlugin =
			new net.runelite.client.plugins.inventoryviewer.InventoryViewerPlugin(configManager, overlayLayer,
				keyManager);
		add(inventoryViewerPlugin, inventoryViewerPlugin::startUp, inventoryViewerPlugin::shutDown,
			net.runelite.client.plugins.inventoryviewer.InventoryViewerConfig.class, null);

		net.runelite.client.plugins.mousehighlight.MouseHighlightPlugin mouseHighlightPlugin =
			new net.runelite.client.plugins.mousehighlight.MouseHighlightPlugin(configManager, overlayLayer);
		add(mouseHighlightPlugin, mouseHighlightPlugin::startUp, mouseHighlightPlugin::shutDown,
			net.runelite.client.plugins.mousehighlight.MouseHighlightConfig.class, null);

		net.runelite.client.plugins.timestamp.TimestampPlugin timestampPlugin =
			new net.runelite.client.plugins.timestamp.TimestampPlugin(configManager);
		add(timestampPlugin, timestampPlugin::startUp, timestampPlugin::shutDown,
			net.runelite.client.plugins.timestamp.TimestampConfig.class, null);

		net.runelite.client.plugins.examine.ExaminePlugin examinePlugin =
			new net.runelite.client.plugins.examine.ExaminePlugin();
		add(examinePlugin, examinePlugin::startUp, examinePlugin::shutDown, null, null);

		net.runelite.client.plugins.chathistory.ChatHistoryPlugin chatHistoryPlugin =
			new net.runelite.client.plugins.chathistory.ChatHistoryPlugin(configManager, overlayLayer);
		add(chatHistoryPlugin, chatHistoryPlugin::startUp, chatHistoryPlugin::shutDown,
			net.runelite.client.plugins.chathistory.ChatHistoryConfig.class, null);

		net.runelite.client.plugins.hunter.HunterPlugin hunterPlugin =
			new net.runelite.client.plugins.hunter.HunterPlugin(configManager, overlayLayer);
		add(hunterPlugin, hunterPlugin::startUp, hunterPlugin::shutDown,
			hunterPlugin.getPanel()::refresh, net.runelite.client.plugins.hunter.HunterConfig.class,
			hunterPlugin.getPanel());

		net.runelite.client.plugins.drops.DropsPlugin dropsPlugin =
			new net.runelite.client.plugins.drops.DropsPlugin(configManager);
		add(dropsPlugin, dropsPlugin::startUp, dropsPlugin::shutDown,
			dropsPlugin.getPanel()::refresh, net.runelite.client.plugins.drops.DropsConfig.class,
			dropsPlugin.getPanel());

		// BigBeefDick's own panel: the bot's position, login state, last trained
		// skill and its character with the gear it wears (step 426).
		net.runelite.client.plugins.bigbeefdick.BigBeefDickPlugin bigBeefDickPlugin =
			new net.runelite.client.plugins.bigbeefdick.BigBeefDickPlugin();
		add(bigBeefDickPlugin, bigBeefDickPlugin::startUp, bigBeefDickPlugin::shutDown,
			null, bigBeefDickPlugin.getPanel());

		net.runelite.client.plugins.questlist.QuestListPlugin questListPlugin =
			new net.runelite.client.plugins.questlist.QuestListPlugin(configManager, overlayLayer);
		add(questListPlugin, questListPlugin::startUp, questListPlugin::shutDown,
			questListPlugin.getPanel()::refresh, net.runelite.client.plugins.questlist.QuestListConfig.class,
			questListPlugin.getPanel());

		// The shop stock is a generated table of what each shop starts with, so it
		// only needs the panel's own search box, like the Drops panel.
		net.runelite.client.plugins.shop.ShopPlugin shopPlugin =
			new net.runelite.client.plugins.shop.ShopPlugin(configManager);
		add(shopPlugin, shopPlugin::startUp, shopPlugin::shutDown,
			shopPlugin.getPanel()::refresh, net.runelite.client.plugins.shop.ShopConfig.class,
			shopPlugin.getPanel());

		// The chatbox is replaced by the tutorial's own message panel and by
		// dialogs, which is exactly when a new test account needs a teleport: the
		// command panel sends the same "::" commands from the sidebar instead.
		net.runelite.client.plugins.commands.CommandPlugin commandPlugin =
			new net.runelite.client.plugins.commands.CommandPlugin();
		add(commandPlugin, commandPlugin::startUp, commandPlugin::shutDown, null,
			commandPlugin.getPanel());

		net.runelite.client.plugins.fishing.FishingPlugin fishingPlugin =
			new net.runelite.client.plugins.fishing.FishingPlugin(configManager, overlayLayer);
		add(fishingPlugin, fishingPlugin::startUp, fishingPlugin::shutDown,
			net.runelite.client.plugins.fishing.FishingConfig.class, null);

		net.runelite.client.plugins.woodcutting.WoodcuttingPlugin woodcuttingPlugin =
			new net.runelite.client.plugins.woodcutting.WoodcuttingPlugin(configManager, overlayLayer, eventBus);
		add(woodcuttingPlugin, woodcuttingPlugin::startUp, woodcuttingPlugin::shutDown,
			net.runelite.client.plugins.woodcutting.WoodcuttingConfig.class, null);

		net.runelite.client.plugins.mining.MiningPlugin miningPlugin =
			new net.runelite.client.plugins.mining.MiningPlugin(configManager, overlayLayer);
		add(miningPlugin, miningPlugin::startUp, miningPlugin::shutDown,
			net.runelite.client.plugins.mining.MiningConfig.class, null);

		net.runelite.client.plugins.smelting.SmeltingPlugin smeltingPlugin =
			new net.runelite.client.plugins.smelting.SmeltingPlugin(configManager, overlayLayer);
		add(smeltingPlugin, smeltingPlugin::startUp, smeltingPlugin::shutDown,
			net.runelite.client.plugins.smelting.SmeltingConfig.class, null);

		net.runelite.client.plugins.cooking.CookingPlugin cookingPlugin =
			new net.runelite.client.plugins.cooking.CookingPlugin(configManager, overlayLayer, infoBoxManager);
		add(cookingPlugin, cookingPlugin::startUp, cookingPlugin::shutDown,
			net.runelite.client.plugins.cooking.CookingConfig.class, null);

		// Ammo reads the worn equipment every tick and shows one infobox; it has
		// no settings and is off by default, like RuneLite.
		net.runelite.client.plugins.ammo.AmmoPlugin ammoPlugin =
			new net.runelite.client.plugins.ammo.AmmoPlugin(infoBoxManager);
		add(ammoPlugin, ammoPlugin::startUp, ammoPlugin::shutDown, null, null);

		// Implings highlights NPCs from the NPC list every tick and notifies on
		// a new or changed impling; it is on by default, like RuneLite.
		net.runelite.client.plugins.implings.ImplingsPlugin implingsPlugin =
			new net.runelite.client.plugins.implings.ImplingsPlugin(configManager, overlayLayer, eventBus);
		add(implingsPlugin, implingsPlugin::startUp, implingsPlugin::shutDown,
			net.runelite.client.plugins.implings.ImplingsConfig.class, null);

		// Random Events watches the NPC list for a random-event NPC that faces
		// the player, notifies when the chosen option is on, and strips
		// Talk-to/Dismiss from other players' event NPCs; it is off by default,
		// like RuneLite. A settings change needs no restart: the plugin reads
		// them as it runs and keeps its current event and cooldown.
		net.runelite.client.plugins.randomevents.RandomEventPlugin randomEventPlugin =
			new net.runelite.client.plugins.randomevents.RandomEventPlugin(configManager, eventBus);
		add(randomEventPlugin, randomEventPlugin::startUp, randomEventPlugin::shutDown, () -> {},
			net.runelite.client.plugins.randomevents.RandomEventConfig.class, null);

		net.runelite.client.plugins.reportbutton.ReportButtonPlugin reportButtonPlugin =
			new net.runelite.client.plugins.reportbutton.ReportButtonPlugin(configManager);
		add(reportButtonPlugin, reportButtonPlugin::startUp, reportButtonPlugin::shutDown,
			net.runelite.client.plugins.reportbutton.ReportButtonConfig.class, null);

		net.runelite.client.plugins.interacthighlight.InteractHighlightPlugin interactHighlightPlugin =
			new net.runelite.client.plugins.interacthighlight.InteractHighlightPlugin(configManager, overlayLayer);
		add(interactHighlightPlugin, interactHighlightPlugin::startUp, interactHighlightPlugin::shutDown,
			net.runelite.client.plugins.interacthighlight.InteractHighlightConfig.class, null);

		net.runelite.client.plugins.groundmarkers.GroundMarkerPlugin groundMarkerPlugin =
			new net.runelite.client.plugins.groundmarkers.GroundMarkerPlugin(configManager, overlayLayer);
		// It reads its settings and its marks as it draws, and stores each mark in
		// the config as it is made; a settings change needs no restart, and a
		// restart would only register the painter again.
		add(groundMarkerPlugin, groundMarkerPlugin::startUp, groundMarkerPlugin::shutDown, () -> {},
			net.runelite.client.plugins.groundmarkers.GroundMarkerConfig.class, null);

		net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin menuEntrySwapperPlugin =
			new net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperPlugin(keyManager, configManager);
		add(menuEntrySwapperPlugin, menuEntrySwapperPlugin::startUp, menuEntrySwapperPlugin::shutDown,
			net.runelite.client.plugins.menuentryswapper.MenuEntrySwapperConfig.class, null);

		// The account plugin runs while the login screens are up, before anything
		// in the world, so it sits near the top of the list.
		net.runelite.client.plugins.account.AccountPlugin accountPlugin =
			new net.runelite.client.plugins.account.AccountPlugin(configManager);
		add(accountPlugin, accountPlugin::startUp, accountPlugin::shutDown,
			net.runelite.client.plugins.account.AccountConfig.class, null);

		net.runelite.client.plugins.chatfilter.ChatFilterPlugin chatFilterPlugin =
			new net.runelite.client.plugins.chatfilter.ChatFilterPlugin(configManager);
		add(chatFilterPlugin, chatFilterPlugin::startUp, chatFilterPlugin::shutDown,
			net.runelite.client.plugins.chatfilter.ChatFilterConfig.class, null);

		net.runelite.client.plugins.chatnotifications.ChatNotificationsPlugin chatNotificationsPlugin =
			new net.runelite.client.plugins.chatnotifications.ChatNotificationsPlugin(configManager, eventBus);
		add(chatNotificationsPlugin, chatNotificationsPlugin::startUp, chatNotificationsPlugin::shutDown,
			net.runelite.client.plugins.chatnotifications.ChatNotificationsConfig.class, null);

		net.runelite.client.plugins.statusbars.StatusBarsPlugin statusBarsPlugin =
			new net.runelite.client.plugins.statusbars.StatusBarsPlugin(configManager, overlayLayer);
		add(statusBarsPlugin, statusBarsPlugin::startUp, statusBarsPlugin::shutDown,
			net.runelite.client.plugins.statusbars.StatusBarsConfig.class, null);

		net.runelite.client.plugins.logouttimer.LogoutTimerPlugin logoutTimerPlugin =
			new net.runelite.client.plugins.logouttimer.LogoutTimerPlugin(configManager, overlayLayer);
		add(logoutTimerPlugin, logoutTimerPlugin::startUp, logoutTimerPlugin::shutDown,
			net.runelite.client.plugins.logouttimer.LogoutTimerConfig.class, null);

		net.runelite.client.plugins.screenshot.ScreenshotPlugin screenshotPlugin =
			new net.runelite.client.plugins.screenshot.ScreenshotPlugin(configManager, keyManager, eventBus);
		add(screenshotPlugin, screenshotPlugin::startUp, screenshotPlugin::shutDown,
			net.runelite.client.plugins.screenshot.ScreenshotConfig.class, null);

		net.runelite.client.plugins.combatlevel.CombatLevelPlugin combatLevelPlugin =
			new net.runelite.client.plugins.combatlevel.CombatLevelPlugin(configManager, overlayLayer);
		add(combatLevelPlugin, combatLevelPlugin::startUp, combatLevelPlugin::shutDown,
			net.runelite.client.plugins.combatlevel.CombatLevelConfig.class, null);

		// Door Kicker is the plugin-hub plugin ported to this client: it watches
		// the menu click and plays the unarmed kick on the local player once the
		// door is within a tile. No settings, no panel, nothing drawn.
		net.runelite.client.plugins.doorkicker.DoorKickerPlugin doorKickerPlugin =
			new net.runelite.client.plugins.doorkicker.DoorKickerPlugin();
		add(doorKickerPlugin, doorKickerPlugin::startUp, doorKickerPlugin::shutDown, null, null);

		XpTrackerPlugin xpTrackerPlugin = new XpTrackerPlugin(new Rt4XpSource(), configManager);
		// Its settings are read as the panel draws, so a settings change only
		// redraws it. Restarting the plugin would start a new session and throw
		// away the experience gained so far.
		add(xpTrackerPlugin, xpTrackerPlugin::startUp, xpTrackerPlugin::shutDown,
			xpTrackerPlugin.getPanel()::refresh, XpTrackerConfig.class, xpTrackerPlugin.getPanel());

		// RuneLite's "XP Drop" plugin look, drawn by 9Lite because this client
		// draws no experience drops of its own. Start-up only registers the
		// painter, and a settings change re-runs it, so the drops on screen are
		// kept rather than cleared.
		net.runelite.client.plugins.xpdrop.XpDropPlugin xpDropPlugin =
			new net.runelite.client.plugins.xpdrop.XpDropPlugin(configManager, overlayLayer);
		add(xpDropPlugin, xpDropPlugin::startUp, xpDropPlugin::shutDown,
			net.runelite.client.plugins.xpdrop.XpDropConfig.class, null);

		// Notifications are always on: they are how a plugin reports something
		// the player should not miss, and RuneLite's own notifier is always
		// there too.
		overlayLayer.addPainter(notifier);
		eventBus.register(notifier);

		eventBus.register(this);
	}

	private void add(Plugin plugin, Runnable apply, Runnable stop,
		Class<? extends Config> configClass, PluginPanel panel) {
		entries.add(new PluginEntry(plugin, apply, stop, apply, configClass, panel));
	}

	/**
	 * Adds a plugin whose settings can be re-applied without restarting it. Most
	 * plugins re-apply by running their start-up again, which is what
	 * {@code refresh} defaults to; the XP tracker only redraws itself.
	 */
	private void add(Plugin plugin, Runnable apply, Runnable stop, Runnable refresh,
		Class<? extends Config> configClass, PluginPanel panel) {
		entries.add(new PluginEntry(plugin, apply, stop, refresh, configClass, panel));
	}

	public void addEnableListener(EnableListener listener) {
		listeners.add(listener);
	}

	/** The key manager the key-listening plugins register with. */
	/** The infobox column, so a self-test can put a box in it (--infobox-preview). */
	public net.runelite.client.plugins.infobox.InfoBoxManager getInfoBoxManager() {
		return infoBoxManager;
	}

	public KeyManager getKeyManager() {
		return keyManager;
	}

	public List<PluginEntry> getEntries() {
		return entries;
	}

	public PluginEntry getEntry(String id) {
		return entries.stream().filter(entry -> entry.id.equals(id)).findFirst().orElse(null);
	}

	public boolean isEnabled(PluginEntry entry) {
		String stored = configManager.getConfiguration(GROUP, entry.id);
		return stored == null ? entry.enabledByDefault : Boolean.parseBoolean(stored);
	}

	public void setEnabled(PluginEntry entry, boolean enabled) {
		configManager.setConfiguration(GROUP, entry.id, enabled);
		try {
			if (enabled) {
				eventBus.register(entry.plugin);
				entry.apply.run();
			} else {
				entry.stop.run();
				eventBus.unregister(entry.plugin);
			}
		} catch (RuntimeException ex) {
			System.err.println("Could not " + (enabled ? "start " : "stop ") + entry.name + ": " + ex);
		}

		for (EnableListener listener : listeners) {
			listener.onEnabledChanged(entry, enabled);
		}
	}

	public void applyEnabled() {
		// Steps 521 and 523: the bot's client runs one plugin and no other - its own
		// panel, which writes the status file the owner's window reads. Every other
		// plugin is made for a player to look at or click, and the bot has none.
		if (rt4.BotMode.isBot()) {
			int started = 0;
			for (PluginEntry entry : entries) {
				if (BOT_PLUGIN_ID.equals(entry.id)) {
					eventBus.register(entry.plugin);
					entry.apply.run();
					started++;
				}
			}
			System.out.println("Bot: this client runs its own panel plugin and no other ("
				+ started + " started, " + (entries.size() - started) + " left off)");
			return;
		}
		int on = 0;
		final StringBuilder off = new StringBuilder();
		for (PluginEntry entry : entries) {
			if (isEnabled(entry)) {
				eventBus.register(entry.plugin);
				entry.apply.run();
				on++;
			} else {
				off.append(off.length() == 0 ? "" : ", ").append(entry.id);
			}
		}
		// An audit of the shipped defaults, for verification runs: -D9lite.debugPlugins
		if (Boolean.getBoolean("9lite.debugPlugins")) {
			System.out.println("plugins: " + entries.size() + " descriptors, " + on + " on, "
				+ (entries.size() - on) + " off: " + off);
		}
	}

	@Subscribe
	private void onConfigChanged(ConfigChanged event) {
		for (PluginEntry entry : entries) {
			if (groupOf(entry.configClass).equals(event.getGroup()) && isEnabled(entry)) {
				entry.refresh.run();
			}
		}
	}

	static String groupOf(Class<? extends Config> configClass) {
		// A plugin without settings has no group; the config-changed check must
		// not fail on it.
		if (configClass == null) {
			return "";
		}
		ConfigGroup group = configClass.getAnnotation(ConfigGroup.class);
		return group == null ? configClass.getSimpleName() : group.value();
	}

	public static final class PluginEntry {
		private final Plugin plugin;
		private final Runnable apply;
		private final Runnable stop;
		/** Re-reads the settings of a plugin that must not be restarted. */
		private final Runnable refresh;
		private final Class<? extends Config> configClass;
		private final PluginPanel panel;
		private final String id;
		private final String name;
		private final String description;
		private final boolean enabledByDefault;
		/** The descriptor's search tags, which the plugin list searches too. */
		private final String[] tags;
		/** The descriptor's icon resource, or empty for the drawn one. */
		private final String iconPath;

		private PluginEntry(Plugin plugin, Runnable apply, Runnable stop, Runnable refresh,
			Class<? extends Config> configClass, PluginPanel panel) {
			this.plugin = plugin;
			this.apply = apply;
			this.stop = stop;
			this.refresh = refresh;
			this.configClass = configClass;
			this.panel = panel;

			PluginDescriptor descriptor = plugin.getClass().getAnnotation(PluginDescriptor.class);
			this.id = descriptor.configName();
			this.name = descriptor.name();
			this.description = descriptor.description();
			this.enabledByDefault = descriptor.enabledByDefault();
			this.tags = descriptor.tags();
			this.iconPath = descriptor.icon();
		}

		public String getId() {
			return id;
		}

		public String getName() {
			return name;
		}

		public String getDescription() {
			return description;
		}

		public Class<? extends Config> getConfigClass() {
			return configClass;
		}

		/** The descriptor's tags, which the plugin list's search box matches. */
		public String[] getTags() {
			return tags;
		}

		/**
		 * The plugin's icon, for its sidebar button and its row in the plugin
		 * list: the descriptor's resource when it names one, otherwise the icon
		 * 9Lite draws for this plugin.
		 */
		public BufferedImage getIcon() {
			return LiteIcons.forPlugin(id, iconPath);
		}

		public Plugin getPlugin() {
			return plugin;
		}

		/** The plugin's sidebar panel, or null for plugins driven only by settings. */
		public PluginPanel getPanel() {
			return panel;
		}
	}
}
