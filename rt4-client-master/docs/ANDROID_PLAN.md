# Running the real 9Lite client on Android - plan

Date: 2026-12-23. Status: Phase 0 spike done (2026-12-23) - the real desktop 9Lite
shell renders and accepts touch and keyboard input in the Android emulator (x86_64,
SD); Phase 1 not started. The previous native Android app was removed on 2026-12-23
(see `docs/PROGRESS.md`); the new app is in `android/`.

## 1. Short answer

Yes, the real desktop 9Lite client can run on Android without rewriting the plugins. The way
to do it is to put a real Android (bionic) OpenJDK runtime inside the app, in a second JVM
next to Android's ART runtime, and use Caciocavallo to render AWT/Swing off-screen into an
Android surface. The app then blits that frame to a `SurfaceView`/`TextureView` and sends
touch, mouse and keyboard events back into AWT.

This is not a theory. Three public projects already do this for the same code family:

| Project | What it runs | Stack | License |
|---|---|---|---|
| `CodyEdwin/runelite-mobile` | The real desktop RuneLite client, including its Swing UI and plugin panel | Bundled Java 17 (PojavLauncher/Amethyst base), Caciocavallo off-screen AWT to `TextureView`, patched Caciocavallo classes, Android shim for window fit/repaint/focus/popups, touch/mouse/key bridge, OpenGL via MobileGlues | LGPL-3.0 |
| `audaro/RuneMobile` | Real RuneLite engine and unmodified plugins, headless, with a native Compose UI on top | In-process OpenJDK 21 bionic arm64 (`dlopen(libjvm.so)` + `JNI_CreateJavaVM`), Caciocavallo AWT, headless bridge, CPU/GPU/117 HD renderers | BSD-2-Clause (own code) |
| `2009scape/2009Scape-mobile` | The RT4 2009scape client with custom plugins on Android | Pojav/Boardwalk base, Java runtime, RT4 plugins loaded from `pluginDir` (for example `MobileClientBindings`), HD by rewriting JOGL calls to LWJGL + GL4ES | GPL-3.0 |

`runelite-mobile` is the closest match to what we want: it shows the actual desktop Swing
client (not a reimplementation) on a phone. `RuneMobile` is the reference for the newer
OpenJDK 21 path and for real plugins with a native mobile UI. `2009Scape-mobile` is the
reference for the RT4 game client itself on Android.

**Recommendation: build a new Android app on the embedded-JVM route.** Use `runelite-mobile`
or Amethyst/PojavLauncher as the base, run the unmodified desktop 9Lite jars on Java 17 with
Caciocavallo, and start in SD mode. Run a Phase 0 spike before any larger work.

## 2. What "the real 9Lite client" is in this repo

The desktop build already stages everything needed:

* `shell.jar` (7.0 MB): 711 Java files - `LiteUI`, `ClientUI`, `LiteNavigation`,
  `LiteConfigPanel`, `LitePluginListPanel`, config/event bus and plugins.
* `client-1.2.0.jar` (8.8 MB): 435 Java files - the RT4 client:
  `GameShell`, `GameCanvas`, `GlRenderer`, scene, cache, network.
* 82 plugin folders, 70 registered in `LitePluginManager`, about 56,300 lines and 449
  settings generated from `@ConfigItem` / `@ConfigGroup`.
* Whole runtime library folder: 31 MB (`build/appimage/9Lite.AppDir/usr/lib/9lite/lib`).
  It includes FlatLaf 3.4, Guice 4.1, Guava, Gson, SLF4J, JNA 5.9, JOGL 2.4 and Kotlin 1.4.
* The AppImage adds a 56 MB x86_64 jlink Java 11 runtime. That runtime is glibc/x86_64 and
  cannot be reused on Android; the app needs a bionic arm64 OpenJDK runtime.

The deleted native Android track reimplemented only a small part of this (18 adapted plugins
in its sidebar). The embedded-JVM route avoids native reimplementation: all 82 plugin folders
and 70 registered plugins come from the desktop jars unchanged.

