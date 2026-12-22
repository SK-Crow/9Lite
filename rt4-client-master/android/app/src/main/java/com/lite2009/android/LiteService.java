package com.lite2009.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * 2009Lite foreground service: keeps the game process alive while it is in the
 * background so the network session is not suspended. The ongoing notification
 * reopens the game when tapped.
 */
public final class LiteService extends Service {
	private static final String CHANNEL_ID = "9lite_game";
	private static final int NOTIFICATION_ID = 1;

	@Override
	public void onCreate() {
		super.onCreate();
		NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
		if (Build.VERSION.SDK_INT >= 26) {
			NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Game session",
					NotificationManager.IMPORTANCE_LOW);
			channel.setDescription("Shown while 9Lite is running");
			if (manager != null) {
				manager.createNotificationChannel(channel);
			}
		}
		Intent open = new Intent(this, MainActivity.class);
		int flags = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= 23) {
			flags |= PendingIntent.FLAG_IMMUTABLE;
		}
		PendingIntent pending = PendingIntent.getActivity(this, 0, open, flags);
		Notification.Builder builder = Build.VERSION.SDK_INT >= 26
				? new Notification.Builder(this, CHANNEL_ID)
				: new Notification.Builder(this);
		builder.setSmallIcon(R.drawable.ic_notification)
				.setContentTitle("9Lite")
				.setContentText("The game is running")
				.setOngoing(true)
				.setContentIntent(pending);
		startForeground(NOTIFICATION_ID, builder.build());
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		// Do not restart the service without the game activity.
		return START_NOT_STICKY;
	}

	/**
	 * Swiping the app away in the task switcher closes the game: remove the
	 * notification, stop the service and end the app process, the same as Exit.
	 */
	@Override
	public void onTaskRemoved(Intent rootIntent) {
		stopForeground(STOP_FOREGROUND_REMOVE);
		stopSelf();
		android.os.Process.killProcess(android.os.Process.myPid());
		super.onTaskRemoved(rootIntent);
	}

	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
