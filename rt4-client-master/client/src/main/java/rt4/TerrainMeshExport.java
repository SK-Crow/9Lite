package rt4;

import java.util.Arrays;

/**
 * 9Lite Android: a flat, read-only copy of a ground window from the loaded
 * scene for the GLES terrain spike (docs/ANDROID_HD_PLAN.md). It turns the
 * software {@link PlainTile} and {@link ShapedTile} ground into triangles with
 * position, face normal, vertex colour and texture id per corner. No GL or AWT
 * types, so both the desktop and the Android core compile it.
 */
public final class TerrainMeshExport {
	public final int plainTiles;
	public final int shapedTiles;
	public final int triangleCount;
	public final int texturedTriangles;
	public final int cornerCount;
	/** 3 floats per corner: x, y (up), z in scene units (1 tile = 128). */
	public final float[] positions;
	/** 3 floats per corner: r, g, b in 0..1. */
	public final float[] colors;
	/** 3 floats per corner: face normal. */
	public final float[] normals;
	/** 2 floats per corner: world UV (tile X, tile Z), used for ground textures. */
	public final float[] uvs;
	/** Texture id per kept triangle, or -1 when the triangle is not textured. */
	public final short[] textureIds;
	public final float minX, minY, minZ, maxX, maxY, maxZ;

	private TerrainMeshExport(int plainTiles, int shapedTiles, int triangleCount, int texturedTriangles,
			int cornerCount, float[] positions, float[] colors, float[] normals, float[] uvs, short[] textureIds,
			float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		this.plainTiles = plainTiles;
		this.shapedTiles = shapedTiles;
		this.triangleCount = triangleCount;
		this.texturedTriangles = texturedTriangles;
		this.cornerCount = cornerCount;
		this.positions = positions;
		this.colors = colors;
		this.normals = normals;
		this.uvs = uvs;
		this.textureIds = textureIds;
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	/**
	 * Copies the ground tiles of {@code level} in a square window around tile
	 * ({@code centerX}, {@code centerZ}). Returns null when the scene or heights
	 * are not loaded, or the window has no ground.
	 */
	public static TerrainMeshExport exportWindow(int level, int centerX, int centerZ, int halfSize) {
		Tile[][][] tiles = SceneGraph.tiles;
		int[][][] heights = SceneGraph.tileHeights;
		if (tiles == null || heights == null || level < 0 || level >= tiles.length || level >= heights.length) {
			return null;
		}
		Tile[][] plane = tiles[level];
		int[][] levelHeights = heights[level];
		if (plane == null || levelHeights == null) {
			return null;
		}
		int side = halfSize * 2 + 1;
		int maxTriangles = side * side * 2;
		float[] positions = new float[maxTriangles * 9];
		float[] colors = new float[maxTriangles * 9];
		float[] normals = new float[maxTriangles * 9];
		float[] uvs = new float[maxTriangles * 6];
		short[] texIds = new short[maxTriangles];
		int kept = 0;
		int textured = 0;
		int plainCount = 0;
		int shapedCount = 0;
		// {minX, minY, minZ, maxX, maxY, maxZ}
		float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
				-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

		for (int x = centerX - halfSize; x <= centerX + halfSize; x++) {
			if (x < 0 || x >= plane.length || plane[x] == null) {
				continue;
			}
			for (int z = centerZ - halfSize; z <= centerZ + halfSize; z++) {
				if (z < 0 || z >= plane[x].length) {
					continue;
				}
				Tile tile = plane[x][z];
				if (tile == null) {
					continue;
				}
				if (kept + 16 > texIds.length) {
					int cap = texIds.length * 2;
					positions = Arrays.copyOf(positions, cap * 9);
					colors = Arrays.copyOf(colors, cap * 9);
					normals = Arrays.copyOf(normals, cap * 9);
					uvs = Arrays.copyOf(uvs, cap * 6);
					texIds = Arrays.copyOf(texIds, cap);
				}
				if (tile.plainTile != null) {
					plainCount++;
					PlainTile p = tile.plainTile;
					if (x + 1 >= levelHeights.length || levelHeights[x] == null || z + 1 >= levelHeights[x].length
							|| levelHeights[x + 1] == null || z + 1 >= levelHeights[x + 1].length) {
						continue;
					}
					float x0 = x * 128f, x1 = (x + 1) * 128f;
					float z0 = z * 128f, z1 = (z + 1) * 128f;
					float hSW = levelHeights[x][z];
					float hSE = levelHeights[x + 1][z];
					float hNE = levelHeights[x + 1][z + 1];
					float hNW = levelHeights[x][z + 1];
					int tex = p.textureId;
					if (addTriangle(positions, colors, normals, uvs, texIds, kept, bounds,
							x1, hNE, z1, x0, hNW, z1, x1, hSE, z0,
							p.colorNE, p.colorNW, p.colorSE, tex)) {
						kept++;
						textured += tex != -1 ? 1 : 0;
					}
					if (addTriangle(positions, colors, normals, uvs, texIds, kept, bounds,
							x0, hSW, z0, x1, hSE, z0, x0, hNW, z1,
							p.colorSW, p.colorSE, p.colorNW, tex)) {
						kept++;
						textured += tex != -1 ? 1 : 0;
					}
				} else if (tile.shapedTile != null) {
					shapedCount++;
					ShapedTile s = tile.shapedTile;
					int[] triA = s.triangleVertexA;
					int[] triB = s.triangleVertexB;
					int[] triC = s.triangleVertexC;
					if (triA == null || triB == null || triC == null || s.vertexX == null
							|| s.vertexY == null || s.vertexZ == null) {
						continue;
					}
					int vc = s.vertexX.length;
					for (int i = 0; i < triA.length; i++) {
						int a = triA[i], b = triB[i], c = triC[i];
						if (a < 0 || b < 0 || c < 0 || a >= vc || b >= vc || c >= vc) {
							continue;
						}
						int tex = s.triangleTextureId != null ? s.triangleTextureId[i] : -1;
						// ShapedTile stores vertexX = scene X, vertexY = height, vertexZ = scene Z.
						if (addTriangle(positions, colors, normals, uvs, texIds, kept, bounds,
								s.vertexX[a], s.vertexY[a], s.vertexZ[a],
								s.vertexX[b], s.vertexY[b], s.vertexZ[b],
								s.vertexX[c], s.vertexY[c], s.vertexZ[c],
								s.triangleColorA[i], s.triangleColorB[i], s.triangleColorC[i], tex)) {
							kept++;
							textured += tex != -1 ? 1 : 0;
						}
					}
				}
			}
		}
		if (kept == 0) {
			return null;
		}
		return new TerrainMeshExport(plainCount, shapedCount, kept, textured, kept * 3,
				Arrays.copyOf(positions, kept * 9), Arrays.copyOf(colors, kept * 9),
				Arrays.copyOf(normals, kept * 9), Arrays.copyOf(uvs, kept * 6), Arrays.copyOf(texIds, kept),
				bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5]);
	}