Desktop target versions: shell Java 11, client Java 8, Kotlin 1.4.10. A Java 17 or 21
Android runtime can run the shell's Java 11 classes unchanged.

## 3. Why the desktop app does not run on Android today

1. **ART has no `java.desktop`.** Android's own runtime has no AWT, Swing, Java2D or
   `javax.sound`; an Android app cannot ship `java.*` classes for ART. An embedded OpenJDK
   JVM does not have this limit: it carries its own `java.desktop`, fonts and Java2D.
2. **JOGL HD has no Android context.** The existing `lib/jogl-all-natives-android-aarch64.jar`
   only contains `libjogl_mobile.so` and `libnewt_head.so` (about 260 KB), not a desktop
   GL2/GL3bc drawable. Caciocavallo's virtual AWT has no JAWT/native GL window, so
   `GlRenderer` cannot create its JOGL drawable. This blocks HD, not SD.
3. **Desktop window and OS assumptions.** The shell uses a desktop window, tray icon,
   Windows-only `WinUtil` via JNA, `xdg-open` for links, desktop file paths and
   `java.io.tmpdir=/tmp`. Small Android shims are needed.
4. **Different lifecycle.** Android pauses/backgrounds/kills apps; the desktop client expects
   a permanent process and a top-level frame.

Items 1 and 3 are solved by the embedded-JVM plus shim approach. Item 2 only affects HD.

## 4. Two feasible routes

### Route A (recommended first): run the unmodified desktop 9Lite application

Run `net.runelite.client.LiteUI` and all 9Lite jars unchanged in an embedded OpenJDK 17/21
JVM, render the whole Swing UI plus the RT4 game canvas off-screen with Caciocavallo, and
show that virtual screen in the Android app. This gives the real shell, the real sidebar,
the real settings, all 82 plugin folders and the real client logic at once.

Base it on `runelite-mobile` (or Amethyst/PojavLauncher plus the Caciocavallo17 patches and
Android shim from `runelite-mobile`). Its launcher already provides:

* bionic OpenJDK runtime staging and unpacking;
* Caciocavallo17 launch arguments (`-javaagent`, `-Dawt.toolkit=...`,
  `-Djava.awt.graphicsenv=...`, `--add-opens`), with no Java 8 bootclasspath hack;
* an off-screen screen buffer copied to an Android `TextureView`/`SurfaceView`;
* touch, mouse and keyboard input bridged back into AWT;
* a window-fit/repaint/focus/popup shim in front of RuneLite on the classpath;
* mobile touch mode (tap, drag camera, long-press right-click, pinch, soft keyboard);
* OpenGL-through-MobileGlues support for the GPU path.

What 9Lite needs on top of that base:

* **Assets:** the 31 MB of 9Lite jars (or a trimmed set), `config.json`, `xteas.json`,
  and the bionic arm64 JRE archive (OpenJDK 21 arm64 is about 27 MB compressed; OpenJDK 17
  is also available from Amethyst/Pojav builds). Strip non-Android JOGL/gluegen native jars.
  APK estimate before testing: roughly 80-120 MB for one ABI.
* **Entry point:** launch `net.runelite.client.LiteUI` with `user.home`, `java.io.tmpdir`
  and config/cache paths pointed at the app's private `filesDir`.
* **9Lite Android shim (small, classpath-first or patched):**
  * disable the tray icon and FlatLaf native window border/decorations;
  * skip `WinUtil`/JNA desktop calls and `xdg-open` (open links with an Android intent);
  * fit the virtual screen to the device (letterbox or scale around 1280x720 first);
  * route file dialogs/screenshots to app storage;
  * fix repaint, focus and popup behavior on Caciocavallo (reuse the `runelite-mobile` shim
    lessons);
  * write a small first-run server address form (host and port), or use a prepared
    `config.json` in app storage.
