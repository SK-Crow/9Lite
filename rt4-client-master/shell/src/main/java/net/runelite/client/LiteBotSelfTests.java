/*
 * 9Lite BigBeefDick self-tests (not RuneLite code).
 *
 * The bot sources are kept out of the repository (see .gitignore), so this file
 * is excluded from the build when they are absent (shell/build.gradle). LiteUI
 * runs it through reflection and skips the check instead.
 */
package net.runelite.client;

/** Offline checks of the BigBeefDick bot's pure helpers, with no world and no model. */
public final class LiteBotSelfTests {
	private LiteBotSelfTests() {
	}

	/** Runs one bot self-test by its flag; false when the flag is not a bot test. */
	public static boolean run(String flag) {
		switch (flag) {
			case "--bot-guard-test":
				botGuardTest();
				return true;
			case "--bot-chat-test":
				botChatTest();
				return true;
			case "--bot-random-event-test":
				botRandomEventTest();
				return true;
			case "--bot-gear-test":
				botGearTest();
				return true;
			case "--bot-reach-test":
				botReachTest();
				return true;
			case "--bot-director-test":
				botDirectorTest();
				return true;
			case "--bot-milestones-test":
				botMilestonesTest();
				return true;
			case "--bot-memory-test":
				botMemoryTest();
				return true;
			case "--bot-xp-test":
				botXpTest();
				return true;
			case "--bot-chain-test":
				botChainTest();
				return true;
			default:
				return false;
		}
	}

	private static void expect(boolean ok, String message) {
		if (!ok) {
			throw new IllegalStateException("harness: " + message);
		}
	}

	/**
	 * Step 625: the bot's map of where it can walk. The search now covers the whole loaded scene,
	 * not forty tiles, and a water or rock tile is refused before a leg is asked for. The check
	 * hands the search a map of its own: a band of water, and a wall of one-way block bits.
	 */
	private static void botReachTest() {
		final int size = 104;
		final int[][] flags = new int[size][size];
		// Water from x 60 to 70: a solid tile, which is what the client writes for water.
		for (int x = 60; x <= 70; x++) {
			for (int y = 0; y < size; y++) {
				flags[x][y] = 0x100;
			}
		}
		// x 55 is 45 tiles from the start: the old 40-tile search never answered about it.
		final boolean[][] narrow = rt4.BotReach.flood(flags, 10, 52, 40);
		final boolean[][] wide = rt4.BotReach.flood(flags, 10, 52, 102);
		expect(!narrow[55][52] && wide[55][52],
			"bot-reach-test: the wider search did not reach further: at 45 tiles narrow="
				+ narrow[55][52] + " wide=" + wide[55][52]);
		expect(wide[59][52] && !wide[60][52] && !wide[65][52],
			"bot-reach-test: the search crossed the water or stopped too early");
		expect(!rt4.BotReach.standable(0x100) && rt4.BotReach.standable(0)
			&& rt4.BotReach.standable(0x2),
			"bot-reach-test: a solid tile and a wall bit are read the wrong way");
		// A wall of one-way block bits on column 20: east is shut, and a walk goes the long way.
		final int[][] walled = new int[size][size];
		for (int y = 0; y < size; y++) {
			walled[20][y] = 0x8;
		}
		final boolean[][] step = rt4.BotReach.flood(walled, 10, 52, 102);
		expect(step[20][52] && !step[21][52],
			"bot-reach-test: the wall bits did not stop the step: before=" + step[20][52]
				+ " after=" + step[21][52]);
		// Step 897: only a door, gate or portal is a passage to open; a cabinet, chest or
		// coffin has an Open option too and is not a way through (the owner's log showed
		// the bot clicking a cabinet in the basement as a door for minutes).
		expect(rt4.BotReach.isPassage("Door") && rt4.BotReach.isPassage("Large door")
				&& rt4.BotReach.isPassage("Gate") && rt4.BotReach.isPassage("Portcullis")
				&& !rt4.BotReach.isPassage("Cabinet") && !rt4.BotReach.isPassage("Chest")
				&& !rt4.BotReach.isPassage("Coffin") && !rt4.BotReach.isPassage("Altar")
				&& !rt4.BotReach.isPassage(null),
			"bot-reach-test: a cabinet or chest was read as a door, or a door was not");
		System.out.println("bot-reach-test wide=true water=false step=true solid=true passage=true");
	}

	/**
	 * Step 866: the director's pure parts. The weights follow temperament and tastes, the
	 * rule fallback takes the plan's next goal or the highest weighted one, a model's
	 * plan answer is read as goal ids, and a plan is 3 to 6 goals of 20 to 90 minutes.
	 */
	private static void botDirectorTest() {
		final String fishLover = "{\"temperament\":{\"curiosity\":5,\"caution\":5,\"patience\":5,\"chattiness\":5},"
			+ "\"tastes\":[\"likes fishing over fighting\"],\"ambition\":\"fishing 40\"}";
		final String calm = "{\"temperament\":{\"curiosity\":5,\"caution\":5,\"patience\":5,\"chattiness\":5},"
			+ "\"tastes\":[],\"ambition\":\"\"}";
		final String curious = "{\"temperament\":{\"curiosity\":10,\"caution\":0,\"patience\":5,\"chattiness\":5},"
			+ "\"tastes\":[],\"ambition\":\"\"}";
		expect(rt4.BotDirector.weightForTest(fishLover, "fish")
				> rt4.BotDirector.weightForTest(fishLover, "fight")
				&& rt4.BotDirector.weightForTest(fishLover, "fish")
					> rt4.BotDirector.weightForTest(calm, "fish"),
			"bot-director-test: the taste for fishing over fighting did not weight the two goals");
		expect(rt4.BotDirector.weightForTest(curious, "explore")
				> rt4.BotDirector.weightForTest(calm, "explore")
				&& rt4.BotDirector.weightForTest(curious, "fight")
					> rt4.BotDirector.weightForTest(calm, "fight"),
			"bot-director-test: curiosity did not raise explore and fight");
		// Step 890: every temperament number moves its own goals, not only curiosity.
		final String chatty = "{\"temperament\":{\"curiosity\":5,\"caution\":5,\"patience\":5,\"chattiness\":10}, \"tastes\":[]}";
		final String patient = "{\"temperament\":{\"curiosity\":5,\"caution\":5,\"patience\":10,\"chattiness\":5}, \"tastes\":[]}";
		final String careful = "{\"temperament\":{\"curiosity\":5,\"caution\":10,\"patience\":5,\"chattiness\":5}, \"tastes\":[]}";
		expect(rt4.BotDirector.weightForTest(chatty, "ask") > rt4.BotDirector.weightForTest(calm, "ask")
				&& rt4.BotDirector.weightForTest(patient, "fish") > rt4.BotDirector.weightForTest(calm, "fish")
				&& rt4.BotDirector.weightForTest(careful, "fight") < rt4.BotDirector.weightForTest(calm, "fight"),
			"bot-director-test: chattiness, patience or caution did not move its goal weights");
		// Clamps out-of-range temperament, and bad JSON falls back to the default character.
		expect(rt4.BotDirector.weightForTest("{\"temperament\":{\"curiosity\":99},\"tastes\":[]}", "explore")
				> rt4.BotDirector.weightForTest(calm, "explore")
				&& rt4.BotDirector.weightForTest("not json", "fish") > 0.0,
			"bot-director-test: temperament clamp or the default character is wrong");
		// Rule fallback: the plan's next goal first, then the highest weight, never the last goal.
		expect("fish".equals(rt4.BotDirector.fallbackForTest(fishLover,
				new String[]{"fight", "chop", "fish"}, "chop", "fish")),
			"bot-director-test: the plan's next goal was not taken");
		expect("fish".equals(rt4.BotDirector.fallbackForTest(fishLover,
				new String[]{"fight", "chop", "fish"}, "fight", "quest")),
			"bot-director-test: the rule did not pick the fish lover's best feasible goal");
		expect("chop".equals(rt4.BotDirector.fallbackForTest(fishLover,
				new String[]{"chop", "fish"}, "fish", "quest")),
			"bot-director-test: the rule picked the goal just finished again");
		expect("chop".equals(rt4.BotDirector.fallbackForTest(calm,
				new String[]{"mine", "chop"}, null, null))
				&& "chop".equals(rt4.BotDirector.fallbackForTest(calm,
				new String[]{"chop", "mine"}, null, null)),
			"bot-director-test: a tie did not keep the table order or was not the same twice");
		expect("explore".equals(rt4.BotDirector.fallbackForTest(calm, new String[0], null, null)),
			"bot-director-test: an empty list did not fall back to explore");
		// Model plan answers: numbers first, then goal words, garbage is ignored.
		final String[] offered = { "fight", "chop", "mine", "fish" };
		expect("fish,chop".equals(rt4.BotDirector.modelPlanForTest("4, 2, 99, 2", offered))
				&& "fish,chop".equals(rt4.BotDirector.modelPlanForTest("fish and chop", offered))
				&& "".equals(rt4.BotDirector.modelPlanForTest("no idea", offered)),
			"bot-director-test: the model's plan answer was read wrong: "
				+ rt4.BotDirector.modelPlanForTest("4, 2, 99, 2", offered));
		// Step 877: the diary keeps one line per finished goal and the last three are
		// read back into the brief. Use a temporary file, never the player's diary.
		final String oldDiary = System.getProperty("9lite.botDiary");
		final java.io.File diary = new java.io.File(System.getProperty("java.io.tmpdir"),
			"9lite-diary-test-" + System.nanoTime() + ".md");
		try {
			diary.delete();
			System.setProperty("9lite.botDiary", diary.getPath());
			rt4.BotDirector.recordDiaryForTest("fish", "3237,3404", "fishing", "the row is done", 240000L);
			rt4.BotDirector.recordDiaryForTest("cook", "3237,3404", "cooking a fish", "the time is up", 120000L);
			final java.util.List<String> lines = java.nio.file.Files.readAllLines(diary.toPath(),
				java.nio.charset.StandardCharsets.UTF_8);
			expect(lines.size() == 2 && lines.get(0).startsWith("- ") && lines.get(0).contains("fish at 3237,3404")
					&& lines.get(0).contains("fishing") && lines.get(0).contains("the row is done")
					&& lines.get(0).contains("4 min") && lines.get(1).contains("cook at 3237,3404"),
				"bot-director-test: the diary did not write one line per goal: " + lines);
			final String brief = rt4.BotDirector.diaryBriefForTest();
			expect(brief.contains("fish at 3237,3404") && brief.contains("cook at 3237,3404")
					&& !brief.startsWith("- "),
				"bot-director-test: the diary brief did not read the recent goals: " + brief);
			for (int i = 0; i < 105; i++) {
				rt4.BotDirector.recordDiaryForTest("goal" + i, "1,2", "testing", "done", 60000L);
			}
			final java.util.List<String> capped = java.nio.file.Files.readAllLines(diary.toPath(),
				java.nio.charset.StandardCharsets.UTF_8);
			expect(capped.size() == 100 && capped.get(99).contains("goal104")
					&& !capped.get(99).contains("goal4 "),
				"bot-director-test: the diary cap did not keep the newest 100 lines: " + capped.size());
			final String recent = rt4.BotDirector.diaryBriefForTest();
			expect(recent.contains("goal104") && !recent.contains("goal100"),
				"bot-director-test: the diary brief did not keep the last three lines: " + recent);
		} catch (java.io.IOException ex) {
			throw new IllegalStateException("bot-director-test: diary file failed: " + ex);
		} finally {
			if (oldDiary == null) {
				System.clearProperty("9lite.botDiary");
			} else {
				System.setProperty("9lite.botDiary", oldDiary);
			}
			diary.delete();
		}
		// Plan shape: 3 to 6 goals, 20 to 90 minutes, in the panel's own words.
		final String plan = rt4.BotDirector.planForTest(calm,
			new String[]{"fight", "chop", "fish", "explore"}, "4, 2", offered, 7L);
		expect(plan.matches("(?:[a-z]+ \\d+, ){2,5}[a-z]+ \\d+ \\(\\d+ min\\)"),
			"bot-director-test: the plan text has the wrong shape: " + plan);
		final int open = plan.indexOf('(');
		final int total = Integer.parseInt(plan.substring(open + 1, plan.indexOf(" min", open)));
		expect(plan.startsWith("fish ") && total >= 20 && total <= 90,
			"bot-director-test: the model's first goal was lost or the total is out of range: " + plan);
		final String rulePlan = rt4.BotDirector.planForTest(calm,
			new String[]{"fight", "chop", "mine", "fish", "ask", "explore"}, null, offered, 11L);
		final int rules = rulePlan.split(", ").length;
		expect(rules >= 3 && rules <= 6 && !rulePlan.contains("wander"),
			"bot-director-test: the rule plan has " + rules + " goals or a wander: " + rulePlan);
		// Step 869: a plan with one feasible goal repeats it, never an aimless wander.
		final String onlyExplore = rt4.BotDirector.planForTest(calm, new String[]{"explore"}, null, offered, 3L);
		expect(!onlyExplore.contains("wander") && onlyExplore.startsWith("explore ")
				&& onlyExplore.split(", ").length == 3,
			"bot-director-test: the padded plan is not three doable goals: " + onlyExplore);
		System.out.println("bot-director-test weight=fish>fight climb=true fallback=fish,chop,chop plan="
			+ plan + " rule=" + rulePlan + " only=" + onlyExplore);
	}

