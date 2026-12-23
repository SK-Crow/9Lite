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

    private KeyboardBridge() {
    }

    static void install() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner",
            e -> publish(isTextInput((Component) e.getNewValue()), false));
    }

    /** Game state for the login form (username/password interface), see rt4.client. */
    private static final int STATE_LOGIN = 10;
    /** Title screen state (Log In / Create Account / HD / SD buttons). */
    private static final int STATE_TITLE = 5;
    private static volatile int sState = -1;

    static {
        updateState();
    }

    /** Called after a mouse press on a component (click on a text field, canvas or button). */
    static void clicked(Component owner) {
        int state = updateState();
        if (isTextInput(owner)) {
            publish(true, false);
        } else if (owner instanceof Canvas && state == STATE_LOGIN && loginFormShowing()) {
            // Login form: the username and password fields live inside the game canvas, so a
            // canvas tap there opens the soft keyboard. The title screen is also state 10 but
            // has no text fields (only the Log In/Create Account/HD/SD buttons).
            publish(true, true);
        } else {
            publish(false, false);
            if (owner instanceof Canvas && state == STATE_LOGIN && !loginFormShowing()) {
                // Tapping Log In on the title screen opens the login form a moment later;
                // open the keyboard once that form is showing (but not for HD/SD buttons).
                watchLoginAfterTitleClick();
            }
        }
    }

    /** Called once a second from the repaint pump: close the login keyboard when the state leaves it. */
    static void poll() {
        updateState();
        if (sLoginCanvas && sShow && (sState != STATE_LOGIN || !loginFormShowing())) {
            publish(false, false);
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
