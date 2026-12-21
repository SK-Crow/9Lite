package plugin.api;

/** Android copy of the shared RoofVisibilityHandler interface (Kotlin in client). */
public interface RoofVisibilityHandler {
	int getGroupLimit();

	boolean isActive();

	void disableIfExpired();

	void ensureBuffers();

	void applyRequests();

	boolean isPicking();

	int getPickScreenX();

	int getPickScreenY();

	void reportTile(int sceneX, int sceneY, int plane);

	boolean isLocPickable(long key);

	void reportLoc(long key, int plane);

	void beginGroup(int group);

	void addGroupTile(int group, int plane, int sceneX, int sceneY);

	void setDestinationTarget(int sceneX, int sceneY);

	void clearDestinationTarget();
}
