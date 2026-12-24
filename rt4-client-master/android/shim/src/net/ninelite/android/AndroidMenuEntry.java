package net.ninelite.android;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.LiteConfigPanel;

/**
 * Android-only: puts the 9Lite hamburger menu button inside the Configuration tab.
 *
 * This class lives in the APK-only shim jar, so the desktop build never sees it.
 * Tapping the Swing button writes a small request file that MainActivity polls;
 * MainActivity then opens the native 9Lite menu dialog (chat, clipboard, server,
 * log, plugins and settings).
 */
final class AndroidMenuEntry {
    private static final String PROPERTY = "9lite.android.menu";
    private static final String MARKER = "9lite.android.menu.installed";
    private static final File REQUEST = new File(System.getProperty(PROPERTY, "menu.request"));

    private AndroidMenuEntry() {
    }

    static void ensure(JTabbedPane sidebar) {
        for (int i = 0; i < sidebar.getTabCount(); i++) {
            if (!"Configuration".equals(sidebar.getToolTipTextAt(i))) {
                continue;
            }
            LiteConfigPanel panel = findConfigPanel(sidebar.getComponentAt(i));
            if (panel != null) {
                addButton(panel);
            }
        }
    }

    private static LiteConfigPanel findConfigPanel(Component component) {
        if (component instanceof LiteConfigPanel) {
            return (LiteConfigPanel) component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                LiteConfigPanel found = findConfigPanel(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void addButton(LiteConfigPanel panel) {
        if (Boolean.TRUE.equals(panel.getClientProperty(MARKER))) {
            return;
        }
        panel.putClientProperty(MARKER, Boolean.TRUE);

        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(ColorScheme.DARK_GRAY_COLOR);
        row.setBorder(new EmptyBorder(0, 0, 6, 0));

        JButton button = new JButton("\u2630  Menu");
        button.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(FontManager.getRunescapeSmallFont());
        button.setToolTipText("Open the 9Lite menu: chat, clipboard, server, log, plugins and settings");
        button.addActionListener(event -> requestMenu());
        row.add(button, BorderLayout.CENTER);

        panel.add(row, BorderLayout.NORTH);
        panel.revalidate();
        panel.repaint();
        System.out.println("[9lite-android] Android menu button added to Configuration tab ("
            + REQUEST.getAbsolutePath() + ")");
    }

    private static void requestMenu() {
        try (FileOutputStream out = new FileOutputStream(REQUEST)) {
            out.write("1\n".getBytes("UTF-8"));
        } catch (IOException ex) {
            System.err.println("[9lite-android] menu request write failed: " + ex);
        }
    }
}
