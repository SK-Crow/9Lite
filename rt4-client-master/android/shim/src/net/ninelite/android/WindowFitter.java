package net.ninelite.android;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowEvent;
import java.util.Map;
import java.util.WeakHashMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Small window manager for Caciocavallo's virtual screen.
 *
 * The 9Lite main frame (net.runelite.client.ui.ContainableFrame) is kept at the full virtual
 * screen, marked maximised and stripped of its title bar and border. 9Lite's own layout then
 * gives the game panel the space next to the sidebar, and opening the sidebar shrinks the game
 * instead of growing the frame off-screen. Dialogs are centred and clamped on-screen.
 */
final class WindowFitter {
    private static final String MAIN_FRAME_CLASS = "net.runelite.client.ui.ContainableFrame";
    private static final int REFIT_DELAY_MS = 120;

    private static final Map<Window, Boolean> sDecorated = new WeakHashMap<>();
    private static final Map<Window, Timer> sRefitTimers = new WeakHashMap<>();
    private static Insets sLoggedInsets;
    private static int sFits;

    private WindowFitter() {
    }

    static void install() {
        Toolkit.getDefaultToolkit().addAWTEventListener(WindowFitter::onEvent,
            AWTEvent.WINDOW_EVENT_MASK | AWTEvent.COMPONENT_EVENT_MASK | AWTEvent.WINDOW_STATE_EVENT_MASK);
    }

