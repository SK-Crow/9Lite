# Quest Helper guide review

This file tracks the review of every written quest guide against the 2009scape
server source. The server files are the authority for requirements, steps,
rewards, item names and varps. Locations already measured in earlier steps were
kept unless the quest class or dialogue showed a mistake.

## Summary

* Server quests in the enum: 149.
* Tracked quests with a progress varp: 65. Each has a guide in `index.txt`.
* Reviewed against the server source so far: 65 of 65 (steps 944, 947, 948 and 949).
* Pending review: 0 of 65.
* Untracked quests with no progress varp: 84. They have no guide and no state
  in this server build. `Goblin Diplomacy.txt` exists as a draft file from
  step 942 but is not in `index.txt` or `QuestData.QUESTS`.

## First batch: five easy quests, reviewed in step 944

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Cook's Assistant | Reviewed | `cooksassistant/CooksAssistant.kt` | Varp 29 is 0/1/2. Requirement: none. Required items: Bucket of milk, Pot of flour, Egg. Recommended items: Empty pot, Empty bucket. Rewards: 1 Quest Point, 300 Cooking XP, use of the Lumbridge Castle range. Steps 2-14 match the kitchen, farm and mill actions; the milk, grain and flour steps have count checks. |
| Sheep Shearer | Reviewed | `sheepshearer/SheepShearer.kt` | Varp 179 is 0/20/21. Requirement: none. Required items: Shears, 20 Ball of wool. Rewards: 1 Quest Point, 150 Crafting XP, 60 Coins. The 20 wool and 20 ball steps have count checks. The shears, spinning wheel and Fred delivery steps match the server. |
| Doric's Quest | Reviewed | `doricsquest/DoricsQuest.kt` | Varp 31 is 0/1/100. The guide wrongly said `15 Mining` was a requirement. The server journal says there are no requirements and level 15 Mining only helps, so this is now Requirement: none, with Mining 15 as a recommendation. Required items: 6 Clay, 4 Copper ore, 2 Iron ore. Rewards: 1 Quest Point, 1300 Mining XP, 180 Coins, use of Doric's anvils. |
| Witch's Potion | Reviewed | `witchpotion/WitchsPotion.kt`, `WitchsPotionListeners.kt` | Varp 67 is 0/1/3. Requirement: none. Required items: Onion, Rat's tail, Burnt meat, Eye of newt. Enemy: Rat (for the rat's tail). Rewards: 1 Quest Point, 325 Magic XP. Giving the ingredients now has the journal line `I brought her an onion`. The cauldron step keeps `until: varp 67=3`. |
| The Restless Ghost | Reviewed | `therestlessghost/RestlessGhost.java`, `RestlessGhostPlugin.java`, `RestlessGhostSkull.java` | Varp 107 is 0/4/5. Requirement: none. Enemy: Skeleton (level 13). Rewards: 1 Quest Point, 1125 Prayer XP. Fixed the duplicated altar text: step 5 now only climbs down the ladder, and step 6 searches the altar with `until: varp 728=5`. Step 7 now says to open the coffin if it is closed and use the Skull on the open coffin. Talking to Urhney has a Ghostspeak amulet count check. |

Notes from the first batch:

* The quest stage alone cannot tell every step apart. Cook's Assistant,
  Sheep Shearer and Witch's Potion keep finer internal stages on the server
  only. Doric's Quest has one in-progress value. The Restless Ghost keeps
  finer stages 10/20/30/40 on the server only, so its guide also uses the
  amulet count, the journal lines, varp 728=5 and manual Done/Back where the
  client has no signal.
* The Quest Helper panel checks item counts against the backpack and the bank,
  and shows `(have)`, `(bank)` or `(missing)` for quest items and step items.

## Second batch: five quests, reviewed in step 947

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Imp Catcher | Reviewed | `wiztower/quest/ImpCatcher.java`, `wiztower/handlers/WizardTowerPlugin.java` | Varp 160 is 0/1/2. Requirement: none. Required items: Black bead, Red bead, White bead, Yellow bead. Enemy: Imp. Rewards: 1 Quest Point, 875 Magic XP, Amulet of accuracy. Added the metadata. The three steps match Mizgog's start, bead collection and hand-in dialogues. |
| Rune Mysteries | Reviewed | `lumbridge/quest/runemysteries/RuneMysteries.java`, `DukeHoracioRMDialogue.kt`, `wiztower/handlers/WizardTowerPlugin.java` | Varp 63 is 0/1/6. Requirement: none. Rewards: 1 Quest Point, access to the Runecrafting skill, Air talisman. Added the metadata. The five steps match Duke Horacio, Sedridor, Aubury and the return of the notes; Sedridor hands back the Air Talisman at the end. |
| Romeo & Juliet | Reviewed | `varrock/quest/romeo/RomeoJuliet.java`, `RJCutscenePlugin.java`, `JulietDialogue.java`, `FatherLawrenceDialogue.java`, `ApothecaryDialogue.java` | Varp 144 is 0/1/100. Requirement: none. Required item: Cadava berries. Rewards: 5 Quest Points. Added the metadata. The nine steps match Romeo, Juliet's message, Father Lawrence, the Apothecary, the cadava bush and the final cutscene. |
| Ernest the Chicken | Reviewed | `draynor/quest/ernest/ErnestTheChicken.java`, `ErnestTheChickenPlugin.java`, `ErnestDialogue.java`, `ProfessorOddensteinPlugin.java`, `VeronicaDialogue.java`, `ManorFountainDialogue.java` | Varp 32 is 0/1/3. Requirement: none. Required items: Oil can, Pressure gauge, Rubber tube. Recommended: Fish food. Rewards: 4 Quest Points, 300 Coins. Added the metadata, the `watch: varp 32` line and a final step to talk to Ernest after Dr Oddenstein changes him back. |
| The Knight's Sword | Reviewed | `falador/quest/TheKnightsSword.java`, `FaladorSquireDialogue.java`, `ThuroDialogue.java` | Varp 122 is 0/1/7. Requirement: level 10 Mining. Required items: Redberry pie, 2 Iron bars, Blurite ore. Enemy: level 57 Ice warrior. Rewards: 1 Quest Point, 12,725 Smithing XP. Added the metadata, the `watch: varp 122` line, the Squire talk between Thurgo and the portrait, and corrected the cave enemy to the journal's level 57 Ice warriors. |

Notes from the second batch:

* These five quests also keep finer server stages than their config sends. The
  guide still moves only on the config, item counts and, where present,
  journal lines.
* Ernest the Chicken now watches varp 32, and The Knight's Sword now watches
  varp 122, so their last steps mark done when the quest completes.

## Third batch: five quests, reviewed in step 948

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Clock Tower | Reviewed | `ardougne/quest/clocktower/ClockTower.kt`, `ClockTowerListeners.kt`, `BrotherKojoDialogueFile.kt` | Varp 10 is 0/1/8. Requirement: none. Required items: the four coloured cogs, plus a bucket of water or ice gloves and rat poison. Rewards: 1 Quest Point, 500 Coins. Added the metadata and `watch: varp 10`, revised the cog steps to say one cog at a time, and put `stage: 8` on the final step. |
| Druidic Ritual | Reviewed | `taverley/quest/DruidicRitual.kt`, `KaqemeexDialogue.java`, `SanfewDialogue.java` | Varp 80 is 0/3/4. Requirement: none. Required items: Raw bear meat, Raw rat meat, Raw chicken, Raw beef. Rewards: 4 Quest Points, 250 Herblore XP, access to the Herblore skill. Added the metadata, `watch: varp 80` and `stage: 4` on the final step. |
| Fishing Contest | Reviewed | `kandarin/quest/fishingcontest/FishingContest.java`, `DwarfDialogue.java`, `MorrisDialogue.java`, `BonzoDialogue.java`, `GarlicPipeInteraction.java`, `FishingContestCutscene.java` | Varp 11 is 0/1/5. Requirement: Level 10 Fishing. Required items: Fishing rod, Garlic, Red vine worm, 5 Coins. Rewards: 1 Quest Point, 2437 Fishing XP, access to the White Wolf Mountain tunnel shortcut. Added the metadata, `watch: varp 11`, the pipe garlic step and `stage: 5` on the final step. |
| Plague City | Reviewed | `ardougne/quest/plaguecity/PlagueCity.kt`, `PlagueCityListeners.kt`, `EdmondDialogue.kt`, `AlrenaDialogue.kt`, `BravekDialogue.kt`, `JethickDialogue.kt`, `MilliRehnisonDialogue.kt`, `ClerkDialogue.kt`, `KidnappedElenaDialogue.kt`, `UndergroundCutscene.kt`, `HangoverRecipe.kt` | Varp 165 is 0/1/29. Requirement: none, with level 4 Cooking recommended for the cure. Required items: Dwellberries, 4 Buckets of water, Spade, Rope, Pestle and mortar, Chocolate bar, Bucket of milk, Snape grass. Rewards: 1 Quest Point, 2,425 Mining XP, an Ardougne teleport scroll. Added the metadata and `watch: varp 165`, added the Jethick book return to Ted at the Rehnison house, split the Clerk and Bravek hangover cure steps, corrected the pestle and mortar source (Alrena gives it only after the cure), and put `stage: 29` on the final step. |
| The Dig Site | Reviewed | `digsite/quest/thedigsite/TheDigSite.kt`, `TheDigSiteListeners.kt`, `ExaminerDialogue.kt`, `StudentsDialogue.kt`, `DigsiteWorkmanDialogue.kt`, `DougDeepingDialogue.kt`, `ArchaeologicalExpertListener.kt`, `ChemicalsBook.kt` | Varp 131 is 0/1/9. Requirements: level 10 Agility, level 10 Herblore, level 25 Thieving. Rewards: 2 Quest Points, 15,300 Mining XP, 2,000 Herblore XP, 2 Gold bars. Added the metadata and `watch: varp 131`; split the three exams into their own steps and corrected the student items (animal skull, teddy bear/lucky mascot, special cup for exam 1, opal for exam 3); added the invitation letter hand-in, the brick wall and Doug Deeping chest key step, the chemical gathering and mixing step, and `stage: 9` on the final step. |

Notes from the third batch:

* Clock Tower, Fishing Contest and Plague City also keep finer server stages
  than their config sends. The guides use the config values only.
* The Dig Site journal lists three skill levels, and the exam and listener code
  checks the Thieving and Herblore levels directly.
* Plague City's hangover cure needs level 4 Cooking to mix chocolate dust into
  milk. Alrena's pestle and mortar dialogue runs only after Bravek is cured, so
  the guide now says to bring or get a pestle and mortar.

## Fourth batch: ten quests, reviewed in step 949

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Black Knights' Fortress | Reviewed | `falador/quest/blackknightsfortress/BlackKnightsFortress.java`, `BKFortressPlugin.java`, `SirAmikVarzeDialogue.java`, `FortressGuardDialogue.java`, `BKCabbagePlugin.java`, `BKListenDialogue.java` | Varp 130 is 0/1/4. Requirement: 12 Quest Points. Required items: Bronze med helm, Iron chainbody, Cabbage. Rewards: 3 Quest Points, 2500 Coins. Added metadata, `watch: varp 130` and final `stage: 4`; corrected the cabbage source to Draynor Manor. |
| Demon Slayer | Reviewed | `varrock/quest/demonslayer/DemonSlayer.java`, `DemonSlayerPlugin.java`, `DSlayerDrainPlugin.java`, `GypsyArisDialogue.java`, `SirPyrsinDialogue.java`, `DemonSlayerCutscene.java` | Varp 222 is 0/1/3, plus raw server-written values on cutscene steps. Requirement: none. Required items: Bucket of water, 25 Bones. Enemy: Delrith (level 27). Rewards: 3 Quest Points, Silverlight. Added metadata and `watch: varp 222`. |
| Dragon Slayer | Reviewed | `varrock/quest/dragonslayer/DragonSlayer.kt`, `DragonSlayerPlugin.java`, `DSMagicDoorPlugin.java`, `KlarenseDialogue.java`, `WormbrainDialogue.java`, `OziachDialogue.java`, `GuildmasterDialogue.java` | Varp 176 is 0/1/10. Requirement: 32 Quest Points. Required items include the maze key, lobster pot, unfired bowl, silk, Wizard's mind bomb, 10,000 Coins, anti-dragon shield, 2,000 Coins, 3 planks, 30 steel nails, hammer and Crandor map. Enemy: Elvarg (level 83). Rewards: 2 Quest Points, 18,650 Strength XP, 18,650 Defence XP, rune platebody use. Added metadata, `watch: varp 176`, final `stage: 10` and the Elvarg's head return step. |
| Pirate's Treasure | Reviewed | `portsarim/quest/piratestreasure/PiratesTreasure.java`, `PiratesTreasurePlugin.java`, `GardenerNPC.java`, `RedbeardFrankDialogue.java`, `LuthasDialogue.java`, `KaramjaBananaCrateListener.kt`, `PortSarimPlugin.java`, `WydinDialogue.java` | Varp 71 is 0/1/4. Requirement: none. Required items: Karamjan rum, Spade. Enemy: Gardener. Rewards: 2 Quest Points, One-Eyed Hector's treasure, Karamja pay-fare. Added metadata, `watch: varp 71`, final `stage: 4`; expanded the rum smuggling and gardener steps. |
| Prince Ali Rescue | Reviewed | `alkharid/quest/princealirescue/PrinceAliRescue.java`, `PrinceAliRescuePlugin.java`, `LadyKeliDialogue.java`, `LeelaDialogue.java`, `AggieDialogue.java`, `JoeGuardDialogue.java`, `HassanDialogue.java`, `GardenObjectsPlugin.kt`, `PrinceAliDialogue.java` | Varp 273 is 0/1/110. Requirement: none. Required items: Soft clay, Bronze bar, Rope, 3 Beers, Pink skirt, Blonde wig, Skin paste. Rewards: 3 Quest Points, 700 Coins, free toll gate. Added metadata, `watch: varp 273`, final `stage: 110`; clarified the wig, paste and Leela key steps. |
| Shield of Arrav | Reviewed | `varrock/quest/shieldofarrav/ShieldOfArrav.java`, `ShieldArravPlugin.java`, `ReldoDialogue.java`, `StravenDialogue.java`, `KatrineDialogue.java`, `ShieldOfArravBook.kt`, `CuratorHaigHalenSOADialogue.java`, `CertificatePlugin.java`, `KingRoaldArravDialogue.kt`, `CharlieTheTrampDialogue.kt`, `BaraekDialogue.java`, `JohnnyBeardNPC.java` | Varp 145 is 0/1/7. Requirement: none. Required item: 20 Coins. Enemy: Jonny the Beard. Rewards: 1 Quest Point, 600 Coins. Added metadata, `watch: varp 145`, final `stage: 7`; fixed the certificate flow and the book and 20-coin steps. |
| Vampire Slayer | Reviewed | `draynor/quest/vampire/VampireSlayer.java`, `VampireSlayerPlugin.java`, `DrHarlowDialogue.java`, `MorganDialogue.java` | Varp 178 is 0/1/3. Requirement: none. Required items: Beer, Stake, Hammer, Garlic. Enemy: Count Draynor (level 34). Rewards: 3 Quest Points, 4,825 Attack XP. Added metadata, `watch: varp 178` and final `stage: 3`. |
| Big Chompy Bird Hunting | Reviewed | `kandarin/quest/chompybird/ChompyBird.kt`, `ChompyBirdDialogues.kt`, `RantzNPC.kt`, `BloatedToadNPC.kt`, `ChompyBirdNPC.kt` | Varp 293 is 0/1/65. Requirements: 5 Fletching, 30 Cooking, 30 Ranged. Required items: Achey tree logs, Wolf bones, Feathers, Knife, Chisel. Rewards: 2 Quest Points, 262 Fletching XP, 1470 Cooking XP, 735 Ranged XP, ogre bow and ogre arrows. Added metadata, `watch: varp 293`, final `stage: 65`, the six ogre arrows hand-in and chompy plucking steps. |
| Zogre Flesh Eaters | Reviewed | `gu'tanoth/quest/zogreflesheaters/ZogreFleshEaters.kt`, `ZogreFleshEatersListeners.kt`, `GrishDialogue.kt`, `OgreGuardDialogue.kt`, `ZavisticRarveDialogueFile.kt`, `SithikIntsDialogue.kt`, `SlashBashBehavior.kt`, `BartenderDialogueFile.kt` | Varbit 487 (varp 455) is 0/1/13. Requirements: Jungle Potion, Big Chompy Bird Hunting, 30 Ranged, 4 Smithing, 8 Herblore. Enemy: Slash Bash (level 111). Rewards: 1 Quest Point, 2,000 XP each in Ranged, Fletching and Herblore, brutal arrows and disease cure potions. Added metadata, `watch: varbit 487`, final `stage: 13`; moved 30 Fletching to recommended and added the ogre gate key step. |
| Creature of Fenkenstrain | Reviewed | `morytania/quest/creatureoffenkenstrain/CreatureOfFenkenstrain.kt`, `CreatureOfFenkenstrainListeners.kt`, `DrFenkenstrainDialogue.kt`, `GardenerGhostDialogue.kt` | Varp 399 is 0/1/8, and the server writes 3 at an internal stage. Requirements: 20 Crafting, 25 Thieving, Priest in Peril, The Restless Ghost. Required items: Spade, Amulet of ghostspeak, Needle, 5 Thread, Silver bar, Bronze wire. Rewards: 2 Quest Points, Ring of Charos, 1,000 Thieving XP. Added metadata, `watch: varp 399`, `stage: 3` on the conductor step and final `stage: 8`; added the quiz answers, grave and tower key details. |

## Fifth batch: ten quests, reviewed in step 949

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Death Plateau | Reviewed | `burthorpe/quest/deathplateau/DeathPlateau.kt`, `DeathPlateauInteractionListener.kt`, `DeathPlateauDoorDialogueFile.kt`, `DenulthDialogueFile.kt`, `TenzingDialogueFile.kt`, `DunstanDialogueFile.kt`, `SabaDialogueFile.kt`, `EohricDialogueFile.kt`, `HaroldDialogueFile.kt`, `DiceGameInterfaceListener.kt`, `IOUNoteDialogueFile.kt`, `SecretWayLocation.kt` | Varp 314 is 0/1/80. Requirement: none. Required items: Asgarnian Ale, 10 Bread, 10 Trout, Iron bar. Rewards: 1 Quest Point, 3,000 Attack XP, Steel claws, ability to make claws. Added metadata, `watch: varp 314`, final `stage: 80`, the Denulth certificate, IOU and secret-way steps. |
| Desert Treasure | Reviewed | `desert/quest/deserttreasure/DesertTreasure.kt`, `DesertTreasureListeners.kt`, `EblisDialogue.kt`, `EblisMirrorsDialogue.kt`, `DiamondOfBloodListeners.kt`, `DiamondOfSmokeListeners.kt`, `DiamondOfIceListeners.kt`, `DiamondOfShadowListeners.kt`, `AzzanadraDialogue.kt`, `PyramidArea.kt`, `MalakDialogue.kt`, `TrollChildDialogue.kt`, `DamisBehavior.kt`, `FareedBehavior.kt`, `DessousBehavior.kt` | Varbit 358 (varp 440) has 0/1/10/13/15. Requirements: 10 Slayer, 50 Firemaking, 50 Magic, 53 Thieving, and six quests. Required items include 12 Magic logs, 6 Steel bars, 6 Molten glass, bones, lockpick, spiked boots and chocolate cake. Enemies: Dessous, Fareed, Kamil, Damis. Rewards: 3 Quest Points, 20,000 Magic XP, Ancient Magicks. Added metadata and enemies; fixed the diamond turn-in to use the obelisks, added the warm key and final Azzanadra step, and kept `watch: varbit 358` with final `stage: 15`. |
| Elemental Workshop II | Reviewed | `elementalworkshop2/ElementalWorkshop2.kt`, `EW2Listeners.kt`, `EW2Cutscene.kt`, `BeatenBook.kt`, `EW2Session.kt`, `JunctionBoxInterface.kt`, `elementalworkshop/EWListeners.kt` | Varbit 2639 (server config, 0/1/11). Requirements: 20 Magic, 30 Smithing, Elemental Workshop I. Required items: Hammer, 2 Elemental metal. Rewards: 1 Quest Point, 7500 Smithing XP, 7500 Crafting XP, elemental mind equipment. Added metadata, split the book, scroll, key, hatch and machine steps, and changed the final step to `stage: 11`; kept `watch: varbit 2639`. |
| Family Crest | Reviewed | `familycrest/FamilyCrest.kt`, `DimintheisDialogue.kt`, `CalebDialogue.kt`, `AvanDialogue.kt`, `BootDialogue.kt`, `JohnathonDialogue.kt`, `JohnathonAntiPoisonInteraction.kt`, `ChronozonNPC.kt`, `CrestCombiningInteration.kt`, `PerfectJewelryHandler.kt`, `PerfectGoldSmeltingHandler.kt`, `WitchavenLeverInteraction.kt` | Varp 148 is 0/1/11. Requirements: 40 Crafting, 40 Smithing, 40 Mining, 59 Magic. Required items: Swordfish, Bass, Tuna, Salmon, Shrimp, Antipoison potion, Ruby, Ring mould, Necklace mould, Pickaxe. Enemy: Chronozon. Rewards: 1 Quest Point, Family gauntlets. Added metadata, `watch: varp 148`, final `stage: 11`, the perfect gold bar, Johnathon cure and crest-combining steps. |
| Fight Arena | Reviewed | `kandarin/fightarena/FightArena.kt`, `FightArenaListeners.kt`, `arena/dialogue/LadyServilDialogue.kt`, `ALazyGuardDialogue.kt`, `KhazardBarmanDialogue.kt`, `JeremyServilADialogue.kt`, `GeneralKhazardDialogue.kt`, `arena/npc/BouncerNPC.kt`, `OgreNPC.kt`, `ScorpionNPC.kt`, `GeneralNPC.kt` | Varp 17 is 0/1/14. Requirement: none. Required items: 5 Coins, Khali brew, Khazard armour, Khazard helmet, Khazard cell keys. Enemies: Khazard Ogre (63), Khazard Scorpion (44), Bouncer (137), General Khazard (112). Rewards: 2 Quest Points, 1,000 Coins, 12,175 Attack XP, 2,175 Thieving XP. Added metadata, enemy levels, `watch: varp 17`, final `stage: 14`, the 5-coin brew step and the armour tile fix. |
| The Fremennik Trials | Reviewed | `fremennik/quest/thefremenniktrials/FremennikTrials.kt`, `ManniDialogue.kt`, `OlafTheBard.kt`, `SigmundDialogue.kt`, `PeerTheSeerDialogue.kt`, `ChieftanBrundtDialogue.kt`, `TFTInteractionListeners.kt`, `SigiliTheHuntsman.kt`, `SwensenTheNavigator.kt`, `KoscheiNPC.kt`, `Draugen.kt`, `LonghallStageZone.kt` | Varp 347 is 0/1/10. Requirements: 40 Woodcutting, 40 Crafting, 25 Fletching; level 69 enemy and an unarmed fight. Required items: Knife; raw shark, manta ray or sea turtle offering. Enemies: The Draugen (69), Koschei the Deathless. Rewards: 3 Quest Points, 2,812.4 XP in ten skills. Added metadata, `watch: varp 347`, final `stage: 10`, and the Manni, Olaf and Peer details. |
| Waterfall Quest | Reviewed | `kandarin/waterfall/WaterfallQuest.kt`, `WaterfallListeners.kt`, `AlmeraDialogue.kt`, `HudonDialogueFile.kt`, `BaxtorianBook.kt`, `GolrieDialogue.kt` | Varp 65 is 0/1/2/3/10. Requirement: none. Required items: 2 Rope, 6 Water rune, 6 Air rune, 6 Earth rune. Enemy: Giant (level 84). Rewards: 1 Quest Point, 13,750 Attack XP, 13,750 Strength XP, 2 Diamonds, 2 Gold bars, 40 Mithril seeds. Added metadata, enemy, `watch: varp 65`, final `stage: 10`, the tomb, two-rope route, cave key and pillar puzzle steps. |
| Garden of Tranquility | Reviewed | `kandarin/ardougne/quest/gardenoftranquility/GardenOfTranquility.kt`, `GardenOfTranquilityListeners.kt`, `QueenEllamariaDialogue.kt`, `KingRoaldGardenDialogue.kt`, `GardenEndingCutscene.kt`, `GardenQuizDialogue.kt`, `WiseOldManDialogue.kt`, `ElstanDialogue.kt`, `LyraDialogue.kt`, `KragenDialogue.kt`, `AlainDialogue.kt`, `BernaldDialogue.kt`, `DantaeraDialogue.kt`, `BrotherAlthricDialogue.kt`, `StatueBehavior.kt` | Varbit 961 (varp 553) is 0/1/60. Requirements: 25 Farming, Creature of Fenkenstrain. Required items include Ring of Charos, Secateurs, Plant cure, Rune essence, Hammer, Chisel, Pestle and mortar, Fishing rod and seeds. Rewards: 2 Quest Points, 5,000 Farming XP, 1 Apple tree seed, 1 Acorn, 5 Guam seeds, Supercompost potion. Added metadata, `watch: varbit 961`, final `stage: 60`, and corrected the garden quiz, Bernald cure, White Tree, Brother Althric, trolley and orchid steps. |
| Gertrude's Cat | Reviewed | `varrock/quest/gertrude/GertrudesCat.java`, `FluffNPC.java`, `LumberKittenNPC.java`, `dialogue/GertrudeDialogue.kt`, `GertrudesCatDialogue.java`, `ShilopDialogue.java`, `WiloughDialogue.java`, `handlers/LumberYardCratePlugin.java`, `item/withnpc/GCItemOnCat.kt`, `item/withitem/SeasonedSardinePlugin.java`, `scenery/DoogleLeafInteraction.kt` | Varp 180 is 0/1/100. Requirement: none. Required items: Bucket of milk, Raw sardine, Doogle leaves. Rewards: 1 Quest Point, A kitten, 1,525 Cooking XP, chocolate cake, bowl of stew, ability to raise cats. Added metadata, `watch: varp 180`, final `stage: 100`, and the crate, doogle sardine and milk steps. |
| The Golem | Reviewed | `desert/quest/thegolem/TheGolemQuest.kt`, `TheGolemDialogue.kt`, `VarmensNotes.kt`, `data/configs/ground_spawns.json` | Varbit 346 (varp 437) is 0/1/5/10. Requirements: 20 Crafting, 25 Thieving. Required items: 4 Soft clay, Vial, Papyrus. Rewards: 1 Quest Point, 1,000 Crafting XP, 1,000 Thieving XP. Added metadata, `watch: varbit 346`, final `stage: 10`, and split the statuette door, strange implement and mushroom ink steps. |

## Sixth batch: ten quests, reviewed in step 949

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| The Grand Tree | Reviewed | `kandarin/quest/grandtree/TheGrandTree.kt`, `GrandTreeListeners.kt`, `KingNarnodeDialogue.kt`, `GloughDialogue.kt`, `CharlieDialogue.kt`, `HazelmereDialogue.kt`, `AnitaDialogue.kt`, `ForemanNPC.kt`, `CaptainErrdoDialogue.kt`, `BlackDemonNPC.kt` | Varp 150 is 0/1/160. Requirements: 25 Agility, defeat level 172 demon. Enemy: Black Demon (level 172). Rewards: 5 Quest Points, 7900 Agility XP, 18,400 Attack XP, 2150 Magic XP. Added metadata, `watch: varp 150`, final `stage: 160`, and the translation, prison, glider, password, chest and Daconia rock steps. |
| The Hand in the Sand | Reviewed | `kandarin/yanille/quest/thehandinthesand/quest/TheHandintheSand.kt`, `TheHandintheSandListeners.kt`, `HITSBettyDialogue.kt`, `SandyDialogue.kt`, `BertDialogue.kt`, `GuardCaptainDialogue.kt`, `ZavisticRarveDialogue.kt`, `SandpitCutscene.kt` | Varbit 1527 is 0/1/160. Requirements: 17 Thieving, 49 Crafting. Required items: Beer, Empty vial, Lantern lens, Redberries, White berries, Bucket of sand, 5 Earth runes. Rewards: 1 Quest Point, 1,000 Thieving XP, 9,000 Crafting XP, daily sand. Added metadata, `watch: varbit 1527`, final `stage: 160`, and corrected the Guard Captain beer, Sandy rota and Betty serum steps. |
| Haunted Mine | Reviewed | `morytania/quest/hauntedmine/HauntedMine.kt`, `HauntedMineListeners.kt`, `ZealotDialogue.kt` | Varp 382 is 0/1/11. Requirements: 15 Agility, 35 Crafting, Priest in Peril, level 95 enemy. Enemy: Treus Dayth (level 95). Rewards: 2 Quest Points, 22,000 Strength XP, Tarn's Lair access. Added metadata, `watch: varp 382`, final `stage: 11`; corrected the valve lift step and noted the Salve shard. |
| Hazeel Cult | Reviewed | `kandarin/ardougne/quest/hazeelcult/HazeelCult.kt`, `HazeelCultListeners.kt`, `ClivetDialogue.kt`, `CerilCarnilleanDialogue.kt`, `AlomoneDialogue.kt`, `WardrobeRevealDialogue.kt` | Varp 223 is 0/1/9. Requirement: none. Enemy: Alomone (Carnillean path). Rewards: 1 Quest Point, 2,000 Coins, 1,500 Thieving XP. Added metadata, `watch: varp 223`, final `stage: 9`, and the poison, Hazeel mark, valve and evidence steps. |
| Heroes' Quest | Reviewed | `burthorpe/quest/heroesquest/HeroesQuest.kt`, `HeroesQuestListener.kt`, `AchiettiesDialogue.kt`, `StravenDialogueFile.kt`, `KatrineDialogueFile.kt`, `AlfonseTheWaiterDialogue.kt`, `CharlieTheCookDialogue.kt`, `GerrantDialogue.kt`, `GarvDialogue.kt`, `GripDialogue.kt`, `GripBehavior.kt`, `TrobertDialogue.kt`, `GruborDialogue.kt` | Varp 188 is 0/1/15. Requirements: 55 Quest Points, Shield of Arrav, Lost City, Merlin's Crystal, Dragon Slayer, 25 Herblore, 50 Mining, 53 Fishing, 53 Cooking. Required items include Ice gloves, Harralander, fishing bait, black armour and lava eel. Enemy: Grip. Rewards: 1 Quest Point, Heroes' Guild access, 29,232 XP over twelve skills. Added metadata, `watch: varp 188`, final `stage: 15`; checked the passwords, disguise, key ring and candlestick steps. |
| Horror from the Deep | Reviewed | `fremennik/lighthouse/quest/horror/HorrorFromTheDeep.kt`, `handlers/HorrorFromTheDeepListeners.kt`, `handlers/DagannothMotherNPC.kt`, `JossikLighthouseDialogue.kt`, `handlers/StrangeWallDialogue.kt` | Varbit 34 is 0/1..5/10. Requirements: 35 Agility, level 13 Magic helpful, level 100 enemies. Required items include 2 Planks, 60 Steel nails, hammer, swamp tar, tinderbox, molten glass and runes. Enemies: Dagannoth and Dagannoth mother (level 100). Rewards: 2 Quest Points, 4662 Ranged, Magic and Strength XP. Kept `watch: varbit 34`, added final `stage: 10`, and fixed the casket and god book steps. |
| Jungle Potion | Reviewed | `karamja/quest/junglepotion/JunglePotion.kt`, `JunglePotionListeners.kt`, `TrufitusJPDialogue.kt` | Varp 175 is 0/1..11/12. Requirement: none. Required items: the five clean herbs. Rewards: 1 Quest Point, 775 Herblore XP. Added metadata, `watch: varp 175`, final `stage: 12`; kept the herb stage values. |
| Lost City | Reviewed | `misthalin/lumbridge/quest/lostcity/LostCity.kt`, `LostCityListeners.kt`, `ShamusDialogue.kt`, `ShamusTreeListener.kt`, `WarriorDialogue.kt`, `TreeSpiritNPC.kt` | Varp 147 is 0/1/6. Requirements: 31 Crafting, 36 Woodcutting, defeat a level 101 Tree Spirit without weapons. Required items: Axe, Knife. Enemy: Tree Spirit (level 101). Rewards: 3 Quest Points, Zanaris access. Added metadata, `watch: varp 147`, final `stage: 6`, and Entrana warnings. |
| Merlin's Crystal | Reviewed | `kandarin/seers/quest/merlinsquest/MerlinCrystal.java`, `MerlinCrystalPlugin.java`, `MerlinCrystalOptionPlugin.java`, `MerlinListeners.kt`, `KingArthurDialogue.java`, `SirGawainDialogue.java`, `SirLancelotDialogue.java`, `ArheinMCDialogue.kt`, `TheLadyOfTheLake.kt`, `ThrantaxDialogue.java`, `CandleMakerDialogue.java` | Varp 14 is 0/1/7. Requirement: defeat a level 37 enemy. Required items include Insect repellent, Bucket, Tinderbox, Bat bones and Excalibur. Enemies: Sir Mordred, Thrantax. Rewards: 6 Quest Points, Excalibur. Added metadata, `watch: varp 14`, final `stage: 7`; split the crystal smash and King Arthur finish steps. |
| Monk's Friend | Reviewed | `kandarin/ardougne/quest/monksfriend/MonksFriend.kt`, `BrotherOmadNPC.kt`, `BrotherCedricNPC.kt`, `MonasteryMonkNPC.kt` | Varp 30 is 0/1/80. Requirement: none. Required items: Child's blanket, Jug of water, Logs. Rewards: 1 Quest Point, 8 Law runes, 2000 Woodcutting XP. Added metadata, `watch: varp 30`, final `stage: 80`; step 3 now uses the journal line about Brother Cedric, and removed the enemy claim. |

## Seventh batch: ten quests, reviewed in step 949

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| Murder Mystery | Reviewed | `varrock/quest/murdermystery/MurderMystery.kt`, `MurderMysteryListeners.kt`, `GuardDialogue.kt` | Varp 192 is 0/1/2. Requirement: none. Recommended includes Pot of flour. Rewards: 3 Quest Points, 2,000 Coins, 1,406 Crafting XP. Added metadata, `watch: varp 192`, final `stage: 2`, crime-scene line. |
| Nature Spirit | Reviewed | `morytania/quest/naturespirit/NatureSpiritQuest.kt`, `NatureSpiritDialogue.kt`, `NSDrezelDialogue.kt`, `NSTarlockDialogue.kt`, `NSListeners.kt` | Varp 307 is 0/1/110. Requirements: The Restless Ghost, Priest in Peril; level 18 Crafting helps. Required items: Ghostspeak amulet, Silver sickle. Enemy: Ghast. Rewards: 2 Quest Points, 3,000 Crafting XP, 2,000 Hitpoints XP, 2,000 Defence XP. Added metadata, `watch: varp 307`, altar wording and a final step with `stage: 110`. |
| Observatory Quest | Reviewed | `kandarin/quest/observatoryquest/ObservatoryQuest.kt`, `ObservatoryProfessorDialogue.kt`, `ObservatoryAssistantDialogue.kt`, `ObservatoryQuestListeners.kt`, `ObservatoryCutscene.kt`, `GoblinDialogues.kt` | Varp 112 is 0/1/7, and the server uses stages 1 to 6 in progress. Requirement: level 10 Crafting to make the lens. Required items: 3 Planks, 1 Bronze bar, 1 Molten glass. Enemies: Goblin guard, Poison spider. Rewards: 2 Quest Points, 2,250 Crafting XP, constellation gift and Uncut sapphire. Added metadata, `watch: varp 112`; fixed the lens-mould steps, added stages 1 to 6 and final `stage: 7`, and added the dungeon and constellation steps. |
| Priest in Peril | Reviewed | `morytania/quest/priestinperil/PriestInPeril.java`, `PriestInPerilOptionPlugin.java`, `PriestInPerilUseListener.kt`, `DrezelDialogue.java`, `DrezelMonumentDialogue.java`, `DoorPerilDialogue.java`, `KingRoaldPIPDialogue.kt` | Varp 302 is 0/1/100. Requirement: defeat a level 30 enemy. Required items: 50 Rune essence, Bucket. Enemies: Temple guardian (level 30), Monk of Zamorak. Rewards: 1 Quest Point, 1,406 Prayer XP, Wolfbane dagger, route to Canifis. Added metadata, `watch: varp 302`; split the Drezel meeting and essence hand-in, added `count: 50 Rune essence` and final `stage: 100`. |
| Rag and Bone Man | Reviewed | `morytania/quest/ragandboneman/RagAndBoneMan.kt`, `RagAndBoneManListeners.kt`, `OddOldManDialogueFile.kt`, `BoneBoilerEnum.kt` | Varp 714 is 0/1/4. Requirement: none. Required items: 8 Jug of vinegar, Empty pot, Logs, Tinderbox. Enemies: Goblin, Bear, Big frog, Ram, Unicorn, Monkey, Giant rat, Giant bat. Rewards: 2 Quest Points, 500 Cooking XP, 500 Prayer XP. Added metadata, `watch: varp 714`, corrected the vinegar and boiler steps, final `stage: 4`. |
| Recruitment Drive | Reviewed | `kandarin/quest/recruitmentdrive/RecruitmentDrive.kt`, `RecruitmentDriveListeners.kt`, `SirAmikVarzeDialogueFile.kt`, `SirTiffyCashienDialogueFile.kt` | Varp 496 is 0/1/2. Requirements: Druidic Ritual, Black Knights' Fortress. Recommended: empty backpack, no equipment, no familiar. Rewards: 1 Quest Point, 1,000 Prayer, Herblore and Agility XP, Gaze of Saradomin, Initiate Helm. Added metadata, `watch: varp 496`, empty-inventory note, final `stage: 2`. |
| Roving Elves | Reviewed | `kandarin/quest/rovingelves/RovingElves.java`, `RovingElvesPlugin.java`, `ElunedDialogue.java`, `IslwynDialogue.java`, `MossGiantGuardianNPC.java` | Varp 402 is 0/1/6. Requirement: Waterfall Quest; defeat a level 84 moss giant unarmed. Required item: Spade. Enemy: Moss giant guardian (level 84). Rewards: 1 Quest Point, 10,000 Strength XP, crystal bow or crystal shield. Added metadata, `watch: varp 402`; corrected the final turn-in from Eluned to Islwyn and added final `stage: 6`. |
| Scorpion Catcher | Reviewed | `kandarin/quest/scorpioncatcher/ScorpionCatcher.kt`, `SCThormacDialogue.kt`, `SCSeerDialogue.kt`, `SCPeksaDialogue.kt`, `SCWallListener.kt` | Varp 76 is 0/1/6. Requirement: level 31 Prayer. Required item: Scorpion cage. Rewards: 1 Quest Point, 6,625 Strength XP. Added metadata, `watch: varp 76`; clarified the Seer locations and added final `stage: 6`. |
| Sea Slug | Reviewed | `kandarin/quest/seaslug/SeaSlug.kt`, `SeaSlugListeners.kt`, `CarolineDialogueFile.kt`, `HolgartDialogueFile.kt`, `HolgartIslandDialogueFile.kt`, `KennithDialogueFile.kt`, `KentDialogueFile.kt`, `BaileyDialogueFile.kt` | Varp 159 has stages 0 to 11 and 12 done. Requirement: level 30 Firemaking. Required items: Swamp tar, Pot of flour. Rewards: 1 Quest Point, 7,175 Fishing XP, Oyster pearls. Added metadata, `watch: varp 159`; split the torch, Kennith and crane step into stages 6 to 11, fixed final `stage: 12` and the raw paste wording. |
| Sheep Herder | Reviewed | `varrock/quest/sheepherder/SheepHerder.java`, `HalgriveDialogue.java`, `OrbonDialogue.java`, `ProdActionHandler.java`, `SheepPoisonHandler.java`, `IncineratorHandler.java`, `GateInteractionHandler.java` | Varp 60 is 0/1/3. Requirement: 100 Coins for the protective clothing. Required items: 100 Coins, Sheep feed. Rewards: 4 Quest Points, 3,100 Coins. Added metadata, `watch: varp 60`, the cattle-prod location and final `stage: 3`. |

## Eighth batch: ten quests, reviewed in step 949

| Quest | Status | Server source checked | Result |
|---|---|---|---|
| A Soul's Bane | Reviewed | `misthalin/quest/asoulsbane/ASoulsBane.java`, `SoulsBaneLaunaDialogue.kt`, `ASoulsBanePlugin.java`, `ASoulsBaneListeners.kt`, `data/Quests.kt` | Varp 709 is 0/1/1261. Requirement: none. Required item: Rope. Enemies: Anger, Fear and Confusion beasts, Tolna. Rewards: 1 Quest Point. Added metadata, rope wording, `watch: varp 709` and final `stage: 1261`. The server class is commented out, so the quest cannot start in this build. |
| Tears of Guthix | Reviewed | `kandarin/quest/tearsofguthix/TearsOfGuthix.kt`, `TearsOfGuthixListeners.kt`, `JunaDialogue.kt`, `TearsOfGuthixMinigame.kt` | Varbit 451 (varp 449) is 0/1/2. Requirements: 43 Quest Points, 49 Firemaking, 20 Crafting, 20 Mining. Required items: Sapphire lantern, Pickaxe, Chisel. Rewards: 1 Quest Point, 1,000 Crafting XP, cave access. Added metadata, kept `watch: varbit 451`, added stage 1 and final 2, and cleaned the lantern and Juna steps. |
| Temple of Ikov | Reviewed | `kandarin/quest/templeofikov/TempleOfIkov.kt`, `TempleOfIkovListeners.kt`, `LucienDialogue.kt`, `LucienEndingDialogue.kt`, `WineldaDialogue.kt`, `FireWarriorOfLesarkusDialogue.kt`, `GuardianOfArmadylDialogue.kt` | Varp 26 is 0/1/80. Requirements: 42 Thieving, 40 Ranged, defeat a level 84 enemy with Ranged. Required item: 20 Limpwurt root. Enemies: Fire Warrior of Lesarkus (84); Lucien on the Guardian path. Rewards: 1 Quest Point, 10,500 Ranged XP, 8,000 Fletching XP. Added metadata, `watch: varp 26`, final `stage: 80`; steps checked. |
| The Tourist Trap | Reviewed | `desert/quest/thetouristrap/TouristTrap.java`, `TouristTrapPlugin.java`, `IrenaDialogue.java`, `AlShabimDialogue.java`, `CaptainSiadDialogue.java`, `AnaDialogue.java`, `DesertGuardDialogue.java`, `MinecartDriverDialogue.java`, `MaleSlaveDialogue.java`, `MercenaryDialogue.java`, `MercenaryCaptainDialogue.java`, `BedabinNomadDialogue.java`, `MiningCampZone.java`, `RowdySlaveNPC.java` | Varp 197 is 0/1/30. Requirements: 10 Fletching, 20 Smithing. Required items: 5 Coins, 100 Coins, Desert shirt, Desert robe, Desert boots, Bronze bar, Hammer, 10 Feather. Enemy: Mercenary Captain. Rewards: 2 Quest Points, 4,650 XP in two chosen skills, ability to make darts, camp rocks access. Rewrote the guide as 13 steps and changed the wrong `watch: varp 907` and stages to varp 197 with final `stage: 30`. |
| Witch's House | Reviewed | `draynor/quest/witchshouse/WitchsHouse.java`, `WitchsHousePlugin.java`, `BoyDialoguePlugin.java`, `WitchesDiaryBook.kt`, `WitchsExperimentNPC.java`, `BallInteraction.java` | Varp 226 is 0/1/7. Requirement: defeat a level 53 Experiment. Required item: Cheese. Enemy: The Experiment (level 53). Rewards: 4 Quest Points, 6,325 Hitpoints XP. Added metadata, `watch: varp 226`, final `stage: 7`; clarified the shed key in the fountain. |
| Tree Gnome Village | Reviewed | `kandarin/quest/tree/TreeGnomeVillage.kt`, `TreeGnomeVillageListeners.kt`, `KingBolrenDialogue.kt`, `CommanderMontaiDialogue.kt`, `TrackerGnomeOne/Two/ThreeDialogue.kt`, `BallistaDialogue.kt`, `KhazardWarlordDialogue.kt`, `KhazardWarlordNPC.kt` | Varp 111 is 0/1/9. Requirement: none. Required item: 6 Logs. Enemies: Khazard commander, Khazard warlord. Rewards: 2 Quest Points, 11,450 Attack XP, Gnome Amulet of Protection. Added metadata, `watch: varp 111`, split the orb and warlord flow into 10 steps with final `stage: 9`, and added `count: 6 Logs` and journal lines. |
| Tribal Totem | Reviewed | `kandarin/ardougne/quest/tribaltotem/TribalTotemQuest.kt`, `TribalTotemListeners.kt`, `KangaiMauDialogue.kt`, `CrompertyDialogue.kt`, `RPDTEmployeeDialogue.kt`, `TTDoorCodeInterfaceListener.kt` | Varp 200 is 0/1/5. Requirement: 21 Thieving. Rewards: 1 Quest Point, 1,775 Thieving XP, 5 Swordfish. Added metadata, `watch: varp 200`, final `stage: 5`; steps checked. |
| Troll Stronghold | Reviewed | `fremennik/quest/trollstronghold/TrollStronghold.kt`, `TrollStrongholdListeners.kt`, `DenulthDialogueFile.kt`, `DunstanDialogueFile.kt`, `DadDialogue.kt`, `DadDialogueFile.kt`, `DadNpc.kt`, `TrollGeneralsNpc.kt`, `BerryAndTwigNpc.kt`, `burthorpe/dialogue/DenulthDialogue.kt`, `burthorpe/dialogue/DunstanDialogue.kt`, `trollheim/dialogue/TenzingDialogue.kt` | Varp 317 is 0/1/50. Requirements: Death Plateau, 15 Agility, defeat a level 113 troll, 30 Thieving helpful for cell keys. Required item: 12 Coins. Enemies: Dad (Troll Champion), Troll general. Rewards: 1 Quest Point, 2 Mysterious lamps (10,000 XP each). Added metadata, `watch: varp 317`, final `stage: 50`; steps checked. |
| All Fired Up | Reviewed | `kandarin/quest/allfiredup/AllFiredUp.kt`, `BlazeSharpeyeDialogue.kt`, `SquireFyreDialogue.kt`, `KingRoaldAFUDialogue.kt`, `minigame/allfiredup/AFUBeacon.kt`, `AFUBeaconHandler.kt` | Varbit 5133 (varp 1282) is 0/1/90. Requirements: 43 Firemaking, Priest in Peril. Required items: Tinderbox, 25 Logs of one type. Rewards: 1 Quest Point, 20,000 Coins, 5,500 Firemaking XP, beacon network access. Added metadata, fixed the beacon location wording, changed the five-log restore step, added final `stage: 90` and kept `watch: varbit 5133`. |
| While Guthix Sleeps | Reviewed | `quest/whileguthixsleeps/WhileGuthixSleeps.kt` | Varp 5491 is 0/1/900. Requirements: the listed skills, quests, 270 Quest Points, Warriors' Guild and Bork. Rewards: 5 Quest Points, Lump of dragon metal, 5,000 Coins, 4 x 100,000 XP from Idria, Movario's base access. Added metadata, `watch: varp 5491`, final `stage: 900`. The server class is not initialised in this build. |

Notes from the fifth to eighth batches:

* Many of these guides use a varbit watch (`varbit 487`, `varbit 358`, `varbit 2639`, `varbit 961`, `varbit 1527`, `varbit 34`, `varbit 451`, `varbit 346`, `varbit 5133`) because the server tracks the quest through a varbit in `QuestData.java`.
* The guides use the quest config values, the item counts and journal lines. Where the server keeps finer internal stages, the guide cannot name every step without Done.
* Demon Slayer keeps raw server-written values on cutscene steps and ends on varp 222 = 3. The Tourist Trap had a wrong `watch: varp 907`; it now watches varp 197 with final `stage: 30`.
* A Soul's Bane and While Guthix Sleeps are disabled or not initialised in this server build, so those two guides cannot be played from start to end here.
* Monk's Friend's blanket cave has no server listener found in this review; the guide keeps the journal step.
* The review removed duplicate metadata lines from Death Plateau, Family Crest and The Fremennik Trials.

## Rotation audit (step 950)

Five new agents audited the 50 guides from the fourth to eighth batches at the same
time. Each agent checked its 10 guides against the server source again and fixed
what it found. The audit changed 42 guides and found 8 clean. No clean guide was
edited for style.

* **Fourth batch.** Fixed Black Knights' Fortress (a normal cabbage, not a
  Draynor Manor cabbage), Demon Slayer (1-coin payment, Wally cutscene, Gypsy
  incantation), Dragon Slayer (`3 Plank`, `90 Steel nails`, Telekinetic Grab
  route, map assembly and Ned hand-in, journal line fixes), Pirate's Treasure
  (Zambo's rum, chest key), Prince Ali Rescue (item names `Wig`, `Paste`,
  `3 Beer`), Shield of Arrav (Straven mission and weapon store key), Vampire
  Slayer (Garlic is optional and comes from Morgan's house), Big Chompy Bird
  Hunting (`Feather`, `Ogre arrow`, bloated toad and ingredient steps), Zogre
  Flesh Eaters (fuller Sithik evidence and potion flow), and Creature of
  Fenkenstrain (marble, obsidian and star amulet path to the mausoleum, 50-coin
  brain, 3 canes and 3 bronze wires, `Ghostspeak amulet`). Doubt: the Zogre
  stage 6 to 7 ladder listener has no caller found in the server source.
* **Fifth batch.** Fixed Death Plateau (Harold talk and five stone balls),
  Desert Treasure (Ruantun silver pot, Malak location, troll child diamond,
  spiked boots, Magic above 50, missing required items), Elemental Workshop II
  (cog order, cart and press levers), Family Crest (Witchaven lever, perfect
  gold furnace, Johnathon talk order), Fight Arena (armour disguise wording),
  The Fremennik Trials (Manni keg process and extra items), Garden of
  Tranquility (`2 Compost` required), Gertrude's Cat (step order and kitten
  step), and The Golem (statuette merge, tail feather, Pestle and mortar
  required). Waterfall Quest was clean. Doubt: Fight Arena enemy levels were
  not rechecked from NPC data.
