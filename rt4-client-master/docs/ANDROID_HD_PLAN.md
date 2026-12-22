# 2009Lite Android HD (GPU) feasibility note

Status: **not implemented**. The Android app is SD (software raster) only. This
note records what HD would take, from the source, before any GLES code is
written. It answers the request to enable "GPU and HD by default" on Android:
that cannot be done by a setting today, because no Android GPU renderer exists
yet.

## What exists today

| Item | Android today |
|---|---|
| SD renderer | Shared software rasteriser writes `int[]` pixels; `GameView` copies them to a `Bitmap` on a `SurfaceView` |
| HD renderer | `android/core/src/platform/java/rt4/GlRenderer.java` is a stub: `enabled = false` and empty entry points |
| Display mode | `DisplayMode.setWindowMode` turns any HD request (`newMode > 0`) back into SD and stores SD |
| Shared HD classes | `client/src/main/java/rt4/Gl*.java`, material renderers, `FogManager`, `LightingManager`, `ShadowManager`, `SceneGraph` HD paths |
| Desktop GL library | JOGL 2.4.0 `lib/jogl-all.jar` is on the Android classpath as `compileOnly` only; it is never loaded on the device |
| Resizable SD | Code exists (`GlobalConfig.RESIZABLE_SD` -> `DisplayMode.applyResizableSd`); now wired to `config.json` `resizableSd` and the right sidebar switch |

## What the desktop HD renderer uses

Measured from the shared source: **26 files** refer to JOGL `GL2` or
`GlRenderer.gl`, about **10,200 lines** in total. The largest are
`GlModel.java` (3,607 lines), `GlRenderer.java` (1,136), `GlSprite.java` (583),
`LightingManager.java` (489), `ShadowManager.java` (440), `GlTile.java` (395),
`GlTexture.java` (327), `FogManager.java` (312), `GlRaster.java` (277) and the
six material renderers (`Liquid`, `Specular`, `Underwater`, `Waterfall`,
`Water`, `Unlit`, about 1,000 lines together).

The code makes **98 distinct `GL2` calls** using **142 constants**. In groups:

* fixed-function transforms: `glMatrixMode`, `glLoadIdentity`, `glLoadMatrixf`,
  `glPushMatrix`, `glPopMatrix`, `glTranslatef`, `glRotatef`, `glScalef`,
  `glOrtho`;
* fixed-function lighting and fog: `glLightf`, `glLightfv`, `glLightModelfv`,
  `glColorMaterial`, `glShadeModel`, `glFogf`, `glFogfv`, `glFogi`,
  `glPointParameterf(vf)`;
* texture units and combine: `glActiveTexture`, `glClientActiveTexture`,
  `glMultiTexCoord2f`, `glTexEnv(f/fv/i)`, `glTexGen(fv/i)`, `glTexImage1D`,
  `glTexImage2D`, `glTexImage3D`, `glTexStorage2D`, `glTexSubImage2D`,
  `glGenerateMipmap`, `glBindTexture`, `glTexParameter(f/i)`;
* immediate mode and display lists: `glBegin`, `glEnd`, `glVertex2f`,
  `glColor3ub/4f/4ub`, `glTexCoord2f`, `glNormalPointer`, `glGenLists`,
  `glNewList`, `glCallList`, `glDeleteLists`;
* client arrays and VBOs: `glEnableClientState`, `glDisableClientState`,
  `glVertexPointer`, `glColorPointer`, `glTexCoordPointer`,
  `glInterleavedArrays`, `glGenBuffers`, `glBindBuffer`, `glBufferData`,
  `glBufferSubData`, `glDeleteBuffers`, `glDrawElements`;
* ARB assembly programs: `glGenProgramsARB`, `glBindProgramARB`,
  `glProgramStringARB`, `glProgramLocalParameter4fARB` / `4fvARB`
  (`LiquidMaterialRenderer` etc. embed `!!ARBvp1.0` / `!!ARBfp1.0` strings);