    private static Rectangle screenBounds() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getDefaultScreenDevice().getDefaultConfiguration().getBounds();
    }

    private static boolean isMainFrame(Window window) {
        return window instanceof Frame && MAIN_FRAME_CLASS.equals(window.getClass().getName());
    }

    private static void onEvent(AWTEvent event) {
        Object source = event.getSource();
        if (!(source instanceof Window)) {
            return;
        }
        Window window = (Window) source;
        int id = event.getID();
        if (id == WindowEvent.WINDOW_OPENED || id == ComponentEvent.COMPONENT_SHOWN) {
            SwingUtilities.invokeLater(() -> fit(window, true));
        } else if (id == ComponentEvent.COMPONENT_MOVED || id == ComponentEvent.COMPONENT_RESIZED
                || id == WindowEvent.WINDOW_STATE_CHANGED) {
            if (window.isShowing()) {
                scheduleRefit(window);
            }
        }
    }

    private static void scheduleRefit(Window window) {
        Timer timer = sRefitTimers.get(window);
        if (timer == null) {
            timer = new Timer(REFIT_DELAY_MS, e -> fit(window, false));
            timer.setRepeats(false);
            sRefitTimers.put(window, timer);
        }
        timer.restart();
    }

    /** Called on every repaint pump tick. */
    static void enforce() {
        for (Window w : Window.getWindows()) {
            if (!w.isShowing()) {
                continue;
            }
            if (isMainFrame(w)) {
                Rectangle screen = screenBounds();
                boolean relayout = markMaximized((Frame) w);
                Rectangle target = mainFrameBounds(w, screen);
                if (relayout || !w.getBounds().equals(target)) {
                    fit(w, false);
                }
            } else if (w instanceof Dialog) {
                clampDialog(w, false);
            }
        }
    }

    private static void fit(Window window, boolean opened) {
        if (!window.isDisplayable()) {
            return;
        }
        Rectangle screen = screenBounds();
        if (isMainFrame(window)) {
            if (opened) {
                stripChrome((Frame) window);
            }
            boolean relayout = markMaximized((Frame) window);
            if (relayout && window instanceof JFrame) {
                ((JFrame) window).getContentPane().invalidate();
                ((JFrame) window).getRootPane().revalidate();
            }
            if (window instanceof JFrame) {
                JComponent content = (JComponent) ((JFrame) window).getContentPane();
                if (content.getBorder() != null) {
                    content.setBorder(null);
                }
            }
            Rectangle target = mainFrameBounds(window, screen);
            if (!window.getBounds().equals(target)) {
                if (sFits++ < 20) {
                    System.out.println("[9lite-android] WindowFitter: main frame "
                        + window.getBounds() + " -> " + target + " state=" + ((Frame) window).getExtendedState());
                }
                window.setBounds(target);
                window.validate();
                CacioFix.repaintAll();
            }
        } else if (window instanceof Dialog) {
            clampDialog(window, opened);
        }
    }

    private static void clampDialog(Window window, boolean center) {
        Rectangle screen = screenBounds();
        Rectangle b = window.getBounds();
        Rectangle fitted = new Rectangle(b);
        fitted.width = Math.min(b.width, screen.width);
        fitted.height = Math.min(b.height, screen.height);
        if (center) {
            fitted.x = screen.x + (screen.width - fitted.width) / 2;
            fitted.y = screen.y + (screen.height - fitted.height) / 2;
        } else {
            fitted.x = Math.max(screen.x, Math.min(b.x, screen.x + screen.width - fitted.width));
            fitted.y = Math.max(screen.y, Math.min(b.y, screen.y + screen.height - fitted.height));
        }
        if (!fitted.equals(b)) {
            window.setBounds(fitted);
            window.validate();
        }
    }

    /**
     * Cacio reserves insets for a native title bar it never draws (an empty strip at the top).
     * Grow the bounds by the insets so the real content fills the whole virtual screen.
     */
    private static Rectangle mainFrameBounds(Window window, Rectangle screen) {
        Insets in = window.getInsets();
        if (in == null) {
            return screen;
        }
        if (!in.equals(sLoggedInsets)) {
            sLoggedInsets = in;
            System.out.println("[9lite-android] WindowFitter: main frame insets " + in);
        }
        return new Rectangle(screen.x - in.left, screen.y - in.top,
            screen.width + in.left + in.right, screen.height + in.top + in.bottom);
    }

    /**
     * Make the frame report MAXIMIZED_BOTH. Caciocavallo's Toolkit only supports NORMAL, so
     * ClientUI would otherwise treat the frame as a normal window and grow it by the sidebar
     * width when the sidebar opens.
     */
    private static boolean markMaximized(Frame frame) {
        if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH) {
            return false;
        }
        try {
            java.lang.reflect.Field state = Frame.class.getDeclaredField("state");
            state.setAccessible(true);
            state.setInt(frame, (state.getInt(frame) & ~Frame.ICONIFIED) | Frame.MAXIMIZED_BOTH);
            System.out.println("[9lite-android] WindowFitter: marked main frame maximised");
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.err.println("[9lite-android] WindowFitter: cannot mark frame maximised: " + e);
            return false;
        }
    }

    private static void stripChrome(Frame frame) {
        if (!(frame instanceof JFrame) || sDecorated.containsKey(frame)) {
            return;
        }
        sDecorated.put(frame, Boolean.TRUE);
        JFrame jFrame = (JFrame) frame;
        JRootPane rootPane = jFrame.getRootPane();
        rootPane.putClientProperty("JRootPane.useWindowDecorations", Boolean.FALSE);
        if (rootPane.getWindowDecorationStyle() != JRootPane.NONE) {
            rootPane.setWindowDecorationStyle(JRootPane.NONE);
        }
        rootPane.addPropertyChangeListener("windowDecorationStyle", e -> {
            if (rootPane.getWindowDecorationStyle() != JRootPane.NONE) {
                SwingUtilities.invokeLater(() -> {
                    rootPane.setWindowDecorationStyle(JRootPane.NONE);
                    rootPane.revalidate();
                    rootPane.repaint();
                });
            }
        });
        if (jFrame.getContentPane() instanceof JComponent) {
            ((JComponent) jFrame.getContentPane()).setBorder(null);
        }
        rootPane.revalidate();
        rootPane.repaint();
    }
}