	/**
	 * Step 878: learned failures survive a restart. A shop with no food and a range
	 * that refused the fish are written to `knowledge.txt` and read back after the
	 * in-memory memory is cleared; an expired range is not kept.
	 */
	private static void botMemoryTest() {
		final String old = System.getProperty("9lite.botKnowledge");
		final java.io.File file = new java.io.File(System.getProperty("java.io.tmpdir"),
			"9lite-knowledge-test-" + System.nanoTime() + ".txt");
		try {
			file.delete();
			System.setProperty("9lite.botKnowledge", file.getPath());
			rt4.BotKnowledge.forgetMemoryForTest();
			rt4.BotKnowledge.markNoFood("Lumbridge general store", 3200, 3200);
			final long openAt = System.currentTimeMillis() + 600000L;
			rt4.BotKnowledge.markBadRange(3229, 3402, openAt);
			rt4.BotKnowledge.markBadRange(3237, 3403, System.currentTimeMillis() - 1000L);
			// Step 883: the fishing place at 3259,3206 is a crayfish cage spot, not a net
			// spot; the net spot is 3248,3161. The generator must keep those options.
			final rt4.BotKnowledge.Place crayfish = rt4.BotKnowledge.nearest("fish", 3259, 3206);
			final rt4.BotKnowledge.Place netSpot = rt4.BotKnowledge.nearest("fish", 3248, 3161);
			expect(rt4.BotQuest.ignoreStageResetForTest(),
				"bot-memory-test: a login stage reset (4 -> 0) was read as quest progress");
			// Step 899: the quest check waits for the login values, and the bank keeps gear.
			expect(rt4.BotLogin.varpSettleForTest(),
				"bot-memory-test: the login value settle wait is wrong");
			expect(rt4.BotGear.keepsGearForTest(),
				"bot-memory-test: the bank does not keep a shortbow or arrows or keeps a net or shrimps");
			// Step 900: run turns on at 100 energy, only when it is off.
			expect(rt4.BotActions.shouldTurnRunOnForTest(100, 0, true, "Turn run mode on")
					&& !rt4.BotActions.shouldTurnRunOnForTest(100, 1, true, "Turn run mode off")
					&& !rt4.BotActions.shouldTurnRunOnForTest(99, 0, true, "Turn run mode on")
					&& !rt4.BotActions.shouldTurnRunOnForTest(100, 0, false, "Turn run mode on")
					&& !rt4.BotActions.shouldTurnRunOnForTest(100, 0, true, "Turn run mode off"),
				"bot-memory-test: the run-on rule would toggle run off or click before the varps are ready");
			// Step 901: flee a much stronger monster the bot did not choose to fight.
			expect(rt4.BotAttack.unwantedThreatForTest(4, -1, 9, -1, 20, 15)
					&& !rt4.BotAttack.unwantedThreatForTest(4, 4, 9, 9, 20, 15)
					&& rt4.BotAttack.unwantedThreatForTest(4, 4, 10, 9, 20, 15)
					&& !rt4.BotAttack.unwantedThreatForTest(4, -1, 9, -1, 19, 15)
					&& !rt4.BotAttack.unwantedThreatForTest(4, -1, 9, -1, 0, 15)
					&& rt4.BotActions.shouldTurnRunOnForFleeTest(1, 0, true, "Turn run mode on")
					&& !rt4.BotActions.shouldTurnRunOnForFleeTest(0, 0, true, "Turn run mode on")
					&& !rt4.BotActions.shouldTurnRunOnForFleeTest(50, 1, true, "Turn run mode off"),
				"bot-memory-test: the danger-flee rule would fight a much stronger monster or toggle run off");
			// Step 926: facing a man for Pickpocket is not a fight; a real fight has the npc
			// facing the player back or an Attack target, and a full bag needs room for coins.
			expect(rt4.BotAttack.facedNpcIsFightForTest(2, 32768 | 2047, false, 123)
					&& rt4.BotAttack.facedNpcIsFightForTest(2, 32768 | 55, false, 55)
					&& rt4.BotAttack.facedNpcIsFightForTest(12, 0, true, -1)
					&& !rt4.BotAttack.facedNpcIsFightForTest(2, -1, false, 55)
					&& !rt4.BotAttack.facedNpcIsFightForTest(2, 12, false, 55)
					&& !rt4.BotAttack.facedNpcIsFightForTest(0, 32768 | 2047, false, 55)
					&& !rt4.BotAttack.facedNpcIsFightForTest(2, 32768 | 77, false, 55),
				"bot-memory-test: the fight rule reads facing a man for Pickpocket as a fight or misses a real one");
			expect(rt4.BotPlan.roomForPickpocketCoinsForTest(1, 0)
					&& rt4.BotPlan.roomForPickpocketCoinsForTest(0, 3)
					&& !rt4.BotPlan.roomForPickpocketCoinsForTest(0, 0)
					&& !rt4.BotPlan.roomForPickpocketCoinsForTest(0, -1),
				"bot-memory-test: the pickpocket room rule would click a full bag without a coin stack");
			expect(crayfish != null && crayfish.x == 3259 && crayfish.y == 3206
					&& "cage".equals(crayfish.info),
				"bot-memory-test: the Al Kharid place at 3259,3206 is not a cage spot: "
					+ (crayfish == null ? "missing" : crayfish.info));
			expect(netSpot != null && netSpot.x == 3248 && netSpot.y == 3161
					&& netSpot.info != null && netSpot.info.contains("net"),
				"bot-memory-test: the Al Kharid place at 3248,3161 has no net option: "
					+ (netSpot == null ? "missing" : netSpot.info));
			expect(rt4.BotKnowledge.soldNoFood(3200, 3200)
					&& rt4.BotKnowledge.isBadRange(3229, 3402)
					&& !rt4.BotKnowledge.isBadRange(3237, 3403),
				"bot-memory-test: the fresh memory did not hold the shop and range states");
			// Step 879: a new place is learned once, then ignored as a duplicate.
			expect(rt4.BotKnowledge.learnPlace("bank", "bank at 1111,2222", 1111, 2222, 0, "")
					&& !rt4.BotKnowledge.learnPlace("bank", "bank nearby", 1113, 2222, 0, "")
					&& rt4.BotKnowledge.nearest("bank", 1111, 2222) != null
					&& "bank at 1111,2222".equals(rt4.BotKnowledge.nearest("bank", 1111, 2222).name),
				"bot-memory-test: the learned place was not kept or not deduplicated");
			// Step 880: a price paid once is remembered and a repeat is not added again.
			expect(rt4.BotKnowledge.rememberPrice("Bread", 12)
					&& !rt4.BotKnowledge.rememberPrice("bread", 12)
					&& rt4.BotKnowledge.knownPrice("BREAD") == 12,
				"bot-memory-test: the price was not kept or not deduplicated");
			// A restart: forget everything in RAM, then read the file again.
			rt4.BotKnowledge.forgetMemoryForTest();
			expect(rt4.BotKnowledge.soldNoFood(3200, 3200)
					&& rt4.BotKnowledge.isBadRange(3229, 3402)
					&& !rt4.BotKnowledge.isBadRange(3237, 3403)
					&& rt4.BotKnowledge.knownPrice("bread") == 12
					&& "bank at 1111,2222".equals(rt4.BotKnowledge.nearest("bank", 1111, 2222).name),
				"bot-memory-test: a restart forgot the shop, the bad range, the place or the price");
			final java.util.List<String> lines = java.nio.file.Files.readAllLines(file.toPath(),
				java.nio.charset.StandardCharsets.UTF_8);
			int shops = 0;
			int ranges = 0;
			int places = 0;
			int prices = 0;
			for (String line : lines) {
				if (line.equals("nofood|Lumbridge general store|3200|3200")) {
					shops++;
				}
				if (line.startsWith("badrange|3229|3402|")) {
					ranges++;
				}
				if (line.equals("place|bank|bank at 1111,2222|1111|2222|0|")) {
					places++;
				}
				if (line.equals("price|bread|12")) {
					prices++;
				}
				expect(!line.contains("3237|3403"), "bot-memory-test: an expired range was saved: " + line);
			}
			expect(shops == 1 && ranges == 1 && places == 1 && prices == 1,
				"bot-memory-test: the file did not hold one shop, range, place and price: " + lines);
			rt4.BotKnowledge.markNoFood("Lumbridge general store", 3200, 3200);
			final java.util.List<String> again = java.nio.file.Files.readAllLines(file.toPath(),
				java.nio.charset.StandardCharsets.UTF_8);
			expect(again.size() == lines.size(),
				"bot-memory-test: marking the same shop twice added a second line: " + again);
		} catch (java.io.IOException ex) {
			throw new IllegalStateException("bot-memory-test: file failed: " + ex);
		} finally {
			if (old == null) {
				System.clearProperty("9lite.botKnowledge");
			} else {
				System.setProperty("9lite.botKnowledge", old);
			}
			rt4.BotKnowledge.forgetMemoryForTest();
			file.delete();
		}
		System.out.println("bot-memory-test nofood=true badrange=true reload=true");
	}