* **Sixth batch.** Fixed The Grand Tree (Glough location, Anita key), The Hand
  in the Sand (`Vial`, `Earth rune`), Heroes' Quest (Grubor door guard, ID
  papers, server item names), Horror from the Deep (Jossik and Dagannoth steps,
  casket wording), Jungle Potion (last herb hand-in finishes the quest), Lost
  City (branch cutting moved to the stage 21 step), Merlin's Crystal (`Bread`,
  Chaos altar, Thrantax bound by words, final journal line), and kept Haunted
  Mine, Hazeel Cult and Monk's Friend unchanged. Doubts: the Merlin beehive
  check may be inverted in this server build; Lost City journal says 36
  Woodcutting while one check uses 35.
* **Seventh batch.** Fixed Murder Mystery (suspect print on the unknown print),
  Nature Spirit (show fungus to Filliman, druid pouch) and Observatory Quest
  (lens mould wording). Priest in Peril, Rag and Bone Man, Recruitment Drive,
  Roving Elves, Scorpion Catcher, Sea Slug and Sheep Herder were clean.
* **Eighth batch.** Fixed Tears of Guthix (lit lantern, Tinderbox recommended),
  Temple of Ikov (take off Lucien's pendant, wear the Armadyl pendant), The
  Tourist Trap (gate key, desert clothes, big doors, winch split; kept varp
  197 with stages 0/1/30), Witch's House (Experiment in the garden shed, magnet
  from the cupboard, step order), Tree Gnome Village (chest alerts the
  commander), All Fired Up (Squire Fyre beacon, `45 Logs of one type`, stage
  splits), and While Guthix Sleeps (Idria gives 4 x 100,000 XP). A Soul's Bane,
  Tribal Totem and Troll Stronghold were clean.

