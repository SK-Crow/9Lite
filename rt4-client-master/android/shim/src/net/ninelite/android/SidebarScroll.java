package net.ninelite.android;

import java.awt.Component;
import java.awt.Point;
import java.awt.Window;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JViewport;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/**
 * Mouse-wheel scrolling for the 9Lite Swing sidebar (plugin list and plugin settings).
 *
 * Cacio delivers wheel events posted from the Android input bridge to the game canvas even
 * when the cursor is over the sidebar, so the sidebar's JScrollPane never sees them. This
 * helper scrolls the sidebar pane under the touch point directly and the input server swallows
 * that notch, so the game does not zoom behind the panel.
 *
 * The sidebar bounds are cached by the repaint pump on the Swing thread, so the input thread
 * only compares integers and the actual scrolling runs on the Swing thread as well.
 */
final class SidebarScroll {
    private static final int STEP_PX = 48;
    private static final boolean DEBUG = Boolean.getBoolean("9lite.debugWheel");

    private static volatile int sX;
    private static volatile int sY;
    private static volatile int sW;
    private static volatile int sH;

    private SidebarScroll() {
    }

    /** Called from the repaint pump (Swing thread) with the showing right-hand tab strip. */
    static void updateBounds(Component sidebar) {
        try {
            // Convert through the component tree instead of getLocationOnScreen: the
            // Cacio peer's screen query can deadlock with the game thread holding the
            // screen lock, and the window is always at the top-left of the virtual screen.
            Component top = sidebar;
            while (top.getParent() != null) {
                top = top.getParent();
            }
            Point p = javax.swing.SwingUtilities.convertPoint(sidebar, 0, 0, top);
            sX = p.x;
            sY = p.y;
            sW = sidebar.getWidth();
            sH = sidebar.getHeight();
        } catch (Throwable t) {
            sW = 0;
            sH = 0;
        }
    }

    /** Whether a virtual-screen point is over the showing 9Lite sidebar. */
    static boolean contains(int x, int y) {
        int w = sW;
        int h = sH;
        return w > 0 && h > 0 && x >= sX && y >= sY && x < sX + w && y < sY + h;
    }

    /** Queues a sidebar scroll on the Swing thread. */
    static void scrollAsync(int x, int y, int notches) {
        if (notches == 0) {
            return;
        }
        SwingUtilities.invokeLater(() -> scrollNow(x, y, notches));
    }

    private static void scrollNow(int x, int y, int notches) {
        try {
            for (Window w : Window.getWindows()) {
                if (!w.isShowing()) {
                    continue;
                }
                Component target = w;
                Point p = new Point(x, y);
                if (w instanceof RootPaneContainer) {
                    Component content = ((RootPaneContainer) w).getContentPane();
                    if (content == null) {
                        continue;
                    }
                    SwingUtilities.convertPointFromScreen(p, content);
                    Component deep = SwingUtilities.getDeepestComponentAt(content, p.x, p.y);
                    if (deep != null) {
                        target = deep;
                    }
                }
                JScrollPane pane = null;
                for (Component c = target; c != null && !(c instanceof Window); c = c.getParent()) {
                    if (c instanceof JScrollPane) {
                        JScrollPane sp = (JScrollPane) c;
                        JViewport vp = sp.getViewport();
                        if (vp != null && vp.getView() != null
                                && vp.getView().getHeight() > vp.getHeight() + 1) {
                            pane = sp;
                            break;
                        }
                    }
                }
                if (pane == null || !insideSidebar(pane)) {
                    continue;
                }
                if (DEBUG) {
                    System.out.println("[9lite-android] sidebar scroll: target="
                        + target.getClass().getName() + " pos="
                        + pane.getViewport().getViewPosition() + " viewH="
                        + pane.getViewport().getView().getHeight() + " h="
                        + pane.getViewport().getHeight());
                }
                JViewport vp = pane.getViewport();
                Point pos = vp.getViewPosition();
                int max = Math.max(0, vp.getView().getHeight() - vp.getHeight());
                // The Android side sends -1 for a finger drag up (scroll down).
                int ny = Math.max(0, Math.min(max, pos.y - notches * STEP_PX));
                if (ny != pos.y) {
                    vp.setViewPosition(new Point(pos.x, ny));
                    pane.repaint();
                    CacioFix.repaintAll();
                }
                return;
            }
        } catch (Throwable t) {
            System.err.println("[9lite-android] sidebar scroll failed: " + t);
        }
    }

    private static boolean insideSidebar(Component c) {
        for (Component p = c; p != null; p = p.getParent()) {
            if (p instanceof JTabbedPane) {
                JTabbedPane tp = (JTabbedPane) p;
                if (tp.getTabPlacement() == JTabbedPane.RIGHT) {
                    return true;
                }
            }
        }
        return false;
    }
}
