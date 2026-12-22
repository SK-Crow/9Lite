package rt4;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 9Lite Android: scenery and ground-decor {@link SoftwareModel}s from the loaded
 * scene, placed in world coordinates for the GLES terrain-plus-models probe.
 * Positions use the same convention as {@link TerrainLayersExport}: x = scene X,
 * y = height, z = scene Z. Rotation and placement follow the SD render calls in
 * SceneGraph (Scenery orientation uses {@link MathUtils#sin}/{@link MathUtils#cos};
 * ground decor is not rotated). Wall decor and non-{@link SoftwareModel} entities
 * are exported without the SD directional flags. No GL or AWT types.
 */
public final class SceneModelsExport {
	/** One draw batch: triangles sharing a texture id. */
	public static final class Batch {
		public final int textureId;
		public final boolean alphaTest;
		public float[] positions = new float[3 * 64];
		public float[] colors = new float[3 * 64];
		public float[] normals = new float[3 * 64];
		public float[] uvs = new float[2 * 64];
		public int corners;

		Batch(int textureId, boolean alphaTest) {
			this.textureId = textureId;
			this.alphaTest = alphaTest;
		}

		private void ensure(int extra) {
			if (corners + extra <= positions.length / 3) {
				return;
			}
			int cap = Math.max(positions.length / 3 * 2, corners + extra);
			positions = Arrays.copyOf(positions, cap * 3);
			colors = Arrays.copyOf(colors, cap * 3);
			normals = Arrays.copyOf(normals, cap * 3);
			uvs = Arrays.copyOf(uvs, cap * 2);
		}

		void addTriangle(float[] pos, float[] col, float[] nor, float[] uv, int base) {
			ensure(3);
			int p = corners * 3;
			for (int k = 0; k < 9; k++) {
				positions[p + k] = pos[base + k];
				colors[p + k] = col[base + k];
				normals[p + k] = nor[base + k];
			}
			int u = corners * 2;
			for (int k = 0; k < 6; k++) {
				uvs[u + k] = uv[base / 3 * 2 + k];
			}
			corners += 3;
		}
	}

	public final Batch[] batches;
	public final int models;
	public final int triangles;
	public final int texturedTriangles;
	public final int alphaTestedBatches;
	public final int skippedModels;
	public final boolean lightMapApplied;
	public final float minX, minY, minZ, maxX, maxY, maxZ;

	private SceneModelsExport(Batch[] batches, int models, int triangles, int texturedTriangles,
			int alphaTestedBatches, int skippedModels, boolean lightMapApplied, float[] bounds) {
		this.batches = batches;
		this.models = models;
		this.triangles = triangles;
		this.texturedTriangles = texturedTriangles;
		this.alphaTestedBatches = alphaTestedBatches;
		this.skippedModels = skippedModels;
		this.lightMapApplied = lightMapApplied;
		this.minX = bounds[0]; this.minY = bounds[1]; this.minZ = bounds[2];
		this.maxX = bounds[3]; this.maxY = bounds[4]; this.maxZ = bounds[5];
	}

	public static SceneModelsExport exportWindow(int level, int centerX, int centerZ, int halfSize, int maxTriangles) {
		Tile[][][] tiles = SceneGraph.tiles;
		if (tiles == null || level < 0 || level >= tiles.length || tiles[level] == null) {
			return null;
		}
		Tile[][] plane = tiles[level];
		int[][] lightMap = SceneGraph.retainedTileLightness != null && level < SceneGraph.retainedTileLightness.length
				? SceneGraph.retainedTileLightness[level] : null;
		TextureProvider provider = Rasteriser.textureProvider;
		IdentityHashMap<Scenery, Boolean> seenScenery = new IdentityHashMap<>();
		IdentityHashMap<GroundDecor, Boolean> seenDecor = new IdentityHashMap<>();
		Map<String, Batch> map = new LinkedHashMap<>();
		float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
				-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		int models = 0, triangles = 0, textured = 0, skipped = 0;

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
				for (int i = 0; i < tile.sceneryLen && i < tile.scenery.length; i++) {
					Scenery s = tile.scenery[i];
					if (s == null || seenScenery.put(s, Boolean.TRUE) != null) {
						continue;
					}
					if (!(s.entity instanceof SoftwareModel)) {
						continue;
					}
					int add = addModel(map, (SoftwareModel) s.entity, s.xFine, s.yFine, s.zFine,
							s.orientation, provider, lightMap, bounds, maxTriangles - triangles, skipped);
					if (add < 0) {
						skipped++;
					} else {
						models++;
						triangles += add;
					}
				}
				GroundDecor gd = tile.groundDecor;
				if (gd != null && gd.entity instanceof SoftwareModel
						&& seenDecor.put(gd, Boolean.TRUE) == null) {
					int add = addModel(map, (SoftwareModel) gd.entity, gd.xFine, gd.yFine, gd.zFine,
							0, provider, lightMap, bounds, maxTriangles - triangles, skipped);
					if (add < 0) {
						skipped++;
					} else {
						models++;
						triangles += add;
					}
				}
				Wall wall = tile.wall;
				if (wall != null) {
					if (wall.primary instanceof SoftwareModel) {
						int add = addModel(map, (SoftwareModel) wall.primary, wall.xFine, wall.yFine, wall.zFine,
								0, provider, lightMap, bounds, maxTriangles - triangles, skipped);
						if (add < 0) {
							skipped++;
						} else {
							models++;
							triangles += add;
						}
					}
					if (wall.secondary instanceof SoftwareModel) {
						int add = addModel(map, (SoftwareModel) wall.secondary, wall.xFine, wall.yFine, wall.zFine,
								0, provider, lightMap, bounds, maxTriangles - triangles, skipped);
						if (add < 0) {
							skipped++;
						} else {
							models++;
							triangles += add;
						}
					}
				}
				WallDecor wd = tile.wallDecor;
				if (wd != null && wd.primary instanceof SoftwareModel) {
					// SD renders wall decor at height = orientation with x/y offsets.
					int add = addModel(map, (SoftwareModel) wd.primary, wd.xFine + wd.xOffset,
							wd.yFine + wd.yOffset, wd.orientation, 0, provider, lightMap, bounds,
							maxTriangles - triangles, skipped);
					if (add < 0) {
						skipped++;
					} else {
						models++;
						triangles += add;
					}
				}
			}
		}

		if (triangles == 0) {
			return null;
		}
		java.util.List<Batch> list = new java.util.ArrayList<>();
		int alphaBatches = 0;
		for (Batch b : map.values()) {
			if (b.corners == 0) {
				continue;
			}
			b.positions = Arrays.copyOf(b.positions, b.corners * 3);
			b.colors = Arrays.copyOf(b.colors, b.corners * 3);
			b.normals = Arrays.copyOf(b.normals, b.corners * 3);
			b.uvs = Arrays.copyOf(b.uvs, b.corners * 2);
			list.add(b);
			if (b.alphaTest) {
				alphaBatches++;
			}
		}
		return new SceneModelsExport(list.toArray(new Batch[0]), models, triangles, textured,
				alphaBatches, skipped, lightMap != null, bounds);
	}

	/**
	 * Transforms one model into world space and appends its triangles.
	 * Returns the triangle count added, or -1 when the model was skipped.
	 */
	private static int addModel(Map<String, Batch> map, SoftwareModel model, int xFine, int yFine,
			int zFine, int orientation, TextureProvider provider, int[][] lightMap, float[] bounds,
			int budget, int skipped) {
		if (budget <= 0) {
			return -1;
		}
		ModelMeshExport mesh = ModelMeshExport.from(model);
		if (mesh == null || mesh.triangleCount > budget) {
			return -1;
		}
		int yaw = orientation & 0x7FF;
		float sin = 0f, cos = 1f;
		if (yaw != 0) {
			sin = MathUtils.sin[yaw] / 65536f;
			cos = MathUtils.cos[yaw] / 65536f;
		}
		float[] wp = new float[9];
		float[] wn = new float[9];
		float[] wc = new float[9];
		float[] wuv = new float[6];
		for (int t = 0; t < mesh.triangleCount; t++) {
			int tex = mesh.textureIds[t];
			boolean alphaTest = false;
			if (tex != -1) {
				alphaTest = provider != null && !provider.isOpaque(tex);
			}
			Batch batch = map.get(batchKey(tex, alphaTest));
			if (batch == null) {
				batch = new Batch(tex, alphaTest);
				map.put(batchKey(tex, alphaTest), batch);
			}
			int base = t * 9;
			for (int k = 0; k < 3; k++) {
				int p = base + k * 3;
				float vx = mesh.positions[p];
				float vy = mesh.positions[p + 1];
				float vz = mesh.positions[p + 2];
				float nx = mesh.normals[p];
				float ny = mesh.normals[p + 1];
				float nz = mesh.normals[p + 2];
				// Same rotation as SceneGraph -> SoftwareModel.render for scenery yaw:
				// x' = x*cos + z*sin, z' = z*cos - x*sin. Model Y points down in the
				// cache convention (negative = up), so negate it to match terrain Y.
				float wx = xFine + vx * cos + vz * sin;
				float wy = zFine - vy;
				float wz = yFine + vz * cos - vx * sin;
				wp[k * 3] = wx;
				wp[k * 3 + 1] = wy;
				wp[k * 3 + 2] = wz;
				wn[k * 3] = nx * cos + nz * sin;
				wn[k * 3 + 1] = -ny;
				wn[k * 3 + 2] = nz * cos - nx * sin;
				float shade = lightFactor(lightMap, wx, wz);
				wc[k * 3] = shade(mesh.colors[p], shade);
				wc[k * 3 + 1] = shade(mesh.colors[p + 1], shade);
				wc[k * 3 + 2] = shade(mesh.colors[p + 2], shade);
				bounds[0] = Math.min(bounds[0], wx);
				bounds[1] = Math.min(bounds[1], wy);
				bounds[2] = Math.min(bounds[2], wz);
				bounds[3] = Math.max(bounds[3], wx);
				bounds[4] = Math.max(bounds[4], wy);
				bounds[5] = Math.max(bounds[5], wz);
			}
			int uvBase = t * 6;
			for (int k = 0; k < 6; k++) {
				wuv[k] = uvBase + k < mesh.uvs.length ? mesh.uvs[uvBase + k] : 0f;
			}
			batch.addTriangle(wp, wc, wn, wuv, 0);
		}
		return mesh.triangleCount;
	}

	/** Relative shade for a world point from the terrain light map (74 = neutral). */
	private static float lightFactor(int[][] lightMap, float wx, float wz) {
		if (lightMap == null || lightMap.length == 0) {
			return 1f;
		}
		int tx = Math.max(0, Math.min(lightMap.length - 1, (int) Math.floor(wx / 128f)));
		int[] row = lightMap[tx];
		if (row == null || row.length == 0) {
			return 1f;
		}
		int tz = Math.max(0, Math.min(row.length - 1, (int) Math.floor(wz / 128f)));
		float f = row[tz] / 74f;
		return Math.max(0.45f, Math.min(1.25f, f));
	}

	private static float shade(float c, float factor) {
		float v = c * factor;
		return v < 0f ? 0f : (v > 1f ? 1f : v);
	}

	private static String batchKey(int textureId, boolean alphaTest) {
		return (alphaTest ? "a" : "o") + textureId;
	}
}
