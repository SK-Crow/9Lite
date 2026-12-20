/*
 * 9Lite Virtual Levels plugin (not RuneLite code).
 *
 * RuneLite's VirtualLevelsPlugin is the behavioural reference: it shows the
 * virtual level (from the skill's experience, up to 126) in place of the base
 * level on the skills tab and, when "Virtual total level" is on, counts those
 * levels in the skill total. It is off by default like RuneLite's plugin.
 *
 * This client's skills tab is built from CS2 scripts rather than OSRS's skill
 * tab callbacks. Script 532 writes each base level (and receives the value
 * through rt4.PlayerSkillXpTable's getSkillActual opcode), and script 544 sums
 * the levels for the "Total level: N" text. The client asks the shell for those
 * two values through LiteHooks, and this plugin sets the static gate the shell
 * answers from.
 */
package net.runelite.client.plugins.virtuallevels;

import java.io.File;
import net.runelite.api.Experience;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.lite.LiteVirtualLevels;
import rt4.LiteHooks;

@PluginDescriptor(
	name = "Virtual Levels",
	description = "Shows virtual levels (beyond 99) and virtual skill total on the skills tab.",
	configName = VirtualLevelsConfig.GROUP,
	tags = {"skill", "total", "max"},
	enabledByDefault = false
)
public final class VirtualLevelsPlugin extends Plugin
{
	private final ConfigManager configManager;

	public VirtualLevelsPlugin(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	@Override
	public void startUp()
	{
		reloadSettings();
	}

	@Override
	public void shutDown()
	{
		LiteVirtualLevels.set(false, LiteVirtualLevels.virtualTotal());
	}

	/** Re-reads the option and updates the gate; also the config-change callback. */
	public void reloadSettings()
	{
		boolean countTotal = true;
		if (configManager != null)
		{
			final VirtualLevelsConfig config = configManager.getConfig(VirtualLevelsConfig.class);
			if (config != null)
			{
				countTotal = config.virtualTotalLevel();
			}
		}
		LiteVirtualLevels.set(true, countTotal);
	}

	/** Headless checks for --virtual-levels-test: defaults, formula, levels, total, refresh. */
	public static String virtualLevelsTestSummary()
	{
		final File file = new File("9lite-virtual-levels-test.json");
		file.delete();
		try
		{
			final ConfigManager configManager = new ConfigManager(file);
			final VirtualLevelsConfig config = configManager.getConfig(VirtualLevelsConfig.class);

			final boolean defaults = config.virtualTotalLevel()
				&& VirtualLevelsConfig.GROUP.equals("virtuallevels")
				&& "virtualTotalLevel".equals(keyName("virtualTotalLevel"))
				&& "Virtual total level".equals(annotationName("virtualTotalLevel"))
				&& "Count virtual levels towards total level.".equals(annotationDescription("virtualTotalLevel"));

			final int xp99 = Experience.getXpForLevel(Experience.MAX_REAL_LEVEL);
			final int xp100 = Experience.getXpForLevel(100);
			final int xp126 = Experience.getXpForLevel(Experience.MAX_VIRT_LEVEL);
			final boolean formula = Experience.getLevelForXp(0) == 1
				&& xp99 == 13_034_431
				&& Experience.getLevelForXp(xp99) == 99
				&& Experience.getLevelForXp(xp99 + 1) == 99
				&& Experience.getLevelForXp(xp100) == 100
				&& Experience.getLevelForXp(xp100 - 1) == 99
				&& Experience.getLevelForXp(xp126) == 126
				&& Experience.getLevelForXp(200_000_000) == 126;

			final VirtualLevelsPlugin plugin = new VirtualLevelsPlugin(configManager);
			plugin.shutDown();
			final int offRevision = LiteHooks.skillTabRevision();
			final boolean off = LiteVirtualLevels.skillTabLevel(0, 99, xp100) == 99
				&& LiteVirtualLevels.skillTabTotalLevel(0, 99, xp100) == 99;

			plugin.startUp();
			final int onRevision = LiteHooks.skillTabRevision();
			final boolean enabled = LiteVirtualLevels.enabled() && LiteVirtualLevels.virtualTotal();
			final boolean level = LiteVirtualLevels.skillTabLevel(0, 99, xp100) == 100
				&& LiteVirtualLevels.skillTabLevel(0, 99, 200_000_000) == 126
				&& LiteVirtualLevels.skillTabLevel(3, 1, 0) == 1
				&& LiteVirtualLevels.skillTabLevel(24, 1, 200_000_000) == 1;

			final boolean total = LiteVirtualLevels.skillTabTotalLevel(0, 99, xp100) == 100
				&& LiteVirtualLevels.skillTabTotalLevel(0, 99, 200_000_000) == 126;

			configManager.setConfiguration(VirtualLevelsConfig.GROUP, "virtualTotalLevel", false);
			plugin.reloadSettings();
			final int offTotalRevision = LiteHooks.skillTabRevision();
			final boolean totalOff = LiteVirtualLevels.skillTabLevel(0, 99, xp100) == 100
				&& LiteVirtualLevels.skillTabTotalLevel(0, 99, xp100) == 99
				&& !LiteVirtualLevels.virtualTotal();

			plugin.reloadSettings();
			final boolean refresh = onRevision > offRevision
				&& offTotalRevision > onRevision
				&& LiteHooks.skillTabRevision() == offTotalRevision;

			plugin.shutDown();
			final boolean stopped = !LiteVirtualLevels.enabled()
				&& LiteVirtualLevels.skillTabLevel(0, 99, xp100) == 99
				&& LiteVirtualLevels.skillTabTotalLevel(0, 99, xp100) == 99;

			plugin.startUp();
			final boolean configApplied = LiteVirtualLevels.enabled() && !LiteVirtualLevels.virtualTotal();
			plugin.shutDown();

			return "defaults=" + defaults + " formula=" + formula + " off=" + off
				+ " enabled=" + enabled + " level=" + level + " total=" + total
				+ " totalOff=" + totalOff + " refresh=" + refresh
				+ " stopped=" + stopped + " configApplied=" + configApplied;
		}
		finally
		{
			file.delete();
		}
	}

	private static ConfigItem item(String method)
	{
		try
		{
			return VirtualLevelsConfig.class.getMethod(method).getAnnotation(ConfigItem.class);
		}
		catch (NoSuchMethodException ex)
		{
			return null;
		}
	}

	private static String keyName(String method)
	{
		final ConfigItem item = item(method);
		return item == null ? "" : item.keyName();
	}

	private static String annotationName(String method)
	{
		final ConfigItem item = item(method);
		return item == null ? "" : item.name();
	}

	private static String annotationDescription(String method)
	{
		final ConfigItem item = item(method);
		return item == null ? "" : item.description();
	}
}
