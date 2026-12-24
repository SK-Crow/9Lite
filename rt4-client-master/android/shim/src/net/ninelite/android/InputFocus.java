package net.ninelite.android;

import java.awt.AWTEvent;
import java.awt.Canvas;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;

/**
 * Keyboard focus for the Caciocavallo screen. Cacio tracks a focused managed window but does not
 * make the clicked AWT Canvas (or clicked Swing text field) the KeyboardFocusManager focus owner,
 * so key events would have no focus owner and be dropped. Focus the clicked component, and make
 * sure the showing frame has a focus owner.
 */
final class InputFocus {
    private static long sLastCheck;
    private static int sLogged;
    private static int sClicks;

    private InputFocus() {
    }

    static void install() {
        Toolkit.getDefaultToolkit().addAWTEventListener(InputFocus::onEvent,
            AWTEvent.MOUSE_EVENT_MASK);
    }

    static void ensureFocusOwner() {
        long now = System.currentTimeMillis();
        if (now - sLastCheck < 500) {
            return;
        }
        sLastCheck = now;
        KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (kfm.getFocusOwner() != null) {
            return;
        }
        for (Window w : Window.getWindows()) {
            if (!w.isShowing() || !(w instanceof java.awt.Frame)) {
                continue;
            }
            Component canvas = findCanvas(w);
            Component target = canvas != null ? canvas : w;
            if (sLogged < 10) {
                sLogged++;
                System.out.println("[9lite-android] focusing " + target.getClass().getName());
            }
            w.toFront();
            target.requestFocus();
            return;
        }
    }

    static Component findCanvas(Component c) {
        if (c instanceof Canvas && c.isShowing()) {
            return c;
        }
        if (c instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) c).getComponents()) {
                Component found = findCanvas(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onEvent(AWTEvent event) {
        if (event instanceof MouseEvent && event.getID() == MouseEvent.MOUSE_PRESSED) {
            MouseEvent me = (MouseEvent) event;
            Component c = me.getComponent();
            if (c == null) {
                return;
            }
            if (sClicks++ < 40) {
                System.out.println("[9lite-android] MOUSE_PRESSED src=" + c.getClass().getName()
                    + " x=" + me.getX() + " y=" + me.getY());
            }
            Component hit = c;
            if (c instanceof java.awt.Container) {
                Component deep = SwingUtilities.getDeepestComponentAt(c, me.getX(), me.getY());
                if (deep != null) {
                    hit = deep;
                }
            }
            Component target = hit;
            while (target != null && !(target.isFocusable() && target.isShowing() && target.isEnabled())) {
                if (target instanceof Window) {
                    break;
                }
                target = target.getParent();
            }
            if (target != null) {
                final Component t = target;
                SwingUtilities.invokeLater(() -> {
                    t.requestFocus();
                    // Re-publish the keyboard state after the click, so tapping the already
                    // focused text field again reopens the soft keyboard.
                    SwingUtilities.invokeLater(() -> {
                        KeyboardFocusManager kfm =
                            KeyboardFocusManager.getCurrentKeyboardFocusManager();
                        Component owner = kfm.getFocusOwner();
                        KeyboardBridge.clicked(owner != null ? owner : t, me.getX(), me.getY());
                    });
                });
            } else {
                // A click on a non-focusable component (for example a label inside the login
                // screen) still lands on the game canvas: refresh the keyboard state for it.
                final Component clickedComponent = hit;
                SwingUtilities.invokeLater(() -> {
                    Component owner = clickedComponent;
                    if (!(owner instanceof Canvas)) {
                        Component canvas = findCanvas(owner);
                        if (canvas != null) {
                            owner = canvas;
                        }
                    }
                    KeyboardBridge.clicked(owner, me.getX(), me.getY());
                });
            }
        }
    }
}