	/**
	 * The milestone table: loaded from the client jar, ordered from gear up, every
	 * row with instructions, and every skill the bot can train reaches 75 while the
	 * future ones wait. Shop stock matching for supplies is checked too.
	 */
	private static void botMilestonesTest() {
		expect(rt4.BotMilestones.milestoneCountForTest() >= 50,
			"bot-milestones-test: the milestone table did not load");
		expect("gear_up".equals(rt4.BotMilestones.firstIdForTest())
				&& rt4.BotMilestones.allHaveHowForTest(),
			"bot-milestones-test: the table does not start with gear or a milestone has no instructions");
		int trainable = 0;
		for (String skill : new String[] { "woodcutting", "mining", "fishing", "cooking", "prayer",
			"attack", "strength", "defence", "hitpoints" }) {
			trainable++;
			expect(rt4.BotMilestones.supportedForTest(skill)
					&& rt4.BotMilestones.topLevelForTest(skill) >= 75,
				"bot-milestones-test: " + skill + " does not reach 75: "
					+ rt4.BotMilestones.topLevelForTest(skill));
		}
		int future = 0;
		for (String skill : new String[] { "smithing", "magic", "ranged", "agility" }) {
			future++;
			expect(!rt4.BotMilestones.supportedForTest(skill)
					&& rt4.BotMilestones.topLevelForTest(skill) == 0
					&& rt4.BotMilestones.hasMilestoneForTest(skill + "_75"),
				"bot-milestones-test: " + skill + " should be a waiting future milestone");
		}
		expect(rt4.BotMilestones.shopSellsForTest("bronze axe", "bronze pickaxe,bronze axe,iron axe")
				&& rt4.BotMilestones.shopSellsForTest("tinderbox", "empty pot,jug,shears,food,general store")
				&& !rt4.BotMilestones.shopSellsForTest("bronze scimitar", "bronze pickaxe,bronze axe,iron axe"),
			"bot-milestones-test: shop stock matching is wrong");
		expect(rt4.BotGuide.cooksAssistantGuideForTest(),
			"bot-milestones-test: the Cook's Assistant guide is not safe, or its gathering steps are wrong");
		// Step 922: Sheep Shearer is on the safe list, watches varp 179 with stage 0 to 21,
		// and its steps take the shears, shear with 20 Wool and spin with 20 balls.
		expect(rt4.BotGuide.sheepShearerGuideForTest(),
			"bot-milestones-test: the Sheep Shearer guide is not safe, or its steps are wrong");
		// Step 927: Rune Mysteries and Romeo & Juliet are safe too, watch varps 63 and 144,
		// carry their gifts and pick each dialogue menu by number.
		expect(rt4.BotGuide.runeMysteriesGuideForTest(),
			"bot-milestones-test: the Rune Mysteries guide is not safe, or its steps are wrong");
		expect(rt4.BotGuide.romeoJulietGuideForTest(),
			"bot-milestones-test: the Romeo & Juliet guide is not safe, or its steps are wrong");
		// Step 937: Witch's Potion is safe, watches varp 67, gathers four ingredients
		// and ends by drinking from the cauldron.
		expect(rt4.BotGuide.witchsPotionGuideForTest(),
			"bot-milestones-test: the Witch's Potion guide is not safe, or its steps are wrong");
		expect(rt4.BotQuest.witchResumeStepForTest(false) == 1
				&& rt4.BotQuest.witchResumeStepForTest(true) == 2,
			"bot-milestones-test: Witch's Potion resume from the bag is wrong");
		// Step 938: Doric's Quest is safe, watches varp 31, mines three ores
		// underground and hands them in at Doric's hut.
		expect(rt4.BotGuide.doricsQuestGuideForTest(),
			"bot-milestones-test: the Doric's Quest guide is not safe, or its steps are wrong");
		expect(rt4.BotQuest.doricResumeStepForTest(false) == 1
				&& rt4.BotQuest.doricResumeStepForTest(true) == 2,
			"bot-milestones-test: Doric's Quest resume from the bag is wrong");
		// Step 939: Imp Catcher is safe, watches varp 160, kills imps for four beads
		// and hands them to Wizard Mizgog.
		expect(rt4.BotGuide.impCatcherGuideForTest(),
			"bot-milestones-test: the Imp Catcher guide is not safe, or its steps are wrong");
		expect(rt4.BotQuest.impResumeStepForTest(false) == 1
				&& rt4.BotQuest.impResumeStepForTest(true) == 2,
			"bot-milestones-test: Imp Catcher resume from the bag is wrong");
		// Step 942: Goblin Diplomacy watches varp 62 with start, orange, blue, brown and done steps.
		expect(rt4.BotGuide.goblinDiplomacyGuideForTest(),
			"bot-milestones-test: the Goblin Diplomacy guide is not safe, or its steps are wrong");
		// Step 935: an empty bag beside her empty upstairs house resumes at Romeo.
		expect(rt4.BotQuest.romeoResumeStepForTest(false, false, false, true, false) == 8
				&& rt4.BotQuest.romeoResumeStepForTest(false, false, false, true, true) == 1
				&& rt4.BotQuest.romeoResumeStepForTest(false, false, true, true, false) == 2
				&& rt4.BotQuest.romeoResumeStepForTest(false, true, false, true, false) == 6
				&& rt4.BotQuest.romeoResumeStepForTest(true, false, false, true, false) == 7
				&& rt4.BotQuest.romeoResumeStepForTest(false, false, false, false, false) == 1,
			"bot-milestones-test: Romeo & Juliet resume from an empty bag and a hidden Juliet is wrong");
		expect(!rt4.BotCook.lumbridgeRangeAllowedForTest(114, false)
				&& rt4.BotCook.lumbridgeRangeAllowedForTest(114, true)
				&& rt4.BotCook.lumbridgeRangeAllowedForTest(36973, false),
			"bot-milestones-test: the Lumbridge Castle range is not locked behind Cook's Assistant");
		expect(rt4.BotCook.knownRangeCountForTest() >= 2
				&& !"3212,3215".equals(rt4.BotCook.nearestRangeForTest(3210, 3215, false))
				&& "3212,3215".equals(rt4.BotCook.nearestRangeForTest(3210, 3215, true))
				&& rt4.BotCook.nearestRangeForTest(3239, 3146, false) != null,
			"bot-milestones-test: the range picker chose a locked range or found none");
		// Step 904: a waiting milestone must never leave the plan idle, the waits are
		// short, the Lumbridge Castle bank is known on plane 2, and other upstairs
		// banks stay out of the ground-floor bank choice.
		expect("explore".equals(rt4.BotMilestones.fallbackForTest())
				&& "fish".equals(rt4.BotMilestones.fallbackForTest("fish", "explore"))
				&& "open".equals(rt4.BotMilestones.fallbackForTest("open", "ask", "explore")),
			"bot-milestones-test: the between-milestone fallback is not immediate");
		expect(rt4.BotMilestones.maxWaitMsForTest() <= 120000L,
			"bot-milestones-test: a milestone wait is still too long: "
				+ rt4.BotMilestones.maxWaitMsForTest());
		// Step 907: a supply keeper must stand near a shop that sells the item, the
		// open fallback only takes passages, and the coin task walks to a town square.
		expect(rt4.BotMilestones.shopSellsNearForTest("small fishing net", 3013, 3225)
				&& !rt4.BotMilestones.shopSellsNearForTest("small fishing net", 3085, 3251)
				&& !rt4.BotMilestones.shopSellsNearForTest("small fishing net", 3081, 3247),
			"bot-milestones-test: the supply shop keeper filter is wrong");
		// Step 910: only real food wares make a shop a food shop; a general store
		// with a cake tin is not one, and a kebab seller is.
		expect(rt4.BotKnowledge.sellsFoodForTest("food")
				&& rt4.BotKnowledge.sellsFoodForTest("kebab")
				&& !rt4.BotKnowledge.sellsFoodForTest("empty pot,jug,shears,general store"),
			"bot-milestones-test: the food shop wares filter is wrong");
		// Step 908: the bot reads the real item prices from the server's item values.
		expect(rt4.BotKnowledge.bundledPriceForTest("bronze platelegs") == 80
				&& rt4.BotKnowledge.bundledPriceForTest("small fishing net") == 5
				&& rt4.BotKnowledge.bundledPriceForTest("bronze axe") == 16
				&& rt4.BotMilestones.coinCostForTest("bronze platelegs") == 80
				&& rt4.BotMilestones.coinCostForTest("small fishing net") == 5,
			"bot-milestones-test: the bundled item price lookup is wrong");
		expect(!rt4.BotPlay.passageLikeForTest("Wardrobe") && rt4.BotPlay.passageLikeForTest("Door")
				&& rt4.BotPlay.passageLikeForTest("Staircase") && rt4.BotPlay.passageLikeForTest("Ladder"),
			"bot-milestones-test: the open fallback would still pick furniture");
		final int[] draynorTown = rt4.BotPlan.coinTownForTest(3084, 3255);
		final int[] lumbridgeTown = rt4.BotPlan.coinTownForTest(3222, 3220);
		expect(draynorTown[0] == 3222 && draynorTown[1] == 3221
				&& lumbridgeTown[0] == 3222 && lumbridgeTown[1] == 3221,
			"bot-milestones-test: the coin walk does not choose Lumbridge");
		expect(rt4.BotBank.bankPlaneAllowedForTest("Lumbridge bank", 2)
				&& rt4.BotBank.bankPlaneAllowedForTest("Draynor bank", 0)
				&& !rt4.BotBank.bankPlaneAllowedForTest("Gnome bank", 1)
				&& rt4.BotKnowledge.hasPlaceForTest("bank", "Lumbridge bank", 3208, 3222, 2),
			"bot-milestones-test: the Lumbridge Castle bank is missing or the wrong plane is allowed");
		System.out.println("bot-milestones-test count=" + rt4.BotMilestones.milestoneCountForTest()
			+ " first=gear_up trainable=" + trainable + " checked_future=" + future
			+ " quest=restless_ghost ranges=" + rt4.BotCook.knownRangeCountForTest());
	}

