/*
 * 9Lite boost infobox (not RuneLite code).
 *
 * RuneLite's BoostIndicator: one box per boosted skill, the skill's own icon and
 * the boosted level under it, green while the boost holds, yellow at or under
 * RuneLite's threshold and red for a drain. This is that box; the level it reads
 * comes from the stat updates the plugin already tracks.
 */
package net.runelite.client.plugins.boosts;

import java.awt.Color;
import net.runelite.api.Skill;
import net.runelite.client.plugins.infobox.InfoBox;
import net.runelite.client.plugins.infobox.InfoBoxPriority;
import net.runelite.client.ui.SkillSprites;
import rt4.Sprite;

final class BoostIndicator extends InfoBox {
	private static final Color BOOSTED_COLOR = Color.GREEN;
	private static final Color NEARLY_GONE_COLOR = Color.YELLOW;
	private static final Color DRAINED_COLOR = new Color(238, 51, 51);

	private final Skill skill;
	private final BoostsPlugin plugin;

	BoostIndicator(Skill skill, BoostsPlugin plugin) {
		this.skill = skill;
		this.plugin = plugin;
		setTooltip(skill.getName() + " boost");
		setPriority(InfoBoxPriority.HIGH);
	}

	@Override
	public Sprite getImage() {
		return SkillSprites.overlay(skill);
	}

	@Override
	public String getText() {
		final int boosted = plugin.boostedLevel(skill);
		final int base = plugin.baseLevel(skill);
		if (boosted < 0 || base < 0) {
			return "";
		}
		if (!plugin.config().useRelativeBoost()) {
			return String.valueOf(boosted);
		}
		final int boost = boosted - base;
		return (boost > 0 ? "+" : "") + boost;
	}

	@Override
	public Color getTextColor() {
		final int boosted = plugin.boostedLevel(skill);
		final int base = plugin.baseLevel(skill);
		if (boosted < 0 || base < 0) {
			return BOOSTED_COLOR;
		}
		if (boosted < base) {
			return DRAINED_COLOR;
		}
		return boosted - base <= plugin.config().boostThreshold() ? NEARLY_GONE_COLOR : BOOSTED_COLOR;
	}

	@Override
	public boolean render() {
		final int boosted = plugin.boostedLevel(skill);
		final int base = plugin.baseLevel(skill);
		return plugin.config().displayInfoboxes()
			&& plugin.showsSkill(skill)
			&& boosted >= 0 && base >= 0 && boosted != base;
	}

	@Override
	public String getName() {
		return "Boost " + skill.getName();
	}
}
