package rt4;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 9Lite Android: HD-style ground layers for a tile window, for the GLES terrain
 * spike. Unlike {@link TerrainMeshExport} (the single SD ground layer), this
 * reads the HD scene arrays ({@code tileUnderlays}, {@code tileOverlays},
 * {@code tileShapes}, {@code tileHeights}) and produces three layers:
 *
 *  - underlay: FluType colour (or repeating underlay texture) over the tile quad
 *  - overlay: flat overlays only (shape 0); FloType colour or repeating texture
 *  - water: FloType overlays whose texture material is
 *    {@link MaterialManager#WATER}, kept separate for a translucent liquid pass
 *
 * Shaped overlays (shape != 0) are counted and skipped for now. No GL or AWT
 * types, so the desktop and the Android core both compile it.
 */
public final class TerrainLayersExport {
	public static final int KIND_UNDERLAY = 0;
	public static final int KIND_OVERLAY = 1;
	public static final int KIND_WATER = 2;

	/** One draw batch: same layer kind, texture id, texture scale and alpha. */
	public static final class Batch {
		public final int kind;
		public final int textureId;
		public final float textureScale;
		public final float alpha;
		public float[] positions = new float[3 * 64];
		public float[] colors = new float[3 * 64];
		public float[] normals = new float[3 * 64];
		public float[] uvs = new float[2 * 64];
		public int corners;
		/** {minX, minY, minZ, maxX, maxY, maxZ} shared by all batches. */
		final float[] bounds;

		Batch(int kind, int textureId, float textureScale, float alpha, float[] bounds) {
			this.kind = kind;
			this.textureId = textureId;
			this.textureScale = textureScale;
			this.alpha = alpha;
			this.bounds = bounds;
		}

		private void ensure(int extra) {
			if (corners + extra <= positions.length / 3) {
				return;
			}
			int cap = Math.max(positions.length / 3 * 2, corners + extra);
			positions = java.util.Arrays.copyOf(positions, cap * 3);
			colors = java.util.Arrays.copyOf(colors, cap * 3);
			normals = java.util.Arrays.copyOf(normals, cap * 3);
			uvs = java.util.Arrays.copyOf(uvs, cap * 2);
		}

		void addQuad(float x0, float z0, float x1, float z1,
				float hSW, float hSE, float hNE, float hNW, int rgb) {
			addQuad(x0, z0, x1, z1, hSW, hSE, hNE, hNW, rgb, rgb, rgb, rgb);
		}

		void addQuad(float x0, float z0, float x1, float z1,
				float hSW, float hSE, float hNE, float hNW,
				int rgbSW, int rgbSE, int rgbNE, int rgbNW) {
			// Same diagonal as SceneGraph.drawPlainTile: A = NE,NW,SE; B = SW,SE,NW.
			ensure(6);
			addTri(x1, hNE, z1, x0, hNW, z1, x1, hSE, z0, rgbNE, rgbNW, rgbSE);
			addTri(x0, hSW, z0, x1, hSE, z0, x0, hNW, z1, rgbSW, rgbSE, rgbNW);
		}

		void addTri(float ax, float ay, float az, float bx, float by, float bz,
				float cx, float cy, float cz, int rgbA, int rgbB, int rgbC) {
			ensure(3);
			float ux = bx - ax, uy = by - ay, uz = bz - az;
			float vx = cx - ax, vy = cy - ay, vz = cz - az;
			float nx = uy * vz - uz * vy;
			float ny = uz * vx - ux * vz;
			float nz = ux * vy - uy * vx;
			float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (len < 1e-5f) {
				return;
			}
			nx /= len;
			ny /= len;
			nz /= len;
			int[] rgbs = {rgbA & 0xFFFFFF, rgbB & 0xFFFFFF, rgbC & 0xFFFFFF};
			int p = corners * 3;
			positions[p] = ax; positions[p + 1] = ay; positions[p + 2] = az;
			positions[p + 3] = bx; positions[p + 4] = by; positions[p + 5] = bz;
			positions[p + 6] = cx; positions[p + 7] = cy; positions[p + 8] = cz;
			for (int k = 0; k < 3; k++) {
				int rgb = rgbs[k];
				colors[p + k * 3] = ((rgb >> 16) & 0xFF) / 255f;
				colors[p + k * 3 + 1] = ((rgb >> 8) & 0xFF) / 255f;
				colors[p + k * 3 + 2] = (rgb & 0xFF) / 255f;
				normals[p + k * 3] = nx;
				normals[p + k * 3 + 1] = ny;
				normals[p + k * 3 + 2] = nz;
			}
			int u = corners * 2;
			float s = textureScale <= 0f ? 128f : textureScale;
			uvs[u] = ax / s; uvs[u + 1] = az / s;
			uvs[u + 2] = bx / s; uvs[u + 3] = bz / s;
			uvs[u + 4] = cx / s; uvs[u + 5] = cz / s;
			corners += 3;
			bounds[0] = Math.min(bounds[0], Math.min(ax, Math.min(bx, cx)));
			bounds[1] = Math.min(bounds[1], Math.min(ay, Math.min(by, cy)));
			bounds[2] = Math.min(bounds[2], Math.min(az, Math.min(bz, cz)));
			bounds[3] = Math.max(bounds[3], Math.max(ax, Math.max(bx, cx)));
			bounds[4] = Math.max(bounds[4], Math.max(ay, Math.max(by, cy)));
			bounds[5] = Math.max(bounds[5], Math.max(az, Math.max(bz, cz)));
		}
	}

	public final Batch[] batches;
	public final int underlayTiles;
	public final int overlayTiles;
	public final int waterTiles;
	public final int shapedOverlaySkipped;
	/** Scene fog from the centre chunk's Environment and the client view distance. */
	public final int fogColorRgb;
	public final int fogDepth;
	public final int fogStart;
	public final int fogEnd;
	/** HD water material: blended water colour and the eye-linear depth range. */
	public final int waterColorRgb;
	public final float waterNear;
	public final float waterFar;
	public final float minX, minY, minZ, maxX, maxY, maxZ;

	private TerrainLayersExport(List<Batch> list, int underlayTiles, int overlayTiles, int waterTiles,
			int shapedOverlaySkipped, int fogColorRgb, int fogDepth, int fogStart, int fogEnd,
			int waterColorRgb, float waterNear, float waterFar, float[] bounds) {
		this.batches = list.toArray(new Batch[0]);
		this.underlayTiles = underlayTiles;
		this.overlayTiles = overlayTiles;
		this.waterTiles = waterTiles;
		this.shapedOverlaySkipped = shapedOverlaySkipped;
		this.fogColorRgb = fogColorRgb;
		this.fogDepth = fogDepth;
		this.fogStart = fogStart;
		this.fogEnd = fogEnd;
		this.waterColorRgb = waterColorRgb;
		this.waterNear = waterNear;
		this.waterFar = waterFar;
		this.minX = bounds[0]; this.minY = bounds[1]; this.minZ = bounds[2];
		this.maxX = bounds[3]; this.maxY = bounds[4]; this.maxZ = bounds[5];
	}

	public static TerrainLayersExport exportWindow(int level, int centerX, int centerZ, int halfSize) {
		byte[][][] underlayArr = SceneGraph.tileUnderlays;
		byte[][][] overlayArr = SceneGraph.tileOverlays;
		byte[][][] shapeArr = SceneGraph.tileShapes;
		int[][][] heightsArr = SceneGraph.tileHeights;
		if (underlayArr == null || overlayArr == null || heightsArr == null
				|| level < 0 || level >= underlayArr.length || level >= overlayArr.length
				|| level >= heightsArr.length) {
			return null;
		}
		byte[][] underlays = underlayArr[level];
		byte[][] overlays = overlayArr[level];
		byte[][] shapes = shapeArr != null && level < shapeArr.length ? shapeArr[level] : null;
		int[][] heights = heightsArr[level];
		if (underlays == null || overlays == null || heights == null) {
			return null;
		}
		int[][] lightMap = SceneGraph.retainedTileLightness != null && level < SceneGraph.retainedTileLightness.length
				? SceneGraph.retainedTileLightness[level] : null;
		float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
				-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		Map<Long, Batch> map = new LinkedHashMap<>();
		int underlayTiles = 0, overlayTiles = 0, waterTiles = 0, shapedSkipped = 0;
		TextureProvider provider = Rasteriser.textureProvider;

		for (int x = centerX - halfSize; x <= centerX + halfSize; x++) {
			if (x < 0 || x >= underlays.length || underlays[x] == null || overlays[x] == null) {
				continue;
			}
			for (int z = centerZ - halfSize; z <= centerZ + halfSize; z++) {
				if (z < 0 || z >= underlays[x].length || z >= overlays[x].length) {
					continue;
				}
				int u = underlays[x][z] & 0xFF;
				int o = overlays[x][z] & 0xFF;
				if (u == 0 && o == 0) {
					continue;
				}
				if (x + 1 >= heights.length || heights[x] == null || z + 1 >= heights[x].length
						|| heights[x + 1] == null || z + 1 >= heights[x + 1].length) {
					continue;
				}
				float x0 = x * 128f, x1 = x0 + 128f;
				float z0 = z * 128f, z1 = z0 + 128f;
				float hSW = heights[x][z], hSE = heights[x + 1][z];
				float hNE = heights[x + 1][z + 1], hNW = heights[x][z + 1];
				boolean lit = lightMap != null && x + 1 < lightMap.length && lightMap[x] != null
						&& lightMap[x + 1] != null && z + 1 < lightMap[x].length && z + 1 < lightMap[x + 1].length;
				int lSW = lit ? lightMap[x][z] : 96;
				int lSE = lit ? lightMap[x + 1][z] : 96;
				int lNE = lit ? lightMap[x + 1][z + 1] : 96;
				int lNW = lit ? lightMap[x][z + 1] : 96;

				if (u != 0) {
					FluType flu = FluTypeList.get(u - 1);
					if (flu != null) {
						int tex = flu.texture;
						if (tex >= 0 && provider != null && !provider.isTextureRepeating(tex)) {
							tex = -1;
						}
						int rgbSW, rgbSE, rgbNE, rgbNW;
						if (tex >= 0) {
							rgbSW = tint(lSW); rgbSE = tint(lSE); rgbNE = tint(lNE); rgbNW = tint(lNW);
						} else {
							int chroma = flu.chroma;
							int hue = chroma == 0 ? 0 : flu.weightedHue * 256 / chroma;
							int hsl = ColorUtils.packHsl(flu.lightness, flu.saturation, hue);
							rgbSW = litColor(hsl, lSW); rgbSE = litColor(hsl, lSE);
							rgbNE = litColor(hsl, lNE); rgbNW = litColor(hsl, lNW);
						}
						Batch batch = batchFor(map, KIND_UNDERLAY, tex, flu.textureScale, 1f, bounds);
						batch.addQuad(x0, z0, x1, z1, hSW, hSE, hNE, hNW, rgbSW, rgbSE, rgbNE, rgbNW);
						underlayTiles++;
					}
				}

				if (o != 0) {
					FloType flo = FloTypeList.get(o - 1);
					if (flo == null) {
						continue;
					}
					int tex = flo.texture;
					boolean isWater = tex >= 0 && provider != null
							&& provider.getMaterialType(tex) == MaterialManager.WATER;
					if (isWater) {
						float alpha = flo.waterOpacity / 64f;
						if (alpha < 0.25f) {
							alpha = 0.25f;
						} else if (alpha > 0.85f) {
							alpha = 0.85f;
						}
						Batch batch = batchFor(map, KIND_WATER, tex, flo.textureScale, alpha, bounds);
						batch.addQuad(x0, z0, x1, z1, hSW, hSE, hNE, hNW, flo.waterColor & 0xFFFFFF);
						waterTiles++;
						continue;
					}
					int shape = shapes != null && shapes[x] != null ? shapes[x][z] & 0xFF : 0;
					if (shape != 0) {
						Tile tile = SceneGraph.tiles != null && level < SceneGraph.tiles.length
								&& SceneGraph.tiles[level] != null && x < SceneGraph.tiles[level].length
								&& SceneGraph.tiles[level][x] != null && z < SceneGraph.tiles[level][x].length
								? SceneGraph.tiles[level][x][z] : null;
						ShapedTile shaped = tile == null ? null : tile.shapedTile;
						if (shaped != null) {
							int[] defs = ShapedTile.TRIANGLE_INDICES[shaped.shape];
							int triCount = shaped.triangleVertexA.length;
							for (int t = 0; t < triCount; t++) {
								if (defs[t * 4] == 0) {
									continue; // underlay part: the full underlay quad is drawn already
								}
								int tex2 = shaped.triangleTextureId == null ? -1 : shaped.triangleTextureId[t];
								if (tex2 >= 0 && provider != null && !provider.isTextureRepeating(tex2)) {
									tex2 = -1;
								}
								int cA = tex2 >= 0 ? 0xFFFFFF : shaped.triangleColorA[t];
								int cB = tex2 >= 0 ? 0xFFFFFF : shaped.triangleColorB[t];
								int cC = tex2 >= 0 ? 0xFFFFFF : shaped.triangleColorC[t];
								if (cA == 12345678 || cB == 12345678 || cC == 12345678) {
									continue;
								}
								int rgbA = tex2 >= 0 ? 0xFFFFFF : Rasteriser.palette[cA & 0xFFFF];
								int rgbB = tex2 >= 0 ? 0xFFFFFF : Rasteriser.palette[cB & 0xFFFF];
								int rgbC = tex2 >= 0 ? 0xFFFFFF : Rasteriser.palette[cC & 0xFFFF];
								int a = shaped.triangleVertexA[t];
								int b = shaped.triangleVertexB[t];
								int c = shaped.triangleVertexC[t];
								Batch batch = batchFor(map, KIND_OVERLAY, tex2, flo.textureScale, 1f, bounds);
								batch.addTri(shaped.vertexX[a], shaped.vertexY[a], shaped.vertexZ[a],
										shaped.vertexX[b], shaped.vertexY[b], shaped.vertexZ[b],
										shaped.vertexX[c], shaped.vertexY[c], shaped.vertexZ[c], rgbA, rgbB, rgbC);
							}
							overlayTiles++;
							continue;
						}
						if (shape == 1) {
							// HD diagonal overlay: the NE half-tile triangle (128,0),(128,128),(0,128).
							int tex2 = flo.texture;
							if (tex2 >= 0 && provider != null && !provider.isTextureRepeating(tex2)) {
								tex2 = -1;
							}
							int rgbSE, rgbNE, rgbNW;
							if (tex2 >= 0) {
								rgbSE = tint(lSE); rgbNE = tint(lNE); rgbNW = tint(lNW);
							} else if (flo.baseColor == -1) {
								shapedSkipped++;
								continue;
							} else {
								int hsl = flo.secondaryColor >= 0 ? flo.secondaryColor : flo.baseColor;
								rgbSE = litColor(hsl, lSE); rgbNE = litColor(hsl, lNE); rgbNW = litColor(hsl, lNW);
							}
							Batch batch = batchFor(map, KIND_OVERLAY, tex2, flo.textureScale, 1f, bounds);
							batch.addTri(x1, hSE, z0, x1, hNE, z1, x0, hNW, z1, rgbSE, rgbNE, rgbNW);
							overlayTiles++;
							continue;
						}
						shapedSkipped++;
						continue;
					}
					if (tex >= 0 && provider != null && !provider.isTextureRepeating(tex)) {
						tex = -1;
					}
					int rgbSW, rgbSE, rgbNE, rgbNW;
					if (tex >= 0) {
						rgbSW = tint(lSW); rgbSE = tint(lSE); rgbNE = tint(lNE); rgbNW = tint(lNW);
					} else if (flo.baseColor == -1) {
						continue;
					} else {
						int hsl = flo.secondaryColor >= 0 ? flo.secondaryColor : flo.baseColor;
						rgbSW = litColor(hsl, lSW); rgbSE = litColor(hsl, lSE);
						rgbNE = litColor(hsl, lNE); rgbNW = litColor(hsl, lNW);
					}
					Batch batch = batchFor(map, KIND_OVERLAY, tex, flo.textureScale, 1f, bounds);
					batch.addQuad(x0, z0, x1, z1, hSW, hSE, hNE, hNW, rgbSW, rgbSE, rgbNE, rgbNW);
					overlayTiles++;
				}
			}
		}

		List<Batch> list = new ArrayList<>();
		for (Batch b : map.values()) {
			if (b.corners > 0) {
				b.positions = java.util.Arrays.copyOf(b.positions, b.corners * 3);
				b.colors = java.util.Arrays.copyOf(b.colors, b.corners * 3);
				b.normals = java.util.Arrays.copyOf(b.normals, b.corners * 3);
				b.uvs = java.util.Arrays.copyOf(b.uvs, b.corners * 2);
				list.add(b);
			}
		}
		list.sort((a, b) -> {
			int c = Integer.compare(a.kind, b.kind);
			return c != 0 ? c : Integer.compare(a.textureId, b.textureId);
		});
		if (list.isEmpty()) {
			return null;
		}
		// Same fog source as FogManager.updateAtmosphere/setFogParams: the centre
		// chunk's Environment fog colour and depth, and the view distance range.
		int chunkX = Math.max(0, Math.min(12, (centerX >> 3) - SceneGraph.CHUNK_OFFSET));
		int chunkZ = Math.max(0, Math.min(12, (centerZ >> 3) - SceneGraph.CHUNK_OFFSET));
		Environment env = FogManager.chunksAtmosphere[chunkX][chunkZ];
		int fogColor = env != null ? env.fogColorRgb : FogManager.defaulFogColorRgb;
		int fogDepth = env != null ? env.fogDepth : 0;
		int fogEnd = GlobalConfig.VIEW_DISTANCE - (int) GlobalConfig.VIEW_FADE_DISTANCE;
		int fogStart = GlobalConfig.VIEW_DISTANCE - (int) (GlobalConfig.VIEW_FADE_DISTANCE * 2.0f) - fogDepth;
		if (fogStart < 50) {
			fogStart = 50;
		}
		if (fogEnd <= fogStart) {
			fogEnd = fogStart + 1;
		}
		// Same calculation as WaterMaterialRenderer.getWaterFogColor, using the
		// centre chunk's Environment light values instead of the GL state.
		float ambient = (env != null ? env.lightModelAmbient + env.light0Diffuse : 1.8515625f);
		int lightColor = env != null ? env.screenColorRgb : FogManager.defaultLightColorRgb;
		float lr = ((lightColor >> 16) & 0xFF) / 255f;
		float lg = ((lightColor >> 8) & 0xFF) / 255f;
		float lb = (lightColor & 0xFF) / 255f;
		float scale = 0.58823526f;
		float wr = WaterMaterialRenderer.waterColor[0] * lr * scale * ambient;
		float wg = WaterMaterialRenderer.waterColor[1] * lg * scale * ambient;
		float wb = WaterMaterialRenderer.waterColor[2] * lb * scale * ambient;
		int wr8 = Math.max(0, Math.min(255, Math.round(wr * 255f)));
		int wg8 = Math.max(0, Math.min(255, Math.round(wg * 255f)));
		int wb8 = Math.max(0, Math.min(255, Math.round(wb * 255f)));
		int waterColor = (wr8 << 16) | (wg8 << 8) | wb8;
		float waterNear = 2662.4001f;
		float waterFar = GlobalConfig.VIEW_DISTANCE - GlobalConfig.VIEW_FADE_DISTANCE;
		if (waterFar <= waterNear) {
			waterFar = waterNear + 1f;
		}
		return new TerrainLayersExport(list, underlayTiles, overlayTiles, waterTiles, shapedSkipped,
				fogColor, fogDepth, fogStart, fogEnd, waterColor, waterNear, waterFar, bounds);
	}

	/** Palette colour for a packed HSL value with one corner's terrain light value. */
	private static int litColor(int hsl, int light) {
		return Rasteriser.palette[ColorUtils.multiplyLightnessGrayscale(hsl, light)] & 0xFFFFFF;
	}

	/** Texture tint for one corner's terrain light value (96 = neutral). */
	private static int tint(int light) {
		int c = Math.round(light * 255f / 96f);
		if (c < 0) {
			c = 0;
		} else if (c > 255) {
			c = 255;
		}
		return (c << 16) | (c << 8) | c;
	}

	private static Batch batchFor(Map<Long, Batch> map, int kind, int textureId, float scale, float alpha,
			float[] bounds) {
		long scaleKey = Math.round((scale <= 0f ? 128f : scale)) & 0xFFFFL;
		long alphaKey = Math.round(alpha * 255f) & 0xFFL;
		long key = ((long) kind << 48) | ((long) (textureId + 1) << 32) | (scaleKey << 16) | alphaKey;
		Batch batch = map.get(key);
		if (batch == null) {
			batch = new Batch(kind, textureId, scale, alpha, bounds);
			map.put(key, batch);
		}
		return batch;
	}
}
