package com.lite2009.android;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 2009Lite Android screenshot: copies the latest game frame (from GameView)
 * and draws the Android HUD views on top (sidebar, status pill, side stones,
 * buttons), then saves one PNG to Pictures/9Lite (MediaStore on Android 10+,
 * the app's Pictures folder on Android 9) and shows a short Toast. The game
 * surface is copied from the frame bitmap, not the window, because a window
 * PixelCopy leaves the SurfaceView empty.
 */
final class Screenshots {
	private static final String TAG = "2009Lite";
	private static final String CHANNEL_ID = "9lite_screenshots";
	private static final int NOTIFICATION_ID = 4;

	private Screenshots() {
	}

	static void capture(final Activity activity, final GameView gameView) {
		activity.runOnUiThread(() -> {
			final View decor = activity.getWindow().getDecorView();
			final int width = decor.getWidth();
			final int height = decor.getHeight();
			final Bitmap frame = gameView == null ? null : gameView.snapshot();
			if (width <= 0 || height <= 0 || frame == null
					|| gameView.getWidth() <= 0 || gameView.getHeight() <= 0) {
				if (frame != null) {
					frame.recycle();
				}
				Toast.makeText(activity, "Screenshot failed", Toast.LENGTH_SHORT).show();
				return;
			}
			final Bitmap window;
			try {
				window = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
				final Canvas canvas = new Canvas(window);
				canvas.drawColor(Color.BLACK);
				// Draw the game frame where presentFrame draws it inside GameView
				// (same scale and centring, including any letterbox bars).
				final int[] loc = new int[2];
				gameView.getLocationInWindow(loc);
				final int vw = gameView.getWidth();
				final int vh = gameView.getHeight();
				final float scale = Math.min((float) vw / (float) frame.getWidth(), (float) vh / (float) frame.getHeight());
				final float dw = frame.getWidth() * scale;
				final float dh = frame.getHeight() * scale;
				final float left = loc[0] + (vw - dw) / 2.0F;
				final float top = loc[1] + (vh - dh) / 2.0F;
				canvas.drawBitmap(frame, new Rect(0, 0, frame.getWidth(), frame.getHeight()),
						new RectF(left, top, left + dw, top + dh), null);
				// Draw every HUD view above the game, skipping GameView itself.
				// android.R.id.content holds our root FrameLayout; step into it so
				// SurfaceView is never drawn (it would paint a blank hole).
				final View content = activity.findViewById(android.R.id.content);
				if (content instanceof ViewGroup) {
					ViewGroup group = (ViewGroup) content;
					if (group.getChildCount() == 1 && group.getChildAt(0) instanceof ViewGroup) {
						group = (ViewGroup) group.getChildAt(0);
					}
					final int[] cl = new int[2];
					group.getLocationInWindow(cl);
					for (int i = 0; i < group.getChildCount(); i++) {
						final View child = group.getChildAt(i);
						if (child == gameView || child.getVisibility() != View.VISIBLE) {
							continue;
						}
						final int save = canvas.save();
						canvas.translate(cl[0] + child.getLeft(), cl[1] + child.getTop());
						child.draw(canvas);
						canvas.restoreToCount(save);
					}
				}
			} catch (Throwable ex) {
				Log.w(TAG, "Could not compose screenshot", ex);
				frame.recycle();
				Toast.makeText(activity, "Screenshot failed", Toast.LENGTH_SHORT).show();
				return;
			}
			frame.recycle();
			save(activity, window);
		});
	}

	private static void save(Activity activity, Bitmap bitmap) {
		final String name = "9Lite_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
		OutputStream out = null;
		Uri savedUri = null;
		try {
			if (Build.VERSION.SDK_INT >= 29) {
				final ContentResolver resolver = activity.getContentResolver();
				final ContentValues values = new ContentValues();
				values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
				values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
				values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/9Lite");
				values.put(MediaStore.Images.Media.IS_PENDING, 1);
				final Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
				if (uri == null) {
					throw new IllegalStateException("MediaStore returned no uri");
				}
				out = resolver.openOutputStream(uri);
				if (out == null) {
					throw new IllegalStateException("No output stream");
				}
				bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
				out.close();
				out = null;
				values.clear();
				values.put(MediaStore.Images.Media.IS_PENDING, 0);
				resolver.update(uri, values, null, null);
				savedUri = uri;
			} else {
				final File dir = new File(activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "9Lite");
				if (!dir.exists() && !dir.mkdirs()) {
					throw new IllegalStateException("Could not create " + dir);
				}
				final File file = new File(dir, name);
				out = new FileOutputStream(file);
				bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
				out.close();
				out = null;
			}
			if (savedUri != null) {
				notifySaved(activity, savedUri, name, bitmap);
			}
			Toast.makeText(activity, "Screenshot saved", Toast.LENGTH_SHORT).show();
		} catch (Throwable ex) {
			Log.w(TAG, "Could not save screenshot", ex);
			Toast.makeText(activity, "Screenshot failed", Toast.LENGTH_SHORT).show();
		} finally {
			if (out != null) {
				try {
					out.close();
				} catch (Exception ignored) {
				}
			}
			bitmap.recycle();
		}
	}

	/** Posts a silent "Screenshot saved" notification whose tap or Share action opens the share sheet. */
	private static void notifySaved(Activity activity, Uri uri, String name, Bitmap bitmap) {
		if (Build.VERSION.SDK_INT >= 33
				&& activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
				!= PackageManager.PERMISSION_GRANTED) {
			return;
		}
		final NotificationManager manager = (NotificationManager) activity.getSystemService(Activity.NOTIFICATION_SERVICE);
		if (manager == null) {
			return;
		}
		if (Build.VERSION.SDK_INT >= 26) {
			NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Screenshots",
					NotificationManager.IMPORTANCE_DEFAULT);
			channel.setDescription("Share a saved 9Lite screenshot");
			channel.setSound(null, null);
			channel.enableVibration(false);
			manager.createNotificationChannel(channel);
		}
		Intent send = new Intent(Intent.ACTION_SEND);
		send.setType("image/png");
		send.putExtra(Intent.EXTRA_STREAM, uri);
		send.setClipData(ClipData.newUri(activity.getContentResolver(), name, uri));
		send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		Intent chooser = Intent.createChooser(send, "Share screenshot");
		chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
		int flags = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= 23) {
			flags |= PendingIntent.FLAG_IMMUTABLE;
		}
		PendingIntent pending = PendingIntent.getActivity(activity, 1, chooser, flags);
		Notification.Builder builder = Build.VERSION.SDK_INT >= 26
				? new Notification.Builder(activity, CHANNEL_ID)
				: new Notification.Builder(activity);
		final int width = 256;
		final int height = Math.max(1, bitmap.getHeight() * width / Math.max(1, bitmap.getWidth()));
		Bitmap thumb = Bitmap.createScaledBitmap(bitmap, width, height, true);
		builder.setSmallIcon(R.drawable.ic_notification)
				.setContentTitle("Screenshot saved")
				.setContentText("Tap to share " + name)
				.setStyle(new Notification.BigTextStyle().bigText("Pictures/9Lite/" + name + "\nTap to share"))
				.setLargeIcon(thumb)
				.setAutoCancel(true)
				.setContentIntent(pending)
				.addAction(new Notification.Action.Builder(
						Icon.createWithResource(activity, R.drawable.ic_notification), "Share", pending).build());
		manager.notify(NOTIFICATION_ID, builder.build());
	}
}
