package net.ninelite.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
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
import android.view.WindowManager;
import android.widget.LinearLayout;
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
    private volatile boolean running = true;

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

        setContentView(root);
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
        Thread boot = new Thread(this::boot, "boot");
        boot.start();
    }

    /** First launch: ask for the game server host before the embedded JVM starts. */
    private void showServerAddressDialog(SharedPreferences prefs) {
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);

        TextView label = new TextView(this);
        label.setText("Enter the server address (host name or IP). The client uses the standard ports 43594 and 43595.");
        label.setTextSize(15f);
        box.addView(label);

        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint(DEFAULT_SERVER_ADDRESS);
        input.setText(DEFAULT_SERVER_ADDRESS);
        input.setSelectAllOnFocus(true);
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
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int longSide = Math.max(dm.widthPixels, dm.heightPixels);
        int shortSide = Math.min(dm.widthPixels, dm.heightPixels);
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
        a.add("-D9lite.android.audio.port=" + AudioServer.PORT);
        // HD goes through the Android GL bridge (GL4ES + EGL pbuffer, see AndroidGL);
        // SD stays the default until the player picks HD.
        a.add("-D9lite.android.gl=true");
        a.add("-D9lite.debugKeys=true");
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

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override
    protected void onDestroy() {
        running = false;
        uiHandler.removeCallbacksAndMessages(null);
        if (input != null) {
            input.stop();
        }
        audioServer.stop();
        super.onDestroy();
        android.os.Process.killProcess(android.os.Process.myPid());
    }
}