* **Input:** build a touch overlay based on the reference projects' touch modes, and send
  AWT mouse events (left/right click, move, drag, wheel) and key/char events through the
  bridge. Text fields need Android IME -> AWT key events plus clipboard.
* **Display mode:** start in SD (software renderer). The RT4 SD path draws through
  `GameCanvas`/`FrameBuffer`; it does not need JOGL. Keep HD off until the renderer work
  below is done.
* **Audio:** test `javax.sound.sampled` in the bionic JRE. If it is missing or broken,
  bridge `SignLinkAudioChannel`/`AudioChannel` to Android `AudioTrack`, like
  `2009Scape-mobile` did for RT4.
* **Lifecycle:** foreground service/keepalive, pause rendering in background, and either
  reconnect or stop cleanly when Android kills the process.

Expected result: the real desktop 9Lite window (with its real sidebar, Configuration,
Plugins list, plugin settings and plugin panels) rendered on Android, with the real game
behind it. The look on a phone is desktop-like, not stock mobile; that is the tradeoff for
getting exact parity quickly.

### Route B (better touch UX, more work): real engine and plugins, native mobile UI

This is the `RuneMobile` model. The embedded JVM runs real 9Lite/RT4 headless (AWT only
for the game canvas/overlays), and the app keeps a native Android HUD/sidebar/settings UI.
The real plugin classes and configs run, but plugin Swing panels are replaced by native
screens. This needs:

* a headless boot seam in 9Lite (the current `LiteUI` always creates the Swing `ClientUI`;
  `Rt4EventBridge`, `OverlayLayer` and `LitePluginManager` are already mostly separable);
* native screens for plugin settings (generated from real `@ConfigItem` metadata) and for
  the 23 plugin folders with Swing `PluginPanel` subclasses;
* native overlay rendering and touch handling over the real game frame.

This is the long-term product shape if the desktop Swing UI feels too small or awkward on
a phone. It is more work than Route A, so it is better as a follow-on after Route A proves
the JVM/engine/plugin stack, unless the desktop look is rejected up front.

### Route C: the old native reimplementation (removed)

Not recommended. The desktop has 70 registered plugins, 82 folders, about 56,300 lines and
449 settings. Reimplementing them one by one will always lag the desktop, and the deleted
native app had only 18 adapted plugins in its sidebar. The embedded-JVM route removes that
gap for free.

### Route D: Termux/proot + X11/VNC (reference only)

Running the real desktop client in a Linux proot with X11/VNC (the guide used for
2009scape offline on Android) proves the client can run, but it needs a second app, a
large rootfs, manual setup and poor touch/audio integration. It is useful only as a
reference test, not as the 9Lite app.

## 5. Proposed target architecture (Route A)

```
Android app (Kotlin/Java)
  |- assets: bionic arm64 OpenJDK 17/21 JRE (unpacked to filesDir/jvm on first run)
  |         9Lite jars: shell.jar + client-1.2.0.jar + runtime deps (31 MB)
  |         9Lite config.json, xteas.json, Android shim jar
  |- native bootstrap (C++/CMake): dlopen(libjvm.so) -> JNI_CreateJavaVM
  |    |- embedded HotSpot JVM (JIT works on Android without root)
  |         |- Caciocavallo AWT (virtual screen, e.g. 1280x720)
  |              |- unmodified 9Lite: LiteUI -> ClientUI + LiteNavigation + 82 plugins
  |                   + RT4 Client (SD renderer; GameCanvas/FrameBuffer)
  |         |- Android shim jar first on classpath (window fit, tray off, paths, links)
  |    |- JNI calls: read screen pixels (int[]), send AWT mouse/key/char/clipboard events
  |- SurfaceView/TextureView: copy RGB frame from JNI to Android surface
  |- touch/IME overlay: touch gestures -> AWT events; soft keyboard -> key events
  |- launcher/first run: server address + port form
  |- foreground service: keep JVM alive / pause render in background
```

