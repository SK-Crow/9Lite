package rt4;

import java.util.ArrayList;
import java.util.List;

/**
 * 9Lite Android: HD dynamic point lights for a tile window, for the GLES probe.
 *
 * <p>Reads the lights the client loaded into {@link LightingManager#lights}
 * (map loc data, with {@code SceneGraph} storing {@code y = tileHeight - oldY}
 * after loading). The original world row (fixed point, 128 units per tile) is
 * recovered from the tile height grid, and the light height is the tile height
 * plus the light's vertical field. Only lights on the requested level and near
 * the window are returned, nearest first, up to {@code max} (the HD renderer
 * has four dynamic light slots).</p>
 *
 * <p>No GL or AWT types, so the desktop and the Android core both compile it.</p>
 */
public final class LightsExport {
	/** One dynamic light in scene world units (same units as TerrainLayersExport). */
	public static final class PointLight {
		public final float x;
		public final float y;
		public final float z;
		public final float r;
		public final float g;
		public final float b;
		public final float quadraticAttenuation;
		public final int radius;
		public final int tileX;
		public final int tileZ;
		/** Debug: raw light fields and the height used. */
		public final int rawY;
		public final int rawZ;
		public final int groundY;

		PointLight(float x, float y, float z, float r, float g, float b, float q, int radius,
				int tileX, int tileZ, int rawY, int rawZ, int groundY) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.r = r;
			this.g = g;
			this.b = b;
			this.quadraticAttenuation = q;
			this.radius = radius;
			this.tileX = tileX;
			this.tileZ = tileZ;
			this.rawY = rawY;
			this.rawZ = rawZ;
			this.groundY = groundY;
		}
	}

	public final PointLight[] lights;
	public final int totalLoaded;
	public final int nearWindow;

	private LightsExport(PointLight[] lights, int totalLoaded, int nearWindow) {
		this.lights = lights;
		this.totalLoaded = totalLoaded;
		this.nearWindow = nearWindow;
	}

	public static LightsExport exportWindow(int level, int centerX, int centerZ, int half, int max) {
		Light[] source = LightingManager.lights;
		int count = LightingManager.lightCount;
		int[][][] heightsArr = SceneGraph.tileHeights;
		if (source == null || count <= 0 || heightsArr == null || level < 0 || level >= heightsArr.length
				|| heightsArr[level] == null) {
			return new LightsExport(new PointLight[0], Math.max(0, count), 0);
		}
		int[][] heights = heightsArr[level];
		int size = Math.min(SceneGraph.SIZE, heights.length);
		List<PointLight> found = new ArrayList<>();
		int margin = 3;
		for (int i = 0; i < count && i < source.length; i++) {
			Light light = source[i];
			if (light == null || light.level != level) {
				continue;
			}
			int tx = light.x >> 7;
			if (tx < 0 || tx >= size || heights[tx] == null) {
				continue;
			}
			// SceneGraph storage: light.y = tileHeight[tx][row] - oldRowFixed.
			int row = -1;
			int worldRowFixed = 0;
			int hRow = Math.min(size, heights[tx].length);
			for (int py = 0; py < hRow; py++) {
				int candidate = heights[tx][py] - light.y;
				if ((candidate >> 7) == py) {
					row = py;
					worldRowFixed = candidate;
					break;
				}
			}
			if (row < 0) {
				continue;
			}
			if (tx < centerX - half - margin || tx > centerX + half + margin
					|| row < centerZ - half - margin || row > centerZ + half + margin) {
				continue;
			}
			int groundY = heights[tx][row];
			float wx = light.x;
			float wy = groundY + light.z;
			float wz = worldRowFixed;
			float r = light.diffuse != null && light.diffuse.length >= 3 ? light.diffuse[0] : 0f;
			float g = light.diffuse != null && light.diffuse.length >= 3 ? light.diffuse[1] : 0f;
			float b = light.diffuse != null && light.diffuse.length >= 3 ? light.diffuse[2] : 0f;
			if (r <= 0f && g <= 0f && b <= 0f && light.color != 0) {
				float a = light.alpha > 0f ? light.alpha : 1f;
				r = ((light.color >> 16) & 0xFF) / 255f * a;
				g = ((light.color >> 8) & 0xFF) / 255f * a;
				b = (light.color & 0xFF) / 255f * a;
			}
			found.add(new PointLight(wx, wy, wz, r, g, b, light.quadraticAttenuation, light.radius,
					tx, row, light.y, light.z, groundY));
		}
		final int centerXFixed = centerX * 128;
		final int centerZFixed = centerZ * 128;
		found.sort((a, b) -> {
			long dax = (long) (a.x - centerXFixed);
			long daz = (long) (a.z - centerZFixed);
			long dbx = (long) (b.x - centerXFixed);
			long dbz = (long) (b.z - centerZFixed);
			long da = dax * dax + daz * daz;
			long db = dbx * dbx + dbz * dbz;
			return Long.compare(da, db);
		});
		int near = found.size();
		if (found.size() > max) {
			found = new ArrayList<>(found.subList(0, max));
		}
		return new LightsExport(found.toArray(new PointLight[0]), count, near);
	}
}
