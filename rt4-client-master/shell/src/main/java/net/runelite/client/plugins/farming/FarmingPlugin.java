/*
 * 9Lite farming plugin (not RuneLite code).
 *
 * RuneLite keeps farming in the sidebar, as a tab of its Time Tracking panel,
 * rather than in the game view: there is no farming overlay to port. This plugin
 * is therefore a thin owner of {@link FarmingPanel} - the plugin is on when the
 * navigation entry is, and the panel lists the patches.
 *
 * Where the numbers come from: the client already holds every patch's varbit -
 * the server writes them and `VarpDomain` decodes them, so the tracker only
 * reads (`rt4.FarmingData` has the ids and the states). A patch holds
 * `firstState + stage`, one stage every `stageMinutes(kind)` minutes, so the
 * time left is (stages - stage) x those minutes. 2009scape syncs growth to
 * five-minute boundaries, which can make a stage arrive a little early; the
 * countdown is therefore approximate to within one cycle.
 *
 * The patch-type pages are here (step 662): All, Herb, Tree, Fruit, Special,
 * Flower, Allotment, Bush and Hops. Attunement is here too (step 663): **Only
 * show clicked patches** filters to the patches and bins the player clicked.
 * The nearby list, compost and protection are here too (step 733): the panel
 * puts the patches of the player's map square under a "Nearby" heading, and
 * this plugin learns a patch's compost and gardener protection from the game's
 * own messages after the player clicks the patch or its farmer.
 *
 * Not shown yet: RuneLite's "next growth tick" header, because the five-minute
 * tick is the server's and the client is not told when it lands.
 */
package net.runelite.client.plugins.farming;

import java.util.Locale;
import net.runelite.api.ChatMessageType;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import rt4.Component;
import rt4.ComponentPointer;
import rt4.HashTableIterator;
import rt4.InterfaceList;
import rt4.LocType;
import rt4.LocTypeList;
import rt4.Node;

@PluginDescriptor(
	name = "Farming",
	description = "Show the crops in your farming patches and when they grow",
	tags = {"farming", "patches", "crops", "timers"},
	configName = FarmingConfig.GROUP,
	// RuneLite keeps farming in its Time Tracking panel, and the button for that
	// panel is this watch. Copied byte-for-byte from
	// runelite-master/.../timetracking/watch.png (BSD-2-Clause, recorded in
	// docs/THIRD_PARTY.md), so the sidebar button is RuneLite's artwork instead
	// of the drawn plug.
	icon = "/net/runelite/client/plugins/farming/watch.png"
)
public final class FarmingPlugin extends Plugin {
	/** How long a clicked patch or farmer stays the target of the next message. */
	private static final long ACTION_TIMEOUT_MS = 30_000L;

	private final FarmingPanel panel;

	/** The patch varbit last clicked, and when, so a chat line can be matched to it. */
	private int lastPatchVarbit = -1;
	private long lastPatchAt;
	/** The farmer NPC and Pay option last clicked, so the payment line can be matched. */
	private int lastFarmerNpc = -1;
	private String lastFarmerOption = "";
	private long lastFarmerAt;
	/** The payment dialogue text last handled, so a repeated tick does not rewrite it. */
	private String lastPaymentDialogue = "";

	public FarmingPlugin(ConfigManager configManager) {
		this.panel = new FarmingPanel(configManager);
	}

	@Override
	public void startUp() {
		panel.refresh();
	}

	@Override
	public void shutDown() {
		lastPatchVarbit = -1;
		lastFarmerNpc = -1;
		lastPaymentDialogue = "";
	}

	/**
	 * RuneLite's attunement: the patch you click is the patch the tracker keeps.
	 * A farming patch object carries its patch's varbit, so the varbit is read
	 * from the clicked object's definition, as 2009scape's own `forObjectID` does.
	 * The click is also remembered so the next compost/inspect message can be
	 * attached to that patch; a farmer's Pay option is remembered for the same
	 * reason.
	 */
	@Subscribe
	private void onMenuOptionClicked(MenuOptionClicked event) {
		final MenuEntry entry = event.getMenuEntry();
		if (entry == null) {
			return;
		}
		final String option = entry.getOption() == null ? "" : entry.getOption();
		final NPC npc = entry.getNpc();
		if (npc != null && option.toLowerCase(Locale.ROOT).startsWith("pay")) {
			lastFarmerNpc = npc.getId();
			lastFarmerOption = option;
			lastFarmerAt = System.currentTimeMillis();
		}
		if (!isObjectAction(entry.getType())) {
			return;
		}
		final LocType type = LocTypeList.get(entry.getIdentifier());
		if (type == null) {
			return;
		}
		final int varbit = type.getVarbit();
		if (varbit >= 0 && FarmingData.isTrackedVarbit(varbit)) {
			panel.markAttuned(varbit);
			lastPatchVarbit = varbit;
			lastPatchAt = System.currentTimeMillis();
		}
	}

