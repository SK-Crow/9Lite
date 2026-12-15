/*
 * 9Lite interact highlight config (not RuneLite code).
 *
 * RuneLite's InteractHighlightConfig is the behavioural reference: one section
 * per kind of thing (NPCs, players, objects, items), each with "Show on hover",
 * "Show on interact" and a colour for each state, plus a border width. NPCs
 * also have RuneLite's separate attack hover and attack colours. The keys,
 * names, positions and default colours are RuneLite's.
 *
 * One of its options is not offered here, because nothing in this client can
 * drive it (see docs/PROGRESS.md):
 *
 * - "Outline feather": it fades a model outline near its edges. These overlays
 *   outline a tile with drawn lines, where a feather has no meaning.
 *
 * The Players section is offered: RuneLite outlines a hovered or clicked player,
 * and the hull under the cursor says which player that is, exactly as it does
 * for NPCs.
 */
package net.runelite.client.plugins.interacthighlight;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(InteractHighlightConfig.GROUP)
public interface InteractHighlightConfig extends Config
{
	String GROUP = "interacthighlight";

	@ConfigSection(
		name = "NPCs",
		description = "Settings for NPC highlight.",
		position = 0
	)
	String npcSection = "npcSection";

	@ConfigItem(
		keyName = "npcShowHover",
		name = "Show on hover",
		description = "Outline NPCs when hovered.",
		position = 1,
		section = npcSection
	)
	default boolean npcShowHover()
	{
		return true;
	}

	@ConfigItem(
		keyName = "npcShowInteract",
		name = "Show on interact",
		description = "Outline NPCs when interacted.",
		position = 2,
		section = npcSection
	)
	default boolean npcShowInteract()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "npcHoverHighlightColor",
		name = "NPC hover",
		description = "The color of the hover outline for NPCs.",
		position = 3,
		section = npcSection
	)
	default Color npcHoverHighlightColor()
	{
		return new Color(0x90FFFF00, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "npcAttackHoverHighlightColor",
		name = "NPC attack hover",
		description = "The color of the attack hover outline for NPCs.",
		position = 4,
		section = npcSection
	)
	default Color npcAttackHoverHighlightColor()
	{
		return new Color(0x90FFFF00, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "npcInteractHighlightColor",
		name = "NPC interact",
		description = "The color of the target outline for NPCs.",
		position = 5,
		section = npcSection
	)
	default Color npcInteractHighlightColor()
	{
		return new Color(0x90FF0000, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "npcAttackHighlightColor",
		name = "NPC attack",
		description = "The color of the outline on attacked NPCs.",
		position = 6,
		section = npcSection
	)
	default Color npcAttackHighlightColor()
	{
		return new Color(0x90FF0000, true);
	}

	@ConfigSection(
		name = "Players",
		description = "Settings for player highlight.",
		position = 1
	)
	String playerSection = "playerSection";

	@ConfigItem(
		keyName = "playerShowHover",
		name = "Show on hover",
		description = "Outline players when hovered.",
		position = 1,
		section = playerSection
	)
	default boolean playerShowHover()
	{
		return true;
	}

	@ConfigItem(
		keyName = "playerShowInteract",
		name = "Show on interact",
		description = "Outline players when interacted.",
		position = 2,
		section = playerSection
	)
	default boolean playerShowInteract()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "playerHoverHighlightColor",
		name = "Player hover",
		description = "The color of the hover outline for players.",
		position = 4,
		section = playerSection
	)
	default Color playerHoverHighlightColor()
	{
		return new Color(0x9000FFFF, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "playerInteractHighlightColor",
		name = "Player interact",
		description = "The color of the target outline for players.",
		position = 6,
		section = playerSection
	)
	default Color playerInteractHighlightColor()
	{
		return new Color(0x90FF0000, true);
	}

	@ConfigSection(
		name = "Objects",
		description = "Settings for object highlight.",
		position = 2
	)
	String objectSection = "objectSection";

	@ConfigItem(
		keyName = "objectShowHover",
		name = "Show on hover",
		description = "Outline objects when hovered.",
		position = 1,
		section = objectSection
	)
	default boolean objectShowHover()
	{
		return true;
	}

	@ConfigItem(
		keyName = "objectShowInteract",
		name = "Show on interact",
		description = "Outline objects when interacted.",
		position = 2,
		section = objectSection
	)
	default boolean objectShowInteract()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "objectHoverHighlightColor",
		name = "Object hover",
		description = "The color of the hover outline for objects.",
		position = 4,
		section = objectSection
	)
	default Color objectHoverHighlightColor()
	{
		return new Color(0x9000FFFF, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "objectInteractHighlightColor",
		name = "Object interact",
		description = "The color of the target outline for objects.",
		position = 6,
		section = objectSection
	)
	default Color objectInteractHighlightColor()
	{
		return new Color(0x90FF0000, true);
	}

	@ConfigSection(
		name = "Items",
		description = "Settings for item highlight.",
		position = 3
	)
	String itemSection = "itemSection";

	@ConfigItem(
		keyName = "itemShowHover",
		name = "Show on hover",
		description = "Outline items when hovered.",
		position = 1,
		section = itemSection
	)
	default boolean itemShowHover()
	{
		return true;
	}

	@ConfigItem(
		keyName = "itemShowInteract",
		name = "Show on interact",
		description = "Outline items when interacted.",
		position = 2,
		section = itemSection
	)
	default boolean itemShowInteract()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "itemHoverHighlightColor",
		name = "Item hover",
		description = "The color of the hover outline for items.",
		position = 4,
		section = itemSection
	)
	default Color itemHoverHighlightColor()
	{
		return new Color(0x9000FFFF, true);
	}

	@Alpha
	@ConfigItem(
		keyName = "itemInteractHighlightColor",
		name = "Item interact",
		description = "The color of the target outline for items.",
		position = 6,
		section = itemSection
	)
	default Color itemInteractHighlightColor()
	{
		return new Color(0x90FF0000, true);
	}

	@Range(min = 1, max = 8)
	@ConfigItem(
		keyName = "borderWidth",
		name = "Border width",
		description = "Width of the outlined border.",
		position = 7
	)
	default int borderWidth()
	{
		return 2;
	}
}