Key JVM settings observed in the working references:

* `-Djava.awt.headless=false`
* `-Dcacio.managed.screensize=<w>x<h>`
* `-Dawt.toolkit=com.github.caciocavallosilano.cacio.ctc.CTCToolkit` (Java 17/21 with
  Caciocavallo17/cacio-tta agent) or the Pojav Java 8 `net.java.openjdk.cacio.ctc` path
* `-Djava.awt.graphicsenv=com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment`
* `-Djava.io.tmpdir=<filesDir>/tmp` (default `/tmp` is missing in the app sandbox)
* `-Xmx512m` (runelite-mobile and RuneMobile both use 512 MB; tune later)
* `android:allowNativeHeapPointerTagging="false"` for HotSpot on bionic (RuneMobile note)
* Keep the JRE in assets, not `jniLibs`, and `dlopen` by absolute path; align native
  libraries for 16 KB pages.

## 6. Hard parts and unknowns

| Risk | Status / plan |
|---|---|
| Does FlatLaf 3.4 and 9Lite's custom Swing UI render under Caciocavallo17? | Not tested with 9Lite. RuneLite's Swing client works in `runelite-mobile`; FlatLaf native window borders/decorations must be disabled. Fallback: Metal look and feel, or patch FlatLaf calls. Test first on desktop with Caciocavallo before an Android build. |
| Does RT4's SD `GameCanvas` work under Caciocavallo on Java 17/21? | RT4 on Android under Caciocavallo is reported in PojavLauncher logs (`rt4.jar` with custom plugins), and 9Lite's SD renderer is the shared RT4 code. Needs a 9Lite-specific check. |
| JOGL HD | Blocked on Caciocavallo (no JAWT/GL window). Keep SD first. Later options: (a) the `2009Scape-mobile` route - rewrite JOGL calls to LWJGL + GL4ES, already proven for RT4 HD on Android; (b) a JOGL native bridge over EGL + MobileGlues, like RuneMobile/runelite-mobile's `librlawt`/GL facade. 9Lite's HD uses GL2 fixed-function/VBOs and ARB assembly in `LiquidMaterialRenderer`, so GL4ES compatibility is a question. |
| Audio (`javax.sound.sampled`) | Check in the bionic JRE; if it fails, bridge `SignLinkAudioChannel`/`AudioChannel` to Android `AudioTrack` via a small plugin or Java callback. |
| Touch/IME ergonomics | Desktop UI is mouse-sized. Start with a virtual screen that matches the phone's aspect and runelite-mobile's touch mode; letterbox if needed. Soft keyboard must map to AWT key/char events; test chat, login and config text fields. |
| Performance and heat | Off-screen Java2D + software SD is CPU-heavy; RuneMobile notes Android CPU rendering is sensitive to thermal state. Expect 30-60 fps SD depending on device; test on a real phone. GPU path only after HD. |
| APK size and memory | One ABI (arm64-v8a) first: JRE archive about 27 MB compressed + 31 MB jars + native libs, likely 80-120 MB APK. JVM heap 512 MB on top of ART. minSdk 28, arm64 only initially. |
| Emulator | The local AVD is x86_64; RuneMobile's JRE pin is arm64. For a spike, use an x86_64 JRE from Amethyst/Pojav builds, or test on a real arm64 phone. Production targets arm64-v8a. |
| Background/lifecycle | Desktop expects a permanent window; use a foreground service and pause/resume the render loop, or accept disconnect on background. |
| Licenses | 9Lite is AGPL-3.0. PojavLauncher/Amethyst/runelite-mobile are LGPL-3.0 (compatible with AGPL-3.0 if notices and source obligations are kept); OpenJDK and Caciocavallo are GPLv2 with Classpath Exception; MobileGlues/GL4ES have their own licenses. Update `docs/THIRD_PARTY.md` before shipping any reused code or runtime. No Jagex art is added. |