`LiteUI.questHelperTest` now checks `3 Beer` for Prince Ali Rescue and
`Ghostspeak amulet` for Creature of Fenkenstrain, matching the server item
names found in this audit.

## Second rotation audit (step 951)

Five new agents audited the same five batches again at the same time, with the
batch assignment rotated from the first audit. Each agent checked the current
guides against the server source and fixed what the first audit missed. The
second audit changed 26 guides and found 24 clean.

* **Fourth batch (5 changed).** Fixed Demon Slayer (use the struck key phrases
  so the three stage-20 hints move one step at a time), Shield of Arrav
  (stage-70 journal phrase order), Vampire Slayer (stake and beer journal line
  order; steps 3-4 need Done), Prince Ali Rescue (ask Lady Keli about the key
  while carrying soft clay; no clay use-with handler), and Zogre Flesh Eaters
  (searching the stand wakes Slash Bash). Black Knights' Fortress, Dragon
  Slayer, Pirate's Treasure, Big Chompy Bird Hunting and Creature of
  Fenkenstrain were clean.
* **Fifth batch (6 changed).** Fixed Death Plateau (`Combination` item step),
  Desert Treasure (separate pyramid-entry step at stage 13; obelisk step uses
  the journal line), Family Crest (two perfect gold bars and `2 Ruby` for the
  ring and necklace), The Fremennik Trials (Manni accept step; Lalli stew and
  golden wool chain with pet rock, onion, potato and cabbage), Garden of
  Tranquility (`Seed dibber` required), and Gertrude's Cat (split doogle
  sardine and feeding steps; `count: 1 Kitten` on the crate step). Elemental
  Workshop II, Fight Arena, Waterfall Quest and The Golem were clean.
