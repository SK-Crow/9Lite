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

`client/config.json` on this branch points at the 2009scape server running on
another machine on the LAN, with the default ports:

```
"ip_management": "192.168.0.16",
"ip_address": "192.168.0.16",
"world": 1,
"server_port": 43594,
"wl_port": 43595,
"js5_port": 43595
```

Set both addresses back to `127.0.0.1` to use the local server described above;
this is a testing change, not a new default for other users.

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

With openbox running, the window opens maximized: title bar across the top, canvas
at screen `x 241-1135`, `y 26-700`. Screen coordinates are what `xdotool` takes.
On the login screen, `Log In (Existing User)` is `(633,223)`, the `SD` tile
`(573,316)`, `HD` `(674,316)`, `Graphics Options` `(633,369)` and `Quit`
`(632,445)`; after the first click the form's `Log In` button is `(633,402)` and
the username/password are already filled from `client/plugins/plsto`. Chat still
needs the click on the chat line first (window `500,470`), then `xdotool key
Return`, `xdotool type ...`, `xdotool key Return`.

**Do not click `Graphics Options` headless.** It runs the login screen's display
script, which re-applies the account's saved mode; when that is HD the client
dies on the JOGL context (see below) and the window goes with it.

Files written inside the container (`client/build`, `client/plugins`, screenshots)
end up owned by the container's mapped root (uid 524288), which makes later
host-side Gradle builds fail with `Permission denied`. Fix them with
`podman unshare chown -R 0:0 client/build client/plugins docs/screenshots`.

Isolation check (Phase 1c): before launching the client, the real display
pointer was `(2778,1088)` on both sides of a headless `mousemove 640 400` +
click, the headless pointer was `(640,400)` on `:99`, and `xdotool search
--name 2009Scape` on `DISPLAY=:0` returned 0 windows.

**The saved display mode lives in the preferences file**, not in
`client/config.json`: `${TMPDIR:-/tmp}/jagex_runescape_preferences.dat`, byte `0x17`
(23 decimal), where `2` is HD and `0` is fixed SD. It has to be `0` before a
headless launch; `version` is byte 0 and the fields are `brightness`, the
booleans, `sceneryShadowsType`, `highDetailLighting`, `highWaterDetail`, `fog`,
then the mode. Writing `0` there makes the client log through
`client.mainLoad` with `setWindowMode replace=false new=0 useHD=false`, which is
the SD path. (Byte 28 is not the mode; it is somewhere in the sound volumes.)

HD does **not** start under Xvfb on this machine. Selecting HD gives a native
SIGSEGV at `pc=0` in `jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0` via
`X11GLXContext.setSwapIntervalImpl2` during context creation
(`client/hs_err_pid*.log`). Use SD headless; HD behaviour needs the real GPU.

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

HD under Xvfb software GL sometimes dies during JOGL context creation:

    SIGSEGV ... Problematic frame: C 0x0000000000000000
    j  jogamp.opengl.x11.glx.GLX.dispatch_glXQueryDrawable0(...)
    j  jogamp.opengl.GLContextImpl.makeCurrent(...)

The crash is in JOGL's shared-resource thread while the first GL context is made
current, before any 9Lite code runs, and it happens on a minority of launches
(two of nine in one session). Relaunching the same command started the client
on the next attempt, and HD then renders on llvmpipe. Treat it as an old JOGL
2.4.0 against this container's Mesa rather than a client fault: retry, and only
investigate if every launch crashes. FPS and sample counts still need the real
GPU.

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
