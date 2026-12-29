package net.ninelite.android;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Window;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.lang.reflect.Field;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Android-only fixes for small issues in the real Swing plugin panels:
 *
 *  - The Commands panel keeps the typed text in its field after Send/Enter,
 *    so the same command is easy to send twice by mistake.
 *  - The Drops panel lets a hovered NPC replace the search results even while
 *    the player is typing a name.
 *  - The Shop Stock panel lists matching shops as rows, but the rows do not
 *    react to taps; the player has to type the exact shop name.
 *
 * These hooks change only the running APK UI and never touch the desktop jars.
 */
final class PanelFixes {
    private static final String CMD_HOOK = "9lite.cmdClear";
    private static final String DROPS_HOOK = "9lite.dropsSearch";
    private static final String SHOP_HOOK = "9lite.shopRow";

    private static Field sDropsHovered;
    private static Field sDropsSearch;
    private static Field sShopSearch;
    private static Field sShopList;
    private static Field sShopHint;

    private PanelFixes() {
    }

    static void poll() {
        try {
            for (Window window : Window.getWindows()) {
                if (!window.isShowing()) {
                    continue;
                }
                JComponent sidebar = CacioFix.findSidebar(window);
                if (sidebar == null) {
                    continue;
                }
                hookCommands(sidebar);
                fixDrops(sidebar);
                hookShop(sidebar);
            }
        } catch (Throwable t) {
            // Never let a panel hook stop the repaint pump.
        }
    }

    private static void hookCommands(JComponent sidebar) {
        Component panel = findByClassSuffix(sidebar, ".commands.CommandPanel");
        if (panel == null) {
            return;
        }
        JTextField field = findTextField(panel);
        JButton send = findButton(panel, "Send");
        if (field == null) {
            return;
        }
        ActionListener clear = event -> SwingUtilities.invokeLater(() -> {
            if (!field.getText().isEmpty()) {
                field.setText("");
            }
        });
        if (!Boolean.TRUE.equals(field.getClientProperty(CMD_HOOK))) {
            field.putClientProperty(CMD_HOOK, Boolean.TRUE);
            field.addActionListener(clear);
        }
        if (send != null && !Boolean.TRUE.equals(send.getClientProperty(CMD_HOOK))) {
            send.putClientProperty(CMD_HOOK, Boolean.TRUE);
            send.addActionListener(clear);
        }
    }

    private static void fixDrops(JComponent sidebar) {
        Component panel = findByClassSuffix(sidebar, ".drops.DropsPanel");
        if (panel == null) {
            return;
        }
        try {
            if (sDropsHovered == null || sDropsHovered.getDeclaringClass() != panel.getClass()) {
                sDropsHovered = panel.getClass().getDeclaredField("hovered");
                sDropsHovered.setAccessible(true);
            }
            if (sDropsSearch == null || sDropsSearch.getDeclaringClass() != panel.getClass()) {
                sDropsSearch = panel.getClass().getDeclaredField("search");
                sDropsSearch.setAccessible(true);
            }
            JTextField search = (JTextField) sDropsSearch.get(panel);
            if (search == null) {
                return;
            }
            if (!Boolean.TRUE.equals(search.getClientProperty(DROPS_HOOK))) {
                search.putClientProperty(DROPS_HOOK, Boolean.TRUE);
                search.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent event) {
                        clearHovered(panel, search);
                    }

                    @Override
                    public void removeUpdate(DocumentEvent event) {
                        clearHovered(panel, search);
                    }

                    @Override
                    public void changedUpdate(DocumentEvent event) {
                        clearHovered(panel, search);
                    }
                });
            }
            // Keep the search box in charge while it has text, even if an NPC
            // menu was under the cursor earlier or later.
            if (!search.getText().trim().isEmpty() && sDropsHovered.get(panel) != null) {
                sDropsHovered.set(panel, null);
                invokeRefresh(panel);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void clearHovered(Component panel, JTextField search) {
        try {
            if (sDropsHovered == null || sDropsHovered.get(panel) == null) {
                return;
            }
            if (search.getText().trim().isEmpty()) {
                return;
            }
            sDropsHovered.set(panel, null);
            SwingUtilities.invokeLater(() -> invokeRefresh(panel));
        } catch (Throwable ignored) {
        }
    }

    private static void invokeRefresh(Component panel) {
        try {
            panel.getClass().getMethod("refresh").invoke(panel);
        } catch (Throwable ignored) {
        }
    }

    private static void hookShop(JComponent sidebar) {
        Component panel = findByClassSuffix(sidebar, ".shop.ShopPanel");
        if (panel == null) {
            return;
        }
        try {
            if (sShopSearch == null || sShopSearch.getDeclaringClass() != panel.getClass()) {
                sShopSearch = panel.getClass().getDeclaredField("search");
                sShopList = panel.getClass().getDeclaredField("list");
                sShopHint = panel.getClass().getDeclaredField("hint");
                sShopSearch.setAccessible(true);
                sShopList.setAccessible(true);
                sShopHint.setAccessible(true);
            }
            JTextField search = (JTextField) sShopSearch.get(panel);
            JPanel list = (JPanel) sShopList.get(panel);
            JLabel hint = (JLabel) sShopHint.get(panel);
            if (search == null || list == null || hint == null) {
                return;
            }
            String hintText = hint.getText();
            // Only the matching-shop list is tappable; stock rows are read-only.
            if (hintText == null || !hintText.contains("shops match.")) {
                return;
            }
            for (Component row : list.getComponents()) {
                if (!(row instanceof JComponent) || Boolean.TRUE.equals(((JComponent) row).getClientProperty(SHOP_HOOK))) {
                    continue;
                }
                ((JComponent) row).putClientProperty(SHOP_HOOK, Boolean.TRUE);
                JLabel nameLabel = findFirstLabel(row);
                if (nameLabel == null) {
                    continue;
                }
                final String name = nameLabel.getText();
                if (name == null || name.isEmpty() || "...".equals(name) || "Currency".equals(name)) {
                    continue;
                }
                MouseAdapter click = new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) {
                        if (!SwingUtilities.isLeftMouseButton(event)) {
                            return;
                        }
                        search.setText(name);
                        search.setCaretPosition(name.length());
                    }
                };
                attachMouse(row, click);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void attachMouse(Component component, MouseAdapter listener) {
        component.addMouseListener(listener);
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                attachMouse(child, listener);
            }
        }
    }

    private static JLabel findFirstLabel(Component component) {
        if (component instanceof JLabel) {
            return (JLabel) component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                JLabel label = findFirstLabel(child);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static JTextField findTextField(Component component) {
        if (component instanceof JTextField) {
            return (JTextField) component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                JTextField field = findTextField(child);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }

    private static JButton findButton(Component component, String text) {
        if (component instanceof JButton && text.equals(((JButton) component).getText())) {
            return (JButton) component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                JButton button = findButton(child, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    private static Component findByClassSuffix(Component component, String suffix) {
        if (component.getClass().getName().endsWith(suffix)) {
            return component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                Component found = findByClassSuffix(child, suffix);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
