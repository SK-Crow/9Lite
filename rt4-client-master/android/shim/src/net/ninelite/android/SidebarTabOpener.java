package net.ninelite.android;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * Opens a real Swing sidebar panel (Configuration, Plugins or a plugin panel)
 * by its tab tooltip. Android-only.
 */
final class SidebarTabOpener {
    private SidebarTabOpener() {
    }

    /** Returns null on success, or an error message. */
    static String open(String title) {
        if (title == null || title.isEmpty()) {
            return "missing sidebar tab name";
        }
        AtomicReference<String> error = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                for (Window window : Window.getWindows()) {
                    if (!window.isShowing()) {
                        continue;
                    }
                    JComponent found = CacioFix.findSidebar(window);
                    if (!(found instanceof JTabbedPane)) {
                        continue;
                    }
                    JTabbedPane sidebar = (JTabbedPane) found;
                    for (int i = 0; i < sidebar.getTabCount(); i++) {
                        String tip = sidebar.getToolTipTextAt(i);
                        if (title.equals(tip)) {
                            if (!sidebar.isVisible()) {
                                sidebar.setVisible(true);
                            }
                            sidebar.setSelectedIndex(i);
                            sidebar.revalidate();
                            sidebar.repaint();
                            Component selected = sidebar.getSelectedComponent();
                            if (selected != null) {
                                selected.revalidate();
                                selected.repaint();
                            }
                            // Do not let the newly shown panel's first text field
                            // open the soft keyboard on its own. A tap on the field
                            // opens it again through KeyboardBridge.
                            KeyboardFocusManager.getCurrentKeyboardFocusManager().clearGlobalFocusOwner();
                            System.out.println("[9lite-android] opened real sidebar tab '"
                                + title + "' index " + i);
                            return;
                        }
                    }
                    error.set("No sidebar tab named " + title);
                    return;
                }
                error.set("Sidebar not found.");
            });
        } catch (Exception ex) {
            return String.valueOf(ex.getMessage());
        }
        return error.get();
    }
}
