/*
 * 9Lite entity hider plugin (not RuneLite code).
 *
 * RuneLite's entityhider: the client asks whether an actor should be drawn and
 * the plugin answers from its config. Here the client asks
 * {@link LiteHooks#hideEntity} from the scene's own add loops, so a hidden actor
 * is never put in the scene at all - it is not drawn, nothing is under the cursor
 * where it stands, and it gets no overhead icons, which is RuneLite's "hide"
 * rather than a transparent model.
 *
 * The answers are the three options in {@link EntityHiderConfig}. The client
 * hands over its own actor objects, {@code rt4.Player} and {@code rt4.Npc}; the
 * local player is {@code PlayerList.self}, which is how "Hide local player"
 * keeps apart from "Hide others".
 */
package net.runelite.client.plugins.entityhider;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteEntityHider;
import rt4.Npc;
import rt4.Player;
import rt4.PlayerList;

@PluginDescriptor(
	enabledByDefault = false,
	name = "Entity Hider",
	description = "Hide other players and/or NPCs",
	tags = {"npcs", "players", "pvp", "overlay"},
	configName = EntityHiderConfig.GROUP
)
public final class EntityHiderPlugin extends Plugin implements LiteEntityHider.Hider {
	private final ConfigManager configManager;

	public EntityHiderPlugin(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public void startUp() {
		LiteEntityHider.add(this);
	}

	@Override
	public void shutDown() {
		LiteEntityHider.remove(this);
	}

	private EntityHiderConfig config() {
		return configManager.getConfig(EntityHiderConfig.class);
	}

	@Override
	public boolean hide(Object entity) {
		final EntityHiderConfig config = config();
		if (entity instanceof Player) {
			if (entity == PlayerList.self) {
				return config.hideLocalPlayer();
			}
			return config.hideOthers();
		}
		if (entity instanceof Npc) {
			return config.hideNPCs();
		}
		return false;
	}
}
