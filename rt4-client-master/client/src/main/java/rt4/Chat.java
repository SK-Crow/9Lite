package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

public class Chat {
	@OriginalMember(owner = "client!ca", name = "eb", descriptor = "[I")
	public static final int[] types = new int[100];
	@OriginalMember(owner = "client!fb", name = "l", descriptor = "[Lclient!na;")
	public static final JagString[] clans = new JagString[100];
	@OriginalMember(owner = "client!sj", name = "q", descriptor = "[Lclient!na;")
	public static final JagString[] messages = new JagString[100];
	@OriginalMember(owner = "client!th", name = "l", descriptor = "[I")
	public static final int[] phraseIds = new int[100];
	@OriginalMember(owner = "client!mc", name = "Y", descriptor = "[Lclient!na;")
	public static final JagString[] names = new JagString[100];
	@OriginalMember(owner = "client!t", name = "w", descriptor = "[J")
	public static final long[] recentMessages = new long[100];
	@OriginalMember(owner = "client!dm", name = "u", descriptor = "I")
	public static int transmitAt = 0;
	/** 9Lite: epoch seconds of each chat line, for the Chat Timestamps plugin. */
	public static final long[] times = new long[100];
	@OriginalMember(owner = "client!f", name = "Z", descriptor = "I")
	public static int size = 0;
	@OriginalMember(owner = "client!gk", name = "i", descriptor = "I")
	public static int tradeFilter = 0;
	@OriginalMember(owner = "client!dm", name = "m", descriptor = "I")
	public static int privateFilter = 0;
	@OriginalMember(owner = "client!ej", name = "U", descriptor = "I")
	public static int publicFilter = 0;
	@OriginalMember(owner = "client!ug", name = "e", descriptor = "I")
	public static int messageCounter = 0;

	/**
	 * Step 623: the name that last sent this player a private message, so the Tab key can
	 * open a reply to it. Empty until one arrives, and cleared when the player logs out, so a
	 * reply is never offered to a name from an earlier session.
	 */
	public static String lastPrivateSender = "";

	/** Forgets who last wrote, which a logout does. */
	public static void clearPrivateSender() {
		lastPrivateSender = "";
	}

	/** 9Lite: empties the chatbox history and redraws the lines. */
	public static void clear() {
		for (int i = 0; i < 100; i++) {
			types[i] = 0;
			clans[i] = null;
			messages[i] = null;
			phraseIds[i] = 0;
			names[i] = null;
			recentMessages[i] = 0L;
			times[i] = 0L;
		}
		size = 0;
		transmitAt = InterfaceList.transmitTimer;
	}

	@OriginalMember(owner = "client!md", name = "a", descriptor = "(IILclient!na;Lclient!na;BLclient!na;)V")
	public static void add(@OriginalArg(0) int phraseId, @OriginalArg(1) int type, @OriginalArg(2) JagString message, @OriginalArg(3) JagString clan, @OriginalArg(5) JagString name) {
		// 9Lite: the server answers an account with the debug attribute with its
		// packet dumps ([IF ACTION], [SCENERY INTERACT], ...); a player never sees
		// those. See ServerDebugChat.
		if (ServerDebugChat.hide(type, message == null ? null : message.toString())) {
			return;
		}
		// 9Lite: a chat filter can drop or change the line before the chat box sees it.
		final String rawMessage = message == null ? "" : message.toString();
		final String filteredMessage = LiteHooks.filterChat(type, name == null ? null : name.toString(), rawMessage);
		if (filteredMessage == null) {
			return;
		}
		if (!filteredMessage.equals(rawMessage)) {
			message = JagString.of(filteredMessage);
		}
		// 9Lite: RuneLite's repeat filter can drop a repeated player chat line.
		final String senderName = name == null ? null : name.toString();
		if (LiteHooks.repeatedChat(type, senderName, filteredMessage)) {
			return;
		}
		// 9Lite: collapse a duplicate line into the previous line's (N) count.
		if (size > 0) {
			final String collapsed = LiteHooks.collapseChat(types[0], type, senderName, filteredMessage,
				names[0] == null ? null : names[0].toString(),
				messages[0] == null ? "" : messages[0].toString());
			if (collapsed != null) {
				messages[0] = JagString.of(collapsed);
				transmitAt = InterfaceList.transmitTimer;
				return;
			}
		}
		for (@Pc(14) int i = 99; i > 0; i--) {
			types[i] = types[i - 1];
			names[i] = names[i - 1];
			messages[i] = messages[i - 1];
			clans[i] = clans[i - 1];
			phraseIds[i] = phraseIds[i - 1];
			times[i] = times[i - 1];
		}
		size++;
		types[0] = type;
		names[0] = name;
		transmitAt = InterfaceList.transmitTimer;
		phraseIds[0] = phraseId;
		messages[0] = message;
		clans[0] = clan;
		times[0] = System.currentTimeMillis() / 1000L;
		// Step 623: types 3 and 7 are a private message from another player, so Tab can reply
		// to the newest one. Type 6 is the player's own sent message and is not counted.
		if ((type == 3 || type == 7) && name != null) {
			lastPrivateSender = name.toString();
		}
		LiteHooks.chatMessage(type, name == null ? null : name.toString(), message == null ? "" : message.toString(), clan == null ? null : clan.toString());
	}