	private static boolean addTriangle(float[] positions, float[] colors, float[] normals, float[] uvs,
			short[] texIds, int kept, float[] bounds, float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, int rgbA, int rgbB, int rgbC, int tex) {
		if (rgbA == 12345678 || rgbB == 12345678 || rgbC == 12345678) {
			return false;
		}
		float ux = bx - ax, uy = by - ay, uz = bz - az;
		float vx = cx - ax, vy = cy - ay, vz = cz - az;
		float nx = uy * vz - uz * vy;
		float ny = uz * vx - ux * vz;
		float nz = ux * vy - uy * vx;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len < 1e-5f) {
			return false;
		}
		nx /= len;
		ny /= len;
		nz /= len;
		int base = kept * 9;
		positions[base] = ax; positions[base + 1] = ay; positions[base + 2] = az;
		positions[base + 3] = bx; positions[base + 4] = by; positions[base + 5] = bz;
		positions[base + 6] = cx; positions[base + 7] = cy; positions[base + 8] = cz;
		putColor(colors, base, rgbA);
		putColor(colors, base + 3, rgbB);
		putColor(colors, base + 6, rgbC);
		for (int k = 0; k < 3; k++) {
			normals[base + k * 3] = nx;
			normals[base + k * 3 + 1] = ny;
			normals[base + k * 3 + 2] = nz;
		}
		int uvBase = kept * 6;
		uvs[uvBase] = ax / 128f; uvs[uvBase + 1] = az / 128f;
		uvs[uvBase + 2] = bx / 128f; uvs[uvBase + 3] = bz / 128f;
		uvs[uvBase + 4] = cx / 128f; uvs[uvBase + 5] = cz / 128f;
		texIds[kept] = (short) tex;
		bounds[0] = Math.min(bounds[0], Math.min(ax, Math.min(bx, cx)));
		bounds[1] = Math.min(bounds[1], Math.min(ay, Math.min(by, cy)));
		bounds[2] = Math.min(bounds[2], Math.min(az, Math.min(bz, cz)));
		bounds[3] = Math.max(bounds[3], Math.max(ax, Math.max(bx, cx)));
		bounds[4] = Math.max(bounds[4], Math.max(ay, Math.max(by, cy)));
		bounds[5] = Math.max(bounds[5], Math.max(az, Math.max(bz, cz)));
		return true;
	}

	private static void putColor(float[] out, int offset, int rgb) {
		out[offset] = ((rgb >> 16) & 0xFF) / 255f;
		out[offset + 1] = ((rgb >> 8) & 0xFF) / 255f;
		out[offset + 2] = (rgb & 0xFF) / 255f;
	}
}