* **Sixth batch (6 changed).** Fixed The Hand in the Sand (talk to Mazion for
  the head, not search the sandpit), Haunted Mine (open the door with the key
  in the pack; add the Salve shard), Hazeel Cult (wardrobe arrest wording),
  Heroes' Quest (`Fishing rod`, `Vial of water`, `Clean harralander`; gang
  journal lines), Horror from the Deep (door is walked through; move Lighthouse
  key to the Gunnjorn step), and Merlin's Crystal (do the beehive/candle step
  before the Lady of the Lake; Candle Maker needs stage 50). The Grand Tree,
  Jungle Potion, Lost City and Monk's Friend were clean.
* **Seventh batch (4 changed).** Fixed Murder Mystery (one pot of flour and one
  flypaper per evidence item; refill at the kitchen barrel), Nature Spirit
  (show the fungus to Filliman before placing it; collect three bloomed items
  before filling the pouch), Observatory Quest (`3 Plank`; prod the sleeping
  guard), and clarified Rag and Bone Man (use one jug on one empty pot at a
  time). Priest in Peril, Recruitment Drive, Roving Elves, Scorpion Catcher,
  Sea Slug and Sheep Herder were clean.
* **Eighth batch (5 changed).** Fixed Tears of Guthix (`Tinderbox` required for
  the lit sapphire lantern), Tree Gnome Village (merge the ballista step into
  the tracker step; pick the x-coordinate from Tracker Gnome 3's riddle),
  Tribal Totem (Cromperty teleport order, `Totem` item and `count: 1 Totem`),
  Troll Stronghold (add Thieving 30 to the legacy `requirements:` line), and
  All Fired Up (`45 Logs`, plus a recommended line with the 20 + 20 + 5 split).
  A Soul's Bane, Temple of Ikov, The Tourist Trap, Witch's House and While
  Guthix Sleeps were clean.

Remaining doubts from the second audit: the Zogre stage 6 to 7 ladder listener
still has no caller found in the server source; Fight Arena enemy levels could
not be confirmed from the cache definitions; Monk's Friend cave access is still
not in the server source; and Heroes' Quest lava eel fishing locations were not
checked against spawn data.

## Third rotation audit (step 952)

Five new agents audited the five batches again at the same time, with the batch
assignment rotated again. Each agent checked the current guides against the
server source. The third audit changed 14 guides and found 36 clean.

* **Fourth batch (2 changed).** Fixed Big Chompy Bird Hunting (show the bloated
  toad to Rantz before placing it; wield the ogre bow to shoot) and Zogre Flesh
  Eaters (Grish gives the ogre gate key at stage 7, so open the stone door in
  step 8). Black Knights' Fortress, Demon Slayer, Dragon Slayer, Pirate's
  Treasure, Prince Ali Rescue, Shield of Arrav, Vampire Slayer and Creature of
  Fenkenstrain were clean. Doubt: the Zogre stage 6 to 7 ladder listener still
  has no caller found in the server source.
* **Fifth batch (2 changed).** Fixed Death Plateau (merge the Tenzing hand-in,
  secret-way check and Denulth return into one final step) and Waterfall Quest
  (merge the rope crossing into the tomb step and the urn step into the rune
  puzzle). Elemental Workshop II, Family Crest, Fight Arena, The Fremennik
  Trials, Garden of Tranquility, Gertrude's Cat and The Golem were clean.
* **Sixth batch (4 changed).** Fixed The Grand Tree (split Glough and Charlie
  steps; added the stage-45 journal line), Haunted Mine (corrected journal
  lines to the stages that set them), Hazeel Cult (shared stage-4 journal
  phrase for both paths) and Monk's Friend (use the struck stage-50 cart line
  and remove duplicate lines). The Hand in the Sand, Heroes' Quest, Horror from
  the Deep, Jungle Potion, Lost City and Merlin's Crystal were clean.
