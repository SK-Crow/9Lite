package net.ninelite.android;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseEvent;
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
import javax.swing.UIManager;
import javax.swing.text.JTextComponent;

/**
 * Caciocavallo repaint, focus and sidebar fixes for running the unmodified 9Lite Swing UI.
 *
 *  - The repaint pump (EDT, 30 Hz) validates layouts and flushes Swing's dirty regions into
 *    Cacio's screen buffer. Cacio has no damage loop of its own, so without it panels stay stale.
 *  - The sidebar (plugin tab strip + open plugin panel) is repainted when its bounds, selected
 *    tab, panel or scroll position change, and a few times more while layout settles.
 *  - Keyboard focus follows the clicked component (the game canvas or a text field).
 *  - The main frame is kept at the full virtual screen (WindowFitter).
 */
final class CacioFix {
    private static final int PERIOD_MS = Integer.getInteger("9lite.android.pumpMs", 33);
    private static final Object SCREEN_LOCK = findScreenLock();

    private static int sTick;
    private static int sErrors;
    private static String sSidebarSignature = "";
    private static int sPendingSidebarA = -1;
    private static int sPendingSidebarB = -1;
    private static String sFrameSig = "";
    private static int sFrameA = -1;
    private static int sFrameB = -1;
    private static int sFrameC = -1;
    private static int sLastSidebarTab = Integer.MIN_VALUE;
    private static volatile boolean sSidebarInputHit;

    private CacioFix() {
    }

    static Object screenLock() {
        return SCREEN_LOCK;
    }

    private static Object findScreenLock() {
        try {
            return Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCScreen")
                .getField("SCREEN_LOCK").get(null);
        } catch (Throwable t) {
            System.err.println("[9lite-android] CTCScreen.SCREEN_LOCK unavailable: " + t);
            return null;
        }
    }

