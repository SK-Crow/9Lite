package com.lite2009.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;

import rt4.ChatInput;
import rt4.Component;
import rt4.GlobalConfig;
import rt4.InterfaceList;
import rt4.Keyboard;
import rt4.LoginManager;
import rt4.client;

/**
 * Android soft keyboard bridge.
 *
 * <p>A tiny invisible EditText owns the IME connection. Every edit it sees is
 * reduced to insertions and deletions and pushed into the client's Keyboard
 * queues, so typing reaches the same interface scripts as a desktop keyboard.
 * Autocorrect and suggestions are switched off for in-game input.</p>
 */
final class KeyboardInput {
	private final Activity activity;
	private final EditText editText;
	private final InputMethodManager imm;
	private String lastText = "";
	private boolean suppress;

	KeyboardInput(Activity activity, FrameLayout parent) {
		this.activity = activity;
		this.editText = new EditText(activity);
		this.editText.setBackgroundColor(Color.TRANSPARENT);
		this.editText.setTextColor(Color.TRANSPARENT);
		this.editText.setCursorVisible(false);
		this.editText.setSingleLine(true);
		this.editText.setAlpha(0.01F);
		this.editText.setInputType(InputType.TYPE_CLASS_TEXT
				| InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
				| InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
		this.editText.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI
				| EditorInfo.IME_FLAG_NO_FULLSCREEN
				| EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
				| EditorInfo.IME_ACTION_DONE);
		this.editText.setShowSoftInputOnFocus(true);
		this.editText.setOnEditorActionListener((view, actionId, event) -> {
			boolean enter = actionId == EditorInfo.IME_ACTION_DONE
					|| actionId == EditorInfo.IME_ACTION_SEND
					|| actionId == EditorInfo.IME_ACTION_GO
					|| actionId == EditorInfo.IME_ACTION_NEXT
					|| actionId == EditorInfo.IME_NULL;
			if (enter || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
				sendEnter();
				clearBuffer();
				return true;
			}
			return false;
		});
		this.editText.addTextChangedListener(new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
			}

			@Override
			public void afterTextChanged(Editable s) {
				if (suppress) {
					return;
				}
				String newText = s.toString();
				processChange(lastText, newText);
				lastText = newText;
				if (newText.length() > 128) {
					clearBuffer();
				}
			}
		});
		FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(1, 1);
		parent.addView(editText, params);
		this.imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
	}

	private void clearBuffer() {
		suppress = true;
		editText.setText("");
		suppress = false;
		lastText = "";
	}

	private void processChange(String oldText, String newText) {
		int prefix = 0;
		int oldLength = oldText.length();
		int newLength = newText.length();
		while (prefix < oldLength && prefix < newLength && oldText.charAt(prefix) == newText.charAt(prefix)) {
			prefix++;
		}
		int oldEnd = oldLength;
		int newEnd = newLength;
		while (oldEnd > prefix && newEnd > prefix && oldText.charAt(oldEnd - 1) == newText.charAt(newEnd - 1)) {
			oldEnd--;
			newEnd--;
		}
		int deleted = oldEnd - prefix;
		for (int i = 0; i < deleted; i++) {
			sendBackspace();
		}
		for (int i = prefix; i < newEnd; i++) {
			char c = newText.charAt(i);
			if (c >= 32 && c != 127) {
				Keyboard.androidKeyTyped(c);
			} else if (c == '\n' || c == '\r') {
				sendEnter();
			}
		}
	}

	private static void sendBackspace() {
		Keyboard.androidKeyDown(Keyboard.KEY_BACK_SPACE);
		Keyboard.androidKeyUp(Keyboard.KEY_BACK_SPACE);
	}

	private static void sendEnter() {
		Keyboard.androidKeyDown(Keyboard.KEY_ENTER);
		Keyboard.androidKeyUp(Keyboard.KEY_ENTER);
	}

	void focus() {
		editText.requestFocus();
	}

	void showSoftKeyboard() {
		clearBuffer();
		editText.requestFocus();
		editText.post(() -> {
			if (imm != null) {
				imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT);
			}
		});
	}

	void hideSoftKeyboard() {
		if (imm != null) {
			imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
		}
	}

	private volatile int imeBottom;

	/** IME inset height from the root window insets (0 when the keyboard is hidden). */
	void setImeBottom(int bottom) {
		this.imeBottom = bottom;
	}

	boolean isSoftKeyboardVisible() {
		return imeBottom > 0;
	}

	/**
	 * Whether a tap at fixed-SD canvas coordinates should bring up the soft
	 * keyboard: a text field on the login screen, the chatbox line, or an input
	 * dialog's key field.
	 */
	boolean shouldShowForTap(int x, int y) {
		if (client.gameState == 10) {
			if (!isLoginFormShown()) {
				return false;
			}
			// The login interfaces draw their username and password boxes in
			// the middle of the scroll; this rectangle covers both fields.
			return x >= 275 && x <= 495 && y >= 240 && y <= 375;
		}
		if (client.gameState == 30) {
			if (ChatInput.activeDialogAbort() != null) {
				return true;
			}
			// The frame's own chatbox rectangle: the fixed-SD constants (0..520, 330..478)
			// are wrong in resizable SD, where the chatbox sits at the bottom of the canvas.
			// With tap-through chat on, a chatbox tap goes to the world instead (the
			// keyboard button still opens the soft keyboard).
			return ChatInput.isFocused() && InterfaceList.isOverChatBox(x, y) && !GlobalConfig.TOUCH_CHAT_THROUGH;
		}
		return false;
	}

	private boolean isLoginFormShown() {
		Component[] children = InterfaceList.components[LoginManager.loginScreenId];
		if (children == null) {
			return false;
		}
		boolean username = false;
		boolean password = false;
		for (Component child : children) {
			if (child == null || child.text == null || !ChatInput.isVisible(child)) {
				continue;
			}
			String text = child.text.toString();
			if (text.equals("Username:")) {
				username = true;
			} else if (text.equals("Password:")) {
				password = true;
			}
		}
		return username && password;
	}

}
