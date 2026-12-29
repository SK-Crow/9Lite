package net.ninelite.android;

import java.awt.Canvas;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import javax.swing.text.JTextComponent;

/**
 * Tells the Android side when a text input wants the soft keyboard, so it opens by itself and
 * closes again when the player taps the game canvas (in game) or another control.
 *
 * Two sources:
 *  - Swing/AWT text fields (plugin settings, configuration panels) via the keyboard focus owner.
 *  - The login screen, which is drawn by the game client inside the AWT Canvas; a click on the
 *    canvas before login opens the soft keyboard (the player taps the username/password fields
 *    there). Clicks on the canvas after login hide it again.
 *
 * The state is written to a small file ("1 <n>" = want keyboard, "0 <n>" = hide keyboard; the
 * counter changes on every publish so a tap on the already-focused field reopens the keyboard).
 * Android polls the file from MainActivity.
 */
final class KeyboardBridge {
    private static final File FILE = new File(System.getProperty("9lite.android.keyboard", "keyboard.txt"));
    private static int sSeq;
    private static int sLogs;
    private static volatile boolean sShow;
    private static volatile boolean sLoginCanvas;
    /** Keyboard was opened for an in-game canvas text field (chat line or dialog box). */
    private static volatile boolean sGameCanvas;

    private KeyboardBridge() {
    }