* pixel paths: `glDrawPixels`, `glCopyPixels`, `glReadPixels`, `glRasterPos2i`,
  `glPixelZoom`, `glDrawBuffer`, `glReadBuffer`;
* state: `glEnable`, `glDisable`, `glPushAttrib`, `glPopAttrib`, `glAlphaFunc`,
  `glBlendFunc`, `glDepthMask`, `glDepthFunc`, `glCullFace`, `glPolygonMode`,
  `glScissor`, `glViewport`, `glClear`, `glClearColor`, `glClearDepth`.

## What Android has instead

Android exposes OpenGL ES 2.0 / 3.0 / 3.2 through `android.opengl.GLES30` and
`EGL14`. ES 3 has shaders, VBOs/VAOs, 2D and 3D textures, FBOs, instancing and
MSAA configs, but **no fixed-function pipeline at all**: no matrix stack, no
built-in lights/fog/tex-env, no `glBegin`/`glEnd`, no display lists, no ARB
assembly programs, no `glDrawPixels`. Every fixed-function feature the client
uses has to become a uniform plus a GLSL ES shader, and every display list or
immediate-mode block has to become a vertex buffer.

## Options

**A. Port the HD renderer to GLES 3 with GLSL ES shaders (recommended).**
Keep the desktop JOGL classes untouched and add Android replacements in
`android/core/src/platform/java/rt4/` (the same pattern the SD files already
use: original excluded, Android file with the same name):

* `GlRenderer`: EGL14 context on the `SurfaceView` (or `TextureView`), matrix
  stack in Java, uniform upload, one GLSL ES program per material type
  (unlit textured, lit textured, water/liquid, specular, underwater, waterfall),
  a 2D textured/coloured batch for `GlSprite`, `GlFont`, `GlIndexedSprite` and
  `GlRaster`, and FBO support for the shadow/underwater passes if they depend
  on it;
* `GlModel` / `GlTile` / `GlVertexBufferObject`: same geometry code, GL calls
  mapped to `GLES30` (indices, VBO upload, draw elements), attributes instead of
  fixed-function pointers;
* `GlTexture`: `GLES30.glTexImage2D`/`glCompressedTexImage2D`; 1D/3D textures
  replaced by 2D textures where they are only lookup tables;
* ARB programs: hand-written GLSL ES equivalents (the liquid vertex program is
  the only ARB program family);
* lights, fog, shadows: the existing Java logic that computes light/fog values
  stays; only the GL state calls become shader uniforms;
* MSAA and anisotropic filtering: EGL14 config selection (`EGL_SAMPLE_BUFFERS`,
  `EGL_SAMPLES`) and `GL_EXT_texture_filter_anisotropic`;
* `DisplayMode` / `GlRenderer.enabled`: let HD switch on only after the GLES
  context initialises; keep SD as the fallback on any failure.

**B. Write a JOGL `GL2` shim over GLES.** Provide `com.jogamp.opengl.GL2`
classes in the Android module and emulate fixed-function state in Java,
translating batches to GLES shaders. This keeps the 26 source files unchanged
but is larger than option A, slower (software matrix/light evaluation per
vertex), and every JOGL type in the shared source becomes a dependency to
maintain.

**C. Keep SD only.** No new renderer; SD already works. `Resizable SD` gives a
full-screen software image at the device resolution.

## Risks and unknowns

* No GLES context has been created in this project yet; emulator `-gpu guest`
  and real phones must be checked for ES 3.0 support.
* Geometry submission in `SceneGraph`/`GlModel` is the hot path; a naive port
  will be slow until draw calls are batched.
* Texture formats (GL_ALPHA, luminance, paletted textures) need ES conversions.
* Shadow and underwater passes may depend on specific FBO/depth-texture support.
* HD is a rewrite of the renderer's submission layer, not a switch. Size
  estimate for option A: about 4,000-6,000 lines of new/adapted Java plus
  shaders, and several emulator/device check cycles.

