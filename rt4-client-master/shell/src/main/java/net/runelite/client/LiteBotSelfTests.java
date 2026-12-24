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
		System.out.println("bot-reach-test wide=true water=false step=true solid=true");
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
		expect(rt4.BotGear.gearTableSizeForTest() > 3000,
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
		System.out.println("bot-gear-test table=" + rt4.BotGear.gearTableSizeForTest()
			+ " whip=4151 over=1291 bag=4151 downgrade=-1 armour=1127 twohanded=1319:-1 shield=1201:-1");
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
		System.out.println("bot-chat-test parrot=true claim=true answer=true context=3 followup=true typed=" + typed
			+ " fallback=" + rt4.BotBrain.honestLine("Nick"));
	}
}
