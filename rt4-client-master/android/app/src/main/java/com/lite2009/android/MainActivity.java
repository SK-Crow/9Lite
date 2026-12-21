package com.lite2009.android;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

import rt4.GameShell;
import rt4.Keyboard;
import rt4.LiteHooks;
import rt4.SignLink;

/**
 * 2009Lite Android entry activity: prepares the app files directory, copies
 * the bundled config and region keys, then starts the shared RT4 client.
 */
public final class MainActivity extends Activity {
	private static final String TAG = "2009Lite";

	private GameView gameView;
	private KeyboardInput keyboardInput;
	private MobileHud mobileHud;
	private boolean serverPromptOpen;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		hideSystemBars();

		File filesDir = getFilesDir();
		SignLink.setHomeDir(filesDir);
		System.setProperty("9lite.home", filesDir.getAbsolutePath());
		File configFile = new File(filesDir, "config.json");
		copyAssetIfMissing("config.json", configFile);
		copyAssetIfMissing("xteas.json", new File(filesDir, "xteas.json"));
		AppConfig.init(configFile);

		FrameLayout root = new FrameLayout(this);
		// The game window is fullscreen/immersive, so adjustResize alone does not
		// resize the SurfaceView. Pad the root by the IME inset instead, so the
		// game view sits above the soft keyboard and the whole canvas is visible.
		root.setOnApplyWindowInsetsListener((view, insets) -> {
			int bottom;
			if (Build.VERSION.SDK_INT >= 30) {
				bottom = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom;
			} else {
				bottom = insets.getSystemWindowInsetBottom();
			}
			if (view.getPaddingBottom() != bottom) {
				view.setPadding(0, 0, 0, bottom);
			}
			return insets;
		});
		gameView = new GameView(this);
		root.addView(gameView, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
		keyboardInput = new KeyboardInput(this, root);
		gameView.setKeyboardInput(keyboardInput);
		GameShell.attachHost(gameView, 1280, 720);
		mobileHud = new MobileHud(this, root, new MobileHud.Host() {
			@Override
			public boolean canShowHud() {
				return !serverPromptOpen;
			}

			@Override
			public void showKeyboard() {
				keyboardInput.showSoftKeyboard();
			}
		});
		LiteHooks.setListener(new LiteHooks.Listener() {
			@Override
			public void frame() {
				mobileHud.drainGameQueue();
			}
		});
		setContentView(root);

		SharedPreferences prefs = getSharedPreferences("9lite", MODE_PRIVATE);
		if (prefs.getBoolean("serverConfigured", false)) {
			startClient(configFile);
		} else {
			showServerDialog(root, configFile, prefs);
		}
	}

	private void startClient(File configFile) {
		keyboardInput.focus();
		Log.i(TAG, "Starting 2009Lite client on " + Build.MANUFACTURER + " " + Build.MODEL + " (API " + Build.VERSION.SDK_INT + ")");
		final String configPath = configFile.getAbsolutePath();
		Thread starter = new Thread(new Runnable() {
			@Override
			public void run() {
				rt4.client.main(new String[]{"--config", configPath});
			}
		}, "9lite-start");
		starter.setDaemon(true);
		starter.start();
	}