    static void install() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner",
            e -> {
                // Do not open the soft keyboard just because a panel showed a text
                // field and Swing gave it automatic focus. A tap on the field
                // publishes the show state from clicked(). Losing text focus still
                // hides an open keyboard.
                if (!isTextInput((Component) e.getNewValue())) {
                    publish(false, false);
                }
            });
    }

    /** Game state for the login form (username/password interface), see rt4.client. */
    private static final int STATE_LOGIN = 10;
    /** Title screen state (Log In / Create Account / HD / SD buttons). */
    private static final int STATE_TITLE = 5;
    /** Game state while logged in to a world (the game canvas takes text). */
    private static final int STATE_LOGGED_IN = 30;
    private static volatile int sState = -1;

    static {
        updateState();
    }

    /**
     * Called after a mouse press on a component (click on a text field, canvas or button).
     * x and y are the press position in the clicked component's coordinates.
     */
    static void clicked(Component owner, int x, int y) {
        int state = updateState();
        if (isTextInput(owner)) {
            publish(true, false);
        } else if (owner instanceof Canvas && state == STATE_LOGIN && loginFormShowing()
            && loginFieldHit(x, y)) {
            // Login form: the username and password fields live inside the game canvas, so a
            // tap on one of those rows opens the soft keyboard. Other taps on the form (the
            // Log In and Main Menu buttons, the scroll) must not reopen the keyboard: after
            // Back hides it, a tap on Log In has to stay on the full-size form.
            publish(true, true);
        } else {
            publish(false, false);
            sGameCanvas = false;
            if (owner instanceof Canvas && state == STATE_LOGIN && !loginFormShowing()) {
                // Tapping Log In on the title screen opens the login form a moment later;
                // open the keyboard once that form is showing (but not for HD/SD buttons).
                watchLoginAfterTitleClick();
            }
        }
    }

    /** Called from the repaint pump (~5 times a second): follow the canvas text-field state. */
    static void poll() {
        updateState();
        if (sLoginCanvas && sShow && (sState != STATE_LOGIN || !loginFormShowing())) {
            publish(false, false);
        }
        // An open Swing text field (plugin settings) owns the keyboard; leave it alone.
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (isTextInput(owner)) {
            return;
        }
        if (sState != STATE_LOGGED_IN || loginFormShowing()) {
            if (sShow && sGameCanvas) {
                publish(false, false);
                sGameCanvas = false;
            }
            return;
        }
        boolean want = gameKeyboardWanted();
        if (want != sShow || (want && !sGameCanvas)) {
            publish(want, false);
            sGameCanvas = want;
        } else if (!want) {
            sGameCanvas = false;
        }
    }

    /**
     * Whether the game canvas is waiting for typed text: the chat line is open (chatbox
     * unlocked), or a game dialog text field ("Enter the amount", GE search, quick chat)
     * is showing.
     */
    private static boolean gameKeyboardWanted() {
        try {
            Class<?> chat = Class.forName("rt4.ChatInput");
            boolean focused = (Boolean) chat.getMethod("isFocused").invoke(null);
            boolean typing = (Boolean) chat.getMethod("isTyping").invoke(null);
            if (focused && typing) {
                return true;
            }
            return (Boolean) chat.getMethod("isDialogOpen").invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean isTextInput(Component c) {
        return c instanceof JTextComponent || c instanceof java.awt.TextComponent;
    }

    private static void watchLoginAfterTitleClick() {
        final int[] ticks = {0};
        javax.swing.Timer timer = new javax.swing.Timer(100, null);
        timer.addActionListener(e -> {
            int state = updateState();
            if (state != STATE_LOGIN || ++ticks[0] > 20) {
                timer.stop();
            } else if (loginFormShowing()) {
                timer.stop();
                publish(true, true);
            }
        });
        timer.setRepeats(true);
        timer.start();
    }

    private static int updateState() {
        try {
            Class<?> clientClass = Class.forName("rt4.client");
            sState = clientClass.getField("gameState").getInt(null);
        } catch (Throwable t) {
            sState = -1;
        }
        return sState;
    }

    /**
     * Whether the "Please Log In" form is showing (username and password fields). The title
     * screen, login form and main menu are all interface 744, told apart by the form's own
     * visible labels, the same way rt4.AutoLogin does it.
     */
    private static boolean loginFormShowing() {
        try {
            Class<?> interfaceList = Class.forName("rt4.InterfaceList");
            Class<?> loginManager = Class.forName("rt4.LoginManager");
            int id = loginManager.getField("loginScreenId").getInt(null);
            Object components = interfaceList.getField("components").get(null);
            Object children = java.lang.reflect.Array.get(components, id);
            if (children == null) {
                return false;
            }
            Class<?> componentClass = Class.forName("rt4.Component");
            java.lang.reflect.Field textField = componentClass.getField("text");
            java.lang.reflect.Method visible =
                Class.forName("rt4.ChatInput").getMethod("isVisible", componentClass);
            boolean button = false;
            boolean label = false;
            int length = java.lang.reflect.Array.getLength(children);
            for (int i = 0; i < length; i++) {
                Object child = java.lang.reflect.Array.get(children, i);
                if (child == null) {
                    continue;
                }
                Object text = textField.get(child);
                if (text == null) {
                    continue;
                }
                if (!((Boolean) visible.invoke(null, child))) {
                    continue;
                }
                String s = text.toString();
                if ("Log In".equals(s)) {
                    button = true;
                } else if ("Username:".equals(s)) {
                    label = true;
                }
                if (button && label) {
                    return true;
                }
            }
        } catch (Throwable t) {
            // Fall through: an unknown state never pops the keyboard by itself.
        }
        return false;
    }

    /**
     * Whether a canvas tap on the login form lands on the username or password row.
     * The rows are found from the visible "Username:", "Password:" and "Log In"
     * components; their coordinates are summed up the parent chain to canvas pixels.
     * The band under each label (its input box) opens the keyboard; the Log In
     * button below does not.
     */
    private static boolean loginFieldHit(int canvasX, int canvasY) {
        try {
            Class<?> interfaceList = Class.forName("rt4.InterfaceList");
            Class<?> loginManager = Class.forName("rt4.LoginManager");
            int id = loginManager.getField("loginScreenId").getInt(null);
            Object components = interfaceList.getField("components").get(null);
            Object children = java.lang.reflect.Array.get(components, id);
            if (children == null) {
                return false;
            }
            Class<?> componentClass = Class.forName("rt4.Component");
            java.lang.reflect.Field textField = componentClass.getField("text");
            java.lang.reflect.Field xField = componentClass.getField("x");
            java.lang.reflect.Field yField = componentClass.getField("y");
            java.lang.reflect.Field widthField = componentClass.getField("width");
            java.lang.reflect.Method visible =
                Class.forName("rt4.ChatInput").getMethod("isVisible", componentClass);
            java.lang.reflect.Method getParent =
                interfaceList.getMethod("getParent", componentClass);
            int[] user = null;
            int[] pass = null;
            int[] button = null;
            int length = java.lang.reflect.Array.getLength(children);
            for (int i = 0; i < length; i++) {
                Object child = java.lang.reflect.Array.get(children, i);
                if (child == null) {
                    continue;
                }
                Object text = textField.get(child);
                if (text == null || !((Boolean) visible.invoke(null, child))) {
                    continue;
                }
                String s = text.toString();
                if (!"Username:".equals(s) && !"Password:".equals(s) && !"Log In".equals(s)) {
                    continue;
                }
                int ax = 0;
                int ay = 0;
                Object cur = child;
                for (int depth = 0; cur != null && depth < 16; depth++) {
                    ax += xField.getInt(cur);
                    ay += yField.getInt(cur);
                    cur = getParent.invoke(null, cur);
                }
                int[] rect = {ax, ay, widthField.getInt(child)};
                if ("Username:".equals(s)) {
                    user = rect;
                } else if ("Password:".equals(s)) {
                    pass = rect;
                } else {
                    button = rect;
                }
            }
            if (user == null || pass == null) {
                return false;
            }
            int left = user[0] - 8;
            int right = user[0] + user[2] + 8;
            int buttonTop = button != null ? button[1] - 6 : pass[1] + 58;
            boolean hit = canvasX >= left && canvasX <= right
                && ((canvasY >= user[1] && canvasY <= pass[1] - 2)
                    || (canvasY >= pass[1] && canvasY <= buttonTop));
            if (Boolean.getBoolean("9lite.debugKeyboard")) {
                System.out.println("[9lite-android] keyboard field hit " + canvasX + "," + canvasY
                    + " = " + hit + " user " + user[0] + "," + user[1]
                    + " pass " + pass[0] + "," + pass[1]
                    + " button " + (button == null ? "none" : button[0] + "," + button[1]));
            }
            return hit;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void publish(boolean show, boolean loginCanvas) {
        int seq = ++sSeq;
        sShow = show;
        sLoginCanvas = loginCanvas;
        if (sLogs++ < 20) {
            System.out.println("[9lite-android] keyboard " + (show ? "show" : "hide") + " #" + seq);
        }
        try (FileOutputStream out = new FileOutputStream(FILE)) {
            out.write(((show ? "1 " : "0 ") + seq + "\n").getBytes("UTF-8"));
        } catch (IOException e) {
            if (sLogs <= 20) {
                System.err.println("[9lite-android] keyboard state write failed: " + e);
            }
        }
    }
}
