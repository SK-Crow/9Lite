import java.awt.AWTEvent;
import java.awt.Canvas;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.PaintEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.JTabbedPane;
import javax.swing.JViewport;
import javax.swing.RepaintManager;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Minimal Caciocavallo repaint/focus fixes for the desktop dry run (Phase 0).
 * The Android shim will need the same lessons from runelite-mobile:
 *  - Cacio's Swing repaints only become visible when dirty regions are pumped;
 *  - AWT PAINT events clear a window before Swing paints it, so redirect them to dirty regions;
 *  - newly exposed sidebar/panel areas are left blank until revalidated and repainted;
 *  - Cacio never makes the clicked canvas the keyboard focus owner.
 */
final class CacioRepaintFix {
    private static int sTick;
    private static String sSidebarSignature = "";

    private CacioRepaintFix() {
    }

    static void install() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Toolkit.getDefaultToolkit().getSystemEventQueue().push(new PaintRedirect());
            javax.swing.UIManager.put("ScrollPane.smoothScrolling", Boolean.FALSE);
            new Timer(33, e -> pump()).start();
        });
    }

    private static void pump() {
        sTick++;
        ensureFocusOwner();
        if ((sTick % 30) == 0) {
            for (Window window : Window.getWindows()) {
                if (window.isShowing()) simpleScroll(window);
            }
        }
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) {
                continue;
            }
            if (!window.isValid()) {
                window.validate();
            }
            RepaintManager manager = RepaintManager.currentManager(window);
            manager.validateInvalidComponents();
            manager.paintDirtyRegions();
        }
        refreshSidebar();
    }

    private static void refreshSidebar() {
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) {
                continue;
            }
            JTabbedPane sidebar = findSidebar(window);
            if (sidebar == null) {
                continue;
            }
            Rectangle r = sidebar.getBounds();
            Component selected = sidebar.getSelectedComponent();
            String sig = sidebar.isVisible() + ":" + r.x + "," + r.width + "," + r.height + ":"
                + sidebar.getSelectedIndex() + ":" + sidebar.getTabCount() + ":"
                + (selected == null ? "null" : selected.getWidth() + "x" + selected.getHeight());
            if (!sig.equals(sSidebarSignature)) {
                sSidebarSignature = sig;
                repaintAll(window);
            } else if (sTick % 8 == 0) {
                sidebar.repaint();
            }
        }
    }

    private static void repaintAll(Window window) {
        window.invalidate();
        window.validate();
        if (window instanceof RootPaneContainer) {
            JRootPane root = ((RootPaneContainer) window).getRootPane();
            if (root != null) {
                root.repaint();
            }
        } else {
            window.repaint();
        }
        RepaintManager.currentManager(window).validateInvalidComponents();
        RepaintManager.currentManager(window).paintDirtyRegions();
    }

    private static JTabbedPane findSidebar(Component c) {
        if (c instanceof JTabbedPane) {
            JTabbedPane tp = (JTabbedPane) c;
            if (tp.getTabCount() > 0 && tp.getTabPlacement() == JTabbedPane.RIGHT) {
                return tp;
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                JTabbedPane found = findSidebar(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void simpleScroll(Component c) {
        if (c instanceof JViewport) {
            JViewport v = (JViewport) c;
            if (v.getScrollMode() != JViewport.SIMPLE_SCROLL_MODE) {
                v.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
                v.repaint();
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                simpleScroll(child);
            }
        }
    }

    private static void ensureFocusOwner() {
        if (KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() != null) {
            return;
        }
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) {
                continue;
            }
            Canvas canvas = findCanvas(window);
            Component target = canvas != null ? canvas : window;
            target.requestFocus();
            return;
        }
    }

    private static Canvas findCanvas(Component c) {
        if (c instanceof Canvas && c.isShowing()) {
            return (Canvas) c;
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                Canvas found = findCanvas(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onPaintEvent(PaintEvent event) {
        Object source = event.getSource();
        if (source instanceof Window && source instanceof RootPaneContainer) {
            Window window = (Window) source;
            JRootPane root = ((RootPaneContainer) window).getRootPane();
            if (root != null && root.isShowing()) {
                Rectangle r = event.getUpdateRect();
                Rectangle rr = SwingUtilities.convertRectangle(window, r, root);
                RepaintManager.currentManager(root).addDirtyRegion(root, rr.x, rr.y, rr.width, rr.height);
            }
        }
    }

    private static final class PaintRedirect extends java.awt.EventQueue {
        @Override
        protected void dispatchEvent(AWTEvent event) {
            if (event instanceof PaintEvent) {
                Object source = event.getSource();
                if (source instanceof Window && source instanceof RootPaneContainer) {
                    onPaintEvent((PaintEvent) event);
                    return;
                }
            }
            super.dispatchEvent(event);
        }
    }
}
