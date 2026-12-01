/*
 * 9Lite minimap overlay hook (not RuneLite code).
 *
 * RuneLite's minimap overlays run in their own pass, after the minimap sprite
 * is drawn. The client draws its HUD in a different order - the plugin overlays
 * at `LiteHooks.drawOverlays()` come before `MiniMap.render` - so a plugin that
 * puts something on the minimap registers here instead and is painted by the
 * second pass, right after the map itself.
 */
package net.runelite.client.plugins.overlay;

/** A plugin that draws over the minimap. */
public interface MinimapPainter {
	/** Called after the minimap is drawn, with the canvas clip released. */
	void paintMinimap(OverlayGraphics graphics);
}
