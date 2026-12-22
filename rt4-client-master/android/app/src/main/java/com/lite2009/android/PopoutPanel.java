package com.lite2009.android;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rt4.Camera;
import rt4.Cheat;
import rt4.JagString;
import rt4.Player;
import rt4.PlayerList;
import rt4.PlayerSkillXpTable;
import rt4.client;

/**
 * 2009Lite Android popout panel: a small button at the bottom left with three
 * modes like stock mobile — hidden (small button only), compact and expanded.
 * The card has four pages: Status (live name, combat level, hitpoints, prayer,
 * run energy, and in expanded mode world position and total XP), Notes (a
 * plain text editor), Session (time played, XP gained and XP per hour since
 * login, and in expanded mode the top three skills by XP gained) and Cmd
 * (Commands: a command field and Send button that run a server command through
 * Cheat.execute, the same path as typing :: in chat, plus a horizontal row of
 * teleport buttons read from assets/teleports.txt, the same list the desktop
 * Commands panel uses). The mode is saved as
 * popoutMode, the page as popoutPage and the text as popoutNotes in
 * files/config.json. Shown only while logged in.
 */
final class PopoutPanel {
	interface Host {
		boolean canShow();
	}

	private static final int HIDDEN = 0;
	private static final int COMPACT = 1;
	private static final int EXPANDED = 2;
	private static final String[] MODE_NAMES = {"hidden", "compact", "expanded"};
	private static final int STATUS_PAGE = 0;
	private static final int NOTES_PAGE = 1;
	private static final int SESSION_PAGE = 2;
	private static final int COMMANDS_PAGE = 3;
	private static final String[] PAGE_NAMES = {"Status", "Notes", "Session", "Commands"};
	private static final String[] SKILL_NAMES = {
			"Attack", "Defence", "Strength", "Hitpoints", "Ranged", "Prayer", "Magic", "Cooking",
			"Woodcutting", "Fletching", "Fishing", "Firemaking", "Crafting", "Smithing", "Mining",
			"Herblore", "Agility", "Thieving", "Slayer", "Farming", "Runecrafting", "Hunter",
			"Construction", "Summoning"
	};
	private static final int COLOR_BG = 0xCC101010;
	private static final int COLOR_BUTTON = 0x99101010;
	private static final int COLOR_TEXT = 0xFFC6C6C6;
	private static final int COLOR_MUTED = 0xFFA5A5A5;
	private static final int COLOR_ORANGE = 0xFFDC8A00;

	private final Activity activity;
	private final Host host;
	private final LinearLayout panel;
	private final LinearLayout card;
	private final Button toggle;
	private final TextView statusTab;
	private final TextView notesTab;
	private final TextView sessionTab;
	private final TextView cmdTab;
	private final LinearLayout statusPage;
	private final LinearLayout notesPage;
	private final LinearLayout sessionPage;
	private final LinearLayout cmdPage;
	private final EditText cmdInput;
	private final TextView cmdStatus;
	private final EditText notesInput;
	private final LinearLayout.LayoutParams notesLp;
	private final TextView nameValue;
	private final TextView combatValue;
	private final TextView hpValue;
	private final TextView prayerValue;
	private final TextView runValue;
	private final TextView positionValue;
	private final TextView xpValue;
	private final TextView timeValue;
	private final TextView gainValue;
	private final TextView perHourValue;
	private final TextView top1Value;
	private final TextView top2Value;
	private final TextView top3Value;
	private final View[] extraRows;
	private final View[] sessionExtraRows;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private final long[] baselineXp = new long[24];
	private boolean attached = true;
	private boolean shown;
	private boolean inGame;
	private long sessionStartMs;
	private int mode;
	private int page;