	/** Learns compost and protection from the game's own patch and farmer messages. */
	@Subscribe
	private void onChatMessage(ChatMessage event) {
		final ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
			&& type != ChatMessageType.MESBOX) {
			return;
		}
		final String message = event.getMessage();
		if (message == null) {
			return;
		}
		final long now = System.currentTimeMillis();
		final boolean havePatch = lastPatchVarbit >= 0 && now - lastPatchAt <= ACTION_TIMEOUT_MS;
		if (FarmingExtras.isClearedMessage(message)) {
			if (havePatch) {
				panel.clearExtras(lastPatchVarbit);
			}
			return;
		}
		final String compost = FarmingExtras.compostFromMessage(message);
		if (compost != null && havePatch) {
			panel.setCompost(lastPatchVarbit, compost);
		}
		if (FarmingExtras.isInspectProtectedMessage(message) && havePatch) {
			panel.setProtected(lastPatchVarbit, true);
		}
		if (FarmingExtras.isPaymentMessage(message)) {
			protectFarmerPatch(now);
		}
	}

	/**
	 * Reads the open NPC dialogue box for the farmer's payment line. 2009scape
	 * draws that line in interface 241-248, not in chat, so RuneLite's payment
	 * tracker reads the chatbox component; this does the same.
	 */
	@Subscribe
	private void onGameTick(GameTick event) {
		final String dialogue = npcDialogueText();
		if (dialogue.isEmpty()) {
			lastPaymentDialogue = "";
			return;
		}
		if (!FarmingExtras.isPaymentMessage(dialogue)) {
			lastPaymentDialogue = "";
			return;
		}
		if (dialogue.equals(lastPaymentDialogue)) {
			return;
		}
		lastPaymentDialogue = dialogue;
		protectFarmerPatch(System.currentTimeMillis());
	}

	private String npcDialogueText() {
		// 2009scape: 240 + line count for an NPC dialogue, plus 4 when the
		// continue button is hidden; the lines are children 4 to 7. Read the
		// loaded components directly so a closed dialogue does not load one.
		final Component[][] all = InterfaceList.components;
		if (all == null) {
			return "";
		}
		for (int interfaceId = 241; interfaceId <= 248 && interfaceId < all.length; interfaceId++) {
			if (!isInterfaceOpen(interfaceId)) {
				continue;
			}
			final Component[] children = all[interfaceId];
			if (children == null) {
				continue;
			}
			final StringBuilder text = new StringBuilder();
			for (int child = 4; child <= 7 && child < children.length; child++) {
				final Component component = children[child];
				if (component == null || component.text == null) {
					continue;
				}
				if (text.length() > 0) {
					text.append(' ');
				}
				text.append(stripTags(component.text.toString()));
			}
			if (text.length() > 0) {
				return text.toString().trim();
			}
		}
		return "";
	}

	/** Whether the server still has this interface open in the chatbox. */
	private static boolean isInterfaceOpen(int interfaceId) {
		if (InterfaceList.openInterfaces == null) {
			return false;
		}
		final HashTableIterator iterator = new HashTableIterator(InterfaceList.openInterfaces);
		for (Node node = iterator.first(); node != null; node = iterator.next()) {
			if (node instanceof ComponentPointer && ((ComponentPointer) node).interfaceId == interfaceId) {
				return true;
			}
		}
		return false;
	}

	private static String stripTags(String text) {
		String out = text.replace("<br>", " ");
		while (true) {
			final int open = out.indexOf('<');
			if (open < 0) {
				break;
			}
			final int close = out.indexOf('>', open);
			if (close < 0) {
				break;
			}
			out = out.substring(0, open) + out.substring(close + 1);
		}
		return out;
	}

	/** Marks the recently clicked farmer's patch as protected, if the click is fresh. */
	private void protectFarmerPatch(long now) {
		if (lastFarmerNpc < 0 || now - lastFarmerAt > ACTION_TIMEOUT_MS) {
			return;
		}
		final int varbit = FarmingExtras.farmerPatchVarbit(lastFarmerNpc, lastFarmerOption);
		if (varbit >= 0) {
			panel.setProtected(varbit, true);
		}
	}

	private static boolean isObjectAction(MenuAction action) {
		return action == MenuAction.GAME_OBJECT_FIRST_OPTION
			|| action == MenuAction.GAME_OBJECT_SECOND_OPTION
			|| action == MenuAction.GAME_OBJECT_THIRD_OPTION
			|| action == MenuAction.GAME_OBJECT_FOURTH_OPTION
			|| action == MenuAction.GAME_OBJECT_FIFTH_OPTION
			|| action == MenuAction.EXAMINE_OBJECT
			|| action == MenuAction.ITEM_USE_ON_GAME_OBJECT;
	}

	/** The sidebar panel this plugin puts its patches in. */
	public FarmingPanel getPanel() {
		return panel;
	}
}