	/**
	 * Step 911: experience lamps and books pick the hardest eligible skill, Slayer
	 * first, and skip a lamp skill below its requirement. Item names and options
	 * are told apart, and the button map matches the server's interface 134.
	 */
	private static void botXpTest() {
		final int[] flat = new int[24];
		java.util.Arrays.fill(flat, 1);
		expect(rt4.BotXp.chooseSkillForTest(2528, flat, null) == 18,
			"bot-xp-test: a fresh character did not put the lamp on Slayer");
		expect(rt4.BotXp.chooseSkillForTest(11640, flat, null) == 18,
			"bot-xp-test: the Book of Knowledge did not pick Slayer");
		expect(rt4.BotXp.chooseSkillForTest(11139, flat, null) == -1,
			"bot-xp-test: a level 40 lamp was offered to a level 1 character");
		final int[] high = new int[24];
		java.util.Arrays.fill(high, 1);
		high[18] = 39;
		high[16] = 41;
		high[19] = 45;
		expect(rt4.BotXp.chooseSkillForTest(11139, high, null) == 16,
			"bot-xp-test: a level 40 lamp did not fall to the hardest eligible skill (Agility)");
		high[18] = 40;
		expect(rt4.BotXp.chooseSkillForTest(11139, high, null) == 18,
			"bot-xp-test: Slayer at the lamp requirement was not preferred");
		final int[] maxed = new int[24];
		java.util.Arrays.fill(maxed, 99);
		expect(rt4.BotXp.chooseSkillForTest(2528, maxed, null) == -1,
			"bot-xp-test: a lamp was offered with every skill at 99");
		final int[] afterSlayer = new int[24];
		java.util.Arrays.fill(afterSlayer, 1);
		afterSlayer[18] = 99;
		afterSlayer[20] = 2;
		expect(rt4.BotXp.chooseSkillForTest(2528, afterSlayer, null) == 20,
			"bot-xp-test: after Slayer 99 the lamp did not move to Runecrafting");
		afterSlayer[20] = 1;
		expect(rt4.BotXp.chooseSkillForTest(2528, afterSlayer, null) == 16,
			"bot-xp-test: an unproven quest skill was chosen over Agility");
		expect(rt4.BotXp.chooseSkillForTest(2528, flat, new int[] { 18 }) == 16,
			"bot-xp-test: a blocked Slayer did not fall to the next hard skill");
		expect(rt4.BotXp.levelRequirementForTest(2528) == 0
				&& rt4.BotXp.levelRequirementForTest(11139) == 40
				&& rt4.BotXp.levelRequirementForTest(11141) == 50
				&& rt4.BotXp.levelRequirementForTest(11185) == 1,
			"bot-xp-test: the lamp level requirements are wrong");
		expect(rt4.BotXp.isXpItemNameForTest("Lamp", "Rub")
				&& rt4.BotXp.isXpItemNameForTest("Antique lamp", "Rub")
				&& rt4.BotXp.isXpItemNameForTest("Book of knowledge", "Read")
				&& rt4.BotXp.isXpItemNameForTest("Tome of xp (3)", "Read")
				&& rt4.BotXp.isXpItemNameForTest("Slayer tome", "Read")
				&& !rt4.BotXp.isXpItemNameForTest("Oil lamp", "Extinguish")
				&& !rt4.BotXp.isXpItemNameForTest("Book of balance", "Read")
				&& !rt4.BotXp.isXpItemNameForTest("Blessed lamp", "Pray-over")
				&& !rt4.BotXp.isXpItemNameForTest("Shamans tome", "Read"),
			"bot-xp-test: XP item recognition is wrong");
		expect(rt4.BotXp.skillButtonForTest(18) == 48
				&& rt4.BotXp.skillButtonForTest(16) == 36
				&& rt4.BotXp.CONFIRM_CHILD == 2,
			"bot-xp-test: interface 134 buttons are wrong");
		System.out.println("bot-xp-test slayer=true req=true blocked=true names=true");
	}

