# Quest Helper: source review and build plan

This note records the review of the RuneLite Quest Helper source, the feature
list it offers, and the plan for the 9Lite version that guides all 65
quests this server tracks. The source was read at `/tmp/questhelper` (a temporary
clone, not part of this repository).

## The source

* Repository: `Zoinkwiz/quest-helper`, BSD-2-Clause, copyright Zoinkwiz and
  contributors, 2020.
* Size: 718 Java files, about 15 MB including images, 189 quest directories.
* It is a RuneLite plugin: `@PluginDescriptor` on `QuestHelperPlugin`, a Swing
  sidebar panel, and `Overlay` classes that draw on the game canvas.

### How it is put together

| Part | What it does |
|---|---|
| `QuestHelperPlugin` | Registers the config, panel, overlays and menus; rebuilds the current quest's state every tick. |
| `questhelpers/QuestHelper` | Base class for every quest: requirements, steps, sections, rewards. `BasicQuestHelper` is the common form. |
| `helpers/quests/<quest>` | One class per quest. Each builds its steps and requirements in Java: `new NpcStep(...)`, `new ObjectStep(...)`, `new ItemRequirement(...)`. |
| `steps/` | Step types: NPC, object, item, dialogue, puzzle, emote, dig, ship, and conditional/multi variants. |
| `requirements/` | Item, skill, quest, quest point, varbit/varp, zone, dialogue and manual requirements. Items can be checked in the bank, inventory or equipment. |
| `overlays/` | World arrow, world line, tile highlight, minimap dot, widget highlight, tooltip. |
| `panel/` | Quest overview, requirement list with have/missing, rewards, step list, manual skip. |
| `QuestHelperConfig` | About 40 options: hide hints, compact mode, bank highlights, step text size, item overlays, and more. |
| `managers/`, `statemanagement/` | Quest state from varps/varbits and dialogue, bank and container caches, overlay selection. |

Feature list, in the order a player meets it:

1. Pick a quest from a searchable, filterable list with its state.
2. See quest requirements (items, skills, quests, quest points) and which are met.
3. See the current step, the steps already done, and the next ones.
4. See the exact place to go: a marker on the minimap, a tile in the world,
   an arrow and line to the target, and a highlight on the NPC or object.
5. See item requirements for the step, marked have or missing, and highlighted
   in the inventory and bank.
6. Step through manually when the game state cannot tell, with skip and back.
7. See dialogue options and the expected chat lines for a step.
8. See rewards, and whether the quest is complete.

## What 9Lite has, and what this build will do

9Lite already has: the tracked quest table with states from varps
(`QuestData`), the quest start places (`QuestPlaces`), the minimap painter, the
quest journal reader (`QuestSheet`), and a sidebar panel with search, rows and
a journal block. It does not have: a step database, step progress, item checks
for a step, or world markers.

This build adds, in one phase:

* A step database, one text file per quest, in
  `shell/src/main/resources/net/runelite/client/plugins/questlist/guides/`,
  listed by `index.txt`. The parser is strict and the self test reads every
  file.
* Step 944 updates the panel to the Quest Helper layout: the plugin icon and
  start arrow, single-line quest rows with an arrow button, a search box that
  hides while a guide is open, an active-quest highlight, the Requirements,
  Required items, Recommended, Enemies and Rewards sections, a full All steps
  list with the current step in orange, and a back arrow that closes the guide.
* Progress saved per quest in the plugin's config (`QuestListConfig.progress`),
  and the open quest saved in `QuestListConfig.activeQuest`, so the guide and
  the step both survive a restart. A finished quest is shown as complete
  from its varp, whatever the saved step says.
* Step 944 adds automatic advancement from a step's `count:` line (the bag
  holds that many of the item) and `until:` line (the varp or varbit reaches
  that value), in addition to the quest stage and journal rules.
* Item checks from the backpack. Item names are resolved through the cache
  table the same way the Item Stats plugin does it.
* The Open Journal event selects that quest's guide, like RuneLite's helper.
* The plugin is renamed "Quest Helper" (group stays `questlist`, so saved
  settings keep working).

Not in this phase, and why:

