package net.ninelite.android;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * 9Lite Android client (Phase 0 spike): starts the embedded OpenJDK 17 JVM running the real
 * desktop 9Lite shell (LiteUI), shows Caciocavallo's virtual screen and forwards touch/keyboard
 * input back to AWT.
 */
public final class MainActivity extends Activity {
    private static final String TAG = "9LiteAndroid";
    private static final int VIRTUAL_HEIGHT = 600;
    private static final String PREFS = "9lite";
    private static final String KEY_SERVER_ADDRESS = "serverAddress";
    private static final String DEFAULT_SERVER_ADDRESS = "play.2009scape.org";
    private String serverAddress;

    private FrameView frameView;
    private FrameLayout gameArea;
    private TextView status;
    private EditText editText;
    private InputClient input;
    private final AudioServer audioServer = new AudioServer();
    private InputMethodManager imm;
    private File keyboardStateFile;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private int lastImeHeight = -1;
    private TextView menuButton;
    private int menuBaseMargin;
    private int lastMenuInset = -1;
    private volatile boolean running = true;
    /** True while the activity is in the background; the frame reader skips drawing. */
    private volatile boolean paused;
    private File dataRoot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        input = new InputClient();
        imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

        FrameLayout root = new FrameLayout(this);
        gameArea = new FrameLayout(this);
        root.addView(gameArea, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        frameView = new FrameView(this);
        frameView.setInputSink(input);
        gameArea.addView(frameView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setBackgroundColor(0xCC000000);
        status.setTextSize(14f);
        status.setPadding(24, 16, 24, 16);
        status.setText("Starting 9Lite...");
        FrameLayout.LayoutParams statusLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.START);
        gameArea.addView(status, statusLp);

        editText = new EditText(this);
        editText.setAlpha(0.01f);
        editText.setBackground(null);
        editText.setCursorVisible(false);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        editText.addTextChangedListener(new TextWatcher() {
            private boolean clearing;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (clearing) {
                    return;
                }
                String text = s.toString();
                if (!text.isEmpty()) {
                    for (int i = 0; i < text.length(); i++) {
                        input.charTyped(text.charAt(i));
                    }
                    clearing = true;
                    editText.setText("");
                    clearing = false;
                }
            }
        });
        editText.setOnEditorActionListener((v, actionId, event) -> {
            input.key('\n', 10, true);
            input.key('\n', 10, false);
            return true;
        });
        editText.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (keyCode == KeyEvent.KEYCODE_DEL) {
                    input.key('\b', 8, true);
                    input.key('\b', 8, false);
                    return true;
                }
                if (keyCode == KeyEvent.KEYCODE_ENTER) {
                    input.key('\n', 10, true);
                    input.key('\n', 10, false);
                    return true;
                }
            }
            return false;
        });
        gameArea.addView(editText, new FrameLayout.LayoutParams(1, 1, Gravity.BOTTOM | Gravity.START));

        menuButton = new TextView(this);
        menuButton.setText("\u2630");
        menuButton.setTextColor(Color.WHITE);
        menuButton.setTextSize(18f);
        menuButton.setGravity(Gravity.CENTER);
        menuButton.setBackgroundColor(0x88000000);
        int menuSize = Math.round(40 * getResources().getDisplayMetrics().density);
        // Top centre, not top right: the right edge is the 9Lite sidebar, and the menu button
        // there covered the Configuration panel's top row ("Game size").
        FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(
            menuSize, menuSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        menuBaseMargin = menuSize / 4;
        menuLp.topMargin = menuBaseMargin;
        menuButton.setOnClickListener(v -> showMenu());
        root.addView(menuButton, menuLp);

        setContentView(root);
        applyFullscreen();
        frameView.requestFocus();
        uiHandler.post(this::pollImeHeight);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String saved = prefs.getString(KEY_SERVER_ADDRESS, "").trim();
        if (saved.isEmpty()) {
            showServerAddressDialog(prefs);
        } else {
            serverAddress = saved;
            startBoot();
        }
    }

    private void startBoot() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                startForegroundService(new Intent(this, GameService.class));
            } else {
                startService(new Intent(this, GameService.class));
            }
        } catch (Throwable t) {
            Log.w(TAG, "could not start foreground service", t);
        }
        Thread boot = new Thread(this::boot, "boot");
        boot.start();
    }

    /** Small on-screen menu: chat/keyboard, paste, server address, log. */
    private void showMenu() {
        final String[] items = {
            "Chat / keyboard",
            "Paste from clipboard",
            "Change server address",
            "View log",
            "Share log",
            "Plugins & settings"
        };
        int pad = Math.round(8 * getResources().getDisplayMetrics().density);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, pad, 0, pad);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("9Lite").setView(list).create();
        for (int i = 0; i < items.length; i++) {
            final int which = i;
            TextView row = new TextView(this);
            row.setText(items[i]);
            row.setTextSize(14f);
            row.setPadding(pad * 2, pad / 2, pad * 2, pad / 2);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                switch (which) {
                    case 0: openChat(); break;
                    case 1: pasteClipboard(); break;
                    case 2: showChangeServerDialog(); break;
                    case 3: showLogDialog(); break;
                    case 4: shareLog(); break;
                    case 5: startActivity(new Intent(this, PluginsActivity.class)); break;
                    default: break;
                }
            });
            list.addView(row);
        }
        dialog.show();
    }

    /** Opens the in-game chat line (sends Enter, which unlocks it) and the soft keyboard. */
    private void openChat() {
        boolean kbOpen = lastImeHeight > 0;
        if (!kbOpen) {
            input.key('\n', 10, true);
            input.key('\n', 10, false);
        }
        showKeyboard();
        if (!kbOpen) {
            // The keyboard state file also opens it once the shim sees the chat line;
            // this covers the case where that publish was skipped.
            uiHandler.postDelayed(this::showKeyboard, 500);
        }
    }

    private void pasteClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = cm == null ? null : cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence cs = clip.getItemAt(0).coerceToText(this);
        final String text = cs == null ? "" : cs.toString().replace('\n', ' ').replace('\r', ' ');
        if (text.isEmpty()) {
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean chatOpen = lastImeHeight > 0;
        if (!chatOpen) {
            input.key('\n', 10, true);
            input.key('\n', 10, false);
        }
        uiHandler.postDelayed(() -> {
            if (!running) {
                return;
            }
            for (int i = 0; i < text.length(); i++) {
                input.charTyped(text.charAt(i));
            }
        }, chatOpen ? 0 : 700);
    }

    private void showChangeServerDialog() {
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 4, pad, 0);

        TextView label = new TextView(this);
        // Short label: on a small screen a long one pushed the address field out of the dialog.
        label.setText("Server address (host name or IP):");
        label.setTextSize(14f);
        box.addView(label);

        final EditText addr = new EditText(this);
        addr.setSingleLine(true);
        addr.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        addr.setText(serverAddress != null ? serverAddress : DEFAULT_SERVER_ADDRESS);
        addr.setSelectAllOnFocus(true);
        // Landscape keyboards otherwise open in fullscreen extract mode and hide the dialog
        // (including Save/Cancel). Done on the keyboard triggers Save because the button row
        // is still behind the keyboard.
        addr.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        box.addView(addr);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Change server address")
            .setView(box)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                String address = normalizeServerAddress(addr.getText().toString());
                if (address.isEmpty()) {
                    addr.setError("Enter a server address");
                    return;
                }
                serverAddress = address;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(KEY_SERVER_ADDRESS, address).apply();
                if (dataRoot != null) {
                    applyServerAddress(new File(dataRoot, "run"));
                }
                dialog.dismiss();
                askRestart();
            }));
        addr.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                || event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                return true;
            }
            return false;
        });
        dialog.show();
    }

    private void askRestart() {
        new AlertDialog.Builder(this)
            .setTitle("Server address saved")
            .setMessage("9Lite must restart to connect to the new server.")
            .setPositiveButton("Restart now", (d, w) -> restartApp())
            .setNegativeButton("Later", null)
            .show();
    }

    /**
     * Restarts the game: a helper activity in its own process relaunches MainActivity once
     * this process is gone. An alarm PendingIntent is blocked by Android 14 background
     * activity start rules (BAL_BLOCK), but a visible activity in another process may start
     * the game again.
     */
    private void restartApp() {
        startActivity(new Intent(this, RestartActivity.class));
        finish();
        uiHandler.postDelayed(() -> android.os.Process.killProcess(android.os.Process.myPid()), 1200);
    }

    private String readLogTail() {
        if (dataRoot == null) {
            return "Log is not ready yet.";
        }
        File log = new File(dataRoot, "jvm.log");
        if (!log.isFile()) {
            return "No log file yet (" + log.getAbsolutePath() + ")";
        }
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(log, "r")) {
            long len = raf.length();
            int want = (int) Math.min(len, 96 * 1024);
            byte[] buf = new byte[want];
            raf.seek(len - want);
            raf.readFully(buf);
            String text = new String(buf, "UTF-8");
            String[] lines = text.split("\n");
            int start = Math.max(0, lines.length - 250);
            StringBuilder sb = new StringBuilder();
            for (int i = start; i < lines.length; i++) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(lines[i]);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "Could not read log: " + t;
        }
    }

    private void showLogDialog() {
        TextView tv = new TextView(this);
        tv.setText(readLogTail());
        tv.setTextSize(11f);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        int pad = Math.round(12 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad / 2, pad, pad / 2);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tv);
        new AlertDialog.Builder(this)
            .setTitle("jvm.log")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .setNeutralButton("Share", (d, w) -> shareLog())
            .show();
    }

    private void shareLog() {
        String log = readLogTail();
        if (log.length() > 18000) {
            log = log.substring(log.length() - 18000);
        }
        Intent send = new Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "9Lite Android log")
            .putExtra(Intent.EXTRA_TEXT, log);
        try {
            startActivity(Intent.createChooser(send, "Share log"));
        } catch (Throwable t) {
            Toast.makeText(this, "No app to share with", Toast.LENGTH_SHORT).show();
        }
    }

    /** First launch: ask for the game server host before the embedded JVM starts. */
    private void showServerAddressDialog(SharedPreferences prefs) {
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 4, pad, 0);

        TextView label = new TextView(this);
        // Short label: on a small screen a long one pushed the address field out of the dialog.
        label.setText("Server address (host name or IP):");
        label.setTextSize(14f);
        box.addView(label);

        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint(DEFAULT_SERVER_ADDRESS);
        input.setText(DEFAULT_SERVER_ADDRESS);
        input.setSelectAllOnFocus(true);
        // No extract UI: in landscape the keyboard would otherwise replace the dialog.
        input.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        box.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Server address")
            .setView(box)
            .setCancelable(false)
            .setPositiveButton("Connect", null)
            .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String address = normalizeServerAddress(input.getText().toString());
                if (address.isEmpty()) {
                    input.setError("Enter a server address");
                    return;
                }
                serverAddress = address;
                prefs.edit().putString(KEY_SERVER_ADDRESS, address).apply();
                dialog.dismiss();
                startBoot();
            });
        });
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                || event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                return true;
            }
            return false;
        });
        dialog.show();
        input.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
    }

    private static String normalizeServerAddress(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("http://")) {
            s = s.substring(7);
        } else if (s.startsWith("https://")) {
            s = s.substring(8);
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /** Writes the chosen host into run/config.json after the assets are in place. */
    private void applyServerAddress(File run) {
        File cfg = new File(run, "config.json");
        try {
            String text = cfg.isFile()
                ? new String(java.nio.file.Files.readAllBytes(cfg.toPath()), "UTF-8")
                : "{}";
            org.json.JSONObject json = new org.json.JSONObject(text);
            json.put("ip_management", serverAddress);
            json.put("ip_address", serverAddress);
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(cfg)) {
                out.write(json.toString(2).getBytes("UTF-8"));
            }
        } catch (Throwable t) {
            Log.w(TAG, "could not write server address to config.json", t);
        }
    }

    /**
     * Shrinks and re-centres the game view above the soft keyboard while it is open (also moves
     * the KB button above it). Fullscreen windows do not resize for the keyboard themselves, so
     * the IME height is read from the window metrics and applied to the game area.
     */
    private void pollImeHeight() {
        if (!running) {
            return;
        }
        int ime = 0;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try {
                ime = getWindowManager().getCurrentWindowMetrics().getWindowInsets()
                    .getInsets(android.view.WindowInsets.Type.ime()).bottom;
            } catch (Throwable ignored) {
            }
        } else {
            android.graphics.Rect r = new android.graphics.Rect();
            gameArea.getWindowVisibleDisplayFrame(r);
            int rootH = gameArea.getRootView().getHeight();
            int diff = rootH - r.bottom;
            if (diff > rootH / 4) {
                ime = diff;
            }
        }
        applyImeHeight(ime);
        updateMenuInset();
        uiHandler.postDelayed(this::pollImeHeight, 100);
    }

    private void applyImeHeight(int imeHeight) {
        if (imeHeight == lastImeHeight) {
            return;
        }
        lastImeHeight = imeHeight;
        android.view.ViewGroup.LayoutParams lp = gameArea.getLayoutParams();
        int rootH = ((View) gameArea.getParent()).getHeight();
        int target = imeHeight > 0 && rootH > 0
            ? Math.max(1, rootH - imeHeight)
            : android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        if (lp.height != target) {
            lp.height = target;
            gameArea.setLayoutParams(lp);
        }
    }

    private void showKeyboard() {
        if (editText == null || !running) {
            return;
        }
        editText.setFocusable(true);
        editText.setFocusableInTouchMode(true);
        editText.requestFocus();
        // Post the show request: some devices need the view to be focused and attached first.
        editText.post(() -> {
            if (running && editText.hasFocus()) {
                imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private void hideKeyboard() {
        if (editText != null) {
            imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
            editText.clearFocus();
        }
        if (frameView != null) {
            frameView.requestFocus();
        }
    }

    private void setStatus(String message) {
        runOnUiThread(() -> {
            status.setText(message);
            status.setVisibility(View.VISIBLE);
        });
    }

    private void boot() {
        try {
            int[] size = virtualScreenSize();
            int vw = size[0];
            int vh = size[1];

            File root = AssetInstaller.ensureInstalled(this, this::setStatus);
            dataRoot = root;
            File jre = new File(root, "jre");
            File lib = new File(root, "lib");
            File run = new File(root, "run");
            File home = new File(root, "home");
            File tmp = new File(root, "tmp");
            File framesFile = new File(root, "frames.bin");
            File logFile = new File(root, "jvm.log");
            keyboardStateFile = new File(root, "keyboard.txt");
            if (framesFile.exists()) {
                framesFile.delete();
            }
            if (keyboardStateFile.exists()) {
                keyboardStateFile.delete();
            }
            run.mkdirs();
            home.mkdirs();
            tmp.mkdirs();
            applyServerAddress(run);

            String nativeLibDir = getApplicationInfo().nativeLibraryDir;
            // libjli's launcher re-execs bin/java unless the directory of libjvm.so is the
            // first LD_LIBRARY_PATH entry, so keep lib/server first.
            String ldPath = jre.getAbsolutePath() + "/lib/server:" + jre.getAbsolutePath() + "/lib:"
                + nativeLibDir + ":/system/lib64:/vendor/lib64";
            Os.setenv("LD_LIBRARY_PATH", ldPath, true);
            Os.setenv("JAVA_HOME", jre.getAbsolutePath(), true);
            Os.setenv("HOME", home.getAbsolutePath(), true);
            Os.setenv("TMPDIR", tmp.getAbsolutePath(), true);
            Os.setenv("LANG", "en_US.UTF-8", true);

            NativeBridge.chdir(run.getAbsolutePath());
            logFile.delete();
            NativeBridge.redirectStdio(logFile.getAbsolutePath());
            NativeBridge.preload(new File(jre, "lib").getAbsolutePath());
            NativeBridge.preload(new File(jre, "lib/server").getAbsolutePath());
            NativeBridge.preload(new File(jre, "lib").getAbsolutePath());

            String[] argv = buildJvmArgs(vw, vh, jre, lib, home, tmp, framesFile);
            audioServer.start();
            setStatus("Starting embedded Java VM...");
            int rc = NativeBridge.launch(new File(jre, "lib/libjli.so").getAbsolutePath(), argv);
            if (rc != 0) {
                throw new IOException("NativeBridge.launch failed: " + rc);
            }
            input.start();
            startKeyboardWatcher();
            startFrameReader(framesFile, vw, vh);
        } catch (Throwable t) {
            Log.e(TAG, "boot failed", t);
            setStatus("Boot failed: " + t);
        }
    }

    private int[] virtualScreenSize() {
        // The full display size, not the app's current metrics: with a cutout the metrics can
        // still report the height without the cutout strip (1280x624 gave a 1231x600 virtual
        // screen that was then stretched over the full 1280x720 view).
        int width;
        int height;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.graphics.Rect bounds = getWindowManager().getMaximumWindowMetrics().getBounds();
            width = bounds.width();
            height = bounds.height();
        } else {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            width = dm.widthPixels;
            height = dm.heightPixels;
        }
        int longSide = Math.max(width, height);
        int shortSide = Math.min(width, height);
        int h = VIRTUAL_HEIGHT;
        int w = Math.max(1024, Math.round(h * (longSide / (float) shortSide)));
        return new int[] {w, h};
    }

    private String[] buildJvmArgs(int vw, int vh, File jre, File lib, File home, File tmp,
            File framesFile) {
        File[] files = lib.listFiles();
        List<String> cp = new ArrayList<>();
        if (files != null) {
            Arrays.sort(files);
            for (File f : files) {
                String name = f.getName();
                if (!name.endsWith(".jar")) {
                    continue;
                }
                if (name.startsWith("cacio-")) {
                    continue; // bootclasspath only
                }
                cp.add(f.getAbsolutePath());
            }
        }
        String boot = new File(lib, "cacio-tta-9lite.jar").getAbsolutePath() + ":"
            + new File(lib, "cacio-shared-SNAPSHOT.jar").getAbsolutePath();
        String agent = new File(lib, "9lite-android-shim.jar").getAbsolutePath();

        List<String> a = new ArrayList<>();
        a.add("java");
        a.add("-javaagent:" + agent);
        a.add("-Xbootclasspath/a:" + boot);
        a.add("--patch-module=java.desktop=" + new File(lib, "9lite-jdk-patch.jar").getAbsolutePath());
        a.add("-Djava.awt.headless=false");
        a.add("-Djava.awt.graphicsenv=com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment");
        a.add("-Dcacio.managed.screensize=" + vw + "x" + vh);
        a.add("-Dcacio.font.fontmanager=sun.awt.X11FontManager");
        a.add("--add-exports=java.desktop/java.awt=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/java.awt.peer=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.awt.image=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.java2d=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/java.awt.dnd.peer=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.awt=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.awt.event=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.awt.datatransfer=ALL-UNNAMED");
        a.add("--add-exports=java.desktop/sun.font=ALL-UNNAMED");
        a.add("--add-exports=java.base/sun.security.action=ALL-UNNAMED");
        a.add("--add-opens=java.base/java.util=ALL-UNNAMED");
        a.add("--add-opens=java.desktop/java.awt=ALL-UNNAMED");
        a.add("--add-opens=java.desktop/sun.font=ALL-UNNAMED");
        a.add("--add-opens=java.desktop/sun.java2d=ALL-UNNAMED");
        a.add("--add-opens=java.base/java.lang.reflect=ALL-UNNAMED");
        a.add("--add-opens=java.base/java.net=ALL-UNNAMED");
        a.add("-Xms128m");
        a.add("-Xmx512m");
        a.add("-XX:ActiveProcessorCount=" + Math.max(2, Runtime.getRuntime().availableProcessors()));
        a.add("-Duser.home=" + home.getAbsolutePath());
        a.add("-Djava.io.tmpdir=" + tmp.getAbsolutePath());
        a.add("-Djava.home=" + jre.getAbsolutePath());
        a.add("-Dos.name=Linux");
        a.add("-Djdk.lang.Process.launchMechanism=FORK");
        a.add("-D9lite.android.width=" + vw);
        a.add("-D9lite.android.height=" + vh);
        a.add("-D9lite.android.frames=" + framesFile.getAbsolutePath());
        a.add("-D9lite.android.keyboard=" + new File(framesFile.getParentFile(), "keyboard.txt").getAbsolutePath());
        a.add("-D9lite.android.port=" + InputClient.PORT);
        a.add("-D9lite.android.control=" + InputClient.CONTROL_PORT);
        a.add("-D9lite.android.audio.port=" + AudioServer.PORT);
        // HD goes through the Android GL bridge (GL4ES + EGL pbuffer, see AndroidGL);
        // SD stays the default until the player picks HD.
        a.add("-D9lite.android.gl=true");
        a.add("-D9lite.debugKeys=true");
        a.add("-D9lite.debugWheel=true");
        a.add("-cp");
        a.add(String.join(File.pathSeparator, cp));
        a.add("net.ninelite.android.AndroidLite");
        return a.toArray(new String[0]);
    }

    /**
     * Watches the JVM's keyboard state file (written by the shim's KeyboardBridge when a Swing
     * text field gains or loses focus) and opens/closes the soft keyboard to match.
     */
    private void startKeyboardWatcher() {
        Thread watcher = new Thread(() -> {
            String last = null;
            byte[] buf = new byte[64];
            while (running) {
                try {
                    File f = keyboardStateFile;
                    if (f != null && f.isFile()) {
                        int n;
                        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                            n = in.read(buf);
                        }
                        if (n > 0) {
                            String state = new String(buf, 0, n, "UTF-8").trim();
                            if (!state.isEmpty() && !state.equals(last)) {
                                last = state;
                                boolean show = state.startsWith("1");
                                if (show) {
                                    runOnUiThread(this::showKeyboard);
                                } else {
                                    runOnUiThread(this::hideKeyboard);
                                }
                            }
                        }
                    }
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    break;
                } catch (Throwable t) {
                    // Keep watching; a half-written or missing file is not fatal.
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException ie) {
                        break;
                    }
                }
            }
        }, "keyboard-watcher");
        watcher.setDaemon(true);
        watcher.start();
    }

    private void startFrameReader(File framesFile, int expectW, int expectH) {
        Thread reader = new Thread(() -> {
            final Deque<int[]> pool = new ArrayDeque<>();
            try {
                long deadline = System.currentTimeMillis() + 120_000;
                while (!framesFile.isFile() || framesFile.length() < 16) {
                    if (System.currentTimeMillis() > deadline) {
                        throw new IOException("frame file was not created by the shim");
                    }
                    Thread.sleep(50);
                }
                try (RandomAccessFile raf = new RandomAccessFile(framesFile, "r")) {
                    FileChannel channel = raf.getChannel();
                    ByteBuffer header = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
                    IntBuffer ints = null;
                    int w = 0;
                    int h = 0;
                    int n = 0;
                    int lastSeq = 0;
                    boolean firstFrame = true;
                    boolean warned = false;
                    while (running) {
                        if (paused) {
                            Thread.sleep(80);
                            continue;
                        }
                        if (channel.size() < 16) {
                            Thread.sleep(50);
                            continue;
                        }
                        header.clear();
                        channel.read(header, 0);
                        header.flip();
                        int seq = header.getInt();
                        int hw = header.getInt();
                        int hh = header.getInt();
                        int magic = header.getInt();
                        if (magic != 0x394C4954 || hw <= 0 || hh <= 0) {
                            if (!warned) {
                                warned = true;
                                Log.w(TAG, "unexpected frame header magic=" + Integer.toHexString(magic)
                                    + " " + hw + "x" + hh);
                            }
                            Thread.sleep(50);
                            continue;
                        }
                        if (seq == 0 || seq == lastSeq) {
                            Thread.sleep(8);
                            continue;
                        }
                        int total = hw * hh;
                        if (ints == null || total != n) {
                            w = hw;
                            h = hh;
                            n = total;
                            long size = 16L + 2L * n * 4L;
                            MappedByteBuffer map = channel.map(FileChannel.MapMode.READ_ONLY, 0, size);
                            map.order(ByteOrder.nativeOrder());
                            ints = map.asIntBuffer();
                            synchronized (pool) {
                                pool.clear();
                                for (int i = 0; i < 3; i++) {
                                    pool.add(new int[n]);
                                }
                            }
                        }
                        int[] buf;
                        synchronized (pool) {
                            buf = pool.poll();
                        }
                        if (buf == null) {
                            Thread.sleep(8);
                            continue;
                        }
                        int active = (seq - 1) & 1;
                        ints.position(4 + active * n);
                        ints.get(buf, 0, n);
                        if (ints.get(0) != seq) {
                            synchronized (pool) {
                                pool.add(buf);
                            }
                            Thread.sleep(4);
                            continue;
                        }
                        lastSeq = seq;
                        final int fw = w;
                        final int fh = h;
                        final int[] pixels = buf;
                        final boolean hideStatus = firstFrame;
                        firstFrame = false;
                        runOnUiThread(() -> {
                            frameView.setFrame(fw, fh, pixels);
                            synchronized (pool) {
                                pool.add(pixels);
                            }
                            if (hideStatus) {
                                status.setVisibility(View.GONE);
                            }
                        });
                    }
                }
            } catch (Throwable t) {
                Log.e(TAG, "frame reader failed", t);
                setStatus("Frame reader failed: " + t);
            }
        }, "frame-reader");
        reader.setDaemon(true);
        reader.start();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                if (editText != null && editText.hasFocus()) {
                    hideKeyboard();
                } else {
                    moveTaskToBack(true);
                }
            }
            return true;
        }
        if (editText != null && editText.hasFocus()) {
            return super.dispatchKeyEvent(event);
        }
        if (input != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                int kc = event.getKeyCode();
                if (kc == KeyEvent.KEYCODE_DEL) {
                    input.key('\b', 8, true);
                    input.key('\b', 8, false);
                    return true;
                }
                if (kc == KeyEvent.KEYCODE_ENTER || kc == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                    input.key('\n', 10, true);
                    input.key('\n', 10, false);
                    return true;
                }
                if (kc == KeyEvent.KEYCODE_ESCAPE) {
                    input.key((char) 27, 27, true);
                    input.key((char) 27, 27, false);
                    return true;
                }
                if (kc == KeyEvent.KEYCODE_SPACE) {
                    input.key(' ', 32, true);
                    input.key(' ', 32, false);
                    return true;
                }
                int uc = event.getUnicodeChar(event.getMetaState());
                if (uc != 0 && !Character.isISOControl(uc)) {
                    input.charTyped((char) uc);
                    return true;
                }
            } else if (event.getAction() == KeyEvent.ACTION_UP) {
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    /**
     * Fullscreen edge to edge, also into the display cutout. On API 30+ the legacy
     * systemUiVisibility flags left the window below the status bar / cutout area even
     * with the shortEdges theme item (seen with an emulated cutout: window frame started
     * 96 px down and the top strip stayed black), so use the modern insets controller and
     * turn decor fitting off. The 9Lite menu button is then moved below the cutout.
     */
    private void applyFullscreen() {
        Window window = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            WindowManager.LayoutParams lp = window.getAttributes();
            // ALWAYS, not SHORT_EDGES: in landscape a cutout on the top/bottom edge is on a
            // long edge, and shortEdges still insets the whole window below it (seen with the
            // emulated top cutout: 96 px black strip, 1280x624 window).
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            window.setAttributes(lp);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            }
        } else {
            window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        updateMenuInset();
    }

    /** Keeps the menu button below the cutout when the cutout is at the top edge. */
    private void updateMenuInset() {
        if (menuButton == null) {
            return;
        }
        int cutTop = 0;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try {
                cutTop = getWindowManager().getCurrentWindowMetrics().getWindowInsets()
                    .getInsets(WindowInsets.Type.displayCutout()).top;
            } catch (Throwable ignored) {
            }
        }
        if (cutTop == lastMenuInset) {
            return;
        }
        lastMenuInset = cutTop;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) menuButton.getLayoutParams();
        // Start right below a top cutout (not base + cutout): with the 96 px emulated cutout
        // base + cutout put the button edge over the title's Log In line.
        lp.topMargin = cutTop > 0 ? cutTop : menuBaseMargin;
        menuButton.setLayoutParams(lp);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyFullscreen();
        }
    }

    @Override
    protected void onPause() {
        paused = true;
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        paused = false;
    }

    @Override
    protected void onDestroy() {
        running = false;
        try {
            stopService(new Intent(this, GameService.class));
        } catch (Throwable ignored) {
        }
        uiHandler.removeCallbacksAndMessages(null);
        if (input != null) {
            input.stop();
        }
        audioServer.stop();
        super.onDestroy();
        android.os.Process.killProcess(android.os.Process.myPid());
    }
}
