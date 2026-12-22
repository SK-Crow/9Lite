package com.lite2009.android;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

import rt4.Chat;

/**
 * 2009Lite Android partial port of the desktop Chat History plugin.
 *
 * <p>It keeps the last 100 player chat lines (public, private, clan, trade and
 * assist, but not game or news lines) in a small file, and after the login
 * welcome message it puts them back at the top of the chatbox with their
 * original time, using {@link rt4.Chat#restore}. The file lets the history
 * survive an app restart as well as a logout and login.</p>
 *
 * <p>Enabled by the sidebar "Retain chat history" switch (saved as
 * retainChatHistory, default on like the desktop plugin). Turning the switch
 * off, or the Clear chat hotkey action, clears the saved history. The desktop
 * clear-history tab menu rows, PM target cycling and copy-to-clipboard chat rows
 * are not ported.</p>
 */
final class ChatHistory {
	private static final String TAG = "2009Lite";
	private static final String FILE_NAME = "chat_history.tsv";
	private static final int MAX_HISTORY = 100;

	private static final class Entry {
		final int type;
		final String name;
		final String message;
		final String sender;
		final long timestamp;

		Entry(int type, String name, String message, String sender, long timestamp) {
			this.type = type;
			this.name = name == null ? "" : name;
			this.message = message == null ? "" : message;
			this.sender = sender == null ? "" : sender;
			this.timestamp = timestamp;
		}
	}

	private static final Deque<Entry> entries = new ArrayDeque<>();
	private static Context appContext;
	private static volatile boolean enabled = true;

	private ChatHistory() {
	}

	static void init(Context context) {
		appContext = context.getApplicationContext();
		entries.clear();
		load();
	}

	static void setEnabled(boolean value) {
		enabled = value;
		if (!value) {
			clear();
		}
	}

	static boolean isEnabled() {
		return enabled;
	}

	/** Called on the game thread for every chat line the client adds. */
	static void onChatMessage(int type, String name, String message, String sender) {
		if (isWelcome(message)) {
			if (enabled) {
				replay();
			}
			return;
		}
		if (!enabled || type == 0 || name == null || name.trim().isEmpty() || message == null || message.isEmpty()) {
			return;
		}
		while (entries.size() >= MAX_HISTORY) {
			entries.pollFirst();
		}
		entries.addLast(new Entry(type, name, message, sender, System.currentTimeMillis() / 1000L));
		save();
	}

	/** Removes the saved history and the file, for the switch off and Clear chat. */
	static void clear() {
		entries.clear();
		if (appContext != null) {
			final File file = new File(appContext.getFilesDir(), FILE_NAME);
			if (file.exists() && !file.delete()) {
				Log.w(TAG, "ChatHistory: could not delete " + file.getName());
			}
		}
	}

	/** True for the RT4 login welcome line (it arrives as a game message). */
	private static boolean isWelcome(String message) {
		if (message == null) {
			return false;
		}
		final String lower = message.toLowerCase(Locale.ROOT);
		return lower.startsWith("welcome to 2009scape")
				|| lower.startsWith("welcome to runescape")
				|| lower.startsWith("welcome to old school runescape");
	}

	/** Replays oldest to newest so the newest restored line ends at index 0. */
	private static void replay() {
		if (entries.isEmpty()) {
			return;
		}
		int restored = 0;
		for (Entry entry : entries) {
			Chat.restore(entry.name, entry.type, entry.message, entry.sender, entry.timestamp);
			restored++;
		}
		Log.i(TAG, "ChatHistory: replayed " + restored + " line(s)");
	}

	private static void load() {
		if (appContext == null) {
			return;
		}
		final File file = new File(appContext.getFilesDir(), FILE_NAME);
		if (!file.exists()) {
			return;
		}
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(
				new FileInputStream(file), StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				final String[] parts = line.split("\t", -1);
				if (parts.length != 5) {
					continue;
				}
				try {
					final int type = Integer.parseInt(decode(parts[0]));
					final String name = decode(parts[1]);
					final String message = decode(parts[2]);
					final String sender = decode(parts[3]);
					final long timestamp = Long.parseLong(parts[4]);
					if (type == 0 || name.isEmpty() || message.isEmpty()) {
						continue;
					}
					while (entries.size() >= MAX_HISTORY) {
						entries.pollFirst();
					}
					entries.addLast(new Entry(type, name, message, sender, timestamp));
				} catch (RuntimeException ignored) {
					// Skip a damaged line.
				}
			}
		} catch (Exception ex) {
			Log.w(TAG, "ChatHistory: could not read saved history", ex);
		}
	}

	private static void save() {
		if (appContext == null) {
			return;
		}
		final File dir = appContext.getFilesDir();
		final File target = new File(dir, FILE_NAME);
		final File temp = new File(dir, FILE_NAME + ".tmp");
		try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
				new FileOutputStream(temp), StandardCharsets.UTF_8))) {
			for (Entry entry : entries) {
				writer.write(encode(Integer.toString(entry.type)));
				writer.write('\t');
				writer.write(encode(entry.name));
				writer.write('\t');
				writer.write(encode(entry.message));
				writer.write('\t');
				writer.write(encode(entry.sender));
				writer.write('\t');
				writer.write(Long.toString(entry.timestamp));
				writer.newLine();
			}
		} catch (Exception ex) {
			Log.w(TAG, "ChatHistory: could not save history", ex);
			return;
		}
		if (!temp.renameTo(target)) {
			Log.w(TAG, "ChatHistory: could not replace " + FILE_NAME);
		}
	}

	private static String encode(String value) {
		return Base64.encodeToString(value.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
	}

	private static String decode(String value) {
		return new String(Base64.decode(value, Base64.NO_WRAP), StandardCharsets.UTF_8);
	}
}
