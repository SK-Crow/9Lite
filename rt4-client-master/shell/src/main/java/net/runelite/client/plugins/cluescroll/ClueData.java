/*
 * 9Lite clue scroll data (generated - do not edit by hand).
 *
 * Written by tools/gen_clues.py from 2009scape's treasure trail handlers, which
 * are the only place these clues exist: the client cache has the scroll item and
 * nothing else. Each entry is one `register(...)` call in
 *
 *   EmoteCluePlugin.kt        the emote and the items the scroll asks for
 *   MapCluePlugin.kt          where the map leads
 *   CoordinateCluePlugin.java where the coordinate reading digs
 *
 * Re-run the generator after a server update:
 *
 *   python3 tools/gen_clues.py
 */
package net.runelite.client.plugins.cluescroll;

import java.util.HashMap;
import java.util.Map;

public final class ClueData {

	public enum Kind {
		EMOTE, MAP, COORDINATE
	}

	public static final class Clue {
		private final int id;
		private final Kind kind;
		private final String name;
		private final String level;
		private final String text;
		private final int[][] items;
		private final String emote;
		private final String commenceEmote;
		private final int x;
		private final int y;
		private final int plane;

		Clue(int id, Kind kind, String name, String level, String text, int[][] items,
			String emote, String commenceEmote, int x, int y, int plane) {
			this.id = id;
			this.kind = kind;
			this.name = name;
			this.level = level;
			this.text = text;
			this.items = items;
			this.emote = emote;
			this.commenceEmote = commenceEmote;
			this.x = x;
			this.y = y;
			this.plane = plane;
		}

		public int getId() { return id; }
		public Kind getKind() { return kind; }
		public String getName() { return name; }
		public String getLevel() { return level; }
		public String getText() { return text; }
		/** Emote clues: each element lists the item ids that satisfy one slot. */
		public int[][] getItems() { return items; }
		public String getEmote() { return emote; }
		public String getCommenceEmote() { return commenceEmote; }
		public int getX() { return x; }
		public int getY() { return y; }
		public int getPlane() { return plane; }
	}

	private static final Map<Integer, Clue> CLUES = new HashMap<>();

	private ClueData() {
	}

	/** The clue with this item id, or null. */
	public static Clue forId(int itemId) {
		return CLUES.get(itemId);
	}

	public static int size() {
		return CLUES.size();
	}

	private static void add(Clue clue) {
		CLUES.put(clue.getId(), clue);
	}