	/**
	 * 9Lite: the message the chatbox draws, with the timestamp prefix on lines
	 * that have no sender name (game messages). Stored text stays clean.
	 */
	public static JagString displayMessage(int index) {
		if (index < 0 || index >= messages.length || messages[index] == null) {
			return null;
		}
		final JagString message = messages[index];
		if (names[index] != null && !names[index].toString().isEmpty()) {
			return message;
		}
		final String prefix = LiteHooks.chatTimestamp(types[index], null,
			message.toString(), times[index]);
		return prefix == null || prefix.isEmpty() ? message : JagString.of(prefix + message.toString());
	}

	/**
	 * 9Lite: the sender name the chatbox draws, with the timestamp prefix on
	 * named lines so the timestamp sits before "Name: message".
	 */
	public static JagString displayName(int index) {
		if (index < 0 || index >= names.length || names[index] == null) {
			return null;
		}
		final JagString name = names[index];
		if (name.toString().isEmpty()) {
			return name;
		}
		final String message = messages[index] == null ? "" : messages[index].toString();
		final String prefix = LiteHooks.chatTimestamp(types[index], name.toString(), message, times[index]);
		return prefix == null || prefix.isEmpty() ? name : JagString.of(prefix + name.toString());
	}

	@OriginalMember(owner = "client!i", name = "a", descriptor = "(Lclient!na;ILclient!na;I)V")
	public static void add(@OriginalArg(0) JagString name, @OriginalArg(1) int type, @OriginalArg(2) JagString message) {
		add(-1, type, message, null, name);
	}

	@OriginalMember(owner = "client!fm", name = "a", descriptor = "(ILclient!na;Lclient!na;Lclient!na;I)V")
	public static void addClanChannelMessage(@OriginalArg(1) JagString message, @OriginalArg(2) JagString name, @OriginalArg(3) JagString clan) {
		add(-1, 9, message, clan, name);
	}

	/**
	 * 9Lite: puts a saved chat line back at the top of the chat history with its
	 * original time, for the Chat History plugin. Unlike {@link #add} this does
	 * not run the chat filters or post the {@code ChatMessage} event again, so a
	 * replayed line is not captured a second time.
	 */
	public static void restore(String name, int type, String message, String clan, long epochSeconds) {
		for (@Pc(14) int i = 99; i > 0; i--) {
			types[i] = types[i - 1];
			names[i] = names[i - 1];
			messages[i] = messages[i - 1];
			clans[i] = clans[i - 1];
			phraseIds[i] = phraseIds[i - 1];
			recentMessages[i] = recentMessages[i - 1];
			times[i] = times[i - 1];
		}
		if (size < 100) {
			size++;
		}
		types[0] = type;
		names[0] = name == null || name.isEmpty() ? JagString.EMPTY : JagString.of(name);
		messages[0] = message == null ? JagString.EMPTY : JagString.of(message);
		clans[0] = clan == null || clan.isEmpty() ? null : JagString.of(clan);
		phraseIds[0] = -1;
		recentMessages[0] = 0L;
		times[0] = epochSeconds;
		transmitAt = InterfaceList.transmitTimer;
		if ((type == 3 || type == 7) && name != null) {
			lastPrivateSender = name;
		}
	}
}
