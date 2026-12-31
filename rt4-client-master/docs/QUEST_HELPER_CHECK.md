# Quest Helper: a five-minute check in your own client

The helper moves the guide on two signals: the quest value the game sends, and the words of the quest
journal. Both are proven in a headless client and in a live one (steps 602 to 608). What is left for you is a
real play-through of the four checks below, in your own client, with your own quests.

## What is already proven, so you do not need to check it

In a headless client (steps 578 to 593): every one of the 96 journal phrases is in the server's own words;
each of the 343 guide steps that names one lands on its own step and not a later one; the path from the open
sheet to the saved step works; Done and Back hold until the journal changes; both automatic switches win; the
guide never moves back, holds at its end, reads only its own quest's sheet, keeps its step across a restart,
and jumps to the end of a finished quest.

In a live client against a local server (steps 602 to 606): interface 275 is read and its title matched to a
guide; the guide moves from step 1 to step 2 and to its end when the quest value changes; it does not move
back when the value does; a finished quest reports `step=done`.

The journal words moving the guide on their own was measured live in step 608, on The Restless Ghost: with
the server stage set to 30 and the quest value still saying step 2, the guide went to step 5, named by the
journal's own line about the Wizard's Tower.

What to look at: the Quest List panel's guide block. It shows one step of the quest you picked.

Where the panel is: it is the sidebar at the right edge of the client window, not the game's own quest tab.
The sidebar's buttons are a column about 20 pixels from the right edge; the Quest Helper's button is the
fifth from the top. Step 615 has a picture of it: `docs/screenshots/quest-helper-panel-guide.png`.

## 1. The journal names the step

1. Start the game and open the **quest tab**.
2. Pick a quest you have not started, for example **Imp Catcher**.
3. Read its journal, then close the journal.
4. Open the **Quest List** panel and pick the same quest.

Expected: the guide sits on **step 1**, "Talk to Wizard Mizgog...".

## 2. The journal moves the guide on

1. Start Imp Catcher: talk to Wizard Mizgog and accept the beads task.
2. Open the quest journal again (the sheet must be drawn), then close it.
3. Look at the guide.

Expected: the guide is on **step 2**, "Kill imps for the four beads...". The quest value only says "in
progress" at this point, so the journal's own line is what names step 2.

## 3. The last step is named too

1. Collect all four beads.
2. Open the journal again, then close it.

Expected: the guide is on **step 4**, "Give the four beads to Wizard Mizgog". The journal line
"I have collected all the missing beads" is what moved it.

## 4. The quest's end

1. Give the beads to Mizgog and finish the quest.

Expected: the guide jumps to its end by itself.

## If something is wrong

Run the client with `-D9lite.journalDump=true` and repeat a step. The client prints one line per change:

```
journal-dump title=Imp Catcher todo=... done=... guide=Imp Catcher step=2 steps=4 saved=1 varp=1 mark=step 2 of Imp Catcher
```

Send that line with what you saw. `title`, `todo` and `done` are the sheet the client read. `guide` and
`step` are what the panel chose. `steps` is the guide's length, `saved` is the number stored in the settings,
`varp` is the game's own quest value, `mark` is what the panel marked on the map, and `note` is which signal
the block credits for the step: `stage`, `journal` or `none`. With those, a wrong phrase, a wrong rule and a
stale screen can be told apart.

## What the self test prints, line by line

`9Lite-1.0.0-x86_64.AppImage --quest-helper-test` prints these lines and exits 0 when all of them hold. The 65 written guides cover all 65 tracked quests.
Each one names the check that keeps it true.