	/**
	 * Step 912: logs are burned, fletched or banked; the lower skill trains when
	 * both tools are held; raw materials are never sold.
	 */
	private static void botChainTest() {
		final int logs = 1511;
		final int oak = 1521;
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 1, false, true, true) == rt4.BotChain.USE_BURN,
			"bot-chain-test: logs with only a tinderbox were not burned");
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 1, true, false, true) == rt4.BotChain.USE_FLETCH,
			"bot-chain-test: logs with only a knife were not fletched");
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 20, true, true, true) == rt4.BotChain.USE_FLETCH,
			"bot-chain-test: fletching (lower skill) did not win with both tools");
		expect(rt4.BotChain.decideLogUseForTest(logs, 20, 1, true, true, true) == rt4.BotChain.USE_BURN,
			"bot-chain-test: firemaking (lower skill) did not win with both tools");
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 1, true, true, true) == rt4.BotChain.USE_BURN,
			"bot-chain-test: a tie did not go to burning");
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 1, false, false, true) == rt4.BotChain.USE_BANK,
			"bot-chain-test: logs with no tool were not banked");
		expect(rt4.BotChain.decideLogUseForTest(logs, 1, 1, false, false, false) == rt4.BotChain.USE_KEEP,
			"bot-chain-test: logs with no tool and no bank were not kept");
		expect(rt4.BotChain.decideLogUseForTest(oak, 1, 10, false, true, true) == rt4.BotChain.USE_BANK,
			"bot-chain-test: oak logs below Firemaking 15 were not banked");
		expect(rt4.BotChain.fireLevelRequirementForTest(logs) == 1
				&& rt4.BotChain.fireLevelRequirementForTest(oak) == 15
				&& rt4.BotChain.fireLevelRequirementForTest(1519) == 30
				&& rt4.BotChain.fireLevelRequirementForTest(1515) == 60
				&& rt4.BotChain.fireLevelRequirementForTest(1513) == 75
				&& rt4.BotChain.fireLevelRequirementForTest(9999) == 0,
			"bot-chain-test: log Firemaking levels are wrong");
		expect("arrow shafts".equals(rt4.BotChain.bestFletchNameForTest(logs, 1))
				&& "arrow shafts".equals(rt4.BotChain.bestFletchNameForTest(logs, 5))
				&& "wooden stock".equals(rt4.BotChain.bestFletchNameForTest(logs, 9))
				&& "longbow".equals(rt4.BotChain.bestFletchNameForTest(logs, 10))
				&& "oak longbow".equals(rt4.BotChain.bestFletchNameForTest(oak, 25))
				&& rt4.BotChain.bestFletchForTest(oak, 19) == -1,
			"bot-chain-test: fletching option choice is wrong");
		expect(rt4.BotChain.fletchChildForTest(305, 0) == 7
				&& rt4.BotChain.fletchChildForTest(305, 3) == 19
				&& rt4.BotChain.fletchChildForTest(304, 1) == 10
				&& rt4.BotChain.fletchChildForTest(303, 1) == 9
				&& rt4.BotChain.fletchChildForTest(303, 2) == -1,
			"bot-chain-test: fletching dialogue children are wrong");
		expect(rt4.BotChain.isRawMaterialNameForTest("Logs")
				&& rt4.BotChain.isRawMaterialNameForTest("Oak logs")
				&& rt4.BotChain.isRawMaterialNameForTest("Iron ore")
				&& rt4.BotChain.isRawMaterialNameForTest("Coal")
				&& rt4.BotChain.isRawMaterialNameForTest("Steel bar")
				&& rt4.BotChain.isRawMaterialNameForTest("Cowhide")
				&& rt4.BotChain.isRawMaterialNameForTest("Bones")
				&& rt4.BotChain.isRawMaterialNameForTest("Uncut sapphire")
				&& rt4.BotChain.isRawMaterialNameForTest("Guam leaf")
				&& rt4.BotChain.isRawMaterialNameForTest("Potato seed")
				&& rt4.BotChain.isRawMaterialNameForTest("Flax")
				&& rt4.BotChain.isRawMaterialNameForTest("Feather")
				&& rt4.BotChain.isRawMaterialNameForTest("Arrow shaft")
				&& !rt4.BotChain.isRawMaterialNameForTest("Burnt shrimp")
				&& !rt4.BotChain.isRawMaterialNameForTest("Ashes")
				&& !rt4.BotChain.isRawMaterialNameForTest("Bronze axe"),
			"bot-chain-test: raw material recognition is wrong");
		expect(rt4.BotChain.maySellNameForTest("Burnt shrimp")
				&& rt4.BotChain.maySellNameForTest("Ashes")
				&& !rt4.BotChain.maySellNameForTest("Logs")
				&& !rt4.BotChain.maySellNameForTest("Raw shrimp")
				&& !rt4.BotChain.maySellNameForTest("Bones")
				&& !rt4.BotChain.maySellNameForTest("Cooked shrimp")
				&& !rt4.BotChain.maySellNameForTest("Bronze axe"),
			"bot-chain-test: the sell policy is wrong");
		System.out.println("bot-chain-test burn=fletch=bank=sell=true");
	}

	/**
	 * Step 717: the pure parts of BigBeefDick's random event handler. These are
	 * the answers the game's own dialogue and choice interfaces ask for, with no
	 * world and no model.
	 */
	private static void botRandomEventTest() {
		expect("baguette".equals(rt4.BotRandomEvent.sandwichItemFromWords("Have a baguette, dear.")),
			"bot-random-event-test: baguette request not read");
		expect("square sandwich".equals(rt4.BotRandomEvent
			.sandwichItemFromWords("Have a square sandwich, dear.")),
			"bot-random-event-test: square sandwich request not read");
		expect(rt4.BotRandomEvent.sandwichItemFromWords("Have a magic lamp, dear.") == null,
			"bot-random-event-test: an unknown food was taken as a request");
		expect(rt4.BotRandomEvent.sandwichChild("baguette") == 7
			&& rt4.BotRandomEvent.sandwichChild("triangle sandwich") == 8
			&& rt4.BotRandomEvent.sandwichChild("square sandwich") == 9
			&& rt4.BotRandomEvent.sandwichChild("roll") == 10
			&& rt4.BotRandomEvent.sandwichChild("meat pie") == 11
			&& rt4.BotRandomEvent.sandwichChild("kebab") == 12
			&& rt4.BotRandomEvent.sandwichChild("chocolate bar") == 13,
			"bot-random-event-test: Sandwich Lady child map is wrong");
		expect(rt4.BotRandomEvent.certerOptionChild(
			new String[]{"An axe.", "A fish.", "A staff."}) == 9,
			"bot-random-event-test: Certer fish answer not button 9");
		expect(rt4.BotRandomEvent.certerOptionChild(
			new String[]{"A pair of shears.", "A bowl.", "A bow."}) == 8,
			"bot-random-event-test: Certer shears answer not button 8");
		expect(rt4.BotRandomEvent.certerOptionChild(
			new String[]{"An arrow.", "A staff.", "A bow."}) == -1,
			"bot-random-event-test: Certer false choices were taken as an answer");
		expect(rt4.BotRandomEvent.mimeChildForAnimation(857) == 2
			&& rt4.BotRandomEvent.mimeChildForAnimation(860) == 3
			&& rt4.BotRandomEvent.mimeChildForAnimation(861) == 4
			&& rt4.BotRandomEvent.mimeChildForAnimation(866) == 5
			&& rt4.BotRandomEvent.mimeChildForAnimation(1130) == 6
			&& rt4.BotRandomEvent.mimeChildForAnimation(1129) == 7
			&& rt4.BotRandomEvent.mimeChildForAnimation(1131) == 8
			&& rt4.BotRandomEvent.mimeChildForAnimation(1128) == 9
			&& rt4.BotRandomEvent.mimeChildForAnimation(858) == -1,
			"bot-random-event-test: Mime animation map is wrong");
		expect(rt4.BotRandomEvent.foresterPheasantFromWords(
			"Can you kill the one tailed pheasant please. Bring me the raw pheasant when you're done.") == 2459
			&& rt4.BotRandomEvent.foresterPheasantFromWords(
			"Can you kill the two tailed pheasant please.") == 2460
			&& rt4.BotRandomEvent.foresterPheasantFromWords(
			"Can you kill the three tailed pheasant please.") == 2461
			&& rt4.BotRandomEvent.foresterPheasantFromWords(
			"Can you kill the four tailed pheasant please.") == 2462
			&& rt4.BotRandomEvent.foresterPheasantFromWords("Thanks, you may leave.") == -1,
			"bot-random-event-test: Freaky Forester task is wrong");
		expect(rt4.BotRandomEvent.pilloryChild(9753, 9749, 9750, 9751) == 8
			&& rt4.BotRandomEvent.pilloryChild(9754, 9749, 9750, 9751) == 9
			&& rt4.BotRandomEvent.pilloryChild(9756, 9749, 9750, 9752) == 10
			&& rt4.BotRandomEvent.pilloryChild(9753, 9750, 9751, 9752) == -1
			&& rt4.BotRandomEvent.pilloryChild(9000, 9749, 9750, 9751) == -1,
			"bot-random-event-test: Pillory key match is wrong");
		expect(rt4.BotRandomEvent.surpriseExamChild(
			new int[]{329, 385, 333}, new int[]{329, 315, 5325, 5329}) == 11
			&& rt4.BotRandomEvent.surpriseExamChild(
			new int[]{5325, 5329, 5343}, new int[]{329, 315, 5341, 1277}) == 12
			&& rt4.BotRandomEvent.surpriseExamChild(
			new int[]{329, 5325, 333}, new int[]{329, 315, 5325, 5329}) == -1
			&& rt4.BotRandomEvent.surpriseExamChild(
			new int[]{1277, 1171, 1139}, new int[]{329, 315, 385, 333}) == -1,
			"bot-random-event-test: Surprise Exam answer map is wrong");
		expect(rt4.BotRandomEvent.surpriseDoorFromWords("Please exit through the red cross door.") == 2188
			&& rt4.BotRandomEvent.surpriseDoorFromWords("Please exit through the blue star door.") == 2189
			&& rt4.BotRandomEvent.surpriseDoorFromWords("Please exit through the purple circle door.") == 2192
			&& rt4.BotRandomEvent.surpriseDoorFromWords("Please exit through the green square door.") == 2193
			&& rt4.BotRandomEvent.surpriseDoorFromWords("Please exit through the door.") == -1,
			"bot-random-event-test: Surprise Exam door hint is wrong");
		expect(rt4.BotRandomEvent.quizAnswerChild(8829, 8828, 8829) == 4
			&& rt4.BotRandomEvent.quizAnswerChild(8831, 8837, 8835) == 3
			&& rt4.BotRandomEvent.quizAnswerChild(8832, 8830, 8833) == 4
			&& rt4.BotRandomEvent.quizAnswerChild(8831, 8834, 8835) == 5
			&& rt4.BotRandomEvent.quizAnswerChild(8828, 8836, 8837) == 5
			&& rt4.BotRandomEvent.quizAnswerChild(1, 2, 3) == -1
			&& rt4.BotRandomEvent.quizAnswerChild(8828, 8829, 8829) == 3,
			"bot-random-event-test: Quiz Master answer map is wrong");
		expect(rt4.BotRandomEvent.drillTaskFromWords("Go to this mat and jog on the spot!") == 0
			&& rt4.BotRandomEvent.drillTaskFromWords("Go to this mat and do some sit ups!") == 1
			&& rt4.BotRandomEvent.drillTaskFromWords("Go to this mat and do some pushups!") == 2
			&& rt4.BotRandomEvent.drillTaskFromWords("Go to this mat and do some starjumps!") == 3
			&& rt4.BotRandomEvent.drillTaskFromWords("Well I'll be, you actually did it private.") == -1,
			"bot-random-event-test: Drill Demon exercise words are wrong");
		expect(rt4.BotRandomEvent.drillVarbitForMat(10076) == 1335
			&& rt4.BotRandomEvent.drillVarbitForMat(10079) == 1338
			&& rt4.BotRandomEvent.drillVarbitForMat(10080) == -1
			&& rt4.BotRandomEvent.drillMatIdForTask(0, 1, 3, 0, 2) == 10078
			&& rt4.BotRandomEvent.drillMatIdForTask(3, 1, 3, 0, 2) == 10077
			&& rt4.BotRandomEvent.drillMatIdForTask(1, 0, 0, 0, 0) == -1
			&& rt4.BotRandomEvent.drillMatIdForTask(4, 0, 1, 2, 3) == -1,
			"bot-random-event-test: Drill Demon mat map is wrong");
		expect(rt4.BotRandomEvent.candleVarbit(0) == 1771
			&& rt4.BotRandomEvent.candleVarbit(10) == 1781
			&& rt4.BotRandomEvent.candleVarbit(11) == -1
			&& rt4.BotRandomEvent.candleX(0) == 1967
			&& rt4.BotRandomEvent.candleX(1) == 1968
			&& rt4.BotRandomEvent.candleX(10) == 1967
			&& rt4.BotRandomEvent.candleY(0) == 4997
			&& rt4.BotRandomEvent.candleY(10) == 5007
			&& rt4.BotRandomEvent.candleY(11) == -1
			&& rt4.BotRandomEvent.candleMoveChild(1968, 5002, 5) == 3
			&& rt4.BotRandomEvent.candleMoveChild(1968, 5002, 6) == 1
			&& rt4.BotRandomEvent.candleMoveChild(1967, 5003, 6) == 3
			&& rt4.BotRandomEvent.candleMoveChild(1967, 5003, 7) == 2
			&& rt4.BotRandomEvent.candleMoveChild(1968, 5001, 3) == 4
			&& rt4.BotRandomEvent.candleMoveChild(1968, 5002, 11) == -1,
			"bot-random-event-test: Candlelight candle map is wrong");
					expect(rt4.BotRandomEvent.evilZoneForLook(0, 9) == 0
			&& rt4.BotRandomEvent.evilZoneForLook(-1, -11) == 1
			&& rt4.BotRandomEvent.evilZoneForLook(12, 0) == 2
			&& rt4.BotRandomEvent.evilZoneForLook(-14, 0) == 3
			&& rt4.BotRandomEvent.evilZoneForLook(0, 0) == -1,
			"bot-random-event-test: Evil Bob cutscene direction is wrong");
		expect(rt4.BotRandomEvent.isMazeDoorId(3628)
			&& rt4.BotRandomEvent.isMazeDoorId(3632)
			&& !rt4.BotRandomEvent.isMazeDoorId(3626)
			&& !rt4.BotRandomEvent.isMazeDoorId(3634),
			"bot-random-event-test: Maze door ids are wrong");
		expect(rt4.BotRandomEvent.isHandledNpcId(3117)
			&& rt4.BotRandomEvent.isHandledNpcId(409)
			&& rt4.BotRandomEvent.isHandledNpcId(956)
			&& rt4.BotRandomEvent.isHandledNpcId(2476)
			&& rt4.BotRandomEvent.isHandledNpcId(2538)
			&& rt4.BotRandomEvent.isHandledNpcId(411)
			&& rt4.BotRandomEvent.isHandledNpcId(407)
			&& rt4.BotRandomEvent.isHandledNpcId(1056)
			&& rt4.BotRandomEvent.isHandledNpcId(2458)
			&& rt4.BotRandomEvent.isHandledNpcId(2459)
			&& rt4.BotRandomEvent.isHandledNpcId(2462)
			&& rt4.BotRandomEvent.isHandledNpcId(2791)
			&& rt4.BotRandomEvent.isHandledNpcId(6117)
			&& rt4.BotRandomEvent.isHandledNpcId(2477)
			&& rt4.BotRandomEvent.isHandledNpcId(2790)
			&& rt4.BotRandomEvent.isHandledNpcId(3207)
			&& rt4.BotRandomEvent.isHandledNpcId(6564)
			&& rt4.BotRandomEvent.isHandledNpcId(2479)
			&& rt4.BotRandomEvent.isHandledNpcId(2481)
			&& rt4.BotRandomEvent.isHandledNpcId(410)
			&& !rt4.BotRandomEvent.isHandledNpcId(1),
			"bot-random-event-test: handled event NPC ids are wrong");
		expect(rt4.BotRandomEvent.isHostileId(411)
			&& rt4.BotRandomEvent.isHostileId(2468)
			&& rt4.BotRandomEvent.isHostileId(408)
			&& !rt4.BotRandomEvent.isHostileId(409),
			"bot-random-event-test: hostile event NPC ids are wrong");
		expect(rt4.BotRandomEvent.inCandleAreaAt(1920, 4992)
			&& rt4.BotRandomEvent.inCandleAreaAt(1983, 5055)
			&& !rt4.BotRandomEvent.inCandleAreaAt(1919, 4992)
			&& rt4.BotRandomEvent.inEvilAreaAt(3400, 4762)
			&& rt4.BotRandomEvent.inEvilAreaAt(3443, 4793)
			&& !rt4.BotRandomEvent.inEvilAreaAt(3444, 4793)
			&& rt4.BotRandomEvent.inMazeAreaAt(2880, 4544)
			&& rt4.BotRandomEvent.inMazeAreaAt(2943, 4607)
			&& !rt4.BotRandomEvent.inMazeAreaAt(2944, 4607)
			&& rt4.BotRandomEvent.isPilloryCageTileAt(3226, 3407, 0)
			&& rt4.BotRandomEvent.isPilloryCageTileAt(2608, 3105, 0)
			&& !rt4.BotRandomEvent.isPilloryCageTileAt(3226, 3407, 1)
			&& !rt4.BotRandomEvent.isPilloryCageTileAt(3227, 3407, 0),
			"bot-random-event-test: reconnect area map is wrong");
		System.out.println("bot-random-event-test sandwich=baguette,9,13 certer=9,8 mime=2,9,858:-1 forester=2459,2462:-1 pillory=8,10:-1 exam=11,12:-1 door=2189:-1 quiz=4,3,5,-1 drill=0,3,10078:-1 candle=3,1,2,-1 evil=0,1,2,3:-1 maze=3628,3632:3626 handled=true hostile=true resume=candle,evil,maze,pillory");
	}

	/**
	 * Step 729: BotGear's pure selection. It reads the bundled equipment table and
	 * picks the best upgrade for the slot over what is worn; the cache is not loaded.
	 */
	private static void botGearTest() {
		expect(rt4.BotGear.gearTableSizeForTest() > 2500,
			"bot-gear-test: the bundled equipment table did not load");
		expect(rt4.BotGear.gearScoreForTest(4151) > rt4.BotGear.gearScoreForTest(1291),
			"bot-gear-test: the Abyssal whip does not score above the Bronze longsword");
		// Worn Bronze longsword, bag has Bronze longsword then Abyssal whip.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1291, 4151}, new int[]{1291}) == 4151,
			"bot-gear-test: the whip was not chosen over the worn longsword");
		// Bag order must not decide: Bronze longsword, Rune scimitar, then whip.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1291, 1333, 4151}, new int[]{}) == 4151,
			"bot-gear-test: bag order won over the best weapon");
		// The old longsword in the bag must not replace the worn whip.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1291, 1333}, new int[]{4151}) == -1,
			"bot-gear-test: a weaker weapon replaced the whip");
		// Armour by defence and strength: Bronze, Iron, then Rune platebody.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1117, 1115, 1127}, new int[]{1117}) == 1127,
			"bot-gear-test: the best platebody was not chosen");
		// Two-handed sword versus a worn longsword and wooden shield.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1319}, new int[]{1291, 1171}) == 1319,
			"bot-gear-test: the Rune 2h sword was not chosen over the Bronze pair");
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1307}, new int[]{1291, 1171}) == -1,
			"bot-gear-test: a Bronze 2h sword replaced a better longsword and shield");
		// A shield must not pull off a worn two-handed weapon on its own.
		expect(rt4.BotGear.chooseUpgradeForTest(
			new int[]{1201}, new int[]{1319}) == -1,
			"bot-gear-test: a shield replaced a two-handed weapon");
		// Step 902: a bow without 50 arrows is never equipped, and a worn bow gives
		// way to a melee weapon even when the bow scores higher.
		expect(rt4.BotGear.minArrowsForTest() >= 50
				&& rt4.BotGear.chooseUpgradeForTest(new int[]{882}, new int[]{}, 99) == -1
				&& rt4.BotGear.chooseUpgradeForTest(new int[]{861}, new int[]{}, 49) == -1
				&& rt4.BotGear.chooseUpgradeForTest(new int[]{861}, new int[]{}, 50) == 861
				&& rt4.BotGear.chooseUpgradeForTest(new int[]{1351}, new int[]{861}, 0) == 1351
				&& rt4.BotGear.chooseUpgradeForTest(new int[]{1351}, new int[]{861}, 50) == -1
				&& rt4.BotGear.keepsGearForTest(),
			"bot-gear-test: the bow-with-arrows rule chose ranged without 50 arrows or kept the bow");
		// Step 913: gear that is no upgrade over what is worn, and a bow without enough
		// arrows, are spare for the bank; arrows and the best upgrade stay.
		final int bestMelee = rt4.BotGear.chooseUpgradeForTest(new int[]{1277, 1351}, new int[]{});
		final int[] wanted = rt4.BotGear.wantedGearForTest(new int[]{1277, 1351, 841}, new int[]{}, 0);
		final int[] wantedWorn = rt4.BotGear.wantedGearForTest(new int[]{1291, 1333}, new int[]{4151});
		final int[] wantedBow = rt4.BotGear.wantedGearForTest(new int[]{841, 882}, new int[]{}, 60);
		expect(bestMelee >= 0 && wanted.length == 1 && wanted[0] == bestMelee,
			"bot-gear-test: spare gear or a bow with no arrows was kept for the bank");
		expect(wantedWorn.length == 0,
			"bot-gear-test: weaker bag weapons were kept over the worn whip");
		expect(wantedBow.length == 2 && wantedBow[0] == 841 && wantedBow[1] == 882,
			"bot-gear-test: a usable bow or its arrows were dropped as spare");
		System.out.println("bot-gear-test table=" + rt4.BotGear.gearTableSizeForTest()
			+ " whip=4151 over=1291 bag=4151 downgrade=-1 armour=1127 twohanded=1319:-1 shield=1201:-1"
			+ " minArrows=" + rt4.BotGear.minArrowsForTest() + " bow0=-1 bow49=-1 bow50=861 switch=1351"
			+ " spare=" + wanted.length + " wornSpare=" + wantedWorn.length + " bow=" + wantedBow.length);
	}

	/**
	 * Step 624: the bot's two chat guards. A crude line is never said privately and at most once
	 * in fifteen minutes publicly, and a line that only copies the player is not said at all.
	 * The owner measured "hop retard get rekt or get fucked" as an answer to "to do what", and a
	 * question answered with the same question.
	 */
	private static void botGuardTest() {
		expect(rt4.BotChat.isRude("hop retard get rekt or get fucked")
			&& rt4.BotChat.isRude("Hop Idiot")
			&& !rt4.BotChat.isRude("nice drop friend"),
			"bot-guard-test: the crude words are not recognised");
		expect(!rt4.BotChat.rudeAllowed(true, 0L, 900000L),
			"bot-guard-test: a private reply may carry a crude line");
		expect(rt4.BotChat.rudeAllowed(false, 0L, 900000L)
			&& !rt4.BotChat.rudeAllowed(false, 1000L, 61000L)
			&& rt4.BotChat.rudeAllowed(false, 1000L, 1000L + rt4.BotChat.RUDE_MS),
			"bot-guard-test: a public crude line is not held to one in fifteen minutes");
		expect(rt4.BotChat.sameWords("What are you doing today?", "what   are you doing today")
			&& !rt4.BotChat.sameWords("smashing cows friend", "what are you doing today"),
			"bot-guard-test: a copy of the player's line would be said");
		System.out.println("bot-guard-test rude=true private=false gap=" + rt4.BotChat.RUDE_MS
			+ " copy=true");
	}

	/**
	 * Step 638: the guards that keep the bot's chat honest, with no model and no world. The
	 * owner measured a bot that handed the player's own line back ("you are doing that you
	 * don't have an axe") and one that claimed "woodcutting nearly a level" with no axe.
	 */
	private static void botChatTest() {
		expect(rt4.BotBrain.parrots("you are doing that you don't have an axe",
			"You aren't doing that, you don't have an axe."),
			"bot-chat-test: the player's line came back as an answer");
		expect(!rt4.BotBrain.parrots("best one i found, no lag and the boys are here",
			"what are you doing today"),
			"bot-chat-test: a real answer reads as a copy of the question");
		expect(rt4.BotBrain.claimsSomethingElse("woodcutting nearly a level"),
			"bot-chat-test: a skill the bot is not doing was allowed");
		expect(!rt4.BotBrain.claimsSomethingElse("not much friend, what about you"),
			"bot-chat-test: a plain answer was taken for a skill claim");
		expect(!rt4.BotBrain.answers("you are doing that you don't have an axe",
			"You aren't doing that, you don't have an axe.", null),
			"bot-chat-test: a copied line was fit to send");
		expect(rt4.BotBrain.answers("sounds rough friend, gl with it", "you don't have an axe", null),
			"bot-chat-test: a real answer was not fit to send");
		expect("just chilling here what about you".equals(rt4.BotBrain.honestLine("Nick")),
			"bot-chat-test: the fallback claims work the bot is not doing");
		expect(!rt4.BotBrain.claimsSomethingElse(rt4.BotBrain.honestLine("Nick")),
			"bot-chat-test: the fallback names a skill");
		// Step 639: only a-z, 0-9 and the printable QWERTY symbols may be typed.
		// Step 701: per-person conversation history, the model prompt's roles, and a
		// follow-up answer when the player replies to the bot's own question.
		rt4.BotChat.clearConversations();
		rt4.BotChat.rememberHeard("Nicholas", "i am mining silver");
		rt4.BotChat.rememberReply("Nicholas", "what are you up to");
		final long second = rt4.BotChat.rememberHeard("Nicholas", "mining silver");
		rt4.BotChat.rememberHeard("Bob", "selling lobsters");
		final java.util.List<rt4.BotChat.Turn> turns = rt4.BotChat.conversation("nicholas");
		final java.util.List<rt4.BotChat.Turn> before = rt4.BotChat.conversationBefore("Nicholas", second);
		expect(turns.size() == 3 && turns.get(1).bot
				&& "what are you up to".equals(turns.get(1).text)
				&& before.size() == 2 && before.get(0).bot == false && before.get(1).bot
				&& rt4.BotChat.conversation("Bob").size() == 1,
			"bot-chat-test: the per-person conversation history is wrong");
		final String prompt = rt4.BotBrain.buildRequest("Nicholas", "mining silver", before, 1);
		expect(prompt.contains("\"role\":\"assistant\"")
				&& prompt.contains("\"content\":\"what are you up to\"")
				&& prompt.contains("Nicholas says to you: i am mining silver")
				&& prompt.indexOf("Nicholas says to you: mining silver")
					== prompt.lastIndexOf("Nicholas says to you: mining silver")
				&& !prompt.contains("selling lobsters"),
			"bot-chat-test: the model prompt lost the conversation or repeated the new line");
		expect("nice good luck with the mining".equals(
				rt4.BotBrain.reply("Nicholas", "mining silver", before)),
			"bot-chat-test: a short answer did not get a follow-up reply");
		expect("nice im just chilling here".equals(
				rt4.BotBrain.fallbackLine("Nicholas", "i just finished a long mining trip with the boys", before)),
			"bot-chat-test: a longer follow-up was not answered as a follow-up");
		expect("just chilling here what about you".equals(
				rt4.BotBrain.reply("Nicholas", "what about you", before)),
			"bot-chat-test: asking the bot back did not answer with its own job");
		rt4.BotChat.clearConversations();
		rt4.BotChat.rememberHeard("Nicholas", "what are you doing");
		rt4.BotChat.rememberReply("Nicholas", "just chilling here what about you");
		final long noMark = rt4.BotChat.rememberHeard("Nicholas", "mining silver");
		expect("nice good luck with the mining".equals(rt4.BotBrain.reply("Nicholas",
				"mining silver", rt4.BotChat.conversationBefore("Nicholas", noMark))),
			"bot-chat-test: a question whose mark clean() removed was not seen as a question");
		expect("just chilling here what about you".equals(rt4.BotBrain.fallbackLine("Bob", "hi", null)),
			"bot-chat-test: a first line lost the normal fallback");
		expect("hey, you?".equals(rt4.BotChat.chatText("hey, you?").toString()),
			"bot-chat-test: chat text did not keep its comma");
		expect("hey nice".equals(rt4.BotChat.safe("hey mate nice")),
			"bot-chat-test: mate was not removed from the line");
		expect("Looking,you?".equals(rt4.BotChat.withoutMate("Looking,mate,you?")),
			"bot-chat-test: mate with commas around it was not removed cleanly");
		expect(!rt4.BotBrain.claimsSomethingElse("nice good luck with the mining", "i am mining silver")
				&& rt4.BotBrain.claimsSomethingElse("im mining silver", "i am mining silver"),
			"bot-chat-test: the player's own skill was confused with the bot's job");
		expect(!rt4.BotBrain.answers("mining silver", "mining silver", null)
				&& !rt4.BotBrain.answers("what are you up to", "mining silver", before),
			"bot-chat-test: a copied or repeated line was fit to send");
		rt4.BotChat.clearConversations();
		final String typed = rt4.BotBrain.ascii("heyœwhat\u2019s up \u2013 nice");
		expect("heyoewhat's up - nice".equals(typed),
			"bot-chat-test: a unicode line was not flattened: " + typed);
		expect(typed.matches("[ -~]*"),
			"bot-chat-test: a character outside the keyboard survived");
		expect(rt4.BotChat.safe("hey there") != null && rt4.BotChat.safe("\u2603") == null,
			"bot-chat-test: the last gate did not stop a line that cannot be typed");
		// Step 869: "Good, you?" after the bot's own question, a challenge that the bot is
		// not really questing, and the rambling guard on a long model line.
		rt4.BotChat.clearConversations();
		rt4.BotChat.rememberHeard("Nicholas", "hi");
		rt4.BotChat.rememberReply("Nicholas", "hi how is it going");
		final long goodSeq = rt4.BotChat.rememberHeard("Nicholas", "Good, you?");
		final String goodReply = rt4.BotBrain.reply("Nicholas", "Good, you?",
			rt4.BotChat.conversationBefore("Nicholas", goodSeq));
		expect("im good what are you up to".equals(goodReply),
			"bot-chat-test: Good, you? got the wrong reply: " + goodReply);
		rt4.BotChat.clearConversations();
		rt4.BotChat.rememberHeard("Nicholas", "what are you doing");
		rt4.BotChat.rememberReply("Nicholas", "just chilling here what about you");
		final long wanderSeq = rt4.BotChat.rememberHeard("Nicholas", "You're wandering, you're not on a quest");
		final String wanderReply = rt4.BotBrain.reply("Nicholas", "You're wandering, you're not on a quest",
			rt4.BotChat.conversationBefore("Nicholas", wanderSeq));
		expect("fair enough just taking it easy".equals(wanderReply),
			"bot-chat-test: the wandering challenge got the wrong reply: " + wanderReply);
		expect(rt4.BotBrain.babbles("maybe i should get back to work or rest on my own what about you")
				&& rt4.BotBrain.babbles("no no no no")
				&& !rt4.BotBrain.babbles("fair enough just taking it easy")
				&& !rt4.BotBrain.answers("maybe i should get back to work or rest on my own what about you",
					"you are wandering", null),
			"bot-chat-test: the rambling guard let a long or repeated line through");
		expect("nice good luck with the mining".equals(rt4.BotBrain.followUp("mining silver", before))
				&& rt4.BotBrain.followUp("Walking where and why", before) == null,
			"bot-chat-test: a question of their own after the bot's question got a canned follow-up");
		// Step 870: "whatcha doing" and its brothers answer with the real job, and the
		// model's facts name it too.
		rt4.BotPlan.setDoingForTest("chopping a tree");
		final String chopReply = rt4.BotBrain.reply("Nicholas", "Whatcha doing", null);
		final String chopFacts = rt4.BotBrain.buildRequest("Nicholas", "hi", null, 1);
		rt4.BotPlan.setDoingForTest("doing the restless ghost quest");
		final String questReply = rt4.BotBrain.reply("Nicholas", "what u doing", null);
		final String questFacts = rt4.BotBrain.buildRequest("Nicholas", "hi", null, 1);
		rt4.BotPlan.setDoingForTest("starting");
		expect("chopping a tree what about you".equals(chopReply)
				&& "doing the restless ghost quest what about you".equals(questReply)
				&& chopFacts.contains("chopping a tree") && questFacts.contains("restless ghost quest"),
			"bot-chat-test: whatcha doing did not name the bot's real activity: "
				+ chopReply + " / " + questReply);
		// Step 930: factual questions are recognised and the prompt carries the real
		// quest, milestone, bag and level facts instead of only the current activity.
		expect(rt4.BotBrain.isQuestDoneQuestion("What quests have you completed")
				&& !rt4.BotBrain.isQuestDoneQuestion("what quest are you doing")
				&& rt4.BotBrain.isMilestoneDoneQuestion("which milestones have you finished")
				&& !rt4.BotBrain.isMilestoneDoneQuestion("how many milestones are left")
				&& "copper".equals(rt4.BotBrain.itemQuery("How many copper do you have right now"))
				&& "copper ore".equals(rt4.BotBrain.itemQuery("how much copper ore do you have"))
				&& rt4.BotBrain.itemQuery("what level is your mining") == null
				&& "mining".equals(rt4.BotBrain.skillQuery("what is your mining level"))
				&& chopFacts.contains("completed milestones") && chopFacts.contains("completed quests")
				&& chopFacts.contains("your bag holds") && chopFacts.contains("your levels"),
			"bot-chat-test: factual question handling or prompt facts are wrong");
		// Step 871: Bob's "Get yer own!" marks him as no quest giver, and his quest option
		// is recognised so it is not offered to him again.
		expect(rt4.BotThink.asksForQuest("Give me a quest!")
				&& !rt4.BotThink.asksForQuest("Have you anything to sell?")
				&& rt4.BotThink.refusesQuest("Get yer own!")
				&& rt4.BotThink.refusesQuest("I don't have any quests for you")
				&& !rt4.BotThink.refusesQuest("Yes, please."),
			"bot-chat-test: the quest refusal was not recognised");
		System.out.println("bot-chat-test parrot=true claim=true answer=true context=3 followup=true typed=" + typed
			+ " fallback=" + rt4.BotBrain.honestLine("Nick"));
	}
}
