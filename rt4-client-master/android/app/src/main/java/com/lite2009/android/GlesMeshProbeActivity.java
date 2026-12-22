package com.lite2009.android;

import android.app.Activity;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.WindowManager;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import rt4.LightsExport;
import rt4.Camera;
import rt4.GlobalConfig;
import rt4.ModelMeshExport;
import rt4.Player;
import rt4.PlayerList;
import rt4.Rasteriser;
import rt4.Scenery;
import rt4.SceneGraph;
import rt4.SceneModelsExport;
import rt4.SoftwareModel;
import rt4.TerrainLayersExport;
import rt4.TextureProvider;
import rt4.Tile;

/**
 * 2009Lite HD spike, step 4: draws real terrain (PlainTile/ShapedTile ground)
 * from the loaded SD game scene with OpenGL ES 3 shaders and the game's own
 * cache textures. Log in first, then start this activity:
 *
 *   adb shell am start -n com.lite2009.android/.GlesMeshProbeActivity
 *
 * By default it draws a 29x29 tile window of ground around the scene centre.
 * With "--ez model true" it draws one scenery SoftwareModel instead (step 2/3).
 * It does not touch the SD renderer and HD is still not enabled in the game.
 */
public final class GlesMeshProbeActivity extends Activity {
	private static final String TAG = "GlesMeshProbe";
	private static final int TERRAIN_HALF = 14;
	private GLSurfaceView surface;

