package com.lite2009.android;

import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * Small helper that reads and patches the app's files/config.json from
 * Android UI code. The client reads this file at startup; setters also update
 * the matching GlobalConfig field so a change applies in the running game.
 */
final class AppConfig {
	private static final String TAG = "2009Lite";
	private static File file;

	private AppConfig() {
	}

	static synchronized void init(File configFile) {
		file = configFile;
	}

	private static JSONObject load() {
		if (file == null) {
			return new JSONObject();
		}
		try {
			String text = readText(file);
			return text.trim().isEmpty() ? new JSONObject() : new JSONObject(text);
		} catch (Exception ex) {
			Log.w(TAG, "Could not read config.json", ex);
			return new JSONObject();
		}
	}

	private static synchronized void save(JSONObject json) {
		if (file == null) {
			return;
		}
		try {
			FileOutputStream out = new FileOutputStream(file);
			try {
				out.write(json.toString(2).getBytes("UTF-8"));
			} finally {
				out.close();
			}
		} catch (Exception ex) {
			Log.e(TAG, "Could not write config.json", ex);
		}
	}

	static boolean getBoolean(String key, boolean fallback) {
		JSONObject json = load();
		return json.optBoolean(key, fallback);
	}

	static void putBoolean(String key, boolean value) {
		JSONObject json = load();
		try {
			json.put(key, value);
		} catch (Exception ex) {
			Log.e(TAG, "Bad config key " + key, ex);
			return;
		}
		save(json);
	}

	static int getInt(String key, int fallback) {
		JSONObject json = load();
		return json.optInt(key, fallback);
	}

	static void putInt(String key, int value) {
		JSONObject json = load();
		try {
			json.put(key, value);
		} catch (Exception ex) {
			Log.e(TAG, "Bad config key " + key, ex);
			return;
		}
		save(json);
	}

	static void putDouble(String key, double value) {
		JSONObject json = load();
		try {
			json.put(key, value);
		} catch (Exception ex) {
			Log.e(TAG, "Bad config key " + key, ex);
			return;
		}
		save(json);
	}

	static void putString(String key, String value) {
		JSONObject json = load();
		try {
			json.put(key, value);
		} catch (Exception ex) {
			Log.e(TAG, "Bad config key " + key, ex);
			return;
		}
		save(json);
	}

	static String getString(String key, String fallback) {
		JSONObject json = load();
		return json.optString(key, fallback);
	}

	static String readText(File f) throws Exception {
		FileInputStream in = new FileInputStream(f);
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int read;
			while ((read = in.read(buffer)) > 0) {
				out.write(buffer, 0, read);
			}
			return new String(out.toByteArray(), "UTF-8");
		} finally {
			in.close();
		}
	}
}