## Spike result (2026-12-21): GO on the emulator (software GL)

Step 1 was done with a small debug activity, `GlesProbeActivity` (launch:
`adb shell am start -n com.lite2009.android/.GlesProbeActivity`). It requests a
GLES 3 context through `GLSurfaceView`, compiles GLSL ES 3.00 shaders, uploads a
generated brick texture with mipmaps plus a VBO/EBO, and draws a rotating
lit textured cube with depth test and distance fog. The game's SD renderer was
not changed; HD is still off in the game.

* `GL_VERSION`: `OpenGL ES 3.1 (ANGLE 2.1.17841 ...)`, `GLSL ES 3.10`
* `GL_RENDERER`: Android Emulator OpenGL ES Translator (ANGLE on SwiftShader)
* `MAX_TEXTURE_SIZE=8192`, `MAX_SAMPLES=4`, `ANISOTROPY_EXT=false` (SwiftShader)
* vertex/fragment shader compile = 1, program link = 1, all uniforms found
* `GLES_ERROR_AFTER_SETUP=0`, `FIRST_FRAME_GL_ERROR=0`
* screenshot: `android_gles_spike.png`

Limits: this is software GL on the emulator, not a phone GPU. MSAA configs were
not requested, anisotropy could not be tested on SwiftShader, and the cube is
not game geometry (`GlModel`/`GlTile`/`SceneGraph`, login background, terrain
chunk, shadow/underwater FBO, liquid shader are all still untested).

## Recommended next step

Treat GLES HD as its own phase (Android Phase 6 in `docs/ANDROID_PLAN.md`):

1. ~~Spike: create a GLES 3 context and draw one textured, lit scene.~~ Done
   (2026-12-21, go on the emulator, `GlesProbeActivity`).
2. ~~Spike 2: feed one real game mesh through GLES shaders.~~ Done (2026-12-21,
   go on the emulator): `GlesMeshProbeActivity` copies the largest `SoftwareModel` in
   the live `SceneGraph.tiles` (a 1707-triangle scenery cart) via `ModelMeshExport`
   and draws it with GLSL ES 3.00, no GL errors (`android_gles_mesh_spike.png`).
   Limits: SD model, not `GlModel`; untextured; no terrain, materials, shadow or
   underwater pass. (Step 3 below adds a real cache texture.)
3. ~~Spike 3: textured real game mesh with cache texture.~~ Done (2026-12-21, go on
   the emulator): `GlesMeshProbeActivity` loads texture id 8 (128 px, 16384 pixels)
   through `Rasteriser.textureProvider`, batches triangles by texture id and draws a
   tree with planar UVs, no GL errors (`android_gles_textured_spike.png`).
4. ~~Spike 4: terrain tiles (`PlainTile`/`ShapedTile`) and multi-texture batching in
   GLES.~~ Done (2026-12-21, go on the emulator): `TerrainMeshExport` copies a 29x29 tile
   window (742 plain tiles, 99 shaped tiles, 1799 triangles, 311 textured) and
   `GlesMeshProbeActivity` draws it with world UVs, real cache ground texture 669
   (128 px), 2 batches, no GL errors (`android_gles_terrain_spike.png`).
   Limits: one textured ground id in the window; single SD ground layer (no underlay+
   overlay combine); no liquid/material/fog/shadow pass. `--ez model true` keeps the
   model spike.
5. ~~Spike 5: HD ground layers (underlay/overlay/water) in GLES.~~ Done (2026-12-21,
   go on the emulator): `TerrainLayersExport` reads the retained HD ground arrays
   (`tileUnderlays`/`tileOverlays`/`tileShapes`/`tileHeights`) and builds underlay
   colour/texture, flat overlay colour/texture and water batches; the probe draws them
   with a translucent scrolling water shader (840 underlay, 159 overlay, 171 water
   tiles, 67 shaped overlays skipped, 6 batches, no GL errors,
   `android_gles_terrain_layers_spike.png`). `SceneGraph.retainGroundLayers` is true only
   on Android (about 170 KB); SD is unchanged.
   Limits: shaped overlays skipped, one colour per underlay tile (no smoothing/lightness
   map), simple water shader (not the HD liquid material), no fog/shadows/light map.
