# Plugins disabled in favour of the 9Lite shell

These are the stock RT4 `client/plugins` folders that the RuneLite-style shell in
`rt4-client-master/shell/` now does itself, plus the developer tools that drew on
the game view. They are kept here, unchanged, so re-enabling one is a move back
into `client/plugins/` and nothing else.

The client loads whatever folder `pluginsFolder` in `client/config.json` names,
default `plugins`, resolved against the working directory. A run started from
anywhere else loads no plugins at all (the log says "Skipping plugin
initialization"), which is why these went unnoticed for a while.

## Duplicates of shell features

| Plugin | What the shell does instead |
|---|---|
| `BasicInputQOL` | Scroll-wheel zoom and middle-drag camera: the Camera plugin (`CameraPlugin`, wheel + middle button in core `Mouse`/`Camera`), so two implementations would both move the camera |
| `GroundItems` | `GroundItemsPlugin`: its own labels, colours, price and menu entries. Both drawn at once is what stacked labels over the hover tooltip |
| `ToggleResizableSD` | Graphics plugin, `Resizable SD` setting (F12 here toggled a second, independent mode switch) |
| `TakeScreenshot` | `ScreenshotPlugin` (Ctrl+PrintScreen would have fired both) |

## Developer tools

`InterfaceDebugPlugin` (the `[DF ACTION]` / `RCMindex` lines in the chatbox after
clicks), `OverheadDebugPlugin` and `VarpLogPlugin` all print to the game view or
chatbox. They are useful while reverse-engineering and were never meant for a
normal session; move one back if you need it.

## UI and network

`KondoKit` adds a second right-side panel with its own navigation, which is the
one thing the shell is for, and it painted "KondoKit Loading Sprites..." over the
login menu and the game view (its sprite loader failing, not the shell).
`ChatboxHelmets` fetches account-type icons from the live server API, so it makes
a network request the shell should not be making.

See `docs/PROGRESS.md` step 132 for the before/after screenshots.