    static void install() throws Exception {
        LockingRepaintManager.install();
        SwingUtilities.invokeAndWait(() -> {
            Toolkit.getDefaultToolkit().getSystemEventQueue().push(new PaintRedirect());
            WindowFitter.install();
            InputFocus.install();
            KeyboardBridge.install();
            UIManager.put("ScrollPane.smoothScrolling", Boolean.FALSE);
            Toolkit.getDefaultToolkit().addAWTEventListener(e -> {
                int id = e.getID();
                if (id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_RELEASED
                        || id == MouseEvent.MOUSE_WHEEL || id == MouseEvent.MOUSE_DRAGGED) {
                    Object src = e.getSource();
                    if (src instanceof Component) {
                        for (Window w : Window.getWindows()) {
                            if (!w.isShowing()) continue;
                            JComponent sidebar = findSidebar(w);
                            if (sidebar != null && SwingUtilities.isDescendingFrom((Component) src, sidebar)) {
                                sSidebarInputHit = true;
                            }
                        }
                    }
                }
            }, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
            Timer timer = new Timer(PERIOD_MS, e -> pump());
            timer.setCoalesce(true);
            timer.start();
            System.out.println("[9lite-android] CacioFix installed (pump " + PERIOD_MS + " ms)");
        });
        startWatchdog();
    }

    static void repaintAll() {
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) continue;
            window.invalidate();
            window.validate();
            if (window instanceof RootPaneContainer) {
                JRootPane root = ((RootPaneContainer) window).getRootPane();
                if (root != null) root.repaint();
            } else {
                window.repaint();
            }
        }
    }

    private static int sLastWatchTick = -1;
    private static volatile int sWatchTick;
    private static volatile int sStallDumps;

    private static void startWatchdog() {
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    return;
                }
                int tick = sWatchTick;
                if (tick == sLastWatchTick) {
                    if (sStallDumps < 2) {
                        sStallDumps++;
                        System.out.println("[9lite-android] pump stalled at tick " + tick + ", thread dump:");
                        for (java.util.Map.Entry<Thread, StackTraceElement[]> e
                                : Thread.getAllStackTraces().entrySet()) {
                            Thread th = e.getKey();
                            if (!th.isAlive()) continue;
                            System.out.println("\"" + th.getName() + "\" " + th.getState()
                                + " daemon=" + th.isDaemon());
                            for (StackTraceElement el : e.getValue()) {
                                System.out.println("    at " + el);
                            }
                        }
                    }
                } else {
                    sLastWatchTick = tick;
                    sStallDumps = 0;
                }
            }
        }, "pump-watchdog");
        t.setDaemon(true);
        t.start();
    }

    private static void pump() {
        sWatchTick++;
        try {
            sTick++;
            InputFocus.ensureFocusOwner();
            WindowFitter.enforce();
            if ((sTick % 6) == 0) {
                KeyboardBridge.poll();
                PanelFixes.poll();
            }
            if ((sTick % 30) == 0) {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing()) {
                        simpleScroll(window);
                    }
                }
            }
            refreshSidebar();
            Object lock = SCREEN_LOCK;
            if (lock != null) {
                synchronized (lock) {
                    flush();
                }
            } else {
                flush();
            }
        } catch (Throwable t) {
            if (sErrors++ < 10) {
                System.err.println("[9lite-android] pump error: " + t);
                t.printStackTrace();
            }
        }
    }

    private static void flush() {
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
    }

    private static void refreshSidebar() {
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) continue;
            JComponent sidebar = findSidebar(window);
            if (sidebar == null) continue;
            if (sidebar instanceof JTabbedPane) {
                JTabbedPane tabs = (JTabbedPane) sidebar;
                AndroidMenuEntry.ensure(tabs);
                int selectedTab = tabs.getSelectedIndex();
                if (selectedTab != sLastSidebarTab) {
                    sLastSidebarTab = selectedTab;
                    if (selectedTab >= 0 && "Plugins".equals(tabs.getToolTipTextAt(selectedTab))) {
                        clearAutomaticTextFocusSoon(tabs, selectedTab);
                    }
                }
            }
            SidebarScroll.updateBounds(sidebar);

            Rectangle r = sidebar.getBounds();
            int selected = sidebar instanceof JTabbedPane ? ((JTabbedPane) sidebar).getSelectedIndex() : 0;
            String fs = sidebar.isVisible() + ":" + r.x + "," + r.width + "," + r.height + ":" + selected;
            if (!fs.equals(sFrameSig)) {
                sFrameSig = fs;
                sFrameA = sTick + 2;
                sFrameB = sTick + 8;
                sFrameC = sTick + 20;
                repaintWindow(window);
            } else if (sTick == sFrameA || sTick == sFrameB || sTick == sFrameC) {
                repaintWindow(window);
            }

            if (!sidebar.isShowing()) continue;
            if (Boolean.getBoolean("9lite.android.debugTabs") && (sTick % 60) == 0
                    && sidebar instanceof JTabbedPane) {
                dumpTabs((JTabbedPane) sidebar);
            }
            String sig = sidebarSignature(sidebar);
            boolean changed = !sig.equals(sSidebarSignature);
            sSidebarSignature = sig;
            if (changed || sSidebarInputHit) {
                sSidebarInputHit = false;
                sidebar.repaint();
                sPendingSidebarA = sTick + 3;
                sPendingSidebarB = sTick + 12;
            } else if (sTick == sPendingSidebarA || sTick == sPendingSidebarB || (sTick % 8) == 0) {
                sidebar.repaint();
            }
        }
    }

    /**
     * Stops the Plugins panel's search field from opening the soft keyboard on
     * its own when the tab is first shown. A tap on the field still opens it.
     */
    private static void clearAutomaticTextFocusSoon(JTabbedPane tabs, int index) {
        clearAutomaticTextFocus(tabs);
        Timer timer = new Timer(120, null);
        timer.setRepeats(false);
        timer.addActionListener(e -> {
            if (tabs.getSelectedIndex() == index) {
                clearAutomaticTextFocus(tabs);
            }
        });
        timer.start();
    }

    private static void clearAutomaticTextFocus(JTabbedPane tabs) {
        Component selected = tabs.getSelectedComponent();
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (selected == null || !(owner instanceof JTextComponent)
                || !SwingUtilities.isDescendingFrom(owner, selected)) {
            return;
        }
        KeyboardFocusManager.getCurrentKeyboardFocusManager().clearGlobalFocusOwner();
        System.out.println("[9lite-android] cleared automatic text focus on Plugins tab");
    }

    private static void dumpTabs(JTabbedPane tp) {
        java.awt.Point origin = tp.getLocationOnScreen();
        System.out.println("[9lite-android] sidebar bounds=" + tp.getBounds() + " screenOrigin=" + origin
            + " selected=" + tp.getSelectedIndex() + "/" + tp.getTabCount());
        for (int i = 0; i < tp.getTabCount(); i++) {
            Rectangle r = tp.getBoundsAt(i);
            System.out.println("[9lite-android]   tab " + i + " tip='" + tp.getToolTipTextAt(i)
                + "' center=" + (origin.x + r.x + r.width / 2) + "," + (origin.y + r.y + r.height / 2));
        }
    }

    private static void repaintWindow(Window window) {
        window.invalidate();
        window.validate();
        if (window instanceof RootPaneContainer) {
            JRootPane root = ((RootPaneContainer) window).getRootPane();
            if (root != null) {
                root.paintImmediately(0, 0, root.getWidth(), root.getHeight());
            }
        } else {
            window.repaint();
        }
    }

    private static String sidebarSignature(JComponent sidebar) {
        StringBuilder s = new StringBuilder();
        Rectangle r = sidebar.getBounds();
        s.append(r.x).append(',').append(r.y).append(',').append(r.width).append(',').append(r.height);
        if (sidebar instanceof JTabbedPane) {
            JTabbedPane tp = (JTabbedPane) sidebar;
            s.append('|').append(tp.getSelectedIndex()).append('|').append(tp.getTabCount());
            Component sel = tp.getSelectedComponent();
            if (sel != null) {
                s.append('|').append(System.identityHashCode(sel)).append(':')
                    .append(sel.getWidth()).append('x').append(sel.getHeight());
                appendScroll(s, sel, 0);
            }
        }
        return s.toString();
    }

    private static void appendScroll(StringBuilder s, Component c, int depth) {
        if (depth > 12 || !c.isVisible()) return;
        if (c instanceof JViewport) {
            JViewport v = (JViewport) c;
            Point p = v.getViewPosition();
            Component view = v.getView();
            s.append('|').append(p.x).append(',').append(p.y);
            if (view != null) s.append(',').append(view.getHeight());
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                appendScroll(s, child, depth + 1);
            }
        }
    }

    static JComponent findSidebar(Component c) {
        if (c instanceof JTabbedPane) {
            JTabbedPane tp = (JTabbedPane) c;
            if (tp.getTabCount() > 0 && tp.getTabPlacement() == JTabbedPane.RIGHT) {
                return tp;
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                JComponent found = findSidebar(child);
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
}
