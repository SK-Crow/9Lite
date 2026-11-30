# 9Lite shell plan (Phase 3, step 1)

Scope: vendoring RuneLite's real shell (`ClientUI` and friends) around the RT4
client, with 9Lite branding and no contact with RuneLite's servers. This file
is the dependency walk and go/no-go input for step 3. No code has been copied
yet; nothing here is committed to the build.

Facts below were read from `runelite-master/` (BSD-2-Clause) on 2026-11-29.

## Source survey (measured with `find`/`wc`)

| Area | Files | Lines | Role for the shell |
|---|---|---|---|
| `ui/` total | 96 | 16,520 | frame, sidebar, toolbar, panels, splash, LAF hooks, overlays |
| `ui/components/` | 23 | 3,515 | buttons, text fields, list renderer, progress bars, colour picker, material tabs |
| `ui/laf/` | 8 | 813 | FlatLaf-based dark look-and-feel |
| `ui/overlay/` | 46 | 8,406 | overlay system (Phase 3 step 6, optional) |
| `plugins/config/` | 15 | 4,800 | Configuration button, plugin list, config panels |
| `config/` | 34 | 5,360 | `ConfigManager`, `@ConfigItem` proxy, profiles, `RuneLiteConfig` |
| `plugins/` all | 921 | 171,560 | **not** to be copied; only `Plugin`, `PluginDescriptor`, `PluginManager`, `camera`, `gpu` config interfaces |
| `runelite-api/` | 299 | — | interfaces the UI compiles against; copied wholesale as stubs |
| binary resources | 679 | — | icons, fonts, one notification sound (audit below) |

`ClientUI` alone is 1,627 lines and is the risk centre: it owns the frame,
sidebar, tray icon, menus, notifications, screenshots, exit confirmation and
the game canvas. `ClientToolbar` (75 lines) and `ClientToolbarPanel` are thin
wrappers around it. `ConfigPlugin` is only 129 lines but pulls the whole config
UI.

## Dependency walk

### A. Copy as-is (no RT4 coupling)

| Class | Notes |
|---|---|
| `ui/ColorScheme`, `ui/JagexColors`, `ui/SkillColor` | colours only; change brand accent later if wanted |
| `ui/Activatable`, `ui/DynamicGridLayout`, `ui/UnitFormatterFactory` | small helpers |
| `ui/NavigationButton` | Lombok `@Value @Builder`, no client deps |
| `ui/PluginPanel` | abstract sidebar panel; `getPreferredSize` fixed 242×… |
| `ui/MultiplexingPluginPanel` | swaps panels in the sidebar |
| `ui/ClientToolbar`, `ui/ClientToolbarPanel` | depend only on `ClientUI` |
| `ui/components/*` (11 + `colorpicker`, `materialtabs`, `shadowlabel`) | standard Swing, no client coupling |
| `ui/laf/*` (8) | FlatLaf extensions, `RuneLiteLAF` etc.; rename to `LiteLAF` in step 4 |
| `plugins/config/FixedWidthPanel`, `PluginSearch`, `SearchablePlugin`, `PluginToggleButton`, `HotkeyButton` | small widgets |
| `config/*` annotations, `ConfigSerializer`, `ConfigDescriptor`, `ConfigItemDescriptor`, `ConfigSection*`, `Units`, `Range`, `Alpha`, `Keybind`, `ModifierlessKeybind`, `FontType`, `ExpandResizeType`, `WarningOnExit`, `TooltipPositionType`, `RequestFocusType`, `FlashNotification`, `NotificationSound`, `Notification` | plain data/annotations |
| `eventbus/*` (2 files) and `events/*` (23) | simple event bus; keep as-is, add RT4 events later |

### B. Copy and modify (branding, RT4 sizes, storage)

| Class | Change |
|---|---|
| `ui/ClientUI` | remove Help/Update/Discord/Party menu entries and `RuneLiteProperties` version text; replace `ICON_128/16`, `open.png`; title "9Lite"; keep sidebar/toolbar layout and `ClientPanel` hosting; replace `Constants.GAME_FIXED_SIZE` use with RT4 canvas size (765×503, resizable HD sizes); tray icon optional |
| `ui/ClientPanel` | size from the RT4 canvas instead of `net.runelite.api.Constants` |
| `ui/ContainableFrame`, `ui/FatalErrorDialog`, `ui/DrawManager` | keep; `DrawManager`/`FatalErrorDialog` reference client error strings and `RuneLiteProperties`, so trim |
| `ui/FontManager` | drop `runescape*.ttf` (Jagex-derived, not ours); use RT4 fonts or a licensed open font; keep the custom-font folder feature |
| `ui/SplashScreen` | replace `runelite_splash.png`, title and progress text with 9Lite art |
| `config/ConfigManager` | keep local JSON/file storage; remove `SessionManager`/profile-sync calls, `RuneLite.RUNELITE_DIR` → `9LITE_DIR`; keep `getConfig`/`setConfig`/`ConfigChanged` |
| `config/RuneLiteConfig` | rename `LiteConfig`, keep window/notification/font options the shell actually uses, drop update/telemetry options |
| `plugins/config/ConfigPlugin` | "Configuration" button, fake "9Lite" settings page instead of RuneLite/Chat Color pages |
| `plugins/config/PluginListPanel`, `ConfigPanel`, `TopLevelConfigPanel`, `PluginListItem`, `PluginConfigurationDescriptor`, `ProfilePanel`, `NotificationPanel`, `FontPanel` | strip Plugin Hub/profile-sync tabs, keep local plugin list and config forms |
| `plugins/PluginManager` | keep discovery of `@PluginDescriptor` classes **inside our own package only**; drop sideloaded plugins, hub, `SplashScreen` progress hooks; scheduler stays |
| `plugins/Plugin`, `PluginDescriptor`, `PluginDependencies`, `PluginInstantiationException`, `PluginModuleFactory` | mostly as-is; remove `PluginDependency` hub lookups |

