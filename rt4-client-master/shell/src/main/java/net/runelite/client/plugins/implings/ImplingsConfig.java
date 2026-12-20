/*
 * 9Lite Implings plugin config (not RuneLite code).
 *
 * Uses the RuneLite config group, keys, labels and defaults for the ten
 * impling types in 2009scape, and for the minimap name option. 2009scape has
 * no lucky or crystal implings, so their options are left out. It also has no
 * static Puro spawn map, so the spawn options are left out too.
 */
package net.runelite.client.plugins.implings;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ImplingsConfig.GROUP)
public interface ImplingsConfig extends Config
{
	String GROUP = "implings";

	enum ImplingMode
	{
		NONE,
		HIGHLIGHT,
		NOTIFY
	}

	@ConfigItem(keyName = "showbaby", name = "Baby implings",
		description = "Show or notify for baby implings.", position = 1)
	default ImplingMode showBaby()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "babyColor", name = "Baby impling color",
		description = "Color for baby implings.", position = 2)
	default Color getBabyColor()
	{
		return new Color(177, 143, 179);
	}

	@ConfigItem(keyName = "showyoung", name = "Young implings",
		description = "Show or notify for young implings.", position = 3)
	default ImplingMode showYoung()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "youngColor", name = "Young impling color",
		description = "Color for young implings.", position = 4)
	default Color getYoungColor()
	{
		return new Color(175, 164, 136);
	}

	@ConfigItem(keyName = "showgourmet", name = "Gourmet implings",
		description = "Show or notify for gourmet implings.", position = 5)
	default ImplingMode showGourmet()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "gourmetColor", name = "Gourmet impling color",
		description = "Color for gourmet implings.", position = 6)
	default Color getGourmetColor()
	{
		return new Color(169, 131, 98);
	}

	@ConfigItem(keyName = "showearth", name = "Earth implings",
		description = "Show or notify for earth implings.", position = 7)
	default ImplingMode showEarth()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "earthColor", name = "Earth impling color",
		description = "Color for earth implings.", position = 8)
	default Color getEarthColor()
	{
		return new Color(62, 86, 64);
	}

	@ConfigItem(keyName = "showessence", name = "Essence implings",
		description = "Show or notify for essence implings.", position = 9)
	default ImplingMode showEssence()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "essenceColor", name = "Essence impling color",
		description = "Color for essence implings.", position = 10)
	default Color getEssenceColor()
	{
		return new Color(32, 89, 90);
	}

	@ConfigItem(keyName = "showeclectic", name = "Eclectic implings",
		description = "Show or notify for eclectic implings.", position = 11)
	default ImplingMode showEclectic()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "eclecticColor", name = "Eclectic impling color",
		description = "Color for eclectic implings.", position = 12)
	default Color getEclecticColor()
	{
		return new Color(145, 155, 69);
	}

	@ConfigItem(keyName = "shownature", name = "Nature implings",
		description = "Show or notify for nature implings.", position = 13)
	default ImplingMode showNature()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "natureColor", name = "Nature impling color",
		description = "Color for nature implings.", position = 14)
	default Color getNatureColor()
	{
		return new Color(92, 138, 95);
	}

	@ConfigItem(keyName = "showmagpie", name = "Magpie implings",
		description = "Show or notify for magpie implings.", position = 15)
	default ImplingMode showMagpie()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "magpieColor", name = "Magpie impling color",
		description = "Color for magpie implings.", position = 16)
	default Color getMagpieColor()
	{
		return new Color(142, 142, 19);
	}

	@ConfigItem(keyName = "showninja", name = "Ninja implings",
		description = "Show or notify for ninja implings.", position = 17)
	default ImplingMode showNinja()
	{
		return ImplingMode.NONE;
	}

	@Alpha
	@ConfigItem(keyName = "ninjaColor", name = "Ninja impling color",
		description = "Color for ninja implings.", position = 18)
	default Color getNinjaColor()
	{
		return new Color(71, 70, 75);
	}

	@ConfigItem(keyName = "showdragon", name = "Dragon implings",
		description = "Show or notify for dragon implings.", position = 21)
	default ImplingMode showDragon()
	{
		return ImplingMode.HIGHLIGHT;
	}

	@Alpha
	@ConfigItem(keyName = "dragonColor", name = "Dragon impling color",
		description = "Color for dragon implings.", position = 22)
	default Color getDragonColor()
	{
		return new Color(210, 85, 75);
	}

	@ConfigItem(keyName = "showname", name = "Show name on minimap",
		description = "Show the name of highlighted implings on the minimap.", position = 27)
	default boolean showName()
	{
		return false;
	}
}
