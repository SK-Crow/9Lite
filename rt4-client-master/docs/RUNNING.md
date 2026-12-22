# Running the RT4 client (9lite)

Phase 0 baseline, 2026-11-29.



## JDK choice

**Use JDK 11 (Temurin 11.0.33.1).**

The machine had only JDK 25 (SDKMAN `25-tem`, `JAVA_HOME`) and JDK 27 (Homebrew)
installed. Gradle 7.4.2 does not support running on JDK 25/27 (Gradle 7.x tops out
around JDK 17/18), so neither can drive this build. JDK 17 was not installed.
JDK 11 is fully supported by Gradle 7.4.2 and by the project's Kotlin 1.4.10
compiler, and the README says HD on Linux needs "Java 8+".

A project-local JDK was downloaded from Adoptium into `.tools/jdk-11/` (not
committed; `.tools/` is listed in `.git/info/exclude`). Nothing system-wide was
changed.

```
cd rt4-client-master
mkdir -p .tools
curl -fL -o /tmp/jdk11.tar.gz \
  "https://api.adoptium.net/v3/binary/latest/11/ga/linux/x64/jdk/hotspot/normal/eclipse"
tar -xzf /tmp/jdk11.tar.gz -C .tools
mv .tools/jdk-11* .tools/jdk-11
.tools/jdk-11/bin/java -version     # openjdk 11.0.33.1
```

If JDK 11 is installed system-wide, just set `JAVA_HOME` to it.

## Build

```
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon :client:build -x test
```

Result on 2026-11-29: `BUILD SUCCESSFUL in 32s` (11 tasks). Only javac
deprecation/unchecked notes; no errors.

`./gradlew build` also builds `plugin-playground`; that module is not needed to
run the client. `client/plugins/` is a generated, untracked directory: it holds
`plugin.properties` files but no `plugin.class` files, so `run` loads no plugins
(see `docs/RECON.md`).

## Run

```
cd rt4-client-master
JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew --no-daemon run
```

Notes:

* Gradle's `run` task uses `client/` as its working directory, so the client
  reads `client/config.json` and looks for plugins in `client/plugins/`.
* The window is titled `2009Scape [Test]` with the checked-in config
  (`test.2009scape.org`, world 1, port 43594).
* Override the config with `--args='--config /path/to/config.json'` if needed.
* `-DclientFps=N` (JVM property) or the in-game `::fps N` cheat overrides the
  render-rate target. See `docs/RECON.md`.

## Local test server (Phase 0b)

The public test server is still offline, so runtime testing uses the server in
`2009scape-master/`. It needs Java 11 and no database; its defaults are
`use_auth = false`, `persist_accounts = false`, `noauth_default_admin = true`,
`preload_map = false` in `Server/worldprops/default.conf`. Its source was not
modified.

Build (reusing the project-local JDK 11):

```
cd 2009scape-master
JAVA_HOME="$PWD/../rt4-client-master/.tools/jdk-11" ./build -qg
```

`./build -qg` drives the Maven wrapper and finishes with `BUILD SUCCESS`
(about 3:53 here). The runnable jar is `builddir/server.jar` (~43 MB).

Start it:

```
cd 2009scape-master/Server
JAVA_HOME="$PWD/../../rt4-client-master/.tools/jdk-11" \
  ../../rt4-client-master/.tools/jdk-11/bin/java \
  -Dnashorn.args=--no-deprecation-warning \
  -jar ../builddir/server.jar
```

* World 1 listens on **43595** for both game and JS5 (`43594 + worldId`), so the
  client keeps `server_port` 43594 and `wl_port`/`js5_port` 43595.
* First cold start took 163 s (cache load); a warm start about 6 s.
* `use_auth=false` accepts any username; the client logs in without a real
  password.

### Client config

`client/config.json` ships the live 2009scape address (step 279), the same one the
official launcher uses for its "Live server" profile:

```
"ip_management": "play.2009scape.org",
"ip_address": "play.2009scape.org",
"world": 1,
"server_port": 43594,
"wl_port": 43595,
"js5_port": 43595
```

For the local server described above, copy that file into the data directory you
launch with and set both addresses to `127.0.0.1` (the launcher only copies the
bundled `config.json` when the data directory has none, so the local copy wins).

### Public test server

`test.2009scape.org` still refuses 43594/43595 from this machine (Phase 0). Use
the local server above for any runtime work.

## Item prices (optional)

Out of the box the client prices every item by **high alchemy** - 60% of the
cache's shop value, the rule 2009scape itself uses. Market prices are optional
and are never downloaded: they come from a table you generate yourself from the
local server's Grand Exchange database and bake into the jar with one command,
run from `rt4-client-master/`:

```sh
python3 tools/gen_prices.py && tools/vx env JAVA_HOME="$PWD/.tools/jdk-11" ./gradlew :shell:processResources
```

(Outside headless work, plain `./gradlew :shell:processResources` is enough.)
The generated file is
`shell/src/main/resources/net/runelite/client/item/prices.json`; it is git
ignored on purpose, so the repository never carries numbers derived from the
AGPL-3.0 2009scape tree unless you make them. Delete the file (or `git clean`
the path) and the client goes back to high-alchemy prices; nothing else changes.
`tools/gen_prices.py --db <file> --out <file>` reads a different database or
writes somewhere else.

## Git

`rt4-client-master/` was not a git repository. It was initialised, the untouched
tree committed as `Baseline: untouched client before 9lite work`, and work
continues on branch `2009lite-phase0`.

Local-only files (`.tools/`, `logs/`) are excluded through `.git/info/exclude`
rather than editing the project's `.gitignore`.

## Headless testing (Phase 1c)

The client must never run on the real display. Everything goes through
`tools/vx`, which executes inside the `xvfb` distrobox container:

```sh
distrobox create -n xvfb -i fedora:latest --yes
distrobox enter xvfb -- sudo -n dnf install -y \
  xorg-x11-server-Xvfb mesa-dri-drivers mesa-libGL xdotool ImageMagick xwininfo xrandr
```

`tools/vx <command>` starts the container and `Xvfb :99 -screen 0 1280x800x24
+extension GLX -ac -nolisten tcp` if they are not up, then runs the command with
`DISPLAY=:99`, `WAYLAND_DISPLAY` unset, `LIBGL_ALWAYS_SOFTWARE=1` and
`GALLIUM_DRIVER=llvmpipe`. The container shares the home directory and host
network, so the project JDK, Gradle caches and `127.0.0.1:43595` all work.

**Never `export HOME` before calling `tools/vx`.** Rootless podman keeps its
store under the caller's `HOME`, so a temporary home makes the script report
`distrobox container 'xvfb' is missing` even though the container exists (step
178 lost a run to this). To keep a test run out of the real `~`, override the
home **inside** the container command instead:

```sh
tools/vx env HOME=/tmp/test-home NINE_LITE_DATA_DIR=/tmp/test-data ./9Lite.AppImage --camera-test
```

Launch the client headless (BACKGROUND, from the repo root):