### C. Stub (implement only what the shell touches)

| RuneLite type | Stub approach |
|---|---|
| `net.runelite.api.Client` | hand-written RT4 adapter (step 3). Needed members for `ClientUI`: `getGameState`, `getCanvas`, `getLocalPlayer`, `getWidget`, `isResized`, `getRevision`, `getWorld`, `getMembers`; the rest throw `UnsupportedOperationException` |
| `net.runelite.api.ClientThread` | wrap RT4's game thread; `invokeLater` queues onto `GameShell.thread` |
| `net.runelite.api.Constants` | copy (only `GAME_FIXED_SIZE` etc.) or replace with RT4 constants |
| `net.runelite.api.gameval.InterfaceID`, `Widget`, `Player`, `MenuAction` | interfaces/enums copied from `runelite-api`; only referenced in `ClientUI` menu handling and `ConfigPlugin` overlay menu entry — compile against them, never called with real data |
| `callback/ClientThread`, `Hooks`, `Callbacks` | minimal versions; `Hooks` not needed without mixins |
| `chat/*` | only what `ClientUI`/`ConfigPanel` import (`ChatMessageManager` not needed) |
| `util/ImageUtil`, `util/SwingUtil`, `util/ReflectUtil` | copy (small, no network) |
| `task/Scheduler` | copy; used by `PluginManager` |
| `RuneLiteProperties` | replace with a static `LiteProperties` (name, version, no URLs) |

### D. Drop entirely

`ui/overlay/*` (step 6 only), `ui/SplashScreen` network paths, `UpdateCheck`/`Updater`, `RuntimeConfigLoader`/`RuntimeConfigRefresher`, `SessionClient`/`SessionManager`/`account/*`, `discord/*`, `party/*`, `externalplugins/*`, `plugins/PluginHubPanel`, `plugins/config/ProfilePanel` remote side, `hiscore/*`, `wiki`, `worldhopper`, `TelemetryClient`, `Notifier` Discord paths, `ClassPreloader`, `rs/ClientLoader` (replaced by the RT4 loader), `runelite-gradle-plugin`, `runelite-jshell`.

## Third-party libraries

RuneLite's `libs.versions.toml` and `runelite-client/build.gradle.kts` pin these.
Only the right column is needed for the shell:

| Library | RuneLite version | Needed | Note |
|---|---|---|---|
| Guice (no_aop) | 4.1.0 | yes | `ClientUI`, `ConfigManager`, `PluginManager` injection |
| Guava | 23.2-jre | yes | `Iterables`, `ClassPath` scanning, graph |
| Gson | 2.8.5 | yes | config storage |
| Lombok | 1.18.30 | yes | `@Value`, `@Slf4j`, `@Getter` everywhere |
| FlatLaf core/extras | 3.2.5-rl4 (RuneLite fork) | yes | **do not** use the `net.runelite` fork; use stock FlatLaf 3.x and adapt the 8 LAF classes |
| slf4j + logback | 1.7.25 / 1.2.9 | yes | logging |
| javax.inject, jsr305, jetbrains annotations | 1 / 3.0.2 / 23.0.0 | yes | compile-time |
| commons-text | 1.2 | yes | `ConfigPanel` text |
| JNA core/platform | 5.9.0 | probably | `ContainableFrame` window handling; can be stubbed on Linux first |
| jopt-simple | 5.0.1 | no | CLI parsing, replaced |
| protobuf | 3.21.12 | no | party only |
| LWJGL 3.3.2 | — | no | RT4 uses JOGL; the GPU plugin is not copied |
| http-api / rlawt / discord / jagexauth / orange | — | no | all network or launcher-specific |

Gradle changes (step 2): add `shell/` subproject, `sourceCompatibility = 11`,
`implementation(project(":shell"))` from the root run task only (the client must
not depend on the shell), main class `net.runelite.client.ui.ShellMain` or a
new `lite.ShellMain`. Copy `runelite-api` sources into `shell/src/main/java`
(299 files) or as a `:runelite-api` subproject. Add FlatLaf 3.4, Guice 4.1,
Guava 23.2, Gson, Lombok, commons-text; no new network-capable libraries.

