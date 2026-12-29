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
            AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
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
        if (!(event instanceof MouseEvent)) {
            return;
        }
        MouseEvent me = (MouseEvent) event;
        Component c = me.getComponent();
        if (c == null) {
            return;
        }
        // When the sidebar is open Cacio delivers the game-view mouse events to
        // the game host Applet instead of the GameCanvas inside it. Forward them
        // to the canvas so clicks, drags and long-presses still reach the game.
        if (c.getClass() == java.applet.Applet.class) {
            Component canvas = findCanvas(c);
            if (canvas != null) {
                java.awt.Point p = SwingUtilities.convertPoint(c, me.getX(), me.getY(), canvas);
                int id = me.getID();
                if (canvas.contains(p) && (id == MouseEvent.MOUSE_PRESSED
                        || id == MouseEvent.MOUSE_RELEASED || id == MouseEvent.MOUSE_CLICKED
                        || id == MouseEvent.MOUSE_MOVED || id == MouseEvent.MOUSE_DRAGGED)) {
                    MouseEvent forward = new MouseEvent(canvas, id, me.getWhen(),
                        me.getModifiersEx(), p.x, p.y, me.getClickCount(),
                        me.isPopupTrigger(), me.getButton());
                    SwingUtilities.invokeLater(() -> {
                        try {
                            Toolkit.getDefaultToolkit().getSystemEventQueue().postEvent(forward);
                        } catch (Throwable t) {
                            System.err.println("[9lite-android] mouse forward failed: " + t);
                        }
                    });
                }
            }
        }
        if (me.getID() == MouseEvent.MOUSE_PRESSED) {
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
            final Component clickedHit = hit;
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
                        // A tap on a non-text control must not keep the soft keyboard
                        // open just because an older text field still owns focus.
                        if (owner != null && KeyboardBridge.isTextInput(owner)
                                && !KeyboardBridge.isTextInput(clickedHit)) {
                            owner = clickedHit;
                        }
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
