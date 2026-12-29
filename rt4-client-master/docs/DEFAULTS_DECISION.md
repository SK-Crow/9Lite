# The eleven defaults RuneLite ships off — a decision sheet

> **Applied in step 734:** the recommendation below is now in the code.
> `woodcutting`, `mining` and `logouttimer` declare `enabledByDefault = false` (matching
> RuneLite); `customcursor`, `inventorytags` and `idlenotifier` were already off from step 244.
> `tileindicators`, `statusbars`, `keyremapping`, `menuentryswapper` and `chatnotifications` stay on
> with an explicit `enabledByDefault = true` and a comment naming the reason. On a fresh profile
> `--plugin-toggle-test` reports **49 plugins, defaults on:35, off:14, failures:0**. Existing
> profiles are unchanged because stored values win over defaults. The text below is the original
> decision sheet.
>
> **Applied in step 244:** recommendation 1 is in place — `customcursor`, `inventorytags` and
> `idlenotifier` now declare `enabledByDefault = false`, and the shipped AppImage reports
> **42 descriptors, 32 on, 10 off** on a fresh profile. Recommendations 2 and 3 are still the
> owner's call; nothing below has been rewritten, so the reasoning still reads as it did.
>
> **Updated by step 337:** there are 43 descriptors now (Door Kicker, step 332) and it also ships
> off — it is a plugin-hub plugin, so no fresh RuneLite has it. `--plugin-toggle-test` reports
> **43, 32 on, 11 off**, which is the number to quote instead of the 42 above. The eleven below are
> untouched by that change.

`QUESTIONS.md` #9 is the last open product call in the "match RuneLite" work. The additive half is
already done (steps 226-227: `minimap`, `combatlevel`, `screenshot`, `playerindicators`, `timers` now
start **on**, as RuneLite's do). What is left is the subtractive half: eleven plugins that RuneLite
ships **off** and 9Lite ships **on**.

This page exists so the decision is one line per plugin instead of an argument. Everything below was
read out of the code, and where it says "no marker is drawn" that was checked by searching for a
reader, not assumed.

## How a flip would be made

Each of the eleven is a one-line change: add `enabledByDefault = false` to the plugin's
`@PluginDescriptor`. The annotation's default in this port is `true`
(`shell/.../plugins/PluginDescriptor.java:68`), which is why they are all on today and why no
individual plugin names it.

Two consequences worth knowing before choosing:

* **It only affects fresh profiles.** `LitePluginManager` (line 353) prefers the stored value:
  `return stored == null ? entry.enabledByDefault : Boolean.parseBoolean(stored);` — an existing
  profile keeps whatever it already has saved.
* The shipped-AppImage audit in `PROGRESS.md` steps 226-227 ("42 descriptors, 35 on, 7 off") would
  need re-running and updating, since the counts change.

## The table

"Visible at defaults?" means: does a brand-new player who never opens the settings see it?

| Plugin | What a new player gets with it on | Visible at defaults? | If turned off | My read |
|---|---|---|---|---|
| `tileindicators` | A grey 2 px outline and translucent fill on the tile you are walking to (`highlightDestinationTile = true`) | Yes, on every click-to-walk | No walk-target marker at all (see below — the core draws none) | **Keep on** |
| `statusbars` | Hitpoints / Prayer / Run energy numbers at the top left (`showHitpoints/Prayer/RunEnergy = true`) | Yes, always | The only numeric HP readout this client has | **Keep on** |
| `keyremapping` | WASD camera **and** "Press Enter to Chat" (`cameraRemap = true`, and `startUp` calls `ChatInput.setEnabled(true)`) | Yes, constantly | Vanilla 2009 chat (type directly), arrow-key camera only | **Keep on** — see below |
| `menuentryswapper` | Left-click swaps: `leftClickOptions = "Bank,Trade with,Use-quickly,Teleport"` | Yes, the first time you click a banker or another player | The game's own left-click actions | Your call |
| `chatnotifications` | Notification when your name is mentioned or a private message arrives (`nameMention`, `privateMessage = true`) | Occasionally | No chat alerts | Your call |
| `idlenotifier` | A tray notification "You are now idle!" after 5 s of no animation (`animationIdle = true`, `idleNotificationDelay = 5000`) | Yes, whenever you stand still | No idle nag | Your call |
| `logouttimer` | A countdown panel in the last minute of the client's own idle logout (`timeoutSeconds = 300`) | Rarely | No countdown; the logout itself still happens | Your call |
| `woodcutting` | Session panel while chopping, stump timers, "NOT woodcutting" title | Only while chopping | Those panels | Your call |
| `mining` | Session panel while mining, rock timers, "NOT mining" title | Only while mining | Those panels | Your call |
| `customcursor` | Nothing — `cursorStyle = CustomCursor.NONE` | No | Nothing changes | **Free to flip** |
| `inventorytags` | Nothing — `taggedItems = ""` | No | Nothing changes | **Free to flip** |

## Why three of them should stay on

These are the cases where "match RuneLite exactly" would remove something 9Lite cannot do without,
because the reason RuneLite ships them off does not exist here.

**`tileindicators`** — RuneLite can turn this off because OSRS's own client draws the destination
marker. This client does not: `MiniMenu.walkDestTileX/Y` are **written** (`MiniMenu.java:1692`,
`:1705`) and **never read anywhere** — a tree-wide search for the name returns only those four hits.
So with the plugin off, a player clicking a distant tile gets no feedback about where the character is
going. That is not "matching RuneLite", it is losing a feature the base game never had here.

**`statusbars`** — RuneLite's status bars are off because OSRS has the hitpoints and prayer orbs
next to the minimap. The 2009scape client has a minimap and no orbs, so these three numbers are the
only at-a-glance HP/prayer/run readout in the whole UI.

**`keyremapping`** — this one is the most interesting. In this port the plugin is not only key
remapping: `startUp()` calls `ChatInput.setEnabled(true)`, which turns on **"Press Enter to Chat"**
(its own header says turning the plugin off "leaves vanilla 2009 chat"). Press Enter to Chat *is*
OSRS behaviour — RuneLite ships the plugin off because the OSRS client already does it, not because
it is unwanted. Turning it off here removes WASD camera movement *and* changes how chat is typed
back to 2009's model, which is a visible regression against the goal of feeling like RuneLite.

## What flipping the free ones would actually buy

`customcursor` and `inventorytags` do nothing at their defaults, so turning them off costs nothing and
moves the count closer to RuneLite's. It is a cosmetic gain in the plugin list ("disabled, as in
RuneLite") and no behavioural change. If the goal is strictly "same defaults", the honest version of
that is: flip these two, keep the three above, and treat the remaining six as taste.

## My recommendation

1. Flip `customcursor` and `inventorytags` off (no loss, closer to RuneLite).
2. Leave `tileindicators`, `statusbars`, `keyremapping` on (each fills a gap the base client has).
3. Decide the other six on taste: `menuentryswapper`, `chatnotifications`, `idlenotifier`,
   `logouttimer`, `woodcutting`, `mining`. My preference is to keep `menuentryswapper` and
   `chatnotifications` on (they do something useful and silent until used) and to turn
   `idlenotifier` off, since a desktop-tray notification after five seconds of standing still is the
   one default that a new player is most likely to find annoying rather than helpful.

None of this has been changed. It is still `QUESTIONS.md` #9's call.