## Asset audit (what may ship)

| Asset | Origin | Decision |
|---|---|---|
| `runelite_128.png`, `runelite_16.png`, `runelite_splash.png` | RuneLite logo art | **replace** with original 9Lite icons/splash |
| `open.png`, `open_rs.png`, config panel icons (`config_icon*`, `mdi_*`, `star_on`, `switcher_on`, `profile_icon`, `cloud_sync`) | RuneLite UI art | keep if BSD-2 covers them; rename only where the filename leaks the brand. Verify each file's header/source before shipping |
| `runescape.ttf`, `runescape_bold.ttf`, `runescape_small.ttf` | Jagex-derived | **do not ship**; use RT4's own font rendering or an OFL font |
| `notification.wav` | RuneLite sound | origin unclear → replace with a generated tone or disable |
| 679 total PNGs | mostly plugin icons | not copied; only `ui/`, `plugins/config/` and `notification.wav` matter |

Every file actually copied gets its BSD-2 header kept and is listed in
`docs/THIRD_PARTY.md` with the RuneLite `LICENSE` text.

## Phone-home inventory (must be removed or stubbed)

| Component | What it contacts |
|---|---|
| `Updater` / `UpdateCheck` | `runelite.net` update endpoint |
| `RuntimeConfigLoader` / `RuntimeConfigRefresher` | RuneLite config service (`runelite.api.base` property) |
| `SessionClient`, `SessionManager`, `account/*` | RuneLite account/session service; also drives `ConfigManager` profile sync |
| `PluginHubPanel`, `PluginManager` hub paths | plugin hub API, plugin downloads |
| `Discord`/`party`/`TelemetryClient` | Discord IPC, party service, telemetry |
| `PluginConfigurationDescriptor`, `PluginHubPanel`, `RuneLiteProperties` | hardcoded `runelite.net`/`runelite.com` strings (3 files) |
| `WorldHopper`, `wiki`, `hiscore` plugins | external sites (not copied in the shell) |
| `RuneLite.RUNELITE_DIR` | `~/.runelite`; becomes `~/.9lite` |

Step 7 proves removal with `ss`/`strace` or a proxy and records it in
`PROGRESS.md`; only the game server connection may remain.

## Fallback if step 3 is no-go

Vendor only the visual layer (`RuneLiteLAF`, `ColorScheme`, `FontManager`,
`ui/components`, `PluginPanel`, `NavigationButton`, config panel classes) into a
standalone Swing frame around the RT4 applet. Drive it from RT4's own
`plugin/Plugin` hooks, not `PluginManager`/`Client`. This is step 8 and needs
the user's approval; the result looks the same but is not the real runtime.

## Step 3 success criterion (unchanged)

One window showing RuneLite's `ClientUI` frame, dark sidebar and toolbar, with
the RT4 game rendering and accepting input inside it, in HD and SD, against the
local server. The verdict is **go** only if all of that works without a
RuneLite server, `net.runelite.api.Client` adapter crashes, or a second window.

## Risks

* `ClientUI` is the largest single file and mixes frame management with
  update/Discord/tray/notification concerns; trimming it is where a "looks the
  same" effort usually turns into a rewrite. Budget for cutting, not rewriting.
* FlatLaf: RuneLite uses a private fork (`3.2.5-rl4`). Stock FlatLaf may render
  slightly differently (border radii, component heights); the LAF classes must
  be adapted, and the result needs a visual comparison against a real RuneLite
  window.
* `ConfigManager` uses the injected `Client` for per-account profiles; the RT4
  adapter must supply enough for profile keys or the manager must be simplified
  to a fixed local profile.
* `PluginManager` scans `net.runelite.client.plugins` and would pick up 921
  plugins if that package is copied. Copying only the manager and descriptor
  types is mandatory, not optional.
* Java level: shell at 11, client at 8 bytecode; Guice 4.1 on Java 11 is fine,
  but Lombok/annotation processing must be configured per subproject.
* AWT hosting: RT4's `GameShell` is an `Applet` that adds its canvas to its own
  frame; hosting it inside `ClientPanel` means routing `addCanvas`/`remove`
  into the panel instead of a `Frame` — the adapter's main technical risk.

## Ordered steps

1. This document (done).
2. `shell` module skeleton: copy `runelite-api` + `ui/laf`, `ui/components`,
   `ColorScheme`, `NavigationButton`, `PluginPanel`; compile with stubs. No
   behaviour.
3. RT4 adapter + `ClientUI` launch spike; verdict go/no-go.
4. Config and plugin list (ConfigManager local storage, PluginManager local
   discovery, Configuration button).
5. Camera and Graphics plugins with `@ConfigItem` panels driving
   `GlobalConfig`/`GameShell`.
6. Overlays only on approval.
7. Remove phone-home, rename to 9Lite, replace art, network proof.
8. Fallback only if step 3 fails and the user approves.