* **Seventh batch (4 changed).** Fixed Murder Mystery (talk to the Poison
  Salesman in Seers' Village before asking the suspects about poison), Nature
  Spirit (the pouch needs three bloomed items of the same kind), Priest in
  Peril (added the stage-18 journal line for gathering essence) and Sheep Herder
  (pick up the sheep bones before using them on the incinerator). Observatory
  Quest, Rag and Bone Man, Recruitment Drive, Roving Elves, Scorpion Catcher
  and Sea Slug were clean.
* **Eighth batch (2 changed).** Fixed Tribal Totem (climb the stairs after the
  trap; the door and chest are upstairs) and All Fired Up (remove the struck
  Squire Fyre phrase that skipped the five-log step). A Soul's Bane, Tears of
  Guthix, Temple of Ikov, The Tourist Trap, Witch's House, Tree Gnome Village,
  Troll Stronghold and While Guthix Sleeps were clean. All Fired Up step 5 to 6
  still needs **Done** because the stage-60 journal repeats stage-30 text.

## Fourth rotation audit (step 954)

Five new agents audited the five batches again at the same time, with the batch
assignment rotated again. Each agent checked the current guides against the
server source. The fourth audit changed 28 guides and found 22 clean. The main
agent then verified the claimed fixes against the server source and corrected
one new Horror from the Deep journal phrase (step 5 now matches the stage-3
lamp line, so it does not skip the lighting step).

* **Fourth batch (6 changed, audited by agent D).** Fixed Black Knights'
  Fortress (enter through the south door, not the east door), Demon Slayer (ask
  Traiborn for the key and agree to bring 25 bones before handing them over),
  Pirate's Treasure (`White apron` is a required item for Wydin's back room),
  Big Chompy Bird Hunting (moved the drop marker to the clearing at 2636,2966),
  Zogre Flesh Eaters (Zavistic says Sithik lodges at the guest house north of
  the guild), and Creature of Fenkenstrain (the torso, arms and legs graves are
  just north of the memorial). Dragon Slayer, Prince Ali Rescue, Shield of Arrav
  and Vampire Slayer were clean. The Zogre stage 6 to 7 ladder listener now has
  a caller found: `SpecialLadders.java` `YANNILE_HOUSE_UP`.
