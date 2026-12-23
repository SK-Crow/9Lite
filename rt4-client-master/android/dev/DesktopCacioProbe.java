import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

public class DesktopCacioProbe {
    public static void main(String[] args) throws Exception {
        long waitMs = Long.parseLong(System.getProperty("probe.waitMs", "20000"));
        File out = new File(System.getProperty("probe.out", "shot.png"));
        boolean clickPlugins = Boolean.getBoolean("probe.clickPlugins");

        if (!Boolean.getBoolean("probe.noShim")) {
            CacioRepaintFix.install();
        }

        Thread starter = new Thread(() -> {
            try {
                net.runelite.client.LiteUI.main(new String[0]);
            } catch (Throwable t) {
                System.err.println("PROBE LiteUI.main threw: " + t);
                t.printStackTrace();
            }
        }, "liteui-main");
        starter.setDaemon(true);
        starter.start();

        Thread.sleep(waitMs);

        SwingUtilities.invokeAndWait(() -> {
            for (Frame f : Frame.getFrames()) {
                System.out.println("PROBE frame title='" + f.getTitle() + "' showing=" + f.isShowing()
                    + " valid=" + f.isValid() + " bounds=" + f.getBounds());
                dump(f, 0);
            }
        });

        if (clickPlugins) {
            click(Integer.getInteger("probe.clickX", 1000), Integer.getInteger("probe.clickY", 30));
        }
        if (Boolean.getBoolean("probe.click2")) {
            click(Integer.getInteger("probe.click2X", 1000), Integer.getInteger("probe.click2Y", 30));
        }
        String tabTip = System.getProperty("probe.clickTabTip");
        if (tabTip != null && !tabTip.isEmpty()) {
            java.awt.Point target = null;
            for (Frame f : Frame.getFrames()) {
                if (f.isShowing()) {
                    javax.swing.JTabbedPane tp = findSidebarTabbedPane(f);
                    if (tp != null) {
                        java.awt.Point origin = tp.getLocationOnScreen();
                        for (int i = 0; i < tp.getTabCount(); i++) {
                            String tip = tp.getToolTipTextAt(i);
                            if (tabTip.equals(tip)) {
                                Rectangle r = tp.getBoundsAt(i);
                                target = new java.awt.Point(origin.x + r.x + r.width / 2,
                                    origin.y + r.y + r.height / 2);
                                break;
                            }
                        }
                    }
                }
            }
            if (target != null) {
                System.out.println("PROBE clickTabTip " + tabTip + " at " + target.x + "," + target.y);
                click(target.x, target.y);
            } else {
                System.out.println("PROBE clickTabTip " + tabTip + " not found");
            }
        }
        if (clickPlugins || Boolean.getBoolean("probe.click2")) {
            SwingUtilities.invokeAndWait(() -> {
                for (Frame f : Frame.getFrames()) {
                    if (f.isShowing()) {
                        System.out.println("PROBE after-click frame '" + f.getTitle() + "' bounds=" + f.getBounds()
                            + " valid=" + f.isValid());
                        dumpSidebar(f, 0);
                    }
                }
            });
        }

        Class<?> ctc = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCScreen");
        Method getInstance = ctc.getDeclaredMethod("getInstance");
        getInstance.setAccessible(true);
        Object screen = getInstance.invoke(null);
        java.lang.reflect.Field bufferField = ctc.getDeclaredField("screenBuffer");
        bufferField.setAccessible(true);
        BufferedImage source = (BufferedImage) bufferField.get(screen);
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        img.getGraphics().drawImage(source, 0, 0, null);
        ImageIO.write(img, "png", out);
        int[] rgb = img.getRGB(0, 0, w, h, null, 0, w);
        System.out.println("PROBE captured " + out.getAbsolutePath() + " " + w + "x" + h + " nonBlack=" + countNonBlack(rgb));
        System.exit(0);
    }

    private static void click(int x, int y) throws Exception {
        java.awt.Robot robot = new java.awt.Robot();
        robot.mouseMove(x, y);
        robot.delay(200);
        robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
        robot.delay(80);
        robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
        System.out.println("PROBE clicked " + x + "," + y);
        Thread.sleep(3000);
    }

    private static javax.swing.JTabbedPane findSidebarTabbedPane(Component c) {
        if (c instanceof javax.swing.JTabbedPane) {
            javax.swing.JTabbedPane tp = (javax.swing.JTabbedPane) c;
            if (tp.getTabCount() > 0 && tp.getTabPlacement() == javax.swing.JTabbedPane.RIGHT) {
                return tp;
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                javax.swing.JTabbedPane found = findSidebarTabbedPane(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void dumpSidebar(Component c, int depth) {
        if (c instanceof javax.swing.JTabbedPane) {
            javax.swing.JTabbedPane tp = (javax.swing.JTabbedPane) c;
            System.out.println("PROBE sidebar bounds=" + tp.getBounds() + " visible=" + tp.isVisible()
                + " selected=" + tp.getSelectedIndex() + "/" + tp.getTabCount());
            for (int i = 0; i < tp.getTabCount(); i++) {
                Rectangle tb = tp.getBoundsAt(i);
                java.awt.Point o = tp.getLocationOnScreen();
                System.out.println("PROBE   tab " + i + " title='" + tp.getTitleAt(i) + "' tip='"
                    + tp.getToolTipTextAt(i) + "' bounds=" + tb + " center="
                    + (o.x + tb.x + tb.width / 2) + "," + (o.y + tb.y + tb.height / 2));
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) dumpSidebar(child, depth + 1);
        }
    }

    private static int countNonBlack(int[] rgb) {
        int n = 0;
        for (int p : rgb) if ((p & 0xFFFFFF) != 0) n++;
        return n;
    }

    private static void dump(Component c, int depth) {
        if (depth > 3) return;
        System.out.println("PROBE " + "  ".repeat(depth) + c.getClass().getName()
            + " bounds=" + c.getBounds());
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) dump(child, depth + 1);
        }
    }
}
