/*
 * 9Lite Attack Styles weapon interfaces (not RuneLite code).
 *
 * Style tables copied from 2009scape's
 * core/game/node/entity/combat/equipment/WeaponInterface.java. The server
 * picks one by the item config's weapon_interface field.
 */
package net.runelite.client.plugins.attackstyles;

import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.ACCURATE;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.AGGRESSIVE;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.CAST;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.CONTROLLED;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.DEFENSIVE;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.DEFENSIVE_CAST;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.LONG_RANGE;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.RANGE_ACCURATE;
import static net.runelite.client.plugins.attackstyles.AttackStylesData.Style.RAPID;

/** The 24 weapon interfaces in 2009scape's enum, by ordinal. */
enum WeaponInterface {
	UNARMED(ACCURATE, AGGRESSIVE, DEFENSIVE),
	STAFF(ACCURATE, AGGRESSIVE, DEFENSIVE, DEFENSIVE_CAST, CAST),
	AXE(ACCURATE, AGGRESSIVE, AGGRESSIVE, DEFENSIVE),
	SCEPTER(ACCURATE, AGGRESSIVE, DEFENSIVE),
	PICKAXE(ACCURATE, AGGRESSIVE, AGGRESSIVE, DEFENSIVE),
	SWORD_DAGGER(ACCURATE, AGGRESSIVE, AGGRESSIVE, DEFENSIVE),
	SCIMITAR(ACCURATE, AGGRESSIVE, CONTROLLED, DEFENSIVE),
	TWO_H_SWORD(ACCURATE, AGGRESSIVE, AGGRESSIVE, DEFENSIVE),
	MACE(ACCURATE, AGGRESSIVE, CONTROLLED, DEFENSIVE),
	CLAWS(ACCURATE, AGGRESSIVE, CONTROLLED, DEFENSIVE),
	WARHAMMER_MAUL(ACCURATE, AGGRESSIVE, DEFENSIVE),
	WHIP(ACCURATE, CONTROLLED, DEFENSIVE),
	FLOWERS(ACCURATE, AGGRESSIVE, DEFENSIVE),
	MUD_PIE(RANGE_ACCURATE, RAPID, LONG_RANGE),
	SPEAR(CONTROLLED, CONTROLLED, CONTROLLED, DEFENSIVE),
	HALBERD(CONTROLLED, AGGRESSIVE, DEFENSIVE),
	BOW(RANGE_ACCURATE, RAPID, LONG_RANGE),
	CROSSBOW(RANGE_ACCURATE, RAPID, LONG_RANGE),
	THROWN_WEAPONS(RANGE_ACCURATE, RAPID, LONG_RANGE),
	CHINCHOMPA(RANGE_ACCURATE, RAPID, LONG_RANGE),
	FIXED_DEVICE(RANGE_ACCURATE, AGGRESSIVE),
	SALAMANDER(AGGRESSIVE, RANGE_ACCURATE, DEFENSIVE_CAST),
	SCYTHE(ACCURATE, AGGRESSIVE, AGGRESSIVE, DEFENSIVE),
	IVANDIS_FLAIL(ACCURATE, AGGRESSIVE, DEFENSIVE);

	final AttackStylesData.Style[] styles;

	WeaponInterface(AttackStylesData.Style... styles) {
		this.styles = styles;
	}

	static WeaponInterface fromOrdinal(int ordinal) {
		final WeaponInterface[] values = values();
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : UNARMED;
	}
}