* **Fifth batch (6 changed, audited by agent B).** Fixed Desert Treasure
  (`6 Steel bar`), Family Crest (`Shrimps`), Elemental Workshop II (small cog on
  pin 1, medium on pin 2, large on pin 3), The Fremennik Trials (separate `Raw
  shark`, `Raw manta ray` and `Raw sea turtle` item names), Garden of
  Tranquility (`Ring of charos(a)`, red/pink/white rose seeds, `Rune shards`,
  normal `Plant cure`), and Gertrude's Cat (`Three little kittens` count, which
  fixes the crate step auto-advance). Death Plateau, Fight Arena, Waterfall
  Quest and The Golem were clean. Fight Arena enemy levels matched the 498 NPC
  dump (63, 44, 137 and 112).
* **Sixth batch (6 changed, audited by agent E).** Fixed Hazeel Cult (merged the
  duplicate flow into 5 steps so both paths reach the hideout and the ending),
  The Hand in the Sand (moved the Zavistic return and sandpit enchant into the
  Brimhaven step; step 8 now starts at Entrana and marks Mazion at 2815,3344),
  Horror from the Deep (`2 Plank`, Larrissa talk line, lamp line), Heroes' Quest
  (firebird feather with ice gloves, Taverley Dungeon lava eel spots, shared
  `another player` line for both gangs), The Grand Tree (foreman questions give
  the lumber order), and Merlin's Crystal (split the knight advice and Arhein
  steps, warn that the candle trade must happen before the Lady of the Lake,
  move the bat-bone marker to 2780,3515). Haunted Mine, Jungle Potion, Lost City
  and Monk's Friend were clean.
* **Seventh batch (4 changed, audited by agent A).** Fixed Sea Slug (stages 6 to
  10 were one action late; merged the torch and ladder step and set stages
  6/7/8/9/10 with final 12; 13 to 12 steps), Roving Elves (pick up the dropped
  consecration seed; step 4 uses the seed-in-inventory journal line),
  Recruitment Drive (dismiss any familiar before the test; statues wording),
  and Observatory Quest (clearer constellation reward wording). Murder Mystery,
  Nature Spirit, Priest in Peril, Rag and Bone Man, Scorpion Catcher and Sheep
  Herder were clean.
* **Eighth batch (6 changed, audited by agent C).** Fixed Temple of Ikov (Lucien
  gives the pendant only after accepting; markers moved to the boots spawn at
  2654,9767 and staff spawn at 2638,9906; 0 kg bridge rule), The Tourist Trap
  (bookcase, Captain Siad's table gives a cell door key, Bedabin guard opens the
  anvil tent, Ana in a barrel on the winch bucket, wooden cart), Tree Gnome
  Village (two Khazard commanders), Tribal Totem (open the code door before the
  stairs trap), Troll Stronghold (step 4 marker at the stronghold entrance
  2838,3689), and All Fired Up (stage-70 journal line lets step 6 advance
  without Done). A Soul's Bane, Tears of Guthix, Witch's House and While Guthix
  Sleeps were clean.

## Fifth rotation audit (step 955)

Five new agents (F to J) audited all 65 guides again in rotated batches of 13.
They changed 33 guides and found 32 clean. The main agent then checked every
claimed change against the server journal and listeners and corrected eight
guides where the new signal could still skip or stick a step.

* **Agent F (4 changed).** Cook's Assistant (`count` on the empty pot, bucket and
egg), Sheep Shearer (`count: 1 Shears`), Pirate's Treasure (step 3 uses the
rum-in-inventory journal line), Shield of Arrav (`Half certificate` count). The
main agent removed Cook's Assistant's three parallel ingredient journal lines
(they jump to the egg step as soon as the journal opens) and moved the Shield
of Arrav curator sentence and count into step 6 so the final certificate step is
reachable. The Heroes' Quest candlestick count was checked and kept on step 5:
the chest gives two candlesticks.
* **Agent G (10 changed).** Romeo & Juliet (cadava journal lines for steps 5-7),
Ernest the Chicken (Professor Oddenstein name, coords and part counts; 7 to 6
steps), The Knight's Sword (Squire line, coords, `2 Iron bar`), Desert Treasure
(`npc: Archaeologist`), Family Crest (`npc: Man` at 3290,3290 and Gem trader at
3288,3212), Garden of Tranquility (Ellamaria coords and name, Ring of charos(a)
count, gardener `until` varbits 967=4, 968=3, 971=3, 988=3, 972=1, 976=2,
required seeds and tools, planting flow), The Fremennik Trials (Brundt the
Chieftain name/coords; main agent moved Peer the Seer's step to his spawn
2634,3667), Temple of Ikov (merged to 4 steps; the finish text now sits on the
side-choice step), The Tourist Trap (`Metal key` count on step 2), All Fired Up
(step 5 wording).
* **Agent H (6 changed).** Fishing Contest (garlic, spade and red-vine-worm steps;
main agent merged the pass/garlic and Bonzo trophy steps to 5 steps so the counts
and trophy journal line advance without dead steps), Plague City (`4 Bucket of
water`, `A small key`, step 3 wording; main agent restored the step 4 dug-tunnel
journal line), The Dig Site (split the dig shaft and explosive steps), Heroes'
Quest, The Hand in the Sand (Sandy's rota count, sand pickpocket moved to step
6), Merlin's Crystal (`Lit black candle` item names).
* **Agent I (8 changed).** Prince Ali Rescue (8 to 7 steps, new stage-30 line),
Fight Arena (9 steps realigned to the journal stages), Vampire Slayer (`count: 1
Garlic`), Elemental Workshop II (`count: 1 Elemental mind bar`), Waterfall Quest
(main agent moved the ropes into the final step and used the urn count on the
tomb step because the tomb and home share one journal area flag), Haunted Mine
(`Crystal-mine key` count and step 3 wording), Hazeel Cult (`Hazeel scroll` item
name), Lost City (chop the Dramen tree to wake the Tree Spirit).
* **Agent J (5 changed).** Nature Spirit (`Silver sickle(b)`, `Druid pouch`),
Scorpion Catcher (split Peksa into talk and catch steps, Peksa coords, 8 steps),
Witch's House (door key, gloves, shed key and ball counts), Tears of Guthix
(main agent merged the chasm crossing and magic stone mining steps to 4 steps so
the magic stone and stone bowl counts chain), Observatory Quest (`npc:
Observatory professor`).

Remaining doubts: Family Crest still uses generic `Antipoison potion` and
`Pickaxe`; The Fremennik Trials offering line is prose; The Golem ground spawn
for the strange implement (2713,4913) does not match the portal destination
(3552,4948); Waterfall Quest's server listeners do not consume the ropes; All
Fired Up `required-item: 45 Logs` is normal logs only; Tourist Trap's guard
pineapple hand-in path is unreachable because Al Shabim sets stage 60; Temple of
Ikov ice arrows come from one random chest among six; Lost City still has 36
Woodcutting in the journal and 35 in one server check; Monk's Friend blanket
cave has no entrance handler found; Horror from the Deep keeps generic `A sword`
and `An arrow` items.

## Tracked quests (65)

Status meanings: Reviewed = checked against the server source; Pending = the
existing guide has not yet had the full line-by-line review.

| Quest | Status | Notes |
|---|---|---|
| Black Knights' Fortress | Reviewed | Fourth batch. |
| Cook's Assistant | Reviewed | First batch. |
| Demon Slayer | Reviewed | Fourth batch. |
| Doric's Quest | Reviewed | First batch. |
| Dragon Slayer | Reviewed | Fourth batch. |
| Ernest the Chicken | Reviewed | Second batch. |
| Imp Catcher | Reviewed | Second batch. |
| The Knight's Sword | Reviewed | Second batch. |
| Pirate's Treasure | Reviewed | Fourth batch. |
| Prince Ali Rescue | Reviewed | Fourth batch. |
| The Restless Ghost | Reviewed | First batch. |
| Romeo & Juliet | Reviewed | Second batch. |
| Rune Mysteries | Reviewed | Second batch. |
| Sheep Shearer | Reviewed | First batch. |
| Shield of Arrav | Reviewed | Fourth batch. |
| Vampire Slayer | Reviewed | Fourth batch. |
| Witch's Potion | Reviewed | First batch. |
| Big Chompy Bird Hunting | Reviewed | Fourth batch. |
| Clock Tower | Reviewed | Third batch. |
| Zogre Flesh Eaters | Reviewed | Fourth batch. |
| Creature of Fenkenstrain | Reviewed | Fourth batch. |
| Death Plateau | Reviewed | Fifth batch. |
| Desert Treasure | Reviewed | Fifth batch. |
| The Dig Site | Reviewed | Third batch. |
| Druidic Ritual | Reviewed | Third batch. |
| Elemental Workshop II | Reviewed | Fifth batch. |
| Family Crest | Reviewed | Fifth batch. |
| Fight Arena | Reviewed | Fifth batch. |
| Fishing Contest | Reviewed | Third batch. |
| The Fremennik Trials | Reviewed | Fifth batch. |
| Waterfall Quest | Reviewed | Fifth batch. |
| Garden of Tranquility | Reviewed | Fifth batch. |
| Gertrude's Cat | Reviewed | Fifth batch. |
| The Golem | Reviewed | Fifth batch. |
| The Grand Tree | Reviewed | Sixth batch. |
| The Hand in the Sand | Reviewed | Sixth batch. |
| Haunted Mine | Reviewed | Sixth batch. |
| Hazeel Cult | Reviewed | Sixth batch. |
| Heroes' Quest | Reviewed | Sixth batch. |
| Horror from the Deep | Reviewed | Sixth batch. |
| Jungle Potion | Reviewed | Sixth batch. |
| Lost City | Reviewed | Sixth batch. |
| Merlin's Crystal | Reviewed | Sixth batch. |
| Monk's Friend | Reviewed | Sixth batch. |
| Murder Mystery | Reviewed | Seventh batch. |
| Nature Spirit | Reviewed | Seventh batch. |
| Observatory Quest | Reviewed | Seventh batch. |
| Plague City | Reviewed | Third batch. |
| Priest in Peril | Reviewed | Seventh batch. |
| Rag and Bone Man | Reviewed | Seventh batch. |
| Recruitment Drive | Reviewed | Seventh batch. |
| Roving Elves | Reviewed | Seventh batch. |
| Scorpion Catcher | Reviewed | Seventh batch. |
| Sea Slug | Reviewed | Seventh batch. |
| Sheep Herder | Reviewed | Seventh batch. |
| A Soul's Bane | Reviewed | Eighth batch. |
| Tears of Guthix | Reviewed | Eighth batch. |
| Temple of Ikov | Reviewed | Eighth batch. |
| The Tourist Trap | Reviewed | Eighth batch. |
| Witch's House | Reviewed | Eighth batch. |
| Tree Gnome Village | Reviewed | Eighth batch. |
| Tribal Totem | Reviewed | Eighth batch. |
| Troll Stronghold | Reviewed | Eighth batch. |
| All Fired Up | Reviewed | Eighth batch. |
| While Guthix Sleeps | Reviewed | Eighth batch. |