	private final Runnable tick = new Runnable() {
		@Override
		public void run() {
			if (!attached) {
				return;
			}
			final boolean show = host.canShow() && client.gameState == 30;
			if (show != shown) {
				shown = show;
				panel.setVisibility(show ? View.VISIBLE : View.GONE);
			}
			if (show && !inGame && sessionReady()) {
				inGame = true;
				startSession();
			} else if (!show && inGame) {
				inGame = false;
			}
			if (show && mode != HIDDEN) {
				if (page == STATUS_PAGE) {
					update();
				} else if (page == SESSION_PAGE) {
					updateSession();
				}
			}
			mainHandler.postDelayed(this, 500L);
		}
	};

	PopoutPanel(Activity activity, FrameLayout root, Host host) {
		this.activity = activity;
		this.host = host;
		this.mode = Math.max(HIDDEN, Math.min(EXPANDED, AppConfig.getInt("popoutMode", HIDDEN)));
		this.page = Math.max(STATUS_PAGE, Math.min(COMMANDS_PAGE, AppConfig.getInt("popoutPage", STATUS_PAGE)));

		panel = new LinearLayout(activity);
		panel.setOrientation(LinearLayout.VERTICAL);
		panel.setGravity(Gravity.START);
		panel.setClickable(false);
		panel.setVisibility(View.GONE);

		card = new LinearLayout(activity);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setBackground(roundRect(COLOR_BG, dp(6)));
		card.setPadding(dp(6), dp(4), dp(6), dp(4));
		card.setClickable(true);

		LinearLayout header = new LinearLayout(activity);
		header.setOrientation(LinearLayout.HORIZONTAL);
		statusTab = new TextView(activity);
		statusTab.setText("Status");
		statusTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		statusTab.setTypeface(null, android.graphics.Typeface.BOLD);
		statusTab.setIncludeFontPadding(false);
		statusTab.setPadding(0, 0, dp(6), 0);
		statusTab.setOnClickListener(view -> showPage(STATUS_PAGE));
		header.addView(statusTab, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		notesTab = new TextView(activity);
		notesTab.setText("Notes");
		notesTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		notesTab.setTypeface(null, android.graphics.Typeface.BOLD);
		notesTab.setIncludeFontPadding(false);
		notesTab.setPadding(0, 0, dp(6), 0);
		notesTab.setOnClickListener(view -> showPage(NOTES_PAGE));
		header.addView(notesTab, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		sessionTab = new TextView(activity);
		sessionTab.setText("Session");
		sessionTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		sessionTab.setTypeface(null, android.graphics.Typeface.BOLD);
		sessionTab.setIncludeFontPadding(false);
		sessionTab.setPadding(0, 0, dp(6), 0);
		sessionTab.setOnClickListener(view -> showPage(SESSION_PAGE));
		header.addView(sessionTab, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		cmdTab = new TextView(activity);
		cmdTab.setText("Cmd");
		cmdTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		cmdTab.setTypeface(null, android.graphics.Typeface.BOLD);
		cmdTab.setIncludeFontPadding(false);
		cmdTab.setOnClickListener(view -> showPage(COMMANDS_PAGE));
		header.addView(cmdTab, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		card.addView(header, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		statusPage = new LinearLayout(activity);
		statusPage.setOrientation(LinearLayout.VERTICAL);
		card.addView(statusPage, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		nameValue = addRow(statusPage, "Name");
		combatValue = addRow(statusPage, "Combat");
		hpValue = addRow(statusPage, "Hitpoints");
		prayerValue = addRow(statusPage, "Prayer");
		runValue = addRow(statusPage, "Run");
		positionValue = addRow(statusPage, "Position");
		xpValue = addRow(statusPage, "Total XP");
		extraRows = new View[]{((View) positionValue.getParent()), ((View) xpValue.getParent())};

		notesPage = new LinearLayout(activity);
		notesPage.setOrientation(LinearLayout.VERTICAL);
		notesInput = new EditText(activity);
		notesInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		notesInput.setIncludeFontPadding(false);
		notesInput.setTextColor(COLOR_TEXT);
		notesInput.setHintTextColor(COLOR_MUTED);
		notesInput.setHint("Notes");
		notesInput.setBackground(roundRect(0x66000000, dp(3)));
		notesInput.setPadding(dp(4), dp(3), dp(4), dp(3));
		notesInput.setGravity(Gravity.TOP | Gravity.START);
		notesInput.setSingleLine(false);
		notesInput.setInputType(InputType.TYPE_CLASS_TEXT
				| InputType.TYPE_TEXT_FLAG_MULTI_LINE
				| InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		notesInput.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
		notesInput.setText(AppConfig.getString("popoutNotes", ""));
		notesInput.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence text, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence text, int start, int before, int count) {
			}

			@Override
			public void afterTextChanged(Editable text) {
				AppConfig.putString("popoutNotes", text.toString());
			}
		});
		notesLp = new LinearLayout.LayoutParams(dp(135), dp(48));
		notesPage.addView(notesInput, notesLp);
		Button notesShare = new Button(activity);
		notesShare.setAllCaps(false);
		notesShare.setText("Share");
		notesShare.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		notesShare.setPadding(0, 0, 0, 0);
		notesShare.setMinWidth(0);
		notesShare.setMinimumWidth(0);
		notesShare.setMinHeight(0);
		notesShare.setMinimumHeight(0);
		notesShare.setTextColor(COLOR_TEXT);
		notesShare.setBackground(roundRect(0x99101010, dp(3)));
		notesShare.setContentDescription("Share notes");
		notesShare.setOnClickListener(view -> shareNotes());
		Button notesCopy = new Button(activity);
		notesCopy.setAllCaps(false);
		notesCopy.setText("Copy");
		notesCopy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		notesCopy.setPadding(0, 0, 0, 0);
		notesCopy.setMinWidth(0);
		notesCopy.setMinimumWidth(0);
		notesCopy.setMinHeight(0);
		notesCopy.setMinimumHeight(0);
		notesCopy.setTextColor(COLOR_TEXT);
		notesCopy.setBackground(roundRect(0x99101010, dp(3)));
		notesCopy.setContentDescription("Copy notes");
		notesCopy.setOnClickListener(view -> copyNotes());
		LinearLayout notesActions = new LinearLayout(activity);
		notesActions.setOrientation(LinearLayout.HORIZONTAL);
		notesActions.addView(notesCopy, new LinearLayout.LayoutParams(dp(64), dp(20)));
		LinearLayout.LayoutParams shareLp = new LinearLayout.LayoutParams(dp(66), dp(20));
		shareLp.leftMargin = dp(3);
		notesActions.addView(notesShare, shareLp);
		LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(dp(133), dp(20));
		actionsLp.topMargin = dp(3);
		notesPage.addView(notesActions, actionsLp);
		card.addView(notesPage, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		sessionPage = new LinearLayout(activity);
		sessionPage.setOrientation(LinearLayout.VERTICAL);
		card.addView(sessionPage, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		timeValue = addRow(sessionPage, "Time");
		gainValue = addRow(sessionPage, "XP gained");
		perHourValue = addRow(sessionPage, "XP / hour");
		top1Value = addRow(sessionPage, "Top 1");
		top2Value = addRow(sessionPage, "Top 2");
		top3Value = addRow(sessionPage, "Top 3");
		sessionExtraRows = new View[]{((View) top1Value.getParent()), ((View) top2Value.getParent()),
				((View) top3Value.getParent())};
		Button sessionReset = new Button(activity);
		sessionReset.setAllCaps(false);
		sessionReset.setText("Reset");
		sessionReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		sessionReset.setPadding(0, 0, 0, 0);
		sessionReset.setMinWidth(0);
		sessionReset.setMinimumWidth(0);
		sessionReset.setMinHeight(0);
		sessionReset.setMinimumHeight(0);
		sessionReset.setTextColor(COLOR_TEXT);
		sessionReset.setBackground(roundRect(0x99101010, dp(3)));
		sessionReset.setContentDescription("Reset session");
		sessionReset.setOnClickListener(view -> {
			if (sessionReady()) {
				startSession();
				updateSession();
			}
		});
		LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(dp(133), dp(20));
		resetLp.topMargin = dp(3);
		sessionPage.addView(sessionReset, resetLp);

		cmdPage = new LinearLayout(activity);
		cmdPage.setOrientation(LinearLayout.VERTICAL);
		card.addView(cmdPage, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		LinearLayout cmdRow = new LinearLayout(activity);
		cmdRow.setOrientation(LinearLayout.HORIZONTAL);
		cmdRow.setGravity(Gravity.CENTER_VERTICAL);
		cmdInput = new EditText(activity);
		cmdInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		cmdInput.setIncludeFontPadding(false);
		cmdInput.setTextColor(COLOR_TEXT);
		cmdInput.setHintTextColor(COLOR_MUTED);
		cmdInput.setHint("Command, e.g. to lumbridge");
		cmdInput.setBackground(roundRect(0x66000000, dp(3)));
		cmdInput.setPadding(dp(4), dp(3), dp(4), dp(3));
		cmdInput.setSingleLine(true);
		cmdInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		cmdInput.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
		cmdInput.setOnEditorActionListener((view, actionId, event) -> {
			if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE
					|| actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_NULL) {
				sendCommand();
				return true;
			}
			return false;
		});
		cmdRow.addView(cmdInput, new LinearLayout.LayoutParams(dp(96), dp(20)));
		Button cmdSend = new Button(activity);
		cmdSend.setAllCaps(false);
		cmdSend.setText("Send");
		cmdSend.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		cmdSend.setPadding(0, 0, 0, 0);
		cmdSend.setMinWidth(0);
		cmdSend.setMinimumWidth(0);
		cmdSend.setMinHeight(0);
		cmdSend.setMinimumHeight(0);
		cmdSend.setTextColor(COLOR_TEXT);
		cmdSend.setBackground(roundRect(0x99101010, dp(3)));
		cmdSend.setOnClickListener(view -> sendCommand());
		LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(dp(34), dp(20));
		sendLp.leftMargin = dp(3);
		cmdRow.addView(cmdSend, sendLp);
		cmdPage.addView(cmdRow, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		cmdStatus = new TextView(activity);
		cmdStatus.setText("Same as typing :: in chat");
		cmdStatus.setTextColor(COLOR_MUTED);
		cmdStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		cmdStatus.setIncludeFontPadding(false);
		cmdStatus.setPadding(0, dp(3), 0, 0);
		cmdPage.addView(cmdStatus, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		HorizontalScrollView teleRow = new HorizontalScrollView(activity);
		teleRow.setHorizontalScrollBarEnabled(false);
		LinearLayout teleButtons = new LinearLayout(activity);
		teleButtons.setOrientation(LinearLayout.HORIZONTAL);
		teleRow.addView(teleButtons, new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
		List<String> teleports = loadTeleports();
		for (int i = 0; i < teleports.size(); i++) {
			addTeleportButton(teleButtons, teleports.get(i));
		}
		LinearLayout.LayoutParams teleLp = new LinearLayout.LayoutParams(dp(133), dp(22));
		teleLp.topMargin = dp(3);
		cmdPage.addView(teleRow, teleLp);

		toggle = new Button(activity);
		toggle.setAllCaps(false);
		toggle.setText("\u2261");
		toggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
		toggle.setPadding(0, 0, 0, 0);
		toggle.setMinWidth(0);
		toggle.setMinimumWidth(0);
		toggle.setMinHeight(0);
		toggle.setMinimumHeight(0);
		toggle.setOnClickListener(view -> cycleMode());
		LinearLayout.LayoutParams toggleLp = new LinearLayout.LayoutParams(dp(40), dp(40));
		toggleLp.topMargin = dp(4);

		LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
		panel.addView(card, cardLp);
		panel.addView(toggle, toggleLp);

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
				FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
		lp.gravity = Gravity.BOTTOM | Gravity.START;
		lp.leftMargin = dp(8);
		lp.bottomMargin = dp(40);
		root.addView(panel, lp);
		applyMode();
		applyPage();
		mainHandler.postDelayed(tick, 250L);
	}

	private TextView addRow(LinearLayout parent, String label) {
		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setPadding(0, 0, 0, 0);
		TextView key = new TextView(activity);
		key.setText(label);
		key.setTextColor(COLOR_MUTED);
		key.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		key.setIncludeFontPadding(false);
		key.setPadding(0, 0, dp(8), 0);
		row.addView(key, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		TextView value = new TextView(activity);
		value.setText("-");
		value.setTextColor(COLOR_TEXT);
		value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		value.setIncludeFontPadding(false);
		row.addView(value, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		parent.addView(row, new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		return value;
	}

	private void cycleMode() {
		mode = (mode + 1) % 3;
		AppConfig.putInt("popoutMode", mode);
		applyMode();
		if (mode == HIDDEN) {
			hideKeyboard();
		}
		if (mode != HIDDEN) {
			if (page == STATUS_PAGE) {
				update();
			} else if (page == SESSION_PAGE) {
				updateSession();
			}
		}
		Toast.makeText(activity, "Panel: " + MODE_NAMES[mode], Toast.LENGTH_SHORT).show();
	}

	/** Hotkey action: same as tapping the panel button. */
	void cycleModeFromHotkey() {
		cycleMode();
	}

	/** Hotkey action: open the Notes page in expanded mode. */
	void openNotesFromHotkey() {
		showPage(NOTES_PAGE);
		mode = EXPANDED;
		AppConfig.putInt("popoutMode", mode);
		applyMode();
		Toast.makeText(activity, "Panel: Notes", Toast.LENGTH_SHORT).show();
	}

	private void showPage(int newPage) {
		if (page == newPage) {
			return;
		}
		hideKeyboard();
		page = newPage;
		AppConfig.putInt("popoutPage", page);
		applyPage();
		if (mode != HIDDEN) {
			if (page == STATUS_PAGE) {
				update();
			} else if (page == SESSION_PAGE) {
				updateSession();
			}
		}
	}

	boolean isTextInputFocused() {
		return notesInput.hasFocus() || cmdInput.hasFocus();
	}

	void hideTextKeyboard() {
		hideKeyboard();
	}

	private List<String> loadTeleports() {
		final List<String> names = new ArrayList<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
				activity.getAssets().open("teleports.txt"), "UTF-8"))) {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				int bar = line.indexOf('|');
				names.add(bar > 0 ? line.substring(0, bar) : line);
			}
		} catch (Exception ex) {
			android.util.Log.w("2009Lite", "Could not read teleports.txt", ex);
		}
		return names;
	}

	private void addTeleportButton(LinearLayout row, String name) {
		Button button = new Button(activity);
		button.setAllCaps(false);
		button.setText(teleportLabel(name));
		button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
		button.setPadding(dp(4), 0, dp(4), 0);
		button.setMinWidth(0);
		button.setMinimumWidth(0);
		button.setMinHeight(0);
		button.setMinimumHeight(0);
		button.setTextColor(COLOR_TEXT);
		button.setBackground(roundRect(0x99101010, dp(3)));
		button.setContentDescription("Teleport " + teleportLabel(name));
		button.setOnClickListener(view -> runCommand("to " + name));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT, dp(18));
		lp.rightMargin = dp(2);
		row.addView(button, lp);
	}

	private static String teleportLabel(String name) {
		final StringBuilder label = new StringBuilder(name.length());
		for (String word : name.split(" ")) {
			if (word.isEmpty()) {
				continue;
			}
			if (label.length() > 0) {
				label.append(' ');
			}
			label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return label.toString();
	}

	private void sendCommand() {
		String command = cmdInput.getText().toString().trim();
		while (command.startsWith("::")) {
			command = command.substring(2).trim();
		}
		if (command.isEmpty()) {
			return;
		}
		runCommand(command);
	}

	private void runCommand(String command) {
		final String name = command;
		GameActions.post(() -> {
			try {
				Cheat.execute(JagString.parse("::" + name));
			} catch (RuntimeException ex) {
				android.util.Log.w("2009Lite", "Command failed: ::" + name, ex);
			}
		});
		cmdStatus.setText("Queued ::" + name);
		hideKeyboard();
	}

	private void hideKeyboard() {
		notesInput.clearFocus();
		cmdInput.clearFocus();
		InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
		if (imm != null) {
			imm.hideSoftInputFromWindow(notesInput.getWindowToken(), 0);
		}
	}

	/** Shares the Notes text through Android's share sheet. */
	/** Copies the Notes text to the Android clipboard. */
	private void copyNotes() {
		final String text = notesInput.getText().toString();
		if (text.trim().isEmpty()) {
			Toast.makeText(activity, "Notes are empty", Toast.LENGTH_SHORT).show();
			return;
		}
		ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
		if (clipboard == null) {
			Toast.makeText(activity, "Clipboard not available", Toast.LENGTH_SHORT).show();
			return;
		}
		clipboard.setPrimaryClip(ClipData.newPlainText("9Lite notes", text));
		Toast.makeText(activity, "Notes copied", Toast.LENGTH_SHORT).show();
	}

	private void shareNotes() {
		final String text = notesInput.getText().toString();
		if (text.trim().isEmpty()) {
			Toast.makeText(activity, "Notes are empty", Toast.LENGTH_SHORT).show();
			return;
		}
		hideTextKeyboard();
		Intent send = new Intent(Intent.ACTION_SEND);
		send.setType("text/plain");
		send.putExtra(Intent.EXTRA_TEXT, text);
		activity.startActivity(Intent.createChooser(send, "Share notes"));
	}

	private void applyMode() {
		card.setVisibility(mode == HIDDEN ? View.GONE : View.VISIBLE);
		for (int i = 0; i < extraRows.length; i++) {
			extraRows[i].setVisibility(mode == EXPANDED ? View.VISIBLE : View.GONE);
		}
		for (int i = 0; i < sessionExtraRows.length; i++) {
			sessionExtraRows[i].setVisibility(mode == EXPANDED ? View.VISIBLE : View.GONE);
		}
		notesLp.height = mode == EXPANDED ? dp(80) : dp(48);
		notesInput.setLayoutParams(notesLp);
		toggle.setTextColor(mode == HIDDEN ? COLOR_TEXT : COLOR_ORANGE);
		toggle.setBackground(roundRect(mode == HIDDEN ? COLOR_BUTTON : 0xCC7A3A00, dp(6)));
		toggle.setContentDescription("9Lite panel (" + MODE_NAMES[mode] + ")");
	}

	private void applyPage() {
		statusPage.setVisibility(page == STATUS_PAGE ? View.VISIBLE : View.GONE);
		notesPage.setVisibility(page == NOTES_PAGE ? View.VISIBLE : View.GONE);
		sessionPage.setVisibility(page == SESSION_PAGE ? View.VISIBLE : View.GONE);
		cmdPage.setVisibility(page == COMMANDS_PAGE ? View.VISIBLE : View.GONE);
		statusTab.setTextColor(page == STATUS_PAGE ? COLOR_ORANGE : COLOR_MUTED);
		notesTab.setTextColor(page == NOTES_PAGE ? COLOR_ORANGE : COLOR_MUTED);
		sessionTab.setTextColor(page == SESSION_PAGE ? COLOR_ORANGE : COLOR_MUTED);
		cmdTab.setTextColor(page == COMMANDS_PAGE ? COLOR_ORANGE : COLOR_MUTED);
		statusTab.setContentDescription("Panel page: " + PAGE_NAMES[STATUS_PAGE]
				+ (page == STATUS_PAGE ? " (selected)" : ""));
		notesTab.setContentDescription("Panel page: " + PAGE_NAMES[NOTES_PAGE]
				+ (page == NOTES_PAGE ? " (selected)" : ""));
		sessionTab.setContentDescription("Panel page: " + PAGE_NAMES[SESSION_PAGE]
				+ (page == SESSION_PAGE ? " (selected)" : ""));
		cmdTab.setContentDescription("Panel page: " + PAGE_NAMES[COMMANDS_PAGE]
				+ (page == COMMANDS_PAGE ? " (selected)" : ""));
	}

	private void update() {
		final Player self = PlayerList.self;
		final String name = self != null && self.username != null ? self.username.toString() : "-";
		final int combat = self == null ? 0 : self.combatLevel;
		final int hp = PlayerSkillXpTable.boostedLevels[3];
		final int hpBase = PlayerSkillXpTable.baseLevels[3];
		final int prayer = PlayerSkillXpTable.boostedLevels[5];
		final int prayerBase = PlayerSkillXpTable.baseLevels[5];
		final int x = self == null ? 0 : Camera.originX + (self.xFine >> 7);
		final int y = self == null ? 0 : Camera.originY + (self.yFine >> 7);
		long totalXp = 0L;
		for (int i = 0; i < 24; i++) {
			totalXp += PlayerSkillXpTable.experience[i];
		}
		nameValue.setText(name);
		combatValue.setText(String.valueOf(combat));
		hpValue.setText(hp + " / " + hpBase);
		prayerValue.setText(prayer + " / " + prayerBase);
		runValue.setText(Player.runEnergy + "%");
		positionValue.setText(x + ", " + y + "  plane " + Player.plane);
		xpValue.setText(String.format(Locale.US, "%,d", totalXp));
	}

	/** XP and levels arrive after login, at the welcome screen; wait for them. */
	private static boolean sessionReady() {
		return PlayerList.self != null && PlayerSkillXpTable.experience[3] > 0;
	}

	private void startSession() {
		sessionStartMs = SystemClock.elapsedRealtime();
		for (int i = 0; i < baselineXp.length; i++) {
			baselineXp[i] = PlayerSkillXpTable.experience[i];
		}
	}

	private void updateSession() {
		final long elapsed = Math.max(0L, SystemClock.elapsedRealtime() - sessionStartMs);
		final long[] gains = new long[24];
		long gained = 0L;
		for (int i = 0; i < gains.length; i++) {
			gains[i] = Math.max(0L, PlayerSkillXpTable.experience[i] - baselineXp[i]);
			gained += gains[i];
		}
		timeValue.setText(formatDuration(elapsed));
		gainValue.setText(String.format(Locale.US, "%,d", gained));
		if (elapsed >= 5000L && gained > 0L) {
			perHourValue.setText(String.format(Locale.US, "%,d", gained * 3600000L / elapsed));
		} else {
			perHourValue.setText("-");
		}
		int first = -1;
		int second = -1;
		int third = -1;
		for (int i = 0; i < gains.length; i++) {
			if (gains[i] <= 0L) {
				continue;
			}
			if (first < 0 || gains[i] > gains[first]) {
				third = second;
				second = first;
				first = i;
			} else if (second < 0 || gains[i] > gains[second]) {
				third = second;
				second = i;
			} else if (third < 0 || gains[i] > gains[third]) {
				third = i;
			}
		}
		top1Value.setText(skillGain(first, gains));
		top2Value.setText(skillGain(second, gains));
		top3Value.setText(skillGain(third, gains));
	}

	private static String skillGain(int index, long[] gains) {
		if (index < 0) {
			return "-";
		}
		return SKILL_NAMES[index] + " +" + String.format(Locale.US, "%,d", gains[index]);
	}

	private static String formatDuration(long millis) {
		final long totalSeconds = millis / 1000L;
		final long hours = totalSeconds / 3600L;
		final long minutes = (totalSeconds % 3600L) / 60L;
		final long seconds = totalSeconds % 60L;
		if (hours > 0L) {
			return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
		}
		return String.format(Locale.US, "%02d:%02d", minutes, seconds);
	}

	void stop() {
		attached = false;
		mainHandler.removeCallbacks(tick);
	}

	private GradientDrawable roundRect(int color, int radius) {
		GradientDrawable shape = new GradientDrawable();
		shape.setColor(color);
		shape.setCornerRadius(radius);
		return shape;
	}

	private int dp(int value) {
		return Math.round(value * activity.getResources().getDisplayMetrics().density);
	}
}
