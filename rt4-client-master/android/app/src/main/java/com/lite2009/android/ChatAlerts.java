package com.lite2009.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Locale;

import rt4.PlayerList;
import rt4.client;

/**
 * 2009Lite Android background chat alerts: while the app is in the background,
 * a private message from another player, a public chat line or a game message /
 * server news line that names the player posts a silent system notification.
 * Tapping it returns to the game.
 * Enabled by the sidebar "Chat alerts" switch (saved as chatAlerts).
 */
final class ChatAlerts {
	private static final String CHANNEL_ID = "9lite_alerts";
	private static final int MENTION_NOTIFICATION_ID = 2;
	private static final int PRIVATE_NOTIFICATION_ID = 3;

	static volatile boolean enabled = true;
	private static Context appContext;

	private ChatAlerts() {
	}

	static void init(Context context) {
		appContext = context.getApplicationContext();
		final NotificationManager manager = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
		if (manager == null) {
			return;
		}
		if (Build.VERSION.SDK_INT >= 26) {
			NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Chat alerts",
					NotificationManager.IMPORTANCE_HIGH);
			channel.setDescription("Private messages and name mentions while 9Lite is in the background");
			channel.setSound(null, null);
			channel.enableVibration(false);
			manager.createNotificationChannel(channel);
		}
	}

	/** Removes the chat alert notifications, for example when the app returns to the game. */
	static void clear() {
		if (appContext == null) {
			return;
		}
		final NotificationManager manager = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
		if (manager != null) {
			manager.cancel(MENTION_NOTIFICATION_ID);
			manager.cancel(PRIVATE_NOTIFICATION_ID);
		}
	}

	/** Called on the game thread for every chat line the client adds. */
	static void onChatMessage(int type, String name, String message) {
		if (!enabled || appContext == null || MainActivity.isForeground() || client.gameState != 30) {
			return;
		}
		if (PlayerList.self == null || message == null || message.isEmpty()) {
			return;
		}
		final String own = PlayerList.self.getName() == null ? "" : PlayerList.self.getName().toString().trim();
		if (own.isEmpty()) {
			return;
		}
		final String sender = cleanName(name);
		final String body = cleanName(message);
		if (body.isEmpty()) {
			return;
		}
		if (type == 3 || type == 7) {
			notify(PRIVATE_NOTIFICATION_ID,
					"Private message from " + (sender.isEmpty() ? "a player" : sender), body);
			return;
		}
		if (type == 6 || sender.equalsIgnoreCase(own)) {
			return;
		}
		if (type != 0 && type != 1 && type != 2 && type != 9) {
			return;
		}
		if (mentions(body, own)) {
			notify(MENTION_NOTIFICATION_ID,
					sender.isEmpty() ? "Name mention" : "Mention from " + sender, body);
		}
	}

	/** True when a game/news line mentions the local player's name (tags removed). */
	static boolean mentionsSelf(String message) {
		if (PlayerList.self == null || message == null) {
			return false;
		}
		final String own = PlayerList.self.getName() == null ? "" : PlayerList.self.getName().toString().trim();
		return !own.isEmpty() && mentions(cleanName(message), own);
	}

	/** Names and messages can carry markup such as the ironman or news icon tag; drop it. */
	private static String cleanName(String name) {
		return name == null ? "" : name.replaceAll("<[^>]*>", "").trim();
	}

	/** True when the message has the player's name as a whole word, ignoring case. */
	private static boolean mentions(String message, String own) {
		final String lower = message.toLowerCase(Locale.ROOT);
		final String word = own.toLowerCase(Locale.ROOT);
		int from = 0;
		while (true) {
			final int at = lower.indexOf(word, from);
			if (at < 0) {
				return false;
			}
			final boolean leftOk = at == 0 || !Character.isLetterOrDigit(lower.charAt(at - 1));
			final int end = at + word.length();
			final boolean rightOk = end >= lower.length() || !Character.isLetterOrDigit(lower.charAt(end));
			if (leftOk && rightOk) {
				return true;
			}
			from = at + 1;
		}
	}

	private static void notify(int id, String title, String body) {
		if (Build.VERSION.SDK_INT >= 33
				&& appContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
				!= android.content.pm.PackageManager.PERMISSION_GRANTED) {
			return;
		}
		final NotificationManager manager = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
		if (manager == null) {
			return;
		}
		Intent open = new Intent(appContext, MainActivity.class);
		int flags = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= 23) {
			flags |= PendingIntent.FLAG_IMMUTABLE;
		}
		PendingIntent pending = PendingIntent.getActivity(appContext, 0, open, flags);
		Notification.Builder builder = Build.VERSION.SDK_INT >= 26
				? new Notification.Builder(appContext, CHANNEL_ID)
				: new Notification.Builder(appContext);
		builder.setSmallIcon(R.drawable.ic_notification)
				.setContentTitle(title)
				.setContentText(body)
				.setStyle(new Notification.BigTextStyle().bigText(body))
				.setAutoCancel(true)
				.setContentIntent(pending);
		manager.notify(id, builder.build());
	}
}
