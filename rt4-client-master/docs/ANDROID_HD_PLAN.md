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

## Recommended next step

Treat GLES HD as its own phase (Android Phase 6 in `docs/ANDROID_PLAN.md`):

1. Spike: create an EGL14 / GLES 3 context in a test `SurfaceView`, clear the
   screen and draw one textured, lit `GlModel` chunk and the login background.
2. Report go/no-go with screenshots.
3. Only if go: port the remaining `Gl*` classes and material shaders, then turn
   HD/GPU on by default with SD as the fallback.

No code in this note changes the renderer; GPU and HD stay off (SD only) until
the GLES backend exists and passes the checks.
