package net.ninelite.android;

import java.lang.reflect.Field;
import sun.misc.Unsafe;

/**
 * Premain agent: installs Caciocavallo's toolkit, virtual graphics environment and
 * virtual surface manager before any 9Lite code can touch AWT/Swing.
 *
 * The cacio-tta jar used on Android is the patched Caciocavallo17 build (patched
 * CTCGraphicsEnvironment without its own SurfaceManagerFactory setup), plus the stock
 * CTCSurfaceManagerFactory / CTCVolatileSurfaceManager classes, which this agent
 * installs with reflection (no ByteBuddy needed).
 */
public final class CacioAgent {
    private static Unsafe unsafe;

    private CacioAgent() {
    }

    public static void premain(String args) throws Exception {
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        unsafe = (Unsafe) theUnsafe.get(null);

        Class<?> geClass = Class.forName("java.awt.GraphicsEnvironment");
        setStaticField(geClass.getDeclaredField("headless"), Boolean.FALSE);
        setStaticField(geClass.getDeclaredField("defaultHeadless"), Boolean.FALSE);

        Class<?> toolkitClass = Class.forName("java.awt.Toolkit");
        Class<?> ctcToolkitClass = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCToolkit");
        Object ctcToolkit = ctcToolkitClass.getDeclaredConstructor().newInstance();
        setStaticField(toolkitClass.getDeclaredField("toolkit"), ctcToolkit);

        Class<?> localGeClass = Class.forName("java.awt.GraphicsEnvironment$LocalGE");
        Class<?> ctcGeClass = Class.forName("com.github.caciocavallosilano.cacio.ctc.CTCGraphicsEnvironment");
        Object ctcGe = ctcGeClass.getDeclaredConstructor().newInstance();
        setStaticField(localGeClass.getDeclaredField("INSTANCE"), ctcGe);

        // The JDK's default graphics environment installs UnixSurfaceManagerFactory when
        // GraphicsEnvironment initialises. Point the factory at Cacio's virtual buffers.
        Class<?> surfaceFactoryClass = Class.forName("sun.java2d.SurfaceManagerFactory");
        Class<?> ctcFactoryClass = Class.forName(
            "com.github.caciocavallosilano.cacio.ctc.CTCSurfaceManagerFactory");
        Object ctcFactory = ctcFactoryClass.getDeclaredConstructor().newInstance();
        setStaticField(surfaceFactoryClass.getDeclaredField("instance"), ctcFactory);

        String fontManager = System.getProperty("cacio.font.fontmanager");
        if (fontManager != null) {
            callFontManagerUtil("setFontManager", fontManager);
        }
        String fontScaler = System.getProperty("cacio.font.fontscaler");
        if (fontScaler != null) {
            callFontManagerUtil("setFontScaler", fontScaler);
        }
    }

    private static void callFontManagerUtil(String method, String value) throws Exception {
        Class<?> util = Class.forName("com.github.caciocavallosilano.cacio.ctc.FontManagerUtil");
        java.lang.reflect.Method m = util.getDeclaredMethod(method, String.class);
        m.setAccessible(true);
        m.invoke(null, value);
    }

    private static void setStaticField(Field field, Object value) throws Exception {
        field.setAccessible(true);
        Object base = unsafe.staticFieldBase(field);
        long offset = unsafe.staticFieldOffset(field);
        unsafe.putObject(base, offset, value);
    }
}