```sh
tools/vx env JAVA_HOME="$PWD/.tools/jdk-11" \
  ./gradlew --no-daemon run > logs/phase1c-client.log 2>&1
```

### Stopping a test client without stopping the owner's game

**Never kill by program name.** A test client and the owner's own game are the same
program, `net.runelite.client.LiteUI`, so `pkill -f LiteUI` (or `killall java`) stops the
owner's live game on the owner's display. That happened in steps 522 and 523, twice.

A test client carries a tag instead, and `tools/killtest` kills only tagged processes:

```sh
# start
java -D9lite.testRun=<name> ... net.runelite.client.LiteUI
java -D9lite.testRun=<name> -jar ../builddir/server.jar ... instrumentation

# stop
tools/killtest           # kill every tagged test process
tools/killtest --list    # show them, kill nothing
```

The script also skips any process whose command line holds `.mount_9Lite`, which is the
AppImage the owner plays in. The test server can carry the same tag; it costs nothing.

Screenshots: `tools/vx import -window root shot.png` (root is 1280x800). The SD
canvas is 765x503 at window offset +129+28; the window has no WM decorations in
Xvfb. There is no audio device, so `SourceDataLine` warnings on login are
expected.

**A window manager is required for keyboard input.** Without one, `xdotool
mousemove`/`click` reach the client but `xdotool key`/`type` never arrive - Java
on X11 only takes keyboard focus from a window manager, so chat commands such as
`::item 3853` did nothing and the client looked as if it ignored the keyboard.
`openbox` is small and enough:

```sh
distrobox enter xvfb -- sudo -n dnf install -y openbox
podman exec -d xvfb env DISPLAY=:99 openbox
```

The GPU rig needs the same thing for any click-driven run (step 573): it has no window manager by
default, so the client never gets focus and `xdotool` clicks do nothing. `openbox` and `xdotool` are
installed in the `9lite-hd` container now; start it with
`podman exec -d 9lite-hd env DISPLAY=:98 openbox` before a run that clicks.

**A window manager is required.** Without openbox the title screen ignores clicks at every coordinate. Start
it once per session: `podman exec -d 9lite-hd env DISPLAY=:98 openbox`. Measured in step 602: with openbox
running, the title screen, the login form, the welcome screen and the quest journal all take clicks, and
`xdotool type` puts text in the login fields.

With openbox running, the window opens maximized: title bar across the top, canvas
at screen `x 241-1135`, `y 26-700`. Screen coordinates are what `xdotool` takes.
On the login screen, `Log In (Existing User)` is `(633,223)`, the `SD` tile
`(573,316)`, `HD` `(674,316)`, `Graphics Options` `(633,369)` and `Quit`
`(632,445)`; after the first click the form's `Log In` button is `(633,402)` and
the username/password are already filled from `client/plugins/plsto`. Chat still
needs the click on the chat line first (window `500,470`), then `xdotool key
Return`, `xdotool type ...`, `xdotool key Return`.

