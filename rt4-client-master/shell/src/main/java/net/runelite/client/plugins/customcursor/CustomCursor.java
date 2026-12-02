/*
 * 9Lite custom cursor choices (not RuneLite code).
 *
 * RuneLite's CustomCursor enum lists a set of cursor pictures it ships as PNGs.
 * Those pictures are not ours to copy (the RS3 ones are Jagex artwork), so each
 * choice here is an item in the game cache instead: the icon the client already
 * draws in the backpack is used as the cursor, which keeps the plugin free of
 * new artwork and makes the names mean exactly the item that appears.
 *
 * RuneLite's "Equipped weapon" and "Custom Image" are not offered: the 2009
 * client does not keep a worn-items container this build can read, and there is
 * no image picker here; the config panel's drop-down is the whole of the option,
 * as in RuneLite.
 */
package net.runelite.client.plugins.customcursor;

public enum CustomCursor
{
	NONE("None", -1),
	DRAGON_DAGGER("Dragon dagger", 1215),
	DRAGON_DAGGER_POISON("Dragon dagger (p)", 1231),
	TROUT("Trout", 335),
	DRAGON_SCIMITAR("Dragon scimitar", 4587);

	private final String name;
	private final int itemId;

	CustomCursor(String name, int itemId)
	{
		this.name = name;
		this.itemId = itemId;
	}

	public String getName()
	{
		return name;
	}

	/** The item whose icon is the cursor, or -1 for the normal cursor. */
	public int getItemId()
	{
		return itemId;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