## 7. Suggested work plan

### Phase 0 - Go/no-go spike (rough estimate: 1-3 days)

Goal: prove the unmodified 9Lite desktop shell and plugins render and accept input in SD
mode under the embedded JVM.

1. Desktop dry run: run `LiteUI` on a host Java 17 with Caciocavallo17 (cacio-tta) and a
   virtual screen, capture a screenshot. This finds FlatLaf/Swing/JNA mismatches before
   touching Android.
2. Android spike: fork or copy `runelite-mobile` / Amethyst Pojav launcher, replace the
   RuneLite jars with the 9Lite jars (`build/appimage/9Lite.AppDir/usr/lib/9lite/lib/*.jar`
   plus `config.json`/`xteas.json`), launch `net.runelite.client.LiteUI` with a 1280x720
   Caciocavallo screen, and show it in the emulator or on a phone.
3. Check: real sidebar tabs, Plugins list with all desktop plugins, one plugin setting
   change, Notes/XP Tracker panel, SD login and walking, soft keyboard text input.
4. Go/no-go: if it renders and accepts input, continue. If touch/UI is unusable, decide
   between continuing with shims or switching to Route B (native UI over the real JVM).

### Phase 1 - Real 9Lite Android app (rough estimate: 1-2 weeks)

* Launcher screen with server address/port form, PLAY, logs and settings.
* Asset installer for the JRE and jars, first-run unpack, version markers.
* 9Lite Android shim: window fit, repaint/focus/popups, tray/JNA/FlatLaf native bits off,
  link opening via intent, app-private paths and temp dir.
* Touch overlay based on the reference projects' touch modes, mapped to AWT mouse/key
  events; soft keyboard and clipboard.
* Foreground service, background pause, crash/log capture.
* Audio: verify JavaSound or add the Android audio bridge.
* Build debug and release APKs for arm64-v8a; verify on the emulator and a real phone.

### Phase 2 - HD renderer (rough estimate: 1-3+ weeks, separate decision)

Evaluate the `2009Scape-mobile` LWJGL/GL4ES rewrite of JOGL or a JOGL-on-EGL/MobileGlues
bridge; keep SD as the safe fallback. Do not start this until Phase 0/1 are proven.

### Phase 3 - Optional mobile UX

If the desktop shell is usable but small on a phone, add scaling presets, a touch-friendly
overlay or move plugin panels/settings to native UI gradually (Route B), still backed by
the real JVM and real plugin classes.

## 8. Next step

Approve and start a Phase 0 spike on the embedded-JVM + Caciocavallo route. Use
`runelite-mobile`/Amethyst as the base. Do not write native plugin ports.

## 9. References

* `CodyEdwin/runelite-mobile`: <https://github.com/CodyEdwin/runelite-mobile> - real desktop
  RuneLite on Java 17 via Caciocavallo and an Android shim; LGPL-3.0; based on
  PojavLauncher/Amethyst.
* `audaro/RuneMobile`: <https://github.com/audaro/RuneMobile> - real RuneLite headless on
  bionic OpenJDK 21 with Caciocavallo, native Android/iOS UI, CPU/GPU/117 HD; architecture
  docs under `docs/dev/`.
* `2009scape/2009Scape-mobile`: <https://github.com/2009scape/2009Scape-mobile> - RT4 client
  on Android via Pojav/Boardwalk, custom plugins, JOGL-to-LWJGL/GL4ES HD rewrite; GPL-3.0.
* `AngelAuraMC/Amethyst-Android` and `PojavLauncherTeam/PojavLauncher`: JVM bootstrap,
  input bridge and bionic OpenJDK builds for Android (8/17/21).
* `AngelAuraMC/angelauramc-openjdk-build` releases: JRE 21 Android arm64 archive (~27 MB).
* PojavLauncher issue #5177 and the posted PojavLauncher log with `rt4.jar` and RT4 plugins
  running under Caciocavallo on Android.