**If the window is not maximized** (800x536 at `240,135`, no openbox), the login
screen's coordinates are different and were measured in step 288: `Log In
(Existing User)` `(638,340)`, username `(620,435)`, password `(620,490)`, the form's
`Log In` button `(620,535)`, and the `Click here to play` link `(620,515)`. Overlays
draw nothing at all before that last click - the infobox column, the panels and the
tooltips only paint once the game state says logged in, so a screenshot of the login
screen proves nothing about them.

**Do not click `Graphics Options` headless.** It runs the login screen's display
script, which re-applies the account's saved mode; when that is HD the client
dies on the JOGL context (see below) and the window goes with it.

**Maximising headless.** `xdotool key alt+F10` does nothing - the game canvas consumes the key.
Double-click the title bar instead (`xdotool mousemove 600 110 click --repeat 2 --delay 120 1`, with
the title bar's y found from a screenshot), or send the EWMH state with
`xdotool windowstate --add MAXIMIZED_VERT --add MAXIMIZED_HORZ $WID`. Undoing it is fussier: the
VERT removal may need a second call and the size has to be set again afterwards
(`xdotool windowsize`). Closing while maximised saves `clientMaximized` plus the normal
`clientBounds`, so the next launch starts maximised and still returns to the right size - see
`docs/PROGRESS.md` step 252.

**`:client:run` leaves a child JVM behind.** Gradle forks the game, so killing the wrapper - including
`process_stop` on the background shell - leaves a live `rt4.client` JVM and its window on `:99`.
Two or three of them silently survived a session and sat at the login screen, which made a later
screenshot look like the shell had opened twice. Kill the child: find it with
`ps -eo pid,args | grep "[r]t4.client"` and `kill <pid>`, then confirm the window list
(`tools/vx xdotool search --name "2009"`) shows only what you started. The AppImage path is easier:
`APPIMAGE_EXTRACT_AND_RUN=1` leaves one process, matched by `[a]ppimage_extracted.*LiteUI`.

**Clean builds work.** `./gradlew --no-daemon clean :client:compileJava :shell:compileJava` takes
about 30 s (14 tasks) and `tools/build-appimage.sh` repackages in about 12 s, so a from-scratch
rebuild of the release image is cheap enough to do before handing one out - see `docs/PROGRESS.md`
step 254.

**What keeps test input off the real desktop.** Not namespacing: the container sees the host's X
sockets in `/tmp/.X11-unix` (`X0`, `X1`) beside its own `X99`, and `:99` is started with `-ac`. What
actually prevents input reaching the user's session is **X authorization on the host display**: from
inside the container, `DISPLAY=:0 xdotool getmouselocation` fails with "Authorization required, but
no authorization protocol specified" (`XAUTHORITY` unset, no `~/.Xauthority`). So: never hand the
harness a cookie (do not copy one into the home folder or `/run/user`), keep `tools/vx` forcing
`DISPLAY=:99`, and never start anything on `:99` other than this container's own Xvfb. Verified in
`docs/PROGRESS.md` step 259.

**Proving a session was silent.** The audio guards live in `tools/vx`'s environment
(`ALSA_CONFIG_PATH` -> `tools/headless-alsa.conf`, a null pcm; a dead `PULSE_SERVER`;
`ALSOFT_DRIVERS=null`; `SDL_AUDIODRIVER=dummy`), and they can be checked on the running client
rather than trusted: `tr '\0' '\n' < /proc/<pid>/environ | grep -E '^(ALSA|PULSE|ALSOFT|SDL_)'`,
`ls -l /proc/<pid>/fd | grep -i snd` (expect nothing), and `pactl list short sink-inputs` on the
host (expect empty). All three were checked at the login screen and in game - `docs/PROGRESS.md`
step 258. Do not "test" the negative case: removing the guards is what the no-sound rule forbids.

**Closing the client headless.** `SIGTERM` skips the shell's shutdown, so nothing is saved. With
openbox running, `tools/vx xdotool key alt+F4` is the real close path: it delivers
`WM_DELETE_WINDOW`, the client asks "Are you sure you want to exit?", and clicking **OK** runs
`shutdownClient()` - `clientBounds` is written to `9lite-config.json`, plugins shut down and the
process exits with code 0. The dialog follows the window, so re-derive the `OK` position from a
screenshot after any resize (730,489 with the window at 179,145 / 1100x650; 681,473 at 171,142 /
1000x620). See `docs/PROGRESS.md` step 246.

Files written inside the container (`client/build`, `client/plugins`, screenshots)
end up owned by the container's mapped root (uid 524288), which makes later
host-side Gradle builds fail with `Permission denied`. Fix them with
`podman unshare chown -R 0:0 client/build client/plugins docs/screenshots`.

Isolation check (Phase 1c): before launching the client, the real display
pointer was `(2778,1088)` on both sides of a headless `mousemove 640 400` +
click, the headless pointer was `(640,400)` on `:99`, and `xdotool search
--name 2009Scape` on `DISPLAY=:0` returned 0 windows.

**The saved display mode lives in the preferences file**, not in
`client/config.json`: `jagex_runescape_preferences.dat` in the client's home -
`-DclientHomeOverride=<dir>` when that is set, otherwise `$XDG_DATA_HOME/2009scape/`
or `~/.local/share/2009scape/`. `/tmp/` is only the seventh entry in
`SignLink.openPreferencesInternal`'s search list, used when the home directory does
not exist, so a file seeded in `/tmp` is normally ignored (step 326 lost a run to
this). It is a 34-byte version-11 record and **byte 14** is the mode (`2` HD, `0`
fixed SD; byte 29 is `safeMode`). Writing `0` there makes the client log through
`client.mainLoad` with `setWindowMode replace=false new=0 useHD=false`, which is
the SD path.

Byte 23 is **not** the mode: step 212's `od` check wrote it there, and step 324's
working file put the mode at 14. Byte 14 = `2` does start HD on the real GPU
(step 325), but the login screen's display script re-applies the *account's*
saved mode on top of the file, so a character last played in SD pulls it back to
`0` after login.

HD does **not** start under Xvfb on this machine. Selecting HD gives a native
SIGSEGV at `pc=0` in `jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0` via
`X11GLXContext.setSwapIntervalImpl2` during context creation
(`client/hs_err_pid*.log`). Use SD headless on `tools/vx`; HD needs the real GPU,
which `tools/vx-gpu` now provides — see below.

### Testing HD headless on the real GPU (step 325)

`-D9lite.journalDump=true` prints what the quest sheet gave the panel and the step the guide is on,
one line per change (`journal-dump title=... todo=... done=... guide=... step=...`). Step 572 added
it so a headless run can show the journal rule working without anyone looking at the window. It only
prints while the Quest List panel is the one showing.

HD is testable without a window appearing on the desktop. `tools/vx-gpu` runs one
command against a private weston compositor whose GL renderer is the host GPU,
with a rootful Xwayland on top of it, in a `9lite-hd` container (the wrapper prints
the one-time `podman run` and `dnf install` if it is missing). The user's session
keeps the GPU's DRM master; this rig only renders with it, nothing is drawn on
their screen, and audio still goes to the null device.

```bash
tools/vx-gpu glxinfo -B                       # OpenGL renderer: NVIDIA GeForce RTX 4090
tools/vx-gpu shot /tmp/hd.png                 # screenshot of the whole X screen
tools/vx-gpu env NINE_LITE_DATA_DIR=/tmp/d ../9Lite-1.0.0-x86_64.AppImage --smoke-test 600000
```

A working HD start prints these two lines (step 325):

    Canvas: mode 0 -> 2, canvas 765x503, raster 1024x768, SD
    GPU: NVIDIA GeForce RTX 4090/PCIe/SSE2 (NVIDIA Corporation), GL 4.6.0 NVIDIA 620.73.04, driver max MSAA 32x

The trailing `SD` on the first line is stale, not a fallback: the line is written
before the renderer exists, so its tag still describes the pre-switch state.

Three things cost real time in step 325 and are worth knowing before repeating it:

* Xwayland must be **rootful**. Rootless Xwayland windows are mapped and report
  their geometry through `xdotool`, but never appear in the composited output, and
  neither `xwd` nor `import` can read them back (`BadMatch` from `X_GetImage`).
  `tools/vx-gpu` starts Xwayland without `-rootless` for this reason.
* `weston-screenshooter` stores its capture rotated 180 degrees and mirrored;
  `tools/vx-gpu shot` corrects it (`-rotate 180 -flop`), so do the same by hand if
  you call the screenshooter directly. It also writes into the current directory,
  which is `/` rather than `/tmp` in a recreated container, so the wrapper now
  looks in both places and says so when nothing was written (step 334).
* A container needs `--device nvidia.com/gpu=all` **and** `--security-opt
  label=disable --group-add keep-groups`; without the last two the GPU is injected
  but unusable ("Failed to initialize NVML: Insufficient Permissions").

Still unmeasurable there: anything that depends on a real monitor (refresh rate,
vsync behaviour, the resolution list in the options pane) and interaction on the
user's own desktop.

**The rig in SD, and a fresh account on it (step 335).** `tools/vx-gpu` runs SD as
well as HD. A fresh AppImage window on its 1280x800 screen is a `796x503` client at
`242,149` with no decorations, so a click coordinate is that offset plus the window
pixel; the game canvas inside it is `765x503` at `240,149`. The account wizard and the
tutorial dialogs are all reachable at that size, and these are the coordinates step
335 used end to end (canvas pixel = screen - (240,149) for the `Click:` log lines):

| step | what to click | screen |
|---|---|---|
| 1 | `Create Account (New User)` | 615,364 |
| 2 | `Next` (intro), then `Next` again - the date of birth defaults are accepted | 700,569 |
| 3 | the `Username:` box, then type | 621,406 |
| 4 | `Next`, then `I Agree` | 700,569 then 700,572 |
| 5 | `Password:`, `Confirm Password:` | 621,489 and 621,529 |
| 6 | `Create`, then `Log In` on the success page | 697,571 then 693,571 |
| 7 | the `Password:` box on the Log In page, then its `Log In` button | 621,488 then 615,527 |
| 8 | tutorial: `2 Button`, `Next` | 377,298 then 633,451 |
| 9 | `Male`, then `Next` through the three appearance pages | 387,298 then 633,451 x3 |
| 10 | `Accept settings?` -> `Yes` | 411,343 |

The camera cannot be turned from the keyboard on the rig either - there is no window
manager in the container, so `xdotool key Right` reaches nothing (the note under
`tools/vx` above applies here too). A middle-drag on the canvas does turn it, and one is
needed before the tutorial's starting gate is in view at all:

```sh
tools/vx-gpu xdotool mousemove 600 300 mousedown 2 mousemove 750 300 mousemove 900 300 mouseup 2
```

With `GALLIUM_DRIVER=softpipe` the failure changes shape rather than going away: JOGL
picks **EGL** instead of GLX, EGL finds no display in the container, and the result is a
*caught* `com.jogamp.opengl.GLException: Profile GL3bc is not available on null` instead of
a crash. The client survives and falls back to resizable SD (`Canvas: mode 0 -> 2 ...
SD`). Neither path renders HD; softpipe is the gentler of the two if the HD tile is ever
clicked by accident.

### A live character in two minutes, and catching an animation (step 336)

On a fresh data directory the Log In page's username box is empty and accepts typing (step 304),
so the wizard is not needed: click the box at `633,424`, type the name, click `633,487`, type a
password, then `615,527`. The appearance dialogs follow (`2 Button` `383,299`, `Next` `633,451`,
`Male` `387,298`, `Next` three times, `Yes` `411,343`).

A screenshot cannot land inside a 600 ms tick - `tools/vx import` alone takes about a second - so
record instead. `ffmpeg` is installed in the `xvfb` container and grabs the whole virtual screen:

```sh
tools/vx sh -c 'nohup ffmpeg -y -loglevel error -f x11grab -video_size 1280x800 \
  -framerate 15 -i :99.0 -t 8 /tmp/rec.mkv > /tmp/ff.log 2>&1 & echo rec'
