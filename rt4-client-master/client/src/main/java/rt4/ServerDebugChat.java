package rt4;

/**
 * 9Lite: drops the server's own debug dumps from the chat box.
 *
 * <p>A 2009scape account with the {@code debug} attribute (the {@code ::debug}
 * command sets it, and it is saved with the account) is answered with the
 * server's packet dumps, sent as ordinary game messages: a header line such as
 * {@code [IF ACTION]--------------------------}, three or four body lines, and a
 * dashed line to close the block. {@code [SCENERY INTERACT]}, {@code [NPC
 * INTERACT]}, {@code [ITEM INTERACT]}, {@code [WALK ACTION]} and the rest of
 * {@code PacketProcessor} print the same way. None of it is a game message, and
 * a player has no use for it, so the client drops it before the chat box (and
 * before the shell's chat filters) ever sees it.</p>
 *
 * <p>Only a *block* is dropped wholesale. A header with text after it - the
 * one-line dumps such as {@code [SCENERY INTERACT] NULL OPTION} - drops that one
 * line and nothing else, because no closing separator follows it and treating it
 * as a block start would swallow the game messages after it. Inside a block a
 * line is only dropped if it is a separator or one of the dump's own labels; any
 * other line ends the block and is shown, so a missing separator cannot hide
 * real chat.</p>
 *
 * <p>Not every debug line comes in a block. The interaction handlers print bare
 * lines with no header and no separator - {@code Handler=SmithingPlugin, used
 * item=Item id=2349, ...} from {@code UseWithHandler}, {@code Received
 * interaction request Smelt} and {@code Option handler being used=...} from
 * {@code InteractPlugin} - and those used to reach the chat box because there was
 * no bracket for the block rule to match. They are recognised by their own
 * prefixes instead ({@link #PLAIN}), and the one family that spans lines
 * ({@code Unhandled use with interaction:} followed by {@code Used:} and
 * {@code With:}) is closed again by the first line that is not one of its two
 * follow-ups, so it cannot swallow real chat either.</p>
 *
 * <p>Our own sessions need these dumps, so {@code -D9lite.serverDebugChat=true}
 * turns the filter off. It is off for everyone else.</p>
 */
public final class ServerDebugChat {

	/** Set with -D9lite.serverDebugChat=true to show the server's dumps again. */
	private static final boolean SHOW = Boolean.getBoolean("9lite.serverDebugChat");

	/** Header line of a dump block, without its trailing dashes. */
	private static final java.util.Set<String> HEADS = new java.util.HashSet<>(java.util.Arrays.asList(
		"if action", "scenery interact", "npc interact", "item interact",
		"scenery", "npc", "item", "walk action", "continue opt",
		"mime_debug", "antimacro", "holidayrandom", "cropgrowth"));

	/** Labels a dump body line starts with; anything else ends the block. */
	private static final java.util.Set<String> BODY = new java.util.HashSet<>(java.util.Arrays.asList(
		"id:", "loc:", "dir:", "option:", "wrapperid:", "spawnloc:", "iface:", "slot:",
		"rcm index:", "itemid:", "player:", "object:", "type:", "action:", "opt:",
		"index:", "npc:"));

	/**
	 * Lines the server's interaction handlers print on their own, with no header and
	 * no closing separator. Each is distinctive enough that real chat cannot start
	 * with it; a plain wait-on-the-world message such as "You have ..." is
	 * deliberately absent even though one debug call site uses that wording, because
	 * the wording is common in real game messages.
	 */
	private static final String[] PLAIN = {
		// UseWithHandler and InteractPlugin: every item-on-something interaction.
		"handler=", "used with=", "received interaction request ", "option handler being used=",
		"using item handler ", "option is: ", "unhandled option: ", "take option used",
		"hit: ", "using wrist appearance id ", "inventory slot ", "unhandled",
		// The rest of the vocabulary Player.debug is used for around the world: a
		// scenery or item lookup gone wrong, a handler that fell through, a pulse
		// or bot scheduling line, a dump body line that arrived with no block.
		"activated ", "adjusting attack style", "animation id: ", "graphic id: ",
		"interface id: ", "child id: ", "child: ", "applied frozen immunity for ",
		"debug: penalty time left", "error: object not found", "error! type is null",
		"glove charges: ", "handled in branch", "house location: ", "offset: ", "lever: ",
		"varbit: ", "wrapperid: ", "id: ", "invalid beacon state", "invalid component id [id=",
		"missing door config for ", "penguin spawned at:", "unknown bank menu opcode",
		"unknown deposit box menu opcode", "unknown inventory menu opcode", "syntax error: ",
		"trying to handle ball", "unhandled emote for button id - ", "botscript running?",
		"interaction running? ", "delayed? ", "pm pulse running? ",
	};

