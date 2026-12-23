package net.ninelite.android;

import java.awt.AWTEvent;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.PaintEvent;
import javax.swing.JRootPane;
import javax.swing.RepaintManager;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/**
 * Caciocavallo turns every expose into an AWT PAINT event, which first clears the heavyweight
 * and only then lets Swing paint. Redirecting window PAINT events to dirty regions lets Swing
 * repaint through its double buffer on the next pump tick instead.
 */
final class PaintRedirect extends java.awt.EventQueue {
    PaintRedirect() {
    }

    @Override
    protected void dispatchEvent(AWTEvent event) {
        if (event instanceof PaintEvent) {
            Object source = event.getSource();
            if (source instanceof Window && source instanceof RootPaneContainer) {
                Window window = (Window) source;
                JRootPane root = ((RootPaneContainer) window).getRootPane();
                if (root != null && root.isShowing()) {
                    Rectangle r = ((PaintEvent) event).getUpdateRect();
                    Rectangle rr = SwingUtilities.convertRectangle(window, r, root);
                    RepaintManager.currentManager(root).addDirtyRegion(root, rr.x, rr.y, rr.width, rr.height);
                    return;
                }
            }
        }
        super.dispatchEvent(event);
    }
}