| Line | What it proves |
|---|---|
| `phrases=353 land on their own step` | Every guide step that names a journal phrase moves the guide to that step, and a struck phrase moves to the next. Step 582 |
| `marks step1=...,... end=...,...` | A step's own tile marks it, and a step with none falls back to the quest's start. Step 568 |
| `journal start=0 beads=1 all=3` | Imp Catcher's real journal words name steps 1, 2 and 4. Step 570 |
| `journal mixed=2 reset=3` | A mixed sheet still picks the furthest step, and a reopened older sheet does not. Step 571 |
| `panel journal step=2 then=4` | The whole path works: interface 275, the cache, the rule, the saved step. Step 581 |
| `switch off=1 on=2` | The auto-advance switch, not a broken rule, stops the guide. Step 584 |
| `hold done=3/3 sheet=4 back=3/3` | Done and Back hold until the journal changes. Step 583 |
| `sheet read title=... todo=1 done=1` | The plugin reads the sheet even when another panel shows. Steps 579 and 580 |
| `restart saved=3 reopened=3` | The step survives a new client. Step 585 |
| `automark on=true cleared=false moved=true off=false` | The mark appears, holds a clear, and obeys its switch. Step 586 |
| `complete step=5 of=5` | A finished quest shows the guide's end, and its report line says `step=done`. Steps 587 and 603 |
| `clamp reached=4 old=4 done=5/5` | The guide never moves back by itself and stops at its end. Step 588 |
| `foreign sheet=1 own=3` | A guide reads only its own quest's sheet. Step 589 |
| `block lines=4 step2=true` | The panel shows the step it saved, not another one. Step 592 |
| `items listed=true missing=true` | A step's items are listed and marked. Step 593 |
| `guides=65 tracked=65 steps=462 marked=271 staged=65 lined=64 auto=varp197` | The guides load, every step is shaped, and the one quest value the tests drive moves the guide. Steps 568 to 571, 707, 708, 949 to 955, 958, 960 and 961 |
| `press-text-test words=2 first=log in (existing user)` | The words a test run presses are split and folded the way the press tool reads them. Step 600 |
| `across-break step=5 of=7` | A journal phrase the server splits across two of its breaks still names its step. Step 608 |
| `complete-sheet step=7 of=7` | A sheet whose to-do list says `QUEST COMPLETE!` ends the guide, even when the quest value still says in progress. Step 609 |
| `journal-note words=true` | The guide block says "Your quest journal set this step" when the words moved it, and does not claim the quest stage did. Step 613 |
| `quest-arrow-test north=0 east=90 turned=180 edge=382,18 arrow=3 label=12 tiles` | The world arrow and line geometry: north is up, east is right, a quarter-turn camera turns east down, the edge tip sits on the view ellipse, the edge arrow points outward from its tip, and the distance label uses tiles. Step 700 |
| `stage-note step=1 value=0 stage=true words=false` | With no journal read at all, the block credits the quest stage instead, so the line is not stuck on the journal. Step 617 |
| `review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true` | The Quest Helper metadata for all sixty-five reviewed guides (requirements, items, recommendations, enemies, rewards), icon resources, count item states, count/until auto-advance and the saved active quest all work. Steps 944, 947, 948 and 949 |

## What is expected to stay manual

Some steps have no journal line of their own, so the guide cannot name them: Black Knights' Fortress 3-5,
Prince Ali Rescue 3-5, Merlin's Crystal 5, Demon Slayer 8, The
Restless Ghost 3 and 6, Ernest the Chicken 3 and 6, and Cook's Assistant 3, 4, 7, 9 and 10 (the field
gates, the farmhouse door, the mill door and using the grain on the hopper). Use **Done** for those.
The reasons are in `docs/PROGRESS.md`, step 571. The rotation audits also found that Dragon Slayer 5-7
and Vampire Slayer 1-3 need **Done** because the journal lists parallel tasks; Witch's House 4 and 5
(the diary and mouse puzzle) and Garden of Tranquility 9-11 (Brother Althric, the statues and planting)
need **Done** as well. All Fired Up step 5 to 6 now advances on the stage-70 journal line (step 954).
Shield of Arrav now advances through the half-certificate count into its last step (step 955).
The focused flow pass (step 957) found more steps that only have **Done**: A Soul's Bane 3-7 (the quest
class is commented out in this server build), Clock Tower steps 3-5 now advance on the struck cog lines,
Sheep Herder 3-5 (parallel sheep lines), Rag and Bone Man 3-6 (parallel bone checklist), Murder
Mystery 3-8 (evidence lines are inventory-based and parallel), Plague City 6, While Guthix Sleeps 3-4,
Fremennik Trials 3-7, and Observatory step 8 was merged into step 7. Vampire Slayer 4-5, Big Chompy 7-8,
Witch's Potion 2-3, Desert Treasure 8-9, Horror from the Deep 2-3 and Nature Spirit 8-9 were merged into
single steps so their signals reach the end. Doric's Quest now has three counted mining steps, and
Heroes' Quest uses counts for the firebird feather and cooked lava eel instead of parallel journal lines.
The six remaining flow notes from step 957 (The Golem, Zogre Flesh Eaters, Fishing Contest,
Observatory Quest, Roving Elves and The Hand in the Sand) were fixed in step 958; see
`docs/QUEST_HELPER_REVIEW.md`.
The sixth rotation audit (step 959) corrected 6 guides (Fishing Contest tile, Heroes' Quest
armband count, Plague City steps 4/6/7, Merlin's Crystal beehive wording, Black Knights'
Fortress step 6 route and Ernest the Chicken part locations) and found 59 clean.
The seventh rotation audit (step 960) corrected 4 guides (The Hand in the Sand items,
Nature Spirit steps 7-8, Sheep Herder steps 2-3 merged, Temple of Ikov step 3 line), found 60 clean,
and wrongly removed Jungle Potion's stage 3/5/7/9 values.
The eighth rotation audit (step 961) restored the Jungle Potion stages and corrected 10 more guides
(Gertrude's Cat 100 coins, Merlin's Crystal beehive Take-from route, Sea Slug Holgart tile, The Dig
Site two ropes and shaft route, The Fremennik Trials votes and Poison Salesman, The Tourist Trap gate
and barrel items, Zogre Flesh Eaters item name, Death Plateau Tenzing direction, Clock Tower rat gate,
Goblin Diplomacy header comment) and found 54 clean.
