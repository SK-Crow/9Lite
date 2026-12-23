package sun.awt;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;

/**
 * Replacement for java.desktop's sun.awt.PlatformGraphicsInfo, applied with
 * --patch-module=java.desktop=9lite-jdk-patch.jar.
 *
 * The stock Linux class hardcodes X11GraphicsEnvironment / XToolkit. On Android there is no X11
 * (libawt_xawt.so is a stub), so hand out Caciocavallo's pure-Java toolkit and graphics
 * environment instead. Cacio is on the boot class path, so the classes load from here.
 */
public class PlatformGraphicsInfo {
    public PlatformGraphicsInfo() {
    }

    public static GraphicsEnvironment createGE() {
        try {
            Class<?> c = Class.forName(
                "com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment");
            return (GraphicsEnvironment) c.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new InternalError("cannot create Cacio graphics environment", e);
        }
    }

    public static Toolkit createToolkit() {
        try {
            Class<?> c = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCToolkit");
            return (Toolkit) c.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new InternalError("cannot create Cacio toolkit", e);
        }
    }

    public static boolean getDefaultHeadlessProperty() {
        return false;
    }

    public static String getDefaultHeadlessMessage() {
        return "\nNo display available.\n";
    }
}
