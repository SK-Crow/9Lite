/*
 * 9Lite NPC adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.IterableHashTable;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Node;
import net.runelite.api.NpcOverrides;
import net.runelite.api.Point;
import net.runelite.api.SpritePixels;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;

/**
 * An NPC snapshot taken from RT4's NPC array. Coordinates, name and combat
 * level are copied when the event fires, so a pending despawn cannot see a
 * cleared slot. Combat state (health, interactions, spot animations) is not
 * bridged yet.
 */
public final class Rt4Npc implements NPC {
	private final int index;
	private final int id;
	private final String name;
	private final int combatLevel;
	private final WorldPoint worldLocation;
	private final LocalPoint localLocation;
	private final int animation;
	private final int orientation;

	public Rt4Npc(rt4.Npc npc, int index) {
		this.index = index;
		this.id = npc.type.id;
		this.name = npc.type.name == null ? "" : npc.type.name.toString();
		this.combatLevel = npc.type.combatLevel;
		this.worldLocation = Rt4World.fine(rt4.Player.plane, npc.xFine, npc.yFine);
		this.localLocation = new LocalPoint(npc.xFine, npc.yFine);
		this.animation = npc.seqId;
		this.orientation = npc.currentAngle;
	}

	@Override
	public int getId() {
		return id;
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public int getCombatLevel() {
		return combatLevel;
	}

	@Override
	public int getIndex() {
		return index;
	}

	@Override
	public NPCComposition getComposition() {
		return null;
	}

	@Override
	public NPCComposition getTransformedComposition() {
		return null;
	}

	@Override
	public NpcOverrides getModelOverrides() {
		return null;
	}

	@Override
	public NpcOverrides getChatheadOverrides() {
		return null;
	}

	@Override
	public int[] getOverheadArchiveIds() {
		return null;
	}

	@Override
	public short[] getOverheadSpriteIds() {
		return null;
	}

	@Override
	public WorldPoint getWorldLocation() {
		return worldLocation;
	}

	@Override
	public LocalPoint getLocalLocation() {
		return localLocation;
	}

	@Override
	public int getAnimation() {
		return animation;
	}

	@Override
	public int getOrientation() {
		return orientation;
	}

	@Override
	public int getCurrentOrientation() {
		return orientation;
	}

	@Override
	public WorldView getWorldView() {
		return null;
	}

	@Override
	public LocalPoint getCameraFocus() {
		return localLocation;
	}

	@Override
	public boolean isInteracting() {
		return false;
	}

	@Override
	public Actor getInteracting() {
		return null;
	}

	@Override
	public int getHealthRatio() {
		return 0;
	}

	@Override
	public int getHealthScale() {
		return 0;
	}

	@Override
	public int getPoseAnimation() {
		return 0;
	}

	@Override
	public void setPoseAnimation(int animation) {
	}

	@Override
	public int getPoseAnimationFrame() {
		return 0;
	}

	@Override
	public void setPoseAnimationFrame(int frame) {
	}

	@Override
	public int getIdlePoseAnimation() {
		return 0;
	}

	@Override
	public void setIdlePoseAnimation(int animation) {
	}

	@Override
	public int getIdleRotateLeft() {
		return 0;
	}

	@Override
	public void setIdleRotateLeft(int animationID) {
	}

	@Override
	public int getIdleRotateRight() {
		return 0;
	}

	@Override
	public void setIdleRotateRight(int animationID) {
	}

	@Override
	public int getWalkAnimation() {
		return 0;
	}

	@Override
	public void setWalkAnimation(int animationID) {
	}

	@Override
	public int getWalkRotateLeft() {
		return 0;
	}

	@Override
	public void setWalkRotateLeft(int animationID) {
	}

	@Override
	public int getWalkRotateRight() {
		return 0;
	}

	@Override
	public void setWalkRotateRight(int animationID) {
	}

	@Override
	public int getWalkRotate180() {
		return 0;
	}

	@Override
	public void setWalkRotate180(int animationID) {
	}

	@Override
	public int getRunAnimation() {
		return 0;
	}

	@Override
	public void setRunAnimation(int animationID) {
	}

	@Override
	public void setAnimation(int animation) {
	}

	@Override
	public int getAnimationFrame() {
		return 0;
	}

	@Override
	public void setActionFrame(int frame) {
	}

	@Override
	public void setAnimationFrame(int frame) {
	}

	@Override
	public IterableHashTable<ActorSpotAnim> getSpotAnims() {
		return null;
	}

	@Override
	public boolean hasSpotAnim(int spotAnimId) {
		return false;
	}

	@Override
	public void createSpotAnim(int id, int spotAnimId, int height, int delay) {
	}

	@Override
	public void removeSpotAnim(int id) {
	}

	@Override
	public void clearSpotAnims() {
	}

	@Override
	public int getGraphic() {
		return 0;
	}

	@Override
	public void setGraphic(int graphic) {
	}

	@Override
	public int getGraphicHeight() {
		return 0;
	}

	@Override
	public void setGraphicHeight(int height) {
	}

	@Override
	public int getSpotAnimFrame() {
		return 0;
	}

	@Override
	public void setSpotAnimFrame(int spotAnimFrame) {
	}

	@Override
	public Polygon getCanvasTilePoly() {
		return null;
	}

	@Override
	public Point getCanvasTextLocation(Graphics2D graphics, String text, int heightOffset) {
		return null;
	}

	@Override
	public Point getCanvasImageLocation(BufferedImage image, int heightOffset) {
		return null;
	}

	@Override
	public Point getCanvasSpriteLocation(SpritePixels sprite, int heightOffset) {
		return null;
	}

	@Override
	public Point getMinimapLocation() {
		return null;
	}

	@Override
	public int getLogicalHeight() {
		return 0;
	}

	@Override
	public Shape getConvexHull() {
		return null;
	}

	@Override
	public WorldArea getWorldArea() {
		return null;
	}

	@Override
	public String getOverheadText() {
		return "";
	}

	@Override
	public void setOverheadText(String overheadText) {
	}

	@Override
	public int getOverheadCycle() {
		return 0;
	}

	@Override
	public void setOverheadCycle(int cycles) {
	}

	@Override
	public boolean isDead() {
		return false;
	}

	@Override
	public void setDead(boolean dead) {
	}

	@Override
	public int getFootprintSize() {
		return 1;
	}

	@Override
	public int getAnimationHeightOffset() {
		return 0;
	}

	@Override
	public int getRenderMode() {
		return RENDERMODE_DEFAULT;
	}

	@Override
	public Model getModel() {
		return null;
	}

	@Override
	public int getModelHeight() {
		return 0;
	}

	@Override
	public void setModelHeight(int modelHeight) {
	}

	@Override
	public Node getNext() {
		return null;
	}

	@Override
	public Node getPrevious() {
		return null;
	}

	@Override
	public long getHash() {
		return 0L;
	}
}