	/**
	 * First-launch server address prompt. The address is saved into config.json
	 * (ip_management, ip_address and the ports) before the client thread starts.
	 */
	private void showServerDialog(final FrameLayout root, final File configFile, final SharedPreferences prefs) {
		String host = "";
		String port = "43594";
		try {
			JSONObject json = new JSONObject(readText(configFile));
			if (json.has("ip_management")) {
				host = json.getString("ip_management");
			}
			if (json.has("server_port")) {
				port = String.valueOf(json.getInt("server_port"));
			}
		} catch (Exception ex) {
			Log.w(TAG, "Could not read config.json", ex);
		}

		int pad = Math.round(16 * getResources().getDisplayMetrics().density);
		LinearLayout layout = new LinearLayout(this);
		layout.setOrientation(LinearLayout.VERTICAL);
		layout.setPadding(pad, pad, pad, pad);
		layout.setBackgroundColor(0xFF303030);

		TextView title = new TextView(this);
		title.setText("Server address");
		title.setTextSize(20);
		layout.addView(title);

		TextView hint = new TextView(this);
		hint.setText("Type the address of the 2009scape server. For example 192.168.1.50 for a server on your PC.");
		layout.addView(hint);

		final EditText hostField = new EditText(this);
		hostField.setSingleLine(true);
		hostField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
				| InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		hostField.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
				| android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN
				| android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
		hostField.setHint("Server address");
		hostField.setText(host);
		layout.addView(hostField, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final EditText portField = new EditText(this);
		portField.setSingleLine(true);
		portField.setInputType(InputType.TYPE_CLASS_NUMBER);
		portField.setHint("Port");
		portField.setText(port);
		layout.addView(portField, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		Button save = new Button(this);
		save.setText("Save and start");
		layout.addView(save, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		// Show the form inside the game root, which already shrinks above the soft
		// keyboard (IME inset padding), so the Save button stays reachable.
		final ScrollView scroll = new ScrollView(this);
		scroll.setBackgroundColor(0xCC000000);
		scroll.setFillViewport(true);
		scroll.setClickable(true);
		scroll.addView(layout, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		serverPromptOpen = true;
		root.addView(scroll, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

		save.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				String newHost = hostField.getText().toString().trim();
				int newPort;
				try {
					newPort = Integer.parseInt(portField.getText().toString().trim());
				} catch (NumberFormatException ex) {
					newPort = -1;
				}
				if (newHost.isEmpty() || newHost.indexOf(' ') >= 0) {
					Toast.makeText(MainActivity.this, "Type a server address", Toast.LENGTH_SHORT).show();
					return;
				}
				if (newPort < 1 || newPort > 65535) {
					Toast.makeText(MainActivity.this, "Type a port from 1 to 65535", Toast.LENGTH_SHORT).show();
					return;
				}
				if (!saveServerAddress(configFile, newHost, newPort)) {
					Toast.makeText(MainActivity.this, "Could not save config.json", Toast.LENGTH_SHORT).show();
					return;
				}
				prefs.edit().putBoolean("serverConfigured", true).apply();
				keyboardInput.hideSoftKeyboard();
				serverPromptOpen = false;
				root.removeView(scroll);
				startClient(configFile);
			}
		});
	}

	private static boolean saveServerAddress(File configFile, String host, int port) {
		try {
			String text = readText(configFile);
			JSONObject json = text.trim().isEmpty() ? new JSONObject() : new JSONObject(text);
			json.put("ip_management", host);
			json.put("ip_address", host);
			json.put("server_port", port);
			json.put("wl_port", port + 1);
			json.put("js5_port", port + 1);
			java.io.FileOutputStream out = new java.io.FileOutputStream(configFile);
			try {
				out.write(json.toString(2).getBytes("UTF-8"));
			} finally {
				out.close();
			}
			return true;
		} catch (Exception ex) {
			Log.e(TAG, "Could not save server address", ex);
			return false;
		}
	}

	private static String readText(File file) throws Exception {
		FileInputStream in = new FileInputStream(file);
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

	private void copyAssetIfMissing(String assetName, File target) {
		if (target.exists() && target.length() > 0) {
			return;
		}
		try {
			InputStream in = getAssets().open(assetName);
			FileOutputStream out = new FileOutputStream(target);
			try {
				byte[] buffer = new byte[16384];
				int read;
				while ((read = in.read(buffer)) > 0) {
					out.write(buffer, 0, read);
				}
			} finally {
				out.close();
				in.close();
			}
		} catch (Exception ex) {
			Log.e(TAG, "Could not copy asset " + assetName, ex);
		}
	}

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		if (serverPromptOpen) {
			// The server address form owns the keyboard: let its EditTexts get keys.
			return super.dispatchKeyEvent(event);
		}
		if (event.getAction() == KeyEvent.ACTION_DOWN) {
			int keyCode = event.getKeyCode();
			if (keyCode == KeyEvent.KEYCODE_BACK) {
				if (keyboardInput != null && keyboardInput.isSoftKeyboardVisible()) {
					keyboardInput.hideSoftKeyboard();
					return true;
				}
				return super.dispatchKeyEvent(event);
			}
			if (keyCode == KeyEvent.KEYCODE_DEL) {
				Keyboard.androidKeyDown(Keyboard.KEY_BACK_SPACE);
				Keyboard.androidKeyUp(Keyboard.KEY_BACK_SPACE);
				return true;
			}
			if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
				Keyboard.androidKeyDown(Keyboard.KEY_ENTER);
				Keyboard.androidKeyUp(Keyboard.KEY_ENTER);
				return true;
			}
			if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
				return super.dispatchKeyEvent(event);
			}
			int c = event.getUnicodeChar(event.getMetaState());
			if (c >= 32 && c < 256) {
				Keyboard.androidKeyTyped(c);
				return true;
			}
		}
		return super.dispatchKeyEvent(event);
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus) {
			hideSystemBars();
		}
	}

	private void hideSystemBars() {
		final View decor = getWindow().getDecorView();
		decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
				| View.SYSTEM_UI_FLAG_FULLSCREEN
				| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
				| View.SYSTEM_UI_FLAG_LAYOUT_STABLE
				| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
	}
}
