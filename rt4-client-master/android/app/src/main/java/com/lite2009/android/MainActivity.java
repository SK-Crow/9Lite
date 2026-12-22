package com.lite2009.android;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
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

import rt4.Cs1ScriptRunner;
import rt4.EscapeClose;
import rt4.GameShell;
import rt4.InterfaceList;
import rt4.Keyboard;
import rt4.Mouse;
import rt4.SceneGraph;
import rt4.SignLink;

/**
 * 2009Lite Android entry activity: prepares the app files directory, copies
 * the bundled config and region keys, then starts the shared RT4 client.
 */
public final class MainActivity extends Activity {
	private static final String TAG = "2009Lite";
	private static volatile boolean foreground = true;

	private GameView gameView;
	private KeyboardInput keyboardInput;
	private LiteSidebar sidebar;
	private StatusHud statusHud;
	private ChatKeyButton chatKeyButton;
	private ChatToggleButton chatToggleButton;
	private SideStones sideStones;
	private PopoutPanel popoutPanel;
	private MinimapOrbs minimapOrbs;
	private boolean serverPromptOpen;
	private boolean exitDialogOpen;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// Keep the HD ground layer arrays for the GLES terrain probe (about 170 KB).
		SceneGraph.retainGroundLayers = true;
		SceneGraph.retainLights = true;
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		hideSystemBars();

		File filesDir = getFilesDir();
		SignLink.setHomeDir(filesDir);
		System.setProperty("9lite.home", filesDir.getAbsolutePath());
		File configFile = new File(filesDir, "config.json");
		copyAssetIfMissing("config.json", configFile);
		copyAssetIfMissing("xteas.json", new File(filesDir, "xteas.json"));
		AppConfig.init(configFile);
		setKeepScreenOn(AppConfig.getBoolean("keepScreenOn", true));
		InterfaceList.setPreferredTab(AppConfig.getInt("lastTab", -1));
		GameActions.setActiveTab(AppConfig.getInt("lastTab", -1));
		GameActions.setChatTimestamps(AppConfig.getBoolean("chatTimestamps", false));
		GameActions.setVirtualLevels(AppConfig.getBoolean("virtualLevels", false));
		GameActions.setVirtualTotalLevel(AppConfig.getBoolean("virtualTotalLevel", true));
		GameActions.setMinimapZoom(AppConfig.getInt("minimapZoom", 0));
		GameActions.setCollapseGameChat(AppConfig.getBoolean("collapseGameChat", false));
		GameActions.setCollapsePlayerChat(AppConfig.getBoolean("collapsePlayerChat", false));
		Account.setRemember(AppConfig.getBoolean("rememberAccount", true));
		StatusHud.showFps = AppConfig.getBoolean("showFps", false);
		Boosts.setRelative(AppConfig.getBoolean("boostRelative", false));
		Boosts.setThreshold(AppConfig.getInt("boostThreshold", 30));
		Boosts.setEnabled(AppConfig.getBoolean("showBoosts", true));
		Ammo.setEnabled(AppConfig.getBoolean("showAmmo", false));
		ChatAlerts.init(getApplicationContext());
		ChatAlerts.enabled = AppConfig.getBoolean("chatAlerts", true);
		IdleAlerts.init(getApplicationContext());
		IdleAlerts.setDelaySeconds(AppConfig.getInt("idleAlertSeconds", 5));
		IdleAlerts.setMovementEnabled(AppConfig.getBoolean("idleAlertMovement", false));
		IdleAlerts.setHitpointsEnabled(AppConfig.getBoolean("idleAlertHitpoints", false));
		IdleAlerts.setHitpointsThreshold(AppConfig.getInt("idleAlertHitpointsThreshold", 1));
		IdleAlerts.setPrayerEnabled(AppConfig.getBoolean("idleAlertPrayer", false));
		IdleAlerts.setPrayerThreshold(AppConfig.getInt("idleAlertPrayerThreshold", 1));
		IdleAlerts.setLowEnergyEnabled(AppConfig.getBoolean("idleAlertLowEnergy", false));
		IdleAlerts.setLowEnergyThreshold(AppConfig.getInt("idleAlertLowEnergyThreshold", 0));
		IdleAlerts.setHighEnergyEnabled(AppConfig.getBoolean("idleAlertHighEnergy", false));
		IdleAlerts.setHighEnergyThreshold(AppConfig.getInt("idleAlertHighEnergyThreshold", 100));
		IdleAlerts.setEnabled(AppConfig.getBoolean("idleAlert", false));
		ChatHistory.init(getApplicationContext());
		ChatHistory.setEnabled(AppConfig.getBoolean("retainChatHistory", true));
		Metronome.setTickCount(AppConfig.getInt("metronomeTickCount", 1));
		Metronome.setEnabled(AppConfig.getBoolean("metronome", false));
		LogoutTimer.setTimeoutMinutes(AppConfig.getInt("logoutTimerMinutes", 5));
		LogoutTimer.setAlwaysShow(AppConfig.getBoolean("logoutTimerAlwaysShow", false));
		LogoutTimer.setEnabled(AppConfig.getBoolean("logoutTimer", false));
		GameActions.install();
		rt4.AudioChannel.setMuted(AppConfig.getBoolean("audioMuted", false));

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
			if (keyboardInput != null) {
				keyboardInput.setImeBottom(bottom);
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
		sidebar = new LiteSidebar(this, root, gameView, keyboardInput, () -> !serverPromptOpen);
		statusHud = new StatusHud(this, root, () -> !serverPromptOpen);
		chatKeyButton = new ChatKeyButton(this, root, keyboardInput, () -> !serverPromptOpen);
		chatToggleButton = new ChatToggleButton(this, root, () -> !serverPromptOpen);
		sideStones = new SideStones(this, root, sidebar, () -> !serverPromptOpen && !welcomeScreenOpen());
		popoutPanel = new PopoutPanel(this, root, () -> !serverPromptOpen && !welcomeScreenOpen());
		minimapOrbs = new MinimapOrbs(this, root, gameView, () -> !serverPromptOpen && !welcomeScreenOpen());
		Hotkeys.setPopout(popoutPanel);
		Hotkeys.setSidebar(sidebar);
		setContentView(root);

		SharedPreferences prefs = getSharedPreferences("9lite", MODE_PRIVATE);
		if (prefs.getBoolean("serverConfigured", false)) {
			startClient(configFile);
		} else {
			showServerDialog(root, configFile, prefs);
		}
	}

