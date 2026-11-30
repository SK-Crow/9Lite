/*
 * 9Lite tile adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.ItemLayer;
import net.runelite.api.Point;
import net.runelite.api.SceneTileModel;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WallObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * A tile built from RT4 scene coordinates. Only the parts the event bridge uses
 * are populated: location, plane and ground items. Locs and scene paint are not
 * wrapped yet.
 */
public final class Rt4Tile implements Tile {
	private final int plane;
	private final int sceneX;
	private final int sceneY;
	private final WorldPoint worldLocation;
	private final LocalPoint localLocation;
	private final List<TileItem> groundItems = new ArrayList<>(1);

	public Rt4Tile(int plane, int sceneX, int sceneY) {
		this.plane = plane;
		this.sceneX = sceneX;
		this.sceneY = sceneY;
		this.worldLocation = Rt4World.tile(plane, sceneX, sceneY);
		this.localLocation = new LocalPoint(sceneX * 128 + 64, sceneY * 128 + 64);
	}

	public void addGroundItem(TileItem item) {
		groundItems.add(item);
	}

	@Override
	public DecorativeObject getDecorativeObject() {
		return null;
	}

	@Override
	public GameObject[] getGameObjects() {
		return null;
	}

	@Override
	public ItemLayer getItemLayer() {
		return null;
	}

	@Override
	public GroundObject getGroundObject() {
		return null;
	}

	@Override
	public void setGroundObject(GroundObject groundObject) {
	}

	@Override
	public WallObject getWallObject() {
		return null;
	}

	@Override
	public SceneTilePaint getSceneTilePaint() {
		return null;
	}

	@Override
	public void setSceneTilePaint(SceneTilePaint paint) {
	}

	@Override
	public SceneTileModel getSceneTileModel() {
		return null;
	}

	@Override
	public void setSceneTileModel(SceneTileModel model) {
	}

	@Override
	public WorldPoint getWorldLocation() {
		return worldLocation;
	}

	@Override
	public Point getSceneLocation() {
		return new Point(sceneX, sceneY);
	}

	@Override
	public LocalPoint getLocalLocation() {
		return localLocation;
	}

	@Override
	public int getPlane() {
		return plane;
	}

	@Override
	public int getRenderLevel() {
		return plane;
	}

	@Override
	public List<TileItem> getGroundItems() {
		return groundItems;
	}

	@Override
	public Tile getBridge() {
		return null;
	}
}