# ... do the click two seconds later, then wait for the recording to finish
ffmpeg -y -loglevel error -i /tmp/rec.mkv -vf crop=796:503:242:149 /tmp/frames/f%03d.png
```

That is 120 frames of the client window for an eight-second window, which is every frame of the
tick around a click. `magick montage` a run of them to read a sequence of poses at a glance.

## Getting past the tutorial

`persist_accounts=false`, so the tutorial stage lives only in server memory and
cannot be edited on disk. Use the in-game skip instead:

1. Finish character design: `1 Button` -> `Next`, pick a gender -> `Next`, cycle
   heads -> `Next` until the accept scroll, `Yes`.
2. In the starting room, right-click **Skippy** (the second NPC, to the right of
   the RuneScape guide) -> `Talk-to Skippy` -> `Click here to continue` ->
   `Yes, I'd like to skip the tutorial.`
3. You land at the Magic instructor at 100%. Talk to him, click through
   `Click here to continue`, answer `Yes, I'm ready`, then click
   `I'm ready to go now`.
4. The tutorial closes, you are teleported to Lumbridge, Quick Chat is gone and
   `::tele x y plane` works in the public chat box.

Note: the Lumbridge Swamp Caves kill an unlit player ("tiny biting insects"),
so use Varrock Sewers `::tele 3237 9858 0` for a safe cave test.

## Build directory ownership (headless container runs)

`tools/vx` used to run its command as container root. Rootless podman maps that
to a subuid on the host (524288 here), so every Gradle build or screenshot made
through it left files you do not own, and the next host-side build failed:

```
Execution failed for task ':shell:processResources'.
> Failed to clean up stale outputs
Caused by: java.io.IOException: Couldn't delete .../shell/build/resources/main/net/runelite/client/ui/laf/RuneLiteLAF.properties
```

`tools/vx` now runs the command with `--user "$(id -u):$(id -g)"`, which maps to
the real host user, so builds and screenshots stay yours. Xvfb itself still
starts as root, which is what the container's display socket needs.

To repair a tree that already contains subuid-owned files:

```
podman exec xvfb chown -R 1000:1000 \
  /path/to/rt4-client-master/build \
  /path/to/rt4-client-master/shell/build \
  /path/to/rt4-client-master/client/build \
  /path/to/rt4-client-master/signlink/build
```

`podman unshare chown -R ...` uses a different uid mapping (container 1000 maps
to host 525287 there) and will not fix it - chown through `podman exec` instead.

## AppImage

```
cd rt4-client-master
./tools/build-appimage.sh
```

Writes `../9Lite-1.0.0-x86_64.AppImage` (about 60 MB) with a bundled Java 11
runtime and every runtime jar. It uses `.tools/jdk-11` (or `NINE_LITE_JDK`) and
downloads appimagetool into `.tools/appimagetool` once.

On first start it copies the bundled `client/config.json` to
`~/.9lite/config.json` and runs from there, so settings and plugin data persist
and the AppImage mount stays read-only. `NINE_LITE_DATA_DIR` overrides the
directory. `APPIMAGE_EXTRACT_AND_RUN=1` runs the AppImage without FUSE.

**The image's own config points at the public test world.** The bundled
`client/config.json` has `ip_address` and `ip_management` set to
`play.2009scape.org`, and the first start copies it into the data directory. A
run against the local server therefore has to write that file itself before
launching, or the client quietly logs into the public server and the local one
never sees a login (step 332 spent a session on exactly that):

    mkdir -p /tmp/t
    sed 's/"play\.2009scape\.org"/"127.0.0.1"/g' client/config.json > /tmp/t/config.json
    NINE_LITE_DATA_DIR=/tmp/t tools/vx-gpu env APPIMAGE_EXTRACT_AND_RUN=1 \
        ../9Lite-1.0.0-x86_64.AppImage --smoke-test 3600000

The data directory's `config.json` is read as-is, so this is also how to point a
run at another port pair without touching the tracked `client/config.json`.

HD under Xvfb software GL sometimes dies during JOGL context creation:

    SIGSEGV ... Problematic frame: C 0x0000000000000000
    j  jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0(...)
    j  jogamp.opengl.GLContextImpl.makeCurrent(...)

The crash is in JOGL's shared-resource thread while the first GL context is made
current, before any 9Lite code runs, and it happens on a minority of launches
(two of nine in one session). Relaunching the same command started the client
on the next attempt, and HD then renders on llvmpipe. Treat it as an old JOGL
2.4.0 against this container's Mesa rather than a client fault: retry, and only
investigate if every launch crashes. FPS and sample counts on real hardware come
from `tools/vx-gpu` (step 325), not from this display.

## Troubleshooting: "Login limit exceeded" on the local server

The client talks to the address in `client/config.json` (`ip_management` and
`ip_address`). If that is a stale LAN address — the machine's address changes
with DHCP — the connection fails, and the client reports it in game as:

    Login limit exceeded, too many connections from your address.

That text is the client's own message for a login that never reached the
server, so before looking for a server-side limit, check that the address still
points at this machine:

    ip -4 addr show | grep 'inet '      # find the current address
    grep ip_ client/config.json

For local testing use `127.0.0.1` for both keys and put the LAN address back
afterwards. A server restart also clears a genuinely stuck session.

## Leaving Tutorial Island for tests

A fresh account starts on Tutorial Island, where the chat box is replaced by the
tutorial interface: the chat line is gone, so a `::` command cannot be typed
there. The Commands panel (step 103) sends the same commands from the sidebar,
which is why it exists. Three ways out, none of them touching server source:

1. **From the Commands panel (fastest).** Click the terminal icon in the sidebar
   (it lists 58 destinations generated from the server's own `::to` list), then
   click `Lumbridge`. The character teleports to the mainland on the next game
   tick. The panel's command field takes anything the chat would, for example
   `to varrock`, `tele 3222 3217 0`, or `item 995 1000`; it works in a dialog
   too, where the chat line is also replaced. The server must allow the command:
   the local test world sets `noauth_default_admin = true`, so a new account is
   an admin. Teleporting does not mark the tutorial complete - the tutorial
   interface stays on screen until it is actually finished - but the character
   is on the mainland and can be played, tested and teleported further.
2. **In game.** Right-click Skippy (the NPC shouting "You can skip the tutorial
   by talking to me!") and pick Talk-To, click "Click here to continue", then
   "Yes, I'd like to skip the tutorial." (`SkipTutorialDialogue` sets
   `tutorial:stage` to 71 and teleports to Lumbridge). The magic instructor
   (Terrova) in the last room does the same by talking. Skippy wanders, so this
   needs the NPC to be under the cursor; it was the slower option here.
3. **By editing the save (throwaway accounts only).** The server writes a save
   per account even with `persist_accounts = false`, and loads it on login. Stop
   the server, then in `2009scape-master/Server/data/players/<name>.json`:
   * add `{"type": "bool", "key": "tutorial:complete", "value": true}` to
     `attributes` - the value must be a JSON boolean, a string fails the login
     with `ClassCastException: String cannot be cast to Boolean`;
   * set the `tutorial:stage` attribute to `72`;
   	* set `core_data.location` to `"x,y,plane"` (for example `"3226,3145,0"` for
	  the Lumbridge Swamp mine).

   **Both tutorial attributes are needed.** A save with `tutorial:complete` but
   `tutorial:stage` still at 1 plays normally, walks and teleports, but its
   attacks never damage a monster: the character takes damage and deals none, and
   Attack experience stays put. Measured on step 437; setting `tutorial:stage` to
   72 (or 1000) fixed it, and the same character then fought cows and gained
   Attack experience. The server writes `tutorial:stage` back into the save, so
   check both values after any tutorial edit.

   `TutorialLoginCheck` then skips the tutorial entirely. Start the server again
   and log in. This is a test-only convenience for a throwaway account; it is
   not a supported way to play.

**Where a new character spawns.** The server takes a config path as its first
argument, so a copy of the worldprops can live in this repo and be passed in
without touching `2009scape-master/`:

```sh
cd ../2009scape-master/Server
../../rt4-client-master/.tools/jdk-11/bin/java -jar ../builddir/server.jar \
    ../../rt4-client-master/tools/testworld.conf
```

`tools/testworld.conf` is that copy, identical to `worldprops/default.conf` except
`world.new_player_location = "3222,3218,0"` (Lumbridge). Pass the path relative to
`Server/`: the parser prefixes it with the working directory, so an absolute path
resolves to `Server/var/home/...` and the server exits with "does not exist".

**What did not work (2026-12-01).** With `Testertest12` stuck at tutorial stage 71:

* Editing the save as in option 2 above (location `3222,3218,0`, `tutorial:stage`
  72, `tutorial:complete` a JSON `true`, varp 281 = 1000, with the server stopped
  and confirmed not to rewrite the file) still put the character back on Tutorial
  Island at stage 71 on the next login: `TutorialLoginCheck` reads
  `tutorial:complete` from the live attribute map and, when it is not true, calls
  `TutorialStage.load(stage)`, which is what teleports. So the check is more
  reliable than the file edit.
* Creating a fresh account was impossible too: the login screen's username field
  did not accept keystrokes under Xvfb in this session (`xdotool type`, plain and
  with `--window`/focus on the toplevel and on AWT's `FocusProxy` window, left the
  saved name unchanged). Chat-line typing did work in earlier sessions, so this is
  probably focus-related rather than a client bug, but it means a session that
  starts on Tutorial Island stays there.

The dependable route is option 1, in game: Skippy is in the first room and Terrova
in the last; talk through to the mainland before the tests that need `::` commands
or an NPC.

Useful test commands (the account is an admin via `noauth_default_admin`):
`::item 1265` for a bronze pickaxe, `::tele <x> <y> <0>` or the jagged
`::tele 0,regionX,regionY,localX,localY` form.

## Pressing a screen's buttons with no mouse

The headless rigs cannot click every screen (PROGRESS steps 573 to 577: the world list takes no clicks at
any mapping tried). A button press is a packet, not a pointer, so the client can send one itself:

```sh
tools/vx-gpu ... -D9lite.pressText="Quest List|Imp Catcher" -D9lite.journalDump=true
```

`-D9lite.pressText` looks through every loaded interface once a second and presses the first visible part
whose text or first option contains the words, then waits a second and takes the next word. Each word is
pressed once. It prints one line per press, `Press: "Quest List" -> 548/63 op ...`, so the log says what was
pressed. Use it to open the quest tab, then a quest's journal, and read the `journal-dump` line.

A part can also be pressed by number, which is the only way when no single child holds the words alone:

```sh
tools/vx-gpu ... -D9lite.pressId=744/250 -D9lite.debugInterfaceLive=744 -D9lite.debugInterfaceText=true
```

`-D9lite.pressId` takes `interface/child` pairs separated by `|` and presses each one when it is loaded, once.
`-D9lite.debugInterfaceText=true` adds the part's text and first option to the `LiveInterface:` dump, so the
number to use can be read off the log. Measured on the title screen: the menu entry is two children,
`744/250` text `Log In` and `744/251` text `(Existing User)`, so no single child holds
`Log In (Existing User)` and a word match on that phrase can never land.

Some parts cannot be pressed at all from outside: the title screen's `Log In` entry runs a client script, so
the packet goes out and nothing happens (measured, PROGRESS step 601). `BotLogin` gets past it with
`InterfaceList.resetToLoginScreen(true)`, which is only safe once the load has finished.

## Capturing the mouse pointer headless

`import`/`xwd` capture window pixels, and the X server draws the pointer on top of
them, so a normal screenshot never contains the cursor - which makes a custom
cursor impossible to check from a screenshot. `ffmpeg`'s x11grab can draw it:

```sh
podman exec xvfb dnf -y install ffmpeg-free          # once
tools/vx xdotool mousemove 480 300                    # park the pointer
tools/vx ffmpeg -loglevel error -f x11grab -draw_mouse 1 \
    -video_size 1280x800 -i :99 -frames:v 1 -y /tmp/cursor_shot.png
```

The result is the whole 1280x800 display with the pointer drawn into it (see
`docs/screenshots/custom_cursor_sd.png`).

## Creating a new test account (headless, no server edits)

The Log In page's username box is **not** editable (see `QUESTIONS.md` #6): it shows
the account the client already holds. The password box **is** editable. A brand-new
character is made from the main menu instead. Verified once end to end on 2026-12-03
against the local server, which created `Litetest01` on Tutorial Island.

Window geometry for the coordinates below: the 9Lite window is `1280x779`, the game
canvas is drawn at `x 240..1000, y 21..541`, so a canvas pixel is `screen - (240, 21)`.

| step | what to click | screen coordinates |
|---|---|---|
| 1 | `Main Menu` (if a Log In page is showing) | 622,438 |
| 2 | `Create Account (New User)` | 622,233 |
| 3 | `Next` on the intro page | 702,442 |
| 4 | `Next` on the date-of-birth page (defaults are fine) | 702,442 |
| 5 | the `Username:` box, then type the name | 622,277 |
| 6 | `Next` (reports "currently available") | 702,442 |
| 7 | `I Agree` | 693,442 |
| 8 | `Password:` box, type, then `Confirm Password:` box, type | 622,360 and 622,403 |
| 9 | `Create` | 702,442 |
| 10 | `Log In` on the success page | 693,442 |
| 11 | the `Password:` box on the Log In page, type the password, then `Log In` | 622,360 then 622,400 |

### Fresh config (no stored settings)

A brand-new data directory behaves differently from the documented layout in two ways, both
measured in step 226:

* the window opens at the **default 773x506**, not 1280x779, so every coordinate above misses;
* the first screen is the account wizard, whose exit is `Main Menu`, not `Log In`.

Working sequence with `NINE_LITE_DATA_DIR=/tmp/9lite-fresh` (empty):

1. `xdotool search --name 9Lite` to get the window id, then
   `xdotool windowmove <wid> 0 21` and `xdotool windowsize <wid> 1280 779`;
2. click `Main Menu` at **633,200** to reach the Log In page;
3. then follow rows 5 and 11 above (username 622,277; password 622,360; `Log In` 622,400).

Text entry works in every box except the Log In page's username, and Enter does
nothing on that page - click the `Log In` button instead. With
`noauth_default_admin = true` in `tools/testworld.conf` the new account comes out as
an admin, so `::` commands work after the tutorial is out of the way (see
`QUESTIONS.md` #5 for getting off the island).

**The account does not survive a server restart.** `tools/testworld.conf` sets
`persist_accounts = false`, so the character exists only for that server session; no
save file appears on disk. Create it again after each restart, or set
`persist_accounts = true` in a copy of the config if a character is needed across
runs.

## Getting a test character off Tutorial Island (headless)

A fresh character starts on Tutorial Island, where the chatbox has no input line and
`::` commands cannot be typed, so every in-game test stalls there. Two things are needed.

**1. Pick the account.** The client remembers the last account in
`$NINE_LITE_DATA_DIR/plugins/plsto`, a Java-serialized `HashMap`:
`login-credentials -> { "<host>:43595" -> { username, password } }`. Editing that
username **does not change what the client logs in as** - it rewrote the entry back
when launched (step 204). Treat it as read-only.

**2. Stand a mainland save in for the character the client insists on.** The server
picks the character from the save file, so with the client and server both stopped:

    cp Server/data/players/<name>.json /tmp/<name>.json.bak        # keep the original
    cp Server/data/players/testertest12.json Server/data/players/<name>.json

**Copying the file is not enough - log in as `testertest12`.** The server keys the save it loads to
the account name, so `testertest12.json` copied over `litetest01.json` is ignored for `litetest01`
and that account gets a fresh tutorial character (step 232). Log in with the username the save
belongs to and the mainland character loads: `3213,3428`, 136-tile scene, tutorial 100% done.

Start the server, log in, and the character spawns at the saved position on the
mainland instead of the island (step 204: `2857,3609`, a 136-tile scene, `::tele`
working). Restore the backup when the tutorial character is wanted again.

**3. Click through the welcome scroll.** After login the "Welcome to 2009Scape /
CLICK HERE TO PLAY" interface is up and swallows input - clicking it at `626,369` is
required before chat, tabs and clicks do anything (its scroll can otherwise look like
a dead client).

## Where screenshots go

The Screenshot plugin writes into `~/.local/share/2009scape/screenshots/<folder>/` - the *real* home,
even when the client is started with a different `HOME` (the app's `user.home` does not follow it, so
`HOME=/tmp/...` does **not** keep these out of the owner's home). When a run must stay self-contained,
start the client with `-DclientHomeOverride=<dir>` and look there instead.

The level-up folder is `Level ups`, a name with a space - quote it in shell tests.

## Starting in HD on the real GPU, without touching the mouse or keyboard

HD at startup is one byte of the client's preferences, so a GPU check does not need
a click on the login screen's **HD** button:

* The client's home is **not** `$HOME`. On Linux `SignLink` uses
  `$XDG_DATA_HOME/2009scape/` or `~/.local/share/2009scape/`, so a test must redirect
  it with `-DclientHomeOverride=<dir>` (pass it through `JDK_JAVA_OPTIONS`, because the
  AppRun launcher execs `java` itself).
* The preferences file is `jagex_runescape_preferences.dat`, a 34-byte version-11
  record; **byte 14 is `windowMode`** (`0` SD, `2` HD resizable). The rest of the
  defaults are what `Preferences.encode()` writes. Two traps:
  * It has to be the full 34 bytes (the version byte plus the 33 fields of
    `Preferences.encode`). A shorter file is ignored outright (`Preferences.decode`
    bails when the record is short) and the client then writes its defaults, which
    looks exactly like "the byte I set was reset" - check the file size first.
  * Byte 29 is `safeMode`. RT4 forces SD and re-arms it when a start does not reach an
    interface (`client.java` load state 150; cleared at game state 10), so after a
    client that was killed with `kill -9` the next run always begins in fixed SD no
    matter what byte 14 says. That is vanilla behaviour, not a bug.
* Audio still has to go to the null device: copy the `ALSA_CONFIG_PATH`,
  `PULSE_SERVER`, `ALSOFT_DRIVERS` and `SDL_AUDIODRIVER` settings from `tools/vx` into
  the command, and never run this without them.

```sh
# once: a 34-byte preferences file with windowMode = 2
python3 - <<'EOF'
b = bytearray(34); b[0] = 11; b[1] = 3
for i in range(2, 14): b[i] = 1
b[10] = 2; b[14] = 2; b[15] = 1
b[16], b[17], b[18] = 127, 255, 127
b[23] = 2; b[33] = 1
open("<dir>/jagex_runescape_preferences.dat", "wb").write(bytes(b))
EOF

DISPLAY=:0 JDK_JAVA_OPTIONS="-DclientHomeOverride=<dir>" \
  NINE_LITE_DATA_DIR=<data> ALSA_CONFIG_PATH=tools/headless-alsa.conf \
  PULSE_SERVER=unix:/tmp/9lite-nosound ALSOFT_DRIVERS=null SDL_AUDIODRIVER=dummy \
  APPIMAGE_EXTRACT_AND_RUN=1 ../9Lite-1.0.0-x86_64.AppImage --smoke-test 50000
```

`--smoke-test <ms>` closes the client on its own, and `DISPLAY=:0` here means the real
display - the opposite of `tools/vx`, which is why this recipe also spells out the
audio variables `tools/vx` would have set. `xdotool windowsize <id> <w> <h>` resizes
the window without clicks or keystrokes, which is enough to exercise the HD resize path.

## Headless screenshots show the sidebar only

`tools/vx import -window root` on a headless run captures the 2009Lite sidebar and a
black game canvas: the SD drawing does not reach the X server that way. So a
screenshot proves the shell, not the game world - a shop, a range or a monster has to
be checked in the log or on the real display.

## Starting the bot from the client

The bot is a second 9Lite client with its own window, so you can watch it play,
and with its audio muted (`-D9lite.mute=true`) so it cannot be heard next to your
own client. You start it from the client you are sitting in; it never starts on
its own.

1. Open the BigBeefDick panel in the sidebar.
2. Under **Status** press **Start bot**. The button reads **Stop bot** while a bot
   runs, and the rows show where the bot is, what it is doing, what it is
   thinking, its last trained skill, its character, its gear, the model and its
   last chat line.
3. Press **Stop bot** to end it. The bot leaves the world on its next frame.
4. Press **Stuck** when the bot is caught in a loop, for example walking between
   two rocks or looking for a shop keeper that is not there. The bot drops every
   job it is on - trip, bank, shop, cook, fishing, the rock it sticks to, the tiles
   it gave up on - and plans again from where it stands. The character stays in
   the world and keeps everything in its bag. The button does nothing while no bot
   runs. It writes `botstuck.txt` in the same folder as `botstop.txt`, and the bot
   deletes that file when it has acted.

The account the bot logs in with is in the folder you already know:

```
~/.9lite/botaccount.txt
```

Two lines: the name, then the password. The first press writes a template with
the name `BigBeefDick` and an empty password; fill the password in and press
**Start bot** again. The same folder holds `botpanel.txt` (the status the panel
reads), `botpanel.png` (the bot's picture), `botstop.txt` (the stop request),
`botstuck.txt` (the start-again request) and `botlog.txt` (what the bot prints). With `-DclientHomeOverride=<dir>` the folder
is that directory instead, and `-D9lite.botHome=<dir>` overrides both. The bot's
cache stays in the client home; only these five files are shared here.

**Flags go to the JVM since step 596.** The launcher used to hand every argument to the client, so
`-D9lite.journalDump=true` did nothing on an AppImage run. Any argument that starts with `-D` now goes to the
JVM (through `JAVA_TOOL_OPTIONS`), so the documented commands work as written:

```sh
APPIMAGE_EXTRACT_AND_RUN=1 ../9Lite-1.0.0-x86_64.AppImage -D9lite.journalDump=true
```

Before this fix, the same flag only worked as `JAVA_TOOL_OPTIONS="-D9lite.journalDump=true" ...`.

Two limits found on the rig (step 597). A word with a space in it breaks the flag, because the launcher
hands the flag to the JVM through `JAVA_TOOL_OPTIONS`, which splits on spaces: write `_` for a space, as in
`-D9lite.pressText=Log_In_(Existing_User)`. And quote the whole flag in your shell, or the `|` between words
becomes a pipe.

The tool matches a part by its text or first option. On the title screen it pressed `744/254`, a label with
no option, so nothing happened; a part that really does something has an option and is pressed as a click.
`-D9lite.debugPress=true` prints what was looked at and what was pressed.

## Android build (separate from the desktop build)

The Android app is its own Gradle build in `android/`. It does not touch the desktop
Gradle 7.4.2 build. It needs **JDK 17** (project-local `.tools/jdk-17`; the desktop
build stays on `.tools/jdk-11`) and the Android SDK in `ANDROID_HOME` or
`android/local.properties` (`sdk.dir=...`, gitignored).

Installed once for Phase 0:

```
# JDK 17 (Temurin 17.0.21.1) unpacked into rt4-client-master/.tools/jdk-17 (gitignored)
# SDK packages into $ANDROID_HOME:
sdkmanager --install "emulator" "system-images;android-34;default;x86_64"
avdmanager create avd -n lite_api34 -k "system-images;android-34;default;x86_64" --force
# then config.ini of ~/.android/avd/lite_api34.avd was set to:
#   hw.lcd.width = 1280, hw.lcd.height = 720, hw.lcd.density = 320
#   hw.ramSize = 2048M, hw.cpu.ncore = 4, hw.keyboard = yes
#   disk.dataPartition.size = 4G
```

Build:

```
cd rt4-client-master/android
JAVA_HOME=/var/home/nicholas/Documents/GitHub/9Lite/rt4-client-master/.tools/jdk-17 ./gradlew --no-daemon assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
# also copied to ../9Lite-1.2.0-android.apk (repo root, next to the zip and AppImage)
```

`assembleDebug` ends with the `:app:copyDebugApk` task, which writes
`/home/nicholas/Documents/GitHub/9Lite/9Lite-1.2.0-android.apk` (name from the app
`versionName`). The APK is a debug build: it is sideloadable but signed with the
debug key.

What is in the Android core (`android/core`):

* `build.gradle` copies `client/src/main/java/rt4/**` into
  `build/generated/shared-client` minus the desktop-only files and compiles that
  together with `src/platform/java` (the Android replacements: `GameShell`,
  `FrameBuffer`, `FrameHost`, `DisplayMode`, `Mouse`, `Keyboard`, `MouseWheel`,
  `SignLink`, `Platform`, `LoadingBarAwt`, `WorldMapFont`, `AudioChannel`,
  `GlRenderer` SD/HD stub and the `plugin.*` stubs).
* `app/assets/config.json` and `app/assets/xteas.json` are copied into the app's
  private files directory on first launch. The default `config.json` points at
  `10.0.2.2` (the host loopback as seen from the Android emulator). On the first
  app start a form asks for the server address and port (prefilled from
  `config.json`). It writes `ip_management`, `ip_address`, `server_port`,
  `wl_port` (port + 1) and `js5_port` (port + 1) into the app's `config.json`
  before the client starts, and remembers in app preferences that the form was
  saved. To show it again, clear the app data (or reinstall).
* The app uses `filesDir/cache/runescape/main_file_cache.*` for the cache; JS5
  downloads it from the server on first run.
* SD only for now: the client renders 765x503 and `GameView` scales/letterboxes it
  to the screen. HD requests fall back to SD. Audio is muted and plugins are
  stubs (Android Phase 1).

Emulator, headless (no window, no audio):

```
$ANDROID_HOME/emulator/emulator -avd lite_api34 -no-window -no-audio -no-boot-anim \
    -gpu guest -feature -Vulkan -no-snapshot -no-metrics > /tmp/9lite-emu.log 2>&1 &
adb wait-for-device
adb shell getprop sys.boot_completed      # wait for 1 (about 17 s on this machine)
adb install -r ../9Lite-1.2.0-android.apk   # from rt4-client-master/android
adb logcat -c; adb shell am start -W -n com.lite2009.android/.MainActivity
adb logcat -d -v time | grep -E 'System.out|2009Lite|AndroidRuntime'   # boot/log lines
adb exec-out screencap -p > /tmp/9lite.png
```

Local server for the emulator (server source is not modified): start world 1
from `2009scape-master/Server` with `testworld.conf` (or the normal local test
config) so game and JS5 are on port 43595, no auth (`use_auth=false`, any
username works), then launch the app. The client connects to `10.0.2.2:43595`
and downloads the cache over JS5.

Input in Android Phase 2 (emulator):

```
adb shell input tap 639 260             # left click at screen pixel
adb shell input swipe 700 300 800 300 400   # drag over 3D view = rotate camera
adb shell input text mobiletest         # typed keys reach the client

# Controlled tap/long-press (use motionevent when input tap is too slow on the emulator):
adb shell 'input motionevent DOWN 640 393; sleep 0.12; input motionevent UP 640 393'
# Long press with slide-to-select on the right-click menu:
adb shell 'input motionevent DOWN 523 185; sleep 0.8; input motionevent MOVE 523 215; sleep 0.3; input motionevent UP 523 215'
```

On-screen touches: tap = left click; long press (400 ms default, `touchLongPressMs`) opens the
right-click menu under the finger with a short haptic; slide to move the menu highlight and lift
on a row to run it; lift outside the menu to cancel. Drag starting over the 3D view rotates the
camera; drag starting over the side panel is ignored; a drag never clicks. The soft keyboard
opens on a tap in the login username/password boxes, the in-game chatbox line, or a text input
dialog; Back hides it first. The root view pads by the IME inset so the canvas stays visible
above the keyboard. Tap-to-drop (`touchTapToDrop`, default `false`) runs the inventory `Drop` row
on a single tap when enabled; edit `files/config.json` in the app's data directory (e.g. with
`run-as` in a debug build) and restart the app.

Phase 1 checklist that passed: login screen, Log In form, character creation, login to the local
server, tutorial world, tap-to-walk, drag camera and ~60 fps. Phase 2 checks that passed:
software keyboard for login and chat (login form and full canvas visible above the keyboard),
long-press menu with slide-select and release-outside cancel, camera drag, interface drag
ignored, opt-in tap-to-drop.

Screenshots: `android_phase1_login.png`, `android_phase1_creation.png`,
`android_phase1_tutorial.png`, `android_phase2_login_keyboard.png`,
`android_phase2_chat_keyboard.png`, `android_phase2_longpress_menu.png`,
`android_phase2_tap_to_drop_before.png`, `android_phase2_tap_to_drop_after.png`,
`android_first_launch_server.png`, `android_first_launch_server_keyboard.png`,
`android_phase2_hud_hotkeys.png`, `android_phase2_mobile_settings.png`,
`android_phase2_drop_highlight.png`, `android_phase2_single_tap_menu.png`,
`android_lite_sidebar.png`, `android_lite_sidebar_minimized.png`,
`android_resizable_sd_full.png`. Phase 3 first slice: `android_launcher_icon.png`,
`android_phase3_status_icons.png`, `android_battery_toast.png`. GLES 3 spike (debug only, not
the game): `adb shell am start -n com.lite2009.android/.GlesProbeActivity` draws a lit textured
cube and logs `GlesProbe` lines to logcat (`android_gles_spike.png`). GLES mesh spike (debug
only, log in first): `adb shell am start -n com.lite2009.android/.GlesMeshProbeActivity`
draws one real texture-preferring scenery mesh from the loaded scene with the game's own
cache texture and logs `GlesMeshProbe` lines (`android_gles_mesh_spike.png`,
`android_gles_textured_spike.png`).

9Lite sidebar (Android Phase 2b): there is no left-side HUD button. While in game, a
desktop-style dark sidebar is docked on the right edge, open by default, with a narrow
rail and a gear icon. Tap the rail gear (or the `›` chevron in the panel header) to
minimize the panel; tap the gear again to reopen it. The game view shrinks to sit beside
the dock. DISPLAY has Resizable SD and FPS limit (Monitor/30/60/Uncapped); CAMERA has
camera sensitivity, invert yaw/pitch, pinch to zoom and drag to turn camera; MOBILE
CONTROLS has tap to drop, single-tap mode and long tap delay. Changes apply at once and
are saved to `files/config.json`. Resizable SD is on by default (`resizableSd: true` in
the bundled `config.json`): after login the software renderer fills the game area at
device resolution. A small status pill in the top-left of the game view shows the time,
network type (Wi-Fi/Mobile/Ethernet/Offline) and battery percent; tap the battery for the
exact percent in a Toast.

Branding (Android Phase 3): the launcher icon is an original 9Lite icon (orange `9` on
dark gray), the splash window background is dark with the same icon, and the app name is
`9Lite`. The APK requests the normal `ACCESS_NETWORK_STATE` permission for the status pill.
HD/GPU is not available on Android (SD only); see `docs/ANDROID_HD_PLAN.md`. With
tap-to-drop on, backpack item slots have a red tint. With single-tap mode on, a tap over
the 3D view opens the right-click menu and the next tap chooses a row or closes it;
interface taps stay normal.

First-launch server address form: start the app with no saved address (fresh
install or `adb shell pm clear com.lite2009.android`). Type the host and port and
tap **Save and start**. The app writes the values to `files/config.json` and
starts the client. Start the app again and the form does not show.

Known limits: pinch zoom, hotkeys, red drop highlight and mobile single-tap mode are not done
or not verified yet; audio is muted, plugins are inert, HD is disabled. Stop the emulator when
done: `adb emu kill`; there may be no boot window with `-no-window`, so poll
`getprop sys.boot_completed` instead.

Emulator notes (measured 2026-12-21):

* `-gpu swiftshader_indirect` (the old default here) **crashes** with a signal 11
  right after "Emulator is performing a full startup" (crash db under
  `/tmp/android-nicholas/emu-crash-37.3.10.db`). `-gpu guest -feature -Vulkan`
  boots in about 17 seconds with KVM (`emulator -accel-check` reports KVM usable).
* The first AVD creation gave a 320x640, 96 MB RAM profile that cannot boot API 34.
  The settings above fix that.
* Start the emulator detached (`setsid nohup ... &`) when another command must poll
  `adb` in the meantime. Stop it with `adb emu kill`, not `pkill -f` patterns that
  can match the shell running the command.

HD spike probes (debug activities, no launcher icon; they need a logged-in live scene):
launch `adb shell am start -n com.lite2009.android/.GlesProbeActivity` for the GLES cube,
`adb shell am start -n com.lite2009.android/.GlesMeshProbeActivity` for the terrain patch
(add `--ez model true` for the scenery-model probe). The probe copies the loaded scene
into its own GLES surface; the game itself still runs SD and HD stays off. Details and
limits are in `docs/PROGRESS.md` and `docs/ANDROID_HD_PLAN.md`.

The terrain probe (`GlesMeshProbeActivity`, default mode) now draws the HD ground
layers: underlay colour/texture, flat path overlays and a translucent scrolling water
layer. It needs the HD ground arrays kept after the scene build; the Android
`MainActivity` sets `SceneGraph.retainGroundLayers = true` for this (about 170 KB, off by
default on desktop). `--ez model true` switches back to the single scenery-model probe,
`--ez underlayOnly true` draws only the underlay layer and `--ez modelsOnly true` draws
only the live scenery/walls/ground-decor models (debug). By default the probe now also
draws the live models over the layered terrain with cutout textures, texture scroll and
distance fog.