	/** Touch is the Android mouse: any touch restarts the Logout timer idle clock. */
	@Override
	public boolean dispatchTouchEvent(MotionEvent event) {
		int action = event.getActionMasked();
		if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
			LogoutTimer.noteActivity();
		}
		return super.dispatchTouchEvent(event);
	}

	/** The 2009scape welcome screen (549) covers the game until its play button is pressed. */
	private static boolean welcomeScreenOpen() {
		return rt4.client.gameState == 30 && InterfaceList.topLevelInterface == 549;
	}

	private void startClient(File configFile) {
		requestNotificationPermission();
		startLiteService();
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
	protected void onDestroy() {
		if (chatKeyButton != null) {
			chatKeyButton.stop();
			chatToggleButton.stop();
			sideStones.stop();
			popoutPanel.stop();
			minimapOrbs.stop();
			Hotkeys.setPopout(null);
			Hotkeys.setSidebar(null);
		}
		super.onDestroy();
	}

	/** True while the activity is in front; chat alerts only post while it is not. */
	static boolean isForeground() {
		return foreground;
	}

	@Override
	protected void onPause() {
		foreground = false;
		super.onPause();
		if (gameView != null) {
			gameView.setPresentationPaused(true);
		}
		rt4.AudioChannel.setPaused(true);
	}

	/** Keeps the display awake while the app is open, or lets it time out when off. */
	void setKeepScreenOn(boolean on) {
		if (on) {
			getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		} else {
			getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		}
	}

	@Override
	protected void onResume() {
		foreground = true;
		ChatAlerts.clear();
		super.onResume();
		if (gameView != null) {
			gameView.setPresentationPaused(false);
		}
		rt4.AudioChannel.setPaused(false);
	}

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		if (event.getAction() == KeyEvent.ACTION_DOWN) {
			// Any hardware key down restarts the Logout timer idle clock.
			LogoutTimer.noteActivity();
		}
		if (serverPromptOpen) {
			// The server address form owns the keyboard: let its EditTexts get keys.
			return super.dispatchKeyEvent(event);
		}
		if (popoutPanel != null && popoutPanel.isTextInputFocused()) {
			// A popout text field (Notes or Cmd) owns the keyboard: let it get keys
			// (hardware keyboard and IME), and Back only hides the keyboard.
			if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
				popoutPanel.hideTextKeyboard();
				return true;
			}
			return super.dispatchKeyEvent(event);
		}
		if (event.getAction() == KeyEvent.ACTION_DOWN) {
			int keyCode = event.getKeyCode();
			if (keyCode == KeyEvent.KEYCODE_BACK) {
				if (keyboardInput != null && keyboardInput.isSoftKeyboardVisible()) {
					keyboardInput.hideSoftKeyboard();
					return true;
				}
				if (handleBackInGame()) {
					return true;
				}
				showExitDialog();
				return true;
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

	/** Android 13+ needs POST_NOTIFICATIONS before the service notification is shown. */
	private void requestNotificationPermission() {
		if (Build.VERSION.SDK_INT >= 33
				&& checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
			requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
		}
	}

	private void startLiteService() {
		try {
			android.content.Intent intent = new android.content.Intent(this, LiteService.class);
			if (Build.VERSION.SDK_INT >= 26) {
				startForegroundService(intent);
			} else {
				startService(intent);
			}
		} catch (Exception ex) {
			Log.w(TAG, "Could not start LiteService", ex);
		}
	}

	private void stopLiteService() {
		try {
			stopService(new android.content.Intent(this, LiteService.class));
		} catch (Exception ex) {
			Log.w(TAG, "Could not stop LiteService", ex);
		}
	}

	/**
	 * Android Back follows the desktop Escape key while logged in: it closes the
	 * right-click menu, an input box, a modal interface or another side tab
	 * before it asks to exit. Returns false when not in game (login screen), so
	 * the caller shows the exit dialog at once.
	 */
	private boolean handleBackInGame() {
		if (rt4.client.gameState != 30) {
			return false;
		}
		GameActions.post(() -> {
			if (closeOpenMenu()) {
				return;
			}
			if (!EscapeClose.handleBack()) {
				GameActions.postToMain(this::showExitDialog);
			}
		});
		return true;
	}

	/** Closes an open right-click menu the way a tap outside it does. */
	private static boolean closeOpenMenu() {
		if (!Cs1ScriptRunner.isMenuOpen) {
			return false;
		}
		int menuX = InterfaceList.menuX;
		int menuY = InterfaceList.menuY;
		int menuWidth = InterfaceList.menuWidth;
		int menuHeight = InterfaceList.menuHeight;
		Cs1ScriptRunner.isMenuOpen = false;
		if (menuWidth > 0 && menuHeight > 0) {
			InterfaceList.redrawScreen(menuX, menuWidth, menuY, menuHeight);
		}
		Mouse.cancelPress();
		return true;
	}

	/** Back asks before closing so a stray press does not disconnect the game. */
	private void showExitDialog() {
		if (exitDialogOpen || isFinishing()) {
			return;
		}
		exitDialogOpen = true;
		int pad = Math.round(20 * getResources().getDisplayMetrics().density);
		LinearLayout layout = new LinearLayout(this);
		layout.setOrientation(LinearLayout.VERTICAL);
		layout.setPadding(pad, pad, pad, pad);
		layout.setBackgroundColor(0xFF1E1E1E);

		TextView title = new TextView(this);
		title.setText("Exit 9Lite?");
		title.setTextColor(0xFFDC8A00);
		title.setTextSize(20);
		title.setTypeface(null, android.graphics.Typeface.BOLD);
		layout.addView(title);

		TextView message = new TextView(this);
		message.setText("Do you want to close the game?");
		message.setTextColor(0xFFC6C6C6);
		message.setTextSize(15);
		message.setPadding(0, Math.round(10 * getResources().getDisplayMetrics().density), 0,
				Math.round(16 * getResources().getDisplayMetrics().density));
		layout.addView(message);

		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(android.view.Gravity.END);
		Button cancel = new Button(this);
		cancel.setText("Cancel");
		cancel.setAllCaps(false);
		cancel.setTextColor(0xFFC6C6C6);
		cancel.setBackgroundColor(0xFF4D4D4D);
		row.addView(cancel, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		Button exit = new Button(this);
		exit.setText("Exit");
		exit.setAllCaps(false);
		exit.setTextColor(0xFF1E1E1E);
		exit.setBackgroundColor(0xFFDC8A00);
		LinearLayout.LayoutParams exitLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		exitLp.leftMargin = Math.round(8 * getResources().getDisplayMetrics().density);
		row.addView(exit, exitLp);
		layout.addView(row);

		final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
				.setView(layout)
				.create();
		dialog.setOnCancelListener(d -> exitDialogOpen = false);
		cancel.setOnClickListener(v -> {
			exitDialogOpen = false;
			dialog.dismiss();
		});
		exit.setOnClickListener(v -> {
			exitDialogOpen = false;
			dialog.dismiss();
			stopLiteService();
			finish();
		});
		dialog.show();
		if (dialog.getWindow() != null) {
			dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF1E1E1E));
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