	// One flat triangle list, grouped by texture id at upload time.
	private float[] positions;
	private float[] colors;
	private float[] normals;
	private float[] uvs;
	private short[] textureIds;
	private int triangleCount;
	private int cornerCount;
	private int texturedCount;
	private float minX, minY, minZ, maxX, maxY, maxZ;
	private String source = "none";
	private TerrainLayersExport layers;
	private SceneModelsExport models;
	private LightsExport probeLights;
	private String lightSummary = "lights=0";
	private boolean fogView;
	private boolean liveCamera;
	private int probeLevel;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		fogView = getIntent() != null && getIntent().getBooleanExtra("fogView", false);
		liveCamera = getIntent() != null && getIntent().getBooleanExtra("liveCamera", false);
		boolean modelMode = getIntent() != null && getIntent().getBooleanExtra("model", false);
		if (modelMode || !loadTerrain()) {
			loadModel();
		}
		surface = new GLSurfaceView(this);
		surface.setEGLContextClientVersion(3);
		surface.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
		surface.setRenderer(new MeshRenderer());
		surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
		setContentView(surface);
	}

	@Override
	protected void onResume() {
		super.onResume();
		surface.onResume();
	}

	@Override
	protected void onPause() {
		super.onPause();
		surface.onPause();
	}

	private boolean loadTerrain() {
		int half = TERRAIN_HALF;
		int cx = SceneGraph.SIZE / 2;
		int cz = cx;
		int texturedTiles = 0;
		probeLevel = 0;
		if (liveCamera) {
			// Spike 16: centre the window on the real camera look-at tile and its plane.
			probeLevel = Math.max(0, Math.min(3, Player.plane));
			cx = Math.max(half, Math.min(SceneGraph.SIZE - 1 - half, Camera.cameraX >> 7));
			cz = Math.max(half, Math.min(SceneGraph.SIZE - 1 - half, Camera.cameraY >> 7));
		}
		// Keep the window inside the scene and, when possible, centre it on a
		// tile that uses a repeating ground texture so the probe shows textures.
		Tile[][][] tiles = SceneGraph.tiles;
		if (!liveCamera && tiles != null && tiles.length > probeLevel && tiles[probeLevel] != null) {
			Tile[][] plane = tiles[probeLevel];
			int bestDist = Integer.MAX_VALUE;
			int maxCx = Math.max(half, Math.min(plane.length - 1 - half, cx));
			for (int x = half; x < plane.length - half; x++) {
				if (plane[x] == null) {
					continue;
				}
				for (int z = half; z < plane[x].length - half; z++) {
					Tile t = plane[x][z];
					if (t == null) {
						continue;
					}
					boolean textured = t.plainTile != null && t.plainTile.textureId != -1;
					if (!textured && t.shapedTile != null && t.shapedTile.triangleTextureId != null) {
						for (int tex : t.shapedTile.triangleTextureId) {
							if (tex != -1) {
								textured = true;
								break;
							}
						}
					}
					if (!textured) {
						continue;
					}
					texturedTiles++;
					int dist = Math.abs(x - maxCx) + Math.abs(z - maxCx);
					if (dist < bestDist) {
						bestDist = dist;
						cx = x;
						cz = z;
					}
				}
			}
		}
		TerrainLayersExport export = TerrainLayersExport.exportWindow(probeLevel, cx, cz, half);
		if (export == null) {
			Log.w(TAG, "MESH terrain none: SceneGraph tiles/heights not loaded (log in to the game first)");
			return false;
		}
		layers = export;
		models = SceneModelsExport.exportWindow(probeLevel, cx, cz, half, 100000);
		probeLights = LightsExport.exportWindow(probeLevel, cx, cz, half, 4);
		StringBuilder ls = new StringBuilder("lightsLoaded=" + probeLights.totalLoaded
				+ " lightsNear=" + probeLights.nearWindow + " lightsChosen=" + probeLights.lights.length);
		for (LightsExport.PointLight pl : probeLights.lights) {
			ls.append(" light[tile=").append(pl.tileX).append(',').append(pl.tileZ)
					.append(" pos=").append(pl.x).append(',').append(pl.y).append(',').append(pl.z)
					.append(" rawY=").append(pl.rawY).append(" rawZ=").append(pl.rawZ)
					.append(" groundY=").append(pl.groundY)
					.append(" rgb=").append(String.format(java.util.Locale.US, "%.2f,%.2f,%.2f", pl.r, pl.g, pl.b))
					.append(" q=").append(pl.quadraticAttenuation).append(" r=").append(pl.radius).append(']');
		}
		lightSummary = ls.toString();
		Log.i(TAG, "MESH " + lightSummary);
		minX = export.minX; minY = export.minY; minZ = export.minZ;
		maxX = export.maxX; maxY = export.maxY; maxZ = export.maxZ;
		int corners = 0;
		for (TerrainLayersExport.Batch b : export.batches) {
			corners += b.corners;
		}
		source = "terrain level=" + probeLevel + " center=" + cx + "," + cz + " half=" + half
				+ (liveCamera ? " liveCamera cam=" + Camera.renderX + "," + Camera.renderY + "," + Camera.renderZ
						+ " target=" + Camera.cameraX + "," + Camera.cameraY
						+ " pitch=" + Camera.cameraPitch + " yaw=" + Camera.cameraYaw : "")
				+ " planeTexturedTiles=" + texturedTiles
				+ " underlayTiles=" + export.underlayTiles + " overlayTiles=" + export.overlayTiles
				+ " waterTiles=" + export.waterTiles + " shapedOverlaySkipped=" + export.shapedOverlaySkipped
				+ (models == null ? " models=0" : " models=" + models.models + " modelTriangles=" + models.triangles
						+ " modelBatches=" + models.batches.length + " modelAlphaTest=" + models.alphaTestedBatches
						+ " modelsSkipped=" + models.skippedModels
						+ " modelLight=" + models.lightMapApplied
						+ " modelBounds=" + models.minX + "," + models.minY + "," + models.minZ
						+ ".." + models.maxX + "," + models.maxY + "," + models.maxZ);
		Log.i(TAG, "MESH source=" + source + " batches=" + export.batches.length + " corners=" + corners
				+ " bounds=" + minX + "," + minY + "," + minZ + ".." + maxX + "," + maxY + "," + maxZ
				+ " yRange=" + (maxY - minY));
		return true;
	}

	private static int texturedTriangles(SoftwareModel model) {
		short[] textures = model.getTriangleTextures();
		if (textures == null) {
			return 0;
		}
		int n = 0;
		for (short id : textures) {
			if (id != -1) {
				n++;
			}
		}
		return n;
	}

	private void loadModel() {
		Tile[][][] tiles = SceneGraph.tiles;
		if (tiles == null) {
			Log.w(TAG, "MESH none: SceneGraph.tiles is null (log in to the game first)");
			return;
		}
		SoftwareModel best = null;
		String bestSource = null;
		int bestTris = -1;
		SoftwareModel fallback = null;
		String fallbackSource = null;
		int fallbackTris = -1;
		int candidates = 0;
		for (int level = 0; level < tiles.length; level++) {
			Tile[][] plane = tiles[level];
			if (plane == null) {
				continue;
			}
			for (int x = 0; x < plane.length; x++) {
				Tile[] column = plane[x];
				if (column == null) {
					continue;
				}
				for (int z = 0; z < column.length; z++) {
					Tile tile = column[z];
					if (tile == null) {
						continue;
					}
					List<Object[]> found = new ArrayList<>();
					if (tile.scenery != null) {
						for (Scenery sc : tile.scenery) {
							if (sc != null && sc.entity instanceof SoftwareModel) {
								found.add(new Object[]{sc.entity, "scenery"});
							}
						}
					}
					if (tile.groundDecor != null && tile.groundDecor.entity instanceof SoftwareModel) {
						found.add(new Object[]{tile.groundDecor.entity, "groundDecor"});
					}
					if (tile.wallDecor != null) {
						if (tile.wallDecor.primary instanceof SoftwareModel) {
							found.add(new Object[]{tile.wallDecor.primary, "wallDecor"});
						}
						if (tile.wallDecor.secondary instanceof SoftwareModel) {
							found.add(new Object[]{tile.wallDecor.secondary, "wallDecor"});
						}
					}
					for (Object[] entry : found) {
						candidates++;
						SoftwareModel model = (SoftwareModel) entry[0];
						int tris = model.getTriangleCount();
						if (tris <= 0 || tris > 3000) {
							continue;
						}
						String label = entry[1] + " level=" + level + " tile=" + x + "," + z;
						if (tris > fallbackTris) {
							fallback = model;
							fallbackTris = tris;
							fallbackSource = label;
						}
						if (texturedTriangles(model) > 0 && tris > bestTris) {
							best = model;
							bestTris = tris;
							bestSource = label;
						}
					}
				}
			}
		}
		if (best == null && fallback != null) {
			best = fallback;
			bestSource = fallbackSource;
		}
		if (best == null) {
			Log.w(TAG, "MESH none: candidates=" + candidates + " (no SoftwareModel found in scene)");
			return;
		}
		ModelMeshExport mesh = ModelMeshExport.from(best);
		if (mesh == null) {
			Log.w(TAG, "MESH none: export empty for " + bestSource);
			return;
		}
		positions = mesh.positions;
		colors = mesh.colors;
		normals = mesh.normals;
		uvs = null;
		layers = null;
		models = null;
		textureIds = mesh.textureIds;
		triangleCount = mesh.triangleCount;
		cornerCount = mesh.cornerCount;
		texturedCount = mesh.texturedTriangles;
		minX = mesh.minX; minY = mesh.minY; minZ = mesh.minZ;
		maxX = mesh.maxX; maxY = mesh.maxY; maxZ = mesh.maxZ;
		source = bestSource + " (model, candidates=" + candidates + ")";
		Log.i(TAG, "MESH source=" + source + " triangles=" + triangleCount + " corners=" + cornerCount
				+ " textured=" + texturedCount + " bounds=" + minX + "," + minY + "," + minZ
				+ ".." + maxX + "," + maxY + "," + maxZ);
	}

	private final class MeshRenderer implements GLSurfaceView.Renderer {
		private static final String VERTEX_SHADER =
				"#version 300 es\n"
						+ "uniform mat4 uModelView;\n"
						+ "uniform mat4 uProj;\n"
						+ "layout(location = 0) in vec3 aPos;\n"
						+ "layout(location = 1) in vec3 aNormal;\n"
						+ "layout(location = 2) in vec3 aColor;\n"
						+ "layout(location = 3) in vec2 aUv;\n"
						+ "out vec3 vView;\n"
						+ "out vec3 vNormal;\n"
						+ "out vec3 vColor;\n"
						+ "out vec2 vUv;\n"
						+ "void main() {\n"
						+ "  vec4 view = uModelView * vec4(aPos, 1.0);\n"
						+ "  vView = view.xyz;\n"
						+ "  vNormal = mat3(uModelView) * aNormal;\n"
						+ "  vColor = aColor;\n"
						+ "  vUv = aUv;\n"
						+ "  gl_Position = uProj * view;\n"
						+ "}\n";
		private static final String FRAGMENT_SHADER =
				"#version 300 es\n"
						+ "precision mediump float;\n"
						+ "uniform sampler2D uTex;\n"
						+ "uniform vec3 uLightDir;\n"
						+ "uniform float uUvScale;\n"
						+ "uniform float uUseColor;\n"
						+ "uniform float uUvMode;\n"
						+ "uniform float uWaterMode;\n"
						+ "uniform float uAlpha;\n"
						+ "uniform float uTime;\n"
						+ "uniform float uAlphaTest;\n"
						+ "uniform vec2 uScroll;\n"
						+ "uniform vec3 uFogColor;\n"
						+ "uniform float uFogStart;\n"
						+ "uniform float uFogEnd;\n"
						+ "uniform float uWorldScale;\n"
						+ "uniform vec3 uWaterColor;\n"
						+ "uniform float uWaterNear;\n"
						+ "uniform float uWaterFar;\n"
						+ "uniform int uLightCount;\n"
						+ "uniform vec4 uLPos[4];\n"
						+ "uniform vec3 uLCol[4];\n"
						+ "in vec3 vView;\n"
						+ "in vec3 vNormal;\n"
						+ "in vec3 vColor;\n"
						+ "in vec2 vUv;\n"
						+ "out vec4 fragColor;\n"
						+ "void main() {\n"
						+ "  vec3 n = normalize(vNormal);\n"
						+ "  float diffuse = max(dot(n, normalize(uLightDir)), 0.0);\n"
						+ "  float worldDist = length(vView) / max(uWorldScale, 1e-6);\n"
						+ "  vec3 base;\n"
						+ "  if (uUseColor > 0.5) {\n"
						+ "    base = vColor;\n"
						+ "  } else {\n"
						+ "    vec2 uv;\n"
						+ "    if (uUvMode > 0.5) {\n"
						+ "      uv = vUv;\n"
						+ "    } else {\n"
						+ "      float depth = max(-vView.z, 0.1);\n"
						+ "      uv = vec2(0.5 + vView.x * uUvScale / depth, 0.5 - vView.y * uUvScale / depth);\n"
						+ "    }\n"
						+ "    if (uWaterMode > 0.5) {\n"
						+ "      uv += vec2(uTime * 0.05, uTime * 0.03);\n"
						+ "      vec3 ripple = texture(uTex, uv).rgb;\n"
						+ "      vec3 ripple2 = texture(uTex, uv * 1.37 + vec2(-uTime * 0.03, uTime * 0.04)).rgb;\n"
						+ "      float wf = clamp((worldDist - uWaterNear) / max(uWaterFar - uWaterNear, 1.0), 0.0, 1.0);\n"
						+ "      base = mix((ripple + ripple2) * 0.8, uWaterColor, wf);\n"
						+ "    } else {\n"
						+ "      vec4 texel = texture(uTex, uv + uScroll * uTime);\n"
						+ "      if (uAlphaTest > 0.5 && texel.a < 0.5) {\n"
						+ "        discard;\n"
						+ "      }\n"
						+ "      base = texel.rgb * clamp(vColor * 1.25, 0.0, 1.0);\n"
						+ "    }\n"
						+ "  }\n"
						+ "  vec3 lit = base * (0.72 + 0.28 * diffuse);\n"
						+ "  for (int i = 0; i < 4; i++) {\n"
						+ "    if (i < uLightCount) {\n"
						+ "      vec3 toL = uLPos[i].xyz - vView;\n"
						+ "      float d = length(toL);\n"
						+ "      vec3 L = toL / max(d, 1e-4);\n"
						+ "      float ndl = max(dot(n, L), 0.0);\n"
						+ "      float wd = d / max(uWorldScale, 1e-6);\n"
						+ "      float atten = clamp(1.0 / (1.0 + uLPos[i].w * wd * wd), 0.0, 1.0);\n"
						+ "      lit += uLCol[i] * (atten * ndl * 0.9);\n"
						+ "    }\n"
						+ "  }\n"
						+ "  float fog = clamp((worldDist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);\n"
						+ "  lit = mix(lit, uFogColor, fog);\n"
						+ "  fragColor = vec4(lit, uAlpha);\n"
						+ "}\n";

		private static final float UV_SCALE = 1.5f;

		private final class Batch {
			int texture;
			int vbo;
			int corners;
			float useColor;
			int kind;
			float alpha;
			boolean planarUv;
			boolean alphaTest;
			float scrollX;
			float scrollY;
		}

		private final List<Batch> batches = new ArrayList<>();
		private int program;
		private int uModelView, uProj, uLightDir, uUvScale, uUseColor, uUvMode, uWaterMode, uAlpha, uTime, uAlphaTest, uScroll, uFogColor, uFogStart, uFogEnd, uWorldScale, uWaterColor, uWaterNear, uWaterFar, uTex;
		private int uLightCount, uLPos, uLCol;
		private float centerX, centerY, centerZ;
		private final float[] lightPosView = new float[16];
		private final float[] lightCol = new float[12];
		private final float[] lightWorld = new float[4];
		private float worldScale = 1f;
		private float angle;
		private boolean loggedFirstFrame;
		private int width = 1280, height = 672;
		private final float[] modelMatrix = new float[16];
		private final float[] viewMatrix = new float[16];
		private final float[] projMatrix = new float[16];
		private final float[] modelViewMatrix = new float[16];

		@Override
		public void onSurfaceCreated(GL10 unused, EGLConfig config) {
			Log.i(TAG, "MESH GL_VERSION=" + GLES20.glGetString(GLES20.GL_VERSION)
					+ " GL_RENDERER=" + GLES20.glGetString(GLES20.GL_RENDERER));
			program = link(VERTEX_SHADER, FRAGMENT_SHADER);
			uModelView = GLES30.glGetUniformLocation(program, "uModelView");
			uProj = GLES30.glGetUniformLocation(program, "uProj");
			uLightDir = GLES30.glGetUniformLocation(program, "uLightDir");
			uUvScale = GLES30.glGetUniformLocation(program, "uUvScale");
			uUseColor = GLES30.glGetUniformLocation(program, "uUseColor");
			uUvMode = GLES30.glGetUniformLocation(program, "uUvMode");
			uWaterMode = GLES30.glGetUniformLocation(program, "uWaterMode");
			uAlpha = GLES30.glGetUniformLocation(program, "uAlpha");
			uTime = GLES30.glGetUniformLocation(program, "uTime");
			uAlphaTest = GLES30.glGetUniformLocation(program, "uAlphaTest");
			uScroll = GLES30.glGetUniformLocation(program, "uScroll");
			uFogColor = GLES30.glGetUniformLocation(program, "uFogColor");
			uFogStart = GLES30.glGetUniformLocation(program, "uFogStart");
			uFogEnd = GLES30.glGetUniformLocation(program, "uFogEnd");
			uWorldScale = GLES30.glGetUniformLocation(program, "uWorldScale");
			uWaterColor = GLES30.glGetUniformLocation(program, "uWaterColor");
			uWaterNear = GLES30.glGetUniformLocation(program, "uWaterNear");
			uWaterFar = GLES30.glGetUniformLocation(program, "uWaterFar");
			uTex = GLES30.glGetUniformLocation(program, "uTex");
			uLightCount = GLES30.glGetUniformLocation(program, "uLightCount");
			uLPos = GLES30.glGetUniformLocation(program, "uLPos[0]");
			uLCol = GLES30.glGetUniformLocation(program, "uLCol[0]");
			float cx, cy, cz, scale;
			if (layers == null && triangleCount <= 0) {
				Log.w(TAG, "MESH no data to upload (no triangles)");
				return;
			}
			if (layers != null) {
				cx = (layers.minX + layers.maxX) * 0.5f;
				cy = (layers.minY + layers.maxY) * 0.5f;
				cz = (layers.minZ + layers.maxZ) * 0.5f;
			} else {
				cx = (minX + maxX) * 0.5f;
				cy = (minY + maxY) * 0.5f;
				cz = (minZ + maxZ) * 0.5f;
			}
			float size = layers != null
					? Math.max(layers.maxX - layers.minX, Math.max(layers.maxY - layers.minY, layers.maxZ - layers.minZ))
					: Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ));
			scale = size <= 0f ? 1f : 2.2f / size;
			worldScale = scale;
			centerX = cx;
			centerY = cy;
			centerZ = cz;

			Map<Integer, Integer> glTextures = new LinkedHashMap<>();
			int uploaded = 0;
			boolean underlayOnly = getIntent() != null && getIntent().getBooleanExtra("underlayOnly", false);
			boolean modelsOnly = getIntent() != null && getIntent().getBooleanExtra("modelsOnly", false);
			if (layers != null) {
				for (int pass = 0; pass < 3; pass++) {
					if (!modelsOnly && (pass == 0 || pass == 2)) {
						for (TerrainLayersExport.Batch lb : layers.batches) {
							if (pass == 0 && (lb.kind == TerrainLayersExport.KIND_WATER || (underlayOnly && lb.kind != 0))) {
								continue;
							}
							if (pass == 2 && lb.kind != TerrainLayersExport.KIND_WATER) {
								continue;
							}
							float[] data = new float[lb.corners * 11];
							int cursor = 0;
							for (int c = 0; c < lb.corners; c++) {
								int p = c * 3;
								data[cursor++] = (lb.positions[p] - cx) * scale;
								data[cursor++] = (lb.positions[p + 1] - cy) * scale;
								data[cursor++] = (lb.positions[p + 2] - cz) * scale;
								data[cursor++] = lb.normals[p];
								data[cursor++] = lb.normals[p + 1];
								data[cursor++] = lb.normals[p + 2];
								data[cursor++] = lb.colors[p];
								data[cursor++] = lb.colors[p + 1];
								data[cursor++] = lb.colors[p + 2];
								data[cursor++] = lb.uvs[c * 2];
								data[cursor++] = lb.uvs[c * 2 + 1];
							}
							batches.add(uploadBatch(data, lb.textureId, lb.kind, lb.alpha, false, false, glTextures));
							uploaded += lb.corners;
						}
					} else if (pass == 1 && models != null && !underlayOnly) {
						for (SceneModelsExport.Batch mb : models.batches) {
							float[] data = new float[mb.corners * 11];
							int cursor = 0;
							for (int c = 0; c < mb.corners; c++) {
								int p = c * 3;
								data[cursor++] = (mb.positions[p] - cx) * scale;
								data[cursor++] = (mb.positions[p + 1] - cy) * scale;
								data[cursor++] = (mb.positions[p + 2] - cz) * scale;
								data[cursor++] = mb.normals[p];
								data[cursor++] = mb.normals[p + 1];
								data[cursor++] = mb.normals[p + 2];
								data[cursor++] = mb.colors[p];
								data[cursor++] = mb.colors[p + 1];
								data[cursor++] = mb.colors[p + 2];
								data[cursor++] = c * 2 + 1 < mb.uvs.length ? mb.uvs[c * 2] : 0f;
								data[cursor++] = c * 2 + 1 < mb.uvs.length ? mb.uvs[c * 2 + 1] : 0f;
							}
							Batch mbatch = uploadBatch(data, mb.textureId, 3, 1f, false, mb.alphaTest, glTextures);
							batches.add(mbatch);
							Log.i(TAG, "MESH modelBatch texture=" + mb.textureId + " corners=" + mb.corners
									+ " alphaTest=" + mbatch.alphaTest + " scroll=" + mbatch.scrollX + "," + mbatch.scrollY);
							uploaded += mb.corners;
						}
					}
				}
			} else {
				Map<Integer, Integer> counts = new LinkedHashMap<>();
				for (int t = 0; t < triangleCount; t++) {
					int id = textureIds[t];
					Integer old = counts.get(id);
					counts.put(id, old == null ? 3 : old + 3);
				}
				Map<Integer, float[]> arrays = new LinkedHashMap<>();
				for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
					arrays.put(entry.getKey(), new float[entry.getValue() * 11]);
				}
				Map<Integer, Integer> fill = new LinkedHashMap<>();
				for (int t = 0; t < triangleCount; t++) {
					int id = textureIds[t];
					float[] out = arrays.get(id);
					int cursor = fill.containsKey(id) ? fill.get(id) : 0;
					for (int k = 0; k < 3; k++) {
						int p = t * 9 + k * 3;
						out[cursor++] = (positions[p] - cx) * scale;
						out[cursor++] = (positions[p + 1] - cy) * scale;
						out[cursor++] = (positions[p + 2] - cz) * scale;
						out[cursor++] = normals[p];
						out[cursor++] = normals[p + 1];
						out[cursor++] = normals[p + 2];
						out[cursor++] = colors[p];
						out[cursor++] = colors[p + 1];
						out[cursor++] = colors[p + 2];
						out[cursor++] = 0f;
						out[cursor++] = 0f;
					}
					fill.put(id, cursor);
				}
				for (Map.Entry<Integer, float[]> entry : arrays.entrySet()) {
					float[] data = entry.getValue();
					int corners = data.length / 11;
					batches.add(uploadBatch(data, entry.getKey(), 3, 1f, true, false, glTextures));
					uploaded += corners;
				}
			}
			Log.i(TAG, "MESH uploaded batches=" + batches.size() + " textures=" + glTextures.size()
					+ " corners=" + uploaded + " scale=" + scale + " center=" + cx + "," + cy + "," + cz
					+ (layers == null ? " fog=none" : " fogColor=" + Integer.toHexString(layers.fogColorRgb)
							+ " fogDepth=" + layers.fogDepth + " fogStart=" + layers.fogStart
							+ " fogEnd=" + layers.fogEnd + " waterColor=" + Integer.toHexString(layers.waterColorRgb)
							+ " waterNear=" + layers.waterNear + " waterFar=" + layers.waterFar)
					+ " GLES_ERROR=" + GLES30.glGetError());
		}

		private Batch uploadBatch(float[] data, int id, int kind, float alpha, boolean planarUv, boolean alphaTest, Map<Integer, Integer> glTextures) {
			FloatBuffer buffer = ByteBuffer.allocateDirect(data.length * 4)
					.order(ByteOrder.nativeOrder()).asFloatBuffer();
			buffer.put(data).position(0);
			int[] buffers = new int[1];
			GLES30.glGenBuffers(1, buffers, 0);
			GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0]);
			GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.length * 4, buffer, GLES30.GL_STATIC_DRAW);
			Batch batch = new Batch();
			batch.vbo = buffers[0];
			batch.corners = data.length / 11;
			batch.kind = kind;
			batch.alpha = alpha;
			batch.planarUv = planarUv;
			batch.alphaTest = alphaTest;
			if (id == -1) {
				batch.texture = createSolidTexture(0xFFFFFFFF);
				batch.useColor = 1f;
			} else {
				Integer tex = glTextures.get(id);
				if (tex == null) {
					tex = createGameTexture(id);
					glTextures.put(id, tex);
				}
				batch.texture = tex;
				batch.useColor = 0f;
				TextureProvider provider = Rasteriser.textureProvider;
				if (provider != null) {
					int anim = provider.getAnimationType(id);
					int speed = provider.getTextureSpeed(id);
					if (anim != 0 || speed != 0) {
						batch.scrollX = (speed != 0 ? speed : 2) * 0.02f;
						batch.scrollY = 0.013f;
					}
					if (!provider.isOpaque(id)) {
						batch.alphaTest = true;
					}
				}
			}
			return batch;
		}

		/** Loads a real cache texture through the SD texture provider and uploads it as RGBA. */
		private int createGameTexture(int textureId) {
			TextureProvider provider = Rasteriser.textureProvider;
			boolean opaque = provider == null || provider.isOpaque(textureId);
			int anim = provider == null ? 0 : provider.getAnimationType(textureId);
			int speed = provider == null ? 0 : provider.getTextureSpeed(textureId);
			int size = 0;
			ByteBuffer rgba = null;
			int transparent = 0;
			boolean realAlpha = false;
			byte[] bytes = provider == null ? null : provider.getRgbaBytes(textureId);
			if (bytes != null && bytes.length >= 16) {
				int s = (int) Math.sqrt(bytes.length / 4);
				if (s > 0 && s * s * 4 == bytes.length) {
					size = s;
					rgba = ByteBuffer.allocateDirect(bytes.length);
					rgba.put(bytes);
					rgba.position(0);
					for (int i = 3; i < bytes.length; i += 4) {
						if ((bytes[i] & 0xFF) < 128) {
							transparent++;
						}
					}
					realAlpha = true;
				}
			}
			if (!realAlpha) {
				int[] pixels = provider == null ? null : provider.getPixels(textureId);
				if (pixels != null) {
					size = (int) Math.sqrt(pixels.length);
					if (size * size != pixels.length || size <= 0) {
						pixels = null;
					}
				}
				if (pixels == null) {
					int avg = provider == null ? 0x808080 : provider.getAverageColor(textureId);
					Log.w(TAG, "MESH textureId=" + textureId + " missing pixels, averageColor="
							+ Integer.toHexString(avg));
					return createSolidTexture(0xFF000000 | avg);
				}
				rgba = ByteBuffer.allocateDirect(size * size * 4);
				for (int p : pixels) {
					int r = (p >> 16) & 0xFF;
					int g = (p >> 8) & 0xFF;
					int b = p & 0xFF;
					int a = opaque || (r | g | b) != 0 ? 0xFF : 0x00;
					if (a == 0) {
						transparent++;
					}
					rgba.put((byte) r);
					rgba.put((byte) g);
					rgba.put((byte) b);
					rgba.put((byte) a);
				}
				rgba.position(0);
			}
			int[] gl = new int[1];
			GLES30.glGenTextures(1, gl, 0);
			GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gl[0]);
			GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, size, size, 0,
					GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, rgba);
			GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT);
			Log.i(TAG, "MESH textureId=" + textureId + " size=" + size + " realAlpha=" + realAlpha
					+ " transparentPixels=" + transparent + "/" + (size * size) + " opaque=" + opaque
					+ " anim=" + anim + " speed=" + speed);
			return gl[0];
		}

		private int createSolidTexture(int argb) {
			int[] gl = new int[1];
			GLES30.glGenTextures(1, gl, 0);
			GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gl[0]);
			ByteBuffer px = ByteBuffer.allocateDirect(4);
			px.put((byte) ((argb >> 16) & 0xFF));
			px.put((byte) ((argb >> 8) & 0xFF));
			px.put((byte) (argb & 0xFF));
			px.put((byte) 0xFF);
			px.position(0);
			GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, 1, 1, 0,
					GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, px);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST);
			return gl[0];
		}

		private int liveLoggedX = Integer.MIN_VALUE, liveLoggedY, liveLoggedZ, liveLoggedYaw, liveLoggedPitch;
		private int liveFrames;

		private void updateLiveCameraView(boolean forceLog) {
			// Spike 16/17: the game's real camera position and look-at point, mapped into probe space.
			int targetY = SceneGraph.getTileHeight(probeLevel, Camera.cameraX, Camera.cameraY) + 64;
			float eyeX = (Camera.renderX - centerX) * worldScale;
			float eyeY = (Camera.renderZ - centerY) * worldScale;
			float eyeZ = (Camera.renderY - centerZ) * worldScale;
			float lookX = (Camera.cameraX - centerX) * worldScale;
			float lookY = (targetY - centerY) * worldScale;
			float lookZ = (Camera.cameraY - centerZ) * worldScale;
			// Scene heights are negative upward (SceneGraph.tileHeights), so scene-up is -Y in probe space.
			Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, -1f, 0f);
			if (forceLog || Camera.renderX != liveLoggedX || Camera.renderY != liveLoggedY
					|| Camera.renderZ != liveLoggedZ || Camera.cameraYaw != liveLoggedYaw
					|| Camera.cameraPitch != liveLoggedPitch) {
				liveLoggedX = Camera.renderX; liveLoggedY = Camera.renderY; liveLoggedZ = Camera.renderZ;
				liveLoggedYaw = Camera.cameraYaw; liveLoggedPitch = Camera.cameraPitch;
				Log.i(TAG, "MESH liveCamera eye=" + eyeX + "," + eyeY + "," + eyeZ
						+ " look=" + lookX + "," + lookY + "," + lookZ + " worldScale=" + worldScale
						+ " cam=" + Camera.renderX + "," + Camera.renderY + "," + Camera.renderZ
						+ " target=" + Camera.cameraX + "," + Camera.cameraY
						+ " pitch=" + Camera.cameraPitch + " yaw=" + Camera.cameraYaw);
			}
			if (!forceLog && ++liveFrames == 60) {
				Log.i(TAG, "MESH liveCamera followFrames=" + liveFrames
						+ " cam=" + Camera.renderX + "," + Camera.renderY + "," + Camera.renderZ
						+ " target=" + Camera.cameraX + "," + Camera.cameraY
						+ " pitch=" + Camera.cameraPitch + " yaw=" + Camera.cameraYaw);
			}
		}

		@Override
		public void onSurfaceChanged(GL10 unused, int w, int h) {
			width = Math.max(1, w);
			height = Math.max(1, h);
			GLES30.glViewport(0, 0, width, height);
			if (liveCamera && layers != null) {
				updateLiveCameraView(true);
			} else if (fogView) {
				// Spine 15: stand back from the window so the real fog range is crossed.
				Matrix.setLookAtM(viewMatrix, 0, 0f, 2.4f, 4.6f, 0f, -0.15f, 0f, 0f, 1f, 0f);
				Log.i(TAG, "MESH fogView=true fogStart=" + (layers != null ? layers.fogStart : -1)
						+ " fogEnd=" + (layers != null ? layers.fogEnd : -1));
			} else {
				Matrix.setLookAtM(viewMatrix, 0, 0f, 1.15f, 2.05f, 0f, 0f, 0f, 0f, 1f, 0f);
			}
			Matrix.perspectiveM(projMatrix, 0, liveCamera ? 50f : (fogView ? 20f : 40f), (float) width / height, 0.1f, 50f);
			Log.i(TAG, "MESH surface=" + width + "x" + height);
		}

		@Override
		public void onDrawFrame(GL10 unused) {
			GLES30.glViewport(0, 0, width, height);
			if (layers != null) {
				GLES30.glClearColor(((layers.fogColorRgb >> 16) & 0xFF) / 255f,
						((layers.fogColorRgb >> 8) & 0xFF) / 255f, (layers.fogColorRgb & 0xFF) / 255f, 1f);
			} else {
				GLES30.glClearColor(0f, 0f, 0f, 1f);
			}
			GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);
			if (batches.isEmpty() || program == 0) {
				return;
			}
			if (!fogView && !liveCamera) {
				angle = (angle + 0.2f) % 360f;
			}
			GLES30.glEnable(GLES30.GL_DEPTH_TEST);
			GLES30.glDisable(GLES30.GL_CULL_FACE);

			Matrix.setIdentityM(modelMatrix, 0);
			Matrix.rotateM(modelMatrix, 0, angle, 0f, 1f, 0f);
			if (liveCamera && layers != null) {
				updateLiveCameraView(false);
			}
			Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0);

			GLES30.glUseProgram(program);
			GLES30.glUniformMatrix4fv(uModelView, 1, false, modelViewMatrix, 0);
			GLES30.glUniformMatrix4fv(uProj, 1, false, projMatrix, 0);
			GLES30.glUniform3f(uLightDir, 0.4f, 1.0f, 0.7f);
			GLES30.glUniform1f(uUvScale, UV_SCALE);
			GLES30.glUniform1f(uTime, (SystemClock.uptimeMillis() % 100000L) / 1000f);
			GLES30.glUniform1f(uWorldScale, worldScale);
			int activeLights = 0;
			if (probeLights != null) {
				for (LightsExport.PointLight pl : probeLights.lights) {
					if (activeLights >= 4) {
						break;
					}
					lightWorld[0] = (pl.x - centerX) * worldScale;
					lightWorld[1] = (pl.y - centerY) * worldScale;
					lightWorld[2] = (pl.z - centerZ) * worldScale;
					lightWorld[3] = 1f;
					int o = activeLights * 4;
					Matrix.multiplyMV(lightPosView, o, modelViewMatrix, 0, lightWorld, 0);
					lightPosView[o + 3] = pl.quadraticAttenuation;
					lightCol[activeLights * 3] = pl.r;
					lightCol[activeLights * 3 + 1] = pl.g;
					lightCol[activeLights * 3 + 2] = pl.b;
					activeLights++;
				}
			}
			GLES30.glUniform1i(uLightCount, activeLights);
			GLES30.glUniform4fv(uLPos, 1, lightPosView, 0);
			GLES30.glUniform3fv(uLCol, 1, lightCol, 0);
			if (layers != null) {
				GLES30.glUniform3f(uFogColor, ((layers.fogColorRgb >> 16) & 0xFF) / 255f,
						((layers.fogColorRgb >> 8) & 0xFF) / 255f, (layers.fogColorRgb & 0xFF) / 255f);
				GLES30.glUniform1f(uFogStart, (float) layers.fogStart);
				GLES30.glUniform1f(uFogEnd, (float) layers.fogEnd);
				GLES30.glUniform3f(uWaterColor, ((layers.waterColorRgb >> 16) & 0xFF) / 255f,
						((layers.waterColorRgb >> 8) & 0xFF) / 255f, (layers.waterColorRgb & 0xFF) / 255f);
				GLES30.glUniform1f(uWaterNear, layers.waterNear);
				GLES30.glUniform1f(uWaterFar, layers.waterFar);
			} else {
				GLES30.glUniform3f(uFogColor, 0f, 0f, 0f);
				GLES30.glUniform1f(uFogStart, 1f);
				GLES30.glUniform1f(uFogEnd, 2f);
				GLES30.glUniform3f(uWaterColor, 0.073f, 0.169f, 0.24f);
				GLES30.glUniform1f(uWaterNear, 2662.4f);
				GLES30.glUniform1f(uWaterFar, 8000f);
			}
			int totalCorners = 0;
			for (Batch batch : batches) {
				if (batch.kind == 2) {
					GLES30.glEnable(GLES30.GL_BLEND);
					GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA);
					GLES30.glDepthMask(false);
					GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL);
					GLES30.glPolygonOffset(-2f, -2f);
				} else if (batch.kind == 1) {
					GLES30.glDisable(GLES30.GL_BLEND);
					GLES30.glDepthMask(true);
					GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL);
					GLES30.glPolygonOffset(-1f, -1f);
				} else {
					GLES30.glDisable(GLES30.GL_BLEND);
					GLES30.glDepthMask(true);
					GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL);
				}
				GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
				GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, batch.texture);
				GLES30.glUniform1i(uTex, 0);
				GLES30.glUniform1f(uUseColor, batch.useColor);
				GLES30.glUniform1f(uWaterMode, batch.kind == 2 ? 1f : 0f);
				GLES30.glUniform1f(uAlpha, batch.alpha);
				GLES30.glUniform1f(uUvMode, batch.planarUv ? 0f : 1f);
				GLES30.glUniform1f(uAlphaTest, batch.alphaTest ? 1f : 0f);
				GLES30.glUniform2f(uScroll, batch.scrollX, batch.scrollY);
				GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, batch.vbo);
				int stride = 11 * 4;
				GLES30.glEnableVertexAttribArray(0);
				GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0);
				GLES30.glEnableVertexAttribArray(1);
				GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4);
				GLES30.glEnableVertexAttribArray(2);
				GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4);
				GLES30.glEnableVertexAttribArray(3);
				GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 9 * 4);
				GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, batch.corners);
				totalCorners += batch.corners;
			}
			// The water pass turns depth writes off; restore them so the next frame's
			// depth clear works (glClear respects the depth mask).
			GLES30.glDepthMask(true);
			GLES30.glDisable(GLES30.GL_BLEND);
			GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL);
			if (!loggedFirstFrame) {
				loggedFirstFrame = true;
				int error = GLES30.glGetError();
				Log.i(TAG, "MESH FIRST_FRAME_ERROR=" + error + " drawnCorners=" + totalCorners
						+ " batches=" + batches.size() + " fogView=" + fogView
						+ " worldScale=" + worldScale + " source=" + source);
			}
		}

		private int link(String vertexSource, String fragmentSource) {
			int vs = GLES30.glCreateShader(GLES30.GL_VERTEX_SHADER);
			GLES30.glShaderSource(vs, vertexSource);
			GLES30.glCompileShader(vs);
			int[] ok = new int[1];
			GLES30.glGetShaderiv(vs, GLES30.GL_COMPILE_STATUS, ok, 0);
			Log.i(TAG, "MESH vertex compile=" + ok[0] + " " + GLES30.glGetShaderInfoLog(vs));
			int fs = GLES30.glCreateShader(GLES30.GL_FRAGMENT_SHADER);
			GLES30.glShaderSource(fs, fragmentSource);
			GLES30.glCompileShader(fs);
			GLES30.glGetShaderiv(fs, GLES30.GL_COMPILE_STATUS, ok, 0);
			Log.i(TAG, "MESH fragment compile=" + ok[0] + " " + GLES30.glGetShaderInfoLog(fs));
			int p = GLES30.glCreateProgram();
			GLES30.glAttachShader(p, vs);
			GLES30.glAttachShader(p, fs);
			GLES30.glLinkProgram(p);
			GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0);
			Log.i(TAG, "MESH link=" + ok[0] + " " + GLES30.glGetProgramInfoLog(p));
			GLES30.glDeleteShader(vs);
			GLES30.glDeleteShader(fs);
			return p;
		}
	}
}