## Untracked quests (84)

These quests are listed in `QuestData.ALL_NAMES` but have no progress config in
this server build, so `QuestData.QUESTS` does not track them and no guide is
loaded for them. They need a progress config or a separate decision before a
guide can be reviewed.

| Quest | Status | Notes |
|---|---|---|
| Myths of the White Lands | Not tracked | No guide; no progress varp. |
| Goblin Diplomacy | Not tracked | Draft guide file exists from step 942; not in `index.txt` or `QuestData.QUESTS`. |
| Animal Magnetism | Not tracked | No guide; no progress varp. |
| Between a Rock... | Not tracked | No guide; no progress varp. |
| Biohazard | Not tracked | No guide; no progress varp. |
| Cabin Fever | Not tracked | No guide; no progress varp. |
| Contact! | Not tracked | No guide; no progress varp. |
| Darkness of Hallowvale | Not tracked | No guide; no progress varp. |
| Death to the Dorgeshuun | Not tracked | No guide; no progress varp. |
| Devious Minds | Not tracked | No guide; no progress varp. |
| Dwarf Cannon | Not tracked | No guide; no progress varp. |
| Eadgar's Ruse | Not tracked | No guide; no progress varp. |
| Eagles' Peak | Not tracked | No guide; no progress varp. |
| Elemental Workshop I | Not tracked | No guide; no progress varp. |
| Enakhra's Lament | Not tracked | No guide; no progress varp. |
| Enlightened Journey | Not tracked | No guide; no progress varp. |
| The Eyes of Glouphrie | Not tracked | No guide; no progress varp. |
| Fairytale I - Growing Pains | Not tracked | No guide; no progress varp. |
| Fairytale II - Cure a Queen | Not tracked | No guide; no progress varp. |
| The Feud | Not tracked | No guide; no progress varp. |
| Forgettable Tale... | Not tracked | No guide; no progress varp. |
| Ghosts Ahoy | Not tracked | No guide; no progress varp. |
| The Giant Dwarf | Not tracked | No guide; no progress varp. |
| Holy Grail | Not tracked | No guide; no progress varp. |
| Icthlarin's Little Helper | Not tracked | No guide; no progress varp. |
| In Aid of the Myreque | Not tracked | No guide; no progress varp. |
| In Search of the Myreque | Not tracked | No guide; no progress varp. |
| Legend's Quest | Not tracked | No guide; no progress varp. |
| The Lost Tribe | Not tracked | No guide; no progress varp. |
| Lunar Diplomacy | Not tracked | No guide; no progress varp. |
| Making History | Not tracked | No guide; no progress varp. |
| Monkey Madness | Not tracked | No guide; no progress varp. |
| Mountain Daughter | Not tracked | No guide; no progress varp. |
| Mourning's End Part I | Not tracked | No guide; no progress varp. |
| Mourning's End Part II | Not tracked | No guide; no progress varp. |
| My Arm's Big Adventure | Not tracked | No guide; no progress varp. |
| One Small Favour | Not tracked | No guide; no progress varp. |
| Ratcatchers | Not tracked | No guide; no progress varp. |
| Recipe for Disaster | Not tracked | No guide; no progress varp. |
| Regicide | Not tracked | No guide; no progress varp. |
| Royal Trouble | Not tracked | No guide; no progress varp. |
| Rum Deal | Not tracked | No guide; no progress varp. |
| The Slug Menace | Not tracked | No guide; no progress varp. |
| Shades of Mort'ton | Not tracked | No guide; no progress varp. |
| Shadow of the Storm | Not tracked | No guide; no progress varp. |
| Shilo Village | Not tracked | No guide; no progress varp. |
| Spirits of the Elid | Not tracked | No guide; no progress varp. |
| Swan Song | Not tracked | No guide; no progress varp. |
| Tai Bwo Wannai Trio | Not tracked | No guide; no progress varp. |
| A Tail of Two Cats | Not tracked | No guide; no progress varp. |
| Throne of Miscellania | Not tracked | No guide; no progress varp. |
| Troll Romance | Not tracked | No guide; no progress varp. |
| Underground Pass | Not tracked | No guide; no progress varp. |
| Wanted! | Not tracked | No guide; no progress varp. |
| Watchtower | Not tracked | No guide; no progress varp. |
| Cold War | Not tracked | No guide; no progress varp. |
| The Fremennik Isles | Not tracked | No guide; no progress varp. |
| Tower of Life | Not tracked | No guide; no progress varp. |
| The Great Brain Robbery | Not tracked | No guide; no progress varp. |
| What Lies Below | Not tracked | No guide; no progress varp. |
| Olaf's Quest | Not tracked | No guide; no progress varp. |
| Another Slice of H.A.M | Not tracked | No guide; no progress varp. |
| Dream Mentor | Not tracked | No guide; no progress varp. |
| Grim Tales | Not tracked | No guide; no progress varp. |
| King's Ransom | Not tracked | No guide; no progress varp. |
| The Path of Glouphrie | Not tracked | No guide; no progress varp. |
| Back to my Roots | Not tracked | No guide; no progress varp. |
| Land of the Goblins | Not tracked | No guide; no progress varp. |
| Dealing with Scabaras | Not tracked | No guide; no progress varp. |
| Wolf Whistle | Not tracked | No guide; no progress varp. |
| As a First Resort... | Not tracked | No guide; no progress varp. |
| Catapult Construction | Not tracked | No guide; no progress varp. |
| Kennith's Concerns | Not tracked | No guide; no progress varp. |
| Legacy of Seergaze | Not tracked | No guide; no progress varp. |
| Perils of Ice Mountain | Not tracked | No guide; no progress varp. |
| TokTz-Ket-Dill | Not tracked | No guide; no progress varp. |
| Smoking Kills | Not tracked | No guide; no progress varp. |
| Rocking Out | Not tracked | No guide; no progress varp. |
| Spirit of Summer | Not tracked | No guide; no progress varp. |
| Meeting History | Not tracked | No guide; no progress varp. |
| Summer's End | Not tracked | No guide; no progress varp. |
| Defender of Varrock | Not tracked | No guide; no progress varp. |
| Swept Away | Not tracked | No guide; no progress varp. |
| In Pyre Need | Not tracked | No guide; no progress varp. |

## Focused flow-signal pass (step 957)

After five fact rotations, one focused pass checked only the step-advance chain of
all 65 guides: whether each `stage:`, `line:`, `count:` and `until:` signal fires at
the right moment, and whether a step can stick or skip. Five agents checked 13
guides each against the server journal and stage setters; the main agent verified
every report against the source before editing.

Flow bugs fixed (21 guides):

* **Parallel to-do lines that jumped ahead:** Sheep Shearer step 3 line matched from
  quest start (removed); Heroes' Quest steps 2-4 used the parallel item lines (now
  `count: 1 Fire feather`, `count: 1 Lava eel`, and no line on step 4); Horror from
  the Deep steps 2-3 were parallel bridge and key tasks (merged; the next step's
  "I should talk to Larrissa" line still advances it).
* **Unreachable last/next step:** Vampire Slayer steps 4-5 merged (stage 3 is the
  complete value); Big Chompy steps 7-8 merged (stage 65 is complete); Witch's Potion
  steps 2-3 merged (the "brought her an onion" line only exists struck after giving
  the ingredients); Desert Treasure steps 8-9 merged (varbit 13 to complete 15, no
  14); Observatory steps 7-8 merged; Nature Spirit steps 8-9 merged; Doric's Quest
  split into 6 clay, 4 copper ore and 2 iron ore counted steps plus the hand-in
  step (the old step 3 only existed at completion); Priest in Peril's last-step
  count of 50 rune essence removed because a last-step count marks the guide done
  before the essence is given to Drezel.
* **Wrong timing or stale line:** Clock Tower steps 3-5 now use the struck "I placed
  the ... cog on it's spindle" lines; Elemental Workshop II step 6 early line
  removed (stage 6 fires when the bar is clamped on the cart); Creature of
  Fenkenstrain step 6 line changed to the stage-5 "Fenkenstrain wants to talk to
  me"; Death Plateau lines moved to the following steps; Desert Treasure steps 3-6
  now use the struck diamond-completion lines instead of the parallel in-progress
  lines; The Hand in the Sand steps 2 and 5 use the struck Guard Captain and
  Zavistic scroll lines so the guide does not lag between stages; All Fired Up
  steps 3 and 5 use phrases that exist across the right beacon stages; The Tourist
  Trap step 3/4, 6/7 and 9/10 wording moved the next action into the earlier step
  so the journal line fires at the right moment; Tree Gnome Village step 3 count
  of 6 logs removed (it fired before giving the logs; the stage-25 struck line
  advances instead); Sheep Herder step 3 gained `count: 1 Cattleprod`; Witch's
  House step 2 now ends at the door key and step 3 starts with unlocking and
  entering the house.

The remaining notes from this pass were fixed in step 958 (see below). All other
checked guides were clean.

Checked: `python3 tools/check_guide_lines.py` exit 0 (`339 phrases in 64 guides,
all found in the server's text`); Gradle `:client:jar :shell:jar
:shell:stageAppImageRuntime --offline -q` exit 0; `--quest-helper-test` exit 0
(`review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true`,
`guides=65 tracked=65 steps=465 marked=274 staged=65 lined=64 auto=varp197`,
`phrases=353 land on their own step`). Live playtest of the changed guides in a
client window was not run.

## Remaining flow notes fixed (step 958)

Six guides with notes from step 957 were checked against the server source and
rewritten to advance only on signals that persist across stages:

* **The Golem:** steps 3-5 merged into one step. The letter and statuette journal
  lines appear from inventory contents, so they could jump ahead when the letter
  or statuette was obtained out of order. The merged step opens with talking to
  the repaired golem, and it advances on varbit 346 value 5 (door open) to the
  portal step (also the struck "golem wants me to open a portal" line at server
  stage 4).
* **Zogre Flesh Eaters:** step 2 now ends at persuading the guard, because the
  "find a way into the ceremonial dance area" line turns struck when the guard
  smashes the barricade (server stage 2). Climbing over the barricade, going
  into the tomb and the skeleton items are now in step 3.
* **Fishing Contest:** the garlic count ends step 2 at the garlic pickup and
  step 3 starts with using the garlic on the pipe; the server has no value for
  the pipe, so the next action moved into the step that becomes current at the
  pickup.
* **Observatory Quest:** the plank count and the plank, bronze-bar and
  molten-glass journal lines were removed from steps 2-4. The journal strikes
  each of those lines while the item is in the bag, before the hand-in. Those
  steps now advance only on varp 112 (server stages 1-6, 7 on completion).
* **Roving Elves:** step 3 gained `count: 1 Consecration seed` so the old seed
  pickup advances to Eluned without depending on the stage-15 inventory journal
  branch.