* World arrow and line: the tile highlight landed in step 400, and the blue
  ground line and arrow (over the mark, or at the edge pointing to it when out
  of sight) landed in step 700 in `QuestWorldOverlay`. Step 733 adds RuneLite's
  3D arrow model (a shaded arrow projected at the marked tile) and the per-quest
  path (the client's own pathfinder around walls and water, with a straight-line
  fallback).
* Stage-driven auto-advance is in from step 401, but only where the server
  writes a finer value to the client. A quest's progress varp holds just
  not stated/started/complete for every quest here; 7 guides carry a
  `watch:` line for a varbit or secondary varp the server writes, and 64 of
  the 65 carry `stage:` lines for the quest's own config values. The rest
  of the step tracking comes from the journal's `line:` phrases.
* Inventory highlights: the shell has no inventory highlight API and the
  painter is a separate change. Step 733 added bank checks: item lines read the
  bank container 95 and show items held there as "(bank)".
* The other 84 quests have no progress config in this server build, so the
  panel does not list them and the helper has nothing to track. All 65 tracked
  quests now have a written guide (step 708).

## Data format

One file per quest, named exactly like the quest (`Witch's House.txt`). The
loader reads `index.txt` (one quest name per line) and then each file.

```
# Witch's House
start: 2897,3373,0
requirements: none

step: Talk to the boy outside the witch's house.
at: 2900,3374,0
---
step: Pick up the ball in the garden.
items: Ball
at: 2903,3376,0
stage: 16
---
```

* `# Name` on the first line, matching the quest exactly.
* `start: x,y,plane` optional; `requirements:` is free text, `none` for none.
* Each step starts with `step:`; `items:` is a comma list of item names the
  player needs for that step (counts go in the text); `at: x,y,plane` is the
  place to mark. `---` ends a step.
* `watch: varp N` (or `watch: varbit N`) is optional and names the value the
  guide follows; without it the guide watches the quest's own progress config
  from `QuestData`. It needs at least one `stage:` line.
* `stage: N` on a step is an exact value of the watched config that means
  "this is the step to do". A value may appear on one step only. The server
  writes bit masks and counters (Demon Slayer's varp 222, The Tourist Trap's
  varp 907), so the values are the composites the server itself writes.
* 4 to 8 steps per quest, one action per step, plain ASCII text.
* Step 944 optional keys, backward compatible with old guide files:
  * `requirement: <line>` - one quest or skill requirement, shown under
    Requirements. `requirements: none` stays valid.
  * `required-item: <item>` - one quest item, optionally with a count
    (`required-item: 6 Clay`). The panel checks the count in the bag and bank.
  * `recommended: <line>` - one recommendation.
  * `recommended-item: <item>` - a useful item, with the same count check.
  * `enemy: <name>` - an enemy to defeat.
  * `reward: <line>` - one reward.
  * `notes: <line>` - extra notes; may repeat.
  * Step keys: `count: N Item` (auto-advance when the bag holds N of Item),
    `until: varp N=V` or `until: varbit N=V` (auto-advance when the value
    reaches V), and `section: <title>` (a heading in the step list).

## Quest review

The review of the guides against the 2009scape server source is tracked in
`docs/QUEST_HELPER_REVIEW.md`. It covers all 149 server quests: the 65 tracked
quests with guides and the 84 with no progress config. The first five easy
quests were reviewed in step 944; the rest stay Pending until each is checked
against its server quest class and dialogue.

The step content comes from the 2009scape server's own quest class (its
journal lines and dialogue), not from the OSRS wiki or the RuneLite helper's
wording, so the guide matches this server build. The Quest Helper source is
used for the shape of the feature only; no code or step text is copied.

## Build order

1. Parser, model, progress store and item check (this step).
2. The panel block and the plugin rename (this step).
3. The 65 quest files, written in parallel by agents against the server's
   quest classes (steps 399 and 708).
4. The self test (`--quest-helper-test`) reads every file, walks the progress
   store and checks the item line.
5. The world tile highlight (step 400), from the same Mark step place the
   minimap dot uses.
6. Stage-driven auto-advance (step 401), from the values the server writes to
   the client.
7. The 3D arrow model, per-quest path and bank checks landed in step 733. The
   world arrow and line landed in step 700; all 65 tracked quests have guides as
   of step 708.