6. ~~Spike 6: live scenery, walls and ground decor on the layered terrain with
   cutout textures, texture scroll and fog.~~ Done (2026-12-21, go on the emulator):
   `SceneModelsExport` exports 537 models (56882 triangles, 95 skipped) from the loaded
   level-0 window in world coordinates (scenery yaw, ground decor, walls primary/secondary,
   wall decor primary, model Y negated to match terrain Y up); `GlesMeshProbeActivity`
   draws terrain non-water -> models -> water with planar UVs, alpha test on non-opaque
   textures (black-pixel cutout approximation), `getAnimationType`/`getTextureSpeed`
   scroll and distance fog; 3 model batches, 9 batches total, no GL errors
   (`android_gles_models_spike.png`). `--ez modelsOnly true` draws models only.
   Limits: planar UVs for model textures, wall decor secondary and wall draw flags
   skipped, no non-water animated texture in the window to confirm scrolling, fixed fog
   constants, level 0 only. Cutout textures now use the cache alpha channel through
   `TextureProvider.getRgbaBytes` (spike 7, `android_gles_models_alpha_spike.png`).
   Shaped overlays (shape != 0) are exported from `ShapedTile` overlay triangles since
   spike 8 (`android_gles_shaped_overlays_spike.png`, 226 overlay tiles, 0 skipped).
   The SD terrain light map (`retainedTileLightness`) is applied per corner since spike 9
   (`android_gles_terrain_light_spike.png`) and as relative per-vertex model shading since
   spike 10 (`android_gles_model_light_spike.png`); HD dynamic lights are still missing.
7. ~~Spike 11: scene fog colour, depth and range from the real client atmosphere.~~ Done
   (2026-12-21, go on the emulator): `TerrainLayersExport` exports `fogColorRgb`, `fogDepth`,
   `fogStart`, `fogEnd` from `FogManager.chunksAtmosphere` and `GlobalConfig.VIEW_DISTANCE`/
   `VIEW_FADE_DISTANCE`; the probe uses linear world-unit fog and the fog colour as clear
   colour, no GL errors (`android_gles_scene_fog_spike.png`, 10 batches, 178746 corners).
   Limits: the 29-tile probe window is inside the fog start distance (8119), so distance fog
   blending at the far edge is not visible; water fog is not in the probe.
8. ~~Spike 12: HD water colour and depth blend.~~ Done (2026-12-21, go on the emulator):
   `TerrainLayersExport` exports `waterColorRgb`, `waterNear`, `waterFar` from
   `WaterMaterialRenderer` constants and the centre chunk's Environment light values; the probe
   water pass blends its scrolling texture toward that colour by world distance
   (`android_gles_water_material_spike.png`, `waterColor=142f43`, 9 batches, no GL errors).
   Limits: no noise-texture modulation or specular term, pitch fixed at 128.
9. ~~Spike 13: HD-style per-triangle model UVs from the texture anchor triangle.~~ Done
   (2026-12-21, go on the emulator): `ModelMeshExport` uses the type-0 `GlModel` anchor-plane
   projection for per-corner UVs and the probe draws model textures with them
   (`android_gles_model_uv_spike.png`, 9 batches, 178026 corners, no GL errors). Limits:
   type-0 textures only, no per-triangle wrap flags or texture matrix.