	/** The two lines that follow "Unhandled use with interaction:". */
	private static final String[] UNHANDLED_FOLLOW = {"used: ", "with: "};

	/** Follow-up lines still expected after that opener, or 0 when it is not open. */
	private static int unhandledLines;

	/** Lines of the current block already dropped, so a runaway block cannot hide real chat. */
	private static int blockLines;

	/** Whether a block is open right now. */
	private static boolean inBlock;

	private ServerDebugChat() {
	}

	/**
	 * Whether a game message is part of the server's debug output and should not
	 * reach the chat box. Only plain game messages (type 0) are considered.
	 */
	public static boolean hide(int type, String message) {
		if (SHOW || type != 0 || message == null) {
			return false;
		}
		final String text = message.trim();
		if (text.isEmpty()) {
			return false;
		}
		if (inBlock) {
			if (isSeparator(text)) {
				end();
				return true;
			}
			if (blockLines < 8 && startsWithAny(text, BODY)) {
				blockLines++;
				return true;
			}
			// Not part of the dump after all: the block was never closed, so the
			// line after it is real chat and has to be shown.
			end();
			return false;
		}
		final String lowerText = text.toLowerCase(java.util.Locale.ROOT);
		if (unhandledLines > 0) {
			if (startsWithAnyOf(lowerText, UNHANDLED_FOLLOW)) {
				unhandledLines--;
				return true;
			}
			// Not one of its follow-ups: the family is over and this line is real chat.
			unhandledLines = 0;
		}
		if (lowerText.startsWith("unhandled use with interaction:")) {
			unhandledLines = UNHANDLED_FOLLOW.length;
			return true;
		}
		if (startsWithAnyOf(lowerText, PLAIN)) {
			return true;
		}
		if (text.charAt(0) != '[') {
			return false;
		}
		final int close = text.indexOf(']');
		if (close < 0 || close > 24) {
			return false;
		}
		final String head = text.substring(1, close).trim().toLowerCase(java.util.Locale.ROOT);
		if (!HEADS.contains(head)) {
			return false;
		}
		final String rest = text.substring(close + 1).replace("-", "").trim();
		if (rest.isEmpty()) {
			// "[IF ACTION]--------------------------": a block follows.
			inBlock = true;
			blockLines = 0;
		}
		// Either way the header itself is dropped. A header with text after it is
		// a one-line dump with no block behind it.
		return true;
	}

	/** Forgets any open block; called when the client leaves the world. */
	public static void reset() {
		end();
	}

	private static void end() {
		inBlock = false;
		blockLines = 0;
		unhandledLines = 0;
	}

	/**
	 * A dump's closing line: nothing but one repeated punctuation character, a dash
	 * for most blocks and an equals sign for a few ({@code ====...} in
	 * {@code PacketProcessor}'s scenery dump).
	 */
	private static boolean isSeparator(String text) {
		if (text.length() < 8) {
			return false;
		}
		final char rule = text.charAt(0);
		if (rule != '-' && rule != '=') {
			return false;
		}
		for (int i = 1; i < text.length(); i++) {
			if (text.charAt(i) != rule) {
				return false;
			}
		}
		return true;
	}

	/** Prefix test for a small array; {@code text} must already be lower case. */
	private static boolean startsWithAnyOf(String text, String[] prefixes) {
		for (String prefix : prefixes) {
			if (text.startsWith(prefix)) {
				return true;
			}
		}
		return false;
	}

	private static boolean startsWithAny(String text, java.util.Set<String> prefixes) {
		final String lower = text.toLowerCase(java.util.Locale.ROOT);
		for (String prefix : prefixes) {
			if (lower.startsWith(prefix)) {
				return true;
			}
		}
		return false;
	}
}