* **The Hand in the Sand:** steps 3-8 now advance on persistent struck lines
  tied to server stages: Bert's rota (20), Sandy's rota (25), Zavistic's orb
  (35), Sandy distracted (45/50) and the sandpit enchanted (65). The Sandy's
  rota count and the stage-window lines were removed. Step 6 now ends with
  distracting Sandy and step 7 starts with pouring the serum, so the serum step
  is never skipped when the journal is read late.

Checked: `python3 tools/check_guide_lines.py` exit 0 (`334 phrases in 64 guides,
all found in the server's text`); Gradle `:client:jar :shell:jar
:shell:stageAppImageRuntime --offline -q` exit 0; `--quest-helper-test` exit 0
(`review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true`,
`guides=65 tracked=65 steps=463 marked=272 staged=65 lined=64 auto=varp197`,
`phrases=348 land on their own step`). Live playtest of the changed guides in a
client window was not run.

## Sixth rotation audit (step 959)

Five new agents audited all 65 guides again in rotated batches of 13. They
changed 6 guides and found 59 clean. The main agent checked every claimed fix
against the server source and adjusted the Black Knights' Fortress route wording.

* **Fishing Contest:** step 2's `at:` marker moved from the pipe tile
  (2638,3446,0) to the garlic spawn (2714,3478,0, `ground_spawns.json` item
  1550), since step 2 now ends at the garlic pickup and step 3 uses the pipe.
* **Heroes' Quest:** step 6 gained `count: 1 Thieves' armband` and the item.
  Straven and Katrine give item 1579 when the candlestick is handed over
  (`StravenDialogueFile.kt`, `KatrineDialogueFile.kt`); the journal's
  candlestick line is hidden while the armband is in the bag
  (`HeroesQuest.kt`), so the count advances the step when the armband arrives.
* **Plague City:** step 4 line is now `i've managed to clear the way into west
  ardougne` (to-do at stage 6, struck at 7; `PlagueCity.kt`), because the old
  dug-tunnel line turns struck at stage 6 before the rope and pipe. Step 6 now
  starts at the plague house mourner (stage 12, `MournerKidnapDialogue.kt`);
  the Clerk hides the topics above stage 11 (`ClerkDialogue.kt`). Step 7 line
  is now `bravek might give me clearance if i make his hangover cure` (to-do at
  stage 15, struck at 16; `BravekDialogue.kt` sets 15 for the cure and 16 for
  the warrant).
* **Merlin's Crystal:** step 4 text now says to use the insect repellent on
  the beehive before filling the bucket (`MerlinCrystalPlugin.java`), and the
  candle trade warning now notes that the wax exchange is stage 50 while the
  candle shop opens after stage 60 (`CandleMakerDialogue.java`). Doubt: the
  beehive checks in this server build test `cleared-beehives` twice without a
  negation, so the intended repellent step cannot clear the hive; the candle
  can still be bought after stage 60.
* **Black Knights' Fortress:** step 6 text now gives the real route: east door
  to the dining room, insist to the guard ("I don't care. I'm going in
  anyway." opens door 2338; `FortressGuardDialogue.java`), north ladder
  (17148), push wall 2341, use the cabbage on the Hole 2336
  (`BKCabbagePlugin.java`). There is no witch's room or cabbage-on-potion.
* **Ernest the Chicken:** steps 3-5 text and the recommended line corrected to
  the spawn and handler data: oil can at 3092,9755,0 in the basement via the
  bookcase lever; pressure gauge from the fountain only after poisoned fish
  food (item 274, made from fish food 272 and poison 273) is used on Fountain
  153 (`FishfoodPlugin.java`, `PoisonFountainListener.kt`,
  `ManorFountainDialogue.java`); rubber tube at 3111,3367,0 behind door 131,
  opened with the key 275 from the compost heap 152 (`DraynorManorPlugin.java`).

Checked: `python3 tools/check_guide_lines.py` exit 0 (`334 phrases in 64 guides,
all found in the server's text`); Gradle `:client:jar :shell:jar
:shell:stageAppImageRuntime --offline -q` exit 0; `--quest-helper-test` exit 0
(`review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true`,
`guides=65 tracked=65 steps=463 marked=272 staged=65 lined=64 auto=varp197`,
`phrases=348 land on their own step`). Live playtest of the changed guides in a
client window was not run.

## Seventh rotation audit (step 960)

Five new agents audited all 65 guides again in rotated batches of 13. They
changed 5 guides and found 60 clean. The main agent checked every claimed fix
against the server source.

* **The Hand in the Sand:** step 7 `items:` gained `Bucket of sand, Earth rune`
  (Zavistic asks for 1 bucket of sand and 5 earth runes at stage 60,
  `ZavisticRarveDialogue.kt`), and step 8 `items:` now lists only `Wizard's
  head`, because the sand and runes are removed at the stage 60 to 65 hand-in.
  Mazion gives the head at stage 70 to 75 (`MazionDialogue.kt`).
* **Jungle Potion:** removed the unreachable `stage: 3/5/7/9` values from
  steps 3-6 and fixed the header. `Quest.getConfig` (`Quest.java`) writes only
  0, 1 or 12 to varp 175 from `Quest(..., 175, 0, 1, 12)`; the server's
  internal stages 1-11 never reach the client. The journal lines already move
  each step.
* **Nature Spirit:** the stage-70 blessed-sickle journal has no to-do line
  until stage 75, when the Nature Spirit gives the druid pouch
  (`NatureSpiritDialogue.kt`). Step 7 now includes talking to the Nature
  Spirit for the pouch and has `count: 1 Druid pouch`; step 8 starts at casting
  bloom and killing ghasts.
* **Sheep Herder:** old steps 2 and 3 merged into one step (7 to 6 steps).
  Varp 60 stays at 1, and the only journal line about the clothing appears
  struck once the gear is owned; the to-do line at stage 1 is "Councillor
  Halgrive said I should speak to Doctor Orbon" (`SheepHerder.java`). Orbon
  sells the suit for 100 coins without changing the stage
  (`OrbonDialogue.java`) and the cattle prod is item 278. The merged step has
  `count: 1 Cattleprod` to advance to herding.
* **Temple of Ikov:** step 3 line changed to `killed it using arrows made of ice
  and my trusty bow`, which the journal shows struck from stage 4
  (`TempleOfIkov.kt`), so the guide leaves step 3 when the Fire Warrior dies
  instead of waiting for Winelda. This resolves the lag doubt from step 959.
  The Tourist Trap "table" wording was also confirmed against the object dump
  (object 18902 is `Table`).

Resolved doubts: Haunted Mine writes varbit 382 values 1/3/4/6/7/8/11
(`HauntedMine.kt`), and the guide only uses `stage:` 0/1/11 with journal
phrases in between, so there is no clash. Temple of Ikov lag is fixed above.

Checked: `python3 tools/check_guide_lines.py` exit 0 (`334 phrases in 64 guides,
all found in the server's text`); Gradle `:client:jar :shell:jar
:shell:stageAppImageRuntime --offline -q` exit 0; `--quest-helper-test` exit 0
(`review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true`,
`guides=65 tracked=65 steps=462 marked=271 staged=65 lined=64 auto=varp197`,
`phrases=348 land on their own step`). Live playtest of the changed guides in a
client window was not run.

## Eighth rotation audit (step 961)

Five new agents audited all 65 guides again in rotated batches of 13 or 14.
They changed 11 guides; the rest were clean. The main agent checked every
claimed fix against the server source and rejected two wrong claims.

* **Gertrude's Cat:** step 2 now tells the player to pay Shilop and Wilough
  100 coins, with `required-item: 100 Coins` and `items: 100 Coins`. Shilop
  and Wilough only set stage 20 after taking the coins
  (`ShilopDialogue.java:194-207`, `WiloughDialogue.java:199-201`), and only
  then name the lumber mill.
* **Jungle Potion:** restored `stage: 3/5/7/9` on steps 3-6 and the header.
  `JunglePotion.kt:147-155` overrides `updateVarps` and writes the internal
  stage to varp 175, and `QuestRepository.syncronizeTab` calls `updateVarps`
  after `getConfig`. The step-960 removal was wrong because it read
  `Quest.getConfig` alone; the journal lines still name each step.
* **Merlin's Crystal:** step 4 now says to click Take-from on the beehive
  while carrying insect repellent and an empty bucket. The use-with handler
  is inverted (`MerlinCrystalPlugin.java:512-519`), but object 68 has
  Take-from and Take-honey options (`498_object_dump.txt:69`) and
  `BeehivePlugin.java` gives bucket of wax item 30 from Take-from when the
  player has insect repellent and a bucket. The wax trade at stage 50
  (`CandleMakerDialogue.java:185-201`) and black candles in shop 56 after
  stage 60 (`Shops.kt:162-167`) work as before. The agent's claim that step 4
  is impossible was rejected.
* **Sea Slug:** step 2 `at:` changed from 2721,3304,0 (boat landing) to
  2716,3303,0, Holgart's spawn (`npc_spawns.json:2079-2080`).
* **The Dig Site:** `required-item: 2 Rope`, step 8 items `2 Rope, Chest
  key`, and step 8 now says to rope the west winch for Doug Deeping, climb
  back up, rope the north-east winch and search the brick wall. Each winch
  removes its own rope and sets its own attribute
  (`TheDigSiteListeners.kt:486-604`). Doug Deeping spawns at 3351,9820 and
  3351,9756 beside the west winch landing (3352,9818 / 3352,9753), and the
  arcenia roots are around the north-east landing 3369,9827 / 3369,9763
  (`ground_spawns.json:231-232`).
* **The Fremennik Trials:** step 2 names the Poison Salesman's pub in Seers'
  Village (npc 820 at 2697,3496,0). Steps 3 and 5 add the second talk to
  Swensen the Navigator and Olaf the Bard for their votes
  (`SwensenTheNavigator.kt:43-46, 92-100`; `OlafTheBard.kt:37-40, 103-108`).
  Step 5 now says the pet rock comes from Askeladden in Rellekka
  (`AskeladdenDialogue.kt:11-13`).
* **The Tourist Trap:** step 3 says to open the camp gate with the metal key
  in the pack; the gate has only an Open handler that checks the key
  (`TouristTrapPlugin.java:231-232, 265-272`). Step 6 items gained `Cell
  door key`. Step 10 no longer lists `Ana in a barrel`, because the winch
  dialogue removes the barrel and sets stage 71
  (`TouristTrapPlugin.java:642-645`), which is the step-10 journal line.
* **Zogre Flesh Eaters:** item name corrected to `Book of 'h.a.m'`
  (`498_item_dump.txt:4831`).
* **Death Plateau:** Tenzing's house is west of Burthorpe (npc 1071 at
  2820,3554,0; `npc_spawns.json:2947-2948`).
* **Clock Tower:** step 5 now says to try the white-cog gate first, then ask
  Brother Kojo about the rats. Only a failed gate attempt sets
  `askkojoaboutrats` (`ClockTowerListeners.kt:204-213`), and Kojo's rat
  dialogue needs that attribute (`BrotherKojoDialogueFile.kt:14-23`).
* **Goblin Diplomacy:** header comment now cites `getConfig`
  (`GoblinDiplomacy.java:137-150`); the stage values 0/1/4/5/6 were already
  right.

Checked: `python3 tools/check_guide_lines.py` exit 0 (`334 phrases in 64 guides,
all found in the server's text`); Gradle `:client:jar :shell:jar
:shell:stageAppImageRuntime --offline -q` exit 0; `--quest-helper-test` exit 0
(`review=65 meta=true icon=true counts=210 rules=true until=7 ui=true active=true`,
`guides=65 tracked=65 steps=462 marked=271 staged=65 lined=64 auto=varp197`,
`phrases=348 land on their own step`). Live playtest of the changed guides in a
client window was not run.