	static {
		add(new Clue(2677, Kind.EMOTE, "digsite-beckon", "MEDIUM", "Beckon in the Digsite, near the<br>eastern winch. Bow or curtsy<br>before you talk to me.<br>Equip a green gnome hat,<br>snakeskin boots and an<br>iron pickaxe.", new int[][]{{6328}, {1267}, {658}}, "BECKON", "BOW", 0, 0, 0));
		add(new Clue(2678, Kind.EMOTE, "tai-bwo-beckon", "MEDIUM", "Beckon in Tai Bwo<br>Wannai. Clap before<br>you talk to me.<br>Equip green<br>dragonhide chaps, a<br>ring of dueling and a<br>mithril medium helmet.", new int[][]{{1099}, {2552, 2554, 2556, 2558, 2560, 2562, 2564, 2566}, {1143}}, "BECKON", "CLAP", 0, 0, 0));
		add(new Clue(3540, Kind.EMOTE, "shilo-kiss", "HARD", "Blow a kiss between<br>the tables in Shilo<br>Village bank. Beware<br>of double agents!<br>Equip a blue mystic<br>hat, bone spear and<br>rune plate body.", new int[][]{{4089}, {5016}, {1127}}, "BLOW_KISS", "", 0, 0, 0));
		add(new Clue(2682, Kind.EMOTE, "legends-guild", "EASY", "Bow outside the entrance<br>to the Legends' Guild.<br>Equip iron platelegs, an<br>emerald amulet and an oak<br>longbow.", new int[][]{{1067}, {1696}, {845}}, "BOW", "", 0, 0, 0));
		add(new Clue(2679, Kind.EMOTE, "monkey-cage", "EASY", "Blow a raspberry at the<br>monkey cage in<br>Ardougne Zoo.<br>Equip a studded<br>leather body, bronze<br>platelegs and a normal<br>staff with no orb.", new int[][]{{1133}, {1075}, {1379}}, "RASPBERRY", "", 0, 0, 0));
		add(new Clue(2680, Kind.EMOTE, "keep-le-faye", "EASY", "Blow raspberries out<br>the entrance to Keep Le<br>Faye.<br>Equip a coif, an iron<br>platebody and leather<br>gloves.", new int[][]{{1169}, {1115}, {1059}}, "RASPBERRY", "", 0, 0, 0));
		add(new Clue(2683, Kind.EMOTE, "fishing-guild-blow", "HARD", "Blow a raspberry in the<br>Fishing Guild bank. Beware<br>of double agents!<br>Equip an elemental shield,<br>blue dragonhide chaps<br>and a rune warhammer.", new int[][]{{2890}, {2493}, {1347}}, "RASPBERRY", "", 0, 0, 0));
		add(new Clue(2684, Kind.EMOTE, "druid-circle-cheer", "EASY", "Cheer at the Druids'<br>Circle.<br>Equip a blue wizard<br>hat, a bronze<br>two-handed sword and<br>HAM boots.", new int[][]{{4310}, {579}, {1307}}, "CHEER", "", 0, 0, 0));
		add(new Clue(2685, Kind.EMOTE, "games-room-cheer", "EASY", "Cheer at the games<br>room.<br>Have nothing equipped<br>at all when you do.", new int[0][], "CHEER", "", 0, 0, 0));
		add(new Clue(2686, Kind.EMOTE, "barb-agility-cheer", "MEDIUM", "Cheer in the Barbarian<br>Agility Arena.<br>Headbang before you<br>talk to me.<br>Equip a steel plate<br>body, maple shortbow, and a wilderness<br>cape.", new int[][]{{1119}, {853}}, "CHEER", "", 0, 0, 0));
		add(new Clue(2687, Kind.EMOTE, "edge-gen-cheer", "MEDIUM", "Cheer in the Edgeville general<br>store. Dance<br>before you talk to me.<br>Equip a brown apron,<br>leather boots and<br>leather gloves.", new int[][]{{1757}, {1061}, {1059}}, "CHEER", "DANCE", 0, 0, 0));
		add(new Clue(2688, Kind.EMOTE, "ogre-pen-cheer", "MEDIUM", "Cheer in the Ogre Pen<br>in the Training Camp.<br>Show you are angry<br>before you talk to me.<br>Equip a green<br>dragonhide body and<br>chaps and a steel<br>square shield.", new int[][]{{1135}, {1099}, {1177}}, "CHEER", "ANGRY", 0, 0, 0));
		add(new Clue(2689, Kind.EMOTE, "exam-room-clap", "EASY", "Clap in the main exam room<br>in the Exam Centre.<br>Equip a white apron, green<br>gnome boots and leather<br>gloves.", new int[][]{{1005}, {628}, {1059}}, "CLAP", "", 0, 0, 0));
		add(new Clue(2690, Kind.EMOTE, "wizard-tower-clap", "EASY", "Clap on the causeway to the<br>Wizards' Tower.<br>Equip an iron medium<br>helmet, emerald ring and a<br>white apron.", new int[][]{{1137}, {1639}, {1005}}, "CLAP", "", 0, 0, 0));
		add(new Clue(2691, Kind.EMOTE, "ardgoune-mill-clap", "EASY", "Clap on the top level of the<br>mill, north of East Ardougne.<br>Equip a blue gnome robe top,<br>HAM robe bottom and an<br>unenchanted tiara.", new int[][]{{640}, {4300}, {5525}}, "CLAP", "", 0, 0, 0));
		add(new Clue(2692, Kind.EMOTE, "seers-court-clap", "MEDIUM", "Clap in Seers court house.<br>Spin before you talk to me.<br>Equip an adamant halberd,<br>blue mystic robe bottom and<br>a diamond ring.", new int[][]{{3200}, {4093}, {1643}}, "CLAP", "SPIN", 0, 0, 0));
		add(new Clue(2693, Kind.EMOTE, "catherby-range-cry", "MEDIUM", "Cry in the Catherby<br>Ranging shop. Bow before you talk to me.<br>Equip blue gnome<br>boots, a hard leather<br>body and an<br>unblessed silver<br>sickle.", new int[][]{{630}, {1131}, {2961}}, "CRY", "BOW", 0, 0, 0));
		add(new Clue(2694, Kind.EMOTE, "catherby-shore-cry", "MEDIUM", "Cry on the shore of<br>Catherby beach.<br>Laugh before you talk to me.<br>Equip an adamant sq<br>shield, a bone dagger<br>and mithril platebody.", new int[][]{{1183}, {8872}, {1121}}, "CRY", "LAUGH", 0, 0, 0));
		add(new Clue(2695, Kind.EMOTE, "draynor-cross-dance", "EASY", "Dance at the<br>crossroads north of<br>Draynor.<br>Equip an iron chain<br>body, a sapphire ring<br>and a longbow.", new int[][]{{1101}, {1637}, {839}}, "DANCE", "", 0, 0, 0));
		add(new Clue(2696, Kind.EMOTE, "fally-party-dance", "EASY", "Dance in the Party<br>Room.<br>Equip a steel full<br>helmet, steel<br>platebody and an iron<br>plateskirt.", new int[][]{{1157}, {1119}, {1081}}, "DANCE", "", 0, 0, 0));
		add(new Clue(2697, Kind.EMOTE, "fish-guild-jig", "EASY", "Dance a jig by the<br>entrance to the<br>Fishing Guild.<br>Equip an emerald ring,<br>a sapphire amulet,<br>and a bronze chain<br>body.", new int[][]{{1639}, {1694}, {1103}}, "JIG", "", 0, 0, 0));
		add(new Clue(2698, Kind.EMOTE, "lumb-shack-dance", "EASY", "Dance in<br>the shack in Lumbridge Swamp.<br>Equip a bronze<br>dagger, iron full helmet<br>and a gold ring.", new int[][]{{1205}, {1153}, {1635}}, "DANCE", "", 0, 0, 0));
		add(new Clue(2699, Kind.EMOTE, "lumb-cave-dance", "MEDIUM", "Dance in the dark<br>cave beneath<br>Lumbridge Swamp.<br>Blow a kiss before<br>you talk to me.<br>Equip an air staff,<br>bronze full helm and<br>an amulet of power.", new int[][]{{1381}, {1155}, {1731}}, "DANCE", "BLOW_KISS", 0, 0, 0));
		add(new Clue(2700, Kind.EMOTE, "shantay-guild-jig", "MEDIUM", "Dance a jig under<br>Shantay's Awning.<br>Bow before you talk to<br>me.<br>Equip a pointed blue<br>snail helmet, an air<br>staff and a bronze<br>square shield.", new int[][]{{3343}, {1381}, {1173}}, "JIG", "BOW", 0, 0, 0));
		add(new Clue(2701, Kind.EMOTE, "cat-entrance-dance", "HARD", "Dance at the<br>cat doored pyramid in<br>Sophanem. Beware of double agents!<br>Equip a ring of life<br>an uncharged amulet of glory<br>and an adamant two handed sword.", new int[][]{{2570}, {1704}, {1317}}, "DANCE", "", 0, 0, 0));
		add(new Clue(2702, Kind.EMOTE, "al-kharid-headbang", "EASY", "Headbang in the mine north of Al<br>Kharid.<br>Equip a desert shirt, leather gloves and<br>leather boots.", new int[][]{{1833}, {1059}, {1061}}, "HEADBANG", "", 0, 0, 0));
		add(new Clue(2703, Kind.EMOTE, "beehive-jump", "EASY", "Jump for joy at the beehives.<br>Equip a desert shirt, green<br>gnome robe bottoms and a<br>steel axe.", new int[][]{{1833}, {648}, {1353}}, "JUMP_FOR_JOY", "", 0, 0, 0));
		add(new Clue(2704, Kind.EMOTE, "yanille-jump", "MEDIUM", "Jump for joy in Yanille<br>bank. Dance a jig before you<br>talk to me.<br>Equip a brown apron,<br>adamantite medium helmet<br>and snakeskin chaps.", new int[][]{{1757}, {1145}, {6324}}, "JUMP_FOR_JOY", "JIG", 0, 0, 0));
		add(new Clue(2705, Kind.EMOTE, "tzhaar-jump", "MEDIUM", "Jump for joy in the TzHaar<br>sword shop. Shrug before you<br>talk to me.<br>Equip a Steel longsword,<br>Blue D'hide body and blue<br>mystic gloves.", new int[][]{{1295}, {2499}, {4095}}, "JUMP_FOR_JOY", "SHRUG", 0, 0, 0));
		add(new Clue(2706, Kind.EMOTE, "jokul-tent-laugh", "HARD", "Laugh in the Jokul's tent in the<br>Mountain Camp.<br>Beware of double agents! Equip a<br>rune full helmet, blue dragonhide<br>chaps and a fire battlestaff.", new int[][]{{1163}, {2493}, {1393}}, "LAUGH", "", 0, 0, 0));
		add(new Clue(2707, Kind.EMOTE, "limestone-mine-panic", "EASY", "Panic in the<br>Limestone Mine.<br>Equip bronze<br>platelegs, a steel<br>pickaxe and a steel<br>medium helmet.", new int[][]{{1075}, {1269}, {1141}}, "PANIC", "", 0, 0, 0));
		add(new Clue(2708, Kind.EMOTE, "fish-trawler-panic", "EASY", "Panic on the pier<br>where you catch the<br>Fishing trawler.<br>Have nothing equipped<br>at all when you do.", new int[0][], "PANIC", "", 0, 0, 0));
		add(new Clue(2710, Kind.EMOTE, "banana-salute", "HARD", "Salute in the banana<br>plantation. Beware of<br>double agents!<br>Equip a diamond ring,<br>amulet of power, and nothing on<br>your chest or legs.", new int[][]{{1643}, {1731}}, "SALUTE", "", 0, 0, 0));
		add(new Clue(2711, Kind.EMOTE, "rimmington-shrug", "EASY", "Shrug in the mine near<br>Rimmington.<br>Equip a gold<br>necklace, a gold ring<br>and a bronze spear.", new int[][]{{1654}, {1635}, {1237}}, "SHRUG", "", 0, 0, 0));
		add(new Clue(2712, Kind.EMOTE, "catherby-shrug", "MEDIUM", "Shrug in Catherby<br>bank. Yawn before<br>you talk to me.<br>Equip a maple<br>longbow, green d'hide<br>chaps and an iron<br>med helm.", new int[][]{{851}, {1099}, {1137}}, "SHRUG", "YAWN", 0, 0, 0));
		add(new Clue(2713, Kind.EMOTE, "zammy-altar-shrug", "HARD", "Shrug in the Zamorak temple found<br>in the Eastern Wilderness.<br>Beware of double agents!<br>Equip rune plate legs, an iron<br>platebody and blue dragonhide<br>vambraces.", new int[][]{{1079}, {1115}, {2487}}, "SHRUG", "", 0, 0, 0));
		add(new Clue(2716, Kind.EMOTE, "rimmington-cross-spin", "EASY", "Spin at the crossroads<br>north of Rimmington.<br>Equip a green gnome<br>hat, cream gnome top<br>and leather chaps.", new int[][]{{658}, {642}, {1095}}, "SPIN", "", 0, 0, 0));
		add(new Clue(2719, Kind.EMOTE, "draynor-manor-spin", "EASY", "Spin in the Draynor<br>Manor by the fountain.<br>Equip an iron<br>platebody, studded<br>leather chaps and a<br>bronze full helmet.", new int[][]{{1115}, {1097}, {1155}}, "SPIN", "", 0, 0, 0));
		add(new Clue(2722, Kind.EMOTE, "varrock-court-spin", "EASY", "Spin in the Varrock<br>Castle courtyard.<br>Equip a black axe, a<br>coif and a ruby ring.", new int[][]{{1361}, {1169}, {1641}}, "SPIN", "", 0, 0, 0));
		add(new Clue(2723, Kind.EMOTE, "barb-bridge-spin", "MEDIUM", "Spin on the bridge by<br>the Barbarian Village.<br>Salute before you talk<br>to me.<br>Equip purple gloves, a<br>steel kiteshield and a<br>mithril full helmet.", new int[][]{{2942}, {1193}, {1159}}, "SPIN", "SALUTE", 0, 0, 0));
		add(new Clue(2725, Kind.EMOTE, "lumb-wheat-think", "EASY", "Think in middle of the<br>wheat field by the<br>lumbridge mill.<br>Equip a blue gnome<br> robetop, a turquoise<br> gnome robe bottom<br>and an oak shortbow.", new int[][]{{640}, {654}, {843}}, "THINK", "", 0, 0, 0));
		add(new Clue(2727, Kind.EMOTE, "observatory-think", "MEDIUM", "Think in the centre of<br>the Observatory. Spin<br>before you talk to me.<br>Equip a mithril chain<br>body, green<br>dragonhide chaps and<br>a ruby amulet.", new int[][]{{1109}, {1099}, {1698}}, "THINK", "SPIN", 0, 0, 0));
		add(new Clue(2729, Kind.EMOTE, "lumber-wave", "EASY", "Wave along the south fence of<br>the Lumber Yard.<br>Equip a hard leather body,<br>leather chaps and a<br>bronze axe.", new int[][]{{1131}, {1095}, {1351}}, "WAVE", "", 0, 0, 0));
		add(new Clue(2731, Kind.EMOTE, "fally-gem-wave", "EASY", "Wave in the Falador<br>gem store.<br>Equip a Mithril pickaxe,<br>Black platebody and<br>an Iron Kiteshield.", new int[][]{{1273}, {1125}, {1191}}, "WAVE", "", 0, 0, 0));
		add(new Clue(2733, Kind.EMOTE, "mudskipper-wave", "EASY", "Wave on Mudskipper Point.<br>Equip a black cape, leather<br>chaps and a steel mace.", new int[][]{{1019}, {1095}, {1424}}, "WAVE", "", 0, 0, 0));
		add(new Clue(2735, Kind.EMOTE, "varrock-library-yawn", "EASY", "Yawn in the Varrock<br>library.<br>Equip a green gnome<br>robe top, HAM robe<br>bottom and an iron<br>warhammer.", new int[][]{{638}, {4300}, {1335}}, "YAWN", "", 0, 0, 0));
		add(new Clue(2737, Kind.EMOTE, "draynor-market-yawn", "EASY", "Yawn in Draynor<br>Marketplace.<br>Equip studded leather<br>chaps, an iron<br>kiteshield and a steel<br>longsword.", new int[][]{{1097}, {1191}, {1295}}, "YAWN", "", 0, 0, 0));
		add(new Clue(2739, Kind.EMOTE, "castle-wars-yawn", "MEDIUM", "Yawn in the Castle<br>Wars lobby. Shrug<br>before you talk to me.<br>Equip ruby amulet, a<br>mithril scimitar and a<br>Wilderness cape.", new int[][]{{1698}, {1329}}, "YAWN", "SHRUG", 0, 0, 0));
		add(new Clue(2741, Kind.EMOTE, "rogue-gen-yawn", "HARD", "Yawn in the rogues'<br>general store. Beware<br>of double agents!<br>Equip an adamant<br>square shield, blue<br>dragon vambraces<br>and a rune pickaxe.", new int[][]{{1183}, {2487}, {1275}}, "YAWN", "", 0, 0, 0));
		add(new Clue(2743, Kind.MAP, "mcgruber-crate", "MEDIUM", "", new int[0][], "", "", 2658, 3488, 0));
		add(new Clue(2747, Kind.MAP, "ardy-crate", "MEDIUM", "", new int[0][], "", "", 2565, 3248, 0));
		add(new Clue(2773, Kind.MAP, "wildy-crate", "HARD", "", new int[0][], "", "", 3026, 3628, 0));
		add(new Clue(2774, Kind.MAP, "goblin-crate", "HARD", "", new int[0][], "", "", 2457, 3182, 0));
		add(new Clue(2776, Kind.MAP, "miscellania-dig", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2778, Kind.MAP, "crafting-guild-dig", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2745, Kind.MAP, "wizard-tower-dig", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2805, Kind.MAP, "east-dig", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2780, Kind.MAP, "rimmington", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2782, Kind.MAP, "west-ardy", "HARD", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2783, Kind.MAP, "yanille", "HARD", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2785, Kind.MAP, "mcgruber", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2786, Kind.MAP, "falador-stone", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2788, Kind.MAP, "champions-guild", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2790, Kind.MAP, "falador-statue", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2792, Kind.MAP, "varrock-mine", "EASY", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2793, Kind.MAP, "khazard-altar", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2794, Kind.MAP, "light-house", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2796, Kind.MAP, "north-seers", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2797, Kind.MAP, "legends-guild", "HARD", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2799, Kind.MAP, "wilderness", "HARD", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2801, Kind.MAP, "draynor", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(2803, Kind.MAP, "abandoned-mine", "MEDIUM", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(3536, Kind.MAP, "ranging-guild-dig", "HARD", "", new int[0][], "", "", 0, 0, 0));
		add(new Clue(3538, Kind.MAP, "lumberyard-crate", "HARD", "", new int[0][], "", "", 3309, 3503, 0));
		add(new Clue(2807, Kind.COORDINATE, "tree-gnome-coord", "MEDIUM", "00 degrees 05 minutes south\n01 degrees 13 minutes east", new int[0][], "", "", 2478, 3158, 0));
		add(new Clue(2809, Kind.COORDINATE, "karamja-coord", "MEDIUM", "00 degrees 13 minutes south\n13 degrees 58 minutes east", new int[0][], "", "", 2888, 3153, 0));
		add(new Clue(2811, Kind.COORDINATE, "brimhaven-coord", "MEDIUM", "00 degrees 18 minutes south\n09 degrees 28 minutes east", new int[0][], "", "", 2743, 3151, 0));
		add(new Clue(2813, Kind.COORDINATE, "lumbridge-swamp-coord", "MEDIUM", "00 degrees 20 minutes south\n23 degrees 15 minutes east", new int[0][], "", "", 3183, 3151, 0));
		add(new Clue(2815, Kind.COORDINATE, "zanaris-shed-coord", "MEDIUM", "00 degrees 30 minutes north\n24 degrees 16 minutes east", new int[0][], "", "", 3217, 3178, 0));
		add(new Clue(2817, Kind.COORDINATE, "port-sarim-coord", "MEDIUM", "00 degrees 31 minutes south\n17 degrees 43 minutes east", new int[0][], "", "", 3007, 3145, 0));
		add(new Clue(2819, Kind.COORDINATE, "musa-point-coord", "MEDIUM", "01 degrees 18 minutes south\n14 degrees 15 minutes east", new int[0][], "", "", 2896, 3119, 0));
		add(new Clue(2821, Kind.COORDINATE, "moss-giant-coord", "MEDIUM", "01 degrees 26 minutes north\n08 degrees 01 minutes east", new int[0][], "", "", 2696, 3206, 0));
		add(new Clue(2823, Kind.COORDINATE, "hazelmere-coord", "MEDIUM", "01 degrees 35 minutes south\n07 degrees 28 minutes east", new int[0][], "", "", 2680, 3111, 0));
		add(new Clue(2825, Kind.COORDINATE, "uzer-coord", "MEDIUM", "02 degrees 43 minutes south\n33 degrees 26 minutes east", new int[0][], "", "", 3510, 3075, 0));
		add(new Clue(2827, Kind.COORDINATE, "ham-coord", "MEDIUM", "02 degrees 48 minutes north\n22 degrees 30 minutes east", new int[0][], "", "", 3161, 3251, 0));
		add(new Clue(2829, Kind.COORDINATE, "ardy-zoo-coord", "MEDIUM", "02 degrees 50 minutes north\n06 degrees 20 minutes east", new int[0][], "", "", 2644, 3251, 0));
		add(new Clue(2831, Kind.COORDINATE, "nature-altar-coord", "HARD", "03 degrees 35 minutes south\n13 degrees 35 minutes east", new int[0][], "", "", 2874, 3047, 0));
		add(new Clue(2833, Kind.COORDINATE, "shilo-mine-coord", "MEDIUM", "04 degrees 00 minutes south\n12 degrees 46 minutes east", new int[0][], "", "", 2849, 3033, 0));
		add(new Clue(2835, Kind.COORDINATE, "bedapin-camp-coord", "HARD", "03 degrees 45 minutes south\n22 degrees 45 minutes east", new int[0][], "", "", 3168, 3041, 0));
		add(new Clue(2839, Kind.COORDINATE, "crandor-coord", "MEDIUM", "04 degrees 13 minutes north\n12 degrees 45 minutes east", new int[0][], "", "", 2848, 3297, 0));
		add(new Clue(2841, Kind.COORDINATE, "champions-guild-coord", "MEDIUM", "05 degrees 43 minutes north\n23 degrees 05 minutes east", new int[0][], "", "", 3179, 3343, 0));
		add(new Clue(2843, Kind.COORDINATE, "cairn-island-coord", "HARD", "05 degrees 50 minutes south\n10 degrees 05 minutes east", new int[0][], "", "", 2764, 2974, 0));
		add(new Clue(2845, Kind.COORDINATE, "bandit-camp-coord", "HARD", "06 degrees 00 minutes south\n21 degrees 48 minutes east", new int[0][], "", "", 3139, 2969, 0));
		add(new Clue(2849, Kind.COORDINATE, "three-ponds-coord", "MEDIUM", "06 degrees 31 minutes north\n01 degrees 46 minutes west", new int[0][], "", "", 2383, 3369, 0));
		add(new Clue(2851, Kind.COORDINATE, "draynor-manor-coord", "MEDIUM", "06 degrees 58 minutes north\n21 degrees 16 minutes east", new int[0][], "", "", 3120, 3384, 0));
		add(new Clue(2853, Kind.COORDINATE, "nature-spirit-coord", "MEDIUM", "07 degrees 05 minutes north\n30 degrees 56 minutes east", new int[0][], "", "", 3430, 3388, 0));
		add(new Clue(2855, Kind.COORDINATE, "southeast-taverly-coord", "MEDIUM", "07 degrees 33 minutes north\n15 degrees 00 minutes east", new int[0][], "", "", 2920, 3404, 0));
		add(new Clue(2856, Kind.COORDINATE, "swamp-coord", "HARD", "08 degrees 03 minutes north\n31 degrees 16 minutes east", new int[0][], "", "", 3441, 3419, 0));
		add(new Clue(2857, Kind.COORDINATE, "feldip-coord", "MEDIUM", "08 degrees 11 minutes south\n4 degrees 48 minutes east", new int[0][], "", "", 2593, 2899, 0));
		add(new Clue(2858, Kind.COORDINATE, "gnome-terribirds-coord", "MEDIUM", "08 degrees 33 minutes north\n01 degrees 39 minutes west", new int[0][], "", "", 2387, 3435, 0));
		add(new Clue(3490, Kind.COORDINATE, "north-gnome-terribirds-coord", "MEDIUM", "09 degrees 35 minutes north\n01 degrees 50 minutes west", new int[0][], "", "", 2382, 3467, 0));
		add(new Clue(3491, Kind.COORDINATE, "ice-mountain-coord", "MEDIUM", "09 degrees 48 minutes north\n17 degrees 39 minutes east", new int[0][], "", "", 3006, 3475, 0));
		add(new Clue(3492, Kind.COORDINATE, "coal-line-coord", "MEDIUM", "10 degrees 45 minutes north\n04 degrees 31 minutes east", new int[0][], "", "", 2585, 3505, 0));
		add(new Clue(3493, Kind.COORDINATE, "slayer-tower-coord", "MEDIUM", "11 degrees 03 minutes north\n31 degrees 20 minutes east", new int[0][], "", "", 3442, 3515, 0));
		add(new Clue(3494, Kind.COORDINATE, "gnome-stronghold-coord", "MEDIUM", "11 degrees 05 minutes north\n00 degrees 45 minutes west", new int[0][], "", "", 2416, 3515, 0));
		add(new Clue(3495, Kind.COORDINATE, "eagles-peak-coord", "MEDIUM", "11 degrees 33 minutes north\n02 degrees 24 minutes west", new int[0][], "", "", 2362, 3531, 0));
		add(new Clue(3496, Kind.COORDINATE, "burthorpe-coord", "MEDIUM", "11 degrees 41 minutes north\n14 degrees 58 minutes east", new int[0][], "", "", 2920, 3534, 0));
		add(new Clue(3497, Kind.COORDINATE, "fenkenstrain-castle-coord", "MEDIUM", "12 degrees 28 minutes north\n34 degrees 37 minutes east", new int[0][], "", "", 3548, 3559, 0));
		add(new Clue(3498, Kind.COORDINATE, "lvl-11-wildy-coord", "HARD", "13 degrees 46 minutes north\n21 degrees 01 minutes east", new int[0][], "", "", 3113, 3602, 0));
		add(new Clue(3499, Kind.COORDINATE, "swaying-tree-coord", "MEDIUM", "14 degrees 54 minutes north\n9 degrees 13 minutes east", new int[0][], "", "", 2735, 3639, 0));
		add(new Clue(3500, Kind.COORDINATE, "rellekka-coord", "MEDIUM", "15 degrees 22 minutes north\n07 degrees 31 minutes east", new int[0][], "", "", 2680, 3652, 0));
		add(new Clue(3501, Kind.COORDINATE, "trollheim-coord", "HARD", "16 degrees 03 minutes north\n14 degrees 07 minutes east", new int[0][], "", "", 2892, 3674, 0));
		add(new Clue(3502, Kind.COORDINATE, "graveyard-wildy-coord", "HARD", "16 degrees 07 minutes north\n22 degrees 45 minutes east", new int[0][], "", "", 3229, 3687, 0));
		add(new Clue(3503, Kind.COORDINATE, "troll-stronghold-coord", "HARD", "16 degrees 31 minutes north\n12 degrees 54 minutes east", new int[0][], "", "", 2853, 3689, 0));
		add(new Clue(3504, Kind.COORDINATE, "level-22-wildy-coord", "HARD", "16 degrees 35 minutes north\n27 degrees 01 minutes east", new int[0][], "", "", 3304, 3692, 0));
		add(new Clue(3505, Kind.COORDINATE, "bandit-camp-coord", "HARD", "16 degrees 43 minutes north\n19 degrees 13 minutes east", new int[0][], "", "", 3055, 3696, 0));
		add(new Clue(3506, Kind.COORDINATE, "level-23-wildy-coord", "HARD", "16 degrees 43 minutes north\n26 degrees 56 minutes east", new int[0][], "", "", 3302, 3696, 0));
		add(new Clue(3507, Kind.COORDINATE, "northeast-rellekka-coord", "HARD", "17 degrees 50 minutes north\n08 degrees 30 minutes east", new int[0][], "", "", 2711, 3732, 0));
		add(new Clue(3508, Kind.COORDINATE, "level-29-wildy-coord", "HARD", "18 degrees 22 minutes north\n16 degrees 33 minutes east", new int[0][], "", "", 2970, 3749, 0));
		add(new Clue(3509, Kind.COORDINATE, "level-31-wildy-coord", "HARD", "18 degrees 50 minutes north\n20 degrees 26 minutes east", new int[0][], "", "", 3034, 3804, 0));
		add(new Clue(3510, Kind.COORDINATE, "level-35-wildy-coord", "HARD", "19 degrees 43 minutes north\n25 degrees 07 minutes east", new int[0][], "", "", 3244, 3792, 0));
		add(new Clue(3512, Kind.COORDINATE, "level-36-wildy-coord", "HARD", "20 degrees 05 minutes north\n21 degrees 52 minutes east", new int[0][], "", "", 3139, 3803, 0));
		add(new Clue(3513, Kind.COORDINATE, "kbd-wildy-coord", "HARD", "21 degrees 24 minutes north\n17 degrees 54 minutes east", new int[0][], "", "", 3014, 3847, 0));
		add(new Clue(3514, Kind.COORDINATE, "chaos-temple-wildy-coord", "HARD", "20 degrees 33 minutes north\n15 degrees 48 minutes east", new int[0][], "", "", 2946, 3818, 0));
		add(new Clue(3515, Kind.COORDINATE, "rune-rocks-wildy-coord", "HARD", "22 degrees 35 minutes north\n19 degrees 18 minutes east", new int[0][], "", "", 3059, 3884, 0));
		add(new Clue(3516, Kind.COORDINATE, "demonic-ruins-wildy-coord", "HARD", "22 degrees 45 minutes north\n26 degrees 33 minutes east", new int[0][], "", "", 3290, 3889, 0));
		add(new Clue(3518, Kind.COORDINATE, "rogues-castle-coord", "HARD", "24 degrees 24 minutes north\n26 degrees 24 minutes east", new int[0][], "", "", 3285, 3943, 0));
		add(new Clue(3520, Kind.COORDINATE, "wildy-lever-coord", "HARD", "24 degrees 56 minutes north\n22 degrees 28 minutes east", new int[0][], "", "", 3158, 3958, 0));
		add(new Clue(3522, Kind.COORDINATE, "pirates-hideout-coord", "HARD", "24 degrees 58 minutes north\n18 degrees 43 minutes east", new int[0][], "", "", 3040, 3961, 0));
		add(new Clue(3524, Kind.COORDINATE, "agility-wildy-coord", "HARD", "25 degrees 03 minutes north\n17 degrees 05 minutes east", new int[0][], "", "", 2987, 3964, 0));
		add(new Clue(3525, Kind.COORDINATE, "axe-hut-coord", "HARD", "25 degrees 03 minutes north\n23 degrees 24 minutes east", new int[0][], "", "", 3190, 3963, 0));
	}
}
