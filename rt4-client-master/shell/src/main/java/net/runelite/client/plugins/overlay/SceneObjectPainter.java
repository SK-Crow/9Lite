/*
 * 9Lite overlay scene-object hook (not RuneLite code).
 */
package net.runelite.client.plugins.overlay;

/**
 * A plugin that puts real models into the game scene, the way RuneLite's
 * plugins spawn {@code RuneLiteObject}s.
 *
 * <p>Called once per frame on the game thread, after the client has added its
 * own players, NPCs, projectiles and spot animations to the scene and before it
 * draws. RT4's scene keeps those additions in a temporary list that is cleared
 * every frame, so a model that should stay must be added again every frame;
 * that is also what makes removal as simple as not adding it.</p>
 */
public interface SceneObjectPainter {
	void addSceneObjects();
}