10. ~~Spike 14: HD dynamic point lights in GLES.~~ Done (2026-12-21, go on the
    emulator): `LightsExport` reads the map lights the client loaded into
    `LightingManager.lights` (recovering the world row from the tile height grid, world
    height = tile height + the light's vertical field) and picks up to 4 lights near the
    probe window. `GlesMeshProbeActivity` passes them in view space and the shader adds
    `diffuse * max(dot(n, L), 0) * 1 / (1 + q * d^2)` before fog
    (`android_gles_dynamic_lights_spike.png`, 9 batches, no GL errors; warm light pools
    visible on the terrain). To load lights on Android without GlRenderer,
    `SceneGraph.retainLights` (Android only, true in `MainActivity`) lets `readTerrain`
    and `readDynamicTerrain` read the environment and lights; `LightingManager.addLight`
    allocates the light array if needed. SD still renders normally.
    Limits: attenuation is the 1/(1 + q*d^2) approximation (not the desktop fixed-function
    formula), additive 0.9 scale, no light meshes/sprites, no shadows, only the 4 nearest
    lights to the window centre, one level, and the probe scene still rotates.
11. ~~Spike 15: real fog range crossed by the probe camera (`--ez fogView true`).~~ Done
    (2026-12-21, go on the emulator): the probe camera moves to view position (0, 2.4, 4.6)
    looking at (0, -0.15, 0), fixed (no rotation), field of view 20 deg. With
    `worldScale=5.9267244E-4` the window spans about 5900..9600 world units from the
    camera, so the fog range (fogStart=8119, fogEnd=8796) is crossed: the near terrain is
    clear and the far edge fades fully into the fog colour (`android_gles_scene_fog_view_spike.png`,
    9 batches, 178026 corners, `FIRST_FRAME_ERROR=0`). Limits: still a fixed probe camera
    over the 29x29 window, not the live player camera; water pass uses the same fog
    formula; no HD live renderer switch yet.
12. ~~Spike 16: probe follows the live player camera (`--ez liveCamera true`).~~ Done
    (2026-12-21, go on the emulator): the exported window is centred on the real camera
    look-at tile and plane (`Camera.cameraX/cameraY`, `Player.plane`), the terrain,
    model and light exports use that level, and the view matrix comes from
    `Camera.renderX/renderY/renderZ` (eye) and the look-at point (look-at tile height +
    64), 50 deg FOV. Scene heights are negative upward, so the camera up vector is
    (0, -1, 0); the probe scene does not rotate in this mode. Log:
    `source=terrain level=0 center=49,54 ... liveCamera cam=6416,6042,-708 target=6310,6944
    pitch=128 yaw=38`, `FIRST_FRAME_ERROR=0`, drawnCorners=307521, 7 batches;
    screenshot `android_gles_live_camera_spike.png` shows a right-side-up forward view
    over the player's terrain with fog at the horizon.
    Limits: it is a one-time snapshot of the camera (the activity does not follow later
    camera movement), the probe exports all level-0 models including roofs that SD
    removes around the player, and no player/NPC/other entity models or animations are
    drawn; the probe is not the live game renderer yet.
13. ~~Spike 17: live camera view updates every frame.~~ Done (2026-12-21, go on the
    emulator): `MeshRenderer.onDrawFrame` recomputes the view matrix from the current
    `Camera` fields (same mapping and up vector as step 12) before each frame, and
    logs again when the camera position, yaw or pitch changes. Log:
    `liveCamera eye=... cam=6230,6095,-708 target=6313,7000 pitch=128 yaw=2018`,
    `FIRST_FRAME_ERROR=0`, then `liveCamera followFrames=60 ...` after 60 frames;
    no crash.
    Limits: the exported terrain/model window is still fixed at start (no re-export
    when the player leaves it), the probe activity still covers the game so the player
    cannot move the camera during the test; movement was not observed, only the
    per-frame update call and the static view.
14. Next: port the remaining GLES renderer pieces (roof removal, entity models, shadows,
    light meshes, window re-export when the player moves) and start the live renderer
    switch in the Android game view with SD as the fallback, then turn HD/GPU on by
    default.

No code in this note changes the renderer; GPU and HD stay off (SD only) until
the GLES backend exists and passes the checks.
